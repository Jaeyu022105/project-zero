package com.projectzero.story.objective;

import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import com.projectzero.story.StoryVoiceQueue;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * {@code HIDDEN_TRIAL} story objective handler (DESIGN-DOCUMENT.md §24b, §24f step 3).
 *
 * <p>Handles all three outcomes ({@code "judged"}, {@code "left"}, {@code "died"}):
 * <ul>
 *   <li>{@code judged}: sets {@code court_judged}, plays the Kneeling Court judgement lines, and completes.</li>
 *   <li>{@code left}: sets {@code court_left} and completes without blocking the story (no advancement/title).</li>
 *   <li>{@code died}: sets {@code court_died} and completes so the player is never softlocked.</li>
 * </ul>
 */
public final class HiddenTrialObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "HIDDEN_TRIAL";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        if (state.hasFlag("court_judged") || state.hasFlag("court_left") || state.hasFlag("court_died")) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        return Result.UNCHANGED;
    }

    @Override
    public Result onHiddenTrialResult(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                      HiddenDungeonSavedData.HiddenSection section, String outcome) {
        if (outcome == null) return Result.UNCHANGED;
        if ("kneeling_court".equalsIgnoreCase(step.target()) && section != null && !section.kneelingCourt) {
            return Result.UNCHANGED;
        }
        switch (outcome.toLowerCase()) {
            case "judged" -> {
                state.setFlag("court_judged", true);
                // Exact Claude Act II step 5 judgement lines (followed by Task 1's advancement notice):
                StoryVoiceQueue.enqueueLines(player, List.of(
                        "story.projectzero.act2.court.judged1",
                        "story.projectzero.act2.court.judged2"
                ), false);
            }
            case "left" -> state.setFlag("court_left", true);
            case "died" -> state.setFlag("court_died", true);
            default -> {
                return Result.UNCHANGED;
            }
        }
        state.setProgress(step.count());
        return Result.COMPLETED;
    }
}
