package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * 5.16.0: la red de tubos neumáticos. Todo lo unido por tubos es una red: tubos, compresores, fuelles y contenedores
 * (los contenedores son el final del camino: no pasan el aire a otro tubo). El aire lo empujan los compresores (con luz)
 * y los fuelles (a pedal); cada uno llega hasta cierto número de tubos ({@code compresor_alcance}, {@code fuelle_alcance}).
 * Un contenedor está «al alcance» si un motor con presión llega a él. Entran solo los contenedores del dueño de la red o
 * los que no tienen candado.
 */
public final class RedTubos {

    /** Tope de bloques que se recorren (para no colgar el servidor con redes enormes). */
    public static final int MAX = 4096;

    public static final class Red {
        @Nullable public UUID dueno;
        public int tubos, vidrio;
        /** Motores (compresores y fuelles) de la red. */
        public final List<BlockPos> motores = new ArrayList<>();
        /** Contenedores conectados que entran en la red (del dueño o sin candado). */
        public final List<BlockPos> contenedores = new ArrayList<>();
        /** Contenedor al alcance -> tubos desde el motor con presión más cercano (para lo que tarda en llegar). */
        public final Map<Long, Integer> alcance = new HashMap<>();
        /** Contenedores ajenos con candado (no entran). */
        public int ajenos;
        /** Se cortó el recorrido por tamaño. */
        public boolean enorme;

        public boolean conFuerza() {
            return !alcance.isEmpty();
        }

        public boolean alAlcance(BlockPos c) {
            return alcance.containsKey(c.asLong());
        }

        /** Los contenedores al alcance, del más cercano al más lejano. */
        public List<AlmacenBlockEntity> utiles(Level l) {
            List<BlockPos> ps = new ArrayList<>(contenedores);
            ps.removeIf(p -> !alAlcance(p));
            ps.sort((a, b) -> Integer.compare(alcance.get(a.asLong()), alcance.get(b.asLong())));
            List<AlmacenBlockEntity> out = new ArrayList<>();
            for (BlockPos p : ps) if (l.getBlockEntity(p) instanceof AlmacenBlockEntity be) out.add(be);
            return out;
        }
    }

    private record Guardada(Red red, long hasta, int version) {}

    private static final Map<ResourceKey<Level>, Map<Long, Guardada>> CACHE = new HashMap<>();
    private static int version;

    /** Algo cambió en alguna red (se puso o quitó un tubo, motor o contenedor): se vuelven a recorrer. */
    public static void cambio() {
        version++;
    }

    /** La red de la que forma parte {@code inicio} (un tubo, motor o contenedor). Se guarda 1 s. */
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
        Set<Long> tubos = new HashSet<>();
        List<BlockPos> conts = new ArrayList<>();
        ArrayDeque<BlockPos> cola = new ArrayDeque<>();
        cola.add(inicio);
        vistos.add(inicio.asLong());
        while (!cola.isEmpty()) {
            if (vistos.size() > MAX) { r.enorme = true; break; }
            BlockPos p = cola.poll();
            BlockState st = l.getBlockState(p);
            if (!(st.getBlock() instanceof NodoTubo n)) continue;
            if (st.getBlock() instanceof TuboBlock t) {
                r.tubos++;
                if (t.tipo.vidrio()) r.vidrio++;
                tubos.add(p.asLong());
            } else if (st.getBlock() instanceof NeumaticoBlock) {
                r.motores.add(p);
                if (r.dueno == null && l.getBlockEntity(p) instanceof NeumaticoBlockEntity nb) r.dueno = nb.dueno();
            } else if (st.getBlock() instanceof AlmacenBlock) conts.add(p);
            // los contenedores no pasan el aire, salvo que sean donde empieza el recorrido
            if (!n.dejaPasar() && !p.equals(inicio)) continue;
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
        alcance(l, r, tubos);
        return r;
    }

    /** Desde cada motor con presión, cuántos tubos le quedan por llegar (el que más tenga gana). */
    private static void alcance(ServerLevel l, Red r, Set<Long> tubos) {
        KitConfig.Ajustes a = KitConfig.settings();
        Map<Long, int[]> mejor = new HashMap<>();   // pos -> {lo que le queda, tubos recorridos}
        PriorityQueue<long[]> pq = new PriorityQueue<>((x, y) -> Long.compare(y[1], x[1]));
        for (BlockPos m : r.motores) {
            if (!(l.getBlockEntity(m) instanceof NeumaticoBlockEntity nb) || !nb.empuja()) continue;
            int alc = nb.tipo() == NeumaticoTipo.FUELLE ? a.fuelle_alcance : a.compresor_alcance;
            mejor.put(m.asLong(), new int[]{alc, 0});
            pq.add(new long[]{m.asLong(), alc, 0});
        }
        Set<Long> conts = new HashSet<>();
        for (BlockPos c : r.contenedores) conts.add(c.asLong());
        while (!pq.isEmpty()) {
            long[] e = pq.poll();
            int[] b = mejor.get(e[0]);
            if (b == null || b[0] != e[1] || b[1] != e[2]) continue;
            BlockPos p = BlockPos.of(e[0]);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                long k = q.asLong();
                if (conts.contains(k)) {
                    Integer ya = r.alcance.get(k);
                    if (ya == null || ya > e[2]) r.alcance.put(k, (int) e[2]);
                    continue;
                }
                boolean esTubo = tubos.contains(k);
                boolean esMotor = !esTubo && r.motores.contains(q);
                if (!esTubo && !esMotor) continue;
                int queda = (int) e[1] - (esTubo ? 1 : 0);
                if (queda < 0) continue;
                int pasos = (int) e[2] + (esTubo ? 1 : 0);
                int[] ya = mejor.get(k);
                if (ya != null && (ya[0] > queda || (ya[0] == queda && ya[1] <= pasos))) continue;
                mejor.put(k, new int[]{queda, pasos});
                pq.add(new long[]{k, queda, pasos});
            }
        }
    }

    /** Líneas de estado de la red (para el compresor y el fuelle). */
    public static List<String> estado(ServerLevel l, BlockPos desde) {
        Red r = de(l, desde);
        List<String> out = new ArrayList<>();
        int al = r.alcance.size();
        out.add(String.format(Locale.ROOT, "Red: %d tubo%s%s · %d contenedor%s (%d al alcance)", r.tubos, r.tubos == 1 ? "" : "s",
                r.vidrio > 0 ? " (" + r.vidrio + " de vidrio)" : "", r.contenedores.size(), r.contenedores.size() == 1 ? "" : "es", al));
        if (r.motores.size() > 1) out.add("Motores en la red: " + r.motores.size());
        long cap = 0;
        double usados = 0;
        for (AlmacenBlockEntity be : r.utiles(l)) {
            cap += be.capacidad();
            usados += be.usados();
        }
        if (al > 0) out.add(String.format(Locale.ROOT, "Lugares en la red: %,d de %,d usados (%.0f %%)", (long) usados, cap,
                cap > 0 ? usados * 100 / cap : 0));
        if (!r.conFuerza() && !r.contenedores.isEmpty()) out.add("Sin presión: la red no mueve nada.");
        else if (al < r.contenedores.size()) out.add("Hay contenedores fuera del alcance: pon otro compresor más cerca.");
        if (r.ajenos > 0) out.add(r.ajenos + " contenedor" + (r.ajenos == 1 ? "" : "es") + " con candado ajeno: no entra" + (r.ajenos == 1 ? "" : "n") + ".");
        if (r.enorme) out.add("La red es enorme: solo se revisó una parte.");
        return out;
    }

    private RedTubos() {}
}
