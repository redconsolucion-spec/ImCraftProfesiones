package com.imcraft.profesiones.block.compostera;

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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * 5.9: compostera (reemplaza al compostador de vanilla). Clic con verdes o secos los echa; con pala se voltea; con cubeta
 * de agua se moja; con la mano vacía dice cómo va o, si está lista, saca el abono. {@link #NIVEL}: 0-7 qué tan llena, 8 lista.
 */
public class ComposteraBlock extends Block implements EntityBlock {

    public static final IntegerProperty NIVEL = IntegerProperty.create("nivel", 0, 8);
    private static final VoxelShape FORMA = Shapes.join(Shapes.block(), Block.box(2, 2, 2, 14, 16, 14), BooleanOp.ONLY_FIRST);

    public ComposteraBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NIVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NIVEL);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (lvl.getBlockEntity(pos) instanceof ComposteraBlockEntity be) be.usar(p);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState st) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState st, Level lvl, BlockPos pos) {
        return st.getValue(NIVEL);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new ComposteraBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        if (lvl.isClientSide || type != ModBlocks.COMPOSTERA_BE.get()) return null;
        return (l, p, s, be) -> ((ComposteraBlockEntity) be).tick();
    }
}
