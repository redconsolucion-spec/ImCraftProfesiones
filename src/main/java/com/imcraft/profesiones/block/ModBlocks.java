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

    /** Llamar desde el constructor del mod para que se registren junto con los objetos. */
    public static void init() {}

    private ModBlocks() {}
}
