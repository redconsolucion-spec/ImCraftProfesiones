package com.imcraft.profesiones.block.mesa;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.LimpiezaItem;
import com.imcraft.profesiones.item.MejoraItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * La ventana de crafteo de una mesa propia: la cuadrícula 3x3 de vanilla (con libro de recetas) más un panel con
 * 3 espacios de mejoras y uno de limpieza. Qué se puede hacer aquí lo decide RecipeLock.
 */
public class MesaMenu extends CraftingMenu {

    /** Posición del panel (a la derecha de la ventana de vanilla). */
    public static final int PANEL_X = 180;
    public static final int MEJORA_Y = 98, LIMPIEZA_Y = 142;
    public static final int PRIMER_EXTRA = 46;

    public final String mesa;
    public final BlockPos pos;
    public final ContainerData datos;
    private final ContainerLevelAccess acceso;

    public MesaMenu(int id, Inventory inv, String mesa, BlockPos pos, MesaBlockEntity be) {
        this(id, inv, mesa, pos, ContainerLevelAccess.create(inv.player.level(), pos), be.extras, be.datos);
    }

    private MesaMenu(int id, Inventory inv, String mesa, BlockPos pos, ContainerLevelAccess acceso, Container extras, ContainerData datos) {
        super(id, inv, acceso);
        this.mesa = mesa;
        this.pos = pos;
        this.acceso = acceso;
        this.datos = datos;
        for (int i = 0; i < 3; i++) {
            final int espacio = i;
            addSlot(new Slot(extras, i, PANEL_X + 8 + i * 22, MEJORA_Y) {
                @Override
                public boolean mayPlace(ItemStack st) {
                    return st.getItem() instanceof MejoraItem mi && mi.mejora.mesa().equals(mesa) && mi.mejora.espacio() == espacio;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addSlot(new Slot(extras, 3, PANEL_X + 8, LIMPIEZA_Y) {
            @Override
            public boolean mayPlace(ItemStack st) {
                return st.getItem() instanceof LimpiezaItem;
            }
        });
        addDataSlots(datos);
    }

    public static MesaMenu client(int id, Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String mesa = buf.readUtf();
        return new MesaMenu(id, inv, mesa, pos, ContainerLevelAccess.NULL, new SimpleContainer(4), new SimpleContainerData(9));
    }

    public float suciedad() {
        return datos.get(0) / 10F;
    }

    public float desgaste() {
        return datos.get(1) / 10F;
    }

    /** 0 no aplica, 1 con corriente, 2 sin corriente. */
    public int energia() {
        return datos.get(8);
    }

    @Override
    public MenuType<?> getType() {
        return ModBlocks.MESA_MENU.get();
    }

    @Override
    public boolean stillValid(Player player) {
        return acceso.evaluate((level, p) -> level.getBlockState(p).getBlock() instanceof MesaBlock
                && player.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= 64.0, true);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < PRIMER_EXTRA) {
            Slot s = slots.get(index);
            ItemStack st = s.getItem();
            // Mejoras y limpieza del inventario van directo a su espacio
            if (index >= 10 && (st.getItem() instanceof MejoraItem || st.getItem() instanceof LimpiezaItem)) {
                ItemStack copia = st.copy();
                if (moveItemStackTo(st, PRIMER_EXTRA, PRIMER_EXTRA + 4, false)) {
                    s.setChanged();
                    return copia;
                }
            }
            return super.quickMoveStack(player, index);
        }
        Slot s = slots.get(index);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem();
        ItemStack copia = st.copy();
        if (!moveItemStackTo(st, 10, PRIMER_EXTRA, true)) return ItemStack.EMPTY;
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY);
        else s.setChanged();
        return copia;
    }
}
