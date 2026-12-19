package com.projectzero.npc.moments;

import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.HayBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Scans a 12-block radius around an NPC for physical perches matching a {@link PerchType}
 * (block shape + surrounding world context: drop in front, water below, sky overhead, wall behind,
 * campfire/hearth nearby, rain shelter overhang, or another NPC nearby).
 */
public final class PerchFinder {
    private PerchFinder() {}

    public record PerchSpot(BlockPos standPos, float facingYaw, PerchType type, @Nullable PathfinderMob partner) {}

    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    /** Finds a fitting perch within {@link NpcAnimRules#MOMENT_SEARCH_RADIUS} blocks of {@code npc}. */
    public static @Nullable PerchSpot find(ServerLevel level, PathfinderMob npc, PerchType type, boolean wantPartner) {
        BlockPos origin = npc.blockPosition();
        int r = NpcAnimRules.MOMENT_SEARCH_RADIUS;
        List<PerchSpot> candidates = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        PathfinderMob nearbyPartner = wantPartner ? findNearbyPeer(level, npc, r) : null;
        if (wantPartner && nearbyPartner == null) {
            return null;
        }

        if (type == PerchType.PATH_OR_ANY) {
            // Standalone moment: pick a nearby open walkable spot (or current position).
            BlockPos spot = isWalkableOpen(level, origin) ? origin : null;
            for (int i = 0; i < 10 && spot == null; i++) {
                int dx = npc.getRandom().nextInt(9) - 4;
                int dz = npc.getRandom().nextInt(9) - 4;
                BlockPos cand = origin.offset(dx, 0, dz);
                if (isWalkableOpen(level, cand)) spot = cand;
            }
            if (spot == null) spot = origin;
            float yaw = nearbyPartner != null ? yawToward(spot, nearbyPartner.blockPosition())
                    : npc.getYRot();
            return new PerchSpot(spot.immutable(), yaw, type, nearbyPartner);
        }

        int minY = Math.max(level.getMinBuildHeight() + 2, origin.getY() - 4);
        int maxY = Math.min(level.getMaxBuildHeight() - 3, origin.getY() + 5);

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int y = minY; y <= maxY; y++) {
                    p.set(origin.getX() + dx, y, origin.getZ() + dz);
                    PerchSpot match = matchBlock(level, p, type, nearbyPartner);
                    if (match != null) {
                        candidates.add(match);
                        if (candidates.size() >= 18) break;
                    }
                }
                if (candidates.size() >= 18) break;
            }
            if (candidates.size() >= 18) break;
        }

        if (candidates.isEmpty()) return null;
        // Pick among the closest few matches so NPCs choose natural nearby perches with variety.
        candidates.sort((a, b) -> Double.compare(a.standPos.distSqr(origin), b.standPos.distSqr(origin)));
        int pickRange = Math.min(4, candidates.size());
        return candidates.get(npc.getRandom().nextInt(pickRange));
    }

    private static @Nullable PerchSpot matchBlock(ServerLevel level, BlockPos pos, PerchType type,
                                                  @Nullable PathfinderMob partner) {
        BlockState st = level.getBlockState(pos);
        if (st.isAir()) return null;
        BlockPos above = pos.above();
        if (!hasHeadroom(level, above)) return null;

        return switch (type) {
            case LOG_OR_FENCE -> {
                if (!isSitHeightBlock(st)) yield null;
                Direction openDir = firstOpenFront(level, pos, 1);
                if (openDir == null) yield null;
                yield new PerchSpot(above.immutable(), openDir.toYRot(), type, partner);
            }
            case LEDGE_DROP -> {
                if (!st.isSolidRender(level, pos) && !(st.getBlock() instanceof StairBlock) && !(st.getBlock() instanceof SlabBlock)) yield null;
                Direction dropDir = firstDropFront(level, pos, 2);
                if (dropDir == null) yield null;
                yield new PerchSpot(above.immutable(), dropDir.toYRot(), type, partner);
            }
            case WATER_EDGE -> {
                if (!st.isSolidRender(level, pos) && !(st.getBlock() instanceof SlabBlock)) yield null;
                Direction waterDir = firstWaterNeighbor(level, pos);
                if (waterDir == null) yield null;
                yield new PerchSpot(above.immutable(), waterDir.toYRot(), type, partner);
            }
            case TREE_OR_WALL -> {
                if (!st.isSolidRender(level, pos)) yield null;
                for (Direction d : HORIZONTAL) {
                    BlockPos back = above.relative(d);
                    BlockState bs1 = level.getBlockState(back);
                    BlockState bs2 = level.getBlockState(back.above());
                    if ((bs1.is(BlockTags.LOGS) || bs1.isSolidRender(level, back))
                            && (bs2.is(BlockTags.LOGS) || bs2.isSolidRender(level, back.above()))) {
                        yield new PerchSpot(above.immutable(), d.getOpposite().toYRot(), type, partner);
                    }
                }
                yield null;
            }
            case OPEN_GRASS -> {
                if (!st.is(Blocks.GRASS_BLOCK) && !st.is(Blocks.MOSS_BLOCK)) yield null;
                if (!level.canSeeSky(above)) yield null;
                if (!level.getBlockState(above.north()).isAir() || !level.getBlockState(above.south()).isAir()) yield null;
                yield new PerchSpot(above.immutable(), 0.0F, type, partner);
            }
            case HAYSTACK -> {
                if (!(st.getBlock() instanceof HayBlock)) yield null;
                for (Direction d : HORIZONTAL) {
                    BlockPos side = pos.relative(d);
                    if (isWalkableOpen(level, side)) {
                        yield new PerchSpot(side.immutable(), d.toYRot(), type, partner);
                    }
                }
                yield null;
            }
            case WELL_RIM -> {
                if (!st.isSolidRender(level, pos) && !(st.getBlock() instanceof SlabBlock) && !(st.getBlock() instanceof WallBlock)) yield null;
                for (Direction d : HORIZONTAL) {
                    BlockPos shaft = pos.relative(d);
                    if (level.getBlockState(shaft).is(Blocks.WATER) || level.getBlockState(shaft.below()).is(Blocks.WATER)) {
                        if (level.getBlockState(shaft.below(2)).is(Blocks.WATER)) {
                            yield new PerchSpot(above.immutable(), d.toYRot(), type, partner);
                        }
                    }
                }
                yield null;
            }
            case BENCH_OR_SEAT -> {
                // Furniture chairs: the NPC stands in the chair's own cell and settles on its seat, looking the
                // way the chair faces.
                if (st.getBlock() instanceof com.projectzero.furniture.SeatBlock && hasHeadroom(level, above)) {
                    yield new PerchSpot(pos.immutable(), st.getValue(HorizontalDirectionalBlock.FACING).toYRot(), type, partner);
                }
                if (st.getBlock() instanceof StairBlock) {
                    Direction facing = st.getValue(StairBlock.FACING).getOpposite();
                    yield new PerchSpot(above.immutable(), facing.toYRot(), type, partner);
                }
                if (st.getBlock() instanceof SlabBlock && st.getValue(SlabBlock.TYPE) == SlabType.BOTTOM && st.is(BlockTags.WOODEN_SLABS)) {
                    Direction openDir = firstOpenFront(level, pos, 1);
                    if (openDir != null) {
                        yield new PerchSpot(above.immutable(), openDir.toYRot(), type, partner);
                    }
                }
                yield null;
            }
            case HEARTH_OR_FIRE -> {
                Block b = st.getBlock();
                if (!(b instanceof CampfireBlock) && !(b instanceof FurnaceBlock) && !st.is(Blocks.FIRE) && !st.is(Blocks.SOUL_FIRE)) {
                    yield null;
                }
                for (Direction d : HORIZONTAL) {
                    BlockPos stand = pos.relative(d, 2);
                    if (isWalkableOpen(level, stand)) {
                        yield new PerchSpot(stand.immutable(), d.getOpposite().toYRot(), type, partner);
                    }
                    BlockPos near = pos.relative(d);
                    if (isWalkableOpen(level, near)) {
                        yield new PerchSpot(near.immutable(), d.getOpposite().toYRot(), type, partner);
                    }
                }
                yield null;
            }
            case FENCE_OVERLOOK -> {
                if (!(st.getBlock() instanceof FenceBlock)) yield null;
                Direction farmDir = null;
                for (Direction d : HORIZONTAL) {
                    BlockPos side = pos.relative(d);
                    if (level.getBlockState(side.below()).is(Blocks.FARMLAND) || level.getBlockState(side).is(BlockTags.CROPS)) {
                        farmDir = d;
                        break;
                    }
                }
                if (farmDir == null) yield null;
                BlockPos stand = pos.relative(farmDir.getOpposite());
                if (!isWalkableOpen(level, stand)) yield null;
                yield new PerchSpot(stand.immutable(), farmDir.toYRot(), type, partner);
            }
            case TAVERN_TABLE -> {
                if (!(st.getBlock() instanceof FenceBlock) && !(st.getBlock() instanceof com.projectzero.furniture.TableBlock)
                        && !(st.getBlock() instanceof SlabBlock && st.is(BlockTags.WOODEN_SLABS))) {
                    yield null;
                }
                // Check for a nearby wooden stair/seat around the table
                for (Direction d : HORIZONTAL) {
                    BlockPos seat = pos.relative(d);
                    BlockState seatSt = level.getBlockState(seat);
                    if (seatSt.getBlock() instanceof com.projectzero.furniture.SeatBlock && hasHeadroom(level, seat.above())) {
                        yield new PerchSpot(seat.immutable(), d.getOpposite().toYRot(), type, partner);
                    }
                    if (seatSt.getBlock() instanceof StairBlock && hasHeadroom(level, seat.above())) {
                        yield new PerchSpot(seat.above().immutable(), d.getOpposite().toYRot(), type, partner);
                    }
                }
                yield null;
            }
            case FENCE_POST_HIGH -> {
                if (st.getBlock() instanceof FenceBlock || st.getBlock() instanceof WallBlock) {
                    if (level.getBlockState(above).isAir() && level.getBlockState(above.above()).isAir()) {
                        yield new PerchSpot(above.immutable(), 0.0F, type, partner);
                    }
                }
                yield null;
            }
            case OVERHANG -> {
                if (!isWalkableOpen(level, above)) yield null;
                if (level.canSeeSky(above)) yield null; // must be covered overhead
                for (Direction d : HORIZONTAL) {
                    if (level.canSeeSky(above.relative(d))) {
                        yield new PerchSpot(above.immutable(), d.toYRot(), type, partner);
                    }
                }
                yield null;
            }
            case PATH_OR_ANY -> new PerchSpot(above.immutable(), 0.0F, type, partner);
        };
    }

    private static boolean isSitHeightBlock(BlockState st) {
        if (st.is(BlockTags.LOGS)) return true;
        if (st.getBlock() instanceof FenceBlock || st.getBlock() instanceof WallBlock) return true;
        if (st.getBlock() instanceof StairBlock) return true;
        return st.getBlock() instanceof SlabBlock && st.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
    }

    private static @Nullable Direction firstOpenFront(ServerLevel level, BlockPos seatPos, int clearDepth) {
        for (Direction d : HORIZONTAL) {
            boolean ok = true;
            for (int step = 1; step <= clearDepth; step++) {
                BlockPos f = seatPos.relative(d, step);
                if (!level.getBlockState(f).isAir() || !level.getBlockState(f.above()).isAir()) {
                    ok = false;
                    break;
                }
            }
            if (ok) return d;
        }
        return null;
    }

    private static @Nullable Direction firstDropFront(ServerLevel level, BlockPos edgePos, int minDrop) {
        for (Direction d : HORIZONTAL) {
            BlockPos front = edgePos.relative(d);
            if (!level.getBlockState(front.above()).isAir()) continue;
            boolean drops = true;
            for (int dy = 0; dy < minDrop; dy++) {
                if (!level.getBlockState(front.below(dy)).isAir()) {
                    drops = false;
                    break;
                }
            }
            if (drops) return d;
        }
        return null;
    }

    private static @Nullable Direction firstWaterNeighbor(ServerLevel level, BlockPos pos) {
        for (Direction d : HORIZONTAL) {
            BlockPos side = pos.relative(d);
            if (level.getBlockState(side).is(Blocks.WATER) || level.getBlockState(side.below()).is(Blocks.WATER)) {
                if (level.getBlockState(side.above()).isAir()) return d;
            }
        }
        return null;
    }

    private static boolean hasHeadroom(ServerLevel level, BlockPos footPos) {
        return level.getBlockState(footPos).getCollisionShape(level, footPos).isEmpty()
                && level.getBlockState(footPos.above()).getCollisionShape(level, footPos.above()).isEmpty();
    }

    private static boolean isWalkableOpen(ServerLevel level, BlockPos footPos) {
        return !level.getBlockState(footPos.below()).getCollisionShape(level, footPos.below()).isEmpty()
                && hasHeadroom(level, footPos);
    }

    private static @Nullable PathfinderMob findNearbyPeer(ServerLevel level, PathfinderMob self, int radius) {
        AABB box = self.getBoundingBox().inflate(radius);
        List<PathfinderMob> peers = level.getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != self && m.isAlive() && m instanceof AnimatedNpc);
        if (peers.isEmpty()) return null;
        return peers.get(self.getRandom().nextInt(peers.size()));
    }

    private static float yawToward(BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
    }
}
