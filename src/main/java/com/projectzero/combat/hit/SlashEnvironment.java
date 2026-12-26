package com.projectzero.combat.hit;

import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.combat.sound.HitSounds;
import com.projectzero.combat.sound.Strike;
import com.projectzero.combat.sound.Surface;
import com.projectzero.fx.Fx;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * The swing meets the world (owner playtest 2026-12-14: "no interaction with the surroundings").
 * Ideas from the learning-set hit-feel and anime-slash videos, all our own: a blade mows the grass and
 * flowers its arc passes through, a blade that meets a wall rings and throws sparks instead of passing
 * through it silently, and heavy landings crack the ground they hit (the vanilla block-crack overlay,
 * cleared again after a couple of seconds) and throw up dust of that very block.
 */
public final class SlashEnvironment {
    private SlashEnvironment() {}

    /** Most plants one swing may cut, so a spin in a meadow doesn't flatten a field. */
    private static final int MAX_CUTS = 14;
    /** Crack overlays use their own ids so they never fight a player's real mining progress. */
    private static final AtomicInteger CRACK_IDS = new AtomicInteger(0x5A1A0000);

    // ---------------------------------------------------------------- grass and flowers

    /** Cuts soft plants (grass, ferns, flowers, dead bushes) inside the swing. Never crops or saplings. */
    public static void cutPlants(ServerPlayer player, HitShape shape, double reach, float yaw, WeaponClass wc) {
        if (wc == WeaponClass.FIST || wc == WeaponClass.GAUNTLET || wc == WeaponClass.IMPROVISED || !player.mayBuild() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        double radius = shape.resolvedRadius(reach);
        float rad = yaw * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(rad), fz = Mth.cos(rad);
        double cx = player.getX(), cz = player.getZ();
        if (shape.kind() == HitShape.Kind.DISC) {
            cx += fx * shape.offset();
            cz += fz * shape.offset();
        }
        int r = Mth.ceil(radius) + 1;
        BlockPos feet = player.blockPosition();
        int cut = 0;
        for (int dy = -1; dy <= 2 && cut < MAX_CUTS; dy++) {
            for (int dx = -r; dx <= r && cut < MAX_CUTS; dx++) {
                for (int dz = -r; dz <= r && cut < MAX_CUTS; dz++) {
                    BlockPos pos = feet.offset(dx, dy, dz);
                    double px = pos.getX() + 0.5 - cx, pz = pos.getZ() + 0.5 - cz;
                    if (!inside(shape, px, pz, fx, fz, radius)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (!isSoftPlant(level, pos, state) || !level.mayInteract(player, pos)) continue;
                    level.destroyBlock(pos, true, player);
                    cut++;
                }
            }
        }
        if (cut > 0) {
            level.playSound(null, player.getX(), player.getY() + 0.5, player.getZ(),
                    SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 0.6F, 1.25F);
        }
    }

    private static boolean inside(HitShape shape, double px, double pz, double fx, double fz, double radius) {
        double dist = Math.sqrt(px * px + pz * pz);
        if (dist > radius + 0.3) return false;
        double along = px * fx + pz * fz;
        return switch (shape.kind()) {
            case RING, DISC -> true;
            case LINE -> along > -0.2 && Math.abs(px * fz - pz * fx) <= Math.max(0.5, shape.width() * 0.5 + 0.3);
            default -> {
                if (dist < 0.6) yield true;
                double cos = along / dist;
                yield cos >= Math.cos(Math.toRadians(Math.min(360.0, shape.angleDeg()) * 0.5));
            }
        };
    }

    private static boolean isSoftPlant(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.getDestroySpeed(level, pos) != 0.0F) return false;          // leaves, wood, anything hard
        var block = state.getBlock();
        if (block instanceof CropBlock || block instanceof StemBlock || block instanceof SaplingBlock) return false;
        if (state.is(BlockTags.FLOWERS) || state.is(BlockTags.REPLACEABLE_BY_TREES)) return true;
        return block instanceof BonemealableBlock && state.canBeReplaced();   // other wild grasses (mods too)
    }

    // ---------------------------------------------------------------- blade meets a wall

    /**
     * Looks along the swing for a wall within the blade's reach. If one is there (and no target stands
     * between), the blade rings off it: sparks and stone chips at the contact, a metal clang. Returns true
     * when the blade struck a wall, so the caller can shorten the follow-through.
     */
    public static boolean wallClang(ServerPlayer player, HitShape shape, double reach, float yaw, WeaponClass wc,
                                    double nearestTarget) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        double len = Math.min(reach, shape.resolvedRadius(reach)) * 0.9;
        double[] fan = shape.kind() == HitShape.Kind.ARC ? new double[]{0, -32, 32} : new double[]{0};
        for (double off : fan) {
            float rad = (float) ((yaw + off) * Mth.DEG_TO_RAD);
            float pitch = Mth.clamp(player.getXRot(), -25F, 35F) * Mth.DEG_TO_RAD;
            Vec3 dir = new Vec3(-Mth.sin(rad) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(rad) * Mth.cos(pitch));
            Vec3 end = eye.add(dir.scale(len));
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.BLOCK) continue;
            if (hit.getLocation().distanceTo(eye) > nearestTarget) continue;   // the enemy is in the way first
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (state.isAir()) continue;
            Vec3 at = hit.getLocation();
            boolean edged = wc != WeaponClass.FIST && wc != WeaponClass.GAUNTLET && wc != WeaponClass.STAFF
                    && wc != WeaponClass.HAMMER && wc != WeaponClass.MACE && wc != WeaponClass.IMPROVISED;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z,
                    10, 0.12, 0.12, 0.12, 0.15);
            if (edged) {
                level.sendParticles(Fx.spark(0xFFD890, 1.1F), at.x, at.y, at.z, 9, 0.05, 0.05, 0.05, 0.35);
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.05, 0.05, 0.05, 0.4);
            }
            var material = state.getSoundType(level, hit.getBlockPos(), player);
            HitSounds.hit(level, null, at, Strike.of(wc, MoveRunner.strikeWeapon(player), shape.kind() == HitShape.Kind.LINE),
                    Surface.ofBlock(state, material), HitJuice.Weight.LIGHT, SoundSource.PLAYERS, 0.9F, 1.0F);
            level.playSound(null, at.x, at.y, at.z, material.getHitSound(), SoundSource.PLAYERS, 0.5F, 0.8F);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- the ground cracks

    /** Crack overlay and dust of the real ground blocks in a ring around a heavy landing. */
    public static void crackGround(ServerLevel level, double cx, double cy, double cz, double radius) {
        BlockPos centre = BlockPos.containing(cx, cy - 0.5, cz);
        int r = Mth.ceil(radius);
        var rnd = level.getRandom();
        java.util.List<int[]> placed = new java.util.ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radius || rnd.nextFloat() < d / radius * 0.45F) continue;
                BlockPos pos = findGround(level, centre.offset(dx, 0, dz));
                if (pos == null) continue;
                BlockState ground = level.getBlockState(pos);
                // Deeper cracks at the centre, hairlines at the rim.
                int stage = Mth.clamp((int) Math.round(7 - d / radius * 6) + rnd.nextInt(2) - 1, 1, 8);
                int id = CRACK_IDS.getAndIncrement();
                level.destroyBlockProgress(id, pos, stage);
                placed.add(new int[]{id, pos.getX(), pos.getY(), pos.getZ()});
                if (rnd.nextFloat() < 0.6F) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                            pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                            4, 0.3, 0.05, 0.3, 0.12 + (1 - d / radius) * 0.2);
                }
            }
        }
        // Let the cracks settle for a moment, then close them again.
        SkillFx.later(50, () -> {
            for (int[] c : placed) level.destroyBlockProgress(c[0], new BlockPos(c[1], c[2], c[3]), -1);
        });
    }

    private static BlockPos findGround(ServerLevel level, BlockPos start) {
        BlockPos.MutableBlockPos p = start.mutable().move(0, 1, 0);
        for (int i = 0; i < 4; i++) {
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && s.isCollisionShapeFullBlock(level, p) && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) {
                return p.immutable();
            }
            p.move(0, -1, 0);
        }
        return null;
    }
}
