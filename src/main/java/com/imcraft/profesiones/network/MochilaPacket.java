package com.imcraft.profesiones.network;

import com.imcraft.profesiones.mochila.MochilaEventos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: tecla de la mochila puesta (abrir o beber de la de hidratación) (5.13.1). */
public final class MochilaPacket {

    private final byte accion;

    public MochilaPacket(byte accion) {
        this.accion = accion;
    }

    public MochilaPacket(FriendlyByteBuf buf) {
        this.accion = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(accion);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p != null) MochilaEventos.accion(p, accion);
    }
}
