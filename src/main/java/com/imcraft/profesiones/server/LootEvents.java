package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Book;
import com.imcraft.profesiones.data.Books;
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
            Map.entry("chests/village/village_plains_house", 1),
            Map.entry("chests/village/village_desert_house", 1),
            Map.entry("chests/village/village_savanna_house", 1),
            Map.entry("chests/village/village_snowy_house", 1),
            Map.entry("chests/village/village_taiga_house", 1),
            Map.entry("chests/abandoned_mineshaft", 1),
            Map.entry("chests/simple_dungeon", 2),
            Map.entry("chests/desert_pyramid", 2),
            Map.entry("chests/jungle_temple", 2),
            Map.entry("chests/pillager_outpost", 2),
            Map.entry("chests/shipwreck_supply", 2),
            Map.entry("chests/igloo_chest", 2),
            Map.entry("chests/stronghold_library", 3),
            Map.entry("chests/woodland_mansion", 3),
            Map.entry("chests/ancient_city", 3)
    );

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (!"minecraft".equals(name.getNamespace())) return;
        Integer tier = CHEST_TIERS.get(name.getPath());
        if (tier == null) return;

        LootPool.Builder pool = LootPool.lootPool()
                .name(ImcraftProfesiones.MODID + "_libros")
                .setRolls(ConstantValue.exactly(1));

        // Pesos: cuántos "tickets" tiene cada libro vs. no salir nada.
        int emptyWeight;
        switch (tier) {
            case 1 -> {          // ~30 % de probabilidad de libro
                addBooks(pool, 1, 1);
                emptyWeight = 21;
            }
            case 2 -> {          // ~40 %
                addBooks(pool, 1, 2);
                addBooks(pool, 2, 1);
                emptyWeight = 40;
            }
            default -> {         // ~60 %
                addBooks(pool, 2, 2);
                addBooks(pool, 3, 1);
                emptyWeight = 18;
            }
        }
        pool.add(EmptyLootItem.emptyItem().setWeight(emptyWeight));
        event.getTable().addPool(pool.build());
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
        add(event.getTrades().get(3), new BookOffer(2, 20, 12));  // Oficial: Vol. II
        add(event.getTrades().get(4), new BookOffer(3, 32, 20));  // Experto: Vol. III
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
