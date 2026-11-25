package com.imcraft.profesiones.client;

import com.imcraft.profesiones.data.StatLines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TieredItem;

import java.util.List;

/** Utilidades de dibujo compartidas por las pantallas del mod. */
public final class ClientDraw {

    public static final int GREEN = 0xFF55FF55;
    public static final int RED = 0xFFFF5555;
    public static final int GOLD = 0xFFFFD27F;
    public static final int BORDER = 0xFF5A3A8A;

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xB0000000);
        outline(g, x, y, w, h, BORDER);
    }

    /**
     * Dibuja al jugador local mirando al ratón. Si se pasan objetos, el jugador los
     * sostiene solo durante el dibujo (no cambia tu inventario real).
     *
     * @param cx   centro horizontal
     * @param feet posición vertical de los pies
     */
    public static void player(GuiGraphics g, int cx, int feet, int scale, int mouseX, int mouseY,
                              ItemStack mainHand, ItemStack offHand) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        ItemStack oldMain = p.getItemBySlot(EquipmentSlot.MAINHAND);
        ItemStack oldOff = p.getItemBySlot(EquipmentSlot.OFFHAND);
        boolean swap = mainHand != null || offHand != null;
        try {
            if (swap) {
                p.setItemSlot(EquipmentSlot.MAINHAND, mainHand != null ? mainHand : ItemStack.EMPTY);
                p.setItemSlot(EquipmentSlot.OFFHAND, offHand != null ? offHand : ItemStack.EMPTY);
            }
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, feet, scale,
                    (float) (cx - mouseX), (float) (feet - scale * 1.65F - mouseY), p);
        } finally {
            if (swap) {
                p.setItemSlot(EquipmentSlot.MAINHAND, oldMain);
                p.setItemSlot(EquipmentSlot.OFFHAND, oldOff);
            }
        }
    }

    /** Elige qué objeto del equipo inicial se ve en la mano principal. */
    public static ItemStack pickMainHand(List<ItemStack> kit) {
        for (ItemStack s : kit) {
            if (s.getItem() instanceof TieredItem || s.getItem() instanceof ProjectileWeaponItem
                    || s.getItem() instanceof FishingRodItem) {
                return s;
            }
        }
        for (ItemStack s : kit) {
            if (!(s.getItem() instanceof ShieldItem)) return s;
        }
        return ItemStack.EMPTY;
    }

    /** Escudo si hay; si no, el siguiente objeto del equipo. */
    public static ItemStack pickOffHand(List<ItemStack> kit, ItemStack main) {
        for (ItemStack s : kit) {
            if (s.getItem() instanceof ShieldItem) return s;
        }
        for (ItemStack s : kit) {
            if (s != main) return s;
        }
        return ItemStack.EMPTY;
    }

    /**
     * Lista de estadísticas con scroll. Devuelve el alto total del contenido.
     */
    public static int statLines(GuiGraphics g, Font font, List<StatLines.Line> lines, int x, int y, int w, int h,
                                double scroll, float textScale) {
        int lineH = Math.round(10 * textScale);
        g.enableScissor(x, y, x + w, y + h);
        g.pose().pushPose();
        g.pose().translate(x, y - (float) scroll, 0);
        g.pose().scale(textScale, textScale, 1F);
        int innerW = Math.round(w / textScale);
        if (lines.isEmpty()) {
            g.drawString(font, "Sin bonificaciones", 0, 0, 0xFF999999);
        }
        for (int i = 0; i < lines.size(); i++) {
            StatLines.Line l = lines.get(i);
            int color = l.good() ? GREEN : RED;
            int ly = i * 10;
            g.drawString(font, l.label(), 0, ly, 0xFFDDDDDD);
            if (!l.value().isEmpty()) {
                g.drawString(font, l.value(), innerW - font.width(l.value()) - 2, ly, color);
            } else {
                g.drawString(font, l.good() ? "✔" : "✘", innerW - 10, ly, color);
            }
        }
        g.pose().popPose();
        g.disableScissor();
        return Math.max(lineH, lines.size() * lineH);
    }

    private ClientDraw() {}
}
