package com.projectzero.association;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/** Picks dry ground some way off from what the world generator says, without loading or making a chunk. */
public final class FarGround {
    private FarGround() {}

    private static final int TRIES = 16;

    /** A dry spot between {@code min} and {@code max} blocks from here, or null when it is water all round. */
    public static @Nullable BlockPos pick(ServerLevel level, BlockPos from, int min, int max, RandomSource rnd) {
        var gen = level.getChunkSource().getGenerator();
        var state = level.getChunkSource().randomState();
        double start = rnd.nextDouble() * Math.PI * 2;
        for (int i = 0; i < TRIES; i++) {
            // golden angle: each try looks somewhere new
            double a = start + i * 2.39996;
            double d = min + rnd.nextDouble() * Math.max(1, max - min);
            int x = from.getX() + (int) Math.round(Math.cos(a) * d), z = from.getZ() + (int) Math.round(Math.sin(a) * d);
            if (!level.getWorldBorder().isWithinBounds(x, z)) continue;
            int top = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, state);
            int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
            if (top == floor && Math.abs(top - from.getY()) <= 40) return new BlockPos(x, top, z);
        }
        return null;
    }
}
