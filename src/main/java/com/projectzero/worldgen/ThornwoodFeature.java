package com.projectzero.worldgen;

import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Crooked Bloodmoon Steppe tree. The furthest log or thorn stays within ten blocks of its origin. */
public final class ThornwoodFeature extends Feature<NoneFeatureConfiguration> {
    public ThornwoodFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos origin = ctx.origin();
        if (!level.getBlockState(origin.below()).is(BlockTags.DIRT)) return false;
        RandomSource random = ctx.random();
        BlockState log = ModNature.THORNWOOD_LOG.get().defaultBlockState();
        int height = 8 + random.nextInt(6);
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos.MutableBlockPos trunk = origin.mutable();
        BlockPos[] anchors = new BlockPos[height];
        int offsetX = 0, offsetZ = 0;
        for (int y = 0; y < height; y++) {
            if (y > 5 && y % 3 == 0 && random.nextBoolean()) {
                offsetX += lean.getStepX();
                offsetZ += lean.getStepZ();
            }
            trunk.set(origin.getX() + offsetX, origin.getY() + y, origin.getZ() + offsetZ);
            placeIfOpen(level, trunk, log);
            anchors[y] = trunk.immutable();
        }
        int branches = 3 + random.nextInt(3);
        for (int i = 0; i < branches; i++) {
            BlockPos start = anchors[height / 2 + random.nextInt(height - height / 2)];
            branch(level, start, Direction.Plane.HORIZONTAL.getRandomDirection(random), 3 + random.nextInt(3), random);
        }
        // Low roots and thorn clusters make the tree silhouette uneven without spreading to a neighbour chunk.
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos root = origin.relative(direction, 2 + random.nextInt(2));
            if (level.getBlockState(root).isAir() || level.getBlockState(root).canBeReplaced()) {
                placeIfOpen(level, root, log.setValue(RotatedPillarBlock.AXIS, direction.getAxis()));
            }
        }
        return true;
    }

    private static void branch(WorldGenLevel level, BlockPos start, Direction direction, int length, RandomSource random) {
        BlockPos.MutableBlockPos p = start.mutable();
        BlockState log = ModNature.THORNWOOD_LOG.get().defaultBlockState();
        for (int i = 0; i < length; i++) {
            p.move(direction).move(Direction.UP);
            placeIfOpen(level, p, log.setValue(RotatedPillarBlock.AXIS,
                    direction.getAxis() == Direction.Axis.X ? Direction.Axis.X : Direction.Axis.Z));
            if (i == length - 1 || random.nextBoolean()) {
                BlockState thorns = ModNature.THORNWOOD_THORNS.get().defaultBlockState()
                        .setValue(SweetBerryBushBlock.AGE, SweetBerryBushBlock.MAX_AGE);
                placeIfOpen(level, p.above(), thorns);
                placeIfOpen(level, p.above().relative(direction.getClockWise()), thorns);
                placeIfOpen(level, p.above().relative(direction.getCounterClockWise()), thorns);
                placeIfOpen(level, p.above().above(), thorns);
            }
            if (i == 1 && random.nextBoolean()) direction = direction.getClockWise();
        }
    }

    private static void placeIfOpen(WorldGenLevel level, BlockPos pos, BlockState state) {
        BlockState current = level.getBlockState(pos);
        if (current.isAir() || current.canBeReplaced() || current.is(BlockTags.LEAVES)) level.setBlock(pos, state, 2);
    }
}
