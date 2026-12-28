package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.ApeRules;
import com.projectzero.mobs.ape.HouzhanEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Houzhan, the Cloudstep Ape (DESIGN-DOCUMENT §22c): model, texture and amber eye glow from
 * {@code tools/mobs/houzhan.py}, scaled by {@link ApeRules#HOUZHAN_SCALE} to tower ~6.2 blocks tall.
 */
public class HouzhanRenderer extends MobRenderer<HouzhanEntity, HouzhanModel<HouzhanEntity>> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/houzhan.png");
    static final RenderType EYES = GlowType.of(ProjectZero.id("textures/entity/houzhan_eyes.png"));

    public HouzhanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HouzhanModel<>(ctx.bakeLayer(HouzhanModel.LAYER)), 1.0F * ApeRules.HOUZHAN_SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffer,
                               int packedLight, HouzhanEntity entity, float limbSwing, float limbSwingAmount,
                               float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                // Eyes stay shut/dim while resting on the throne, then flare open on the intro beat.
                if (entity.isRestingOnThrone() || entity.deathTime > 20) return;
                super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount,
                        partialTicks, ageInTicks, netHeadYaw, headPitch);
            }

            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    protected float getFlipDegrees(HouzhanEntity entity) {
        // Keep Houzhan upright during his kneel-and-mist-clearing death beat instead of tipping sideways.
        return 0.0F;
    }

    @Override
    protected void scale(HouzhanEntity entity, PoseStack poseStack, float partialTick) {
        float s = ApeRules.HOUZHAN_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(HouzhanEntity entity) {
        return TEXTURE;
    }
}
