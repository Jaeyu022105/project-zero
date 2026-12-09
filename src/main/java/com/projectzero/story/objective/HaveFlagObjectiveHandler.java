package com.projectzero.story.objective;

import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code HAVE_FLAG} objective handler: completes once {@link StoryStep#target()} is set in the
 * player's story flags.
 */
public final class HaveFlagObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "HAVE_FLAG";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result checkPassive(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        if (state.hasFlag(step.target())) {
            state.setProgress(1);
            return Result.COMPLETED;
        }
        return Result.UNCHANGED;
    }

    @Override
    public Result onFlagChanged(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                String flagId, boolean value) {
        if (value && step.target().equals(flagId)) {
            state.setProgress(1);
            return Result.COMPLETED;
        }
        return Result.UNCHANGED;
    }
}
