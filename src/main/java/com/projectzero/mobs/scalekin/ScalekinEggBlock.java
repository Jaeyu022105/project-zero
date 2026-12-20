package com.projectzero.mobs.scalekin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Scalekin egg: a leathery, salt-flecked egg the Brood-priest lays mid-fight. One hit smashes it; left alone it
 * hatches a young warrior (the priest counts the time and does the hatching, see {@link ScalekinBroodPriestEntity}).
 * Drops nothing.
 */
public class ScalekinEggBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 10, 12);

    public ScalekinEggBlock(Properties props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }
}
