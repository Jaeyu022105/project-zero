package com.projectzero.wave.summon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * Spirit Hound (C). Also what the Beastcaller's Pack Howl calls. Form 2 (Hearth Hound) sets foes alight;
 * form 3 (Pyre Hound) howls in a fight, giving its owner and the owner's summons Strength.
 */
public class SpiritHoundEntity extends AbstractSummon {
    private int howlCd = 100;

    public SpiritHoundEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return summonAttributes(0.36);
    }

    /** Pack Howl: a short-lived hound with the Pack Howl companion's stats (not a roster summon, no form). */
    public void callForPackHowl(net.minecraft.server.level.ServerPlayer owner, com.projectzero.companions.CompanionEntry entry) {
        tame(owner);
        var hp = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(com.projectzero.companions.CompanionRules.houndHealth(entry)
                + entry.gearBonus(com.projectzero.leveling.Stat.VITALITY));
        var dmg = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(com.projectzero.companions.CompanionRules.houndDamage(entry)
                + entry.gearBonus(com.projectzero.leveling.Stat.STRENGTH));
        setHealth(getMaxHealth());
        playAction(ACT_SPAWN, 20);
    }

    @Override
    public SummonSpecies species() {
        return SummonSpecies.SPIRIT_HOUND;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && waveForm() >= 2) target.igniteForSeconds(3 + waveForm());
        return hit;
    }

    @Override
    protected void summonTick(ServerPlayer owner, int form) {
        if (form >= 2 && tickCount % 6 == 0) {
            ((ServerLevel) level()).sendParticles(form >= 3 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME,
                    getX(), getY() + 0.8, getZ(), 1, 0.2, 0.2, 0.2, 0.01);
        }
        if (form >= 3 && --howlCd <= 0 && getTarget() != null) {
            howlCd = 400;
            playAction(ACT_SPECIAL, 30);
            playSound(SoundEvents.WOLF_HOWL, 1.2F, 0.8F);
            for (LivingEntity e : SummonFx.allies(this, position(), 10)) SummonFx.effect(e, MobEffects.DAMAGE_BOOST, 160, 0);
            SummonFx.ring((ServerLevel) level(), ParticleTypes.FLAME, position(), 2.5, 24);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.WOLF_GROWL : SoundEvents.WOLF_PANT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }
}
