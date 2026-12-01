package com.imcraft.profesiones.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Tanque con gas: "oxigeno", "acetileno" o "gas" (LP o biogás). Cada uso gasta una unidad; vacío queda el tanque. */
public class TanqueItem extends Item {

    public static final int UNIDADES = 32;
    public final String gas;

    public TanqueItem(String gas, Properties props) {
        super(props.durability(UNIDADES));
        this.gas = gas;
    }

    /** Gasta n unidades y devuelve lo que queda (el tanque vacío si se acabó). */
    public static ItemStack gastar(ItemStack st, int n) {
        if (!(st.getItem() instanceof TanqueItem)) return st;
        int dano = st.getDamageValue() + n;
        if (dano >= st.getMaxDamage()) return new ItemStack(ModItems.TANQUE_VACIO.get());
        st.setDamageValue(dano);
        return st;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int quedan = st.getMaxDamage() - st.getDamageValue();
        tooltip.add(Component.literal("Le quedan " + quedan + " de " + UNIDADES).withStyle(ChatFormatting.GRAY));
        String uso = switch (gas) {
            case "oxigeno", "acetileno" -> "Soldadura de oxiacetileno (con el otro tanque)";
            default -> "Quemador de la fragua, cocina de gas, cautín";
        };
        tooltip.add(Component.literal(uso).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Con fuego cerca o golpes fuertes puede explotar").withStyle(ChatFormatting.DARK_RED));
    }
}
