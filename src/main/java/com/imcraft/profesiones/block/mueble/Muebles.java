package com.imcraft.profesiones.block.mueble;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Los muebles concretos. */
public final class Muebles {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final EnumProperty<Carga> CARGA = EnumProperty.create("carga", Carga.class);
    public static final IntegerProperty CANTIDAD = IntegerProperty.create("cantidad", 1, 3);

    /** Taquilla de 2 de alto con puerta animada. */
    public static class Taquilla extends MuebleAltoBlock {
        public Taquilla(Properties p, String title) {
            super(p, 3, title, Formas.box(1, 0, 1, 15, 16, 15));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                    .setValue(HALF, DoubleBlockHalf.LOWER).setValue(OPEN, false));
        }

        @Override
        public boolean animated() {
            return true;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OPEN);
        }
    }

    /** Anaquel metálico de 2 de alto: el modelo cambia con lo que tiene. */
    public static class Anaquel extends MuebleAltoBlock {
        public Anaquel(Properties p, String title) {
            super(p, 3, title, Formas.box(1, 0, 2, 15, 16, 14));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                    .setValue(HALF, DoubleBlockHalf.LOWER).setValue(CARGA, Carga.VACIO));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CARGA);
        }
    }

    /** Caja con tapa animada (militar, de munición). */
    public static class Caja extends MuebleBlock {
        public Caja(Properties p, int rows, String title, Map<Direction, VoxelShape> shape) {
            super(p, rows, title, shape);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
        }

        @Override
        public boolean animated() {
            return true;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OPEN);
        }
    }

    /** Cajas de cartón: de 1 a 3 en un bloque (se apilan como las velas); abiertas cuando están vacías. */
    public static class Carton extends MuebleBlock {
        private static final Map<Direction, VoxelShape>[] SHAPES = new Map[]{
                Formas.box(2, 0, 2, 14, 6, 14), Formas.box(2, 0, 2, 14, 11, 14), Formas.box(2, 0, 2, 14, 15, 14)};

        public Carton(Properties p, String title) {
            super(p, 2, title, SHAPES[0]);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                    .setValue(CANTIDAD, 1).setValue(CARGA, Carga.VACIO));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CANTIDAD, CARGA);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPES[s.getValue(CANTIDAD) - 1].get(s.getValue(FACING));
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean canBeReplaced(BlockState s, BlockPlaceContext ctx) {
            return !ctx.isSecondaryUseActive() && ctx.getItemInHand().getItem() == asItem() && s.getValue(CANTIDAD) < 3
                    || super.canBeReplaced(s, ctx);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockState here = ctx.getLevel().getBlockState(ctx.getClickedPos());
            if (here.is(this)) return here.setValue(CANTIDAD, Math.min(3, here.getValue(CANTIDAD) + 1));
            return super.getStateForPlacement(ctx);
        }
    }

    /** Estantería de libros: solo acepta libros y revistas. */
    public static class Estanteria extends MuebleBlock {
        public Estanteria(Properties p, String title) {
            super(p, 2, title, Formas.box(0, 0, 2, 16, 16, 16));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CARGA, Carga.VACIO));
        }

        @Override
        public boolean onlyBooks() {
            return true;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CARGA);
        }
    }

    private Muebles() {}
}
