package com.projectzero.koi;

import com.projectzero.worldgen.civ.TownZones;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.List;

/**
 * A koi pond out in the country (DESIGN-DOCUMENT §46): one in three is an old garden with its bridge still standing,
 * the rest are plain ponds. Level or gently sloping dry ground only; the ground is eased up or down to the bank over a
 * few blocks. Placed before trees grow. Reaches at most 14 blocks from its origin (3x3 chunk safe).
 */
public class KoiPondFeature extends Feature<NoneFeatureConfiguration> {
    private static final int SLOPE = 3;

    public KoiPondFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        BlockPos o = ctx.origin();
        if (TownZones.touchesTown(ctx, o, 18)) return false;
        RandomSource r = ctx.random();
        KoiPond.Kind first = r.nextInt(3) == 0 ? KoiPond.Kind.GARDEN : KoiPond.Kind.WILD;
        long seed = r.nextLong();
        Rotation turn = Rotation.getRandom(r);
        // No room for a garden: a plain pond may still fit.
        return place(ctx.level(), o, first, seed, turn, r) || first == KoiPond.Kind.GARDEN && place(ctx.level(), o, KoiPond.Kind.WILD, seed, turn, r);
    }

    private static boolean place(WorldGenLevel level, BlockPos o, KoiPond.Kind kind, long seed, Rotation turn, RandomSource r) {
        int w = kind.width, d = kind.depth, cx = w / 2, cz = d / 2;
        int[][] rise = new int[w + 2 * SLOPE][d + 2 * SLOPE];                  // walking surface against the bank, once graded
        int[] level0 = new int[1];
        KoiPond.Site site = new KoiPond.Site() {
            @Override
            public void set(int x, int y, int z, BlockState s) {
                BlockPos p = at(x, z).atY(level0[0] + y);
                level.setBlock(p, s.rotate(level, p, turn), 2);
                if (!s.getFluidState().isEmpty() && !s.getFluidState().isSource()) level.scheduleTick(p, s.getFluidState().getType(), 5);
            }

            @Override
            public int ground(int x, int z) {
                return rise[Mth.clamp(x + SLOPE, 0, rise.length - 1)][Mth.clamp(z + SLOPE, 0, rise[0].length - 1)];
            }

            private BlockPos at(int x, int z) { return new BlockPos(x - cx, 0, z - cz).rotate(turn).offset(o.getX(), 0, o.getZ()); }
        };
        KoiPond pond = new KoiPond(kind, site, seed);

        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, sum = 0, n = 0;
        int[][] was = new int[rise.length][rise[0].length];
        for (int i = 0; i < was.length; i++) for (int j = 0; j < was[0].length; j++) {
            double far = pond.bankDistance(i - SLOPE, j - SLOPE, 6);
            if (far > 5) {
                was[i][j] = Integer.MIN_VALUE;
                continue;
            }
            BlockPos p = new BlockPos(i - SLOPE - cx, 0, j - SLOPE - cz).rotate(turn).offset(o.getX(), 0, o.getZ());
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, p.getX(), p.getZ()) - 1;
            BlockState top = level.getBlockState(p.atY(y));
            if (!top.getFluidState().isEmpty() || !top.is(BlockTags.DIRT)) return false;
            was[i][j] = y;
            low = Math.min(low, y);
            high = Math.max(high, y);
            if (far < 2.5) {
                sum += y;
                n++;
            }
        }
        if (n == 0 || high - low > 5) return false;
        int bank = level0[0] = Math.round(sum / (float) n);
        if (high - bank > 4 || bank - low > 4) return false;

        for (int i = 0; i < was.length; i++) for (int j = 0; j < was[0].length; j++) {
            if (was[i][j] == Integer.MIN_VALUE) continue;
            int step = Math.max(0, (int) Math.floor(pond.bankDistance(i - SLOPE, j - SLOPE, 6) - 1.5));
            int y = Mth.clamp(was[i][j], bank - step, bank + step);
            rise[i][j] = y - bank;
            BlockPos p = new BlockPos(i - SLOPE - cx, 0, j - SLOPE - cz).rotate(turn).offset(o.getX(), 0, o.getZ());
            if (y == was[i][j]) continue;
            BlockState top = level.getBlockState(p.atY(was[i][j]));
            for (int k = was[i][j]; k < y; k++) level.setBlock(p.atY(k), Blocks.DIRT.defaultBlockState(), 2);
            for (int k = was[i][j] + 2; k > y; k--) level.setBlock(p.atY(k), Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(p.atY(y), top, 2);
        }
        pond.build();
        stock(level, pond.koi, kind == KoiPond.Kind.GARDEN ? 6 + r.nextInt(4) : 3 + r.nextInt(3), r,
                q -> new BlockPos(q.getX() - cx, 0, q.getZ() - cz).rotate(turn).offset(o.getX(), bank + q.getY(), o.getZ()));
        return true;
    }

    /** Puts koi into a new pond. */
    public static void stock(ServerLevelAccessor level, List<BlockPos> spots, int count, RandomSource r, java.util.function.UnaryOperator<BlockPos> toWorld) {
        for (int i = 0; i < count && !spots.isEmpty(); i++) stock(level, toWorld.apply(spots.get(r.nextInt(spots.size()))), r);
    }

    public static void stock(ServerLevelAccessor level, BlockPos p, RandomSource r) {
        KoiEntity koi = KoiContent.KOI.get().create(level.getLevel());
        if (koi == null) return;
        koi.moveTo(p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, r.nextFloat() * 360F, 0F);
        koi.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
        level.addFreshEntity(koi);
    }
}
