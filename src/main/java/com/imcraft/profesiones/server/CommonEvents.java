package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        PlayerData.copy(event.getOriginal(), event.getEntity());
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
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("profesion")
                .executes(ctx -> info(ctx.getSource()))
                .then(Commands.literal("elegir")
                        .executes(ctx -> choose(ctx.getSource())))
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
}
