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
import com.projectzero.mobs.vowless.VowlessSwornEntity;

/**
 * Vowless Sworn (built in {@code tools/mobs/round2.py}): empty plate with a cold flame in the helm (it shrinks as the
 * flame burns down), sword and kite shield held forward. Salutes before its first blow and lowers its sword while it
 * waits in the duel line. Attacks: {@code oath_cut} (a wide cut) and {@code shield_bash}.
 */
public class VowlessSwornModel extends Round2BipedModel<VowlessSwornEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("vowless_sworn"), "main");

    private final ModelPart flame, plume;

    public VowlessSwornModel(ModelPart root) {
        super(root);
        flame = head.getChild("flame");
        plume = head.getChild("plume");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.8F, -12.6F, -2.1F, 7.6F, 12.6F, 4.2F)
                        .texOffs(79, 0).mirror(false).addBox(-4.3F, -12.4F, -2.7F, 8.6F, 5F, 5.2F)
                        .texOffs(34, 28).mirror(false).addBox(-3.9F, -7.6F, -2.6F, 7.8F, 1.8F, 4.9F)
                        .texOffs(61, 28).mirror(false).addBox(-0.35F, -12.2F, -3.65F, 0.7F, 6F, 0.7F)
                        .texOffs(66, 28).mirror(false).addBox(-3.7F, -6F, -2.35F, 7.4F, 1.75F, 4.7F)
                        .texOffs(78, 45).mirror(false).addBox(-3.8F, -4.6F, -2.45F, 7.6F, 0.35F, 4.9F)
                        .texOffs(93, 28).mirror(false).addBox(-3.85F, -4.5F, -2.5F, 7.7F, 1.75F, 5F)
                        .texOffs(120, 28).mirror(false).addBox(-3.95F, -3.1F, -2.6F, 7.9F, 0.35F, 5.2F)
                        .texOffs(0, 19).mirror(false).addBox(-4F, -3F, -2.65F, 8F, 1.75F, 5.3F)
                        .texOffs(149, 28).mirror(false).addBox(-4.1F, -1.6F, -2.75F, 8.2F, 0.35F, 5.5F)
                        .texOffs(29, 19).mirror(false).addBox(-4.2F, -1.8F, -2.8F, 8.4F, 1.2F, 5.6F)
                        .texOffs(89, 71).mirror(false).addBox(-0.9F, -2F, -3.15F, 1.8F, 1.6F, 0.5F)
                        .texOffs(139, 76).mirror(false).addBox(-0.42F, -1.65F, -3.3F, 0.84F, 0.9F, 0.3F)
                        .texOffs(144, 76).mirror(false).addBox(-3.224F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(149, 76).mirror(false).addBox(-2.048F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(154, 76).mirror(false).addBox(1.816F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(159, 76).mirror(false).addBox(2.992F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(159, 53).mirror(false).addBox(1.772F, -1.2F, -3.9F, 2F, 2.2F, 1.3F)
                        .texOffs(96, 71).mirror(false).addBox(1.672F, -1.32F, -4.05F, 2.2F, 0.9F, 1.45F)
                        .texOffs(164, 76).mirror(false).addBox(2.572F, -0.5F, -4.2F, 0.4F, 0.45F, 0.3F)
                        .texOffs(168, 53).mirror(false).addBox(-4.546F, -1.2F, -3.9F, 1.7F, 2.2F, 1.3F)
                        .texOffs(107, 71).mirror(false).addBox(-4.646F, -1.32F, -4.05F, 1.9F, 0.9F, 1.45F)
                        .texOffs(169, 76).mirror(false).addBox(-3.896F, -0.5F, -4.2F, 0.4F, 0.45F, 0.3F)
                        .texOffs(180, 28).mirror(false).addBox(-3F, -14F, -2.4F, 6F, 1.05F, 4.8F)
                        .texOffs(105, 45).mirror(false).addBox(-3.1F, -13.3F, -2.5F, 6.2F, 0.35F, 5F)
                        .texOffs(60, 19).mirror(false).addBox(-3.5F, -13.2F, -2.9F, 7F, 1.05F, 5.8F)
                        .texOffs(203, 28).mirror(false).addBox(-3.6F, -12.5F, -3F, 7.2F, 0.35F, 6F)
                        .texOffs(174, 76).mirror(false).addBox(-3.925F, -11.825F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(179, 76).mirror(false).addBox(-3.925F, -10.025F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(184, 76).mirror(false).addBox(-3.925F, -8.225F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(189, 76).mirror(false).addBox(3.475F, -11.825F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(194, 76).mirror(false).addBox(3.475F, -10.025F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(199, 76).mirror(false).addBox(3.475F, -8.225F, -3.575F, 0.45F, 0.45F, 0.45F),
                PartPose.offsetAndRotation(0F, 11F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(110, 0).mirror(false).addBox(-2.5F, -6.4F, -2.2F, 5F, 6F, 4.8F)
                        .texOffs(87, 19).mirror(false).addBox(-3F, -7F, -2.4F, 6F, 1.6F, 5.4F)
                        .texOffs(130, 45).mirror(false).addBox(-2.5F, -7.7F, -1.9F, 5F, 0.9F, 4.4F)
                        .texOffs(112, 19).mirror(false).addBox(-3F, -5.6F, 1.6F, 6F, 5.4F, 1.4F)
                        .texOffs(177, 53).mirror(false).addBox(-3.2F, -0.9F, 0.6F, 6.4F, 1.2F, 2.8F)
                        .texOffs(131, 0).mirror(false).addBox(2.3F, -5.6F, -2.4F, 0.8F, 5.2F, 4.4F)
                        .texOffs(223, 60).mirror(false).addBox(2.9F, -4.6F, -1.4F, 0.5F, 1.2F, 1.2F)
                        .texOffs(204, 76).mirror(false).addBox(2.9F, -6.2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(209, 76).mirror(false).addBox(2.9F, -3.6F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(214, 76).mirror(false).addBox(2.9F, -2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(144, 0).mirror().addBox(-3.1F, -5.6F, -2.4F, 0.8F, 5.2F, 4.4F)
                        .texOffs(230, 60).mirror().addBox(-3.4F, -4.6F, -1.4F, 0.5F, 1.2F, 1.2F)
                        .texOffs(219, 76).mirror(false).addBox(-3.3F, -6.2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(224, 76).mirror(false).addBox(-3.3F, -3.6F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(229, 76).mirror(false).addBox(-3.3F, -2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(232, 28).mirror(false).addBox(-0.35F, -5.6F, -3.5F, 0.7F, 5.8F, 0.7F)
                        .texOffs(237, 60).mirror(false).addBox(-0.4F, -8.4F, -2.4F, 0.8F, 1.6F, 1.1F)
                        .texOffs(244, 60).mirror(false).addBox(-0.4F, -9.036F, -1.35F, 0.8F, 1.6F, 1.1F)
                        .texOffs(0, 66).mirror(false).addBox(-0.4F, -9.3F, -0.3F, 0.8F, 1.6F, 1.1F)
                        .texOffs(7, 66).mirror(false).addBox(-0.4F, -9.036F, 0.75F, 0.8F, 1.6F, 1.1F)
                        .texOffs(14, 66).mirror(false).addBox(-0.4F, -8.4F, 1.8F, 0.8F, 1.6F, 1.1F),
                PartPose.offsetAndRotation(0F, -13F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(198, 53).mirror(false).addBox(-1.6F, -1.6F, -0.5F, 3.2F, 3.9F, 0.9F)
                        .texOffs(234, 76).mirror(false).addBox(-0.9F, -0.5F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(241, 76).mirror(false).addBox(-0.9F, 0.3F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(248, 76).mirror(false).addBox(-0.9F, 1.1F, -0.62F, 1.7F, 0.35F, 0.3F),
                PartPose.offsetAndRotation(1.55F, -2.3F, -2.7F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(21, 66).mirror(false).addBox(-1.75F, -0.9F, -0.7F, 3.5F, 1.3F, 1.1F)
                        .texOffs(0, 80).mirror(false).addBox(-1.75F, 0.2F, -0.78F, 3.5F, 0.35F, 1F),
                PartPose.offsetAndRotation(1.55F, -5.3F, -2.7F, 0.1F, -0.3F, 0F));
        p_head.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(209, 53).mirror().addBox(-1.6F, -1.6F, -0.5F, 3.2F, 3.9F, 0.9F)
                        .texOffs(11, 80).mirror().addBox(-0.9F, -0.5F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(18, 80).mirror().addBox(-0.9F, 0.3F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(25, 80).mirror().addBox(-0.9F, 1.1F, -0.62F, 1.7F, 0.35F, 0.3F),
                PartPose.offsetAndRotation(-1.55F, -2.3F, -2.7F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(34, 66).mirror().addBox(-1.75F, -0.9F, -0.7F, 3.5F, 1.3F, 1.1F)
                        .texOffs(32, 80).mirror().addBox(-1.75F, 0.2F, -0.78F, 3.5F, 0.35F, 1F),
                PartPose.offsetAndRotation(-1.55F, -5.3F, -2.7F, 0.1F, 0.3F, 0F));
        p_head.addOrReplaceChild("flame", CubeListBuilder.create()
                        .texOffs(43, 80).mirror(false).addBox(-2.1F, -0.4F, -1.55F, 4.2F, 0.8F, 1F)
                        .texOffs(151, 45).mirror(false).addBox(-1.5F, -1.6F, -1.2F, 3F, 3F, 2.6F)
                        .texOffs(56, 80).mirror(false).addBox(0.65F, -0.55F, -1.75F, 0.9F, 1F, 0.5F)
                        .texOffs(61, 80).mirror().addBox(-1.55F, -0.55F, -1.75F, 0.9F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -4.3F, -1F, 0F, 0F, 0F));
        PartDefinition p_plume = p_head.addOrReplaceChild("plume", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -7.5F, 1F, 0F, 0F, 0F));
        p_plume.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(116, 71).mirror(false).addBox(-0.6F, -1.664F, -0.5F, 1.2F, 1.664F, 1F)
                        .texOffs(123, 71).mirror(false).addBox(-0.348F, -2.6F, -0.32F, 0.696F, 1.196F, 0.64F),
                PartPose.offsetAndRotation(0.25F, -0.8F, -1.6F, -0.1F, 0F, 0.1F));
        p_plume.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(47, 66).mirror(false).addBox(-0.6F, -2.432F, -0.5F, 1.2F, 2.432F, 1F)
                        .texOffs(128, 71).mirror(false).addBox(-0.348F, -3.8F, -0.32F, 0.696F, 1.748F, 0.64F),
                PartPose.offsetAndRotation(-0.25F, -0.6F, -0.5F, -0.35F, 0F, -0.1F));
        p_plume.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(54, 66).mirror(false).addBox(-0.6F, -2.816F, -0.5F, 1.2F, 2.816F, 1F)
                        .texOffs(61, 66).mirror(false).addBox(-0.348F, -4.4F, -0.32F, 0.696F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(0.25F, -0.4F, 0.7F, -0.65F, 0F, 0.1F));
        p_plume.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(66, 66).mirror(false).addBox(-0.6F, -2.56F, -0.5F, 1.2F, 2.56F, 1F)
                        .texOffs(133, 71).mirror(false).addBox(-0.348F, -4F, -0.32F, 0.696F, 1.84F, 0.64F),
                PartPose.offsetAndRotation(-0.25F, -0.2F, 1.7F, -1F, 0F, -0.1F));
        p_plume.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(73, 66).mirror(false).addBox(-0.6F, -2.176F, -0.5F, 1.2F, 2.176F, 1F)
                        .texOffs(138, 71).mirror(false).addBox(-0.348F, -3.4F, -0.32F, 0.696F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(0.25F, 0F, 2.4F, -1.45F, 0F, 0.1F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(237, 28).mirror(false).addBox(-1.45F, -0.8F, -1.45F, 2.9F, 4F, 2.9F)
                        .texOffs(0, 37).mirror(false).addBox(-1.6F, 1.2F, -1.6F, 3.2F, 2.6F, 3.2F)
                        .texOffs(220, 53).mirror(false).addBox(-1.35F, 3.6F, -1.3F, 2.7F, 1.6F, 2.8F),
                PartPose.offsetAndRotation(5.5F, -11.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d9 = p_left_arm.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(164, 45).mirror(false).addBox(-1.75F, -1F, -1.9F, 3.5F, 1.8F, 3.4F)
                        .texOffs(143, 71).mirror(false).addBox(-0.5F, -0.7F, -2.3F, 1F, 1.2F, 0.6F)
                        .texOffs(17, 37).mirror(false).addBox(-1.45F, 0.9F, -1.45F, 2.9F, 3.6F, 2.9F)
                        .texOffs(233, 53).mirror(false).addBox(-1.65F, 0.8F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(0, 60).mirror(false).addBox(-1.65F, 4.05F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(80, 66).mirror(false).addBox(-0.464F, 1.3F, -1.95F, 0.928F, 2.8F, 0.7F)
                        .texOffs(181, 45).mirror(false).addBox(-1.75F, 4.2F, -1.75F, 3.5F, 1.4F, 3.5F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, -0.22F, 0F, 0F));
        p_d9.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(198, 45).mirror(false).addBox(0F, -1.4F, -1.3F, 0.5F, 2.6F, 2.8F),
                PartPose.offsetAndRotation(1.6F, -0.1F, 0F, 0.3F, 0F, 0.35F));
        PartDefinition p_d11 = p_d9.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(17, 60).mirror(false).addBox(-0.896F, 0F, -1.47F, 1.792F, 1.6F, 2.94F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0.22F, 0F, 0F));
        PartDefinition p_d12 = p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(66, 80).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.841F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, -1.103F, -0.12F, 0F, 0.193F));
        p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(71, 80).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.765F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.765F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d14 = p_d11.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(76, 80).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.977F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, -0.367F, -0.04F, 0F, 0.193F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(81, 80).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.888F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.888F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d16 = p_d11.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(86, 80).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.977F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, 0.367F, 0.04F, 0F, 0.193F));
        p_d16.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(91, 80).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.888F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.888F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d18 = p_d11.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(96, 80).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.841F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, 1.103F, 0.12F, 0F, 0.193F));
        p_d18.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(101, 80).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.765F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.765F, 0F, 0F, 0F, 0.35F));
        p_d11.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(148, 71).mirror(false).addBox(-0.331F, 0F, -0.331F, 0.661F, 1.178F, 0.661F),
                PartPose.offsetAndRotation(-0.28F, 0.56F, -1.27F, -0.55F, 0F, 0.15F));
        p_left_arm.addOrReplaceChild("shield", CubeListBuilder.create()
                        .texOffs(27, 0).mirror(false).addBox(-0.1F, -5.4F, -4.4F, 0.8F, 6.6F, 8.8F)
                        .texOffs(48, 0).mirror(false).addBox(0.5F, -5F, -4F, 0.7F, 6.6F, 8F)
                        .texOffs(157, 0).mirror(false).addBox(-0.1F, 1F, -3.8F, 0.8F, 2.2F, 7.6F)
                        .texOffs(210, 0).mirror(false).addBox(0.5F, 1F, -3.4F, 0.7F, 2.2F, 6.8F)
                        .texOffs(129, 19).mirror(false).addBox(-0.1F, 3F, -2.9F, 0.8F, 2F, 5.8F)
                        .texOffs(30, 37).mirror(false).addBox(0.5F, 3F, -2.5F, 0.7F, 2F, 5F)
                        .texOffs(207, 45).mirror(false).addBox(-0.1F, 4.8F, -1.9F, 0.8F, 1.8F, 3.8F)
                        .texOffs(28, 60).mirror(false).addBox(0.5F, 4.8F, -1.5F, 0.7F, 1.8F, 3F)
                        .texOffs(37, 60).mirror(false).addBox(-0.1F, 6.4F, -1.1F, 0.8F, 1.4F, 2.2F)
                        .texOffs(85, 66).mirror(false).addBox(0.5F, 6.4F, -0.7F, 0.7F, 1.4F, 1.4F)
                        .texOffs(67, 0).mirror(false).addBox(1F, -5.2F, -0.55F, 0.5F, 12.4F, 1.1F)
                        .texOffs(227, 0).mirror(false).addBox(1F, -2.4F, -4F, 0.5F, 1.1F, 8F)
                        .texOffs(218, 45).mirror(false).addBox(1F, -3.2F, -1.3F, 1.1F, 2.7F, 2.6F)
                        .texOffs(92, 66).mirror(false).addBox(1.9F, -2.5F, -0.6F, 0.6F, 1.3F, 1.2F)
                        .texOffs(106, 80).mirror(false).addBox(0.9F, -5F, -3.7F, 0.6F, 0.6F, 0.6F)
                        .texOffs(111, 80).mirror(false).addBox(0.9F, -5F, 3.1F, 0.6F, 0.6F, 0.6F)
                        .texOffs(116, 80).mirror(false).addBox(0.9F, -0.5F, -3.7F, 0.6F, 0.6F, 0.6F)
                        .texOffs(121, 80).mirror(false).addBox(0.9F, -0.5F, 3.1F, 0.6F, 0.6F, 0.6F)
                        .texOffs(126, 80).mirror(false).addBox(0.9F, 1.9F, -2.9F, 0.6F, 0.6F, 0.6F)
                        .texOffs(131, 80).mirror(false).addBox(0.9F, 1.9F, 2.3F, 0.6F, 0.6F, 0.6F)
                        .texOffs(153, 71).mirror(false).addBox(-0.6F, -2.4F, -2.4F, 0.6F, 1.2F, 1F)
                        .texOffs(158, 71).mirror(false).addBox(-0.6F, -2.4F, 1.6F, 0.6F, 1.2F, 1F),
                PartPose.offsetAndRotation(2F, 5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(43, 37).mirror().addBox(-1.45F, -0.8F, -1.45F, 2.9F, 4F, 2.9F)
                        .texOffs(56, 37).mirror().addBox(-1.6F, 1.2F, -1.6F, 3.2F, 2.6F, 3.2F)
                        .texOffs(46, 60).mirror().addBox(-1.35F, 3.6F, -1.3F, 2.7F, 1.6F, 2.8F),
                PartPose.offsetAndRotation(-5.5F, -11.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(163, 71).mirror(false).addBox(-2.2F, -0.9F, -0.55F, 4.4F, 0.8F, 1.1F)
                        .texOffs(99, 66).mirror(false).addBox(-0.45F, -0.2F, -0.45F, 0.9F, 3F, 0.9F)
                        .texOffs(136, 80).mirror(false).addBox(-0.5F, 0.3F, -0.5F, 1F, 0.25F, 1F)
                        .texOffs(141, 80).mirror(false).addBox(-0.5F, 1.2F, -0.5F, 1F, 0.25F, 1F)
                        .texOffs(146, 80).mirror(false).addBox(-0.5F, 2.1F, -0.5F, 1F, 0.25F, 1F)
                        .texOffs(104, 66).mirror(false).addBox(-0.75F, 2.7F, -0.75F, 1.5F, 1.2F, 1.5F)
                        .texOffs(246, 0).mirror(false).addBox(-0.95F, -9F, -0.3F, 1.9F, 8.4F, 0.6F)
                        .texOffs(229, 45).mirror(false).addBox(-0.75F, -13.4F, -0.25F, 1.5F, 4.6F, 0.5F)
                        .texOffs(113, 66).mirror(false).addBox(-0.4F, -15.4F, -0.2F, 0.8F, 2.2F, 0.4F)
                        .texOffs(74, 0).mirror(false).addBox(-0.25F, -11F, -0.4F, 0.5F, 10.2F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.5F, -0.5F, 1.571F, 0F, 0F));
        p_weapon.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(151, 80).mirror(false).addBox(-0.2F, -0.45F, -0.45F, 1.3F, 0.8F, 0.9F),
                PartPose.offsetAndRotation(2.1F, -0.5F, 0F, 0F, 0F, 0.45F));
        p_weapon.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(158, 80).mirror().addBox(-1.1F, -0.45F, -0.45F, 1.3F, 0.8F, 0.9F),
                PartPose.offsetAndRotation(-2.1F, -0.5F, 0F, 0F, 0F, -0.45F));
        PartDefinition p_d23 = p_right_arm.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(236, 45).mirror().addBox(-1.75F, -1F, -1.9F, 3.5F, 1.8F, 3.4F)
                        .texOffs(178, 71).mirror().addBox(-0.5F, -0.7F, -2.3F, 1F, 1.2F, 0.6F)
                        .texOffs(73, 37).mirror().addBox(-1.45F, 0.9F, -1.45F, 2.9F, 3.6F, 2.9F)
                        .texOffs(59, 60).mirror().addBox(-1.65F, 0.8F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(76, 60).mirror().addBox(-1.65F, 4.05F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(118, 66).mirror().addBox(-0.464F, 1.3F, -1.95F, 0.928F, 2.8F, 0.7F)
                        .texOffs(0, 53).mirror().addBox(-1.75F, 4.2F, -1.75F, 3.5F, 1.4F, 3.5F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, -0.22F, 0F, 0F));
        p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(17, 53).mirror().addBox(-0.5F, -1.4F, -1.3F, 0.5F, 2.6F, 2.8F),
                PartPose.offsetAndRotation(-1.6F, -0.1F, 0F, 0.3F, 0F, -0.35F));
        PartDefinition p_d25 = p_d23.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(26, 53).mirror().addBox(-1.305F, 0F, -1.16F, 2.61F, 2.3F, 2.465F)
                        .texOffs(165, 80).mirror().addBox(-1.45F, 0.15F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(174, 80).mirror().addBox(-1.45F, 0.691F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(183, 80).mirror().addBox(-1.45F, 1.231F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(192, 80).mirror().addBox(-1.45F, 1.771F, -1.798F, 2.9F, 0.46F, 0.986F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0.22F, 0F, 0F));
        p_d25.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(183, 71).mirror().addBox(-0.377F, 0F, -1.218F, 0.754F, 0.69F, 1.798F),
                PartPose.offsetAndRotation(1.218F, 0.46F, -0.87F, 0.5F, 0F, 0F));
        p_body.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(39, 53).mirror(false).addBox(-2.1F, -2.6F, -0.6F, 4.2F, 4.6F, 1F),
                PartPose.offsetAndRotation(2.1F, -9.6F, -2.6F, 0.08F, -0.22F, 0F));
        p_body.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(86, 37).mirror(false).addBox(-2F, -2.6F, -0.4F, 4F, 5.2F, 0.9F),
                PartPose.offsetAndRotation(2.1F, -9.6F, 2.5F, -0.06F, 0.2F, 0F));
        p_body.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(52, 53).mirror().addBox(-2.1F, -2.6F, -0.6F, 4.2F, 4.6F, 1F),
                PartPose.offsetAndRotation(-2.1F, -9.6F, -2.6F, 0.08F, 0.22F, 0F));
        p_body.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(97, 37).mirror().addBox(-2F, -2.6F, -0.4F, 4F, 5.2F, 0.9F),
                PartPose.offsetAndRotation(-2.1F, -9.6F, 2.5F, -0.06F, -0.2F, 0F));
        PartDefinition p_d31 = p_body.addOrReplaceChild("d31", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.8F, -2.6F, 0F, 0F, 0F));
        p_d31.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(123, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(190, 71).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-3.075F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d31.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(132, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(199, 71).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.025F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d31.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(141, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(208, 71).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.025F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d31.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(150, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(217, 71).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(3.075F, 0F, 0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d36 = p_body.addOrReplaceChild("d36", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.8F, 2.6F, 0F, 3.142F, 0F));
        p_d36.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(159, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(226, 71).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-3.075F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d36.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(168, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(235, 71).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.025F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d36.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(177, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(244, 71).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.025F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d36.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(186, 66).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(0, 76).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(3.075F, 0F, 0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d41 = p_body.addOrReplaceChild("d41", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.1F, -0.8F, 0F, 0F, 1.571F, 0F));
        p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(195, 66).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(9, 76).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d41.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(202, 66).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(16, 76).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d41.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(209, 66).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(23, 76).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d45 = p_body.addOrReplaceChild("d45", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.1F, -0.8F, 0F, 0F, -1.571F, 0F));
        p_d45.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(216, 66).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(30, 76).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d45.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(223, 66).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(37, 76).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d45.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(230, 66).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(44, 76).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_body.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(237, 66).mirror(false).addBox(-1.8F, 0F, -0.4F, 3.6F, 2.2F, 0.7F)
                        .texOffs(51, 76).mirror(false).addBox(-1.6F, 2F, -0.6F, 3.2F, 1.9F, 0.7F)
                        .texOffs(201, 80).mirror(false).addBox(-1.7F, 3.6F, -0.65F, 3.4F, 0.45F, 0.8F)
                        .texOffs(62, 76).mirror(false).addBox(-0.9F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F)
                        .texOffs(67, 76).mirror(false).addBox(0.5F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F),
                PartPose.offsetAndRotation(2.3F, -0.7F, -3.1F, -0.1F, 0F, -0.05F));
        p_body.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(0, 71).mirror().addBox(-1.8F, 0F, -0.4F, 3.6F, 2.2F, 0.7F)
                        .texOffs(72, 76).mirror().addBox(-1.6F, 2F, -0.6F, 3.2F, 1.9F, 0.7F)
                        .texOffs(212, 80).mirror().addBox(-1.7F, 3.6F, -0.65F, 3.4F, 0.45F, 0.8F)
                        .texOffs(83, 76).mirror().addBox(-0.9F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F)
                        .texOffs(88, 76).mirror().addBox(0.5F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F),
                PartPose.offsetAndRotation(-2.3F, -0.7F, -3.1F, -0.1F, 0F, 0.05F));
        p_body.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(223, 80).mirror(false).addBox(-0.308F, -0.491F, -0.217F, 0.615F, 0.983F, 0.311F),
                PartPose.offsetAndRotation(1.913F, -7.475F, -2.6F, -0.091F, 0F, -0.182F));
        p_body.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(228, 80).mirror(false).addBox(-0.429F, -0.427F, -0.113F, 0.859F, 0.854F, 0.376F),
                PartPose.offsetAndRotation(2.829F, -9.479F, 2.4F, -0.155F, 0F, -0.311F));
        p_body.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(93, 76).mirror(false).addBox(-0.249F, -0.513F, -0.301F, 0.356F, 1.026F, 0.601F),
                PartPose.offsetAndRotation(-4.3F, -7.671F, 1.782F, -0.04F, 0F, -0.02F));
        p_body.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(233, 80).mirror(false).addBox(-0.097F, -0.405F, -0.392F, 0.323F, 0.809F, 0.785F),
                PartPose.offsetAndRotation(4.3F, -6.788F, 0.466F, 0.124F, 0F, 0.062F));
        p_body.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(98, 76).mirror(false).addBox(-0.258F, -0.509F, -0.165F, 0.516F, 1.019F, 0.236F),
                PartPose.offsetAndRotation(-0.306F, -8.825F, -2.6F, 0.137F, 0F, 0.274F));
        p_body.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(238, 80).mirror(false).addBox(-0.37F, -0.42F, -0.105F, 0.74F, 0.839F, 0.35F),
                PartPose.offsetAndRotation(2.092F, -11.346F, 2.4F, -0.01F, 0F, -0.019F));
        p_body.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(243, 80).mirror(false).addBox(-0.165F, -0.486F, -0.319F, 0.236F, 0.972F, 0.638F),
                PartPose.offsetAndRotation(-4.3F, -10.678F, 1.143F, -0.015F, 0F, -0.008F));
        PartDefinition p_left_pauldron = p_body.addOrReplaceChild("left_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.9F, -12.8F, 0F, 0F, 0F, 0.2F));
        p_left_pauldron.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(144, 19).mirror(false).addBox(-2.3F, -1.3F, -2.6F, 4.6F, 1.6F, 5.2F)
                        .texOffs(108, 37).mirror(false).addBox(-2.4F, 0.1F, -2.75F, 4.8F, 0.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_pauldron.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(131, 37).mirror(false).addBox(-2.15F, -1.3F, -2.45F, 4.4F, 1.6F, 4.9F)
                        .texOffs(152, 37).mirror(false).addBox(-2.25F, 0.1F, -2.6F, 4.6F, 0.4F, 5.2F),
                PartPose.offsetAndRotation(0.45F, 1.15F, 0F, 0F, 0F, 0.1F));
        p_left_pauldron.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(175, 37).mirror(false).addBox(-2F, -1.3F, -2.3F, 4.2F, 1.6F, 4.6F)
                        .texOffs(65, 53).mirror(false).addBox(-2.1F, 0.1F, -2.45F, 4.4F, 0.4F, 4.9F),
                PartPose.offsetAndRotation(0.9F, 2.3F, 0F, 0F, 0F, 0.2F));
        p_left_pauldron.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(167, 19).mirror(false).addBox(-0.4F, -2.2F, -2.2F, 0.8F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(-1.4F, -1.2F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_right_pauldron = p_body.addOrReplaceChild("right_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.9F, -12.8F, 0F, 0F, 0F, -0.2F));
        p_right_pauldron.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(180, 19).mirror().addBox(-2.3F, -1.3F, -2.6F, 4.6F, 1.6F, 5.2F)
                        .texOffs(196, 37).mirror().addBox(-2.4F, 0.1F, -2.75F, 4.8F, 0.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_pauldron.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(219, 37).mirror().addBox(-2.25F, -1.3F, -2.45F, 4.4F, 1.6F, 4.9F)
                        .texOffs(0, 45).mirror().addBox(-2.35F, 0.1F, -2.6F, 4.6F, 0.4F, 5.2F),
                PartPose.offsetAndRotation(-0.45F, 1.15F, 0F, 0F, 0F, -0.1F));
        p_right_pauldron.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(23, 45).mirror().addBox(-2.2F, -1.3F, -2.3F, 4.2F, 1.6F, 4.6F)
                        .texOffs(86, 53).mirror().addBox(-2.3F, 0.1F, -2.45F, 4.4F, 0.4F, 4.9F),
                PartPose.offsetAndRotation(-0.9F, 2.3F, 0F, 0F, 0F, -0.2F));
        p_right_pauldron.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(203, 19).mirror().addBox(-0.4F, -2.2F, -2.2F, 0.8F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(1.4F, -1.2F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(176, 0).mirror(false).addBox(-1.7F, -0.6F, -1.7F, 3.4F, 6.4F, 3.4F)
                        .texOffs(216, 19).mirror(false).addBox(-1.95F, 1.2F, -2.1F, 3.9F, 3.9F, 3.4F)
                        .texOffs(93, 60).mirror(false).addBox(-2.05F, 1F, -2.2F, 4.1F, 0.5F, 3.6F)
                        .texOffs(112, 60).mirror(false).addBox(-0.4F, 1.6F, -2.5F, 0.8F, 3.2F, 0.6F)
                        .texOffs(107, 53).mirror(false).addBox(-1.9F, 5.2F, -2.4F, 3.8F, 1.9F, 3.8F)
                        .texOffs(103, 76).mirror(false).addBox(-0.6F, 5.5F, -2.8F, 1.2F, 1.3F, 0.6F)
                        .texOffs(233, 19).mirror(false).addBox(-1.7F, 7F, -1.75F, 3.4F, 4F, 3.5F)
                        .texOffs(117, 60).mirror(false).addBox(-1.9F, 6.9F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(134, 60).mirror(false).addBox(-1.9F, 10.55F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(151, 60).mirror(false).addBox(-0.544F, 7.4F, -2.25F, 1.088F, 3.2F, 0.7F),
                PartPose.offsetAndRotation(2.45F, 11F, 0F, 0F, 0F, 0F));
        p_left_leg.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(124, 53).mirror(false).addBox(0F, -1.2F, -1.2F, 0.5F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(1.8F, 6.1F, 0F, 0F, 0F, 0.3F));
        p_left_leg.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(44, 45).mirror(false).addBox(-1.7F, -2.2F, -1.5F, 3.4F, 2.2F, 3.4F)
                        .texOffs(11, 71).mirror(false).addBox(-1.75F, -1.7F, -2.3F, 3.5F, 1.7F, 1.1F)
                        .texOffs(24, 71).mirror(false).addBox(-1.63F, -1.45F, -3F, 3.26F, 1.45F, 1.1F)
                        .texOffs(37, 71).mirror(false).addBox(-1.51F, -1.2F, -3.7F, 3.02F, 1.2F, 1.1F)
                        .texOffs(110, 76).mirror(false).addBox(-1.39F, -0.95F, -4.4F, 2.78F, 0.95F, 1.1F)
                        .texOffs(248, 80).mirror(false).addBox(-0.4F, -0.7F, -5.2F, 0.8F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(193, 0).mirror().addBox(-1.7F, -0.6F, -1.7F, 3.4F, 6.4F, 3.4F)
                        .texOffs(0, 28).mirror().addBox(-1.95F, 1.2F, -2.1F, 3.9F, 3.9F, 3.4F)
                        .texOffs(158, 60).mirror().addBox(-2.05F, 1F, -2.2F, 4.1F, 0.5F, 3.6F)
                        .texOffs(177, 60).mirror().addBox(-0.4F, 1.6F, -2.5F, 0.8F, 3.2F, 0.6F)
                        .texOffs(133, 53).mirror().addBox(-1.9F, 5.2F, -2.4F, 3.8F, 1.9F, 3.8F)
                        .texOffs(121, 76).mirror().addBox(-0.6F, 5.5F, -2.8F, 1.2F, 1.3F, 0.6F)
                        .texOffs(17, 28).mirror().addBox(-1.7F, 7F, -1.75F, 3.4F, 4F, 3.5F)
                        .texOffs(182, 60).mirror().addBox(-1.9F, 6.9F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(199, 60).mirror().addBox(-1.9F, 10.55F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(216, 60).mirror().addBox(-0.544F, 7.4F, -2.25F, 1.088F, 3.2F, 0.7F),
                PartPose.offsetAndRotation(-2.45F, 11F, 0F, 0F, 0F, 0F));
        p_right_leg.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(150, 53).mirror().addBox(-0.5F, -1.2F, -1.2F, 0.5F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(-1.8F, 6.1F, 0F, 0F, 0F, -0.3F));
        p_right_leg.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(61, 45).mirror().addBox(-1.7F, -2.2F, -1.5F, 3.4F, 2.2F, 3.4F)
                        .texOffs(50, 71).mirror().addBox(-1.75F, -1.7F, -2.3F, 3.5F, 1.7F, 1.1F)
                        .texOffs(63, 71).mirror().addBox(-1.63F, -1.45F, -3F, 3.26F, 1.45F, 1.1F)
                        .texOffs(76, 71).mirror().addBox(-1.51F, -1.2F, -3.7F, 3.02F, 1.2F, 1.1F)
                        .texOffs(128, 76).mirror().addBox(-1.39F, -0.95F, -4.4F, 2.78F, 0.95F, 1.1F)
                        .texOffs(0, 83).mirror().addBox(-0.4F, -0.7F, -5.2F, 0.8F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "oath_cut" -> Style.SWEEP;
            case "shield_bash" -> Style.BASH;
            default -> null;
        };
    }

    @Override
    protected float armSwing(VowlessSwornEntity e) {
        return e.beastState() == VowlessSwornEntity.STATE_HOLDING ? 0.2F : 0.6F;
    }

    @Override
    protected boolean running(VowlessSwornEntity e) {
        return e.beastState() == VowlessSwornEntity.STATE_CHARGING;
    }

    @Override
    protected void poseState(VowlessSwornEntity e, float age, float walk) {
        float frac = e.flameFraction();
        float flicker = 1F + Mth.sin(age * 0.9F) * 0.08F + Mth.sin(age * 1.7F) * 0.05F;
        flame.xScale = flame.zScale = 0.35F + 0.65F * frac;
        flame.yScale = (0.35F + 0.65F * frac) * flicker;
        plume.visible = frac > 0.5F;
        plume.yScale = flicker;
        switch (e.beastState()) {
            case VowlessSwornEntity.STATE_SALUTE -> {
                rightArm.xRot = -2.3F; rightArm.yRot = 0.35F; rightArm.zRot = 0.45F;  // blade raised to the helm
                head.xRot += 0.12F;
                leftArm.xRot += 0.1F;
            }
            case VowlessSwornEntity.STATE_HOLDING -> {
                rightArm.xRot += 0.25F;                                       // weapon lowered, waiting its turn
                if (weapon != null) weapon.xRot += 0.6F;
                head.xRot += 0.15F;
            }
            case VowlessSwornEntity.STATE_CHARGING -> {
                rightArm.xRot = -1.45F; rightArm.yRot = 0.2F;                 // lance couched
                body.xRot += 0.1F;
                head.xRot -= 0.2F;
            }
            default -> { }
        }
        leftArm.xRot -= 0.55F; leftArm.yRot -= 0.25F;                       // shield up
    }
}
