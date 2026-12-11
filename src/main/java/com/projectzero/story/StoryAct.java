package com.projectzero.story;

import com.projectzero.association.HunterRank;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * One data-driven story act ({@code data/projectzero/story/acts/*.json}), ordered by {@link #order}.
 */
public record StoryAct(
        String id,
        int order,
        String titleKey,
        String descriptionKey,
        HunterRank requiredRank,
        int requiredLevel,
        boolean testAct,
        boolean openEnded,
        List<String> requiredFlags,
        List<StoryStep> steps,
        StoryReward rewards,
        List<String> completionLines
) {
    public StoryAct {
        requiredRank = requiredRank == null ? HunterRank.E : requiredRank;
        requiredLevel = Math.max(1, requiredLevel);
        requiredFlags = requiredFlags == null ? List.of() : List.copyOf(requiredFlags);
        steps = steps == null ? List.of() : List.copyOf(steps);
        rewards = rewards == null ? StoryReward.EMPTY : rewards;
        completionLines = completionLines == null ? List.of() : List.copyOf(completionLines);
    }

    public @Nullable StoryStep firstStep() {
        return steps.isEmpty() ? null : steps.get(0);
    }

    public @Nullable StoryStep stepById(String stepId) {
        if (stepId == null || stepId.isEmpty()) return null;
        for (StoryStep s : steps) {
            if (s.id().equals(stepId)) return s;
        }
        return null;
    }

    public int indexOfStep(String stepId) {
        if (stepId == null || stepId.isEmpty()) return -1;
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).id().equals(stepId)) return i;
        }
        return -1;
    }

    public @Nullable StoryStep nextStepAfter(String stepId) {
        int idx = indexOfStep(stepId);
        if (idx < 0 || idx + 1 >= steps.size()) return null;
        return steps.get(idx + 1);
    }

    public boolean isEligible(HunterRank playerRank, int playerLevel, Set<String> playerFlags) {
        if (playerRank.ordinal() < requiredRank.ordinal() || playerLevel < requiredLevel) return false;
        for (String flag : requiredFlags) {
            if (!playerFlags.contains(flag)) return false;
        }
        return true;
    }

    public boolean isEligible(HunterRank playerRank, int playerLevel) {
        return isEligible(playerRank, playerLevel, Set.of());
    }
}
