package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Refuerzos de autos (estilo Project Zomboid). Cada auto tiene 4 lugares: ventanas, costados, defensa y extra.
 * Niveles: 1 madera (carpintero), 2 lámina (soldadura), 3 acero (soldadura).
 */
public final class Refuerzos {

    /**
     * @param lugar    ventanas, costados, defensa o extra
     * @param vida     golpes que aguanta
     * @param mult     defensa: multiplica el daño al atropellar; extra: daño por contacto
     * @param receta   texto para el tooltip
     */
    public record Pieza(String id, String nombre, String lugar, int nivel, int vida, float mult, String receta) {}

    public static final Map<String, Pieza> PIEZAS = new LinkedHashMap<>();

    private static void p(String id, String nombre, String lugar, int nivel, int vida, float mult, String receta) {
        PIEZAS.put(id, new Pieza(id, nombre, lugar, nivel, vida, mult, receta));
    }

    static {
        p("ventanas_madera", "Tablones para ventanas", "ventanas", 1, 30, 0, "6 tablones + 4 palos + 24 clavos");
        p("costados_madera", "Tablones para costados", "costados", 1, 40, 0, "8 tablones + 4 palos + 32 clavos");
        p("defensa_vigas", "Defensa de vigas", "defensa", 1, 40, 1.3F, "3 troncos + 2 tablones + 12 clavos + 6 hilos");
        p("estacas", "Estacas afiladas", "extra", 1, 30, 2F, "12 palos + 2 tablones + 16 clavos + 4 hilos");
        p("ventanas_lamina", "Lámina con mirilla para ventanas", "ventanas", 2, 60, 0, "4 placas + 2 varillas + 24 remaches");
        p("costados_lamina", "Lámina para costados", "costados", 2, 80, 0, "8 placas + 48 remaches");
        p("defensa_lamina", "Defensa de lámina en V", "defensa", 2, 80, 1.5F, "6 placas + 4 varillas + 36 remaches");
        p("varillas_oxidadas", "Varillas oxidadas", "extra", 2, 50, 3F, "8 varillas + 2 placas + 12 remaches");
        p("reja_ventanas", "Reja soldada para ventanas", "ventanas", 3, 100, 0, "12 varillas + 2 tubos + 8 electrodos (acero)");
        p("placas_acero", "Placas de acero con remaches", "costados", 3, 150, 0, "8 placas + 32 remaches + 4 electrodos (acero)");
        p("defensa_tubo", "Defensa de tubo de acero", "defensa", 3, 150, 1.8F, "4 tubos + 2 placas + 8 remaches + 8 electrodos (acero)");
        p("puas_acero", "Púas de acero", "extra", 3, 80, 5F, "12 púas + 2 placas + 6 electrodos (acero)");
        p("pala_v", "Pala en V (minibús)", "defensa", 3, 200, 1.6F, "10 placas + 4 tubos + 16 remaches + 16 electrodos (acero)");
    }

    public static final List<String> LUGARES = List.of("ventanas", "costados", "defensa", "extra");
    public static final Map<String, String> NOMBRE_LUGAR = Map.of("ventanas", "Ventanas", "costados", "Costados",
            "defensa", "Defensa", "extra", "Púas o estacas");

    /** Qué lugares tiene cada vehículo (id sin "vehicle_restored:"). */
    private static final Set<String> TODO = Set.of("ventanas", "costados", "defensa", "extra");
    private static final Set<String> FRENTE = Set.of("defensa", "extra");
    public static final Map<String, Set<String>> VEHICULOS = Map.ofEntries(
            Map.entry("sports_car", Set.of("costados", "defensa", "extra")), Map.entry("off_roader", TODO), Map.entry("smart_car", TODO), Map.entry("mini_bus", TODO),
            Map.entry("tractor", FRENTE), Map.entry("dune_buggy", FRENTE), Map.entry("atv", FRENTE), Map.entry("quad_bike", FRENTE),
            Map.entry("golf_cart", FRENTE));

    /** Vida del vidrio original de las ventanas (sin refuerzo). */
    public static final int VIDRIO = 6;

    /** Chasis por vehículo: id del objeto → vehículo. */
    public static final Map<String, String> CHASIS = Map.of("chasis_compacto", "smart_car", "chasis_deportivo", "sports_car",
            "chasis_todoterreno", "off_roader", "chasis_minibus", "mini_bus");

    public static String nivel(int n) {
        return switch (n) {
            case 1 -> "madera";
            case 2 -> "lámina";
            default -> "acero";
        };
    }

    private Refuerzos() {}
}
