package com.imcraft.profesiones.world;

import net.minecraft.world.level.Level;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.function.Function;

/**
 * Consulta qué chunks son ciudad y cuáles tienen edificio: al plano propio del mod ({@link PlanoMundo}) si el
 * mundo lo usa, o a The Lost Cities (si está instalado). Lost Cities va por reflexión para no depender del mod al
 * compilar: si algo cambia o falta, simplemente devuelve "no sé".
 */
public final class LostCitiesCompat {

    private static final Logger LOG = LoggerFactory.getLogger("imcraftprof/lostcities");

    /** Lo que nos interesa de un chunk. */
    /**
     * centerX/centerZ: chunk del centro de la ciudad a la que pertenece (NONE si no se sabe); style: estilo de ciudad;
     * zone: zona ya decidida por el plano propio (METROPOLI, CIUDAD, PUEBLO) o null (se saca del radio).
     */
    public record Chunk(boolean city, int floors, int cellars, String type, float radius, int centerX, int centerZ, String style, String zone) {
        public static final int NONE = Integer.MIN_VALUE;

        public boolean hasCenter() {
            return city && centerX != NONE;
        }

        public boolean building() {
            return city && floors > 0;
        }

        /** Edificio nuestro (estación de policía, hospitales...): ya viene amueblado. */
        public boolean ours() {
            return type != null && type.contains("imcraftprof");
        }
    }

    private static volatile Object api;
    private static boolean failed;

    /** Llamar en InterModEnqueueEvent: Lost Cities nos entrega su API. */
    public static void requestApi() {
        if (!ModList.get().isLoaded("lostcities")) return;
        InterModComms.sendTo("lostcities", "getLostCities", () -> (Function<Object, Void>) instance -> {
            api = instance;
            LOG.info("API de Lost Cities lista");
            return null;
        });
    }

    /** ¿Hay quien haga ciudades? (Lost Cities instalado o plano propio) */
    public static boolean present() {
        return ModList.get().isLoaded("lostcities") || PlanoMundo.configPropia();
    }

    /** ¿Este mundo usa el plano propio en vez de Lost Cities? */
    private static boolean propia(Level level) {
        return level instanceof net.minecraft.server.level.ServerLevel sl && PlanoMundo.propia(sl);
    }

    private static com.imcraft.profesiones.world.plano.Plano plano(Level level) {
        return level instanceof net.minecraft.server.level.ServerLevel sl ? PlanoMundo.get(sl) : null;
    }

    private static Object api() {
        if (api != null) return api;
        // Respaldo: campo estático de la clase principal.
        try {
            Class<?> c = Class.forName("mcjty.lostcities.LostCities");
            Object v = c.getField("lostCitiesImp").get(null);
            if (v != null) api = v;
        } catch (Throwable ignored) {
        }
        return api;
    }

    private static Method find(Class<?> type, String name, int params) {
        for (Method m : type.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == params) return m;
        }
        return null;
    }

    /** Información de Lost Cities del mundo, o null si ese mundo no tiene ciudades. */
    private static Object info(Level level) {
        Object a = api();
        if (a == null || failed) return null;
        try {
            Method m = find(a.getClass(), "getLostInfo", 1);
            return m == null ? null : m.invoke(a, level);
        } catch (Throwable t) {
            fail(t);
            return null;
        }
    }

    /** ¿Este mundo genera ciudades? */
    public static boolean active(Level level) {
        if (propia(level)) return true;
        return info(level) != null;
    }

    /** Solo si el chunk es de ciudad (rápido: sin buscar la ciudad dueña). Para recorrer muchos chunks. */
    public static boolean isCity(Level level, int chunkX, int chunkZ) {
        if (propia(level)) {
            var p = plano(level);
            return p != null && p.info(chunkX, chunkZ) != null;
        }
        Object info = info(level);
        if (info == null) return false;
        try {
            Method get = find(info.getClass(), "getChunkInfo", 2);
            if (get == null) return false;
            Object ci = get.invoke(info, chunkX, chunkZ);
            return ci != null && asBool(call(ci, "isCity"));
        } catch (java.lang.reflect.InvocationTargetException t) {
            chunkError(chunkX, chunkZ, t.getCause());
            return false;
        } catch (Throwable t) {
            fail(t);
            return false;
        }
    }

    /** Datos de un chunk (no hace falta que esté generado). Null si no se puede saber. */
    public static Chunk chunk(Level level, int chunkX, int chunkZ) {
        if (propia(level)) {
            var p = plano(level);
            return p == null ? null : PlanoMundo.chunk(p, chunkX, chunkZ);
        }
        Object info = info(level);
        if (info == null) return null;
        try {
            Method get = find(info.getClass(), "getChunkInfo", 2);
            if (get == null) return null;
            Object ci = get.invoke(info, chunkX, chunkZ);
            if (ci == null) return null;
            boolean city = asBool(call(ci, "isCity"));
            int floors = asInt(call(ci, "getNumFloors"), city ? 1 : 0);
            int cellars = asInt(call(ci, "getNumCellars"), 0);
            Object type = call(ci, "getBuildingType");
            float radius = 0;
            int cx = Chunk.NONE, cz = Chunk.NONE;
            String style = "";
            if (city) {
                // Lost Cities solo da el centro si este chunk ES el centro; la ciudad dueña la calculamos nosotros
                Object provider = provider(info);
                if (provider != null) {
                    CitySizes.Owner o = CitySizes.ownerAt(provider, chunkX, chunkZ);
                    if (o != null) {
                        cx = o.centerX();
                        cz = o.centerZ();
                        radius = o.radius();
                    }
                }
                Object st = call(ci, "getCityStyle");
                if (st != null) {
                    Object n = call(st, "getName");
                    style = String.valueOf(n != null ? n : st);
                }
            }
            return new Chunk(city, floors, cellars, type == null ? "" : type.toString(), radius, cx, cz, style, null);
        } catch (java.lang.reflect.InvocationTargetException t) {
            // Lost Cities falló en ESTE chunk (p. ej. un estilo con error): se ignora solo este, la API sigue sirviendo
            chunkError(chunkX, chunkZ, t.getCause());
            return null;
        } catch (Throwable t) {
            fail(t);
            return null;
        }
    }

    private static volatile Method providerGetter;

    /** El IDimensionInfo de Lost Cities guardado dentro de la info del mundo (componente del record). */
    private static Object provider(Object info) {
        try {
            Method m = providerGetter;
            if (m == null || !m.getDeclaringClass().isInstance(info)) {
                m = null;
                for (Method x : info.getClass().getMethods())
                    if (x.getParameterCount() == 0 && x.getReturnType().getName().equals("mcjty.lostcities.worldgen.IDimensionInfo")) m = x;
                if (m == null) for (java.lang.reflect.Field f : info.getClass().getDeclaredFields())
                    if (f.getType().getName().equals("mcjty.lostcities.worldgen.IDimensionInfo")) {
                        f.setAccessible(true);
                        return f.get(info);
                    }
                providerGetter = m;
            }
            return m == null ? null : m.invoke(info);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object call(Object target, String name) {
        try {
            Method m = find(target.getClass(), name, 0);
            return m == null ? null : m.invoke(target);
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean asBool(Object o) {
        return o instanceof Boolean b && b;
    }

    private static int asInt(Object o, int def) {
        return o instanceof Number n ? n.intValue() : def;
    }

    private static volatile int chunkErrors;

    private static void chunkError(int x, int z, Throwable cause) {
        if (chunkErrors++ < 5) LOG.warn("Lost Cities falló en el chunk {} {}: {}", x, z, cause == null ? "?" : cause.toString());
    }

    private static void fail(Throwable t) {
        if (!failed) {
            failed = true;
            LOG.warn("No se pudo leer la API de Lost Cities; ciudades de inicio e interiores desactivados", t);
        }
    }

    private LostCitiesCompat() {}

    // ------------------------------------------------------------------ pendientes de Lost Cities (botín, etc.)
    private static java.lang.reflect.Method todoGet;
    private static java.lang.reflect.Field todoMap;
    private static boolean todoBroken;

    /** true si Lost Cities todavía tiene pendientes (botín de cofres, antorchas...) en ese chunk. */
    public static boolean pendingTodo(net.minecraft.server.level.ServerLevel level, int cx, int cz) {
        if (todoBroken || propia(level) || !ModList.get().isLoaded("lostcities")) return false;
        try {
            if (todoGet == null) {
                Class<?> c = Class.forName("mcjty.lostcities.worldgen.GlobalTodo");
                todoGet = c.getMethod("get", net.minecraft.world.level.Level.class);
                for (java.lang.reflect.Field f : c.getDeclaredFields())
                    if (java.util.Map.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        todoMap = f;
                    }
                if (todoMap == null) throw new NoSuchFieldException("mapa de pendientes");
            }
            Object todo = todoGet.invoke(null, level);
            Object q = ((java.util.Map<?, ?>) todoMap.get(todo)).get(new net.minecraft.world.level.ChunkPos(cx, cz));
            if (q == null) return false;
            java.lang.reflect.Method empty = q.getClass().getMethod("isEmpty");
            empty.setAccessible(true);
            return !(Boolean) empty.invoke(q);
        } catch (Throwable t) {
            todoBroken = true;
            org.slf4j.LoggerFactory.getLogger("imcraftprof/orientar").warn("No se pudo leer los pendientes de Lost Cities; los edificios se giran sin esperar", t);
            return false;
        }
    }
}
