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
    // 5.14.5: apartado del congelador (15 % de la capacidad) y equipos de frío
    private final LinkedHashMap<Clave, Cuenta> frio = new LinkedHashMap<>();
    private double usadosFrio;
    private boolean camara, congelador;
    /** Momento en que la cámara se quedó sin luz (-1 = encendida o sin cámara). */
    private long apagadaDesde = -1;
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
    // 5.14.4: ratas adentro, agujero, parto pendiente, lo que les falta por roer, días sin comer, trampa y veneno
    private int ratas;
    private boolean agujero;
    private long parto, veneno;
    private double hambre, sinComer;
    private byte trampa;

    public AlmacenBlockEntity(BlockPos pos, BlockState st) {
        super(AlmacenRegistro.BE.get(), pos, st);
    }

    public AlmacenRegistro.Tamano tamano() {
        return getBlockState().getBlock() instanceof AlmacenBlock b ? b.tamano : AlmacenRegistro.Tamano.CHICO;
    }

    /** Capacidad de lo normal (sin el apartado del congelador). */
    public long capacidad() {
        return tamano().lugares - capFrio();
    }

    /** Capacidad del apartado del congelador (0 si no tiene). */
    public long capFrio() {
        return congelador ? (long) Math.floor(tamano().lugares * Math.max(0.01, Math.min(0.9,
                com.imcraft.profesiones.config.KitConfig.settings().congelador_parte))) : 0;
    }

    public double usadosFrio() {
        return usadosFrio;
    }

    public Map<Clave, Cuenta> frio() {
        return frio;
    }

    private Map<Clave, Cuenta> mapa(boolean f) {
        return f ? frio : datos;
    }

    /** No tiene nada (ni en el congelador). */
    public boolean vacio() {
        return datos.isEmpty() && frio.isEmpty();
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
        BlockState nuevo = st.setValue(AlmacenBlock.CANDADO, candado).setValue(AlmacenBlock.FORZADO, forzado).setValue(AlmacenBlock.DESGASTE, dg)
                .setValue(AlmacenBlock.AGUJERO, agujero).setValue(AlmacenBlock.CAMARA, camara ? (congelador ? 2 : 1) : 0)
                .setValue(AlmacenBlock.HELADO, encendida());
        if (nuevo != st) level.setBlock(worldPosition, nuevo, 3);
        // 5.14.4: rasguños en la terminal pegada al frente
        Direction f = st.getValue(AlmacenBlock.FACING);
        BlockPos tp = worldPosition.relative(f);
        BlockState ts = level.getBlockState(tp);
        if (ts.getBlock() instanceof TerminalBlock && ts.getValue(TerminalBlock.FACING) == f && ts.getValue(TerminalBlock.RASGUNOS) != (ratas > 0))
            level.setBlock(tp, ts.setValue(TerminalBlock.RASGUNOS, ratas > 0), 3);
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
        long desde = repaso;
        repaso = ahora;
        double dias = pasado / (double) com.imcraft.profesiones.server.Tiempo.dia();
        boolean exp = expuesto();
        double vel = desgasteBase(tamano()) * (exp ? (level.isRainingAt(worldPosition.above()) ? 6 : 3) : 1);
        if (ahora < tratadoHasta) vel *= 0.5;
        if (ratas > 0) vel += com.imcraft.profesiones.config.KitConfig.settings().ratas_orin * ratas * (esMadera() ? 1 : 2);   // 5.14.4: orín
        double antes = estado;
        estado = Math.max(0, estado - vel * dias);
        if (estado < 50 && exp) mojar(dias);
        ratas(dias, ahora);
        frio(desde, ahora);   // 5.14.5
        if (Math.floor(antes) != Math.floor(estado)) cambio();
        estado();
    }

    // ------------------------------------------------------------------ cámara fría y congelador (5.14.5)

    public boolean camara() {
        return camara;
    }

    public boolean congelador() {
        return congelador;
    }

    /** Con cámara y con luz. */
    public boolean encendida() {
        return camara && apagadaDesde < 0;
    }

    public void ponerCamara() {
        camara = true;
        apagadaDesde = -1;
        estado();
    }

    public void ponerCongelador() {
        congelador = true;
        estado();
    }

    /** Unidades de corriente por día de juego que gasta ahora. */
    public double gastoDia() {
        var a = com.imcraft.profesiones.config.KitConfig.settings();
        return (camara ? a.camara_gasto_dia : 0) + (congelador ? a.congelador_gasto_dia : 0);
    }

    /**
     * El tiempo que pasó, para el frío: cobra la corriente (de baterías si no hay red ni generador ni fuente casera; si no
     * alcanza, se apaga en el momento en que se acabó) y pone al día la comida de adentro. Con estado bajo, la comida se
     * echa a perder más rápido (tenga o no cámara).
     */
    private void frio(long desde, long ahora) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        var a = com.imcraft.profesiones.config.KitConfig.settings();
        boolean estabaApagada = apagadaDesde >= 0;
        if (camara) {
            // 5.15.0: se cuenta en la red cada segundo (RedElectrica); aquí solo se renueva y se ve si tiene luz
            boolean luz = com.imcraft.profesiones.server.RedElectrica.consumir(sl, worldPosition, gastoDia() / 1200.0, 6000,
                    getBlockState().getBlock(), false, congelador ? "Cámara fría y congelador" : "Cámara fría");
            if (luz) apagadaDesde = -1;
            else if (apagadaDesde < 0) {
                long corte = com.imcraft.profesiones.world.WorldServices.powerOutSince(sl);
                apagadaDesde = Math.max(desde, corte >= 0 ? corte : desde);
            }
            if (encendida() && level.random.nextDouble() < 0.3)
                level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 0.25f, 0.6f);
        }
        if (!com.imcraft.profesiones.server.Comida.activa()) return;
        double f = estado < 25 ? a.almacen_comida_estado_25 : estado < 50 ? a.almacen_comida_estado_50 : 1;
        double extra = Math.max(0, (ahora - desde) * (f - 1));
        byte amb = com.imcraft.profesiones.server.Comida.AMBIENTE;
        if (camara && (estabaApagada || apagadaDesde >= 0)) {   // estuvo sin luz: desde el corte cuenta como ambiente
            long corte = estabaApagada ? Math.min(apagadaDesde < 0 ? ahora : apagadaDesde, ahora) : apagadaDesde;
            comida(false, amb, corte, extra);
            if (congelador) comida(true, amb, corte, 0);
            extra = 0;
        }
        if (encendida()) {
            comida(false, com.imcraft.profesiones.server.Comida.REFRI, -1, extra);
            if (congelador) comida(true, com.imcraft.profesiones.server.Comida.CONGELADOR, -1, 0);
        } else if (!camara) comida(false, amb, -1, extra);
    }

    /** Pone al día la comida de una sección (se vuelve a guardar con su NBT nuevo; la podrida se queda adentro). */
    private void comida(boolean f, byte nuevo, long corte, double extra) {
        var sl = (net.minecraft.server.level.ServerLevel) level;
        Map<Clave, Cuenta> m = mapa(f);
        List<Clave> claves = new ArrayList<>();
        for (Clave c : m.keySet()) if (c.st.isEdible()) claves.add(c);
        if (claves.isEmpty()) return;
        boolean cambio = false;
        for (Clave c : claves) {
            Cuenta q = m.remove(c);
            if (q == null) continue;
            List<ItemStack> sobras = new ArrayList<>();
            ItemStack r = com.imcraft.profesiones.server.Comida.revisarGuardada(sl, c.st.copy(), nuevo, corte, extra, sobras);
            if (r.getItem() != c.st.getItem()) cambio = true;
            if (r.isEmpty()) continue;
            Map<Clave, Cuenta> dest = m;
            Clave nc = new Clave(r);
            Cuenta ya = dest.get(nc);
            if (ya == null) dest.put(nc, new Cuenta(q.n, q.orden));
            else {
                ya.n += q.n;
                ya.orden = Math.max(ya.orden, q.orden);
            }
            for (ItemStack s : sobras) poner(f, s, (long) s.getCount() * q.n, q.orden);
        }
        recalcular();
        if (cambio) cambio();
        else version++;
    }

    // ------------------------------------------------------------------ ratas (5.14.4)

    public int ratas() {
        return ratas;
    }

    public boolean agujero() {
        return agujero;
    }

    public byte trampa() {
        return trampa;
    }

    public boolean envenenado() {
        return veneno > 0;
    }

    public void ponerTrampa(boolean cebo) {
        trampa = cebo ? Ratas.CON_CEBO : Ratas.ARMADA;
        setChanged();
    }

    public void quitarTrampa() {
        trampa = Ratas.SIN_TRAMPA;
        setChanged();
    }

    public void ponerVeneno() {
        if (level != null) veneno = level.getGameTime();
        setChanged();
    }

    /** Se tapó el agujero (tablones y clavos): si hay ratas, quedan atrapadas. */
    public void taparAgujero() {
        agujero = false;
        estado();
    }

    private static double tirada(double porDia, double dias) {
        return 1 - Math.pow(1 - Math.max(0, Math.min(0.99, porDia)), dias);
    }

    /** El tiempo que pasó, para las ratas: entrar, parir, caer en la trampa, morir por el veneno, roer, irse o morir de hambre. */
    private void ratas(double dias, long ahora) {
        var a = com.imcraft.profesiones.config.KitConfig.settings();
        if (!a.ratas_activas) return;
        var r = level.random;
        int antes = ratas;
        if (veneno > 0) {
            if (ratas > 0 && ahora - veneno >= 12000) muertas(ratas);
            if (ahora - veneno > com.imcraft.profesiones.server.Tiempo.dia() * a.ratas_veneno_dias) veneno = 0;
        }
        if (ratas == 0) {
            parto = 0;
            hambre = 0;
            sinComer = 0;
            if (esMadera() && veneno == 0) {
                boolean comida = hayComida();
                if (agujero || estado < 50 || comida) {
                    double pd = a.ratas_entrada * (estado < 50 ? 2 : 1) * (comida ? 2 : 1) * (agujero ? 2 : 1);
                    if (r.nextDouble() < tirada(pd, dias)) {
                        ratas = 1;
                        agujero = true;
                        if (r.nextDouble() < a.ratas_prenada) parto = ahora + (long) (com.imcraft.profesiones.server.Tiempo.dia() * (3 + 2 * r.nextDouble()));
                    }
                }
            }
            if (ratas == 0) {
                if (antes != 0) estado();
                return;
            }
        }
        if (parto > 0 && ahora >= parto) {   // nacen las crías
            ratas = Math.min(Math.max(1, a.ratas_max), ratas + 3 + r.nextInt(4));
            parto = 0;
            Ratas.chillido(level, worldPosition, true);
        } else if (parto == 0 && ratas >= 2 && ratas < a.ratas_max && r.nextDouble() < tirada(0.08, dias))
            parto = ahora + (long) (com.imcraft.profesiones.server.Tiempo.dia() * (3 + 2 * r.nextDouble()));
        if ((trampa == Ratas.ARMADA || trampa == Ratas.CON_CEBO) && r.nextDouble() < tirada(trampa == Ratas.CON_CEBO ? 0.9 : 0.5, dias)) {
            ratas--;
            trampa = Ratas.ATRAPO;
            Ratas.chillido(level, worldPosition, true);
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.TRIPWIRE_CLICK_ON, net.minecraft.sounds.SoundSource.BLOCKS, 0.9f, 0.8f);
        }
        if (ratas > 0) {
            hambre += dias * a.ratas_come * ratas;
            int k = (int) Math.min(5000, Math.floor(hambre));
            hambre -= k;
            if (k > 0) {
                int comido = roer(k);
                if (comido == 0) sinComer += dias;
                else sinComer = 0;
            }
            if (sinComer >= 1 && agujero && r.nextDouble() < 0.5) {   // nada que comer: se van (el agujero se queda)
                ratas = 0;
                parto = 0;
                sinComer = 0;
            } else if (sinComer >= 4 && !agujero) muertas(ratas);   // atrapadas sin comida
            if (ratas > 0 && r.nextDouble() < 0.35) Ratas.chillido(level, worldPosition, false);
        }
        // 5.16.3: por los tubos se pasan a otro contenedor de la red (cualquiera, también de metal)
        if (ratas > 0 && a.ratas_por_tubos > 0 && level instanceof net.minecraft.server.level.ServerLevel sl && RedTubos.conectado(level, worldPosition)
                && r.nextDouble() < tirada(a.ratas_por_tubos, dias)) {
            RedTubos.Red red = RedTubos.de(sl, worldPosition);
            List<BlockPos> otros = new ArrayList<>(red.contenedores);
            otros.remove(worldPosition);
            if (!otros.isEmpty() && level.getBlockEntity(otros.get(r.nextInt(otros.size()))) instanceof AlmacenBlockEntity o
                    && o.ratas < Math.max(1, a.ratas_max) && o.veneno == 0) {
                ratas--;
                o.ratas++;
                o.sinComer = 0;
                o.estado();
                o.cambio();
                Ratas.chillido(level, o.worldPosition, false);
            }
        }
        if (ratas == 0) parto = 0;
        if (antes != ratas) cambio();
        setChanged();
    }

    private boolean hayComida() {
        for (Clave c : datos.keySet()) if (Ratas.comida(c.st)) return true;
        return false;
    }

    /** Roe k unidades al azar de lo que se puede roer; devuelve cuántas. */
    private int roer(int k) {
        List<Clave> l = new ArrayList<>();
        for (Clave c : datos.keySet()) if (Ratas.roible(c.st)) l.add(c);
        int n = 0;
        while (n < k && !l.isEmpty()) {
            int i = level.random.nextInt(l.size());
            Clave c = l.get(i);
            Cuenta q = datos.get(c);
            if (q == null) {
                l.remove(i);
                continue;
            }
            long quiero = Math.min(q.n, Math.max(1, (k - n) / Math.max(1, l.size())));
            ItemStack fuera = sacar(c.st, quiero, false);
            n += fuera.getCount();
            if (fuera.isEmpty() || !datos.containsKey(c)) l.remove(i);
        }
        return n;
    }

    /** Mueren todas: quedan adentro como ratas muertas (aunque esté lleno). */
    private void muertas(int n) {
        if (n <= 0) return;
        ratas = 0;
        parto = 0;
        sinComer = 0;
        poner(false, new ItemStack(AlmacenRegistro.RATA_MUERTA.get()), n, ++siguiente);
        cambio();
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
        if (diasSebo > 0) tratadoHasta = ahora + diasSebo * com.imcraft.profesiones.server.Tiempo.dia();
        cambio();
        estado();
        return true;
    }

    /** Al ampliarlo queda como nuevo (lleva cuerpo nuevo); se llama sobre la etiqueta copiada. */
    public static void comoNuevo(CompoundTag almacen) {
        almacen.putDouble("est", 100);
        almacen.remove("ut");
        almacen.remove("ag");   // 5.14.4: cuerpo nuevo sin agujero; las ratas que había quedan atrapadas adentro
    }

    /** Cuántos de este objeto caben todavía. */
    public long caben(ItemStack st) {
        return caben(false, st);
    }

    public long caben(boolean f, ItemStack st) {
        if (f && !congelador) return 0;
        double libre = f ? capFrio() - usadosFrio : capacidad() - usados;
        if (libre <= 0) return 0;
        return (long) Math.floor(libre * Math.max(1, st.getMaxStackSize()) / 64.0 + 1e-9);
    }

    /** Mete hasta n; devuelve cuántos entraron. */
    public long meter(ItemStack st, long n, boolean simular) {
        return meter(false, st, n, simular);
    }

    /** f = en el apartado del congelador. */
    public long meter(boolean f, ItemStack st, long n, boolean simular) {
        if (st.isEmpty() || n <= 0) return 0;
        if (st.getItem() instanceof AlmacenItem && AlmacenItem.tieneContenido(st)) return 0;   // nada de contenedores llenos adentro
        long k = Math.min(n, caben(f, st));
        if (k <= 0 || simular) return Math.max(0, k);
        poner(f, st, k, ++siguiente);
        cambio();
        return k;
    }

    /** Pone sin revisar el lugar (lo usan meter y los cambios internos: comida que se pudre, ratas muertas). */
    private void poner(boolean f, ItemStack st, long k, long orden) {
        Map<Clave, Cuenta> m = mapa(f);
        Clave c = new Clave(st);
        Cuenta q = m.get(c);
        if (q == null) m.put(c, new Cuenta(k, orden));
        else {
            q.n += k;
            q.orden = Math.max(q.orden, orden);
        }
        if (f) usadosFrio += lugares(st, k);
        else usados += lugares(st, k);
    }

    /** Saca hasta n del tipo; devuelve la pila sacada (puede pasar de 64 solo si la pides así: quien llama limita). */
    public ItemStack sacar(ItemStack tipo, long n, boolean simular) {
        return sacar(false, tipo, n, simular);
    }

    public ItemStack sacar(boolean f, ItemStack tipo, long n, boolean simular) {
        if (tipo.isEmpty() || n <= 0) return ItemStack.EMPTY;
        Map<Clave, Cuenta> m = mapa(f);
        Clave c = new Clave(tipo);
        Cuenta q = m.get(c);
        if (q == null || q.n <= 0) return ItemStack.EMPTY;
        int k = (int) Math.min(Math.min(n, q.n), Integer.MAX_VALUE);
        ItemStack out = c.st.copyWithCount(k);
        if (simular) return out;
        q.n -= k;
        if (q.n <= 0) m.remove(c);
        if (f) usadosFrio = Math.max(0, usadosFrio - lugares(c.st, k));
        else usados = Math.max(0, usados - lugares(c.st, k));
        cambio();
        return out;
    }

    public long cuantos(ItemStack tipo) {
        return cuantos(false, tipo);
    }

    public long cuantos(boolean f, ItemStack tipo) {
        Cuenta q = mapa(f).get(new Clave(tipo));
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
        usadosFrio = 0;
        for (var e : frio.entrySet()) usadosFrio += lugares(e.getKey().st, e.getValue().n);
    }

    /** Kilos de lo de adentro (para el objeto al romperlo y el peso de carga). */
    public double kgContenido() {
        double kg = 0;
        for (var e : datos.entrySet()) kg += Carga.pieza(e.getKey().st) * e.getValue().n;
        for (var e : frio.entrySet()) kg += Carga.pieza(e.getKey().st) * e.getValue().n;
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
        if (!frio.isEmpty()) {
            ListTag lf = new ListTag();
            for (var e : frio.entrySet()) {
                CompoundTag x = e.getKey().st.save(new CompoundTag());
                x.putLong("n", e.getValue().n);
                x.putLong("o", e.getValue().orden);
                lf.add(x);
            }
            t.put("lf", lf);
        }
        t.putLong("s", siguiente);
        // resumen para la descripción y el peso del objeto (sin leer todo)
        t.putDouble("u", usados + usadosFrio);
        t.putInt("t", datos.size() + frio.size());
        if (camara) t.putBoolean("cam", true);
        if (congelador) t.putBoolean("cong", true);
        if (apagadaDesde >= 0) t.putLong("apag", apagadaDesde);
        t.putDouble("kg", kgContenido());
        if (dueno != null) t.putUUID("d", dueno);
        if (candado) t.putBoolean("cand", true);
        if (candadoDe != null) t.putUUID("cd", candadoDe);
        if (forzado) t.putBoolean("fz", true);
        if (!forzadoPor.isEmpty()) t.putString("fzq", forzadoPor);
        t.putDouble("est", estado);
        if (repaso != 0) t.putLong("ut", repaso);
        if (tratadoHasta != 0) t.putLong("trat", tratadoHasta);
        if (ratas > 0) t.putInt("rat", ratas);
        if (agujero) t.putBoolean("ag", true);
        if (parto != 0) t.putLong("parto", parto);
        if (veneno != 0) t.putLong("ven", veneno);
        if (trampa != 0) t.putByte("tram", trampa);
        if (hambre != 0) t.putDouble("ham", hambre);
        if (sinComer != 0) t.putDouble("sinc", sinComer);
        return t;
    }

    public void leer(CompoundTag t) {
        datos.clear();
        frio.clear();
        for (boolean f : new boolean[]{false, true}) {
            ListTag l = t.getList(f ? "lf" : "l", Tag.TAG_COMPOUND);
            Map<Clave, Cuenta> m = mapa(f);
            for (int i = 0; i < l.size(); i++) {
                CompoundTag x = l.getCompound(i);
                ItemStack st = ItemStack.of(x);
                long n = x.getLong("n");
                if (st.isEmpty() || n <= 0) continue;
                Clave c = new Clave(st);
                Cuenta q = m.get(c);
                if (q == null) m.put(c, new Cuenta(n, x.getLong("o")));
                else q.n += n;
            }
        }
        camara = t.getBoolean("cam");
        congelador = t.getBoolean("cong");
        apagadaDesde = t.contains("apag") ? t.getLong("apag") : -1;
        siguiente = t.getLong("s");
        dueno = t.hasUUID("d") ? t.getUUID("d") : null;
        candado = t.getBoolean("cand");
        candadoDe = t.hasUUID("cd") ? t.getUUID("cd") : null;
        forzado = t.getBoolean("fz");
        forzadoPor = t.getString("fzq");
        estado = t.contains("est") ? t.getDouble("est") : 100;
        repaso = t.getLong("ut");
        tratadoHasta = t.getLong("trat");
        ratas = t.getInt("rat");
        agujero = t.getBoolean("ag");
        parto = t.getLong("parto");
        veneno = t.getLong("ven");
        trampa = t.getByte("tram");
        hambre = t.getDouble("ham");
        sinComer = t.getDouble("sinc");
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
            // 5.16.2: tolva conectada: lo que entra a un contenedor de una red con luz se reparte por la red
            if (!simulate && level instanceof net.minecraft.server.level.ServerLevel sl && RedTubos.conectado(level, worldPosition)) {
                RedTubos.Red r = RedTubos.de(sl, worldPosition);
                if (r.luz && r.alAlcance(worldPosition)) {
                    RedTubos.Metido m = RedTubos.meter(sl, r, st, st.getCount(), null);
                    if (m.n() > 0) {
                        if (m.a() != null && !m.a().equals(worldPosition)) RedTubos.viaje(sl, r, worldPosition, m.a(), st);
                        return m.n() >= st.getCount() ? ItemStack.EMPTY : st.copyWithCount((int) (st.getCount() - m.n()));
                    }
                }
            }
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
