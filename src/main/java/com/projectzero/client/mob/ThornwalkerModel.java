package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.ThornwalkerEntity;
import net.minecraft.client.model.HierarchicalModel;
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
 * Thornwalker (DESIGN-DOCUMENT §22f), built in {@code tools/mobs/plants.py}. Rooted, it squats low with its
 * roots spread into the ground and its whip-arms wrapped round its trunk, a thicket of thorns. Uprooted, it
 * stands and stalks on its root legs, the whips trailing and curling behind it ({@link SecondaryMotion}).
 * Thorn Slam rears both whips overhead and brings them down; Root Lash draws the right whip back across the
 * body and lashes it round flat.
 */
public class ThornwalkerModel extends HierarchicalModel<ThornwalkerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("thornwalker"), "main");

    private static final Map<ThornwalkerEntity, float[]> UPROOT = new WeakHashMap<>();

    final ModelPart root, hips, torso, chest, head;
    final ModelPart leftArm, rightArm, leftThigh, rightThigh, leftShin, rightShin;
    final ModelPart[] leftWhip = new ModelPart[3];
    final ModelPart[] rightWhip = new ModelPart[3];

    public ThornwalkerModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        chest = torso.getChild("chest");
        head = chest.getChild("head");
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftThigh = hips.getChild("left_thigh");
        rightThigh = hips.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
        ModelPart l = leftArm, r = rightArm;
        for (int i = 0; i < 3; i++) {
            l = l.getChild("left_whip_" + i);
            r = r.getChild("right_whip_" + i);
            leftWhip[i] = l;
            rightWhip[i] = r;
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 43).mirror(false).addBox(-3.48F, -1.93F, -2.71F, 6.96F, 3.87F, 5.41F),
                PartPose.offsetAndRotation(0F, 9.5F, 0.48F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(0, 17).mirror(false).addBox(-1.55F, -0.48F, -1.55F, 3.09F, 7.74F, 3.09F)
                        .texOffs(45, 54).mirror(false).addBox(-1.84F, 1.93F, 0.58F, 1.16F, 3.87F, 1.35F),
                PartPose.offsetAndRotation(2.22F, 1.45F, 0F, -0.2F, 0F, -0.1F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(26, 30).mirror(false).addBox(-1.26F, 0F, -1.26F, 2.51F, 7.16F, 2.51F),
                PartPose.offsetAndRotation(0F, 7.16F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-1.55F, 0F, -1.55F, 3.09F, 1.16F, 3.09F),
                PartPose.offsetAndRotation(0F, 6.77F, 0F, -0.15F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_0", CubeListBuilder.create()
                        .texOffs(18, 71).mirror(false).addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_1", CubeListBuilder.create()
                        .texOffs(29, 71).mirror(false).addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, 0.8F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_2", CubeListBuilder.create()
                        .texOffs(40, 71).mirror(false).addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, -0.8F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_3", CubeListBuilder.create()
                        .texOffs(51, 71).mirror(false).addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, 3.14F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(17, 17).mirror().addBox(-1.55F, -0.48F, -1.55F, 3.09F, 7.74F, 3.09F)
                        .texOffs(17, 64).mirror().addBox(-1.84F, 1.93F, 0.58F, 1.16F, 3.87F, 1.35F),
                PartPose.offsetAndRotation(-2.22F, 1.45F, 0F, -0.2F, 0F, 0.1F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(39, 30).mirror().addBox(-1.26F, 0F, -1.26F, 2.51F, 7.16F, 2.51F),
                PartPose.offsetAndRotation(0F, 7.16F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(26, 64).mirror().addBox(-1.55F, 0F, -1.55F, 3.09F, 1.16F, 3.09F),
                PartPose.offsetAndRotation(0F, 6.77F, 0F, -0.15F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_0", CubeListBuilder.create()
                        .texOffs(0, 78).mirror().addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_1", CubeListBuilder.create()
                        .texOffs(11, 78).mirror().addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, -0.8F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_2", CubeListBuilder.create()
                        .texOffs(22, 78).mirror().addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, 0.8F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_3", CubeListBuilder.create()
                        .texOffs(33, 78).mirror().addBox(-0.48F, -0.39F, -4.25F, 0.97F, 0.97F, 3.48F),
                PartPose.offsetAndRotation(0F, 0.58F, 0F, 0.1F, 3.14F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.09F, -9.67F, -2.51F, 6.19F, 9.67F, 5.03F)
                        .texOffs(43, 64).mirror(false).addBox(-1.93F, -10.64F, -1.55F, 3.87F, 1.93F, 3.09F),
                PartPose.offsetAndRotation(0F, -1.93F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(27, 0).mirror(false).addBox(-4.25F, -7.74F, -2.9F, 8.51F, 7.74F, 5.8F),
                PartPose.offsetAndRotation(0F, -9.67F, 0F, 0.12F, 0F, -0.08F));
        PartDefinition p_head = p_chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(34, 17).mirror(false).addBox(-2.71F, -4.83F, -2.9F, 5.41F, 5.22F, 5.22F)
                        .texOffs(10, 98).mirror(false).addBox(-1.93F, -3.09F, -3F, 1.35F, 0.87F, 0.19F)
                        .texOffs(17, 98).mirror().addBox(0.58F, -3.09F, -3F, 1.35F, 0.87F, 0.19F)
                        .texOffs(24, 98).mirror(false).addBox(-2.9F, -3.87F, -3.29F, 5.8F, 0.77F, 0.77F),
                PartPose.offsetAndRotation(0F, -7.74F, -0.58F, -0.25F, 0F, 0F));
        p_head.addOrReplaceChild("crown_0", CubeListBuilder.create()
                        .texOffs(18, 54).mirror(false).addBox(-0.58F, -5.8F, -0.58F, 1.16F, 5.8F, 1.16F)
                        .texOffs(18, 89).mirror(false).addBox(-0.34F, -6.96F, -0.34F, 0.68F, 1.35F, 0.68F),
                PartPose.offsetAndRotation(0F, -4.45F, 0F, -0.2F, 0F, 0F));
        p_head.addOrReplaceChild("crown_1", CubeListBuilder.create()
                        .texOffs(27, 54).mirror(false).addBox(-0.58F, -4.83F, -0.58F, 1.16F, 4.83F, 1.16F)
                        .texOffs(23, 89).mirror(false).addBox(-0.34F, -5.99F, -0.34F, 0.68F, 1.35F, 0.68F),
                PartPose.offsetAndRotation(-1.93F, -4.45F, 0.48F, -0.1F, 0F, -0.6F));
        p_head.addOrReplaceChild("crown_2", CubeListBuilder.create()
                        .texOffs(36, 54).mirror(false).addBox(-0.58F, -4.83F, -0.58F, 1.16F, 4.83F, 1.16F)
                        .texOffs(28, 89).mirror(false).addBox(-0.34F, -5.99F, -0.34F, 0.68F, 1.35F, 0.68F),
                PartPose.offsetAndRotation(1.93F, -4.45F, 0.48F, -0.1F, 0F, 0.6F));
        p_head.addOrReplaceChild("crown_3", CubeListBuilder.create()
                        .texOffs(0, 71).mirror(false).addBox(-0.58F, -3.87F, -0.58F, 1.16F, 3.87F, 1.16F)
                        .texOffs(33, 89).mirror(false).addBox(-0.34F, -5.03F, -0.34F, 0.68F, 1.35F, 0.68F),
                PartPose.offsetAndRotation(-0.97F, -4.45F, 1.93F, -0.8F, 0F, -0.3F));
        p_head.addOrReplaceChild("crown_4", CubeListBuilder.create()
                        .texOffs(9, 71).mirror(false).addBox(-0.58F, -3.87F, -0.58F, 1.16F, 3.87F, 1.16F)
                        .texOffs(38, 89).mirror(false).addBox(-0.34F, -5.03F, -0.34F, 0.68F, 1.35F, 0.68F),
                PartPose.offsetAndRotation(1.16F, -4.45F, 1.93F, -0.8F, 0F, 0.3F));
        p_chest.addOrReplaceChild("thorn_5", CubeListBuilder.create()
                        .texOffs(44, 78).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(43, 89).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(-4.25F, -4.83F, 0F, 0F, 0F, -1.1F));
        p_chest.addOrReplaceChild("thorn_6", CubeListBuilder.create()
                        .texOffs(53, 78).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(48, 89).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(4.25F, -2.9F, 0.97F, 0F, 0F, 1.1F));
        p_chest.addOrReplaceChild("thorn_7", CubeListBuilder.create()
                        .texOffs(0, 84).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(53, 89).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(-1.45F, -5.8F, -2.9F, 1.1F, 0F, 0F));
        p_chest.addOrReplaceChild("thorn_8", CubeListBuilder.create()
                        .texOffs(9, 84).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(58, 89).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(1.93F, -1.93F, -2.9F, 1F, 0F, 0.3F));
        p_chest.addOrReplaceChild("thorn_9", CubeListBuilder.create()
                        .texOffs(18, 84).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(0, 94).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(0F, -6.77F, 2.9F, -1.1F, 0F, 0F));
        p_chest.addOrReplaceChild("thorn_10", CubeListBuilder.create()
                        .texOffs(27, 84).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(5, 94).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(-2.9F, -0.97F, 2.9F, -1F, 0F, -0.5F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 30).mirror(false).addBox(-1.26F, -0.97F, -1.26F, 2.51F, 8.7F, 2.51F),
                PartPose.offsetAndRotation(4.64F, -6.29F, 0F, -0.25F, 0F, -0.15F));
        p_left_arm.addOrReplaceChild("left_arm_thorn", CubeListBuilder.create()
                        .texOffs(10, 94).mirror(false).addBox(-0.39F, -1.93F, -0.39F, 0.77F, 1.93F, 0.77F),
                PartPose.offsetAndRotation(1.26F, 3.87F, 0F, 0F, 0F, 1.1F));
        PartDefinition p_left_whip_0 = p_left_arm.addOrReplaceChild("left_whip_0", CubeListBuilder.create()
                        .texOffs(27, 43).mirror(false).addBox(-0.97F, 0F, -0.97F, 1.93F, 6.29F, 1.93F),
                PartPose.offsetAndRotation(0F, 8.32F, 0F, -0.15F, 0F, 0F));
        p_left_whip_0.addOrReplaceChild("left_whip_thorn_0", CubeListBuilder.create()
                        .texOffs(15, 94).mirror(false).addBox(-0.34F, -1.55F, -0.34F, 0.68F, 1.55F, 0.68F),
                PartPose.offsetAndRotation(0F, 2.9F, -0.97F, 1F, 0F, 0F));
        PartDefinition p_left_whip_1 = p_left_whip_0.addOrReplaceChild("left_whip_1", CubeListBuilder.create()
                        .texOffs(36, 43).mirror(false).addBox(-0.75F, 0F, -0.75F, 1.5F, 6.29F, 1.5F),
                PartPose.offsetAndRotation(0F, 6.09F, 0F, -0.15F, 0F, 0F));
        p_left_whip_1.addOrReplaceChild("left_whip_thorn_1", CubeListBuilder.create()
                        .texOffs(20, 94).mirror(false).addBox(-0.34F, -1.55F, -0.34F, 0.68F, 1.55F, 0.68F),
                PartPose.offsetAndRotation(0F, 2.9F, -0.75F, 1F, 0F, 0F));
        PartDefinition p_left_whip_2 = p_left_whip_1.addOrReplaceChild("left_whip_2", CubeListBuilder.create()
                        .texOffs(45, 43).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.06F, 6.29F, 1.06F),
                PartPose.offsetAndRotation(0F, 6.09F, 0F, -0.15F, 0F, 0F));
        p_left_whip_2.addOrReplaceChild("left_whip_thorn_2", CubeListBuilder.create()
                        .texOffs(25, 94).mirror(false).addBox(-0.34F, -1.55F, -0.34F, 0.68F, 1.55F, 0.68F),
                PartPose.offsetAndRotation(0F, 2.9F, -0.53F, 1F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(13, 30).mirror().addBox(-1.26F, -0.97F, -1.26F, 2.51F, 8.7F, 2.51F),
                PartPose.offsetAndRotation(-4.64F, -6.29F, 0F, -0.25F, 0F, 0.15F));
        p_right_arm.addOrReplaceChild("right_arm_thorn", CubeListBuilder.create()
                        .texOffs(30, 94).mirror().addBox(-0.39F, -1.93F, -0.39F, 0.77F, 1.93F, 0.77F),
                PartPose.offsetAndRotation(-1.26F, 3.87F, 0F, 0F, 0F, -1.1F));
        PartDefinition p_right_whip_0 = p_right_arm.addOrReplaceChild("right_whip_0", CubeListBuilder.create()
                        .texOffs(54, 43).mirror().addBox(-0.97F, 0F, -0.97F, 1.93F, 6.29F, 1.93F),
                PartPose.offsetAndRotation(0F, 8.32F, 0F, -0.15F, 0F, 0F));
        p_right_whip_0.addOrReplaceChild("right_whip_thorn_0", CubeListBuilder.create()
                        .texOffs(35, 94).mirror().addBox(-0.34F, -1.55F, -0.34F, 0.68F, 1.55F, 0.68F),
                PartPose.offsetAndRotation(0F, 2.9F, -0.97F, 1F, 0F, 0F));
        PartDefinition p_right_whip_1 = p_right_whip_0.addOrReplaceChild("right_whip_1", CubeListBuilder.create()
                        .texOffs(0, 54).mirror().addBox(-0.75F, 0F, -0.75F, 1.5F, 6.29F, 1.5F),
                PartPose.offsetAndRotation(0F, 6.09F, 0F, -0.15F, 0F, 0F));
        p_right_whip_1.addOrReplaceChild("right_whip_thorn_1", CubeListBuilder.create()
                        .texOffs(40, 94).mirror().addBox(-0.34F, -1.55F, -0.34F, 0.68F, 1.55F, 0.68F),
                PartPose.offsetAndRotation(0F, 2.9F, -0.75F, 1F, 0F, 0F));
        PartDefinition p_right_whip_2 = p_right_whip_1.addOrReplaceChild("right_whip_2", CubeListBuilder.create()
                        .texOffs(9, 54).mirror().addBox(-0.53F, 0F, -0.53F, 1.06F, 6.29F, 1.06F),
                PartPose.offsetAndRotation(0F, 6.09F, 0F, -0.15F, 0F, 0F));
        p_right_whip_2.addOrReplaceChild("right_whip_thorn_2", CubeListBuilder.create()
                        .texOffs(45, 94).mirror().addBox(-0.34F, -1.55F, -0.34F, 0.68F, 1.55F, 0.68F),
                PartPose.offsetAndRotation(0F, 2.9F, -0.53F, 1F, 0F, 0F));
        p_torso.addOrReplaceChild("thorn_0", CubeListBuilder.create()
                        .texOffs(36, 84).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(50, 94).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(-3.09F, -2.9F, 0F, 0F, 0F, -1.1F));
        p_torso.addOrReplaceChild("thorn_1", CubeListBuilder.create()
                        .texOffs(45, 84).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(55, 94).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(3.09F, -5.8F, -0.97F, 0F, 0F, 1.1F));
        p_torso.addOrReplaceChild("thorn_2", CubeListBuilder.create()
                        .texOffs(54, 84).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(60, 94).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(0F, -7.74F, -2.51F, 1.1F, 0F, 0F));
        p_torso.addOrReplaceChild("thorn_3", CubeListBuilder.create()
                        .texOffs(0, 89).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(0, 98).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(1.45F, -1.93F, 2.51F, -1.1F, 0F, 0F));
        p_torso.addOrReplaceChild("thorn_4", CubeListBuilder.create()
                        .texOffs(9, 89).mirror(false).addBox(-0.68F, -1.55F, -0.68F, 1.35F, 1.55F, 1.35F)
                        .texOffs(5, 98).mirror(false).addBox(-0.39F, -3.29F, -0.39F, 0.77F, 1.74F, 0.77F),
                PartPose.offsetAndRotation(-1.93F, -6.77F, 2.51F, -1F, 0F, -0.4F));
        return LayerDefinition.create(mesh, 64, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ThornwalkerEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float[] u = UPROOT.computeIfAbsent(entity, e -> new float[] {e.isUprooted() ? 1F : 0F, ageInTicks});
        float dt = Mth.clamp(ageInTicks - u[1], 0F, 5F);
        u[1] = ageInTicks;
        u[0] = Mth.clamp(u[0] + (entity.isUprooted() ? 0.05F : -0.03F) * dt, 0F, 1F);
        float up = u[0] * u[0] * (3F - 2F * u[0]);
        float rooted = 1F - up;

        // ---- rooted: squat into the ground, roots spread, whips wrapped round the trunk
        hips.y += 9.0F * rooted;
        leftThigh.zRot -= 1.25F * rooted;
        rightThigh.zRot += 1.25F * rooted;
        leftThigh.xRot -= 0.3F * rooted;
        rightThigh.xRot -= 0.3F * rooted;
        leftShin.xRot += 0.9F * rooted;
        rightShin.xRot += 0.9F * rooted;
        leftArm.xRot -= 0.5F * rooted;
        rightArm.xRot -= 0.5F * rooted;
        leftArm.yRot -= 0.6F * rooted;
        rightArm.yRot += 0.6F * rooted;
        for (int i = 0; i < 3; i++) {
            leftWhip[i].zRot += 0.5F * rooted;
            rightWhip[i].zRot -= 0.5F * rooted;
            leftWhip[i].xRot -= 0.3F * rooted;
            rightWhip[i].xRot -= 0.3F * rooted;
        }

        // ---- uprooted: a long, creeping stride with the trunk twisting
        float amt = Math.min(1F, limbSwingAmount) * up;
        float w = limbSwing * 0.5F;
        float c = Mth.cos(w);
        hips.y -= Math.abs(Mth.sin(w)) * 0.8F * amt;
        torso.yRot += c * 0.15F * amt;
        leftThigh.xRot += c * 0.7F * amt;
        rightThigh.xRot -= c * 0.7F * amt;
        leftShin.xRot += Math.max(0F, -Mth.sin(w)) * 0.8F * amt;
        rightShin.xRot += Math.max(0F, Mth.sin(w)) * 0.8F * amt;
        leftArm.xRot -= c * 0.4F * amt;
        rightArm.xRot += c * 0.4F * amt;
        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.6F * up;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F * up;

        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.1F, 0.8F);
        for (int i = 0; i < 3; i++) {
            float lag = (0.3F + i * 0.2F) * up;
            float idle = Mth.sin(ageInTicks * 0.1F - i * 0.9F) * 0.08F * up;
            leftWhip[i].zRot += st.swing * lag + idle;
            rightWhip[i].zRot += st.swing * lag - idle;
            leftWhip[i].xRot += st.sag * lag + amt * 0.15F;
            rightWhip[i].xRot += st.sag * lag + amt * 0.15F;
        }

        PlantPoses.Drive d = PlantPoses.drive(entity, ageInTicks);
        if ("root_lash".equals(PlantPoses.attack(entity))) {
            // right whip drawn back across the body, then lashed round flat
            rightArm.xRot += -1.5F * d.wind() - 1.4F * d.hit();
            rightArm.yRot += -0.9F * d.wind() + 1.1F * d.hit();
            torso.yRot += 0.5F * d.wind() - 0.6F * d.hit();
            for (ModelPart p : rightWhip) {
                p.zRot += 0.35F * d.wind() - 0.25F * d.hit();
            }
        } else {
            // thorn slam: both whips overhead, then brought down hard
            float arms = -2.7F * d.wind() - 0.8F * d.hit();
            leftArm.xRot += arms;
            rightArm.xRot += arms;
            chest.xRot += -0.3F * d.wind() + 0.45F * d.hit();
            hips.y += 2.0F * d.hit();
            for (int i = 0; i < 3; i++) {
                leftWhip[i].xRot += -0.25F * d.wind() + 0.3F * d.hit();
                rightWhip[i].xRot += -0.25F * d.wind() + 0.3F * d.hit();
            }
        }
        chest.xRot -= 0.4F * d.stagger();
        leftArm.zRot -= 0.6F * d.stagger();
        rightArm.zRot += 0.6F * d.stagger();
    }
}
