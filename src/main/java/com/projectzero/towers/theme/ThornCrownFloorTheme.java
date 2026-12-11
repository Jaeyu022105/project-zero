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
 * Floor 5 theme: The Crown of Thorns — open to the sky, the colossal vine's heart coiled around a central dais.
 * TODO(claude-art): restyle Briarhold's open sky crown, massive thorn battlements, and seed-core dais.
 */
public final class ThornCrownFloorTheme implements TowerFloorTheme {
    public static final String ID = "thorn_crown";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean openSky() {
        return true;
    }

    @Override
    public void decorateFloor(LevelAccessor level, BlockPos floorOrigin, @Nullable BoundingBox clip,
                              TowerFloorDefinition floor, int r, int clearHeight, long seed) {
        int cx = floorOrigin.getX();
        int fy = floorOrigin.getY();
        int cz = floorOrigin.getZ();

        // Sky-lit slate arena crossed by thick radial root veins converging on the central seed dais.
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq > r * r) continue;
                boolean radialRoot = Math.abs(dx) <= 1 || Math.abs(dz) <= 1 || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1;
                BlockState floorBlock;
                if (distSq <= 16) {
                    floorBlock = (distSq <= 4) ? Blocks.MOSS_BLOCK.defaultBlockState() : ModNature.THORNWOOD_LOG.get().defaultBlockState();
                } else if (radialRoot && distSq < (r - 2) * (r - 2)) {
                    floorBlock = ModNature.THORNWOOD_WOOD.get().defaultBlockState();
                } else {
                    int h = Math.floorMod(TowerFloorTheme.hash(dx, fy, dz, seed), 100);
                    floorBlock = h < 20 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState();
                }
                TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, cz + dz), clip, floorBlock);
            }
        }

        // Crown parapet thorns arching inward above the open sky rim (visual signature of the vine's crest).
        for (int i = 0; i < 12; i++) {
            double ang = (Math.PI * 2.0 * i) / 12.0;
            double cos = Math.cos(ang);
            double sin = Math.sin(ang);
            for (int step = 0; step < 5; step++) {
                int tx = cx + (int) Math.round(cos * (r - 1 - step * 0.5));
                int tz = cz + (int) Math.round(sin * (r - 1 - step * 0.5));
                int ty = fy + 5 + step;
                BlockState thorn = (step == 4)
                        ? ModNature.THORNWOOD_THORNS.get().defaultBlockState()
                        : ModNature.THORNWOOD_LOG.get().defaultBlockState();
                TowerFloorTheme.set(level, new BlockPos(tx, ty, tz), clip, thorn);
            }
            // Warm glow lichen / shroomlight buds embedded in the vine ribs.
            if (i % 2 == 0) {
                int lx = cx + (int) Math.round(cos * (r - 2));
                int lz = cz + (int) Math.round(sin * (r - 2));
                TowerFloorTheme.set(level, new BlockPos(lx, fy + 2, lz), clip, Blocks.SHROOMLIGHT.defaultBlockState());
            }
        }
    }
}
