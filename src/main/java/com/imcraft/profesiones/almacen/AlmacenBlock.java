package com.imcraft.profesiones.almacen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Contenedor (5.14.0). No tiene ventana: se usa con la terminal pegada a su toma (el frente, FACING). Al romperlo se
 * queda con lo de adentro (botín con copy_nbt) y pesa lo que carga.
 */
public class AlmacenBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public final AlmacenRegistro.Tamano tamano;

    public AlmacenBlock(AlmacenRegistro.Tamano tamano, Properties props) {
        super(props);
        this.tamano = tamano;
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
        return new AlmacenBlockEntity(pos, st);
    }

    @Override
    public void setPlacedBy(Level lvl, BlockPos pos, BlockState st, @Nullable LivingEntity quien, ItemStack item) {
        super.setPlacedBy(lvl, pos, st, quien, item);
        if (!lvl.isClientSide && quien instanceof Player p && lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be && be.dueno() == null)
            be.dueno(p.getUUID());
    }

    /** Sin ventana: dice qué tan lleno va y que le falta la terminal. Con un bloque en la mano, deja ponerlo (la terminal). */
    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (p.getItemInHand(hand).getItem() instanceof BlockItem) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be) {
            double pct = be.usados() * 100.0 / be.capacidad();
            p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "%s: %.1f %% lleno (%s de %s lugares, %d tipos). ",
                    tamano.nombre, pct, AlmacenItem.miles((long) Math.ceil(be.usados())), AlmacenItem.miles(be.capacidad()), be.datos().size()))
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Se usa con una terminal pegada a la toma del frente.").withStyle(ChatFormatting.GRAY)), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState st) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState st, Level lvl, BlockPos pos) {
        if (!(lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be) || be.usados() <= 0) return 0;
        return 1 + (int) Math.floor(be.usados() / be.capacidad() * 14);
    }
}
