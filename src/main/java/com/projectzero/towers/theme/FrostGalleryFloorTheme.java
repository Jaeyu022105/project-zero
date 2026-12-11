package com.projectzero.towers.theme;

import com.projectzero.towers.TowerFloorDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Floor 4 theme: The Frost Gallery — cold wind through broken tall barred windows, frosted slate, ice spires.
 * TODO(claude-art): restyle Frost Gallery broken gothic windows, frost drapes, and cold lantern sconces.
 */
public final class FrostGalleryFloorTheme implements TowerFloorTheme {
    public static final String ID = "frost_gallery";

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

        // Frosted slate with packed ice drifts and thin snow patches.
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq > r * r) continue;
                int h = Math.floorMod(TowerFloorTheme.hash(dx, fy, dz, seed), 100);
                BlockState floorBlock;
                if (distSq < 18) {
                    floorBlock = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                } else if (h < 28) {
                    floorBlock = Blocks.PACKED_ICE.defaultBlockState();
                } else if (h < 44) {
                    floorBlock = Blocks.SNOW_BLOCK.defaultBlockState();
                } else {
                    floorBlock = Blocks.DEEPSLATE_TILES.defaultBlockState();
                }
                TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, cz + dz), clip, floorBlock);
            }
        }

        // Four narrow wind-slit iron-barred windows on East and West walls (iron bars keep players sealed inside!).
        for (int side : new int[]{-1, 1}) {
            int wx = cx + side * r;
            for (int dz = -4; dz <= 4; dz += 4) {
                for (int dy = 4; dy <= clearHeight - 3; dy++) {
                    // Place iron bars inside the masonry shell so cold wind particles blow in without letting players clip out.
                    TowerFloorTheme.set(level, new BlockPos(wx, fy + dy, cz + dz), clip,
                            Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }

        // Frosted gallery pillars with cold blue ice cores.
        int pOff = Math.max(8, r / 2);
        int[][] pillars = {{pOff, pOff}, {-pOff, pOff}, {pOff, -pOff}, {-pOff, -pOff}};
        for (int[] p : pillars) {
            int px = cx + p[0];
            int pz = cz + p[1];
            for (int dy = 1; dy <= clearHeight; dy++) {
                BlockState st = (dy == 5 || dy == clearHeight - 3)
                        ? Blocks.BLUE_ICE.defaultBlockState()
                        : Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
                TowerFloorTheme.set(level, new BlockPos(px, fy + dy, pz), clip, st);
            }
            TowerFloorTheme.set(level, new BlockPos(px, fy + 2, pz + Integer.signum(p[1]) * -1), clip,
                    Blocks.SOUL_LANTERN.defaultBlockState());
        }
    }
}
