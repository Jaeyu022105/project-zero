package com.projectzero.mobs.flight;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The breath a rider holds the key for (DESIGN §40): one unbroken stream, not a row of shots. It pours for as long
 * as the key is down; when the breath in the chest runs low it burns thinner, shorter and weaker, but it never cuts
 * out (owner 2026-12-26: "should be continuous shooting"). The server owns the reserve and the damage along the
 * stream; {@code client/mob/BreathStreamRenderer} draws it.
 */
public final class BreathStream {
    /** What comes out, and what it does to whatever it touches. */
    public enum Element {
        FIRE(DamageTag.SUN), FROST(DamageTag.FROST), VENOM(DamageTag.BLIGHT), STORM(DamageTag.STORM);

        public final DamageTag tag;

        Element(DamageTag tag) {
            this.tag = tag;
        }
    }

    /** A creature with a breath. Mouth and aim must work on both sides. */
    public interface Breather {
        BreathStream breath();

        Element breathElement();

        boolean isBreathing();

        /** 0..1 of the breath left. */
        float breathReserve();

        Vec3 breathMouth();

        Vec3 breathAim();

        /** How much bigger than a wyvern's the stream is: its reach, and on the client its girth. */
        default float breathScale() { return 1F; }

        /** Riders, owners and their other pets are never burnt. */
        boolean breathSpares(Entity other);
    }

    // ---- numbers
    public static final float MAX = 100.0F;
    /** A full chest lasts 10 seconds at full strength before it starts to thin. */
    private static final float DRAIN = 0.4F;
    private static final float REFILL = 1.4F;
    private static final int REFILL_DELAY = 12;
    /** Below this share the stream thins out, down to {@link #WEAKEST}. */
    private static final float THIN_BELOW = 0.2F;
    public static final float WEAKEST = 0.45F;
    /** The client repeats the held packet every 4 ticks; this covers the gap and a little lag. */
    private static final int HOLD_GRACE = 8;
    /** Ticks between damage pulses along the stream. */
    private static final int PULSE = 5;
    /** Pulses between burns, chills and poisons, so frost doesn't freeze in a second. */
    private static final int AILMENT_PULSES = 4;
    private static final float REACH = 17.0F;
    /** Ticks for the front of the stream to run out to full reach. */
    private static final int RUN_OUT = 8;
    private static final double PUSH = 0.05;

    private final LivingEntity self;
    private final Breather user;
    private final float damage;

    private float reserve = MAX;
    private long heldUntil = Long.MIN_VALUE;
    private int refillWait, blowing;
    private boolean breathing;

    // client only: the jaws as last drawn, and how far the breathing pose is in
    private Vec3 drawnMouth;
    private long drawnNanos;
    private float pose, poseO;

    /** @param damage share of attack damage per pulse at full strength */
    public BreathStream(LivingEntity self, Breather user, float damage) {
        this.self = self;
        this.user = user;
        this.damage = damage;
    }

    /** The rider's key is down. */
    public void hold() {
        heldUntil = self.level().getGameTime() + HOLD_GRACE;
    }

    public float reserve() {
        return reserve;
    }

    public void setReserve(float value) {
        reserve = Mth.clamp(value, 0F, MAX);
    }

    public static float strength(float reserveShare) {
        return Mth.lerp(Mth.clamp(reserveShare / THIN_BELOW, 0F, 1F), WEAKEST, 1F);
    }

    public static float reach(float strength) {
        return REACH * (0.55F + 0.45F * strength);
    }

    /** Server tick. Returns true while the stream is pouring. */
    public boolean tickServer(boolean ridden) {
        boolean held = ridden && self.isAlive() && self.level().getGameTime() <= heldUntil;
        if (held && user.breathElement() == Element.FIRE && self.isUnderWater()) held = false;
        if (!held) {
            blowing = 0;
            if (refillWait > 0) refillWait--;
            else reserve = Math.min(MAX, reserve + REFILL);
            return breathing = false;
        }
        refillWait = REFILL_DELAY;
        reserve = Math.max(0F, reserve - DRAIN);
        if (blowing++ % PULSE == 0 && self.level() instanceof ServerLevel level) pulse(level);
        return breathing = true;
    }

    public boolean breathing() {
        return breathing;
    }

    private void pulse(ServerLevel level) {
        float strength = strength(reserve / MAX);
        Vec3 from = user.breathMouth(), aim = user.breathAim().normalize();
        double reach = reach(strength) * user.breathScale() * Math.min(1.0, (blowing + 1.0) / RUN_OUT);
        HitResult wall = level.clip(new ClipContext(from, from.add(aim.scale(reach)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, self));
        // the stream washes a little round whatever it hits
        if (wall.getType() != HitResult.Type.MISS) reach = Math.min(reach, wall.getLocation().distanceTo(from) + 1.2);
        AABB box = new AABB(from, from.add(aim.scale(reach))).inflate(2.5);
        boolean afflict = (blowing / PULSE) % AILMENT_PULSES == 0;
        float amount = (float) Math.max(0.5, self.getAttributeValue(Attributes.ATTACK_DAMAGE) * damage * strength);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, this::canBurn)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(from);
            double along = to.dot(aim), body = e.getBbWidth() * 0.5;
            if (along < -body || along > reach + body) continue;
            double off = to.subtract(aim.scale(along)).length();
            if (off > 0.55 * user.breathScale() + Math.max(0.0, along) * 0.1 + Math.max(body, e.getBbHeight() * 0.4)) continue;
            if (!clear(level, from, e)) continue;
            burn(level, e, aim, amount, afflict);
        }
    }

    private boolean canBurn(LivingEntity e) {
        return e != self && e.isAlive() && !user.breathSpares(e)
                && !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    private boolean clear(ServerLevel level, Vec3 from, LivingEntity e) {
        for (Vec3 at : new Vec3[]{e.getBoundingBox().getCenter(), e.getEyePosition()}) {
            if (level.clip(new ClipContext(from, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self))
                    .getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private void burn(ServerLevel level, LivingEntity e, Vec3 aim, float amount, boolean afflict) {
        // A stream has no swings, so the half second of safety after a hit would eat most of it. Its own pulses
        // get through, and the victim keeps whatever safety it had against everything else.
        int safe = e.invulnerableTime;
        Vec3 moving = e.getDeltaMovement();
        e.invulnerableTime = 0;
        boolean landed = e.hurt(self.damageSources().mobProjectile(self, self), amount);
        e.invulnerableTime = safe;
        if (!landed) return;
        // leaned on, not knocked about
        e.setDeltaMovement(moving.add(aim.x * PUSH, Math.max(0.0, aim.y * PUSH), aim.z * PUSH));
        e.hurtMarked = true;
        if (afflict) AilmentService.applyElementalAilment(user.breathElement().tag, e, self);
    }

    // ---- client

    public void tickClient(boolean on) {
        poseO = pose;
        pose += ((on ? 1F : 0F) - pose) * (on ? 0.45F : 0.2F);
    }

    /** 0..1: how far the neck, jaw and body are into the breathing pose. */
    public float pose(float partial) {
        return Mth.lerp(partial, poseO, pose);
    }

    /** The jaws as the model was last drawn. */
    public void drewMouth(Vec3 at, long nanos) {
        drawnMouth = at;
        drawnNanos = nanos;
    }

    /** Where the stream leaves the jaws: the drawn mouth when it is fresh, else the worked-out one. */
    public Vec3 mouthOnScreen() {
        return drawnMouth != null && System.nanoTime() - drawnNanos < 120_000_000L ? drawnMouth : user.breathMouth();
    }
}
