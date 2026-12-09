package com.projectzero.mobs.orc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Orc Brute (B-rank Humanoid): frontline heavy hitter with an unparryable shoulder charge
 * (DESIGN-DOCUMENT.md §22f).
 */
public class OrcBruteEntity extends AbstractOrcEntity {
    public static final String MOB_KEY = "orc_brute";

    public OrcBruteEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 16;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, OrcRules.BRUTE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, OrcRules.BRUTE_ATTACK)
                .add(Attributes.ARMOR, OrcRules.BRUTE_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, OrcRules.BRUTE_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, OrcRules.BRUTE_SPEED)
                .add(Attributes.STEP_HEIGHT, OrcRules.BRUTE_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
