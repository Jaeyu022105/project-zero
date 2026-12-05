package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.sect.MistWraithEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder floating spirit poses for {@link MistWraithEntity}.
 *
 * <p>TODO(claude-art): replace with custom translucent Mist Wraith model and flowing animations.
 */
public final class MistWraithPoses {
    private MistWraithPoses() {}

    public static void apply(HumanoidModel<MistWraithEntity> model,
                             MistWraithEntity entity,
                             float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String attackId = entity.syncedAttackId();
        float sway = Mth.sin(ageInTicks * 0.12F) * 0.08F;

        model.body.xRot = 0.12F + sway;
        model.leftLeg.xRot = 0.25F;
        model.rightLeg.xRot = 0.25F;

        switch (phase) {
            case IDLE -> {
                model.rightArm.xRot = -1.1F + sway;
                model.leftArm.xRot = -1.1F - sway;
            }
            case STAGGER -> {
                model.body.xRot = -0.35F;
                model.rightArm.zRot = 0.85F;
                model.leftArm.zRot = -0.85F;
            }
            default -> {
                if ("mist_wail".equals(attackId)) {
                    model.head.xRot = -0.55F;
                    model.rightArm.xRot = -2.4F;
                    model.leftArm.xRot = -2.4F;
                    model.rightArm.zRot = 0.55F;
                    model.leftArm.zRot = -0.55F;
                } else {
                    boolean left = "mist_claw_left".equals(attackId);
                    var arm = left ? model.leftArm : model.rightArm;
                    if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
                        arm.xRot = -2.5F;
                        arm.zRot = left ? -0.5F : 0.5F;
                    } else {
                        arm.xRot = -0.45F;
                        arm.yRot = left ? -0.75F : 0.75F;
                    }
                }
            }
        }
    }
}
