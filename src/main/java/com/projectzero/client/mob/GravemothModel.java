package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.beast.GravemothEntity;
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
 * Gravemoth: built in {@code tools/mobs/beasts.py}. Wings beat in a figure-eight (fore and hind wings a beat
 * apart) with the body bobbing on each downstroke; at rest on the ground the wings fold flat like a tent.
 * Attacks: {@code dust_veil} (wings lift high and hold, then three hard beats shed the dust) and
 * {@code moth_nip} (the abdomen tucks, the head darts down).
 */
public class GravemothModel extends HierarchicalModel<GravemothEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("gravemoth"), "main");

    private final ModelPart root, body, head, abdomen, leftWing, rightWing, leftHind, rightHind, leftAntenna, rightAntenna;

    public GravemothModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        abdomen = body.getChild("abdomen");
        leftWing = body.getChild("left_wing");
        rightWing = body.getChild("right_wing");
        leftHind = body.getChild("left_hindwing");
        rightHind = body.getChild("right_hindwing");
        leftAntenna = head.getChild("left_antenna");
        rightAntenna = head.getChild("right_antenna");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-1.6F, -1.7F, -3F, 3.2F, 3.3F, 4.2F)
                        .texOffs(70, 28).mirror(false).addBox(-2F, -1.2F, -2.4F, 4F, 2.4F, 3F),
                PartPose.offsetAndRotation(0F, 16F, 0F, 0.25F, 0F, 0F));
        p_body.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(70, 56).mirror(false).addBox(-0.65F, -1.216F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(96, 69).mirror(false).addBox(-0.377F, -1.9F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(-0.878F, 0.959F, -2.6F, -0.5F, 0F, -2.4F));
        p_body.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(77, 56).mirror(false).addBox(-0.65F, -1.216F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(101, 69).mirror(false).addBox(-0.377F, -1.9F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(-1.299F, 0.038F, -2.6F, -0.5F, 0F, -1.6F));
        p_body.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(84, 56).mirror(false).addBox(-0.65F, -1.216F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(106, 69).mirror(false).addBox(-0.377F, -1.9F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(-0.933F, -0.906F, -2.6F, -0.5F, 0F, -0.8F));
        p_body.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(91, 56).mirror(false).addBox(-0.65F, -1.216F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(111, 69).mirror(false).addBox(-0.377F, -1.9F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(0F, -1.3F, -2.6F, -0.5F, 0F, 0F));
        p_body.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(98, 56).mirror(false).addBox(-0.65F, -1.216F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(116, 69).mirror(false).addBox(-0.377F, -1.9F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(0.933F, -0.906F, -2.6F, -0.5F, 0F, 0.8F));
        p_body.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(105, 56).mirror(false).addBox(-0.65F, -1.216F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(121, 69).mirror(false).addBox(-0.377F, -1.9F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(1.299F, 0.038F, -2.6F, -0.5F, 0F, 1.6F));
        p_body.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(112, 56).mirror(false).addBox(-0.65F, -1.216F, -0.35F, 1.3F, 1.216F, 0.7F)
                        .texOffs(0, 73).mirror(false).addBox(-0.377F, -1.9F, -0.224F, 0.754F, 0.874F, 0.448F),
                PartPose.offsetAndRotation(0.878F, 0.959F, -2.6F, -0.5F, 0F, 2.4F));
        p_body.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(119, 56).mirror(false).addBox(-0.45F, -1.792F, -0.3F, 0.9F, 1.792F, 0.6F)
                        .texOffs(124, 56).mirror(false).addBox(-0.261F, -2.8F, -0.192F, 0.522F, 1.288F, 0.384F),
                PartPose.offsetAndRotation(0.5F, -1.5F, -1.6F, -1.25F, 0.1F, 0.3F));
        p_body.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(0, 61).mirror(false).addBox(-0.45F, -1.792F, -0.3F, 0.9F, 1.792F, 0.6F)
                        .texOffs(5, 61).mirror(false).addBox(-0.261F, -2.8F, -0.192F, 0.522F, 1.288F, 0.384F),
                PartPose.offsetAndRotation(1F, -1.2F, -1.2F, -1.25F, 0.1F, 0.3F));
        p_body.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(10, 61).mirror(false).addBox(-0.45F, -1.792F, -0.3F, 0.9F, 1.792F, 0.6F)
                        .texOffs(15, 61).mirror(false).addBox(-0.261F, -2.8F, -0.192F, 0.522F, 1.288F, 0.384F),
                PartPose.offsetAndRotation(1.5F, -0.9F, -0.8F, -1.25F, 0.1F, 0.3F));
        p_body.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(20, 61).mirror(false).addBox(-0.45F, -1.792F, -0.3F, 0.9F, 1.792F, 0.6F)
                        .texOffs(25, 61).mirror(false).addBox(-0.261F, -2.8F, -0.192F, 0.522F, 1.288F, 0.384F),
                PartPose.offsetAndRotation(-0.5F, -1.5F, -1.6F, -1.25F, -0.1F, -0.3F));
        p_body.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(30, 61).mirror(false).addBox(-0.45F, -1.792F, -0.3F, 0.9F, 1.792F, 0.6F)
                        .texOffs(35, 61).mirror(false).addBox(-0.261F, -2.8F, -0.192F, 0.522F, 1.288F, 0.384F),
                PartPose.offsetAndRotation(-1F, -1.2F, -1.2F, -1.25F, -0.1F, -0.3F));
        p_body.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(40, 61).mirror(false).addBox(-0.45F, -1.792F, -0.3F, 0.9F, 1.792F, 0.6F)
                        .texOffs(45, 61).mirror(false).addBox(-0.261F, -2.8F, -0.192F, 0.522F, 1.288F, 0.384F),
                PartPose.offsetAndRotation(-1.5F, -0.9F, -0.8F, -1.25F, -0.1F, -0.3F));
        PartDefinition p_abdomen = p_body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(116, 43).mirror(false).addBox(-1.45F, -1.45F, 0F, 2.9F, 2.9F, 1.4F)
                        .texOffs(0, 50).mirror(false).addBox(-1.57F, -1.57F, 0.95F, 3.14F, 3.14F, 0.4F)
                        .texOffs(11, 50).mirror(false).addBox(-1.28F, -1.28F, 1.25F, 2.56F, 2.56F, 1.4F)
                        .texOffs(59, 50).mirror(false).addBox(-1.4F, -1.4F, 2.2F, 2.8F, 2.8F, 0.4F)
                        .texOffs(22, 50).mirror(false).addBox(-1.11F, -1.11F, 2.5F, 2.22F, 2.22F, 1.4F)
                        .texOffs(68, 50).mirror(false).addBox(-1.23F, -1.23F, 3.45F, 2.46F, 2.46F, 0.4F)
                        .texOffs(77, 50).mirror(false).addBox(-0.94F, -0.94F, 3.75F, 1.88F, 1.88F, 1.4F)
                        .texOffs(86, 50).mirror(false).addBox(-1.06F, -1.06F, 4.7F, 2.12F, 2.12F, 0.4F)
                        .texOffs(95, 50).mirror(false).addBox(-0.77F, -0.77F, 5F, 1.54F, 1.54F, 1.4F)
                        .texOffs(50, 61).mirror(false).addBox(-0.89F, -0.89F, 5.95F, 1.78F, 1.78F, 0.4F),
                PartPose.offsetAndRotation(0F, 0F, 1F, -0.2F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(57, 61).mirror(false).addBox(-0.4F, -0.4F, 0F, 0.8F, 0.8F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 6F, 0F, -0.5F, 0F));
        p_abdomen.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(64, 61).mirror(false).addBox(-0.4F, -0.4F, 0F, 0.8F, 0.8F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 6F, 0F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(71, 61).mirror(false).addBox(-0.4F, -0.4F, 0F, 0.8F, 0.8F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 6F, 0F, 0.5F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(85, 28).mirror(false).addBox(-1.3F, -1.4F, -2.2F, 2.6F, 2.6F, 2.4F)
                        .texOffs(78, 61).mirror(false).addBox(-0.9F, -1.7F, -1.9F, 1.8F, 0.8F, 1.8F)
                        .texOffs(5, 73).mirror(false).addBox(-0.6F, 0.2F, -2.6F, 1.2F, 1F, 0.8F),
                PartPose.offsetAndRotation(0F, 0F, -3F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(104, 50).mirror(false).addBox(-0.8F, -0.95F, -0.55F, 1.6F, 1.9F, 1.1F)
                        .texOffs(87, 61).mirror(false).addBox(-0.6F, -0.75F, -0.8F, 1.2F, 1.5F, 0.5F)
                        .texOffs(12, 73).mirror(false).addBox(-0.35F, -0.45F, -0.95F, 0.7F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(1.15F, -0.4F, -1.8F, 0F, -0.55F, 0F));
        p_head.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(94, 61).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 1.1F, 0.5F),
                PartPose.offsetAndRotation(0.4F, 0.9F, -2.3F, -0.3F, -0.2F, 0F));
        p_head.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(113, 50).mirror().addBox(-0.8F, -0.95F, -0.55F, 1.6F, 1.9F, 1.1F)
                        .texOffs(99, 61).mirror().addBox(-0.6F, -0.75F, -0.8F, 1.2F, 1.5F, 0.5F)
                        .texOffs(17, 73).mirror().addBox(-0.35F, -0.45F, -0.95F, 0.7F, 0.9F, 0.4F),
                PartPose.offsetAndRotation(-1.15F, -0.4F, -1.8F, 0F, 0.55F, 0F));
        p_head.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(106, 61).mirror().addBox(-0.25F, 0F, -0.25F, 0.5F, 1.1F, 0.5F),
                PartPose.offsetAndRotation(-0.4F, 0.9F, -2.3F, -0.3F, 0.2F, 0F));
        p_head.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(22, 73).mirror(false).addBox(-0.15F, 0F, -0.9F, 0.3F, 0.3F, 1F)
                        .texOffs(111, 61).mirror(false).addBox(-0.15F, 0F, -1.1F, 0.3F, 1.2F, 0.3F)
                        .texOffs(27, 73).mirror(false).addBox(-0.15F, 0.9F, -0.9F, 0.3F, 0.3F, 0.8F)
                        .texOffs(32, 73).mirror(false).addBox(-0.15F, 0.4F, -0.4F, 0.3F, 0.7F, 0.3F),
                PartPose.offsetAndRotation(0F, 0.9F, -2.5F, 0.2F, 0F, 0F));
        PartDefinition p_left_antenna = p_head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                        .texOffs(98, 28).mirror(false).addBox(-0.18F, -0.18F, -4.6F, 0.36F, 0.36F, 4.7F),
                PartPose.offsetAndRotation(0.7F, -1.3F, -1.8F, -0.8F, -0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(37, 73).mirror(false).addBox(0F, -0.09F, -0.13F, 0.94F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -0.8F, 0F, 0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(42, 73).mirror().addBox(-0.94F, -0.09F, -0.13F, 0.94F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -0.8F, 0F, -0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(47, 73).mirror(false).addBox(0F, -0.09F, -0.13F, 1.377F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -1.42F, 0F, 0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(54, 73).mirror().addBox(-1.377F, -0.09F, -0.13F, 1.377F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -1.42F, 0F, -0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(61, 73).mirror(false).addBox(0F, -0.09F, -0.13F, 1.587F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.04F, 0F, 0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(68, 73).mirror().addBox(-1.587F, -0.09F, -0.13F, 1.587F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.04F, 0F, -0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(75, 73).mirror(false).addBox(0F, -0.09F, -0.13F, 1.536F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.66F, 0F, 0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(82, 73).mirror().addBox(-1.536F, -0.09F, -0.13F, 1.536F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.66F, 0F, -0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(89, 73).mirror(false).addBox(0F, -0.09F, -0.13F, 1.233F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.28F, 0F, 0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(96, 73).mirror().addBox(-1.233F, -0.09F, -0.13F, 1.233F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.28F, 0F, -0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(103, 73).mirror(false).addBox(0F, -0.09F, -0.13F, 0.726F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.9F, 0F, 0.5F, 0F));
        p_left_antenna.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(108, 73).mirror().addBox(-0.726F, -0.09F, -0.13F, 0.726F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.9F, 0F, -0.5F, 0F));
        PartDefinition p_right_antenna = p_head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                        .texOffs(111, 28).mirror().addBox(-0.18F, -0.18F, -4.6F, 0.36F, 0.36F, 4.7F),
                PartPose.offsetAndRotation(-0.7F, -1.3F, -1.8F, -0.8F, 0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(113, 73).mirror(false).addBox(0F, -0.09F, -0.13F, 0.94F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -0.8F, 0F, 0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(118, 73).mirror().addBox(-0.94F, -0.09F, -0.13F, 0.94F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -0.8F, 0F, -0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(0, 76).mirror(false).addBox(0F, -0.09F, -0.13F, 1.377F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -1.42F, 0F, 0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(7, 76).mirror().addBox(-1.377F, -0.09F, -0.13F, 1.377F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -1.42F, 0F, -0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(14, 76).mirror(false).addBox(0F, -0.09F, -0.13F, 1.587F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.04F, 0F, 0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(21, 76).mirror().addBox(-1.587F, -0.09F, -0.13F, 1.587F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.04F, 0F, -0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(28, 76).mirror(false).addBox(0F, -0.09F, -0.13F, 1.536F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.66F, 0F, 0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(35, 76).mirror().addBox(-1.536F, -0.09F, -0.13F, 1.536F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -2.66F, 0F, -0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(42, 76).mirror(false).addBox(0F, -0.09F, -0.13F, 1.233F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.28F, 0F, 0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(49, 76).mirror().addBox(-1.233F, -0.09F, -0.13F, 1.233F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.28F, 0F, -0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(56, 76).mirror(false).addBox(0F, -0.09F, -0.13F, 0.726F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.9F, 0F, 0.5F, 0F));
        p_right_antenna.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(61, 76).mirror().addBox(-0.726F, -0.09F, -0.13F, 0.726F, 0.18F, 0.26F),
                PartPose.offsetAndRotation(0F, 0F, -3.9F, 0F, -0.5F, 0F));
        p_body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 56).mirror(false).addBox(-0.3F, -0.4F, -1.2F, 2.2F, 0.9F, 2.2F)
                        .texOffs(0, 36).mirror(false).addBox(0F, -0.12F, -1.2F, 2.5F, 0.24F, 4.176F)
                        .texOffs(66, 76).mirror(false).addBox(0F, -0.1F, 2.86F, 2.5F, 0.22F, 0.696F)
                        .texOffs(116, 61).mirror(false).addBox(0.192F, -0.11F, 3.44F, 2.016F, 0.22F, 1.16F)
                        .texOffs(75, 76).mirror(false).addBox(0.72F, -0.1F, 4.5F, 0.96F, 0.2F, 0.7F)
                        .texOffs(17, 36).mirror(false).addBox(-0.12F, -0.24F, -1.2F, 0.26F, 0.45F, 4.988F)
                        .texOffs(55, 19).mirror(false).addBox(2.4F, -0.07F, -1.7F, 2.5F, 0.24F, 5.256F)
                        .texOffs(80, 76).mirror(false).addBox(2.4F, -0.05F, 3.41F, 2.5F, 0.22F, 0.876F)
                        .texOffs(0, 65).mirror(false).addBox(2.592F, -0.06F, 4.14F, 2.016F, 0.22F, 1.46F)
                        .texOffs(89, 76).mirror(false).addBox(3.12F, -0.05F, 5.5F, 0.96F, 0.2F, 0.7F)
                        .texOffs(95, 0).mirror(false).addBox(2.28F, -0.19F, -1.7F, 0.26F, 0.45F, 6.278F)
                        .texOffs(0, 10).mirror(false).addBox(4.8F, -0.12F, -2.1F, 2.5F, 0.24F, 6.12F)
                        .texOffs(11, 65).mirror(false).addBox(4.8F, -0.1F, 3.85F, 2.5F, 0.22F, 1.02F)
                        .texOffs(22, 65).mirror(false).addBox(4.992F, -0.11F, 4.7F, 2.016F, 0.22F, 1.7F)
                        .texOffs(94, 76).mirror(false).addBox(5.52F, -0.1F, 6.3F, 0.96F, 0.2F, 0.7F)
                        .texOffs(19, 0).mirror(false).addBox(4.68F, -0.24F, -2.1F, 0.26F, 0.45F, 7.31F)
                        .texOffs(21, 10).mirror(false).addBox(7.2F, -0.07F, -2.4F, 2.1F, 0.24F, 6.48F)
                        .texOffs(33, 65).mirror(false).addBox(7.2F, -0.05F, 3.9F, 2.1F, 0.22F, 1.08F)
                        .texOffs(44, 65).mirror(false).addBox(7.36F, -0.06F, 4.8F, 1.68F, 0.22F, 1.8F)
                        .texOffs(99, 76).mirror(false).addBox(7.8F, -0.05F, 6.5F, 0.8F, 0.2F, 0.7F)
                        .texOffs(38, 0).mirror(false).addBox(7.08F, -0.19F, -2.4F, 0.26F, 0.45F, 7.74F)
                        .texOffs(74, 19).mirror(false).addBox(9.2F, -0.12F, -2.4F, 1.7F, 0.24F, 5.616F)
                        .texOffs(104, 76).mirror(false).addBox(9.2F, -0.1F, 3.06F, 1.7F, 0.22F, 0.936F)
                        .texOffs(53, 65).mirror(false).addBox(9.328F, -0.11F, 3.84F, 1.344F, 0.22F, 1.56F)
                        .texOffs(111, 76).mirror(false).addBox(9.68F, -0.1F, 5.3F, 0.64F, 0.2F, 0.7F)
                        .texOffs(42, 10).mirror(false).addBox(9.08F, -0.24F, -2.4F, 0.26F, 0.45F, 6.708F)
                        .texOffs(30, 36).mirror(false).addBox(10.8F, -0.07F, -2.2F, 1.5F, 0.24F, 4.032F)
                        .texOffs(116, 76).mirror(false).addBox(10.8F, -0.05F, 1.72F, 1.5F, 0.22F, 0.672F)
                        .texOffs(62, 65).mirror(false).addBox(10.912F, -0.06F, 2.28F, 1.176F, 0.22F, 1.12F)
                        .texOffs(123, 76).mirror(false).addBox(11.22F, -0.05F, 3.3F, 0.56F, 0.2F, 0.7F)
                        .texOffs(45, 36).mirror(false).addBox(10.68F, -0.19F, -2.2F, 0.26F, 0.45F, 4.816F)
                        .texOffs(13, 56).mirror(false).addBox(4.5F, -0.24F, 0.4F, 2.2F, 0.46F, 3F)
                        .texOffs(0, 79).mirror(false).addBox(4.9F, -0.24F, -0.1F, 1.4F, 0.46F, 0.6F)
                        .texOffs(7, 79).mirror(false).addBox(5.1F, -0.3F, 1F, 1F, 0.56F, 0.35F)
                        .texOffs(12, 79).mirror(false).addBox(5.1F, -0.3F, 1.8F, 1F, 0.56F, 0.35F)
                        .texOffs(17, 79).mirror(false).addBox(0F, -0.35F, -1.5F, 4.2F, 0.6F, 0.6F)
                        .texOffs(30, 79).mirror(false).addBox(4F, -0.35F, -2.1F, 4.2F, 0.6F, 0.6F)
                        .texOffs(43, 79).mirror(false).addBox(8F, -0.35F, -2.5F, 4F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(1.4F, -1.2F, -1.5F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("left_hindwing", CubeListBuilder.create()
                        .texOffs(58, 36).mirror(false).addBox(0F, -0.12F, 0F, 2.1F, 0.24F, 4.032F)
                        .texOffs(54, 79).mirror(false).addBox(0F, -0.1F, 3.92F, 2.1F, 0.22F, 0.672F)
                        .texOffs(71, 65).mirror(false).addBox(0.16F, -0.11F, 4.48F, 1.68F, 0.22F, 1.12F)
                        .texOffs(63, 79).mirror(false).addBox(0.6F, -0.1F, 5.5F, 0.8F, 0.2F, 0.7F)
                        .texOffs(75, 36).mirror(false).addBox(-0.12F, -0.24F, 0F, 0.26F, 0.45F, 4.816F)
                        .texOffs(91, 19).mirror(false).addBox(2F, -0.07F, -0.2F, 2.1F, 0.24F, 5.04F)
                        .texOffs(68, 79).mirror(false).addBox(2F, -0.05F, 4.7F, 2.1F, 0.22F, 0.84F)
                        .texOffs(80, 65).mirror(false).addBox(2.16F, -0.06F, 5.4F, 1.68F, 0.22F, 1.4F)
                        .texOffs(77, 79).mirror(false).addBox(2.6F, -0.05F, 6.7F, 0.8F, 0.2F, 0.7F)
                        .texOffs(59, 10).mirror(false).addBox(1.88F, -0.19F, -0.2F, 0.26F, 0.45F, 6.02F)
                        .texOffs(88, 36).mirror(false).addBox(4F, -0.12F, 0F, 2F, 0.24F, 4.752F)
                        .texOffs(82, 79).mirror(false).addBox(4F, -0.1F, 4.62F, 2F, 0.22F, 0.792F)
                        .texOffs(89, 65).mirror(false).addBox(4.152F, -0.11F, 5.28F, 1.596F, 0.22F, 1.32F)
                        .texOffs(89, 79).mirror(false).addBox(4.57F, -0.1F, 6.5F, 0.76F, 0.2F, 0.7F)
                        .texOffs(110, 19).mirror(false).addBox(3.88F, -0.24F, 0F, 0.26F, 0.45F, 5.676F)
                        .texOffs(33, 50).mirror(false).addBox(5.9F, -0.07F, 0.4F, 1.6F, 0.24F, 3.456F)
                        .texOffs(94, 79).mirror(false).addBox(5.9F, -0.05F, 3.76F, 1.6F, 0.22F, 0.576F)
                        .texOffs(101, 79).mirror(false).addBox(6.02F, -0.06F, 4.24F, 1.26F, 0.22F, 0.96F)
                        .texOffs(108, 79).mirror(false).addBox(6.35F, -0.05F, 5.1F, 0.6F, 0.2F, 0.7F)
                        .texOffs(103, 36).mirror(false).addBox(5.78F, -0.19F, 0.4F, 0.26F, 0.45F, 4.128F)
                        .texOffs(98, 65).mirror(false).addBox(7.4F, -0.12F, 0.9F, 1.2F, 0.24F, 1.944F)
                        .texOffs(113, 79).mirror(false).addBox(7.4F, -0.1F, 2.79F, 1.2F, 0.22F, 0.324F)
                        .texOffs(120, 79).mirror(false).addBox(7.488F, -0.11F, 3.06F, 0.924F, 0.22F, 0.54F)
                        .texOffs(0, 82).mirror(false).addBox(7.73F, -0.1F, 3.5F, 0.44F, 0.2F, 0.7F)
                        .texOffs(26, 56).mirror(false).addBox(7.28F, -0.24F, 0.9F, 0.26F, 0.45F, 2.322F),
                PartPose.offsetAndRotation(1.2F, -0.8F, 1.5F, 0F, 0F, 0F));
        PartDefinition p_left_leg0 = p_body.addOrReplaceChild("left_leg0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d45 = p_left_leg0.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(5, 82).mirror(false).addBox(-0.125F, -0.25F, -0.25F, 0.868F, 0.5F, 0.5F)
                        .texOffs(10, 82).mirror(false).addBox(0.7F, -0.19F, -0.19F, 0.77F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(1F, 1.2F, -2F, 0F, 0.5F, 0.3F));
        PartDefinition p_d46 = p_d45.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(15, 82).mirror(false).addBox(-0.09F, -0.18F, -0.18F, 0.93F, 0.36F, 0.36F)
                        .texOffs(20, 82).mirror(false).addBox(0.75F, -0.137F, -0.137F, 0.825F, 0.274F, 0.274F),
                PartPose.offsetAndRotation(1.4F, 0F, 0F, 0F, 0F, 0.55F));
        p_d46.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(25, 82).mirror(false).addBox(-0.065F, -0.13F, -0.13F, 0.744F, 0.26F, 0.26F)
                        .texOffs(30, 82).mirror(false).addBox(0.6F, -0.099F, -0.099F, 0.66F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.5F));
        PartDefinition p_left_leg1 = p_body.addOrReplaceChild("left_leg1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d48 = p_left_leg1.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(35, 82).mirror(false).addBox(-0.125F, -0.25F, -0.25F, 0.868F, 0.5F, 0.5F)
                        .texOffs(40, 82).mirror(false).addBox(0.7F, -0.19F, -0.19F, 0.77F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(1F, 1.2F, -0.7F, 0F, 0F, 0.3F));
        PartDefinition p_d49 = p_d48.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(45, 82).mirror(false).addBox(-0.09F, -0.18F, -0.18F, 0.93F, 0.36F, 0.36F)
                        .texOffs(50, 82).mirror(false).addBox(0.75F, -0.137F, -0.137F, 0.825F, 0.274F, 0.274F),
                PartPose.offsetAndRotation(1.4F, 0F, 0F, 0F, 0F, 0.55F));
        p_d49.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(55, 82).mirror(false).addBox(-0.065F, -0.13F, -0.13F, 0.744F, 0.26F, 0.26F)
                        .texOffs(60, 82).mirror(false).addBox(0.6F, -0.099F, -0.099F, 0.66F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.5F));
        PartDefinition p_left_leg2 = p_body.addOrReplaceChild("left_leg2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d51 = p_left_leg2.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(65, 82).mirror(false).addBox(-0.125F, -0.25F, -0.25F, 0.868F, 0.5F, 0.5F)
                        .texOffs(70, 82).mirror(false).addBox(0.7F, -0.19F, -0.19F, 0.77F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(1F, 1.2F, 0.6F, 0F, -0.5F, 0.3F));
        PartDefinition p_d52 = p_d51.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(75, 82).mirror(false).addBox(-0.09F, -0.18F, -0.18F, 0.93F, 0.36F, 0.36F)
                        .texOffs(80, 82).mirror(false).addBox(0.75F, -0.137F, -0.137F, 0.825F, 0.274F, 0.274F),
                PartPose.offsetAndRotation(1.4F, 0F, 0F, 0F, 0F, 0.55F));
        p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(85, 82).mirror(false).addBox(-0.065F, -0.13F, -0.13F, 0.744F, 0.26F, 0.26F)
                        .texOffs(90, 82).mirror(false).addBox(0.6F, -0.099F, -0.099F, 0.66F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.5F));
        p_body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(35, 56).mirror().addBox(-1.9F, -0.4F, -1.2F, 2.2F, 0.9F, 2.2F)
                        .texOffs(0, 43).mirror().addBox(-2.5F, -0.12F, -1.2F, 2.5F, 0.24F, 4.176F)
                        .texOffs(95, 82).mirror().addBox(-2.5F, -0.1F, 2.86F, 2.5F, 0.22F, 0.696F)
                        .texOffs(107, 65).mirror().addBox(-2.208F, -0.11F, 3.44F, 2.016F, 0.22F, 1.16F)
                        .texOffs(104, 82).mirror().addBox(-1.68F, -0.1F, 4.5F, 0.96F, 0.2F, 0.7F)
                        .texOffs(17, 43).mirror().addBox(-0.14F, -0.24F, -1.2F, 0.26F, 0.45F, 4.988F)
                        .texOffs(0, 28).mirror().addBox(-4.9F, -0.07F, -1.7F, 2.5F, 0.24F, 5.256F)
                        .texOffs(109, 82).mirror().addBox(-4.9F, -0.05F, 3.41F, 2.5F, 0.22F, 0.876F)
                        .texOffs(118, 65).mirror().addBox(-4.608F, -0.06F, 4.14F, 2.016F, 0.22F, 1.46F)
                        .texOffs(118, 82).mirror().addBox(-4.08F, -0.05F, 5.5F, 0.96F, 0.2F, 0.7F)
                        .texOffs(76, 10).mirror().addBox(-2.54F, -0.19F, -1.7F, 0.26F, 0.45F, 6.278F)
                        .texOffs(93, 10).mirror().addBox(-7.3F, -0.12F, -2.1F, 2.5F, 0.24F, 6.12F)
                        .texOffs(0, 69).mirror().addBox(-7.3F, -0.1F, 3.85F, 2.5F, 0.22F, 1.02F)
                        .texOffs(11, 69).mirror().addBox(-7.008F, -0.11F, 4.7F, 2.016F, 0.22F, 1.7F)
                        .texOffs(123, 82).mirror().addBox(-6.48F, -0.1F, 6.3F, 0.96F, 0.2F, 0.7F)
                        .texOffs(57, 0).mirror().addBox(-4.94F, -0.24F, -2.1F, 0.26F, 0.45F, 7.31F)
                        .texOffs(0, 19).mirror().addBox(-9.3F, -0.07F, -2.4F, 2.1F, 0.24F, 6.48F)
                        .texOffs(22, 69).mirror().addBox(-9.3F, -0.05F, 3.9F, 2.1F, 0.22F, 1.08F)
                        .texOffs(33, 69).mirror().addBox(-9.04F, -0.06F, 4.8F, 1.68F, 0.22F, 1.8F)
                        .texOffs(0, 85).mirror().addBox(-8.6F, -0.05F, 6.5F, 0.8F, 0.2F, 0.7F)
                        .texOffs(76, 0).mirror().addBox(-7.34F, -0.19F, -2.4F, 0.26F, 0.45F, 7.74F)
                        .texOffs(19, 28).mirror().addBox(-10.9F, -0.12F, -2.4F, 1.7F, 0.24F, 5.616F)
                        .texOffs(5, 85).mirror().addBox(-10.9F, -0.1F, 3.06F, 1.7F, 0.22F, 0.936F)
                        .texOffs(42, 69).mirror().addBox(-10.672F, -0.11F, 3.84F, 1.344F, 0.22F, 1.56F)
                        .texOffs(12, 85).mirror().addBox(-10.32F, -0.1F, 5.3F, 0.64F, 0.2F, 0.7F)
                        .texOffs(21, 19).mirror().addBox(-9.34F, -0.24F, -2.4F, 0.26F, 0.45F, 6.708F)
                        .texOffs(30, 43).mirror().addBox(-12.3F, -0.07F, -2.2F, 1.5F, 0.24F, 4.032F)
                        .texOffs(17, 85).mirror().addBox(-12.3F, -0.05F, 1.72F, 1.5F, 0.22F, 0.672F)
                        .texOffs(51, 69).mirror().addBox(-12.088F, -0.06F, 2.28F, 1.176F, 0.22F, 1.12F)
                        .texOffs(24, 85).mirror().addBox(-11.78F, -0.05F, 3.3F, 0.56F, 0.2F, 0.7F)
                        .texOffs(45, 43).mirror().addBox(-10.94F, -0.19F, -2.2F, 0.26F, 0.45F, 4.816F)
                        .texOffs(48, 56).mirror().addBox(-6.7F, -0.24F, 0.4F, 2.2F, 0.46F, 3F)
                        .texOffs(29, 85).mirror().addBox(-6.3F, -0.24F, -0.1F, 1.4F, 0.46F, 0.6F)
                        .texOffs(36, 85).mirror().addBox(-6.1F, -0.3F, 1F, 1F, 0.56F, 0.35F)
                        .texOffs(41, 85).mirror().addBox(-6.1F, -0.3F, 1.8F, 1F, 0.56F, 0.35F)
                        .texOffs(46, 85).mirror().addBox(-4.2F, -0.35F, -1.5F, 4.2F, 0.6F, 0.6F)
                        .texOffs(59, 85).mirror().addBox(-8.2F, -0.35F, -2.1F, 4.2F, 0.6F, 0.6F)
                        .texOffs(72, 85).mirror().addBox(-12F, -0.35F, -2.5F, 4F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-1.4F, -1.2F, -1.5F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("right_hindwing", CubeListBuilder.create()
                        .texOffs(58, 43).mirror().addBox(-2.1F, -0.12F, 0F, 2.1F, 0.24F, 4.032F)
                        .texOffs(83, 85).mirror().addBox(-2.1F, -0.1F, 3.92F, 2.1F, 0.22F, 0.672F)
                        .texOffs(60, 69).mirror().addBox(-1.84F, -0.11F, 4.48F, 1.68F, 0.22F, 1.12F)
                        .texOffs(92, 85).mirror().addBox(-1.4F, -0.1F, 5.5F, 0.8F, 0.2F, 0.7F)
                        .texOffs(75, 43).mirror().addBox(-0.14F, -0.24F, 0F, 0.26F, 0.45F, 4.816F)
                        .texOffs(36, 28).mirror().addBox(-4.1F, -0.07F, -0.2F, 2.1F, 0.24F, 5.04F)
                        .texOffs(97, 85).mirror().addBox(-4.1F, -0.05F, 4.7F, 2.1F, 0.22F, 0.84F)
                        .texOffs(69, 69).mirror().addBox(-3.84F, -0.06F, 5.4F, 1.68F, 0.22F, 1.4F)
                        .texOffs(106, 85).mirror().addBox(-3.4F, -0.05F, 6.7F, 0.8F, 0.2F, 0.7F)
                        .texOffs(38, 19).mirror().addBox(-2.14F, -0.19F, -0.2F, 0.26F, 0.45F, 6.02F)
                        .texOffs(88, 43).mirror().addBox(-6F, -0.12F, 0F, 2F, 0.24F, 4.752F)
                        .texOffs(111, 85).mirror().addBox(-6F, -0.1F, 4.62F, 2F, 0.22F, 0.792F)
                        .texOffs(78, 69).mirror().addBox(-5.748F, -0.11F, 5.28F, 1.596F, 0.22F, 1.32F)
                        .texOffs(118, 85).mirror().addBox(-5.33F, -0.1F, 6.5F, 0.76F, 0.2F, 0.7F)
                        .texOffs(55, 28).mirror().addBox(-4.14F, -0.24F, 0F, 0.26F, 0.45F, 5.676F)
                        .texOffs(46, 50).mirror().addBox(-7.5F, -0.07F, 0.4F, 1.6F, 0.24F, 3.456F)
                        .texOffs(0, 88).mirror().addBox(-7.5F, -0.05F, 3.76F, 1.6F, 0.22F, 0.576F)
                        .texOffs(7, 88).mirror().addBox(-7.28F, -0.06F, 4.24F, 1.26F, 0.22F, 0.96F)
                        .texOffs(14, 88).mirror().addBox(-6.95F, -0.05F, 5.1F, 0.6F, 0.2F, 0.7F)
                        .texOffs(103, 43).mirror().addBox(-6.04F, -0.19F, 0.4F, 0.26F, 0.45F, 4.128F)
                        .texOffs(87, 69).mirror().addBox(-8.6F, -0.12F, 0.9F, 1.2F, 0.24F, 1.944F)
                        .texOffs(19, 88).mirror().addBox(-8.6F, -0.1F, 2.79F, 1.2F, 0.22F, 0.324F)
                        .texOffs(26, 88).mirror().addBox(-8.412F, -0.11F, 3.06F, 0.924F, 0.22F, 0.54F)
                        .texOffs(31, 88).mirror().addBox(-8.17F, -0.1F, 3.5F, 0.44F, 0.2F, 0.7F)
                        .texOffs(61, 56).mirror().addBox(-7.54F, -0.24F, 0.9F, 0.26F, 0.45F, 2.322F),
                PartPose.offsetAndRotation(-1.2F, -0.8F, 1.5F, 0F, 0F, 0F));
        PartDefinition p_right_leg0 = p_body.addOrReplaceChild("right_leg0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d54 = p_right_leg0.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(36, 88).mirror().addBox(-0.743F, -0.25F, -0.25F, 0.868F, 0.5F, 0.5F)
                        .texOffs(41, 88).mirror().addBox(-1.47F, -0.19F, -0.19F, 0.77F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(-1F, 1.2F, -2F, 0F, -0.5F, -0.3F));
        PartDefinition p_d55 = p_d54.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(46, 88).mirror().addBox(-0.84F, -0.18F, -0.18F, 0.93F, 0.36F, 0.36F)
                        .texOffs(51, 88).mirror().addBox(-1.575F, -0.137F, -0.137F, 0.825F, 0.274F, 0.274F),
                PartPose.offsetAndRotation(-1.4F, 0F, 0F, 0F, 0F, -0.55F));
        p_d55.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(56, 88).mirror().addBox(-0.679F, -0.13F, -0.13F, 0.744F, 0.26F, 0.26F)
                        .texOffs(61, 88).mirror().addBox(-1.26F, -0.099F, -0.099F, 0.66F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.5F));
        PartDefinition p_right_leg1 = p_body.addOrReplaceChild("right_leg1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d57 = p_right_leg1.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(66, 88).mirror().addBox(-0.743F, -0.25F, -0.25F, 0.868F, 0.5F, 0.5F)
                        .texOffs(71, 88).mirror().addBox(-1.47F, -0.19F, -0.19F, 0.77F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(-1F, 1.2F, -0.7F, 0F, 0F, -0.3F));
        PartDefinition p_d58 = p_d57.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(76, 88).mirror().addBox(-0.84F, -0.18F, -0.18F, 0.93F, 0.36F, 0.36F)
                        .texOffs(81, 88).mirror().addBox(-1.575F, -0.137F, -0.137F, 0.825F, 0.274F, 0.274F),
                PartPose.offsetAndRotation(-1.4F, 0F, 0F, 0F, 0F, -0.55F));
        p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(86, 88).mirror().addBox(-0.679F, -0.13F, -0.13F, 0.744F, 0.26F, 0.26F)
                        .texOffs(91, 88).mirror().addBox(-1.26F, -0.099F, -0.099F, 0.66F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.5F));
        PartDefinition p_right_leg2 = p_body.addOrReplaceChild("right_leg2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d60 = p_right_leg2.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(96, 88).mirror().addBox(-0.743F, -0.25F, -0.25F, 0.868F, 0.5F, 0.5F)
                        .texOffs(101, 88).mirror().addBox(-1.47F, -0.19F, -0.19F, 0.77F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(-1F, 1.2F, 0.6F, 0F, 0.5F, -0.3F));
        PartDefinition p_d61 = p_d60.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(106, 88).mirror().addBox(-0.84F, -0.18F, -0.18F, 0.93F, 0.36F, 0.36F)
                        .texOffs(111, 88).mirror().addBox(-1.575F, -0.137F, -0.137F, 0.825F, 0.274F, 0.274F),
                PartPose.offsetAndRotation(-1.4F, 0F, 0F, 0F, 0F, -0.55F));
        p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(116, 88).mirror().addBox(-0.679F, -0.13F, -0.13F, 0.744F, 0.26F, 0.26F)
                        .texOffs(121, 88).mirror().addBox(-1.26F, -0.099F, -0.099F, 0.66F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.5F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GravemothEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float t = BeastAnim.phaseT(e, age, 6F);
        boolean dust = "dust_veil".equals(e.syncedAttackId());
        boolean resting = e.onGround() && e.syncedAttackId().isEmpty();
        if (resting) {
            leftWing.zRot -= 0.25F; rightWing.zRot += 0.25F;     // folded into a low tent
            leftWing.yRot += 0.5F; rightWing.yRot -= 0.5F;
            leftHind.yRot += 0.6F; rightHind.yRot -= 0.6F;
            leftWing.zRot += Mth.sin(age * 0.05F) * 0.05F;
        } else {
            float speed = dust && BeastAnim.releasing(e) ? 1.6F : 0.9F;
            float beat = Mth.sin(age * speed);
            leftWing.zRot -= beat * 0.9F;
            rightWing.zRot += beat * 0.9F;
            leftWing.yRot += Mth.cos(age * speed) * 0.2F;          // figure-eight sweep
            rightWing.yRot -= Mth.cos(age * speed) * 0.2F;
            float hb = Mth.sin(age * speed - 0.6F);
            leftHind.zRot -= hb * 0.7F;
            rightHind.zRot += hb * 0.7F;
            body.y += Math.max(0F, beat) * 1.0F;
        }
        abdomen.xRot += Mth.sin(age * 0.12F) * 0.06F;
        leftAntenna.xRot += Mth.sin(age * 0.3F) * 0.1F;
        rightAntenna.xRot += Mth.sin(age * 0.3F + 1F) * 0.1F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.4F;

        if (dust && BeastAnim.coiling(e)) {
            leftWing.zRot -= 0.9F * t; rightWing.zRot += 0.9F * t;  // wings held high, body tipped back
            leftHind.zRot -= 0.6F * t; rightHind.zRot += 0.6F * t;
            body.xRot -= 0.35F * t;
        } else if (!dust && !e.syncedAttackId().isEmpty()) {
            if (BeastAnim.coiling(e)) {
                abdomen.xRot += 0.5F * t; head.xRot -= 0.3F * t;
            } else if (BeastAnim.releasing(e)) {
                body.xRot += 0.5F; head.xRot += 0.4F;
            }
        }

        float f = BeastAnim.flinch(e, age);
        body.zRot += f * 0.4F;
        float d = BeastAnim.death(e, age);
        leftWing.zRot += d * 1.2F; rightWing.zRot -= d * 1.2F;
        abdomen.xRot += d * 0.5F;
    }
}
