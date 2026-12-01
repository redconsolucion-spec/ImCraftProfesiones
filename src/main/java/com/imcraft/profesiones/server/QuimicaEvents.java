package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Azufre: el carbón mineral trae algo (20 % al picar mena de carbón); el bloque de magma, más (50 %). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class QuimicaEvents {

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof Level lvl) || lvl.isClientSide || event.getPlayer().getAbilities().instabuild) return;
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, event.getPlayer().getMainHandItem()) > 0) return;
        float prob = event.getState().is(BlockTags.COAL_ORES) ? 0.2F : event.getState().is(Blocks.MAGMA_BLOCK) ? 0.5F : 0F;
        if (prob > 0 && lvl.random.nextFloat() < prob) Block.popResource(lvl, event.getPos(), new ItemStack(ModItems.AZUFRE.get()));
    }

    private QuimicaEvents() {}
}
