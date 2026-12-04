package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.RedElectrica;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** 5.16.2: lo que hace el succionador cada {@code succionador_ticks}: una pila del inventario de enfrente (o de la mochila) a la red. */
public class SuccionadorBlockEntity extends BlockEntity {

    private ItemStack mochila = ItemStack.EMPTY;
    @Nullable private UUID dueno;
    private String ultimo = "";
    private long movidas;

    public SuccionadorBlockEntity(BlockPos pos, BlockState st) {
        super(AlmacenRegistro.SUCCIONADOR_BE.get(), pos, st);
    }

    public ItemStack mochila() {
        return mochila;
    }

    public void dueno(UUID u) {
        dueno = u;
        setChanged();
    }

    public void ponerMochila(ItemStack m) {
        mochila = m;
        marcar();
    }

    public ItemStack quitarMochila() {
        ItemStack m = mochila;
        mochila = ItemStack.EMPTY;
        marcar();
        return m;
    }

    private void marcar() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.setBlock(worldPosition, getBlockState().setValue(SuccionadorBlock.MOCHILA, !mochila.isEmpty()), 3);
    }

    public static void tick(Level l, BlockPos pos, BlockState st, SuccionadorBlockEntity be) {
        int cada = Math.max(5, KitConfig.settings().succionador_ticks);
        if (!(l instanceof ServerLevel sl) || (l.getGameTime() + pos.asLong()) % cada != 0) return;
        boolean trabaja = be.succionar(sl);
        if (st.getValue(SuccionadorBlock.LIT) != trabaja) sl.setBlock(pos, st.setValue(SuccionadorBlock.LIT, trabaja), 3);
    }

    @Nullable
    private IItemHandler fuente(ServerLevel l) {
        if (!mochila.isEmpty()) return com.imcraft.profesiones.mochila.MochilaInventario.de(mochila, this::setChanged).quien(dueno);
        Direction f = getBlockState().getValue(SuccionadorBlock.FACING);
        BlockPos q = worldPosition.relative(f);
        if (l.getBlockState(q).getBlock() instanceof AlmacenBlock) return null;   // nunca de nuestros contenedores
        BlockEntity be = l.getBlockEntity(q);
        if (be == null || be instanceof AlmacenBlockEntity) return null;
        return be.getCapability(ForgeCapabilities.ITEM_HANDLER, f.getOpposite()).orElse(null);
    }

    private boolean succionar(ServerLevel l) {
        KitConfig.Ajustes a = KitConfig.settings();
        IItemHandler h = fuente(l);
        if (h == null) { ultimo = mochila.isEmpty() ? "No tiene nada enfrente de dónde sacar." : ultimo; return false; }
        int slot = -1;
        ItemStack prueba = ItemStack.EMPTY;
        for (int i = 0; i < h.getSlots(); i++) {
            prueba = h.extractItem(i, 64, true);
            if (!prueba.isEmpty()) { slot = i; break; }
        }
        if (slot < 0) { ultimo = "Vacío: nada que sacar."; return false; }
        RedTubos.Red r = RedTubos.de(l, worldPosition);
        if (!r.alAlcance(worldPosition)) { ultimo = "Sin presión (o fuera del alcance del compresor)."; return false; }
        if (!r.luz) { ultimo = "Sin luz: el succionador necesita un compresor con luz."; return false; }
        if (dueno != null && r.dueno != null && !dueno.equals(r.dueno)) { ultimo = "Esta red es de otra persona."; return false; }
        if (!RedElectrica.consumir(l, worldPosition, a.succionador_us, 40, getBlockState().getBlock(), false, "Succionador")) {
            ultimo = "Sin luz.";
            return false;
        }
        RedTubos.Metido m = RedTubos.meter(l, r, prueba, prueba.getCount(), null);
        if (m.n() <= 0) { ultimo = "La red está llena."; return false; }
        ItemStack sacado = h.extractItem(slot, (int) m.n(), false);
        if (sacado.getCount() < m.n() && m.a() != null && l.getBlockEntity(m.a()) instanceof AlmacenBlockEntity c) {
            // por si la fuente dio menos de lo que prometió: se quita lo que sobró en la red
            c.sacar(prueba, m.n() - sacado.getCount(), false);
        }
        if (m.a() != null) RedTubos.viaje(l, r, worldPosition, m.a(), sacado);
        movidas += sacado.getCount();
        ultimo = m.aviso().isEmpty() ? "Trabajando: " + sacado.getCount() + " × " + sacado.getHoverName().getString() : m.aviso();
        if (l.getGameTime() % 40 < Math.max(5, a.succionador_ticks)) com.imcraft.profesiones.mochila.MochilaEventos.ruido(l, worldPosition, a.succionador_ruido);
        l.playSound(null, worldPosition, SoundEvents.BUCKET_FILL_POWDER_SNOW, SoundSource.BLOCKS, 0.5F, 0.6F + l.random.nextFloat() * 0.2F);
        setChanged();
        return true;
    }

    public String estadoTexto(ServerLevel l) {
        return "Succionador" + (mochila.isEmpty() ? "" : " (con mochila)") + ": " + (ultimo.isEmpty() ? "esperando." : ultimo)
                + " · movidos: " + movidas;
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        if (!mochila.isEmpty()) t.put("mochila", mochila.save(new CompoundTag()));
        if (dueno != null) t.putUUID("dueno", dueno);
        t.putLong("movidas", movidas);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        mochila = t.contains("mochila") ? ItemStack.of(t.getCompound("mochila")) : ItemStack.EMPTY;
        dueno = t.hasUUID("dueno") ? t.getUUID("dueno") : null;
        movidas = t.getLong("movidas");
    }
}
