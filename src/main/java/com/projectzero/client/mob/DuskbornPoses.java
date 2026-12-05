package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.duskborn.AbstractDuskbornEntity;
import net.minecraft.client.model.HumanoidModel;

/**
 * Placeholder poses for Duskborn mobs.
 *
 * <p>TODO(claude-art): drive real 3D shadow-spirit robes, blades, bows, and wardens from here.
 */
public final class DuskbornPoses {
    private DuskbornPoses() {}

    public static <T extends AbstractDuskbornEntity> void apply(HumanoidModel<T> model, T entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        switch (phase) {
            case WINDUP, SIGNAL -> {
                model.rightArm.xRot = -1.9F;
                model.leftArm.xRot = -1.1F;
            }
            case STRIKE -> {
                model.rightArm.xRot = 0.65F;
                model.leftArm.xRot = 0.25F;
            }
            default -> {}
        }
    }
}
