package com.imcraft.profesiones.item;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.MejorasMesa;
import com.imcraft.profesiones.data.Mesas;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Mejora de una mesa: se pone en su espacio de la ventana de la mesa y se ve sobre la mesa.
 * 5.11: tiene vida (usos, NBT {@value #TAG}); se gasta al fabricar y al acabarse queda «rota» (no hace nada)
 * hasta que se arregla con el repuesto de su mesa.
 */
public class MejoraItem extends Item {

    public static final String TAG = "imcraft_mej";

    public final MejorasMesa.Mejora mejora;

    public MejoraItem(MejorasMesa.Mejora mejora, Properties props) {
        super(props.stacksTo(1));
        this.mejora = mejora;
    }

    // ------------------------------------------------------------ vida

    public static boolean vidaActiva() {
        return KitConfig.settings().mejoras_vida_activa;
    }

    public static int vidaMax(MejorasMesa.Mejora m) {
        var a = KitConfig.settings();
        boolean dura = a.mejoras_duras != null && a.mejoras_duras.contains(m.id());
        return Math.max(1, dura ? a.mejoras_vida_dura : a.mejoras_vida);
    }

    public static float usado(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t == null ? 0 : t.getFloat("u");
    }

    /** Vida que le queda, de 0 a 1. */
    public static float vida(ItemStack st) {
        if (!(st.getItem() instanceof MejoraItem mi)) return 0;
        return Mth.clamp(1F - usado(st) / vidaMax(mi.mejora), 0F, 1F);
    }

    public static boolean rota(ItemStack st) {
        return vidaActiva() && st.getItem() instanceof MejoraItem && vida(st) <= 0;
    }

    /** Gasta n usos. Devuelve 0 si nada, 1 si cruzó el 10 % (aviso), 2 si se acaba de romper. */
    public static int gastar(ItemStack st, float n) {
        if (!vidaActiva() || n <= 0 || !(st.getItem() instanceof MejoraItem) || rota(st)) return 0;
        float antes = vida(st);
        st.getOrCreateTagElement(TAG).putFloat("u", usado(st) + n);
        float ahora = vida(st);
        if (ahora <= 0) return 2;
        return antes > 0.1F && ahora <= 0.1F ? 1 : 0;
    }

    public static void arreglar(ItemStack st) {
        st.removeTagKey(TAG);
    }

    // ------------------------------------------------------------ vista

    @Override
    public Component getName(ItemStack st) {
        Component base = super.getName(st);
        return rota(st) ? Component.literal("Mejora rota (").append(base).append(")") : base;
    }

    @Override
    public boolean isBarVisible(ItemStack st) {
        return vidaActiva() && usado(st) > 0;
    }

    @Override
    public int getBarWidth(ItemStack st) {
        return Math.round(13F * vida(st));
    }

    @Override
    public int getBarColor(ItemStack st) {
        return Mth.hsvToRgb(vida(st) / 3F, 1F, 1F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Mesas.Mesa m = Mesas.get(mejora.mesa());
        tooltip.add(Component.literal("Mejora para: " + (m != null ? m.nombre() : mejora.mesa())).withStyle(ChatFormatting.GRAY));
        if (rota(stack)) {
            tooltip.add(Component.literal("Rota: no hace nada").withStyle(ChatFormatting.RED));
            if (m != null) tooltip.add(Component.literal("Arréglala en su mesa con " + LimpiezaItem.nombre(m.repuesto())
                    + " (cuando la mesa no tenga desgaste)").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.literal(mejora.efecto()).withStyle(ChatFormatting.DARK_GREEN));
        if (vidaActiva()) {
            int v = Math.round(vida(stack) * 100);
            tooltip.add(Component.literal("Vida: " + v + " %").withStyle(v <= 10 ? ChatFormatting.RED : v <= 40 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Ponla en la ventana de la mesa").withStyle(ChatFormatting.DARK_GRAY));
    }
}
