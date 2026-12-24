package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.goblin.AbstractGoblinEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for all four Goblin roles so every attack, channel, flee, and stagger
 * is readable in testing.
 *
 * <p>TODO(claude-art): replace the bodies of these methods with keyframed poses and custom
 * goblin model parts. Keep the method names and parameter signatures stable.
 */
public final class GoblinPoses {
    private GoblinPoses() {}

    public static void apply(HumanoidModel<AbstractGoblinEntity> model,
                             AbstractGoblinEntity entity,
                             float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String attackId = entity.syncedAttackId();
        float progress = Math.min(1.0F, entity.syncedPhaseTick() / 8.0F);

        // Slight crouched posture baseline.
        float breath = Mth.sin(ageInTicks * 0.18F) * 0.03F;
        model.body.xRot = 0.16F + breath;

        if (entity.isChanneling()) {
            plantTotem(model, ageInTicks);
            return;
        }
        if (entity.isFleeing() && phase == EnemyAttackPhase.IDLE) {
            flee(model, ageInTicks);
            return;
        }

        switch (phase) {
            case IDLE -> {}
            case STAGGER -> stagger(model, progress);
            default -> {
                switch (attackId) {
                    case "knife_rush" -> knifeRush(model, phase, progress);
                    case "double_stab" -> doubleStab(model, phase, progress);
                    case "double_stab_2" -> doubleStab2(model, phase, progress);
                    case "sling_stone" -> slingStone(model, phase, progress);
                    case "sling_volley" -> slingVolley(model, phase, progress);
                    case "staff_poke" -> staffPoke(model, phase, progress);
                    case "curse" -> curse(model, phase, progress);
                    case "club_swing" -> clubSwing(model, phase, progress);
                    default -> knifeRush(model, phase, progress);
                }
            }
        }
    }

    public static void knifeRush(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        KinModel.stab(model, phase, progress);
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.body.xRot = 0.45F;
                model.rightArm.xRot = 0.55F;
                model.leftArm.xRot = -0.35F;
            }
            case STRIKE, END_POSE -> {
                model.body.xRot = 0.30F;
                model.rightArm.xRot = -1.75F;
                model.body.yRot = 0.35F;
            }
            case RECOVER -> {
                model.rightArm.xRot = Mth.lerp(progress, -1.75F, -0.2F);
                model.body.yRot = Mth.lerp(progress, 0.35F, 0.0F);
            }
            default -> {}
        }
    }

    public static void doubleStab(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        KinModel.stab(model, phase, progress);
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -0.5F;
                model.rightArm.zRot = 0.4F;
                model.body.yRot = -0.35F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -1.6F;
                model.body.yRot = 0.35F;
            }
            case RECOVER -> model.rightArm.xRot = Mth.lerp(progress, -1.6F, -0.2F);
            default -> {}
        }
    }

    public static void doubleStab2(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        KinModel.stab(model, phase, progress);
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.leftArm.xRot = -0.5F;
                model.leftArm.zRot = -0.4F;
                model.body.yRot = 0.35F;
            }
            case STRIKE, END_POSE -> {
                model.leftArm.xRot = -1.6F;
                model.body.yRot = -0.35F;
            }
            case RECOVER -> model.leftArm.xRot = Mth.lerp(progress, -1.6F, -0.2F);
            default -> {}
        }
    }

    public static void slingStone(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP -> {
                // Overhead sling spin tell.
                model.rightArm.xRot = -2.6F;
                model.rightArm.zRot = 0.45F;
            }
            case SIGNAL -> {
                model.rightArm.xRot = -2.9F;
                model.body.yRot = -0.45F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.95F;
                model.body.yRot = 0.35F;
            }
            case RECOVER -> model.rightArm.xRot = Mth.lerp(progress, -0.95F, -0.2F);
            default -> {}
        }
    }

    public static void slingVolley(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.85F;
                model.leftArm.xRot = -1.2F;
                model.body.xRot = -0.15F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.75F;
                model.leftArm.xRot = -0.4F;
                model.body.xRot = 0.3F;
            }
            case RECOVER -> model.rightArm.xRot = Mth.lerp(progress, -0.75F, -0.2F);
            default -> {}
        }
    }

    public static void staffPoke(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        KinModel.stab(model, phase, progress);
        switch (phase) {
            case WINDUP, SIGNAL -> model.rightArm.xRot = -0.6F;
            case STRIKE, END_POSE -> model.rightArm.xRot = -1.65F;
            case RECOVER -> model.rightArm.xRot = Mth.lerp(progress, -1.65F, -0.2F);
            default -> {}
        }
    }

    public static void curse(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP -> {
                model.rightArm.xRot = -2.35F;
                model.leftArm.xRot = -1.85F;
                model.head.xRot = -0.25F;
            }
            case SIGNAL -> {
                model.rightArm.xRot = -2.65F;
                model.leftArm.xRot = -2.25F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -1.45F;
                model.leftArm.xRot = -1.45F;
                model.body.xRot = 0.25F;
            }
            case RECOVER -> {
                model.rightArm.xRot = Mth.lerp(progress, -1.45F, -0.2F);
                model.leftArm.xRot = Mth.lerp(progress, -1.45F, -0.2F);
            }
            default -> {}
        }
    }

    public static void clubSwing(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.5F;
                model.rightArm.zRot = 0.35F;
                model.body.yRot = -0.35F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.45F;
                model.body.yRot = 0.45F;
            }
            case RECOVER -> {
                model.rightArm.xRot = Mth.lerp(progress, -0.45F, -0.2F);
                model.body.yRot = Mth.lerp(progress, 0.45F, 0.0F);
            }
            default -> {}
        }
    }

    public static void plantTotem(HumanoidModel<?> model, float ageInTicks) {
        float slam = Mth.sin(ageInTicks * 0.45F) * 0.25F;
        model.body.xRot = 0.35F;
        model.rightArm.xRot = -2.2F + slam;
        model.leftArm.xRot = -2.2F + slam;
    }

    public static void flee(HumanoidModel<?> model, float ageInTicks) {
        float wave = Mth.sin(ageInTicks * 0.6F) * 0.35F;
        model.rightArm.xRot = -2.4F + wave;
        model.leftArm.xRot = -2.4F - wave;
        model.body.xRot = 0.3F;
    }

    public static void stagger(HumanoidModel<?> model, float progress) {
        model.body.xRot = -0.25F;
        model.head.xRot = -0.4F;
        model.rightArm.xRot = -0.3F;
        model.rightArm.zRot = 0.7F;
        model.leftArm.xRot = -0.3F;
        model.leftArm.zRot = -0.7F;
    }
}
