package com.projectzero.mobs.duskborn;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Dusk Blade (B-rank Spirit): vanishes into shadow and reappears behind its target to strike
 * (DESIGN-DOCUMENT.md §22f).
 */
public class DuskBladeEntity extends AbstractDuskbornEntity {
    public static final String MOB_KEY = "dusk_blade";

    public DuskBladeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DuskbornRules.BLADE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, DuskbornRules.BLADE_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, DuskbornRules.BLADE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 30.0);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!"shadow_vanish".equals(attack.id()) || !(this.level() instanceof ServerLevel sLevel)) return;
        if (phase == EnemyAttackPhase.WINDUP) {
            // Vanish into shadow.
            this.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, DuskbornRules.VANISH_TICKS, 0, false, false));
            sLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                    this.getX(), this.getY() + 1.0, this.getZ(), 14, 0.35, 0.6, 0.35, 0.03);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.HOSTILE, 0.85F, 1.4F);
        } else if (phase == EnemyAttackPhase.SIGNAL) {
            // Reappear behind target right before strike.
            this.removeEffect(MobEffects.INVISIBILITY);
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
                Vec3 back = target.getLookAngle().multiply(-1.0, 0.0, -1.0);
                if (back.lengthSqr() > 1.0E-4) {
                    Vec3 dest = target.position().add(back.normalize().scale(1.8));
                    this.teleportTo(dest.x, target.getY(), dest.z);
                    this.getLookControl().setLookAt(target, 180.0F, 30.0F);
                }
            }
            sLevel.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 1.0, this.getZ(), 16, 0.35, 0.6, 0.35, 0.04);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.HOSTILE, 0.9F, 1.1F);
        }
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
