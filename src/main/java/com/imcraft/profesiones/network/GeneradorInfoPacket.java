package com.imcraft.profesiones.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: la línea de aviso de la ventana del generador (5.15.2b). */
public final class GeneradorInfoPacket {

    public final String texto;

    public GeneradorInfoPacket(String texto) {
        this.texto = texto;
    }

    public GeneradorInfoPacket(FriendlyByteBuf buf) {
        this.texto = buf.readUtf(512);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(texto.length() > 500 ? texto.substring(0, 500) : texto, 512);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.imcraft.profesiones.client.energia.GeneradorScreen.info(texto));
    }
}
