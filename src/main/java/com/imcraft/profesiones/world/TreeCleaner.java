package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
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

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!KitConfig.settings().limpiar_arboles_ciudad || !LostCitiesCompat.present()) return;
        if (QUEUE.size() < MAX_QUEUE) QUEUE.add(new long[]{event.getChunk().getPos().toLong(), 0});
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
        ServerLevel level = event.getServer().overworld();
        int budget = QUEUE.size();
        for (int i = 0; i < 4 && budget-- > 0 && !QUEUE.isEmpty(); i++) {
            long[] e = QUEUE.poll();
            try {
                if (!process(level, new ChunkPos(e[0])) && e[1] < 400) QUEUE.add(new long[]{e[0], e[1] + 1});
            } catch (RuntimeException ex) {
                LOG.warn("No se pudieron limpiar los árboles en {}", new ChunkPos(e[0]), ex);
            }
        }
    }

    /** @return false para reintentar (chunk sin cargar o edificio aún sin girar). */
    private static boolean process(ServerLevel level, ChunkPos cp) {
        if (!level.hasChunk(cp.x, cp.z)) return false;
        LostCitiesCompat.Chunk info = LostCitiesCompat.chunk(level, cp.x, cp.z);
        if (info == null || !info.city()) return true;
        // Esperar a que el edificio esté girado, para no borrar a medias algo que se va a mover.
        if (info.ours() && !BuildingOrienter.settled(level, cp.x, cp.z)) return false;
        if (!info.building() && isPark(level, cp)) return true;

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
                    if (!below.is(BlockTags.DIRT)) continue;
                    if (removeTree(level, new BlockPos(x, y, z), s.getBlock())) removed++;
                    break;
                }
            }
        if (removed > 0) LOG.debug("{} árboles quitados en el chunk {}", removed, cp);
        return true;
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
        // la tierra bajo el tronco queda como pasto
        BlockPos under = base.below();
        if (level.getBlockState(under).is(Blocks.DIRT) || level.getBlockState(under).is(Blocks.ROOTED_DIRT))
            level.setBlock(under, Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
        return true;
    }

    private static boolean loaded(ServerLevel level, BlockPos p) {
        return level.hasChunk(p.getX() >> 4, p.getZ() >> 4);
    }

    private TreeCleaner() {}
}
