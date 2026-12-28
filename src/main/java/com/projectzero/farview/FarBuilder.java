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
    /** The finest levels show everything that will really stand there; the next single trees and the real rocks; coarser ones how thick the woods are. */
    static final int WILD = 2, SINGLE_TREES = 3;

    private final ServerLevel level;
    private final FarGround land;
    private final FarWild wild;
    private final int lift;
    private final RangeShape.Hollowed hollows;

    FarBuilder(ServerLevel level, FarWild.Plan plan) {
        this.level = level;
        this.land = new FarGround(level);
        this.wild = new FarWild(level, land, plan);
        // the third continent's trees climb higher (see TreeLinePlacementFilter)
        this.hollows = Hollows.of(level.getChunkSource().randomState());
        this.lift = Continent.of(level) == Continent.THIRD ? 62 : 0;
    }

    FarCells patch(int px, int pz, boolean backwards) { return wild.patch(px, pz, backwards); }

    FarCells build(int lv, int tx, int tz, FarStore store, FarTowns towns, FarPatches patches) {
        int step = FarTile.cell(lv), middle = step >= 8 ? step / 2 : 0;
        int x0 = tx * FarTile.span(lv) - step, z0 = tz * FarTile.span(lv) - step;
        FarCells c = new FarCells(W * W);
        if (lv <= WILD) {
            wild(c, x0, z0, step, patches);
            store.fill(c, x0, z0, W, step, middle);
            return c;
        }
        @SuppressWarnings("unchecked") Holder<Biome>[] biome = new Holder[W * W];
        float[] h = new float[W * W];
        for (int j = 0; j < W; j++) for (int i = 0; i < W; i++) h[j * W + i] = land.height(x0 + middle + i * step, z0 + middle + j * step);
        ground(c, biome, h, x0 + middle, z0 + middle, step, lv);
        if (lv <= SINGLE_TREES) trees(c, biome, x0, z0, step);
        else woods(c, biome, x0, z0, step);
        if (lv < FarService.REAL_LEVELS) {
            store.fill(c, x0, z0, W, step, middle);
            towns.stamp(c, x0, z0, W, step, middle);
        }
        if (lv <= SINGLE_TREES) wild.over(c, biome, x0, z0, W, step, middle);
        return c;
    }

    /** Takes the tile's columns out of the patches it lies in; its outermost row is in their edges. */
    private void wild(FarCells c, int x0, int z0, int step, FarPatches patches) {
        int p = FarWild.PATCH, e = FarWild.EDGE;
        int px0 = Math.floorDiv(x0 + step, p), pz0 = Math.floorDiv(z0 + step, p), px1 = Math.floorDiv(x0 + (W - 2) * step, p), pz1 = Math.floorDiv(z0 + (W - 2) * step, p);
        for (int pz = pz0; pz <= pz1; pz++) {
            for (int px = px0; px <= px1; px++) {
                if (patches.explored(px, pz)) continue;          // no need to guess
                FarCells from = patches.get(this, px, pz);
                for (int j = 0; j < W; j++) {
                    int z = z0 + j * step;
                    if (Mth.clamp(Math.floorDiv(z, p), pz0, pz1) != pz) continue;
                    for (int i = 0; i < W; i++) {
                        int x = x0 + i * step;
                        if (Mth.clamp(Math.floorDiv(x, p), px0, px1) != px) continue;
                        int k = j * W + i, at = Math.min(FarWild.SIDE - 1, z - pz * p + e) * FarWild.SIDE + Math.min(FarWild.SIDE - 1, x - px * p + e);
                        c.copy(k, from, at);
                        if (step >= 4) FarStore.thin(c, k, from, at, step);
                    }
                }
            }
        }
    }

    private void ground(FarCells c, Holder<Biome>[] biome, float[] h, int x0, int z0, int step, int lv) {
        int water = Block.getId(Blocks.WATER.defaultBlockState()), ice = Block.getId(Blocks.ICE.defaultBlockState());
        // a wide step flattens the slopes between its points; the rock on them would go missing
        double steeper = (1 + 0.22 * (lv - 2)) / step;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        biomes(biome, h, x0, z0, step);
        for (int j = 0, k = 0; j < W; j++) {
            for (int i = 0; i < W; i++, k++) {
                int x = x0 + i * step, z = z0 + j * step, y = Mth.floor(h[k]) - 1;
                boolean wet = y < land.sea - 1;
                Holder<Biome> b = biome[k];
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

    /** So near the sea there can be a beach, and with so much between two heights another belt of a mountain. */
    private static final int SHORE = 8, BELT = 24;

    /** Asking for a biome is what costs most: between two columns alike it is taken to be the same. */
    private void biomes(Holder<Biome>[] biome, float[] h, int x0, int z0, int step) {
        // first the even ones, then those between them
        for (int pass = 0; pass < 2; pass++) {
            for (int j = 0; j < W; j++) {
                for (int i = 0; i < W; i++) {
                    if (((i | j) & 1) != pass) continue;
                    int k = j * W + i, a = k - (i & 1) - (j & 1) * W, b = k + (i & 1) + (j & 1) * W;
                    if (pass == 1 && i < W - 1 && j < W - 1 && Math.abs(h[k] - land.sea) > SHORE && biome[a] == biome[b] && like(h, k, a) && like(h, k, b)
                            && (i & j & 1) == 0 | biome[a + 2 * (i & 1)] == biome[a]) biome[k] = biome[a];
                    else biome[k] = land.biome(x0 + i * step, Math.max(Mth.floor(h[k]) - 1, land.sea - 1), z0 + j * step);
                }
            }
        }
    }

    private boolean like(float[] h, int a, int b) { return Math.abs(h[a] - h[b]) < BELT && h[a] > land.sea == h[b] > land.sea; }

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
                    if (kind.real()) continue;            // FarWild puts those where they are
                    RandomSource r = RandomSource.create(mix(mix(cx, cz) ^ level.getSeed(), ++n));
                    int many = Mth.floor(kind.many() + r.nextFloat());
                    for (int t = 0; t < many; t++) {
                        int x = cx * 16 + r.nextInt(16), z = cz * 16 + r.nextInt(16);
                        double tall = Mth.lerp(r.nextDouble(), kind.low(), kind.high()), wide = Mth.lerp(r.nextDouble(), kind.thin(), kind.wide());
                        float keep = r.nextFloat();
                        int at = cell(x - x0, step) + cell(z - z0, step) * W;
                        if (biome[at] != b || c.depth[at] > 0 || tooHigh(kind, x, c.ground[at], z, keep)) continue;
                        plant(c, kind, x - x0, z - z0, step, c.ground[at], tall, wide);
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

    private static void plant(FarCells c, FarPlants.Kind kind, int x, int z, int step, int y, double tall, double wide) {
        int block = Block.getId(kind.block());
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
                        base = tall * 0.22;
                    }
                    case FLAT -> {
                        top = tall - d * d * 2;
                        base = tall - 4 - d;
                    }
                    case ROCK, FLOAT -> {
                        top = tall * (1 - 0.18 * d * d * d);
                        base = 0;
                    }
                    default -> {
                        double bowl = Math.min(wide, tall * 0.5);
                        top = tall - bowl * (1 - Math.sqrt(1 - d * d * 0.85));
                        base = tall - bowl * 1.5;
                    }
                }
                int high = y + (int) Math.max(1, Math.round(top));
                if (high > c.peak(k)) c.add(k, y + (int) Math.max(1, Math.round(base)), high, block);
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
                    int high = y + (int) Math.max(1, Math.round(tall));
                    c.add(k, c.ground[k] + 1, high, Block.getId(kind.block()));
                    if (kind.green()) c.add(k, high, high, Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()));
                    c.flags[k] |= FarCells.WOODS;
                    break;
                }
            }
        }
    }
}
