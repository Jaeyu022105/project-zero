package com.projectzero.mobs.slime;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Rime Slime (Ice Cathedral, C-rank Ooze): weak Sun; inflicts Chill on hit. */
public class RimeSlimeEntity extends AbstractCoreSlimeEntity {
    public RimeSlimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public SlimeKind slimeKind() {
        return SlimeKind.RIME;
    }
}
