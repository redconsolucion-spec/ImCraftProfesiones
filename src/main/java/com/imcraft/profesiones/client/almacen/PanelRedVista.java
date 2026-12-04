package com.imcraft.profesiones.client.almacen;

import com.imcraft.profesiones.almacen.PanelRed;
import com.imcraft.profesiones.almacen.TerminalMenu;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.RedPanelAccionPacket;
import com.imcraft.profesiones.network.RedPanelPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 5.17: el panel de la red al costado de una mesa (o de la fragua) pegada a un tubo: placa de acero con buscador y la
 * rejilla de lo que hay en la red. Clic = una pila a tu inventario; Shift + clic = a la cuadrícula (o a la fragua); con
 * algo en la mano = meterlo a la red. Solo se ve si la mesa está conectada.
 */
public final class PanelRedVista {

    // ------------------------------------------------------------------ lo que mandó el servidor
    private static int ventana = -1;
    private static boolean activo;
    private static String aviso = "";
    private static List<TerminalMenu.Entrada> lista = List.of();
    private static int cambios;

    public static void datos(RedPanelPacket d) {
        ventana = d.ventana;
        activo = d.activo;
        aviso = d.aviso;
        lista = d.lista;
        cambios++;
    }

    // ------------------------------------------------------------------ el panel
    public static final int ANCHO = 108, COLS = 5;
    private static final int ACERO = 0xFF5C636C, LUZ = 0xFF8A929C, SOMBRA = 0xFF2F3338, HUECO = 0xFF24272C, PAPEL = 0xFFEFE7D2;

    private final AbstractContainerScreen<?> sc;
    private EditBox buscar;
    private int x, y, alto, filas, fila, vista = -1;
    private boolean oculto;
    private List<TerminalMenu.Entrada> filtrada = new ArrayList<>();

    public PanelRedVista(AbstractContainerScreen<?> sc) {
        this.sc = sc;
    }

    /** El buscador (hay que agregarlo a la ventana con addRenderableWidget). */
    public EditBox crearBuscador(Font font) {
        buscar = new EditBox(font, 0, 0, ANCHO - 26, 10, Component.literal("Buscar en la red"));
        buscar.setBordered(false);
        buscar.setTextColor(0xFF2A241A);
        buscar.setMaxLength(40);
        buscar.visible = false;
        buscar.setResponder(s -> {
            fila = 0;
            vista = -1;
        });
        return buscar;
    }

    public boolean visible() {
        return !oculto && activo && ventana == sc.getMenu().containerId;
    }

    /** Dónde va (cada cuadro); {@code oculto} = no mostrarlo (p. ej. con el libro de recetas abierto). */
    public void lugar(int x, int y, int alto, boolean oculto) {
        this.x = x;
        this.y = y;
        this.alto = alto;
        this.oculto = oculto;
        filas = Math.max(2, (alto - 50) / 18);
        if (buscar != null) {
            buscar.setX(x + 20);
            buscar.setY(y + 23);
            buscar.visible = visible();
            if (!buscar.visible) buscar.setFocused(false);
        }
    }

    public boolean dentro(double mx, double my) {
        return visible() && mx >= x && mx < x + ANCHO && my >= y && my < y + alto;
    }

    public boolean escribiendo() {
        return buscar != null && buscar.isFocused() && visible();
    }

    private void filtrar() {
        if (vista == cambios) return;
        vista = cambios;
        String[] q = (buscar == null ? "" : buscar.getValue()).trim().toLowerCase(Locale.ROOT).split("\\s+");
        List<TerminalMenu.Entrada> l = new ArrayList<>();
        for (TerminalMenu.Entrada e : lista) if (TerminalScreen.cumple(e.st(), q)) l.add(e);
        l.sort(Comparator.comparing(e -> e.st().getHoverName().getString().toLowerCase(Locale.ROOT)));
        filtrada = l;
        fila = Mth.clamp(fila, 0, extra());
    }

    private int extra() {
        return Math.max(0, (filtrada.size() + COLS - 1) / COLS - filas);
    }

    private int indice(double mx, double my) {
        int gx = (int) mx - x - 8, gy = (int) my - y - 38;
        if (gx < 0 || gy < 0 || gx >= COLS * 18 || gy >= filas * 18) return -1;
        int i = (fila + gy / 18) * COLS + gx / 18;
        return i < filtrada.size() ? i : -2;
    }

    /** El fondo y lo guardado (llamarlo en renderBg). */
    public void dibujar(GuiGraphics g, Font font, int mx, int my) {
        if (!visible()) return;
        filtrar();
        g.fill(x, y, x + ANCHO, y + alto, SOMBRA);
        g.fill(x + 1, y + 1, x + ANCHO - 1, y + alto - 1, ACERO);
        for (int k = y + 3; k < y + alto - 2; k += 3) g.fill(x + 2, k, x + ANCHO - 2, k + 1, 0xFF575E67);
        g.fill(x + 1, y + 1, x + ANCHO - 1, y + 2, LUZ);
        g.fill(x + 1, y + 1, x + 2, y + alto - 1, LUZ);
        // chapa
        g.fillGradient(x + 6, y + 5, x + ANCHO - 6, y + 17, 0xFFE3C46E, 0xFF9C7A2E);
        String t = "RED DE TUBOS";
        g.drawString(font, t, x + ANCHO / 2 - font.width(t) / 2, y + 7, 0xFF3A2A0C, false);
        // buscador
        g.fill(x + 6, y + 20, x + ANCHO - 6, y + 33, PAPEL);
        g.drawString(font, "⌕", x + 9, y + 23, 0xFF6B5D45, false);
        if (buscar != null && buscar.getValue().isEmpty() && !buscar.isFocused()) g.drawString(font, "Buscar…", x + 20, y + 23, 0xFF9A8E74, false);
        // rejilla
        int rx = x + 7, ry = y + 37;
        g.fill(rx - 1, ry - 1, rx + COLS * 18 + 1, ry + filas * 18 + 1, HUECO);
        for (int r = 0; r < filas; r++)
            for (int c = 0; c < COLS; c++) {
                int sx = rx + c * 18, sy = ry + r * 18;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF2E3238);
                g.fill(sx, sy, sx + 18, sy + 1, 0xFF15171A);
                g.fill(sx, sy, sx + 1, sy + 18, 0xFF15171A);
            }
        int base = fila * COLS, sel = indice(mx, my);
        for (int k = 0; k < COLS * filas && base + k < filtrada.size(); k++) {
            TerminalMenu.Entrada e = filtrada.get(base + k);
            int ix = rx + 1 + (k % COLS) * 18, iy = ry + 1 + (k / COLS) * 18;
            if (base + k == sel) g.fill(ix, iy, ix + 16, iy + 16, 0x55FFE39A);
            g.renderItem(e.st(), ix, iy);
            g.renderItemDecorations(font, e.st(), ix, iy, TerminalScreen.corto(e.n()));
        }
        // barra
        int sx = x + ANCHO - 9, sy0 = ry - 1, sy1 = ry + filas * 18 + 1;
        g.fill(sx, sy0, sx + 4, sy1, 0xFF1A1C20);
        int ex = extra();
        int a = ex == 0 ? sy1 - sy0 : Math.max(10, (sy1 - sy0) * filas / (filas + ex));
        int p = ex == 0 ? 0 : (sy1 - sy0 - a) * fila / ex;
        g.fillGradient(sx, sy0 + p, sx + 4, sy0 + p + a, 0xFFC9A24C, 0xFF8E6E2C);
        int pie = ry + filas * 18 + 4;
        if (!aviso.isEmpty()) g.drawString(font, aviso, x + 7, pie, 0xFFFF7A5A, false);
        else if (lista.isEmpty()) g.drawString(font, "Red vacía", x + 7, pie, 0xFF8A919B, false);
        else g.drawString(font, TerminalScreen.miles(filtrada.size()) + " tipos", x + 7, pie, 0xFFAEB5BE, false);
    }

    /** El cuadro de ayuda (llamarlo al final de render). Devuelve si dibujó uno. */
    public boolean ayuda(GuiGraphics g, Font font, int mx, int my) {
        if (!visible() || !sc.getMenu().getCarried().isEmpty()) return false;
        int i = indice(mx, my);
        if (i < 0) return false;
        TerminalMenu.Entrada e = filtrada.get(i);
        List<Component> t = new ArrayList<>(Screen.getTooltipFromItem(net.minecraft.client.Minecraft.getInstance(), e.st()));
        t.add(Component.literal("En la red: " + TerminalScreen.miles(e.n())).withStyle(ChatFormatting.GOLD));
        if (!e.donde().isEmpty()) for (String s : e.donde().split("\n")) t.add(Component.literal(s).withStyle(ChatFormatting.DARK_AQUA));
        t.add(Component.literal("Clic: a tu inventario · Shift: a la " + (sc instanceof com.imcraft.profesiones.client.mesa.FraguaScreen ? "fragua" : "cuadrícula"))
                .withStyle(ChatFormatting.DARK_GRAY));
        g.renderComponentTooltip(font, t, mx, my);
        return true;
    }

    public boolean clic(double mx, double my, int boton) {
        if (!dentro(mx, my)) return false;
        if (mx >= x + ANCHO - 10 && my >= y + 36) {   // barra
            int ex = extra();
            if (ex > 0) fila = Mth.clamp((int) Math.round((my - y - 37) / (filas * 18.0) * ex), 0, ex);
            return true;
        }
        if (buscar != null && my >= y + 20 && my < y + 33) {
            buscar.setFocused(true);
            return true;
        }
        if (buscar != null) buscar.setFocused(false);
        int i = indice(mx, my);
        ItemStack mano = sc.getMenu().getCarried();
        if (!mano.isEmpty() && i != -1) {
            Network.sendToServer(new RedPanelAccionPacket(sc.getMenu().containerId, ItemStack.EMPTY, PanelRed.METER));
            return true;
        }
        if (i < 0) return true;
        byte modo = Screen.hasShiftDown() ? PanelRed.A_DESTINO : PanelRed.AL_INVENTARIO;
        Network.sendToServer(new RedPanelAccionPacket(sc.getMenu().containerId, filtrada.get(i).st().copyWithCount(1), modo));
        return true;
    }

    public boolean rueda(double mx, double my, double delta) {
        if (!dentro(mx, my)) return false;
        int ex = extra();
        if (ex > 0) fila = Mth.clamp(fila - (int) Math.signum(delta), 0, ex);
        return true;
    }

    /** Teclas mientras se escribe en el buscador (para que la E no cierre la ventana). */
    public boolean tecla(int key, int scan, int mods) {
        if (!escribiendo() || key == GLFW.GLFW_KEY_ESCAPE) return false;
        buscar.keyPressed(key, scan, mods);
        return true;
    }

    public boolean letra(char c, int mods) {
        return escribiendo() && buscar.charTyped(c, mods);
    }
}
