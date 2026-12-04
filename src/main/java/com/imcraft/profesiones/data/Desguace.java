package com.imcraft.profesiones.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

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
 * Desguazar lo que ya existe: tabla de grupos (config/imcraftprof-desguace.json).
 * Cada grupo se reconoce por palabras del id del bloque (separadas por "_" o "/"), con la herramienta que pide,
 * los segundos que tarda, la habilidad que sube y lo que suelta.
 */
public final class Desguace {

    public static final int VERSION = 1;

    /** Una salida: "minecraft:string", "pieza:placa" (de hierro), "tablones" (de la madera del bloque), "lana" (de su color). */
    public static class Salida {
        public String objeto;
        public int min, max;
        public float prob = 1F;

        Salida(String objeto, int min, int max, float prob) {
            this.objeto = objeto;
            this.min = min;
            this.max = max;
            this.prob = prob;
        }
    }

    public static class Grupo {
        public String id, nombre;
        /** Palabras del id: "fridge", "washing_machine" (seguidas), "iron+door" (las dos), "simplylight:*" (todo el mod). */
        public List<String> palabras = new ArrayList<>();
        /** Herramientas que sirven (cualquiera): martillo, llave, desarmador, cizalla, soplete. */
        public List<String> herramientas = new ArrayList<>();
        public int segundos = 5;
        public String habilidad = "mecanica";
        /** Radio en bloques al que oyen los zombies. */
        public int ruido = 12;
        /** Riesgo: padecimiento y probabilidad por desarmado. */
        public String riesgo = "dedos";
        public float riesgo_prob = 0.04F;
        public List<Salida> salidas = new ArrayList<>();
    }

    public static class Data {
        public int version = VERSION;
        public boolean activo = true;
        /** Mods cuyos bloques no se desarman (bloques normales o de construcción). */
        public List<String> excluir_mods = new ArrayList<>();
        /** Objetos que cuentan como cada herramienta. */
        public Map<String, List<String>> herramientas = new LinkedHashMap<>();
        /** En orden: el primero que coincide gana. "madera" y "metal" son el respaldo para bloques de mods sin grupo. */
        public List<Grupo> grupos = new ArrayList<>();
    }

    // ------------------------------------------------------------------ valores por defecto

    private static Salida s(String o, int min, int max) {
        return new Salida(o, min, max, 1F);
    }

    private static Salida s(String o, int min, int max, float p) {
        return new Salida(o, min, max, p);
    }

    private static Grupo g(Data d, String id, String nombre, String palabras, String herr, int seg, String hab, int ruido,
                           String riesgo, float rp, Salida... sal) {
        Grupo x = new Grupo();
        x.id = id;
        x.nombre = nombre;
        x.palabras = palabras.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(palabras.split(" ")));
        x.herramientas = new ArrayList<>(List.of(herr.split(" ")));
        x.segundos = seg;
        x.habilidad = hab;
        x.ruido = ruido;
        x.riesgo = riesgo;
        x.riesgo_prob = rp;
        x.salidas = new ArrayList<>(List.of(sal));
        d.grupos.add(x);
        return x;
    }

    private static final String P = "imcraftprof:";
    private static final String CIRC = "vehicle_restored:circuit_board", MOTOR = "vehicle_restored:servo_motor",
            HULE = "marbledsarsenal:rubber", VIDRIO = "minecraft:glass_pane";

    public static Data defaults() {
        Data d = new Data();
        d.excluir_mods.addAll(List.of("imcraftprof", "chipped", "framedblocks", "tacz", "lostcities", "lcmt"));
        d.herramientas.put("martillo", new ArrayList<>(List.of("vehicle_restored:hammer", P + "martillo")));
        d.herramientas.put("llave", new ArrayList<>(List.of("vehicle_restored:wrench", "refurbished_furniture:wrench", P + "llave")));
        d.herramientas.put("desarmador", new ArrayList<>(List.of(P + "desarmador")));
        d.herramientas.put("cizalla", new ArrayList<>(List.of(P + "cizalla")));
        d.herramientas.put("soplete", new ArrayList<>(List.of(P + "soplete")));

        // Aparatos (mecánica)
        g(d, "refri", "Refrigerador", "fridge freezer refrigerator icebox", "llave soplete", 10, "mecanica", 10, "espalda", 0.04F,
                s("pieza:placa", 2, 4), s("pieza:tubo", 0, 1), s(P + "alambre_cobre", 1, 3), s(MOTOR, 1, 1, 0.5F), s(P + "chatarra", 1, 3));
        g(d, "estufa", "Estufa u horno", "stove stovetop oven cooker grill bbq barbecue range_hood kitchen_hood", "llave soplete", 8,
                "mecanica", 10, "dedos", 0.04F,
                s("pieza:placa", 2, 3), s("pieza:tubo", 1, 1), s(P + "chatarra", 1, 3), s(P + "tanque_gas", 1, 1, 0.12F));
        g(d, "lavadora", "Lavadora o secadora", "washing_machine washer dryer dishwasher", "llave soplete", 9, "mecanica", 10, "espalda", 0.04F,
                s("pieza:placa", 2, 3), s(MOTOR, 1, 1, 0.7F), s(HULE, 1, 2), s(P + "alambre_cobre", 1, 2), s("pieza:tubo", 0, 1));
        g(d, "microondas", "Microondas", "microwave microwaveoven toaster blender coffee_machine kettle", "desarmador llave", 5, "mecanica", 6,
                "dedos", 0.03F,
                s("pieza:placa", 1, 1), s(P + "alambre_cobre", 1, 2), s(CIRC, 1, 1, 0.5F), s(MOTOR, 1, 1, 0.2F), s(VIDRIO, 0, 1));
        g(d, "electronica", "Aparato electrónico", "television tv computer monitor laptop radio console printer speaker stereo "
                        + "cathode_ray_tube_television arcade keyboard phone telephone", "desarmador", 6, "mecanica", 4, "dedos", 0.03F,
                s(CIRC, 1, 2), s(P + "alambre_cobre", 1, 2), s(VIDRIO, 0, 1), s(P + "chatarra", 0, 1));
        g(d, "maquina", "Máquina", "vending_machine vendingmachine atm jukebox generator air_conditioner aircon heater radiator fan "
                        + "ventilator boiler water_heater", "llave soplete", 12, "mecanica", 12, "espalda", 0.05F,
                s("pieza:placa", 3, 5), s(MOTOR, 1, 1, 0.5F), s(CIRC, 1, 1, 0.5F), s(P + "alambre_cobre", 1, 3), s("pieza:tubo", 0, 1));
        g(d, "lampara", "Lámpara", "lamp lantern chandelier lightbulb ceiling_light wall_light street_light streetlight floor_light "
                        + "light_panel illuminant spotlight simplylight:*", "desarmador", 3, "mecanica", 3, "manos", 0.03F,
                s(P + "alambre_cobre", 1, 1), s(VIDRIO, 0, 1), s(P + "chatarra", 0, 1));
        g(d, "bano", "Mueble de baño", "toilet sink bathtub tub shower basin bidet urinal washbasin", "llave", 6, "mecanica", 8,
                "infeccion", 0.04F,
                s("pieza:tubo", 1, 1), s(P + "chatarra", 0, 1), s(HULE, 0, 1));

        // Metal (herrería)
        g(d, "caja_fuerte", "Caja fuerte", "safe vault", "soplete", 15, "herreria", 16, "ojos", 0.06F,
                s("pieza:placa", 3, 5), s(P + "remaches", 4, 8), s(P + "chatarra", 1, 3));
        g(d, "metal_grande", "Mueble de metal", "locker filing_cabinet toolbox tool_box mailbox metal+cabinet metal+shelf "
                        + "metal+crate metal+barrel oil_barrel oil_drum drum iron+barrel steel+shelf military+locker", "cizalla soplete", 8,
                "herreria", 12, "manos", 0.04F,
                s("pieza:placa", 1, 3), s(P + "remaches", 2, 6), s(P + "chatarra", 1, 2));
        g(d, "puerta_metal", "Puerta o reja de metal", "iron+door metal+door steel+door jail+door iron+trapdoor metal+trapdoor "
                        + "iron+gate metal+gate bars iron_bars grate iron+fence metal+fence chain_link chainlink wiremesh wire_mesh "
                        + "barbed_wire railing", "cizalla soplete", 6, "herreria", 10, "manos", 0.05F,
                s("pieza:varilla", 1, 2), s("pieza:placa", 0, 1), s(P + "chatarra", 0, 2));
        g(d, "yunque", "Yunque", "anvil", "soplete", 14, "herreria", 14, "ojos", 0.05F,
                s(P + "chatarra", 6, 10));

        // Madera (carpintería)
        g(d, "cama", "Cama", "bed beds bunk_bed crib futon mattress", "martillo", 6, "carpinteria", 10, "dedos", 0.04F,
                s("tablones", 1, 3), s("lana", 1, 2), s(P + "clavos", 2, 4), s("minecraft:string", 1, 2, 0.5F));
        g(d, "ventana", "Ventana", "window windows blinds", "martillo", 3, "carpinteria", 6, "manos", 0.10F,
                s(VIDRIO, 1, 2), s("tablones", 0, 1));
        g(d, "puerta", "Puerta", "door trapdoor gate shutter shutters", "martillo", 4, "carpinteria", 8, "dedos", 0.04F,
                s("tablones", 1, 3), s(P + "clavos", 1, 2), s(P + "chatarra", 0, 1, 0.3F));
        g(d, "asiento", "Silla o sillón", "sofa couch chair stool bench armchair seat ottoman pouf dining_bench", "martillo", 4,
                "carpinteria", 8, "dedos", 0.04F,
                s("tablones", 1, 2), s(P + "clavos", 1, 3), s("lana", 0, 1));
        g(d, "mueble", "Mueble con cajones", "cabinet cabinetry drawer drawers cupboard wardrobe dresser shelf shelves bookcase "
                        + "bookshelf nightstand counter kitchen_counter", "martillo", 6, "carpinteria", 8, "dedos", 0.04F,
                s("tablones", 2, 4), s(P + "clavos", 3, 6));
        g(d, "mesa", "Mesa o escritorio", "table desk side_table coffee_table dining_table", "martillo", 5, "carpinteria", 8,
                "dedos", 0.04F,
                s("tablones", 1, 3), s(P + "clavos", 2, 4));
        g(d, "caja", "Caja o barril", "crate crates barrel box chest", "martillo", 4, "carpinteria", 8, "dedos", 0.03F,
                s("tablones", 1, 3), s(P + "clavos", 1, 3));

        // Respaldo por material (solo bloques de otros mods que no cayeron en ningún grupo)
        g(d, "madera", "Madera", "", "martillo", 3, "carpinteria", 6, "dedos", 0.03F,
                s("tablones", 1, 2), s(P + "clavos", 0, 2));
        g(d, "metal", "Metal", "", "cizalla soplete", 4, "herreria", 8, "manos", 0.03F,
                s(P + "chatarra", 1, 3), s(P + "remaches", 0, 2));
        return d;
    }

    // ------------------------------------------------------------------ carga

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile Data data;
    private static final Map<String, Grupo> CACHE = new ConcurrentHashMap<>();
    private static final Grupo NINGUNO = new Grupo();

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("imcraftprof-desguace.json");
    }

    public static Data get() {
        if (data == null) reload();
        return data;
    }

    /** Lee el archivo (o lo crea). Si es de una versión vieja, lo respalda y pone el nuevo. */
    public static synchronized String reload() {
        Path path = file();
        CACHE.clear();
        try {
            Data d = null;
            if (Files.exists(path)) {
                try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    d = GSON.fromJson(r, Data.class);
                }
                if (d != null && d.version < VERSION) {
                    Files.copy(path, path.resolveSibling("imcraftprof-desguace.v" + d.version + ".json"),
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

    // ------------------------------------------------------------------ búsqueda

    /** El grupo de este bloque, o null si no se desarma. */
    @Nullable
    public static Grupo de(BlockState st) {
        ResourceLocation rl = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        if (rl == null) return null;
        Data d = get();
        if (!d.activo) return null;
        String id = rl.toString();
        Grupo c = CACHE.get(id);
        if (c == null) {
            c = buscar(d, rl, st);
            CACHE.put(id, c == null ? NINGUNO : c);
        }
        return c == NINGUNO ? null : c;
    }

    /** 5.14.1: los contenedores propios se desarman (vacíos) aunque el mod esté excluido. */
    private static final Map<String, Grupo> PROPIOS = new LinkedHashMap<>();

    private static Grupo propio(String id, String nombre, String herr, int seg, String hab, int ruido, String riesgo, Salida... sal) {
        Grupo x = new Grupo();
        x.id = id;
        x.nombre = nombre;
        x.herramientas = new ArrayList<>(List.of(herr.split(" ")));
        x.segundos = seg;
        x.habilidad = hab;
        x.ruido = ruido;
        x.riesgo = riesgo;
        x.salidas = new ArrayList<>(List.of(sal));
        PROPIOS.put(P + id, x);
        return x;
    }

    static {
        Salida toma = new Salida(P + "toma_almacen", 1, 1, 0.7F);
        propio("arcon_chico", "Arcón de tablones", "martillo", 8, "carpinteria", 10, "dedos",
                new Salida("tablones", 4, 7, 1F), new Salida(P + "escuadras_hierro", 2, 5, 1F), new Salida(P + "clavos", 6, 14, 1F), toma);
        propio("gabinete_mediano", "Gabinete de lámina", "llave soplete", 12, "mecanica", 14, "dedos",
                new Salida(P + "marco_varillas", 1, 1, 0.5F), new Salida("pieza:placa", 2, 4, 1F), new Salida(P + "remaches", 8, 16, 1F), toma);
        propio("contenedor_grande", "Contenedor de acero", "llave soplete", 16, "mecanica", 16, "manos",
                new Salida(P + "lamina_acanalada", 1, 3, 1F), new Salida(P + "esquinero_fundicion", 3, 6, 1F),
                new Salida(P + "barra_cierre", 0, 2, 1F), new Salida(P + "remaches", 16, 32, 1F), toma);
        propio("boveda_industrial", "Bóveda compactadora", "llave soplete", 20, "mecanica", 18, "manos",
                new Salida(P + "bobina_cobre", 1, 1, 0.7F), new Salida(P + "prensa_compactadora", 1, 1, 0.5F),
                new Salida(P + "manometro", 1, 1, 0.6F), new Salida(MOTOR, 1, 1, 0.6F), new Salida(P + "remaches", 16, 32, 1F), toma);
    }

    @Nullable
    private static Grupo buscar(Data d, ResourceLocation rl, BlockState st) {
        Grupo suyo = PROPIOS.get(rl.toString());
        if (suyo != null) return suyo;
        if (d.excluir_mods.contains(rl.getNamespace())) return null;
        String path = "_" + rl.getPath().replace('/', '_') + "_";
        Grupo madera = null, metal = null;
        for (Grupo g : d.grupos) {
            if (g.id.equals("madera")) madera = g;
            if (g.id.equals("metal")) metal = g;
        }
        Grupo hallado = null;
        for (Grupo g : d.grupos) {
            if (g.palabras.isEmpty()) continue;
            for (String p : g.palabras) if (coincide(rl.getNamespace(), path, p)) { hallado = g; break; }
            if (hallado != null) break;
        }
        SoundType snd = st.getSoundType();
        boolean esMetal = snd == SoundType.METAL || snd == SoundType.ANVIL || snd == SoundType.CHAIN || snd == SoundType.COPPER
                || snd == SoundType.NETHERITE_BLOCK || snd == SoundType.LANTERN;
        boolean esMadera = snd == SoundType.WOOD || snd == SoundType.BAMBOO_WOOD || snd == SoundType.CHERRY_WOOD
                || snd == SoundType.NETHER_WOOD || snd == SoundType.LADDER || snd == SoundType.SCAFFOLDING;
        // Un mueble "de madera" que en realidad es de metal (cofre de acero, repisa de lámina): se desarma como metal
        if (hallado != null && hallado.habilidad.equals("carpinteria") && esMetal && metal != null) return metal;
        if (hallado != null) return hallado;
        // Respaldo por material, solo para mods (lo de vanilla se pica normal)
        if (rl.getNamespace().equals("minecraft")) return null;
        if (esMadera) return madera;
        if (esMetal) return metal;
        return null;
    }

    private static boolean coincide(String ns, String path, String p) {
        if (p.endsWith(":*")) return ns.equals(p.substring(0, p.length() - 2));
        if (p.contains("+")) {
            for (String parte : p.split("\\+")) if (!coincide(ns, path, parte)) return false;
            return true;
        }
        return path.contains("_" + p + "_") || path.contains("_" + p + "s_");
    }

    /** ¿Este objeto es una de las herramientas que pide el grupo? Devuelve cuál, o null. */
    @Nullable
    public static String herramienta(Grupo g, ItemStack st) {
        if (st.isEmpty()) return null;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null) return null;
        String id = rl.toString();
        for (String h : g.herramientas) {
            List<String> ids = get().herramientas.get(h);
            if (ids != null && ids.contains(id)) return h;
        }
        return null;
    }

    /** ¿Es alguna herramienta de desarmar? */
    public static boolean esHerramienta(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null) return false;
        String id = rl.toString();
        for (List<String> ids : get().herramientas.values()) if (ids.contains(id)) return true;
        return false;
    }

    public static String nombreHerramienta(String h) {
        return switch (h) {
            case "martillo" -> "un martillo";
            case "llave" -> "una llave";
            case "desarmador" -> "un desarmador";
            case "cizalla" -> "una cizalla";
            case "soplete" -> "un soplete";
            default -> h;
        };
    }

    private static final List<String> MADERAS = List.of("dark_oak", "oak", "spruce", "birch", "jungle", "acacia", "mangrove",
            "cherry", "crimson", "warped", "bamboo");
    private static final List<String> COLORES = List.of("light_blue", "light_gray", "white", "orange", "magenta", "yellow", "lime",
            "pink", "gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    /** "tablones" → los de la madera del bloque; "lana" → la de su color; lo demás igual. */
    public static String objeto(String salida, String idBloque) {
        String path = "_" + idBloque.substring(idBloque.indexOf(':') + 1) + "_";
        if (salida.equals("tablones")) {
            for (String m : MADERAS) if (path.contains("_" + m + "_")) return "minecraft:" + m + "_planks";
            return "minecraft:oak_planks";
        }
        if (salida.equals("lana")) {
            for (String c : COLORES) if (path.contains("_" + c + "_")) return "minecraft:" + c + "_wool";
            return "minecraft:white_wool";
        }
        return salida;
    }

    private Desguace() {}
}
