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
import com.projectzero.mobs.vowless.VowlessLancerEntity;

/**
 * Vowless Lancer (built in {@code tools/mobs/round2.py}): plate, cold flame and a long lance with a red pennon that
 * streams while it runs. Attacks: {@code lance_charge} (leans in, then a straight run with the lance couched) and
 * {@code lance_thrust}.
 */
public class VowlessLancerModel extends Round2BipedModel<VowlessLancerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("vowless_lancer"), "main");

    private final ModelPart flame, plume;
    private final @Nullable ModelPart pennon;

    public VowlessLancerModel(ModelPart root) {
        super(root);
        flame = head.getChild("flame");
        plume = head.getChild("plume");
        pennon = weapon != null ? opt(weapon, "pennon") : null;
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.8F, -12.6F, -2.1F, 7.6F, 12.6F, 4.2F)
                        .texOffs(45, 0).mirror(false).addBox(-4.3F, -12.4F, -2.7F, 8.6F, 5F, 5.2F)
                        .texOffs(216, 19).mirror(false).addBox(-3.9F, -7.6F, -2.6F, 7.8F, 1.8F, 4.9F)
                        .texOffs(243, 19).mirror(false).addBox(-0.35F, -12.2F, -3.65F, 0.7F, 6F, 0.7F)
                        .texOffs(0, 28).mirror(false).addBox(-3.7F, -6F, -2.35F, 7.4F, 1.75F, 4.7F)
                        .texOffs(0, 44).mirror(false).addBox(-3.8F, -4.6F, -2.45F, 7.6F, 0.35F, 4.9F)
                        .texOffs(27, 28).mirror(false).addBox(-3.85F, -4.5F, -2.5F, 7.7F, 1.75F, 5F)
                        .texOffs(54, 28).mirror(false).addBox(-3.95F, -3.1F, -2.6F, 7.9F, 0.35F, 5.2F)
                        .texOffs(178, 0).mirror(false).addBox(-4F, -3F, -2.65F, 8F, 1.75F, 5.3F)
                        .texOffs(83, 28).mirror(false).addBox(-4.1F, -1.6F, -2.75F, 8.2F, 0.35F, 5.5F)
                        .texOffs(207, 0).mirror(false).addBox(-4.2F, -1.8F, -2.8F, 8.4F, 1.2F, 5.6F)
                        .texOffs(78, 69).mirror(false).addBox(-0.9F, -2F, -3.15F, 1.8F, 1.6F, 0.5F)
                        .texOffs(186, 74).mirror(false).addBox(-0.42F, -1.65F, -3.3F, 0.84F, 0.9F, 0.3F)
                        .texOffs(191, 74).mirror(false).addBox(-3.224F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(196, 74).mirror(false).addBox(-2.048F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(201, 74).mirror(false).addBox(1.816F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(206, 74).mirror(false).addBox(2.992F, -1.38F, -2.95F, 0.4F, 0.4F, 0.3F)
                        .texOffs(114, 28).mirror(false).addBox(-3F, -14F, -2.4F, 6F, 1.05F, 4.8F)
                        .texOffs(27, 44).mirror(false).addBox(-3.1F, -13.3F, -2.5F, 6.2F, 0.35F, 5F)
                        .texOffs(0, 19).mirror(false).addBox(-3.5F, -13.2F, -2.9F, 7F, 1.05F, 5.8F)
                        .texOffs(137, 28).mirror(false).addBox(-3.6F, -12.5F, -3F, 7.2F, 0.35F, 6F)
                        .texOffs(211, 74).mirror(false).addBox(-3.925F, -11.825F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(216, 74).mirror(false).addBox(-3.925F, -10.025F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(221, 74).mirror(false).addBox(-3.925F, -8.225F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(226, 74).mirror(false).addBox(3.475F, -11.825F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(231, 74).mirror(false).addBox(3.475F, -10.025F, -3.575F, 0.45F, 0.45F, 0.45F)
                        .texOffs(236, 74).mirror(false).addBox(3.475F, -8.225F, -3.575F, 0.45F, 0.45F, 0.45F),
                PartPose.offsetAndRotation(0F, 11F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(76, 0).mirror(false).addBox(-2.5F, -6.4F, -2.2F, 5F, 6F, 4.8F)
                        .texOffs(27, 19).mirror(false).addBox(-3F, -7F, -2.4F, 6F, 1.6F, 5.4F)
                        .texOffs(52, 44).mirror(false).addBox(-2.5F, -7.7F, -1.9F, 5F, 0.9F, 4.4F)
                        .texOffs(52, 19).mirror(false).addBox(-3F, -5.6F, 1.6F, 6F, 5.4F, 1.4F)
                        .texOffs(94, 51).mirror(false).addBox(-3.2F, -0.9F, 0.6F, 6.4F, 1.2F, 2.8F)
                        .texOffs(97, 0).mirror(false).addBox(2.3F, -5.6F, -2.4F, 0.8F, 5.2F, 4.4F)
                        .texOffs(161, 58).mirror(false).addBox(2.9F, -4.6F, -1.4F, 0.5F, 1.2F, 1.2F)
                        .texOffs(241, 74).mirror(false).addBox(2.9F, -6.2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(246, 74).mirror(false).addBox(2.9F, -3.6F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(251, 74).mirror(false).addBox(2.9F, -2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(110, 0).mirror().addBox(-3.1F, -5.6F, -2.4F, 0.8F, 5.2F, 4.4F)
                        .texOffs(168, 58).mirror().addBox(-3.4F, -4.6F, -1.4F, 0.5F, 1.2F, 1.2F)
                        .texOffs(0, 78).mirror(false).addBox(-3.3F, -6.2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(5, 78).mirror(false).addBox(-3.3F, -3.6F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(10, 78).mirror(false).addBox(-3.3F, -2F, 0.6F, 0.4F, 0.4F, 0.4F)
                        .texOffs(166, 28).mirror(false).addBox(-0.35F, -5.6F, -3.5F, 0.7F, 5.8F, 0.7F)
                        .texOffs(175, 58).mirror(false).addBox(-0.4F, -8.4F, -2.4F, 0.8F, 1.6F, 1.1F)
                        .texOffs(182, 58).mirror(false).addBox(-0.4F, -9.036F, -1.35F, 0.8F, 1.6F, 1.1F)
                        .texOffs(189, 58).mirror(false).addBox(-0.4F, -9.3F, -0.3F, 0.8F, 1.6F, 1.1F)
                        .texOffs(196, 58).mirror(false).addBox(-0.4F, -9.036F, 0.75F, 0.8F, 1.6F, 1.1F)
                        .texOffs(203, 58).mirror(false).addBox(-0.4F, -8.4F, 1.8F, 0.8F, 1.6F, 1.1F),
                PartPose.offsetAndRotation(0F, -13F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(115, 51).mirror(false).addBox(-1.6F, -1.6F, -0.5F, 3.2F, 3.9F, 0.9F)
                        .texOffs(15, 78).mirror(false).addBox(-0.9F, -0.5F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(22, 78).mirror(false).addBox(-0.9F, 0.3F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(29, 78).mirror(false).addBox(-0.9F, 1.1F, -0.62F, 1.7F, 0.35F, 0.3F),
                PartPose.offsetAndRotation(1.55F, -2.3F, -2.7F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(210, 58).mirror(false).addBox(-1.75F, -0.9F, -0.7F, 3.5F, 1.3F, 1.1F)
                        .texOffs(36, 78).mirror(false).addBox(-1.75F, 0.2F, -0.78F, 3.5F, 0.35F, 1F),
                PartPose.offsetAndRotation(1.55F, -5.3F, -2.7F, 0.1F, -0.3F, 0F));
        p_head.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(126, 51).mirror().addBox(-1.6F, -1.6F, -0.5F, 3.2F, 3.9F, 0.9F)
                        .texOffs(47, 78).mirror().addBox(-0.9F, -0.5F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(54, 78).mirror().addBox(-0.9F, 0.3F, -0.62F, 1.7F, 0.35F, 0.3F)
                        .texOffs(61, 78).mirror().addBox(-0.9F, 1.1F, -0.62F, 1.7F, 0.35F, 0.3F),
                PartPose.offsetAndRotation(-1.55F, -2.3F, -2.7F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(223, 58).mirror().addBox(-1.75F, -0.9F, -0.7F, 3.5F, 1.3F, 1.1F)
                        .texOffs(68, 78).mirror().addBox(-1.75F, 0.2F, -0.78F, 3.5F, 0.35F, 1F),
                PartPose.offsetAndRotation(-1.55F, -5.3F, -2.7F, 0.1F, 0.3F, 0F));
        p_head.addOrReplaceChild("flame", CubeListBuilder.create()
                        .texOffs(79, 78).mirror(false).addBox(-2.1F, -0.4F, -1.55F, 4.2F, 0.8F, 1F)
                        .texOffs(73, 44).mirror(false).addBox(-1.5F, -1.6F, -1.2F, 3F, 3F, 2.6F)
                        .texOffs(92, 78).mirror(false).addBox(0.65F, -0.55F, -1.75F, 0.9F, 1F, 0.5F)
                        .texOffs(97, 78).mirror().addBox(-1.55F, -0.55F, -1.75F, 0.9F, 1F, 0.5F),
                PartPose.offsetAndRotation(0F, -4.3F, -1F, 0F, 0F, 0F));
        PartDefinition p_plume = p_head.addOrReplaceChild("plume", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -7.5F, 1F, 0F, 0F, 0F));
        p_plume.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(85, 69).mirror(false).addBox(-0.6F, -1.664F, -0.5F, 1.2F, 1.664F, 1F)
                        .texOffs(92, 69).mirror(false).addBox(-0.348F, -2.6F, -0.32F, 0.696F, 1.196F, 0.64F),
                PartPose.offsetAndRotation(0.25F, -0.8F, -1.6F, -0.1F, 0F, 0.1F));
        p_plume.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(236, 58).mirror(false).addBox(-0.6F, -2.432F, -0.5F, 1.2F, 2.432F, 1F)
                        .texOffs(97, 69).mirror(false).addBox(-0.348F, -3.8F, -0.32F, 0.696F, 1.748F, 0.64F),
                PartPose.offsetAndRotation(-0.25F, -0.6F, -0.5F, -0.35F, 0F, -0.1F));
        p_plume.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(243, 58).mirror(false).addBox(-0.6F, -2.816F, -0.5F, 1.2F, 2.816F, 1F)
                        .texOffs(250, 58).mirror(false).addBox(-0.348F, -4.4F, -0.32F, 0.696F, 2.024F, 0.64F),
                PartPose.offsetAndRotation(0.25F, -0.4F, 0.7F, -0.65F, 0F, 0.1F));
        p_plume.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-0.6F, -2.56F, -0.5F, 1.2F, 2.56F, 1F)
                        .texOffs(102, 69).mirror(false).addBox(-0.348F, -4F, -0.32F, 0.696F, 1.84F, 0.64F),
                PartPose.offsetAndRotation(-0.25F, -0.2F, 1.7F, -1F, 0F, -0.1F));
        p_plume.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(7, 64).mirror(false).addBox(-0.6F, -2.176F, -0.5F, 1.2F, 2.176F, 1F)
                        .texOffs(107, 69).mirror(false).addBox(-0.348F, -3.4F, -0.32F, 0.696F, 1.564F, 0.64F),
                PartPose.offsetAndRotation(0.25F, 0F, 2.4F, -1.45F, 0F, 0.1F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(171, 28).mirror(false).addBox(-1.45F, -0.8F, -1.45F, 2.9F, 4F, 2.9F)
                        .texOffs(184, 28).mirror(false).addBox(-1.6F, 1.2F, -1.6F, 3.2F, 2.6F, 3.2F)
                        .texOffs(137, 51).mirror(false).addBox(-1.35F, 3.6F, -1.3F, 2.7F, 1.6F, 2.8F),
                PartPose.offsetAndRotation(5.5F, -11.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d9 = p_left_arm.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(86, 44).mirror(false).addBox(-1.75F, -1F, -1.9F, 3.5F, 1.8F, 3.4F)
                        .texOffs(112, 69).mirror(false).addBox(-0.5F, -0.7F, -2.3F, 1F, 1.2F, 0.6F)
                        .texOffs(201, 28).mirror(false).addBox(-1.45F, 0.9F, -1.45F, 2.9F, 3.6F, 2.9F)
                        .texOffs(150, 51).mirror(false).addBox(-1.65F, 0.8F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(167, 51).mirror(false).addBox(-1.65F, 4.05F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(14, 64).mirror(false).addBox(-0.464F, 1.3F, -1.95F, 0.928F, 2.8F, 0.7F)
                        .texOffs(103, 44).mirror(false).addBox(-1.75F, 4.2F, -1.75F, 3.5F, 1.4F, 3.5F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, -0.22F, 0F, 0F));
        p_d9.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(120, 44).mirror(false).addBox(0F, -1.4F, -1.3F, 0.5F, 2.6F, 2.8F),
                PartPose.offsetAndRotation(1.6F, -0.1F, 0F, 0.3F, 0F, 0.35F));
        PartDefinition p_d11 = p_d9.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(184, 51).mirror(false).addBox(-0.896F, 0F, -1.47F, 1.792F, 1.6F, 2.94F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0.22F, 0F, 0F));
        PartDefinition p_d12 = p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(102, 78).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.841F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, -1.103F, -0.12F, 0F, 0.193F));
        p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(107, 78).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.765F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.765F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d14 = p_d11.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(112, 78).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.977F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, -0.367F, -0.04F, 0F, 0.193F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(117, 78).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.888F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.888F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d16 = p_d11.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(122, 78).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.977F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, 0.367F, 0.04F, 0F, 0.193F));
        p_d16.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(127, 78).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.888F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.888F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d18 = p_d11.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(132, 78).mirror(false).addBox(-0.309F, 0F, -0.309F, 0.617F, 0.841F, 0.617F),
                PartPose.offsetAndRotation(0.168F, 1.5F, 1.103F, 0.12F, 0F, 0.193F));
        p_d18.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(137, 78).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 0.765F, 0.529F),
                PartPose.offsetAndRotation(0F, 0.765F, 0F, 0F, 0F, 0.35F));
        p_d11.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(117, 69).mirror(false).addBox(-0.331F, 0F, -0.331F, 0.661F, 1.178F, 0.661F),
                PartPose.offsetAndRotation(-0.28F, 0.56F, -1.27F, -0.55F, 0F, 0.15F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(214, 28).mirror().addBox(-1.45F, -0.8F, -1.45F, 2.9F, 4F, 2.9F)
                        .texOffs(227, 28).mirror().addBox(-1.6F, 1.2F, -1.6F, 3.2F, 2.6F, 3.2F)
                        .texOffs(195, 51).mirror().addBox(-1.35F, 3.6F, -1.3F, 2.7F, 1.6F, 2.8F),
                PartPose.offsetAndRotation(-5.5F, -11.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(157, 0).mirror(false).addBox(-0.5F, -30F, -0.5F, 1F, 9F, 1F)
                        .texOffs(36, 0).mirror(false).addBox(-0.65F, -22F, -0.65F, 1.3F, 10F, 1.3F)
                        .texOffs(27, 0).mirror(false).addBox(-0.85F, -13F, -0.85F, 1.7F, 11F, 1.7F)
                        .texOffs(162, 0).mirror(false).addBox(-0.6F, -2.4F, -0.6F, 1.2F, 7F, 1.2F)
                        .texOffs(122, 69).mirror(false).addBox(-0.77F, -21.5F, -0.77F, 1.54F, 0.5F, 1.54F)
                        .texOffs(131, 69).mirror(false).addBox(-0.8F, -18.9F, -0.8F, 1.6F, 0.5F, 1.6F)
                        .texOffs(140, 69).mirror(false).addBox(-0.83F, -16.3F, -0.83F, 1.66F, 0.5F, 1.66F)
                        .texOffs(149, 69).mirror(false).addBox(-0.86F, -13.7F, -0.86F, 1.72F, 0.5F, 1.72F)
                        .texOffs(158, 69).mirror(false).addBox(-0.89F, -11.1F, -0.89F, 1.78F, 0.5F, 1.78F)
                        .texOffs(167, 69).mirror(false).addBox(-0.92F, -8.5F, -0.92F, 1.84F, 0.5F, 1.84F)
                        .texOffs(176, 69).mirror(false).addBox(-0.95F, -5.9F, -0.95F, 1.9F, 0.5F, 1.9F)
                        .texOffs(185, 69).mirror(false).addBox(-1F, -3.2F, -1F, 2F, 0.95F, 2F)
                        .texOffs(19, 64).mirror(false).addBox(-1.5F, -2.4F, -1.5F, 3F, 0.95F, 3F)
                        .texOffs(129, 44).mirror(false).addBox(-2.1F, -1.6F, -2.1F, 4.2F, 0.95F, 4.2F)
                        .texOffs(150, 44).mirror(false).addBox(-2.3F, -1.1F, -2.3F, 4.6F, 0.4F, 4.6F)
                        .texOffs(32, 64).mirror(false).addBox(-0.9F, 3.8F, -0.9F, 1.8F, 1.4F, 1.8F)
                        .texOffs(41, 64).mirror(false).addBox(-0.8F, -31.4F, -0.8F, 1.6F, 1.8F, 1.6F)
                        .texOffs(208, 51).mirror(false).addBox(-0.55F, -33.4F, -0.55F, 1.1F, 2.2F, 1.1F)
                        .texOffs(194, 69).mirror(false).addBox(-0.28F, -35F, -0.28F, 0.56F, 1.8F, 0.56F),
                PartPose.offsetAndRotation(0F, 0.5F, 0F, 1.571F, 0F, 0F));
        p_weapon.addOrReplaceChild("pennon", CubeListBuilder.create()
                        .texOffs(217, 51).mirror(false).addBox(0F, 0F, -0.12F, 1.6F, 3.4F, 0.24F)
                        .texOffs(50, 64).mirror(false).addBox(1.5F, 0.3F, 0.06F, 1.6F, 2.8F, 0.24F)
                        .texOffs(57, 64).mirror(false).addBox(3F, 0.6F, -0.12F, 1.6F, 2.2F, 0.24F)
                        .texOffs(199, 69).mirror(false).addBox(4.5F, 0.9F, 0.06F, 1.6F, 1.6F, 0.24F)
                        .texOffs(64, 64).mirror(false).addBox(0.2F, 0.4F, -0.2F, 0.5F, 2.6F, 0.4F),
                PartPose.offsetAndRotation(0.7F, -27F, 0F, 0F, 0F, 0F));
        PartDefinition p_d21 = p_right_arm.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(171, 44).mirror().addBox(-1.75F, -1F, -1.9F, 3.5F, 1.8F, 3.4F)
                        .texOffs(206, 69).mirror().addBox(-0.5F, -0.7F, -2.3F, 1F, 1.2F, 0.6F)
                        .texOffs(244, 28).mirror().addBox(-1.45F, 0.9F, -1.45F, 2.9F, 3.6F, 2.9F)
                        .texOffs(224, 51).mirror().addBox(-1.65F, 0.8F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(0, 58).mirror().addBox(-1.65F, 4.05F, -1.65F, 3.3F, 0.55F, 3.3F)
                        .texOffs(69, 64).mirror().addBox(-0.464F, 1.3F, -1.95F, 0.928F, 2.8F, 0.7F)
                        .texOffs(188, 44).mirror().addBox(-1.75F, 4.2F, -1.75F, 3.5F, 1.4F, 3.5F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, -0.22F, 0F, 0F));
        p_d21.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(205, 44).mirror().addBox(-0.5F, -1.4F, -1.3F, 0.5F, 2.6F, 2.8F),
                PartPose.offsetAndRotation(-1.6F, -0.1F, 0F, 0.3F, 0F, -0.35F));
        PartDefinition p_d23 = p_d21.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(214, 44).mirror().addBox(-1.305F, 0F, -1.16F, 2.61F, 2.3F, 2.465F)
                        .texOffs(142, 78).mirror().addBox(-1.45F, 0.15F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(151, 78).mirror().addBox(-1.45F, 0.691F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(160, 78).mirror().addBox(-1.45F, 1.231F, -1.798F, 2.9F, 0.46F, 0.986F)
                        .texOffs(169, 78).mirror().addBox(-1.45F, 1.771F, -1.798F, 2.9F, 0.46F, 0.986F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0.22F, 0F, 0F));
        p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(211, 69).mirror().addBox(-0.377F, 0F, -1.218F, 0.754F, 0.69F, 1.798F),
                PartPose.offsetAndRotation(1.218F, 0.46F, -0.87F, 0.5F, 0F, 0F));
        p_body.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(227, 44).mirror(false).addBox(-2.1F, -2.6F, -0.6F, 4.2F, 4.6F, 1F),
                PartPose.offsetAndRotation(2.1F, -9.6F, -2.6F, 0.08F, -0.22F, 0F));
        p_body.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(0, 36).mirror(false).addBox(-2F, -2.6F, -0.4F, 4F, 5.2F, 0.9F),
                PartPose.offsetAndRotation(2.1F, -9.6F, 2.5F, -0.06F, 0.2F, 0F));
        p_body.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(240, 44).mirror().addBox(-2.1F, -2.6F, -0.6F, 4.2F, 4.6F, 1F),
                PartPose.offsetAndRotation(-2.1F, -9.6F, -2.6F, 0.08F, 0.22F, 0F));
        p_body.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(11, 36).mirror().addBox(-2F, -2.6F, -0.4F, 4F, 5.2F, 0.9F),
                PartPose.offsetAndRotation(-2.1F, -9.6F, 2.5F, -0.06F, -0.2F, 0F));
        PartDefinition p_d29 = p_body.addOrReplaceChild("d29", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.8F, -2.6F, 0F, 0F, 0F));
        p_d29.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(74, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(218, 69).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-3.075F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d29.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(83, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(227, 69).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.025F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d29.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(92, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(236, 69).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.025F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d29.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(101, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(245, 69).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(3.075F, 0F, 0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d34 = p_body.addOrReplaceChild("d34", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.8F, 2.6F, 0F, 3.142F, 0F));
        p_d34.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(110, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(0, 74).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-3.075F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d34.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(119, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(9, 74).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.025F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d34.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(128, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(18, 74).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.025F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d34.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(137, 64).mirror(false).addBox(-1.127F, 0F, -0.25F, 2.255F, 2.52F, 0.5F)
                        .texOffs(27, 74).mirror(false).addBox(-1.127F, 2.448F, -0.325F, 2.255F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(3.075F, 0F, 0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d39 = p_body.addOrReplaceChild("d39", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.1F, -0.8F, 0F, 0F, 1.571F, 0F));
        p_d39.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(146, 64).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(36, 74).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d39.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(153, 64).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(43, 74).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d39.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(160, 64).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(50, 74).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        PartDefinition p_d43 = p_body.addOrReplaceChild("d43", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.1F, -0.8F, 0F, 0F, -1.571F, 0F));
        p_d43.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(167, 64).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(57, 74).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(-1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_d43.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(174, 64).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(64, 74).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.1F, 0F, 0F));
        p_d43.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(181, 64).mirror(false).addBox(-0.953F, 0F, -0.25F, 1.907F, 2.52F, 0.5F)
                        .texOffs(71, 74).mirror(false).addBox(-0.953F, 2.448F, -0.325F, 1.907F, 1.152F, 0.65F),
                PartPose.offsetAndRotation(1.733F, 0F, -0.175F, -0.1F, 0F, 0F));
        p_body.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(188, 64).mirror(false).addBox(-1.8F, 0F, -0.4F, 3.6F, 2.2F, 0.7F)
                        .texOffs(78, 74).mirror(false).addBox(-1.6F, 2F, -0.6F, 3.2F, 1.9F, 0.7F)
                        .texOffs(178, 78).mirror(false).addBox(-1.7F, 3.6F, -0.65F, 3.4F, 0.45F, 0.8F)
                        .texOffs(89, 74).mirror(false).addBox(-0.9F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F)
                        .texOffs(94, 74).mirror(false).addBox(0.5F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F),
                PartPose.offsetAndRotation(2.3F, -0.7F, -3.1F, -0.1F, 0F, -0.05F));
        p_body.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(199, 64).mirror().addBox(-1.8F, 0F, -0.4F, 3.6F, 2.2F, 0.7F)
                        .texOffs(99, 74).mirror().addBox(-1.6F, 2F, -0.6F, 3.2F, 1.9F, 0.7F)
                        .texOffs(189, 78).mirror().addBox(-1.7F, 3.6F, -0.65F, 3.4F, 0.45F, 0.8F)
                        .texOffs(110, 74).mirror().addBox(-0.9F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F)
                        .texOffs(115, 74).mirror().addBox(0.5F, -0.8F, -0.5F, 0.5F, 1.4F, 0.3F),
                PartPose.offsetAndRotation(-2.3F, -0.7F, -3.1F, -0.1F, 0F, 0.05F));
        p_body.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(200, 78).mirror(false).addBox(-0.308F, -0.491F, -0.217F, 0.615F, 0.983F, 0.311F),
                PartPose.offsetAndRotation(1.913F, -7.475F, -2.6F, -0.091F, 0F, -0.182F));
        p_body.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(205, 78).mirror(false).addBox(-0.429F, -0.427F, -0.113F, 0.859F, 0.854F, 0.376F),
                PartPose.offsetAndRotation(2.829F, -9.479F, 2.4F, -0.155F, 0F, -0.311F));
        p_body.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(120, 74).mirror(false).addBox(-0.249F, -0.513F, -0.301F, 0.356F, 1.026F, 0.601F),
                PartPose.offsetAndRotation(-4.3F, -7.671F, 1.782F, -0.04F, 0F, -0.02F));
        p_body.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(210, 78).mirror(false).addBox(-0.097F, -0.405F, -0.392F, 0.323F, 0.809F, 0.785F),
                PartPose.offsetAndRotation(4.3F, -6.788F, 0.466F, 0.124F, 0F, 0.062F));
        p_body.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(125, 74).mirror(false).addBox(-0.258F, -0.509F, -0.165F, 0.516F, 1.019F, 0.236F),
                PartPose.offsetAndRotation(-0.306F, -8.825F, -2.6F, 0.137F, 0F, 0.274F));
        p_body.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(215, 78).mirror(false).addBox(-0.37F, -0.42F, -0.105F, 0.74F, 0.839F, 0.35F),
                PartPose.offsetAndRotation(2.092F, -11.346F, 2.4F, -0.01F, 0F, -0.019F));
        p_body.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(220, 78).mirror(false).addBox(-0.165F, -0.486F, -0.319F, 0.236F, 0.972F, 0.638F),
                PartPose.offsetAndRotation(-4.3F, -10.678F, 1.143F, -0.015F, 0F, -0.008F));
        PartDefinition p_left_pauldron = p_body.addOrReplaceChild("left_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.9F, -12.8F, 0F, 0F, 0F, 0.2F));
        p_left_pauldron.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(69, 19).mirror(false).addBox(-2.3F, -1.3F, -2.6F, 4.6F, 1.6F, 5.2F)
                        .texOffs(22, 36).mirror(false).addBox(-2.4F, 0.1F, -2.75F, 4.8F, 0.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_pauldron.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(45, 36).mirror(false).addBox(-2.15F, -1.3F, -2.45F, 4.4F, 1.6F, 4.9F)
                        .texOffs(66, 36).mirror(false).addBox(-2.25F, 0.1F, -2.6F, 4.6F, 0.4F, 5.2F),
                PartPose.offsetAndRotation(0.45F, 1.15F, 0F, 0F, 0F, 0.1F));
        p_left_pauldron.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(89, 36).mirror(false).addBox(-2F, -1.3F, -2.3F, 4.2F, 1.6F, 4.6F)
                        .texOffs(0, 51).mirror(false).addBox(-2.1F, 0.1F, -2.45F, 4.4F, 0.4F, 4.9F),
                PartPose.offsetAndRotation(0.9F, 2.3F, 0F, 0F, 0F, 0.2F));
        p_left_pauldron.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(92, 19).mirror(false).addBox(-0.4F, -2.2F, -2.2F, 0.8F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(-1.4F, -1.2F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_right_pauldron = p_body.addOrReplaceChild("right_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.9F, -12.8F, 0F, 0F, 0F, -0.2F));
        p_right_pauldron.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(105, 19).mirror().addBox(-2.3F, -1.3F, -2.6F, 4.6F, 1.6F, 5.2F)
                        .texOffs(110, 36).mirror().addBox(-2.4F, 0.1F, -2.75F, 4.8F, 0.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_pauldron.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(133, 36).mirror().addBox(-2.25F, -1.3F, -2.45F, 4.4F, 1.6F, 4.9F)
                        .texOffs(154, 36).mirror().addBox(-2.35F, 0.1F, -2.6F, 4.6F, 0.4F, 5.2F),
                PartPose.offsetAndRotation(-0.45F, 1.15F, 0F, 0F, 0F, -0.1F));
        p_right_pauldron.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(177, 36).mirror().addBox(-2.2F, -1.3F, -2.3F, 4.2F, 1.6F, 4.6F)
                        .texOffs(21, 51).mirror().addBox(-2.3F, 0.1F, -2.45F, 4.4F, 0.4F, 4.9F),
                PartPose.offsetAndRotation(-0.9F, 2.3F, 0F, 0F, 0F, -0.2F));
        p_right_pauldron.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(128, 19).mirror().addBox(-0.4F, -2.2F, -2.2F, 0.8F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(1.4F, -1.2F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_half_cape = p_body.addOrReplaceChild("half_cape", CubeListBuilder.create()
                        .texOffs(210, 64).mirror(false).addBox(0.9F, -0.5F, -0.9F, 1.4F, 1.4F, 1.4F),
                PartPose.offsetAndRotation(2.4F, -12.6F, 2.8F, 0.05F, 0F, 0F));
        PartDefinition p_d64 = p_half_cape.addOrReplaceChild("d64", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d64.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(198, 36).mirror(false).addBox(-0.632F, 0F, -0.225F, 1.265F, 5.867F, 0.45F)
                        .texOffs(219, 64).mirror(false).addBox(-0.632F, 5.7F, -0.293F, 1.265F, 2.682F, 0.585F)
                        .texOffs(226, 64).mirror(false).addBox(-0.517F, 8.282F, -0.18F, 0.368F, 2.181F, 0.36F)
                        .texOffs(130, 74).mirror(false).addBox(0.057F, 8.282F, -0.18F, 0.368F, 1.625F, 0.36F),
                PartPose.offsetAndRotation(-1.725F, 0F, -0.175F, 0.08F, 0F, 0F));
        p_d64.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(171, 0).mirror(false).addBox(-0.632F, 0F, -0.225F, 1.265F, 7.096F, 0.45F)
                        .texOffs(17, 58).mirror(false).addBox(-0.632F, 6.893F, -0.293F, 1.265F, 3.244F, 0.585F)
                        .texOffs(225, 78).mirror(false).addBox(-0.517F, 10.037F, -0.18F, 0.368F, 0.826F, 0.36F)
                        .texOffs(135, 74).mirror(false).addBox(0.057F, 10.037F, -0.18F, 0.368F, 1.919F, 0.36F),
                PartPose.offsetAndRotation(-0.575F, 0F, 0.175F, 0.08F, 0F, 0F));
        p_d64.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(141, 19).mirror(false).addBox(-0.632F, 0F, -0.225F, 1.265F, 6.614F, 0.45F)
                        .texOffs(24, 58).mirror(false).addBox(-0.632F, 6.425F, -0.293F, 1.265F, 3.023F, 0.585F)
                        .texOffs(231, 64).mirror(false).addBox(-0.517F, 9.348F, -0.18F, 0.368F, 2.079F, 0.36F)
                        .texOffs(140, 74).mirror(false).addBox(0.057F, 9.348F, -0.18F, 0.368F, 1.441F, 0.36F),
                PartPose.offsetAndRotation(0.575F, 0F, -0.175F, 0.08F, 0F, 0F));
        p_d64.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(205, 36).mirror(false).addBox(-0.632F, 0F, -0.225F, 1.265F, 5.921F, 0.45F)
                        .texOffs(236, 64).mirror(false).addBox(-0.632F, 5.752F, -0.293F, 1.265F, 2.707F, 0.585F)
                        .texOffs(145, 74).mirror(false).addBox(-0.517F, 8.359F, -0.18F, 0.368F, 1.275F, 0.36F)
                        .texOffs(243, 64).mirror(false).addBox(0.057F, 8.359F, -0.18F, 0.368F, 2.148F, 0.36F),
                PartPose.offsetAndRotation(1.725F, 0F, 0.175F, 0.08F, 0F, 0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(123, 0).mirror(false).addBox(-1.7F, -0.6F, -1.7F, 3.4F, 6.4F, 3.4F)
                        .texOffs(148, 19).mirror(false).addBox(-1.95F, 1.2F, -2.1F, 3.9F, 3.9F, 3.4F)
                        .texOffs(31, 58).mirror(false).addBox(-2.05F, 1F, -2.2F, 4.1F, 0.5F, 3.6F)
                        .texOffs(50, 58).mirror(false).addBox(-0.4F, 1.6F, -2.5F, 0.8F, 3.2F, 0.6F)
                        .texOffs(42, 51).mirror(false).addBox(-1.9F, 5.2F, -2.4F, 3.8F, 1.9F, 3.8F)
                        .texOffs(150, 74).mirror(false).addBox(-0.6F, 5.5F, -2.8F, 1.2F, 1.3F, 0.6F)
                        .texOffs(165, 19).mirror(false).addBox(-1.7F, 7F, -1.75F, 3.4F, 4F, 3.5F)
                        .texOffs(55, 58).mirror(false).addBox(-1.9F, 6.9F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(72, 58).mirror(false).addBox(-1.9F, 10.55F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(89, 58).mirror(false).addBox(-0.544F, 7.4F, -2.25F, 1.088F, 3.2F, 0.7F),
                PartPose.offsetAndRotation(2.45F, 11F, 0F, 0F, 0F, 0F));
        p_left_leg.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(59, 51).mirror(false).addBox(0F, -1.2F, -1.2F, 0.5F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(1.8F, 6.1F, 0F, 0F, 0F, 0.3F));
        p_left_leg.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(212, 36).mirror(false).addBox(-1.7F, -2.2F, -1.5F, 3.4F, 2.2F, 3.4F)
                        .texOffs(0, 69).mirror(false).addBox(-1.75F, -1.7F, -2.3F, 3.5F, 1.7F, 1.1F)
                        .texOffs(13, 69).mirror(false).addBox(-1.63F, -1.45F, -3F, 3.26F, 1.45F, 1.1F)
                        .texOffs(26, 69).mirror(false).addBox(-1.51F, -1.2F, -3.7F, 3.02F, 1.2F, 1.1F)
                        .texOffs(157, 74).mirror(false).addBox(-1.39F, -0.95F, -4.4F, 2.78F, 0.95F, 1.1F)
                        .texOffs(230, 78).mirror(false).addBox(-0.4F, -0.7F, -5.2F, 0.8F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(140, 0).mirror().addBox(-1.7F, -0.6F, -1.7F, 3.4F, 6.4F, 3.4F)
                        .texOffs(182, 19).mirror().addBox(-1.95F, 1.2F, -2.1F, 3.9F, 3.9F, 3.4F)
                        .texOffs(96, 58).mirror().addBox(-2.05F, 1F, -2.2F, 4.1F, 0.5F, 3.6F)
                        .texOffs(115, 58).mirror().addBox(-0.4F, 1.6F, -2.5F, 0.8F, 3.2F, 0.6F)
                        .texOffs(68, 51).mirror().addBox(-1.9F, 5.2F, -2.4F, 3.8F, 1.9F, 3.8F)
                        .texOffs(168, 74).mirror().addBox(-0.6F, 5.5F, -2.8F, 1.2F, 1.3F, 0.6F)
                        .texOffs(199, 19).mirror().addBox(-1.7F, 7F, -1.75F, 3.4F, 4F, 3.5F)
                        .texOffs(120, 58).mirror().addBox(-1.9F, 6.9F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(137, 58).mirror().addBox(-1.9F, 10.55F, -1.95F, 3.8F, 0.55F, 3.9F)
                        .texOffs(154, 58).mirror().addBox(-0.544F, 7.4F, -2.25F, 1.088F, 3.2F, 0.7F),
                PartPose.offsetAndRotation(-2.45F, 11F, 0F, 0F, 0F, 0F));
        p_right_leg.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(85, 51).mirror().addBox(-0.5F, -1.2F, -1.2F, 0.5F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(-1.8F, 6.1F, 0F, 0F, 0F, -0.3F));
        p_right_leg.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(229, 36).mirror().addBox(-1.7F, -2.2F, -1.5F, 3.4F, 2.2F, 3.4F)
                        .texOffs(39, 69).mirror().addBox(-1.75F, -1.7F, -2.3F, 3.5F, 1.7F, 1.1F)
                        .texOffs(52, 69).mirror().addBox(-1.63F, -1.45F, -3F, 3.26F, 1.45F, 1.1F)
                        .texOffs(65, 69).mirror().addBox(-1.51F, -1.2F, -3.7F, 3.02F, 1.2F, 1.1F)
                        .texOffs(175, 74).mirror().addBox(-1.39F, -0.95F, -4.4F, 2.78F, 0.95F, 1.1F)
                        .texOffs(235, 78).mirror().addBox(-0.4F, -0.7F, -5.2F, 0.8F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "lance_charge" -> Style.CHARGE;
            case "lance_thrust" -> Style.THRUST;
            default -> null;
        };
    }

    @Override
    protected float armSwing(VowlessLancerEntity e) {
        return e.beastState() == VowlessLancerEntity.STATE_HOLDING ? 0.2F : 0.6F;
    }

    @Override
    protected boolean running(VowlessLancerEntity e) {
        return e.beastState() == VowlessLancerEntity.STATE_CHARGING;
    }

    @Override
    protected void poseState(VowlessLancerEntity e, float age, float walk) {
        float frac = e.flameFraction();
        float flicker = 1F + Mth.sin(age * 0.9F) * 0.08F + Mth.sin(age * 1.7F) * 0.05F;
        flame.xScale = flame.zScale = 0.35F + 0.65F * frac;
        flame.yScale = (0.35F + 0.65F * frac) * flicker;
        plume.visible = frac > 0.5F;
        plume.yScale = flicker;
        switch (e.beastState()) {
            case VowlessLancerEntity.STATE_SALUTE -> {
                rightArm.xRot = -2.3F; rightArm.yRot = 0.35F; rightArm.zRot = 0.45F;  // blade raised to the helm
                head.xRot += 0.12F;
                leftArm.xRot += 0.1F;
            }
            case VowlessLancerEntity.STATE_HOLDING -> {
                rightArm.xRot += 0.25F;                                       // weapon lowered, waiting its turn
                if (weapon != null) weapon.xRot += 0.6F;
                head.xRot += 0.15F;
            }
            case VowlessLancerEntity.STATE_CHARGING -> {
                rightArm.xRot = -1.45F; rightArm.yRot = 0.2F;                 // lance couched
                body.xRot += 0.1F;
                head.xRot -= 0.2F;
            }
            default -> { }
        }
        if (pennon != null) pennon.yRot += Mth.sin(age * (running(e) ? 0.9F : 0.25F)) * (running(e) ? 0.35F : 0.15F);
    }
}
