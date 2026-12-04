package com.imcraft.profesiones.client;

import com.imcraft.profesiones.data.Books;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.outfit.OutfitHelper;
import com.imcraft.profesiones.server.PlayerData;
import com.imcraft.profesiones.data.Profession;
import com.imcraft.profesiones.data.Skills;
import com.imcraft.profesiones.data.Professions;
import com.imcraft.profesiones.data.StatLines;
import com.imcraft.profesiones.data.Trait;
import com.imcraft.profesiones.data.Traits;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Pantalla "Mi personaje" (tecla K): modelo, profesión, rasgos y estadísticas. */
public class CharacterScreen extends Screen {

    private int left, top, panelW, panelH;
    private double scroll = 0;
    private int statsY, statsH, statsContentH;

    public CharacterScreen() {
        super(Component.literal("Mi personaje"));
    }

    @Override
    protected void init() {
        panelW = Math.min(470, this.width - 20);
        panelH = Math.min(250, this.height - 20);
        left = (this.width - panelW) / 2;
        top = (this.height - panelH) / 2;

        if (ClientCache.chosen) {
            addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                    .bounds(left + panelW / 2 - 40, top + panelH - 26, 80, 20).build());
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

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Skills.Skill hoveredSkill = null;
        this.renderBackground(g);
        ClientDraw.panel(g, left, top, panelW, panelH);
        g.drawCenteredString(this.font, Component.literal("Mi personaje").withStyle(ChatFormatting.BOLD),
                left + panelW / 2, top + 7, ClientDraw.GOLD);

        // Modelo
        int modelW = 100;
        int modelBottom = top + panelH - 34;
        int scale = Math.max(20, Math.min(60, (modelBottom - top - 24) / 2));
        ClientDraw.panel(g, left + 8, top + 20, modelW, modelBottom - top - 20);
        ClientDraw.player(g, left + 8 + modelW / 2, modelBottom - 8, scale, mouseX, mouseY, null, null);

        int x = left + modelW + 16;
        int w = left + panelW - 8 - x;
        int y = top + 22;

        if (!ClientCache.chosen) {
            for (FormattedCharSequence line : this.font.split(Component.literal(
                    "Todavía no has elegido tu profesión ni tus rasgos."), w)) {
                g.drawString(this.font, line, x, y, 0xFFFFFF55);
                y += 10;
            }
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }

        Profession prof = Professions.get(ClientCache.profession);
        g.drawString(this.font, Component.literal(prof != null ? prof.name : ClientCache.profession)
                .withStyle(ChatFormatting.BOLD), x, y, ClientDraw.GOLD);
        y += 12;

        // Rasgos en una línea con colores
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
        for (FormattedCharSequence line : this.font.split(traits, w)) {
            g.drawString(this.font, line, x, y, 0xFFFFFFFF);
            y += 10;
        }

        String read = Books.summary(ClientCache.books);
        if (!read.isEmpty()) {
            MutableComponent books = Component.literal("Libros: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(read).withStyle(ChatFormatting.YELLOW));
            for (FormattedCharSequence line : this.font.split(books, w)) {
                g.drawString(this.font, line, x, y, 0xFFFFFFFF);
                y += 10;
            }
        }

        if (!ClientCache.magazines.isEmpty()) {
            List<String> names = new java.util.ArrayList<>();
            for (String id : ClientCache.magazines) {
                var m = com.imcraft.profesiones.data.Magazines.get(id);
                if (m != null) names.add(m.name());
            }
            MutableComponent mags = Component.literal("Recetas: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(String.join(", ", names)).withStyle(ChatFormatting.LIGHT_PURPLE));
            for (FormattedCharSequence line : this.font.split(mags, w)) {
                g.drawString(this.font, line, x, y, 0xFFFFFFFF);
                y += 10;
            }
        }

        Outfit set = OutfitHelper.fullSet(this.minecraft.player);
        if (set != null && !set.bonusText.isEmpty()) {
            MutableComponent outfitLine = Component.literal("Ropa: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(set.name + " completo").withStyle(ChatFormatting.GREEN));
            for (FormattedCharSequence line : this.font.split(outfitLine, w)) {
                g.drawString(this.font, line, x, y, 0xFFFFFFFF);
                y += 10;
            }
        }

        MutableComponent salud = Component.literal("Salud: ").withStyle(ChatFormatting.GRAY);
        boolean enfermo = false;
        for (var t : com.imcraft.profesiones.data.Padecimientos.TIPOS) {
            int e = ClientCache.salud(t.id());
            if (e < com.imcraft.profesiones.data.Padecimientos.LEVE) continue;
            if (enfermo) salud.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            ChatFormatting c = e >= 4 ? ChatFormatting.DARK_RED : e == 3 ? ChatFormatting.RED : e == 2 ? ChatFormatting.GOLD : ChatFormatting.YELLOW;
            salud.append(Component.literal(t.nombre() + " (" + com.imcraft.profesiones.data.Padecimientos.etapaNombre(e) + ")").withStyle(c));
            enfermo = true;
        }
        if (!enfermo) salud.append(Component.literal("sano").withStyle(ChatFormatting.GREEN));
        for (FormattedCharSequence line : this.font.split(salud, w)) {
            g.drawString(this.font, line, x, y, 0xFFFFFFFF);
            y += 10;
        }
        int pr = ClientCache.pesoRango;
        if (pr >= 0 && pr < com.imcraft.profesiones.server.Peso.RANGOS.length) {
            ChatFormatting pc = pr == com.imcraft.profesiones.server.Peso.NORMAL ? ChatFormatting.GREEN
                    : pr == com.imcraft.profesiones.server.Peso.DESNUTRIDO || pr == com.imcraft.profesiones.server.Peso.OBESO ? ChatFormatting.RED : ChatFormatting.GOLD;
            String flecha = ClientCache.pesoTendencia > 0 ? " ↑" : ClientCache.pesoTendencia < 0 ? " ↓" : "";
            // 5.11: ícono de peso (pesa) antes del texto
            g.blit(new net.minecraft.resources.ResourceLocation(com.imcraft.profesiones.ImcraftProfesiones.MODID, "textures/gui/peso.png"),
                    x, y - 1, 9, 9, 0, 0, 16, 16, 16, 16);
            g.drawString(this.font, Component.literal("Peso: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(com.imcraft.profesiones.server.Peso.RANGOS[pr] + flecha).withStyle(pc)), x + 11, y, 0xFFFFFFFF);
            y += 10;
        }
        int cn = ClientCache.cargaNivel;
        if (cn >= 0 && cn < com.imcraft.profesiones.server.Carga.NIVELES.length) {
            // 5.13.2: lo que cargas
            ChatFormatting cc = cn == 0 ? ChatFormatting.GREEN : cn == 1 ? ChatFormatting.YELLOW : cn == 2 ? ChatFormatting.GOLD : ChatFormatting.RED;
            g.drawString(this.font, Component.literal("Carga: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(String.format(java.util.Locale.ROOT, "%.1f / %.0f kg", ClientCache.cargaKg, ClientCache.cargaLimite))
                            .withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" (" + com.imcraft.profesiones.server.Carga.NIVELES[cn] + ")").withStyle(cc)), x + 11, y, 0xFFFFFFFF);
            y += 10;
        }

        y += 4;
        int colW = (w - 8) / 2;
        int statsX = x + colW + 8;

        // Habilidades (izquierda)
        g.drawString(this.font, "Habilidades", x, y, ClientDraw.GOLD);
        int sy = y + 12;
        int bottom = top + panelH - 32;
        float skillScale = (bottom - sy) < Skills.SKILLS.size() * 11 ? 0.8F : 1.0F;
        int rowH = Math.round(11 * skillScale);
        for (Skills.Skill skill : Skills.SKILLS) {
            double xp = ClientCache.skills.getOrDefault(skill.id(), 0.0);
            int lvl = ClientCache.skills.containsKey("leyenda:" + skill.id()) ? 11 : Skills.level(xp);
            ClientDraw.skillRow(g, this.font, skill.name(), lvl, Skills.progress(xp), x, sy, colW, skillScale,
                    mouseX, mouseY, rowH);
            if (mouseX >= x && mouseX < x + colW && mouseY >= sy && mouseY < sy + rowH) {
                hoveredSkill = skill;
            }
            sy += rowH;
        }

        // Estadísticas (derecha)
        g.drawString(this.font, "Estadísticas", statsX, y, ClientDraw.GOLD);
        statsY = y + 12;
        statsH = bottom - statsY;
        List<StatLines.Line> lines = StatLines.of(PlayerData.stats(this.minecraft.player));
        statsContentH = lines.size() * 10;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, statsContentH - statsH)));
        ClientDraw.statLines(g, this.font, lines, statsX, statsY, colW, statsH, scroll, 1.0F);

        if (hoveredSkill != null) {
            double xp = ClientCache.skills.getOrDefault(hoveredSkill.id(), 0.0);
            boolean leyenda = ClientCache.skills.containsKey("leyenda:" + hoveredSkill.id());
            int lvl = Skills.level(xp);
            List<Component> tip = new java.util.ArrayList<>();
            tip.add(Component.literal(hoveredSkill.name() + " — nivel " + (leyenda ? "11: Leyenda" : String.valueOf(lvl)))
                    .withStyle(ChatFormatting.GOLD));
            if (leyenda) tip.add(Component.literal("Eres la única leyenda viva de esta habilidad. Si mueres, la pierdes.")
                    .withStyle(ChatFormatting.YELLOW));
            tip.add(Component.literal("Sube: " + hoveredSkill.howToLevel()).withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal("Cada nivel: " + hoveredSkill.perLevelText()).withStyle(ChatFormatting.GREEN));
            if (lvl < Skills.MAX_LEVEL) {
                tip.add(Component.literal("Progreso: " + Math.round(Skills.progress(xp) * 100) + "%").withStyle(ChatFormatting.GRAY));
                int vol = Skills.bookVolumeForLevel(lvl);
                boolean bookRead = ClientCache.books.contains(hoveredSkill.id() + "_" + vol);
                tip.add(Component.literal("Libro Vol. " + com.imcraft.profesiones.data.Books.roman(vol) + ": "
                        + (bookRead ? "leído (x" + Skills.BOOK_MULTIPLIER[vol - 1] + ")" : "no leído"))
                        .withStyle(bookRead ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
            }
            g.renderComponentTooltip(this.font, tip, mouseX, mouseY);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(Math.max(0, statsContentH - statsH), scroll - delta * 20));
        return true;
    }
}
