package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.plano.Calles;
import com.imcraft.profesiones.world.plano.Caminos;
import com.imcraft.profesiones.world.plano.Plano;
import com.imcraft.profesiones.world.plano.Reparto;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Fase B de las ciudades propias: pinta calles y avenidas (Saros), carreteras, caminos, veredas y puentes, y pone
 * los edificios del catálogo en sus lotes ya girados hacia la calle. Va por chunk al cargarse; un edificio se pone
 * cuando todos sus chunks están cargados. Lo hecho se guarda en el mundo (imcraftprof_ciudades).
 *
 * Árboles: con limpiar_arboles_ciudad los quita {@link TreeCleaner} en toda la zona del lugar; sin ella, aquí solo
 * se quitan los que estorban (tronco sobre calle, camino, puente o donde va un edificio).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class CiudadPlacer {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/ciudades");
    private static final Queue<long[]> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int MAX_QUEUE = 8000, MAX_INTENTOS = 2000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Altura que se despeja sobre calles y caminos (hojas, ramas, lomitas). */
    private static final int LIBRE = 6;

    private static final Map<Integer, Integer> NIVELES = new HashMap<>();
    /** Altura del suelo de un mundo con terreno plano (la más común en todo el mapa); MIN_VALUE si no es plano. */
    private static Integer plano;
    private static FencePlanner agua;

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (QUEUE.size() < MAX_QUEUE) QUEUE.add(new long[]{event.getChunk().getPos().toLong(), 0});
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        QUEUE.clear();
        NIVELES.clear();
        agua = null;
        plano = null;
        Caminos.olvidar();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ServerLevel level = event.getServer().overworld();
        if (!PlanoMundo.propia(level)) {
            QUEUE.clear();
            return;
        }
        Plano pl = PlanoMundo.get(level);
        if (pl == null) return;                         // el mapa todavía se calcula: esperar
        Reparto rep = PlanoMundo.reparto(pl);
        Data d = Data.get(level);
        long hasta = System.nanoTime() + 4_000_000L;
        int n = QUEUE.size();
        boolean edificio = false;
        for (int i = 0; i < n && System.nanoTime() < hasta; i++) {
            long[] e = QUEUE.poll();
            if (e == null) break;
            ChunkPos cp = new ChunkPos(e[0]);
            try {
                Resultado r = procesar(level, pl, rep, d, cp, !edificio);
                if (r == Resultado.EDIFICIO) edificio = true;    // un edificio por tick, como mucho
                if (r == Resultado.ESPERA && e[1] < MAX_INTENTOS && level.hasChunk(cp.x, cp.z)) QUEUE.add(new long[]{e[0], e[1] + 1});
            } catch (RuntimeException ex) {
                LOG.warn("Error al poner la ciudad en el chunk {}", cp, ex);
                d.hechos.add(cp.toLong());
                d.setDirty();
            }
        }
        // respaldo: cada 5 s, lo pendiente cerca de cada jugador
        if (event.getServer().getTickCount() % 100 == 0 && QUEUE.size() < 200) {
            for (var p : level.players()) {
                ChunkPos c = p.chunkPosition();
                for (int dx = -6; dx <= 6; dx++)
                    for (int dz = -6; dz <= 6; dz++) {
                        int cx = c.x + dx, cz = c.z + dz;
                        if (!level.hasChunk(cx, cz)) continue;
                        if (d.hechos.contains(ChunkPos.asLong(cx, cz)) && (pl.aguas == null || !pl.aguas.enChunk(cx, cz)
                                || d.aguaHecha.contains(ChunkPos.asLong(cx, cz)))) continue;
                        boolean agua = pl.aguas != null && pl.aguas.enChunk(cx, cz) && !d.aguaHecha.contains(ChunkPos.asLong(cx, cz));
                        if (agua || pl.info(cx, cz) != null || !pl.caminosEn(cx, cz).isEmpty() || !pl.veredasEn(cx, cz).isEmpty())
                            QUEUE.add(new long[]{ChunkPos.asLong(cx, cz), 0});
                    }
            }
        }
    }

    /** ¿Ya está listo el chunk? (calle pintada, edificio puesto o nada que poner). Para vehículos y árboles. */
    public static boolean listo(ServerLevel level, int cx, int cz) {
        Plano pl = PlanoMundo.get(level);
        if (pl == null) return false;
        Data d = Data.get(level);
        long k = ChunkPos.asLong(cx, cz);
        if (pl.aguas != null && pl.aguas.enChunk(cx, cz) && !d.aguaHecha.contains(k)) return false;
        if (pl.info(cx, cz) == null && pl.caminosEn(cx, cz).isEmpty() && pl.veredasEn(cx, cz).isEmpty()) return true;
        return d.hechos.contains(k);
    }

    private enum Resultado { NADA, HECHO, EDIFICIO, ESPERA }

    private static Resultado procesar(ServerLevel level, Plano pl, Reparto rep, Data d, ChunkPos cp, boolean puedeEdificio) {
        long k = cp.toLong();
        if (!level.hasChunk(cp.x, cp.z)) return Resultado.ESPERA;
        asegurarAgua(level, cp);                          // primero ríos y lagos: los puentes los necesitan
        if (d.hechos.contains(k)) return Resultado.NADA;
        Plano.Info i = pl.info(cp.x, cp.z);
        if (i == null) {
            if (pl.caminosEn(cp.x, cp.z).isEmpty() && pl.veredasEn(cp.x, cp.z).isEmpty()) return Resultado.NADA;
            caminos(level, pl, cp);
            TreeCleaner.limpiarCamino(level, cp);
            marcar(d, k);
            return Resultado.HECHO;
        }
        Plano.Asentamiento a = pl.asentamiento(i.asentamiento());
        switch (i.celda()) {
            case CALLE, AVENIDA -> {
                calle(level, pl, a, cp);
                marcar(d, k);
                return Resultado.HECHO;
            }
            case PATIO -> {
                patio(level, cp.x, cp.z, 1, 1, nivel(level, pl, a));
                marcar(d, k);
                return Resultado.HECHO;
            }
            default -> {
                Reparto.Pieza p = rep.en(cp.x, cp.z);
                if (p == null) {
                    patio(level, cp.x, cp.z, 1, 1, nivel(level, pl, a));
                    marcar(d, k);
                    return Resultado.HECHO;
                }
                for (int x = p.x(); x < p.x() + p.w(); x++)
                    for (int z = p.z(); z < p.z() + p.h(); z++) if (!level.hasChunk(x, z)) return Resultado.ESPERA;
                if (!puedeEdificio) return Resultado.ESPERA;
                // casa suelta (no da a una calle de la rejilla): a la altura de su propio terreno, con entrada al camino
                boolean suelta = (i.anillo() == Plano.Anillo.DISPERSA || i.anillo() == Plano.Anillo.COMERCIO) && p.w() == 1 && p.h() == 1 && lejos(pl, p);
                pieza(level, pl, a, p, suelta);
                for (int x = p.x(); x < p.x() + p.w(); x++)
                    for (int z = p.z(); z < p.z() + p.h(); z++) d.hechos.add(ChunkPos.asLong(x, z));
                d.setDirty();
                return Resultado.EDIFICIO;
            }
        }
    }

    /** ¿El frente de la pieza no da a una calle de la rejilla? */
    private static boolean lejos(Plano pl, Reparto.Pieza p) {
        int[][] d4 = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        Plano.Info n = pl.info(p.x() + d4[p.rot()][0], p.z() + d4[p.rot()][1]);
        return n == null || (n.celda() != Plano.Celda.CALLE && n.celda() != Plano.Celda.AVENIDA);
    }

    private static void marcar(Data d, long k) {
        d.hechos.add(k);
        d.setDirty();
    }

    // ------------------------------------------------------------------ ríos y lagos

    /**
     * Excava los ríos y lagos del plano en el chunk, si no se ha hecho (una vez por chunk). Lo llaman también el cerco,
     * las plantillas del campo y los vehículos, para que nada quede puesto antes del agua.
     */
    public static void asegurarAgua(ServerLevel level, ChunkPos cp) {
        if (!PlanoMundo.propia(level)) return;
        Plano pl = PlanoMundo.get(level);
        if (pl == null || pl.aguas == null || !pl.aguas.enChunk(cp.x, cp.z) || !level.hasChunk(cp.x, cp.z)) return;
        Data d = Data.get(level);
        if (!d.aguaHecha.add(cp.toLong())) return;
        d.setDirty();
        excavar(level, pl, cp);
    }

    private static void excavar(ServerLevel level, Plano pl, ChunkPos cp) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        // superficie del agua: un bloque abajo del suelo común del chunk (un hoyo de cueva no la baja)
        Integer fijo = alturaPlano(level, pl);
        int w = (fijo != null ? fijo : sueloChunk(level, cp)) - 1;
        BlockState agua = Blocks.WATER.defaultBlockState();
        int puestos = 0;
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int x = x0 + lx, z = z0 + lz;
                int h = pl.aguas.hondo(x, z);
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                if (h > 0) {
                    arboles(level, x, z, x, z);
                    // arriba del agua: aire (suelo, plantas, nieve)
                    for (int y = w + 1; y <= w + 8; y++) if (!level.getBlockState(p.set(x, y, z)).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                    for (int y = w; y > w - h; y--) level.setBlock(p.set(x, y, z), agua, FLAGS);
                    // fondo: arena, grava o arcilla; abajo se tapan las cuevas para que el agua no se vaya
                    int hsh = (x * 73856093 ^ z * 19349663) & 0x7fffffff;
                    BlockState fondo = (hsh % 20 < 12 ? Blocks.SAND : hsh % 20 < 17 ? Blocks.GRAVEL : Blocks.CLAY).defaultBlockState();
                    int yb = w - h;
                    level.setBlock(p.set(x, yb, z), fondo, FLAGS);
                    for (int y = yb - 1; y > yb - 8 && y > level.getMinBuildHeight(); y--) {
                        BlockState s = level.getBlockState(p.set(x, y, z));
                        if (s.isAir() || !s.getFluidState().isEmpty() || s.canBeReplaced()) level.setBlock(p, Blocks.STONE.defaultBlockState(), FLAGS);
                    }
                    puestos++;
                } else if (pl.aguas.distancia(x, z) <= 2) {
                    // orilla: tapar cuevas que se asomen junto al agua
                    for (int y = w; y > w - 8; y--) {
                        BlockState s = level.getBlockState(p.set(x, y, z));
                        if (s.isAir() || (!s.getFluidState().isEmpty() && !s.is(Blocks.WATER)) || s.canBeReplaced())
                            level.setBlock(p, (y == w ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), FLAGS);
                    }
                }
            }
        if (puestos > 0) LOG.debug("Agua en el chunk {}: {} columnas", cp, puestos);
    }

    // ------------------------------------------------------------------ niveles y suelo

    /** Nivel de la calle de un lugar (bloque de la superficie): mediana del terreno que da el generador en su centro. */
    /**
     * Altura del suelo del mundo si el terreno es plano: la más común de 49 puntos repartidos por el mapa (según el
     * generador). Así una cueva o un cañón, por grande que sea, no mueve la altura de calles, carreteras ni agua.
     * null si el terreno no es plano (menos de 70 % de los puntos a ±1 de esa altura).
     */
    static Integer alturaPlano(ServerLevel level, Plano pl) {
        if (plano != null) return plano == Integer.MIN_VALUE ? null : plano;
        var gen = level.getChunkSource().getGenerator();
        var rs = level.getChunkSource().randomState();
        Map<Integer, Integer> cuenta = new HashMap<>();
        int n = 0;
        for (int i = 0; i < 7; i++)
            for (int j = 0; j < 7; j++) {
                int x = pl.p.cx + (i - 3) * pl.p.half / 4, z = pl.p.cz + (j - 3) * pl.p.half / 4;
                int h = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1;
                cuenta.merge(h, 1, Integer::sum);
                n++;
            }
        int moda = cuenta.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
        int cerca = cuenta.getOrDefault(moda - 1, 0) + cuenta.get(moda) + cuenta.getOrDefault(moda + 1, 0);
        plano = cerca * 10 >= n * 7 ? moda : Integer.MIN_VALUE;
        LOG.info(plano == Integer.MIN_VALUE ? "Terreno con relieve: cada chunk usa su propio suelo" : "Terreno plano: suelo en y={}", moda);
        return plano == Integer.MIN_VALUE ? null : plano;
    }

    static int nivel(ServerLevel level, Plano pl, Plano.Asentamiento a) {
        Integer fijo = alturaPlano(level, pl);
        if (fijo != null) return fijo;
        return NIVELES.computeIfAbsent(a.id, id -> {
            var gen = level.getChunkSource().getGenerator();
            var rs = level.getChunkSource().randomState();
            int[] hs = new int[9];
            for (int k = 0; k < 9; k++) {
                int x = a.bloqueX() + (k % 3 - 1) * 24, z = a.bloqueZ() + (k / 3 - 1) * 24;
                hs[k] = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1;
            }
            Arrays.sort(hs);
            int n = Math.max(level.getSeaLevel() + 1, hs[4]);
            LOG.info("{}: nivel de la calle en y={}", a.etiqueta(), n);
            return n;
        });
    }

    /** Suelo común del chunk: mediana de 16 puntos de tierra (los hoyos, grutas y el agua no la mueven). */
    private static int sueloChunk(ServerLevel level, ChunkPos cp) {
        int[] hs = new int[16];
        int n = 0;
        for (int k = 0; k < 16; k++) {
            int[] g = suelo(level, cp.getMinBlockX() + 2 + (k % 4) * 4, cp.getMinBlockZ() + 2 + (k / 4) * 4);
            if (g[1] == 0) hs[n++] = g[0];
        }
        if (n == 0) return level.getSeaLevel() + 1;
        Arrays.sort(hs, 0, n);
        return hs[n / 2];
    }

    /** Bloque de la superficie (salta troncos, hojas y plantas). {y, 1 si es agua}. */
    private static int[] suelo(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
        while (p.getY() > level.getMinBuildHeight()) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.LOGS) || s.getBlock() instanceof LeavesBlock || (s.canBeReplaced() && s.getFluidState().isEmpty()) || s.isAir()) {
                p.move(Direction.DOWN);
                continue;
            }
            break;
        }
        return new int[]{p.getY(), level.getBlockState(p).getFluidState().isEmpty() ? 0 : 1};
    }

    /**
     * Deja la columna con 'arriba' en y: rellena con tierra (también agua) hasta abajo, y arriba despeja.
     * despejar: altura a despejar sobre y (terreno, plantas, hojas); los troncos naturales se quitan aparte.
     */
    private static void columna(ServerLevel level, int x, int z, int y, BlockState arriba, int despejar) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y - 1, z);
        for (int k = 0; k < 24 && p.getY() > level.getMinBuildHeight(); k++) {
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced() && !(s.getBlock() instanceof LeavesBlock) && !s.is(BlockTags.LOGS))
                break;
            level.setBlock(p, (k < 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), FLAGS);
            p.move(Direction.DOWN);
        }
        if (arriba != null) level.setBlock(p.set(x, y, z), arriba, FLAGS);
        int top = Math.max(y + despejar, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
        for (int yy = y + 1; yy <= Math.min(top, y + 48); yy++) {
            BlockState s = level.getBlockState(p.set(x, yy, z));
            if (s.isAir()) continue;
            if (yy > y + despejar && (s.getBlock() instanceof LeavesBlock || s.is(BlockTags.LOGS))) continue;   // copas de árboles de junto
            level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    /** Quita los árboles naturales con tronco en el rectángulo (bloques). */
    private static void arboles(ServerLevel level, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                int g = suelo(level, x, z)[0];
                for (int y = g + 1; y < Math.min(top, g + 4); y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (TreeCleaner.troncoNatural(level.getBlockState(p))) {
                        TreeCleaner.quitarArbol(level, p);
                        break;
                    }
                }
            }
    }

    // ------------------------------------------------------------------ calles

    private static void calle(ServerLevel level, Plano pl, Plano.Asentamiento a, ChunkPos cp) {
        Calles.Pintura pt = Calles.de(pl, cp.x, cp.z);
        if (pt == null) return;
        int y = nivel(level, pl, a);
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        arboles(level, x0, z0, x0 + 15, z0 + 15);
        RandomSource r = RandomSource.create(level.getSeed() ^ cp.toLong());
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                byte s = pt.suelo[lz * 16 + lx];
                int eje = pt.eje[lz * 16 + lx];
                int x = x0 + lx, z = z0 + lz;
                BlockState b = BloquesCalle.suelo(s, eje, false);
                if (s == Calles.TIERRA && r.nextInt(6) == 0) b = Blocks.COARSE_DIRT.defaultBlockState();
                if (b == null) b = Blocks.GRASS_BLOCK.defaultBlockState();
                columna(level, x, z, y, b, LIBRE);
                BlockState e = BloquesCalle.encima(s);
                if (e != null) level.setBlock(new BlockPos(x, y + 1, z), e, FLAGS);
            }
        for (Calles.Objeto o : pt.objetos) mueble(level, o, y);
    }

    private static void mueble(ServerLevel level, Calles.Objeto o, int y) {
        BlockState[] pila = switch (o.tipo()) {
            case FAROL -> BloquesCalle.farol(o.dir());
            case SEMAFORO -> BloquesCalle.semaforo(o.dir());
            case ALTO -> BloquesCalle.alto(o.dir());
            case ARBOL -> null;
        };
        // banqueta y camellón tienen una capa encima: el mueble va en su lugar
        int base = y + 1;
        if (o.tipo() == Calles.Mueble.ARBOL) {
            arbolito(level, new BlockPos(o.x(), y + 2, o.z()));
            return;
        }
        if (pila == null) return;
        if (level.getBlockState(new BlockPos(o.x(), y + 1, o.z())).is(Blocks.GRASS_BLOCK)) base = y + 2;
        for (int k = 0; k < pila.length; k++) level.setBlock(new BlockPos(o.x(), base + k, o.z()), pila[k], FLAGS);
    }

    /** Árbol chico del camellón (hojas persistentes: no lo quita la limpieza de árboles). */
    private static void arbolito(ServerLevel level, BlockPos base) {
        for (int k = 0; k < 4; k++) level.setBlock(base.above(k), Blocks.OAK_LOG.defaultBlockState(), FLAGS);
        BlockState h = BloquesCalle.hojas();
        for (int dy = 2; dy <= 4; dy++) {
            int rr = dy == 4 ? 1 : 2;
            for (int dx = -rr; dx <= rr; dx++)
                for (int dz = -rr; dz <= rr; dz++) {
                    if (Math.abs(dx) == rr && Math.abs(dz) == rr) continue;
                    BlockPos p = base.offset(dx, dy, dz);
                    if (level.getBlockState(p).isAir()) level.setBlock(p, h, FLAGS);
                }
        }
        level.setBlock(base.above(5), h, FLAGS);
    }

    // ------------------------------------------------------------------ carreteras, caminos, veredas, puentes

    private static void caminos(ServerLevel level, Plano pl, ChunkPos cp) {
        if (agua == null) agua = new FencePlanner(level);
        int mar = level.getSeaLevel();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        RandomSource r = RandomSource.create(level.getSeed() ^ cp.toLong() * 31);
        // altura de referencia: el suelo común del chunk. Hoyos chicos se rellenan; grutas hondas o anchas se cruzan
        // como puente con pilares; lo que sobresale se recorta
        Integer fijo = alturaPlano(level, pl);
        int ref = fijo != null ? fijo : sueloChunk(level, cp);
        Caminos.Pieza[] piezas = new Caminos.Pieza[256];
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                piezas[lz * 16 + lx] = Caminos.en(pl, x0 + lx, z0 + lz);
                // primero los árboles con el tronco sobre el camino (completos, con sus hojas)
                if (piezas[lz * 16 + lx] != null) arboles(level, x0 + lx, z0 + lz, x0 + lx, z0 + lz);
            }
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int x = x0 + lx, z = z0 + lz;
                Caminos.Pieza q = piezas[lz * 16 + lx];
                if (q == null) continue;
                int[] g = suelo(level, x, z);
                int hoyo = g[1] == 0 ? ref - g[0] : 0;               // cuánto baja el suelo aquí (gruta, cueva, hoyo)
                // terreno plano: siempre la altura fija (sin escalones; hoyos chicos se rellenan, lomitas se recortan)
                int base = g[1] == 1 ? g[0] : fijo != null ? ref : (Math.abs(ref - g[0]) <= 1 ? g[0] : ref);
                if (q.camino().vereda) {
                    if (g[1] == 1) continue;                          // las veredas no cruzan agua
                    if (hoyo > 3) {
                        // puentecito de tablones sobre la gruta
                        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, ref, z);
                        level.setBlock(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), FLAGS);
                        for (int yy = ref + 1; yy <= ref + 3; yy++)
                            if (!level.getBlockState(p.set(x, yy, z)).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                        continue;
                    }
                    BlockState b = r.nextInt(6) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState();
                    columna(level, x, z, base, b, 3);
                    continue;
                }
                Caminos.Perfil pf = Caminos.perfil(pl, q.camino(), pl.aguas != null ? pl::agua : agua::water);
                int y = pf.altura(q.t(), g[1] == 1 ? mar - 1 : base, mar);
                // sobre agua, el tablero queda al menos un bloque arriba de ella (con terreno plano: al ras de la orilla)
                if (g[1] == 1) y = Math.max(y, g[0] + 1);
                boolean gruta = g[1] == 0 && hoyo > 3;
                boolean puente = g[1] == 1 || gruta || y > g[0] + 1 && hoyo <= 3 && y > base + 1;
                BlockState b = BloquesCalle.suelo(q.suelo(), q.eje(), puente);
                if (b == null) continue;
                if (!puente) {
                    columna(level, x, z, y, b, LIBRE);
                    continue;
                }
                if (gruta) {
                    // puente sobre la gruta: tablero a la altura del camino, pilares cada 8 hasta el fondo, barandal
                    BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
                    if (q.orilla()) b = Blocks.POLISHED_ANDESITE.defaultBlockState();
                    level.setBlock(p, b, FLAGS);
                    // pilares en cuadrícula fija (cada 6 en x y z): quedan parejos aunque el camino dé vuelta
                    if (Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0 && !q.orilla())
                        for (int yy = y - 1; yy > level.getMinBuildHeight() && yy > y - 64; yy--) {
                            BlockState st = level.getBlockState(p.set(x, yy, z));
                            if (!st.isAir() && st.getFluidState().isEmpty() && !st.canBeReplaced()) break;
                            level.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
                        }
                    for (int yy = y + 1; yy <= y + LIBRE; yy++)
                        if (!level.getBlockState(p.set(x, yy, z)).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                    if (q.orilla()) level.setBlock(p.set(x, y + 1, z), BloquesCalle.barandal(), Block.UPDATE_ALL);
                    continue;
                }
                // puente o rampa: tablero en y; abajo pilar (sobre agua) o terraplén (sobre tierra); barandal a los lados
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
                if (q.orilla()) b = Blocks.POLISHED_ANDESITE.defaultBlockState();
                level.setBlock(p, b, FLAGS);
                if (g[1] == 1) {
                    if (Math.floorMod(x, 8) == 0 && Math.floorMod(z, 8) == 0 && !q.orilla())
                        for (int yy = y - 1; yy > level.getMinBuildHeight() && yy > y - 40; yy--) {
                            BlockState s = level.getBlockState(p.set(x, yy, z));
                            if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced()) break;
                            level.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
                        }
                } else {
                    for (int yy = y - 1; yy > g[0]; yy--) level.setBlock(p.set(x, yy, z), Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
                }
                for (int yy = y + 1; yy <= y + LIBRE; yy++) {
                    BlockState s = level.getBlockState(p.set(x, yy, z));
                    if (!s.isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                }
                if (q.orilla()) level.setBlock(p.set(x, y + 1, z), BloquesCalle.barandal(), Block.UPDATE_ALL);
            }
    }

    // ------------------------------------------------------------------ lotes

    /** Patio o lote vacío: suelo parejo con pasto. */
    private static void patio(ServerLevel level, int cx, int cz, int w, int h, int y) {
        boolean limpiar = KitConfig.settings().limpiar_arboles_ciudad;
        for (int x = cx * 16; x < (cx + w) * 16; x++)
            for (int z = cz * 16; z < (cz + h) * 16; z++) {
                int[] g = suelo(level, x, z);
                if (g[0] == y && g[1] == 0) continue;                // ya está parejo: se respeta lo que haya
                // sin limpiar: se dejan los árboles (se despeja solo lo que sobra del terreno)
                columna(level, x, z, y, Blocks.GRASS_BLOCK.defaultBlockState(), limpiar ? 24 : 0);
            }
    }

    private static void pieza(ServerLevel level, Plano pl, Plano.Asentamiento a, Reparto.Pieza p, boolean suelta) {
        int x0 = p.x() * 16, z0 = p.z() * 16, x1 = x0 + p.w() * 16 - 1, z1 = z0 + p.h() * 16 - 1;
        Integer fijo = alturaPlano(level, pl);
        int y = !suelta ? nivel(level, pl, a) : fijo != null ? fijo : sueloLocal(level, x0, z0, x1, z1);
        Reparto.Edificio e = p.edificio();
        if (e == null) {
            patio(level, p.x(), p.z(), p.w(), p.h(), y);
            return;
        }
        ResourceLocation id = new ResourceLocation(ImcraftProfesiones.MODID, e.ruta());
        StructureTemplate tpl = level.getStructureManager().get(id).orElse(null);
        if (tpl == null) {
            LOG.warn("Falta la estructura {}", id);
            patio(level, p.x(), p.z(), p.w(), p.h(), y);
            return;
        }
        // lo que estorba: árboles en el lote (y 2 alrededor) y el terreno sobre el nivel
        arboles(level, x0 - 2, z0 - 2, x1 + 2, z1 + 2);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) columna(level, x, z, y, Blocks.GRASS_BLOCK.defaultBlockState(), 40);
        Rotation rot = switch (p.rot()) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        StructurePlaceSettings st = new StructurePlaceSettings().setRotation(rot).setIgnoreEntities(true);
        int[] ac = Reparto.acomodo(p);
        BoundingBox bb = tpl.getBoundingBox(st, BlockPos.ZERO);
        // la capa 'sotano' del .nbt es el suelo: queda a la altura de la calle
        BlockPos origen = new BlockPos(ac[0] - bb.minX(), y - e.sotano() - bb.minY(), ac[1] - bb.minZ());
        RandomSource r = RandomSource.create(level.getSeed() ^ ((long) p.x() << 32 ^ p.z()) * 0x5DEECE66DL);
        tpl.placeInWorld(level, origen, origen, st, r, Block.UPDATE_CLIENTS);
        BoundingBox puesto = tpl.getBoundingBox(st, origen);
        FurniturePlacer.processArea(level, new BlockPos(puesto.minX(), puesto.minY(), puesto.minZ()),
                new BlockPos(puesto.maxX(), puesto.maxY(), puesto.maxZ()));
        if (suelta) entrada(level, pl, p, y);
        LOG.debug("{} en {} {} {} ({})", e.clave(), origen.getX(), origen.getY(), origen.getZ(), a.etiqueta());
    }

    /** Nivel de una casa suelta: mediana del suelo seco de su lote. */
    private static int sueloLocal(ServerLevel level, int x0, int z0, int x1, int z1) {
        int[] hs = new int[25];
        int n = 0;
        for (int k = 0; k < 25; k++) {
            int x = x0 + (x1 - x0) * (k % 5) / 4, z = z0 + (z1 - z0) * (k / 5) / 4;
            int[] g = suelo(level, x, z);
            if (g[1] == 0) hs[n++] = g[0];
        }
        if (n == 0) return level.getSeaLevel() + 1;
        Arrays.sort(hs, 0, n);
        return hs[n / 2];
    }

    /** Entrada de terracería de la casa suelta hasta su vereda o carretera (en línea recta desde el frente). */
    private static void entrada(ServerLevel level, Plano pl, Reparto.Pieza p, int y) {
        int[][] d4 = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        int dx = d4[p.rot()][0], dz = d4[p.rot()][1];
        int cx = p.x() * 16 + 7, cz = p.z() * 16 + 7;
        int fx = cx + dx * 8 + (dx > 0 ? 0 : 0), fz = cz + dz * 8;
        for (int k = 1; k <= 18; k++) {
            int x = fx + dx * k, z = fz + dz * k;
            if (!level.hasChunk(x >> 4, z >> 4) || pl.info(x >> 4, z >> 4) != null) break;
            if (Caminos.en(pl, x, z) != null) break;
            for (int w = 0; w <= 1; w++) {
                int xx = x + (dz != 0 ? w : 0), zz = z + (dx != 0 ? w : 0);
                int[] g = suelo(level, xx, zz);
                if (g[1] == 1) return;
                columna(level, xx, zz, g[0], Blocks.DIRT_PATH.defaultBlockState(), 2);
            }
        }
    }

    // ------------------------------------------------------------------ guardado

    public static final class Data extends SavedData {
        /** Chunks ya pintados o con su edificio puesto. */
        final Set<Long> hechos = new HashSet<>();
        /** Chunks con sus ríos y lagos ya excavados. */
        final Set<Long> aguaHecha = new HashSet<>();

        static Data get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_ciudades");
        }

        static Data load(CompoundTag t) {
            Data d = new Data();
            for (long k : t.getLongArray("hechos")) d.hechos.add(k);
            for (long k : t.getLongArray("agua")) d.aguaHecha.add(k);
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag t) {
            long[] a = new long[hechos.size()];
            int i = 0;
            for (long k : hechos) a[i++] = k;
            t.putLongArray("hechos", a);
            long[] b = new long[aguaHecha.size()];
            i = 0;
            for (long k : aguaHecha) b[i++] = k;
            t.putLongArray("agua", b);
            return t;
        }
    }

    private CiudadPlacer() {}
}
