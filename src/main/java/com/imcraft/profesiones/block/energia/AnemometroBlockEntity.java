package com.imcraft.profesiones.block.energia;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Anemómetro de poste (5.15.1): cada 5 s mide el viento (Viento.medido) y, si cambió, lo manda al cliente para que las
 * cazoletas giren a esa velocidad; también da la señal del comparador (0-15 según el viento).
 */
public class AnemometroBlockEntity extends BlockEntity {

    /** Viento medido en centésimas (0-140); en el cliente, lo último que llegó. */
    public int viento = 0;
    /** Solo en el cliente: giro de las cazoletas. */
    public float angulo, velocidad, ultimoPt;
    public long ultimoTick;

    public AnemometroBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.ANEMOMETRO_BE.get(), pos, st);
    }

    public static void tick(Level lvl, BlockPos pos, BlockState st, AnemometroBlockEntity be) {
        if (!(lvl instanceof ServerLevel sl) || (sl.getGameTime() + pos.asLong()) % 100 != 0) return;
        int v = (int) Math.round(medir(sl, pos) * 100);
        if (v != be.viento) {
            int antes = be.senal();
            be.viento = v;
            be.setChanged();
            sl.sendBlockUpdated(pos, st, st, 3);
            if (antes != be.senal()) sl.updateNeighbourForOutputSignal(pos, st.getBlock());
        }
    }

    /** Lo que marca aquí: bajo techo casi no le llega viento. */
    public static double medir(ServerLevel lvl, BlockPos pos) {
        double v = Viento.medido(lvl, pos, 0);
        return lvl.canSeeSky(pos.above()) ? v : v * 0.1;
    }

    public int senal() {
        return Math.min(15, Math.round(viento * 15 / 100F));
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putInt("viento", viento);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        viento = t.getInt("viento");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = super.getUpdateTag();
        t.putInt("viento", viento);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
