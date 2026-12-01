package com.imcraft.profesiones.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Desarmador, cizalla y soplete: agachado + clic derecho sobre un mueble o aparato para desarmarlo. */
public class HerramientaDesarmeItem extends Item {

    private final String para;

    public HerramientaDesarmeItem(String para, Properties props) {
        super(props);
        this.para = para;
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(para).withStyle(ChatFormatting.GRAY));
        if (!para.startsWith("Saca")) tooltip.add(Component.literal("Agachado + clic derecho para desarmar").withStyle(ChatFormatting.DARK_GRAY));
    }
}
