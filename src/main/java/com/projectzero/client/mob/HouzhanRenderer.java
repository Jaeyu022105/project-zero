package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.HouzhanEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Houzhan, the Cloudstep Ape (DESIGN-DOCUMENT §22c): model, texture and amber eye glow from
 * {@code tools/mobs/houzhan.py}. Drawn at his real size (about 2.75 blocks hunched), no scaling.
 */
public class HouzhanRenderer extends MobRenderer<HouzhanEntity, HouzhanModel<HouzhanEntity>> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/houzhan.png");
    static final RenderType EYES = RenderType.eyes(ProjectZero.id("textures/entity/houzhan_eyes.png"));

    public HouzhanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HouzhanModel<>(ctx.bakeLayer(HouzhanModel.LAYER)), 1.0F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(HouzhanEntity entity) {
        return TEXTURE;
    }
}
