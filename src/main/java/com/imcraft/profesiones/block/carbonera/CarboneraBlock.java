package com.imcraft.profesiones.block.carbonera;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Carbonera: montón de tierra donde se mete leña (troncos), se prende con encendedor y en unos minutos sale
 * carbón vegetal (más que en el horno: 1 a 2 por tronco). Con lluvia encima se apaga; echa humo que se ve de lejos.
 * Clic derecho con troncos: meter. Con encendedor o carga de fuego: prender. Con la mano vacía: sacar el carbón.
 */
public class CarboneraBlock extends BaseEntityBlock {

    /** 0 vacía, 1 con leña, 2 prendida, 3 lista (carbón). */
    public static final IntegerProperty ESTADO = IntegerProperty.create("estado", 0, 3);
    public static final BooleanProperty HUMO = BooleanProperty.create("humo");
    private static final VoxelShape FORMA = Shapes.or(Block.box(0, 0, 0, 16, 6, 16), Block.box(2, 6, 2, 14, 10, 14), Block.box(5, 10, 5, 11, 13, 11));

    public CarboneraBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(ESTADO, 0).setValue(HUMO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(ESTADO, HUMO);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new CarboneraBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        return lvl.isClientSide ? null : createTickerHelper(type, ModBlocks.CARBONERA_BE.get(), CarboneraBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!(lvl.getBlockEntity(pos) instanceof CarboneraBlockEntity be)) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        ItemStack mano = p.getItemInHand(hand);
        int estado = st.getValue(ESTADO);
        if (mano.is(ItemTags.LOGS_THAT_BURN) && estado <= 1) {
            int cabe = CarboneraBlockEntity.MAX - be.lena;
            int n = Math.min(cabe, mano.getCount());
            if (n <= 0) {
                p.displayClientMessage(Component.literal("Ya está llena (" + CarboneraBlockEntity.MAX + " troncos).").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            be.lena += n;
            if (!p.getAbilities().instabuild) mano.shrink(n);
            be.cambio();
            lvl.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1F, 0.9F);
            p.displayClientMessage(Component.literal("Leña: " + be.lena + " de " + CarboneraBlockEntity.MAX + ". Préndela con encendedor.")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        if ((mano.is(Items.FLINT_AND_STEEL) || mano.is(Items.FIRE_CHARGE)) && estado == 1) {
            be.prender(p);
            if (mano.is(Items.FIRE_CHARGE)) {
                if (!p.getAbilities().instabuild) mano.shrink(1);
            } else mano.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            lvl.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1F, 1F);
            p.displayClientMessage(Component.literal("Prendiste la carbonera: tarda unos " + Math.max(1, be.lena * CarboneraBlockEntity.TICKS_TRONCO / 1200)
                    + " min. No la destapes.").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (estado == 3) {
            be.sacar(p);
            return InteractionResult.CONSUME;
        }
        p.displayClientMessage(Component.literal(be.estadoTexto()).withStyle(ChatFormatting.GRAY), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState st, Level lvl, BlockPos pos, RandomSource r) {
        if (st.getValue(ESTADO) != 2 || !st.getValue(HUMO)) return;
        lvl.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, pos.getX() + 0.5 + r.nextDouble() / 6 - 0.08,
                pos.getY() + 0.85, pos.getZ() + 0.5 + r.nextDouble() / 6 - 0.08, 0, 0.05, 0);
        if (r.nextInt(4) == 0) lvl.addParticle(ParticleTypes.SMOKE, pos.getX() + r.nextDouble(), pos.getY() + 0.4, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
        if (r.nextInt(30) == 0) lvl.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE,
                SoundSource.BLOCKS, 0.6F, 0.8F, false);
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean moving) {
        if (!st.is(nuevo.getBlock()) && lvl.getBlockEntity(pos) instanceof CarboneraBlockEntity be) be.soltar();
        super.onRemove(st, lvl, pos, nuevo, moving);
    }
}
