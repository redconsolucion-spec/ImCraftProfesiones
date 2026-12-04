package com.imcraft.profesiones.client.mochila;

import com.imcraft.profesiones.data.Mochilas.Esp;
import com.imcraft.profesiones.mochila.MochilaMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Ventana de la mochila, dibujada a mano (sin textura): los espacios especiales se pintan de su color. */
public class MochilaScreen extends AbstractContainerScreen<MochilaMenu> {

    public MochilaScreen(MochilaMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 114 + menu.filas * 18;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        // espacio especial vacío: decir para qué es
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < menu.inv.getSlots()) {
            Esp e = menu.inv.tipo(hoveredSlot.index);
            if (e != Esp.NORMAL) g.renderTooltip(font, Component.literal(e.texto), mx, my);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        g.fill(x, y, x + w, y + h, 0xFF2B2B2B);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 2, y + 2, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 2, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
            g.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
            g.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
            g.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
            g.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            if (s.index < menu.inv.getSlots()) {
                Esp e = menu.inv.tipo(s.index);
                if (e != Esp.NORMAL) g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x88000000 | e.color);
            }
        }
    }
}
