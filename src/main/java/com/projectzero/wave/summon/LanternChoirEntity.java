package com.projectzero.wave.summon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Lantern Choir (B): skull lanterns circling their owner. They fire soul bolts at the owner's foe, faster with
 * each form (3, then 5 lanterns). Form 3 (Requiem Host) also mends its owner slowly.
 */
public class LanternChoirEntity extends FlyingSummon {
    private int boltCd = 20, mendCd = 60;

    public LanternChoirEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return summonAttributes(0.3).add(Attributes.FLYING_SPEED, 0.6);
    }

    @Override
    public SummonSpecies species() {
        return SummonSpecies.LANTERN_CHOIR;
    }

    @Override
    protected boolean melee() {
        return false;
    }

    @Override
    public String waveAttackStyle() {
        return "spit";
    }

    @Override
    protected void flyerTick(ServerPlayer owner, int form) {
        ServerLevel sl = (ServerLevel) level();
        if (--boltCd <= 0) {
            LivingEntity foe = ownerFoe(owner, 16);
            if (foe == null) foe = SummonFx.nearestFoe(this, 8);
            if (foe != null && hasLineOfSight(foe)) {
                boltCd = form == 1 ? 34 : form == 2 ? 24 : 16;
                playAction(ACT_STRIKE, 8);
                SummonFx.line(sl, ParticleTypes.SOUL_FIRE_FLAME, position().add(0, 0.5, 0),
                        foe.position().add(0, foe.getBbHeight() * 0.6, 0), 0.35);
                foe.invulnerableTime = 0;
                SummonFx.hit(this, foe, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                playSound(SoundEvents.SOUL_ESCAPE.value(), 0.9F, 1.4F);
            } else {
                boltCd = 10;
            }
        }
        if (form >= 3 && --mendCd <= 0) {
            mendCd = 60;
            if (owner.getHealth() < owner.getMaxHealth()) {
                owner.heal(1.0F);
                SummonFx.ring(sl, ParticleTypes.END_ROD, owner.position().add(0, 2.1, 0), 0.5, 10);
            }
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.SOUL_ESCAPE.value();
    }
}
