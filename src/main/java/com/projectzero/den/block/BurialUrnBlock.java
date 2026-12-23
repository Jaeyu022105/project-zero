package com.projectzero.den.block;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A clay urn with grave goods in it. A thrown stone or an arrow breaks it as well as a hand does. */
public class BurialUrnBlock extends ShapedBlock {
    public BurialUrnBlock(Properties properties) { super(properties, Block.box(2, 0, 2, 14, 16, 14)); }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide && projectile.mayInteract(level, hit.getBlockPos())) level.destroyBlock(hit.getBlockPos(), true, projectile);
    }
}
