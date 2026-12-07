package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Young Wyvern renderer: our own dark-scaled wyvern (DESIGN-DOCUMENT §23f). Model, texture and the
 * ember eye glow come from {@code tools/mobs/wyvern.py}.
 */
public class YoungWyvernRenderer extends MobRenderer<YoungWyvernEntity, YoungWyvernModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/young_wyvern.png");
    private static final RenderType EYES = RenderType.eyes(ProjectZero.id("textures/entity/young_wyvern_eyes.png"));

    public YoungWyvernRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new YoungWyvernModel(ctx.bakeLayer(YoungWyvernModel.LAYER)), 1.6F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public void render(YoungWyvernEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        this.shadowRadius = 1.6F * entity.growthScale();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected void scale(YoungWyvernEntity entity, PoseStack poseStack, float partialTick) {
        // Young: about 7 blocks of wingspan and 4.5 blocks nose to tail; it grows with its stage
        // (juvenile x1.5, adult x2.3) while the hitbox stays capped (WyvernRules.MAX_HITBOX_*).
        float s = entity.visualScale();
        poseStack.scale(s, s, s);
    }

    @Override
    protected void setupRotations(YoungWyvernEntity entity, PoseStack poseStack, float bob, float yBodyRot,
                                  float partialTick, float scale) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);
        // Loops and barrel rolls turn the whole body around its centre (the rider follows through
        // YoungWyvernEntity.getPassengerAttachmentPoint and WyvernRiderPose).
        float pitch = entity.stuntPitch(partialTick);
        float roll = entity.stuntRoll(partialTick);
        if (pitch != 0.0F || roll != 0.0F) {
            float h = entity.stuntPivotHeight();
            poseStack.translate(0.0F, h, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-roll));
            poseStack.translate(0.0F, -h, 0.0F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(YoungWyvernEntity entity) {
        return TEXTURE;
    }
}
