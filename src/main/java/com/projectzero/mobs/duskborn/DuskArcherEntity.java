package com.projectzero.mobs.duskborn;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Dusk Archer (B-rank Spirit): shadow marksman firing {@link DuskBoltEntity} projectiles.
 */
public class DuskArcherEntity extends AbstractDuskbornEntity {
    public static final String MOB_KEY = "dusk_archer";

    public DuskArcherEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DuskbornRules.ARCHER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, DuskbornRules.ARCHER_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, DuskbornRules.ARCHER_SPEED)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected double preferredApproachRange() {
        return 10.0;
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
