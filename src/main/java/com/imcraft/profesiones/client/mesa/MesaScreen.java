package com.imcraft.profesiones.client.mesa;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.mesa.MesaMenu;
import com.imcraft.profesiones.data.MejorasMesa;
import com.imcraft.profesiones.data.Mesas;
import com.imcraft.profesiones.network.MesaAccionPacket;
import com.imcraft.profesiones.network.Network;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;

/**
 * Ventana de una mesa propia: la de crafteo de vanilla (con libro de recetas) pero con fondo con la forma de la mesa
 * y un panel a la derecha con suciedad, desgaste, mejoras y limpieza (texturas de tools/gui_mesas.py).
 */
public class MesaScreen extends CraftingScreen {

    /** La textura se dibuja desde (leftPos - 8, topPos - 16). */
    public static final int OX = 8, OY = 16, TW = 288, TH = 200;

    private final MesaMenu menu;
    private final ResourceLocation fondo;

    public MesaScreen(CraftingMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.menu = (MesaMenu) menu;
        this.fondo = new ResourceLocation(ImcraftProfesiones.MODID, "textures/gui/mesas/" + this.menu.mesa + ".png");
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(red.crearBuscador(font));
        if (menu.mesa.equals("fragua")) {
            addRenderableWidget(Button.builder(Component.literal("← Horno"),
                            b -> Network.sendToServer(new MesaAccionPacket(menu.pos, MesaAccionPacket.HORNO)))
                    .bounds(leftPos + MesaMenu.PANEL_X + 6, topPos + 4, 70, 16).build());
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        // El libro de recetas mueve la ventana: el botón de la fragua la sigue
        for (var w : children()) {
            if (w instanceof Button b && b.getMessage().getString().startsWith("←")) b.setX(leftPos + MesaMenu.PANEL_X + 6);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(fondo, leftPos - OX, topPos - OY, 0, 0, TW, TH, TW, TH);
        red.lugar(leftPos - OX - com.imcraft.profesiones.client.almacen.PanelRedVista.ANCHO - 2, topPos - OY, TH,
                getRecipeBookComponent().isVisible());
        red.dibujar(g, font, mx, my);
        // Siluetas de las mejoras que faltan
        RenderSystem.enableBlend();
        for (int i = 0; i < 3; i++) {
            if (menu.getSlot(MesaMenu.PRIMER_EXTRA + i).hasItem()) continue;
            MejorasMesa.Mejora m = MejorasMesa.de(menu.mesa, i);
            if (m == null) continue;
            RenderSystem.setShaderColor(1F, 1F, 1F, 0.3F);
            g.blit(new ResourceLocation(ImcraftProfesiones.MODID, "textures/item/mejora_" + m.id() + ".png"),
                    leftPos + MesaMenu.PANEL_X + 8 + i * 22, topPos + MesaMenu.MEJORA_Y, 0, 0, 16, 16, 16, 16);
        }
        if (!menu.getSlot(MesaMenu.PRIMER_EXTRA + 3).hasItem()) {
            RenderSystem.setShaderColor(1F, 1F, 1F, 0.3F);
            g.blit(new ResourceLocation(ImcraftProfesiones.MODID, "textures/item/trapo.png"),
                    leftPos + MesaMenu.PANEL_X + 8, topPos + MesaMenu.LIMPIEZA_Y, 0, 0, 16, 16, 16, 16);
        }
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        Mesas.Mesa m = Mesas.get(menu.mesa);
        String nombre = menu.mesa.equals("fragua") ? "Yunque" : (m != null ? m.nombre() : title.getString());
        g.drawString(font, nombre, 88 - font.width(nombre) / 2, -10, 0xFFF0E0C0, true);
        g.drawString(font, playerInventoryTitle, 8, 73, 0xFF3A2A1A, false);
        int px = MesaMenu.PANEL_X + 6;
        g.drawString(font, "Estado", px, 22, 0xFFF0F0E8, false);
        barra(g, px, 34, "Suciedad", menu.suciedad(), 0xFFD27A1E);
        barra(g, px, 54, "Desgaste", menu.desgaste(), 0xFFB02A2A);
        float s = menu.suciedad();
        String aviso = menu.energia() == 2 ? "Sin corriente" : menu.desgaste() >= 100 ? "Rota: repárala" : s >= 90 ? "¡Peligro! 15 %" : s >= 75 ? "Accidente 5 %"
                : s >= 50 ? "Puede fallar" : "En buen estado";
        int col = menu.energia() == 2 || menu.desgaste() >= 100 || s >= 75 ? 0xFFFF6A5A : s >= 50 ? 0xFFFFC060 : 0xFF9AE09A;
        g.drawString(font, aviso, px, 74, col, false);
        g.drawString(font, "Mejoras", px, 87, 0xFFF0F0E8, false);
        g.drawString(font, "Limpiar", px + 22, MesaMenu.LIMPIEZA_Y + 5, 0xFFF0F0E8, false);
    }

    private void barra(GuiGraphics g, int x, int y, String nombre, float v, int color) {
        g.drawString(font, nombre + " " + Math.round(v) + " %", x, y, 0xFFE8E8E0, false);
        g.fill(x, y + 10, x + 74, y + 15, 0xFF1E2A24);
        g.fill(x, y + 10, x + Math.round(74 * Math.min(100, v) / 100F), y + 15, color);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        super.renderTooltip(g, mx, my);
        if (red.ayuda(g, font, mx, my)) return;
        if (!menu.getCarried().isEmpty()) return;
        for (int i = 0; i < 3; i++) {
            int x = leftPos + MesaMenu.PANEL_X + 8 + i * 22, y = topPos + MesaMenu.MEJORA_Y;
            if (mx >= x && mx < x + 16 && my >= y && my < y + 16 && !menu.getSlot(MesaMenu.PRIMER_EXTRA + i).hasItem()) {
                MejorasMesa.Mejora m = MejorasMesa.de(menu.mesa, i);
                if (m != null) g.renderComponentTooltip(font, java.util.List.of(Component.literal("Falta: " + m.nombre()),
                        Component.literal(m.efecto()).withStyle(net.minecraft.ChatFormatting.DARK_GREEN)), mx, my);
            }
        }
    }

    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        boolean enPanel = x >= left + 176 && x < left + MesaMenu.PANEL_X + 90 && y >= top && y < top + 166;
        return super.hasClickedOutside(x, y, left, top, button) && !enPanel && !red.dentro(x, y);
    }

    // ------------------------------------------------------------------ 5.17/5.18: panel de la red de tubos

    private final com.imcraft.profesiones.client.almacen.PanelRedVista red = new com.imcraft.profesiones.client.almacen.PanelRedVista(this);

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        if (red.clic(mx, my, boton)) return true;
        return super.mouseClicked(mx, my, boton);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (red.rueda(mx, my, delta)) return true;
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (red.tecla(key, scan, mods)) return true;
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (red.letra(c, mods)) return true;
        return super.charTyped(c, mods);
    }
}
