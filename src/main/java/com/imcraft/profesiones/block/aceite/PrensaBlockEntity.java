package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Prensa de tornillo a mano (5.15.3a): pasta por exprimir y aceite listo, en litros. */
public class PrensaBlockEntity extends BlockEntity {

    public static final double CAP_PASTA = 4, CAP_ACEITE = 8;

    public double pasta, aceite;
    public long ultimaVuelta;
    /** Solo en el cliente: giro de la manivela. */
    public float angulo, objetivo;

    public PrensaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.PRENSA_TORNILLO_BE.get(), pos, st);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1) {
            objetivo += 90;
            return true;
        }
        return super.triggerEvent(id, param);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putDouble("pasta", pasta);
        t.putDouble("aceite", aceite);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        pasta = t.getDouble("pasta");
        aceite = t.getDouble("aceite");
    }
}
