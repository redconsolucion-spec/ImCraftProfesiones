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
 * Traza de un asentamiento, como una ciudad real: núcleo en rejilla (manzanas de 2 o 3 chunks), capas de adentro hacia
 * afuera (plaza, centro, comercio, modernas, sencillas) con fronteras irregulares, una zona donde la rejilla se suelta
 * (manzanas salteadas, baldíos) y, ya fuera de la rejilla, una orilla difuminada: casas sueltas o en grupitos a lo largo
 * de veredas de terracería y de las carreteras de entrada, cada vez más espaciadas, hasta que ya es campo.
 * El pueblo lineal y el caserío son una calle larga con lotes a los lados (y también su orilla difuminada).
 */
final class Traza {

    /** La orilla en cualquier dirección queda entre 0.7 y ORILLA_MAX veces el radio. */
    static final double ORILLA_MAX = 1.35;
    /** Hasta la orilla × NUCLEO la rejilla es completa; de ahí a orilla × SUELTA se va soltando. */
    static final double NUCLEO = 0.72, SUELTA = 1.12;

    private final Plano pl;
    private final Asentamiento a;
    private final Random r;
    private final double f1, f2, f3, p1, p2, p3;
    /** Lóbulos de la orilla (donde la ciudad creció más): {ángulo, alto, ancho}. */
    private final double[][] lobulos;
    private final long sal;

    Traza(Plano pl, Asentamiento a, Random r) {
        this.pl = pl;
        this.a = a;
        this.r = r;
        f1 = 0.08 + r.nextDouble() * 0.10;
        f2 = 0.05 + r.nextDouble() * 0.07;
        f3 = 0.03 + r.nextDouble() * 0.05;
        p1 = r.nextDouble() * Math.PI * 2;
        p2 = r.nextDouble() * Math.PI * 2;
        p3 = r.nextDouble() * Math.PI * 2;
        lobulos = new double[2 + r.nextInt(2)][];
        for (int i = 0; i < lobulos.length; i++)
            lobulos[i] = new double[]{r.nextDouble() * Math.PI * 2, 0.12 + r.nextDouble() * 0.2, 0.35 + r.nextDouble() * 0.35};
        sal = r.nextLong();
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
        double f = 1 + f1 * Math.sin(2 * ang + p1) + f2 * Math.sin(3 * ang + p2) + f3 * Math.sin(5 * ang + p3);
        for (double[] l : lobulos) {
            double d = Math.atan2(Math.sin(ang - l[0]), Math.cos(ang - l[0])) / l[2];
            f += l[1] * Math.exp(-d * d);
        }
        return a.radio * Math.max(0.7, Math.min(ORILLA_MAX, f));
    }

    private double norm(double x, double z) {
        return Math.hypot(x, z) / orilla(Math.atan2(z, x));
    }

    /** Número fijo entre 0 y 1 para una posición (no depende del orden en que se pide). */
    private double ruido(int x, int z, int k) {
        long h = sal ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (k * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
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

    private record Manzana(int x0, int z0, int x1, int z1, Anillo anillo, boolean plaza, double d) {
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
        int lim = (int) Math.ceil(a.radio * ORILLA_MAX * SUELTA) + 4;
        List<Integer> lx = lineas(a0, wp, lim, false);
        List<Integer> lz = lineas(a0, wp, lim, true);
        // avenidas: las dos líneas al oeste y al norte de la plaza (en la metrópoli, las cuatro que la rodean)
        Set<Integer> avX = new HashSet<>(List.of(a0 - 1)), avZ = new HashSet<>(List.of(a0 - 1));
        if (a.tipo == Tipo.METROPOLI) {
            avX.add(a0 + wp);
            avZ.add(a0 + wp);
        }
        // manzanas: completas en el núcleo; en la zona suelta, cada vez menos (sin quedar sueltas de las demás)
        java.util.Map<Long, Manzana> candidatas = new java.util.HashMap<>();
        long inicio = 0;
        for (int i = 0; i + 1 < lx.size(); i++)
            for (int j = 0; j + 1 < lz.size(); j++) {
                int x0 = lx.get(i) + 1, x1 = lx.get(i + 1) - 1, z0 = lz.get(j) + 1, z1 = lz.get(j + 1) - 1;
                if (x1 < x0 || z1 < z0) continue;
                double mx = (x0 + x1) / 2.0, mz = (z0 + z1) / 2.0;
                boolean plaza = x0 == a0 && z0 == a0;
                double d = norm(mx, mz);
                if (!plaza) {
                    if (d > SUELTA) continue;
                    if (d > NUCLEO) {
                        double t = (d - NUCLEO) / (SUELTA - NUCLEO);
                        if (ruido(i, j, 1) > 1 - 0.9 * t) continue;
                    }
                }
                if (plaza) inicio = Plano.key(i, j);
                candidatas.put(Plano.key(i, j), new Manzana(x0, z0, x1, z1, plaza ? Anillo.PLAZA : anillo(mx, mz, x0, z0, x1, z1, a0, wp, i, j), plaza, d));
            }
        List<Manzana> manzanas = new ArrayList<>();
        Set<Long> ocupado = new HashSet<>();
        java.util.ArrayDeque<Long> cola = new java.util.ArrayDeque<>(List.of(inicio));
        Set<Long> vistas = new HashSet<>(List.of(inicio));
        while (!cola.isEmpty()) {
            long k = cola.poll();
            Manzana m = candidatas.get(k);
            if (m == null) continue;
            manzanas.add(m);
            for (int x = m.x0(); x <= m.x1(); x++)
                for (int z = m.z0(); z <= m.z1(); z++) ocupado.add(Plano.key(x, z));
            int i = (int) (k >> 32), j = (int) k;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                long n = Plano.key(i + d[0], j + d[1]);
                if (candidatas.containsKey(n) && vistas.add(n)) cola.add(n);
            }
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
        manzanasOcupadas = ocupado;
        for (Manzana m : manzanas) lotes(m);
        quitarCallesDeOrilla();
    }

    /** Chunks de manzana (relativos al centro), para saber qué calles son de la orilla. */
    private Set<Long> manzanasOcupadas = Set.of();

    /** ¿La calle (absoluta) tiene campo de un lado? */
    private boolean deOrilla(int x, int z) {
        for (int[] d : D4) {
            int nx = x + d[0], nz = z + d[1];
            Plano.Info i = pl.celdaEn(nx, nz);
            boolean calle = i != null && (i.celda() == Celda.CALLE || i.celda() == Celda.AVENIDA);
            if (!calle && !manzanasOcupadas.contains(Plano.key(nx - a.cx, nz - a.cz)) && (i == null || i.asentamiento() != a.id)) return true;
        }
        return false;
    }

    /**
     * La rejilla no acaba en una calle que rodea todo: se quitan las calles de la orilla a las que no da ningún lote
     * (quedan calles sin salida, de donde salen las veredas), sin dejar calles sueltas.
     */
    private void quitarCallesDeOrilla() {
        Set<Long> usadas = new HashSet<>();
        for (Plano.Lote l : pl.lotes) {
            if (l.asentamiento != a.id) continue;
            for (int i = 0; i < l.w; i++)
                for (int j = 0; j < l.h; j++) {
                    int x = l.x + i + D4[l.rot][0], z = l.z + j + D4[l.rot][1];
                    usadas.add(Plano.key(x, z));
                }
        }
        Set<Long> puertas = new HashSet<>();
        for (int[] g : a.puertas) puertas.add(Plano.key(g[0], g[1]));
        List<int[]> calles = new ArrayList<>();
        for (int x = a.minX; x <= a.maxX; x++)
            for (int z = a.minZ; z <= a.maxZ; z++) {
                Plano.Info i = pl.celdaEn(x, z);
                if (i != null && i.asentamiento() == a.id && i.celda() == Celda.CALLE) calles.add(new int[]{x, z});
            }
        List<int[]> quitar = new ArrayList<>();
        for (int[] c : calles)
            if (!usadas.contains(Plano.key(c[0], c[1])) && !puertas.contains(Plano.key(c[0], c[1])) && deOrilla(c[0], c[1])) quitar.add(c);
        // de afuera hacia adentro, y solo si las demás calles siguen unidas
        quitar.sort((u, v) -> Double.compare(Math.hypot(v[0] - a.cx, v[1] - a.cz), Math.hypot(u[0] - a.cx, u[1] - a.cz)));
        for (int[] c : quitar) {
            Plano.Info antes = pl.celdaEn(c[0], c[1]);
            pl.quitar(c[0], c[1]);
            if (!callesUnidas()) pl.celda(a, c[0], c[1], antes.celda(), antes.anillo(), -1);
        }
    }

    private boolean callesUnidas() {
        List<Long> todas = new ArrayList<>();
        for (int x = a.minX; x <= a.maxX; x++)
            for (int z = a.minZ; z <= a.maxZ; z++) {
                Plano.Info i = pl.celdaEn(x, z);
                if (i != null && i.asentamiento() == a.id && (i.celda() == Celda.CALLE || i.celda() == Celda.AVENIDA)) todas.add(Plano.key(x, z));
            }
        if (todas.isEmpty()) return true;
        Set<Long> set = new HashSet<>(todas), vistas = new HashSet<>();
        java.util.ArrayDeque<Long> q = new java.util.ArrayDeque<>(List.of(todas.get(0)));
        vistas.add(todas.get(0));
        while (!q.isEmpty()) {
            long k = q.poll();
            int x = (int) (k >> 32), z = (int) k;
            for (int[] d : D4) {
                long n = Plano.key(x + d[0], z + d[1]);
                if (set.contains(n) && vistas.add(n)) q.add(n);
            }
        }
        return vistas.size() == set.size();
    }

    private void puerta(int x, int z, int dir) {
        pl.celda(a, a.cx + x, a.cz + z, Celda.AVENIDA, null, -1);
        a.puertas.add(new int[]{a.cx + x, a.cz + z, dir});
    }

    private Anillo anillo(double mx, double mz, int x0, int z0, int x1, int z1, int a0, int wp, int i, int j) {
        // fronteras entre capas irregulares: cada manzana se corre un poco hacia adentro o hacia afuera
        double d = norm(mx, mz) + (ruido(i, j, 2) - 0.5) * 0.14;
        // las manzanas que dan a la plaza: gobierno, iglesia (centro)
        boolean dx = x0 <= a0 + wp + 1 && x1 >= a0 - 2, dz = z0 <= a0 + wp + 1 && z1 >= a0 - 2;
        boolean lado = (dx && z0 <= a0 + wp - 1 && z1 >= a0) || (dz && x0 <= a0 + wp - 1 && x1 >= a0);
        if (a.tipo != Tipo.SUBURBIO && (lado || (a.tipo == Tipo.METROPOLI && dx && dz))) return Anillo.CENTRO;
        return switch (a.tipo) {
            case METROPOLI -> d < .30 ? Anillo.CENTRO : d < .55 ? Anillo.COMERCIO : d < .80 ? Anillo.MODERNAS : d < .95 ? Anillo.SENCILLAS : Anillo.ORILLA;
            case CIUDAD -> d < .45 ? Anillo.COMERCIO : d < .75 ? Anillo.MODERNAS : d < .95 ? Anillo.SENCILLAS : Anillo.ORILLA;
            case SUBURBIO -> d < .35 ? Anillo.COMERCIO : d < .95 ? Anillo.MODERNAS : Anillo.ORILLA;
            default -> d < .50 ? Anillo.COMERCIO : d < .95 ? Anillo.SENCILLAS : Anillo.ORILLA;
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
                // en la zona suelta quedan baldíos (cada vez más hacia afuera)
                double baldio = Math.max(0, Math.min(0.4, (m.d() - 0.85) * 1.3));
                if (m.anillo() != Anillo.CENTRO && r.nextDouble() < baldio) {
                    for (int i = 0; i < w; i++)
                        for (int j = 0; j < h; j++) pl.celda(a, bx + m.x0() + x + i, bz + m.z0() + z + j, Celda.PATIO, m.anillo(), -1);
                    continue;
                }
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
        double bs = -1e9;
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
            if (i != null && deOrilla(cx, cz)) s -= 2.5;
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

    // ------------------------------------------------------------------ orilla difuminada

    private static final int[][] D4 = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    private final List<List<double[]>> hechas = new ArrayList<>();

    /**
     * Casas sueltas o en grupitos fuera de la rejilla: a lo largo de veredas que salen de las calles de la orilla
     * y de las carreteras de entrada. Se llama después de trazar las carreteras.
     */
    void difusa() {
        int largo = a.largoVeredas();
        int cuantas = switch (a.tipo) {
            case METROPOLI -> 12;
            case CIUDAD, SUBURBIO -> 8;
            case PUEBLO -> 5;
            case PUEBLO_LINEAL -> 4;
            case CASERIO -> 2;
        };
        // 1. veredas desde las calles de la orilla, repartidas alrededor
        List<int[]> fuentes = new ArrayList<>();
        for (int x = a.minX; x <= a.maxX; x++)
            for (int z = a.minZ; z <= a.maxZ; z++) {
                Plano.Info i = pl.celdaEn(x, z);
                if (i == null || i.asentamiento() != a.id || (i.celda() != Celda.CALLE && i.celda() != Celda.AVENIDA)) continue;
                for (int d = 0; d < 4; d++) {
                    int nx = x + D4[d][0], nz = z + D4[d][1];
                    if (pl.celdaEn(nx, nz) != null || pl.chunkConCamino(nx, nz)) continue;
                    if ((x - a.cx) * D4[d][0] + (z - a.cz) * D4[d][1] <= 0) continue;
                    fuentes.add(new int[]{x, z, d});
                }
            }
        java.util.Collections.shuffle(fuentes, r);
        List<Double> angulos = new ArrayList<>();
        double sep = 2 * Math.PI / (cuantas * 1.6);
        for (int[] f : fuentes) {
            if (angulos.size() >= cuantas) break;
            double ang = Math.atan2(f[1] - a.cz, f[0] - a.cx);
            boolean cerca = false;
            for (double o : angulos) if (Math.abs(Math.atan2(Math.sin(ang - o), Math.cos(ang - o))) < sep) cerca = true;
            if (cerca) continue;
            double bx = f[0] * 16 + 8 + D4[f[2]][0] * 8, bz = f[1] * 16 + 8 + D4[f[2]][1] * 8;
            List<double[]> v = vereda(bx, bz, Math.atan2(D4[f[2]][1], D4[f[2]][0]), largo * (0.55 + 0.45 * r.nextDouble()), true);
            if (v == null) continue;
            angulos.add(ang);
            a.salidasVereda.add(f);
        }
        // 1b. del otro lado de las calles de la orilla también hay casas (la rejilla no acaba en una calle vacía)
        Set<Long> salidas = new HashSet<>();
        for (int[] f : a.salidasVereda) salidas.add(Plano.key(f[0] + D4[f[2]][0], f[1] + D4[f[2]][1]));
        for (int[] f : fuentes) {
            int nx = f[0] + D4[f[2]][0], nz = f[1] + D4[f[2]][1];
            if (salidas.contains(Plano.key(nx, nz)) || ruido(nx, nz, 3) > 0.45) continue;
            if (libre(nx, nz)) pl.nuevoLote(a, nx, nz, 1, 1, (f[2] + 2) % 4, Anillo.DISPERSA);
        }
        // 2. casas a la orilla de las carreteras de entrada, y alguna vereda que sale de ellas
        for (Plano.Camino c : pl.caminos) {
            if (c.vereda || (c.a != a.id && c.b != a.id)) continue;
            boolean alReves = c.a != a.id;
            int n = c.xs.length;
            double s = 0;
            boolean ramal = false;
            int[] previo = {0, 0};
            for (int k = 1; k < n; k++) {
                int i0 = alReves ? n - k : k - 1, i1 = alReves ? n - 1 - k : k;
                double dx = c.xs[i1] - c.xs[i0], dz = c.zs[i1] - c.zs[i0], l = Math.hypot(dx, dz);
                s += l;
                if (s < 24) continue;
                if (s > largo + 24) break;
                if (k % 4 != 0 || l == 0) continue;
                double t = (s - 24) / largo;
                for (int lado = -1; lado <= 1; lado += 2) {
                    int li = (lado + 1) / 2;
                    double p = 0.5 * (1 - t) + 0.08 + (previo[li] > 0 && previo[li] < 3 ? 0.3 : 0);
                    if (r.nextDouble() < p && casa(c.xs[i1], c.zs[i1], -dz / l * lado, dx / l * lado, c.ancho / 2.0 + 2, Anillo.DISPERSA))
                        previo[li]++;
                    else previo[li] = 0;
                }
                if (!ramal && s > 40 && s < largo * 0.6 && r.nextInt(6) == 0) {
                    ramal = true;
                    int lado = r.nextBoolean() ? 1 : -1;
                    double h = Math.atan2(dz, dx) + lado * (Math.PI / 2 + (r.nextDouble() - 0.5) * 0.6);
                    double off = c.ancho / 2.0 + 1;
                    vereda(c.xs[i1] - dz / l * lado * off, c.zs[i1] + dx / l * lado * off, h, largo * 0.5, false);
                }
            }
        }
        // 3. al final de la vereda más larga, un grupito (una tienda y casas alrededor)
        if (a.tipo != Tipo.CASERIO && !hechas.isEmpty()) {
            List<double[]> larga = hechas.get(0);
            for (List<double[]> v : hechas) if (v.size() > larga.size()) larga = v;
            casas(larga, larga.size() * 6 / 10, 0.9, true);
        }
    }

    /** Traza una vereda que serpentea hacia afuera, pone casas a sus lados y quizá un ramal. null si quedó muy corta. */
    private List<double[]> vereda(double x, double z, double rumbo, double largo, boolean ramal) {
        List<double[]> pts = new ArrayList<>();
        pts.add(new double[]{x, z});
        double h = rumbo;
        int pasos = (int) (largo / 4);
        int lim = pl.p.half - 48;
        for (int k = 0; k < pasos; k++) {
            h += r.nextGaussian() * 0.16;
            h += 0.08 * Math.atan2(Math.sin(rumbo - h), Math.cos(rumbo - h));
            double nx = x + Math.cos(h) * 4, nz = z + Math.sin(h) * 4;
            int cx = ((int) Math.floor(nx)) >> 4, cz = ((int) Math.floor(nz)) >> 4;
            if (Math.abs(nx - pl.p.cx) > lim || Math.abs(nz - pl.p.cz) > lim) break;
            if (k > 1 && pl.celdaEn(cx, cz) != null) break;
            if (pl.agua((int) nx, (int) nz)) break;
            boolean camino = k > 3 && pl.chunkConCamino(cx, cz);
            x = nx;
            z = nz;
            pts.add(new double[]{x, z});
            if (camino && pl.enCamino((int) x, (int) z)) break;   // llegó a una carretera: ahí se une
        }
        if (pts.size() < 7) return null;
        pl.nuevaVereda(a, pts);
        hechas.add(pts);
        casas(pts, 2, 0, false);
        // la vereda casi siempre lleva a algo: una casa al final
        if (r.nextInt(10) < 6) {
            double[] u = pts.get(pts.size() - 1), w = pts.get(pts.size() - 2);
            double dx = u[0] - w[0], dz = u[1] - w[1], l = Math.max(1e-6, Math.hypot(dx, dz));
            casa(u[0], u[1], dx / l, dz / l, 2, Anillo.DISPERSA);
        }
        if (ramal && pts.size() > 14 && r.nextInt(100) < 35) {
            int i = pts.size() * (3 + r.nextInt(4)) / 10;
            double[] q = pts.get(i), q0 = pts.get(i - 1);
            double hq = Math.atan2(q[1] - q0[1], q[0] - q0[0]) + (r.nextBoolean() ? 1 : -1) * (0.7 + r.nextDouble() * 0.5);
            vereda(q[0], q[1], hq, (pts.size() - i) * 4 * 0.6, false);
        }
        return pts;
    }

    /**
     * Casas a los dos lados de la vereda desde el punto 'desde': solas o en grupitos de 2 a 4, más espaciadas mientras
     * más lejos. 'extra' sube la probabilidad (grupito); con 'tienda' la primera casa es una tiendita.
     */
    private void casas(List<double[]> pts, int desde, double extra, boolean tienda) {
        int[] seguidas = {0, 0};
        int total = pts.size();
        for (int i = Math.max(1, desde); i < total; i += 3) {
            double[] q = pts.get(i), q0 = pts.get(i - 1);
            double dx = q[0] - q0[0], dz = q[1] - q0[1], l = Math.hypot(dx, dz);
            if (l == 0) continue;
            double t = i / (double) total;
            for (int lado = -1; lado <= 1; lado += 2) {
                int li = (lado + 1) / 2;
                double p = extra > 0 ? extra : 0.6 * Math.pow(1 - t, 1.1) + 0.08;
                if (seguidas[li] > 0 && seguidas[li] < 2 + r.nextInt(3)) p += 0.35;
                else if (seguidas[li] >= 2) p = 0.05;
                Anillo an = tienda ? Anillo.COMERCIO : Anillo.DISPERSA;
                if (r.nextDouble() < p && casa(q[0], q[1], -dz / l * lado, dx / l * lado, 2, an)) {
                    seguidas[li]++;
                    tienda = false;
                } else seguidas[li] = 0;
            }
        }
    }

    /** ¿Se puede poner una casa suelta en el chunk? (vacío, sin caminos ni veredas encima, seco y dentro del cerco) */
    private boolean libre(int cx, int cz) {
        if (pl.celdaEn(cx, cz) != null || pl.chunkConCamino(cx, cz)) return false;
        for (Plano.Camino v : pl.veredas)
            if (Plano.distanciaRect(v, cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15) < 2.5) return false;
        int lim = pl.p.half - 48;
        if (Math.abs(cx * 16 + 8 - pl.p.cx) > lim || Math.abs(cz * 16 + 8 - pl.p.cz) > lim) return false;
        for (int[] o : new int[][]{{2, 2}, {13, 2}, {2, 13}, {13, 13}, {8, 8}})
            if (pl.agua(cx * 16 + o[0], cz * 16 + o[1])) return false;
        // ni pegada a un río o lago
        if (pl.aguas != null && pl.aguas.distancia(cx * 16 + 8, cz * 16 + 8) < 12) return false;
        return true;
    }

    /** Pone un lote de 1 chunk junto al punto (x, z), del lado (nx, nz), con el frente hacia el punto. */
    private boolean casa(double x, double z, double nx, double nz, double sep, Anillo an) {
        // el chunk más cercano al lado del punto que no pise ninguna vereda ni camino (y que no quede lejos)
        for (double off = sep + 8; off <= sep + 20; off += 3) {
            double px = x + nx * off, pz = z + nz * off;
            int cx = ((int) Math.floor(px)) >> 4, cz = ((int) Math.floor(pz)) >> 4;
            if (pl.celdaEn(cx, cz) != null || pl.chunkConCamino(cx, cz)) continue;
            double cerca = Double.MAX_VALUE;
            for (Plano.Camino v : pl.veredas) cerca = Math.min(cerca, Plano.distanciaRect(v, cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15));
            if (cerca < 2.5) continue;
            double borde = Math.max(0, Math.max(Math.abs(x - (cx * 16 + 7.5)) - 8, Math.abs(z - (cz * 16 + 7.5)) - 8));
            if (borde > sep + 6 || !libre(cx, cz)) return false;
            // el frente mira hacia la vereda o carretera
            double dx = x - (cx * 16 + 8), dz = z - (cz * 16 + 8);
            int rot = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
            // la entrada (de la mitad del frente al camino) no debe quedar larga
            double fx = cx * 16 + 8 + D4[rot][0] * 8, fz = cz * 16 + 8 + D4[rot][1] * 8;
            if (Math.hypot(fx - x, fz - z) > sep + 7) return false;
            pl.nuevoLote(a, cx, cz, 1, 1, rot, an);
            return true;
        }
        return false;
    }
}
