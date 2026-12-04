package com.imcraft.profesiones.mochila;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Mochila en el piso (5.13.1). Clic derecho: abrirla. Shift + clic derecho con la mano vacía: levantarla.
 * Al romper el bloque cae la mochila con todo lo de adentro. La dibuja {@code client/mochila/MochilaPisoRenderer}.
 */
public class MochilaBlock extends HorizontalDirectionalBlock implements EntityBlock {

    private static final VoxelShape FORMA = Block.box(2.5, 0, 2.5, 13.5, 11, 13.5);

    public MochilaBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean canSurvive(BlockState st, LevelReader lvl, BlockPos pos) {
        return lvl.getBlockState(pos.below()).isFaceSturdy(lvl, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState st, Direction dir, BlockState otro, net.minecraft.world.level.LevelAccessor lvl,
                                  BlockPos pos, BlockPos otroPos) {
        return dir == Direction.DOWN && !canSurvive(st, lvl, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(st, dir, otro, lvl, pos, otroPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new MochilaBlockEntity(pos, st);
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!(lvl.getBlockEntity(pos) instanceof MochilaBlockEntity be)) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (p.isShiftKeyDown() && p.getItemInHand(hand).isEmpty()) {
            if (!MochilaItem.puedeSacar(be.mochila(), p.getUUID())) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("Tiene candado.")
                        .withStyle(net.minecraft.ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            ItemStack m = be.quitar();
            lvl.removeBlock(pos, false);
            p.setItemInHand(hand, m);
            lvl.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 1f, 1f);
            return InteractionResult.CONSUME;
        }
        MochilaMenu.abrir((ServerPlayer) p, MochilaMenu.PISO, pos);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean moved) {
        if (!st.is(nuevo.getBlock()) && lvl.getBlockEntity(pos) instanceof MochilaBlockEntity be && !be.mochila().isEmpty())
            Containers.dropItemStack(lvl, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, be.quitar());
        super.onRemove(st, lvl, pos, nuevo, moved);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState st, HitResult target, BlockGetter lvl, BlockPos pos, Player p) {
        return lvl.getBlockEntity(pos) instanceof MochilaBlockEntity be ? new ItemStack(be.mochila().getItem()) : ItemStack.EMPTY;
    }
}
