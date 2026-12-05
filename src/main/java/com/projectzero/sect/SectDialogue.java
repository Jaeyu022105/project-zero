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
 * Stage 1 wires greetings, multi-line lore, and the Herbalist's pill shop; Stages 2-4 hook in
 * ranks, chores, trials, and technique lessons cleanly.
 */
public final class SectDialogue {
    private SectDialogue() {}

    public static DialogueView open(SectMemberEntity npc, ServerPlayer player) {
        SectRole role = npc.role();
        Component name = Component.translatable(role.titleKey());
        Component subtitle = Component.translatable("sect.projectzero.name");
        Component greeting = Component.translatable("dialogue.projectzero.sect." + role.id() + ".greet");

        List<DialogueOption> options = new ArrayList<>();
        if (role == SectRole.HERBALIST) {
            options.add(new DialogueOption("open_shop",
                    Component.translatable("dialogue.projectzero.sect.opt.herbs"), OptionKind.TRADE));
        }
        options.add(new DialogueOption("lore_1",
                Component.translatable("dialogue.projectzero.sect.opt.lore_sect"), OptionKind.TALK));
        options.add(new DialogueOption("lore_2",
                Component.translatable("dialogue.projectzero.sect.opt.lore_ape"), OptionKind.TALK));
        options.add(new DialogueOption("close",
                Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE));

        return new DialogueView(npc.getId(), name, subtitle, greeting, List.copyOf(options));
    }

    public static @Nullable DialogueView choose(SectMemberEntity npc, ServerPlayer player, String optionId) {
        if ("close".equals(optionId)) {
            return null;
        }
        if ("back".equals(optionId)) {
            return open(npc, player);
        }
        SectRole role = npc.role();
        if ("open_shop".equals(optionId) && role == SectRole.HERBALIST) {
            openHerbalistShop(npc, player);
            return null;
        }
        Component name = Component.translatable(role.titleKey());
        Component subtitle = Component.translatable("sect.projectzero.name");
        if ("lore_1".equals(optionId)) {
            return new DialogueView(npc.getId(), name, subtitle,
                    Component.translatable("dialogue.projectzero.sect." + role.id() + ".lore_1"),
                    List.of(new DialogueOption("back", Component.translatable("dialogue.projectzero.sect.opt.back"), OptionKind.TALK),
                            new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
        }
        if ("lore_2".equals(optionId)) {
            return new DialogueView(npc.getId(), name, subtitle,
                    Component.translatable("dialogue.projectzero.sect." + role.id() + ".lore_2"),
                    List.of(new DialogueOption("back", Component.translatable("dialogue.projectzero.sect.opt.back"), OptionKind.TALK),
                            new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
        }
        return open(npc, player);
    }

    public static void openHerbalistShop(SectMemberEntity npc, ServerPlayer player) {
        List<ShopOffer> offers = SectShop.offers();
        int[] stock = ShopStockData.remaining(player, SectShop.SECT_HERBS, offers);
        ModNetwork.sendToPlayer(player, new OpenTradePacket(npc.getId(), SectShop.SECT_HERBS, offers, stock));
    }
}
