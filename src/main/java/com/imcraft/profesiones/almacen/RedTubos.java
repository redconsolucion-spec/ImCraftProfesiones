package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.ViajePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * 5.16: la red de tubos neumáticos. Todo lo unido por tubos es una red: tubos, compresores, fuelles, terminales de red,
 * succionadores, mesas y contenedores (los que no dejan pasar el aire son el final del camino). El aire lo empujan los
 * compresores (con luz) y los fuelles (a pedal); cada uno llega hasta cierto número de tubos ({@code compresor_alcance},
 * {@code fuelle_alcance}). Un contenedor está «al alcance» si un motor con presión llega a él. Entran solo los
 * contenedores del dueño de la red o los que no tienen candado. Un tubo tapado no deja pasar; las fugas le quitan presión.
 * <p>
 * 5.16.1-5.16.2: sacar de toda la red (del más cercano al más lejano), meter con el reparto automático (congelador, refri
 * o normal según la comida y el cupo; solo con un compresor empujando: sin luz va al más cercano con lugar) y el viaje
 * de lo que pasa por los tubos (se ve en los de vidrio).
 */
public final class RedTubos {

    /** Tope de bloques que se recorren (para no colgar el servidor con redes enormes). */
    public static final int MAX = 4096;

    public static final class Red {
        @Nullable public UUID dueno;
        public int tubos, vidrio, fugas, tapones;
        /** Tubos y motores por donde puede pasar el aire (para los caminos). */
        final Set<Long> paso = new HashSet<>();
        /** Motores (compresores y fuelles) de la red. */
        public final List<BlockPos> motores = new ArrayList<>();
        /** Contenedores conectados que entran en la red (del dueño o sin candado). */
        public final List<BlockPos> contenedores = new ArrayList<>();
        /** Mesas, terminales y succionadores conectados. */
        public final List<BlockPos> aparatos = new ArrayList<>();
        /** Contenedor o aparato al alcance -> tubos desde el motor con presión más cercano. */
        public final Map<Long, Integer> alcance = new HashMap<>();
        /** Contenedores ajenos con candado (no entran). */
        public int ajenos;
        /** Se cortó el recorrido por tamaño. */
        public boolean enorme;
        /** Un compresor empuja (hay luz): reparte y va rápido. */
        public boolean luz;
        /** Ticks que tarda lo que viaja por cada tubo. */
        public int ticksPorTubo = 1;

        public boolean conFuerza() {
            return !alcance.isEmpty();
        }

        public boolean alAlcance(BlockPos c) {
            return alcance.containsKey(c.asLong());
        }

        public int distancia(BlockPos c) {
            return alcance.getOrDefault(c.asLong(), 0);
        }

        /** Los contenedores al alcance (sin los atorados), del más cercano al más lejano. */
        public List<AlmacenBlockEntity> utiles(Level l) {
            List<BlockPos> ps = new ArrayList<>(contenedores);
            ps.removeIf(p -> !alAlcance(p));
            ps.sort((a, b) -> Integer.compare(alcance.get(a.asLong()), alcance.get(b.asLong())));
            List<AlmacenBlockEntity> out = new ArrayList<>();
            for (BlockPos p : ps) if (l.getBlockEntity(p) instanceof AlmacenBlockEntity be && !be.atorado()) out.add(be);
            return out;
        }

        /** Suma de las versiones de los contenedores (cambia cuando algo entra o sale). */
        public long version(Level l) {
            long v = contenedores.size() * 31L + alcance.size() * 7L + (luz ? 1 : 0);
            for (BlockPos p : contenedores) if (l.getBlockEntity(p) instanceof AlmacenBlockEntity be) v = v * 31 + be.version();
            return v;
        }

        /** ¿Puede usarla este jugador? (el dueño, o cualquiera si no tiene dueño). */
        public boolean puede(net.minecraft.world.entity.player.Player p) {
            return dueno == null || p.getAbilities().instabuild || dueno.equals(p.getUUID());
        }
    }

    private record Guardada(Red red, long hasta, int version) {}

    private static final Map<ResourceKey<Level>, Map<Long, Guardada>> CACHE = new HashMap<>();
    private static int version;

    /** Algo cambió en alguna red (se puso o quitó un tubo, motor o contenedor): se vuelven a recorrer. */
    public static void cambio() {
        version++;
    }

    /** ¿Hay un tubo pegado a esta posición? (para saber rápido si algo está conectado). */
    public static boolean conectado(Level l, BlockPos p) {
        for (Direction d : Direction.values()) if (l.getBlockState(p.relative(d)).getBlock() instanceof TuboBlock) return true;
        return false;
    }

    /** La red de la que forma parte {@code inicio} (un tubo, motor, aparato o contenedor). Se guarda 1 s. */
    public static Red de(ServerLevel l, BlockPos inicio) {
        Map<Long, Guardada> m = CACHE.computeIfAbsent(l.dimension(), k -> new HashMap<>());
        long ahora = l.getGameTime();
        Guardada g = m.get(inicio.asLong());
        if (g != null && g.hasta > ahora && g.version == version) return g.red;
        if (m.size() > 512) m.clear();
        Red r = recorrer(l, inicio);
        m.put(inicio.asLong(), new Guardada(r, ahora + 20, version));
        return r;
    }

    private static Red recorrer(ServerLevel l, BlockPos inicio) {
        Red r = new Red();
        Set<Long> vistos = new HashSet<>();
        List<BlockPos> conts = new ArrayList<>();
        ArrayDeque<BlockPos> cola = new ArrayDeque<>();
        cola.add(inicio);
        vistos.add(inicio.asLong());
        while (!cola.isEmpty()) {
            if (vistos.size() > MAX) { r.enorme = true; break; }
            BlockPos p = cola.poll();
            BlockState st = l.getBlockState(p);
            if (!(st.getBlock() instanceof NodoTubo n)) continue;
            boolean pasa = n.dejaPasar();
            if (st.getBlock() instanceof TuboBlock t) {
                r.tubos++;
                if (t.tipo.vidrio()) r.vidrio++;
                if (st.getValue(TuboBlock.FUGA)) r.fugas++;
                if (st.getValue(TuboBlock.TAPON)) {
                    r.tapones++;
                    pasa = false;
                } else r.paso.add(p.asLong());
            } else if (st.getBlock() instanceof NeumaticoBlock) {
                r.motores.add(p);
                r.paso.add(p.asLong());
                if (r.dueno == null && l.getBlockEntity(p) instanceof NeumaticoBlockEntity nb) r.dueno = nb.dueno();
            } else if (st.getBlock() instanceof AlmacenBlock) conts.add(p);
            else r.aparatos.add(p);
            // los que no dejan pasar son final de camino, salvo donde empieza el recorrido
            if (!pasa && !p.equals(inicio)) continue;
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (!l.isLoaded(q) || !vistos.add(q.asLong())) continue;
                if (l.getBlockState(q).getBlock() instanceof NodoTubo) cola.add(q);
            }
        }
        for (BlockPos c : conts) {
            if (l.getBlockEntity(c) instanceof AlmacenBlockEntity be && be.candado() && r.dueno != null && !r.dueno.equals(be.candadoDe())) {
                r.ajenos++;
                continue;
            }
            r.contenedores.add(c);
        }
        alcance(l, r);
        return r;
    }

    /** Desde cada motor con presión, cuántos tubos le quedan por llegar (el que más tenga gana). */
    private static void alcance(ServerLevel l, Red r) {
        KitConfig.Ajustes a = KitConfig.settings();
        Map<Long, int[]> mejor = new HashMap<>();   // pos -> {lo que le queda, tubos recorridos}
        PriorityQueue<long[]> pq = new PriorityQueue<>((x, y) -> Long.compare(y[1], x[1]));
        boolean fuelle = false;
        for (BlockPos m : r.motores) {
            if (!(l.getBlockEntity(m) instanceof NeumaticoBlockEntity nb) || !nb.empuja()) continue;
            boolean f = nb.tipo() == NeumaticoTipo.FUELLE;
            if (f) fuelle = true;
            else r.luz = true;
            int alc = f ? a.fuelle_alcance : a.compresor_alcance;
            mejor.put(m.asLong(), new int[]{alc, 0});
            pq.add(new long[]{m.asLong(), alc, 0});
        }
        r.ticksPorTubo = r.luz ? Math.max(1, a.red_ticks_tubo) : Math.max(1, a.fuelle_ticks_tubo);
        if (!r.luz && !fuelle) return;
        Set<Long> finales = new HashSet<>();
        for (BlockPos c : r.contenedores) finales.add(c.asLong());
        for (BlockPos c : r.aparatos) finales.add(c.asLong());
        while (!pq.isEmpty()) {
            long[] e = pq.poll();
            int[] b = mejor.get(e[0]);
            if (b == null || b[0] != e[1] || b[1] != e[2]) continue;
            BlockPos p = BlockPos.of(e[0]);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                long k = q.asLong();
                if (finales.contains(k)) {
                    Integer ya = r.alcance.get(k);
                    if (ya == null || ya > e[2]) r.alcance.put(k, (int) e[2]);
                    continue;
                }
                if (!r.paso.contains(k)) continue;
                boolean esMotor = r.motores.contains(q);
                int queda = (int) e[1] - (esMotor ? 0 : 1);
                if (queda < 0) continue;
                int pasos = (int) e[2] + (esMotor ? 0 : 1);
                int[] ya = mejor.get(k);
                if (ya != null && (ya[0] > queda || (ya[0] == queda && ya[1] <= pasos))) continue;
                mejor.put(k, new int[]{queda, pasos});
                pq.add(new long[]{k, queda, pasos});
            }
        }
    }

    // ------------------------------------------------------------------ caminos y viajes (5.16.1)

    /** El camino por los tubos de {@code desde} a {@code hasta} (ambos incluidos), o null si no hay. */
    @Nullable
    public static List<BlockPos> camino(Red r, BlockPos desde, BlockPos hasta) {
        if (desde.equals(hasta)) return List.of(desde);
        Map<Long, Long> padre = new HashMap<>();
        ArrayDeque<BlockPos> cola = new ArrayDeque<>();
        long ini = desde.asLong(), fin = hasta.asLong();
        padre.put(ini, ini);
        cola.add(desde);
        while (!cola.isEmpty() && padre.size() < MAX) {
            BlockPos p = cola.poll();
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                long k = q.asLong();
                if (padre.containsKey(k)) continue;
                if (k == fin) {
                    padre.put(k, p.asLong());
                    List<BlockPos> out = new ArrayList<>();
                    for (long x = fin; ; x = padre.get(x)) {
                        out.add(0, BlockPos.of(x));
                        if (x == ini) break;
                    }
                    return out;
                }
                if (!r.paso.contains(k)) continue;
                padre.put(k, p.asLong());
                cola.add(q);
            }
        }
        return null;
    }

    /**
     * Manda a los jugadores cercanos el viaje de {@code st} de {@code desde} a {@code hasta} (se ve en los tubos de vidrio).
     * Devuelve los ticks que tarda.
     */
    public static int viaje(ServerLevel l, Red r, BlockPos desde, BlockPos hasta, ItemStack st) {
        List<BlockPos> c = camino(r, desde, hasta);
        int tubos = c == null ? r.distancia(hasta) : Math.max(1, c.size() - 2);
        int ticks = Math.min(KitConfig.settings().red_ticks_max, 4 + tubos * r.ticksPorTubo);
        if (c != null && c.size() > 2 && r.vidrio > 0 && !st.isEmpty()) {
            ViajePacket pk = new ViajePacket(c, st.copyWithCount(1), ticks);
            BlockPos medio = c.get(c.size() / 2);
            for (ServerPlayer p : l.players())
                if (p.blockPosition().distSqr(medio) < 96 * 96) Network.sendTo(p, pk);
        }
        return ticks;
    }

    // ------------------------------------------------------------------ lo que hay en la red

    public static String nombre(AlmacenBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return be.tamano().nombre + " (" + p.getX() + " " + p.getY() + " " + p.getZ() + ")";
    }

    /** Todo lo guardado en la red (o en los congeladores), sumado, con en qué contenedores está. */
    public static List<TerminalMenu.Entrada> lista(Level l, Red r, boolean frio) {
        Map<AlmacenBlockEntity.Clave, long[]> suma = new LinkedHashMap<>();
        Map<AlmacenBlockEntity.Clave, StringBuilder> donde = new HashMap<>();
        Map<AlmacenBlockEntity.Clave, Integer> cuantos = new HashMap<>();
        for (AlmacenBlockEntity be : r.utiles(l)) {
            Map<AlmacenBlockEntity.Clave, AlmacenBlockEntity.Cuenta> m = frio ? be.frio() : be.datos();
            for (var e : m.entrySet()) {
                long[] s = suma.computeIfAbsent(e.getKey(), k -> new long[2]);
                s[0] += e.getValue().n;
                s[1] = Math.max(s[1], e.getValue().orden);
                int k = cuantos.merge(e.getKey(), 1, Integer::sum);
                StringBuilder sb = donde.computeIfAbsent(e.getKey(), x -> new StringBuilder());
                if (k <= 3) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(nombre(be)).append(" · ").append(e.getValue().n);
                } else if (k == 4) sb.append("\n…y más");
            }
        }
        List<TerminalMenu.Entrada> out = new ArrayList<>(suma.size());
        for (var e : suma.entrySet())
            out.add(new TerminalMenu.Entrada(e.getKey().st, e.getValue()[0], e.getValue()[1], donde.get(e.getKey()).toString()));
        return out;
    }

    /** Lo sacado de la red y de dónde salió (el más lejano, para lo que tarda). */
    public record Sacado(ItemStack st, @Nullable BlockPos de) {}

    /** Saca hasta n del tipo, del contenedor más cercano al más lejano. */
    public static Sacado sacar(Level l, Red r, ItemStack tipo, long n, boolean frio) {
        ItemStack out = ItemStack.EMPTY;
        BlockPos de = null;
        for (AlmacenBlockEntity be : r.utiles(l)) {
            if (n <= 0) break;
            if (be.cuantos(frio, tipo) <= 0) continue;
            ItemStack s = be.sacar(frio, tipo, n, false);
            if (s.isEmpty()) continue;
            n -= s.getCount();
            de = be.getBlockPos();
            if (out.isEmpty()) out = s;
            else out.grow(s.getCount());
        }
        return new Sacado(out, de);
    }

    /** Cuántos hay en toda la red. */
    public static long cuantos(Level l, Red r, ItemStack tipo, boolean frio) {
        long t = 0;
        for (AlmacenBlockEntity be : r.utiles(l)) t += be.cuantos(frio, tipo);
        return t;
    }

    /** Lo que entró a la red, a dónde fue y el aviso (congelador lleno, sin refri…). */
    public record Metido(long n, @Nullable BlockPos a, String aviso) {}

    /**
     * Mete hasta n de {@code st} en la red. Con luz reparte: carne y pescado crudos al congelador, lo que se echa a perder
     * al refri, lo demás a los normales (por cupo: si se llena, al siguiente). Sin luz, al más cercano con lugar.
     * {@code frio} = true: directo a los congeladores (la pestaña de la terminal); null: reparto normal.
     */
    public static Metido meter(ServerLevel l, Red r, ItemStack st, long n, @Nullable Boolean frio) {
        if (st.isEmpty() || n <= 0) return new Metido(0, null, "");
        List<AlmacenBlockEntity> us = r.utiles(l);
        if (us.isEmpty()) return new Metido(0, null, "");
        long falta = n;
        BlockPos a = null;
        String aviso = "";
        if (frio != null && frio) {   // la pestaña del congelador
            for (AlmacenBlockEntity be : us) {
                if (falta <= 0) break;
                if (!be.congelador()) continue;
                long k = be.meter(true, st, falta, false);
                if (k > 0) { falta -= k; a = be.getBlockPos(); }
            }
            return new Metido(n - falta, a, falta > 0 ? "Ya no cabe en los congeladores de la red." : "");
        }
        if (!r.luz) {   // sin luz no reparte: al más cercano con lugar
            for (AlmacenBlockEntity be : us) {
                if (falta <= 0) break;
                long k = be.meter(false, st, falta, false);
                if (k > 0) { falta -= k; a = be.getBlockPos(); }
            }
            return new Metido(n - falta, a, falta > 0 ? "Ya no cabe en la red." : "");
        }
        byte d = com.imcraft.profesiones.server.Comida.reparto(l, st);
        List<AlmacenBlockEntity> conge = new ArrayList<>(), refri = new ArrayList<>(), normal = new ArrayList<>(), conCamara = new ArrayList<>();
        for (AlmacenBlockEntity be : us) {
            boolean frioOk = be.camara() && be.encendida();
            if (frioOk && be.congelador()) conge.add(be);
            if (frioOk) refri.add(be);
            if (be.camara()) conCamara.add(be);
            else normal.add(be);
        }
        normal.addAll(conCamara);
        if (d == 2) {
            for (AlmacenBlockEntity be : conge) {
                if (falta <= 0) break;
                long k = be.meter(true, st, falta, false);
                if (k > 0) { falta -= k; a = be.getBlockPos(); }
            }
            if (falta > 0) aviso = conge.isEmpty() ? "No hay congelador en la red: fue al refri." : "Los congeladores están llenos: fue al refri.";
        }
        if (d >= 1 && falta > 0) {
            for (AlmacenBlockEntity be : refri) {
                if (falta <= 0) break;
                long k = be.meter(false, st, falta, false);
                if (k > 0) { falta -= k; a = be.getBlockPos(); }
            }
            if (falta > 0) aviso = refri.isEmpty() ? "No hay cámara fría con luz en la red: la comida fue a uno normal."
                    : "Las cámaras frías están llenas: la comida fue a uno normal.";
        }
        if (falta > 0) {
            for (AlmacenBlockEntity be : normal) {
                if (falta <= 0) break;
                long k = be.meter(false, st, falta, false);
                if (k > 0) { falta -= k; a = be.getBlockPos(); }
            }
            if (falta > 0) aviso = "Ya no cabe en la red.";
        }
        return new Metido(n - falta, a, aviso);
    }

    /** ¿Hay congelador en alguno de la red? */
    public static long capFrio(Level l, Red r) {
        long c = 0;
        for (AlmacenBlockEntity be : r.utiles(l)) c += be.capFrio();
        return c;
    }

    // ------------------------------------------------------------------ estado

    /** Líneas de estado de la red (para el compresor y el fuelle). */
    public static List<String> estado(ServerLevel l, BlockPos desde) {
        Red r = de(l, desde);
        List<String> out = new ArrayList<>();
        int al = 0;
        for (BlockPos c : r.contenedores) if (r.alAlcance(c)) al++;
        out.add(String.format(Locale.ROOT, "Red: %d tubo%s%s · %d contenedor%s (%d al alcance)", r.tubos, r.tubos == 1 ? "" : "s",
                r.vidrio > 0 ? " (" + r.vidrio + " de vidrio)" : "", r.contenedores.size(), r.contenedores.size() == 1 ? "" : "es", al));
        if (r.motores.size() > 1 || !r.aparatos.isEmpty())
            out.add("Motores: " + r.motores.size() + " · terminales, succionadores y mesas: " + r.aparatos.size());
        long cap = 0;
        double usados = 0;
        for (AlmacenBlockEntity be : r.utiles(l)) {
            cap += be.capacidad();
            usados += be.usados();
        }
        if (al > 0) out.add(String.format(Locale.ROOT, "Lugares en la red: %,d de %,d usados (%.0f %%)", (long) usados, cap,
                cap > 0 ? usados * 100 / cap : 0));
        if (!r.conFuerza() && !r.contenedores.isEmpty()) out.add("Sin presión: la red no mueve nada.");
        else if (al < r.contenedores.size()) out.add("Hay contenedores fuera del alcance (o atrás de un tapón): pon otro compresor más cerca.");
        else if (!r.luz && r.conFuerza()) out.add("Solo el fuelle empuja: va despacio y no reparte.");
        if (r.fugas > 0) out.add(r.fugas + " tubo" + (r.fugas == 1 ? "" : "s") + " con fuga (pierde presión): arréglalo con juntas.");
        if (r.tapones > 0) out.add(r.tapones + " tubo" + (r.tapones == 1 ? "" : "s") + " tapado" + (r.tapones == 1 ? "" : "s") + ": destápalo con un cepillo de alambre.");
        if (r.ajenos > 0) out.add(r.ajenos + " contenedor" + (r.ajenos == 1 ? "" : "es") + " con candado ajeno: no entra" + (r.ajenos == 1 ? "" : "n") + ".");
        if (r.enorme) out.add("La red es enorme: solo se revisó una parte.");
        return out;
    }

    private RedTubos() {}
}
