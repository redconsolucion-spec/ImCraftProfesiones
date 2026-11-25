package com.imcraft.profesiones.outfit;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Outfit;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Material de armadura de un conjunto de ropa.
 * Las texturas puestas están en assets/imcraftprof/textures/models/armor/<id>_layer_1.png y _layer_2.png.
 */
public final class OutfitMaterial implements ArmorMaterial {

    /** Durabilidad base por pieza, igual que Minecraft (casco, torso, piernas, pies). */
    private static final int[] BASE_DURABILITY = {11, 16, 15, 13};

    private final Outfit outfit;

    public OutfitMaterial(Outfit outfit) {
        this.outfit = outfit;
    }

    public static int index(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 0;
            case CHESTPLATE -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
        };
    }

    public static ArmorItem.Type type(int piece) {
        return switch (piece) {
            case 0 -> ArmorItem.Type.HELMET;
            case 1 -> ArmorItem.Type.CHESTPLATE;
            case 2 -> ArmorItem.Type.LEGGINGS;
            default -> ArmorItem.Type.BOOTS;
        };
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return BASE_DURABILITY[index(type)] * outfit.durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return outfit.defense[index(type)];
    }

    @Override
    public int getEnchantmentValue() {
        return 12;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(Items.LEATHER, Items.STRING);
    }

    @Override
    public String getName() {
        return ImcraftProfesiones.MODID + ":" + outfit.id;
    }

    @Override
    public float getToughness() {
        return outfit.toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return 0F;
    }
}
