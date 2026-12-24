package com.projectzero.rite;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Every Monarch's Daily Rite: today's goals, how far along they are, the streak, and what is owed. */
public final class RiteSavedData extends SavedData {
    private static final String NAME = "projectzero_daily_rite";

    public static final class Rite {
        /** The day it was handed out, or -1 before the first one. */
        public long day = -1;
        public int fights, gathers, steps, fought, gathered;
        public double walked;
        public boolean done;
        /** Handed out too late in the day to count at the next dawn. */
        public boolean late;
        /** The Monarch was away: the next new day is nobody's fault. */
        public boolean away;
        public boolean farewell;
        public int streak, debt;
        /** A Reckoning is due and has not been stood through yet. */
        public boolean owed;
        /** Where the desert took them from, or empty: a dimension, a place and a heading. */
        public String home = "";
        public double homeX, homeY, homeZ;
        public float homeYaw;

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putLong("day", day);
            t.putIntArray("goals", new int[]{fights, gathers, steps, fought, gathered, streak, debt});
            t.putDouble("walked", walked);
            t.putBoolean("done", done);
            t.putBoolean("late", late);
            t.putBoolean("farewell", farewell);
            t.putBoolean("owed", owed);
            if (!home.isEmpty()) {
                t.putString("home", home);
                t.putDouble("homeX", homeX);
                t.putDouble("homeY", homeY);
                t.putDouble("homeZ", homeZ);
                t.putFloat("homeYaw", homeYaw);
            }
            return t;
        }

        static Rite load(CompoundTag t) {
            Rite r = new Rite();
            int[] n = t.getIntArray("goals");
            if (n.length < 7) return r;
            r.day = t.getLong("day");
            r.fights = n[0]; r.gathers = n[1]; r.steps = n[2]; r.fought = n[3]; r.gathered = n[4]; r.streak = n[5]; r.debt = n[6];
            r.walked = t.getDouble("walked");
            r.done = t.getBoolean("done");
            r.late = t.getBoolean("late");
            r.farewell = t.getBoolean("farewell");
            r.owed = t.getBoolean("owed");
            r.home = t.getString("home");
            r.homeX = t.getDouble("homeX");
            r.homeY = t.getDouble("homeY");
            r.homeZ = t.getDouble("homeZ");
            r.homeYaw = t.getFloat("homeYaw");
            r.away = true;
            return r;
        }
    }

    private final Map<UUID, Rite> rites = new HashMap<>();

    public static RiteSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(RiteSavedData::new, RiteSavedData::load, null), NAME);
    }

    public Rite of(UUID player) { return rites.computeIfAbsent(player, id -> new Rite()); }

    private static RiteSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        RiteSavedData data = new RiteSavedData();
        CompoundTag all = tag.getCompound("rites");
        for (String id : all.getAllKeys()) data.rites.put(UUID.fromString(id), Rite.load(all.getCompound(id)));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag all = new CompoundTag();
        rites.forEach((id, r) -> all.put(id.toString(), r.save()));
        tag.put("rites", all);
        return tag;
    }
}
