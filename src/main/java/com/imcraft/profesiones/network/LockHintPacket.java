package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: la receta en la mesa está bloqueada; mostrar el aviso dentro de la ventana. */
public final class LockHintPacket {

    private final String name;
    private final String requirement;
    /** Encabezado propio ("Ya no puedes fabricar: ", "Aquí no se hace: "); vacío = "No sabes fabricar: ". */
    private final String encabezado;
    /** 5.19.1: milisegundos que se ve (las mesas lo repiten; TaCZ lo manda una vez por clic). */
    private final int ms;

    public LockHintPacket(String name, String requirement) {
        this(name, requirement, "");
    }

    public LockHintPacket(String name, String requirement, String encabezado) {
        this(name, requirement, encabezado, 1200);
    }

    public LockHintPacket(String name, String requirement, String encabezado, int ms) {
        this.name = name;
        this.requirement = requirement;
        this.encabezado = encabezado;
        this.ms = ms;
    }

    public LockHintPacket(FriendlyByteBuf buf) {
        this.name = buf.readUtf(256);
        this.requirement = buf.readUtf(256);
        this.encabezado = buf.readUtf(64);
        this.ms = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(name, 256);
        buf.writeUtf(requirement, 256);
        buf.writeUtf(encabezado, 64);
        buf.writeVarInt(ms);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.lockName = name;
        ClientCache.lockRequirement = requirement;
        ClientCache.lockEncabezado = encabezado;
        // Se mantiene visible mientras el servidor lo siga enviando (cada medio segundo).
        ClientCache.lockUntil = System.currentTimeMillis() + ms;
    }
}
