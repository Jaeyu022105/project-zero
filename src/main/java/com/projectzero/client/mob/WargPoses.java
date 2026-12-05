package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.orc.WargEntity;
import net.minecraft.client.model.HumanoidModel;

/**
 * Placeholder poses for Warg.
 *
 * <p>TODO(claude-art): drive real 3D quadruped wolf-beast animations from here.
 */
public final class WargPoses {
    private WargPoses() {}

    public static void apply(HumanoidModel<WargEntity> model, WargEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        switch (phase) {
            case WINDUP, SIGNAL -> model.head.xRot = -0.35F;
            case STRIKE -> model.head.xRot = 0.45F;
            default -> {}
        }
    }
}
