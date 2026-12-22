package com.projectzero.worldgen.civ.building;

import com.projectzero.worldgen.NatureDressing;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Age on the older-style buildings (DESIGN-DOCUMENT §34): boards that don't all match, stone that is mossy near damp
 * ground and cracked higher up, ivy on a few walls and plants along the foot of them. Runs last, over the finished
 * recipe, and changes only the look: every swap is a full block for a full block of the same material.
 *
 * <p>All choices come from the block's position, never from the recipe's random numbers, so each chunk piece of a
 * building agrees with the next and the recipes roll exactly what they did before.
 */
final class BuildWear {
    private BuildWear() {}

    /** What the weather of a palette's biome does to a building. */
    private record Weather(boolean moss, double ivy, BlockState low, BlockState bush) {}

    private static Weather weather(BiomeCivPalette pal) {
        return switch (pal.id()) {
            case "forest_edge" -> new Weather(true, 0.5, Blocks.FERN.defaultBlockState(), Blocks.AZALEA.defaultBlockState());
            case "taiga" -> new Weather(true, 0, Blocks.FERN.defaultBlockState(), Blocks.FERN.defaultBlockState());
            case "savanna" -> new Weather(false, 0, Blocks.SHORT_GRASS.defaultBlockState(), Blocks.DEAD_BUSH.defaultBlockState());
            default -> new Weather(true, 0.66, Blocks.SHORT_GRASS.defaultBlockState(), Blocks.FLOWERING_AZALEA.defaultBlockState());
        };
    }

    /** {@code built} is everything the recipe meant to place, in this chunk piece or not. */
    static void apply(BuildingKit.BuildCtx ctx, Map<BlockPos, BlockState> built) {
        Weather w = weather(ctx.pal);
        BoundingBox lot = ctx.lot.worldBounds();
        int floorY = ctx.lot.floorY();
        Map<BlockPos, BlockState> changes = new HashMap<>();
        for (Map.Entry<BlockPos, BlockState> e : built.entrySet()) {
            BlockPos p = e.getKey();
            BlockState s = e.getValue();
            if (s.isAir()) continue;
            int h = p.getY() - floorY;
            BlockState stone = agedStone(s, h, w, p);
            if (stone != null) changes.put(p, stone);
            if (h < 1 || !s.isSolid()) continue;
            boolean boards = s.is(BlockTags.PLANKS);
            if (!boards && h != 1) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!outside(built, p, d, lot)) continue;
                if (boards) {
                    BlockState board = agedBoard(s, p, d);
                    if (board != null) changes.put(p, board);
                }
                if (h == 1) footOfWall(ctx, built, changes, w, p, d);
            }
        }
        changes.forEach(ctx::weather);
    }

    /** Mossy where it is damp near the ground, cracked in places above; null to leave it. */
    private static @Nullable BlockState agedStone(BlockState s, int h, Weather w, BlockPos p) {
        boolean cobble = s.is(Blocks.COBBLESTONE), brick = s.is(Blocks.STONE_BRICKS), mud = s.is(Blocks.MUD_BRICKS);
        if (!cobble && !brick && !mud) return null;
        double n = NatureDressing.patch(p.getX(), p.getY(), p.getZ(), 3.0, 61);
        if (mud) return n > 0.68 && h <= 2 ? Blocks.PACKED_MUD.defaultBlockState() : null;
        if (w.moss && h <= 2 && n > 0.55 + 0.05 * Math.max(0, h)) {
            return (cobble ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSSY_STONE_BRICKS).defaultBlockState();
        }
        return brick && n < 0.24 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : null;
    }

    /** A replacement board of the same wood, a shade off, in short runs along the wall; null to leave it. */
    private static @Nullable BlockState agedBoard(BlockState s, BlockPos p, Direction out) {
        boolean alongX = out.getAxis() == Direction.Axis.Z;
        double n = NatureDressing.patch(alongX ? p.getX() : p.getX() * 3, p.getY() * 3, alongX ? p.getZ() * 3 : p.getZ(), 2.4, 67);
        if (n < 0.66) return null;
        Block b = s.is(Blocks.OAK_PLANKS) ? Blocks.STRIPPED_OAK_WOOD : s.is(Blocks.SPRUCE_PLANKS) ? Blocks.STRIPPED_SPRUCE_WOOD
                : s.is(Blocks.DARK_OAK_PLANKS) ? Blocks.STRIPPED_DARK_OAK_WOOD : s.is(Blocks.ACACIA_PLANKS) ? Blocks.STRIPPED_ACACIA_WOOD
                : s.is(Blocks.BIRCH_PLANKS) ? Blocks.STRIPPED_BIRCH_WOOD : null;
        return b == null ? null : b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
    }

    /** Ivy up the wall, or a plant at its foot, in the block just outside the lowest course. Never by a door. */
    private static void footOfWall(BuildingKit.BuildCtx ctx, Map<BlockPos, BlockState> built, Map<BlockPos, BlockState> changes,
                                   Weather w, BlockPos wall, Direction out) {
        BlockPos at = wall.relative(out);
        if (nearDoor(built, at)) return;
        int x = at.getX(), z = at.getZ();
        double pick = NatureDressing.hash(x, 0, z, 71);
        if (w.ivy > 0 && NatureDressing.patch(x, 0, z, 5.0, 73) > w.ivy && pick < 0.7) {
            BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(out.getOpposite()), true);
            int top = 2 + (int) (NatureDressing.hash(x, 1, z, 71) * 4);
            for (int k = 0; k < top; k++) {
                BlockState behind = built.get(wall.above(k));
                if (behind == null || !behind.isSolidRender(ctx.level, wall.above(k)) || !free(ctx, built, at.above(k))) break;
                changes.put(at.above(k).immutable(), vine);
            }
            return;
        }
        // Plants gather in stretches along a wall and leave the rest of it clear.
        if (NatureDressing.patch(x, 0, z, 4.0, 79) < 0.5 || pick < 0.45) return;
        for (int dy = 1; dy >= -3; dy--) {
            BlockPos g = at.above(dy);
            if (!free(ctx, built, g)) {
                if (dy == 1) continue;
                return;
            }
            BlockState ground = ctx.outsideAt(g.below());
            if (ground == null || !ground.is(BlockTags.DIRT) || built.containsKey(g.below())) continue;
            changes.put(g.immutable(), pick > 0.88 ? w.bush : pick > 0.8 ? ctx.pal.flowerA() : w.low);
            return;
        }
    }

    private static boolean nearDoor(Map<BlockPos, BlockState> built, BlockPos at) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -1; dy <= 1; dy++) {
            BlockState s = built.get(at.offset(dx, dy, dz));
            if (s != null && s.getBlock() instanceof DoorBlock) return true;
        }
        return false;
    }

    /** Nothing there: neither from the recipe nor, as far as this chunk piece can see, in the world. */
    private static boolean free(BuildingKit.BuildCtx ctx, Map<BlockPos, BlockState> built, BlockPos p) {
        BlockState planned = built.get(p);
        if (planned != null && !planned.isAir()) return false;
        BlockState there = ctx.outsideAt(p);
        return there == null || there.isAir();
    }

    /** True if nothing of the building stands between this block and the edge of its lot on that side. */
    private static boolean outside(Map<BlockPos, BlockState> built, BlockPos p, Direction d, BoundingBox lot) {
        BlockPos.MutableBlockPos q = p.mutable();
        while (true) {
            q.move(d);
            if (!lot.isInside(q)) return true;
            BlockState s = built.get(q);
            if (s != null && !s.isAir()) return false;
        }
    }
}
