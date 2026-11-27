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

    private static RegistryObject<Item> item(String name, RegistryObject<Block> b) {
        return ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }

    /** Llamar desde el constructor del mod para que se registren junto con los objetos. */
    public static void init() {}

    private ModBlocks() {}
}
