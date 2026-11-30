package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Coloca lo planeado por {@link WorldMap}: el cerco de cuarentena (por columnas, al generarse cada chunk) y las
 * plantillas del campo (puestos, bases militares, ranchos, pueblitos) cuando ya están cargados todos sus chunks.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class CampoPlacer {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/campo");
    private static final Queue<long[]> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int MAX_QUEUE = 6000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Largo de cada tramo del cerco (malla / trinchera de costales). */
    private static final int SECTION = 48;

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (QUEUE.size() < MAX_QUEUE) QUEUE.add(new long[]{event.getChunk().getPos().toLong(), event.isNewChunk() ? 1 : 0});
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ServerLevel level = event.getServer().overworld();
        WorldMap.Data d = WorldMap.data(level);
        if (!d.computed) return;                      // todavía no hay plan: esperar
        // cola de chunks recién cargados: hasta 64 por tick o 4 ms, lo que pase primero (antes 6: se quedaba atrás)
        long until = System.nanoTime() + 4_000_000L;
        for (int i = 0; i < 64 && !QUEUE.isEmpty() && System.nanoTime() < until; i++) {
            long[] e = QUEUE.poll();
            ChunkPos cp = new ChunkPos(e[0]);
            if (!level.hasChunk(cp.x, cp.z)) continue;
            try {
                CiudadPlacer.asegurarAgua(level, cp);        // ríos y lagos del plano propio antes que el cerco
                if (e[1] == 1 && d.half > 0 && KitConfig.settings().cerco) fence(level, d, cp);
                for (WorldMap.Planned p : d.at(cp.x, cp.z)) tryPlace(level, d, p);
            } catch (RuntimeException ex) {
                LOG.warn("Error en el campo, chunk {}", cp, ex);
            }
        }
        // respaldo: cada 5 s, lo planeado cerca de cada jugador (por si la cola se saltó algo)
        if (event.getServer().getTickCount() % 100 == 0) {
            for (var pl : level.players()) {
                for (WorldMap.Planned p : List.copyOf(d.planned)) {
                    if (d.placed.contains(p.id())) continue;
                    int[] sz = p.size();
                    double dx = p.x() + sz[0] / 2.0 - pl.getX(), dz = p.z() + sz[1] / 2.0 - pl.getZ();
                    if (dx * dx + dz * dz > 160 * 160) continue;
                    try {
                        tryPlace(level, d, p);
                    } catch (RuntimeException ex) {
                        LOG.warn("Error al poner {} en {} {}", p.type(), p.x(), p.z(), ex);
                    }
                }
            }
        }
    }

    private enum Result { PLACED, SKIP, RETRY, MOVED }

    private static void tryPlace(ServerLevel level, WorldMap.Data d, WorldMap.Planned p) {
        if (d.placed.contains(p.id()) || !d.planned.contains(p) || !loaded(level, p)) return;
        for (int x = p.minChunkX(); x <= p.maxChunkX(); x++)
            for (int z = p.minChunkZ(); z <= p.maxChunkZ(); z++) CiudadPlacer.asegurarAgua(level, new ChunkPos(x, z));
        Result res = place(level, d, p);
        if (res == Result.PLACED || res == Result.SKIP) {
            d.placed.add(p.id());
            d.setDirty();
        }
    }

    private static boolean loaded(ServerLevel level, WorldMap.Planned p) {
        for (int x = p.minChunkX(); x <= p.maxChunkX(); x++)
            for (int z = p.minChunkZ(); z <= p.maxChunkZ(); z++)
                if (!level.hasChunk(x, z)) return false;
        return true;
    }

    // ------------------------------------------------------------------ cerco

    /** Las columnas del cerco que caen en este chunk. */
    private static void fence(ServerLevel level, WorldMap.Data d, ChunkPos cp) {
        int x0 = d.cx - d.half, x1 = d.cx + d.half, z0 = d.cz - d.half, z1 = d.cz + d.half;
        int bx0 = cp.getMinBlockX(), bx1 = cp.getMaxBlockX(), bz0 = cp.getMinBlockZ(), bz1 = cp.getMaxBlockZ();
        // lados norte y sur (líneas a lo largo de x); afuera = -z / +z
        for (int lineZ : new int[]{z0, z1}) {
            if (lineZ < bz0 || lineZ > bz1) continue;
            int out = lineZ == z0 ? -1 : 1;
            for (int x = Math.max(bx0, x0); x <= Math.min(bx1, x1); x++)
                if (!d.skip.contains(WorldMap.pack(x, lineZ))) column(level, x, lineZ, true, out, x - x0);
        }
        for (int lineX : new int[]{x0, x1}) {
            if (lineX < bx0 || lineX > bx1) continue;
            int out = lineX == x0 ? -1 : 1;
            for (int z = Math.max(bz0, z0); z <= Math.min(bz1, z1); z++)
                if (!d.skip.contains(WorldMap.pack(lineX, z))) column(level, lineX, z, false, out, z - z0);
        }
        for (int[] e : d.extraAt(cp.x, cp.z)) {
            if (e[2] == FencePlanner.LAND) detourColumn(level, e[0], e[1]);
            else bridgeColumn(level, e[0], e[1], e[2] == FencePlanner.BRIDGE_X);
        }
    }

    /** Desvío alrededor de un lago o por la orilla del mar: trinchera de costales con alambre. */
    private static void detourColumn(ServerLevel level, int x, int z) {
        BlockPos base = groundAt(level, x, z);
        if (base == null) return;
        set(level, base, ModBlocks.COSTALES_R.get().defaultBlockState());
        set(level, base.above(), ModBlocks.COSTALES_R.get().defaultBlockState());
        set(level, base.above(2), ModBlocks.CONCERTINA_R.get().defaultBlockState());
    }

    /** Puente sobre un río: tablón al nivel del agua +1, pilotes cada 4 bloques hasta el fondo, malla con púas. */
    private static void bridgeColumn(ServerLevel level, int x, int z, boolean alongX) {
        int sea = level.getSeaLevel();
        // tablero justo arriba del agua (ríos del mod: al ras de la orilla; agua del generador: al nivel del mar)
        BlockPos deck = new BlockPos(x, Math.max(sea, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)), z);
        BlockPos ground = groundAt(level, x, z);
        if (ground != null && ground.getY() > sea) {
            // en la orilla: cerco normal sobre tierra
            detourColumn(level, x, z);
            return;
        }
        level.setBlock(deck, ModBlocks.TABLON_R.get().defaultBlockState(), FLAGS);
        if (((alongX ? x : z) & 3) == 0) {
            BlockPos.MutableBlockPos q = deck.below().mutable();
            for (int k = 0; k < 40 && q.getY() > level.getMinBuildHeight(); k++) {
                BlockState s = level.getBlockState(q);
                if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced()) break;
                level.setBlock(q, ModBlocks.PILOTE_R.get().defaultBlockState(), FLAGS);
                q.move(Direction.DOWN);
            }
        }
        BlockState malla = conn(ModBlocks.MALLA_R.get().defaultBlockState(), alongX);
        level.setBlock(deck.above(), malla, FLAGS);
        level.setBlock(deck.above(2), malla, FLAGS);
        level.setBlock(deck.above(3), conn(ModBlocks.MALLA_PUAS_R.get().defaultBlockState(), alongX), FLAGS);
    }

    /**
     * Una columna del cerco. alongX: la línea corre a lo largo de x. out: hacia qué lado queda el exterior.
     * t: posición a lo largo del lado (para alternar tramos y sembrar obstáculos).
     */
    private static void column(ServerLevel level, int x, int z, boolean alongX, int out, int t) {
        BlockPos base = groundAt(level, x, z);
        if (base == null) return;
        boolean trinchera = (t / SECTION) % 2 == 1;
        BlockState malla = conn(ModBlocks.MALLA_R.get().defaultBlockState(), alongX);
        BlockState puas = conn(ModBlocks.MALLA_PUAS_R.get().defaultBlockState(), alongX);
        Direction outward = alongX ? (out < 0 ? Direction.NORTH : Direction.SOUTH) : (out < 0 ? Direction.WEST : Direction.EAST);
        if (trinchera) {
            set(level, base, ModBlocks.COSTALES_R.get().defaultBlockState());
            set(level, base.above(), ModBlocks.COSTALES_R.get().defaultBlockState());
            set(level, base.above(2), ModBlocks.CONCERTINA_R.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, alongX ? Direction.NORTH : Direction.EAST));
        } else {
            set(level, base, malla);
            set(level, base.above(), malla);
            set(level, base.above(2), puas);
        }
        // obstáculos del lado de afuera
        int ox = alongX ? 0 : out * 3, oz = alongX ? out * 3 : 0;
        if (trinchera && t % 4 == 0) {
            BlockPos p = groundAt(level, x + ox, z + oz);
            if (p != null) set(level, p, ModBlocks.CABALLETE_R.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, outward));
        } else if (!trinchera && t % 5 == 2) {
            BlockPos p = groundAt(level, x + ox, z + oz);
            if (p != null) set(level, p, ModBlocks.ERIZO_R.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, outward));
        }
        // rollo de alambre en el suelo de afuera, corrido
        int wx = alongX ? 0 : out * 5, wz = alongX ? out * 5 : 0;
        BlockPos w = groundAt(level, x + wx, z + wz);
        if (w != null && t % 7 != 0) set(level, w, ModBlocks.CONCERTINA_R.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, alongX ? Direction.NORTH : Direction.EAST));
    }

    private static BlockState conn(BlockState s, boolean alongX) {
        return s.setValue(IronBarsBlock.EAST, alongX).setValue(IronBarsBlock.WEST, alongX)
                .setValue(IronBarsBlock.NORTH, !alongX).setValue(IronBarsBlock.SOUTH, !alongX);
    }

    /** Primer bloque libre sobre el suelo firme (salta hojas, troncos y plantas); null en agua o si no está cargado. */
    private static BlockPos groundAt(ServerLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y - 1, z);
        while (p.getY() > level.getMinBuildHeight()) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.LOGS) || s.getBlock() instanceof LeavesBlock || s.canBeReplaced() || s.isAir()) {
                p.move(Direction.DOWN);
                continue;
            }
            break;
        }
        BlockState below = level.getBlockState(p);
        if (!below.getFluidState().isEmpty()) return null;
        return p.above().immutable();
    }

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        BlockState cur = level.getBlockState(p);
        if (!cur.isAir() && !cur.canBeReplaced() && !cur.is(BlockTags.LOGS) && !(cur.getBlock() instanceof LeavesBlock)) return;
        level.setBlock(p, s, FLAGS);
    }

    // ------------------------------------------------------------------ plantillas

    private static Result place(ServerLevel level, WorldMap.Data d, WorldMap.Planned p) {
        ResourceLocation id = new ResourceLocation(ImcraftProfesiones.MODID, "campo/" + p.type());
        StructureTemplate tpl = level.getStructureManager().get(id).orElse(null);
        if (tpl == null) {
            LOG.warn("Falta la plantilla {}", id);
            return Result.SKIP;
        }
        int[] size = p.size();
        if (p.type().equals("puesto")) {
            // un puesto no se mete en una ciudad que quedó pegada al cerco
            for (int cx = p.minChunkX(); cx <= p.maxChunkX(); cx++)
                for (int cz = p.minChunkZ(); cz <= p.maxChunkZ(); cz++) {
                    LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, cx, cz);
                    if (c != null && c.city()) {
                        LOG.info("Puesto en {} {}: cae en ciudad, no se pone", p.x(), p.z());
                        return Result.SKIP;
                    }
                }
        }
        // suelo: mediana de alturas de la parte SECA del área; el agua que quede debajo se rellena
        int[] hs = new int[25];
        int dry = 0, water = 0;
        for (int i = 0; i < 25; i++) {
            int x = p.x() + (size[0] - 1) * (i % 5) / 4, z = p.z() + (size[1] - 1) * (i / 5) / 4;
            int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            BlockPos top = new BlockPos(x, surf - 1, z);
            if (!level.getBlockState(top).getFluidState().isEmpty()) water++;
            else hs[dry++] = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        }
        boolean puesto = p.type().equals("puesto");
        if (water > (puesto ? 3 : 12)) {                // puestos: poca agua; bases y ranchos: hasta la mitad
            if (!puesto) {
                int[] spot = WorldMap.dryNear(level, d, new FencePlanner(level), p, 200);
                if (spot != null) {
                    WorldMap.Planned n = d.move(p, spot[0], spot[1]);
                    LOG.info("{} en {} {} cae en agua ({} de 25 puntos): se mueve a {} {}", nombre(p), p.x(), p.z(), water,
                            n.x(), n.z());
                    return Result.MOVED;
                }
            }
            LOG.info("{} en {} {} cae en agua ({} de 25 puntos) y no hay lugar seco cerca: no se pone", nombre(p), p.x(), p.z(), water);
            return Result.SKIP;
        }
        Arrays.sort(hs, 0, dry);
        int ground = hs[dry / 2] - 1;                  // bloque del suelo
        Rotation rot = switch (p.rot()) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rot).setIgnoreEntities(true);
        int below = p.type().equals("pueblito") || p.type().equals("rancho") ? 1 : 0;   // pozo bajo el suelo
        BoundingBox bb = tpl.getBoundingBox(settings, BlockPos.ZERO);
        BlockPos origin = new BlockPos(p.x() - bb.minX(), ground - below - bb.minY(), p.z() - bb.minZ());
        RandomSource r = RandomSource.create(level.getSeed() ^ p.id() * 0x5DEECE66DL);
        tpl.placeInWorld(level, origin, origin, settings, r, Block.UPDATE_CLIENTS);
        BoundingBox placed = tpl.getBoundingBox(settings, origin);
        // rellenar huecos bajo la plantilla (desniveles chicos)
        for (int x = placed.minX(); x <= placed.maxX(); x++)
            for (int z = placed.minZ(); z <= placed.maxZ(); z++) {
                BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(x, ground - 1, z);
                for (int k = 0; k < 24; k++) {        // hondo: también rellena charcos y orillas
                    BlockState s = level.getBlockState(q);
                    if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced()) break;
                    level.setBlock(q, Blocks.DIRT.defaultBlockState(), FLAGS);
                    q.move(Direction.DOWN);
                }
            }
        FurniturePlacer.processArea(level, new BlockPos(placed.minX(), placed.minY(), placed.minZ()),
                new BlockPos(placed.maxX(), placed.maxY(), placed.maxZ()));
        int zombies = switch (p.type()) {
            case "base_militar" -> KitConfig.settings().base_zombies;
            case "puesto" -> r.nextFloat() < 0.5f ? 1 : 0;
            default -> 0;
        };
        for (int i = 0; i < zombies; i++) soldier(level, placed, r);
        if (p.type().equals("base_militar")) VehicleSpawner.military(level, placed, r);
        LOG.info("{} puesto en {} {} {}{}", nombre(p), origin.getX(), origin.getY(), origin.getZ(),
                water > 0 ? " (agua rellenada en " + water + " de 25 puntos)" : "");
        return Result.PLACED;
    }

    private static String nombre(WorldMap.Planned p) {
        return switch (p.type()) {
            case "base_militar" -> "Base militar";
            case "rancho" -> "Rancho";
            case "puesto" -> "Puesto del cerco";
            default -> p.type();
        };
    }

    /** Zombie con uniforme militar que no desaparece (cuida la base). */
    private static void soldier(ServerLevel level, BoundingBox box, RandomSource r) {
        for (int tries = 0; tries < 12; tries++) {
            int x = box.minX() + 2 + r.nextInt(Math.max(1, box.getXSpan() - 4));
            int z = box.minZ() + 2 + r.nextInt(Math.max(1, box.getZSpan() - 4));
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!SpawnManager.standable(level, pos)) continue;
            Zombie zb = EntityType.ZOMBIE.create(level);
            if (zb == null) return;
            zb.getPersistentData().putBoolean(com.imcraft.profesiones.server.ZombieOutfits.MILITARY_TAG, true);
            zb.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360f, 0);
            zb.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
            zb.setPersistenceRequired();
            level.addFreshEntity(zb);
            return;
        }
    }

    private CampoPlacer() {}
}
