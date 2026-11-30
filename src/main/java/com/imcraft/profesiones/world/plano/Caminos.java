package com.imcraft.profesiones.world.plano;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Qué va en cada bloque de una carretera, camino o vereda fuera de los lugares (Java puro).
 *
 * Carretera (11): acotamiento de grava | línea blanca | carril | línea amarilla al centro | carril | línea blanca | acotamiento.
 * Camino (6): asfalto viejo con baches, orillas de grava, sin líneas.
 * Vereda (4): terracería.
 * Puentes: donde el camino pasa sobre agua el tablero va a {@link #SOBRE_AGUA} sobre el nivel del mar, con rampas 1:2
 * si la orilla es más baja, pilares cada {@link #PILAR} bloques y barandal a los lados.
 */
public final class Caminos {

    public static final int SOBRE_AGUA = 4, PILAR = 12, MAX_PUENTE = 128;

    /** Pieza en un bloque: suelo (códigos de {@link Calles}), eje de la línea, camino, distancia lateral y a lo largo. */
    public record Pieza(byte suelo, int eje, Plano.Camino camino, double lateral, double t) {
        /** ¿Es la orilla del tablero (donde va el barandal en un puente)? */
        public boolean orilla() {
            return Math.abs(lateral) > camino.ancho / 2.0 - 0.75;
        }
    }

    /** Proyección de un punto sobre el eje: distancia lateral con signo, posición a lo largo y rumbo del tramo. */
    public record Proy(double lateral, double t, double tx, double tz) {}

    public static Proy proyectar(Plano.Camino c, double x, double z) {
        double best = Double.MAX_VALUE, acc = 0, bt = 0, btx = 1, btz = 0, bs = 0;
        for (int i = 1; i < c.xs.length; i++) {
            double ax = c.xs[i - 1], az = c.zs[i - 1], bx = c.xs[i], bz = c.zs[i];
            double dx = bx - ax, dz = bz - az, l2 = dx * dx + dz * dz, l = Math.sqrt(l2);
            if (l == 0) continue;
            double u = Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / l2));
            double px = ax + u * dx, pz = az + u * dz, d = Math.hypot(x - px, z - pz);
            if (d < best) {
                best = d;
                bs = Math.signum(dx * (z - az) - dz * (x - ax));
                bt = acc + u * l;
                btx = dx / l;
                btz = dz / l;
            }
            acc += l;
        }
        return new Proy(bs >= 0 ? best : -best, bt, btx, btz);
    }

    /** La pieza del bloque (x, z); null si no hay camino o si el bloque es de un lugar (eso lo pinta {@link Calles}). */
    public static Pieza en(Plano pl, int x, int z) {
        if (pl.info(x >> 4, z >> 4) != null) return null;
        Pieza mejor = null;
        int prio = -1;
        for (Plano.Camino c : pl.caminosEn(x >> 4, z >> 4)) {
            Pieza p = pieza(c, x, z);
            int pr = c.carretera ? 2 : 1;
            if (p != null && pr > prio) {
                mejor = p;
                prio = pr;
            }
        }
        if (mejor != null) return mejor;
        for (Plano.Camino c : pl.veredasEn(x >> 4, z >> 4)) {
            Pieza p = pieza(c, x, z);
            if (p != null) return p;
        }
        return null;
    }

    static Pieza pieza(Plano.Camino c, int x, int z) {
        Proy q = proyectar(c, x + 0.5, z + 0.5);
        double a = Math.abs(q.lateral());
        double half = c.ancho / 2.0;
        if (a > half) return null;
        int eje = Math.abs(q.tx()) > Math.abs(q.tz()) ? 1 : 0;
        byte s;
        if (c.vereda) s = Calles.TIERRA;
        else if (c.carretera) {
            if (a <= 0.5) s = q.t() % 10 < 6 ? Calles.LINEA_AMARILLA : Calles.ASFALTO;
            else if (a <= 4) s = Calles.ASFALTO;
            else if (a <= 4.9) s = Calles.LINEA_BLANCA;
            else s = Calles.GRAVA;
        } else {
            if (a <= half - 0.6) s = (hash(x, z) % 25 == 0) ? Calles.BACHE : Calles.ASFALTO_VIEJO;
            else s = Calles.GRAVA;
        }
        return new Pieza(s, eje, c, q.lateral(), q.t());
    }

    private static int hash(int x, int z) {
        int h = x * 73856093 ^ z * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    // ------------------------------------------------------------------ puentes

    /**
     * Tramos sobre agua de un camino, a lo largo (en bloques): {desde, hasta}. Se calcula una vez por camino con la
     * prueba de agua del generador (rápida, sin cargar chunks). Los tramos de más de {@link #MAX_PUENTE} no deberían
     * existir (el plano desvía el camino), pero si existen también se hace puente.
     */
    public static final class Perfil {
        public final List<double[]> agua = new ArrayList<>();

        public Perfil(Plano.Camino c, Plano.Agua a) {
            double acc = 0, ini = -1;
            for (int i = 0; i < c.xs.length; i++) {
                if (i > 0) acc += Math.hypot(c.xs[i] - c.xs[i - 1], c.zs[i] - c.zs[i - 1]);
                boolean w = a != null && a.en(c.xs[i], c.zs[i]);
                if (w && ini < 0) ini = Math.max(0, acc - 4);
                if (!w && ini >= 0) {
                    agua.add(new double[]{ini, acc});
                    ini = -1;
                }
            }
            if (ini >= 0) agua.add(new double[]{ini, acc});
        }

        /** Distancia (a lo largo) al tramo sobre agua más cercano; 0 si está encima. */
        public double distancia(double t) {
            double best = Double.MAX_VALUE;
            for (double[] w : agua) {
                if (t >= w[0] && t <= w[1]) return 0;
                best = Math.min(best, t < w[0] ? w[0] - t : t - w[1]);
            }
            return best;
        }

        /** ¿Va un pilar en esta posición del puente? */
        public boolean pilar(double t) {
            for (double[] w : agua)
                if (t >= w[0] && t <= w[1]) return Math.floorMod((int) Math.round(t - w[0]) - PILAR / 2, PILAR) == 0;
            return false;
        }

        /**
         * Altura de la superficie: sobre agua, el tablero (mar + SOBRE_AGUA); cerca de un puente, la rampa (sube 1
         * cada 2 bloques); en tierra, el suelo.
         */
        public int altura(double t, int suelo, int mar) {
            int tablero = mar + SOBRE_AGUA;
            double d = distancia(t);
            if (d == 0) return tablero;
            return Math.max(suelo, tablero - (int) Math.ceil(d / 2));
        }
    }

    private static final Map<Long, Perfil> PERFILES = new ConcurrentHashMap<>();

    /** Perfil guardado por plano y camino (se limpia al cambiar de mundo con {@link #olvidar()}). */
    public static Perfil perfil(Plano pl, Plano.Camino c, Plano.Agua a) {
        long k = (pl.seed * 31 + (c.vereda ? 100000 : 0) + c.id);
        return PERFILES.computeIfAbsent(k, x -> new Perfil(c, a));
    }

    public static void olvidar() {
        PERFILES.clear();
    }

    private Caminos() {}
}
