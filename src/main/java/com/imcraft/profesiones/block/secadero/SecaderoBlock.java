package com.imcraft.profesiones.block.secadero;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** 5.6: secadero al sol (rejilla). Clic con comida la pone (4 lugares); con la mano vacía se saca todo. */
public class SecaderoBlock extends Block implements EntityBlock {

    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 8, 16);

    public SecaderoBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (lvl.getBlockEntity(pos) instanceof SecaderoBlockEntity be) be.usar(p);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean moving) {
        if (!st.is(nuevo.getBlock()) && lvl.getBlockEntity(pos) instanceof SecaderoBlockEntity be) be.soltar();
        super.onRemove(st, lvl, pos, nuevo, moving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new SecaderoBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        if (lvl.isClientSide || type != ModBlocks.SECADERO_BE.get()) return null;
        return (l, p, s, be) -> ((SecaderoBlockEntity) be).tick();
    }
}
