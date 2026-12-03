package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Fragua;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Calidad de lo forjado: cambia el daño (herramientas) o la armadura, y se ve en la descripción. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class CalidadEvents {

    private static final UUID DANO = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e31");
    private static final UUID[] ARMADURA = {UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e32"),
            UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e33"), UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e34"),
            UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e35")};
    private static final double[] DANO_POR = {-1.5, -0.75, 0, 0.75, 1.5};
    private static final double[] ARMADURA_POR = {-1, -0.5, 0, 0.5, 1};

    public static int calidad(ItemStack st) {
        return st.getTag() != null && st.getTag().contains(EnsambleRecipe.CALIDAD) ? st.getTag().getInt(EnsambleRecipe.CALIDAD) : -1;
    }

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent e) {
        int c = calidad(e.getItemStack());
        if (c < 0 || c == 2) return;
        c = Math.max(0, Math.min(4, c));
        if (e.getItemStack().getItem() instanceof ArmorItem a) {
            if (a.getEquipmentSlot() != e.getSlotType()) return;
            e.addModifier(Attributes.ARMOR, new AttributeModifier(ARMADURA[e.getSlotType().getIndex() % 4], "imcraft_calidad",
                    ARMADURA_POR[c], AttributeModifier.Operation.ADDITION));
        } else if (e.getSlotType() == EquipmentSlot.MAINHAND && Tiro.datos(e.getItemStack()) == null) { // 5.0: tiro y escudos no
            e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(DANO, "imcraft_calidad", DANO_POR[c],
                    AttributeModifier.Operation.ADDITION));
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        ItemStack st = e.getItemStack();
        int c = calidad(st);
        java.util.List<Component> arriba = new java.util.ArrayList<>(), abajo = new java.util.ArrayList<>();
        Rareza.descripcion(st, arriba, abajo);
        java.util.List<Component> todo = new java.util.ArrayList<>(arriba);
        if (c >= 0) {
            int cc = Math.max(0, Math.min(4, c));
            todo.add(Component.literal("Calidad: " + Fragua.CALIDAD[cc]).withStyle(s -> s.withColor(Fragua.COLOR_CALIDAD[cc])));
        }
        Componentes.descripcion(st, todo);
        Tiro.descripcion(st, todo);
        Armaduras.descripcion(st, todo);
        if (e.getEntity() != null) Comida.descripcion(st, todo, e.getEntity().level().getGameTime());
        todo.addAll(abajo);
        if (todo.isEmpty()) return;
        var tip = e.getToolTip();
        tip.addAll(Math.min(1, tip.size()), todo);
        net.minecraft.ChatFormatting col = Rareza.color(st);
        if (col != null && !tip.isEmpty()) tip.set(0, tip.get(0).copy().withStyle(col));
    }

    private CalidadEvents() {}
}
