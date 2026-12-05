package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * Placeholder poses for mutated plant mobs (Snapjaw, Spitbloom, Thornwalker, Rift-vine).
 *
 * <p>TODO(claude-art): replace with real 3D plant models & animations.
 */
public final class PlantPoses {
    private PlantPoses() {}

    public static <T extends Mob & EnemyAttackMob> void apply(HumanoidModel<T> model, T entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        float sway = Mth.sin(ageInTicks * 0.08F) * 0.08F;
        model.body.zRot = sway;
        switch (phase) {
            case WINDUP -> {
                model.rightArm.xRot = -1.6F;
                model.leftArm.xRot = -1.6F;
            }
            case SIGNAL -> {
                model.rightArm.xRot = -2.2F;
                model.leftArm.xRot = -2.2F;
                model.head.xRot = -0.35F;
            }
            case STRIKE -> {
                model.rightArm.xRot = 0.6F;
                model.leftArm.xRot = 0.6F;
                model.head.xRot = 0.45F;
            }
            case END_POSE -> {
                model.rightArm.xRot = 0.25F;
                model.leftArm.xRot = 0.25F;
            }
            default -> {
                model.rightArm.zRot = 0.12F + sway;
                model.leftArm.zRot = -0.12F - sway;
            }
        }
    }
}
