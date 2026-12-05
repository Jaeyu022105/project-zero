package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.OldMossbackEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Old Mossback (C-rank Cloud Forest biome lord).
 *
 * <p>TODO(claude-art): swap to custom 3D ancient mossy treant lord model.
 */
public class OldMossbackRenderer
        extends HumanoidMobRenderer<OldMossbackEntity, OldMossbackRenderer.OldMossbackModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/old_mossback.png");

    public OldMossbackRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new OldMossbackModel(ctx.bakeLayer(ModelLayers.PLAYER)), 1.25F);
    }

    @Override
    protected void scale(OldMossbackEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.75F, 1.72F, 1.75F);
    }

    @Override
    public ResourceLocation getTextureLocation(OldMossbackEntity entity) {
        return TEXTURE;
    }

    public static class OldMossbackModel extends HumanoidModel<OldMossbackEntity> {
        public OldMossbackModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(OldMossbackEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            OldMossbackPoses.apply(this, entity, ageInTicks);
        }
    }
}
