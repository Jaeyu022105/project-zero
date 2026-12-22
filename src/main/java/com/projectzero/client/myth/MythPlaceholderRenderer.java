package com.projectzero.client.myth;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Simple scaled-box placeholder renderer for §33e myth beasts so every entity renders cleanly
 * with zero custom PNGs until Claude builds the real models and textures.
 *
 * TODO(claude-art): replace this placeholder renderer, model layer, and vanilla stone texture
 * with dedicated 3D models, UV textures, and animated poses for every §33e myth beast.
 */
public final class MythPlaceholderRenderer<T extends Mob> extends MobRenderer<T, MythPlaceholderRenderer.BoxModel<T>> {
    // TODO(claude-art): replace vanilla fallback texture per creature.
    private static final ResourceLocation FALLBACK_TEX =
            ResourceLocation.withDefaultNamespace("textures/block/stone.png");

    private final float scaleX;
    private final float scaleY;
    private final float scaleZ;

    public MythPlaceholderRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer,
                                   float scaleX, float scaleY, float scaleZ, float shadow) {
        super(ctx, new BoxModel<>(ctx.bakeLayer(layer)), shadow);
        this.scaleX = scaleX;
        this.scaleY = scaleY;
        this.scaleZ = scaleZ;
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(scaleX, scaleY, scaleZ);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return FALLBACK_TEX;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -16.0F, -8.0F, 16.0F, 16.0F, 16.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 16, 16);
    }

    public static final class BoxModel<T extends Mob> extends EntityModel<T> {
        private final ModelPart body;

        public BoxModel(ModelPart root) {
            this.body = root.getChild("body");
        }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            body.yRot = 0.0F;
        }

        @Override
        public void renderToBuffer(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vc, int light, int overlay, int color) {
            body.render(pose, vc, light, overlay, color);
        }
    }
}
