package com.projectzero.gates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.UUID;

/**
 * Per-dimension SavedData persisting all active Sealed Zones across reloads (DESIGN-DOCUMENT.md §9).
 */
public class SealedZoneSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_sealed_zones";

    public enum State {
        WARNING, SEALED, CLEARED;

        public static State byOrdinal(int ord) {
            State[] all = values();
            return ord >= 0 && ord < all.length ? all[ord] : WARNING;
        }
    }

    public static final class SealedZone {
        public final UUID id;
        public final BlockPos center;
        public final int radius;
        public final GateRank rank;
        public final int themeSeed;
        public State state;
        public long stateStartTick;
        public int wave;
        public long nextWaveTick;
        public @Nullable UUID bossId;
        public final Set<UUID> playersInside = new HashSet<>();

        public SealedZone(UUID id, BlockPos center, int radius, GateRank rank, int themeSeed, State state, long stateStartTick) {
            this.id = id;
            this.center = center.immutable();
            this.radius = radius;
            this.rank = rank;
            this.themeSeed = themeSeed;
            this.state = state;
            this.stateStartTick = stateStartTick;
        }
    }

    private final LinkedHashMap<UUID, SealedZone> zones = new LinkedHashMap<>();

    public static SealedZoneSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(SealedZoneSavedData::new, SealedZoneSavedData::load, null),
                DATA_NAME);
    }

    public Collection<SealedZone> zones() {
        return zones.values();
    }

    public @Nullable SealedZone get(UUID id) {
        return zones.get(id);
    }

    public void put(SealedZone zone) {
        zones.put(zone.id, zone);
        setDirty();
    }

    public @Nullable SealedZone remove(UUID id) {
        SealedZone removed = zones.remove(id);
        if (removed != null) setDirty();
        return removed;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (SealedZone z : zones.values()) {
            CompoundTag zt = new CompoundTag();
            zt.putUUID("Id", z.id);
            zt.putLong("Center", z.center.asLong());
            zt.putInt("Radius", z.radius);
            zt.putString("Rank", z.rank.name());
            zt.putInt("ThemeSeed", z.themeSeed);
            zt.putInt("State", z.state.ordinal());
            zt.putLong("StateStart", z.stateStartTick);
            zt.putInt("Wave", z.wave);
            zt.putLong("NextWave", z.nextWaveTick);
            if (z.bossId != null) zt.putUUID("BossId", z.bossId);
            ListTag players = new ListTag();
            for (UUID pid : z.playersInside) {
                players.add(NbtUtils.createUUID(pid));
            }
            zt.put("PlayersInside", players);
            list.add(zt);
        }
        tag.put("Zones", list);
        return tag;
    }

    public static SealedZoneSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        SealedZoneSavedData data = new SealedZoneSavedData();
        ListTag list = tag.getList("Zones", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag zt = list.getCompound(i);
            if (!zt.hasUUID("Id")) continue;
            UUID id = zt.getUUID("Id");
            BlockPos center = BlockPos.of(zt.getLong("Center"));
            int radius = Math.max(10, zt.getInt("Radius"));
            GateRank rank = GateRank.byName(zt.getString("Rank"));
            if (rank == null) rank = GateRank.B;
            int themeSeed = zt.getInt("ThemeSeed");
            State state = State.byOrdinal(zt.getInt("State"));
            long stateStart = zt.getLong("StateStart");

            SealedZone z = new SealedZone(id, center, radius, rank, themeSeed, state, stateStart);
            z.wave = zt.getInt("Wave");
            z.nextWaveTick = zt.getLong("NextWave");
            if (zt.hasUUID("BossId")) z.bossId = zt.getUUID("BossId");
            ListTag players = zt.getList("PlayersInside", Tag.TAG_INT_ARRAY);
            for (int j = 0; j < players.size(); j++) {
                z.playersInside.add(NbtUtils.loadUUID(players.get(j)));
            }
            data.zones.put(id, z);
        }
        return data;
    }
}
