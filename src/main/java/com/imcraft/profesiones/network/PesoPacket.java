package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: rango de peso (-1 = apagado) y tendencia (-1 baja, 0 igual, 1 sube). */
public final class PesoPacket {

    private final int rango, tendencia;

    public PesoPacket(int rango, int tendencia) {
        this.rango = rango;
        this.tendencia = tendencia;
    }

    public PesoPacket(FriendlyByteBuf buf) {
        this.rango = buf.readByte();
        this.tendencia = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(rango);
        buf.writeByte(tendencia);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.pesoRango = rango;
        ClientCache.pesoTendencia = tendencia;
    }
}
