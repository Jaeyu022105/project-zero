package com.projectzero.mobs.duskborn;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Hexweaver (A-rank Spirit): casts cursing Hex bolts that apply the Curse ailment.
 */
public class HexweaverEntity extends AbstractDuskbornEntity {
    public static final String MOB_KEY = "hexweaver";

    public HexweaverEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 28;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DuskbornRules.HEXWEAVER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, DuskbornRules.HEXWEAVER_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, DuskbornRules.HEXWEAVER_SPEED)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected double preferredApproachRange() {
        return 9.0;
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
