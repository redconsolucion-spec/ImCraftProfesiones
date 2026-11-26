package com.imcraft.profesiones.client;

import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.network.ChoosePacket;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.OpenScreenPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** "¿Dónde empiezas?": se abre después de elegir profesión y rasgos. */
public class SpawnScreen extends Screen {

    private static final int ROW_H = 30;
    private static final int ROW_W = 400;

    private final SelectionScreen parent;
    private final String profession;
    private final List<String> traits;
    private final List<OpenScreenPacket.SpawnOption> options;
    private int top;

    public SpawnScreen(SelectionScreen parent, String profession, List<String> traits) {
        super(Component.literal("¿Dónde empiezas?"));
        this.parent = parent;
        this.profession = profession;
        this.traits = traits;
        this.options = new ArrayList<>(ClientCache.spawnOptions);
    }

    @Override
    protected void init() {
        int x = (this.width - ROW_W) / 2;
        int total = options.size() * ROW_H;
        top = Math.max(40, (this.height - total) / 2 - 10);
        for (int i = 0; i < options.size(); i++) {
            OpenScreenPacket.SpawnOption o = options.get(i);
            Component label = Component.literal(o.title()).withStyle(ChatFormatting.BOLD);
            addRenderableWidget(Button.builder(label, b -> pick(o.id()))
                    .bounds(x, top + i * ROW_H, 150, 20).build());
        }
        int bottom = this.height - 28;
        addRenderableWidget(Button.builder(Component.literal("Volver"), b -> this.minecraft.setScreen(parent))
                .bounds(this.width / 2 - 155, bottom, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Empezar aquí"), b -> pick(""))
                .bounds(this.width / 2 + 5, bottom, 150, 20).build());
    }

    private void pick(String id) {
        parent.markConfirmed();
        Network.sendToServer(new ChoosePacket(profession, traits, id));
        this.minecraft.setScreen(null);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, Component.literal("¿Dónde empiezas?").withStyle(ChatFormatting.BOLD),
                this.width / 2, top - 26, 0xFFFFD27F);
        int x = (this.width - ROW_W) / 2;
        for (int i = 0; i < options.size(); i++) {
            OpenScreenPacket.SpawnOption o = options.get(i);
            int y = top + i * ROW_H;
            g.fill(x - 4, y - 3, x + ROW_W + 4, y + 23, 0x90000000);
            g.drawString(this.font, o.description(), x + 156, y + 2, 0xFFCFCFCF, false);
            if (o.players() >= 0) {
                String who = o.players() == 1 ? "1 jugador" : o.players() + " jugadores";
                g.drawString(this.font, who, x + 156, y + 12, o.players() > 0 ? 0xFF7FD27F : 0xFF8A8A8A, false);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
