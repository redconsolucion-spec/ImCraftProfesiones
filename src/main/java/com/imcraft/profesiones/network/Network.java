package com.imcraft.profesiones.network;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {

    private static final String PROTOCOL = "16";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ImcraftProfesiones.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(SyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPacket::encode)
                .decoder(SyncPacket::new)
                .consumerMainThread(SyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenScreenPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenScreenPacket::encode)
                .decoder(OpenScreenPacket::new)
                .consumerMainThread(OpenScreenPacket::handle)
                .add();
        CHANNEL.messageBuilder(LockHintPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LockHintPacket::encode)
                .decoder(LockHintPacket::new)
                .consumerMainThread(LockHintPacket::handle)
                .add();
        CHANNEL.messageBuilder(DeathInfoPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DeathInfoPacket::encode)
                .decoder(DeathInfoPacket::new)
                .consumerMainThread(DeathInfoPacket::handle)
                .add();
        CHANNEL.messageBuilder(SaludPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SaludPacket::encode)
                .decoder(SaludPacket::new)
                .consumerMainThread(SaludPacket::handle)
                .add();
        CHANNEL.messageBuilder(PesoPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PesoPacket::encode)
                .decoder(PesoPacket::new)
                .consumerMainThread(PesoPacket::handle)
                .add();
        CHANNEL.messageBuilder(RefuerzosPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RefuerzosPacket::encode)
                .decoder(RefuerzosPacket::new)
                .consumerMainThread(RefuerzosPacket::handle)
                .add();
        CHANNEL.messageBuilder(MesaAccionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MesaAccionPacket::encode)
                .decoder(MesaAccionPacket::new)
                .consumerMainThread(MesaAccionPacket::handle)
                .add();
        CHANNEL.messageBuilder(ChoosePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChoosePacket::encode)
                .decoder(ChoosePacket::new)
                .consumerMainThread(ChoosePacket::handle)
                .add();
        CHANNEL.messageBuilder(HabilidadPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(HabilidadPacket::encode)
                .decoder(HabilidadPacket::new)
                .consumerMainThread(HabilidadPacket::handle)
                .add();
        CHANNEL.messageBuilder(CargaPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CargaPacket::encode)
                .decoder(CargaPacket::new)
                .consumerMainThread(CargaPacket::handle)
                .add();
        CHANNEL.messageBuilder(MochilaPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MochilaPacket::encode)
                .decoder(MochilaPacket::new)
                .consumerMainThread(MochilaPacket::handle)
                .add();
        // 5.14.0: terminal de almacenamiento
        CHANNEL.messageBuilder(TerminalDatosPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TerminalDatosPacket::encode)
                .decoder(TerminalDatosPacket::new)
                .consumerMainThread(TerminalDatosPacket::handle)
                .add();
        CHANNEL.messageBuilder(TerminalAccionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TerminalAccionPacket::encode)
                .decoder(TerminalAccionPacket::new)
                .consumerMainThread(TerminalAccionPacket::handle)
                .add();
        // 5.16.1-5.17: viajes por los tubos y panel de la red en las mesas
        CHANNEL.messageBuilder(ViajePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ViajePacket::encode)
                .decoder(ViajePacket::new)
                .consumerMainThread(ViajePacket::handle)
                .add();
        CHANNEL.messageBuilder(RedPanelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RedPanelPacket::encode)
                .decoder(RedPanelPacket::new)
                .consumerMainThread(RedPanelPacket::handle)
                .add();
        CHANNEL.messageBuilder(RedPanelAccionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RedPanelAccionPacket::encode)
                .decoder(RedPanelAccionPacket::new)
                .consumerMainThread(RedPanelAccionPacket::handle)
                .add();
        // 5.15.2b: ventana del generador armado
        CHANNEL.messageBuilder(GeneradorAccionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GeneradorAccionPacket::encode)
                .decoder(GeneradorAccionPacket::new)
                .consumerMainThread(GeneradorAccionPacket::handle)
                .add();
        CHANNEL.messageBuilder(GeneradorInfoPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GeneradorInfoPacket::encode)
                .decoder(GeneradorInfoPacket::new)
                .consumerMainThread(GeneradorInfoPacket::handle)
                .add();
        // 5.22.0: heridas por parte del cuerpo
        CHANNEL.messageBuilder(HeridasPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HeridasPacket::encode)
                .decoder(HeridasPacket::new)
                .consumerMainThread(HeridasPacket::handle)
                .add();
        // 5.21.1: vendar y tomar medicina desde «Mi personaje»
        CHANNEL.messageBuilder(SaludAccionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SaludAccionPacket::encode)
                .decoder(SaludAccionPacket::new)
                .consumerMainThread(SaludAccionPacket::handle)
                .add();
    }

    public static void sendTo(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    private Network() {}
}
