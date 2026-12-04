package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Aceite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Molino de aceite de piedras (5.15.3b): lo mueve la rueda hidráulica de al lado (no gasta luz). Pasta por exprimir
 * (rinde {@code aceite_piedras}) y aceite listo; las tolvas le meten semillas o grasa.
 */
public class MolinoAceiteBlockEntity extends BlockEntity {

    public static final double CAP_PASTA = 16, CAP_ACEITE = 32;

    public double pasta, aceite;
    public boolean girando;
    /** Solo en el cliente. */
    public float angulo;
    public long ultimoTick;
    public float ultimoPt;
    private long ultimoGiro;

    private final LazyOptional<IItemHandler> tolva = LazyOptional.of(() -> new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack st, boolean simular) {
            int k = cabe(st);
            if (k <= 0) return st;
            if (!simular) cargar(st, k);
            return st.copyWithCount(st.getCount() - k);
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int n, boolean simular) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack st) {
            return Aceite.porLitro(st) > 0;
        }
    });

    public MolinoAceiteBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.MOLINO_ACEITE_BE.get(), pos, st);
    }

    private static double porObjeto(ItemStack st) {
        double n = Aceite.porLitro(st);
        return n <= 0 ? 0 : KitConfig.settings().aceite_piedras / n;
    }

    /** Cuántos de esta pila caben en la pasta. */
    public int cabe(ItemStack st) {
        double q = porObjeto(st);
        if (q <= 0) return 0;
        return Math.min(st.getCount(), (int) Math.floor((CAP_PASTA - pasta) / q + 1e-9));
    }

    /** Carga k objetos (no los quita de la pila). */
    public double cargar(ItemStack st, int k) {
        double q = k * porObjeto(st);
        pasta += q;
        setChanged();
        return q;
    }

    /** La rueda lo hace girar este segundo con fuerza f (0-1). */
    public void girar(double f) {
        if (level == null) return;
        double q = Math.min(pasta, KitConfig.settings().rueda_aceite_ls * f);
        q = Math.min(q, CAP_ACEITE - aceite);
        if (q <= 0) return;
        pasta -= q;
        aceite += q;
        ultimoGiro = level.getGameTime();
        if (!girando) {
            girando = true;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        if (level.random.nextInt(4) == 0)
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.3F, 0.5F);
        setChanged();
    }

    /** ¿Necesita que la rueda lo mueva? */
    public boolean quiereGirar() {
        return pasta > 1e-6 && aceite < CAP_ACEITE;
    }

    public static void tick(net.minecraft.world.level.Level l, BlockPos pos, BlockState st, MolinoAceiteBlockEntity be) {
        if (l.isClientSide || l.getGameTime() % 20 != 3) return;
        if (be.girando && l.getGameTime() - be.ultimoGiro > 40) {
            be.girando = false;
            l.sendBlockUpdated(pos, st, st, 3);
        }
    }

    /** Saca hasta q litros (para la planta). */
    public double sacarAceite(double q) {
        double s = Math.min(q, aceite);
        aceite -= s;
        setChanged();
        return s;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return tolva.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        tolva.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putDouble("pasta", pasta);
        t.putDouble("aceite", aceite);
        t.putBoolean("gira", girando);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        pasta = t.getDouble("pasta");
        aceite = t.getDouble("aceite");
        girando = t.getBoolean("gira");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = super.getUpdateTag();
        t.putBoolean("gira", girando);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
