package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: cómo le fue al personaje que acaba de morir. */
public final class DeathInfoPacket {

    public final int days, hours, zombies;
    public final String profession, cause;
    /** Padecimientos con los que murió ("Vista dañada (grave), Sordera (severo)"), o "". */
    public final String salud;

    public DeathInfoPacket(int days, int hours, int zombies, String profession, String cause, String salud) {
        this.days = days;
        this.hours = hours;
        this.zombies = zombies;
        this.profession = profession;
        this.cause = cause;
        this.salud = salud;
    }

    public DeathInfoPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(128), buf.readUtf(512), buf.readUtf(1024));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(days);
        buf.writeVarInt(hours);
        buf.writeVarInt(zombies);
        buf.writeUtf(profession, 128);
        buf.writeUtf(cause, 512);
        buf.writeUtf(salud, 1024);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.death = this;
    }
}
