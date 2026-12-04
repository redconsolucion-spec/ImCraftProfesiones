package com.imcraft.profesiones.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 5.16.1: servidor -> cliente: algo viaja por los tubos (camino, qué y cuántos ticks tarda); se ve en los de vidrio. */
public final class ViajePacket {

    public final List<BlockPos> camino;
    public final ItemStack st;
    public final int ticks;

    public ViajePacket(List<BlockPos> camino, ItemStack st, int ticks) {
        this.camino = camino;
        this.st = st;
        this.ticks = ticks;
    }

    public ViajePacket(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        camino = new ArrayList<>(n);
        for (int i = 0; i < n; i++) camino.add(BlockPos.of(buf.readLong()));
        st = buf.readItem();
        ticks = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(camino.size());
        for (BlockPos p : camino) buf.writeLong(p.asLong());
        buf.writeItem(st);
        buf.writeVarInt(ticks);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.imcraft.profesiones.client.almacen.ViajesCliente.llego(this));
    }
}
