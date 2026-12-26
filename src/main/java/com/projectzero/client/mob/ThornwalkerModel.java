package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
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
                        .texOffs(36, 103).mirror(false).addBox(-3.26F, -2.11F, -1.47F, 6.52F, 4.03F, 2.93F)
                        .texOffs(23, 33).mirror(false).addBox(-1.47F, -2.11F, -3.26F, 2.93F, 4.03F, 6.52F)
                        .texOffs(9, 59).mirror(false).addBox(-2.48F, -2.11F, -2.48F, 4.95F, 4.03F, 4.95F),
                PartPose.offsetAndRotation(0F, 9.62F, 0.48F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(15, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(0F, -1.63F, 3.16F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(20, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(2.03F, -1.63F, 2.42F, 0F, 0.698F, 0F));
        p_hips.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(25, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(3.11F, -1.63F, 0.55F, 0F, 1.396F, 0F));
        p_hips.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(30, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(2.74F, -1.63F, -1.58F, 0F, 2.094F, 0F));
        p_hips.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(35, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(1.08F, -1.63F, -2.97F, 0F, 2.793F, 0F));
        p_hips.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(40, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(-1.08F, -1.63F, -2.97F, 0F, 3.491F, 0F));
        p_hips.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(45, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(-2.74F, -1.63F, -1.58F, 0F, 4.189F, 0F));
        p_hips.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(50, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(-3.11F, -1.63F, 0.55F, 0F, 4.887F, 0F));
        p_hips.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(55, 202).mirror(false).addBox(-0.42F, 0F, -0.19F, 0.85F, 3.06F, 0.48F),
                PartPose.offsetAndRotation(-2.03F, -1.63F, 2.42F, 0F, 5.585F, 0F));
        PartDefinition p_d9 = p_hips.addOrReplaceChild("d9", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.77F, 2.3F, 0.14F, 0F, 0F));
        p_d9.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(31, 245).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 2.21F, 0.58F)
                        .texOffs(54, 276).mirror(false).addBox(-0.28F, 1.86F, -0.18F, 0.56F, 1.59F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d11 = p_d9.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(5, 337).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(0, 281).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(7, 281).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(12, 337).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(19, 337).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d13 = p_hips.addOrReplaceChild("d13", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.85F, 0.77F, 1.76F, 0.14F, 0.698F, 0F));
        p_d13.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(36, 245).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 2.82F, 0.58F)
                        .texOffs(41, 245).mirror(false).addBox(-0.28F, 2.38F, -0.18F, 0.56F, 2.03F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d15 = p_d13.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(24, 337).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(12, 281).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(19, 281).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d15.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(31, 337).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(38, 337).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d17 = p_hips.addOrReplaceChild("d17", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.83F, 0.77F, 0.4F, 0.14F, 1.396F, 0F));
        p_d17.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(60, 202).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 3.44F, 0.58F)
                        .texOffs(46, 245).mirror(false).addBox(-0.28F, 2.9F, -0.18F, 0.56F, 2.47F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d19 = p_d17.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(43, 337).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(24, 281).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(31, 281).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d19.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(50, 337).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(57, 337).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d21 = p_hips.addOrReplaceChild("d21", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.49F, 0.77F, -1.15F, 0.14F, 2.094F, 0F));
        p_d21.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(15, 173).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 4.05F, 0.58F)
                        .texOffs(51, 245).mirror(false).addBox(-0.28F, 3.42F, -0.18F, 0.56F, 2.91F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d23 = p_d21.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(0, 341).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(36, 281).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(43, 281).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(7, 341).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(14, 341).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d25 = p_hips.addOrReplaceChild("d25", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.98F, 0.77F, -2.16F, 0.14F, 2.793F, 0F));
        p_d25.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(56, 245).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 2.21F, 0.58F)
                        .texOffs(48, 281).mirror(false).addBox(-0.28F, 1.86F, -0.18F, 0.56F, 1.59F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d27 = p_d25.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(19, 341).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(53, 281).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(60, 281).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d27.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(26, 341).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(33, 341).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d29 = p_hips.addOrReplaceChild("d29", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.98F, 0.77F, -2.16F, 0.14F, 3.491F, 0F));
        p_d29.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(0, 251).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 2.82F, 0.58F)
                        .texOffs(5, 251).mirror(false).addBox(-0.28F, 2.38F, -0.18F, 0.56F, 2.03F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d31 = p_d29.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(38, 341).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(0, 285).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(7, 285).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d31.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(45, 341).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(52, 341).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d33 = p_hips.addOrReplaceChild("d33", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.49F, 0.77F, -1.15F, 0.14F, 4.189F, 0F));
        p_d33.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(0, 209).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 3.44F, 0.58F)
                        .texOffs(10, 251).mirror(false).addBox(-0.28F, 2.9F, -0.18F, 0.56F, 2.47F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d35 = p_d33.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(57, 341).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(12, 285).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(19, 285).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d35.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(0, 344).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(7, 344).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d37 = p_hips.addOrReplaceChild("d37", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.83F, 0.77F, 0.4F, 0.14F, 4.887F, 0F));
        p_d37.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(20, 173).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 4.05F, 0.58F)
                        .texOffs(15, 251).mirror(false).addBox(-0.28F, 3.42F, -0.18F, 0.56F, 2.91F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d39 = p_d37.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(12, 344).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(24, 285).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(31, 285).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d39.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(19, 344).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(26, 344).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d41 = p_hips.addOrReplaceChild("d41", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.85F, 0.77F, 1.76F, 0.14F, 5.585F, 0F));
        p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(20, 251).mirror(false).addBox(-0.48F, 0F, -0.29F, 0.96F, 2.21F, 0.58F)
                        .texOffs(36, 285).mirror(false).addBox(-0.28F, 1.86F, -0.18F, 0.56F, 1.59F, 0.37F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d43 = p_d41.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(31, 344).mirror(false).addBox(-0.62F, 0F, -0.19F, 1.24F, 0.81F, 0.38F)
                        .texOffs(41, 285).mirror(false).addBox(-0.86F, 0.48F, -0.21F, 1.73F, 1.18F, 0.42F)
                        .texOffs(48, 285).mirror(false).addBox(-0.12F, 0F, 0.12F, 0.24F, 1.61F, 0.24F),
                PartPose.offsetAndRotation(0.67F, -0.38F, 0.19F, 0.2F, 0.2F, 0.2F));
        p_d43.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(38, 344).mirror(false).addBox(-0.62F, 0F, -0.17F, 1.24F, 0.7F, 0.36F)
                        .texOffs(45, 344).mirror(false).addBox(-0.28F, 0.54F, -0.14F, 0.55F, 0.64F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(25, 173).mirror(false).addBox(-1.44F, 5.83F, -1.46F, 3.26F, 2.15F, 2.15F)
                        .texOffs(10, 140).mirror(false).addBox(-0.88F, 5.27F, -1.46F, 2.15F, 3.26F, 2.15F)
                        .texOffs(23, 140).mirror(false).addBox(-0.88F, 5.83F, -2.01F, 2.15F, 2.15F, 3.26F),
                PartPose.offsetAndRotation(2.2F, 1.44F, 0F, -0.2F, 0F, -0.1F));
        p_left_thigh.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(44, 33).mirror(false).addBox(-1.15F, 0F, -1.15F, 2.3F, 7.67F, 2.3F),
                PartPose.offsetAndRotation(0F, -0.58F, 0F, 0F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(30, 59).mirror(false).addBox(-0.62F, 0F, -0.62F, 1.25F, 7.48F, 1.25F),
                PartPose.offsetAndRotation(0.86F, -0.58F, -0.86F, 0.1F, 0F, 0.09F));
        p_left_thigh.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(39, 59).mirror(false).addBox(-0.62F, 0F, -0.62F, 1.25F, 7.29F, 1.25F),
                PartPose.offsetAndRotation(-0.86F, -0.58F, 0.77F, -0.1F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(50, 82).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 6.33F, 1.05F),
                PartPose.offsetAndRotation(0.86F, -0.58F, 0.86F, -0.12F, 0F, 0.12F));
        p_left_thigh.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(57, 103).mirror(false).addBox(-0.48F, 0F, -0.48F, 0.96F, 6.9F, 0.96F),
                PartPose.offsetAndRotation(-0.77F, -0.58F, -0.86F, 0.12F, 0F, -0.1F));
        PartDefinition p_d50 = p_left_thigh.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(50, 344).mirror(false).addBox(-0.43F, -0.86F, -0.43F, 0.86F, 0.96F, 0.86F)
                        .texOffs(55, 344).mirror(false).addBox(-0.28F, -1.44F, -0.28F, 0.57F, 0.67F, 0.57F),
                PartPose.offsetAndRotation(0.19F, 6.71F, -1.53F, 1.1F, 0F, 0F));
        p_d50.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(60, 344).mirror(false).addBox(-0.15F, -0.65F, -0.15F, 0.29F, 0.65F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d52 = p_left_thigh.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(0, 347).mirror(false).addBox(-0.43F, -0.78F, -0.43F, 0.86F, 0.86F, 0.86F)
                        .texOffs(5, 347).mirror(false).addBox(-0.28F, -1.29F, -0.28F, 0.57F, 0.6F, 0.57F),
                PartPose.offsetAndRotation(1.53F, 2.88F, 0F, 0F, 0F, 1.1F));
        p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(10, 347).mirror(false).addBox(-0.15F, -0.59F, -0.15F, 0.29F, 0.59F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.24F, 0F, 0.35F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(15, 347).mirror(false).addBox(-1.63F, -0.34F, -0.29F, 3.26F, 0.67F, 0.58F),
                PartPose.offsetAndRotation(0.19F, 1.53F, -1.44F, 0F, 0F, 0.5F));
        p_left_thigh.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(26, 347).mirror(false).addBox(-1.63F, -0.34F, -0.29F, 3.26F, 0.67F, 0.58F),
                PartPose.offsetAndRotation(0.19F, 4.03F, -1.44F, 0F, 0F, -0.5F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 7.09F, 0F, 0.35F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(48, 59).mirror(false).addBox(-0.91F, 0F, -0.91F, 1.82F, 7.09F, 1.82F),
                PartPose.offsetAndRotation(0F, -0.19F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(0, 93).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 6.9F, 1.05F),
                PartPose.offsetAndRotation(0.67F, -0.19F, -0.67F, -0.06F, 0F, -0.06F));
        p_left_shin.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(9, 93).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 6.71F, 1.05F),
                PartPose.offsetAndRotation(-0.67F, -0.19F, 0.67F, 0.06F, 0F, 0.06F));
        p_left_shin.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(0, 113).mirror(false).addBox(-0.43F, 0F, -0.43F, 0.86F, 6.13F, 0.86F),
                PartPose.offsetAndRotation(0.58F, -0.19F, 0.77F, 0.1F, 0F, -0.1F));
        PartDefinition p_d60 = p_left_shin.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(37, 347).mirror(false).addBox(-0.43F, -0.69F, -0.43F, 0.86F, 0.77F, 0.86F)
                        .texOffs(42, 347).mirror(false).addBox(-0.28F, -1.15F, -0.28F, 0.57F, 0.54F, 0.57F),
                PartPose.offsetAndRotation(0F, 3.07F, 1.05F, -1.2F, 0F, 0F));
        p_d60.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(47, 347).mirror(false).addBox(-0.15F, -0.52F, -0.15F, 0.29F, 0.52F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.1F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(5, 209).mirror(false).addBox(-1.53F, -0.52F, -1.01F, 3.07F, 1.42F, 2.02F)
                        .texOffs(40, 173).mirror(false).addBox(-1.01F, -0.88F, -1.01F, 2.02F, 2.15F, 2.02F)
                        .texOffs(0, 181).mirror(false).addBox(-1.01F, -0.52F, -1.53F, 2.02F, 1.42F, 3.07F),
                PartPose.offsetAndRotation(0F, 6.71F, 0F, -0.15F, 0F, 0F));
        PartDefinition p_left_toe_0 = p_left_foot.addOrReplaceChild("left_toe_0", CubeListBuilder.create()
                        .texOffs(20, 209).mirror(false).addBox(-0.62F, -0.62F, -3.26F, 1.25F, 1.15F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, 0F, 0F));
        p_left_toe_0.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(53, 285).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(52, 347).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -3.16F, 0.22F, -0.12F, 0F));
        p_left_toe_0.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(0, 289).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_left_toe_1 = p_left_foot.addOrReplaceChild("left_toe_1", CubeListBuilder.create()
                        .texOffs(31, 209).mirror(false).addBox(-0.62F, -0.62F, -3.26F, 1.25F, 1.15F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, 0.8F, 0F));
        p_left_toe_1.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(7, 289).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(57, 347).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -3.16F, 0.22F, 0F, 0F));
        p_left_toe_1.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(14, 289).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_left_toe_2 = p_left_foot.addOrReplaceChild("left_toe_2", CubeListBuilder.create()
                        .texOffs(42, 209).mirror(false).addBox(-0.62F, -0.62F, -3.26F, 1.25F, 1.15F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, -0.8F, 0F));
        p_left_toe_2.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(21, 289).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(0, 350).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -3.16F, 0.22F, 0.12F, 0F));
        p_left_toe_2.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(28, 289).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_left_toe_3 = p_left_foot.addOrReplaceChild("left_toe_3", CubeListBuilder.create()
                        .texOffs(25, 251).mirror(false).addBox(-0.62F, -0.62F, -2.68F, 1.25F, 1.15F, 1.73F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, 3.14F, 0F));
        p_left_toe_3.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(35, 289).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(5, 350).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -2.59F, 0.22F, 0.24F, 0F));
        p_left_toe_3.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(42, 289).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(15, 181).mirror(false).addBox(-1.82F, 5.83F, -1.46F, 3.26F, 2.15F, 2.15F)
                        .texOffs(38, 140).mirror(false).addBox(-1.27F, 5.27F, -1.46F, 2.15F, 3.26F, 2.15F)
                        .texOffs(0, 149).mirror(false).addBox(-1.27F, 5.83F, -2.01F, 2.15F, 2.15F, 3.26F),
                PartPose.offsetAndRotation(-2.2F, 1.44F, 0F, -0.2F, 0F, 0.1F));
        p_right_thigh.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(0, 47).mirror(false).addBox(-1.15F, 0F, -1.15F, 2.3F, 7.67F, 2.3F),
                PartPose.offsetAndRotation(0F, -0.58F, 0F, 0F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(0, 71).mirror(false).addBox(-0.62F, 0F, -0.62F, 1.25F, 7.48F, 1.25F),
                PartPose.offsetAndRotation(-0.86F, -0.58F, -0.86F, 0.1F, 0F, -0.09F));
        p_right_thigh.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(9, 71).mirror(false).addBox(-0.62F, 0F, -0.62F, 1.25F, 7.29F, 1.25F),
                PartPose.offsetAndRotation(0.86F, -0.58F, 0.77F, -0.1F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(18, 93).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 6.33F, 1.05F),
                PartPose.offsetAndRotation(-0.86F, -0.58F, 0.86F, -0.12F, 0F, -0.12F));
        p_right_thigh.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(5, 113).mirror(false).addBox(-0.48F, 0F, -0.48F, 0.96F, 6.9F, 0.96F),
                PartPose.offsetAndRotation(0.77F, -0.58F, -0.86F, 0.12F, 0F, 0.1F));
        PartDefinition p_d75 = p_right_thigh.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(10, 350).mirror(false).addBox(-0.43F, -0.86F, -0.43F, 0.86F, 0.96F, 0.86F)
                        .texOffs(15, 350).mirror(false).addBox(-0.28F, -1.44F, -0.28F, 0.57F, 0.67F, 0.57F),
                PartPose.offsetAndRotation(-0.19F, 6.71F, -1.53F, 1.1F, 0F, 0F));
        p_d75.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(20, 350).mirror(false).addBox(-0.15F, -0.65F, -0.15F, 0.29F, 0.65F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d77 = p_right_thigh.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(25, 350).mirror(false).addBox(-0.43F, -0.78F, -0.43F, 0.86F, 0.86F, 0.86F)
                        .texOffs(30, 350).mirror(false).addBox(-0.28F, -1.29F, -0.28F, 0.57F, 0.6F, 0.57F),
                PartPose.offsetAndRotation(-1.53F, 2.88F, 0F, 0F, 0F, -1.1F));
        p_d77.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(35, 350).mirror(false).addBox(-0.15F, -0.59F, -0.15F, 0.29F, 0.59F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.24F, 0F, 0.35F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(40, 350).mirror(false).addBox(-1.63F, -0.34F, -0.29F, 3.26F, 0.67F, 0.58F),
                PartPose.offsetAndRotation(-0.19F, 1.53F, -1.44F, 0F, 0F, 0.5F));
        p_right_thigh.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(51, 350).mirror(false).addBox(-1.63F, -0.34F, -0.29F, 3.26F, 0.67F, 0.58F),
                PartPose.offsetAndRotation(-0.19F, 4.03F, -1.44F, 0F, 0F, -0.5F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 7.09F, 0F, 0.35F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(18, 71).mirror(false).addBox(-0.91F, 0F, -0.91F, 1.82F, 7.09F, 1.82F),
                PartPose.offsetAndRotation(0F, -0.19F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(27, 93).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 6.9F, 1.05F),
                PartPose.offsetAndRotation(-0.67F, -0.19F, -0.67F, -0.06F, 0F, 0.06F));
        p_right_shin.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(36, 93).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 6.71F, 1.05F),
                PartPose.offsetAndRotation(0.67F, -0.19F, 0.67F, 0.06F, 0F, -0.06F));
        p_right_shin.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(10, 113).mirror(false).addBox(-0.43F, 0F, -0.43F, 0.86F, 6.13F, 0.86F),
                PartPose.offsetAndRotation(-0.58F, -0.19F, 0.77F, 0.1F, 0F, 0.1F));
        PartDefinition p_d85 = p_right_shin.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(0, 353).mirror(false).addBox(-0.43F, -0.69F, -0.43F, 0.86F, 0.77F, 0.86F)
                        .texOffs(5, 353).mirror(false).addBox(-0.28F, -1.15F, -0.28F, 0.57F, 0.54F, 0.57F),
                PartPose.offsetAndRotation(0F, 3.07F, 1.05F, -1.2F, 0F, 0F));
        p_d85.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(10, 353).mirror(false).addBox(-0.15F, -0.52F, -0.15F, 0.29F, 0.52F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.1F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(0, 215).mirror(false).addBox(-1.53F, -0.52F, -1.01F, 3.07F, 1.42F, 2.02F)
                        .texOffs(30, 181).mirror(false).addBox(-1.01F, -0.88F, -1.01F, 2.02F, 2.15F, 2.02F)
                        .texOffs(43, 181).mirror(false).addBox(-1.01F, -0.52F, -1.53F, 2.02F, 1.42F, 3.07F),
                PartPose.offsetAndRotation(0F, 6.71F, 0F, -0.15F, 0F, 0F));
        PartDefinition p_right_toe_0 = p_right_foot.addOrReplaceChild("right_toe_0", CubeListBuilder.create()
                        .texOffs(15, 215).mirror(false).addBox(-0.62F, -0.62F, -3.26F, 1.25F, 1.15F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, 0F, 0F));
        p_right_toe_0.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(49, 289).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(15, 353).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -3.16F, 0.22F, -0.12F, 0F));
        p_right_toe_0.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(56, 289).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_right_toe_1 = p_right_foot.addOrReplaceChild("right_toe_1", CubeListBuilder.create()
                        .texOffs(26, 215).mirror(false).addBox(-0.62F, -0.62F, -3.26F, 1.25F, 1.15F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, -0.8F, 0F));
        p_right_toe_1.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(0, 293).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(20, 353).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -3.16F, 0.22F, 0F, 0F));
        p_right_toe_1.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(7, 293).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_right_toe_2 = p_right_foot.addOrReplaceChild("right_toe_2", CubeListBuilder.create()
                        .texOffs(37, 215).mirror(false).addBox(-0.62F, -0.62F, -3.26F, 1.25F, 1.15F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, 0.8F, 0F));
        p_right_toe_2.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(14, 293).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(25, 353).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -3.16F, 0.22F, 0.12F, 0F));
        p_right_toe_2.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(21, 293).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_right_toe_3 = p_right_foot.addOrReplaceChild("right_toe_3", CubeListBuilder.create()
                        .texOffs(34, 251).mirror(false).addBox(-0.62F, -0.62F, -2.68F, 1.25F, 1.15F, 1.73F),
                PartPose.offsetAndRotation(0F, 0.38F, 0F, 0.1F, 3.14F, 0F));
        p_right_toe_3.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(28, 293).mirror(false).addBox(-0.43F, -0.38F, -1.63F, 0.86F, 0.86F, 1.82F)
                        .texOffs(30, 353).mirror(false).addBox(-0.24F, -0.1F, -2.4F, 0.48F, 0.48F, 0.96F),
                PartPose.offsetAndRotation(0F, -0.1F, -2.59F, 0.22F, 0.24F, 0F));
        p_right_toe_3.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(35, 293).mirror(false).addBox(-0.29F, -0.19F, -1.73F, 0.58F, 0.58F, 1.73F),
                PartPose.offsetAndRotation(0.29F, -0.1F, -1.34F, 0.1F, -0.7F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(25, 17).mirror(false).addBox(-2.78F, -9.59F, -1.25F, 5.56F, 9.97F, 2.5F)
                        .texOffs(0, 0).mirror(false).addBox(-1.25F, -9.59F, -2.78F, 2.5F, 9.97F, 5.56F)
                        .texOffs(42, 0).mirror(false).addBox(-2.11F, -9.59F, -2.11F, 4.23F, 9.97F, 4.23F)
                        .texOffs(45, 93).mirror(false).addBox(-2.31F, -8.49F, -2.59F, 0.61F, 7.55F, 0.58F)
                        .texOffs(58, 181).mirror(false).addBox(-1.31F, -8.94F, -2.59F, 0.61F, 4.27F, 0.58F)
                        .texOffs(0, 188).mirror(false).addBox(-0.4F, -8.94F, -2.59F, 0.44F, 4.66F, 0.58F)
                        .texOffs(5, 188).mirror(false).addBox(0.24F, -9.29F, -2.59F, 0.44F, 4.2F, 0.58F)
                        .texOffs(10, 188).mirror(false).addBox(1.19F, -8.49F, -2.59F, 0.41F, 4.88F, 0.58F)
                        .texOffs(15, 188).mirror(false).addBox(1.65F, -8.38F, -2.59F, 0.43F, 4.15F, 0.58F)
                        .texOffs(27, 71).mirror(false).addBox(-2.11F, -9.19F, 2.01F, 0.61F, 8.16F, 0.58F)
                        .texOffs(15, 149).mirror(false).addBox(-1.42F, -8.29F, 2.01F, 0.55F, 5.08F, 0.58F)
                        .texOffs(20, 149).mirror(false).addBox(-0.4F, -9.09F, 2.01F, 0.42F, 5.52F, 0.58F)
                        .texOffs(25, 149).mirror(false).addBox(-0.02F, -8.75F, 2.01F, 0.37F, 5.53F, 0.58F)
                        .texOffs(30, 149).mirror(false).addBox(0.91F, -8.46F, 2.01F, 0.49F, 5.57F, 0.58F)
                        .texOffs(50, 93).mirror(false).addBox(1.76F, -9.51F, 2.01F, 0.62F, 7.38F, 0.58F)
                        .texOffs(32, 71).mirror(false).addBox(-2.78F, -9.56F, -2.01F, 0.58F, 8.03F, 0.63F)
                        .texOffs(20, 188).mirror(false).addBox(-2.78F, -9.52F, -1.11F, 0.58F, 4.18F, 0.46F)
                        .texOffs(55, 93).mirror(false).addBox(-2.78F, -8.3F, -0.51F, 0.58F, 7.62F, 0.67F)
                        .texOffs(15, 113).mirror(false).addBox(-2.78F, -8.52F, 0.61F, 0.58F, 6.56F, 0.44F)
                        .texOffs(37, 71).mirror(false).addBox(-2.78F, -9.54F, 1.67F, 0.58F, 8.1F, 0.68F)
                        .texOffs(20, 113).mirror(false).addBox(2.2F, -8.32F, -2.19F, 0.58F, 6.95F, 0.51F)
                        .texOffs(35, 149).mirror(false).addBox(2.2F, -9.15F, -1.13F, 0.58F, 5.58F, 0.46F)
                        .texOffs(60, 93).mirror(false).addBox(2.2F, -8.21F, -0.43F, 0.58F, 7.31F, 0.46F)
                        .texOffs(25, 113).mirror(false).addBox(2.2F, -9.03F, 0.96F, 0.58F, 6.6F, 0.48F)
                        .texOffs(30, 113).mirror(false).addBox(2.2F, -9F, 1.81F, 0.58F, 6.24F, 0.43F),
                PartPose.offsetAndRotation(0F, -1.92F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_d95 = p_torso.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(0, 221).mirror(false).addBox(-3.26F, -0.38F, -1.92F, 6.52F, 0.77F, 3.83F)
                        .texOffs(35, 113).mirror(false).addBox(-1.92F, -0.38F, -3.26F, 3.83F, 0.77F, 6.52F)
                        .texOffs(40, 149).mirror(false).addBox(-2.68F, -0.38F, -2.68F, 5.37F, 0.77F, 5.37F),
                PartPose.offsetAndRotation(0F, -2.11F, 0F, 0.08F, 0F, 0.32F));
        PartDefinition p_d96 = p_d95.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(35, 353).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(42, 293).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(49, 293).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(2.27F, 0F, 2.2F, 0.6F, 0.8F, 0F));
        p_d96.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(42, 353).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(49, 353).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d98 = p_d95.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(54, 353).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(54, 293).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(0, 297).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(0.76F, 0F, -3.07F, 0.6F, 2.9F, 0F));
        p_d98.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(0, 356).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(7, 356).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d100 = p_d95.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(12, 356).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(5, 297).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(12, 297).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(-3.03F, 0F, 0.9F, 0.6F, 5F, 0F));
        p_d100.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(19, 356).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(26, 356).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d102 = p_torso.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(23, 221).mirror(false).addBox(-3.26F, -0.38F, -1.92F, 6.52F, 0.77F, 3.83F)
                        .texOffs(0, 122).mirror(false).addBox(-1.92F, -0.38F, -3.26F, 3.83F, 0.77F, 6.52F)
                        .texOffs(0, 157).mirror(false).addBox(-2.68F, -0.38F, -2.68F, 5.37F, 0.77F, 5.37F),
                PartPose.offsetAndRotation(0F, -4.89F, 0F, 0.08F, 0F, -0.32F));
        PartDefinition p_d103 = p_d102.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(31, 356).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(17, 297).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(24, 297).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(3.08F, 0F, -0.72F, 0.6F, 1.8F, 0F));
        p_d103.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(38, 356).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(45, 356).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d105 = p_d102.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(50, 356).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(29, 297).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(36, 297).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(-2.18F, 0F, -2.3F, 0.6F, 3.9F, 0F));
        p_d105.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(57, 356).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(0, 359).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d107 = p_d102.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(5, 359).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(41, 297).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(48, 297).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(-0.88F, 0F, 3.04F, 0.6F, 6F, 0F));
        p_d107.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(12, 359).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(19, 359).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d109 = p_torso.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(0, 227).mirror(false).addBox(-3.26F, -0.38F, -1.92F, 6.52F, 0.77F, 3.83F)
                        .texOffs(23, 122).mirror(false).addBox(-1.92F, -0.38F, -3.26F, 3.83F, 0.77F, 6.52F)
                        .texOffs(25, 157).mirror(false).addBox(-2.68F, -0.38F, -2.68F, 5.37F, 0.77F, 5.37F),
                PartPose.offsetAndRotation(0F, -7.67F, 0F, 0.08F, 0F, 0.32F));
        PartDefinition p_d110 = p_d109.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(24, 359).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(53, 297).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(60, 297).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(1.06F, 0F, -2.98F, 0.6F, 2.8F, 0F));
        p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(31, 359).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(38, 359).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d112 = p_d109.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(43, 359).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(0, 301).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(7, 301).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(-3.11F, 0F, 0.59F, 0.6F, 4.9F, 0F));
        p_d112.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(50, 359).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(57, 359).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d114 = p_d109.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(0, 362).mirror(false).addBox(-0.59F, 0F, -0.19F, 1.17F, 0.75F, 0.38F)
                        .texOffs(12, 301).mirror(false).addBox(-0.81F, 0.45F, -0.21F, 1.63F, 1.1F, 0.42F)
                        .texOffs(19, 301).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.23F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(2.08F, 0F, 2.38F, 0.6F, 7F, 0F));
        p_d114.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(7, 362).mirror(false).addBox(-0.59F, 0F, -0.17F, 1.17F, 0.65F, 0.36F)
                        .texOffs(14, 362).mirror(false).addBox(-0.26F, 0.5F, -0.14F, 0.52F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 33).mirror(false).addBox(-3.45F, -7.86F, -1.55F, 6.9F, 8.05F, 3.11F)
                        .texOffs(19, 0).mirror(false).addBox(-1.55F, -7.86F, -3.45F, 3.11F, 8.05F, 6.9F)
                        .texOffs(0, 17).mirror(false).addBox(-2.62F, -7.86F, -2.62F, 5.25F, 8.05F, 5.25F)
                        .texOffs(0, 82).mirror(false).addBox(-4.22F, -7.48F, -2.11F, 8.44F, 4.41F, 4.41F)
                        .texOffs(25, 188).mirror(false).addBox(-3.24F, -7.33F, -2.88F, 0.68F, 4.64F, 0.58F)
                        .texOffs(46, 122).mirror(false).addBox(-2.21F, -7.39F, -2.88F, 0.59F, 6.55F, 0.58F)
                        .texOffs(30, 188).mirror(false).addBox(-1.5F, -6.71F, -2.88F, 0.56F, 4.66F, 0.58F)
                        .texOffs(35, 188).mirror(false).addBox(-0.49F, -7.36F, -2.88F, 0.58F, 4.15F, 0.58F)
                        .texOffs(51, 122).mirror(false).addBox(0.69F, -7.06F, -2.88F, 0.65F, 6.1F, 0.58F)
                        .texOffs(50, 157).mirror(false).addBox(1.52F, -6.68F, -2.88F, 0.55F, 5.73F, 0.58F)
                        .texOffs(40, 188).mirror(false).addBox(2.41F, -7.17F, -2.88F, 0.66F, 4.04F, 0.58F)
                        .texOffs(56, 122).mirror(false).addBox(-2.92F, -7.42F, 2.3F, 0.54F, 6.48F, 0.58F)
                        .texOffs(45, 188).mirror(false).addBox(-2.42F, -6.49F, 2.3F, 0.46F, 4.83F, 0.58F)
                        .texOffs(55, 157).mirror(false).addBox(-1.42F, -6.5F, 2.3F, 0.49F, 5.39F, 0.58F)
                        .texOffs(60, 157).mirror(false).addBox(-0.47F, -7.46F, 2.3F, 0.46F, 5.24F, 0.58F)
                        .texOffs(50, 188).mirror(false).addBox(0.89F, -7.04F, 2.3F, 0.62F, 4.81F, 0.58F)
                        .texOffs(23, 227).mirror(false).addBox(1.61F, -6.81F, 2.3F, 0.71F, 3.91F, 0.58F)
                        .texOffs(0, 165).mirror(false).addBox(2.65F, -7.31F, 2.3F, 0.51F, 5.49F, 0.58F)
                        .texOffs(28, 227).mirror(false).addBox(-3.64F, -6.71F, -2.16F, 0.58F, 3.72F, 0.76F)
                        .texOffs(33, 227).mirror(false).addBox(-3.64F, -7.08F, -1.31F, 0.58F, 3.44F, 0.68F)
                        .texOffs(38, 227).mirror(false).addBox(-3.64F, -7.1F, -0.21F, 0.58F, 3.59F, 0.73F)
                        .texOffs(55, 188).mirror(false).addBox(-3.64F, -6.4F, 0.69F, 0.58F, 4.74F, 0.64F)
                        .texOffs(60, 188).mirror(false).addBox(-3.64F, -7F, 1.98F, 0.58F, 4.48F, 0.53F)
                        .texOffs(43, 227).mirror(false).addBox(3.07F, -6.79F, -2.42F, 0.58F, 3.6F, 0.5F)
                        .texOffs(0, 131).mirror(false).addBox(3.07F, -6.59F, -1.62F, 0.58F, 6.12F, 0.62F)
                        .texOffs(5, 165).mirror(false).addBox(3.07F, -7.01F, -0.41F, 0.58F, 5.97F, 0.54F)
                        .texOffs(0, 195).mirror(false).addBox(3.07F, -6.54F, 0.69F, 0.58F, 4.64F, 0.58F)
                        .texOffs(5, 131).mirror(false).addBox(3.07F, -7.19F, 1.64F, 0.58F, 6.35F, 0.48F)
                        .texOffs(48, 227).mirror(false).addBox(-1.25F, -4.41F, -3.4F, 2.49F, 3.45F, 0.48F)
                        .texOffs(24, 301).mirror(false).addBox(-0.48F, -3.26F, -3.55F, 0.96F, 1.15F, 0.29F),
                PartPose.offsetAndRotation(0F, -9.59F, 0F, 0.12F, 0F, -0.08F));
        p_chest.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(19, 362).mirror(false).addBox(0F, -0.34F, -0.58F, 3.26F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(0.58F, -5.37F, -3.36F, 0F, -0.32F, 0.22F));
        p_chest.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(30, 362).mirror(false).addBox(0F, -0.34F, -0.58F, 2.92F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(0.58F, -4.07F, -3.36F, 0F, -0.32F, 0.27F));
        p_chest.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(39, 362).mirror(false).addBox(0F, -0.34F, -0.58F, 2.59F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(0.58F, -2.78F, -3.36F, 0F, -0.32F, 0.32F));
        p_chest.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(48, 362).mirror(false).addBox(0F, -0.34F, -0.58F, 2.25F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(0.58F, -1.49F, -3.36F, 0F, -0.32F, 0.37F));
        PartDefinition p_d120 = p_chest.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(5, 195).mirror(false).addBox(-1.05F, -1.05F, -0.29F, 2.11F, 2.11F, 2.78F)
                        .texOffs(43, 251).mirror(false).addBox(-0.59F, -1.31F, 0F, 0.84F, 0.63F, 2.12F),
                PartPose.offsetAndRotation(2.88F, -7.09F, -0.38F, 0.35F, 1.3F, 0F));
        p_d120.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(0, 233).mirror(false).addBox(-0.77F, -0.77F, -0.29F, 1.53F, 1.53F, 2.59F)
                        .texOffs(29, 301).mirror(false).addBox(-0.43F, -0.95F, 0F, 0.61F, 0.46F, 1.96F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.49F, -0.5F, 0.25F, 0F));
        PartDefinition p_d122 = p_chest.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(36, 301).mirror(false).addBox(-0.48F, -1.12F, -0.48F, 0.96F, 1.25F, 0.96F)
                        .texOffs(57, 362).mirror(false).addBox(-0.32F, -1.87F, -0.32F, 0.63F, 0.87F, 0.63F),
                PartPose.offsetAndRotation(3.45F, -7.29F, 0.77F, -0.3F, 0F, 0.3F));
        p_d122.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(0, 365).mirror(false).addBox(-0.16F, -0.85F, -0.16F, 0.33F, 0.85F, 0.33F),
                PartPose.offsetAndRotation(0F, -1.79F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d124 = p_chest.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(5, 365).mirror(false).addBox(-0.69F, 0F, -0.19F, 1.38F, 0.86F, 0.38F)
                        .texOffs(41, 301).mirror(false).addBox(-0.96F, 0.52F, -0.21F, 1.92F, 1.27F, 0.42F)
                        .texOffs(48, 301).mirror(false).addBox(-0.13F, 0F, 0.12F, 0.27F, 1.73F, 0.24F),
                PartPose.offsetAndRotation(3.26F, -7.09F, 1.53F, 0.4F, 0F, -0.9F));
        p_d124.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(12, 365).mirror(false).addBox(-0.69F, 0F, -0.17F, 1.38F, 0.75F, 0.36F)
                        .texOffs(19, 365).mirror(false).addBox(-0.31F, 0.58F, -0.14F, 0.61F, 0.69F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.67F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d126 = p_chest.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(53, 301).mirror(false).addBox(-0.48F, -0.99F, -0.48F, 0.96F, 1.1F, 0.96F)
                        .texOffs(24, 365).mirror(false).addBox(-0.32F, -1.65F, -0.32F, 0.63F, 0.77F, 0.63F),
                PartPose.offsetAndRotation(3.93F, -6.81F, -0.19F, -0.1F, 0F, 0.65F));
        p_d126.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(29, 365).mirror(false).addBox(-0.16F, -0.75F, -0.16F, 0.33F, 0.75F, 0.33F),
                PartPose.offsetAndRotation(0F, -1.59F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d128 = p_chest.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(34, 365).mirror(false).addBox(-0.69F, 0F, -0.19F, 1.38F, 0.86F, 0.38F)
                        .texOffs(58, 301).mirror(false).addBox(-0.96F, 0.52F, -0.21F, 1.92F, 1.27F, 0.42F)
                        .texOffs(0, 305).mirror(false).addBox(-0.13F, 0F, 0.12F, 0.27F, 1.73F, 0.24F),
                PartPose.offsetAndRotation(3.64F, -7.09F, 0.19F, 0.4F, 0F, -0.9F));
        p_d128.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(41, 365).mirror(false).addBox(-0.69F, 0F, -0.17F, 1.38F, 0.75F, 0.36F)
                        .texOffs(48, 365).mirror(false).addBox(-0.31F, 0.58F, -0.14F, 0.61F, 0.69F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.67F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d130 = p_chest.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(53, 365).mirror(false).addBox(-0.48F, -0.86F, -0.48F, 0.96F, 0.96F, 0.96F)
                        .texOffs(58, 365).mirror(false).addBox(-0.32F, -1.44F, -0.32F, 0.63F, 0.67F, 0.63F),
                PartPose.offsetAndRotation(4.41F, -6.33F, -1.15F, 0.1F, 0F, 1F));
        p_d130.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(0, 368).mirror(false).addBox(-0.16F, -0.65F, -0.16F, 0.33F, 0.65F, 0.33F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d132 = p_chest.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(5, 368).mirror(false).addBox(-0.69F, 0F, -0.19F, 1.38F, 0.86F, 0.38F)
                        .texOffs(5, 305).mirror(false).addBox(-0.96F, 0.52F, -0.21F, 1.92F, 1.27F, 0.42F)
                        .texOffs(12, 305).mirror(false).addBox(-0.13F, 0F, 0.12F, 0.27F, 1.73F, 0.24F),
                PartPose.offsetAndRotation(4.03F, -7.09F, -1.15F, 0.4F, 0F, -0.9F));
        p_d132.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(12, 368).mirror(false).addBox(-0.69F, 0F, -0.17F, 1.38F, 0.75F, 0.36F)
                        .texOffs(19, 368).mirror(false).addBox(-0.31F, 0.58F, -0.14F, 0.61F, 0.69F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.67F, 0F, 0.35F, 0F, 0F));
        p_chest.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(24, 368).mirror().addBox(-3.26F, -0.34F, -0.58F, 3.26F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(-0.58F, -5.37F, -3.36F, 0F, 0.32F, -0.22F));
        p_chest.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(35, 368).mirror().addBox(-2.92F, -0.34F, -0.58F, 2.92F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(-0.58F, -4.07F, -3.36F, 0F, 0.32F, -0.27F));
        p_chest.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(44, 368).mirror().addBox(-2.59F, -0.34F, -0.58F, 2.59F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(-0.58F, -2.78F, -3.36F, 0F, 0.32F, -0.32F));
        p_chest.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(53, 368).mirror().addBox(-2.25F, -0.34F, -0.58F, 2.25F, 0.67F, 0.77F),
                PartPose.offsetAndRotation(-0.58F, -1.49F, -3.36F, 0F, 0.32F, -0.37F));
        PartDefinition p_d138 = p_chest.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(18, 195).mirror(false).addBox(-1.05F, -1.05F, -0.29F, 2.11F, 2.11F, 2.78F)
                        .texOffs(52, 251).mirror(false).addBox(-0.59F, -1.31F, 0F, 0.84F, 0.63F, 2.12F),
                PartPose.offsetAndRotation(-2.88F, -7.09F, -0.38F, 0.35F, -1.3F, 0F));
        p_d138.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(11, 233).mirror(false).addBox(-0.77F, -0.77F, -0.29F, 1.53F, 1.53F, 2.59F)
                        .texOffs(17, 305).mirror(false).addBox(-0.43F, -0.95F, 0F, 0.61F, 0.46F, 1.96F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.49F, -0.5F, 0.25F, 0F));
        PartDefinition p_d140 = p_chest.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(24, 305).mirror(false).addBox(-0.48F, -1.12F, -0.48F, 0.96F, 1.25F, 0.96F)
                        .texOffs(0, 371).mirror(false).addBox(-0.32F, -1.87F, -0.32F, 0.63F, 0.87F, 0.63F),
                PartPose.offsetAndRotation(-3.45F, -7.29F, 0.77F, -0.3F, 0F, -0.3F));
        p_d140.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(5, 371).mirror(false).addBox(-0.16F, -0.85F, -0.16F, 0.33F, 0.85F, 0.33F),
                PartPose.offsetAndRotation(0F, -1.79F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d142 = p_chest.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(10, 371).mirror(false).addBox(-0.69F, 0F, -0.19F, 1.38F, 0.86F, 0.38F)
                        .texOffs(29, 305).mirror(false).addBox(-0.96F, 0.52F, -0.21F, 1.92F, 1.27F, 0.42F)
                        .texOffs(36, 305).mirror(false).addBox(-0.13F, 0F, 0.12F, 0.27F, 1.73F, 0.24F),
                PartPose.offsetAndRotation(-3.26F, -7.09F, 1.53F, 0.4F, 0F, 0.9F));
        p_d142.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(17, 371).mirror(false).addBox(-0.69F, 0F, -0.17F, 1.38F, 0.75F, 0.36F)
                        .texOffs(24, 371).mirror(false).addBox(-0.31F, 0.58F, -0.14F, 0.61F, 0.69F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.67F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d144 = p_chest.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(41, 305).mirror(false).addBox(-0.48F, -0.99F, -0.48F, 0.96F, 1.1F, 0.96F)
                        .texOffs(29, 371).mirror(false).addBox(-0.32F, -1.65F, -0.32F, 0.63F, 0.77F, 0.63F),
                PartPose.offsetAndRotation(-3.93F, -6.81F, -0.19F, -0.1F, 0F, -0.65F));
        p_d144.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(34, 371).mirror(false).addBox(-0.16F, -0.75F, -0.16F, 0.33F, 0.75F, 0.33F),
                PartPose.offsetAndRotation(0F, -1.59F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d146 = p_chest.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(39, 371).mirror(false).addBox(-0.69F, 0F, -0.19F, 1.38F, 0.86F, 0.38F)
                        .texOffs(46, 305).mirror(false).addBox(-0.96F, 0.52F, -0.21F, 1.92F, 1.27F, 0.42F)
                        .texOffs(53, 305).mirror(false).addBox(-0.13F, 0F, 0.12F, 0.27F, 1.73F, 0.24F),
                PartPose.offsetAndRotation(-3.64F, -7.09F, 0.19F, 0.4F, 0F, 0.9F));
        p_d146.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(46, 371).mirror(false).addBox(-0.69F, 0F, -0.17F, 1.38F, 0.75F, 0.36F)
                        .texOffs(53, 371).mirror(false).addBox(-0.31F, 0.58F, -0.14F, 0.61F, 0.69F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.67F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d148 = p_chest.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(58, 371).mirror(false).addBox(-0.48F, -0.86F, -0.48F, 0.96F, 0.96F, 0.96F)
                        .texOffs(0, 374).mirror(false).addBox(-0.32F, -1.44F, -0.32F, 0.63F, 0.67F, 0.63F),
                PartPose.offsetAndRotation(-4.41F, -6.33F, -1.15F, 0.1F, 0F, -1F));
        p_d148.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(5, 374).mirror(false).addBox(-0.16F, -0.65F, -0.16F, 0.33F, 0.65F, 0.33F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d150 = p_chest.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(10, 374).mirror(false).addBox(-0.69F, 0F, -0.19F, 1.38F, 0.86F, 0.38F)
                        .texOffs(58, 305).mirror(false).addBox(-0.96F, 0.52F, -0.21F, 1.92F, 1.27F, 0.42F)
                        .texOffs(0, 309).mirror(false).addBox(-0.13F, 0F, 0.12F, 0.27F, 1.73F, 0.24F),
                PartPose.offsetAndRotation(-4.03F, -7.09F, -1.15F, 0.4F, 0F, 0.9F));
        p_d150.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(17, 374).mirror(false).addBox(-0.69F, 0F, -0.17F, 1.38F, 0.75F, 0.36F)
                        .texOffs(24, 374).mirror(false).addBox(-0.31F, 0.58F, -0.14F, 0.61F, 0.69F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.67F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_head = p_chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(29, 82).mirror(false).addBox(-2.4F, -4.79F, -2.3F, 4.79F, 4.98F, 4.6F)
                        .texOffs(10, 131).mirror(false).addBox(-2.68F, -4.03F, -1.73F, 5.37F, 3.26F, 3.64F)
                        .texOffs(22, 233).mirror(false).addBox(-2.48F, -4.22F, -2.59F, 0.7F, 3.65F, 0.58F)
                        .texOffs(0, 256).mirror(false).addBox(-1.49F, -4.54F, -2.59F, 0.67F, 2.41F, 0.58F)
                        .texOffs(5, 256).mirror(false).addBox(-0.27F, -4.49F, -2.59F, 0.58F, 2.56F, 0.58F)
                        .texOffs(10, 256).mirror(false).addBox(0.81F, -4.51F, -2.59F, 0.49F, 2.1F, 0.58F)
                        .texOffs(27, 233).mirror(false).addBox(1.84F, -4.13F, -2.59F, 0.67F, 3.92F, 0.58F)
                        .texOffs(15, 256).mirror(false).addBox(-2.12F, -4.11F, 2.01F, 0.59F, 2.66F, 0.58F)
                        .texOffs(32, 233).mirror(false).addBox(-1.25F, -4.45F, 2.01F, 0.58F, 3.06F, 0.58F)
                        .texOffs(37, 233).mirror(false).addBox(-0.59F, -4.15F, 2.01F, 0.74F, 3.96F, 0.58F)
                        .texOffs(42, 233).mirror(false).addBox(0.7F, -4.6F, 2.01F, 0.65F, 3.79F, 0.58F)
                        .texOffs(20, 256).mirror(false).addBox(1.55F, -4.34F, 2.01F, 0.52F, 2.54F, 0.58F)
                        .texOffs(25, 256).mirror(false).addBox(-2.78F, -4.61F, -2.01F, 0.58F, 2.98F, 0.69F)
                        .texOffs(30, 256).mirror(false).addBox(-2.78F, -4.44F, -1F, 0.58F, 2.52F, 0.54F)
                        .texOffs(35, 256).mirror(false).addBox(-2.78F, -4.2F, 0.42F, 0.58F, 2.97F, 0.84F)
                        .texOffs(47, 233).mirror(false).addBox(-2.78F, -4.12F, 1.15F, 0.58F, 3.93F, 0.74F)
                        .texOffs(31, 195).mirror(false).addBox(2.2F, -4.09F, -2.17F, 0.58F, 4.07F, 0.79F)
                        .texOffs(40, 256).mirror(false).addBox(2.2F, -4.2F, -0.65F, 0.58F, 2.93F, 0.56F)
                        .texOffs(52, 233).mirror(false).addBox(2.2F, -4.55F, 0.27F, 0.58F, 3.73F, 0.73F)
                        .texOffs(45, 256).mirror(false).addBox(2.2F, -4.19F, 1.46F, 0.58F, 2.9F, 0.64F)
                        .texOffs(5, 309).mirror(false).addBox(-1.92F, -3.45F, -2.64F, 3.83F, 1.44F, 0.48F)
                        .texOffs(29, 374).mirror(false).addBox(-1.63F, -0.86F, -2.59F, 3.26F, 0.96F, 0.48F),
                PartPose.offsetAndRotation(0F, -7.67F, -0.58F, -0.25F, 0F, 0F));
        p_head.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(16, 309).mirror(false).addBox(-1.01F, -0.77F, -0.29F, 2.01F, 1.63F, 0.96F)
                        .texOffs(40, 374).mirror(false).addBox(-0.62F, -0.43F, -0.62F, 1.25F, 0.86F, 0.58F),
                PartPose.offsetAndRotation(1.2F, -2.68F, -2.59F, 0F, -0.22F, -0.28F));
        p_head.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(25, 309).mirror(false).addBox(-1.29F, -0.72F, -0.91F, 2.59F, 0.96F, 1.82F)
                        .texOffs(36, 309).mirror(false).addBox(-0.72F, -1.2F, -0.38F, 1.63F, 0.67F, 1.44F),
                PartPose.offsetAndRotation(1.2F, -3.45F, -2.68F, 0.12F, -0.22F, -0.38F));
        p_head.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(45, 309).mirror(false).addBox(-0.67F, -0.58F, -0.58F, 1.34F, 1.73F, 0.96F),
                PartPose.offsetAndRotation(1.82F, -1.73F, -2.4F, 0.1F, -0.35F, 0.3F));
        PartDefinition p_d155 = p_head.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(47, 374).mirror(false).addBox(-0.38F, -0.86F, -0.38F, 0.77F, 0.96F, 0.77F)
                        .texOffs(52, 374).mirror(false).addBox(-0.25F, -1.44F, -0.25F, 0.51F, 0.67F, 0.51F),
                PartPose.offsetAndRotation(2.59F, -1.15F, -0.58F, 0.3F, 0F, 1.2F));
        p_d155.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(57, 374).mirror(false).addBox(-0.13F, -0.65F, -0.13F, 0.26F, 0.65F, 0.26F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        p_head.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(52, 309).mirror().addBox(-1.01F, -0.77F, -0.29F, 2.01F, 1.63F, 0.96F)
                        .texOffs(0, 377).mirror().addBox(-0.62F, -0.43F, -0.62F, 1.25F, 0.86F, 0.58F),
                PartPose.offsetAndRotation(-1.2F, -2.68F, -2.59F, 0F, 0.22F, 0.28F));
        p_head.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(0, 313).mirror().addBox(-1.29F, -0.72F, -0.91F, 2.59F, 0.96F, 1.82F)
                        .texOffs(11, 313).mirror().addBox(-0.72F, -1.2F, -0.38F, 1.63F, 0.67F, 1.44F),
                PartPose.offsetAndRotation(-1.2F, -3.45F, -2.68F, 0.12F, 0.22F, 0.38F));
        p_head.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(20, 313).mirror(false).addBox(-0.67F, -0.58F, -0.58F, 1.34F, 1.73F, 0.96F),
                PartPose.offsetAndRotation(-1.82F, -1.73F, -2.4F, 0.1F, 0.35F, -0.3F));
        PartDefinition p_d160 = p_head.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(7, 377).mirror(false).addBox(-0.38F, -0.86F, -0.38F, 0.77F, 0.96F, 0.77F)
                        .texOffs(12, 377).mirror(false).addBox(-0.25F, -1.44F, -0.25F, 0.51F, 0.67F, 0.51F),
                PartPose.offsetAndRotation(-2.59F, -1.15F, -0.58F, 0.3F, 0F, -1.2F));
        p_d160.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(17, 377).mirror(false).addBox(-0.13F, -0.65F, -0.13F, 0.26F, 0.65F, 0.26F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        p_head.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(27, 313).mirror(false).addBox(-0.43F, 0F, -0.67F, 0.86F, 1.82F, 0.96F),
                PartPose.offsetAndRotation(0F, -2.78F, -2.68F, -0.18F, 0F, 0F));
        PartDefinition p_d163 = p_head.addOrReplaceChild("d163", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.34F, -0.91F, -2.64F, 3.142F, 0F, 0F));
        PartDefinition p_d164 = p_d163.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(22, 377).mirror(false).addBox(-0.22F, -0.35F, -0.22F, 0.43F, 0.38F, 0.43F)
                        .texOffs(27, 377).mirror(false).addBox(-0.14F, -0.58F, -0.14F, 0.28F, 0.27F, 0.28F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d164.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(32, 377).mirror(false).addBox(-0.07F, -0.26F, -0.07F, 0.15F, 0.26F, 0.15F),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d166 = p_head.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(37, 377).mirror(false).addBox(-0.2F, -0.39F, -0.2F, 0.4F, 0.43F, 0.4F)
                        .texOffs(42, 377).mirror(false).addBox(-0.13F, -0.65F, -0.13F, 0.27F, 0.3F, 0.27F),
                PartPose.offsetAndRotation(-1.05F, 0.14F, -2.59F, 0F, 0F, 0F));
        p_d166.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(47, 377).mirror(false).addBox(-0.07F, -0.29F, -0.07F, 0.14F, 0.29F, 0.14F),
                PartPose.offsetAndRotation(0F, -0.62F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d168 = p_head.addOrReplaceChild("d168", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.67F, -0.91F, -2.64F, 3.142F, 0F, 0F));
        PartDefinition p_d169 = p_d168.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(52, 377).mirror(false).addBox(-0.22F, -0.47F, -0.22F, 0.43F, 0.53F, 0.43F)
                        .texOffs(57, 377).mirror(false).addBox(-0.14F, -0.79F, -0.14F, 0.28F, 0.37F, 0.28F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d169.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(0, 380).mirror(false).addBox(-0.07F, -0.36F, -0.07F, 0.15F, 0.36F, 0.15F),
                PartPose.offsetAndRotation(0F, -0.76F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d171 = p_head.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(5, 380).mirror(false).addBox(-0.2F, -0.26F, -0.2F, 0.4F, 0.29F, 0.4F)
                        .texOffs(10, 380).mirror(false).addBox(-0.13F, -0.43F, -0.13F, 0.27F, 0.2F, 0.27F),
                PartPose.offsetAndRotation(-0.48F, 0.14F, -2.59F, 0F, 0F, 0F));
        p_d171.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(15, 380).mirror(false).addBox(-0.07F, -0.2F, -0.07F, 0.14F, 0.2F, 0.14F),
                PartPose.offsetAndRotation(0F, -0.41F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d173 = p_head.addOrReplaceChild("d173", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.91F, -2.64F, 3.142F, 0F, 0F));
        PartDefinition p_d174 = p_d173.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(20, 380).mirror(false).addBox(-0.22F, -0.35F, -0.22F, 0.43F, 0.38F, 0.43F)
                        .texOffs(25, 380).mirror(false).addBox(-0.14F, -0.58F, -0.14F, 0.28F, 0.27F, 0.28F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d174.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(30, 380).mirror(false).addBox(-0.07F, -0.26F, -0.07F, 0.15F, 0.26F, 0.15F),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d176 = p_head.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(35, 380).mirror(false).addBox(-0.2F, -0.39F, -0.2F, 0.4F, 0.43F, 0.4F)
                        .texOffs(40, 380).mirror(false).addBox(-0.13F, -0.65F, -0.13F, 0.27F, 0.3F, 0.27F),
                PartPose.offsetAndRotation(0.1F, 0.14F, -2.59F, 0F, 0F, 0F));
        p_d176.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(45, 380).mirror(false).addBox(-0.07F, -0.29F, -0.07F, 0.14F, 0.29F, 0.14F),
                PartPose.offsetAndRotation(0F, -0.62F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d178 = p_head.addOrReplaceChild("d178", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.67F, -0.91F, -2.64F, 3.142F, 0F, 0F));
        PartDefinition p_d179 = p_d178.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(50, 380).mirror(false).addBox(-0.22F, -0.47F, -0.22F, 0.43F, 0.53F, 0.43F)
                        .texOffs(55, 380).mirror(false).addBox(-0.14F, -0.79F, -0.14F, 0.28F, 0.37F, 0.28F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d179.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(60, 380).mirror(false).addBox(-0.07F, -0.36F, -0.07F, 0.15F, 0.36F, 0.15F),
                PartPose.offsetAndRotation(0F, -0.76F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d181 = p_head.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(0, 383).mirror(false).addBox(-0.2F, -0.26F, -0.2F, 0.4F, 0.29F, 0.4F)
                        .texOffs(5, 383).mirror(false).addBox(-0.13F, -0.43F, -0.13F, 0.27F, 0.2F, 0.27F),
                PartPose.offsetAndRotation(0.67F, 0.14F, -2.59F, 0F, 0F, 0F));
        p_d181.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(10, 383).mirror(false).addBox(-0.07F, -0.2F, -0.07F, 0.14F, 0.2F, 0.14F),
                PartPose.offsetAndRotation(0F, -0.41F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d183 = p_head.addOrReplaceChild("d183", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.34F, -0.91F, -2.64F, 3.142F, 0F, 0F));
        PartDefinition p_d184 = p_d183.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(15, 383).mirror(false).addBox(-0.22F, -0.35F, -0.22F, 0.43F, 0.38F, 0.43F)
                        .texOffs(20, 383).mirror(false).addBox(-0.14F, -0.58F, -0.14F, 0.28F, 0.27F, 0.28F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d184.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(25, 383).mirror(false).addBox(-0.07F, -0.26F, -0.07F, 0.15F, 0.26F, 0.15F),
                PartPose.offsetAndRotation(0F, -0.55F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d186 = p_head.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(30, 383).mirror(false).addBox(-0.2F, -0.39F, -0.2F, 0.4F, 0.43F, 0.4F)
                        .texOffs(35, 383).mirror(false).addBox(-0.13F, -0.65F, -0.13F, 0.27F, 0.3F, 0.27F),
                PartPose.offsetAndRotation(1.25F, 0.14F, -2.59F, 0F, 0F, 0F));
        p_d186.addOrReplaceChild("d187", CubeListBuilder.create()
                        .texOffs(40, 383).mirror(false).addBox(-0.07F, -0.29F, -0.07F, 0.14F, 0.29F, 0.14F),
                PartPose.offsetAndRotation(0F, -0.62F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d188 = p_head.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(0, 239).mirror(false).addBox(-1.82F, 0F, -1.15F, 3.64F, 1.05F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.1F, -1.73F, 0.08F, 0F, 0F));
        p_d188.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(32, 313).mirror(false).addBox(-0.38F, 0F, -0.24F, 0.77F, 1.6F, 0.48F)
                        .texOffs(37, 313).mirror(false).addBox(-0.22F, 1.35F, -0.15F, 0.44F, 1.15F, 0.31F),
                PartPose.offsetAndRotation(-1.34F, 0.77F, -0.77F, 0.15F, 0F, 0.14F));
        p_d188.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(50, 256).mirror(false).addBox(-0.38F, 0F, -0.24F, 0.77F, 2.33F, 0.48F)
                        .texOffs(42, 313).mirror(false).addBox(-0.22F, 1.97F, -0.15F, 0.44F, 1.68F, 0.31F),
                PartPose.offsetAndRotation(-0.67F, 0.77F, -0.77F, 0.15F, 0F, 0.07F));
        p_d188.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(15, 239).mirror(false).addBox(-0.38F, 0F, -0.24F, 0.77F, 3.07F, 0.48F)
                        .texOffs(55, 256).mirror(false).addBox(-0.22F, 2.59F, -0.15F, 0.44F, 2.2F, 0.31F),
                PartPose.offsetAndRotation(0F, 0.77F, -0.77F, 0.15F, 0F, 0F));
        p_d188.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(47, 313).mirror(false).addBox(-0.38F, 0F, -0.24F, 0.77F, 1.6F, 0.48F)
                        .texOffs(52, 313).mirror(false).addBox(-0.22F, 1.35F, -0.15F, 0.44F, 1.15F, 0.31F),
                PartPose.offsetAndRotation(0.67F, 0.77F, -0.77F, 0.15F, 0F, -0.07F));
        p_d188.addOrReplaceChild("d193", CubeListBuilder.create()
                        .texOffs(60, 256).mirror(false).addBox(-0.38F, 0F, -0.24F, 0.77F, 2.33F, 0.48F)
                        .texOffs(57, 313).mirror(false).addBox(-0.22F, 1.97F, -0.15F, 0.44F, 1.68F, 0.31F),
                PartPose.offsetAndRotation(1.34F, 0.77F, -0.77F, 0.15F, 0F, -0.14F));
        PartDefinition p_crown_0 = p_head.addOrReplaceChild("crown_0", CubeListBuilder.create()
                        .texOffs(36, 195).mirror(false).addBox(-0.58F, -2.88F, -0.58F, 1.15F, 3.16F, 1.15F),
                PartPose.offsetAndRotation(0F, -4.41F, 0F, -0.2F, 0F, 0F));
        PartDefinition p_d194 = p_crown_0.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(0, 261).mirror(false).addBox(-0.43F, -2.88F, -0.43F, 0.86F, 2.88F, 0.86F),
                PartPose.offsetAndRotation(0F, -2.59F, 0F, -0.25F, 0F, 0F));
        PartDefinition p_d195 = p_d194.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(45, 383).mirror(false).addBox(-0.34F, -0.86F, -0.34F, 0.67F, 0.96F, 0.67F)
                        .texOffs(50, 383).mirror(false).addBox(-0.22F, -1.44F, -0.22F, 0.44F, 0.67F, 0.44F),
                PartPose.offsetAndRotation(0F, -2.59F, 0F, 0.1F, 0F, 0F));
        p_d195.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(55, 383).mirror(false).addBox(-0.11F, -0.65F, -0.11F, 0.23F, 0.65F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d197 = p_crown_0.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(0, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -2.01F, 0F, 0.3F, 0F, 0.85F));
        PartDefinition p_d198 = p_d197.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(60, 383).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(0, 386).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d198.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(5, 386).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d200 = p_crown_0.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(5, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -3.16F, 0F, -0.3F, 0F, -0.85F));
        PartDefinition p_d201 = p_d200.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(10, 386).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(15, 386).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d201.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(20, 386).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_crown_1 = p_head.addOrReplaceChild("crown_1", CubeListBuilder.create()
                        .texOffs(20, 239).mirror(false).addBox(-0.58F, -2.4F, -0.58F, 1.15F, 2.68F, 1.15F),
                PartPose.offsetAndRotation(-1.92F, -4.41F, 0.48F, -0.1F, 0F, -0.6F));
        PartDefinition p_d203 = p_crown_1.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(5, 261).mirror(false).addBox(-0.43F, -2.4F, -0.43F, 0.86F, 2.4F, 0.86F),
                PartPose.offsetAndRotation(0F, -2.16F, 0F, -0.25F, 0F, -0.24F));
        PartDefinition p_d204 = p_d203.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(25, 386).mirror(false).addBox(-0.34F, -0.86F, -0.34F, 0.67F, 0.96F, 0.67F)
                        .texOffs(30, 386).mirror(false).addBox(-0.22F, -1.44F, -0.22F, 0.44F, 0.67F, 0.44F),
                PartPose.offsetAndRotation(0F, -2.16F, 0F, 0.1F, 0F, 0F));
        p_d204.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(35, 386).mirror(false).addBox(-0.11F, -0.65F, -0.11F, 0.23F, 0.65F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d206 = p_crown_1.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(10, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0.3F, 0F, 0.85F));
        PartDefinition p_d207 = p_d206.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(40, 386).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(45, 386).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d207.addOrReplaceChild("d208", CubeListBuilder.create()
                        .texOffs(50, 386).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d209 = p_crown_1.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(15, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -2.64F, 0F, -0.3F, 0F, -0.85F));
        PartDefinition p_d210 = p_d209.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(55, 386).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(60, 386).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d210.addOrReplaceChild("d211", CubeListBuilder.create()
                        .texOffs(0, 389).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_crown_2 = p_head.addOrReplaceChild("crown_2", CubeListBuilder.create()
                        .texOffs(29, 239).mirror(false).addBox(-0.58F, -2.4F, -0.58F, 1.15F, 2.68F, 1.15F),
                PartPose.offsetAndRotation(1.92F, -4.41F, 0.48F, -0.1F, 0F, 0.6F));
        PartDefinition p_d212 = p_crown_2.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(10, 261).mirror(false).addBox(-0.43F, -2.4F, -0.43F, 0.86F, 2.4F, 0.86F),
                PartPose.offsetAndRotation(0F, -2.16F, 0F, -0.25F, 0F, 0.24F));
        PartDefinition p_d213 = p_d212.addOrReplaceChild("d213", CubeListBuilder.create()
                        .texOffs(5, 389).mirror(false).addBox(-0.34F, -0.86F, -0.34F, 0.67F, 0.96F, 0.67F)
                        .texOffs(10, 389).mirror(false).addBox(-0.22F, -1.44F, -0.22F, 0.44F, 0.67F, 0.44F),
                PartPose.offsetAndRotation(0F, -2.16F, 0F, 0.1F, 0F, 0F));
        p_d213.addOrReplaceChild("d214", CubeListBuilder.create()
                        .texOffs(15, 389).mirror(false).addBox(-0.11F, -0.65F, -0.11F, 0.23F, 0.65F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d215 = p_crown_2.addOrReplaceChild("d215", CubeListBuilder.create()
                        .texOffs(20, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0.3F, 0F, 0.85F));
        PartDefinition p_d216 = p_d215.addOrReplaceChild("d216", CubeListBuilder.create()
                        .texOffs(20, 389).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(25, 389).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d216.addOrReplaceChild("d217", CubeListBuilder.create()
                        .texOffs(30, 389).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d218 = p_crown_2.addOrReplaceChild("d218", CubeListBuilder.create()
                        .texOffs(25, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -2.64F, 0F, -0.3F, 0F, -0.85F));
        PartDefinition p_d219 = p_d218.addOrReplaceChild("d219", CubeListBuilder.create()
                        .texOffs(35, 389).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(40, 389).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d219.addOrReplaceChild("d220", CubeListBuilder.create()
                        .texOffs(45, 389).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_crown_3 = p_head.addOrReplaceChild("crown_3", CubeListBuilder.create()
                        .texOffs(38, 239).mirror(false).addBox(-0.58F, -1.92F, -0.58F, 1.15F, 2.2F, 1.15F),
                PartPose.offsetAndRotation(-0.96F, -4.41F, 1.92F, -0.8F, 0F, -0.3F));
        PartDefinition p_d221 = p_crown_3.addOrReplaceChild("d221", CubeListBuilder.create()
                        .texOffs(30, 317).mirror(false).addBox(-0.43F, -1.92F, -0.43F, 0.86F, 1.92F, 0.86F),
                PartPose.offsetAndRotation(0F, -1.73F, 0F, -0.25F, 0F, -0.12F));
        PartDefinition p_d222 = p_d221.addOrReplaceChild("d222", CubeListBuilder.create()
                        .texOffs(50, 389).mirror(false).addBox(-0.34F, -0.86F, -0.34F, 0.67F, 0.96F, 0.67F)
                        .texOffs(55, 389).mirror(false).addBox(-0.22F, -1.44F, -0.22F, 0.44F, 0.67F, 0.44F),
                PartPose.offsetAndRotation(0F, -1.73F, 0F, 0.1F, 0F, 0F));
        p_d222.addOrReplaceChild("d223", CubeListBuilder.create()
                        .texOffs(60, 389).mirror(false).addBox(-0.11F, -0.65F, -0.11F, 0.23F, 0.65F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d224 = p_crown_3.addOrReplaceChild("d224", CubeListBuilder.create()
                        .texOffs(35, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -1.34F, 0F, 0.3F, 0F, 0.85F));
        PartDefinition p_d225 = p_d224.addOrReplaceChild("d225", CubeListBuilder.create()
                        .texOffs(0, 392).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(5, 392).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d225.addOrReplaceChild("d226", CubeListBuilder.create()
                        .texOffs(10, 392).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d227 = p_crown_3.addOrReplaceChild("d227", CubeListBuilder.create()
                        .texOffs(40, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -2.11F, 0F, -0.3F, 0F, -0.85F));
        PartDefinition p_d228 = p_d227.addOrReplaceChild("d228", CubeListBuilder.create()
                        .texOffs(15, 392).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(20, 392).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d228.addOrReplaceChild("d229", CubeListBuilder.create()
                        .texOffs(25, 392).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_crown_4 = p_head.addOrReplaceChild("crown_4", CubeListBuilder.create()
                        .texOffs(47, 239).mirror(false).addBox(-0.58F, -1.92F, -0.58F, 1.15F, 2.2F, 1.15F),
                PartPose.offsetAndRotation(1.15F, -4.41F, 1.92F, -0.8F, 0F, 0.3F));
        PartDefinition p_d230 = p_crown_4.addOrReplaceChild("d230", CubeListBuilder.create()
                        .texOffs(45, 317).mirror(false).addBox(-0.43F, -1.92F, -0.43F, 0.86F, 1.92F, 0.86F),
                PartPose.offsetAndRotation(0F, -1.73F, 0F, -0.25F, 0F, 0.12F));
        PartDefinition p_d231 = p_d230.addOrReplaceChild("d231", CubeListBuilder.create()
                        .texOffs(30, 392).mirror(false).addBox(-0.34F, -0.86F, -0.34F, 0.67F, 0.96F, 0.67F)
                        .texOffs(35, 392).mirror(false).addBox(-0.22F, -1.44F, -0.22F, 0.44F, 0.67F, 0.44F),
                PartPose.offsetAndRotation(0F, -1.73F, 0F, 0.1F, 0F, 0F));
        p_d231.addOrReplaceChild("d232", CubeListBuilder.create()
                        .texOffs(40, 392).mirror(false).addBox(-0.11F, -0.65F, -0.11F, 0.23F, 0.65F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d233 = p_crown_4.addOrReplaceChild("d233", CubeListBuilder.create()
                        .texOffs(50, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -1.34F, 0F, 0.3F, 0F, 0.85F));
        PartDefinition p_d234 = p_d233.addOrReplaceChild("d234", CubeListBuilder.create()
                        .texOffs(45, 392).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(50, 392).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d234.addOrReplaceChild("d235", CubeListBuilder.create()
                        .texOffs(55, 392).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d236 = p_crown_4.addOrReplaceChild("d236", CubeListBuilder.create()
                        .texOffs(55, 317).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 1.82F, 0.58F),
                PartPose.offsetAndRotation(0F, -2.11F, 0F, -0.3F, 0F, -0.85F));
        PartDefinition p_d237 = p_d236.addOrReplaceChild("d237", CubeListBuilder.create()
                        .texOffs(60, 392).mirror(false).addBox(-0.24F, -0.52F, -0.24F, 0.48F, 0.58F, 0.48F)
                        .texOffs(0, 395).mirror(false).addBox(-0.16F, -0.86F, -0.16F, 0.32F, 0.4F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.63F, 0F, 0F, 0F, 0F));
        p_d237.addOrReplaceChild("d238", CubeListBuilder.create()
                        .texOffs(5, 395).mirror(false).addBox(-0.08F, -0.39F, -0.08F, 0.16F, 0.39F, 0.16F),
                PartPose.offsetAndRotation(0F, -0.83F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_6 = p_chest.addOrReplaceChild("thorn_6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.64F, -3.83F, 0F, 0F, 0F, -1.1F));
        PartDefinition p_d239 = p_thorn_6.addOrReplaceChild("d239", CubeListBuilder.create()
                        .texOffs(15, 261).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(60, 317).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d239.addOrReplaceChild("d240", CubeListBuilder.create()
                        .texOffs(0, 321).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_7 = p_chest.addOrReplaceChild("thorn_7", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.64F, -2.88F, 0.96F, 0F, 0F, 1.1F));
        PartDefinition p_d241 = p_thorn_7.addOrReplaceChild("d241", CubeListBuilder.create()
                        .texOffs(24, 261).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(5, 321).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d241.addOrReplaceChild("d242", CubeListBuilder.create()
                        .texOffs(10, 321).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_8 = p_chest.addOrReplaceChild("thorn_8", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.49F, -6.13F, -2.68F, 1.1F, 0F, 0F));
        PartDefinition p_d243 = p_thorn_8.addOrReplaceChild("d243", CubeListBuilder.create()
                        .texOffs(33, 261).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(15, 321).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d243.addOrReplaceChild("d244", CubeListBuilder.create()
                        .texOffs(20, 321).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_9 = p_chest.addOrReplaceChild("thorn_9", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.68F, -0.96F, -2.49F, 1F, 0F, 0.3F));
        PartDefinition p_d245 = p_thorn_9.addOrReplaceChild("d245", CubeListBuilder.create()
                        .texOffs(42, 261).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(25, 321).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d245.addOrReplaceChild("d246", CubeListBuilder.create()
                        .texOffs(30, 321).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_10 = p_chest.addOrReplaceChild("thorn_10", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -6.71F, 3.07F, -1.1F, 0F, 0F));
        PartDefinition p_d247 = p_thorn_10.addOrReplaceChild("d247", CubeListBuilder.create()
                        .texOffs(51, 261).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(35, 321).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d247.addOrReplaceChild("d248", CubeListBuilder.create()
                        .texOffs(40, 321).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_11 = p_chest.addOrReplaceChild("thorn_11", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.3F, -0.96F, 2.88F, -1F, 0F, -0.5F));
        PartDefinition p_d249 = p_thorn_11.addOrReplaceChild("d249", CubeListBuilder.create()
                        .texOffs(0, 266).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(45, 321).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d249.addOrReplaceChild("d250", CubeListBuilder.create()
                        .texOffs(50, 321).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_12 = p_chest.addOrReplaceChild("thorn_12", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.73F, -4.22F, 3.07F, -1.1F, 0F, 0.3F));
        PartDefinition p_d251 = p_thorn_12.addOrReplaceChild("d251", CubeListBuilder.create()
                        .texOffs(9, 266).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(55, 321).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d251.addOrReplaceChild("d252", CubeListBuilder.create()
                        .texOffs(60, 321).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(45, 195).mirror(false).addBox(-1.73F, -1.33F, -1.14F, 3.45F, 2.28F, 2.28F)
                        .texOffs(10, 165).mirror(false).addBox(-1.14F, -1.92F, -1.14F, 2.28F, 3.45F, 2.28F)
                        .texOffs(23, 165).mirror(false).addBox(-1.14F, -1.33F, -1.73F, 2.28F, 2.28F, 3.45F)
                        .texOffs(18, 266).mirror(false).addBox(-1.34F, 7.17F, -0.89F, 2.68F, 1.77F, 1.77F)
                        .texOffs(56, 239).mirror(false).addBox(-0.89F, 6.71F, -0.89F, 1.77F, 2.68F, 1.77F)
                        .texOffs(0, 245).mirror(false).addBox(-0.89F, 7.17F, -1.34F, 1.77F, 1.77F, 2.68F),
                PartPose.offsetAndRotation(4.6F, -6.23F, 0F, -0.25F, 0F, -0.15F));
        p_left_arm.addOrReplaceChild("d253", CubeListBuilder.create()
                        .texOffs(13, 47).mirror(false).addBox(-0.91F, 0F, -0.91F, 1.82F, 8.82F, 1.82F),
                PartPose.offsetAndRotation(0F, -0.58F, 0F, 0.05F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d254", CubeListBuilder.create()
                        .texOffs(22, 47).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 8.82F, 1.05F),
                PartPose.offsetAndRotation(0.67F, -0.58F, -0.58F, -0.05F, 0F, 0.07F));
        p_left_arm.addOrReplaceChild("d255", CubeListBuilder.create()
                        .texOffs(31, 47).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 8.82F, 1.05F),
                PartPose.offsetAndRotation(-0.67F, -0.58F, 0.58F, 0.05F, 0F, -0.07F));
        p_left_arm.addOrReplaceChild("left_arm_thorn", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.96F, 3.83F, 0F, 0F, 0F, 1.1F));
        PartDefinition p_d256 = p_left_arm.addOrReplaceChild("d256", CubeListBuilder.create()
                        .texOffs(0, 325).mirror(false).addBox(-0.43F, -1.04F, -0.43F, 0.86F, 1.15F, 0.86F)
                        .texOffs(10, 395).mirror(false).addBox(-0.28F, -1.73F, -0.28F, 0.57F, 0.81F, 0.57F),
                PartPose.offsetAndRotation(0.86F, 3.64F, 0F, 0F, 0F, 1.15F));
        p_d256.addOrReplaceChild("d257", CubeListBuilder.create()
                        .texOffs(15, 395).mirror(false).addBox(-0.15F, -0.78F, -0.15F, 0.29F, 0.78F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.66F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d258 = p_left_arm.addOrReplaceChild("d258", CubeListBuilder.create()
                        .texOffs(20, 395).mirror(false).addBox(-0.38F, -0.86F, -0.38F, 0.77F, 0.96F, 0.77F)
                        .texOffs(25, 395).mirror(false).addBox(-0.25F, -1.44F, -0.25F, 0.51F, 0.67F, 0.51F),
                PartPose.offsetAndRotation(0F, 6.13F, 0.96F, -1.2F, 0F, 0F));
        p_d258.addOrReplaceChild("d259", CubeListBuilder.create()
                        .texOffs(30, 395).mirror(false).addBox(-0.13F, -0.65F, -0.13F, 0.26F, 0.65F, 0.26F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d260 = p_left_arm.addOrReplaceChild("d260", CubeListBuilder.create()
                        .texOffs(35, 395).mirror(false).addBox(-0.55F, 0F, -0.19F, 1.1F, 0.75F, 0.38F)
                        .texOffs(5, 325).mirror(false).addBox(-0.77F, 0.45F, -0.21F, 1.53F, 1.1F, 0.42F)
                        .texOffs(12, 325).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.21F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(0.77F, 1.53F, -0.58F, -0.3F, 0.6F, -0.6F));
        p_d260.addOrReplaceChild("d261", CubeListBuilder.create()
                        .texOffs(42, 395).mirror(false).addBox(-0.55F, 0F, -0.17F, 1.1F, 0.65F, 0.36F)
                        .texOffs(49, 395).mirror(false).addBox(-0.25F, 0.5F, -0.14F, 0.49F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d262 = p_left_arm.addOrReplaceChild("d262", CubeListBuilder.create()
                        .texOffs(54, 395).mirror(false).addBox(-0.55F, 0F, -0.19F, 1.1F, 0.75F, 0.38F)
                        .texOffs(17, 325).mirror(false).addBox(-0.77F, 0.45F, -0.21F, 1.53F, 1.1F, 0.42F)
                        .texOffs(24, 325).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.21F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(0.77F, 4.98F, -0.58F, -0.3F, 0.6F, -0.6F));
        p_d262.addOrReplaceChild("d263", CubeListBuilder.create()
                        .texOffs(0, 398).mirror(false).addBox(-0.55F, 0F, -0.17F, 1.1F, 0.65F, 0.36F)
                        .texOffs(7, 398).mirror(false).addBox(-0.25F, 0.5F, -0.14F, 0.49F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_left_whip_0 = p_left_arm.addOrReplaceChild("left_whip_0", CubeListBuilder.create()
                        .texOffs(0, 103).mirror(false).addBox(-0.77F, 0F, -0.77F, 1.53F, 6.23F, 1.53F)
                        .texOffs(29, 266).mirror(false).addBox(-0.96F, 5.41F, -0.63F, 1.92F, 1.27F, 1.27F)
                        .texOffs(38, 266).mirror(false).addBox(-0.63F, 5.08F, -0.63F, 1.27F, 1.92F, 1.27F)
                        .texOffs(47, 266).mirror(false).addBox(-0.63F, 5.41F, -0.96F, 1.27F, 1.27F, 1.92F),
                PartPose.offsetAndRotation(0F, 8.24F, 0F, -0.15F, 0F, 0F));
        p_left_whip_0.addOrReplaceChild("d264", CubeListBuilder.create()
                        .texOffs(31, 131).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 6.13F, 0.84F),
                PartPose.offsetAndRotation(0.58F, 0F, -0.58F, 0.05F, 0F, 0.08F));
        PartDefinition p_d265 = p_left_whip_0.addOrReplaceChild("d265", CubeListBuilder.create()
                        .texOffs(12, 398).mirror(false).addBox(-0.34F, -0.73F, -0.34F, 0.67F, 0.81F, 0.67F)
                        .texOffs(17, 398).mirror(false).addBox(-0.22F, -1.22F, -0.22F, 0.44F, 0.57F, 0.44F),
                PartPose.offsetAndRotation(0.4F, 1.34F, -0.66F, -1.15F, 2.6F, 0F));
        p_d265.addOrReplaceChild("d266", CubeListBuilder.create()
                        .texOffs(22, 398).mirror(false).addBox(-0.11F, -0.55F, -0.11F, 0.23F, 0.55F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.17F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d267 = p_left_whip_0.addOrReplaceChild("d267", CubeListBuilder.create()
                        .texOffs(27, 398).mirror(false).addBox(-0.34F, -0.73F, -0.34F, 0.67F, 0.81F, 0.67F)
                        .texOffs(32, 398).mirror(false).addBox(-0.22F, -1.22F, -0.22F, 0.44F, 0.57F, 0.44F),
                PartPose.offsetAndRotation(0.15F, 3.07F, 0.75F, -1.15F, 0.2F, 0F));
        p_d267.addOrReplaceChild("d268", CubeListBuilder.create()
                        .texOffs(37, 398).mirror(false).addBox(-0.11F, -0.55F, -0.11F, 0.23F, 0.55F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.17F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d269 = p_left_whip_0.addOrReplaceChild("d269", CubeListBuilder.create()
                        .texOffs(42, 398).mirror(false).addBox(-0.34F, -0.73F, -0.34F, 0.67F, 0.81F, 0.67F)
                        .texOffs(47, 398).mirror(false).addBox(-0.22F, -1.22F, -0.22F, 0.44F, 0.57F, 0.44F),
                PartPose.offsetAndRotation(-0.73F, 4.6F, -0.24F, -1.15F, 4.4F, 0F));
        p_d269.addOrReplaceChild("d270", CubeListBuilder.create()
                        .texOffs(52, 398).mirror(false).addBox(-0.11F, -0.55F, -0.11F, 0.23F, 0.55F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.17F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_left_whip_1 = p_left_whip_0.addOrReplaceChild("left_whip_1", CubeListBuilder.create()
                        .texOffs(9, 103).mirror(false).addBox(-0.59F, 0F, -0.59F, 1.19F, 6.23F, 1.19F)
                        .texOffs(57, 398).mirror(false).addBox(-0.74F, 5.55F, -0.49F, 1.49F, 0.98F, 0.98F)
                        .texOffs(29, 325).mirror(false).addBox(-0.49F, 5.3F, -0.49F, 0.98F, 1.49F, 0.98F)
                        .texOffs(34, 325).mirror(false).addBox(-0.49F, 5.55F, -0.74F, 0.98F, 0.98F, 1.49F),
                PartPose.offsetAndRotation(0F, 6.04F, 0F, -0.15F, 0F, 0F));
        p_left_whip_1.addOrReplaceChild("d271", CubeListBuilder.create()
                        .texOffs(36, 131).mirror(false).addBox(-0.33F, 0F, -0.33F, 0.65F, 6.13F, 0.65F),
                PartPose.offsetAndRotation(0.45F, 0F, -0.45F, 0.05F, 0F, 0.08F));
        PartDefinition p_d272 = p_left_whip_1.addOrReplaceChild("d272", CubeListBuilder.create()
                        .texOffs(0, 401).mirror(false).addBox(-0.34F, -0.65F, -0.34F, 0.67F, 0.72F, 0.67F)
                        .texOffs(5, 401).mirror(false).addBox(-0.22F, -1.08F, -0.22F, 0.44F, 0.5F, 0.44F),
                PartPose.offsetAndRotation(0.31F, 1.34F, -0.51F, -1.15F, 2.6F, 0F));
        p_d272.addOrReplaceChild("d273", CubeListBuilder.create()
                        .texOffs(10, 401).mirror(false).addBox(-0.11F, -0.49F, -0.11F, 0.23F, 0.49F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.04F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d274 = p_left_whip_1.addOrReplaceChild("d274", CubeListBuilder.create()
                        .texOffs(15, 401).mirror(false).addBox(-0.34F, -0.65F, -0.34F, 0.67F, 0.72F, 0.67F)
                        .texOffs(20, 401).mirror(false).addBox(-0.22F, -1.08F, -0.22F, 0.44F, 0.5F, 0.44F),
                PartPose.offsetAndRotation(0.12F, 3.07F, 0.58F, -1.15F, 0.2F, 0F));
        p_d274.addOrReplaceChild("d275", CubeListBuilder.create()
                        .texOffs(25, 401).mirror(false).addBox(-0.11F, -0.49F, -0.11F, 0.23F, 0.49F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.04F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d276 = p_left_whip_1.addOrReplaceChild("d276", CubeListBuilder.create()
                        .texOffs(30, 401).mirror(false).addBox(-0.34F, -0.65F, -0.34F, 0.67F, 0.72F, 0.67F)
                        .texOffs(35, 401).mirror(false).addBox(-0.22F, -1.08F, -0.22F, 0.44F, 0.5F, 0.44F),
                PartPose.offsetAndRotation(-0.57F, 4.6F, -0.18F, -1.15F, 4.4F, 0F));
        p_d276.addOrReplaceChild("d277", CubeListBuilder.create()
                        .texOffs(40, 401).mirror(false).addBox(-0.11F, -0.49F, -0.11F, 0.23F, 0.49F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.04F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_left_whip_2 = p_left_whip_1.addOrReplaceChild("left_whip_2", CubeListBuilder.create()
                        .texOffs(41, 131).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 6.23F, 0.84F)
                        .texOffs(45, 401).mirror(false).addBox(-0.53F, 5.69F, -0.35F, 1.05F, 0.7F, 0.7F)
                        .texOffs(41, 325).mirror(false).addBox(-0.35F, 5.51F, -0.35F, 0.7F, 1.05F, 0.7F)
                        .texOffs(46, 325).mirror(false).addBox(-0.35F, 5.69F, -0.53F, 0.7F, 0.7F, 1.05F),
                PartPose.offsetAndRotation(0F, 6.04F, 0F, -0.15F, 0F, 0F));
        p_left_whip_2.addOrReplaceChild("d278", CubeListBuilder.create()
                        .texOffs(46, 131).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 6.13F, 0.46F),
                PartPose.offsetAndRotation(0.32F, 0F, -0.32F, 0.05F, 0F, 0.08F));
        PartDefinition p_d279 = p_left_whip_2.addOrReplaceChild("d279", CubeListBuilder.create()
                        .texOffs(52, 401).mirror(false).addBox(-0.34F, -0.56F, -0.34F, 0.67F, 0.62F, 0.67F)
                        .texOffs(57, 401).mirror(false).addBox(-0.22F, -0.93F, -0.22F, 0.44F, 0.44F, 0.44F),
                PartPose.offsetAndRotation(0.22F, 1.34F, -0.36F, -1.15F, 2.6F, 0F));
        p_d279.addOrReplaceChild("d280", CubeListBuilder.create()
                        .texOffs(0, 404).mirror(false).addBox(-0.11F, -0.42F, -0.11F, 0.23F, 0.42F, 0.23F),
                PartPose.offsetAndRotation(0F, -0.9F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d281 = p_left_whip_2.addOrReplaceChild("d281", CubeListBuilder.create()
                        .texOffs(5, 404).mirror(false).addBox(-0.34F, -0.56F, -0.34F, 0.67F, 0.62F, 0.67F)
                        .texOffs(10, 404).mirror(false).addBox(-0.22F, -0.93F, -0.22F, 0.44F, 0.44F, 0.44F),
                PartPose.offsetAndRotation(0.08F, 3.07F, 0.41F, -1.15F, 0.2F, 0F));
        p_d281.addOrReplaceChild("d282", CubeListBuilder.create()
                        .texOffs(15, 404).mirror(false).addBox(-0.11F, -0.42F, -0.11F, 0.23F, 0.42F, 0.23F),
                PartPose.offsetAndRotation(0F, -0.9F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d283 = p_left_whip_2.addOrReplaceChild("d283", CubeListBuilder.create()
                        .texOffs(20, 404).mirror(false).addBox(-0.34F, -0.56F, -0.34F, 0.67F, 0.62F, 0.67F)
                        .texOffs(25, 404).mirror(false).addBox(-0.22F, -0.93F, -0.22F, 0.44F, 0.44F, 0.44F),
                PartPose.offsetAndRotation(-0.4F, 4.6F, -0.13F, -1.15F, 4.4F, 0F));
        p_d283.addOrReplaceChild("d284", CubeListBuilder.create()
                        .texOffs(30, 404).mirror(false).addBox(-0.11F, -0.42F, -0.11F, 0.23F, 0.42F, 0.23F),
                PartPose.offsetAndRotation(0F, -0.9F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d285 = p_left_whip_2.addOrReplaceChild("d285", CubeListBuilder.create()
                        .texOffs(56, 266).mirror(false).addBox(-0.29F, 0F, -0.29F, 0.58F, 2.11F, 0.58F),
                PartPose.offsetAndRotation(0F, 5.94F, 0F, -0.25F, 0F, 0.32F));
        p_d285.addOrReplaceChild("d286", CubeListBuilder.create()
                        .texOffs(53, 325).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.42F, 1.73F, 0.42F),
                PartPose.offsetAndRotation(0F, 1.92F, 0F, 0F, 0F, -0.6F));
        PartDefinition p_d287 = p_left_whip_2.addOrReplaceChild("d287", CubeListBuilder.create()
                        .texOffs(0, 271).mirror(false).addBox(-0.29F, 0F, -0.29F, 0.58F, 2.11F, 0.58F),
                PartPose.offsetAndRotation(0F, 5.94F, 0F, -0.15F, 2.1F, 0.32F));
        p_d287.addOrReplaceChild("d288", CubeListBuilder.create()
                        .texOffs(58, 325).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.42F, 1.73F, 0.42F),
                PartPose.offsetAndRotation(0F, 1.92F, 0F, 0F, 0F, -0.6F));
        PartDefinition p_d289 = p_left_whip_2.addOrReplaceChild("d289", CubeListBuilder.create()
                        .texOffs(5, 271).mirror(false).addBox(-0.29F, 0F, -0.29F, 0.58F, 2.11F, 0.58F),
                PartPose.offsetAndRotation(0F, 5.94F, 0F, -0.05F, 4.2F, 0.32F));
        p_d289.addOrReplaceChild("d290", CubeListBuilder.create()
                        .texOffs(0, 329).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.42F, 1.73F, 0.42F),
                PartPose.offsetAndRotation(0F, 1.92F, 0F, 0F, 0F, -0.6F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 202).mirror(false).addBox(-1.73F, -1.33F, -1.14F, 3.45F, 2.28F, 2.28F)
                        .texOffs(38, 165).mirror(false).addBox(-1.14F, -1.92F, -1.14F, 2.28F, 3.45F, 2.28F)
                        .texOffs(0, 173).mirror(false).addBox(-1.14F, -1.33F, -1.73F, 2.28F, 2.28F, 3.45F)
                        .texOffs(10, 271).mirror(false).addBox(-1.34F, 7.17F, -0.89F, 2.68F, 1.77F, 1.77F)
                        .texOffs(11, 245).mirror(false).addBox(-0.89F, 6.71F, -0.89F, 1.77F, 2.68F, 1.77F)
                        .texOffs(20, 245).mirror(false).addBox(-0.89F, 7.17F, -1.34F, 1.77F, 1.77F, 2.68F),
                PartPose.offsetAndRotation(-4.6F, -6.23F, 0F, -0.25F, 0F, 0.15F));
        p_right_arm.addOrReplaceChild("d291", CubeListBuilder.create()
                        .texOffs(40, 47).mirror(false).addBox(-0.91F, 0F, -0.91F, 1.82F, 8.82F, 1.82F),
                PartPose.offsetAndRotation(0F, -0.58F, 0F, 0.05F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d292", CubeListBuilder.create()
                        .texOffs(49, 47).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 8.82F, 1.05F),
                PartPose.offsetAndRotation(-0.67F, -0.58F, -0.58F, -0.05F, 0F, -0.07F));
        p_right_arm.addOrReplaceChild("d293", CubeListBuilder.create()
                        .texOffs(0, 59).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.05F, 8.82F, 1.05F),
                PartPose.offsetAndRotation(0.67F, -0.58F, 0.58F, 0.05F, 0F, 0.07F));
        p_right_arm.addOrReplaceChild("right_arm_thorn", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.96F, 3.83F, 0F, 0F, 0F, -1.1F));
        PartDefinition p_d294 = p_right_arm.addOrReplaceChild("d294", CubeListBuilder.create()
                        .texOffs(5, 329).mirror(false).addBox(-0.43F, -1.04F, -0.43F, 0.86F, 1.15F, 0.86F)
                        .texOffs(35, 404).mirror(false).addBox(-0.28F, -1.73F, -0.28F, 0.57F, 0.81F, 0.57F),
                PartPose.offsetAndRotation(-0.86F, 3.64F, 0F, 0F, 0F, -1.15F));
        p_d294.addOrReplaceChild("d295", CubeListBuilder.create()
                        .texOffs(40, 404).mirror(false).addBox(-0.15F, -0.78F, -0.15F, 0.29F, 0.78F, 0.29F),
                PartPose.offsetAndRotation(0F, -1.66F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d296 = p_right_arm.addOrReplaceChild("d296", CubeListBuilder.create()
                        .texOffs(45, 404).mirror(false).addBox(-0.38F, -0.86F, -0.38F, 0.77F, 0.96F, 0.77F)
                        .texOffs(50, 404).mirror(false).addBox(-0.25F, -1.44F, -0.25F, 0.51F, 0.67F, 0.51F),
                PartPose.offsetAndRotation(0F, 6.13F, 0.96F, -1.2F, 0F, 0F));
        p_d296.addOrReplaceChild("d297", CubeListBuilder.create()
                        .texOffs(55, 404).mirror(false).addBox(-0.13F, -0.65F, -0.13F, 0.26F, 0.65F, 0.26F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d298 = p_right_arm.addOrReplaceChild("d298", CubeListBuilder.create()
                        .texOffs(0, 407).mirror(false).addBox(-0.55F, 0F, -0.19F, 1.1F, 0.75F, 0.38F)
                        .texOffs(10, 329).mirror(false).addBox(-0.77F, 0.45F, -0.21F, 1.53F, 1.1F, 0.42F)
                        .texOffs(17, 329).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.21F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(-0.77F, 1.53F, -0.58F, -0.3F, 0.6F, 0.6F));
        p_d298.addOrReplaceChild("d299", CubeListBuilder.create()
                        .texOffs(7, 407).mirror(false).addBox(-0.55F, 0F, -0.17F, 1.1F, 0.65F, 0.36F)
                        .texOffs(14, 407).mirror(false).addBox(-0.25F, 0.5F, -0.14F, 0.49F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d300 = p_right_arm.addOrReplaceChild("d300", CubeListBuilder.create()
                        .texOffs(19, 407).mirror(false).addBox(-0.55F, 0F, -0.19F, 1.1F, 0.75F, 0.38F)
                        .texOffs(22, 329).mirror(false).addBox(-0.77F, 0.45F, -0.21F, 1.53F, 1.1F, 0.42F)
                        .texOffs(29, 329).mirror(false).addBox(-0.11F, 0F, 0.12F, 0.21F, 1.5F, 0.24F),
                PartPose.offsetAndRotation(-0.77F, 4.98F, -0.58F, -0.3F, 0.6F, 0.6F));
        p_d300.addOrReplaceChild("d301", CubeListBuilder.create()
                        .texOffs(26, 407).mirror(false).addBox(-0.55F, 0F, -0.17F, 1.1F, 0.65F, 0.36F)
                        .texOffs(33, 407).mirror(false).addBox(-0.25F, 0.5F, -0.14F, 0.49F, 0.6F, 0.31F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_right_whip_0 = p_right_arm.addOrReplaceChild("right_whip_0", CubeListBuilder.create()
                        .texOffs(18, 103).mirror(false).addBox(-0.77F, 0F, -0.77F, 1.53F, 6.23F, 1.53F)
                        .texOffs(21, 271).mirror(false).addBox(-0.96F, 5.41F, -0.63F, 1.92F, 1.27F, 1.27F)
                        .texOffs(30, 271).mirror(false).addBox(-0.63F, 5.08F, -0.63F, 1.27F, 1.92F, 1.27F)
                        .texOffs(39, 271).mirror(false).addBox(-0.63F, 5.41F, -0.96F, 1.27F, 1.27F, 1.92F),
                PartPose.offsetAndRotation(0F, 8.24F, 0F, -0.15F, 0F, 0F));
        p_right_whip_0.addOrReplaceChild("d302", CubeListBuilder.create()
                        .texOffs(51, 131).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 6.13F, 0.84F),
                PartPose.offsetAndRotation(-0.58F, 0F, -0.58F, 0.05F, 0F, -0.08F));
        PartDefinition p_d303 = p_right_whip_0.addOrReplaceChild("d303", CubeListBuilder.create()
                        .texOffs(38, 407).mirror(false).addBox(-0.34F, -0.73F, -0.34F, 0.67F, 0.81F, 0.67F)
                        .texOffs(43, 407).mirror(false).addBox(-0.22F, -1.22F, -0.22F, 0.44F, 0.57F, 0.44F),
                PartPose.offsetAndRotation(0.4F, 1.34F, -0.66F, -1.15F, 2.6F, 0F));
        p_d303.addOrReplaceChild("d304", CubeListBuilder.create()
                        .texOffs(48, 407).mirror(false).addBox(-0.11F, -0.55F, -0.11F, 0.23F, 0.55F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.17F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d305 = p_right_whip_0.addOrReplaceChild("d305", CubeListBuilder.create()
                        .texOffs(53, 407).mirror(false).addBox(-0.34F, -0.73F, -0.34F, 0.67F, 0.81F, 0.67F)
                        .texOffs(58, 407).mirror(false).addBox(-0.22F, -1.22F, -0.22F, 0.44F, 0.57F, 0.44F),
                PartPose.offsetAndRotation(0.15F, 3.07F, 0.75F, -1.15F, 0.2F, 0F));
        p_d305.addOrReplaceChild("d306", CubeListBuilder.create()
                        .texOffs(0, 410).mirror(false).addBox(-0.11F, -0.55F, -0.11F, 0.23F, 0.55F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.17F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d307 = p_right_whip_0.addOrReplaceChild("d307", CubeListBuilder.create()
                        .texOffs(5, 410).mirror(false).addBox(-0.34F, -0.73F, -0.34F, 0.67F, 0.81F, 0.67F)
                        .texOffs(10, 410).mirror(false).addBox(-0.22F, -1.22F, -0.22F, 0.44F, 0.57F, 0.44F),
                PartPose.offsetAndRotation(-0.73F, 4.6F, -0.24F, -1.15F, 4.4F, 0F));
        p_d307.addOrReplaceChild("d308", CubeListBuilder.create()
                        .texOffs(15, 410).mirror(false).addBox(-0.11F, -0.55F, -0.11F, 0.23F, 0.55F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.17F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_right_whip_1 = p_right_whip_0.addOrReplaceChild("right_whip_1", CubeListBuilder.create()
                        .texOffs(27, 103).mirror(false).addBox(-0.59F, 0F, -0.59F, 1.19F, 6.23F, 1.19F)
                        .texOffs(20, 410).mirror(false).addBox(-0.74F, 5.55F, -0.49F, 1.49F, 0.98F, 0.98F)
                        .texOffs(34, 329).mirror(false).addBox(-0.49F, 5.3F, -0.49F, 0.98F, 1.49F, 0.98F)
                        .texOffs(39, 329).mirror(false).addBox(-0.49F, 5.55F, -0.74F, 0.98F, 0.98F, 1.49F),
                PartPose.offsetAndRotation(0F, 6.04F, 0F, -0.15F, 0F, 0F));
        p_right_whip_1.addOrReplaceChild("d309", CubeListBuilder.create()
                        .texOffs(56, 131).mirror(false).addBox(-0.33F, 0F, -0.33F, 0.65F, 6.13F, 0.65F),
                PartPose.offsetAndRotation(-0.45F, 0F, -0.45F, 0.05F, 0F, -0.08F));
        PartDefinition p_d310 = p_right_whip_1.addOrReplaceChild("d310", CubeListBuilder.create()
                        .texOffs(27, 410).mirror(false).addBox(-0.34F, -0.65F, -0.34F, 0.67F, 0.72F, 0.67F)
                        .texOffs(32, 410).mirror(false).addBox(-0.22F, -1.08F, -0.22F, 0.44F, 0.5F, 0.44F),
                PartPose.offsetAndRotation(0.31F, 1.34F, -0.51F, -1.15F, 2.6F, 0F));
        p_d310.addOrReplaceChild("d311", CubeListBuilder.create()
                        .texOffs(37, 410).mirror(false).addBox(-0.11F, -0.49F, -0.11F, 0.23F, 0.49F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.04F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d312 = p_right_whip_1.addOrReplaceChild("d312", CubeListBuilder.create()
                        .texOffs(42, 410).mirror(false).addBox(-0.34F, -0.65F, -0.34F, 0.67F, 0.72F, 0.67F)
                        .texOffs(47, 410).mirror(false).addBox(-0.22F, -1.08F, -0.22F, 0.44F, 0.5F, 0.44F),
                PartPose.offsetAndRotation(0.12F, 3.07F, 0.58F, -1.15F, 0.2F, 0F));
        p_d312.addOrReplaceChild("d313", CubeListBuilder.create()
                        .texOffs(52, 410).mirror(false).addBox(-0.11F, -0.49F, -0.11F, 0.23F, 0.49F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.04F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d314 = p_right_whip_1.addOrReplaceChild("d314", CubeListBuilder.create()
                        .texOffs(57, 410).mirror(false).addBox(-0.34F, -0.65F, -0.34F, 0.67F, 0.72F, 0.67F)
                        .texOffs(0, 413).mirror(false).addBox(-0.22F, -1.08F, -0.22F, 0.44F, 0.5F, 0.44F),
                PartPose.offsetAndRotation(-0.57F, 4.6F, -0.18F, -1.15F, 4.4F, 0F));
        p_d314.addOrReplaceChild("d315", CubeListBuilder.create()
                        .texOffs(5, 413).mirror(false).addBox(-0.11F, -0.49F, -0.11F, 0.23F, 0.49F, 0.23F),
                PartPose.offsetAndRotation(0F, -1.04F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_right_whip_2 = p_right_whip_1.addOrReplaceChild("right_whip_2", CubeListBuilder.create()
                        .texOffs(0, 140).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 6.23F, 0.84F)
                        .texOffs(10, 413).mirror(false).addBox(-0.53F, 5.69F, -0.35F, 1.05F, 0.7F, 0.7F)
                        .texOffs(46, 329).mirror(false).addBox(-0.35F, 5.51F, -0.35F, 0.7F, 1.05F, 0.7F)
                        .texOffs(51, 329).mirror(false).addBox(-0.35F, 5.69F, -0.53F, 0.7F, 0.7F, 1.05F),
                PartPose.offsetAndRotation(0F, 6.04F, 0F, -0.15F, 0F, 0F));
        p_right_whip_2.addOrReplaceChild("d316", CubeListBuilder.create()
                        .texOffs(5, 140).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 6.13F, 0.46F),
                PartPose.offsetAndRotation(-0.32F, 0F, -0.32F, 0.05F, 0F, -0.08F));
        PartDefinition p_d317 = p_right_whip_2.addOrReplaceChild("d317", CubeListBuilder.create()
                        .texOffs(17, 413).mirror(false).addBox(-0.34F, -0.56F, -0.34F, 0.67F, 0.62F, 0.67F)
                        .texOffs(22, 413).mirror(false).addBox(-0.22F, -0.93F, -0.22F, 0.44F, 0.44F, 0.44F),
                PartPose.offsetAndRotation(0.22F, 1.34F, -0.36F, -1.15F, 2.6F, 0F));
        p_d317.addOrReplaceChild("d318", CubeListBuilder.create()
                        .texOffs(27, 413).mirror(false).addBox(-0.11F, -0.42F, -0.11F, 0.23F, 0.42F, 0.23F),
                PartPose.offsetAndRotation(0F, -0.9F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d319 = p_right_whip_2.addOrReplaceChild("d319", CubeListBuilder.create()
                        .texOffs(32, 413).mirror(false).addBox(-0.34F, -0.56F, -0.34F, 0.67F, 0.62F, 0.67F)
                        .texOffs(37, 413).mirror(false).addBox(-0.22F, -0.93F, -0.22F, 0.44F, 0.44F, 0.44F),
                PartPose.offsetAndRotation(0.08F, 3.07F, 0.41F, -1.15F, 0.2F, 0F));
        p_d319.addOrReplaceChild("d320", CubeListBuilder.create()
                        .texOffs(42, 413).mirror(false).addBox(-0.11F, -0.42F, -0.11F, 0.23F, 0.42F, 0.23F),
                PartPose.offsetAndRotation(0F, -0.9F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d321 = p_right_whip_2.addOrReplaceChild("d321", CubeListBuilder.create()
                        .texOffs(47, 413).mirror(false).addBox(-0.34F, -0.56F, -0.34F, 0.67F, 0.62F, 0.67F)
                        .texOffs(52, 413).mirror(false).addBox(-0.22F, -0.93F, -0.22F, 0.44F, 0.44F, 0.44F),
                PartPose.offsetAndRotation(-0.4F, 4.6F, -0.13F, -1.15F, 4.4F, 0F));
        p_d321.addOrReplaceChild("d322", CubeListBuilder.create()
                        .texOffs(57, 413).mirror(false).addBox(-0.11F, -0.42F, -0.11F, 0.23F, 0.42F, 0.23F),
                PartPose.offsetAndRotation(0F, -0.9F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d323 = p_right_whip_2.addOrReplaceChild("d323", CubeListBuilder.create()
                        .texOffs(48, 271).mirror(false).addBox(-0.29F, 0F, -0.29F, 0.58F, 2.11F, 0.58F),
                PartPose.offsetAndRotation(0F, 5.94F, 0F, -0.25F, 0F, 0.32F));
        p_d323.addOrReplaceChild("d324", CubeListBuilder.create()
                        .texOffs(58, 329).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.42F, 1.73F, 0.42F),
                PartPose.offsetAndRotation(0F, 1.92F, 0F, 0F, 0F, -0.6F));
        PartDefinition p_d325 = p_right_whip_2.addOrReplaceChild("d325", CubeListBuilder.create()
                        .texOffs(53, 271).mirror(false).addBox(-0.29F, 0F, -0.29F, 0.58F, 2.11F, 0.58F),
                PartPose.offsetAndRotation(0F, 5.94F, 0F, -0.15F, 2.1F, 0.32F));
        p_d325.addOrReplaceChild("d326", CubeListBuilder.create()
                        .texOffs(0, 333).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.42F, 1.73F, 0.42F),
                PartPose.offsetAndRotation(0F, 1.92F, 0F, 0F, 0F, -0.6F));
        PartDefinition p_d327 = p_right_whip_2.addOrReplaceChild("d327", CubeListBuilder.create()
                        .texOffs(58, 271).mirror(false).addBox(-0.29F, 0F, -0.29F, 0.58F, 2.11F, 0.58F),
                PartPose.offsetAndRotation(0F, 5.94F, 0F, -0.05F, 4.2F, 0.32F));
        p_d327.addOrReplaceChild("d328", CubeListBuilder.create()
                        .texOffs(5, 333).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.42F, 1.73F, 0.42F),
                PartPose.offsetAndRotation(0F, 1.92F, 0F, 0F, 0F, -0.6F));
        PartDefinition p_thorn_0 = p_torso.addOrReplaceChild("thorn_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.78F, -2.88F, 0F, 0F, 0F, -1.1F));
        PartDefinition p_d329 = p_thorn_0.addOrReplaceChild("d329", CubeListBuilder.create()
                        .texOffs(0, 276).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(10, 333).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d329.addOrReplaceChild("d330", CubeListBuilder.create()
                        .texOffs(15, 333).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_1 = p_torso.addOrReplaceChild("thorn_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.78F, -5.75F, -0.96F, 0F, 0F, 1.1F));
        PartDefinition p_d331 = p_thorn_1.addOrReplaceChild("d331", CubeListBuilder.create()
                        .texOffs(9, 276).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(20, 333).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d331.addOrReplaceChild("d332", CubeListBuilder.create()
                        .texOffs(25, 333).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_2 = p_torso.addOrReplaceChild("thorn_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -7.67F, -2.68F, 1.1F, 0F, 0F));
        PartDefinition p_d333 = p_thorn_2.addOrReplaceChild("d333", CubeListBuilder.create()
                        .texOffs(18, 276).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(30, 333).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d333.addOrReplaceChild("d334", CubeListBuilder.create()
                        .texOffs(35, 333).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_3 = p_torso.addOrReplaceChild("thorn_3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.44F, -1.92F, 2.49F, -1.1F, 0F, 0F));
        PartDefinition p_d335 = p_thorn_3.addOrReplaceChild("d335", CubeListBuilder.create()
                        .texOffs(27, 276).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(40, 333).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d335.addOrReplaceChild("d336", CubeListBuilder.create()
                        .texOffs(45, 333).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_4 = p_torso.addOrReplaceChild("thorn_4", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.73F, -6.71F, 2.3F, -1F, 0F, -0.4F));
        PartDefinition p_d337 = p_thorn_4.addOrReplaceChild("d337", CubeListBuilder.create()
                        .texOffs(36, 276).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(50, 333).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d337.addOrReplaceChild("d338", CubeListBuilder.create()
                        .texOffs(55, 333).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_thorn_5 = p_torso.addOrReplaceChild("thorn_5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.34F, -4.22F, -2.59F, 1F, 0F, -0.3F));
        PartDefinition p_d339 = p_thorn_5.addOrReplaceChild("d339", CubeListBuilder.create()
                        .texOffs(45, 276).mirror(false).addBox(-0.62F, -1.47F, -0.62F, 1.25F, 1.63F, 1.25F)
                        .texOffs(60, 333).mirror(false).addBox(-0.41F, -2.44F, -0.41F, 0.82F, 1.14F, 0.82F),
                PartPose.offsetAndRotation(0F, 0.19F, 0F, 0F, 0F, 0F));
        p_d339.addOrReplaceChild("d340", CubeListBuilder.create()
                        .texOffs(0, 337).mirror(false).addBox(-0.21F, -1.11F, -0.21F, 0.42F, 1.11F, 0.42F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, 0.35F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 512);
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
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
