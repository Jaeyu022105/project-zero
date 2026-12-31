package com.projectzero.giants;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** The olive stake: held in a fire its point glows for a minute, and a glowing one is what a sleeping Cyclops should fear. */
public class StakeItem extends Item {
    private static final String TAG_LEFT = "pz_glow_until";
    private final boolean glowing;

    public StakeItem(Properties properties, boolean glowing) {
        super(properties);
        this.glowing = glowing;
    }

    private static boolean hot(BlockState s) {
        return s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT) || s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE) || s.is(Blocks.MAGMA_BLOCK);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (glowing || ctx.getPlayer() == null || !hot(level.getBlockState(ctx.getClickedPos())) && !hot(level.getBlockState(ctx.getClickedPos().above()))) return InteractionResult.PASS;
        if (!level.isClientSide) {
            ctx.getPlayer().setItemInHand(ctx.getHand(), new ItemStack(GiantContent.GLOWING_STAKE.get()));
            level.playSound(null, ctx.getClickedPos(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 0.7F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** It cools: after a minute, or at once in water. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!glowing || !(level instanceof ServerLevel) || !(holder instanceof Player p)) return;
        var data = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        long now = level.getGameTime();
        if (!data.contains(TAG_LEFT)) {
            data.putLong(TAG_LEFT, now + GiantRules.GLOW_TICKS);
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
        } else if (now >= data.getLong(TAG_LEFT) || p.isUnderWater()) {
            ItemStack cold = new ItemStack(GiantContent.OLIVE_STAKE.get());
            if (p.getOffhandItem() == stack) p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, cold);
            else if (p.getInventory().getItem(slot) == stack) p.getInventory().setItem(slot, cold);
            level.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.2F);
        }
    }

    @Override public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) { return slotChanged || from.getItem() != to.getItem(); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
