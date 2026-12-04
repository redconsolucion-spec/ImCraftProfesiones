package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.block.generador.Casilla;
import com.imcraft.profesiones.block.generador.GeneradorMenu;
import com.imcraft.profesiones.network.GeneradorAccionPacket;
import com.imcraft.profesiones.network.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ventana del generador armado (5.15.2b), dibujada a mano al estilo de la terminal: pantalla LCD, contorno del generador
 * con una casilla por pieza en su lugar (borde rojo = obligatoria vacía, azul = acepta mejora, verde = al máximo; barrita
 * de vida), casilla de combustible con medidor y botones de arrancar, paro y disyuntor.
 */
public class GeneradorScreen extends AbstractContainerScreen<GeneradorMenu> {

    private static final int ACERO = 0xFF5C636C, ACERO_RAYA = 0xFF575E67, LUZ = 0xFF8A929C, SOMBRA = 0xFF2F3338,
            LATON_1 = 0xFFE3C46E, LATON_2 = 0xFF9C7A2E, TINTA = 0xFF3A2A0C, PLANO = 0xFF1E2A36, TRAZO = 0xFF7FA9CC, TRAZO_LLENO = 0xFF2C4256,
            ROJO = 0xFFD03A2E, AZUL = 0xFF3A7BD5, VERDE = 0xFF4FB04A, AMBAR = 0xFFC9A24C, LCD = 0xFF1C2A20, LCD_TXT = 0xFF8FE0A0;
    /** Posición de cada casilla en el contorno (px del dibujo original de 410×216; ver tools/generador_interfaz.html). */
    private static final int[][] POS = {{248, 100}, {126, 128}, {347, 102}, {56, 110}, {120, 187}, {196, 56}, {268, 30}, {212, 160}, {382, 18}};

    private static String info = "";
    private static long infoHasta;
    private Button bArrancar, bParo, bDisy;

    public GeneradorScreen(GeneradorMenu m, Inventory inv, Component titulo) {
        super(m, inv, titulo);
        imageWidth = GeneradorMenu.ANCHO;
        imageHeight = GeneradorMenu.ALTO;
        inventoryLabelY = 10000;
        titleLabelY = 10000;
    }

    /** Lo llama GeneradorInfoPacket. */
    public static void info(String s) {
        info = s;
        infoHasta = Util.getMillis() + 6000;
    }

    @Override
    protected void init() {
        super.init();
        int y = topPos + 149;
        bArrancar = addRenderableWidget(Button.builder(Component.literal("Arrancar"), b -> mandar(GeneradorMenu.ARRANCAR, 0))
                .bounds(leftPos + 134, y, 50, 18).build());
        bParo = addRenderableWidget(Button.builder(Component.literal("Paro").withStyle(ChatFormatting.RED), b -> mandar(GeneradorMenu.PARO, 0))
                .bounds(leftPos + 186, y, 30, 18).build());
        bDisy = addRenderableWidget(Button.builder(Component.literal("Disy."), b -> mandar(GeneradorMenu.RESTABLECER, 0))
                .bounds(leftPos + 218, y, 30, 18).build());
    }

    private void mandar(byte tipo, int valor) {
        Network.sendToServer(new GeneradorAccionPacket(menu.containerId, tipo, valor, Screen.hasShiftDown()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (bArrancar == null) return;
        bArrancar.active = !menu.flag(1);
        bParo.active = menu.flag(1);
        bDisy.active = menu.flag(2);
    }

    private int cx(Casilla c) {
        return leftPos + GeneradorMenu.PANEL_X + Math.round(POS[c.ordinal()][0] * GeneradorMenu.PANEL_W / 410F) - 9;
    }

    private int cy(Casilla c) {
        int y = topPos + GeneradorMenu.PANEL_Y + Math.round(POS[c.ordinal()][1] * GeneradorMenu.PANEL_H / 216F) - 9;
        return Math.max(topPos + GeneradorMenu.PANEL_Y + 2, y);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        // casillas (arriba del fondo) y sus ayudas
        for (Casilla c : Casilla.values()) casilla(g, cx(c), cy(c), c);
        for (Casilla c : Casilla.values()) {
            int x = cx(c), y = cy(c);
            if (mx >= x && mx < x + 18 && my >= y && my < y + 18 && menu.getCarried().isEmpty()) g.renderComponentTooltip(font, ayuda(c), mx, my);
        }
        int fx = leftPos + 8, fy = topPos + 149;
        if (mx >= fx && mx < fx + 18 && my >= fy && my < fy + 18 && menu.getCarried().isEmpty())
            g.renderComponentTooltip(font, List.of(Component.literal("Combustible"),
                    Component.literal("Clic con un bidón de gasolina o una garrafa de diésel.").withStyle(ChatFormatting.GRAY),
                    Component.literal("Shift + clic con el bidón o la garrafa vacía: sacar.").withStyle(ChatFormatting.GRAY)), mx, my);
        renderTooltip(g, mx, my);
    }

    private void casilla(GuiGraphics g, int x, int y, Casilla c) {
        int n = menu.nivel(c);
        int borde = switch (c.color(n)) { case 0 -> ROJO; case 2 -> VERDE; default -> AZUL; };
        g.fill(x - 1, y - 1, x + 19, y + 19, borde);
        g.fill(x, y, x + 18, y + 18, 0xFF15191E);
        ItemStack st = menu.pieza(c);
        if (!st.isEmpty()) g.renderItem(st, x + 1, y + 1);
        if (n > 0 && c != Casilla.DEPOSITO) {
            int v = Math.max(0, Math.min(100, menu.vida(c)));
            g.fill(x + 2, y + 16, x + 16, y + 17, 0xFF111111);
            g.fill(x + 2, y + 16, x + 2 + v * 14 / 100, y + 17, v > 50 ? 0xFF7CD36A : v > 20 ? 0xFFE0B040 : 0xFFE04030);
        }
        if (c.maximo() > 1) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.drawString(font, n + "/" + c.maximo(), x + 19 - font.width(n + "/" + c.maximo()), y - 6, 0xFFCFD3D8, true);
            g.pose().popPose();
        }
    }

    private List<Component> ayuda(Casilla c) {
        List<Component> l = new ArrayList<>();
        int n = menu.nivel(c);
        l.add(Component.literal(c.nombre + (c.obligatoria ? " (obligatoria)" : "")).withStyle(ChatFormatting.GOLD));
        if (n == 0) l.add(Component.literal(c == Casilla.DEPOSITO ? "Integrado en el bastidor" : "Vacía").withStyle(c.obligatoria ? ChatFormatting.RED : ChatFormatting.GRAY));
        else {
            l.add(Component.literal("Puesto: " + menu.pieza(c).getHoverName().getString()).withStyle(ChatFormatting.WHITE));
            if (c != Casilla.DEPOSITO) l.add(Component.literal("Vida: " + menu.vida(c) + " %").withStyle(ChatFormatting.GRAY));
        }
        if (n < c.maximo()) {
            String sig = c == Casilla.MOTOR && n == 0 ? "motor de auto (Vehicle Restored) o motor diésel"
                    : nombre(c.piezas[n]) + (c == Casilla.MOTOR && n == 1 ? " (te devuelve el de auto)" : "");
            l.add(Component.literal((n == 0 ? "Va: " : "Mejora: ") + sig).withStyle(ChatFormatting.AQUA));
        } else l.add(Component.literal("Al máximo").withStyle(ChatFormatting.GREEN));
        l.add(Component.literal("Clic con la pieza en el cursor: ponerla · cursor vacío: quitar lo último").withStyle(ChatFormatting.DARK_GRAY));
        l.add(Component.literal(c.tema.equals("electronica") ? "Alambre de cobre en el cursor: reparar" : "Refacciones en el cursor: reparar")
                .withStyle(ChatFormatting.DARK_GRAY));
        return l;
    }

    private static String nombre(String id) {
        var it = ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("imcraftprof", id));
        return it == null ? id : new ItemStack(it).getHoverName().getString();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (b == 0 || b == 1) {
            for (Casilla c : Casilla.values()) {
                int x = cx(c), y = cy(c);
                if (mx >= x && mx < x + 18 && my >= y && my < y + 18) {
                    mandar(GeneradorMenu.CASILLA, c.ordinal());
                    return true;
                }
            }
            int fx = leftPos + 8, fy = topPos + 149;
            if (mx >= fx && mx < fx + 18 && my >= fy && my < fy + 18) {
                mandar(GeneradorMenu.COMBUSTIBLE, 0);
                return true;
            }
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        // placa de acero con bisel y remaches
        g.fill(x, y, x + w, y + h, SOMBRA);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, ACERO);
        for (int k = y + 3; k < y + h - 2; k += 3) g.fill(x + 2, k, x + w - 2, k + 1, ACERO_RAYA);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, LUZ);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, LUZ);
        for (int[] r : new int[][]{{3, 3}, {w - 6, 3}, {3, h - 6}, {w - 6, h - 6}}) {
            g.fill(x + r[0], y + r[1], x + r[0] + 3, y + r[1] + 3, 0xFF6C727A);
            g.fill(x + r[0], y + r[1], x + r[0] + 2, y + r[1] + 2, 0xFFD4D8DD);
        }
        // chapa de latón
        g.fillGradient(x + 16, y + 4, x + w - 16, y + 16, LATON_1, LATON_2);
        String nom = "GENERADOR ARMADO";
        g.drawString(font, nom, x + w / 2 - font.width(nom) / 2, y + 6, TINTA, false);
        // pantalla LCD
        int lx = x + 8, ly = y + 18;
        g.fill(lx - 1, ly - 1, lx + 241, ly + 26, 0xFF111111);
        g.fill(lx, ly, lx + 240, ly + 25, LCD);
        boolean on = menu.flag(1);
        double dado = menu.datos.get(GeneradorMenu.D_DADO) / 10.0, pot = menu.datos.get(GeneradorMenu.D_POT) / 10.0,
                pide = menu.datos.get(GeneradorMenu.D_PIDE) / 10.0;
        g.drawString(font, String.format(Locale.ROOT, "%s%s  Da %.1f / %.0f u/s  Piden %.1f", on ? "● EN MARCHA" : "○ APAGADO",
                menu.flag(8) ? " (auto)" : "", dado, pot, pide), lx + 3, ly + 2, on ? LCD_TXT : 0xFF7E9A86, false);
        int temp = menu.datos.get(GeneradorMenu.D_TEMP);
        g.drawString(font, String.format(Locale.ROOT, "%d °C%s  Uso %d h %02d min  Disyuntor: %s", temp, menu.flag(4) ? " (caliente)" : "",
                menu.datos.get(GeneradorMenu.D_HORAS), menu.datos.get(GeneradorMenu.D_MIN), menu.flag(2) ? "SALTADO" : "ok"),
                lx + 3, ly + 10, temp > 95 || menu.flag(2) ? 0xFFF0A050 : LCD_TXT, false);
        String aviso = Util.getMillis() < infoHasta ? info : "Clic en una casilla con la pieza en el cursor para ponerla.";
        if (font.width(aviso) > 234) aviso = font.plainSubstrByWidth(aviso, 228) + "…";
        g.drawString(font, aviso, lx + 3, ly + 18 - 1, Util.getMillis() < infoHasta ? 0xFFF0D070 : 0xFF6E8A74, false);
        // contorno del generador
        int px = x + GeneradorMenu.PANEL_X, py = y + GeneradorMenu.PANEL_Y;
        g.fill(px - 1, py - 1, px + GeneradorMenu.PANEL_W + 1, py + GeneradorMenu.PANEL_H + 1, 0xFF111111);
        g.fill(px, py, px + GeneradorMenu.PANEL_W, py + GeneradorMenu.PANEL_H, PLANO);
        for (int k = 10; k < GeneradorMenu.PANEL_W; k += 10) g.fill(px + k, py, px + k + 1, py + GeneradorMenu.PANEL_H, 0xFF223040);
        for (int k = 10; k < GeneradorMenu.PANEL_H; k += 10) g.fill(px, py + k, px + GeneradorMenu.PANEL_W, py + k + 1, 0xFF223040);
        pieza(g, px, py, 6, 84, 234, 92, true);                                   // bastidor
        pieza(g, px, py, 14, 86, 226, 91, true);                                  // depósito
        pieza(g, px, py, 30, 92, 42, 96, true);
        pieza(g, px, py, 196, 92, 208, 96, true);                                 // patines
        pieza(g, px, py, 8, 30, 52, 84, menu.nivel(Casilla.CENTRALITA) > 0);      // centralita
        pieza(g, px, py, 56, 44, 90, 82, menu.nivel(Casilla.ALTERNADOR) > 0);     // alternador
        pieza(g, px, py, 94, 36, 176, 82, menu.nivel(Casilla.MOTOR) > 0);         // motor
        pieza(g, px, py, 98, 28, 172, 36, menu.nivel(Casilla.MOTOR) > 0);         // cabeza
        pieza(g, px, py, 184, 22, 226, 84, menu.nivel(Casilla.REFRIGERACION) > 0); // radiador
        pieza(g, px, py, 104, 18, 126, 30, menu.nivel(Casilla.FILTRO) > 0);       // filtro
        pieza(g, px, py, 150, 6, 158, 28, menu.nivel(Casilla.MOTOR) > 0);         // escape
        if (menu.nivel(Casilla.CARCASA) > 0) {
            int c = 0xFFB86A2A;
            g.fill(px + 4, py + 4, px + 236, py + 5, c);
            g.fill(px + 4, py + 4, px + 5, py + 84, c);
            g.fill(px + 235, py + 4, px + 236, py + 84, c);
        }
        // combustible: casilla y medidor
        int fx = x + 8, fy = y + 149;
        g.fill(fx - 1, fy - 1, fx + 19, fy + 19, AMBAR);
        g.fill(fx, fy, fx + 18, fy + 18, 0xFF15191E);
        int tipo = menu.datos.get(GeneradorMenu.D_TIPO);
        var icono = ForgeRegistries.ITEMS.getValue(tipo == 3 ? new net.minecraft.resources.ResourceLocation("imcraftprof", "garrafa_biodiesel")
                : tipo == 2 ? new net.minecraft.resources.ResourceLocation("imcraftprof", "garrafa_diesel")
                : new net.minecraft.resources.ResourceLocation("vehicle_restored", "jerry_can"));
        if (icono != null && icono != net.minecraft.world.item.Items.AIR) g.renderItem(new ItemStack(icono), fx + 1, fy + 1);
        double litros = menu.datos.get(GeneradorMenu.D_COMB) / 10.0;
        int cap = Math.max(1, menu.datos.get(GeneradorMenu.D_CAP));
        int mx0 = x + 30, mx1 = x + 130;
        g.fill(mx0 - 1, fy + 1, mx1 + 1, fy + 9, 0xFF111111);
        g.fill(mx0, fy + 2, mx1, fy + 8, 0xFF1D2024);
        g.fillGradient(mx0, fy + 2, mx0 + (int) Math.round((mx1 - mx0) * Math.min(1, litros / cap)), fy + 8, 0xFFD8B43A, 0xFF4FA04A);
        String t = String.format(Locale.ROOT, "%.1f / %d L %s", litros, cap, tipo == 3 ? "biodiésel" : tipo == 2 ? "diésel" : tipo == 1 ? "gasolina" : "");
        g.drawString(font, t, mx0, fy + 10, 0xFFE9E5D8, true);
        // marco del inventario
        g.fill(x + GeneradorMenu.INV_X - 2, y + GeneradorMenu.INV_Y - 2, x + GeneradorMenu.INV_X + 164, y + GeneradorMenu.BARRA_Y + 20, SOMBRA);
        for (int r = 0; r < 4; r++)
            for (int c = 0; c < 9; c++) {
                int sx = x + GeneradorMenu.INV_X + c * 18 - 1, sy = y + (r < 3 ? GeneradorMenu.INV_Y + r * 18 : GeneradorMenu.BARRA_Y) - 1;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF24272C);
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF3B4047);
            }
    }

    /** Una pieza del contorno: trazo azul; rellena si está puesta. */
    private static void pieza(GuiGraphics g, int px, int py, int x0, int y0, int x1, int y1, boolean puesta) {
        if (puesta) g.fill(px + x0, py + y0, px + x1, py + y1, TRAZO_LLENO);
        g.fill(px + x0, py + y0, px + x1, py + y0 + 1, TRAZO);
        g.fill(px + x0, py + y1 - 1, px + x1, py + y1, TRAZO);
        g.fill(px + x0, py + y0, px + x0 + 1, py + y1, TRAZO);
        g.fill(px + x1 - 1, py + y0, px + x1, py + y1, TRAZO);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}
}
