package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import com.projectzero.mobs.vowless.VowlessBanneretEntity;

/**
 * Vowless Banneret (built in {@code tools/mobs/round2.py}): plate, cold flame, cape and a tall standard; it leads the
 * line rather than duelling. Attacks: {@code banner_sweep} (the pole swung wide) and {@code rally_cry} (standard
 * raised high).
 */
public class VowlessBanneretModel extends Round2BipedModel<VowlessBanneretEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("vowless_banneret"), "main");

    private final ModelPart flame, plume;
    private final @Nullable ModelPart banner;
    private final ModelPart cape;

    public VowlessBanneretModel(ModelPart root) {
        super(root);
        flame = head.getChild("flame");
        plume = head.getChild("plume");
        banner = weapon != null ? opt(weapon, "banner") : null;
        cape = body.getChild("cape");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(9, 0).mirror(false).addBox(-3.8F, -12.6F, -2.1F, 7.6F, 12.6F, 4.2F)
                        .texOffs(71, 0).mirror(false).addBox(-4.3F, -12.4F, -2.7F, 8.6F, 5F, 5.2F)
                        .texOffs(0, 46).mirror(false).addBox(-3.9F, -7.6F, -2.6F, 7.8F, 1.8F, 4.9F)
                        .texOffs(27, 46).mirror(false).addBox(-0.35F, -12.2F, -3.65F, 0.7F, 6F, 0.7F)
                        .texOffs(32, 46).mirror(false).addBox(-3.7F, -6F, -2.35F, 7.4F, 1.75F, 4.7F)
                        .texOffs(34, 62).mirror(false).addBox(-3.8F, -4.6F, -2.45F, 7.6F, 0.35F, 4.9F)
                        .texOffs(59, 46).mirror(false).addBox(-3.85F, -4.5F, -2.5F, 7.7F, 1.75F, 5F)
                        .texOffs(86, 46).mirror(false).addBox(-3.95F, -3.1F, -2.6F, 7.9F, 0.35F, 5.2F)
                        .texOffs(225, 0).mirror(false).addBox(-4F, -3F, -2.65F, 8F, 1.75F, 5.3F)
                        .texOffs(115, 46).mirror(false).addBox(-4.1F, -1.6F, -2.75F, 8.2F, 0.35F, 5.5F)
                        .texOffs(0, 37).mirror(false).addBox(-4.2F, -1.8F, -2.8F, 8.4F, 1.2F, 5.6F)
                        .texOffs(78, 88).mirror(false).addBox(-0.9F, -2F, -3.15F, 1.8F, 1.6F, 0.5F)
                        .texOffs(11, 97).mirror(false).addBox(-0.42F, -1.65F, -3.3F, 0.84F, 0.9F, 0.3F)
                        .texOffs(16, 97).mirror(false).addBox(-3.224F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(21, 97).mirror(false).addBox(-2.048F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(26, 97).mirror(false).addBox(1.816F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(31, 97).mirror(false).addBox(2.992F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(108, 70).mirror(false).addBox(1.772F, -1.2F, -3.9F, 2F, 2.2F, 1.3F)
                        .texOffs(85, 88).mirror(false).addBox(1.672F, -1.32F, -4.05F, 2.2F, 0.9F, 1.45F)
                        .texOffs(36, 97).mirror(false).addBox(2.572F, -0.5F, -4.2F, 0.4F, 0.45F, 0.3F)
                        .texOffs(117, 70).mirror(false).addBox(-4.546F, -1.2F, -3.9F, 1.7F, 2.2F, 1.3F)
                        .texOffs(96, 88).mirror(false).addBox(-4.646F, -1.32F, -4.05F, 1.9F, 0.9F, 1.45F)
                        .texOffs(41, 97).mirror(false).addBox(-3.896F, -0.5F, -4.2F, 0.4F, 0.45F, 0.3F)
                        .texOffs(146, 46).mirror(false).addBox(-3F, -14F, -2.4F, 6F, 1.05F, 4.8F)
                        .texOffs(61, 62).mirror(false).addBox(-3.1F, -13.3F, -2.5F, 6.2F, 0.35F, 5F)
                        .texOffs(31, 37).mirror(false).addBox(-3.5F, -13.2F, -2.9F, 7F, 1.05F, 5.8F)
                        .texOffs(169, 46).mirror(false).addBox(-3.6F, -12.5F, -3F, 7.2F, 0.35F, 6F)
                        .texOffs(46, 97).mirror(false).addBox(-3.925F, -11.825F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(51, 97).mirror(false).addBox(-3.925F, -10.025F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(56, 97).mirror(false).addBox(-3.925F, -8.225F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(61, 97).mirror(false).addBox(3.475F, -11.825F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(66, 97).mirror(false).addBox(3.475F, -10.025F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(71, 97).mirror(false).addBox(3.475F, -8.225F, -3.575F, 0.45F, 0.45F, 0.45F),
                PartPose.offsetAndRotation(0F, 11F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(102, 0).mirror(false).addBox(-2.5F, -6.4F, -2.2F, 5F, 6F, 4.8F)
                        .texOffs(58, 37).mirror(false).addBox(-3F, -7F, -2.4F, 6F, 1.6F, 5.4F)
                        .texOffs(86, 62).mirror(false).addBox(-2.5F, -7.7F, -1.9F, 5F, 0.9F, 4.4F)
                        .texOffs(83, 37).mirror(false).addBox(-3F, -5.6F, 1.6F, 6F, 5.4F, 1.4F)
                        .texOffs(126, 70).mirror(false).addBox(-3.2F, -0.9F, 0.6F, 6.4F, 1.2F, 2.8F)
                        .texOffs(123, 0).mirror(false).addBox(2.3F, -5.6F, -2.4F, 0.8F, 5.2F, 4.4F)
                        .texOffs(206, 77).mirror(false).addBox(2.9F, -4.6F, -1.4F, 0.5F, 1.2F, 1.2F)
                        .texOffs(76, 97).mirror(false).addBox(2.9F, -6.2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(81, 97).mirror(false).addBox(2.9F, -3.6F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(86, 97).mirror(false).addBox(2.9F, -2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(136, 0).mirror().addBox(-3.1F, -5.6F, -2.4F, 0.8F, 5.2F, 4.4F)
                        .texOffs(213, 77).mirror().addBox(-3.4F, -4.6F, -1.4F, 0.5F, 1.2F, 1.2F)
                        .texOffs(91, 97).mirror(false).addBox(-3.3F, -6.2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(96, 97).mirror(false).addBox(-3.3F, -3.6F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(101, 97).mirror(false).addBox(-3.3F, -2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(198, 46).mirror(false).addBox(-0.35F, -5.6F, -3.5F, 0.7F, 5.8F, 0.7F)
                        .texOffs(220, 77).mirror(false).addBox(-0.4F, -8.4F, -2.4F, 0.8F, 1.6F, 1.1F)
                        .texOffs(227, 77).mirror(false).addBox(-0.4F, -9.036F, -1.35F, 0.8F, 1.6F, 1.1F)
                        .texOffs(234, 77).mirror(false).addBox(-0.4F, -9.3F, -0.3F, 0.8F, 1.6F, 1.1F)
                        .texOffs(241, 77).mirror(false).addBox(-0.4F, -9.036F, 0.75F, 0.8F, 1.6F, 1.1F)
                        .texOffs(248, 77).mirror(false).addBox(-0.4F, -8.4F, 1.8F, 0.8F, 1.6F, 1.1F),
                PartPose.offsetAndRotation(0F, -13F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(147, 70).mirror(false).addBox(-1.6F, -1.6F, -0.5F, 3.2F, 3.9F, 0.9F)
                        .texOffs(106, 97).mirror(false).addBox(-0.9F, -0.5F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(113, 97).mirror(false).addBox(-0.9F, 0.3F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(120, 97).mirror(false).addBox(-0.9F, 1.1F, -0.62F, 1.7F, 0.35F, 0.3F),
                PartPose.offsetAndRotation(1.55F, -2.3F, -2.7F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(0, 83).mirror(false).addBox(-1.75F, -0.9F, -0.7F, 3.5F, 1.3F, 1.1F)
                        .texOffs(127, 97).mirror(false).addBox(-1.75F, 0.2F, -0.78F, 3.5F, 0.35F, 1F),
                PartPose.offsetAndRotation(1.55F, -5.3F, -2.7F, 0.1F, -0.3F, 0F));
        p_head.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(158, 70).mirror().addBox(-1.6F, -1.6F, -0.5F, 3.2F, 3.9F, 0.9F)
                        .texOffs(138, 97).mirror().addBox(-0.9F, -0.5F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(145, 97).mirror().addBox(-0.9F, 0.3F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(152, 97).mirror().addBox(-0.9F, 1.1F, -0.62F, 1.7F, 0.35F, 0.3F),
                PartPose.offsetAndRotation(-1.55F, -2.3F, -2.7F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(13, 83).mirror().addBox(-1.75F, -0.9F, -0.7F, 3.5F, 1.3F, 1.1F)
                        .texOffs(159, 97).mirror().addBox(-1.75F, 0.2F, -0.78F, 3.5F, 0.35F, 1F),
                PartPose.offsetAndRotation(-1.55F, -5.3F, -2.7F, 0.1F, 0.3F, 0F));
        p_head.addOrReplaceChild("flame", CubeListBuilder.create()
                        .texOffs(170, 97).mirror(false).addBox(-2.1F, -0.4F, -1.55F, 4.2F, 0.8F, 1F)
                        .texOffs(107, 62).mirror(false).addBox(-1.5F, -1.6F, -1.2F, 3F, 3F, 2.6F)
                        .texOffs(183, 97).mirror(false).addBox(0.65F, -0.55F, -1.75F, 0.9F, 1F, 0.5F)
                        .texOffs(188, 97).mirror().addBox(-1.55F, -0.55F, -1.75F, 0.9F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -4.3F, -1F, 0F, 0F, 0F));
        PartDefinition p_plume = p_head.addOrReplaceChild("plume", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -7.5F, 1F, 0F, 0F, 0F));
        p_plume.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(105, 88).mirror(false).addBox(-0.6F, -1.664F, -0.5F, 1.2F, 1.664F, 1F)
                        .texOffs(112, 88).mirror(false).addBox(-0.348F, -2.6F, -0.32F, 0.696F, 1.196F, 0.64F),
                PartPose.offsetAndRotation(0.25F, -0.8F, -1.6F, -0.1F, 0F, 0.1F));
        p_plume.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(26, 83).mirror(false).addBox(-0.6F, -2.432F, -0.5F, 1.2F, 2.432F, 1F)
                        .texOffs(117, 88).mirror(false).addBox(-0.348F, -3.8F, -0.32F, 0.696F, 1.748F, 0.64F),
                PartPose.offsetAndRotation(-0.25F, -0.6F, -0.5F, -0.35F, 0F, -0.1F));
        p_plume.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(33, 83).mirror(false).addBox(-0.6F, -2.816F, -0.5F, 1.2F, 2.816F, 1F)
                        .texOffs(40, 83).mirror(false).addBox(-0.348F, -4.4F, -0.32F, 0.696F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(0.25F, -0.4F, 0.7F, -0.65F, 0F, 0.1F));
        p_plume.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(45, 83).mirror(false).addBox(-0.6F, -2.56F, -0.5F, 1.2F, 2.56F, 1F)
                        .texOffs(122, 88).mirror(false).addBox(-0.348F, -4F, -0.32F, 0.696F, 1.84F, 0.64F),
                PartPose.offsetAndRotation(-0.25F, -0.2F, 1.7F, -1F, 0F, -0.1F));
        p_plume.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(52, 83).mirror(false).addBox(-0.6F, -2.176F, -0.5F, 1.2F, 2.176F, 1F)
                        .texOffs(127, 88).mirror(false).addBox(-0.348F, -3.4F, -0.32F, 0.696F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(0.25F, 0F, 2.4F, -1.45F, 0F, 0.1F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(203, 46).mirror(false).addBox(-1.45F, -0.8F, -1.45F, 2.9F, 4F, 2.9F)
                        .texOffs(216, 46).mirror(false).addBox(-1.6F, 1.2F, -1.6F, 3.2F, 2.6F, 3.2F)
                        .texOffs(169, 70).mirror(false).addBox(-1.35F, 3.6F, -1.3F, 2.7F, 1.6F, 2.8F),
                PartPose.offsetAndRotation(5.5F, -11.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d9 = p_left_arm.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(120, 62).mirror(false).addBox(-1.75F, -1F, -1.9F, 3.5F, 1.8F, 3.4F)
                        .texOffs(132, 88).mirror(false).addBox(-0.5F, -0.7F, -2.3F, 1F, 1.2F, 0.6F)
                        .texOffs(233, 46).mirror(false).addBox(-1.45F, 0.9F, -1.45F, 2.9F, 3.6F, 2.9F)
                        .texOffs(182, 70).mirror(false).addBox(-1.65F, 0.8F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(199, 70).mirror(false).addBox(-1.65F, 4.05F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(59, 83).mirror(false).addBox(-0.464F, 1.3F, -1.95F, 0.928F, 2.8F, 0.7F)
                        .texOffs(137, 62).mirror(false).addBox(-1.75F, 4.2F, -1.75F, 3.5F, 1.4F, 3.5F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, -0.22F, 0F, 0F));
        p_d9.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(154, 62).mirror(false).addBox(0F, -1.4F, -1.3F, 0.5F, 2.6F, 2.8F),
                PartPose.offsetAndRotation(1.6F, -0.1F, 0F, 0.3F, 0F, 0.35F));
        PartDefinition p_d11 = p_d9.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(216, 70).mirror(false).addBox(-0.896F, 0F, -1.47F, 1.792F, 1.6F, 2.94F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0.22F, 0F, 0F));
        PartDefinition p_d12 = p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(193, 97).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.841F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, -1.103F, -0.12F, 0F, 0.193F));
        p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(198, 97).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.765F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.765F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d14 = p_d11.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(203, 97).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.977F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, -0.367F, -0.04F, 0F, 0.193F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(208, 97).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.888F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.888F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d16 = p_d11.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(213, 97).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.977F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, 0.367F, 0.04F, 0F, 0.193F));
        p_d16.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(218, 97).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.888F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.888F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d18 = p_d11.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(223, 97).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.841F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, 1.103F, 0.12F, 0F, 0.193F));
        p_d18.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(228, 97).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.765F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.765F, 0F, 0F, 0F, 0.35F));
        p_d11.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(137, 88).mirror(false).addBox(-0.331F, 0F, -0.331F, 0.661F, 1.178F, 0.661F),
                PartPose.offsetAndRotation(-0.28F, 0.56F, -1.27F, -0.55F, 0F, 0.15F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 54).mirror().addBox(-1.45F, -0.8F, -1.45F, 2.9F, 4F, 2.9F)
                        .texOffs(13, 54).mirror().addBox(-1.6F, 1.2F, -1.6F, 3.2F, 2.6F, 3.2F)
                        .texOffs(227, 70).mirror().addBox(-1.35F, 3.6F, -1.3F, 2.7F, 1.6F, 2.8F),
                PartPose.offsetAndRotation(-5.5F, -11.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.6F, -26F, -0.6F, 1.2F, 34F, 1.2F)
                        .texOffs(142, 88).mirror(false).addBox(-0.85F, -24.6F, -0.85F, 1.7F, 0.7F, 1.7F)
                        .texOffs(151, 88).mirror(false).addBox(-0.85F, -13.2F, -0.85F, 1.7F, 0.7F, 1.7F)
                        .texOffs(160, 88).mirror(false).addBox(-0.85F, -4F, -0.85F, 1.7F, 0.7F, 1.7F)
                        .texOffs(169, 88).mirror(false).addBox(-0.85F, 3.4F, -0.85F, 1.7F, 0.7F, 1.7F)
                        .texOffs(178, 88).mirror(false).addBox(-0.85F, 7.2F, -0.85F, 1.7F, 0.7F, 1.7F)
                        .texOffs(240, 70).mirror(false).addBox(-1.1F, -27.2F, -1.1F, 2.2F, 1.4F, 2.2F)
                        .texOffs(64, 83).mirror(false).addBox(-0.8F, -30F, -0.25F, 1.6F, 2.8F, 0.5F)
                        .texOffs(187, 88).mirror(false).addBox(-0.4F, -31.6F, -0.2F, 0.8F, 1.8F, 0.4F)
                        .texOffs(192, 88).mirror(false).addBox(-0.5F, 7.8F, -0.5F, 1F, 1.4F, 1F)
                        .texOffs(233, 97).mirror(false).addBox(-0.4F, -25.9F, -0.4F, 9.6F, 0.8F, 0.8F)
                        .texOffs(71, 83).mirror(false).addBox(9F, -26.2F, -0.7F, 1.2F, 1.4F, 1.4F),
                PartPose.offsetAndRotation(0F, 0.5F, 0F, 0F, 0F, 0F));
        p_weapon.addOrReplaceChild("banner", CubeListBuilder.create()
                        .texOffs(36, 0).mirror(false).addBox(0.1F, 0.3F, 0.04F, 1.75F, 12F, 0.36F)
                        .texOffs(0, 101).mirror(false).addBox(0.1F, 11.3F, -0.02F, 1.75F, 0.9F, 0.48F)
                        .texOffs(7, 101).mirror(false).addBox(0.3F, 12.1F, 0.12F, 0.4F, 1F, 0.2F)
                        .texOffs(197, 88).mirror(false).addBox(1.1F, 12.1F, 0.12F, 0.4F, 1.4F, 0.2F)
                        .texOffs(57, 0).mirror(false).addBox(1.75F, 0.3F, -0.4F, 1.75F, 10.6F, 0.36F)
                        .texOffs(12, 101).mirror(false).addBox(1.75F, 9.9F, -0.46F, 1.75F, 0.9F, 0.48F)
                        .texOffs(0, 77).mirror(false).addBox(1.75F, 3.9F, -0.52F, 1.75F, 3.6F, 0.6F)
                        .texOffs(19, 101).mirror(false).addBox(1.95F, 10.7F, -0.32F, 0.4F, 1F, 0.2F)
                        .texOffs(202, 88).mirror(false).addBox(2.75F, 10.7F, -0.32F, 0.4F, 1.4F, 0.2F)
                        .texOffs(43, 0).mirror(false).addBox(3.4F, 0.3F, 0.04F, 1.75F, 12F, 0.36F)
                        .texOffs(24, 101).mirror(false).addBox(3.4F, 11.3F, -0.02F, 1.75F, 0.9F, 0.48F)
                        .texOffs(30, 54).mirror(false).addBox(3.4F, 3F, -0.08F, 1.75F, 5.4F, 0.6F)
                        .texOffs(31, 101).mirror(false).addBox(3.6F, 12.1F, 0.12F, 0.4F, 1F, 0.2F)
                        .texOffs(207, 88).mirror(false).addBox(4.4F, 12.1F, 0.12F, 0.4F, 1.4F, 0.2F)
                        .texOffs(64, 0).mirror(false).addBox(5.05F, 0.3F, -0.4F, 1.75F, 10.6F, 0.36F)
                        .texOffs(36, 101).mirror(false).addBox(5.05F, 9.9F, -0.46F, 1.75F, 0.9F, 0.48F)
                        .texOffs(7, 77).mirror(false).addBox(5.05F, 3.9F, -0.52F, 1.75F, 3.6F, 0.6F)
                        .texOffs(43, 101).mirror(false).addBox(5.25F, 10.7F, -0.32F, 0.4F, 1F, 0.2F)
                        .texOffs(212, 88).mirror(false).addBox(6.05F, 10.7F, -0.32F, 0.4F, 1.4F, 0.2F)
                        .texOffs(50, 0).mirror(false).addBox(6.7F, 0.3F, 0.04F, 1.75F, 12F, 0.36F)
                        .texOffs(48, 101).mirror(false).addBox(6.7F, 11.3F, -0.02F, 1.75F, 0.9F, 0.48F)
                        .texOffs(55, 101).mirror(false).addBox(6.9F, 12.1F, 0.12F, 0.4F, 1F, 0.2F)
                        .texOffs(217, 88).mirror(false).addBox(7.7F, 12.1F, 0.12F, 0.4F, 1.4F, 0.2F)
                        .texOffs(80, 83).mirror(false).addBox(3.8F, 4.8F, -0.65F, 0.9F, 1.8F, 1.3F),
                PartPose.offsetAndRotation(0.7F, -25.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d21 = p_right_arm.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(163, 62).mirror().addBox(-1.75F, -1F, -1.9F, 3.5F, 1.8F, 3.4F)
                        .texOffs(222, 88).mirror().addBox(-0.5F, -0.7F, -2.3F, 1F, 1.2F, 0.6F)
                        .texOffs(37, 54).mirror().addBox(-1.45F, 0.9F, -1.45F, 2.9F, 3.6F, 2.9F)
                        .texOffs(14, 77).mirror().addBox(-1.65F, 0.8F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(31, 77).mirror().addBox(-1.65F, 4.05F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(87, 83).mirror().addBox(-0.464F, 1.3F, -1.95F, 0.928F, 2.8F, 0.7F)
                        .texOffs(180, 62).mirror().addBox(-1.75F, 4.2F, -1.75F, 3.5F, 1.4F, 3.5F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, -0.22F, 0F, 0F));
        p_d21.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(197, 62).mirror().addBox(-0.5F, -1.4F, -1.3F, 0.5F, 2.6F, 2.8F),
                PartPose.offsetAndRotation(-1.6F, -0.1F, 0F, 0.3F, 0F, -0.35F));
        PartDefinition p_d23 = p_d21.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(206, 62).mirror().addBox(-1.305F, 0F, -1.16F, 2.61F, 2.3F, 2.465F)
                        .texOffs(60, 101).mirror().addBox(-1.45F, 0.15F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(69, 101).mirror().addBox(-1.45F, 0.691F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(78, 101).mirror().addBox(-1.45F, 1.231F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(87, 101).mirror().addBox(-1.45F, 1.771F, -1.798F, 2.9F, 0.46F, 0.986F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0.22F, 0F, 0F));
        p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(227, 88).mirror().addBox(-0.377F, 0F, -1.218F, 0.754F, 0.69F, 1.798F),
                PartPose.offsetAndRotation(1.218F, 0.46F, -0.87F, 0.5F, 0F, 0F));
        p_body.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(219, 62).mirror(false).addBox(-2.1F, -2.6F, -0.6F, 4.2F, 4.6F, 1F),
                PartPose.offsetAndRotation(2.1F, -9.6F, -2.6F, 0.08F, -0.22F, 0F));
        p_body.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(50, 54).mirror(false).addBox(-2F, -2.6F, -0.4F, 4F, 5.2F, 0.9F),
                PartPose.offsetAndRotation(2.1F, -9.6F, 2.5F, -0.06F, 0.2F, 0F));
        p_body.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(232, 62).mirror().addBox(-2.1F, -2.6F, -0.6F, 4.2F, 4.6F, 1F),
                PartPose.offsetAndRotation(-2.1F, -9.6F, -2.6F, 0.08F, 0.22F, 0F));
        p_body.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(61, 54).mirror().addBox(-2F, -2.6F, -0.4F, 4F, 5.2F, 0.9F),
                PartPose.offsetAndRotation(-2.1F, -9.6F, 2.5F, -0.06F, -0.2F, 0F));
        PartDefinition p_d29 = p_body.addOrReplaceChild("d29", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.8F, -2.6F, 0F, 0F, 0F));
        p_d29.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(92, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(234, 88).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-3.075F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d29.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(101, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(243, 88).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.025F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d29.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(110, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(0, 93).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.025F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d29.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(119, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(9, 93).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(3.075F, 0F, 0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d34 = p_body.addOrReplaceChild("d34", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.8F, 2.6F, 0F, 3.142F, 0F));
        p_d34.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(128, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(18, 93).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-3.075F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d34.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(137, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(27, 93).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.025F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d34.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(146, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(36, 93).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.025F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d34.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(155, 83).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(45, 93).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(3.075F, 0F, 0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d39 = p_body.addOrReplaceChild("d39", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.1F, -0.8F, 0F, 0F, 1.571F, 0F));
        p_d39.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(164, 83).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(54, 93).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d39.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(171, 83).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(61, 93).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d39.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(178, 83).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(68, 93).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d43 = p_body.addOrReplaceChild("d43", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.1F, -0.8F, 0F, 0F, -1.571F, 0F));
        p_d43.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(185, 83).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(75, 93).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d43.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(192, 83).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(82, 93).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d43.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(199, 83).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(89, 93).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_body.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(206, 83).mirror(false).addBox(-1.8F, 0F, -0.4F, 3.6F, 2.2F, 0.7F)
                        .texOffs(96, 93).mirror(false).addBox(-1.6F, 2F, -0.6F, 3.2F, 1.9F, 0.7F)
                        .texOffs(96, 101).mirror(false).addBox(-1.7F, 3.6F, -0.65F, 3.4F, 0.45F, 0.8F)
                        .texOffs(107, 93).mirror(false).addBox(-0.9F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F)
                        .texOffs(112, 93).mirror(false).addBox(0.5F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F),
                PartPose.offsetAndRotation(2.3F, -0.7F, -3.1F, -0.1F, 0F, -0.05F));
        p_body.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(217, 83).mirror().addBox(-1.8F, 0F, -0.4F, 3.6F, 2.2F, 0.7F)
                        .texOffs(117, 93).mirror().addBox(-1.6F, 2F, -0.6F, 3.2F, 1.9F, 0.7F)
                        .texOffs(107, 101).mirror().addBox(-1.7F, 3.6F, -0.65F, 3.4F, 0.45F, 0.8F)
                        .texOffs(128, 93).mirror().addBox(-0.9F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F)
                        .texOffs(133, 93).mirror().addBox(0.5F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F),
                PartPose.offsetAndRotation(-2.3F, -0.7F, -3.1F, -0.1F, 0F, 0.05F));
        p_body.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(118, 101).mirror(false).addBox(-0.308F, -0.491F, -0.217F, 0.615F, 0.983F, 0.311F),
                PartPose.offsetAndRotation(1.913F, -7.475F, -2.6F, -0.091F, 0F, -0.182F));
        p_body.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(123, 101).mirror(false).addBox(-0.429F, -0.427F, -0.113F, 0.859F, 0.854F, 0.376F),
                PartPose.offsetAndRotation(2.829F, -9.479F, 2.4F, -0.155F, 0F, -0.311F));
        p_body.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(138, 93).mirror(false).addBox(-0.249F, -0.513F, -0.301F, 0.356F, 1.026F, 0.601F),
                PartPose.offsetAndRotation(-4.3F, -7.671F, 1.782F, -0.04F, 0F, -0.02F));
        p_body.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(128, 101).mirror(false).addBox(-0.097F, -0.405F, -0.392F, 0.323F, 0.809F, 0.785F),
                PartPose.offsetAndRotation(4.3F, -6.788F, 0.466F, 0.124F, 0F, 0.062F));
        p_body.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(143, 93).mirror(false).addBox(-0.258F, -0.509F, -0.165F, 0.516F, 1.019F, 0.236F),
                PartPose.offsetAndRotation(-0.306F, -8.825F, -2.6F, 0.137F, 0F, 0.274F));
        p_body.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(133, 101).mirror(false).addBox(-0.37F, -0.42F, -0.105F, 0.74F, 0.839F, 0.35F),
                PartPose.offsetAndRotation(2.092F, -11.346F, 2.4F, -0.01F, 0F, -0.019F));
        p_body.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(138, 101).mirror(false).addBox(-0.165F, -0.486F, -0.319F, 0.236F, 0.972F, 0.638F),
                PartPose.offsetAndRotation(-4.3F, -10.678F, 1.143F, -0.015F, 0F, -0.008F));
        PartDefinition p_left_pauldron = p_body.addOrReplaceChild("left_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.9F, -12.8F, 0F, 0F, 0F, 0.2F));
        p_left_pauldron.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(100, 37).mirror(false).addBox(-2.3F, -1.3F, -2.6F, 4.6F, 1.6F, 5.2F)
                        .texOffs(72, 54).mirror(false).addBox(-2.4F, 0.1F, -2.75F, 4.8F, 0.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_pauldron.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(95, 54).mirror(false).addBox(-2.15F, -1.3F, -2.45F, 4.4F, 1.6F, 4.9F)
                        .texOffs(116, 54).mirror(false).addBox(-2.25F, 0.1F, -2.6F, 4.6F, 0.4F, 5.2F),
                PartPose.offsetAndRotation(0.45F, 1.15F, 0F, 0F, 0F, 0.1F));
        p_left_pauldron.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(139, 54).mirror(false).addBox(-2F, -1.3F, -2.3F, 4.2F, 1.6F, 4.6F)
                        .texOffs(0, 70).mirror(false).addBox(-2.1F, 0.1F, -2.45F, 4.4F, 0.4F, 4.9F),
                PartPose.offsetAndRotation(0.9F, 2.3F, 0F, 0F, 0F, 0.2F));
        p_left_pauldron.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(123, 37).mirror(false).addBox(-0.4F, -2.2F, -2.2F, 0.8F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(-1.4F, -1.2F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_right_pauldron = p_body.addOrReplaceChild("right_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.9F, -12.8F, 0F, 0F, 0F, -0.2F));
        p_right_pauldron.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(136, 37).mirror().addBox(-2.3F, -1.3F, -2.6F, 4.6F, 1.6F, 5.2F)
                        .texOffs(160, 54).mirror().addBox(-2.4F, 0.1F, -2.75F, 4.8F, 0.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_pauldron.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(183, 54).mirror().addBox(-2.25F, -1.3F, -2.45F, 4.4F, 1.6F, 4.9F)
                        .texOffs(204, 54).mirror().addBox(-2.35F, 0.1F, -2.6F, 4.6F, 0.4F, 5.2F),
                PartPose.offsetAndRotation(-0.45F, 1.15F, 0F, 0F, 0F, -0.1F));
        p_right_pauldron.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(227, 54).mirror().addBox(-2.2F, -1.3F, -2.3F, 4.2F, 1.6F, 4.6F)
                        .texOffs(21, 70).mirror().addBox(-2.3F, 0.1F, -2.45F, 4.4F, 0.4F, 4.9F),
                PartPose.offsetAndRotation(-0.9F, 2.3F, 0F, 0F, 0F, -0.2F));
        p_right_pauldron.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(159, 37).mirror().addBox(-0.4F, -2.2F, -2.2F, 0.8F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(1.4F, -1.2F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_cape = p_body.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(228, 83).mirror(false).addBox(-4.55F, -0.75F, -1.15F, 1.5F, 1.5F, 1.5F)
                        .texOffs(237, 83).mirror(false).addBox(3.05F, -0.75F, -1.15F, 1.5F, 1.5F, 1.5F),
                PartPose.offsetAndRotation(0F, -12.5F, 2.6F, 0.08F, 0F, 0F));
        PartDefinition p_d64 = p_cape.addOrReplaceChild("d64", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d64.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(190, 0).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 8.579F, 0.45F)
                        .texOffs(48, 77).mirror(false).addBox(-0.812F, 8.334F, -0.293F, 1.624F, 3.922F, 0.585F)
                        .texOffs(148, 93).mirror(false).addBox(-0.63F, 12.156F, -0.18F, 0.448F, 1.739F, 0.36F)
                        .texOffs(153, 93).mirror(false).addBox(0.07F, 12.156F, -0.18F, 0.448F, 1.813F, 0.36F),
                PartPose.offsetAndRotation(-3.5F, 0F, -0.175F, 0.05F, 0F, 0.062F));
        p_d64.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(218, 0).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 7.953F, 0.45F)
                        .texOffs(55, 77).mirror(false).addBox(-0.812F, 7.726F, -0.293F, 1.624F, 3.636F, 0.585F)
                        .texOffs(158, 93).mirror(false).addBox(-0.63F, 11.261F, -0.18F, 0.448F, 1.736F, 0.36F)
                        .texOffs(163, 93).mirror(false).addBox(0.07F, 11.261F, -0.18F, 0.448F, 1.991F, 0.36F),
                PartPose.offsetAndRotation(-2.1F, 0F, 0.175F, 0.05F, 0F, 0.037F));
        p_d64.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(149, 0).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 9.743F, 0.45F)
                        .texOffs(42, 70).mirror(false).addBox(-0.812F, 9.465F, -0.293F, 1.624F, 4.454F, 0.585F)
                        .texOffs(168, 93).mirror(false).addBox(-0.63F, 13.819F, -0.18F, 0.448F, 1.352F, 0.36F)
                        .texOffs(246, 83).mirror(false).addBox(0.07F, 13.819F, -0.18F, 0.448F, 2.021F, 0.36F),
                PartPose.offsetAndRotation(-0.7F, 0F, -0.175F, 0.05F, 0F, 0.012F));
        p_d64.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(197, 0).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 8.528F, 0.45F)
                        .texOffs(62, 77).mirror(false).addBox(-0.812F, 8.284F, -0.293F, 1.624F, 3.899F, 0.585F)
                        .texOffs(173, 93).mirror(false).addBox(-0.63F, 12.083F, -0.18F, 0.448F, 1.961F, 0.36F)
                        .texOffs(143, 101).mirror(false).addBox(0.07F, 12.083F, -0.18F, 0.448F, 0.858F, 0.36F),
                PartPose.offsetAndRotation(0.7F, 0F, 0.175F, 0.05F, 0F, -0.012F));
        p_d64.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(204, 0).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 8.881F, 0.45F)
                        .texOffs(49, 70).mirror(false).addBox(-0.812F, 8.627F, -0.293F, 1.624F, 4.06F, 0.585F)
                        .texOffs(178, 93).mirror(false).addBox(-0.63F, 12.587F, -0.18F, 0.448F, 1.045F, 0.36F)
                        .texOffs(183, 93).mirror(false).addBox(0.07F, 12.587F, -0.18F, 0.448F, 1.461F, 0.36F),
                PartPose.offsetAndRotation(2.1F, 0F, -0.175F, 0.05F, 0F, -0.037F));
        p_d64.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(211, 0).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 8.675F, 0.45F)
                        .texOffs(69, 77).mirror(false).addBox(-0.812F, 8.427F, -0.293F, 1.624F, 3.966F, 0.585F)
                        .texOffs(148, 101).mirror(false).addBox(-0.63F, 12.293F, -0.18F, 0.448F, 0.718F, 0.36F)
                        .texOffs(188, 93).mirror(false).addBox(0.07F, 12.293F, -0.18F, 0.448F, 1.003F, 0.36F),
                PartPose.offsetAndRotation(3.5F, 0F, 0.175F, 0.05F, 0F, -0.062F));
        PartDefinition p_d71 = p_cape.addOrReplaceChild("d71", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.6F, 0.3F, 0F, 0F, 0F));
        p_d71.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(193, 93).mirror(false).addBox(-0.968F, 0F, -0.225F, 1.936F, 1.397F, 0.45F)
                        .texOffs(153, 101).mirror(false).addBox(-0.968F, 1.357F, -0.293F, 1.936F, 0.639F, 0.585F)
                        .texOffs(160, 101).mirror(false).addBox(-0.792F, 1.896F, -0.18F, 0.563F, 0.192F, 0.36F)
                        .texOffs(165, 101).mirror(false).addBox(0.088F, 1.896F, -0.18F, 0.563F, 0.14F, 0.36F),
                PartPose.offsetAndRotation(-3.52F, 0F, -0.175F, 0.15F, 0F, 0F));
        p_d71.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(200, 93).mirror(false).addBox(-0.968F, 0F, -0.225F, 1.936F, 1.273F, 0.45F)
                        .texOffs(170, 101).mirror(false).addBox(-0.968F, 1.237F, -0.293F, 1.936F, 0.582F, 0.585F)
                        .texOffs(177, 101).mirror(false).addBox(-0.792F, 1.719F, -0.18F, 0.563F, 0.111F, 0.36F)
                        .texOffs(182, 101).mirror(false).addBox(0.088F, 1.719F, -0.18F, 0.563F, 0.221F, 0.36F),
                PartPose.offsetAndRotation(-1.76F, 0F, 0.175F, 0.15F, 0F, 0F));
        p_d71.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(207, 93).mirror(false).addBox(-0.968F, 0F, -0.225F, 1.936F, 1.263F, 0.45F)
                        .texOffs(187, 101).mirror(false).addBox(-0.968F, 1.227F, -0.293F, 1.936F, 0.578F, 0.585F)
                        .texOffs(194, 101).mirror(false).addBox(-0.792F, 1.705F, -0.18F, 0.563F, 0.128F, 0.36F)
                        .texOffs(199, 101).mirror(false).addBox(0.088F, 1.705F, -0.18F, 0.563F, 0.232F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, -0.175F, 0.15F, 0F, 0F));
        p_d71.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(214, 93).mirror(false).addBox(-0.968F, 0F, -0.225F, 1.936F, 1.35F, 0.45F)
                        .texOffs(204, 101).mirror(false).addBox(-0.968F, 1.311F, -0.293F, 1.936F, 0.617F, 0.585F)
                        .texOffs(211, 101).mirror(false).addBox(-0.792F, 1.829F, -0.18F, 0.563F, 0.119F, 0.36F)
                        .texOffs(216, 101).mirror(false).addBox(0.088F, 1.829F, -0.18F, 0.563F, 0.193F, 0.36F),
                PartPose.offsetAndRotation(1.76F, 0F, 0.175F, 0.15F, 0F, 0F));
        p_d71.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(221, 93).mirror(false).addBox(-0.968F, 0F, -0.225F, 1.936F, 1.323F, 0.45F)
                        .texOffs(221, 101).mirror(false).addBox(-0.968F, 1.286F, -0.293F, 1.936F, 0.605F, 0.585F)
                        .texOffs(228, 101).mirror(false).addBox(-0.792F, 1.79F, -0.18F, 0.563F, 0.209F, 0.36F)
                        .texOffs(233, 101).mirror(false).addBox(0.088F, 1.79F, -0.18F, 0.563F, 0.27F, 0.36F),
                PartPose.offsetAndRotation(3.52F, 0F, -0.175F, 0.15F, 0F, 0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(156, 0).mirror(false).addBox(-1.7F, -0.6F, -1.7F, 3.4F, 6.4F, 3.4F)
                        .texOffs(172, 37).mirror(false).addBox(-1.95F, 1.2F, -2.1F, 3.9F, 3.9F, 3.4F)
                        .texOffs(76, 77).mirror(false).addBox(-2.05F, 1F, -2.2F, 4.1F, 0.5F, 3.6F)
                        .texOffs(95, 77).mirror(false).addBox(-0.4F, 1.6F, -2.5F, 0.8F, 3.2F, 0.6F)
                        .texOffs(56, 70).mirror(false).addBox(-1.9F, 5.2F, -2.4F, 3.8F, 1.9F, 3.8F)
                        .texOffs(228, 93).mirror(false).addBox(-0.6F, 5.5F, -2.8F, 1.2F, 1.3F, 0.6F)
                        .texOffs(189, 37).mirror(false).addBox(-1.7F, 7F, -1.75F, 3.4F, 4F, 3.5F)
                        .texOffs(100, 77).mirror(false).addBox(-1.9F, 6.9F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(117, 77).mirror(false).addBox(-1.9F, 10.55F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(134, 77).mirror(false).addBox(-0.544F, 7.4F, -2.25F, 1.088F, 3.2F, 0.7F),
                PartPose.offsetAndRotation(2.45F, 11F, 0F, 0F, 0F, 0F));
        p_left_leg.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(73, 70).mirror(false).addBox(0F, -1.2F, -1.2F, 0.5F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(1.8F, 6.1F, 0F, 0F, 0F, 0.3F));
        p_left_leg.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(0, 62).mirror(false).addBox(-1.7F, -2.2F, -1.5F, 3.4F, 2.2F, 3.4F)
                        .texOffs(0, 88).mirror(false).addBox(-1.75F, -1.7F, -2.3F, 3.5F, 1.7F, 1.1F)
                        .texOffs(13, 88).mirror(false).addBox(-1.63F, -1.45F, -3F, 3.26F, 1.45F, 1.1F)
                        .texOffs(26, 88).mirror(false).addBox(-1.51F, -1.2F, -3.7F, 3.02F, 1.2F, 1.1F)
                        .texOffs(235, 93).mirror(false).addBox(-1.39F, -0.95F, -4.4F, 2.78F, 0.95F, 1.1F)
                        .texOffs(238, 101).mirror(false).addBox(-0.4F, -0.7F, -5.2F, 0.8F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(173, 0).mirror().addBox(-1.7F, -0.6F, -1.7F, 3.4F, 6.4F, 3.4F)
                        .texOffs(206, 37).mirror().addBox(-1.95F, 1.2F, -2.1F, 3.9F, 3.9F, 3.4F)
                        .texOffs(141, 77).mirror().addBox(-2.05F, 1F, -2.2F, 4.1F, 0.5F, 3.6F)
                        .texOffs(160, 77).mirror().addBox(-0.4F, 1.6F, -2.5F, 0.8F, 3.2F, 0.6F)
                        .texOffs(82, 70).mirror().addBox(-1.9F, 5.2F, -2.4F, 3.8F, 1.9F, 3.8F)
                        .texOffs(246, 93).mirror().addBox(-0.6F, 5.5F, -2.8F, 1.2F, 1.3F, 0.6F)
                        .texOffs(223, 37).mirror().addBox(-1.7F, 7F, -1.75F, 3.4F, 4F, 3.5F)
                        .texOffs(165, 77).mirror().addBox(-1.9F, 6.9F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(182, 77).mirror().addBox(-1.9F, 10.55F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(199, 77).mirror().addBox(-0.544F, 7.4F, -2.25F, 1.088F, 3.2F, 0.7F),
                PartPose.offsetAndRotation(-2.45F, 11F, 0F, 0F, 0F, 0F));
        p_right_leg.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(99, 70).mirror().addBox(-0.5F, -1.2F, -1.2F, 0.5F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(-1.8F, 6.1F, 0F, 0F, 0F, -0.3F));
        p_right_leg.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(17, 62).mirror().addBox(-1.7F, -2.2F, -1.5F, 3.4F, 2.2F, 3.4F)
                        .texOffs(39, 88).mirror().addBox(-1.75F, -1.7F, -2.3F, 3.5F, 1.7F, 1.1F)
                        .texOffs(52, 88).mirror().addBox(-1.63F, -1.45F, -3F, 3.26F, 1.45F, 1.1F)
                        .texOffs(65, 88).mirror().addBox(-1.51F, -1.2F, -3.7F, 3.02F, 1.2F, 1.1F)
                        .texOffs(0, 97).mirror().addBox(-1.39F, -0.95F, -4.4F, 2.78F, 0.95F, 1.1F)
                        .texOffs(243, 101).mirror().addBox(-0.4F, -0.7F, -5.2F, 0.8F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "banner_sweep" -> Style.SWEEP;
            case "rally_cry" -> Style.RAISE;
            default -> null;
        };
    }

    @Override
    protected float armSwing(VowlessBanneretEntity e) {
        return e.beastState() == VowlessBanneretEntity.STATE_HOLDING ? 0.2F : 0.6F;
    }

    @Override
    protected boolean running(VowlessBanneretEntity e) {
        return e.beastState() == VowlessBanneretEntity.STATE_CHARGING;
    }

    @Override
    protected void poseState(VowlessBanneretEntity e, float age, float walk) {
        float frac = e.flameFraction();
        float flicker = 1F + Mth.sin(age * 0.9F) * 0.08F + Mth.sin(age * 1.7F) * 0.05F;
        flame.xScale = flame.zScale = 0.35F + 0.65F * frac;
        flame.yScale = (0.35F + 0.65F * frac) * flicker;
        plume.visible = frac > 0.5F;
        plume.yScale = flicker;
        switch (e.beastState()) {
            case VowlessBanneretEntity.STATE_SALUTE -> {
                rightArm.xRot = -2.3F; rightArm.yRot = 0.35F; rightArm.zRot = 0.45F;  // blade raised to the helm
                head.xRot += 0.12F;
                leftArm.xRot += 0.1F;
            }
            case VowlessBanneretEntity.STATE_HOLDING -> {
                rightArm.xRot += 0.25F;                                       // weapon lowered, waiting its turn
                if (weapon != null) weapon.xRot += 0.6F;
                head.xRot += 0.15F;
            }
            case VowlessBanneretEntity.STATE_CHARGING -> {
                rightArm.xRot = -1.45F; rightArm.yRot = 0.2F;                 // lance couched
                body.xRot += 0.1F;
                head.xRot -= 0.2F;
            }
            default -> { }
        }
        if (weapon != null) weapon.xRot -= 0.05F;
        if (banner != null) banner.yRot += Mth.sin(age * 0.2F) * 0.25F + walk * 0.2F;
        cape.xRot += walk * 0.25F + Mth.sin(age * 0.1F) * 0.03F;
    }
}
