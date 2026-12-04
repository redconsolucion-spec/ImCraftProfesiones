package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Conocimiento;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Rueda hidráulica (5.15.3b). Se pone en la orilla con el agua corriente debajo: FACING = hacia donde corre el agua (el
 * sentido en que miras al ponerla); el eje queda de lado. Clic con un alternador: ponérselo (da luz si no mueve un molino);
 * Shift + llave: quitarlo; mano vacía: estado.
 */
public class RuedaBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 16, 16);

    public RuedaBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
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
        return new RuedaBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide ? null : createTickerHelper(type, ModBlocks.RUEDA_HIDRAULICA_BE.get(), RuedaBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        ItemStack mano = p.getItemInHand(hand);
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(mano.getItem());
        boolean alt = id != null && id.toString().equals("imcraftprof:alternador");
        boolean llave = p.isShiftKeyDown() && id != null && (id.getPath().equals("wrench") || id.toString().equals("imcraftprof:llave"));
        if (!mano.isEmpty() && !alt && !llave) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof RuedaBlockEntity be) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        String r;
        if (alt) {
            if (be.alternador) r = "Ya tiene alternador.";
            else if (Conocimiento.intento(sp, "electronica", -1)) r = "No quedó bien conectado. Inténtalo otra vez.";
            else {
                if (!p.getAbilities().instabuild) mano.shrink(1);
                be.alternador = true;
                be.setChanged();
                l.sendBlockUpdated(pos, st, st, 3);
                l.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1F, 1F);
                r = "Le pusiste el alternador: da luz cuando no mueve un molino.";
            }
        } else if (llave) {
            if (!be.alternador) r = "No tiene alternador.";
            else {
                be.alternador = false;
                be.setChanged();
                l.sendBlockUpdated(pos, st, st, 3);
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("imcraftprof", "alternador"))));
                r = "Quitaste el alternador.";
            }
        } else {
            double f = RuedaBlockEntity.fuerzaEn(l, pos, st.getValue(FACING));
            r = String.format(Locale.ROOT, "Rueda hidráulica: fuerza del agua %.0f %%%s · %s.", f * 100,
                    f <= 0 ? " (necesita agua corriente debajo, en el sentido en que gira)" : "",
                    be.moviendo ? "mueve el molino de aceite" : be.alternador ? String.format(Locale.ROOT, "da %.1f u/s de luz",
                            KitConfig.settings().rueda_us * f) : "sin molino ni alternador");
        }
        sp.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState st, Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock()) && !l.isClientSide && l.getBlockEntity(pos) instanceof RuedaBlockEntity be && be.alternador)
            Block.popResource(l, pos, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("imcraftprof", "alternador"))));
        super.onRemove(st, l, pos, nuevo, mov);
    }
}
