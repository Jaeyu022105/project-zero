package com.projectzero.story.objective;

import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import com.projectzero.towers.TowerSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * {@code TOWER_FLOOR} objective handler (DESIGN-DOCUMENT.md §21c, §24f):
 * completes when the player has cleared floor {@link StoryStep#count()} of tower {@link StoryStep#target()}
 * (personally or as part of the clearing party). Supports retroactive completion for players who
 * climbed the tower before Act III started.
 */
public final class TowerFloorObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "TOWER_FLOOR";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        return evaluate(player, step, state);
    }

    @Override
    public Result checkPassive(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        return evaluate(player, step, state);
    }

    @Override
    public Result onTowerFloorCleared(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                      String towerId, int floorNumber) {
        if (!step.target().equalsIgnoreCase(towerId)) return Result.UNCHANGED;
        return evaluate(player, step, state);
    }

    private Result evaluate(ServerPlayer player, StoryStep step, PlayerStory state) {
        String towerId = step.target();
        if (towerId == null || towerId.isEmpty()) return Result.UNCHANGED;

        TowerSavedData data = TowerSavedData.get(player.serverLevel());
        int highest = data.highestPlayerClearedFloor(player.getUUID(), towerId);
        // Also recognize story flags if set via debug /pz story flag.
        for (int f = 1; f <= step.count(); f++) {
            if (state.hasFlag(towerId + "_floor_" + f)) {
                highest = Math.max(highest, f);
            }
        }

        int clamped = Math.min(step.count(), highest);
        if (clamped >= step.count()) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        if (clamped > state.progress()) {
            state.setProgress(clamped);
            return Result.PROGRESSED;
        }
        return Result.UNCHANGED;
    }

    @Override
    public @Nullable BlockPos findMarker(ServerPlayer player, StoryAct act, StoryStep step) {
        String towerId = step.target();
        if (towerId == null || towerId.isEmpty()) return null;
        ServerLevel level = player.serverLevel();
        return TowerSavedData.get(level).findNearestBuiltOrPending(
                level.dimension().location(), player.blockPosition(), towerId);
    }
}
