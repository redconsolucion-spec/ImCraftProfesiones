package com.imcraft.profesiones.block.mesa;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Suciedad y desgaste de una mesa (0 a 100). Con desgaste 100 la mesa está rota. */
public class MesaBlockEntity extends BlockEntity {

    public float suciedad = 0, desgaste = 0;

    public MesaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.MESA_BE.get(), pos, st);
    }

    public boolean rota() {
        return desgaste >= 100;
    }

    public void cambiar(float dSuciedad, float dDesgaste) {
        suciedad = Math.max(0, Math.min(100, suciedad + dSuciedad));
        desgaste = Math.max(0, Math.min(100, desgaste + dDesgaste));
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState st = getBlockState();
            int e = rota() || suciedad >= 90 ? 2 : suciedad >= 50 ? 1 : 0;
            if (st.hasProperty(MesaBlock.ESTADO) && st.getValue(MesaBlock.ESTADO) != e) {
                level.setBlock(worldPosition, st.setValue(MesaBlock.ESTADO, e), 3);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("suciedad", suciedad);
        tag.putFloat("desgaste", desgaste);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        suciedad = tag.getFloat("suciedad");
        desgaste = tag.getFloat("desgaste");
    }
}
