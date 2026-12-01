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
    /** Padecimientos con alivio por medicina. */
    private final java.util.Set<String> alivios;

    public SaludPacket(Map<String, Integer> etapas, java.util.Set<String> alivios) {
        this.etapas = etapas;
        this.alivios = alivios;
    }

    public SaludPacket(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 64);
        this.etapas = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) etapas.put(buf.readUtf(32), (int) buf.readByte());
        int m = Math.min(buf.readVarInt(), 64);
        this.alivios = new java.util.HashSet<>();
        for (int i = 0; i < m; i++) alivios.add(buf.readUtf(32));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(etapas.size());
        etapas.forEach((k, v) -> {
            buf.writeUtf(k, 32);
            buf.writeByte(v);
        });
        buf.writeVarInt(alivios.size());
        for (String a : alivios) buf.writeUtf(a, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.salud = new LinkedHashMap<>(etapas);
        ClientCache.alivios = new java.util.HashSet<>(alivios);
    }
}
