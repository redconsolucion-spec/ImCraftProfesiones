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
        if (info == null || !info.building() || info.ours()) return NONE;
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

    /** Un lugar contra la pared: dónde va el mueble y hacia dónde está la pared. */
    private record Spot(BlockPos pos, Direction wall) {}

    private static final String[][] WILDCARDS = {
            {"{madera}", "oak", "spruce", "birch", "dark_oak"},
            {"{color}", "white", "light_gray", "gray", "brown", "blue", "red", "green", "black"},
            {"{cocina}", "white", "light_gray", "gray", "oak", "spruce", "birch", "dark_oak"},
            {"{electro}", "light", "dark"},
            {"{blanco}", "white", "light_gray"},
            {"{cama}", "white", "light_blue", "blue", "gray", "red", "green"},
    };

    private static int decorateFloor(ServerLevel level, List<BlockPos> cells, RandomSource random) {
        Set<BlockPos> free = new HashSet<>(cells);
        Set<BlockPos> blocked = new HashSet<>();

        // Lugares pegados a una pared, sin puerta al lado y con espacio enfrente (no en pasillos de 1).
        List<Spot> spots = new ArrayList<>();
        for (BlockPos pos : cells) {
            Direction wall = null;
            boolean door = false;
            for (Direction d : HORIZONTAL) {
                BlockPos n = pos.relative(d);
                BlockState ns = level.getBlockState(n);
                if (ns.getBlock() instanceof DoorBlock) door = true;
                if (!free.contains(n) && !ns.getCollisionShape(level, n).isEmpty() && wall == null) wall = d;
            }
            if (wall == null || door) continue;
            Direction front = wall.getOpposite();
            if (free.contains(pos.relative(front)) && free.contains(pos.relative(front, 2))) spots.add(new Spot(pos, wall));
        }
        if (spots.isEmpty()) return 0;
        List<List<Spot>> runs = runs(spots);

        KitConfig.Ajustes s = KitConfig.settings();
        int placed = 0;
        List<KitConfig.Cuarto> rooms = pickRooms(random, Math.max(1, s.interiores_cuartos_por_piso));
        for (KitConfig.Cuarto room : rooms) {
            int minSets = Math.max(0, s.interiores_juegos_min);
            int sets = minSets + random.nextInt(Math.max(1, s.interiores_juegos_max - minSets + 1));
            for (int i = 0; i < sets; i++) placed += placeSet(level, room, runs, free, blocked, random);
            // Unos pocos sueltos.
            int minLoose = Math.max(0, s.interiores_muebles_min);
            int loose = minLoose + random.nextInt(Math.max(1, s.interiores_muebles_max - minLoose + 1));
            for (int i = 0; i < loose && !room.muebles.isEmpty(); i++) {
                Spot spot = spots.get(random.nextInt(spots.size()));
                if (!available(level, spot.pos(), free, blocked)) continue;
                KitConfig.Mueble m = pickFurniture(room, random);
                if (m != null && place(level, spot.pos(), spot.wall(), m.bloque, m.botin, free, random)) {
                    reserve(spot, blocked);
                    placed++;
                }
            }
        }
        return placed;
    }

    /** Agrupa los lugares en filas continuas a lo largo de la misma pared. */
    private static List<List<Spot>> runs(List<Spot> spots) {
        java.util.Map<String, List<Spot>> lines = new java.util.HashMap<>();
        for (Spot sp : spots) {
            boolean alongX = sp.wall().getAxis() == Direction.Axis.Z;
            int fixed = alongX ? sp.pos().getZ() : sp.pos().getX();
            lines.computeIfAbsent(sp.wall() + ":" + fixed, k -> new ArrayList<>()).add(sp);
        }
        List<List<Spot>> out = new ArrayList<>();
        for (List<Spot> line : lines.values()) {
            boolean alongX = line.get(0).wall().getAxis() == Direction.Axis.Z;
            line.sort(java.util.Comparator.comparingInt(sp -> alongX ? sp.pos().getX() : sp.pos().getZ()));
            List<Spot> cur = new ArrayList<>();
            int last = Integer.MIN_VALUE / 2;
            for (Spot sp : line) {
                int c = alongX ? sp.pos().getX() : sp.pos().getZ();
                if (c != last + 1 && !cur.isEmpty()) {
                    out.add(cur);
                    cur = new ArrayList<>();
                }
                cur.add(sp);
                last = c;
            }
            if (!cur.isEmpty()) out.add(cur);
        }
        return out;
    }

    private static int placeSet(ServerLevel level, KitConfig.Cuarto room, List<List<Spot>> runs,
                                Set<BlockPos> free, Set<BlockPos> blocked, RandomSource random) {
        if (room.conjuntos == null || room.conjuntos.isEmpty()) return 0;
        for (int attempt = 0; attempt < 6; attempt++) {
            KitConfig.Conjunto set = pickSet(room, random);
            if (set == null || set.piezas.isEmpty()) return 0;
            String[] choice = wildcards(random);
            List<String[]> pieces = resolve(set.piezas, choice, true);
            if (pieces == null) continue;           // falta algún bloque (mod no instalado): otro juego
            pieces.removeIf(java.util.Objects::isNull);
            List<String[]> center = resolve(set.centro, choice, false);
            int n = 0;
            for (String[] pc : pieces) if (!"1".equals(pc[2])) n++;
            if (n == 0) continue;
            List<List<Spot>> fits = new ArrayList<>();
            for (List<Spot> run : runs) if (run.size() >= n) fits.add(run);
            if (fits.isEmpty()) continue;
            List<Spot> run = fits.get(random.nextInt(fits.size()));
            int start = random.nextInt(run.size() - n + 1);
            boolean ok = true;
            for (int i = 0; i < n && ok; i++) ok = available(level, run.get(start + i).pos(), free, blocked);
            if (!ok) continue;
            // La fila del centro necesita su pasillo libre y lugar enfrente.
            int centerSlots = 0;
            for (String[] pc : center) if (pc == null || !"1".equals(pc[2])) centerSlots++;
            if (centerSlots > n) continue;
            int count = 0;
            int i = 0;
            Spot last = null;
            for (String[] pc : pieces) {
                if ("1".equals(pc[2])) {
                    // Va encima de la pieza anterior (microondas sobre la barra, compu sobre el escritorio).
                    if (last != null && level.getBlockState(last.pos().above()).isAir()
                            && place(level, last.pos().above(), last.wall(), pc[0], pc[1], free, random)) count++;
                    continue;
                }
                Spot sp = run.get(start + i++);
                if (place(level, sp.pos(), sp.wall(), pc[0], pc[1], free, random)) count++;
                reserve(sp, blocked);
                last = sp;
            }
            count += placeCenter(level, run, start, center, free, blocked, random);
            // Un hueco a cada lado del juego para que no se peguen los juegos entre sí.
            if (start > 0) blocked.add(run.get(start - 1).pos());
            if (start + n < run.size()) blocked.add(run.get(start + n).pos());
            return count;
        }
        return 0;
    }

    /** Elige un valor por comodín (todo el juego usa la misma madera/color). */
    private static String[] wildcards(RandomSource random) {
        String[] choice = new String[WILDCARDS.length];
        for (int i = 0; i < WILDCARDS.length; i++) choice[i] = WILDCARDS[i][1 + random.nextInt(WILDCARDS[i].length - 1)];
        return choice;
    }

    /**
     * Cambia comodines y valida bloques. Cada pieza: {bloque, botín, encima("1"/"0")}; null = lugar vacío.
     * Si falta un bloque de la fila principal ("strict") se descarta el juego; las piezas de encima
     * o del centro que falten simplemente no se ponen.
     */
    private static List<String[]> resolve(List<String> raws, String[] choice, boolean strict) {
        List<String[]> out = new ArrayList<>();
        if (raws == null) return out;
        for (String raw : raws) {
            String piece = raw == null ? "-" : raw.trim();
            if (piece.isEmpty() || piece.equals("-")) {
                out.add(null);
                continue;
            }
            String top = "0";
            if (piece.startsWith("^")) {
                top = "1";
                piece = piece.substring(1).trim();
            }
            for (int i = 0; i < WILDCARDS.length; i++) piece = piece.replace(WILDCARDS[i][0], choice[i]);
            String loot = "";
            int bar = piece.indexOf('|');
            if (bar >= 0) {
                loot = piece.substring(bar + 1).trim();
                piece = piece.substring(0, bar).trim();
                if (!loot.isEmpty() && !loot.contains(":")) loot = ImcraftProfesiones.MODID + ":casa/" + loot;
            }
            if (!piece.contains(":")) piece = "refurbished_furniture:" + piece;
            Block b = ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(piece));
            if (b == null || b == Blocks.AIR) {
                if (strict && "0".equals(top)) return null;
                if ("0".equals(top)) out.add(null);   // lugar vacío en el centro
                continue;                              // pieza de encima que no existe: se omite
            }
            out.add(new String[]{piece, loot, top});
        }
        return out;
    }

    /** Fila del centro: dos bloques enfrente de la pared, mirando hacia la pared (sala con tele, comedor). */
    private static int placeCenter(ServerLevel level, List<Spot> run, int start, List<String[]> center,
                                   Set<BlockPos> free, Set<BlockPos> blocked, RandomSource random) {
        int count = 0, slot = 0;
        BlockPos last = null;
        Direction lastWall = null;
        for (String[] pc : center) {
            if (pc != null && "1".equals(pc[2])) {
                if (last != null && level.getBlockState(last.above()).isAir()
                        && place(level, last.above(), lastWall, pc[0], pc[1], free, random)) count++;
                continue;
            }
            if (start + slot >= run.size()) break;
            Spot sp = run.get(start + slot++);
            last = null;
            if (pc == null) continue;
            Direction front = sp.wall().getOpposite();
            BlockPos aisle = sp.pos().relative(front);
            BlockPos pos = sp.pos().relative(front, 2);
            if (!free.contains(aisle) || !available(level, pos, free, blocked)) continue;
            // Mira hacia la pared (como si el jugador lo pusiera desde el otro lado).
            if (place(level, pos, front, pc[0], pc[1], free, random)) {
                count++;
                blocked.add(pos);
                blocked.add(aisle);
                last = pos;
                lastWall = front;
            }
        }
        return count;
    }

    private static boolean available(ServerLevel level, BlockPos pos, Set<BlockPos> free, Set<BlockPos> blocked) {
        return free.contains(pos) && !blocked.contains(pos) && level.getBlockState(pos).isAir();
    }

    /** El mueble y el espacio de enfrente quedan reservados (para poder pasar y abrirlo). */
    private static void reserve(Spot sp, Set<BlockPos> blocked) {
        blocked.add(sp.pos());
        blocked.add(sp.pos().relative(sp.wall().getOpposite()));
    }

    private static List<KitConfig.Cuarto> pickRooms(RandomSource random, int count) {
        Map<String, KitConfig.Cuarto> all = KitConfig.get().cuartos;
        if (all == null || all.isEmpty()) all = KitConfig.defaultRooms();
        List<KitConfig.Cuarto> pool = new ArrayList<>(all.values());
        List<KitConfig.Cuarto> out = new ArrayList<>();
        for (int i = 0; i < count && !pool.isEmpty(); i++) {
            int total = 0;
            for (KitConfig.Cuarto c : pool) total += Math.max(0, c.peso);
            if (total <= 0) break;
            int roll = random.nextInt(total);
            for (KitConfig.Cuarto c : pool) {
                roll -= Math.max(0, c.peso);
                if (roll < 0) {
                    out.add(c);
                    pool.remove(c);
                    break;
                }
            }
        }
        return out;
    }

    private static KitConfig.Conjunto pickSet(KitConfig.Cuarto room, RandomSource random) {
        int total = 0;
        for (KitConfig.Conjunto c : room.conjuntos) total += Math.max(0, c.peso);
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        for (KitConfig.Conjunto c : room.conjuntos) {
            roll -= Math.max(0, c.peso);
            if (roll < 0) return c;
        }
        return null;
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

    private static boolean place(ServerLevel level, BlockPos pos, Direction wall, String blockId, String lootId,
                                 Set<BlockPos> free, RandomSource random) {
        Block block = ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(blockId));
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
        state = orient(level, pos, block, state, wall);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        free.remove(pos);
        if (lootId != null && !lootId.isEmpty()) {
            BlockEntity be = level.getBlockEntity(pos);
            ResourceLocation table = ResourceLocation.tryParse(lootId);
            if (table != null) fillContainer(level, pos, be, table, random);
        }
        return true;
    }

    /**
     * Orienta el mueble como si un jugador lo pusiera parado en el cuarto mirando hacia la pared.
     * Así cada mod usa su propia regla (el frente queda hacia el cuarto).
     */
    private static BlockState orient(ServerLevel level, BlockPos pos, Block block, BlockState fallback, Direction wall) {
        try {
            BlockState placed = block.getStateForPlacement(new net.minecraft.world.item.context.DirectionalPlaceContext(
                    level, pos, wall, new net.minecraft.world.item.ItemStack(block.asItem()), Direction.UP));
            if (placed != null) return placed;
        } catch (RuntimeException ignored) {
        }
        Direction facing = wall.getOpposite();
        for (net.minecraft.world.level.block.state.properties.Property<?> prop : fallback.getProperties()) {
            if (prop instanceof net.minecraft.world.level.block.state.properties.DirectionProperty dp
                    && dp.getPossibleValues().contains(facing)) {
                return fallback.setValue(dp, facing);
            }
        }
        return fallback;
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
