package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Aceite;
import com.imcraft.profesiones.server.RedElectrica;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Máquina de la planta de biodiésel (5.15.3b). Prensa eléctrica: exprime al 100 % gastando luz y pasa el aceite al reactor
 * pegado. Reactor: con aceite, etanol y lejía (4:1:1) calienta y mezcla un lote (gasta luz) y lo pasa al decantador
 * pegado. Decantador: separa biodiésel y glicerina y llena las garrafas. Todas se gastan (refacciones) y aceptan tolvas.
 */
public class PlantaBlockEntity extends BlockEntity {

    public double pasta, aceite, etanol, lejia, mezcla, biodiesel, glicerina;
    public int botellas, garrafasVacias, garrafasLlenas, progreso, vida = 100;
    /** Reactor: 0 llenando, 1 reaccionando, 2 listo (pasa al decantador). */
    public int fase;
    public boolean agitador, tanqueGrande, trabajando;
    /** Solo en el cliente (o enviado): llenado de 0 a 1 y giro. */
    public float nivel, angulo, ultimoPt;
    public long ultimoTick;
    private int contador;

    private final LazyOptional<IItemHandler> tolva = LazyOptional.of(() -> new Tolva());

    public PlantaBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.PLANTA_BE.get(), pos, st);
    }

    public PlantaTipo tipo() {
        return ((PlantaBlock) getBlockState().getBlock()).tipo;
    }

    private static KitConfig.Ajustes a() {
        return KitConfig.settings();
    }

    public double lote() {
        return tanqueGrande ? 128 : 64;
    }

    public static final double CAP_PASTA = 32, CAP_ACEITE_PRENSA = 64, CAP_DECANTADOR = 128;

    // ------------------------------------------------------------------ cada segundo

    public static void tick(Level l, BlockPos pos, BlockState st, PlantaBlockEntity be) {
        if (!(l instanceof ServerLevel sl) || (sl.getGameTime() + pos.asLong()) % 20 != 0) return;
        boolean antes = be.trabajando;
        float nivelAntes = be.nivel;
        be.trabajando = false;
        if (be.vida > 0) switch (be.tipo()) {
            case PRENSA -> be.prensa(sl);
            case REACTOR -> be.reactor(sl);
            case DECANTADOR -> be.decantador(sl);
        }
        be.nivel = (float) be.llenado();
        be.setChanged();
        if (antes != be.trabajando || Math.abs(nivelAntes - be.nivel) > 0.04) sl.sendBlockUpdated(pos, st, st, 3);
    }

    public double llenado() {
        return switch (tipo()) {
            case PRENSA -> aceite / CAP_ACEITE_PRENSA;
            case REACTOR -> Math.min(1, (fase == 0 ? aceite : fase == 1 ? aceite : mezcla) / lote());
            case DECANTADOR -> Math.min(1, (biodiesel + mezcla) / CAP_DECANTADOR);
        };
    }

    @Nullable
    private PlantaBlockEntity vecino(ServerLevel l, PlantaTipo t) {
        for (Direction d : Direction.values())
            if (l.getBlockEntity(worldPosition.relative(d)) instanceof PlantaBlockEntity p && p.tipo() == t) return p;
        return null;
    }

    private void prensa(ServerLevel l) {
        if (pasta > 1e-6 && aceite < CAP_ACEITE_PRENSA
                && RedElectrica.consumir(l, worldPosition, a().planta_prensa_us, 40, getBlockState().getBlock(), false, tipo().nombre)) {
            double q = Math.min(pasta, Math.min(a().planta_prensa_ls, CAP_ACEITE_PRENSA - aceite));
            pasta -= q;
            aceite += q;
            trabajando = true;
            if (l.random.nextInt(40) == 0) gastar(l, 1);
            if (l.random.nextInt(3) == 0) l.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.3F, 0.7F);
        }
        PlantaBlockEntity r = vecino(l, PlantaTipo.REACTOR);
        if (r != null && aceite > 0) aceite -= r.recibirAceite(aceite);
    }

    /** El reactor recibe aceite mientras está llenando; devuelve lo que entró. */
    public double recibirAceite(double q) {
        if (tipo() != PlantaTipo.REACTOR || fase != 0) return 0;
        double s = Math.max(0, Math.min(q, lote() - aceite));
        aceite += s;
        setChanged();
        return s;
    }

    /** ¿Puede arrancar un lote con lo que tiene? Devuelve null o qué falta. */
    @Nullable
    public String faltaParaLote() {
        if (aceite < 8) return String.format(Locale.ROOT, "Necesita al menos 8 L de aceite (tiene %.1f).", aceite);
        double n = Math.ceil(aceite / 4 - 1e-9);
        if (etanol < n) return String.format(Locale.ROOT, "Le falta etanol: %d botellas para %.0f L (tiene %.0f).", (int) n, aceite, etanol);
        if (lejia < n) return String.format(Locale.ROOT, "Le falta lejía: %d botellas para %.0f L (tiene %.0f).", (int) n, aceite, lejia);
        return null;
    }

    public void arrancarLote() {
        fase = 1;
        progreso = 0;
        setChanged();
    }

    private void reactor(ServerLevel l) {
        if (fase == 0 && aceite < lote()) {   // también toma del molino de piedras pegado
            for (Direction d : Direction.values())
                if (l.getBlockEntity(worldPosition.relative(d)) instanceof MolinoAceiteBlockEntity m && m.aceite > 0)
                    aceite += m.sacarAceite(lote() - aceite);
        }
        if (fase == 0 && aceite >= lote() - 1e-6 && faltaParaLote() == null) arrancarLote();
        if (fase == 1) {
            if (RedElectrica.consumir(l, worldPosition, a().planta_reactor_us, 40, getBlockState().getBlock(), false, tipo().nombre)) {
                progreso++;
                trabajando = true;
                if (l.random.nextInt(4) == 0) l.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.3F, 0.6F);
            }
            if (progreso >= (agitador ? a().planta_lote_s / 2 : a().planta_lote_s)) {
                double n = Math.ceil(aceite / 4 - 1e-9);
                etanol -= n;
                lejia -= n;
                mezcla = aceite;
                aceite = 0;
                fase = 2;
                gastar(l, 2);
                l.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
        }
        if (fase == 2) {
            PlantaBlockEntity d = vecino(l, PlantaTipo.DECANTADOR);
            if (d != null) mezcla -= d.recibirMezcla(Math.min(mezcla, 8));
            if (mezcla <= 1e-6) {
                mezcla = 0;
                fase = 0;
            }
        }
    }

    public double recibirMezcla(double q) {
        double s = Math.max(0, Math.min(q, CAP_DECANTADOR - biodiesel - mezcla));
        mezcla += s;
        setChanged();
        return s;
    }

    private void decantador(ServerLevel l) {
        if (mezcla > 1e-6) {
            double q = Math.min(mezcla, a().planta_decanta_ls);
            mezcla -= q;
            biodiesel += q;
            glicerina += q / 4;
            trabajando = true;
            if (l.random.nextInt(60) == 0) gastar(l, 1);
        }
        if (garrafasVacias == 0 && biodiesel > 0) {   // 5.15.3c: sin garrafas, al depósito grande pegado
            for (Direction d : Direction.values()) {
                DepositoBlockEntity dep = DepositoBlock.maestro(l, worldPosition.relative(d));
                if (dep == null) continue;
                double q = dep.meter("diesel", Math.min(biodiesel, 4), Math.min(biodiesel, 4));
                if (q > 0) biodiesel -= q;
                break;
            }
        }
        while (garrafasVacias > 0 && biodiesel >= 10 && garrafasLlenas < 16) {
            garrafasVacias--;
            garrafasLlenas++;
            biodiesel -= 10;
            l.playSound(null, worldPosition, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.1F);
        }
    }

    private void gastar(ServerLevel l, int n) {
        vida = Math.max(0, vida - n);
        if (vida == 0) l.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1F, 0.6F);
    }

    // ------------------------------------------------------------------ objetos que entran

    static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    static String id(ItemStack st) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(st.getItem()));
    }

    /** Cuántos de esta pila acepta (sin moverlos). */
    public int acepta(ItemStack st) {
        if (st.isEmpty() || vida <= 0) return 0;
        String id = id(st);
        switch (tipo()) {
            case PRENSA -> {
                double n = Aceite.porLitro(st);
                if (n <= 0) return 0;
                return Math.min(st.getCount(), (int) Math.floor((CAP_PASTA - pasta) * n + 1e-9));
            }
            case REACTOR -> {
                if (fase != 0) return 0;
                if (id.equals("imcraftprof:aceite") || id.equals("imcraftprof:aceite_usado"))
                    return Math.min(st.getCount(), (int) Math.floor(lote() - aceite + 1e-9));
                if (id.equals("imcraftprof:etanol")) return Math.min(st.getCount(), (int) Math.max(0, Math.ceil(lote() / 4) - etanol));
                if (id.equals("imcraftprof:lejia")) return Math.min(st.getCount(), (int) Math.max(0, Math.ceil(lote() / 4) - lejia));
                return 0;
            }
            case DECANTADOR -> {
                return id.equals("imcraftprof:garrafa") ? Math.min(st.getCount(), 16 - garrafasVacias) : 0;
            }
        }
        return 0;
    }

    /** Mete k objetos (no los quita de la pila); las botellas que quedan vacías se guardan (o devuelve cuántas). */
    public int meter(ItemStack st, int k) {
        String id = id(st);
        int vacias = 0;
        switch (tipo()) {
            case PRENSA -> pasta += k / Aceite.porLitro(st);
            case REACTOR -> {
                if (id.equals("imcraftprof:etanol")) etanol += k;
                else if (id.equals("imcraftprof:lejia")) lejia += k;
                else aceite += k;
                vacias = k;
            }
            case DECANTADOR -> garrafasVacias += k;
        }
        setChanged();
        return vacias;
    }

    private final class Tolva implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            if (slot != 1) return ItemStack.EMPTY;
            if (tipo() == PlantaTipo.REACTOR && botellas > 0) return new ItemStack(Items.GLASS_BOTTLE, Math.min(64, botellas));
            if (tipo() == PlantaTipo.DECANTADOR && garrafasLlenas > 0) return new ItemStack(item("imcraftprof:garrafa_biodiesel"), garrafasLlenas);
            return ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack st, boolean simular) {
            if (slot != 0) return st;
            int k = acepta(st);
            if (k <= 0) return st;
            if (!simular) botellas += meter(st, k);
            return st.copyWithCount(st.getCount() - k);
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int n, boolean simular) {
            ItemStack hay = getStackInSlot(slot);
            if (hay.isEmpty()) return ItemStack.EMPTY;
            int q = Math.min(n, hay.getCount());
            if (!simular) {
                if (tipo() == PlantaTipo.REACTOR) botellas -= q;
                else garrafasLlenas -= q;
                setChanged();
            }
            return hay.copyWithCount(q);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack st) {
            return slot == 0 && acepta(st) > 0;
        }
    }

    // ------------------------------------------------------------------ texto

    public String estado() {
        String v = vida <= 0 ? " DESCOMPUESTO (refacciones)" : " · vida " + vida + " %";
        return switch (tipo()) {
            case PRENSA -> String.format(Locale.ROOT, "Prensa eléctrica: pasta para %.1f L · aceite %.1f / %.0f L%s%s.", pasta, aceite,
                    CAP_ACEITE_PRENSA, trabajando ? " · trabajando" : pasta > 0 ? " · sin luz o llena" : "", v);
            case REACTOR -> String.format(Locale.ROOT, "Reactor (lote %.0f L%s%s): %s · aceite %.1f L · etanol %.0f · lejía %.0f%s%s.", lote(),
                    agitador ? ", agitador" : "", tanqueGrande ? ", tanque grande" : "",
                    fase == 0 ? "llenando" : fase == 1 ? String.format(Locale.ROOT, "reaccionando %d/%d s%s", progreso,
                            agitador ? a().planta_lote_s / 2 : a().planta_lote_s, trabajando ? "" : " (SIN LUZ)") : "listo: falta un decantador pegado",
                    aceite, etanol, lejia, botellas > 0 ? " · " + botellas + " botellas vacías" : "", v);
            case DECANTADOR -> String.format(Locale.ROOT, "Decantador: separando %.1f L · biodiésel %.1f L · glicerina %.0f · garrafas %d vacías, %d llenas%s.",
                    mezcla, biodiesel, Math.floor(glicerina), garrafasVacias, garrafasLlenas, v);
        };
    }

    // ------------------------------------------------------------------ guardar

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
        t.putDouble("etanol", etanol);
        t.putDouble("lejia", lejia);
        t.putDouble("mezcla", mezcla);
        t.putDouble("bio", biodiesel);
        t.putDouble("gli", glicerina);
        t.putInt("bot", botellas);
        t.putInt("gv", garrafasVacias);
        t.putInt("gll", garrafasLlenas);
        t.putInt("prog", progreso);
        t.putInt("fase", fase);
        t.putInt("vida", vida);
        t.putBoolean("agit", agitador);
        t.putBoolean("tanque", tanqueGrande);
        t.putBoolean("trab", trabajando);
        t.putFloat("nivel", nivel);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        pasta = t.getDouble("pasta");
        aceite = t.getDouble("aceite");
        etanol = t.getDouble("etanol");
        lejia = t.getDouble("lejia");
        mezcla = t.getDouble("mezcla");
        biodiesel = t.getDouble("bio");
        glicerina = t.getDouble("gli");
        botellas = t.getInt("bot");
        garrafasVacias = t.getInt("gv");
        garrafasLlenas = t.getInt("gll");
        progreso = t.getInt("prog");
        fase = t.getInt("fase");
        vida = t.contains("vida") ? t.getInt("vida") : 100;
        agitador = t.getBoolean("agit");
        tanqueGrande = t.getBoolean("tanque");
        trabajando = t.getBoolean("trab");
        nivel = t.getFloat("nivel");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
}
