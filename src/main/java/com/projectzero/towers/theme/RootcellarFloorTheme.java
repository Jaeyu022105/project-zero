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
 * Floor 1 theme: The Rootcellar — overgrown, dim dark-slate cellar pierced by heavy roots and hanging vines.
 * TODO(claude-art): restyle Rootcellar palette, tangled root pillars, and dim moss/lantern accents.
 */
public final class RootcellarFloorTheme implements TowerFloorTheme {
    public static final String ID = "rootcellar";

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

        // Damp slate & rooted dirt floor patches with sparse mossy stone.
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq > r * r) continue;
                int h = Math.floorMod(TowerFloorTheme.hash(dx, fy, dz, seed), 100);
                BlockState floorBlock;
                if (distSq < 16) {
                    floorBlock = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                } else if (h < 22) {
                    floorBlock = Blocks.ROOTED_DIRT.defaultBlockState();
                } else if (h < 38) {
                    floorBlock = Blocks.MOSS_BLOCK.defaultBlockState();
                } else if (h < 54) {
                    floorBlock = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                } else {
                    floorBlock = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                }
                TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, cz + dz), clip, floorBlock);

                // Hanging roots and occasional dim spore glow from ceiling.
                if (distSq > 25 && distSq < (r - 2) * (r - 2)) {
                    if (h < 12) {
                        int len = 1 + Math.floorMod(h, 3);
                        for (int k = 0; k < len; k++) {
                            TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + clearHeight - k, cz + dz),
                                    clip, Blocks.HANGING_ROOTS.defaultBlockState());
                        }
                    } else if (h == 99) {
                        TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + clearHeight, cz + dz),
                                clip, Blocks.SHROOMLIGHT.defaultBlockState());
                    }
                }
            }
        }

        // Four knotted root pillars flanking the arena (keep center and doorways wide open).
        int pOff = Math.max(7, r / 2);
        int[][] pillars = {{pOff, pOff}, {-pOff, pOff}, {pOff, -pOff}, {-pOff, -pOff}};
        for (int[] p : pillars) {
            int px = cx + p[0];
            int pz = cz + p[1];
            for (int dy = 1; dy <= clearHeight; dy++) {
                BlockState st = (dy % 3 == 0)
                        ? ModNature.THORNWOOD_LOG.get().defaultBlockState()
                        : Blocks.MANGROVE_ROOTS.defaultBlockState();
                TowerFloorTheme.set(level, new BlockPos(px, fy + dy, pz), clip, st);
                if (dy <= 2 || dy >= clearHeight - 1) {
                    TowerFloorTheme.set(level, new BlockPos(px + 1, fy + dy, pz), clip, Blocks.MOSS_BLOCK.defaultBlockState());
                    TowerFloorTheme.set(level, new BlockPos(px, fy + dy, pz + 1), clip, Blocks.MOSS_BLOCK.defaultBlockState());
                }
            }
            // Dim soul lantern tucked near each pillar base.
            TowerFloorTheme.set(level, new BlockPos(px - Integer.signum(p[0]), fy + 3, pz), clip,
                    Blocks.SOUL_LANTERN.defaultBlockState());
        }
    }
}
