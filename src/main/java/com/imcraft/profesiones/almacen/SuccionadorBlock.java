package com.imcraft.profesiones.almacen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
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
 * 5.16.2: succionador. Su boca (FACING) va pegada a un inventario (cofre, barril, mueble de otro mod…) y lo vacía a la
 * red de tubos, una pila a la vez; o vacía la mochila que tenga puesta en su casilla. Necesita luz y presión, hace ruido,
 * solo saca (nunca mete) y nunca saca de nuestros contenedores. Clic con una mochila: ponerla en la casilla; clic con la
 * mano vacía: sacarla; Shift + mano vacía: estado. LIT = trabajando; MOCHILA = tiene una puesta.
 */
public class SuccionadorBlock extends DirectionalBlock implements EntityBlock, NodoTubo {

    public static final BooleanProperty LIT = BlockStateProperties.LIT, MOCHILA = BooleanProperty.create("mochila");

    public SuccionadorBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(MOCHILA, false));
    }

    @Override
    public boolean dejaPasar() {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, LIT, MOCHILA);
    }

    /** La boca mira hacia el bloque en el que se hizo clic. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        return Block.box(1, 1, 1, 15, 15, 15);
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
        return new SuccionadorBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide || type != AlmacenRegistro.SUCCIONADOR_BE.get() ? null
                : (lv, p, s, be) -> SuccionadorBlockEntity.tick(lv, p, s, (SuccionadorBlockEntity) be);
    }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState st, @Nullable LivingEntity quien, ItemStack item) {
        super.setPlacedBy(l, pos, st, quien, item);
        if (!l.isClientSide && quien instanceof Player p && l.getBlockEntity(pos) instanceof SuccionadorBlockEntity be) be.dueno(p.getUUID());
        RedTubos.cambio();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock())) {
            RedTubos.cambio();
            if (l.getBlockEntity(pos) instanceof SuccionadorBlockEntity be && !be.mochila().isEmpty())
                Block.popResource(l, pos, be.mochila());
            if (l instanceof ServerLevel sl) com.imcraft.profesiones.server.RedElectrica.quitar(sl, pos);
        }
        super.onRemove(st, l, pos, nuevo, mov);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof SuccionadorBlockEntity be)) return InteractionResult.CONSUME;
        ItemStack h = p.getItemInHand(hand);
        if (h.getItem() instanceof com.imcraft.profesiones.mochila.MochilaItem && be.mochila().isEmpty()) {
            be.ponerMochila(h.split(1));
            l.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 0.8F, 1.0F);
            msg(p, "Mochila puesta: el succionador la vacía a la red.", ChatFormatting.GREEN);
            return InteractionResult.CONSUME;
        }
        if (!h.isEmpty()) return InteractionResult.PASS;
        if (!p.isShiftKeyDown() && !be.mochila().isEmpty()) {
            ItemStack m = be.quitarMochila();
            if (!p.getInventory().add(m)) p.drop(m, false);
            l.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 0.8F, 0.8F);
            return InteractionResult.CONSUME;
        }
        p.displayClientMessage(Component.literal(be.estadoTexto((ServerLevel) l)).withStyle(ChatFormatting.GOLD), false);
        return InteractionResult.CONSUME;
    }

    private static void msg(Player p, String s, ChatFormatting c) {
        p.displayClientMessage(Component.literal(s).withStyle(c), true);
    }
}
