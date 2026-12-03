package com.imcraft.profesiones.client.mesa;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Las mesas propias usan la ventana de crafteo de vanilla (con el libro de recetas). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MesaClient {

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.<CraftingMenu, MesaScreen>register(ModBlocks.MESA_MENU.get(), MesaScreen::new);
            MenuScreens.register(ModBlocks.FRAGUA_MENU.get(), FraguaScreen::new);
            // 5.11: la mejora rota se ve distinta (si tiene modelo «_rota»)
            net.minecraft.resources.ResourceLocation rota = new net.minecraft.resources.ResourceLocation(ImcraftProfesiones.MODID, "rota");
            for (var it : com.imcraft.profesiones.item.ModItems.MEJORAS.values())
                net.minecraft.client.renderer.item.ItemProperties.register(it.get(), rota,
                        (st, lvl, ent, seed) -> com.imcraft.profesiones.item.MejoraItem.rota(st) ? 1F : 0F);
        });
    }

    /** Las piezas de la fragua se pintan según su estado: al rojo, frágil (casi negra) o del color de su metal. */
    @SubscribeEvent
    public static void onColores(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        for (var it : com.imcraft.profesiones.item.ModItems.PIEZAS.values()) {
            event.register((stack, capa) -> {
                if (capa != 0) return -1;
                var lvl = net.minecraft.client.Minecraft.getInstance().level;
                return 0xFF000000 | com.imcraft.profesiones.item.PiezaItem.color(stack, lvl == null ? 0 : lvl.getGameTime());
            }, it.get());
        }
    }

    @SubscribeEvent
    public static void onRenderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.PIEZA_PUESTA_BE.get(), PiezaPuestaRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.OBJETO_PUESTO_BE.get(), ObjetoPuestoRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.SECADERO_BE.get(), com.imcraft.profesiones.client.secadero.SecaderoRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.MESA_BE.get(), MolinoMuelaRenderer::new);   // 5.11: muela del molino
    }

    /** Modelos de los montoncitos (no son de ningún ítem: se cargan aparte). */
    @SubscribeEvent
    public static void onModelos(net.minecraftforge.client.event.ModelEvent.RegisterAdditional event) {
        for (String id : com.imcraft.profesiones.block.Colocables.MONTONES)
            for (int n = 1; n <= 3; n++) event.register(new net.minecraft.resources.ResourceLocation("imcraftprof", "item/monton/" + id + "_" + n));
        event.register(MolinoMuelaRenderer.MUELA);
        event.register(MolinoMuelaRenderer.MUELA_RAJADA);
        event.register(MolinoMuelaRenderer.MANIVELA);
    }

    private MesaClient() {}
}
