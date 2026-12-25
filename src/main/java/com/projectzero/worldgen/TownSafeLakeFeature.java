package com.projectzero.worldgen;

import com.projectzero.worldgen.civ.TownZones;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;

/**
 * Vanilla's lake, except that it never generates inside or touching a town. Vanilla's lava lakes know nothing of our
 * towns, so one could lie open against a house (owner playtest 2026-12-25). Everywhere else the lakes are unchanged.
 */
@SuppressWarnings("deprecation")
public class TownSafeLakeFeature extends LakeFeature {
    /** A lake spans 8 blocks to each side of its origin; the rest keeps its rim off the last yard. */
    private static final int REACH = 12;

    public TownSafeLakeFeature() {
        super(Configuration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Configuration> ctx) {
        if (TownZones.touchesTown(ctx, ctx.origin(), REACH)) return false;
        return super.place(ctx);
    }
}
