package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Proteccion;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** Pieza de protección: se pone en su espacio de Curios y se gasta cada vez que te salva. */
public class ProteccionItem extends Item implements ICurioItem {

    public final Proteccion.Pieza pieza;

    public ProteccionItem(Proteccion.Pieza pieza, Properties properties) {
        super(properties.durability(pieza.durabilidad()));
        this.pieza = pieza;
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Protege: " + pieza.protege()).withStyle(ChatFormatting.GRAY));
        int max = stack.getMaxDamage();
        if (max > 0) {
            int left = max - stack.getDamageValue();
            double pct = left / (double) max;
            String estado = pct > 0.75 ? "nueva" : pct > 0.4 ? "usada" : pct > 0.15 ? "sucia y gastada" : "a punto de romperse";
            tooltip.add(Component.literal("Estado: " + estado + " (" + left + "/" + max + ")")
                    .withStyle(pct > 0.4 ? ChatFormatting.DARK_GREEN : pct > 0.15 ? ChatFormatting.GOLD : ChatFormatting.RED));
        }
    }
}
