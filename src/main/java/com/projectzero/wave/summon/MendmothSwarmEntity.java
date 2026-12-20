package com.projectzero.wave.summon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Mendmoth Swarm (C), the healer. Patches its owner's wounds. Form 2 (Veil Swarm) lifts one harmful effect at a
 * time; form 3 (Moon Swarm) also gives regeneration to allies around the owner.
 */
public class MendmothSwarmEntity extends FlyingSummon {
    private int healCd = 40, cleanseCd = 100;

    public MendmothSwarmEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return summonAttributes(0.3).add(Attributes.FLYING_SPEED, 0.7);
    }

    @Override
    public SummonSpecies species() {
        return SummonSpecies.MENDMOTH_SWARM;
    }

    @Override
    protected boolean melee() {
        return false;
    }

    @Override
    public String waveAttackStyle() {
        return "sting";
    }

    @Override
    protected void flyerTick(ServerPlayer owner, int form) {
        ServerLevel sl = (ServerLevel) level();
        if (tickCount % 4 == 0) sl.sendParticles(ParticleTypes.WAX_OFF, getX(), getY() + 0.4, getZ(), 1, 0.4, 0.3, 0.4, 0.0);
        if (--healCd <= 0) {
            healCd = form == 1 ? 60 : form == 2 ? 45 : 35;
            if (owner.getHealth() < owner.getMaxHealth()) {
                owner.heal(1.0F + form);
                playAction(ACT_SPECIAL, 14);
                SummonFx.line(sl, ParticleTypes.HEART, position(), owner.position().add(0, 1.2, 0), 1.2);
                playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6F, 1.8F);
            }
        }
        if (form >= 2 && --cleanseCd <= 0) {
            cleanseCd = form >= 3 ? 80 : 140;
            for (MobEffectInstance fx : owner.getActiveEffects()) {
                if (fx.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    owner.removeEffect(fx.getEffect());
                    sl.sendParticles(ParticleTypes.END_ROD, owner.getX(), owner.getY() + 1, owner.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
                    break;
                }
            }
            if (form >= 3) for (LivingEntity e : SummonFx.allies(this, owner.position(), 6)) {
                SummonFx.effect(e, MobEffects.REGENERATION, 60, 0);
            }
        }
    }
}
