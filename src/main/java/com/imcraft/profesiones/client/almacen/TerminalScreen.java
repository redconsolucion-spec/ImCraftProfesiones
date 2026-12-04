package com.imcraft.profesiones.client.almacen;

import com.imcraft.profesiones.almacen.TerminalMenu;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.TerminalAccionPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Ventana de la terminal de acceso directo (5.14.0), con estilo propio y dibujada a mano: placa de acero con remaches,
 * chapa de latón con el nombre, contador de rodillos, barra de llenado, buscador de papel, palancas para ordenar y la
 * rejilla del contenedor. Clic = una pila a la mano; clic derecho = media; Shift = directo al inventario; Ctrl = uno.
 */
public class TerminalScreen extends AbstractContainerScreen<TerminalMenu> {

    private static final int ACERO = 0xFF5C636C, ACERO_RAYA = 0xFF575E67, LUZ = 0xFF8A929C, SOMBRA = 0xFF2F3338,
            HUECO = 0xFF24272C, HUECO_LUZ = 0xFF4B5159, LATON_1 = 0xFFE3C46E, LATON_2 = 0xFF9C7A2E, TINTA = 0xFF3A2A0C,
            PAPEL = 0xFFEFE7D2, PAPEL_TINTA = 0xFF2A241A, CREMA = 0xFFF2EEE2;
    private static final String[] ORDEN = {"A-Z", "Cant.", "Rec."};
    private static int orden = 0;
    private static String busquedaGuardada = "";

    private EditBox buscar;
    private int fila;
    private int vista = -1;
    private List<TerminalMenu.Entrada> filtrada = new ArrayList<>();
    private boolean arrastrando;
    /** 5.14.5: pestaña del congelador abierta. */
    private boolean frioTab;

    public TerminalScreen(TerminalMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = TerminalMenu.ANCHO;
        imageHeight = TerminalMenu.ALTO;
        inventoryLabelY = TerminalMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        buscar = new EditBox(font, leftPos + 22, topPos + 51, 78, 10, Component.literal("Buscar"));
        buscar.setBordered(false);
        buscar.setTextColor(PAPEL_TINTA);
        buscar.setMaxLength(40);
        buscar.setValue(busquedaGuardada);
        buscar.setResponder(s -> {
            busquedaGuardada = s;
            fila = 0;
            vista = -1;
        });
        addRenderableWidget(buscar);
    }

    // ------------------------------------------------------------------ lista

    private void filtrar() {
        if (vista == menu.cambios) return;
        vista = menu.cambios;
        String[] q = buscar.getValue().trim().toLowerCase(Locale.ROOT).split("\\s+");
        List<TerminalMenu.Entrada> l = new ArrayList<>();
        if (frioTab && menu.capFrio <= 0) frioTab = false;
        for (TerminalMenu.Entrada e : frioTab ? menu.listaFrio : menu.lista) if (cumple(e.st(), q)) l.add(e);
        Comparator<TerminalMenu.Entrada> c = switch (orden) {
            case 1 -> Comparator.comparingLong(TerminalMenu.Entrada::n).reversed();
            case 2 -> Comparator.comparingLong(TerminalMenu.Entrada::orden).reversed();
            default -> Comparator.comparing(e -> e.st().getHoverName().getString().toLowerCase(Locale.ROOT));
        };
        l.sort(c);
        filtrada = l;
        fila = Mth.clamp(fila, 0, filasExtra());
    }

    /** Tipos para buscar con #: comida, herramienta, arma, municion, medicina, ropa, bloque. */
    static final String[] TIPOS = {"comida", "herramienta", "arma", "municion", "medicina", "ropa", "bloque"};

    /**
     * 5.14.2: búsqueda con varias palabras (todas deben coincidir). Palabra normal = en el nombre (sin acentos);
     * @texto = del mod o en el id; #tipo = uno de {@link #TIPOS}; #mod:etiqueta = etiqueta de objetos.
     */
    static boolean cumple(ItemStack st, String[] q) {
        String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem()));
        String nombre = null;
        for (String w : q) {
            if (w.isEmpty()) continue;
            if (w.startsWith("@")) {
                String m = w.substring(1);
                if (!id.startsWith(m) && !id.contains(m)) return false;
            } else if (w.startsWith("#")) {
                String t = w.substring(1);
                if (t.contains(":")) {
                    var rl = net.minecraft.resources.ResourceLocation.tryParse(t);
                    if (rl == null || !st.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, rl))) return false;
                } else if (!esTipo(st, id, t)) return false;
            } else {
                if (nombre == null) nombre = sinAcentos(st.getHoverName().getString().toLowerCase(Locale.ROOT));
                if (!nombre.contains(sinAcentos(w))) return false;
            }
        }
        return true;
    }

    static String sinAcentos(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    static boolean esTipo(ItemStack st, String id, String t) {
        var it = st.getItem();
        String p = id.substring(id.indexOf(':') + 1);
        return switch (sinAcentos(t)) {
            case "comida" -> st.isEdible() || it instanceof com.imcraft.profesiones.item.EnlatadoItem;
            case "herramienta", "herramientas" -> it instanceof net.minecraft.world.item.DiggerItem || it instanceof net.minecraft.world.item.ShearsItem
                    || it instanceof net.minecraft.world.item.FishingRodItem || it instanceof net.minecraft.world.item.FlintAndSteelItem
                    || p.contains("wrench") || p.contains("hammer") || p.contains("llave") || p.contains("martillo") || p.contains("desarmador")
                    || p.contains("cizalla") || p.contains("soplete") || p.contains("crowbar");
            case "arma", "armas" -> it instanceof net.minecraft.world.item.SwordItem || it instanceof net.minecraft.world.item.ProjectileWeaponItem
                    || it instanceof net.minecraft.world.item.TridentItem || id.startsWith("tacz:modern_kinetic_gun") || p.contains("gun");
            case "municion" -> it instanceof net.minecraft.world.item.ArrowItem || id.startsWith("tacz:ammo") || p.contains("ammo")
                    || p.contains("bullet") || p.contains("cartridge") || p.contains("shell") || p.contains("municion") || p.contains("cartucho");
            case "medicina" -> id.startsWith("firstaid:") || p.contains("venda") || p.contains("bandage") || p.contains("pomada")
                    || p.contains("antibiot") || p.contains("analges") || p.contains("gotas") || p.contains("medic") || p.contains("curita")
                    || p.contains("ferula") || p.contains("inhalador") || p.contains("morphine") || p.contains("painkiller") || p.contains("jarabe");
            case "ropa" -> it instanceof net.minecraft.world.item.ArmorItem || p.startsWith("ropa_") || p.contains("mochila");
            case "bloque", "bloques" -> it instanceof net.minecraft.world.item.BlockItem;
            default -> false;
        };
    }

    private int filasExtra() {
        return Math.max(0, (filtrada.size() + TerminalMenu.COLS - 1) / TerminalMenu.COLS - TerminalMenu.FILAS);
    }

    /** La entrada bajo el ratón, o null. -2 = dentro de la rejilla pero en un hueco vacío. */
    private int indice(double mx, double my) {
        int x = (int) mx - leftPos - TerminalMenu.REJ_X + 1, y = (int) my - topPos - TerminalMenu.REJ_Y + 1;
        if (x < 0 || y < 0 || x >= TerminalMenu.COLS * 18 || y >= TerminalMenu.FILAS * 18) return -1;
        int i = (fila + y / 18) * TerminalMenu.COLS + x / 18;
        return i < filtrada.size() ? i : -2;
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        filtrar();
        renderBackground(g);
        super.render(g, mx, my, pt);
        int i = indice(mx, my);
        if (i >= 0 && menu.getCarried().isEmpty()) {
            TerminalMenu.Entrada e = filtrada.get(i);
            List<Component> t = new ArrayList<>(getTooltipFromContainerItem(e.st()));
            if (e.st().is(com.imcraft.profesiones.almacen.AlmacenRegistro.RATA.get()))   // 5.14.4: la rata de burla
                t.add(Component.literal("Te está viendo. Intenta sacarla…").withStyle(ChatFormatting.RED));
            else t.add(Component.literal("Guardados: " + miles(e.n())).withStyle(ChatFormatting.GOLD));
            if (!e.donde().isEmpty())   // 5.16.1: terminal de red: en qué contenedores está
                for (String d : e.donde().split("\n")) t.add(Component.literal(d).withStyle(ChatFormatting.DARK_AQUA));
            t.add(Component.literal("Clic: pila · Clic der.: media · Shift: al inventario · Ctrl: uno").withStyle(ChatFormatting.DARK_GRAY));
            g.renderComponentTooltip(font, t, mx, my);
        } else if (mx >= leftPos + 8 && mx < leftPos + 103 && my >= topPos + 48 && my < topPos + 61 && !buscar.isFocused()) {
            g.renderComponentTooltip(font, List.of(Component.literal("Buscar (varias palabras: todas deben coincidir)").withStyle(ChatFormatting.GOLD),
                    Component.literal("nombre · @mod · #comida #herramienta #arma").withStyle(ChatFormatting.GRAY),
                    Component.literal("#municion #medicina #ropa #bloque · #minecraft:logs").withStyle(ChatFormatting.GRAY)), mx, my);
        } else if (menu.capFrio > 0 && mx >= leftPos - 23 && mx < leftPos && my >= topPos + TerminalMenu.REJ_Y && my < topPos + TerminalMenu.REJ_Y + 50) {
            boolean f = my >= topPos + TerminalMenu.REJ_Y + 26;
            g.renderComponentTooltip(font, List.of(Component.literal(f ? "❄ Congelador" : "Contenedor").withStyle(f ? ChatFormatting.AQUA : ChatFormatting.GOLD),
                    Component.literal(f ? (menu.camara == 1 ? "Congelando" : "Sin luz: se descongela") : "Lo demás" + (menu.camara == 1 ? " (frío como refri)" : ""))
                            .withStyle(ChatFormatting.GRAY)), mx, my);
        } else if (menu.camara != 0 && mx >= leftPos + 16 && mx < leftPos + 30 && my >= topPos + 5 && my < topPos + 20) {
            g.renderComponentTooltip(font, List.of(Component.literal(menu.camara == 1 ? "Cámara fría encendida" : "Cámara fría sin luz")
                            .withStyle(menu.camara == 1 ? ChatFormatting.AQUA : ChatFormatting.GRAY),
                    Component.literal(menu.camara == 1 ? "La comida dura como en el refri." : "Necesita red, generador, fuente casera o baterías a 12 bloques.")
                            .withStyle(ChatFormatting.DARK_GRAY)), mx, my);
        } else if (menu.ratas && mx >= leftPos + imageWidth - 44 && mx < leftPos + imageWidth - 6 && my >= topPos + 22 && my < topPos + 41) {
            g.renderComponentTooltip(font, List.of(Component.literal("Se oyen rasguños…").withStyle(ChatFormatting.RED),
                    Component.literal("Hay ratas adentro: trampa o veneno.").withStyle(ChatFormatting.GRAY)), mx, my);
        } else renderTooltip(g, mx, my);
    }

    /** 5.14.5: pestaña al costado (la activa se une con la placa). */
    private void pestana(GuiGraphics g, int px, int py, boolean activa, ItemStack icono) {
        int w = activa ? 25 : 22;
        g.fill(px, py, px + w, py + 24, activa ? ACERO : 0xFF464C54);
        g.fill(px, py, px + w, py + 1, LUZ);
        g.fill(px, py, px + 1, py + 24, LUZ);
        g.fill(px, py + 23, px + w, py + 24, SOMBRA);
        if (activa) g.fill(px + 22, py + 1, px + 25, py + 23, ACERO);
        g.renderItem(icono, px + 4, py + 4);
    }

    /** 5.14.4: rasguños de rata en la lámina (tres zarpazos de tres rayas). */
    private void rasgunos(GuiGraphics g, int x0, int y0) {
        int[][] zarpazos = {{0, 0, 14}, {13, 3, 12}, {25, 1, 15}};
        for (int[] z : zarpazos)
            for (int k = 0; k < 3; k++)
                for (int i = 0; i < z[2]; i++) {
                    int px = x0 + z[0] + k * 3 + i / 3, py = y0 + z[1] + i;
                    g.fill(px, py, px + 1, py + 1, 0xFF2A2420);
                    g.fill(px + 1, py, px + 2, py + 1, 0x99E8DCC0);
                }
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        // placa de acero con veta y bisel
        g.fill(x, y, x + w, y + h, SOMBRA);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, ACERO);
        for (int k = y + 3; k < y + h - 2; k += 3) g.fill(x + 2, k, x + w - 2, k + 1, ACERO_RAYA);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, LUZ);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, LUZ);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, SOMBRA);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, SOMBRA);
        for (int[] r : new int[][]{{4, 4}, {w - 7, 4}, {4, h - 7}, {w - 7, h - 7}}) remache(g, x + r[0], y + r[1]);
        // chapa de latón con el nombre
        int cx0 = x + 16, cx1 = x + w - 16;
        g.fillGradient(cx0, y + 5, cx1, y + 20, LATON_1, LATON_2);
        g.fill(cx0, y + 5, cx1, y + 6, 0xFFF4E3A6);
        g.fill(cx0, y + 19, cx1, y + 20, 0xFF6E5520);
        String nom = title.getString().toUpperCase(Locale.ROOT);
        g.drawString(font, nom, x + w / 2 - font.width(nom) / 2, y + 9, TINTA, false);
        // 5.14.5: cámara fría (copo en la chapa) y pestañas del congelador a la izquierda
        if (menu.camara != 0) g.drawString(font, "❄", cx0 + 4, y + 9, menu.camara == 1 ? 0xFF4FB8F0 : 0xFF6E6E6E, false);
        if (menu.capFrio > 0) {
            pestana(g, x - 23, y + TerminalMenu.REJ_Y, !frioTab, new ItemStack(com.imcraft.profesiones.almacen.AlmacenRegistro.ITEMS.get(menu.tamano).get()));
            pestana(g, x - 23, y + TerminalMenu.REJ_Y + 26, frioTab, new ItemStack(com.imcraft.profesiones.almacen.AlmacenRegistro.CONGELADOR.get()));
        }
        // contador de rodillos
        long cap = frioTab ? menu.capFrio : menu.capacidad > 0 ? menu.capacidad : menu.tamano.lugares;
        long usados = (long) Math.ceil(frioTab ? menu.usadosFrio : menu.usados);
        String dig = String.format(Locale.ROOT, "%06d", Math.min(usados, 999999));
        int dx = x + 8, dy = y + 25;
        int ancho = dig.length() * 9 + 6;
        g.fillGradient(dx, dy, dx + ancho, dy + 14, 0xFFA48238, 0xFF7E6226);
        for (int k = 0; k < dig.length(); k++) {
            int ox = dx + 2 + k * 9 + (k >= 3 ? 2 : 0);
            g.fill(ox, dy + 2, ox + 7, dy + 12, CREMA);
            g.fill(ox, dy + 2, ox + 7, dy + 3, 0xFFB8B2A2);
            g.fill(ox, dy + 11, ox + 7, dy + 12, 0xFFB8B2A2);
            g.drawString(font, String.valueOf(dig.charAt(k)), ox + 1, dy + 3, 0xFF1D1D1D, false);
        }
        double pct = (frioTab ? menu.usadosFrio : menu.usados) * 100.0 / Math.max(1, cap);
        g.drawString(font, String.format(Locale.ROOT, "%.1f %% lleno", pct), dx + ancho + 6, dy - 1, 0xFFFFFFFF, true);
        g.drawString(font, "de " + miles(cap), dx + ancho + 6, dy + 8, 0xFFD2CCB8, false);
        // barra de llenado (verde -> ámbar -> rojo) con marcas
        int bx0 = x + 8, bx1 = x + w - 8, by = y + 42;
        g.fill(bx0, by, bx1, by + 5, 0xFF1D2024);
        int lleno = (int) Math.round((bx1 - bx0 - 2) * Math.min(1, pct / 100));
        int col = pct < 70 ? 0xFF4FA04A : pct < 90 ? 0xFFD8B43A : 0xFFC8442E;
        if (lleno > 0) g.fill(bx0 + 1, by + 1, bx0 + 1 + lleno, by + 4, col);
        for (int k = bx0 + 10; k < bx1; k += 10) g.fill(k, by + 1, k + 1, by + 4, 0x66000000);
        // buscador de papel y palancas
        g.fill(x + 8, y + 48, x + 103, y + 61, PAPEL);
        g.fill(x + 8, y + 48, x + 103, y + 49, 0xFFB8AE92);
        g.drawString(font, "⌕", x + 11, y + 51, 0xFF6B5D45, false);
        if (buscar.getValue().isEmpty() && !buscar.isFocused()) g.drawString(font, "Buscar…", x + 22, y + 51, 0xFF9A8E74, false);
        for (int k = 0; k < 3; k++) {
            int px = x + 106 + k * 25, on = orden == k ? 1 : 0;
            g.fill(px, y + 48, px + 24, y + 61, on == 1 ? 0xFF7A6230 : 0xFF3D4249);
            g.fill(px, y + 48, px + 24, y + 49, on == 1 ? 0xFFC9A24C : 0xFF6A717A);
            g.drawString(font, ORDEN[k], px + 12 - font.width(ORDEN[k]) / 2, y + 51, on == 1 ? 0xFFFFD77A : 0xFFCFD3D8, false);
        }
        // rejilla del contenedor
        int rx = x + TerminalMenu.REJ_X - 1, ry = y + TerminalMenu.REJ_Y - 1;
        g.fill(rx - 2, ry - 2, rx + TerminalMenu.COLS * 18 + 2, ry + TerminalMenu.FILAS * 18 + 2, HUECO);
        for (int r = 0; r < TerminalMenu.FILAS; r++)
            for (int c = 0; c < TerminalMenu.COLS; c++) espacio(g, rx + c * 18, ry + r * 18);
        // barra de desplazamiento
        int sx = x + w - 12, sy0 = ry - 2, sy1 = ry + TerminalMenu.FILAS * 18 + 2;
        g.fill(sx, sy0, sx + 6, sy1, 0xFF1A1C20);
        int extra = filasExtra();
        int alto = extra == 0 ? sy1 - sy0 : Math.max(12, (sy1 - sy0) * TerminalMenu.FILAS / (TerminalMenu.FILAS + extra));
        int pos = extra == 0 ? 0 : (sy1 - sy0 - alto) * fila / extra;
        g.fillGradient(sx, sy0 + pos, sx + 6, sy0 + pos + alto, 0xFFC9A24C, 0xFF8E6E2C);
        // inventario del jugador
        int iy = y + TerminalMenu.INV_Y - 1;
        g.fill(rx - 2, iy - 2, rx + 9 * 18 + 2, iy + 3 * 18 + 2, HUECO);
        g.fill(rx - 2, y + TerminalMenu.BARRA_Y - 3, rx + 9 * 18 + 2, y + TerminalMenu.BARRA_Y + 19, HUECO);
        for (Slot s : menu.slots) espacio(g, x + s.x - 1, y + s.y - 1);
        // lo guardado
        int base = fila * TerminalMenu.COLS;
        int sel = indice(mx, my);
        for (int k = 0; k < TerminalMenu.COLS * TerminalMenu.FILAS && base + k < filtrada.size(); k++) {
            TerminalMenu.Entrada e = filtrada.get(base + k);
            int ix = x + TerminalMenu.REJ_X + (k % TerminalMenu.COLS) * 18, iy2 = y + TerminalMenu.REJ_Y + (k / TerminalMenu.COLS) * 18;
            if (base + k == sel) g.fill(ix, iy2, ix + 16, iy2 + 16, 0x55FFE39A);
            g.renderItem(e.st(), ix, iy2);
            g.renderItemDecorations(font, e.st(), ix, iy2, corto(e.n()));
        }
        if ((frioTab ? menu.listaFrio : menu.lista).isEmpty())
            g.drawString(font, frioTab ? "Congelador vacío: Shift + clic" : "Vacío: mete cosas con Shift + clic", x + 18,
                    y + TerminalMenu.REJ_Y + 38, frioTab ? 0xFF8FC8E8 : 0xFF8A919B, false);
        if (menu.ratas) rasgunos(g, x + w - 44, y + 23);
        if (!menu.aviso.isEmpty()) {   // 5.16.1: aviso de la red
            int ax = x + TerminalMenu.REJ_X - 1, ay = y + TerminalMenu.REJ_Y + TerminalMenu.FILAS * 18 - 12;
            g.fill(ax, ay, ax + TerminalMenu.COLS * 18, ay + 12, 0xDD1A1C20);
            g.drawString(font, menu.aviso, ax + TerminalMenu.COLS * 9 - font.width(menu.aviso) / 2, ay + 2, 0xFFFF8A5A, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, "Tu inventario", 8, inventoryLabelY, 0xFFD9CFAE, false);
        String n = miles(filtrada.size()) + (filtrada.size() == 1 ? " tipo" : " tipos");
        String e = String.format(Locale.ROOT, "estado %.0f %%", menu.estado);
        int ce = menu.estado < 25 ? 0xFFE0563C : menu.estado < 60 ? 0xFFE3C46E : 0xFF8FC27A;   // 5.14.3
        g.drawString(font, e, imageWidth - 8 - font.width(e), inventoryLabelY, ce, false);
        g.drawString(font, n, imageWidth - 8 - font.width(e) - 8 - font.width(n), inventoryLabelY, 0xFFAEB5BE, false);
    }

    private static void remache(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 3, y + 3, 0xFF6C727A);
        g.fill(x, y, x + 2, y + 2, 0xFFD4D8DD);
        g.fill(x + 2, y + 2, x + 3, y + 3, 0xFF3B3F45);
    }

    private static void espacio(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF2E3238);
        g.fill(x, y, x + 18, y + 1, 0xFF15171A);
        g.fill(x, y, x + 1, y + 18, 0xFF15171A);
        g.fill(x + 1, y + 17, x + 18, y + 18, HUECO_LUZ);
        g.fill(x + 17, y + 1, x + 18, y + 18, HUECO_LUZ);
    }

    static String miles(long n) {
        return String.format(Locale.ROOT, "%,d", n).replace(',', ' ');
    }

    /** Cantidad corta para la esquina: 999, 1.2k, 12k, 1.5M. */
    static String corto(long n) {
        if (n < 1000) return String.valueOf(n);
        if (n < 10000) return String.format(Locale.ROOT, "%.1fk", n / 1000.0).replace(".0k", "k");
        if (n < 1000000) return (n / 1000) + "k";
        return String.format(Locale.ROOT, "%.1fM", n / 1000000.0).replace(".0M", "M");
    }

    // ------------------------------------------------------------------ ratón y teclado

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        int x = leftPos, y = topPos;
        // 5.14.5: pestañas del congelador
        if (menu.capFrio > 0 && mx >= x - 23 && mx < x && my >= y + TerminalMenu.REJ_Y && my < y + TerminalMenu.REJ_Y + 50) {
            boolean f = my >= y + TerminalMenu.REJ_Y + 26;
            if (f != frioTab) {
                frioTab = f;
                fila = 0;
                vista = -1;
                Network.sendToServer(new TerminalAccionPacket(menu.containerId, TerminalMenu.SECCION, ItemStack.EMPTY, (byte) (f ? 1 : 0)));
                net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
            }
            return true;
        }
        // palancas de orden
        if (my >= y + 48 && my < y + 61)
            for (int k = 0; k < 3; k++) {
                int px = x + 106 + k * 25;
                if (mx >= px && mx < px + 24) {
                    orden = k;
                    vista = -1;
                    return true;
                }
            }
        // barra de desplazamiento
        if (mx >= x + imageWidth - 12 && mx < x + imageWidth - 6 && my >= y + TerminalMenu.REJ_Y - 3
                && my < y + TerminalMenu.REJ_Y + TerminalMenu.FILAS * 18 + 1) {
            arrastrando = true;
            arrastrar(my);
            return true;
        }
        int i = indice(mx, my);
        if (i != -1) {
            buscar.setFocused(false);
            ItemStack mano = menu.getCarried();
            if (!mano.isEmpty() && (i < 0 || !ItemStack.isSameItemSameTags(mano, filtrada.get(i).st()))) {
                enviar(TerminalMenu.METER_MANO, mano, boton == 1 ? TerminalMenu.UNO : TerminalMenu.PILA);
                return true;
            }
            if (i < 0) return true;
            ItemStack st = filtrada.get(i).st();
            byte modo = hasShiftDown() ? TerminalMenu.AL_INVENTARIO : hasControlDown() ? TerminalMenu.UNO
                    : boton == 1 ? TerminalMenu.MEDIA : TerminalMenu.PILA;
            enviar(TerminalMenu.SACAR, st, modo);
            return true;
        }
        return super.mouseClicked(mx, my, boton);
    }

    private void enviar(byte tipo, ItemStack st, byte modo) {
        Network.sendToServer(new TerminalAccionPacket(menu.containerId, tipo, st.copyWithCount(1), modo));
    }

    private void arrastrar(double my) {
        int extra = filasExtra();
        if (extra == 0) return;
        double t = (my - (topPos + TerminalMenu.REJ_Y)) / (TerminalMenu.FILAS * 18.0);
        fila = Mth.clamp((int) Math.round(t * extra), 0, extra);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int boton, double dx, double dy) {
        if (arrastrando) {
            arrastrar(my);
            return true;
        }
        return super.mouseDragged(mx, my, boton, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int boton) {
        arrastrando = false;
        return super.mouseReleased(mx, my, boton);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int extra = filasExtra();
        if (extra > 0) fila = Mth.clamp(fila - (int) Math.signum(delta), 0, extra);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (buscar.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            buscar.keyPressed(key, scan, mods);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (buscar.isFocused()) return buscar.charTyped(c, mods);
        return super.charTyped(c, mods);
    }
}
