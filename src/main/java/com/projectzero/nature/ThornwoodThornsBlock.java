package com.projectzero.nature;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.BlockPos;

/** Thorny foliage keeps the undergrowth dangerous while reusing the compact berry-bush silhouette. */
public final class ThornwoodThornsBlock extends SweetBerryBushBlock {
    public ThornwoodThornsBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity.getDeltaMovement().horizontalDistanceSqr() > 0.0001D) {
            entity.hurt(level.damageSources().sweetBerryBush(), 1.0F);
        }
    }
}
