package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.RootwalkerEntity;
import com.projectzero.mobs.rootwalker.RootwalkerRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/**
 * Rootwalker: model and texture from {@code tools/mobs/treant.py}, scaled to 4.5 blocks tall. The sap-green glow in
 * its eye hollows fades in as it wakes and is dark while it sleeps, so a sleeping one passes for a tree.
 */
public class RootwalkerRenderer extends MobRenderer<RootwalkerEntity, RootwalkerModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/rootwalker.png");
    private static final RenderType EYES = GlowType.of(ProjectZero.id("textures/entity/rootwalker_eyes.png"));

    public RootwalkerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new RootwalkerModel(ctx.bakeLayer(RootwalkerModel.LAYER)), 0.9F * RootwalkerRules.ROOTWALKER_SCALE);
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, RootwalkerEntity entity,
                               float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                               float netHeadYaw, float headPitch) {
                float glow = RootwalkerModel.wake(entity);
                if (glow <= 0.02F) return;
                int a = (int) (glow * 255F);
                VertexConsumer vc = buffer.getBuffer(EYES);
                this.getParentModel().renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY,
                        FastColor.ARGB32.color(a, a, a, a));
            }
        });
    }

    @Override
    protected void scale(RootwalkerEntity entity, PoseStack poseStack, float partialTick) {
        float s = RootwalkerRules.ROOTWALKER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(RootwalkerEntity entity) {
        return TEXTURE;
    }
}
