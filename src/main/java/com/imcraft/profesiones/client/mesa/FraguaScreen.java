package com.imcraft.profesiones.client.mesa;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.mesa.FraguaMenu;
import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.data.MejorasMesa;
import com.imcraft.profesiones.network.MesaAccionPacket;
import com.imcraft.profesiones.network.Network;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Horno de la fragua: metal, combustible, crisol con el metal fundido, molde, pieza, escoria y mejoras. */
public class FraguaScreen extends AbstractContainerScreen<FraguaMenu> {

    private static final ResourceLocation FONDO = new ResourceLocation(ImcraftProfesiones.MODID, "textures/gui/mesas/fragua_horno.png");
    public static final int OX = 10, OY = 10, TW = 288, TH = 256;
    /** Crisol (tanque) dentro de la ventana. */
    public static final int TX0 = 104, TY0 = 28, TX1 = 144, TY1 = 118;

    public FraguaScreen(FraguaMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = FraguaMenu.ANCHO;
        imageHeight = FraguaMenu.ALTO;
        inventoryLabelX = FraguaMenu.INV_X;
        inventoryLabelY = FraguaMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(red.crearBuscador(font));
        addRenderableWidget(Button.builder(Component.literal("Vaciar"),
                b -> Network.sendToServer(new MesaAccionPacket(menu.pos, MesaAccionPacket.VACIAR))).bounds(leftPos + 152, topPos + 110, 42, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Yunque →"),
                b -> Network.sendToServer(new MesaAccionPacket(menu.pos, MesaAccionPacket.YUNQUE))).bounds(leftPos + 208, topPos + 4, 56, 16).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(FONDO, leftPos - OX, topPos - OY, 0, 0, TW, TH, TW, TH);
        red.lugar(leftPos - OX - com.imcraft.profesiones.client.almacen.PanelRedVista.ANCHO - 2, topPos - OY, TH, false);
        red.dibujar(g, font, mx, my);
        // Metal fundido en el crisol
        int fundido = menu.fundido();
        if (fundido > 0) {
            Fragua.Metal m = Fragua.METALES.get(menu.metal());
            int color = m != null ? m.color() : 0xD8D8D8;
            int alto = Math.round((TY1 - TY0 - 4) * Math.min(1F, fundido / (float) Fragua.CAPACIDAD));
            int caliente = menu.temperatura() >= (m != null ? m.fusion() : 1200) ? 1 : 0;
            int base = caliente == 1 ? mezclar(color, 0xFF8A20, 0.55F) : mezclar(color, 0x303030, 0.4F);
            g.fill(leftPos + TX0 + 3, topPos + TY1 - 2 - alto, leftPos + TX1 - 3, topPos + TY1 - 2, 0xFF000000 | base);
            g.fill(leftPos + TX0 + 3, topPos + TY1 - 2 - alto, leftPos + TX1 - 3, topPos + TY1 - alto, 0xFF000000 | mezclar(base, 0xFFFFC0, 0.5F));
        }
        // Temperatura
        float tf = menu.temperatura() / (float) Fragua.TEMP_MAX_CRISOL;
        g.fill(leftPos + 44, topPos + 108, leftPos + 44 + Math.round(56 * Math.min(1, tf)), topPos + 114, 0xFFFF7A1E);
        // Combustible
        int qm = menu.datos.get(4), q = menu.datos.get(3);
        if (qm > 0 && q > 0) {
            int h = Math.round(14 * q / (float) qm);
            g.fill(leftPos + 44, topPos + 88 + 14 - h, leftPos + 56, topPos + 102, 0xFFFF9A2A);
        }
        // Fundiendo
        int pr = menu.datos.get(7);
        if (pr > 0) g.fill(leftPos + 22, topPos + 66, leftPos + 22 + Math.round(58 * pr / 60F), topPos + 69, 0xFFFFB040);
        // Escoria
        float s = menu.datos.get(0) / 10F;
        g.fill(leftPos + 132, topPos + 134, leftPos + 132 + Math.round(70 * Math.min(100, s) / 100F), topPos + 139, 0xFF8A8580);
        // Siluetas de mejoras
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1F, 1F, 1F, 0.3F);
        for (int i = 0; i < 3; i++) {
            if (menu.getSlot(FraguaMenu.MEJ + i).hasItem()) continue;
            MejorasMesa.Mejora m = MejorasMesa.de("fragua", i);
            if (m != null) g.blit(new ResourceLocation(ImcraftProfesiones.MODID, "textures/item/mejora_" + m.id() + ".png"),
                    leftPos + 211 + i * 19, topPos + 46, 0, 0, 16, 16, 16, 16);
        }
        if (!menu.getSlot(FraguaMenu.ATIZ).hasItem()) {
            g.blit(new ResourceLocation(ImcraftProfesiones.MODID, "textures/item/atizador.png"), leftPos + 110, topPos + 124, 0, 0, 16, 16, 16, 16);
        }
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    private static int mezclar(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gg = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bb = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (gg << 8) | bb;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, "Fragua", 56, -2, 0xFFFFD796, true);
        g.drawString(font, "Metal", 22, 36, 0xFFFFE6C8, false);
        g.drawString(font, "Combustible", 22, 76, 0xFFFFE6C8, false);
        g.drawString(font, menu.temperatura() + " °C", 44, 117, 0xFFFFC88C, false);
        Fragua.Metal m = Fragua.METALES.get(menu.metal());
        String tanque = menu.fundido() > 0 && m != null ? m.nombre() : "Vacío";
        g.drawCenteredString(font, tanque, (TX0 + TX1) / 2, TY1 + 3, 0xFFFFDCAA);
        g.drawCenteredString(font, String.format("%.1f lingotes", menu.fundido() / 100F), (TX0 + TX1) / 2, TY1 + 12, 0xFFFFDCAA);
        g.drawString(font, "Molde", 164, 36, 0xFFFFE6C8, false);
        g.drawString(font, "Pieza", 164, 78, 0xFFFFE6C8, false);
        float s = menu.datos.get(0) / 10F;
        g.drawString(font, "Escoria " + Math.round(s) + " %", 132, 124, s >= 50 ? 0xFFFF8A6A : 0xFFFFE6C8, false);
        g.drawString(font, "Mejoras", 211, 36, 0xFFFFD796, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFFFE6C8, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
        if (red.ayuda(g, font, mx, my)) return;
        if (menu.getCarried().isEmpty()) {
            int tx = leftPos + TX0, ty = topPos + TY0;
            if (mx >= tx && mx < leftPos + TX1 && my >= ty && my < topPos + TY1) {
                Fragua.Metal m = Fragua.METALES.get(menu.metal());
                g.renderComponentTooltip(font, java.util.List.of(
                        Component.literal("Crisol: " + (m != null && menu.fundido() > 0 ? m.nombre() + " fundido" : "vacío")),
                        Component.literal(menu.fundido() / 100F + " de " + Fragua.CAPACIDAD / 100 + " lingotes").withStyle(ChatFormatting.GRAY),
                        Component.literal("Pon un molde y dale «Vaciar»").withStyle(ChatFormatting.DARK_GRAY)), mx, my);
            }
            for (int i = 0; i < 3; i++) {
                int x = leftPos + 211 + i * 19, y = topPos + 46;
                if (mx >= x && mx < x + 16 && my >= y && my < y + 16 && !menu.getSlot(FraguaMenu.MEJ + i).hasItem()) {
                    MejorasMesa.Mejora mj = MejorasMesa.de("fragua", i);
                    if (mj != null) g.renderComponentTooltip(font, java.util.List.of(Component.literal("Falta: " + mj.nombre()),
                            Component.literal(mj.efecto()).withStyle(ChatFormatting.DARK_GREEN)), mx, my);
                }
            }
        }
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

    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return super.hasClickedOutside(x, y, left, top, button) && !red.dentro(x, y);
    }
}
