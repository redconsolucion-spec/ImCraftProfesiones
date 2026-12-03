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
        player(g, cx, feet, scale, mouseX, mouseY, mainHand, offHand, null);
    }

    /**
     * Dibuja al jugador local mirando al ratón. Los objetos y la ropa que se pasen se
     * ponen solo durante el dibujo (no cambia tu inventario real).
     *
     * @param armor 4 piezas (cabeza, torso, piernas, pies) o null para dejar la armadura real
     */
    public static void player(GuiGraphics g, int cx, int feet, int scale, int mouseX, int mouseY,
                              ItemStack mainHand, ItemStack offHand, ItemStack[] armor) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        EquipmentSlot[] slots = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        ItemStack[] wanted = new ItemStack[6];
        if (mainHand != null || offHand != null) {
            wanted[0] = mainHand != null ? mainHand : ItemStack.EMPTY;
            wanted[1] = offHand != null ? offHand : ItemStack.EMPTY;
        }
        if (armor != null) {
            for (int i = 0; i < 4; i++) wanted[2 + i] = armor[i] != null ? armor[i] : ItemStack.EMPTY;
        }
        ItemStack[] old = new ItemStack[6];
        try {
            for (int i = 0; i < 6; i++) {
                if (wanted[i] != null) {
                    old[i] = p.getItemBySlot(slots[i]);
                    p.setItemSlot(slots[i], wanted[i]);
                }
            }
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, feet, scale,
                    (float) (cx - mouseX), (float) (feet - scale * 1.65F - mouseY), p);
        } finally {
            for (int i = 0; i < 6; i++) {
                if (old[i] != null) p.setItemSlot(slots[i], old[i]);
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

    /** Una fila de habilidad: nombre, "Nv X" y una barra de 10 segmentos con el avance. */
    public static void skillRow(GuiGraphics g, Font font, String name, int level, double progress,
                                int x, int y, int w, float scale, int mouseX, int mouseY, int rowH) {
        if (mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + rowH) {
            g.fill(x - 1, y - 1, x + w, y + rowH - 1, 0x30FFFFFF);
        }
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, name, 0, 0, level > 0 ? 0xFFDDDDDD : 0xFF999999);
        g.pose().popPose();
        int barW = 50;
        int bx = x + w - barW;
        int by = y + Math.round(2 * scale);
        int seg = barW / 10;
        for (int i = 0; i < 10; i++) {
            int sx = bx + i * seg;
            int color = level > 10 ? 0xFFFFAA00 : i < level ? 0xFF55CC55 : 0xFF333333; // 11 = Leyenda (dorado)
            g.fill(sx, by, sx + seg - 1, by + 5, color);
            if (i == level && level < 10) {
                int fillW = (int) Math.round((seg - 1) * progress);
                if (fillW > 0) g.fill(sx, by, sx + fillW, by + 5, 0xFF2E7D32);
            }
        }
        String lv = String.valueOf(level);
        g.drawString(font, lv, bx - font.width(lv) - 3, y, GOLD);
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
