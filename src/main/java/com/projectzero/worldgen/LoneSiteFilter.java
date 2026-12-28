package com.projectzero.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModFeatures;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * For small builds that must be rare and never stand side by side (DESIGN-DOCUMENT §47), where the game's rarity filter
 * throws its dice for every chunk alone and so makes neighbours by chance. The land is split into squares of
 * {@code spacing} chunks with one site in each, at least {@code separation} chunks from the next. A site is given to one
 * thing only: it draws a number from 0 to 999, and a feature takes those from {@code from} up to {@code to}. Features of the
 * same biome with the same squares and shares that don't overlap therefore keep apart from each other too.
 */
public class LoneSiteFilter extends PlacementFilter {
    public static final MapCodec<LoneSiteFilter> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 256).fieldOf("spacing").forGetter(f -> f.spacing),
            Codec.intRange(0, 255).fieldOf("separation").forGetter(f -> f.separation),
            Codec.intRange(0, 999).optionalFieldOf("from", 0).forGetter(f -> f.from),
            Codec.intRange(1, 1000).optionalFieldOf("to", 1000).forGetter(f -> f.to)
    ).apply(i, LoneSiteFilter::new));

    private final int spacing, separation, from, to;

    public LoneSiteFilter(int spacing, int separation, int from, int to) {
        this.spacing = spacing;
        this.separation = Math.min(separation, spacing - 1);
        this.from = from;
        this.to = to;
    }

    /** How many chunks out of all hold one, for the far view's rough count. */
    public double share() { return (to - from) / 1000.0 / (spacing * spacing); }

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        return here(ctx.getLevel().getSeed(), pos.getX() >> 4, pos.getZ() >> 4);
    }

    private boolean here(long seed, int cx, int cz) {
        int gx = Math.floorDiv(cx, spacing), gz = Math.floorDiv(cz, spacing);
        long h = seed ^ gx * 0x9E3779B97F4A7C15L ^ gz * 0xC2B2AE3D27D4EB4FL ^ spacing * 0x165667B19E3779F9L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        int room = spacing - separation;
        if (cx != gx * spacing + (int) ((h & 0xFFFF) % room) || cz != gz * spacing + (int) ((h >>> 16 & 0xFFFF) % room)) return false;
        int number = (int) ((h >>> 32 & 0xFFFFFF) % 1000);
        return number >= from && number < to;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModFeatures.LONE_SITE.get();
    }
}
