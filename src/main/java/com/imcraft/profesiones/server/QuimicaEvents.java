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

    /** 5.9: el compostador de vanilla ya no sirve (lo reemplaza la compostera). */
    @SubscribeEvent
    public static void onComposta(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        var lvl = event.getLevel();
        var st = lvl.getBlockState(event.getPos());
        if (!st.is(Blocks.COMPOSTER)) return;
        if (com.imcraft.profesiones.config.KitConfig.settings().composta_bloquear_vanilla) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
            if (!lvl.isClientSide) event.getEntity().displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Esto ya no sirve: usa la compostera.").withStyle(net.minecraft.ChatFormatting.GOLD), true);
            return;
        }
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p)) return;
        int nivel = st.getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL);
        double f = Conocimiento.falla(p, new ItemStack(net.minecraft.world.item.Items.BONE_MEAL));
        if (nivel == 8) {
            Conocimiento.intento(p, "huerto", f);
            return;
        }
        ItemStack mano = event.getItemStack();
        if (f <= 0 || nivel == 0 || net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.getFloat(mano.getItem()) <= 0) return;
        if (p.getRandom().nextDouble() < f * 0.15) {
            lvl.setBlock(event.getPos(), st.setValue(net.minecraft.world.level.block.ComposterBlock.LEVEL, 0), 3);
            lvl.playSound(null, event.getPos(), net.minecraft.sounds.SoundEvents.SLIME_SQUISH, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 0.6F);
            Conocimiento.practicar(p, "huerto");
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Se agrió la composta: le echaste de más (no sabes bien cómo).")
                    .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            event.setCanceled(true);
        }
    }

    private QuimicaEvents() {}
}
