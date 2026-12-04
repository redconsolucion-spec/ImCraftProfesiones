package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.server.Componentes;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * 5.12: las herramientas vanilla se ven según cómo se armaron (modelos en assets/minecraft/models/item, generados por
 * tools/herramientas_mango3d.py). mango: 0 improvisado o sin componentes, 1 tallado, 2 forrado, 3 hueso.
 * cabeza: 1 = pedernal en las de piedra, acero en las de hierro; 0 lo demás.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HerramientaMangoClient {

    public static final ResourceLocation MANGO = new ResourceLocation(ImcraftProfesiones.MODID, "mango");
    public static final ResourceLocation CABEZA = new ResourceLocation(ImcraftProfesiones.MODID, "cabeza");

    private static final Item[] HERRAMIENTAS = {
            Items.WOODEN_PICKAXE, Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_HOE, Items.WOODEN_SWORD,
            Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_HOE, Items.STONE_SWORD,
            Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE, Items.IRON_SWORD,
            Items.GOLDEN_PICKAXE, Items.GOLDEN_AXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_HOE, Items.GOLDEN_SWORD,
            Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE, Items.DIAMOND_SWORD,
            Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.NETHERITE_SWORD};

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            for (Item it : HERRAMIENTAS) {
                ItemProperties.register(it, MANGO, (st, lvl, ent, seed) -> mango(st));
                ItemProperties.register(it, CABEZA, (st, lvl, ent, seed) -> cabeza(st));
            }
        });
    }

    public static float mango(ItemStack st) {
        CompoundTag c = Componentes.datos(st);
        if (c == null) return 0;
        return switch (c.getCompound("mango").getString("tipo")) {
            case "tallado", "largo" -> 1;
            case "forrado" -> 2;
            case "hueso" -> 3;
            default -> 0;
        };
    }

    public static float cabeza(ItemStack st) {
        CompoundTag c = Componentes.datos(st);
        if (c == null) return 0;
        String mat = c.getCompound("hoja").getString("mat");
        return mat.equals("pedernal") || mat.equals("acero") ? 1 : 0;
    }

    private HerramientaMangoClient() {}
}
