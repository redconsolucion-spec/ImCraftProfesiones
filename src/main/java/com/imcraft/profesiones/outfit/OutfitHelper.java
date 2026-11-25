package com.imcraft.profesiones.outfit;

import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Utilidades para saber qué ropa lleva alguien y para crear piezas. */
public final class OutfitHelper {

    public static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /** Por debajo de este estado (25 %) la prenda está rasgada y no cuenta para el bono. */
    public static final float TORN_BELOW = 0.25F;

    /** Estado de la prenda de 0 (destruida) a 1 (nueva). */
    public static float condition(ItemStack stack) {
        if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) return 1F;
        return 1F - (float) stack.getDamageValue() / stack.getMaxDamage();
    }

    public static boolean isTorn(ItemStack stack) {
        return condition(stack) < TORN_BELOW;
    }

    /** El conjunto si lleva las 4 piezas del mismo y ninguna está rasgada; si no, null. */
    @Nullable
    public static Outfit fullSet(LivingEntity entity) {
        Outfit found = null;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!(stack.getItem() instanceof OutfitArmorItem item) || isTorn(stack)) return null;
            if (found == null) found = item.outfit;
            else if (found != item.outfit) return null;
        }
        return found;
    }

    /** Igual que fullSet(entity) pero con 4 piezas sueltas (cabeza, torso, piernas, pies). */
    @Nullable
    public static Outfit fullSet(ItemStack[] pieces) {
        Outfit found = null;
        for (ItemStack stack : pieces) {
            if (stack == null || !(stack.getItem() instanceof OutfitArmorItem item)) return null;
            if (found == null) found = item.outfit;
            else if (found != item.outfit) return null;
        }
        return found;
    }

    public static ItemStack piece(Outfit outfit, int piece) {
        return new ItemStack(ModItems.outfitPiece(outfit, piece));
    }

    private OutfitHelper() {}
}
