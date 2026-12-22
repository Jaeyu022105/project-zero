package com.projectzero.myth.mobs;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Rank C Gravewrapped Stiffwalker (§33e). */
public class GravewrappedEntity extends AbstractStiffwalkerEntity {
    public GravewrappedEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, 24);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(52.0, 7.5, 0.22, 24.0);
    }
}
