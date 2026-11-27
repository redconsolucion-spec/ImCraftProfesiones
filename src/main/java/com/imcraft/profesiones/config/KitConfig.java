package com.imcraft.profesiones.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.data.Outfits;
import com.imcraft.profesiones.data.Professions;
import com.imcraft.profesiones.outfit.OutfitHelper;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

/**
 * Kits configurables: config/imcraftprof-kits.json.
 * Si el archivo no existe se crea con los valores por defecto. Los objetos de mods que
 * no estén instalados simplemente se saltan.
 */
public final class KitConfig {

    // ------------------------------------------------------------ estructura del JSON

    /** Un objeto: id, cantidad y NBT opcional (formato de /give). */
    public static final class Entry {
        public String item;
        public int cantidad = 1;
        public String nbt;

        public Entry() {}

        Entry(String item, int cantidad, String nbt) {
            this.item = item;
            this.cantidad = cantidad;
            this.nbt = nbt;
        }
    }

    /** Lo que recibe una profesión. */
    public static final class Kit {
        /** Conjunto de ropa de este mod ("civil", "bombero"...) o "" para ninguno. */
        public String ropa = "";
        /** Piezas de ropa/armadura de cualquier mod que se ponen encima (reemplazan esa parte). */
        public List<Entry> equipar = new ArrayList<>();
        /** Objetos que se dan al inventario. */
        public List<Entry> objetos = new ArrayList<>();
        /** Revistas que la profesión ya conoce (recetas aprendidas desde el inicio). */
        public List<String> revistas = new ArrayList<>();
    }

    /**
     * Un grupo de recetas bloqueadas. Se desbloquea leyendo la revista O teniendo el nivel de habilidad
     * (o ambas cosas si "necesita_ambos" es true).
     */
    public static final class RecipeRule {
        public String nombre = "";
        /** IDs del objeto resultante. Acepta * (ej. "vehicle_restored:*_engine") y tags con # (ej. "#forge:tools"). */
        public List<String> objetos = new ArrayList<>();
        public String revista = "";
        public String habilidad = "";
        public int nivel = 0;
        public boolean necesita_ambos = false;
    }

    /** Ropa con la que pueden aparecer los zombies. */
    public static final class ZombieOutfit {
        public int peso = 1;
        /** Conjunto de este mod, o vacío si se usan "piezas". */
        public String ropa = "";
        /** IDs de piezas de otros mods (cabeza, torso, piernas, pies en cualquier orden). */
        public List<String> piezas = new ArrayList<>();
        /** "civil" o "uniforme". Vacío: se deduce (la ropa civil del mod es civil; lo demás, uniforme). */
        public String tipo = "";

        public boolean isUniform() {
            if ("uniforme".equalsIgnoreCase(tipo)) return true;
            if ("civil".equalsIgnoreCase(tipo)) return false;
            return ropa == null || ropa.isEmpty() || !CIVIL_OUTFITS.contains(ropa);
        }
    }

    /** Conjuntos del mod que cuentan como ropa de calle. */
    public static final java.util.Set<String> CIVIL_OUTFITS = java.util.Set.of(
            "civil", "casual", "oficinista", "deportivo", "motociclista", "invierno", "hawaiano");

    /** Ajustes generales (como el sandbox de PZ). */
    public static final class Ajustes {
        /** Multiplica la experiencia de habilidades que ganan todos. */
        public double multiplicador_experiencia = 1.0;
        /** Experiencia para subir cada nivel de habilidad (10 valores, del 1 al 10). */
        public List<Integer> experiencia_por_nivel = new ArrayList<>(java.util.Arrays.stream(
                com.imcraft.profesiones.data.Skills.DEFAULT_XP_PER_LEVEL).boxed().toList());
        /** Multiplica la experiencia normal de Minecraft (la barra verde). */
        public double multiplicador_experiencia_minecraft = 1.0;
        /** Multiplica los bonos pequeños de los libros. */
        public double multiplicador_bonos_libros = 1.0;
        /** Multiplica los bonos de profesiones y rasgos. */
        public double multiplicador_bonos_rasgos = 1.0;
        /** Si es true, el libro desaparece al leerlo. */
        public boolean libros_se_gastan = false;
        /** Activa los bloqueos por nivel (minerales, armas, cosechas, pesca). */
        public boolean bloqueos_por_nivel = true;
        /** Parte de la experiencia anotada que recupera el diario (1.0 = toda). */
        public double diario_porcentaje = 1.0;
        /** Al morir: se pierden las habilidades. */
        public boolean morir_pierde_habilidades = true;
        /** Al morir: se vuelve a elegir profesión y rasgos (como un personaje nuevo de PZ). */
        public boolean morir_elige_profesion = true;
        /** Al morir: se olvidan los libros leídos. */
        public boolean morir_pierde_libros = true;
        /** Activa las recetas bloqueadas ("recetas_bloqueadas"). */
        public boolean recetas_bloqueadas_activas = true;
        /** Si es true, la revista desaparece al leerla. */
        public boolean revistas_se_gastan = false;
        /** Al morir: se olvidan las revistas leídas. */
        public boolean morir_pierde_recetas = true;

        /** Zombies: probabilidad de aparecer vestidos (0 a 1). */
        public double zombies_vestidos = 0.7;
        /** Zombies vestidos: probabilidad de llevar un uniforme completo (policía, bombero, militar...). */
        public double zombies_uniforme = 0.08;
        /** Zombies con ropa civil: probabilidad de llevar cada pieza. */
        public double zombies_pieza_civil = 0.75;
        /** Estado de la ropa de los zombies: mínimo y máximo (0 = destruida, 1 = nueva). */
        public double zombies_estado_min = 0.15;
        public double zombies_estado_max = 0.75;
        /** Probabilidad de soltar cada pieza al morir: ropa civil y uniformes. */
        public double zombies_suelta_civil = 0.10;
        public double zombies_suelta_uniforme = 0.30;
        /** Dibuja las mangas de la ropa 3D en primera persona (apágalo si choca con algún mod de armas). */
        public boolean mangas_primera_persona = true;

        /** Al crear personaje se elige dónde empezar (ciudades de Lost Cities o zonas marcadas a mano). */
        public boolean spawn_elegir_zona = true;
        /** Cuántas ciudades de inicio se ofrecen con Lost Cities. */
        public int ciudades_inicio = 3;
        /** Nombres para las ciudades de inicio (se reparten al azar). */
        public List<String> nombres_ciudades = new ArrayList<>(List.of(
                "San Andrés", "Villa Hidalgo", "El Mirador", "Santa Rosa", "Valle Verde",
                "Las Palmas", "Puerto Viejo", "San Isidro", "Real del Monte", "Ojo de Agua"));
        /** Distancia mínima entre ciudades de inicio (bloques). */
        public int distancia_entre_ciudades = 1000;
        /** Hasta qué distancia del spawn del mundo se buscan ciudades (bloques). */
        public int radio_busqueda_ciudades = 4000;
        /** Radio dentro de la ciudad donde se reparten las casas de inicio (bloques). */
        public int radio_casas_ciudad = 96;
        /** Permite elegir "cerca de un amigo". */
        public boolean spawn_cerca_amigo = true;

        /** Amuebla los edificios nuevos de Lost Cities (muebles y contenedores con botín). */
        public boolean interiores_activos = true;
        /** Girar nuestros edificios para que la entrada mire a la calle. */
        public boolean orientar_edificios = true;
        /** Muebles por piso: mínimo y máximo. */
        public int interiores_muebles_min = 0;
        public int interiores_muebles_max = 2;
        /** Cuántos tipos de cuarto por piso (cocina + sala, recámara + baño...). */
        public int interiores_cuartos_por_piso = 2;
        /** Juegos de muebles por cuarto: mínimo y máximo. */
        public int interiores_juegos_min = 1;
        public int interiores_juegos_max = 2;

        /** Empezar en el edificio de tu profesión (policía en la comisaría, doctor en el hospital...). */
        public boolean spawn_en_trabajo = true;
        /** Edificios de trabajo por profesión (los primeros tienen prioridad si hay varios cerca). */
        public Map<String, List<String>> trabajos = defaultJobs();

        /** Reloj en pantalla: "Día 3 · 14:20". */
        public boolean mostrar_dia = true;

        /** Se va el agua y la luz a los pocos días, como en PZ (necesita Refurbished Furniture). */
        public boolean corte_servicios = true;
        /** Día (del mundo) en que se va el agua: se elige al azar entre estos dos. */
        public int corte_agua_dia_min = 7;
        public int corte_agua_dia_max = 14;
        /** Día en que se va la luz: se elige al azar entre estos dos. */
        public int corte_luz_dia_min = 10;
        public int corte_luz_dia_max = 20;

        /** Vehículos abandonados (Vehicle Restored) en calles, gasolineras, cocheras, granjas y retenes. */
        public boolean vehiculos_abandonados = true;
        /** Probabilidad de que un tramo de calle tenga un vehículo (0 a 1). */
        public double vehiculos_probabilidad_calle = 0.18;
        /** Probabilidad de un vehículo perdido en el campo, por chunk. */
        public double vehiculos_probabilidad_campo = 0.004;
    }

    private static Map<String, List<String>> defaultJobs() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("policia", List.of("policia"));
        m.put("bombero", List.of("bomberos"));
        m.put("doctor", List.of("hospital_chico", "hospital_grande"));
        m.put("enfermero", List.of("hospital_grande", "hospital_chico"));
        m.put("guardia", List.of("carcel", "supermercado"));
        m.put("chef", List.of("bar"));
        m.put("hamburguesas", List.of("bar", "gasolinera"));
        m.put("granjero", List.of("granja"));
        m.put("mecanico", List.of("gasolinera"));
        m.put("reparador", List.of("ferreteria", "gasolinera"));
        m.put("carpintero", List.of("ferreteria"));
        m.put("obrero", List.of("ferreteria"));
        m.put("electricista", List.of("ferreteria"));
        m.put("herrero", List.of("ferreteria"));
        m.put("veterano", List.of("reten", "armas"));
        m.put("instructor", List.of("escuela"));
        m.put("ladron", List.of("supermercado", "videoclub", "armas"));
        return m;
    }

    /** Un mueble que se puede colocar en un cuarto (bloque de cualquier mod). */
    public static final class Mueble {
        public String bloque = "minecraft:barrel";
        public int peso = 1;
        /** Tabla de botín si es un contenedor (cofre, barril o de otro mod). Vacío = sin botín. */
        public String botin = "";
    }

    /**
     * Juego de muebles que se pone en fila contra una pared (cocina integral, cama con burós...).
     * Cada pieza: "bloque" o "bloque|botin". Sin "mod:" se asume refurbished_furniture.
     * Comodines (se elige uno por juego, así combinan): {madera} {color} {cocina} {electro} {blanco} {cama}
     * Con "^" al inicio la pieza va encima de la anterior (ej. "^{electro}_microwave").
     */
    public static final class Conjunto {
        public int peso = 1;
        public List<String> piezas = new ArrayList<>();
        /**
         * Fila opcional al centro del cuarto, dejando un pasillo de 1 bloque frente a "piezas".
         * Cada lugar va alineado con una pieza de la pared; "-" deja el lugar vacío.
         */
        public List<String> centro = new ArrayList<>();
    }

    /** Tipo de cuarto: qué tan seguido sale, juegos de muebles y muebles sueltos. */
    public static final class Cuarto {
        public int peso = 1;
        public List<Conjunto> conjuntos = new ArrayList<>();
        public List<Mueble> muebles = new ArrayList<>();
    }

    public static final class Data {
        public String _ayuda = "Edita este archivo y usa /profesion recargar. 'nbt' usa el formato de /give. "
                + "Los objetos de mods no instalados se saltan.";
        public Ajustes ajustes = new Ajustes();
        public List<Entry> todos = new ArrayList<>();
        public Map<String, Kit> profesiones = new LinkedHashMap<>();
        public List<ZombieOutfit> ropa_zombies = new ArrayList<>();
        public List<RecipeRule> recetas_bloqueadas = new ArrayList<>();
        /** Muebles de los edificios de Lost Cities por tipo de cuarto. */
        public Map<String, Cuarto> cuartos = new LinkedHashMap<>();
    }

    // ------------------------------------------------------------ carga

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile Data data;

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("imcraftprof-kits.json");
    }

    public static Data get() {
        if (data == null) reload();
        return data;
    }

    /** Lee el archivo (o lo crea). Devuelve un mensaje de error o null si todo bien. */
    public static synchronized String reload() {
        Path path = file();
        try {
            if (!Files.exists(path)) {
                Data d = defaults();
                try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(d, w);
                }
                data = d;
                applySettings();
                return null;
            }
            try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                Data d = GSON.fromJson(r, Data.class);
                data = d != null ? d : defaults();
            }
            applySettings();
            return null;
        } catch (Exception ex) {
            ImcraftProfesiones.LOGGER.error("[ImCraft] No se pudo leer {}", path, ex);
            if (data == null) data = defaults();
            return ex.getMessage();
        }
    }

    // ------------------------------------------------------------ consultas

    private static void applySettings() {
        com.imcraft.profesiones.data.Skills.setXpTable(settings().experiencia_por_nivel);
    }

    public static Ajustes settings() {
        Ajustes a = get().ajustes;
        return a != null ? a : new Ajustes();
    }

    public static Kit kit(String professionId) {
        Kit k = get().profesiones.get(professionId);
        return k != null ? k : new Kit();
    }

    /** Convierte una entrada en ItemStack, o EMPTY si el objeto no existe. */
    public static ItemStack toStack(Entry e) {
        if (e == null || e.item == null) return ItemStack.EMPTY;
        ResourceLocation id = ResourceLocation.tryParse(e.item);
        if (id == null) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, Math.max(1, e.cantidad));
        if (e.nbt != null && !e.nbt.isBlank()) {
            try {
                stack.setTag(TagParser.parseTag(e.nbt));
            } catch (Exception ex) {
                ImcraftProfesiones.LOGGER.warn("[ImCraft] NBT inválido para {}: {}", e.item, e.nbt);
            }
        }
        return stack;
    }

    public static List<ItemStack> stacks(List<Entry> entries) {
        List<ItemStack> out = new ArrayList<>();
        if (entries == null) return out;
        for (Entry e : entries) {
            ItemStack s = toStack(e);
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    /** Objetos al inventario de una profesión (sin contar la ropa). */
    public static List<ItemStack> items(String professionId) {
        return stacks(kit(professionId).objetos);
    }

    /** Objetos que reciben todas las profesiones. */
    public static List<ItemStack> commonItems() {
        return stacks(get().todos);
    }

    /**
     * Ropa completa de la profesión: 4 espacios (cabeza, torso, piernas, pies).
     * Primero el conjunto de este mod y encima las piezas de "equipar".
     */
    public static ItemStack[] outfit(String professionId) {
        ItemStack[] slots = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        Kit k = kit(professionId);
        Outfit own = Outfits.get(k.ropa);
        if (own != null) {
            for (int i = 0; i < 4; i++) slots[i] = OutfitHelper.piece(own, i);
        }
        for (ItemStack s : stacks(k.equipar)) {
            int i = slotIndex(LivingEntity.getEquipmentSlotForItem(s));
            if (i >= 0) slots[i] = s;
        }
        return slots;
    }

    public static int slotIndex(EquipmentSlot slot) {
        for (int i = 0; i < 4; i++) if (OutfitHelper.SLOTS[i] == slot) return i;
        return -1;
    }

    /** Nombre corto de la ropa para la descripción. */
    public static String outfitText(String professionId) {
        Kit k = kit(professionId);
        Outfit own = Outfits.get(k.ropa);
        List<ItemStack> extra = stacks(k.equipar);
        if (own != null && extra.isEmpty()) {
            return own.name + (own.bonusText.isEmpty() ? "" : " (" + own.bonusText + ")");
        }
        List<String> names = new ArrayList<>();
        for (ItemStack s : outfit(professionId)) if (!s.isEmpty()) names.add(s.getHoverName().getString());
        return String.join(", ", names);
    }

    public static String itemsText(String professionId) {
        List<String> names = new ArrayList<>();
        for (ItemStack s : items(professionId)) {
            names.add((s.getCount() > 1 ? s.getCount() + " " : "") + s.getHoverName().getString());
        }
        return String.join(", ", names);
    }

    // ------------------------------------------------------------ valores por defecto

    private static Entry e(String item, int count) {
        return new Entry(item, count, null);
    }

    private static Entry gun(String gunId, int ammo, String mode) {
        return new Entry("tacz:modern_kinetic_gun", 1,
                "{GunId:\"" + gunId + "\",GunCurrentAmmoCount:" + ammo + ",GunFireMode:\"" + mode + "\",HasBulletInBarrel:1b}");
    }

    private static Kit make(String ropa, Entry... objetos) {
        Kit k = new Kit();
        k.ropa = ropa;
        k.objetos.addAll(List.of(objetos));
        return k;
    }

    private static ZombieOutfit zo(int peso, String ropa, String... piezas) {
        ZombieOutfit z = new ZombieOutfit();
        z.peso = peso;
        z.ropa = ropa;
        z.piezas.addAll(List.of(piezas));
        return z;
    }

    private static String[] set(String prefix) {
        return new String[]{prefix + "_helmet", prefix + "_chestplate", prefix + "_leggings", prefix + "_boots"};
    }

    private static Mueble m(String bloque, int peso, String botin) {
        Mueble x = new Mueble();
        x.bloque = bloque;
        x.peso = peso;
        x.botin = botin.isEmpty() ? "" : ImcraftProfesiones.MODID + ":casa/" + botin;
        return x;
    }

    private static Cuarto room(int peso, Mueble... muebles) {
        Cuarto c = new Cuarto();
        c.peso = peso;
        c.muebles.addAll(List.of(muebles));
        return c;
    }

    private static final String RF = "refurbished_furniture:";

    /** Variantes de madera/color de un mueble de Refurbished Furniture. */
    private static void rf(List<Mueble> out, String suffix, int peso, String botin, String... variants) {
        for (String v : variants) out.add(m(RF + v + "_" + suffix, peso, botin));
    }

    private static Conjunto set(int peso, String... piezas) {
        Conjunto c = new Conjunto();
        c.peso = peso;
        c.piezas.addAll(List.of(piezas));
        return c;
    }

    private static Cuarto room(int peso, List<Mueble> muebles) {
        Cuarto c = new Cuarto();
        c.peso = peso;
        c.muebles.addAll(muebles);
        return c;
    }

    private static Conjunto set(int peso, String[] pared, String... centro) {
        Conjunto c = set(peso, pared);
        c.centro.addAll(List.of(centro));
        return c;
    }

    private static String[] w(String... piezas) {
        return piezas;
    }

    private static Cuarto room(int peso, Conjunto... sets) {
        Cuarto c = new Cuarto();
        c.peso = peso;
        c.conjuntos.addAll(List.of(sets));
        return c;
    }

    /**
     * Cuartos y juegos de muebles por defecto. Usa MrCrayfish's Furniture: Refurbished, TaCZ,
     * Vehicle Restored y Tough As Nails si están instalados; un juego con un bloque que no existe
     * simplemente se salta, y siempre hay juegos de respaldo con bloques de Minecraft.
     * Peso = qué tan seguido sale (cocina 30 ... laboratorio 1).
     */
    public static Map<String, Cuarto> defaultRooms() {
        Map<String, Cuarto> r = new LinkedHashMap<>();
        r.put("cocina", room(30,
                set(4, w("{color}_cooler|cocina", "{cocina}_kitchen_storage_cabinet|cocina", "{cocina}_kitchen_drawer|cocina",
                        "{cocina}_kitchen_sink", "{electro}_stove", "{cocina}_kitchen_cabinetry", "^{electro}_microwave",
                        "{cocina}_kitchen_cabinetry", "^{electro}_toaster")),
                set(3, w("{cocina}_kitchen_storage_cabinet|cocina", "{electro}_stove", "{cocina}_kitchen_sink",
                        "{cocina}_kitchen_drawer|cocina", "{cocina}_kitchen_cabinetry", "^{electro}_microwave"),
                        "-", "{madera}_chair", "{madera}_table", "^plate", "{madera}_chair"),
                set(2, w("{cocina}_kitchen_storage_cabinet|cocina", "{electro}_stove", "{cocina}_kitchen_drawer|cocina",
                        "^{electro}_toaster")),
                set(1, w("{color}_cooler|cocina", "{cocina}_kitchen_cabinetry", "^{electro}_microwave",
                        "{cocina}_kitchen_cabinetry", "^{electro}_toaster", "toughasnails:water_purifier")),
                set(1, w("minecraft:barrel|cocina", "minecraft:smoker", "minecraft:cauldron", "minecraft:barrel|cocina"))));
        r.put("recamara", room(30,
                set(3, w("{madera}_storage_cabinet|recamara", "{madera}_drawer|recamara", "minecraft:{cama}_bed",
                        "minecraft:{cama}_bed", "{madera}_drawer|recamara", "{color}_lamp")),
                set(2, w("{madera}_drawer|recamara", "minecraft:{cama}_bed", "{madera}_storage_cabinet|recamara",
                        "{madera}_desk", "minecraft:{cama}_bed", "{madera}_drawer|recamara", "minecraft:chest|recamara")),
                set(2, w("minecraft:{cama}_bed", "{madera}_drawer|recamara", "{color}_lamp")),
                set(1, w("{madera}_storage_cabinet|recamara", "{madera}_desk", "^{electro}_toaster", "{color}_lamp")),
                set(1, w("minecraft:chest|recamara", "minecraft:{cama}_bed", "minecraft:bookshelf"))));
        r.put("bano", room(20,
                set(3, w("{madera}_storage_cabinet|bano", "{blanco}_basin", "{blanco}_toilet", "{blanco}_basin",
                        "{madera}_storage_cabinet|bano")),
                set(3, w("{blanco}_toilet", "{blanco}_basin", "{madera}_storage_cabinet|bano")),
                set(1, w("minecraft:cauldron", "minecraft:barrel|bano"))));
        r.put("sala", room(20,
                set(3, w("{color}_lamp", "{color}_sofa", "{color}_sofa", "{color}_sofa", "{color}_lamp", "minecraft:bookshelf"),
                        "-", "-", "{madera}_table", "^television"),
                set(2, w("minecraft:bookshelf", "{madera}_crate|sala", "^television", "minecraft:bookshelf")),
                set(2, w("minecraft:bookshelf", "minecraft:bookshelf", "{color}_lamp", "{color}_sofa",
                        "minecraft:bookshelf", "minecraft:bookshelf")),
                set(1, w("minecraft:bookshelf", "minecraft:jukebox", "minecraft:bookshelf"))));
        r.put("comedor", room(10,
                set(3, w("minecraft:bookshelf", "{madera}_storage_cabinet|comedor", "minecraft:flower_pot",
                        "{madera}_storage_cabinet|comedor", "minecraft:bookshelf"),
                        "{madera}_chair", "{madera}_table", "^plate", "{madera}_table", "^plate", "{madera}_table", "{madera}_chair")));
        r.put("oficina", room(10,
                set(3, w("{madera}_drawer|oficina", "{madera}_desk", "^computer", "{madera}_desk", "^computer",
                        "{madera}_drawer|oficina", "minecraft:bookshelf", "minecraft:bookshelf"),
                        "-", "{madera}_chair", "{madera}_chair"),
                set(2, w("minecraft:flower_pot", "{madera}_desk", "^computer", "{madera}_desk",
                        "{madera}_storage_cabinet|oficina", "minecraft:flower_pot"),
                        "{madera}_chair", "{madera}_chair", "-", "{madera}_chair", "{madera}_chair"),
                set(2, w("minecraft:bookshelf", "{madera}_storage_cabinet|oficina", "minecraft:bookshelf")),
                set(1, w("minecraft:bookshelf", "minecraft:barrel|oficina", "minecraft:cartography_table"))));
        r.put("bodega", room(10,
                set(3, w("{madera}_crate|bodega", "{madera}_crate|bodega", "workbench", "{madera}_crate|bodega",
                        "minecraft:barrel|bodega", "minecraft:barrel|bodega")),
                set(1, w("light_electricity_generator", "{madera}_crate|bodega", "recycle_bin")),
                set(1, w("minecraft:chest|bodega", "minecraft:barrel|bodega", "minecraft:smithing_table"))));
        r.put("cochera", room(6,
                set(3, w("workbench", "{madera}_crate|cochera", "light_electricity_generator", "minecraft:barrel|cochera",
                        "{madera}_crate|cochera", "minecraft:anvil")),
                set(2, w("vehicle_restored:workstation", "vehicle_restored:fuel_drum", "{madera}_crate|cochera",
                        "minecraft:barrel|cochera")),
                set(1, w("minecraft:chest|cochera", "minecraft:anvil", "minecraft:barrel|cochera", "minecraft:grindstone"))));
        r.put("lavanderia", room(5,
                set(2, w("{blanco}_basin", "{madera}_storage_cabinet|lavanderia", "{blanco}_basin", "recycle_bin")),
                set(1, w("minecraft:cauldron", "minecraft:barrel|lavanderia", "toughasnails:water_purifier"))));
        r.put("biblioteca", room(6,
                set(3, w("minecraft:bookshelf", "minecraft:bookshelf", "minecraft:bookshelf", "minecraft:bookshelf",
                        "minecraft:bookshelf", "minecraft:bookshelf", "minecraft:bookshelf"),
                        "-", "{madera}_chair", "{madera}_table", "minecraft:lectern", "{madera}_table", "{madera}_chair"),
                set(2, w("minecraft:bookshelf", "minecraft:bookshelf", "{color}_lamp", "{color}_sofa",
                        "minecraft:bookshelf", "minecraft:bookshelf", "minecraft:chest|biblioteca"))));
        r.put("consultorio", room(4,
                set(3, w("{madera}_storage_cabinet|consultorio", "minecraft:white_bed", "{blanco}_basin",
                        "{madera}_desk", "^computer", "{madera}_drawer|consultorio"),
                        "-", "-", "-", "{madera}_chair"),
                set(1, w("minecraft:white_bed", "minecraft:barrel|consultorio", "minecraft:white_bed"))));
        r.put("armeria", room(2,
                set(2, w("tacz:gun_smith_table", "minecraft:chest|armeria", "minecraft:barrel|armeria",
                        "{madera}_crate|armeria")),
                set(1, w("minecraft:chest|armeria", "minecraft:barrel|armeria", "minecraft:smithing_table"))));
        r.put("laboratorio", room(1,
                set(3, w("minecraft:bookshelf", "minecraft:brewing_stand", "minecraft:cauldron", "minecraft:brewing_stand",
                        "minecraft:chest|laboratorio", "minecraft:bookshelf"),
                        "-", "{madera}_table", "^minecraft:decorated_pot", "{madera}_table", "minecraft:lectern"),
                set(1, w("minecraft:brewing_stand", "minecraft:cauldron", "minecraft:chest|laboratorio", "minecraft:bookshelf"))));
        return r;
    }

    public static Data defaults() {
        Data d = new Data();
        d.cuartos = defaultRooms();
        // Todos empiezan con agua y una venda, como en PZ.
        d.todos.add(e("toughasnails:leather_purified_water_canteen", 1));
        d.todos.add(e("firstaid:bandage", 1));

        Map<String, Kit> p = d.profesiones;
        p.put("desempleado", make("casual", e("minecraft:bread", 2)));
        p.put("bombero", make("bombero", e("minecraft:stone_axe", 1), e("minecraft:water_bucket", 1)));
        p.put("policia", make("policia", gun("tacz:glock_17", 17, "SEMI"), e("firstaid:bandage", 1)));
        p.put("guardabosques", make("lenador", e("minecraft:stone_axe", 1), e("minecraft:compass", 1), e("minecraft:bread", 4)));
        p.put("obrero", make("obrero", e("minecraft:stone_pickaxe", 1), e("minecraft:torch", 16)));
        p.put("guardia", make("guardia", e("minecraft:shield", 1), e("minecraft:torch", 16)));
        p.put("carpintero", make("obrero", e("minecraft:oak_planks", 32), e("minecraft:crafting_table", 1)));
        p.put("ladron", make("deportivo", e("minecraft:apple", 4)));
        p.put("chef", make("chef", e("minecraft:smoker", 1), e("minecraft:beef", 4)));
        p.put("reparador", make("mecanico", e("vehicle_restored:hammer", 1), e("minecraft:iron_ingot", 6)));
        p.put("granjero", make("granjero", e("minecraft:stone_hoe", 1), e("minecraft:wheat_seeds", 16), e("minecraft:bone_meal", 8)));
        p.put("pescador", make("lenador", e("minecraft:fishing_rod", 1), e("minecraft:cooked_cod", 2)));
        p.put("doctor", make("medico", e("firstaid:bandage", 4), e("firstaid:painkillers", 2), e("firstaid:morphine", 1)));
        p.put("enfermero", make("medico", e("firstaid:bandage", 3), e("firstaid:plaster", 3),
                new Entry("minecraft:potion", 1, "{Potion:\"minecraft:healing\"}")));
        Kit veterano = make("civil", gun("tacz:m1911", 7, "SEMI"), e("minecraft:iron_sword", 1));
        for (String id : set("marbledsarsenal:desert_military_armor")) veterano.equipar.add(e(id, 1));
        p.put("veterano", veterano);
        p.put("lenador", make("lenador", e("minecraft:iron_axe", 1)));
        p.put("instructor", make("deportivo", e("minecraft:apple", 4), e("toughasnails:purified_water_bottle", 2)));
        p.put("hamburguesas", make("chef", e("minecraft:cooked_beef", 4)));
        p.put("electricista", make("obrero", e("minecraft:redstone", 32), e("minecraft:repeater", 4)));
        p.put("ingeniero", make("obrero", e("minecraft:piston", 4), e("minecraft:redstone", 16), e("minecraft:tnt", 2)));
        p.put("herrero", make("mecanico", e("minecraft:iron_ingot", 8), e("minecraft:anvil", 1)));
        p.put("mecanico", make("mecanico", e("vehicle_restored:wrench", 1), e("vehicle_restored:jerry_can", 1)));
        // Revistas que cada profesión ya conoce
        know(p, "herrero", "herreria", "herreria_avanzada");
        know(p, "reparador", "herreria", "mecanica");
        know(p, "mecanico", "mecanica");
        know(p, "ingeniero", "explosivos", "electronica");
        know(p, "electricista", "electronica");
        know(p, "chef", "cocina");
        know(p, "hamburguesas", "cocina");
        know(p, "doctor", "medicina");
        know(p, "enfermero", "medicina");
        know(p, "policia", "armas");
        know(p, "veterano", "armas", "explosivos");
        know(p, "guardabosques", "caza");
        know(p, "obrero", "herreria");

        // Cualquier profesión que falte en el archivo usa la ropa por defecto y nada más.
        for (var prof : Professions.all()) {
            p.computeIfAbsent(prof.id, id -> make(Outfits.forProfession(id).id));
        }

        // Zombies: los civiles son los más comunes; militares, antimotines y hazmat son raros.
        for (Outfit o : Outfits.all()) d.ropa_zombies.add(zo(o.zombieWeight, o.id));
        for (ZombieOutfit z : d.ropa_zombies) z.tipo = CIVIL_OUTFITS.contains(z.ropa) ? "civil" : "uniforme";
        d.ropa_zombies.add(zo(3, "", set("marbledsarsenal:desert_military_armor")));
        d.ropa_zombies.add(zo(2, "", set("marbledsarsenal:riot_armor")));
        d.ropa_zombies.add(zo(1, "", set("marbledsarsenal:swat_armor")));
        d.ropa_zombies.add(zo(1, "", set("marbledsarsenal:hazmat_armor")));
        for (ZombieOutfit z : d.ropa_zombies) if (z.tipo.isEmpty()) z.tipo = "uniforme";

        // Recetas bloqueadas (como las revistas de PZ)
        d.recetas_bloqueadas.add(rule("Herramientas, armas y armadura de hierro", "herreria", "mineria", 3,
                "minecraft:iron_pickaxe", "minecraft:iron_axe", "minecraft:iron_shovel", "minecraft:iron_hoe",
                "minecraft:iron_sword", "minecraft:iron_helmet", "minecraft:iron_chestplate",
                "minecraft:iron_leggings", "minecraft:iron_boots", "mcore:steel_*"));
        d.recetas_bloqueadas.add(rule("Herramientas, armas y armadura de diamante y netherita", "herreria_avanzada", "mineria", 6,
                "minecraft:diamond_pickaxe", "minecraft:diamond_axe", "minecraft:diamond_shovel", "minecraft:diamond_hoe",
                "minecraft:diamond_sword", "minecraft:diamond_helmet", "minecraft:diamond_chestplate",
                "minecraft:diamond_leggings", "minecraft:diamond_boots", "mcore:titanium_*"));
        d.recetas_bloqueadas.add(rule("Explosivos", "explosivos", "", 0,
                "minecraft:tnt", "minecraft:tnt_minecart", "minecraft:fire_charge", "minecraft:end_crystal"));
        d.recetas_bloqueadas.add(rule("Mecanismos de redstone", "electronica", "", 0,
                "minecraft:repeater", "minecraft:comparator", "minecraft:piston", "minecraft:sticky_piston",
                "minecraft:observer", "minecraft:daylight_detector", "minecraft:redstone_lamp",
                "minecraft:dispenser", "minecraft:dropper", "minecraft:hopper"));
        d.recetas_bloqueadas.add(rule("Comida elaborada", "cocina", "cocina", 4,
                "minecraft:cake", "minecraft:pumpkin_pie", "minecraft:cookie", "minecraft:golden_carrot",
                "minecraft:golden_apple", "minecraft:rabbit_stew"));
        d.recetas_bloqueadas.add(rule("Ballestas y flechas especiales", "caza", "punteria", 3,
                "minecraft:crossbow", "minecraft:spectral_arrow"));
        d.recetas_bloqueadas.add(rule("Vagonetas, rieles y piezas de vehículos", "mecanica", "", 0,
                "minecraft:minecart", "minecraft:powered_rail", "minecraft:detector_rail", "minecraft:activator_rail",
                "vehicle_restored:*_engine", "vehicle_restored:*_wheel", "vehicle_restored:workstation",
                "vehicle_restored:advanced_workshop", "vehicle_restored:vehicle_crate", "vehicle_restored:jerry_can"));
        d.recetas_bloqueadas.add(rule("Medicinas de First Aid", "medicina", "primeros_auxilios", 4,
                "firstaid:morphine", "firstaid:morphine_injector", "firstaid:painkillers",
                "firstaid:adrenaline_injector", "firstaid:defibrillator"));
        d.recetas_bloqueadas.add(rule("Mesas de armas de TaCZ", "armas", "punteria", 5,
                "tacz:gun_smith_table", "tacz:workbench_a", "tacz:workbench_b", "tacz:workbench_c"));
        return d;
    }

    private static void know(Map<String, Kit> p, String profession, String... magazines) {
        Kit k = p.get(profession);
        if (k != null) k.revistas.addAll(List.of(magazines));
    }

    private static RecipeRule rule(String name, String magazine, String skill, int level, String... items) {
        RecipeRule r = new RecipeRule();
        r.nombre = name;
        r.revista = magazine;
        r.habilidad = skill;
        r.nivel = level;
        r.objetos.addAll(List.of(items));
        return r;
    }

    private KitConfig() {}
}
