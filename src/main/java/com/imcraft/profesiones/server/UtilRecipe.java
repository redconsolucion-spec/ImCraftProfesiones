package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.MangoItem;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.PiezaItem;
import com.imcraft.profesiones.item.TallaItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Otras herramientas por componentes (5.1, PROPUESTA §1F). Sin forma; NBT en {@link Tiro#TAG}:
 *  - Caña de pescar: vara tallada + hilo + anzuelo forjado.
 *  - Tijeras: 2 hojas de tijera forjadas (mismo metal) + remaches o pepita de hierro.
 *  - Encendedor: pedernal + eslabón de chispa forjado.
 */
public class UtilRecipe extends CustomRecipe {

    public UtilRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    private static boolean caliente(ItemStack st) {
        CompoundTag t = st.getTagElement(PiezaItem.TAG);
        return t != null && t.getLong("caliente") > 0;
    }

    private static ItemStack resolver(CraftingContainer inv) {
        ItemStack vara = ItemStack.EMPTY, anzuelo = ItemStack.EMPTY, chispero = ItemStack.EMPTY;
        List<ItemStack> tijeras = new ArrayList<>();
        int hilos = 0, pedernal = 0, remaches = 0, n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            n++;
            if (st.getItem() instanceof TallaItem ti && ti.tipo.equals("vara")) {
                if (!vara.isEmpty()) return ItemStack.EMPTY;
                vara = st;
            } else if (st.getItem() instanceof PiezaItem pi) {
                if (caliente(st)) return ItemStack.EMPTY;
                switch (pi.forma) {
                    case "anzuelo" -> { if (!anzuelo.isEmpty()) return ItemStack.EMPTY; anzuelo = st; }
                    case "chispero" -> { if (!chispero.isEmpty()) return ItemStack.EMPTY; chispero = st; }
                    case "tijera" -> tijeras.add(st);
                    default -> { return ItemStack.EMPTY; }
                }
            } else if (st.is(Items.STRING) || st.is(ModItems.CUERDA_FIBRA.get())) hilos++;
            else if (st.is(Items.FLINT)) pedernal++;
            else if (st.is(ModItems.REMACHES.get()) || st.is(Items.IRON_NUGGET)) remaches++;
            else return ItemStack.EMPTY;
        }
        // Caña
        if (!vara.isEmpty()) {
            if (n != 3 || hilos != 1 || anzuelo.isEmpty()) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(Items.FISHING_ROD);
            int cal = cal(MangoItem.calidad(vara));
            CompoundTag t = tag(out, "cana");
            t.putString("madera", MangoItem.madera(vara));
            t.putInt("cal", cal);
            t.putString("metal", PiezaItem.metal(anzuelo));
            t.putInt("calAnzuelo", cal(PiezaItem.calidad(anzuelo)));
            EnsambleRecipe.aplicarCalidad(out, cal);
            return out;
        }
        // Tijeras
        if (!tijeras.isEmpty()) {
            if (n != 3 || tijeras.size() != 2 || remaches != 1) return ItemStack.EMPTY;
            String metal = PiezaItem.metal(tijeras.get(0));
            if (!metal.equals(PiezaItem.metal(tijeras.get(1)))) return ItemStack.EMPTY;
            int cal = Math.round((cal(PiezaItem.calidad(tijeras.get(0))) + cal(PiezaItem.calidad(tijeras.get(1)))) / 2f);
            ItemStack out = new ItemStack(Items.SHEARS);
            CompoundTag t = tag(out, "tijeras");
            t.putString("metal", metal);
            t.putInt("cal", cal);
            EnsambleRecipe.aplicarCalidad(out, cal);
            return out;
        }
        // Encendedor
        if (!chispero.isEmpty()) {
            if (n != 2 || pedernal != 1) return ItemStack.EMPTY;
            int cal = cal(PiezaItem.calidad(chispero));
            ItemStack out = new ItemStack(Items.FLINT_AND_STEEL);
            CompoundTag t = tag(out, "encendedor");
            t.putString("metal", PiezaItem.metal(chispero));
            t.putInt("cal", cal);
            EnsambleRecipe.aplicarCalidad(out, cal);
            return out;
        }
        return ItemStack.EMPTY;
    }

    private static int cal(int c) {
        return c < 0 ? 2 : Math.max(0, Math.min(4, c));
    }

    private static CompoundTag tag(ItemStack out, String tipo) {
        CompoundTag t = out.getOrCreateTagElement(Tiro.TAG);
        t.putString("tipo", tipo);
        return t;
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
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.UTIL.get();
    }
}
