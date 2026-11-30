package com.projectzero.awakening;

import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Builds an Awakening Stone formation: a huge spiky crystal "iceberg" made of crystal blocks,
 * with glowing core veins in its lower part. Procedural, so every formation looks different.
 * Works on a live level (commands) and during world generation (any {@link LevelAccessor}).
 */
public final class CrystalFormation {
    private CrystalFormation() {}

    /** Formation sizes. Villages pick one; bigger villages get bigger stones (DESIGN-DOCUMENT.md §6). */
    public enum Size {
        //        main height    main radius   side spikes   spike length   spike radius  core chance
        SMALL(6, 8, 1.6, 3, 4, 3, 5, 1.1, 0.10),
        LARGE(14, 18, 3.0, 5, 7, 7, 11, 1.8, 0.07),
        COLOSSAL(26, 32, 5.0, 8, 11, 12, 20, 2.8, 0.05);

        final int minHeight, maxHeight;
        final double mainRadius;
        final int minSpikes, maxSpikes;
        final int minSpikeLength, maxSpikeLength;
        final double spikeRadius;
        final double coreChance;

        Size(int minHeight, int maxHeight, double mainRadius, int minSpikes, int maxSpikes,
             int minSpikeLength, int maxSpikeLength, double spikeRadius, double coreChance) {
            this.minHeight = minHeight;
            this.maxHeight = maxHeight;
            this.mainRadius = mainRadius;
            this.minSpikes = minSpikes;
            this.maxSpikes = maxSpikes;
            this.minSpikeLength = minSpikeLength;
            this.maxSpikeLength = maxSpikeLength;
            this.spikeRadius = spikeRadius;
            this.coreChance = coreChance;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Horizontal distance from the center to the edge of the formation, roughly. */
        public int footprintRadius() {
            return (int) Math.ceil(mainRadius * 2.8 + 3);
        }
    }

    /**
     * Places a formation with its base centered on {@code ground} (the first air block above
     * the ground). The base sinks 2 blocks into the ground so it looks rooted.
     */
    public static void place(LevelAccessor level, BlockPos ground, Size size, RandomSource random) {
        PLACED.get().clear();
        BlockPos base = ground.below(2);
        int height = Mth.nextInt(random, size.minHeight, size.maxHeight) + 2;

        // One massive spire (owner direction 2026-11-30: "a massive crystal spike"), nearly
        // straight, with no thin needles on it.
        height = (int) Math.round(height * 1.3);
        Vec3 mainDir = new Vec3((random.nextDouble() - 0.5) * 0.12, 1.0, (random.nextDouble() - 0.5) * 0.12).normalize();
        fillSpike(level, base, mainDir, height, size.mainRadius * 1.25, size, random);

        // A few steep, thick spikes hugging the base of the spire.
        int spikes = Math.max(3, (size.minSpikes + size.maxSpikes) / 2 - 2);
        double angleStep = Math.PI * 2 / spikes;
        for (int i = 0; i < spikes; i++) {
            double angle = i * angleStep + (random.nextDouble() - 0.5) * angleStep * 0.5;
            double tilt = Math.toRadians(12 + random.nextDouble() * 18);    // 12-30° from vertical
            Vec3 dir = new Vec3(Math.cos(angle) * Math.sin(tilt), Math.cos(tilt), Math.sin(angle) * Math.sin(tilt));
            double offset = size.mainRadius * (0.7 + random.nextDouble() * 0.4);
            BlockPos start = base.offset((int) Math.round(Math.cos(angle) * offset), 0,
                    (int) Math.round(Math.sin(angle) * offset));
            int length = (int) Math.round(height * (0.35 + random.nextDouble() * 0.3));
            double radius = size.mainRadius * (0.55 + random.nextDouble() * 0.25);
            fillSpike(level, start, dir, length, radius, size, random);
        }

        // Broken-off shards around the foot.
        for (int i = 0; i < spikes + 2; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = size.mainRadius * (1.6 + random.nextDouble() * 1.2);
            BlockPos start = base.offset((int) Math.round(Math.cos(angle) * dist), 1, (int) Math.round(Math.sin(angle) * dist));
            Vec3 dir = new Vec3(Math.cos(angle) * 0.5, 1.0, Math.sin(angle) * 0.5).normalize();
            fillSpike(level, start, dir, Mth.nextInt(random, 3, 7), 1.0 + random.nextDouble() * 0.6, size, random);
        }

        finish(level, random);

        // Fill under the base so it never floats over a dip.
        int r = (int) Math.ceil(size.mainRadius * 1.25) + 1;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                BlockPos.MutableBlockPos p = base.offset(dx, -1, dz).mutable();
                for (int depth = 0; depth < 6 && canReplace(level, p) && level.getBlockState(p).isAir(); depth++) {
                    level.setBlock(p, crystal(size, random, 0), 2);
                    p.move(0, -1, 0);
                }
            }
        }
    }

    /** Fills a tapering cone along {@code dir} from {@code start}. */
    private static void fillSpike(LevelAccessor level, BlockPos start, Vec3 dir, int length, double radius,
                                  Size size, RandomSource random) {
        Vec3 origin = Vec3.atCenterOf(start);
        for (double t = 0; t <= length; t += 0.5) {
            double progress = t / length;
            double r = radius * Math.pow(1.0 - progress, 0.85);     // fat base, sharp tip
            if (r < 0.35) r = progress < 1.0 ? 0.35 : 0;
            Vec3 center = origin.add(dir.scale(t));
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dy = -ir; dy <= ir; dy++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        if (dx * dx + dy * dy + dz * dz > r * r + 0.25) continue;
                        BlockPos p = BlockPos.containing(center.x + dx, center.y + dy, center.z + dz);
                        if (canReplace(level, p)) {
                            level.setBlock(p, crystal(size, random, progress), 2);
                            PLACED.get().add(p.immutable());
                        }
                    }
                }
            }
        }
    }

    /** Positions placed by the current {@link #place} call (per thread, so worldgen threads don't mix). */
    private static final ThreadLocal<Set<BlockPos>> PLACED = ThreadLocal.withInitial(HashSet::new);

    private static final double CLUSTER_CHANCE = 0.08;

    /**
     * Second pass over the finished shape:
     *   - crystal with no air next to it becomes solid deep crystal, so the formation is
     *     see-through only one block deep;
     *   - some exposed faces grow a spiky cluster.
     */
    private static void finish(LevelAccessor level, RandomSource random) {
        Set<BlockPos> placed = PLACED.get();
        BlockState deep = ModBlocks.AWAKENING_CRYSTAL_DEEP.get().defaultBlockState();
        List<BlockPos> interior = new ArrayList<>();
        List<BlockPos> clusterSpots = new ArrayList<>();
        List<Direction> clusterFaces = new ArrayList<>();

        for (BlockPos p : placed) {
            if (!level.getBlockState(p).is(ModBlocks.AWAKENING_CRYSTAL.get())) continue;
            boolean exposed = false;
            for (Direction dir : Direction.values()) {
                BlockPos n = p.relative(dir);
                BlockState ns = level.getBlockState(n);
                if (ns.isAir() || ns.canBeReplaced()) {
                    exposed = true;
                    if (dir != Direction.DOWN && random.nextDouble() < CLUSTER_CHANCE) {
                        clusterSpots.add(n);
                        clusterFaces.add(dir);
                    }
                }
            }
            if (!exposed) interior.add(p);
        }
        for (BlockPos p : interior) level.setBlock(p, deep, 2);

        BlockState cluster = ModBlocks.AWAKENING_CLUSTER.get().defaultBlockState();
        for (int i = 0; i < clusterSpots.size(); i++) {
            BlockPos p = clusterSpots.get(i);
            if (level.getBlockState(p).isAir() || level.getBlockState(p).canBeReplaced()) {
                level.setBlock(p, cluster.setValue(AmethystClusterBlock.FACING, clusterFaces.get(i)), 2);
            }
        }
        placed.clear();
    }

    /** Core veins only in the lower half of a spike, where players can reach them. */
    private static BlockState crystal(Size size, RandomSource random, double progress) {
        boolean core = progress < 0.5 && random.nextDouble() < size.coreChance;
        return (core ? ModBlocks.AWAKENING_CORE : ModBlocks.AWAKENING_CRYSTAL).get().defaultBlockState();
    }

    private static boolean canReplace(LevelAccessor level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.AWAKENING_CORE.get())) return false;     // keep veins already placed
        return !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0;
    }
}
