package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Renderer for every {@link KinModel} build: its own skin {@code textures/entity/kin/<name>.png}, an optional
 * full-bright glow skin ({@code <name>_glow.png}: eyes, crystals, seals, runes), the scale from the mob's
 * rules class, and, when wanted, the off-hand item only (a goblin Cutter shows what it stole). Weapons are
 * part of each model, so the vanilla stand-in items the entities carry for their attack code stay hidden.
 */
public class KinRenderer<T extends Mob> extends MobRenderer<T, KinModel<T>> {
    private final ResourceLocation texture;
    private final float scale;
    private final boolean translucent;

    public KinRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float handReach,
                       String[] parts, String[] joints, KinModel.Poser<T> poser, float shadow, float scale, boolean glow,
                       boolean translucent, boolean offhandItem) {
        super(ctx, new KinModel<>(ctx.bakeLayer(layer), handReach, parts, joints, poser), shadow * scale);
        this.texture = ProjectZero.id("textures/entity/kin/" + name + ".png");
        this.scale = scale;
        this.translucent = translucent;
        if (glow) {
            RenderType eyes = GlowType.of(ProjectZero.id("textures/entity/kin/" + name + "_glow.png"));
            this.addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return eyes;
                }
            });
        }
        if (offhandItem) {
            this.addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()) {
                @Override
                public void render(PoseStack poseStack, MultiBufferSource buffer, int light, T entity, float limbSwing,
                                   float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
                                   float headPitch) {
                    ItemStack off = entity.getOffhandItem();
                    if (off.isEmpty()) return;
                    HumanoidArm arm = entity.getMainArm().getOpposite();
                    poseStack.pushPose();
                    renderArmWithItem(entity, off, arm == HumanoidArm.LEFT
                                    ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                            arm, poseStack, buffer, light);
                    poseStack.popPose();
                }
            });
        }
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        if (scale != 1.0F) poseStack.scale(scale, scale, scale);
    }

    @Override
    protected @Nullable RenderType getRenderType(T entity, boolean bodyVisible, boolean translucentFlag, boolean glowing) {
        if (translucent && bodyVisible) return RenderType.entityTranslucent(getTextureLocation(entity));
        return super.getRenderType(entity, bodyVisible, translucentFlag, glowing);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    /** Factory for {@code registerEntityRenderer}. */
    public static <T extends Mob> EntityRendererProvider<T> factory(KinLayers.Build build, KinModel.Poser<T> poser,
                                                                    float shadow, float scale, boolean offhandItem) {
        return ctx -> new KinRenderer<>(ctx, build.layer(), build.name(), build.handReach(), build.parts(), build.joints(), poser,
                shadow, scale, build.glow(), build.translucent(), offhandItem);
    }
}
