package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: lo que cargas, lo que aguantas (kg) y el nivel (-1 = apagado) (5.13.2). */
public final class CargaPacket {

    private final float kg, limite;
    private final int nivel;

    public CargaPacket(float kg, float limite, int nivel) {
        this.kg = kg;
        this.limite = limite;
        this.nivel = nivel;
    }

    public CargaPacket(FriendlyByteBuf buf) {
        this.kg = buf.readFloat();
        this.limite = buf.readFloat();
        this.nivel = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(kg);
        buf.writeFloat(limite);
        buf.writeByte(nivel);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.cargaKg = kg;
        ClientCache.cargaLimite = limite;
        ClientCache.cargaNivel = nivel;
    }
}
