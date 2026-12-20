package com.projectzero.wave.summon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * Inkling (Off-Scale, shows as F?). Form 1 is a weak ink blot. Form 2 (Inkshade) strikes whatever its owner
 * strikes for 40% of its own attack. Form 3 (Brushwyrm) writes a binding seal under foes every 8 s.
 */
public class InklingEntity extends AbstractSummon {
    private int lastOwnerHit = -1;
    private int sealCd = 60;

    public InklingEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return summonAttributes(0.32);
    }

    @Override
    public SummonSpecies species() {
        return SummonSpecies.INKLING;
    }

    @Override
    public String waveAttackStyle() {
        return waveForm() >= 3 ? "snap" : "pounce";
    }

    @Override
    protected void summonTick(ServerPlayer owner, int form) {
        ServerLevel sl = (ServerLevel) level();
        if (form >= 2) {
            int stamp = owner.getLastHurtMobTimestamp();
            LivingEntity hit = owner.getLastHurtMob();
            if (stamp != lastOwnerHit && hit != null && hit.isAlive() && hit != this && hit.distanceToSqr(this) < 20 * 20) {
                if (lastOwnerHit != -1) {
                    float dmg = (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.4F;
                    hit.invulnerableTime = 0;
                    SummonFx.hit(this, hit, dmg);
                    SummonFx.line(sl, ParticleTypes.SQUID_INK, position().add(0, 0.6, 0), hit.position().add(0, hit.getBbHeight() * 0.5, 0), 0.4);
                    playAction(ACT_STRIKE, 8);
                }
            }
            lastOwnerHit = stamp;
        }
        if (form >= 3 && --sealCd <= 0) {
            LivingEntity foe = ownerFoe(owner, 12);
            if (foe != null) {
                sealCd = 160;
                playAction(ACT_SPECIAL, 20);
                SummonFx.ring(sl, ParticleTypes.SQUID_INK, foe.position(), 3.0, 28);
                SummonFx.ring(sl, ParticleTypes.ENCHANT, foe.position(), 2.0, 16);
                for (LivingEntity e : SummonFx.foes(this, foe.position(), 3.0)) {
                    SummonFx.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 3);
                    SummonFx.effect(e, MobEffects.WEAKNESS, 60, 0);
                    SummonFx.hit(this, e, 4.0F);
                }
                playSound(net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F, 0.6F);
            } else {
                sealCd = 20;
            }
        }
    }
}
