package com.projectzero.story.objective;

import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.jobs.JobService;
import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import com.projectzero.story.StoryVoiceQueue;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * {@code JOB_ADVANCED} story objective handler (DESIGN-DOCUMENT.md §5, §24b).
 * Satisfied by any job advancement (Proving Gate, Hidden Dungeon, or already earned before the step starts).
 */
public final class JobAdvancedObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "JOB_ADVANCED";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result onStepStart(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        if (JobService.get(player).hasAdvancedForm()) {
            StoryVoiceQueue.enqueueLines(player,
                    List.of("story.projectzero.step.the_proving.already_advanced"), step.weaverVoice());
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        // Receptionist invitation line when player is C rank+ and the step starts
        if (AssociationService.rank(player).ordinal() >= HunterRank.C.ordinal()) {
            player.sendSystemMessage(Component.literal("<Receptionist> ").withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("story.projectzero.step.the_proving.receptionist")
                            .withStyle(ChatFormatting.WHITE)));
        }
        StoryVoiceQueue.enqueueLines(player,
                List.of("story.projectzero.step.the_proving.sys1"), step.weaverVoice());
        return Result.UNCHANGED;
    }

    @Override
    public Result onFlagChanged(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state,
                                String flagId, boolean value) {
        if (value && ("job_advanced".equals(flagId) || JobService.get(player).hasAdvancedForm())) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        return Result.UNCHANGED;
    }

    @Override
    public Result checkPassive(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        if (JobService.get(player).hasAdvancedForm()) {
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        return Result.UNCHANGED;
    }
}
