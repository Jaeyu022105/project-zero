package com.projectzero.shrine.item;

import com.projectzero.affinity.AilmentService;
import com.projectzero.combat.PoiseService;
import com.projectzero.fx.GroundRipple;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** What the hermits of the Cragperch towers sell. */
public final class HermitGoods {
    private HermitGoods() {}

    /** A ram's horn on a cord. Its note rolls down a mountainside: small monsters lose their footing. */
    public static class CragHorn extends Item {
        public CragHorn() { super(new Properties().durability(40).rarity(Rarity.RARE)); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p && level instanceof ServerLevel sl) {
                sl.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 20F, 0.8F);
                GroundRipple.send(sl, p.position(), 12);
                for (Mob m : sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12, 5, 12), m -> m instanceof Enemy && m.isAlive())) {
                    PoiseService.damagePoise(m, 35, p);
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                }
                stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
                p.getCooldowns().addCooldown(this, 900);
            }
            player.swing(hand);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { out.add(Component.translatable("tooltip.projectzero.crag_horn").withStyle(ChatFormatting.GRAY)); }
    }

    /** Bitter root in a clay flask: takes every ailment and hurtful effect away and mends for a while. */
    public static class CliffrootTonic extends Item {
        public CliffrootTonic() { super(new Properties().stacksTo(8).rarity(Rarity.UNCOMMON)); }

        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 32; }
        @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { return ItemUtils.startUsingInstantly(level, player, hand); }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
            if (!level.isClientSide) {
                AilmentService.clearEntity(e.getUUID());
                List.copyOf(e.getActiveEffects()).stream().filter(i -> !i.getEffect().value().isBeneficial()).forEach(i -> e.removeEffect(i.getEffect()));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
                if (!(e instanceof Player p && p.isCreative())) stack.shrink(1);
            }
            return stack;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { out.add(Component.translatable("tooltip.projectzero.cliffroot_tonic").withStyle(ChatFormatting.GRAY)); }
    }
}
