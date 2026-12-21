package com.projectzero.training;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModEntities;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Builds the training yard beside a town's starter sheds: a fenced 13x13 square of beaten earth with lantern
 * posts, a gate facing the sheds, three straw dummies at the back, two sparring posts in the middle, a target
 * on a hay bale, barrels and a bench, a sign at the gate, and the Yard Master by the gate.
 *
 * <p>The spot is found on open, gentle, natural ground (grass, dirt, sand, gravel, snow; trees are cleared)
 * in a ring 10 to 56 blocks from the sheds, so it never lands on a road, field or building. The ground is
 * levelled to the footprint's middle height and the two blocks around it are graded into the terrain.
 */
public final class TrainingYardBuilder {
    private TrainingYardBuilder() {}

    private static final int H = TrainingRules.YARD_HALF;
    private static final int MARGIN = 2;
    /** Rings round the yard that get graded into the terrain (only natural ground is touched past MARGIN). */
    private static final int GRADE = 4;
    private static final int FLAGS = 2;
    /** Why spots were turned down on the last search (logged when none was found). */
    private static final java.util.Map<String, Integer> REJECTS = new java.util.HashMap<>();

    /** A chosen site: centre column at floor height, and the side the gate faces. */
    public record Site(BlockPos center, Direction gate) {}

    /** Builds a yard for {@code town} (once per town); returns the yard or null when no spot was found. */
    public static @Nullable TrainingYardData.Yard buildForTown(ServerLevel level, TownSavedData.TownRecord town) {
        TrainingYardData data = TrainingYardData.get(level);
        if (data.attempted(town.id())) return null;
        data.markAttempted(town.id());
        BlockPos anchor = shedCentroid(town);
        Site site = findSite(level, anchor);
        if (site == null) {
            ProjectZero.LOGGER.warn("Training yard: no open ground near the sheds of {} (at {}); turned down: {}",
                    town.name(), anchor.toShortString(), REJECTS);
            return null;
        }
        TrainingYardData.Yard yard = build(level, site, town.id());
        ProjectZero.LOGGER.info("Training yard for {} built at {}", town.name(), site.center().toShortString());
        return yard;
    }

    private static BlockPos shedCentroid(TownSavedData.TownRecord town) {
        List<BlockPos> sheds = town.shedSpots();
        if (sheds.isEmpty()) return town.mentorCottagePos();
        long x = 0, y = 0, z = 0;
        for (BlockPos p : sheds) {
            x += p.getX();
            y += p.getY();
            z += p.getZ();
        }
        return new BlockPos((int) (x / sheds.size()), (int) (y / sheds.size()), (int) (z / sheds.size()));
    }

    // ---------------------------------------------------------------- site search

    public static @Nullable Site findSite(ServerLevel level, BlockPos anchor) {
        REJECTS.clear();
        Site site = findSite(level, anchor, TrainingRules.YARD_MAX_RELIEF);
        // Hill towns: accept steeper ground and grade it further out.
        return site != null ? site : findSite(level, anchor, TrainingRules.YARD_MAX_RELIEF_STEEP);
    }

    private static @Nullable Site findSite(ServerLevel level, BlockPos anchor, int maxRelief) {
        Site best = null;
        double bestScore = Double.MAX_VALUE;
        int reach = TrainingRules.YARD_SEARCH_MAX + H + GRADE;
        for (int cx = (anchor.getX() - reach) >> 4; cx <= (anchor.getX() + reach) >> 4; cx++) {
            for (int cz = (anchor.getZ() - reach) >> 4; cz <= (anchor.getZ() + reach) >> 4; cz++) {
                level.getChunk(cx, cz);      // the sheds' surroundings, generated once when the yard is placed
            }
        }
        for (int r = TrainingRules.YARD_SEARCH_MIN; r <= TrainingRules.YARD_SEARCH_MAX; r += 3) {
            int steps = Math.max(8, (int) (r * 0.6));
            for (int i = 0; i < steps; i++) {
                double a = (Math.PI * 2 * i) / steps;
                int x = anchor.getX() + (int) Math.round(Math.cos(a) * r);
                int z = anchor.getZ() + (int) Math.round(Math.sin(a) * r);
                double score = scoreSite(level, x, z, maxRelief);
                if (score < 0) continue;
                score += r * 0.15;
                if (score < bestScore) {
                    bestScore = score;
                    int g = floorHeight(level, x, z);
                    best = new Site(new BlockPos(x, g, z), gateToward(x, z, anchor));
                }
            }
            if (best != null && bestScore < 4.0) break;      // good, close ground: stop looking further out
        }
        return best;
    }

    private static Direction gateToward(int x, int z, BlockPos target) {
        int dx = target.getX() - x, dz = target.getZ() - z;
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? Direction.EAST : Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** Lower is better; negative means the spot is unusable. */
    private static double scoreSite(ServerLevel level, int x, int z, int maxRelief) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, cleared = 0;
        for (int dx = -H - MARGIN; dx <= H + MARGIN; dx++) {
            for (int dz = -H - MARGIN; dz <= H + MARGIN; dz++) {
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz);
                int g = groundBelow(level, x + dx, top, z + dz);
                if (g == Integer.MIN_VALUE) {
                    BlockState why = level.getBlockState(new BlockPos(x + dx, top - 1, z + dz));
                    REJECTS.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(why.getBlock()).toString(), 1, Integer::sum);
                    return -1;
                }
                if (g != top - 1) cleared++;
                if (Math.abs(dx) <= H && Math.abs(dz) <= H) {
                    min = Math.min(min, g);
                    max = Math.max(max, g);
                }
            }
        }
        int relief = max - min;
        if (relief > maxRelief) {
            REJECTS.merge("relief>" + maxRelief, 1, Integer::sum);
            return -1;
        }
        return relief * 2.0 + cleared * 0.05;
    }

    /** Ground top under a column, skipping trees and plants; MIN_VALUE when it is water or built-up. */
    private static int groundBelow(ServerLevel level, int x, int top, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top - 1, z);
        for (int i = 0; i < 18; i++) {
            BlockState s = level.getBlockState(p);
            if (!s.getFluidState().isEmpty()) return Integer.MIN_VALUE;
            if (natural(s)) return p.getY();
            if (!clearable(s)) return Integer.MIN_VALUE;
            p.move(Direction.DOWN);
        }
        return Integer.MIN_VALUE;
    }

    private static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK)
                || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.CALCITE) || s.is(Blocks.CLAY)
                || s.is(net.minecraftforge.common.Tags.Blocks.ORES) || s.is(BlockTags.TERRACOTTA)
                || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.PACKED_ICE);
    }

    private static boolean clearable(BlockState s) {
        return s.isAir() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.canBeReplaced()
                || s.is(BlockTags.FLOWERS) || s.is(Blocks.SNOW);
    }

    private static int floorHeight(ServerLevel level, int x, int z) {
        int[] hs = new int[(2 * H + 1) * (2 * H + 1)];
        int n = 0;
        for (int dx = -H; dx <= H; dx++) {
            for (int dz = -H; dz <= H; dz++) {
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz);
                int g = groundBelow(level, x + dx, top, z + dz);
                hs[n++] = g == Integer.MIN_VALUE ? top - 1 : g;
            }
        }
        Arrays.sort(hs, 0, n);
        return hs[n / 2] + 1;          // floor = the block above the median ground
    }

    // ---------------------------------------------------------------- build

    public static TrainingYardData.Yard build(ServerLevel level, Site site, String townId) {
        BlockPos c = site.center();
        int y = c.getY();
        Direction gate = site.gate();
        Direction back = gate.getOpposite();
        Direction right = gate.getClockWise();
        RandomSource rand = RandomSource.create(c.asLong());

        // 1. Level the footprint and grade the two blocks around it.
        for (int dx = -H - GRADE; dx <= H + GRADE; dx++) {
            for (int dz = -H - GRADE; dz <= H + GRADE; dz++) {
                int ring = Math.max(0, Math.max(Math.abs(dx), Math.abs(dz)) - H);
                int x = c.getX() + dx, z = c.getZ() + dz;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                int ground = groundBelow(level, x, top, z);
                if (ground == Integer.MIN_VALUE) {
                    if (ring > MARGIN) continue;                 // never dig into a road or a garden
                    ground = top - 1;
                }
                if (ring > 0 && Math.abs(ground - (y - 1)) <= ring - 1) continue;   // already blends in
                int target = y - 1;
                if (ring > 0) {
                    // ease toward the natural ground: one step per ring
                    target = ground > y - 1 ? Math.min(ground, y - 1 + ring) : Math.max(ground, y - 1 - ring);
                }
                for (int yy = target + 1; yy <= Math.max(top, y + 8); yy++) {
                    BlockPos p = new BlockPos(x, yy, z);
                    BlockState s = level.getBlockState(p);
                    if (!s.isAir() && (ring == 0 || clearable(s) || yy <= ground)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                    }
                }
                for (int yy = Math.min(ground, target); yy <= target; yy++) {
                    BlockPos p = new BlockPos(x, yy, z);
                    if (yy < target) {
                        if (!natural(level.getBlockState(p))) level.setBlock(p, Blocks.DIRT.defaultBlockState(), FLAGS);
                    } else {
                        level.setBlock(p, ring > 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : floorBlock(rand, dx, dz),
                                FLAGS);
                    }
                }
            }
        }

        // 2. Fence ring, corner lantern posts and the gate.
        for (int i = -H; i <= H; i++) {
            for (int[] e : new int[][]{{i, -H}, {i, H}, {-H, i}, {H, i}}) {
                BlockPos p = local(c, right, back, e[0], 0, e[1]);
                boolean corner = Math.abs(e[0]) == H && Math.abs(e[1]) == H;
                if (corner) {
                    level.setBlock(p, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), FLAGS);
                    level.setBlock(p.above(), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), FLAGS);
                    level.setBlock(p.above(2), Blocks.LANTERN.defaultBlockState(), FLAGS);
                } else {
                    level.setBlock(p, Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS);
                }
            }
        }
        BlockPos gatePos = local(c, right, back, 0, 0, -H);
        level.setBlock(gatePos, Blocks.SPRUCE_FENCE_GATE.defaultBlockState()
                .setValue(FenceGateBlock.FACING, gate), FLAGS);
        for (int i = -1; i <= 1; i++) {                        // a worn path out of the gate
            BlockPos path = local(c, right, back, i, -1, -H - 1);
            if (level.getBlockState(path).is(Blocks.GRASS_BLOCK)) {
                level.setBlock(path, Blocks.DIRT_PATH.defaultBlockState(), FLAGS);
            }
        }
        // refresh fence connections
        for (int i = -H; i <= H; i++) {
            for (int[] e : new int[][]{{i, -H}, {i, H}, {-H, i}, {H, i}}) {
                BlockPos p = local(c, right, back, e[0], 0, e[1]);
                BlockState s = level.getBlockState(p);
                level.setBlock(p, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(s, level, p), FLAGS);
            }
        }

        // 3. Props: target on a hay bale, barrels and a bale, a bench, the sign at the gate.
        level.setBlock(local(c, right, back, H - 1, 0, H - 1), Blocks.HAY_BLOCK.defaultBlockState(), FLAGS);
        level.setBlock(local(c, right, back, H - 1, 1, H - 1), Blocks.TARGET.defaultBlockState(), FLAGS);
        level.setBlock(local(c, right, back, -H + 1, 0, H - 1), Blocks.BARREL.defaultBlockState(), FLAGS);
        level.setBlock(local(c, right, back, -H + 2, 0, H - 1), Blocks.BARREL.defaultBlockState(), FLAGS);
        level.setBlock(local(c, right, back, -H + 1, 0, H - 2), Blocks.HAY_BLOCK.defaultBlockState(), FLAGS);
        for (int i = -4; i <= -2; i++) {
            level.setBlock(local(c, right, back, -H + 1, 0, i), Blocks.SPRUCE_SLAB.defaultBlockState(), FLAGS);
        }
        placeSign(level, local(c, right, back, -2, 0, -H - 1), gate);

        // 4. Dummies, sparring posts and the Yard Master, all facing the gate.
        float yaw = gate.toYRot();
        List<BlockPos> straw = new ArrayList<>(List.of(
                local(c, right, back, -3, 0, 4), local(c, right, back, 0, 0, 4), local(c, right, back, 3, 0, 4)));
        for (BlockPos p : straw) spawnDummy(level, p, yaw, false);
        spawnDummy(level, local(c, right, back, -4, 0, 0), yaw, true);
        spawnDummy(level, local(c, right, back, 4, 0, 0), yaw, true);
        BlockPos post = local(c, right, back, 1, 0, -3);
        spawnMaster(level, post, yaw);

        TrainingYardData.Yard yard = new TrainingYardData.Yard(townId, c, post, yaw);
        TrainingYardData.get(level).add(yard);
        return yard;
    }

    private static BlockState floorBlock(RandomSource rand, int dx, int dz) {
        float r = rand.nextFloat();
        if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {          // trodden cross through the middle
            return r < 0.7F ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
        }
        if (r < 0.55F) return Blocks.COARSE_DIRT.defaultBlockState();
        if (r < 0.75F) return Blocks.DIRT.defaultBlockState();
        if (r < 0.9F) return Blocks.PACKED_MUD.defaultBlockState();
        return Blocks.ROOTED_DIRT.defaultBlockState();
    }

    private static BlockPos local(BlockPos c, Direction right, Direction back, int lx, int ly, int lz) {
        return c.relative(right, lx).relative(back, lz).above(ly);
    }

    private static void placeSign(ServerLevel level, BlockPos p, Direction facing) {
        int rot = switch (facing) {
            case SOUTH -> 0;
            case WEST -> 4;
            case NORTH -> 8;
            case EAST -> 12;
            default -> 0;
        };
        level.setBlock(p, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot), FLAGS);
        if (level.getBlockEntity(p) instanceof SignBlockEntity sign) {
            SignText text = new SignText()
                    .setMessage(0, Component.translatable("sign.projectzero.training_yard.0"))
                    .setMessage(1, Component.translatable("sign.projectzero.training_yard.1"))
                    .setMessage(2, Component.translatable("sign.projectzero.training_yard.2"));
            sign.setText(text, true);
            sign.setWaxed(true);
            sign.setChanged();
        }
    }

    public static TrainingDummyEntity spawnDummy(ServerLevel level, BlockPos p, float yaw, boolean sparring) {
        TrainingDummyEntity d = ModEntities.TRAINING_DUMMY.get().create(level);
        if (d == null) return null;
        d.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0F);
        d.setSparring(sparring);
        d.face(yaw);
        level.addFreshEntity(d);
        return d;
    }

    public static @Nullable YardMasterEntity spawnMaster(ServerLevel level, BlockPos p, float yaw) {
        YardMasterEntity m = ModEntities.YARD_MASTER.get().create(level);
        if (m == null) return null;
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0F);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
        m.setPost(p, yaw);
        level.addFreshEntity(m);
        return m;
    }

    /** Puts the Yard Master back if he is missing from a loaded yard. */
    public static void ensureMaster(ServerLevel level, TrainingYardData.Yard yard) {
        if (!level.isLoaded(yard.masterPost())) return;
        AABB box = new AABB(yard.center()).inflate(TrainingRules.YARD_HALF + 12);
        if (!level.getEntitiesOfClass(YardMasterEntity.class, box).isEmpty()) return;
        spawnMaster(level, yard.masterPost(), yard.masterYaw());
    }
}
