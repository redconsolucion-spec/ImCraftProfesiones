package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: la receta en la mesa está bloqueada; mostrar el aviso dentro de la ventana. */
public final class LockHintPacket {

    private final String name;
    private final String requirement;
    /** true: la sabes hacer pero un padecimiento severo te lo impide. */
    private final boolean impedido;

    public LockHintPacket(String name, String requirement) {
        this(name, requirement, false);
    }

    public LockHintPacket(String name, String requirement, boolean impedido) {
        this.name = name;
        this.requirement = requirement;
        this.impedido = impedido;
    }

    public LockHintPacket(FriendlyByteBuf buf) {
        this.name = buf.readUtf(256);
        this.requirement = buf.readUtf(256);
        this.impedido = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(name, 256);
        buf.writeUtf(requirement, 256);
        buf.writeBoolean(impedido);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.lockName = name;
        ClientCache.lockRequirement = requirement;
        ClientCache.lockImpedido = impedido;
        // Se mantiene visible mientras el servidor lo siga enviando (cada medio segundo).
        ClientCache.lockUntil = System.currentTimeMillis() + 1200;
    }
}
