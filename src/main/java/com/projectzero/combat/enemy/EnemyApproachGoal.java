package com.projectzero.combat.enemy;

import com.projectzero.mobs.beast.AbstractBeastEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Replaces vanilla {@code MeleeAttackGoal} for framework mobs: approaches the target to
 * {@code preferredDistance}, circles in short bouts between attacks and holds its ground in between, and yields completely
 * while {@link EnemyAttackController} is executing an attack, stagger, or transition. A mob that has just noticed its
 * target stands and stares first; some beasts then stalk closer, a few slow steps at a time, before they rush in.
 */
public class EnemyApproachGoal extends Goal {
    private final PathfinderMob mob;
    private EnemyAttackController controller;
    private final double speedModifier;
    private final double preferredDistance;
    private final float strafeSpeed;

    private int repathTicks = 0;
    private int strafeDir = 1;
    private int strafeFlipTicks = 0;
    private boolean circling = true;
    private boolean noticed;
    private int stalkTicks = 0;

    public EnemyApproachGoal(PathfinderMob mob, EnemyAttackController controller,
                             double speedModifier, double preferredDistance, float strafeSpeed) {
        this.mob = mob;
        this.controller = controller;
        this.speedModifier = speedModifier;
        this.preferredDistance = preferredDistance;
        this.strafeSpeed = strafeSpeed > 1.0F ? 0.35F : Math.max(0.0F, strafeSpeed);
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private EnemyAttackController resolveController() {
        if (controller == null && mob instanceof EnemyAttackMob attackMob) {
            controller = attackMob.attackController();
        }
        return controller;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        EnemyAttackController ctrl = resolveController();
        return target != null && target.isAlive() && (ctrl == null || ctrl.isIdle());
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = mob.getTarget();
        EnemyAttackController ctrl = resolveController();
        return target != null && target.isAlive() && (ctrl == null || ctrl.isIdle());
    }

    @Override
    public void start() {
        repathTicks = 0;
        stalkTicks = 0;
        strafeDir = mob.getRandom().nextBoolean() ? 1 : -1;
        strafeFlipTicks = 30 + mob.getRandom().nextInt(30);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        mob.getMoveControl().strafe(0.0F, 0.0F);
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;

        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double dist = mob.distanceTo(target);

        EnemyAttackController ctrl = resolveController();
        if (ctrl != null && ctrl.isNoticing()) {
            mob.getNavigation().stop();
            mob.getMoveControl().strafe(0.0F, 0.0F);
            noticed = true;
            return;
        }
        if (noticed) {
            noticed = false;
            repathTicks = 0;
            if (mob instanceof AbstractBeastEntity && dist > 8.0 && mob.getRandom().nextInt(5) < 2) stalkTicks = 50 + mob.getRandom().nextInt(30);
        }
        if (stalkTicks > 0 && (--stalkTicks == 0 || dist < 7.0 || mob.hurtTime > 0)) {
            stalkTicks = 0;
            repathTicks = 0;                              // and now it rushes
        }

        if (--strafeFlipTicks <= 0) {
            circling = !circling;
            if (circling && mob.getRandom().nextInt(3) != 0) strafeDir = -strafeDir;
            strafeFlipTicks = circling ? 22 + mob.getRandom().nextInt(28) : 12 + mob.getRandom().nextInt(20);
        }

        if (dist > preferredDistance + 0.75) {
            mob.getMoveControl().strafe(0.0F, 0.0F);
            if (stalkTicks > 0 && stalkTicks % 26 < 8) {      // a foot in the air, waiting
                mob.getNavigation().stop();
                repathTicks = 0;
                return;
            }
            if (--repathTicks <= 0) {
                repathTicks = 4 + mob.getRandom().nextInt(4);
                mob.getNavigation().moveTo(target, stalkTicks > 0 ? speedModifier * 0.5 : speedModifier);
            }
        } else {
            mob.getNavigation().stop();
            float forward = dist < preferredDistance - 1.1 ? -0.35F : 0.0F;
            mob.getMoveControl().strafe(forward, circling ? strafeDir * strafeSpeed : 0.0F);
        }
    }
}
