package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.RootwalkerEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Rootwalker (DESIGN-DOCUMENT §22f): a walking tree built in {@code tools/mobs/treant.py} (edit there and
 * re-run; it rewrites the GENERATED block and the texture). Asleep it stands still with its arms raised as
 * branches and only its leaves stir in the wind; when it wakes the arms come down over about two seconds
 * and its eye hollows light up ({@link RootwalkerRenderer}). Leaves, sprigs and hanging moss lag behind
 * turns ({@link SecondaryMotion}). Attack poses are in {@link TreantPoses}.
 */
public class RootwalkerModel extends TreantModel<RootwalkerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("rootwalker"), "main");

    /** 0 = a tree, 1 = fully awake; eased per entity so waking is a motion, not a snap. */
    private static final Map<RootwalkerEntity, float[]> WAKE = new WeakHashMap<>();

    final ModelPart crown;
    final ModelPart[] branches = new ModelPart[4];
    final ModelPart[] leaves = new ModelPart[4];
    final ModelPart[] moss = new ModelPart[4];
    final ModelPart leftSprig, rightSprig;
    final ModelPart[] fingers = new ModelPart[10];

    public RootwalkerModel(ModelPart root) {
        super(root, root.getChild("hips").getChild("torso").getChild("chest").getChild("head"));
        crown = chest.getChild("crown");
        for (int i = 0; i < 4; i++) {
            branches[i] = crown.getChild("branch_" + i);
            leaves[i] = branches[i].getChild("leaves_" + i);
        }
        moss[0] = leftArm.getChild("left_moss_0");
        moss[1] = leftArm.getChild("left_moss_1");
        moss[2] = rightArm.getChild("right_moss_0");
        moss[3] = rightArm.getChild("right_moss_1");
        leftSprig = leftArm.getChild("left_sprig");
        rightSprig = rightArm.getChild("right_sprig");
        for (int f = 0; f < 5; f++) {
            fingers[f] = leftHand.getChild("left_finger_" + f);
            fingers[5 + f] = rightHand.getChild("right_finger_" + f);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/treant.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-5.5F, -3F, -4F, 11F, 6F, 8F)
                        .texOffs(202, 22).mirror(false).addBox(-6F, -3.4F, -4.4F, 7F, 2F, 8.8F)
                        .texOffs(113, 37).mirror(false).addBox(-6.6F, 0.8F, -3F, 1.6F, 4F, 5F)
                        .texOffs(0, 49).mirror().addBox(5F, 0.8F, -2F, 1.6F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 7F, 0.5F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(160, 0).mirror(false).addBox(-2.6F, -1F, -2.6F, 5.2F, 8.6F, 5.2F)
                        .texOffs(13, 49).mirror(false).addBox(-2.9F, 0.5F, 1F, 5.8F, 6F, 2F),
                PartPose.offsetAndRotation(3.4F, 2F, 0F, -0.12F, 0F, -0.06F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(89, 22).mirror(false).addBox(-2.2F, 0F, -2.2F, 4.4F, 7.4F, 4.4F)
                        .texOffs(170, 49).mirror(false).addBox(-2.5F, 0.2F, -2.5F, 5F, 1.6F, 5F),
                PartPose.offsetAndRotation(0F, 7.8F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(128, 37).mirror(false).addBox(-2.6F, 0F, -2.6F, 5.2F, 2.4F, 5.2F),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0.06F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_0", CubeListBuilder.create()
                        .texOffs(191, 49).mirror(false).addBox(-0.9F, -0.4F, -7.4F, 1.8F, 1.6F, 5F)
                        .texOffs(72, 73).mirror(false).addBox(-0.6F, 0.2F, -7.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_1", CubeListBuilder.create()
                        .texOffs(229, 58).mirror(false).addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(79, 73).mirror(false).addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0.7F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_2", CubeListBuilder.create()
                        .texOffs(242, 58).mirror(false).addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(86, 73).mirror(false).addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, -0.7F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_3", CubeListBuilder.create()
                        .texOffs(0, 66).mirror(false).addBox(-0.9F, -0.4F, -5.8F, 1.8F, 1.6F, 3.4F)
                        .texOffs(93, 73).mirror(false).addBox(-0.6F, 0.2F, -6.2F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 3.14F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(185, 0).mirror().addBox(-2.6F, -1F, -2.6F, 5.2F, 8.6F, 5.2F)
                        .texOffs(30, 49).mirror().addBox(-2.9F, 0.5F, 1F, 5.8F, 6F, 2F),
                PartPose.offsetAndRotation(-3.4F, 2F, 0F, -0.12F, 0F, 0.06F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(110, 22).mirror().addBox(-2.2F, 0F, -2.2F, 4.4F, 7.4F, 4.4F)
                        .texOffs(206, 49).mirror().addBox(-2.5F, 0.2F, -2.5F, 5F, 1.6F, 5F),
                PartPose.offsetAndRotation(0F, 7.8F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(153, 37).mirror().addBox(-2.6F, 0F, -2.6F, 5.2F, 2.4F, 5.2F),
                PartPose.offsetAndRotation(0F, 6.8F, 0F, -0.06F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_0", CubeListBuilder.create()
                        .texOffs(227, 49).mirror().addBox(-0.9F, -0.4F, -7.4F, 1.8F, 1.6F, 5F)
                        .texOffs(100, 73).mirror().addBox(-0.6F, 0.2F, -7.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_1", CubeListBuilder.create()
                        .texOffs(13, 66).mirror().addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(107, 73).mirror().addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, -0.7F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_2", CubeListBuilder.create()
                        .texOffs(26, 66).mirror().addBox(-0.9F, -0.4F, -6.4F, 1.8F, 1.6F, 4F)
                        .texOffs(114, 73).mirror().addBox(-0.6F, 0.2F, -6.8F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 0.7F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_3", CubeListBuilder.create()
                        .texOffs(39, 66).mirror().addBox(-0.9F, -0.4F, -5.8F, 1.8F, 1.6F, 3.4F)
                        .texOffs(121, 73).mirror().addBox(-0.6F, 0.2F, -6.2F, 1.2F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.2F, 0F, 0.12F, 3.14F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(47, 0).mirror(false).addBox(-5F, -12F, -4F, 10F, 12F, 8F)
                        .texOffs(131, 22).mirror(false).addBox(-5.3F, -11F, -1F, 0.6F, 10F, 2F)
                        .texOffs(58, 37).mirror().addBox(4.7F, -9F, -2F, 0.6F, 8F, 2F)
                        .texOffs(109, 66).mirror(false).addBox(-5.3F, -4F, -4.3F, 4F, 3F, 2F),
                PartPose.offsetAndRotation(0F, -2.6F, 0F, 0.08F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-6.5F, -11F, -4.8F, 13F, 11F, 9.6F)
                        .texOffs(138, 22).mirror(false).addBox(-6.8F, -9.5F, -2.2F, 0.6F, 9F, 2.4F)
                        .texOffs(147, 22).mirror().addBox(6.2F, -10.5F, 0.6F, 0.6F, 9F, 2.4F)
                        .texOffs(9, 73).mirror(false).addBox(-2F, -2F, 4.6F, 4F, 2F, 0.6F),
                PartPose.offsetAndRotation(0F, -11.5F, 0F, 0.06F, 0F, 0F));
        PartDefinition p_head = p_chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(203, 66).mirror(false).addBox(-5F, -3.2F, -1.4F, 10F, 1.8F, 1.6F)
                        .texOffs(228, 66).mirror(false).addBox(-4F, -1.6F, -0.6F, 2.8F, 2.2F, 0.8F)
                        .texOffs(237, 66).mirror().addBox(1.2F, -1.6F, -0.6F, 2.8F, 2.2F, 0.8F)
                        .texOffs(20, 73).mirror(false).addBox(-3.4F, -1.1F, -0.7F, 1.6F, 1.2F, 0.2F)
                        .texOffs(27, 73).mirror().addBox(1.8F, -1.1F, -0.7F, 1.6F, 1.2F, 0.2F)
                        .texOffs(242, 49).mirror(false).addBox(-0.9F, -2F, -2.2F, 1.8F, 4.2F, 1.8F)
                        .texOffs(34, 73).mirror(false).addBox(-1.1F, 1.8F, -2.6F, 2.2F, 1F, 1.2F),
                PartPose.offsetAndRotation(0F, -6F, -4.8F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(128, 73).mirror(false).addBox(-2.6F, 0F, -0.5F, 5.2F, 1F, 0.6F)
                        .texOffs(122, 66).mirror(false).addBox(-3.2F, 1F, -1F, 6.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(0F, 3.6F, -0.2F, 0F, 0F, 0F));
        PartDefinition p_crown = p_chest.addOrReplaceChild("crown", CubeListBuilder.create()
                        .texOffs(65, 37).mirror(false).addBox(-4.4F, -2F, -3.6F, 8.8F, 2F, 7.2F)
                        .texOffs(47, 49).mirror(false).addBox(-4F, -2.05F, -3.2F, 8F, 0.1F, 6.4F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        PartDefinition p_branch_0 = p_crown.addOrReplaceChild("branch_0", CubeListBuilder.create()
                        .texOffs(39, 22).mirror(false).addBox(-1.1F, -11F, -1.1F, 2.2F, 11F, 2.2F),
                PartPose.offsetAndRotation(-3F, -1.5F, -1F, 0.1F, 0F, -1.05F));
        p_branch_0.addOrReplaceChild("twig_0", CubeListBuilder.create()
                        .texOffs(141, 66).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -6.6F, 0F, 0F, 0F, 0.945F));
        p_branch_0.addOrReplaceChild("leaves_0", CubeListBuilder.create()
                        .texOffs(156, 22).mirror(false).addBox(-4F, -2.8F, -4F, 8F, 3.6F, 8F)
                        .texOffs(0, 58).mirror(false).addBox(-2.5F, -4.8F, -2.5F, 5F, 2F, 5F)
                        .texOffs(78, 49).mirror(false).addBox(-3F, 0.8F, -3F, 6F, 1.4F, 6F),
                PartPose.offsetAndRotation(0F, -11F, 0F, -0.08F, 0F, 0.84F));
        PartDefinition p_branch_1 = p_crown.addOrReplaceChild("branch_1", CubeListBuilder.create()
                        .texOffs(210, 0).mirror(false).addBox(-1.1F, -12F, -1.1F, 2.2F, 12F, 2.2F),
                PartPose.offsetAndRotation(3.2F, -1.5F, 0.5F, -0.15F, 0F, 1F));
        p_branch_1.addOrReplaceChild("twig_1", CubeListBuilder.create()
                        .texOffs(146, 66).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -7.2F, 0F, 0F, 0F, -0.9F));
        p_branch_1.addOrReplaceChild("leaves_1", CubeListBuilder.create()
                        .texOffs(52, 22).mirror(false).addBox(-4.5F, -3.15F, -4.5F, 9F, 4.05F, 9F)
                        .texOffs(103, 49).mirror(false).addBox(-3F, -5.15F, -3F, 6F, 2F, 6F)
                        .texOffs(178, 37).mirror(false).addBox(-3.5F, 0.9F, -3.5F, 7F, 1.4F, 7F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0.12F, 0.5F, -0.8F));
        PartDefinition p_branch_2 = p_crown.addOrReplaceChild("branch_2", CubeListBuilder.create()
                        .texOffs(189, 22).mirror(false).addBox(-1.1F, -9F, -1.1F, 2.2F, 9F, 2.2F),
                PartPose.offsetAndRotation(0.4F, -1.5F, 2.6F, -0.85F, 0F, 0.2F));
        p_branch_2.addOrReplaceChild("twig_2", CubeListBuilder.create()
                        .texOffs(151, 66).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -5.4F, 0F, 0F, 0F, -0.18F));
        p_branch_2.addOrReplaceChild("leaves_2", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-3.5F, -2.45F, -3.5F, 7F, 3.15F, 7F)
                        .texOffs(52, 66).mirror(false).addBox(-2F, -4.45F, -2F, 4F, 2F, 4F)
                        .texOffs(21, 58).mirror(false).addBox(-2.5F, 0.7F, -2.5F, 5F, 1.4F, 5F),
                PartPose.offsetAndRotation(0F, -9F, 0F, 0.68F, 1F, -0.16F));
        PartDefinition p_branch_3 = p_crown.addOrReplaceChild("branch_3", CubeListBuilder.create()
                        .texOffs(100, 37).mirror(false).addBox(-1.1F, -7F, -1.1F, 2.2F, 7F, 2.2F),
                PartPose.offsetAndRotation(-0.8F, -1.5F, -2F, 0.35F, 0F, -0.25F));
        p_branch_3.addOrReplaceChild("twig_3", CubeListBuilder.create()
                        .texOffs(156, 66).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, -4.2F, 0F, 0F, 0F, 0.225F));
        p_branch_3.addOrReplaceChild("leaves_3", CubeListBuilder.create()
                        .texOffs(29, 37).mirror(false).addBox(-3.5F, -2.45F, -3.5F, 7F, 3.15F, 7F)
                        .texOffs(69, 66).mirror(false).addBox(-2F, -4.45F, -2F, 4F, 2F, 4F)
                        .texOffs(42, 58).mirror(false).addBox(-2.5F, 0.7F, -2.5F, 5F, 1.4F, 5F),
                PartPose.offsetAndRotation(0F, -7F, 0F, -0.28F, 1.5F, 0.2F));
        p_chest.addOrReplaceChild("stub_0", CubeListBuilder.create()
                        .texOffs(86, 66).mirror(false).addBox(-0.8F, -4F, -0.8F, 1.6F, 4F, 1.6F)
                        .texOffs(45, 73).mirror(false).addBox(-0.7F, -4.1F, -0.7F, 1.4F, 0.1F, 1.4F),
                PartPose.offsetAndRotation(-6F, -9F, 1F, -0.3F, 0F, -1.1F));
        p_chest.addOrReplaceChild("stub_1", CubeListBuilder.create()
                        .texOffs(161, 66).mirror(false).addBox(-0.8F, -3F, -0.8F, 1.6F, 3F, 1.6F)
                        .texOffs(54, 73).mirror(false).addBox(-0.7F, -3.1F, -0.7F, 1.4F, 0.1F, 1.4F),
                PartPose.offsetAndRotation(6F, -7F, -1.5F, 0.4F, 0F, 1.2F));
        p_chest.addOrReplaceChild("stub_2", CubeListBuilder.create()
                        .texOffs(170, 66).mirror(false).addBox(-0.8F, -3F, -0.8F, 1.6F, 3F, 1.6F)
                        .texOffs(63, 73).mirror(false).addBox(-0.7F, -3.1F, -0.7F, 1.4F, 0.1F, 1.4F),
                PartPose.offsetAndRotation(-4.5F, -3F, 4.5F, -1.2F, 0F, -0.4F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(84, 0).mirror(false).addBox(-2.3F, -1.6F, -2.3F, 4.6F, 12.5F, 4.6F)
                        .texOffs(207, 37).mirror(false).addBox(-2.6F, -2F, -2.6F, 5.2F, 3F, 5.2F)
                        .texOffs(246, 66).mirror(false).addBox(-2.5F, 4F, -2.5F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(7.4F, -9F, 0F, -0.06F, 0F, -0.22F));
        p_left_arm.addOrReplaceChild("left_sprig", CubeListBuilder.create()
                        .texOffs(179, 66).mirror(false).addBox(-0.5F, -4F, -0.5F, 1F, 4F, 1F)
                        .texOffs(63, 58).mirror(false).addBox(-2F, -6.4F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(2F, 6F, 0F, 0F, 0F, 0.9F));
        p_left_arm.addOrReplaceChild("left_moss_0", CubeListBuilder.create()
                        .texOffs(95, 66).mirror(false).addBox(-0.8F, 0F, -0.5F, 1.6F, 5F, 1F),
                PartPose.offsetAndRotation(1.2F, 10.5F, -1F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("left_moss_1", CubeListBuilder.create()
                        .texOffs(184, 66).mirror(false).addBox(-0.8F, 0F, -0.5F, 1.6F, 4F, 1F),
                PartPose.offsetAndRotation(1.2F, 10.5F, 1.2F, 0F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(126, 0).mirror(false).addBox(-2F, 0F, -2F, 4F, 12F, 4F)
                        .texOffs(80, 58).mirror(false).addBox(-2.3F, 8F, -2.3F, 4.6F, 2F, 4.6F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, -0.22F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(128, 49).mirror(false).addBox(-2.2F, 0F, -2.2F, 4.4F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, 0F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_0", CubeListBuilder.create()
                        .texOffs(101, 58).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(143, 73).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(-1.4F, 2F, -1.2F, 0.35F, 0F, 0.15F));
        p_left_hand.addOrReplaceChild("left_finger_1", CubeListBuilder.create()
                        .texOffs(110, 58).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(148, 73).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0F, 2F, -1.5F, 0.45F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_2", CubeListBuilder.create()
                        .texOffs(119, 58).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(153, 73).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(1.4F, 2F, -1.2F, 0.35F, 0F, -0.15F));
        p_left_hand.addOrReplaceChild("left_finger_3", CubeListBuilder.create()
                        .texOffs(128, 58).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(158, 73).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(-1.8F, 2F, 0.8F, -0.2F, 0F, 0.5F));
        p_left_hand.addOrReplaceChild("left_finger_4", CubeListBuilder.create()
                        .texOffs(137, 58).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(163, 73).mirror(false).addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0.4F, 2F, 1.4F, -0.35F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(105, 0).mirror().addBox(-2.3F, -1.6F, -2.3F, 4.6F, 12.5F, 4.6F)
                        .texOffs(232, 37).mirror().addBox(-2.6F, -2F, -2.6F, 5.2F, 3F, 5.2F)
                        .texOffs(0, 73).mirror().addBox(-2.5F, 4F, 0.5F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-7.4F, -9F, 0F, -0.06F, 0F, 0.22F));
        p_right_arm.addOrReplaceChild("right_sprig", CubeListBuilder.create()
                        .texOffs(191, 66).mirror().addBox(-0.5F, -4F, -0.5F, 1F, 4F, 1F)
                        .texOffs(146, 58).mirror().addBox(-2F, -6.4F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(-2F, 6F, 0F, 0F, 0F, -0.9F));
        p_right_arm.addOrReplaceChild("right_moss_0", CubeListBuilder.create()
                        .texOffs(102, 66).mirror().addBox(-0.8F, 0F, -0.5F, 1.6F, 5F, 1F),
                PartPose.offsetAndRotation(-1.2F, 10.5F, -1F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_moss_1", CubeListBuilder.create()
                        .texOffs(196, 66).mirror().addBox(-0.8F, 0F, -0.5F, 1.6F, 4F, 1F),
                PartPose.offsetAndRotation(-1.2F, 10.5F, 1.2F, 0F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(143, 0).mirror().addBox(-2F, 0F, -2F, 4F, 12F, 4F)
                        .texOffs(163, 58).mirror().addBox(-2.3F, 8F, -2.3F, 4.6F, 2F, 4.6F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, -0.22F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(149, 49).mirror().addBox(-2.2F, 0F, -2.2F, 4.4F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(0F, 11.5F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_0", CubeListBuilder.create()
                        .texOffs(184, 58).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(168, 73).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(-1.4F, 2F, -1.2F, 0.35F, 0F, 0.15F));
        p_right_hand.addOrReplaceChild("right_finger_1", CubeListBuilder.create()
                        .texOffs(193, 58).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(173, 73).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0F, 2F, -1.5F, 0.45F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_2", CubeListBuilder.create()
                        .texOffs(202, 58).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(178, 73).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(1.4F, 2F, -1.2F, 0.35F, 0F, -0.15F));
        p_right_hand.addOrReplaceChild("right_finger_3", CubeListBuilder.create()
                        .texOffs(211, 58).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(183, 73).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(1.8F, 2F, 0.8F, -0.2F, 0F, -0.5F));
        p_right_hand.addOrReplaceChild("right_finger_4", CubeListBuilder.create()
                        .texOffs(220, 58).mirror().addBox(-0.55F, 0F, -0.55F, 1.1F, 5F, 1.1F)
                        .texOffs(188, 73).mirror().addBox(-0.4F, 5F, -0.4F, 0.8F, 1F, 0.8F),
                PartPose.offsetAndRotation(0.4F, 2F, 1.4F, -0.35F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    /** How awake the model looks right now (0..1); the renderer uses it to fade the eye glow. */
    static float wake(RootwalkerEntity entity) {
        float[] w = WAKE.get(entity);
        return w == null ? (entity.isAwake() ? 1F : 0F) : w[0];
    }

    @Override
    public void setupAnim(RootwalkerEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float[] w = WAKE.computeIfAbsent(entity, e -> new float[] {e.isAwake() ? 1F : 0F, ageInTicks});
        float dt = Mth.clamp(ageInTicks - w[1], 0F, 5F);
        w[1] = ageInTicks;
        w[0] = Mth.clamp(w[0] + (entity.isAwake() ? 0.025F : -0.015F) * dt, 0F, 1F);
        float awake = w[0] * w[0] * (3F - 2F * w[0]);
        float tree = 1F - awake;
        float amt = Math.min(1.0F, limbSwingAmount) * awake;

        // ---- wind in the leaves, always
        float wind = Mth.sin(ageInTicks * 0.05F);
        for (int i = 0; i < 4; i++) {
            float g = Mth.sin(ageInTicks * 0.11F + i * 1.9F);
            branches[i].zRot += (wind * 0.04F + g * 0.02F);
            leaves[i].xRot += g * 0.05F;
            leaves[i].zRot += wind * 0.05F;
        }

        // ---- asleep: arms raised as branches, fingers spread like twigs, perfectly still otherwise
        leftArm.xRot += -2.75F * tree;
        rightArm.xRot += -2.55F * tree;
        leftArm.zRot += -0.45F * tree;
        rightArm.zRot += 0.55F * tree;
        leftForearm.xRot += 0.35F * tree;
        rightForearm.xRot += 0.45F * tree;
        leftForearm.zRot += -0.4F * tree;
        rightForearm.zRot += 0.35F * tree;
        leftArm.zRot += wind * 0.02F * tree;
        rightArm.zRot -= wind * 0.02F * tree;
        for (ModelPart f : fingers) {
            f.xRot *= 1F + tree;   // spread out
        }

        // ---- awake: breathing creak, heavy walk, look
        chest.xRot += Mth.sin(ageInTicks * 0.06F) * 0.02F * awake;
        walk(limbSwing, amt, 0.45F, 0.55F);
        chest.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.25F * awake;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.2F * awake;
        if (entity.isAggressive()) {
            hips.y += 1.0F * awake;
            leftArm.xRot -= 0.3F * awake;
            rightArm.xRot -= 0.3F * awake;
            leftArm.zRot -= 0.15F * awake;
            rightArm.zRot += 0.15F * awake;
        }

        // ---- secondary motion: leaves, sprigs and moss trail the trunk
        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.07F, 0.86F);
        for (int i = 0; i < 4; i++) {
            leaves[i].zRot += st.swing * 0.35F;
            leaves[i].xRot += st.sag * 0.3F;
            branches[i].zRot += st.swing * 0.12F;
        }
        for (int i = 0; i < moss.length; i++) {
            moss[i].zRot += st.swing * 0.5F + Mth.sin(ageInTicks * 0.1F + i) * 0.06F;
            moss[i].xRot += st.sag * 0.4F + amt * 0.4F;
        }
        leftSprig.zRot += st.swing * 0.3F;
        rightSprig.zRot += st.swing * 0.3F;

        if (awake > 0.01F) TreantPoses.apply(this, entity, ageInTicks, awake);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
