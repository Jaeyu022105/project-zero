package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The Spitbloom's poison seed, built in {@code tools/mobs/plants.py}. */
public class PoisonSeedModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("poison_seed"), "main");

    final ModelPart seed;

    public PoisonSeedModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        seed = root.getChild("seed");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_seed = root.addOrReplaceChild("seed", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-1.5F, -1.5F, -2F, 3F, 3F, 4F)
                        .texOffs(5, 8).mirror(false).addBox(-1F, -1F, -2.6F, 2F, 2F, 0.8F)
                        .texOffs(12, 8).mirror(false).addBox(-0.5F, -0.5F, -3F, 1F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_seed.addOrReplaceChild("spike_0", CubeListBuilder.create()
                        .texOffs(15, 0).mirror(false).addBox(-0.3F, -2.6F, -0.3F, 0.6F, 5.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 0F, 0F, 0.785F));
        p_seed.addOrReplaceChild("spike_1", CubeListBuilder.create()
                        .texOffs(20, 0).mirror(false).addBox(-0.3F, -2.6F, -0.3F, 0.6F, 5.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 1.57F, 0F, 0.785F));
        p_seed.addOrReplaceChild("spike_2", CubeListBuilder.create()
                        .texOffs(25, 0).mirror(false).addBox(-0.3F, -2.6F, -0.3F, 0.6F, 5.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 0F, 1.57F, 0.785F));
        p_seed.addOrReplaceChild("spike_3", CubeListBuilder.create()
                        .texOffs(0, 8).mirror(false).addBox(-0.3F, -2.6F, -0.3F, 0.6F, 5.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 0.8F, 0.8F, 0.785F));
        return LayerDefinition.create(mesh, 32, 32);
        // GENERATED-END
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        seed.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
