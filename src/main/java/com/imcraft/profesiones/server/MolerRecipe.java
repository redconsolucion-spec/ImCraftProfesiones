package com.imcraft.profesiones.server;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 5.10: moler en el molino (lo exige MesaReglas). Huesos solos → 2 de polvo de hueso cada uno; bloques de hueso solos → 6 cada uno;
 * con la cuchilla 3 y 8 (5.10.1). Después de cada tanda el molino sigue girando un rato ({@link #espera}) y no muele otra.
 * (Triturar un hueso a golpes en la mesa de trabajo da solo 1: TriturarRecipe.)
 */
public class MolerRecipe extends CustomRecipe {

    private static final TagKey<Item> HUESOS = ItemTags.create(new ResourceLocation("forge", "bones"));

    public MolerRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** 1 = hueso, 2 = bloque de hueso, 0 = otra cosa. */
    private static int tipo(ItemStack st) {
        if (st.is(Items.BONE_BLOCK)) return 2;
        if (st.is(Items.BONE) || st.is(HUESOS)) return 1;
        return 0;
    }

    /** {huesos, bloques}, o null si la cuadrícula no es una molienda (todo huesos o todo bloques de hueso). */
    private static int[] cuenta(List<ItemStack> grid) {
        int[] n = new int[2];
        int tipo = 0;
        for (ItemStack st : grid) {
            if (st.isEmpty()) continue;
            int t = tipo(st);
            if (t == 0 || (tipo != 0 && tipo != t)) return null;
            tipo = t;
            n[t - 1]++;
        }
        return tipo == 0 ? null : n;
    }

    private static int total(List<ItemStack> grid, boolean cuchilla) {
        int[] n = cuenta(grid);
        return n == null ? 0 : Math.min(64, n[0] * (cuchilla ? 3 : 2) + n[1] * (cuchilla ? 8 : 6));
    }

    /** ¿Es una molienda? (para mandarla al molino). */
    public static boolean esMoler(List<ItemStack> grid) {
        return cuenta(grid) != null;
    }

    /** Ticks que gira el molino por esta tanda: 1 s por hueso, 3 s por bloque; motor con luz ×0.25, muelas ×0.75. */
    public static long espera(List<ItemStack> grid, com.imcraft.profesiones.block.mesa.MesaBlockEntity be) {
        int[] n = cuenta(grid);
        if (n == null) return 0;
        double t = n[0] * 20 + n[1] * 60;
        if (be != null) {
            if (be.tieneEspecial("motor") && be.energia == 1) t *= 0.25;
            if (be.tieneEspecial("muelas")) t *= 0.75;
        }
        return Math.round(t);
    }

    /** La mesa donde está la cuadrícula (si es una mesa propia). */
    @javax.annotation.Nullable
    private static com.imcraft.profesiones.block.mesa.MesaBlockEntity mesa(CraftingContainer inv, Level level) {
        if (level == null || !(inv instanceof com.imcraft.profesiones.mixin.CraftingMenuAccessor acc)) return null;
        return acc.imcraft$menu() instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm
                ? com.imcraft.profesiones.block.mesa.MesaBlock.datos(level, mm.pos) : null;
    }

    private Level ultimo;

    /** Al sacar el polvo: el molino se queda girando la tanda. */
    public static void alFabricar(ItemStack st, net.minecraft.server.level.ServerPlayer p) {
        if (!st.is(Items.BONE_MEAL) || !(p.containerMenu instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm) || !mm.mesa.equals("molino")) return;
        List<ItemStack> g = new java.util.ArrayList<>();
        for (int i = 1; i <= 9 && i < mm.slots.size(); i++) g.add(mm.getSlot(i).getItem());
        var be = com.imcraft.profesiones.block.mesa.MesaBlock.datos(p.level(), mm.pos);
        if (be != null && esMoler(g)) {
            long t = espera(g, be);
            be.moliendoHasta = p.level().getGameTime() + t;
            // 5.11: animación (muela girando, partículas, sonido) en los clientes
            int vel = (int) Math.round(100 * (be.tieneEspecial("motor") && be.energia == 1 ? 4 : 1) * (be.tieneEspecial("muelas") ? 1.25 : 1));
            p.level().blockEvent(mm.pos, be.getBlockState().getBlock(), com.imcraft.profesiones.block.mesa.MolinoEfectos.EVENTO,
                    (int) Math.min(0xFFF, Math.max(1, t)) | (vel << 12));
        }
    }

    /** Aviso en la ventana mientras gira: segundos que faltan; 0 = acaba de terminar (volver a calcular la receta); -1 = nada. */
    public static int faltan(net.minecraft.world.inventory.AbstractContainerMenu menu, net.minecraft.world.entity.player.Player p) {
        if (!(menu instanceof com.imcraft.profesiones.block.mesa.MesaMenu mm) || !mm.mesa.equals("molino")) return -1;
        List<ItemStack> g = new java.util.ArrayList<>();
        for (int i = 1; i <= 9 && i < mm.slots.size(); i++) g.add(mm.getSlot(i).getItem());
        if (!esMoler(g)) return -1;
        var be = com.imcraft.profesiones.block.mesa.MesaBlock.datos(p.level(), mm.pos);
        if (be == null || be.moliendoHasta == 0) return -1;
        long t = be.moliendoHasta - p.level().getGameTime();
        if (t > 0) return (int) Math.ceil(t / 20.0);
        be.moliendoHasta = 0;
        return 0;
    }

    private static List<ItemStack> grid(CraftingContainer inv) {
        List<ItemStack> l = new java.util.ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) l.add(inv.getItem(i));
        return l;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        if (!esMoler(grid(inv))) return false;
        ultimo = level;
        var be = mesa(inv, level);
        // sigue girando la tanda anterior
        return be == null || level.isClientSide || be.moliendoHasta <= level.getGameTime();
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        var be = mesa(inv, ultimo);
        int n = total(grid(inv), be != null && be.tieneEspecial("cuchilla"));
        return n > 0 ? new ItemStack(Items.BONE_MEAL, n) : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.MOLER.get();
    }
}
