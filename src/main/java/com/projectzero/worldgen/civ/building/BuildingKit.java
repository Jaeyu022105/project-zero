package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModBlocks;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/**
 * Reusable architectural building kit for Project Zero civilizations (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Every helper operates in local lot coordinates {@code (lx, ly, lz)} rotated automatically to
 * {@link SettlementPlan.BuildingLot#facing()} and clipped cleanly to a chunk {@link BoundingBox}
 * so the exact same code builds both during chunk-by-chunk worldgen and live {@code /pz town build}.
 */
public final class BuildingKit {
    private BuildingKit() {}

    /** Set by {@link BuildingAudit}: the test pad's ground height at a world column, in place of the generator's. */
    static final ThreadLocal<java.util.function.IntBinaryOperator> AUDIT_GROUND = new ThreadLocal<>();

    /** Runs a build as if the land lay flat at {@code y}: for houses drawn away from the world (land/build/Blueprints). */
    public static <T> T onFlatGround(int y, java.util.function.Supplier<T> build) {
        AUDIT_GROUND.set((x, z) -> y);
        try {
            return build.get();
        } finally {
            AUDIT_GROUND.remove();
        }
    }

    /**
     * Natural ground height (top solid block) at a world column from the chunk generator's noise, the same in every
     * chunk piece of a lot. Reading the level would give each piece only its own chunk, so a big lot on a slope
     * used to get a cellar in one chunk and none in the next.
     */
    static int groundHeight(BuildCtx ctx, int x, int z) {
        java.util.function.IntBinaryOperator test = AUDIT_GROUND.get();
        if (test != null) return test.applyAsInt(x, z);
        net.minecraft.server.level.ServerLevel sl = ctx.level instanceof net.minecraft.world.level.WorldGenLevel wg
                ? wg.getLevel() : ctx.level instanceof net.minecraft.server.level.ServerLevel s2 ? s2 : null;
        if (sl == null) return ctx.lot.floorY();
        var cs = sl.getChunkSource();
        return com.projectzero.worldgen.GroundHeights.base(cs.getGenerator(), x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG,
                sl, cs.randomState()) - 1;
    }

    /** Deepest drop from the floor to natural ground along one wall, sampled every other block. */
    private static int wallDrop(BuildCtx ctx, int ax, int az, int bx, int bz) {
        int n = Math.max(Math.abs(bx - ax), Math.abs(bz - az));
        int deepest = 0;
        for (int j = 0; j <= n + 1; j += 2) {
            int i = Math.min(j, n);
            int lx = ax + Integer.signum(bx - ax) * i, lz = az + Integer.signum(bz - az) * i;
            BlockPos p = ctx.world(lx, 0, lz);
            deepest = Math.max(deepest, Math.min(10, ctx.lot.floorY() - groundHeight(ctx, p.getX(), p.getZ())));
        }
        return deepest;
    }

    /** Set by {@link BuildingAudit} while it builds: collects every fitting a later write replaced. */
    static final ThreadLocal<List<String>> AUDIT_OVERWRITES = new ThreadLocal<>();

    /** Older-style buildings, where a window never sits right beside a door (modern shopfronts keep theirs). */
    public static boolean isOldStyle(BuildingType t) {
        return !t.isTransportLot() && !t.isModern();
    }

    /** Collected interactive markers (beds, waypoint stones, workplaces) from a building lot. */
    public static final class LotMarkers {
        public final List<BlockPos> beds = new ArrayList<>();
        public final List<BlockPos> waypoints = new ArrayList<>();
        public @Nullable BlockPos workSpot;
        public @Nullable BlockPos porchSpot;
        public @Nullable BlockPos commonRoomSpot;
    }

    /** Context object passed through every kit method. */
    public static final class BuildCtx {
        public final LevelAccessor level;
        public final SettlementPlan.BuildingLot lot;
        public final BiomeCivPalette pal;
        public final @Nullable BoundingBox clip;
        public final RandomSource rng;
        /** For picks made only for blocks inside this chunk's piece. Drawing those from {@link #rng} moved every later
         *  choice, so one house came out with two roofs and two wall colours across a chunk border. */
        final RandomSource blockRng;
        public final int flags;
        public final LotMarkers markers;
        /** Older-style buildings: a plain pane right beside a door is filled in (shopfronts keep theirs). */
        private final boolean oldStyleLot;

        public BuildCtx(LevelAccessor level, SettlementPlan.BuildingLot lot, BiomeCivPalette pal,
                        @Nullable BoundingBox clip, RandomSource rng) {
            this.level = level;
            this.lot = lot;
            this.pal = pal;
            this.clip = clip;
            this.rng = rng;
            this.blockRng = RandomSource.create(lot.variantSeed() ^ 0x51AB1E5EEDL);
            // Chunk pieces: no shape updates, as in a WorldGenRegion (a bed half placed before its other half in the
            // next chunk was dropped by its own shape update when the audit built on a live level).
            this.flags = clip == null ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            this.markers = new LotMarkers();
            this.oldStyleLot = isOldStyle(lot.type());
        }

        public BlockPos world(int lx, int ly, int lz) {
            return lot.toWorld(lx, ly, lz);
        }

        public Direction worldDir(Direction localDir) {
            if (localDir.getAxis() == Direction.Axis.Y) return localDir;
            // Local NORTH = toward front (lz = 0, which points along lot.facing()).
            return switch (lot.facing()) {
                case NORTH -> localDir;
                case SOUTH -> localDir.getOpposite();
                case EAST -> localDir.getClockWise();
                case WEST -> localDir.getCounterClockWise();
                default -> localDir;
            };
        }

        public Direction.Axis worldAxis(Direction.Axis localAxis) {
            if (localAxis == Direction.Axis.Y) return Direction.Axis.Y;
            if (lot.facing().getAxis() == Direction.Axis.X) {
                return localAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            }
            return localAxis;
        }

        /**
         * Every block the recipe meant to place, inside the clip box or not. The recipe is seeded, so a chunk piece
         * knows what its neighbour chunk's piece will put next to a pane or fence across the chunk border.
         */
        private final Map<BlockPos, BlockState> intended = new HashMap<>();
        /** Panes, bars and fences placed inside the clip box: their side connections are fixed in {@link #finish()}. */
        private final List<BlockPos> connectables = new ArrayList<>();
        /** Glass panes placed as windows: dropped in {@link #finish()} if a door ended up right beside one. */
        private final List<BlockPos> windows = new ArrayList<>();
        /** The shutters and sill planter hung on each window, taken down with it when it is filled in. */
        private final Map<BlockPos, List<BlockPos>> windowDecor = new HashMap<>();
        /** Lower halves of every door the recipe placed, inside the clip box or not. */
        private final List<BlockPos> doors = new ArrayList<>();
        /** Hanging lanterns: hung from the rafters on a chain in {@link #finish()} when nothing is right above. */
        private final List<BlockPos> hanging = new ArrayList<>();
        /** Dining tables placed inside the clip box: joined to their neighbours in {@link #finish()}. */
        private final List<BlockPos> tables = new ArrayList<>();

        public void set(int lx, int ly, int lz, BlockState state) {
            setWorld(world(lx, ly, lz), state);
        }

        public void setWorld(BlockPos p, BlockState state) {
            place(p, pal.isNordic() ? NordicBuildings.dress(state, lot.variantSeed()) : state);
        }

        private void place(BlockPos p, BlockState state) {
            BlockPos key = p.immutable();
            BlockState before = intended.put(key, state);
            List<String> watch = AUDIT_OVERWRITES.get();
            if (watch != null && before != null && before.getBlock() != state.getBlock() && isFitting(before)
                    && (clip == null || clip.isInside(p))) {
                watch.add(name(before) + " -> " + name(state) + " @" + key.toShortString());
            }
            if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                    && !doors.contains(key)) {
                doors.add(key);
            }
            if (state.getBlock() instanceof LanternBlock && state.getValue(LanternBlock.HANGING) && !hanging.contains(key)) {
                hanging.add(key);
            }
            if (clip != null && !clip.isInside(p)) return;
            if (state.getBlock() instanceof com.projectzero.furniture.TableBlock) tables.add(key);
            level.setBlock(p, state, flags);
            if (state.getBlock() instanceof IronBarsBlock || state.getBlock() instanceof FenceBlock) {
                connectables.add(key);
            }
            if (state.is(Blocks.GLASS_PANE) && oldStyleLot) windows.add(key);
        }

        /** Without this continent's paint and roofing: a ship keeps the blocks it is known by. */
        void setAsIs(int lx, int ly, int lz, BlockState state) {
            place(world(lx, ly, lz), state);
        }

        void markWindow(int lx, int ly, int lz) {
            BlockPos p = world(lx, ly, lz).immutable();
            if (!windows.contains(p)) windows.add(p);
        }

        /** What the recipe has put at a local spot so far, wherever the chunk border falls. */
        BlockState plannedAt(int lx, int ly, int lz) {
            return planned(world(lx, ly, lz).immutable());
        }

        void markWindowDecor(int wx, int wy, int wz, int lx, int ly, int lz) {
            windowDecor.computeIfAbsent(world(wx, wy, wz).immutable(), k -> new ArrayList<>()).add(world(lx, ly, lz).immutable());
        }

        private void setPlanned(BlockPos p, BlockState state) {
            intended.put(p, state);
            if (clip == null || clip.isInside(p)) level.setBlock(p, state, flags);
        }

        private BlockState planned(BlockPos p) {
            BlockState s = intended.get(p);
            if (s != null) return s;
            if (clip != null && !clip.isInside(p)) {
                // Outside this piece and not part of the building: the ground the other chunk keeps.
                return level.getBlockState(p);
            }
            return level.getBlockState(p);
        }

        /**
         * After a recipe: no window right beside a door (owner playtest 2026-12-19), and glass panes, iron bars and
         * fences joined to their neighbours. Worldgen runs no shape updates, so they would stand as lone posts.
         */
        public void finish() {
            for (BlockPos w : windows) {
                BlockState cur = intended.get(w);
                if (cur == null || !(cur.getBlock() instanceof IronBarsBlock)) continue;
                BlockPos doorAt = null;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos n = w.relative(d);
                    if (planned(n).getBlock() instanceof DoorBlock || planned(n.below()).getBlock() instanceof DoorBlock) {
                        doorAt = n;
                        break;
                    }
                }
                if (doorAt == null) continue;
                // Fill the opening with the wall it sits in: the block above (lintel), else below (sill).
                BlockState fill = planned(w.above());
                if (!fill.isSolid() || fill.getBlock() instanceof DoorBlock) fill = planned(w.below());
                if (!fill.isSolid() || fill.getBlock() instanceof DoorBlock) fill = pal.wallPrimary();
                intended.put(w, fill);
                connectables.remove(w);
                if (clip == null || clip.isInside(w)) level.setBlock(w, fill, flags);
                // Its shutters and planter would hang on a plain wall, and one of them in the doorway.
                for (BlockPos dp : windowDecor.getOrDefault(w, List.of())) {
                    BlockState ds = intended.get(dp);
                    if (ds != null && isDecor(ds)) setPlanned(dp, Blocks.AIR.defaultBlockState());
                }
            }
            clearDoorways();
            hangOnChains();
            for (BlockPos p : connectables) {
                BlockState s = level.getBlockState(p);
                Block b = s.getBlock();
                if (!(b instanceof IronBarsBlock) && !(b instanceof FenceBlock)) continue;
                BlockState out = s;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos n = p.relative(d);
                    BlockState ns = planned(n);
                    boolean sturdy = ns.isFaceSturdy(level, n, d.getOpposite());
                    boolean c = b instanceof IronBarsBlock bars ? bars.attachsTo(ns, sturdy)
                            : ((FenceBlock) b).connectsTo(ns, sturdy, d.getOpposite());
                    out = out.setValue(switch (d) {
                        case NORTH -> CrossCollisionBlock.NORTH;
                        case SOUTH -> CrossCollisionBlock.SOUTH;
                        case EAST -> CrossCollisionBlock.EAST;
                        default -> CrossCollisionBlock.WEST;
                    }, c);
                }
                if (out != s) level.setBlock(p, out, flags);
            }
            for (BlockPos p : tables) {
                BlockState s = level.getBlockState(p);
                if (!(s.getBlock() instanceof com.projectzero.furniture.TableBlock)) continue;
                BlockState out = s;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    boolean join = planned(p.relative(d)).getBlock() instanceof com.projectzero.furniture.TableBlock;
                    out = out.setValue(switch (d) {
                        case NORTH -> com.projectzero.furniture.TableBlock.NORTH;
                        case SOUTH -> com.projectzero.furniture.TableBlock.SOUTH;
                        case EAST -> com.projectzero.furniture.TableBlock.EAST;
                        default -> com.projectzero.furniture.TableBlock.WEST;
                    }, join);
                }
                if (out != s) level.setBlock(p, out, flags);
            }
            if (oldStyleLot) BuildWear.apply(this, intended);
        }

        /** One change by {@link BuildWear}, kept to this chunk piece. */
        void weather(BlockPos p, BlockState state) {
            setPlanned(p, state);
        }

        /** The world's block at a spot, or null outside this chunk piece. */
        @Nullable BlockState outsideAt(BlockPos p) {
            return clip == null || clip.isInside(p) ? level.getBlockState(p) : null;
        }

        /**
         * A lantern hung under an open roof or a tall ceiling hung in the air (owner playtest 2026-12-19). Run a
         * chain up from it to the first beam, roof course or floor above, up to 8 blocks; with nothing in reach the
         * lantern is set down on the floor under it instead.
         */
        private void hangOnChains() {
            BlockState chain = Blocks.CHAIN.defaultBlockState();
            for (BlockPos p : hanging) {
                BlockState ls = intended.get(p);
                if (ls == null || !(ls.getBlock() instanceof LanternBlock) || !ls.getValue(LanternBlock.HANGING)) continue;
                int up = 1;
                BlockState above = planned(p.above());
                if (!above.isAir()) continue;
                while (up <= 8 && planned(p.above(up)).isAir()) up++;
                BlockState top = up <= 8 ? planned(p.above(up)) : Blocks.AIR.defaultBlockState();
                if (up <= 8 && top.isFaceSturdy(level, p.above(up), Direction.DOWN, net.minecraft.world.level.block.SupportType.CENTER)
                        || up <= 8 && (top.getBlock() instanceof StairBlock || top.getBlock() instanceof SlabBlock
                        || top.getBlock() instanceof RotatedPillarBlock || top.is(Blocks.CHAIN))) {
                    for (int k = 1; k < up; k++) setPlanned(p.above(k).immutable(), chain);
                    continue;
                }
                // Nothing to hang from: stand it on the floor below.
                setPlanned(p, Blocks.AIR.defaultBlockState());
                for (int k = 1; k <= 8; k++) {
                    BlockPos b = p.below(k);
                    if (!planned(b).isAir()) {
                        if (planned(b).isFaceSturdy(level, b, Direction.UP)) {
                            setPlanned(b.above().immutable(), ls.setValue(LanternBlock.HANGING, false));
                        }
                        break;
                    }
                }
            }
        }

        private static String name(BlockState s) {
            return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        }

        /** Pieces a later write should never silently replace: the audit lists it when one does. */
        private static boolean isFitting(BlockState s) {
            Block b = s.getBlock();
            return isDecor(s) || b instanceof BedBlock || b instanceof DoorBlock
                    || b instanceof net.minecraft.world.level.block.LadderBlock || b instanceof FenceBlock
                    || s.is(ModBlocks.WAYPOINT_STONE.get()) || b instanceof CampfireBlock;
        }

        /** Small fittings that may be moved out of a doorway: shutters, planters, pots, furniture, props. */
        private static boolean isDecor(BlockState s) {
            Block b = s.getBlock();
            return b instanceof TrapDoorBlock || b instanceof FlowerPotBlock || b instanceof LanternBlock
                    || b instanceof net.minecraft.world.level.block.BarrelBlock
                    || b instanceof net.minecraft.world.level.block.ChestBlock
                    || b instanceof net.minecraft.world.level.block.FlowerBlock
                    || b instanceof com.projectzero.furniture.SeatBlock
                    || b instanceof com.projectzero.furniture.TableBlock
                    || b instanceof com.projectzero.furniture.DeskBlock;
        }

        /**
         * Nothing small stands in a doorway (owner playtest 2026-12-19: a shutter trapdoor right in front of a
         * door). A shutter, planter, pot, chair or crate on the step in front of a door, or just inside it, at
         * foot or head height is taken out. Walls and posts are left: the audit flags those for the recipe.
         */
        private void clearDoorways() {
            for (BlockPos door : doors) {
                BlockState ds = intended.get(door);
                if (ds == null || !(ds.getBlock() instanceof DoorBlock)) continue;
                Direction f = ds.getValue(DoorBlock.FACING);
                for (Direction side : new Direction[]{f, f.getOpposite()}) {
                    for (int dy = 0; dy <= 1; dy++) {
                        BlockPos c = door.relative(side).above(dy).immutable();
                        BlockState cs = planned(c);
                        if (isDecor(cs)) setPlanned(c, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        public BlockState get(int lx, int ly, int lz) {
            BlockPos p = world(lx, ly, lz);
            if (clip != null && !clip.isInside(p)) return Blocks.AIR.defaultBlockState();
            return level.getBlockState(p);
        }

        public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    for (int x = x0; x <= x1; x++) {
                        set(x, y, z, state);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ 0b. Edge banks for big sunk lots

    /** Height of the lot's own top solid block at a local column (0 = the floor). */
    public interface LotTop {
        int topAt(int lx, int lz);
    }

    /**
     * Grades the ground in the {@code margin} blocks around a lot into a 1:1 bank that meets the lot's own edge
     * height: higher ground is cut back, lower ground is built up. A big station sunk into a slope otherwise left a
     * straight dirt cliff around it, and a tunnel hill stood as a block with its stone seal showing (owner playtest
     * 2026-12-19). Only natural ground is touched; a column with a tree, water or another build in it is left.
     */
    public static void blendLotEdges(BuildCtx ctx, LotTop top, int margin) {
        blendLotEdges(ctx, top, margin, Integer.MIN_VALUE);
    }

    /**
     * {@code trackZ}: the row a railway track (5 wide) leaves the lot by at its low x end, two blocks below the floor.
     * No bank is raised across it and the ground is cut down to its bed: a grass bank lay over the rails there (owner
     * world 2026-12-25).
     */
    public static void blendLotEdges(BuildCtx ctx, LotTop top, int margin, int trackZ) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        for (int side = 0; side < 4; side++) {
            int n = side < 2 ? w : d;
            for (int i = 0; i < n; i++) {
                int lx, lz, ox, oz;
                switch (side) {
                    case 0 -> { lx = i; lz = 0; ox = 0; oz = -1; }
                    case 1 -> { lx = i; lz = d - 1; ox = 0; oz = 1; }
                    case 2 -> { lx = 0; lz = i; ox = -1; oz = 0; }
                    default -> { lx = w - 1; lz = i; ox = 1; oz = 0; }
                }
                int edgeTop = Math.max(0, top.topAt(lx, lz));
                boolean track = side == 2 && trackZ != Integer.MIN_VALUE && lz >= trackZ - 1 && lz <= trackZ + 5;
                for (int step = 1; step <= margin; step++) {
                    if (track) {
                        gradeColumn(ctx, lx - step, lz, -2, Integer.MIN_VALUE);
                        continue;
                    }
                    gradeColumn(ctx, lx + ox * step, lz + oz * step, edgeTop + step, edgeTop - step);
                }
            }
        }
    }

    private static boolean naturalGround(BlockState s) {
        return s.is(net.minecraft.tags.BlockTags.DIRT) || s.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                || s.is(net.minecraft.tags.BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY)
                || s.is(net.minecraft.tags.BlockTags.TERRACOTTA) || s.is(Blocks.SNOW_BLOCK)
                || s.is(net.minecraftforge.common.Tags.Blocks.ORES);
    }

    /** Tallest earth bank built up beside a lot, in blocks. */
    private static final int MAX_BANK = 5;

    private static void gradeColumn(BuildCtx ctx, int lx, int lz, int cutTo, int fillTo) {
        BlockPos base = ctx.world(lx, 0, lz);
        if (ctx.clip != null && (base.getX() < ctx.clip.minX() || base.getX() > ctx.clip.maxX()
                || base.getZ() < ctx.clip.minZ() || base.getZ() > ctx.clip.maxZ())) return;
        int surf = Integer.MIN_VALUE;
        BlockState surfState = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int ly = 24; ly >= -10; ly--) {
            BlockPos p = base.above(ly);
            if (ctx.clip != null && !ctx.clip.isInside(p)) continue;
            BlockState s = ctx.level.getBlockState(p);
            if (!s.getFluidState().isEmpty()) return;
            if (s.isAir() || (s.canBeReplaced() && !s.is(net.minecraft.tags.BlockTags.LEAVES))) continue;
            if (naturalGround(s)) {
                surf = ly;
                surfState = s;
                break;
            }
            return;   // a tree, a wall, a path block of another lot: leave it
        }
        if (surf == Integer.MIN_VALUE) return;
        if (surf > cutTo) {
            for (int ly = surf + 1; ly > cutTo; ly--) {
                BlockPos p = base.above(ly);
                BlockState s = ctx.level.getBlockState(p);
                if (s.isAir() || s.canBeReplaced() || naturalGround(s)) ctx.setWorld(p, Blocks.AIR.defaultBlockState());
            }
            BlockPos topPos = base.above(cutTo);
            if (ctx.level.getBlockState(topPos).is(net.minecraft.tags.BlockTags.DIRT)) {
                ctx.setWorld(topPos, Blocks.GRASS_BLOCK.defaultBlockState());
            }
        } else if (fillTo > 0 && surf < fillTo) {
            // where the land falls away under the lot its own foundation stands clear: a bank that high was a set of
            // ragged earth pillars, whole only where the ground happened to be within reach
            if (fillTo - surf > MAX_BANK) return;
            // Built up from what is there: a grass bank on grass, a sand bank on a beach (owner playtest 2026-12-19).
            boolean soil = surfState.is(net.minecraft.tags.BlockTags.DIRT);
            BlockState body = soil ? Blocks.DIRT.defaultBlockState() : surfState;
            BlockState top = soil ? Blocks.GRASS_BLOCK.defaultBlockState() : surfState;
            for (int ly = surf; ly < fillTo; ly++) {
                ctx.setWorld(base.above(ly), body);
            }
            ctx.setWorld(base.above(fillTo), top);
        }
    }

    // ------------------------------------------------------------------ 1. Terrain-blending foundations

    /**
     * Grounds a building onto sloped terrain without flattening the surrounding town or leaving tall
     * bare stone stilts (DESIGN-DOCUMENT.md §16a, Task 5 pier fix):
     * <ul>
     *   <li>Extends a stone foundation downward from {@code ly = -1} to solid earth.</li>
     *   <li>If any outer wall drops more than 3 blocks to natural ground:
     *       <ul>
     *         <li>On buildings wide enough for a basement ({@code >= 7x7} and not a stall/lot), builds a
     *             real stone-walled lower storey / walk-out cellar with a doorway and framed windows opening
     *             downhill instead of a blank stone pier.</li>
     *         <li>Otherwise, banks a sloped earth berm outward around the deep foundation so never more
     *             than ~3 blocks of bare stone show above soil.</li>
     *       </ul>
     *   </li>
     *   <li>Clears only the building's air envelope (never wipes trees outside the lot).</li>
     *   <li>Builds a short mossy/cobble retaining wall where uphill ground meets the lot's edge.</li>
     * </ul>
     */
    public static void prepareLotFoundation(BuildCtx ctx, int x0, int z0, int x1, int z1, int clearHeight) {
        int spanX = x1 - x0 + 1;
        int spanZ = z1 - z0 + 1;
        int maxDropNorth = 0, maxDropSouth = 0, maxDropWest = 0, maxDropEast = 0;

        // 1. Measure natural ground depth under the footprint & clear air envelope
        for (int lz = z0; lz <= z1; lz++) {
            for (int lx = x0; lx <= x1; lx++) {
                BlockPos base = ctx.world(lx, 0, lz);
                if (ctx.clip != null && !ctx.clip.isInside(base.getX(), base.getY(), base.getZ())) continue;

                // Clear building interior/envelope upward
                for (int ly = 1; ly <= clearHeight; ly++) {
                    BlockPos up = base.above(ly);
                    if (ctx.clip != null && !ctx.clip.isInside(up)) continue;
                    BlockState cur = ctx.level.getBlockState(up);
                    if (!cur.isAir() && !cur.is(ModBlocks.AWAKENING_CRYSTAL.get()) && !cur.is(ModBlocks.WAYPOINT_STONE.get())) {
                        ctx.setWorld(up, Blocks.AIR.defaultBlockState());
                    }
                }

                // Measure drop down to solid earth
                int drop = 0;
                for (int dy = -1; dy >= -10; dy--) {
                    BlockPos down = base.offset(0, dy, 0);
                    if (ctx.clip != null && !ctx.clip.isInside(down)) break;
                    BlockState cur = ctx.level.getBlockState(down);
                    if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                    drop = -dy;
                }
                if (lz == z0) maxDropNorth = Math.max(maxDropNorth, drop);
                if (lz == z1) maxDropSouth = Math.max(maxDropSouth, drop);
                if (lx == x0) maxDropWest = Math.max(maxDropWest, drop);
                if (lx == x1) maxDropEast = Math.max(maxDropEast, drop);

                // Step stone foundation down to real solid ground
                boolean edge = lx == x0 || lx == x1 || lz == z0 || lz == z1;
                for (int dy = -1; dy >= -drop; dy--) {
                    BlockPos down = base.offset(0, dy, 0);
                    if (ctx.clip != null && !ctx.clip.isInside(down)) continue;
                    BlockState fill = edge
                            ? (dy == -1 ? ctx.pal.foundationAlt() : ctx.pal.foundation(ctx.blockRng))
                            : (dy >= -2 ? ctx.pal.foundationMain() : Blocks.COBBLESTONE.defaultBlockState());
                    ctx.setWorld(down, fill);
                }

                // If an edge drops > 3 blocks, bank a sloped earth berm outward so <= 3 blocks of stone show!
                if (edge && drop > 3) {
                    int excess = drop - 3;
                    int outDx = (lx == x0) ? -1 : (lx == x1 ? 1 : 0);
                    int outDz = (lz == z0) ? -1 : (lz == z1 ? 1 : 0);
                    for (int step = 1; step <= Math.min(4, excess + 1); step++) {
                        int bankTopY = -3 - (step - 1);
                        if (bankTopY <= -drop) break;
                        BlockPos bp = ctx.world(lx + outDx * step, bankTopY, lz + outDz * step);
                        if (ctx.clip != null && !ctx.clip.isInside(bp.getX(), bp.getY(), bp.getZ())) continue;
                        BlockState curTop = ctx.level.getBlockState(bp);
                        if (curTop.getFluidState().isEmpty() && curTop.canBeReplaced()) {
                            ctx.setWorld(bp, Blocks.GRASS_BLOCK.defaultBlockState());
                            for (int by = bankTopY - 1; by >= -drop - 2; by--) {
                                BlockPos bd = ctx.world(lx + outDx * step, by, lz + outDz * step);
                                if (ctx.clip != null && !ctx.clip.isInside(bd)) break;
                                BlockState cs = ctx.level.getBlockState(bd);
                                if (!cs.canBeReplaced() && cs.getFluidState().isEmpty() && cs.isSolid()) break;
                                ctx.setWorld(bd, Blocks.DIRT.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }

        // 1b. If a building (>= 7x7, non-lot) sits on a >= 4-block downhill slope, turn the downhill
        //     under-floor into a real stone lower storey / cellar with doorway & framed windows!
        // Which wall is downhill, and whether there is room for a cellar, is decided from the generator's ground so
        // every chunk piece of the lot agrees (the drops measured above only see this piece's chunk).
        maxDropNorth = wallDrop(ctx, x0, z0, x1, z0);
        maxDropSouth = wallDrop(ctx, x0, z1, x1, z1);
        maxDropWest = wallDrop(ctx, x0, z0, x0, z1);
        maxDropEast = wallDrop(ctx, x1, z0, x1, z1);
        int deepest = Math.max(Math.max(maxDropNorth, maxDropSouth), Math.max(maxDropWest, maxDropEast));
        boolean allowLowerStorey = spanX >= 7 && spanZ >= 7
                && !ctx.lot.type().isTransportLot()
                && ctx.lot.type() != BuildingType.MARKET_STALL
                && ctx.lot.type() != BuildingType.QUAY
                && ctx.lot.type() != BuildingType.GUILD_HALL
                && ctx.lot.type() != BuildingType.SHABBY_SHED;
        if (allowLowerStorey && deepest >= 4) {
            int cellarFloorY = -4;
            // Hollow interior cellar room & floor
            for (int lz = z0 + 1; lz <= z1 - 1; lz++) {
                for (int lx = x0 + 1; lx <= x1 - 1; lx++) {
                    ctx.set(lx, cellarFloorY, lz, ctx.pal.foundationAlt());
                    for (int ly = cellarFloorY + 1; ly <= -1; ly++) {
                        ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
            // Wall the cellar through the recipe, not only the per-chunk foundation pass, so a window pane next to
            // a chunk border knows the wall beside it is there and joins to it.
            for (int ly = cellarFloorY; ly <= -1; ly++) {
                for (int lx = x0; lx <= x1; lx++) {
                    ctx.set(lx, ly, z0, ly == -1 ? ctx.pal.foundationAlt() : ctx.pal.foundationMain());
                    ctx.set(lx, ly, z1, ly == -1 ? ctx.pal.foundationAlt() : ctx.pal.foundationMain());
                }
                for (int lz = z0 + 1; lz <= z1 - 1; lz++) {
                    ctx.set(x0, ly, lz, ly == -1 ? ctx.pal.foundationAlt() : ctx.pal.foundationMain());
                    ctx.set(x1, ly, lz, ly == -1 ? ctx.pal.foundationAlt() : ctx.pal.foundationMain());
                }
            }
            // Pick the deepest downhill wall for the walk-out cellar door & flanking windows
            int midX = (x0 + x1) / 2;
            int midZ = (z0 + z1) / 2;
            // The front wall keeps the main door and its stoop, whose apron fill runs under it: the walk-out goes in
            // the deepest of the other three walls.
            maxDropNorth = -1;
            if (maxDropSouth >= maxDropNorth && maxDropSouth >= maxDropWest && maxDropSouth >= maxDropEast) {
                placeDoor(ctx, midX, cellarFloorY, z1, Direction.NORTH);
                openCellarDoor(ctx, midX, cellarFloorY, z1, 0, 1);
                if (spanX >= 9) {
                    placeWindow(ctx, x0 + 2, cellarFloorY + 2, z1, Direction.SOUTH, true, false);
                    placeWindow(ctx, x1 - 2, cellarFloorY + 2, z1, Direction.SOUTH, true, false);
                }
            } else if (maxDropNorth >= maxDropWest && maxDropNorth >= maxDropEast) {
                placeDoor(ctx, midX, cellarFloorY, z0, Direction.SOUTH);
                openCellarDoor(ctx, midX, cellarFloorY, z0, 0, -1);
                if (spanX >= 9) {
                    placeWindow(ctx, x0 + 2, cellarFloorY + 2, z0, Direction.NORTH, true, false);
                    placeWindow(ctx, x1 - 2, cellarFloorY + 2, z0, Direction.NORTH, true, false);
                }
            } else if (maxDropWest >= maxDropEast) {
                placeDoor(ctx, x0, cellarFloorY, midZ, Direction.EAST);
                openCellarDoor(ctx, x0, cellarFloorY, midZ, -1, 0);
                if (spanZ >= 9) {
                    placeWindow(ctx, x0, cellarFloorY + 2, z0 + 2, Direction.WEST, true, false);
                    placeWindow(ctx, x0, cellarFloorY + 2, z1 - 2, Direction.WEST, true, false);
                }
            } else {
                placeDoor(ctx, x1, cellarFloorY, midZ, Direction.WEST);
                openCellarDoor(ctx, x1, cellarFloorY, midZ, 1, 0);
                if (spanZ >= 9) {
                    placeWindow(ctx, x1, cellarFloorY + 2, z0 + 2, Direction.EAST, true, false);
                    placeWindow(ctx, x1, cellarFloorY + 2, z1 - 2, Direction.EAST, true, false);
                }
            }
            ctx.set(midX, -1, midZ, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            ctx.set(x0 + 1, cellarFloorY + 1, z0 + 1, Blocks.BARREL.defaultBlockState());
            ctx.set(x1 - 1, cellarFloorY + 1, z1 - 1, Blocks.BARREL.defaultBlockState());
        }

        // 2. Uphill stone retaining collar (1 block outside footprint where ground rises above lotY)
        for (int lz = z0 - 1; lz <= z1 + 1; lz++) {
            for (int lx = x0 - 1; lx <= x1 + 1; lx++) {
                boolean inside = lx >= x0 && lx <= x1 && lz >= z0 && lz <= z1;
                if (inside) continue;
                BlockPos rim = ctx.world(lx, 0, lz);
                if (ctx.clip != null && !ctx.clip.isInside(rim.getX(), rim.getY(), rim.getZ())) continue;
                for (int ly = 1; ly <= 5; ly++) {
                    BlockPos up = rim.above(ly);
                    if (ctx.clip != null && !ctx.clip.isInside(up)) continue;
                    BlockState st = ctx.level.getBlockState(up);
                    if (st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.STONE)) {
                        ctx.setWorld(up, ly == 1 ? ctx.pal.retainingWall() : ctx.pal.foundation(ctx.blockRng));
                    }
                }
                // Fill tiny 1-block gap right outside door/apron so stairs connect cleanly to soil
                if (lz == z0 - 1 && lx >= x0 + 1 && lx <= x1 - 1) {
                    BlockState cur = ctx.level.getBlockState(rim);
                    if (cur.canBeReplaced() || !cur.isSolid()) {
                        ctx.setWorld(rim, ctx.pal.foundationMain());
                        for (int dy = -1; dy >= -3; dy--) {
                            BlockPos d = rim.offset(0, dy, 0);
                            if (ctx.clip != null && !ctx.clip.isInside(d)) continue;
                            BlockState ds = ctx.level.getBlockState(d);
                            if (!ds.canBeReplaced() && ds.getFluidState().isEmpty() && ds.isSolid()) break;
                            ctx.setWorld(d, ctx.pal.foundationMain());
                        }
                    }
                }
            }
        }

        // 3. Never let the uphill bank (or the collar just laid) wall up the front door.
        cutDoorApproach(ctx, x0, z0, x1, z1);
    }

    /**
     * Keeps a walk-out cellar door open: the earth berm banked round a deep foundation used to bury it. Clears a
     * 3-wide, 2-high way out for two blocks and puts ground under it, stepping down to the natural ground.
     */
    private static void openCellarDoor(BuildCtx ctx, int lx, int floorY, int lz, int ox, int oz) {
        int sx = oz != 0 ? 1 : 0, sz = ox != 0 ? 1 : 0;
        for (int k = 1; k <= 2; k++) {
            for (int lat = -1; lat <= 1; lat++) {
                int px = lx + ox * k + sx * lat, pz = lz + oz * k + sz * lat;
                for (int ly = floorY + 1; ly <= floorY + 3; ly++) {
                    BlockState cur = ctx.plannedAt(px, ly, pz);
                    if (isBankBlock(ctx, cur) || cur.is(Blocks.GRASS_BLOCK) || cur.canBeReplaced()) {
                        ctx.set(px, ly, pz, Blocks.AIR.defaultBlockState());
                    }
                }
                BlockState under = ctx.plannedAt(px, floorY, pz);
                if (under.isAir() || under.canBeReplaced()) ctx.set(px, floorY, pz, Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
    }

    /**
     * When the ground outside the front door stands above the floor, cut a 3-wide notch out through the bank
     * with stone steps climbing to the natural ground, so the doorway always opens onto a walkable approach.
     */
    private static void cutDoorApproach(BuildCtx ctx, int x0, int z0, int x1, int z1) {
        int[] door = ctx.lot.type().doorOutsideLocal(ctx.lot.width(), ctx.lot.depth());
        int dx = door[0], dz = door[1];
        int ox, oz;
        Direction outLocal;
        if (dz < z0) { ox = 0; oz = -1; outLocal = Direction.NORTH; }
        else if (dz > z1) { ox = 0; oz = 1; outLocal = Direction.SOUTH; }
        else if (dx < x0) { ox = -1; oz = 0; outLocal = Direction.WEST; }
        else if (dx > x1) { ox = 1; oz = 0; outLocal = Direction.EAST; }
        else return;
        // Lateral axis across the doorway
        int lxStep = oz != 0 ? 1 : 0;
        int lzStep = ox != 0 ? 1 : 0;
        BlockState step = stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(outLocal), Half.BOTTOM);
        for (int k = 1; k <= 4; k++) {
            int cx = dx + ox * (k - 1);
            int cz = dz + oz * (k - 1);
            int bankTop = naturalTopAbove(ctx, cx, cz);
            if (bankTop < 0) continue; // outside this chunk pass; another pass handles it
            if (bankTop == 0) break;   // open ground from here on
            int stepY = Math.min(k, bankTop);
            for (int lat = -1; lat <= 1; lat++) {
                int px = cx + lxStep * lat, pz = cz + lzStep * lat;
                BlockPos colBase = ctx.world(px, 0, pz);
                if (ctx.clip != null && !ctx.clip.isInside(colBase.getX(), colBase.getY(), colBase.getZ())) continue;
                for (int ly = stepY + 1; ly <= stepY + 3; ly++) {
                    BlockState cur = ctx.level.getBlockState(ctx.world(px, ly, pz));
                    if (isBankBlock(ctx, cur) || cur.canBeReplaced()) ctx.set(px, ly, pz, Blocks.AIR.defaultBlockState());
                }
                for (int ly = 1; ly < stepY; ly++) {
                    BlockState cur = ctx.level.getBlockState(ctx.world(px, ly, pz));
                    if (cur.canBeReplaced()) ctx.set(px, ly, pz, ctx.pal.foundationMain());
                }
                ctx.set(px, stepY, pz, step);
            }
        }
    }

    /** Height (relative to the floor) of the highest natural bank block in the first 6 blocks above it; 0 if none, -1 outside the clip. */
    private static int naturalTopAbove(BuildCtx ctx, int lx, int lz) {
        BlockPos base = ctx.world(lx, 0, lz);
        if (ctx.clip != null && !ctx.clip.isInside(base.getX(), base.getY(), base.getZ())) return -1;
        for (int ly = 6; ly >= 1; ly--) {
            BlockState st = ctx.level.getBlockState(ctx.world(lx, ly, lz));
            if (isBankBlock(ctx, st)) return ly;
        }
        return 0;
    }

    private static boolean isBankBlock(BuildCtx ctx, BlockState st) {
        if (st.isAir() || !st.getFluidState().isEmpty()) return false;
        return st.is(net.minecraft.tags.BlockTags.DIRT) || st.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                || st.is(net.minecraft.tags.BlockTags.SAND) || st.is(Blocks.GRAVEL) || st.is(Blocks.SNOW_BLOCK)
                || st.is(Blocks.SANDSTONE) || st.is(Blocks.RED_SANDSTONE) || st.is(Blocks.CLAY)
                || st.is(net.minecraft.tags.BlockTags.TERRACOTTA)
                || st.is(ctx.pal.retainingWall().getBlock()) || st.is(ctx.pal.foundationMain().getBlock())
                || st.is(ctx.pal.foundationAlt().getBlock());
    }

    /** Places a standing oak sign with two lines of placeholder text (for Guild Hall / Transport reserved lots). */
    public static void placeLabelSign(BuildCtx ctx, int lx, int y, int lz, Direction localFacing, String line1, String line2) {
        BlockPos p = ctx.world(lx, y, lz);
        if (ctx.clip != null && !ctx.clip.isInside(p)) return;
        int rot = switch (ctx.worldDir(localFacing)) {
            case SOUTH -> 0;
            case WEST -> 4;
            case NORTH -> 8;
            case EAST -> 12;
            default -> 0;
        };
        ctx.level.setBlock(p, Blocks.OAK_SIGN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, rot), ctx.flags);
        if (ctx.level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign
                && sign.getLevel() != null) {
            // In worldgen ProtoChunks sign.getLevel() is null; SignBlockEntity.setText -> markUpdated() NPEs without it.
            net.minecraft.world.level.block.entity.SignText text = new net.minecraft.world.level.block.entity.SignText()
                    .setMessage(0, net.minecraft.network.chat.Component.literal(line1))
                    .setMessage(1, net.minecraft.network.chat.Component.literal(line2));
            sign.setText(text, true);
            sign.setChanged();
        }
    }

    // ------------------------------------------------------------------ 2. Floors & Timber-Framed Walls

    public static void buildFloor(BuildCtx ctx, int x0, int z0, int x1, int z1, int y, BlockState floorState) {
        for (int lz = z0; lz <= z1; lz++) {
            for (int lx = x0; lx <= x1; lx++) {
                boolean edge = lx == x0 || lx == x1 || lz == z0 || lz == z1;
                ctx.set(lx, y, lz, edge ? ctx.pal.foundation(ctx.rng) : floorState);
            }
        }
    }

    /**
     * Builds a timber-framed storey: corner logs, intermediate posts, stone plinth on ground floor,
     * plaster/plank wall infill, and a horizontal timber beam ring at top.
     */
    public static void buildTimberFramedStorey(BuildCtx ctx, int x0, int z0, int x1, int z1,
                                               int yFloor, int wallHeight, boolean groundPlinth,
                                               BlockState infillState) {
        int yTop = yFloor + wallHeight;
        BlockState vertLog = ctx.pal.frameLog();
        BlockState beamX = logAxis(ctx.pal.trimLog(), ctx.worldAxis(Direction.Axis.X));
        BlockState beamZ = logAxis(ctx.pal.trimLog(), ctx.worldAxis(Direction.Axis.Z));

        for (int ly = yFloor + 1; ly <= yTop; ly++) {
            for (int lz = z0; lz <= z1; lz++) {
                for (int lx = x0; lx <= x1; lx++) {
                    boolean onX = lx == x0 || lx == x1;
                    boolean onZ = lz == z0 || lz == z1;
                    if (!onX && !onZ) {
                        if (ly < yTop) ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean corner = onX && onZ;
                    boolean midPost = (!corner) && ((onZ && (lx - x0) % 4 == 0 && x1 - lx >= 2)
                            || (onX && (lz - z0) % 4 == 0 && z1 - lz >= 2));

                    if (corner || midPost) {
                        ctx.set(lx, ly, lz, vertLog);
                    } else if (ly == yTop) {
                        ctx.set(lx, ly, lz, onZ ? beamX : beamZ);
                    } else if (groundPlinth && ly == yFloor + 1) {
                        ctx.set(lx, ly, lz, ctx.pal.foundation(ctx.rng));
                    } else {
                        ctx.set(lx, ly, lz, infillState);
                    }
                }
            }
        }
    }

    /** Adds upside-down stair corbels under a jettied (1-block overhanging) upper floor. */
    public static void buildJettyCorbels(BuildCtx ctx, int x0, int z0, int x1, int z1, int yCorbel) {
        for (int lx = x0; lx <= x1; lx++) {
            ctx.set(lx, yCorbel, z0, stair(ctx.pal.roofStairsA(), ctx.worldDir(Direction.SOUTH), Half.TOP));
            ctx.set(lx, yCorbel, z1, stair(ctx.pal.roofStairsA(), ctx.worldDir(Direction.NORTH), Half.TOP));
        }
        for (int lz = z0 + 1; lz < z1; lz++) {
            ctx.set(x0, yCorbel, lz, stair(ctx.pal.roofStairsA(), ctx.worldDir(Direction.EAST), Half.TOP));
            ctx.set(x1, yCorbel, lz, stair(ctx.pal.roofStairsA(), ctx.worldDir(Direction.WEST), Half.TOP));
        }
    }

    // ------------------------------------------------------------------ 3. Roofs (Gable, Hip, Dormers, Chimneys)

    /**
     * Pitched gable roof with 1-block overhangs, contrasting gable trim stairs, ridge cap,
     * and plaster/plank gable triangles.
     */
    public static void buildGableRoof(BuildCtx ctx, int x0, int z0, int x1, int z1, int yBase,
                                      boolean ridgeAlongX, boolean altMaterial, BlockState gableWall) {
        if (ctx.pal.isTemple()) {
            closeWallTopCourse(ctx, x0, z0, x1, z1, yBase, true, null);
            TempleBuildings.houseRoof(ctx, x0, z0, x1, z1, yBase, altMaterial);
            return;
        }
        Block stairs = altMaterial ? ctx.pal.roofStairsB() : ctx.pal.roofStairsA();
        Block slab = altMaterial ? ctx.pal.roofSlabB() : ctx.pal.roofSlabA();
        Block trimStairs = ctx.pal.roofTrimStairs();
        Block trimSlab = ctx.pal.roofTrimSlab();

        // The first roof course sits on the overhang, one block outside the walls, so the wall line at yBase was
        // left open: a dark gap between the wall-top beam and the gable (owner playtest 2026-12-14, "roofs one
        // lift up"). Close that course before the slopes go on.
        closeWallTopCourse(ctx, x0, z0, x1, z1, yBase, ridgeAlongX, gableWall);

        if (ridgeAlongX) {
            int span = z1 - z0 + 1;
            int half = span / 2;
            // half + 1: an odd span needs one more course, the ridge slab over the middle column. Stopping at half
            // left that column open along the whole roof (owner playtest: "top middle strip of houses").
            for (int step = 0; step <= half + 1; step++) {
                int y = yBase + step;
                int zMin = z0 - 1 + step;
                int zMax = z1 + 1 - step;
                if (zMin > zMax) break;

                for (int lx = x0 - 1; lx <= x1 + 1; lx++) {
                    boolean trimEdge = (lx == x0 - 1 || lx == x1 + 1);
                    Block useStair = trimEdge ? trimStairs : stairs;
                    Block useSlab = trimEdge ? trimSlab : slab;
                    if (zMin == zMax) {
                        ctx.set(lx, y, zMin, useSlab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                    } else {
                        ctx.set(lx, y, zMin, stair(useStair, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
                        ctx.set(lx, y, zMax, stair(useStair, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
                    }
                }
                // Fill gable end walls inside the triangle
                if (step > 0 && zMin + 1 <= zMax - 1) {
                    for (int lz = zMin + 1; lz <= zMax - 1; lz++) {
                        ctx.set(x0, y, lz, gableWall);
                        ctx.set(x1, y, lz, gableWall);
                        // Clear attic air inside
                        for (int lx = x0 + 1; lx <= x1 - 1; lx++) {
                            ctx.set(lx, y, lz, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
            if (ctx.pal.isNordic()) NordicBuildings.ridgeEnds(ctx, x0 - 1, (z0 + z1) / 2, x1 + 1, (z0 + z1) / 2, yBase + half + 1, true);
        } else {
            int span = x1 - x0 + 1;
            int half = span / 2;
            // half + 1: an odd span needs one more course, the ridge slab over the middle column. Stopping at half
            // left that column open along the whole roof (owner playtest: "top middle strip of houses").
            for (int step = 0; step <= half + 1; step++) {
                int y = yBase + step;
                int xMin = x0 - 1 + step;
                int xMax = x1 + 1 - step;
                if (xMin > xMax) break;

                for (int lz = z0 - 1; lz <= z1 + 1; lz++) {
                    boolean trimEdge = (lz == z0 - 1 || lz == z1 + 1);
                    Block useStair = trimEdge ? trimStairs : stairs;
                    Block useSlab = trimEdge ? trimSlab : slab;
                    if (xMin == xMax) {
                        ctx.set(xMin, y, lz, useSlab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                    } else {
                        ctx.set(xMin, y, lz, stair(useStair, ctx.worldDir(Direction.EAST), Half.BOTTOM));
                        ctx.set(xMax, y, lz, stair(useStair, ctx.worldDir(Direction.WEST), Half.BOTTOM));
                    }
                }
                if (step > 0 && xMin + 1 <= xMax - 1) {
                    for (int lx = xMin + 1; lx <= xMax - 1; lx++) {
                        ctx.set(lx, y, z0, gableWall);
                        ctx.set(lx, y, z1, gableWall);
                        for (int lz = z0 + 1; lz <= z1 - 1; lz++) {
                            ctx.set(lx, y, lz, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
            if (ctx.pal.isNordic()) NordicBuildings.ridgeEnds(ctx, (x0 + x1) / 2, z0 - 1, (x0 + x1) / 2, z1 + 1, yBase + half + 1, false);
        }
    }

    /**
     * Fills the wall line at a roof's first course: gable infill on the two gable ends (when {@code gableWall} is
     * given) and a trim beam along the eaves. Interior blocks are left alone.
     */
    private static void closeWallTopCourse(BuildCtx ctx, int x0, int z0, int x1, int z1, int y,
                                           boolean ridgeAlongX, @Nullable BlockState gableWall) {
        BlockState beamX = logAxis(ctx.pal.trimLog(), ctx.worldAxis(Direction.Axis.X));
        BlockState beamZ = logAxis(ctx.pal.trimLog(), ctx.worldAxis(Direction.Axis.Z));
        BlockState post = ctx.pal.frameLog();
        for (int lx = x0; lx <= x1; lx++) {
            boolean gableEnd = !ridgeAlongX && gableWall != null && lx > x0 && lx < x1;
            BlockState s = gableEnd ? gableWall : (lx == x0 || lx == x1) ? post : beamX;
            setIfOpen(ctx, lx, y, z0, s);
            setIfOpen(ctx, lx, y, z1, s);
        }
        for (int lz = z0 + 1; lz < z1; lz++) {
            BlockState s = ridgeAlongX && gableWall != null ? gableWall : beamZ;
            setIfOpen(ctx, x0, y, lz, s);
            setIfOpen(ctx, x1, y, lz, s);
        }
    }

    /** Sets only where nothing solid stands yet, so a wall that already reaches the roof keeps its top beam. */
    private static void setIfOpen(BuildCtx ctx, int lx, int ly, int lz, BlockState state) {
        BlockState cur = ctx.get(lx, ly, lz);
        if (cur.isAir() || cur.canBeReplaced()) ctx.set(lx, ly, lz, state);
    }

    /** Four-sided hipped roof with 1-block overhang and slab ridge cap. */
    public static void buildHipRoof(BuildCtx ctx, int x0, int z0, int x1, int z1, int yBase, boolean altMaterial) {
        Block stairs = altMaterial ? ctx.pal.roofStairsB() : ctx.pal.roofStairsA();
        Block slab = altMaterial ? ctx.pal.roofSlabB() : ctx.pal.roofSlabA();

        closeWallTopCourse(ctx, x0, z0, x1, z1, yBase, true, null);
        if (ctx.pal.isTemple()) {
            TempleBuildings.houseRoof(ctx, x0, z0, x1, z1, yBase, altMaterial);
            return;
        }

        int step = 0;
        while (true) {
            int ax = x0 - 1 + step;
            int bx = x1 + 1 - step;
            int az = z0 - 1 + step;
            int bz = z1 + 1 - step;
            int y = yBase + step;
            if (ax > bx || az > bz) break;

            if (ax == bx || az == bz) {
                for (int lz = az; lz <= bz; lz++) {
                    for (int lx = ax; lx <= bx; lx++) {
                        ctx.set(lx, y, lz, slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                    }
                }
                break;
            }
            for (int lx = ax; lx <= bx; lx++) {
                ctx.set(lx, y, az, stair(stairs, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
                ctx.set(lx, y, bz, stair(stairs, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            }
            for (int lz = az + 1; lz < bz; lz++) {
                ctx.set(ax, y, lz, stair(stairs, ctx.worldDir(Direction.EAST), Half.BOTTOM));
                ctx.set(bx, y, lz, stair(stairs, ctx.worldDir(Direction.WEST), Half.BOTTOM));
            }
            step++;
        }
    }

    /**
     * Builds a circular/octagonal stone drum crowned by a weathered green copper or dark slate dome
     * (never blue wool) topped with a glazed lantern cupola and finial (DESIGN-DOCUMENT §15b).
     * TODO(claude-art): polish dome cornice moulding, rib trim, and lantern cupola finial.
     */
    public static void buildDome(BuildCtx ctx, int cx, int cz, int yDrumBase, int radius, boolean weatheredCopper) {
        BlockState domeFull = weatheredCopper
                ? Blocks.WEATHERED_CUT_COPPER.defaultBlockState()
                : Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState domeAccent = weatheredCopper
                ? Blocks.OXIDIZED_CUT_COPPER.defaultBlockState()
                : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState domeRib = weatheredCopper
                ? Blocks.WEATHERED_COPPER.defaultBlockState()
                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState domeSlab = (weatheredCopper
                ? Blocks.WEATHERED_CUT_COPPER_SLAB
                : Blocks.DEEPSLATE_TILE_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState drumStone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState drumTrim = Blocks.POLISHED_ANDESITE.defaultBlockState();

        // 1. Circular clerestory drum (3 blocks tall) with vertical windows
        int drumH = 3;
        for (int dy = 0; dy < drumH; dy++) {
            int y = yDrumBase + dy;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    double d = Math.hypot(dx, dz);
                    if (d > radius + 0.35) continue;
                    if (d < radius - 1.15) {
                        ctx.set(cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean cardinal = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                    boolean diag = Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1;
                    if (dy == 1 && (cardinal || diag) && !(Math.abs(dx) == 0 && Math.abs(dz) == 0)) {
                        ctx.set(cx + dx, y, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                    } else if (dy == drumH - 1) {
                        ctx.set(cx + dx, y, cz + dz, drumTrim);
                    } else {
                        ctx.set(cx + dx, y, cz + dz, drumStone);
                    }
                }
            }
        }

        // 2. Curved hemispherical dome shell rising above the drum
        int yDomeBase = yDrumBase + drumH;
        int domeH = radius + 1;
        for (int dy = 0; dy <= domeH; dy++) {
            double t = (double) dy / domeH;
            double rOuter = radius * Math.cos(t * (Math.PI * 0.46));
            double rInner = Math.max(0.0, rOuter - 1.35);
            int y = yDomeBase + dy;
            int ri = (int) Math.ceil(rOuter) + 1;
            for (int dz = -ri; dz <= ri; dz++) {
                for (int dx = -ri; dx <= ri; dx++) {
                    double d = Math.hypot(dx, dz);
                    if (d > rOuter + 0.35) continue;
                    if (d < rInner && dy < domeH - 1) {
                        ctx.set(cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean onRib = dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz);
                    BlockState mat = onRib ? domeRib
                            : (((dx + dz + dy) & 3) == 0 ? domeAccent : domeFull);
                    if (dy == domeH && d <= 2.2) {
                        ctx.set(cx + dx, y, cz + dz, domeSlab);
                    } else {
                        ctx.set(cx + dx, y, cz + dz, mat);
                    }
                }
            }
        }

        // 3. Crown lantern cupola + glowing core + spire finial
        int yCup = yDomeBase + domeH;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                boolean center = dx == 0 && dz == 0;
                ctx.set(cx + dx, yCup, cz + dz, drumTrim);
                if (corner) {
                    ctx.set(cx + dx, yCup + 1, cz + dz, Blocks.STONE_BRICK_WALL.defaultBlockState());
                    ctx.set(cx + dx, yCup + 2, cz + dz, Blocks.STONE_BRICK_WALL.defaultBlockState());
                } else if (center) {
                    ctx.set(cx, yCup + 1, cz, Blocks.SEA_LANTERN.defaultBlockState());
                    ctx.set(cx, yCup + 2, cz, Blocks.LANTERN.defaultBlockState());
                } else {
                    ctx.set(cx + dx, yCup + 1, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                    ctx.set(cx + dx, yCup + 2, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                }
                ctx.set(cx + dx, yCup + 3, cz + dz, corner ? domeSlab : domeFull);
            }
        }
        ctx.set(cx, yCup + 4, cz, weatheredCopper
                ? Blocks.WEATHERED_CUT_COPPER.defaultBlockState()
                : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        ctx.set(cx, yCup + 5, cz, Blocks.IRON_BARS.defaultBlockState());
        ctx.set(cx, yCup + 6, cz, Blocks.LANTERN.defaultBlockState());
    }

    /**
     * Builds a 4x4 projecting corner turret on corbels rising one storey above a tenement roof,
     * topped with a steep copper or dark-slate spire (DESIGN-DOCUMENT §15b).
     * TODO(claude-art): polish turret brackets, window mullions, and finial spire.
     */
    public static void buildCornerTurret(BuildCtx ctx, int x0, int z0, int yStart, int yRoofBase, boolean weatheredCopper) {
        int x1 = x0 + 3;
        int z1 = z0 + 3;
        int yTop = yRoofBase + 5;
        BlockState wall = ctx.pal.wallPlaster();
        BlockState cornerStone = Blocks.STONE_BRICKS.defaultBlockState();
        Block roofStair = weatheredCopper ? Blocks.WEATHERED_CUT_COPPER_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS;
        BlockState roofFull = weatheredCopper
                ? Blocks.WEATHERED_CUT_COPPER.defaultBlockState()
                : Blocks.DEEPSLATE_TILES.defaultBlockState();

        // Stone corbel base under turret
        for (int lz = z0; lz <= z1; lz++) {
            for (int lx = x0; lx <= x1; lx++) {
                ctx.set(lx, yStart - 1, lz, Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }
        // Turret shaft with windows on each upper storey
        // Bands sit on the storey floors (the corbel at yStart - 1 is the first), so the turret reads as a
        // bay of each room: its two inner faces stay open below the roof instead of walling off a sealed cell.
        for (int ly = yStart; ly <= yTop; ly++) {
            int rel = ly - (yStart - 1);
            boolean band = rel % 4 == 0 || ly == yTop;
            for (int lz = z0; lz <= z1; lz++) {
                for (int lx = x0; lx <= x1; lx++) {
                    boolean edge = lx == x0 || lx == x1 || lz == z0 || lz == z1;
                    boolean corner = (lx == x0 || lx == x1) && (lz == z0 || lz == z1);
                    if (!edge) {
                        ctx.set(lx, ly, lz, band ? ctx.pal.upperPlanks() : Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean innerFace = !corner && (lx == x0 || lz == z1) && ly < yRoofBase;
                    if (innerFace) {
                        ctx.set(lx, ly, lz, band ? ctx.pal.upperPlanks() : Blocks.AIR.defaultBlockState());
                    } else if (corner) {
                        ctx.set(lx, ly, lz, cornerStone);
                    } else if (band) {
                        ctx.set(lx, ly, lz, Blocks.POLISHED_ANDESITE.defaultBlockState());
                    } else if (rel % 4 == 2) {
                        ctx.set(lx, ly, lz, Blocks.GLASS_PANE.defaultBlockState());
                    } else {
                        ctx.set(lx, ly, lz, wall);
                    }
                }
            }
            if (rel % 4 == 3) {
                hangLantern(ctx, x0 + 1, ly, z0 + 1);
            }
        }
        // Steep pointed spire roof
        for (int lz = z0 - 1; lz <= z1 + 1; lz++) {
            for (int lx = x0 - 1; lx <= x1 + 1; lx++) {
                boolean rim = lx == x0 - 1 || lx == x1 + 1 || lz == z0 - 1 || lz == z1 + 1;
                if (!rim) continue;
                Direction d = (lz == z0 - 1) ? Direction.SOUTH
                        : (lz == z1 + 1 ? Direction.NORTH : (lx == x0 - 1 ? Direction.EAST : Direction.WEST));
                ctx.set(lx, yTop + 1, lz, stair(roofStair, ctx.worldDir(d), Half.BOTTOM));
            }
        }
        for (int lz = z0; lz <= z1; lz++) {
            for (int lx = x0; lx <= x1; lx++) {
                ctx.set(lx, yTop + 2, lz, roofFull);
            }
        }
        for (int lz = z0 + 1; lz <= z1 - 1; lz++) {
            for (int lx = x0 + 1; lx <= x1 - 1; lx++) {
                ctx.set(lx, yTop + 3, lz, roofFull);
                ctx.set(lx, yTop + 4, lz, roofFull);
            }
        }
        ctx.set(x0 + 1, yTop + 5, z0 + 1, Blocks.IRON_BARS.defaultBlockState());
        ctx.set(x0 + 1, yTop + 6, z0 + 1, Blocks.LANTERN.defaultBlockState());
    }

    /** Small front dormer window punched through a gable roof slope. */
    public static void addDormer(BuildCtx ctx, int cx, int yBase, int zFront) {
        if (ctx.pal.isTemple()) return; // the swept roofs have none
        ctx.set(cx - 1, yBase + 1, zFront, ctx.pal.wallPlaster());
        ctx.set(cx + 1, yBase + 1, zFront, ctx.pal.wallPlaster());
        ctx.set(cx, yBase + 1, zFront, Blocks.GLASS_PANE.defaultBlockState());
        ctx.set(cx - 1, yBase + 2, zFront, stair(ctx.pal.roofTrimStairs(), ctx.worldDir(Direction.EAST), Half.BOTTOM));
        ctx.set(cx + 1, yBase + 2, zFront, stair(ctx.pal.roofTrimStairs(), ctx.worldDir(Direction.WEST), Half.BOTTOM));
        ctx.set(cx, yBase + 2, zFront, ctx.pal.roofTrimSlab().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        ctx.set(cx, yBase + 2, zFront + 1, ctx.pal.roofTrimSlab().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
    }

    /** Stone/brick chimney rising through the roof with a tucked smoking campfire cap. */
    public static void addChimney(BuildCtx ctx, int lx, int lz, int yStart, int yTop) {
        for (int y = yStart; y <= yTop; y++) {
            ctx.set(lx, y, lz, y >= yTop - 1 ? ctx.pal.chimneyWall() : ctx.pal.chimneyBlock());
        }
        ctx.set(lx, yTop + 1, lz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        // Wrap campfire collar with trapdoors so smoke rises cleanly
        for (Direction d : Direction.Plane.HORIZONTAL) {
            ctx.set(lx + d.getStepX(), yTop + 1, lz + d.getStepZ(),
                    ctx.pal.shutterTrapdoor().defaultBlockState()
                            .setValue(TrapDoorBlock.FACING, ctx.worldDir(d))
                            .setValue(TrapDoorBlock.OPEN, true));
        }
    }

    // ------------------------------------------------------------------ 4. Doors, Windows, Shutters, Porches, Gardens

    public static void placeDoor(BuildCtx ctx, int lx, int yFloor, int lz, Direction localFacing) {
        Direction dir = ctx.worldDir(localFacing);
        BlockState lower = ctx.pal.doorBlock().defaultBlockState()
                .setValue(DoorBlock.FACING, dir)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        ctx.set(lx, yFloor + 1, lz, lower);
        ctx.set(lx, yFloor + 2, lz, upper);
        // Step stair outside door if approaching from outside
        int ox = lx + localFacing.getOpposite().getStepX();
        int oz = lz + localFacing.getOpposite().getStepZ();
        ctx.set(ox, yFloor, oz, stair(ctx.pal.stairStepBlock(), dir, Half.BOTTOM));
    }

    /** Places a glass-pane window with optional trapdoor shutters and flower window box. */
    public static void placeWindow(BuildCtx ctx, int lx, int y, int lz, Direction outwardLocal,
                                   boolean shutters, boolean flowerBox) {
        if (ctx.pal.isTemple()) { // paper lattice, with no shutters to hang on it
            ctx.set(lx, y, lz, TempleBuildings.lattice());
            return;
        }
        ctx.set(lx, y, lz, Blocks.GLASS_PANE.defaultBlockState());
        ctx.markWindow(lx, y, lz);
        int ox = lx + outwardLocal.getStepX();
        int oz = lz + outwardLocal.getStepZ();
        if (flowerBox) {
            // A thin sill shelf under the window with a potted flower on it. The old box was a bare dirt cube with
            // a trapdoor a block out, which looked odd and floated on upper floors (owner playtest 2026-12-19).
            // Only where both spots are open: a porch post or step already standing there wins.
            if (open(ctx.plannedAt(ox, y - 1, oz)) && open(ctx.plannedAt(ox, y, oz))) {
                ctx.markWindowDecor(lx, y, lz, ox, y - 1, oz);
                ctx.markWindowDecor(lx, y, lz, ox, y, oz);
                ctx.set(ox, y - 1, oz, ctx.pal.shutterTrapdoor().defaultBlockState()
                        .setValue(TrapDoorBlock.FACING, ctx.worldDir(outwardLocal.getOpposite()))
                        .setValue(TrapDoorBlock.HALF, Half.TOP)
                        .setValue(TrapDoorBlock.OPEN, false));
                // Its own dice: whether the spot is open is read from the ground, which two chunk pieces of one house can see
                // differently, and drawing from ctx.rng here gave such a house two roofs (2026-12-26).
                RandomSource pot = RandomSource.create(ctx.lot.variantSeed() ^ ctx.world(ox, y, oz).asLong());
                ctx.set(ox, y, oz, pottedFlower(pot.nextBoolean() ? ctx.pal.flowerA() : ctx.pal.flowerB(), pot));
            }
        }
        if (shutters) {
            // Shutters hang only on open air: one used to replace a porch post or the porch lantern.
            for (Direction side : new Direction[]{outwardLocal.getCounterClockWise(), outwardLocal.getClockWise()}) {
                int sx = ox + side.getStepX(), sz = oz + side.getStepZ();
                if (!open(ctx.plannedAt(sx, y, sz))) continue;
                ctx.markWindowDecor(lx, y, lz, sx, y, sz);
                ctx.set(sx, y, sz, ctx.pal.shutterTrapdoor().defaultBlockState()
                        .setValue(TrapDoorBlock.FACING, ctx.worldDir(outwardLocal))
                        .setValue(TrapDoorBlock.OPEN, true));
            }
        }
    }

    private static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    private static final Block[] POTTED = {Blocks.POTTED_POPPY, Blocks.POTTED_DANDELION, Blocks.POTTED_CORNFLOWER,
            Blocks.POTTED_AZURE_BLUET, Blocks.POTTED_RED_TULIP, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_ALLIUM};

    /** The potted form of a palette flower, or a common potted flower when that one has no pot form. */
    static BlockState pottedFlower(BlockState flower, RandomSource rng) {
        for (Block b : POTTED) {
            if (b instanceof FlowerPotBlock pot && pot.getPotted() == flower.getBlock()) return b.defaultBlockState();
        }
        return POTTED[rng.nextInt(POTTED.length)].defaultBlockState();
    }

    /** Small covered front porch with wooden posts, slab awning, and hanging lantern. */
    public static void addPorch(BuildCtx ctx, int x0, int x1, int zPorch, int yFloor) {
        for (int lx = x0; lx <= x1; lx++) {
            ctx.set(lx, yFloor, zPorch, ctx.pal.floorPlanks());
            ctx.set(lx, yFloor + 3, zPorch, ctx.pal.roofSlabA().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            // Support posts on porch corners
            if (lx == x0 || lx == x1) {
                ctx.set(lx, yFloor + 1, zPorch, ctx.pal.fenceBlock().defaultBlockState());
                ctx.set(lx, yFloor + 2, zPorch, ctx.pal.fenceBlock().defaultBlockState());
            }
            // Ground under porch
            for (int dy = -1; dy >= -6; dy--) {
                BlockPos down = ctx.world(lx, yFloor + dy, zPorch);
                if (ctx.clip != null && !ctx.clip.isInside(down)) continue;
                BlockState cur = ctx.level.getBlockState(down);
                if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                ctx.setWorld(down, ctx.pal.foundationMain());
            }
        }
        int mid = (x0 + x1) / 2;
        // The lantern sits on top of the corner post. Hung from the porch roof it was at head height, and over the
        // middle of the porch it often hung right in the doorway (owner playtest 2026-12-14).
        ctx.set(x1, yFloor + 2, zPorch, Blocks.LANTERN.defaultBlockState());
        ctx.markers.porchSpot = ctx.world(mid, yFloor + 1, zPorch);
    }

    /** Small fenced side garden with flowers and a bench perch. */
    public static void addSideGarden(BuildCtx ctx, int x0, int z0, int x1, int z1, int yFloor) {
        for (int lz = z0; lz <= z1; lz++) {
            for (int lx = x0; lx <= x1; lx++) {
                boolean border = lx == x0 || lx == x1 || lz == z0 || lz == z1;
                ctx.set(lx, yFloor, lz, Blocks.GRASS_BLOCK.defaultBlockState());
                if (border) {
                    if (!(lz == z0 && lx == (x0 + x1) / 2)) {
                        ctx.set(lx, yFloor + 1, lz, ctx.pal.fenceBlock().defaultBlockState());
                    }
                } else if (ctx.rng.nextInt(3) == 0) {
                    ctx.set(lx, yFloor + 1, lz, ctx.rng.nextBoolean() ? ctx.pal.flowerA() : ctx.pal.flowerB());
                }
            }
        }
    }

    // ------------------------------------------------------------------ 5. Interiors & Furniture

    public static void placeBed(BuildCtx ctx, int lx, int y, int lz, Direction localFootToHead, Block bedBlock) {
        Direction dir = ctx.worldDir(localFootToHead);
        BlockState foot = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, dir)
                .setValue(BedBlock.PART, BedPart.FOOT);
        BlockState head = bedBlock.defaultBlockState()
                .setValue(BedBlock.FACING, dir)
                .setValue(BedBlock.PART, BedPart.HEAD);
        ctx.set(lx, y, lz, foot);
        ctx.set(lx + localFootToHead.getStepX(), y, lz + localFootToHead.getStepZ(), head);
        ctx.markers.beds.add(ctx.world(lx, y, lz).immutable());
    }

    /** A dining table (joins with the table next to it into one long top; see {@link BuildCtx#finish()}). */
    public static void placeTable(BuildCtx ctx, int lx, int y, int lz) {
        ctx.set(lx, y, lz, com.projectzero.registry.ModFurniture.DINING_TABLE.get().defaultBlockState());
    }

    /** A wooden chair; {@code localFacing} is the way the sitter looks (toward the table, the altar, the street). */
    public static void placeChair(BuildCtx ctx, int lx, int y, int lz, Direction localFacing) {
        ctx.set(lx, y, lz, com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(localFacing)));
    }

    /** A cushioned armchair; {@code localFacing} is the way the sitter looks. */
    public static void placeArmchair(BuildCtx ctx, int lx, int y, int lz, Direction localFacing) {
        ctx.set(lx, y, lz, com.projectzero.registry.ModFurniture.CUSHIONED_ARMCHAIR.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(localFacing)));
    }

    /** A writing desk; {@code localFacing} is the side with the drawers, where the writer sits. */
    public static void placeDesk(BuildCtx ctx, int lx, int y, int lz, Direction localFacing) {
        ctx.set(lx, y, lz, com.projectzero.registry.ModFurniture.WRITING_DESK.get().defaultBlockState()
                .setValue(com.projectzero.furniture.DeskBlock.FACING, ctx.worldDir(localFacing)));
    }

    /** A desk against a wall with a chair pulled up to it: {@code localFacing} points from the desk to the chair. */
    public static void placeDeskWithChair(BuildCtx ctx, int lx, int y, int lz, Direction localFacing) {
        placeDesk(ctx, lx, y, lz, localFacing);
        placeChair(ctx, lx + localFacing.getStepX(), y, lz + localFacing.getStepZ(), localFacing.getOpposite());
    }

    public static void placeHearth(BuildCtx ctx, int lx, int y, int lz, Direction localOpenSide) {
        ctx.set(lx, y, lz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        ctx.set(lx, y + 1, lz, Blocks.AIR.defaultBlockState());
        ctx.set(lx, y + 2, lz, stair(ctx.pal.stairStepBlock(), ctx.worldDir(localOpenSide.getOpposite()), Half.TOP));
    }

    public static void placeInteriorLadder(BuildCtx ctx, int lx, int zWall, int yBottom, int yTop, Direction localFacing) {
        Direction d = ctx.worldDir(localFacing);
        for (int y = yBottom; y <= yTop; y++) {
            ctx.set(lx, y, zWall, Blocks.LADDER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d));
        }
    }

    public static void placeWaypointStone(BuildCtx ctx, int lx, int y, int lz) {
        ctx.set(lx, y, lz, ModBlocks.WAYPOINT_STONE.get().defaultBlockState());
        ctx.markers.waypoints.add(ctx.world(lx, y, lz).immutable());
    }

    public static void hangLantern(BuildCtx ctx, int lx, int y, int lz) {
        ctx.set(lx, y, lz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    public static Block randomBedColor(RandomSource rng) {
        return switch (rng.nextInt(5)) {
            case 0 -> Blocks.RED_BED;
            case 1 -> Blocks.BLUE_BED;
            case 2 -> Blocks.GREEN_BED;
            case 3 -> Blocks.BROWN_BED;
            default -> Blocks.WHITE_BED;
        };
    }

    public static BlockState stair(Block stairBlock, Direction facing, Half half) {
        return stairBlock.defaultBlockState()
                .setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, half);
    }

    public static BlockState logAxis(BlockState logState, Direction.Axis axis) {
        if (logState.hasProperty(RotatedPillarBlock.AXIS)) {
            return logState.setValue(RotatedPillarBlock.AXIS, axis);
        }
        return logState;
    }
}
