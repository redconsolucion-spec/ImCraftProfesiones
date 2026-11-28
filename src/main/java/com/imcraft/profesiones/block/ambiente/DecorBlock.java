package com.imcraft.profesiones.block.ambiente;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Bloque de ambientación (modelo de cajitas, ver tools/ambiente.py). Mira hacia quien lo coloca; los de pared
 * quedan con la espalda contra la pared. La forma se gira según hacia dónde mira.
 */
public class DecorBlock extends HorizontalDirectionalBlock {

    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    private final boolean solid;

    public DecorBlock(Properties p, AmbienteDatos.Datos d) {
        super(p);
        this.solid = d.solido();
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            shapes.put(dir, rotated(d.x0(), d.y0(), d.z0(), d.x1(), d.y1(), d.z1(), dir));
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Caja definida mirando al norte, girada a dir (giro horario visto desde arriba, como el modelo). */
    private static VoxelShape rotated(double x0, double y0, double z0, double x1, double y1, double z1, Direction dir) {
        double ax0 = x0, az0 = z0, ax1 = x1, az1 = z1;
        switch (dir) {
            case EAST -> { ax0 = 16 - z1; ax1 = 16 - z0; az0 = x0; az1 = x1; }
            case SOUTH -> { ax0 = 16 - x1; ax1 = 16 - x0; az0 = 16 - z1; az1 = 16 - z0; }
            case WEST -> { ax0 = z0; ax1 = z1; az0 = 16 - x1; az1 = 16 - x0; }
            default -> { }
        }
        return Block.box(ax0, y0, az0, ax1, Math.min(16, y1), az1);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(s.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return solid ? shapes.get(s.getValue(FACING)) : Shapes.empty();
    }
}
