package com.imcraft.profesiones.almacen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;

/**
 * 5.16.0: tramo de tubo neumático (metal, vidrio o esmerilado). Se une solo con los tubos, el compresor, el fuelle y
 * los contenedores que tenga al lado (por cualquier cara).
 */
public class TuboBlock extends PipeBlock implements NodoTubo {

    public final TuboTipo tipo;

    public TuboBlock(TuboTipo tipo, Properties p) {
        super(0.1875F, p);
        this.tipo = tipo;
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    public static boolean conecta(BlockState otro) {
        return otro.getBlock() instanceof NodoTubo;
    }

    public BlockState estado(BlockGetter l, BlockPos pos) {
        BlockState st = defaultBlockState();
        for (Direction d : Direction.values()) st = st.setValue(PROPERTY_BY_DIRECTION.get(d), conecta(l.getBlockState(pos.relative(d))));
        return st;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return estado(ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState st, Direction d, BlockState otro, LevelAccessor l, BlockPos pos, BlockPos otroPos) {
        RedTubos.cambio();
        return st.setValue(PROPERTY_BY_DIRECTION.get(d), conecta(otro));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, net.minecraft.world.level.Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock())) RedTubos.cambio();
        super.onRemove(st, l, pos, nuevo, mov);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isPathfindable(BlockState st, BlockGetter l, BlockPos pos, PathComputationType t) {
        return false;
    }
}
