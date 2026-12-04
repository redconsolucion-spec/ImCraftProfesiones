package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Almacenamiento propio (5.14.0): cuatro contenedores sin ventana, la terminal de acceso directo (sin corriente) que se
 * pega a la toma del frente, y las piezas para armarlos. Diseño en docs/PROPUESTA_ALMACENAMIENTO.md.
 */
public final class AlmacenRegistro {

    /** Tamaño: id, nombre, lugares (cada objeto ocupa lo que en un cofre; lo que no se apila cuenta 64), kg vacío. */
    public enum Tamano {
        CHICO("arcon_chico", "Arcón de tablones", 20736, 18),
        MEDIANO("gabinete_mediano", "Gabinete de lámina", 62208, 45),
        GRANDE("contenedor_grande", "Contenedor de acero", 186624, 90),
        INDUSTRIAL("boveda_industrial", "Bóveda compactadora", 559872, 160);

        public final String id, nombre;
        public final long lugares;
        public final double kg;

        Tamano(String id, String nombre, long lugares, double kg) {
            this.id = id;
            this.nombre = nombre;
            this.lugares = lugares;
            this.kg = kg;
        }

        /** El tamaño siguiente (para ampliar), o null si ya es el más grande. */
        @Nullable
        public Tamano siguiente() {
            return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
        }

        /** Id del juego de ampliación que lleva A este tamaño (ampliacion_mediano...). */
        public String juego() {
            return "ampliacion_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final Map<Tamano, RegistryObject<Block>> BLOQUES = new LinkedHashMap<>();
    public static final Map<Tamano, RegistryObject<Item>> ITEMS = new LinkedHashMap<>();

    static {
        for (Tamano t : Tamano.values()) {
            BlockBehaviour.Properties pr = t == Tamano.CHICO
                    ? BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f, 6f).sound(SoundType.WOOD)
                    : BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(t == Tamano.MEDIANO ? 4f : 6f, 12f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops();
            RegistryObject<Block> b = ModBlocks.BLOCKS.register(t.id, () -> new AlmacenBlock(t, pr));
            BLOQUES.put(t, b);
            ITEMS.put(t, ModItems.ITEMS.register(t.id, () -> new AlmacenItem(b.get(), t, new Item.Properties().stacksTo(1))));
        }
    }

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<AlmacenBlockEntity>> BE = ModBlocks.BLOCK_ENTITIES.register("almacen",
            () -> BlockEntityType.Builder.of(AlmacenBlockEntity::new, BLOQUES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<Block> TERMINAL = ModBlocks.BLOCKS.register("terminal_directa",
            () -> new TerminalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2f, 6f).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> TERMINAL_ITEM = ModItems.ITEMS.register("terminal_directa",
            () -> new TerminalBlock.Objeto(TERMINAL.get(), new Item.Properties()));

    public static final RegistryObject<MenuType<TerminalMenu>> MENU = ModBlocks.MENUS.register("terminal_directa",
            () -> IForgeMenuType.create(TerminalMenu::client));

    /** Piezas para armarlos. */
    public static final List<String> PIEZAS = List.of("toma_almacen", "escuadras_hierro", "marco_varillas", "lamina_acanalada",
            "esquinero_fundicion", "barra_cierre", "bobina_cobre", "prensa_compactadora", "manometro", "contador_rodillos", "fichero");
    public static final Map<String, RegistryObject<Item>> PIEZA = new LinkedHashMap<>();

    static {
        for (String p : PIEZAS) {
            int pila = p.equals("prensa_compactadora") || p.equals("marco_varillas") ? 4 : p.equals("escuadras_hierro") ? 64 : 16;
            PIEZA.put(p, ModItems.ITEMS.register(p, () -> new Item(new Item.Properties().stacksTo(pila))));
        }
    }

    /** 5.14.1: juegos de ampliación (a mediano, grande e industrial): el contenedor + su juego = el siguiente, con todo adentro. */
    public static final Map<Tamano, RegistryObject<Item>> JUEGOS = new LinkedHashMap<>();

    static {
        for (Tamano t : Tamano.values())
            if (t != Tamano.CHICO) JUEGOS.put(t, ModItems.ITEMS.register(t.juego(), () -> new Item(new Item.Properties().stacksTo(1))));
    }

    /** 5.14.2: candado de bodega (se pone en la toma con Shift + clic). */
    public static final RegistryObject<Item> CANDADO = ModItems.ITEMS.register("candado_almacen", () -> new Item(new Item.Properties().stacksTo(16)) {
        @Override
        public void appendHoverText(ItemStack st, @Nullable net.minecraft.world.level.Level lvl, List<net.minecraft.network.chat.Component> l,
                                    net.minecraft.world.item.TooltipFlag f) {
            l.add(net.minecraft.network.chat.Component.literal("Clic derecho en un contenedor (o su terminal): solo tú lo abres.")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            l.add(net.minecraft.network.chat.Component.literal("Shift + clic con la mano vacía lo quitas. Se fuerza con cizalla o palanca.")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });

    /** 5.14.4: ratas. Trampa (se pone con clic, con cebo en la otra mano atrapa más rápido) y veneno (botín). */
    public static final RegistryObject<Item> TRAMPA = ModItems.ITEMS.register("trampa_ratas", () -> new Item(new Item.Properties().stacksTo(16)) {
        @Override
        public void appendHoverText(ItemStack st, @Nullable net.minecraft.world.level.Level lvl, List<net.minecraft.network.chat.Component> l,
                                    net.minecraft.world.item.TooltipFlag f) {
            l.add(net.minecraft.network.chat.Component.literal("Clic derecho en un contenedor (o su terminal) para ponerla.")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            l.add(net.minecraft.network.chat.Component.literal("Con comida o semillas en la otra mano lleva cebo. Atrapa una rata a la vez.")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });
    public static final RegistryObject<Item> VENENO = ModItems.ITEMS.register("veneno_ratas", () -> new Item(new Item.Properties().stacksTo(16)) {
        @Override
        public void appendHoverText(ItemStack st, @Nullable net.minecraft.world.level.Level lvl, List<net.minecraft.network.chat.Component> l,
                                    net.minecraft.world.item.TooltipFlag f) {
            l.add(net.minecraft.network.chat.Component.literal("Clic derecho en un contenedor (o su terminal): mata a todas las ratas en un día.")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            l.add(net.minecraft.network.chat.Component.literal("Quedan muertas adentro: sácalas con guantes.").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });
    public static final RegistryObject<Item> RATA_MUERTA = ModItems.ITEMS.register("rata_muerta", () -> new Item(new Item.Properties().stacksTo(16)) {
        @Override
        public void appendHoverText(ItemStack st, @Nullable net.minecraft.world.level.Level lvl, List<net.minecraft.network.chat.Component> l,
                                    net.minecraft.world.item.TooltipFlag f) {
            l.add(net.minecraft.network.chat.Component.literal("Agarrarla sin guantes puede infectarte.").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });
    /** La rata viva: solo se ve en la terminal (de burla) y se escapa al querer sacarla. */
    public static final RegistryObject<Item> RATA = ModItems.ITEMS.register("rata", () -> new Item(new Item.Properties().stacksTo(1)));

    /** 5.14.5: equipos de frío para los contenedores de metal (clic para instalarlos). */
    public static final RegistryObject<Item> CAMARA_FRIA = ModItems.ITEMS.register("camara_fria", () -> new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public void appendHoverText(ItemStack st, @Nullable net.minecraft.world.level.Level lvl, List<net.minecraft.network.chat.Component> l,
                                    net.minecraft.world.item.TooltipFlag f) {
            l.add(net.minecraft.network.chat.Component.literal("Clic derecho en un gabinete, contenedor o bóveda: todo el contenedor queda como refri.")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            l.add(net.minecraft.network.chat.Component.literal("Necesita luz (red, generador, fuente casera o baterías a 12 bloques).")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });
    public static final RegistryObject<Item> CONGELADOR = ModItems.ITEMS.register("equipo_congelador", () -> new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public void appendHoverText(ItemStack st, @Nullable net.minecraft.world.level.Level lvl, List<net.minecraft.network.chat.Component> l,
                                    net.minecraft.world.item.TooltipFlag f) {
            l.add(net.minecraft.network.chat.Component.literal("Va en un contenedor con cámara fría: aparta un 15 % como congelador.")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            l.add(net.minecraft.network.chat.Component.literal("Gasta el doble de luz que la cámara.").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });

    /** 5.16.0: red de tubos. Tres tubos, compresor de aire, fuelle de pedal y juntas para armar los tubos. */
    public static final Map<TuboTipo, RegistryObject<Block>> TUBOS = new java.util.EnumMap<>(TuboTipo.class);
    public static final Map<NeumaticoTipo, RegistryObject<Block>> NEUMATICOS = new java.util.EnumMap<>(NeumaticoTipo.class);
    /** Objetos de la red (para la pestaña del creativo). */
    public static final List<RegistryObject<Item>> RED_ITEMS = new java.util.ArrayList<>();

    static {
        for (TuboTipo t : TuboTipo.values()) {
            BlockBehaviour.Properties pr = t == TuboTipo.METAL
                    ? BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 6f).sound(SoundType.METAL).noOcclusion()
                    : BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(t == TuboTipo.VIDRIO ? 0.5f : 0.8f, 0.6f)
                    .sound(SoundType.GLASS).noOcclusion();
            RegistryObject<Block> b = ModBlocks.BLOCKS.register(t.id, () -> new TuboBlock(t, pr));
            TUBOS.put(t, b);
            RED_ITEMS.add(ModItems.ITEMS.register(t.id, () -> new ObjetoRed(b.get(), new Item.Properties(), t.ayuda,
                    "Se une solo con tubos, compresores, fuelles y contenedores que tenga al lado.")));
        }
        for (NeumaticoTipo t : NeumaticoTipo.values()) {
            BlockBehaviour.Properties pr = t == NeumaticoTipo.COMPRESOR
                    ? BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f, 8f).sound(SoundType.METAL).noOcclusion()
                    : BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5f, 3f).sound(SoundType.WOOD).noOcclusion();
            RegistryObject<Block> b = ModBlocks.BLOCKS.register(t.id, () -> new NeumaticoBlock(t, pr));
            NEUMATICOS.put(t, b);
            RED_ITEMS.add(ModItems.ITEMS.register(t.id, () -> t == NeumaticoTipo.COMPRESOR
                    ? new ObjetoRed(b.get(), new Item.Properties().stacksTo(1), "Empuja el aire de la red de tubos: con luz, arranca solo al bajar la presión.",
                    "Llega a unos 64 tubos. Hace ruido al correr. Clic: estado · Shift + mano vacía: prender/apagar.")
                    : new ObjetoRed(b.get(), new Item.Properties().stacksTo(1), "Sin luz: sube la presión mientras pedaleas (cansa).",
                    "Llega a unos 16 tubos y la pierde rápido. Clic: pedalear · Shift + mano vacía: estado.")));
        }
    }

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<NeumaticoBlockEntity>> NEUMATICO_BE = ModBlocks.BLOCK_ENTITIES.register("neumatico",
            () -> BlockEntityType.Builder.of(NeumaticoBlockEntity::new, NEUMATICOS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
    public static final RegistryObject<Item> JUNTAS = ModItems.ITEMS.register("juntas_tubo", () -> new Item(new Item.Properties()));

    /** 5.16.1: terminal de red y su ventana; 5.16.2: succionador; 5.18: terminal de mano. */
    public static final RegistryObject<Block> TERMINAL_RED = ModBlocks.BLOCKS.register("terminal_red",
            () -> new TerminalRedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> SUCCIONADOR = ModBlocks.BLOCKS.register("succionador",
            () -> new SuccionadorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL).noOcclusion()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<SuccionadorBlockEntity>> SUCCIONADOR_BE = ModBlocks.BLOCK_ENTITIES.register("succionador",
            () -> BlockEntityType.Builder.of(SuccionadorBlockEntity::new, SUCCIONADOR.get()).build(null));
    public static final RegistryObject<MenuType<RedMenu>> RED_MENU = ModBlocks.MENUS.register("terminal_red",
            () -> IForgeMenuType.create(RedMenu::client));
    public static final RegistryObject<Item> TERMINAL_MANO = ModItems.ITEMS.register("terminal_mano",
            () -> new TerminalManoItem(new Item.Properties().stacksTo(1)));

    static {
        RED_ITEMS.add(ModItems.ITEMS.register("terminal_red", () -> new ObjetoRed(TERMINAL_RED.get(), new Item.Properties(),
                "Pegada a la red de tubos: muestra todo lo de los contenedores al alcance y en cuál está.",
                "No gasta luz: necesita presión. Lo que metes se reparte solo (con luz). Shift + clic con la terminal de mano: ligarla.")));
        RED_ITEMS.add(ModItems.ITEMS.register("succionador", () -> new ObjetoRed(SUCCIONADOR.get(), new Item.Properties(),
                "Su boca va contra un cofre o mueble: lo vacía a la red, una pila a la vez (o la mochila de su casilla).",
                "Necesita luz y presión, hace ruido; solo saca y nunca de nuestros contenedores.")));
        RED_ITEMS.add(TERMINAL_MANO);
    }


    /** Objeto de un bloque de la red con dos líneas de ayuda. */
    public static class ObjetoRed extends net.minecraft.world.item.BlockItem {
        private final String a, b;

        public ObjetoRed(Block bl, Item.Properties p, String a, String b) {
            super(bl, p);
            this.a = a;
            this.b = b;
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable net.minecraft.world.level.Level lvl, List<net.minecraft.network.chat.Component> l,
                                    net.minecraft.world.item.TooltipFlag f) {
            l.add(net.minecraft.network.chat.Component.literal(a).withStyle(net.minecraft.ChatFormatting.GRAY));
            l.add(net.minecraft.network.chat.Component.literal(b).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    }

    /** Lo que pide cada cosa: habilidad -> nivel (además de la mesa, que va en Mesas/mesas_recetas). */
    public static final Map<String, Map<String, Integer>> REQUISITOS = new LinkedHashMap<>();

    static {
        REQUISITOS.put("toma_almacen", Map.of("mecanica", 2));
        REQUISITOS.put("escuadras_hierro", Map.of("herreria", 2));
        REQUISITOS.put("marco_varillas", Map.of("herreria", 3));
        REQUISITOS.put("lamina_acanalada", Map.of("herreria", 5));
        REQUISITOS.put("esquinero_fundicion", Map.of("herreria", 5));
        REQUISITOS.put("barra_cierre", Map.of("herreria", 4));
        REQUISITOS.put("bobina_cobre", Map.of("electronica", 3));
        REQUISITOS.put("prensa_compactadora", Map.of("mecanica", 6));
        REQUISITOS.put("manometro", Map.of("electronica", 2));
        REQUISITOS.put("contador_rodillos", Map.of("mecanica", 3));
        REQUISITOS.put("arcon_chico", Map.of("carpinteria", 3));
        REQUISITOS.put("gabinete_mediano", orden("herreria", 4, "mecanica", 2));
        REQUISITOS.put("contenedor_grande", orden("herreria", 6, "mecanica", 4));
        REQUISITOS.put("boveda_industrial", orden("mecanica", 7, "herreria", 6, "electronica", 4));
        REQUISITOS.put("terminal_directa", Map.of("mecanica", 3));
        REQUISITOS.put("candado_almacen", Map.of("mecanica", 3));
        REQUISITOS.put("trampa_ratas", Map.of("mecanica", 1));   // 5.14.4
        REQUISITOS.put("camara_fria", orden("electronica", 4, "mecanica", 3));   // 5.14.5
        REQUISITOS.put("equipo_congelador", orden("electronica", 5, "mecanica", 4));
        // 5.16.0: red de tubos
        REQUISITOS.put("juntas_tubo", Map.of("mecanica", 1));
        REQUISITOS.put("tubo_metal", Map.of("herreria", 2));
        REQUISITOS.put("tubo_vidrio", Map.of("mecanica", 2));
        REQUISITOS.put("compresor_aire", orden("mecanica", 5, "electronica", 2));
        REQUISITOS.put("fuelle_pedal", Map.of("carpinteria", 2));
        REQUISITOS.put("terminal_red", Map.of("mecanica", 4));   // 5.16.1
        REQUISITOS.put("succionador", orden("mecanica", 5, "electronica", 3));   // 5.16.2
        REQUISITOS.put("terminal_mano", orden("electronica", 5, "mecanica", 3));   // 5.18
        // 5.14.1: los juegos piden lo mismo que el contenedor al que llevan
        REQUISITOS.put("ampliacion_mediano", REQUISITOS.get("gabinete_mediano"));
        REQUISITOS.put("ampliacion_grande", REQUISITOS.get("contenedor_grande"));
        REQUISITOS.put("ampliacion_industrial", REQUISITOS.get("boveda_industrial"));
    }

    private static Map<String, Integer> orden(Object... kv) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], (Integer) kv[i + 1]);
        return m;
    }

    /** Si es de esta familia y te falta nivel: el texto de lo que falta; si no, null. */
    @Nullable
    public static String requisito(Player p, ItemStack st) {
        if (p.getAbilities().instabuild) return null;
        var key = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (key == null || !key.getNamespace().equals("imcraftprof")) return null;
        Map<String, Integer> req = REQUISITOS.get(key.getPath());
        if (req == null) return null;
        StringBuilder falta = new StringBuilder();
        for (var e : req.entrySet()) {
            int tiene = SkillData.level(p, e.getKey());
            if (tiene >= e.getValue()) continue;
            var s = com.imcraft.profesiones.data.Skills.get(e.getKey());
            if (falta.length() > 0) falta.append(", ");
            falta.append(s != null ? s.name() : e.getKey()).append(' ').append(e.getValue()).append(" (tienes ").append(tiene).append(')');
        }
        return falta.length() == 0 ? null : "necesitas " + falta + ".";
    }

    public static boolean esDeAqui(ItemStack st) {
        var key = ForgeRegistries.ITEMS.getKey(st.getItem());
        return key != null && key.getNamespace().equals("imcraftprof") && REQUISITOS.containsKey(key.getPath());
    }

    /** Carga la clase (y con ella los registros) desde el constructor del mod. */
    public static void init() {
        AmpliarRecipe.SERIALIZER.getId();
    }

    private AlmacenRegistro() {}
}
