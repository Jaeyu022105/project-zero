package com.projectzero.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModFeatures;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.terrain.Hollows;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Alpine tree line filter (DESIGN-DOCUMENT §15b): trees thin out linearly above {@code startY}
 * (default 200) and stop completely at {@code stopY} (default 230). With {@code fromY} the plant only
 * grows from that height up: the small, wind-bent trees near the line (§40).
 */
public class TreeLinePlacementFilter extends PlacementFilter {
    public static final MapCodec<TreeLinePlacementFilter> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.optionalFieldOf("start_y", 200).forGetter(f -> f.startY),
            Codec.INT.optionalFieldOf("stop_y", 230).forGetter(f -> f.stopY),
            Codec.INT.optionalFieldOf("from_y", Integer.MIN_VALUE).forGetter(f -> f.fromY)
    ).apply(i, TreeLinePlacementFilter::new));

    private final int startY;
    private final int stopY;
    private final int fromY;

    public TreeLinePlacementFilter(int startY, int stopY, int fromY) {
        this.fromY = fromY;
        this.startY = startY;
        this.stopY = Math.max(startY + 1, stopY);
    }

    public int startY() { return startY; }

    public int stopY() { return stopY; }

    /** True for the plants that only grow near the line. */
    public boolean onlyAbove() { return fromY != Integer.MIN_VALUE; }

    /** How much higher up a tree in this hollow is as good as standing, in blocks. */
    public static int shift(double hollow) {
        return (int) Math.round(hollow > 0.0 ? hollow * 44.0 : hollow * 14.0);
    }

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        int y = pos.getY();
        // The third continent's ranges are twice as high, and pines climb to just above its cloud sea (§36e)
        if (ctx.getLevel().getLevel().dimension() == Continent.THIRD.dimension()) y -= 62;
        // snow slides down the gullies and takes young trees along; on the ribs between them they climb higher (§45)
        if (y > Math.min(startY, fromY) - 45) {
            double hollow = Hollows.of(ctx.getLevel().getLevel().getChunkSource().randomState()).hollow(pos.getX(), pos.getZ());
            y += shift(hollow);
        }
        if (y < fromY) return false;
        if (y < startY) return true;
        if (y >= stopY) return false;
        float keep = (float) (stopY - y) / (float) (stopY - startY);
        return random.nextFloat() < keep;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModFeatures.TREE_LINE.get();
    }
}
