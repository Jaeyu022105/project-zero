package com.projectzero.farview;

import java.util.Arrays;

/**
 * Columns of land as seen from far away (DESIGN-DOCUMENT §43). Each has a floor (the ground, or the sea's surface with
 * its depth) and may have something standing on or floating over it: a tree's crown, a house, a sky island. Heights are
 * the y of the top block. Blocks are the game's state ids and biomes ids of the level's registry; both only hold
 * within one run of the server.
 */
public final class FarCells {
    /** No upper part. */
    public static final short NONE = Short.MIN_VALUE;
    /** Snow lies on top; the top is overgrown although its sides are bare rock; read from a real chunk; woods seen as one roof. */
    public static final byte SNOW = 1, GREEN = 2, REAL = 4, WOODS = 8;
    /** A crown on a thin trunk down to the ground, made of what {@link #side} says; rock in layers; a small tree on top of it. */
    public static final byte TRUNK = 16, LAYERS = 32, TUFT = 64;
    /** Walls of a house nobody has been to, which get windows. */
    public static final byte HOUSE = -128;

    public final int size;
    /** Floor: y of the top block, or of the water's surface. */
    public final short[] ground;
    public final int[] groundBlock;
    /** Blocks of water over the bed, 0 for dry land. */
    public final byte[] depth;
    public final int[] biome;
    /** Upper part: top block, and the lowest block of it (at or under the floor: it stands on the ground). */
    public final short[] top, base;
    public final int[] topBlock;
    /** What the sides of the highest part are made of, 0 to go by its top. */
    public final int[] side;
    public final byte[] flags;

    public FarCells(int size) {
        this.size = size;
        ground = new short[size];
        groundBlock = new int[size];
        depth = new byte[size];
        biome = new int[size];
        top = new short[size];
        base = new short[size];
        topBlock = new int[size];
        side = new int[size];
        flags = new byte[size];
        Arrays.fill(top, NONE);
    }

    public void copy(int to, FarCells from, int i) {
        ground[to] = from.ground[i];
        groundBlock[to] = from.groundBlock[i];
        depth[to] = from.depth[i];
        biome[to] = from.biome[i];
        top[to] = from.top[i];
        base[to] = from.base[i];
        topBlock[to] = from.topBlock[i];
        side[to] = from.side[i];
        flags[to] = from.flags[i];
    }

    public boolean same(int a, FarCells o, int b) {
        return ground[a] == o.ground[b] && groundBlock[a] == o.groundBlock[b] && depth[a] == o.depth[b] && top[a] == o.top[b]
                && base[a] == o.base[b] && topBlock[a] == o.topBlock[b] && side[a] == o.side[b] && flags[a] == o.flags[b];
    }

    public void clearTop(int i) {
        top[i] = NONE;
        base[i] = 0;
        topBlock[i] = 0;
        side[i] = 0;
        flags[i] &= ~(TRUNK | LAYERS | TUFT | HOUSE);
    }

    /** The highest thing in the column. */
    public int peak(int i) {
        return Math.max(ground[i], top[i]);
    }
}
