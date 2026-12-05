package com.projectzero.client.mob;

import com.projectzero.sect.SectMemberEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Hanging Mist Sect NPCs reusing vanilla {@link PlayerModel}
 * (same pattern as {@code AssociationStaffRenderer}) with role-specific flat 64x64 skins.
 *
 * <p>TODO(claude-art): replace flat placeholder skins under {@code textures/entity/sect/}.
 */
public class SectMemberRenderer
        extends HumanoidMobRenderer<SectMemberEntity, SectMemberRenderer.SectModel> {

    public SectMemberRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SectModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SectMemberEntity entity) {
        return entity.role().texture();
    }

    public static class SectModel extends PlayerModel<SectMemberEntity> {
        public SectModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(SectMemberEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            SectMemberPoses.apply(this, entity, ageInTicks);
        }
    }
}
