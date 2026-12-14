package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.SerpentSegmentEntity;
import com.projectzero.mobs.drake.StormthreadSerpentEntity;
import com.projectzero.mobs.drake.WyrmKind;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Temporary placeholder renderer for all six wild wyvern, drake, and sky-serpent kinds
 * (DESIGN-DOCUMENT.md §26d). Reuses {@link YoungWyvernModel#LAYER} and
 * {@link YoungWyvernRenderer#TEXTURE} scaled to each kind's hitbox (and simple cubes for
 * {@link StormthreadSerpentEntity}'s head + 12 trailing segments).
 *
 * <p><b>No new art is created here.</b> Claude replaces this renderer with bespoke 3D models,
 * textures, and animations in the art pass:
 * <ul>
 *     <li>TODO(claude-art) {@code gloomhollow_wyvern} (WYVERN, 2.2x1.6, wingReach 0.8):
 *         bat-like cave wyvern; folded wing-arms reach forward like a grounded bat/Tigrex; pale
 *         eyeless or milky-eyed snout, dark slate-charcoal hide, membrane tears, hanging ceiling
 *         roost pose + wall-crawl gait reading {@link AbstractWyrmEntity#surfaceFrame()}.</li>
 *     <li>TODO(claude-art) {@code reedmire_wyvern} (WYVERN, 2.6x1.4, wingReach 0.8):
 *         low, wide-bellied swamp wyvern; mossy olive-brown scales, webbed claws, heavy paddle tail,
 *         amber eyes, low half-submerged swim pose and short glide pose.</li>
 *     <li>TODO(claude-art) {@code rimecrest_wyvern} (WYVERN, 2.8x1.8, wingReach 0.8):
 *         sleek pale-ice and slate-blue frost wyvern; jagged ice-crystal crest along head and tail,
 *         wide feathered/ragged frost wings, tuck-and-dive pose for {@code dive_strike}.</li>
 *     <li>TODO(claude-art) {@code cragback_drake} (DRAKE, 3.0x2.0):
 *         four-legged winged mountain drake (true six-limbed dragon plan); heavy stone-grey and ochre
 *         ridged back plates, stout digging claws for cliff climbing, tucked wings on ledges.</li>
 *     <li>TODO(claude-art) {@code cinderhorn_drake} (DRAKE, 3.6x2.4):
 *         massive four-legged winged volcanic drake; charcoal obsidian scales, glowing ember seams,
 *         twin swept-back blazing horns for {@code horn_charge}, towering heavy wingbeats.</li>
 *     <li>TODO(claude-art) {@code stormthread_serpent} (SERPENT, head + 12 segments 1.2x1.2):
 *         wingless Eastern sky serpent (~16 blocks long); horned Whiskered dragon head, slender
 *         cloud-teal &amp; storm-indigo scaled body with dorsal storm-mane fins and crackling cyan
 *         arc lines down all 12 segments (bright flash when {@code specialFlashTicks() > 0}).</li>
 * </ul>
 */
public class WyrmPlaceholderRenderer extends EntityRenderer<AbstractWyrmEntity> {
    private static final float BASE_WYVERN_W = 2.6F;
    private static final float BASE_WYVERN_H = 1.8F;

    private final ModelPart wyvernRoot;
    private final ModelPart serpentCube;

    public WyrmPlaceholderRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.9F;
        this.wyvernRoot = context.bakeLayer(YoungWyvernModel.LAYER);
        this.serpentCube = createPlaceholderCube();
    }

    private static ModelPart createPlaceholderCube() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("cube",
                CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractWyrmEntity entity) {
        return YoungWyvernRenderer.TEXTURE;
    }

    @Override
    public void render(AbstractWyrmEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity instanceof StormthreadSerpentEntity serpent) {
            renderSerpentPlaceholder(serpent, partialTick, poseStack, buffer, packedLight);
            super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
            return;
        }

        WyrmKind kind = entity.wyrmKind();
        float scaleX = kind.width() / BASE_WYVERN_W;
        float scaleY = kind.height() / BASE_WYVERN_H;
        float scale = (scaleX + scaleY) * 0.5F;
        int overlay = OverlayTexture.pack(OverlayTexture.u(entity.specialFlashTicks() > 0 ? 1.0F : 0.0F),
                OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));

        poseStack.pushPose();
        // Rotate around entity center using smooth SurfaceFrame quaternion when climbing/roosting.
        float halfH = entity.getBbHeight() * 0.5F;
        poseStack.translate(0.0, halfH, 0.0);
        poseStack.mulPose(entity.surfaceFrame().surfaceTiltQuaternion(partialTick));
        poseStack.translate(0.0, -halfH, 0.0);

        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0, -1.501, 0.0);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity)));
        wyvernRoot.render(poseStack, vc, packedLight, overlay);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void renderSerpentPlaceholder(StormthreadSerpentEntity serpent, float partialTick,
                                          PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        boolean flash = serpent.specialFlashTicks() > 0;
        int overlay = OverlayTexture.pack(OverlayTexture.u(flash ? 1.0F : 0.0F),
                OverlayTexture.v(serpent.hurtTime > 0 || serpent.deathTime > 0));
        int light = flash ? 0xF000F0 : packedLight;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(serpent)));

        // Head cube (slightly larger than body segments to read clearly in playtests).
        double hx = Mth.lerp(partialTick, serpent.xo, serpent.getX());
        double hy = Mth.lerp(partialTick, serpent.yo, serpent.getY());
        double hz = Mth.lerp(partialTick, serpent.zo, serpent.getZ());
        float headYaw = Mth.rotLerp(partialTick, serpent.yRotO, serpent.getYRot());

        poseStack.pushPose();
        poseStack.translate(0.0, 0.6, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-headYaw));
        poseStack.scale(1.15F, 1.05F, 1.35F);
        serpentCube.render(poseStack, vc, light, overlay);
        poseStack.popPose();

        // 12 trailing body cubes at each live SerpentSegmentEntity world offset.
        SerpentSegmentEntity[] parts = serpent.segments();
        for (int i = 0; i < parts.length; i++) {
            SerpentSegmentEntity seg = parts[i];
            double sx = Mth.lerp(partialTick, seg.xo, seg.getX()) - hx;
            double sy = Mth.lerp(partialTick, seg.yo, seg.getY()) - hy;
            double sz = Mth.lerp(partialTick, seg.zo, seg.getZ()) - hz;
            float segYaw = Mth.rotLerp(partialTick, seg.yRotO, seg.getYRot());
            // Taper gently toward the tail tip.
            float taper = 1.0F - (i / (float) parts.length) * 0.42F;

            poseStack.pushPose();
            poseStack.translate(sx, sy + 0.6, sz);
            poseStack.mulPose(Axis.YP.rotationDegrees(-segYaw));
            poseStack.scale(taper, taper, taper * 1.15F);
            serpentCube.render(poseStack, vc, light, overlay);
            poseStack.popPose();
        }
    }
}
