package com.projectzero.client.koi;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.koi.KoiEntity;
import com.projectzero.koi.KoiVariety;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Draws a koi in the skin of its variety; a manakoi's lines glow in dark water. */
public class KoiRenderer extends MobRenderer<KoiEntity, KoiModel> {
    private static final ResourceLocation[][] SKINS = new ResourceLocation[KoiVariety.values().length][KoiVariety.SHEETS];
    private static final RenderType[] GLOW = new RenderType[KoiVariety.SHEETS];

    static {
        for (KoiVariety v : KoiVariety.values()) for (int i = 0; i < KoiVariety.SHEETS; i++)
            SKINS[v.ordinal()][i] = ProjectZero.id("textures/entity/koi/" + v.id() + "_" + i + ".png");
        for (int i = 0; i < KoiVariety.SHEETS; i++) GLOW[i] = GlowType.of(ProjectZero.id("textures/entity/koi/manakoi_glow_" + i + ".png"));
    }

    /** Set while {@link KoiThroughWater} draws the fish over the water. */
    boolean throughWater;

    public KoiRenderer(EntityRendererProvider.Context c) {
        super(c, new KoiModel(c.bakeLayer(KoiModel.LAYER)), 0.3F);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, KoiEntity e, float limb, float amount, float partial, float age, float yaw, float pitch) {
                if (e.variety() != KoiVariety.MANAKOI || e.isInvisible()) return;
                int k = (int) (190 + 60 * Mth.sin(age * 0.07F + e.getId()));
                getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOW[e.sheet()]), 0xF000F0, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, k, k, k));
            }
        });
    }

    @Override
    public void render(KoiEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = 0.3F * e.size();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void scale(KoiEntity e, PoseStack pose, float partial) {
        float s = 0.5F * e.size();              // the model is drawn at twice the size
        pose.scale(s, s, s);
    }

    @Override
    protected void setupRotations(KoiEntity e, PoseStack pose, float bob, float bodyYaw, float partial, float scale) {
        super.setupRotations(e, pose, bob, bodyYaw, partial, scale);
        if (!e.isInWater()) {                   // on land it lies on its side
            pose.translate(0.12F * e.size(), 0.12F * e.size(), 0F);
            pose.mulPose(Axis.ZP.rotationDegrees(90F));
        }
    }

    @Nullable
    @Override
    protected RenderType getRenderType(KoiEntity e, boolean visible, boolean translucent, boolean outline) {
        return throughWater ? RenderType.entityTranslucentCull(getTextureLocation(e)) : super.getRenderType(e, visible, translucent, outline);
    }

    @Override
    protected boolean shouldShowName(KoiEntity e) { return !throughWater && super.shouldShowName(e); }

    @Override
    public ResourceLocation getTextureLocation(KoiEntity e) {
        return SKINS[e.variety().ordinal()][e.sheet()];
    }
}
