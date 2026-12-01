package com.imcraft.profesiones.client.mesa;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.mesa.MesaMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Las mesas propias usan la ventana de crafteo de vanilla (con el libro de recetas). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MesaClient {

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.<MesaMenu, CraftingScreen>register(ModBlocks.MESA_MENU.get(),
                (MesaMenu m, Inventory inv, Component title) -> new CraftingScreen(m, inv, title)));
    }

    private MesaClient() {}
}
