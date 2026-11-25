package com.imcraft.profesiones.client.outfit;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.outfit.OutfitHelper;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** El ícono de cada prenda cambia con su estado: 0 = limpia, 0.5 = sucia, 1 = rota. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OutfitClientSetup {

    public static final ResourceLocation STATE = new ResourceLocation(ImcraftProfesiones.MODID, "estado");

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ModItems.OUTFIT_PIECES.values().forEach(item ->
                ItemProperties.register(item.get(), STATE, (stack, level, entity, seed) -> {
                    float condition = OutfitHelper.condition(stack);
                    if (condition < OutfitHelper.TORN_BELOW) return 1F;
                    if (condition < OutfitArmorRenderer.DIRTY_BELOW) return 0.5F;
                    return 0F;
                })));
    }

    private OutfitClientSetup() {}
}
