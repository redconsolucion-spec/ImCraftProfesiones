package com.imcraft.profesiones.block.mueble;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

/** Inventario de los muebles propios. Acepta tablas de botín; actualiza "carga" y "open" del bloque. */
public class MuebleBlockEntity extends RandomizableContainerBlockEntity {

    private NonNullList<ItemStack> items;

    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState s) {
            sound(s, true);
            setOpen(s, true);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState s) {
            sound(s, false);
            setOpen(s, false);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState s, int a, int b) {
        }

        @Override
        protected boolean isOwnContainer(Player p) {
            return p.containerMenu instanceof ChestMenu cm && cm.getContainer() == MuebleBlockEntity.this;
        }
    };

    public MuebleBlockEntity(BlockPos pos, BlockState s) {
        this(ModBlocks.MUEBLE.get(), pos, s);
    }

    protected MuebleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState s) {
        super(type, pos, s);
        this.items = NonNullList.withSize(rows(s) * 9, ItemStack.EMPTY);
    }

    private static int rows(BlockState s) {
        return s.getBlock() instanceof MuebleBlock m ? m.rows() : 3;
    }

    private MuebleBlock block() {
        return getBlockState().getBlock() instanceof MuebleBlock m ? m : null;
    }

    @Override
    public int getContainerSize() {
        return rows(getBlockState()) * 9;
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
        MuebleBlock b = block();
        return Component.translatable(b != null ? b.title() : "container.chest");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inv) {
        int rows = rows(getBlockState());
        if (block() != null && block().onlyBooks()) return new LibroMenu(id, inv, this, rows);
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
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return block() == null || !block().onlyBooks() || esLibro(stack);
    }

    /** Libros, revistas y diarios (de Minecraft, de este mod o de otros). */
    public static boolean esLibro(ItemStack stack) {
        if (stack.isEmpty()) return true;
        if (stack.is(ItemTags.BOOKSHELF_BOOKS) || stack.is(ItemTags.LECTERN_BOOKS)) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String p = id.getPath();
        return p.contains("book") || p.contains("libro") || p.contains("revista") || p.contains("magazine")
                || p.contains("manual") || p.contains("journal") || p.contains("diario");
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

    // ------------------------------------------------------------------ carga (modelo según lo que tiene)

    @Override
    public void setChanged() {
        super.setChanged();
        updateCarga();
    }

    private void updateCarga() {
        Level level = getLevel();
        if (level == null || level.isClientSide || lootTable != null) return;
        BlockState s = getBlockState();
        if (!s.hasProperty(Muebles.CARGA)) return;
        int used = 0;
        for (ItemStack it : items) if (!it.isEmpty()) used++;
        Carga c = Carga.of(used, items.size());
        if (s.getValue(Muebles.CARGA) == c) return;
        level.setBlock(worldPosition, s.setValue(Muebles.CARGA, c), Block.UPDATE_CLIENTS);
        if (s.hasProperty(MuebleAltoBlock.HALF) && s.getValue(MuebleAltoBlock.HALF) == DoubleBlockHalf.LOWER) {
            BlockPos up = worldPosition.above();
            BlockState u = level.getBlockState(up);
            if (u.is(s.getBlock()) && u.hasProperty(Muebles.CARGA)) level.setBlock(up, u.setValue(Muebles.CARGA, c), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------ abrir y cerrar (puertas y tapas)

    @Override
    public void startOpen(Player p) {
        if (!remove && !p.isSpectator()) openers.incrementOpeners(p, getLevel(), getBlockPos(), getBlockState());
    }

    @Override
    public void stopOpen(Player p) {
        if (!remove && !p.isSpectator()) openers.decrementOpeners(p, getLevel(), getBlockPos(), getBlockState());
    }

    public void recheckOpen() {
        if (!remove) openers.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
    }

    private void setOpen(BlockState s, boolean open) {
        if (getLevel() != null && s.hasProperty(Muebles.OPEN) && s.getValue(Muebles.OPEN) != open) {
            getLevel().setBlock(getBlockPos(), s.setValue(Muebles.OPEN, open), Block.UPDATE_ALL);
        }
    }

    private void sound(BlockState s, boolean open) {
        if (getLevel() == null) return;
        boolean metal = s.getBlock() instanceof Muebles.Taquilla || s.getBlock() == ModBlocks.CAJA_MUNICION.get()
                || s.getBlock() instanceof Muebles.Anaquel;
        SoundEvent e = metal ? (open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE)
                : (open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE);
        getLevel().playSound(null, getBlockPos(), e, SoundSource.BLOCKS, 0.5f, getLevel().random.nextFloat() * 0.1f + 0.9f);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(getBlockPos()).expandTowards(0, 1, 0).inflate(0.5);
    }
}
