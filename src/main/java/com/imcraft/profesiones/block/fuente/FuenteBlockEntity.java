package com.imcraft.profesiones.block.fuente;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.energia.FuenteRed;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Turbina de río, termopar de fogata y caldera de vapor (5.15.4). Las tres entran a la red como {@link FuenteRed}.
 * Turbina: agua corriente alrededor, se ensucia (trapo) y se gasta (refacciones). Termopar: fogata encendida pegada.
 * Caldera: combustible + agua; la presión sube con el fuego y da luz arriba de 40 %; sin agua con fuego se daña; muy gastada
 * y a tope de presión puede reventar.
 */
public class FuenteBlockEntity extends BlockEntity implements FuenteRed {

    public double fuerza, sucio, agua, presion, quema, dadoUltimo;
    public int vida = 100, ceniza, quemados;
    public boolean trabajando;
    /** 5.15.5 biogás: unidades de gas (como las de los tanques) y si está en marcha. */
    public double gas;
    public boolean encendido;
    /** Caldera: combustible guardado. */
    public ItemStack lena = ItemStack.EMPTY;
    private double dado;
    /** Solo en el cliente. */
    public float angulo, ultimoPt;
    public long ultimoTick;

    private final LazyOptional<IItemHandler> tolva = LazyOptional.of(() -> new Tolva());

    public FuenteBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.FUENTE_BE.get(), pos, st);
    }

    public FuenteTipo tipo() {
        return ((FuenteBlock) getBlockState().getBlock()).tipo;
    }

    private static KitConfig.Ajustes a() {
        return KitConfig.settings();
    }

    // ------------------------------------------------------------------ red

    @Override
    public double potencia() {
        if (vida <= 0) return 0;
        return switch (tipo()) {
            case TURBINA -> a().turbina_us * fuerza * (1 - sucio / 100) * (vida < 25 ? 0.7 : 1);
            case TERMOPAR -> fuerza > 0 ? a().termopar_us : 0;
            case CALDERA -> agua > 0.1 ? a().caldera_us * Math.max(0, Math.min(1, (presion - 40) / 50)) : 0;
            case BIOGAS -> encendido && gas > 0 ? a().biogas_us * (vida < 25 ? 0.7 : 1) : 0;
        };
    }

    @Override
    public boolean funcionando() {
        return potencia() > 0.05;
    }

    @Override
    public void pedir(double u) {}

    @Override
    public void entregar(double u) {
        dado += u;
    }

    @Override
    public BlockPos posicion() {
        return worldPosition;
    }

    // ------------------------------------------------------------------ cada segundo

    public static void tick(Level l, BlockPos pos, BlockState st, FuenteBlockEntity be) {
        if (!(l instanceof ServerLevel sl) || (sl.getGameTime() + pos.asLong()) % 20 != 0) return;
        boolean antes = be.trabajando;
        be.dadoUltimo = be.dado;
        be.dado = 0;
        switch (be.tipo()) {
            case TURBINA -> be.turbina(sl);
            case TERMOPAR -> be.fuerza = fogata(sl, pos) ? 1 : 0;
            case CALDERA -> be.caldera(sl);
            case BIOGAS -> be.biogas(sl);
        }
        be.trabajando = be.potencia() > 0.05 || (be.tipo() == FuenteTipo.CALDERA && be.quema > 0) || (be.tipo() == FuenteTipo.BIOGAS && be.encendido);
        be.setChanged();
        if (antes != be.trabajando || sl.getGameTime() % 100 < 20) be.sync();
        boolean lit = be.tipo() == FuenteTipo.CALDERA ? be.quema > 0 : be.tipo() == FuenteTipo.BIOGAS && be.encendido;
        if (st.getValue(FuenteBlock.LIT) != lit) sl.setBlock(pos, st.setValue(FuenteBlock.LIT, lit), 3);
    }

    private void turbina(ServerLevel l) {
        if (l.getGameTime() % 100 < 20) fuerza = fuerzaAgua(l, worldPosition);
        if (fuerza > 0) {
            sucio = Math.min(60, sucio + a().turbina_sucio_dia / 1200.0);
            if (vida > 0 && l.random.nextInt(600) == 0) vida--;
        }
    }

    /** Agua corriente alrededor (4 lados y arriba): corriente 1, quieta de río 0.5, quieta 0.1; río ×1.2. */
    public static double fuerzaAgua(Level l, BlockPos pos) {
        double s = 0;   // (la turbina puesta en agua corriente no queda «anegada»: cuenta lo de alrededor)
        boolean rio = l.getBiome(pos).is(BiomeTags.IS_RIVER);
        for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP}) {
            FluidState f = l.getFluidState(pos.relative(d));
            if (!f.is(FluidTags.WATER)) continue;
            s += !f.isSource() ? 1 : rio ? 0.5 : 0.1;
        }
        return Math.min(1, s / 5 * (rio ? 1.2 : 1));
    }

    public static boolean fogata(Level l, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState b = l.getBlockState(pos.relative(d));
            if (b.getBlock() instanceof CampfireBlock && b.getValue(CampfireBlock.LIT)) return true;
        }
        return false;
    }

    private void caldera(ServerLevel l) {
        // agua: se rellena sola de una fuente de agua pegada
        if (agua < a().caldera_agua_l)
            for (Direction d : Direction.values()) {
                FluidState f = l.getFluidState(worldPosition.relative(d));
                if (f.is(FluidTags.WATER) && f.isSource()) {
                    agua = Math.min(a().caldera_agua_l, agua + 1);
                    break;
                }
            }
        if (quema <= 0 && quemados > 0 && !lena.isEmpty()) siguiente();   // sigue con la leña guardada si ya estaba prendida
        if (quema > 0) {
            quema--;
            presion = Math.min(100, presion + (agua > 0.1 ? 1.5 : 0.5));
            if (quema <= 0) {
                quemados++;
                if (quemados % 4 == 0) ceniza = Math.min(64, ceniza + 1);
                if (lena.isEmpty()) quemados = 0;
            }
            if (agua <= 0.1 && vida > 0 && l.random.nextInt(2) == 0) vida--;   // fuego sin agua: se daña
            Direction f = getBlockState().getValue(FuenteBlock.FACING);
            l.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5 - f.getStepX() * 0.28, worldPosition.getY() + 1.55,
                    worldPosition.getZ() + 0.5 - f.getStepZ() * 0.28, 1, 0.03, 0.05, 0.03, 0.01);
            if (l.getGameTime() % 80 < 20) com.imcraft.profesiones.mochila.MochilaEventos.ruido(l, worldPosition, a().caldera_ruido);
            if (l.random.nextInt(3) == 0) l.playSound(null, worldPosition, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 0.9F);
        } else presion = Math.max(0, presion - 1);
        if (potencia() > 0.05) {
            agua = Math.max(0, agua - 0.05 - dadoUltimo * 0.02);
            if (l.random.nextInt(4) == 0) l.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.25F, 0.5F);
            if (vida > 0 && l.random.nextInt(900) == 0) vida--;
        }
        // válvula de seguridad: muy gastada y a tope, puede reventar
        if (presion >= 99 && vida < 20 && l.random.nextInt(200) == 0) {
            l.removeBlock(worldPosition, false);
            l.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 2.5F, Level.ExplosionInteraction.BLOCK);
        } else if (presion >= 99 && l.random.nextInt(6) == 0) {
            l.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.6F);   // la válvula suelta vapor
            l.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 4, 0.1, 0.1, 0.1, 0.02);
            presion = 92;
        }
    }

    /** 5.15.5: generador de biogás: toma gas del biodigestor pegado; gasta 1 unidad cada {@code biogas_unidad_s} a tope. */
    private void biogas(ServerLevel l) {
        if (gas < 31)
            for (Direction d : Direction.values())
                if (l.getBlockEntity(worldPosition.relative(d)) instanceof com.imcraft.profesiones.block.quimica.ProcesoBlockEntity b) {
                    gas += b.sacarGas(1);
                    break;
                }
        if (!encendido) return;
        if (gas <= 0 || vida <= 0) {
            encendido = false;
            l.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 0.7F);
            return;
        }
        double carga = Math.min(1, dadoUltimo / Math.max(0.1, a().biogas_us));
        gas = Math.max(0, gas - (0.15 + 0.85 * carga) / a().biogas_unidad_s);
        if (vida > 0 && l.random.nextInt(700) == 0) vida--;
        if (l.getGameTime() % 80 < 20) com.imcraft.profesiones.mochila.MochilaEventos.ruido(l, worldPosition, a().biogas_ruido);
        if (l.random.nextInt(3) == 0) l.playSound(null, worldPosition, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.3F, 0.8F);
        Direction f = getBlockState().getValue(FuenteBlock.FACING);
        l.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5 - f.getStepX() * 0.35, worldPosition.getY() + 0.95,
                worldPosition.getZ() + 0.5 - f.getStepZ() * 0.35, 1, 0.02, 0.02, 0.02, 0.005);
        // fuga: muy lleno y con fuego al lado
        if (gas >= 28 && l.random.nextInt(200) == 0 && fuegoCerca(l, worldPosition)) {
            l.removeBlock(worldPosition, false);
            l.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 2F, true, Level.ExplosionInteraction.BLOCK);
        }
    }

    private static boolean fuegoCerca(Level l, BlockPos pos) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            BlockState b = l.getBlockState(q);
            if (b.is(net.minecraft.tags.BlockTags.FIRE) || b.is(net.minecraft.world.level.block.Blocks.LAVA)
                    || (b.getBlock() instanceof CampfireBlock && b.getValue(CampfireBlock.LIT))) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ caldera: combustible

    /** Segundos que da un objeto como combustible (0 = no sirve). */
    public static int segundos(ItemStack st) {
        if (st.isEmpty()) return 0;
        if (st.is(Items.COAL_BLOCK)) return 720;
        if (st.is(Items.COAL) || st.is(Items.CHARCOAL)) return 80;
        if (st.is(ItemTags.LOGS_THAT_BURN)) return 40;
        if (st.is(ItemTags.PLANKS)) return 10;
        if (st.is(Items.STICK)) return 2;
        return 0;
    }

    /** Prende el siguiente combustible guardado; false si no hay. */
    public boolean siguiente() {
        if (lena.isEmpty()) return false;
        quema = segundos(lena);
        lena.shrink(1);
        if (lena.isEmpty()) lena = ItemStack.EMPTY;
        setChanged();
        return quema > 0;
    }

    public int cabeLena(ItemStack st) {
        if (segundos(st) <= 0) return 0;
        if (lena.isEmpty()) return Math.min(st.getCount(), st.getMaxStackSize());
        if (!ItemStack.isSameItemSameTags(lena, st)) return 0;
        return Math.min(st.getCount(), lena.getMaxStackSize() - lena.getCount());
    }

    public void meterLena(ItemStack st, int k) {
        if (lena.isEmpty()) lena = st.copyWithCount(k);
        else lena.grow(k);
        setChanged();
    }

    private final class Tolva implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int s) {
            if (tipo() != FuenteTipo.CALDERA) return ItemStack.EMPTY;
            if (s == 0) return lena;
            return ceniza > 0 ? new ItemStack(ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("imcraftprof", "ceniza")), ceniza) : ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack insertItem(int s, @NotNull ItemStack st, boolean simular) {
            if (tipo() != FuenteTipo.CALDERA || s != 0) return st;
            int k = cabeLena(st);
            if (k <= 0) return st;
            if (!simular) meterLena(st, k);
            return st.copyWithCount(st.getCount() - k);
        }

        @Override
        public @NotNull ItemStack extractItem(int s, int n, boolean simular) {
            if (tipo() != FuenteTipo.CALDERA || s != 1 || ceniza <= 0) return ItemStack.EMPTY;
            int q = Math.min(n, ceniza);
            ItemStack out = getStackInSlot(1).copyWithCount(q);
            if (!simular) {
                ceniza -= q;
                setChanged();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int s) {
            return 64;
        }

        @Override
        public boolean isItemValid(int s, @NotNull ItemStack st) {
            return s == 0 && segundos(st) > 0;
        }
    }

    // ------------------------------------------------------------------ texto

    public String estado() {
        String v = vida <= 0 ? " · DESCOMPUESTA (refacciones)" : " · vida " + vida + " %";
        return switch (tipo()) {
            case TURBINA -> String.format(Locale.ROOT, "Turbina de río: agua %.0f %% · sucia %.0f %% (trapo) · da %.1f u/s%s.", fuerza * 100, sucio, potencia(), v);
            case TERMOPAR -> fuerza > 0 ? String.format(Locale.ROOT, "Termopar: fogata encendida, da %.1f u/s.", potencia())
                    : "Termopar: no hay una fogata encendida pegada.";
            case CALDERA -> String.format(Locale.ROOT, "Caldera: %s · presión %.0f %% · agua %.0f / %.0f L · combustible %s · ceniza %d · da %.1f u/s%s.",
                    quema > 0 ? "encendida" : "apagada", presion, agua, a().caldera_agua_l,
                    lena.isEmpty() ? "nada" : lena.getCount() + " " + lena.getHoverName().getString().toLowerCase(), ceniza, potencia(), v);
            case BIOGAS -> String.format(Locale.ROOT, "Generador de biogás: %s · gas %.1f / 32 · da %.1f u/s%s.", encendido ? "EN MARCHA" : "apagado",
                    gas, potencia(), v);
        };
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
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
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && tipo() == FuenteTipo.CALDERA) return tolva.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        tolva.invalidate();
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putDouble("fuerza", fuerza);
        t.putDouble("sucio", sucio);
        t.putDouble("agua", agua);
        t.putDouble("presion", presion);
        t.putDouble("quema", quema);
        t.putInt("vida", vida);
        t.putInt("ceniza", ceniza);
        t.putInt("quemados", quemados);
        t.putBoolean("trab", trabajando);
        t.putDouble("gas", gas);
        t.putBoolean("on", encendido);
        if (!lena.isEmpty()) t.put("lena", lena.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        fuerza = t.getDouble("fuerza");
        sucio = t.getDouble("sucio");
        agua = t.getDouble("agua");
        presion = t.getDouble("presion");
        quema = t.getDouble("quema");
        vida = t.contains("vida") ? t.getInt("vida") : 100;
        ceniza = t.getInt("ceniza");
        quemados = t.getInt("quemados");
        trabajando = t.getBoolean("trab");
        gas = t.getDouble("gas");
        encendido = t.getBoolean("on");
        lena = t.contains("lena") ? ItemStack.of(t.getCompound("lena")) : ItemStack.EMPTY;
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
