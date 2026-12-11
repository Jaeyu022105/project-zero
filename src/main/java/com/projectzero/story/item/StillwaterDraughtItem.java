package com.projectzero.story.item;

import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.story.StoryService;
import com.projectzero.story.npc.MentorEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Stillwater Draught ({@code projectzero:stillwater_draught}, DESIGN-DOCUMENT.md §24b, §24c).
 *
 * <p>A sealed mana-settling flask dropped by Briarhold on Floor 5 of Thornkeep. Can only be used on
 * Ysolde Varn ({@link MentorEntity}), and cannot be dropped while the {@code the_cure} story step is active.
 *
 * <p>TODO(claude-art): draw sealed glass flask texture with still pale-blue liquid.
 */
public class StillwaterDraughtItem extends Item {
    public StillwaterDraughtItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof MentorEntity mentor) {
            if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
                DialogueService.open(mentor, sp);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }
        if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
            // TODO(claude-text): polish refusal line when attempting to use Stillwater Draught on someone other than Ysolde.
            sp.displayClientMessage(Component.translatable("item.projectzero.stillwater_draught.only_ysolde")
                    .withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.FAIL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            // TODO(claude-text): polish refusal line when using Stillwater Draught in air.
            sp.displayClientMessage(Component.translatable("item.projectzero.stillwater_draught.only_ysolde")
                    .withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.projectzero.stillwater_draught.desc").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.projectzero.stillwater_draught.hint").withStyle(ChatFormatting.GRAY));
    }

    /** True if {@code player} is currently on the {@code the_cure} step and must not drop the Draught. */
    public static boolean isDropLocked(ServerPlayer player) {
        var step = StoryService.activeStep(player);
        return step != null && "the_cure".equals(step.id());
    }
}
