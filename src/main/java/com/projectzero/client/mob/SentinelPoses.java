package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.sentinel.RiftboundSentinelEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for the Riftbound Sentinel so every attack phase is readable during testing.
 *
 * <p>TODO(claude-art): replace the bodies of these methods with keyframed poses and custom
 * Riftbound Sentinel model parts. Keep the method names and parameter signatures stable.
 */
public final class SentinelPoses {
    private SentinelPoses() {}

    public static void apply(HumanoidModel<RiftboundSentinelEntity> model,
                             RiftboundSentinelEntity entity,
                             float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String attackId = entity.syncedAttackId();
        float progress = Math.min(1.0F, entity.syncedPhaseTick() / 12.0F);

        // Subtle idle breathing on top of vanilla walk/idle pose.
        float breath = Mth.sin(ageInTicks * 0.08F) * 0.03F;
        model.body.xRot += breath;

        switch (phase) {
            case IDLE -> {
                // Heavy two-handed resting stance.
                model.rightArm.xRot = model.rightArm.xRot * 0.5F - 0.35F;
                model.leftArm.xRot = model.leftArm.xRot * 0.5F - 0.25F;
                model.leftArm.yRot = 0.25F;
            }
            case STAGGER -> stagger(model, progress);
            case TRANSITION -> transition(model, progress);
            default -> {
                switch (attackId) {
                    case "overhead_chop" -> overheadChop(model, phase, progress);
                    case "held_chop" -> heldChop(model, phase, progress);
                    case "wide_sweep", "three_cut_2" -> wideSweep(model, phase, progress);
                    case "piercing_thrust", "three_cut_3" -> piercingThrust(model, phase, progress);
                    case "three_cut_chain" -> threeCutChain(model, phase, progress);
                    case "crystal_slam" -> crystalSlam(model, phase, progress);
                    default -> overheadChop(model, phase, progress);
                }
            }
        }
    }

    public static void overheadChop(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = Mth.lerp(p, -0.4F, -2.7F);
                model.leftArm.xRot = Mth.lerp(p, -0.3F, -2.4F);
                model.body.xRot = Mth.lerp(p, 0.0F, -0.22F);
            }
            case SIGNAL -> {
                model.rightArm.xRot = -2.85F;
                model.leftArm.xRot = -2.55F;
                model.body.xRot = -0.26F;
            }
            case STRIKE -> {
                model.rightArm.xRot = -0.15F;
                model.leftArm.xRot = -0.25F;
                model.body.xRot = 0.32F;
            }
            case END_POSE -> {
                model.rightArm.xRot = -0.1F;
                model.leftArm.xRot = -0.2F;
                model.body.xRot = 0.28F;
            }
            case RECOVER -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = Mth.lerp(p, -0.1F, -0.35F);
                model.leftArm.xRot = Mth.lerp(p, -0.2F, -0.25F);
                model.body.xRot = Mth.lerp(p, 0.28F, 0.0F);
            }
            default -> {}
        }
    }

    public static void heldChop(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        // Same overhead silhouette as overheadChop, held high for the delayed beat.
        overheadChop(model, phase, progress);
    }

    public static void wideSweep(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = -1.2F;
                model.rightArm.yRot = Mth.lerp(p, 0.0F, -1.25F);
                model.rightArm.zRot = Mth.lerp(p, 0.0F, 0.9F);
                model.body.yRot = Mth.lerp(p, 0.0F, -0.55F);
            }
            case SIGNAL -> {
                model.rightArm.xRot = -1.3F;
                model.rightArm.yRot = -1.35F;
                model.rightArm.zRot = 1.0F;
                model.body.yRot = -0.65F;
            }
            case STRIKE -> {
                model.rightArm.xRot = -1.25F;
                model.rightArm.yRot = 1.15F;
                model.rightArm.zRot = -0.4F;
                model.body.yRot = 0.65F;
            }
            case END_POSE -> {
                model.rightArm.xRot = -1.1F;
                model.rightArm.yRot = 1.0F;
                model.body.yRot = 0.55F;
            }
            case RECOVER -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = Mth.lerp(p, -1.1F, -0.35F);
                model.rightArm.yRot = Mth.lerp(p, 1.0F, 0.0F);
                model.body.yRot = Mth.lerp(p, 0.55F, 0.0F);
            }
            default -> {}
        }
    }

    public static void piercingThrust(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        KinModel.stab(model, phase, progress);
        switch (phase) {
            case WINDUP -> {
                model.rightArm.xRot = -0.6F;
                model.rightArm.zRot = 0.45F;
                model.body.xRot = 0.15F;
                model.body.yRot = -0.45F;
            }
            case SIGNAL -> {
                model.rightArm.xRot = -0.5F;
                model.rightArm.zRot = 0.55F;
                model.body.xRot = 0.22F;
                model.body.yRot = -0.55F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -1.55F;
                model.rightArm.yRot = 0.1F;
                model.leftArm.xRot = 0.4F;
                model.body.xRot = 0.35F;
                model.body.yRot = 0.25F;
            }
            case RECOVER -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = Mth.lerp(p, -1.55F, -0.35F);
                model.body.xRot = Mth.lerp(p, 0.35F, 0.0F);
                model.body.yRot = Mth.lerp(p, 0.25F, 0.0F);
            }
            default -> {}
        }
    }

    public static void threeCutChain(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        overheadChop(model, phase, progress);
    }

    public static void crystalSlam(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = Mth.lerp(p, -0.5F, -3.0F);
                model.leftArm.xRot = Mth.lerp(p, -0.4F, -2.9F);
                model.body.xRot = Mth.lerp(p, 0.0F, -0.35F);
            }
            case SIGNAL -> {
                model.rightArm.xRot = -3.1F;
                model.leftArm.xRot = -3.0F;
                model.body.xRot = -0.4F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = 0.25F;
                model.leftArm.xRot = 0.2F;
                model.body.xRot = 0.55F;
            }
            case RECOVER -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = Mth.lerp(p, 0.25F, -0.35F);
                model.leftArm.xRot = Mth.lerp(p, 0.2F, -0.25F);
                model.body.xRot = Mth.lerp(p, 0.55F, 0.0F);
            }
            default -> {}
        }
    }

    public static void stagger(HumanoidModel<?> model, float progress) {
        model.body.xRot = 0.42F;
        model.head.xRot = 0.55F;
        model.rightArm.xRot = 0.3F;
        model.rightArm.zRot = 0.35F;
        model.leftArm.xRot = 0.3F;
        model.leftArm.zRot = -0.35F;
    }

    public static void transition(HumanoidModel<?> model, float progress) {
        // Plants blade down and rears head back to roar.
        model.rightArm.xRot = -0.75F;
        model.leftArm.xRot = -0.75F;
        model.rightArm.yRot = -0.3F;
        model.leftArm.yRot = 0.3F;
        model.head.xRot = -0.5F;
        model.body.xRot = -0.2F;
    }
}
