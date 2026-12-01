package com.imcraft.profesiones.block.energia;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Datos de cada fuente de energía: carga guardada (baterías) y desgaste (0-100). */
public class EnergiaBlockEntity extends BlockEntity {

    public int carga = 0;
    public int desgaste = 0;

    public EnergiaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.ENERGIA_BE.get(), pos, st);
    }

    public EnergiaTipo tipo() {
        return EnergiaBlock.de(getBlockState()).tipo;
    }

    public boolean mejorado() {
        return getBlockState().getValue(EnergiaBlock.MEJORADO);
    }

    public String estadoTexto() {
        String s = tipo().nombre + (mejorado() ? " (mejorado)" : " (básico)");
        if (tipo() == EnergiaTipo.BANCO_BATERIAS) s += ". Carga: " + carga;
        return s + ". Desgaste: " + desgaste + " %.";
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // por si el bloque se puso con estructuras o comandos (sin onPlace)
        if (level instanceof ServerLevel sl) EnergiaData.get(sl).agregar(worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putInt("carga", carga);
        t.putInt("desgaste", desgaste);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        carga = t.getInt("carga");
        desgaste = t.getInt("desgaste");
    }
}
