package com.projectzero.towers.theme;

import com.projectzero.registry.ModNature;
import com.projectzero.towers.TowerFloorDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Floor 3 theme: The Barracks of Thorns — torch-lit, cramped dark timber barricades and slate masonry.
 * TODO(claude-art): restyle Barracks weapon racks, iron-banded timber bunkers, and warm braziers.
 */
public final class ThornBarracksFloorTheme implements TowerFloorTheme {
    public static final String ID = "thorn_barracks";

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

        // Dark slate and thornwood-plank garrison floor.
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq > r * r) continue;
                int h = Math.floorMod(TowerFloorTheme.hash(dx, fy, dz, seed), 100);
                BlockState floorBlock;
                if (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) {
                    floorBlock = Blocks.DEEPSLATE_TILES.defaultBlockState();
                } else if (h < 30) {
                    floorBlock = ModNature.THORNWOOD_PLANKS.get().defaultBlockState();
                } else {
                    floorBlock = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                }
                TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, cz + dz), clip, floorBlock);
            }
        }

        // Low cramped barricades & watch posts creating tight lanes without blocking large bosses.
        int bOff = Math.max(7, r / 2);
        int[][] barricades = {{bOff, 4}, {-bOff, 4}, {bOff, -4}, {-bOff, -4}};
        for (int[] b : barricades) {
            int bx = cx + b[0];
            int bz = cz + b[1];
            for (int k = -2; k <= 2; k++) {
                TowerFloorTheme.set(level, new BlockPos(bx, fy + 1, bz + k), clip,
                        ModNature.THORNWOOD_PLANKS.get().defaultBlockState());
                if (Math.abs(k) == 2) {
                    TowerFloorTheme.set(level, new BlockPos(bx, fy + 2, bz + k), clip,
                            ModNature.THORNWOOD_LOG.get().defaultBlockState());
                    TowerFloorTheme.set(level, new BlockPos(bx, fy + 3, bz + k), clip,
                            Blocks.LANTERN.defaultBlockState());
                } else {
                    TowerFloorTheme.set(level, new BlockPos(bx, fy + 2, bz + k), clip,
                            Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }

        // Four iron-brazier campfires lighting the barracks warmly.
        int fOff = 6;
        int[][] braziers = {{fOff, fOff}, {-fOff, fOff}, {fOff, -fOff}, {-fOff, -fOff}};
        for (int[] f : braziers) {
            TowerFloorTheme.set(level, new BlockPos(cx + f[0], fy + 1, cz + f[1]), clip,
                    Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            TowerFloorTheme.set(level, new BlockPos(cx + f[0], fy + 2, cz + f[1]), clip,
                    Blocks.CAMPFIRE.defaultBlockState());
        }
    }
}
