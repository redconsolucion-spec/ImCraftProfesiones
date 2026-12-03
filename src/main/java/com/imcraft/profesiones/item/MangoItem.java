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
 * Mango tallado (4.21, entrega 2): corto (herramientas), largo (armas de asta, más adelante) o forrado con cuero.
 * NBT "imcraft_mango" {madera, cal}. La calidad se pone al fabricarlo según la habilidad de carpintería.
 */
public class MangoItem extends Item {

    public static final String TAG = "imcraft_mango";
    public final String tipo; // corto, largo, forrado

    public MangoItem(String tipo, Properties props) {
        super(props);
        this.tipo = tipo;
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
        t.putString("madera", madera);
        if (cal >= 0) t.putInt("cal", Math.max(0, Math.min(4, cal)));
    }

    /** "tallado" o "forrado" para los componentes de la herramienta. */
    public String tipoComp() {
        return tipo.equals("forrado") ? "forrado" : tipo.equals("hueso") ? "hueso" : "tallado";
    }

    @Override
    public Component getName(ItemStack st) {
        String base = switch (tipo) {
            case "largo" -> "Mango largo tallado";
            case "forrado" -> "Mango tallado y forrado";
            case "hueso" -> "Mango de hueso"; // 5.2
            default -> "Mango corto tallado";
        };
        if (tipo.equals("hueso")) return Component.literal(base);
        return Component.literal(base + " de " + Componentes.madera(madera(st)).nombre());
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        int c = calidad(st);
        if (c >= 0) tip.add(Component.literal("Calidad: " + Fragua.CALIDAD[c]).withStyle(s -> s.withColor(Fragua.COLOR_CALIDAD[c])));
        Componentes.Madera m = Componentes.madera(madera(st));
        if (!m.efecto().isEmpty()) tip.add(Component.literal(m.efecto()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal(switch (tipo) {
            case "largo" -> "Garrote, mazo y lanza; con hacha o cuchillo, lanza de madera.";
            case "forrado" -> "Ensamble: pieza + este mango (+ amarre opcional). Ataque +5 %, desgaste ×0.8.";
            default -> "Ensamble: pieza + este mango (+ amarre opcional). Sin castigo de los palos.";
        }).withStyle(ChatFormatting.DARK_GRAY));
    }
}
