package com.projectzero.npc.dialogue;

import net.minecraft.network.chat.Component;

import java.util.List;

/** Server-built snapshot of what an NPC is saying, their optional emotional mood, and valid replies. */
public record DialogueView(
        int entityId,
        Component speakerName,
        Component speakerTitle,
        Component line,
        List<DialogueOption> options,
        DialogueMood mood
) {
    public DialogueView(int entityId, Component speakerName, Component speakerTitle,
                        Component line, List<DialogueOption> options) {
        this(entityId, speakerName, speakerTitle, line, options, DialogueMood.NEUTRAL);
    }

    public DialogueView {
        options = options.size() > DialogueRules.MAX_OPTIONS
                ? List.copyOf(options.subList(0, DialogueRules.MAX_OPTIONS))
                : List.copyOf(options);
        mood = mood != null ? mood : DialogueMood.NEUTRAL;
    }
}
