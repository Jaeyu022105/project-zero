package com.projectzero.den.block;

import com.projectzero.den.DenRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something thin lying on the floor: spilled resin (which holds on to boots) or a cast snake skin. */
public class FloorPatchBlock extends Block {
    private final VoxelShape shape;
    private final boolean sticky;

    public FloorPatchBlock(Properties properties, boolean sticky) { this(properties, sticky, 1); }

    /** @param height how tall the outline is, in pixels */
    public FloorPatchBlock(Properties properties, boolean sticky, int height) {
        super(properties);
        this.shape = Block.box(0, 0, 0, 16, height, 16);
        this.sticky = sticky;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        // The nest's own never stick.
        if (!sticky || !entity.onGround() || !(entity instanceof LivingEntity) || entity instanceof Enemy) return;
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(DenRules.RESIN_DRAG, 1, DenRules.RESIN_DRAG));
    }
}
