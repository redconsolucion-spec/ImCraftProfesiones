package com.imcraft.profesiones.network;

import com.imcraft.profesiones.data.ClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Servidor -> cliente: profesión, rasgos y libros leídos del jugador. */
public final class SyncPacket {

    private final boolean chosen;
    private final String profession;
    private final List<String> traits;
    private final List<String> books;
    private final Map<String, Double> skills;
    private final List<String> magazines;

    public SyncPacket(boolean chosen, String profession, List<String> traits, List<String> books,
                      Map<String, Double> skills, List<String> magazines) {
        this.magazines = magazines;
        this.chosen = chosen;
        this.profession = profession;
        this.traits = traits;
        this.books = books;
        this.skills = skills;
    }

    public SyncPacket(FriendlyByteBuf buf) {
        this.chosen = buf.readBoolean();
        this.profession = buf.readUtf(64);
        this.traits = readList(buf);
        this.books = readList(buf);
        int n = Math.min(buf.readVarInt(), 64);
        this.skills = new HashMap<>();
        for (int i = 0; i < n; i++) skills.put(buf.readUtf(64), buf.readDouble());
        this.magazines = readList(buf);
    }

    private static List<String> readList(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 256);
        List<String> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(buf.readUtf(64));
        return list;
    }

    private static void writeList(FriendlyByteBuf buf, List<String> list) {
        buf.writeVarInt(list.size());
        for (String s : list) buf.writeUtf(s, 64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(chosen);
        buf.writeUtf(profession, 64);
        writeList(buf, traits);
        writeList(buf, books);
        buf.writeVarInt(skills.size());
        skills.forEach((k, v) -> {
            buf.writeUtf(k, 64);
            buf.writeDouble(v);
        });
        writeList(buf, magazines);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ClientCache.set(chosen, profession, traits, books, skills);
        ClientCache.magazines = new java.util.ArrayList<>(magazines);
    }
}
