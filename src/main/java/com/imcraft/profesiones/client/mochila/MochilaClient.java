package com.imcraft.profesiones.client.mochila;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.mochila.MochilaRegistro;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

/** Registro del lado del cliente de las mochilas (5.13.1). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MochilaClient {

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(MochilaRegistro.MENU.get(), MochilaScreen::new);
            MochilaRegistro.ITEMS.values().forEach(it -> CuriosRendererRegistry.register(it.get(), MochilaRenderer::new));
        });
    }

    @SubscribeEvent
    public static void onModels(ModelEvent.RegisterAdditional event) {
        for (Mochilas.Mochila m : Mochilas.TODAS.values()) {
            event.register(MochilaRenderer.modelo(m.id(), "puesta"));
            event.register(MochilaRenderer.modelo(m.id(), "piso"));
            if (!m.armazon()) event.register(MochilaRenderer.modelo(m.id(), "armazon"));
            if (m.id().equals("bolsa_trapos")) continue;
            event.register(MochilaRenderer.modelo(m.id(), "camo"));
            for (String k : MochilaRenderer.LOCALES) {
                Mochilas.Mejora mj = Mochilas.MEJORAS.get(k);
                if (mj != null && !mj.solo().isEmpty() && !mj.solo().contains(m.id())) continue;
                event.register(MochilaRenderer.modelo(m.id(), "m_" + k));
            }
        }
        event.register(new net.minecraft.resources.ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_rapido"));
        event.register(new net.minecraft.resources.ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_linterna"));
        event.register(new net.minecraft.resources.ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_correas"));
        event.register(new net.minecraft.resources.ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_cinturon"));
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MochilaRegistro.BE.get(), MochilaPisoRenderer::new);
    }

    private MochilaClient() {}
}
