package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * The five winged wild kinds (DESIGN-DOCUMENT §26d): {@link WyrmModel} on the kind's {@link WyrmRigs.Rig}, its
 * texture and a glow layer (eyes, the Cinderhorn's ember seams, the Rimecrest's crystals). On a wall or ceiling
 * the whole body turns onto the surface ({@code SurfaceFrame}), belly to the stone.
 */
public class WyrmRenderer extends MobRenderer<AbstractWyrmEntity, WyrmModel> {
    private final WyrmRigs.Rig rig;
    private final ResourceLocation texture;

    public WyrmRenderer(EntityRendererProvider.Context ctx, WyrmRigs.Rig rig) {
        super(ctx, new WyrmModel(ctx.bakeLayer(rig.layer()), rig), rig.drake() ? 1.3F : 1.0F);
        this.rig = rig;
        this.texture = ProjectZero.id("textures/entity/wyrm/" + rig.id() + ".png");
        RenderType glow = GlowType.of(ProjectZero.id("textures/entity/wyrm/" + rig.id() + "_glow.png"));
        // Measures the animated body each frame so the rider moves with it (client/mount/RiderSync).
        this.addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight,
                               AbstractWyrmEntity entity, float limbSwing, float limbSwingAmount, float partialTick,
                               float ageInTicks, float netHeadYaw, float headPitch) {
                if (entity.isBreathing() && com.projectzero.client.mount.WingtipTrailRenderer.isWorldEntityRenderActive()) {
                    this.getParentModel().recordMouth(entity, poseStack,
                            net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
                }
                if (entity.isVehicle()) {
                    com.projectzero.client.mount.RiderSync.capture(entity, poseStack,
                            this.getParentModel().root(), this.getParentModel().bodyPart());
                }
            }
        });
        com.projectzero.mobs.drake.WyrmKind kind = com.projectzero.mobs.drake.WyrmKind.byId(rig.id());
        if (kind == null || !kind.isAncient()) this.addLayer(new WyrmMarksLayer(this, rig.id()));   // there is only one of each ancient dragon
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    @Override
    public void render(AbstractWyrmEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        if (entity.isVehicle()) com.projectzero.client.mount.RiderSync.begin(entity, poseStack);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (com.projectzero.client.mount.TamingMeter.shows(entity.isTamed(), entity.trust(), entity.calmTicks())) {
            com.projectzero.client.mount.TamingMeter.render(poseStack, buffer, entity,
                    entity.getBbHeight() + 0.6F, entity.trust(), entity.trustRequired(), entity.calmTicks(), partialTick);
        }
    }

    @Override
    protected void scale(AbstractWyrmEntity entity, PoseStack poseStack, float partialTick) {
        float s = rig.scale();
        poseStack.scale(s, s, s);
    }

    @Override
    protected void setupRotations(AbstractWyrmEntity entity, PoseStack poseStack, float bob, float yBodyRot,
                                  float partialTick, float scale) {
        // The pose is already scaled by the entity scale here, and the hitbox height includes it: the pivot
        // (the hitbox middle, where the rider's seat turns too) is h / scale in this space.
        float h = entity.getBbHeight() * 0.5F / Math.max(0.01F, scale);
        // Climbing: set the turned body onto the stone (the hitbox can't turn with it; AbstractWyrmEntity).
        net.minecraft.world.phys.Vec3 contact = entity.contactShift(partialTick);
        if (contact.lengthSqr() > 1.0E-6) {
            float inv = 1.0F / Math.max(0.01F, scale);
            poseStack.translate(contact.x * inv, contact.y * inv, contact.z * inv);
        }
        poseStack.translate(0.0F, h, 0.0F);
        poseStack.mulPose(entity.surfaceFrame().surfaceTiltQuaternion(partialTick));
        poseStack.translate(0.0F, -h, 0.0F);
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);
        // Flight turns the whole body about its middle (pitch and roll, any angle), as the Ember Wyvern's
        // renderer does (owner 2026-12-14: the new wyverns' model did not follow the mouse or A/D). The tilt
        // is in the entity frame (+z nose); this frame faces -z, so x and z swap sign.
        org.joml.Quaternionf tilt = entity.bodyTilt(partialTick, yBodyRot);
        if (tilt.x != 0.0F || tilt.y != 0.0F || tilt.z != 0.0F) {
            poseStack.translate(0.0F, h, 0.0F);
            poseStack.mulPose(new org.joml.Quaternionf(-tilt.x, tilt.y, -tilt.z, tilt.w));
            poseStack.translate(0.0F, -h, 0.0F);
        }
    }

    @Override
    protected float getWhiteOverlayProgress(AbstractWyrmEntity entity, float partialTick) {
        return entity.specialFlashTicks() > 0 ? 0.55F : 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractWyrmEntity entity) {
        return texture;
    }
}
