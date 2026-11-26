package com.imcraft.profesiones.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Chunks ya amueblados en este mundo (para no amueblar dos veces). */
public final class InteriorData extends SavedData {

    public final LongOpenHashSet done = new LongOpenHashSet();

    public static InteriorData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(InteriorData::load, InteriorData::new, "imcraftprof_interiores");
    }

    public static InteriorData load(CompoundTag tag) {
        InteriorData d = new InteriorData();
        for (long l : tag.getLongArray("chunks")) d.done.add(l);
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("chunks", done.toLongArray());
        return tag;
    }
}
