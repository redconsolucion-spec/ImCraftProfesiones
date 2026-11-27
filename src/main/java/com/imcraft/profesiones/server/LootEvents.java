package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Book;
import com.imcraft.profesiones.data.Books;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.data.Outfits;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Dónde aparecen los libros: cofres, bibliotecarios y comerciante errante. */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class LootEvents {

    /** Nivel de botín: 1 = Vol. I, 2 = Vol. I-II, 3 = Vol. II-III. */
    private static final Map<String, Integer> CHEST_TIERS = Map.ofEntries(
            Map.entry("minecraft:chests/village/village_plains_house", 1),
            Map.entry("minecraft:chests/village/village_desert_house", 1),
            Map.entry("minecraft:chests/village/village_savanna_house", 1),
            Map.entry("minecraft:chests/village/village_snowy_house", 1),
            Map.entry("minecraft:chests/village/village_taiga_house", 1),
            Map.entry("minecraft:chests/abandoned_mineshaft", 1),
            Map.entry("minecraft:chests/simple_dungeon", 2),
            Map.entry("minecraft:chests/desert_pyramid", 2),
            Map.entry("minecraft:chests/jungle_temple", 2),
            Map.entry("minecraft:chests/pillager_outpost", 2),
            Map.entry("minecraft:chests/shipwreck_supply", 2),
            Map.entry("minecraft:chests/igloo_chest", 2),
            Map.entry("minecraft:chests/stronghold_library", 3),
            Map.entry("minecraft:chests/woodland_mansion", 3),
            Map.entry("minecraft:chests/ancient_city", 3),
            // The Lost Cities: cofres de los edificios y de los túneles del metro
            Map.entry("lostcities:chests/lostcitychest", 1),
            Map.entry("lostcities:chests/raildungeonchest", 2),
            // Muebles de nuestros edificios (tools/lcgen.py)
            Map.entry("imcraftprof:edificio/libreria", 3),
            Map.entry("imcraftprof:edificio/escuela", 2),
            Map.entry("imcraftprof:edificio/reten", 2),
            Map.entry("imcraftprof:edificio/motel", 1),
            Map.entry("imcraftprof:edificio/iglesia", 1),
            Map.entry("imcraftprof:edificio/carcel", 1),
            Map.entry("imcraftprof:edificio/bomberos", 1),
            Map.entry("imcraftprof:edificio/supermercado", 1),
            Map.entry("imcraftprof:edificio/gasolinera", 1),
            Map.entry("imcraftprof:edificio/bar", 1),
            Map.entry("imcraftprof:edificio/ferreteria", 1),
            Map.entry("imcraftprof:edificio/videoclub", 1),
            Map.entry("imcraftprof:edificio/granja", 1),
            Map.entry("imcraftprof:casa/recamara", 1),
            Map.entry("imcraftprof:casa/sala", 1),
            Map.entry("imcraftprof:casa/oficina", 2),
            Map.entry("imcraftprof:casa/cocina", 1),
            Map.entry("imcraftprof:casa/biblioteca", 3),
            Map.entry("imcraftprof:casa/libros", 2),
            Map.entry("imcraftprof:casa/consultorio", 2),
            Map.entry("imcraftprof:casa/laboratorio", 3),
            Map.entry("imcraftprof:casa/armeria", 2),
            Map.entry("imcraftprof:casa/cochera", 1),
            Map.entry("imcraftprof:casa/comedor", 1)
    );

    /** Cofres donde además sale ropa, trapos y agujas (casas y edificios). */
    private static final java.util.Set<String> CLOTHES_CHESTS = java.util.Set.of(
            "minecraft:chests/village/village_plains_house",
            "minecraft:chests/village/village_desert_house",
            "minecraft:chests/village/village_savanna_house",
            "minecraft:chests/village/village_snowy_house",
            "minecraft:chests/village/village_taiga_house",
            "lostcities:chests/lostcitychest",
            "imcraftprof:casa/recamara",
            "imcraftprof:casa/bodega",
            "imcraftprof:casa/bano",
            "imcraftprof:casa/lavanderia",
            "imcraftprof:casa/cochera",
            "imcraftprof:casa/consultorio",
            "imcraftprof:edificio/motel"
    );

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        String name = event.getName().toString();
        ModLoot.inject(event);
        Integer tier = CHEST_TIERS.get(name);
        if (tier == null) return;

        LootPool.Builder pool = LootPool.lootPool()
                .name(ImcraftProfesiones.MODID + "_libros")
                .setRolls(ConstantValue.exactly(1));

        // Pesos: cuántos "tickets" tiene cada libro vs. no salir nada.
        int emptyWeight;
        switch (tier) {
            case 1 -> {          // ~30 % de probabilidad de libro: Vol. I-II
                addBooks(pool, 1, 2);
                addBooks(pool, 2, 1);
                emptyWeight = 70;
            }
            case 2 -> {          // ~40 %: Vol. II-III
                addBooks(pool, 2, 2);
                addBooks(pool, 3, 1);
                emptyWeight = 45;
            }
            default -> {         // ~60 %: Vol. III-V
                addBooks(pool, 3, 3);
                addBooks(pool, 4, 2);
                addBooks(pool, 5, 1);
                emptyWeight = 40;
            }
        }
        pool.add(EmptyLootItem.emptyItem().setWeight(emptyWeight));
        event.getTable().addPool(pool.build());

        // Ropa en casas y edificios (~45 % de probabilidad de una pieza)
        if (CLOTHES_CHESTS.contains(name)) {
            LootPool.Builder clothes = LootPool.lootPool()
                    .name(ImcraftProfesiones.MODID + "_ropa")
                    .setRolls(ConstantValue.exactly(1));
            int clothesWeight = 0;
            for (Outfit o : Outfits.all()) {
                int w = "civil".equals(o.id) ? 3 : 1;
                for (int i = 0; i < 4; i++) {
                    clothes.add(LootItem.lootTableItem(ModItems.outfitPiece(o, i)).setWeight(w));
                    clothesWeight += w;
                }
            }
            for (var magazine : ModItems.MAGAZINES.values()) {
                clothes.add(LootItem.lootTableItem(magazine.get()).setWeight(1));
                clothesWeight += 1;
            }
            clothes.add(LootItem.lootTableItem(ModItems.TRAPO.get()).setWeight(6));
            clothes.add(LootItem.lootTableItem(ModItems.AGUJA.get()).setWeight(3));
            clothesWeight += 9;
            clothes.add(EmptyLootItem.emptyItem().setWeight(clothesWeight * 6 / 5));
            event.getTable().addPool(clothes.build());
        }
    }

    private static void addBooks(LootPool.Builder pool, int volume, int weight) {
        for (Book b : Books.ofVolume(volume)) {
            pool.add(LootItem.lootTableItem(ModItems.book(b.id)).setWeight(weight));
        }
    }

    // ------------------------------------------------------------ comercio

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != VillagerProfession.LIBRARIAN) return;
        add(event.getTrades().get(2), new BookOffer(1, 10, 6));   // Aprendiz: Vol. I
        add(event.getTrades().get(3), new BookOffer(2, 18, 12));  // Oficial: Vol. II
        add(event.getTrades().get(4), new BookOffer(3, 26, 20));  // Experto: Vol. III
        add(event.getTrades().get(5), new BookOffer(4, 36, 30));  // Maestro: Vol. IV
    }

    @SubscribeEvent
    public static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BookOffer(1, 8, 1));
        event.getRareTrades().add(new BookOffer(2, 18, 1));
    }

    private static void add(@Nullable List<VillagerTrades.ItemListing> list, VillagerTrades.ItemListing listing) {
        if (list != null) list.add(listing);
    }

    /** Vende un libro aleatorio del volumen indicado. */
    private record BookOffer(int volume, int emeralds, int villagerXp) implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            List<Book> options = Books.ofVolume(volume);
            Book b = options.get(random.nextInt(options.size()));
            return new MerchantOffer(
                    new ItemStack(Items.EMERALD, emeralds),
                    new ItemStack(ModItems.book(b.id)),
                    3, villagerXp, 0.05F);
        }
    }

    private LootEvents() {}
}
