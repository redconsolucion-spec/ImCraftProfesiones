package com.imcraft.profesiones.world.plano;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Plano del mapa hecho por el mod (sin Lost Cities): dónde va cada pueblo, ciudad y metrópoli, sus calles, manzanas
 * y lotes, y las carreteras y caminos que los unen. Es Java puro: sale siempre igual para la misma semilla y los
 * mismos parámetros, así que no se guarda; se vuelve a calcular al abrir el mundo.
 *
 * Unidades: los asentamientos, calles y lotes van en chunks; las carreteras en bloques.
 */
public final class Plano {

    // ------------------------------------------------------------------ tipos

    public enum Tipo {
        METROPOLI("Metrópoli"), CIUDAD("Ciudad"), SUBURBIO("Ciudad"), PUEBLO("Pueblo"), PUEBLO_LINEAL("Pueblo"), CASERIO("Caserío");

        public final String etiqueta;

        Tipo(String e) {
            etiqueta = e;
        }

        /** Zona de juego: METROPOLI, CIUDAD o PUEBLO. */
        public String zona() {
            return switch (this) {
                case METROPOLI -> "METROPOLI";
                case CIUDAD, SUBURBIO -> "CIUDAD";
                default -> "PUEBLO";
            };
        }

        boolean mayor() {
            return this != CASERIO;
        }
    }

    /** Qué hay en un chunk de asentamiento. */
    public enum Celda { CALLE, AVENIDA, LOTE, PATIO, PLAZA }

    /** Anillo de la ciudad: decide qué tipo de edificio va en el lote. DISPERSA = casas sueltas fuera de la rejilla. */
    public enum Anillo { PLAZA, CENTRO, COMERCIO, MODERNAS, SENCILLAS, ORILLA, DISPERSA }

    public static final class Parametros {
        /** Centro del mapa y medio lado, en bloques. */
        public int cx, cz, half = 3000;
        public int metropolis = 1, ciudades = 2, suburbios = 1, pueblos = 3, lineales = 1, caserios = 2;
        /** Distancia mínima entre las orillas de dos asentamientos, en bloques. */
        public int separacion = 700;
        /** Distancia mínima del cerco a cualquier asentamiento, en bloques. */
        public int margen = 250;
        /** Salidas por carretera hasta el cerco (retenes). */
        public int salidas = 2;
        /** ¿Hay agua en el bloque? (null = no revisar). Se usa para no poner pueblos sobre lagos o mar. */
        public Agua agua;
        /** Parte del área de un lugar que puede ser agua. */
        public double aguaMax = 0.08;
        /** Ríos y lagos que pone el mod (terreno plano: el generador ya no hace agua). 0 = ninguno. */
        public int rios, lagos;
        /** Lugares ya decididos {tipo, cx, cz, radio} (al reabrir el mundo): no se vuelven a buscar. */
        public int[] fijos;
    }

    public interface Agua {
        boolean en(int x, int z);
    }

    /** Los lugares como {tipo, cx, cz, radio, ...} para guardarlos con el mundo. */
    public int[] fijos() {
        int[] o = new int[asentamientos.size() * 4];
        for (Asentamiento a : asentamientos) {
            int i = a.id * 4;
            o[i] = a.tipo.ordinal();
            o[i + 1] = a.cx;
            o[i + 2] = a.cz;
            o[i + 3] = a.radio;
        }
        return o;
    }

    private boolean mojado(Asentamiento a) {
        if (p.agua == null) return false;
        int rad = a.tipo == Tipo.PUEBLO_LINEAL ? (a.radio + 1) * 16 : (int) (a.radio * 16 * 1.1);
        int n = 0, w = 0;
        for (int dx = -rad; dx <= rad; dx += 32)
            for (int dz = -rad; dz <= rad; dz += 32) {
                if (dx * dx + dz * dz > rad * rad) continue;
                n++;
                if (p.agua.en(a.bloqueX() + dx, a.bloqueZ() + dz)) w++;
            }
        return n > 0 && w > p.aguaMax * n;
    }

    public static final class Asentamiento {
        public final int id;
        public final Tipo tipo;
        public String nombre;
        /** Centro en chunks. */
        public final int cx, cz;
        /** Radio de la traza en chunks. */
        public final int radio;
        /** Pueblo lineal: 0 la calle corre de oeste a este, 1 de norte a sur. */
        public int eje;
        /** Puertas: {chunkX, chunkZ, dir} con dir 0 norte, 1 este, 2 sur, 3 oeste (hacia afuera). */
        public final List<int[]> puertas = new ArrayList<>();
        /** Salidas de vereda desde la orilla: {chunkX, chunkZ, dir} (la banqueta se abre hacia ese lado). */
        public final List<int[]> salidasVereda = new ArrayList<>();
        public int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        Asentamiento(int id, Tipo tipo, int cx, int cz, int radio) {
            this.id = id;
            this.tipo = tipo;
            this.cx = cx;
            this.cz = cz;
            this.radio = radio;
        }

        /** Radio que ocupa de verdad (orilla irregular y casas sueltas), en bloques. */
        public int alcance() {
            if (tipo == Tipo.PUEBLO_LINEAL) return (radio + 2) * 16 + largoVeredas();
            return (int) ((radio * Traza.ORILLA_MAX * Traza.SUELTA + 1) * 16) + largoVeredas();
        }

        /** Hasta dónde llegan las veredas con casas sueltas, más allá de la rejilla (en bloques). */
        public int largoVeredas() {
            return Math.min(200, 40 + radio * 6);
        }

        public int bloqueX() {
            return cx * 16 + 8;
        }

        public int bloqueZ() {
            return cz * 16 + 8;
        }

        void abarca(int x, int z) {
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
        }

        public String etiqueta() {
            return tipo.etiqueta + " " + nombre;
        }
    }

    public static final class Lote {
        public final int id, asentamiento;
        /** Esquina mínima y tamaño, en chunks. */
        public final int x, z, w, h;
        /** Hacia dónde mira el frente: 0 norte, 1 este, 2 sur, 3 oeste. */
        public final int rot;
        public final Anillo anillo;

        Lote(int id, int asentamiento, int x, int z, int w, int h, int rot, Anillo anillo) {
            this.id = id;
            this.asentamiento = asentamiento;
            this.x = x;
            this.z = z;
            this.w = w;
            this.h = h;
            this.rot = rot;
            this.anillo = anillo;
        }
    }

    public static final class Camino {
        public final int id;
        /** Carretera (ancha, une las principales) o camino normal. */
        public final boolean carretera;
        /** Vereda de terracería de la orilla de un lugar (a = b = ese lugar). */
        public final boolean vereda;
        public final int ancho;
        /** Asentamientos que une; -1 si termina en el cerco (salida). */
        public final int a, b;
        /** Puntos cada ~4 bloques. */
        public final int[] xs, zs;

        Camino(int id, boolean carretera, int a, int b, List<double[]> pts) {
            this(id, carretera, false, carretera ? 11 : 6, a, b, pts);
        }

        Camino(int id, boolean carretera, boolean vereda, int ancho, int a, int b, List<double[]> pts) {
            this.id = id;
            this.carretera = carretera;
            this.vereda = vereda;
            this.ancho = ancho;
            this.a = a;
            this.b = b;
            xs = new int[pts.size()];
            zs = new int[pts.size()];
            for (int i = 0; i < pts.size(); i++) {
                xs[i] = (int) Math.round(pts.get(i)[0]);
                zs[i] = (int) Math.round(pts.get(i)[1]);
            }
        }

        public int largo() {
            double l = 0;
            for (int i = 1; i < xs.length; i++) l += Math.hypot(xs[i] - xs[i - 1], zs[i] - zs[i - 1]);
            return (int) l;
        }
    }

    /** Lo que hay en un chunk de asentamiento. */
    public record Info(int asentamiento, Celda celda, Anillo anillo, int lote) {}

    // ------------------------------------------------------------------ datos

    public final Parametros p;
    public final long seed;
    public final List<Asentamiento> asentamientos = new ArrayList<>();
    public final List<Lote> lotes = new ArrayList<>();
    public final List<Camino> caminos = new ArrayList<>();
    /** Ríos y lagos del mod (null si no hay). */
    public Aguas aguas;
    /** Veredas de terracería que salen de la orilla de cada lugar hacia las casas sueltas. */
    public final List<Camino> veredas = new ArrayList<>();
    /** Puntos del cerco donde sale una carretera: {x, z, lado} en bloques (lado 0 norte, 1 este, 2 sur, 3 oeste). */
    public final List<int[]> salidas = new ArrayList<>();
    /** Avisos del cálculo (lo que no se pudo cumplir). */
    public final List<String> avisos = new ArrayList<>();
    private final Map<Long, Info> celdas = new HashMap<>();
    private final Map<Long, List<Camino>> caminosPorChunk = new HashMap<>();
    private final Map<Long, List<Camino>> veredasPorChunk = new HashMap<>();

    public static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    public Info info(int chunkX, int chunkZ) {
        return celdas.get(key(chunkX, chunkZ));
    }

    public Asentamiento asentamiento(int id) {
        return id >= 0 && id < asentamientos.size() ? asentamientos.get(id) : null;
    }

    public Lote lote(int id) {
        return id >= 0 && id < lotes.size() ? lotes.get(id) : null;
    }

    /** Caminos que pasan por este chunk (para pintarlos). */
    public List<Camino> caminosEn(int chunkX, int chunkZ) {
        return caminosPorChunk.getOrDefault(key(chunkX, chunkZ), List.of());
    }

    /** Veredas que pasan por este chunk. */
    public List<Camino> veredasEn(int chunkX, int chunkZ) {
        return veredasPorChunk.getOrDefault(key(chunkX, chunkZ), List.of());
    }

    /** ¿El bloque está sobre un camino o carretera (fuera de los asentamientos)? */
    public boolean enCamino(int x, int z) {
        for (Camino c : caminosEn(x >> 4, z >> 4)) if (distancia(c, x, z) <= c.ancho / 2.0) return true;
        return false;
    }

    /** Distancia del bloque al eje del camino. */
    public static double distancia(Camino c, double x, double z) {
        double best = Double.MAX_VALUE;
        for (int i = 1; i < c.xs.length; i++) best = Math.min(best, segDist(x, z, c.xs[i - 1], c.zs[i - 1], c.xs[i], c.zs[i]));
        return best;
    }

    static double segDist(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az, l = dx * dx + dz * dz;
        double t = l == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / l));
        return Math.hypot(px - ax - t * dx, pz - az - t * dz);
    }

    /** Asentamiento más cercano al bloque cuya traza lo cubre (por su rectángulo), o null. */
    public Asentamiento en(int x, int z) {
        Info i = info(x >> 4, z >> 4);
        return i == null ? null : asentamiento(i.asentamiento());
    }

    // ------------------------------------------------------------------ cálculo

    private final Random r;
    /** Aparte, para que al reabrir con los lugares fijos las carreteras salgan iguales. */
    private final Random ru;

    private Plano(long seed, Parametros p) {
        this.seed = seed;
        this.p = p;
        this.r = new Random(seed ^ 0x504C414EL);
        this.ru = new Random(seed ^ 0x55424943L);
    }

    public static Plano generar(long seed, Parametros p) {
        Plano pl = new Plano(seed, p);
        pl.ubicar();
        int[][] aristas = pl.red();
        pl.orientarLineales(aristas);
        if (p.rios + p.lagos > 0) pl.aguas = new Aguas(pl, Math.max(0, p.rios), Math.max(0, p.lagos));
        List<Traza> trazas = new ArrayList<>();
        for (Asentamiento a : pl.asentamientos) {
            Traza t = new Traza(pl, a, new Random(seed ^ (a.id * 0x9E3779B97F4A7C15L)));
            t.hacer();
            trazas.add(t);
        }
        pl.trazarCaminos(aristas);
        indexar(pl.caminos, pl.caminosPorChunk);
        // la orilla difuminada va después de las carreteras: sus casas se acomodan junto a ellas y sus veredas no las pisan
        for (Traza t : trazas) t.difusa();
        indexar(pl.veredas, pl.veredasPorChunk);
        return pl;
    }

    // ---------- 1. dónde va cada asentamiento

    private int radioDe(Tipo t) {
        return switch (t) {
            case METROPOLI -> 24 + ru.nextInt(5);
            case CIUDAD -> 11 + ru.nextInt(4);
            case SUBURBIO -> 11 + ru.nextInt(3);
            case PUEBLO -> 5 + ru.nextInt(3);
            case PUEBLO_LINEAL -> 12 + ru.nextInt(5);
            case CASERIO -> 4;
        };
    }

    private int mojados;

    private void ubicar() {
        List<Tipo> orden = new ArrayList<>();
        for (int i = 0; i < p.metropolis; i++) orden.add(Tipo.METROPOLI);
        for (int i = 0; i < p.ciudades; i++) orden.add(Tipo.CIUDAD);
        for (int i = 0; i < p.suburbios; i++) orden.add(Tipo.SUBURBIO);
        for (int i = 0; i < p.lineales; i++) orden.add(Tipo.PUEBLO_LINEAL);
        for (int i = 0; i < p.pueblos; i++) orden.add(Tipo.PUEBLO);
        for (int i = 0; i < p.caserios; i++) orden.add(Tipo.CASERIO);
        Nombres nombres = new Nombres(seed);
        if (p.fijos != null) {
            for (int i = 0; i + 3 < p.fijos.length; i += 4) {
                Tipo t = Tipo.values()[Math.max(0, Math.min(Tipo.values().length - 1, p.fijos[i]))];
                Asentamiento a = new Asentamiento(asentamientos.size(), t, p.fijos[i + 1], p.fijos[i + 2], p.fijos[i + 3]);
                a.nombre = nombres.nuevo(t);
                asentamientos.add(a);
            }
            return;
        }
        int sep = p.separacion;
        for (Tipo t : orden) {
            int radio = radioDe(t);
            Asentamiento puesto = null;
            // si no cabe con la separación pedida, se va bajando poco a poco
            for (int ronda = 0; ronda < 6 && puesto == null; ronda++) {
                int s = (int) (sep * (1 - 0.15 * ronda));
                for (int intento = 0; intento < 400 && puesto == null; intento++) {
                    Asentamiento a = new Asentamiento(asentamientos.size(), t, 0, 0, radio);
                    int lim = p.half - p.margen - a.alcance();
                    if (lim <= 0) break;
                    int bx = p.cx - lim + ru.nextInt(2 * lim + 1), bz = p.cz - lim + ru.nextInt(2 * lim + 1);
                    // la metrópoli lejos del centro (donde se aparece): como Louisville, hay que viajar a ella
                    if (t == Tipo.METROPOLI && Math.max(Math.abs(bx - p.cx), Math.abs(bz - p.cz)) < lim * 0.5) continue;
                    Asentamiento cand = new Asentamiento(a.id, t, bx >> 4, bz >> 4, radio);
                    boolean ok = true;
                    for (Asentamiento o : asentamientos)
                        if (Math.hypot(o.bloqueX() - cand.bloqueX(), o.bloqueZ() - cand.bloqueZ()) < o.alcance() + cand.alcance() + s) {
                            ok = false;
                            break;
                        }
                    if (ok && mojado(cand)) {
                        mojados++;
                        ok = false;
                    }
                    if (ok) puesto = cand;
                }
                if (puesto == null && ronda == 5) avisos.add("No cupo un " + t + " ni con la separación reducida");
                else if (puesto != null && ronda > 0) avisos.add(t + " con separación reducida a " + s);
            }
            if (puesto == null) continue;
            puesto.nombre = nombres.nuevo(t);
            asentamientos.add(puesto);
        }
        if (mojados > 0) avisos.add(mojados + " lugares descartados por agua");
    }

    // ---------- 2. qué asentamientos se unen (más de una ruta)

    private double dist(Asentamiento a, Asentamiento b) {
        return Math.hypot(a.bloqueX() - b.bloqueX(), a.bloqueZ() - b.bloqueZ());
    }

    /** Aristas {a, b, carretera(1/0)}: árbol mínimo (carreteras) + vecinos relativos (caminos) + al menos 2 por lugar. */
    private int[][] red() {
        int n = asentamientos.size();
        boolean[][] e = new boolean[n][n];
        boolean[][] mst = new boolean[n][n];
        // árbol de expansión mínima (Prim) entre los mayores; los caseríos se cuelgan después
        List<Integer> mayores = new ArrayList<>();
        for (Asentamiento a : asentamientos) if (a.tipo.mayor()) mayores.add(a.id);
        if (!mayores.isEmpty()) {
            List<Integer> dentro = new ArrayList<>(List.of(mayores.get(0)));
            while (dentro.size() < mayores.size()) {
                int ba = -1, bb = -1;
                double bd = Double.MAX_VALUE;
                for (int i : dentro)
                    for (int j : mayores) {
                        if (dentro.contains(j)) continue;
                        double d = dist(asentamientos.get(i), asentamientos.get(j));
                        if (d < bd) {
                            bd = d;
                            ba = i;
                            bb = j;
                        }
                    }
                dentro.add(bb);
                e[ba][bb] = e[bb][ba] = mst[ba][bb] = mst[bb][ba] = true;
            }
        }
        // grafo de vecindad relativa: une a los que no tienen a nadie "entre" ellos (da rutas alternas sin cruces raros)
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++) {
                double dij = dist(asentamientos.get(i), asentamientos.get(j));
                boolean libre = true;
                for (int k = 0; k < n && libre; k++)
                    if (k != i && k != j && Math.max(dist(asentamientos.get(i), asentamientos.get(k)), dist(asentamientos.get(j), asentamientos.get(k))) < dij)
                        libre = false;
                if (libre) e[i][j] = e[j][i] = true;
            }
        // cada lugar mayor con al menos 2 conexiones; el caserío con al menos 1
        for (int i = 0; i < n; i++) {
            int quiere = asentamientos.get(i).tipo.mayor() ? 2 : 1;
            List<Integer> cerca = new ArrayList<>();
            for (int j = 0; j < n; j++) if (j != i) cerca.add(j);
            final int fi = i;
            cerca.sort((x, y) -> Double.compare(dist(asentamientos.get(fi), asentamientos.get(x)), dist(asentamientos.get(fi), asentamientos.get(y))));
            for (int j : cerca) {
                if (grado(e, i) >= quiere) break;
                if (!e[i][j] && !atraviesa(asentamientos.get(i), asentamientos.get(j))) e[i][j] = e[j][i] = true;
            }
        }
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                if (e[i][j]) out.add(new int[]{i, j, mst[i][j] ? 1 : 0});
        return out.toArray(new int[0][]);
    }

    private static int[] componentes(boolean[][] e) {
        int n = e.length;
        int[] c = new int[n];
        java.util.Arrays.fill(c, -1);
        int k = 0;
        for (int i = 0; i < n; i++) {
            if (c[i] >= 0) continue;
            java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>(List.of(i));
            while (!q.isEmpty()) {
                int v = q.poll();
                if (c[v] >= 0) continue;
                c[v] = k;
                for (int j = 0; j < n; j++) if (e[v][j] && c[j] < 0) q.add(j);
            }
            k++;
        }
        return c;
    }

    private static int grado(boolean[][] e, int i) {
        int g = 0;
        for (boolean b : e[i]) if (b) g++;
        return g;
    }

    /** ¿La recta entre a y b pasa encima de otro asentamiento? */
    private boolean atraviesa(Asentamiento a, Asentamiento b) {
        for (Asentamiento o : asentamientos)
            if (o != a && o != b && segDist(o.bloqueX(), o.bloqueZ(), a.bloqueX(), a.bloqueZ(), b.bloqueX(), b.bloqueZ()) < o.alcance() + 48)
                return true;
        return false;
    }

    /** El pueblo lineal se estira en la dirección de sus conexiones (la carretera lo cruza de punta a punta). */
    private void orientarLineales(int[][] aristas) {
        for (Asentamiento a : asentamientos) {
            if (a.tipo != Tipo.PUEBLO_LINEAL) continue;
            double sx = 0, sz = 0;
            for (int[] e : aristas) {
                int o = e[0] == a.id ? e[1] : e[1] == a.id ? e[0] : -1;
                if (o < 0) continue;
                Asentamiento b = asentamientos.get(o);
                double dx = b.bloqueX() - a.bloqueX(), dz = b.bloqueZ() - a.bloqueZ(), l = Math.hypot(dx, dz);
                // dirección sin sentido (ida y vuelta pesan igual): se suman los cuadrados
                sx += dx * dx / l;
                sz += dz * dz / l;
            }
            a.eje = sx >= sz ? 0 : 1;
        }
    }

    // ---------- 3. lo llena Traza (calles, manzanas y lotes)

    void celda(Asentamiento a, int x, int z, Celda c, Anillo an, int lote) {
        celdas.put(key(x, z), new Info(a.id, c, an, lote));
        a.abarca(x, z);
    }

    /** ¿Hay agua en el bloque? (ríos y lagos del mod, o la prueba del generador si se dio) */
    public boolean agua(int x, int z) {
        return (aguas != null && aguas.en(x, z)) || (p.agua != null && p.agua.en(x, z));
    }

    void quitar(int x, int z) {
        celdas.remove(key(x, z));
    }

    Info celdaEn(int x, int z) {
        return celdas.get(key(x, z));
    }

    /** ¿Pasa una carretera o camino (con su orilla) por el chunk? */
    boolean chunkConCamino(int x, int z) {
        for (Camino c : caminosEn(x, z)) {
            double d = distanciaRect(c, x * 16, z * 16, x * 16 + 15, z * 16 + 15);
            if (d <= c.ancho / 2.0 + 2) return true;
        }
        return false;
    }

    /** Distancia mínima del eje del camino al rectángulo de bloques. */
    static double distanciaRect(Camino c, int x0, int z0, int x1, int z1) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i < c.xs.length; i++) {
            double dx = Math.max(0, Math.max(x0 - c.xs[i], c.xs[i] - x1)), dz = Math.max(0, Math.max(z0 - c.zs[i], c.zs[i] - z1));
            best = Math.min(best, Math.hypot(dx, dz));
        }
        return best;
    }

    Camino nuevaVereda(Asentamiento a, List<double[]> pts) {
        Camino c = new Camino(veredas.size(), false, true, 4, a.id, a.id, pts);
        veredas.add(c);
        return c;
    }


    Lote nuevoLote(Asentamiento a, int x, int z, int w, int h, int rot, Anillo an) {
        Lote l = new Lote(lotes.size(), a.id, x, z, w, h, rot, an);
        lotes.add(l);
        for (int i = 0; i < w; i++)
            for (int j = 0; j < h; j++) celda(a, x + i, z + j, Celda.LOTE, an, l.id);
        return l;
    }

    // ---------- 4. carreteras y caminos con curvas

    private static final int[][] DIR = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    /** Puerta de 'a' que mejor mira hacia el punto (x, z) en bloques. */
    private int[] puertaHacia(Asentamiento a, double x, double z) {
        int[] best = null;
        double bs = -1e9;
        for (int[] g : a.puertas) {
            double gx = g[0] * 16 + 8, gz = g[1] * 16 + 8;
            double dx = x - gx, dz = z - gz, l = Math.max(1, Math.hypot(dx, dz));
            double s = (dx * DIR[g[2]][0] + dz * DIR[g[2]][1]) / l - l / 20000.0;
            if (s > bs) {
                bs = s;
                best = g;
            }
        }
        return best;
    }

    /** Puertas de 'a' ordenadas de la que mejor mira hacia (x, z) a la peor. */
    private List<int[]> puertasHacia(Asentamiento a, double x, double z) {
        List<int[]> l = new ArrayList<>(a.puertas);
        l.sort((g1, g2) -> Double.compare(puntaje(g2, x, z), puntaje(g1, x, z)));
        return l;
    }

    private static double puntaje(int[] g, double x, double z) {
        double gx = g[0] * 16 + 8, gz = g[1] * 16 + 8;
        double dx = x - gx, dz = z - gz, l = Math.max(1, Math.hypot(dx, dz));
        return (dx * DIR[g[2]][0] + dz * DIR[g[2]][1]) / l - l / 20000.0;
    }

    /** Une a y b probando las mejores combinaciones de puertas; null si ninguna da una ruta limpia. */
    private Camino unir(Asentamiento a, Asentamiento b, boolean carretera) {
        List<int[]> pa = puertasHacia(a, b.bloqueX(), b.bloqueZ()), pb = puertasHacia(b, a.bloqueX(), a.bloqueZ());
        for (int k = 0; k < Math.min(4, pa.size() * pb.size()); k++) {
            int[] ga = pa.get(Math.min(k % 2 == 0 ? k / 2 : k / 2 + 1, pa.size() - 1));
            int[] gb = pb.get(Math.min(k % 2 == 0 ? k / 2 : k / 2, pb.size() - 1));
            List<double[]> pts = ruta(ga, gb, carretera, a, b);
            if (pts != null) return new Camino(caminos.size(), carretera, a.id, b.id, pts);
        }
        return null;
    }

    private void trazarCaminos(int[][] aristas) {
        int n = asentamientos.size();
        boolean[][] hecho = new boolean[n][n];
        // primero las carreteras (más largas y rectas), luego los caminos
        List<int[]> orden = new ArrayList<>(List.of(aristas));
        orden.sort((x, y) -> y[2] - x[2]);
        for (int[] e : orden) {
            Asentamiento a = asentamientos.get(e[0]), b = asentamientos.get(e[1]);
            Camino c = unir(a, b, e[2] == 1);
            if (c == null) {
                avisos.add("Sin camino limpio entre " + a.nombre + " y " + b.nombre + "; se busca otro");
                continue;
            }
            caminos.add(c);
            hecho[a.id][b.id] = hecho[b.id][a.id] = true;
        }
        // reparar: todo conectado, y cada lugar mayor con al menos 2 caminos (prueba con los siguientes más cercanos)
        for (int vuelta = 0; vuelta < 3; vuelta++) {
            int[] comp = componentes(hecho);
            for (int i = 0; i < n; i++) {
                Asentamiento a = asentamientos.get(i);
                int quiere = a.tipo.mayor() ? 2 : 1;
                boolean suelto = false;
                for (int j = 0; j < n; j++) if (comp[j] != comp[i]) suelto = true;
                int g = 0;
                for (boolean h : hecho[i]) if (h) g++;
                if (g >= quiere && !suelto) continue;
                List<Integer> cerca = new ArrayList<>();
                for (int j = 0; j < n; j++) if (j != i && !hecho[i][j]) cerca.add(j);
                final int fi = i;
                final int[] fc = comp;
                // primero los de otra componente, luego por distancia
                cerca.sort((x, y) -> {
                    int cx = fc[x] != fc[fi] ? 0 : 1, cy = fc[y] != fc[fi] ? 0 : 1;
                    if (cx != cy) return cx - cy;
                    return Double.compare(dist(asentamientos.get(fi), asentamientos.get(x)), dist(asentamientos.get(fi), asentamientos.get(y)));
                });
                for (int j : cerca.subList(0, Math.min(5, cerca.size()))) {
                    boolean otra = comp[j] != comp[i];
                    if (g >= quiere && !otra) break;
                    Asentamiento b = asentamientos.get(j);
                    Camino c = unir(a, b, otra && a.tipo.mayor() && b.tipo.mayor());
                    if (c == null) continue;
                    caminos.add(c);
                    hecho[i][j] = hecho[j][i] = true;
                    g++;
                    if (otra) {
                        comp = componentes(hecho);
                        break;
                    }
                }
            }
        }
        int[] comp = componentes(hecho);
        for (int i = 1; i < n; i++)
            if (comp[i] != comp[0]) avisos.add("ATENCIÓN: " + asentamientos.get(i).nombre + " quedó sin conexión");
        for (int i = 0; i < n; i++) {
            int g = 0;
            for (boolean h : hecho[i]) if (h) g++;
            if (asentamientos.get(i).tipo.mayor() && g < 2) avisos.add(asentamientos.get(i).nombre + " con una sola conexión");
        }
        // salidas: carreteras hasta el cerco por lados distintos, desde el lugar mayor más cercano a ese lado
        List<Integer> lados = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(lados, r);
        for (int k = 0; k < Math.min(p.salidas, 4); k++) {
            int lado = lados.get(k);
            Asentamiento best = null;
            double bd = Double.MAX_VALUE;
            for (Asentamiento a : asentamientos) {
                if (!a.tipo.mayor()) continue;
                double d = switch (lado) {
                    case 0 -> a.bloqueZ() - (p.cz - p.half);
                    case 1 -> p.cx + p.half - a.bloqueX();
                    case 2 -> p.cz + p.half - a.bloqueZ();
                    default -> a.bloqueX() - (p.cx - p.half);
                };
                if (d < bd) {
                    bd = d;
                    best = a;
                }
            }
            if (best == null) continue;
            int[] g = null;
            for (int[] q : best.puertas) if (q[2] == lado) g = q;
            if (g == null) g = puertaHacia(best, best.bloqueX() + DIR[lado][0] * 10000, best.bloqueZ() + DIR[lado][1] * 10000);
            double gx = g[0] * 16 + 8, gz = g[1] * 16 + 8;
            // punto del cerco frente a la puerta, con algo de corrimiento para que la curva no sea recta
            double fx = lado == 1 ? p.cx + p.half : lado == 3 ? p.cx - p.half : gx + (r.nextDouble() - 0.5) * 300;
            double fz = lado == 0 ? p.cz - p.half : lado == 2 ? p.cz + p.half : gz + (r.nextDouble() - 0.5) * 300;
            fx = Math.max(p.cx - p.half + 64, Math.min(p.cx + p.half - 64, fx));
            fz = Math.max(p.cz - p.half + 64, Math.min(p.cz + p.half - 64, fz));
            if (lado == 1) fx = p.cx + p.half;
            if (lado == 3) fx = p.cx - p.half;
            if (lado == 0) fz = p.cz - p.half;
            if (lado == 2) fz = p.cz + p.half;
            int[] gf = {((int) fx) >> 4, ((int) fz) >> 4, (lado + 2) % 4};
            List<double[]> pts = ruta(g, gf, true, best, null);
            if (pts == null) continue;
            caminos.add(new Camino(caminos.size(), true, best.id, -1, pts));
            salidas.add(new int[]{(int) fx, (int) fz, lado});
        }
    }

    /**
     * Ruta curva entre dos puertas: sale recto de cada puerta y en medio serpentea (desplazamiento de puntos
     * medios + suavizado). Se reintenta si pasa encima de otro asentamiento o se sale del cerco.
     */
    private List<double[]> ruta(int[] ga, int[] gb, boolean carretera, Asentamiento a, Asentamiento b) {
        double ax = ga[0] * 16 + 8, az = ga[1] * 16 + 8, bx = gb[0] * 16 + 8, bz = gb[1] * 16 + 8;
        int lead = 40;
        double[] la = {ax + DIR[ga[2]][0] * lead, az + DIR[ga[2]][1] * lead};
        double[] lb = {bx + DIR[gb[2]][0] * lead, bz + DIR[gb[2]][1] * lead};
        for (int intento = 0; intento < 24; intento++) {
            double amp = (carretera ? 0.10 : 0.18) * (intento < 12 ? 1 : 1.8);
            List<double[]> medio = new ArrayList<>();
            medio.add(la);
            // desvío a un lado para esquivar: en los reintentos se prueba un punto intermedio movido
            if (intento >= 6) {
                double mx = (la[0] + lb[0]) / 2, mz = (la[1] + lb[1]) / 2;
                double nx = -(lb[1] - la[1]), nz = lb[0] - la[0], nl = Math.max(1, Math.hypot(nx, nz));
                double off = (intento % 2 == 0 ? 1 : -1) * (150 + 60 * (intento - 6));
                medio.add(new double[]{mx + nx / nl * off, mz + nz / nl * off});
            }
            medio.add(lb);
            List<double[]> curva = new ArrayList<>();
            curva.add(medio.get(0));
            for (int i = 1; i < medio.size(); i++) {
                List<double[]> tramo = desplazar(medio.get(i - 1), medio.get(i), amp, 5);
                curva.addAll(tramo.subList(1, tramo.size()));
            }
            curva = chaikin(curva, 3);
            List<double[]> pts = new ArrayList<>();
            pts.add(new double[]{ax, az});
            pts.addAll(curva);
            pts.add(new double[]{bx, bz});
            pts = remuestrear(pts, 4);
            if (limpia(pts, a, b, ga, gb)) return pts;
        }
        return null;
    }

    private List<double[]> desplazar(double[] a, double[] b, double amp, int niveles) {
        return desplazar(a, b, amp, niveles, r);
    }

    static List<double[]> desplazar(double[] a, double[] b, double amp, int niveles, Random r) {
        List<double[]> pts = new ArrayList<>(List.of(a, b));
        double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
        double m = amp * len;
        for (int nv = 0; nv < niveles; nv++) {
            List<double[]> nuevos = new ArrayList<>();
            for (int i = 0; i + 1 < pts.size(); i++) {
                double[] p0 = pts.get(i), p1 = pts.get(i + 1);
                double dx = p1[0] - p0[0], dz = p1[1] - p0[1], l = Math.max(1, Math.hypot(dx, dz));
                double off = (r.nextDouble() * 2 - 1) * m;
                nuevos.add(p0);
                nuevos.add(new double[]{(p0[0] + p1[0]) / 2 - dz / l * off, (p0[1] + p1[1]) / 2 + dx / l * off});
            }
            nuevos.add(pts.get(pts.size() - 1));
            pts = nuevos;
            m *= 0.5;
        }
        return pts;
    }

    static List<double[]> chaikin(List<double[]> pts, int veces) {
        for (int v = 0; v < veces; v++) {
            List<double[]> o = new ArrayList<>();
            o.add(pts.get(0));
            for (int i = 0; i + 1 < pts.size(); i++) {
                double[] a = pts.get(i), b = pts.get(i + 1);
                o.add(new double[]{0.75 * a[0] + 0.25 * b[0], 0.75 * a[1] + 0.25 * b[1]});
                o.add(new double[]{0.25 * a[0] + 0.75 * b[0], 0.25 * a[1] + 0.75 * b[1]});
            }
            o.add(pts.get(pts.size() - 1));
            pts = o;
        }
        return pts;
    }

    static List<double[]> remuestrear(List<double[]> pts, double paso) {
        List<double[]> o = new ArrayList<>();
        o.add(pts.get(0));
        double resto = 0;
        for (int i = 1; i < pts.size(); i++) {
            double[] a = pts.get(i - 1), b = pts.get(i);
            double l = Math.hypot(b[0] - a[0], b[1] - a[1]);
            double t = paso - resto;
            while (t <= l) {
                o.add(new double[]{a[0] + (b[0] - a[0]) * t / l, a[1] + (b[1] - a[1]) * t / l});
                t += paso;
            }
            resto = l - (t - paso);
        }
        o.add(pts.get(pts.size() - 1));
        return o;
    }

    /** Sin pisar otros asentamientos ni su propia traza (salvo junto a su puerta) y dentro del cerco. */
    private boolean limpia(List<double[]> pts, Asentamiento a, Asentamiento b, int[] ga, int[] gb) {
        int lim = p.half - 40;
        // sin puentes larguísimos: si cruza más de MAX_PUENTE bloques de agua seguidos (lago o mar), se busca otra ruta
        if (p.agua != null || aguas != null) {
            int seguidos = 0;
            for (int i = 0; i < pts.size(); i += 2) {
                double[] q = pts.get(i);
                seguidos = agua((int) q[0], (int) q[1]) ? seguidos + 8 : 0;
                if (seguidos > Caminos.MAX_PUENTE) return false;
            }
        }
        for (double[] q : pts) {
            boolean salida = b == null;
            if (!salida && (Math.abs(q[0] - p.cx) > lim || Math.abs(q[1] - p.cz) > lim)) return false;
            if (salida && (Math.abs(q[0] - p.cx) > p.half + 1 || Math.abs(q[1] - p.cz) > p.half + 1)) return false;
            for (Asentamiento o : asentamientos) {
                double d = Math.hypot(q[0] - o.bloqueX(), q[1] - o.bloqueZ());
                if (o == a || o == b) {
                    int[] g = o == a ? ga : gb;
                    double dg = Math.hypot(q[0] - (g[0] * 16 + 8), q[1] - (g[1] * 16 + 8));
                    // pegado a su puerta sí; en otro lado, no puede pisar chunks de su traza
                    if (dg > 56) {
                        Info i = celdaEn(((int) Math.floor(q[0])) >> 4, ((int) Math.floor(q[1])) >> 4);
                        if (i != null && i.asentamiento() == o.id) return false;
                        if (d < o.radio * 16 * 0.85) return false;
                    }
                } else if (d < o.alcance() + 24) return false;
            }
        }
        return true;
    }

    private static void indexar(List<Camino> lista, Map<Long, List<Camino>> porChunk) {
        for (Camino c : lista) {
            int m = c.ancho / 2 + 1;
            for (int i = 0; i < c.xs.length; i++)
                for (int dx = -m; dx <= m; dx += m)
                    for (int dz = -m; dz <= m; dz += m) {
                        long k = key((c.xs[i] + dx) >> 4, (c.zs[i] + dz) >> 4);
                        List<Camino> l = porChunk.computeIfAbsent(k, x -> new ArrayList<>());
                        if (l.isEmpty() || l.get(l.size() - 1) != c) if (!l.contains(c)) l.add(c);
                    }
        }
    }
}
