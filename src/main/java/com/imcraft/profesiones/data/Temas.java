package com.imcraft.profesiones.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.server.MesaReglas;
import com.imcraft.profesiones.server.RecipeLock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Conocimiento por temas (config/imcraftprof-temas.json). Cada receta pertenece a un tema según lo que fabrica:
 * 1) lista a mano, 2) la mesa donde se hace, 3) mods enteros (armas, medicina, vehículos), 4) palabras del nombre,
 * 5) mods de muebles, 6) tipo de objeto (herramientas, armaduras, comida), 7) "basico" (lo sabe todo el mundo).
 */
public final class Temas {

    public static final int VERSION = 23;   // 23: bombero sin química (5.19.2); 21: red de tubos (5.16.0); 22: terminal de red, succionador y terminal de mano; 18: anemómetro y mejoras (5.15.1); 19: generador armado (5.15.2); 20: biodiésel (5.15.3a)

    public static class Tema {
        public String nombre;
        /** Habilidad que cuenta como práctica y que sube al hacerlo; la segunda también recibe XP (puede ir vacía). */
        public String habilidad, habilidad2 = "";
        /** 1 básico, 2 medio, 3 difícil. 0 = nadie falla. */
        public int dificultad = 1;
        /** Revistas que dan la teoría completa. */
        public List<String> revistas = new ArrayList<>();
        /** Padecimiento posible al fallar, probabilidad y protección que lo evita. */
        public String riesgo = "";
        public float riesgo_prob = 0.1F;
        public List<String> proteccion = new ArrayList<>();

        Tema() {}

        Tema(String nombre, String hab, String hab2, int dif, String riesgo, float rp, List<String> prot, String... revistas) {
            this.nombre = nombre;
            this.habilidad = hab;
            this.habilidad2 = hab2;
            this.dificultad = dif;
            this.riesgo = riesgo;
            this.riesgo_prob = rp;
            this.proteccion = new ArrayList<>(prot);
            this.revistas = new ArrayList<>(List.of(revistas));
        }
    }

    /** Algo concreto dentro de un tema (lo que enseña un librito DIY). */
    public static class Categoria {
        public String nombre, tema;
        public List<String> objetos = new ArrayList<>();

        Categoria() {}

        Categoria(String nombre, String tema, String... objetos) {
            this.nombre = nombre;
            this.tema = tema;
            this.objetos = new ArrayList<>(List.of(objetos));
        }
    }

    /** Categorías por defecto (también definen los libritos que existen). En orden: la primera que coincide gana. */
    public static Map<String, Categoria> categoriasDefecto() {
        Map<String, Categoria> c = new LinkedHashMap<>();
        // 5.14.1: almacenamiento (contenedores, terminal, piezas y juegos de ampliación)
        c.put("almacenes", new Categoria("Almacenes", "almacenes", "imcraftprof:arcon_chico", "imcraftprof:gabinete_mediano",
                "imcraftprof:contenedor_grande", "imcraftprof:boveda_industrial", "imcraftprof:terminal_directa", "imcraftprof:toma_almacen",
                "imcraftprof:escuadras_hierro", "imcraftprof:marco_varillas", "imcraftprof:lamina_acanalada", "imcraftprof:esquinero_fundicion",
                "imcraftprof:barra_cierre", "imcraftprof:bobina_cobre", "imcraftprof:prensa_compactadora", "imcraftprof:manometro",
                "imcraftprof:contador_rodillos", "imcraftprof:fichero", "imcraftprof:ampliacion_*", "imcraftprof:trampa_ratas", "imcraftprof:camara_fria", "imcraftprof:equipo_congelador",
                "imcraftprof:tubo_*", "imcraftprof:juntas_tubo", "imcraftprof:compresor_aire", "imcraftprof:fuelle_pedal",
                "imcraftprof:terminal_red", "imcraftprof:succionador", "imcraftprof:terminal_mano"));   // 5.16.0: red de tubos   // 5.14.4: trampa
        c.put("abono", new Categoria("Abono y composta", "huerto", "minecraft:bone_meal", "minecraft:composter", "imcraftprof:biodigestor"));
        c.put("tintes", new Categoria("Tintes naturales", "huerto", "minecraft:*_dye"));
        c.put("carbon_vegetal", new Categoria("Carbón vegetal", "carbon", "minecraft:charcoal", "imcraftprof:carbonera", "imcraftprof:ceniza"));
        c.put("refuerzos_auto", new Categoria("Refuerzos para el auto", "mecanica", "imcraftprof:ventanas_*", "imcraftprof:costados_*",
                "imcraftprof:defensa_*", "imcraftprof:estacas", "imcraftprof:varillas_oxidadas", "imcraftprof:reja_ventanas",
                "imcraftprof:placas_acero", "imcraftprof:puas_acero", "imcraftprof:pala_v"));
        c.put("motores", new Categoria("Motores y llantas", "mecanica", "vehicle_restored:*engine*", "vehicle_restored:*wheel*",
                "imcraftprof:chasis_*"));
        c.put("rieles", new Categoria("Rieles y vagonetas", "mecanica", "*:*rail*", "*:*minecart*"));
        c.put("diamante_netherita", new Categoria("Diamante y netherita", "herreria_avanzada", "minecraft:diamond_*", "minecraft:netherite_*"));
        c.put("armaduras", new Categoria("Armaduras de metal", "herreria", "minecraft:iron_helmet", "minecraft:iron_chestplate",
                "minecraft:iron_leggings", "minecraft:iron_boots", "minecraft:golden_helmet", "minecraft:golden_chestplate",
                "minecraft:golden_leggings", "minecraft:golden_boots", "minecraft:chainmail_*"));
        c.put("herramientas_metal", new Categoria("Herramientas y armas de metal", "herreria", "minecraft:iron_*", "minecraft:golden_*",
                "minecraft:shears", "imcraftprof:desarmador", "imcraftprof:cizalla", "imcraftprof:machete_*", "imcraftprof:cuchillo_*",
                "imcraftprof:mazo_*", "imcraftprof:lanza_hierro", "imcraftprof:lanza_acero", "imcraftprof:lanza_oro", "imcraftprof:lanza_netherita"));
        c.put("cubetas", new Categoria("Cubetas, calderos y cadenas", "herreria", "minecraft:bucket", "minecraft:cauldron", "minecraft:hopper",
                "minecraft:chain", "minecraft:iron_bars", "minecraft:lantern", "minecraft:anvil"));
        c.put("municion", new Categoria("Recarga de munición", "armas", "tacz:ammo*", "*:*bullet*", "*:*shell*", "*:*cartridge*"));
        c.put("armas_fuego", new Categoria("Armas de fuego", "armas", "tacz:*", "marbledsarsenal:*"));
        c.put("tallado", new Categoria("Tallado", "carpinteria", "imcraftprof:mango_*", "imcraftprof:cabeza_madera_*", "imcraftprof:garrote",
                "imcraftprof:lanza_madera", "imcraftprof:lanza_pedernal", "imcraftprof:duela", "imcraftprof:culata",
                "imcraftprof:vara"));
        c.put("muebles", new Categoria("Muebles sencillos", "carpinteria", "*:*chair*", "*:*table*", "*:*stool*", "*:*bench*", "*:*shelf*",
                "*:*drawer*", "*:*cabinet*", "*:*desk*", "*:*sofa*", "*:*couch*", "*:*bed", "*:*_bed_*", "*:*wardrobe*", "*:*nightstand*"));
        c.put("puertas", new Categoria("Puertas, cercas y ventanas", "carpinteria", "*:*door*", "*:*window*", "*:*shutter*", "*:*gate*",
                "*:*fence*"));
        c.put("barcos", new Categoria("Barcos y balsas", "carpinteria", "*:*boat*", "*:*raft*"));
        c.put("escaleras", new Categoria("Escaleras y losas", "carpinteria", "*:*stairs*", "*:*slab*", "*:*ladder*", "*:*scaffolding*"));
        c.put("cajas", new Categoria("Cajas y barriles", "carpinteria", "*:*chest", "*:*barrel*", "*:*crate*"));
        c.put("cuero", new Categoria("Cosas de cuero", "costura", "*:*leather*", "minecraft:saddle", "minecraft:bundle"));
        c.put("telas", new Categoria("Telas, alfombras y cortinas", "costura", "*:*wool*", "*:*carpet*", "*:*banner*", "*:*curtain*",
                "imcraftprof:acolchado"));
        c.put("pesca", new Categoria("Cañas y trampas", "pesca_caza", "minecraft:fishing_rod", "*:*trap*", "*:*net"));
        c.put("arcos", new Categoria("Arcos y flechas", "pesca_caza", "minecraft:bow", "minecraft:crossbow", "*:*arrow*"));
        c.put("pan", new Categoria("Pan y repostería", "cocina", "minecraft:bread", "minecraft:cake", "minecraft:cookie", "minecraft:pumpkin_pie"));
        c.put("guisos", new Categoria("Guisos y sopas", "cocina", "*:*stew*", "*:*soup*"));
        c.put("conservas", new Categoria("Conservas", "cocina", "imcraftprof:lata_llena", "imcraftprof:frasco_lleno"));
        c.put("ladrillos", new Categoria("Ladrillos", "albanileria", "*:*brick*"));
        c.put("vidrio", new Categoria("Vidrio", "albanileria", "*:*glass*", "*:*pane*"));
        c.put("cemento", new Categoria("Cal, cemento y concreto", "albanileria", "imcraftprof:cal_viva", "imcraftprof:cemento", "*:*concrete*"));
        c.put("hornos", new Categoria("Hornos", "albanileria", "minecraft:furnace", "minecraft:smoker", "minecraft:blast_furnace"));
        c.put("jabon", new Categoria("Jabón y lejía", "quimica", "imcraftprof:jabon", "imcraftprof:lejia", "imcraftprof:sebo"));
        c.put("biodiesel", new Categoria("Biodiésel", "quimica", "imcraftprof:biodiesel", "imcraftprof:glicerina", "imcraftprof:garrafa_biodiesel"));
        c.put("etanol", new Categoria("Etanol casero", "quimica", "imcraftprof:alambique", "imcraftprof:etanol"));
        c.put("pociones", new Categoria("Pociones", "quimica", "minecraft:brewing_stand", "minecraft:fermented_spider_eye",
                "minecraft:glistering_melon_slice", "minecraft:magma_cream", "minecraft:blaze_powder", "minecraft:golden_carrot"));
        c.put("polvora", new Categoria("Pólvora negra", "explosivos", "minecraft:gunpowder", "imcraftprof:salitre"));
        c.put("dinamita", new Categoria("TNT y cargas", "explosivos", "minecraft:tnt", "minecraft:tnt_minecart", "minecraft:fire_charge",
                "minecraft:end_crystal"));
        c.put("cohetes", new Categoria("Fuegos artificiales", "explosivos", "minecraft:firework_*"));
        c.put("redstone", new Categoria("Circuitos sencillos", "electronica", "minecraft:lever", "minecraft:redstone_torch", "minecraft:repeater",
                "minecraft:comparator", "minecraft:redstone_lamp", "minecraft:daylight_detector", "minecraft:note_block", "minecraft:target",
                "minecraft:tripwire_hook", "minecraft:redstone_block", "minecraft:clock", "minecraft:compass"));
        c.put("pistones", new Categoria("Pistones y dispensadores", "electronica", "minecraft:piston", "minecraft:sticky_piston",
                "minecraft:observer", "minecraft:dispenser", "minecraft:dropper"));
        c.put("energia", new Categoria("Energía casera", "electronica", "imcraftprof:panel_solar", "imcraftprof:molino_viento",
                "imcraftprof:generador_pedal", "imcraftprof:banco_baterias", "imcraftprof:kit_*", "imcraftprof:celda_solar",
                "imcraftprof:regulador_carga", "imcraftprof:inversor", "imcraftprof:multimetro", "imcraftprof:anemometro*",
                "imcraftprof:seguidor_solar", "imcraftprof:aspas_fibra", "imcraftprof:freno_tormenta", "imcraftprof:volante_inercia",
                "imcraftprof:generador", "imcraftprof:devanado_cobre", "imcraftprof:ventilador_electrico", "imcraftprof:centralita",
                "imcraftprof:transferencia_automatica", "imcraftprof:arranque_electrico"));
        c.put("vendas", new Categoria("Vendas y curitas", "medicina", "firstaid:bandage", "firstaid:plaster", "imcraftprof:ferula"));
        c.put("medicamentos", new Categoria("Medicamentos", "medicina", "firstaid:morphine*", "firstaid:painkillers", "firstaid:adrenaline_injector",
                "imcraftprof:gotas_*", "imcraftprof:inhalador", "imcraftprof:pomada_*", "imcraftprof:antibioticos", "imcraftprof:carbon_activado",
                "imcraftprof:analgesicos", "imcraftprof:complejo_b", "imcraftprof:te_tila"));
        c.put("piedra", new Categoria("Piedra labrada", "albanileria", "imcraftprof:cabeza_piedra_*", "*:*polished*", "*:*chiseled*", "*:cut_*", "*:*stone*", "*:*wall"));
        return c;
    }

    public static class Data {
        public int version = VERSION;
        public boolean activo = true;
        public Map<String, Tema> temas = new LinkedHashMap<>();
        /** Objeto (o patrón con * o #tag) → tema. Gana sobre todo lo demás. */
        public Map<String, String> manual = new LinkedHashMap<>();
        /** Recetas que antes pedían revista (reglas de imcraftprof-kits.json): revista de la regla → tema. */
        public Map<String, String> por_revista = new LinkedHashMap<>();
        /** Mesa → tema (la mesa de trabajo no cuenta: ahí deciden las palabras). */
        public Map<String, String> mesas = new LinkedHashMap<>();
        /** Mods enteros que van antes de las palabras. */
        public Map<String, String> mods_primero = new LinkedHashMap<>();
        /** Palabras del id (en orden). "iron+door" = las dos. */
        public List<List<String>> palabras = new ArrayList<>();
        /** Mods que van después de las palabras (muebles, decoración). */
        public Map<String, String> mods = new LinkedHashMap<>();
        /** Cosas concretas dentro de los temas (libritos DIY). */
        public Map<String, Categoria> categorias = categoriasDefecto();
        /** Profesión → temas que ya domina. */
        public Map<String, List<String>> profesiones = new LinkedHashMap<>();
        /** Probabilidad de fallar al primer intento: [dificultad 1..3][teoría 0..3]. */
        public List<List<Double>> falla_inicial = new ArrayList<>(List.of(
                List.of(0.95, 0.60, 0.50, 0.35), List.of(0.98, 0.75, 0.65, 0.50), List.of(0.99, 0.85, 0.75, 0.60)));
        /** Cuánto baja la falla por intento (se multiplica): por dificultad. */
        public List<Double> baja_por_intento = new ArrayList<>(List.of(0.525, 0.723, 0.855));
        /** Cada nivel de la habilidad cuenta como estos intentos. */
        public double intentos_por_nivel = 2;
    }

    private static List<String> l(String... s) {
        return new ArrayList<>(List.of(s));
    }

    private static final List<String> GUANTES = l("imcraftprof:guantes_cuero", "imcraftprof:guantes_nitrilo", "imcraftprof:guantes_latex");
    private static final List<String> GAFAS = l("imcraftprof:gafas_seguridad", "imcraftprof:gafas_soldador", "imcraftprof:careta_soldar",
            "imcraftprof:careta_esmerilar");

    public static Data defaults() {
        Data d = new Data();
        Map<String, Tema> t = d.temas;
        t.put("basico", new Tema("Supervivencia básica", "", "", 0, "", 0, List.of()));
        t.put("huerto", new Tema("Huerto y abono", "agricultura", "", 1, "infeccion", 0.05F, GUANTES, "huerto"));
        t.put("carbon", new Tema("Carbón y fuego", "tala", "", 1, "pulmones", 0.10F, l("imcraftprof:cubrebocas", "imcraftprof:respirador"),
                "carbon"));
        t.put("carpinteria", new Tema("Carpintería", "carpinteria", "", 1, "dedos", 0.12F, GUANTES, "carpinteria", "refuerzos_1"));
        t.put("costura", new Tema("Costura", "costura", "", 1, "dedos", 0.08F, l("imcraftprof:dedal"), "costura"));
        t.put("pesca_caza", new Tema("Pesca y caza", "pesca", "punteria", 1, "dedos", 0.06F, GUANTES, "caza"));
        t.put("cocina", new Tema("Cocina", "cocina", "", 1, "manos", 0.08F, l("imcraftprof:manopla", "imcraftprof:guantes_cuero"), "cocina"));
        t.put("cocina_elaborada", new Tema("Cocina elaborada", "cocina", "", 2, "manos", 0.08F, l("imcraftprof:manopla",
                "imcraftprof:guantes_cuero"), "cocina"));
        t.put("albanileria", new Tema("Albañilería", "albanileria", "", 2, "espalda", 0.10F, GUANTES, "albanileria"));
        t.put("herreria", new Tema("Herrería", "herreria", "", 2, "manos", 0.15F, l("imcraftprof:guantes_cuero"), "herreria",
                "herreria_avanzada"));
        t.put("herreria_avanzada", new Tema("Herrería avanzada (diamante y netherita)", "herreria", "", 3, "manos", 0.15F,
                l("imcraftprof:guantes_cuero"), "herreria_avanzada"));
        t.put("mecanica", new Tema("Mecánica", "mecanica", "", 2, "dedos", 0.12F, GUANTES, "mecanica", "refuerzos_1", "refuerzos_2"));
        t.put("almacenes", new Tema("Bodegas y almacenes", "mecanica", "herreria", 2, "dedos", 0.10F, GUANTES, "almacenes"));
        t.put("quimica", new Tema("Química casera", "quimica", "", 2, "intoxicacion", 0.15F, l("imcraftprof:guantes_nitrilo",
                "imcraftprof:cubrebocas", "imcraftprof:respirador"), "quimica"));
        t.put("electronica", new Tema("Electrónica", "electronica", "", 3, "manos", 0.12F, GUANTES, "electronica"));
        t.put("medicina", new Tema("Medicina", "primeros_auxilios", "quimica", 3, "intoxicacion", 0.10F, l("imcraftprof:guantes_latex",
                "imcraftprof:guantes_nitrilo"), "medicina"));
        t.put("explosivos", new Tema("Explosivos", "quimica", "", 3, "oidos", 0.30F, l("imcraftprof:orejeras"), "explosivos"));
        t.put("armas", new Tema("Armas", "punteria", "", 3, "manos", 0.10F, GUANTES, "armas", "caza"));

        // 1) a mano
        Map<String, String> m = d.manual;
        for (String x : List.of("#minecraft:planks", "minecraft:stick", "minecraft:torch", "minecraft:campfire", "minecraft:chest",
                "minecraft:bowl", "minecraft:wooden_*", "minecraft:stone_sword", "minecraft:stone_axe", "minecraft:stone_pickaxe",
                "minecraft:stone_shovel", "minecraft:stone_hoe", "imcraftprof:mesa_trabajo", "minecraft:crafting_table",
                "imcraftprof:trapo", "imcraftprof:tiras_tela", "minecraft:paper", "minecraft:book", "minecraft:white_bed",
                "minecraft:bread", "minecraft:wheat", "minecraft:hay_block", "minecraft:cooked_*", "minecraft:baked_potato",
                "minecraft:dried_kelp", "minecraft:smooth_stone", "minecraft:stone"))
            m.put(x, "basico");
        for (String x : List.of("minecraft:bone_meal", "minecraft:composter", "imcraftprof:biodigestor")) m.put(x, "huerto");
        for (String x : List.of("imcraftprof:carbonera", "minecraft:charcoal", "imcraftprof:ceniza")) m.put(x, "carbon");
        for (String x : List.of("imcraftprof:lejia", "imcraftprof:jabon", "imcraftprof:alambique", "imcraftprof:etanol", "imcraftprof:salitre",
                "minecraft:brewing_stand", "minecraft:fermented_spider_eye", "minecraft:glistering_melon_slice", "minecraft:magma_cream",
                "minecraft:blaze_powder", "minecraft:golden_carrot"))
            m.put(x, "quimica");
        for (String x : List.of("minecraft:gunpowder", "minecraft:tnt", "minecraft:tnt_minecart", "minecraft:fire_charge",
                "minecraft:firework_rocket", "minecraft:firework_star", "minecraft:end_crystal"))
            m.put(x, "explosivos");
        for (String x : List.of("imcraftprof:cal_viva", "imcraftprof:cemento", "minecraft:*concrete_powder", "minecraft:furnace",
                "minecraft:smoker", "minecraft:blast_furnace"))
            m.put(x, "albanileria");
        m.put("imcraftprof:revista_*", "basico");

        // recetas de las reglas viejas (ya no bloquean: dan el tema)
        d.por_revista.put("herreria", "herreria");
        d.por_revista.put("herreria_avanzada", "herreria_avanzada");
        d.por_revista.put("explosivos", "explosivos");
        d.por_revista.put("electronica", "electronica");
        d.por_revista.put("cocina", "cocina_elaborada");
        d.por_revista.put("caza", "pesca_caza");
        d.por_revista.put("mecanica", "mecanica");
        d.por_revista.put("medicina", "medicina");
        d.por_revista.put("armas", "armas");
        d.por_revista.put("refuerzos_1", "mecanica");
        d.por_revista.put("refuerzos_2", "mecanica");

        // 2) mesas
        d.mesas.put("fragua", "herreria");
        d.mesas.put("soldadura", "mecanica");
        d.mesas.put("taller_mecanico", "mecanica");
        d.mesas.put("banco_carpintero", "carpinteria");
        d.mesas.put("costura", "costura");
        d.mesas.put("cocina", "cocina");
        d.mesas.put("molino", "huerto");
        d.mesas.put("medicina", "medicina");
        d.mesas.put("banco_electronica", "electronica");
        d.mesas.put("banco_municion", "armas");

        // 3) mods enteros
        d.mods_primero.put("tacz", "armas");
        d.mods_primero.put("marbledsarsenal", "armas");
        d.mods_primero.put("firstaid", "medicina");
        d.mods_primero.put("vehicle_restored", "mecanica");

        // 4) palabras
        List<List<String>> p = d.palabras;
        p.add(l("electronica", "redstone", "repeater", "comparator", "piston", "observer", "redstone_lamp", "daylight_detector",
                "dispenser", "dropper", "lever", "tripwire_hook", "note_block", "clock", "compass", "target", "sculk_sensor", "generator",
                "battery", "circuit", "wire", "cable", "solar", "television", "tv", "radio", "computer"));
        p.add(l("mecanica", "rail", "minecart", "engine", "wheel", "wrench", "jack"));
        p.add(l("albanileria", "brick", "bricks", "stone", "cobblestone", "concrete", "terracotta", "glass", "pane", "mud", "tuff",
                "deepslate", "andesite", "diorite", "granite", "quartz", "sandstone", "wall", "flower_pot", "polished", "chiseled",
                "cut", "calcite", "basalt", "blackstone", "prismarine", "purpur"));
        p.add(l("herreria", "iron", "gold", "golden", "diamond", "netherite", "copper", "chain", "anvil", "bucket", "cauldron",
                "shears", "hopper", "bars", "nugget", "ingot", "steel", "titanium", "lightning_rod", "spyglass"));
        p.add(l("costura", "wool", "carpet", "banner", "leather", "saddle", "bundle", "item_frame", "painting", "curtain", "pillow",
                "cushion", "rug", "towel"));
        p.add(l("pesca_caza", "fishing_rod", "arrow", "bow", "crossbow", "trap", "net", "spear"));
        p.add(l("huerto", "dye", "seeds", "planter", "flower_box"));
        p.add(l("carpinteria", "planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "boat", "chest_boat", "barrel",
                "sign", "hanging_sign", "ladder", "bookshelf", "lectern", "table", "chair", "bed", "scaffolding", "button",
                "pressure_plate", "log", "wood", "crate", "shelf", "cabinet", "drawer", "desk", "bench", "stool", "sofa", "couch",
                "wardrobe", "nightstand", "counter", "beam", "post", "frame", "loom", "composter", "beehive", "barrel"));

        // 5) mods de muebles y decoración
        for (String ns : List.of("cfm", "refurbished_furniture", "pfm", "nfm", "handcrafted", "another_furniture", "furniture", "mcwdoors",
                "mcwwindows", "framedblocks", "assortedstorage", "doomsday_decoration", "zcraft_decorations", "the_last_day",
                "supplementaries", "engineersdecor"))
            d.mods.put(ns, "carpinteria");
        d.mods.put("steelhold", "herreria");
        d.mods.put("locks", "herreria");

        // Profesiones
        Map<String, List<String>> pr = d.profesiones;
        pr.put("carpintero", l("carpinteria"));
        pr.put("granjero", l("huerto", "cocina"));
        pr.put("lenador", l("carbon", "carpinteria"));
        pr.put("guardabosques", l("pesca_caza", "carbon"));
        pr.put("herrero", l("herreria", "carbon"));
        pr.put("mecanico", l("mecanica"));
        pr.put("reparador", l("mecanica", "electronica", "carpinteria"));
        pr.put("electricista", l("electronica"));
        pr.put("ingeniero", l("electronica", "mecanica", "albanileria"));
        pr.put("obrero", l("albanileria"));
        pr.put("chef", l("cocina", "cocina_elaborada"));
        pr.put("hamburguesas", l("cocina"));
        pr.put("doctor", l("medicina", "quimica"));
        pr.put("enfermero", l("medicina"));
        pr.put("pescador", l("pesca_caza"));
        pr.put("policia", l("armas"));
        pr.put("guardia", l("armas"));
        pr.put("veterano", l("armas", "explosivos"));
        // 5.19.2: el bombero ya no trae el tema de química (no cuadraba)
        return d;
    }

    // ------------------------------------------------------------------ carga

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile Data data;
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("imcraftprof-temas.json");
    }

    public static Data get() {
        if (data == null) reload();
        return data;
    }

    public static synchronized String reload() {
        Path path = file();
        CACHE.clear();
        CACHE_CAT.clear();
        try {
            Data d = null;
            if (Files.exists(path)) {
                try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    d = GSON.fromJson(r, Data.class);
                }
                if (d != null && d.version < VERSION) {
                    Files.copy(path, path.resolveSibling("imcraftprof-temas.v" + d.version + ".json"),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    d = null;
                }
            }
            if (d == null) {
                d = defaults();
                try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(d, w);
                }
            }
            data = d;
            return null;
        } catch (Exception ex) {
            ImcraftProfesiones.LOGGER.error("[ImCraft] No se pudo leer {}", path, ex);
            if (data == null) data = defaults();
            return ex.getMessage();
        }
    }

    public static Tema tema(String id) {
        Tema t = get().temas.get(id);
        return t != null ? t : get().temas.get("basico");
    }

    // ------------------------------------------------------------------ clasificar

    private static final Map<String, String> CACHE_CAT = new ConcurrentHashMap<>();

    /** La categoría (librito) de este objeto, o "" si no tiene. */
    public static String categoria(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null) return "";
        return CACHE_CAT.computeIfAbsent(rl.toString(), k -> {
            for (var e : get().categorias.entrySet())
                for (String pat : e.getValue().objetos) if (RecipeLock.matches(pat, st)) return e.getKey();
            return "";
        });
    }

    public static Categoria cat(String id) {
        return get().categorias.get(id);
    }

    /** El tema de lo que fabrica una receta. */
    public static String de(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null) return "basico";
        String id = rl.toString();
        String c = CACHE.get(id);
        if (c != null) return c;
        c = clasificar(st, rl);
        CACHE.put(id, c);
        return c;
    }

    private static String clasificar(ItemStack st, ResourceLocation rl) {
        Data d = get();
        for (var e : d.manual.entrySet()) if (RecipeLock.matches(e.getKey(), st)) return e.getValue();
        String cat = categoria(st);
        if (!cat.isEmpty() && d.categorias.get(cat) != null) return d.categorias.get(cat).tema;
        var reglas = com.imcraft.profesiones.config.KitConfig.get().recetas_bloqueadas;
        if (reglas != null) {
            for (var r : reglas) {
                String tema = r.revista == null ? null : d.por_revista.get(r.revista);
                if (tema == null) continue;
                for (String pat : r.objetos) if (RecipeLock.matches(pat, st)) return tema;
            }
        }
        Mesas.Mesa mesa = MesaReglas.mesaPara(st);
        if (mesa != null) {
            String t = d.mesas.get(mesa.id());
            if (t != null) return t;
        }
        String ns = rl.getNamespace();
        if (d.mods_primero.containsKey(ns)) return d.mods_primero.get(ns);
        String path = "_" + rl.getPath().replace('/', '_') + "_";
        for (List<String> fila : d.palabras) {
            if (fila.isEmpty()) continue;
            for (int i = 1; i < fila.size(); i++) if (coincide(path, fila.get(i))) return fila.get(0);
        }
        if (d.mods.containsKey(ns)) return d.mods.get(ns);
        if (st.getItem() instanceof TieredItem ti) {
            return ti.getTier() == Tiers.WOOD || ti.getTier() == Tiers.STONE ? "basico" : "herreria";
        }
        if (st.getItem() instanceof ArmorItem ai) return ai.getMaterial() == ArmorMaterials.LEATHER ? "costura" : "herreria";
        if (st.isEdible()) return "cocina";
        return "basico";
    }

    private static boolean coincide(String path, String p) {
        if (p.contains("+")) {
            for (String parte : p.split("\\+")) if (!coincide(path, parte)) return false;
            return true;
        }
        return path.contains("_" + p + "_") || path.contains("_" + p + "s_");
    }

    private Temas() {}
}
