package com.imcraft.profesiones.network;

import com.imcraft.profesiones.almacen.TerminalMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: sacar o meter desde la ventana de la terminal (5.14.0). */
public final class TerminalAccionPacket {

    private final int ventana;
    private final byte tipo, modo;
    private final ItemStack cual;

    public TerminalAccionPacket(int ventana, byte tipo, ItemStack cual, byte modo) {
        this.ventana = ventana;
        this.tipo = tipo;
        this.cual = cual;
        this.modo = modo;
    }

    public TerminalAccionPacket(FriendlyByteBuf buf) {
        this.ventana = buf.readVarInt();
        this.tipo = buf.readByte();
        this.cual = buf.readItem();
        this.modo = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(ventana);
        buf.writeByte(tipo);
        buf.writeItem(cual);
        buf.writeByte(modo);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p != null && p.containerMenu instanceof TerminalMenu m && m.containerId == ventana && m.stillValid(p))
            m.accion(p, tipo, cual, modo);
    }
}
