package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.rootwalker.OldMossbackEntity;
import net.minecraft.client.model.HumanoidModel;

/**
 * Placeholder poses for Old Mossback.
 *
 * <p>TODO(claude-art): drive real 3D ancient mossy treant animations from here.
 */
public final class OldMossbackPoses {
    private OldMossbackPoses() {}

    public static void apply(HumanoidModel<OldMossbackEntity> model, OldMossbackEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -2.4F;
                model.leftArm.xRot = -2.4F;
            }
            case STRIKE -> {
                model.rightArm.xRot = 0.85F;
                model.leftArm.xRot = 0.85F;
            }
            default -> {}
        }
    }
}
