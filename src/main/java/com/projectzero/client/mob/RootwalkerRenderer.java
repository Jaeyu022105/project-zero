package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.RootwalkerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Rootwalker (C-B rank Plant).
 *
 * <p>TODO(claude-art): swap to custom 3D tree-trunk disguise & uprooted treant model.
 */
public class RootwalkerRenderer
        extends HumanoidMobRenderer<RootwalkerEntity, RootwalkerRenderer.RootwalkerModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/rootwalker.png");

    public RootwalkerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new RootwalkerModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.75F);
    }

    @Override
    protected void scale(RootwalkerEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.30F, 1.48F, 1.30F);
    }

    @Override
    public ResourceLocation getTextureLocation(RootwalkerEntity entity) {
        return TEXTURE;
    }

    public static class RootwalkerModel extends HumanoidModel<RootwalkerEntity> {
        public RootwalkerModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(RootwalkerEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            RootwalkerPoses.apply(this, entity, ageInTicks);
        }
    }
}
