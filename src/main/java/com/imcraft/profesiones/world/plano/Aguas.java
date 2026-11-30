package com.imcraft.profesiones.world.plano;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Ríos y lagos del mapa (Java puro). Con el terreno completamente plano el generador ya no hace agua: la pone el mod.
 * Los ríos cruzan el mapa de un lado a otro serpenteando, de 7 a 18 de ancho y 2 a 5 de hondo; los lagos son manchas
 * irregulares. Ninguno pasa por el núcleo de un pueblo o ciudad (sí cerca de sus casas sueltas, como en la vida real).
 * Se calcula después de ubicar los lugares y antes de su traza, con su propio sorteo: sale igual al reabrir el mundo.
 */
public final class Aguas {

    public static final class Rio {
        public final int[] xs, zs;
        /** Ancho en cada punto. */
        public final float[] ancho;

        Rio(List<double[]> pts, float[] ancho) {
            xs = new int[pts.size()];
            zs = new int[pts.size()];
            for (int i = 0; i < pts.size(); i++) {
                xs[i] = (int) Math.round(pts.get(i)[0]);
                zs[i] = (int) Math.round(pts.get(i)[1]);
            }
            this.ancho = ancho;
        }
    }

    public static final class Lago {
        public final int cx, cz, radio, hondo;
        final double a1, a2, f1, f2;

        Lago(int cx, int cz, int radio, int hondo, Random r) {
            this.cx = cx;
            this.cz = cz;
            this.radio = radio;
            this.hondo = hondo;
            a1 = r.nextDouble() * Math.PI * 2;
            a2 = r.nextDouble() * Math.PI * 2;
            f1 = 0.15 + r.nextDouble() * 0.15;
            f2 = 0.08 + r.nextDouble() * 0.1;
        }

        /** Radio de la orilla en esa dirección. */
        double orilla(double ang) {
            return radio * (1 + f1 * Math.sin(2 * ang + a1) + f2 * Math.sin(3 * ang + a2));
        }
    }

    public final List<Rio> rios = new ArrayList<>();
    public final List<Lago> lagos = new ArrayList<>();
    private final Map<Long, List<int[]>> tramos = new HashMap<>();   // chunk -> {río, índice del punto}
    private final Map<Long, List<Lago>> lagosPorChunk = new HashMap<>();

    Aguas(Plano pl, int nRios, int nLagos) {
        Random r = new Random(pl.seed ^ 0x41475541L);
        Plano.Parametros p = pl.p;
        for (int i = 0; i < nRios; i++) {
            Rio rio = null;
            for (int intento = 0; intento < 30 && rio == null; intento++) rio = rio(pl, r, intento);
            if (rio == null) {
                pl.avisos.add("No cupo el río " + (i + 1) + " sin pasar por un pueblo");
                continue;
            }
            rios.add(rio);
        }
        for (int i = 0; i < nLagos; i++) {
            for (int intento = 0; intento < 60; intento++) {
                int rad = 30 + r.nextInt(46);
                int lim = p.half - 200;
                int x = p.cx - lim + r.nextInt(2 * lim), z = p.cz - lim + r.nextInt(2 * lim);
                if (!libre(pl, x, z, rad * 1.4 + 40)) continue;
                boolean cerca = false;
                for (Lago o : lagos) if (Math.hypot(o.cx - x, o.cz - z) < o.radio + rad + 200) cerca = true;
                if (cerca) continue;
                lagos.add(new Lago(x, z, rad, 4 + r.nextInt(4), r));
                break;
            }
        }
        indexar();
    }

    /** Núcleo de un lugar: hasta donde llega su rejilla (las casas sueltas de afuera esquivan el agua solas). */
    private static double nucleo(Plano.Asentamiento a) {
        if (a.tipo == Plano.Tipo.PUEBLO_LINEAL || a.tipo == Plano.Tipo.CASERIO) return (a.radio + 3) * 16;
        return (a.radio * Traza.ORILLA_MAX * Traza.SUELTA + 2) * 16;
    }

    private static boolean libre(Plano pl, double x, double z, double margen) {
        for (Plano.Asentamiento a : pl.asentamientos)
            if (Math.hypot(a.bloqueX() - x, a.bloqueZ() - z) < nucleo(a) + margen) return false;
        return true;
    }

    /** Un río de un lado del mapa a otro (casi siempre al de enfrente), serpenteando y sin pisar núcleos. */
    private Rio rio(Plano pl, Random r, int intento) {
        Plano.Parametros p = pl.p;
        int lado = r.nextInt(4), otro = r.nextInt(3) == 0 ? (lado + 1 + r.nextInt(2) * 2) % 4 : (lado + 2) % 4;
        int fuera = p.half + 160;
        double[] a = punto(p, lado, fuera, r), b = punto(p, otro, fuera, r);
        List<double[]> medio = new ArrayList<>(List.of(a));
        // en los reintentos, un punto intermedio movido a un lado para rodear lo que estorba
        if (intento >= 4) {
            double mx = (a[0] + b[0]) / 2, mz = (a[1] + b[1]) / 2, nx = -(b[1] - a[1]), nz = b[0] - a[0], nl = Math.hypot(nx, nz);
            double off = (r.nextBoolean() ? 1 : -1) * (200 + 80 * intento);
            medio.add(new double[]{mx + nx / nl * off, mz + nz / nl * off});
        }
        medio.add(b);
        List<double[]> curva = new ArrayList<>(List.of(medio.get(0)));
        for (int i = 1; i < medio.size(); i++) {
            List<double[]> t = Plano.desplazar(medio.get(i - 1), medio.get(i), 0.16, 7, r);
            curva.addAll(t.subList(1, t.size()));
        }
        curva = Plano.remuestrear(Plano.chaikin(curva, 3), 4);
        // ancho que cambia despacio a lo largo
        float base = 8 + r.nextInt(6);
        double fase = r.nextDouble() * 10, per = 300 + r.nextInt(300);
        float[] w = new float[curva.size()];
        for (int i = 0; i < curva.size(); i++) {
            double[] q = curva.get(i);
            w[i] = (float) Math.max(7, Math.min(18, base + 4 * Math.sin(i * 4 / per * Math.PI * 2 + fase)));
            if (Math.abs(q[0] - p.cx) < p.half + 100 && Math.abs(q[1] - p.cz) < p.half + 100 && !libre(pl, q[0], q[1], w[i] + 24))
                return null;
            for (Rio o : rios)   // sin juntarse con otro río a lo largo (cruzarlo sí)
                for (int k = 0; k < o.xs.length; k += 8)
                    if (Math.hypot(o.xs[k] - q[0], o.zs[k] - q[1]) < 40 && i % 8 == 0 && paralelo(o, k, curva, i)) return null;
        }
        return new Rio(curva, w);
    }

    private static boolean paralelo(Rio o, int k, List<double[]> c, int i) {
        if (k + 1 >= o.xs.length || i + 1 >= c.size()) return false;
        double ax = o.xs[k + 1] - o.xs[k], az = o.zs[k + 1] - o.zs[k], bx = c.get(i + 1)[0] - c.get(i)[0], bz = c.get(i + 1)[1] - c.get(i)[1];
        double cos = Math.abs(ax * bx + az * bz) / Math.max(1e-6, Math.hypot(ax, az) * Math.hypot(bx, bz));
        return cos > 0.8;
    }

    private static double[] punto(Plano.Parametros p, int lado, int fuera, Random r) {
        double t = (r.nextDouble() * 1.4 - 0.7) * p.half;
        return switch (lado) {
            case 0 -> new double[]{p.cx + t, p.cz - fuera};
            case 1 -> new double[]{p.cx + fuera, p.cz + t};
            case 2 -> new double[]{p.cx + t, p.cz + fuera};
            default -> new double[]{p.cx - fuera, p.cz + t};
        };
    }

    private void indexar() {
        for (int ri = 0; ri < rios.size(); ri++) {
            Rio rio = rios.get(ri);
            for (int i = 0; i < rio.xs.length; i++) {
                int m = (int) Math.ceil(rio.ancho[i] / 2) + 4;
                for (int dx = -m; dx <= m; dx += 4)
                    for (int dz = -m; dz <= m; dz += 4) {
                        List<int[]> l = tramos.computeIfAbsent(Plano.key((rio.xs[i] + dx) >> 4, (rio.zs[i] + dz) >> 4), k -> new ArrayList<>());
                        l.add(new int[]{ri, i});
                    }
            }
        }
        for (Lago l : lagos) {
            int m = (int) (l.radio * 1.3) + 4;
            for (int x = (l.cx - m) >> 4; x <= (l.cx + m) >> 4; x++)
                for (int z = (l.cz - m) >> 4; z <= (l.cz + m) >> 4; z++)
                    lagosPorChunk.computeIfAbsent(Plano.key(x, z), k -> new ArrayList<>()).add(l);
        }
    }

    /** ¿Hay agua en el bloque? */
    public boolean en(int x, int z) {
        return hondo(x, z) > 0;
    }

    /** ¿Hay agua en algún bloque del chunk (o a 2 de su orilla)? */
    public boolean enChunk(int cx, int cz) {
        return tramos.containsKey(Plano.key(cx, cz)) || lagosPorChunk.containsKey(Plano.key(cx, cz));
    }

    /** Hondura del agua en el bloque (0 = tierra): la más honda en medio, 1 en la orilla. */
    public int hondo(int x, int z) {
        int best = 0;
        for (int[] t : tramos.getOrDefault(Plano.key(x >> 4, z >> 4), List.of())) {
            Rio rio = rios.get(t[0]);
            int i = t[1];
            if (i + 1 >= rio.xs.length) continue;
            double d = Plano.segDist(x + 0.5, z + 0.5, rio.xs[i], rio.zs[i], rio.xs[i + 1], rio.zs[i + 1]);
            double half = rio.ancho[i] / 2.0;
            if (d > half) continue;
            int max = 2 + Math.round((rio.ancho[i] - 7) / 4f);
            best = Math.max(best, Math.max(1, (int) Math.round(max * (1 - (d / half) * (d / half)))));
        }
        for (Lago l : lagosPorChunk.getOrDefault(Plano.key(x >> 4, z >> 4), List.of())) {
            double dx = x + 0.5 - l.cx, dz = z + 0.5 - l.cz, d = Math.hypot(dx, dz), o = l.orilla(Math.atan2(dz, dx));
            if (d > o) continue;
            best = Math.max(best, Math.max(1, (int) Math.round(l.hondo * Math.min(1, 1.6 * (1 - d / o)))));
        }
        return best;
    }

    /** Distancia de (x, z) al agua más cercana del chunk y sus vecinos (hasta 32; más lejos = 32). */
    public double distancia(int x, int z) {
        double best = 32;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                for (int[] t : tramos.getOrDefault(Plano.key((x >> 4) + dx, (z >> 4) + dz), List.of())) {
                    Rio rio = rios.get(t[0]);
                    int i = t[1];
                    if (i + 1 >= rio.xs.length) continue;
                    double d = Plano.segDist(x + 0.5, z + 0.5, rio.xs[i], rio.zs[i], rio.xs[i + 1], rio.zs[i + 1]) - rio.ancho[i] / 2.0;
                    best = Math.min(best, Math.max(0, d));
                }
                for (Lago l : lagosPorChunk.getOrDefault(Plano.key((x >> 4) + dx, (z >> 4) + dz), List.of())) {
                    double ddx = x + 0.5 - l.cx, ddz = z + 0.5 - l.cz;
                    best = Math.min(best, Math.max(0, Math.hypot(ddx, ddz) - l.orilla(Math.atan2(ddz, ddx))));
                }
            }
        return best;
    }
}
