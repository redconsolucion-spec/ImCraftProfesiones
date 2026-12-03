package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.server.Componentes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Piezas talladas (5.0): duela de arco, culata de ballesta y (5.1) vara de caña. Mismo NBT que el mango
 * ({@link MangoItem#TAG} {madera, cal}); la calidad se pone al tallarla según carpintería.
 */
public class TallaItem extends Item {

    public final String tipo; // duela, culata

    public TallaItem(String tipo, Properties props) {
        super(props);
        this.tipo = tipo;
    }

    @Override
    public Component getName(ItemStack st) {
        String base = switch (tipo) {
            case "culata" -> "Culata de ballesta tallada";
            case "vara" -> "Vara de caña tallada";
            default -> "Duela de arco tallada";
        };
        return Component.literal(base + " de " + Componentes.madera(MangoItem.madera(st)).nombre());
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        int c = MangoItem.calidad(st);
        if (c >= 0) tip.add(Component.literal("Calidad: " + Fragua.CALIDAD[c]).withStyle(s -> s.withColor(Fragua.COLOR_CALIDAD[c])));
        tip.add(Component.literal(switch (tipo) {
            case "culata" -> "Ballesta: culata + varilla forjada (arco) + placa (mecanismo) + hilo o tendón.";
            case "vara" -> "Caña: vara + hilo + anzuelo forjado.";
            default -> "Arco: duela + hilo o tendón. La madera cambia la tensión.";
        }).withStyle(ChatFormatting.DARK_GRAY));
    }
}
