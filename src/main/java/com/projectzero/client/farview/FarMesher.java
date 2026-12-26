package com.projectzero.client.farview;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.farview.FarCells;
import com.projectzero.farview.FarTile;
import com.projectzero.sea.swell.SeaCover;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * Turns a tile of far land into quads, on a worker thread (§43). The fine levels stay blocks: flat tops, upright sides,
 * trees as solid crowns. From {@link #SLOPES} on a column is as wide as a hill, so the land is drawn as slopes, coloured
 * as the many small steps they stand for would look from afar.
 */
final class FarMesher {
    static final int SLOPES = 4;
    private static final int N = FarTile.N, W = FarTile.W;
    /**
     * The top byte of a colour, and the vertex's alpha: the open sea, lakes and rivers, walls with windows, or from
     * {@link FarPictures#FIRST} on the picture of a block that is laid over the colour. 255 is plain colour.
     */
    private static final int WAVES = 1 << 24, STILL = 2 << 24, HOUSE = 3 << 24, PLAIN = 255 << 24;
    private static final float WATER_LINE = 0.89F;

    /** A finished tile, waiting to go to the graphics card. */
    static final class Mesh implements AutoCloseable {
        private final ByteBufferBuilder memory;
        final @Nullable MeshData data;
        final float low, high;

        Mesh(ByteBufferBuilder memory, @Nullable MeshData data, float low, float high) {
            this.memory = memory;
            this.data = data;
            this.low = low;
            this.high = high;
        }

        @Override
        public void close() {
            if (data != null) data.close();
            memory.close();
        }
    }

    private final FarCells c;
    private final FarColors colors;
    private final int level, step;
    private final BufferBuilder out;
    /** How much of the sea there is in a column's water, as SeaCover works it out near by: it runs on a little way up rivers. */
    private final float[] sea;
    private float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;

    private FarMesher(int level, FarCells cells, FarColors colors, BufferBuilder out) {
        this.level = level;
        this.step = FarTile.cell(level);
        this.c = cells;
        this.colors = colors;
        this.out = out;
        this.sea = sea();
    }

    static Mesh nothing() { return new Mesh(new ByteBufferBuilder(16), null, 1, 0); }

    static Mesh build(int level, FarCells cells, FarColors colors) {
        ByteBufferBuilder memory = new ByteBufferBuilder(1 << 18);
        try {
            FarMesher m = new FarMesher(level, cells, colors, new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR));
            if (level < SLOPES) m.blocks();
            else m.slopes();
            return new Mesh(memory, m.out.build(), m.low, m.high);
        } catch (RuntimeException e) {
            memory.close();
            throw e;
        }
    }

    // ---------------------------------------------------------------- colours

    private float[] sea() {
        float[] s = new float[W * W];
        boolean some = false;
        for (int k = 0; k < s.length; k++) {
            s[k] = c.depth[k] <= 0 || c.ground[k] != colors.seaY ? -1 : colors.sea(c.biome[k]) ? 1 : 0;
            some |= s[k] > 0;
        }
        float fade = SeaCover.FADE * step / SeaCover.CELL;
        for (int pass = 0; some && fade < 1 && pass < 4; pass++) {
            for (int n = 0; n < s.length; n++) {
                int k = (pass & 1) == 0 ? n : s.length - 1 - n, x = k % W, z = k / W;
                if (s[k] < 0 || s[k] == 1) continue;
                if (x > 0) s[k] = Math.max(s[k], s[k - 1] - fade);
                if (x < W - 1) s[k] = Math.max(s[k], s[k + 1] - fade);
                if (z > 0) s[k] = Math.max(s[k], s[k - W] - fade);
                if (z < W - 1) s[k] = Math.max(s[k], s[k + W] - fade);
            }
        }
        return s;
    }

    private boolean has(int f, int k) { return (c.flags[k] & f) != 0; }

    private boolean upper(int k) { return c.top[k] != FarCells.NONE; }

    /** The upper part stands on the ground. */
    private boolean stands(int k) { return upper(k) && c.base[k] <= c.ground[k]; }

    private int floorTop(int k) {
        int col = colors.top(c.groundBlock[k], c.biome[k]);
        if (c.depth[k] > 0) {
            col = col & 0xFFFFFF | wet(k);
            if (c.depth[k] < 5) col = FarColors.mix(col, 0xA9B08F, 0.24 - 0.045 * c.depth[k]);
            // in few steps, or no two squares would be of one colour
            return sea[k] <= 0 ? col : FarColors.mix(col, colors.seaColor(c.biome[k], c.depth[k]), Math.round(sea[k] * 5) / 5.0);
        }
        return has(FarCells.SNOW, k) ? colors.snow() : col;
    }

    private int wet(int k) { return c.depth[k] <= 0 ? 0 : sea[k] > 0.5 ? WAVES : STILL; }

    private int floorSide(int k) {
        int block = !upper(k) && c.side[k] != 0 ? c.side[k] : c.groundBlock[k];
        return FarColors.mix(colors.side(block, c.biome[k]), floorTop(k), 0.4);
    }

    private int upperTop(int k) {
        int col = has(FarCells.GREEN, k) ? FarColors.mix(colors.grass(c.biome[k]), 0x2F4A1E, 0.35) : colors.top(c.topBlock[k], c.biome[k]);
        return has(FarCells.SNOW, k) ? FarColors.mix(col, FarColors.SNOW, 0.75) : col;
    }

    private int upperSide(int k) {
        int col = colors.side(c.side[k] != 0 && !has(FarCells.TRUNK, k) ? c.side[k] : c.topBlock[k], c.biome[k]);
        if (has(FarCells.HOUSE, k)) return col & 0xFFFFFF | HOUSE;
        return has(FarCells.SNOW, k) ? FarColors.mix(col, FarColors.SNOW, 0.35) : col;
    }

    private static int shade(int col, double s) {
        int r = (int) Math.min(255, (col >> 16 & 255) * s), g = (int) Math.min(255, (col >> 8 & 255) * s), b = (int) Math.min(255, (col & 255) * s);
        return col & PLAIN | r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------- fine levels

    private void blocks() {
        long[] tops = new long[N * N];
        // floors, where nothing stands on them
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                int k = at(i, j);
                tops[j * N + i] = stands(k) ? 0 : face(c.ground[k] + 1, c.depth[k] > 0 ? floorTop(k) : shade(floorTop(k), open(k, c.ground[k] + 1)));
            }
        }
        lay(tops, false);
        boolean any = false;
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                int k = at(i, j);
                any |= upper(k);
                tops[j * N + i] = !upper(k) ? 0 : face(c.top[k] + 1, shade(upperTop(k), open(k, c.top[k] + 1)));
            }
        }
        if (any) {
            lay(tops, false);
            for (int j = 0; j < N; j++) {
                for (int i = 0; i < N; i++) {
                    int k = at(i, j);
                    tops[j * N + i] = !upper(k) || c.base[k] <= c.ground[k] + 1 ? 0 : face(c.base[k], shade(upperSide(k), 0.45));
                }
            }
            lay(tops, true);
        }
        for (int d = 0; d < 4; d++) sides(d, any);
        for (int j = 0; any && j < N; j++) for (int i = 0; i < N; i++) if (has(FarCells.TRUNK, at(i, j))) trunk(i, j, at(i, j));
    }

    /** One block wide, however wide the column. */
    private void trunk(int i, int j, int k) {
        float x = i * step + (step - 1) / 2, z = j * step + (step - 1) / 2, y0 = c.ground[k] + 1, y1 = c.base[k];
        if (y0 >= y1) return;
        int bark = colors.side(c.side[k], c.biome[k]);
        for (int d = 0; d < 4; d++) upright(d, d < 2 ? z + d : x + d - 2, d < 2 ? x : z, (d < 2 ? x : z) + 1, y0, y1, y0, y1, shade(bark, LIGHT[d]));
    }

    private static final Block[] LAYER = {Blocks.DEEPSLATE, Blocks.ANDESITE, Blocks.STONE, Blocks.TUFF, Blocks.ANDESITE, Blocks.CALCITE, Blocks.STONE};

    /** The side of a rock tower: bands as SeaStackFeature lays them, turf and earth on top, and the crown of a small tree over that. */
    private void layers(int d, int row, int i, int k, int from, int to) {
        boolean tuft = has(FarCells.TUFT, k), bands = has(FarCells.LAYERS, k);
        int rock = tuft ? to - 4 : to;
        for (int y = from, next; y < to; y = next) {
            int block;
            if (y >= rock) {
                next = to;
                block = c.topBlock[k];
            } else if (!bands) {
                next = Math.min(rock, to);
                block = c.side[k];
            } else {
                int turf = rock - 2;
                if (y >= turf) {
                    next = Math.min(y + 1, rock);
                    block = Block.getId((y == rock - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState());
                } else {
                    int layer = Math.floorMod(Math.floorDiv(y, 3) + (y * 7 >> 4), 7);
                    next = y + 1;
                    while (next < turf && Math.floorMod(Math.floorDiv(next, 3) + (next * 7 >> 4), 7) == layer) next++;
                    next = Math.min(next, Math.max(turf, y + 1));
                    block = Block.getId(LAYER[layer].defaultBlockState());
                }
            }
            wall(d, row, i, 1, y, next, y, next, shade(colors.side(block, c.biome[k]), LIGHT[d]));
        }
    }

    private static int at(int i, int j) { return (j + 1) * W + i + 1; }

    private static long face(int y, int color) {
        return 1L << 62 | (long) (y + 1024) << 32 | color & 0xFFFFFFFFL;
    }

    /** How open to the sky a top is: less beside things that stand higher. */
    private double open(int k, int y) {
        int walls = 0;
        for (int n : new int[]{k - 1, k + 1, k - W, k + W}) {
            int over = c.peak(n) + 1 - y;
            walls += over > step * 2 ? 2 : over > step / 2 ? 1 : 0;
        }
        return 1 - Math.min(walls, 5) * 0.055;
    }

    /** Flat faces, joined into the largest squares of one height and colour. */
    private void lay(long[] f, boolean under) {
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; ) {
                long v = f[j * N + i];
                if (v == 0) {
                    i++;
                    continue;
                }
                int w = 1, h = 1;
                while (i + w < N && f[j * N + i + w] == v) w++;
                grow:
                while (j + h < N) {
                    for (int x = i; x < i + w; x++) if (f[(j + h) * N + x] != v) break grow;
                    h++;
                }
                for (int z = j; z < j + h; z++) for (int x = i; x < i + w; x++) f[z * N + x] = 0;
                int col = (int) v;
                float y = (int) (v >> 32 & 0xFFFFF) - 1024 - (water(col) ? 1 - WATER_LINE : 0);
                float x0 = i * step, x1 = (i + w) * step, z0 = j * step, z1 = (j + h) * step;
                if (under) {
                    vertex(x0, y, z1, col);
                    vertex(x0, y, z0, col);
                    vertex(x1, y, z0, col);
                    vertex(x1, y, z1, col);
                } else {
                    vertex(x0, y, z0, col);
                    vertex(x0, y, z1, col);
                    vertex(x1, y, z1, col);
                    vertex(x1, y, z0, col);
                }
                i += w;
            }
        }
    }

    private static boolean water(int col) { return col >>> 24 <= STILL >>> 24; }

    // directions: 0 to -z, 1 to +z, 2 to -x, 3 to +x
    private static final double[] LIGHT = {0.8, 0.8, 0.6, 0.6};

    private void sides(int d, boolean any) {
        int next = d == 0 ? -W : d == 1 ? W : d == 2 ? -1 : 1;
        Run ground = new Run(d), up = new Run(d), more = new Run(d);
        for (int row = 0; row < N; row++) {
            boolean edge = row == (d == 0 || d == 2 ? 0 : N - 1);
            for (int i = 0; i < N; i++) {
                int k = d < 2 ? at(i, row) : at(row, i), n = k + next;
                int own = c.ground[k] + 1, beside = c.ground[n] + 1, solidN = stands(n) ? c.top[n] + 1 : beside;
                // water lies a little lower than its block, and so must what holds it
                int brim = c.depth[k] > 0 ? own - 1 : own, bottom = Math.min(solidN, brim);
                // the neighbouring tile may be a coarser one: reach under its edge
                boolean drop = bottom < brim - 2;
                if (edge) bottom -= step * 2 + 3;
                // a pond on a cliff is held by rock, not by a wall of water
                if (drop && wet(k) != 0) ground.add(row, i, bottom, brim, shade(PLAIN | 0x7C7C7A, LIGHT[d]));
                else if (bottom < brim) ground.add(row, i, bottom, brim, wet(k) != 0 ? floorTop(k) : shade(floorSide(k), LIGHT[d]));
                else ground.end();
                if (!any) continue;
                if (!upper(k)) {
                    up.end();
                    more.end();
                    continue;
                }
                int from = stands(k) ? own : c.base[k], to = c.top[k] + 1;
                int nt = upper(n) ? c.top[n] + 1 : beside, nb = upper(n) && !stands(n) ? c.base[n] : Integer.MIN_VALUE;
                int col = shade(upperSide(k), LIGHT[d]);
                int f1 = Math.max(from, nb > from && nb < to ? nt : Math.max(nt, from));
                if (f1 < to && step <= 4 && (has(FarCells.LAYERS, k) || has(FarCells.TUFT, k))) {
                    up.end();
                    layers(d, row, i, k, f1, to);
                } else if (f1 < to) up.add(row, i, f1, to, col);
                else up.end();
                int t2 = Math.min(nb, to), f2 = Math.max(from, beside);
                if (nb != Integer.MIN_VALUE && f2 < t2) more.add(row, i, f2, t2, shade(col, 0.85));
                else more.end();
            }
            ground.end();
            up.end();
            more.end();
        }
    }

    /** Upright faces side by side with the same height and colour, drawn as one. */
    private final class Run {
        final int d;
        int row, start, length, y0, y1, col;

        Run(int d) { this.d = d; }

        void add(int row, int i, int y0, int y1, int col) {
            if (length > 0 && this.y0 == y0 && this.y1 == y1 && this.col == col) {
                length++;
                return;
            }
            end();
            this.row = row;
            start = i;
            length = 1;
            this.y0 = y0;
            this.y1 = y1;
            this.col = col;
        }

        void end() {
            if (length > 0) wall(d, row, start, length, y0, y1, y0, y1, col);
            length = 0;
        }
    }

    /** An upright face; the lower edge is a little darker. The heights at its two ends may differ. */
    private void wall(int d, int row, int start, int length, float a0, float a1, float b0, float b1, int col) {
        upright(d, (d == 0 || d == 2 ? row : row + 1) * step, start * step, (start + length) * step, a0, a1, b0, b1, col);
    }

    private void upright(int d, float p, float s, float e, float a0, float a1, float b0, float b1, int col) {
        int foot = water(col) ? col : shade(col, a1 - a0 > 3 ? 0.86 : 0.95);
        if (water(col) && a1 == (int) a1) {
            a1 += WATER_LINE;
            b1 += WATER_LINE;
        }
        switch (d) {
            case 0 -> {
                vertex(e, b1, p, col);
                vertex(e, b0, p, foot);
                vertex(s, a0, p, foot);
                vertex(s, a1, p, col);
            }
            case 1 -> {
                vertex(s, a1, p, col);
                vertex(s, a0, p, foot);
                vertex(e, b0, p, foot);
                vertex(e, b1, p, col);
            }
            case 2 -> {
                vertex(p, a1, s, col);
                vertex(p, a0, s, foot);
                vertex(p, b0, e, foot);
                vertex(p, b1, e, col);
            }
            default -> {
                vertex(p, b1, e, col);
                vertex(p, b0, e, foot);
                vertex(p, a0, s, foot);
                vertex(p, a1, s, col);
            }
        }
    }

    // ---------------------------------------------------------------- coarse levels

    /** What stands there is one of many trees, and part of the slope. */
    private boolean cover(int k) {
        return has(FarCells.WOODS, k) || has(FarCells.REAL, k) && stands(k) && c.top[k] - c.ground[k] < 24;
    }

    private void slopes() {
        float[] h = new float[W * W];
        for (int k = 0; k < h.length; k++) h[k] = c.depth[k] > 0 ? c.ground[k] + WATER_LINE : (cover(k) ? c.top[k] : c.ground[k]) + 1;
        int m = N + 1;
        float[] corner = new float[m * m];
        for (int j = 0; j < m; j++) {
            for (int i = 0; i < m; i++) {
                int k = j * W + i;
                float sum = 0, wet = Float.NaN;
                for (int n : new int[]{k, k + 1, k + W, k + W + 1}) {
                    sum += h[n];
                    if (c.depth[n] > 0) wet = h[n];
                }
                corner[j * m + i] = Float.isNaN(wet) ? sum / 4 : wet;
            }
        }
        long[] sea = new long[N * N];
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                int k = at(i, j);
                if (c.depth[k] > 0) {
                    sea[j * N + i] = face(c.ground[k] + 1, floorTop(k));
                    continue;
                }
                float a = corner[j * m + i], b = corner[(j + 1) * m + i], e = corner[(j + 1) * m + i + 1], f = corner[j * m + i + 1];
                double sx = Math.abs(f + e - a - b) / 2 / step, sz = Math.abs(b + e - a - f) / 2 / step;
                boolean trees = cover(k);
                int top = trees ? upperTop(k) : floorTop(k), side = trees ? upperSide(k) : floorSide(k);
                // hollows lie in shadow, ridges catch the light
                double hollow = ((h[k - 1] + h[k + 1] + h[k - W] + h[k + W]) / 4 - h[k]) / step;
                double light = 1 - Math.clamp(hollow * 0.5, -0.06, 0.22);
                int col = PLAIN | blend(top, side, sx * 0.6, sz * 0.8, (sx + sz), light);
                vertex(i * step, a, j * step, col);
                vertex(i * step, b, (j + 1) * step, col);
                vertex((i + 1) * step, e, (j + 1) * step, col);
                vertex((i + 1) * step, f, j * step, col);
                if (upper(k) && !trees) box(i, j, k);
            }
        }
        lay(sea, false);
        // reach under the edge of a coarser neighbour
        float deep = step * 0.75F + 8;
        for (int i = 0; i < N; i++) {
            skirt(0, 0, i, corner[i], corner[i + 1], deep, at(i, 0));
            skirt(1, N - 1, i, corner[N * m + i], corner[N * m + i + 1], deep, at(i, N - 1));
            skirt(2, 0, i, corner[i * m], corner[(i + 1) * m], deep, at(0, i));
            skirt(3, N - 1, i, corner[i * m + N], corner[(i + 1) * m + N], deep, at(N - 1, i));
        }
    }

    private void skirt(int d, int row, int i, float a, float b, float deep, int k) {
        wall(d, row, i, 1, a - deep, a, b - deep, b, wet(k) != 0 ? floorTop(k) : shade(floorSide(k), LIGHT[d]) | PLAIN);
    }

    private static int blend(int top, int side, double x, double z, double steep, double light) {
        double w = 1 / (1 + steep) * light;
        int out = 0;
        for (int s = 16; s >= 0; s -= 8) out = out << 8 | (int) Math.clamp(((top >> s & 255) + (side >> s & 255) * (x + z)) * w, 0, 255);
        return out;
    }

    /** A tower or a floating island among the slopes. */
    private void box(int i, int j, int k) {
        float y0 = stands(k) ? c.ground[k] - step / 2F : c.base[k], y1 = c.top[k] + 1;
        int roof = upperTop(k);
        vertex(i * step, y1, j * step, roof);
        vertex(i * step, y1, (j + 1) * step, roof);
        vertex((i + 1) * step, y1, (j + 1) * step, roof);
        vertex((i + 1) * step, y1, j * step, roof);
        for (int d = 0; d < 4; d++) {
            int next = d == 0 ? -W : d == 1 ? W : d == 2 ? -1 : 1;
            float from = y0;
            if (upper(k + next) && !cover(k + next) && c.base[k + next] <= c.base[k]) from = Math.max(from, c.top[k + next] + 1);
            if (from < y1) wall(d, d < 2 ? j : i, d < 2 ? i : j, 1, from, y1, from, y1, shade(upperSide(k), LIGHT[d]));
        }
    }

    private void vertex(float x, float y, float z, int col) {
        low = Math.min(low, y);
        high = Math.max(high, y);
        out.addVertex(x, y, z).setColor(col >> 16 & 255, col >> 8 & 255, col & 255, col >>> 24);
    }
}
