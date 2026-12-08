package com.projectzero.magic.legendary;

import com.projectzero.magic.DreadSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

/**
 * Pactbreaker (our own legendary design): a crooked dagger that cuts bonds. A hit strips every helpful
 * effect from the target and drops a player's spell ward; a tamed beast that is not yours forgets its
 * owner.
 */
public class PactbreakerItem extends SwordItem {
    public PactbreakerItem() {
        super(Tiers.NETHERITE, new Properties().fireResistant().rarity(Rarity.EPIC)
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 1, -1.6F)));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer p) {
            boolean broke = false;
            List<MobEffectInstance> good = new ArrayList<>();
            for (MobEffectInstance i : target.getActiveEffects()) {
                if (i.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) good.add(i);
            }
            for (MobEffectInstance i : good) {
                target.removeEffect(i.getEffect());
                broke = true;
            }
            if (target instanceof ServerPlayer other) {
                com.projectzero.magic.WardService.clear(other);
                broke = true;
            }
            if (target instanceof TamableAnimal pet && pet.isTame() && !p.getUUID().equals(pet.getOwnerUUID())) {
                pet.setTame(false, true);
                pet.setOwnerUUID(null);
                broke = true;
            }
            if (broke) {
                ServerLevel level = p.serverLevel();
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(0.6), target.getZ(), 20, 0.3, 0.4, 0.3, 0.2);
                DreadSounds.spell(level, target.getX(), target.getY(), target.getZ(), SoundEvents.CHAIN_BREAK, 1.2F, 0.8F);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.pactbreaker.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
