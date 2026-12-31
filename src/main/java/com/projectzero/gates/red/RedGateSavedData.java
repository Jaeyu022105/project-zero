package com.projectzero.gates.red;

import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent registry of allocated Red Gate World regions inside {@code projectzero:red_gate} (§9).
 * Each slot sits {@link RedGateRules#REGION_STRIDE} (4096) blocks apart along +X, with v2 chunk-by-chunk
 * build tracking, per-gate seal &amp; inside-clock state, and lazy proximity mob-zone bitmasks.
 */
public final class RedGateSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_red_gates";

    public static final class RedGateRecord {
        public final int slot;
        public String worldId;
        public GateRank rank;
        public GateSize size;
        public ResourceLocation originDim;
        public BlockPos gateAnchor;
        public boolean alongX;
        public boolean built;
        public boolean bossDefeated;
        public String storyId = "";
        public @Nullable UUID ownerUuid;
        public BlockPos arrivalPos = BlockPos.ZERO;
        public BlockPos bossHallPos = BlockPos.ZERO;
        public BlockPos wardensCampPos = BlockPos.ZERO;
        public @Nullable UUID bossUuid;
        public boolean highHallAnnounced = false;
        public boolean storyRaidSpawned = false;

        // Red gate rules v2: seal, follow window, inside clock, raid tracking & break state
        public boolean sealed = false;
        public long followWindowEndsAt = -1L;
        public long sealedAtGameTime = -1L;
        public long insideTicks = 0L;
        public final Set<UUID> huntersInside = new HashSet<>();
        public final Set<UUID> deadHunters = new HashSet<>();
        public boolean broken = false;
        public boolean breakSurgeSpawned = false;
        public boolean retired = false;
        public long raidLostAtGameTime = -1L;
        public int warnedDay = 0;
        public long lastNightPatrolTick = -1000L;

        // v2 chunk-by-chunk world state
        public boolean v2Chunked = false;
        public int worldRadius = RedGateRules.DEFAULT_WORLD_RADIUS;
        public final Set<Long> builtChunks = new HashSet<>();
        public long spawnedMobZonesMask = 0L;
        public boolean magistrateSpawned = false;
        /** Whatever a world wants to remember about this visit (keepsakes found, lamps lit). */
        public CompoundTag world = new CompoundTag();

        public RedGateRecord(int slot, String worldId, GateRank rank, GateSize size,
                             ResourceLocation originDim, BlockPos gateAnchor, boolean alongX) {
            this.slot = slot;
            this.worldId = worldId;
            this.rank = rank;
            this.size = size;
            this.originDim = originDim;
            this.gateAnchor = gateAnchor.immutable();
            this.alongX = alongX;
        }

        public BlockPos regionOrigin() {
            return new BlockPos(slot * RedGateRules.REGION_STRIDE, RedGateRules.LAGOON_WATER_Y, 0);
        }
    }

    private int nextSlot = 0;
    private final Map<Integer, RedGateRecord> records = new LinkedHashMap<>();

    public static RedGateSavedData get(ServerLevel redGateLevel) {
        return redGateLevel.getDataStorage().computeIfAbsent(
                new Factory<>(RedGateSavedData::new, RedGateSavedData::load, null), DATA_NAME);
    }

    public RedGateRecord allocate(String worldId, GateRank rank, GateSize size,
                                  ResourceLocation originDim, BlockPos gateAnchor, boolean alongX) {
        int slot = nextSlot++;
        RedGateRecord rec = new RedGateRecord(slot, worldId, rank, size, originDim, gateAnchor, alongX);
        records.put(slot, rec);
        setDirty();
        return rec;
    }

    public @Nullable RedGateRecord record(int slot) {
        return records.get(slot);
    }

    public void remove(int slot) {
        if (records.remove(slot) != null) {
            setDirty();
        }
    }

    public Collection<RedGateRecord> all() {
        return records.values();
    }

    public @Nullable RedGateRecord findContaining(BlockPos pos) {
        int approxSlot = Math.round((float) pos.getX() / RedGateRules.REGION_STRIDE);
        RedGateRecord rec = records.get(approxSlot);
        if (rec != null && !rec.retired) {
            BlockPos o = rec.regionOrigin();
            int checkR = Math.max(600, rec.worldRadius + 100);
            if (Math.abs(pos.getX() - o.getX()) <= checkR && Math.abs(pos.getZ() - o.getZ()) <= checkR) {
                return rec;
            }
        }
        return null;
    }

    public @Nullable RedGateRecord findByStory(String storyId, UUID ownerUuid) {
        for (RedGateRecord rec : records.values()) {
            if (!rec.retired && storyId.equals(rec.storyId) && ownerUuid != null && ownerUuid.equals(rec.ownerUuid)) {
                return rec;
            }
        }
        return null;
    }

    public @Nullable RedGateRecord findByWorld(String worldId) {
        for (RedGateRecord rec : records.values()) {
            if (!rec.retired && !rec.broken && worldId.equals(rec.worldId) && rec.storyId.isEmpty()) return rec;
        }
        return null;
    }

    public void clearAll() {
        records.clear();
        nextSlot = 0;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("NextSlot", nextSlot);
        ListTag list = new ListTag();
        for (RedGateRecord r : records.values()) {
            CompoundTag rt = new CompoundTag();
            rt.putInt("Slot", r.slot);
            rt.putString("WorldId", r.worldId);
            rt.putString("Rank", r.rank.name());
            rt.putString("Size", r.size.name());
            rt.putString("OriginDim", r.originDim.toString());
            rt.putLong("GateAnchor", r.gateAnchor.asLong());
            rt.putBoolean("AlongX", r.alongX);
            rt.putBoolean("Built", r.built);
            rt.putBoolean("BossDefeated", r.bossDefeated);
            if (!r.storyId.isEmpty()) rt.putString("StoryId", r.storyId);
            if (r.ownerUuid != null) rt.putUUID("Owner", r.ownerUuid);
            rt.putLong("ArrivalPos", r.arrivalPos.asLong());
            rt.putLong("BossHallPos", r.bossHallPos.asLong());
            rt.putLong("WardensCampPos", r.wardensCampPos.asLong());
            if (r.bossUuid != null) rt.putUUID("BossUuid", r.bossUuid);
            if (r.highHallAnnounced) rt.putBoolean("HighHallAnnounced", true);
            if (r.storyRaidSpawned) rt.putBoolean("StoryRaidSpawned", true);

            rt.putBoolean("Sealed", r.sealed);
            if (r.followWindowEndsAt >= 0L) rt.putLong("FollowWindowEndsAt", r.followWindowEndsAt);
            if (r.sealedAtGameTime >= 0L) rt.putLong("SealedAtGameTime", r.sealedAtGameTime);
            rt.putLong("InsideTicks", r.insideTicks);
            if (!r.huntersInside.isEmpty()) {
                ListTag hList = new ListTag();
                for (UUID u : r.huntersInside) hList.add(StringTag.valueOf(u.toString()));
                rt.put("HuntersInside", hList);
            }
            if (!r.deadHunters.isEmpty()) {
                ListTag dList = new ListTag();
                for (UUID u : r.deadHunters) dList.add(StringTag.valueOf(u.toString()));
                rt.put("DeadHunters", dList);
            }
            if (r.broken) rt.putBoolean("Broken", true);
            if (r.breakSurgeSpawned) rt.putBoolean("BreakSurgeSpawned", true);
            if (r.retired) rt.putBoolean("Retired", true);
            if (r.raidLostAtGameTime >= 0L) rt.putLong("RaidLostAtGameTime", r.raidLostAtGameTime);
            if (r.warnedDay > 0) rt.putInt("WarnedDay", r.warnedDay);
            rt.putLong("LastNightPatrolTick", r.lastNightPatrolTick);

            rt.putBoolean("V2Chunked", r.v2Chunked);
            rt.putInt("WorldRadius", r.worldRadius);
            rt.putLong("SpawnedMobZones", r.spawnedMobZonesMask);
            rt.putBoolean("MagistrateSpawned", r.magistrateSpawned);
            if (!r.world.isEmpty()) rt.put("World", r.world);
            if (!r.builtChunks.isEmpty()) {
                long[] chunkArr = new long[r.builtChunks.size()];
                int idx = 0;
                for (long c : r.builtChunks) chunkArr[idx++] = c;
                rt.putLongArray("BuiltChunks", chunkArr);
            }
            list.add(rt);
        }
        tag.put("Records", list);
        return tag;
    }

    public static RedGateSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        RedGateSavedData data = new RedGateSavedData();
        data.nextSlot = tag.getInt("NextSlot");
        ListTag list = tag.getList("Records", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag rt = list.getCompound(i);
            int slot = rt.getInt("Slot");
            String worldId = rt.getString("WorldId");
            GateRank rank = GateRank.byName(rt.getString("Rank"));
            if (rank == null) rank = GateRank.B;
            GateSize size = GateSize.byName(rt.getString("Size"));
            if (size == null) size = GateSize.MEDIUM;
            ResourceLocation dim = ResourceLocation.tryParse(rt.getString("OriginDim"));
            if (dim == null) dim = ResourceLocation.withDefaultNamespace("overworld");
            BlockPos anchor = BlockPos.of(rt.getLong("GateAnchor"));
            RedGateRecord rec = new RedGateRecord(slot, worldId, rank, size, dim, anchor, rt.getBoolean("AlongX"));
            rec.built = rt.getBoolean("Built");
            rec.bossDefeated = rt.getBoolean("BossDefeated");
            rec.storyId = rt.getString("StoryId");
            rec.ownerUuid = rt.hasUUID("Owner") ? rt.getUUID("Owner") : null;
            rec.arrivalPos = BlockPos.of(rt.getLong("ArrivalPos"));
            rec.bossHallPos = BlockPos.of(rt.getLong("BossHallPos"));
            rec.wardensCampPos = BlockPos.of(rt.getLong("WardensCampPos"));
            rec.bossUuid = rt.hasUUID("BossUuid") ? rt.getUUID("BossUuid") : null;
            rec.highHallAnnounced = rt.getBoolean("HighHallAnnounced");
            rec.storyRaidSpawned = rt.getBoolean("StoryRaidSpawned");

            rec.sealed = rt.getBoolean("Sealed");
            rec.followWindowEndsAt = rt.contains("FollowWindowEndsAt") ? rt.getLong("FollowWindowEndsAt") : -1L;
            rec.sealedAtGameTime = rt.contains("SealedAtGameTime") ? rt.getLong("SealedAtGameTime") : -1L;
            rec.insideTicks = Math.max(0L, rt.getLong("InsideTicks"));
            if (rt.contains("HuntersInside", Tag.TAG_LIST)) {
                ListTag hList = rt.getList("HuntersInside", Tag.TAG_STRING);
                for (int h = 0; h < hList.size(); h++) {
                    try { rec.huntersInside.add(UUID.fromString(hList.getString(h))); } catch (IllegalArgumentException ignored) {}
                }
            }
            if (rt.contains("DeadHunters", Tag.TAG_LIST)) {
                ListTag dList = rt.getList("DeadHunters", Tag.TAG_STRING);
                for (int d = 0; d < dList.size(); d++) {
                    try { rec.deadHunters.add(UUID.fromString(dList.getString(d))); } catch (IllegalArgumentException ignored) {}
                }
            }
            rec.broken = rt.getBoolean("Broken");
            rec.breakSurgeSpawned = rt.getBoolean("BreakSurgeSpawned");
            rec.retired = rt.getBoolean("Retired");
            rec.raidLostAtGameTime = rt.contains("RaidLostAtGameTime") ? rt.getLong("RaidLostAtGameTime") : -1L;
            rec.warnedDay = Math.max(0, rt.getInt("WarnedDay"));
            rec.lastNightPatrolTick = rt.contains("LastNightPatrolTick") ? rt.getLong("LastNightPatrolTick") : -1000L;

            rec.v2Chunked = rt.getBoolean("V2Chunked");
            rec.worldRadius = rt.contains("WorldRadius") ? Math.max(150, rt.getInt("WorldRadius")) : 170;
            rec.spawnedMobZonesMask = rt.getLong("SpawnedMobZones");
            rec.magistrateSpawned = rt.contains("MagistrateSpawned") ? rt.getBoolean("MagistrateSpawned") : (rec.bossUuid != null);
            rec.world = rt.getCompound("World");
            if (rt.contains("BuiltChunks")) {
                for (long c : rt.getLongArray("BuiltChunks")) rec.builtChunks.add(c);
            }
            // Legacy NBT keys (VaultPos, SpawnedVaults) are intentionally ignored for backwards compatibility.
            data.records.put(slot, rec);
        }
        return data;
    }
}
