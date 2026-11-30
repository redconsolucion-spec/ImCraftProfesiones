package com.imcraft.profesiones.world.plano;

import com.imcraft.profesiones.world.plano.Plano.Celda;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Qué va en cada bloque de una calle o avenida (Java puro; el lado Minecraft lo convierte en bloques de Saros).
 *
 * Calle (16 de ancho): 3 de banqueta, 10 de asfalto con línea amarilla discontinua, 3 de banqueta.
 * Avenida: 2 de banqueta, 5 de carril, 2 de camellón (pasto con faroles y árboles), 5 de carril, 2 de banqueta;
 * en pueblos va sin camellón, con línea amarilla.
 * Los cruces se arman según los chunks vecinos (cruz, T, esquina, calle cerrada) con cebras en cada brazo, semáforos
 * donde cruza una avenida en ciudad o metrópoli y altos en las calles que llegan a una avenida (y en los pueblos).
 */
public final class Calles {

    // ------------------------------------------------------------------ piezas de suelo
    public static final byte NADA = 0, ASFALTO = 1, BACHE = 2, LINEA_AMARILLA = 3, LINEA_BLANCA = 4, CEBRA = 5,
            BANQUETA = 6, GUARNICION = 7, CAMELLON = 8, TIERRA = 9, GRAVA = 10, ASFALTO_VIEJO = 11, CAMELLON_ORILLA = 12;

    /** Muebles de la calle. dir = hacia dónde mira (0 norte, 1 este, 2 sur, 3 oeste). */
    public enum Mueble { FAROL, ARBOL, SEMAFORO, ALTO }

    public record Objeto(int x, int z, Mueble tipo, int dir) {}

    /** Lo que lleva un chunk: suelo[lz * 16 + lx], eje de la línea (0 = corre norte-sur, 1 = este-oeste) y muebles. */
    public static final class Pintura {
        public final byte[] suelo = new byte[256];
        public final byte[] eje = new byte[256];
        public final List<Objeto> objetos = new ArrayList<>();

        void put(int lx, int lz, byte p, int e) {
            suelo[lz * 16 + lx] = p;
            eje[lz * 16 + lx] = (byte) e;
        }

        public byte at(int lx, int lz) {
            return suelo[lz * 16 + lx];
        }
    }

    private static final int[][] D4 = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    private static final int NADA_V = 0, CALLE_V = 1, AVENIDA_V = 2, VEREDA_V = 3;

    private static int tipo(Plano.Info i) {
        if (i == null) return NADA_V;
        return i.celda() == Celda.AVENIDA ? AVENIDA_V : i.celda() == Celda.CALLE ? CALLE_V : NADA_V;
    }

    /** Banda de asfalto (lo, hi) a lo ancho del chunk según el tipo de calle. */
    private static int[] banda(int t) {
        return t == AVENIDA_V ? new int[]{2, 13} : new int[]{3, 12};
    }

    /** La pintura del chunk si es calle o avenida; null si no. */
    public static Pintura de(Plano pl, int cx, int cz) {
        Plano.Info yo = pl.info(cx, cz);
        if (yo == null || (yo.celda() != Celda.CALLE && yo.celda() != Celda.AVENIDA)) return null;
        Plano.Asentamiento a = pl.asentamiento(yo.asentamiento());
        boolean grande = a.tipo == Plano.Tipo.METROPOLI || a.tipo == Plano.Tipo.CIUDAD || a.tipo == Plano.Tipo.SUBURBIO;
        int propio = tipo(yo);
        int[] vec = new int[4];
        for (int d = 0; d < 4; d++) {
            Plano.Info n = pl.info(cx + D4[d][0], cz + D4[d][1]);
            vec[d] = n != null && n.asentamiento() == yo.asentamiento() ? tipo(n) : NADA_V;
        }
        for (int[] g : a.puertas) if (g[0] == cx && g[1] == cz) vec[g[2]] = AVENIDA_V;
        boolean[] salida = new boolean[4];
        for (int[] g : a.salidasVereda) if (g[0] == cx && g[1] == cz) salida[g[2]] = true;

        boolean ns = vec[0] != NADA_V || vec[2] != NADA_V, ew = vec[1] != NADA_V || vec[3] != NADA_V;
        if (!ns && !ew) ew = true;
        boolean cruce = ns && ew;
        int tNs = (vec[0] == AVENIDA_V || vec[2] == AVENIDA_V) ? AVENIDA_V : CALLE_V;
        int tEw = (vec[1] == AVENIDA_V || vec[3] == AVENIDA_V) ? AVENIDA_V : CALLE_V;
        if (!cruce) {
            if (ns) tNs = propio;
            else tEw = propio;
        }
        int[] bNs = banda(tNs), bEw = banda(tEw);
        // en pueblos la avenida va sin camellón
        boolean camellonNs = tNs == AVENIDA_V && grande, camellonEw = tEw == AVENIDA_V && grande;
        Random r = new Random(pl.seed ^ Plano.key(cx, cz) * 0x2545F4914F6CDD1DL);
        Pintura p = new Pintura();
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                boolean enNs = false, enEw = false;
                if (!cruce) {
                    // tramo recto o calle cerrada (el asfalto acaba a 3 del lado cerrado)
                    if (ns) enNs = bNs[0] <= lx && lx <= bNs[1] && (vec[0] != NADA_V || lz >= 3) && (vec[2] != NADA_V || lz <= 12);
                    else enEw = bEw[0] <= lz && lz <= bEw[1] && (vec[3] != NADA_V || lx >= 3) && (vec[1] != NADA_V || lx <= 12);
                } else {
                    enNs = bNs[0] <= lx && lx <= bNs[1] && ((vec[0] != NADA_V && lz < bEw[0]) || (vec[2] != NADA_V && lz > bEw[1]) || (bEw[0] <= lz && lz <= bEw[1]));
                    enEw = bEw[0] <= lz && lz <= bEw[1] && ((vec[3] != NADA_V && lx < bNs[0]) || (vec[1] != NADA_V && lx > bNs[1]) || (bNs[0] <= lx && lx <= bNs[1]));
                }
                if (enNs || enEw) {
                    byte c = r.nextInt(150) == 0 ? BACHE : ASFALTO;
                    int e = enNs ? 0 : 1;
                    if (cruce) {
                        // cebras en los brazos, sobre la franja de banqueta del otro eje
                        if (enNs && !enEw && ((lz < bEw[0] && lz >= bEw[0] - 3) || (lz > bEw[1] && lz <= bEw[1] + 3)) && lx % 2 == 0) c = CEBRA;
                        if (enEw && !enNs && ((lx < bNs[0] && lx >= bNs[0] - 3) || (lx > bNs[1] && lx <= bNs[1] + 3)) && lz % 2 == 0) c = CEBRA;
                    } else if (ns) {
                        if (camellonNs) {
                            if ((lx == 4 || lx == 11) && lz % 8 < 4) c = LINEA_BLANCA;
                        } else if (lx == 7 && lz % 8 < 4) c = LINEA_AMARILLA;
                    } else {
                        if (camellonEw) {
                            if ((lz == 4 || lz == 11) && lx % 8 < 4) c = LINEA_BLANCA;
                        } else if (lz == 7 && lx % 8 < 4) c = LINEA_AMARILLA;
                    }
                    p.put(lx, lz, c, e);
                } else {
                    // banqueta: la fila pegada al asfalto es guarnición
                    boolean guarn = false;
                    for (int[] d : D4) {
                        int nx = lx + d[0], nz = lz + d[1];
                        if (nx < 0 || nz < 0 || nx > 15 || nz > 15) continue;
                        boolean asf = cruce
                                ? (bNs[0] <= nx && nx <= bNs[1] && ((vec[0] != NADA_V && nz < bEw[0]) || (vec[2] != NADA_V && nz > bEw[1]) || (bEw[0] <= nz && nz <= bEw[1])))
                                || (bEw[0] <= nz && nz <= bEw[1] && ((vec[3] != NADA_V && nx < bNs[0]) || (vec[1] != NADA_V && nx > bNs[1]) || (bNs[0] <= nx && nx <= bNs[1])))
                                : ns ? (bNs[0] <= nx && nx <= bNs[1] && (vec[0] != NADA_V || nz >= 3) && (vec[2] != NADA_V || nz <= 12))
                                : (bEw[0] <= nz && nz <= bEw[1] && (vec[3] != NADA_V || nx >= 3) && (vec[1] != NADA_V || nx <= 12));
                        if (asf) guarn = true;
                    }
                    p.put(lx, lz, guarn ? GUARNICION : BANQUETA, 0);
                }
                // camellón de la avenida (tramo recto)
                if (!cruce && ns && camellonNs && (lx == 7 || lx == 8)) p.put(lx, lz, CAMELLON, 0);
                if (!cruce && ew && camellonEw && (lz == 7 || lz == 8)) p.put(lx, lz, CAMELLON, 1);
            }
        // salidas de vereda: se abre la banqueta (bajada de tierra) hacia ese lado
        for (int d = 0; d < 4; d++) {
            if (!salida[d]) continue;
            for (int k = 0; k < 16; k++)
                for (int w = 6; w <= 9; w++) {
                    int lx = d % 2 == 0 ? w : k, lz = d % 2 == 0 ? k : w;
                    byte c = p.at(lx, lz);
                    if (c == BANQUETA || c == GUARNICION) p.put(lx, lz, TIERRA, d % 2 == 0 ? 0 : 1);
                }
        }
        // muebles
        int x0 = cx * 16, z0 = cz * 16;
        if (!cruce) {
            boolean lado = ((cx + cz) & 1) == 0;
            if (ns) {
                if (camellonNs) {
                    p.objetos.add(new Objeto(x0 + 7, z0 + 4, Mueble.FAROL, 1));
                    p.objetos.add(new Objeto(x0 + 8, z0 + 12, Mueble.ARBOL, 0));
                } else p.objetos.add(new Objeto(x0 + (lado ? 1 : 14), z0 + 8, Mueble.FAROL, lado ? 1 : 3));
            } else {
                if (camellonEw) {
                    p.objetos.add(new Objeto(x0 + 4, z0 + 7, Mueble.FAROL, 2));
                    p.objetos.add(new Objeto(x0 + 12, z0 + 8, Mueble.ARBOL, 0));
                } else p.objetos.add(new Objeto(x0 + 8, z0 + (lado ? 1 : 14), Mueble.FAROL, lado ? 2 : 0));
            }
        } else {
            boolean hayAv = tNs == AVENIDA_V || tEw == AVENIDA_V;
            // esquina derecha de cada brazo que llega; mira hacia el tráfico que viene
            int[][] esquina = {
                    {bNs[0] - 2, bEw[0] - 2, 0}, {bNs[1] + 2, bEw[0] - 2, 1},
                    {bNs[1] + 2, bEw[1] + 2, 2}, {bNs[0] - 2, bEw[1] + 2, 3}};
            for (int d = 0; d < 4; d++) {
                if (vec[d] == NADA_V) continue;
                int ex = Math.max(0, Math.min(15, esquina[d][0])), ez = Math.max(0, Math.min(15, esquina[d][1]));
                if (grande && hayAv) p.objetos.add(new Objeto(x0 + ex, z0 + ez, Mueble.SEMAFORO, d));
                else if (vec[d] != AVENIDA_V || !hayAv) p.objetos.add(new Objeto(x0 + ex, z0 + ez, Mueble.ALTO, d));
            }
        }
        return p;
    }

    private Calles() {}
}
