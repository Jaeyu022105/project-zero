package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.glasswing.GlasswingEntity;
import com.projectzero.mobs.glasswing.GlasswingRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Glasswing, drawn at {@link GlasswingRules#SCALE}. The light inside its crystal breathes slowly, climbs before its
 * breath, blazes through the White Glare and goes out as it dies.
 */
public class GlasswingRenderer extends MobRenderer<GlasswingEntity, GlasswingModel> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/glasswing.png");
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/glasswing_glow.png"));

    public GlasswingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GlasswingModel(ctx.bakeLayer(GlasswingModel.LAYER)), 0.7F * GlasswingRules.SCALE);
        this.addLayer(new Light(this));
    }

    private static final class Light extends RenderLayer<GlasswingEntity, GlasswingModel> {
        Light(RenderLayerParent<GlasswingEntity, GlasswingModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, GlasswingEntity e, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            float t = e.syncedPhaseTick();
            EnemyAttackPhase phase = e.syncedAttackPhase();
            float b = 0.62F + 0.14F * Mth.sin(age * 0.07F);
            boolean coil = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
            if ("white_glare".equals(e.syncedAttackId())) {
                if (phase == EnemyAttackPhase.WINDUP) b += t / 100F * 0.4F + 0.12F * Mth.sin(age * (0.3F + t * 0.006F));
                else if (phase == EnemyAttackPhase.SIGNAL || phase == EnemyAttackPhase.STRIKE) b = 1F;
                else b *= 0.35F;                                           // spent
            } else if ("shard_breath".equals(e.syncedAttackId()) && (coil || phase == EnemyAttackPhase.STRIKE)) b = 1F;
            else if (phase == EnemyAttackPhase.STAGGER) b *= 0.45F;
            if (e.isDeadOrDying()) b *= Math.max(0F, 1F - e.deathTime / 70F);
            int v = (int) (Mth.clamp(b, 0F, 1F) * 255);
            if (v < 3) return;
            this.getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOW), 15728640, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, v, v, v));
        }
    }

    @Override
    protected void scale(GlasswingEntity entity, PoseStack pose, float partialTick) {
        pose.scale(GlasswingRules.SCALE, GlasswingRules.SCALE, GlasswingRules.SCALE);
    }

    @Override
    protected float getFlipDegrees(GlasswingEntity entity) {
        return 0.0F;   // the model folds up on its own
    }

    @Override
    public ResourceLocation getTextureLocation(GlasswingEntity entity) {
        return TEXTURE;
    }
}
