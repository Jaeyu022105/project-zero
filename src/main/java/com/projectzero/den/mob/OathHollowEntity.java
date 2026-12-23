package com.projectzero.den.mob;

import com.projectzero.den.DenRules;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Oath Hollow (the Vacant Throne): an empty suit of plate with a sword, a shield and very good manners. */
public class OathHollowEntity extends HollowKnightEntity {
    public static final String MOB_KEY = "oath_hollow";

    public OathHollowEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 13); }

    public static AttributeSupplier.Builder createAttributes() {
        return knightAttributes(DenRules.OATH_HEALTH, DenRules.OATH_ATTACK, DenRules.OATH_SPEED, DenRules.OATH_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 2.6, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "oath_return" -> "dash";
            case "shield_shove" -> "shove";
            default -> "claw";
        };
    }
}
