package com.imcraft.profesiones.block;

import com.imcraft.profesiones.item.PiezaItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Guarda la pieza puesta; cada segundo revisa si pasó el temple (frágil) y si dejó de estar al rojo (luz). */
public class PiezaPuestaBlockEntity extends BlockEntity {

    public ItemStack pieza = ItemStack.EMPTY;

    public PiezaPuestaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.PIEZA_PUESTA_BE.get(), pos, st);
    }

    public void poner(ItemStack st) {
        pieza = st;
        cambio();
    }

    private void cambio() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void tick(Level lvl, BlockPos pos, BlockState st, PiezaPuestaBlockEntity be) {
        if (lvl.getGameTime() % 20 != 0) return;
        if (be.pieza.isEmpty()) {
            lvl.removeBlock(pos, false);
            return;
        }
        if (PiezaItem.revisarTemple(be.pieza, lvl.getGameTime())) be.cambio();
        boolean rojo = PiezaItem.alRojo(be.pieza, lvl);
        if (st.getValue(PiezaPuestaBlock.ROJO) != rojo) lvl.setBlock(pos, st.setValue(PiezaPuestaBlock.ROJO, rojo), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.put("pieza", pieza.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        pieza = ItemStack.of(t.getCompound("pieza"));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
