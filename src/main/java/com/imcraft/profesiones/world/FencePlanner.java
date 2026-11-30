package com.imcraft.profesiones.world;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Traza del cerco alrededor del agua, calculada antes de que existan los chunks (con la altura que va a tener el
 * terreno según el generador y el bioma):
 * <ul>
 *   <li>Río (o agua angosta): puente de madera sobre pilotes con malla encima, y un puesto en la orilla.</li>
 *   <li>Lago: el cerco lo rodea por la orilla de afuera si más de la mitad del lago queda dentro del mapa;
 *       si no, por la orilla de adentro.</li>
 *   <li>Mar: el cerco va por la orilla, del lado de tierra.</li>
 * </ul>
 * Si no se encuentra camino por tierra (agua enorme), se hace puente.
 */
public final class FencePlanner {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/cerco");
    /** Tipos de columna extra. */
    public static final int LAND = 0, BRIDGE_X = 1, BRIDGE_Z = 2;
    private static final int STEP = 8;          // rejilla de búsqueda alrededor de lagos (bloques)
    private static final int DEPTH = 320;       // hasta dónde se puede alejar el desvío de la línea
    private static final int RIVER_MAX = 64;    // un río más ancho que esto se trata como lago
    private static final int MERGE = 64;        // tramos de agua separados por menos tierra que esto son uno solo

    private final ServerLevel level;
    private final ChunkGenerator gen;
    private final RandomState rs;
    private final int sea;
    private final Map<Long, Boolean> waterCache = new HashMap<>();

    /** Columnas de la línea recta que NO llevan cerco (las reemplaza un desvío o un puente). */
    public final List<long[]> skip = new ArrayList<>();       // {x, z}
    /** Columnas extra: {x, z, tipo}. */
    public final List<int[]> extra = new ArrayList<>();
    /** Puestos en las orillas de los puentes: {x, z, rot}. */
    public final List<int[]> posts = new ArrayList<>();

    public FencePlanner(ServerLevel level) {
        this.level = level;
        this.gen = level.getChunkSource().getGenerator();
        this.rs = level.getChunkSource().randomState();
        this.sea = level.getSeaLevel();
    }

    /**
     * ¿Hay agua aquí? Barato: densidad del terreno justo abajo y justo arriba del nivel del agua. Si las dos están
     * huecas es agua (río, lago, mar); si arriba es sólido, es tierra (aunque abajo haya una cueva).
     */
    /** Plano propio con ríos y lagos del mod: el agua sale de ahí (el terreno plano ya no tiene agua del generador). */
    static volatile com.imcraft.profesiones.world.plano.Plano planoAgua;

    boolean water(int x, int z) {
        var pa = planoAgua;
        if (pa != null && pa.aguas != null) return pa.aguas.en(x, z);
        long k = ((long) x << 32) ^ (z & 0xffffffffL);
        Boolean w = waterCache.get(k);
        if (w == null) {
            var f = rs.router().finalDensity();
            w = f.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, sea - 1, z)) <= 0
                    && f.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, sea + 1, z)) <= 0;
            waterCache.put(k, w);
            samples++;
        }
        return w;
    }

    /** Estadísticas para el registro. */
    private int samples, rivers, lakes, shores, skipped;
    private long deadline = System.currentTimeMillis() + 90_000;

    public String stats() {
        return samples + " puntos revisados; ríos " + rivers + ", lagos rodeados " + lakes + ", por la orilla " + shores
                + (skipped > 0 ? ", sin revisar por tiempo " + skipped : "");
    }

    private Holder<Biome> biome(int x, int z) {
        return gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea), QuartPos.fromBlock(z), rs.sampler());
    }

    /** Un lado del cerco: desde (x0,z0) avanzando (ux,uz) L bloques; (nx,nz) apunta hacia adentro del mapa. */
    public void side(int x0, int z0, int ux, int uz, int nx, int nz, int L) {
        boolean alongX = ux != 0;
        // tramos con agua sobre la línea (muestreo cada 2 bloques, huecos de tierra chicos se unen)
        List<int[]> runs = new ArrayList<>();
        int start = -1, lastWater = -100;
        for (int t = 0; t <= L; t += 4) {
            if (water(x0 + ux * t, z0 + uz * t)) {
                if (start < 0 || t - lastWater > MERGE) {
                    if (start >= 0) runs.add(new int[]{start, lastWater});
                    start = t;
                }
                lastWater = t;
            }
        }
        if (start >= 0) runs.add(new int[]{start, lastWater});
        for (int[] run : runs) {
            if (System.currentTimeMillis() > deadline) {
                skipped++;
                continue;                       // se acabó el tiempo: ahí el cerco queda recto (no se pone sobre el agua)
            }
            int a = Math.max(0, run[0] - 3), b = Math.min(L, run[1] + 3);
            int mx = x0 + ux * (a + b) / 2, mz = z0 + uz * (a + b) / 2;
            Holder<Biome> bio = biome(mx, mz);
            boolean river = bio.is(BiomeTags.IS_RIVER) && b - a <= RIVER_MAX;
            boolean ocean = bio.is(BiomeTags.IS_OCEAN) || bio.is(BiomeTags.IS_BEACH);
            if (river || (!ocean && b - a <= 12)) {
                rivers++;
                bridge(x0, z0, ux, uz, nx, nz, a, b, alongX);
                continue;
            }
            if (!ocean) {
                // lago: rodearlo por fuera si más de la mitad queda dentro del mapa; si no, por dentro
                int sideSign = insideShare(x0, z0, ux, uz, nx, nz, a, b) > 0.5 ? -1 : 1;
                if (detour(x0, z0, ux, uz, nx, nz, a, b, L, sideSign) || (sideSign < 0 && detour(x0, z0, ux, uz, nx, nz, a, b, L, 1))) {
                    lakes++;
                    continue;
                }
            }
            // mar (o lago enorme): el cerco va por la orilla, del lado de tierra
            shores++;
            shore(x0, z0, ux, uz, nx, nz, a, b, L);
        }
    }

    /** Para cada punto del tramo, avanzar hacia adentro hasta la tierra y poner ahí el cerco (por la playa). */
    private void shore(int x0, int z0, int ux, int uz, int nx, int nz, int a, int b, int L) {
        int ta = Math.max(0, a - 8), tb = Math.min(L, b + 8);
        int[] prev = null;
        for (int t = ta; t <= tb; t += 4) {
            int n = 0;
            while (n < 1200) {
                int x = x0 + ux * t + nx * n, z = z0 + uz * t + nz * n;
                if (!water(x, z) && !water(x + nx * 4, z + nz * 4)) break;
                n += 4;
            }
            int[] p = {x0 + ux * t + nx * n, z0 + uz * t + nz * n};
            if (prev != null) line(prev, p);
            prev = p;
        }
        for (int t = ta; t <= tb; t++) skip.add(new long[]{x0 + ux * t, z0 + uz * t});
    }

    /** Columnas de cerco entre dos puntos (sin huecos en diagonal). */
    private void line(int[] p, int[] q) {
        int dx = q[0] - p[0], dz = q[1] - p[1];
        int steps = Math.max(Math.abs(dx), Math.abs(dz));
        int lx = p[0], lz = p[1];
        extra.add(new int[]{lx, lz, LAND});
        for (int s = 1; s <= steps; s++) {
            int x = p[0] + Math.round(dx * s / (float) steps), z = p[1] + Math.round(dz * s / (float) steps);
            if (x != lx && z != lz) extra.add(new int[]{x, lz, LAND});
            extra.add(new int[]{x, z, LAND});
            lx = x;
            lz = z;
        }
    }

    private void bridge(int x0, int z0, int ux, int uz, int nx, int nz, int a, int b, boolean alongX) {
        for (int t = a - 1; t <= b + 1; t++) {
            int x = x0 + ux * t, z = z0 + uz * t;
            skip.add(new long[]{x, z});
            extra.add(new int[]{x, z, alongX ? BRIDGE_X : BRIDGE_Z});
        }
        // puesto en la orilla de adentro, un poco antes del puente
        int t = Math.max(0, a - 16);
        posts.add(new int[]{x0 + ux * t + nx * 2, z0 + uz * t + nz * 2});
    }

    /** Qué parte del cuerpo de agua (rellenado alrededor del tramo) queda del lado de adentro. */
    private double insideShare(int x0, int z0, int ux, int uz, int nx, int nz, int a, int b) {
        int inside = 0, total = 0;
        ArrayDeque<int[]> open = new ArrayDeque<>();
        java.util.HashSet<Long> seen = new java.util.HashSet<>();
        for (int t = a; t <= b; t += STEP) open.add(new int[]{t, 0});
        int limit = 6000;
        while (!open.isEmpty() && total < limit) {
            int[] c = open.poll();
            long k = ((long) c[0] << 32) ^ (c[1] & 0xffffffffL);
            if (!seen.add(k)) continue;
            if (c[0] < a - DEPTH * 2 || c[0] > b + DEPTH * 2 || Math.abs(c[1]) > DEPTH * 2) continue;
            int x = x0 + ux * c[0] + nx * c[1], z = z0 + uz * c[0] + nz * c[1];
            if (!water(x, z)) continue;
            total++;
            if (c[1] > 0) inside++;
            open.add(new int[]{c[0] + STEP, c[1]});
            open.add(new int[]{c[0] - STEP, c[1]});
            open.add(new int[]{c[0], c[1] + STEP});
            open.add(new int[]{c[0], c[1] - STEP});
        }
        return total == 0 ? 0 : inside / (double) total;
    }

    /** Camino por tierra alrededor del tramo, del lado pedido de la línea (BFS en rejilla de 8 bloques). */
    private boolean detour(int x0, int z0, int ux, int uz, int nx, int nz, int a, int b, int L, int sideSign) {
        int ta = Math.max(0, a - 4), tb = Math.min(L, b + 4);
        int tMin = Math.max(-16, ta - DEPTH), tMax = tb + DEPTH;
        int W = (tMax - tMin) / STEP + 1, H = DEPTH / STEP + 1;
        // celda (i, j): t = tMin + i*STEP, n = sideSign * j*STEP
        int[] prev = new int[W * H];
        java.util.Arrays.fill(prev, -2);
        int si = (ta - tMin) / STEP, ei = Math.min(W - 1, (tb - tMin + STEP - 1) / STEP);
        ArrayDeque<Integer> open = new ArrayDeque<>();
        prev[si] = -1;
        open.add(si);
        boolean found = false;
        while (!open.isEmpty()) {
            int c = open.poll();
            int i = c % W, j = c / W;
            if (i == ei && j == 0) {
                found = true;
                break;
            }
            for (int di = -1; di <= 1; di++)
                for (int dj = -1; dj <= 1; dj++) {
                    if (di == 0 && dj == 0) continue;
                    int ni = i + di, nj = j + dj;
                    if (ni < 0 || nj < 0 || ni >= W || nj >= H) continue;
                    int n = nj * W + ni;
                    if (prev[n] != -2) continue;
                    int t = tMin + ni * STEP, off = sideSign * nj * STEP;
                    int x = x0 + ux * t + nx * off, z = z0 + uz * t + nz * off;
                    // la celda y su vecina hacia el agua deben ser tierra (deja 1 de orilla)
                    if (water(x, z) || water(x + nx * 4, z + nz * 4) || water(x - nx * 4, z - nz * 4)) {
                        prev[n] = -3;
                        continue;
                    }
                    prev[n] = c;
                    open.add(n);
                }
        }
        if (!found) return false;
        List<int[]> pts = new ArrayList<>();
        for (int c = ei; c != -1; c = prev[c]) {
            int i = c % W, j = c / W;
            int t = tMin + i * STEP, off = sideSign * j * STEP;
            pts.add(new int[]{x0 + ux * t + nx * off, z0 + uz * t + nz * off});
        }
        // la línea recta entre ta y tb se quita; el desvío se dibuja por bloques
        for (int t = tMin + si * STEP; t <= tMin + ei * STEP; t++) skip.add(new long[]{x0 + ux * t, z0 + uz * t});
        for (int k = 0; k + 1 < pts.size(); k++) line(pts.get(k), pts.get(k + 1));
        return true;
    }
}
