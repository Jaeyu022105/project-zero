package com.projectzero.mobs.flight;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The air a flyer pushes down and drags behind it (owner 2026-12-19: "wind ripples with leaves, water etc", and
 * §13: the downdraft ripples water, leaves a wake and spray, and flattens grass when flying low). Client only,
 * vanilla particles, shared by every dragon kind. Each wingbeat sends a ring of air out across whatever is under
 * the body: ripples and spray on water, torn leaves off a canopy, grass and petals blown flat, sand and snow
 * dust. Fast and low over water it also leaves a wake.
 */
public final class Downdraft {
    private Downdraft() {}

    /** Reach of the downdraft below the body, blocks at scale 1. */
    public static final double REACH = 9.0;

    public static void tick(Entity e, AeroState aero, boolean airborne, Vec3 vel, double span, float scale) {
        Level level = e.level();
        if (!level.isClientSide() || !airborne) return;
        RandomSource r = e.getRandom();
        double reach = REACH * Math.max(0.6, scale);
        // find the surface under the body
        BlockPos.MutableBlockPos p = BlockPos.containing(e.getX(), e.getY(), e.getZ()).mutable();
        double h = -1;
        boolean water = false;
        for (int i = 0; i < reach; i++) {
            BlockState s = level.getBlockState(p);
            if (level.getFluidState(p).is(FluidTags.WATER)) { water = true; h = e.getY() - (p.getY() + 0.9); break; }
            if (!s.isAir()) { h = e.getY() - (p.getY() + 1.0); break; }
            p.move(0, -1, 0);
        }
        if (h < 0) return;
        double near = 1.0 - Mth.clamp(h / reach, 0.0, 1.0);
        // the beat pushes air down hardest on the downstroke
        float phase = aero.phase(1.0F);
        double stroke = Math.max(0.0, Math.cos(phase));
        double push = near * near * (0.25 + 0.75 * aero.effort(1.0F) * stroke + 0.6 * aero.flare(1.0F));
        double speed = vel.horizontalDistance();
        double surfaceY = e.getY() - h;

        if (push > 0.06) {
            int n = (int) (push * 7.0) + (r.nextDouble() < push * 7.0 % 1.0 ? 1 : 0);
            double ringR = span * (0.5 + 0.6 * (1.0 - near)) + 0.5;
            for (int k = 0; k < n; k++) {
                double a = r.nextDouble() * Mth.TWO_PI;
                double rr = ringR * (0.6 + 0.6 * r.nextDouble());
                double x = e.getX() + Math.cos(a) * rr, z = e.getZ() + Math.sin(a) * rr;
                double ox = Math.cos(a), oz = Math.sin(a);
                double out = 0.08 + 0.22 * push;
                if (water) {
                    // ripples running out across the surface, with spray thrown off the crests
                    level.addParticle(ParticleTypes.FISHING, x, surfaceY + 0.1, z, ox * out, 0.0, oz * out);
                    if (r.nextDouble() < push) level.addParticle(ParticleTypes.SPLASH, x, surfaceY + 0.15, z, ox * out, 0.15, oz * out);
                    if (push > 0.5 && r.nextInt(3) == 0)
                        level.addParticle(ParticleTypes.CLOUD, x, surfaceY + 0.3, z, ox * out * 0.6, 0.02, oz * out * 0.6);
                    continue;
                }
                BlockPos top = topAt(level, x, surfaceY + 2.5, z);
                if (top == null) continue;
                BlockState s = level.getBlockState(top);
                double ty = top.getY() + 1.0;
                if (s.is(BlockTags.LEAVES)) {
                    // leaves torn off the canopy and flung out and up
                    if (s.is(Blocks.CHERRY_LEAVES)) {
                        level.addParticle(ParticleTypes.CHERRY_LEAVES, x, ty, z, ox * out, 0.05, oz * out);
                    } else if (r.nextDouble() < 0.7) {
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), x, ty, z, ox * out * 2.0, 0.12, oz * out * 2.0);
                    }
                } else if (isPlant(s)) {
                    // grass and flowers blown flat: bits of them skitter outward
                    if (r.nextDouble() < 0.6)
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), x, top.getY() + 0.3, z, ox * out * 1.6, 0.04, oz * out * 1.6);
                } else if (s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(BlockTags.DIRT) && !s.is(Blocks.GRASS_BLOCK)) {
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), x, ty, z, ox * out, 0.08, oz * out);
                    if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.POOF, x, ty + 0.1, z, ox * out * 0.5, 0.01, oz * out * 0.5);
                } else if (s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) {
                    level.addParticle(ParticleTypes.SNOWFLAKE, x, ty + 0.1, z, ox * out * 1.5, 0.06, oz * out * 1.5);
                } else if (s.is(Blocks.GRASS_BLOCK) && r.nextInt(4) == 0) {
                    level.addParticle(ParticleTypes.POOF, x, ty + 0.05, z, ox * out * 0.4, 0.0, oz * out * 0.4);
                }
            }
            // a deep whump on each strong downstroke near the water
            if (water && near > 0.6 && aero.effort(1.0F) > 0.6F && stroke > 0.97 && r.nextInt(3) == 0) {
                level.playLocalSound(e.getX(), surfaceY, e.getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL,
                        0.25F, 0.6F + r.nextFloat() * 0.2F, false);
            }
        }

        // the wake: fast and low over water, a V of wash spreading out behind the body
        if (water && h < 3.0 * Math.max(1.0, scale) && speed > 0.45) {
            double fx = vel.x / speed, fz = vel.z / speed;
            for (int side = -1; side <= 1; side += 2) {
                double sx = -fz * side, sz = fx * side;
                double x = e.getX() - fx * span * 0.6 + sx * span * 0.3, z = e.getZ() - fz * span * 0.6 + sz * span * 0.3;
                level.addParticle(ParticleTypes.FISHING, x, surfaceY + 0.1, z, sx * 0.12, 0.0, sz * 0.12);
                if (r.nextInt(2) == 0) level.addParticle(ParticleTypes.SPLASH, x, surfaceY + 0.1, z, sx * 0.1, 0.1, sz * 0.1);
            }
        }
    }

    private static boolean isPlant(BlockState s) {
        return s.is(BlockTags.FLOWERS) || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
                || s.is(Blocks.LARGE_FERN) || s.is(BlockTags.CROPS) || s.is(Blocks.DEAD_BUSH);
    }

    /** The highest non-air block in this column, starting a little above {@code fromY}. */
    private static BlockPos topAt(Level level, double x, double fromY, double z) {
        BlockPos.MutableBlockPos p = BlockPos.containing(x, fromY, z).mutable();
        for (int i = 0; i < 6; i++) {
            if (!level.getBlockState(p).isAir()) return p.immutable();
            p.move(0, -1, 0);
        }
        return null;
    }
}
