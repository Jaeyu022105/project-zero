package com.projectzero.reach;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Cloud that holds a weight and takes the hurt out of a fall. */
public class CloudbankBlock extends Block {
    public CloudbankBlock(Properties p) { super(p); }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 0F, level.damageSources().fall());
    }
}
