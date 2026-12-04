package com.imcraft.profesiones.almacen;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Contenedor como objeto (5.14.0): al romperlo conserva lo de adentro en BlockEntityTag.Almacen y pesa lo que carga. */
public class AlmacenItem extends BlockItem {

    public final AlmacenRegistro.Tamano tamano;

    public AlmacenItem(Block b, AlmacenRegistro.Tamano tamano, Properties props) {
        super(b, props);
        this.tamano = tamano;
    }

    @Nullable
    public static CompoundTag datos(ItemStack st) {
        CompoundTag be = st.getTagElement("BlockEntityTag");
        return be != null && be.contains(AlmacenBlockEntity.TAG) ? be.getCompound(AlmacenBlockEntity.TAG) : null;
    }

    public static boolean tieneContenido(ItemStack st) {
        CompoundTag t = datos(st);
        return t != null && t.getInt("t") > 0;
    }

    /** Kilos: el contenedor más lo de adentro. */
    public static double kg(ItemStack st) {
        double kg = st.getItem() instanceof AlmacenItem a ? a.tamano.kg : 0;
        CompoundTag t = datos(st);
        if (t != null) kg += t.getDouble("kg");
        return kg * st.getCount();
    }

    public static String miles(long n) {
        return String.format(Locale.ROOT, "%,d", n).replace(',', ' ');
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level lvl, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Caben " + miles(tamano.lugares) + " lugares (" + miles(tamano.lugares / 1728) + " cofres dobles)")
                .withStyle(ChatFormatting.GRAY));
        CompoundTag t = datos(st);
        if (t != null && t.getInt("t") > 0) {
            double pct = t.getDouble("u") * 100.0 / tamano.lugares;
            l.add(Component.literal(String.format(Locale.ROOT, "Lleno: %.1f %% · %d tipos de objeto", pct, t.getInt("t")))
                    .withStyle(ChatFormatting.GOLD));
        } else l.add(Component.literal("Vacío").withStyle(ChatFormatting.DARK_GRAY));
        if (t != null && t.contains("est") && t.getDouble("est") < 99.5)
            l.add(Component.literal(String.format(Locale.ROOT, "Estado: %.0f %%", t.getDouble("est")))
                    .withStyle(t.getDouble("est") < 25 ? ChatFormatting.RED : t.getDouble("est") < 60 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
        if (t != null && t.getBoolean("cam"))   // 5.14.5
            l.add(Component.literal(t.getBoolean("cong") ? "Con cámara fría y congelador" : "Con cámara fría").withStyle(ChatFormatting.AQUA));
        if (t != null && t.getBoolean("ag")) l.add(Component.literal("Agujero de rata").withStyle(ChatFormatting.RED));   // 5.14.4
        if (t != null && t.getInt("rat") > 0) l.add(Component.literal("Se oyen rasguños adentro…").withStyle(ChatFormatting.RED));
        if (t != null && t.getBoolean("cand")) l.add(Component.literal("Con candado").withStyle(ChatFormatting.GRAY));
        else if (t != null && t.getBoolean("fz")) l.add(Component.literal("Lo forzaron (sin candado)").withStyle(ChatFormatting.RED));
        l.add(Component.literal("Sin ventana: ponle una terminal en la toma del frente.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
