package com.imcraft.profesiones.block;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Bloques propios: gabinete rodante de herramientas y caja de herramientas (los dos guardan cosas). */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ImcraftProfesiones.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ImcraftProfesiones.MODID);

    private static final VoxelShape CABINET = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape BOX_NS = Block.box(2, 0, 5, 14, 7, 11);
    private static final VoxelShape BOX_EW = Block.box(5, 0, 2, 11, 7, 14);

    /** Gabinete rodante de taller: 3 filas. */
    public static final RegistryObject<Block> GABINETE = BLOCKS.register("gabinete_herramientas",
            () -> new ToolStorageBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(2.5f, 6f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(),
                    3, CABINET, CABINET, "container.imcraftprof.gabinete_herramientas"));
    /** Caja de herramientas: 1 fila; se puede poner sobre mesas y repisas. */
    public static final RegistryObject<Block> CAJA = BLOCKS.register("caja_herramientas",
            () -> new ToolStorageBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(1.5f, 3f).sound(SoundType.METAL).noOcclusion(),
                    1, BOX_NS, BOX_EW, "container.imcraftprof.caja_herramientas"));

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<ToolStorageBlockEntity>> TOOL_STORAGE = BLOCK_ENTITIES.register("herramientas",
            () -> BlockEntityType.Builder.of(ToolStorageBlockEntity::new, GABINETE.get(), CAJA.get()).build(null));

    public static final RegistryObject<Item> GABINETE_ITEM = ModItems.ITEMS.register("gabinete_herramientas",
            () -> new BlockItem(GABINETE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CAJA_ITEM = ModItems.ITEMS.register("caja_herramientas",
            () -> new BlockItem(CAJA.get(), new Item.Properties()));

    // ------------------------------------------------------------------ muebles 3D (tools/muebles3d.py)

    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, ImcraftProfesiones.MODID);

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().noOcclusion();
    }

    private static BlockBehaviour.Properties madera() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2f, 3f).sound(SoundType.WOOD).noOcclusion();
    }

    public static final RegistryObject<Block> TAQUILLA_MILITAR = BLOCKS.register("taquilla_militar",
            () -> new com.imcraft.profesiones.block.mueble.Muebles.Taquilla(metal().mapColor(MapColor.COLOR_GREEN),
                    "container.imcraftprof.taquilla_militar"));
    public static final RegistryObject<Block> TAQUILLA_PERSONAL = BLOCKS.register("taquilla_personal",
            () -> new com.imcraft.profesiones.block.mueble.Muebles.Taquilla(metal(), "container.imcraftprof.taquilla_personal"));
    public static final RegistryObject<Block> CAJA_MILITAR = BLOCKS.register("caja_militar",
            () -> new com.imcraft.profesiones.block.mueble.Muebles.Caja(madera().mapColor(MapColor.COLOR_GREEN), 3,
                    "container.imcraftprof.caja_militar", com.imcraft.profesiones.block.mueble.Formas.box(1, 0, 2, 15, 11.5, 14)));
    public static final RegistryObject<Block> CAJA_MUNICION = BLOCKS.register("caja_municion",
            () -> new com.imcraft.profesiones.block.mueble.Muebles.Caja(metal().strength(1.5f, 4f).mapColor(MapColor.COLOR_GREEN), 1,
                    "container.imcraftprof.caja_municion", com.imcraft.profesiones.block.mueble.Formas.box(4, 0, 5, 12, 6.8, 11)));
    public static final RegistryObject<Block> ANAQUEL = BLOCKS.register("anaquel_metalico",
            () -> new com.imcraft.profesiones.block.mueble.Muebles.Anaquel(metal(), "container.imcraftprof.anaquel_metalico"));
    public static final RegistryObject<Block> CAJAS_CARTON = BLOCKS.register("cajas_carton",
            () -> new com.imcraft.profesiones.block.mueble.Muebles.Carton(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(0.6f).sound(SoundType.WOOL).noOcclusion(), "container.imcraftprof.cajas_carton"));
    public static final RegistryObject<Block> ESTANTERIA = BLOCKS.register("estanteria_libros",
            () -> new com.imcraft.profesiones.block.mueble.Muebles.Estanteria(madera(), "container.imcraftprof.estanteria_libros"));

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.mueble.MuebleBlockEntity>> MUEBLE =
            BLOCK_ENTITIES.register("mueble", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.mueble.MuebleBlockEntity::new,
                    ANAQUEL.get(), CAJAS_CARTON.get(), ESTANTERIA.get()).build(null));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.mueble.MuebleAnimadoBlockEntity>> MUEBLE_ANIMADO =
            BLOCK_ENTITIES.register("mueble_animado", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.mueble.MuebleAnimadoBlockEntity::new,
                    TAQUILLA_MILITAR.get(), TAQUILLA_PERSONAL.get(), CAJA_MILITAR.get(), CAJA_MUNICION.get()).build(null));

    public static final RegistryObject<net.minecraft.world.inventory.MenuType<com.imcraft.profesiones.block.mueble.LibroMenu>> LIBRO_MENU =
            MENUS.register("estanteria_libros", () -> net.minecraftforge.common.extensions.IForgeMenuType.create(
                    (id, inv, buf) -> com.imcraft.profesiones.block.mueble.LibroMenu.client(id, inv)));

    public static final java.util.List<RegistryObject<Item>> MUEBLE_ITEMS = java.util.List.of(
            item("taquilla_militar", TAQUILLA_MILITAR), item("taquilla_personal", TAQUILLA_PERSONAL),
            item("caja_militar", CAJA_MILITAR), item("caja_municion", CAJA_MUNICION), item("anaquel_metalico", ANAQUEL),
            item("cajas_carton", CAJAS_CARTON), item("estanteria_libros", ESTANTERIA));

    /** 5.5: roca salina de los yacimientos (orilla pobre, media, centro rica). */
    public static final RegistryObject<Block> ROCA_SALINA_POBRE = BLOCKS.register("roca_salina_pobre", () -> new Block(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.STONE)));
    public static final RegistryObject<Block> ROCA_SALINA_MEDIA = BLOCKS.register("roca_salina_media", () -> new Block(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.STONE)));
    public static final RegistryObject<Block> ROCA_SALINA_RICA = BLOCKS.register("roca_salina_rica", () -> new Block(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.STONE)));
    public static final java.util.List<RegistryObject<Item>> SAL_ITEMS = java.util.List.of(
            item("roca_salina_pobre", ROCA_SALINA_POBRE), item("roca_salina_media", ROCA_SALINA_MEDIA), item("roca_salina_rica", ROCA_SALINA_RICA));

    /** 5.6: secadero al sol. */
    public static final RegistryObject<Block> SECADERO = BLOCKS.register("secadero", () -> new com.imcraft.profesiones.block.secadero.SecaderoBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.SPRUCE_TRAPDOOR).noOcclusion()));
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.secadero.SecaderoBlockEntity>> SECADERO_BE =
            BLOCK_ENTITIES.register("secadero", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.secadero.SecaderoBlockEntity::new, SECADERO.get()).build(null));
    public static final RegistryObject<Item> SECADERO_ITEM = item("secadero", SECADERO);
    /** 5.7: ahumador casero. */
    public static final RegistryObject<Block> AHUMADOR = BLOCKS.register("ahumador", () -> new com.imcraft.profesiones.block.ahumador.AhumadorBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.BARREL)
                    .lightLevel(s -> s.getValue(com.imcraft.profesiones.block.ahumador.AhumadorBlock.PRENDIDO) ? 7 : 0)));
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.ahumador.AhumadorBlockEntity>> AHUMADOR_BE =
            BLOCK_ENTITIES.register("ahumador", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.ahumador.AhumadorBlockEntity::new, AHUMADOR.get()).build(null));
    public static final RegistryObject<Item> AHUMADOR_ITEM = item("ahumador", AHUMADOR);
    /** 5.9: compostera (reemplaza al compostador de vanilla). */
    public static final RegistryObject<Block> COMPOSTERA = BLOCKS.register("compostera", () -> new com.imcraft.profesiones.block.compostera.ComposteraBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(net.minecraft.world.level.block.Blocks.COMPOSTER).noOcclusion()));
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.compostera.ComposteraBlockEntity>> COMPOSTERA_BE =
            BLOCK_ENTITIES.register("compostera", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.compostera.ComposteraBlockEntity::new, COMPOSTERA.get()).build(null));
    public static final RegistryObject<Item> COMPOSTERA_ITEM = item("compostera", COMPOSTERA);

    private static RegistryObject<Item> item(String name, RegistryObject<Block> b) {
        return ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }


    // ------------------------------------------------------------------ barricadas y lámina (tools/barricadas.py)

    private static BlockBehaviour.Properties costal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.5f, 6f).sound(SoundType.SAND);
    }

    private static BlockBehaviour.Properties fierro() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4f, 8f).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().noOcclusion();
    }

    public static final RegistryObject<Block> COSTALES = BLOCKS.register("costales", () -> new Block(costal()));
    public static final RegistryObject<Block> COSTALES_LOSA = BLOCKS.register("costales_losa",
            () -> new net.minecraft.world.level.block.SlabBlock(costal()));
    public static final RegistryObject<Block> CONCERTINA = BLOCKS.register("concertina",
            () -> new com.imcraft.profesiones.block.barricada.Barricadas.Concertina(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(2f, 4f).sound(SoundType.CHAIN).noOcclusion().noCollission()
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ERIZO = BLOCKS.register("erizo_checo",
            () -> com.imcraft.profesiones.block.barricada.Barricadas.erizo(fierro()));
    public static final RegistryObject<Block> CABALLETE = BLOCKS.register("caballete_militar",
            () -> com.imcraft.profesiones.block.barricada.Barricadas.caballete(madera().mapColor(MapColor.COLOR_GREEN)));
    public static final RegistryObject<Block> MALLA = BLOCKS.register("malla_ciclonica",
            () -> new net.minecraft.world.level.block.IronBarsBlock(fierro().strength(3f, 6f)));
    public static final RegistryObject<Block> MALLA_PUAS = BLOCKS.register("malla_puas",
            () -> new net.minecraft.world.level.block.IronBarsBlock(fierro().strength(3f, 6f)));
    public static final RegistryObject<Block> PORTON = BLOCKS.register("porton_malla",
            () -> new net.minecraft.world.level.block.DoorBlock(fierro().strength(3f, 6f),
                    net.minecraft.world.level.block.state.properties.BlockSetType.OAK));

    /** Versiones reforzadas para el cerco de cuarentena: no se rompen ni con explosiones (no tienen receta ni objeto). */
    private static BlockBehaviour.Properties reforzado(BlockBehaviour.Properties p) {
        return p.strength(-1f, 3600000f).noLootTable().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
    }

    public static final RegistryObject<Block> COSTALES_R = BLOCKS.register("costales_reforzados", () -> new Block(reforzado(costal())));
    public static final RegistryObject<Block> CONCERTINA_R = BLOCKS.register("concertina_reforzada",
            () -> new com.imcraft.profesiones.block.barricada.Barricadas.Concertina(reforzado(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).sound(SoundType.CHAIN).noOcclusion().noCollission())));
    public static final RegistryObject<Block> ERIZO_R = BLOCKS.register("erizo_checo_reforzado",
            () -> com.imcraft.profesiones.block.barricada.Barricadas.erizo(reforzado(fierro())));
    public static final RegistryObject<Block> CABALLETE_R = BLOCKS.register("caballete_militar_reforzado",
            () -> com.imcraft.profesiones.block.barricada.Barricadas.caballete(reforzado(madera().mapColor(MapColor.COLOR_GREEN))));
    public static final RegistryObject<Block> MALLA_R = BLOCKS.register("malla_ciclonica_reforzada",
            () -> new net.minecraft.world.level.block.IronBarsBlock(reforzado(fierro())));
    public static final RegistryObject<Block> MALLA_PUAS_R = BLOCKS.register("malla_puas_reforzada",
            () -> new net.minecraft.world.level.block.IronBarsBlock(reforzado(fierro())));
    public static final RegistryObject<Block> TABLON_R = BLOCKS.register("tablon_reforzado",
            () -> new Block(reforzado(madera().noOcclusion().mapColor(MapColor.WOOD).sound(SoundType.WOOD))));
    public static final RegistryObject<Block> PILOTE_R = BLOCKS.register("pilote_reforzado",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(reforzado(madera().mapColor(MapColor.WOOD))));

    /** Colores de lámina: bloque completo, escalera (techo inclinado) y losa. */
    public static final String[] LAMINAS = {"galvanizada", "oxidada", "roja", "verde", "azul"};
    public static final java.util.Map<String, RegistryObject<Block>> LAMINA = new java.util.LinkedHashMap<>();
    public static final java.util.List<RegistryObject<Item>> BARRICADA_ITEMS = new java.util.ArrayList<>();

    static {
        for (String c : LAMINAS) {
            String id = "lamina_" + c;
            RegistryObject<Block> full = BLOCKS.register(id, () -> new Block(lamina(c)));
            RegistryObject<Block> stairs = BLOCKS.register(id + "_escalera",
                    () -> new net.minecraft.world.level.block.StairBlock(() -> full.get().defaultBlockState(), lamina(c)));
            RegistryObject<Block> slab = BLOCKS.register(id + "_losa",
                    () -> new net.minecraft.world.level.block.SlabBlock(lamina(c)));
            LAMINA.put(id, full);
            LAMINA.put(id + "_escalera", stairs);
            LAMINA.put(id + "_losa", slab);
        }
        {   // teja de barro (techos de pueblo)
            RegistryObject<Block> full = BLOCKS.register("teja", () -> new Block(teja()));
            LAMINA.put("teja", full);
            LAMINA.put("teja_escalera", BLOCKS.register("teja_escalera",
                    () -> new net.minecraft.world.level.block.StairBlock(() -> full.get().defaultBlockState(), teja())));
            LAMINA.put("teja_losa", BLOCKS.register("teja_losa", () -> new net.minecraft.world.level.block.SlabBlock(teja())));
        }
        BARRICADA_ITEMS.add(item("costales", COSTALES));
        BARRICADA_ITEMS.add(item("costales_losa", COSTALES_LOSA));
        BARRICADA_ITEMS.add(item("concertina", CONCERTINA));
        BARRICADA_ITEMS.add(item("erizo_checo", ERIZO));
        BARRICADA_ITEMS.add(item("caballete_militar", CABALLETE));
        BARRICADA_ITEMS.add(item("malla_ciclonica", MALLA));
        BARRICADA_ITEMS.add(item("malla_puas", MALLA_PUAS));
        BARRICADA_ITEMS.add(item("porton_malla", PORTON));
        LAMINA.forEach((id, b) -> BARRICADA_ITEMS.add(item(id, b)));
        // ambientación propia (tools/ambiente.py): lo que ningún mod de decoración trae
        for (var d : com.imcraft.profesiones.block.ambiente.AmbienteDatos.TODOS) {
            RegistryObject<Block> b = BLOCKS.register(d.id(), () -> new com.imcraft.profesiones.block.ambiente.DecorBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.6f).noOcclusion()
                            .sound(net.minecraft.world.level.block.SoundType.WOOD).lightLevel(st -> d.luz()), d));
            BARRICADA_ITEMS.add(item(d.id(), b));
        }
    }

    private static BlockBehaviour.Properties teja() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5f, 6f)
                .requiresCorrectToolForDrops().sound(net.minecraft.world.level.block.SoundType.STONE);
    }

    private static BlockBehaviour.Properties lamina(String color) {
        MapColor mc = switch (color) {
            case "oxidada" -> MapColor.TERRACOTTA_ORANGE;
            case "roja" -> MapColor.COLOR_RED;
            case "verde" -> MapColor.COLOR_GREEN;
            case "azul" -> MapColor.COLOR_BLUE;
            default -> MapColor.METAL;
        };
        return BlockBehaviour.Properties.of().mapColor(mc).strength(2.5f, 5f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    /** Llamar desde el constructor del mod para que se registren junto con los objetos. */
    // ------------------------------------------------------------------ mesas de trabajo propias (data/Mesas)

    public static final java.util.Map<String, RegistryObject<Block>> MESAS = new java.util.LinkedHashMap<>();
    public static final java.util.List<RegistryObject<Item>> MESA_ITEMS = new java.util.ArrayList<>();

    static {
        for (com.imcraft.profesiones.data.Mesas.Mesa m : com.imcraft.profesiones.data.Mesas.MESAS) {
            boolean metal = m.peligrosa() && !m.id().equals("cocina");
            RegistryObject<Block> b = BLOCKS.register(m.id(), () -> new com.imcraft.profesiones.block.mesa.MesaBlock(m,
                    BlockBehaviour.Properties.of().mapColor(metal ? MapColor.METAL : MapColor.WOOD)
                            .strength(metal ? 3f : 2f, 6f).sound(metal ? SoundType.METAL : SoundType.WOOD).noOcclusion()
                            .lightLevel(st -> m.id().equals("fragua") && !st.getValue(com.imcraft.profesiones.block.mesa.MesaBlock.LADO) ? 9 : 0)));
            MESAS.put(m.id(), b);
            MESA_ITEMS.add(ModItems.ITEMS.register(m.id(), () -> new BlockItem(b.get(), new Item.Properties())));
        }
    }

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.mesa.MesaBlockEntity>> MESA_BE =
            BLOCK_ENTITIES.register("mesa", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.mesa.MesaBlockEntity::new,
                    MESAS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<net.minecraft.world.inventory.MenuType<com.imcraft.profesiones.block.mesa.MesaMenu>> MESA_MENU =
            MENUS.register("mesa", () -> net.minecraftforge.common.extensions.IForgeMenuType.create(
                    com.imcraft.profesiones.block.mesa.MesaMenu::client));

    public static final RegistryObject<net.minecraft.world.inventory.MenuType<com.imcraft.profesiones.block.mesa.FraguaMenu>> FRAGUA_MENU =
            MENUS.register("fragua", () -> net.minecraftforge.common.extensions.IForgeMenuType.create(
                    com.imcraft.profesiones.block.mesa.FraguaMenu::client));

    public static final RegistryObject<Block> CARBONERA = BLOCKS.register("carbonera",
            () -> new com.imcraft.profesiones.block.carbonera.CarboneraBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
                    .strength(0.8f).sound(SoundType.GRAVEL).noOcclusion()
                    .lightLevel(st -> st.getValue(com.imcraft.profesiones.block.carbonera.CarboneraBlock.ESTADO) == 2 ? 4 : 0)));
    public static final RegistryObject<Item> CARBONERA_ITEM = ModItems.ITEMS.register("carbonera",
            () -> new BlockItem(CARBONERA.get(), new Item.Properties()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.carbonera.CarboneraBlockEntity>> CARBONERA_BE =
            BLOCK_ENTITIES.register("carbonera", () -> BlockEntityType.Builder.of(
                    com.imcraft.profesiones.block.carbonera.CarboneraBlockEntity::new, CARBONERA.get()).build(null));

    public static final RegistryObject<Block> BIODIGESTOR = BLOCKS.register("biodigestor",
            () -> new com.imcraft.profesiones.block.quimica.ProcesoBlock("biodigestor", Block.box(1, 0, 1, 15, 15, 15),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2f, 4f).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> ALAMBIQUE = BLOCKS.register("alambique",
            () -> new com.imcraft.profesiones.block.quimica.ProcesoBlock("alambique", Block.box(2, 0, 2, 14, 15, 14),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2f, 4f).sound(SoundType.COPPER).noOcclusion()));
    public static final RegistryObject<Item> BIODIGESTOR_ITEM = ModItems.ITEMS.register("biodigestor",
            () -> new BlockItem(BIODIGESTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALAMBIQUE_ITEM = ModItems.ITEMS.register("alambique",
            () -> new BlockItem(ALAMBIQUE.get(), new Item.Properties()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.quimica.ProcesoBlockEntity>> PROCESO_BE =
            BLOCK_ENTITIES.register("proceso", () -> BlockEntityType.Builder.of(
                    com.imcraft.profesiones.block.quimica.ProcesoBlockEntity::new, BIODIGESTOR.get(), ALAMBIQUE.get()).build(null));

    // ------------------------------------------------------------------ energía casera (4.19.0)
    public static final java.util.Map<com.imcraft.profesiones.block.energia.EnergiaTipo, RegistryObject<Block>> ENERGIA = new java.util.EnumMap<>(
            com.imcraft.profesiones.block.energia.EnergiaTipo.class);
    /** Bloques de energía, piezas (alternador, batería, celda, regulador, inversor) y kits, para la pestaña creativa. */
    public static final java.util.List<RegistryObject<Item>> ENERGIA_ITEMS = new java.util.ArrayList<>();

    static {
        for (var t : com.imcraft.profesiones.block.energia.EnergiaTipo.values()) {
            RegistryObject<Block> b = BLOCKS.register(t.id, () -> new com.imcraft.profesiones.block.energia.EnergiaBlock(t,
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 6f).sound(SoundType.METAL).noOcclusion()));
            ENERGIA.put(t, b);
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(t.id, () -> new BlockItem(b.get(), new Item.Properties())));
        }
        for (String id : new String[]{"alternador", "bateria_auto", "celda_solar", "regulador_carga", "inversor"})
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(id, () -> new Item(new Item.Properties())));
        for (var t : com.imcraft.profesiones.block.energia.EnergiaTipo.values())
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(t.kit, () -> new Item(new Item.Properties().stacksTo(16))));
    }

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.energia.EnergiaBlockEntity>> ENERGIA_BE =
            BLOCK_ENTITIES.register("energia", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.energia.EnergiaBlockEntity::new,
                    ENERGIA.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    // ------------------------------------------------------------------ 5.15.1: anemómetro y mejoras de los generadores
    public static final RegistryObject<Block> ANEMOMETRO = BLOCKS.register("anemometro", () -> new com.imcraft.profesiones.block.energia.AnemometroBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 4f).sound(SoundType.METAL).noOcclusion()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.energia.AnemometroBlockEntity>> ANEMOMETRO_BE =
            BLOCK_ENTITIES.register("anemometro", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.energia.AnemometroBlockEntity::new,
                    ANEMOMETRO.get()).build(null));

    // ------------------------------------------------------------------ 5.15.2: generador armado
    public static final RegistryObject<Block> GENERADOR = BLOCKS.register("generador", () -> new com.imcraft.profesiones.block.generador.GeneradorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3f, 8f).sound(SoundType.METAL).noOcclusion()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.generador.GeneradorBlockEntity>> GENERADOR_BE =
            BLOCK_ENTITIES.register("generador", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.generador.GeneradorBlockEntity::new,
                    GENERADOR.get()).build(null));

    public static final RegistryObject<net.minecraft.world.inventory.MenuType<com.imcraft.profesiones.block.generador.GeneradorMenu>> GENERADOR_MENU =
            MENUS.register("generador", () -> net.minecraftforge.common.extensions.IForgeMenuType.create(
                    com.imcraft.profesiones.block.generador.GeneradorMenu::client));

    // ------------------------------------------------------------------ 5.15.3a: aceite y biodiésel
    public static final RegistryObject<Block> PRENSA_TORNILLO = BLOCKS.register("prensa_tornillo", () -> new com.imcraft.profesiones.block.aceite.PrensaBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2f, 3f).sound(SoundType.WOOD).noOcclusion()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.aceite.PrensaBlockEntity>> PRENSA_TORNILLO_BE =
            BLOCK_ENTITIES.register("prensa_tornillo", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.aceite.PrensaBlockEntity::new,
                    PRENSA_TORNILLO.get()).build(null));

    // 5.15.3b: rueda hidráulica y molino de aceite de piedras
    public static final RegistryObject<Block> RUEDA_HIDRAULICA = BLOCKS.register("rueda_hidraulica", () -> new com.imcraft.profesiones.block.aceite.RuedaBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2f, 3f).sound(SoundType.WOOD).noOcclusion()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.aceite.RuedaBlockEntity>> RUEDA_HIDRAULICA_BE =
            BLOCK_ENTITIES.register("rueda_hidraulica", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.aceite.RuedaBlockEntity::new,
                    RUEDA_HIDRAULICA.get()).build(null));
    public static final RegistryObject<Block> MOLINO_ACEITE = BLOCKS.register("molino_aceite", () -> new com.imcraft.profesiones.block.aceite.MolinoAceiteBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3f, 6f).sound(SoundType.STONE).noOcclusion()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.aceite.MolinoAceiteBlockEntity>> MOLINO_ACEITE_BE =
            BLOCK_ENTITIES.register("molino_aceite", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.aceite.MolinoAceiteBlockEntity::new,
                    MOLINO_ACEITE.get()).build(null));

    // 5.15.3b: planta de biodiésel (prensa eléctrica, reactor, decantador)
    public static final java.util.Map<com.imcraft.profesiones.block.aceite.PlantaTipo, RegistryObject<Block>> PLANTA = new java.util.EnumMap<>(
            com.imcraft.profesiones.block.aceite.PlantaTipo.class);

    static {
        for (var t : com.imcraft.profesiones.block.aceite.PlantaTipo.values()) {
            RegistryObject<Block> b = BLOCKS.register(t.id, () -> new com.imcraft.profesiones.block.aceite.PlantaBlock(t,
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL).noOcclusion()));
            PLANTA.put(t, b);
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(t.id, () -> new BlockItem(b.get(), new Item.Properties().stacksTo(1))));
        }
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("pinzas_bateria", () -> new com.imcraft.profesiones.item.PinzasItem(new Item.Properties().stacksTo(1))));
        for (String id : new String[]{"agitador_reactor", "tanque_grande_reactor"})
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1))));
    }

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.aceite.PlantaBlockEntity>> PLANTA_BE =
            BLOCK_ENTITIES.register("planta_biodiesel", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.aceite.PlantaBlockEntity::new,
                    PLANTA.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    // 5.15.4: turbina de río, termopar y caldera de vapor
    public static final java.util.Map<com.imcraft.profesiones.block.fuente.FuenteTipo, RegistryObject<Block>> FUENTES = new java.util.EnumMap<>(
            com.imcraft.profesiones.block.fuente.FuenteTipo.class);

    static {
        for (var t : com.imcraft.profesiones.block.fuente.FuenteTipo.values()) {
            RegistryObject<Block> b = BLOCKS.register(t.id, () -> new com.imcraft.profesiones.block.fuente.FuenteBlock(t,
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 6f).sound(SoundType.METAL).noOcclusion()
                            .lightLevel(st -> st.getValue(com.imcraft.profesiones.block.fuente.FuenteBlock.LIT) ? 10 : 0)));
            FUENTES.put(t, b);
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(t.id, () -> new BlockItem(b.get(), new Item.Properties())));
        }
    }

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.fuente.FuenteBlockEntity>> FUENTE_BE =
            BLOCK_ENTITIES.register("fuente_red", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.fuente.FuenteBlockEntity::new,
                    FUENTES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    // 5.15.3c: depósito grande
    public static final RegistryObject<Block> DEPOSITO = BLOCKS.register("deposito_grande", () -> new com.imcraft.profesiones.block.aceite.DepositoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4f, 8f).sound(SoundType.METAL).noOcclusion()));
    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<com.imcraft.profesiones.block.aceite.DepositoBlockEntity>> DEPOSITO_BE =
            BLOCK_ENTITIES.register("deposito_grande", () -> BlockEntityType.Builder.of(com.imcraft.profesiones.block.aceite.DepositoBlockEntity::new,
                    DEPOSITO.get()).build(null));

    static {
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("deposito_grande", () -> new BlockItem(DEPOSITO.get(), new Item.Properties().stacksTo(1))));
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("rueda_hidraulica", () -> new BlockItem(RUEDA_HIDRAULICA.get(), new Item.Properties().stacksTo(1))));
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("molino_aceite", () -> new BlockItem(MOLINO_ACEITE.get(), new Item.Properties().stacksTo(1))));
    }

    static {
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("prensa_tornillo", () -> new BlockItem(PRENSA_TORNILLO.get(), new Item.Properties())));
        for (String id : new String[]{"aceite", "aceite_usado", "biodiesel", "glicerina"})
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(16)
                    .craftRemainder(id.equals("glicerina") ? net.minecraft.world.item.Items.GLASS_BOTTLE : null))));
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("garrafa_biodiesel", () -> new Item(new Item.Properties().stacksTo(1))));
    }

    static {
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("generador", () -> new BlockItem(GENERADOR.get(), new Item.Properties().stacksTo(1)) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack st, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level l,
                                        java.util.List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag f) {
                var t = BlockItem.getBlockEntityData(st);
                int puestas = 0;
                if (t != null) for (int n : t.getIntArray("nivel")) if (n > 0) puestas++;
                tip.add(net.minecraft.network.chat.Component.literal(t == null ? "Bastidor con depósito: ocupa 2 bloques; ponle motor, alternador, radiador y centralita."
                        : String.format(java.util.Locale.ROOT, "%d casillas con pieza · %.1f L de combustible", puestas, t.getDouble("comb") / 1000))
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }));
        for (String id : new String[]{"motor_diesel", "turbocompresor", "devanado_cobre", "radiador", "ventilador_electrico", "centralita",
                "transferencia_automatica", "tanque_extra", "toma_deposito", "filtro_aire", "prefiltro_ciclonico", "silenciador",
                "silenciador_residencial", "arranque_electrico", "carcasa_insonorizada"})
            ENERGIA_ITEMS.add(ModItems.ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(id.equals("filtro_aire") ? 16 : 1)) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack st, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level l,
                                            java.util.List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag f) {
                    tip.add(net.minecraft.network.chat.Component.literal("Pieza del generador armado: clic en el generador para ponerla.")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                    if (st.hasTag() && st.getTag().contains("imcraft_vida"))
                        tip.add(net.minecraft.network.chat.Component.literal("Vida: " + st.getTag().getInt("imcraft_vida") + " %")
                                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                }
            }));
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("garrafa", () -> new com.imcraft.profesiones.item.GarrafaItem(new Item.Properties().stacksTo(16))));
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("garrafa_diesel", () -> new Item(new Item.Properties().stacksTo(1))));
    }

    static {
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("anemometro", () -> new BlockItem(ANEMOMETRO.get(), new Item.Properties())));
        ENERGIA_ITEMS.add(ModItems.ITEMS.register("anemometro_mano", () -> new com.imcraft.profesiones.item.AnemometroItem(new Item.Properties().stacksTo(1))));
        for (var m : com.imcraft.profesiones.block.energia.MejoraEnergia.values())
            if (!m.item.equals("regulador_carga"))   // el regulador ya existía como pieza
                ENERGIA_ITEMS.add(ModItems.ITEMS.register(m.item, () -> new Item(new Item.Properties().stacksTo(16)) {
                    @Override
                    public void appendHoverText(net.minecraft.world.item.ItemStack st, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level l,
                                                java.util.List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag f) {
                        tip.add(net.minecraft.network.chat.Component.literal("Para " + m.tipo.nombre.toLowerCase() + ": " + m.efecto + ".")
                                .withStyle(net.minecraft.ChatFormatting.GRAY));
                        tip.add(net.minecraft.network.chat.Component.literal("Clic en el aparato para ponerla; Shift + llave la quita.")
                                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                    }
                }));
    }

    // ------------------------------------------------------------------ pieza de fragua puesta (4.19.2)
    public static final RegistryObject<Block> PIEZA_PUESTA = BLOCKS.register("pieza_puesta", () -> new PiezaPuestaBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.2f).sound(SoundType.METAL).noOcclusion().noCollission()
                    .noLootTable().lightLevel(st -> st.getValue(PiezaPuestaBlock.ROJO) ? 7 : 0)));

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<PiezaPuestaBlockEntity>> PIEZA_PUESTA_BE =
            BLOCK_ENTITIES.register("pieza_puesta", () -> BlockEntityType.Builder.of(PiezaPuestaBlockEntity::new, PIEZA_PUESTA.get()).build(null));

    // ------------------------------------------------------------------ objetos puestos como decoración (4.20.0)
    public static final RegistryObject<Block> OBJETO_PUESTO = BLOCKS.register("objeto_puesto", () -> new ObjetoPuestoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.2f).sound(SoundType.WOOD).noOcclusion()
                    .dynamicShape().noLootTable()));

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<ObjetoPuestoBlockEntity>> OBJETO_PUESTO_BE =
            BLOCK_ENTITIES.register("objeto_puesto", () -> BlockEntityType.Builder.of(ObjetoPuestoBlockEntity::new, OBJETO_PUESTO.get()).build(null));

    public static void init() {}

    private ModBlocks() {}
}
