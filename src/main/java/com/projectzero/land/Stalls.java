package com.projectzero.land;

import com.projectzero.worldgen.QuietBuild;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * The two small stalls every town gets on a free, level spot: the land office (realtor and builder) and, from Tier 2,
 * the curio stall (curio dealer and the craft only this civilization knows). Both are 7 wide and 4 deep with a counter
 * in front, open at the back, and stand clear on all sides so nobody's way is blocked.
 */
public final class Stalls {
    private Stalls() {}

    public static final int LAND_OFFICE = 0, CURIO = 1;
    private static final int W = 7, D = 4, H = 4, CLEAR = 2;

    /** World position of a stall's local block: x along the counter, z from the counter to the back. */
    private static BlockPos at(BlockPos base, Direction facing, int x, int y, int z) {
        Direction right = facing.getCounterClockWise();
        return base.relative(right, x - W / 2).above(y).relative(facing.getOpposite(), z);
    }

    /** The two places behind the counter where the keepers stand. */
    public static BlockPos keeper(BlockPos base, int facing, int i) {
        return at(base, Direction.from2DDataValue(facing), i == 0 ? 2 : 4, 1, 1);
    }

    /** What a stall may stand on: squares, the promenade and unused ground, never a street. */
    private static final java.util.Set<Byte> ROOM = java.util.Set.of(SettlementPlan.TILE_NONE, SettlementPlan.TILE_SQUARE, SettlementPlan.TILE_CRAFT_SQUARE,
            SettlementPlan.TILE_QUAY_PROMENADE);

    /** Whether a stall fits with its counter's middle on this ground block. Nothing is changed. */
    static boolean fits(ServerLevel level, LandData data, BlockPos base, Direction facing, BlockPos square) {
        SettlementPlan plan = SettlementPlanner.findCachedPlanCovering(Continent.orFirst(level), base.getX(), base.getZ());
        if (plan != null && !plan.squareCenter.closerThan(square, 48)) plan = null; // of another town
        boolean onSquare = base.closerThan(square, 26);
        for (int x = 0; x < W; x++) {
            for (int z = 0; z < D; z++) {
                BlockPos p = at(base, facing, x, 0, z);
                // earth under it, not somebody's roof or a cellar
                for (int y = 1; y <= 4; y++) if (!level.isLoaded(p) || level.getBlockState(p.below(y)).isAir()) return false;
                if (plan != null ? !ROOM.contains(plan.tileAt(p.getX(), p.getZ())) : !onSquare && !PlotSurvey.natural(level.getBlockState(p))) return false;
                if (plan != null) for (SettlementPlan.BuildingLot lot : plan.lots) {
                    BoundingBox b = lot.worldBounds();
                    if (p.getX() >= b.minX() && p.getX() <= b.maxX() && p.getZ() >= b.minZ() && p.getZ() <= b.maxZ()) return false;
                }
            }
        }
        for (int x = -CLEAR; x < W + CLEAR; x++) {
            for (int z = -CLEAR - 1; z < D + CLEAR; z++) {
                BlockPos p = at(base, facing, x, 0, z);
                if (!level.isLoaded(p) || data.plotAt(p) != null || !PlotSurvey.firm(level, p)) return false;
                BlockState g = level.getBlockState(p);
                if (g.hasBlockEntity() || g.is(net.minecraft.tags.BlockTags.PLANKS) || g.is(net.minecraft.tags.BlockTags.WOOL)) return false; // a floor or a deck
                for (int y = 1; y <= H + 1; y++) {
                    BlockState s = level.getBlockState(p.above(y));
                    if (!s.isAir() && !(s.canBeReplaced() && s.getFluidState().isEmpty()) && !(s.getBlock() instanceof net.minecraft.world.level.block.BushBlock)) return false;
                }
            }
        }
        // under the open sky: not in an arcade or a station hall
        return level.canSeeSky(base.above(H + 2));
    }

    /** Looks for room around a point, {@code n} being how many spots were tried; null for none at this one. */
    static @Nullable Direction roomAt(ServerLevel level, LandData data, BlockPos ground, BlockPos square) {
        Direction toward = Direction.getNearest(square.getX() - ground.getX(), 0, square.getZ() - ground.getZ());
        if (toward.getAxis() == Direction.Axis.Y) toward = Direction.SOUTH;
        for (Direction d : new Direction[]{toward, toward.getClockWise(), toward.getCounterClockWise()}) if (fits(level, data, ground, d, square)) return d;
        return null;
    }

    static void build(ServerLevel level, BlockPos base, Direction f, BiomeCivPalette pal, int kind) {
        QuietBuild.run(() -> {
            BlockState post = pal.frameLog();
            BlockState planks = pal.floorPlanks();
            boolean land = kind == LAND_OFFICE;
            Block clothA = land ? Blocks.GREEN_WOOL : Blocks.PURPLE_WOOL, clothB = land ? Blocks.WHITE_WOOL : Blocks.YELLOW_WOOL;
            for (int x = 0; x < W; x++) {
                for (int z = 0; z < D; z++) {
                    set(level, base, f, x, 0, z, planks);
                    for (int y = 1; y <= H; y++) set(level, base, f, x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
            for (int[] c : new int[][]{{0, 0}, {W - 1, 0}, {0, D - 1}, {W - 1, D - 1}}) {
                for (int y = 1; y < H; y++) set(level, base, f, c[0], y, c[1], y == 1 ? post : pal.fenceBlock().defaultBlockState());
            }
            // striped canopy, one step higher along the middle, with a scalloped front edge
            for (int x = 0; x < W; x++) {
                Block cloth = x % 2 == 0 ? clothA : clothB;
                for (int z = 0; z < D; z++) set(level, base, f, x, H, z, cloth.defaultBlockState());
                if (x % 2 == 0) set(level, base, f, x, H - 1, -1, pal.shutterTrapdoor().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, f)
                        .setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true)
                        .setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF, Half.TOP));
            }
            // the counter
            for (int x = 1; x < W - 1; x++) {
                set(level, base, f, x, 1, 0, x == 3 ? planks : pal.stairStepBlock().defaultBlockState()
                        .setValue(StairBlock.FACING, f).setValue(StairBlock.HALF, Half.TOP));
            }
            set(level, base, f, 3, H - 1, 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            if (land) {
                set(level, base, f, 3, 1, 3, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
                set(level, base, f, 4, 1, 3, Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, f));
                set(level, base, f, 1, 1, 3, pal.trimLog());
                set(level, base, f, 1, 2, 3, slab(planks, pal));
                set(level, base, f, 5, 1, 3, Blocks.CRAFTING_TABLE.defaultBlockState());
                set(level, base, f, 3, 2, 0, Blocks.POTTED_FERN.defaultBlockState());
            } else {
                set(level, base, f, 1, 1, 3, Blocks.BOOKSHELF.defaultBlockState());
                set(level, base, f, 1, 2, 3, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true)
                        .setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3));
                set(level, base, f, 3, 1, 3, Blocks.ENCHANTING_TABLE.defaultBlockState());
                set(level, base, f, 5, 1, 3, Blocks.BOOKSHELF.defaultBlockState());
                set(level, base, f, 5, 2, 3, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                set(level, base, f, 3, 2, 0, Blocks.BREWING_STAND.defaultBlockState());
            }
            for (int x : new int[]{0, W - 1}) {
                set(level, base, f, x, 2, -1, (land ? Blocks.GREEN_WALL_BANNER : Blocks.PURPLE_WALL_BANNER).defaultBlockState()
                        .setValue(WallBannerBlock.FACING, f));
            }
        });
    }

    private static BlockState slab(BlockState planks, BiomeCivPalette pal) {
        return pal.slabStepBlock() instanceof SlabBlock b ? b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM) : planks;
    }

    private static void set(ServerLevel level, BlockPos base, Direction f, int x, int y, int z, BlockState s) {
        BlockPos p = at(base, f, x, y, z);
        level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (s.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock) {
            level.setBlock(p, Block.updateFromNeighbourShapes(s, level, p), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
