package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.orc.AbstractOrcEntity;
import net.minecraft.client.model.HumanoidModel;

/**
 * Placeholder poses for Orc mobs & The Orc Warboss.
 *
 * <p>TODO(claude-art): drive real 3D orc musculature, cleavers, bone staves, and charge poses here.
 */
public final class OrcPoses {
    private OrcPoses() {}

    public static <T extends AbstractOrcEntity> void apply(HumanoidModel<T> model, T entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        switch (phase) {
            case WINDUP -> {
                if ("shoulder_charge".equals(id) || "warg_charge".equals(id)) {
                    model.body.xRot = 0.35F;
                    model.rightArm.xRot = -0.8F;
                } else {
                    model.rightArm.xRot = -2.2F;
                    model.leftArm.xRot = -0.9F;
                }
            }
            case SIGNAL -> {
                if ("war_cry".equals(id) || "raise_bone_shield".equals(id)) {
                    model.rightArm.xRot = -2.8F;
                    model.leftArm.xRot = -2.8F;
                    model.head.xRot = -0.45F;
                } else {
                    model.rightArm.xRot = -2.5F;
                }
            }
            case STRIKE -> {
                model.rightArm.xRot = 0.75F;
                model.body.xRot = 0.25F;
            }
            case END_POSE -> model.rightArm.xRot = 0.35F;
            default -> {}
        }
    }
}
