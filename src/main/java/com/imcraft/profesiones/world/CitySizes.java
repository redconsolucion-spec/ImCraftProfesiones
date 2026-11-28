package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.City;
import mcjty.lostcities.worldgen.lost.cityassets.AssetRegistries;
import mcjty.lostcities.worldgen.lost.cityassets.CityStyle;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tamaños de ciudad: separación entre centros y estilo según el radio (lo usa mixin/LostCitiesCityMixin), y la
 * zona de cada punto está en {@link Zones}. Esta clase solo se carga si Lost Cities está instalado (la usa el mixin).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class CitySizes {

    public static final String STYLE_PUEBLO = "lostcities:citystyle_imcraft_pueblo";
    public static final String STYLE_METROPOLI = "lostcities:citystyle_imcraft_metropoli";

    private static final ThreadLocal<Boolean> RAW = ThreadLocal.withInitial(() -> false);
    private static final Map<Long, Boolean> RAW_CACHE = new ConcurrentHashMap<>();
    private static final Map<Long, Boolean> KEEP_CACHE = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        RAW_CACHE.clear();
        KEEP_CACHE.clear();
        OWNER_CACHE.clear();
    }

    /** true mientras se pregunta por un centro "crudo" (sin la regla de separación). */
    public static boolean raw() {
        return RAW.get();
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    private static boolean rawCenter(ChunkCoord c, IDimensionInfo provider) {
        return RAW_CACHE.computeIfAbsent(key(c.chunkX(), c.chunkZ()), k -> {
            boolean was = RAW.get();
            RAW.set(true);
            try {
                return City.isCityCenter(c, provider);
            } finally {
                RAW.set(was);
            }
        });
    }

    private static long priority(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 29);
    }

    /** Un centro se queda si ningún otro centro más fuerte está a menos de ciudad_separacion bloques. */
    public static boolean keepCenter(ChunkCoord coord, IDimensionInfo provider) {
        int sep = KitConfig.settings().ciudad_separacion;
        if (sep <= 0) return true;
        return KEEP_CACHE.computeIfAbsent(key(coord.chunkX(), coord.chunkZ()), k -> {
            int r = (sep + 15) / 16;
            long seed = provider.getSeed();
            long mine = priority(seed, coord.chunkX(), coord.chunkZ());
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if ((dx == 0 && dz == 0) || dx * dx + dz * dz > r * r) continue;
                    int x = coord.chunkX() + dx, z = coord.chunkZ() + dz;
                    long other = priority(seed, x, z);
                    if (other < mine || (other == mine && (x < coord.chunkX() || (x == coord.chunkX() && z < coord.chunkZ())))) continue;
                    if (rawCenter(new ChunkCoord(coord.dimension(), x, z), provider)) return false;
                }
            return true;
        });
    }

    /**
     * Radio de un centro por sorteo fijo (semilla del mundo + posición): pueblo, ciudad o metrópoli según los
     * porcentajes de la config, y dentro de cada tipo un radio al azar de su rango. Lo usa el mixin en
     * City.getCityRadius, así Lost Cities, la ciudad dueña de cada chunk y el mapa ven el mismo radio.
     */
    public static float radius(ChunkCoord coord, IDimensionInfo provider, float original) {
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.tamanos_por_sorteo) return original;
        long h = priority(provider.getSeed() ^ 0x52414449L, coord.chunkX(), coord.chunkZ());
        double u = (h >>> 11) * 0x1.0p-53;
        double v = ((h * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
        int min = Math.max(16, s.ciudad_radio_min), max = Math.max(min + 40, s.ciudad_radio_max);
        int pc = Math.max(min + 10, s.ciudad_radio_pueblo), mc = Math.max(pc + 20, s.ciudad_radio_metropoli);
        double lo, hi;
        if (u < s.pueblo_porcentaje) {
            lo = min;
            hi = pc - 10;
        } else if (u < s.pueblo_porcentaje + s.metropoli_porcentaje) {
            lo = mc + 5;
            hi = max;
        } else {
            lo = pc + 5;
            hi = mc - 5;
        }
        return (float) (lo + v * Math.max(0, hi - lo));
    }

    /** Ciudad dueña de un chunk: centro (en chunks) y radio (en bloques). */
    public record Owner(int centerX, int centerZ, float radius) {}

    private static final Owner NO_OWNER = new Owner(Integer.MIN_VALUE, Integer.MIN_VALUE, 0);
    private static final Map<Long, Owner> OWNER_CACHE = new ConcurrentHashMap<>();

    /**
     * El centro de ciudad más cercano (en proporción a su radio) que alcanza este chunk, o null. Misma regla que usa
     * Lost Cities para repartir estilos (distancia menor al radio); con la separación entre centros solo suele haber uno.
     */
    public static Owner owner(ChunkCoord coord, IDimensionInfo provider) {
        Owner o = OWNER_CACHE.computeIfAbsent(key(coord.chunkX(), coord.chunkZ()), k -> {
            int maxR = Math.max(16, KitConfig.settings().ciudad_radio_max);
            int r = (maxR + 15) / 16 + 1;
            Owner best = NO_OWNER;
            double bestF = 0;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    double dist = Math.sqrt((dx * 16.0) * (dx * 16.0) + (dz * 16.0) * (dz * 16.0));
                    if (dist > maxR) continue;
                    ChunkCoord c = new ChunkCoord(coord.dimension(), coord.chunkX() + dx, coord.chunkZ() + dz);
                    if (!City.isCityCenter(c, provider)) continue;
                    float rad = City.getCityRadius(c, provider);
                    if (dist >= rad) continue;
                    double f = (rad - dist) / rad;
                    if (f > bestF) {
                        bestF = f;
                        best = new Owner(c.chunkX(), c.chunkZ(), rad);
                    }
                }
            return best;
        });
        return o == NO_OWNER ? null : o;
    }

    /** Para quien no conoce las clases de Lost Cities (LostCitiesCompat): provider es un IDimensionInfo. */
    public static Owner ownerAt(Object provider, int chunkX, int chunkZ) {
        if (!(provider instanceof IDimensionInfo p)) return null;
        return owner(new ChunkCoord(p.getType(), chunkX, chunkZ), p);
    }

    /** Estilo de un chunk según su ciudad dueña; null = dejar el que eligió Lost Cities (ciudad normal). */
    public static CityStyle chunkStyle(ChunkCoord coord, IDimensionInfo provider) {
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.ciudad_estilos_por_tamano) return null;
        Owner o = owner(coord, provider);
        if (o == null) return null;
        String name = o.radius() < s.ciudad_radio_pueblo ? STYLE_PUEBLO : o.radius() >= s.ciudad_radio_metropoli ? STYLE_METROPOLI : null;
        if (name == null) return null;
        try {
            Object a = AssetRegistries.CITYSTYLES.get(provider.getWorld(), name);
            if (a instanceof CityStyle cs) {
                cs.init(provider.getWorld());
                return cs;
            }
        } catch (Throwable t) {
            if (!styleWarned) {
                styleWarned = true;
                org.slf4j.LoggerFactory.getLogger("imcraftprof/lostcities").warn("No se pudo usar el estilo {}", name, t);
            }
        }
        return null;
    }

    private static volatile boolean styleWarned;

    private CitySizes() {}
}
