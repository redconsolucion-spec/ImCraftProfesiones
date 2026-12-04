package com.imcraft.profesiones.almacen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Terminal de acceso directo (5.14.0): sin corriente, se pega a la toma (el frente) de UN contenedor y solo muestra ese.
 * FACING = hacia donde mira (igual que el frente del contenedor que tiene detrás).
 */
public class TerminalBlock extends HorizontalDirectionalBlock {

    private static final Map<Direction, VoxelShape> FORMAS = new EnumMap<>(Direction.class);

    static {
        // mirando al sur: pegada a la cara norte de su bloque
        double x0 = 2, x1 = 15.6, y0 = 1, y1 = 13.5, z0 = 0, z1 = 4.5;
        FORMAS.put(Direction.SOUTH, Block.box(x0, y0, z0, x1, y1, z1));
        FORMAS.put(Direction.NORTH, Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0));
        FORMAS.put(Direction.EAST, Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0));
        FORMAS.put(Direction.WEST, Block.box(16 - z1, y0, x0, 16 - z0, y1, x1));
    }

    /** 5.14.4: rasguños de rata (hay ratas en el contenedor). */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty RASGUNOS =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("rasgunos");

    public TerminalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(RASGUNOS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, RASGUNOS);
    }

    /** El contenedor al que está pegada (o null si ya no está o no le da la toma). */
    @Nullable
    public static AlmacenBlockEntity contenedor(BlockGetter lvl, BlockPos pos, Direction mira) {
        BlockPos c = pos.relative(mira.getOpposite());
        BlockState st = lvl.getBlockState(c);
        if (!(st.getBlock() instanceof AlmacenBlock) || st.getValue(FACING) != mira) return null;
        return lvl.getBlockEntity(c) instanceof AlmacenBlockEntity be ? be : null;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getClickedFace();
        AlmacenBlockEntity c;
        if (f.getAxis().isHorizontal() && (c = contenedor(ctx.getLevel(), ctx.getClickedPos(), f)) != null)
            return defaultBlockState().setValue(FACING, f).setValue(RASGUNOS, c.ratas() > 0);
        for (Direction d : Direction.Plane.HORIZONTAL)
            if ((c = contenedor(ctx.getLevel(), ctx.getClickedPos(), d)) != null)
                return defaultBlockState().setValue(FACING, d).setValue(RASGUNOS, c.ratas() > 0);
        if (ctx.getPlayer() != null && !ctx.getLevel().isClientSide)
            ctx.getPlayer().displayClientMessage(Component.literal("La terminal se pega a la toma (el frente) de un contenedor.")
                    .withStyle(ChatFormatting.GRAY), true);
        return null;
    }

    @Override
    public boolean canSurvive(BlockState st, LevelReader lvl, BlockPos pos) {
        return contenedor(lvl, pos, st.getValue(FACING)) != null;
    }

    @Override
    public void neighborChanged(BlockState st, Level lvl, BlockPos pos, Block b, BlockPos de, boolean mov) {
        super.neighborChanged(st, lvl, pos, b, de, mov);
        if (!lvl.isClientSide && !canSurvive(st, lvl, pos)) lvl.destroyBlock(pos, true);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return FORMAS.get(st.getValue(FACING));
    }

    @Override
    public BlockState rotate(BlockState st, Rotation rot) {
        return st.setValue(FACING, rot.rotate(st.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState st, Mirror m) {
        return st.rotate(m.getRotation(st.getValue(FACING)));
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (lvl.isClientSide) return InteractionResult.SUCCESS;   // el servidor decide (candado, forzar o abrir)
        AlmacenBlockEntity be = contenedor(lvl, pos, st.getValue(FACING));
        if (be == null) return InteractionResult.PASS;
        InteractionResult r = AlmacenBlock.candado(be, p, hand, lvl, pos);   // 5.14.2: poner, quitar o forzar el candado
        if (r != null) return r;
        if (!be.puede(p)) {
            p.displayClientMessage(Component.literal("Tiene candado: fuérzalo con una cizalla o una palanca.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        InteractionResult m = Ratas.usar(be, p, hand, lvl, pos, true);   // 5.14.4: trampa y veneno
        if (m != null) return m;
        m = AlmacenBlock.equipo(be, p, hand, lvl, pos);   // 5.14.5: cámara fría y congelador
        if (m != null) return m;
        m = AlmacenBlock.mantenimiento(be, p, hand, lvl, be.getBlockPos());   // 5.14.3: también desde la terminal
        if (m != null) return m;
        be.revisar();
        if (be.atorado()) {
            p.displayClientMessage(Component.literal("La toma se atoró por el deterioro (0 %): repara el contenedor.")
                    .withStyle(ChatFormatting.RED), true);
            lvl.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6f, 0.6f);
            return InteractionResult.CONSUME;
        }
        if (be.forzado() && !be.forzadoPor().isEmpty() && p.getUUID().equals(be.dueno())) {
            p.sendSystemMessage(Component.literal("¡Forzaron tu " + be.tamano().nombre.toLowerCase(java.util.Locale.ROOT) + "! ("
                    + be.forzadoPor() + ")").withStyle(ChatFormatting.RED));
            be.visto();
        }
        TerminalMenu.abrir((ServerPlayer) p, be.getBlockPos(), pos);
        lvl.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.5f, 1.4f);
        return InteractionResult.CONSUME;
    }

    /** El objeto de la terminal. */
    public static class Objeto extends BlockItem {
        public Objeto(Block b, Properties props) {
            super(b, props);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level lvl, List<Component> l, TooltipFlag f) {
            l.add(Component.literal("Se pega a la toma (el frente) de un contenedor y muestra solo ese.").withStyle(ChatFormatting.GRAY));
            l.add(Component.literal("No usa corriente.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
