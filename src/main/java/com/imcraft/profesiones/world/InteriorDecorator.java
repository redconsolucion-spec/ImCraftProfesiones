package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Amuebla los edificios de Lost Cities al generarse, como las casas de PZ:
 * cada piso recibe un tipo de cuarto (cocina, recámara, baño, sala, oficina, bodega)
 * y unos cuantos muebles pegados a las paredes. Los contenedores traen botín según el cuarto.
 * Los muebles se configuran en config/imcraftprof-kits.json ("cuartos").
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class InteriorDecorator {

    private static final Queue<long[]> QUEUE = new ConcurrentLinkedQueue<>();
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/interiores");

    /** Resultado de amueblar: edificios, pisos y muebles colocados. */
    public record Result(int buildings, int floors, int furniture) {
        Result plus(Result o) {
            return new Result(buildings + o.buildings, floors + o.floors, furniture + o.furniture);
        }
    }

    public static final Result NONE = new Result(0, 0, 0);
    private static final int MAX_QUEUE = 4000;
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!KitConfig.settings().interiores_activos || !LostCitiesCompat.present()) return;
        if (QUEUE.size() < MAX_QUEUE) QUEUE.add(new long[]{event.getChunk().getPos().toLong(), 0});
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
        ServerLevel level = event.getServer().overworld();
        for (int i = 0; i < 2 && !QUEUE.isEmpty(); i++) {
            long[] entry = QUEUE.poll();
            ChunkPos cp = new ChunkPos(entry[0]);
            if (!level.hasChunk(cp.x, cp.z)) {
                // Puede que aún se esté terminando de cargar: reintentar unas cuantas veces.
                if (entry[1] < 40) QUEUE.add(new long[]{entry[0], entry[1] + 1});
                continue;
            }
            decorateOnce(level, cp);
        }
    }

    /** Amuebla el chunk si no se ha hecho antes en este mundo. */
    public static Result decorateOnce(ServerLevel level, ChunkPos cp) {
        return decorateOnce(level, cp, false);
    }

    public static Result decorateOnce(ServerLevel level, ChunkPos cp, boolean force) {
        InteriorData data = InteriorData.get(level);
        if (!force && data.done.contains(cp.toLong())) return NONE;
        try {
            Result r = decorate(level, cp);
            // Si no se encontró ningún piso, no se marca: se reintenta la próxima vez.
            if (r.floors() > 0 || r.buildings() == 0) data.done.add(cp.toLong());
            data.setDirty();
            return r;
        } catch (RuntimeException e) {
            LOG.warn("No se pudo amueblar el chunk {}", cp, e);
            return NONE;
        }
    }

    private static Result decorate(ServerLevel level, ChunkPos cp) {
        LostCitiesCompat.Chunk info = LostCitiesCompat.chunk(level, cp.x, cp.z);
        if (info == null || !info.building()) return NONE;
        RandomSource random = RandomSource.create(level.getSeed() ^ (cp.toLong() * 0x9E3779B97F4A7C15L));
        int minY = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 8);
        int maxY = Math.max(topOf(level, cp),
                Math.min(level.getMaxBuildHeight() - 3, level.getSeaLevel() + 12 + 6 * (info.floors() + 1)));
        int lastFloor = -100000;
        int floors = 0, furniture = 0;
        for (int y = minY; y < maxY; y++) {
            if (y - lastFloor < 3) continue;
            List<BlockPos> cells = new ArrayList<>();
            for (int x = 1; x <= 14; x++) {
                for (int z = 1; z <= 14; z++) {
                    BlockPos pos = new BlockPos(cp.getMinBlockX() + x, y, cp.getMinBlockZ() + z);
                    if (level.getBlockState(pos).isAir() && SpawnManager.standable(level, pos) && !level.canSeeSky(pos)) {
                        cells.add(pos);
                    }
                }
            }
            if (cells.size() < 20) continue;
            lastFloor = y;
            floors++;
            furniture += decorateFloor(level, cells, random);
        }
        return new Result(1, floors, furniture);
    }

    private static int decorateFloor(ServerLevel level, List<BlockPos> cells, RandomSource random) {
        KitConfig.Cuarto room = pickRoom(random);
        if (room == null || room.muebles.isEmpty()) return 0;
        Set<BlockPos> free = new HashSet<>(cells);

        // Lugares pegados a una pared, sin puerta al lado.
        List<BlockPos> spots = new ArrayList<>();
        List<Direction> walls = new ArrayList<>();
        for (BlockPos pos : cells) {
            Direction wall = null;
            boolean door = false;
            for (Direction d : HORIZONTAL) {
                BlockPos n = pos.relative(d);
                BlockState ns = level.getBlockState(n);
                if (ns.getBlock() instanceof DoorBlock) door = true;
                if (!free.contains(n) && !ns.getCollisionShape(level, n).isEmpty() && wall == null) wall = d;
            }
            if (wall != null && !door) {
                spots.add(pos);
                walls.add(wall);
            }
        }
        if (spots.isEmpty()) return 0;

        KitConfig.Ajustes s = KitConfig.settings();
        int min = Math.max(0, s.interiores_muebles_min);
        int count = min + random.nextInt(Math.max(1, s.interiores_muebles_max - min + 1));
        List<BlockPos> placed = new ArrayList<>();
        for (int attempt = 0; attempt < spots.size() * 2 && placed.size() < count; attempt++) {
            int i = random.nextInt(spots.size());
            BlockPos pos = spots.get(i);
            if (!level.getBlockState(pos).isAir() || tooClose(pos, placed)) continue;
            KitConfig.Mueble m = pickFurniture(room, random);
            if (m == null) continue;
            if (place(level, pos, walls.get(i), m, free, random)) placed.add(pos);
        }
        return placed.size();
    }

    /** Amuebla los chunks ya cargados alrededor de un punto (para mundos que ya existían). */
    public static Result around(ServerLevel level, BlockPos center, int radiusChunks) {
        return around(level, center, radiusChunks, false);
    }

    public static Result around(ServerLevel level, BlockPos center, int radiusChunks, boolean force) {
        Result total = NONE;
        int cx = center.getX() >> 4, cz = center.getZ() >> 4;
        for (int x = cx - radiusChunks; x <= cx + radiusChunks; x++) {
            for (int z = cz - radiusChunks; z <= cz + radiusChunks; z++) {
                if (level.hasChunk(x, z)) total = total.plus(decorateOnce(level, new ChunkPos(x, z), force));
            }
        }
        return total;
    }

    private static boolean tooClose(BlockPos pos, List<BlockPos> placed) {
        for (BlockPos p : placed) {
            if (Math.abs(p.getX() - pos.getX()) < 2 && Math.abs(p.getZ() - pos.getZ()) < 2) return true;
        }
        return false;
    }

    private static boolean place(ServerLevel level, BlockPos pos, Direction wall, KitConfig.Mueble m,
                                 Set<BlockPos> free, RandomSource random) {
        Block block = ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(m.bloque));
        if (block == null || block == Blocks.AIR) return false;
        BlockState state = block.defaultBlockState();
        Direction facing = wall.getOpposite();

        if (block instanceof BedBlock) {
            // Cabecera contra la pared, pies hacia el cuarto.
            BlockPos foot = pos.relative(facing);
            if (!free.contains(foot) || !level.getBlockState(foot).isAir()) return false;
            BlockState bed = state.setValue(BedBlock.FACING, wall);
            level.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
            level.setBlock(pos, bed.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
            free.remove(foot);
            return true;
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        } else if (state.hasProperty(BlockStateProperties.FACING)) {
            state = state.setValue(BlockStateProperties.FACING, facing);
        }
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        free.remove(pos);
        if (m.botin != null && !m.botin.isEmpty()) {
            BlockEntity be = level.getBlockEntity(pos);
            ResourceLocation table = ResourceLocation.tryParse(m.botin);
            if (table != null) fillContainer(level, pos, be, table, random);
        }
        return true;
    }

    /** Altura del bloque más alto del chunk (techo del edificio). */
    private static int topOf(ServerLevel level, ChunkPos cp) {
        int top = level.getSeaLevel();
        for (int x = 0; x < 16; x += 3) {
            for (int z = 0; z < 16; z += 3) {
                top = Math.max(top, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
                        cp.getMinBlockX() + x, cp.getMinBlockZ() + z));
            }
        }
        return Math.min(level.getMaxBuildHeight() - 3, top + 1);
    }

    /** Diagnóstico: alturas donde hay piso libre bajo techo en este chunk (y, celdas). */
    public static String scan(ServerLevel level, ChunkPos cp) {
        int minY = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 8);
        int maxY = topOf(level, cp);
        StringBuilder sb = new StringBuilder("Busqué de y=" + minY + " a y=" + maxY + ". Pisos:");
        int shown = 0;
        for (int y = minY; y < maxY && shown < 12; y++) {
            int cells = 0, air = 0, roofed = 0;
            for (int x = 1; x <= 14; x++) {
                for (int z = 1; z <= 14; z++) {
                    BlockPos pos = new BlockPos(cp.getMinBlockX() + x, y, cp.getMinBlockZ() + z);
                    if (!level.getBlockState(pos).isAir()) continue;
                    air++;
                    if (!SpawnManager.standable(level, pos)) continue;
                    if (level.canSeeSky(pos)) continue;
                    roofed++;
                    cells++;
                }
            }
            if (cells >= 8) {
                sb.append(" y").append(y).append("=").append(cells);
                shown++;
            }
        }
        if (shown == 0) sb.append(" ninguno");
        return sb.toString();
    }

    /** Botín para cofres, barriles y contenedores de otros mods (muebles de Refurbished, etc.). */
    private static void fillContainer(ServerLevel level, BlockPos pos, BlockEntity be, ResourceLocation table, RandomSource random) {
        if (be instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(table, random.nextLong());
        } else if (be instanceof net.minecraft.world.Container container) {
            net.minecraft.world.level.storage.loot.LootTable loot = level.getServer().getLootData().getLootTable(table);
            loot.fill(container, new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                            net.minecraft.world.phys.Vec3.atCenterOf(pos))
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST), random.nextLong());
        }
    }

    private static KitConfig.Cuarto pickRoom(RandomSource random) {
        Map<String, KitConfig.Cuarto> rooms = KitConfig.get().cuartos;
        if (rooms == null || rooms.isEmpty()) rooms = KitConfig.defaultRooms();
        int total = 0;
        for (KitConfig.Cuarto c : rooms.values()) total += Math.max(0, c.peso);
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        for (KitConfig.Cuarto c : rooms.values()) {
            roll -= Math.max(0, c.peso);
            if (roll < 0) return c;
        }
        return null;
    }

    private static KitConfig.Mueble pickFurniture(KitConfig.Cuarto room, RandomSource random) {
        int total = 0;
        for (KitConfig.Mueble m : room.muebles) total += Math.max(0, m.peso);
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        for (KitConfig.Mueble m : room.muebles) {
            roll -= Math.max(0, m.peso);
            if (roll < 0) return m;
        }
        return null;
    }

    private InteriorDecorator() {}
}
