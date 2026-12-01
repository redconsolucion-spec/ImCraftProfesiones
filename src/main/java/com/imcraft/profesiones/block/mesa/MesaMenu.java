package com.imcraft.profesiones.block.mesa;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;

/** La ventana de crafteo 3x3 de vanilla, pero de una mesa propia (qué se puede hacer lo decide RecipeLock). */
public class MesaMenu extends CraftingMenu {

    public final String mesa;
    public final BlockPos pos;
    private final ContainerLevelAccess acceso;

    public MesaMenu(int id, Inventory inv, String mesa, BlockPos pos) {
        this(id, inv, mesa, pos, ContainerLevelAccess.create(inv.player.level(), pos));
    }

    private MesaMenu(int id, Inventory inv, String mesa, BlockPos pos, ContainerLevelAccess acceso) {
        super(id, inv, acceso);
        this.mesa = mesa;
        this.pos = pos;
        this.acceso = acceso;
    }

    public static MesaMenu client(int id, Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String mesa = buf.readUtf();
        return new MesaMenu(id, inv, mesa, pos, ContainerLevelAccess.NULL);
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
}
