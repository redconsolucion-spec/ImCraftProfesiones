package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.MejorasMesa;
import com.imcraft.profesiones.data.Mesas;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Mejora de una mesa: se pone en su espacio de la ventana de la mesa y se ve sobre la mesa. */
public class MejoraItem extends Item {

    public final MejorasMesa.Mejora mejora;

    public MejoraItem(MejorasMesa.Mejora mejora, Properties props) {
        super(props.stacksTo(1));
        this.mejora = mejora;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Mesas.Mesa m = Mesas.get(mejora.mesa());
        tooltip.add(Component.literal("Mejora para: " + (m != null ? m.nombre() : mejora.mesa())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(mejora.efecto()).withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.literal("Ponla en la ventana de la mesa").withStyle(ChatFormatting.DARK_GRAY));
    }
}
