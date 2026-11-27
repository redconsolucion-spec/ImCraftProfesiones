package com.imcraft.profesiones.block.mueble;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * Mueble que guarda cosas. "facing" = hacia donde mira el frente. Las variantes (alto, animado, con carga...)
 * agregan sus propiedades en sus subclases.
 */
public abstract class MuebleBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private final int rows;
    private final String title;
    private final Map<Direction, VoxelShape> shape;

    protected MuebleBlock(Properties props, int rows, String title, Map<Direction, VoxelShape> shape) {
        super(props);
        this.rows = rows;
        this.title = title;
        this.shape = shape;
    }

    public int rows() {
        return rows;
    }

    public String title() {
        return title;
    }

    /** true si el mueble se anima (puertas o tapa) con GeckoLib. */
    public boolean animated() {
        return false;
    }

    /** true si solo acepta libros y revistas. */
    public boolean onlyBooks() {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState s, Rotation rot) {
        return s.setValue(FACING, rot.rotate(s.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState s, Mirror mirror) {
        return s.rotate(mirror.getRotation(s.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape.get(s.getValue(FACING));
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return animated() ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    /** Posición del bloque que tiene el inventario (en los altos, la mitad de abajo). */
    public BlockPos main(BlockState s, BlockPos pos) {
        return pos;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return animated() ? new MuebleAnimadoBlockEntity(pos, s) : new MuebleBlockEntity(pos, s);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(main(s, pos)) instanceof MuebleBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState s, Level level, BlockPos pos, BlockState ns, boolean moved) {
        if (!s.is(ns.getBlock())) {
            if (level.getBlockEntity(pos) instanceof MuebleBlockEntity be) {
                Containers.dropContents(level, pos, be);
                level.updateNeighbourForOutputSignal(pos, this);
            }
        }
        super.onRemove(s, level, pos, ns, moved);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState s) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState s, Level level, BlockPos pos) {
        return net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(main(s, pos)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState s, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource r) {
        if (level.getBlockEntity(pos) instanceof MuebleBlockEntity be) be.recheckOpen();
    }
}
