package com.projectzero.association.building;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Remembers placed Hunter Association building centers per dimension so story REACH steps and map
 * markers can locate them reliably without scanning unloaded terrain.
 */
public final class AssociationSiteData extends SavedData {
    private static final String NAME = "projectzero_association_sites";
    private final List<BlockPos> sites = new ArrayList<>();

    public static AssociationSiteData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(AssociationSiteData::new, AssociationSiteData::load, null),
                NAME);
    }

    public void record(BlockPos center) {
        BlockPos imm = center.immutable();
        for (BlockPos existing : sites) {
            if (existing.distSqr(imm) < 100.0) return;
        }
        sites.add(imm);
        setDirty();
    }

    public List<BlockPos> sites() {
        return List.copyOf(sites);
    }

    public @Nullable BlockPos nearest(BlockPos from) {
        return sites.stream()
                .min(Comparator.comparingDouble(p -> p.distSqr(from)))
                .orElse(null);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (BlockPos p : sites) {
            list.add(LongTag.valueOf(p.asLong()));
        }
        tag.put("sites", list);
        return tag;
    }

    private static AssociationSiteData load(CompoundTag tag, HolderLookup.Provider provider) {
        AssociationSiteData data = new AssociationSiteData();
        if (tag.contains("sites", Tag.TAG_LIST)) {
            ListTag list = tag.getList("sites", Tag.TAG_LONG);
            for (int i = 0; i < list.size(); i++) {
                data.sites.add(BlockPos.of(((LongTag) list.get(i)).getAsLong()));
            }
        }
        return data;
    }
}
