package com.imcraft.profesiones.outfit;

import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Una pieza de ropa de un conjunto.
 * Clic derecho: ponérsela. Shift + clic derecho (2 s): rasgarla y obtener trapos.
 */
public class OutfitArmorItem extends ArmorItem {

    public static final int RIP_TICKS = 40;
    /** Trapos que da cada pieza nueva: cabeza, torso, piernas, pies. */
    private static final int[] RAGS = {1, 3, 2, 1};

    public final Outfit outfit;
    public final int piece;

    public OutfitArmorItem(Outfit outfit, int piece, Properties properties) {
        super(new OutfitMaterial(outfit), OutfitMaterial.type(piece), properties);
        this.outfit = outfit;
        this.piece = piece;
    }

    // ------------------------------------------------------------ rasgar

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("Rasgando " + getDescription().getString() + "...")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return RIP_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player) {
            int rags = Math.max(1, Math.round(RAGS[piece] * OutfitHelper.condition(stack)));
            stack.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.TRAPO.get(), rags));
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                com.imcraft.profesiones.server.SkillData.addXp(sp, "costura", 4);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
            player.displayClientMessage(Component.literal("Obtuviste " + rags + (rags == 1 ? " trapo" : " trapos"))
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return stack;
    }

    // ------------------------------------------------------------ texto

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Conjunto: " + outfit.name).withStyle(ChatFormatting.GOLD));
        if (!outfit.bonusText.isEmpty()) {
            tooltip.add(Component.literal("Con las 4 piezas: " + outfit.bonusText).withStyle(ChatFormatting.GREEN));
        }
        int pct = Math.round(OutfitHelper.condition(stack) * 100);
        if (OutfitHelper.isTorn(stack)) {
            tooltip.add(Component.literal("Estado: " + pct + "% — RASGADA (no da bono, repárala)").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("Estado: " + pct + "%").withStyle(pct < 50 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Shift + clic derecho: rasgar para obtener trapos").withStyle(ChatFormatting.DARK_GRAY));
    }
}
