package com.projectzero.myth;

import com.projectzero.combat.PoiseService;
import com.projectzero.myth.mobs.HookwingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative lift-and-drop grab for Hookwing (§33e).
 * Modeled on {@code sea/SeaGrab} without editing {@code sea/}:
 * holds the victim beneath the flyer until it climbs {@link MythRules#HOOKWING_LIFT_HEIGHT} blocks,
 * then releases them to fall; also releases early on hurt, stagger, death, logout, or timeout.
 */
public final class LiftGrab {
    private LiftGrab() {}

    private static final class ActiveLift {
        final UUID grabberId;
        final UUID victimId;
        final double startY;
        final double targetY;
        int ticksLeft;

        ActiveLift(UUID grabberId, UUID victimId, double startY, double targetY, int maxTicks) {
            this.grabberId = grabberId;
            this.victimId = victimId;
            this.startY = startY;
            this.targetY = targetY;
            this.ticksLeft = maxTicks;
        }
    }

    private static final Map<UUID, ActiveLift> BY_GRABBER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> REGRAB_COOLDOWN = new ConcurrentHashMap<>();

    public static boolean isLifting(Mob grabber) {
        return BY_GRABBER.containsKey(grabber.getUUID());
    }

    public static boolean isVictimLifted(LivingEntity victim) {
        UUID vid = victim.getUUID();
        for (ActiveLift lift : BY_GRABBER.values()) {
            if (lift.victimId.equals(vid)) return true;
        }
        return false;
    }

    public static boolean tryLift(Mob grabber, LivingEntity victim, double liftHeight, int maxTicks, int cooldownTicks) {
        if (!(grabber.level() instanceof ServerLevel sl)) return false;
        if (!grabber.isAlive() || !victim.isAlive() || victim.isSpectator()) return false;
        if (victim instanceof ServerPlayer sp && sp.isCreative()) return false;
        if (BY_GRABBER.containsKey(grabber.getUUID()) || isVictimLifted(victim)) return false;

        long now = sl.getGameTime();
        Long cd = REGRAB_COOLDOWN.get(victim.getUUID());
        if (cd != null && now < cd) return false;

        victim.stopRiding();
        BY_GRABBER.put(grabber.getUUID(), new ActiveLift(
                grabber.getUUID(), victim.getUUID(), victim.getY(), victim.getY() + liftHeight, maxTicks));
        if (grabber instanceof HookwingEntity hw) hw.setLifting(true);
        sl.playSound(null, victim.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.HOSTILE, 1.0F, 0.9F);
        REGRAB_COOLDOWN.put(victim.getUUID(), now + cooldownTicks);
        return true;
    }

    public static void releaseGrabber(Mob grabber) {
        ActiveLift removed = BY_GRABBER.remove(grabber.getUUID());
        if (removed != null && grabber instanceof HookwingEntity hw) {
            hw.setLifting(false);
        }
    }

    public static void clearPlayer(UUID playerId) {
        BY_GRABBER.entrySet().removeIf(e -> e.getValue().victimId.equals(playerId));
        REGRAB_COOLDOWN.remove(playerId);
    }

    public static void clearAll() {
        BY_GRABBER.clear();
        REGRAB_COOLDOWN.clear();
    }

    public static void tickServer(ServerLevel level) {
        if (BY_GRABBER.isEmpty()) return;
        Iterator<Map.Entry<UUID, ActiveLift>> it = BY_GRABBER.entrySet().iterator();
        while (it.hasNext()) {
            ActiveLift lift = it.next().getValue();
            Entity rawGrabber = level.getEntity(lift.grabberId);
            Entity rawVictim = level.getEntity(lift.victimId);
            if (!(rawGrabber instanceof Mob grabber) || !grabber.isAlive()
                    || !(rawVictim instanceof LivingEntity victim) || !victim.isAlive()
                    || PoiseService.isStaggered(grabber)) {
                if (rawGrabber instanceof HookwingEntity hw) hw.setLifting(false);
                it.remove();
                continue;
            }
            if (rawGrabber.level() != level || rawVictim.level() != level) continue;

            lift.ticksLeft--;
            // Drive the flyer upward smoothly toward targetY + body clearance.
            double desiredGrabberY = lift.targetY + 1.6;
            grabber.getMoveControl().setWantedPosition(grabber.getX(), desiredGrabberY, grabber.getZ(), 1.35);
            Vec3 gv = grabber.getDeltaMovement();
            grabber.setDeltaMovement(gv.x * 0.85, Math.max(gv.y, 0.28), gv.z * 0.85);
            grabber.hurtMarked = true;

            // Hold victim right beneath the talons.
            double hx = grabber.getX();
            double hy = Math.max(lift.startY, grabber.getY() - 1.5);
            double hz = grabber.getZ();
            victim.setDeltaMovement(Vec3.ZERO);
            victim.hurtMarked = true;
            if (victim instanceof ServerPlayer sp) {
                sp.connection.teleport(hx, hy, hz, sp.getYRot(), sp.getXRot());
            } else {
                victim.setPos(hx, hy, hz);
            }
            // Reset fall distance while carried so all fall damage comes from the drop itself.
            victim.fallDistance = 0.0F;

            if (hy >= lift.targetY - 0.15 || lift.ticksLeft <= 0) {
                victim.setDeltaMovement(0.0, -0.08, 0.0);
                victim.hurtMarked = true;
                // Ensure the drop deals fall damage matching the lift height even if teleported slightly off.
                victim.fallDistance = (float) Math.max(0.0, hy - lift.startY);
                if (grabber instanceof HookwingEntity hw) hw.setLifting(false);
                level.playSound(null, grabber.blockPosition(), SoundEvents.PHANTOM_FLAP,
                        SoundSource.HOSTILE, 1.1F, 1.2F);
                it.remove();
            }
        }
    }
}
