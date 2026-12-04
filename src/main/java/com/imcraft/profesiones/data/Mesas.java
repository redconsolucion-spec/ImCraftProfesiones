package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mesas de trabajo propias (parte 2 de riesgos). Sin clases de cliente. */
public final class Mesas {

    /** "a mano": lo que se hace en el crafteo 2x2 del inventario. */
    public static final String A_MANO = "a_mano";

    /** Un daño del accidente: tipo de padecimiento y qué protección lo baja un escalón. */
    public record Golpe(String tipo, List<String> proteccion) {}

    /**
     * @param id           id del bloque ("fragua")
     * @param nombre       nombre en español
     * @param ancho        1 o 2 bloques
     * @param peligrosa    las peligrosas se ensucian más rápido y sus accidentes pegan más
     * @param limpiadores  objetos que la limpian bien (el trapo limpia poco cualquier mesa)
     * @param repuesto     objeto que repara el desgaste
     * @param accidente    lo que pasa
     * @param efecto       "fuego", "explosion", "chispa" o "nada"
     * @param golpes       padecimientos del accidente
     * @param recetas      objetos que se hacen aquí (patrones como en recetas_bloqueadas)
     */
    public record Mesa(String id, String nombre, int ancho, boolean peligrosa, List<String> limpiadores, String repuesto,
                       String accidente, String efecto, List<Golpe> golpes, List<String> recetas) {}

    private static final List<String> VISTA = List.of("imcraftprof:gafas_seguridad", "imcraftprof:gafas_soldador",
            "imcraftprof:careta_soldar", "imcraftprof:careta_esmerilar");
    private static final List<String> GUANTES = List.of("imcraftprof:guantes_cuero", "imcraftprof:guantes_nitrilo");
    private static final List<String> CASCO = List.of("imcraftprof:casco_minero", "#forge:armors/helmets");
    private static final List<String> AIRE = List.of("imcraftprof:respirador", "imcraftprof:cubrebocas");

    private static Golpe g(String tipo, List<String> prot) {
        return new Golpe(tipo, prot);
    }

    private static Golpe g(String tipo, String... prot) {
        return new Golpe(tipo, List.of(prot));
    }

    /** En este orden se busca a qué mesa pertenece cada objeto; la mesa de trabajo hace todo lo que no es de otra. */
    public static final List<Mesa> MESAS = List.of(
            new Mesa("taller_mecanico", "Taller mecánico", 2, true,
                    List.of("imcraftprof:solvente"), "imcraftprof:refacciones",
                    "¡Se prendió la gasolina derramada!", "explosion",
                    List.of(g("piel", "imcraftprof:mandil_cuero", "imcraftprof:guantes_nitrilo"), g("oidos", "imcraftprof:orejeras"), g("cabeza", CASCO)),
                    List.of("vehicle_restored:*_engine", "imcraftprof:compresor_aire", "imcraftprof:succionador", "imcraftprof:generador_biogas", "imcraftprof:turbina_rio", "imcraftprof:prensa_electrica", "imcraftprof:agitador_reactor", "imcraftprof:motor_diesel", "imcraftprof:turbocompresor", "imcraftprof:radiador", "imcraftprof:toma_deposito", "imcraftprof:filtro_aire", "imcraftprof:prefiltro_ciclonico", "imcraftprof:freno_tormenta", "imcraftprof:volante_inercia", "imcraftprof:aspas_fibra", "imcraftprof:prensa_compactadora", "imcraftprof:boveda_industrial", "imcraftprof:ampliacion_industrial", "vehicle_restored:*_wheel", "vehicle_restored:jerry_can",
                            "vehicle_restored:workstation", "vehicle_restored:advanced_workshop", "vehicle_restored:fluid_*",
                            "vehicle_restored:fuel_*", "vehicle_restored:wrench", "vehicle_restored:hammer", "imcraftprof:chasis_*",
                            "imcraftprof:generador_pedal")),
            new Mesa("soldadura", "Soldadura", 1, true,
                    List.of("imcraftprof:cepillo_alambre", "imcraftprof:solvente"), "imcraftprof:boquilla",
                    "¡Un cable pelado te dio una descarga y un flamazo!", "chispa",
                    List.of(g("ojos", VISTA), g("manos", GUANTES), g("cabeza", CASCO)),
                    List.of("vehicle_restored:*", "imcraftprof:tubo_metal", "imcraftprof:caldera_vapor", "imcraftprof:deposito_grande", "imcraftprof:reactor_biodiesel", "imcraftprof:decantador", "imcraftprof:tanque_grande_reactor", "imcraftprof:generador", "imcraftprof:tanque_extra", "imcraftprof:silenciador", "imcraftprof:silenciador_residencial", "imcraftprof:carcasa_insonorizada", "imcraftprof:marco_varillas", "imcraftprof:barra_cierre", "imcraftprof:gabinete_mediano", "imcraftprof:contenedor_grande", "imcraftprof:ampliacion_mediano", "imcraftprof:ampliacion_grande", "imcraftprof:armazon_aluminio", "imcraftprof:soplete", "imcraftprof:ventanas_lamina", "imcraftprof:costados_lamina",
                            "imcraftprof:defensa_lamina", "imcraftprof:varillas_oxidadas", "imcraftprof:reja_ventanas", "imcraftprof:placas_acero",
                            "imcraftprof:defensa_tubo", "imcraftprof:puas_acero", "imcraftprof:pala_v", "imcraftprof:molino_viento", "imcraftprof:kit_molino_viento", "imcraftprof:molde_*_metal", "imcraftprof:electrodos", "minecraft:minecart", "minecraft:*_minecart",
                            "minecraft:powered_rail", "minecraft:detector_rail", "minecraft:activator_rail")),
            new Mesa("fragua", "Fragua y yunque", 2, true,
                    List.of("imcraftprof:atizador", "imcraftprof:cepillo_alambre"), "imcraftprof:ladrillo_refractario",
                    "¡Reventó la escoria y te salpicó metal al rojo!", "fuego",
                    List.of(g("manos", "imcraftprof:guantes_cuero"), g("ojos", VISTA), g("piel", "imcraftprof:mandil_cuero")),
                    List.of("minecraft:iron_pickaxe", "imcraftprof:escuadras_hierro", "imcraftprof:lamina_acanalada", "imcraftprof:esquinero_fundicion", "minecraft:iron_axe", "minecraft:iron_shovel", "minecraft:iron_hoe",
                            "minecraft:iron_sword", "minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings",
                            "minecraft:iron_boots", "minecraft:golden_*", "minecraft:diamond_pickaxe", "minecraft:diamond_axe",
                            "minecraft:diamond_shovel", "minecraft:diamond_hoe", "minecraft:diamond_sword", "minecraft:diamond_helmet",
                            "minecraft:diamond_chestplate", "minecraft:diamond_leggings", "minecraft:diamond_boots",
                            "minecraft:netherite_*", "minecraft:chainmail_*", "minecraft:anvil", "minecraft:iron_bars",
                            "minecraft:iron_door", "minecraft:iron_trapdoor", "minecraft:chain", "minecraft:bucket",
                            "minecraft:shears", "minecraft:cauldron", "minecraft:smithing_table", "minecraft:blast_furnace",
                            "minecraft:lantern", "minecraft:soul_lantern", "minecraft:flint_and_steel", "mcore:steel_*",
                            "mcore:titanium_*", "imcraftprof:careta_soldar", "imcraftprof:casco_minero", "imcraftprof:dedal",
                            "minecraft:rail", "minecraft:hopper", "imcraftprof:desarmador", "imcraftprof:cizalla",
                            "imcraftprof:machete_*", "imcraftprof:cuchillo_*", "imcraftprof:mazo_*", "imcraftprof:lanza_hierro",
                            "imcraftprof:lanza_acero", "imcraftprof:lanza_oro", "imcraftprof:lanza_netherita")),
            new Mesa("banco_municion", "Banco de munición", 1, true,
                    List.of("imcraftprof:cepillo_alambre", "imcraftprof:trapo"), "imcraftprof:resortes",
                    "¡Se detonó un cartucho en la prensa!", "explosion",
                    List.of(g("oidos", "imcraftprof:orejeras"), g("ojos", VISTA), g("manos", "imcraftprof:guantes_cuero")),
                    List.of("minecraft:tnt", "minecraft:tnt_minecart", "minecraft:fire_charge", "minecraft:end_crystal",
                            "minecraft:firework_rocket", "minecraft:firework_star", "minecraft:bow", "minecraft:crossbow",
                            "minecraft:arrow", "minecraft:spectral_arrow", "minecraft:tipped_arrow", "minecraft:gunpowder",
                            "imcraftprof:salitre", "tacz:*")),
            new Mesa("banco_electronica", "Banco de electrónica", 1, false,
                    List.of("imcraftprof:solvente"), "imcraftprof:cables",
                    "¡Corto circuito! Te saltó una chispa.", "chispa",
                    List.of(g("manos", GUANTES), g("ojos", VISTA)),
                    List.of("minecraft:repeater", "imcraftprof:terminal_mano", "imcraftprof:bobina_cobre", "imcraftprof:manometro", "imcraftprof:camara_fria", "imcraftprof:equipo_congelador", "imcraftprof:multimetro", "imcraftprof:pinzas_bateria", "imcraftprof:termopar", "imcraftprof:anemometro", "imcraftprof:anemometro_mano", "imcraftprof:seguidor_solar", "imcraftprof:devanado_cobre", "imcraftprof:ventilador_electrico", "imcraftprof:centralita", "imcraftprof:transferencia_automatica", "imcraftprof:arranque_electrico", "minecraft:comparator", "minecraft:piston", "minecraft:sticky_piston",
                            "minecraft:observer", "minecraft:daylight_detector", "minecraft:redstone_lamp", "minecraft:dispenser",
                            "minecraft:dropper", "minecraft:redstone_torch", "minecraft:target",
                            "minecraft:lever", "minecraft:tripwire_hook", "minecraft:note_block", "minecraft:jukebox",
                            "minecraft:clock", "minecraft:compass", "minecraft:recovery_compass", "minecraft:redstone_block",
                            "minecraft:sculk_sensor", "minecraft:calibrated_sculk_sensor",
                            "imcraftprof:panel_solar", "imcraftprof:banco_baterias", "imcraftprof:celda_solar", "imcraftprof:regulador_carga",
                            "imcraftprof:inversor", "imcraftprof:kit_panel_solar", "imcraftprof:kit_banco_baterias", "imcraftprof:kit_generador_pedal")),
            new Mesa("cocina", "Cocina", 1, true,
                    List.of("imcraftprof:jabon", "imcraftprof:trapo"), "imcraftprof:quemador",
                    "¡Se prendió la grasa de la estufa!", "fuego",
                    List.of(g("manos", "imcraftprof:manopla", "imcraftprof:guantes_cuero"), g("pulmones", AIRE),
                            g("piel", "imcraftprof:delantal_cocina", "imcraftprof:mandil_cuero")),
                    List.of("imcraftprof:biodiesel", "imcraftprof:frasco_lleno", "imcraftprof:lata_llena", "imcraftprof:sebo", "imcraftprof:lejia", "imcraftprof:jabon", "minecraft:cake", "minecraft:pumpkin_pie", "minecraft:cookie", "minecraft:golden_carrot",
                            "minecraft:golden_apple", "minecraft:rabbit_stew", "minecraft:mushroom_stew", "minecraft:beetroot_soup",
                            "minecraft:suspicious_stew", "minecraft:bread", "minecraft:honey_bottle", "minecraft:sugar",
                            "minecraft:smoker", "minecraft:campfire", "minecraft:soul_campfire")),
            new Mesa("costura", "Costura", 1, false,
                    List.of("imcraftprof:trapo"), "imcraftprof:agujas_maquina",
                    "¡Se rompió la aguja de la máquina!", "nada",
                    List.of(g("dedos", "imcraftprof:dedal", "imcraftprof:guantes_cuero")),
                    List.of("imcraftprof:ropa_*", "imcraftprof:acolchado", "#minecraft:wool", "#minecraft:wool_carpets", "#minecraft:banners",
                            "#minecraft:beds", "minecraft:leather_*", "minecraft:bundle", "minecraft:loom", "minecraft:painting",
                            "minecraft:item_frame", "imcraftprof:guantes_*", "imcraftprof:mandil_cuero",
                            "imcraftprof:delantal_cocina", "imcraftprof:bata", "imcraftprof:gorro_cocina", "imcraftprof:manopla",
                            "imcraftprof:orejeras", "sophisticatedbackpacks:*", "imcraftprof:mochila_morral", "imcraftprof:mochila_lona",
                            "imcraftprof:mochila_cuero", "imcraftprof:mochila_herramientas", "imcraftprof:mochila_excursionista",
                            "imcraftprof:mochila_montanismo", "imcraftprof:correas_acolchadas", "imcraftprof:cinturon_cadera", "imcraftprof:sabana",
                            "imcraftprof:bolsillos_extra", "imcraftprof:bolsa_molle", "imcraftprof:compartimento_papeles", "imcraftprof:bolsa_termica", "imcraftprof:forro_impermeable", "imcraftprof:fondo_reforzado", "imcraftprof:forro_silencioso", "imcraftprof:funda_camuflaje", "imcraftprof:tiras_reflejantes", "imcraftprof:bolsa_rapida", "imcraftprof:portaarma", "imcraftprof:portacantimplora", "imcraftprof:doble_fondo")),
            new Mesa("medicina", "Medicina", 1, false,
                    List.of("imcraftprof:jabon", "imcraftprof:solvente"), "imcraftprof:instrumental",
                    "¡Te picaste con instrumental sucio!", "nada",
                    List.of(g("infeccion", "imcraftprof:guantes_latex"), g("intoxicacion", AIRE)),
                    List.of("firstaid:*", "minecraft:fermented_spider_eye", "minecraft:glistering_melon_slice",
                            "minecraft:brewing_stand", "minecraft:glass_bottle", "imcraftprof:gotas_*", "imcraftprof:inhalador",
                            "imcraftprof:pomada_quemaduras", "imcraftprof:antibioticos", "imcraftprof:carbon_activado",
                            "imcraftprof:analgesicos", "imcraftprof:ferula", "imcraftprof:complejo_b", "imcraftprof:te_tila")),
            new Mesa("banco_carpintero", "Banco de carpintero", 2, false,
                    List.of("imcraftprof:trapo", "imcraftprof:cepillo_alambre"), "imcraftprof:hoja_sierra",
                    "¡La tabla salió disparada de la sierra!", "nada",
                    List.of(g("dedos", "imcraftprof:guantes_cuero"), g("ojos", VISTA)),
                    List.of("imcraftprof:fuelle_pedal", "imcraftprof:rueda_hidraulica", "imcraftprof:prensa_tornillo", "imcraftprof:compostera", "imcraftprof:arcon_chico", "imcraftprof:molino", "#minecraft:wooden_stairs", "#minecraft:wooden_slabs", "#minecraft:wooden_doors",
                            "#minecraft:wooden_trapdoors", "#minecraft:wooden_fences", "#minecraft:fence_gates",
                            "#minecraft:signs", "#minecraft:hanging_signs", "#minecraft:boats", "minecraft:ladder",
                            "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel", "minecraft:bookshelf",
                            "minecraft:chiseled_bookshelf", "minecraft:lectern", "minecraft:composter", "minecraft:bowl",
                            "minecraft:scaffolding", "minecraft:fletching_table", "minecraft:cartography_table",
                            "minecraft:armor_stand", "imcraftprof:mesa_trabajo", "imcraftprof:ventanas_madera",
                            "imcraftprof:costados_madera", "imcraftprof:defensa_vigas", "imcraftprof:estacas",
                            "imcraftprof:mango_*", "imcraftprof:cabeza_madera_*", "imcraftprof:garrote", "imcraftprof:lanza_madera",
                            "imcraftprof:duela", "imcraftprof:culata", "imcraftprof:vara", "imcraftprof:mochila_huacal")),
            // 5.10: molino de mano (muelas de piedra con manivela): moler hueso y bloque de hueso (Huerto)
            new Mesa("molino", "Molino", 1, false,
                    List.of("imcraftprof:trapo", "imcraftprof:cepillo_alambre"), "imcraftprof:refacciones",
                    "¡Te machucaste los dedos con la muela!", "nada",
                    List.of(g("dedos", "imcraftprof:guantes_cuero"), g("pulmones", AIRE)),
                    List.of()),
            new Mesa("mesa_trabajo", "Mesa de trabajo", 1, false,
                    List.of("imcraftprof:trapo"), "imcraftprof:hoja_sierra",
                    "¡Se te zafó el clavo y te dio en la mano!", "nada",
                    List.of(g("manos", "imcraftprof:guantes_cuero"), g("ojos", VISTA)),
                    List.of("*")));

    /** Lo de sentido común: se hace a mano (inventario) o en cualquier mesa. */
    public static final List<String> A_MANO_DEFECTO = List.of("#minecraft:planks", "minecraft:stick", "minecraft:torch",
            "minecraft:soul_torch", "#minecraft:buttons", "minecraft:*_dye", "minecraft:bone_meal", "minecraft:paper",
            "minecraft:wheat", "minecraft:*_nugget", "minecraft:crafting_table", "imcraftprof:mesa_trabajo",
            "imcraftprof:trapo", "imcraftprof:retal_*", "imcraftprof:fichero", "imcraftprof:mochila_bolsa_trapos", "imcraftprof:cubrebocas", "imcraftprof:cabeza_pedernal_*", "imcraftprof:aguja", "minecraft:string", "minecraft:white_wool", "imcraftprof:cuerda_fibra",
            "minecraft:snowball", "minecraft:melon_seeds", "minecraft:pumpkin_seeds", "minecraft:book",
            "minecraft:writable_book", "minecraft:map", "minecraft:flower_banner_pattern",
            // limpieza y repuestos: a mano, para poder arreglar la mesa aunque sea la única
            "imcraftprof:cepillo_alambre", "imcraftprof:jabon", "imcraftprof:solvente", "imcraftprof:hoja_sierra",
            "imcraftprof:ladrillo_refractario", "imcraftprof:boquilla", "imcraftprof:refacciones", "imcraftprof:quemador",
            "imcraftprof:instrumental", "imcraftprof:cables", "imcraftprof:resortes", "imcraftprof:agujas_maquina",
            "imcraftprof:fundente");

    private static final Map<String, Mesa> BY_ID = new LinkedHashMap<>();

    static {
        for (Mesa m : MESAS) BY_ID.put(m.id(), m);
    }

    public static Mesa get(String id) {
        return BY_ID.get(id);
    }

    private Mesas() {}
}
