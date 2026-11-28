package com.imcraft.profesiones.world;

import net.minecraft.world.level.Level;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.function.Function;

/**
 * Consulta a The Lost Cities (si está instalado) qué chunks son ciudad y cuáles tienen edificio.
 * Usa reflexión para no depender del mod al compilar: si algo cambia o falta, simplemente devuelve "no sé".
 */
public final class LostCitiesCompat {

    private static final Logger LOG = LoggerFactory.getLogger("imcraftprof/lostcities");

    /** Lo que nos interesa de un chunk. */
    /**
     * centerX/centerZ: chunk del centro de la ciudad a la que pertenece (NONE si no se sabe); style: estilo de ciudad.
     */
    public record Chunk(boolean city, int floors, int cellars, String type, float radius, int centerX, int centerZ, String style) {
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

    public static boolean present() {
        return ModList.get().isLoaded("lostcities");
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
        return info(level) != null;
    }

    /** Datos de un chunk (no hace falta que esté generado). Null si no se puede saber. */
    public static Chunk chunk(Level level, int chunkX, int chunkZ) {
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
                Object cityInfo = call(ci, "getCityInfo");
                if (cityInfo != null) {
                    Object r = call(cityInfo, "getRadius");
                    if (!(r instanceof Number)) r = call(cityInfo, "getCityRadius");
                    if (r instanceof Number n) radius = n.floatValue();
                    Object c = call(cityInfo, "getCenter");
                    if (c != null) {
                        Object x = call(c, "chunkX"), z = call(c, "chunkZ");
                        if (x instanceof Number nx && z instanceof Number nz) {
                            cx = nx.intValue();
                            cz = nz.intValue();
                        }
                    }
                }
                Object st = call(ci, "getCityStyle");
                if (st != null) {
                    Object n = call(st, "getName");
                    style = String.valueOf(n != null ? n : st);
                }
            }
            return new Chunk(city, floors, cellars, type == null ? "" : type.toString(), radius, cx, cz, style);
        } catch (java.lang.reflect.InvocationTargetException t) {
            // Lost Cities falló en ESTE chunk (p. ej. un estilo con error): se ignora solo este, la API sigue sirviendo
            chunkError(chunkX, chunkZ, t.getCause());
            return null;
        } catch (Throwable t) {
            fail(t);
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
}
