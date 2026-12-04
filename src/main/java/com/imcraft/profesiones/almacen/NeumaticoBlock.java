package com.imcraft.profesiones.almacen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 5.16.0: compresor de aire (con luz) y fuelle de pedal (sin luz) de la red de tubos. Los tubos se le pegan por
 * cualquier cara. Compresor: clic vacío = estado, Shift + mano vacía = prender/apagar. Fuelle: clic vacío = pedalear
 * (10 s), Shift + mano vacía = estado. LIT = trabajando (motor en marcha o pedaleando).
 */
public class NeumaticoBlock extends HorizontalDirectionalBlock implements EntityBlock, NodoTubo {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public final NeumaticoTipo tipo;

    public NeumaticoBlock(NeumaticoTipo tipo, Properties p) {
        super(p);
        this.tipo = tipo;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, LIT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        return tipo == NeumaticoTipo.FUELLE ? Block.box(1, 0, 1, 15, 10, 15) : Block.box(0.5, 0, 0.5, 15.5, 15, 15.5);
    }

    @Override
    public BlockState rotate(BlockState st, Rotation rot) {
        return st.setValue(FACING, rot.rotate(st.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState st, Mirror m) {
        return st.rotate(m.getRotation(st.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new NeumaticoBlockEntity(pos, st);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide || type != AlmacenRegistro.NEUMATICO_BE.get() ? null
                : (lv, p, s, be) -> NeumaticoBlockEntity.tick(lv, p, s, (NeumaticoBlockEntity) be);
    }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState st, @Nullable LivingEntity quien, ItemStack item) {
        super.setPlacedBy(l, pos, st, quien, item);
        if (!l.isClientSide && quien instanceof Player p && l.getBlockEntity(pos) instanceof NeumaticoBlockEntity be) be.dueno(p.getUUID());
        RedTubos.cambio();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock())) {
            RedTubos.cambio();
            if (l instanceof ServerLevel sl) com.imcraft.profesiones.server.RedElectrica.quitar(sl, pos);
        }
        super.onRemove(st, l, pos, nuevo, mov);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof NeumaticoBlockEntity be) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (!p.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (tipo == NeumaticoTipo.COMPRESOR && p.isShiftKeyDown()) {
            be.encendido(!be.encendido());
            l.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, be.encendido() ? 0.7F : 0.5F);
            msg(sp, be.encendido() ? "Compresor encendido: arranca solo cuando baja la presión." : "Compresor apagado.", ChatFormatting.YELLOW);
            return InteractionResult.CONSUME;
        }
        if (tipo == NeumaticoTipo.FUELLE && !p.isShiftKeyDown()) {
            msg(sp, be.pedalear(sp), ChatFormatting.GRAY);
            return InteractionResult.CONSUME;
        }
        sp.sendSystemMessage(Component.literal(be.estadoTexto()).withStyle(ChatFormatting.GOLD));
        for (String s : RedTubos.estado((ServerLevel) l, pos)) sp.sendSystemMessage(Component.literal(s).withStyle(ChatFormatting.GRAY));
        return InteractionResult.CONSUME;
    }

    private static void msg(ServerPlayer p, String s, ChatFormatting c) {
        p.displayClientMessage(Component.literal(s).withStyle(c), true);
    }
}
