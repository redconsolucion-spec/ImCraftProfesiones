package com.imcraft.profesiones.world.plano;

import com.imcraft.profesiones.world.plano.Plano.Anillo;
import com.imcraft.profesiones.world.plano.Plano.Celda;
import com.imcraft.profesiones.world.plano.Plano.Tipo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Qué edificio va en cada lote (provisional; la fase C lo afina por tipo). Java puro y siempre igual para la misma
 * semilla, así que no se guarda: el tipo de cada chunk se puede saber en cualquier momento.
 *
 * Reglas: el grupo sale del anillo y del tipo de lugar; se escoge el edificio que mejor llena el lote (al menos la
 * mitad), sin repetir al de junto; los de 32×32 o más, uno por lugar. Si nada llena el lote, se parte en lotes de un
 * chunk que dan a la calle (lo de atrás queda de patio). Las plazas llevan zócalo, plaza con kiosco o plazuela.
 *
 * Todos los .nbt del catálogo tienen el frente al norte (convención de tools/edificios2): se giran rot cuartos de
 * vuelta en sentido horario.
 */
public final class Reparto {

    /** Un .nbt: ruta dentro de structures (p. ej. "catalogo/casa01"), tamaño en bloques. */
    public record Edificio(String ruta, int ancho, int fondo, int sotano) {
        public String clave() {
            return ruta.substring(ruta.indexOf('/') + 1);
        }

        int area() {
            return ancho * fondo;
        }
    }

    /** Lo que va en un pedazo de lote (en chunks); edificio null = patio. */
    public record Pieza(int lote, Edificio edificio, int x, int z, int w, int h, int rot) {}

    private final Plano pl;
    private final List<Edificio> catalogo;
    private final Map<Long, Pieza> porChunk = new HashMap<>();
    private final Map<Integer, List<Pieza>> porLote = new HashMap<>();
    private final Map<Long, String> usados = new HashMap<>();
    private final Set<String> unicos = new HashSet<>();

    public Reparto(Plano pl, List<Edificio> catalogo) {
        this.pl = pl;
        this.catalogo = catalogo;
        for (Plano.Lote l : pl.lotes) repartir(l);
    }

    /** La pieza que cubre el chunk, o null si el chunk no es de un lote. */
    public Pieza en(int cx, int cz) {
        return porChunk.get(Plano.key(cx, cz));
    }

    public List<Pieza> de(int lote) {
        return porLote.getOrDefault(lote, List.of());
    }

    // ------------------------------------------------------------------ grupos

    static String grupo(String clave) {
        if (clave.startsWith("metro_")) return "metro";
        if (clave.startsWith("pueblo_") || clave.startsWith("campo_")) return "pueblo";
        if (clave.startsWith("esp_")) return "especial";
        if (clave.startsWith("casa") || clave.equals("ciudad_duplex") || clave.equals("departamentos") || clave.equals("vecindad"))
            return "casa";
        if (clave.startsWith("ciudad_") || Set.of("armas", "banco", "bar", "farmacia", "ferreteria", "fonda", "lavanderia", "libreria",
                "panaderia", "papeleria", "tiendita", "videoclub", "oficinas").contains(clave)) return "comercio";
        if (Set.of("policia", "bomberos", "hospital_chico", "hospital_grande", "escuela", "iglesia", "supermercado", "gasolinera",
                "bodega", "taller", "motel", "carcel", "granja", "reten").contains(clave)) return "servicio";
        return "otro";
    }

    private static boolean rural(Tipo t) {
        return t == Tipo.PUEBLO || t == Tipo.PUEBLO_LINEAL || t == Tipo.CASERIO;
    }

    /** Grupos para el anillo, con su peso (se repiten). */
    private static List<String> grupos(Tipo t, Anillo an) {
        if (an == Anillo.DISPERSA) return rural(t) ? List.of("pueblo", "pueblo", "pueblo", "casa") : List.of("casa", "casa", "casa", "pueblo");
        if (rural(t)) {
            if (an == Anillo.CENTRO) return List.of("pueblo", "pueblo", "servicio", "comercio");
            return List.of("pueblo", "pueblo", "pueblo", "pueblo", "casa", "casa", "comercio");
        }
        if (t == Tipo.METROPOLI && (an == Anillo.CENTRO || an == Anillo.COMERCIO))
            return List.of("metro", "metro", "metro", "metro", "comercio", "comercio", "servicio");
        return switch (an) {
            case CENTRO -> List.of("servicio", "servicio", "comercio", "comercio");
            case COMERCIO -> List.of("comercio", "comercio", "comercio", "comercio", "servicio", "casa");
            default -> List.of("casa", "casa", "casa", "casa", "casa", "casa", "comercio");
        };
    }

    // ------------------------------------------------------------------ reparto

    private void repartir(Plano.Lote l) {
        Plano.Asentamiento a = pl.asentamiento(l.asentamiento);
        Random r = new Random(pl.seed ^ (l.id * 0x9E3779B97F4A7C15L) ^ 0x52455041L);
        if (l.anillo == Anillo.PLAZA) {
            int n = Math.min(l.w, l.h);
            String ruta = n >= 3 ? "espacio_publico/zocalo" : n == 2 ? "espacio_publico/plaza_kiosco" : "espacio_publico/plazuela_fuente";
            Edificio e = buscar(ruta);
            poner(new Pieza(l.id, e, l.x, l.z, l.w, l.h, l.rot));
            return;
        }
        Anillo an = l.anillo;
        Edificio e = elegir(a, an, l.w, l.h, l.rot, r, vecinos(l.x, l.z, l.w, l.h));
        if (e != null) {
            poner(new Pieza(l.id, e, l.x, l.z, l.w, l.h, l.rot));
            return;
        }
        // nada lo llena: lotes de un chunk mirando a la calle; lo de atrás, patio
        for (int i = 0; i < l.w; i++)
            for (int j = 0; j < l.h; j++) {
                int x = l.x + i, z = l.z + j;
                int rot = -1;
                for (int d : new int[]{l.rot, 0, 1, 2, 3}) {
                    Plano.Info n = pl.info(x + DX[d], z + DZ[d]);
                    if (n != null && (n.celda() == Celda.CALLE || n.celda() == Celda.AVENIDA)) {
                        rot = d;
                        break;
                    }
                }
                Edificio s = rot < 0 ? null : elegir(a, an, 1, 1, rot, new Random(r.nextLong()), vecinos(x, z, 1, 1));
                poner(new Pieza(l.id, s, x, z, 1, 1, Math.max(0, rot)));
            }
    }

    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    private Set<String> vecinos(int x, int z, int w, int h) {
        Set<String> s = new HashSet<>();
        for (int i = -2; i < w + 2; i++)
            for (int j = -2; j < h + 2; j++) {
                String k = usados.get(Plano.key(x + i, z + j));
                if (k != null) s.add(k);
            }
        return s;
    }

    private Edificio elegir(Plano.Asentamiento a, Anillo an, int w, int h, int rot, Random r, Set<String> vecinos) {
        int frente = (rot % 2 == 0 ? w : h) * 16, fondo = (rot % 2 == 0 ? h : w) * 16, area = frente * fondo;
        List<String> gs = grupos(a.tipo, an);
        List<String> orden = new ArrayList<>(List.of(gs.get(r.nextInt(gs.size())), gs.get(r.nextInt(gs.size()))));
        for (String g : List.of("casa", "comercio", "servicio", "pueblo", "metro"))
            if (!g.equals("metro") || a.tipo == Tipo.METROPOLI) orden.add(g);
        for (String g : orden) {
            List<Edificio> cand = new ArrayList<>();
            int mejor = 0;
            for (Edificio e : catalogo) {
                if (!e.ruta().startsWith("catalogo/") || !grupo(e.clave()).equals(g) || e.ancho() > frente || e.fondo() > fondo) continue;
                if (e.area() >= 1024 && unicos.contains(a.id + ":" + e.clave())) continue;
                cand.add(e);
                mejor = Math.max(mejor, e.area());
            }
            if (cand.isEmpty() || mejor < area * 0.5) continue;
            final int m = mejor;
            cand.removeIf(e -> e.area() < m * 0.99);
            List<Edificio> libres = new ArrayList<>(cand);
            libres.removeIf(e -> vecinos.contains(e.clave()));
            if (libres.isEmpty()) libres = cand;
            Edificio e = libres.get(r.nextInt(libres.size()));
            if (e.area() >= 1024) unicos.add(a.id + ":" + e.clave());
            return e;
        }
        return null;
    }

    private Edificio buscar(String ruta) {
        for (Edificio e : catalogo) if (e.ruta().equals(ruta)) return e;
        return null;
    }

    private void poner(Pieza p) {
        porLote.computeIfAbsent(p.lote(), k -> new ArrayList<>()).add(p);
        for (int i = 0; i < p.w(); i++)
            for (int j = 0; j < p.h(); j++) {
                porChunk.put(Plano.key(p.x() + i, p.z() + j), p);
                if (p.edificio() != null) usados.put(Plano.key(p.x() + i, p.z() + j), p.edificio().clave());
            }
    }

    // ------------------------------------------------------------------ colocación

    /**
     * Esquina mínima (en bloques, x/z) donde queda el edificio ya girado dentro de su pieza: el frente pegado a la
     * calle y centrado a lo largo de ella. Devuelve {x, z, ancho girado, fondo girado}.
     */
    public static int[] acomodo(Pieza p) {
        Edificio e = p.edificio();
        int lw = p.w() * 16, ld = p.h() * 16, x0 = p.x() * 16, z0 = p.z() * 16;
        int rw = p.rot() % 2 == 0 ? e.ancho() : e.fondo(), rd = p.rot() % 2 == 0 ? e.fondo() : e.ancho();
        return switch (p.rot()) {
            case 0 -> new int[]{x0 + (lw - rw) / 2, z0, rw, rd};
            case 2 -> new int[]{x0 + (lw - rw) / 2, z0 + ld - rd, rw, rd};
            case 1 -> new int[]{x0 + lw - rw, z0 + (ld - rd) / 2, rw, rd};
            default -> new int[]{x0, z0 + (ld - rd) / 2, rw, rd};
        };
    }

    /** Pasa un bloque (bx, bz) del .nbt sin girar a coordenadas giradas rot cuartos en sentido horario. */
    public static int[] girar(int bx, int bz, int ancho, int fondo, int rot) {
        int x = bx, z = bz, w = ancho, d = fondo;
        for (int k = 0; k < rot; k++) {
            int nx = d - 1 - z, nz = x;
            x = nx;
            z = nz;
            int t = w;
            w = d;
            d = t;
        }
        return new int[]{x, z};
    }
}
