package com.imcraft.profesiones.block.quimica;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Biodigestor y alambique: se usan con clic derecho (sin ventana). ACTIVO = está trabajando. */
public class ProcesoBlock extends BaseEntityBlock {

    public static final BooleanProperty ACTIVO = BooleanProperty.create("activo");
    public final String tipo;
    private final VoxelShape forma;

    public ProcesoBlock(String tipo, VoxelShape forma, Properties props) {
        super(props);
        this.tipo = tipo;
        this.forma = forma;
        registerDefaultState(stateDefinition.any().setValue(ACTIVO, false).setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(ACTIVO, HorizontalDirectionalBlock.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.getHorizontalDirection().getOpposite());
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
        return new ProcesoBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        return lvl.isClientSide ? null : createTickerHelper(type, ModBlocks.PROCESO_BE.get(), ProcesoBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!(lvl.getBlockEntity(pos) instanceof ProcesoBlockEntity be)) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        be.usar(p, hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState st, Level lvl, BlockPos pos, RandomSource r) {
        if (!st.getValue(ACTIVO)) return;
        if (tipo.equals("alambique")) {
            if (r.nextInt(3) == 0) lvl.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0, 0.03, 0);
            if (r.nextInt(5) == 0) lvl.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5 + r.nextDouble() * 0.3, pos.getY() + 0.3,
                    pos.getZ() + 0.5, 0, 0, 0);
        } else if (r.nextInt(4) == 0) {
            lvl.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.95, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.02, 0);
        }
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean moving) {
        if (!st.is(nuevo.getBlock()) && lvl.getBlockEntity(pos) instanceof ProcesoBlockEntity be) be.soltar();
        super.onRemove(st, lvl, pos, nuevo, moving);
    }
}
