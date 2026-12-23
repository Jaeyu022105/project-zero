package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Pennant Hollow (the Vacant Throne): carried the colours on horseback. The horse is gone; the charge is not. */
public class PennantHollowEntity extends HollowKnightEntity {
    public static final String MOB_KEY = "pennant_hollow";

    public PennantHollowEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 13); }

    public static AttributeSupplier.Builder createAttributes() {
        return knightAttributes(DenRules.PENNANT_HEALTH, DenRules.PENNANT_ATTACK, DenRules.PENNANT_SPEED, DenRules.PENNANT_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 4.0, true); }
    @Override protected String styleFor(String id) { return id.equals("low_sweep") ? "sweep" : "thrust"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (id.equals("riders_charge") && phase == EnemyAttackPhase.STRIKE && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.2, getZ(), 12, 0.4, 0.1, 0.4, 0.02);
        }
    }
}
