package com.projectzero.magic;

import com.projectzero.config.ServerConfig;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The destruction of God Wand's showcase spells on ours (owner, 2026-12-07: "I want the destruction shown in
 * those screenshots to the appropriate spells"). Drawn with God Wand's shader (ported with permission) where it
 * fits. Every carve goes through {@link BlockBlast}: gamerules, protections and the block budget apply.
 * <ul>
 *   <li>{@link #skyDrill}: Spiral Drill's full cast. A giant spinning cone descends out of sky rings and bores a
 *       rifled spiral shaft deep into the ground, throwing debris round in a spiral, and blasts the bottom.</li>
 *   <li>{@link #rift}: Zero Point. A black rift tears open in the sky, a thin beam marks the target, then the rift
 *       devours a column under it and erases a wide area (the ground is sucked up into it).</li>
 *   <li>{@link #pillar}: a pillar of erasure from the sky down towards bedrock with the land blasted outward
 *       (Erasure's end, Starheart Nova's detonation).</li>
 *   <li>{@link #fissure}: a long crack gouged into the ground (golden blades landing).</li>
 *   <li>{@link #meteor}: Stone Cannon's charged boulder lands as a meteor strike.</li>
 * </ul>
 */
public final class GodWandStrikes {
    private GodWandStrikes() {}

    // ================= Sky drill =================

    public static void skyDrill(CastContext c, Vec3 target, double dmg) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        RandomSource rnd = level.getRandom();
        double coneR = Math.max(2.5, ElementBlast.radius(c, ElementBlast.Tier.MID) * MagicRules.DRILL_CONE_RADIUS);
        int coneLen = (int) Math.min(255, coneR * MagicRules.DRILL_CONE_LENGTH);
        double depth = MagicRules.DRILL_DEPTH * MagicRules.terrainLevelFactor(c.level()) * (c.wand() ? MagicRules.WAND_SPELL_SCALE : 1.0);
        double skyY = target.y + MagicRules.ULT_SKY_HEIGHT + coneLen;
        int desc = MagicRules.DRILL_DESCEND_TICKS, bore = MagicRules.DRILL_BORE_TICKS;
        int tint = el.edge;
        Vec3 sky = new Vec3(target.x, skyY, target.z), ground = target, bottom = target.add(0, -depth, 0);
        // Rings in the sky that the cone comes out of.
        for (int i = 0; i < 3; i++) {
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SKY, target.x, skyY - coneLen * 0.3 + i * 5, target.z, 0, 0, 0,
                    (float) (coneR * (1.4 + 0.5 * i)), tint, desc + bore + 30, el.ordinal()));
        }
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_CINEMATIC, target.x, target.y, target.z, 0, 0, 0,
                (float) Math.max(coneR * 3, 30), tint, desc + bore + 30, el.ordinal()));
        VoidFx.send(level, target, VoidFx.cone(VoidFx.FLOW, sky, ground, coneR, coneLen, tint, desc, VoidFx.GROW));
        VoidFx.send(level, target, VoidFx.cone(VoidFx.PLASMA, sky, ground, coneR * 0.92, coneLen, 0xD0000000 | 0x6A5236, desc, VoidFx.GROW));
        DreadSounds.windup(level, target, coneR * 6);
        MagicScheduler.later(desc, () -> {
            if (p.serverLevel() != level) return;
            VoidFx.send(level, target, VoidFx.cone(VoidFx.FLOW, ground, bottom, coneR, coneLen, tint, bore + 4, VoidFx.LINEAR | VoidFx.FADE));
            VoidFx.send(level, target, VoidFx.cone(VoidFx.PLASMA, ground, bottom, coneR * 0.92, coneLen, 0xD0000000 | 0x6A5236, bore + 4,
                    VoidFx.LINEAR | VoidFx.FADE));
            VoidFx.send(level, target, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), target.add(0, 0.5, 0), new Vec3(0, 1, 0), coneR * 2.5, tint, 20,
                    VoidFx.GROW | VoidFx.FADE));
            ImpactFrames.trigger(p, target);
            DreadSounds.release(level, target, el, DreadSounds.Tier.FULL);
        });
        BlockBlast.Stream carve = BlockBlast.stream(p, "spiralDrill", target, el, MagicRules.BLAST_HARDNESS_ULTIMATE, MagicRules.BLAST_ULT_MAX_BLOCKS);
        List<Integer> states = new ArrayList<>();
        double shaftR = coneR * MagicRules.DRILL_SHAFT;
        for (int t = 0; t <= bore; t++) {
            final int tt = t;
            MagicScheduler.later(desc + t, () -> {
                if (p.serverLevel() != level) return;
                double y0 = target.y + 2 - depth * Math.max(0, tt - 1) / bore, y1 = target.y - depth * tt / (double) bore;
                if (tt == 0) y0 = target.y + coneR;
                if (carve != null) {
                    List<BlockPos> layer = new ArrayList<>();
                    int ri = (int) Math.ceil(shaftR * 1.3);
                    for (int y = (int) Math.floor(y0); y >= (int) Math.floor(y1); y--) {
                        for (int dx = -ri; dx <= ri; dx++) {
                            for (int dz = -ri; dz <= ri; dz++) {
                                double ang = Math.atan2(dz, dx);
                                // Rifled walls: three spiral grooves that turn as the shaft goes down.
                                double wall = shaftR * (1.0 + MagicRules.DRILL_RIFLING * Math.sin(ang * 3 + y * 0.35));
                                if (dx * dx + dz * dz > wall * wall) continue;
                                BlockPos b = BlockPos.containing(target.x + dx, y, target.z + dz);
                                BlockState st = level.getBlockState(b);
                                if (st.isAir()) continue;
                                layer.add(b);
                                if (states.size() < 64 && st.getFluidState().isEmpty() && rnd.nextInt(20) == 0) states.add(Block.getId(st));
                            }
                        }
                    }
                    carve.add(layer);
                    if (tt == bore) carve.close();
                }
                // Debris thrown up round the mouth in a spiral.
                if (tt % 2 == 0 && !states.isEmpty()) {
                    for (int k = 0; k < 6; k++) {
                        double a = tt * 0.5 + k * Math.PI / 3;
                        Vec3 at = new Vec3(target.x + Math.cos(a) * shaftR, target.y + 0.5, target.z + Math.sin(a) * shaftR);
                        Vec3 tangent = new Vec3(-Math.sin(a), 0, Math.cos(a));
                        Vec3 v = tangent.scale(0.6 + rnd.nextDouble() * 0.5).add(Math.cos(a) * 0.25, 0.7 + rnd.nextDouble() * 0.6, Math.sin(a) * 0.25);
                        ModNetwork.sendNear(level, BlockPos.containing(at), new SpellFxPacket(SpellFxPacket.KIND_DEBRIS, at.x, at.y, at.z, v.x, v.y, v.z,
                                0.5F + rnd.nextFloat() * 0.5F, 0, 40 + rnd.nextInt(20), states.get(rnd.nextInt(states.size()))));
                    }
                }
                Vec3 tip = new Vec3(target.x, y1, target.z);
                if (tt % 5 == 0) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(tip, tip).inflate(shaftR * 1.5, coneLen, shaftR * 1.5),
                            e -> MagicDamage.canHit(p, e))) {
                        ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * 0.4, 10, el, null, HitJuice.Weight.HEAVY));
                    }
                    DreadSounds.spell(level, target.x, target.y, target.z, SoundEvents.GRINDSTONE_USE, 4F, 0.5F);
                }
                if (tt == bore) {
                    ElementBlast.crater(p, "spiralDrill", tip, ElementBlast.radius(c, ElementBlast.Tier.FULL) * MagicRules.DRILL_BOTTOM_CRATER, el);
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(tip, tip).inflate(coneR * 3), e -> MagicDamage.canHit(p, e))) {
                        ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 30, el, null, HitJuice.Weight.FINISHER));
                    }
                }
            });
        }
    }

    // ================= Sky rift =================

    /** Zero Point: a black rift over {@code center}; after {@code delay} it devours a column and erases radius {@code r}. */
    public static void rift(ServerPlayer p, Vec3 center, double r, MagicElement el, double dmg, int delay) {
        ServerLevel level = p.serverLevel();
        RandomSource rnd = level.getRandom();
        double h = MagicRules.ULT_SKY_HEIGHT + r * MagicRules.RIFT_HEIGHT_PER_RADIUS;
        Vec3 at = center.add(0, h, 0);
        double len = Math.max(12, r * MagicRules.RIFT_LENGTH);
        double ang = rnd.nextDouble() * Math.PI;
        Vec3 along = new Vec3(Math.cos(ang), 0, Math.sin(ang)).scale(len / 2);
        int life = delay + MagicRules.RIFT_DEVOUR_TICKS + 30;
        // The tear: deep space in a slit with a pink rim, a dark swirl behind it.
        VoidFx.send(level, at, VoidFx.billboard(VoidFx.VORTEX, rnd.nextInt(256), at, null, len * 0.55, 0xE0000000 | 0x14061E, life, VoidFx.GROW | VoidFx.SPIN));
        VoidFx.send(level, at, VoidFx.strip(VoidFx.GALAXY, rnd.nextInt(256), at.subtract(along), at.add(along), len * 0.32, VoidFx.TINT_PURPLE, life,
                VoidFx.GROW | VoidFx.FADE));
        for (int s = -1; s <= 1; s += 2) {
            Vec3 edge = new Vec3(-along.z, 0, along.x).normalize().scale(len * 0.13 * s);
            VoidFx.send(level, at, VoidFx.strip(VoidFx.FLOW, rnd.nextInt(256), at.subtract(along).add(edge.scale(0.3)), at.add(along).add(edge),
                    len * 0.05, VoidFx.TINT_PINK, life, VoidFx.GROW | VoidFx.FADE));
        }
        // A thin beam from the rift marks the target.
        VoidFx.send(level, center, VoidFx.strip(VoidFx.FLOW, rnd.nextInt(256), at, center, 0.8, VoidFx.TINT_PINK, delay, VoidFx.FADE_IN));
        DreadSounds.spell(level, at.x, at.y, at.z, SoundEvents.END_PORTAL_SPAWN, 8F, 0.4F);
        for (int t = 0; t < delay; t += 20) {
            MagicScheduler.later(t, () -> DreadSounds.spell(level, at.x, at.y, at.z, SoundEvents.PORTAL_AMBIENT, 8F, 0.35F));
        }
        MagicScheduler.later(delay, () -> {
            if (p.serverLevel() != level) return;
            int devour = MagicRules.RIFT_DEVOUR_TICKS;
            double colR = r * MagicRules.RIFT_COLUMN;
            Vec3 low = center.add(0, -MagicRules.ERASURE_PILLAR_DEPTH, 0);
            VoidFx.send(level, center, VoidFx.strip(VoidFx.GALAXY, rnd.nextInt(256), low, at, colR * 2.2, VoidFx.TINT_PURPLE, devour + 20, VoidFx.GROW | VoidFx.FADE));
            VoidFx.send(level, center, VoidFx.strip(VoidFx.FLOW, rnd.nextInt(256), low, at, colR * 0.8, VoidFx.TINT_PINK, devour + 20, VoidFx.GROW | VoidFx.FADE));
            VoidFx.send(level, center, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), center.add(0, 0.5, 0), new Vec3(0, 1, 0), r * 1.8, VoidFx.TINT_PINK, 30,
                    VoidFx.GROW | VoidFx.FADE));
            for (ServerPlayer near : level.players()) {
                if (near.distanceToSqr(center) < 200 * 200) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                        center.x, center.y, center.z, 0, 0, 0, 1.0F, 0x000000, 10, 0));
            }
            ImpactFrames.trigger(p, center);
            DreadSounds.release(level, center, el, DreadSounds.Tier.ULT);
            column(p, "zeroPoint", center, colR, MagicRules.ERASURE_PILLAR_DEPTH, el);
            // The ground is sucked up into the rift.
            UltimateSequence.landed(p, center);
            BlockBlast.crater(p, "zeroPoint", center, r, el, MagicRules.BLAST_HARDNESS_ULTIMATE, MagicRules.BLAST_ULT_MAX_RADIUS,
                    MagicRules.BLAST_ULT_MAX_BLOCKS, true);
            for (LivingEntity e : Ultimates.victims(p, center, r * 1.2, 40)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 30.0, el, null, HitJuice.Weight.FINISHER));
                e.setDeltaMovement(e.getDeltaMovement().add(0, 1.2, 0).add(center.subtract(e.position()).normalize().scale(0.6)));
                e.hurtMarked = true;
            }
        });
    }

    // ================= Pillar =================

    /** A pillar of erasure at {@code at}: from the sky down towards bedrock, the land round it blasted outward. */
    public static void pillar(ServerPlayer p, String spell, Vec3 at, double r, MagicElement el, double dmg, int tint) {
        ServerLevel level = p.serverLevel();
        RandomSource rnd = level.getRandom();
        double top = at.y + MagicRules.ERASURE_PILLAR_HEIGHT;
        double bottom = Math.max(level.getMinBuildHeight() + 6, at.y - MagicRules.ERASURE_PILLAR_DEPTH);
        Vec3 lo = new Vec3(at.x, bottom, at.z), hi = new Vec3(at.x, top, at.z);
        int life = MagicRules.ERASURE_PILLAR_TICKS;
        VoidFx.send(level, at, VoidFx.strip(VoidFx.PLASMA, rnd.nextInt(256), lo, hi, r * 1.3, tint, life, VoidFx.GROW | VoidFx.FADE));
        VoidFx.send(level, at, VoidFx.strip(VoidFx.FLOW, rnd.nextInt(256), lo, hi, r * 0.55, VoidFx.TINT_VIOLET_WHITE, life, VoidFx.GROW | VoidFx.FADE));
        VoidFx.send(level, at, VoidFx.strip(VoidFx.FLOW, rnd.nextInt(256), hi, lo, r * 0.3, VoidFx.TINT_PINK, life, VoidFx.GROW | VoidFx.FADE));
        VoidFx.send(level, at, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), at, new Vec3(0, 1, 0), r * 3.0, tint, 30, VoidFx.GROW | VoidFx.FADE));
        VoidFx.send(level, at, VoidFx.billboard(VoidFx.RAYS, rnd.nextInt(256), at, null, r * 3.5, VoidFx.TINT_VIOLET_WHITE, 16, VoidFx.FADE));
        for (int i = 0; i < 14; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = r * (0.8 + rnd.nextDouble() * 1.6);
            Vec3 s = at.add(Math.cos(a) * d, rnd.nextDouble() * r * 0.6, Math.sin(a) * d);
            VoidFx.send(level, at, VoidFx.billboard(VoidFx.SMOKE, rnd.nextInt(256), s, null, r * 0.9, 0xB0000000 | 0x3A1060, life + 40,
                    VoidFx.GROW | VoidFx.FADE));
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, at.x, at.y, at.z, 0, 1, 0, (float) (r * 3.5), tint, 40, 100));
        for (ServerPlayer near : level.players()) {
            if (near.distanceToSqr(at) < 256 * 256) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                    at.x, at.y, at.z, 0, 0, 0, 1.0F, tint, 8, 0));
        }
        ImpactFrames.trigger(p, at);
        DreadSounds.release(level, at, el, DreadSounds.Tier.ULT);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r * 1.6), e -> MagicDamage.canHit(p, e))) {
            ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 40, el, null, HitJuice.Weight.FINISHER));
        }
        column(p, spell, at, r * MagicRules.ERASURE_PILLAR_RADIUS_FACTOR, at.y - bottom, el);
        BlockBlast.crater(p, spell, at, r * MagicRules.ERASURE_END_CRATER_FACTOR, el, MagicRules.BLAST_HARDNESS_ULTIMATE,
                MagicRules.BLAST_ULT_MAX_RADIUS, MagicRules.BLAST_ULT_MAX_BLOCKS, false);
    }

    /** Erases a vertical column of radius {@code cr} from {@code at} down {@code depth} blocks (never below bedrock level). */
    public static void column(ServerPlayer p, String spell, Vec3 at, double cr, double depth, MagicElement el) {
        ServerLevel level = p.serverLevel();
        BlockBlast.Stream col = BlockBlast.stream(p, spell, at, el, MagicRules.BLAST_HARDNESS_ULTIMATE, MagicRules.BLAST_ULT_MAX_BLOCKS);
        if (col == null) return;
        int bottom = (int) Math.max(level.getMinBuildHeight() + 6, at.y - depth);
        int ci = (int) Math.ceil(cr);
        List<BlockPos> list = new ArrayList<>();
        for (int y = (int) Math.floor(at.y + cr); y >= bottom; y--) {
            for (int dx = -ci; dx <= ci; dx++) {
                for (int dz = -ci; dz <= ci; dz++) {
                    if (dx * dx + dz * dz > cr * cr) continue;
                    list.add(new BlockPos((int) Math.floor(at.x) + dx, y, (int) Math.floor(at.z) + dz));
                }
            }
        }
        col.add(list);
        col.close();
    }

    // ================= Fissure =================

    /**
     * A crack gouged into the ground from {@code at} along {@code dir} (flattened): narrow and deep in the
     * middle, tapering at both ends, wandering a little.
     */
    public static void fissure(ServerPlayer p, String spell, Vec3 at, Vec3 dir, double length, double width, double depth, MagicElement el) {
        ServerLevel level = p.serverLevel();
        if (!BlockBlast.enabled(level, spell)) return;
        Vec3 d = new Vec3(dir.x, 0, dir.z);
        if (d.lengthSqr() < 1.0E-4) d = new Vec3(1, 0, 0);
        d = d.normalize();
        Vec3 side = new Vec3(-d.z, 0, d.x);
        RandomSource rnd = level.getRandom();
        double wander = 0;
        BlockBlast.Stream s = BlockBlast.stream(p, spell, at, el, MagicRules.BLAST_HARDNESS, MagicRules.BLAST_MAX_BLOCKS);
        if (s == null) return;
        java.util.LinkedHashSet<BlockPos> set = new java.util.LinkedHashSet<>();
        double start = -length * 0.15;
        for (double t = start; t <= length; t += 0.7) {
            double f = (t - start) / (length - start);
            double taper = Math.sin(Math.PI * f);
            wander += (rnd.nextDouble() - 0.5) * 0.35;
            wander = Math.max(-length * 0.04, Math.min(length * 0.04, wander));
            Vec3 c = at.add(d.scale(t)).add(side.scale(wander));
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(c.x), (int) Math.floor(c.z));
            if (Math.abs(top - at.y) > depth + 6) continue;
            double w = Math.max(0.6, width * taper);
            double dd = Math.max(1, depth * taper);
            for (double o = -w; o <= w; o += 0.7) {
                Vec3 q = c.add(side.scale(o));
                double edge = 1 - Math.abs(o) / (w + 0.01);
                int bottom = (int) Math.floor(top - dd * (0.4 + 0.6 * edge));
                for (int y = top; y >= bottom; y--) set.add(BlockPos.containing(q.x, y, q.z));
            }
        }
        s.add(set);
        s.close();
    }

    // ================= Meteor =================

    /** Stone Cannon's charged boulder lands: a meteor strike crater of {@code radius} with flash, shockwave and frames. */
    public static void meteor(ServerPlayer p, Vec3 at, double radius, MagicElement el, double dmg, int groundState) {
        ServerLevel level = p.serverLevel();
        RandomSource rnd = level.getRandom();
        VoidFx.send(level, at, VoidFx.billboard(VoidFx.RAYS, rnd.nextInt(256), at, null, radius * 1.6, 0xFFE0B0, 12, VoidFx.FADE));
        VoidFx.send(level, at, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), at.add(0, 0.4, 0), new Vec3(0, 1, 0), radius * 2.2, 0xFFB060, 22,
                VoidFx.GROW | VoidFx.FADE));
        for (int i = 0; i < 8; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = radius * (0.3 + rnd.nextDouble() * 0.9);
            VoidFx.send(level, at, VoidFx.billboard(VoidFx.SMOKE, rnd.nextInt(256), at.add(Math.cos(a) * d, 1 + rnd.nextDouble() * radius * 0.3, Math.sin(a) * d),
                    null, radius * 0.5, 0xC0000000 | 0x4A4038, 90, VoidFx.GROW | VoidFx.FADE));
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, at.x, at.y + 0.3, at.z, 0, 1, 0, (float) (radius * 2.4), 0xFFB060, 26, 60));
        for (ServerPlayer near : level.players()) {
            if (near.distanceToSqr(at) < 96 * 96) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                    at.x, at.y, at.z, 0, 0, 0, 0.7F, 0xFFE0B0, 6, 0));
        }
        if (groundState > 0) {
            for (int i = 0; i < Math.min(120, ServerConfig.maxDebris() / 10); i++) {
                Vec3 v = new Vec3(rnd.nextGaussian() * 0.5, 0.6 + rnd.nextDouble() * 0.9, rnd.nextGaussian() * 0.5);
                ModNetwork.sendNear(level, BlockPos.containing(at), new SpellFxPacket(SpellFxPacket.KIND_DEBRIS, at.x, at.y + 1, at.z, v.x, v.y, v.z,
                        0.4F + rnd.nextFloat() * 0.6F, 0, 40 + rnd.nextInt(30), groundState));
            }
        }
        ImpactFrames.trigger(p, at);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius * 1.2), e -> MagicDamage.canHit(p, e))) {
            ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 20, el, null, HitJuice.Weight.FINISHER));
            Vec3 out = e.position().subtract(at);
            out = out.lengthSqr() < 1.0E-3 ? new Vec3(0, 1, 0) : out.normalize();
            e.push(out.x * 1.6, 0.9, out.z * 1.6);
            e.hurtMarked = true;
        }
        ElementBlast.crater(p, "stoneCannon", at, radius, el);
    }
}
