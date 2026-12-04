package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetNbtFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agrega objetos de otros mods (First Aid, Tough As Nails, Refurbished Furniture, TaCZ, Vehicle Restored,
 * Marbled's Arsenal...) al botín de los muebles de las casas. Solo se agregan los que existen,
 * así no falla nada si falta un mod.
 */
public final class ModLoot {

    private record Drop(String id, int weight, int min, int max, String nbt) {}

    private static Drop d(String id, int weight) {
        return new Drop(id, weight, 1, 1, null);
    }

    private static Drop d(String id, int weight, int min, int max) {
        return new Drop(id, weight, min, max, null);
    }

    private static Drop gun(String gunId, int weight, int ammo) {
        return new Drop("tacz:modern_kinetic_gun", weight, 1, 1,
                "{GunId:\"" + gunId + "\",GunCurrentAmmoCount:" + ammo + ",GunFireMode:\"SEMI\",HasBulletInBarrel:1b}");
    }

    private static Drop ammo(String ammoId, int weight, int min, int max) {
        return new Drop("tacz:ammo", weight, min, max, "{AmmoId:\"" + ammoId + "\"}");
    }

    private static final String RF = "refurbished_furniture:";
    private static final String TAN = "toughasnails:";
    private static final String FA = "firstaid:";
    private static final String VR = "vehicle_restored:";
    private static final String P = ImcraftProfesiones.MODID + ":";

    /** Botín extra por tabla: (objetos, peso de "nada"). */
    private static final Map<String, List<Drop>> EXTRA = new HashMap<>();
    private static final Map<String, Integer> EMPTY = new HashMap<>();

    /** Agrega objetos a una tabla (si no existía, con 6 de "nada"). */
    private static void mas(String table, Drop... drops) {
        String id = table.contains("/") ? ImcraftProfesiones.MODID + ":" + table : ImcraftProfesiones.MODID + ":casa/" + table;
        List<Drop> l = new java.util.ArrayList<>(EXTRA.getOrDefault(id, List.of()));
        l.addAll(List.of(drops));
        EXTRA.put(id, l);
        EMPTY.putIfAbsent(id, 6);
    }

    static {
        // 4.4.0: medicinas, equipo de protección y limpieza
        mas("bano", d(P + "gotas_ojos", 2), d(P + "analgesicos", 2), d(P + "pomada_quemaduras", 1), d(P + "jabon", 2));
        mas("consultorio", d(P + "gotas_ojos", 2), d(P + "gotas_oidos", 2), d(P + "inhalador", 2), d(P + "antibioticos", 2),
                d(P + "pomada_quemaduras", 2), d(P + "analgesicos", 2), d(P + "ferula", 1), d(P + "complejo_b", 1),
                d(P + "guantes_latex", 2), d(P + "cubrebocas", 2), d(P + "bata", 1));
        mas("cocina", d(P + "manopla", 1), d(P + "delantal_cocina", 1), d(P + "jabon", 2), d(P + "te_tila", 1),
                d(P + "carbon_activado", 1));
        mas("bodega", d(P + "guantes_cuero", 2), d(P + "gafas_seguridad", 1), d(P + "cepillo_alambre", 1),
                d(P + "respirador", 1), d(P + "solvente", 1));
        mas("cochera", d(P + "guantes_nitrilo", 2), d(P + "gafas_seguridad", 1), d(P + "solvente", 2), d(P + "refacciones", 1),
                d(P + "orejeras", 1));
        mas("lavanderia", d(P + "jabon", 3), d(P + "trapo", 2, 1, 3));
        mas("edificio/hospital", d(P + "antibioticos", 2), d(P + "inhalador", 2), d(P + "gotas_ojos", 2), d(P + "ferula", 2),
                d(P + "instrumental", 1), d(P + "guantes_latex", 2));
        mas("edificio/hospital_farmacia", d(P + "gotas_ojos", 3), d(P + "gotas_oidos", 3), d(P + "inhalador", 3),
                d(P + "antibioticos", 3), d(P + "carbon_activado", 3), d(P + "analgesicos", 4), d(P + "complejo_b", 3),
                d(P + "pomada_quemaduras", 3), d(P + "te_tila", 2));
        mas("edificio/hospital_locker", d(P + "bata", 2), d(P + "guantes_latex", 3), d(P + "cubrebocas", 3));
        mas("edificio/hospital_quirofano", d(P + "instrumental", 3), d(P + "guantes_latex", 2), d(P + "ferula", 2));
        mas("edificio/ferreteria", d(P + "guantes_cuero", 3), d(P + "gafas_seguridad", 3), d(P + "orejeras", 2),
                d(P + "respirador", 2), d(P + "careta_soldar", 1), d(P + "careta_esmerilar", 1), d(P + "casco_minero", 1),
                d(P + "mandil_cuero", 1), d(P + "cepillo_alambre", 2), d(P + "hoja_sierra", 1), d(P + "cables", 2),
                d(P + "boquilla", 1), d(P + "resortes", 1), d(P + "dedal", 1));
        mas("edificio/gasolinera", d(P + "guantes_nitrilo", 2), d(P + "solvente", 2), d(P + "carbon_activado", 1));
        mas("edificio/supermercado", d(P + "jabon", 3), d(P + "te_tila", 2), d(P + "analgesicos", 2), d(P + "complejo_b", 1),
                d(P + "mejora_olla_expres", 1), d(P + "mejora_extintor_cocina", 1));
        // 4.5.0: mejoras de mesas (raras) y moldes
        mas("edificio/ferreteria", d(P + "mejora_tornillo_banco", 1), d(P + "mejora_juego_herramientas", 1),
                d(P + "mejora_lampara_trabajo", 1), d(P + "mejora_guarda_sierra", 1), d(P + "mejora_sierra_electrica", 1),
                d(P + "mejora_mesa_sujecion", 1), d(P + "mejora_multimetro", 1), d(P + "mejora_lupa_luz", 1),
                d(P + "molde_espada_metal", 1), d(P + "molde_hacha_metal", 1), d(P + "molde_lingote_metal", 1), d(P + "atizador", 1));
        mas("bodega", d(P + "mejora_fuelle", 1), d(P + "mejora_extractor_aserrin", 1), d(P + "molde_pico_barro", 1), d(P + "molde_placa_barro", 1));
        mas("cochera", d(P + "mejora_gato_hidraulico", 1), d(P + "mejora_compresor", 1), d(P + "mejora_extintor", 1),
                d(P + "mejora_soldadora_inversora", 1));
        mas("cocina", d(P + "mejora_campana_cocina", 1));
        mas("lavanderia", d(P + "mejora_carrete_grande", 1), d(P + "mejora_juego_agujas", 1), d(P + "mejora_maquina_coser", 1));
        mas("edificio/hospital_quirofano", d(P + "mejora_autoclave", 1), d(P + "mejora_lampara_quirurgica", 1),
                d(P + "mejora_bascula_precision", 1));
        // 4.14.0: libritos DIY (por categoría), videos VHS (por tema) y revistas
        String[] temas = {"huerto", "carbon", "carpinteria", "costura", "pesca_caza", "cocina", "cocina_elaborada", "albanileria", "herreria",
                "herreria_avanzada", "mecanica", "quimica", "electronica", "medicina", "explosivos", "armas"};
        for (String t : temas) {
            boolean dificil = t.equals("herreria_avanzada") || t.equals("explosivos") || t.equals("armas") || t.equals("medicina");
            mas("edificio/escuela", d(P + "vhs_" + t, 1));
            mas("edificio/videoclub", d(P + "vhs_" + t, dificil ? 2 : 4));
            mas("sala", d(P + "vhs_" + t, 1));
            mas("recamara", d(P + "vhs_" + t, 1));
        }
        String[] cats = {"abono", "tintes", "carbon_vegetal", "refuerzos_auto", "motores", "rieles", "diamante_netherita", "armaduras", "herramientas_metal", "cubetas", "municion", "armas_fuego", "tallado", "muebles", "puertas", "barcos", "escaleras", "cajas", "cuero", "telas", "pesca", "arcos", "pan", "guisos", "conservas", "ladrillos", "vidrio", "cemento", "hornos", "jabon", "etanol", "pociones", "polvora", "dinamita", "cohetes", "redstone", "pistones", "vendas", "medicamentos", "piedra"};
        for (String c : cats) {
            for (String tabla : new String[]{"sala", "recamara", "bodega", "cochera", "libros", "biblioteca", "oficina"})
                mas(tabla, d(P + "diy_" + c, 1));
            mas("edificio/libreria", d(P + "diy_" + c, 2));
            mas("edificio/escuela", d(P + "diy_" + c, 1));
        }
        mas("edificio/ferreteria", d(P + "diy_tallado", 2), d(P + "diy_muebles", 3), d(P + "diy_puertas", 3), d(P + "diy_cemento", 3), d(P + "diy_ladrillos", 2),
                d(P + "diy_redstone", 2), d(P + "diy_herramientas_metal", 2), d(P + "revista_carpinteria", 1), d(P + "revista_albanileria", 1));
        mas("edificio/granja", d(P + "diy_abono", 3), d(P + "diy_tintes", 2), d(P + "revista_huerto", 2));
        mas("edificio/libreria", d(P + "revista_huerto", 1), d(P + "revista_carbon", 1), d(P + "revista_carpinteria", 1),
                d(P + "revista_costura", 1), d(P + "revista_albanileria", 1), d(P + "revista_quimica", 1));
        mas("biblioteca", d(P + "revista_quimica", 1), d(P + "revista_costura", 1), d(P + "revista_carbon", 1));
        mas("lavanderia", d(P + "revista_costura", 1), d(P + "diy_telas", 2), d(P + "diy_jabon", 2));
        mas("cocina", d(P + "diy_pan", 2), d(P + "diy_guisos", 2));
        mas("edificio/hospital_farmacia", d(P + "revista_quimica", 1), d(P + "diy_vendas", 2));
        mas("cochera", d(P + "revista_carbon", 1), d(P + "diy_carbon_vegetal", 2), d(P + "diy_motores", 2), d(P + "diy_refuerzos_auto", 1));
        // 4.11.0: mangueras para sacar gasolina
        mas("cochera", d(P + "manguera", 2));
        mas("edificio/gasolinera", d(P + "manguera", 2));
        // 5.15.2: diésel para el generador armado (hasta que haya biodiésel) y garrafas vacías
        mas("edificio/gasolinera", d(P + "garrafa_diesel", 3), d(P + "garrafa", 2));
        mas("cochera", d(P + "garrafa_diesel", 1), d(P + "garrafa", 1));
        mas("edificio/reten", d(P + "garrafa_diesel", 2));
        // 5.15.3a: aceite usado de cocina (casas y el bar)
        mas("cocina", d(P + "aceite_usado", 3, 1, 2));
        mas("edificio/bar", d(P + "aceite_usado", 4, 2, 4));
        mas("edificio/ferreteria", d(P + "manguera", 1));
        // 4.9.0: revistas de refuerzos
        mas("edificio/ferreteria", d(P + "revista_refuerzos_1", 1));
        mas("cochera", d(P + "revista_refuerzos_1", 2), d(P + "revista_refuerzos_2", 1));
        mas("bodega", d(P + "revista_refuerzos_1", 1));
        mas("edificio/policia_armeria", d(P + "revista_refuerzos_2", 1));
        // 4.7.0: gases y electrodos
        mas("edificio/ferreteria", d(P + "electrodos", 2, 4, 12), d(P + "tanque_oxigeno", 1), d(P + "tanque_acetileno", 1),
                d(P + "tanque_gas", 1), d(P + "mejora_equipo_oxiacetileno", 1));
        mas("cochera", d(P + "electrodos", 2, 4, 8), d(P + "tanque_acetileno", 1), d(P + "tanque_gas", 1));
        mas("bodega", d(P + "electrodos", 1, 2, 6), d(P + "tanque_vacio", 1));
        mas("cocina", d(P + "tanque_gas", 2));
        // 5.5: sal de Butchery (si no está el mod, no sale)
        mas("cocina", d("butchery:salt", 2, 1, 3));
        mas("edificio/supermercado", d("butchery:salt", 3, 1, 4));
        // 5.8: latas y frascos (las llenas del botín se llenan al azar la primera vez que se revisan)
        mas("cocina", d(P + "lata_llena", 4, 1, 3), d(P + "frasco_lleno", 2, 1, 2), d(P + "abrelatas", 2), d(P + "frasco", 2, 1, 3),
                d(P + "lata_vacia", 1, 1, 4));
        mas("edificio/supermercado", d(P + "lata_llena", 6, 1, 4), d(P + "abrelatas", 2), d(P + "frasco", 2, 1, 4));
        mas("bodega", d(P + "lata_llena", 2, 1, 3), d(P + "frasco_lleno", 2, 1, 3));
        // 5.10: mejoras del molino y composta
        mas("edificio/granja", d(P + "mejora_criba", 2), d(P + "mejora_muelas_labradas", 1), d(P + "mejora_motor_molino", 1), d(P + "composta", 3, 2, 6));
        mas("edificio/ferreteria", d(P + "mejora_criba", 1), d(P + "mejora_motor_molino", 1), d(P + "mejora_cuchilla_molino", 1));
        mas("edificio/granja", d(P + "mejora_cuchilla_molino", 1));
        // 5.14.1: revista y librito de almacenes
        mas("edificio/ferreteria", d(P + "revista_almacenes", 2), d(P + "diy_almacenes", 2));
        mas("edificio/libreria", d(P + "revista_almacenes", 1), d(P + "diy_almacenes", 1));
        mas("bodega", d(P + "revista_almacenes", 1), d(P + "diy_almacenes", 1));
        mas("cochera", d(P + "diy_almacenes", 1));
        // 5.14.4: ratas (veneno solo de botín; la trampa también se hace)
        mas("edificio/ferreteria", d(P + "veneno_ratas", 3), d(P + "trampa_ratas", 2));
        mas("edificio/supermercado", d(P + "veneno_ratas", 2), d(P + "trampa_ratas", 1));
        mas("bodega", d(P + "veneno_ratas", 1), d(P + "trampa_ratas", 1));
        mas("cochera", d(P + "trampa_ratas", 1));
        // 5.8.1: revista y librito de conservas
        mas("cocina", d(P + "revista_conservas", 1), d(P + "diy_conservas", 2));
        mas("edificio/supermercado", d(P + "revista_conservas", 1));
        mas("edificio/libreria", d(P + "revista_conservas", 2));
        mas("edificio/hospital", d(P + "tanque_oxigeno", 2));
        mas("edificio/gasolinera", d(P + "tanque_gas", 3), d(P + "mejora_quemador_gas", 1));
        mas("edificio/policia_armeria", d(P + "mejora_bascula_polvora", 1), d(P + "mejora_prensa_progresiva", 1));
        // 4.19.0: energía casera
        mas("cochera", d(P + "alternador", 1), d(P + "bateria_auto", 2), d(P + "diy_energia", 1));
        mas("edificio/gasolinera", d(P + "alternador", 1), d(P + "bateria_auto", 3));
        mas("edificio/ferreteria", d(P + "diy_energia", 2), d(P + "regulador_carga", 1));
        mas("bodega", d(P + "bateria_auto", 1), d(P + "diy_energia", 1));
        // 5.13.1: mochilas (no hay tiendas de deporte ni bases militares: supermercado, motel y retén hacen las veces)
        String M = P + "mochila_";
        mas("edificio/escuela", d(M + "escolar", 2));
        mas("edificio/libreria", d(M + "escolar", 1));
        mas("recamara", d(M + "escolar", 1), d(M + "morral", 1));
        mas("edificio/supermercado", d(M + "hidratacion", 1), d(M + "termica", 1), d(M + "excursionista", 1));
        mas("edificio/bomberos", d(M + "hidratacion", 1), d(M + "medico", 1));
        mas("edificio/ferreteria", d(M + "herramientas", 1));
        mas("cochera", d(M + "herramientas", 1));
        mas("edificio/hospital", d(M + "medico", 1));
        mas("edificio/hospital_locker", d(M + "medico", 1));
        mas("edificio/bar", d(M + "termica", 1));
        mas("cocina", d(M + "termica", 1));
        mas("edificio/policia_locker", d(M + "policiaca", 2));
        mas("edificio/policia", d(M + "policiaca", 1));
        mas("edificio/reten", d(M + "policiaca", 1), d(M + "tactica", 1), d(M + "militar_grande", 1));
        mas("edificio/policia_armeria", d(M + "tactica", 1));
        mas("edificio/armas", d(M + "tactica", 1));
        mas("armeria", d(M + "tactica", 1));
        mas("edificio/motel", d(M + "excursionista", 1));
        mas("bodega", d(M + "lona", 1));
        // 5.13.3: bolsa de plástico negra y sábana (para envolver la mochila rota)
        mas("cocina", d(P + "bolsa_plastico", 3, 1, 3));
        mas("edificio/supermercado", d(P + "bolsa_plastico", 4, 1, 4));
        mas("bodega", d(P + "bolsa_plastico", 2, 1, 2));
        mas("recamara", d(P + "sabana", 3));
        mas("edificio/motel", d(P + "sabana", 3));
        mas("edificio/hospital", d(P + "sabana", 2));
        // 5.13.4: mejoras de mochila
        mas("edificio/ferreteria", d(P + "mosquetones", 2), d(P + "candado_mochila", 2), d(P + "linterna_tirante", 1), d(P + "tiras_reflejantes", 1));
        mas("bodega", d(P + "candado_mochila", 1), d(P + "mosquetones", 1));
        mas("cochera", d(P + "linterna_tirante", 1));
        mas("edificio/bomberos", d(P + "tiras_reflejantes", 2), d(P + "linterna_tirante", 1));
        mas("edificio/reten", d(P + "bolsa_molle", 2), d(P + "funda_camuflaje", 1), d(P + "portaarma", 1));
        mas("edificio/policia_armeria", d(P + "bolsa_molle", 1), d(P + "portaarma", 1));
        mas("edificio/supermercado", d(P + "bolsa_termica", 1), d(P + "portacantimplora", 1));
        mas("edificio/libreria", d(P + "compartimento_papeles", 1));
        // 5.13.5: pilas para la linterna
        mas("edificio/supermercado", d(P + "pilas", 3, 1, 4));
        mas("edificio/ferreteria", d(P + "pilas", 3, 1, 4));
        mas("cochera", d(P + "pilas", 1, 1, 2));
        mas("recamara", d(P + "pilas", 1, 1, 2));
    }

    private static void add(String table, int empty, Drop... drops) {
        String id = table.contains("/") ? ImcraftProfesiones.MODID + ":" + table : ImcraftProfesiones.MODID + ":casa/" + table;
        List<Drop> l = new java.util.ArrayList<>(List.of(drops));
        l.addAll(EXTRA.getOrDefault(id, List.of()));
        EXTRA.put(id, l);
        EMPTY.put(id, empty);
    }

    static {
        add("cocina", 10,
                d(RF + "cheese", 3), d(RF + "toast", 3), d(RF + "bread_slice", 4, 1, 3), d(RF + "sweet_berry_jam", 2),
                d(RF + "glow_berry_jam", 1), d(RF + "vegetable_pizza_slice", 2), d(RF + "meatlovers_pizza_slice", 2),
                d(RF + "wheat_flour", 2), d(RF + "sea_salt", 2), d(RF + "knife", 1), d(RF + "frying_pan", 1),
                d(RF + "spatula", 1), d(RF + "plate", 2), d(TAN + "purified_water_bottle", 3, 1, 2),
                d(TAN + "apple_juice", 2), d(TAN + "melon_juice", 1), d(TAN + "sweet_berry_juice", 1),
                d(TAN + "ice_cream", 1), d(P + "revista_cocina", 1), d(P + "libro_cocina_1", 1));
        add("comedor", 8,
                d(RF + "plate", 4, 1, 3), d(RF + "cheese_sandwich", 2), d(RF + "toast", 2),
                d(TAN + "purified_water_bottle", 2), d(TAN + "apple_juice", 2));
        add("bano", 8,
                d(FA + "bandage", 4, 1, 2), d(FA + "plaster", 4, 1, 3), d(FA + "painkillers", 2),
                d(TAN + "purified_water_bottle", 1));
        add("consultorio", 4,
                d(FA + "bandage", 5, 1, 3), d(FA + "plaster", 5, 1, 4), d(FA + "painkillers", 3), d(FA + "morphine", 2),
                d(FA + "morphine_injector", 1), d(FA + "adrenaline_injector", 1), d(FA + "defibrillator", 1),
                d(P + "revista_medicina", 2), d(P + "libro_primeros_auxilios_1", 2), d(P + "libro_primeros_auxilios_2", 1));
        add("recamara", 12,
                d(TAN + "empty_leather_canteen", 2), d(TAN + "wool_chestplate", 1), d(TAN + "wool_leggings", 1),
                d(FA + "plaster", 2), d(RF + "television_remote", 1), gun("tacz:m1911", 1, 0));
        add("sala", 12,
                d(RF + "television_remote", 2), d(RF + "package", 2), d(TAN + "purified_water_bottle", 1));
        add("oficina", 10,
                d(RF + "package", 3), d(P + "revista_electronica", 1), d(RF + "television_remote", 1),
                d(TAN + "thermometer", 1));
        add("bodega", 8,
                d(VR + "wrench", 2), d(VR + "jerry_can", 2), d("mcore:steel_nugget", 3, 1, 4), d("mcore:steel_scrap", 2, 1, 2),
                d("marbledsarsenal:rubber", 2, 1, 3), d(TAN + "empty_leather_canteen", 2), d(RF + "wrench", 1),
                d(P + "revista_herreria", 1));
        add("cochera", 6,
                d(VR + "jerry_can", 4), d(VR + "wrench", 3), d(VR + "hammer", 2), d(VR + "spray_can", 2),
                d(VR + "standard_wheel", 2), d(VR + "key", 1), d(VR + "circuit_board", 1), d(VR + "iron_small_engine", 1),
                d(VR + "traffic_cone", 1), d("mcore:steel_ingot", 1), d("mcore:steel_scrap", 3, 1, 3),
                d("marbledsarsenal:rubber", 3, 1, 4), d(P + "revista_mecanica", 2), d(P + "revista_herreria", 1));
        add("lavanderia", 8,
                d(TAN + "purified_water_bottle", 3, 1, 2), d(TAN + "wool_helmet", 1), d(TAN + "wool_boots", 1),
                d(TAN + "empty_leather_canteen", 2));
        add("biblioteca", 6,
                d(P + "revista_cocina", 1), d(P + "revista_medicina", 1), d(P + "revista_mecanica", 1),
                d(P + "revista_electronica", 1), d(P + "revista_caza", 1), d(P + "revista_herreria", 1));
        add("armeria", 3,
                gun("tacz:glock_17", 3, 0), gun("tacz:m1911", 3, 0), ammo("tacz:9mm", 4, 4, 17), ammo("tacz:45acp", 4, 4, 14),
d("marbledsarsenal:combat_helmet", 1), d("marbledsarsenal:black_plate_carrier_light", 1),
                d("marbledsarsenal:gas_mask_filter", 1), d("marbledsarsenal:armor_plate", 1), d(FA + "bandage", 2),
                d(P + "revista_armas", 2), d(P + "revista_explosivos", 1), d(P + "revista_caza", 1));
        // Estación de policía
        add("edificio/policia", 3,
                d(P + "ropa_policia_cabeza", 2), d(P + "ropa_policia_torso", 2), d(P + "ropa_policia_piernas", 2),
                d(P + "ropa_policia_pies", 2), d(FA + "bandage", 3, 1, 2), d(FA + "plaster", 2, 1, 3),
                d(P + "revista_armas", 1), d(P + "revista_medicina", 1), d(RF + "television_remote", 1),
                gun("tacz:glock_17", 1, 0), ammo("tacz:9mm", 2, 4, 17));
        add("edificio/policia_armeria", 2,
                gun("tacz:glock_17", 4, 0), gun("tacz:m1911", 3, 0), ammo("tacz:9mm", 6, 8, 34), ammo("tacz:45acp", 5, 7, 28),
                d("marbledsarsenal:riot_armor_helmet", 2), d("marbledsarsenal:riot_armor_chestplate", 2),
                d("marbledsarsenal:riot_armor_leggings", 2), d("marbledsarsenal:riot_armor_boots", 2),
                d("marbledsarsenal:swat_armor_helmet", 1), d("marbledsarsenal:swat_armor_chestplate", 1),
                d("marbledsarsenal:black_plate_carrier_light", 2), d("marbledsarsenal:combat_helmet", 2),
                d("marbledsarsenal:black_gp5_gas_mask", 1), d("marbledsarsenal:gas_mask_filter", 2),
                d(P + "revista_armas", 2), d(P + "revista_explosivos", 1), d(P + "libro_punteria_2", 1),
                d(P + "libro_punteria_3", 1), d(FA + "bandage", 2));
        add("edificio/policia_locker", 4,
                d(P + "ropa_policia_cabeza", 3), d(P + "ropa_policia_torso", 3), d(P + "ropa_policia_piernas", 3),
                d(P + "ropa_policia_pies", 3), d(TAN + "purified_water_bottle", 2), d(TAN + "empty_leather_canteen", 1),
                d(FA + "plaster", 2), d(P + "libro_combate_1", 1), d(P + "libro_punteria_1", 1));
        // Hospitales
        add("edificio/hospital", 4,
                d(FA + "bandage", 4, 1, 2), d(FA + "plaster", 4, 1, 3), d(FA + "painkillers", 2),
                d(P + "revista_medicina", 1), d(P + "libro_primeros_auxilios_1", 1), d(TAN + "purified_water_bottle", 2));
        add("edificio/hospital_farmacia", 2,
                d(FA + "bandage", 5, 1, 4), d(FA + "plaster", 5, 2, 5), d(FA + "painkillers", 5, 1, 3), d(FA + "morphine", 3),
                d(FA + "morphine_injector", 2), d(FA + "adrenaline_injector", 1), d(P + "revista_medicina", 2),
                d(P + "libro_primeros_auxilios_2", 1), d(TAN + "purified_water_bottle", 3, 1, 2));
        add("edificio/hospital_quirofano", 2,
                d(FA + "defibrillator", 3), d(FA + "morphine_injector", 3), d(FA + "adrenaline_injector", 3),
                d(FA + "morphine", 2), d(FA + "bandage", 3, 2, 4), d(P + "libro_primeros_auxilios_3", 2),
                d(P + "libro_primeros_auxilios_4", 1), d(P + "revista_medicina", 1), d(RF + "knife", 1));
        add("edificio/hospital_locker", 3,
                d(P + "ropa_medico_cabeza", 3), d(P + "ropa_medico_torso", 3), d(P + "ropa_medico_piernas", 3),
                d(P + "ropa_medico_pies", 3), d(FA + "plaster", 2), d(TAN + "purified_water_bottle", 2),
                d(TAN + "apple_juice", 1));
        // Edificios nuevos (las tablas base están en loot_tables/edificio/)
        add("edificio/ferreteria", 4,
                d(VR + "wrench", 3), d(VR + "hammer", 2), d("mcore:steel_scrap", 3, 1, 3), d("mcore:steel_nugget", 3, 1, 4),
                d("marbledsarsenal:rubber", 2, 1, 3), d(RF + "wrench", 2), d(P + "revista_herreria", 1), d(P + "revista_mecanica", 1),
                d(P + "revista_electronica", 1), d(P + "libro_tala_1", 1), d(P + "libro_mineria_1", 1));
        add("edificio/supermercado", 3,
                d(RF + "cheese", 3), d(RF + "toast", 3), d(RF + "bread_slice", 3, 1, 3), d(RF + "sweet_berry_jam", 2),
                d(RF + "wheat_flour", 2), d(RF + "sea_salt", 2), d(TAN + "purified_water_bottle", 4, 1, 2),
                d(TAN + "apple_juice", 2), d(TAN + "melon_juice", 1), d(TAN + "sweet_berry_juice", 1), d(P + "revista_cocina", 1));
        add("edificio/supermercado_refri", 3,
                d(TAN + "apple_juice", 3), d(TAN + "melon_juice", 2), d(TAN + "sweet_berry_juice", 2), d(TAN + "ice_cream", 2),
                d(RF + "cheese", 2), d(TAN + "purified_water_bottle", 3, 1, 2));
        add("edificio/gasolinera", 3,
                d(VR + "jerry_can", 6), d(VR + "spray_can", 1), d(VR + "key", 1), d(VR + "wrench", 1), d(VR + "traffic_cone", 1),
                d(TAN + "purified_water_bottle", 3, 1, 2), d(TAN + "apple_juice", 2), d(P + "revista_mecanica", 1));
        add("edificio/escuela", 4,
                d(P + "revista_cocina", 1), d(P + "revista_medicina", 1), d(P + "revista_electronica", 1),
                d(P + "revista_caza", 1), d(P + "libro_atletismo_1", 2), d(P + "libro_agricultura_1", 1),
                d(P + "libro_costura_1", 1), d(TAN + "purified_water_bottle", 1));
        add("edificio/iglesia", 6,
                d(TAN + "purified_water_bottle", 3, 1, 2), d(FA + "bandage", 2), d(FA + "plaster", 1));
        add("edificio/bar", 3,
                d(RF + "vegetable_pizza_slice", 3), d(RF + "meatlovers_pizza_slice", 3), d(RF + "cheese_sandwich", 2),
                d(TAN + "apple_juice", 2), d(TAN + "melon_juice", 1), d(TAN + "purified_water_bottle", 3, 1, 2),
                d(P + "revista_cocina", 1), d(P + "libro_cocina_1", 1));
        add("edificio/motel", 6,
                d(TAN + "empty_leather_canteen", 2), d(RF + "television_remote", 2), d(FA + "plaster", 1),
                d(TAN + "wool_chestplate", 1), gun("tacz:m1911", 1, 0));
        add("edificio/bomberos", 3,
                d(P + "ropa_bombero_cabeza", 2), d(P + "ropa_bombero_torso", 2), d(P + "ropa_bombero_piernas", 2),
                d(P + "ropa_bombero_pies", 2), d(FA + "bandage", 3, 1, 2), d(FA + "plaster", 2, 1, 3),
                d(TAN + "purified_water_bottle", 2), d(P + "libro_primeros_auxilios_1", 1));
        add("edificio/granja", 4,
                d(P + "ropa_granjero_cabeza", 1), d(P + "ropa_granjero_torso", 1), d(P + "ropa_granjero_piernas", 1),
                d(P + "ropa_granjero_pies", 1), d(TAN + "apple_juice", 1), d(P + "revista_caza", 1),
                d(P + "libro_agricultura_1", 2));
        add("edificio/videoclub", 5,
                d(RF + "television_remote", 3), d(RF + "package", 2));
        add("edificio/libreria", 3,
                d(P + "revista_cocina", 2), d(P + "revista_medicina", 2), d(P + "revista_mecanica", 2),
                d(P + "revista_electronica", 2), d(P + "revista_caza", 2), d(P + "revista_herreria", 2),
                d(P + "revista_armas", 1), d(P + "revista_explosivos", 1), d(P + "revista_herreria_avanzada", 1));
        add("edificio/carcel", 4,
                d(P + "ropa_guardia_cabeza", 2), d(P + "ropa_guardia_torso", 2), d(P + "ropa_guardia_piernas", 2),
                d(P + "ropa_guardia_pies", 2), d(FA + "bandage", 2), d(P + "libro_combate_1", 1));
        add("edificio/reten", 2,
                gun("tacz:glock_17", 2, 0), gun("tacz:m1911", 2, 0), ammo("tacz:9mm", 4, 8, 34), ammo("tacz:45acp", 3, 7, 28),
                d("marbledsarsenal:desert_military_armor_helmet", 2), d("marbledsarsenal:desert_military_armor_chestplate", 2),
                d("marbledsarsenal:desert_military_armor_leggings", 2), d("marbledsarsenal:desert_military_armor_boots", 2),
                d("marbledsarsenal:combat_helmet", 2), d("marbledsarsenal:olive_combat_helmet", 1),
                d("marbledsarsenal:black_plate_carrier_light", 1), d("marbledsarsenal:armor_plate", 2),
                d(FA + "bandage", 3, 1, 3), d(FA + "morphine", 1), d(TAN + "purified_water_bottle", 3, 1, 2),
                d(P + "revista_armas", 1), d(P + "revista_explosivos", 1), d(P + "libro_punteria_2", 1));
        add("edificio/armas", 2,
                gun("tacz:glock_17", 4, 0), gun("tacz:m1911", 4, 0), ammo("tacz:9mm", 6, 8, 34), ammo("tacz:45acp", 6, 7, 28),
                d("marbledsarsenal:combat_helmet", 1), d("marbledsarsenal:black_plate_carrier_light", 1),
                d(P + "revista_armas", 2), d(P + "revista_caza", 1), d(P + "libro_punteria_1", 2), d(P + "libro_punteria_2", 1));
        add("laboratorio", 4,
                d(FA + "painkillers", 2), d(FA + "morphine", 1), d(P + "revista_medicina", 1), d(P + "revista_explosivos", 1));
    }

    public static void inject(LootTableLoadEvent event) {
        String name = event.getName().toString();
        List<Drop> drops = EXTRA.get(name);
        if (drops == null) return;
        LootPool.Builder pool = LootPool.lootPool().name(ImcraftProfesiones.MODID + "_mods")
                .setRolls(UniformGenerator.between(1, 2));
        int added = 0;
        for (Drop drop : drops) {
            if (drop.weight() <= 0) continue;
            Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(drop.id()));
            if (item == null || item == Items.AIR) continue;
            LootPoolSingletonContainer.Builder<?> entry = LootItem.lootTableItem(item).setWeight(drop.weight());
            if (drop.max() > 1) {
                entry.apply(SetItemCountFunction.setCount(UniformGenerator.between(drop.min(), drop.max())));
            }
            if (drop.nbt() != null) {
                try {
                    CompoundTag tag = TagParser.parseTag(drop.nbt());
                    entry.apply(SetNbtFunction.setTag(tag));
                } catch (Exception ignored) {
                    continue;
                }
            }
            pool.add(entry);
            added++;
        }
        if (added == 0) return;
        pool.add(EmptyLootItem.emptyItem().setWeight(EMPTY.getOrDefault(name, 8)));
        event.getTable().addPool(pool.build());
    }

    private ModLoot() {}
}
