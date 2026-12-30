package com.projectzero.arena;

import com.projectzero.gates.GateRank;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Every hunter's record on the sand; one ladder for all arenas of the world. */
public final class ArenaData extends SavedData {
    public static final class Fighter {
        public String name = "";
        public int points, won, lost;
        /** Highest rank won, as an ordinal; -1 for none. */
        public int best = -1;
        public long day = -1;
        public int wonToday;
        /** An entry fee to hand back: the server stopped during the bout. */
        public long owed;
    }

    private final Map<UUID, Fighter> fighters = new HashMap<>();

    public static ArenaData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(ArenaData::new, ArenaData::load, null), "projectzero_arena");
    }

    public Fighter of(ServerPlayer p) {
        Fighter f = fighters.computeIfAbsent(p.getUUID(), k -> new Fighter());
        f.name = p.getGameProfile().getName();
        long today = p.server.overworld().getDayTime() / 24000L;
        if (f.day != today) {
            f.day = today;
            f.wonToday = 0;
        }
        setDirty();
        return f;
    }

    /** The bout a hunter may enter next: one rank over the best they won, or their own hunter rank if that is higher. */
    public GateRank open(ServerPlayer p) {
        int own = com.projectzero.association.AssociationService.rank(p).ordinal();
        return GateRank.values()[Math.min(GateRank.values().length - 1, Math.max(own, of(p).best + 1))];
    }

    public List<Fighter> ladder() {
        return fighters.values().stream().filter(f -> f.won + f.lost > 0).sorted(Comparator.comparingInt((Fighter f) -> -f.points).thenComparing(f -> f.name)).toList();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag l = new ListTag();
        fighters.forEach((id, f) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", id);
            c.putString("name", f.name);
            c.putInt("points", f.points);
            c.putInt("won", f.won);
            c.putInt("lost", f.lost);
            c.putInt("best", f.best);
            c.putLong("day", f.day);
            c.putInt("today", f.wonToday);
            c.putLong("owed", f.owed);
            l.add(c);
        });
        tag.put("fighters", l);
        return tag;
    }

    private static ArenaData load(CompoundTag tag, HolderLookup.Provider registries) {
        ArenaData d = new ArenaData();
        for (Tag t : tag.getList("fighters", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Fighter f = new Fighter();
            f.name = c.getString("name");
            f.points = c.getInt("points");
            f.won = c.getInt("won");
            f.lost = c.getInt("lost");
            f.best = c.getInt("best");
            f.day = c.getLong("day");
            f.wonToday = c.getInt("today");
            f.owed = c.getLong("owed");
            d.fighters.put(c.getUUID("id"), f);
        }
        return d;
    }
}
