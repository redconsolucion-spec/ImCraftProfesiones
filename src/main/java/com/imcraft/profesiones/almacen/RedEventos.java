package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 5.17: con una mesa o la fragua abiertas, el panel de la red se mantiene al día. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class RedEventos {

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.containerMenu instanceof PanelRed.ConRed m) m.panelRed().tick(p, p.containerMenu.containerId);
    }

    private RedEventos() {}
}
