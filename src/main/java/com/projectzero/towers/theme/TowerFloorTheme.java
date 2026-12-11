package com.projectzero.towers.theme;

import com.projectzero.towers.TowerFloorDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * One piece/theme builder per floor tower theme (DESIGN-DOCUMENT.md §21c).
 * Each implementation handles block placement inside a floor's interior using
 * {@link #set(LevelAccessor, BlockPos, BoundingBox, BlockState)} so both chunk-clipped
 * worldgen and live {@code /pz tower build} share the exact same layout.
 *
 * <p>TODO(claude-art): restyle palettes, props, and lighting in each theme class.
 */
public interface TowerFloorTheme {
    /** Theme id referenced by {@code data/projectzero/towers/*.json}. */
    String id();

    /**
     * Dresses the interior of one tower floor (floor surface at {@code floorY = floorOrigin.getY()},
     * playable air space from {@code floorY + 1} to {@code floorY + clearHeight}, within {@code interiorRadius}).
     */
    void decorateFloor(LevelAccessor level, BlockPos floorOrigin, @Nullable BoundingBox clip,
                       TowerFloorDefinition floor, int interiorRadius, int clearHeight, long seed);

    /** Whether this floor is open to the sky (no roof slab above {@code clearHeight}). */
    default boolean openSky() {
        return false;
    }

    /** Chunk-safe block placement helper shared by every theme builder. */
    static void set(LevelAccessor level, BlockPos pos, @Nullable BoundingBox clip, BlockState state) {
        if (clip != null && !clip.isInside(pos)) return;
        level.setBlock(pos, state, 2);
    }

    static int hash(int x, int y, int z, long seed) {
        long h = seed ^ (x * 341873128712L) ^ (z * 132897987541L) ^ (y * 42317861L);
        h ^= (h >>> 27);
        h *= 0x3C79AC492BA7B653L;
        h ^= (h >>> 33);
        return (int) h;
    }
}
