package com.projectzero.worldgen.town;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Per-dimension persistent registry of Frontier Towns &amp; v2 Settlements, their key spots
 * (square/plaza, sheds, mentor cottage, tavern, Association site), per-player shed assignments,
 * and pending worldgen town finalizations (DESIGN-DOCUMENT.md §16a).
 */
public final class TownSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_towns";

    public record TransportHub(String kind, BlockPos pos) {
        public TransportHub {
            kind = kind == null ? "" : kind;
            pos = pos.immutable();
        }
    }

    public record TownRecord(
            String id,
            String name,
            BlockPos center,
            int radius,
            List<BlockPos> shedSpots,
            BlockPos mentorCottagePos,
            BlockPos associationPos,
            boolean spawnTown,
            int tier,
            boolean v2,
            BlockPos mentorIndoorPos,
            BlockPos mentorYardPos,
            BlockPos tavernCommonRoomPos,
            List<BlockPos> shedWaypointSpots,
            List<TransportHub> transportHubs
    ) {
        public TownRecord {
            center = center.immutable();
            shedSpots = shedSpots.stream().map(BlockPos::immutable).toList();
            mentorCottagePos = mentorCottagePos.immutable();
            associationPos = associationPos.immutable();
            tier = Math.max(1, tier);
            mentorIndoorPos = mentorIndoorPos.immutable();
            mentorYardPos = mentorYardPos.immutable();
            tavernCommonRoomPos = tavernCommonRoomPos.immutable();
            shedWaypointSpots = shedWaypointSpots.stream().map(BlockPos::immutable).toList();
            transportHubs = transportHubs == null ? List.of() : List.copyOf(transportHubs);
        }

        /** Convenience constructor without transport hubs (preserved for existing callers). */
        public TownRecord(String id, String name, BlockPos center, int radius,
                          List<BlockPos> shedSpots, BlockPos mentorCottagePos,
                          BlockPos associationPos, boolean spawnTown, int tier, boolean v2,
                          BlockPos mentorIndoorPos, BlockPos mentorYardPos,
                          BlockPos tavernCommonRoomPos, List<BlockPos> shedWaypointSpots) {
            this(id, name, center, radius, shedSpots, mentorCottagePos, associationPos, spawnTown,
                    tier, v2, mentorIndoorPos, mentorYardPos, tavernCommonRoomPos, shedWaypointSpots, List.of());
        }

        /** Legacy v1 constructor preserved so older towns &amp; saves load identically. */
        public TownRecord(String id, String name, BlockPos center, int radius,
                          List<BlockPos> shedSpots, BlockPos mentorCottagePos,
                          BlockPos associationPos, boolean spawnTown) {
            this(id, name, center, radius, shedSpots, mentorCottagePos, associationPos, spawnTown,
                    1, false,
                    FrontierTownBuilder.mentorIndoorPos(center),
                    FrontierTownBuilder.mentorYardPos(center),
                    FrontierTownBuilder.tavernCommonRoomPos(center),
                    defaultV1ShedWaypoints(center),
                    List.of());
        }

        private static List<BlockPos> defaultV1ShedWaypoints(BlockPos center) {
            List<BlockPos> list = new ArrayList<>();
            for (BlockPos off : FrontierTownBuilder.SHED_ORIGINS) {
                list.add(center.offset(off.getX() + 1, 1, off.getZ() + 4).immutable());
            }
            return list;
        }
    }

    public record ShedAssignment(String townId, int shedIndex, BlockPos shedPos) {
        public ShedAssignment { shedPos = shedPos.immutable(); }
    }

    public record PendingWorldgenTown(
            BlockPos center,
            String name,
            long seed,
            boolean v2,
            BlockPos anchor,
            int tier,
            int radius
    ) {
        public PendingWorldgenTown {
            center = center.immutable();
            anchor = anchor.immutable();
        }

        public PendingWorldgenTown(BlockPos center, String name, long seed) {
            this(center, name, seed, false, center, 1, TownRules.TOWN_RADIUS);
        }
    }

    private final LinkedHashMap<String, TownRecord> towns = new LinkedHashMap<>();
    private final Map<UUID, ShedAssignment> playerSheds = new HashMap<>();
    private final List<PendingWorldgenTown> pendingWorldgen = new ArrayList<>();
    private final Map<UUID, com.projectzero.npc.schedule.NpcPlaces> npcPlaces = new HashMap<>();
    private boolean spawnTownAttempted = false;

    public static TownSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(TownSavedData::new, TownSavedData::load, null), DATA_NAME);
    }

    public Collection<TownRecord> all() {
        return List.copyOf(towns.values());
    }

    public boolean spawnTownAttempted() {
        return spawnTownAttempted;
    }

    public void setSpawnTownAttempted(boolean attempted) {
        if (this.spawnTownAttempted != attempted) {
            this.spawnTownAttempted = attempted;
            setDirty();
        }
    }

    public @Nullable TownRecord spawnTown() {
        for (TownRecord t : towns.values()) {
            if (t.spawnTown()) return t;
        }
        return towns.values().stream().findFirst().orElse(null);
    }

    /** The town new players awaken in, or null: unlike {@link #spawnTown} never just any town. */
    public @Nullable TownRecord startTown() {
        for (TownRecord t : towns.values()) if (t.spawnTown()) return t;
        return null;
    }

    public @Nullable TownRecord byId(String id) {
        return towns.get(id);
    }

    public @Nullable TownRecord findByName(String query) {
        if (query == null || query.isBlank()) return null;
        String norm = query.trim().toLowerCase(Locale.ROOT);
        for (TownRecord t : towns.values()) {
            if (t.name().toLowerCase(Locale.ROOT).equals(norm) || t.id().toLowerCase(Locale.ROOT).equals(norm)) {
                return t;
            }
        }
        for (TownRecord t : towns.values()) {
            if (t.name().toLowerCase(Locale.ROOT).startsWith(norm)) {
                return t;
            }
        }
        return null;
    }

    public @Nullable TownRecord findNearest(BlockPos pos) {
        return towns.values().stream()
                .min(Comparator.comparingDouble(t -> t.center().distSqr(pos)))
                .orElse(null);
    }

    public boolean hasTownNear(BlockPos pos, int minDistance) {
        long minSq = (long) minDistance * minDistance;
        for (TownRecord t : towns.values()) {
            if (t.center().distSqr(pos) <= minSq) return true;
        }
        return false;
    }

    public String pickUniqueName(long seed, com.projectzero.worldgen.continent.Continent continent) {
        java.util.List<String> names = TownRules.names(continent);
        int baseIdx = Math.floorMod((int) (seed ^ (seed >>> 17)), names.size());
        for (int i = 0; i < names.size(); i++) {
            String candidate = names.get((baseIdx + i) % names.size());
            if (findByName(candidate) == null) return candidate;
        }
        String base = names.get(baseIdx);
        int n = 2;
        while (findByName(base + " " + n) != null) n++;
        return base + " " + n;
    }

    public String makeUniqueId(String name) {
        String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
        if (slug.isEmpty()) slug = "frontier_town";
        if (!towns.containsKey(slug)) return slug;
        int n = 2;
        while (towns.containsKey(slug + "_" + n)) n++;
        return slug + "_" + n;
    }

    public TownRecord registerTown(TownRecord record) {
        towns.put(record.id(), record);
        setDirty();
        return record;
    }

    /** Queues a legacy v1 worldgen Frontier Town whose Association &amp; NPCs should finalize once loaded. */
    public void queueWorldgenFinalization(BlockPos center, String name, long seed) {
        if (hasTownNear(center, TownRules.TOWN_RADIUS)) return;
        for (PendingWorldgenTown p : pendingWorldgen) {
            if (p.center().distSqr(center) <= 100) return;
        }
        pendingWorldgen.add(new PendingWorldgenTown(center, name, seed));
        setDirty();
    }

    /** Queues a v2 worldgen Settlement whose Association, waypoints &amp; NPCs should finalize once loaded. */
    public void queueWorldgenFinalizationV2(BlockPos anchor, BlockPos squareCenter, String name,
                                            long seed, int tier, int radius) {
        if (hasTownNear(squareCenter, Math.max(48, radius / 2))) return;
        for (PendingWorldgenTown p : pendingWorldgen) {
            if (p.center().distSqr(squareCenter) <= 256) return;
        }
        pendingWorldgen.add(new PendingWorldgenTown(squareCenter, name, seed, true, anchor, tier, radius));
        setDirty();
    }

    public List<PendingWorldgenTown> pendingWorldgen() {
        return List.copyOf(pendingWorldgen);
    }

    public void removePendingWorldgen(PendingWorldgenTown done) {
        if (pendingWorldgen.remove(done)) {
            setDirty();
        }
    }

    public @Nullable ShedAssignment shedFor(UUID playerId) {
        return playerSheds.get(playerId);
    }

    /** Persists a scheduled NPC's home, workplace, and leisure spots in TownSavedData (§22i). */
    public void saveNpcPlaces(UUID entityId, com.projectzero.npc.schedule.NpcPlaces places) {
        if (entityId == null || places == null) return;
        npcPlaces.put(entityId, places.copy());
        setDirty();
    }

    public @Nullable com.projectzero.npc.schedule.NpcPlaces npcPlaces(UUID entityId) {
        com.projectzero.npc.schedule.NpcPlaces p = npcPlaces.get(entityId);
        return p == null ? null : p.copy();
    }

    /** Assigns a shed in {@code town} round-robin (fewest occupants first) and persists per player. */
    public @Nullable ShedAssignment assignShed(UUID playerId, TownRecord town) {
        ShedAssignment existing = playerSheds.get(playerId);
        if (existing != null && towns.containsKey(existing.townId())) {
            return existing;
        }
        List<BlockPos> sheds = town.shedSpots();
        if (sheds.isEmpty()) return null;

        int[] counts = new int[sheds.size()];
        for (ShedAssignment a : playerSheds.values()) {
            if (town.id().equals(a.townId()) && a.shedIndex() >= 0 && a.shedIndex() < counts.length) {
                counts[a.shedIndex()]++;
            }
        }
        int bestIdx = 0;
        for (int i = 1; i < counts.length; i++) {
            if (counts[i] < counts[bestIdx]) {
                bestIdx = i;
            }
        }
        ShedAssignment assigned = new ShedAssignment(town.id(), bestIdx, sheds.get(bestIdx));
        playerSheds.put(playerId, assigned);
        setDirty();
        return assigned;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("SpawnTownAttempted", spawnTownAttempted);

        ListTag townList = new ListTag();
        for (TownRecord t : towns.values()) {
            CompoundTag ct = new CompoundTag();
            ct.putString("Id", t.id());
            ct.putString("Name", t.name());
            ct.putLong("Center", t.center().asLong());
            ct.putInt("Radius", t.radius());
            ct.putLong("Mentor", t.mentorCottagePos().asLong());
            ct.putLong("Association", t.associationPos().asLong());
            ct.putBoolean("SpawnTown", t.spawnTown());
            ct.putInt("Tier", t.tier());
            ct.putBoolean("V2", t.v2());
            ct.putLong("MentorIndoor", t.mentorIndoorPos().asLong());
            ct.putLong("MentorYard", t.mentorYardPos().asLong());
            ct.putLong("TavernCommon", t.tavernCommonRoomPos().asLong());

            long[] shedLongs = new long[t.shedSpots().size()];
            for (int i = 0; i < shedLongs.length; i++) shedLongs[i] = t.shedSpots().get(i).asLong();
            ct.putLongArray("Sheds", shedLongs);

            long[] shedWpLongs = new long[t.shedWaypointSpots().size()];
            for (int i = 0; i < shedWpLongs.length; i++) shedWpLongs[i] = t.shedWaypointSpots().get(i).asLong();
            ct.putLongArray("ShedWaypoints", shedWpLongs);

            if (!t.transportHubs().isEmpty()) {
                ListTag hubs = new ListTag();
                for (TransportHub hub : t.transportHubs()) {
                    CompoundTag ht = new CompoundTag();
                    ht.putString("Kind", hub.kind());
                    ht.putLong("Pos", hub.pos().asLong());
                    hubs.add(ht);
                }
                ct.put("TransportHubs", hubs);
            }
            townList.add(ct);
        }
        tag.put("Towns", townList);

        ListTag shedList = new ListTag();
        for (Map.Entry<UUID, ShedAssignment> e : playerSheds.entrySet()) {
            CompoundTag st = new CompoundTag();
            st.putUUID("Player", e.getKey());
            st.putString("TownId", e.getValue().townId());
            st.putInt("Index", e.getValue().shedIndex());
            st.putLong("Pos", e.getValue().shedPos().asLong());
            shedList.add(st);
        }
        tag.put("PlayerSheds", shedList);

        ListTag pendList = new ListTag();
        for (PendingWorldgenTown p : pendingWorldgen) {
            CompoundTag pt = new CompoundTag();
            pt.putLong("Center", p.center().asLong());
            pt.putString("Name", p.name());
            pt.putLong("Seed", p.seed());
            pt.putBoolean("V2", p.v2());
            pt.putLong("Anchor", p.anchor().asLong());
            pt.putInt("Tier", p.tier());
            pt.putInt("Radius", p.radius());
            pendList.add(pt);
        }
        tag.put("PendingWorldgen", pendList);

        ListTag npcList = new ListTag();
        for (Map.Entry<UUID, com.projectzero.npc.schedule.NpcPlaces> e : npcPlaces.entrySet()) {
            CompoundTag nt = e.getValue().save();
            nt.putUUID("EntityId", e.getKey());
            npcList.add(nt);
        }
        tag.put("NpcPlaces", npcList);
        return tag;
    }

    public static TownSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        TownSavedData data = new TownSavedData();
        data.spawnTownAttempted = tag.getBoolean("SpawnTownAttempted");

        ListTag townList = tag.getList("Towns", Tag.TAG_COMPOUND);
        for (int i = 0; i < townList.size(); i++) {
            CompoundTag ct = townList.getCompound(i);
            List<BlockPos> sheds = new ArrayList<>();
            for (long l : ct.getLongArray("Sheds")) sheds.add(BlockPos.of(l));
            BlockPos center = BlockPos.of(ct.getLong("Center"));
            boolean v2 = ct.getBoolean("V2");
            int tier = ct.contains("Tier") ? Math.max(1, ct.getInt("Tier")) : 1;

            TownRecord rec;
            if (v2 || ct.contains("MentorIndoor")) {
                List<BlockPos> shedWps = new ArrayList<>();
                for (long l : ct.getLongArray("ShedWaypoints")) shedWps.add(BlockPos.of(l));
                List<TransportHub> hubs = new ArrayList<>();
                ListTag hubList = ct.getList("TransportHubs", Tag.TAG_COMPOUND);
                for (int h = 0; h < hubList.size(); h++) {
                    CompoundTag ht = hubList.getCompound(h);
                    String kind = ht.getString("Kind");
                    if (!kind.isEmpty()) {
                        hubs.add(new TransportHub(kind, BlockPos.of(ht.getLong("Pos"))));
                    }
                }
                rec = new TownRecord(
                        ct.getString("Id"),
                        ct.getString("Name"),
                        center,
                        Math.max(16, ct.getInt("Radius")),
                        sheds,
                        BlockPos.of(ct.getLong("Mentor")),
                        BlockPos.of(ct.getLong("Association")),
                        ct.getBoolean("SpawnTown"),
                        tier,
                        v2,
                        BlockPos.of(ct.getLong("MentorIndoor")),
                        BlockPos.of(ct.getLong("MentorYard")),
                        BlockPos.of(ct.getLong("TavernCommon")),
                        shedWps,
                        hubs
                );
            } else {
                rec = new TownRecord(
                        ct.getString("Id"),
                        ct.getString("Name"),
                        center,
                        Math.max(16, ct.getInt("Radius")),
                        sheds,
                        BlockPos.of(ct.getLong("Mentor")),
                        BlockPos.of(ct.getLong("Association")),
                        ct.getBoolean("SpawnTown"));
            }
            data.towns.put(rec.id(), rec);
        }

        ListTag shedList = tag.getList("PlayerSheds", Tag.TAG_COMPOUND);
        for (int i = 0; i < shedList.size(); i++) {
            CompoundTag st = shedList.getCompound(i);
            if (!st.hasUUID("Player")) continue;
            data.playerSheds.put(st.getUUID("Player"), new ShedAssignment(
                    st.getString("TownId"), st.getInt("Index"), BlockPos.of(st.getLong("Pos"))));
        }

        ListTag pendList = tag.getList("PendingWorldgen", Tag.TAG_COMPOUND);
        for (int i = 0; i < pendList.size(); i++) {
            CompoundTag pt = pendList.getCompound(i);
            BlockPos center = BlockPos.of(pt.getLong("Center"));
            boolean v2 = pt.getBoolean("V2");
            BlockPos anchor = pt.contains("Anchor") ? BlockPos.of(pt.getLong("Anchor")) : center;
            int tier = pt.contains("Tier") ? Math.max(1, pt.getInt("Tier")) : 1;
            int rad = pt.contains("Radius") ? Math.max(32, pt.getInt("Radius")) : TownRules.TOWN_RADIUS;
            data.pendingWorldgen.add(new PendingWorldgenTown(
                    center, pt.getString("Name"), pt.getLong("Seed"), v2, anchor, tier, rad));
        }

        ListTag npcList = tag.getList("NpcPlaces", Tag.TAG_COMPOUND);
        for (int i = 0; i < npcList.size(); i++) {
            CompoundTag nt = npcList.getCompound(i);
            if (!nt.hasUUID("EntityId")) continue;
            data.npcPlaces.put(nt.getUUID("EntityId"), com.projectzero.npc.schedule.NpcPlaces.load(nt));
        }
        return data;
    }
}
