package com.projectzero.furniture;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** Builds per-facing outlines from north-facing boxes, turned the same way as the blockstate's y rotation. */
public final class FurnitureShapes {
    private FurnitureShapes() {}

    /** {@code parts} are {x0, y0, z0, x1, y1, z1} in pixels for the model facing north. */
    public static Map<Direction, VoxelShape> byFacing(double[][] parts) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] part : parts) shape = Shapes.or(shape, rotated(part, d));
            shapes.put(d, shape.optimize());
        }
        return shapes;
    }

    static VoxelShape union(double[][] parts) {
        VoxelShape shape = Shapes.empty();
        for (double[] b : parts) shape = Shapes.or(shape, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        return shape.optimize();
    }

    /** Turns a north-facing box clockwise (seen from above): north goes to east, as blockstate y=90 does. */
    private static VoxelShape rotated(double[] b, Direction facing) {
        double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
        int turns = switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        for (int i = 0; i < turns; i++) {
            double nx0 = 16 - z1, nx1 = 16 - z0;
            z0 = x0;
            z1 = x1;
            x0 = nx0;
            x1 = nx1;
        }
        return Block.box(x0, b[1], z0, x1, b[4], z1);
    }
}
