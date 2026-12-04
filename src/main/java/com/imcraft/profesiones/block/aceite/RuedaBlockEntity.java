package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.energia.FuenteRed;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Rueda hidráulica (5.15.3b): la mueve el agua corriente que pasa por debajo (3 bloques en el sentido de la corriente).
 * Mueve el molino de aceite que tenga pegado en la línea del eje; si no, con un alternador da luz a la red
 * ({@code rueda_us} con toda la fuerza).
 */
public class RuedaBlockEntity extends BlockEntity implements FuenteRed {

    /** Fuerza del agua (0-1), se recalcula cada 5 s. */
    public double fuerza;
    public boolean alternador, moviendo;
    private double dado, pedido;
    public double dadoUltimo;
    /** Solo en el cliente. */
    public float angulo, ultimoPt;
    public long ultimoTick;

    public RuedaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.RUEDA_HIDRAULICA_BE.get(), pos, st);
    }

    public Direction corriente() {
        return getBlockState().getValue(RuedaBlock.FACING);
    }

    /** Fuerza del agua bajo la rueda: corriente 1 c/u, quieta de río 0.6, quieta 0.15; promedio de 3. */
    public static double fuerzaEn(Level l, BlockPos pos, Direction d) {
        double s = 0;
        boolean rio = l.getBiome(pos).is(BiomeTags.IS_RIVER);
        for (int k = -1; k <= 1; k++) {
            BlockPos q = pos.below().relative(d, k);
            FluidState f = l.getFluidState(q);
            if (!f.is(FluidTags.WATER)) continue;
            s += !f.isSource() ? 1 : rio ? 0.6 : 0.15;
        }
        if (l.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.ICE)) return 0;
        return s / 3;
    }

    @Nullable
    public MolinoAceiteBlockEntity molino() {
        if (level == null) return null;
        Direction eje = corriente().getClockWise();
        for (Direction d : new Direction[]{eje, eje.getOpposite()})
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof MolinoAceiteBlockEntity m) return m;
        return null;
    }

    public static void tick(Level l, BlockPos pos, BlockState st, RuedaBlockEntity be) {
        if (!(l instanceof ServerLevel sl) || (sl.getGameTime() + pos.asLong()) % 20 != 0) return;
        double antes = be.fuerza;
        boolean movia = be.moviendo;
        if (sl.getGameTime() % 100 < 20) be.fuerza = fuerzaEn(sl, pos, be.corriente());
        be.dadoUltimo = be.dado;
        be.dado = be.pedido = 0;
        MolinoAceiteBlockEntity m = be.molino();
        be.moviendo = be.fuerza > 0.01 && m != null && m.quiereGirar();
        if (be.moviendo) m.girar(be.fuerza);
        if (Math.abs(antes - be.fuerza) > 0.04 || movia != be.moviendo) {
            be.setChanged();
            sl.sendBlockUpdated(pos, st, st, 3);
        }
    }

    // ------------------------------------------------------------------ fuente de la red (con alternador)

    @Override
    public double potencia() {
        return alternador && !moviendo ? KitConfig.settings().rueda_us * fuerza : 0;
    }

    @Override
    public boolean funcionando() {
        return potencia() > 0.05;
    }

    @Override
    public void pedir(double u) {
        pedido += u;
    }

    @Override
    public void entregar(double u) {
        dado += u;
    }

    @Override
    public BlockPos posicion() {
        return worldPosition;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel sl) FuenteRed.agregar(sl, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel sl) FuenteRed.quitar(sl, worldPosition);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(2, 2, 2);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putDouble("fuerza", fuerza);
        t.putBoolean("alt", alternador);
        t.putBoolean("mueve", moviendo);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        fuerza = t.getDouble("fuerza");
        alternador = t.getBoolean("alt");
        moviendo = t.getBoolean("mueve");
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
