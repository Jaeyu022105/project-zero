package com.projectzero.wave.summon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Echo Knight (Off-Scale, shows as S?). Hollow armor that takes on the strength of the strongest foe its owner
 * killed lately (an echo of it: extra damage and health scaled from that foe's health). Form 2 (Echo Champion)
 * drinks 20% of the damage it deals; form 3 (Thousandfold Knight) throws a ring of blade shards every 6 s.
 */
public class EchoKnightEntity extends AbstractSummon {
    public static final String ECHO_KEY = "projectzero_wave:echo_power";
    private static final net.minecraft.resources.ResourceLocation ECHO_MOD =
            com.projectzero.ProjectZero.id("echo_knight_echo");
    private int shardCd = 80;

    public EchoKnightEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return summonAttributes(0.3).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    public SummonSpecies species() {
        return SummonSpecies.ECHO_KNIGHT;
    }

    @Override
    public String waveAttackStyle() {
        return "claw";
    }

    @Override
    protected void onBound(ServerPlayer owner, int form) {
        float echo = owner.getPersistentData().getFloat(ECHO_KEY);
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (dmg != null) {
            dmg.removeModifier(ECHO_MOD);
            if (echo > 0) dmg.addPermanentModifier(new AttributeModifier(ECHO_MOD, Math.min(30.0, echo * 0.06 * form),
                    AttributeModifier.Operation.ADD_VALUE));
        }
        if (hp != null) {
            hp.removeModifier(ECHO_MOD);
            if (echo > 0) hp.addPermanentModifier(new AttributeModifier(ECHO_MOD, Math.min(200.0, echo * 0.25 * form),
                    AttributeModifier.Operation.ADD_VALUE));
            setHealth(getMaxHealth());
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        float before = target instanceof LivingEntity l ? l.getHealth() : 0;
        boolean hit = super.doHurtTarget(target);
        if (hit && waveForm() >= 2 && target instanceof LivingEntity l) {
            heal(Math.max(0, before - l.getHealth()) * 0.2F);
        }
        return hit;
    }

    @Override
    protected void summonTick(ServerPlayer owner, int form) {
        ServerLevel sl = (ServerLevel) level();
        if (tickCount % 10 == 0) sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.2, getZ(), 1, 0.3, 0.5, 0.3, 0.01);
        if (form >= 3 && --shardCd <= 0 && getTarget() != null) {
            shardCd = 120;
            playAction(ACT_SPECIAL, 20);
            playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.8F, 1.5F);
            SummonFx.ring(sl, ParticleTypes.SWEEP_ATTACK, position().add(0, 1, 0), 2.5, 12);
            float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5F;
            for (LivingEntity e : SummonFx.foes(this, position(), 4.5)) {
                e.invulnerableTime = 0;
                SummonFx.hit(this, e, dmg);
            }
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.ARMOR_EQUIP_IRON.value();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.SOUL_ESCAPE.value();
    }
}
