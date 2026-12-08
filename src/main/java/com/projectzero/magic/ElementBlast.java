package com.projectzero.magic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Element terrain for every spell (owner, 2026-12-07: "that same scale and destructive capability to our
 * existing magics"). One place sizes every crater and trench by tier, level and catalyst, so the whole
 * spell list scales together against the benchmark (the Staff of Condensed Ruin's Grand Detonation).
 * The blast engine ({@link BlockBlast}) carves the hole and gives its floor the element: Sun glasses and
 * burns it, Frost ices it, Storm leaves fulgurite glass, Geomancy throws up spikes, Hex and Soul erase
 * without debris, Blight rots it. Every protection and per-spell gamerule of the blast engine applies.
 */
public final class ElementBlast {
    private ElementBlast() {}

    /** How big a spell's mark is: click bolt, mid spell, full-cast, ultimate. */
    public enum Tier { BOLT, MID, FULL, ULT }

    /** Crater radius for this tier at this level, on a wand or a staff. */
    public static double radius(int level, boolean wand, Tier t) {
        double base = switch (t) {
            case BOLT -> MagicRules.TERRAIN_BOLT_RADIUS;
            case MID -> MagicRules.TERRAIN_MID_RADIUS;
            case FULL -> MagicRules.TERRAIN_FULL_RADIUS;
            case ULT -> MagicRules.TERRAIN_ULT_RADIUS;
        };
        return base * MagicRules.terrainLevelFactor(level) * (wand ? MagicRules.WAND_SPELL_SCALE : 1.0);
    }

    public static double radius(CastContext c, Tier t) {
        return radius(c.level(), c.wand(), t);
    }

    /** For effects that outlive their cast (orbiting crowns, lingering gates): the caster's level, staff size. */
    public static double radius(ServerPlayer p, Tier t) {
        return radius(com.projectzero.leveling.LevelingService.get(p).level(), false, t);
    }

    /** Charged spells: a quick-cast leaves a bolt's crater, a full-cast a full-cast's, the tiers between in steps. */
    public static double charged(CastContext c) {
        return lerp(radius(c, Tier.BOLT), radius(c, Tier.FULL), charge(c));
    }

    /** 0 for a quick-cast, 1 for a full-cast (snap spells count as full). */
    public static double charge(CastContext c) {
        if (c.maxTier() <= 0) return 1.0;
        return Math.max(0, Math.min(1, c.tier() / (double) c.maxTier()));
    }

    /** Trench length of a beam or hold attack at this much charge (0-1). */
    public static double trenchLength(CastContext c, double charge) {
        return MagicRules.TERRAIN_TRENCH_LENGTH * MagicRules.terrainLevelFactor(c.level())
                * (c.wand() ? MagicRules.WAND_SPELL_SCALE : 1.0) * Math.max(0.25, charge);
    }

    public static double trenchRadius(CastContext c) {
        return Math.max(1.2, MagicRules.TERRAIN_TRENCH_RADIUS * MagicRules.terrainLevelFactor(c.level())
                * (c.wand() ? MagicRules.WAND_SPELL_SCALE : 1.0));
    }

    public static void crater(CastContext c, String spell, Vec3 at, double radius) {
        crater(c.player(), spell, at, radius, c.spec().element());
    }

    /** A crater of the element; past a normal spell's cap it is carved as an ultimate (harder blocks, bigger caps). */
    public static void crater(ServerPlayer p, String spell, Vec3 at, double radius, MagicElement el) {
        if (radius < 0.8) return;
        boolean ult = radius > MagicRules.TERRAIN_FULL_RADIUS * 1.3;
        if (el == MagicElement.STORM && BlockBlast.enabled(p.serverLevel(), spell)) bolt(p.serverLevel(), at);
        DreadSounds.release(p.serverLevel(), at, el, DreadSounds.tierOf(radius));
        if (ult) UltimateSequence.landed(p, at);
        BlockBlast.crater(p, spell, at, radius, el, ult ? MagicRules.BLAST_HARDNESS_ULTIMATE : MagicRules.BLAST_HARDNESS,
                ult ? MagicRules.BLAST_ULT_MAX_RADIUS : MagicRules.BLAST_MAX_RADIUS,
                ult ? MagicRules.BLAST_ULT_MAX_BLOCKS : MagicRules.BLAST_MAX_BLOCKS, false);
    }

    /** A trench bored from {@code from} along {@code dir}. */
    public static void trench(CastContext c, String spell, Vec3 from, Vec3 dir, double length) {
        trench(c.player(), spell, from, dir, length, trenchRadius(c), c.spec().element());
    }

    public static void trench(ServerPlayer p, String spell, Vec3 from, Vec3 dir, double length, double radius, MagicElement el) {
        if (length < 1 || dir.lengthSqr() < 1.0E-6) return;
        BlockBlast.tunnel(p, spell, from, dir, length, radius, el, MagicRules.BLAST_HARDNESS);
    }

    /**
     * A held beam digs ahead of where it touches the ground, a short stretch at a time: sweep it to cut
     * a trench, hold it still to bore on. Call every tick of the channel.
     */
    public static void channelDig(CastContext c, String spell, int t, Vec3 from, Vec3 dir) {
        if (t % MagicRules.TERRAIN_CHANNEL_EVERY != 0) return;
        ServerLevel level = c.player().serverLevel();
        if (!BlockBlast.enabled(level, spell)) return;
        double reach = trenchLength(c, 1.0);
        Vec3 d = dir.normalize();
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(d.scale(reach)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, c.player()));
        if (hit.getType() == HitResult.Type.MISS) return;
        Vec3 at = hit.getLocation().subtract(d.scale(0.5));
        double left = reach - at.distanceTo(from);
        trench(c, spell, at, d, Math.min(MagicRules.TERRAIN_CHANNEL_DIG, left));
    }

    /** Where the caster's gaze meets the ground within {@code range}, or null. */
    public static Vec3 gazeHit(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = p.serverLevel().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    /**
     * Where the crosshair meets the world, out to {@code range} (virtually unlimited: the server's maxRange,
     * 256 by default). Walks the ray a chunk at a time and stops at the first chunk not loaded, so aiming
     * far never makes the server load or generate terrain mid-tick. Null on a miss.
     */
    public static Vec3 farHit(ServerPlayer p, double range) {
        return farHit(p, p.getEyePosition(), p.getLookAngle(), range);
    }

    /** {@link #farHit(ServerPlayer, double)} along any ray. */
    public static Vec3 farHit(ServerPlayer p, Vec3 eye, Vec3 dir, double range) {
        ServerLevel level = p.serverLevel();
        Vec3 d = dir.normalize();
        for (double s = 0; s < range; s += 16) {
            Vec3 a = eye.add(d.scale(s)), b = eye.add(d.scale(Math.min(range, s + 16)));
            if (!level.hasChunkAt(net.minecraft.core.BlockPos.containing(b))) return null;
            BlockHitResult hit = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) return hit.getLocation();
        }
        return null;
    }

    /** {@link #farHit}, or the end of the ray (or the last loaded point on it) on a miss. */
    public static Vec3 farAim(ServerPlayer p, double range) {
        Vec3 hit = farHit(p, range);
        if (hit != null) return hit;
        Vec3 eye = p.getEyePosition();
        Vec3 d = p.getLookAngle().normalize();
        double s = 0;
        while (s + 16 <= range && p.serverLevel().hasChunkAt(net.minecraft.core.BlockPos.containing(eye.add(d.scale(s + 16))))) s += 16;
        return eye.add(d.scale(Math.max(16, s)));
    }

    /** A visual-only lightning bolt (no fire): Storm craters are struck before they are carved. */
    static void bolt(ServerLevel level, Vec3 at) {
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(level);
        if (b == null) return;
        b.moveTo(at.x, at.y, at.z);
        b.setVisualOnly(true);
        level.addFreshEntity(b);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
