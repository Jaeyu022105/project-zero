package com.projectzero.story.objective;

import com.projectzero.leveling.LevelingService;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code REACH_LEVEL} objective handler: completes once the player's System level reaches
 * {@link StoryStep#count()}.
 */
public final class ReachLevelObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "REACH_LEVEL";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result checkPassive(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        int level = LevelingService.get(player).level();
        return evaluate(level, step, state);
    }

    @Override
    public Result onLevelUp(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state, int newLevel) {
        return evaluate(newLevel, step, state);
    }

    private static Result evaluate(int level, StoryStep step, PlayerStory state) {
        int clamped = Math.min(level, step.count());
        boolean changed = state.progress() != clamped;
        if (changed) state.setProgress(clamped);
        if (level >= step.count()) return Result.COMPLETED;
        return changed ? Result.PROGRESSED : Result.UNCHANGED;
    }
}
