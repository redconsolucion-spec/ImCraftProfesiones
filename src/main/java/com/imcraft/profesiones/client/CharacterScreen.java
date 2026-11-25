package com.imcraft.profesiones.client;

import com.imcraft.profesiones.data.Books;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Profession;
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
        panelW = Math.min(360, this.width - 20);
        panelH = Math.min(230, this.height - 20);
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

        y += 4;
        g.drawString(this.font, "Estadísticas", x, y, ClientDraw.GOLD);
        y += 12;
        statsY = y;
        statsH = top + panelH - 32 - y;
        List<StatLines.Line> lines = StatLines.of(ClientCache.stats);
        statsContentH = lines.size() * 10;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, statsContentH - statsH)));
        ClientDraw.statLines(g, this.font, lines, x, statsY, w, statsH, scroll, 1.0F);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(Math.max(0, statsContentH - statsH), scroll - delta * 20));
        return true;
    }
}
