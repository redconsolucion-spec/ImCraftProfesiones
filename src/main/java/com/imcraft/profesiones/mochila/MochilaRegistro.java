package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de las mochilas (5.13.1): un objeto por mochila, el bloque del piso y la ventana. */
public final class MochilaRegistro {

    public static final Map<String, RegistryObject<Item>> ITEMS = new LinkedHashMap<>();

    static {
        for (Mochilas.Mochila m : Mochilas.TODAS.values()) {
            Item.Properties pr = new Item.Properties();
            if (m.id().equals("militar_grande")) pr = pr.rarity(Rarity.UNCOMMON);
            final Item.Properties props = pr;
            ITEMS.put(m.id(), ModItems.ITEMS.register(m.itemId(), () -> new MochilaItem(m, props)));
        }
    }

    /** 5.13.2: mejoras de mochila. Clave: la corta ("correas"). */
    public static final Map<String, RegistryObject<Item>> MEJORAS = new LinkedHashMap<>();

    static {
        for (Mochilas.Mejora m : Mochilas.MEJORAS.values())
            MEJORAS.put(m.clave(), ModItems.ITEMS.register(m.id(), () -> new MochilaMejoraItem(m, new Item.Properties())));
    }

    /** 5.13.3: bolsa de plástico negra y sábana blanca (para envolver la mochila rota) y los dos bultos. */
    public static final RegistryObject<Item> BOLSA = ModItems.ITEMS.register("bolsa_plastico", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SABANA = ModItems.ITEMS.register("sabana", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> BULTO_BOLSA = ModItems.ITEMS.register("bulto_bolsa", () -> new BultoItem("bolsa", new Item.Properties()));
    public static final RegistryObject<Item> BULTO_SABANA = ModItems.ITEMS.register("bulto_sabana", () -> new BultoItem("sabana", new Item.Properties()));

    /** 5.13.5: pilas para la linterna del tirante. */
    public static final RegistryObject<Item> PILAS = ModItems.ITEMS.register("pilas", () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Block> BLOQUE = ModBlocks.BLOCKS.register("mochila_piso",
            () -> new MochilaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.4f).sound(SoundType.WOOL)
                    .noOcclusion().pushReaction(PushReaction.DESTROY)));

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<MochilaBlockEntity>> BE = ModBlocks.BLOCK_ENTITIES.register("mochila_piso",
            () -> BlockEntityType.Builder.of(MochilaBlockEntity::new, BLOQUE.get()).build(null));

    public static final RegistryObject<MenuType<MochilaMenu>> MENU = ModBlocks.MENUS.register("mochila",
            () -> IForgeMenuType.create(MochilaMenu::client));

    /** Carga la clase (y con ella los registros) desde el constructor del mod. */
    public static void init() {}

    private MochilaRegistro() {}
}
