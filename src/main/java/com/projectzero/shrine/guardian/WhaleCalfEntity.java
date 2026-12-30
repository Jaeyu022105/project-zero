package com.projectzero.shrine.guardian;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/** The Lanternwhale's calf, held down by the Ashen Hand's chains until somebody breaks them (DESIGN-DOCUMENT §28c). */
public class WhaleCalfEntity extends GuardianEntity {
    public WhaleCalfEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level, GuardianKind.LANTERNWHALE);
    }

    @Override public boolean canBeCollidedWith() { return false; }
}
