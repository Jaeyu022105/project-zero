package com.projectzero.mobs.drake.nest;

import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmKind;
import com.projectzero.mobs.drake.WyrmTrust;
import com.projectzero.worldgen.civ.TownZones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A wild wyrm's nest (owner 2026-12-20: "nests for dragons"; DESIGN-DOCUMENT §26d): a bowl of the kind's own
 * materials with a raised rim of stone and branches, bones of old meals on the rim, two to four eggs in the
 * middle, and the adult that guards it (its {@code nestPos} is the nest, so it turns on anyone who steps within
 * {@link com.projectzero.mobs.drake.WyrmRules#NEST_GUARD_RADIUS} blocks). Half the nests also have a young one
 * that can be trust-tamed (§26d). Drakes, our dragons, build the biggest nests.
 *
 * <p>Worldgen rule (AGENTS.md): the nest is at most {@value #MAX_RADIUS} blocks round its origin, which
 * {@code in_square} puts inside the origin chunk, so every read and write stays in the 3x3 chunks.
 */
public class WyrmNestFeature extends Feature<NoneFeatureConfiguration> {
    static final int MAX_RADIUS = 7;

    private final WyrmKind kind;

    public WyrmNestFeature(WyrmKind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    /** Each kind's materials: rim, second rim, floor, branch log, accent. */
    private record Palette(BlockState rim, BlockState rim2, BlockState floor, Block branch, BlockState accent, int radius) {}

    private Palette palette() {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> new Palette(Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
                    Blocks.ROOTED_DIRT.defaultBlockState(), Blocks.DARK_OAK_LOG, Blocks.COBWEB.defaultBlockState(), 4);
            case REEDMIRE_WYVERN -> new Palette(Blocks.MUDDY_MANGROVE_ROOTS.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(),
                    Blocks.MUD.defaultBlockState(), Blocks.MANGROVE_LOG, Blocks.DRIED_KELP_BLOCK.defaultBlockState(), 5);
            case RIMECREST_WYVERN -> new Palette(Blocks.PACKED_ICE.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState(),
                    Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.SPRUCE_LOG, Blocks.BLUE_ICE.defaultBlockState(), 5);
            case CRAGBACK_DRAKE -> new Palette(Blocks.COBBLESTONE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                    Blocks.GRAVEL.defaultBlockState(), Blocks.OAK_LOG, Blocks.ANDESITE.defaultBlockState(), 6);
            case CINDERHORN_DRAKE -> new Palette(Blocks.BLACKSTONE.defaultBlockState(), Blocks.BASALT.defaultBlockState(),
                    Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.DARK_OAK_LOG, Blocks.MAGMA_BLOCK.defaultBlockState(), 7);
            case STORMTHREAD_SERPENT -> new Palette(Blocks.CALCITE.defaultBlockState(), Blocks.QUARTZ_BLOCK.defaultBlockState(),
                    Blocks.WHITE_WOOL.defaultBlockState(), Blocks.BIRCH_LOG, Blocks.LIGHTNING_ROD.defaultBlockState(), 5);
            case HAILWING -> new Palette(Blocks.PACKED_ICE.defaultBlockState(), Blocks.BLUE_ICE.defaultBlockState(),
                    Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.SPRUCE_LOG, Blocks.BLUE_ICE.defaultBlockState(), 6);
            case SUNCOWL_DRAKE -> new Palette(Blocks.CUT_SANDSTONE.defaultBlockState(), Blocks.TERRACOTTA.defaultBlockState(),
                    Blocks.SAND.defaultBlockState(), Blocks.ACACIA_LOG, Blocks.ORANGE_TERRACOTTA.defaultBlockState(), 6);
            case BELLMANE_DRAKE -> new Palette(Blocks.STONE_BRICKS.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                    Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.CHERRY_LOG, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 6);
            case SKERRYFIN_DRAKE -> new Palette(Blocks.BASALT.defaultBlockState(), Blocks.DRIED_KELP_BLOCK.defaultBlockState(),
                    Blocks.GRAVEL.defaultBlockState(), Blocks.SPRUCE_LOG, Blocks.PRISMARINE.defaultBlockState(), 6);
            case KILNHEART_DRAKE -> new Palette(Blocks.BASALT.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(),
                    Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.DARK_OAK_LOG, Blocks.MAGMA_BLOCK.defaultBlockState(), 7);
        };
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos origin = ctx.origin();
        if (TownZones.touchesTown(ctx, origin, 48)) return skip(origin, "near a town");

        BlockPos centre = kind == WyrmKind.GLOOMHOLLOW_WYVERN ? findCaveFloor(level, origin) : surfaceSpot(level, origin);
        if (centre == null) return skip(origin, "no ground or cave floor");
        if (kind == WyrmKind.STORMTHREAD_SERPENT && centre.getY() < 120) return skip(centre, "too low");   // its eggs need open sky up high
        Palette pal = palette();
        int radius = pal.radius();

        // Reject steep ground: the rim would hang in the air or bury the bowl.
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos edge = centre.relative(d, radius);
            int y = groundY(level, edge, centre.getY());
            lo = Math.min(lo, y);
            hi = Math.max(hi, y);
        }
        if (hi - lo > 3 || Math.abs(lo - centre.getY()) > 3) return skip(centre, "too steep (" + lo + ".." + hi + ")");

        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int cy = centre.getY();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > radius + 0.5) continue;
                // the bowl: one block lower in the middle, rising to the rim
                int floorY = cy - (dist < radius * 0.45 ? 1 : 0);
                // fill under the bowl so it never floats, clear above it
                for (int y = floorY - 1; y >= floorY - 4; y--) {
                    p.set(centre.getX() + dx, y, centre.getZ() + dz);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty()) level.setBlock(p, pal.rim2(), 2);
                    else break;
                }
                for (int y = floorY + 1; y <= cy + 4; y++) {
                    p.set(centre.getX() + dx, y, centre.getZ() + dz);
                    BlockState s = level.getBlockState(p);
                    if (!s.isAir() && (s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS)
                            || s.is(BlockTags.SAPLINGS) || s.is(Blocks.SNOW))) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                p.set(centre.getX() + dx, floorY, centre.getZ() + dz);
                if (dist >= radius - 1.2) {
                    // rim: stone and packed material, one or two high, gaps here and there
                    level.setBlock(p, pal.rim2(), 2);
                    if (r.nextFloat() < 0.85F) level.setBlock(p.above(), r.nextFloat() < 0.6F ? pal.rim() : pal.rim2(), 2);
                    if (r.nextFloat() < 0.35F) level.setBlock(p.above(2), pal.rim(), 2);
                } else {
                    level.setBlock(p, r.nextFloat() < 0.12F ? pal.rim2() : pal.floor(), 2);
                }
            }
        }

        // Branches woven along the rim, lying round it (log axis along the rim's tangent).
        int branches = radius + 2 + r.nextInt(4);
        for (int i = 0; i < branches; i++) {
            double a = r.nextDouble() * Mth.TWO_PI;
            int bx = Mth.floor(Math.cos(a) * (radius - 0.6)), bz = Mth.floor(Math.sin(a) * (radius - 0.6));
            Direction.Axis axis = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Direction.Axis.Z : Direction.Axis.X;
            BlockPos at = topOfRim(level, centre.offset(bx, 0, bz), cy);
            if (at != null) level.setBlock(at, pal.branch().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 2);
        }
        // Old meals: bones on the rim and in the bowl.
        for (int i = 0; i < 2 + radius / 2; i++) {
            double a = r.nextDouble() * Mth.TWO_PI;
            double rr = (r.nextBoolean() ? radius - 0.8 : radius * 0.6) * (0.8 + r.nextDouble() * 0.2);
            BlockPos at = topOfRim(level, centre.offset(Mth.floor(Math.cos(a) * rr), 0, Mth.floor(Math.sin(a) * rr)), cy);
            if (at != null) level.setBlock(at, Blocks.BONE_BLOCK.defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, r.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z), 2);
        }
        // The kind's accent: cobwebs in the cave, kelp bales, ice spikes, rocks, a magma heart, lightning rods.
        for (int i = 0; i < 2 + r.nextInt(3); i++) {
            double a = r.nextDouble() * Mth.TWO_PI;
            if ((kind == WyrmKind.CINDERHORN_DRAKE || kind == WyrmKind.KILNHEART_DRAKE) && i == 0) {
                level.setBlock(centre.below(), pal.accent(), 2);       // warm heart under the eggs
                continue;
            }
            BlockPos at = topOfRim(level, centre.offset(Mth.floor(Math.cos(a) * radius), 0, Mth.floor(Math.sin(a) * radius)), cy);
            if (at == null) continue;
            level.setBlock(at, pal.accent(), 2);
            if ((kind == WyrmKind.RIMECREST_WYVERN || kind == WyrmKind.HAILWING) && r.nextBoolean()) level.setBlock(at.above(), pal.accent(), 2);
        }

        // Eggs in the middle of the bowl.
        Block egg = WyrmTrust.eggBlockFor(kind);
        int eggs = 2 + r.nextInt(3);
        int placed = 0;
        for (int tries = 0; tries < 12 && placed < eggs && egg != null; tries++) {
            BlockPos at = new BlockPos(centre.getX() + r.nextInt(3) - 1, cy, centre.getZ() + r.nextInt(3) - 1);
            if (level.getBlockState(at).isAir() && level.getBlockState(at.below()).isSolid()) {
                level.setBlock(at, egg.defaultBlockState(), 2);
                placed++;
            }
        }

        spawnGuardians(level, r, centre);
        return true;
    }

    private boolean skip(BlockPos at, String why) {
        com.projectzero.ProjectZero.LOGGER.debug("{} nest skipped at {}: {}", kind, at.toShortString(), why);
        return false;
    }

    private void spawnGuardians(WorldGenLevel level, RandomSource r, BlockPos centre) {
        AbstractWyrmEntity adult = kind.entityType().create(level.getLevel());
        if (adult == null) return;
        double yOff = kind == WyrmKind.STORMTHREAD_SERPENT ? 6.0 : 0.1;
        adult.moveTo(centre.getX() + 0.5 + (r.nextBoolean() ? 2.5 : -2.5), centre.getY() + yOff, centre.getZ() + 0.5,
                r.nextFloat() * 360.0F, 0.0F);
        adult.finalizeSpawn(level, level.getCurrentDifficultyAt(centre), MobSpawnType.STRUCTURE, null);
        adult.setNestPos(centre);
        adult.setPersistenceRequired();
        level.addFreshEntityWithPassengers(adult);
        if (kind != WyrmKind.STORMTHREAD_SERPENT && r.nextBoolean()) {
            AbstractWyrmEntity young = kind.entityType().create(level.getLevel());
            if (young == null) return;
            young.moveTo(centre.getX() + 0.5, centre.getY() + 0.1, centre.getZ() + 2.5, r.nextFloat() * 360.0F, 0.0F);
            young.finalizeSpawn(level, level.getCurrentDifficultyAt(centre), MobSpawnType.STRUCTURE, null);
            young.setGrowth(AbstractWyrmEntity.Growth.YOUNG);
            young.setPersistenceRequired();
            level.addFreshEntityWithPassengers(young);
        }
    }

    /** Ground at the origin column (first air above solid, out of water). Scans down from above the origin
     *  rather than reading the worldgen heightmap, which finished chunks (the place command) no longer keep. */
    private static BlockPos surfaceSpot(WorldGenLevel level, BlockPos origin) {
        int y = topSolid(level, origin);
        if (y == Integer.MIN_VALUE) return null;
        BlockPos at = new BlockPos(origin.getX(), y + 1, origin.getZ());
        if (!level.getFluidState(at).isEmpty()) return null;
        BlockState below = level.getBlockState(at.below());
        if (below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS) || !below.isSolid()) return null;
        return at;
    }

    /** The highest block in the column that is solid or liquid (not air, plants or snow), or MIN_VALUE. */
    private static int topSolid(WorldGenLevel level, BlockPos origin) {
        int start = Math.min(level.getMaxBuildHeight() - 1,
                Math.max(origin.getY() + 8, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ())));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(origin.getX(), start, origin.getZ());
        // started inside the ground (origin given too low): climb to open air first
        while (start < level.getMaxBuildHeight() - 1 && !level.getBlockState(p.setY(start)).isAir()) start++;
        for (int y = start; y > level.getMinBuildHeight(); y--) {
            p.setY(y);
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && (!s.canBeReplaced() || !s.getFluidState().isEmpty())) return y;
        }
        return Integer.MIN_VALUE;
    }

    /** A cave floor deep under the origin with room above (the Gloomhollow nests in the dark). */
    private static BlockPos findCaveFloor(WorldGenLevel level, BlockPos origin) {
        int top = topSolid(level, origin) - 12;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(origin.getX(), top, origin.getZ());
        for (int y = Math.min(top, 40); y > level.getMinBuildHeight() + 8; y--) {
            p.setY(y);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                    && level.getBlockState(p.above(2)).isAir() && level.getBlockState(p.below()).isSolid()
                    && level.getFluidState(p).isEmpty()) {
                // a real chamber, not a crack: room on all four sides too
                boolean room = true;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (!level.getBlockState(p.relative(d, 3)).isAir()) { room = false; break; }
                }
                if (room) return p.immutable();
            }
        }
        return null;
    }

    /** Ground height near {@code y} at a column (searches a few blocks up and down). */
    private static int groundY(WorldGenLevel level, BlockPos col, int y) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(col.getX(), y + 4, col.getZ());
        for (int k = 0; k < 10; k++) {
            p.setY(y + 4 - k);
            if (level.getBlockState(p.below()).isSolid() && !level.getBlockState(p).isSolid()) return p.getY();
        }
        return y - 6;
    }

    /** The first free spot above the nest's surface at a column, or null when it is buried. */
    private static BlockPos topOfRim(WorldGenLevel level, BlockPos col, int cy) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(col.getX(), cy - 1, col.getZ());
        for (int k = 0; k < 5; k++) {
            p.setY(cy - 1 + k);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isSolid()) return p.immutable();
        }
        return null;
    }
}
