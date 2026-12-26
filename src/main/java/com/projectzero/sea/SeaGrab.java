package com.projectzero.sea;

import com.projectzero.combat.PoiseService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared server-authoritative grab-and-drag mechanic used by Kelpwarden, Hollowcry, and Vashra
 * (DESIGN-DOCUMENT.md §33a, §33b, §33d).
 *
 * <p>Breaks boats and grabs the rider; holds the victim at the grabber's mouth position with zero escape
 * velocity; deals periodic damage; drags down or sideways; releases on timer expiry, a hit to the named
 * weak part, poise damage threshold, stagger, death, or logout.
 */
public final class SeaGrab {
    private SeaGrab() {}

    public record GrabSpec(
            int durationTicks,
            double mouthForward,
            double mouthYOffset,
            float dotDamage,
            int dotInterval,
            double dragX,
            double dragY,
            double dragZ,
            @Nullable String releasePartName,
            double releasePoiseThreshold,
            int regrabCooldownTicks
    ) {}

    private static final class ActiveGrab {
        final UUID grabberId;
        final UUID victimId;
        final GrabSpec spec;
        int ticksLeft;
        double poiseTaken;
        int tickCount;

        ActiveGrab(UUID grabberId, UUID victimId, GrabSpec spec) {
            this.grabberId = grabberId;
            this.victimId = victimId;
            this.spec = spec;
            this.ticksLeft = spec.durationTicks();
        }
    }

    private static final Map<UUID, ActiveGrab> BY_GRABBER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> REGRAB_COOLDOWN = new ConcurrentHashMap<>();

    public static boolean isGrabbing(Mob grabber) {
        return BY_GRABBER.containsKey(grabber.getUUID());
    }

    public static boolean isVictimGrabbed(LivingEntity victim) {
        UUID vid = victim.getUUID();
        for (ActiveGrab g : BY_GRABBER.values()) {
            if (g.victimId.equals(vid)) return true;
        }
        return false;
    }

    /** Attempts to grab {@code victim}. Breaks any boat they ride and drops the boat item. */
    public static boolean tryGrab(Mob grabber, LivingEntity victim, GrabSpec spec) {
        if (!(grabber.level() instanceof ServerLevel sl)) return false;
        if (!grabber.isAlive() || !victim.isAlive() || victim.isSpectator()) return false;
        if (victim instanceof ServerPlayer sp && sp.isCreative()) return false;
        if (BY_GRABBER.containsKey(grabber.getUUID())) return false;
        if (isVictimGrabbed(victim)) return false;

        long now = sl.getGameTime();
        Long cd = REGRAB_COOLDOWN.get(victim.getUUID());
        if (cd != null && now < cd) return false;

        // Boat grab rule (§33a rule 5): boats are not safe.
        Entity vehicle = victim.getVehicle();
        if (vehicle instanceof Boat boat) {
            victim.stopRiding();
            ItemStack drop = new ItemStack(boat.getDropItem());
            sl.addFreshEntity(new ItemEntity(sl, boat.getX(), boat.getY() + 0.3, boat.getZ(), drop));
            sl.playSound(null, boat.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR,
                    SoundSource.HOSTILE, 1.0F, 0.75F);
            sl.sendParticles(ParticleTypes.SPLASH, boat.getX(), boat.getY() + 0.4, boat.getZ(),
                    16, 0.6, 0.3, 0.6, 0.15);
            boat.discard();
        }

        // a ship of ours goes to pieces only once it is worn down; till then the beast plucks people off it
        if (vehicle instanceof com.projectzero.sea.ship.ShipEntity ship) {
            victim.stopRiding();
            ship.hurt(sl.damageSources().mobAttack(grabber), 30F);
        }

        BY_GRABBER.put(grabber.getUUID(), new ActiveGrab(grabber.getUUID(), victim.getUUID(), spec));
        sl.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED,
                SoundSource.HOSTILE, 1.1F, 0.7F);
        return true;
    }

    public static void onPartHit(Mob grabber, String partName) {
        ActiveGrab g = BY_GRABBER.get(grabber.getUUID());
        if (g == null) return;
        if (g.spec.releasePartName() != null && g.spec.releasePartName().equals(partName)) {
            release(grabber.getUUID(), grabber.level() instanceof ServerLevel sl ? sl : null);
        }
    }

    public static void onPoiseDamage(LivingEntity entity, double poise) {
        ActiveGrab g = BY_GRABBER.get(entity.getUUID());
        if (g == null || poise <= 0.0) return;
        g.poiseTaken += poise;
        if (g.spec.releasePoiseThreshold() > 0.0 && g.poiseTaken >= g.spec.releasePoiseThreshold()) {
            release(entity.getUUID(), entity.level() instanceof ServerLevel sl ? sl : null);
        }
    }

    public static void releaseGrabber(Mob grabber) {
        release(grabber.getUUID(), grabber.level() instanceof ServerLevel sl ? sl : null);
    }

    public static void clearPlayer(UUID playerId) {
        BY_GRABBER.entrySet().removeIf(e -> e.getValue().victimId.equals(playerId));
        REGRAB_COOLDOWN.remove(playerId);
    }

    public static void clearAll() {
        BY_GRABBER.clear();
        REGRAB_COOLDOWN.clear();
    }

    private static void release(UUID grabberId, @Nullable ServerLevel sl) {
        ActiveGrab removed = BY_GRABBER.remove(grabberId);
        if (removed != null && sl != null) {
            REGRAB_COOLDOWN.put(removed.victimId, sl.getGameTime() + removed.spec.regrabCooldownTicks());
        }
    }

    public static void tickServer(ServerLevel level) {
        if (BY_GRABBER.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, ActiveGrab>> it = BY_GRABBER.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ActiveGrab> entry = it.next();
            ActiveGrab g = entry.getValue();
            Entity rawGrabber = level.getEntity(g.grabberId);
            Entity rawVictim = level.getEntity(g.victimId);
            if (!(rawGrabber instanceof Mob grabber) || !grabber.isAlive()
                    || !(rawVictim instanceof LivingEntity victim) || !victim.isAlive()
                    || PoiseService.isStaggered(grabber)) {
                REGRAB_COOLDOWN.put(g.victimId, now + g.spec.regrabCooldownTicks());
                it.remove();
                continue;
            }
            if (rawGrabber.level() != level || rawVictim.level() != level) continue;

            g.ticksLeft--;
            g.tickCount++;

            // Optional drag impulse applied to grabber.
            if (g.spec.dragX() != 0.0 || g.spec.dragY() != 0.0 || g.spec.dragZ() != 0.0) {
                // Set, not add: adding every tick compounded into a dive many times the intended depth.
                Vec3 v = grabber.getDeltaMovement();
                grabber.setDeltaMovement(v.x * 0.5 + g.spec.dragX(), g.spec.dragY(), v.z * 0.5 + g.spec.dragZ());
                grabber.hurtMarked = true;
            }

            // Lock victim right in front of the grabber's mouth.
            float rad = grabber.yBodyRot * Mth.DEG_TO_RAD;
            double mx = grabber.getX() - Mth.sin(rad) * g.spec.mouthForward();
            double my = grabber.getY() + g.spec.mouthYOffset();
            double mz = grabber.getZ() + Mth.cos(rad) * g.spec.mouthForward();
            // Subtle shake during grab.
            double shake = Math.sin(g.tickCount * 1.6) * 0.14;
            Vec3 hold = new Vec3(mx + shake, my, mz - shake);
            victim.setDeltaMovement(Vec3.ZERO);
            victim.hurtMarked = true;
            if (victim instanceof ServerPlayer sp) {
                sp.connection.teleport(hold.x, hold.y, hold.z, sp.getYRot(), sp.getXRot());
            } else {
                victim.setPos(hold.x, hold.y, hold.z);
            }
            victim.fallDistance = 0.0F;

            if (g.spec.dotDamage() > 0.0F && g.spec.dotInterval() > 0 && g.tickCount % g.spec.dotInterval() == 0) {
                victim.hurt(level.damageSources().mobAttack(grabber), g.spec.dotDamage());
            }

            if (g.tickCount % 6 == 0) {
                level.sendParticles(ParticleTypes.BUBBLE, hold.x, hold.y + 0.8, hold.z,
                        4, 0.3, 0.3, 0.3, 0.05);
            }

            if (g.ticksLeft <= 0) {
                REGRAB_COOLDOWN.put(g.victimId, now + g.spec.regrabCooldownTicks());
                it.remove();
            }
        }
    }
}
