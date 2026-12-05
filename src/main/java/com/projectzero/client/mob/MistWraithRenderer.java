package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.sect.MistWraithEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Translucent placeholder renderer for {@link MistWraithEntity}.
 *
 * <p>TODO(claude-art): replace with custom Mist Wraith spirit model and wispy skin.
 */
public class MistWraithRenderer
        extends HumanoidMobRenderer<MistWraithEntity, MistWraithRenderer.WraithModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/mist_wraith.png");

    public MistWraithRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WraithModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(MistWraithEntity entity) {
        return TEXTURE;
    }

    @Override
    protected @Nullable RenderType getRenderType(MistWraithEntity entity, boolean bodyVisible,
                                                 boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(entity));
    }

    public static class WraithModel extends HumanoidModel<MistWraithEntity> {
        public WraithModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(MistWraithEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            MistWraithPoses.apply(this, entity, ageInTicks);
        }
    }
}
