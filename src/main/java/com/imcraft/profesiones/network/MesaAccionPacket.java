package com.imcraft.profesiones.network;

import com.imcraft.profesiones.block.mesa.FraguaMenu;
import com.imcraft.profesiones.block.mesa.MesaBlock;
import com.imcraft.profesiones.block.mesa.MesaBlockEntity;
import com.imcraft.profesiones.block.mesa.MesaMenu;
import com.imcraft.profesiones.data.Mesas;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: botones de la ventana de la fragua (vaciar, ir al yunque, ir al horno). */
public final class MesaAccionPacket {

    public static final int VACIAR = 0, YUNQUE = 1, HORNO = 2;

    private final BlockPos pos;
    private final int accion;

    public MesaAccionPacket(BlockPos pos, int accion) {
        this.pos = pos;
        this.accion = accion;
    }

    public MesaAccionPacket(FriendlyByteBuf buf) {
        this(buf.readBlockPos(), buf.readVarInt());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(accion);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p == null || p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
        MesaBlockEntity be = MesaBlock.datos(p.level(), pos);
        if (be == null || !be.mesa().id().equals("fragua")) return;
        boolean abierta = (p.containerMenu instanceof FraguaMenu fm && fm.pos.equals(pos))
                || (p.containerMenu instanceof MesaMenu mm && mm.pos.equals(pos));
        if (!abierta) return;
        switch (accion) {
            case VACIAR -> {
                if (p.containerMenu instanceof FraguaMenu) com.imcraft.profesiones.server.Forja.vaciar(p, be);
            }
            case YUNQUE -> MesaBlock.abrir(p, pos, Mesas.get("fragua"), false);
            case HORNO -> MesaBlock.abrir(p, pos, Mesas.get("fragua"), true);
            default -> {
            }
        }
    }
}
