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
    }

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
    }

    public static final Map<String, String> NOMBRE_FORMA = Map.of("espada", "hoja de espada", "hacha", "cabeza de hacha",
            "pico", "cabeza de pico", "pala", "cabeza de pala", "azada", "cabeza de azada", "placa", "placa", "lingote", "lingote");

    /** Lingote que sale de cada metal. */
    public static final Map<String, String> LINGOTE = Map.of("hierro", "minecraft:iron_ingot", "acero", "mcore:steel_ingot",
            "oro", "minecraft:gold_ingot", "cobre", "minecraft:copper_ingot", "netherita", "minecraft:netherite_ingot");

    /** Prefijo de herramientas y armaduras por metal ("" = ese metal no hace herramientas). */
    public static final Map<String, String> PREFIJO = Map.of("hierro", "minecraft:iron_", "acero", "mcore:steel_",
            "oro", "minecraft:golden_", "cobre", "", "netherita", "minecraft:netherite_");

    /** Herramienta por forma. */
    public static final Map<String, String> HERRAMIENTA = Map.of("espada", "sword", "hacha", "axe", "pico", "pickaxe",
            "pala", "shovel", "azada", "hoe");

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
