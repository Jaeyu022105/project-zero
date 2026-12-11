package com.projectzero.story;

import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncStoryPacket;
import com.projectzero.story.objective.CompleteBountyObjectiveHandler;
import com.projectzero.story.objective.StoryObjectiveHandler;
import com.projectzero.story.objective.StoryObjectiveRegistry;
import com.projectzero.story.objective.TalkToObjectiveHandler;
import com.projectzero.titles.TitleService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-authoritative public API for the main story quest framework (DESIGN-DOCUMENT.md §24).
 *
 * <p>Runs alongside the active Association bounty without ever blocking sandbox play. When the
 * gamerule {@code projectzero:mainStory} is false, story progression pauses and the HUD track hides.
 */
public final class StoryService {
    private StoryService() {}

    public static boolean isEnabled(ServerPlayer player) {
        return player.serverLevel().getGameRules().getBoolean(StoryRules.MAIN_STORY);
    }

    // ---- Public Story Flags API (§24f) ----

    public static boolean hasFlag(ServerPlayer player, String flagId) {
        return PlayerStory.get(player).hasFlag(flagId);
    }

    public static boolean setFlag(ServerPlayer player, String flagId) {
        return setFlag(player, flagId, true);
    }

    public static boolean setFlag(ServerPlayer player, String flagId, boolean value) {
        PlayerStory state = PlayerStory.get(player);
        boolean changed = state.setFlag(flagId, value);
        if (!changed) return false;
        PlayerStory.saveTo(player, state);

        if (isEnabled(player)) {
            StoryAct act = StoryRegistry.act(state.currentAct());
            StoryStep step = act == null ? null : act.stepById(state.currentStep());
            if (act != null && step != null) {
                StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
                if (handler != null) {
                    applyHandlerResult(player, act, step, state, handler.onFlagChanged(player, act, step, state, flagId, value));
                    return true;
                }
            }
        }
        sync(player);
        return true;
    }

    // ---- Queries ----

    public static @Nullable StoryAct activeAct(ServerPlayer player) {
        PlayerStory state = PlayerStory.get(player);
        return StoryRegistry.act(state.currentAct());
    }

    public static @Nullable StoryStep activeStep(ServerPlayer player) {
        PlayerStory state = PlayerStory.get(player);
        return StoryRegistry.step(state.currentAct(), state.currentStep());
    }

    // ---- Act & Step Lifecycle ----

    /** Synchronizes story flags derived from existing gameplay state (license, job) for retroactive play. */
    public static void syncDerivedFlags(ServerPlayer player, PlayerStory state) {
        boolean changed = false;
        if (AssociationService.registered(player) && !state.hasFlag("hunter_registered")) {
            state.setFlag("hunter_registered", true);
            changed = true;
        }
        if (JobService.get(player).hasJob() && !state.hasFlag("job_assigned")) {
            state.setFlag("job_assigned", true);
            changed = true;
        }
        if (changed) {
            PlayerStory.saveTo(player, state);
        }
    }

    /**
     * Ensures the player has an active eligible act if {@code projectzero:mainStory} is enabled
     * and they have no active act yet. Never overrides an already-active real act.
     */
    public static void ensureActiveAct(ServerPlayer player) {
        if (!isEnabled(player)) {
            sync(player);
            return;
        }
        PlayerStory state = PlayerStory.get(player);
        syncDerivedFlags(player, state);

        if (state.hasActiveStep()) {
            // Validate the saved act/step still exists after datapack reload.
            StoryAct act = StoryRegistry.act(state.currentAct());
            StoryStep step = act == null ? null : act.stepById(state.currentStep());
            if (act != null && step != null) {
                sync(player);
                return;
            }
            state.clearActive();
            PlayerStory.saveTo(player, state);
        }

        // Seamless resume for players who paused at the end of Act III part 1 (first_drill) before part 2 landed.
        if (state.hasFlag("act3_rise_paused") && !state.hasFlag("ashen_hand_exposed")) {
            StoryAct act3 = StoryRegistry.act("act3_rise");
            StoryStep recruiter = act3 != null ? act3.stepById("the_recruiter") : null;
            if (act3 != null && recruiter != null && !state.isStepCompleted("act3_rise", "the_report")) {
                state.setFlag("act3_rise_paused", false);
                startActInternal(player, state, act3, recruiter, true);
                return;
            }
        }

        HunterRank rank = AssociationService.rank(player);
        int level = LevelingService.get(player).level();
        StoryAct next = StoryRegistry.nextEligibleAct(rank, level, state.completedActs(), state.flags());
        if (next != null) {
            startActInternal(player, state, next, next.firstStep(), true);
        } else {
            sync(player);
        }
    }

    /** Starts {@code actId} at its first step (used by commands and future story triggers). */
    public static boolean startAct(ServerPlayer player, String actId) {
        StoryAct act = StoryRegistry.act(actId);
        if (act == null || act.firstStep() == null) return false;
        PlayerStory state = PlayerStory.get(player);
        startActInternal(player, state, act, act.firstStep(), true);
        return true;
    }

    /** Jumps directly to {@code stepId} in the current act, or finds it in any loaded act. */
    public static boolean jumpToStep(ServerPlayer player, String stepId) {
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(stepId);
        if (act == null || step == null) {
            StoryRegistry.ActStep found = StoryRegistry.findStepAnywhere(stepId);
            if (found == null) return false;
            act = found.act();
            step = found.step();
        }
        startActInternal(player, state, act, step, true);
        return true;
    }

    public static void reset(ServerPlayer player) {
        StoryVoiceQueue.clear(player.getUUID());
        PlayerStory state = PlayerStory.get(player);
        state.resetAll();
        PlayerStory.saveTo(player, state);
        sync(player);
    }

    private static void startActInternal(ServerPlayer player, PlayerStory state,
                                         StoryAct act, StoryStep step, boolean announce) {
        if (step == null) return;
        state.setActive(act.id(), step.id());
        PlayerStory.saveTo(player, state);

        // Queue System voice lines (except TALK_TO steps that have dedicated dialogueLines only,
        // still play systemLines if the step defines them).
        if (announce && isEnabled(player) && !step.systemLines().isEmpty()) {
            StoryVoiceQueue.enqueueLines(player, step.systemLines(), step.weaverVoice());
        }

        // Immediately evaluate start condition (e.g. REACH_LEVEL, HAVE_FLAG, already-met bounty/gate).
        if (isEnabled(player)) {
            if ("act3_rise".equals(act.id()) && "the_recruiter".equals(step.id())) {
                Act3RedGateController.ensureVeskRecruiter(player);
            }
            syncDerivedFlags(player, state);
            StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
            if (handler != null) {
                StoryObjectiveHandler.Result res = handler.onStepStart(player, act, step, state);
                if (res != StoryObjectiveHandler.Result.UNCHANGED) {
                    applyHandlerResult(player, act, step, state, res);
                    return;
                }
            }
        }
        sync(player);
    }

    // ---- Objective Event Hooks ----

    public static void completeTalkTo(ServerPlayer player, String speakerStoryId) {
        if (!isEnabled(player) || speakerStoryId == null || speakerStoryId.isEmpty()) return;
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        if (!TalkToObjectiveHandler.ID.equalsIgnoreCase(step.objectiveType())) return;
        if (!speakerStoryId.equals(step.target())) return;
        state.setProgress(step.count());
        completeActiveStep(player, act, step, state);
    }

    public static void onKill(ServerPlayer player, EntityType<?> killedType) {
        if (!isEnabled(player)) return;
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onKill(player, act, step, state, killedType));
    }

    public static void onGateClear(ServerPlayer player, GateRank rank) {
        if (rank == null) return;
        // Record first_gate_cleared regardless of active step so Act I recognizes prior clears.
        PlayerStory state = PlayerStory.get(player);
        if (state.setFlag("first_gate_cleared", true)) {
            PlayerStory.saveTo(player, state);
        }
        if (!isEnabled(player)) return;
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onGateClear(player, act, step, state, rank));
    }

    public static void onBountyComplete(ServerPlayer player, HunterRank bountyRank) {
        if (bountyRank == null) bountyRank = HunterRank.E;
        CompleteBountyObjectiveHandler.recordClaimedBounty(player, bountyRank);
        if (!isEnabled(player)) return;
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onBountyComplete(player, act, step, state, bountyRank));
    }

    public static void onEnterGate(ServerPlayer player, com.projectzero.gates.DungeonSavedData.DungeonRecord rec) {
        if (!isEnabled(player) || rec == null) return;
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onEnterGate(player, act, step, state, rec));
    }

    /** Called when a player enters a Red Gate World (handles {@code story_red_gate_act3} in Act III Part 2). */
    public static void onEnterRedGate(ServerPlayer player, com.projectzero.gates.red.RedGateSavedData.RedGateRecord rec) {
        if (!isEnabled(player) || rec == null) return;
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        if (com.projectzero.story.objective.EnterGateObjectiveHandler.ID.equalsIgnoreCase(step.objectiveType())
                && Act3RedGateController.STORY_RED_GATE_ID.equalsIgnoreCase(step.target())
                && Act3RedGateController.STORY_RED_GATE_ID.equals(rec.storyId)) {
            state.setFlag("act3_red_gate_entered", true);
            state.setProgress(step.count());
            completeActiveStep(player, act, step, state);
        }
    }

    public static void onEnterHidden(ServerPlayer player,
                                     com.projectzero.gates.hidden.HiddenDungeonSavedData.HiddenSection section) {
        if (!isEnabled(player) || section == null) return;
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onEnterHidden(player, act, step, state, section));
    }

    public static void onHiddenTrialResult(ServerPlayer player,
                                           com.projectzero.gates.hidden.HiddenDungeonSavedData.HiddenSection section,
                                           String outcome) {
        if (!isEnabled(player) || outcome == null) return;
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onHiddenTrialResult(player, act, step, state, section, outcome));
    }

    /** Called when a player enters a floor of a floor tower (e.g. Thornkeep floor 5 Briarhold intro). */
    public static void onEnterTowerFloor(ServerPlayer player, String towerId, int floorNumber) {
        if (!isEnabled(player) || towerId == null) return;
        if ("thornkeep".equals(towerId) && floorNumber == 5) {
            PlayerStory state = PlayerStory.get(player);
            if (!state.hasFlag("thornkeep_entered_floor5")) {
                state.setFlag("thornkeep_entered_floor5", true);
                PlayerStory.saveTo(player, state);
                StoryVoiceQueue.enqueueLines(player, List.of(
                        "story.projectzero.step.the_heart.enter1",
                        "story.projectzero.step.the_heart.enter2"
                ), false);
            }
        }
    }

    /** Called when a player participates in clearing a floor of a floor tower (§21c, Act III). */
    public static void onTowerFloorCleared(ServerPlayer player, String towerId, int floorNumber, boolean firstForPlayer) {
        if (towerId == null) return;
        PlayerStory state = PlayerStory.get(player);
        String flag = towerId + "_floor_" + floorNumber;
        if (state.setFlag(flag, true)) {
            PlayerStory.saveTo(player, state);
        }
        if ("thornkeep".equals(towerId) && floorNumber >= 1 && floorNumber <= 4 && firstForPlayer && isEnabled(player)) {
            StoryVoiceQueue.enqueueLines(player, List.of("story.projectzero.step.the_climb.floor_" + floorNumber), false);
        }
        if (!isEnabled(player)) return;
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onTowerFloorCleared(player, act, step, state, towerId, floorNumber));
    }

    public static void onLevelUp(ServerPlayer player, int newLevel) {
        if (!isEnabled(player)) return;
        PlayerStory state = PlayerStory.get(player);
        if (!state.hasActiveStep()) {
            ensureActiveAct(player);
            return;
        }
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.onLevelUp(player, act, step, state, newLevel));
    }

    public static void tickPassive(ServerPlayer player) {
        if (!isEnabled(player)) return;
        PlayerStory state = PlayerStory.get(player);
        if (!state.hasActiveStep()) {
            // Seamless resume for players who paused at the end of Act III part 1 (first_drill) before part 2 landed.
        if (state.hasFlag("act3_rise_paused") && !state.hasFlag("ashen_hand_exposed")) {
            StoryAct act3 = StoryRegistry.act("act3_rise");
            StoryStep recruiter = act3 != null ? act3.stepById("the_recruiter") : null;
            if (act3 != null && recruiter != null && !state.isStepCompleted("act3_rise", "the_report")) {
                state.setFlag("act3_rise_paused", false);
                startActInternal(player, state, act3, recruiter, true);
                return;
            }
        }

        HunterRank rank = AssociationService.rank(player);
            int level = LevelingService.get(player).level();
            StoryAct eligible = StoryRegistry.nextEligibleAct(rank, level, state.completedActs(), state.flags());
            if (eligible != null) {
                startActInternal(player, state, eligible, eligible.firstStep(), true);
            }
            return;
        }
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());
        if (act == null || step == null) return;
        StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
        if (handler == null) return;
        applyHandlerResult(player, act, step, state, handler.checkPassive(player, act, step, state));
    }

    private static void applyHandlerResult(ServerPlayer player, StoryAct act, StoryStep step,
                                           PlayerStory state, StoryObjectiveHandler.Result result) {
        if (result == StoryObjectiveHandler.Result.UNCHANGED) return;
        if (result == StoryObjectiveHandler.Result.COMPLETED) {
            completeActiveStep(player, act, step, state);
        } else {
            PlayerStory.saveTo(player, state);
            sync(player);
        }
    }

    private static void completeActiveStep(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        state.markStepCompleted(act.id(), step.id());
        // Apply reward flags before saving so subsequent HAVE_FLAG checks see them immediately.
        for (String flag : step.rewards().setFlags()) {
            state.setFlag(flag, true);
        }
        PlayerStory.saveTo(player, state);
        grantRewards(player, step.rewards());

        if (isEnabled(player) && !step.completionLines().isEmpty()) {
            StoryVoiceQueue.enqueueLines(player, step.completionLines(), step.weaverVoice());
        }

        // Act II step-completion side effects (spawning Corwin's party in lounge, and aftermath shed messenger).
        if ("act2_hidden_test".equals(act.id())) {
            if ("party".equals(step.id())) {
                Act2KneelingCourtController.spawnPartyInLounge(player);
            } else if ("aftermath".equals(step.id())) {
                Act2KneelingCourtController.spawnAftermathMessenger(player);
            }
        }
        // Act III Part 2 side effects (Corwin's camp reveal & Ashen Hand Hostile + rogue bounty unlock).
        if ("act3_rise".equals(act.id())) {
            if ("the_wardens".equals(step.id())) {
                Act3RedGateController.onReachedWardensCamp(player);
            } else if ("the_report".equals(step.id())) {
                Act3RedGateController.onAshenHandExposed(player);
            }
        }

        StoryStep nextStep = act.nextStepAfter(step.id());
        if (nextStep != null) {
            startActInternal(player, state, act, nextStep, true);
            return;
        }

        // Act finished (or paused at end of an open-ended in-progress act like Act III Part 2).
        if (act.openEnded()) {
            // TODO(act3-next): continue Act III (job trial) after the_report when that chapter lands.
            state.setFlag(act.id() + "_paused", true);
            state.clearActive();
            PlayerStory.saveTo(player, state);
            sync(player);
            return;
        }
        state.markActCompleted(act.id());
        for (String flag : act.rewards().setFlags()) {
            state.setFlag(flag, true);
        }
        state.clearActive();
        PlayerStory.saveTo(player, state);
        grantRewards(player, act.rewards());
        if ("act2_hidden_test".equals(act.id()) && state.hasFlag("court_judged")) {
            TitleService.unlockDirect(player, com.projectzero.ProjectZero.id("court_survivor"));
        }

        if (!act.completionLines().isEmpty()) {
            StoryVoiceQueue.enqueueLines(player, act.completionLines(), step.weaverVoice());
        } else {
            StoryVoiceQueue.enqueueLine(
                    player,
                    Component.translatable("story.projectzero.act_complete", Component.translatable(act.titleKey())),
                    step.weaverVoice(),
                    StoryRules.ACT_COMPLETE_NOTICE_DELAY_TICKS
            );
        }

        // Automatically advance to the next eligible act if one exists.
        // Seamless resume for players who paused at the end of Act III part 1 (first_drill) before part 2 landed.
        if (state.hasFlag("act3_rise_paused") && !state.hasFlag("ashen_hand_exposed")) {
            StoryAct act3 = StoryRegistry.act("act3_rise");
            StoryStep recruiter = act3 != null ? act3.stepById("the_recruiter") : null;
            if (act3 != null && recruiter != null && !state.isStepCompleted("act3_rise", "the_report")) {
                state.setFlag("act3_rise_paused", false);
                startActInternal(player, state, act3, recruiter, true);
                return;
            }
        }

        HunterRank rank = AssociationService.rank(player);
        int level = LevelingService.get(player).level();
        StoryAct nextAct = StoryRegistry.nextEligibleAct(rank, level, state.completedActs(), state.flags());
        if (nextAct != null) {
            startActInternal(player, state, nextAct, nextAct.firstStep(), true);
        } else {
            sync(player);
        }
    }

    private static void grantRewards(ServerPlayer player, StoryReward reward) {
        if (reward == null || reward.isEmpty()) return;
        if (reward.marks() > 0L) {
            WalletService.pay(player, reward.marks());
        }
        if (reward.xp() > 0) {
            LevelingService.grantXp(player, reward.xp());
        }
        for (StoryReward.ItemReward itemReward : reward.items()) {
            Item item = ForgeRegistries.ITEMS.getValue(itemReward.itemId());
            if (item != null) {
                ItemStack stack = new ItemStack(item, itemReward.count());
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        }
        if (reward.titleId() != null) {
            TitleService.unlockDirect(player, reward.titleId());
        }
        for (var entry : reward.standing().entrySet()) {
            if (entry.getValue() != 0) {
                com.projectzero.standing.StandingService.addStanding(player, entry.getKey(), entry.getValue());
            }
        }
    }

    // ---- Sync to client ----

    public static void sync(ServerPlayer player) {
        boolean enabled = isEnabled(player);
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = enabled ? StoryRegistry.act(state.currentAct()) : null;
        StoryStep step = act == null ? null : act.stepById(state.currentStep());

        String actId = act != null ? act.id() : "";
        String actTitleKey = act != null ? act.titleKey() : "";
        int actOrder = act != null ? act.order() : 0;
        boolean testAct = act != null && act.testAct();

        String stepId = step != null ? step.id() : "";
        String stepTitleKey = step != null ? step.titleKey() : "";
        boolean weaver = step != null && step.weaverVoice();
        int progress = step != null ? state.progress() : 0;
        int count = step != null ? step.count() : 0;

        Component objectiveLine = Component.empty();
        BlockPos marker = null;
        if (act != null && step != null) {
            StoryObjectiveHandler handler = StoryObjectiveRegistry.get(step.objectiveType());
            objectiveLine = handler != null
                    ? handler.formatObjective(step, progress)
                    : Component.translatable(step.titleKey());
            if (handler != null) {
                marker = handler.findMarker(player, act, step);
            }
        }

        List<SyncStoryPacket.StepEntry> entries = new ArrayList<>();
        if (act != null) {
            for (StoryStep s : act.steps()) {
                boolean done = state.isStepCompleted(act.id(), s.id());
                boolean current = s.id().equals(stepId);
                entries.add(new SyncStoryPacket.StepEntry(s.id(), s.titleKey(), done, current));
            }
        }

        List<String> completedActTitleKeys = new ArrayList<>();
        for (String completedId : state.completedActs()) {
            StoryAct doneAct = StoryRegistry.act(completedId);
            completedActTitleKeys.add(doneAct != null ? doneAct.titleKey() : completedId);
        }

        ModNetwork.sendToPlayer(player, new SyncStoryPacket(
                enabled,
                actId,
                actTitleKey,
                actOrder,
                testAct,
                stepId,
                stepTitleKey,
                objectiveLine,
                marker,
                progress,
                count,
                weaver,
                entries,
                completedActTitleKeys,
                List.copyOf(state.flags())
        ));
    }
}
