package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.server.Componentes;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Cabeza de herramienta de madera o piedra (4.23, entrega 3): madera tallada, pedernal desbastado (y piedra labrada, 4.23.1).
 * Se ensambla con 1-2 palos o un mango tallado (+ amarre) en la mesa de trabajo (EnsambleRecipe).
 * NBT "imcraft_cabeza" {madera, cal}. La calidad se pone al fabricarla (Componentes.alFabricar).
 */
public class CabezaItem extends Item {

    public static final String TAG = "imcraft_cabeza";
    public final String mat;   // madera, pedernal, piedra
    public final String forma; // espada, hacha, pico, pala, azada

    public CabezaItem(String mat, String forma, Properties props) {
        super(props);
        this.mat = mat;
        this.forma = forma;
    }

    public static String madera(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t == null || t.getString("madera").isEmpty() ? "roble" : t.getString("madera");
    }

    /** Calidad 0-4; -1 si aún no se le pone (vista previa de la receta). */
    public static int calidad(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t == null || !t.contains("cal") ? -1 : t.getInt("cal");
    }

    public static void poner(ItemStack st, String madera, int cal) {
        CompoundTag t = st.getOrCreateTagElement(TAG);
        if (madera != null) t.putString("madera", madera);
        if (cal >= 0) t.putInt("cal", Math.max(0, Math.min(4, cal)));
    }

    /** Herramienta vanilla que sale al ensamblarla. */
    public String resultado() {
        String pre = mat.equals("madera") ? "minecraft:wooden_" : "minecraft:stone_";
        return pre + Fragua.HERRAMIENTA.get(forma);
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        if (mat.equals("madera")) tip.add(Component.literal("Madera: " + Componentes.madera(madera(st)).nombre()).withStyle(ChatFormatting.GRAY));
        int c = calidad(st);
        if (c >= 0) tip.add(Component.literal("Calidad: " + Fragua.CALIDAD[Math.max(0, Math.min(4, c))])
                .withStyle(s -> s.withColor(Fragua.COLOR_CALIDAD[Math.max(0, Math.min(4, c))])));
        tip.add(Component.literal("Ensámblala con 1-2 palos o un mango tallado (y un amarre) en la mesa de trabajo")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
