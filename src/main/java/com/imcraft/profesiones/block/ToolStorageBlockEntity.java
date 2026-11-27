package com.imcraft.profesiones.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Inventario del gabinete y de la caja de herramientas. Acepta tablas de botín (Lost Cities, catálogo). */
public class ToolStorageBlockEntity extends RandomizableContainerBlockEntity {

    private NonNullList<ItemStack> items;
    private final int rows;

    public ToolStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TOOL_STORAGE.get(), pos, state);
        this.rows = state.getBlock() instanceof ToolStorageBlock b ? b.rows() : 3;
        this.items = NonNullList.withSize(rows * 9, ItemStack.EMPTY);
    }

    @Override
    public int getContainerSize() {
        return rows * 9;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> list) {
        this.items = list;
    }

    @Override
    protected Component getDefaultName() {
        String key = getBlockState().getBlock() instanceof ToolStorageBlock b ? b.title() : "container.imcraftprof.gabinete_herramientas";
        return Component.translatable(key);
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inv) {
        MenuType<ChestMenu> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> MenuType.GENERIC_9x3;
        };
        return new ChestMenu(type, id, inv, this, rows);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!trySaveLootTable(tag)) ContainerHelper.saveAllItems(tag, items);
    }
}
