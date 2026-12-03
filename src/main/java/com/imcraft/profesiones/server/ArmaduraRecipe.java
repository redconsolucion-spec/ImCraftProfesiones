package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.ModItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Forro y correas de la armadura (5.1). Sin forma:
 *  - pieza + forro (tela acolchada, lana o 1 cuero) y/o correa (hilo, trapo; 2 cueros = forro y correas de cuero) → los cambia;
 *  - la pieza sola → reajusta las correas.
 * Poner forro o correas se hace en la mesa de costura ({@link MesaReglas}); reajustar, en cualquier lado.
 */
public class ArmaduraRecipe extends CustomRecipe {

    public ArmaduraRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** null si no es esto; si no, {pieza, forro, correa} ("" = no cambia). */
    private static String[] leer(List<ItemStack> items, ItemStack[] pieza) {
        int cueros = 0, hilos = 0, trapos = 0, lanas = 0, acolchados = 0, n = 0;
        for (ItemStack st : items) {
            if (st.isEmpty()) continue;
            n++;
            if (Armaduras.aplica(st)) {
                if (!pieza[0].isEmpty()) return null;
                pieza[0] = st;
            } else if (st.is(Items.LEATHER)) cueros++;
            else if (st.is(Items.STRING)) hilos++;
            else if (st.is(ModItems.TRAPO.get())) trapos++;
            else if (st.is(ItemTags.WOOL)) lanas++;
            else if (st.is(ModItems.ACOLCHADO.get())) acolchados++;
            else return null;
        }
        if (pieza[0].isEmpty()) return null;
        String forro = "", correa = "";
        int forros = lanas + acolchados;
        if (forros > 1 || hilos + trapos > 1 || cueros > 2) return null;
        if (lanas == 1) forro = "lana";
        if (acolchados == 1) forro = "acolchado";
        if (hilos == 1) correa = "hilo";
        if (trapos == 1) correa = "trapo";
        if (cueros == 2) {
            if (forros > 0 || !correa.isEmpty()) return null;
            forro = "cuero";
            correa = "cuero";
        } else if (cueros == 1) {
            // 1 cuero: forro si no hay otro forro; si ya hay forro, correa
            if (forros == 0) forro = "cuero";
            else if (correa.isEmpty()) correa = "cuero";
            else return null;
        }
        return new String[]{forro, correa, String.valueOf(n)};
    }

    private static ItemStack resolver(CraftingContainer inv) {
        ItemStack[] pieza = {ItemStack.EMPTY};
        String[] r = leer(inv.getItems(), pieza);
        if (r == null) return ItemStack.EMPTY;
        ItemStack out = pieza[0].copyWithCount(1);
        CompoundTag t = out.getOrCreateTagElement(Armaduras.TAG);
        if (r[0].isEmpty() && r[1].isEmpty()) {
            // reajustar: solo si tiene correas y están algo gastadas
            if (t.getString("correa").isEmpty() || t.getInt("uso") == 0) return ItemStack.EMPTY;
            t.putInt("uso", 0);
            return out;
        }
        if (!t.contains("forro")) t.putString("forro", "");
        if (!r[0].isEmpty()) t.putString("forro", r[0]);
        if (!r[1].isEmpty()) {
            t.putString("correa", r[1]);
            t.putInt("uso", 0);
        } else if (!t.contains("correa")) t.putString("correa", "");
        return out;
    }

    /** ¿Lo que hay en la mesa es poner forro o correas? (lleva algo además de la pieza). Para la mesa y para no contar fabricar. */
    public static boolean esAjuste(List<ItemStack> items) {
        ItemStack[] pieza = {ItemStack.EMPTY};
        return leer(items, pieza) != null;
    }

    public static boolean poneMaterial(List<ItemStack> items) {
        ItemStack[] pieza = {ItemStack.EMPTY};
        String[] r = leer(items, pieza);
        return r != null && !(r[0].isEmpty() && r[1].isEmpty());
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return !resolver(inv).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        return resolver(inv);
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.ARMADURA.get();
    }
}
