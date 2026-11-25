package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.data.Outfits;
import com.imcraft.profesiones.outfit.OutfitHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Zombies vestidos al estilo PZ: al aparecer, algunos llevan ropa de una profesión
 * (bombero, policía, granjero...) y a veces la sueltan al morir.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class ZombieOutfits {

    /** Probabilidad de que un zombie nuevo aparezca vestido. */
    private static final float DRESSED_CHANCE = 0.6F;
    /** Probabilidad de llevar cada pieza del conjunto elegido. */
    private static final float PIECE_CHANCE = 0.75F;
    /** Probabilidad de soltar cada pieza al morir. */
    private static final float DROP_CHANCE = 0.12F;

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof Zombie zombie) || zombie.isBaby()) return;
        RandomSource random = zombie.getRandom();
        if (random.nextFloat() > DRESSED_CHANCE) return;

        KitConfig.ZombieOutfit choice = pick(random);
        if (choice == null) return;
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
        for (int i = 0; i < 4; i++) {
            EquipmentSlot slot = OutfitHelper.SLOTS[i];
            if (pieces[i].isEmpty() || !zombie.getItemBySlot(slot).isEmpty() || random.nextFloat() > PIECE_CHANCE) continue;
            zombie.setItemSlot(slot, pieces[i]);
            zombie.setDropChance(slot, DROP_CHANCE);
        }
    }

    /** Ropa al azar según su peso (config/imcraftprof-kits.json, "ropa_zombies"). */
    private static KitConfig.ZombieOutfit pick(RandomSource random) {
        List<KitConfig.ZombieOutfit> list = KitConfig.get().ropa_zombies;
        if (list == null || list.isEmpty()) return null;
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
