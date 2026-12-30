package com.projectzero.lords;

import com.projectzero.combat.PoiseService;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A lord that takes to the air: up, round its prey a while, then down on a marked spot. Broken poise drops it out of the sky.
 */
public abstract class WingedLord extends LordEntity {
    private enum Air { NONE, RISE, CIRCLE, DIVE }

    private Air air = Air.NONE;
    private int airTick, circleTicks, turn = 1;
    private double angle;
    private @Nullable Vec3 diveAt;

    protected WingedLord(EntityType<? extends Monster> type, Level level, LordRules.Lord lord, BossEvent.BossBarColor color) {
        super(type, level, lord, color);
    }

    protected boolean flying() { return air != Air.NONE; }
    @Override protected boolean busy() { return flying() || super.busy(); }

    protected void takeOff(ServerLevel level, int circling) {
        if (flying()) return;
        air = Air.RISE;
        airTick = 0;
        circleTicks = circling;
        turn = random.nextBoolean() ? 1 : -1;
        diveAt = null;
        getNavigation().stop();
        setNoGravity(true);
        cry(SoundEvents.ENDER_DRAGON_FLAP, 2.2F, 0.7F);
        for (LivingEntity e : foes(position(), 7, 4)) throwAway(e, position(), 0.9, 0.35);
    }

    /** Called each tick while it circles; {@code n} counts up from 0. */
    protected abstract void circling(ServerLevel level, LivingEntity target, int n);

    /** It has come down on {@code at}. */
    protected abstract void struck(ServerLevel level, Vec3 at);

    protected abstract ParticleOptions diveLook();
    protected abstract double diveRadius();

    private void land() {
        air = Air.NONE;
        diveAt = null;
        setNoGravity(false);
        setDeltaMovement(getDeltaMovement().multiply(0.1, 0.3, 0.1));
    }

    @Override
    protected void lordTick(ServerLevel level) {
        if (!flying()) return;
        airTick++;
        LivingEntity target = getTarget();
        if (PoiseService.isStaggered(this)) {
            land();
            return;
        }
        if (airTick % 9 == 0 && air != Air.DIVE) cry(SoundEvents.ENDER_DRAGON_FLAP, 1.6F, 0.85F);
        Vec3 mid = target != null ? target.position() : arenaMiddle();
        double high = mid.y + LordRules.FLY_HEIGHT;
        switch (air) {
            case RISE -> {
                steer(getX(), high, getZ(), 0.55, 0.12);
                if (getY() > high - 1.5 || airTick > 50) {
                    air = Air.CIRCLE;
                    airTick = 0;
                    angle = Math.atan2(getZ() - mid.z, getX() - mid.x);
                }
            }
            case CIRCLE -> {
                angle += turn * 0.045;
                Vec3 to = new Vec3(mid.x + Math.cos(angle) * LordRules.CIRCLE_RADIUS, high + Math.sin(airTick * 0.08) * 1.4, mid.z + Math.sin(angle) * LordRules.CIRCLE_RADIUS);
                steer(to.x, to.y, to.z, 0.85, 0.16);
                faceTo(position().add(getDeltaMovement().scale(8)));
                if (target != null) circling(level, target, airTick);
                if (airTick > circleTicks || target == null) {
                    air = Air.DIVE;
                    airTick = 0;
                    diveAt = target == null ? arenaMiddle() : ahead(target);
                    mark(diveAt, diveRadius(), LordRules.DIVE_WARNING, 0, diveLook(), null, null);
                    cry(roar(), 2.4F, 1.25F);
                }
            }
            case DIVE -> {
                if (diveAt == null) { land(); return; }
                faceTo(diveAt);
                if (airTick < LordRules.DIVE_WARNING - 8) {          // it hangs in the air for a moment, wings back
                    setDeltaMovement(getDeltaMovement().scale(0.8).add(0, 0.02, 0));
                    return;
                }
                Vec3 d = diveAt.subtract(position());
                double far = d.length();
                setDeltaMovement(d.normalize().scale(Math.min(far, LordRules.DIVE_SPEED + airTick * 0.02)));
                hasImpulse = true;
                if (far < 2.2 || onGround() || airTick > 90) {
                    Vec3 at = position();
                    land();
                    struck(level, at);
                }
            }
            default -> { }
        }
    }

    private Vec3 ahead(LivingEntity t) {
        Vec3 v = t.getKnownMovement();
        return t.position().add(Mth.clamp(v.x * 10, -4, 4), 0, Mth.clamp(v.z * 10, -4, 4));
    }

    private void steer(double x, double y, double z, double speed, double grip) {
        Vec3 d = new Vec3(x - getX(), y - getY(), z - getZ());
        if (d.length() > speed) d = d.normalize().scale(speed);
        setDeltaMovement(getDeltaMovement().lerp(d, grip));
        hasImpulse = true;
    }

    /** A great beat of the wings: whoever stands in front is blown away. */
    protected void gust(ServerLevel level, double reach, double push, ParticleOptions look) {
        cry(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2.4F, 0.6F);
        Vec3 f = facing(), side = new Vec3(-f.z, 0, f.x);
        for (int i = 2; i < reach; i++) for (int s = -2; s <= 2; s++) {
            Vec3 p = position().add(f.scale(i)).add(side.scale(s * i * 0.28)).add(0, 0.8 + random.nextDouble() * 2, 0);
            level.sendParticles(look, p.x, p.y, p.z, 0, f.x, 0.05, f.z, 0.9);
        }
        for (LivingEntity e : foes(position(), reach, 6)) {
            if (!inFront(e, 55)) continue;
            double near = 1 - 0.5 * e.distanceTo(this) / reach;
            Vec3 d = e.position().subtract(position()).multiply(1, 0, 1).normalize();
            double hold = e.isShiftKeyDown() ? 0.45 : 1;            // crouch and hold on to the ground
            e.setDeltaMovement(d.x * push * near * hold, 0.3 * hold, d.z * push * near * hold);
            e.hurtMarked = true;
        }
    }

    @Override
    public void resetFight() {
        land();
        super.resetFight();
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        super.die(source);
        if (dead) air = Air.NONE;
    }
}
