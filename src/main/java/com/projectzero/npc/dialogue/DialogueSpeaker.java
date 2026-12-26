package com.projectzero.npc.dialogue;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Implemented by any entity (or test harness) that can hold a server-driven dialogue with a player. */
public interface DialogueSpeaker {
    /** Returns the initial dialogue view when a player initiates conversation, or null to decline. */
    @Nullable DialogueView open(ServerPlayer player);

    /** Handles a validated option id and returns the next view, or null to close the dialogue. */
    @Nullable DialogueView choose(ServerPlayer player, String optionId);

    /** How far off, in blocks, this speaker can still be talked to. */
    default double talkReach() {
        return DialogueRules.MAX_DISTANCE;
    }

    /** False for one that stays as it stands while it talks. */
    default boolean turnsToSpeaker() {
        return true;
    }

    /**
     * Optional stable story id (e.g. {@code "association_receptionist"}) so main-story
     * {@code TALK_TO} steps can inject a story option into this speaker's dialogue.
     */
    default @Nullable String storyId() {
        return null;
    }

    /**
     * Optional faction id (e.g. {@code "association"}, {@code "hanging_mist"}, {@code "frontier_towns"})
     * matching {@code data/projectzero/factions/*.json} for faction standing (§22i).
     */
    default @Nullable String factionId() {
        return null;
    }
}
