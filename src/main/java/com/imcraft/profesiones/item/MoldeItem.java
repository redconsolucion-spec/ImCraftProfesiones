package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Fragua;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Molde de la fragua (barro: pocos usos; metal: muchos). */
public class MoldeItem extends Item {

    public final String forma;
    public final boolean metal;

    public MoldeItem(String forma, boolean metal, Properties props) {
        super(props.durability(metal ? 64 : 4));
        this.forma = forma;
        this.metal = metal;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Molde de " + Fragua.NOMBRE_FORMA.get(forma) + " (" + Fragua.FORMAS.get(forma) / 100.0
                + " lingotes de metal fundido)").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Va en la fragua, en el espacio del molde").withStyle(ChatFormatting.DARK_GRAY));
    }
}
