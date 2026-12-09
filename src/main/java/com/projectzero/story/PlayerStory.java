package com.projectzero.story;

import com.projectzero.ProjectZero;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Per-player persistent main story state stored under {@code projectzero:story}.
 *
 * <p>Survives death and dimension changes ({@link #copy(Player, Player)}) and runs independently
 * alongside the active Association bounty ({@code projectzero:quests}).
 */
public final class PlayerStory {
    public static final String DATA_KEY = ProjectZero.MOD_ID + ":story";

    private String currentAct = "";
    private String currentStep = "";
    private int progress = 0;
    private final Set<String> completedSteps = new LinkedHashSet<>();
    private final Set<String> completedActs = new LinkedHashSet<>();
    private final Set<String> flags = new LinkedHashSet<>();

    public String currentAct() { return currentAct; }
    public String currentStep() { return currentStep; }
    public int progress() { return progress; }
    public boolean hasActiveStep() { return !currentAct.isEmpty() && !currentStep.isEmpty(); }

    public Set<String> completedSteps() { return Collections.unmodifiableSet(completedSteps); }
    public Set<String> completedActs() { return Collections.unmodifiableSet(completedActs); }
    public Set<String> flags() { return Collections.unmodifiableSet(flags); }

    public boolean hasFlag(String flagId) {
        return flagId != null && flags.contains(flagId);
    }

    public boolean setFlag(String flagId, boolean value) {
        if (flagId == null || flagId.isEmpty()) return false;
        return value ? flags.add(flagId) : flags.remove(flagId);
    }

    public boolean isActCompleted(String actId) {
        return actId != null && completedActs.contains(actId);
    }

    public boolean isStepCompleted(String actId, String stepId) {
        return completedSteps.contains(stepKey(actId, stepId));
    }

    public void setActive(String actId, String stepId) {
        this.currentAct = actId == null ? "" : actId;
        this.currentStep = stepId == null ? "" : stepId;
        this.progress = 0;
    }

    public void setProgress(int value) {
        this.progress = Math.max(0, value);
    }

    public void advanceProgress(int delta) {
        this.progress = Math.max(0, this.progress + delta);
    }

    public void markStepCompleted(String actId, String stepId) {
        if (actId != null && !actId.isEmpty() && stepId != null && !stepId.isEmpty()) {
            completedSteps.add(stepKey(actId, stepId));
        }
    }

    public void markActCompleted(String actId) {
        if (actId != null && !actId.isEmpty()) {
            completedActs.add(actId);
        }
    }

    public void clearActive() {
        this.currentAct = "";
        this.currentStep = "";
        this.progress = 0;
    }

    public void resetAll() {
        clearActive();
        completedSteps.clear();
        completedActs.clear();
        flags.clear();
    }

    private static String stepKey(String actId, String stepId) {
        return actId + ":" + stepId;
    }

    // ---- NBT serialization ----

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("act", currentAct);
        tag.putString("step", currentStep);
        tag.putInt("progress", progress);
        tag.put("completedSteps", toList(completedSteps));
        tag.put("completedActs", toList(completedActs));
        tag.put("flags", toList(flags));
        return tag;
    }

    public static PlayerStory load(CompoundTag tag) {
        PlayerStory story = new PlayerStory();
        if (tag == null) return story;
        story.currentAct = tag.getString("act");
        story.currentStep = tag.getString("step");
        story.progress = Math.max(0, tag.getInt("progress"));
        readList(tag, "completedSteps", story.completedSteps);
        readList(tag, "completedActs", story.completedActs);
        readList(tag, "flags", story.flags);
        return story;
    }

    public static PlayerStory get(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.contains(DATA_KEY, Tag.TAG_COMPOUND) ? load(data.getCompound(DATA_KEY)) : new PlayerStory();
    }

    public static void saveTo(Player player, PlayerStory story) {
        player.getPersistentData().put(DATA_KEY, story.save());
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY, Tag.TAG_COMPOUND)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    private static ListTag toList(Set<String> items) {
        ListTag list = new ListTag();
        for (String s : items) {
            list.add(StringTag.valueOf(s));
        }
        return list;
    }

    private static void readList(CompoundTag tag, String key, Set<String> out) {
        if (!tag.contains(key, Tag.TAG_LIST)) return;
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            String s = list.getString(i);
            if (!s.isEmpty()) out.add(s);
        }
    }
}
