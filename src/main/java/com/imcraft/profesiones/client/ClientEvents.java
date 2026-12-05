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

    /** Codicia (4.21.6): la única línea visible de un temperamento, con la tecla que tenga configurada. */
    @SubscribeEvent
    public static void onTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        if (!com.imcraft.profesiones.server.Temperamentos.codiciaViva(e.getItemStack())) return;
        String tecla = KeyBindings.HABILIDAD.getTranslatedKeyMessage().getString();
        e.getToolTip().add(Math.min(1, e.getToolTip().size()), Component.literal("Habilidad (" + tecla
                + "): Generosidad. Te sana a costa de su propia vida.").withStyle(ChatFormatting.GOLD));
    }

    /** 5.13.2: cuánto pesa cada cosa (las mochilas, con lo de adentro). */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOW)
    public static void onTooltipPeso(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        if (e.getEntity() == null || !com.imcraft.profesiones.server.Carga.activa() || e.getItemStack().isEmpty()) return;
        net.minecraft.world.item.ItemStack st = e.getItemStack();
        double kg = com.imcraft.profesiones.server.Carga.kg(st);
        String txt = st.getCount() > 1 && !(st.getItem() instanceof com.imcraft.profesiones.mochila.MochilaItem)
                ? String.format(java.util.Locale.ROOT, "Peso: %.2f kg (%.2f c/u)", kg, kg / st.getCount())
                : String.format(java.util.Locale.ROOT, "Peso: %.2f kg", kg);
        if (st.getItem() instanceof com.imcraft.profesiones.mochila.MochilaItem && !com.imcraft.profesiones.mochila.MochilaItem.rota(st))
            txt += String.format(java.util.Locale.ROOT, " (en la mano: %.2f)", com.imcraft.profesiones.server.Carga.enMano(st)); // 5.19.2
        e.getToolTip().add(Component.literal(txt).withStyle(ChatFormatting.DARK_GRAY));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        while (KeyBindings.OPEN_CHARACTER.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new CharacterScreen());
            }
        }

        while (KeyBindings.MOCHILA.consumeClick()) {
            if (mc.player != null && mc.screen == null)
                com.imcraft.profesiones.network.Network.sendToServer(new com.imcraft.profesiones.network.MochilaPacket(
                        com.imcraft.profesiones.mochila.MochilaEventos.ABRIR));
        }
        while (KeyBindings.BEBER.consumeClick()) {
            if (mc.player != null && mc.screen == null)
                com.imcraft.profesiones.network.Network.sendToServer(new com.imcraft.profesiones.network.MochilaPacket(
                        com.imcraft.profesiones.mochila.MochilaEventos.BEBER));
        }
        for (Object[] k : new Object[][]{{KeyBindings.RAPIDO, com.imcraft.profesiones.mochila.MochilaEventos.RAPIDO},
                {KeyBindings.PORTAARMA, com.imcraft.profesiones.mochila.MochilaEventos.ARMA},
                {KeyBindings.LINTERNA, com.imcraft.profesiones.mochila.MochilaEventos.LINTERNA}}) {
            while (((net.minecraft.client.KeyMapping) k[0]).consumeClick()) {
                if (mc.player != null && mc.screen == null)
                    com.imcraft.profesiones.network.Network.sendToServer(new com.imcraft.profesiones.network.MochilaPacket((byte) k[1]));
            }
        }
        while (KeyBindings.HABILIDAD.consumeClick()) {
            if (mc.player != null && mc.screen == null)
                com.imcraft.profesiones.network.Network.sendToServer(new com.imcraft.profesiones.network.HabilidadPacket());
        }

        if (ClientCache.death != null && mc.player != null && mc.player.isAlive()
                && !(mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen)) {
            ClientCache.death = null;
        }
        if (!ClientCache.pendingOpen) return;
        // Espera a que el jugador esté en el mundo y no haya otra pantalla abierta.
        if (mc.player != null && mc.level != null && mc.screen == null) {
            ClientCache.pendingOpen = false;
            mc.setScreen(new SelectionScreen());
        }
    }

    /** "Así es como moriste": días sobrevividos, zombies eliminados y causa, sobre la pantalla de muerte. */
    @SubscribeEvent
    public static void onDeathScreen(ScreenEvent.Render.Post event) {
        var info = ClientCache.death;
        if (info == null || !(event.getScreen() instanceof net.minecraft.client.gui.screens.DeathScreen screen)) return;
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Así es como moriste").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        lines.add(Component.literal(info.cause).withStyle(ChatFormatting.GRAY));
        String days = info.days == 1 ? "1 día" : info.days + " días";
        String hours = info.hours == 1 ? "1 hora" : info.hours + " horas";
        lines.add(Component.literal("Sobreviviste " + days + " y " + hours).withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal("Zombies eliminados: " + info.zombies).withStyle(ChatFormatting.WHITE));
        if (!info.profession.isEmpty())
            lines.add(Component.literal("Eras " + info.profession).withStyle(ChatFormatting.GOLD));
        if (!info.salud.isEmpty()) {
            for (FormattedCharSequence l : font.split(Component.literal("Padecimientos: " + info.salud).withStyle(ChatFormatting.RED), 300)) {
                lines.add(Component.literal(toPlain(l)).withStyle(ChatFormatting.RED));
            }
        }
        int boxW = 0;
        for (Component c : lines) boxW = Math.max(boxW, font.width(c));
        boxW += 20;
        int boxH = lines.size() * 12 + 10;
        int x = screen.width / 2 - boxW / 2;
        int y = screen.height - boxH - 12;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(x, y, x + boxW, y + boxH, 0xC0100808);
        g.fill(x, y, x + boxW, y + 1, 0xFF7A1A1A);
        for (int i = 0; i < lines.size(); i++) {
            g.drawCenteredString(font, lines.get(i), screen.width / 2, y + 6 + i * 12, 0xFFFFFFFF);
        }
        g.pose().popPose();
    }

    /** Aviso de receta bloqueada dibujado dentro de la mesa de crafteo / inventario. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (System.currentTimeMillis() > ClientCache.lockUntil) return;
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        // 5.19.1: también la mesa de herrería y cualquier otra ventana (mesas de TaCZ), sin la X
        int resultado = screen.getMenu() instanceof CraftingMenu || screen.getMenu() instanceof InventoryMenu ? 0
                : screen.getMenu() instanceof net.minecraft.world.inventory.SmithingMenu sm ? sm.getResultSlot() : -1;
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        int guiW = screen.getXSize();

        g.pose().pushPose();
        g.pose().translate(0, 0, 500);

        // X roja sobre la casilla del resultado
        if (resultado >= 0 && resultado < screen.getMenu().slots.size()) {
            Slot result = screen.getMenu().getSlot(resultado);
            int sx = left + result.x;
            int sy = top + result.y;
            g.fill(sx, sy, sx + 16, sy + 16, 0x90AA0000);
            g.drawCenteredString(font, "✘", sx + 8, sy + 4, 0xFFFF5555);
        }

        // Recuadro con el texto, arriba de la ventana (o abajo si no cabe)
        int boxW = Math.max(guiW, 240);
        List<FormattedCharSequence> lines = new ArrayList<>();
        boolean impedido = !ClientCache.lockEncabezado.isEmpty();
        lines.addAll(font.split(Component.literal((impedido ? ClientCache.lockEncabezado : "No sabes fabricar: ") + ClientCache.lockName)
                .withStyle(ChatFormatting.GOLD), boxW - 12));
        lines.addAll(font.split(Component.literal(impedido ? ClientCache.lockRequirement
                        : "Necesitas " + ClientCache.lockRequirement + ".")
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

    private static String toPlain(FormattedCharSequence seq) {
        StringBuilder sb = new StringBuilder();
        seq.accept((i, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
        });
        return sb.toString();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCache.reset();
    }

    private ClientEvents() {}
}
