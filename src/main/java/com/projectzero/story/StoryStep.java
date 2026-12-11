package com.projectzero.story;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One ordered step inside a {@link StoryAct}, loaded from JSON ({@code data/projectzero/story/acts/*.json}).
 */
public record StoryStep(
        String id,
        String titleKey,
        String objectiveKey,
        List<String> systemLines,
        List<String> completionLines,
        List<String> dialogueLines,
        String dialogueOptionKey,
        boolean weaverVoice,
        String objectiveType,
        String target,
        int count,
        double radius,
        boolean consumeItem,
        @Nullable ResourceLocation requiredItem,
        StoryReward rewards
) {
    public StoryStep {
        systemLines = systemLines == null ? List.of() : List.copyOf(systemLines);
        completionLines = completionLines == null ? List.of() : List.copyOf(completionLines);
        dialogueLines = dialogueLines == null ? List.of() : List.copyOf(dialogueLines);
        rewards = rewards == null ? StoryReward.EMPTY : rewards;
        count = Math.max(1, count);
        radius = radius > 0.0 ? radius : StoryRules.DEFAULT_REACH_RADIUS;
    }

    /** Lines shown in the NPC dialogue box for TALK_TO steps (falls back to systemLines if omitted). */
    public List<String> effectiveDialogueLines() {
        return dialogueLines.isEmpty() ? systemLines : dialogueLines;
    }
}
