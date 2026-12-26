package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.OldMossbackEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Old Mossback (DESIGN-DOCUMENT §22d, §22f): the Cloud Forest's ancient tree lord, built in
 * {@code tools/mobs/treant.py} (edit there and re-run). Hunched far forward on short root legs, he walks
 * leaning on his boulder fists. The moss beard, the moss trailing off his arms and rump, and the sapling on
 * his back sway and lag behind turns ({@link SecondaryMotion}). Attack poses are in {@link TreantPoses}.
 */
public class OldMossbackModel extends TreantModel<OldMossbackEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("old_mossback"), "main");

    final ModelPart neck, sapling, saplingLeaves;
    final ModelPart[] beard = new ModelPart[3];
    final ModelPart[] armMoss = new ModelPart[4];
    final ModelPart[] backMoss = new ModelPart[4];

    public OldMossbackModel(ModelPart root) {
        super(root, root.getChild("hips").getChild("torso").getChild("chest").getChild("neck").getChild("head"));
        neck = chest.getChild("neck");
        ModelPart back = chest.getChild("back");
        sapling = back.getChild("sapling");
        saplingLeaves = sapling.getChild("sapling_leaves");
        ModelPart seg = jaw;
        for (int i = 0; i < beard.length; i++) {
            seg = seg.getChild(i == 0 ? "beard" : "beard_" + (i + 1));
            beard[i] = seg;
        }
        armMoss[0] = leftArm.getChild("left_moss_0");
        armMoss[1] = leftArm.getChild("left_moss_1");
        armMoss[2] = rightArm.getChild("right_moss_0");
        armMoss[3] = rightArm.getChild("right_moss_1");
        for (int i = 0; i < backMoss.length; i++) {
            backMoss[i] = torso.getChild("back_moss_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/treant.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 28).mirror(false).addBox(-9F, -4F, -6F, 18F, 8F, 12F)
                        .texOffs(74, 67).mirror(false).addBox(-9.4F, -4.6F, -4F, 18.8F, 2F, 10F),
                PartPose.offsetAndRotation(0F, 6F, 5F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(160, 28).mirror(false).addBox(-3.6F, -1.5F, -3.6F, 7.2F, 9F, 7.2F)
                        .texOffs(177, 81).mirror(false).addBox(-4F, 0F, 1.6F, 8F, 7F, 2.4F),
                PartPose.offsetAndRotation(5.6F, 2.5F, 0F, -0.25F, 0F, -0.14F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(147, 49).mirror(false).addBox(-3.2F, 0F, -3.2F, 6.4F, 6.4F, 6.4F)
                        .texOffs(35, 93).mirror(false).addBox(-3.5F, 0F, -3.5F, 7F, 2F, 7F),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(0, 81).mirror(false).addBox(-3.6F, 0F, -3.8F, 7.2F, 3F, 7.2F),
                PartPose.offsetAndRotation(0F, 5.8F, 0.4F, -0.05F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_0", CubeListBuilder.create()
                        .texOffs(64, 93).mirror(false).addBox(-1.2F, -0.6F, -8.5F, 2.4F, 2.2F, 5.5F)
                        .texOffs(82, 131).mirror(false).addBox(-0.8F, 0F, -9F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_1", CubeListBuilder.create()
                        .texOffs(80, 104).mirror(false).addBox(-1.2F, -0.6F, -7.6F, 2.4F, 2.2F, 4.6F)
                        .texOffs(89, 131).mirror(false).addBox(-0.8F, 0F, -8.1F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, 0.75F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_2", CubeListBuilder.create()
                        .texOffs(97, 104).mirror(false).addBox(-1.2F, -0.6F, -7.6F, 2.4F, 2.2F, 4.6F)
                        .texOffs(96, 131).mirror(false).addBox(-0.8F, 0F, -8.1F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, -0.75F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_3", CubeListBuilder.create()
                        .texOffs(81, 114).mirror(false).addBox(-1.2F, -0.6F, -7F, 2.4F, 2.2F, 4F)
                        .texOffs(103, 131).mirror(false).addBox(-0.8F, 0F, -7.5F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, 3.14F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_4", CubeListBuilder.create()
                        .texOffs(96, 114).mirror(false).addBox(-1.2F, -0.6F, -6.4F, 2.4F, 2.2F, 3.4F)
                        .texOffs(110, 131).mirror(false).addBox(-0.8F, 0F, -6.9F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, 1.6F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(193, 28).mirror().addBox(-3.6F, -1.5F, -3.6F, 7.2F, 9F, 7.2F)
                        .texOffs(200, 81).mirror().addBox(-4F, 0F, 1.6F, 8F, 7F, 2.4F),
                PartPose.offsetAndRotation(-5.6F, 2.5F, 0F, -0.25F, 0F, 0.14F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(176, 49).mirror().addBox(-3.2F, 0F, -3.2F, 6.4F, 6.4F, 6.4F)
                        .texOffs(83, 93).mirror().addBox(-3.5F, 0F, -3.5F, 7F, 2F, 7F),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(33, 81).mirror().addBox(-3.6F, 0F, -3.8F, 7.2F, 3F, 7.2F),
                PartPose.offsetAndRotation(0F, 5.8F, 0.4F, -0.05F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_0", CubeListBuilder.create()
                        .texOffs(112, 93).mirror().addBox(-1.2F, -0.6F, -8.5F, 2.4F, 2.2F, 5.5F)
                        .texOffs(117, 131).mirror().addBox(-0.8F, 0F, -9F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_1", CubeListBuilder.create()
                        .texOffs(114, 104).mirror().addBox(-1.2F, -0.6F, -7.6F, 2.4F, 2.2F, 4.6F)
                        .texOffs(124, 131).mirror().addBox(-0.8F, 0F, -8.1F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, -0.75F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_2", CubeListBuilder.create()
                        .texOffs(131, 104).mirror().addBox(-1.2F, -0.6F, -7.6F, 2.4F, 2.2F, 4.6F)
                        .texOffs(131, 131).mirror().addBox(-0.8F, 0F, -8.1F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, 0.75F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_3", CubeListBuilder.create()
                        .texOffs(111, 114).mirror().addBox(-1.2F, -0.6F, -7F, 2.4F, 2.2F, 4F)
                        .texOffs(138, 131).mirror().addBox(-0.8F, 0F, -7.5F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, 3.14F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_4", CubeListBuilder.create()
                        .texOffs(126, 114).mirror().addBox(-1.2F, -0.6F, -6.4F, 2.4F, 2.2F, 3.4F)
                        .texOffs(145, 131).mirror().addBox(-0.8F, 0F, -6.9F, 1.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 0F, 0.14F, -1.6F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-9F, -14F, -6.5F, 18F, 14F, 13F)
                        .texOffs(66, 81).mirror(false).addBox(-6F, -12F, -7F, 12F, 10F, 0.8F)
                        .texOffs(243, 123).mirror(false).addBox(3F, -9F, -7.2F, 3F, 3F, 0.6F)
                        .texOffs(205, 49).mirror(false).addBox(-8.6F, -13.5F, 6F, 17.2F, 12F, 1.6F)
                        .texOffs(94, 123).mirror(false).addBox(3F, -10F, 7F, 3.6F, 3.2F, 2F)
                        .texOffs(107, 123).mirror(false).addBox(-6F, -4F, 6.4F, 12F, 4F, 1.4F),
                PartPose.offsetAndRotation(0F, -3F, 0F, 0.55F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(63, 0).mirror(false).addBox(-11F, -12F, -7.5F, 22F, 12F, 15F)
                        .texOffs(148, 104).mirror(false).addBox(-8F, -10F, -8.1F, 16F, 7F, 0.8F),
                PartPose.offsetAndRotation(0F, -13F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_back = p_chest.addOrReplaceChild("back", CubeListBuilder.create()
                        .texOffs(0, 49).mirror(false).addBox(-11.6F, -8F, -6F, 23.2F, 5F, 12F)
                        .texOffs(133, 67).mirror(false).addBox(-10F, -10.5F, -4F, 20F, 3F, 9F)
                        .texOffs(131, 93).mirror(false).addBox(-7F, -12.5F, -2F, 14F, 2.5F, 6F)
                        .texOffs(172, 93).mirror(false).addBox(-8F, -11.5F, -1F, 5F, 4F, 5F)
                        .texOffs(141, 114).mirror(false).addBox(4F, -10F, 2F, 4F, 3F, 4F)
                        .texOffs(183, 104).mirror(false).addBox(-10.4F, -4F, 4F, 20.8F, 6F, 1.6F)
                        .texOffs(187, 123).mirror(false).addBox(-11.8F, -5F, -1F, 1.8F, 1F, 4F)
                        .texOffs(200, 123).mirror(false).addBox(-11.8F, -2F, 0F, 1.8F, 1F, 4F)
                        .texOffs(213, 123).mirror().addBox(10F, -3.5F, 1F, 1.8F, 1F, 4F),
                PartPose.offsetAndRotation(0F, -6F, 3F, 0F, 0F, 0F));
        PartDefinition p_sapling = p_back.addOrReplaceChild("sapling", CubeListBuilder.create()
                        .texOffs(223, 81).mirror(false).addBox(-0.7F, -8F, -0.7F, 1.4F, 8F, 1.4F),
                PartPose.offsetAndRotation(2.5F, -12.5F, 0.5F, -0.15F, 0F, -0.2F));
        p_sapling.addOrReplaceChild("sapling_leaves", CubeListBuilder.create()
                        .texOffs(192, 67).mirror(false).addBox(-3.5F, -4F, -3.5F, 7F, 4.5F, 7F)
                        .texOffs(230, 104).mirror(false).addBox(-2.5F, -6F, -2.5F, 5F, 2.2F, 5F),
                PartPose.offsetAndRotation(0F, -8F, 0F, 0F, 0.6F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(221, 67).mirror(false).addBox(-4.5F, -4F, -4F, 9F, 7F, 5F),
                PartPose.offsetAndRotation(0F, -8F, -7F, -0.33F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(119, 28).mirror(false).addBox(-5.5F, -9F, -6F, 11F, 10F, 9F)
                        .texOffs(136, 123).mirror(false).addBox(-6.2F, -7.6F, -7.4F, 12.4F, 2.6F, 2.4F)
                        .texOffs(0, 131).mirror(false).addBox(-4.6F, -5.4F, -6.4F, 3.4F, 2.4F, 0.6F)
                        .texOffs(11, 131).mirror().addBox(1.2F, -5.4F, -6.4F, 3.4F, 2.4F, 0.6F)
                        .texOffs(152, 131).mirror(false).addBox(-4F, -5F, -6.5F, 2.2F, 1.4F, 0.2F)
                        .texOffs(161, 131).mirror().addBox(1.8F, -5F, -6.5F, 2.2F, 1.4F, 0.2F)
                        .texOffs(0, 114).mirror(false).addBox(-1.4F, -5.6F, -9F, 2.8F, 5F, 3F)
                        .texOffs(226, 123).mirror(false).addBox(-5.6F, -9.4F, -4F, 4F, 1F, 4F)
                        .texOffs(193, 93).mirror(false).addBox(-5F, -10F, -2F, 10F, 1.4F, 7F),
                PartPose.offsetAndRotation(0F, -1F, -3.6F, -0.248F, 0F, 0F));
        p_head.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(170, 131).mirror(false).addBox(-1.24F, 0F, -0.24F, 2.48F, 1.68F, 0.48F),
                PartPose.offsetAndRotation(-2.9F, -5.14F, -6.4F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(179, 131).mirror(false).addBox(-1.24F, 0F, -0.24F, 2.48F, 1.68F, 0.48F),
                PartPose.offsetAndRotation(2.9F, -5.14F, -6.4F, 0F, 0F, 0F));
        PartDefinition p_left_horn = p_head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(228, 93).mirror(false).addBox(-1.2F, -6F, -1.2F, 2.4F, 6F, 2.4F),
                PartPose.offsetAndRotation(4.6F, -8F, -3F, -0.7F, 0.3F, 0.5F));
        PartDefinition p_left_horn_2 = p_left_horn.addOrReplaceChild("left_horn_2", CubeListBuilder.create()
                        .texOffs(158, 114).mirror(false).addBox(-0.9F, -5F, -0.9F, 1.8F, 5F, 1.8F),
                PartPose.offsetAndRotation(0F, -5.6F, 0F, -0.8F, 0F, -0.3F));
        p_left_horn_2.addOrReplaceChild("left_horn_3", CubeListBuilder.create()
                        .texOffs(169, 123).mirror(false).addBox(-0.6F, -4F, -0.6F, 1.2F, 4F, 1.2F),
                PartPose.offsetAndRotation(0F, -4.6F, 0F, -0.6F, 0F, 0.4F));
        p_left_horn_2.addOrReplaceChild("left_horn_fork", CubeListBuilder.create()
                        .texOffs(22, 131).mirror(false).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(0F, -2F, 0F, 0.6F, 0F, 0.9F));
        PartDefinition p_right_horn = p_head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(241, 93).mirror().addBox(-1.2F, -6F, -1.2F, 2.4F, 6F, 2.4F),
                PartPose.offsetAndRotation(-4.6F, -8F, -3F, -0.7F, -0.3F, -0.5F));
        PartDefinition p_right_horn_2 = p_right_horn.addOrReplaceChild("right_horn_2", CubeListBuilder.create()
                        .texOffs(167, 114).mirror().addBox(-0.9F, -5F, -0.9F, 1.8F, 5F, 1.8F),
                PartPose.offsetAndRotation(0F, -5.6F, 0F, -0.8F, 0F, 0.3F));
        p_right_horn_2.addOrReplaceChild("right_horn_3", CubeListBuilder.create()
                        .texOffs(178, 123).mirror().addBox(-0.6F, -4F, -0.6F, 1.2F, 4F, 1.2F),
                PartPose.offsetAndRotation(0F, -4.6F, 0F, -0.6F, 0F, -0.4F));
        p_right_horn_2.addOrReplaceChild("right_horn_fork", CubeListBuilder.create()
                        .texOffs(27, 131).mirror().addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(0F, -2F, 0F, 0.6F, 0F, -0.9F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 93).mirror(false).addBox(-4.8F, 0F, -6.4F, 9.6F, 3F, 7F)
                        .texOffs(188, 131).mirror(false).addBox(-3.6F, -0.2F, -6.5F, 7.2F, 0.8F, 0.4F),
                PartPose.offsetAndRotation(0F, 0.6F, -2F, 0F, 0F, 0F));
        PartDefinition p_beard = p_jaw.addOrReplaceChild("beard", CubeListBuilder.create()
                        .texOffs(176, 114).mirror(false).addBox(-4F, 0F, -1.2F, 8F, 4F, 2.4F),
                PartPose.offsetAndRotation(0F, 3F, -4.5F, 0.12F, 0F, 0F));
        PartDefinition p_beard_2 = p_beard.addOrReplaceChild("beard_2", CubeListBuilder.create()
                        .texOffs(199, 114).mirror(false).addBox(-3.2F, 0F, -1.2F, 6.4F, 4F, 2.4F),
                PartPose.offsetAndRotation(0F, 3.6F, 0F, 0.08F, 0F, 0F));
        p_beard_2.addOrReplaceChild("beard_3", CubeListBuilder.create()
                        .texOffs(220, 114).mirror(false).addBox(-2.2F, 0F, -1.2F, 4.4F, 3.6F, 2.4F),
                PartPose.offsetAndRotation(0F, 3.6F, 0F, 0.08F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(138, 0).mirror(false).addBox(-4F, -3F, -4F, 8F, 15F, 8F)
                        .texOffs(0, 67).mirror(false).addBox(-4.4F, -3.6F, -4.4F, 8.8F, 4F, 8.8F)
                        .texOffs(93, 81).mirror(false).addBox(-4.3F, 5F, -2F, 0.6F, 8F, 3F),
                PartPose.offsetAndRotation(12F, -9F, -1F, -0.6F, 0F, -0.14F));
        p_left_arm.addOrReplaceChild("left_moss_0", CubeListBuilder.create()
                        .texOffs(13, 114).mirror(false).addBox(-1F, 0F, -0.6F, 2F, 6F, 1.2F),
                PartPose.offsetAndRotation(3F, 12F, -2F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("left_moss_1", CubeListBuilder.create()
                        .texOffs(237, 114).mirror(false).addBox(-1F, 0F, -0.6F, 2F, 5F, 1.2F),
                PartPose.offsetAndRotation(3F, 12F, 2F, 0F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(61, 28).mirror(false).addBox(-3.4F, 0F, -3.4F, 6.8F, 13F, 6.8F)
                        .texOffs(102, 81).mirror(false).addBox(-3.8F, 6F, -3.8F, 7.6F, 2.4F, 7.6F),
                PartPose.offsetAndRotation(0F, 13.6F, 0F, -0.25F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(73, 49).mirror(false).addBox(-4.2F, 0F, -4.2F, 8.4F, 6F, 8.4F)
                        .texOffs(0, 104).mirror(false).addBox(-3.4F, 5.6F, -3.6F, 6.8F, 1.6F, 6.8F)
                        .texOffs(32, 131).mirror(false).addBox(-4.6F, 1F, -1F, 9.2F, 1.6F, 2F)
                        .texOffs(22, 114).mirror(false).addBox(-3F, -0.6F, -3F, 6F, 1.2F, 6F),
                PartPose.offsetAndRotation(0F, 12.6F, 0F, 0F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_0", CubeListBuilder.create()
                        .texOffs(246, 114).mirror(false).addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(-2.8F, 1F, -4F, 0.6F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_1", CubeListBuilder.create()
                        .texOffs(0, 123).mirror(false).addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(-0.9F, 1F, -4F, 0.6F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_2", CubeListBuilder.create()
                        .texOffs(9, 123).mirror(false).addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(1F, 1F, -4F, 0.6F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_3", CubeListBuilder.create()
                        .texOffs(18, 123).mirror(false).addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(2.9F, 1F, -4F, 0.6F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(171, 0).mirror().addBox(-4F, -3F, -4F, 8F, 15F, 8F)
                        .texOffs(37, 67).mirror().addBox(-4.4F, -3.6F, -4.4F, 8.8F, 4F, 8.8F)
                        .texOffs(135, 81).mirror().addBox(-4.3F, 5F, -2F, 0.6F, 8F, 3F),
                PartPose.offsetAndRotation(-12F, -9F, -1F, -0.6F, 0F, 0.14F));
        p_right_arm.addOrReplaceChild("right_moss_0", CubeListBuilder.create()
                        .texOffs(47, 114).mirror().addBox(-1F, 0F, -0.6F, 2F, 6F, 1.2F),
                PartPose.offsetAndRotation(-3F, 12F, -2F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_moss_1", CubeListBuilder.create()
                        .texOffs(27, 123).mirror().addBox(-1F, 0F, -0.6F, 2F, 5F, 1.2F),
                PartPose.offsetAndRotation(-3F, 12F, 2F, 0F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(90, 28).mirror().addBox(-3.4F, 0F, -3.4F, 6.8F, 13F, 6.8F)
                        .texOffs(144, 81).mirror().addBox(-3.8F, 6F, -3.8F, 7.6F, 2.4F, 7.6F),
                PartPose.offsetAndRotation(0F, 13.6F, 0F, -0.25F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(110, 49).mirror().addBox(-4.2F, 0F, -4.2F, 8.4F, 6F, 8.4F)
                        .texOffs(29, 104).mirror().addBox(-3.4F, 5.6F, -3.6F, 6.8F, 1.6F, 6.8F)
                        .texOffs(57, 131).mirror().addBox(-4.6F, 1F, -1F, 9.2F, 1.6F, 2F)
                        .texOffs(56, 114).mirror().addBox(-3F, -0.6F, -3F, 6F, 1.2F, 6F),
                PartPose.offsetAndRotation(0F, 12.6F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_0", CubeListBuilder.create()
                        .texOffs(36, 123).mirror().addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(-2.8F, 1F, -4F, 0.6F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_1", CubeListBuilder.create()
                        .texOffs(45, 123).mirror().addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(-0.9F, 1F, -4F, 0.6F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_2", CubeListBuilder.create()
                        .texOffs(54, 123).mirror().addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(1F, 1F, -4F, 0.6F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_3", CubeListBuilder.create()
                        .texOffs(63, 123).mirror().addBox(-0.7F, 0F, -0.9F, 1.4F, 4.6F, 1.4F),
                PartPose.offsetAndRotation(2.9F, 1F, -4F, 0.6F, 0F, 0F));
        p_torso.addOrReplaceChild("back_moss_0", CubeListBuilder.create()
                        .texOffs(72, 123).mirror(false).addBox(-1.4F, 0F, -0.6F, 2.8F, 5F, 1.2F),
                PartPose.offsetAndRotation(-7F, -1F, 7F, -0.4F, 0F, 0F));
        p_torso.addOrReplaceChild("back_moss_1", CubeListBuilder.create()
                        .texOffs(58, 104).mirror(false).addBox(-1.4F, 0F, -0.6F, 2.8F, 7F, 1.2F),
                PartPose.offsetAndRotation(-2.5F, -1F, 7F, -0.4F, 0F, 0F));
        p_torso.addOrReplaceChild("back_moss_2", CubeListBuilder.create()
                        .texOffs(83, 123).mirror(false).addBox(-1.4F, 0F, -0.6F, 2.8F, 5F, 1.2F),
                PartPose.offsetAndRotation(2.5F, -1F, 7F, -0.4F, 0F, 0F));
        p_torso.addOrReplaceChild("back_moss_3", CubeListBuilder.create()
                        .texOffs(69, 104).mirror(false).addBox(-1.4F, 0F, -0.6F, 2.8F, 7F, 1.2F),
                PartPose.offsetAndRotation(7F, -1F, 7F, -0.4F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
        // GENERATED-END
    }

    @Override
    public void setupAnim(OldMossbackEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);

        // ---- slow, old breathing: the whole back heaves
        float breath = CreatureLife.breath(entity, ageInTicks);
        chest.xRot += breath * 0.025F;
        jaw.xRot += Math.max(0F, breath) * 0.05F;

        // ---- he walks like a great ape, swinging the boulder fists forward with each stride
        walk(limbSwing, amt, 0.4F, 0.45F);
        float c = Mth.cos(limbSwing * 0.4F);
        leftForearm.xRot -= Math.max(0F, -c) * 0.3F * amt;
        rightForearm.xRot -= Math.max(0F, c) * 0.3F * amt;

        // ---- look
        float yaw = netHeadYaw * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.35F;
        head.yRot += yaw * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        if (entity.isAggressive()) {
            hips.y += 1.2F;
            leftArm.zRot -= 0.12F;
            rightArm.zRot += 0.12F;
        }

        // ---- secondary motion
        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.06F, 0.87F);
        for (int i = 0; i < beard.length; i++) {
            float lag = 0.4F + i * 0.25F;
            beard[i].zRot += st.swing * lag + Mth.sin(ageInTicks * 0.08F - i * 0.8F) * 0.04F;
            beard[i].xRot += st.sag * 0.3F * lag - amt * 0.15F * (i + 1) * 0.5F;
        }
        for (int i = 0; i < 4; i++) {
            armMoss[i].zRot += st.swing * 0.5F + Mth.sin(ageInTicks * 0.09F + i) * 0.06F;
            armMoss[i].xRot += st.sag * 0.4F + amt * 0.3F;
            backMoss[i].zRot += st.swing * 0.4F;
            backMoss[i].xRot += st.sag * 0.3F + amt * 0.3F + Mth.sin(ageInTicks * 0.07F + i * 1.3F) * 0.05F;
        }
        sapling.zRot += st.swing * 0.25F + Mth.sin(ageInTicks * 0.06F) * 0.04F;
        sapling.xRot += st.sag * 0.2F;
        saplingLeaves.zRot += st.swing * 0.3F + Mth.sin(ageInTicks * 0.13F) * 0.05F;

        TreantPoses.apply(this, entity, ageInTicks, 1F);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
