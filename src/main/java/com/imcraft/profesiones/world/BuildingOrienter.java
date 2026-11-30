package com.imcraft.profesiones.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Gira nuestros edificios para que la entrada (y la banqueta ancha) mire hacia la calle.
 * Lost Cities siempre los coloca con la entrada al norte; aquí, al generarse, se revisa qué hay
 * alrededor y se giran una sola vez. Los cuadrados giran a cualquier lado; los rectangulares solo 180°.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class BuildingOrienter {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/orientacion");
    private static final Queue<long[]> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int MAX_QUEUE = 4000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static Map<String, int[]> sizes;

    // ------------------------------------------------------------------ tamaños de nuestros edificios

    private static Map<String, int[]> sizes() {
        if (sizes == null) {
            Map<String, int[]> m = new HashMap<>();
            try (InputStream in = BuildingOrienter.class.getResourceAsStream("/data/imcraftprof/edificios.json")) {
                if (in != null) {
                    JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (String k : o.keySet()) {
                        var a = o.getAsJsonArray(k);
                        m.put(k, new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
                    }
                }
            } catch (Exception e) {
                LOG.warn("No se pudo leer la lista de edificios", e);
            }
            sizes = m;
        }
        return sizes;
    }

    /** "imcraftprof:hospital_grande01" -> {clave, mx, mz, ancho, fondo}. */
    private record Member(String key, int mx, int mz, int cw, int ch) {}

    private static Member member(String type) {
        if (type == null || !type.startsWith("imcraftprof:")) return null;
        String name = type.substring("imcraftprof:".length());
        int[] s = sizes().get(name);
        if (s != null && s[0] * s[1] == 1) return new Member(name, 0, 0, 1, 1);
        if (name.length() > 2) {
            String key = name.substring(0, name.length() - 2);
            int[] m = sizes().get(key);
            if (m != null) {
                int mx = name.charAt(name.length() - 2) - '0';
                int mz = name.charAt(name.length() - 1) - '0';
                return new Member(key, mx, mz, m[0], m[1]);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!KitConfig.settings().orientar_edificios || !LostCitiesCompat.present()) return;
        if (PlanoMundo.propia(level)) return;      // el plano propio pone los edificios ya girados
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
                if (!process(level, new ChunkPos(e[0]), e[1]) && e[1] < 400) QUEUE.add(new long[]{e[0], e[1] + 1});
            } catch (RuntimeException ex) {
                LOG.warn("No se pudo orientar el edificio en {}", new ChunkPos(e[0]), ex);
            }
        }
    }

    /** ¿Ya se giró (o no hace falta girar) el edificio de este chunk? */
    public static boolean settled(ServerLevel level, int cx, int cz) {
        if (PlanoMundo.propia(level)) return CiudadPlacer.listo(level, cx, cz);   // edificio puesto / calle pintada
        if (!KitConfig.settings().orientar_edificios) return true;
        LostCitiesCompat.Chunk info = LostCitiesCompat.chunk(level, cx, cz);
        if (info == null || !info.ours()) return true;
        Member m = member(info.type());
        if (m == null) return true;
        return Data.get(level).done.contains(ChunkPos.asLong(cx - m.mx(), cz - m.mz()));
    }

    /** "imcraftprof:taller10" -> "taller"; null si no es nuestro. */
    public static String key(String type) {
        Member m = member(type);
        return m == null ? null : m.key();
    }

    /** @return false si hay que reintentar más tarde (faltan chunks por cargar). */
    private static boolean process(ServerLevel level, ChunkPos cp, long tries) {
        if (!level.hasChunk(cp.x, cp.z)) return false;
        LostCitiesCompat.Chunk info = LostCitiesCompat.chunk(level, cp.x, cp.z);
        if (info == null || !info.ours()) return true;
        Member m = member(info.type());
        if (m == null) return true;
        int ox = cp.x - m.mx(), oz = cp.z - m.mz();
        Data data = Data.get(level);
        long key = ChunkPos.asLong(ox, oz);
        if (data.done.contains(key)) return true;
        for (int x = 0; x < m.cw(); x++)
            for (int z = 0; z < m.ch(); z++)
                if (!level.hasChunk(ox + x, oz + z)) return false;
        // Lost Cities pone el botín (y nuestras marcas de muebles) unos ticks después de generar el chunk. Si giramos
        // antes, los barriles se mueven sin marca y la marca cae en otro bloque. Esperar a que termine (máx. ~300 intentos).
        if (tries < 300)
            for (int x = 0; x < m.cw(); x++)
                for (int z = 0; z < m.ch(); z++)
                    if (LostCitiesCompat.pendingTodo(level, ox + x, oz + z)) return false;
        Direction side = streetSide(level, ox, oz, m.cw(), m.ch());
        Rotation rot = switch (side) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        if (rot != Rotation.NONE) rotate(level, ox << 4, oz << 4, m.cw() * 16, m.ch() * 16, rot);
        data.done.add(key);
        data.setDirty();
        if (rot != Rotation.NONE) LOG.debug("{} en {},{} girado hacia {}", m.key(), ox << 4, oz << 4, side);
        return true;
    }

    /** El lado con más calle alrededor. Los rectangulares solo pueden quedar al norte o al sur. */
    private static Direction streetSide(ServerLevel level, int ox, int oz, int cw, int ch) {
        Direction best = Direction.NORTH;
        double bestScore = -1;
        for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            if (cw != ch && (d == Direction.EAST || d == Direction.WEST)) continue;
            double score = 0;
            int n = (d == Direction.NORTH || d == Direction.SOUTH) ? cw : ch;
            for (int i = 0; i < n; i++) {
                int cx, cz;
                switch (d) {
                    case NORTH -> { cx = ox + i; cz = oz - 1; }
                    case SOUTH -> { cx = ox + i; cz = oz + ch; }
                    case EAST -> { cx = ox + cw; cz = oz + i; }
                    default -> { cx = ox - 1; cz = oz + i; }
                }
                LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, cx, cz);
                if (c == null) continue;
                if (c.city() && !c.building()) score += 1.0;      // calle o parque
                else if (!c.city()) score += 0.4;                // campo abierto
            }
            score /= n;
            if (score > bestScore + 1e-6) {
                bestScore = score;
                best = d;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ giro

    private static void rotate(ServerLevel level, int x0, int z0, int w, int d, Rotation rot) {
        int yMin = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 16);
        int yMax = yMin;
        for (int x = 0; x < w; x++)
            for (int z = 0; z < d; z++)
                yMax = Math.max(yMax, level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + x, z0 + z) + 1);
        yMax = Math.min(yMax, level.getMaxBuildHeight() - 1);
        int h = yMax - yMin + 1;
        BlockState[] states = new BlockState[w * d * h];
        Map<Integer, CompoundTag> tags = new HashMap<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 0; y < h; y++)
            for (int z = 0; z < d; z++)
                for (int x = 0; x < w; x++) {
                    p.set(x0 + x, yMin + y, z0 + z);
                    int i = (y * d + z) * w + x;
                    states[i] = level.getBlockState(p);
                    BlockEntity be = level.getBlockEntity(p);
                    if (be != null) tags.put(i, be.saveWithFullMetadata());
                }
        // Minecraft todavía no registró algunos puntos de interés (camas, campanas) de estos chunks recién
        // generados; registrarlos antes evita los avisos "POI data mismatch" al reemplazarlos.
        var poi = level.getPoiManager();
        for (int y = 0; y < h; y++)
            for (int z = 0; z < d; z++)
                for (int x = 0; x < w; x++) {
                    int i = (y * d + z) * w + x;
                    BlockPos at = new BlockPos(x0 + x, yMin + y, z0 + z);
                    net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(states[i]).ifPresent(type -> {
                        if (poi.getType(at).isEmpty()) poi.add(at, type);
                    });
                }
        // quitar los contenedores primero para que nada suelte su contenido
        for (int i : tags.keySet()) {
            int x = i % w, z = (i / w) % d, y = i / (w * d);
            level.removeBlockEntity(new BlockPos(x0 + x, yMin + y, z0 + z));
        }
        for (int y = 0; y < h; y++)
            for (int z = 0; z < d; z++)
                for (int x = 0; x < w; x++) {
                    int i = (y * d + z) * w + x;
                    int[] n = map(x, z, w, d, rot);
                    p.set(x0 + n[0], yMin + y, z0 + n[1]);
                    level.setBlock(p, states[i].rotate(rot), FLAGS);
                }
        for (Map.Entry<Integer, CompoundTag> e : tags.entrySet()) {
            int i = e.getKey();
            int x = i % w, z = (i / w) % d, y = i / (w * d);
            int[] n = map(x, z, w, d, rot);
            BlockPos np = new BlockPos(x0 + n[0], yMin + y, z0 + n[1]);
            BlockEntity be = level.getBlockEntity(np);
            if (be == null) continue;
            CompoundTag t = e.getValue().copy();
            t.putInt("x", np.getX());
            t.putInt("y", np.getY());
            t.putInt("z", np.getZ());
            be.load(t);
            be.setChanged();
        }
    }

    /** Nueva posición dentro del área al girar alrededor de su centro. */
    private static int[] map(int x, int z, int w, int d, Rotation rot) {
        return switch (rot) {
            case CLOCKWISE_90 -> new int[]{d - 1 - z, x};
            case CLOCKWISE_180 -> new int[]{w - 1 - x, d - 1 - z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, w - 1 - x};
            default -> new int[]{x, z};
        };
    }

    // ------------------------------------------------------------------ datos guardados

    public static final class Data extends SavedData {
        final LongOpenHashSet done = new LongOpenHashSet();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_orientacion");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            for (long l : tag.getLongArray("edificios")) d.done.add(l);
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLongArray("edificios", done.toLongArray());
            return tag;
        }
    }
}
