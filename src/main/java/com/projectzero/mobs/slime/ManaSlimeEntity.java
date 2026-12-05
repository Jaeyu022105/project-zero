package com.projectzero.mobs.slime;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Mana Slime (Mana Wastes, D-rank Ooze): splits on Physical; Storm pops it. */
public class ManaSlimeEntity extends AbstractCoreSlimeEntity {
    public ManaSlimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public SlimeKind slimeKind() {
        return SlimeKind.MANA;
    }
}
