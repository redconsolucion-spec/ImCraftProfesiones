package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.MangoItem;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Tallado (4.21, entrega 2), en el banco de carpintero:
 *  - hacha + 1 tronco = 2 mangos cortos de esa madera;
 *  - hacha + 2 troncos de la misma madera = 1 mango largo;
 *  - mango corto + cuero = mango forrado (conserva madera y calidad).
 * El hacha se gasta 1. La calidad la pone Componentes al fabricarlo (habilidad de carpintería).
 */
public class TalladoRecipe extends CustomRecipe {

    public TalladoRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    static boolean esTronco(ItemStack st) {
        return st.is(ItemTags.LOGS) || st.is(Items.BAMBOO_BLOCK) || st.is(Items.STRIPPED_BAMBOO_BLOCK);
    }

    /** Madera de un tronco: roble, abedul, abeto, roble_oscuro, acacia, jungla, mangle, cerezo, bambu, carmesi, distorsionada u otra. */
    public static String maderaDe(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null) return "otra";
        String p = rl.getPath().replace("stripped_", "");
        if (p.startsWith("dark_oak")) return "roble_oscuro";
        if (p.startsWith("oak")) return "roble";
        if (p.startsWith("birch")) return "abedul";
        if (p.startsWith("spruce")) return "abeto";
        if (p.startsWith("acacia")) return "acacia";
        if (p.startsWith("jungle")) return "jungla";
        if (p.startsWith("mangrove")) return "mangle";
        if (p.startsWith("cherry")) return "cerezo";
        if (p.startsWith("bamboo")) return "bambu";
        if (p.startsWith("crimson")) return "carmesi";
        if (p.startsWith("warped")) return "distorsionada";
        return "otra";
    }

    private static ItemStack resolver(CraftingContainer inv) {
        ItemStack hacha = ItemStack.EMPTY, mango = ItemStack.EMPTY;
        int troncos = 0, cueros = 0;
        String madera = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof AxeItem) {
                if (!hacha.isEmpty()) return ItemStack.EMPTY;
                hacha = st;
            } else if (esTronco(st)) {
                String m = maderaDe(st);
                if (madera != null && !madera.equals(m)) return ItemStack.EMPTY;
                madera = m;
                troncos++;
            } else if (st.getItem() instanceof MangoItem mi && mi.tipo.equals("corto")) {
                if (!mango.isEmpty()) return ItemStack.EMPTY;
                mango = st;
            } else if (st.is(Items.LEATHER)) {
                cueros++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (!mango.isEmpty()) {
            if (cueros != 1 || troncos > 0 || !hacha.isEmpty()) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(ModItems.MANGO_FORRADO.get());
            MangoItem.poner(out, MangoItem.madera(mango), MangoItem.calidad(mango));
            return out;
        }
        if (hacha.isEmpty() || cueros > 0 || troncos < 1 || troncos > 2) return ItemStack.EMPTY;
        ItemStack out = troncos == 1 ? new ItemStack(ModItems.MANGO_CORTO.get(), 2) : new ItemStack(ModItems.MANGO_LARGO.get());
        MangoItem.poner(out, madera, -1);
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

    /** El hacha regresa con 1 de desgaste. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> r = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < r.size(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof AxeItem) {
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
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.TALLADO.get();
    }
}
