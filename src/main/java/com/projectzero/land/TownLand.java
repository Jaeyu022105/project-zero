package com.projectzero.land;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What the land office knows of one town: how far the survey got, where its stalls stand and which halls it has. */
public final class TownLand {
    public final String townId;
    /** Index of the next spot to look at; the spots themselves follow from the town ({@link PlotSurvey#spot}). */
    public int cursor;
    public boolean surveyed;
    /** Spots already looked at; the others were out of reach and get another round. */
    public java.util.BitSet looked = new java.util.BitSet();
    /** Stalls: the land office, and the curio stall of bigger towns. Packed positions, 0 while not built. */
    public final long[] stalls = new long[2];
    /** Which way each stall's counter looks (2D direction index). */
    public final int[] stallFacing = new int[2];
    /** Bit per stall that has its keepers, and tries that found no room. */
    public int staffed, stallTries;
    /** Auction and arena halls and flats are known (they need the town's plan). */
    public boolean hallsKnown, hallsStaffed;
    public final List<BlockPos> auctions = new ArrayList<>();
    public final List<Arena> arenas = new ArrayList<>();
    /** Top flats still to be looked at in the world: {x0, y, z0, x1, z1}. */
    public final List<int[]> flats = new ArrayList<>();
    public String palette = "";

    /** {@code center} is the middle of the sand; {@code master} stands by the entrance. */
    public record Arena(BlockPos center, int radius, BlockPos master, int facing) {}

    public TownLand(String townId) { this.townId = townId; }

    public @Nullable BlockPos stall(int i) { return stalls[i] == 0 ? null : BlockPos.of(stalls[i]); }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("town", townId);
        t.putInt("cursor", cursor);
        t.putBoolean("surveyed", surveyed);
        if (!surveyed) t.putLongArray("looked", looked.toLongArray());
        t.putLongArray("stalls", stalls);
        t.putIntArray("facing", stallFacing);
        t.putInt("staffed", staffed);
        t.putInt("tries", stallTries);
        t.putBoolean("hallsKnown", hallsKnown);
        t.putBoolean("hallsStaffed", hallsStaffed);
        t.put("auctions", new LongArrayTag(auctions.stream().map(BlockPos::asLong).toList()));
        net.minecraft.nbt.ListTag a = new net.minecraft.nbt.ListTag();
        for (Arena r : arenas) {
            CompoundTag c = new CompoundTag();
            c.putLong("center", r.center.asLong());
            c.putInt("radius", r.radius);
            c.putLong("master", r.master.asLong());
            c.putInt("facing", r.facing);
            a.add(c);
        }
        t.put("arenas", a);
        net.minecraft.nbt.ListTag f = new net.minecraft.nbt.ListTag();
        for (int[] x : flats) f.add(new net.minecraft.nbt.IntArrayTag(x));
        t.put("flats", f);
        t.putString("palette", palette);
        return t;
    }

    public static TownLand load(CompoundTag t) {
        TownLand l = new TownLand(t.getString("town"));
        l.cursor = t.getInt("cursor");
        l.surveyed = t.getBoolean("surveyed");
        l.looked = java.util.BitSet.valueOf(t.getLongArray("looked"));
        long[] s = t.getLongArray("stalls");
        System.arraycopy(s, 0, l.stalls, 0, Math.min(2, s.length));
        int[] sf = t.getIntArray("facing");
        System.arraycopy(sf, 0, l.stallFacing, 0, Math.min(2, sf.length));
        l.staffed = t.getInt("staffed");
        l.stallTries = t.getInt("tries");
        l.hallsKnown = t.getBoolean("hallsKnown");
        l.hallsStaffed = t.getBoolean("hallsStaffed");
        for (long p : t.getLongArray("auctions")) l.auctions.add(BlockPos.of(p));
        for (Tag x : t.getList("arenas", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            l.arenas.add(new Arena(BlockPos.of(c.getLong("center")), c.getInt("radius"), BlockPos.of(c.getLong("master")), c.getInt("facing")));
        }
        net.minecraft.nbt.ListTag f = t.getList("flats", Tag.TAG_INT_ARRAY);
        for (int i = 0; i < f.size(); i++) l.flats.add(f.getIntArray(i));
        l.palette = t.getString("palette");
        return l;
    }
}
