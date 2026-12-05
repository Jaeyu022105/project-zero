package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.ape.HouzhanEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for Houzhan, the Cloudstep Ape, with one method per attack.
 *
 * <p>TODO(claude-art): replace with custom 3D tall stone-plated ape model and keyframed poses.
 */
public final class HouzhanPoses {
    private HouzhanPoses() {}

    public static void apply(HumanoidModel<HouzhanEntity> model, HouzhanEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        float progress = Math.min(1.0F, entity.syncedPhaseTick() / 8.0F);
        model.body.xRot = 0.14F + Mth.sin(ageInTicks * 0.12F) * 0.03F;

        switch (phase) {
            case IDLE -> {
                model.rightArm.xRot = -0.65F;
                model.leftArm.xRot = -0.45F;
            }
            case STAGGER -> stagger(model);
            case TRANSITION -> transition(model, ageInTicks);
            default -> {
                switch (id) {
                    case "long_sweep" -> longSweep(model, phase, progress);
                    case "vaulting_drop" -> vaultingDrop(model, phase, progress);
                    case "reaching_thrust" -> reachingThrust(model, phase, progress);
                    case "stone_plum_toss" -> stonePlumToss(model, phase, progress);
                    case "cloud_ride" -> cloudRide(model, phase, progress);
                    case "pillar_slam" -> pillarSlam(model, phase, progress);
                    default -> longSweep(model, phase, progress);
                }
            }
        }
    }

    public static void longSweep(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.body.xRot = 0.45F;
            model.rightArm.xRot = -0.55F;
            model.rightArm.yRot = -1.2F;
        } else {
            model.body.xRot = 0.55F;
            model.rightArm.yRot = 1.25F;
            model.body.yRot = 0.85F;
        }
    }

    public static void vaultingDrop(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.rightArm.xRot = -2.85F;
            model.leftArm.xRot = -2.35F;
        } else {
            model.rightArm.xRot = -0.35F;
            model.leftArm.xRot = -0.35F;
            model.body.xRot = 0.45F;
        }
    }

    public static void reachingThrust(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.rightArm.xRot = -0.45F;
            model.body.yRot = -0.55F;
        } else {
            model.rightArm.xRot = -1.75F;
            model.leftArm.xRot = -1.4F;
            model.body.yRot = 0.35F;
        }
    }

    public static void stonePlumToss(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.leftArm.xRot = -2.65F;
        } else {
            model.leftArm.xRot = -0.65F;
        }
    }

    public static void cloudRide(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.body.xRot = -0.25F;
            model.rightArm.xRot = -2.5F;
        } else {
            model.body.xRot = 0.5F;
            model.rightArm.xRot = -1.65F;
        }
    }

    public static void pillarSlam(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.rightArm.xRot = -3.0F;
            model.leftArm.xRot = -2.8F;
            model.body.xRot = -0.2F;
        } else {
            model.rightArm.xRot = -0.25F;
            model.leftArm.xRot = -0.25F;
            model.body.xRot = 0.55F;
        }
    }

    public static void transition(HumanoidModel<?> model, float ageInTicks) {
        model.head.xRot = -0.5F;
        model.rightArm.xRot = -2.4F + Mth.sin(ageInTicks * 0.4F) * 0.15F;
        model.leftArm.xRot = -2.4F - Mth.sin(ageInTicks * 0.4F) * 0.15F;
    }

    public static void stagger(HumanoidModel<?> model) {
        model.body.xRot = -0.3F;
        model.rightArm.zRot = 0.85F;
        model.leftArm.zRot = -0.85F;
    }
}
