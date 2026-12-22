package com.projectzero.myth.item;

import com.projectzero.myth.MythRules;
import com.projectzero.myth.mobs.AbstractStiffwalkerEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Paper seal crafted from paper, ink sac, and amethyst shard (§33e).
 * Using it on a Stiffwalker freezes it for 10 seconds (or until hit).
 *
 * TODO(claude-art): draw a dedicated 16x16 Binding Talisman icon; currently uses vanilla paper model parent.
 */
public class BindingTalismanItem extends Item {
    public BindingTalismanItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof AbstractStiffwalkerEntity walker)) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        walker.freezeFromTalisman(MythRules.TALISMAN_FREEZE_TICKS);
        player.level().playSound(null, walker.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, 0.9F, 1.4F);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.projectzero.binding_talisman.tip").withStyle(ChatFormatting.GRAY));
    }
}
