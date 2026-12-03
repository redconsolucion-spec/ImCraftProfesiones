package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.MangoItem;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.PiezaItem;
import com.imcraft.profesiones.item.TallaItem;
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

/**
 * Armas de tiro y escudos por componentes (5.0). Sin forma, como el ensamble:
 *  - Arco: duela tallada + hilo o tendón.
 *  - Ballesta: culata tallada + varilla forjada (el arco; su metal da la tensión) + placa forjada (el mecanismo) + hilo o tendón.
 *  - Flechas (4): punta (pedernal, pepita de hierro o púa forjada) + astil (palo = crudo, mango corto = tallado) + pluma opcional.
 *  - Escudo: 6 tablones de una madera + correa (cuero o trapo) + placa forjada opcional (borde).
 * Arcos, ballestas y flechas se hacen en el banco de munición; el escudo, en la mesa de trabajo.
 */
public class TiroRecipe extends CustomRecipe {

    public TiroRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    private static boolean caliente(ItemStack st) {
        CompoundTag t = st.getTagElement(PiezaItem.TAG);
        return t != null && t.getLong("caliente") > 0;
    }

    private static ItemStack resolver(CraftingContainer inv) {
        ItemStack duela = ItemStack.EMPTY, culata = ItemStack.EMPTY, varilla = ItemStack.EMPTY, placa = ItemStack.EMPTY,
                pua = ItemStack.EMPTY, mango = ItemStack.EMPTY;
        int cuerdas = 0, tendones = 0, fibras = 0, pedernal = 0, pepitas = 0, palos = 0, plumas = 0, tablones = 0, cueros = 0, trapos = 0, n = 0;
        String madera = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            n++;
            if (st.getItem() instanceof TallaItem ti) {
                if (ti.tipo.equals("duela")) { if (!duela.isEmpty()) return ItemStack.EMPTY; duela = st; }
                else if (ti.tipo.equals("culata")) { if (!culata.isEmpty()) return ItemStack.EMPTY; culata = st; }
                else return ItemStack.EMPTY;
            } else if (st.getItem() instanceof PiezaItem pi) {
                if (caliente(st)) return ItemStack.EMPTY;
                switch (pi.forma) {
                    case "varilla" -> { if (!varilla.isEmpty()) return ItemStack.EMPTY; varilla = st; }
                    case "placa" -> { if (!placa.isEmpty()) return ItemStack.EMPTY; placa = st; }
                    case "pua" -> { if (!pua.isEmpty()) return ItemStack.EMPTY; pua = st; }
                    default -> { return ItemStack.EMPTY; }
                }
            } else if (st.getItem() instanceof MangoItem mi && mi.tipo.equals("corto")) {
                if (!mango.isEmpty()) return ItemStack.EMPTY;
                mango = st;
            } else if (st.is(Items.STRING)) cuerdas++;
            else if (st.is(ModItems.TENDON.get())) tendones++;
            else if (st.is(ModItems.CUERDA_FIBRA.get())) fibras++; // 5.2
            else if (st.is(Items.FLINT)) pedernal++;
            else if (st.is(Items.IRON_NUGGET)) pepitas++;
            else if (st.is(Items.STICK)) palos++;
            else if (st.is(Items.FEATHER)) plumas++;
            else if (st.is(Items.LEATHER)) cueros++;
            else if (st.is(ModItems.TRAPO.get())) trapos++;
            else if (st.is(ItemTags.PLANKS)) {
                String m = TalladoRecipe.maderaDe(st);
                if (madera != null && !madera.equals(m)) return ItemStack.EMPTY;
                madera = m;
                tablones++;
            } else return ItemStack.EMPTY;
        }
        String cuerda = tendones > 0 ? "tendon" : fibras > 0 ? "fibra" : "hilo";
        boolean unaCuerda = cuerdas + tendones + fibras == 1;

        // Arco
        if (!duela.isEmpty()) {
            if (n != 2 || !unaCuerda) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(Items.BOW);
            int cal = cal(MangoItem.calidad(duela));
            CompoundTag t = tag(out, "arco");
            t.putString("madera", MangoItem.madera(duela));
            t.putInt("cal", cal);
            t.putString("cuerda", cuerda);
            EnsambleRecipe.aplicarCalidad(out, cal);
            return out;
        }
        // Ballesta
        if (!culata.isEmpty()) {
            if (n != 4 || !unaCuerda || varilla.isEmpty() || placa.isEmpty()) return ItemStack.EMPTY;
            String metal = PiezaItem.metal(varilla);
            if (!Tiro.TENSION_METAL.containsKey(metal)) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(Items.CROSSBOW);
            int cc = cal(MangoItem.calidad(culata)), ca = cal(PiezaItem.calidad(varilla));
            CompoundTag t = tag(out, "ballesta");
            t.putString("madera", MangoItem.madera(culata));
            t.putInt("cal", cc);
            t.putString("metal", metal);
            t.putInt("calArco", ca);
            t.putString("cuerda", cuerda);
            EnsambleRecipe.aplicarCalidad(out, Math.round((cc + ca) / 2f));
            return out;
        }
        // Escudo
        if (tablones > 0) {
            if (tablones != 6 || cueros + trapos != 1 || n != 7 + (placa.isEmpty() ? 0 : 1)) return ItemStack.EMPTY;
            String ref = placa.isEmpty() ? "" : PiezaItem.metal(placa);
            if (!ref.isEmpty() && !Tiro.TENSION_METAL.containsKey(ref)) return ItemStack.EMPTY;
            int cal = (placa.isEmpty() ? 2 : cal(PiezaItem.calidad(placa))) - (trapos > 0 ? 1 : 0);
            cal = Math.max(0, cal);
            ItemStack out = new ItemStack(Items.SHIELD);
            CompoundTag t = tag(out, "escudo");
            t.putString("madera", madera);
            t.putInt("cal", cal);
            t.putString("refuerzo", ref);
            t.putString("correa", trapos > 0 ? "trapo" : "cuero");
            EnsambleRecipe.aplicarCalidad(out, cal);
            return out;
        }
        // Flechas
        int puntas = pedernal + pepitas + (pua.isEmpty() ? 0 : 1);
        int astiles = palos + (mango.isEmpty() ? 0 : 1);
        if (puntas != 1 || astiles != 1 || plumas > 1 || n != 2 + plumas) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(Items.ARROW, 4);
        CompoundTag t = tag(out, "flecha");
        if (!pua.isEmpty()) {
            String metal = PiezaItem.metal(pua);
            if (!Tiro.TENSION_METAL.containsKey(metal)) return ItemStack.EMPTY;
            t.putString("punta", "forjada");
            t.putString("metal", metal);
        } else t.putString("punta", pepitas > 0 ? "hierro" : "pedernal");
        t.putString("astil", mango.isEmpty() ? "crudo" : "tallado");
        t.putBoolean("plumas", plumas > 0);
        return out;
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
        return EnsambleRecipe.TIRO.get();
    }
}
