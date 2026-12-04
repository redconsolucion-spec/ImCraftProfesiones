package com.imcraft.profesiones.network;

import com.imcraft.profesiones.block.generador.GeneradorMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: clic en una casilla, el combustible o un botón de la ventana del generador (5.15.2b). */
public final class GeneradorAccionPacket {

    private final int ventana, valor;
    private final byte tipo;
    private final boolean shift;

    public GeneradorAccionPacket(int ventana, byte tipo, int valor, boolean shift) {
        this.ventana = ventana;
        this.tipo = tipo;
        this.valor = valor;
        this.shift = shift;
    }

    public GeneradorAccionPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readByte(), buf.readVarInt(), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(ventana);
        buf.writeByte(tipo);
        buf.writeVarInt(valor);
        buf.writeBoolean(shift);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p != null && p.containerMenu instanceof GeneradorMenu m && m.containerId == ventana && m.stillValid(p)) m.accion(p, tipo, valor, shift);
    }
}
