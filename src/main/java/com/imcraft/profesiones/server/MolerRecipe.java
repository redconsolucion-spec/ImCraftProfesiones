package com.imcraft.profesiones.server;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 5.10: moler en el molino (lo exige MesaReglas). Huesos solos → 3 de polvo de hueso cada uno; bloques de hueso solos → 8 cada uno.
 * (Triturar un hueso a golpes en la mesa de trabajo da solo 1: TriturarRecipe.)
 */
public class MolerRecipe extends CustomRecipe {

    private static final TagKey<Item> HUESOS = ItemTags.create(new ResourceLocation("forge", "bones"));

    public MolerRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    private static int rinde(ItemStack st) {
        if (st.is(Items.BONE_BLOCK)) return 8;
        if (st.is(Items.BONE) || st.is(HUESOS)) return 3;
        return 0;
    }

    /** Total de polvo, o 0 si la cuadrícula no es una molienda (todo huesos o todo bloques de hueso). */
    private static int total(List<ItemStack> grid) {
        int n = 0, tipo = 0;
        for (ItemStack st : grid) {
            if (st.isEmpty()) continue;
            int r = rinde(st);
            if (r == 0 || (tipo != 0 && tipo != r)) return 0;
            tipo = r;
            n += r;
        }
        return Math.min(64, n);
    }

    /** ¿Es una molienda? (para mandarla al molino). */
    public static boolean esMoler(List<ItemStack> grid) {
        return total(grid) > 0;
    }

    private static List<ItemStack> grid(CraftingContainer inv) {
        List<ItemStack> l = new java.util.ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) l.add(inv.getItem(i));
        return l;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return total(grid(inv)) > 0;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        int n = total(grid(inv));
        return n > 0 ? new ItemStack(Items.BONE_MEAL, n) : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.MOLER.get();
    }
}
