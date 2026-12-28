package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.giant.GiantRules;
import com.projectzero.mobs.giant.MonolithGiantEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renderer for Quarry-Gaze, the Monolith Giant (DESIGN-DOCUMENT §25a), scaled to ~9.0 blocks tall
 * with a glowing mana-geode lantern eye layer.
 */
public class MonolithGiantRenderer extends MobRenderer<MonolithGiantEntity, MonolithGiantModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/monolith_giant.png");
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/monolith_giant_glow.png"));

    public MonolithGiantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MonolithGiantModel(ctx.bakeLayer(MonolithGiantModel.LAYER)),
                1.4F * GiantRules.MONOLITH_SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    protected void scale(MonolithGiantEntity entity, PoseStack poseStack, float partialTick) {
        float s = GiantRules.MONOLITH_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(MonolithGiantEntity entity) {
        return TEXTURE;
    }
}
