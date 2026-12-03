package com.projectzero.npc.dialogue;

import net.minecraft.network.chat.Component;

import java.util.List;

/** Server-built snapshot of what an NPC is saying and which replies are valid right now. */
public record DialogueView(
        int entityId,
        Component speakerName,
        Component speakerTitle,
        Component line,
        List<DialogueOption> options
) {
    public DialogueView {
        options = options.size() > DialogueRules.MAX_OPTIONS
                ? List.copyOf(options.subList(0, DialogueRules.MAX_OPTIONS))
                : List.copyOf(options);
    }
}
