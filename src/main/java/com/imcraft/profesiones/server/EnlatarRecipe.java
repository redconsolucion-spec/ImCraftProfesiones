package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.EnlatadoItem;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SuspiciousStewItem;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * 5.8: enlatar (mesa de cocina). Frasco o lata vacía + 1 a 4 de la misma comida (+ cubeta de agua y fuego cerca = baño María;
 * sin eso se sella igual, con mucho más riesgo) → frasco o lata con la comida (la cubeta regresa vacía). La edad, la falla y el botulismo se ponen
 * al sacarlo ({@link Enlatar#alFabricar}).
 */
public class EnlatarRecipe extends CustomRecipe {

    public EnlatarRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** {envase, agua, comidas...} o null si no cuadra. */
    private static List<ItemStack> partes(CraftingContainer inv) {
        ItemStack envase = ItemStack.EMPTY, agua = ItemStack.EMPTY;
        List<ItemStack> comida = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (Enlatar.esEnvase(st) && envase.isEmpty()) envase = st;
            else if (st.is(Items.WATER_BUCKET) && agua.isEmpty()) agua = st;
            else if (enlatable(st) && (comida.isEmpty() || st.is(comida.get(0).getItem())) && comida.size() < 4) comida.add(st);
            else return null;
        }
        if (envase.isEmpty() || comida.isEmpty()) return null; // 5.8.1: sin agua se sella sin baño María (más riesgo)
        List<ItemStack> l = new ArrayList<>(List.of(envase, agua));
        l.addAll(comida);
        return l;
    }

    private static boolean enlatable(ItemStack st) {
        if (!st.isEdible() || st.getItem() instanceof EnlatadoItem || st.is(ModItems.COMIDA_PODRIDA.get()) || st.is(Items.ROTTEN_FLESH)) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        return id == null || !id.getPath().contains("rotten");
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return partes(inv) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        List<ItemStack> p = partes(inv);
        if (p == null) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(p.get(0).is(ModItems.FRASCO.get()) ? ModItems.FRASCO_LLENO.get() : ModItems.LATA_LLENA.get());
        ItemStack cont = p.get(2).copyWithCount(p.size() - 2);
        CompoundTag t = out.getOrCreateTagElement(EnlatadoItem.TAG);
        t.put("cont", cont.save(new CompoundTag()));
        t.putByte("e", EnlatadoItem.BUENA);
        t.putLong("t", 0);
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> l = super.getRemainingItems(inv);
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (l.get(i).isEmpty() && (st.getItem() instanceof BowlFoodItem || st.getItem() instanceof SuspiciousStewItem))
                l.set(i, new ItemStack(Items.BOWL));
        }
        return l;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.ENLATAR.get();
    }
}
