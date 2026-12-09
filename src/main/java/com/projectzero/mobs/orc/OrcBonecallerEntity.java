package com.projectzero.mobs.orc;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Orc Bonecaller (B-rank Humanoid shaman): raises bone shields on nearby orc & warg allies
 * that absorb {@link OrcRules#BONE_SHIELD_HITS} hits (DESIGN-DOCUMENT.md §22f).
 */
public class OrcBonecallerEntity extends AbstractOrcEntity {
    public static final String MOB_KEY = "orc_bonecaller";
    private int shieldCooldown = 0;

    public OrcBonecallerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 17;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, OrcRules.BONECALLER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, OrcRules.BONECALLER_ATTACK)
                .add(Attributes.KNOCKBACK_RESISTANCE, OrcRules.BONECALLER_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, OrcRules.BONECALLER_SPEED)
                .add(Attributes.STEP_HEIGHT, OrcRules.BONECALLER_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 34.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && shieldCooldown > 0) {
            shieldCooldown--;
        }
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("raise_bone_shield".equals(attack.id())) {
            return shieldCooldown <= 0 && !findUnshieldedAllies().isEmpty();
        }
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !"raise_bone_shield".equals(attack.id())) return;
        if (!(this.level() instanceof ServerLevel sLevel)) return;

        List<LivingEntity> allies = findUnshieldedAllies();
        if (allies.isEmpty()) return;

        shieldCooldown = OrcRules.BONE_SHIELD_COOLDOWN_TICKS;
        sLevel.playSound(null, this.blockPosition(), SoundEvents.SKELETON_AMBIENT,
                SoundSource.HOSTILE, 1.1F, 0.75F);
        int granted = 0;
        for (LivingEntity ally : allies) {
            if (granted >= 3) break;
            applyBoneShield(ally, OrcRules.BONE_SHIELD_HITS);
            sLevel.sendParticles(ParticleTypes.CLOUD,
                    ally.getX(), ally.getY() + ally.getBbHeight() * 0.5, ally.getZ(),
                    14, 0.45, 0.5, 0.45, 0.04);
            granted++;
        }
    }

    private List<LivingEntity> findUnshieldedAllies() {
        AABB box = this.getBoundingBox().inflate(OrcRules.BONE_SHIELD_RADIUS);
        return this.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive()
                        && (e instanceof AbstractOrcEntity || e instanceof WargEntity)
                        && getBoneShieldHits(e) <= 0);
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
