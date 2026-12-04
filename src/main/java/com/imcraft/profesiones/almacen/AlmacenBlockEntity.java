package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.server.Carga;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Contenido de un contenedor (5.14.0): «objeto -> cantidad», sin espacios. Cada objeto ocupa lo que ocuparía en un cofre
 * (64 / pila máxima «lugares»). Se guarda bajo la clave {@link #TAG} para que el botín (copy_nbt) lo lleve en el objeto
 * al romperlo. Las tolvas ven un espacio por tipo más uno vacío para meter.
 */
public class AlmacenBlockEntity extends BlockEntity {

    public static final String TAG = "Almacen";

    /** Clave de un tipo de objeto: el objeto con sus etiquetas, cantidad 1. */
    public static final class Clave {
        public final ItemStack st;
        private final int hash;

        public Clave(ItemStack s) {
            this.st = s.copyWithCount(1);
            this.hash = Objects.hash(st.getItem(), st.getTag());
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Clave c && ItemStack.isSameItemSameTags(st, c.st);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }

    /** cantidad y orden de llegada («recientes»). */
    public static final class Cuenta {
        public long n;
        public long orden;

        Cuenta(long n, long orden) {
            this.n = n;
            this.orden = orden;
        }
    }

    private final LinkedHashMap<Clave, Cuenta> datos = new LinkedHashMap<>();
    private double usados;
    private long siguiente;
    /** Sube con cada cambio: las terminales abiertas reenvían la lista cuando cambia. */
    private int version;
    @Nullable private UUID dueno;
    // 5.14.2: candado en la toma y marca de forzado
    private boolean candado, forzado;
    @Nullable private UUID candadoDe;
    private String forzadoPor = "";
    private int golpes;
    private long ultimoGolpe;
    // 5.14.3: deterioro (100 = nuevo, 0 = la toma se atora), último repaso y protección con sebo
    private double estado = 100;
    private long repaso, tratadoHasta, ultimoArreglo;

    public AlmacenBlockEntity(BlockPos pos, BlockState st) {
        super(AlmacenRegistro.BE.get(), pos, st);
    }

    public AlmacenRegistro.Tamano tamano() {
        return getBlockState().getBlock() instanceof AlmacenBlock b ? b.tamano : AlmacenRegistro.Tamano.CHICO;
    }

    public long capacidad() {
        return tamano().lugares;
    }

    public static double lugares(ItemStack st, long n) {
        return n * 64.0 / Math.max(1, st.getMaxStackSize());
    }

    public double usados() {
        return usados;
    }

    public int version() {
        return version;
    }

    public Map<Clave, Cuenta> datos() {
        return datos;
    }

    public void dueno(@Nullable UUID u) {
        dueno = u;
        setChanged();
    }

    @Nullable
    public UUID dueno() {
        return dueno;
    }

    // ------------------------------------------------------------------ candado (5.14.2)

    public boolean candado() {
        return candado;
    }

    public boolean forzado() {
        return forzado;
    }

    public String forzadoPor() {
        return forzadoPor;
    }

    @Nullable
    public UUID candadoDe() {
        return candadoDe;
    }

    /** Puede abrirlo (terminal), sacar y picarlo: sin candado, el que lo puso, o en creativo. */
    public boolean puede(net.minecraft.world.entity.player.Player p) {
        return !candado || p.getAbilities().instabuild || p.getUUID().equals(candadoDe);
    }

    public void ponerCandado(UUID quien) {
        candado = true;
        candadoDe = quien;
        forzado = false;
        forzadoPor = "";
        estado();
    }

    public void quitarCandado() {
        candado = false;
        estado();
    }

    /** Un golpe de cizalla o palanca: cuántos lleva, o -1 si fue muy seguido (no cuenta). */
    public int golpe(long ahora) {
        if (ahora - ultimoGolpe < 8) return -1;
        if (ahora - ultimoGolpe > 60) golpes = 0;
        ultimoGolpe = ahora;
        return ++golpes;
    }

    public int golpes() {
        return golpes;
    }

    public void forzar(String quien) {
        candado = false;
        forzado = true;
        forzadoPor = quien;
        golpes = 0;
        estado();
    }

    /** El dueño ya vio que lo forzaron (se quita la marca al ponerle candado nuevo o al revisarlo él). */
    public void visto() {
        forzadoPor = "";
        setChanged();
    }

    /** Pone el candado y la marca en el bloque (se ven). */
    public void estado() {
        setChanged();
        if (level == null || level.isClientSide) return;
        BlockState st = getBlockState();
        if (!(st.getBlock() instanceof AlmacenBlock)) return;
        int dg = estado >= 60 ? 0 : estado >= 25 ? 1 : 2;
        BlockState nuevo = st.setValue(AlmacenBlock.CANDADO, candado).setValue(AlmacenBlock.FORZADO, forzado).setValue(AlmacenBlock.DESGASTE, dg);
        if (nuevo != st) level.setBlock(worldPosition, nuevo, 3);
    }

    // ------------------------------------------------------------------ deterioro y mantenimiento (5.14.3)

    /** Puntos por día de juego (24 000 ticks) bajo techo y sin agua. */
    public static double desgasteBase(AlmacenRegistro.Tamano t) {
        return switch (t) {
            case CHICO -> 0.6;
            case MEDIANO -> 0.4;
            default -> 0.3;
        };
    }

    public double estadoActual() {
        return estado;
    }

    /** Estado 0: la toma se atoró (no abre ni deja pasar a las tolvas) hasta repararlo. */
    public boolean atorado() {
        return estado <= 0;
    }

    public boolean tratado() {
        return level != null && level.getGameTime() < tratadoHasta;
    }

    public boolean esMadera() {
        return tamano() == AlmacenRegistro.Tamano.CHICO;
    }

    /** ¿Le pega el agua? Sin techo encima o con agua al lado. */
    public boolean expuesto() {
        if (level == null) return false;
        if (level.canSeeSky(worldPosition.above())) return true;
        for (Direction d : Direction.values())
            if (level.getFluidState(worldPosition.relative(d)).is(net.minecraft.tags.FluidTags.WATER)) return true;
        return false;
    }

    /** Al poner el contenedor: el reloj empieza ahora (lo que pasó guardado como objeto no cuenta). */
    public void reiniciarReloj() {
        if (level != null) repaso = level.getGameTime();
    }

    /**
     * Aplica el deterioro del tiempo que pasó desde el último repaso (se llama al usarlo, al abrir la terminal, con las
     * tolvas y en los ticks al azar del bloque). Con estado bajo y expuesto, se moja lo delicado.
     */
    public void revisar() {
        if (level == null || level.isClientSide) return;
        long ahora = level.getGameTime();
        if (repaso == 0 || repaso > ahora) repaso = ahora;
        long pasado = ahora - repaso;
        if (pasado < 200) return;
        repaso = ahora;
        double dias = pasado / 24000.0;
        boolean exp = expuesto();
        double vel = desgasteBase(tamano()) * (exp ? (level.isRainingAt(worldPosition.above()) ? 6 : 3) : 1);
        if (ahora < tratadoHasta) vel *= 0.5;
        double antes = estado;
        estado = Math.max(0, estado - vel * dias);
        if (estado < 50 && exp) mojar(dias);
        if (Math.floor(antes) != Math.floor(estado)) cambio();
        estado();
    }

    /** Lo delicado se moja: se pierde una parte (los electrodos quedan mojados). */
    private void mojar(double dias) {
        double parte = Math.min(1, 0.03 * dias * (estado < 25 ? 2 : 1));
        if (parte <= 0) return;
        java.util.List<Clave> mojar = new ArrayList<>();
        for (Clave c : datos.keySet()) if (delicado(c.st)) mojar.add(c);
        for (Clave c : mojar) {
            Cuenta q = datos.get(c);
            if (q == null) continue;
            long k = (long) Math.floor(q.n * parte);
            if (k == 0 && level.random.nextDouble() < q.n * parte) k = 1;
            if (k <= 0) continue;
            ItemStack fuera = sacar(c.st, k, false);
            if (c.st.getItem() instanceof com.imcraft.profesiones.item.ElectrodoItem && !fuera.isEmpty()) {
                ItemStack moj = c.st.copy();
                moj.getOrCreateTag().putBoolean("mojado", true);
                meter(moj, fuera.getCount(), false);
            }
        }
    }

    public static boolean delicado(ItemStack st) {
        if (st.getItem() instanceof com.imcraft.profesiones.item.ElectrodoItem) return !com.imcraft.profesiones.item.ElectrodoItem.mojado(st);
        String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem()));
        String p = id.substring(id.indexOf(':') + 1);
        return p.equals("gunpowder") || p.equals("paper") || p.equals("sugar") || p.contains("flour") || p.contains("harina")
                || p.contains("salitre") || p.contains("polvora") || p.startsWith("revista_") || p.startsWith("diy_") || p.equals("book")
                || p.contains("cigar") || p.contains("tobacco") || p.contains("tabaco") || p.equals("sal") || p.contains("cerillo") || p.contains("match");
    }

    /** Arreglo: suma estado (tope 100). Devuelve false si fue muy seguido (para no gastar de más al dejar apretado). */
    public boolean arreglar(double puntos, int diasSebo) {
        if (level == null) return false;
        long ahora = level.getGameTime();
        if (ahora - ultimoArreglo < 10) return false;
        ultimoArreglo = ahora;
        revisar();
        estado = Math.min(100, estado + puntos);
        if (diasSebo > 0) tratadoHasta = ahora + diasSebo * 24000L;
        cambio();
        estado();
        return true;
    }

    /** Al ampliarlo queda como nuevo (lleva cuerpo nuevo); se llama sobre la etiqueta copiada. */
    public static void comoNuevo(CompoundTag almacen) {
        almacen.putDouble("est", 100);
        almacen.remove("ut");
    }

    /** Cuántos de este objeto caben todavía. */
    public long caben(ItemStack st) {
        double libre = capacidad() - usados;
        if (libre <= 0) return 0;
        return (long) Math.floor(libre * Math.max(1, st.getMaxStackSize()) / 64.0 + 1e-9);
    }

    /** Mete hasta n; devuelve cuántos entraron. */
    public long meter(ItemStack st, long n, boolean simular) {
        if (st.isEmpty() || n <= 0) return 0;
        if (st.getItem() instanceof AlmacenItem && AlmacenItem.tieneContenido(st)) return 0;   // nada de contenedores llenos adentro
        long k = Math.min(n, caben(st));
        if (k <= 0 || simular) return Math.max(0, k);
        Clave c = new Clave(st);
        Cuenta q = datos.get(c);
        if (q == null) datos.put(c, new Cuenta(k, ++siguiente));
        else {
            q.n += k;
            q.orden = ++siguiente;
        }
        usados += lugares(st, k);
        cambio();
        return k;
    }

    /** Saca hasta n del tipo; devuelve la pila sacada (puede pasar de 64 solo si la pides así: quien llama limita). */
    public ItemStack sacar(ItemStack tipo, long n, boolean simular) {
        if (tipo.isEmpty() || n <= 0) return ItemStack.EMPTY;
        Clave c = new Clave(tipo);
        Cuenta q = datos.get(c);
        if (q == null || q.n <= 0) return ItemStack.EMPTY;
        int k = (int) Math.min(Math.min(n, q.n), Integer.MAX_VALUE);
        ItemStack out = c.st.copyWithCount(k);
        if (simular) return out;
        q.n -= k;
        if (q.n <= 0) datos.remove(c);
        usados = Math.max(0, usados - lugares(c.st, k));
        cambio();
        return out;
    }

    public long cuantos(ItemStack tipo) {
        Cuenta q = datos.get(new Clave(tipo));
        return q == null ? 0 : q.n;
    }

    private void cambio() {
        version++;
        setChanged();
        if (level != null && !level.isClientSide) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    private void recalcular() {
        usados = 0;
        for (var e : datos.entrySet()) usados += lugares(e.getKey().st, e.getValue().n);
    }

    /** Kilos de lo de adentro (para el objeto al romperlo y el peso de carga). */
    public double kgContenido() {
        double kg = 0;
        for (var e : datos.entrySet()) kg += Carga.pieza(e.getKey().st) * e.getValue().n;
        return kg;
    }

    // ------------------------------------------------------------------ guardar

    public CompoundTag escribir() {
        CompoundTag t = new CompoundTag();
        ListTag l = new ListTag();
        for (var e : datos.entrySet()) {
            CompoundTag x = e.getKey().st.save(new CompoundTag());
            x.putLong("n", e.getValue().n);
            x.putLong("o", e.getValue().orden);
            l.add(x);
        }
        t.put("l", l);
        t.putLong("s", siguiente);
        // resumen para la descripción y el peso del objeto (sin leer todo)
        t.putDouble("u", usados);
        t.putInt("t", datos.size());
        t.putDouble("kg", kgContenido());
        if (dueno != null) t.putUUID("d", dueno);
        if (candado) t.putBoolean("cand", true);
        if (candadoDe != null) t.putUUID("cd", candadoDe);
        if (forzado) t.putBoolean("fz", true);
        if (!forzadoPor.isEmpty()) t.putString("fzq", forzadoPor);
        t.putDouble("est", estado);
        if (repaso != 0) t.putLong("ut", repaso);
        if (tratadoHasta != 0) t.putLong("trat", tratadoHasta);
        return t;
    }

    public void leer(CompoundTag t) {
        datos.clear();
        ListTag l = t.getList("l", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag x = l.getCompound(i);
            ItemStack st = ItemStack.of(x);
            long n = x.getLong("n");
            if (st.isEmpty() || n <= 0) continue;
            Clave c = new Clave(st);
            Cuenta q = datos.get(c);
            if (q == null) datos.put(c, new Cuenta(n, x.getLong("o")));
            else q.n += n;
        }
        siguiente = t.getLong("s");
        dueno = t.hasUUID("d") ? t.getUUID("d") : null;
        candado = t.getBoolean("cand");
        candadoDe = t.hasUUID("cd") ? t.getUUID("cd") : null;
        forzado = t.getBoolean("fz");
        forzadoPor = t.getString("fzq");
        estado = t.contains("est") ? t.getDouble("est") : 100;
        repaso = t.getLong("ut");
        tratadoHasta = t.getLong("trat");
        recalcular();
        version++;
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.put(TAG, escribir());
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        if (t.contains(TAG)) leer(t.getCompound(TAG));
    }

    /** Al cliente no le hace falta el contenido (no se dibuja). */
    @Override
    public CompoundTag getUpdateTag() {
        return new CompoundTag();
    }

    // ------------------------------------------------------------------ tolvas

    private final LazyOptional<IItemHandler> manejador = LazyOptional.of(Manejador::new);

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return manejador.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        manejador.invalidate();
    }

    /** Un espacio por tipo (con hasta una pila) y uno vacío al final para meter cualquier cosa. */
    private final class Manejador implements IItemHandler {
        private List<Clave> lista = new ArrayList<>();
        private int listaVersion = -1;

        private List<Clave> lista() {
            if (listaVersion != version) {
                lista = new ArrayList<>(datos.keySet());
                listaVersion = version;
            }
            return lista;
        }

        @Override
        public int getSlots() {
            return lista().size() + 1;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            List<Clave> l = lista();
            if (slot < 0 || slot >= l.size()) return ItemStack.EMPTY;
            Clave c = l.get(slot);
            Cuenta q = datos.get(c);
            if (q == null) return ItemStack.EMPTY;
            return c.st.copyWithCount((int) Math.min(q.n, c.st.getMaxStackSize()));
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack st, boolean simulate) {
            if (st.isEmpty() || atorado()) return st;
            long k = meter(st, st.getCount(), simulate);
            if (k <= 0) return st;
            return k >= st.getCount() ? ItemStack.EMPTY : st.copyWithCount((int) (st.getCount() - k));
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            List<Clave> l = lista();
            if (candado || atorado() || slot < 0 || slot >= l.size() || amount <= 0) return ItemStack.EMPTY;   // con candado, las tolvas solo meten
            Clave c = l.get(slot);
            return sacar(c.st, Math.min(amount, c.st.getMaxStackSize()), simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack st) {
            return true;
        }
    }
}
