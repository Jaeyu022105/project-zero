package com.projectzero.worldgen.civ;

import com.projectzero.city.PromenadeLampPostBlock;
import com.projectzero.registry.ModStreetscape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Deterministic high-ridge boardwalk for Tier 3–4 cities (§34f). */
public final class SkywalkPlanner {
    private SkywalkPlanner() {}

    private record Step(int x, int z, int deckHalfY, int groundY) {}
    private record Walk(List<Step> steps, int sideX, int sideZ) {}

    /** Places only positions inside the structure piece clip; all route choices come from the saved city plan. */
    public static void place(LevelAccessor level, SettlementPlan plan, @Nullable BoundingBox clip) {
        if (plan.tier < 3 || !plan.modern) return;
        Walk walk = choose(plan);
        if (walk == null) return;
        int flags = clip == null ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        Set<Long> railPositions = new HashSet<>();
        int lastIndex = walk.steps().size() - 1;
        for (int i = 0; i < walk.steps().size(); i++) {
            Step step = walk.steps().get(i);
            int edge = i >= lastIndex - 6 ? 4 : 2;
            for (int side : new int[]{-edge, edge}) {
                railPositions.add(BlockPos.asLong(step.x() + walk.sideX() * side,
                        step.deckHalfY() / 2 + 1, step.z() + walk.sideZ() * side));
            }
        }
        Direction along = direction(walk.steps().get(0), walk.steps().get(1));
        Direction towardSquare = along.getOpposite();
        for (int i = 0; i < walk.steps().size(); i++) {
            Step step = walk.steps().get(i);
            int deckY = step.deckHalfY() / 2;
            BlockState deck = (step.deckHalfY() & 1) == 0
                    ? ModStreetscape.BOARDWALK_PLANKS.get().defaultBlockState()
                    : ModStreetscape.BOARDWALK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            int deckEdge = i >= lastIndex - 6 ? 3 : 1;
            for (int side = -deckEdge; side <= deckEdge; side++) {
                int x = step.x() + walk.sideX() * side, z = step.z() + walk.sideZ() * side;
                BlockPos p = new BlockPos(x, deckY, z);
                if (!inside(clip, p)) continue;
                // Trees beyond town cleanup's reach are routed around by leaving them intact.
                if (level.getBlockState(p).is(BlockTags.LOGS)) continue;
                boolean approach = i < 4 || i > lastIndex - 4;
                BlockState surface = approach && (step.deckHalfY() & 1) == 0
                        ? Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, along).setValue(StairBlock.HALF, Half.BOTTOM)
                        : deck;
                level.setBlock(p, surface, flags);
            }
            int railEdge = i >= lastIndex - 6 ? 4 : 2;
            for (int side : new int[]{-railEdge, railEdge}) {
                int x = step.x() + walk.sideX() * side, z = step.z() + walk.sideZ() * side;
                int y = deckY + 1;
                BlockPos p = new BlockPos(x, y, z);
                if (!inside(clip, p)) continue;
                BlockState rail = ModStreetscape.BOARDWALK_RAILING.get().defaultBlockState();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (railPositions.contains(p.relative(d).asLong())) rail = rail.setValue(BlockStatePropertiesForRail.property(d), true);
                }
                if (!level.getBlockState(p).is(BlockTags.LOGS)) level.setBlock(p, rail, flags);
            }
            if ((i & 3) == 0) {
                for (int y = step.groundY() + 1; y < deckY; y++) {
                    BlockPos post = new BlockPos(step.x(), y, step.z());
                    if (inside(clip, post) && !level.getBlockState(post).is(BlockTags.LOGS)) {
                        level.setBlock(post, Blocks.DARK_OAK_LOG.defaultBlockState(), flags);
                    }
                }
            }
            if (i % 12 == 0) lamp(level, clip, step.x() + walk.sideX() * (i >= lastIndex - 6 ? 3 : 1), deckY + 1,
                    step.z() + walk.sideZ() * (i >= lastIndex - 6 ? 3 : 1), flags);
        }
        // Lookout seating faces back along the bridge toward the square.
        Step end = walk.steps().get(lastIndex - 3);
        int seatY = end.deckHalfY() / 2 + 1;
        BlockState seat = ModStreetscape.CAFE_CHAIR.get().defaultBlockState()
                .setValue(com.projectzero.city.FacingPropBlock.FACING, towardSquare);
        for (int side : new int[]{-1, 1}) set(level, clip,
                new BlockPos(end.x() + walk.sideX() * side, seatY, end.z() + walk.sideZ() * side), seat, flags);
    }

    private static Walk choose(SettlementPlan plan) {
        int sx = plan.squareCenter.getX(), sz = plan.squareCenter.getZ(), sy = plan.squareCenter.getY();
        int bestX = 0, bestZ = 0, bestY = Integer.MIN_VALUE;
        for (int z = 0; z < plan.gridSize; z++) for (int x = 0; x < plan.gridSize; x++) {
            int wx = plan.gridOriginX + x * plan.gridStep, wz = plan.gridOriginZ + z * plan.gridStep;
            double dist = Math.hypot(wx - sx, wz - sz);
            int y = plan.sampledHeights[z * plan.gridSize + x];
            if (dist < 60 || dist > plan.plannedRadius + 40 || dist > 160 || y < sy + 12) continue;
            if (y > bestY) { bestY = y; bestX = wx; bestZ = wz; }
        }
        if (bestY == Integer.MIN_VALUE) return null;
        int dx = bestX - sx, dz = bestZ - sz;
        int length = (int) Math.round(Math.hypot(dx, dz));
        int sideX = (int) Math.round(-dz / (double) length), sideZ = (int) Math.round(dx / (double) length);
        if (sideX == 0 && sideZ == 0) sideX = 1;
        List<Step> steps = new ArrayList<>(length + 1);
        int previousHalf = sy * 2 + 2;
        for (int i = 0; i <= length; i++) {
            double t = i / (double) length;
            int x = sx + (int) Math.round(dx * t), z = sz + (int) Math.round(dz * t);
            int ground = plan.heightAt(x, z);
            int targetHalf = (int) Math.round((sy + (bestY - sy) * t + 1.0) * 2.0);
            int half = Math.max(previousHalf - 1, Math.min(previousHalf + 1, targetHalf));
            if (half < ground * 2 + 2 || half > ground * 2 + 10) return null;
            if (steps.isEmpty() || steps.get(steps.size() - 1).x() != x || steps.get(steps.size() - 1).z() != z) {
                steps.add(new Step(x, z, half, ground));
            }
            previousHalf = half;
        }
        return steps.size() >= 60 ? new Walk(List.copyOf(steps), sideX, sideZ) : null;
    }

    private static void lamp(LevelAccessor level, @Nullable BoundingBox clip, int x, int y, int z, int flags) {
        BlockState post = ModStreetscape.PROMENADE_LAMP_POST.get().defaultBlockState();
        for (int i = 0; i < 4; i++) set(level, clip, new BlockPos(x, y + i, z),
                post.setValue(PromenadeLampPostBlock.BASE, i == 0), flags);
        set(level, clip, new BlockPos(x, y + 4, z), ModStreetscape.PROMENADE_LANTERN.get().defaultBlockState(), flags);
    }

    private static void set(LevelAccessor level, @Nullable BoundingBox clip, BlockPos pos, BlockState state, int flags) {
        if (inside(clip, pos) && !level.getBlockState(pos).is(BlockTags.LOGS)) level.setBlock(pos, state, flags);
    }

    private static boolean inside(@Nullable BoundingBox clip, BlockPos pos) {
        return clip == null || clip.isInside(pos);
    }

    private static Direction direction(Step from, Step to) {
        int dx = to.x() - from.x(), dz = to.z() - from.z();
        return Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** Direction-to-property bridge keeps hand-authored railing connectivity deterministic across chunks. */
    private static final class BlockStatePropertiesForRail {
        private BlockStatePropertiesForRail() {}
        static net.minecraft.world.level.block.state.properties.BooleanProperty property(Direction direction) {
            return PipeBlock.PROPERTY_BY_DIRECTION.get(direction);
        }
    }
}
