package com.projectzero.mobs.drake.climb;

import com.projectzero.combat.PoiseService;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmKind;
import com.projectzero.mobs.drake.WyrmRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Drives physical wall-and-ceiling attachment, smooth corner transitions, adhesion pull along
 * {@code -surfaceNormal}, and automatic detachment on poise break or broken support block
 * (DESIGN-DOCUMENT.md §26d, Task 2).
 */
public final class ClimbMoveControl {
    private final AbstractWyrmEntity mob;
    private final ClimbNavigation nav;
    private int detachCooldown = 0;

    public ClimbMoveControl(AbstractWyrmEntity mob, ClimbNavigation nav) {
        this.mob = mob;
        this.nav = nav;
    }

    /** Forces the creature to let go of walls/ceilings (drop attack, fleeing, poise break). */
    public void release(int cooldownTicks) {
        nav.stop();
        mob.surfaceFrame().detach();
        mob.setNoGravity(false);
        this.detachCooldown = Math.max(this.detachCooldown, cooldownTicks);
    }

    public boolean canAttachNow() {
        return detachCooldown <= 0 && !PoiseService.isStaggered(mob);
    }

    /**
     * Ticks surface adhesion and climb movement on the server.
     *
     * @return true if this controller handled movement this tick (suppressing vanilla ground gravity).
     */
    public boolean tickServer(boolean roosting) {
        if (detachCooldown > 0) detachCooldown--;

        SurfaceFrame frame = mob.surfaceFrame();
        Level level = mob.level();

        // 1. Poise break always knocks a climbing or roosting creature off the wall/ceiling!
        if (PoiseService.isStaggered(mob)) {
            if (frame.isAttached()) {
                release(40);
            }
            frame.tickSmooth();
            mob.syncSurfaceFrame();
            return false;
        }

        // 2. Verify support block still exists & is climbable if currently attached.
        if (frame.isAttached()) {
            BlockPos sup = frame.supportBlock();
            Direction supDir = frame.supportDirection();
            boolean valid = sup != null && supDir != null
                    && SurfaceFrame.isClimbableFace(level, sup, supDir.getOpposite())
                    && mob.position().distanceToSqr(sup.getX() + 0.5, sup.getY() + 0.5, sup.getZ() + 0.5) <= 9.0;
            if (!valid) {
                // Probe nearby faces (e.g. just wrapped a corner); if none, fall cleanly.
                Direction reacquire = SurfaceFrame.findSupportFace(level, mob.blockPosition(), supDir);
                if (reacquire != null) {
                    frame.attach(mob.blockPosition().relative(reacquire), reacquire);
                } else {
                    release(10);
                    frame.tickSmooth();
                    mob.syncSurfaceFrame();
                    return false;
                }
            }
        }

        // 3. Roosting upside down on a ceiling: stay completely still, gravity off.
        if (roosting && frame.isAttached() && frame.isOnCeiling()) {
            mob.setNoGravity(true);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.fallDistance = 0.0F;
            mob.setMoveState(WyrmKind.MoveState.PERCHED);
            frame.tickSmooth();
            mob.syncSurfaceFrame();
            return true;
        }

        // 4. Follow active ClimbNavigation path over floors, walls, inner/outer corners, and ceilings.
        nav.tick();
        ClimbPathNodeEvaluator.FaceNode node = nav.currentNode();
        if (node != null && canAttachNow()) {
            BlockPos supPos = node.supportPos();
            if (SurfaceFrame.isClimbableFace(level, supPos, node.supportDir().getOpposite())) {
                frame.attach(supPos, node.supportDir());
            }

            if (frame.isAttached()) {
                mob.setNoGravity(true);
                mob.fallDistance = 0.0F;

                Vec3 target = ClimbNavigation.waypointCenter(node);
                Vec3 toTarget = target.subtract(mob.position());
                double dist = toTarget.length();
                double baseSpeed = mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * nav.speedModifier() * 0.92;
                Vec3 moveVec = dist > 0.05 ? toTarget.scale(Math.min(baseSpeed, dist) / dist) : Vec3.ZERO;

                // Pull gently toward the surface normal so the body hugs walls & ceilings cleanly.
                Vec3 n = frame.currentNormal();
                Vec3 adhesion = n.scale(-WyrmRules.SURFACE_STICK_PULL);
                mob.setDeltaMovement(moveVec.add(adhesion));

                // Smooth yaw toward travel direction.
                if (Math.abs(toTarget.x) > 0.04 || Math.abs(toTarget.z) > 0.04) {
                    float desiredYaw = (float) (Mth.atan2(toTarget.z, toTarget.x) * Mth.RAD_TO_DEG) - 90.0F;
                    float nextYaw = Mth.approachDegrees(mob.getYRot(), desiredYaw, 14.0F);
                    mob.setYRot(nextYaw);
                    mob.yBodyRot = nextYaw;
                    mob.yHeadRot = nextYaw;
                }

                mob.setMoveState(frame.isOnWallOrCeiling()
                        ? WyrmKind.MoveState.CLIMBING
                        : WyrmKind.MoveState.GROUND);
                frame.tickSmooth();
                mob.syncSurfaceFrame();
                return true;
            }
        }

        // 5. Passive wall-latch when walking directly into a climbable cliff/cave wall!
        if (!frame.isAttached() && canAttachNow() && mob.horizontalCollision) {
            Direction facing = mob.getDirection();
            BlockPos wallPos = mob.blockPosition().relative(facing);
            if (SurfaceFrame.isClimbableFace(level, wallPos, facing.getOpposite())) {
                frame.attach(wallPos, facing);
                mob.setNoGravity(true);
                mob.fallDistance = 0.0F;
                mob.setMoveState(WyrmKind.MoveState.CLIMBING);
                frame.tickSmooth();
                mob.syncSurfaceFrame();
                return true;
            }
        }

        // 6. Idle while attached to wall/ceiling (hold position cleanly).
        if (frame.isAttached() && frame.isOnWallOrCeiling()) {
            mob.setNoGravity(true);
            mob.fallDistance = 0.0F;
            mob.setDeltaMovement(frame.currentNormal().scale(-WyrmRules.SURFACE_STICK_PULL * 0.5));
            mob.setMoveState(WyrmKind.MoveState.CLIMBING);
            frame.tickSmooth();
            mob.syncSurfaceFrame();
            return true;
        }

        // Default ground state
        if (frame.isAttached() && !frame.isOnWallOrCeiling()) {
            frame.detach();
        }
        mob.setNoGravity(false);
        frame.tickSmooth();
        mob.syncSurfaceFrame();
        return false;
    }

    /** Searches nearby overhead ceiling blocks (within {@code radius}) for a valid ceiling roost node. */
    public @Nullable BlockPos findNearbyCeilingRoost(int radius, int maxUp) {
        Level level = mob.level();
        BlockPos origin = mob.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                for (int dy = 2; dy <= maxUp; dy++) {
                    BlockPos air = origin.offset(dx, dy, dz);
                    BlockPos ceil = air.above();
                    if (ClimbPathNodeEvaluator.isPassableAir(level, air)
                            && SurfaceFrame.isClimbableFace(level, ceil, Direction.DOWN)) {
                        double d = air.distSqr(origin);
                        if (d < bestDist) {
                            bestDist = d;
                            best = air.immutable();
                        }
                        break;
                    }
                }
            }
        }
        return best;
    }
}
