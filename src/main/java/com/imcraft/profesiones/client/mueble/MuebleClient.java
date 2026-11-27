package com.imcraft.profesiones.client.mueble;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.mueble.LibroMenu;
import com.imcraft.profesiones.block.mueble.MuebleAnimadoBlockEntity;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

/** Dibujo de los muebles animados (GeckoLib) y pantalla de la estantería de libros. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MuebleClient {

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.MUEBLE_ANIMADO.get(), ctx -> new GeoBlockRenderer<>(new Modelo()));
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.<LibroMenu, ContainerScreen>register(ModBlocks.LIBRO_MENU.get(),
                (menu, inv, title) -> new ContainerScreen(menu, inv, title)));
    }

    /** geo/block/<bloque>.geo.json, animations/block/<bloque>.animation.json, textures/block/<bloque>.png */
    public static final class Modelo extends GeoModel<MuebleAnimadoBlockEntity> {
        private static String name(MuebleAnimadoBlockEntity be) {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(be.getBlockState().getBlock());
            return id == null ? "taquilla_militar" : id.getPath();
        }

        @Override
        public ResourceLocation getModelResource(MuebleAnimadoBlockEntity be) {
            return new ResourceLocation(ImcraftProfesiones.MODID, "geo/block/" + name(be) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(MuebleAnimadoBlockEntity be) {
            return new ResourceLocation(ImcraftProfesiones.MODID, "textures/block/" + name(be) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(MuebleAnimadoBlockEntity be) {
            return new ResourceLocation(ImcraftProfesiones.MODID, "animations/block/" + name(be) + ".animation.json");
        }
    }

    private MuebleClient() {}
}
