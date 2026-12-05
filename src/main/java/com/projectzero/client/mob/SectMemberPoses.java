package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.sect.SectMemberEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for Hanging Mist Sect members: dusk meditation kneel/sit, dawn training
 * swings, and Senior Disciple sparring attacks.
 *
 * <p>TODO(claude-art): replace with keyframed sect poses and custom monk robe animations.
 */
public final class SectMemberPoses {
    private SectMemberPoses() {}

    public static void apply(PlayerModel<SectMemberEntity> model,
                             SectMemberEntity entity,
                             float ageInTicks) {
        if (entity.isMeditating() && !entity.isSparring()) {
            // Calm seated/kneeling meditation pose.
            model.body.xRot = 0.08F;
            model.leftLeg.xRot = -1.35F;
            model.rightLeg.xRot = -1.35F;
            model.leftLeg.yRot = 0.35F;
            model.rightLeg.yRot = -0.35F;
            model.leftArm.xRot = -0.75F;
            model.rightArm.xRot = -0.75F;
            model.leftArm.yRot = 0.45F;
            model.rightArm.yRot = -0.45F;
            return;
        }

        if (!entity.isSparring()) return;

        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String attackId = entity.syncedAttackId();
        float progress = Math.min(1.0F, entity.syncedPhaseTick() / 8.0F);

        switch (phase) {
            case IDLE -> {
                model.rightArm.xRot = -0.65F;
                model.leftArm.xRot = -0.55F;
            }
            case STAGGER -> {
                model.body.xRot = -0.25F;
                model.rightArm.zRot = 0.7F;
                model.leftArm.zRot = -0.7F;
            }
            default -> {
                switch (attackId) {
                    case "staff_jab" -> staffJab(model, phase, progress);
                    case "low_sweep" -> lowSweep(model, phase, progress);
                    case "twin_strike" -> twinStrike(model, phase, progress);
                    case "twin_strike_2" -> twinStrike2(model, phase, progress);
                    default -> staffJab(model, phase, progress);
                }
            }
        }
    }

    private static void staffJab(PlayerModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -0.65F;
                model.body.yRot = -0.45F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -1.65F;
                model.leftArm.xRot = -1.2F;
                model.body.yRot = 0.35F;
            }
            case RECOVER -> model.body.yRot = Mth.lerp(progress, 0.35F, 0.0F);
            default -> {}
        }
    }

    private static void lowSweep(PlayerModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.body.xRot = 0.45F;
                model.rightArm.xRot = -0.5F;
                model.rightArm.yRot = -1.1F;
            }
            case STRIKE, END_POSE -> {
                model.body.xRot = 0.55F;
                model.rightArm.xRot = -0.6F;
                model.rightArm.yRot = 1.2F;
                model.body.yRot = 0.85F;
            }
            case RECOVER -> {
                model.body.xRot = Mth.lerp(progress, 0.55F, 0.0F);
                model.body.yRot = Mth.lerp(progress, 0.85F, 0.0F);
            }
            default -> {}
        }
    }

    private static void twinStrike(PlayerModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.2F;
                model.body.yRot = -0.4F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.6F;
                model.body.yRot = 0.45F;
            }
            default -> {}
        }
    }

    private static void twinStrike2(PlayerModel<?> model, EnemyAttackPhase phase, float progress) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.5F;
                model.leftArm.xRot = -2.0F;
            }
            case STRIKE, END_POSE -> {
                model.rightArm.xRot = -0.4F;
                model.leftArm.xRot = -0.4F;
                model.body.xRot = 0.25F;
            }
            case RECOVER -> model.body.xRot = Mth.lerp(progress, 0.25F, 0.0F);
            default -> {}
        }
    }
}
