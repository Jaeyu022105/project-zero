package com.projectzero.association;

import com.projectzero.leveling.LevelingService;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Overworld {@link SavedData} tracking each hunter's level and rank for the Association Ranking Board
 * (DESIGN-DOCUMENT.md §16c). Updated on login and level-up.
 */
public class AssociationRankingData extends SavedData {
    private static final String DATA_NAME = "projectzero_association_ranking";

    public record Entry(UUID id, String name, int level, String rank) {}

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    public static AssociationRankingData get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) return new AssociationRankingData();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(AssociationRankingData::new, AssociationRankingData::load, null),
                DATA_NAME);
    }

    public static void record(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        AssociationRankingData data = get(player.getServer());
        int level = LevelingService.get(player).level();
        String rank = AssociationService.rank(player).name();
        String name = player.getGameProfile().getName();
        data.entries.put(player.getUUID(), new Entry(player.getUUID(), name, level, rank));
        data.setDirty();
    }

    public List<Entry> sortedAll() {
        List<Entry> list = new ArrayList<>(entries.values());
        list.sort(Comparator.comparingInt(Entry::level).reversed().thenComparing(Entry::name));
        return list;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry e : entries.values()) {
            CompoundTag et = new CompoundTag();
            et.putUUID("Id", e.id());
            et.putString("Name", e.name());
            et.putInt("Level", e.level());
            et.putString("Rank", e.rank());
            list.add(et);
        }
        tag.put("Entries", list);
        return tag;
    }

    public static AssociationRankingData load(CompoundTag tag, HolderLookup.Provider registries) {
        AssociationRankingData data = new AssociationRankingData();
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag et = list.getCompound(i);
            if (!et.hasUUID("Id")) continue;
            UUID id = et.getUUID("Id");
            String name = et.getString("Name");
            int level = et.getInt("Level");
            String rank = et.getString("Rank");
            data.entries.put(id, new Entry(id, name, level, rank.isEmpty() ? "E" : rank));
        }
        return data;
    }
}
