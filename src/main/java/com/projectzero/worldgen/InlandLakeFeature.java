package com.projectzero.worldgen;

import com.projectzero.worldgen.civ.TownZones;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Lowland lake clusters (DESIGN-DOCUMENT §15b): groups of organic multi-lobed lakes in lowland basins
 * that link to nearby rivers or neighbour lakes via short channels, with a banded rocky bluff on one side.
 * Placed in step {@code lakes} (before vegetation) so trees never float over the water.
 * Strictly bounded within 14 blocks of origin (3x3 chunk safe) and skips any town area via {@link TownZones}.
 */
public class InlandLakeFeature extends Feature<NoneFeatureConfiguration> {
    private static final int MAX_REACH = 14;
    private static SimplexNoise clusterNoise;
    private static long noiseSeed = Long.MIN_VALUE;

    public InlandLakeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static synchronized SimplexNoise noise(long seed) {
        if (clusterNoise == null || noiseSeed != seed) {
            clusterNoise = new SimplexNoise(new LegacyRandomSource(seed ^ 0x1A4EC157L));
            noiseSeed = seed;
        }
        return clusterNoise;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        BlockPos origin = ctx.origin();
        // Never generate inside or touching a town.
        if (TownZones.touchesTown(ctx, origin, 18)) return false;

        WorldGenLevel level = ctx.level();
        int sea = level.getSeaLevel();
        if (origin.getY() < sea || origin.getY() > sea + 55) return false;

        // World-wide cluster field so lakes gather in scenic lowland lake districts rather than uniform puddles.
        double cluster = noise(level.getSeed()).getValue(origin.getX() / 240.0, origin.getZ() / 240.0);
        if (cluster < 0.22) return false;

        RandomSource r = ctx.random();
        int ox = origin.getX();
        int oz = origin.getZ();

        // Organic multi-lobed ellipse staying within MAX_REACH - 2 (leaving room for sloped bank & rocky bluff).
        double rx = 7.0 + r.nextDouble() * 4.0;
        double rz = 6.0 + r.nextDouble() * 4.0;
        double rot = r.nextDouble() * Math.PI * 2.0;
        double cosR = Math.cos(rot), sinR = Math.sin(rot);
        double p1 = r.nextDouble() * Math.PI * 2.0;
        double p2 = r.nextDouble() * Math.PI * 2.0;
        int maxDepth = 3 + r.nextInt(4); // 3..6 blocks deep

        // Sample terrain heights in local [-14..14] grid (all strictly inside 3x3 chunk reach).
        int size = MAX_REACH * 2 + 1;
        int[] surf = new int[size * size];
        int[] floor = new int[size * size];
        int minRim = Integer.MAX_VALUE;
        int maxRim = Integer.MIN_VALUE;
        int rimCount = 0;
        int existingWater = 0;
        int interiorCount = 0;
        double upX = 0.0, upZ = 0.0;

        for (int dx = -MAX_REACH; dx <= MAX_REACH; dx++) {
            for (int dz = -MAX_REACH; dz <= MAX_REACH; dz++) {
                int idx = (dx + MAX_REACH) * size + (dz + MAX_REACH);
                int wx = ox + dx, wz = oz + dz;
                int s = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz) - 1;
                int f = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, wx, wz) - 1;
                surf[idx] = s;
                floor[idx] = f;

                double d = normDist(dx, dz, rx, rz, cosR, sinR, p1, p2);
                if (d <= 1.0) {
                    interiorCount++;
                    if (s > f + 1) existingWater++;
                } else if (d <= 1.22) {
                    rimCount++;
                    if (f < minRim) minRim = f;
                    if (f > maxRim) maxRim = f;
                    upX += dx * (f - origin.getY());
                    upZ += dz * (f - origin.getY());
                }
            }
        }

        if (rimCount < 8 || interiorCount < 25) return false;
        // Skip slopes or deep existing ocean water. On the great ranges (§40d) a looser limit punched round pits
        // into the hillsides.
        if (maxRim - minRim > 6) return false;
        if (existingWater > interiorCount * 0.45) return false;

        // Water sits safely at or below the lowest rim so it never floats or spills over a drop.
        int waterY = Math.min(minRim, origin.getY() - 1);
        if (waterY < sea) {
            if (minRim < sea - 2) return false;
            waterY = sea;
        }
        // Double-check rim containment: reject if any rim edge drops far below waterY.
        if (waterY - minRim > 1) return false;

        boolean hasRockyBank = (maxRim - minRim >= 3) || r.nextFloat() < 0.65F;
        double rockAngle = (Math.hypot(upX, upZ) > 8.0)
                ? Math.atan2(upZ, upX)
                : r.nextDouble() * Math.PI * 2.0;

        Biome biome = level.getBiome(origin).value();
        boolean cold = biome.coldEnoughToSnow(origin);

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();

        // Carve basin, lay natural bed, ease grassy banks, and raise rocky bank on one side.
        for (int dx = -MAX_REACH; dx <= MAX_REACH; dx++) {
            for (int dz = -MAX_REACH; dz <= MAX_REACH; dz++) {
                int idx = (dx + MAX_REACH) * size + (dz + MAX_REACH);
                double d = normDist(dx, dz, rx, rz, cosR, sinR, p1, p2);
                if (d > 1.32) continue;

                int wx = ox + dx, wz = oz + dz;
                int topY = Math.max(surf[idx], floor[idx]);
                double ang = Math.atan2(dz, dx);
                double rockDelta = Math.abs(wrapAngle(ang - rockAngle));
                boolean rockySide = hasRockyBank && rockDelta < 0.95;

                if (d < 1.0) {
                    // Lake basin interior.
                    double bowl = Math.pow(Math.max(0.0, 1.0 - d * d), 0.72);
                    int depth = Math.max(1, (int) Math.round(maxDepth * bowl));
                    if (d > 0.84 && !rockySide) depth = 1; // gentle shallow shelf on grassy shore
                    int bedY = waterY - depth;

                    // Clear terrain above waterY.
                    for (int y = waterY + 1; y <= topY + 2; y++) {
                        pos.set(wx, y, wz);
                        BlockState cur = level.getBlockState(pos);
                        if (!cur.isAir() && !cur.is(Blocks.BEDROCK)) {
                            level.setBlock(pos, air, 2);
                        }
                    }
                    // Fill water column.
                    for (int y = bedY + 1; y <= waterY; y++) {
                        pos.set(wx, y, wz);
                        BlockState fill = (y == waterY && cold && d < 0.85 && r.nextFloat() < 0.55F)
                                ? Blocks.ICE.defaultBlockState() : water;
                        level.setBlock(pos, fill, 2);
                    }
                    // Natural lake bed (rocky on the bluff side, sand/gravel/clay/dirt elsewhere).
                    BlockState bed = pickBed(wx, bedY, wz, rockySide, d, r);
                    pos.set(wx, bedY, wz);
                    level.setBlock(pos, bed, 2);
                    // Seal below bed so water never drains into a shallow cave pocket.
                    pos.set(wx, bedY - 1, wz);
                    if (level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                    }
                    // Occasional lily pad near quiet grassy edge.
                    if (!cold && !rockySide && d > 0.62 && d < 0.88 && r.nextFloat() < 0.045F) {
                        pos.set(wx, waterY + 1, wz);
                        if (level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, Blocks.LILY_PAD.defaultBlockState(), 2);
                        }
                    }
                } else if (rockySide && d <= 1.28) {
                    // Rocky bluff bank on one side of the lake.
                    double edgeT = 1.0 - (d - 1.0) / 0.28;
                    double arcT = Math.cos(rockDelta / 0.95 * (Math.PI * 0.5));
                    int extraH = (int) Math.round((2.0 + 2.8 * arcT) * Mth.clamp(edgeT * 1.2, 0.0, 1.0));
                    int targetY = Math.max(floor[idx], waterY + Math.max(1, extraH));
                    int startY = Math.min(floor[idx], waterY - 2);
                    for (int y = startY; y <= targetY; y++) {
                        pos.set(wx, y, wz);
                        BlockState rock = (r.nextFloat() < 0.14F && y <= waterY + 2)
                                ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                                : pickCliffRock(wx, y, wz);
                        level.setBlock(pos, rock, 2);
                    }
                    // Sparse mossy/grassy cap on outer ledge of the rocky bank.
                    if (d > 1.15 && targetY >= waterY + 2 && r.nextFloat() < 0.45F) {
                        pos.set(wx, targetY, wz);
                        level.setBlock(pos, r.nextBoolean() ? Blocks.MOSS_BLOCK.defaultBlockState() : grass, 2);
                    }
                } else if (d <= 1.18) {
                    // Gentle rim containment and bank easing.
                    int curFloor = floor[idx];
                    if (curFloor < waterY) {
                        for (int y = curFloor; y <= waterY; y++) {
                            pos.set(wx, y, wz);
                            level.setBlock(pos, y == waterY ? grass : dirt, 2);
                        }
                    } else if (curFloor > waterY + 2 && d < 1.10) {
                        // Soften sharp 3+ block lip right at the shoreline.
                        int bankY = waterY + 1 + (int) Math.round((curFloor - waterY - 1) * 0.45);
                        for (int y = bankY + 1; y <= topY + 1; y++) {
                            pos.set(wx, y, wz);
                            if (!level.getBlockState(pos).is(Blocks.BEDROCK)) level.setBlock(pos, air, 2);
                        }
                        pos.set(wx, bankY, wz);
                        level.setBlock(pos, grass, 2);
                        pos.set(wx, bankY - 1, wz);
                        level.setBlock(pos, dirt, 2);
                    } else if (curFloor == waterY && r.nextFloat() < 0.25F) {
                        pos.set(wx, curFloor, wz);
                        level.setBlock(pos, r.nextBoolean() ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Link to a nearby river or neighbouring lake in the cluster via a short 2-wide creek channel.
        tryLinkNearbyWater(level, ox, oz, waterY, rx, rz, cosR, sinR, p1, p2, r);
        return true;
    }

    private static void tryLinkNearbyWater(WorldGenLevel level, int ox, int oz, int waterY,
                                           double rx, double rz, double cosR, double sinR,
                                           double p1, double p2, RandomSource r) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int linked = 0;
        for (int dir = 0; dir < 8 && linked < 2; dir++) {
            double ang = dir * (Math.PI / 4.0) + (r.nextDouble() - 0.5) * 0.2;
            double ux = Math.cos(ang), uz = Math.sin(ang);
            int startStep = -1;
            int hitStep = -1;
            for (int step = 4; step <= MAX_REACH; step++) {
                int dx = (int) Math.round(ux * step);
                int dz = (int) Math.round(uz * step);
                if (Math.abs(dx) > MAX_REACH || Math.abs(dz) > MAX_REACH) break;
                double d = normDist(dx, dz, rx, rz, cosR, sinR, p1, p2);
                if (d < 0.92) continue;
                if (startStep < 0) startStep = step - 1;
                int wx = ox + dx, wz = oz + dz;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz) - 1;
                int flr = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, wx, wz) - 1;
                if (top > flr && Math.abs(top - waterY) <= 1) {
                    hitStep = step;
                    break;
                }
                if (flr > waterY + 4) break; // ridge too high for a creek
            }
            if (startStep > 0 && hitStep > startStep) {
                for (int step = startStep; step <= hitStep; step++) {
                    int cx = ox + (int) Math.round(ux * step);
                    int cz = oz + (int) Math.round(uz * step);
                    for (int bx = -1; bx <= 1; bx++) {
                        for (int bz = -1; bz <= 1; bz++) {
                            if (Math.abs(bx) + Math.abs(bz) > 1) continue;
                            int wx = cx + bx, wz = cz + bz;
                            if (Math.abs(wx - ox) > MAX_REACH || Math.abs(wz - oz) > MAX_REACH) continue;
                            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz);
                            for (int y = waterY + 1; y <= top + 1; y++) {
                                p.set(wx, y, wz);
                                BlockState cur = level.getBlockState(p);
                                if (!cur.isAir() && !cur.is(Blocks.BEDROCK)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                            }
                            p.set(wx, waterY, wz);
                            level.setBlock(p, Blocks.WATER.defaultBlockState(), 2);
                            p.set(wx, waterY - 1, wz);
                            level.setBlock(p, Blocks.WATER.defaultBlockState(), 2);
                            p.set(wx, waterY - 2, wz);
                            level.setBlock(p, Blocks.GRAVEL.defaultBlockState(), 2);
                        }
                    }
                }
                linked++;
            }
        }
    }

    private static double normDist(int dx, int dz, double rx, double rz,
                                   double cosR, double sinR, double p1, double p2) {
        double lx = dx * cosR + dz * sinR;
        double lz = -dx * sinR + dz * cosR;
        double ang = Math.atan2(lz, lx);
        double lobe = 1.0 + 0.16 * Math.sin(2.0 * ang + p1) + 0.10 * Math.cos(3.0 * ang + p2);
        double ex = lx / (rx * lobe);
        double ez = lz / (rz * lobe);
        return Math.sqrt(ex * ex + ez * ez);
    }

    private static double wrapAngle(double a) {
        while (a > Math.PI) a -= Math.PI * 2.0;
        while (a < -Math.PI) a += Math.PI * 2.0;
        return a;
    }

    private static BlockState pickCliffRock(int x, int y, int z) {
        double warp = 2.2 * Math.sin(x * 0.035 + Math.cos(z * 0.03)) + 1.2 * Math.cos(z * 0.04);
        int layer = Math.floorMod(y + (int) Math.round(warp), 21);
        if (layer == 9) return Blocks.CALCITE.defaultBlockState();
        if (layer <= 2 || layer == 10 || layer == 11) return Blocks.TUFF.defaultBlockState();
        if ((layer >= 4 && layer <= 7) || (layer >= 14 && layer <= 16)) return Blocks.ANDESITE.defaultBlockState();
        return Blocks.STONE.defaultBlockState();
    }

    private static BlockState pickBed(int x, int y, int z, boolean rockySide, double d, RandomSource r) {
        if (rockySide && d > 0.55) return pickCliffRock(x, y, z);
        float roll = r.nextFloat();
        if (d > 0.72) {
            return roll < 0.45F ? Blocks.SAND.defaultBlockState()
                    : roll < 0.80F ? Blocks.GRAVEL.defaultBlockState()
                    : Blocks.CLAY.defaultBlockState();
        }
        return roll < 0.25F ? Blocks.CLAY.defaultBlockState()
                : roll < 0.65F ? Blocks.GRAVEL.defaultBlockState()
                : Blocks.DIRT.defaultBlockState();
    }
}
