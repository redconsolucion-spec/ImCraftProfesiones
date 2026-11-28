package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Ajusta los perfiles de Lost Cities antes de que arranque el mundo: más edificios, menos parques y fuentes,
 * y sin árboles del bioma dentro de la ciudad. Se hace por reflexión sobre los campos públicos de
 * {@code mcjty.lostcities.config.LostCityProfile} (revisados con javap en LC 1.20-7.5.9); si algo no existe,
 * se registra y se sigue.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class LostCitiesProfiles {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/lostcities");

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (!LostCitiesCompat.present()) return;
        KitConfig.Ajustes cfg = KitConfig.settings();
        if (!cfg.ciudad_ajustar_perfil) return;
        try {
            Class<?> setup = Class.forName("mcjty.lostcities.config.ProfileSetup");
            Map<?, ?> profiles = (Map<?, ?>) setup.getField("STANDARD_PROFILES").get(null);
            int n = 0;
            for (Map.Entry<?, ?> e : profiles.entrySet()) {
                Object p = e.getValue();
                set(p, "BUILDING_CHANCE", cfg.ciudad_prob_edificio, e.getKey());
                set(p, "PARK_CHANCE", cfg.ciudad_prob_parque, e.getKey());
                set(p, "OPEN_LOT_PARK_CHANCE", cfg.ciudad_prob_parque_lote, e.getKey());
                set(p, "FOUNTAIN_CHANCE", cfg.ciudad_prob_fuente, e.getKey());
                set(p, "CITY_CHANCE", cfg.ciudad_prob_centro, e.getKey());
                if (cfg.ciudad_radio_min > 0 && cfg.ciudad_radio_max >= cfg.ciudad_radio_min) {
                    set(p, "CITY_MINRADIUS", cfg.ciudad_radio_min, e.getKey());
                    set(p, "CITY_MAXRADIUS", cfg.ciudad_radio_max, e.getKey());
                }
                if (cfg.ciudad_evitar_follaje) setBool(p, "AVOID_FOLIAGE", true);
                raiseInt(p, "BUILDING_MAXFLOORS", 22);     // torres de metrópoli de hasta 20 pisos
                n++;
            }
            LOG.info("Perfiles de Lost Cities ajustados ({}): edificio {}, parque {}, fuente {}, centro {}, radio {}-{}",
                    n, cfg.ciudad_prob_edificio, cfg.ciudad_prob_parque, cfg.ciudad_prob_fuente, cfg.ciudad_prob_centro,
                    cfg.ciudad_radio_min, cfg.ciudad_radio_max);
        } catch (Throwable t) {
            LOG.warn("No se pudieron ajustar los perfiles de Lost Cities", t);
        }
        report();
    }

    /** Escribe en el registro qué perfil usa el mundo normal y si las ciudades van por centros (CITY_CHANCE >= 0). */
    @SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        if (LostCitiesCompat.present()) report();
    }

    private static void report() {
        try {
            Class<?> config = Class.forName("mcjty.lostcities.setup.Config");
            Object name = config.getMethod("getProfileForDimension", net.minecraft.resources.ResourceKey.class)
                    .invoke(null, net.minecraft.world.level.Level.OVERWORLD);
            Map<?, ?> profiles = (Map<?, ?>) Class.forName("mcjty.lostcities.config.ProfileSetup").getField("STANDARD_PROFILES").get(null);
            Object p = name == null ? null : profiles.get(String.valueOf(name));
            Object chance = p == null ? null : p.getClass().getField("CITY_CHANCE").get(p);
            LOG.info("Perfil de Lost Cities del mundo: {} (CITY_CHANCE {} → {})", name, chance,
                    chance instanceof Number n && n.doubleValue() >= 0 ? "ciudades por centros" : "ciudades por ruido: sin centros, sin tipos");
        } catch (Throwable t) {
            LOG.info("No se pudo leer el perfil de Lost Cities del mundo: {}", t.toString());
        }
    }

    private static void set(Object profile, String name, double value, Object key) {
        if (value < 0) return;
        try {
            Field f = profile.getClass().getField(name);
            Object old = f.get(profile);
            if (f.getType() == float.class) f.setFloat(profile, (float) value);
            else if (f.getType() == double.class) f.setDouble(profile, value);
            else if (f.getType() == int.class) f.setInt(profile, (int) Math.round(value));
            else return;
            LOG.debug("Perfil {}: {} {} -> {}", key, name, old, value);
        } catch (NoSuchFieldException ex) {
            LOG.warn("Lost Cities no tiene el campo {}", name);
        } catch (IllegalAccessException ex) {
            LOG.warn("No se pudo cambiar {}", name, ex);
        }
    }

    private static void raiseInt(Object profile, String name, int min) {
        try {
            Field f = profile.getClass().getField(name);
            if (f.getType() == int.class && f.getInt(profile) < min) f.setInt(profile, min);
        } catch (ReflectiveOperationException ex) {
            LOG.warn("No se pudo cambiar {}", name);
        }
    }

    private static void setBool(Object profile, String name, boolean value) {
        try {
            profile.getClass().getField(name).setBoolean(profile, value);
        } catch (ReflectiveOperationException ex) {
            LOG.warn("No se pudo cambiar {}", name);
        }
    }

    private LostCitiesProfiles() {}
}
