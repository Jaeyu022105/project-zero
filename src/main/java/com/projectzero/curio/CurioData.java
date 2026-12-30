package com.projectzero.curio;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** Which pieces of today's shelf are gone, for every town. The shelf itself follows from the town and the day. */
public final class CurioData extends SavedData {
    private long day = -1;
    private final Map<String, Integer> sold = new HashMap<>();

    public static CurioData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(CurioData::new, CurioData::load, null), "projectzero_curios");
    }

    private void turn(long today) {
        if (day == today) return;
        day = today;
        sold.clear();
        setDirty();
    }

    public boolean gone(String town, long today, int i) {
        turn(today);
        return (sold.getOrDefault(town, 0) & 1 << i) != 0;
    }

    public void sell(String town, long today, int i) {
        turn(today);
        sold.merge(town, 1 << i, (a, b) -> a | b);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("day", day);
        CompoundTag s = new CompoundTag();
        sold.forEach(s::putInt);
        tag.put("sold", s);
        return tag;
    }

    private static CurioData load(CompoundTag tag, HolderLookup.Provider registries) {
        CurioData d = new CurioData();
        d.day = tag.getLong("day");
        CompoundTag s = tag.getCompound("sold");
        for (String k : s.getAllKeys()) d.sold.put(k, s.getInt(k));
        return d;
    }
}
