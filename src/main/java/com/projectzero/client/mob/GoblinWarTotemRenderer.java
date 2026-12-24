package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.goblin.GoblinWarTotemEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The planted {@link GoblinWarTotemEntity}: the carved pole its bearer carried, wedged in stones, with a drum and
 * hanging skulls (built by {@code tools/mobs/kin.py}). It is driven into the ground when placed and its rags swing.
 */
public class GoblinWarTotemRenderer extends EntityRenderer<GoblinWarTotemEntity> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/kin/goblin_war_totem.png");
    private static final float SCALE = 0.95F;
    private final ModelPart root, pole, ragA, ragB, skullL, skullR;

    public GoblinWarTotemRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.4F;
        root = ctx.bakeLayer(KinLayers.GOBLIN_WAR_TOTEM.layer());
        pole = root.getChild("pole");
        ragA = pole.getChild("sway_totem_rag_0");
        ragB = pole.getChild("sway_totem_rag_1");
        skullL = find("sway_skull_l");
        skullR = find("sway_skull_r");
    }

    private ModelPart find(String name) {
        return root.getAllParts().filter(p -> p.hasChild(name)).findFirst().orElseThrow().getChild(name);
    }

    @Override
    public void render(GoblinWarTotemEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        float age = entity.tickCount + partialTick;
        root.getAllParts().forEach(ModelPart::resetPose);
        // rammed into the ground: it drops the last bit, sinks a little too far and settles, shaking
        float in = Mth.clamp(age / 5F, 0F, 1F), shake = Math.max(0F, 1F - (age - 5F) / 14F) * (age > 5F ? 1F : 0F);
        pole.y -= (1F - in * in) * 7F - Mth.sin(shake * 9F) * shake * 0.5F;
        pole.zRot += Mth.sin(age * 1.5F) * 0.07F * shake;
        float kick = shake * 0.6F;
        ragA.xRot += Mth.sin(age * 0.11F) * 0.10F + kick;
        ragB.xRot += Mth.sin(age * 0.11F + 1.4F) * 0.10F + kick;
        skullL.xRot += Mth.sin(age * 0.08F) * 0.12F + kick;
        skullL.zRot += Mth.sin(age * 0.06F + 1F) * 0.07F;
        skullR.xRot += Mth.sin(age * 0.08F + 2F) * 0.12F - kick;
        skullR.zRot += Mth.sin(age * 0.06F + 3F) * 0.07F;

        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180F - entity.getYRot()));
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0F, -1.501F, 0F);
        root.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(GoblinWarTotemEntity entity) {
        return TEXTURE;
    }
}
