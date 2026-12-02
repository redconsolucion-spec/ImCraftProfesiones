package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Quita los árboles naturales (del bioma) que quedan dentro de la ciudad: en calles, banquetas y lotes de edificio.
 * <ul>
 *   <li>Los parques (chunks de ciudad sin edificio con mucho pasto) no se tocan.</li>
 *   <li>Solo cuenta como árbol un tronco natural (no descortezado) parado sobre tierra o pasto y con hojas
 *       naturales (las que se secan) pegadas; se borran ese tronco y las hojas naturales unidas a él.</li>
 *   <li>Troncos de diseño sin hojas naturales, hojas persistentes, azaleas, macetas y flores se quedan.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class TreeCleaner {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/arboles");
    private static final Queue<long[]> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int MAX_QUEUE = 4000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final int MAX_LOGS = 400, MAX_LEAVES = 4000;
    /** Segunda vuelta: cuando los chunks vecinos ya quitaron sus árboles, quedan lianas y hojas de ese lado. */
    private static final Queue<long[]> REPASO = new ConcurrentLinkedQueue<>();
    private static final int REPASO_TICKS = 300;

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!KitConfig.settings().limpiar_arboles_ciudad || !LostCitiesCompat.present()) return;
        if (QUEUE.size() < MAX_QUEUE) QUEUE.add(new long[]{event.getChunk().getPos().toLong(), 0});
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ServerLevel level = event.getServer().overworld();
        int budget = QUEUE.size();
        for (int i = 0; i < 4 && budget-- > 0 && !QUEUE.isEmpty(); i++) {
            long[] e = QUEUE.poll();
            try {
                ChunkPos cp = new ChunkPos(e[0]);
                if (process(level, cp)) {
                    if (REPASO.size() < MAX_QUEUE) REPASO.add(new long[]{e[0], level.getGameTime() + REPASO_TICKS});
                } else if (e[1] < 400) QUEUE.add(new long[]{e[0], e[1] + 1});
            } catch (RuntimeException ex) {
                LOG.warn("No se pudieron limpiar los árboles en {}", new ChunkPos(e[0]), ex);
            }
        }
        for (int i = 0; i < 4 && !REPASO.isEmpty(); i++) {
            long[] e = REPASO.peek();
            if (e[1] > level.getGameTime()) break;
            REPASO.poll();
            try {
                touchUp(level, new ChunkPos(e[0]));
            } catch (RuntimeException ex) {
                LOG.warn("No se pudo repasar {}", new ChunkPos(e[0]), ex);
            }
        }
        for (int i = 0; i < 4 && !REPASO_CAMINO.isEmpty(); i++) {
            long[] e = REPASO_CAMINO.peek();
            if (e[1] > level.getGameTime()) break;
            REPASO_CAMINO.poll();
            ChunkPos cp = new ChunkPos(e[0]);
            if (!level.hasChunk(cp.x, cp.z)) continue;
            try {
                sweepFloating(level, cp);
                leftovers(level, cp);
            } catch (RuntimeException ex) {
                LOG.warn("No se pudo repasar el camino en {}", cp, ex);
            }
        }
    }

    /** Chunks con carretera o vereda (y sus vecinos) por repasar más tarde, cuando ya se cargó alrededor. */
    private static final Queue<long[]> REPASO_CAMINO = new ConcurrentLinkedQueue<>();

    /**
     * Para {@link CiudadPlacer}: después de poner una carretera o vereda en el chunk, quita las hojas que quedaron
     * flotando (con su nieve) y los restos de los árboles quitados; y deja ese chunk y sus vecinos para otro repaso.
     */
    static void limpiarCamino(ServerLevel level, ChunkPos cp) {
        sweepFloating(level, cp);
        leftovers(level, cp);
        long t = level.getGameTime() + REPASO_TICKS;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (REPASO_CAMINO.size() < MAX_QUEUE) REPASO_CAMINO.add(new long[]{ChunkPos.asLong(cp.x + dx, cp.z + dz), t});
    }

    /** Hojas sueltas y restos (lianas, cacao...) de un chunk de ciudad ya generado. */
    private static int touchUp(ServerLevel level, ChunkPos cp) {
        if (!level.hasChunk(cp.x, cp.z)) return 0;
        LostCitiesCompat.Chunk info = LostCitiesCompat.chunk(level, cp.x, cp.z);
        if (info == null || !info.city()) return 0;
        return removeMushrooms(level, cp) + sweepFloating(level, cp) + leftovers(level, cp);
    }

    /** /imcraft limpiar: limpia árboles y restos en los chunks de ciudad cargados alrededor (para mundos ya creados). */
    public static int cleanAround(ServerLevel level, BlockPos center, int radius) {
        int n = 0;
        ChunkPos c = new ChunkPos(center);
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                ChunkPos cp = new ChunkPos(c.x + dx, c.z + dz);
                if (!level.hasChunk(cp.x, cp.z)) continue;
                LostCitiesCompat.Chunk info = LostCitiesCompat.chunk(level, cp.x, cp.z);
                if (info == null || !info.city()) continue;
                process(level, cp);
                n++;
            }
        // segunda vuelta para lo que quedó colgando entre chunks
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) touchUp(level, new ChunkPos(c.x + dx, c.z + dz));
        return n;
    }

    /** @return false para reintentar (chunk sin cargar o edificio aún sin girar). */
    private static boolean process(ServerLevel level, ChunkPos cp) {
        if (!level.hasChunk(cp.x, cp.z)) return false;
        LostCitiesCompat.Chunk info = LostCitiesCompat.chunk(level, cp.x, cp.z);
        if (info == null || !info.city()) return true;
        // Esperar a que el edificio esté girado, para no borrar a medias algo que se va a mover.
        if (info.ours() && !BuildingOrienter.settled(level, cp.x, cp.z)) return false;
        // Los hongos gigantes nunca son de diseño: se quitan en toda la ciudad, parques incluidos.
        int mushrooms = removeMushrooms(level, cp);
        // en ciudades propias, "limpiar" es toda la zona del lugar (patios y orilla incluidos); con Lost Cities se respetan los parques
        if (!info.building() && !PlanoMundo.propia(level) && isPark(level, cp)) {
            sweepFloating(level, cp);   // en parques solo se quitan hojas que quedaron flotando
            leftovers(level, cp);
            return true;
        }

        int removed = 0;
        int y0 = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 16);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = y0; y < top; y++) {
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    if (!isNaturalLog(s)) continue;
                    BlockState below = level.getBlockState(p.set(x, y - 1, z));
                    if (!below.is(BlockTags.DIRT) && !below.is(Blocks.MANGROVE_ROOTS) && !below.is(Blocks.MUDDY_MANGROVE_ROOTS)
                            && !below.is(Blocks.MUD)) continue;
                    if (removeTree(level, new BlockPos(x, y, z), s.getBlock())) removed++;
                    break;
                }
            }
        int floating = sweepFloating(level, cp);
        floating += leftovers(level, cp);
        if (removed + floating + mushrooms > 0)
            LOG.debug("Chunk {}: {} árboles, {} hongos y {} hojas sueltas quitados", cp, removed, mushrooms, floating);
        return true;
    }

    /**
     * Hojas naturales que ya no tienen tronco cerca (a 6 pasos de hoja, como cuenta Minecraft): flotan para siempre
     * porque al generar no se recalcula su distancia. Se buscan troncos hasta 8 bloques fuera del chunk.
     */
    private static int sweepFloating(ServerLevel level, ChunkPos cp) {
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ(), m = 8, size = 16 + 2 * m;
        int yMin = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 16), yMax = yMin;
        int[] tops = new int[size * size];
        boolean[] fuera = new boolean[size * size];
        for (int i = 0; i < size; i++)
            for (int k = 0; k < size; k++) {
                int x = x0 - m + i, z = z0 - m + k;
                boolean ok = loaded(level, new BlockPos(x, 0, z));
                int t = ok ? level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) : yMin;
                if (!ok) fuera[i * size + k] = true;
                tops[i * size + k] = t;
                yMax = Math.max(yMax, t);
            }
        int h = yMax - yMin + 1;
        if (h <= 1) return 0;
        // 0 = otra cosa, 1 = hoja natural sin revisar, 2 = hoja con tronco, 3 = tronco
        byte[] g = new byte[size * size * h];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean anyLeaf = false;
        for (int i = 0; i < size; i++)
            for (int k = 0; k < size; k++)
                for (int y = yMin; y < tops[i * size + k]; y++) {
                    BlockState s = level.getBlockState(p.set(x0 - m + i, y, z0 - m + k));
                    int idx = (i * size + k) * h + (y - yMin);
                    if (s.is(BlockTags.LOGS)) {
                        g[idx] = 3;
                        open.add(new int[]{i, y - yMin, k, 0});
                    } else if (naturalLeaves(s)) {
                        g[idx] = 1;
                        if (i >= m && i < m + 16 && k >= m && k < m + 16) anyLeaf = true;
                    }
                }
        if (!anyLeaf) return 0;
        // chunk vecino sin cargar: puede tener el tronco; sus columnas cuentan como tronco para no mochar ese árbol
        for (int i = 0; i < size; i++)
            for (int k = 0; k < size; k++)
                if (fuera[i * size + k])
                    for (int y = 0; y < h; y++) {
                        g[(i * size + k) * h + y] = 3;
                        open.add(new int[]{i, y, k, 0});
                    }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!open.isEmpty()) {
            int[] c = open.poll();
            if (c[3] >= 6) continue;
            for (int[] d : dirs) {
                int i = c[0] + d[0], y = c[1] + d[1], k = c[2] + d[2];
                if (i < 0 || k < 0 || i >= size || k >= size || y < 0 || y >= h) continue;
                int idx = (i * size + k) * h + y;
                if (g[idx] != 1) continue;
                g[idx] = 2;
                open.add(new int[]{i, y, k, c[3] + 1});
            }
        }
        int removed = 0;
        for (int i = m; i < m + 16; i++)
            for (int k = m; k < m + 16; k++)
                for (int y = 0; y < h; y++)
                    if (g[(i * size + k) * h + y] == 1) {
                        level.setBlock(p.set(x0 - m + i, yMin + y, z0 - m + k), Blocks.AIR.defaultBlockState(), FLAGS);
                        removed++;
                    }
        return removed;
    }

    /** Cosas que cuelgan o se apoyan en un árbol: si ya no tienen de dónde agarrarse se quitan. */
    private static boolean attached(BlockState s) {
        Block b = s.getBlock();
        return b instanceof net.minecraft.world.level.block.VineBlock
                || b instanceof net.minecraft.world.level.block.CocoaBlock
                || b instanceof net.minecraft.world.level.block.MultifaceBlock          // liquen brillante
                || b instanceof net.minecraft.world.level.block.HangingRootsBlock
                || b instanceof net.minecraft.world.level.block.MangrovePropaguleBlock
                || b instanceof net.minecraft.world.level.block.SnowLayerBlock
                || b instanceof net.minecraft.world.level.block.CarpetBlock              // alfombra de musgo sobre hojas
                || b instanceof net.minecraft.world.level.block.SporeBlossomBlock
                || s.is(Blocks.CAVE_VINES) || s.is(Blocks.CAVE_VINES_PLANT)
                || s.is(Blocks.WEEPING_VINES) || s.is(Blocks.WEEPING_VINES_PLANT);
    }

    /**
     * Restos del árbol quitado: lianas colgando, cacao, propágulos y raíces de mangle, nieve o musgo encima de
     * hojas que ya no están, nidos de abejas, y bambú (nunca es de diseño; las macetas de bambú son otro bloque).
     * Se repasa de arriba hacia abajo hasta que nada cambie, porque al quitar una liana se cae la de abajo.
     */
    private static int leftovers(ServerLevel level, ChunkPos cp) {
        int removed = 0;
        int y0 = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 16);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int pass = 0; pass < 12; pass++) {
            int changed = 0;
            for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
                for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    for (int y = top; y >= y0; y--) {
                        BlockState s = level.getBlockState(p.set(x, y, z));
                        if (s.isAir()) continue;
                        boolean drop = false;
                        if (s.is(Blocks.BAMBOO) || s.is(Blocks.BAMBOO_SAPLING)
                                || s.is(Blocks.MANGROVE_ROOTS) || s.is(Blocks.MUDDY_MANGROVE_ROOTS)) {
                            drop = pass == 0;
                        } else if (s.is(Blocks.BEE_NEST)) {
                            drop = !nextToLog(level, p);   // nido que se quedó sin su árbol
                        } else if (attached(s) && !s.canSurvive(level, p)) {
                            drop = true;
                        } else if (s.getBlock() instanceof net.minecraft.world.level.block.VineBlock && !vineHolds(level, p)) {
                            drop = true;
                        }
                        if (drop) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                            changed++;
                        }
                    }
                }
            removed += changed;
            if (changed == 0) break;
        }
        return removed;
    }

    /** Una liana se sostiene si toca un bloque sólido u hojas con tronco, o cuelga de otra liana que sí se sostiene. */
    private static boolean vineHolds(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos q = pos.mutable();
        for (int i = 0; i < 64; i++) {
            BlockState s = level.getBlockState(q);
            if (!(s.getBlock() instanceof net.minecraft.world.level.block.VineBlock)) return false;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                if (d == net.minecraft.core.Direction.DOWN) continue;
                BlockPos n = q.relative(d);
                BlockState ns = level.getBlockState(n);
                // las hojas que quedan ya pasaron por sweepFloating: tienen tronco y sí sostienen
                if (!(ns.getBlock() instanceof net.minecraft.world.level.block.VineBlock)
                        && (ns.getBlock() instanceof LeavesBlock || ns.isFaceSturdy(level, n, d.getOpposite()))) return true;
            }
            q.move(net.minecraft.core.Direction.UP);
        }
        return false;
    }

    private static boolean nextToLog(ServerLevel level, BlockPos pos) {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values())
            if (level.getBlockState(pos.relative(d)).is(BlockTags.LOGS)) return true;
        return false;
    }

    private static boolean mushroomPart(BlockState s) {
        return s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK);
    }

    /**
     * Hongos gigantes: ningún diseño usa sus bloques, así que se borran todos los del chunk (tallo y sombrero),
     * también los pedazos de un hongo cuyo tallo estaba en el chunk de al lado.
     */
    private static int removeMushrooms(ServerLevel level, ChunkPos cp) {
        int count = 0;
        int y0 = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 16);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = y0; y < top; y++) {
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    if (!mushroomPart(s)) continue;
                    if (s.is(Blocks.MUSHROOM_STEM)) {
                        BlockState below = level.getBlockState(p.set(x, y - 1, z));
                        if (below.is(Blocks.DIRT) || below.is(Blocks.MYCELIUM)) {
                            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
                            count++;
                        }
                    }
                    level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
                }
            }
        return count;
    }

    /** Un parque: más de una cuarta parte del suelo es pasto, tierra o musgo. Las calles son de piedra/asfalto. */
    private static boolean isPark(ServerLevel level, ChunkPos cp) {
        int green = 0, total = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 64; i++) {
            int x = cp.getMinBlockX() + 1 + (i % 8) * 2, z = cp.getMinBlockZ() + 1 + (i / 8) * 2;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
            // bajar por troncos y hojas hasta el suelo
            BlockState s = level.getBlockState(p.set(x, y, z));
            while (y > level.getMinBuildHeight() && (s.is(BlockTags.LOGS) || s.getBlock() instanceof LeavesBlock || s.isAir())) {
                s = level.getBlockState(p.set(x, --y, z));
            }
            total++;
            if (s.is(BlockTags.DIRT) || s.is(Blocks.MOSS_BLOCK)) green++;
        }
        return green * 4 > total;
    }

    /** Tronco de árbol natural: de la etiqueta de troncos, sin descortezar y no de hongo gigante. */
    private static boolean isNaturalLog(BlockState s) {
        if (!s.is(BlockTags.LOGS)) return false;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        String path = id.getPath();
        return !path.startsWith("stripped_") && !path.endsWith("_stem") && !path.endsWith("_hyphae") && !path.endsWith("_wood");
    }

    private static boolean naturalLeaves(BlockState s) {
        return s.getBlock() instanceof LeavesBlock && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT);
    }

    /** Junta el tronco (mismo tipo, conectado) y sus hojas naturales; si no tiene hojas naturales no es árbol. */
    private static boolean removeTree(ServerLevel level, BlockPos base, Block logType) {
        Set<BlockPos> logs = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(base);
        logs.add(base);
        while (!open.isEmpty() && logs.size() < MAX_LOGS) {
            BlockPos c = open.poll();
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = c.offset(dx, dy, dz);
                        if (n.getY() < base.getY() || logs.contains(n) || !loaded(level, n)) continue;
                        if (level.getBlockState(n).is(logType)) {
                            logs.add(n);
                            open.add(n);
                        }
                    }
        }
        if (logs.size() >= MAX_LOGS) return false;   // algo raro (una estructura de troncos): no tocar

        Set<BlockPos> leaves = new HashSet<>();
        for (BlockPos l : logs)
            for (BlockPos n : new BlockPos[]{l.above(), l.below(), l.north(), l.south(), l.east(), l.west()})
                if (!leaves.contains(n) && loaded(level, n) && naturalLeaves(level.getBlockState(n))) {
                    leaves.add(n);
                    open.add(n);
                }
        if (leaves.isEmpty()) return false;          // tronco de diseño
        while (!open.isEmpty() && leaves.size() < MAX_LEAVES) {
            BlockPos c = open.poll();
            int d = level.getBlockState(c).getValue(LeavesBlock.DISTANCE);
            for (BlockPos n : new BlockPos[]{c.above(), c.below(), c.north(), c.south(), c.east(), c.west()}) {
                if (leaves.contains(n) || !loaded(level, n)) continue;
                BlockState s = level.getBlockState(n);
                // solo hojas que se alejan del tronco: así no se brinca a otro árbol o a un adorno
                if (naturalLeaves(s) && s.getValue(LeavesBlock.DISTANCE) >= d) {
                    leaves.add(n);
                    open.add(n);
                }
            }
        }
        for (BlockPos l : leaves) level.setBlock(l, Blocks.AIR.defaultBlockState(), FLAGS);
        for (BlockPos l : logs) level.setBlock(l, Blocks.AIR.defaultBlockState(), FLAGS);
        // nieve, lianas, cacao, musgo... que estaban pegados al árbol: sin vecinos que avisen, se quedarían flotando
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (Set<BlockPos> grupo : List.of(leaves, logs))
            for (BlockPos l : grupo)
                for (Direction d : Direction.values()) {
                    q.setWithOffset(l, d);
                    if (!loaded(level, q)) continue;
                    BlockState s = level.getBlockState(q);
                    if (attached(s) && !s.canSurvive(level, q)) level.setBlock(q, Blocks.AIR.defaultBlockState(), FLAGS);
                }
        // la tierra bajo el tronco queda como pasto
        BlockPos under = base.below();
        if (level.getBlockState(under).is(Blocks.DIRT) || level.getBlockState(under).is(Blocks.ROOTED_DIRT))
            level.setBlock(under, Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
        return true;
    }

    /** Para {@link CiudadPlacer}: ¿es tronco de árbol natural? */
    static boolean troncoNatural(BlockState s) {
        return isNaturalLog(s);
    }

    /** Para {@link CiudadPlacer}: quita el árbol natural de ese tronco (con sus hojas). */
    static boolean quitarArbol(ServerLevel level, BlockPos tronco) {
        return removeTree(level, tronco, level.getBlockState(tronco).getBlock());
    }

    private static boolean loaded(ServerLevel level, BlockPos p) {
        return level.hasChunk(p.getX() >> 4, p.getZ() >> 4);
    }

    private TreeCleaner() {}
}
