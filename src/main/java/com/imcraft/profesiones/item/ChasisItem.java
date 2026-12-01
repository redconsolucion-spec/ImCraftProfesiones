package com.imcraft.profesiones.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Chasis de un vehículo: material obligatorio en la mesa de vehículos de Vehicle Restored. */
public class ChasisItem extends Item {

    private final String receta;

    public ChasisItem(String receta, Properties props) {
        super(props.stacksTo(1));
        this.receta = receta;
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Va en la mesa de vehículos").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Taller mecánico: " + receta + " (acero)").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Necesita Mecánica 10 y Herrería 10").withStyle(ChatFormatting.GOLD));
    }
}
