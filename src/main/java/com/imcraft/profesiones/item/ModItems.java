package com.imcraft.profesiones.item;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Book;
import com.imcraft.profesiones.data.Books;
import com.imcraft.profesiones.data.Magazines;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.data.Outfits;
import com.imcraft.profesiones.outfit.NeedleItem;
import com.imcraft.profesiones.outfit.OutfitArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de objetos: libros de habilidad y ropa. */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ImcraftProfesiones.MODID);

    /** Trapo: se obtiene rasgando ropa; sirve para parchar y para vendas. */
    public static final RegistryObject<Item> TRAPO = ITEMS.register("trapo",
            () -> new LimpiezaItem(LimpiezaItem.Modo.LIMPIAR, true, new Item.Properties()));
    /** 5.15.0: multímetro (cuenta de potencia de la zona). */
    public static final RegistryObject<Item> MULTIMETRO = ITEMS.register("multimetro", () -> new MultimetroItem(new Item.Properties().stacksTo(1)));
    /** Aguja: repara ropa con trapo + hilo. */
    public static final RegistryObject<Item> AGUJA = ITEMS.register("aguja",
            () -> new NeedleItem(new Item.Properties().durability(64)));

    /** Diario de supervivencia: guarda tu progreso para recuperarlo al morir. */
    public static final RegistryObject<Item> DIARIO = ITEMS.register("diario",
            () -> new JournalItem(new Item.Properties().stacksTo(1)));

    /** Revistas: clave = id de la revista ("herreria"); el objeto es "revista_herreria". */
    public static final Map<String, RegistryObject<Item>> MAGAZINES = new LinkedHashMap<>();

    /** Clave: id del libro ("combate_1"). */
    public static final Map<String, RegistryObject<Item>> BOOKS = new LinkedHashMap<>();

    /** Clave: id del objeto de ropa ("ropa_bombero_torso"). */
    public static final Map<String, RegistryObject<Item>> OUTFIT_PIECES = new LinkedHashMap<>();

    /** Mejoras de las mesas. Clave: id de la mejora ("crisol"). */
    public static final Map<String, RegistryObject<Item>> MEJORAS = new LinkedHashMap<>();
    /** Piezas de la fragua. Clave: forma ("espada"). */
    public static final Map<String, RegistryObject<Item>> PIEZAS = new LinkedHashMap<>();
    /** Moldes. Clave: "espada_barro", "espada_metal"... */
    public static final Map<String, RegistryObject<Item>> MOLDES = new LinkedHashMap<>();
    public static RegistryObject<Item> ESCORIA, ATIZADOR, CLAVOS, REMACHES, VARILLA_DELGADA, ELECTRODOS, FUNDENTE;
    public static final Map<String, RegistryObject<Item>> REFUERZOS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> CHASIS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> DIY = new LinkedHashMap<>(), VHS = new LinkedHashMap<>();
    public static RegistryObject<Item> MANGO_CORTO, MANGO_LARGO, MANGO_FORRADO;
    /** 5.0: duela de arco, culata de ballesta y tendón (se saca al destazar). */
    public static RegistryObject<Item> DUELA, CULATA, TENDON;
    public static RegistryObject<Item> COMIDA_PODRIDA, BASCULA, ROCA_SALINA_MOLIDA, BRUJULA_SAL;
    /** 5.8: enlatar. */
    /** 5.10: composta (abono lento con calidad). */
    public static RegistryObject<Item> COMPOSTA;
    public static RegistryObject<Item> FRASCO, LATA_VACIA, LATA_ABIERTA, ABRELATAS, FRASCO_LLENO, LATA_LLENA;
    /** 5.1: vara de caña y tela acolchada (forro de armadura). */
    public static RegistryObject<Item> VARA, ACOLCHADO;
    /** 5.2: mango de hueso, cuerda de fibra y piedra de afilar. */
    public static RegistryObject<Item> MANGO_HUESO, CUERDA_FIBRA, PIEDRA_AFILAR;
    /** 4.23: cabezas de herramienta de madera y piedra, por "<mat>_<forma>" (madera_pico, pedernal_hacha...). */
    public static final Map<String, RegistryObject<Item>> CABEZAS = new LinkedHashMap<>();

    /** Armas nuevas (4.24). Clave: id ("machete_hierro", "lanza_madera", "garrote"). */
    public static final Map<String, RegistryObject<Item>> ARMAS = new LinkedHashMap<>();
    /** Restos de la Promesa, uno por tipo (clave = la de Rareza.tipoClave). */
    public static final Map<String, RegistryObject<Item>> RESTOS = new LinkedHashMap<>();
    public static RegistryObject<Item> CHATARRA, ALAMBRE_COBRE, DESARMADOR, CIZALLA, SOPLETE, MANGUERA;
    public static RegistryObject<Item> ETANOL, CENIZA, LEJIA, SEBO, CAL_VIVA, CEMENTO, SALITRE, AZUFRE;
    public static RegistryObject<Item> TANQUE_VACIO, TANQUE_OXIGENO, TANQUE_ACETILENO, TANQUE_GAS, CARBURO;

    /** 5.13.0: retales por material ("mezclilla", "lona", "militar", "nylon", "cuero"; el de tela es el TRAPO). */
    public static final Map<String, RegistryObject<Item>> RETALES = new LinkedHashMap<>();

    /** Medicinas para los padecimientos. Clave: id. */
    public static final Map<String, RegistryObject<Item>> MEDICINAS = new LinkedHashMap<>();

    /** Limpieza y repuestos de las mesas. Clave: id. */
    public static final Map<String, RegistryObject<Item>> MANTENIMIENTO = new LinkedHashMap<>();

    /** Equipo de protección (Curios). Clave: id ("guantes_cuero"). */
    public static final Map<String, RegistryObject<Item>> PROTECCION = new LinkedHashMap<>();

    static {
        for (com.imcraft.profesiones.data.MejorasMesa.Mejora mj : com.imcraft.profesiones.data.MejorasMesa.TODAS) {
            MEJORAS.put(mj.id(), ITEMS.register(mj.itemId(), () -> new MejoraItem(mj, new Item.Properties())));
        }
        for (String forma : com.imcraft.profesiones.data.Fragua.FORMAS.keySet()) {
            if (com.imcraft.profesiones.data.Fragua.PIEZA.containsKey(forma)) {
                PIEZAS.put(forma, ITEMS.register("pieza_" + forma, () -> new PiezaItem(forma, new Item.Properties())));
            }
            MOLDES.put(forma + "_barro", ITEMS.register("molde_" + forma + "_barro", () -> new MoldeItem(forma, false, new Item.Properties())));
            MOLDES.put(forma + "_metal", ITEMS.register("molde_" + forma + "_metal", () -> new MoldeItem(forma, true, new Item.Properties())));
        }
        ESCORIA = ITEMS.register("escoria", () -> new Item(new Item.Properties()));
        CLAVOS = ITEMS.register("clavos", () -> new Item(new Item.Properties()));
        REMACHES = ITEMS.register("remaches", () -> new Item(new Item.Properties()));
        VARILLA_DELGADA = ITEMS.register("varilla_delgada", () -> new Item(new Item.Properties()));
        ELECTRODOS = ITEMS.register("electrodos", () -> new ElectrodoItem(new Item.Properties()));
        TANQUE_VACIO = ITEMS.register("tanque_vacio", () -> new Item(new Item.Properties().stacksTo(4)));
        TANQUE_OXIGENO = ITEMS.register("tanque_oxigeno", () -> new TanqueItem("oxigeno", new Item.Properties()));
        TANQUE_ACETILENO = ITEMS.register("tanque_acetileno", () -> new TanqueItem("acetileno", new Item.Properties()));
        TANQUE_GAS = ITEMS.register("tanque_gas", () -> new TanqueItem("gas", new Item.Properties()));
        CARBURO = ITEMS.register("carburo_calcio", () -> new Item(new Item.Properties()));
        for (com.imcraft.profesiones.data.Refuerzos.Pieza pz : com.imcraft.profesiones.data.Refuerzos.PIEZAS.values()) {
            REFUERZOS.put(pz.id(), ITEMS.register(pz.id(), () -> new RefuerzoItem(pz, new Item.Properties())));
        }
        CHASIS.put("chasis_compacto", ITEMS.register("chasis_compacto", () -> new ChasisItem("8 tubos + 6 placas + 24 electrodos", new Item.Properties())));
        CHASIS.put("chasis_deportivo", ITEMS.register("chasis_deportivo", () -> new ChasisItem("10 tubos + 8 placas + 32 electrodos", new Item.Properties())));
        CHASIS.put("chasis_todoterreno", ITEMS.register("chasis_todoterreno", () -> new ChasisItem("14 tubos + 10 placas + 40 electrodos", new Item.Properties())));
        CHASIS.put("chasis_minibus", ITEMS.register("chasis_minibus", () -> new ChasisItem("20 tubos + 16 placas + 56 electrodos", new Item.Properties())));
        MANGUERA = ITEMS.register("manguera", () -> new HerramientaDesarmeItem("Saca gasolina de un auto: clic derecho con un bidón en el inventario",
                new Item.Properties().durability(40)));
        ETANOL = ITEMS.register("etanol", () -> new EtanolItem(new Item.Properties()));
        CENIZA = ITEMS.register("ceniza", () -> new Item(new Item.Properties()));
        LEJIA = ITEMS.register("lejia", () -> new Item(new Item.Properties().stacksTo(16).craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE)));
        SEBO = ITEMS.register("sebo", () -> new Item(new Item.Properties()));
        CAL_VIVA = ITEMS.register("cal_viva", () -> new Item(new Item.Properties()));
        CEMENTO = ITEMS.register("cemento", () -> new Item(new Item.Properties()));
        SALITRE = ITEMS.register("salitre", () -> new Item(new Item.Properties()));
        AZUFRE = ITEMS.register("azufre", () -> new Item(new Item.Properties()));
        for (var e : com.imcraft.profesiones.data.Temas.defaults().temas.entrySet()) {
            if (e.getValue().dificultad <= 0) continue;
            String tema = e.getKey();
            VHS.put(tema, ITEMS.register("vhs_" + tema, () -> new VhsItem(tema, new Item.Properties())));
        }
        for (String cat : com.imcraft.profesiones.data.Temas.categoriasDefecto().keySet()) {
            DIY.put(cat, ITEMS.register("diy_" + cat, () -> new LibritoItem(cat, new Item.Properties())));
        }
        for (String t : new String[]{"sword", "axe", "pickaxe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots",
                "bow", "crossbow", "shield", "fishing_rod"})
            RESTOS.put(t, ITEMS.register("restos_" + t, () -> new RestosItem(new Item.Properties())));
        MANGO_CORTO = ITEMS.register("mango_corto", () -> new MangoItem("corto", new Item.Properties()));
        MANGO_LARGO = ITEMS.register("mango_largo", () -> new MangoItem("largo", new Item.Properties().stacksTo(16)));
        MANGO_FORRADO = ITEMS.register("mango_forrado", () -> new MangoItem("forrado", new Item.Properties()));
        DUELA = ITEMS.register("duela", () -> new TallaItem("duela", new Item.Properties().stacksTo(16)));
        CULATA = ITEMS.register("culata", () -> new TallaItem("culata", new Item.Properties().stacksTo(16)));
        TENDON = ITEMS.register("tendon", () -> new Item(new Item.Properties()));
        COMIDA_PODRIDA = ITEMS.register("comida_echada_a_perder", () -> new Item(new Item.Properties()));
        BASCULA = ITEMS.register("bascula", () -> new BasculaItem(new Item.Properties().stacksTo(1)));
        ROCA_SALINA_MOLIDA = ITEMS.register("roca_salina_molida", () -> new Item(new Item.Properties()));
        BRUJULA_SAL = ITEMS.register("brujula_sal", () -> new BrujulaSalItem(new Item.Properties().durability(100)));
        COMPOSTA = ITEMS.register("composta", () -> new CompostaItem(new Item.Properties()));
        for (String m : new String[]{"mezclilla", "lona", "militar", "nylon", "cuero"})
            RETALES.put(m, ITEMS.register("retal_" + m, () -> new Item(new Item.Properties())));
        FRASCO = ITEMS.register("frasco", () -> new Item(new Item.Properties().stacksTo(16)));
        LATA_VACIA = ITEMS.register("lata_vacia", () -> new Item(new Item.Properties()));
        LATA_ABIERTA = ITEMS.register("lata_abierta", () -> new Item(new Item.Properties()));
        ABRELATAS = ITEMS.register("abrelatas", () -> new Item(new Item.Properties().durability(100)));
        FRASCO_LLENO = ITEMS.register("frasco_lleno", () -> new EnlatadoItem(false, new Item.Properties().stacksTo(16)));
        LATA_LLENA = ITEMS.register("lata_llena", () -> new EnlatadoItem(true, new Item.Properties().stacksTo(16)));
        VARA = ITEMS.register("vara", () -> new TallaItem("vara", new Item.Properties().stacksTo(16)));
        ACOLCHADO = ITEMS.register("acolchado", () -> new Item(new Item.Properties()));
        MANGO_HUESO = ITEMS.register("mango_hueso", () -> new MangoItem("hueso", new Item.Properties().stacksTo(16)));
        CUERDA_FIBRA = ITEMS.register("cuerda_fibra", () -> new Item(new Item.Properties()));
        PIEDRA_AFILAR = ITEMS.register("piedra_afilar", () -> new Item(new Item.Properties().durability(64)));
        for (String mat : new String[]{"madera", "pedernal", "piedra"})
            for (String forma : new String[]{"espada", "hacha", "pico", "pala", "azada"})
                CABEZAS.put(mat + "_" + forma, ITEMS.register("cabeza_" + mat + "_" + forma,
                        () -> new CabezaItem(mat, forma, new Item.Properties().stacksTo(16))));
        for (String tipo : ArmaItem.TIPOS_METAL)
            for (String metal : ArmaItem.METALES)
                ARMAS.put(tipo + "_" + metal, ITEMS.register(tipo + "_" + metal, () -> new ArmaItem(tipo, metal, new Item.Properties())));
        ARMAS.put("lanza_madera", ITEMS.register("lanza_madera", () -> new ArmaItem("lanza", "madera", new Item.Properties())));
        ARMAS.put("lanza_pedernal", ITEMS.register("lanza_pedernal", () -> new ArmaItem("lanza", "pedernal", new Item.Properties())));
        ARMAS.put("garrote", ITEMS.register("garrote", () -> new ArmaItem("garrote", "madera", new Item.Properties())));
        CHATARRA = ITEMS.register("chatarra", () -> new Item(new Item.Properties()));
        ALAMBRE_COBRE = ITEMS.register("alambre_cobre", () -> new Item(new Item.Properties()));
        DESARMADOR = ITEMS.register("desarmador", () -> new HerramientaDesarmeItem("Aparatos, lámparas y electrónica", new Item.Properties().durability(160)));
        CIZALLA = ITEMS.register("cizalla", () -> new HerramientaDesarmeItem("Rejas, lockers, láminas y lo de metal", new Item.Properties().durability(220)));
        SOPLETE = ITEMS.register("soplete", () -> new HerramientaDesarmeItem("Corta lo grueso: cajas fuertes, yunques, máquinas. Gasta oxígeno y acetileno", new Item.Properties().durability(300)));
        FUNDENTE = ITEMS.register("fundente", () -> new Item(new Item.Properties()));
        ATIZADOR = ITEMS.register("atizador", () -> new LimpiezaItem(LimpiezaItem.Modo.LIMPIAR, false, new Item.Properties().durability(64)));
        for (com.imcraft.profesiones.data.Tratamientos.Medicina m : com.imcraft.profesiones.data.Tratamientos.MEDICINAS) {
            MEDICINAS.put(m.id(), ITEMS.register(m.id(), () -> new MedicinaItem(m, new Item.Properties().stacksTo(16))));
        }
        MANTENIMIENTO.put("cepillo_alambre", ITEMS.register("cepillo_alambre",
                () -> new LimpiezaItem(LimpiezaItem.Modo.LIMPIAR, false, new Item.Properties().durability(40))));
        for (String id : new String[]{"jabon", "solvente"}) {
            MANTENIMIENTO.put(id, ITEMS.register(id, () -> new LimpiezaItem(LimpiezaItem.Modo.LIMPIAR, true, new Item.Properties().stacksTo(16))));
        }
        for (String id : new String[]{"hoja_sierra", "ladrillo_refractario", "boquilla", "refacciones", "quemador",
                "instrumental", "cables", "resortes", "agujas_maquina"}) {
            MANTENIMIENTO.put(id, ITEMS.register(id, () -> new LimpiezaItem(LimpiezaItem.Modo.REPARAR, true, new Item.Properties().stacksTo(16))));
        }
        for (com.imcraft.profesiones.data.Proteccion.Pieza pz : com.imcraft.profesiones.data.Proteccion.PIEZAS) {
            PROTECCION.put(pz.id(), ITEMS.register(pz.id(), () -> new ProteccionItem(pz, new Item.Properties())));
        }
        for (Book b : Books.all()) {
            Rarity rarity = b.volume <= 2 ? Rarity.COMMON : b.volume == 3 ? Rarity.UNCOMMON : b.volume == 4 ? Rarity.RARE : Rarity.EPIC;
            BOOKS.put(b.id, ITEMS.register("libro_" + b.id,
                    () -> new SkillBookItem(b, new Item.Properties().stacksTo(1).rarity(rarity))));
        }
        for (Magazines.Magazine m : Magazines.ALL) {
            MAGAZINES.put(m.id(), ITEMS.register("revista_" + m.id(),
                    () -> new MagazineItem(m, new Item.Properties().stacksTo(16))));
        }
        for (Outfit o : Outfits.all()) {
            for (int i = 0; i < 4; i++) {
                final int piece = i;
                String id = o.itemId(piece);
                OUTFIT_PIECES.put(id, ITEMS.register(id,
                        () -> new OutfitArmorItem(o, piece, new Item.Properties())));
            }
        }
    }

    public static Item book(String bookId) {
        return BOOKS.get(bookId).get();
    }

    public static Item outfitPiece(Outfit outfit, int piece) {
        return OUTFIT_PIECES.get(outfit.itemId(piece)).get();
    }

    private ModItems() {}
}
