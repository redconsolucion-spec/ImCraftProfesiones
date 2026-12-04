package com.imcraft.profesiones.block.mesa;

import com.imcraft.profesiones.data.Mesas;
import com.imcraft.profesiones.item.LimpiezaItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Mesa de trabajo propia. Las de 2 bloques tienen una mitad "lado" (sin modelo) a la derecha de quien la mira de frente.
 * ESTADO: 0 limpia, 1 sucia (50 %), 2 muy sucia o dañada (90 %).
 */
public class MesaBlock extends HorizontalDirectionalBlock implements EntityBlock, com.imcraft.profesiones.almacen.NodoTubo {

    /** 5.17: las mesas se conectan a la red de tubos (panel lateral con lo de la red); el aire no sigue de largo. */
    @Override
    public boolean dejaPasar() {
        return false;
    }


    public static final BooleanProperty LADO = BooleanProperty.create("lado");
    public static final IntegerProperty ESTADO = IntegerProperty.create("estado", 0, 2);
    /** Mejoras instaladas (se ven en el modelo). */
    /** 0 vacío, 1 la mejora principal, 2 su versión alternativa. */
    public static final IntegerProperty M0 = IntegerProperty.create("m0", 0, 2), M1 = IntegerProperty.create("m1", 0, 2),
            M2 = IntegerProperty.create("m2", 0, 2);
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 16, 16);

    public final Mesas.Mesa mesa;

    public MesaBlock(Mesas.Mesa mesa, Properties props) {
        super(props);
        this.mesa = mesa;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LADO, false).setValue(ESTADO, 0)
                .setValue(M0, 0).setValue(M1, 0).setValue(M2, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, LADO, ESTADO, M0, M1, M2);
    }

    /** 5.11: evento {@link MolinoEfectos#EVENTO}: el molino empieza a girar (param = ticks | velocidad % << 12). */
    @Override
    public boolean triggerEvent(BlockState st, Level level, BlockPos pos, int id, int param) {
        if (id == MolinoEfectos.EVENTO) {
            if (level.isClientSide && level.getBlockEntity(pos) instanceof MesaBlockEntity be) {
                be.girandoHasta = level.getGameTime() + (param & 0xFFF);
                be.velGiro = Math.max(0.1F, (param >> 12) / 100F);
            }
            return true;
        }
        return super.triggerEvent(st, level, pos, id, param);
    }

    /** Dirección de la otra mitad vista desde esta. */
    public static Direction haciaPareja(BlockState st) {
        Direction f = st.getValue(FACING);
        return st.getValue(LADO) ? f.getCounterClockWise() : f.getClockWise();
    }

    /** Posición de la mitad principal (la que guarda los datos). */
    public static BlockPos principal(BlockState st, BlockPos pos) {
        return st.getValue(LADO) ? pos.relative(haciaPareja(st)) : pos;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection().getOpposite();
        BlockState st = defaultBlockState().setValue(FACING, f);
        if (mesa.ancho() > 1) {
            BlockPos lado = ctx.getClickedPos().relative(f.getClockWise());
            if (!ctx.getLevel().getBlockState(lado).canBeReplaced(ctx) || !ctx.getLevel().getWorldBorder().isWithinBounds(lado)) return null;
        }
        return st;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState st, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, st, by, stack);
        if (mesa.ancho() > 1 && !level.isClientSide) {
            level.setBlock(pos.relative(st.getValue(FACING).getClockWise()), st.setValue(LADO, true), 3);
        }
    }

    @Override
    public BlockState updateShape(BlockState st, Direction dir, BlockState vecino, LevelAccessor level, BlockPos pos, BlockPos vecinoPos) {
        if (mesa.ancho() > 1 && dir == haciaPareja(st)) {
            boolean pareja = vecino.is(this) && vecino.getValue(LADO) != st.getValue(LADO);
            if (!pareja) return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(st, dir, vecino, level, pos, vecinoPos);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return st.getValue(LADO) ? null : new MesaBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level, BlockState st,
            net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        if (st.getValue(LADO)) return null;
        if (level.isClientSide) {
            // 5.11: partículas y sonido del molino mientras muele
            return mesa.id().equals("molino") && type == com.imcraft.profesiones.block.ModBlocks.MESA_BE.get()
                    ? (l, p, s, be) -> MolinoEfectos.tick(l, p, s, (MesaBlockEntity) be) : null;
        }
        return type == com.imcraft.profesiones.block.ModBlocks.MESA_BE.get()
                ? (l, p, s, be) -> MesaBlockEntity.tick(l, p, s, (MesaBlockEntity) be) : null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, Level level, BlockPos pos, BlockState nuevo, boolean moving) {
        if (!st.is(nuevo.getBlock()) && level.getBlockEntity(pos) instanceof MesaBlockEntity be) be.soltar();
        super.onRemove(st, level, pos, nuevo, moving);
    }

    @Nullable
    public static MesaBlockEntity datos(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof MesaBlock)) return null;
        BlockEntity be = level.getBlockEntity(principal(st, pos));
        return be instanceof MesaBlockEntity m ? m : null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Con algo de limpieza o un repuesto en la mano, lo usa el objeto
        if (player.getItemInHand(hand).getItem() instanceof LimpiezaItem) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        MesaBlockEntity be = datos(level, pos);
        if (be == null || !(player instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (be.rota()) {
            sp.displayClientMessage(Component.literal(mesa.nombre() + " está rota. Repárala con "
                    + LimpiezaItem.nombre(mesa.repuesto()) + ".").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        // La fragua: la mitad del horno abre el horno; la del yunque, el ensamble
        abrir(sp, principal(st, pos), mesa, mesa.id().equals("fragua") && !st.getValue(LADO));
        return InteractionResult.CONSUME;
    }

    /** Abre la ventana de la mesa (horno = la del horno de la fragua). */
    public static void abrir(ServerPlayer sp, BlockPos main, Mesas.Mesa mesa, boolean horno) {
        if (!(sp.level().getBlockEntity(main) instanceof MesaBlockEntity be)) return;
        Component titulo = Component.literal(mesa.id().equals("fragua") ? (horno ? "Fragua" : "Yunque") : mesa.nombre());
        if (horno) {
            NetworkHooks.openScreen(sp, new SimpleMenuProvider((id, inv, p) -> new FraguaMenu(id, inv, be), titulo),
                    buf -> buf.writeBlockPos(main));
        } else {
            NetworkHooks.openScreen(sp, new SimpleMenuProvider((id, inv, p) -> new MesaMenu(id, inv, mesa.id(), main, be), titulo),
                    buf -> {
                        buf.writeBlockPos(main);
                        buf.writeUtf(mesa.id());
                    });
        }
    }
}
