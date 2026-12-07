package com.projectzero.magic;

import com.projectzero.config.ServerConfig;
import com.projectzero.skills.HitJuice;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Erasure (Push into a ready Pull), reworked to God Wand's Blue/Red/Purple (owner, 2026-12-07: "the red and
 * blue circles combine into a purple sphere of destruction annihilating everything in its path forward, 64
 * blocks tall and wide"). Drawn with God Wand's own shader (ported with permission).
 * <ol>
 *   <li>Charge: a red sphere (Push) left of the caster, a blue one (Pull) right, rings spinning round them and
 *       white-violet lightning arcing between; the caster is held, arms raised.</li>
 *   <li>Fusion: they drift together in front of the caster and merge in a flash and a shockwave into a small,
 *       unstable purple sphere.</li>
 *   <li>Release: the purple sphere (radius 32 at level 200, scaled by level, wands ×0.65) travels steadily out
 *       to the server's max range, erasing a clean spherical tunnel (no drops) within the block budget. Huge
 *       damage; weak creatures are erased outright. Purple haze trails it.</li>
 *   <li>End: a purple pillar from the sky down towards bedrock, erasing a column, and the land round it is
 *       blasted outward.</li>
 * </ol>
 * Gamerule projectzero:magicTerrain.erasure and every protection (villages, claims, sealed zones, staff NPCs)
 * apply to the carving.
 */
public final class ErasureSequence {
    private ErasureSequence() {}

    private static final String SPELL = "erasure";

    /** Starts the sequence. {@code damage} is the per-hit damage of the travelling sphere. */
    public static void start(CastContext c, double damage) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        double r = Math.max(4.0, MagicRules.ERASURE_RADIUS * MagicRules.terrainLevelFactor(c.level())
                * (c.wand() ? MagicRules.WAND_SPELL_SCALE : 1.0));
        double range = ServerConfig.maxRange();
        double chargeR = MagicRules.ERASURE_CHARGE_SPHERE + r * MagicRules.ERASURE_CHARGE_SPHERE_PER_RADIUS;
        int charge = MagicRules.ERASURE_CHARGE_TICKS, fuse = MagicRules.ERASURE_FUSE_TICKS, grow = MagicRules.ERASURE_GROW_TICKS;

        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle().normalize();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
        double side = chargeR * 1.9 + 1.0;
        Vec3 ahead = flat.scale(chargeR * 1.2 + 1.5);
        Vec3 redAt = eye.subtract(right.scale(side)).add(ahead).add(0, chargeR * 0.4, 0);
        Vec3 blueAt = eye.add(right.scale(side)).add(ahead).add(0, chargeR * 0.4, 0);
        Vec3 fuseAt = eye.add(look.scale(chargeR * 2.2 + 3.0)).add(0, chargeR * 0.25, 0);

        UltimateSequence.hold(p, charge + fuse + grow);
        // The camera pulls out to frame the caster between the spheres.
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_CINEMATIC, eye.x, eye.y, eye.z, 0, 0, 0,
                (float) (side * 1.6), el.edge, charge + fuse + grow, el.ordinal()));
        DreadSounds.windup(level, eye, r * 4);

        // 1. Charge.
        VoidFx.send(p, VoidFx.orb(VoidFx.RED, VoidFx.CALM + VoidFx.CHARGED, redAt, null, chargeR, VoidFx.TINT_RED, charge + 2, VoidFx.GROW | VoidFx.PULSE));
        VoidFx.send(p, VoidFx.orb(VoidFx.BLUE, VoidFx.CALM + VoidFx.CHARGED, blueAt, null, chargeR, VoidFx.TINT_BLUE, charge + 2, VoidFx.GROW | VoidFx.PULSE));
        RandomSource rnd = p.getRandom();
        for (Vec3 at : new Vec3[] {redAt, blueAt}) {
            int tint = at == redAt ? VoidFx.TINT_RED : VoidFx.TINT_BLUE;
            for (int i = 0; i < 2; i++) {
                Vec3 n = new Vec3(rnd.nextDouble() - 0.5, 1.2, rnd.nextDouble() - 0.5).normalize();
                VoidFx.send(p, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), at, n, chargeR * (1.5 + 0.3 * i), tint, charge, VoidFx.GROW | VoidFx.SPIN));
            }
        }
        for (int t = 0; t < charge; t += 3) {
            float k = t / (float) charge;
            final int tt = t;
            MagicScheduler.later(t, () -> {
                if (p.isRemoved() || p.serverLevel() != level) return;
                VoidFx.lightning(p, redAt.add(right.scale(chargeR * 0.9)), blueAt.subtract(right.scale(chargeR * 0.9)),
                        0.5 + chargeR * 0.12, VoidFx.TINT_VIOLET_WHITE, 4, VoidFx.BOLT);
                if (rnd.nextFloat() < 0.5F) {
                    Vec3 from = rnd.nextBoolean() ? redAt : blueAt;
                    Vec3 out = from.add((rnd.nextDouble() - 0.5) * chargeR * 4, (rnd.nextDouble() - 0.3) * chargeR * 3, (rnd.nextDouble() - 0.5) * chargeR * 4);
                    VoidFx.lightning(p, from, out, 0.3 + chargeR * 0.06, VoidFx.TINT_VIOLET_WHITE, 3, VoidFx.BOLT_VIOLET);
                }
                if (tt % 9 == 0) DreadSounds.charge(level, eye, k);
                if (tt % 6 == 0) DreadSounds.spell(level, eye.x, eye.y, eye.z, SoundEvents.BEACON_AMBIENT, 1.5F, 0.6F + k);
            });
        }

        // 2. Fusion.
        MagicScheduler.later(charge, () -> {
            if (p.isRemoved() || p.serverLevel() != level) return;
            VoidFx.send(p, VoidFx.orb(VoidFx.RED, VoidFx.RUSH + VoidFx.CHARGED, redAt, fuseAt, chargeR, VoidFx.TINT_RED, fuse, VoidFx.MOVE | VoidFx.SHRINK));
            VoidFx.send(p, VoidFx.orb(VoidFx.BLUE, VoidFx.RUSH + VoidFx.CHARGED, blueAt, fuseAt, chargeR, VoidFx.TINT_BLUE, fuse, VoidFx.MOVE | VoidFx.SHRINK));
            VoidFx.send(p, VoidFx.billboard(VoidFx.SMOKE, rnd.nextInt(256), fuseAt.add(look.scale(chargeR * 3)), null, chargeR * 4,
                    0xB0000000 | 0x24082E, fuse + grow + 10, VoidFx.FADE_IN | VoidFx.FADE | VoidFx.GROW));
            for (int t = 0; t < fuse; t += 2) {
                MagicScheduler.later(t, () -> VoidFx.lightning(p, redAt.add(fuseAt.subtract(redAt).scale(0.5)),
                        blueAt.add(fuseAt.subtract(blueAt).scale(0.5)), 0.6 + chargeR * 0.15, VoidFx.TINT_VIOLET_WHITE, 3, VoidFx.BOLT));
            }
            DreadSounds.spell(level, fuseAt.x, fuseAt.y, fuseAt.z, SoundEvents.PORTAL_TRIGGER, 3F, 0.5F);
        });
        MagicScheduler.later(charge + fuse, () -> {
            if (p.isRemoved() || p.serverLevel() != level) return;
            VoidFx.send(p, VoidFx.billboard(VoidFx.RAYS, rnd.nextInt(256), fuseAt, null, chargeR * 6, VoidFx.TINT_VIOLET_WHITE, 12, VoidFx.FADE));
            VoidFx.send(p, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), fuseAt, look, chargeR * 5, VoidFx.TINT_PURPLE, 14, VoidFx.GROW | VoidFx.FADE));
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, fuseAt.x, fuseAt.y, fuseAt.z, look.x, look.y, look.z,
                    (float) (chargeR * 7), VoidFx.TINT_PURPLE, 18, 50));
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_FLASH, fuseAt.x, fuseAt.y, fuseAt.z, 0, 0, 0, 0.8F, VoidFx.TINT_PURPLE, 6, 0));
            ImpactFrames.trigger(p, fuseAt);
            VoidFx.send(p, VoidFx.orb(VoidFx.PURPLE, VoidFx.UNSTABLE + 2, fuseAt, null, chargeR * 1.1, VoidFx.TINT_PURPLE, grow + 1, VoidFx.GROW | VoidFx.PULSE));
            VoidFx.send(p, VoidFx.billboard(VoidFx.VORTEX, rnd.nextInt(256), fuseAt, null, chargeR * 3.2, VoidFx.TINT_PURPLE, grow + 1, VoidFx.GROW | VoidFx.SPIN));
            DreadSounds.spell(level, fuseAt.x, fuseAt.y, fuseAt.z, SoundEvents.GENERIC_EXPLODE, 3F, 0.6F);
            DreadSounds.spell(level, fuseAt.x, fuseAt.y, fuseAt.z, SoundEvents.WARDEN_SONIC_CHARGE, 3F, 0.6F);
        });

        // 3. Release.
        MagicScheduler.later(charge + fuse + grow, () -> {
            if (p.isRemoved() || p.serverLevel() != level) return;
            release(p, level, el, fuseAt, look, r, range, damage);
        });
    }

    private static void release(ServerPlayer p, ServerLevel level, MagicElement el, Vec3 fuseAt, Vec3 dir, double r, double range,
                                double damage) {
        RandomSource rnd = p.getRandom();
        Vec3 start = fuseAt.add(dir.scale(r + 2.0));
        double speed = MagicRules.ERASURE_SPEED;
        int travel = (int) Math.ceil(range / speed);
        Vec3 end = start.add(dir.scale(travel * speed));

        // The sphere swells out of the fusion point and then sails on.
        VoidFx.send(p, VoidFx.orb(VoidFx.PURPLE, VoidFx.CHARGED, fuseAt, start, r, VoidFx.TINT_PURPLE, 6, VoidFx.MOVE | VoidFx.GROW));
        MagicScheduler.later(6, () -> {
            VoidFx.send(level, start, VoidFx.orb(VoidFx.PURPLE, VoidFx.CHARGED, start, end, r, VoidFx.TINT_PURPLE, travel, VoidFx.MOVE | VoidFx.LINEAR));
            VoidFx.send(level, start, VoidFx.billboard(VoidFx.VORTEX, rnd.nextInt(256), start, end, r * 2.3, VoidFx.TINT_PURPLE, travel,
                    VoidFx.MOVE | VoidFx.LINEAR | VoidFx.SPIN));
        });
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_FLASH, start.x, start.y, start.z, 0, 0, 0, 1.0F, VoidFx.TINT_PURPLE, 8, 0));
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_CINEMATIC, start.x + dir.x * range * 0.3, start.y + dir.y * range * 0.3,
                start.z + dir.z * range * 0.3, 0, 0, 0, (float) Math.max(r * 2.2, range * 0.3), el.edge, travel + 50, el.ordinal()));
        ImpactFrames.trigger(p, start);
        DreadSounds.release(level, fuseAt, el, DreadSounds.Tier.ULT);
        DreadSounds.spell(level, fuseAt.x, fuseAt.y, fuseAt.z, SoundEvents.WARDEN_SONIC_BOOM, 6F, 0.5F);

        BlockBlast.Stream carve = BlockBlast.stream(p, SPELL, start, el, MagicRules.BLAST_HARDNESS_ULTIMATE, MagicRules.BLAST_ULT_MAX_BLOCKS);
        Map<Integer, Long> lastHit = new HashMap<>();
        int chunkR = Math.max(2, (int) Math.ceil(r / 16.0) + 1);
        for (int t = 0; t <= travel; t++) {
            final int tt = t;
            MagicScheduler.later(6 + t, () -> {
                if (p.serverLevel() != level) return;
                Vec3 c0 = start.add(dir.scale(Math.max(0, tt - 1) * speed));
                Vec3 c1 = start.add(dir.scale(tt * speed));
                if (carve != null) {
                    if (tt % 8 == 0) carve.load(c1.add(dir.scale(48)), chunkR);
                    carve.add(crescent(level, c0, c1, r, tt == 0));
                }
                strike(p, level, el, c1, r, damage, lastHit);
                if (tt % 3 == 0) {
                    Vec3 o = new Vec3(rnd.nextDouble() - 0.5, rnd.nextDouble() - 0.5, rnd.nextDouble() - 0.5).scale(r * 1.2);
                    VoidFx.send(level, c1, VoidFx.billboard(VoidFx.SMOKE, rnd.nextInt(256), c1.add(o), null, r * 0.75, 0xA0000000 | 0x4A1670,
                            90, VoidFx.GROW | VoidFx.FADE));
                }
                if (tt % 10 == 0) DreadSounds.spell(level, c1.x, c1.y, c1.z, SoundEvents.WARDEN_SONIC_BOOM, (float) Math.max(3.0, r / 5), 0.45F);
                if (tt == travel) {
                    if (carve != null) carve.close();
                    pillar(p, level, el, c1, r, damage);
                }
            });
        }
    }

    /**
     * The blocks the sphere newly covers as it moves from {@code c0} to {@code c1}: inside the new sphere and not
     * the old one (all of it on the first step). Solved per column, so it costs the slab, not the cube.
     */
    private static List<BlockPos> crescent(ServerLevel level, Vec3 c0, Vec3 c1, double r, boolean first) {
        List<BlockPos> out = new ArrayList<>();
        int ri = (int) Math.ceil(r);
        int bx = (int) Math.floor(c1.x), bz = (int) Math.floor(c1.z);
        double r2 = r * r;
        int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight() - 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = bx - ri; x <= bx + ri; x++) {
            double dx1 = x + 0.5 - c1.x;
            for (int z = bz - ri; z <= bz + ri; z++) {
                double dz1 = z + 0.5 - c1.z;
                double h1 = r2 - dx1 * dx1 - dz1 * dz1;
                if (h1 <= 0) continue;
                double s1 = Math.sqrt(h1);
                int y0 = Math.max(minY, (int) Math.ceil(c1.y - s1 - 0.5)), y1 = Math.min(maxY, (int) Math.floor(c1.y + s1 - 0.5));
                double dx0 = x + 0.5 - c0.x, dz0 = z + 0.5 - c0.z;
                double h0 = first ? -1 : r2 - dx0 * dx0 - dz0 * dz0;
                double s0 = h0 > 0 ? Math.sqrt(h0) : -1;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                for (int y = y0; y <= y1; y++) {
                    if (s0 >= 0 && Math.abs(y + 0.5 - c0.y) <= s0) continue;
                    m.set(x, y, z);
                    if (!level.getBlockState(m).isAir()) out.add(m.immutable());
                }
            }
        }
        return out;
    }

    /** Hits everything in the sphere: creatures (weak ones erased), and loose things (items, falling blocks, shots) vanish. */
    private static void strike(ServerPlayer p, ServerLevel level, MagicElement el, Vec3 c, double r, double damage, Map<Integer, Long> lastHit) {
        long now = level.getGameTime();
        double r2 = r * r;
        for (Entity e : level.getEntities(p, new AABB(c, c).inflate(r))) {
            if (e.position().distanceToSqr(c) > r2 && e.getEyePosition().distanceToSqr(c) > r2) continue;
            if (e instanceof ItemEntity || e instanceof FallingBlockEntity || e instanceof ExperienceOrb
                    || (e instanceof Projectile && !(e instanceof SpellProjectileEntity))) {
                e.discard();
                continue;
            }
            if (!(e instanceof LivingEntity le) || !le.isAlive()) continue;
            Long last = lastHit.get(e.getId());
            if (last != null && now - last < MagicRules.ERASURE_HIT_EVERY) continue;
            lastHit.put(e.getId(), now);
            boolean weak = !(e instanceof Player) && le.getMaxHealth() <= MagicRules.ERASURE_ERASE_HEALTH && MagicDamage.canHit(p, le);
            ImpactFrames.onHit(p, le, MagicDamage.hit(p, le, damage, 40, el, null, HitJuice.Weight.FINISHER));
            if (weak && le.isAlive()) {
                le.kill();
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, le.getX(), le.getY() + le.getBbHeight() / 2, le.getZ(),
                        30, le.getBbWidth() / 2, le.getBbHeight() / 2, le.getBbWidth() / 2, 0.2);
            }
        }
    }

    /** The end: a purple pillar from the sky down towards bedrock, erasing a column; the land round it is blasted outward. */
    private static void pillar(ServerPlayer p, ServerLevel level, MagicElement el, Vec3 at, double r, double damage) {
        GodWandStrikes.pillar(p, SPELL, at, r, el, damage * 2, VoidFx.TINT_PURPLE);
    }
}
