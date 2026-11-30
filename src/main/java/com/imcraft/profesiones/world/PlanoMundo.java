package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.plano.Plano;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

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
            long t0 = System.currentTimeMillis();
            cache = Plano.generar(level.getSeed(), pr);
            cacheSeed = level.getSeed();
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
        FencePlanner agua = new FencePlanner(level);
        p.agua = agua::water;
        long t0 = System.currentTimeMillis();
        Plano pl = Plano.generar(level.getSeed(), p);
        d.gen = PROPIA;
        d.planoFijos = pl.fijos();
        d.planoSalidas = p.salidas;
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
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        cache = null;
        modo = null;
    }

    // ------------------------------------------------------------------ consultas para LostCitiesCompat

    /** El chunk en el formato de siempre (como si fuera de Lost Cities). */
    static LostCitiesCompat.Chunk chunk(Plano p, int cx, int cz) {
        Plano.Info i = p.info(cx, cz);
        if (i == null) return new LostCitiesCompat.Chunk(false, 0, 0, "", 0, LostCitiesCompat.Chunk.NONE, LostCitiesCompat.Chunk.NONE, "", null);
        Plano.Asentamiento a = p.asentamiento(i.asentamiento());
        boolean lote = i.celda() == Plano.Celda.LOTE;
        String type = lote ? "imcraftprof:lote/" + i.anillo().name().toLowerCase() : "";
        return new LostCitiesCompat.Chunk(true, lote ? 1 : 0, 0, type, a.radio * 16f, a.cx, a.cz,
                "plano:" + a.id + ":" + a.tipo.name().toLowerCase(), a.tipo.zona());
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
