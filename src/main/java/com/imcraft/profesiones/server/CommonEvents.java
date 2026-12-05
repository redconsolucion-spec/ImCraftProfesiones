package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;

/** Entrada/salida de jugadores, muerte y comandos. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class CommonEvents {

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerData.forget(player);
        // Personajes de versiones anteriores: darles los niveles iniciales de su profesión.
        if (PlayerData.hasChosen(player) && !PlayerData.root(player).contains("skills")) {
            SkillData.setStarting(player, PlayerData.profession(player));
        }
        PlayerData.applyAttributes(player);
        PlayerData.sync(player);
        if (!PlayerData.hasChosen(player)) {
            PlayerData.openScreen(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PlayerData.forget(event.getEntity());
        EffectEvents.forget(event.getEntity());
        SkillData.forget(event.getEntity());
        RecipeLock.forget(event.getEntity());
        Esmero.forget(event.getEntity()); // 5.19.3
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        PlayerData.copy(event.getOriginal(), event.getEntity());
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) {
            if (event.getOriginal() instanceof ServerPlayer old) Leyenda.alMorir(old); // por si otro mod canceló el aviso de muerte
            PlayerData.onDeath(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        EffectEvents.forget(player);
        PlayerData.applyAttributes(player);
        if (!event.isEndConquered()) {
            player.setHealth(player.getMaxHealth());
        }
        PlayerData.sync(player);
        if (!PlayerData.hasChosen(player)) {
            PlayerData.openScreen(player);
            if (!event.isEndConquered()) {
                player.sendSystemMessage(Component.literal(
                        "Si escribiste tu diario, léelo (Shift + clic derecho) para recuperar tu progreso.")
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("imcraft")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("catalogo")
                        .executes(ctx -> com.imcraft.profesiones.world.CatalogCommand.run(ctx.getSource())))
                .then(Commands.literal("mapa")
                        .executes(ctx -> com.imcraft.profesiones.world.MapCommand.run(ctx.getSource()))
                        .then(Commands.literal("cerca")
                                .executes(ctx -> com.imcraft.profesiones.world.MapCommand.near(ctx.getSource()))))
                .then(Commands.literal("limpiar")
                        .executes(ctx -> limpiar(ctx.getSource(), 6))
                        .then(Commands.argument("radio", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 16))
                                .executes(ctx -> limpiar(ctx.getSource(),
                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "radio"))))));
        event.getDispatcher().register(Commands.literal("profesion")
                .executes(ctx -> info(ctx.getSource()))
                .then(Commands.literal("elegir")
                        .executes(ctx -> choose(ctx.getSource())))
                .then(Commands.literal("salud")
                        .executes(ctx -> salud(ctx.getSource()))
                        .then(Commands.literal("poner")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("tipo", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                com.imcraft.profesiones.data.Padecimientos.TIPOS.stream().map(t -> t.id()), b))
                                        .then(Commands.argument("puntos", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 30))
                                                .executes(ctx -> ponerSalud(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException()),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "tipo"),
                                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "puntos")))
                                                .then(Commands.argument("jugadores", EntityArgument.players())
                                                        .executes(ctx -> ponerSalud(ctx.getSource(), EntityArgument.getPlayers(ctx, "jugadores"),
                                                                com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "tipo"),
                                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "puntos"))))))))
                .then(Commands.literal("temas")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.sendSystemMessage(Component.literal("Lo que sabes hacer:").withStyle(ChatFormatting.GOLD));
                            for (String s : Conocimiento.resumen(sp)) sp.sendSystemMessage(Component.literal(" · " + s));
                            return 1;
                        }))
                .then(Commands.literal("ensenar")
                        .then(Commands.argument("alumno", EntityArgument.player())
                                .then(Commands.argument("tema", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                com.imcraft.profesiones.data.Temas.get().temas.keySet().stream().filter(t -> !t.equals("basico")), b))
                                        .executes(ctx -> {
                                            ServerPlayer m = ctx.getSource().getPlayerOrException();
                                            String err = Conocimiento.ensenar(m, EntityArgument.getPlayer(ctx, "alumno"),
                                                    com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "tema"));
                                            if (err != null) {
                                                ctx.getSource().sendFailure(Component.literal(err));
                                                return 0;
                                            }
                                            return 1;
                                        }))))
                .then(Commands.literal("tema")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            ItemStack st = sp.getMainHandItem();
                            String tema = com.imcraft.profesiones.data.Temas.de(st);
                            double f = Conocimiento.falla(sp, st);
                            sp.sendSystemMessage(Component.literal(st.getHoverName().getString() + " → " + Conocimiento.nombre(tema)
                                    + (f <= 0 ? " (lo dominas)" : " (" + Math.round(f * 100) + " % de que te salga mal)")));
                            return 1;
                        }))
                .then(Commands.literal("recargar")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            String error = KitConfig.reload();
                            String errDes = com.imcraft.profesiones.data.Desguace.reload();
                            String errTem = com.imcraft.profesiones.data.Temas.reload();
                            if (errDes == null && errTem != null) errDes = errTem;
                            com.imcraft.profesiones.server.Conocimiento.reporte(ctx.getSource().getServer());
                            if (error == null && errDes != null) error = "desguace: " + errDes;
                            if (error != null) {
                                ctx.getSource().sendFailure(Component.literal("Error en imcraftprof-kits.json: " + error));
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("Kits recargados."), true);
                            return 1;
                        }))
                .then(Commands.literal("spawn")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("agregar")
                                .then(Commands.argument("zona", com.mojang.brigadier.arguments.StringArgumentType.string())
                                        .executes(ctx -> com.imcraft.profesiones.world.SpawnCommands.add(ctx.getSource(),
                                                com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "zona"), null))
                                        .then(Commands.argument("descripcion", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                                .executes(ctx -> com.imcraft.profesiones.world.SpawnCommands.add(ctx.getSource(),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "zona"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "descripcion"))))))
                        .then(Commands.literal("quitar")
                                .then(Commands.argument("zona", com.mojang.brigadier.arguments.StringArgumentType.string())
                                        .executes(ctx -> com.imcraft.profesiones.world.SpawnCommands.remove(ctx.getSource(),
                                                com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "zona")))))
                        .then(Commands.literal("lista")
                                .executes(ctx -> com.imcraft.profesiones.world.SpawnCommands.list(ctx.getSource())))
                        .then(Commands.literal("buscar")
                                .executes(ctx -> com.imcraft.profesiones.world.SpawnCommands.research(ctx.getSource()))))
                .then(Commands.literal("buscar")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("edificio", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .executes(ctx -> com.imcraft.profesiones.world.SpawnCommands.locate(ctx.getSource(),
                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "edificio")))))
                .then(Commands.literal("servicios")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> com.imcraft.profesiones.world.WorldServices.report(ctx.getSource())))
                .then(Commands.literal("exportar")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> IdExporter.export(ctx.getSource())))
                .then(Commands.literal("reiniciar")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> reset(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("jugadores", EntityArgument.players())
                                .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayers(ctx, "jugadores"))))));
    }

    private static int info(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        src.sendSuccess(() -> PlayerData.describe(p), false);
        return 1;
    }

    private static int salud(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        var msg = Component.literal("Padecimientos:").withStyle(ChatFormatting.GOLD);
        boolean alguno = false;
        for (var t : com.imcraft.profesiones.data.Padecimientos.TIPOS) {
            int e = Salud.etapa(p, t.id());
            int pts = Salud.puntos(p, t.id());
            if (e == 0 && pts == 0) continue;
            alguno = true;
            ChatFormatting c = e >= 4 ? ChatFormatting.DARK_RED : e == 3 ? ChatFormatting.RED : e == 2 ? ChatFormatting.GOLD : ChatFormatting.YELLOW;
            msg.append(Component.literal("\n  " + t.nombre() + ": " + com.imcraft.profesiones.data.Padecimientos.etapaNombre(e)
                    + " (" + pts + " pts)").withStyle(c));
        }
        if (!alguno) msg.append(Component.literal(" estás sano.").withStyle(ChatFormatting.GREEN));
        src.sendSuccess(() -> msg, false);
        return 1;
    }

    private static int ponerSalud(CommandSourceStack src, Collection<ServerPlayer> players, String tipo, int puntos) {
        if (com.imcraft.profesiones.data.Padecimientos.get(tipo) == null) {
            src.sendFailure(Component.literal("Tipo desconocido: " + tipo));
            return 0;
        }
        for (ServerPlayer p : players) Salud.fijar(p, tipo, puntos);
        src.sendSuccess(() -> Component.literal(tipo + " = " + puntos + " puntos para " + players.size() + " jugador(es)."), true);
        return players.size();
    }

    private static int choose(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (PlayerData.hasChosen(p)) {
            src.sendFailure(Component.literal("Ya elegiste profesión. Un operador puede usar /profesion reiniciar."));
            return 0;
        }
        PlayerData.openScreen(p);
        return 1;
    }

    private static int reset(CommandSourceStack src, Collection<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            PlayerData.reset(p);
            p.sendSystemMessage(Component.literal("Tu profesión fue reiniciada. Elige una nueva.").withStyle(ChatFormatting.YELLOW));
        }
        int n = players.size();
        src.sendSuccess(() -> Component.literal("Profesión reiniciada para " + n + " jugador(es)."), true);
        return n;
    }

    private CommonEvents() {}

    private static int limpiar(net.minecraft.commands.CommandSourceStack src, int radio) {
        int n = com.imcraft.profesiones.world.TreeCleaner.cleanAround(src.getLevel(), net.minecraft.core.BlockPos.containing(src.getPosition()), radio);
        src.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Árboles y restos limpiados en " + n + " chunks de ciudad."), true);
        return n;
    }
}
