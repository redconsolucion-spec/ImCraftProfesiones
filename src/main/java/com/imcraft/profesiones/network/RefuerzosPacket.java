package com.imcraft.profesiones.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Servidor -> cliente: qué refuerzos lleva un auto (para dibujarlos). */
public final class RefuerzosPacket {

    public final int entidad;
    public final Map<String, String> piezas;

    public RefuerzosPacket(int entidad, Map<String, String> piezas) {
        this.entidad = entidad;
        this.piezas = piezas;
    }

    public RefuerzosPacket(FriendlyByteBuf buf) {
        this.entidad = buf.readVarInt();
        int n = buf.readVarInt();
        this.piezas = new HashMap<>();
        for (int i = 0; i < n; i++) piezas.put(buf.readUtf(32), buf.readUtf(64));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entidad);
        buf.writeVarInt(piezas.size());
        piezas.forEach((k, v) -> {
            buf.writeUtf(k, 32);
            buf.writeUtf(v, 64);
        });
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.imcraft.profesiones.client.RefuerzosRender.recibir(entidad, piezas));
    }
}
