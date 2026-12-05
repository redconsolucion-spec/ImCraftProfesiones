package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Heridas;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Servidor -> cliente (5.22.0): todas las heridas del jugador. */
public final class HeridasPacket {

    private final List<Heridas.Herida> lista;
    /** 5.23.0: ticks que dura un día visible (para «sana en …»). */
    private final long dia;

    public HeridasPacket(List<Heridas.Herida> lista) {
        this.lista = lista;
        this.dia = com.imcraft.profesiones.server.Tiempo.dia();
    }

    public HeridasPacket(FriendlyByteBuf buf) {
        dia = buf.readVarLong();
        int n = Math.min(buf.readVarInt(), 64);
        lista = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            lista.add(new Heridas.Herida(buf.readUtf(24), buf.readUtf(24), buf.readLong(), buf.readLong(), buf.readLong()));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarLong(dia);
        buf.writeVarInt(lista.size());
        for (Heridas.Herida h : lista) {
            buf.writeUtf(h.tipo(), 24);
            buf.writeUtf(h.parte(), 24);
            buf.writeLong(h.inicio());
            buf.writeLong(h.sana());
            buf.writeLong(h.sangraHasta());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.heridas = List.copyOf(lista);
        ClientCache.ticksDia = Math.max(2400, dia);
    }
}
