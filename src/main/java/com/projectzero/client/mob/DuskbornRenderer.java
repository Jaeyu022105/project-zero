package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.duskborn.AbstractDuskbornEntity;
import com.projectzero.mobs.duskborn.DuskArcherEntity;
import com.projectzero.mobs.duskborn.DuskBladeEntity;
import com.projectzero.mobs.duskborn.DuskWardenEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Dusk Blade, Dusk Archer, Hexweaver, and Dusk Warden.
 *
 * <p>TODO(claude-art): swap to custom 3D Duskborn models & shadow-flame VFX.
 */
public class DuskbornRenderer<T extends AbstractDuskbornEntity>
        extends HumanoidMobRenderer<T, DuskbornRenderer.DuskbornModel<T>> {
    public static final ResourceLocation BLADE_TEX = ProjectZero.id("textures/entity/dusk_blade.png");
    public static final ResourceLocation ARCHER_TEX = ProjectZero.id("textures/entity/dusk_archer.png");
    public static final ResourceLocation HEXWEAVER_TEX = ProjectZero.id("textures/entity/hexweaver.png");
    public static final ResourceLocation WARDEN_TEX = ProjectZero.id("textures/entity/dusk_warden.png");
    public static final ResourceLocation SPELLBLADE_TEX = ProjectZero.id("textures/entity/duskborn_spellblade.png");

    public DuskbornRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DuskbornModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.55F);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        if (entity instanceof DuskWardenEntity) {
            float s = 1.28F * com.projectzero.mobs.duskborn.DuskbornRules.WARDEN_SCALE;
            poseStack.scale(s, s, s);
        } else {
            poseStack.scale(1.0F, 1.02F, 1.0F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        if (entity instanceof com.projectzero.mobs.duskborn.DuskSpellbladeEntity) return SPELLBLADE_TEX;
        if (entity instanceof DuskBladeEntity) return BLADE_TEX;
        if (entity instanceof DuskArcherEntity) return ARCHER_TEX;
        if (entity instanceof DuskWardenEntity) return WARDEN_TEX;
        return HEXWEAVER_TEX;
    }

    public static class DuskbornModel<T extends AbstractDuskbornEntity> extends HumanoidModel<T> {
        public DuskbornModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            DuskbornPoses.apply(this, entity, ageInTicks);
        }
    }
}
