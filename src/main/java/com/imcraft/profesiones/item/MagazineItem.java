package com.imcraft.profesiones.item;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Magazines;
import com.imcraft.profesiones.server.PlayerData;
import com.imcraft.profesiones.server.RecipeLock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Revista: clic derecho (2 s) para aprender sus recetas. */
public class MagazineItem extends Item {

    public static final int READ_TICKS = 40;

    public final Magazines.Magazine magazine;

    public MagazineItem(Magazines.Magazine magazine, Properties properties) {
        super(properties);
        this.magazine = magazine;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (PlayerData.hasMagazine(player, magazine.id())) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("Ya conoces estas recetas.").withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        level.playSound(player, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return READ_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player
                && PlayerData.learnMagazines(player, List.of(magazine.id())) > 0) {
            PlayerData.sync(player);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.5F);
            player.sendSystemMessage(Component.literal("Aprendiste las recetas de ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(magazine.name()).withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(": " + magazine.desc()).withStyle(ChatFormatting.GREEN)));
            if (magazine.id().equals(com.imcraft.profesiones.server.Enlatar.REVISTA)) com.imcraft.profesiones.server.Enlatar.ensenar(player, true);
            if (KitConfig.settings().revistas_se_gastan && !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Enseña: " + magazine.desc()).withStyle(ChatFormatting.GREEN));
        for (KitConfig.RecipeRule rule : RecipeLock.rulesFor(magazine.id())) {
            if (rule.habilidad != null && !rule.habilidad.isBlank() && !rule.necesita_ambos) {
                tooltip.add(Component.literal("(o con " + RecipeLock.requirementText(rule).replaceFirst("^.*? o ", "") + ")")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        if (ClientCache.magazines.contains(magazine.id())) {
            tooltip.add(Component.literal("✔ Ya la leíste").withStyle(ChatFormatting.DARK_GREEN));
        } else {
            tooltip.add(Component.literal("Clic derecho para leer (2 s)").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
