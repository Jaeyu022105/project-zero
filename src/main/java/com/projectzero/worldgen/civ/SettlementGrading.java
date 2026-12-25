package com.projectzero.worldgen.civ;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Grades the natural ground around every building lot so the land meets the house instead of the
 * house being punched into the land (DESIGN-DOCUMENT.md §16a).
 *
 * <p>A lot sits at the median height of its corners. Before this pass the uphill side was a vertical
 * cut with a stone "retaining collar" and the downhill side stood on bare stepped stone piers. Now a
 * ring of {@link #RING} blocks around each footprint eases from the floor height at the wall to the
 * natural height at the ring's edge (smoothstep), cutting soil away uphill and banking soil downhill.
 * Roads, the square, farms and every other planned tile are left alone; so are cliffs (more than
 * {@link #MAX_DELTA} blocks off the floor) and water edges.
 */
public final class SettlementGrading {
    private SettlementGrading() {}

    static final int RING = 5;
    static final int MAX_DELTA = 9;

    public static void gradeAroundLots(LevelAccessor level, SettlementPlan plan, @Nullable BoundingBox clip, int flags) {
        int n = plan.lots.size();
        if (n == 0) return;
        int[][] fps = new int[n][];
        int aMinX = Integer.MAX_VALUE, aMinZ = Integer.MAX_VALUE, aMaxX = Integer.MIN_VALUE, aMaxZ = Integer.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            fps[i] = SettlementVegetationGuard.footprint(plan.lots.get(i));
            aMinX = Math.min(aMinX, fps[i][0] - RING);
            aMinZ = Math.min(aMinZ, fps[i][1] - RING);
            aMaxX = Math.max(aMaxX, fps[i][2] + RING);
            aMaxZ = Math.max(aMaxZ, fps[i][3] + RING);
        }
        if (clip != null) {
            aMinX = Math.max(aMinX, clip.minX());
            aMinZ = Math.max(aMinZ, clip.minZ());
            aMaxX = Math.min(aMaxX, clip.maxX());
            aMaxZ = Math.min(aMaxZ, clip.maxZ());
        }
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        for (int wz = aMinZ; wz <= aMaxZ; wz++) {
            for (int wx = aMinX; wx <= aMaxX; wx++) {
                byte tile = plan.tileAt(wx, wz);
                if (tile != SettlementPlan.TILE_NONE && tile != SettlementPlan.TILE_FOOTPATH) continue; // Paths follow the graded ground.

                double best = Double.MAX_VALUE;
                int floorY = 0;
                boolean insideLot = false;
                for (int i = 0; i < n; i++) {
                    int[] r = fps[i];
                    int dx = Math.max(Math.max(r[0] - wx, 0), wx - r[2]);
                    int dz = Math.max(Math.max(r[1] - wz, 0), wz - r[3]);
                    if (dx == 0 && dz == 0) { insideLot = true; break; }
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d < best) { best = d; floorY = plan.lots.get(i).floorY(); }
                }
                if (insideLot || best > RING + 0.5) continue;

                int natY = SettlementTerrainBuilder.findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
                BlockState top = level.getBlockState(m.set(wx, natY, wz));
                if (!SettlementTerrainBuilder.isTerrainGround(top) && !TreeGround.isNaturalGround(top)) continue;
                if (Math.abs(natY - floorY) > MAX_DELTA) continue;
                if (!level.getFluidState(m.set(wx, natY + 1, wz)).isEmpty()) continue;

                double t = Math.max(0.0, Math.min(1.0, (best - 1.0) / RING));
                double s = t * t * (3.0 - 2.0 * t);
                int target = (int) Math.round(floorY + (natY - floorY) * s);
                if (target == natY) continue;

                shape(level, clip, wx, wz, natY, target, top, flags);
            }
        }
    }

    /** Cuts or fills one column of natural ground from {@code natY} to {@code target}, keeping its own cover {@code top}. */
    static void shape(LevelAccessor level, @Nullable BoundingBox clip, int wx, int wz, int natY, int target, BlockState top,
                      int flags) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState surface = surfaceFor(top);
        BlockState body = bodyFor(surface);
        if (natY > target) {
            // Cut: take away soil above the target, plants on top included.
            for (int y = natY + 2; y > target; y--) {
                m.set(wx, y, wz);
                BlockState st = level.getBlockState(m);
                if (st.isAir()) continue;
                if (y > natY ? st.canBeReplaced() && st.getFluidState().isEmpty()
                        : SettlementTerrainBuilder.isTerrainGround(st) || TreeGround.isNaturalGround(st)) {
                    set(level, clip, m, Blocks.AIR.defaultBlockState(), flags);
                } else if (y <= natY) {
                    target = Integer.MIN_VALUE; // Something built or odd is in the way: leave it.
                    break;
                }
            }
            if (target != Integer.MIN_VALUE) set(level, clip, m.set(wx, target, wz), surface, flags);
        } else {
            // Fill: bank soil up toward the floor so the foundation sits in the ground.
            if (top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.PODZOL) || top.is(Blocks.MYCELIUM) || top.is(Blocks.MOSS_BLOCK)) {
                set(level, clip, m.set(wx, natY, wz), body, flags);
            }
            for (int y = natY + 1; y <= target; y++) {
                m.set(wx, y, wz);
                BlockState st = level.getBlockState(m);
                if (!st.canBeReplaced() || !st.getFluidState().isEmpty()) break;
                set(level, clip, m, y == target ? surface : body, flags);
            }
        }
    }

    private static BlockState surfaceFor(BlockState top) {
        if (top.is(Blocks.SAND) || top.is(Blocks.RED_SAND) || top.is(Blocks.PODZOL) || top.is(Blocks.MOSS_BLOCK)
                || top.is(Blocks.COARSE_DIRT) || top.is(Blocks.MYCELIUM) || top.is(Blocks.MUD) || top.is(Blocks.GRAVEL)) {
            return top.getBlock().defaultBlockState();
        }
        if (top.is(Blocks.STONE) || top.is(Blocks.ANDESITE)) return top.getBlock().defaultBlockState();
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }

    private static BlockState bodyFor(BlockState surface) {
        if (surface.is(Blocks.SAND) || surface.is(Blocks.RED_SAND) || surface.is(Blocks.GRAVEL)) {
            return surface.getBlock().defaultBlockState();
        }
        if (surface.is(Blocks.STONE) || surface.is(Blocks.ANDESITE)) return surface.getBlock().defaultBlockState();
        return Blocks.DIRT.defaultBlockState();
    }

    private static void set(LevelAccessor level, @Nullable BoundingBox clip, BlockPos p, BlockState st, int flags) {
        if (clip != null && !clip.isInside(p)) return;
        level.setBlock(p, st, flags);
    }
}
