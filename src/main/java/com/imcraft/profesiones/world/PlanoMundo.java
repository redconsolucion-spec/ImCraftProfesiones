package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.imcraft.profesiones.world.plano.Plano;
import com.imcraft.profesiones.world.plano.Reparto;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * El plano propio del mundo (ciudades sin Lost Cities). Se decide una vez al crear el mapa ({@link WorldMap}) y
 * se guarda con él lo mínimo (dónde quedó cada lugar); el resto se vuelve a calcular igual al abrir el mundo.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class PlanoMundo {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/plano");
    public static final String PROPIA = "propia", LOSTCITIES = "lostcities";

    private static volatile Plano cache;
    /** Modo del mundo abierto, decidido al arrancar (para no leer el guardado desde el hilo del mapa). */
    private static volatile Boolean modo;

    static void fijarModo(boolean propia) {
        modo = propia;
    }
    private static volatile long cacheSeed;

    /** Lo que diría la config para un mundo nuevo. */
    public static boolean configPropia() {
        String g = KitConfig.settings().generacion_ciudades;
        g = g == null ? "auto" : g.toLowerCase();
        if (g.equals(PROPIA)) return true;
        if (g.equals(LOSTCITIES)) return false;
        return !ModList.get().isLoaded("lostcities");
    }

    /** ¿Este mundo usa el plano propio? (si el mapa todavía no se calcula, lo que diga la config) */
    public static boolean propia(ServerLevel level) {
        Boolean m = modo;
        if (m != null) return m;
        WorldMap.Data d = WorldMap.data(level);
        if (d.computed) return PROPIA.equals(d.gen);
        return configPropia() && !"apagado".equalsIgnoreCase(KitConfig.settings().mapa_modo);
    }

    /** El plano del mundo, o null si no usa plano propio o todavía no está listo. */
    public static Plano get(ServerLevel level) {
        WorldMap.Data d = WorldMap.data(level);
        if (!d.computed || !PROPIA.equals(d.gen) || d.planoFijos == null) return null;
        Plano p = cache;
        if (p != null && cacheSeed == level.getSeed()) return p;
        synchronized (PlanoMundo.class) {
            if (cache != null && cacheSeed == level.getSeed()) return cache;
            Plano.Parametros pr = parametros(d);
            pr.fijos = d.planoFijos;
            pr.rios = d.planoRios;
            pr.lagos = d.planoLagos;
            // la misma agua que al crearlo (ríos del mod, o la prueba del generador): todo sale igual
            if (pr.rios + pr.lagos == 0) pr.agua = new FencePlanner(level)::water;
            long t0 = System.currentTimeMillis();
            cache = Plano.generar(level.getSeed(), pr);
            cacheSeed = level.getSeed();
            FencePlanner.planoAgua = cache;
            LOG.info("Plano propio rehecho en {} ms: {} lugares, {} caminos, {} lotes", System.currentTimeMillis() - t0,
                    cache.asentamientos.size(), cache.caminos.size(), cache.lotes.size());
            return cache;
        }
    }

    private static Plano.Parametros parametros(WorldMap.Data d) {
        Plano.Parametros p = new Plano.Parametros();
        p.cx = d.cx;
        p.cz = d.cz;
        p.half = d.half;
        p.salidas = d.planoSalidas;
        return p;
    }

    /** Calcula el plano de un mundo nuevo (hilo del mapa) y lo deja en 'd'. */
    static Plano calcular(ServerLevel level, WorldMap.Data d, KitConfig.Ajustes s) {
        Plano.Parametros p = new Plano.Parametros();
        p.cx = d.cx;
        p.cz = d.cz;
        p.half = d.half;
        p.metropolis = Math.max(0, s.plano_metropolis);
        p.ciudades = Math.max(0, s.plano_ciudades);
        p.suburbios = Math.max(0, s.plano_suburbios);
        p.pueblos = Math.max(0, s.plano_pueblos);
        p.lineales = Math.max(0, s.plano_pueblos_lineales);
        p.caserios = Math.max(0, s.plano_caserios);
        p.separacion = Math.max(100, s.plano_separacion);
        p.salidas = Math.max(0, Math.min(4, s.plano_salidas));
        // con terreno plano el generador no hace agua: ríos y lagos del mod. Si no, la prueba de agua del generador.
        if (s.terreno_plano) {
            p.rios = Math.max(0, s.plano_rios);
            p.lagos = Math.max(0, s.plano_lagos);
        }
        if (p.rios + p.lagos == 0) p.agua = new FencePlanner(level)::water;
        long t0 = System.currentTimeMillis();
        Plano pl = Plano.generar(level.getSeed(), p);
        d.gen = PROPIA;
        d.planoFijos = pl.fijos();
        d.planoSalidas = p.salidas;
        d.planoRios = p.rios;
        d.planoLagos = p.lagos;
        FencePlanner.planoAgua = pl;
        if (pl.aguas != null) LOG.info("Plano: {} ríos y {} lagos", pl.aguas.rios.size(), pl.aguas.lagos.size());
        for (String a : pl.avisos) LOG.info("Plano: {}", a);
        LOG.info("Plano propio: {} lugares, {} caminos ({} bloques), {} lotes en {} ms", pl.asentamientos.size(), pl.caminos.size(),
                pl.caminos.stream().mapToInt(Plano.Camino::largo).sum(), pl.lotes.size(), System.currentTimeMillis() - t0);
        for (Plano.Asentamiento a : pl.asentamientos) {
            WorldMap.City c = new WorldMap.City(a.minX << 4, a.minZ << 4, (a.maxX << 4) + 15, (a.maxZ << 4) + 15,
                    (a.maxX - a.minX + 1) * (a.maxZ - a.minZ + 1));
            if (a.tipo.zona().equals("PUEBLO")) d.towns.add(c);
            else d.cities.add(c);
        }
        return pl;
    }

    /** El plano recién calculado queda listo sin volver a calcularlo. */
    static void recordar(ServerLevel level, Plano p) {
        synchronized (PlanoMundo.class) {
            cache = p;
            cacheSeed = level.getSeed();
            FencePlanner.planoAgua = p;
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        cache = null;
        modo = null;
        repCache = null;
        repPlano = null;
        FencePlanner.planoAgua = null;
    }

    // ------------------------------------------------------------------ consultas para LostCitiesCompat

    /**
     * El chunk en el formato de siempre (como si fuera de Lost Cities). El tipo es imcraftprof:&lt;clave&gt; del
     * edificio (en los de varios chunks, &lt;clave&gt;&lt;x&gt;&lt;z&gt; como en Lost Cities), así trabajo, casas de inicio y
     * vehículos lo reconocen; plazas y patios no son edificio.
     */
    static LostCitiesCompat.Chunk chunk(Plano p, int cx, int cz) {
        Plano.Info i = p.info(cx, cz);
        if (i == null) return new LostCitiesCompat.Chunk(false, 0, 0, "", 0, LostCitiesCompat.Chunk.NONE, LostCitiesCompat.Chunk.NONE, "", null);
        Plano.Asentamiento a = p.asentamiento(i.asentamiento());
        String type = "";
        int floors = 0, cellars = 0;
        if (i.celda() == Plano.Celda.LOTE) {
            Reparto.Pieza pz = reparto(p).en(cx, cz);
            Reparto.Edificio e = pz == null ? null : pz.edificio();
            if (e != null && e.ruta().startsWith("catalogo/")) {
                type = "imcraftprof:" + e.clave() + (pz.w() * pz.h() > 1 ? "" + (cx - pz.x()) + (cz - pz.z()) : "");
                floors = 1;
                cellars = e.sotano() > 0 ? 1 : 0;
            }
        }
        return new LostCitiesCompat.Chunk(true, floors, cellars, type, a.radio * 16f, a.cx, a.cz,
                "plano:" + a.id + ":" + a.tipo.name().toLowerCase(), a.tipo.zona());
    }

    // ------------------------------------------------------------------ reparto de edificios

    private static volatile Reparto repCache;
    private static volatile Plano repPlano;
    private static volatile List<Reparto.Edificio> catalogo;

    /** Qué edificio va en cada lote del plano (se calcula una vez por plano). */
    public static Reparto reparto(Plano p) {
        Reparto r = repCache;
        if (r != null && repPlano == p) return r;
        synchronized (PlanoMundo.class) {
            if (repCache != null && repPlano == p) return repCache;
            long t0 = System.currentTimeMillis();
            repCache = new Reparto(p, catalogo());
            repPlano = p;
            LOG.info("Reparto de edificios en {} ms", System.currentTimeMillis() - t0);
            return repCache;
        }
    }

    /** Los .nbt que se pueden poner: el catálogo (catalogo.json) y las plazas de espacio público. */
    static List<Reparto.Edificio> catalogo() {
        List<Reparto.Edificio> c = catalogo;
        if (c != null) return c;
        List<Reparto.Edificio> l = new ArrayList<>();
        try (InputStream in = PlanoMundo.class.getResourceAsStream("/data/imcraftprof/catalogo.json")) {
            if (in != null)
                for (JsonElement el : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                    JsonObject o = el.getAsJsonObject();
                    l.add(new Reparto.Edificio("catalogo/" + o.get("clave").getAsString(), o.get("ancho").getAsInt(),
                            o.get("fondo").getAsInt(), o.get("sotano").getAsInt()));
                }
        } catch (Exception e) {
            LOG.error("No se pudo leer catalogo.json", e);
        }
        // tamaños de structures/espacio_publico (múltiplos de 16)
        l.add(new Reparto.Edificio("espacio_publico/zocalo", 48, 48, 0));
        l.add(new Reparto.Edificio("espacio_publico/plaza_kiosco", 32, 32, 0));
        l.add(new Reparto.Edificio("espacio_publico/plazuela_fuente", 16, 16, 0));
        catalogo = List.copyOf(l);
        return catalogo;
    }

    /** Lugar del plano a partir del estilo "plano:id:tipo", o null. */
    static Plano.Asentamiento deEstilo(ServerLevel level, String style) {
        if (style == null || !style.startsWith("plano:")) return null;
        Plano p = get(level);
        if (p == null) return null;
        try {
            return p.asentamiento(Integer.parseInt(style.split(":")[1]));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private PlanoMundo() {}
}
