package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.magus.RiftMagusEntity;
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
 * Rift Magus: a masked mage in Ascendant Hex robes (the robe model, through the armor layer). It
 * floats with its legs hanging and arms held out at its sides; while casting both hands lift.
 * The orbs are server particles. TODO(claude-art): its own crown of rift shards.
 */
public class RiftMagusRenderer extends HumanoidMobRenderer<RiftMagusEntity, RiftMagusRenderer.Model> {
    private static final ResourceLocation TEX = ProjectZero.id("textures/entity/rift_magus.png");

    public RiftMagusRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(RiftMagusEntity entity) {
        return TEX;
    }

    public static class Model extends PlayerModel<RiftMagusEntity> {
        public Model(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(RiftMagusEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
            super.setupAnim(e, 0F, 0F, age, netHeadYaw, headPitch);
            float sway = Mth.sin(age * 0.08F);
            rightLeg.xRot = 0.25F + sway * 0.05F;
            leftLeg.xRot = 0.15F - sway * 0.05F;
            rightArm.zRot = 0.45F + sway * 0.05F;
            leftArm.zRot = -0.45F - sway * 0.05F;
            rightArm.xRot = -0.2F;
            leftArm.xRot = -0.2F;
            EnemyAttackPhase phase = e.syncedAttackPhase();
            if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
                rightArm.xRot = -2.4F;
                leftArm.xRot = -2.4F;
                rightArm.zRot = 0.3F;
                leftArm.zRot = -0.3F;
            } else if (phase == EnemyAttackPhase.STRIKE) {
                rightArm.xRot = -1.5F;
                leftArm.xRot = -1.5F;
            }
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }
    }
}
