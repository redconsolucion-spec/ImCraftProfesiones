package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.lost.cityassets.CityStyle;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Variedad de edificios: el edificio de cada chunk se escoge con una semilla propia del chunk, y si sale igual al
 * de un vecino (norte, sur, este u oeste) se vuelve a escoger. Lo usa mixin/LostCitiesStyleMixin sobre
 * CityStyle.getRandomBuilding (mismo estilo y mismas probabilidades de Lost Cities, solo cambia el sorteo).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Variety {

    private static final ThreadLocal<Boolean> INSIDE = ThreadLocal.withInitial(() -> false);
    private static final Map<String, String> RAW = new ConcurrentHashMap<>();
    private static volatile long seed;

    @SubscribeEvent
    public static void onAboutToStart(ServerAboutToStartEvent event) {
        seed = event.getServer().getWorldData().worldGenOptions().seed();
        RAW.clear();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        RAW.clear();
    }

    /** true mientras se pregunta a Lost Cities por un sorteo nuestro (para no entrar en ciclo). */
    public static boolean inside() {
        return INSIDE.get();
    }

    private static long mix(int x, int z, int k) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (k * 0x165667B19E3779F9L);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 29);
    }

    private static String draw(CityStyle style, ChunkCoord c, int k) {
        boolean was = INSIDE.get();
        INSIDE.set(true);
        try {
            return style.getRandomBuilding(new Random(mix(c.chunkX(), c.chunkZ(), k)), c);
        } finally {
            INSIDE.set(was);
        }
    }

    private static String raw(CityStyle style, ChunkCoord c) {
        String key = style.getName() + "|" + c.chunkX() + "|" + c.chunkZ();
        String v = RAW.get(key);
        if (v == null) {
            v = draw(style, c, 0);
            if (v == null) return null;
            if (RAW.size() > 200_000) RAW.clear();
            RAW.put(key, v);
        }
        return v;
    }

    /** Edificio de este chunk sin repetir el de los vecinos; null = dejar el que eligió Lost Cities. */
    public static String pick(CityStyle style, ChunkCoord c) {
        if (!KitConfig.settings().edificios_sin_repetir) return null;
        String mine = raw(style, c);
        if (mine == null) return null;
        Set<String> banned = new HashSet<>();
        for (ChunkCoord n : new ChunkCoord[]{c.west(), c.east(), c.north(), c.south()}) {
            String r = raw(style, n);
            if (r != null) banned.add(r);
        }
        if (!banned.contains(mine)) return mine;
        for (int k = 1; k <= 12; k++) {
            String alt = draw(style, c, k);
            if (alt != null && !banned.contains(alt)) return alt;
        }
        return mine;
    }

    private Variety() {}
}
