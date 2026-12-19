package com.projectzero.mobs.beast;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Silk Nest: a sticky bundle of glowing silk and egg sacs the Loom Matron spins around her lair. Brood hatch
 * from it while she fights. It catches fire easily: any fire or lava next to it, a burning arrow, or a
 * burning hunter walking through it burns it away. Tearing it down by hand works too, just slower.
 */
public class SilkNestBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

    public SilkNestBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.isOnFire()) {
            burn(level, pos);
            return;
        }
        if (!(entity instanceof SilkfangBroodEntity) && !(entity instanceof LoomMatronEntity)) {
            entity.makeStuckInBlock(state, new net.minecraft.world.phys.Vec3(0.6, 0.5, 0.6));
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (nextToFire(level, pos)) burn(level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (nextToFire(level, pos)) burn(level, pos);
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (projectile.isOnFire()) burn(level, hit.getBlockPos());
    }

    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction direction,
                             @Nullable net.minecraft.world.entity.LivingEntity igniter) {
        burn(level, pos);
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return true;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 100;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 60;
    }

    private static boolean nextToFire(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState n = level.getBlockState(pos.relative(d));
            FluidState f = n.getFluidState();
            if (n.is(net.minecraft.tags.BlockTags.FIRE) || f.is(net.minecraft.tags.FluidTags.LAVA)
                    || (n.is(net.minecraft.tags.BlockTags.CAMPFIRES) && n.getValue(net.minecraft.world.level.block.CampfireBlock.LIT))) {
                return true;
            }
        }
        return false;
    }

    /** Burns the nest away with no drop. */
    public static void burn(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sLevel)) return;
        sLevel.removeBlock(pos, false);
        sLevel.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 18, 0.3, 0.3, 0.3, 0.03);
        sLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.02);
        sLevel.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8F, 1.5F);
    }
}
