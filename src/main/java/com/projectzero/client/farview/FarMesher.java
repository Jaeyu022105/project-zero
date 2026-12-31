package com.projectzero.client.farview;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.projectzero.farview.FarCells;
import com.projectzero.farview.FarTile;
import com.projectzero.sea.swell.SeaCover;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

/**
 * Turns a tile of far land into quads, on a worker thread (§43). The fine levels stay blocks: flat tops, upright sides,
 * trees as solid crowns. From {@link #SLOPES} on a column is as wide as a hill, so the land is drawn as slopes, coloured
 * as the many small steps they stand for would look from afar.
 */
final class FarMesher {
    static final int SLOPES = 5;
    private static final int N = FarTile.N, W = FarTile.W;
    /**
     * The top byte of a colour, and the vertex's alpha: the open sea, lakes and rivers, walls with windows, or from
     * {@link FarPictures#FIRST} on the picture of a block that is laid over the colour. 255 is plain colour.
     */
    private static final int WAVES = 1 << 24, STILL = 2 << 24, HOUSE = 3 << 24, PLAIN = 255 << 24;
    private static final float WATER_LINE = 0.89F;

    /**
     * A corner in 8 bytes, half of what the game's own formats need: x and z in cells of the tile (7 bits each), y in 64ths
     * of a block from {@link #BOTTOM} on (18 bits), then the colour. far_land.vsh takes it apart.
     */
    static final VertexFormat FORMAT = VertexFormat.builder().add("Place", VertexFormatElement.UV1).add("Color", VertexFormatElement.COLOR).build();
    private static final int BOTTOM = -1536;

    /** A finished tile, waiting to go to the graphics card. */
    static final class Mesh implements AutoCloseable {
        private final ByteBufferBuilder memory;
        final @Nullable MeshData data;
        final float low, high;
        /** Where the tops end, the undersides, and the sides to each of the four directions, in corners; whole slopes count as tops. */
        final int[] ends;

        Mesh(ByteBufferBuilder memory, @Nullable MeshData data, float low, float high, int[] ends) {
            this.ends = ends;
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
    private final ByteBufferBuilder out;
    /** How much of the sea there is in a column's water, as SeaCover works it out near by: it runs on a little way up rivers. */
    private final float[] sea;
    private final int[] ends = new int[6];
    private int corners;
    private float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;

    private FarMesher(int level, FarCells cells, FarColors colors, ByteBufferBuilder out) {
        this.level = level;
        this.step = FarTile.cell(level);
        this.c = cells;
        this.colors = colors;
        this.out = out;
        this.sea = sea();
    }

    static Mesh nothing() { return new Mesh(new ByteBufferBuilder(16), null, 1, 0, new int[6]); }

    static Mesh build(int level, FarCells cells, FarColors colors) {
        ByteBufferBuilder memory = new ByteBufferBuilder(1 << 18);
        try {
            FarMesher m = new FarMesher(level, cells, colors, memory);
            if (level < SLOPES) m.blocks();
            else {
                m.slopes();
                java.util.Arrays.fill(m.ends, m.corners);
            }
            ByteBufferBuilder.Result all = m.corners == 0 ? null : memory.build();
            MeshData data = all == null ? null : new MeshData(all, new MeshData.DrawState(FORMAT, m.corners, VertexFormat.Mode.QUADS.indexCount(m.corners),
                    VertexFormat.Mode.QUADS, VertexFormat.IndexType.least(m.corners)));
            return new Mesh(memory, data, m.low, m.high, m.ends);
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

    private boolean upper(int k) { return c.layers[k] != null; }

    /** Something fills the column at that height. */
    private boolean solid(int k, int y) {
        if (y <= c.ground[k]) return true;
        long[] l = c.layers[k];
        if (l != null) for (long v : l) if (y >= FarCells.low(v) && y <= FarCells.high(v)) return true;
        return false;
    }

    private int floorTop(int k) {
        int col = colors.top(c.groundBlock[k], c.biome[k]);
        if (c.depth[k] > 0) {
            // a pool one block deep is as pale as its floor, like near by
            col = (c.depth[k] < 5 ? FarColors.mix(colors.seaColor(c.biome[k], c.depth[k]), 0x5FB2CC, 0.5 - 0.1 * c.depth[k]) : col) & 0xFFFFFF | wet(k);
            // in few steps, or no two squares would be of one colour
            return sea[k] <= 0 ? col : FarColors.mix(col, colors.seaColor(c.biome[k], c.depth[k]), Math.round(sea[k] * 5) / 5.0);
        }
        return has(FarCells.SNOW, k) ? colors.snow() : col;
    }

    private int wet(int k) { return c.depth[k] <= 0 ? 0 : sea[k] > 0.5 ? WAVES : STILL; }

    private int floorSide(int k) {
        return FarColors.mix(colors.side(c.side[k] != 0 ? c.side[k] : c.groundBlock[k], c.biome[k]), floorTop(k), c.side[k] != 0 ? 0.15 : 0.4);
    }

    private int layerTop(int k, int n) {
        int col = colors.top(FarCells.block(c.layers[k][n]), c.biome[k]);
        return has(FarCells.SNOW, k) && n == c.layers[k].length - 1 ? FarColors.mix(col, FarColors.SNOW, 0.8) : col;
    }

    private int layerSide(int k, int n) {
        int col = colors.side(FarCells.block(c.layers[k][n]), c.biome[k]);
        // the walls have windows, the roof on them none
        if (has(FarCells.HOUSE, k) && n < c.layers[k].length - 1) return col & 0xFFFFFF | HOUSE;
        return has(FarCells.SNOW, k) && n == c.layers[k].length - 1 && colors.leaves(FarCells.block(c.layers[k][n])) ? FarColors.mix(col, FarColors.SNOW, 0.3) : col;
    }

    private int upperTop(int k) { return layerTop(k, c.layers[k].length - 1); }

    private int upperSide(int k) { return layerSide(k, c.layers[k].length - 1); }

    private static int shade(int col, double s) {
        int r = (int) Math.min(255, (col >> 16 & 255) * s), g = (int) Math.min(255, (col >> 8 & 255) * s), b = (int) Math.min(255, (col & 255) * s);
        return col & PLAIN | r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------- fine levels

    /** Crowns this high over the ground can be looked at from below, and are left open. */
    private static final int LOFTY = 30;

    private boolean roofed(int k) {
        long[] l = c.layers[k];
        return l != null && colors.leaves(FarCells.block(l[l.length - 1])) && FarCells.high(l[l.length - 1]) - c.ground[k] < LOFTY;
    }

    /**
     * Deep in thick woods, where crown stands beside crown, no one sees the ground from afar: the crowns are taken to
     * reach down to it there. The first trees of a wood keep their trunks and the air between them. That leaves out more
     * than half of all there would be to draw.
     */
    private void thicken() {
        boolean[] deep = new boolean[W * W];
        for (int j = 0; j < W; j++) {
            for (int i = 0; i < W; i++) {
                // a tree in wide cells is no more than a block of green
                // what stands round the neighbouring tile's columns is not known here: a wrong guess would leave a hole as high as a tree
                boolean edge = i == 0 || j == 0 || i == W - 1 || j == W - 1, all = step < 4 ? !edge : roofed(j * W + i);
                for (int z = j - 1; step < 4 && all && z <= j + 1; z++) {
                    for (int x = i - 1; all && x <= i + 1; x++) all = roofed(z * W + x);
                }
                deep[j * W + i] = all;
            }
        }
        for (int k = 0; k < deep.length; k++) {
            if (!deep[k]) continue;
            long[] l = c.layers[k];
            c.layers[k] = new long[]{FarCells.layer(c.ground[k] + 1, Math.max(c.ground[k] + 1, FarCells.high(l[l.length - 1])), FarCells.block(l[l.length - 1]))};
        }
    }

    /** Small gaps inside a crown only show the leaves behind them, and vines hang too thin for wide cells. */
    private void close() {
        int gap = step + 1;
        for (int k = 0; k < W * W; k++) {
            long[] l = c.layers[k];
            if (l == null || l.length < 2) continue;
            long[] out = new long[l.length];
            int n = 0;
            for (int m = 0; m < l.length; m++) {
                int block = FarCells.block(l[m]);
                if (step > 1 && m + 1 < l.length && colors.vines(block) && FarCells.low(l[m]) > (m == 0 ? c.ground[k] : FarCells.high(l[m - 1])) + 1) continue;
                if (n > 0 && colors.leaves(block) && colors.leaves(FarCells.block(out[n - 1])) && FarCells.low(l[m]) - FarCells.high(out[n - 1]) <= gap + 1) {
                    out[n - 1] = FarCells.layer(FarCells.low(out[n - 1]), FarCells.high(l[m]), block);
                } else out[n++] = l[m];
            }
            if (n < l.length) c.layers[k] = java.util.Arrays.copyOf(out, n);
        }
    }

    /**
     * Wide cells stand in steps as wide or half as wide as they are: what is lost is less than a pixel from where they are seen, and
     * gentle land falls into large even squares instead of thousands of small ones. Always up, so that lakes keep their banks.
     */
    private void steps() {
        int u = step >= 8 ? step : step / 2;
        for (int k = 0; step > 1 && k < W * W; k++) {
            int g = c.ground[k], to = c.depth[k] > 0 ? g : up(g, u);
            long[] l = c.layers[k];
            if (l != null) {
                long[] out = new long[l.length];
                int n = 0, under = to;
                for (int m = 0; m < l.length; m++) {
                    boolean on = FarCells.low(l[m]) <= (m == 0 ? g : FarCells.high(l[m - 1])) + 1;
                    int low = on ? under + 1 : Math.max(under + 1, Math.floorDiv(FarCells.low(l[m]), u) * u);
                    int high = up(FarCells.high(l[m]), colors.leaves(FarCells.block(l[m])) ? step : u);
                    if (high < low) continue;
                    out[n++] = FarCells.layer(low, high, FarCells.block(l[m]));
                    under = high;
                }
                c.layers[k] = n == 0 ? null : n < l.length ? java.util.Arrays.copyOf(out, n) : out;
            }
            c.ground[k] = (short) to;
        }
    }

    /** The y of a top block raised to the next step. */
    private static int up(int y, int u) { return -Math.floorDiv(-(y + 1), u) * u - 1; }

    private void blocks() {
        close();
        steps();
        thicken();
        long[] faces = new long[N * N];
        // from the sky down: the highest top of every column, then the ones under it
        for (int pass = 0, left = 1; left > 0; pass++) {
            left = 0;
            for (int j = 0; j < N; j++) {
                for (int i = 0; i < N; i++) {
                    int k = at(i, j), n = pass;
                    long[] l = c.layers[k];
                    int all = l == null ? 0 : l.length, m = all - 1;
                    // skip what has the next layer right on it
                    for (; m >= 0; m--) if ((m == all - 1 || FarCells.low(l[m + 1]) > FarCells.high(l[m]) + 1) && n-- == 0) break;
                    faces[j * N + i] = 0;
                    if (m >= 0) {
                        int y = FarCells.high(l[m]) + 1;
                        faces[j * N + i] = face(y, shade(layerTop(k, m), open(k, y, m + 1)));
                        left++;
                    } else if (n == 0 && (all == 0 || FarCells.low(l[0]) > c.ground[k] + 1)) {
                        int y = c.ground[k] + 1;
                        faces[j * N + i] = face(y, c.depth[k] > 0 ? floorTop(k) : shade(floorTop(k), open(k, y, 0)));
                        left++;
                    }
                }
            }
            if (left > 0) lay(faces, false);
        }
        ends[0] = corners;
        for (int pass = 0, left = 1; left > 0; pass++) {
            left = 0;
            for (int j = 0; j < N; j++) {
                for (int i = 0; i < N; i++) {
                    int k = at(i, j), n = pass, m = 0;
                    long[] l = c.layers[k];
                    int all = l == null ? 0 : l.length;
                    for (; m < all; m++) if (FarCells.low(l[m]) > (m == 0 ? c.ground[k] : FarCells.high(l[m - 1])) + 1 && n-- == 0) break;
                    // the underside of a low crown is never seen from so far off
                    boolean seen = m < all && !(colors.leaves(FarCells.block(l[m])) && FarCells.low(l[m]) - c.ground[k] < LOFTY);
                    faces[j * N + i] = !seen ? 0 : face(FarCells.low(l[m]), shade(layerSide(k, m), 0.45));
                    if (m < all) left++;
                }
            }
            if (left > 0) lay(faces, true);
        }
        ends[1] = corners;
        for (int d = 0; d < 4; d++) {
            sides(d);
            ends[2 + d] = corners;
        }
    }

    private static int at(int i, int j) { return (j + 1) * W + i + 1; }

    private static long face(int y, int color) {
        return 1L << 62 | (long) (y + 1024) << 32 | color & 0xFFFFFFFFL;
    }

    /** How much light a top gets: less beside things that stand higher, and less under a crown or a bridge, the closer the darker. */
    private double open(int k, int y, int over) {
        int walls = 0;
        for (int n : new int[]{k - 1, k + 1, k - W, k + W}) walls += (solid(n, y + step / 2) ? 1 : 0) + (solid(n, y + step * 2) ? 1 : 0);
        double light = 1 - (step < 4 ? Math.min(walls, 5) : walls > 2 ? 3.5 : 0) * 0.055;
        long[] l = c.layers[k];
        if (l != null && over < l.length) light *= FarCells.low(l[over]) - y < 6 ? 0.6 : 0.74;
        return light;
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

    private void sides(int d) {
        int next = d == 0 ? -W : d == 1 ? W : d == 2 ? -1 : 1;
        Runs runs = new Runs(d);
        for (int row = 0; row < N; row++) {
            boolean edge = row == (d == 0 || d == 2 ? 0 : N - 1);
            for (int i = 0; i < N; i++) {
                int k = d < 2 ? at(i, row) : at(row, i), n = k + next;
                int own = c.ground[k] + 1, beside = c.ground[n] + 1;
                // water lies a little lower than its block, and so must what holds it
                int brim = c.depth[k] > 0 ? own - 1 : own, bottom = Math.min(beside, brim);
                // a pond on a cliff is held by rock, not by a wall of water
                boolean drop = bottom < brim - 2, water = wet(k) != 0;
                int col = water && drop ? shade(PLAIN | 0x7C7C7A, LIGHT[d]) : water ? floorTop(k) : shade(floorSide(k), LIGHT[d] * nook(n, next, edge, bottom, brim));
                // the neighbouring tile may be a coarser one: reach under its edge
                if (edge) runs.add(row, i, bottom - step * 2 - 3, bottom, col);
                free(runs, row, i, n, bottom, brim, col);
                // the rim of water that stands over its bank
                if (water && beside <= brim && (drop || bottom == brim)) runs.add(row, i, brim, brim, floorTop(k));
                long[] l = c.layers[k];
                for (int m = 0; l != null && m < l.length; m++) {
                    int low = FarCells.low(l[m]), best = m, tall = FarCells.high(l[m]) - low;
                    boolean crown = colors.leaves(FarCells.block(l[m]));
                    // a crown of mixed leaves is one wall, and thin seams in rock take the colour of what is thicker beside them
                    while (m + 1 < l.length && FarCells.low(l[m + 1]) == FarCells.high(l[m]) + 1 && colors.leaves(FarCells.block(l[m + 1])) == crown) {
                        int more = FarCells.high(l[m + 1]) - FarCells.low(l[m + 1]);
                        if (!crown && more >= step && tall >= step) break;
                        m++;
                        if (more <= tall && !crown) continue;
                        tall = more;
                        best = m;
                    }
                    int high = FarCells.high(l[m]) + 1;
                    if (high > beside) free(runs, row, i, n, Math.max(low, beside), high, shade(layerSide(k, best), crown ? LIGHT[d] : LIGHT[d] * nook(n, next, edge, Math.max(low, beside), high)));
                }
                runs.next();
            }
            runs.end();
        }
    }

    /**
     * How much light reaches a cliff's face from the column {@code n} before it: less in a corner, less still in a crack
     * or a slot. Without it a cliff of one kind of rock is a flat grey curtain.
     */
    private double nook(int n, int next, boolean edge, int from, int to) {
        if (to - from < 3) return 1;
        int y = (from + to) / 2, along = Math.abs(next) == 1 ? W : 1, walls = 0;
        if (solid(n - along, y)) walls++;
        if (solid(n + along, y)) walls++;
        if (!edge && solid(n + next, y)) walls++;
        return 1 - 0.13 * walls;
    }

    /** Adds the parts of a face that the neighbour's layers leave open. */
    private void free(Runs runs, int row, int i, int n, int from, int to, int col) {
        long[] l = c.layers[n];
        if (l != null) for (long v : l) {
            int low = FarCells.low(v), high = FarCells.high(v) + 1;
            if (high <= from) continue;
            if (low >= to) break;
            // in the shade of what hangs over it there
            if (low > from) runs.add(row, i, from, low, water(col) ? col : shade(col, 0.68));
            from = high;
        }
        if (from < to) runs.add(row, i, from, to, col);
    }

    /** Upright faces side by side with the same height and colour, drawn as one. */
    private final class Runs {
        /** Bottom, top, colour, start. */
        private int[] last = new int[64], now = new int[64];
        private final int d;
        private int lasts, nows, row, at;

        Runs(int d) { this.d = d; }

        void add(int row, int i, int y0, int y1, int col) {
            this.row = row;
            at = i;
            if (nows + 4 > now.length) now = java.util.Arrays.copyOf(now, now.length * 2);
            int start = i;
            for (int k = 0; k < lasts; k += 4) {
                if (last[k + 3] >= 0 && last[k] == y0 && last[k + 1] == y1 && last[k + 2] == col) {
                    start = last[k + 3];
                    last[k + 3] = -1;
                    break;
                }
            }
            now[nows++] = y0;
            now[nows++] = y1;
            now[nows++] = col;
            now[nows++] = start;
        }

        /** The column is done: what doesn't go on from the one before ends there. */
        void next() {
            for (int k = 0; k < lasts; k += 4) if (last[k + 3] >= 0) wall(d, row, last[k + 3], ends - last[k + 3], last[k], last[k + 1], last[k], last[k + 1], last[k + 2]);
            int[] t = last;
            last = now;
            now = t;
            lasts = nows;
            nows = 0;
            ends = at + 1;
        }

        private int ends;

        void end() {
            next();
            lasts = 0;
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

    /** What stands there is one of many trees or houses, and part of the slope; not so a bridge. */
    private boolean cover(int k) {
        long[] l = c.layers[k];
        if (l == null) return false;
        return has(FarCells.WOODS, k) || has(FarCells.REAL, k) && c.peak(k) - c.ground[k] < 24
                && (FarCells.low(l[0]) <= c.ground[k] + 2 || colors.leaves(FarCells.block(l[l.length - 1])));
    }

    private void slopes() {
        float[] h = new float[W * W];
        for (int k = 0; k < h.length; k++) h[k] = c.depth[k] > 0 ? c.ground[k] + WATER_LINE : (cover(k) ? c.peak(k) : c.ground[k]) + 1;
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
                if (upper(k) && !trees) for (int n = 0; n < c.layers[k].length; n++) box(i, j, k, n);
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

    /** A layer of a tower or a floating island among the slopes. */
    private void box(int i, int j, int k, int n) {
        long[] l = c.layers[k];
        float y0 = FarCells.low(l[n]), y1 = FarCells.high(l[n]) + 1;
        if (n == 0 && y0 <= c.ground[k] + 1) y0 -= step / 2F;
        if (n == l.length - 1 || FarCells.low(l[n + 1]) > y1) {
            int roof = layerTop(k, n);
            vertex(i * step, y1, j * step, roof);
            vertex(i * step, y1, (j + 1) * step, roof);
            vertex((i + 1) * step, y1, (j + 1) * step, roof);
            vertex((i + 1) * step, y1, j * step, roof);
        }
        for (int d = 0; d < 4; d++) {
            int next = k + (d == 0 ? -W : d == 1 ? W : d == 2 ? -1 : 1);
            if (solid(next, (int) y0) && solid(next, (int) y1 - 1)) continue;
            wall(d, d < 2 ? j : i, d < 2 ? i : j, 1, y0, y1, y0, y1, shade(layerSide(k, n), LIGHT[d]));
        }
    }

    private void vertex(float x, float y, float z, int col) {
        low = Math.min(low, y);
        high = Math.max(high, y);
        corners++;
        int cx = Math.round(x / step), cz = Math.round(z / step), up = Math.clamp(Math.round((y - BOTTOM) * 64), 0, (1 << 18) - 1);
        long at = out.reserve(8);
        MemoryUtil.memPutShort(at, (short) (cx | cz << 7 | up >> 16 << 14));
        MemoryUtil.memPutShort(at + 2, (short) up);
        MemoryUtil.memPutByte(at + 4, (byte) (col >> 16));
        MemoryUtil.memPutByte(at + 5, (byte) (col >> 8));
        MemoryUtil.memPutByte(at + 6, (byte) col);
        MemoryUtil.memPutByte(at + 7, (byte) (col >>> 24));
    }
}
