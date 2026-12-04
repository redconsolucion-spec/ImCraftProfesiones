package com.imcraft.profesiones.block.fuente;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Conocimiento;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Turbina de río, termopar y caldera de vapor (5.15.4). La turbina se pone dentro del agua (FACING = hacia donde corre);
 * el termopar pegado a una fogata; la caldera con agua (cubetas o una fuente pegada) y combustible, se prende con
 * pedernal o carga de fuego y se apaga con Shift + mano vacía. Clic vacío: estado; refacciones: reparar; trapo: limpiar la turbina.
 */
public class FuenteBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED, LIT = BlockStateProperties.LIT;
    public final FuenteTipo tipo;

    public FuenteBlock(FuenteTipo tipo, Properties p) {
        super(p);
        this.tipo = tipo;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, WATERLOGGED, LIT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        FluidState f = ctx.getLevel().getFluidState(ctx.getClickedPos());
        boolean agua = f.is(FluidTags.WATER);
        if (tipo == FuenteTipo.TURBINA && !agua) return null;
        Direction d = tipo == FuenteTipo.TURBINA ? ctx.getHorizontalDirection() : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, d).setValue(WATERLOGGED, agua && f.isSource());
    }

    @Override
    @SuppressWarnings("deprecation")
    public FluidState getFluidState(BlockState st) {
        return st.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(st);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState st, Direction d, BlockState otro, LevelAccessor l, BlockPos pos, BlockPos otroPos) {
        if (st.getValue(WATERLOGGED)) l.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
        return super.updateShape(st, d, otro, l, pos, otroPos);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        return switch (tipo) {
            case TERMOPAR -> Block.box(4, 0, 4, 12, 10, 12);
            default -> Block.box(1, 0, 1, 15, 16, 15);
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new FuenteBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide ? null : createTickerHelper(type, ModBlocks.FUENTE_BE.get(), FuenteBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof FuenteBlockEntity be) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        ItemStack mano = p.getItemInHand(hand);
        String id = String.valueOf(ForgeRegistries.ITEMS.getKey(mano.getItem()));
        String r;
        if (mano.isEmpty() && tipo == FuenteTipo.BIOGAS && !p.isShiftKeyDown()) {   // 5.15.5: arrancar / apagar
            if (be.encendido) {
                be.encendido = false;
                r = "Apagaste el generador de biogás.";
            } else if (be.gas < 0.05) r = "No tiene gas: pégalo a un biodigestor o dale clic con un tanque de gas.";
            else if (be.vida <= 0) r = "Está descompuesto: refacciones.";
            else {
                be.encendido = true;
                l.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 0.6F);
                r = "¡Arrancó el generador de biogás!";
            }
            be.sync();
        } else if (tipo == FuenteTipo.BIOGAS && mano.getItem() instanceof com.imcraft.profesiones.item.TanqueItem t && t.gas.equals("gas")) {
            int hay = mano.getMaxDamage() - mano.getDamageValue();
            int q = (int) Math.min(hay, Math.floor(32 - be.gas));
            if (q <= 0) r = "El depósito de gas está lleno.";
            else {
                be.gas += q;
                p.setItemInHand(hand, com.imcraft.profesiones.item.TanqueItem.gastar(mano, q));
                be.sync();
                l.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
                r = be.estado();
            }
        } else if (mano.isEmpty()) {
            if (tipo == FuenteTipo.CALDERA && p.isShiftKeyDown() && be.quema > 0) {
                be.quema = 0;
                be.quemados = 0;
                be.sync();
                l.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1F);
                r = "Apagaste el fuego de la caldera.";
            } else r = be.estado();
        } else if (id.equals("imcraftprof:refacciones")) {
            if (be.vida >= 100) r = "No le hace falta.";
            else {
                if (!p.getAbilities().instabuild) mano.shrink(1);
                if (Conocimiento.intento(sp, "mecanica", -1)) r = "La reparación no quedó: se echó a perder la refacción.";
                else {
                    be.vida = Math.min(100, be.vida + 25);
                    be.sync();
                    l.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.4F);
                    r = "Reparado: " + be.vida + " %.";
                }
            }
        } else if (tipo == FuenteTipo.TURBINA && id.equals("imcraftprof:trapo")) {
            if (be.sucio < 1) r = "Ya está limpia.";
            else {
                be.sucio = 0;
                be.sync();
                if (!p.getAbilities().instabuild && l.random.nextInt(4) == 0) mano.shrink(1);
                l.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 0.8F, 1F);
                r = "Le quitaste las hojas y la arena: vuelve a dar todo.";
            }
        } else if (tipo == FuenteTipo.CALDERA && mano.is(Items.WATER_BUCKET)) {
            double cap = KitConfig.settings().caldera_agua_l;
            if (be.agua > cap - 10) r = "Ya está llena de agua.";
            else {
                be.agua = Math.min(cap, be.agua + 10);
                if (!p.getAbilities().instabuild) p.setItemInHand(hand, new ItemStack(Items.BUCKET));
                be.sync();
                l.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1F);
                r = be.estado();
            }
        } else if (tipo == FuenteTipo.CALDERA && (mano.is(Items.FLINT_AND_STEEL) || mano.is(Items.FIRE_CHARGE))) {
            if (be.quema > 0) r = "Ya está encendida.";
            else if (!be.siguiente()) r = "No tiene combustible: échale leña o carbón.";
            else {
                be.quemados = 0;
                if (!p.getAbilities().instabuild) {
                    if (mano.isDamageableItem()) mano.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
                    else mano.shrink(1);
                }
                be.sync();
                l.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1F, 1F);
                r = "Prendiste la caldera: tarda en tomar presión.";
            }
        } else if (tipo == FuenteTipo.CALDERA && FuenteBlockEntity.segundos(mano) > 0) {
            int k = be.cabeLena(mano);
            if (k <= 0) r = "No cabe (o es otro combustible del que tiene).";
            else {
                be.meterLena(mano, k);
                if (!p.getAbilities().instabuild) mano.shrink(k);
                be.sync();
                r = be.estado();
            }
        } else return InteractionResult.PASS;
        sp.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }
}
