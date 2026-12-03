package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.EnlatadoItem;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 5.8: abrir. Frasco lleno solo → la comida (el frasco regresa vacío). Lata llena + abrelatas o cuchillo → la comida
 * (queda la lata abierta, para refundir; el abrelatas gasta 1 y el cuchillo 2). El botulismo pasa a la comida, escondido.
 */
public class AbrirLataRecipe extends CustomRecipe {

    public AbrirLataRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** {envase lleno, herramienta (o vacía)} o null. */
    private static ItemStack[] partes(CraftingContainer inv) {
        ItemStack env = ItemStack.EMPTY, herr = ItemStack.EMPTY;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof EnlatadoItem && env.isEmpty()) env = st;
            else if ((st.is(ModItems.ABRELATAS.get()) || Enlatar.esCuchillo(st)) && herr.isEmpty()) herr = st;
            else return null;
        }
        if (env.isEmpty() || EnlatadoItem.contenido(env).isEmpty()) return null;
        boolean lata = ((EnlatadoItem) env.getItem()).lata;
        if (lata == herr.isEmpty()) return null;
        return new ItemStack[]{env, herr};
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return partes(inv) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        ItemStack[] p = partes(inv);
        if (p == null) return ItemStack.EMPTY;
        ItemStack cont = EnlatadoItem.contenido(p[0]);
        CompoundTag t = EnlatadoItem.datos(p[0]);
        if (t != null && t.getBoolean("bo")) cont.getOrCreateTagElement(Comida.TAG).putBoolean("bo", true);
        return cont;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> l = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof EnlatadoItem ei) l.set(i, new ItemStack(ei.lata ? ModItems.LATA_ABIERTA.get() : ModItems.FRASCO.get()));
            else if (st.isDamageableItem()) {
                ItemStack h = st.copyWithCount(1);
                int dano = h.getDamageValue() + (st.is(ModItems.ABRELATAS.get()) ? 1 : 2);
                if (dano < h.getMaxDamage()) {
                    h.setDamageValue(dano);
                    l.set(i, h);
                }
            } else if (st.hasCraftingRemainingItem()) l.set(i, st.getCraftingRemainingItem());
            else l.set(i, st.copyWithCount(1)); // cuchillo sin durabilidad: se queda
        }
        return l;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.ABRIR_LATA.get();
    }
}
