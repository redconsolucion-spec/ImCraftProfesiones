package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: abre la pantalla de selección.
 * Solo marca una bandera; el cliente abre la pantalla en cuanto no haya otra abierta
 * (así no la tapa la pantalla de "cargando terreno").
 */
public final class OpenScreenPacket {

    public OpenScreenPacket() {}

    public OpenScreenPacket(FriendlyByteBuf buf) {}

    public void encode(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.pendingOpen = true;
    }
}
