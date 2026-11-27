package com.imcraft.profesiones.block.barricada;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Barricadas del cerco de cuarentena, retenes y bases: costales, concertina, erizo checo y caballete. */
public final class Barricadas {

    private Barricadas() {}

    /** Bloque con orientación horizontal y forma fija para norte/sur y este/oeste. */
    public static class Orientado extends HorizontalDirectionalBlock {
        private final VoxelShape ns, ew, colNs, colEw;

        public Orientado(Properties p, VoxelShape ns, VoxelShape ew, VoxelShape colNs, VoxelShape colEw) {
            super(p);
            this.ns = ns;
            this.ew = ew;
            this.colNs = colNs;
            this.colEw = colEw;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        protected boolean ns(BlockState s) {
            Direction d = s.getValue(FACING);
            return d == Direction.NORTH || d == Direction.SOUTH;
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return ns(s) ? ns : ew;
        }

        @Override
        public VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return ns(s) ? colNs : colEw;
        }

        @Override
        public BlockState rotate(BlockState s, Rotation r) {
            return s.setValue(FACING, r.rotate(s.getValue(FACING)));
        }

        @Override
        public BlockState mirror(BlockState s, Mirror m) {
            return s.rotate(m.getRotation(s.getValue(FACING)));
        }
    }

    /**
     * Rollo de alambre de púas: no se puede atravesar rápido (como telaraña, pero menos) y lastima poquito.
     * Los objetos tirados pasan sin problema.
     */
    public static class Concertina extends Orientado {
        public Concertina(Properties p) {
            super(p, Block.box(0, 0, 3, 16, 13, 13), Block.box(3, 0, 0, 13, 13, 16), Shapes.empty(), Shapes.empty());
        }

        @Override
        public void entityInside(BlockState s, Level level, BlockPos pos, Entity e) {
            if (e instanceof ItemEntity) return;
            e.makeStuckInBlock(s, new Vec3(0.35, 0.6, 0.35));
            if (!level.isClientSide && e instanceof LivingEntity le && level.getGameTime() % 15 == 0) {
                le.hurt(level.damageSources().cactus(), 1.0f);
            }
        }
    }

    public static Orientado erizo(Properties p) {
        VoxelShape s = Block.box(1, 0, 1, 15, 14, 15);
        return new Orientado(p, s, s, s, s);
    }

    public static Orientado caballete(Properties p) {
        // barrera en A: tablero arriba, patas abiertas; se brinca con un salto pero detiene vehículos y zombies
        VoxelShape ns = Block.box(0, 0, 4, 16, 16, 12), ew = Block.box(4, 0, 0, 12, 16, 16);
        VoxelShape cns = Block.box(0, 0, 5, 16, 18, 11), cew = Block.box(5, 0, 0, 11, 18, 16);
        return new Orientado(p, ns, ew, cns, cew);
    }
}
