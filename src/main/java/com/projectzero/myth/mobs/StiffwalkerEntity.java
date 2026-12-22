package com.projectzero.myth.mobs;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Rank D Stiffwalker (§33e). */
public class StiffwalkerEntity extends AbstractStiffwalkerEntity {
    public StiffwalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, 14);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(32.0, 5.0, 0.20, 22.0);
    }
}
