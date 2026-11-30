package com.imcraft.profesiones.world.plano;

import com.imcraft.profesiones.world.plano.Plano.Anillo;
import com.imcraft.profesiones.world.plano.Plano.Asentamiento;
import com.imcraft.profesiones.world.plano.Plano.Celda;
import com.imcraft.profesiones.world.plano.Plano.Tipo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * Traza de un asentamiento: calles en rejilla irregular (manzanas de 2 o 3 chunks), orilla irregular, anillos y
 * lotes que siempre dan a una calle. El pueblo lineal y el caserío son una calle larga con lotes a los lados.
 */
final class Traza {

    private final Plano pl;
    private final Asentamiento a;
    private final Random r;
    private final double f1, f2, f3, p1, p2, p3;

    Traza(Plano pl, Asentamiento a, Random r) {
        this.pl = pl;
        this.a = a;
        this.r = r;
        f1 = 0.10 + r.nextDouble() * 0.10;
        f2 = 0.05 + r.nextDouble() * 0.08;
        f3 = 0.03 + r.nextDouble() * 0.05;
        p1 = r.nextDouble() * Math.PI * 2;
        p2 = r.nextDouble() * Math.PI * 2;
        p3 = r.nextDouble() * Math.PI * 2;
    }

    void hacer() {
        switch (a.tipo) {
            case PUEBLO_LINEAL -> lineal(a.radio, true);
            case CASERIO -> lineal(a.radio, false);
            default -> reticula();
        }
    }

    // ------------------------------------------------------------------ rejilla

    /** Radio de la orilla en la dirección del ángulo (en chunks). */
    private double orilla(double ang) {
        return a.radio * (1 + f1 * Math.sin(2 * ang + p1) + f2 * Math.sin(3 * ang + p2) + f3 * Math.sin(5 * ang + p3));
    }

    private double norm(double x, double z) {
        return Math.hypot(x, z) / orilla(Math.atan2(z, x));
    }

    private int anchoManzana(boolean largo) {
        return switch (a.tipo) {
            case METROPOLI -> r.nextInt(3) == 0 ? 2 : 3;
            case SUBURBIO -> largo ? 3 + r.nextInt(2) : 2;
            default -> r.nextInt(3) == 0 ? 3 : 2;
        };
    }

    private List<Integer> lineas(int a0, int wp, int lim, boolean largo) {
        TreeSet<Integer> s = new TreeSet<>();
        s.add(a0 - 1);
        s.add(a0 + wp);
        for (int x = a0 + wp; x < lim; ) {
            x += anchoManzana(largo) + 1;
            s.add(x);
        }
        for (int x = a0 - 1; x > -lim; ) {
            x -= anchoManzana(largo) + 1;
            s.add(x);
        }
        return new ArrayList<>(s);
    }

    private record Manzana(int x0, int z0, int x1, int z1, Anillo anillo, boolean plaza) {
        int w() { return x1 - x0 + 1; }
        int h() { return z1 - z0 + 1; }
    }

    private void reticula() {
        int wp = switch (a.tipo) {
            case METROPOLI -> 3;
            case CIUDAD -> 2 + r.nextInt(2);
            default -> 2;
        };
        int a0 = -(wp / 2);
        int lim = (int) Math.ceil(a.radio * 1.4) + 4;
        List<Integer> lx = lineas(a0, wp, lim, false);
        List<Integer> lz = lineas(a0, wp, lim, true);
        // avenidas: las dos líneas al oeste y al norte de la plaza (en la metrópoli, las cuatro que la rodean)
        Set<Integer> avX = new HashSet<>(List.of(a0 - 1)), avZ = new HashSet<>(List.of(a0 - 1));
        if (a.tipo == Tipo.METROPOLI) {
            avX.add(a0 + wp);
            avZ.add(a0 + wp);
        }
        // manzanas dentro de la orilla
        List<Manzana> manzanas = new ArrayList<>();
        Set<Long> ocupado = new HashSet<>();
        for (int i = 0; i + 1 < lx.size(); i++)
            for (int j = 0; j + 1 < lz.size(); j++) {
                int x0 = lx.get(i) + 1, x1 = lx.get(i + 1) - 1, z0 = lz.get(j) + 1, z1 = lz.get(j + 1) - 1;
                if (x1 < x0 || z1 < z0) continue;
                double mx = (x0 + x1) / 2.0, mz = (z0 + z1) / 2.0;
                boolean plaza = x0 == a0 && z0 == a0;
                if (!plaza && norm(mx, mz) > 1) continue;
                manzanas.add(new Manzana(x0, z0, x1, z1, plaza ? Anillo.PLAZA : anillo(mx, mz, x0, z0, x1, z1, a0, wp), plaza));
                for (int x = x0; x <= x1; x++)
                    for (int z = z0; z <= z1; z++) ocupado.add(Plano.key(x, z));
            }
        // calles: las que tocan alguna manzana
        Set<Integer> sx = new HashSet<>(lx), sz = new HashSet<>(lz);
        int minAX = Integer.MAX_VALUE, maxAX = Integer.MIN_VALUE, minAZ = Integer.MAX_VALUE, maxAZ = Integer.MIN_VALUE;
        int avx = a0 - 1, avz = a0 - 1;
        for (int x = -lim; x <= lim; x++)
            for (int z = -lim; z <= lim; z++) {
                if (!sx.contains(x) && !sz.contains(z)) continue;
                boolean toca = false;
                for (int dx = -1; dx <= 1 && !toca; dx++)
                    for (int dz = -1; dz <= 1 && !toca; dz++) toca = ocupado.contains(Plano.key(x + dx, z + dz));
                if (!toca) continue;
                boolean av = (sx.contains(x) && avX.contains(x)) || (sz.contains(z) && avZ.contains(z));
                pl.celda(a, a.cx + x, a.cz + z, av ? Celda.AVENIDA : Celda.CALLE, null, -1);
                if (x == avx) {
                    minAZ = Math.min(minAZ, z);
                    maxAZ = Math.max(maxAZ, z);
                }
                if (z == avz) {
                    minAX = Math.min(minAX, x);
                    maxAX = Math.max(maxAX, x);
                }
            }
        // puertas al final de las avenidas (un chunk más afuera, también avenida)
        puerta(avx, minAZ - 1, 0);
        puerta(avx, maxAZ + 1, 2);
        puerta(maxAX + 1, avz, 1);
        puerta(minAX - 1, avz, 3);
        for (Manzana m : manzanas) lotes(m);
    }

    private void puerta(int x, int z, int dir) {
        pl.celda(a, a.cx + x, a.cz + z, Celda.AVENIDA, null, -1);
        a.puertas.add(new int[]{a.cx + x, a.cz + z, dir});
    }

    private Anillo anillo(double mx, double mz, int x0, int z0, int x1, int z1, int a0, int wp) {
        double d = norm(mx, mz);
        // las manzanas que dan a la plaza: gobierno, iglesia (centro)
        boolean dx = x0 <= a0 + wp + 1 && x1 >= a0 - 2, dz = z0 <= a0 + wp + 1 && z1 >= a0 - 2;
        boolean lado = (dx && z0 <= a0 + wp - 1 && z1 >= a0) || (dz && x0 <= a0 + wp - 1 && x1 >= a0);
        if (a.tipo != Tipo.SUBURBIO && (lado || (a.tipo == Tipo.METROPOLI && dx && dz))) return Anillo.CENTRO;
        return switch (a.tipo) {
            case METROPOLI -> d < .30 ? Anillo.CENTRO : d < .55 ? Anillo.COMERCIO : d < .80 ? Anillo.MODERNAS : d < .93 ? Anillo.SENCILLAS : Anillo.ORILLA;
            case CIUDAD -> d < .50 ? Anillo.COMERCIO : d < .78 ? Anillo.MODERNAS : d < .93 ? Anillo.SENCILLAS : Anillo.ORILLA;
            case SUBURBIO -> d < .38 ? Anillo.COMERCIO : d < .92 ? Anillo.MODERNAS : Anillo.ORILLA;
            default -> d < .55 ? Anillo.COMERCIO : d < .92 ? Anillo.SENCILLAS : Anillo.ORILLA;
        };
    }

    /** Tamaños de lote que se intentan según el anillo: {w, h, probabilidad en milésimas}. */
    private static int[][] tamanos(Anillo an) {
        return switch (an) {
            case CENTRO -> new int[][]{{2, 2, 450}, {2, 1, 250}, {1, 2, 250}};
            case COMERCIO -> new int[][]{{2, 2, 200}, {2, 1, 300}, {1, 2, 300}};
            case MODERNAS -> new int[][]{{2, 2, 80}, {2, 1, 200}, {1, 2, 200}};
            case SENCILLAS -> new int[][]{{2, 1, 80}, {1, 2, 80}};
            default -> new int[][]{{2, 2, 100}, {2, 1, 250}, {1, 2, 250}};
        };
    }

    private void lotes(Manzana m) {
        int bx = a.cx, bz = a.cz;
        if (m.plaza()) {
            Plano.Lote l = pl.nuevoLote(a, bx + m.x0(), bz + m.z0(), m.w(), m.h(), 2, Anillo.PLAZA);
            for (int x = 0; x < m.w(); x++)
                for (int z = 0; z < m.h(); z++) pl.celda(a, l.x + x, l.z + z, Celda.PLAZA, Anillo.PLAZA, l.id);
            return;
        }
        boolean[][] usado = new boolean[m.w()][m.h()];
        if (m.w() == 3 && m.h() == 3) {
            boolean grande = (m.anillo() == Anillo.CENTRO || m.anillo() == Anillo.COMERCIO) ? r.nextInt(100) < 55
                    : (a.tipo == Tipo.METROPOLI && m.anillo() == Anillo.MODERNAS) && r.nextInt(100) < 30;
            if (grande) {
                pl.nuevoLote(a, bx + m.x0(), bz + m.z0(), 3, 3, frente(m, 0, 0, 3, 3), m.anillo());
                return;
            }
            // el chunk de en medio no da a la calle: patio
            usado[1][1] = true;
            pl.celda(a, bx + m.x0() + 1, bz + m.z0() + 1, Celda.PATIO, m.anillo(), -1);
        }
        int[][] tam = tamanos(m.anillo());
        for (int z = 0; z < m.h(); z++)
            for (int x = 0; x < m.w(); x++) {
                if (usado[x][z]) continue;
                int w = 1, h = 1;
                for (int[] t : tam) {
                    if (r.nextInt(1000) >= t[2]) continue;
                    if (libre(usado, x, z, t[0], t[1])) {
                        w = t[0];
                        h = t[1];
                        break;
                    }
                }
                for (int i = 0; i < w; i++)
                    for (int j = 0; j < h; j++) usado[x + i][z + j] = true;
                pl.nuevoLote(a, bx + m.x0() + x, bz + m.z0() + z, w, h, frente(m, x, z, w, h), m.anillo());
            }
    }

    private static boolean libre(boolean[][] u, int x, int z, int w, int h) {
        if (x + w > u.length || z + h > u[0].length) return false;
        for (int i = 0; i < w; i++)
            for (int j = 0; j < h; j++) if (u[x + i][z + j]) return false;
        return true;
    }

    /** Lado del lote que da a la calle: prefiere avenida, luego el lado más largo. */
    private int frente(Manzana m, int x, int z, int w, int h) {
        int best = 2;
        double bs = -1;
        int ax = a.cx + m.x0() + x, az = a.cz + m.z0() + z;
        for (int d = 0; d < 4; d++) {
            boolean da = switch (d) {
                case 0 -> z == 0;
                case 1 -> x + w == m.w();
                case 2 -> z + h == m.h();
                default -> x == 0;
            };
            if (!da) continue;
            int cx = switch (d) { case 1 -> ax + w; case 3 -> ax - 1; default -> ax + w / 2; };
            int cz = switch (d) { case 0 -> az - 1; case 2 -> az + h; default -> az + h / 2; };
            Plano.Info i = pl.celdaEn(cx, cz);
            double s = (d % 2 == 0 ? w : h) + r.nextDouble() * 0.5;
            if (i != null && i.celda() == Celda.AVENIDA) s += 3;
            if (s > bs) {
                bs = s;
                best = d;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ pueblo lineal y caserío

    /** Calle principal a lo largo del eje; lotes a los dos lados. (u a lo largo, v de lado) */
    private void lineal(int largo, boolean conCruces) {
        int eje = a.tipo == Tipo.PUEBLO_LINEAL ? a.eje : r.nextInt(2);
        a.eje = eje;
        Set<Integer> cruces = new HashSet<>();
        if (conCruces) {
            for (int u = -largo + 4 + r.nextInt(3); u < largo - 3; u += 6 + r.nextInt(4)) cruces.add(u);
            cruces.add(0);
        }
        for (int u = -largo; u <= largo; u++) put(eje, u, 0, conCruces ? Celda.AVENIDA : Celda.CALLE);
        int prof = conCruces ? 3 : 0;
        for (int u : cruces)
            for (int v = -prof; v <= prof; v++) if (v != 0) put(eje, u, v, Celda.CALLE);
        puertaUV(eje, -largo - 1, 0, false);
        puertaUV(eje, largo + 1, 0, true);
        for (int u : cruces)
            if (u != 0) {
                puertaUV2(eje, u, -prof - 1, false);
                puertaUV2(eje, u, prof + 1, true);
            }
        // plaza chica a media calle, de un lado
        int ladoPlaza = r.nextBoolean() ? 1 : -1;
        Set<Long> hecho = new HashSet<>();
        if (conCruces) {
            int px = ladoPlaza > 0 ? 1 : -2;
            // a media calle, sin pisar una calle cruzada
            int pu = 1;
            for (int k = 1; k < largo; k++) {
                int cand = (k % 2 == 1) ? (k + 1) / 2 : -(k / 2);
                if (!cruces.contains(cand) && !cruces.contains(cand + 1)) {
                    pu = cand;
                    break;
                }
            }
            int[] c = uv(eje, pu, px);
            int[] c2 = uv(eje, pu + 1, px + 1);
            int x0 = Math.min(c[0], c2[0]), z0 = Math.min(c[1], c2[1]);
            Plano.Lote l = pl.nuevoLote(a, x0, z0, 2, 2, frenteUV(eje, ladoPlaza), Anillo.PLAZA);
            for (int x = 0; x < 2; x++)
                for (int z = 0; z < 2; z++) {
                    pl.celda(a, l.x + x, l.z + z, Celda.PLAZA, Anillo.PLAZA, l.id);
                    hecho.add(Plano.key(l.x + x, l.z + z));
                }
        }
        for (int lado = -1; lado <= 1; lado += 2)
            for (int u = -largo; u <= largo; ) {
                if (cruces.contains(u) || hecho.contains(Plano.key(uv(eje, u, lado)[0], uv(eje, u, lado)[1]))) {
                    u++;
                    continue;
                }
                double t = Math.abs(u) / (double) largo;
                Anillo an = !conCruces ? Anillo.ORILLA : t < .35 ? Anillo.COMERCIO : t < .85 ? Anillo.SENCILLAS : Anillo.ORILLA;
                int w = (r.nextInt(4) == 0 && u + 1 <= largo && !cruces.contains(u + 1)
                        && !hecho.contains(Plano.key(uv(eje, u + 1, lado)[0], uv(eje, u + 1, lado)[1]))) ? 2 : 1;
                int prof2 = conCruces && an != Anillo.SENCILLAS && r.nextInt(3) == 0 ? 2 : 1;
                int[] c1 = uv(eje, u, lado), c2 = uv(eje, u + w - 1, lado * prof2);
                int x0 = Math.min(c1[0], c2[0]), z0 = Math.min(c1[1], c2[1]);
                int dx = Math.abs(c1[0] - c2[0]) + 1, dz = Math.abs(c1[1] - c2[1]) + 1;
                pl.nuevoLote(a, x0, z0, dx, dz, frenteUV(eje, lado), an);
                u += w;
            }
        // lotes a los lados de las calles cruzadas, mirando hacia ellas
        for (int u : cruces)
            for (int lado = -1; lado <= 1; lado += 2)
                for (int v = -prof; v <= prof; v++) {
                    if (Math.abs(v) < 2) continue;
                    int[] c = uv(eje, u + lado, v);
                    if (pl.celdaEn(c[0], c[1]) != null || cruces.contains(u + lado)) continue;
                    // frente hacia la calle cruzada: en u, del lado contrario a 'lado'
                    int rot = eje == 0 ? (lado > 0 ? 3 : 1) : (lado > 0 ? 0 : 2);
                    pl.nuevoLote(a, c[0], c[1], 1, 1, rot, Anillo.SENCILLAS);
                }
    }

    private int[] uv(int eje, int u, int v) {
        return eje == 0 ? new int[]{a.cx + u, a.cz + v} : new int[]{a.cx + v, a.cz + u};
    }

    private void put(int eje, int u, int v, Celda c) {
        int[] p = uv(eje, u, v);
        pl.celda(a, p[0], p[1], c, null, -1);
    }

    /** Lote del lado 'lado' (v>0 o v<0) mira hacia la calle principal. */
    private static int frenteUV(int eje, int lado) {
        if (eje == 0) return lado > 0 ? 0 : 2;
        return lado > 0 ? 3 : 1;
    }

    private void puertaUV(int eje, int u, int v, boolean positivo) {
        int[] p = uv(eje, u, v);
        int dir = eje == 0 ? (positivo ? 1 : 3) : (positivo ? 2 : 0);
        pl.celda(a, p[0], p[1], Celda.AVENIDA, null, -1);
        a.puertas.add(new int[]{p[0], p[1], dir});
    }

    private void puertaUV2(int eje, int u, int v, boolean positivo) {
        int[] p = uv(eje, u, v);
        int dir = eje == 0 ? (positivo ? 2 : 0) : (positivo ? 1 : 3);
        pl.celda(a, p[0], p[1], Celda.CALLE, null, -1);
        a.puertas.add(new int[]{p[0], p[1], dir});
    }
}
