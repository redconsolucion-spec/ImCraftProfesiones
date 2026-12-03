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
 *  - mango corto + cuero = mango forrado (conserva madera y calidad);
 *  - 4.24: hacha + mango largo = lanza de madera (estaca afilada; la calidad es la del mango).
 *  - 5.0: hacha + 1 tronco + 1 palo = duela de arco; hacha + 1 tronco + 2 palos = culata de ballesta;
 *  - 5.1: hacha + 1 tronco + 3 palos = vara de caña;
 *  - 5.2: hacha o cuchillo + 2 huesos = mango de hueso.
 * En vez del hacha sirve el cuchillo (4.24). El hacha o el cuchillo se gastan 1. La calidad la pone Componentes al fabricarlo (habilidad de carpintería).
 */
public class TalladoRecipe extends CustomRecipe {

    public TalladoRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** Hacha o cuchillo: lo que sirve para tallar. */
    static boolean esCorte(ItemStack st) {
        return st.getItem() instanceof AxeItem
                || (st.getItem() instanceof com.imcraft.profesiones.item.ArmaItem a && a.tipo.equals("cuchillo"));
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
        int troncos = 0, cueros = 0, palos = 0, huesos = 0;
        String madera = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (esCorte(st)) {
                if (!hacha.isEmpty()) return ItemStack.EMPTY;
                hacha = st;
            } else if (esTronco(st)) {
                String m = maderaDe(st);
                if (madera != null && !madera.equals(m)) return ItemStack.EMPTY;
                madera = m;
                troncos++;
            } else if (st.getItem() instanceof MangoItem mi && (mi.tipo.equals("corto") || mi.tipo.equals("largo"))) {
                if (!mango.isEmpty()) return ItemStack.EMPTY;
                mango = st;
            } else if (st.is(Items.LEATHER)) {
                cueros++;
            } else if (st.is(Items.STICK)) {
                palos++;
            } else if (st.is(Items.BONE)) {
                huesos++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (huesos > 0) {
            if (huesos != 2 || hacha.isEmpty() || !mango.isEmpty() || cueros > 0 || troncos > 0 || palos > 0) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(ModItems.MANGO_HUESO.get());
            MangoItem.poner(out, "hueso", -1);
            return out;
        }
        if (palos > 0) {
            // 5.0: duela (1 palo) o culata (2 palos); 5.1: vara de caña (3 palos)
            if (hacha.isEmpty() || !mango.isEmpty() || cueros > 0 || troncos != 1 || palos > 3) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(palos == 1 ? ModItems.DUELA.get() : palos == 2 ? ModItems.CULATA.get() : ModItems.VARA.get());
            MangoItem.poner(out, madera, -1);
            return out;
        }
        if (mango.getItem() instanceof MangoItem ml && ml.tipo.equals("largo")) {
            if (hacha.isEmpty() || cueros > 0 || troncos > 0) return ItemStack.EMPTY;
            return lanzaMadera(mango);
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

    /** Estaca afilada: la punta y el asta son el mismo mango largo. */
    private static ItemStack lanzaMadera(ItemStack mango) {
        ItemStack out = new ItemStack(ModItems.ARMAS.get("lanza_madera").get());
        String madera = MangoItem.madera(mango);
        int cal = MangoItem.calidad(mango) < 0 ? 2 : MangoItem.calidad(mango);
        EnsambleRecipe.aplicarCalidad(out, cal);
        Componentes.escribir(out, "madera", cal, "normal", "largo", madera, cal, 0, null);
        out.getTagElement(Componentes.TAG).getCompound("hoja").putString("madera", madera);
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
            if (esCorte(st)) {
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
