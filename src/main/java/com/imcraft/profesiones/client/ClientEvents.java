package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        while (KeyBindings.OPEN_CHARACTER.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new CharacterScreen());
            }
        }

        if (!ClientCache.pendingOpen) return;
        // Espera a que el jugador esté en el mundo y no haya otra pantalla abierta.
        if (mc.player != null && mc.level != null && mc.screen == null) {
            ClientCache.pendingOpen = false;
            mc.setScreen(new SelectionScreen());
        }
    }

    /** Aviso de receta bloqueada dibujado dentro de la mesa de crafteo / inventario. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (System.currentTimeMillis() > ClientCache.lockUntil) return;
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        if (!(screen.getMenu() instanceof CraftingMenu) && !(screen.getMenu() instanceof InventoryMenu)) return;
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        int guiW = screen.getXSize();

        g.pose().pushPose();
        g.pose().translate(0, 0, 500);

        // X roja sobre la casilla del resultado
        if (!screen.getMenu().slots.isEmpty()) {
            Slot result = screen.getMenu().getSlot(0);
            int sx = left + result.x;
            int sy = top + result.y;
            g.fill(sx, sy, sx + 16, sy + 16, 0x90AA0000);
            g.drawCenteredString(font, "✘", sx + 8, sy + 4, 0xFFFF5555);
        }

        // Recuadro con el texto, arriba de la ventana (o abajo si no cabe)
        int boxW = Math.max(guiW, 240);
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.addAll(font.split(Component.literal("No sabes fabricar: " + ClientCache.lockName)
                .withStyle(ChatFormatting.GOLD), boxW - 12));
        lines.addAll(font.split(Component.literal("Necesitas " + ClientCache.lockRequirement + ".")
                .withStyle(ChatFormatting.WHITE), boxW - 12));
        int boxH = lines.size() * 10 + 8;
        int bx = left + guiW / 2 - boxW / 2;
        int by = top - boxH - 4;
        if (by < 2) by = top + screen.getYSize() + 4;
        g.fill(bx, by, bx + boxW, by + boxH, 0xF0151515);
        g.fill(bx, by, bx + boxW, by + 1, 0xFFAA3333);
        g.fill(bx, by + boxH - 1, bx + boxW, by + boxH, 0xFFAA3333);
        g.fill(bx, by, bx + 1, by + boxH, 0xFFAA3333);
        g.fill(bx + boxW - 1, by, bx + boxW, by + boxH, 0xFFAA3333);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), bx + 6, by + 5 + i * 10, 0xFFFFFFFF);
        }
        g.pose().popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCache.reset();
    }

    private ClientEvents() {}
}
