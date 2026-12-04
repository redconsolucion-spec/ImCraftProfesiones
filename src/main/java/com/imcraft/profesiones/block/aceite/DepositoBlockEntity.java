package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Depósito grande de combustible (5.15.3c), en el bloque de abajo-esquina (parte 0) de los 2×2×3. Guarda gasolina o
 * diésel (con lo que sea biodiésel aparte), tiene fugas (0-3) que gotean hasta que se parchan, y lo usan los
 * generadores conectados con manguera.
 */
public class DepositoBlockEntity extends BlockEntity {

    public static final int CAPACIDAD = 4000;   // litros
    private static final Map<ResourceKey<Level>, Set<Long>> CARGADOS = new ConcurrentHashMap<>();

    public double litros, bio;
    /** "", "gasolina" o "diesel". */
    public String tipo = "";
    public int fugas;

    public DepositoBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.DEPOSITO_BE.get(), pos, st);
    }

    public static List<DepositoBlockEntity> de(ServerLevel l) {
        List<DepositoBlockEntity> out = new ArrayList<>();
        Set<Long> s = CARGADOS.get(l.dimension());
        if (s == null) return out;
        for (Long k : new HashSet<>(s)) {
            BlockPos p = BlockPos.of(k);
            if (l.isLoaded(p) && l.getBlockEntity(p) instanceof DepositoBlockEntity d) out.add(d);
            else s.remove(k);
        }
        return out;
    }

    /** Centro del depósito (los 2×2×3). */
    public Vec3 centro() {
        return new Vec3(worldPosition.getX() + 1, worldPosition.getY() + 1.5, worldPosition.getZ() + 1);
    }

    /** Punto de la válvula de salida (donde se conecta la manguera): al frente (z−), abajo. */
    public Vec3 valvula() {
        return valvula(worldPosition);
    }

    public static Vec3 valvula(BlockPos o) {
        return new Vec3(o.getX() + 1, o.getY() + 0.25, o.getZ() - 0.1);
    }

    public String nombre() {
        if (litros < 1) return "vacío";
        if (tipo.equals("gasolina")) return "gasolina";
        return bio > litros * 0.95 ? "biodiésel" : bio > 1 ? "diésel con biodiésel" : "diésel";
    }

    /** Mete combustible; devuelve lo que entró o −1 si no se puede mezclar. */
    public double meter(String t, double l, double deBio) {
        if (litros >= 1 && !tipo.isEmpty() && !tipo.equals(t)) return -1;
        double q = Math.max(0, Math.min(l, CAPACIDAD - litros));
        if (q <= 0) return 0;
        litros += q;
        bio += l > 0 ? deBio * q / l : 0;
        tipo = t;
        sync();
        return q;
    }

    /** Saca hasta q litros; devuelve {sacado, de eso biodiésel}. */
    public double[] sacar(double q) {
        double s = Math.min(q, litros);
        double b = litros > 0 ? bio * s / litros : 0;
        litros -= s;
        bio = Math.max(0, bio - b);
        if (litros < 0.01) {
            litros = 0;
            bio = 0;
            tipo = "";
        }
        sync();
        return new double[]{s, b};
    }

    public static void tick(Level l, BlockPos pos, BlockState st, DepositoBlockEntity be) {
        if (!(l instanceof ServerLevel sl) || (sl.getGameTime() + pos.asLong()) % 20 != 0) return;
        if (be.fugas > 0 && be.litros > 0) {
            be.sacar(be.fugas * 2.0);   // 2 L/s por cada fuga
            for (int k = 0; k < be.fugas; k++) {
                double x = pos.getX() + 0.2 + sl.random.nextDouble() * 1.6, z = pos.getZ() + (sl.random.nextBoolean() ? -0.02 : 2.02);
                sl.sendParticles(ParticleTypes.FALLING_HONEY, x, pos.getY() + 0.4 + sl.random.nextDouble() * 1.8, z, 1, 0, 0, 0, 0);
            }
        }
    }

    public String estado() {
        return String.format(Locale.ROOT, "Depósito grande: %.0f / %d L de %s%s.", litros, CAPACIDAD, nombre(),
                fugas > 0 ? " · ¡FUGA" + (fugas > 1 ? "S (" + fugas + ")" : "") + "! pierde " + fugas * 2 + " L/s: parcha con placa de acero y electrodos" : "");
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel sl) CARGADOS.computeIfAbsent(sl.dimension(), k -> ConcurrentHashMap.newKeySet()).add(worldPosition.asLong());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel sl) {
            Set<Long> s = CARGADOS.get(sl.dimension());
            if (s != null) s.remove(worldPosition.asLong());
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition, worldPosition.offset(2, 3, 2)).inflate(0.5);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putDouble("litros", litros);
        t.putDouble("bio", bio);
        t.putString("tipo", tipo);
        t.putInt("fugas", fugas);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        litros = t.getDouble("litros");
        bio = t.getDouble("bio");
        tipo = t.getString("tipo");
        fugas = t.getInt("fugas");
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
