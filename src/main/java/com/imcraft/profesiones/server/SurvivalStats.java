package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Profession;
import com.imcraft.profesiones.data.Professions;
import com.imcraft.profesiones.network.DeathInfoPacket;
import com.imcraft.profesiones.network.Network;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Días sobrevividos y zombies eliminados por personaje; al morir se muestra en la pantalla de muerte. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class SurvivalStats {

    private static final String KEY = ImcraftProfesiones.MODID + "_vida";

    private static CompoundTag tag(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(KEY)) {
            CompoundTag t = new CompoundTag();
            t.putLong("inicio", p.level().getGameTime());
            t.putInt("zombies", 0);
            root.put(KEY, t);
        }
        return root.getCompound(KEY);
    }

    /** Nuevo personaje: empieza la cuenta. */
    public static void start(Player p) {
        CompoundTag t = new CompoundTag();
        t.putLong("inicio", p.level().getGameTime());
        t.putInt("zombies", 0);
        p.getPersistentData().put(KEY, t);
    }

    public static long ticksAlive(Player p) {
        return Math.max(0, p.level().getGameTime() - tag(p).getLong("inicio"));
    }

    public static int zombies(Player p) {
        return tag(p).getInt("zombies");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        if (event.getEntity() instanceof Zombie && event.getSource().getEntity() instanceof ServerPlayer killer) {
            CompoundTag t = tag(killer);
            t.putInt("zombies", t.getInt("zombies") + 1);
        }
        if (event.getEntity() instanceof ServerPlayer p) {
            long ticks = ticksAlive(p);
            Profession prof = Professions.get(PlayerData.profession(p));
            String cause = event.getSource().getLocalizedDeathMessage(p).getString();
            Network.sendTo(p, new DeathInfoPacket((int) (ticks / com.imcraft.profesiones.server.Tiempo.dia()), (int) ((ticks % com.imcraft.profesiones.server.Tiempo.dia()) * 24L / com.imcraft.profesiones.server.Tiempo.dia()),
                    zombies(p), prof != null ? prof.name : "", cause,
                    String.join(", ", Salud.resumen(p, com.imcraft.profesiones.data.Padecimientos.MODERADO))));
        }
    }

    private SurvivalStats() {}
}
