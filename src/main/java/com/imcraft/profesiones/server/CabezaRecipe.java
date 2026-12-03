package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.CabezaItem;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Cabezas de herramienta (4.23, entrega 3). El acomodo del material dice qué cabeza sale (como la parte de arriba de la
 * receta vanilla): 3 en fila = pico, L = hacha, 2 en vertical = espada, 2 en horizontal = azada, 1 = pala.
 *  - Madera tallada (banco de carpintero): hacha (se gasta 1) + tablones de una sola madera.
 *  - Pedernal desbastado (a mano): solo pedernal.
 *  - Piedra labrada (4.23.3, mesa de trabajo): pico (se gasta 1) + roca, pizarra o piedra negra (tag stone_tool_materials).
 */
public class CabezaRecipe extends CustomRecipe {

    public CabezaRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** Forma según las casillas ocupadas (columna, renglón), o null. */
    static String forma(List<int[]> celdas) {
        if (celdas.isEmpty() || celdas.size() > 3) return null;
        int minX = 99, minY = 99, maxX = -1, maxY = -1;
        for (int[] c : celdas) {
            minX = Math.min(minX, c[0]);
            minY = Math.min(minY, c[1]);
            maxX = Math.max(maxX, c[0]);
            maxY = Math.max(maxY, c[1]);
        }
        int w = maxX - minX + 1, h = maxY - minY + 1, n = celdas.size();
        if (n == 1) return "pala";
        if (n == 2 && w == 1 && h == 2) return "espada";
        if (n == 2 && w == 2 && h == 1) return "azada";
        if (n == 3 && w == 3 && h == 1) return "pico";
        if (n == 3 && w == 2 && h == 2) {
            // hacha: dos arriba y una abajo (a la izquierda o a la derecha)
            boolean arribaIzq = false, arribaDer = false;
            for (int[] c : celdas) {
                if (c[1] == minY && c[0] == minX) arribaIzq = true;
                if (c[1] == minY && c[0] == maxX) arribaDer = true;
            }
            return arribaIzq && arribaDer ? "hacha" : null;
        }
        return null;
    }

    private static ItemStack resolver(CraftingContainer inv) {
        ItemStack hacha = ItemStack.EMPTY, pico = ItemStack.EMPTY;
        String mat = null, madera = null;
        List<int[]> celdas = new ArrayList<>();
        int ancho = inv.getWidth();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof AxeItem) {
                if (!hacha.isEmpty()) return ItemStack.EMPTY;
                hacha = st;
                continue;
            }
            if (st.getItem() instanceof PickaxeItem) {
                if (!pico.isEmpty()) return ItemStack.EMPTY;
                pico = st;
                continue;
            }
            String m;
            if (st.is(ItemTags.PLANKS)) {
                m = "madera";
                String md = TalladoRecipe.maderaDe(st);
                if (madera != null && !madera.equals(md)) return ItemStack.EMPTY;
                madera = md;
            } else if (st.is(ItemTags.STONE_TOOL_MATERIALS)) {
                m = "piedra";
            } else if (st.is(Items.FLINT)) {
                m = "pedernal";
            } else {
                return ItemStack.EMPTY;
            }
            if (mat != null && !mat.equals(m)) return ItemStack.EMPTY;
            mat = m;
            celdas.add(new int[]{i % ancho, i / ancho});
        }
        if (mat == null) return ItemStack.EMPTY;
        // la madera se talla con hacha, la piedra se labra con pico y el pedernal se desbasta a mano
        if (mat.equals("madera") == hacha.isEmpty() || mat.equals("piedra") == pico.isEmpty()) return ItemStack.EMPTY;
        String f = forma(celdas);
        if (f == null) return ItemStack.EMPTY;
        var ro = ModItems.CABEZAS.get(mat + "_" + f);
        if (ro == null) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(ro.get());
        if (madera != null) CabezaItem.poner(out, madera, -1);
        return out;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return !resolver(inv).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        return resolver(inv);
    }

    /** El hacha o el pico regresan con 1 de desgaste. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> r = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < r.size(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof AxeItem || st.getItem() instanceof PickaxeItem) {
                ItemStack h = st.copyWithCount(1);
                if (h.isDamageableItem()) {
                    h.setDamageValue(h.getDamageValue() + 1);
                    if (h.getDamageValue() >= h.getMaxDamage()) h = ItemStack.EMPTY;
                }
                r.set(i, h);
            } else if (st.hasCraftingRemainingItem()) {
                r.set(i, st.getCraftingRemainingItem());
            }
        }
        return r;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.CABEZA.get();
    }
}
