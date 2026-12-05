package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.mobs.plant.RiftVineEntity;
import com.projectzero.mobs.plant.SnapjawEntity;
import com.projectzero.mobs.plant.SpitbloomEntity;
import com.projectzero.mobs.plant.ThornwalkerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Placeholder renderer for Snapjaw, Spitbloom, Thornwalker, and Rift-vine.
 *
 * <p>TODO(claude-art): replace each plant mob with its own custom 3D model and texture.
 */
public class PlantMobRenderer<T extends Mob & EnemyAttackMob>
        extends HumanoidMobRenderer<T, PlantMobRenderer.PlantModel<T>> {
    public static final ResourceLocation SNAPJAW_TEX = ProjectZero.id("textures/entity/snapjaw.png");
    public static final ResourceLocation SPITBLOOM_TEX = ProjectZero.id("textures/entity/spitbloom.png");
    public static final ResourceLocation THORNWALKER_TEX = ProjectZero.id("textures/entity/thornwalker.png");
    public static final ResourceLocation RIFT_VINE_TEX = ProjectZero.id("textures/entity/rift_vine.png");

    public PlantMobRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlantModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        if (entity instanceof SnapjawEntity snap) {
            float sy = snap.isRevealed() ? 0.55F : 0.38F;
            poseStack.scale(0.75F, sy, 0.75F);
        } else if (entity instanceof SpitbloomEntity) {
            poseStack.scale(0.85F, 0.70F, 0.85F);
        } else if (entity instanceof ThornwalkerEntity) {
            poseStack.scale(1.10F, 1.25F, 1.10F);
        } else if (entity instanceof RiftVineEntity) {
            poseStack.scale(0.70F, 1.00F, 0.70F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        if (entity instanceof SnapjawEntity) return SNAPJAW_TEX;
        if (entity instanceof SpitbloomEntity) return SPITBLOOM_TEX;
        if (entity instanceof ThornwalkerEntity) return THORNWALKER_TEX;
        return RIFT_VINE_TEX;
    }

    public static class PlantModel<T extends Mob & EnemyAttackMob> extends HumanoidModel<T> {
        public PlantModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            PlantPoses.apply(this, entity, ageInTicks);
        }
    }
}
