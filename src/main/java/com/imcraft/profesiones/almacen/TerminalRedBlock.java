package com.imcraft.profesiones.almacen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 5.16.1: terminal de red. Pupitre neumático con la ventana de toda la red (los tubos se le pegan por cualquier cara).
 * No gasta luz: lo que necesita es presión en la red. Clic: abrir. Shift + clic con la terminal de mano: ligarla.
 */
public class TerminalRedBlock extends HorizontalDirectionalBlock implements NodoTubo {

    public TerminalRedBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public boolean dejaPasar() {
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
    public VoxelShape getShape(BlockState st, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        return Block.box(1, 0, 1, 15, 15, 15);
    }

    @Override
    public BlockState rotate(BlockState st, Rotation rot) {
        return st.setValue(FACING, rot.rotate(st.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState st, Mirror m) {
        return st.rotate(m.getRotation(st.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState st, Level l, BlockPos pos, BlockState viejo, boolean mov) {
        super.onPlace(st, l, pos, viejo, mov);
        RedTubos.cambio();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock())) RedTubos.cambio();
        super.onRemove(st, l, pos, nuevo, mov);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (p.getItemInHand(hand).getItem() instanceof TerminalManoItem) return InteractionResult.PASS;
        RedMenu.abrir((ServerPlayer) p, pos, false);
        l.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.5F, 1.6F);
        return InteractionResult.CONSUME;
    }
}
