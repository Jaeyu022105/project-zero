package com.projectzero.guide;

import com.projectzero.ProjectZero;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Per-player persistent state for The Hunter's Road guide book, saved under
 * {@code projectzero:guide} and copied across death/respawn (DESIGN-DOCUMENT.md §27a).
 */
public final class PlayerGuide {
    public static final String DATA_KEY = ProjectZero.MOD_ID + ":guide";

    private final Set<String> completed = new LinkedHashSet<>();
    private final Set<String> claimed = new LinkedHashSet<>();
    private final Set<String> sealsClaimed = new LinkedHashSet<>();
    private final Map<String, Integer> counters = new LinkedHashMap<>();
    private boolean bookGiven = false;

    public Set<String> completed() { return Collections.unmodifiableSet(completed); }
    public Set<String> claimed() { return Collections.unmodifiableSet(claimed); }
    public Set<String> sealsClaimed() { return Collections.unmodifiableSet(sealsClaimed); }
    public Map<String, Integer> counters() { return Collections.unmodifiableMap(counters); }

    public boolean isCompleted(String fullKey) { return completed.contains(fullKey); }
    public boolean markCompleted(String fullKey) { return completed.add(fullKey); }

    public boolean isClaimed(String fullKey) { return claimed.contains(fullKey); }
    public boolean markClaimed(String fullKey) { return claimed.add(fullKey); }

    public boolean isSealClaimed(String chapterId) { return sealsClaimed.contains(chapterId); }
    public boolean markSealClaimed(String chapterId) { return sealsClaimed.add(chapterId); }

    public int counter(String key) { return counters.getOrDefault(key, 0); }

    public int bumpCounter(String key, int delta) {
        if (key == null || key.isEmpty() || delta <= 0) return counter(key);
        int next = counters.getOrDefault(key, 0) + delta;
        counters.put(key, next);
        return next;
    }

    public boolean bookGiven() { return bookGiven; }
    public void setBookGiven(boolean given) { this.bookGiven = given; }

    public void resetProgress() {
        completed.clear();
        claimed.clear();
        sealsClaimed.clear();
        counters.clear();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("Completed", writeStringList(completed));
        tag.put("Claimed", writeStringList(claimed));
        tag.put("SealsClaimed", writeStringList(sealsClaimed));
        CompoundTag cTag = new CompoundTag();
        for (Map.Entry<String, Integer> e : counters.entrySet()) {
            cTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("Counters", cTag);
        tag.putBoolean("BookGiven", bookGiven);
        return tag;
    }

    public static PlayerGuide load(CompoundTag tag) {
        PlayerGuide g = new PlayerGuide();
        readStringList(tag.getList("Completed", Tag.TAG_STRING), g.completed);
        readStringList(tag.getList("Claimed", Tag.TAG_STRING), g.claimed);
        readStringList(tag.getList("SealsClaimed", Tag.TAG_STRING), g.sealsClaimed);
        CompoundTag cTag = tag.getCompound("Counters");
        for (String key : cTag.getAllKeys()) {
            g.counters.put(key, cTag.getInt(key));
        }
        g.bookGiven = tag.getBoolean("BookGiven");
        return g;
    }

    public static PlayerGuide get(Player player) {
        return load(player.getPersistentData().getCompound(DATA_KEY));
    }

    public static void saveTo(Player player, PlayerGuide guide) {
        player.getPersistentData().put(DATA_KEY, guide.save());
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    private static ListTag writeStringList(Set<String> set) {
        ListTag list = new ListTag();
        for (String s : set) {
            list.add(StringTag.valueOf(s));
        }
        return list;
    }

    private static void readStringList(ListTag list, Set<String> target) {
        for (int i = 0; i < list.size(); i++) {
            target.add(list.getString(i));
        }
    }
}
