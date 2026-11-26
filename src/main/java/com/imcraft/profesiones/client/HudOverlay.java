package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Reloj de pulsera: "Día 3 · 14:20" arriba a la izquierda, como en Project Zomboid. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HudOverlay {

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("dia", (gui, g, partialTick, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;
            if (!KitConfig.settings().mostrar_dia) return;
            long t = mc.level.getDayTime();
            long day = t / 24000L + 1;
            long minutes = ((t + 6000L) % 24000L) * 60L / 1000L;
            String text = String.format("Día %d · %02d:%02d", day, minutes / 60, minutes % 60);
            int w = mc.font.width(text) + 8;
            g.fill(4, 4, 4 + w, 16, 0x80000000);
            g.drawString(mc.font, text, 8, 6, 0xFFE8E0C8, false);
        });
    }

    private HudOverlay() {}
}
