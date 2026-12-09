package com.projectzero.mobs.duskborn;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Dusk Warden (A-rank Spirit): towering shadow sentinel with heavy cleaves and unparryable slams.
 */
public class DuskWardenEntity extends AbstractDuskbornEntity {
    public static final String MOB_KEY = "dusk_warden";

    public DuskWardenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 32;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DuskbornRules.WARDEN_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, DuskbornRules.WARDEN_ATTACK)
                .add(Attributes.ARMOR, DuskbornRules.WARDEN_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, DuskbornRules.WARDEN_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, DuskbornRules.WARDEN_SPEED)
                .add(Attributes.STEP_HEIGHT, DuskbornRules.WARDEN_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 34.0);
    }

    @Override
    protected double preferredApproachRange() {
        return DuskbornRules.WARDEN_PREFERRED_RANGE;
    }

    @Override
    public int getHeadRotSpeed() {
        return DuskbornRules.WARDEN_TURN_SPEED;
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
