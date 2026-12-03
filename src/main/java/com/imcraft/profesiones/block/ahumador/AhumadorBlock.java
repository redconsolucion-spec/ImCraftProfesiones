package com.imcraft.profesiones.block.ahumador;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * 5.7: ahumador casero (tambo con tapa). Clic con carne o pescado: meter (hasta 16, apagado). Con troncos, tablones o
 * carbón: leña. Con encendedor o carga de fuego: prender. Mano vacía: ver cómo va (prendido) o sacar todo (apagado).
 */
public class AhumadorBlock extends Block implements EntityBlock {

    public static final BooleanProperty PRENDIDO = BooleanProperty.create("prendido");

    public AhumadorBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(PRENDIDO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PRENDIDO);
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (lvl.getBlockEntity(pos) instanceof AhumadorBlockEntity be) be.usar(p);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState st, Level lvl, BlockPos pos, RandomSource r) {
        if (!st.getValue(PRENDIDO)) return;
        lvl.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, pos.getX() + 0.5 + r.nextDouble() / 4 - 0.12,
                pos.getY() + 1.1, pos.getZ() + 0.5 + r.nextDouble() / 4 - 0.12, 0, 0.07, 0);
        if (r.nextInt(3) == 0) lvl.addParticle(ParticleTypes.SMOKE, pos.getX() + r.nextDouble(), pos.getY() + 1, pos.getZ() + r.nextDouble(), 0, 0.03, 0);
        if (r.nextInt(40) == 0) lvl.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE,
                SoundSource.BLOCKS, 0.6F, 0.8F, false);
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean moving) {
        if (!st.is(nuevo.getBlock()) && lvl.getBlockEntity(pos) instanceof AhumadorBlockEntity be) be.soltar();
        super.onRemove(st, lvl, pos, nuevo, moving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new AhumadorBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        if (lvl.isClientSide || type != ModBlocks.AHUMADOR_BE.get()) return null;
        return (l, p, s, be) -> ((AhumadorBlockEntity) be).tick();
    }
}
