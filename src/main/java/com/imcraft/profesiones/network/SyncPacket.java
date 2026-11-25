package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Servidor -> cliente: la profesión y rasgos actuales del jugador. */
public final class SyncPacket {

    private final boolean chosen;
    private final String profession;
    private final List<String> traits;

    public SyncPacket(boolean chosen, String profession, List<String> traits) {
        this.chosen = chosen;
        this.profession = profession;
        this.traits = traits;
    }

    public SyncPacket(FriendlyByteBuf buf) {
        this.chosen = buf.readBoolean();
        this.profession = buf.readUtf(64);
        int n = Math.min(buf.readVarInt(), 128);
        this.traits = new ArrayList<>();
        for (int i = 0; i < n; i++) traits.add(buf.readUtf(64));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(chosen);
        buf.writeUtf(profession, 64);
        buf.writeVarInt(traits.size());
        for (String t : traits) buf.writeUtf(t, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.set(chosen, profession, traits);
    }
}
