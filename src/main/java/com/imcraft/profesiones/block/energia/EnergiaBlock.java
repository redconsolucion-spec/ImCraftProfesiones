package com.imcraft.profesiones.block.energia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Panel solar, molino de viento, generador de pedal y banco de baterías (4.19.0, entrega 1: registro, estado y
 * posiciones por mundo). La producción, el desgaste, el kit y la reparación llegan en las siguientes entregas.
 */
public class EnergiaBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty MEJORADO = BooleanProperty.create("mejorado");
    public static final BooleanProperty ACTIVO = BooleanProperty.create("activo");

    public final EnergiaTipo tipo;
    private final VoxelShape forma;

    public EnergiaBlock(EnergiaTipo tipo, Properties props) {
        super(props);
        this.tipo = tipo;
        this.forma = switch (tipo) {
            case PANEL_SOLAR -> Block.box(1, 0, 1, 15, 12, 15);
            case GENERADOR_PEDAL -> Block.box(0, 0, 0, 16, 16, 16);
            default -> Block.box(1, 0, 1, 15, 16, 15);
        };
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MEJORADO, false).setValue(ACTIVO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, MEJORADO, ACTIVO);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState st, Rotation r) {
        return st.setValue(FACING, r.rotate(st.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState st, Mirror m) {
        return st.rotate(m.getRotation(st.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return forma;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new EnergiaBlockEntity(pos, st);
    }

    @Override
    public void onPlace(BlockState st, Level lvl, BlockPos pos, BlockState viejo, boolean mov) {
        super.onPlace(st, lvl, pos, viejo, mov);
        if (lvl instanceof ServerLevel sl && !viejo.is(this)) EnergiaData.get(sl).agregar(pos);
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!nuevo.is(this) && lvl instanceof ServerLevel sl) EnergiaData.get(sl).quitar(pos);
        super.onRemove(st, lvl, pos, nuevo, mov);
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!p.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (lvl.getBlockEntity(pos) instanceof EnergiaBlockEntity be)
            p.displayClientMessage(Component.literal(be.estadoTexto()).withStyle(ChatFormatting.GRAY), true);
        return InteractionResult.CONSUME;
    }

    static EnergiaBlock de(BlockState st) {
        return (EnergiaBlock) st.getBlock();
    }
}
