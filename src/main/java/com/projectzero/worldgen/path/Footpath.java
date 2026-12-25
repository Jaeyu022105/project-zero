package com.projectzero.worldgen.path;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

/**
 * One footpath: its middle, a point for about every block, and the height it is walked at. It is laid chunk by chunk as
 * its land comes to be (DESIGN-DOCUMENT §36f).
 */
public final class Footpath {
    /** How far from the middle anything of a path reaches: its banks. */
    static final int REACH = 7;

    final String id;
    final PathStyle style;
    /** An arch over the path near its far end, for the way up to an old temple. */
    final boolean arch;
    final int[] x, y, z;
    /** Chunks it still has to be laid in. */
    final LongOpenHashSet left = new LongOpenHashSet();

    Footpath(String id, PathStyle style, boolean arch, int[] x, int[] y, int[] z) {
        this.id = id;
        this.style = style;
        this.arch = arch;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    static Footpath fresh(String id, PathStyle style, boolean arch, int[] x, int[] y, int[] z) {
        Footpath p = new Footpath(id, style, arch, x, y, z);
        for (int i = 0; i < x.length; i++) {
            for (int dx = -REACH; dx <= REACH; dx += REACH) for (int dz = -REACH; dz <= REACH; dz += REACH) {
                p.left.add(ChunkPos.asLong(x[i] + dx >> 4, z[i] + dz >> 4));
            }
        }
        return p;
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("Id", id);
        t.putInt("Style", style.ordinal());
        t.putBoolean("Arch", arch);
        if (!left.isEmpty()) {              // a path that lies whole needs no more than its name
            t.putIntArray("X", x);
            t.putIntArray("Y", y);
            t.putIntArray("Z", z);
            t.putLongArray("Left", left.toLongArray());
        }
        return t;
    }

    static Footpath load(CompoundTag t) {
        PathStyle[] styles = PathStyle.values();
        Footpath p = new Footpath(t.getString("Id"), styles[Math.floorMod(t.getInt("Style"), styles.length)], t.getBoolean("Arch"),
                t.getIntArray("X"), t.getIntArray("Y"), t.getIntArray("Z"));
        for (long c : t.getLongArray("Left")) p.left.add(c);
        return p;
    }
}
