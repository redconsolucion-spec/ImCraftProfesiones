package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.City;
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

    /** Estilo del centro según su radio; null = dejar el que eligió Lost Cities (estilo normal o por bioma). */
    public static String styleFor(ChunkCoord coord, IDimensionInfo provider, String current) {
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.ciudad_estilos_por_tamano) return null;
        float r = City.getCityRadius(coord, provider);
        if (r < s.ciudad_radio_pueblo) return STYLE_PUEBLO;
        if (r >= s.ciudad_radio_metropoli) return STYLE_METROPOLI;
        return null;
    }

    private CitySizes() {}
}
