package com.imcraft.profesiones.network;

import com.imcraft.profesiones.server.PlayerData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Cliente -> servidor: el jugador confirma su profesión y rasgos. */
public final class ChoosePacket {

    private final String profession;
    private final List<String> traits;

    public ChoosePacket(String profession, List<String> traits) {
        this.profession = profession;
        this.traits = traits;
    }

    public ChoosePacket(FriendlyByteBuf buf) {
        this.profession = buf.readUtf(64);
        int n = Math.min(buf.readVarInt(), 128);
        this.traits = new ArrayList<>();
        for (int i = 0; i < n; i++) traits.add(buf.readUtf(64));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(profession, 64);
        buf.writeVarInt(traits.size());
        for (String t : traits) buf.writeUtf(t, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            PlayerData.choose(player, profession, traits);
        }
    }
}
