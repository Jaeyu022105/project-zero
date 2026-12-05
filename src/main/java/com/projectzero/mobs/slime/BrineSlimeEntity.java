package com.projectzero.mobs.slime;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Brine Slime (Salt Flats, D-rank Ooze): resists Frost; leaves slippery salt footing. */
public class BrineSlimeEntity extends AbstractCoreSlimeEntity {
    public BrineSlimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public SlimeKind slimeKind() {
        return SlimeKind.BRINE;
    }
}
