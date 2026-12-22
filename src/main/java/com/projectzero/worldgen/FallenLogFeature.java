package com.projectzero.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;

/**
 * A fallen tree: often a short upright stump, a gap, then the trunk lying on the ground (3 to 6
 * long). The fallen trunk gets moss in patches and the odd mushroom on top, and plants along its sides, all to suit
 * the biome ({@link NatureDressing}). The log block comes from
 * the config, so one feature serves oak, birch, spruce, jungle, acacia, dark oak and driftwood.
 */
public class FallenLogFeature extends Feature<BlockStateConfiguration> {
    public FallenLogFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos origin = ctx.origin();
        BlockState log = ctx.config().state;
        if (!log.hasProperty(RotatedPillarBlock.AXIS)) return false;
        // Fallen logs decorate after the town is laid out; in a yard or a square they read as a stray pillar.
        if (com.projectzero.worldgen.civ.TownZones.touchesTown(ctx, origin, 8)) return false;
        if (!solidGround(level, origin.below()) || !level.getBlockState(origin).canBeReplaced()) return false;

        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        boolean stump = r.nextFloat() < 0.6F;
        int start = stump ? 2 : 0;
        int length = 3 + r.nextInt(4);

        // Check the whole lying trunk has ground under it and room for it.
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = start; i < start + length; i++) {
            p.setWithOffset(origin, dir.getStepX() * i, 0, dir.getStepZ() * i);
            if (!level.getBlockState(p).canBeReplaced() || !solidGround(level, p.below())) return false;
        }
        if (stump) level.setBlock(origin, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), 2);
        NatureDressing.Climate climate = NatureDressing.climateAt(level, origin);
        boolean damp = climate == NatureDressing.Climate.LUSH;
        java.util.List<BlockPos> plants = new java.util.ArrayList<>();
        BlockState lying = log.setValue(RotatedPillarBlock.AXIS, dir.getAxis());
        for (int i = start; i < start + length; i++) {
            p.setWithOffset(origin, dir.getStepX() * i, 0, dir.getStepZ() * i);
            level.setBlock(p, lying, 2);
            // Ferns and grass come up along the sides of the trunk, where nothing trod them down.
            for (Direction side : new Direction[]{dir.getClockWise(), dir.getCounterClockWise()}) {
                if (r.nextFloat() < 0.5F) NatureDressing.footPlant(level, p.relative(side), climate, plants, r);
            }
            BlockPos above = p.above();
            if (climate == NatureDressing.Climate.DRY || !level.getBlockState(above).isAir()) continue;
            // Moss lies in one or two long patches, not a block here and there.
            boolean mossy = NatureDressing.patch(p.getX(), p.getY(), p.getZ(), 2.6, 41) > (damp ? 0.4 : 0.58);
            float roll = r.nextFloat();
            if (mossy) level.setBlock(above, Blocks.MOSS_CARPET.defaultBlockState(), 2);
            else if (roll < 0.12F) level.setBlock(above, (r.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM).defaultBlockState(), 2);
        }
        return true;
    }

    private static boolean solidGround(WorldGenLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.GRAVEL)
                || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.MUD);
    }
}
