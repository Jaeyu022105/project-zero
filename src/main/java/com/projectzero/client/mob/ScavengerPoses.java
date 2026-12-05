package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.scavenger.RiftScavengerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder crouched poses for the Rift Scavenger so every attack phase is readable in testing.
 *
 * <p>TODO(claude-art): replace the bodies of these methods with keyframed poses and custom
 * Rift Scavenger model parts. Keep the method names and parameter signatures stable.
 */
public final class ScavengerPoses {
    private ScavengerPoses() {}

    public static void apply(HumanoidModel<RiftScavengerEntity> model,
                             RiftScavengerEntity entity,
                             float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String attackId = entity.syncedAttackId();
        float progress = Math.min(1.0F, entity.syncedPhaseTick() / 8.0F);

        // Hunched predator posture baseline.
        float breath = Mth.sin(ageInTicks * 0.16F) * 0.04F;
        model.body.xRot = 0.38F + breath;
        model.head.xRot -= 0.25F;

        switch (phase) {
            case IDLE -> {
                model.rightArm.xRot = -0.85F + model.rightArm.xRot * 0.35F;
                model.leftArm.xRot = -0.85F + model.leftArm.xRot * 0.35F;
                model.rightArm.zRot = 0.2F;
                model.leftArm.zRot = -0.2F;
            }
            case STAGGER -> stagger(model, progress);
            default -> {
                switch (attackId) {
                    case "pounce" -> pounce(model, phase, progress);
                    case "claw_flurry" -> clawFlurry(model, phase, progress);
                    case "claw_flurry_2" -> clawFlurry2(model, phase, progress);
                    default -> clawFlurry(model, phase, progress);
                }
            }
        }
    }

    public static void pounce(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP -> {
                // Coils low to the ground.
                model.body.xRot = 0.68F;
                model.rightArm.xRot = 0.35F;
                model.leftArm.xRot = 0.35F;
            }
            case SIGNAL -> {
                model.body.xRot = 0.78F;
                model.rightArm.xRot = 0.55F;
                model.leftArm.xRot = 0.55F;
                model.head.xRot = -0.45F;
            }
            case STRIKE, END_POSE -> {
                // Stretches forward claws-first.
                model.body.xRot = 0.25F;
                model.rightArm.xRot = -2.1F;
                model.leftArm.xRot = -2.1F;
            }
            case RECOVER -> {
                float p = Math.min(1.0F, progress);
                model.body.xRot = Mth.lerp(p, 0.25F, 0.38F);
                model.rightArm.xRot = Mth.lerp(p, -2.1F, -0.85F);
                model.leftArm.xRot = Mth.lerp(p, -2.1F, -0.85F);
            }
            default -> {}
        }
    }

    public static void clawFlurry(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.0F;
                model.rightArm.zRot = 0.65F;
                model.body.yRot = -0.4F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.45F;
                model.rightArm.yRot = 0.8F;
                model.body.yRot = 0.45F;
            }
            case RECOVER -> {
                float p = Math.min(1.0F, progress);
                model.rightArm.xRot = Mth.lerp(p, -0.45F, -0.85F);
                model.body.yRot = Mth.lerp(p, 0.45F, 0.0F);
            }
            default -> {}
        }
    }

    public static void clawFlurry2(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.leftArm.xRot = -2.0F;
                model.leftArm.zRot = -0.65F;
                model.body.yRot = 0.4F;
            }
            case STRIKE, END_POSE -> {
                model.leftArm.xRot = -0.45F;
                model.leftArm.yRot = -0.8F;
                model.body.yRot = -0.45F;
            }
            case RECOVER -> {
                float p = Math.min(1.0F, progress);
                model.leftArm.xRot = Mth.lerp(p, -0.45F, -0.85F);
                model.body.yRot = Mth.lerp(p, -0.45F, 0.0F);
            }
            default -> {}
        }
    }

    public static void stagger(HumanoidModel<?> model, float progress) {
        model.body.xRot = -0.25F;
        model.head.xRot = -0.45F;
        model.rightArm.xRot = -0.3F;
        model.rightArm.zRot = 0.7F;
        model.leftArm.xRot = -0.3F;
        model.leftArm.zRot = -0.7F;
    }
}
