package com.projectzero.gates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent registry of allocated Gate dungeon instances stored in the {@code projectzero:dungeon} dimension.
 */
public class DungeonSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_dungeons";

    public static final class DungeonRecord {
        public final int slot;
        public GateRank rank;
        public final GateSize size;
        public final ResourceLocation originDim;
        public final BlockPos gateAnchor;
        public final boolean alongX;
        public boolean built;
        public boolean cleared;
        /** Sea gate: the dungeon is flooded ruins (see GateDungeonArena). */
        public boolean sea;
        /** Current surge count (0..3) from gate aging. */
        public int surges;
        /** Queued +25% rank-up reinforcement waves to spawn next time a player enters this built dungeon. */
        public int pendingReinforcements;
        /** True once a dungeon break has ruptured this gate. */
        public boolean broken;
        /** True once Wave 5 has walked the dungeon boss out into the overworld. */
        public boolean bossWalkedOut;
        /** True when this slot is a Hidden Ruin or Double Dungeon instance (ROADMAP item 9). */
        public boolean hidden;
        /** True when this gate is Act II's scripted D-rank Kneeling Court gate (§24b). */
        public boolean scriptedKneelingCourt;
        /** True when this slot is a solo Proving Gate job trial (§5). */
        public boolean proving;
        /** Owner UUID of a scripted story gate (nullable for normal gates). */
        public @Nullable java.util.UUID storyOwner;
        /** Whoever opened this gate with a Rift Key; null for every other gate (§51a). */
        public @Nullable java.util.UUID keyOwner;
        /** Those who stood beside the owner when the key turned: they may follow. */
        public final List<java.util.UUID> keyGuests = new ArrayList<>();
        /** Origin-dimension gameTime when the key turned. */
        public long keyOpenedAt;
        /** The rift has shut again without its boss falling. */
        public boolean keyShut;
        /** World theme the dungeon was built with (see GateDungeonArena.world), or -1 before it is built. */
        public int world = -1;
        /** Origin-dimension gameTime when players entered this dungeon during a break (-1 when nobody inside). */
        public long insidePauseStartedAt = -1L;
        /** Positions currently sealed with {@code projectzero:rift_seal} across the boss tunnel mouth. */
        public final List<BlockPos> sealedBlocks = new ArrayList<>();

        public DungeonRecord(int slot, GateRank rank, GateSize size, ResourceLocation originDim,
                             BlockPos gateAnchor, boolean alongX, boolean built, boolean cleared) {
            this.slot = slot;
            this.rank = rank;
            this.size = size;
            this.originDim = originDim;
            this.gateAnchor = gateAnchor;
            this.alongX = alongX;
            this.built = built;
            this.cleared = cleared;
        }
    }

    private int nextSlot = 0;
    private final Map<Integer, DungeonRecord> records = new HashMap<>();

    /** One per loaded world, so whatever the last one noted is gone. */
    public DungeonSavedData() { GateDungeonArena.forgetClimbs(); }

    public static DungeonSavedData get(ServerLevel dungeonLevel) {
        return dungeonLevel.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(DungeonSavedData::new, DungeonSavedData::load, null),
                DATA_NAME);
    }

    public DungeonRecord allocate(GateRank rank, GateSize size, ResourceLocation originDim, BlockPos gateAnchor, boolean alongX) {
        return allocate(rank, size, originDim, gateAnchor, alongX, false);
    }

    public DungeonRecord allocate(GateRank rank, GateSize size, ResourceLocation originDim, BlockPos gateAnchor,
                                  boolean alongX, boolean sea) {
        int slot = nextSlot++;
        DungeonRecord rec = new DungeonRecord(slot, rank, size, originDim, gateAnchor, alongX, false, false);
        rec.sea = sea;
        records.put(slot, rec);
        setDirty();
        return rec;
    }

    public @Nullable DungeonRecord record(int slot) {
        return records.get(slot);
    }

    public java.util.Collection<DungeonRecord> records() { return java.util.List.copyOf(records.values()); }

    public void markBuilt(int slot) {
        DungeonRecord r = records.get(slot);
        if (r != null) {
            r.built = true;
            setDirty();
        }
    }

    public void setWorld(int slot, int world) {
        DungeonRecord r = records.get(slot);
        if (r != null) {
            r.world = world;
            GateDungeonArena.noteClimb(slot, world);
            setDirty();
        }
    }

    public void markCleared(int slot) {
        DungeonRecord r = records.get(slot);
        if (r != null) {
            r.cleared = true;
            setDirty();
        }
    }

    public void updateAging(int slot, GateRank rank, int surges) {
        DungeonRecord r = records.get(slot);
        if (r != null) {
            r.rank = rank;
            r.surges = surges;
            setDirty();
        }
    }

    public void markBroken(int slot) {
        DungeonRecord r = records.get(slot);
        if (r != null) {
            r.broken = true;
            setDirty();
        }
    }

    public void setSealedBlocks(int slot, List<BlockPos> positions) {
        DungeonRecord r = records.get(slot);
        if (r != null) {
            r.sealedBlocks.clear();
            r.sealedBlocks.addAll(positions);
            setDirty();
        }
    }

    public void clearSealedBlocks(int slot) {
        DungeonRecord r = records.get(slot);
        if (r != null && !r.sealedBlocks.isEmpty()) {
            r.sealedBlocks.clear();
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("NextSlot", nextSlot);
        ListTag list = new ListTag();
        for (DungeonRecord r : records.values()) {
            CompoundTag rt = new CompoundTag();
            rt.putInt("Slot", r.slot);
            rt.putString("Rank", r.rank.name());
            rt.putString("Size", r.size.name());
            rt.putString("OriginDim", r.originDim.toString());
            rt.putLong("GateAnchor", r.gateAnchor.asLong());
            rt.putBoolean("AlongX", r.alongX);
            rt.putBoolean("Built", r.built);
            rt.putBoolean("Cleared", r.cleared);
            rt.putBoolean("Sea", r.sea);
            rt.putInt("Surges", r.surges);
            rt.putInt("PendingReinforcements", r.pendingReinforcements);
            rt.putBoolean("Broken", r.broken);
            if (r.world >= 0) rt.putInt("World", r.world);
            if (r.bossWalkedOut) rt.putBoolean("BossWalkedOut", true);
            if (r.hidden) rt.putBoolean("Hidden", true);
            if (r.scriptedKneelingCourt) rt.putBoolean("ScriptedKneelingCourt", true);
            if (r.proving) rt.putBoolean("Proving", true);
            if (r.keyOwner != null) {
                rt.putUUID("KeyOwner", r.keyOwner);
                rt.putLong("KeyOpenedAt", r.keyOpenedAt);
                if (r.keyShut) rt.putBoolean("KeyShut", true);
                ListTag guests = new ListTag();
                for (java.util.UUID id : r.keyGuests) guests.add(net.minecraft.nbt.NbtUtils.createUUID(id));
                rt.put("KeyGuests", guests);
            }
            if (r.storyOwner != null) rt.putUUID("StoryOwner", r.storyOwner);
            if (r.insidePauseStartedAt >= 0L) rt.putLong("InsidePauseStartedAt", r.insidePauseStartedAt);
            if (!r.sealedBlocks.isEmpty()) {
                long[] arr = new long[r.sealedBlocks.size()];
                for (int i = 0; i < r.sealedBlocks.size(); i++) arr[i] = r.sealedBlocks.get(i).asLong();
                rt.put("SealedBlocks", new LongArrayTag(arr));
            }
            list.add(rt);
        }
        tag.put("Records", list);
        return tag;
    }

    public static DungeonSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        DungeonSavedData data = new DungeonSavedData();
        data.nextSlot = tag.getInt("NextSlot");
        ListTag list = tag.getList("Records", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag rt = list.getCompound(i);
            int slot = rt.getInt("Slot");
            GateRank rank = GateRank.byName(rt.getString("Rank"));
            GateSize size = GateSize.byName(rt.getString("Size"));
            ResourceLocation dim = ResourceLocation.tryParse(rt.getString("OriginDim"));
            if (rank != null && size != null && dim != null) {
                DungeonRecord rec = new DungeonRecord(
                        slot, rank, size, dim,
                        BlockPos.of(rt.getLong("GateAnchor")),
                        rt.getBoolean("AlongX"),
                        rt.getBoolean("Built"),
                        rt.getBoolean("Cleared"));
                rec.sea = rt.getBoolean("Sea");
                rec.surges = rt.getInt("Surges");
                rec.pendingReinforcements = rt.getInt("PendingReinforcements");
                rec.broken = rt.getBoolean("Broken");
                rec.world = rt.contains("World") ? rt.getInt("World")
                        : rec.built ? GateDungeonArena.worldBeforeSecondDens(slot, rank, rec.sea) : -1;
                GateDungeonArena.noteClimb(slot, rec.world);
                rec.bossWalkedOut = rt.getBoolean("BossWalkedOut");
                rec.hidden = rt.getBoolean("Hidden");
                rec.scriptedKneelingCourt = rt.getBoolean("ScriptedKneelingCourt");
                rec.proving = rt.getBoolean("Proving");
            if (rt.hasUUID("KeyOwner")) {
                rec.keyOwner = rt.getUUID("KeyOwner");
                rec.keyOpenedAt = rt.getLong("KeyOpenedAt");
                rec.keyShut = rt.getBoolean("KeyShut");
                for (net.minecraft.nbt.Tag g : rt.getList("KeyGuests", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) rec.keyGuests.add(net.minecraft.nbt.NbtUtils.loadUUID(g));
            }
                rec.storyOwner = rt.hasUUID("StoryOwner") ? rt.getUUID("StoryOwner") : null;
                rec.insidePauseStartedAt = rt.contains("InsidePauseStartedAt") ? rt.getLong("InsidePauseStartedAt") : -1L;
                if (rt.contains("SealedBlocks", Tag.TAG_LONG_ARRAY)) {
                    for (long packed : rt.getLongArray("SealedBlocks")) {
                        rec.sealedBlocks.add(BlockPos.of(packed));
                    }
                }
                data.records.put(slot, rec);
            }
        }
        return data;
    }
}
