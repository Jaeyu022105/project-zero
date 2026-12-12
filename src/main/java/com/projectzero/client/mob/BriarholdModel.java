package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Briarhold, the crown boss of Thornkeep (DESIGN-DOCUMENT §21c): its own thorn-vine body and cracked seed core,
 * built in {@code tools/mobs/treant.py} on the Rootwalker skeleton so {@link TreantModel} and the poses in
 * {@link BriarholdRenderer} drive it. Edit the generator and re-run it; it rewrites the GENERATED block.
 */
public final class BriarholdModel {
    private BriarholdModel() {}

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("briarhold"), "main");

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/treant.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-5.5F, -3F, -4F, 11F, 6F, 8F)
                        .texOffs(161, 22).mirror(false).addBox(-6F, -3.4F, -4.4F, 7F, 2F, 8.8F)
                        .texOffs(43, 37).mirror(false).addBox(-6.6F, 0.8F, -3F, 1.6F, 4F, 5F)
                        .texOffs(224, 37).mirror().addBox(5F, 0.8F, -2F, 1.6F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 7F, 0.5F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(160, 0).mirror(false).addBox(-2.6F, -1F, -2.6F, 5.2F, 8.6F, 5.2F)
                        .texOffs(237, 37).mirror(false).addBox(-2.9F, 0.5F, 1F, 5.8F, 6F, 2F),
                PartPose.offsetAndRotation(3.4F, 2F, 0F, -0.12F, 0F, -0.06F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(52, 22).mirror(false).addBox(-2.2F, 0F, -2.2F, 4.4F, 7.4F, 4.4F)
                        .texOffs(95, 48).mirror(false).addBox(-2.5F, 0.2F, -2.5F, 5F, 1.6F, 5F),
                PartPose.offsetAndRotation(0F, 7.8F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(58, 37).mirror(false).addBox(-2.6F, 0F, -2.6F, 5.2F, 2.4F, 5.2F),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0.06F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_0", CubeListBuilder.create()
                        .texOffs(116, 48).mirror(false).addBox(-0.9F, -0.4F, -7.4F, 1.8F, 1.6F, 5F)
                        .texOffs(103, 77).mirror(false).addBox(-0.6F, 0.2F, -7.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_1", CubeListBuilder.create()
                        .texOffs(171, 57).mirror(false).addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(110, 77).mirror(false).addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0.7F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_2", CubeListBuilder.create()
                        .texOffs(184, 57).mirror(false).addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(117, 77).mirror(false).addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, -0.7F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_3", CubeListBuilder.create()
                        .texOffs(197, 57).mirror(false).addBox(-0.9F, -0.4F, -5.8F, 1.8F, 1.6F, 3.4F)
                        .texOffs(124, 77).mirror(false).addBox(-0.6F, 0.2F, -6.2F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 3.14F, 0F));
        p_left_shin.addOrReplaceChild("left_shin_thorn_0", CubeListBuilder.create()
                        .texOffs(251, 65).mirror(false).addBox(-0.4F, -2.495F, -0.4F, 0.8F, 2.495F, 0.8F),
                PartPose.offsetAndRotation(-0.771F, 5.149F, -2.061F, -1.124F, 0F, 0.42F));
        p_left_shin.addOrReplaceChild("left_shin_thorn_1", CubeListBuilder.create()
                        .texOffs(0, 72).mirror(false).addBox(-0.4F, -2.173F, -0.4F, 0.8F, 2.173F, 0.8F),
                PartPose.offsetAndRotation(0.16F, 2.476F, 2.194F, 1.197F, 0F, -0.087F));
        p_left_thigh.addOrReplaceChild("left_thigh_thorn_0", CubeListBuilder.create()
                        .texOffs(232, 72).mirror(false).addBox(-0.4F, -1.902F, -0.4F, 0.8F, 1.902F, 0.8F),
                PartPose.offsetAndRotation(2.377F, 6.703F, -1.054F, -0.486F, 0F, -1.097F));
        p_left_thigh.addOrReplaceChild("left_thigh_thorn_1", CubeListBuilder.create()
                        .texOffs(237, 72).mirror(false).addBox(-0.4F, -1.838F, -0.4F, 0.8F, 1.838F, 0.8F),
                PartPose.offsetAndRotation(2.069F, 4.174F, 1.574F, 0.727F, 0F, -0.955F));
        p_left_thigh.addOrReplaceChild("left_thigh_thorn_2", CubeListBuilder.create()
                        .texOffs(242, 72).mirror(false).addBox(-0.4F, -1.954F, -0.4F, 0.8F, 1.954F, 0.8F),
                PartPose.offsetAndRotation(-2.503F, 5.877F, -0.704F, -0.325F, 0F, 1.155F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(185, 0).mirror().addBox(-2.6F, -1F, -2.6F, 5.2F, 8.6F, 5.2F)
                        .texOffs(0, 48).mirror().addBox(-2.9F, 0.5F, 1F, 5.8F, 6F, 2F),
                PartPose.offsetAndRotation(-3.4F, 2F, 0F, -0.12F, 0F, 0.06F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(73, 22).mirror().addBox(-2.2F, 0F, -2.2F, 4.4F, 7.4F, 4.4F)
                        .texOffs(131, 48).mirror().addBox(-2.5F, 0.2F, -2.5F, 5F, 1.6F, 5F),
                PartPose.offsetAndRotation(0F, 7.8F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(83, 37).mirror().addBox(-2.6F, 0F, -2.6F, 5.2F, 2.4F, 5.2F),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0.06F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_0", CubeListBuilder.create()
                        .texOffs(152, 48).mirror().addBox(-0.9F, -0.4F, -7.4F, 1.8F, 1.6F, 5F)
                        .texOffs(131, 77).mirror().addBox(-0.6F, 0.2F, -7.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_1", CubeListBuilder.create()
                        .texOffs(210, 57).mirror().addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(138, 77).mirror().addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, -0.7F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_2", CubeListBuilder.create()
                        .texOffs(223, 57).mirror().addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(145, 77).mirror().addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0.7F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_3", CubeListBuilder.create()
                        .texOffs(236, 57).mirror().addBox(-0.9F, -0.4F, -5.8F, 1.8F, 1.6F, 3.4F)
                        .texOffs(152, 77).mirror().addBox(-0.6F, 0.2F, -6.2F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 3.14F, 0F));
        p_right_shin.addOrReplaceChild("right_shin_thorn_0", CubeListBuilder.create()
                        .texOffs(5, 72).mirror(false).addBox(-0.4F, -2.37F, -0.4F, 0.8F, 2.37F, 0.8F),
                PartPose.offsetAndRotation(0.299F, 3.785F, -2.18F, -1.189F, 0F, -0.163F));
        p_right_shin.addOrReplaceChild("right_shin_thorn_1", CubeListBuilder.create()
                        .texOffs(10, 72).mirror(false).addBox(-0.4F, -2.484F, -0.4F, 0.8F, 2.484F, 0.8F),
                PartPose.offsetAndRotation(1.018F, 1.542F, -1.95F, -1.064F, 0F, -0.555F));
        p_right_thigh.addOrReplaceChild("right_thigh_thorn_0", CubeListBuilder.create()
                        .texOffs(15, 72).mirror(false).addBox(-0.4F, -2.223F, -0.4F, 0.8F, 2.223F, 0.8F),
                PartPose.offsetAndRotation(-2.292F, 6.405F, 1.227F, 0.566F, 0F, 1.058F));
        p_right_thigh.addOrReplaceChild("right_thigh_thorn_1", CubeListBuilder.create()
                        .texOffs(20, 72).mirror(false).addBox(-0.4F, -2.739F, -0.4F, 0.8F, 2.739F, 0.8F),
                PartPose.offsetAndRotation(-1.431F, 6.354F, 2.171F, 1.002F, 0F, 0.661F));
        p_right_thigh.addOrReplaceChild("right_thigh_thorn_2", CubeListBuilder.create()
                        .texOffs(25, 72).mirror(false).addBox(-0.4F, -2.178F, -0.4F, 0.8F, 2.178F, 0.8F),
                PartPose.offsetAndRotation(2.056F, 5.126F, -1.591F, -0.734F, 0F, -0.949F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(47, 0).mirror(false).addBox(-5F, -12F, -4F, 10F, 12F, 8F)
                        .texOffs(94, 22).mirror(false).addBox(-5.3F, -11F, -1F, 0.6F, 10F, 2F)
                        .texOffs(194, 22).mirror().addBox(4.7F, -9F, -2F, 0.6F, 8F, 2F)
                        .texOffs(74, 65).mirror(false).addBox(-5.3F, -4F, -4.3F, 4F, 3F, 2F)
                        .texOffs(87, 65).mirror(false).addBox(-0.4F, -11F, -4.3F, 0.8F, 4F, 0.4F),
                PartPose.offsetAndRotation(0F, -2.6F, 0F, 0.08F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-6.5F, -11F, -4.8F, 13F, 11F, 9.6F)
                        .texOffs(101, 22).mirror(false).addBox(-6.8F, -9.5F, -2.2F, 0.6F, 9F, 2.4F)
                        .texOffs(110, 22).mirror().addBox(6.2F, -10.5F, 0.6F, 0.6F, 9F, 2.4F)
                        .texOffs(0, 77).mirror(false).addBox(-2F, -2F, 4.6F, 4F, 2F, 0.6F)
                        .texOffs(108, 37).mirror(false).addBox(-3.6F, -9.2F, -5.6F, 7.2F, 7.2F, 1F)
                        .texOffs(167, 48).mirror(false).addBox(-2.6F, -8.2F, -6F, 5.2F, 5.2F, 0.8F)
                        .texOffs(30, 72).mirror(false).addBox(-0.5F, -10.6F, -5.3F, 1F, 2.6F, 0.4F)
                        .texOffs(159, 77).mirror(false).addBox(2.4F, -6.4F, -5.3F, 2.4F, 0.8F, 0.4F)
                        .texOffs(168, 77).mirror(false).addBox(-4.8F, -5.2F, -5.3F, 2.4F, 0.8F, 0.4F),
                PartPose.offsetAndRotation(0F, -11.5F, 0F, 0.06F, 0F, 0F));
        PartDefinition p_head = p_chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(35, 72).mirror(false).addBox(-5F, -3.2F, -1.4F, 10F, 1.8F, 1.6F)
                        .texOffs(60, 72).mirror(false).addBox(-4F, -1.6F, -0.6F, 2.8F, 2.2F, 0.8F)
                        .texOffs(69, 72).mirror().addBox(1.2F, -1.6F, -0.6F, 2.8F, 2.2F, 0.8F)
                        .texOffs(11, 77).mirror(false).addBox(-3.4F, -1.1F, -0.7F, 1.6F, 1.2F, 0.2F)
                        .texOffs(18, 77).mirror().addBox(1.8F, -1.1F, -0.7F, 1.6F, 1.2F, 0.2F)
                        .texOffs(182, 48).mirror(false).addBox(-0.9F, -2F, -2.2F, 1.8F, 4.2F, 1.8F)
                        .texOffs(25, 77).mirror(false).addBox(-1.1F, 1.8F, -2.6F, 2.2F, 1F, 1.2F),
                PartPose.offsetAndRotation(0F, -6F, -4.8F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(177, 77).mirror(false).addBox(-2.6F, 0F, -0.5F, 5.2F, 1F, 0.6F)
                        .texOffs(92, 65).mirror(false).addBox(-3.2F, 1F, -1F, 6.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(0F, 3.6F, -0.2F, 0F, 0F, 0F));
        PartDefinition p_crown = p_chest.addOrReplaceChild("crown", CubeListBuilder.create()
                        .texOffs(201, 22).mirror(false).addBox(-4.4F, -2F, -3.6F, 8.8F, 2F, 7.2F)
                        .texOffs(17, 48).mirror(false).addBox(-4F, -2.05F, -3.2F, 8F, 0.1F, 6.4F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        PartDefinition p_branch_0 = p_crown.addOrReplaceChild("branch_0", CubeListBuilder.create()
                        .texOffs(39, 22).mirror(false).addBox(-1.1F, -11F, -1.1F, 2.2F, 11F, 2.2F),
                PartPose.offsetAndRotation(-3F, -1.5F, -1F, 0.1F, 0F, -1.05F));
        p_branch_0.addOrReplaceChild("twig_0", CubeListBuilder.create()
                        .texOffs(111, 65).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -6.6F, 0F, 0F, 0F, 0.945F));
        p_branch_0.addOrReplaceChild("leaves_0", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-2.8F, -2.8F, -2.8F, 5.6F, 3.6F, 5.6F)
                        .texOffs(0, 65).mirror(false).addBox(-1.75F, -4.8F, -1.75F, 3.5F, 2F, 3.5F)
                        .texOffs(191, 48).mirror(false).addBox(-2.1F, 0.8F, -2.1F, 4.2F, 1.4F, 4.2F)
                        .texOffs(116, 65).mirror(false).addBox(-1.2F, -3.4F, -1.2F, 2.4F, 1.2F, 2.4F),
                PartPose.offsetAndRotation(0F, -11F, 0F, -0.08F, 0F, 0.84F));
        PartDefinition p_branch_1 = p_crown.addOrReplaceChild("branch_1", CubeListBuilder.create()
                        .texOffs(210, 0).mirror(false).addBox(-1.1F, -12F, -1.1F, 2.2F, 12F, 2.2F),
                PartPose.offsetAndRotation(3.2F, -1.5F, 0.5F, -0.15F, 0F, 1F));
        p_branch_1.addOrReplaceChild("twig_1", CubeListBuilder.create()
                        .texOffs(129, 65).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -7.2F, 0F, 0F, 0F, -0.9F));
        p_branch_1.addOrReplaceChild("leaves_1", CubeListBuilder.create()
                        .texOffs(119, 22).mirror(false).addBox(-3.15F, -3.15F, -3.15F, 6.3F, 4.05F, 6.3F)
                        .texOffs(212, 48).mirror(false).addBox(-2.1F, -5.15F, -2.1F, 4.2F, 2F, 4.2F)
                        .texOffs(233, 48).mirror(false).addBox(-2.45F, 0.9F, -2.45F, 4.9F, 1.4F, 4.9F)
                        .texOffs(134, 65).mirror(false).addBox(-1.2F, -3.4F, -1.2F, 2.4F, 1.2F, 2.4F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0.12F, 0.5F, -0.8F));
        PartDefinition p_branch_2 = p_crown.addOrReplaceChild("branch_2", CubeListBuilder.create()
                        .texOffs(148, 22).mirror(false).addBox(-1.1F, -9F, -1.1F, 2.2F, 9F, 2.2F),
                PartPose.offsetAndRotation(0.4F, -1.5F, 2.6F, -0.85F, 0F, 0.2F));
        p_branch_2.addOrReplaceChild("twig_2", CubeListBuilder.create()
                        .texOffs(147, 65).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -5.4F, 0F, 0F, 0F, -0.18F));
        p_branch_2.addOrReplaceChild("leaves_2", CubeListBuilder.create()
                        .texOffs(127, 37).mirror(false).addBox(-2.45F, -2.45F, -2.45F, 4.9F, 3.15F, 4.9F)
                        .texOffs(152, 65).mirror(false).addBox(-1.4F, -4.45F, -1.4F, 2.8F, 2F, 2.8F)
                        .texOffs(17, 65).mirror(false).addBox(-1.75F, 0.7F, -1.75F, 3.5F, 1.4F, 3.5F)
                        .texOffs(165, 65).mirror(false).addBox(-1.2F, -3.4F, -1.2F, 2.4F, 1.2F, 2.4F),
                PartPose.offsetAndRotation(0F, -9F, 0F, 0.68F, 1F, -0.16F));
        PartDefinition p_branch_3 = p_crown.addOrReplaceChild("branch_3", CubeListBuilder.create()
                        .texOffs(25, 37).mirror(false).addBox(-1.1F, -7F, -1.1F, 2.2F, 7F, 2.2F),
                PartPose.offsetAndRotation(-0.8F, -1.5F, -2F, 0.35F, 0F, -0.25F));
        p_branch_3.addOrReplaceChild("twig_3", CubeListBuilder.create()
                        .texOffs(178, 65).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -4.2F, 0F, 0F, 0F, 0.225F));
        p_branch_3.addOrReplaceChild("leaves_3", CubeListBuilder.create()
                        .texOffs(148, 37).mirror(false).addBox(-2.45F, -2.45F, -2.45F, 4.9F, 3.15F, 4.9F)
                        .texOffs(183, 65).mirror(false).addBox(-1.4F, -4.45F, -1.4F, 2.8F, 2F, 2.8F)
                        .texOffs(34, 65).mirror(false).addBox(-1.75F, 0.7F, -1.75F, 3.5F, 1.4F, 3.5F)
                        .texOffs(196, 65).mirror(false).addBox(-1.2F, -3.4F, -1.2F, 2.4F, 1.2F, 2.4F),
                PartPose.offsetAndRotation(0F, -7F, 0F, -0.28F, 1.5F, 0.2F));
        p_chest.addOrReplaceChild("stub_0", CubeListBuilder.create()
                        .texOffs(51, 65).mirror(false).addBox(-0.8F, -4F, -0.8F, 1.6F, 4F, 1.6F)
                        .texOffs(36, 77).mirror(false).addBox(-0.7F, -4.1F, -0.7F, 1.4F, 0.1F, 1.4F),
                PartPose.offsetAndRotation(-6F, -9F, 1F, -0.3F, 0F, -1.1F));
        p_chest.addOrReplaceChild("stub_1", CubeListBuilder.create()
                        .texOffs(209, 65).mirror(false).addBox(-0.8F, -3F, -0.8F, 1.6F, 3F, 1.6F)
                        .texOffs(45, 77).mirror(false).addBox(-0.7F, -3.1F, -0.7F, 1.4F, 0.1F, 1.4F),
                PartPose.offsetAndRotation(6F, -7F, -1.5F, 0.4F, 0F, 1.2F));
        p_chest.addOrReplaceChild("stub_2", CubeListBuilder.create()
                        .texOffs(218, 65).mirror(false).addBox(-0.8F, -3F, -0.8F, 1.6F, 3F, 1.6F)
                        .texOffs(54, 77).mirror(false).addBox(-0.7F, -3.1F, -0.7F, 1.4F, 0.1F, 1.4F),
                PartPose.offsetAndRotation(-4.5F, -3F, 4.5F, -1.2F, 0F, -0.4F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(84, 0).mirror(false).addBox(-2.3F, -1.6F, -2.3F, 4.6F, 12.5F, 4.6F)
                        .texOffs(169, 37).mirror(false).addBox(-2.6F, -2F, -2.6F, 5.2F, 3F, 5.2F)
                        .texOffs(78, 72).mirror(false).addBox(-2.5F, 4F, -2.5F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(7.4F, -9F, 0F, -0.06F, 0F, -0.22F));
        p_left_arm.addOrReplaceChild("left_sprig", CubeListBuilder.create()
                        .texOffs(227, 65).mirror(false).addBox(-0.5F, -4F, -0.5F, 1F, 4F, 1F)
                        .texOffs(0, 57).mirror(false).addBox(-2F, -6.4F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(2F, 6F, 0F, 0F, 0F, 0.9F));
        p_left_arm.addOrReplaceChild("left_moss_0", CubeListBuilder.create()
                        .texOffs(60, 65).mirror(false).addBox(-0.8F, 0F, -0.5F, 1.6F, 5F, 1F),
                PartPose.offsetAndRotation(1.2F, 10.5F, -1F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("left_moss_1", CubeListBuilder.create()
                        .texOffs(232, 65).mirror(false).addBox(-0.8F, 0F, -0.5F, 1.6F, 4F, 1F),
                PartPose.offsetAndRotation(1.2F, 10.5F, 1.2F, 0F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(126, 0).mirror(false).addBox(-2F, 0F, -2F, 4F, 12F, 4F)
                        .texOffs(17, 57).mirror(false).addBox(-2.3F, 8F, -2.3F, 4.6F, 2F, 4.6F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, -0.22F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(48, 48).mirror(false).addBox(-2.2F, 0F, -2.2F, 4.4F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, 0F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_0", CubeListBuilder.create()
                        .texOffs(38, 57).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(192, 77).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(-1.4F, 2F, -1.2F, 0.35F, 0F, 0.15F));
        p_left_hand.addOrReplaceChild("left_finger_1", CubeListBuilder.create()
                        .texOffs(47, 57).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(197, 77).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0F, 2F, -1.5F, 0.45F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_2", CubeListBuilder.create()
                        .texOffs(56, 57).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(202, 77).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(1.4F, 2F, -1.2F, 0.35F, 0F, -0.15F));
        p_left_hand.addOrReplaceChild("left_finger_3", CubeListBuilder.create()
                        .texOffs(65, 57).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(207, 77).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(-1.8F, 2F, 0.8F, -0.2F, 0F, 0.5F));
        p_left_hand.addOrReplaceChild("left_finger_4", CubeListBuilder.create()
                        .texOffs(74, 57).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(212, 77).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0.4F, 2F, 1.4F, -0.35F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_forearm_thorn_0", CubeListBuilder.create()
                        .texOffs(87, 72).mirror(false).addBox(-0.4F, -2.43F, -0.4F, 0.8F, 2.43F, 0.8F),
                PartPose.offsetAndRotation(-1.919F, 10.187F, -0.564F, -0.338F, 0F, 1.151F));
        p_left_forearm.addOrReplaceChild("left_forearm_thorn_1", CubeListBuilder.create()
                        .texOffs(92, 72).mirror(false).addBox(-0.4F, -2.965F, -0.4F, 0.8F, 2.965F, 0.8F),
                PartPose.offsetAndRotation(1.884F, 2.673F, -0.672F, -0.403F, 0F, -1.13F));
        p_left_forearm.addOrReplaceChild("left_forearm_thorn_2", CubeListBuilder.create()
                        .texOffs(63, 77).mirror(false).addBox(-0.4F, -1.633F, -0.4F, 0.8F, 1.633F, 0.8F),
                PartPose.offsetAndRotation(1.878F, 5.162F, 0.688F, 0.413F, 0F, -1.127F));
        p_left_forearm.addOrReplaceChild("left_forearm_thorn_3", CubeListBuilder.create()
                        .texOffs(97, 72).mirror(false).addBox(-0.4F, -2.963F, -0.4F, 0.8F, 2.963F, 0.8F),
                PartPose.offsetAndRotation(0.731F, 7.872F, -1.862F, -1.117F, 0F, -0.439F));
        p_left_arm.addOrReplaceChild("left_arm_thorn_0", CubeListBuilder.create()
                        .texOffs(68, 77).mirror(false).addBox(-0.4F, -1.85F, -0.4F, 0.8F, 1.85F, 0.8F),
                PartPose.offsetAndRotation(-1.439F, 2.82F, -1.794F, -0.936F, 0F, 0.751F));
        p_left_arm.addOrReplaceChild("left_arm_thorn_1", CubeListBuilder.create()
                        .texOffs(73, 77).mirror(false).addBox(-0.4F, -1.874F, -0.4F, 0.8F, 1.874F, 0.8F),
                PartPose.offsetAndRotation(-1.024F, 9.159F, 2.06F, 1.075F, 0F, 0.534F));
        p_left_arm.addOrReplaceChild("left_arm_thorn_2", CubeListBuilder.create()
                        .texOffs(78, 77).mirror(false).addBox(-0.4F, -1.655F, -0.4F, 0.8F, 1.655F, 0.8F),
                PartPose.offsetAndRotation(1.732F, 1.986F, 1.513F, 0.79F, 0F, -0.904F));
        p_left_arm.addOrReplaceChild("left_arm_thorn_3", CubeListBuilder.create()
                        .texOffs(102, 72).mirror(false).addBox(-0.4F, -2.749F, -0.4F, 0.8F, 2.749F, 0.8F),
                PartPose.offsetAndRotation(-0.368F, 6.728F, 2.27F, 1.185F, 0F, 0.192F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(105, 0).mirror().addBox(-2.3F, -1.6F, -2.3F, 4.6F, 12.5F, 4.6F)
                        .texOffs(194, 37).mirror().addBox(-2.6F, -2F, -2.6F, 5.2F, 3F, 5.2F)
                        .texOffs(107, 72).mirror().addBox(-2.5F, 4F, 0.5F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-7.4F, -9F, 0F, -0.06F, 0F, 0.22F));
        p_right_arm.addOrReplaceChild("right_sprig", CubeListBuilder.create()
                        .texOffs(239, 65).mirror().addBox(-0.5F, -4F, -0.5F, 1F, 4F, 1F)
                        .texOffs(83, 57).mirror().addBox(-2F, -6.4F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(-2F, 6F, 0F, 0F, 0F, -0.9F));
        p_right_arm.addOrReplaceChild("right_moss_0", CubeListBuilder.create()
                        .texOffs(67, 65).mirror().addBox(-0.8F, 0F, -0.5F, 1.6F, 5F, 1F),
                PartPose.offsetAndRotation(-1.2F, 10.5F, -1F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_moss_1", CubeListBuilder.create()
                        .texOffs(244, 65).mirror().addBox(-0.8F, 0F, -0.5F, 1.6F, 4F, 1F),
                PartPose.offsetAndRotation(-1.2F, 10.5F, 1.2F, 0F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(143, 0).mirror().addBox(-2F, 0F, -2F, 4F, 12F, 4F)
                        .texOffs(100, 57).mirror().addBox(-2.3F, 8F, -2.3F, 4.6F, 2F, 4.6F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, -0.22F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(69, 48).mirror().addBox(-2.2F, 0F, -2.2F, 4.4F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_0", CubeListBuilder.create()
                        .texOffs(121, 57).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(217, 77).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(-1.4F, 2F, -1.2F, 0.35F, 0F, 0.15F));
        p_right_hand.addOrReplaceChild("right_finger_1", CubeListBuilder.create()
                        .texOffs(130, 57).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(222, 77).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0F, 2F, -1.5F, 0.45F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_2", CubeListBuilder.create()
                        .texOffs(139, 57).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(227, 77).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(1.4F, 2F, -1.2F, 0.35F, 0F, -0.15F));
        p_right_hand.addOrReplaceChild("right_finger_3", CubeListBuilder.create()
                        .texOffs(148, 57).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(232, 77).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(1.8F, 2F, 0.8F, -0.2F, 0F, -0.5F));
        p_right_hand.addOrReplaceChild("right_finger_4", CubeListBuilder.create()
                        .texOffs(157, 57).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(237, 77).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0.4F, 2F, 1.4F, -0.35F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_forearm_thorn_0", CubeListBuilder.create()
                        .texOffs(116, 72).mirror(false).addBox(-0.4F, -2.354F, -0.4F, 0.8F, 2.354F, 0.8F),
                PartPose.offsetAndRotation(0.677F, 10.488F, -1.882F, -1.129F, 0F, -0.406F));
        p_right_forearm.addOrReplaceChild("right_forearm_thorn_1", CubeListBuilder.create()
                        .texOffs(121, 72).mirror(false).addBox(-0.4F, -2.085F, -0.4F, 0.8F, 2.085F, 0.8F),
                PartPose.offsetAndRotation(1.995F, 8.49F, -0.148F, -0.089F, 0F, -1.197F));
        p_right_forearm.addOrReplaceChild("right_forearm_thorn_2", CubeListBuilder.create()
                        .texOffs(83, 77).mirror(false).addBox(-0.4F, -1.871F, -0.4F, 0.8F, 1.871F, 0.8F),
                PartPose.offsetAndRotation(1.974F, 4.77F, -0.32F, -0.192F, 0F, -1.184F));
        p_right_forearm.addOrReplaceChild("right_forearm_thorn_3", CubeListBuilder.create()
                        .texOffs(88, 77).mirror(false).addBox(-0.4F, -1.875F, -0.4F, 0.8F, 1.875F, 0.8F),
                PartPose.offsetAndRotation(1.777F, 5.66F, 0.918F, 0.551F, 0F, -1.066F));
        p_right_arm.addOrReplaceChild("right_arm_thorn_0", CubeListBuilder.create()
                        .texOffs(126, 72).mirror(false).addBox(-0.4F, -2.004F, -0.4F, 0.8F, 2.004F, 0.8F),
                PartPose.offsetAndRotation(-1.118F, 4.697F, 2.01F, 1.049F, 0F, 0.583F));
        p_right_arm.addOrReplaceChild("right_arm_thorn_1", CubeListBuilder.create()
                        .texOffs(131, 72).mirror(false).addBox(-0.4F, -2.369F, -0.4F, 0.8F, 2.369F, 0.8F),
                PartPose.offsetAndRotation(-0.776F, 8.776F, 2.165F, 1.13F, 0F, 0.405F));
        p_right_arm.addOrReplaceChild("right_arm_thorn_2", CubeListBuilder.create()
                        .texOffs(136, 72).mirror(false).addBox(-0.4F, -2.697F, -0.4F, 0.8F, 2.697F, 0.8F),
                PartPose.offsetAndRotation(-0.122F, 2.071F, 2.297F, 1.198F, 0F, 0.063F));
        p_right_arm.addOrReplaceChild("right_arm_thorn_3", CubeListBuilder.create()
                        .texOffs(93, 77).mirror(false).addBox(-0.4F, -1.933F, -0.4F, 0.8F, 1.933F, 0.8F),
                PartPose.offsetAndRotation(-0.612F, 9.286F, -2.217F, -1.157F, 0F, 0.319F));
        p_chest.addOrReplaceChild("chest_thorn_0", CubeListBuilder.create()
                        .texOffs(141, 72).mirror(false).addBox(-0.4F, -2.849F, -0.4F, 0.8F, 2.849F, 0.8F),
                PartPose.offsetAndRotation(5.789F, -9.537F, -2.956F, -0.546F, 0F, -1.069F));
        p_chest.addOrReplaceChild("chest_thorn_1", CubeListBuilder.create()
                        .texOffs(146, 72).mirror(false).addBox(-0.4F, -2.193F, -0.4F, 0.8F, 2.193F, 0.8F),
                PartPose.offsetAndRotation(5.625F, -6.328F, 3.258F, 0.601F, 0F, -1.038F));
        p_chest.addOrReplaceChild("chest_thorn_2", CubeListBuilder.create()
                        .texOffs(98, 77).mirror(false).addBox(-0.4F, -1.869F, -0.4F, 0.8F, 1.869F, 0.8F),
                PartPose.offsetAndRotation(-6.384F, -2.173F, -1.222F, -0.226F, 0F, 1.179F));
        p_chest.addOrReplaceChild("chest_thorn_3", CubeListBuilder.create()
                        .texOffs(151, 72).mirror(false).addBox(-0.4F, -2.237F, -0.4F, 0.8F, 2.237F, 0.8F),
                PartPose.offsetAndRotation(-6.11F, -2.989F, 2.218F, 0.41F, 0F, 1.128F));
        p_chest.addOrReplaceChild("chest_thorn_4", CubeListBuilder.create()
                        .texOffs(156, 72).mirror(false).addBox(-0.4F, -2.594F, -0.4F, 0.8F, 2.594F, 0.8F),
                PartPose.offsetAndRotation(6.421F, -1.772F, 1.007F, 0.186F, 0F, -1.185F));
        p_chest.addOrReplaceChild("chest_thorn_5", CubeListBuilder.create()
                        .texOffs(161, 72).mirror(false).addBox(-0.4F, -2.628F, -0.4F, 0.8F, 2.628F, 0.8F),
                PartPose.offsetAndRotation(-5.72F, -5.614F, 3.087F, 0.57F, 0F, 1.056F));
        p_chest.addOrReplaceChild("chest_thorn_6", CubeListBuilder.create()
                        .texOffs(166, 72).mirror(false).addBox(-0.4F, -2.696F, -0.4F, 0.8F, 2.696F, 0.8F),
                PartPose.offsetAndRotation(-4.112F, -1.518F, 5.034F, 0.929F, 0F, 0.759F));
        p_chest.addOrReplaceChild("vine_0", CubeListBuilder.create()
                        .texOffs(38, 37).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 9F, 1F)
                        .texOffs(171, 72).mirror(false).addBox(-0.8F, 8F, -0.8F, 1.6F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(-5F, -2F, -4F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("vine_1", CubeListBuilder.create()
                        .texOffs(90, 48).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 7F, 1F)
                        .texOffs(180, 72).mirror(false).addBox(-0.8F, 6F, -0.8F, 1.6F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(4.6F, -2F, -3.6F, 0.05F, 0F, 0F));
        p_chest.addOrReplaceChild("vine_2", CubeListBuilder.create()
                        .texOffs(219, 37).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 8F, 1F)
                        .texOffs(189, 72).mirror(false).addBox(-0.8F, 7F, -0.8F, 1.6F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(-1.4F, -2F, 4.8F, 0.1F, 0F, 0F));
        p_chest.addOrReplaceChild("vine_3", CubeListBuilder.create()
                        .texOffs(166, 57).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 6F, 1F)
                        .texOffs(198, 72).mirror(false).addBox(-0.8F, 5F, -0.8F, 1.6F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(6F, -2F, 2F, 0.15F, 0F, 0F));
        p_torso.addOrReplaceChild("torso_thorn_0", CubeListBuilder.create()
                        .texOffs(207, 72).mirror(false).addBox(-0.4F, -2.469F, -0.4F, 0.8F, 2.469F, 0.8F),
                PartPose.offsetAndRotation(-4.236F, -7.579F, -2.656F, -0.637F, 0F, 1.017F));
        p_torso.addOrReplaceChild("torso_thorn_1", CubeListBuilder.create()
                        .texOffs(212, 72).mirror(false).addBox(-0.4F, -2.664F, -0.4F, 0.8F, 2.664F, 0.8F),
                PartPose.offsetAndRotation(4.916F, -4.628F, -0.914F, -0.219F, 0F, -1.18F));
        p_torso.addOrReplaceChild("torso_thorn_2", CubeListBuilder.create()
                        .texOffs(217, 72).mirror(false).addBox(-0.4F, -2.525F, -0.4F, 0.8F, 2.525F, 0.8F),
                PartPose.offsetAndRotation(-3.392F, -6.72F, 3.673F, 0.882F, 0F, 0.814F));
        p_torso.addOrReplaceChild("torso_thorn_3", CubeListBuilder.create()
                        .texOffs(222, 72).mirror(false).addBox(-0.4F, -2.264F, -0.4F, 0.8F, 2.264F, 0.8F),
                PartPose.offsetAndRotation(-1.968F, -1.857F, 4.596F, 1.103F, 0F, 0.472F));
        p_torso.addOrReplaceChild("torso_thorn_4", CubeListBuilder.create()
                        .texOffs(227, 72).mirror(false).addBox(-0.4F, -2.226F, -0.4F, 0.8F, 2.226F, 0.8F),
                PartPose.offsetAndRotation(-1.001F, -6.906F, -4.899F, -1.176F, 0F, 0.24F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }
}
