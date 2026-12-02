package com.imcraft.profesiones.network;

import com.imcraft.profesiones.server.Temperamentos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador apretó la tecla de habilidad (R por omisión) (4.21.5). */
public final class HabilidadPacket {

    public HabilidadPacket() {}

    public HabilidadPacket(FriendlyByteBuf buf) {}

    public void encode(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p != null) Temperamentos.habilidad(p);
    }
}
