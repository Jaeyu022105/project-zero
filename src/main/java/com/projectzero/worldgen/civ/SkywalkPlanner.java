package com.projectzero.worldgen.civ;

import com.projectzero.city.FacingPropBlock;
import com.projectzero.city.PromenadeLampPostBlock;
import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.worldgen.civ.building.BuildingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Deterministic high-ridge boardwalk for second-continent modern Tier 3–4 cities (§34f, §36b).
 *
 * <p>Routes 60–160 blocks from the built-area edge (a street or footpath, never the square) up along the
 * highest clear ridge (at least 12 blocks above the square, inside {@code plannedRadius + 40}), ending in
 * a 7×7 lookout with railings and two seats facing the square. Avoids every lot, airport, station, rail
 * corridor, street and water column. All choices derive from {@link SettlementPlan}, so chunk boundaries
 * agree identically.
 */
public final class SkywalkPlanner {
    private SkywalkPlanner() {}

    private static final int MIN_LENGTH = 60;
    private static final int MAX_LENGTH = 160;
    private static final int MIN_RIDGE_RISE = 12;
    private static final int RIDGE_EXTRA_RADIUS = 40;
    private static final int LOOKOUT_HALF = 3; // 7x7 lookout deck
    private static final int MAX_ASTAR_NODES = 60_000;
    private static final int RAIL_CORRIDOR_HALF_W = 8;
    private static final int RAIL_CORRIDOR_EXTEND = 220;

    private static final Map<SettlementPlan, Optional<Walk>> CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    private record Step(int x, int z, int deckHalfY, int groundY) {}

    private record LampSpot(int x, int z, int deckY) {}

    private record Walk(
            List<Step> steps,
            BlockPos startStreet,
            int lookoutX,
            int lookoutY,
            int lookoutZ,
            Direction entryDir,
            Map<Long, Integer> deckHalfMap,
            Map<Long, Integer> curbYMap,
            Set<Long> railPosSet,
            Set<Long> postColumns,
            List<LampSpot> lamps,
            Set<Long> entrance,
            BoundingBox bounds
    ) {}

    /** Places only positions inside {@code clip}; every route choice comes from the saved city plan. */
    public static void place(LevelAccessor level, SettlementPlan plan, @Nullable BoundingBox clip) {
        if (plan.tier < 3 || !plan.modern) return;
        Walk walk = getWalk(plan);
        if (walk == null) return;
        int flags = clip == null ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        BlockState planks = ModStreetscape.BOARDWALK_PLANKS.get().defaultBlockState();
        BlockState slabBottom = ModStreetscape.BOARDWALK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState railBase = ModStreetscape.BOARDWALK_RAILING.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Place the 3-wide deck (with 3x3 corner fills) and 7x7 lookout deck.
        for (var e : walk.deckHalfMap().entrySet()) {
            int x = colX(e.getKey()), z = colZ(e.getKey());
            if (!inClipXZ(clip, x, z)) continue;
            int half = e.getValue();
            int deckY = Math.floorDiv(half, 2);
            set(level, clip, x, deckY, z, planks, flags);
            boolean hasSlab = (half & 1) == 1;
            if (hasSlab) {
                set(level, clip, x, deckY + 1, z, slabBottom, flags);
            }
            int clearFrom = hasSlab ? deckY + 2 : deckY + 1;
            for (int y = clearFrom; y <= clearFrom + 4; y++) {
                set(level, clip, x, y, z, air, flags);
            }
        }

        // 1b. The plan's street height is sampled, the real one follows the ground, so they can differ by a block.
        //     Raise whichever side is lower by a slab where the street meets the first step.
        for (long key : walk.entrance()) {
            int x = colX(key), z = colZ(key);
            if (!inClipXZ(clip, x, z)) continue;
            int deck = walk.steps().get(0).deckHalfY() + 2; // standing height in half blocks
            int streetY = SettlementTerrainBuilder.findNaturalGroundY(level, x, z, walk.startStreet().getY());
            boolean slabbed = level.getBlockState(new BlockPos(x, streetY + 1, z)).getBlock() instanceof SlabBlock;
            int street = streetY * 2 + 2 + (slabbed ? 1 : 0);
            for (int up = street; up < deck - 1; up++) {
                int y = Math.floorDiv(up, 2);
                BlockState step = (up & 1) == 0
                        ? ModCity.PAVING_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)
                        : ModCity.PAVING_SLABS.get().defaultBlockState();
                set(level, clip, x, y, z, step, flags);
            }
        }

        // 2. Place solid curb planks under every railing column and hand-wired railings on top.
        for (var e : walk.curbYMap().entrySet()) {
            int x = colX(e.getKey()), z = colZ(e.getKey());
            if (!inClipXZ(clip, x, z)) continue;
            int deckY = e.getValue();
            set(level, clip, x, deckY, z, planks, flags);
            int railY = deckY + 1;
            BlockPos rp = new BlockPos(x, railY, z);
            if (walk.railPosSet().contains(rp.asLong())) {
                BlockState rail = railBase;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (walk.railPosSet().contains(rp.relative(d).asLong())) {
                        rail = rail.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), true);
                    }
                }
                set(level, clip, x, railY, z, rail, flags);
                for (int y = railY + 1; y <= railY + 3; y++) {
                    set(level, clip, x, y, z, air, flags);
                }
            }
        }

        // 3. Support posts on BOTH sides every 4 blocks and at the 4 lookout corners.
        BlockState log = Blocks.DARK_OAK_LOG.defaultBlockState();
        for (long col : walk.postColumns()) {
            int x = colX(col), z = colZ(col);
            if (!inClipXZ(clip, x, z)) continue;
            Integer curbY = walk.curbYMap().get(col);
            Integer deckHalf = walk.deckHalfMap().get(col);
            int topY = curbY != null ? curbY - 1 : (deckHalf != null ? Math.floorDiv(deckHalf, 2) - 1 : walk.lookoutY() - 1);
            int minY = Math.max(level.getMinBuildHeight() + 1, plan.heightAt(x, z) - 6);
            for (int y = topY; y >= minY; y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (inside(clip, p)) {
                    BlockState cur = level.getBlockState(p);
                    if (y < topY - 1 && !cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                    level.setBlock(p, log, flags);
                }
            }
        }

        // 4. Lamps every 12 blocks standing on timber brackets BESIDE the walking line (never in it).
        for (LampSpot ls : walk.lamps()) {
            if (!inClipXZ(clip, ls.x(), ls.z())) continue;
            set(level, clip, ls.x(), ls.deckY(), ls.z(), planks, flags);
            int minY = Math.max(level.getMinBuildHeight() + 1, plan.heightAt(ls.x(), ls.z()) - 6);
            for (int y = ls.deckY() - 1; y >= minY; y--) {
                BlockPos p = new BlockPos(ls.x(), y, ls.z());
                if (inside(clip, p)) {
                    BlockState cur = level.getBlockState(p);
                    if (y < ls.deckY() - 2 && !cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                    level.setBlock(p, log, flags);
                }
            }
            lamp(level, clip, ls.x(), ls.deckY() + 1, ls.z(), flags);
        }

        // 5. Two lookout seats facing the square (leaving the 3-wide entrance unobstructed).
        int lx = walk.lookoutX(), ly = walk.lookoutY(), lz = walk.lookoutZ();
        Direction towardSquare = facingToward(lx, lz, plan.squareCenter.getX(), plan.squareCenter.getZ());
        Direction perp = walk.entryDir().getClockWise();
        BlockState seat = ModStreetscape.CAFE_CHAIR.get().defaultBlockState()
                .setValue(FacingPropBlock.FACING, towardSquare);
        int backX = lx + walk.entryDir().getStepX();
        int backZ = lz + walk.entryDir().getStepZ();
        for (int s : new int[]{-1, 1}) {
            int sx = backX + perp.getStepX() * s;
            int sz = backZ + perp.getStepZ() * s;
            set(level, clip, sx, ly + 1, sz, seat, flags);
        }
    }

    /** World bounding box of the skywalk (including posts and lamps), or null if this city has none. */
    public static @Nullable BoundingBox bounds(SettlementPlan plan) {
        if (plan.tier < 3 || !plan.modern) return null;
        Walk w = getWalk(plan);
        return w == null ? null : w.bounds();
    }

    /** True if {@code (wx, wz)} sits on or within 2 blocks of the skywalk (used by tree cleanup). */
    public static boolean isProtected(SettlementPlan plan, int wx, int wz) {
        if (plan.tier < 3 || !plan.modern) return false;
        Walk w = getWalk(plan);
        if (w == null) return false;
        BoundingBox b = w.bounds();
        if (wx < b.minX() - 2 || wx > b.maxX() + 2 || wz < b.minZ() - 2 || wz > b.maxZ() + 2) return false;
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                long k = colKey(wx + dx, wz + dz);
                if (w.deckHalfMap().containsKey(k) || w.curbYMap().containsKey(k)) return true;
            }
        }
        return false;
    }

    /** True if {@code (wx, wz)} holds a skywalk dark-oak support post (preserved during post-gen tree cleanup). */
    public static boolean isPostColumn(SettlementPlan plan, int wx, int wz) {
        if (plan.tier < 3 || !plan.modern) return false;
        Walk w = getWalk(plan);
        if (w == null) return false;
        long k = colKey(wx, wz);
        if (w.postColumns().contains(k)) return true;
        for (LampSpot ls : w.lamps()) {
            if (ls.x() == wx && ls.z() == wz) return true;
        }
        return false;
    }

    /** Street/footpath start column connecting the skywalk to the city (for offline walk verification). */
    public static @Nullable BlockPos startStreetPos(SettlementPlan plan) {
        Walk w = (plan.tier >= 3 && plan.modern) ? getWalk(plan) : null;
        return w == null ? null : w.startStreet();
    }

    /** Centre of the 7×7 lookout deck (for offline walk verification). */
    public static @Nullable BlockPos lookoutCenter(SettlementPlan plan) {
        Walk w = (plan.tier >= 3 && plan.modern) ? getWalk(plan) : null;
        return w == null ? null : new BlockPos(w.lookoutX(), w.lookoutY(), w.lookoutZ());
    }

    /** Length of the planned skywalk in steps, or 0 if none exists. */
    public static int lengthOf(SettlementPlan plan) {
        Walk w = (plan.tier >= 3 && plan.modern) ? getWalk(plan) : null;
        return w == null ? 0 : w.steps().size();
    }

    private static @Nullable Walk getWalk(SettlementPlan plan) {
        Optional<Walk> cached = CACHE.get(plan);
        if (cached != null) return cached.orElse(null);
        Walk built = choose(plan);
        CACHE.put(plan, Optional.ofNullable(built));
        return built;
    }

    private static @Nullable Walk choose(SettlementPlan plan) {
        int sx = plan.squareCenter.getX(), sz = plan.squareCenter.getZ(), sy = plan.squareCenter.getY();
        int maxR = plan.plannedRadius + RIDGE_EXTRA_RADIUS;

        // Precompute a compact obstacle mask covering the full search radius.
        int minX = sx - maxR - 8, maxX = sx + maxR + 8;
        int minZ = sz - maxR - 8, maxZ = sz + maxR + 8;
        int gw = maxX - minX + 1, gh = maxZ - minZ + 1;
        boolean[] lotBlocked = new boolean[gw * gh];
        boolean[] streetOrWater = new boolean[gw * gh];

        // Mark all building lots (+1 margin; covers airport, stations, houses, park).
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            BlockPos a = lot.toWorld(0, 0, 0), b = lot.toWorld(lot.width() - 1, 0, lot.depth() - 1);
            int lx0 = Math.min(a.getX(), b.getX()) - 2, lx1 = Math.max(a.getX(), b.getX()) + 2;
            int lz0 = Math.min(a.getZ(), b.getZ()) - 2, lz1 = Math.max(a.getZ(), b.getZ()) + 2;
            markRect(lotBlocked, minX, minZ, gw, gh, lx0, lz0, lx1, lz1);

            // Mark rail corridors extending both ends of every station/halt lot.
            if (lot.type() == BuildingType.TRAIN_STATION || lot.type() == BuildingType.TRAIN_HALT) {
                boolean alongX = lot.facing().getAxis() == Direction.Axis.Z;
                if (alongX) {
                    markRect(lotBlocked, minX, minZ, gw, gh,
                            lot.centerX() - RAIL_CORRIDOR_EXTEND, lot.centerZ() - RAIL_CORRIDOR_HALF_W,
                            lot.centerX() + RAIL_CORRIDOR_EXTEND, lot.centerZ() + RAIL_CORRIDOR_HALF_W);
                } else {
                    markRect(lotBlocked, minX, minZ, gw, gh,
                            lot.centerX() - RAIL_CORRIDOR_HALF_W, lot.centerZ() - RAIL_CORRIDOR_EXTEND,
                            lot.centerX() + RAIL_CORRIDOR_HALF_W, lot.centerZ() + RAIL_CORRIDOR_EXTEND);
                }
            }
        }

        // Mark planned streets, squares, walls, bridges, quays, terrace walls, footpaths and water.
        for (int z = minZ; z <= maxZ; z++) {
            int row = (z - minZ) * gw;
            for (int x = minX; x <= maxX; x++) {
                if (plan.isWaterAt(x, z)) { streetOrWater[row + (x - minX)] = true; continue; }
                byte t = plan.tileAt(x, z);
                if (t != SettlementPlan.TILE_NONE && t != SettlementPlan.TILE_FARM
                        && t != SettlementPlan.TILE_ORCHARD && t != SettlementPlan.TILE_PEN) {
                    streetOrWater[row + (x - minX)] = true;
                }
            }
        }

        // 1. Gather highest ridge candidates (>= sy + 12) within plannedRadius + 40 with clear sightline to square.
        record Peak(int x, int z, int y, double score) {}
        List<Peak> peaks = new ArrayList<>();
        for (int gz = 0; gz < plan.gridSize; gz++) {
            for (int gx = 0; gx < plan.gridSize; gx++) {
                int wx = plan.gridOriginX + gx * plan.gridStep;
                int wz = plan.gridOriginZ + gz * plan.gridStep;
                double dist = Math.hypot(wx - sx, wz - sz);
                if (dist < 48 || dist > maxR - 6) continue;
                int y = plan.sampledHeights[gz * plan.gridSize + gx];
                if (y < sy + MIN_RIDGE_RISE) continue;
                if (!rectClear(lotBlocked, streetOrWater, minX, minZ, gw, gh, wx - 5, wz - 5, wx + 5, wz + 5)) continue;
                if (plan.isWaterAt(wx, wz)) continue;
                double losPenalty = sightlinePenalty(plan, wx, y + 3, wz, sx, sy + 2, sz);
                peaks.add(new Peak(wx, wz, y, y - losPenalty));
            }
        }
        if (peaks.isEmpty()) {
            com.projectzero.ProjectZero.LOGGER.info("Skywalk skipped: 0 peaks >= {} (sy={}, maxR={}, grid=[{},{}..{},{}])",
                    sy + MIN_RIDGE_RISE, sy, maxR, plan.gridOriginX, plan.gridOriginZ,
                    plan.gridOriginX + (plan.gridSize - 1) * plan.gridStep, plan.gridOriginZ + (plan.gridSize - 1) * plan.gridStep);
            return null;
        }
        peaks.sort(Comparator.comparingDouble(Peak::score).reversed());

        // Keep up to 6 spatially distinct ridge peaks.
        List<Peak> chosenPeaks = new ArrayList<>();
        for (Peak p : peaks) {
            boolean near = false;
            for (Peak q : chosenPeaks) {
                if (Math.hypot(p.x() - q.x(), p.z() - q.z()) < 18) { near = true; break; }
            }
            if (!near) chosenPeaks.add(p);
            if (chosenPeaks.size() >= 6) break;
        }

        // 2. Gather built-area edge start points on streets or footpaths (NEVER square / craft square).
        record Start(int sx, int sz, int ex, int ez, Direction outDir, int streetY) {}
        List<Start> allStarts = new ArrayList<>();
        int minStartR = Math.max(36, SettlementPlan.crystalSettingRadius(plan.tier) + 28);
        for (int z = plan.mapOriginZ + 4; z < plan.mapOriginZ + plan.mapSize - 4; z += 2) {
            for (int x = plan.mapOriginX + 4; x < plan.mapOriginX + plan.mapSize - 4; x += 2) {
                byte t = plan.tileAt(x, z);
                if (!isStartTile(t)) continue;
                double distSq = Math.hypot(x - sx, z - sz);
                if (distSq < minStartR) continue;
                if (inRange(minX, minZ, gw, gh, x, z) && lotBlocked[(z - minZ) * gw + (x - minX)]) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int ex = x + d.getStepX(), ez = z + d.getStepZ();
                    if (plan.tileAt(ex, ez) != SettlementPlan.TILE_NONE) continue;
                    // Ensure the exit point itself is free of lots and water, and 3 blocks out is fully open.
                    if (!inRange(minX, minZ, gw, gh, ex, ez)) continue;
                    if (lotBlocked[(ez - minZ) * gw + (ex - minX)] || plan.isWaterAt(ex, ez)) continue;
                    int cx = x + d.getStepX() * 4, cz = z + d.getStepZ() * 4;
                    if (!rectClear(lotBlocked, streetOrWater, minX, minZ, gw, gh, cx - 2, cz - 2, cx + 2, cz + 2)) continue;
                    int sy0 = plan.heightAt(x, z);
                    allStarts.add(new Start(x, z, ex, ez, d, sy0));
                }
            }
        }
        if (allStarts.isEmpty()) {
            com.projectzero.ProjectZero.LOGGER.info("Skywalk skipped: {} peaks (best={}) but 0 valid starts",
                    chosenPeaks.size(), chosenPeaks.get(0).y());
            return null;
        }

        // 3. Try (peak, start) pairs with cardinal A*, preferring starts right near the ridge edge (60..150 away).
        int fDist = 0, fAstar = 0, fLen = 0, fLookout = 0, fProf = 0, fLastLen = 0;
        for (Peak peak : chosenPeaks) {
            List<Start> ranked = new ArrayList<>(allStarts);
            ranked.sort(Comparator.comparingDouble(st -> {
                double d = Math.hypot(peak.x() - st.ex(), peak.z() - st.ez());
                // Strongly prefer distances inside [55, 130] so the 60..160 boardwalk runs cleanly along the ridge.
                if (d < 52) return 200.0 + (52 - d) * 3.0;
                if (d > 140) return 200.0 + (d - 140) * 3.0;
                return d;
            }));

            int tried = 0;
            for (Start start : ranked) {
                if (tried++ >= 10) break;
                double direct = Math.hypot(peak.x() - start.ex(), peak.z() - start.ez());
                if (direct < 24 || direct > MAX_LENGTH) { fDist++; continue; }

                // Approach the lookout from the cardinal side facing the start point.
                Direction entryDir = facingToward(start.ex(), start.ez(), peak.x(), peak.z());
                int goalX = peak.x() - entryDir.getStepX() * (LOOKOUT_HALF + 1);
                int goalZ = peak.z() - entryDir.getStepZ() * (LOOKOUT_HALF + 1);

                List<int[]> path = astar(plan, lotBlocked, streetOrWater, minX, minZ, gw, gh,
                        start.ex(), start.ez(), start.sx(), start.sz(), goalX, goalZ, peak.y());
                if (path == null) { fAstar++; continue; }
                int len = path.size();
                if (len < MIN_LENGTH || len > MAX_LENGTH) { fLen++; fLastLen = len; continue; }

                // Confirm last step enters the lookout cleanly from entryDir (straight last 2 steps if possible).
                int[] last = path.get(len - 1);
                int[] prev = path.get(len - 2);
                Direction actualEntry = directionOf(prev[0], prev[1], last[0], last[1]);
                int lookoutX = last[0] + actualEntry.getStepX() * (LOOKOUT_HALF + 1);
                int lookoutZ = last[1] + actualEntry.getStepZ() * (LOOKOUT_HALF + 1);

                // Validate lookout footprint is clear of lots/streets/water and high enough above square.
                if (!rectClear(lotBlocked, streetOrWater, minX, minZ, gw, gh,
                        lookoutX - LOOKOUT_HALF - 2, lookoutZ - LOOKOUT_HALF - 2,
                        lookoutX + LOOKOUT_HALF + 2, lookoutZ + LOOKOUT_HALF + 2)) { fLookout++; continue; }
                // The walk may only touch the lookout at its own entrance; a route that winds past the deck would
                // cut a step into its railing side.
                boolean winds = false;
                for (int i = 0; i < len - 3 && !winds; i++) {
                    winds = Math.abs(path.get(i)[0] - lookoutX) <= LOOKOUT_HALF + 3
                            && Math.abs(path.get(i)[1] - lookoutZ) <= LOOKOUT_HALF + 3;
                }
                if (winds) { fLookout++; continue; }
                int lMinG = Integer.MAX_VALUE, lMaxG = Integer.MIN_VALUE;
                for (int dz = -LOOKOUT_HALF; dz <= LOOKOUT_HALF; dz++) {
                    for (int dx = -LOOKOUT_HALF; dx <= LOOKOUT_HALF; dx++) {
                        int h = plan.heightAt(lookoutX + dx, lookoutZ + dz);
                        lMinG = Math.min(lMinG, h);
                        lMaxG = Math.max(lMaxG, h);
                    }
                }
                int lookoutY = Math.max(lMinG + 2, lMaxG + 1);
                if (lookoutY > lMinG + 5) { fLookout++; continue; }
                if (lookoutY < sy + MIN_RIDGE_RISE) { fLookout++; continue; }

                // Solve feasible half-block elevation profile (1..5 blocks above ground, <= 0.5 step per block).
                int[] halfs = solveDeckProfile(plan, path, start.streetY(), lookoutY);
                if (halfs == null) { fProf++; continue; }

                return buildWalk(plan, path, halfs, new BlockPos(start.sx(), start.streetY(), start.sz()),
                        lookoutX, lookoutY, lookoutZ, actualEntry);
            }
        }
        com.projectzero.ProjectZero.LOGGER.info("Skywalk skipped: peaks={} (best=({},{},{})), starts={}, fDist={}, fAstar={}, fLen={} (last={}), fLookout={}, fProf={}",
                chosenPeaks.size(), chosenPeaks.get(0).x(), chosenPeaks.get(0).y(), chosenPeaks.get(0).z(),
                allStarts.size(), fDist, fAstar, fLen, fLastLen, fLookout, fProf);
        return null;
    }

    private static boolean isStartTile(byte t) {
        return t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE
                || t == SettlementPlan.TILE_STAIR_LANE || t == SettlementPlan.TILE_FOOTPATH
                || t == SettlementPlan.TILE_APPROACH_ROAD;
    }

    private static double sightlinePenalty(SettlementPlan plan, int x0, int y0, int z0, int x1, int y1, int z1) {
        int steps = Math.max(1, (int) Math.hypot(x1 - x0, z1 - z0) / 6);
        double pen = 0.0;
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            int wx = (int) Math.round(x0 + (x1 - x0) * t);
            int wz = (int) Math.round(z0 + (z1 - z0) * t);
            double lineY = y0 + (y1 - y0) * t;
            int h = plan.heightAt(wx, wz);
            if (h > lineY + 1) pen += (h - lineY) * 1.5;
        }
        return pen;
    }

    private static @Nullable List<int[]> astar(
            SettlementPlan plan, boolean[] lotBlocked, boolean[] streetOrWater,
            int minX, int minZ, int gw, int gh,
            int startX, int startZ, int streetX, int streetZ,
            int goalX, int goalZ, int peakY
    ) {
        int startIdx = (startZ - minZ) * gw + (startX - minX);
        int goalIdx = (goalZ - minZ) * gw + (goalX - minX);
        if (!inRange(minX, minZ, gw, gh, startX, startZ) || !inRange(minX, minZ, gw, gh, goalX, goalZ)) return null;

        Map<Integer, Double> gScore = new HashMap<>();
        Map<Integer, Integer> cameFrom = new HashMap<>();
        gScore.put(startIdx, 0.0);
        PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[1]));
        pq.add(new double[]{startIdx, Math.abs(goalX - startX) + Math.abs(goalZ - startZ)});

        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int visited = 0;
        int found = -1;
        while (!pq.isEmpty() && visited++ < MAX_ASTAR_NODES) {
            double[] cur = pq.poll();
            int u = (int) cur[0];
            if (u == goalIdx) { found = u; break; }
            double gu = gScore.getOrDefault(u, Double.MAX_VALUE);
            int ux = minX + (u % gw), uz = minZ + (u / gw);
            if (gu > MAX_LENGTH * 2.5) continue;
            int uh = plan.heightAt(ux, uz);
            for (int[] d : dirs) {
                int nx = ux + d[0], nz = uz + d[1];
                if (!inRange(minX + 3, minZ + 3, gw - 6, gh - 6, nx, nz)) continue;
                int v = (nz - minZ) * gw + (nx - minX);
                boolean nearStart = Math.abs(nx - streetX) <= 3 && Math.abs(nz - streetZ) <= 3;
                if (!clearForDeck(lotBlocked, streetOrWater, minX, minZ, gw, gh, nx, nz, nearStart)) continue;
                int nh = plan.heightAt(nx, nz);
                int dh = Math.abs(nh - uh);
                if (dh > 2) continue;
                double ridgeCost = Math.max(0, peakY - nh) * 0.12;
                double ng = gu + 1.0 + dh * dh * 2.0 + ridgeCost;
                if (ng < gScore.getOrDefault(v, Double.MAX_VALUE)) {
                    gScore.put(v, ng);
                    cameFrom.put(v, u);
                    double h = Math.abs(goalX - nx) + Math.abs(goalZ - nz);
                    pq.add(new double[]{v, ng + h * 1.05});
                }
            }
        }
        if (found < 0) return null;
        List<int[]> path = new ArrayList<>();
        Integer cur = found;
        while (cur != null) {
            path.add(new int[]{minX + (cur % gw), minZ + (cur / gw)});
            cur = cameFrom.get(cur);
        }
        Collections.reverse(path);
        return path;
    }

    private static boolean clearForDeck(boolean[] lotBlocked, boolean[] streetOrWater,
                                        int minX, int minZ, int gw, int gh, int cx, int cz, boolean allowStreetMargin) {
        int m = 2;
        for (int z = cz - m; z <= cz + m; z++) {
            int row = (z - minZ) * gw;
            for (int x = cx - m; x <= cx + m; x++) {
                int idx = row + (x - minX);
                if (lotBlocked[idx]) return false;
                if (streetOrWater[idx]) {
                    if (!allowStreetMargin || (x == cx && z == cz)) return false;
                }
            }
        }
        return true;
    }

    private static int @Nullable [] solveDeckProfile(SettlementPlan plan, List<int[]> path, int startStreetY, int lookoutY) {
        int n = path.size();
        int[] lo = new int[n], hi = new int[n], g = new int[n];
        for (int i = 0; i < n; i++) {
            int[] p = path.get(i);
            g[i] = plan.heightAt(p[0], p[1]);
            if (i < 4) {
                lo[i] = g[i] * 2;
                hi[i] = g[i] * 2 + 10;
            } else {
                lo[i] = g[i] * 2 + 2;
                hi[i] = g[i] * 2 + 10;
            }
        }
        // The first step lies level with the street, and the last three level with the lookout, so a corner
        // filled in at either end can never stand a whole block above what it joins.
        int startHalf = startStreetY * 2;
        lo[0] = hi[0] = startHalf;
        int endHalf = lookoutY * 2;
        for (int i = n - 3; i < n; i++) lo[i] = hi[i] = endHalf;

        for (int i = 1; i < n; i++) {
            lo[i] = Math.max(lo[i], lo[i - 1] - 1);
            hi[i] = Math.min(hi[i], hi[i - 1] + 1);
            if (lo[i] > hi[i]) return null;
        }
        for (int i = n - 2; i >= 0; i--) {
            lo[i] = Math.max(lo[i], lo[i + 1] - 1);
            hi[i] = Math.min(hi[i], hi[i + 1] + 1);
            if (lo[i] > hi[i]) return null;
        }

        // lo/hi now hold exactly the heights both ends can be reached from, so following the target one half step at
        // a time inside them always arrives.
        int[] out = new int[n];
        out[0] = startHalf;
        for (int i = 1; i < n; i++) {
            int target = Math.max(lo[i], Math.min(hi[i], g[i] * 2 + 4));
            out[i] = Math.max(out[i - 1] - 1, Math.min(out[i - 1] + 1, target));
        }
        return out;
    }

    private static Walk buildWalk(SettlementPlan plan, List<int[]> path, int[] halfs, BlockPos startStreet,
                                  int lookoutX, int lookoutY, int lookoutZ, Direction entryDir) {
        int n = path.size();
        List<Step> steps = new ArrayList<>(n);
        Map<Long, Integer> deckHalfMap = new HashMap<>();
        for (int i = 0; i < n; i++) {
            int[] p = path.get(i);
            int ground = plan.heightAt(p[0], p[1]);
            steps.add(new Step(p[0], p[1], halfs[i], ground));

            Direction d = i < n - 1 ? directionOf(p[0], p[1], path.get(i + 1)[0], path.get(i + 1)[1]) : entryDir;
            Direction perp = d.getClockWise();
            boolean corner = i > 0 && i < n - 1
                    && directionOf(path.get(i - 1)[0], path.get(i - 1)[1], p[0], p[1]) != d;
            if (corner) {
                for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                    if (isStartTile(plan.tileAt(p[0] + dx, p[1] + dz))) continue; // the street keeps its own paving
                    deckHalfMap.putIfAbsent(colKey(p[0] + dx, p[1] + dz), halfs[i]);
                }
            } else {
                for (int s = -1; s <= 1; s++) {
                    deckHalfMap.putIfAbsent(colKey(p[0] + perp.getStepX() * s, p[1] + perp.getStepZ() * s), halfs[i]);
                }
            }
        }

        // Stamp the 7x7 lookout deck.
        for (int dz = -LOOKOUT_HALF; dz <= LOOKOUT_HALF; dz++) {
            for (int dx = -LOOKOUT_HALF; dx <= LOOKOUT_HALF; dx++) {
                deckHalfMap.put(colKey(lookoutX + dx, lookoutZ + dz), lookoutY * 2);
            }
        }

        // 3. Relax deckHalfMap so NO two 4-adjacent deck columns ever differ by more than 1 half-block (0.5)!
        Set<Long> lookoutCols = new HashSet<>();
        for (int dz = -LOOKOUT_HALF; dz <= LOOKOUT_HALF; dz++) {
            for (int dx = -LOOKOUT_HALF; dx <= LOOKOUT_HALF; dx++) {
                lookoutCols.add(colKey(lookoutX + dx, lookoutZ + dz));
            }
        }
        int lookoutHalf = lookoutY * 2;
        for (int iter = 0; iter < 12; iter++) {
            boolean changed = false;
            for (var e : new ArrayList<>(deckHalfMap.entrySet())) {
                long k = e.getKey();
                if (lookoutCols.contains(k)) continue;
                int x = colX(k), z = colZ(k), h = e.getValue();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    Integer nh = deckHalfMap.get(colKey(x + d.getStepX(), z + d.getStepZ()));
                    if (nh == null) continue;
                    if (nh - h > 1) {
                        deckHalfMap.put(k, nh - 1);
                        h = nh - 1;
                        changed = true;
                    }
                }
            }
            if (!changed) break;
        }
        // Keep lookout perimeter within 1 half-block of lookoutHalf.
        for (int dz = -LOOKOUT_HALF; dz <= LOOKOUT_HALF; dz++) {
            for (int dx = -LOOKOUT_HALF; dx <= LOOKOUT_HALF; dx++) {
                deckHalfMap.put(colKey(lookoutX + dx, lookoutZ + dz), lookoutHalf);
            }
        }

        // Build solid curbs + railings around every non-deck 4-neighbor of the deck & lookout, leaving step 0 open to street.
        Map<Long, Integer> curbYMap = new HashMap<>();
        Set<Long> railPosSet = new HashSet<>();
        Direction startDir = directionOf(startStreet.getX(), startStreet.getZ(), path.get(0)[0], path.get(0)[1]);
        Direction startPerp = startDir.getClockWise();
        Set<Long> entranceOpen = new HashSet<>();
        for (int s = -1; s <= 1; s++) {
            entranceOpen.add(colKey(startStreet.getX() + startPerp.getStepX() * s,
                    startStreet.getZ() + startPerp.getStepZ() * s));
        }

        for (var e : deckHalfMap.entrySet()) {
            int x = colX(e.getKey()), z = colZ(e.getKey());
            int deckY = Math.floorDiv(e.getValue(), 2);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ();
                long nk = colKey(nx, nz);
                if (deckHalfMap.containsKey(nk) || entranceOpen.contains(nk) || isStartTile(plan.tileAt(nx, nz))) continue;
                curbYMap.putIfAbsent(nk, deckY);
            }
        }
        for (var e : curbYMap.entrySet()) {
            int x = colX(e.getKey()), z = colZ(e.getKey());
            railPosSet.add(BlockPos.asLong(x, e.getValue() + 1, z));
        }

        // Support posts on BOTH sides every 4 blocks + 4 lookout corners.
        Set<Long> postColumns = new HashSet<>();
        for (int i = 0; i < n; i += 4) {
            int[] p = path.get(i);
            Direction d = i < n - 1 ? directionOf(p[0], p[1], path.get(i + 1)[0], path.get(i + 1)[1]) : entryDir;
            Direction perp = d.getClockWise();
            for (int side : new int[]{-2, 2}) {
                long k = colKey(p[0] + perp.getStepX() * side, p[1] + perp.getStepZ() * side);
                if (curbYMap.containsKey(k)) postColumns.add(k);
            }
        }
        for (int dx : new int[]{-LOOKOUT_HALF, LOOKOUT_HALF}) {
            for (int dz : new int[]{-LOOKOUT_HALF, LOOKOUT_HALF}) {
                postColumns.add(colKey(lookoutX + dx, lookoutZ + dz));
            }
        }

        // Lamps every 12 blocks on outer timber brackets beside the walking line (never inside it).
        List<LampSpot> lamps = new ArrayList<>();
        for (int i = 6; i < n - 3; i += 12) {
            int[] p = path.get(i);
            Direction d = directionOf(p[0], p[1], path.get(i + 1)[0], path.get(i + 1)[1]);
            Direction perp = d.getClockWise();
            int side = ((i / 12) % 2 == 0) ? 3 : -3;
            int lx = p[0] + perp.getStepX() * side, lz = p[1] + perp.getStepZ() * side;
            long lk = colKey(lx, lz);
            if (!deckHalfMap.containsKey(lk) && !curbYMap.containsKey(lk)) {
                lamps.add(new LampSpot(lx, lz, Math.floorDiv(halfs[i], 2)));
            }
        }

        int bMinX = Integer.MAX_VALUE, bMaxX = Integer.MIN_VALUE, bMinZ = Integer.MAX_VALUE, bMaxZ = Integer.MIN_VALUE;
        int bMinY = Integer.MAX_VALUE, bMaxY = Integer.MIN_VALUE;
        for (var e : deckHalfMap.entrySet()) {
            int x = colX(e.getKey()), z = colZ(e.getKey()), y = Math.floorDiv(e.getValue(), 2);
            bMinX = Math.min(bMinX, x - 4); bMaxX = Math.max(bMaxX, x + 4);
            bMinZ = Math.min(bMinZ, z - 4); bMaxZ = Math.max(bMaxZ, z + 4);
            bMinY = Math.min(bMinY, y - 10); bMaxY = Math.max(bMaxY, y + 8);
        }
        BoundingBox bounds = new BoundingBox(bMinX, bMinY, bMinZ, bMaxX, bMaxY, bMaxZ);
        return new Walk(List.copyOf(steps), startStreet, lookoutX, lookoutY, lookoutZ, entryDir,
                Map.copyOf(deckHalfMap), Map.copyOf(curbYMap), Set.copyOf(railPosSet),
                Set.copyOf(postColumns), List.copyOf(lamps), Set.copyOf(entranceOpen), bounds);
    }

    private static void lamp(LevelAccessor level, @Nullable BoundingBox clip, int x, int y, int z, int flags) {
        BlockState post = ModStreetscape.PROMENADE_LAMP_POST.get().defaultBlockState();
        for (int i = 0; i < 4; i++) {
            set(level, clip, x, y + i, z, post.setValue(PromenadeLampPostBlock.BASE, i == 0), flags);
        }
        set(level, clip, x, y + 4, z, ModStreetscape.PROMENADE_LANTERN.get().defaultBlockState(), flags);
    }

    private static void set(LevelAccessor level, @Nullable BoundingBox clip, int x, int y, int z, BlockState state, int flags) {
        if (clip == null || clip.isInside(x, y, z)) {
            level.setBlock(new BlockPos(x, y, z), state, flags);
        }
    }

    private static boolean inside(@Nullable BoundingBox clip, BlockPos pos) {
        return clip == null || clip.isInside(pos);
    }

    private static boolean inClipXZ(@Nullable BoundingBox clip, int x, int z) {
        return clip == null || (x >= clip.minX() && x <= clip.maxX() && z >= clip.minZ() && z <= clip.maxZ());
    }

    private static boolean inRange(int minX, int minZ, int gw, int gh, int x, int z) {
        return x >= minX && x < minX + gw && z >= minZ && z < minZ + gh;
    }

    private static void markRect(boolean[] mask, int minX, int minZ, int gw, int gh, int x0, int z0, int x1, int z1) {
        int ax = Math.max(minX, x0), bx = Math.min(minX + gw - 1, x1);
        int az = Math.max(minZ, z0), bz = Math.min(minZ + gh - 1, z1);
        for (int z = az; z <= bz; z++) {
            int row = (z - minZ) * gw;
            Arrays.fill(mask, row + (ax - minX), row + (bx - minX) + 1, true);
        }
    }

    private static boolean rectClear(boolean[] a, boolean[] b, int minX, int minZ, int gw, int gh, int x0, int z0, int x1, int z1) {
        if (x0 < minX || z0 < minZ || x1 >= minX + gw || z1 >= minZ + gh) return false;
        for (int z = z0; z <= z1; z++) {
            int row = (z - minZ) * gw;
            for (int x = x0; x <= x1; x++) {
                int idx = row + (x - minX);
                if (a[idx] || b[idx]) return false;
            }
        }
        return true;
    }

    private static Direction directionOf(int x0, int z0, int x1, int z1) {
        int dx = x1 - x0, dz = z1 - z0;
        return Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
    }

    private static Direction facingToward(int fx, int fz, int tx, int tz) {
        return directionOf(fx, fz, tx, tz);
    }

    private static long colKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static int colX(long k) {
        return (int) (k >> 32);
    }

    private static int colZ(long k) {
        return (int) k;
    }
}
