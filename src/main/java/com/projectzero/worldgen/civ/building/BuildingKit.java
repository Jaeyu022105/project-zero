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
        public final int flags;
        public final LotMarkers markers;

        public BuildCtx(LevelAccessor level, SettlementPlan.BuildingLot lot, BiomeCivPalette pal,
                        @Nullable BoundingBox clip, RandomSource rng) {
            this.level = level;
            this.lot = lot;
            this.pal = pal;
            this.clip = clip;
            this.rng = rng;
            this.flags = clip == null ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS;
            this.markers = new LotMarkers();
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

        public void set(int lx, int ly, int lz, BlockState state) {
            BlockPos p = world(lx, ly, lz);
            if (clip != null && !clip.isInside(p)) return;
            level.setBlock(p, state, flags);
        }

        public void setWorld(BlockPos p, BlockState state) {
            if (clip != null && !clip.isInside(p)) return;
            level.setBlock(p, state, flags);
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

    // ------------------------------------------------------------------ 1. Terrain-blending foundations

    /**
     * Grounds a building onto sloped terrain without flattening the surrounding town:
     * <ul>
     *   <li>Extends a solid stone/cobble foundation downward from {@code ly = -1} to solid earth on slopes.</li>
     *   <li>Clears only the building's air envelope (never wipes trees outside the lot).</li>
     *   <li>Builds a mossy/cobble retaining wall where uphill ground meets the lot's back/side edge.</li>
     * </ul>
     */
    public static void prepareLotFoundation(BuildCtx ctx, int x0, int z0, int x1, int z1, int clearHeight) {
        // 1. Foundation piers & stepped plinth downward under the building footprint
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

                // Step stone foundation down to real solid ground (max 10 blocks deep)
                boolean edge = lx == x0 || lx == x1 || lz == z0 || lz == z1;
                for (int dy = -1; dy >= -10; dy--) {
                    BlockPos down = base.offset(0, dy, 0);
                    if (ctx.clip != null && !ctx.clip.isInside(down)) continue;
                    BlockState cur = ctx.level.getBlockState(down);
                    if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                    BlockState fill = edge
                            ? (dy == -1 ? ctx.pal.foundationAlt() : ctx.pal.foundation(ctx.rng))
                            : (dy >= -2 ? ctx.pal.foundationMain() : Blocks.COBBLESTONE.defaultBlockState());
                    ctx.setWorld(down, fill);
                }
            }
        }

        // 2. Uphill stone retaining collar (1 block outside footprint where ground rises above lotY)
        for (int lz = z0 - 1; lz <= z1 + 1; lz++) {
            for (int lx = x0 - 1; lx <= x1 + 1; lx++) {
                boolean inside = lx >= x0 && lx <= x1 && lz >= z0 && lz <= z1;
                if (inside) continue;
                BlockPos rim = ctx.world(lx, 0, lz);
                if (ctx.clip != null && !ctx.clip.isInside(rim.getX(), rim.getY(), rim.getZ())) continue;
                // If uphill dirt/stone rises beside the building, face it with a neat stone retaining wall
                for (int ly = 1; ly <= 4; ly++) {
                    BlockPos up = rim.above(ly);
                    if (ctx.clip != null && !ctx.clip.isInside(up)) continue;
                    BlockState st = ctx.level.getBlockState(up);
                    if (st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.STONE)) {
                        ctx.setWorld(up, ly == 1 ? ctx.pal.retainingWall() : ctx.pal.foundation(ctx.rng));
                    }
                }
                // Fill tiny 1-block gap right outside door/apron so stairs connect cleanly to soil
                if (lz == z0 - 1 && lx >= x0 + 1 && lx <= x1 - 1) {
                    BlockState cur = ctx.level.getBlockState(rim);
                    if (cur.canBeReplaced() || !cur.isSolid()) {
                        ctx.setWorld(rim, ctx.pal.foundationMain());
                        for (int dy = -1; dy >= -4; dy--) {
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
        Block stairs = altMaterial ? ctx.pal.roofStairsB() : ctx.pal.roofStairsA();
        Block slab = altMaterial ? ctx.pal.roofSlabB() : ctx.pal.roofSlabA();
        Block trimStairs = ctx.pal.roofTrimStairs();
        Block trimSlab = ctx.pal.roofTrimSlab();

        if (ridgeAlongX) {
            int span = z1 - z0 + 1;
            int half = span / 2;
            for (int step = 0; step <= half; step++) {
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
        } else {
            int span = x1 - x0 + 1;
            int half = span / 2;
            for (int step = 0; step <= half; step++) {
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
        }
    }

    /** Four-sided hipped roof with 1-block overhang and slab ridge cap. */
    public static void buildHipRoof(BuildCtx ctx, int x0, int z0, int x1, int z1, int yBase, boolean altMaterial) {
        Block stairs = altMaterial ? ctx.pal.roofStairsB() : ctx.pal.roofStairsA();
        Block slab = altMaterial ? ctx.pal.roofSlabB() : ctx.pal.roofSlabA();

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

    /** Small front dormer window punched through a gable roof slope. */
    public static void addDormer(BuildCtx ctx, int cx, int yBase, int zFront) {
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
        ctx.set(lx, y, lz, Blocks.GLASS_PANE.defaultBlockState());
        int ox = lx + outwardLocal.getStepX();
        int oz = lz + outwardLocal.getStepZ();
        if (flowerBox) {
            ctx.set(ox, y - 1, oz, Blocks.DIRT.defaultBlockState());
            ctx.set(ox, y, oz, ctx.rng.nextBoolean() ? ctx.pal.flowerA() : ctx.pal.flowerB());
            // Wrap front of flower box with a trapdoor
            int fx = ox + outwardLocal.getStepX();
            int fz = oz + outwardLocal.getStepZ();
            ctx.set(fx, y - 1, fz, ctx.pal.shutterTrapdoor().defaultBlockState()
                    .setValue(TrapDoorBlock.FACING, ctx.worldDir(outwardLocal))
                    .setValue(TrapDoorBlock.OPEN, true));
        }
        if (shutters) {
            Direction left = outwardLocal.getCounterClockWise();
            Direction right = outwardLocal.getClockWise();
            ctx.set(ox + left.getStepX(), y, oz + left.getStepZ(),
                    ctx.pal.shutterTrapdoor().defaultBlockState()
                            .setValue(TrapDoorBlock.FACING, ctx.worldDir(outwardLocal))
                            .setValue(TrapDoorBlock.OPEN, true));
            ctx.set(ox + right.getStepX(), y, oz + right.getStepZ(),
                    ctx.pal.shutterTrapdoor().defaultBlockState()
                            .setValue(TrapDoorBlock.FACING, ctx.worldDir(outwardLocal))
                            .setValue(TrapDoorBlock.OPEN, true));
        }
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
        ctx.set(mid, yFloor + 2, zPorch, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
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

    public static void placeTable(BuildCtx ctx, int lx, int y, int lz) {
        ctx.set(lx, y, lz, ctx.pal.fenceBlock().defaultBlockState());
        ctx.set(lx, y + 1, lz, Blocks.OAK_PRESSURE_PLATE.defaultBlockState());
    }

    public static void placeChair(BuildCtx ctx, int lx, int y, int lz, Direction localFacing) {
        ctx.set(lx, y, lz, stair(ctx.pal.roofStairsB(), ctx.worldDir(localFacing), Half.BOTTOM));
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
