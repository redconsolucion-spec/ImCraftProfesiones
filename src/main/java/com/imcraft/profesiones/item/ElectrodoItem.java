package com.imcraft.profesiones.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Electrodos para la soldadora inverter. Se mojan con lluvia o agua (fallan más); se secan en un horno. */
public class ElectrodoItem extends Item {

    public ElectrodoItem(Properties props) {
        super(props);
    }

    public static boolean mojado(ItemStack st) {
        return st.getTag() != null && st.getTag().getBoolean("mojado");
    }

    @Override
    public void inventoryTick(ItemStack st, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || mojado(st) || level.getGameTime() % 40 != 0) return;
        if (e.isInWaterRainOrBubble() && level.getRandom().nextFloat() < 0.3F) {
            st.getOrCreateTag().putBoolean("mojado", true);
        }
    }

    @Override
    public Component getName(ItemStack st) {
        return mojado(st) ? Component.literal("Electrodos mojados") : super.getName(st);
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (mojado(st)) tooltip.add(Component.literal("Mojados: se pegan y fallan. Sécalos en un horno").withStyle(ChatFormatting.AQUA));
        else tooltip.add(Component.literal("Para la soldadora inverter. Guárdalos secos").withStyle(ChatFormatting.GRAY));
    }
}
