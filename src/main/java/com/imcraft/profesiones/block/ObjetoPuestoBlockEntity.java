package com.imcraft.profesiones.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Guarda los objetos puestos (de abajo hacia arriba) y el giro de cada uno en grados. */
public class ObjetoPuestoBlockEntity extends BlockEntity {

    public record Puesto(ItemStack item, float giro) {}

    public final List<Puesto> objetos = new ArrayList<>();

    public ObjetoPuestoBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.OBJETO_PUESTO_BE.get(), pos, st);
    }

    /** Alto total ocupado (0..1 bloque). */
    public float alto() {
        float h = 0;
        for (Puesto o : objetos) {
            Colocables.Spec s = Colocables.de(o.item());
            if (s != null && s.tipo() == Colocables.Tipo.MONTON) h += s.alto() * Colocables.tam(o.item().getCount()) / 3F;
            else h += s == null ? 0.1F : s.alto();
        }
        return Math.min(h, 1F);
    }

    /** ¿Cabe este objeto arriba de lo que ya hay? (montón: mismo objeto y sin llenarse) */
    public boolean cabe(Colocables.Spec s, ItemStack st) {
        if (s.tipo() == Colocables.Tipo.MONTON)
            return objetos.size() == 1 && ItemStack.isSameItemSameTags(objetos.get(0).item(), st)
                    && objetos.get(0).item().getCount() < Math.min(Colocables.MAX_MONTON, st.getMaxStackSize());
        if (s.tipo() != Colocables.Tipo.PILA || objetos.size() >= Colocables.MAX_PILA) return false;
        for (Puesto o : objetos) {
            Colocables.Spec x = Colocables.de(o.item());
            if (x == null || x.tipo() != Colocables.Tipo.PILA) return false;
        }
        return alto() + s.alto() <= 1F;
    }

    public void poner(ItemStack st, float giro) {
        objetos.add(new Puesto(st, giro));
        cambio();
    }

    /** Suma piezas al montón; devuelve cuántas entraron. */
    public int agregar(int n) {
        ItemStack st = objetos.get(0).item();
        int cabe = Math.min(Colocables.MAX_MONTON, st.getMaxStackSize()) - st.getCount();
        int k = Math.max(0, Math.min(n, cabe));
        st.grow(k);
        cambio();
        return k;
    }

    public ItemStack quitarArriba() {
        if (objetos.isEmpty()) return ItemStack.EMPTY;
        ItemStack st = objetos.remove(objetos.size() - 1).item();
        cambio();
        return st;
    }

    private void cambio() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        ListTag l = new ListTag();
        for (Puesto o : objetos) {
            CompoundTag c = o.item().save(new CompoundTag());
            c.putFloat("giro", o.giro());
            l.add(c);
        }
        t.put("objetos", l);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        objetos.clear();
        for (Tag x : t.getList("objetos", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            ItemStack st = ItemStack.of(c);
            if (!st.isEmpty()) objetos.add(new Puesto(st, c.getFloat("giro")));
        }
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
