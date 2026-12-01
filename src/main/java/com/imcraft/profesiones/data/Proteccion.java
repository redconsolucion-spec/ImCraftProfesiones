package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Equipo de protección (va en los espacios de Curios). Sin clases de cliente. */
public final class Proteccion {

    /** Espacios de Curios del mod (el nombre del archivo en data/imcraftprof/curios/slots). */
    public static final String CABEZA = "imc_cabeza", CARA = "imc_cara", OJOS = "imc_ojos", OIDOS = "imc_oidos",
            MANOS = "imc_manos", DELANTAL = "imc_delantal";

    /**
     * @param id          id del objeto ("guantes_cuero")
     * @param nombre      nombre en español
     * @param espacio     espacio de Curios
     * @param durabilidad usos antes de romperse (cada vez que te salva gasta 1)
     * @param protege     texto para la descripción
     * @param partes      partes del cuerpo donde se dibuja: "cabeza", "cuerpo", "brazos" (los dos), "brazo" (derecho)
     */
    public record Pieza(String id, String nombre, String espacio, int durabilidad, String protege, List<String> partes) {}

    public static final List<Pieza> PIEZAS = List.of(
            new Pieza("casco_minero", "Casco minero con lámpara", CABEZA, 250, "Golpes en la cabeza al picar y por caídas", List.of("cabeza")),
            new Pieza("gorro_cocina", "Gorro de cocina", CABEZA, 120, "Nada (higiene en la cocina)", List.of("cabeza")),
            new Pieza("careta_soldar", "Careta de soldar", CARA, 200, "Vista al soldar y forjar; chispas en la cara", List.of("cabeza")),
            new Pieza("respirador", "Respirador con filtros", CARA, 180, "Pulmones (polvo, humo, vapores) e intoxicación", List.of("cabeza")),
            new Pieza("cubrebocas", "Cubrebocas", CARA, 60, "Pulmones (polvo) y contagios al curar", List.of("cabeza")),
            new Pieza("careta_esmerilar", "Careta de esmerilar", CARA, 200, "Vista: astillas, esquirlas y salpicaduras", List.of("cabeza")),
            new Pieza("gafas_seguridad", "Gafas de seguridad", OJOS, 150, "Vista: chispas y astillas", List.of("cabeza")),
            new Pieza("gafas_soldador", "Gafas de soldador", OJOS, 150, "Vista al soldar con soplete", List.of("cabeza")),
            new Pieza("orejeras", "Orejeras", OIDOS, 200, "Oídos (explosiones y ruido)", List.of("cabeza")),
            new Pieza("guantes_cuero", "Guantes de cuero", MANOS, 180, "Manos (quemaduras) y dedos (golpes)", List.of("brazos")),
            new Pieza("guantes_latex", "Guantes de látex", MANOS, 40, "Infecciones al curar", List.of("brazos")),
            new Pieza("guantes_nitrilo", "Guantes de nitrilo", MANOS, 90, "Piel e intoxicación (gasolina, químicos)", List.of("brazos")),
            new Pieza("manopla", "Manopla de cocina", MANOS, 120, "Quemaduras en la cocina y al fundir", List.of("brazo")),
            new Pieza("dedal", "Dedal", MANOS, 300, "Dedos al coser", List.of("brazo")),
            new Pieza("mandil_cuero", "Mandil de cuero", DELANTAL, 220, "Piel (quemaduras de la fragua)", List.of("cuerpo")),
            new Pieza("delantal_cocina", "Delantal de cocina", DELANTAL, 120, "Piel (salpicaduras de aceite)", List.of("cuerpo")),
            new Pieza("bata", "Bata", DELANTAL, 120, "Contagios al curar", List.of("cuerpo", "brazos")));

    private static final Map<String, Pieza> BY_ID = new LinkedHashMap<>();

    static {
        for (Pieza p : PIEZAS) BY_ID.put(p.id(), p);
    }

    public static Pieza get(String id) {
        return BY_ID.get(id);
    }

    private Proteccion() {}
}
