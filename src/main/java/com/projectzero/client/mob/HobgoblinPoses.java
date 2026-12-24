package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.hobgoblin.AbstractHobgoblinEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for all three Hobgoblin roles: raised shield wall, spear thrusts/sweeps,
 * Captain cleave/combo, horn blow channel, and stagger.
 *
 * <p>TODO(claude-art): replace the bodies of these methods with keyframed poses and custom
 * hobgoblin model parts. Keep the method names and parameter signatures stable.
 */
public final class HobgoblinPoses {
    private HobgoblinPoses() {}

    public static void apply(HumanoidModel<AbstractHobgoblinEntity> model,
                             AbstractHobgoblinEntity entity,
                             float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String attackId = entity.syncedAttackId();
        float progress = Math.min(1.0F, entity.syncedPhaseTick() / 8.0F);

        float breath = Mth.sin(ageInTicks * 0.12F) * 0.025F;
        model.body.xRot = breath;

        if (entity.isHornChanneling()) {
            hornBlow(model, ageInTicks);
            return;
        }

        // Raised offhand shield pose tells the player when the front 120° wall is closed.
        if (entity.isShieldRaised()) {
            model.leftArm.xRot = -1.15F;
            model.leftArm.yRot = 0.65F;
            model.leftArm.zRot = 0.15F;
        }

        switch (phase) {
            case IDLE -> {}
            case STAGGER -> stagger(model, progress);
            default -> {
                switch (attackId) {
                    case "shield_bash" -> shieldBash(model, phase, progress);
                    case "short_chop" -> shortChop(model, phase, progress);
                    case "spear_thrust" -> spearThrust(model, phase, progress);
                    case "spear_sweep" -> spearSweep(model, phase, progress);
                    case "captain_cleave" -> captainCleave(model, phase, progress);
                    case "captain_combo" -> captainCombo(model, phase, progress);
                    case "captain_combo_2" -> captainCombo2(model, phase, progress);
                    default -> shortChop(model, phase, progress);
                }
            }
        }
    }

    public static void shieldBash(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.leftArm.xRot = -1.35F;
                model.leftArm.yRot = 0.85F;
                model.body.yRot = 0.35F;
            }
            case STRIKE, END_POSE -> {
                model.leftArm.xRot = -1.65F;
                model.leftArm.yRot = 0.35F;
                model.body.xRot = 0.25F;
                model.body.yRot = -0.35F;
            }
            case RECOVER -> {
                model.body.xRot = Mth.lerp(progress, 0.25F, 0.0F);
                model.body.yRot = Mth.lerp(progress, -0.35F, 0.0F);
            }
            default -> {}
        }
    }

    public static void shortChop(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.3F;
                model.rightArm.zRot = 0.3F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.5F;
                model.body.yRot = 0.3F;
            }
            case RECOVER -> {
                model.rightArm.xRot = Mth.lerp(progress, -0.5F, -0.15F);
                model.body.yRot = Mth.lerp(progress, 0.3F, 0.0F);
            }
            default -> {}
        }
    }

    public static void spearThrust(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        KinModel.stab(model, phase, progress);
        switch (phase) {
            case WINDUP -> {
                model.rightArm.xRot = -0.75F;
                model.rightArm.zRot = 0.35F;
                model.body.yRot = -0.45F;
            }
            case SIGNAL -> {
                model.rightArm.xRot = -0.55F;
                model.body.yRot = -0.55F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -1.65F;
                model.leftArm.xRot = -1.2F;
                model.body.yRot = 0.35F;
            }
            case RECOVER -> {
                model.rightArm.xRot = Mth.lerp(progress, -1.65F, -0.3F);
                model.body.yRot = Mth.lerp(progress, 0.35F, 0.0F);
            }
            default -> {}
        }
    }

    public static void spearSweep(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -1.35F;
                model.rightArm.yRot = -1.1F;
                model.body.yRot = -0.65F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -1.25F;
                model.rightArm.yRot = 1.15F;
                model.body.yRot = 0.7F;
            }
            case RECOVER -> {
                model.rightArm.yRot = Mth.lerp(progress, 1.15F, 0.0F);
                model.body.yRot = Mth.lerp(progress, 0.7F, 0.0F);
            }
            default -> {}
        }
    }

    public static void captainCleave(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.75F;
                model.rightArm.zRot = 0.45F;
                model.body.yRot = -0.5F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.45F;
                model.rightArm.yRot = 0.75F;
                model.body.yRot = 0.65F;
                model.body.xRot = 0.2F;
            }
            case RECOVER -> {
                model.rightArm.xRot = Mth.lerp(progress, -0.45F, -0.2F);
                model.body.yRot = Mth.lerp(progress, 0.65F, 0.0F);
            }
            default -> {}
        }
    }

    public static void captainCombo(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.1F;
                model.rightArm.yRot = -0.8F;
                model.body.yRot = -0.45F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.95F;
                model.rightArm.yRot = 0.85F;
                model.body.yRot = 0.5F;
            }
            case RECOVER -> model.body.yRot = Mth.lerp(progress, 0.5F, 0.0F);
            default -> {}
        }
    }

    public static void captainCombo2(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.85F;
                model.leftArm.xRot = -2.35F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.35F;
                model.leftArm.xRot = -0.35F;
                model.body.xRot = 0.25F;
            }
            case RECOVER -> {
                model.rightArm.xRot = Mth.lerp(progress, -0.35F, -0.2F);
                model.body.xRot = Mth.lerp(progress, 0.25F, 0.0F);
            }
            default -> {}
        }
    }

    public static void hornBlow(HumanoidModel<?> model, float ageInTicks) {
        model.head.xRot = -0.35F;
        model.leftArm.xRot = -1.9F;
        model.leftArm.yRot = 0.55F;
        model.rightArm.xRot = -0.6F + Mth.sin(ageInTicks * 0.25F) * 0.08F;
    }

    public static void stagger(HumanoidModel<?> model, float progress) {
        model.body.xRot = -0.25F;
        model.head.xRot = -0.35F;
        model.rightArm.xRot = -0.3F;
        model.rightArm.zRot = 0.75F;
        model.leftArm.xRot = -0.3F;
        model.leftArm.zRot = -0.75F;
    }
}
