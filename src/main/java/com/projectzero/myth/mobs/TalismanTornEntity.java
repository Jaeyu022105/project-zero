package com.projectzero.myth.mobs;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Rank B Talisman-Torn Stiffwalker (§33e). */
public class TalismanTornEntity extends AbstractStiffwalkerEntity {
    public TalismanTornEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, 40);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(84.0, 11.0, 0.25, 28.0);
    }
}
