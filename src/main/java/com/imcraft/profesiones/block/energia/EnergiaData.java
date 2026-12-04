package com.imcraft.profesiones.block.energia;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/** Posiciones de las fuentes de energía casera en cada mundo (para buscar las cercanas sin recorrer bloques). */
public final class EnergiaData extends SavedData {

    public static final String NAME = "imcraftprof_energia";
    private final LongOpenHashSet pos = new LongOpenHashSet();

    public static EnergiaData get(ServerLevel lvl) {
        return lvl.getDataStorage().computeIfAbsent(EnergiaData::load, EnergiaData::new, NAME);
    }

    public static EnergiaData load(CompoundTag t) {
        EnergiaData d = new EnergiaData();
        for (long l : t.getLongArray("pos")) d.pos.add(l);
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putLongArray("pos", pos.toLongArray());
        return t;
    }

    public void agregar(BlockPos p) {
        if (pos.add(p.asLong())) setDirty();
    }

    public void quitar(BlockPos p) {
        if (pos.remove(p.asLong())) setDirty();
    }

    /** 5.15.0: todas las posiciones registradas. */
    public List<BlockPos> todas() {
        List<BlockPos> out = new ArrayList<>(pos.size());
        for (long l : pos) out.add(BlockPos.of(l));
        return out;
    }

    /** Fuentes a menos de {@code radio} bloques (distancia euclidiana). */
    public List<BlockPos> cerca(BlockPos centro, double radio) {
        List<BlockPos> out = new ArrayList<>();
        double r2 = radio * radio;
        for (long l : pos) {
            BlockPos p = BlockPos.of(l);
            if (p.distSqr(centro) <= r2) out.add(p);
        }
        return out;
    }
}
