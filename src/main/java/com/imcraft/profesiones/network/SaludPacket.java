package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Servidor -> cliente: etapa de cada padecimiento (0 sano ... 4 severo). */
public final class SaludPacket {

    private final Map<String, Integer> etapas;

    public SaludPacket(Map<String, Integer> etapas) {
        this.etapas = etapas;
    }

    public SaludPacket(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 64);
        this.etapas = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) etapas.put(buf.readUtf(32), (int) buf.readByte());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(etapas.size());
        etapas.forEach((k, v) -> {
            buf.writeUtf(k, 32);
            buf.writeByte(v);
        });
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.salud = new LinkedHashMap<>(etapas);
    }
}
