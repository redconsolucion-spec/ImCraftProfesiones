package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.server.EnsambleRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * 5.13.1, en la cuadrícula y en cualquier lado (no es fabricar):
 *  - Parchar: mochila gastada + 1 hilo + 1 a 4 retales de su material (trapos, palos en el huacal) → 25 % por retal.
 *  - Llenar la de hidratación: + botellas de agua (2 tragos cada una; la sin purificar ensucia todo el depósito).
 */
public class MochilaRecipe extends CustomRecipe {

    public MochilaRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    private static boolean esParche(MochilaItem m, ItemStack st) {
        return switch (m.def.parche()) {
            case "trapo" -> st.is(ModItems.TRAPO.get());
            case "madera" -> st.is(Items.STICK);
            default -> ModItems.RETALES.containsKey(m.def.parche()) && st.is(ModItems.RETALES.get(m.def.parche()).get());
        };
    }

    /** 1 = purificada, 0 = sin purificar, -1 = no es agua. */
    private static int agua(ItemStack st) {
        var id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String s = id == null ? "" : id.toString();
        if (s.equals("toughasnails:purified_water_bottle")) return 1;
        if (s.equals("toughasnails:dirty_water_bottle")) return 0;
        if (st.is(Items.POTION) && PotionUtils.getPotion(st) == Potions.WATER) return 0;
        return -1;
    }

    /** {mochila, resultado} o null. */
    private static ItemStack[] resolver(List<ItemStack> grid) {
        ItemStack moch = ItemStack.EMPTY;
        int parches = 0, hilos = 0, puras = 0, sucias = 0;
        for (ItemStack st : grid) {
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof MochilaItem) {
                if (!moch.isEmpty()) return null;
                moch = st;
            }
        }
        if (moch.isEmpty()) return null;
        MochilaItem m = (MochilaItem) moch.getItem();
        for (ItemStack st : grid) {
            if (st.isEmpty() || st == moch) continue;
            if (esParche(m, st)) parches++;
            else if (st.is(Items.STRING)) hilos++;
            else if (agua(st) == 1) puras++;
            else if (agua(st) == 0) sucias++;
            else return null;
        }
        ItemStack out = moch.copy();
        if (parches > 0) {
            if (puras + sucias > 0 || hilos != 1 || parches > 4 || moch.getDamageValue() <= 0) return null;
            int max = moch.getMaxDamage();
            out.setDamageValue(Math.max(0, moch.getDamageValue() - (int) Math.ceil(max * 0.25 * parches)));
            return new ItemStack[]{moch, out};
        }
        if (puras + sucias > 0) {
            if (hilos > 0 || !m.def.id().equals("hidratacion")) return null;
            int tragos = 2 * (puras + sucias);
            if (MochilaItem.agua(moch) + tragos > Mochilas.TRAGOS + 1) return null;
            MochilaItem.llenar(out, tragos, sucias == 0);
            return new ItemStack[]{moch, out};
        }
        return null;
    }

    private static List<ItemStack> grid(CraftingContainer inv) {
        return inv.getItems();
    }

    /** ¿Es parchar o llenar? (no es fabricar: en cualquier lado, sin fallas) */
    public static boolean es(List<ItemStack> grid) {
        return resolver(grid) != null;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return resolver(grid(inv)) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        ItemStack[] r = resolver(grid(inv));
        return r == null ? ItemStack.EMPTY : r[1];
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> l = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (agua(inv.getItem(i)) >= 0) l.set(i, new ItemStack(Items.GLASS_BOTTLE));
        return l;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.MOCHILA.get();
    }
}
