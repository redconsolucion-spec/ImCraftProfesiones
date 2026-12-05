package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * 5.23.0: duración del día y de la noche configurable, como en Project Zomboid (de fábrica 40 + 20 = 60 minutos reales,
 * el «día PZ» de 1 hora). Vanilla dura 20 minutos (10 de día y 10 de noche y crepúsculos).
 * <ul>
 *   <li>Solo en el mundo normal (los otros mundos toman la hora de él). Cada tick vanilla suma 1 a la hora del día; aquí se
 *       corrige para que sume solo la parte que toca ({@code 12000 / (minutos × 1200)}), con acumulador para las fracciones.
 *       Dormir sigue saltando la noche como siempre; {@code /time set} también sirve.</li>
 *   <li>La hora se manda a los jugadores del mundo normal cada tick con «no avanzar» para que el sol se mueva parejo.</li>
 *   <li>{@link #dia()}: cuántos ticks de reloj del mundo dura un día visible. Todo lo que el mod cuenta en «días» (comida,
 *       salud, heridas, composta, ratas…) usa esto, así un día del juego es lo mismo para todo.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Tiempo {

    private static double acumulado = 0;

    private static boolean activo() {
        KitConfig.Ajustes a = KitConfig.settings();
        return a.tiempo_propio && a.dia_minutos > 0 && a.noche_minutos > 0;
    }

    /** Ticks del reloj del mundo ({@code getGameTime}) que dura un día visible (de fábrica 72000 = 60 min reales). */
    public static long dia() {
        if (!activo()) return 24000L;
        KitConfig.Ajustes a = KitConfig.settings();
        return Math.max(2400L, Math.round((a.dia_minutos + a.noche_minutos) * 1200.0));
    }

    /** Cuánto avanza la hora del día por tick real en esa hora (1.0 = vanilla). */
    private static double ritmo(long horaDelDia) {
        KitConfig.Ajustes a = KitConfig.settings();
        double minutos = horaDelDia < 12000 ? a.dia_minutos : a.noche_minutos;
        return 12000.0 / (Math.max(0.5, minutos) * 1200.0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER || !(e.level instanceof ServerLevel lvl)) return;
        if (lvl.dimension() != Level.OVERWORLD || lvl.dimensionType().hasFixedTime()) return;
        if (!activo() || !lvl.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) return;
        long t = lvl.getDayTime();
        // vanilla ya sumó 1 en este tick: se quita y se suma lo que toca
        acumulado += ritmo(Math.floorMod(t - 1, 24000L));
        long paso = (long) Math.floor(acumulado);
        acumulado -= paso;
        long nuevo = t - 1 + paso;
        if (nuevo != t) lvl.setDayTime(nuevo);
        // sol parejo en los clientes: la hora cada tick y que no la adelanten por su cuenta
        ClientboundSetTimePacket pk = new ClientboundSetTimePacket(lvl.getGameTime(), nuevo, false);
        for (ServerPlayer p : lvl.players()) p.connection.send(pk);
    }

    private Tiempo() {}
}
