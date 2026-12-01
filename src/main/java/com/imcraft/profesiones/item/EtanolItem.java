package com.imcraft.profesiones.item;

import com.imcraft.profesiones.server.Riesgos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Etanol del alambique: combustible (horno, fragua), desinfectante; se puede beber con riesgo. */
public class EtanolItem extends Item {

    public EtanolItem(Properties props) {
        super(props.stacksTo(16).craftRemainder(Items.GLASS_BOTTLE));
    }

    @Override
    public int getBurnTime(ItemStack st, @Nullable RecipeType<?> type) {
        return 1200;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack st) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack st) {
        return 40;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level lvl, Player p, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(lvl, p, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack st, Level lvl, LivingEntity e) {
        if (e instanceof ServerPlayer sp) {
            boolean malo = st.getTag() != null && st.getTag().getBoolean("malo");
            sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, malo ? 900 : 400));
            if (malo) {
                sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 300));
                sp.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                Riesgos.tirar(sp, "intoxicacion", 1.0, 2, List.of(), "etanol malo");
                Riesgos.tirar(sp, "ojos", 0.5, 1, List.of(), "metanol");
            } else {
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
                Riesgos.tirar(sp, "intoxicacion", 0.35, 1, List.of(), "etanol");
            }
        }
        if (e instanceof Player p && !p.getAbilities().instabuild) {
            st.shrink(1);
            ItemStack b = new ItemStack(Items.GLASS_BOTTLE);
            if (st.isEmpty()) return b;
            if (!p.getInventory().add(b)) p.drop(b, false);
        }
        return st;
    }

    @Override
    public Component getName(ItemStack st) {
        return st.getTag() != null && st.getTag().getBoolean("malo") ? Component.literal("Etanol turbio") : super.getName(st);
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Combustible para horno y fragua; desinfectante").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Se puede beber: mareo, aguantas más golpes, riesgo de intoxicación").withStyle(ChatFormatting.DARK_RED));
    }
}
