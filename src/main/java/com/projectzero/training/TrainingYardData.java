package com.projectzero.training;

import com.projectzero.ProjectZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Training yards in the overworld (one per town that has one) and which towns were already tried. */
public final class TrainingYardData extends SavedData {
    private static final String NAME = ProjectZero.MOD_ID + "_training_yards";

    /** A built yard: its centre, the Yard Master's post and the way he faces. */
    public record Yard(String townId, BlockPos center, BlockPos masterPost, float masterYaw) {
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("Town", townId);
            t.putLong("Center", center.asLong());
            t.putLong("Master", masterPost.asLong());
            t.putFloat("Yaw", masterYaw);
            return t;
        }

        static Yard load(CompoundTag t) {
            return new Yard(t.getString("Town"), BlockPos.of(t.getLong("Center")), BlockPos.of(t.getLong("Master")),
                    t.getFloat("Yaw"));
        }
    }

    private final List<Yard> yards = new ArrayList<>();
    private final Set<String> attempted = new HashSet<>();

    public static TrainingYardData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new Factory<>(TrainingYardData::new, TrainingYardData::load, null), NAME);
    }

    public List<Yard> yards() { return List.copyOf(yards); }

    public boolean attempted(String townId) { return attempted.contains(townId); }

    public void markAttempted(String townId) {
        if (attempted.add(townId)) setDirty();
    }

    public void add(Yard yard) {
        yards.add(yard);
        setDirty();
    }

    public @Nullable Yard nearest(BlockPos pos, double within) {
        Yard best = null;
        double bestD = within * within;
        for (Yard y : yards) {
            double d = y.center().distSqr(pos);
            if (d <= bestD) {
                best = y;
                bestD = d;
            }
        }
        return best;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Yard y : yards) list.add(y.save());
        tag.put("Yards", list);
        ListTag tried = new ListTag();
        for (String id : attempted) {
            CompoundTag t = new CompoundTag();
            t.putString("Town", id);
            tried.add(t);
        }
        tag.put("Attempted", tried);
        return tag;
    }

    public static TrainingYardData load(CompoundTag tag, HolderLookup.Provider registries) {
        TrainingYardData d = new TrainingYardData();
        ListTag list = tag.getList("Yards", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) d.yards.add(Yard.load(list.getCompound(i)));
        ListTag tried = tag.getList("Attempted", Tag.TAG_COMPOUND);
        for (int i = 0; i < tried.size(); i++) d.attempted.add(tried.getCompound(i).getString("Town"));
        return d;
    }
}
