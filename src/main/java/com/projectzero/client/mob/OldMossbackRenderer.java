package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.OldMossbackEntity;
import com.projectzero.mobs.rootwalker.RootwalkerRules;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Old Mossback: model, texture and amber eye glow from {@code tools/mobs/treant.py}, scaled to 7 blocks tall. */
public class OldMossbackRenderer extends MobRenderer<OldMossbackEntity, OldMossbackModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/old_mossback.png");
    private static final RenderType EYES = GlowType.of(ProjectZero.id("textures/entity/old_mossback_eyes.png"));

    public OldMossbackRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new OldMossbackModel(ctx.bakeLayer(OldMossbackModel.LAYER)), 1.5F * RootwalkerRules.MOSSBACK_SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    protected void scale(OldMossbackEntity entity, PoseStack poseStack, float partialTick) {
        float s = RootwalkerRules.MOSSBACK_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(OldMossbackEntity entity) {
        return TEXTURE;
    }
}
