package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Corte de agua y luz, como en Project Zomboid. Mientras hay servicio, los aparatos de Refurbished Furniture
 * funcionan sin generador y las tarjas, lavabos y tinas dan agua; al cortarse, hace falta un generador
 * y buscar agua en otro lado. El día de cada corte se elige al azar una vez por mundo.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class WorldServices {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/servicios");
    private static Boolean lastPower, lastWater;

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 0) return;
        // Los días se eligen aunque no esté Refurbished: los demás mods de muebles también dependen del corte.
        KitConfig.Ajustes set = KitConfig.settings();
        ServerLevel level = server.overworld();
        Data data = Data.get(level);
        if (data.waterDay < 0) {
            RandomSource r = RandomSource.create(level.getSeed() ^ 0x5EC71CE5L);
            data.waterDay = between(r, set.corte_agua_dia_min, set.corte_agua_dia_max);
            data.powerDay = between(r, set.corte_luz_dia_min, set.corte_luz_dia_max);
            data.setDirty();
            LOG.info("Este mundo pierde el agua el día {} y la luz el día {}", data.waterDay, data.powerDay);
        }
        long day = level.getDayTime() / 24000L + 1;
        boolean power = !set.corte_servicios || day < data.powerDay;
        boolean water = !set.corte_servicios || day < data.waterDay;
        if (lastPower == null || lastPower != power) {
            boolean ok = setRefurbished(power, "electricity", "cheats", "everythingIsPowered");
            LOG.info("Luz {} (día {}){}", power ? "con servicio" : "cortada", day, ok ? "" : " — no se pudo cambiar Refurbished");
            if (lastPower != null && !power) announce(server, "Se fue la luz. Los aparatos ya no funcionan sin un generador.");
            lastPower = power;
        }
        if (lastWater == null || lastWater != water) {
            boolean ok = setRefurbished(water, "kitchenSink", "dispenseWater");
            LOG.info("Agua {} (día {}){}", water ? "con servicio" : "cortada", day, ok ? "" : " — no se pudo cambiar Refurbished");
            setRefurbished(water, "basin", "dispenseWater");
            setRefurbished(water, "bath", "dispenseWater");
            setRefurbished(water, "toilet", "dispenseWater");
            if (lastWater != null && !water) announce(server, "Se cortó el agua. Las llaves ya no dan agua.");
            lastWater = water;
        }
    }

    @SubscribeEvent
    public static void onStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        reset();
    }

    /** Al cambiar de mundo se vuelve a aplicar todo. */
    public static void reset() {
        lastPower = null;
        lastWater = null;
    }

    /** /profesion servicios: en qué día se va el agua y la luz. */
    public static int report(net.minecraft.commands.CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld();
        Data data = Data.get(level);
        long day = level.getDayTime() / 24000L + 1;
        String w = data.waterDay < 0 ? "?" : (day < data.waterDay ? "se va el día " + data.waterDay : "cortada desde el día " + data.waterDay);
        String l = data.powerDay < 0 ? "?" : (day < data.powerDay ? "se va el día " + data.powerDay : "cortada desde el día " + data.powerDay);
        boolean on = KitConfig.settings().corte_servicios;
        src.sendSuccess(() -> Component.literal("Hoy es el día " + day + ". Agua: " + w + ". Luz: " + l
                + (on ? "" : " (cortes desactivados)")).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    /** ¿Ya se fue la luz en este mundo? (false si los cortes están apagados o aún no se elige el día). */
    public static boolean powerOut(ServerLevel level) {
        return out(level, true);
    }

    /**
     * Momento (en {@code getGameTime()}) en que se fue la luz, o -1 si no se ha ido.
     * Se calcula desde el día del corte (las noches que se duermen cuentan como si hubieran pasado).
     */
    public static long powerOutSince(ServerLevel level) {
        if (!powerOut(level)) return -1;
        ServerLevel ow = level.getServer().overworld();
        long inicioDia = (Data.get(ow).powerDay - 1L) * 24000L;
        return Math.max(0, ow.getGameTime() - Math.max(0, ow.getDayTime() - inicioDia));
    }

    /** ¿Ya se cortó el agua en este mundo? */
    public static boolean waterOut(ServerLevel level) {
        return out(level, false);
    }

    private static boolean out(ServerLevel level, boolean power) {
        if (!KitConfig.settings().corte_servicios) return false;
        ServerLevel ow = level.getServer().overworld();
        Data data = Data.get(ow);
        int d = power ? data.powerDay : data.waterDay;
        if (d < 0) return false;
        long day = ow.getDayTime() / 24000L + 1;
        return day >= d;
    }

    private static int between(RandomSource r, int a, int b) {
        int lo = Math.min(a, b), hi = Math.max(a, b);
        return lo + r.nextInt(hi - lo + 1);
    }

    private static void announce(MinecraftServer server, String text) {
        for (var p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            p.playNotifySound(SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 0.7F, 0.6F);
        }
    }

    /** Cambia una opción del servidor de Refurbished (Config.SERVER.a.b.c) sin depender del mod al compilar. */
    private static boolean setRefurbished(boolean value, String... path) {
        try {
            Class<?> cfg = Class.forName("com.mrcrayfish.furniture.refurbished.Config");
            Object o = cfg.getField("SERVER").get(null);
            for (String name : path) {
                Field f = o.getClass().getField(name);
                o = f.get(o);
            }
            Method set = null;
            for (Class<?> c = o.getClass(); c != null && set == null; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getName().equals("set") && m.getParameterCount() == 1) {
                        set = m;
                        break;
                    }
                }
            }
            if (set == null) return false;
            set.setAccessible(true);
            set.invoke(o, value);
            return true;
        } catch (Throwable t) {
            LOG.warn("No se pudo cambiar {} de Refurbished: {}", String.join(".", path), t.toString());
            return false;
        }
    }

    public static final class Data extends SavedData {
        int waterDay = -1, powerDay = -1;

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_servicios");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            d.waterDay = tag.getInt("agua");
            d.powerDay = tag.getInt("luz");
            if (!tag.contains("agua")) d.waterDay = -1;
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putInt("agua", waterDay);
            tag.putInt("luz", powerDay);
            return tag;
        }
    }

    private WorldServices() {}
}
