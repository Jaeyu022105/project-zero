package com.projectzero.hired;

import com.projectzero.gates.GateRank;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueRules;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Hunters in the Association's lounge also take work: puts the offer into what they say. */
public final class HireDialogue {
    private HireDialogue() {}

    private static final String ID = "__pz_hire:";

    public static boolean isHireOption(String option) { return option.startsWith(ID); }

    public static DialogueView onOpen(ServerPlayer p, DialogueSpeaker speaker, DialogueView view) {
        if (!"association_lounge_hunter".equals(speaker.storyId()) || view.options().size() >= DialogueRules.MAX_OPTIONS) return view;
        List<DialogueOption> options = new ArrayList<>(view.options());
        int at = options.isEmpty() || options.get(options.size() - 1).kind() != OptionKind.LEAVE ? options.size() : options.size() - 1;
        options.add(at, option("ask", OptionKind.ACTION));
        return new DialogueView(view.entityId(), view.speakerName(), view.speakerTitle(), view.line(), options, view.mood());
    }

    private static DialogueOption option(String id, OptionKind kind, Object... args) {
        return new DialogueOption(ID + id, Component.translatable("hired.projectzero.offer." + id, args), kind);
    }

    public static @Nullable DialogueView choose(ServerPlayer p, Entity entity, DialogueSpeaker speaker, String option) {
        DialogueView base = speaker.open(p);
        if (base == null) return null;
        String id = option.substring(ID.length());
        GateRank own = HiredTeams.own(p), above = own.next();
        var bye = new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE);
        String line = "ask";
        List<DialogueOption> options = new ArrayList<>();
        if (id.equals("ask") && HiredTeams.team(p) != null) line = "have";
        else if (id.equals("ask")) {
            options.add(option("pair", OptionKind.TRADE, own.name(), HireRules.fee(own, 2)));
            options.add(option("team", OptionKind.TRADE, own.name(), HireRules.fee(own, 4)));
            if (above != own) options.add(option("above", OptionKind.TRADE, above.name(), HireRules.fee(above, 4)));
        } else line = HiredTeams.hire(p, id.equals("above") ? above : own, id.equals("pair") ? 2 : 4, false, null) ? "deal" : "poor";
        options.add(bye);
        return new DialogueView(entity.getId(), base.speakerName(), base.speakerTitle(), Component.translatable("hired.projectzero.offer.line." + line), options, base.mood());
    }
}
