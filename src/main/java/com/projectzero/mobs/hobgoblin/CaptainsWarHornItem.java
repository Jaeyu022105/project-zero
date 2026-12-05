package com.projectzero.mobs.hobgoblin;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Usable war horn crafted from the Hobgoblin Captain's Horn part (DESIGN-DOCUMENT.md §22f).
 * Blowing it briefly rallies nearby player summons, tamed allies, and party members.
 *
 * <p>TODO(claude-art): custom 3D horn model & blow pose.
 */
public class CaptainsWarHornItem extends Item {
    public static final int COOLDOWN_TICKS = 400; // 20s
    public static final int BUFF_DURATION_TICKS = 200; // 10s
    public static final double RALLY_RADIUS = 18.0;

    public CaptainsWarHornItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && level instanceof ServerLevel sLevel) {
            sLevel.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(),
                    SoundSource.PLAYERS, 1.3F, 1.05F);
            sLevel.sendParticles(ParticleTypes.NOTE,
                    player.getX(), player.getY() + 1.8, player.getZ(), 14, 1.0, 0.5, 1.0, 0.2);

            AABB box = player.getBoundingBox().inflate(RALLY_RADIUS);
            int buffed = 0;
            for (LivingEntity e : sLevel.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                boolean isAlly = e == player
                        || (e instanceof OwnableEntity own && player.getUUID().equals(own.getOwnerUUID()))
                        || (e instanceof Player other && player.isAlliedTo(other))
                        || e.getPersistentData().hasUUID("pz_owner")
                            && player.getUUID().equals(e.getPersistentData().getUUID("pz_owner"));
                if (!isAlly) continue;

                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, BUFF_DURATION_TICKS, 0));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BUFF_DURATION_TICKS, 0));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, BUFF_DURATION_TICKS, 0));
                sLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 6, 0.35, 0.3, 0.35, 0.02);
                buffed++;
            }
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            if (buffed > 1) {
                player.displayClientMessage(
                        Component.translatable("message.projectzero.captains_horn.rallied", buffed - 1)
                                .withStyle(ChatFormatting.GOLD), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.projectzero.captains_war_horn").withStyle(ChatFormatting.GRAY));
    }
}
