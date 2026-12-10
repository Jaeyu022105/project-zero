package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.gates.hidden.HiddenDungeonRules;
import com.projectzero.gates.hidden.HiddenWardenEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for {@link HiddenWardenEntity} / The Kneeling Warden using the scaled construct look.
 * TODO(claude-art): dedicated Trial Warden & Kneeling Warden 3D stone construct model with 3 visible glowing seals.
 */
public class HiddenWardenRenderer extends HumanoidMobRenderer<HiddenWardenEntity, HumanoidModel<HiddenWardenEntity>> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/riftbound_sentinel.png");

    public HiddenWardenRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 1.3F);
    }

    @Override
    protected void scale(HiddenWardenEntity entity, PoseStack poseStack, float partialTick) {
        float s = HiddenDungeonRules.WARDEN_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(HiddenWardenEntity entity) {
        return TEXTURE;
    }
}
