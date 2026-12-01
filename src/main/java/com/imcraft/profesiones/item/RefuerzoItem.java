package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Refuerzos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Pieza para reforzar un auto: se fabrica y luego se instala (clic derecho al auto con ella en la mano). */
public class RefuerzoItem extends Item {

    public final Refuerzos.Pieza pieza;

    public RefuerzoItem(Refuerzos.Pieza pieza, Properties props) {
        super(props.durability(pieza.vida()));
        this.pieza = pieza;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        Refuerzos.Pieza p = pieza;
        tip.add(Component.literal(Refuerzos.NOMBRE_LUGAR.get(p.lugar()) + " · " + Refuerzos.nivel(p.nivel())
                + " · aguanta " + (st.getMaxDamage() - st.getDamageValue()) + " golpes").withStyle(ChatFormatting.GRAY));
        if (p.lugar().equals("defensa")) tip.add(Component.literal("Atropellas con ×" + p.mult() + " de daño y protege el motor")
                .withStyle(ChatFormatting.DARK_GREEN));
        if (p.lugar().equals("extra")) tip.add(Component.literal("Lastima " + (int) p.mult() + " a los zombies que se pegan al auto")
                .withStyle(ChatFormatting.DARK_GREEN));
        if (p.lugar().equals("ventanas")) tip.add(Component.literal("Los zombies no te alcanzan por la ventana").withStyle(ChatFormatting.DARK_GREEN));
        if (p.lugar().equals("costados")) tip.add(Component.literal("Los golpes de los zombies no le bajan vida al auto").withStyle(ChatFormatting.DARK_GREEN));
        tip.add(Component.literal("Receta: " + p.receta() + (p.nivel() == 1 ? " (carpintero)" : " (soldadura)")).withStyle(ChatFormatting.DARK_GRAY));
        String inst = p.nivel() == 1 ? "Instalar: martillo en el inventario" : "Instalar: soplete con gas, o soldadora inverter con electrodos y corriente"
                + (p.nivel() == 3 ? "; Mecánica 3" : "");
        tip.add(Component.literal(inst).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Clic derecho al auto vacío").withStyle(ChatFormatting.DARK_GRAY));
    }
}
