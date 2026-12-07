package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.WargEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Bloodmoon Warg: model, texture and ember eye glow from {@code tools/mobs/warg.py}, at its real size. */
public class WargRenderer extends MobRenderer<WargEntity, WargModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/warg.png");
    private static final RenderType EYES = RenderType.eyes(ProjectZero.id("textures/entity/warg_eyes.png"));

    public WargRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WargModel(ctx.bakeLayer(WargModel.LAYER)), 0.8F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(WargEntity entity) {
        return TEXTURE;
    }
}
