package com.projectzero.association.board;

import com.projectzero.association.HunterRank;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.client.ClientAssociationCache;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Paper notice pulled from a {@link BountyBoardBlock}. Unstamped slips are not active quests yet;
 * bringing one to an Association Quest Clerk stamps it and starts the quest (DESIGN-DOCUMENT.md §16c).
 * Art: tools/textures/association_board.py (plain and stamped slips).
 */
public class BountySlipItem extends Item {
    public BountySlipItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(String questId) {
        ItemStack stack = new ItemStack(ModItems.BOUNTY_SLIP.get());
        stack.set(ModDataComponents.BOUNTY_QUEST.get(), questId);
        stack.set(ModDataComponents.BOUNTY_STAMPED.get(), false);
        return stack;
    }

    public static void stamp(ItemStack stack, ServerPlayer owner) {
        stack.set(ModDataComponents.BOUNTY_STAMPED.get(), true);
        stack.set(ModDataComponents.BOUNTY_OWNER.get(), owner.getUUID().toString());
        stack.set(ModDataComponents.BOUNTY_OWNER_NAME.get(), owner.getGameProfile().getName());
    }

    public static boolean isStamped(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.BOUNTY_STAMPED.get()));
    }

    public static @Nullable String questId(ItemStack stack) {
        return stack.get(ModDataComponents.BOUNTY_QUEST.get());
    }

    public static @Nullable String ownerUuid(ItemStack stack) {
        return stack.get(ModDataComponents.BOUNTY_OWNER.get());
    }

    public static @Nullable String ownerName(ItemStack stack) {
        return stack.get(ModDataComponents.BOUNTY_OWNER_NAME.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = questId(stack);
        QuestTemplate q = id == null ? null : QuestService.byId(id);
        if (q == null) {
            tooltip.add(Component.literal("Blank bounty slip").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.literal(BountyRules.formatSummary(q)).withStyle(ChatFormatting.WHITE));

        HunterRank holderRank = HunterRank.E;
        try {
            holderRank = HunterRank.valueOf(ClientAssociationCache.rank());
        } catch (IllegalArgumentException ignored) {}
        boolean tooHigh = q.minimumRank().ordinal() > holderRank.ordinal();
        tooltip.add(Component.literal("Minimum Rank: " + q.minimumRank().name())
                .withStyle(tooHigh ? ChatFormatting.RED : ChatFormatting.GRAY));
        tooltip.add(Component.literal("Reward: " + q.rewardMarks() + " Marks · " + q.rewardXp() + " XP")
                .withStyle(ChatFormatting.GOLD));

        if (isStamped(stack)) {
            String ownerName = stack.get(ModDataComponents.BOUNTY_OWNER_NAME.get());
            tooltip.add(Component.literal("Stamped by the Association · " + (ownerName != null ? ownerName : "Unknown"))
                    .withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.literal("Unstamped: take this to the quest clerk")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
