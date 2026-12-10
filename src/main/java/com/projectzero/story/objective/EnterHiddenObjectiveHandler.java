package com.projectzero.story.objective;

import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code ENTER_HIDDEN} story objective handler (DESIGN-DOCUMENT.md §24b, §24f step 3).
 *
 * <p>Met when the player crosses the Great Stone Door's threshold into a physical Hidden Section.
 * Completes immediately on step start if already met retroactively.
 */
public final class EnterHiddenObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "ENTER_HIDDEN";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        if (state.hasFlag("act2_entered_hidden")) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        return Result.UNCHANGED;
    }

    @Override
    public Result onEnterHidden(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                HiddenDungeonSavedData.HiddenSection section) {
        if (section == null) return Result.UNCHANGED;
        if ("kneeling_court".equalsIgnoreCase(step.target()) && !section.kneelingCourt) {
            return Result.UNCHANGED;
        }
        state.setFlag("act2_entered_hidden", true);
        state.setProgress(step.count());
        return Result.COMPLETED;
    }
}
