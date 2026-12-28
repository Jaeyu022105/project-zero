package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.giant.GiantRules;
import com.projectzero.mobs.giant.SkyridgeColossusEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renderer for Skyridge Colossus (DESIGN-DOCUMENT §25b), scaled to ~19.5 blocks tall
 * with glowing ice-cyan crown slits, chest fracture, and palm weak-point sigils.
 */
public class SkyridgeColossusRenderer extends MobRenderer<SkyridgeColossusEntity, SkyridgeColossusModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/skyridge_colossus.png");
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/skyridge_colossus_glow.png"));

    public SkyridgeColossusRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SkyridgeColossusModel(ctx.bakeLayer(SkyridgeColossusModel.LAYER)),
                2.2F * GiantRules.COLOSSUS_SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    protected void scale(SkyridgeColossusEntity entity, PoseStack poseStack, float partialTick) {
        float s = GiantRules.COLOSSUS_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(SkyridgeColossusEntity entity) {
        return TEXTURE;
    }
}
