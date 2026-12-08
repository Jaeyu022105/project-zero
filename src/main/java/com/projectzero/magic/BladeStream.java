package com.projectzero.magic;

import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * A minigun of conjured blades (owner, 2026-12-07: "I want the swords to continuously shoot out
 * transitioning like a minigun with the tip of the blade pointed at the target"). Used by Hanging Armory,
 * Thousand-Blade Gate and Blade Rain.
 * <ul>
 *   <li>Blades come one after another from spawn points that rotate through the array, so it reads as a
 *       rolling barrage.</li>
 *   <li>The fire rate spins up from 4 a second to {@link #maxRate} (30 a second at level 200) over 1.5 s
 *       and winds down over the last 0.75 s.</li>
 *   <li>Each blade appears with a glint, turns in place to point its tip at where the target will be, holds
 *       a few ticks, then launches tip first; in flight it faces along its velocity.</li>
 *   <li>Where it hits it stays stuck in, tip first, for a moment, then is gone.</li>
 *   <li>The barrage cap applies, and only about 48 blades of a stream carve a crater.</li>
 * </ul>
 */
public final class BladeStream {
    private BladeStream() {}

    /**
     * @param slots    spawn point {@code i} (called with 0, 1, 2...; cycle through your array)
     * @param aim      where to aim when no foe is in the crosshair (null: the crosshair spot)
     * @param stop     ends the stream early (it winds down)
     * @param onEnd    run once when the stream ends
     */
    public record Spec(ServerPlayer caster, MagicElement el, String spell, int ticks, int maxShots, double damage,
                       float size, boolean gold, IntFunction<Vec3> slots, Supplier<Vec3> aim, BooleanSupplier stop,
                       Runnable onEnd) {}

    private record Held(SpellProjectileEntity blade, long launchAt) {}

    /** Blades a second at full spin for this caster level. */
    public static double maxRate(int level) {
        double k = (MagicRules.terrainLevelFactor(level) - 0.35) / 0.65;
        return MagicRules.BLADE_STREAM_START_RATE + (MagicRules.BLADE_STREAM_MAX_RATE - MagicRules.BLADE_STREAM_START_RATE) * k;
    }

    public static void run(Spec s) {
        ServerPlayer p = s.caster();
        ServerLevel level = p.serverLevel();
        RandomSource rnd = level.getRandom();
        int lvl = MagicRules.level(p);
        double top = maxRate(lvl);
        int carveEvery = MagicRules.carveEvery(s.maxShots());
        double crater = ElementBlast.radius(p, ElementBlast.Tier.BOLT) * 0.6;
        List<Held> held = new ArrayList<>();
        double[] acc = {0};
        int[] shots = {0};
        // Golden gates gouge fissures where their carving blades land (God Wand's 160 blocks at full).
        boolean fissures = "thousandBlades".equals(s.spell()) || "hangingArmory".equals(s.spell());
        int[] cracks = {0};
        double crackK = MagicRules.terrainLevelFactor(lvl);
        int[] stopAt = {s.ticks()};
        boolean[] ended = {false};
        for (int t = 0; t <= s.ticks() + MagicRules.BLADE_STREAM_HOLD_TICKS + 1; t++) {
            final int tick = t;
            MagicScheduler.later(t, () -> {
                if (ended[0]) return;
                if (!p.isAlive() || p.serverLevel() != level) {
                    finish(held, s, ended);
                    return;
                }
                if (tick < stopAt[0] && tick > 20 && s.stop() != null && s.stop().getAsBoolean()) {
                    stopAt[0] = Math.min(stopAt[0], tick + MagicRules.BLADE_STREAM_WIND_DOWN);
                }
                Vec3 aim = aim(p, s);
                // Spin up, then wind down at the end.
                if (tick < stopAt[0] && shots[0] < s.maxShots()) {
                    double rate = Math.min(top, MagicRules.BLADE_STREAM_START_RATE
                            + (top - MagicRules.BLADE_STREAM_START_RATE) * tick / (double) MagicRules.BLADE_STREAM_SPIN_UP);
                    int left = stopAt[0] - tick;
                    if (left < MagicRules.BLADE_STREAM_WIND_DOWN) rate *= Math.max(0.15, left / (double) MagicRules.BLADE_STREAM_WIND_DOWN);
                    acc[0] += rate / 20.0;
                    while (acc[0] >= 1 && shots[0] < s.maxShots()) {
                        acc[0] -= 1;
                        Vec3 at = s.slots().apply(shots[0]);
                        boolean carves = shots[0] % carveEvery == 0;
                        shots[0]++;
                        SpellProjectileEntity b = SpellProjectileEntity.create(level, p, s.el(), s.size(), (float) s.damage(), 4F, 1, 80)
                                .kind(SpellProjectileEntity.KIND_WEAPON)
                                .model(s.gold() ? SpellProjectileEntity.GOLD_BLADE_MODEL + rnd.nextInt(3) : rnd.nextInt(64))
                                .hold(true);
                        if (carves) b.terrain(s.spell(), crater);
                        if (carves && fissures && cracks[0] < MagicRules.FISSURE_MAX_PER_STREAM) {
                            cracks[0]++;
                            Vec3 from = at;
                            b.onImpact(e -> {
                                embed(e);
                                double len = MagicRules.FISSURE_LENGTH * crackK * (0.45 + 0.55 * rnd.nextDouble());
                                GodWandStrikes.fissure(p, s.spell(), e.position(), e.position().subtract(from), len,
                                        MagicRules.FISSURE_WIDTH * crackK, MagicRules.FISSURE_DEPTH * crackK, s.el());
                            });
                        } else {
                            b.onImpact(BladeStream::embed);
                        }
                        b.setPos(at);
                        face(b, aim.subtract(at));
                        b.yRotO = b.getYRot();
                        b.xRotO = b.getXRot();
                        level.addFreshEntity(b);
                        // The glint as it appears.
                        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_CONJURE, at.x, at.y, at.z,
                                aim.x - at.x, aim.y - at.y, aim.z - at.z, 0.45F * s.size(), s.el().edge, 10,
                                s.el().ordinal() | (2 << 4) | (p.getId() << 8)));
                        level.sendParticles(Fx.glow(s.el().core, 1.6F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
                        if (s.gold()) {
                            // A golden ripple in the air where it comes through (God Wand's gate).
                            VoidFx.send(level, at, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), at, aim.subtract(at), 0.9 * s.size(),
                                    0xFFC83C, 12, VoidFx.GROW | VoidFx.FADE));
                            VoidFx.send(level, at, VoidFx.disc(VoidFx.RING, rnd.nextInt(256), at, aim.subtract(at), 0.6 * s.size(),
                                    0xFFE9A0, 10, VoidFx.GROW | VoidFx.FADE | VoidFx.SPIN));
                        }
                        held.add(new Held(b, level.getGameTime() + MagicRules.BLADE_STREAM_HOLD_TICKS));
                    }
                }
                // Turn the waiting blades to the target, then let them go tip first.
                long now = level.getGameTime();
                for (int i = held.size() - 1; i >= 0; i--) {
                    Held h = held.get(i);
                    SpellProjectileEntity b = h.blade();
                    if (!b.isAlive()) {
                        held.remove(i);
                        continue;
                    }
                    Vec3 dir = aim.subtract(b.position());
                    face(b, dir);
                    if (now >= h.launchAt()) {
                        b.launch(dir.normalize().scale(MagicRules.BLADE_STREAM_SPEED));
                        held.remove(i);
                        if (rnd.nextInt(2) == 0) {
                            DreadSounds.spell(level, b.getX(), b.getY(), b.getZ(), SoundEvents.TRIDENT_THROW.value(), 0.6F, 1.3F + rnd.nextFloat() * 0.3F);
                        }
                    }
                }
                if ((tick >= stopAt[0] || shots[0] >= s.maxShots()) && held.isEmpty()) finish(held, s, ended);
            });
        }
    }

    private static void finish(List<Held> held, Spec s, boolean[] ended) {
        if (ended[0]) return;
        ended[0] = true;
        for (Held h : held) if (h.blade().isAlive()) h.blade().discard();
        held.clear();
        if (s.onEnd() != null) s.onEnd().run();
    }

    /** Where the blades point: the foe in the crosshair, led by its speed; else the spell's own spot or the crosshair. */
    private static Vec3 aim(ServerPlayer p, Spec s) {
        LivingEntity t = ArcanaKit.lookTarget(p, 120);
        if (t != null) {
            Vec3 c = t.position().add(0, t.getBbHeight() * 0.5, 0);
            double lead = c.distanceTo(p.getEyePosition()) / MagicRules.BLADE_STREAM_SPEED;
            return c.add(t.getDeltaMovement().scale(lead));
        }
        if (s.aim() != null) return s.aim().get();
        return BoundarySpells.aimSpot(p, 120);
    }

    static void face(SpellProjectileEntity b, Vec3 dir) {
        if (dir.lengthSqr() < 1.0E-6) return;
        Vec3 d = dir.normalize();
        b.setYRot((float) Math.toDegrees(Math.atan2(d.x, d.z)));
        b.setXRot((float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, d.y)))));
    }

    /** The blade stays stuck in where it hit, tip first, then is gone. */
    private static void embed(SpellProjectileEntity e) {
        if (!(e.level() instanceof ServerLevel level) || !(e.getOwner() instanceof ServerPlayer p)) return;
        Vec3 v = e.getDeltaMovement();
        Vec3 at = e.position().add(v.lengthSqr() > 1.0E-6 ? v.normalize().scale(0.4) : Vec3.ZERO);
        SpellProjectileEntity stuck = SpellProjectileEntity.create(level, p, e.element(), e.size(), 0F, 0F, 0, 40)
                .kind(SpellProjectileEntity.KIND_WEAPON).model(e.model()).hold(true);
        stuck.setPos(at);
        stuck.setYRot(e.getYRot());
        stuck.setXRot(e.getXRot());
        stuck.yRotO = e.getYRot();
        stuck.xRotO = e.getXRot();
        level.addFreshEntity(stuck);
        MagicScheduler.later(MagicRules.BLADE_STREAM_STUCK_TICKS, () -> {
            if (stuck.isAlive()) {
                level.sendParticles(Fx.mote(e.element().edge, 0.6F), stuck.getX(), stuck.getY(), stuck.getZ(), 4, 0.2, 0.2, 0.2, 0.02);
                stuck.discard();
            }
        });
    }
}
