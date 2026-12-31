package com.projectzero.mobs.drake;

import com.projectzero.magic.CastService;
import com.projectzero.magic.WardService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * How a wild flying wyrm fights (DESIGN-DOCUMENT §40, owner 2026-12-26: "look at its decision on what to do for
 * certain maneuvers"). It picks one maneuver at a time, flies it out, uses the attack that belongs to it, then picks
 * the next by what it sees: how far and how high it is, whether the sky above is open, how badly it is hurt, and
 * whether its prey shoots, blocks or stands still. A maneuver it has just flown is less likely to come again.
 *
 * <p>Server side only. The kind's entity calls {@link #tick} every tick it has a living target.
 */
public final class WyrmManeuvers {
    public enum Maneuver {
        /** Wide circle, watching. */
        CIRCLE,
        /** Hangs in the air at breath range, facing its prey, breathes, and is pushed back by it. */
        HOVER_BREATH,
        /** Comes in low and fast from far out, breathes on the way over, and flies on past. */
        STRAFE,
        /** Climbs high, folds its wings and falls on its prey. */
        DIVE,
        /** Swoops in to wing and claw range, strikes, and beats away. */
        CLOSE,
        /** Turns away and climbs out of reach. */
        BREAK_OFF,
        /** Comes down and fights on foot for a while (drakes). */
        LAND
    }

    /** The attack ids this kind uses; {@code breath} and {@code dive} may be null, and only a kind that {@code lands} fights on foot. */
    public record Kit(@Nullable String breath, @Nullable String dive, String close, double breathRange, double speed, boolean lands) {}

    private static final int CHOICES = Maneuver.values().length;

    private final AbstractWyrmEntity wyrm;
    private final Kit kit;
    private Maneuver current = Maneuver.CIRCLE;
    private @Nullable Maneuver last, before;
    private int ticks, limit = 40;
    /** The maneuver's attack has been asked for; the maneuver ends some time after it. */
    private boolean struck;
    private int sinceStruck;
    private float side = 1F;
    private Vec3 run = Vec3.ZERO;
    private int hurtTicks;
    private float lastHealth = -1F;

    public WyrmManeuvers(AbstractWyrmEntity wyrm, Kit kit) {
        this.wyrm = wyrm;
        this.kit = kit;
    }

    public Maneuver current() {
        return current;
    }

    /** True while it fights on foot: the kind's own ground behaviour runs. */
    public boolean landed() {
        return current == Maneuver.LAND;
    }

    public void reset() {
        current = Maneuver.CIRCLE;
        ticks = 0;
        limit = 20;
        struck = false;
        lastHealth = wyrm.getHealth();
    }

    /** One tick with a living target. */
    public void tick(LivingEntity target) {
        if (lastHealth >= 0 && wyrm.getHealth() < lastHealth - 0.5F) hurtTicks = 60;
        else if (hurtTicks > 0) hurtTicks--;
        lastHealth = wyrm.getHealth();

        boolean attacking = !wyrm.attackController().isIdle();
        ticks++;
        if (struck && !attacking) sinceStruck++;
        if (!attacking && done(target)) choose(target);
        if (current == Maneuver.LAND) return;
        fly(target, attacking);
    }

    private boolean done(LivingEntity target) {
        if (ticks >= limit) return true;
        return switch (current) {
            case HOVER_BREATH -> struck && sinceStruck > 14;
            case STRAFE -> struck && sinceStruck > 26;
            case DIVE -> struck && sinceStruck > 16;
            case CLOSE -> struck && sinceStruck > 4;
            default -> false;
        };
    }

    // ---- choosing

    private void choose(LivingEntity target) {
        RandomSource rnd = wyrm.getRandom();
        double dx = target.getX() - wyrm.getX(), dz = target.getZ() - wyrm.getZ();
        double flat = Math.hypot(dx, dz), up = wyrm.getY() - target.getY();
        float health = wyrm.getHealth() / wyrm.getMaxHealth();
        boolean ranged = shoots(target), guarded = guards(target), open = openSky();
        boolean still = target.isUsingItem() || target.getDeltaMovement().horizontalDistanceSqr() < 0.002;

        double[] score = new double[CHOICES];
        score[Maneuver.CIRCLE.ordinal()] = 0.35 + (flat < 5 ? 0.2 : 0);
        // A standing breath is easy to shoot at, and good against a raised guard.
        score[Maneuver.HOVER_BREATH.ordinal()] = kit.breath() == null ? 0 : 1.0 + (flat > 5 && flat < 16 ? 0.6 : 0) + (guarded ? 0.5 : 0) - (ranged ? 0.6 : 0);
        // Keep moving against a shooter, and make use of a long way in.
        score[Maneuver.STRAFE.ordinal()] = kit.breath() == null ? 0 : 0.9 + (ranged ? 0.8 : 0) + (flat > 12 ? 0.5 : 0);
        // Fall on someone who stands still, eats, draws a bow or cannot look up in time.
        score[Maneuver.DIVE.ordinal()] = kit.dive() == null ? 0 : (open ? 0.9 : 0.05) + (still ? 0.6 : 0) + (up > 7 ? 0.4 : 0);
        // Bold while healthy.
        score[Maneuver.CLOSE.ordinal()] = 0.6 + (health > 0.6F ? 0.5 : 0) + (flat < 8 ? 0.4 : 0) - (guarded ? 0.4 : 0);
        // Badly hurt just now: get away first.
        score[Maneuver.BREAK_OFF.ordinal()] = (hurtTicks > 0 ? 0.7 : 0) + (health < 0.35F ? 0.6 : 0) + (open ? 0 : -0.5);
        score[Maneuver.LAND.ordinal()] = !kit.lands() ? 0 : 0.8 + (flat < 12 ? 0.5 : 0) - (ranged ? 0.6 : 0) + (open ? 0 : 1.0);

        int best = 0;
        double bestScore = -1;
        for (int i = 0; i < CHOICES; i++) {
            double s = Math.max(0, score[i]);
            if (last != null && last.ordinal() == i) s *= 0.3;
            else if (before != null && before.ordinal() == i) s *= 0.7;
            s *= 0.7 + 0.6 * rnd.nextDouble();
            if (s > bestScore) {
                bestScore = s;
                best = i;
            }
        }
        start(Maneuver.values()[best], target, rnd);
    }

    private void start(Maneuver next, LivingEntity target, RandomSource rnd) {
        before = last;
        last = next;
        current = next;
        ticks = 0;
        struck = false;
        sinceStruck = 0;
        side = rnd.nextBoolean() ? 1F : -1F;
        limit = switch (next) {
            case CIRCLE -> 40 + rnd.nextInt(40);
            case HOVER_BREATH -> 110;
            case STRAFE -> 170;
            case DIVE -> 150;
            case CLOSE -> 90;
            case BREAK_OFF -> 50 + rnd.nextInt(30);
            case LAND -> 200 + rnd.nextInt(140);
        };
        if (next == Maneuver.STRAFE) {
            // the line of the run: from where it is now across the target, a little to one side
            Vec3 to = flat(target.position().subtract(wyrm.position()));
            run = to.yRot(side * 0.18F);
        }
    }

    // ---- flying

    private void fly(LivingEntity target, boolean attacking) {
        Vec3 t = target.position();
        Vec3 me = wyrm.position();
        Vec3 away = flat(me.subtract(t));
        double dist = Math.hypot(me.x - t.x, me.z - t.z);
        double reach = 0.5 * wyrm.getBbWidth();
        double speed = kit.speed();
        switch (current) {
            case CIRCLE -> {
                // ride the ring ahead of itself, so it banks round instead of sliding sideways
                Vec3 ahead = away.yRot(side * 0.55F).scale(11 + reach);
                steer(t.add(ahead).add(0, 7.0, 0), speed, 0.09, true, target);
            }
            case HOVER_BREATH -> {
                double want = Math.max(5.0, kit.breathRange() * 0.62) + reach;
                Vec3 spot = t.add(away.scale(want)).add(0, 3.2, 0);
                if (attacking) {
                    // the blast pushes it back a little; otherwise it only treads air
                    boolean blowing = wyrm.syncedAttackPhase() == com.projectzero.combat.enemy.EnemyAttackPhase.STRIKE;
                    Vec3 v = wyrm.getDeltaMovement().scale(0.8);
                    wyrm.setDeltaMovement(blowing ? v.add(away.scale(0.035)).add(0, 0.012, 0) : v);
                } else {
                    steer(spot, speed * 0.85, 0.14, false, target);
                    if (!struck && me.distanceTo(spot) < 3.0 && facing(target) > 0.8) strike(kit.breath());
                }
            }
            case STRAFE -> {
                Vec3 v;
                if (!struck && ticks < 70 && dist < 15 + reach && ahead(target) < 0.2) {
                    // too close to start: swing out first, then turn in
                    steer(me.add(run.scale(10)).add(0, Math.max(0, t.y + 6 - me.y), 0), speed * 1.2, 0.12, true, target);
                    return;
                }
                if (struck) {
                    v = me.add(run.scale(14)).add(0, 5.0, 0);
                } else {
                    run = flat(t.subtract(me));
                    v = t.add(run.scale(6)).add(0, 4.0, 0);
                }
                steer(v, speed * 1.45, 0.11, true, target);
                if (!struck && dist < kit.breathRange() * 0.95 + reach && ahead(target) > 0.75) strike(kit.breath());
            }
            case DIVE -> {
                if (attacking) return;             // the attack itself throws it at the target
                if (struck) {
                    // pull out low and forward, then climb
                    Vec3 v = wyrm.getDeltaMovement();
                    Vec3 on = flat(new Vec3(v.x, 0, v.z));
                    steer(me.add(on.scale(10)).add(0, 7, 0), speed * 1.3, 0.12, true, target);
                    return;
                }
                Vec3 over = t.add(away.scale(6.5 + reach)).add(0, 12.0, 0);
                steer(over, speed * 1.15, 0.13, me.y < t.y + 8, target);
                if (me.y > t.y + 9.0 && dist < 15 && kit.dive() != null) strike(kit.dive());
            }
            case CLOSE -> {
                if (attacking) {
                    wyrm.setDeltaMovement(wyrm.getDeltaMovement().scale(0.88));
                    return;
                }
                steer(t.add(away.scale(1.6 + reach)).add(0, 0.8, 0), speed * 1.35, 0.17, false, target);
                if (!struck && dist < 3.6 + reach && Math.abs(me.y - t.y) < 2.5) strike(kit.close());
            }
            case BREAK_OFF -> steer(me.add(away.yRot(side * 0.35F).scale(12)).add(0, dist > 26 ? 0 : 5.0, 0),
                    speed * 1.25, 0.12, true, target);
            default -> { }
        }
    }

    private void strike(String attack) {
        if (wyrm.attackController().cooldownRemaining(attack) > 0) {
            // not ready yet: do something else rather than hang about
            if (ticks > 30) ticks = limit;
            return;
        }
        if (wyrm.attackController().tryStartAttack(attack)) struck = true;
    }

    /** Speeds up toward a point with the weight of a big body; faces where it flies, or its target. */
    private void steer(Vec3 dest, double speed, double grip, boolean faceTravel, LivingEntity target) {
        Vec3 diff = dest.subtract(wyrm.position());
        double len = diff.length();
        Vec3 want = len < 0.3 ? Vec3.ZERO : diff.scale(Math.min(speed, len * 0.2) / len);
        Vec3 v = wyrm.getDeltaMovement().lerp(want, grip);
        // ground and walls ahead: lift over them
        if (wyrm.horizontalCollision) v = v.add(0, 0.12, 0);
        wyrm.setDeltaMovement(v);
        if (!wyrm.attackController().isIdle() && wyrm.lockFacingDuringAttack()) return;
        Vec3 face = faceTravel && v.horizontalDistanceSqr() > 0.004 ? v : target.position().subtract(wyrm.position());
        float yaw = (float) (Mth.atan2(face.z, face.x) * Mth.RAD_TO_DEG) - 90F;
        float next = Mth.approachDegrees(wyrm.getYRot(), Mth.rotLerp(0.22F, wyrm.getYRot(), yaw), 9F);
        wyrm.setYRot(next);
        wyrm.yBodyRot = next;
        wyrm.yHeadRot = next;
    }

    private double facing(LivingEntity target) {
        Vec3 to = flat(target.position().subtract(wyrm.position()));
        return to.dot(Vec3.directionFromRotation(0F, wyrm.getYRot()));
    }

    /** How straight it is flying at its target: 1 dead ahead, -1 behind. */
    private double ahead(LivingEntity target) {
        return facing(target);
    }

    private boolean openSky() {
        Vec3 from = wyrm.getEyePosition();
        return wyrm.level().clip(new ClipContext(from, from.add(0, 12, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, wyrm)).getType() == HitResult.Type.MISS;
    }

    private static boolean shoots(LivingEntity target) {
        var item = target.getMainHandItem().getItem();
        if (item instanceof BowItem || item instanceof CrossbowItem) return true;
        return target instanceof ServerPlayer p && CastService.catalyst(p).present();
    }

    private static boolean guards(LivingEntity target) {
        return target.isBlocking() || target instanceof ServerPlayer p && WardService.isWarding(p);
    }

    private static Vec3 flat(Vec3 v) {
        double h = Math.hypot(v.x, v.z);
        return h < 1.0E-4 ? new Vec3(1, 0, 0) : new Vec3(v.x / h, 0, v.z / h);
    }
}
