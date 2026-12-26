package com.projectzero.gods;

import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What a sleeping god says to whoever stands before its idol. */
final class GodTalk {
    private GodTalk() {}

    static DialogueView open(GodEntity idol, ServerPlayer player) { return home(idol, player, null); }

    private static DialogueView home(GodEntity idol, ServerPlayer player, @Nullable Component said) {
        God god = idol.god();
        Oath o = Oath.of(player);
        List<DialogueOption> list = new ArrayList<>();
        String line;
        DialogueMood mood = DialogueMood.NEUTRAL;
        if (o.god == god) {
            line = "greet_own";
            list.add(ask("standing", OptionKind.TALK));
            list.add(ask("offer", OptionKind.TRADE));
            list.add(ask("rival", OptionKind.TALK));
            list.add(ask("break", OptionKind.ACTION));
        } else if (o.hatedBy(god)) {
            line = o.defiant ? "greet_defiant" : "greet_wrath";
            mood = DialogueMood.ANGRY;
            if (o.defiant && o.sparks == 0) list.add(ask("kneel", OptionKind.TALK));
            list.add(ask("challenge", OptionKind.ACTION));
        } else {
            line = o.has(god) ? "greet_beaten" : o.god == null ? "greet" : o.god == god.rival() ? "greet_rival" : "greet_other";
            list.add(ask("gift", OptionKind.TALK));
            list.add(ask("price", OptionKind.TALK));
            if (o.god == null && !o.defiant) list.add(ask("swear", OptionKind.ACTION));
            list.add(ask("challenge", OptionKind.ACTION));
            if (!o.defiant) list.add(ask("defy", OptionKind.ACTION));
        }
        list.add(ask("leave", OptionKind.LEAVE));
        return view(idol, said != null ? said : say(god, line), list, mood);
    }

    static @Nullable DialogueView choose(GodEntity idol, ServerPlayer player, String option) {
        God god = idol.god();
        Oath o = Oath.of(player);
        switch (option) {
            case "back" -> { return home(idol, player, null); }
            case "gift", "price" -> { return home(idol, player, say(god, option)); }
            case "standing" -> {
                int next = GodRules.next(o.favour);
                return home(idol, player, next < 0 ? Component.translatable("dialogue.projectzero.gods.standing_top", OathService.rankName(o.rank()), o.favour)
                        : Component.translatable("dialogue.projectzero.gods.standing", OathService.rankName(o.rank()), o.favour, next));
            }
            case "offer" -> {
                Component what = player.getMainHandItem().getHoverName();
                int got = OathService.offer(player);
                return home(idol, player, got > 0 ? Component.translatable("dialogue.projectzero.gods.offered", what, got)
                        : Component.translatable(got < 0 ? "dialogue.projectzero.gods.offer_enough" : player.getMainHandItem().isEmpty() ? "dialogue.projectzero.gods.offer_empty" : "dialogue.projectzero.gods.offer_worthless", what));
            }
            case "rival" -> {
                GodHalls.point(player, god.rival(), true);
                return home(idol, player, say(god, "rival"));
            }
            case "swear" -> {
                OathService.Refusal no = OathService.refusal(player, god);
                if (no != null) return home(idol, player, Component.translatable("dialogue.projectzero.gods.refused." + no.name().toLowerCase(java.util.Locale.ROOT)));
                return sure(idol, say(god, "swear"), "swear_yes");
            }
            case "swear_yes" -> {
                return OathService.swear(player, god) ? home(idol, player, say(god, "accepted")) : home(idol, player, null);
            }
            case "break" -> { return sure(idol, Component.translatable("dialogue.projectzero.gods.break"), "break_yes"); }
            case "challenge" -> { return sure(idol, say(god, "challenge"), "challenge_yes"); }
            case "defy" -> { return sure(idol, Component.translatable("dialogue.projectzero.gods.defy"), "defy_yes"); }
            case "kneel" -> { return home(idol, player, OathService.kneel(player) ? Component.translatable("dialogue.projectzero.gods.kneeled") : null); }
            case "break_yes" -> OathService.breakOath(player, idol);
            case "challenge_yes" -> idol.wake(player);
            case "defy_yes" -> OathService.defy(player, idol);
            default -> { }
        }
        return null;
    }

    private static DialogueView sure(GodEntity idol, Component line, String yes) {
        return view(idol, line, List.of(ask(yes, OptionKind.ACTION), ask("back", OptionKind.TALK)), DialogueMood.NEUTRAL);
    }

    private static DialogueView view(GodEntity idol, Component line, List<DialogueOption> options, DialogueMood mood) {
        return new DialogueView(idol.getId(), idol.god().title(), Component.translatable("gods.projectzero.title." + idol.god().key()), line, options, mood);
    }

    private static Component say(God god, String what) { return Component.translatable("dialogue.projectzero.gods." + god.key() + "." + what); }

    private static DialogueOption ask(String id, OptionKind kind) {
        return new DialogueOption(id, Component.translatable("dialogue.projectzero.gods.option." + id), kind);
    }
}
