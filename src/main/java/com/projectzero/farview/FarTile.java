package com.projectzero.farview;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * A square of far land: {@link #N} x {@link #N} columns, 1, 2, 4 ... blocks apart by its level, with one more row on
 * every side so that a tile knows how high its neighbours stand at its edge.
 */
public final class FarTile {
    public static final int N = 64, W = N + 2, LEVELS = 11;

    public final int level, x, z;
    public final FarCells cells;

    public FarTile(int level, int x, int z, FarCells cells) {
        this.level = level;
        this.x = x;
        this.z = z;
        this.cells = cells;
    }

    /** Blocks between two columns. */
    public static int cell(int level) { return 1 << level; }

    /** Blocks along a side of a tile. */
    public static int span(int level) { return N * cell(level); }

    // 4 bits of level, 30 bits each of x and z
    public static long key(int level, int x, int z) {
        return (long) level << 60 | (x & 0x3FFFFFFFL) << 30 | (z & 0x3FFFFFFFL);
    }

    public static int level(long key) { return (int) (key >>> 60); }

    public static int x(long key) { return (int) (key >> 30 << 2) >> 2; }

    public static int z(long key) { return (int) (key << 2) >> 2; }

    // ---------------------------------------------------------------- bytes

    public static byte[] pack(FarCells c) {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer(c.size * 8));
        shorts(b, c.ground);
        ids(b, c.groundBlock);
        b.writeBytes(c.depth);
        ids(b, c.biome);
        b.writeBytes(c.flags);
        ids(b, c.side);
        // how many layers each column has, then all of them in a row
        int all = 0;
        for (long[] l : c.layers) {
            b.writeByte(l == null ? 0 : Math.min(l.length, 255));
            all += l == null ? 0 : Math.min(l.length, 255);
        }
        b.writeVarInt(all);
        if (all > 0) {
            short[] low = new short[all], high = new short[all];
            int[] block = new int[all];
            int n = 0;
            for (int i = 0; i < c.size; i++) {
                long[] l = c.layers[i];
                for (int k = l == null ? 0 : Math.max(0, l.length - 255); l != null && k < l.length; k++, n++) {
                    low[n] = (short) (FarCells.low(l[k]) - c.ground[i]);
                    high[n] = (short) (FarCells.high(l[k]) - FarCells.low(l[k]));
                    block[n] = FarCells.block(l[k]);
                }
            }
            shorts(b, low);
            shorts(b, high);
            ids(b, block);
        }
        byte[] raw = new byte[b.readableBytes()];
        b.readBytes(raw);
        b.release();
        Deflater d = new Deflater(Deflater.BEST_SPEED);
        d.setInput(raw);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length / 4 + 64);
        byte[] part = new byte[8192];
        while (!d.finished()) out.write(part, 0, d.deflate(part));
        d.end();
        return out.toByteArray();
    }

    /** Null if the bytes are no tile. */
    public static @Nullable FarCells unpack(byte[] packed, int size) {
        int limit = size * 96 + (1 << 16);
        Inflater inf = new Inflater();
        try {
            inf.setInput(packed);
            ByteArrayOutputStream raw = new ByteArrayOutputStream(size * 8);
            byte[] part = new byte[8192];
            while (!inf.finished()) {
                int n = inf.inflate(part);
                if (n == 0 && (inf.needsInput() || inf.needsDictionary()) || raw.size() > limit) return null;
                raw.write(part, 0, n);
            }
            FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(raw.toByteArray()));
            FarCells c = new FarCells(size);
            shorts(b, c.ground, size);
            ids(b, c.groundBlock, size);
            b.readBytes(c.depth);
            ids(b, c.biome, size);
            b.readBytes(c.flags);
            ids(b, c.side, size);
            byte[] many = new byte[size];
            b.readBytes(many);
            int all = b.readVarInt(), sum = 0;
            for (byte m : many) sum += m & 255;
            if (sum != all) return null;
            if (all > 0) {
                short[] low = new short[all], high = new short[all];
                int[] block = new int[all];
                shorts(b, low, all);
                shorts(b, high, all);
                ids(b, block, all);
                for (int i = 0, n = 0; i < size; i++) {
                    if (many[i] == 0) continue;
                    long[] l = c.layers[i] = new long[many[i] & 255];
                    for (int k = 0; k < l.length; k++, n++) l[k] = FarCells.layer(c.ground[i] + low[n], c.ground[i] + low[n] + high[n], block[n]);
                }
            }
            return c;
        } catch (DataFormatException | RuntimeException e) {
            return null;
        } finally {
            inf.end();
        }
    }

    /** Each as the difference to the one before, low bytes and high bytes apart: that squeezes well. */
    private static void shorts(FriendlyByteBuf b, short[] v) {
        byte[] out = new byte[v.length * 2];
        short last = 0;
        for (int i = 0; i < v.length; i++) {
            int d = v[i] - last;
            d = (short) d << 1 ^ (short) d >> 15;
            out[i] = (byte) d;
            out[i + v.length] = (byte) (d >> 8);
            last = v[i];
        }
        b.writeBytes(out);
    }

    private static void shorts(FriendlyByteBuf b, short[] v, int n) {
        byte[] in = new byte[n * 2];
        b.readBytes(in);
        short last = 0;
        for (int i = 0; i < n; i++) {
            int d = in[i] & 255 | (in[i + n] & 255) << 8;
            last += (short) (d >>> 1 ^ -(d & 1));
            v[i] = last;
        }
    }

    private static void ids(FriendlyByteBuf b, int[] v) {
        Int2IntOpenHashMap index = new Int2IntOpenHashMap();
        index.defaultReturnValue(-1);
        IntArrayList palette = new IntArrayList();
        short[] at = new short[v.length];
        for (int i = 0; i < v.length; i++) {
            int k = index.get(v[i]);
            if (k < 0) {
                index.put(v[i], k = palette.size());
                palette.add(v[i]);
            }
            at[i] = (short) k;
        }
        b.writeVarInt(palette.size());
        for (int i = 0; i < palette.size(); i++) b.writeVarInt(palette.getInt(i));
        if (palette.size() == 1) return;
        boolean wide = palette.size() > 256;
        for (short k : at) {
            if (wide) b.writeShort(k);
            else b.writeByte(k);
        }
    }

    private static void ids(FriendlyByteBuf b, int[] v, int n) {
        int[] palette = new int[Math.min(b.readVarInt(), n)];
        for (int i = 0; i < palette.length; i++) palette[i] = b.readVarInt();
        if (palette.length == 1) {
            java.util.Arrays.fill(v, palette[0]);
            return;
        }
        boolean wide = palette.length > 256;
        for (int i = 0; i < n; i++) v[i] = palette[wide ? b.readUnsignedShort() : b.readUnsignedByte()];
    }
}
