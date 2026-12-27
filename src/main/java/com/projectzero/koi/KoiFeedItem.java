package com.projectzero.koi;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A handful of pellets, thrown onto the water you look at. */
public class KoiFeedItem extends Item {
    public KoiFeedItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(KoiRules.THROW_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) return InteractionResultHolder.pass(held);
        if (!level.isClientSide) {
            Vec3 from = eye.add(player.getLookAngle().scale(0.5)).add(0, -0.25, 0), to = hit.getLocation();
            for (int i = 0; i < KoiRules.PELLETS; i++) {
                ItemEntity pellet = new ItemEntity(level, from.x, from.y, from.z, new ItemStack(KoiContent.KOI_PELLET.get()));
                // Lands after about ten ticks; an item falls 0.04 a tick faster each tick.
                Vec3 v = to.add((level.random.nextDouble() - 0.5) * 1.3, 0, (level.random.nextDouble() - 0.5) * 1.3).subtract(from).scale(0.105);
                pellet.setDeltaMovement(v.x, v.y + 0.2, v.z);
                pellet.setNeverPickUp();
                pellet.lifespan = KoiRules.PELLET_LIFE;
                level.addFreshEntity(pellet);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROP_PLANTED, SoundSource.PLAYERS, 0.6F, 1.5F);
            held.consume(1, player);
            player.getCooldowns().addCooldown(this, 8);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.projectzero.koi_feed.tip").withStyle(ChatFormatting.GRAY));
    }
}
