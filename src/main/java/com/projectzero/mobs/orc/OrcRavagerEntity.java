package com.projectzero.mobs.orc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Orc Ravager (B-rank Humanoid): grows stronger and faster as its health drops
 * (DESIGN-DOCUMENT.md §22f).
 */
public class OrcRavagerEntity extends AbstractOrcEntity {
    public static final String MOB_KEY = "orc_ravager";

    public OrcRavagerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, OrcRules.RAVAGER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, OrcRules.RAVAGER_ATTACK)
                .add(Attributes.KNOCKBACK_RESISTANCE, OrcRules.RAVAGER_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, OrcRules.RAVAGER_SPEED)
                .add(Attributes.STEP_HEIGHT, OrcRules.RAVAGER_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.tickCount % 10 != 0) return;

        float missingRatio = 1.0F - Math.max(0.0F, Math.min(1.0F, this.getHealth() / Math.max(1.0F, this.getMaxHealth())));
        double bonusScale = 1.0 + missingRatio * OrcRules.RAVAGER_MAX_RAGE_BONUS;

        AttributeInstance atk = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) atk.setBaseValue(OrcRules.RAVAGER_ATTACK * bonusScale);
        AttributeInstance spd = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) spd.setBaseValue(OrcRules.RAVAGER_SPEED * (1.0 + missingRatio * 0.25));

        if (missingRatio >= 0.45F && this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                    this.getX(), this.getY() + this.getBbHeight() + 0.15, this.getZ(),
                    1, 0.25, 0.1, 0.25, 0.0);
        }
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
