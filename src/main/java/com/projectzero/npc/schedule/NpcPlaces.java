package com.projectzero.npc.schedule;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/**
 * Saved set of meaningful places for a scheduled NPC (home bed, workplace, meal spot, leisure/tavern spot,
 * optional dawn spot). Places only say <em>where</em> activities happen — NPCs walk there naturally and
 * are never leashed or teleported to a post (DESIGN-DOCUMENT.md §22i).
 */
public final class NpcPlaces {
    private String townId = "";
    private @Nullable BlockPos home;
    private @Nullable BlockPos workplace;
    private @Nullable BlockPos mealSpot;
    private @Nullable BlockPos leisureSpot;
    private @Nullable BlockPos dawnSpot;
    private float workYaw = 0.0F;

    public NpcPlaces() {}

    public NpcPlaces(String townId, @Nullable BlockPos home, @Nullable BlockPos workplace,
                     @Nullable BlockPos mealSpot, @Nullable BlockPos leisureSpot,
                     @Nullable BlockPos dawnSpot, float workYaw) {
        this.townId = townId != null ? townId : "";
        this.home = home != null ? home.immutable() : null;
        this.workplace = workplace != null ? workplace.immutable() : null;
        this.mealSpot = mealSpot != null ? mealSpot.immutable() : null;
        this.leisureSpot = leisureSpot != null ? leisureSpot.immutable() : null;
        this.dawnSpot = dawnSpot != null ? dawnSpot.immutable() : null;
        this.workYaw = workYaw;
    }

    public String townId() { return townId; }
    public @Nullable BlockPos home() { return home; }
    public @Nullable BlockPos workplace() { return workplace; }
    public @Nullable BlockPos mealSpot() { return mealSpot; }
    public @Nullable BlockPos leisureSpot() { return leisureSpot; }
    public @Nullable BlockPos dawnSpot() { return dawnSpot; }
    public float workYaw() { return workYaw; }

    public void setTownId(String townId) { this.townId = townId != null ? townId : ""; }
    public void setHome(@Nullable BlockPos pos) { this.home = pos != null ? pos.immutable() : null; }
    public void setWorkplace(@Nullable BlockPos pos) { this.workplace = pos != null ? pos.immutable() : null; }
    public void setMealSpot(@Nullable BlockPos pos) { this.mealSpot = pos != null ? pos.immutable() : null; }
    public void setLeisureSpot(@Nullable BlockPos pos) { this.leisureSpot = pos != null ? pos.immutable() : null; }
    public void setDawnSpot(@Nullable BlockPos pos) { this.dawnSpot = pos != null ? pos.immutable() : null; }
    public void setWorkYaw(float yaw) { this.workYaw = yaw; }

    public boolean hasAny() {
        return home != null || workplace != null || mealSpot != null || leisureSpot != null || dawnSpot != null;
    }

    public @Nullable BlockPos destinationFor(ScheduleBlock block) {
        return switch (block) {
            case SLEEP -> firstNonNull(home, workplace);
            case WORK -> firstNonNull(workplace, home);
            case MEAL -> firstNonNull(mealSpot, leisureSpot, home, workplace);
            case LEISURE -> firstNonNull(leisureSpot, workplace, home);
            case WANDER -> firstNonNull(workplace, leisureSpot, home);
        };
    }

    private static @Nullable BlockPos firstNonNull(BlockPos... candidates) {
        for (BlockPos p : candidates) {
            if (p != null) return p;
        }
        return null;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (!townId.isEmpty()) tag.putString("TownId", townId);
        if (home != null) tag.putLong("Home", home.asLong());
        if (workplace != null) tag.putLong("Work", workplace.asLong());
        if (mealSpot != null) tag.putLong("Meal", mealSpot.asLong());
        if (leisureSpot != null) tag.putLong("Leisure", leisureSpot.asLong());
        if (dawnSpot != null) tag.putLong("Dawn", dawnSpot.asLong());
        tag.putFloat("WorkYaw", workYaw);
        return tag;
    }

    public static NpcPlaces load(CompoundTag tag) {
        NpcPlaces p = new NpcPlaces();
        if (tag.contains("TownId")) p.townId = tag.getString("TownId");
        if (tag.contains("Home")) p.home = BlockPos.of(tag.getLong("Home"));
        if (tag.contains("Work")) p.workplace = BlockPos.of(tag.getLong("Work"));
        if (tag.contains("Meal")) p.mealSpot = BlockPos.of(tag.getLong("Meal"));
        if (tag.contains("Leisure")) p.leisureSpot = BlockPos.of(tag.getLong("Leisure"));
        if (tag.contains("Dawn")) p.dawnSpot = BlockPos.of(tag.getLong("Dawn"));
        if (tag.contains("WorkYaw")) p.workYaw = tag.getFloat("WorkYaw");
        return p;
    }

    public NpcPlaces copy() {
        return new NpcPlaces(townId, home, workplace, mealSpot, leisureSpot, dawnSpot, workYaw);
    }
}
