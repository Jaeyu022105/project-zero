package com.projectzero.standing;

import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Bridges {@link com.projectzero.npc.dialogue.DialogueService} with faction standing (§22i):
 * marks a faction as met when talking to one of its speakers and injects a gift option whenever
 * the player holds an accepted gift item for that faction.
 */
public final class StandingDialogueHook {
    private StandingDialogueHook() {}

    public static final String GIFT_OPTION_ID = "__pz_standing:gift";

    public static boolean isStandingOption(String optionId) {
        return GIFT_OPTION_ID.equals(optionId);
    }

    public static DialogueView onDialogueOpen(ServerPlayer player, Entity entity, DialogueSpeaker speaker, DialogueView view) {
        FactionDefinition def = resolveFaction(entity, speaker);
        if (def == null) return view;

        StandingService.markMet(player, def.id());

        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || def.giftStanding(held.getItem()) <= 0) {
            return view;
        }
        // Inject a gift option just before the final LEAVE option (if any).
        List<DialogueOption> combined = new ArrayList<>(view.options());
        int insertAt = combined.size();
        if (insertAt > 0 && combined.get(insertAt - 1).kind() == OptionKind.LEAVE) {
            insertAt--;
        }
        combined.add(insertAt, new DialogueOption(
                GIFT_OPTION_ID,
                Component.translatable("dialogue.projectzero.standing.offer_gift", held.getHoverName()),
                OptionKind.ACTION));
        return new DialogueView(view.entityId(), view.speakerName(), view.speakerTitle(), view.line(), List.copyOf(combined));
    }

    public static @Nullable DialogueView handleChoice(ServerPlayer player, Entity entity,
                                                      DialogueSpeaker speaker, String optionId) {
        if (!GIFT_OPTION_ID.equals(optionId)) return null;
        FactionDefinition def = resolveFaction(entity, speaker);
        if (def == null) return speaker.open(player);

        boolean accepted = StandingService.tryGiveGift(player, def.id(), player.getMainHandItem());
        if (accepted) {
            com.projectzero.npc.mind.NpcMind.recordHelped(entity, player, 1.0F);
        }
        Component reply = accepted
                ? Component.translatable("dialogue.projectzero.standing.gift_thanks")
                : Component.translatable("dialogue.projectzero.standing.gift_decline");
        DialogueView base = speaker.open(player);
        Component name = base != null ? base.speakerName() : entity.getDisplayName();
        Component title = base != null ? base.speakerTitle() : def.displayName();
        return new DialogueView(entity.getId(), name, title, reply, List.of(
                new DialogueOption("back", Component.translatable("dialogue.projectzero.sect.opt.back"), OptionKind.TALK),
                new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE)));
    }

    private static @Nullable FactionDefinition resolveFaction(Entity entity, DialogueSpeaker speaker) {
        String sf = speaker.factionId();
        if (sf != null && !sf.isEmpty()) {
            FactionDefinition byId = FactionRegistry.get(sf);
            if (byId != null) return byId;
        }
        return FactionRegistry.factionOf(entity);
    }
}
