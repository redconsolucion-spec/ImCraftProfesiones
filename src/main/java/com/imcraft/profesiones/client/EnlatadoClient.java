package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.EnlatadoItem;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 5.8: el modelo del frasco o la lata cambia con su estado (1 abollada, 2 abombada o tapa botada, 3 oxidada). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EnlatadoClient {

    public static final ResourceLocation ESTADO = new ResourceLocation(ImcraftProfesiones.MODID, "estado_lata");
    public static final ResourceLocation GRUPO = new ResourceLocation(ImcraftProfesiones.MODID, "grupo_lata");

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            for (var it : java.util.List.of(ModItems.LATA_LLENA, ModItems.FRASCO_LLENO)) {
                ItemProperties.register(it.get(), ESTADO, (st, lvl, ent, seed) -> EnlatadoItem.estado(st));
                ItemProperties.register(it.get(), GRUPO, (st, lvl, ent, seed) -> EnlatadoItem.grupo(st));   // 5.11: etiqueta por grupo
            }
        });
    }

    private EnlatadoClient() {}
}
