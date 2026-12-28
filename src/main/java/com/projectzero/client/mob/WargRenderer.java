package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.OrcRules;
import com.projectzero.mobs.orc.WargEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Bloodmoon Warg: model, texture and ember eye glow from {@code tools/mobs/warg.py}, scaled to ~1.84 blocks tall. */
public class WargRenderer extends MobRenderer<WargEntity, WargModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/warg.png");
    private static final RenderType EYES = GlowType.of(ProjectZero.id("textures/entity/warg_eyes.png"));

    public WargRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WargModel(ctx.bakeLayer(WargModel.LAYER)), 0.8F * OrcRules.WARG_SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    protected void scale(WargEntity entity, PoseStack poseStack, float partialTick) {
        float s = OrcRules.WARG_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(WargEntity entity) {
        return TEXTURE;
    }
}
