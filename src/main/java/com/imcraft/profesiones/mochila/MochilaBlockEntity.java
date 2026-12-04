package com.imcraft.profesiones.mochila;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Mochila puesta en el piso: guarda la pila entera (con lo de adentro) y ofrece su inventario como capacidad. */
public class MochilaBlockEntity extends BlockEntity {

    private ItemStack mochila = ItemStack.EMPTY;

    public MochilaBlockEntity(BlockPos pos, BlockState st) {
        super(MochilaRegistro.BE.get(), pos, st);
    }

    public ItemStack mochila() {
        return mochila;
    }

    public void poner(ItemStack st) {
        mochila = st;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public ItemStack quitar() {
        ItemStack st = mochila;
        mochila = ItemStack.EMPTY;
        setChanged();
        return st;
    }

    /** Cambió lo de adentro (no cambia cómo se ve). */
    public void cambio() {
        setChanged();
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && mochila.getItem() instanceof MochilaItem && !MochilaItem.rota(mochila))
            return LazyOptional.of(() -> MochilaInventario.de(mochila, this::cambio)).cast();
        return super.getCapability(cap, side);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        if (!mochila.isEmpty()) t.put("mochila", mochila.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        mochila = t.contains("mochila") ? ItemStack.of(t.getCompound("mochila")) : ItemStack.EMPTY;
    }

    /** Al cliente solo le llega la mochila sin su contenido (para dibujarla). */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = super.getUpdateTag();
        if (!mochila.isEmpty()) {
            ItemStack ver = new ItemStack(mochila.getItem());
            t.put("mochila", ver.save(new CompoundTag()));
        }
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
