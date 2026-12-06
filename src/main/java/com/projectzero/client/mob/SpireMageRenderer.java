package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.magic.tower.SpireMageEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Azure Spire mages: the player body with a role face (textures/entity/spire/), wearing real mage
 * robes through the armor layer, so the 3D robe, hat and skirt render on them as on players.
 * While casting (wind-up and signal) the staff arm lifts toward the target.
 */
public class SpireMageRenderer extends HumanoidMobRenderer<SpireMageEntity, SpireMageRenderer.Model> {
    public SpireMageRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(SpireMageEntity entity) {
        return entity.role().texture();
    }

    public static class Model extends PlayerModel<SpireMageEntity> {
        public Model(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(SpireMageEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
            super.setupAnim(e, limbSwing, limbSwingAmount, age, netHeadYaw, headPitch);
            EnemyAttackPhase phase = e.syncedAttackPhase();
            if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
                rightArm.xRot = -1.5F + headPitch * Mth.DEG_TO_RAD;
                rightArm.yRot = -0.1F + netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
                leftArm.xRot = -0.9F + Mth.sin(age * 0.6F) * 0.05F;
                leftArm.zRot = 0.35F;
            } else if (phase == EnemyAttackPhase.STRIKE) {
                rightArm.xRot = -1.8F;
                leftArm.xRot = -1.2F;
            }
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }
    }
}
