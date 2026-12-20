package com.projectzero.wave.nature;

import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

/** Wild animals of the wave: all of them can turn Rift-touched near corruption. */
public abstract class NatureAnimal extends WaveAnimal {
    protected NatureAnimal(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean canBeRifted() {
        return true;
    }
}
