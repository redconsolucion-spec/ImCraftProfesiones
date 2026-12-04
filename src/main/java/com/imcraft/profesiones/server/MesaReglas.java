package com.imcraft.profesiones.server;

import com.imcraft.profesiones.block.mesa.MesaMenu;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Mesas;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** En qué mesa se hace cada cosa. */
public final class MesaReglas {

    public static boolean activas() {
        return KitConfig.settings().mesas_activas;
    }

    private static List<String> recetas(Mesas.Mesa m) {
        Map<String, List<String>> conf = KitConfig.get().mesas_recetas;
        List<String> l = conf != null ? conf.get(m.id()) : null;
        return l != null ? l : m.recetas();
    }

    public static boolean aMano(ItemStack stack) {
        List<String> l = KitConfig.get().a_mano;
        if (l == null || l.isEmpty()) l = Mesas.A_MANO_DEFECTO;
        for (String p : l) if (RecipeLock.matches(p, stack)) return true;
        return false;
    }

    /** La mesa donde se hace (la mesa de trabajo si no es de ninguna otra). */
    public static Mesas.Mesa mesaPara(ItemStack stack) {
        for (Mesas.Mesa m : Mesas.MESAS) {
            if (m.id().equals("mesa_trabajo")) continue;
            for (String p : recetas(m)) if (!p.equals("*") && RecipeLock.matches(p, stack)) return m;
        }
        return Mesas.get("mesa_trabajo");
    }

    /** null si este objeto se puede hacer en esta ventana; si no, la mesa donde se hace. */
    @Nullable
    public static Mesas.Mesa noAqui(AbstractContainerMenu menu, ItemStack stack) {
        if (!activas() || stack.isEmpty()) return null;
        List<ItemStack> grid = new java.util.ArrayList<>();
        int n = menu instanceof InventoryMenu ? 4 : 9;
        for (int i = 1; i <= n && i < menu.slots.size(); i++) grid.add(menu.getSlot(i).getItem());
        // 5.2: desarmar es del taller mecánico; afilar y enmangar, en cualquier lado
        String taller = TallerRecipe.tipo(grid);
        if ("desarmar".equals(taller)) {
            Mesas.Mesa tm = Mesas.get("taller_mecanico");
            String aqui = menu instanceof MesaMenu mm ? mm.mesa : "mesa_trabajo";
            return menu instanceof InventoryMenu || !tm.id().equals(aqui) ? tm : null;
        }
        if (taller != null) return null;
        if (!(stack.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem) && Enlatar.esAbrir(grid)) return null; // 5.8: abrir
        if (Retales.esCortar(grid)) return null; // 5.13.0: cortar ropa en retales, en cualquier lado
        String mochila = com.imcraft.profesiones.mochila.MochilaRecipe.tipo(grid); // 5.13.1: parchar, llenar; 5.13.2: mejoras
        if ("mejora".equals(mochila)) {
            Mesas.Mesa co = Mesas.get("costura");
            String aqui = menu instanceof MesaMenu mm ? mm.mesa : "mesa_trabajo";
            return menu instanceof InventoryMenu || !co.id().equals(aqui) ? co : null;
        }
        if (mochila != null) return null;
        if (MolerRecipe.esMoler(grid)) {
            // 5.10: moler huesos y bloques de hueso solo en el molino
            Mesas.Mesa mo = Mesas.get("molino");
            String aqui = menu instanceof MesaMenu mm ? mm.mesa : "mesa_trabajo";
            return menu instanceof InventoryMenu || !mo.id().equals(aqui) ? mo : null;
        }
        if (aMano(stack)) return null;
        Mesas.Mesa necesaria = mesaPara(stack);
        // 5.1: poner forro o correas a la armadura es de costura; reajustar las correas, en cualquier lado
        if (Armaduras.aplica(stack)) {
            if (ArmaduraRecipe.esAjuste(grid)) {
                if (!ArmaduraRecipe.poneMaterial(grid)) return null;
                necesaria = Mesas.get("costura");
            }
        }
        if (menu instanceof InventoryMenu) return necesaria;
        String aqui = menu instanceof MesaMenu mm ? mm.mesa : "mesa_trabajo";
        return necesaria.id().equals(aqui) ? null : necesaria;
    }

    private MesaReglas() {}
}
