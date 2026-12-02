package com.imcraft.profesiones.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Restos de una Promesa que se rompió antes de despertar (4.21.5). Uno por tipo de objeto, cada uno con su gráfico.
 * No se reparan con nada (ni una Leyenda). NBT "imcraft_restos" {nombre, tipo, genero, usos, rasgo, dano | armadura}.
 */
public class RestosItem extends Item {

    public static final String TAG = "imcraft_restos";

    public RestosItem(Properties p) {
        super(p.stacksTo(1));
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v).replaceAll("\\.0$", "");
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level lv, List<Component> l, TooltipFlag f) {
        CompoundTag r = st.getTagElement(TAG);
        if (r == null) return;
        String g = r.getString("genero");
        String art = switch (g) {
            case "f" -> "una";
            case "fp" -> "unas";
            case "mp" -> "unos";
            default -> "un";
        };
        String leg = switch (g) {
            case "f" -> "legendaria";
            case "fp" -> "legendarias";
            case "mp" -> "legendarios";
            default -> "legendario";
        };
        l.add(Component.literal("Parte de «" + r.getString("nombre") + "», quien tenía potencial de convertirse en " + art + " "
                + r.getString("tipo") + " " + leg + ".").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        String poder = r.contains("armadura") ? "armadura " + fmt(r.getDouble("armadura")) : "daño " + fmt(r.getDouble("dano"));
        l.add(Component.literal("Pudo haber sido: " + poder + " · " + r.getInt("usos") + " usos · rasgo: " + r.getString("rasgo"))
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
