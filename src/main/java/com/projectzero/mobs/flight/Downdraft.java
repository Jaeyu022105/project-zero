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
 * dust. Fast and low over water it also leaves a wake of foam.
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
        double look = Math.max(reach, FOAM_FROM * Math.max(1.0, scale) + 1.0);
        for (int i = 0; i < look; i++) {
            BlockState s = level.getBlockState(p);
            if (level.getFluidState(p).is(FluidTags.WATER)) { 
                water = true;
                com.projectzero.sea.swell.SeaService.Sea sea = com.projectzero.sea.swell.SeaService.of(level);
                double top = sea != null && Math.abs(p.getY() - sea.cover.seaY) < 2 ? sea.surface(e.getX(), e.getZ()) : p.getY() + 0.9;
                h = Math.max(0.0, e.getY() - top);
                break;
             }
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
                    if (foam != null && r.nextInt(3) == 0) foam.add(level, x, surfaceY, z, ox * out * 0.6, oz * out * 0.6,
                            0.8F, (float) Math.min(0.8, push));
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

        if (water && speed > 0.3) wake(e, r, vel.x / speed, vel.z / speed, speed, h, surfaceY, span, scale);
    }

    /** Height above water, at scale 1, where the first foam shows. Well clear of a landing. */
    private static final double FOAM_FROM = 11.0;

    /** Lays foam on the water; set by the client (WaterFoam), so nothing here loads client classes. */
    public interface Foam {
        void add(Level level, double x, double y, double z, double vx, double vz, float size, float strength);
    }

    public static Foam foam;

    /**
     * The wake of a low pass (owner 2026-12-26): two lines of foam spreading in a V behind the wings, with churned
     * water between them. It starts faint well above the water and is full at 3 to 5 blocks up, so a rider sees it
     * without having to all but touch the sea.
     */
    private static void wake(Entity e, RandomSource r, double fx, double fz, double speed, double h, double surface,
                             double span, float scale) {
        double low = 1.0 - Mth.clamp((h / Math.max(1.0, scale) - 3.5) / (FOAM_FROM - 3.5), 0.0, 1.0);
        if (low <= 0.0) return;
        Level level = e.level();
        // Out under the wings and from the chest back, so the body doesn't hide it from its own rider.
        double wide = span * 1.9, ahead = span * 1.4, fast = Math.min(1.0, speed / 1.2);
        int steps = 1 + (int) (speed * 1.5);
        for (int i = 0; i < steps; i++) {
            // spread along this tick's path, so the lines stay whole at any speed
            double back = speed * i / steps + r.nextDouble() * 0.3;
            double x = e.getX() + fx * (ahead - back), z = e.getZ() + fz * (ahead - back);
            for (int side = -1; side <= 1; side += 2) {
                double sx = -fz * side, sz = fx * side, off = wide * (0.8 + r.nextDouble() * 0.3);
                double out = 0.05 + 0.07 * fast;
                if (foam != null) foam.add(level, x + sx * off, surface, z + sz * off, sx * out, sz * out,
                        (float) (1.3 + 1.3 * low + r.nextDouble() * 0.6), (float) (0.35 + 0.65 * low));
                if (r.nextDouble() < low * low * 0.8) {
                    level.addParticle(ParticleTypes.SPLASH, x + sx * off, surface + 0.1, z + sz * off, sx * 0.15, 0.2 + 0.2 * low, sz * 0.15);
                }
                if (low > 0.8 && r.nextInt(5) == 0) {
                    level.addParticle(ParticleTypes.CLOUD, x + sx * off, surface + 0.3, z + sz * off, sx * 0.06, 0.05, sz * 0.06);
                }
            }
            if (low > 0.35 && r.nextDouble() < low) {
                double off = (r.nextDouble() - 0.5) * wide * 1.6;
                if (foam != null) foam.add(level, x - fz * off, surface, z + fx * off, 0.0, 0.0,
                        (float) (0.9 + r.nextDouble() * 0.9), (float) (0.55 * low));
            }
        }
        if (low > 0.7 && r.nextInt(9) == 0) {
            level.playLocalSound(e.getX(), surface, e.getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL,
                    (float) (0.18 * low), 1.2F + r.nextFloat() * 0.3F, false);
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
