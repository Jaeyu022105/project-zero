package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.rootwalker.RootwalkerEntity;
import net.minecraft.client.model.HumanoidModel;

/**
 * Placeholder poses for Rootwalker (rigid tree-trunk stance while asleep; heavy swings when awake).
 *
 * <p>TODO(claude-art): drive real 3D treant bark/branch/root animations from here.
 */
public final class RootwalkerPoses {
    private RootwalkerPoses() {}

    public static void apply(HumanoidModel<RootwalkerEntity> model, RootwalkerEntity entity, float ageInTicks) {
        if (!entity.isAwake()) {
            // Stand straight and motionless like a tree trunk.
            model.head.xRot = 0.0F;
            model.head.yRot = 0.0F;
            model.rightArm.xRot = 0.0F;
            model.leftArm.xRot = 0.0F;
            model.rightArm.zRot = 0.02F;
            model.leftArm.zRot = -0.02F;
            model.rightLeg.xRot = 0.0F;
            model.leftLeg.xRot = 0.0F;
            return;
        }
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.3F;
                model.leftArm.xRot = -2.3F;
            }
            case STRIKE -> {
                model.rightArm.xRot = 0.7F;
                model.leftArm.xRot = 0.7F;
            }
            default -> {}
        }
    }
}
