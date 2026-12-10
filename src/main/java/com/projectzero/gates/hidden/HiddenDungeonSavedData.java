package com.projectzero.gates.hidden;

import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent state for all physical Hidden Dungeon sections built beyond gate boss caverns inside
 * {@code projectzero:dungeon} (DESIGN-DOCUMENT.md §9).
 */
public final class HiddenDungeonSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_hidden_sections";

    public enum DoorState { DORMANT, OPENING, OPEN, SEALED_SHUT, REOPENED }
    public enum TrialState { WAITING, ACTIVE, PASSED, CLOSED }

    public static final class RoomInstance {
        public final String ruleId;
        public final BlockPos minPos;
        public final BlockPos maxPos;
        public final BlockPos entryFloor;
        public final BlockPos exitFloor;
        public int progressTicks = 0;
        public boolean unlocked = false;
        public boolean initialized = false;
        public final Set<UUID> announcedPlayers = new HashSet<>();

        public RoomInstance(String ruleId, BlockPos minPos, BlockPos maxPos, BlockPos entryFloor, BlockPos exitFloor) {
            this.ruleId = ruleId;
            this.minPos = minPos.immutable();
            this.maxPos = maxPos.immutable();
            this.entryFloor = entryFloor.immutable();
            this.exitFloor = exitFloor.immutable();
        }

        public AABB bounds() {
            return new AABB(minPos.getX(), minPos.getY(), minPos.getZ(),
                    maxPos.getX() + 1, maxPos.getY() + 1, maxPos.getZ() + 1);
        }

        public boolean contains(BlockPos pos) {
            return pos.getX() >= minPos.getX() && pos.getX() <= maxPos.getX()
                    && pos.getY() >= minPos.getY() && pos.getY() <= maxPos.getY()
                    && pos.getZ() >= minPos.getZ() && pos.getZ() <= maxPos.getZ();
        }
    }

    public static final class HiddenSection {
        public final int slot;
        public final GateRank rank;
        public final boolean kneelingCourt;
        public @Nullable UUID storyOwner;

        public final BlockPos doorCenter;
        public final BlockPos passageEntry;
        public final BlockPos trialEntry;
        public final BlockPos trialMin;
        public final BlockPos trialMax;
        public final BlockPos returnSpot;

        public DoorState doorState = DoorState.DORMANT;
        public int doorAnimTick = 0;
        public int sealCountdown = -1;
        public TrialState trialState = TrialState.WAITING;
        public @Nullable UUID wardenUuid;

        public final List<RoomInstance> rooms = new ArrayList<>();
        public final Set<UUID> enteredPlayers = new HashSet<>();
        public final Set<UUID> promptedPlayers = new HashSet<>();
        public final Set<UUID> judgedPlayers = new HashSet<>();
        public final Set<UUID> leftPlayers = new HashSet<>();
        public final Set<UUID> diedPlayers = new HashSet<>();
        public boolean trialRuleAnnounced = false;
        public boolean sidePassageOpen = false;
        public boolean storyPartySpawned = false;

        public HiddenSection(int slot, GateRank rank, boolean kneelingCourt, @Nullable UUID storyOwner,
                             BlockPos doorCenter, BlockPos passageEntry, BlockPos trialEntry,
                             BlockPos trialMin, BlockPos trialMax, BlockPos returnSpot) {
            this.slot = slot;
            this.rank = rank;
            this.kneelingCourt = kneelingCourt;
            this.storyOwner = storyOwner;
            this.doorCenter = doorCenter.immutable();
            this.passageEntry = passageEntry.immutable();
            this.trialEntry = trialEntry.immutable();
            this.trialMin = trialMin.immutable();
            this.trialMax = trialMax.immutable();
            this.returnSpot = returnSpot.immutable();
        }

        public AABB trialBounds() {
            return new AABB(trialMin.getX(), trialMin.getY(), trialMin.getZ(),
                    trialMax.getX() + 1, trialMax.getY() + 1, trialMax.getZ() + 1);
        }

        public boolean isInsideHiddenSection(BlockPos pos) {
            return pos.getZ() >= doorCenter.getZ() + 2
                    && pos.getZ() <= trialMax.getZ() + 4
                    && Math.abs(pos.getX() - doorCenter.getX()) <= HiddenDungeonRules.TRIAL_HALF_WIDTH + 6;
        }
    }

    private final Map<Integer, HiddenSection> sections = new HashMap<>();

    public static HiddenDungeonSavedData get(ServerLevel dungeonLevel) {
        return dungeonLevel.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(HiddenDungeonSavedData::new, HiddenDungeonSavedData::load, null), DATA_NAME);
    }

    public void put(HiddenSection section) {
        sections.put(section.slot, section);
        setDirty();
    }

    public @Nullable HiddenSection get(int slot) {
        return sections.get(slot);
    }

    public Collection<HiddenSection> all() {
        return List.copyOf(sections.values());
    }

    public void remove(int slot) {
        if (sections.remove(slot) != null) setDirty();
    }

    public @Nullable HiddenSection findContaining(BlockPos pos) {
        for (HiddenSection s : sections.values()) {
            if (s.isInsideHiddenSection(pos)) return s;
        }
        return null;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (HiddenSection s : sections.values()) {
            CompoundTag ct = new CompoundTag();
            ct.putInt("Slot", s.slot);
            ct.putString("Rank", s.rank.name());
            ct.putBoolean("KneelingCourt", s.kneelingCourt);
            if (s.storyOwner != null) ct.putUUID("StoryOwner", s.storyOwner);
            ct.putLong("DoorCenter", s.doorCenter.asLong());
            ct.putLong("PassageEntry", s.passageEntry.asLong());
            ct.putLong("TrialEntry", s.trialEntry.asLong());
            ct.putLong("TrialMin", s.trialMin.asLong());
            ct.putLong("TrialMax", s.trialMax.asLong());
            ct.putLong("ReturnSpot", s.returnSpot.asLong());
            ct.putString("DoorState", s.doorState.name());
            ct.putInt("DoorAnimTick", s.doorAnimTick);
            ct.putInt("SealCountdown", s.sealCountdown);
            ct.putString("TrialState", s.trialState.name());
            if (s.wardenUuid != null) ct.putUUID("Warden", s.wardenUuid);
            ct.putBoolean("SidePassageOpen", s.sidePassageOpen);
            ct.putBoolean("TrialRuleAnnounced", s.trialRuleAnnounced);
            ct.putBoolean("StoryPartySpawned", s.storyPartySpawned);

            ListTag roomList = new ListTag();
            for (RoomInstance r : s.rooms) {
                CompoundTag rt = new CompoundTag();
                rt.putString("RuleId", r.ruleId);
                rt.putLong("Min", r.minPos.asLong());
                rt.putLong("Max", r.maxPos.asLong());
                rt.putLong("Entry", r.entryFloor.asLong());
                rt.putLong("Exit", r.exitFloor.asLong());
                rt.putInt("Progress", r.progressTicks);
                rt.putBoolean("Unlocked", r.unlocked);
                rt.putBoolean("Initialized", r.initialized);
                saveUuidSet(rt, "Announced", r.announcedPlayers);
                roomList.add(rt);
            }
            ct.put("Rooms", roomList);
            saveUuidSet(ct, "Entered", s.enteredPlayers);
            saveUuidSet(ct, "Prompted", s.promptedPlayers);
            saveUuidSet(ct, "Judged", s.judgedPlayers);
            saveUuidSet(ct, "Left", s.leftPlayers);
            saveUuidSet(ct, "Died", s.diedPlayers);
            list.add(ct);
        }
        tag.put("Sections", list);
        return tag;
    }

    public static HiddenDungeonSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        HiddenDungeonSavedData data = new HiddenDungeonSavedData();
        ListTag list = tag.getList("Sections", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag ct = list.getCompound(i);
            GateRank rank;
            try { rank = GateRank.valueOf(ct.getString("Rank")); }
            catch (IllegalArgumentException e) { rank = GateRank.E; }
            UUID owner = ct.hasUUID("StoryOwner") ? ct.getUUID("StoryOwner") : null;
            HiddenSection s = new HiddenSection(
                    ct.getInt("Slot"), rank, ct.getBoolean("KneelingCourt"), owner,
                    BlockPos.of(ct.getLong("DoorCenter")),
                    BlockPos.of(ct.getLong("PassageEntry")),
                    BlockPos.of(ct.getLong("TrialEntry")),
                    BlockPos.of(ct.getLong("TrialMin")),
                    BlockPos.of(ct.getLong("TrialMax")),
                    BlockPos.of(ct.getLong("ReturnSpot")));
            try { s.doorState = DoorState.valueOf(ct.getString("DoorState")); } catch (IllegalArgumentException ignored) {}
            s.doorAnimTick = ct.getInt("DoorAnimTick");
            s.sealCountdown = ct.getInt("SealCountdown");
            try { s.trialState = TrialState.valueOf(ct.getString("TrialState")); } catch (IllegalArgumentException ignored) {}
            if (ct.hasUUID("Warden")) s.wardenUuid = ct.getUUID("Warden");
            s.sidePassageOpen = ct.getBoolean("SidePassageOpen");
            s.trialRuleAnnounced = ct.getBoolean("TrialRuleAnnounced");
            s.storyPartySpawned = ct.getBoolean("StoryPartySpawned");

            ListTag roomList = ct.getList("Rooms", Tag.TAG_COMPOUND);
            for (int j = 0; j < roomList.size(); j++) {
                CompoundTag rt = roomList.getCompound(j);
                RoomInstance r = new RoomInstance(
                        rt.getString("RuleId"),
                        BlockPos.of(rt.getLong("Min")),
                        BlockPos.of(rt.getLong("Max")),
                        BlockPos.of(rt.getLong("Entry")),
                        BlockPos.of(rt.getLong("Exit")));
                r.progressTicks = rt.getInt("Progress");
                r.unlocked = rt.getBoolean("Unlocked");
                r.initialized = rt.getBoolean("Initialized");
                loadUuidSet(rt, "Announced", r.announcedPlayers);
                s.rooms.add(r);
            }
            loadUuidSet(ct, "Entered", s.enteredPlayers);
            loadUuidSet(ct, "Prompted", s.promptedPlayers);
            loadUuidSet(ct, "Judged", s.judgedPlayers);
            loadUuidSet(ct, "Left", s.leftPlayers);
            loadUuidSet(ct, "Died", s.diedPlayers);
            data.sections.put(s.slot, s);
        }
        return data;
    }

    private static void saveUuidSet(CompoundTag parent, String key, Set<UUID> set) {
        ListTag list = new ListTag();
        for (UUID id : set) {
            CompoundTag t = new CompoundTag();
            t.putUUID("U", id);
            list.add(t);
        }
        parent.put(key, list);
    }

    private static void loadUuidSet(CompoundTag parent, String key, Set<UUID> out) {
        ListTag list = parent.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            if (t.hasUUID("U")) out.add(t.getUUID("U"));
        }
    }
}
