package com.imcraft.profesiones.outfit;

import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.server.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Aguja: clic derecho (2 s) para parchar ropa con 1 trapo + 1 hilo.
 * Repara la prenda de la otra mano; si no hay, la prenda puesta más dañada.
 */
public class NeedleItem extends Item {

    public static final int SEW_TICKS = 40;
    /** Parte de la durabilidad que repara cada parche (antes del bono de Costura). */
    public static final float BASE_REPAIR = 0.20F;

    public NeedleItem(Properties properties) {
        super(properties);
    }

    /** Prenda a reparar: la de la otra mano, o la puesta más dañada. */
    @Nullable
    private static ItemStack target(Player player, InteractionHand hand) {
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack held = player.getItemInHand(other);
        if (held.getItem() instanceof OutfitArmorItem && held.isDamaged()) return held;
        ItemStack worst = null;
        for (EquipmentSlot slot : OutfitHelper.SLOTS) {
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.getItem() instanceof OutfitArmorItem && worn.isDamaged()
                    && (worst == null || OutfitHelper.condition(worn) < OutfitHelper.condition(worst))) {
                worst = worn;
            }
        }
        return worst;
    }

    private static ItemStack find(Player player, Item item) {
        for (ItemStack s : player.getInventory().items) {
            if (s.is(item)) return s;
        }
        ItemStack off = player.getOffhandItem();
        return off.is(item) ? off : ItemStack.EMPTY;
    }

    /** null si se puede coser; si no, el motivo. */
    @Nullable
    private static String problem(Player player, InteractionHand hand) {
        if (target(player, hand) == null) return "No tienes ropa dañada (en la otra mano o puesta).";
        if (player.getAbilities().instabuild) return null;
        int sev = com.imcraft.profesiones.data.Padecimientos.SEVERO;
        if (com.imcraft.profesiones.server.SaludEvents.etapa(player, "manos") >= sev
                || com.imcraft.profesiones.server.SaludEvents.etapa(player, "dedos") >= sev
                || com.imcraft.profesiones.server.SaludEvents.etapa(player, "ojos") >= sev) {
            return "Con tus manos y tu vista así ya no puedes coser.";
        }
        if (find(player, ModItems.TRAPO.get()).isEmpty()) return "Necesitas un trapo para el parche.";
        if (find(player, Items.STRING).isEmpty()) return "Necesitas hilo.";
        return null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String problem = problem(player, hand);
        if (problem != null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal(problem).withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.literal("Cosiendo...").withStyle(ChatFormatting.GRAY), true);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return SEW_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof Player player)) return stack;
        InteractionHand hand = player.getUsedItemHand();
        if (problem(player, hand) != null) return stack;
        ItemStack clothing = target(player, hand);
        if (clothing == null) return stack;

        if (!player.getAbilities().instabuild) {
            find(player, ModItems.TRAPO.get()).shrink(1);
            find(player, Items.STRING).shrink(1);
        }
        float bonus = (float) Math.max(0, 1 + PlayerData.stats(player).repair);
        int amount = Math.max(1, Math.round(clothing.getMaxDamage() * BASE_REPAIR * bonus));
        clothing.setDamageValue(Math.max(0, clothing.getDamageValue() - amount));
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.imcraft.profesiones.server.SkillData.addXp(sp, "costura", 10);
            // Coser sin dedal: te picas los dedos
            if (com.imcraft.profesiones.server.Riesgos.activos()) {
                com.imcraft.profesiones.server.Riesgos.tirar(sp, "dedos",
                        0.08 * com.imcraft.profesiones.server.Riesgos.factorHabilidad(sp, "costura"), 1,
                        java.util.List.of("imcraftprof:dedal"), "coser");
            }
        }

        level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.displayClientMessage(Component.literal("Parchaste " + clothing.getHoverName().getString()
                + " (" + Math.round(OutfitHelper.condition(clothing) * 100) + "%)").withStyle(ChatFormatting.GREEN), true);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Clic derecho: parchar ropa (1 trapo + 1 hilo)").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Repara la prenda de la otra mano o la puesta más dañada").withStyle(ChatFormatting.DARK_GRAY));
    }
}
