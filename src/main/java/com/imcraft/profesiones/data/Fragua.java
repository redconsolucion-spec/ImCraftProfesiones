package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Datos de la fragua: materiales que se funden, metales, moldes y calidad. Sin clases de cliente. */
public final class Fragua {

    /** Capacidad del crisol (100 = un lingote). */
    public static final int CAPACIDAD = 1600;
    public static final int TEMP_AMBIENTE = 20;
    public static final int TEMP_MAX = 1600, TEMP_MAX_CRISOL = 1900;

    /** Un metal: nombre, temperatura de fusión y color (para la pieza y el crisol). */
    public record Metal(String id, String nombre, int fusion, int color) {}

    public static final Map<String, Metal> METALES = new LinkedHashMap<>();

    static {
        for (Metal m : List.of(
                new Metal("hierro", "Hierro", 1200, 0xD8D8D8),
                new Metal("acero", "Acero", 1400, 0xA8B4C0),
                new Metal("oro", "Oro", 1000, 0xF2C94C),
                new Metal("cobre", "Cobre", 1050, 0xD9834F),
                new Metal("netherita", "Netherita", 1800, 0x4A3F44))) METALES.put(m.id(), m);
    }

    /** Lo que se funde: objeto -> metal, cantidad (100 = lingote) y escoria que deja (puntos de suciedad). */
    public record Material(String metal, int cantidad, float escoria) {}

    public static final Map<String, Material> MATERIALES = new LinkedHashMap<>();

    private static void mat(String item, String metal, int cant, float escoria) {
        MATERIALES.put(item, new Material(metal, cant, escoria));
    }

    static {
        mat("minecraft:raw_iron", "hierro", 100, 3.0F);
        mat("minecraft:raw_iron_block", "hierro", 900, 27F);
        mat("minecraft:iron_ingot", "hierro", 100, 0.5F);
        mat("minecraft:iron_nugget", "hierro", 11, 0.1F);
        mat("minecraft:iron_block", "hierro", 900, 4.5F);
        mat("minecraft:iron_bars", "hierro", 4, 0.1F);
        mat("minecraft:chain", "hierro", 11, 0.2F);
        mat("imcraftprof:chatarra", "hierro", 25, 1.5F);
        // 5.8: latas (vacías o ya abiertas) se refunden
        mat("imcraftprof:lata_vacia", "hierro", 6, 0.2F);
        mat("imcraftprof:lata_abierta", "hierro", 5, 0.4F);
        mat("imcraftprof:alambre_cobre", "cobre", 11, 0.2F);
        mat("mcore:steel_ingot", "acero", 100, 0.5F);
        mat("mcore:steel_nugget", "acero", 11, 0.1F);
        mat("mcore:steel_scrap", "acero", 50, 1.5F);
        mat("minecraft:raw_gold", "oro", 100, 2.5F);
        mat("minecraft:gold_ingot", "oro", 100, 0.4F);
        mat("minecraft:gold_nugget", "oro", 11, 0.1F);
        mat("minecraft:raw_copper", "cobre", 100, 2.5F);
        mat("minecraft:copper_ingot", "cobre", 100, 0.4F);
        mat("minecraft:netherite_scrap", "netherita", 25, 1.0F);
        mat("minecraft:netherite_ingot", "netherita", 100, 0.5F);
        // Carbón en el crisol con hierro fundido: lo vuelve acero (1 carbón por cada 2 lingotes)
        mat("minecraft:coal", "carbono", 200, 0.3F);
        mat("minecraft:charcoal", "carbono", 200, 0.4F);
    }

    /** Temperatura para que el carbón se mezcle con el hierro (acero). */
    public static final int TEMP_ACERO = 1400;

    /** Formas de molde y cuánto metal llevan. */
    public static final Map<String, Integer> FORMAS = new LinkedHashMap<>();

    static {
        FORMAS.put("espada", 200);
        FORMAS.put("hacha", 300);
        FORMAS.put("pico", 300);
        FORMAS.put("pala", 100);
        FORMAS.put("azada", 200);
        FORMAS.put("placa", 100);
        FORMAS.put("lingote", 100);
        FORMAS.put("clavos", 25);
        FORMAS.put("remaches", 25);
        FORMAS.put("varilla_delgada", 25);
        FORMAS.put("pepitas", 100);
        FORMAS.put("varilla", 100);
        FORMAS.put("tubo", 100);
        FORMAS.put("eslabones", 100);
        FORMAS.put("pua", 100);
        // 4.24: armas
        FORMAS.put("machete", 200);
        FORMAS.put("cuchillo", 100);
        FORMAS.put("mazo", 400);
        FORMAS.put("punta", 100);
        // 5.1: caña, tijeras y encendedor
        FORMAS.put("anzuelo", 50);
        FORMAS.put("tijera", 100);
        FORMAS.put("chispero", 50);
        // 5.8: latas para enlatar
        FORMAS.put("lata", 50);
    }

    /** Formas que salen como pieza al rojo vivo (se templan y van al yunque), con cuántas salen. */
    public static final Map<String, Integer> PIEZA = new LinkedHashMap<>();

    static {
        for (String f : List.of("espada", "hacha", "pico", "pala", "azada")) PIEZA.put(f, 1);
        PIEZA.put("placa", 1);
        PIEZA.put("varilla", 4);
        PIEZA.put("tubo", 1);
        PIEZA.put("pua", 4);
        for (String f : List.of("machete", "cuchillo", "mazo", "punta")) PIEZA.put(f, 1);
        PIEZA.put("anzuelo", 4);
        PIEZA.put("tijera", 2);
        PIEZA.put("chispero", 2);
    }

    /** Formas que salen como objeto ya listo: id (o "" = depende del metal) y cantidad. */
    public record Simple(String item, int cantidad, List<String> metales) {}

    public static final Map<String, Simple> SIMPLE = Map.of(
            "clavos", new Simple("imcraftprof:clavos", 24, List.of("hierro", "acero")),
            "remaches", new Simple("imcraftprof:remaches", 16, List.of("hierro", "acero", "cobre")),
            "varilla_delgada", new Simple("imcraftprof:varilla_delgada", 8, List.of("hierro", "acero")),
            "eslabones", new Simple("minecraft:chain", 1, List.of("hierro", "acero")),
            "pepitas", new Simple("", 9, List.of("hierro", "acero", "oro")),
            "lingote", new Simple("", 1, List.of("hierro", "acero", "oro", "cobre", "netherita")),
            "lata", new Simple("imcraftprof:lata_vacia", 8, List.of("hierro", "acero")));

    /** Pepitas por metal. */
    public static final Map<String, String> PEPITA = Map.of("hierro", "minecraft:iron_nugget", "acero", "mcore:steel_nugget",
            "oro", "minecraft:gold_nugget");

    public static final Map<String, String> NOMBRE_FORMA = Map.ofEntries(Map.entry("espada", "hoja de espada"),
            Map.entry("hacha", "cabeza de hacha"), Map.entry("pico", "cabeza de pico"), Map.entry("pala", "cabeza de pala"),
            Map.entry("azada", "cabeza de azada"), Map.entry("placa", "placa"), Map.entry("lingote", "lingote"),
            Map.entry("clavos", "clavos"), Map.entry("remaches", "remaches"), Map.entry("varilla_delgada", "varilla delgada"),
            Map.entry("pepitas", "pepitas"), Map.entry("varilla", "varilla"), Map.entry("tubo", "tubo"),
            Map.entry("eslabones", "cadena"), Map.entry("pua", "púa"), Map.entry("machete", "hoja de machete"),
            Map.entry("cuchillo", "hoja de cuchillo"), Map.entry("mazo", "cabeza de mazo"), Map.entry("punta", "punta de lanza"),
            Map.entry("anzuelo", "anzuelo"), Map.entry("tijera", "hoja de tijera"), Map.entry("chispero", "eslabón de chispa"),
            Map.entry("lata", "latas"));

    /** Lingote que sale de cada metal. */
    public static final Map<String, String> LINGOTE = Map.of("hierro", "minecraft:iron_ingot", "acero", "mcore:steel_ingot",
            "oro", "minecraft:gold_ingot", "cobre", "minecraft:copper_ingot", "netherita", "minecraft:netherite_ingot");

    /** Prefijo de herramientas y armaduras por metal ("" = ese metal no hace herramientas). */
    public static final Map<String, String> PREFIJO = Map.of("hierro", "minecraft:iron_", "acero", "mcore:steel_",
            "oro", "minecraft:golden_", "cobre", "", "netherita", "minecraft:netherite_");

    /** Herramienta por forma. */
    public static final Map<String, String> HERRAMIENTA = Map.of("espada", "sword", "hacha", "axe", "pico", "pickaxe",
            "pala", "shovel", "azada", "hoe");

    /** 4.24: arma por forma (machete_<metal>, cuchillo_<metal>, mazo_<metal>, lanza_<metal>). */
    public static final Map<String, String> ARMA = Map.of("machete", "machete", "cuchillo", "cuchillo", "mazo", "mazo", "punta", "lanza");

    /** Forma que da una hoja o cabeza para herramienta o arma (no placas, varillas ni púas). */
    public static boolean esHoja(String forma) {
        return HERRAMIENTA.containsKey(forma) || ARMA.containsKey(forma);
    }

    /** Armadura por número de placas. */
    public static final Map<Integer, String> ARMADURA = Map.of(5, "helmet", 8, "chestplate", 7, "leggings", 4, "boots");

    /** Diamantes para incrustar por pieza. */
    public static final Map<String, Integer> DIAMANTES = Map.ofEntries(Map.entry("sword", 2), Map.entry("axe", 3),
            Map.entry("pickaxe", 3), Map.entry("shovel", 1), Map.entry("hoe", 2), Map.entry("helmet", 5),
            Map.entry("chestplate", 8), Map.entry("leggings", 7), Map.entry("boots", 4));

    public static final String[] CALIDAD = {"defectuosa", "mala", "normal", "buena", "excelente"};
    public static final int[] COLOR_CALIDAD = {0xAA0000, 0xFF5555, 0xAAAAAA, 0x55FF55, 0xFFAA00};

    /** Calidad al vaciar, según la escoria (0-100) y el nivel de Herrería; r en [0,1). */
    public static int calidad(float escoria, int herreria, double r) {
        double base = escoria < 25 ? 2.0 : escoria < 50 ? 1.5 : escoria < 75 ? 1.0 : 0.0;
        double v = base + herreria * 0.15 + (r - 0.5) * 1.5;
        if (escoria >= 75) v = Math.min(v, 1.0);
        return (int) Math.max(0, Math.min(4, Math.round(v)));
    }

    private Fragua() {}
}
