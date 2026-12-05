package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.ape.MistMacaqueEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for Mist Macaques.
 *
 * <p>TODO(claude-art): replace with custom Mist Macaque 3D monkey model and animations.
 */
public final class MistMacaquePoses {
    private MistMacaquePoses() {}

    public static void apply(HumanoidModel<MistMacaqueEntity> model, MistMacaqueEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        model.body.xRot = 0.35F + Mth.sin(ageInTicks * 0.2F) * 0.04F;

        if (phase == EnemyAttackPhase.STAGGER) {
            model.body.xRot = -0.25F;
            model.rightArm.zRot = 0.7F;
            model.leftArm.zRot = -0.7F;
            return;
        }
        if (phase != EnemyAttackPhase.IDLE) {
            if ("leap_scratch".equals(id)) {
                leapScratch(model, phase);
            } else {
                snatchSwipe(model, phase);
            }
        }
    }

    public static void snatchSwipe(HumanoidModel<?> model, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.rightArm.xRot = -1.9F;
            model.body.yRot = -0.45F;
        } else {
            model.rightArm.xRot = -0.45F;
            model.body.yRot = 0.45F;
        }
    }

    public static void leapScratch(HumanoidModel<?> model, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            model.body.xRot = 0.65F;
            model.rightArm.xRot = 0.4F;
            model.leftArm.xRot = 0.4F;
        } else {
            model.body.xRot = 0.2F;
            model.rightArm.xRot = -2.0F;
            model.leftArm.xRot = -2.0F;
        }
    }
}
