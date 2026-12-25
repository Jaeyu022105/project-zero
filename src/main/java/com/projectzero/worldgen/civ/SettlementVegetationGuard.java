package com.projectzero.worldgen.civ;

import com.projectzero.transport.StationTemplate;
import com.projectzero.transport.TrainStationLayout;
import com.projectzero.worldgen.civ.building.BuildingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Keeps natural trees out of a settlement (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Worldgen places structures in {@code surface_structures}, BEFORE {@code vegetal_decoration}, so
 * vanilla trees grow afterwards: trunks root in gardens and yards and leaves fill the air inside and
 * over houses. A tree from a neighbouring chunk that decorated first can also already stand where a
 * house or road is about to be built; building over it used to cut the trunk and leave the top hanging.
 * Live builds ({@code /pz town build}, the spawn town) land on terrain that already has its trees. This
 * guard removes natural vegetation from the protected area of a planned town: every planned tile
 * (roads, square, farms, edges, footpaths) plus one block, and every building lot with its overhang margin.
 *
 * <p>The town's own trees are known from the plan (orchard grid and planted trees), so a tree counts as
 * natural whenever it has no log on one of those trunk columns, whatever its leaves are. That also takes our
 * own worldgen elder trees (persistent leaves) out of towns. A tree is only ever removed whole: if any
 * part of it is out of reach (an unloaded chunk) it is left for a later pass rather than cut in half.
 */
public final class SettlementVegetationGuard {
    private SettlementVegetationGuard() {}

    private static final int TILE_MARGIN = 1;
    private static final int BELOW_GROUND = 3;
    /** High enough for a giant elder tree's crown (trunk up to 40, leaf clouds above it). */
    private static final int ABOVE_GROUND = 64;
    private static final int MAX_TREE_LOGS = 6000;
    private static final int MAX_CANOPY = 16000;
    private static final int CANOPY_REACH = 8;
    private static final int LEAF_TO_TRUNK = 7;
    /** Blocks above the ground kept free of outside foliage over roads, yards and squares. */
    private static final int HEADROOM = 5;
    /** Blocks above the ground kept free over a building lot (walls, roof, chimney). */
    private static final int LOT_CLEAR_HEIGHT = 36;
    /** Leaves searched when checking that a crown still hangs from a log. */
    private static final int MAX_ATTACH_SEARCH = 900;
    /** Height from which a log cluster outside the buildings is always a natural trunk, never a post. */
    private static final int TALL_TRUNK = 14;
    /** Largest leafless log cluster a live build treats as a stump or fallen log. */
    private static final int MAX_STUMP_LOGS = 80;
    /** Largest huge mushroom (stem + cap blocks) removed as one piece. */
    private static final int MAX_MUSHROOM = 3000;
    /** Blocks beyond the protected area searched for leaves and caps left orphaned by the passes above. */
    private static final int ORPHAN_REACH = 10;

    /** What a clearing pass did. {@code deferred} trees reached an unloaded chunk and were left whole. */
    public record Result(int removed, int deferred) {}

    /** Clears every protected column of {@code plan} inside {@code area} (null = whole town). */
    public static int clearNatural(LevelAccessor level, SettlementPlan plan, @Nullable BoundingBox area,
                                   Predicate<BlockPos> canTouch, int flags) {
        return clear(level, plan, area, canTouch, flags, false).removed();
    }

    /**
     * Clears natural vegetation. {@code beforeBuild} = nothing of the town stands yet (live builds): every column can
     * hold a tree, so whole trees are taken wherever they stand.
     */
    public static Result clear(LevelAccessor level, SettlementPlan plan, @Nullable BoundingBox area,
                               Predicate<BlockPos> canTouch, int flags, boolean beforeBuild) {
        BoundingBox full = plan.fullBounds();
        int minX = area == null ? full.minX() : Math.max(full.minX(), area.minX());
        int maxX = area == null ? full.maxX() : Math.min(full.maxX(), area.maxX());
        int minZ = area == null ? full.minZ() : Math.max(full.minZ(), area.minZ());
        int maxZ = area == null ? full.maxZ() : Math.min(full.maxZ(), area.maxZ());
        if (minX > maxX || minZ > maxZ) return new Result(0, 0);

        List<int[]> frames = new ArrayList<>();
        List<int[]> margins = lotMargins(plan);
        if (!beforeBuild) {
            for (SettlementPlan.BuildingLot lot : plan.lots) frames.add(footprint(lot));
        }
        Ctx ctx = new Ctx(level, plan, frames, canTouch, flags, beforeBuild);

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int levelMin = level.getMinBuildHeight();
        int levelMax = level.getMaxBuildHeight() - 1;

        // Pass 1: whole natural trees with a log in the protected area.
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                if (!isProtected(plan, margins, wx, wz)) continue;
                if (!ctx.walkable(wx, wz)) continue;
                int ground = plan.heightAt(wx, wz);
                int y0 = Math.max(levelMin, ground - BELOW_GROUND);
                int y1 = Math.min(levelMax, ground + ABOVE_GROUND);
                for (int y = y0; y <= y1; y++) {
                    m.set(wx, y, wz);
                    if (!canTouch.test(m)) break;
                    BlockState st = level.getBlockState(m);
                    if (isBambooCulm(st)) {
                        ctx.removed += removeBambooColumn(level, wx, y, wz, levelMin, levelMax, canTouch, flags);
                        continue;
                    }
                    if (st.is(Blocks.MUSHROOM_STEM)) {
                        ctx.removeMushroom(m.immutable());
                        continue;
                    }
                    if (!st.is(BlockTags.LOGS) || ctx.visitedLogs.contains(m.asLong())) continue;
                    ctx.removeTree(m.immutable(), false);
                }
            }
        }

        // Pass 2: foliage over the town from trees rooted outside it. Only what gets in the way goes: leaves inside a
        // building's space or in the headroom over a road, yard or square. A tree that intrudes like that goes whole
        // when it can; otherwise just the intruding blocks are trimmed. A crown that merely overhangs the town edge
        // higher up stays whole, so the forest around a town isn't left bald (owner playtest 2026-12-14). Leaf clumps
        // that connect to no log at all are loose leftovers and go.
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                if (!isProtected(plan, margins, wx, wz)) continue;
                boolean greenery = plan.isTownGreenery(wx, wz);
                boolean inLot = inAny(margins, wx, wz);
                int ground = plan.heightAt(wx, wz);
                int y0 = Math.max(levelMin, ground - BELOW_GROUND);
                int y1 = Math.min(levelMax, ground + ABOVE_GROUND);
                int clearTop = ground + (inLot ? LOT_CLEAR_HEIGHT : HEADROOM);
                for (int y = y0; y <= y1; y++) {
                    m.set(wx, y, wz);
                    if (!canTouch.test(m)) break;
                    BlockState st = level.getBlockState(m);
                    if (!isLooseFoliage(st, greenery) || isIvy(level, m, st, canTouch)) continue;
                    boolean intrudes = y <= clearTop;
                    if (st.getBlock() instanceof LeavesBlock) {
                        if (!intrudes && ctx.attachedToLog(m.immutable())) continue;
                        if (intrudes) {
                            BlockPos trunk = ctx.findTrunk(m.immutable());
                            if (trunk != null && ctx.walkable(trunk.getX(), trunk.getZ())) {
                                int waiting = ctx.deferred;
                                ctx.removeTree(trunk, true);
                                // The tree reaches past what this pass may touch: a later pass takes it whole. Trimming
                                // its crown now would leave a bare trunk that nothing recognises as a tree any more.
                                if (ctx.deferred > waiting) continue;
                                st = level.getBlockState(m);
                                if (!isLooseFoliage(st, greenery)) continue;
                            }
                        }
                    } else if (isMushroomPart(st)) {
                        // A huge mushroom is never trimmed: half a cap or a capless stem is what the owner saw.
                        if (intrudes) ctx.removeMushroom(m.immutable());
                        continue;
                    } else if (!intrudes) {
                        continue; // vines and the like hanging high over the edge belong to the kept crown
                    }
                    level.setBlock(m, Blocks.AIR.defaultBlockState(), flags);
                    ctx.removed++;
                }
            }
        }

        // Pass 3: log pieces left floating (a crown whose trunk was cut before this guard ran, or a stub that lost its
        // leaves to an older cleanup). Built logs always rest on something, so only unsupported clusters go.
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                if (!isProtected(plan, margins, wx, wz)) continue;
                boolean walkable = ctx.walkable(wx, wz);
                int ground = plan.heightAt(wx, wz);
                int y0 = Math.max(levelMin, ground - BELOW_GROUND);
                int y1 = Math.min(levelMax, ground + ABOVE_GROUND);
                for (int y = y0; y <= y1; y++) {
                    m.set(wx, y, wz);
                    if (!canTouch.test(m)) break;
                    BlockState st = level.getBlockState(m);
                    if (!st.is(BlockTags.LOGS)) continue;
                    if (!ctx.visitedHanging.contains(m.asLong()) && ctx.removeHanging(m.immutable())) continue;
                    if (!walkable || ctx.visitedFloating.contains(m.asLong())) continue;
                    ctx.removeFloating(m.immutable());
                }
            }
        }
        // Pass 4: leaves and mushroom caps left hanging with nothing holding them up. Cutting a tree never sends the shape
        // updates leaf decay needs (post-gen flags, worldgen levels), so such leaves would float forever (owner playtest
        // 2026-12-19). Inside the protected area any natural foliage cut off from its log goes; just outside it only
        // non-persistent leaves, which nature would have dropped anyway, so a neighbouring elder tree's clouds are safe.
        int oMinX = area == null ? full.minX() - ORPHAN_REACH : Math.max(full.minX() - ORPHAN_REACH, area.minX());
        int oMaxX = area == null ? full.maxX() + ORPHAN_REACH : Math.min(full.maxX() + ORPHAN_REACH, area.maxX());
        int oMinZ = area == null ? full.minZ() - ORPHAN_REACH : Math.max(full.minZ() - ORPHAN_REACH, area.minZ());
        int oMaxZ = area == null ? full.maxZ() + ORPHAN_REACH : Math.min(full.maxZ() + ORPHAN_REACH, area.maxZ());
        for (int wz = oMinZ; wz <= oMaxZ; wz++) {
            for (int wx = oMinX; wx <= oMaxX; wx++) {
                if (!nearProtected(plan, margins, wx, wz)) continue;
                boolean inside = isProtected(plan, margins, wx, wz);
                boolean greenery = plan.isTownGreenery(wx, wz);
                int ground = plan.heightAt(wx, wz);
                int y0 = Math.max(levelMin, ground - BELOW_GROUND);
                int y1 = Math.min(levelMax, ground + ABOVE_GROUND);
                for (int y = y0; y <= y1; y++) {
                    m.set(wx, y, wz);
                    if (!canTouch.test(m)) break;
                    BlockState st = level.getBlockState(m);
                    if (st.getBlock() instanceof LeavesBlock) {
                        if (greenery) continue;
                        boolean persistent = st.hasProperty(LeavesBlock.PERSISTENT) && st.getValue(LeavesBlock.PERSISTENT);
                        if (persistent && !inside) continue;
                        if (ctx.attachedToLog(m.immutable())) continue;
                        ctx.removeOrphanLeaves(m.immutable(), inside);
                    } else if (isMushroomCap(st)) {
                        ctx.removeCapWithoutStem(m.immutable());
                    }
                }
            }
        }
        return new Result(ctx.removed, ctx.deferred);
    }

    /**
     * Takes the roots that trees outside the site send into it and puts the soil back, so roads and yards laid over it
     * find whole ground. Run after {@link #clear}, before anything of the town stands in {@code area}: later on, a log
     * lying in the soil may be the town's own work.
     */
    public static int clearRoots(LevelAccessor level, SettlementPlan plan, @Nullable BoundingBox area,
                                 Predicate<BlockPos> canTouch, int flags) {
        BoundingBox full = plan.fullBounds();
        int minX = area == null ? full.minX() : Math.max(full.minX(), area.minX());
        int maxX = area == null ? full.maxX() : Math.min(full.maxX(), area.maxX());
        int minZ = area == null ? full.minZ() : Math.max(full.minZ(), area.minZ());
        int maxZ = area == null ? full.maxZ() : Math.min(full.maxZ(), area.maxZ());
        List<int[]> margins = lotMargins(plan);
        List<BlockPos> roots = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                if (!isProtected(plan, margins, wx, wz)) continue;
                int ground = plan.heightAt(wx, wz);
                for (int y = ground - BELOW_GROUND; y <= ground + BELOW_GROUND; y++) {
                    m.set(wx, y, wz);
                    if (canTouch.test(m) && TreeGround.isRoot(level, m, level.getBlockState(m), canTouch)) roots.add(m.immutable());
                }
            }
        }
        for (BlockPos p : roots) level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
        TreeGround.heal(level, roots, canTouch, flags);
        return roots.size();
    }

    /** True within {@link #ORPHAN_REACH} blocks of the protected area (checked coarsely, on a 5-block grid). */
    private static boolean nearProtected(SettlementPlan plan, List<int[]> margins, int wx, int wz) {
        if (isProtected(plan, margins, wx, wz)) return true;
        for (int dz = -ORPHAN_REACH; dz <= ORPHAN_REACH; dz += 5) {
            for (int dx = -ORPHAN_REACH; dx <= ORPHAN_REACH; dx += 5) {
                if (isProtected(plan, margins, wx + dx, wz + dz)) return true;
            }
        }
        return false;
    }

    private static boolean isMushroomPart(BlockState st) {
        return st.is(Blocks.MUSHROOM_STEM) || isMushroomCap(st);
    }

    /** Cap blocks of vanilla huge mushrooms and of our MegaMushroomFeature (violet caps, glowing gills). */
    private static boolean isMushroomCap(BlockState st) {
        return st.is(Blocks.RED_MUSHROOM_BLOCK) || st.is(Blocks.BROWN_MUSHROOM_BLOCK)
                || st.is(com.projectzero.registry.ModNature.VIOLET_CAP.get())
                || st.is(com.projectzero.registry.ModNature.GLOWCAP_GILLS.get());
    }

    /**
     * The ground each lot reshapes: its overhang bounds and the whole grading ring around its walls (plus one block).
     * The ring reaches past the overhang bounds, so a tree standing there used to keep its place while the grading cut
     * the soil from under its trunk, leaving it floating or cut off at the root (owner playtest 2026-12-19).
     */
    public static List<int[]> lotMargins(SettlementPlan plan) {
        List<int[]> margins = new ArrayList<>();
        int reach = SettlementGrading.RING + 2;
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            BoundingBox wb = lot.worldBounds();
            int[] fp = footprint(lot);
            margins.add(new int[]{Math.min(wb.minX(), fp[0] - reach), Math.min(wb.minZ(), fp[1] - reach),
                    Math.max(wb.maxX(), fp[2] + reach), Math.max(wb.maxZ(), fp[3] + reach)});
        }
        return margins;
    }

    /** World-space building rectangle {minX, minZ, maxX, maxZ} of a lot (walls only, no overhang). */
    public static int[] footprint(SettlementPlan.BuildingLot lot) {
        BlockPos a = lot.toWorld(0, 0, 0);
        BlockPos b = lot.toWorld(lot.width() - 1, 0, lot.depth() - 1);
        return new int[]{Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ())};
    }

    private static boolean inAny(List<int[]> rects, int wx, int wz) {
        for (int[] r : rects) {
            if (wx >= r[0] && wx <= r[2] && wz >= r[1] && wz <= r[3]) return true;
        }
        return false;
    }

    static boolean isProtected(SettlementPlan plan, List<int[]> margins, int wx, int wz) {
        for (int dz = -TILE_MARGIN; dz <= TILE_MARGIN; dz++) {
            for (int dx = -TILE_MARGIN; dx <= TILE_MARGIN; dx++) {
                if (plan.tileAt(wx + dx, wz + dz) != SettlementPlan.TILE_NONE) return true;
                if (!plan.stationStreet.isEmpty() && !plan.onTileMap(wx + dx, wz + dz)
                        && plan.stationStreet.containsKey(SettlementPlan.columnKey(wx + dx, wz + dz))) return true;
            }
        }
        for (int[] r : margins) {
            if (wx >= r[0] && wx <= r[2] && wz >= r[1] && wz <= r[3]) return true;
        }
        if (plan.modern && plan.tier >= 3 && SkywalkPlanner.isProtected(plan, wx, wz)) return true;
        return false;
    }

    private static final class Ctx {
        final LevelAccessor level;
        final SettlementPlan plan;
        final List<int[]> frames;
        final Predicate<BlockPos> canTouch;
        final int flags;
        final boolean beforeBuild;
        final Set<Long> visitedLogs = new HashSet<>();
        final Set<Long> visitedFloating = new HashSet<>();
        final Set<Long> visitedHanging = new HashSet<>();
        int removed;
        int deferred;

        Ctx(LevelAccessor level, SettlementPlan plan, List<int[]> frames, Predicate<BlockPos> canTouch, int flags,
            boolean beforeBuild) {
            this.level = level;
            this.plan = plan;
            this.frames = frames;
            this.canTouch = canTouch;
            this.flags = flags;
            this.beforeBuild = beforeBuild;
        }

        /** Columns where a log can belong to a natural tree: never inside walls, palisades or bridges. */
        boolean walkable(int wx, int wz) {
            if (beforeBuild) return true;
            for (int[] r : frames) {
                if (wx >= r[0] && wx <= r[2] && wz >= r[1] && wz <= r[3]) return onStationLawn(wx, wz);
            }
            byte t = plan.tileAt(wx, wz);
            if (plan.modern && plan.tier >= 3 && SkywalkPlanner.isPostColumn(plan, wx, wz)) return false;
            return t != SettlementPlan.TILE_PALISADE && t != SettlementPlan.TILE_BRIDGE && t != SettlementPlan.TILE_PEN
                    && t != SettlementPlan.TILE_STONE_WALL && t != SettlementPlan.TILE_INNER_WALL;
        }

        /** The grass beside a station's track: big enough for wild trees, which lost their leaves but kept their trunks. */
        private boolean onStationLawn(int wx, int wz) {
            return stationLawnY(wx, wz) != Integer.MIN_VALUE;
        }

        /** The height of the station's grass at a column, or {@code Integer.MIN_VALUE} where it has none. */
        private int stationLawnY(int wx, int wz) {
            for (SettlementPlan.BuildingLot lot : plan.lots) {
                if (lot.type() != BuildingType.TRAIN_STATION && lot.type() != BuildingType.TRAIN_HALT) continue;
                TrainStationLayout.LotGeom g = TrainStationLayout.LotGeom.fromLot(lot);
                StationTemplate tpl = StationTemplate.forGeom(g);
                if (tpl == null) continue;
                int[] l = g.toLocal(new BlockPos(wx, lot.floorY(), wz));
                if (tpl.isLawn(l[0], l[2])) return lot.floorY();
            }
            return Integer.MIN_VALUE;
        }

        /** Roots that lay in a station's lawn rest on its foundation, not on soil: the grass goes back over them. */
        private void relayLawn(List<BlockPos> removedLogs) {
            if (beforeBuild) return;
            for (BlockPos p : removedLogs) {
                if (level.getBlockState(p).isAir() && stationLawnY(p.getX(), p.getZ()) == p.getY()) {
                    level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), flags);
                }
            }
        }

        final Set<Long> attachedLeaves = new HashSet<>();
        final Set<Long> orphanLeaves = new HashSet<>();

        /**
         * True if the leaf clump containing {@code leafPos} touches a log anywhere (or reaches an unloaded chunk, which
         * counts as attached so nothing is cut on a guess). Results are remembered for the whole clump.
         */
        boolean attachedToLog(BlockPos leafPos) {
            long key = leafPos.asLong();
            if (attachedLeaves.contains(key)) return true;
            if (orphanLeaves.contains(key)) return false;
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            Set<Long> seen = new HashSet<>();
            q.add(leafPos);
            seen.add(key);
            boolean attached = false;
            while (!q.isEmpty() && !attached) {
                BlockPos p = q.poll();
                for (Direction dir : Direction.values()) {
                    BlockPos n = p.relative(dir);
                    if (!canTouch.test(n)) { attached = true; break; }
                    BlockState st = level.getBlockState(n);
                    if (st.is(BlockTags.LOGS)) { attached = true; break; }
                    if (st.getBlock() instanceof LeavesBlock && seen.add(n.asLong())) {
                        if (attachedLeaves.contains(n.asLong())) { attached = true; break; }
                        q.add(n);
                    }
                }
                if (seen.size() > MAX_ATTACH_SEARCH) attached = true; // a big crown: assume it hangs from its tree
            }
            (attached ? attachedLeaves : orphanLeaves).addAll(seen);
            return attached;
        }

        /** Walks natural leaves (up to {@link #LEAF_TO_TRUNK} steps) from {@code leafPos} to the nearest log. */
        @Nullable BlockPos findTrunk(BlockPos leafPos) {
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            java.util.Map<Long, Integer> dist = new java.util.HashMap<>();
            q.add(leafPos);
            dist.put(leafPos.asLong(), 0);
            while (!q.isEmpty()) {
                BlockPos p = q.poll();
                int d = dist.get(p.asLong());
                for (Direction dir : Direction.values()) {
                    BlockPos n = p.relative(dir);
                    if (dist.containsKey(n.asLong()) || !canTouch.test(n)) continue;
                    BlockState st = level.getBlockState(n);
                    if (st.is(BlockTags.LOGS)) return visitedLogs.contains(n.asLong()) ? null : n;
                    if (d + 1 < LEAF_TO_TRUNK && st.getBlock() instanceof LeavesBlock) {
                        dist.put(n.asLong(), d + 1);
                        q.add(n);
                    }
                }
            }
            return null;
        }

        /**
         * Removes the whole tree containing {@code start} if it is natural and entirely within reach. Its roots go with
         * it, but the search never climbs from a root into another trunk: in a dense wood every root touches the next
         * tree's, and one tree in a street used to take the whole forest (or, past the size limit, nothing at all).
         */
        void removeTree(BlockPos start, boolean fromLeaves) {
            if (TreeGround.isRoot(level, start, level.getBlockState(start), canTouch)) return;
            java.util.Map<Long, Integer> rootSteps = new java.util.HashMap<>();
            List<BlockPos> logs = new ArrayList<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            visitedLogs.add(start.asLong());
            boolean leaves = false;
            boolean keep = false;
            boolean incomplete = false;
            boolean paved = false;
            boolean crowned = false;
            int low = start.getY(), high = start.getY();
            BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();

            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                logs.add(p);
                low = Math.min(low, p.getY());
                high = Math.max(high, p.getY());
                if (logs.size() > MAX_TREE_LOGS) return; // Not a tree (or far too big to judge): leave it.
                int steps = rootSteps.getOrDefault(p.asLong(), 0);
                if (steps == 0 && !beforeBuild && plan.isTownTreeTrunk(p.getX(), p.getZ())) keep = true;
                if (!crowned) crowned = isCrownTop(p);
                if (!beforeBuild && standsOnBuilt(level, p)) paved = true; // A post on paving or a foundation.

                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            n.set(p.getX() + dx, p.getY() + dy, p.getZ() + dz);
                            if (!canTouch.test(n)) { incomplete = true; continue; }
                            BlockState st = level.getBlockState(n);
                            if (st.getBlock() instanceof LeavesBlock) {
                                leaves = true;
                            } else if (st.is(BlockTags.LOGS) && !visitedLogs.contains(n.asLong())
                                    && walkable(n.getX(), n.getZ())) {
                                boolean root = TreeGround.isRoot(level, n, st, canTouch);
                                if (steps > 0 && (!root || steps >= TreeGround.ROOT_REACH)) continue;
                                if (root) rootSteps.put(n.asLong(), steps + 1);
                                visitedLogs.add(n.asLong());
                                queue.add(n.immutable());
                            }
                        }
                    }
                }
            }
            // Nothing built outside a house is this tall: it is a trunk, even with a root on the paving or its leaves gone.
            // The same goes for an upright log four high or more that carries a natural crown. Nor does a station keep
            // posts on its lawn: what stands there is a tree whose leaves an earlier pass took.
            boolean trunk = high - low >= TALL_TRUNK || crowned || !beforeBuild && onStationLawn(start.getX(), start.getZ());
            if (paved && !trunk) keep = true;
            // A leafless cluster is usually a built post, so it stays, except on a live build, where nothing of the town
            // stands yet: there it is a stump or a fallen log, and it would end up as a pillar in a street.
            if (keep || (!leaves && !fromLeaves && !trunk && !(beforeBuild && logs.size() <= MAX_STUMP_LOGS))) return;
            if (incomplete) { deferred++; return; } // Never cut a tree in half at an unloaded chunk.

            for (BlockPos p : logs) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
            }
            removed += logs.size() + removeTwigs(logs) + removeCanopy(logs);
            TreeGround.heal(level, logs, canTouch, flags);
            relayLawn(logs);
        }

        /** True for the top of a trunk: natural leaves right above, and three more upright logs right below. */
        private boolean isCrownTop(BlockPos p) {
            if (!canTouch.test(p.above()) || !canTouch.test(p.below(3))) return false;
            BlockState leaf = level.getBlockState(p.above());
            if (!(leaf.getBlock() instanceof LeavesBlock)
                    || leaf.hasProperty(LeavesBlock.PERSISTENT) && leaf.getValue(LeavesBlock.PERSISTENT)) return false;
            for (int dy = 0; dy <= 3; dy++) {
                BlockState st = level.getBlockState(p.below(dy));
                if (!st.is(BlockTags.LOGS) || isStripped(st)) return false;
            }
            return true;
        }

        /** Removes a whole huge mushroom (every stem and cap block connected to {@code start}), never half of one. */
        void removeMushroom(BlockPos start) {
            if (visitedMushroom.contains(start.asLong())) return;
            List<BlockPos> parts = new ArrayList<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            visitedMushroom.add(start.asLong());
            BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
            boolean incomplete = false;
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                parts.add(p);
                if (parts.size() > MAX_MUSHROOM) return;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            n.set(p.getX() + dx, p.getY() + dy, p.getZ() + dz);
                            if (visitedMushroom.contains(n.asLong())) continue;
                            if (!canTouch.test(n)) { incomplete = true; continue; }
                            if (!isMushroomPart(level.getBlockState(n))) continue;
                            visitedMushroom.add(n.asLong());
                            queue.add(n.immutable());
                        }
                    }
                }
            }
            if (incomplete) {
                // Never cut a mushroom in half at an unloaded chunk; a later pass sees it whole.
                for (BlockPos p : parts) visitedMushroom.remove(p.asLong());
                deferred++;
                return;
            }
            for (BlockPos p : parts) level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
            removed += parts.size();
            TreeGround.heal(level, parts, canTouch, flags);
        }

        final Set<Long> visitedMushroom = new HashSet<>();

        /** A mushroom cap cluster touching no stem (its stem was cut by an older pass) goes. */
        void removeCapWithoutStem(BlockPos start) {
            List<BlockPos> parts = new ArrayList<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            Set<Long> seen = new HashSet<>();
            queue.add(start);
            seen.add(start.asLong());
            BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                parts.add(p);
                if (parts.size() > MAX_MUSHROOM) return;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            n.set(p.getX() + dx, p.getY() + dy, p.getZ() + dz);
                            if (seen.contains(n.asLong())) continue;
                            if (!canTouch.test(n)) return; // can't see all of it: leave it for now
                            BlockState st = level.getBlockState(n);
                            if (st.is(Blocks.MUSHROOM_STEM)) return; // still held up
                            if (!isMushroomCap(st)) continue;
                            seen.add(n.asLong());
                            queue.add(n.immutable());
                        }
                    }
                }
            }
            for (BlockPos p : parts) level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
            removed += parts.size();
        }

        /**
         * Removes a leaf clump that {@link #attachedToLog} found hanging from no log, with the vines under it.
         * {@code anyLeaves}: persistent leaves go too (inside the town's area, where none of the town's own grow).
         */
        void removeOrphanLeaves(BlockPos start, boolean anyLeaves) {
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            Set<Long> seen = new HashSet<>();
            queue.add(start);
            seen.add(start.asLong());
            int count = 0;
            while (!queue.isEmpty() && count < MAX_CANOPY) {
                BlockPos p = queue.poll();
                BlockState st = level.getBlockState(p);
                if (!(st.getBlock() instanceof LeavesBlock) || plan.isTownGreenery(p.getX(), p.getZ())) continue;
                boolean persistent = st.hasProperty(LeavesBlock.PERSISTENT) && st.getValue(LeavesBlock.PERSISTENT);
                if (persistent && !anyLeaves) continue;
                level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
                count++;
                for (int dy = 1; dy <= 12; dy++) {
                    BlockPos v = p.below(dy);
                    if (!canTouch.test(v) || !isHanging(level.getBlockState(v))) break;
                    level.setBlock(v, Blocks.AIR.defaultBlockState(), flags);
                    count++;
                }
                for (Direction d : Direction.values()) {
                    BlockPos r = p.relative(d);
                    if (canTouch.test(r) && seen.add(r.asLong())) queue.add(r);
                }
            }
            removed += count;
        }

        /**
         * Removes the top of a tall trunk whose lower part a house replaced: a log cluster that touches nothing but air,
         * leaves and plants on any side. Unlike {@link #removeFloating} this also looks over buildings, where it is safe
         * because a built log always touches some other block.
         */
        boolean removeHanging(BlockPos start) {
            List<BlockPos> logs = new ArrayList<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            visitedHanging.add(start.asLong());
            Set<Long> own = new HashSet<>();
            own.add(start.asLong());
            boolean held = false;
            boolean incomplete = false;
            BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                logs.add(p);
                if (logs.size() > 400 || plan.isTownTreeTrunk(p.getX(), p.getZ())) return false;
                for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    n.set(p.getX() + dx, p.getY() + dy, p.getZ() + dz);
                    if (!canTouch.test(n)) { incomplete = true; continue; }
                    BlockState st = level.getBlockState(n);
                    if (st.is(BlockTags.LOGS)) {
                        if (own.contains(n.asLong())) continue;
                        // Part of a cluster an earlier search gave up on: this is the rest of it, so it stays too.
                        if (!visitedHanging.add(n.asLong())) { held = true; continue; }
                        own.add(n.asLong());
                        queue.add(n.immutable());
                    } else if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) == 1 && !st.canBeReplaced()
                            && !(st.getBlock() instanceof LeavesBlock) && !(dy == 1 && st.is(BlockTags.WOODEN_FENCES))) {
                        held = true;
                    }
                }
            }
            if (held) return false;
            if (incomplete) { deferred++; return false; }
            for (BlockPos p : logs) level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
            removed += logs.size() + removeTwigs(logs) + removeCanopy(logs);
            return true;
        }

        /** Removes a cluster of logs that rests on nothing solid (and is not one of the town's own). */
        void removeFloating(BlockPos start) {
            List<BlockPos> logs = new ArrayList<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            visitedFloating.add(start.asLong());
            boolean supported = false;
            boolean incomplete = false;
            BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                logs.add(p);
                if (logs.size() > 400) return;
                if (plan.isTownTreeTrunk(p.getX(), p.getZ())) return;
                BlockState below = level.getBlockState(p.below());
                if (!below.is(BlockTags.LOGS) && !(below.getBlock() instanceof LeavesBlock)
                        && !below.canBeReplaced() && below.getFluidState().isEmpty()) {
                    supported = true;
                }
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            n.set(p.getX() + dx, p.getY() + dy, p.getZ() + dz);
                            if (!canTouch.test(n)) { incomplete = true; continue; }
                            if (!level.getBlockState(n).is(BlockTags.LOGS) || visitedFloating.contains(n.asLong())) continue;
                            if (!walkable(n.getX(), n.getZ())) { supported = true; continue; } // Touches a built frame.
                            visitedFloating.add(n.asLong());
                            queue.add(n.immutable());
                        }
                    }
                }
            }
            if (supported) return;
            if (incomplete) { deferred++; return; }
            for (BlockPos p : logs) level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
            removed += logs.size() + removeTwigs(logs) + removeCanopy(logs);
        }

        /**
         * Fence twigs on a removed natural log (our dead trees end their branches and snapped tops in dark oak fence):
         * a fence stood on a tree's own log is part of that tree, so it goes with it, up to a short stack.
         */
        private int removeTwigs(List<BlockPos> logs) {
            int count = 0;
            for (BlockPos p : logs) {
                for (int dy = 1; dy <= 3; dy++) {
                    BlockPos up = p.above(dy);
                    if (!canTouch.test(up) || !level.getBlockState(up).is(BlockTags.WOODEN_FENCES)) break;
                    level.setBlock(up, Blocks.AIR.defaultBlockState(), flags);
                    count++;
                }
            }
            return count;
        }

        /**
         * Takes the crown with the trunk so no leaves are left floating just outside the protected area. Where crowns
         * have grown together, each leaf goes with the log it is nearest to, counted through the leaves; a tie stays with
         * the tree that is still standing, so felling one tree never bites into the crowns beside it.
         */
        private int removeCanopy(List<BlockPos> logs) {
            // The leaves within reach of the logs just removed, and how many steps each is from them.
            java.util.Map<BlockPos, Integer> ours = new java.util.LinkedHashMap<>();
            Set<BlockPos> hanging = new java.util.LinkedHashSet<>();
            java.util.Map<BlockPos, Integer> others = new java.util.HashMap<>();
            ArrayDeque<BlockPos> othersQueue = new ArrayDeque<>();
            Set<Long> seen = new HashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>(logs);
            java.util.Map<Long, Integer> steps = new java.util.HashMap<>();
            for (BlockPos p : logs) seen.add(p.asLong());
            while (!queue.isEmpty() && ours.size() < MAX_CANOPY) {
                BlockPos p = queue.poll();
                int d0 = steps.getOrDefault(p.asLong(), 0);
                for (Direction d : Direction.values()) {
                    BlockPos q = p.relative(d);
                    if (!canTouch.test(q)) continue;
                    BlockState st = level.getBlockState(q);
                    if (d0 > 0 && st.is(BlockTags.LOGS)) {
                        // Another tree's log beside this leaf (ours are gone already).
                        if (others.putIfAbsent(p, 1) == null) othersQueue.add(p);
                        continue;
                    }
                    if (d0 >= CANOPY_REACH || !seen.add(q.asLong())) continue;
                    if (st.getBlock() instanceof LeavesBlock) {
                        if (plan.isTownGreenery(q.getX(), q.getZ())) continue;
                        ours.put(q, d0 + 1);
                        steps.put(q.asLong(), d0 + 1);
                        queue.add(q);
                    } else if (isHanging(st)) {
                        hanging.add(q);
                    }
                }
            }
            while (!othersQueue.isEmpty()) {
                BlockPos p = othersQueue.poll();
                int d0 = others.get(p);
                for (Direction d : Direction.values()) {
                    BlockPos q = p.relative(d);
                    if (ours.containsKey(q) && others.putIfAbsent(q, d0 + 1) == null) othersQueue.add(q);
                }
            }
            int count = 0;
            for (java.util.Map.Entry<BlockPos, Integer> e : ours.entrySet()) {
                BlockPos q = e.getKey();
                int other = others.getOrDefault(q, Integer.MAX_VALUE);
                if (other <= e.getValue() && other <= 6) continue; // past 6 steps a leaf withers anyway
                level.setBlock(q, Blocks.AIR.defaultBlockState(), flags);
                count++;
                // Hanging vines and glow berries below a removed leaf go too.
                for (int dy = 1; dy <= 12; dy++) {
                    BlockPos v = q.below(dy);
                    if (!canTouch.test(v) || !isHanging(level.getBlockState(v))) break;
                    level.setBlock(v, Blocks.AIR.defaultBlockState(), flags);
                    count++;
                }
            }
            for (BlockPos q : hanging) {
                if (!isHanging(level.getBlockState(q)) || touchesTree(q)) continue;
                level.setBlock(q, Blocks.AIR.defaultBlockState(), flags);
                count++;
            }
            return count;
        }

        private boolean touchesTree(BlockPos p) {
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (!canTouch.test(q)) continue;
                BlockState st = level.getBlockState(q);
                if (st.is(BlockTags.LOGS) || st.getBlock() instanceof LeavesBlock) return true;
            }
            return false;
        }
    }

    /** An upright log standing on paving, planks, bricks or a foundation is a built post, not a tree. */
    private static boolean standsOnBuilt(LevelAccessor level, BlockPos p) {
        BlockState self = level.getBlockState(p);
        if (self.hasProperty(RotatedPillarBlock.AXIS) && self.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y) {
            return false;
        }
        BlockState below = level.getBlockState(p.below());
        if (below.is(BlockTags.LOGS) || below.is(BlockTags.LEAVES) || below.canBeReplaced()
                || !below.getFluidState().isEmpty()) return false;
        // Natural ground of any kind is where trees (and their roots) stand.
        if (below.is(BlockTags.DIRT) || below.is(BlockTags.SAND) || below.is(BlockTags.BASE_STONE_OVERWORLD)
                || below.is(Blocks.GRAVEL) || below.is(Blocks.CLAY) || below.is(Blocks.MUD)
                || below.is(Blocks.MUDDY_MANGROVE_ROOTS) || below.is(Blocks.MANGROVE_ROOTS)
                || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.POWDER_SNOW) || below.is(Blocks.ICE)
                || below.is(Blocks.PACKED_ICE) || below.is(Blocks.TERRACOTTA) || below.is(BlockTags.TERRACOTTA)
                || below.is(Blocks.SANDSTONE) || below.is(Blocks.RED_SANDSTONE) || below.is(Blocks.CALCITE)
                || below.is(Blocks.DRIPSTONE_BLOCK) || below.is(Blocks.MOSS_BLOCK)) {
            return false;
        }
        return true;
    }

    /** Vine clinging to built walls on every side it holds to: the ivy {@code BuildWear} grows, not a tree's leftovers. */
    private static boolean isIvy(LevelAccessor level, BlockPos p, BlockState st, Predicate<BlockPos> canTouch) {
        if (!st.is(Blocks.VINE) || st.getValue(net.minecraft.world.level.block.VineBlock.UP)) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!st.getValue(net.minecraft.world.level.block.VineBlock.getPropertyForFace(d))) continue;
            BlockPos wall = p.relative(d);
            if (!canTouch.test(wall)) return false;
            BlockState behind = level.getBlockState(wall);
            boolean wild = behind.is(BlockTags.LEAVES) || behind.is(BlockTags.DIRT) || behind.is(BlockTags.BASE_STONE_OVERWORLD)
                    || behind.is(BlockTags.LOGS) && !isStripped(behind) && !standsOnBuilt(level, wall);
            if (wild || !behind.isFaceSturdy(level, wall, d.getOpposite())) return false;
        }
        return true;
    }

    /** Stripped wood is always somebody's work. */
    private static boolean isStripped(BlockState st) {
        return BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().startsWith("stripped_");
    }

    private static boolean isHanging(BlockState st) {
        return st.is(Blocks.VINE) || st.is(Blocks.COCOA) || st.is(Blocks.BEE_NEST)
                || st.is(Blocks.CAVE_VINES) || st.is(Blocks.CAVE_VINES_PLANT)
                || st.is(Blocks.WEEPING_VINES) || st.is(Blocks.WEEPING_VINES_PLANT)
                || st.is(Blocks.HANGING_ROOTS) || st.is(Blocks.SPORE_BLOSSOM);
    }

    /**
     * Foliage that does not belong in town: natural (non-persistent) leaves anywhere, persistent leaves outside the
     * town's own hedges, orchards and planted crowns (our worldgen elder trees), hanging vines and huge mushrooms.
     */
    private static boolean isLooseFoliage(BlockState st, boolean townGreenery) {
        if (st.getBlock() instanceof LeavesBlock) {
            boolean persistent = st.hasProperty(LeavesBlock.PERSISTENT) && st.getValue(LeavesBlock.PERSISTENT);
            return !persistent || !townGreenery;
        }
        return isHanging(st) || isMushroomPart(st);
    }

    /** Flags for post-generation cleanup: tell clients, but don't cascade shape updates into neighbours. */
    /** Clears an entire bamboo / giant-bamboo culm column from base to tip so no half-stalks remain. */
    private static int removeBambooColumn(LevelAccessor level, int wx, int startY, int wz,
                                          int levelMin, int levelMax, Predicate<BlockPos> canTouch, int flags) {
        int removed = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(wx, startY, wz);
        int bot = startY;
        while (bot > levelMin && isBambooCulm(level.getBlockState(m.set(wx, bot - 1, wz)))) bot--;
        int top = startY;
        while (top < levelMax && isBambooCulm(level.getBlockState(m.set(wx, top + 1, wz)))) top++;
        for (int y = bot; y <= top; y++) {
            m.set(wx, y, wz);
            if (!canTouch.test(m)) continue;
            level.setBlock(m, Blocks.AIR.defaultBlockState(), flags);
            removed++;
        }
        return removed;
    }

    private static boolean isBambooCulm(BlockState st) {
        if (st.is(Blocks.BAMBOO) || st.is(Blocks.BAMBOO_SAPLING)) return true;
        var key = BuiltInRegistries.BLOCK.getKey(st.getBlock());
        return key != null && "projectzero".equals(key.getNamespace()) && key.getPath().contains("bamboo_culm");
    }

    public static final int POST_GEN_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
}
