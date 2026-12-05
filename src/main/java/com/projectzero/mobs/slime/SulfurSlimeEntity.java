package com.projectzero.mobs.slime;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Sulfur Slime (Geyser Basin, C-rank Ooze): bursts on burn/Sun with a no-block-damage explosion. */
public class SulfurSlimeEntity extends AbstractCoreSlimeEntity {
    public SulfurSlimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public SlimeKind slimeKind() {
        return SlimeKind.SULFUR;
    }
}
