package com.imcraft.profesiones.server;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 5.13.0: cortar ropa en retales. Una prenda (propia o de otro mod) + tijeras o cuchillo → retales de su material
 * (la herramienta pierde 1 de vida). La ropa de tela también se deshace sola, sin herramienta → trapos.
 */
public class RetalRecipe extends CustomRecipe {

    public RetalRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** {prenda, herramienta (o vacía)} o null. */
    private static ItemStack[] partes(CraftingContainer inv) {
        ItemStack prenda = ItemStack.EMPTY, herr = ItemStack.EMPTY;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (Retales.esHerramienta(st) && herr.isEmpty()) herr = st;
            else if (prenda.isEmpty() && Retales.material(st) != null) prenda = st;
            else return null;
        }
        if (prenda.isEmpty()) return null;
        if (herr.isEmpty() && !"tela".equals(Retales.material(prenda))) return null;
        return new ItemStack[]{prenda, herr};
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return partes(inv) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        ItemStack[] p = partes(inv);
        return p == null ? ItemStack.EMPTY : Retales.resultado(p[0], !p[1].isEmpty());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> l = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty() || !Retales.esHerramienta(st)) continue;
            ItemStack h = st.copyWithCount(1);
            if (h.isDamageableItem()) {
                if (h.getDamageValue() + 1 < h.getMaxDamage()) {
                    h.setDamageValue(h.getDamageValue() + 1);
                    l.set(i, h);
                }
            } else l.set(i, h);
        }
        return l;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.RETAL.get();
    }
}
