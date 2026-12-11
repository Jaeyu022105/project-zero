package com.projectzero.towers.theme;

import com.projectzero.towers.TowerFloorDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Floor 2 theme: The Flooded Hall — knee-deep water, echoing slate colonnade, mossy plinths.
 * TODO(claude-art): restyle Flooded Hall stone arches, waterlogged brickwork, and fungal light accents.
 */
public final class FloodedHallFloorTheme implements TowerFloorTheme {
    public static final String ID = "flooded_hall";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void decorateFloor(LevelAccessor level, BlockPos floorOrigin, @Nullable BoundingBox clip,
                              TowerFloorDefinition floor, int r, int clearHeight, long seed) {
        int cx = floorOrigin.getX();
        int fy = floorOrigin.getY();
        int cz = floorOrigin.getZ();

        // Recessed basin: knee-deep water across the main arena, raised dry stone walkways near doors and center dais.
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq > r * r) continue;
                int h = Math.floorMod(TowerFloorTheme.hash(dx, fy, dz, seed), 100);
                boolean dryCenter = distSq <= 20;
                boolean doorStrip = Math.abs(dx) <= 3 && Math.abs(dz) >= r - 4;

                BlockState subFloor = h < 35
                        ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                        : Blocks.DEEPSLATE_TILES.defaultBlockState();
                TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, cz + dz), clip, subFloor);

                if (dryCenter || doorStrip) {
                    TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + 1, cz + dz), clip,
                            Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState());
                } else {
                    // Shallow water layer (1 block deep — knee-deep feel with dry stepping slabs).
                    TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + 1, cz + dz), clip,
                            Blocks.WATER.defaultBlockState());
                }
            }
        }

        // Six stone arch columns around the hall carrying sea-lantern glow recessed at height.
        for (int i = 0; i < 6; i++) {
            double ang = (Math.PI * 2.0 * i) / 6.0 + Math.PI / 6.0;
            int px = cx + (int) Math.round(Math.cos(ang) * (r - 5));
            int pz = cz + (int) Math.round(Math.sin(ang) * (r - 5));
            for (int dy = 1; dy <= clearHeight; dy++) {
                BlockState st = (dy == clearHeight - 2)
                        ? Blocks.SEA_LANTERN.defaultBlockState()
                        : (dy % 2 == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                TowerFloorTheme.set(level, new BlockPos(px, fy + dy, pz), clip, st);
            }
            // Dry mossy ring around each column base.
            TowerFloorTheme.set(level, new BlockPos(px + 1, fy + 1, pz), clip, Blocks.MOSS_BLOCK.defaultBlockState());
            TowerFloorTheme.set(level, new BlockPos(px - 1, fy + 1, pz), clip, Blocks.MOSS_BLOCK.defaultBlockState());
        }
    }
}
