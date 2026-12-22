package com.projectzero.city;

import com.projectzero.furniture.FurnitureShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A block that looks the same from every side but is not a full cube: lamp head, café table, parasol. */
public class ShapedBlock extends Block {
    private final VoxelShape shape;

    /** @param parts {x0, y0, z0, x1, y1, z1} boxes in pixels */
    public ShapedBlock(Properties props, double[][] parts) {
        super(props);
        this.shape = FurnitureShapes.byFacing(parts).get(Direction.NORTH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape;
    }
}
