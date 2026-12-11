package com.projectzero.story;

import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.story.objective.TalkToObjectiveHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-authoritative bridge between {@link com.projectzero.npc.dialogue.DialogueService} and
 * main-story {@code TALK_TO} steps (DESIGN-DOCUMENT.md §24f).
 *
 * <p>When a player whose current story step is {@code TALK_TO} opens dialogue with a
 * {@link DialogueSpeaker} whose {@link DialogueSpeaker#storyId()} matches {@link StoryStep#target()},
 * a highlighted story option is prepended at the top of the dialogue choices. Clicking it plays the
 * step's lines sequentially through the dialogue box, then advances the step on the server.
 */
public final class StoryDialogueHook {
    private StoryDialogueHook() {}

    public static final String OPTION_PREFIX = "__pz_story:";
    public static final String OPTION_START = OPTION_PREFIX + "0";
    public static final String OPTION_FINISH = OPTION_PREFIX + "finish";

    public static boolean isStoryOption(String optionId) {
        return optionId != null && optionId.startsWith(OPTION_PREFIX);
    }

    /**
     * Prepends a story option at the top of {@code baseView} if {@code player} currently has an
     * active {@code TALK_TO} story step targeting {@code speaker.storyId()}.
     */
    public static DialogueView injectStoryOption(ServerPlayer player, DialogueSpeaker speaker, DialogueView baseView) {
        StoryStep step = matchingTalkStep(player, speaker);
        if (step == null) return baseView;

        Component label = Component.literal("◆ ")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.translatable(step.dialogueOptionKey()).withStyle(ChatFormatting.WHITE));
        List<DialogueOption> combined = new ArrayList<>(baseView.options().size() + 1);
        combined.add(new DialogueOption(OPTION_START, label, OptionKind.ACTION));
        combined.addAll(baseView.options());
        return new DialogueView(
                baseView.entityId(),
                baseView.speakerName(),
                baseView.speakerTitle(),
                baseView.line(),
                combined
        );
    }

    /**
     * Handles a validated {@code __pz_story:*} choice on the server. Re-checks the player's live
     * active step and speaker story id on every step so clients cannot spoof progression.
     */
    public static @Nullable DialogueView handleChoice(ServerPlayer player, Entity entity,
                                                      DialogueSpeaker speaker, String optionId) {
        StoryStep step = matchingTalkStep(player, speaker);
        if (step == null) return speaker.open(player);

        List<String> lines = step.effectiveDialogueLines();
        if (OPTION_FINISH.equals(optionId) || lines.isEmpty()) {
            if (step.requiredItem() != null && step.consumeItem()) {
                if (!consumeRequiredItem(player, step.requiredItem())) {
                    return speaker.open(player);
                }
            }
            StoryService.completeTalkTo(player, speaker.storyId());
            return null;
        }

        int idx;
        try {
            idx = Integer.parseInt(optionId.substring(OPTION_PREFIX.length()));
        } catch (NumberFormatException ignored) {
            return null;
        }
        if (idx < 0 || idx >= lines.size()) {
            StoryService.completeTalkTo(player, speaker.storyId());
            return null;
        }

        DialogueView base = speaker.open(player);
        Component speakerName = base != null ? base.speakerName() : entity.getDisplayName();
        Component speakerTitle = base != null ? base.speakerTitle() : Component.translatable("story.projectzero.header");
        Component line = Component.translatable(lines.get(idx));

        List<DialogueOption> opts = new ArrayList<>(2);
        if (idx + 1 < lines.size()) {
            opts.add(new DialogueOption(
                    OPTION_PREFIX + (idx + 1),
                    Component.translatable("story.projectzero.dialogue.continue"),
                    OptionKind.TALK));
        } else {
            opts.add(new DialogueOption(
                    OPTION_FINISH,
                    Component.translatable("story.projectzero.dialogue.complete"),
                    OptionKind.ACTION));
        }
        return new DialogueView(entity.getId(), speakerName, speakerTitle, line, opts, step.moodAt(idx));
    }

    private static @Nullable StoryStep matchingTalkStep(ServerPlayer player, DialogueSpeaker speaker) {
        if (!StoryService.isEnabled(player)) return null;
        String storyId = speaker.storyId();
        if (storyId == null || storyId.isEmpty()) return null;
        StoryStep step = StoryService.activeStep(player);
        if (step == null) return null;
        if (!TalkToObjectiveHandler.ID.equalsIgnoreCase(step.objectiveType())) return null;
        if (!storyId.equals(step.target())) return null;
        if (step.requiredItem() != null && !hasRequiredItem(player, step.requiredItem())) {
            return null;
        }
        return step;
    }

    private static boolean hasRequiredItem(ServerPlayer player, net.minecraft.resources.ResourceLocation itemId) {
        net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var st = player.getInventory().getItem(i);
            if (!st.isEmpty() && st.is(item)) return true;
        }
        return false;
    }

    private static boolean consumeRequiredItem(ServerPlayer player, net.minecraft.resources.ResourceLocation itemId) {
        net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var st = player.getInventory().getItem(i);
            if (!st.isEmpty() && st.is(item)) {
                st.shrink(1);
                player.inventoryMenu.broadcastChanges();
                return true;
            }
        }
        return false;
    }
}
