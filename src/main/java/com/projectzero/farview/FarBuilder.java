package com.projectzero.farview;

import com.projectzero.worldgen.ModBiomes;
import com.projectzero.worldgen.ShatteredPlateauFeature;
import com.projectzero.worldgen.TreeLinePlacementFilter;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.terrain.Hollows;
import com.projectzero.worldgen.terrain.RangeShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Works out one tile of far land (DESIGN-DOCUMENT §43): the seed's land, what grows on it, towns, and real chunks over all. */
final class FarBuilder {
    private static final int W = FarTile.W;
    /** The finest levels show single trees; coarser ones only how thick the woods are. */
    private static final int SINGLE_TREES = 3;

    private final ServerLevel level;
    private final FarGround land;
    private final int lift;
    private final RangeShape.Hollowed hollows;

    FarBuilder(ServerLevel level) {
        this.level = level;
        this.land = new FarGround(level);
        // the third continent's trees climb higher (see TreeLinePlacementFilter)
        this.hollows = Hollows.of(level.getChunkSource().randomState());
        this.lift = Continent.of(level) == Continent.THIRD ? 62 : 0;
    }

    FarCells build(int lv, int tx, int tz, FarStore store, FarTowns towns) {
        int step = FarTile.cell(lv), middle = step >= 8 ? step / 2 : 0;
        int x0 = tx * FarTile.span(lv) - step, z0 = tz * FarTile.span(lv) - step;
        FarCells c = new FarCells(W * W);
        @SuppressWarnings("unchecked") Holder<Biome>[] biome = new Holder[W * W];
        float[] h = heights(x0 + middle, z0 + middle, step);
        ground(c, biome, h, x0 + middle, z0 + middle, step, lv);
        if (lv <= SINGLE_TREES) trees(c, biome, x0, z0, step);
        else woods(c, biome, x0, z0, step);
        if (lv < FarService.REAL_LEVELS) towns.stamp(c, x0, z0, W, step, middle);
        if (lv < FarService.REAL_LEVELS) store.fill(c, x0, z0, W, step, middle);
        return c;
    }

    /** One above the ground at each cell; the finest levels lie between the noise's own corners, 4 blocks apart. */
    private float[] heights(int x0, int z0, int step) {
        float[] h = new float[W * W];
        if (step >= 4) {
            for (int j = 0; j < W; j++) for (int i = 0; i < W; i++) h[j * W + i] = land.height(x0 + i * step, z0 + j * step);
            return h;
        }
        int gx = Math.floorDiv(x0, 4), gz = Math.floorDiv(z0, 4), n = W * step / 4 + 3;
        float[] g = new float[n * n];
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) g[j * n + i] = land.height((gx + i) * 4, (gz + j) * 4);
        for (int j = 0; j < W; j++) {
            for (int i = 0; i < W; i++) {
                float x = (x0 + i * step) / 4F - gx, z = (z0 + j * step) / 4F - gz;
                int a = (int) x, b = (int) z, k = b * n + a;
                h[j * W + i] = Mth.lerp(z - b, Mth.lerp(x - a, g[k], g[k + 1]), Mth.lerp(x - a, g[k + n], g[k + n + 1]));
            }
        }
        return h;
    }

    private void ground(FarCells c, Holder<Biome>[] biome, float[] h, int x0, int z0, int step, int lv) {
        int water = Block.getId(Blocks.WATER.defaultBlockState()), ice = Block.getId(Blocks.ICE.defaultBlockState());
        // a wide step flattens the slopes between its points; the rock on them would go missing
        double steeper = (1 + 0.22 * Math.max(0, lv - 2)) / step;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // the game keeps biomes for every 4 blocks: on the finest levels several columns share one
        int[] biomeY = new int[W * W];
        java.util.Arrays.fill(biomeY, Integer.MIN_VALUE);
        for (int j = 0, k = 0; j < W; j++) {
            for (int i = 0; i < W; i++, k++) {
                int x = x0 + i * step, z = z0 + j * step, y = Mth.floor(h[k]) - 1;
                boolean wet = y < land.sea - 1;
                int by = Math.max(y, land.sea - 1) >> 2, twin = k;
                if (step < 4) twin -= Math.min(i, (x & 3) / step) + Math.min(j, (z & 3) / step) * W;
                Holder<Biome> b = biome[k] = biomeY[twin] == by ? biome[twin] : land.biome(x, by << 2, z);
                biomeY[k] = by;
                if (!wet && b.is(ModBiomes.SHATTERED_PLATEAU)) y = ShatteredPlateauFeature.farTop(level.getSeed(), x, z);
                c.biome[k] = land.biomes.getId(b.value());
                if (wet) {
                    c.ground[k] = (short) (land.sea - 1);
                    boolean frozen = b.value().coldEnoughToSnow(p.set(x, land.sea, z));
                    c.groundBlock[k] = frozen ? ice : water;
                    c.depth[k] = frozen ? 0 : (byte) Math.min(100, land.sea - 1 - y);
                    continue;
                }
                int l = i > 0 ? k - 1 : k, r = i < W - 1 ? k + 1 : k, u = j > 0 ? k - W : k, d = j < W - 1 ? k + W : k;
                double sx = (h[r] - h[l]) / Math.max(1, r - l) * steeper, sz = (h[d] - h[u]) / Math.max(1, (d - u) / W) * steeper;
                c.ground[k] = (short) y;
                c.groundBlock[k] = Block.getId(land.surface(x, y, z, b, sx, sz));
                if (b.value().coldEnoughToSnow(p.set(x, y + 1, z))) c.flags[k] |= FarCells.SNOW;
            }
        }
    }

    // ---------------------------------------------------------------- what stands on it

    private static long mix(long a, long b) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ h >>> 32;
    }

    /** Every tree by itself. A tree's place hangs on its chunk alone, so it stays put when the detail changes. */
    private void trees(FarCells c, Holder<Biome>[] biome, int x0, int z0, int step) {
        int last = W * step;
        for (int cz = z0 - 14 >> 4; cz <= z0 + last + 14 >> 4; cz++) {
            for (int cx = x0 - 14 >> 4; cx <= x0 + last + 14 >> 4; cx++) {
                int mid = cell(cx * 16 + 8 - x0, step) + cell(cz * 16 + 8 - z0, step) * W;
                Holder<Biome> b = biome[mid];
                int n = 0;
                for (FarPlants.Kind kind : FarPlants.of(b)) {
                    RandomSource r = RandomSource.create(mix(mix(cx, cz) ^ level.getSeed(), ++n));
                    int many = Mth.floor(kind.many() + r.nextFloat());
                    for (int t = 0; t < many; t++) {
                        int x = cx * 16 + r.nextInt(16), z = cz * 16 + r.nextInt(16);
                        double tall = Mth.lerp(r.nextDouble(), kind.low(), kind.high()), wide = Mth.lerp(r.nextDouble(), kind.thin(), kind.wide());
                        float keep = r.nextFloat();
                        int at = cell(x - x0, step) + cell(z - z0, step) * W;
                        if (biome[at] != b || c.depth[at] > (kind.fromSea() ? 24 : 0) || tooHigh(kind, x, c.ground[at], z, keep)) continue;
                        plant(c, kind, x - x0, z - z0, step, kind.fromSea() ? land.sea - 1 : c.ground[at], tall, wide, r.nextFloat());
                    }
                }
            }
        }
    }

    /** As the real trees do it: they climb the ribs and leave the gullies to the snow, see {@link TreeLinePlacementFilter#shift}. */
    private boolean tooHigh(FarPlants.Kind kind, int x, int y, int z, float dice) {
        y -= lift;
        if (y > kind.lineFrom() - 45) y += TreeLinePlacementFilter.shift(hollows.hollow(x, z));
        return y >= kind.lineTo() || y > kind.lineFrom() && dice > (kind.lineTo() - y) / (float) (kind.lineTo() - kind.lineFrom());
    }

    private static int cell(int blocks, int step) {
        return Mth.clamp(Math.floorDiv(blocks, step), 0, W - 1);
    }

    private static void plant(FarCells c, FarPlants.Kind kind, int x, int z, int step, int y, double tall, double wide, float dice) {
        int block = Block.getId(kind.block()), bark = Block.getId(kind.bark());
        // seen from further off a trunk is thinner than a column
        boolean trunk = step <= 4 && kind.shape() != FarPlants.Shape.ROCK && kind.shape() != FarPlants.Shape.FLOAT;
        // a small spruce or two on an overgrown rock
        boolean tuft = step <= 4 && kind.shape() == FarPlants.Shape.ROCK && kind.green() && wide > 2.5 && tall > 5;
        double tuftX = (dice - 0.5) * wide, tuftZ = (dice * 7 % 1 - 0.5) * wide;
        double half = step / 2.0, reach = Math.max(wide, half);
        for (int j = Math.max(0, Mth.floor((z - reach) / step)); j <= Math.min(W - 1, Mth.floor((z + reach) / step)); j++) {
            for (int i = Math.max(0, Mth.floor((x - reach) / step)); i <= Math.min(W - 1, Mth.floor((x + reach) / step)); i++) {
                double dx = i * step + half - x - 0.5, dz = j * step + half - z - 0.5, d = Math.sqrt(dx * dx + dz * dz) / wide;
                boolean own = x >= i * step && x < (i + 1) * step && z >= j * step && z < (j + 1) * step;
                if (d > 1 && !own) continue;
                d = Math.min(d, 1);
                int k = j * W + i;
                double top, base;
                switch (kind.shape()) {
                    case CONE -> {
                        top = tall * (1 - 0.62 * d);
                        base = own && !trunk ? -1 : tall * 0.22;
                    }
                    case FLAT -> {
                        top = tall - d * d * 2;
                        base = own && !trunk ? -1 : tall - 4 - d;
                    }
                    case ROCK -> {
                        top = tall * (1 - 0.18 * d * d * d);
                        base = -1;
                    }
                    case FLOAT -> {
                        top = tall;
                        base = tall - wide * 1.9 * (1 - d * d) - 2;
                    }
                    default -> {
                        double bowl = Math.min(wide, tall * 0.5);
                        top = tall - bowl * (1 - Math.sqrt(1 - d * d * 0.85));
                        base = own && !trunk ? -1 : tall - bowl * 1.5;
                    }
                }
                boolean leafy = tuft && Math.abs(dx - tuftX) + Math.abs(dz - tuftZ) < 1.1 + step / 2.0;
                if (leafy) top += 5 - Math.min(3, Math.abs(dx - tuftX) + Math.abs(dz - tuftZ));
                short t = (short) (y + Math.max(1, Math.round(top)));
                if (t <= c.top[k]) continue;
                c.top[k] = t;
                c.base[k] = (short) Math.max(c.ground[k], y + Math.round(base));
                c.topBlock[k] = leafy ? Block.getId(Blocks.SPRUCE_LEAVES.defaultBlockState()) : block;
                c.side[k] = trunk && own ? bark : block;
                int f = c.flags[k] & ~(FarCells.GREEN | FarCells.TRUNK | FarCells.LAYERS | FarCells.TUFT);
                if (kind.green() && !leafy) f |= FarCells.GREEN;
                if (trunk && own) f |= FarCells.TRUNK;
                if (kind.layers()) f |= FarCells.LAYERS;
                if (leafy) f |= FarCells.TUFT;
                c.flags[k] = (byte) f;
            }
        }
    }

    /** Woods seen from kilometres off: every cell carries a share of the crowns over it. */
    private void woods(FarCells c, Holder<Biome>[] biome, int x0, int z0, int step) {
        for (int j = 0, k = 0; j < W; j++) {
            for (int i = 0; i < W; i++, k++) {
                long seed = mix(mix(x0 / step + i, z0 / step + j) ^ level.getSeed(), step);
                float dice = (seed & 0xFFFF) / 65536F, vary = (seed >> 16 & 0xFFFF) / 65536F, keep = (seed >> 32 & 0xFFFF) / 65536F;
                double sum = 0;
                for (FarPlants.Kind kind : FarPlants.of(biome[k])) {
                    if (kind.shape() == FarPlants.Shape.FLOAT || c.depth[k] > (kind.fromSea() ? 24 : 0)) continue;
                    double cover = kind.cover();
                    // thick woods close to one roof, a lone tree is lost in a wide cell
                    double share = cover > 0.3 ? Math.min(1, cover * 1.7) : cover;
                    if ((sum += share) < dice) continue;
                    if (tooHigh(kind, x0 + i * step, c.ground[k], z0 + j * step, keep)) break;
                    int y = kind.fromSea() ? land.sea - 1 : c.ground[k];
                    double tall = kind.shape() == FarPlants.Shape.ROCK ? Mth.lerp(vary, kind.low(), kind.high()) : kind.height() * (0.72 + 0.3 * vary);
                    c.top[k] = (short) (y + Math.max(1, Math.round(tall)));
                    c.base[k] = c.ground[k];
                    c.topBlock[k] = c.side[k] = Block.getId(kind.block());
                    c.flags[k] |= (byte) (FarCells.WOODS | (kind.green() ? FarCells.GREEN : 0));
                    break;
                }
            }
        }
    }
}
