package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.trimaw.TrimawEntity;
import com.projectzero.mobs.trimaw.TrimawHead;
import com.projectzero.mobs.trimaw.TrimawRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Trimaw, drawn at {@link TrimawRules#SCALE}. Each head keeps its own light in its own texture: while it lives its
 * eyes, mouth and crystals glow, and once it dies that light goes out and cold grey stone is drawn over it.
 */
public class TrimawRenderer extends MobRenderer<TrimawEntity, TrimawModel> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/trimaw.png");
    private static final RenderType BODY_GLOW = GlowType.of(ProjectZero.id("textures/entity/trimaw_glow_body.png"));
    private static final RenderType[] HEAD_GLOW = new RenderType[3];
    private static final RenderType[] HEAD_DEAD = new RenderType[3];

    static {
        for (int i = 0; i < 3; i++) {
            String key = TrimawHead.byIndex(i).key;
            HEAD_GLOW[i] = GlowType.of(ProjectZero.id("textures/entity/trimaw_glow_" + key + ".png"));
            HEAD_DEAD[i] = RenderType.entityCutoutNoCull(ProjectZero.id("textures/entity/trimaw_dead_" + key + ".png"));
        }
    }

    public TrimawRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new TrimawModel(ctx.bakeLayer(TrimawModel.LAYER)), 0.7F * TrimawRules.SCALE);
        this.addLayer(new HeadsLayer(this));
    }

    private static final class HeadsLayer extends RenderLayer<TrimawEntity, TrimawModel> {
        HeadsLayer(RenderLayerParent<TrimawEntity, TrimawModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, TrimawEntity e, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            TrimawModel model = this.getParentModel();
            if (!e.isDeadOrDying()) {
                model.renderToBuffer(pose, buffers.getBuffer(BODY_GLOW), LIGHT_FULL, OverlayTexture.NO_OVERLAY, -1);
            }
            for (int i = 0; i < 3; i++) {
                if (e.isHeadDead(TrimawHead.byIndex(i))) {
                    model.renderToBuffer(pose, buffers.getBuffer(HEAD_DEAD[i]), light,
                            getOverlayCoords(e, 0.0F), -1);
                } else {
                    model.renderToBuffer(pose, buffers.getBuffer(HEAD_GLOW[i]), LIGHT_FULL, OverlayTexture.NO_OVERLAY, -1);
                }
            }
        }

        private static final int LIGHT_FULL = 15728640;
    }

    @Override
    protected void scale(TrimawEntity entity, PoseStack poseStack, float partialTick) {
        float s = TrimawRules.SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    protected float getFlipDegrees(TrimawEntity entity) {
        return 0.0F;   // the model folds up on its own
    }

    @Override
    public ResourceLocation getTextureLocation(TrimawEntity entity) {
        return TEXTURE;
    }
}
