package com.imcraft.profesiones.item;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Book;
import com.imcraft.profesiones.data.Books;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de objetos: un libro por habilidad y volumen ("libro_combate_1", ...). */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ImcraftProfesiones.MODID);

    /** Clave: id del libro ("combate_1"). */
    public static final Map<String, RegistryObject<Item>> BOOKS = new LinkedHashMap<>();

    static {
        for (Book b : Books.all()) {
            Rarity rarity = b.volume == 1 ? Rarity.COMMON : b.volume == 2 ? Rarity.UNCOMMON : Rarity.RARE;
            BOOKS.put(b.id, ITEMS.register("libro_" + b.id,
                    () -> new SkillBookItem(b, new Item.Properties().stacksTo(1).rarity(rarity))));
        }
    }

    public static Item book(String bookId) {
        return BOOKS.get(bookId).get();
    }

    private ModItems() {}
}
