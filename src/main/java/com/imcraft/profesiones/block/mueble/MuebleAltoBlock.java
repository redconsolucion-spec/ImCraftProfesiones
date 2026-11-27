package com.imcraft.profesiones.block.mueble;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Mueble de 2 bloques de alto (taquillas, anaquel). El inventario vive en la mitad de abajo. */
public abstract class MuebleAltoBlock extends MuebleBlock {

    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    protected MuebleAltoBlock(Properties props, int rows, String title, Map<Direction, VoxelShape> shape) {
        super(props, rows, title, shape);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(HALF);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Level level = ctx.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(ctx)) return null;
        BlockState s = super.getStateForPlacement(ctx);
        return s == null ? null : s.setValue(HALF, DoubleBlockHalf.LOWER);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState s, LivingEntity who, ItemStack stack) {
        level.setBlock(pos.above(), s.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState s, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        DoubleBlockHalf half = s.getValue(HALF);
        if (dir.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (dir == Direction.UP)) {
            return other.is(this) && other.getValue(HALF) != half ? s : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(s, dir, other, level, pos, otherPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState s, Player player) {
        if (!level.isClientSide && s.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState low = level.getBlockState(below);
            if (low.is(this) && low.getValue(HALF) == DoubleBlockHalf.LOWER) {
                if (!player.isCreative()) {
                    BlockEntity be = level.getBlockEntity(below);
                    Block.dropResources(low, level, below, be, player, player.getMainHandItem());
                }
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        super.playerWillDestroy(level, pos, s, player);
    }

    @Override
    public BlockPos main(BlockState s, BlockPos pos) {
        return s.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return s.getValue(HALF) == DoubleBlockHalf.LOWER ? super.newBlockEntity(pos, s) : null;
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        if (animated() && s.getValue(HALF) == DoubleBlockHalf.UPPER) return RenderShape.INVISIBLE;
        return super.getRenderShape(s);
    }
}
