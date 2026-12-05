package com.projectzero.mobs.slime;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Bog Slime (Sunken Marsh, D-rank Ooze): sticky; applies Slowness on hit. */
public class BogSlimeEntity extends AbstractCoreSlimeEntity {
    public BogSlimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public SlimeKind slimeKind() {
        return SlimeKind.BOG;
    }
}
