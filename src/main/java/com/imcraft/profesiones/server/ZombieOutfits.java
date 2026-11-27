package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.data.Outfits;
import com.imcraft.profesiones.outfit.OutfitArmorItem;
import com.imcraft.profesiones.outfit.OutfitHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Zombies vestidos al estilo PZ. La mayoría lleva ropa de calle (algunas piezas);
 * unos pocos llevan un uniforme completo (policía, bombero, militar...).
 * La ropa sale gastada y, al morir, a veces la sueltan con el mismo estado que traían.
 * Todo se ajusta en config/imcraftprof-kits.json ("ajustes" y "ropa_zombies").
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class ZombieOutfits {

    /** Marca para zombies de bases y puestos militares: siempre llevan uniforme militar. */
    public static final String MILITARY_TAG = "imcraftprof_militar";

    private static final String DROP_KEY = "imcraftprof_suelta_ropa";

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof Zombie zombie) || zombie.isBaby()) return;
        KitConfig.Ajustes s = KitConfig.settings();
        RandomSource random = zombie.getRandom();
        boolean military = zombie.getPersistentData().getBoolean(MILITARY_TAG);
        if (!military && random.nextFloat() >= s.zombies_vestidos) return;

        boolean uniform = military || random.nextFloat() < s.zombies_uniforme;
        KitConfig.ZombieOutfit choice = military ? militaryOutfit(random) : pick(random, uniform);
        if (choice == null) return;
        uniform = choice.isUniform();

        ItemStack[] pieces = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        Outfit own = Outfits.get(choice.ropa);
        if (own != null) {
            for (int i = 0; i < 4; i++) pieces[i] = OutfitHelper.piece(own, i);
        }
        if (choice.piezas != null) {
            for (String id : choice.piezas) {
                KitConfig.Entry entry = new KitConfig.Entry();
                entry.item = id;
                ItemStack stack = KitConfig.toStack(entry);
                int i = KitConfig.slotIndex(LivingEntity.getEquipmentSlotForItem(stack));
                if (!stack.isEmpty() && i >= 0) pieces[i] = stack;
            }
        }

        double pieceChance = uniform ? 1.0 : s.zombies_pieza_civil;
        float dropChance = (float) (uniform ? s.zombies_suelta_uniforme : s.zombies_suelta_civil);
        double min = Mth.clamp(Math.min(s.zombies_estado_min, s.zombies_estado_max), 0.01, 1.0);
        double max = Mth.clamp(Math.max(s.zombies_estado_min, s.zombies_estado_max), 0.01, 1.0);
        boolean any = false;
        for (int i = 0; i < 4; i++) {
            EquipmentSlot slot = OutfitHelper.SLOTS[i];
            if (pieces[i].isEmpty() || !zombie.getItemBySlot(slot).isEmpty() || random.nextFloat() >= pieceChance) continue;
            ItemStack stack = pieces[i].copy();
            if (stack.isDamageableItem()) {
                double condition = min + random.nextDouble() * (max - min);
                int damage = (int) Math.round((1.0 - condition) * stack.getMaxDamage());
                stack.setDamageValue(Mth.clamp(damage, 0, stack.getMaxDamage() - 1));
            }
            zombie.setItemSlot(slot, stack);
            // La ropa del mod la soltamos nosotros (conserva su estado); la de otros mods, Minecraft.
            zombie.setDropChance(slot, stack.getItem() instanceof OutfitArmorItem ? 0F : dropChance);
            any = true;
        }
        if (any) zombie.getPersistentData().putFloat(DROP_KEY, dropChance);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie) || zombie.level().isClientSide) return;
        CompoundTag tag = zombie.getPersistentData();
        if (!tag.contains(DROP_KEY) || !event.isRecentlyHit()) return;
        float chance = tag.getFloat(DROP_KEY);
        RandomSource random = zombie.getRandom();
        for (EquipmentSlot slot : OutfitHelper.SLOTS) {
            ItemStack stack = zombie.getItemBySlot(slot);
            if (!(stack.getItem() instanceof OutfitArmorItem) || random.nextFloat() >= chance) continue;
            ItemEntity drop = new ItemEntity(zombie.level(), zombie.getX(), zombie.getY() + 0.5, zombie.getZ(), stack.copy());
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
    }

    /** Uniforme militar de la lista (ropa o piezas con "milit"); si no hay, cualquier uniforme. */
    private static KitConfig.ZombieOutfit militaryOutfit(RandomSource random) {
        List<KitConfig.ZombieOutfit> all = KitConfig.get().ropa_zombies;
        if (all == null) return null;
        List<KitConfig.ZombieOutfit> list = new ArrayList<>();
        for (KitConfig.ZombieOutfit z : all) {
            String text = (z.ropa == null ? "" : z.ropa) + " " + (z.piezas == null ? "" : String.join(" ", z.piezas));
            if (text.toLowerCase().contains("milit")) list.add(z);
        }
        if (list.isEmpty()) return pick(random, true);
        return list.get(random.nextInt(list.size()));
    }

    /** Ropa al azar según su peso, solo del tipo pedido (civil o uniforme); si no hay de ese tipo, cualquiera. */
    private static KitConfig.ZombieOutfit pick(RandomSource random, boolean uniform) {
        List<KitConfig.ZombieOutfit> all = KitConfig.get().ropa_zombies;
        if (all == null || all.isEmpty()) return null;
        List<KitConfig.ZombieOutfit> list = new ArrayList<>();
        for (KitConfig.ZombieOutfit z : all) if (z.isUniform() == uniform && z.peso > 0) list.add(z);
        if (list.isEmpty()) list = all;
        int total = 0;
        for (KitConfig.ZombieOutfit z : list) total += Math.max(0, z.peso);
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        for (KitConfig.ZombieOutfit z : list) {
            roll -= Math.max(0, z.peso);
            if (roll < 0) return z;
        }
        return null;
    }

    private ZombieOutfits() {}
}
