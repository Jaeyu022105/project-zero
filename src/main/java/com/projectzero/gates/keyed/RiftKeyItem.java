package com.projectzero.gates.keyed;

import com.projectzero.gates.GateRank;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** Held out and turned for a moment, it opens a gate of its rank that only its owner and those beside them can enter. */
public class RiftKeyItem extends Item {
    private static final int TURN_TICKS = 24;
    public final GateRank rank;

    public RiftKeyItem(GateRank rank, Properties properties) {
        super(properties);
        this.rank = rank;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp && KeyGateService.refusal(sp, rank) != null) {
            sp.displayClientMessage(KeyGateService.refusal(sp, rank), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) { return TURN_TICKS; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BRUSH; }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (user instanceof ServerPlayer sp) KeyGateService.turning(sp, rank, TURN_TICKS - left);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer sp && KeyGateService.open(sp, rank)) stack.consume(1, sp);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.projectzero.rift_key.tip1", rank.name()).withStyle(rank.chatColor()));
        lines.add(Component.translatable("item.projectzero.rift_key.tip2").withStyle(ChatFormatting.GRAY));
    }
}
