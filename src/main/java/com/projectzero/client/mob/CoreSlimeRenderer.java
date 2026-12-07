package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.slime.AbstractCoreSlimeEntity;
import com.projectzero.mobs.slime.SlimeKind;
import com.projectzero.mobs.slime.SlimeRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/**
 * Core slimes: the {@link CoreSlimeModel} build for each kind, scaled to the split tier. The core is drawn
 * full-bright and tumbling at {@link AbstractCoreSlimeEntity#coreLocalOffset}, exactly where Blunt hits are
 * checked, then the solid decoration, then the see-through jelly over both, squashed by {@link CoreSlimePoses}.
 */
public class CoreSlimeRenderer extends EntityRenderer<AbstractCoreSlimeEntity> {
    private final Map<SlimeKind, CoreSlimeModel> models = new EnumMap<>(SlimeKind.class);

    public CoreSlimeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.45F;
        for (SlimeKind kind : SlimeKind.values()) {
            models.put(kind, new CoreSlimeModel(ctx.bakeLayer(CoreSlimeModel.layerFor(kind))));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractCoreSlimeEntity entity) {
        return ProjectZero.id("textures/entity/" + entity.slimeKind().id() + ".png");
    }

    @Override
    public void render(AbstractCoreSlimeEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float size = SlimeRules.sizeForTier(entity.splitTier());
        this.shadowRadius = size * 0.42F;
        CoreSlimeModel model = models.get(entity.slimeKind());
        ResourceLocation tex = getTextureLocation(entity);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F),
                OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
        float age = entity.tickCount + partialTick;
        model.animate(age);

        // 1. the core, tumbling slowly where the hit check expects it
        Vec3 off = entity.coreLocalOffset(partialTick);
        poseStack.pushPose();
        poseStack.translate(off.x, size * 0.5F + off.y, off.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 6.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 3.5F));
        poseStack.scale(-size, -size, size);
        model.core.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(tex)), 0xF000F0, overlay);
        poseStack.popPose();

        // 2. decoration, then 3. the jelly over it
        CoreSlimePoses.Squash sq = CoreSlimePoses.computeSquash(entity, partialTick);
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-sq.sx() * size, -sq.sy() * size, sq.sz() * size);
        poseStack.translate(0.0F, -1.5F, 0.0F);
        model.deco.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(tex)), packedLight, overlay);
        model.jelly.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(tex)), packedLight, overlay);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
