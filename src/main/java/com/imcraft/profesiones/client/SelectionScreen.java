package com.imcraft.profesiones.client;

import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.outfit.OutfitHelper;
import com.imcraft.profesiones.data.Profession;
import com.imcraft.profesiones.data.Professions;
import com.imcraft.profesiones.data.Rules;
import com.imcraft.profesiones.data.Trait;
import com.imcraft.profesiones.data.Traits;
import com.imcraft.profesiones.network.ChoosePacket;
import com.imcraft.profesiones.network.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import com.imcraft.profesiones.data.StatLines;
import com.imcraft.profesiones.data.Stats;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Pantalla de creación de personaje al estilo Project Zomboid:
 * profesión a la izquierda, rasgos disponibles al centro y rasgos elegidos a la derecha.
 */
public class SelectionScreen extends Screen {

    private static final int ROW_H = 12;
    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF5555;
    private static final int GOOD = 0xFF7FE8FF;
    private static final int BAD = 0xFFFF9A9A;
    private static final int GREY = 0xFF777777;
    private static final int WHITE = 0xFFFFFFFF;

    private final List<Profession> professions = Professions.list();
    private Profession profession = professions.get(0);
    private final List<String> chosen = new ArrayList<>();

    private Panel profPanel, availPanel, chosenPanel;
    private Button startButton;
    private int descY, descH;
    private boolean confirmed = false;

    // Vista previa del personaje
    private int previewX, previewY, previewW, previewH, modelH;
    private double statsScroll = 0;
    private int statsContentH = 0;
    private final Map<String, List<ItemStack>> kitCache = new HashMap<>();

    public SelectionScreen() {
        super(Component.literal("Elige tu profesión"));
    }

    // ------------------------------------------------------------ layout

    @Override
    protected void init() {
        int m = 8;
        int top = 36;
        descH = 48;
        int buttonsY = this.height - m - 20;
        descY = buttonsY - 6 - descH;
        int listH = Math.max(40, descY - 16 - top);

        previewW = Math.max(90, Math.min(130, this.width / 5));
        previewX = m;
        previewY = top;
        previewH = listH;
        modelH = Math.max(40, Math.min(110, (int) (listH * 0.55F)));

        int colW = (this.width - m * 5 - previewW) / 3;
        int x0 = m * 2 + previewW;
        profPanel = new Panel("Profesión", x0, top, colW, listH, this::professionRows);
        availPanel = new Panel("Rasgos disponibles", x0 + colW + m, top, colW, listH, this::availableRows);
        chosenPanel = new Panel("Rasgos elegidos", x0 + (colW + m) * 2, top, colW, listH, this::chosenRows);

        addRenderableWidget(Button.builder(Component.literal("Aleatorio"), b -> randomize())
                .bounds(m, buttonsY, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Limpiar"), b -> chosen.clear())
                .bounds(m + 86, buttonsY, 80, 20).build());
        startButton = addRenderableWidget(Button.builder(Component.literal("Comenzar").withStyle(ChatFormatting.BOLD), b -> confirm())
                .bounds(this.width - m - 110, buttonsY, 110, 20).build());
    }

    // ------------------------------------------------------------ filas

    private record Row(String label, String points, int labelColor, int pointsColor,
                       boolean enabled, boolean selected, String desc, Runnable onClick) {}

    private static String signed(int points) {
        return points > 0 ? "+" + points : String.valueOf(points);
    }

    private static int pointsColor(int points) {
        return points > 0 ? GREEN : points < 0 ? RED : GREY;
    }

    private List<Row> professionRows() {
        List<Row> rows = new ArrayList<>();
        for (Profession p : professions) {
            rows.add(new Row(p.name, signed(p.points), WHITE, pointsColor(p.points),
                    true, p == profession, professionDesc(p), () -> selectProfession(p)));
        }
        return rows;
    }

    private List<Row> availableRows() {
        List<Row> rows = new ArrayList<>();
        for (Trait t : Traits.sorted()) {
            if (chosen.contains(t.id) || profession.freeTraits.contains(t.id)) continue;
            boolean ok = Rules.canAdd(profession, chosen, t);
            rows.add(new Row(t.name, signed(t.points), ok ? (t.isPositive() ? GOOD : BAD) : GREY,
                    ok ? pointsColor(t.points) : GREY, ok, false,
                    t.name + ": " + t.desc + (ok ? "" : "\n(Incompatible con un rasgo que ya tienes)"),
                    () -> chosen.add(t.id)));
        }
        return rows;
    }

    private List<Row> chosenRows() {
        List<Row> rows = new ArrayList<>();
        for (String id : profession.freeTraits) {
            Trait t = Traits.get(id);
            if (t == null) continue;
            rows.add(new Row(t.name, "gratis", t.isPositive() ? GOOD : BAD, GREY, false, false,
                    t.name + ": " + t.desc + "\n(Viene con tu profesión)", () -> {}));
        }
        for (String id : chosen) {
            Trait t = Traits.get(id);
            if (t == null) continue;
            rows.add(new Row(t.name, signed(t.points), t.isPositive() ? GOOD : BAD, pointsColor(t.points),
                    true, false, t.name + ": " + t.desc + "\n(Clic para quitar)", () -> chosen.remove(id)));
        }
        return rows;
    }

    private String professionDesc(Profession p) {
        StringBuilder sb = new StringBuilder(p.name).append(": ").append(p.desc);
        if (!p.freeTraits.isEmpty()) {
            sb.append("\nRasgos incluidos: ");
            for (int i = 0; i < p.freeTraits.size(); i++) {
                Trait t = Traits.get(p.freeTraits.get(i));
                if (i > 0) sb.append(", ");
                sb.append(t != null ? t.name : p.freeTraits.get(i));
            }
        }
        var start = com.imcraft.profesiones.data.Skills.startingLevels(p.id);
        if (!start.isEmpty()) {
            sb.append("\nHabilidades: ");
            boolean firstSkill = true;
            for (var skill : com.imcraft.profesiones.data.Skills.SKILLS) {
                Integer lvl = start.get(skill.id());
                if (lvl == null) continue;
                if (!firstSkill) sb.append(", ");
                sb.append(skill.name()).append(" ").append(lvl);
                firstSkill = false;
            }
        }
        List<String> mags = new ArrayList<>();
        for (String id : KitConfig.kit(p.id).revistas) {
            var m = com.imcraft.profesiones.data.Magazines.get(id);
            if (m != null) mags.add(m.name());
        }
        if (!mags.isEmpty()) sb.append("\nYa sabe: ").append(String.join(", ", mags));
        String items = KitConfig.itemsText(p.id);
        if (!items.isEmpty()) sb.append("\nEquipo inicial: ").append(items);
        String clothes = KitConfig.outfitText(p.id);
        if (!clothes.isEmpty()) sb.append("\nRopa: ").append(clothes);
        return sb.toString();
    }

    // ------------------------------------------------------------ acciones

    private void selectProfession(Profession p) {
        profession = p;
        // Quita los rasgos que ya no son compatibles con la nueva profesión.
        List<String> old = new ArrayList<>(chosen);
        chosen.clear();
        for (String id : old) {
            Trait t = Traits.get(id);
            if (Rules.canAdd(profession, chosen, t)) chosen.add(id);
        }
    }

    private void randomize() {
        Random r = new Random();
        profession = professions.get(r.nextInt(professions.size()));
        chosen.clear();
        List<Trait> pool = new ArrayList<>(Traits.all());
        Collections.shuffle(pool, r);
        for (Trait t : pool) {
            if (r.nextFloat() > 0.3F || !Rules.canAdd(profession, chosen, t)) continue;
            List<String> test = new ArrayList<>(chosen);
            test.add(t.id);
            if (Rules.points(profession, test) >= 0) chosen.add(t.id);
        }
    }

    private void confirm() {
        if (Rules.validate(profession.id, chosen) != null) return;
        if (!com.imcraft.profesiones.data.ClientCache.spawnOptions.isEmpty()) {
            this.minecraft.setScreen(new SpawnScreen(this, profession.id, new ArrayList<>(chosen)));
            return;
        }
        confirmed = true;
        Network.sendToServer(new ChoosePacket(profession.id, new ArrayList<>(chosen), ""));
        this.minecraft.setScreen(null);
    }

    /** La pantalla de zonas confirmó por nosotros. */
    void markConfirmed() {
        confirmed = true;
    }

    @Override
    public void onClose() {
        super.onClose();
        if (!confirmed && this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.sendSystemMessage(Component.literal(
                    "Aún no eliges profesión. Usa /profesion elegir para abrir la pantalla otra vez.")
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int points = Rules.points(profession, chosen);
        startButton.active = points >= 0;

        g.drawCenteredString(this.font, Component.literal("Crea tu personaje").withStyle(ChatFormatting.BOLD),
                this.width / 2, 10, 0xFFFFD27F);

        Row hovered = null;
        for (Panel p : new Panel[]{profPanel, availPanel, chosenPanel}) {
            Row h = p.render(g, mouseX, mouseY);
            if (h != null) hovered = h;
        }

        renderPreview(g, mouseX, mouseY);

        // Caja de descripción
        int m = 8;
        g.fill(m, descY, this.width - m, descY + descH, 0xC0000000);
        outline(g, m, descY, this.width - m * 2, descH, 0xFF5A3A8A);
        String desc = hovered != null ? hovered.desc() : professionDesc(profession);
        List<FormattedCharSequence> lines = this.font.split(Component.literal(desc), this.width - m * 2 - 8);
        int maxLines = (descH - 6) / 10;
        for (int i = 0; i < lines.size() && i < maxLines; i++) {
            g.drawString(this.font, lines.get(i), m + 4, descY + 4 + i * 10, 0xFFDDDDDD);
        }

        // Puntos
        String pts = "Puntos disponibles: " + points;
        g.drawString(this.font, pts, this.width - m - 116 - this.font.width(pts), this.height - m - 14,
                points >= 0 ? GREEN : RED);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    // ------------------------------------------------------------ vista previa

    private final Map<String, ItemStack[]> outfitCache = new HashMap<>();

    private ItemStack[] outfitStacks(Profession p) {
        return outfitCache.computeIfAbsent(p.id, KitConfig::outfit);
    }

    private List<ItemStack> kitOf(Profession p) {
        return kitCache.computeIfAbsent(p.id, KitConfig::items);
    }

    /** Personaje con el equipo de la profesión + estadísticas en vivo. */
    private void renderPreview(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, "Tu personaje", previewX + 2, previewY - 11, 0xFFFFD27F);
        ClientDraw.panel(g, previewX, previewY, previewW, previewH);

        List<ItemStack> kit = kitOf(profession);
        ItemStack main = ClientDraw.pickMainHand(kit);
        ItemStack off = ClientDraw.pickOffHand(kit, main);
        int scale = Math.max(14, Math.min(48, (int) ((modelH - 8) / 2.1F)));
        ItemStack[] clothes = outfitStacks(profession);
        ClientDraw.player(g, previewX + previewW / 2, previewY + modelH, scale, mouseX, mouseY, main, off, clothes);

        // Línea separadora y estadísticas
        int sy = previewY + modelH + 3;
        g.fill(previewX + 4, sy, previewX + previewW - 4, sy + 1, 0xFF5A3A8A);
        java.util.Map<String, Double> startXp = new java.util.HashMap<>();
        com.imcraft.profesiones.data.Skills.startingLevels(profession.id).forEach((k, v) ->
                startXp.put(k, com.imcraft.profesiones.data.Skills.xpForLevel(v)));
        Stats preview = Stats.of(profession.id, chosen, ClientCache.books, startXp, 1.0, 1.0);
        Outfit outfit = OutfitHelper.fullSet(clothes);
        if (outfit != null) preview.add(outfit.mods); // empieza con su ropa completa puesta
        List<StatLines.Line> lines = StatLines.of(preview);
        float textScale = previewW < 120 ? 0.7F : 0.8F;
        int visible = previewH - modelH - 6;
        statsContentH = Math.round(lines.size() * 10 * textScale);
        statsScroll = Math.max(0, Math.min(statsScroll, Math.max(0, statsContentH - visible)));
        ClientDraw.statLines(g, this.font, lines, previewX + 4, sy + 3, previewW - 8, visible - 2, statsScroll, textScale);
    }

    // ------------------------------------------------------------ entrada

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != 0) return false;
        for (Panel p : new Panel[]{profPanel, availPanel, chosenPanel}) {
            Row row = p.rowAt(mouseX, mouseY);
            if (row != null && row.enabled()) {
                row.onClick().run();
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= previewX && mouseX < previewX + previewW && mouseY >= previewY && mouseY < previewY + previewH) {
            int visible = previewH - modelH - 6;
            statsScroll = Math.max(0, Math.min(Math.max(0, statsContentH - visible), statsScroll - delta * 16));
            return true;
        }
        for (Panel p : new Panel[]{profPanel, availPanel, chosenPanel}) {
            if (p.inside(mouseX, mouseY)) {
                p.scroll(-delta * ROW_H * 2);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    // ------------------------------------------------------------ panel con scroll

    private final class Panel {
        final String title;
        final int x, y, w, h;
        final java.util.function.Supplier<List<Row>> rows;
        double scroll = 0;

        Panel(String title, int x, int y, int w, int h, java.util.function.Supplier<List<Row>> rows) {
            this.title = title;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.rows = rows;
        }

        boolean inside(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        int maxScroll(int count) {
            return Math.max(0, count * ROW_H + 4 - h);
        }

        void scroll(double amount) {
            scroll = Math.max(0, Math.min(maxScroll(rows.get().size()), scroll + amount));
        }

        Row rowAt(double mx, double my) {
            if (!inside(mx, my)) return null;
            List<Row> list = rows.get();
            int index = (int) Math.floor((my - y - 2 + scroll) / ROW_H);
            return index >= 0 && index < list.size() ? list.get(index) : null;
        }

        /** Dibuja el panel y devuelve la fila bajo el ratón, si hay. */
        Row render(GuiGraphics g, int mx, int my) {
            List<Row> list = rows.get();
            scroll = Math.max(0, Math.min(maxScroll(list.size()), scroll));

            g.drawString(font, title, x + 2, y - 11, 0xFFFFD27F);
            g.fill(x, y, x + w, y + h, 0xB0000000);
            outline(g, x, y, w, h, 0xFF5A3A8A);

            Row hovered = inside(mx, my) ? rowAt(mx, my) : null;
            g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
            for (int i = 0; i < list.size(); i++) {
                Row row = list.get(i);
                int ry = y + 2 + i * ROW_H - (int) scroll;
                if (ry + ROW_H < y || ry > y + h) continue;
                if (row.selected()) {
                    g.fill(x + 1, ry, x + w - 1, ry + ROW_H, 0x804A2A80);
                } else if (row == hovered && row.enabled()) {
                    g.fill(x + 1, ry, x + w - 1, ry + ROW_H, 0x40FFFFFF);
                }
                g.drawString(font, row.label(), x + 4, ry + 2, row.labelColor());
                int pw = font.width(row.points());
                g.drawString(font, row.points(), x + w - pw - 5, ry + 2, row.pointsColor());
            }
            g.disableScissor();

            // Barra de scroll
            int max = maxScroll(list.size());
            if (max > 0) {
                int barH = Math.max(10, h * h / (list.size() * ROW_H + 4));
                int barY = y + (int) ((h - barH) * (scroll / max));
                g.fill(x + w - 3, barY, x + w - 1, barY + barH, 0xFF8A6AC0);
            }
            return hovered;
        }
    }
}
