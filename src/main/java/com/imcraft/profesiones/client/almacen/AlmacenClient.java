package com.imcraft.profesiones.client.almacen;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.almacen.AlmacenRegistro;
import com.imcraft.profesiones.almacen.TerminalMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.List;

/** Registro del lado del cliente del almacenamiento (5.14.0). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AlmacenClient {

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(AlmacenRegistro.MENU.get(), TerminalScreen::new);
            MenuScreens.<TerminalMenu, TerminalScreen>register(AlmacenRegistro.RED_MENU.get(), TerminalScreen::new);   // 5.16.1
        });
    }

    /** Llegó la lista del contenedor de la terminal abierta. */
    public static void datos(com.imcraft.profesiones.network.TerminalDatosPacket d) {
        var p = Minecraft.getInstance().player;
        if (p != null && p.containerMenu instanceof TerminalMenu m && m.containerId == d.ventana) m.recibir(d);
    }

    private AlmacenClient() {}
}
