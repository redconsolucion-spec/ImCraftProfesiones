package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Servidor -> cliente: abre la pantalla de selección y manda las zonas de inicio disponibles.
 * Solo marca una bandera; el cliente abre la pantalla en cuanto no haya otra abierta
 * (así no la tapa la pantalla de "cargando terreno").
 */
public final class OpenScreenPacket {

    /** Una opción de "¿Dónde empiezas?". players = -1 si no aplica. */
    public record SpawnOption(String id, String title, String description, int players) {}

    private final List<SpawnOption> options;

    public OpenScreenPacket(List<SpawnOption> options) {
        this.options = options;
    }

    public OpenScreenPacket(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 64);
        options = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            options.add(new SpawnOption(buf.readUtf(128), buf.readUtf(128), buf.readUtf(256), buf.readVarInt() - 1));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(options.size());
        for (SpawnOption o : options) {
            buf.writeUtf(o.id(), 128);
            buf.writeUtf(o.title(), 128);
            buf.writeUtf(o.description(), 256);
            buf.writeVarInt(o.players() + 1);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.spawnOptions = new ArrayList<>(options);
        ClientCache.pendingOpen = true;
    }
}
