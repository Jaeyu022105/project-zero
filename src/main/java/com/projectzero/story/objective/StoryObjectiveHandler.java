package com.projectzero.story.objective;

import com.projectzero.association.HunterRank;
import com.projectzero.gates.GateRank;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Pluggable objective handler for one {@link StoryStep#objectiveType()} (DESIGN-DOCUMENT.md §24f).
 *
 * <p>Add a new objective type by implementing this interface and registering an instance in
 * {@link StoryObjectiveRegistry}. Every check returns a {@link CheckResult} describing whether
 * progress changed and/or the step is now complete.
 */
public interface StoryObjectiveHandler {
    enum Result {
        UNCHANGED,
        PROGRESSED,
        COMPLETED
    }

    /** Stable uppercase id referenced by {@code "objective_type"} in story act JSONs. */
    String id();

    /** Called immediately when a step becomes active; may complete immediately if already met. */
    default Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        return checkPassive(player, act, step, state);
    }

    /** Called periodically (every {@code StoryRules.PASSIVE_CHECK_INTERVAL_TICKS}) on the server. */
    default Result checkPassive(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} kills an entity. */
    default Result onKill(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, EntityType<?> killedType) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} clears a gate of rank {@code rank}. */
    default Result onGateClear(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, GateRank rank) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} claims a completed Association bounty of rank {@code bountyRank}. */
    default Result onBountyComplete(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, HunterRank bountyRank) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} levels up. */
    default Result onLevelUp(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, int newLevel) {
        return Result.UNCHANGED;
    }

    /** Called when a story flag changes on {@code player}. */
    default Result onFlagChanged(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                 String flagId, boolean value) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} enters a gate portal into a dungeon slot. */
    default Result onEnterGate(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                               com.projectzero.gates.DungeonSavedData.DungeonRecord rec) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} crosses a Great Stone Door into a physical Hidden Section. */
    default Result onEnterHidden(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                 com.projectzero.gates.hidden.HiddenDungeonSavedData.HiddenSection section) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} resolves a Hidden Dungeon trial ({@code judged}, {@code left}, or {@code died}). */
    default Result onHiddenTrialResult(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                       com.projectzero.gates.hidden.HiddenDungeonSavedData.HiddenSection section,
                                       String outcome) {
        return Result.UNCHANGED;
    }

    /** Called when {@code player} participates in clearing floor {@code floorNumber} of {@code towerId}. */
    default Result onTowerFloorCleared(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                       String towerId, int floorNumber) {
        return Result.UNCHANGED;
    }

    /** Optional world marker position shown on the minimap and world map for this step. */
    default @Nullable BlockPos findMarker(ServerPlayer player, StoryAct act, StoryStep step) {
        return null;
    }

    /** Formats the compact HUD / Story Window objective line for this step. */
    default Component formatObjective(StoryStep step, int progress) {
        if (!step.objectiveKey().isEmpty()) {
            return Component.translatable(step.objectiveKey(), progress, step.count());
        }
        return Component.translatable(step.titleKey());
    }
}
