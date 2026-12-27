package com.projectzero.farview;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Columns of land as seen from far away (DESIGN-DOCUMENT §43). Each has a floor (the ground, or the sea's surface with
 * its depth) and over it any number of layers of blocks with air between them: a trunk, the crown on it, the deck of a
 * bridge, a house's roof, a sky island. Heights are the y of the top block. Blocks are the game's state ids and biomes
 * ids of the level's registry; both only hold within one run of the server.
 */
public final class FarCells {
    /** Snow lies on top; read from a real chunk; woods seen as one roof. */
    public static final byte SNOW = 1, REAL = 4, WOODS = 8;
    /** A house nobody has been to, which gets windows. */
    public static final byte HOUSE = -128;

    public final int size;
    /** Floor: y of the top block, or of the water's surface. */
    public final short[] ground;
    public final int[] groundBlock;
    /** Blocks of water over the bed, 0 for dry land. */
    public final byte[] depth;
    public final int[] biome;
    /** What the floor's sides are made of, 0 to go by its top. */
    public final int[] side;
    /** Layers over the floor, lowest first, see {@link #layer}; null for none. Never changed once set, so columns share them. */
    public final long[][] layers;
    public final byte[] flags;

    public FarCells(int size) {
        this.size = size;
        ground = new short[size];
        groundBlock = new int[size];
        depth = new byte[size];
        biome = new int[size];
        side = new int[size];
        layers = new long[size][];
        flags = new byte[size];
    }

    // ---------------------------------------------------------------- layers

    /** Blocks of one kind from {@code low} to {@code high}, both included. */
    public static long layer(int low, int high, int block) {
        return (long) (low + 4096) << 48 | (long) (high + 4096) << 32 | block & 0xFFFFFFFFL;
    }

    public static int low(long layer) { return (int) (layer >>> 48) - 4096; }

    public static int high(long layer) { return (int) (layer >>> 32 & 0xFFFF) - 4096; }

    public static int block(long layer) { return (int) layer; }

    /** Lays blocks over what is there: they take the place of what was at their height. */
    public void add(int i, int low, int high, int block) {
        low = Math.max(low, ground[i] + 1);
        if (high < low) return;
        long[] old = layers[i];
        if (old == null) {
            layers[i] = new long[]{layer(low, high, block)};
            return;
        }
        long[] out = new long[old.length + 2];
        int n = 0;
        boolean in = false;
        for (long l : old) {
            int a = low(l), b = high(l), k = block(l);
            if (a < low) out[n++] = layer(a, Math.min(b, low - 1), k);
            if (b >= low && !in) {
                out[n++] = layer(low, high, block);
                in = true;
            }
            if (b > high) out[n++] = layer(Math.max(a, high + 1), b, k);
        }
        if (!in) out[n++] = layer(low, high, block);
        layers[i] = n == out.length ? out : Arrays.copyOf(out, n);
    }

    public void copy(int to, FarCells from, int i) {
        ground[to] = from.ground[i];
        groundBlock[to] = from.groundBlock[i];
        depth[to] = from.depth[i];
        biome[to] = from.biome[i];
        side[to] = from.side[i];
        layers[to] = from.layers[i];
        flags[to] = from.flags[i];
    }

    public boolean same(int a, FarCells o, int b) {
        return ground[a] == o.ground[b] && groundBlock[a] == o.groundBlock[b] && depth[a] == o.depth[b] && side[a] == o.side[b]
                && flags[a] == o.flags[b] && Arrays.equals(layers[a], o.layers[b]);
    }

    public boolean same(@Nullable FarCells o) {
        if (o == null || o.size != size) return false;
        for (int i = 0; i < size; i++) if (!same(i, o, i)) return false;
        return true;
    }

    public void clearTop(int i) {
        layers[i] = null;
        flags[i] &= ~(HOUSE | WOODS);
    }

    /** The highest thing in the column. */
    public int peak(int i) {
        long[] l = layers[i];
        return l == null ? ground[i] : Math.max(ground[i], high(l[l.length - 1]));
    }
}
