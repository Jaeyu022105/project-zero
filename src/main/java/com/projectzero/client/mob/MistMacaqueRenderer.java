package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.MistMacaqueEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Mist Macaque renderer: model, texture and eye glow from {@code tools/mobs/macaque.py}, drawn at its real
 * size (no scaling).
 */
public class MistMacaqueRenderer extends MobRenderer<MistMacaqueEntity, MistMacaqueModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/mist_macaque.png");
    private static final RenderType EYES = GlowType.of(ProjectZero.id("textures/entity/mist_macaque_eyes.png"));

    public MistMacaqueRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MistMacaqueModel(ctx.bakeLayer(MistMacaqueModel.LAYER)), 0.35F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(MistMacaqueEntity entity) {
        return TEXTURE;
    }
}
