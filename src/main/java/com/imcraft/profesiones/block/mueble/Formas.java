package com.imcraft.profesiones.block.mueble;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** Formas de colisión giradas según hacia dónde mira el mueble (definidas mirando al norte). */
public final class Formas {

    public static Map<Direction, VoxelShape> box(double x0, double y0, double z0, double x1, double y1, double z1) {
        Map<Direction, VoxelShape> m = new EnumMap<>(Direction.class);
        m.put(Direction.NORTH, Block.box(x0, y0, z0, x1, y1, z1));
        m.put(Direction.EAST, Block.box(16 - z1, y0, x0, 16 - z0, y1, x1));
        m.put(Direction.SOUTH, Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0));
        m.put(Direction.WEST, Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0));
        return m;
    }

    private Formas() {}
}
