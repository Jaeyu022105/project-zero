package com.projectzero.sect;

import com.projectzero.association.shop.ShopOffer;
import com.projectzero.association.shop.ShopStockData;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTradePacket;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-driven dialogue trees for all Hanging Mist Sect roles using {@code npc/dialogue/*}.
 * Handles cold-shoulder affinity lockouts, Gatekeeper Visitor greeting, daily chores, lore,
 * Herbalist pill shop, and hooks for trials (Stage 3) and technique lessons (Stage 4).
 */
public final class SectDialogue {
    private SectDialogue() {}

    /** Optional Stage 3/4 extension hooks so each stage stays modular. */
    public interface OptionContributor {
        void addOptions(SectMemberEntity npc, ServerPlayer player, List<DialogueOption> options);
        @Nullable DialogueView handle(SectMemberEntity npc, ServerPlayer player, String optionId);
    }

    public static OptionContributor trialContributor = new OptionContributor() {
        @Override public void addOptions(SectMemberEntity npc, ServerPlayer player, List<DialogueOption> options) {}
        @Override public @Nullable DialogueView handle(SectMemberEntity npc, ServerPlayer player, String optionId) { return null; }
    };

    public static OptionContributor lessonContributor = new OptionContributor() {
        @Override public void addOptions(SectMemberEntity npc, ServerPlayer player, List<DialogueOption> options) {}
        @Override public @Nullable DialogueView handle(SectMemberEntity npc, ServerPlayer player, String optionId) { return null; }
    };

    public static DialogueView open(SectMemberEntity npc, ServerPlayer player) {
        SectRole role = npc.role();
        Component name = Component.translatable(role.titleKey());

        if (SectService.isColdShouldered(player)) {
            return new DialogueView(npc.getId(), name, Component.translatable("sect.projectzero.name"),
                    Component.translatable("dialogue.projectzero.sect.cold_refusal"),
                    List.of(new DialogueOption("close",
                            Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
        }

        if (role == SectRole.GATEKEEPER) {
            SectService.ensureVisitor(player);
        }

        SectRank rank = SectService.get(player).rank();
        int standing = SectService.standing(player);
        Component subtitle = Component.translatable("dialogue.projectzero.sect.subtitle",
                Component.translatable(rank.displayKey()), standing);
        Component greeting = greetingFor(role, rank);

        List<DialogueOption> options = new ArrayList<>();
        if (role == SectRole.HERBALIST) {
            options.add(new DialogueOption("open_shop",
                    Component.translatable("dialogue.projectzero.sect.opt.herbs"), OptionKind.TRADE));
        }
        if (role == SectRole.OUTER_DISCIPLE && rank.atLeast(SectRank.VISITOR)) {
            if (SectService.canDoChoreToday(player)) {
                options.add(new DialogueOption("chore_stone",
                        Component.translatable("dialogue.projectzero.sect.opt.chore_stone", SectRules.CHORE_STONE_COUNT),
                        OptionKind.ACTION));
                options.add(new DialogueOption("chore_food",
                        Component.translatable("dialogue.projectzero.sect.opt.chore_food", SectRules.CHORE_FOOD_COUNT),
                        OptionKind.ACTION));
            }
        }
        trialContributor.addOptions(npc, player, options);
        lessonContributor.addOptions(npc, player, options);
        com.projectzero.grandmaster.GrandmasterService.addDialogueOptions(npc, player, options);

        options.add(new DialogueOption("lore_1",
                Component.translatable("dialogue.projectzero.sect.opt.lore_sect"), OptionKind.TALK));
        options.add(new DialogueOption("lore_2",
                Component.translatable("dialogue.projectzero.sect.opt.lore_ape"), OptionKind.TALK));
        options.add(new DialogueOption("close",
                Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE));

        return new DialogueView(npc.getId(), name, subtitle, greeting, List.copyOf(options));
    }

    private static Component greetingFor(SectRole role, SectRank rank) {
        if (rank.atLeast(SectRank.CORE_DISCIPLE)) {
            return Component.translatable("dialogue.projectzero.sect.greet_core",
                    Component.translatable("dialogue.projectzero.sect." + role.id() + ".greet"));
        }
        if (rank.atLeast(SectRank.OUTER_DISCIPLE)) {
            return Component.translatable("dialogue.projectzero.sect.greet_disciple",
                    Component.translatable(rank.displayKey()),
                    Component.translatable("dialogue.projectzero.sect." + role.id() + ".greet"));
        }
        return Component.translatable("dialogue.projectzero.sect." + role.id() + ".greet");
    }

    public static @Nullable DialogueView choose(SectMemberEntity npc, ServerPlayer player, String optionId) {
        if ("close".equals(optionId)) return null;
        if ("back".equals(optionId)) return open(npc, player);
        if (SectService.isColdShouldered(player)) return null;

        SectRole role = npc.role();
        if ("open_shop".equals(optionId) && role == SectRole.HERBALIST) {
            openHerbalistShop(npc, player);
            return null;
        }
        if ("chore_stone".equals(optionId) || "chore_food".equals(optionId)) {
            boolean food = "chore_food".equals(optionId);
            boolean ok = SectService.tryCompleteChore(player, food);
            Component reply = ok
                    ? Component.translatable("dialogue.projectzero.sect.chore_thanks")
                    : Component.translatable("dialogue.projectzero.sect.chore_missing");
            return simpleReply(npc, reply);
        }

        DialogueView trialView = trialContributor.handle(npc, player, optionId);
        if (trialView != null) return trialView;
        if (optionId.startsWith("trial_start_")) return null;

        DialogueView lessonView = lessonContributor.handle(npc, player, optionId);
        if (lessonView != null) return lessonView;

        if (optionId.startsWith("gm_")) {
            return com.projectzero.grandmaster.GrandmasterService.handleDialogueChoice(npc, player, optionId);
        }

        if ("lore_1".equals(optionId)) {
            return simpleReply(npc, Component.translatable("dialogue.projectzero.sect." + role.id() + ".lore_1"));
        }
        if ("lore_2".equals(optionId)) {
            return simpleReply(npc, Component.translatable("dialogue.projectzero.sect." + role.id() + ".lore_2"));
        }
        return open(npc, player);
    }

    public static DialogueView simpleReply(SectMemberEntity npc, Component body) {
        return new DialogueView(npc.getId(),
                Component.translatable(npc.role().titleKey()),
                Component.translatable("sect.projectzero.name"),
                body,
                List.of(new DialogueOption("back", Component.translatable("dialogue.projectzero.sect.opt.back"), OptionKind.TALK),
                        new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
    }

    public static void openHerbalistShop(SectMemberEntity npc, ServerPlayer player) {
        List<ShopOffer> offers = SectShop.offers();
        List<ShopOffer> adjusted = com.projectzero.economy.EconomyRules.adjustShopOffersForNpc(player, npc,
                com.projectzero.standing.StandingService.adjustShopOffers(
                        player, com.projectzero.standing.StandingService.FACTION_HANGING_MIST, offers));
        int[] stock = ShopStockData.remaining(player, SectShop.SECT_HERBS, offers);
        ModNetwork.sendToPlayer(player, new OpenTradePacket(npc.getId(), SectShop.SECT_HERBS, adjusted, stock));
    }
}
