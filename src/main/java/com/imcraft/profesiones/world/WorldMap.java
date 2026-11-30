package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mapa cerrado: calcula una vez por mundo el cuadro que encierra las ciudades más cercanas al spawn (o, con el
 * plano propio, traza ahí los pueblos, ciudades y carreteras: {@link PlanoMundo}), pone ahí
 * el borde del mundo (unos bloques detrás del cerco) y planea dónde van las estructuras propias del campo:
 * puestos del cerco, bases militares, ranchos y pueblitos. Las coloca {@link CampoPlacer} al cargarse sus chunks.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class WorldMap {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/mapa");
    /** El borde de Minecraft queda estos bloques afuera del cerco. */
    public static final int BORDER_BEHIND = 8;
    /** Tamaños de las plantillas (data/imcraftprof/campo.json, tools/campo.py). */
    public static final Map<String, int[]> SIZES = Map.of(
            "rancho", new int[]{44, 36}, "pueblito", new int[]{64, 48}, "base_militar", new int[]{64, 64}, "puesto", new int[]{12, 12});

    /** Una ciudad (mancha de chunks de ciudad conectados): rectángulo en bloques y cuántos chunks tiene. */
    public record City(int minX, int minZ, int maxX, int maxZ, int chunks) {
        public int centerX() { return (minX + maxX) / 2; }
        public int centerZ() { return (minZ + maxZ) / 2; }
    }

    public static long pack(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    /** ¿Este punto queda dentro del cerco (con un margen)? */
    public static boolean inside(Data d, int x, int z, int margin) {
        return !d.computed || d.half <= 0
                || (Math.abs(x - d.cx) <= d.half - margin && Math.abs(z - d.cz) <= d.half - margin);
    }

    /** Una estructura planeada. rot: 0 norte, 1 este, 2 sur, 3 oeste (hacia dónde mira su frente). */
    public record Planned(int id, String type, int x, int z, int rot) {
        public int[] size() {
            int[] s = SIZES.getOrDefault(type, new int[]{16, 16});
            return rot % 2 == 0 ? s : new int[]{s[1], s[0]};
        }

        public int minChunkX() { return x >> 4; }
        public int minChunkZ() { return z >> 4; }
        public int maxChunkX() { return (x + size()[0] - 1) >> 4; }
        public int maxChunkZ() { return (z + size()[1] - 1) >> 4; }
    }

    /** true mientras se calcula el mapa en segundo plano. */
    private static volatile boolean working;
    /** Avance del cálculo (0..1) y etapa, para la barra de los jugadores. */
    private static volatile float progress;
    private static volatile String stage = "";
    private static net.minecraft.server.level.ServerBossEvent bar;

    private static void progress(float p, String what) {
        progress = Math.max(0f, Math.min(1f, p));
        stage = what;
    }

    public static float progress() { return progress; }
    public static String stage() { return stage; }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        if (!working) {
            if (bar != null) {
                bar.removeAllPlayers();
                bar = null;
            }
            return;
        }
        if (event.getServer().getTickCount() % 10 != 0) return;
        if (bar == null) {
            bar = new net.minecraft.server.level.ServerBossEvent(net.minecraft.network.chat.Component.literal("Preparando el mapa"),
                    net.minecraft.world.BossEvent.BossBarColor.GREEN, net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
        }
        for (var p : event.getServer().getPlayerList().getPlayers()) bar.addPlayer(p);
        bar.setProgress(progress);
        bar.setName(net.minecraft.network.chat.Component.literal("Preparando el mapa: " + Math.round(progress * 100) + "% · " + stage));
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        var server = event.getServer();
        ServerLevel level = server.overworld();
        Data d = Data.get(level);
        PlanoMundo.fijarModo(d.computed ? PlanoMundo.PROPIA.equals(d.gen)
                : PlanoMundo.configPropia() && !"apagado".equalsIgnoreCase(KitConfig.settings().mapa_modo));
        if (d.computed) {
            applyBorder(level, d);
            return;
        }
        if (working) return;
        working = true;
        // en segundo plano: buscar ciudades y trazar el cerco puede tardar; el juego sigue mientras tanto
        progress(0, "buscando ciudades");
        Thread t = new Thread(() -> {
            long t0 = System.currentTimeMillis();
            Data tmp = new Data();
            try {
                compute(level, tmp);
            } catch (Throwable ex) {
                LOG.warn("No se pudo calcular el mapa cerrado; se usa el tamaño fijo", ex);
                calculando = null;
                PlanoMundo.fijarModo(false);
                tmp = new Data();
                BlockPos sp = level.getSharedSpawnPos();
                tmp.cx = sp.getX();
                tmp.cz = sp.getZ();
                tmp.half = Math.max(64, KitConfig.settings().mapa_tamano_fijo / 2);
            }
            Data done = tmp;
            com.imcraft.profesiones.world.plano.Plano hecho = calculando;
            calculando = null;
            long secs = (System.currentTimeMillis() - t0) / 1000;
            server.execute(() -> {
                d.copyFrom(done);
                d.computed = true;
                d.setDirty();
                if (hecho != null) PlanoMundo.recordar(level, hecho);
                working = false;
                applyBorder(level, d);
                LOG.info("Mapa calculado en {} s", secs);
                for (var p : server.getPlayerList().getPlayers())
                    if (!com.imcraft.profesiones.server.PlayerData.hasChosen(p)) com.imcraft.profesiones.server.PlayerData.openScreen(p);
                for (var p : server.getPlayerList().getPlayers())
                    if (p.hasPermissions(2)) p.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "[OP] Mapa listo (" + (2 * d.half + 1) + " bloques de lado, " + d.cities.size() + " ciudades). /imcraft mapa")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
            });
        }, "ImCraft-mapa");
        t.setDaemon(true);
        t.start();
    }

    /** ¿Se está calculando el mapa? (las ciudades de inicio esperan) */
    public static boolean pending(ServerLevel level) {
        return working || (!Data.get(level).computed && !"apagado".equalsIgnoreCase(KitConfig.settings().mapa_modo));
    }

    public static Data data(ServerLevel level) {
        return Data.get(level);
    }

    /** ¿Hay mapa cerrado en este mundo? */
    public static boolean active(ServerLevel level) {
        Data d = Data.get(level);
        return d.computed && d.half > 0;
    }

    private static void applyBorder(ServerLevel level, Data d) {
        if (d.half <= 0) return;
        var border = level.getWorldBorder();
        border.setCenter(d.cx + 0.5, d.cz + 0.5);
        border.setSize(2.0 * (Math.max(d.half, d.reach) + BORDER_BEHIND) + 1);
        LOG.info("Mapa cerrado: centro {} {}, {} bloques de lado (cerco a {} del centro)", d.cx, d.cz, 2 * d.half + 1, d.half);
    }

    // ------------------------------------------------------------------ cálculo

    private static void compute(ServerLevel level, Data d) {
        KitConfig.Ajustes s = KitConfig.settings();
        BlockPos spawn = level.getSharedSpawnPos();
        d.cx = spawn.getX();
        d.cz = spawn.getZ();
        String mode = s.mapa_modo == null ? "ciudades" : s.mapa_modo.toLowerCase();
        int half;
        boolean propia = !mode.equals("apagado") && PlanoMundo.configPropia();
        if (mode.equals("apagado")) {
            half = 0;
        } else if (propia) {
            half = Math.max(64, s.plano_lado / 2);
            progress(0.05f, "trazando pueblos y carreteras");
        } else if (mode.equals("fijo") || !LostCitiesCompat.active(level)) {
            half = Math.max(64, s.mapa_tamano_fijo / 2);
        } else {
            half = halfFromCities(level, d, s);
        }
        if (half > 0) half = Math.max(s.mapa_tamano_min / 2, Math.min(s.mapa_tamano_max / 2, half));
        d.half = half;
        d.gen = propia ? PlanoMundo.PROPIA : PlanoMundo.LOSTCITIES;
        if (half > 0 && propia) calculando = PlanoMundo.calcular(level, d, s);
        if (half > 0) plan(level, d, s);
    }

    /**
     * Medio lado del cuadro que deja adentro las N ciudades más cercanas, completas, más el margen.
     * Una "ciudad" es una mancha de chunks de ciudad conectados (se toleran huecos de 1 chunk: avenidas, ríos).
     */
    private static int halfFromCities(ServerLevel level, Data d, KitConfig.Ajustes s) {
        int sx = d.cx, sz = d.cz;
        int wanted = Math.max(1, s.mapa_ciudades);
        int radius = Math.max(64, Math.max(s.radio_busqueda_ciudades, s.mapa_tamano_max / 2) / 16);
        int csx = sx >> 4, csz = sz >> 4;
        Set<Long> seen = new HashSet<>();
        int step = 3;
        long deadline = System.currentTimeMillis() + 120_000;    // nunca más de dos minutos buscando
        outer:
        for (int r = 0; r <= radius; r += step) {
            for (int dx = -r; dx <= r; dx += step)
                for (int dz = -r; dz <= r; dz += step) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int cx = csx + dx, cz = csz + dz;
                    if (System.currentTimeMillis() > deadline) {
                        LOG.warn("Búsqueda de ciudades cortada por tiempo: {} encontradas", d.cities.size());
                        break outer;
                    }
                    if (seen.contains(net.minecraft.world.level.ChunkPos.asLong(cx, cz)) || !isCity(level, cx, cz)) continue;
                    City c = blob(level, cx, cz, seen);
                    if (c == null) continue;
                    CityNames.Place pl = CityNames.near(level, c.centerX(), c.centerZ());
                    boolean pueblo = pl != null ? pl.zone() == Zones.Zone.PUEBLO : c.chunks() < s.mapa_ciudad_min_chunks;
                    if (pueblo || c.chunks() < s.mapa_ciudad_min_chunks) {
                        // pueblo: existe, pero no cuenta para las ciudades del mapa
                        if (Math.max(Math.abs(c.centerX() - sx), Math.abs(c.centerZ() - sz)) < Math.max(400, radius * 16))
                            d.towns.add(c);
                        continue;
                    }
                    d.cities.add(c);
                    progress(0.6f * d.cities.size() / wanted, "ciudades: " + d.cities.size() + " de " + wanted);
                    if (d.cities.size() >= wanted) break outer;
                }
        }
        if (d.cities.isEmpty()) {
            LOG.info("No se encontraron ciudades: mapa de tamaño fijo");
            return Math.max(64, s.mapa_tamano_fijo / 2);
        }
        int half = 0;
        for (City c : d.cities) {
            half = Math.max(half, Math.max(Math.abs(c.minX - sx), Math.abs(c.maxX - sx)));
            half = Math.max(half, Math.max(Math.abs(c.minZ - sz), Math.abs(c.maxZ - sz)));
        }
        LOG.info("Mapa cerrado: {} ciudades dentro y {} pueblos", d.cities.size(), d.towns.size());
        int max = s.mapa_tamano_max / 2;
        if (half + s.mapa_margen > max) LOG.warn("Las ciudades no caben en mapa_tamano_max ({}): el cerco cortará alguna", s.mapa_tamano_max);
        return half + Math.max(0, s.mapa_margen);
    }

    /** Plano propio que se está calculando (todavía no guardado en el mundo). */
    private static volatile com.imcraft.profesiones.world.plano.Plano calculando;

    private static boolean isCity(ServerLevel level, int cx, int cz) {
        var p = calculando;
        if (p != null) return p.info(cx, cz) != null;
        return LostCitiesCompat.isCity(level, cx, cz);
    }

    /** ¿Pasa una carretera o camino del plano propio por este chunk? */
    private static boolean road(int cx, int cz) {
        var p = calculando;
        return p != null && !p.caminosEn(cx, cz).isEmpty();
    }

    /** Rellena la mancha de ciudad desde un chunk. Null si es muy chica (menos de 12 chunks). */
    private static City blob(ServerLevel level, int cx, int cz, Set<Long> seen) {
        java.util.ArrayDeque<long[]> open = new java.util.ArrayDeque<>();
        open.add(new long[]{cx, cz});
        seen.add(net.minecraft.world.level.ChunkPos.asLong(cx, cz));
        int minX = cx, maxX = cx, minZ = cz, maxZ = cz, n = 0;
        while (!open.isEmpty() && n < 6000) {
            long[] c = open.poll();
            n++;
            int x = (int) c[0], z = (int) c[1];
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > 2 || (dx == 0 && dz == 0)) continue;
                    long k = net.minecraft.world.level.ChunkPos.asLong(x + dx, z + dz);
                    if (seen.contains(k)) continue;
                    if (!isCity(level, x + dx, z + dz)) continue;
                    seen.add(k);
                    open.add(new long[]{x + dx, z + dz});
                }
        }
        if (n < 12) return null;
        return new City(minX << 4, minZ << 4, (maxX << 4) + 15, (maxZ << 4) + 15, n);
    }

    // ------------------------------------------------------------------ plan de estructuras

    private static void plan(ServerLevel level, Data d, KitConfig.Ajustes s) {
        RandomSource r = RandomSource.create(level.getSeed() ^ 0x4D41504CL);
        int id = 0;
        int x0 = d.cx - d.half, x1 = d.cx + d.half, z0 = d.cz - d.half, z1 = d.cz + d.half;
        // traza del cerco alrededor del agua (ríos: puente; lagos: rodear; mar: por la orilla)
        if (s.cerco) {
            long tFence = System.currentTimeMillis();
            FencePlanner fp = new FencePlanner(level);
            int L = 2 * d.half;
            progress(0.6f, "cerco: lado norte");
            fp.side(x0, z0, 1, 0, 0, 1, L);        // norte
            progress(0.69f, "cerco: lado sur");
            fp.side(x0, z1, 1, 0, 0, -1, L);       // sur
            progress(0.78f, "cerco: lado oeste");
            fp.side(x0, z0, 0, 1, 1, 0, L);        // oeste
            progress(0.87f, "cerco: lado este");
            fp.side(x1, z0, 0, 1, -1, 0, L);       // este
            progress(0.95f, "ranchos y bases");
            for (long[] k : fp.skip) d.skip.add(pack((int) k[0], (int) k[1]));
            d.extra.addAll(fp.extra);
            for (int[] e : fp.extra) d.reach = Math.max(d.reach, Math.max(Math.abs(e[0] - d.cx), Math.abs(e[1] - d.cz)));
            for (int[] p : fp.posts) d.planned.add(new Planned(id++, "puesto", p[0] - 6, p[1] - 6, 0));
            LOG.info("Cerco: {} columnas de desvío o puente ({}) en {} s", fp.extra.size(), fp.stats(),
                    (System.currentTimeMillis() - tFence) / 1000);
        }
        // puestos del cerco, por dentro, con el frente hacia afuera
        if (s.cerco) {
            int every = Math.max(64, s.cerco_puesto_cada);
            for (int t = every / 2; t < 2 * d.half - 16; t += every) {
                d.planned.add(new Planned(id++, "puesto", x0 + t, z0 + 2, 0));            // lado norte
                d.planned.add(new Planned(id++, "puesto", x0 + t, z1 - 2 - 11, 2));       // lado sur
                d.planned.add(new Planned(id++, "puesto", x1 - 2 - 11, z0 + t, 1));       // lado este
                d.planned.add(new Planned(id++, "puesto", x0 + 2, z0 + t, 3));            // lado oeste
            }
        }
        // bases militares: cerca del cerco, lejos de ciudades y entre ellas; nunca sobre agua
        FencePlanner wet = new FencePlanner(level);
        List<int[]> taken = new ArrayList<>();
        int wetRejected = 0;
        for (int b = 0; b < s.bases_militares; b++) {
            for (int tries = 0; tries < 60; tries++) {
                int side = r.nextInt(4);
                int along = -d.half + 100 + r.nextInt(Math.max(1, 2 * d.half - 264));
                int in = 40 + r.nextInt(60);
                int bx, bz, rot;
                switch (side) {
                    case 0 -> { bx = d.cx + along; bz = z0 + in; rot = 2; }
                    case 1 -> { bx = x1 - in - 64; bz = d.cz + along; rot = 3; }
                    case 2 -> { bx = d.cx + along; bz = z1 - in - 64; rot = 0; }
                    default -> { bx = x0 + in; bz = d.cz + along; rot = 1; }
                }
                if (!clear(level, bx, bz, 64, 64, taken)) continue;
                if (wetShare(wet, bx, bz, 64, 64) > DRY_PLAN) {
                    wetRejected++;
                    continue;
                }
                Planned p = new Planned(id++, "base_militar", bx, bz, rot);
                d.planned.add(p);
                taken.add(new int[]{bx, bz, 64, 64});
                break;
            }
        }
        // ranchos y pueblitos: un intento por región
        if (s.campo_estructuras) {
            int reg = Math.max(8, s.campo_region) * 16;
            for (int rx = x0 + 64; rx + 64 < x1; rx += reg)
                for (int rz = z0 + 64; rz + 64 < z1; rz += reg) {
                    if (r.nextDouble() >= s.ranchos_probabilidad) continue;
                    String type = "rancho";      // los pueblos ahora son ciudades chicas con casas rurales
                    for (int tries = 0; tries < 4; tries++) {     // hasta 4 lugares en la región (por agua o ciudad)
                        int rot = r.nextInt(4);
                        int[] sz = SIZES.get(type);
                        int w = rot % 2 == 0 ? sz[0] : sz[1], dep = rot % 2 == 0 ? sz[1] : sz[0];
                        int px = rx + r.nextInt(Math.max(1, reg - w - 16)), pz = rz + r.nextInt(Math.max(1, reg - dep - 16));
                        if (px + w > x1 - 40 || pz + dep > z1 - 40) continue;
                        if (!clear(level, px, pz, w, dep, taken)) continue;
                        if (wetShare(wet, px, pz, w, dep) > DRY_PLAN) {
                            wetRejected++;
                            continue;
                        }
                        d.planned.add(new Planned(id++, type, px, pz, rot));
                        taken.add(new int[]{px, pz, w, dep});
                        break;
                    }
                }
        }
        long bases = d.planned.stream().filter(p -> p.type().equals("base_militar")).count();
        LOG.info("Mapa cerrado: {} estructuras planeadas ({} bases militares de {}); {} lugares descartados por agua",
                d.planned.size(), bases, s.bases_militares, wetRejected);
    }

    /** Agua permitida al planear (proporción del área). */
    static final double DRY_PLAN = 0.1;

    /** Proporción de agua en el área (muestras cada 8 bloques). No necesita chunks cargados. */
    static double wetShare(FencePlanner wet, int x, int z, int w, int dep) {
        int n = 0, water = 0;
        for (int i = 0; i <= w; i += 8)
            for (int j = 0; j <= dep; j += 8) {
                n++;
                if (wet.water(x + Math.min(i, w - 1), z + Math.min(j, dep - 1))) water++;
            }
        return n == 0 ? 0 : (double) water / n;
    }

    /** Lugar seco cercano para una estructura (espiral cada 24 bloques hasta 'max'), o null. */
    static int[] dryNear(ServerLevel level, Data d, FencePlanner wet, Planned p, int max) {
        int[] sz = p.size();
        List<int[]> taken = new ArrayList<>();
        for (Planned o : d.planned)
            if (o.id() != p.id() && !o.type().equals("puesto")) taken.add(new int[]{o.x(), o.z(), o.size()[0], o.size()[1]});
        for (int rad = 24; rad <= max; rad += 24)
            for (int k = 0; k < 16; k++) {
                double a = Math.PI * 2 * k / 16;
                int x = p.x() + (int) Math.round(Math.cos(a) * rad), z = p.z() + (int) Math.round(Math.sin(a) * rad);
                if (!inside(d, x, z, 40) || !inside(d, x + sz[0], z + sz[1], 40)) continue;
                if (wetShare(wet, x, z, sz[0], sz[1]) > DRY_PLAN) continue;
                if (!clear(level, x, z, sz[0], sz[1], taken)) continue;
                return new int[]{x, z};
            }
        return null;
    }

    /** Sin ciudad en el área (y 2 chunks alrededor) ni encima de otra estructura planeada. */
    private static boolean clear(ServerLevel level, int x, int z, int w, int dep, List<int[]> taken) {
        for (int[] t : taken)
            if (x < t[0] + t[2] + 32 && t[0] < x + w + 32 && z < t[1] + t[3] + 32 && t[1] < z + dep + 32) return false;
        for (int cx = (x >> 4) - 2; cx <= ((x + w) >> 4) + 2; cx++)
            for (int cz = (z >> 4) - 2; cz <= ((z + dep) >> 4) + 2; cz++)
                if (isCity(level, cx, cz) || road(cx, cz)) return false;
        return true;
    }

    // ------------------------------------------------------------------ guardado

    public static final class Data extends SavedData {
        public volatile boolean computed;
        /** Quién hizo las ciudades: "propia" (plano del mod) o "lostcities". Vacío en mundos de antes de 4.0. */
        public String gen = "";
        /** Plano propio: lugares {tipo, cx, cz, radio, ...} y salidas al cerco. */
        public int[] planoFijos;
        public int planoSalidas;
        /** Ríos y lagos del plano propio (0 en mundos con el agua del generador). */
        public int planoRios, planoLagos;
        public int cx, cz, half;
        /** Hasta dónde llega el cerco desviado (lagos rodeados por fuera): el borde lo abarca. */
        public int reach;
        public final List<City> cities = new ArrayList<>();
        /** Pueblos (manchas chicas) encontrados mientras se buscaban las ciudades. */
        public final List<City> towns = new ArrayList<>();
        /** Columnas de la línea recta sin cerco (las reemplazan desvíos o puentes). */
        public final Set<Long> skip = new HashSet<>();
        /** Desvíos y puentes: {x, z, tipo}. */
        public final List<int[]> extra = new ArrayList<>();
        private Map<Long, List<int[]>> extraByChunk;

        public List<int[]> extraAt(int chunkX, int chunkZ) {
            if (extraByChunk == null) {
                extraByChunk = new HashMap<>();
                for (int[] e : extra)
                    extraByChunk.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(e[0] >> 4, e[1] >> 4), k -> new ArrayList<>()).add(e);
            }
            return extraByChunk.getOrDefault(net.minecraft.world.level.ChunkPos.asLong(chunkX, chunkZ), List.of());
        }
        public final List<Planned> planned = new ArrayList<>();
        public final Set<Integer> placed = new HashSet<>();
        private Map<Long, List<Planned>> byChunk;

        public static Data get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_mapa");
        }

        /** Estructuras que tocan este chunk. */
        /** Cambia de lugar una estructura planeada (la vieja se quita); devuelve la nueva. */
        public Planned move(Planned p, int x, int z) {
            int next = 0;
            for (Planned o : planned) next = Math.max(next, o.id() + 1);
            Planned n = new Planned(next, p.type(), x, z, p.rot());
            planned.remove(p);
            planned.add(n);
            byChunk = null;
            setDirty();
            return n;
        }

        public List<Planned> at(int chunkX, int chunkZ) {
            if (byChunk == null) {
                byChunk = new HashMap<>();
                for (Planned p : planned)
                    for (int x = p.minChunkX(); x <= p.maxChunkX(); x++)
                        for (int z = p.minChunkZ(); z <= p.maxChunkZ(); z++)
                            byChunk.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(x, z), k -> new ArrayList<>()).add(p);
            }
            return byChunk.getOrDefault(net.minecraft.world.level.ChunkPos.asLong(chunkX, chunkZ), List.of());
        }

        void copyFrom(Data o) {
            cx = o.cx;
            cz = o.cz;
            half = o.half;
            reach = o.reach;
            gen = o.gen;
            planoFijos = o.planoFijos;
            planoSalidas = o.planoSalidas;
            planoRios = o.planoRios;
            planoLagos = o.planoLagos;
            cities.clear();
            cities.addAll(o.cities);
            towns.clear();
            towns.addAll(o.towns);
            planned.clear();
            planned.addAll(o.planned);
            skip.clear();
            skip.addAll(o.skip);
            extra.clear();
            extra.addAll(o.extra);
            byChunk = null;
            extraByChunk = null;
        }

        static Data load(CompoundTag t) {
            Data d = new Data();
            d.computed = t.getBoolean("calculado");
            d.cx = t.getInt("cx");
            d.cz = t.getInt("cz");
            d.half = t.getInt("medio");
            for (Tag e : t.getList("planeadas", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) e;
                d.planned.add(new Planned(c.getInt("id"), c.getString("tipo"), c.getInt("x"), c.getInt("z"), c.getInt("rot")));
            }
            for (int i : t.getIntArray("puestas")) d.placed.add(i);
            d.reach = t.getInt("alcance");
            d.gen = t.getString("generacion");
            if (t.contains("plano_lugares")) d.planoFijos = t.getIntArray("plano_lugares");
            d.planoSalidas = t.getInt("plano_salidas");
            d.planoRios = t.getInt("plano_rios");
            d.planoLagos = t.getInt("plano_lagos");
            for (long k : t.getLongArray("sin_cerco")) d.skip.add(k);
            int[] ex = t.getIntArray("desvios");
            for (int i = 0; i + 2 < ex.length; i += 3) d.extra.add(new int[]{ex[i], ex[i + 1], ex[i + 2]});
            for (Tag e : t.getList("ciudades", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) e;
                d.cities.add(new City(c.getInt("x0"), c.getInt("z0"), c.getInt("x1"), c.getInt("z1"), c.getInt("chunks")));
            }
            for (Tag e : t.getList("pueblos", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) e;
                d.towns.add(new City(c.getInt("x0"), c.getInt("z0"), c.getInt("x1"), c.getInt("z1"), c.getInt("chunks")));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag t) {
            t.putBoolean("calculado", computed);
            t.putInt("cx", cx);
            t.putInt("cz", cz);
            t.putInt("medio", half);
            ListTag l = new ListTag();
            for (Planned p : planned) {
                CompoundTag c = new CompoundTag();
                c.putInt("id", p.id());
                c.putString("tipo", p.type());
                c.putInt("x", p.x());
                c.putInt("z", p.z());
                c.putInt("rot", p.rot());
                l.add(c);
            }
            t.put("planeadas", l);
            t.putIntArray("puestas", placed.stream().mapToInt(Integer::intValue).toArray());
            t.putInt("alcance", reach);
            t.putString("generacion", gen == null ? "" : gen);
            if (planoFijos != null) t.putIntArray("plano_lugares", planoFijos);
            t.putInt("plano_salidas", planoSalidas);
            t.putInt("plano_rios", planoRios);
            t.putInt("plano_lagos", planoLagos);
            t.putLongArray("sin_cerco", skip.stream().mapToLong(Long::longValue).toArray());
            int[] ex = new int[extra.size() * 3];
            for (int i = 0; i < extra.size(); i++) System.arraycopy(extra.get(i), 0, ex, i * 3, 3);
            t.putIntArray("desvios", ex);
            ListTag cl = new ListTag();
            for (City c : cities) {
                CompoundTag ct = new CompoundTag();
                ct.putInt("x0", c.minX);
                ct.putInt("z0", c.minZ);
                ct.putInt("x1", c.maxX);
                ct.putInt("z1", c.maxZ);
                ct.putInt("chunks", c.chunks);
                cl.add(ct);
            }
            t.put("ciudades", cl);
            ListTag tl = new ListTag();
            for (City c : towns) {
                CompoundTag ct = new CompoundTag();
                ct.putInt("x0", c.minX);
                ct.putInt("z0", c.minZ);
                ct.putInt("x1", c.maxX);
                ct.putInt("z1", c.maxZ);
                ct.putInt("chunks", c.chunks);
                tl.add(ct);
            }
            t.put("pueblos", tl);
            return t;
        }
    }

    private WorldMap() {}
}
