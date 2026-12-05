package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.plant.SporeMotherEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * Placeholder poses for The Spore Mother.
 *
 * <p>TODO(claude-art): drive real 3D fungal matriarch canopy, tendrils, and bud sacs from here.
 */
public final class SporeMotherPoses {
    private SporeMotherPoses() {}

    public static void apply(HumanoidModel<SporeMotherEntity> model, SporeMotherEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        float pulse = Mth.sin(ageInTicks * 0.09F) * 0.08F;
        if (entity.isGrabbing()) {
            model.rightArm.xRot = -1.35F;
            model.leftArm.xRot = -1.35F;
            return;
        }
        switch (phase) {
            case WINDUP, SIGNAL -> {
                if ("spore_cloud".equals(id)) {
                    model.rightArm.zRot = 1.2F;
                    model.leftArm.zRot = -1.2F;
                } else {
                    model.rightArm.xRot = -1.8F;
                    model.leftArm.xRot = -1.8F;
                }
            }
            case STRIKE -> {
                model.rightArm.xRot = 0.5F;
                model.leftArm.xRot = 0.5F;
            }
            default -> {
                model.rightArm.zRot = 0.2F + pulse;
                model.leftArm.zRot = -0.2F - pulse;
            }
        }
    }
}
