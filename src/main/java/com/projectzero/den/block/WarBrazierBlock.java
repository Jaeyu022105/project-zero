package com.projectzero.den.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An iron fire bowl on four legs. */
public class WarBrazierBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 13, 15);

    public WarBrazierBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof LivingEntity && !entity.isSteppingCarefully()) entity.hurt(level.damageSources().hotFloor(), 1.0F);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
        if (random.nextInt(8) == 0) level.playLocalSound(x, pos.getY() + 1, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 0.8F, false);
        level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 1.5, z + (random.nextDouble() - 0.5) * 0.5, 0, 0.05, 0);
        if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.LAVA, x, pos.getY() + 1.0, z, 0, 0, 0);
    }
}
