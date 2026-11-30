package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Vehicle Restored no genera vehículos en el mundo: solo se fabrican. Aquí se dejan vehículos
 * abandonados al generarse los chunks: en calles, gasolineras, cocheras, talleres, granjas y retenes.
 * Salen con poca gasolina, golpeados, de color al azar y sin llave.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class VehicleSpawner {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/vehiculos");
    private static final String NS = "vehicle_restored";
    private static final Queue<long[]> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int MAX_QUEUE = 4000;
    private static int spawned;

    /** Vehículo, peso. */
    private record Pick(String id, int weight) {}

    private static final Pick[] STREET = {
            new Pick("smart_car", 10), new Pick("sports_car", 6), new Pick("mini_bus", 5), new Pick("moped", 6),
            new Pick("dirt_bike", 3), new Pick("mini_bike", 3), new Pick("off_roader", 3), new Pick("golf_cart", 2),
            new Pick("quad_bike", 2), new Pick("atv", 2), new Pick("shopping_cart", 2)};
    private static final Pick[] COUNTRY = {
            new Pick("off_roader", 4), new Pick("atv", 3), new Pick("dirt_bike", 3), new Pick("dune_buggy", 2),
            new Pick("tractor", 2), new Pick("quad_bike", 2), new Pick("smart_car", 2)};
    private static final Pick[] CARS = {
            new Pick("smart_car", 6), new Pick("sports_car", 3), new Pick("mini_bus", 3), new Pick("off_roader", 2), new Pick("moped", 2)};
    private static final Pick[] OFFICIAL = {new Pick("mini_bus", 3), new Pick("off_roader", 3)};

    /** Qué deja cada uno de nuestros edificios: probabilidad, mínimo, máximo, lista. */
    private record Rule(double chance, int min, int max, Pick[] pool, boolean noEngine) {}

    private static final Map<String, Rule> BUILDINGS = Map.ofEntries(
            Map.entry("gasolinera", new Rule(0.85, 1, 2, CARS, false)),
            Map.entry("supermercado", new Rule(0.95, 2, 4, new Pick[]{new Pick("shopping_cart", 1)}, false)),
            Map.entry("tiendita", new Rule(0.25, 1, 1, new Pick[]{new Pick("moped", 2), new Pick("shopping_cart", 1)}, false)),
            Map.entry("taller", new Rule(0.95, 1, 2, CARS, true)),
            Map.entry("casa_cochera", new Rule(0.65, 1, 1, CARS, false)),
            Map.entry("granja", new Rule(0.85, 1, 1, new Pick[]{new Pick("tractor", 4), new Pick("off_roader", 1)}, false)),
            Map.entry("reten", new Rule(0.85, 1, 1, new Pick[]{new Pick("off_roader", 1)}, false)),
            Map.entry("bodega", new Rule(0.45, 1, 1, new Pick[]{new Pick("mini_bus", 1)}, false)),
            Map.entry("policia", new Rule(0.6, 1, 1, OFFICIAL, false)),
            Map.entry("bomberos", new Rule(0.5, 1, 1, OFFICIAL, false)),
            Map.entry("hospital_grande", new Rule(0.5, 1, 1, OFFICIAL, false)),
            Map.entry("motel", new Rule(0.6, 1, 2, CARS, false)),
            Map.entry("escuela", new Rule(0.4, 1, 1, new Pick[]{new Pick("mini_bus", 1)}, false)),
            // casas no rectangulares con cochera o cajón (tools/casas.py)
            Map.entry("casa02", new Rule(0.6, 1, 1, CARS, false)),
            Map.entry("casa07", new Rule(0.6, 1, 1, CARS, false)),
            Map.entry("casa08", new Rule(0.6, 1, 2, CARS, false)),
            Map.entry("casa12", new Rule(0.6, 1, 1, CARS, false)),
            Map.entry("casa18", new Rule(0.6, 1, 1, CARS, false)),
            Map.entry("casa10", new Rule(0.5, 1, 1, new Pick[]{new Pick("tractor", 2), new Pick("off_roader", 2), new Pick("atv", 1)}, false)));

    // ------------------------------------------------------------------ eventos

    public static boolean present() {
        return ModList.get().isLoaded(NS);
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!KitConfig.settings().vehiculos_abandonados || !present()) return;
        if (QUEUE.size() < MAX_QUEUE) QUEUE.add(new long[]{event.getChunk().getPos().toLong(), 0});
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
        ServerLevel level = event.getServer().overworld();
        int budget = QUEUE.size();
        for (int i = 0; i < 3 && budget-- > 0 && !QUEUE.isEmpty(); i++) {
            long[] e = QUEUE.poll();
            try {
                if (!process(level, new ChunkPos(e[0])) && e[1] < 600) QUEUE.add(new long[]{e[0], e[1] + 1});
            } catch (RuntimeException ex) {
                LOG.warn("No se pudo dejar un vehículo en {}", new ChunkPos(e[0]), ex);
            }
        }
    }

    /** @return false para reintentar (el edificio aún no se gira o el chunk no está cargado). */
    private static boolean process(ServerLevel level, ChunkPos cp) {
        if (!level.hasChunk(cp.x, cp.z)) return false;
        CiudadPlacer.asegurarAgua(level, cp);    // que ningún auto quede donde va un río
        KitConfig.Ajustes cfg = KitConfig.settings();
        RandomSource r = RandomSource.create(level.getSeed() ^ cp.toLong() * 0x9E3779B97F4A7C15L);
        LostCitiesCompat.Chunk info = LostCitiesCompat.present() ? LostCitiesCompat.chunk(level, cp.x, cp.z) : null;

        if (info != null && info.ours()) {
            if (!BuildingOrienter.settled(level, cp.x, cp.z)) return false;
            String key = BuildingOrienter.key(info.type());
            Rule rule = key == null ? null : BUILDINGS.get(key);
            if (rule == null || r.nextDouble() >= rule.chance()) return true;
            // En edificios de varios chunks la regla se reparte: cada chunk tira por su cuenta, con menos.
            // Nivel de la calle: sin él no se sabe qué es azotea, así que se reintenta (y si nunca aparece, no hay auto).
            Integer street = streetLevel(level, cp);
            if (street == null) return false;
            int n = rule.min() + (rule.max() > rule.min() ? r.nextInt(rule.max() - rule.min() + 1) : 0);
            List<BlockPos> marks = parkingMarks(level, cp, street);
            for (int i = 0; i < n; i++) {
                BlockPos at = null;
                while (!marks.isEmpty() && at == null) at = fits(level, marks.remove(r.nextInt(marks.size())).above());
                if (at == null) at = ground(level, cp, r, street + 1);
                if (at != null) spawn(level, at, pick(rule.pool(), r), r, rule.noEngine() && r.nextFloat() < 0.6f);
            }
            return true;
        }
        if (info != null && info.city()) {
            if (info.building()) return true;   // edificios que no son nuestros: nada
            if (!BuildingOrienter.settled(level, cp.x, cp.z)) return false;   // ciudad propia: calle aún sin pintar
            if (r.nextDouble() < cfg.vehiculos_probabilidad_calle) {
                int n = r.nextFloat() < 0.2f ? 2 : 1;
                for (int i = 0; i < n; i++) {
                    BlockPos at = ground(level, cp, r, Integer.MAX_VALUE);
                    if (at != null) spawn(level, at, pick(STREET, r), r, r.nextFloat() < 0.15f);
                }
            }
            return true;
        }
        if (r.nextDouble() < cfg.vehiculos_probabilidad_campo) {
            BlockPos at = ground(level, cp, r, Integer.MAX_VALUE);
            if (at != null) spawn(level, at, pick(COUNTRY, r), r, r.nextFloat() < 0.3f);
        }
        return true;
    }

    /** Vehículos de una base militar: en sus marcas amarillas (todoterrenos), 2 a 4. */
    public static void military(ServerLevel level, net.minecraft.world.level.levelgen.structure.BoundingBox box, RandomSource r) {
        if (!present() || !KitConfig.settings().vehiculos_abandonados) return;
        List<BlockPos> marks = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++)
            for (int z = box.minZ(); z <= box.maxZ(); z++)
                for (int y = box.minY(); y <= Math.min(box.maxY(), box.minY() + 3); y++)
                    if (level.getBlockState(p.set(x, y, z)).is(Blocks.YELLOW_CONCRETE)) marks.add(new BlockPos(x, y, z));
        int n = 2 + r.nextInt(3);
        for (int i = 0; i < n && !marks.isEmpty(); i++) {
            BlockPos at = fits(level, marks.remove(r.nextInt(marks.size())).above());
            if (at != null) spawn(level, at, r.nextFloat() < 0.8f ? "off_roader" : "atv", r, r.nextFloat() < 0.3f);
        }
    }

    // ------------------------------------------------------------------ lugar

    /**
     * Altura de la calle junto a un edificio: el piso más bajo de los chunks de ciudad sin edificio (calles, plazas)
     * de alrededor. Null si todavía no hay ninguno cargado.
     */
    private static Integer streetLevel(ServerLevel level, ChunkPos cp) {
        Integer best = null;
        for (int ring = 1; ring <= 3 && best == null; ring++)
            for (int dx = -ring; dx <= ring; dx++)
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    int cx = cp.x + dx, cz = cp.z + dz;
                    if (!level.hasChunk(cx, cz)) continue;
                    LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, cx, cz);
                    if (c == null || !c.city() || c.building()) continue;
                    for (int i = 0; i < 9; i++) {
                        int x = (cx << 4) + 2 + (i % 3) * 6, z = (cz << 4) + 2 + (i / 3) * 6;
                        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        if (best == null || y < best) best = y;
                    }
                }
        return best;
    }

    /** Marcas amarillas de estacionamiento (cocheras, talleres) a nivel de calle: nunca las de la azotea (helipuerto). */
    private static List<BlockPos> parkingMarks(ServerLevel level, ChunkPos cp, int street) {
        List<BlockPos> out = new ArrayList<>();
        int y0 = Math.max(level.getMinBuildHeight(), street - 4), y1 = street + 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX() + 1; x < cp.getMaxBlockX(); x++)
            for (int z = cp.getMinBlockZ() + 1; z < cp.getMaxBlockZ(); z++)
                for (int y = y0; y <= y1; y++) {
                    if (level.getBlockState(p.set(x, y, z)).is(Blocks.YELLOW_CONCRETE) && level.getBlockState(p.set(x, y + 1, z)).isAir()) {
                        out.add(new BlockPos(x, y, z));
                        break;
                    }
                }
        return out;
    }

    /** Un lugar a nivel de piso (calle, banqueta, patio), nunca más alto que maxY: así no cae en una azotea. */
    private static BlockPos ground(ServerLevel level, ChunkPos cp, RandomSource r, int maxY) {
        int low = Integer.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            int x = cp.getMinBlockX() + 2 + (i % 4) * 4, z = cp.getMinBlockZ() + 2 + (i / 4) * 4;
            low = Math.min(low, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
        }
        for (int tries = 0; tries < 24; tries++) {
            int x = cp.getMinBlockX() + 2 + r.nextInt(12), z = cp.getMinBlockZ() + 2 + r.nextInt(12);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > low + 1 || y > maxY) continue;
            BlockPos at = fits(level, new BlockPos(x, y, z));
            if (at != null) return at;
        }
        return null;
    }

    /** Hay suelo firme y parejo de 3×3 y aire de 3 de alto. */
    private static BlockPos fits(ServerLevel level, BlockPos at) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockState below = level.getBlockState(at.offset(dx, -1, dz));
                if (!below.isFaceSturdy(level, at.offset(dx, -1, dz), net.minecraft.core.Direction.UP)) return null;
                if (!below.getFluidState().isEmpty()) return null;
                for (int dy = 0; dy < 3; dy++) {
                    BlockState s = level.getBlockState(at.offset(dx, dy, dz));
                    if (!s.isAir() && !s.is(Blocks.SNOW) && !s.canBeReplaced()) return null;
                    if (!s.getFluidState().isEmpty()) return null;
                }
            }
        if (!level.getEntitiesOfClass(Entity.class, new AABB(at).inflate(2.5)).isEmpty()) return null;
        return at;
    }

    private static String pick(Pick[] pool, RandomSource r) {
        int total = 0;
        for (Pick p : pool) total += p.weight();
        int n = r.nextInt(total);
        for (Pick p : pool) if ((n -= p.weight()) < 0) return p.id();
        return pool[0].id();
    }

    // ------------------------------------------------------------------ vehículo

    private static void spawn(ServerLevel level, BlockPos at, String id, RandomSource r, boolean noEngine) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(NS, id));
        if (type == null) return;
        Entity e = type.create(level);
        if (e == null) return;
        float yaw = r.nextInt(4) * 90f + (r.nextFloat() - 0.5f) * 30f;
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        try {
            CompoundTag tag = e.saveWithoutId(new CompoundTag());
            dress(e, id, tag, r, noEngine);
            e.load(tag);
        } catch (RuntimeException ex) {
            LOG.debug("No se pudieron ajustar los datos de {}", id, ex);
        }
        if (level.addFreshEntity(e)) {
            spawned++;
            if (spawned % 50 == 1) LOG.info("Vehículos abandonados colocados: {} (último {} en {})", spawned, id, at);
        }
    }

    private static final int[][] COLORS = {
            {200, 200, 200}, {40, 40, 40}, {240, 240, 240}, {160, 30, 30}, {30, 60, 140}, {60, 110, 60},
            {200, 170, 60}, {120, 120, 130}, {150, 90, 40}, {90, 30, 30}, {220, 220, 210}, {70, 90, 110}};

    private static void dress(Entity e, String id, CompoundTag tag, RandomSource r, boolean noEngine) {
        int[] c = COLORS[r.nextInt(COLORS.length)];
        float dirt = 0.75f + r.nextFloat() * 0.25f;   // pintura gastada
        tag.putIntArray("Color", new int[]{(int) (c[0] * dirt), (int) (c[1] * dirt), (int) (c[2] * dirt)});
        float maxHealth = tag.contains("MaxHealth") ? tag.getFloat("MaxHealth") : 100f;
        tag.putFloat("Health", maxHealth * (0.3f + r.nextFloat() * 0.5f));
        if (id.equals("shopping_cart")) return;

        String engine = engineType(e, id);
        if (engine != null) {
            if (noEngine) {
                tag.putBoolean("HasEngine", false);
                tag.remove("EngineStack");
            } else {
                String tier = r.nextFloat() < 0.8f ? "iron" : r.nextFloat() < 0.8f ? "gold" : "diamond";
                ItemStack stack = item(tier + "_" + engine + "_engine");
                if (!stack.isEmpty()) {
                    tag.putBoolean("HasEngine", true);
                    tag.put("EngineStack", stack.save(new CompoundTag()));
                }
            }
        }
        ItemStack wheels = item(switch (id) {
            case "off_roader", "tractor", "atv", "quad_bike", "dune_buggy", "dirt_bike" -> "off_road_wheel";
            case "sports_car" -> "sports_wheel";
            case "go_kart" -> "racing_wheel";
            default -> "standard_wheel";
        });
        if (!wheels.isEmpty() && r.nextFloat() < 0.9f) tag.put("WheelStack", wheels.save(new CompoundTag()));
        if (tag.contains("FuelCapacity")) {
            float cap = tag.getFloat("FuelCapacity");
            float pct = r.nextFloat() < 0.25f ? 0f : 0.03f + r.nextFloat() * 0.27f;
            tag.putFloat("CurrentFuel", cap * pct);
        }
        tag.putBoolean("KeyNeeded", false);
    }

    private static ItemStack item(String path) {
        Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(NS, path));
        return it == null || it == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(it);
    }

    /** "small", "large", "electric" o null si no lleva motor. Pregunta al vehículo y si no, usa una tabla. */
    private static String engineType(Entity e, String id) {
        try {
            Object props = call(e, "getProperties");
            Object type = props == null ? null : call(props, "getEngineType");
            if (type != null) {
                String s = type.toString().toLowerCase();
                if (s.contains("none")) return null;
                if (s.contains("electric")) return "electric";
                if (s.contains("large")) return "large";
                if (s.contains("small")) return "small";
            }
        } catch (Throwable ignored) {
        }
        return switch (id) {
            case "smart_car", "golf_cart", "bumper_car" -> "electric";
            case "mini_bus", "off_roader", "tractor", "sports_car", "speed_boat" -> "large";
            case "shopping_cart" -> null;
            default -> "small";
        };
    }

    private static Object call(Object target, String name) throws Exception {
        for (Method m : target.getClass().getMethods())
            if (m.getName().equals(name) && m.getParameterCount() == 0) return m.invoke(target);
        return null;
    }
}
