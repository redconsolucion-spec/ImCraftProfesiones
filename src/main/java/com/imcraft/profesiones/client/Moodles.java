package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Padecimientos;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Moodles como en Project Zomboid: un ícono por padecimiento a la derecha de la pantalla, con el fondo del color de
 * la etapa (amarillo leve, naranja moderado, rojo grave, casi negro con orilla roja severo). Con el inventario o
 * "Mi personaje" abiertos, al pasar el mouse dice qué es y qué hace.
 */
public final class Moodles {

    private static final int[] FONDO = {0xE0C8B432, 0xE0D27A1E, 0xE0B02A2A, 0xF03C0A0A};
    private static final int TAM = 20, SEP = 24;

    private static ResourceLocation icono(String id) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "textures/gui/moodles/" + id + ".png");
    }

    private static List<Padecimientos.Tipo> activos() {
        List<Padecimientos.Tipo> out = new ArrayList<>();
        for (Padecimientos.Tipo t : Padecimientos.TIPOS) if (ClientCache.salud(t.id()) >= Padecimientos.LEVE) out.add(t);
        // los peores arriba
        out.sort((a, b) -> ClientCache.salud(b.id()) - ClientCache.salud(a.id()));
        return out;
    }

    private static int y0(int alto, int n) {
        return Math.max(20, alto / 2 - n * SEP / 2);
    }

    /** Dibuja la columna; devuelve el tipo bajo el mouse (o null). */
    private static Padecimientos.Tipo dibujar(GuiGraphics g, int ancho, int alto, int mx, int my) {
        List<Padecimientos.Tipo> lista = activos();
        if (lista.isEmpty()) return null;
        Minecraft mc = Minecraft.getInstance();
        int x = ancho - TAM - 4;
        int y = y0(alto, lista.size());
        Padecimientos.Tipo bajo = null;
        long t = mc.level != null ? mc.level.getGameTime() : 0;
        for (Padecimientos.Tipo tipo : lista) {
            int e = Math.min(4, ClientCache.salud(tipo.id()));
            int fondo = FONDO[e - 1];
            // el severo late despacio
            if (e == Padecimientos.SEVERO && (t / 10) % 4 == 0) fondo = 0xF0601414;
            g.fill(x, y, x + TAM, y + TAM, fondo);
            int borde = e == Padecimientos.SEVERO ? 0xFFFF3C3C : 0xFF141010;
            g.fill(x, y, x + TAM, y + 1, borde);
            g.fill(x, y + TAM - 1, x + TAM, y + TAM, borde);
            g.fill(x, y, x + 1, y + TAM, borde);
            g.fill(x + TAM - 1, y, x + TAM, y + TAM, borde);
            g.blit(icono(tipo.id()), x + 2, y + 2, 0, 0, 16, 16, 16, 16);
            if (ClientCache.alivios.contains(tipo.id())) {
                // cruz verde: aliviado con medicina
                g.fill(x + TAM - 7, y + TAM - 5, x + TAM - 2, y + TAM - 4, 0xFF3CDC50);
                g.fill(x + TAM - 5, y + TAM - 7, x + TAM - 4, y + TAM - 2, 0xFF3CDC50);
            }
            if (mx >= x && mx < x + TAM && my >= y && my < y + TAM) bajo = tipo;
            y += SEP;
        }
        return bajo;
    }

    @Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registro {
        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("moodles", (gui, g, partialTick, width, height) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;
                if (!KitConfig.settings().mostrar_moodles) return;
                dibujar(g, width, height, -1, -1);
            });
        }

        private Registro() {}
    }

    /** Con el inventario o "Mi personaje" abiertos: la columna encima de la ventana y la explicación al pasar el mouse. */
    @Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT)
    public static final class EnPantalla {
        @SubscribeEvent
        public static void onRender(ScreenEvent.Render.Post event) {
            if (!(event.getScreen() instanceof InventoryScreen) && !(event.getScreen() instanceof CharacterScreen)) return;
            if (!KitConfig.settings().mostrar_moodles) return;
            GuiGraphics g = event.getGuiGraphics();
            var sc = event.getScreen();
            g.pose().pushPose();
            g.pose().translate(0, 0, 450);
            Padecimientos.Tipo bajo = dibujar(g, sc.width, sc.height, event.getMouseX(), event.getMouseY());
            g.pose().popPose();
            if (bajo == null) return;
            int e = ClientCache.salud(bajo.id());
            Minecraft mc = Minecraft.getInstance();
            List<FormattedCharSequence> lineas = new ArrayList<>();
            ChatFormatting c = e >= 4 ? ChatFormatting.DARK_RED : e == 3 ? ChatFormatting.RED : e == 2 ? ChatFormatting.GOLD : ChatFormatting.YELLOW;
            lineas.add(Component.literal(bajo.nombre() + " (" + Padecimientos.etapaNombre(e) + ")").withStyle(c).getVisualOrderText());
            String que = switch (e) {
                case Padecimientos.LEVE -> "Leve: todavía no notas nada. Usa protección.";
                case Padecimientos.MODERADO -> "Moderado: empiezas a notarlo. Si sigues así se pone grave.";
                case Padecimientos.GRAVE -> bajo.grave();
                default -> bajo.severo();
            };
            lineas.addAll(mc.font.split(Component.literal(que).withStyle(ChatFormatting.GRAY), 200));
            if (ClientCache.alivios.contains(bajo.id())) {
                lineas.add(Component.literal("Aliviado con medicina: sin síntomas un rato.").withStyle(ChatFormatting.GREEN).getVisualOrderText());
            }
            lineas.add(Component.literal(e >= Padecimientos.SEVERO ? "Ya no se quita (la medicina solo alivia)."
                            : "Baja con el tiempo si no te expones, o con medicina.")
                    .withStyle(e >= Padecimientos.SEVERO ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GREEN).getVisualOrderText());
            g.pose().pushPose();
            g.pose().translate(0, 0, 500);
            g.renderTooltip(mc.font, lineas, event.getMouseX() - 220, event.getMouseY());
            g.pose().popPose();
        }

        private EnPantalla() {}
    }

    private Moodles() {}
}
