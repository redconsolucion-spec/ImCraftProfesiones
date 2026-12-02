package com.imcraft.profesiones.block;

import com.imcraft.profesiones.item.PiezaItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Pieza de la fragua puesta encima de un bloque (agachado + clic derecho arriba). Se dibuja acostada con su modelo 3D
 * y su color (PiezaPuestaRenderer); se sigue enfriando y, si pasan los 30 s sin templar, queda frágil.
 * Clic derecho con la mano vacía la levanta (al rojo, sin guantes de cuero, quema). ROJO = da luz.
 */
public class PiezaPuestaBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty ROJO = BooleanProperty.create("rojo");
    private static final VoxelShape FORMA = Block.box(1, 0, 1, 15, 2, 15);

    public PiezaPuestaBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ROJO, false));
    }

    /** Desde PiezaItem.useOn: pone una pieza (de la pila en la mano) arriba del bloque clicado. */
    public static InteractionResult poner(UseOnContext ctx) {
        Level lvl = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos().above();
        if (!lvl.getBlockState(pos).canBeReplaced() || !lvl.getFluidState(pos).isEmpty()
                || !lvl.getBlockState(ctx.getClickedPos()).isFaceSturdy(lvl, ctx.getClickedPos(), Direction.UP))
            return InteractionResult.FAIL;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        ItemStack mano = ctx.getItemInHand();
        ItemStack una = mano.copyWithCount(1);
        Direction f = ctx.getHorizontalDirection().getOpposite();
        BlockState st = ModBlocks.PIEZA_PUESTA.get().defaultBlockState().setValue(FACING, f)
                .setValue(ROJO, PiezaItem.alRojo(una, lvl));
        lvl.setBlock(pos, st, 3);
        if (lvl.getBlockEntity(pos) instanceof PiezaPuestaBlockEntity be) be.poner(una);
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) mano.shrink(1);
        lvl.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!p.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (!(lvl.getBlockEntity(pos) instanceof PiezaPuestaBlockEntity be)) return InteractionResult.CONSUME;
        ItemStack pieza = be.pieza.copy();
        if (PiezaItem.alRojo(pieza, lvl) && p instanceof ServerPlayer sp
                && !com.imcraft.profesiones.server.Riesgos.trae(sp, List.of("imcraftprof:guantes_cuero"))) {
            p.hurt(lvl.damageSources().hotFloor(), 2.0F);
            p.displayClientMessage(Component.literal("¡Te quemaste! Está al rojo: agárrala con guantes de cuero.").withStyle(ChatFormatting.RED), true);
        }
        be.pieza = ItemStack.EMPTY;
        lvl.removeBlock(pos, false);
        if (!pieza.isEmpty() && !p.addItem(pieza)) p.drop(pieza, false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock()) && lvl.getBlockEntity(pos) instanceof PiezaPuestaBlockEntity be && !be.pieza.isEmpty())
            Block.popResource(lvl, pos, be.pieza);
        super.onRemove(st, lvl, pos, nuevo, mov);
    }

    @Override
    public boolean canSurvive(BlockState st, LevelReader lvl, BlockPos pos) {
        return lvl.getBlockState(pos.below()).isFaceSturdy(lvl, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState st, Direction dir, BlockState vecino, LevelAccessor lvl, BlockPos pos, BlockPos vecinoPos) {
        return dir == Direction.DOWN && !canSurvive(st, lvl, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(st, dir, vecino, lvl, pos, vecinoPos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, ROJO);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new PiezaPuestaBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        return lvl.isClientSide ? null : createTickerHelper(type, ModBlocks.PIEZA_PUESTA_BE.get(), PiezaPuestaBlockEntity::tick);
    }
}
