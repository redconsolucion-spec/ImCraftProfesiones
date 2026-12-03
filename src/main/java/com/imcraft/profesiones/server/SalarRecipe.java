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

/**
 * 5.6: salar y desalar en la mesa de trabajo.
 * Salar: 1 carne o pescado + 1 sal ({@code forge:salt}) → la misma pieza, salada (dura mucho; da sed).
 * Desalar: 1 pieza salada + cubeta de agua → sin sal (la cubeta regresa vacía).
 */
public class SalarRecipe extends CustomRecipe {

    private static final TagKey<Item> SAL = ItemTags.create(new ResourceLocation("forge", "salt"));

    public SalarRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** {pieza, sal, agua} o null si no cuadra. */
    private static ItemStack[] partes(CraftingContainer inv) {
        ItemStack pieza = ItemStack.EMPTY, sal = ItemStack.EMPTY, agua = ItemStack.EMPTY;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.is(SAL) && sal.isEmpty()) sal = st;
            else if (st.is(Items.WATER_BUCKET) && agua.isEmpty()) agua = st;
            else if (Comida.esCarneOPescado(st) && pieza.isEmpty()) pieza = st;
            else return null;
        }
        if (pieza.isEmpty() || sal.isEmpty() == agua.isEmpty()) return null;
        if (!sal.isEmpty() && Comida.salada(pieza)) return null;
        if (!agua.isEmpty() && !Comida.salada(pieza)) return null;
        return new ItemStack[]{pieza, sal, agua};
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return partes(inv) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        ItemStack[] p = partes(inv);
        if (p == null) return ItemStack.EMPTY;
        ItemStack out = p[0].copyWithCount(1);
        Comida.marcarSal(out, !p[1].isEmpty());
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.SALAR.get();
    }
}
