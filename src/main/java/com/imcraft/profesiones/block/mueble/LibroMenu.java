package com.imcraft.profesiones.block.mueble;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Pantalla de cofre normal, pero en la estantería solo entran libros y revistas. */
public class LibroMenu extends ChestMenu {

    public LibroMenu(int id, Inventory inv, Container c, int rows) {
        super(ModBlocks.LIBRO_MENU.get(), id, inv, c, rows);
        for (int i = 0; i < rows * 9; i++) {
            Slot old = slots.get(i);
            Slot n = new Slot(c, old.getContainerSlot(), old.x, old.y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return MuebleBlockEntity.esLibro(stack);
                }
            };
            n.index = i;
            slots.set(i, n);
        }
    }

    /** Lado del cliente. */
    public static LibroMenu client(int id, Inventory inv) {
        return new LibroMenu(id, inv, new SimpleContainer(18), 2);
    }
}
