package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for Young Wyvern.
 *
 * <p>TODO(claude-art): drive real 3D winged wyvern flaps, swoops, and fire breath from here.
 */
public final class WyvernPoses {
    private WyvernPoses() {}

    public static void apply(HumanoidModel<YoungWyvernEntity> model, YoungWyvernEntity entity, float ageInTicks) {
        float flap = Mth.sin(ageInTicks * 0.22F) * 0.45F;
        model.rightArm.zRot = 1.1F + flap;
        model.leftArm.zRot = -1.1F - flap;
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        if (phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE) {
            model.head.xRot = 0.35F;
        }
    }
}
