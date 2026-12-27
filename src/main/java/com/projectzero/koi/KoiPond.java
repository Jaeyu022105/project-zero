package com.projectzero.koi;

import com.projectzero.den.DenBlocks;
import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * Digs and dresses a koi pond (DESIGN-DOCUMENT §46). A {@link Kind#GARDEN} has two basins joined at a waist under an
 * arched red bridge, a rock islet with a trained pine, a small waterfall, a bamboo tipper and stone lanterns; a
 * {@link Kind#WILD} pond is one basin among stones and lotus. The same plan serves the wild feature and the town
 * gardens: it writes through a {@link Site} in its own coordinates (x to the right, z away from the front, y 0 the
 * block people walk on) and never reads the world, so every chunk's piece of a town lot draws the same pond.
 */
public final class KoiPond {
    public enum Kind {
        GARDEN(23, 21), WILD(15, 15);

        public final int width, depth;

        Kind(int width, int depth) {
            this.width = width;
            this.depth = depth;
        }
    }

    public interface Site {
        /** {@code s} faces as if the front were north. */
        void set(int x, int y, int z, BlockState s);

        /** Height of the walking surface here against the pond's bank: 0 on level ground. */
        int ground(int x, int z);
    }

    private static final BlockState WATER = Blocks.WATER.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState();

    private final Kind kind;
    private final Site site;
    private final RandomSource r;
    private final int w, d, salt;
    private final boolean mirror;
    private final double[][] basins;
    /** Depth of water in each column, 0 on land. */
    private final int[][] deep;
    /** Columns with something standing on them already. */
    private final boolean[][] taken;
    /** Where koi may be put in: the deeper water. */
    public final List<BlockPos> koi = new ArrayList<>();

    /** Only the shape at first, so a feature can look at the ground before {@link #build}. */
    public KoiPond(Kind kind, Site site, long seed) {
        this.kind = kind;
        this.site = site;
        this.r = RandomSource.create(seed);
        this.w = kind.width;
        this.d = kind.depth;
        this.salt = (int) (seed ^ seed >>> 32);
        this.mirror = r.nextBoolean();
        this.deep = new int[w][d];
        this.taken = new boolean[w][d];
        basins = kind == Kind.GARDEN
                ? new double[][]{{7.0, 10.6, 4.7, 4.9}, {15.4, 9.8, 4.7, 4.5}, {11, 10, 3.4, 3.1}}
                : new double[][]{{7 + r.nextDouble(), 7 + r.nextDouble(), 3.6 + r.nextDouble(), 3.2 + r.nextDouble()},
                        {5.4 + r.nextDouble() * 3, 6 + r.nextDouble() * 3, 2.8 + r.nextDouble(), 2.6 + r.nextDouble()}};
        boolean[][] wet = new boolean[w][d];
        for (int x = 1; x < w - 1; x++) for (int z = 1; z < d - 1; z++) {
            double best = 9;
            for (double[] b : basins) best = Math.min(best, Math.hypot((x - b[0]) / b[2], (z - b[1]) / b[3]));
            wet[x][z] = best + (noise(x, z, 3.1, 1) - 0.5) * 0.24 < 1;
        }
        // No single spikes or holes in the bank.
        boolean[][] calm = new boolean[w][d];
        for (int x = 1; x < w - 1; x++) for (int z = 1; z < d - 1; z++) {
            int n = 0;
            for (Direction q : Direction.Plane.HORIZONTAL) if (wet[x + q.getStepX()][z + q.getStepZ()]) n++;
            calm[x][z] = wet[x][z] ? n > 1 : n > 2;
        }
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (calm[x][z]) {
            double bank = 9;
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++)
                if (!at(calm, x + a, z + b)) bank = Math.min(bank, Math.hypot(a, b));
            deep[x][z] = bank < 1.3 ? 1 : bank < 3.1 ? 2 : 3;
        }
    }

    private static boolean at(boolean[][] m, int x, int z) {
        return x >= 0 && z >= 0 && x < m.length && z < m[0].length && m[x][z];
    }

    private boolean water(int x, int z) {
        return x >= 0 && z >= 0 && x < w && z < d && deep[x][z] > 0;
    }

    /** {@link #fromWater} for the site's own, unmirrored columns, inside or outside the plan. */
    public double bankDistance(int x, int z, int most) { return fromWater(mirror ? w - 1 - x : x, z, most); }

    /** Blocks from the nearest water, 0 in it, up to {@code most}. */
    private double fromWater(int x, int z, int most) {
        double best = most;
        for (int a = -most; a <= most; a++) for (int b = -most; b <= most; b++)
            if (water(x + a, z + b)) best = Math.min(best, Math.hypot(a, b));
        return best;
    }

    /** Smooth noise from 0 to 1 that depends on nothing but the seed and the place. */
    private double noise(int x, int z, double scale, int layer) {
        double fx = x / scale + layer * 17.3, fz = z / scale - layer * 9.1;
        int i = Mth.floor(fx), j = Mth.floor(fz);
        double u = fx - i, v = fz - j;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        return Mth.lerp(v, Mth.lerp(u, hash(i, j), hash(i + 1, j)), Mth.lerp(u, hash(i, j + 1), hash(i + 1, j + 1)));
    }

    private double hash(int i, int j) {
        long h = i * 341873128712L + j * 132897987541L + salt * 42317861L;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        return (h >>> 40 & 0xFFFF) / 65535.0;
    }

    /** {@code z} is never mirrored, so the way in stays at the front; sideways states come out the same mirrored. */
    private void set(int x, int y, int z, BlockState s) {
        site.set(mirror ? w - 1 - x : x, y, z, mirror ? s.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK) : s);
    }

    private int ground(int x, int z) { return site.ground(mirror ? w - 1 - x : x, z); }

    private static BlockState leaf(Block b) { return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }
    private static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private BlockState rock(int x, int y, int z) {
        double n = noise(x * 2 + y * 3, z * 2 - y * 5, 2.6, 7);
        if (n < 0.30) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        if (n >= 0.86) return Blocks.COBBLESTONE.defaultBlockState();
        // Double slabs look the same, and the ore step after us does not turn them into dirt, gravel or coal.
        return (n < 0.52 ? Blocks.ANDESITE_SLAB : n < 0.72 ? Blocks.STONE_SLAB : Blocks.TUFF_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
    }

    private Block rockSlab(int x, int z) {
        return noise(x, z, 1.7, 8) < 0.55 ? Blocks.MOSSY_COBBLESTONE_SLAB : Blocks.ANDESITE_SLAB;
    }

    // ------------------------------------------------------------------ building

    public void build() {
        dig();
        if (kind == Kind.GARDEN) {
            bridge();
            islet();
            waterfall();
            tipper();
            lantern(-0.75, 0);
            lantern(0.6, 1);
            tree();
        } else if (r.nextInt(3) == 0) {
            lantern(r.nextDouble() * 6, 0);
        }
        boulders(kind == Kind.GARDEN ? 6 : 4);
        bank();
        lotus();
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (deep[x][z] > 1) koi.add(new BlockPos(mirror ? w - 1 - x : x, -1, z));
    }

    /** Water over a floor of gravel, clay and stones, in a shell that nothing leaks out of. */
    private void dig() {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            int n = deep[x][z];
            boolean rim = n == 0 && fromWater(x, z, 2) < 1.5;
            if (n == 0 && !rim) continue;
            for (int y = 1; y <= 4; y++) if (n > 0) set(x, y, z, AIR);
            for (int y = 0; y > -n; y--) set(x, y, z, WATER);
            if (rim) {
                boolean stony = noise(x, z, 2.3, 2) > 0.42;
                set(x, 0, z, stony ? rock(x, 0, z) : Blocks.GRASS_BLOCK.defaultBlockState());
            } else {
                double bed = noise(x, z, 2.2, 3);
                set(x, -n, z, (bed < 0.36 ? Blocks.GRAVEL : bed < 0.5 ? Blocks.CLAY : bed < 0.66 ? Blocks.STONE : bed < 0.8 ? Blocks.MOSSY_COBBLESTONE : Blocks.SAND).defaultBlockState());
                double stones = noise(x, z, 1.9, 4);
                if (stones > 0.56) set(x, 1 - n, z, KoiContent.RIVER_PEBBLES.get().defaultBlockState().setValue(PondBlocks.WET, true));
                else if (stones < 0.16 && n > 1) set(x, 1 - n, z, Blocks.SEAGRASS.defaultBlockState());
            }
            for (int y = rim ? -1 : -n - 1; y >= -4; y--) set(x, y, z, (y < -2 || !rim ? Blocks.STONE : Blocks.DIRT).defaultBlockState());
        }
    }

    /** Three wide between red kerbs and rails, rising and falling in half steps over the waist. */
    private void bridge() {
        int from = d, to = 0;
        for (int x = 9; x <= 13; x++) for (int z = 0; z < d; z++) if (water(x, z)) {
            from = Math.min(from, z);
            to = Math.max(to, z);
        }
        from--;
        to++;
        int n = to - from + 1;
        BlockState kerb = DenBlocks.COURT_LACQUER.get().defaultBlockState();
        int[] up = new int[n];
        for (int i = 0; i < n; i++) up[i] = Math.min(Math.min(i, n - 1 - i) + 1, 4);
        for (int i = 0; i < n; i++) {
            int z = from + i, h = up[i], y = 1 + (h - 1) / 2, rail = 1 + (h + 1) / 2;
            boolean top = h % 2 == 0;
            for (int x = 9; x <= 13; x++) {
                taken[x][z] = true;
                boolean side = x == 9 || x == 13;
                if (i == 0 || i == n - 1) set(x, 0, z, rock(x, 0, z));
                if (!side) {
                    set(x, y, z, slab(Blocks.MANGROVE_SLAB, top));
                    set(x, y + 1, z, AIR);
                    continue;
                }
                set(x, y, z, top ? slab(Blocks.MANGROVE_SLAB, true) : kerb);
                if (i == 0 || i == n - 1) {                                   // the end posts carry a cap
                    set(x, rail, z, kerb);
                    set(x, rail + 1, z, slab(Blocks.MANGROVE_SLAB, false));
                } else {
                    boolean a = (up[i - 1] + 1) / 2 == (h + 1) / 2 || i == 1 && rail == 2, b = (up[i + 1] + 1) / 2 == (h + 1) / 2 || i == n - 2 && rail == 2;
                    set(x, rail, z, Blocks.MANGROVE_FENCE.defaultBlockState().setValue(FenceBlock.NORTH, a).setValue(FenceBlock.SOUTH, b));
                }
            }
        }
        for (int x = 10; x <= 12; x++) for (int z : new int[]{from - 1, to + 1}) taken[x][z] = true;
    }

    /** A rock in the left basin with a small pine trained over the water. */
    private void islet() {
        int cx = 6, cz = 10;
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) {
            double far = Math.hypot(x - cx, z - cz) + (noise(x, z, 1.4, 5) - 0.5) * 0.7;
            if (far > 1.75 || !water(x, z)) continue;
            for (int y = -deep[x][z]; y < 0; y++) set(x, y, z, rock(x, y, z));
            set(x, 0, z, far < 1.3 ? Blocks.MOSS_BLOCK.defaultBlockState() : rock(x, 0, z));
            deep[x][z] = 0;
            taken[x][z] = true;
        }
        set(cx + 1, 1, cz, rock(cx, 1, cz));
        set(cx, 1, cz + 1, slab(rockSlab(cx, cz), false));
        pine(cx, 1, cz, -1);
    }

    /** A bent trunk and flat pads of needles, wide below and small on top. {@code lean} is the way it leans in x. */
    private void pine(int x, int y, int z, int lean) {
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState(), across = log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        set(x, y, z, log);
        set(x, y + 1, z, log);
        set(x + lean, y + 1, z, across);
        set(x + lean, y + 2, z, log);
        set(x + lean, y + 3, z, log);
        pad(x + lean * 3, y + 2, z, 1.5);
        set(x + lean * 2, y + 2, z, across);
        pad(x - lean, y + 3, z + 1, 1.2);
        pad(x + lean, y + 4, z, 1.6);
        set(x + lean, y + 5, z, leaf(Blocks.SPRUCE_LEAVES));
    }

    private void pad(int cx, int y, int cz, double rad) {
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++)
            if (Math.hypot(x - cx, z - cz) <= rad) set(x, y, z, leaf(Blocks.SPRUCE_LEAVES));
    }

    /** Rocks heaped on the bank of the right basin, with a spring that drops over their lip. */
    private void waterfall() {
        int cz = 8, x = 15;
        while (water(x + 1, cz) || water(x + 1, cz + 1)) x++;
        int lip = x + 1;                                                      // first land on both rows
        for (int a = lip - 1; a <= Math.min(w - 1, lip + 3); a++) for (int b = cz - 3; b <= cz + 4; b++) {
            if (b < 0 || b >= d || water(a, b)) continue;
            double far = Math.hypot((a - lip - 1) / 2.0, (b - cz - 0.5) / 3.0);
            int high = (int) Math.round(3.6 * (1 - far * far) + (noise(a, b, 1.5, 6) - 0.5) * 1.6);
            if (high <= 0) continue;
            taken[a][b] = true;
            for (int y = Math.min(0, ground(a, b)); y <= high; y++) set(a, y, b, rock(a, y, b));
            if (high < 3 && noise(a, b, 1.2, 9) > 0.45) set(a, high + 1, b, noise(a, b, 1.1, 10) > 0.5 ? Blocks.MOSS_CARPET.defaultBlockState() : slab(rockSlab(a, b), false));
        }
        for (int b = cz - 1; b <= cz + 2; b++) for (int a = lip; a <= lip + 1; a++) {
            boolean run = b == cz || b == cz + 1;
            if (a > w - 1) continue;
            taken[a][b] = true;
            for (int y = 0; y <= 1; y++) set(a, y, b, rock(a, y, b));
            set(a, 2, b, run && a == lip ? WATER : rock(a, 2, b));
            set(a, 3, b, run && a == lip ? slab(Blocks.MOSSY_COBBLESTONE_SLAB, true) : a == lip ? slab(rockSlab(a, b), false) : rock(a, 3, b));
        }
        for (int b = cz; b <= cz + 1; b++) for (int a = lip - 1; a >= lip - 2; a--) {
            // The bank bends: bring the drop out to the water on both rows.
            if (a == lip - 1) {
                if (deep[a][b] == 0) {
                    set(a, 0, b, WATER);
                    set(a, -1, b, Blocks.STONE.defaultBlockState());
                    deep[a][b] = 1;
                }
                set(a, 2, b, WATER.setValue(LiquidBlock.LEVEL, 1));
                set(a, 1, b, WATER.setValue(LiquidBlock.LEVEL, 8));
            }
            taken[a][b] = true;
        }
        for (int b : new int[]{cz - 1, cz + 2}) if (!water(lip - 1, b)) {
            for (int y = 0; y <= 1; y++) set(lip - 1, y, b, rock(lip - 1, y, b));
            taken[lip - 1][b] = true;
        }
    }

    /** On the back bank of the right basin, its mouth over the water. */
    private void tipper() {
        int x = 16, z = 10;
        while (water(x, z + 1)) z++;
        z++;
        if (z >= d) return;
        set(x, 0, z, rock(x, 0, z));
        set(x, 1, z, KoiContent.BAMBOO_TIPPER.get().defaultBlockState().setValue(PondBlocks.Tipper.FACING, Direction.NORTH));
        for (int a = -1; a <= 1; a += 2) if (!water(x + a, z) && x + a < w) {
            set(x + a, 1, z, Blocks.FERN.defaultBlockState());
            set(x + a, 0, z, Blocks.GRASS_BLOCK.defaultBlockState());
            taken[x + a][z] = true;
        }
        taken[x][z] = true;
    }

    /** A stone lantern on a flat stone where a line from a basin's middle meets land. */
    private void lantern(double angle, int basin) {
        double x = basins[basin][0], z = basins[basin][1], dx = -Math.cos(angle), dz = -Math.sin(angle);
        for (int i = 0; i < 40; i++, x += dx * 0.5, z += dz * 0.5) {
            int a = (int) Math.round(x), b = (int) Math.round(z);
            if (a < 1 || b < 1 || a >= w - 1 || b >= d - 1) return;
            if (water(a, b) || taken[a][b] || fromWater(a, b, 3) < 1) continue;
            set(a, 0, b, Blocks.SMOOTH_STONE.defaultBlockState());
            set(a, 1, b, KoiContent.POND_LANTERN.get().defaultBlockState());
            taken[a][b] = true;
            return;
        }
    }

    /** A blossoming tree at the front of the left basin, dropping petals on the water. */
    private void tree() {
        int x = 3, z = 4;
        while (z > 2 && (water(x, z + 1) || water(x + 1, z))) z--;
        int g = ground(x, z);
        BlockState log = Blocks.CHERRY_LOG.defaultBlockState();
        set(x, g, z, Blocks.GRASS_BLOCK.defaultBlockState());
        for (int y = 1; y <= 3; y++) set(x, g + y, z, log);
        set(x + 1, g + 3, z + 1, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        set(x + 1, g + 4, z + 1, log);
        set(x, g + 4, z, log);
        crown(x, g + 5, z, 2.4, 1.7);
        crown(x + 2, g + 5, z + 2, 2.1, 1.4);
        taken[x][z] = true;
    }

    private void crown(int cx, int cy, int cz, double rad, double high) {
        for (int x = cx - 3; x <= cx + 3; x++) for (int y = cy - 2; y <= cy + 2; y++) for (int z = cz - 3; z <= cz + 3; z++) {
            double q = Math.pow((x - cx) / rad, 2) + Math.pow((y - cy) / high, 2) + Math.pow((z - cz) / rad, 2);
            if (q + (noise(x + y * 3, z - y * 2, 1.4, 12) - 0.5) * 0.7 < 1 && !(q < 0.12 && y < cy)) set(x, y, z, leaf(Blocks.CHERRY_LEAVES));
        }
    }

    /** Groups of three or so: one tall stone, lower ones leaning on it. */
    private void boulders(int groups) {
        List<int[]> rim = new ArrayList<>();
        for (int x = 1; x < w - 1; x++) for (int z = 1; z < d - 1; z++) if (!water(x, z) && !taken[x][z] && fromWater(x, z, 2) < 1.5) rim.add(new int[]{x, z});
        for (int i = 0; i < groups && !rim.isEmpty(); i++) {
            int[] c = rim.get(r.nextInt(rim.size()));
            rim.removeIf(q -> Math.hypot(q[0] - c[0], q[1] - c[1]) < 4);
            boolean tall = r.nextBoolean();
            set(c[0], 0, c[1], rock(c[0], 0, c[1]));
            set(c[0], 1, c[1], rock(c[0], 1, c[1]));
            if (tall) set(c[0], 2, c[1], slab(rockSlab(c[0], c[1]), false));
            taken[c[0]][c[1]] = true;
            for (Direction q : Direction.Plane.HORIZONTAL) {
                int x = c[0] + q.getStepX(), z = c[1] + q.getStepZ();
                if (x < 0 || z < 0 || x >= w || z >= d || water(x, z) || taken[x][z] || r.nextInt(5) < 2 || ground(x, z) != 0) continue;
                set(x, 0, z, rock(x, 0, z));
                set(x, 1, z, slab(rockSlab(x, z), false));
                taken[x][z] = true;
            }
        }
    }

    /** Ferns, clipped azaleas, flowers and moss along the water. */
    private void bank() {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            double far = fromWater(x, z, 4);
            if (far == 0 || far > 3.2 || taken[x][z] || kind == Kind.GARDEN && (z == 0 || x > 8 && x < 14)) continue;
            int g = ground(x, z);
            double n = noise(x, z, 1.8, 11), pick = hash(x * 3 + 1, z * 5 + 2);
            boolean stony = far < 1.5 && noise(x, z, 2.3, 2) > 0.42;
            if (stony) {
                if (pick < 0.22) set(x, g + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
                else if (pick > 0.84) set(x, g + 1, z, KoiContent.RIVER_PEBBLES.get().defaultBlockState());
                continue;
            }
            if (n < 0.30 && pick < 0.8) set(x, g + 1, z, pick < 0.28 ? leaf(Blocks.AZALEA_LEAVES) : pick < 0.36 ? leaf(Blocks.FLOWERING_AZALEA_LEAVES) : Blocks.FERN.defaultBlockState());
            else if (n > 0.62 && pick < 0.7) set(x, g + 1, z, (pick < 0.14 ? Blocks.BLUE_ORCHID : pick < 0.24 ? Blocks.ALLIUM : pick < 0.3 ? Blocks.LILY_OF_THE_VALLEY : Blocks.SHORT_GRASS).defaultBlockState());
        }
    }

    /** A few rafts of lotus near the banks; most of the water stays open, so the fish can be seen. */
    private void lotus() {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            if (!water(x, z) || taken[x][z] || deep[x][z] > 2) continue;
            double n = noise(x, z, 2.4, 13), pick = hash(x * 7 + 3, z * 11 + 5);
            if (n > 0.60 && pick < 0.62) set(x, 1, z, (pick < 0.16 ? ModNature.FLOWERING_LOTUS : ModNature.LOTUS_PAD).get().defaultBlockState());
        }
    }
}
