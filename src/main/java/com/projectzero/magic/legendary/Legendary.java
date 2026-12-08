package com.projectzero.magic.legendary;

import com.projectzero.magic.DreadSounds;

import com.projectzero.magic.BlockBlast;
import com.projectzero.magic.ImpactFrames;
import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.MagicScheduler;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shared moves of the legendary items (owner, 2026-12-06: our own legendary weapons at the scale of
 * the reference mods). Every hit goes through {@link MagicDamage} (affinities, PvP rules, hit juice)
 * and every block broken through {@link BlockBlast} (gamerule {@code projectzero:magicTerrain.legendary}).
 */
public final class Legendary {
    private Legendary() {}

    public static final String TERRAIN = "legendary";

    /** What the crosshair is on (blocks), up to {@code range}. */
    public static Vec3 aim(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        BlockHitResult hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    /** Living things along a line, nearest first. */
    public static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double width, int max) {
        List<Map.Entry<LivingEntity, Double>> found = new ArrayList<>();
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width + 1),
                e -> MagicDamage.canHit(p, e))) {
            var clip = e.getBoundingBox().inflate(width).clip(from, to);
            if (clip.isPresent()) found.add(Map.entry(e, from.distanceToSqr(clip.get())));
        }
        found.sort(Map.Entry.comparingByValue());
        List<LivingEntity> out = new ArrayList<>();
        for (var e : found) {
            if (out.size() >= max) break;
            out.add(e.getKey());
        }
        return out;
    }

    public static List<LivingEntity> around(ServerPlayer p, Vec3 c, double r) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> MagicDamage.canHit(p, e) && e.distanceToSqr(c) <= r * r);
    }

    /** A wide beam that cuts a trench and hits everything on its line (Lakelight's surge, Stormspire's bolt). */
    public static void beam(ServerPlayer p, Vec3 from, Vec3 to, double width, double dmg, MagicElement el, int rgb,
                            boolean undeadBonus, double trench) {
        boolean any = false;
        for (LivingEntity e : line(p, from, to, width, 32)) {
            double d = undeadBonus && e.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD) ? dmg * 2 : dmg;
            boolean landed = MagicDamage.hit(p, e, d, 20, el, null, HitJuice.Weight.FINISHER);
            if (landed && !any) {
                ImpactFrames.onHit(p, e, true);
                any = true;
            }
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, to.x, to.y, to.z,
                (float) (width * 2.2), rgb, 22, 3));
        if (trench > 0) {
            Vec3 dir = to.subtract(from).normalize();
            BlockBlast.tunnel(p, TERRAIN, from.add(dir.scale(2)), dir, from.distanceTo(to), trench, el, MagicRules.BLAST_HARDNESS);
        }
    }

    /**
     * A legendary beam held past its first surge swells like the Ruin Beam (owner 2026-12-07): thin for
     * 35 ticks, then wider each tick up to radius 35 at level 200, boring all it touches.
     */
    public static void holdBeam(ServerPlayer p, int held, double start, double dmg, MagicElement el, int rgb) {
        if (held < 2) return;
        double r = com.projectzero.magic.SwellBeam.radius(MagicRules.level(p), false, held, start);
        Vec3 from = p.getEyePosition().add(0, -0.3, 0).add(p.getLookAngle().scale(1.2));
        com.projectzero.magic.SwellBeam.tick(p, TERRAIN, held, from, p.getLookAngle(), r, el, rgb, dmg, true);
        if (held % 20 == 0) {
            com.projectzero.magic.DreadSounds.play(p.serverLevel(), from, com.projectzero.magic.DreadSounds.element(el), (float) (1.5 + r * 0.2), 0.8F);
        }
    }

    /** A pillar of light out of the sky onto {@code at}, after {@code delay} ticks. */
    public static void pillar(ServerPlayer p, Vec3 at, int delay, double r, double dmg, MagicElement el) {
        ServerLevel level = p.serverLevel();
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, at.x, at.y + 0.1, at.z, 0, 0, 0,
                (float) r, el.edge, delay + 6, (int) (r * 100)));
        MagicScheduler.later(delay, () -> {
            if (p.serverLevel() != level) return;
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, at.x, at.y + 60, at.z, at.x, at.y, at.z,
                    (float) (r * 1.4), 0xFFF6D0, 16, 3));
            for (LivingEntity e : around(p, at, r + 0.5)) {
                double d = e.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD) ? dmg * 2 : dmg;
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, d, 14, el, null, HitJuice.Weight.HEAVY));
            }
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1, at.z, 40, r * 0.4, 2.0, r * 0.4, 0.08);
            DreadSounds.spell(level, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.6F);
            DreadSounds.spell(level, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 1.2F);
            BlockBlast.crater(p, TERRAIN, at, r * 0.6, el, MagicRules.BLAST_HARDNESS);
        });
    }
}
