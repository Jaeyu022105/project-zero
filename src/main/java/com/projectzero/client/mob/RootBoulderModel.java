package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** The mossy boulder a Rootwalker or Old Mossback tears up and throws, from {@code tools/mobs/treant.py}. */
public class RootBoulderModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("root_boulder"), "main");

    final ModelPart boulder;

    public RootBoulderModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.boulder = root.getChild("boulder");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/treant.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_boulder = root.addOrReplaceChild("boulder", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-4.5F, -4F, -4.5F, 9F, 8F, 9F)
                        .texOffs(33, 18).mirror(false).addBox(-3.5F, -5F, -3F, 7F, 1.5F, 6F)
                        .texOffs(37, 0).mirror(false).addBox(-5.4F, -2F, -2.5F, 1.2F, 5F, 5F)
                        .texOffs(0, 28).mirror(false).addBox(4.2F, -3F, -1.5F, 1.2F, 4F, 4F)
                        .texOffs(13, 28).mirror(false).addBox(-2.5F, 3.8F, -3.5F, 5F, 1.2F, 6F)
                        .texOffs(0, 18).mirror(false).addBox(-4F, -4.6F, -4F, 8F, 1F, 8F)
                        .texOffs(36, 28).mirror(false).addBox(-4.7F, -3F, 1F, 1F, 4F, 3.5F),
                PartPose.offsetAndRotation(0F, 19F, 0F, 0F, 0F, 0F));
        PartDefinition p_root_0 = p_boulder.addOrReplaceChild("root_0", CubeListBuilder.create()
                        .texOffs(47, 28).mirror(false).addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 4F),
                PartPose.offsetAndRotation(-2F, 2F, 4.4F, 0.6F, 0.3F, 0F));
        p_root_0.addOrReplaceChild("root_0_tip", CubeListBuilder.create()
                        .texOffs(26, 37).mirror(false).addBox(-0.4F, -0.4F, 0F, 0.8F, 0.8F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.5F, 0F, 0F));
        PartDefinition p_root_1 = p_boulder.addOrReplaceChild("root_1", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 4F),
                PartPose.offsetAndRotation(2.4F, 2F, 4F, 0.6F, -0.4F, 0F));
        p_root_1.addOrReplaceChild("root_1_tip", CubeListBuilder.create()
                        .texOffs(35, 37).mirror(false).addBox(-0.4F, -0.4F, 0F, 0.8F, 0.8F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.5F, 0F, 0F));
        PartDefinition p_root_2 = p_boulder.addOrReplaceChild("root_2", CubeListBuilder.create()
                        .texOffs(13, 37).mirror(false).addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 4F),
                PartPose.offsetAndRotation(0F, 2F, -4.4F, 0.6F, 3F, 0F));
        p_root_2.addOrReplaceChild("root_2_tip", CubeListBuilder.create()
                        .texOffs(44, 37).mirror(false).addBox(-0.4F, -0.4F, 0F, 0.8F, 0.8F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.5F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
        // GENERATED-END
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        boulder.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
