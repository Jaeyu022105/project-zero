package com.projectzero.npc.dialogue;

import net.minecraft.network.chat.Component;

/** One selectable reply in an NPC dialogue view. */
public record DialogueOption(String id, Component label, OptionKind kind) {
    public enum OptionKind {
        TALK,
        ACTION,
        TRADE,
        LEAVE
    }
}
