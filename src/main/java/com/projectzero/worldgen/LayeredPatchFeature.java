package com.projectzero.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * A patch of undergrowth in two layers (DESIGN-DOCUMENT §35): a few tall plants toward the middle, never closer
 * together than {@code spacing}, then small ones filling in around them and thinning out to a loose edge. Replaces
 * vanilla's random patch, which scatters every plant alike and leaves clumps next to bald spots.
 */
public class LayeredPatchFeature extends Feature<LayeredPatchFeature.Config> {
    public record Config(BlockStateProvider tall, BlockStateProvider small, int tries, int radius, int spacing)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("tall").forGetter(Config::tall),
                BlockStateProvider.CODEC.fieldOf("small").forGetter(Config::small),
                Codec.intRange(1, 256).fieldOf("tries").forGetter(Config::tries),
                Codec.intRange(1, 12).fieldOf("radius").forGetter(Config::radius),
                Codec.intRange(1, 8).fieldOf("spacing").forGetter(Config::spacing)
        ).apply(i, Config::new));
    }

    public LayeredPatchFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        Config c = ctx.config();
        BlockPos o = ctx.origin();
        List<BlockPos> tall = new ArrayList<>();
        int placed = 0;
        for (int i = 0; i < c.tries / 5; i++) {
            BlockPos p = spot(level, o, r, c.radius * 0.7);
            if (p == null || !NatureDressing.spaced(tall, p, c.spacing)) continue;
            if (!put(level, p, c.tall.getState(r, p))) continue;
            tall.add(p);
            placed++;
        }
        for (int i = 0; i < c.tries; i++) {
            BlockPos p = spot(level, o, r, c.radius);
            if (p != null && put(level, p, c.small.getState(r, p))) placed++;
        }
        return placed > 0;
    }

    /** A free spot on the ground, likelier near the middle; null if the ground there is out of reach. */
    private static BlockPos spot(WorldGenLevel level, BlockPos o, RandomSource r, double radius) {
        double ang = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * radius;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(
                o.getX() + (int) Math.round(Math.cos(ang) * d), o.getY() + 3, o.getZ() + (int) Math.round(Math.sin(ang) * d));
        for (int k = 0; k < 7; k++) {
            if (level.getBlockState(p).isAir() && !level.getBlockState(p.below()).isAir()) return p.immutable();
            p.move(0, -1, 0);
        }
        return null;
    }

    private static boolean put(WorldGenLevel level, BlockPos p, BlockState s) {
        if (!s.canSurvive(level, p)) return false;
        if (s.getBlock() instanceof DoublePlantBlock) {
            if (!level.getBlockState(p.above()).isAir()) return false;
            DoublePlantBlock.placeAt(level, s, p, 2);
        } else {
            level.setBlock(p, s, 2);
        }
        return true;
    }
}
