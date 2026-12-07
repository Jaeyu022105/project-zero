package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.OldMossbackEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Old Mossback: model, texture and amber eye glow from {@code tools/mobs/treant.py}, at his real size. */
public class OldMossbackRenderer extends MobRenderer<OldMossbackEntity, OldMossbackModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/old_mossback.png");
    private static final RenderType EYES = RenderType.eyes(ProjectZero.id("textures/entity/old_mossback_eyes.png"));

    public OldMossbackRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new OldMossbackModel(ctx.bakeLayer(OldMossbackModel.LAYER)), 1.5F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(OldMossbackEntity entity) {
        return TEXTURE;
    }
}
