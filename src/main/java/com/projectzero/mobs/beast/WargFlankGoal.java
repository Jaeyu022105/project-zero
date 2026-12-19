package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyAttackMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/**
 * Pack flanking for the Bloodmoon Warg (roster round 1): when a packmate is already closer to the shared
 * target, this warg swings wide to the target's side (left or right, fixed per warg) before it closes in,
 * so a pack comes at you from several directions instead of in a queue.
 */
public class WargFlankGoal extends Goal {
    private final PathfinderMob mob;
    private final Class<? extends PathfinderMob> packClass;
    private final int side;
    private Vec3 flankSpot = Vec3.ZERO;
    private int cooldown;
    private int runTicks;

    public WargFlankGoal(PathfinderMob mob, Class<? extends PathfinderMob> packClass) {
        this.mob = mob;
        this.packClass = packClass;
        this.side = (mob.getUUID().getLeastSignificantBits() & 1L) == 0 ? 1 : -1;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) return false;
        if (mob instanceof EnemyAttackMob am && !am.attackController().isIdle()) return false;
        double myDist = mob.distanceToSqr(target);
        if (myDist < 9.0 || myDist > 24.0 * 24.0) return false;
        List<? extends PathfinderMob> mates = mob.level().getEntitiesOfClass(packClass,
                target.getBoundingBox().inflate(12.0),
                m -> m != mob && m.isAlive() && m.getTarget() == target && m.distanceToSqr(target) < myDist);
        if (mates.isEmpty()) return false;
        PathfinderMob lead = mates.get(0);
        Vec3 fromLead = lead.position().subtract(target.position()).multiply(1, 0, 1);
        if (fromLead.lengthSqr() < 1.0E-3) fromLead = mob.position().subtract(target.position()).multiply(1, 0, 1);
        if (fromLead.lengthSqr() < 1.0E-3) return false;
        Vec3 dir = fromLead.normalize().yRot((float) Math.toRadians(BeastRules.WARG_FLANK_ANGLE_DEG * side));
        flankSpot = target.position().add(dir.scale(BeastRules.WARG_FLANK_DISTANCE));
        return true;
    }

    @Override
    public void start() {
        runTicks = 0;
        mob.getNavigation().moveTo(flankSpot.x, flankSpot.y, flankSpot.z, 1.2);
    }

    @Override
    public boolean canContinueToUse() {
        return runTicks < 60 && mob.getTarget() != null
                && mob.position().distanceToSqr(flankSpot) > 2.25
                && !(mob instanceof EnemyAttackMob am && !am.attackController().isIdle());
    }

    @Override
    public void tick() {
        runTicks++;
        if (mob.getTarget() != null) mob.getLookControl().setLookAt(mob.getTarget(), 30F, 30F);
        if (runTicks % 10 == 0) mob.getNavigation().moveTo(flankSpot.x, flankSpot.y, flankSpot.z, 1.2);
    }

    @Override
    public void stop() {
        cooldown = 50;   // then the normal approach takes it in from the flank
    }
}
