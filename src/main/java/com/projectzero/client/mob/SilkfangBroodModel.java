package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.beast.SilkfangBroodEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Silkfang Brood: built in {@code tools/mobs/beasts.py}. Alternating-tetrapod spider gait, a twitching
 * abdomen at idle; while hanging it shows its thread and draws its legs in, swaying slowly.
 * Attack {@code silk_bite}: rears onto its back legs with front legs raised, then pounces fangs-first.
 */
public class SilkfangBroodModel extends HierarchicalModel<SilkfangBroodEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("silkfang_brood"), "main");

    private final ModelPart root, body, abdomen, thread;
    private final ModelPart[] left = new ModelPart[4];
    private final ModelPart[] right = new ModelPart[4];

    public SilkfangBroodModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        abdomen = body.getChild("abdomen");
        thread = root.getChild("thread");
        for (int i = 0; i < 4; i++) {
            left[i] = body.getChild("left_leg" + i);
            right[i] = body.getChild("right_leg" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(41, 0).mirror(false).addBox(-1.5F, -1.1F, -1.7F, 3F, 2F, 3F)
                        .texOffs(67, 0).mirror(false).addBox(-1.1F, -1.6F, -1.2F, 2.2F, 0.7F, 2F)
                        .texOffs(78, 0).mirror(false).addBox(-0.3F, -1.75F, -1.1F, 0.6F, 0.4F, 2F)
                        .texOffs(85, 0).mirror(false).addBox(-1.3F, -1F, -1.95F, 2.6F, 1.1F, 0.5F)
                        .texOffs(10, 50).mirror(false).addBox(-0.73F, -0.76F, -2.15F, 0.62F, 0.62F, 0.4F)
                        .texOffs(15, 50).mirror(false).addBox(0.11F, -0.76F, -2.15F, 0.62F, 0.62F, 0.4F)
                        .texOffs(20, 50).mirror(false).addBox(-1.2F, -0.8F, -2.15F, 0.4F, 0.4F, 0.4F)
                        .texOffs(25, 50).mirror(false).addBox(0.8F, -0.8F, -2.15F, 0.4F, 0.4F, 0.4F)
                        .texOffs(30, 50).mirror(false).addBox(-0.52F, -1.15F, -2.15F, 0.34F, 0.34F, 0.4F)
                        .texOffs(35, 50).mirror(false).addBox(0.18F, -1.15F, -2.15F, 0.34F, 0.34F, 0.4F),
                PartPose.offsetAndRotation(0F, 21.5F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(40, 50).mirror(false).addBox(-0.4F, -0.2F, -0.45F, 0.8F, 1F, 0.8F)
                        .texOffs(45, 50).mirror(false).addBox(-0.2F, 0.7F, -0.4F, 0.4F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(0.5F, 0.2F, -1.9F, -0.25F, 0F, 0.1F));
        PartDefinition p_d1 = p_body.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(94, 0).mirror(false).addBox(-0.22F, -0.22F, -1.3F, 0.44F, 0.44F, 1.4F),
                PartPose.offsetAndRotation(1.1F, 0.3F, -1.6F, 0.1F, -0.2F, 0F));
        p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(50, 50).mirror(false).addBox(-0.28F, -0.25F, -0.9F, 0.56F, 0.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.9F, 0F, 0F));
        p_body.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(55, 50).mirror(false).addBox(-0.35F, 0F, -0.2F, 0.7F, 0.896F, 0.4F)
                        .texOffs(60, 50).mirror(false).addBox(-0.203F, 0.756F, -0.128F, 0.406F, 0.644F, 0.256F),
                PartPose.offsetAndRotation(1.4F, -0.9F, 0.2F, 0.8F, 0F, -0.4F));
        p_body.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(65, 50).mirror().addBox(-0.4F, -0.2F, -0.45F, 0.8F, 1F, 0.8F)
                        .texOffs(70, 50).mirror().addBox(-0.2F, 0.7F, -0.4F, 0.4F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(-0.5F, 0.2F, -1.9F, -0.25F, 0F, -0.1F));
        PartDefinition p_d5 = p_body.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(101, 0).mirror().addBox(-0.22F, -0.22F, -1.3F, 0.44F, 0.44F, 1.4F),
                PartPose.offsetAndRotation(-1.1F, 0.3F, -1.6F, 0.1F, 0.2F, 0F));
        p_d5.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(75, 50).mirror().addBox(-0.28F, -0.25F, -0.9F, 0.56F, 0.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.9F, 0F, 0F));
        p_body.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(80, 50).mirror(false).addBox(-0.35F, 0F, -0.2F, 0.7F, 0.896F, 0.4F)
                        .texOffs(85, 50).mirror(false).addBox(-0.203F, 0.756F, -0.128F, 0.406F, 0.644F, 0.256F),
                PartPose.offsetAndRotation(-1.4F, -0.9F, 0.2F, 0.8F, 0F, 0.4F));
        PartDefinition p_abdomen = p_body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(5, 0).mirror(false).addBox(-1.7F, -1.6F, 0F, 3.4F, 3F, 4.8F)
                        .texOffs(24, 0).mirror(false).addBox(-2.2F, -1.9F, 0.9F, 4.4F, 3.4F, 3F)
                        .texOffs(54, 0).mirror(false).addBox(-1.5F, -2.4F, 1F, 3F, 0.8F, 2.8F)
                        .texOffs(90, 50).mirror(false).addBox(-0.75F, 0.2F, 4.6F, 0.5F, 0.5F, 0.9F)
                        .texOffs(95, 50).mirror(false).addBox(0.25F, 0.2F, 4.6F, 0.5F, 0.5F, 0.9F),
                PartPose.offsetAndRotation(0F, -0.6F, 1.2F, -0.3F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(100, 50).mirror(false).addBox(0F, -0.15F, -0.2F, 1.3F, 0.4F, 0.45F),
                PartPose.offsetAndRotation(0F, -2.45F, 1.1F, 0F, 0.6F, 0.1F));
        p_abdomen.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(107, 50).mirror().addBox(-1.3F, -0.15F, -0.2F, 1.3F, 0.4F, 0.45F),
                PartPose.offsetAndRotation(0F, -2.45F, 1.1F, 0F, -0.6F, -0.1F));
        p_abdomen.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(114, 50).mirror(false).addBox(0F, -0.15F, -0.2F, 1.1F, 0.4F, 0.45F),
                PartPose.offsetAndRotation(0F, -2.33F, 2.1F, 0F, 0.6F, 0.1F));
        p_abdomen.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(121, 50).mirror().addBox(-1.1F, -0.15F, -0.2F, 1.1F, 0.4F, 0.45F),
                PartPose.offsetAndRotation(0F, -2.33F, 2.1F, 0F, -0.6F, -0.1F));
        p_abdomen.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(0, 54).mirror(false).addBox(0F, -0.15F, -0.2F, 0.9F, 0.4F, 0.45F),
                PartPose.offsetAndRotation(0F, -2.21F, 3.1F, 0F, 0.6F, 0.1F));
        p_abdomen.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(5, 54).mirror().addBox(-0.9F, -0.15F, -0.2F, 0.9F, 0.4F, 0.45F),
                PartPose.offsetAndRotation(0F, -2.21F, 3.1F, 0F, -0.6F, -0.1F));
        p_abdomen.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(10, 54).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 0.826F, 0.9F)
                        .texOffs(15, 54).mirror(false).addBox(-0.116F, 0.697F, -0.288F, 0.232F, 0.593F, 0.576F),
                PartPose.offsetAndRotation(2.04F, -1F, 0.8F, 0.8F, 0F, -0.35F));
        p_abdomen.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(20, 54).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 0.826F, 0.9F)
                        .texOffs(25, 54).mirror(false).addBox(-0.116F, 0.697F, -0.288F, 0.232F, 0.593F, 0.576F),
                PartPose.offsetAndRotation(-2.04F, -1F, 0.8F, 0.8F, 0F, 0.35F));
        p_abdomen.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(108, 0).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 1.094F, 0.9F)
                        .texOffs(30, 54).mirror(false).addBox(-0.116F, 0.923F, -0.288F, 0.232F, 0.787F, 0.576F),
                PartPose.offsetAndRotation(2.04F, -1F, 1.76F, 0.8F, 0F, -0.35F));
        p_abdomen.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(113, 0).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 1.094F, 0.9F)
                        .texOffs(35, 54).mirror(false).addBox(-0.116F, 0.923F, -0.288F, 0.232F, 0.787F, 0.576F),
                PartPose.offsetAndRotation(-2.04F, -1F, 1.76F, 0.8F, 0F, 0.35F));
        p_abdomen.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(118, 0).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 1.005F, 0.9F)
                        .texOffs(40, 54).mirror(false).addBox(-0.116F, 0.848F, -0.288F, 0.232F, 0.722F, 0.576F),
                PartPose.offsetAndRotation(2.04F, -1F, 2.72F, 0.8F, 0F, -0.35F));
        p_abdomen.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(123, 0).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 1.005F, 0.9F)
                        .texOffs(45, 54).mirror(false).addBox(-0.116F, 0.848F, -0.288F, 0.232F, 0.722F, 0.576F),
                PartPose.offsetAndRotation(-2.04F, -1F, 2.72F, 0.8F, 0F, 0.35F));
        p_abdomen.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(50, 54).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 0.915F, 0.9F)
                        .texOffs(55, 54).mirror(false).addBox(-0.116F, 0.772F, -0.288F, 0.232F, 0.658F, 0.576F),
                PartPose.offsetAndRotation(2.04F, 0.4F, 1.28F, 0.8F, 0F, -0.35F));
        p_abdomen.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(60, 54).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 0.915F, 0.9F)
                        .texOffs(65, 54).mirror(false).addBox(-0.116F, 0.772F, -0.288F, 0.232F, 0.658F, 0.576F),
                PartPose.offsetAndRotation(-2.04F, 0.4F, 1.28F, 0.8F, 0F, 0.35F));
        p_abdomen.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(70, 54).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 0.826F, 0.9F)
                        .texOffs(75, 54).mirror(false).addBox(-0.116F, 0.697F, -0.288F, 0.232F, 0.593F, 0.576F),
                PartPose.offsetAndRotation(2.04F, 0.4F, 2.24F, 0.8F, 0F, -0.35F));
        p_abdomen.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(80, 54).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 0.826F, 0.9F)
                        .texOffs(85, 54).mirror(false).addBox(-0.116F, 0.697F, -0.288F, 0.232F, 0.593F, 0.576F),
                PartPose.offsetAndRotation(-2.04F, 0.4F, 2.24F, 0.8F, 0F, 0.35F));
        p_abdomen.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(0, 50).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 1.094F, 0.9F)
                        .texOffs(90, 54).mirror(false).addBox(-0.116F, 0.923F, -0.288F, 0.232F, 0.787F, 0.576F),
                PartPose.offsetAndRotation(2.04F, 0.4F, 3.2F, 0.8F, 0F, -0.35F));
        p_abdomen.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(5, 50).mirror(false).addBox(-0.2F, 0F, -0.45F, 0.4F, 1.094F, 0.9F)
                        .texOffs(95, 54).mirror(false).addBox(-0.116F, 0.923F, -0.288F, 0.232F, 0.787F, 0.576F),
                PartPose.offsetAndRotation(-2.04F, 0.4F, 3.2F, 0.8F, 0F, 0.35F));
        PartDefinition p_left_leg0 = p_body.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(100, 54).mirror(false).addBox(-0.155F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(107, 54).mirror(false).addBox(1.075F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(1.3F, 0.2F, -1.2F, 0F, 0.7F, -0.5F));
        p_left_leg0.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(114, 54).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(0.752F, -0.217F, -0.155F, -0.25F, 0F, 0.7F));
        p_left_leg0.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(119, 54).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(1.612F, -0.217F, 0.155F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin0 = p_left_leg0.addOrReplaceChild("left_shin0", CubeListBuilder.create()
                        .texOffs(0, 57).mirror(false).addBox(-0.133F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(7, 57).mirror(false).addBox(0.989F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(2.15F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin0.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(14, 57).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(0.692F, -0.187F, -0.133F, -0.25F, 0F, 0.7F));
        p_left_shin0.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(19, 57).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(1.484F, -0.187F, 0.133F, 0.25F, 0F, 0.7F));
        PartDefinition p_d30 = p_left_shin0.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(24, 57).mirror(false).addBox(-0.093F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(31, 57).mirror(false).addBox(1.053F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(1.978F, 0F, 0F, 0F, 0F, 0.52F));
        p_d30.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(38, 57).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(0.737F, -0.13F, -0.093F, -0.25F, 0F, 0.7F));
        p_d30.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(43, 57).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(1.58F, -0.13F, 0.093F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_leg1 = p_body.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(48, 57).mirror(false).addBox(-0.155F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(55, 57).mirror(false).addBox(1.075F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(1.3F, 0.2F, -0.4F, 0F, 0.25F, -0.5F));
        p_left_leg1.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(62, 57).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(0.752F, -0.217F, -0.155F, -0.25F, 0F, 0.7F));
        p_left_leg1.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(67, 57).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(1.612F, -0.217F, 0.155F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin1 = p_left_leg1.addOrReplaceChild("left_shin1", CubeListBuilder.create()
                        .texOffs(72, 57).mirror(false).addBox(-0.133F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(79, 57).mirror(false).addBox(0.989F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(2.15F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin1.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(86, 57).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(0.692F, -0.187F, -0.133F, -0.25F, 0F, 0.7F));
        p_left_shin1.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(91, 57).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(1.484F, -0.187F, 0.133F, 0.25F, 0F, 0.7F));
        PartDefinition p_d37 = p_left_shin1.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(96, 57).mirror(false).addBox(-0.093F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(103, 57).mirror(false).addBox(1.053F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(1.978F, 0F, 0F, 0F, 0F, 0.52F));
        p_d37.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(110, 57).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(0.737F, -0.13F, -0.093F, -0.25F, 0F, 0.7F));
        p_d37.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(115, 57).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(1.58F, -0.13F, 0.093F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_leg2 = p_body.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(120, 57).mirror(false).addBox(-0.155F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(0, 60).mirror(false).addBox(1.075F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(1.3F, 0.2F, 0.4F, 0F, -0.2F, -0.5F));
        p_left_leg2.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(7, 60).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(0.752F, -0.217F, -0.155F, -0.25F, 0F, 0.7F));
        p_left_leg2.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(12, 60).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(1.612F, -0.217F, 0.155F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin2 = p_left_leg2.addOrReplaceChild("left_shin2", CubeListBuilder.create()
                        .texOffs(17, 60).mirror(false).addBox(-0.133F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(24, 60).mirror(false).addBox(0.989F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(2.15F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin2.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(31, 60).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(0.692F, -0.187F, -0.133F, -0.25F, 0F, 0.7F));
        p_left_shin2.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(36, 60).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(1.484F, -0.187F, 0.133F, 0.25F, 0F, 0.7F));
        PartDefinition p_d44 = p_left_shin2.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(41, 60).mirror(false).addBox(-0.093F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(48, 60).mirror(false).addBox(1.053F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(1.978F, 0F, 0F, 0F, 0F, 0.52F));
        p_d44.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(55, 60).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(0.737F, -0.13F, -0.093F, -0.25F, 0F, 0.7F));
        p_d44.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(60, 60).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(1.58F, -0.13F, 0.093F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_leg3 = p_body.addOrReplaceChild("left_leg3", CubeListBuilder.create()
                        .texOffs(65, 60).mirror(false).addBox(-0.155F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(72, 60).mirror(false).addBox(1.075F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(1.3F, 0.2F, 1.2F, 0F, -0.65F, -0.5F));
        p_left_leg3.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(79, 60).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(0.752F, -0.217F, -0.155F, -0.25F, 0F, 0.7F));
        p_left_leg3.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(84, 60).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(1.612F, -0.217F, 0.155F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin3 = p_left_leg3.addOrReplaceChild("left_shin3", CubeListBuilder.create()
                        .texOffs(89, 60).mirror(false).addBox(-0.133F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(96, 60).mirror(false).addBox(0.989F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(2.15F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin3.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(103, 60).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(0.692F, -0.187F, -0.133F, -0.25F, 0F, 0.7F));
        p_left_shin3.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(108, 60).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(1.484F, -0.187F, 0.133F, 0.25F, 0F, 0.7F));
        PartDefinition p_d51 = p_left_shin3.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(113, 60).mirror(false).addBox(-0.093F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(120, 60).mirror(false).addBox(1.053F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(1.978F, 0F, 0F, 0F, 0F, 0.52F));
        p_d51.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(0, 63).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(0.737F, -0.13F, -0.093F, -0.25F, 0F, 0.7F));
        p_d51.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(5, 63).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(1.58F, -0.13F, 0.093F, 0.25F, 0F, 0.7F));
        PartDefinition p_right_leg0 = p_body.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(10, 63).mirror().addBox(-1.178F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(17, 63).mirror().addBox(-2.258F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(-1.3F, 0.2F, -1.2F, 0F, -0.7F, 0.5F));
        p_right_leg0.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(24, 63).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-0.752F, -0.217F, -0.155F, -0.25F, 0F, -0.7F));
        p_right_leg0.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(29, 63).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-1.612F, -0.217F, 0.155F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin0 = p_right_leg0.addOrReplaceChild("right_shin0", CubeListBuilder.create()
                        .texOffs(34, 63).mirror().addBox(-1.093F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(41, 63).mirror().addBox(-2.077F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(-2.15F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin0.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(48, 63).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-0.692F, -0.187F, -0.133F, -0.25F, 0F, -0.7F));
        p_right_shin0.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(53, 63).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-1.484F, -0.187F, 0.133F, 0.25F, 0F, -0.7F));
        PartDefinition p_d58 = p_right_shin0.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(58, 63).mirror().addBox(-1.213F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(65, 63).mirror().addBox(-2.212F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(-1.978F, 0F, 0F, 0F, 0F, -0.52F));
        p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(72, 63).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-0.737F, -0.13F, -0.093F, -0.25F, 0F, -0.7F));
        p_d58.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(77, 63).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-1.58F, -0.13F, 0.093F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_leg1 = p_body.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(82, 63).mirror().addBox(-1.178F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(89, 63).mirror().addBox(-2.258F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(-1.3F, 0.2F, -0.4F, 0F, -0.25F, 0.5F));
        p_right_leg1.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(96, 63).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-0.752F, -0.217F, -0.155F, -0.25F, 0F, -0.7F));
        p_right_leg1.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(101, 63).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-1.612F, -0.217F, 0.155F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin1 = p_right_leg1.addOrReplaceChild("right_shin1", CubeListBuilder.create()
                        .texOffs(106, 63).mirror().addBox(-1.093F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(113, 63).mirror().addBox(-2.077F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(-2.15F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin1.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(120, 63).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-0.692F, -0.187F, -0.133F, -0.25F, 0F, -0.7F));
        p_right_shin1.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(0, 66).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-1.484F, -0.187F, 0.133F, 0.25F, 0F, -0.7F));
        PartDefinition p_d65 = p_right_shin1.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(5, 66).mirror().addBox(-1.213F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(12, 66).mirror().addBox(-2.212F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(-1.978F, 0F, 0F, 0F, 0F, -0.52F));
        p_d65.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(19, 66).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-0.737F, -0.13F, -0.093F, -0.25F, 0F, -0.7F));
        p_d65.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(24, 66).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-1.58F, -0.13F, 0.093F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_leg2 = p_body.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(29, 66).mirror().addBox(-1.178F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(36, 66).mirror().addBox(-2.258F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(-1.3F, 0.2F, 0.4F, 0F, 0.2F, 0.5F));
        p_right_leg2.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(43, 66).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-0.752F, -0.217F, -0.155F, -0.25F, 0F, -0.7F));
        p_right_leg2.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(48, 66).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-1.612F, -0.217F, 0.155F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin2 = p_right_leg2.addOrReplaceChild("right_shin2", CubeListBuilder.create()
                        .texOffs(53, 66).mirror().addBox(-1.093F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(60, 66).mirror().addBox(-2.077F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(-2.15F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin2.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(67, 66).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-0.692F, -0.187F, -0.133F, -0.25F, 0F, -0.7F));
        p_right_shin2.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(72, 66).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-1.484F, -0.187F, 0.133F, 0.25F, 0F, -0.7F));
        PartDefinition p_d72 = p_right_shin2.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(77, 66).mirror().addBox(-1.213F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(84, 66).mirror().addBox(-2.212F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(-1.978F, 0F, 0F, 0F, 0F, -0.52F));
        p_d72.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(91, 66).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-0.737F, -0.13F, -0.093F, -0.25F, 0F, -0.7F));
        p_d72.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(96, 66).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-1.58F, -0.13F, 0.093F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_leg3 = p_body.addOrReplaceChild("right_leg3", CubeListBuilder.create()
                        .texOffs(101, 66).mirror().addBox(-1.178F, -0.31F, -0.31F, 1.333F, 0.62F, 0.62F)
                        .texOffs(108, 66).mirror().addBox(-2.258F, -0.236F, -0.236F, 1.183F, 0.471F, 0.471F),
                PartPose.offsetAndRotation(-1.3F, 0.2F, 1.2F, 0F, 0.65F, 0.5F));
        p_right_leg3.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(115, 66).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-0.752F, -0.217F, -0.155F, -0.25F, 0F, -0.7F));
        p_right_leg3.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(120, 66).mirror(false).addBox(-0.074F, -0.682F, -0.074F, 0.149F, 0.682F, 0.149F),
                PartPose.offsetAndRotation(-1.612F, -0.217F, 0.155F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin3 = p_right_leg3.addOrReplaceChild("right_shin3", CubeListBuilder.create()
                        .texOffs(0, 69).mirror().addBox(-1.093F, -0.267F, -0.267F, 1.226F, 0.533F, 0.533F)
                        .texOffs(7, 69).mirror().addBox(-2.077F, -0.203F, -0.203F, 1.088F, 0.405F, 0.405F),
                PartPose.offsetAndRotation(-2.15F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin3.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(14, 69).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-0.692F, -0.187F, -0.133F, -0.25F, 0F, -0.7F));
        p_right_shin3.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(19, 69).mirror(false).addBox(-0.064F, -0.587F, -0.064F, 0.128F, 0.587F, 0.128F),
                PartPose.offsetAndRotation(-1.484F, -0.187F, 0.133F, 0.25F, 0F, -0.7F));
        PartDefinition p_d79 = p_right_shin3.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(24, 69).mirror().addBox(-1.213F, -0.186F, -0.186F, 1.306F, 0.372F, 0.372F)
                        .texOffs(31, 69).mirror().addBox(-2.212F, -0.141F, -0.141F, 1.159F, 0.283F, 0.283F),
                PartPose.offsetAndRotation(-1.978F, 0F, 0F, 0F, 0F, -0.52F));
        p_d79.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(38, 69).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-0.737F, -0.13F, -0.093F, -0.25F, 0F, -0.7F));
        p_d79.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(43, 69).mirror(false).addBox(-0.045F, -0.409F, -0.045F, 0.089F, 0.409F, 0.089F),
                PartPose.offsetAndRotation(-1.58F, -0.13F, 0.093F, 0.25F, 0F, -0.7F));
        root.addOrReplaceChild("thread", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.15F, -48F, -0.15F, 0.3F, 48F, 0.3F),
                PartPose.offsetAndRotation(0F, 19.6F, 1.4F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SilkfangBroodEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean hanging = e.isHanging();
        thread.visible = hanging;
        float amt = Math.min(1F, limbSwingAmount);
        float w = limbSwing * 2.2F;
        for (int i = 0; i < 4; i++) {
            float ph = (i % 2 == 0) ? 0F : Mth.PI;               // legs 0,2 of one side move with 1,3 of the other
            left[i].yRot += Mth.cos(w + ph) * 0.4F * amt;
            right[i].yRot -= Mth.cos(w + ph + Mth.PI) * 0.4F * amt;
            left[i].zRot += Math.max(0F, Mth.sin(w + ph)) * 0.3F * amt;
            right[i].zRot -= Math.max(0F, Mth.sin(w + ph + Mth.PI)) * 0.3F * amt;
        }
        body.y -= Math.abs(Mth.sin(w)) * 0.3F * amt;
        abdomen.xRot += Mth.sin(age * 0.3F) * 0.05F;
        body.yRot += yaw * Mth.DEG_TO_RAD * 0.3F;

        if (hanging) {
            body.zRot += Mth.sin(age * 0.05F) * 0.08F;
            for (int i = 0; i < 4; i++) { left[i].zRot -= 0.7F; right[i].zRot += 0.7F; }   // legs drawn in
        }

        float t = BeastAnim.phaseT(e, age, 4F);
        if (BeastAnim.coiling(e)) {
            body.xRot -= 0.5F * t;
            left[0].zRot -= 0.9F * t; right[0].zRot += 0.9F * t;
            left[1].zRot -= 0.5F * t; right[1].zRot += 0.5F * t;
        } else if (BeastAnim.releasing(e)) {
            body.xRot += 0.3F;
            left[0].yRot -= 0.6F; right[0].yRot += 0.6F;
        }

        float f = BeastAnim.flinch(e, age);
        body.xRot -= f * 0.3F;
        float d = BeastAnim.death(e, age);
        for (int i = 0; i < 4; i++) { left[i].zRot -= d * 1.1F; right[i].zRot += d * 1.1F; }
        CreatureLife.animate(root, e, age, yaw, pitch);
    }
}
