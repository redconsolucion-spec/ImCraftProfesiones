package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.server.Aceite;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Molino de aceite de piedras (5.15.3b). Va pegado a una rueda hidráulica, en la línea de su eje. Clic con semillas o
 * grasa: cargarlo (también por tolva); clic con botella vacía: 1 L; Shift + mano vacía: estado.
 */
public class MolinoAceiteBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 16, 16);

    public MolinoAceiteBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new MolinoAceiteBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide ? null : createTickerHelper(type, ModBlocks.MOLINO_ACEITE_BE.get(), MolinoAceiteBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        ItemStack mano = p.getItemInHand(hand);
        boolean material = Aceite.porLitro(mano) > 0, botella = mano.is(Items.GLASS_BOTTLE);
        if (!mano.isEmpty() && !material && !botella) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof MolinoAceiteBlockEntity be) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        String r;
        if (material) {
            int k = be.cabe(mano);
            if (k <= 0) r = "El molino está lleno.";
            else {
                double q = be.cargar(mano, k);
                if (!p.getAbilities().instabuild) mano.shrink(k);
                l.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.8F, 0.7F);
                r = String.format(Locale.ROOT, "Cargaste %d: dará ≈%.1f L.", k, q);
            }
        } else if (botella) {
            if (be.aceite < 1) r = String.format(Locale.ROOT, "Aún no junta 1 L (%.1f L).", be.aceite);
            else {
                be.sacarAceite(1);
                if (!p.getAbilities().instabuild) mano.shrink(1);
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Aceite.item("aceite")));
                l.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1F);
                r = String.format(Locale.ROOT, "Llenaste una botella de aceite (quedan %.1f L).", be.aceite);
            }
        } else {
            r = String.format(Locale.ROOT, "Molino de aceite: pasta para ≈%.1f L · aceite %.1f / %.0f L · %s.", be.pasta, be.aceite,
                    MolinoAceiteBlockEntity.CAP_ACEITE, be.girando ? "girando" : "quieto (lo mueve una rueda hidráulica en la línea de su eje)");
        }
        sp.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }
}
