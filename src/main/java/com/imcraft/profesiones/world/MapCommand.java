package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** /imcraft mapa (OP): tamaño del mapa cerrado, ciudades y estructuras. Al entrar, un resumen solo para OPs. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class MapCommand {

    public static int run(CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld();
        WorldMap.Data d = WorldMap.data(level);
        if (!d.computed) {
            src.sendFailure(Component.literal("El mapa todavía no se calcula."));
            return 0;
        }
        if (d.half <= 0) {
            src.sendSuccess(() -> Component.literal("Mapa abierto (mapa_modo = apagado): sin borde ni cerco."), false);
            return 1;
        }
        int side = 2 * d.half + 1;
        src.sendSuccess(() -> Component.literal("Mapa cerrado: " + fmt(side) + " × " + fmt(side) + " bloques").withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> Component.literal("Centro: " + d.cx + ", " + d.cz + ". Cerco a " + fmt(d.half) + " bloques del centro"
                + (d.reach > d.half ? " (hasta " + fmt(d.reach) + " donde rodea lagos)" : "")
                + "; borde " + WorldMap.BORDER_BEHIND + " bloques detrás."), false);
        src.sendSuccess(() -> Component.literal("Ciudades dentro: " + d.cities.size()).withStyle(ChatFormatting.YELLOW), false);
        int i = 1;
        for (WorldMap.City c : d.cities) {
            int w = c.maxX() - c.minX() + 1, h = c.maxZ() - c.minZ() + 1;
            String txt = "  " + (i++) + ". " + w + "×" + h + " bloques (" + c.chunks() + " chunks) en ";
            src.sendSuccess(() -> Component.literal(txt).append(tp(c.centerX(), c.centerZ())), false);
        }
        Map<String, int[]> count = new HashMap<>();      // {planeadas, puestas}
        for (WorldMap.Planned p : d.planned) {
            int[] c = count.computeIfAbsent(p.type(), k -> new int[2]);
            c[0]++;
            if (d.placed.contains(p.id())) c[1]++;
        }
        for (var e : count.entrySet()) {
            String name = switch (e.getKey()) {
                case "puesto" -> "Puestos del cerco";
                case "base_militar" -> "Bases militares";
                case "rancho" -> "Ranchos";
                case "pueblito" -> "Pueblitos";
                default -> e.getKey();
            };
            src.sendSuccess(() -> Component.literal(name + ": " + e.getValue()[0] + " (ya generados: " + e.getValue()[1] + ")"), false);
        }
        for (WorldMap.Planned p : d.planned) {
            if (!p.type().equals("base_militar")) continue;
            src.sendSuccess(() -> Component.literal("  Base militar en ").append(tp(p.x() + 32, p.z() + 32)), false);
        }
        return 1;
    }

    private static MutableComponent tp(int x, int z) {
        return Component.literal(x + ", " + z).setStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + x + " ~ " + z))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Clic para teletransportarte"))));
    }

    private static String fmt(int n) {
        return String.format("%,d", n);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.hasPermissions(2)) return;
        WorldMap.Data d = WorldMap.data(p.server.overworld());
        if (!d.computed || d.half <= 0) return;
        int side = 2 * d.half + 1;
        p.sendSystemMessage(Component.literal("[OP] Mapa de " + fmt(side) + " × " + fmt(side) + " bloques, " + d.cities.size()
                + " ciudades. Detalles: /imcraft mapa").withStyle(ChatFormatting.GRAY));
    }

    private MapCommand() {}
}
