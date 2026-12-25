package com.projectzero.transport;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/** The cable car lines of a level (DESIGN-DOCUMENT §36f). */
public final class CableSavedData extends SavedData {
    final Map<String, CableLine> lines = new LinkedHashMap<>();

    public static CableSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CableSavedData::new, CableSavedData::load, null), "projectzero_cable_cars");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag l = new ListTag();
        for (CableLine c : lines.values()) l.add(c.save());
        tag.put("Lines", l);
        return tag;
    }

    public static CableSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CableSavedData d = new CableSavedData();
        ListTag l = tag.getList("Lines", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CableLine c = CableLine.load(l.getCompound(i));
            d.lines.put(c.id, c);
        }
        return d;
    }
}
