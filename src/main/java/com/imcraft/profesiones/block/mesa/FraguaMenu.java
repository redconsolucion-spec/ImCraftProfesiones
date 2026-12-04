package com.imcraft.profesiones.block.mesa;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.LimpiezaItem;
import com.imcraft.profesiones.item.MejoraItem;
import com.imcraft.profesiones.item.MoldeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;

/**
 * Horno de la fragua: 3 espacios de metal, combustible, molde, pieza (salida), 3 mejoras y atizador.
 * Las posiciones coinciden con la textura de client/mesa/FraguaScreen.
 */
public class FraguaMenu extends AbstractContainerMenu implements com.imcraft.profesiones.almacen.PanelRed.ConRed {

    public static final int ANCHO = 268, ALTO = 232;
    public static final int INV_X = 50, INV_Y = 150;
    // índices
    public static final int METAL = 0, COMB = 3, MOLDE = 4, PIEZA = 5, MEJ = 6, ATIZ = 9, INV = 10;

    public final BlockPos pos;
    public final ContainerData datos;
    private final ContainerLevelAccess acceso;
    /** 5.18: panel de la red de tubos (fragua conectada). */
    private final com.imcraft.profesiones.almacen.PanelRed panel;

    public FraguaMenu(int id, Inventory inv, MesaBlockEntity be) {
        this(id, inv, be.getBlockPos(), ContainerLevelAccess.create(inv.player.level(), be.getBlockPos()), be.horno, be.extras, be.datos);
    }

    private FraguaMenu(int id, Inventory inv, BlockPos pos, ContainerLevelAccess acceso, Container horno, Container extras, ContainerData datos) {
        super(ModBlocks.FRAGUA_MENU.get(), id);
        this.pos = pos;
        this.acceso = acceso;
        this.datos = datos;
        this.panel = new com.imcraft.profesiones.almacen.PanelRed(pos);
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(horno, i, 22 + i * 20, 46) {
                @Override
                public boolean mayPlace(ItemStack st) {
                    return MesaBlockEntity.material(st) != null || st.is(net.minecraft.world.item.Items.CALCITE);
                }
            });
        }
        addSlot(new Slot(horno, 3, 22, 86) {
            @Override
            public boolean mayPlace(ItemStack st) {
                return ForgeHooks.getBurnTime(st, null) > 0 || st.getItem() instanceof com.imcraft.profesiones.item.TanqueItem;
            }
        });
        addSlot(new Slot(horno, 4, 164, 46) {
            @Override
            public boolean mayPlace(ItemStack st) {
                return st.getItem() instanceof MoldeItem;
            }
        });
        addSlot(new Slot(horno, 5, 164, 88) {
            @Override
            public boolean mayPlace(ItemStack st) {
                return false;
            }
        });
        for (int i = 0; i < 3; i++) {
            final int espacio = i;
            addSlot(new Slot(extras, i, 211 + i * 19, 46) {
                @Override
                public boolean mayPlace(ItemStack st) {
                    return st.getItem() instanceof MejoraItem mi && mi.mejora.mesa().equals("fragua") && mi.mejora.espacio() == espacio;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addSlot(new Slot(extras, 3, 110, 124) {
            @Override
            public boolean mayPlace(ItemStack st) {
                return st.getItem() instanceof LimpiezaItem;
            }
        });
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
        }
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, INV_X + c * 18, INV_Y + 58));
        addDataSlots(datos);
    }

    public static FraguaMenu client(int id, Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        return new FraguaMenu(id, inv, pos, ContainerLevelAccess.NULL, new SimpleContainer(6), new SimpleContainer(4), new SimpleContainerData(9));
    }

    @Override
    public boolean stillValid(Player player) {
        return acceso.evaluate((level, p) -> level.getBlockState(p).getBlock() instanceof MesaBlock
                && player.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= 64.0, true);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot s = slots.get(index);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem();
        ItemStack copia = st.copy();
        if (index < INV) {
            if (!moveItemStackTo(st, INV, INV + 36, true)) return ItemStack.EMPTY;
        } else {
            boolean ok;
            var mat = MesaBlockEntity.material(st);
            if (mat != null && mat.metal().equals("carbono")) ok = moveItemStackTo(st, COMB, COMB + 1, false) || moveItemStackTo(st, METAL, METAL + 3, false);
            else if (mat != null) ok = moveItemStackTo(st, METAL, METAL + 3, false);
            else if (st.getItem() instanceof MoldeItem) ok = moveItemStackTo(st, MOLDE, MOLDE + 1, false);
            else if (st.getItem() instanceof MejoraItem) ok = moveItemStackTo(st, MEJ, MEJ + 3, false);
            else if (st.getItem() instanceof LimpiezaItem) ok = moveItemStackTo(st, ATIZ, ATIZ + 1, false);
            else if (ForgeHooks.getBurnTime(st, null) > 0) ok = moveItemStackTo(st, COMB, COMB + 1, false);
            else ok = false;
            if (!ok) return ItemStack.EMPTY;
        }
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY);
        else s.setChanged();
        return copia;
    }

    public int temperatura() {
        return datos.get(2);
    }

    public int fundido() {
        return datos.get(5);
    }

    public String metal() {
        return MesaBlockEntity.metalDe(datos.get(6));
    }

    // ------------------------------------------------------------------ 5.18: fragua conectada a la red

    @Override
    public com.imcraft.profesiones.almacen.PanelRed panelRed() {
        return panel;
    }

    @Override
    public int ventana() {
        return containerId;
    }

    /** Shift + clic en el panel: metal y fundente a los crisoles, combustible a su espacio, molde al suyo. */
    @Override
    public void aDestino(ItemStack st) {
        moveItemStackTo(st, METAL, MOLDE + 1, false);
    }
}
