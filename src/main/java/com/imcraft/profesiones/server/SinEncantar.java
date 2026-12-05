package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * 5.19.3: encantar bloqueado por cualquier medio. Los encantamientos solo salen de la fabricación del mod (maestría y
 * Leyenda). Se cierra la mesa de encantamientos; el yunque solo renombra (no encanta, no junta, no repara); el botín vanilla
 * y la pesca pierden sus encantamientos (el libro encantado queda en libro); los monstruos sueltan su equipo sin encantar;
 * los aldeanos y el vendedor ambulante no ofrecen nada encantado. La piedra de afilar sí deja quitar.
 * Ajuste {@code encantar_bloqueado}.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class SinEncantar {

    public static boolean activo() {
        return KitConfig.settings().encantar_bloqueado;
    }

    /** Lo hizo el mod (maestría, Leyenda, temple, alma): se respeta. */
    private static boolean delMod(ItemStack st) {
        CompoundTag t = st.getTag();
        if (t == null) return false;
        for (String k : t.getAllKeys()) if (k.startsWith("imcraft")) return true;
        return false;
    }

    /** ¿Trae encantamientos que no son del mod? */
    public static boolean sucio(ItemStack st) {
        if (st.isEmpty() || delMod(st)) return false;
        return st.is(Items.ENCHANTED_BOOK) || st.isEnchanted();
    }

    /** Le quita los encantamientos (el libro encantado queda en libro). */
    public static ItemStack limpiar(ItemStack st) {
        if (!sucio(st)) return st;
        if (st.is(Items.ENCHANTED_BOOK)) return new ItemStack(Items.BOOK, st.getCount());
        ItemStack c = st.copy();
        EnchantmentHelper.setEnchantments(Map.of(), c);
        CompoundTag t = c.getTag();
        if (t != null) {
            t.remove("Enchantments");
            t.remove("RepairCost");
            if (t.isEmpty()) c.setTag(null);
        }
        return c;
    }

    // ------------------------------------------------------------------ mesa de encantamientos

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMesa(PlayerInteractEvent.RightClickBlock e) {
        if (!activo() || e.getEntity().isShiftKeyDown() && !e.getItemStack().isEmpty()) return;   // con Shift y algo en la mano: colocar
        if (!(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof EnchantmentTableBlock)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        Player p = e.getEntity();
        if (!e.getLevel().isClientSide)
            p.displayClientMessage(Component.literal("Las letras no te dicen nada: aquí no se encanta.").withStyle(ChatFormatting.GRAY), true);
    }

    // ------------------------------------------------------------------ yunque: solo renombrar

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onYunque(AnvilUpdateEvent e) {
        // con algo en la segunda casilla el yunque encanta, junta o repara: nada de eso (reparar, solo con lo del mod)
        if (activo() && !e.getRight().isEmpty()) e.setCanceled(true);
    }

    // ------------------------------------------------------------------ monstruos

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent e) {
        if (!activo() || e.getEntity() instanceof Player) return;
        for (ItemEntity ie : e.getDrops()) if (sucio(ie.getItem())) ie.setItem(limpiar(ie.getItem()));
    }

    // ------------------------------------------------------------------ aldeanos y vendedor ambulante

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTratos(VillagerTradesEvent e) {
        if (!activo()) return;
        for (List<VillagerTrades.ItemListing> l : e.getTrades().values()) envolver(l);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTratosAmbulante(WandererTradesEvent e) {
        if (!activo()) return;
        envolver(e.getGenericTrades());
        envolver(e.getRareTrades());
    }

    private static void envolver(List<VillagerTrades.ItemListing> l) {
        for (int i = 0; i < l.size(); i++) {
            VillagerTrades.ItemListing orig = l.get(i);
            l.set(i, (trader, r) -> {
                MerchantOffer o = orig.getOffer(trader, r);
                return o == null || sucio(o.getResult()) || sucio(o.getCostA()) ? null : o;
            });
        }
    }

    // ------------------------------------------------------------------ botín (cofres, pesca, tablas de monstruos)

    public static final class Botin extends LootModifier {
        public Botin(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
            if (!activo()) return loot;
            for (int i = 0; i < loot.size(); i++) if (sucio(loot.get(i))) loot.set(i, limpiar(loot.get(i)));
            return loot;
        }

        @Override
        public Codec<? extends IGlobalLootModifier> codec() {
            return ZoneLoot.SIN_ENCANTAR.get();
        }
    }

    private SinEncantar() {}
}
