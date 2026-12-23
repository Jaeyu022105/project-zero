package com.projectzero.combat.hit;

import com.projectzero.combat.pvp.PvpService;
import com.projectzero.companions.CompanionEntry;
import com.projectzero.companions.CompanionService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Bounding-box intersection tests, line-of-sight filtering, valid-target checks,
 * and soft lock-on target selection for Souls-style melee combat (DESIGN-DOCUMENT.md §26a).
 */
public final class HitShapes {
    private HitShapes() {}

    /** Soft lock-on cone (total 40 degrees -> 20 degrees half-angle). */
    public static final double SOFT_LOCK_HALF_ANGLE_DEG = 20.0;
    public static final double SOFT_LOCK_EXTRA_RANGE = 1.5;
    public static final float SOFT_LOCK_MAX_TURN_DEG = 25.0F;
    /** How far a boss's part may be from its main hitbox and still be found by a swing. */
    private static final double MAX_PART_DISTANCE = 48.0;

    /**
     * Sweeps {@code shape} from {@code attacker}'s current position and {@code attackYaw} and returns
     * every valid living target whose bounding box intersects the shape with clear line of sight.
     */
    public static List<LivingEntity> findTargets(ServerPlayer attacker, HitShape shape,
                                                 double weaponReach, float attackYaw) {
        ServerLevel level = attacker.serverLevel();
        double radius = shape.resolvedRadius(weaponReach);
        double maxSpan = shape.kind() == HitShape.Kind.DISC
                ? shape.offset() + radius + 1.5
                : radius + 1.5;
        Vec3 chest = chestPos(attacker);
        double yBand = Math.max(1.0, shape.heightBand());
        AABB search = new AABB(
                chest.x - maxSpan, chest.y - yBand - 1.5, chest.z - maxSpan,
                chest.x + maxSpan, chest.y + yBand + 1.5, chest.z + maxSpan);

        float rad = attackYaw * ((float) Math.PI / 180.0F);
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);

        List<Entity> candidates = new ArrayList<>(level.getEntities(attacker, search, e -> e.isAlive() && !e.isSpectator()));
        addFarParts(level, attacker, search, candidates);

        List<LivingEntity> hits = new ArrayList<>();
        for (Entity candidate : candidates) {
            LivingEntity living;
            AABB box;
            if (candidate instanceof LivingEntity le) {
                living = le;
                box = le.getBoundingBox();
            } else if (candidate instanceof PartEntity<?> part && part.getParent() instanceof LivingEntity parent) {
                living = parent;
                box = part.getBoundingBox();
            } else {
                continue;
            }
            if (!isValidTarget(attacker, living)) continue;
            if (!intersects(shape, chest, attacker.getY(), fwdX, fwdZ, radius, box)) continue;
            if (!hasClearLineOfSight(level, attacker, chest, box)) continue;
            if (!hits.contains(living)) {
                hits.add(living);
            }
        }
        hits.sort(Comparator.comparingDouble(e -> e.distanceToSqr(attacker)));
        return hits;
    }

    /** Breaks every {@link Breakable} the swing passes through. */
    public static void breakThings(ServerPlayer attacker, HitShape shape, double weaponReach, float attackYaw) {
        double radius = shape.resolvedRadius(weaponReach), span = radius + shape.offset() + 1.5;
        Vec3 chest = chestPos(attacker);
        float rad = attackYaw * ((float) Math.PI / 180.0F);
        double fwdX = -Mth.sin(rad), fwdZ = Mth.cos(rad);
        for (Entity e : attacker.serverLevel().getEntities(attacker, new AABB(chest, chest).inflate(span, 3.0, span),
                e -> e instanceof Breakable b && b.isBreakable())) {
            if (intersects(shape, chest, attacker.getY(), fwdX, fwdZ, radius, e.getBoundingBox())
                    && hasClearLineOfSight(attacker.serverLevel(), attacker, chest, e.getBoundingBox())) ((Breakable) e).breakBy(attacker);
        }
    }

    /**
     * Adds the boss parts inside {@code search} whose owner's main hitbox is outside it. The game only offers an
     * entity's parts once its main hitbox is in the search, so a head held far ahead of the body would be missed.
     */
    private static void addFarParts(ServerLevel level, ServerPlayer attacker, AABB search, List<Entity> candidates) {
        for (LivingEntity owner : level.getEntitiesOfClass(LivingEntity.class, search.inflate(MAX_PART_DISTANCE),
                e -> e != attacker && e.isAlive() && e.isMultipartEntity())) {
            PartEntity<?>[] parts = owner.getParts();
            if (parts == null || owner.getBoundingBox().intersects(search)) continue;
            for (PartEntity<?> part : parts) {
                if (part.isAlive() && part.getBoundingBox().intersects(search)) candidates.add(part);
            }
        }
    }

    /**
     * Which of {@code target}'s hitboxes a swing lands on: of those the shape reaches, the one nearest to where the
     * attacker is looking. For a boss made of parts that may be its head, wing or tail; for anything else, itself.
     */
    public static Entity struckPart(ServerPlayer attacker, LivingEntity target, HitShape shape, double weaponReach, float attackYaw) {
        PartEntity<?>[] parts = target.isMultipartEntity() ? target.getParts() : null;
        if (parts == null || parts.length == 0) return target;
        double radius = shape.resolvedRadius(weaponReach);
        Vec3 chest = chestPos(attacker), eye = attacker.getEyePosition(), look = attacker.getLookAngle();
        float rad = attackYaw * ((float) Math.PI / 180.0F);
        double fwdX = -Mth.sin(rad), fwdZ = Mth.cos(rad);
        List<Entity> boxes = new ArrayList<>(List.of(parts));
        boxes.add(target);
        Entity best = target;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : boxes) {
            AABB box = e.getBoundingBox();
            if (!intersects(shape, chest, attacker.getY(), fwdX, fwdZ, radius, box)
                    || !hasClearLineOfSight(attacker.serverLevel(), attacker, chest, box)) continue;
            // under the crosshair: the nearer the better; otherwise by how far the look is off its middle
            double score = box.contains(eye) ? 0.0 : box.clip(eye, eye.add(look.scale(radius + 8.0)))
                    .map(h -> h.distanceTo(eye) * 0.01).orElseGet(() -> 2.0 - look.dot(box.getCenter().subtract(eye).normalize()));
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    /**
     * Finds the best soft lock-on target within a 40-degree horizontal cone and {@code weaponReach + 1.5} blocks.
     * Works on both client (for body turn) and server (for attack yaw).
     */
    public static @Nullable LivingEntity findSoftLockTarget(Player attacker, double weaponReach, float yawDeg) {
        Level level = attacker.level();
        double range = weaponReach + SOFT_LOCK_EXTRA_RANGE;
        Vec3 chest = chestPos(attacker);
        float rad = yawDeg * ((float) Math.PI / 180.0F);
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);
        double minDot = Math.cos(Math.toRadians(SOFT_LOCK_HALF_ANGLE_DEG));

        AABB search = attacker.getBoundingBox().inflate(range + 1.0, 3.0, range + 1.0);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e != attacker && e.isAlive() && !e.isSpectator())) {
            if (!isSoftLockCandidate(attacker, candidate)) continue;
            AABB box = candidate.getBoundingBox();
            double cx = Mth.clamp(chest.x, box.minX, box.maxX);
            double cz = Mth.clamp(chest.z, box.minZ, box.maxZ);
            double dx = cx - chest.x;
            double dz = cz - chest.z;
            double distSq = dx * dx + dz * dz;
            if (distSq > range * range) continue;

            double centerDx = candidate.getX() - chest.x;
            double centerDz = candidate.getZ() - chest.z;
            double centerLen = Math.hypot(centerDx, centerDz);
            if (centerLen > 0.15) {
                double dot = (centerDx * fwdX + centerDz * fwdZ) / centerLen;
                if (dot < minDot) continue;
            }
            if (!hasClearLineOfSight(level, attacker, chest, box)) continue;
            if (distSq < bestScore) {
                bestScore = distSq;
                best = candidate;
            }
        }
        return best;
    }

    private static boolean isSoftLockCandidate(Player attacker, LivingEntity candidate) {
        if (candidate instanceof OwnableEntity own && attacker.getUUID().equals(own.getOwnerUUID())) {
            return false;
        }
        if (candidate instanceof Player other) {
            if (attacker instanceof ServerPlayer sp && other instanceof ServerPlayer vp) {
                return PvpService.canAttackPlayer(sp, vp);
            }
            return false;
        }
        if (candidate instanceof Enemy) return true;
        if (candidate instanceof net.minecraft.world.entity.Mob mob) {
            return mob.getTarget() == attacker || mob.isAggressive();
        }
        return false;
    }

    /** Valid target filter: excludes self, own tamed pets/companions, allies, and disallowed PvP players. */
    public static boolean isValidTarget(ServerPlayer attacker, LivingEntity target) {
        if (target == attacker || !target.isAlive() || target.isSpectator()) return false;
        if (target instanceof OwnableEntity own && attacker.getUUID().equals(own.getOwnerUUID())) {
            return false;
        }
        // Check companion roster live entities (in case a summon doesn't implement OwnableEntity).
        UUID tid = target.getUUID();
        var compRoster = CompanionService.get(attacker);
        for (CompanionEntry entry : compRoster.entries()) {
            if (tid.equals(entry.liveEntityId())) return false;
        }
        if (target instanceof ServerPlayer victim) {
            return PvpService.canAttackPlayer(attacker, victim);
        }
        if (attacker.isAlliedTo(target)) return false;
        return true;
    }

    /** Exact bounding-box intersection test for ARC, LINE, RING, and DISC shapes. */
    public static boolean intersects(HitShape shape, Vec3 chest, double feetY,
                                     double fwdX, double fwdZ, double radius, AABB box) {
        double minY = shape.kind() == HitShape.Kind.DISC
                ? feetY - 1.5
                : chest.y - shape.heightBand();
        double maxY = shape.kind() == HitShape.Kind.DISC
                ? feetY + Math.max(2.2, shape.heightBand())
                : chest.y + shape.heightBand();
        if (box.maxY < minY || box.minY > maxY) {
            return false;
        }

        double ox = chest.x;
        double oz = chest.z;

        return switch (shape.kind()) {
            case RING -> intersectsRing(ox, oz, shape.innerRadius(), radius, box);
            case DISC -> {
                double cx = ox + fwdX * shape.offset();
                double cz = oz + fwdZ * shape.offset();
                yield distanceSqPointToBoxXZ(cx, cz, box) <= radius * radius;
            }
            case LINE -> intersectsLine(ox, oz, fwdX, fwdZ, radius, Math.max(0.25, shape.width()) * 0.5, box);
            case ARC -> intersectsArc(ox, oz, fwdX, fwdZ, shape.innerRadius(), radius, shape.angleDeg(), box);
        };
    }

    private static boolean intersectsRing(double ox, double oz, double inner, double outer, AABB box) {
        if (distanceSqPointToBoxXZ(ox, oz, box) > outer * outer) return false;
        if (inner <= 0.05) return true;
        return maxCornerDistanceSqXZ(ox, oz, box) >= inner * inner;
    }

    private static boolean intersectsArc(double ox, double oz, double fwdX, double fwdZ,
                                         double inner, double outer, double angleDeg, AABB box) {
        double closestDistSq = distanceSqPointToBoxXZ(ox, oz, box);
        if (closestDistSq > outer * outer) return false;
        if (inner > 0.05 && maxCornerDistanceSqXZ(ox, oz, box) < inner * inner) return false;
        if (angleDeg >= 359.0) return true;
        // Origin inside or touching target's AABB: always hit unless inner radius excludes it.
        if (closestDistSq < 1.0E-4) return inner <= 0.1;

        double halfRad = Math.toRadians(Math.max(5.0, Math.min(360.0, angleDeg)) * 0.5);
        double cosHalf = Math.cos(halfRad);

        // 1. Test closest point on AABB, center, and all 4 horizontal corners.
        double nearX = Mth.clamp(ox, box.minX, box.maxX);
        double nearZ = Mth.clamp(oz, box.minZ, box.maxZ);
        if (pointInConeXZ(ox, oz, fwdX, fwdZ, cosHalf, nearX, nearZ)) return true;

        double midX = (box.minX + box.maxX) * 0.5;
        double midZ = (box.minZ + box.maxZ) * 0.5;
        if (pointInConeXZ(ox, oz, fwdX, fwdZ, cosHalf, midX, midZ)) return true;

        if (pointInConeXZ(ox, oz, fwdX, fwdZ, cosHalf, box.minX, box.minZ)) return true;
        if (pointInConeXZ(ox, oz, fwdX, fwdZ, cosHalf, box.minX, box.maxZ)) return true;
        if (pointInConeXZ(ox, oz, fwdX, fwdZ, cosHalf, box.maxX, box.minZ)) return true;
        if (pointInConeXZ(ox, oz, fwdX, fwdZ, cosHalf, box.maxX, box.maxZ)) return true;

        // 2. Test center ray and the two boundary rays of the arc sector against the 2D AABB
        // (catches giant bosses whose corners lie outside the narrow cone while their body fills it).
        if (rayIntersectsBoxXZ(ox, oz, fwdX, fwdZ, outer, box)) return true;
        double sinH = Math.sin(halfRad);
        double leftX = fwdX * cosHalf - fwdZ * sinH;
        double leftZ = fwdX * sinH + fwdZ * cosHalf;
        if (rayIntersectsBoxXZ(ox, oz, leftX, leftZ, outer, box)) return true;
        double rightX = fwdX * cosHalf + fwdZ * sinH;
        double rightZ = -fwdX * sinH + fwdZ * cosHalf;
        return rayIntersectsBoxXZ(ox, oz, rightX, rightZ, outer, box);
    }

    private static boolean intersectsLine(double ox, double oz, double fwdX, double fwdZ,
                                          double length, double halfWidth, AABB box) {
        // Expand box by halfWidth on X/Z for exact capsule-vs-AABB approximation, then clip segment against it.
        // For exact capsule distance, test segment [origin -> origin + fwd*length] distance to 2D AABB.
        double endX = ox + fwdX * length;
        double endZ = oz + fwdZ * length;
        // Fast check: segment intersects expanded AABB (Minkowski sum with square of halfWidth)
        if (rayIntersectsBoxXZ(ox, oz, fwdX, fwdZ, length, box)) return true;
        // Compute minimum distance from segment to 2D AABB by sampling closest t for each of the 4 corners + clamped endpoints.
        double minDistSq = Math.min(
                distanceSqPointToBoxXZ(ox, oz, box),
                distanceSqPointToBoxXZ(endX, endZ, box));
        double[][] corners = {
                {box.minX, box.minZ}, {box.minX, box.maxZ},
                {box.maxX, box.minZ}, {box.maxX, box.maxZ}
        };
        for (double[] c : corners) {
            double t = Mth.clamp((c[0] - ox) * fwdX + (c[1] - oz) * fwdZ, 0.0, length);
            double px = ox + fwdX * t;
            double pz = oz + fwdZ * t;
            double dSq = distanceSqPointToBoxXZ(px, pz, box);
            if (dSq < minDistSq) minDistSq = dSq;
        }
        // Also check projection of AABB center onto segment.
        double midX = (box.minX + box.maxX) * 0.5;
        double midZ = (box.minZ + box.maxZ) * 0.5;
        double tMid = Mth.clamp((midX - ox) * fwdX + (midZ - oz) * fwdZ, 0.0, length);
        double dMidSq = distanceSqPointToBoxXZ(ox + fwdX * tMid, oz + fwdZ * tMid, box);
        if (dMidSq < minDistSq) minDistSq = dMidSq;

        return minDistSq <= halfWidth * halfWidth;
    }

    private static boolean pointInConeXZ(double ox, double oz, double fwdX, double fwdZ,
                                         double cosHalf, double px, double pz) {
        double dx = px - ox;
        double dz = pz - oz;
        double lenSq = dx * dx + dz * dz;
        if (lenSq < 1.0E-5) return true;
        double dot = (dx * fwdX + dz * fwdZ) / Math.sqrt(lenSq);
        return dot >= cosHalf;
    }

    private static boolean rayIntersectsBoxXZ(double ox, double oz, double dirX, double dirZ,
                                              double maxLen, AABB box) {
        double tMin = 0.0;
        double tMax = maxLen;
        if (Math.abs(dirX) < 1.0E-8) {
            if (ox < box.minX || ox > box.maxX) return false;
        } else {
            double inv = 1.0 / dirX;
            double t1 = (box.minX - ox) * inv;
            double t2 = (box.maxX - ox) * inv;
            if (t1 > t2) { double tmp = t1; t1 = t2; t2 = tmp; }
            tMin = Math.max(tMin, t1);
            tMax = Math.min(tMax, t2);
            if (tMin > tMax) return false;
        }
        if (Math.abs(dirZ) < 1.0E-8) {
            if (oz < box.minZ || oz > box.maxZ) return false;
        } else {
            double inv = 1.0 / dirZ;
            double t1 = (box.minZ - oz) * inv;
            double t2 = (box.maxZ - oz) * inv;
            if (t1 > t2) { double tmp = t1; t1 = t2; t2 = tmp; }
            tMin = Math.max(tMin, t1);
            tMax = Math.min(tMax, t2);
            if (tMin > tMax) return false;
        }
        return tMax >= 0.0 && tMin <= maxLen;
    }

    public static double distanceSqPointToBoxXZ(double px, double pz, AABB box) {
        double cx = Mth.clamp(px, box.minX, box.maxX);
        double cz = Mth.clamp(pz, box.minZ, box.maxZ);
        double dx = cx - px;
        double dz = cz - pz;
        return dx * dx + dz * dz;
    }

    private static double maxCornerDistanceSqXZ(double px, double pz, AABB box) {
        double dx = Math.max(Math.abs(box.minX - px), Math.abs(box.maxX - px));
        double dz = Math.max(Math.abs(box.minZ - pz), Math.abs(box.maxZ - pz));
        return dx * dx + dz * dz;
    }

    public static Vec3 chestPos(LivingEntity entity) {
        return new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() * 0.62, entity.getZ());
    }

    /**
     * Line-of-sight check from attacker's chest to the nearest point on {@code targetBox}.
     * Skips targets behind a full solid block (Task 1 point 5).
     */
    public static boolean hasClearLineOfSight(Level level, Entity attacker, Vec3 chest, AABB targetBox) {
        Vec3 nearest = new Vec3(
                Mth.clamp(chest.x, targetBox.minX, targetBox.maxX),
                Mth.clamp(chest.y, targetBox.minY, targetBox.maxY),
                Mth.clamp(chest.z, targetBox.minZ, targetBox.maxZ));
        // Nudge slightly inward toward box center so a mob flush against a wall doesn't clip the wall behind it.
        Vec3 center = targetBox.getCenter();
        Vec3 end = nearest.lerp(center, 0.08);
        if (chest.distanceToSqr(end) < 0.04) return true;

        BlockHitResult hit = level.clip(new ClipContext(
                chest, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker));
        if (hit.getType() != HitResult.Type.BLOCK) return true;

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        // Only full blocks occlude melee strikes (fences, grass, slabs, open gates don't block).
        return !state.isCollisionShapeFullBlock(level, pos);
    }
}
