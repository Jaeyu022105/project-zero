package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.client.mount.WingtipTrailRenderer;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Young Wyvern renderer: our own dark-scaled wyvern (DESIGN-DOCUMENT §23f). Model, texture and the
 * ember eye glow come from {@code tools/mobs/wyvern.py}.
 */
public class YoungWyvernRenderer extends MobRenderer<YoungWyvernEntity, YoungWyvernModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/young_wyvern.png");
    private static final RenderType EYES = GlowType.of(ProjectZero.id("textures/entity/young_wyvern_eyes.png"));

    public YoungWyvernRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new YoungWyvernModel(ctx.bakeLayer(YoungWyvernModel.LAYER)), 1.6F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
        // Record exact world-space wingtip positions right after setupAnim & renderToBuffer, using
        // the live PoseStack already configured by LivingEntityRenderer (exact entity lerp, scale,
        // setupRotations, mirrored bodyTilt, -1/-1/1 flip, visualScale, and -1.501 model offset).
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                               YoungWyvernEntity entity, float limbSwing, float limbSwingAmount,
                               float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                com.projectzero.client.mount.RiderSync.capture(entity, poseStack,
                        this.getParentModel().root(), this.getParentModel().bodyPart());
                if (!WingtipTrailRenderer.isWorldEntityRenderActive()) return;
                Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                this.getParentModel().recordWorldWingtips(entity, poseStack, camPos, System.nanoTime());
                if (entity.isBreathing()) this.getParentModel().recordMouth(entity, poseStack, camPos, System.nanoTime());
            }
        });
    }

    @Override
    public void render(YoungWyvernEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        this.shadowRadius = 1.6F * entity.growthScale();
        com.projectzero.client.mount.RiderSync.begin(entity, poseStack);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (com.projectzero.client.mount.TamingMeter.shows(entity.isTamed(), entity.trust(), entity.calmTicks())) {
            com.projectzero.client.mount.TamingMeter.render(poseStack, buffer, entity,
                    entity.getBbHeight() + 0.9F * entity.growthScale(), entity.trust(), entity.trustRequired(),
                    entity.calmTicks(), partialTick);
        }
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
        // Free flight turns the whole body around its centre (pitch and roll, any angle). The tilt is
        // in the entity frame (+z nose); this frame faces -z, so it is turned half around first.
        org.joml.Quaternionf tilt = entity.bodyTilt(partialTick, yBodyRot);
        if (tilt.x != 0.0F || tilt.y != 0.0F || tilt.z != 0.0F) {
            float h = entity.stuntPivotHeight();
            poseStack.translate(0.0F, h, 0.0F);
            poseStack.mulPose(new org.joml.Quaternionf(-tilt.x, tilt.y, -tilt.z, tilt.w));
            poseStack.translate(0.0F, -h, 0.0F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(YoungWyvernEntity entity) {
        return TEXTURE;
    }
}
