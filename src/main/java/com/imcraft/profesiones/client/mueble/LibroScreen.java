package com.imcraft.profesiones.client.mueble;

import com.imcraft.profesiones.block.mueble.LibroMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Igual que la pantalla de cofre de Minecraft, para el menú del librero. */
public class LibroScreen extends AbstractContainerScreen<LibroMenu> {

    private static final ResourceLocation BG = new ResourceLocation("textures/gui/container/generic_54.png");
    private final int rows;

    public LibroScreen(LibroMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.rows = menu.getRowCount();
        this.imageHeight = 114 + rows * 18;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        g.blit(BG, x, y, 0, 0, imageWidth, rows * 18 + 17);
        g.blit(BG, x, y + rows * 18 + 17, 0, 126, imageWidth, 96);
    }
}
