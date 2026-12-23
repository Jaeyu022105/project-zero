package com.projectzero.den.block;

import com.projectzero.den.DenRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A puddle of bile: it eats at whoever stands in it, except the things that live here. */
public class BilePoolBlock extends FloorPatchBlock {
    public BilePoolBlock(Properties properties) { super(properties, false); }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living) || entity instanceof Enemy || entity.tickCount % DenRules.BILE_INTERVAL != 0) return;
        living.hurt(level.damageSources().magic(), living.getMaxHealth() * DenRules.BILE_DAMAGE_RATIO);
    }
}
