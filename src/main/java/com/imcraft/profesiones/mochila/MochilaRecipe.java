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
 *  - 5.13.2: coser una mejora (mochila + mejora; en la mesa de costura, algunas con máquina) y descoserla (+ tijeras;
 *    la última que se cosió; se recupera el 60 % de las veces).
 *  - 5.13.3: envolver la mochila rota (+ bolsa de plástico o sábana → bulto) y desenvolverla (el bulto solo).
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

    /** Resultado: tipo ("parchar", "llenar", "mejora", "descoser"), la mochila, la nueva y la mejora que interviene. */
    public record Res(String tipo, ItemStack moch, ItemStack out, @org.jetbrains.annotations.Nullable Mochilas.Mejora mejora) {}

    private static Res resolver(List<ItemStack> grid) {
        // 5.13.3: desenvolver (el bulto solo) → la mochila; la bolsa o la sábana se queda en la cuadrícula
        ItemStack bulto = ItemStack.EMPTY;
        int n = 0;
        for (ItemStack st : grid) {
            if (st.isEmpty()) continue;
            n++;
            if (st.getItem() instanceof BultoItem) bulto = st;
        }
        if (!bulto.isEmpty()) {
            ItemStack m = BultoItem.mochila(bulto);
            return n == 1 && !m.isEmpty() ? new Res("desenvolver", bulto, m, null) : null;
        }
        ItemStack moch = ItemStack.EMPTY;
        int parches = 0, hilos = 0, puras = 0, sucias = 0, tijeras = 0, bolsas = 0, sabanas = 0;
        Mochilas.Mejora mej = null;
        int mejs = 0;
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
            else if (st.is(Items.SHEARS)) tijeras++;
            else if (st.is(MochilaRegistro.BOLSA.get())) bolsas++;
            else if (st.is(MochilaRegistro.SABANA.get())) sabanas++;
            else if (st.getItem() instanceof MochilaMejoraItem mi) {
                mej = mi.mejora;
                mejs++;
            } else return null;
        }
        ItemStack out = moch.copy();
        int otros = parches + hilos + puras + sucias + tijeras + mejs + bolsas + sabanas;
        if (bolsas + sabanas > 0) {
            // 5.13.3: envolver la mochila rota
            if (otros != 1 || !MochilaItem.rota(moch)) return null;
            BultoItem como = (BultoItem) (bolsas > 0 ? MochilaRegistro.BULTO_BOLSA.get() : MochilaRegistro.BULTO_SABANA.get());
            return new Res("envolver", moch, BultoItem.envolver(moch.copy(), como), null);
        }
        if (mejs > 0) {
            if (mejs != 1 || otros != 1 || MochilaItem.noAdmite(moch, mej) != null) return null;
            List<String> l = MochilaItem.mejoras(out);
            l.add(mej.clave());
            MochilaItem.ponerMejoras(out, l);
            return new Res("mejora", moch, out, mej);
        }
        if (tijeras > 0) {
            List<String> l = MochilaItem.mejoras(out);
            if (tijeras != 1 || otros != 1 || l.isEmpty()) return null;
            String quita = l.remove(l.size() - 1);
            Mochilas.Mejora qm = Mochilas.MEJORAS.get(quita);
            if (qm != null && qm.tipo() != null) {
                // sus espacios tienen que estar vacíos (5.13.4)
                int veces = 0;
                for (String x : l) if (x.equals(quita)) veces++;
                String grupo = qm.max() > 1 ? quita + (veces + 1) : quita;
                if (!MochilaInventario.grupoVacio(moch, grupo)) return null;
            }
            MochilaItem.ponerMejoras(out, l);
            return new Res("descoser", moch, out, Mochilas.MEJORAS.get(quita));
        }
        if (parches > 0) {
            if (puras + sucias > 0 || hilos != 1 || parches > 4 || moch.getDamageValue() <= 0) return null;
            int max = moch.getMaxDamage();
            out.setDamageValue(Math.max(0, moch.getDamageValue() - (int) Math.ceil(max * 0.25 * parches)));
            return new Res("parchar", moch, out, null);
        }
        if (puras + sucias > 0) {
            if (hilos > 0 || !m.def.id().equals("hidratacion")) return null;
            int tragos = 2 * (puras + sucias);
            if (MochilaItem.agua(moch) + tragos > Mochilas.TRAGOS + 1) return null;
            MochilaItem.llenar(out, tragos, sucias == 0);
            return new Res("llenar", moch, out, null);
        }
        return null;
    }

    /** "parchar", "llenar", "mejora", "descoser", "envolver", "desenvolver" o null. */
    @org.jetbrains.annotations.Nullable
    public static String tipo(List<ItemStack> grid) {
        Res r = resolver(grid);
        return r == null ? null : r.tipo();
    }

    /** Coser una mejora: la mejora (para pedir la máquina de coser), o null. */
    @org.jetbrains.annotations.Nullable
    public static Mochilas.Mejora mejoraACoser(List<ItemStack> grid) {
        Res r = resolver(grid);
        return r != null && r.tipo().equals("mejora") ? r.mejora() : null;
    }

    private static List<ItemStack> grid(CraftingContainer inv) {
        return inv.getItems();
    }

    /** ¿Es parchar, llenar, coser o descoser una mejora? (no es fabricar: sin fallas; coser pide la mesa de costura) */
    public static boolean es(List<ItemStack> grid) {
        return resolver(grid) != null;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return resolver(grid(inv)) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        Res r = resolver(grid(inv));
        if (r == null) return ItemStack.EMPTY;
        // con su NBT de mochila: así onCraftedBy no le pone otra calidad (no es una mochila nueva)
        if (r.out().getItem() instanceof MochilaItem) MochilaItem.datos(r.out());
        return r.out();
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> l = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        Res r = resolver(grid(inv));
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (agua(st) >= 0) l.set(i, new ItemStack(Items.GLASS_BOTTLE));
            else if (st.getItem() instanceof BultoItem b && r != null && r.tipo().equals("desenvolver")) l.set(i, b.envolturaItem());
            else if (st.is(Items.SHEARS)) {
                ItemStack h = st.copyWithCount(1);
                if (h.getDamageValue() + 1 < h.getMaxDamage()) {
                    h.setDamageValue(h.getDamageValue() + 1);
                    l.set(i, h);
                }
            } else if (st.getItem() instanceof MochilaItem && r != null && r.tipo().equals("descoser") && r.mejora() != null
                    && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < 0.6) {
                // se recupera la mejora (a veces se echa a perder al descoserla)
                l.set(i, new ItemStack(MochilaRegistro.MEJORAS.get(r.mejora().clave()).get()));
            }
        }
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
