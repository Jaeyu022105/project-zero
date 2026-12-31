package com.projectzero.land;

import com.projectzero.land.build.BuildSite;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Plots, the survey of each town, building sites and who may use whose land, for one dimension. */
public final class LandData extends SavedData {
    private static final String NAME = "projectzero_land";

    private final Map<Integer, Plot> plots = new LinkedHashMap<>();
    private final Long2ObjectOpenHashMap<List<Plot>> byChunk = new Long2ObjectOpenHashMap<>();
    private final Map<String, TownLand> towns = new LinkedHashMap<>();
    public final Map<Integer, BuildSite> sites = new LinkedHashMap<>();
    /** Guests of a landowner: they may build and open things on all of that owner's land. */
    private final Map<UUID, Map<UUID, String>> guests = new HashMap<>();
    private int nextId = 1;

    public static LandData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(LandData::new, LandData::load, null), NAME);
    }

    public int takeId() {
        setDirty();
        return nextId++;
    }

    public void add(Plot p) {
        plots.put(p.id, p);
        BoundingBox b = p.box;
        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++) {
            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                byChunk.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>(2)).add(p);
            }
        }
        setDirty();
    }

    public Collection<Plot> plots() { return plots.values(); }
    public @Nullable Plot plot(int id) { return plots.get(id); }

    public @Nullable Plot plotAt(BlockPos pos) {
        List<Plot> here = byChunk.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        if (here != null) for (Plot p : here) if (p.contains(pos)) return p;
        return null;
    }

    /** Whether any plot (or any owned one) touches a box, looking along the ground only. */
    public boolean touches(int x0, int z0, int x1, int z1, boolean ownedOnly) {
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                List<Plot> here = byChunk.get(ChunkPos.asLong(cx, cz));
                if (here == null) continue;
                for (Plot p : here) if ((!ownedOnly || p.owner != null) && p.box.intersects(x0, z0, x1, z1)) return true;
            }
        }
        return false;
    }

    public TownLand town(String id) {
        TownLand t = towns.get(id);
        if (t == null) {
            towns.put(id, t = new TownLand(id));
            setDirty();
        }
        return t;
    }

    /** Starts a town's survey over: unsold plots go, sold ones stay. Its old stalls and keepers are left standing. */
    public void restart(String townId) {
        plots.values().removeIf(p -> p.townId.equals(townId) && p.owner == null);
        byChunk.values().forEach(l -> l.removeIf(p -> p.townId.equals(townId) && p.owner == null));
        towns.remove(townId);
        setDirty();
    }

    public List<Plot> of(UUID owner) { return plots.values().stream().filter(p -> owner.equals(p.owner)).toList(); }
    public List<Plot> in(String townId) { return plots.values().stream().filter(p -> p.townId.equals(townId)).toList(); }

    public Map<UUID, String> guests(UUID owner) { return guests.getOrDefault(owner, Map.of()); }

    public void setGuest(UUID owner, UUID guest, String name, boolean welcome) {
        Map<UUID, String> m = guests.computeIfAbsent(owner, k -> new LinkedHashMap<>());
        if (welcome) m.put(guest, name);
        else m.remove(guest);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("next", nextId);
        ListTag l = new ListTag();
        for (Plot p : plots.values()) l.add(p.save());
        tag.put("plots", l);
        l = new ListTag();
        for (TownLand t : towns.values()) l.add(t.save());
        tag.put("towns", l);
        l = new ListTag();
        for (BuildSite s : sites.values()) l.add(s.save());
        tag.put("sites", l);
        l = new ListTag();
        for (var e : guests.entrySet()) {
            for (var g : e.getValue().entrySet()) {
                CompoundTag c = new CompoundTag();
                c.putUUID("owner", e.getKey());
                c.putUUID("guest", g.getKey());
                c.putString("name", g.getValue());
                l.add(c);
            }
        }
        tag.put("guests", l);
        return tag;
    }

    private static LandData load(CompoundTag tag, HolderLookup.Provider registries) {
        LandData d = new LandData();
        d.nextId = Math.max(1, tag.getInt("next"));
        for (Tag t : tag.getList("plots", Tag.TAG_COMPOUND)) d.add(Plot.load((CompoundTag) t));
        for (Tag t : tag.getList("towns", Tag.TAG_COMPOUND)) {
            TownLand l = TownLand.load((CompoundTag) t);
            d.towns.put(l.townId, l);
        }
        for (Tag t : tag.getList("sites", Tag.TAG_COMPOUND)) {
            BuildSite s = BuildSite.load((CompoundTag) t);
            if (s != null) d.sites.put(s.id, s);
        }
        for (Tag t : tag.getList("guests", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.guests.computeIfAbsent(c.getUUID("owner"), k -> new LinkedHashMap<>()).put(c.getUUID("guest"), c.getString("name"));
        }
        d.setDirty(false);
        return d;
    }
}
