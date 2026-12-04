package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.data.Mochilas;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Mejora de mochila (5.13.2): se cose en la mesa de costura (mochila + mejora); tijeras + mochila la descosen. */
public class MochilaMejoraItem extends Item {

    public final Mochilas.Mejora mejora;

    public MochilaMejoraItem(Mochilas.Mejora mejora, Properties props) {
        super(props.stacksTo(4));
        this.mejora = mejora;
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Mejora de mochila: " + mejora.texto()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal(mejora.espacio() ? "Ocupa un espacio de mejora" : "No ocupa espacio de mejora").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Se cose en la mesa de costura (mochila + mejora)" + (mejora.maquina() ? " con máquina de coser" : ""))
                .withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Mochila + tijeras: descoser la última mejora (se recupera a veces; sus espacios deben estar vacíos)")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
