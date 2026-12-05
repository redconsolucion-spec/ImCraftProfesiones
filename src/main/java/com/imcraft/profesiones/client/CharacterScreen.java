package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Books;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.data.Padecimientos;
import com.imcraft.profesiones.data.Profession;
import com.imcraft.profesiones.data.Professions;
import com.imcraft.profesiones.data.Skills;
import com.imcraft.profesiones.data.StatLines;
import com.imcraft.profesiones.data.Trait;
import com.imcraft.profesiones.data.Traits;
import com.imcraft.profesiones.data.Tratamientos;
import com.imcraft.profesiones.outfit.OutfitHelper;
import com.imcraft.profesiones.server.Carga;
import com.imcraft.profesiones.server.Peso;
import com.imcraft.profesiones.server.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla "Mi personaje" (tecla K). 5.21.0: por pestañas, como la de Project Zomboid.
 * <ul>
 *   <li><b>Personaje:</b> modelo, profesión, rasgos, libros, ropa, peso, carga y estadísticas (con desplazamiento).</li>
 *   <li><b>Habilidades:</b> las 15 en dos columnas con barra y nivel; al pasar el ratón, cómo sube y su experiencia.</li>
 *   <li><b>Salud:</b> silueta del cuerpo por partes (vida de First Aid; sin él, la vida general), padecimientos con
 *       etapa, qué hacen, alivio y con qué se tratan, y lo general: vida, hambre, sed y temperatura (Tough As Nails),
 *       peso corporal y carga.</li>
 * </ul>
 */
public class CharacterScreen extends Screen {

    private static final String[] PESTANAS = {"Personaje", "Habilidades", "Salud"};
    private static final ResourceLocation PESA = new ResourceLocation(ImcraftProfesiones.MODID, "textures/gui/peso.png");
    /** La última pestaña abierta (se recuerda mientras el juego esté abierto). */
    private static int ultima = 0;

    private int left, top, panelW, panelH;
    private int pestana = ultima;
    private double scroll = 0;
    private int listaH, listaContenidoH;

    /** Una línea de las listas con desplazamiento: texto a la izquierda y, opcional, valor a la derecha.
     *  {@code medicina} = padecimiento que se trata al darle clic (5.21.1), o null. */
    private record Fila(FormattedCharSequence txt, String der, int colorDer, boolean pesa, String medicina) {
        Fila(FormattedCharSequence txt, String der, int colorDer, boolean pesa) {
            this(txt, der, colorDer, pesa, null);
        }

        static Fila de(FormattedCharSequence t) {
            return new Fila(t, "", 0, false, null);
        }
    }

    // 5.21.1: acción en curso desde la pestaña Salud (vendar una parte o tomar medicina), con barra de avance
    private static final long VENDAR_MS = 3000, MEDICINA_MS = 1600;
    private int accion = -1;
    private String accionDato = "", accionTxt = "";
    private long accionIni, accionFin;
    /** Cajas de la silueta en pantalla (x, y, w, h) y renglones con clic (x, y, w, padecimiento) del último dibujo. */
    private final int[][] cajas = new int[8][];
    private final List<Object[]> clicables = new ArrayList<>();

    private void empezar(int tipo, String dato, String txt, long ms) {
        accion = tipo;
        accionDato = dato;
        accionTxt = txt;
        accionIni = net.minecraft.Util.getMillis();
        accionFin = accionIni + ms;
        this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                tipo == com.imcraft.profesiones.network.SaludAccionPacket.VENDAR ? net.minecraft.sounds.SoundEvents.WOOL_HIT
                        : net.minecraft.sounds.SoundEvents.BOTTLE_FILL, 1.0F));
    }

    private void cancelar() {
        accion = -1;
    }

    public CharacterScreen() {
        super(Component.literal("Mi personaje"));
    }

    @Override
    protected void init() {
        panelW = Math.min(480, this.width - 20);
        panelH = Math.min(260, this.height - 20);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;

        if (ClientCache.chosen) {
            addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                    .bounds(left + panelW - 68, top + panelH - 24, 60, 18).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("Elegir profesión"),
                            b -> this.minecraft.setScreen(new SelectionScreen()))
                    .bounds(left + panelW / 2 - 55, top + panelH - 26, 110, 20).build());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ pestañas

    private int tabX(int i) {
        return left + 8 + i * 84;
    }

    private int tabY() {
        return top + 20;
    }

    private void dibujarPestanas(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < PESTANAS.length; i++) {
            int x = tabX(i), y = tabY();
            boolean sel = i == pestana;
            boolean sobre = mx >= x && mx < x + 80 && my >= y && my < y + 14;
            g.fill(x, y, x + 80, y + 14, sel ? 0xE03A2A5A : sobre ? 0xC0282038 : 0xA0141018);
            ClientDraw.outline(g, x, y, 80, sel ? 15 : 14, sel ? ClientDraw.GOLD : ClientDraw.BORDER);
            if (sel) g.fill(x + 1, y + 13, x + 79, y + 15, 0xE03A2A5A);
            g.drawCenteredString(this.font, PESTANAS[i], x + 40, y + 3, sel ? ClientDraw.GOLD : 0xFFBBBBBB);
        }
        g.fill(left + 8, tabY() + 14, left + panelW - 8, tabY() + 15, ClientDraw.GOLD);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (ClientCache.chosen && button == 0) {
            for (int i = 0; i < PESTANAS.length; i++) {
                int x = tabX(i), y = tabY();
                if (mx >= x && mx < x + 80 && my >= y && my < y + 14) {
                    if (pestana != i) {
                        pestana = ultima = i;
                        scroll = 0;
                        cancelar();
                        this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    }
                    return true;
                }
            }
        }
        if (ClientCache.chosen && button == 0 && pestana == 2 && accion < 0 && clicSalud(mx, my)) return true;
        return super.mouseClicked(mx, my, button);
    }

    /** 5.21.1: clic en una parte de la silueta (vendar) o en un renglón «Usar …» (medicina). */
    private boolean clicSalud(double mx, double my) {
        LocalPlayer p = this.minecraft.player;
        for (int i = 0; i < cajas.length; i++) {
            int[] c = cajas[i];
            if (c == null || mx < c[0] || mx >= c[0] + c[2] || my < c[1] || my >= c[1] + c[3]) continue;
            String no = puedeVendar(p, i);
            if (no != null) {
                p.displayClientMessage(Component.literal(no).withStyle(ChatFormatting.YELLOW), true);
                return true;
            }
            empezar(com.imcraft.profesiones.network.SaludAccionPacket.VENDAR, String.valueOf(i),
                    "Vendando " + com.imcraft.profesiones.server.FirstAidCompat.NOMBRES[i] + "…", VENDAR_MS);
            return true;
        }
        for (Object[] c : clicables) {
            int x = (int) c[0], y = (int) c[1], w = (int) c[2];
            if (mx >= x && mx < x + w && my >= y && my < y + 10) {
                String tipo = (String) c[3];
                Padecimientos.Tipo tp = Padecimientos.get(tipo);
                empezar(com.imcraft.profesiones.network.SaludAccionPacket.MEDICINA, tipo,
                        "Tomando medicina" + (tp != null ? " para " + tp.nombre().toLowerCase() : "") + "…", MEDICINA_MS);
                return true;
            }
        }
        return false;
    }

    /** Null si se puede vendar esa parte; si no, por qué. */
    private static String puedeVendar(LocalPlayer p, int i) {
        float[][] partes = SaludVista.partes(p);
        if (partes == null) return "Para vendar por partes hace falta First Aid.";
        if (partes[i][0] >= partes[i][1]) return "No tienes nada ahí.";
        if (com.imcraft.profesiones.server.FirstAidCompat.curando(p, i) != null) return "Ya tiene una venda puesta.";
        if (vendaEnInventario(p) == null) return "No traes vendas ni curitas.";
        return null;
    }

    /** Nombre de la venda que se usaría (la de la mano primero), o null. */
    private static String vendaEnInventario(LocalPlayer p) {
        if (com.imcraft.profesiones.server.FirstAidCompat.esVenda(p.getMainHandItem())) return p.getMainHandItem().getHoverName().getString();
        if (com.imcraft.profesiones.server.FirstAidCompat.esVenda(p.getOffhandItem())) return p.getOffhandItem().getHoverName().getString();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var st = p.getInventory().getItem(i);
            if (com.imcraft.profesiones.server.FirstAidCompat.esVenda(st)) return st.getHoverName().getString();
        }
        return null;
    }

    /** Medicinas del inventario que tratan ese padecimiento: nombre → cuántas. */
    private static java.util.Map<String, Integer> medicinas(LocalPlayer p, String tipo) {
        java.util.Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var st = p.getInventory().getItem(i);
            if (st.getItem() instanceof com.imcraft.profesiones.item.MedicinaItem m && m.med.tipos().contains(tipo))
                out.merge(m.med.nombre(), st.getCount(), Integer::sum);
        }
        return out;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        // Tab y Mayúsculas + Tab cambian de pestaña
        if (ClientCache.chosen && key == org.lwjgl.glfw.GLFW.GLFW_KEY_TAB) {
            pestana = ultima = (pestana + ((mods & org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT) != 0 ? PESTANAS.length - 1 : 1)) % PESTANAS.length;
            scroll = 0;
            cancelar();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(Math.max(0, listaContenidoH - listaH), scroll - delta * 20));
        return true;
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        ClientDraw.panel(g, left, top, panelW, panelH);
        g.drawCenteredString(this.font, Component.literal("Mi personaje").withStyle(ChatFormatting.BOLD),
                left + panelW / 2, top + 7, ClientDraw.GOLD);

        if (!ClientCache.chosen) {
            int modelW = 100, modelBottom = top + panelH - 34;
            ClientDraw.panel(g, left + 8, top + 20, modelW, modelBottom - top - 20);
            ClientDraw.player(g, left + 8 + modelW / 2, modelBottom - 8, Math.max(20, Math.min(60, (modelBottom - top - 24) / 2)),
                    mouseX, mouseY, null, null);
            int x = left + modelW + 16, y = top + 22;
            for (FormattedCharSequence line : this.font.split(Component.literal(
                    "Todavía no has elegido tu profesión ni tus rasgos."), left + panelW - 8 - x)) {
                g.drawString(this.font, line, x, y, 0xFFFFFF55);
                y += 10;
            }
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }

        dibujarPestanas(g, mouseX, mouseY);
        mx = mouseX;
        my = mouseY;
        clicables.clear();
        java.util.Arrays.fill(cajas, null);
        int y0 = tabY() + 20;
        int y1 = top + panelH - 28; // arriba del botón Cerrar
        List<Component> tip = null;
        switch (pestana) {
            case 1 -> tip = habilidades(g, y0, y1, mouseX, mouseY);
            case 2 -> tip = salud(g, y0, y1, mouseX, mouseY);
            default -> personaje(g, y0, y1, mouseX, mouseY);
        }
        // Pista abajo a la izquierda, o la barra de la acción en curso (5.21.1)
        if (accion >= 0) {
            long ahora = net.minecraft.Util.getMillis();
            if (ahora >= accionFin) {
                com.imcraft.profesiones.network.Network.sendToServer(new com.imcraft.profesiones.network.SaludAccionPacket(accion, accionDato));
                cancelar();
            } else {
                float frac = (ahora - accionIni) / (float) Math.max(1, accionFin - accionIni);
                int bx = left + 10, by = top + panelH - 18, bw = Math.min(220, panelW - 96);
                g.drawString(this.font, accionTxt, bx, by - 1, 0xFFFFD27F);
                int barY = by + 8;
                g.fill(bx, barY, bx + bw, barY + 3, 0xFF333333);
                g.fill(bx, barY, bx + (int) (bw * frac), barY + 3, 0xFF55CC55);
            }
        } else {
            g.drawString(this.font, Component.literal(pestana == 2 ? "Clic en una parte: vendar · Tab: pestaña · rueda: desplazar"
                    : "Tab: cambiar de pestaña · rueda: desplazar").withStyle(ChatFormatting.DARK_GRAY), left + 10, top + panelH - 18, 0xFF777777);
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (tip != null) g.renderComponentTooltip(this.font, tip, mouseX, mouseY);
    }

    /** Lista con desplazamiento y barrita a la derecha si no cabe. */
    private int mx, my;

    private void lista(GuiGraphics g, List<Fila> filas, int x, int y, int w, int h) {
        listaH = h;
        listaContenidoH = filas.size() * 10;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, listaContenidoH - h)));
        boolean barra = listaContenidoH > h;
        int iw = barra ? w - 6 : w;
        clicables.clear();
        g.enableScissor(x, y, x + w, y + h);
        for (int i = 0; i < filas.size(); i++) {
            int ly = y + i * 10 - (int) scroll;
            if (ly + 10 < y || ly > y + h) continue;
            Fila f = filas.get(i);
            int tx = x;
            if (f.pesa()) {
                g.blit(PESA, x, ly - 1, 9, 9, 0, 0, 16, 16, 16, 16);
                tx += 11;
            }
            if (f.medicina() != null && ly >= y && ly + 10 <= y + h) {
                clicables.add(new Object[]{x, ly, iw, f.medicina()});
                if (mx >= x && mx < x + iw && my >= ly && my < ly + 10) g.fill(x, ly - 1, x + iw, ly + 9, 0x3055FFFF);
            }
            g.drawString(this.font, f.txt(), tx, ly, 0xFFDDDDDD);
            if (!f.der().isEmpty()) g.drawString(this.font, f.der(), x + iw - this.font.width(f.der()) - 2, ly, f.colorDer());
        }
        g.disableScissor();
        if (barra) {
            int bx = x + w - 3;
            g.fill(bx, y, bx + 2, y + h, 0x60FFFFFF);
            int th = Math.max(10, h * h / listaContenidoH);
            int ty = y + (int) ((h - th) * (scroll / Math.max(1, listaContenidoH - h)));
            g.fill(bx, ty, bx + 2, ty + th, 0xFFFFD27F);
        }
    }

    private void partir(List<Fila> out, Component c, int w) {
        for (FormattedCharSequence l : this.font.split(c, w)) out.add(Fila.de(l));
    }

    private void titulo(List<Fila> out, String t) {
        if (!out.isEmpty()) out.add(Fila.de(FormattedCharSequence.EMPTY));
        out.add(Fila.de(Component.literal(t).withStyle(s -> s.withColor(0xFFD27F).withBold(true)).getVisualOrderText()));
    }

    // ------------------------------------------------------------------ Personaje

    private void personaje(GuiGraphics g, int y0, int y1, int mouseX, int mouseY) {
        int modelW = 100;
        int scale = Math.max(20, Math.min(56, (y1 - y0 - 12) / 2));
        ClientDraw.panel(g, left + 8, y0, modelW, y1 - y0);
        ClientDraw.player(g, left + 8 + modelW / 2, y1 - 8, scale, mouseX, mouseY, null, null);

        int x = left + modelW + 16;
        int w = left + panelW - 8 - x;
        List<Fila> f = new ArrayList<>();

        Profession prof = Professions.get(ClientCache.profession);
        f.add(Fila.de(Component.literal(prof != null ? prof.name : ClientCache.profession)
                .withStyle(s -> s.withColor(0xFFD27F).withBold(true)).getVisualOrderText()));

        List<String> ids = new ArrayList<>();
        if (prof != null) ids.addAll(prof.freeTraits);
        ids.addAll(ClientCache.traits);
        MutableComponent traits = Component.literal("Rasgos: ").withStyle(ChatFormatting.GRAY);
        boolean first = true;
        for (String id : ids) {
            Trait t = Traits.get(id);
            if (t == null) continue;
            if (!first) traits.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            traits.append(Component.literal(t.name).withStyle(t.isPositive() ? ChatFormatting.AQUA : ChatFormatting.RED));
            first = false;
        }
        if (first) traits.append(Component.literal("ninguno").withStyle(ChatFormatting.DARK_GRAY));
        partir(f, traits, w);

        String read = Books.summary(ClientCache.books);
        if (!read.isEmpty()) partir(f, Component.literal("Libros: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(read).withStyle(ChatFormatting.YELLOW)), w);

        if (!ClientCache.magazines.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (String id : ClientCache.magazines) {
                var m = com.imcraft.profesiones.data.Magazines.get(id);
                if (m != null) names.add(m.name());
            }
            partir(f, Component.literal("Recetas: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(String.join(", ", names)).withStyle(ChatFormatting.LIGHT_PURPLE)), w);
        }

        Outfit set = OutfitHelper.fullSet(this.minecraft.player);
        if (set != null && !set.bonusText.isEmpty()) partir(f, Component.literal("Ropa: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(set.name + " completo").withStyle(ChatFormatting.GREEN)), w);

        pesoYCarga(f);

        titulo(f, "Estadísticas");
        List<StatLines.Line> lines = StatLines.of(PlayerData.stats(this.minecraft.player));
        if (lines.isEmpty()) f.add(Fila.de(Component.literal("Sin bonificaciones").withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText()));
        for (StatLines.Line l : lines) {
            int color = l.good() ? ClientDraw.GREEN : ClientDraw.RED;
            f.add(new Fila(Component.literal(l.label()).getVisualOrderText(),
                    l.value().isEmpty() ? (l.good() ? "✔" : "✘") : l.value(), color, false));
        }
        lista(g, f, x, y0, w, y1 - y0);
    }

    private void pesoYCarga(List<Fila> f) {
        int pr = ClientCache.pesoRango;
        if (pr >= 0 && pr < Peso.RANGOS.length) {
            ChatFormatting pc = pr == Peso.NORMAL ? ChatFormatting.GREEN
                    : pr == Peso.DESNUTRIDO || pr == Peso.OBESO ? ChatFormatting.RED : ChatFormatting.GOLD;
            String flecha = ClientCache.pesoTendencia > 0 ? " ↑" : ClientCache.pesoTendencia < 0 ? " ↓" : "";
            f.add(new Fila(Component.literal("Peso: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(Peso.RANGOS[pr] + flecha).withStyle(pc)).getVisualOrderText(), "", 0, true));
        }
        int cn = ClientCache.cargaNivel;
        if (cn >= 0 && cn < Carga.NIVELES.length) {
            ChatFormatting cc = cn == 0 ? ChatFormatting.GREEN : cn == 1 ? ChatFormatting.YELLOW : cn == 2 ? ChatFormatting.GOLD : ChatFormatting.RED;
            f.add(Fila.de(Component.literal("Carga: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(String.format(Locale.ROOT, "%.1f / %.0f kg", ClientCache.cargaKg, ClientCache.cargaLimite))
                            .withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" (" + Carga.NIVELES[cn] + ")").withStyle(cc)).getVisualOrderText()));
        }
    }

    // ------------------------------------------------------------------ Habilidades

    private List<Component> habilidades(GuiGraphics g, int y0, int y1, int mouseX, int mouseY) {
        int x = left + 12;
        int w = panelW - 24;
        int colW = (w - 16) / 2;
        List<Skills.Skill> lista = Skills.SKILLS;
        int porCol = (lista.size() + 1) / 2;
        int rowH = Math.max(11, Math.min(16, (y1 - y0 - 14) / Math.max(1, porCol)));
        Skills.Skill bajo = null;
        for (int i = 0; i < lista.size(); i++) {
            Skills.Skill skill = lista.get(i);
            int cx = i < porCol ? x : x + colW + 16;
            int cy = y0 + (i % porCol) * rowH;
            double xp = ClientCache.skills.getOrDefault(skill.id(), 0.0);
            int lvl = ClientCache.skills.containsKey("leyenda:" + skill.id()) ? 11 : Skills.level(xp);
            ClientDraw.skillRow(g, this.font, skill.name(), lvl, Skills.progress(xp), cx, cy + (rowH - 9) / 2, colW, 1.0F,
                    mouseX, mouseY, 10);
            if (mouseX >= cx && mouseX < cx + colW && mouseY >= cy && mouseY < cy + rowH) bajo = skill;
        }
        listaContenidoH = 0;
        int py = y0 + porCol * rowH + 4;
        if (py + 10 <= y1) g.drawString(this.font, Component.literal("Pasa el ratón por una habilidad para ver cómo sube y su experiencia.")
                .withStyle(ChatFormatting.DARK_GRAY), x, py, 0xFF777777);
        return bajo == null ? null : tipHabilidad(bajo);
    }

    private List<Component> tipHabilidad(Skills.Skill sk) {
        double xp = ClientCache.skills.getOrDefault(sk.id(), 0.0);
        boolean leyenda = ClientCache.skills.containsKey("leyenda:" + sk.id());
        int lvl = Skills.level(xp);
        List<Component> tip = new ArrayList<>();
        tip.add(Component.literal(sk.name() + " — nivel " + (leyenda ? "11: Leyenda" : String.valueOf(lvl))).withStyle(ChatFormatting.GOLD));
        if (leyenda) tip.add(Component.literal("Eres la única leyenda viva de esta habilidad. Si mueres, la pierdes.")
                .withStyle(ChatFormatting.YELLOW));
        tip.add(Component.literal("Sube: " + sk.howToLevel()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Cada nivel: " + sk.perLevelText()).withStyle(ChatFormatting.GREEN));
        if (lvl < Skills.MAX_LEVEL) {
            // 5.21.0: la barrita del nivel actual es la experiencia hacia el siguiente (por eso se ve en nivel 0)
            double base = Skills.xpForLevel(lvl), sig = Skills.xpForLevel(lvl + 1);
            tip.add(Component.literal(String.format(Locale.ROOT, "Experiencia: %d / %d para el nivel %d (%d%%)",
                    Math.round(xp - base), Math.round(sig - base), lvl + 1, Math.round(Skills.progress(xp) * 100)))
                    .withStyle(ChatFormatting.GRAY));
            int vol = Skills.bookVolumeForLevel(lvl);
            boolean bookRead = ClientCache.books.contains(sk.id() + "_" + vol);
            tip.add(Component.literal("Libro Vol. " + Books.roman(vol) + ": "
                    + (bookRead ? "leído (x" + Skills.BOOK_MULTIPLIER[vol - 1] + ")" : "no leído"))
                    .withStyle(bookRead ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        }
        return tip;
    }

    // ------------------------------------------------------------------ Salud

    /** Cajas de la silueta en unidades (x, y, ancho, alto), en el orden de {@link SaludVista#CAMPOS}. */
    private static final int[][] CUERPO = {
            {4, 0, 8, 8},    // cabeza
            {4, 8, 8, 12},   // torso
            {0, 8, 4, 12},   // brazo izquierdo (a la izquierda de la pantalla)
            {12, 8, 4, 12},  // brazo derecho
            {4, 20, 4, 10},  // pierna izquierda
            {8, 20, 4, 10},  // pierna derecha
            {4, 30, 4, 2},   // pie izquierdo
            {8, 30, 4, 2}};  // pie derecho

    private static int colorVida(float frac) {
        if (frac >= 0.75F) return 0xFF4CAF50;
        if (frac >= 0.5F) return 0xFFD8C040;
        if (frac >= 0.25F) return 0xFFD27A1E;
        if (frac > 0F) return 0xFFB02A2A;
        return 0xFF3C0A0A;
    }

    private List<Component> salud(GuiGraphics g, int y0, int y1, int mouseX, int mouseY) {
        LocalPlayer p = this.minecraft.player;
        int caja = 100;
        ClientDraw.panel(g, left + 8, y0, caja, y1 - y0);
        float[][] partes = SaludVista.partes(p);
        float vidaFrac = p.getMaxHealth() > 0 ? p.getHealth() / p.getMaxHealth() : 0;

        // Silueta: 16 × 32 unidades
        int u = Math.max(2, Math.min(4, (y1 - y0 - 24) / 32));
        int sx = left + 8 + (caja - 16 * u) / 2;
        int sy = y0 + 6;
        List<Component> tip = null;
        long t = p.level().getGameTime();
        for (int i = 0; i < CUERPO.length; i++) {
            int[] c = CUERPO[i];
            int x = sx + c[0] * u, y = sy + c[1] * u, w = c[2] * u, h = c[3] * u;
            float frac = partes != null ? (partes[i][1] > 0 ? partes[i][0] / partes[i][1] : 0) : vidaFrac;
            int col = colorVida(frac);
            // parte a 0 late despacio
            if (frac <= 0F && (t / 10) % 2 == 0) col = 0xFF601414;
            g.fill(x, y, x + w, y + h, col);
            ClientDraw.outline(g, x, y, w, h, 0xFF141010);
            String venda = partes != null ? com.imcraft.profesiones.server.FirstAidCompat.curando(p, i) : null;
            if (venda != null) {
                // venda puesta: franja blanca en medio de la parte
                int fy = y + h / 2 - Math.max(1, u / 2);
                g.fill(x + 1, fy, x + w - 1, fy + Math.max(2, u), 0xE0F0F0F0);
            }
            if (partes != null) cajas[i] = new int[]{x, y, w, h};
            if (accion == com.imcraft.profesiones.network.SaludAccionPacket.VENDAR && accionDato.equals(String.valueOf(i))
                    && (t / 5) % 2 == 0) ClientDraw.outline(g, x - 1, y - 1, w + 2, h + 2, 0xFFFFFFFF);
            if (mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h) {
                ClientDraw.outline(g, x, y, w, h, 0xFFFFFFFF);
                tip = new ArrayList<>();
                if (partes != null) {
                    tip.add(Component.literal(SaludVista.NOMBRES[i]).withStyle(ChatFormatting.GOLD));
                    tip.add(Component.literal(String.format(Locale.ROOT, "Vida: %.1f / %.0f", partes[i][0] / 2F, partes[i][1] / 2F) + " ♥")
                            .withStyle(frac >= 0.5F ? ChatFormatting.GREEN : frac > 0 ? ChatFormatting.RED : ChatFormatting.DARK_RED));
                    if (frac <= 0F) tip.add(Component.literal(i < 2 ? "¡Crítico!" : "Inutilizado: necesita vendas o medicina.")
                            .withStyle(ChatFormatting.DARK_RED));
                    if (venda != null) tip.add(Component.literal("Curando con: " + venda).withStyle(ChatFormatting.AQUA));
                    else if (frac < 1F) {
                        String v = vendaEnInventario(p);
                        tip.add(v != null ? Component.literal("Clic: ponerte " + v.toLowerCase()).withStyle(ChatFormatting.GREEN)
                                : Component.literal("No traes vendas ni curitas.").withStyle(ChatFormatting.DARK_GRAY));
                    }
                } else {
                    tip.add(Component.literal("Vida general").withStyle(ChatFormatting.GOLD));
                    tip.add(Component.literal("Sin First Aid no hay vida por partes.").withStyle(ChatFormatting.GRAY));
                }
            }
        }
        int ty = sy + 32 * u + 6;
        String vidaTxt = String.format(Locale.ROOT, "%.0f / %.0f ♥", p.getHealth() / 2F, p.getMaxHealth() / 2F);
        g.drawCenteredString(this.font, vidaTxt, left + 8 + caja / 2, ty, colorVida(vidaFrac) | 0xFF000000);
        if (partes == null && ty + 12 < y1) g.drawCenteredString(this.font, Component.literal("(vida general)")
                .withStyle(ChatFormatting.DARK_GRAY), left + 8 + caja / 2, ty + 10, 0xFF777777);

        // Lista a la derecha
        int x = left + caja + 16;
        int w = left + panelW - 8 - x;
        List<Fila> f = new ArrayList<>();
        titulo(f, "Padecimientos");
        List<Padecimientos.Tipo> activos = new ArrayList<>();
        for (Padecimientos.Tipo tp : Padecimientos.TIPOS) if (ClientCache.salud(tp.id()) >= Padecimientos.LEVE) activos.add(tp);
        activos.sort((a, b) -> ClientCache.salud(b.id()) - ClientCache.salud(a.id()));
        if (activos.isEmpty()) f.add(Fila.de(Component.literal("Ninguno: estás sano.").withStyle(ChatFormatting.GREEN).getVisualOrderText()));
        for (Padecimientos.Tipo tp : activos) {
            int e = Math.min(Padecimientos.SEVERO, ClientCache.salud(tp.id()));
            ChatFormatting c = e >= 4 ? ChatFormatting.DARK_RED : e == 3 ? ChatFormatting.RED : e == 2 ? ChatFormatting.GOLD : ChatFormatting.YELLOW;
            f.add(Fila.de(Component.literal("• " + tp.nombre() + " (" + Padecimientos.etapaNombre(e) + ")").withStyle(c).getVisualOrderText()));
            String que = switch (e) {
                case Padecimientos.LEVE -> "Todavía no notas nada. Usa protección.";
                case Padecimientos.MODERADO -> "Empiezas a notarlo. Si sigues así se pone grave.";
                case Padecimientos.GRAVE -> tp.grave();
                default -> tp.severo();
            };
            partir(f, Component.literal("  " + que).withStyle(ChatFormatting.GRAY), w);
            if (ClientCache.alivios.contains(tp.id()))
                f.add(Fila.de(Component.literal("  Aliviado con medicina: sin síntomas un rato.").withStyle(ChatFormatting.GREEN).getVisualOrderText()));
            List<String> meds = new ArrayList<>();
            for (Tratamientos.Medicina m : Tratamientos.MEDICINAS) if (m.tipos().contains(tp.id())) meds.add(m.nombre());
            String trata = (e >= Padecimientos.SEVERO ? "Ya no se quita; alivia: " : "Se trata con: ")
                    + (meds.isEmpty() ? "descanso" : String.join(", ", meds)) + ".";
            partir(f, Component.literal("  " + trata).withStyle(e >= Padecimientos.SEVERO ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GREEN), w);
            // 5.21.1: si traes la medicina, un renglón para tomarla con clic
            for (var med : medicinas(p, tp.id()).entrySet()) {
                f.add(new Fila(Component.literal("  ▶ Usar: " + med.getKey()).withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                        "×" + med.getValue(), 0xFF55FFFF, false, tp.id()));
                break; // la mejor la escoge el servidor; basta un renglón
            }
        }

        titulo(f, "General");
        f.add(new Fila(Component.literal("Vida").withStyle(ChatFormatting.GRAY).getVisualOrderText(), vidaTxt, colorVida(vidaFrac), false));
        if (partes != null) {
            int heridas = 0;
            for (float[] pt : partes) if (pt[1] > 0 && pt[0] < pt[1]) heridas++;
            f.add(new Fila(Component.literal("Partes heridas").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                    heridas == 0 ? "ninguna" : String.valueOf(heridas), heridas == 0 ? ClientDraw.GREEN : ClientDraw.RED, false));
        }
        int hambre = p.getFoodData().getFoodLevel();
        f.add(new Fila(Component.literal("Hambre").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                hambre >= 16 ? "satisfecho" : hambre >= 10 ? "con hambre" : hambre >= 4 ? "hambriento" : "famélico",
                hambre >= 16 ? ClientDraw.GREEN : hambre >= 10 ? 0xFFFFFF55 : ClientDraw.RED, false));
        float[] sed = SaludVista.sed(p);
        if (sed != null) f.add(new Fila(Component.literal("Sed").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                sed[0] >= 16 ? "bien" : sed[0] >= 10 ? "con sed" : sed[0] >= 4 ? "sediento" : "deshidratado",
                sed[0] >= 16 ? ClientDraw.GREEN : sed[0] >= 10 ? 0xFFFFFF55 : ClientDraw.RED, false));
        int temp = SaludVista.temperatura(p);
        if (temp >= 0) f.add(new Fila(Component.literal("Temperatura").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                SaludVista.TEMPERATURAS[temp], temp == 2 ? ClientDraw.GREEN : temp == 1 || temp == 3 ? 0xFFFFFF55 : ClientDraw.RED, false));
        pesoYCarga(f);
        lista(g, f, x, y0, w, y1 - y0);
        return tip;
    }
}
