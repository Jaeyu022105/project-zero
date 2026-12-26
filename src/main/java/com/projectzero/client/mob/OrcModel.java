package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.AbstractOrcEntity;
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
 * Bloodmoon orcs (DESIGN-DOCUMENT §22f, §22d): one hunched, heavy-armed skeleton with five builds, all made in
 * {@code tools/mobs/orc.py} (edit there and re-run; it rewrites each GENERATED block and the textures).
 * Each build is modelled at its hitbox height, so the renderer never scales it. Attack poses are in
 * {@link OrcPoses}. The topknot, loincloth flaps, the Bonecaller's cape and staff fetish and the Warboss's
 * trophy rags trail behind turns ({@link SecondaryMotion}); a Warg Rider sits astride with its knees out.
 * Parts that only some builds have (offhand blade, cape, rags, topknot) are looked up with {@link #opt}.
 */
public class OrcModel<T extends AbstractOrcEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation BRUTE = new ModelLayerLocation(ProjectZero.id("orc_brute"), "main");
    public static final ModelLayerLocation RAVAGER = new ModelLayerLocation(ProjectZero.id("orc_ravager"), "main");
    public static final ModelLayerLocation BONECALLER = new ModelLayerLocation(ProjectZero.id("orc_bonecaller"), "main");
    public static final ModelLayerLocation RIDER = new ModelLayerLocation(ProjectZero.id("warg_rider"), "main");
    public static final ModelLayerLocation WARBOSS = new ModelLayerLocation(ProjectZero.id("orc_warboss"), "main");

    final ModelPart root;
    final ModelPart hips, torso, chest, neck, head, jaw;
    final ModelPart leftArm, rightArm, leftForearm, rightForearm, leftHand, rightHand;
    final ModelPart leftThigh, rightThigh, leftShin, rightShin, leftFoot, rightFoot;
    final ModelPart frontFlap, backFlap, weapon;
    final ModelPart offhand, cape, cape2, fetish, leftEar, rightEar;
    final ModelPart[] topknot;
    final ModelPart[] rags;

    public OrcModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        chest = torso.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        leftHand = leftForearm.getChild("left_hand");
        rightHand = rightForearm.getChild("right_hand");
        leftThigh = hips.getChild("left_thigh");
        rightThigh = hips.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
        leftFoot = leftShin.getChild("left_foot");
        rightFoot = rightShin.getChild("right_foot");
        frontFlap = hips.getChild("front_flap");
        backFlap = hips.getChild("back_flap");
        weapon = rightHand.getChild("weapon");
        offhand = opt(leftHand, "offhand");
        cape = opt(chest, "cape");
        cape2 = cape == null ? null : cape.getChild("cape_2");
        fetish = opt(weapon, "staff_fetish");
        ModelPart pole = opt(chest, "trophy_pole");
        rags = pole == null ? new ModelPart[0] : new ModelPart[] {pole.getChild("rag_0"), pole.getChild("rag_1")};
        java.util.List<ModelPart> knot = new java.util.ArrayList<>();
        ModelPart seg = opt(head, "topknot");
        for (int i = 2; seg != null; i++) {
            knot.add(seg);
            seg = opt(seg, "topknot_" + i);
        }
        topknot = knot.toArray(new ModelPart[0]);
    }

    static ModelPart opt(ModelPart parent, String name) {
        try {
            return parent.getChild(name);
        } catch (java.util.NoSuchElementException e) {
            return null;
        }
    }

    public static LayerDefinition createBruteLayer() {
        // GENERATED-START orc_brute (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(127, 0).mirror(false).addBox(-4.38F, -1.82F, -3.01F, 8.75F, 4.19F, 6.02F)
                        .texOffs(21, 36).mirror(false).addBox(-4.92F, -2.28F, -3.46F, 9.85F, 1.73F, 6.93F)
                        .texOffs(111, 95).mirror(false).addBox(-1.3F, -2.46F, -3.78F, 2.6F, 2.1F, 0.46F)
                        .texOffs(108, 106).mirror(false).addBox(-0.61F, -2.14F, -3.92F, 1.21F, 1.46F, 0.27F)
                        .texOffs(54, 123).mirror(false).addBox(-3.73F, -1.67F, -3.6F, 0.36F, 0.36F, 0.27F)
                        .texOffs(59, 123).mirror(false).addBox(-2.35F, -1.67F, -3.6F, 0.36F, 0.36F, 0.27F)
                        .texOffs(64, 123).mirror(false).addBox(2.18F, -1.67F, -3.6F, 0.36F, 0.36F, 0.27F)
                        .texOffs(69, 123).mirror(false).addBox(3.56F, -1.67F, -3.6F, 0.36F, 0.36F, 0.27F)
                        .texOffs(216, 82).mirror(false).addBox(2.34F, -1.41F, -4.47F, 1.82F, 2.01F, 1.19F)
                        .texOffs(115, 106).mirror(false).addBox(2.25F, -1.59F, -4.6F, 2.01F, 0.82F, 1.32F)
                        .texOffs(74, 123).mirror(false).addBox(3.07F, -0.78F, -4.74F, 0.36F, 0.41F, 0.27F)
                        .texOffs(225, 82).mirror(false).addBox(-5.11F, -1.41F, -4.47F, 1.55F, 2.01F, 1.19F)
                        .texOffs(126, 106).mirror(false).addBox(-5.2F, -1.59F, -4.6F, 1.73F, 0.82F, 1.32F)
                        .texOffs(79, 123).mirror(false).addBox(-4.52F, -0.78F, -4.74F, 0.36F, 0.41F, 0.27F),
                PartPose.offsetAndRotation(0F, 11.6F, 0.91F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(84, 123).mirror(false).addBox(-0.27F, 0F, -0.27F, 0.55F, 0.82F, 0.55F)
                        .texOffs(89, 123).mirror(false).addBox(-0.16F, 0.68F, -0.16F, 0.33F, 0.68F, 0.33F),
                PartPose.offsetAndRotation(-1.64F, -0.55F, -3.74F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(94, 123).mirror(false).addBox(-0.27F, 0F, -0.27F, 0.55F, 0.71F, 0.55F)
                        .texOffs(99, 123).mirror(false).addBox(-0.16F, 0.59F, -0.16F, 0.33F, 0.59F, 0.33F),
                PartPose.offsetAndRotation(-0.73F, -0.55F, -3.74F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(104, 123).mirror(false).addBox(-0.27F, 0F, -0.27F, 0.55F, 0.82F, 0.55F)
                        .texOffs(109, 123).mirror(false).addBox(-0.16F, 0.68F, -0.16F, 0.33F, 0.68F, 0.33F),
                PartPose.offsetAndRotation(0.18F, -0.55F, -3.74F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(114, 123).mirror(false).addBox(-0.27F, 0F, -0.27F, 0.55F, 0.71F, 0.55F)
                        .texOffs(119, 123).mirror(false).addBox(-0.16F, 0.59F, -0.16F, 0.33F, 0.59F, 0.33F),
                PartPose.offsetAndRotation(1.09F, -0.55F, -3.74F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(124, 123).mirror(false).addBox(-0.27F, 0F, -0.27F, 0.55F, 0.82F, 0.55F)
                        .texOffs(129, 123).mirror(false).addBox(-0.16F, 0.68F, -0.16F, 0.33F, 0.68F, 0.33F),
                PartPose.offsetAndRotation(2.01F, -0.55F, -3.74F, 0F, 0F, 0F));
        PartDefinition p_front_flap = p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(134, 123).mirror(false).addBox(-1.64F, 1.64F, -0.68F, 0.55F, 0.55F, 0.46F)
                        .texOffs(139, 123).mirror(false).addBox(-0.18F, 2.92F, -0.68F, 0.55F, 0.55F, 0.46F)
                        .texOffs(144, 123).mirror(false).addBox(1.28F, 1.64F, -0.68F, 0.55F, 0.55F, 0.46F),
                PartPose.offsetAndRotation(0F, -0.36F, -3.28F, -0.05F, 0F, 0F));
        PartDefinition p_d5 = p_front_flap.addOrReplaceChild("d5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(0, 75).mirror(false).addBox(-0.7F, 0F, -0.32F, 1.4F, 4.32F, 0.64F)
                        .texOffs(135, 106).mirror(false).addBox(-0.7F, 4.19F, -0.41F, 1.4F, 1.97F, 0.83F)
                        .texOffs(142, 106).mirror(false).addBox(-0.57F, 6.08F, -0.26F, 0.41F, 1.08F, 0.51F)
                        .texOffs(147, 106).mirror(false).addBox(0.06F, 6.08F, -0.26F, 0.41F, 1.01F, 0.51F),
                PartPose.offsetAndRotation(-1.91F, 0F, -0.18F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(7, 75).mirror(false).addBox(-0.7F, 0F, -0.32F, 1.4F, 4.18F, 0.64F)
                        .texOffs(152, 106).mirror(false).addBox(-0.7F, 4.06F, -0.41F, 1.4F, 1.91F, 0.83F)
                        .texOffs(149, 123).mirror(false).addBox(-0.57F, 5.88F, -0.26F, 0.41F, 0.79F, 0.51F)
                        .texOffs(154, 123).mirror(false).addBox(0.06F, 5.88F, -0.26F, 0.41F, 0.76F, 0.51F),
                PartPose.offsetAndRotation(-0.64F, 0F, 0.18F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(234, 82).mirror(false).addBox(-0.7F, 0F, -0.32F, 1.4F, 3.74F, 0.64F)
                        .texOffs(159, 106).mirror(false).addBox(-0.7F, 3.63F, -0.41F, 1.4F, 1.71F, 0.83F)
                        .texOffs(166, 106).mirror(false).addBox(-0.57F, 5.25F, -0.26F, 0.41F, 1.03F, 0.51F)
                        .texOffs(159, 123).mirror(false).addBox(0.06F, 5.25F, -0.26F, 0.41F, 0.47F, 0.51F),
                PartPose.offsetAndRotation(0.64F, 0F, -0.18F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(14, 75).mirror(false).addBox(-0.7F, 0F, -0.32F, 1.4F, 4.44F, 0.64F)
                        .texOffs(120, 95).mirror(false).addBox(-0.7F, 4.31F, -0.41F, 1.4F, 2.03F, 0.83F)
                        .texOffs(171, 106).mirror(false).addBox(-0.57F, 6.25F, -0.26F, 0.41F, 1.07F, 0.51F)
                        .texOffs(164, 123).mirror(false).addBox(0.06F, 6.25F, -0.26F, 0.41F, 0.74F, 0.51F),
                PartPose.offsetAndRotation(1.91F, 0F, 0.18F, 0F, 0F, 0F));
        PartDefinition p_back_flap = p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.36F, 3.28F, 0.08F, 0F, 0F));
        p_back_flap.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(127, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(176, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(-2.46F, 0F, -0.36F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(134, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(183, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(-0.82F, 0F, -0.36F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(141, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(190, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(0.82F, 0F, -0.36F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(148, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(197, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(2.46F, 0F, -0.36F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(155, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(204, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(-2.46F, 1.64F, -0.09F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(162, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(211, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(-0.82F, 1.64F, -0.09F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(169, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(218, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(0.82F, 1.64F, -0.09F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(176, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(225, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(2.46F, 1.64F, -0.09F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(183, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(232, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(-2.46F, 3.28F, 0.18F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(190, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(239, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(-0.82F, 3.28F, 0.18F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(197, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(246, 106).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(0.82F, 3.28F, 0.18F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(204, 95).mirror(false).addBox(-0.96F, 0F, -0.41F, 1.91F, 2.45F, 0.82F)
                        .texOffs(0, 111).mirror(false).addBox(-0.56F, 2.07F, -0.26F, 1.11F, 1.76F, 0.53F),
                PartPose.offsetAndRotation(2.46F, 3.28F, 0.18F, 0.12F, 0F, -0.105F));
        p_hips.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(21, 75).mirror(false).addBox(-0.41F, 0F, -1.19F, 0.82F, 2.92F, 2.37F)
                        .texOffs(241, 82).mirror(false).addBox(-0.24F, 2.46F, -0.76F, 0.48F, 2.1F, 1.52F),
                PartPose.offsetAndRotation(4.47F, -0.73F, -2.01F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(30, 75).mirror(false).addBox(-0.41F, 0F, -1.19F, 0.82F, 2.92F, 2.37F)
                        .texOffs(248, 82).mirror(false).addBox(-0.24F, 2.46F, -0.76F, 0.48F, 2.1F, 1.52F),
                PartPose.offsetAndRotation(4.47F, -0.73F, 0F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(39, 75).mirror(false).addBox(-0.41F, 0F, -1.19F, 0.82F, 2.92F, 2.37F)
                        .texOffs(0, 89).mirror(false).addBox(-0.24F, 2.46F, -0.76F, 0.48F, 2.1F, 1.52F),
                PartPose.offsetAndRotation(4.47F, -0.73F, 2.01F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(48, 75).mirror(false).addBox(-0.41F, 0F, -1.19F, 0.82F, 2.92F, 2.37F)
                        .texOffs(7, 89).mirror(false).addBox(-0.24F, 2.46F, -0.76F, 0.48F, 2.1F, 1.52F),
                PartPose.offsetAndRotation(-4.47F, -0.73F, -2.01F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(57, 75).mirror(false).addBox(-0.41F, 0F, -1.19F, 0.82F, 2.92F, 2.37F)
                        .texOffs(14, 89).mirror(false).addBox(-0.24F, 2.46F, -0.76F, 0.48F, 2.1F, 1.52F),
                PartPose.offsetAndRotation(-4.47F, -0.73F, 0F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(66, 75).mirror(false).addBox(-0.41F, 0F, -1.19F, 0.82F, 2.92F, 2.37F)
                        .texOffs(21, 89).mirror(false).addBox(-0.24F, 2.46F, -0.76F, 0.48F, 2.1F, 1.52F),
                PartPose.offsetAndRotation(-4.47F, -0.73F, 2.01F, 0F, 0F, 0.16F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(56, 36).mirror(false).addBox(-2.37F, -0.73F, -2.46F, 4.74F, 3.46F, 4.92F)
                        .texOffs(77, 36).mirror(false).addBox(-1.82F, 2.01F, -2.01F, 3.65F, 3.46F, 4.01F)
                        .texOffs(96, 36).mirror(false).addBox(-2.46F, -0.64F, -2.55F, 4.92F, 2.55F, 5.11F)
                        .texOffs(211, 95).mirror(false).addBox(-1.55F, 2.01F, -2.74F, 2.92F, 2.74F, 0.91F),
                PartPose.offsetAndRotation(2.83F, 1.46F, 0F, -0.32F, 0F, -0.07F));
        p_left_thigh.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(7, 111).mirror(false).addBox(-0.78F, 0F, -0.27F, 1.55F, 1.05F, 0.55F)
                        .texOffs(169, 123).mirror(false).addBox(-0.45F, 0.89F, -0.18F, 0.9F, 0.75F, 0.35F),
                PartPose.offsetAndRotation(-1.55F, 1.46F, -2.37F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(220, 95).mirror(false).addBox(-0.27F, 0F, -0.78F, 0.55F, 1.05F, 1.55F)
                        .texOffs(174, 123).mirror(false).addBox(-0.16F, 0.89F, -0.5F, 0.32F, 0.75F, 0.99F),
                PartPose.offsetAndRotation(2.37F, 1.46F, -1.55F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(14, 111).mirror(false).addBox(-0.78F, 0F, -0.27F, 1.55F, 1.52F, 0.55F)
                        .texOffs(21, 111).mirror(false).addBox(-0.45F, 1.28F, -0.18F, 0.9F, 1.09F, 0.35F),
                PartPose.offsetAndRotation(0F, 1.46F, -2.37F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(227, 95).mirror(false).addBox(-0.27F, 0F, -0.78F, 0.55F, 1.52F, 1.55F)
                        .texOffs(26, 111).mirror(false).addBox(-0.16F, 1.28F, -0.5F, 0.32F, 1.09F, 0.99F),
                PartPose.offsetAndRotation(2.37F, 1.46F, 0F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(31, 111).mirror(false).addBox(-0.78F, 0F, -0.27F, 1.55F, 1.05F, 0.55F)
                        .texOffs(179, 123).mirror(false).addBox(-0.45F, 0.89F, -0.18F, 0.9F, 0.75F, 0.35F),
                PartPose.offsetAndRotation(1.55F, 1.46F, -2.37F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(234, 95).mirror(false).addBox(-0.27F, 0F, -0.78F, 0.55F, 1.05F, 1.55F)
                        .texOffs(184, 123).mirror(false).addBox(-0.16F, 0.89F, -0.5F, 0.32F, 0.75F, 0.99F),
                PartPose.offsetAndRotation(2.37F, 1.46F, 1.55F, 0F, 0F, -0.08F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(17, 57).mirror(false).addBox(-1.82F, 0F, -1.91F, 3.65F, 3.01F, 3.83F)
                        .texOffs(187, 57).mirror(false).addBox(-1.46F, 2.28F, -1.46F, 2.92F, 3.01F, 2.92F)
                        .texOffs(28, 89).mirror(false).addBox(-1.37F, 0.36F, 1.09F, 2.74F, 2.37F, 1.19F)
                        .texOffs(241, 95).mirror(false).addBox(-1.64F, -1.19F, -2.46F, 3.28F, 2.01F, 0.91F)
                        .texOffs(38, 111).mirror(false).addBox(-0.55F, -0.91F, -2.92F, 1.09F, 1.37F, 0.64F),
                PartPose.offsetAndRotation(0F, 5.38F, -0.18F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(75, 75).mirror(false).addBox(-1.91F, -0.36F, -2.01F, 3.83F, 0.68F, 4.01F),
                PartPose.offsetAndRotation(0F, 1.73F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(39, 89).mirror(false).addBox(-1.84F, -0.36F, -1.93F, 3.68F, 0.68F, 3.87F),
                PartPose.offsetAndRotation(0F, 2.51F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(56, 89).mirror(false).addBox(-1.77F, -0.36F, -1.86F, 3.54F, 0.68F, 3.72F),
                PartPose.offsetAndRotation(0F, 3.28F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(73, 89).mirror(false).addBox(-1.7F, -0.36F, -1.79F, 3.39F, 0.68F, 3.57F),
                PartPose.offsetAndRotation(0F, 4.06F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(94, 75).mirror(false).addBox(-1.84F, 0F, -2.38F, 3.68F, 1.64F, 3.97F)
                        .texOffs(90, 89).mirror(false).addBox(-2.13F, 0.46F, -3.5F, 0.98F, 1.18F, 2.64F)
                        .texOffs(189, 123).mirror(false).addBox(-1.88F, 0.95F, -4.09F, 0.48F, 0.69F, 0.73F)
                        .texOffs(99, 89).mirror(false).addBox(-1.04F, 0.46F, -3.74F, 0.98F, 1.18F, 2.64F)
                        .texOffs(194, 123).mirror(false).addBox(-0.79F, 0.95F, -4.33F, 0.48F, 0.69F, 0.73F)
                        .texOffs(108, 89).mirror(false).addBox(0.05F, 0.46F, -3.74F, 0.98F, 1.18F, 2.64F)
                        .texOffs(199, 123).mirror(false).addBox(0.31F, 0.95F, -4.33F, 0.48F, 0.69F, 0.73F)
                        .texOffs(117, 89).mirror(false).addBox(1.15F, 0.46F, -3.5F, 0.98F, 1.18F, 2.64F)
                        .texOffs(204, 123).mirror(false).addBox(1.4F, 0.95F, -4.09F, 0.48F, 0.69F, 0.73F)
                        .texOffs(0, 101).mirror(false).addBox(-2.01F, 0.18F, -1.09F, 4.01F, 0.64F, 2.37F),
                PartPose.offsetAndRotation(0F, 4.56F, 0.09F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(119, 36).mirror().addBox(-2.37F, -0.73F, -2.46F, 4.74F, 3.46F, 4.92F)
                        .texOffs(140, 36).mirror().addBox(-1.82F, 2.01F, -2.01F, 3.65F, 3.46F, 4.01F)
                        .texOffs(159, 36).mirror().addBox(-2.46F, -0.64F, -2.55F, 4.92F, 2.55F, 5.11F)
                        .texOffs(17, 101).mirror().addBox(-1.37F, 2.01F, -2.74F, 2.92F, 2.74F, 0.91F),
                PartPose.offsetAndRotation(-2.83F, 1.46F, 0F, -0.32F, 0F, 0.07F));
        p_right_thigh.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(45, 111).mirror(false).addBox(-0.78F, 0F, -0.27F, 1.55F, 1.05F, 0.55F)
                        .texOffs(209, 123).mirror(false).addBox(-0.45F, 0.89F, -0.18F, 0.9F, 0.75F, 0.35F),
                PartPose.offsetAndRotation(-1.55F, 1.46F, -2.37F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(26, 101).mirror(false).addBox(-0.27F, 0F, -0.78F, 0.55F, 1.05F, 1.55F)
                        .texOffs(214, 123).mirror(false).addBox(-0.16F, 0.89F, -0.5F, 0.32F, 0.75F, 0.99F),
                PartPose.offsetAndRotation(-2.37F, 1.46F, -1.55F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(52, 111).mirror(false).addBox(-0.78F, 0F, -0.27F, 1.55F, 1.52F, 0.55F)
                        .texOffs(59, 111).mirror(false).addBox(-0.45F, 1.28F, -0.18F, 0.9F, 1.09F, 0.35F),
                PartPose.offsetAndRotation(0F, 1.46F, -2.37F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(33, 101).mirror(false).addBox(-0.27F, 0F, -0.78F, 0.55F, 1.52F, 1.55F)
                        .texOffs(64, 111).mirror(false).addBox(-0.16F, 1.28F, -0.5F, 0.32F, 1.09F, 0.99F),
                PartPose.offsetAndRotation(-2.37F, 1.46F, 0F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(69, 111).mirror(false).addBox(-0.78F, 0F, -0.27F, 1.55F, 1.05F, 0.55F)
                        .texOffs(219, 123).mirror(false).addBox(-0.45F, 0.89F, -0.18F, 0.9F, 0.75F, 0.35F),
                PartPose.offsetAndRotation(1.55F, 1.46F, -2.37F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(40, 101).mirror(false).addBox(-0.27F, 0F, -0.78F, 0.55F, 1.05F, 1.55F)
                        .texOffs(224, 123).mirror(false).addBox(-0.16F, 0.89F, -0.5F, 0.32F, 0.75F, 0.99F),
                PartPose.offsetAndRotation(-2.37F, 1.46F, 1.55F, 0F, 0F, 0.08F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(34, 57).mirror().addBox(-1.82F, 0F, -1.91F, 3.65F, 3.01F, 3.83F)
                        .texOffs(200, 57).mirror().addBox(-1.46F, 2.28F, -1.46F, 2.92F, 3.01F, 2.92F)
                        .texOffs(126, 89).mirror().addBox(-1.37F, 0.36F, 1.09F, 2.74F, 2.37F, 1.19F)
                        .texOffs(47, 101).mirror().addBox(-1.64F, -1.19F, -2.46F, 3.28F, 2.01F, 0.91F)
                        .texOffs(76, 111).mirror().addBox(-0.55F, -0.91F, -2.92F, 1.09F, 1.37F, 0.64F),
                PartPose.offsetAndRotation(0F, 5.38F, -0.18F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(111, 75).mirror().addBox(-1.91F, -0.36F, -2.01F, 3.83F, 0.68F, 4.01F),
                PartPose.offsetAndRotation(0F, 1.73F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(137, 89).mirror().addBox(-1.84F, -0.36F, -1.93F, 3.68F, 0.68F, 3.87F),
                PartPose.offsetAndRotation(0F, 2.51F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(154, 89).mirror().addBox(-1.77F, -0.36F, -1.86F, 3.54F, 0.68F, 3.72F),
                PartPose.offsetAndRotation(0F, 3.28F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(171, 89).mirror().addBox(-1.7F, -0.36F, -1.79F, 3.39F, 0.68F, 3.57F),
                PartPose.offsetAndRotation(0F, 4.06F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(130, 75).mirror().addBox(-1.84F, 0F, -2.38F, 3.68F, 1.64F, 3.97F)
                        .texOffs(188, 89).mirror().addBox(-2.13F, 0.46F, -3.5F, 0.98F, 1.18F, 2.64F)
                        .texOffs(229, 123).mirror().addBox(-1.88F, 0.95F, -4.09F, 0.48F, 0.69F, 0.73F)
                        .texOffs(197, 89).mirror().addBox(-1.04F, 0.46F, -3.74F, 0.98F, 1.18F, 2.64F)
                        .texOffs(234, 123).mirror().addBox(-0.79F, 0.95F, -4.33F, 0.48F, 0.69F, 0.73F)
                        .texOffs(206, 89).mirror().addBox(0.05F, 0.46F, -3.74F, 0.98F, 1.18F, 2.64F)
                        .texOffs(239, 123).mirror().addBox(0.31F, 0.95F, -4.33F, 0.48F, 0.69F, 0.73F)
                        .texOffs(215, 89).mirror().addBox(1.15F, 0.46F, -3.5F, 0.98F, 1.18F, 2.64F)
                        .texOffs(244, 123).mirror().addBox(1.4F, 0.95F, -4.09F, 0.48F, 0.69F, 0.73F)
                        .texOffs(58, 101).mirror().addBox(-2.01F, 0.18F, -1.09F, 4.01F, 0.64F, 2.37F),
                PartPose.offsetAndRotation(0F, 4.56F, 0.09F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(47, 0).mirror(false).addBox(-4.92F, -6.57F, -3.46F, 9.85F, 7.11F, 6.93F)
                        .texOffs(51, 57).mirror(false).addBox(-3.83F, -5.84F, -4.29F, 7.66F, 5.84F, 1.28F)
                        .texOffs(213, 57).mirror(false).addBox(-3.1F, -4.19F, -4.92F, 6.2F, 4.01F, 1.28F)
                        .texOffs(249, 123).mirror(false).addBox(-0.32F, -2.19F, -5.11F, 0.64F, 0.64F, 0.36F)
                        .texOffs(25, 24).mirror(false).addBox(4.19F, -5.11F, -2.37F, 1.28F, 4.01F, 4.74F)
                        .texOffs(40, 24).mirror().addBox(-5.47F, -5.11F, -2.37F, 1.28F, 4.01F, 4.74F),
                PartPose.offsetAndRotation(0F, -1.46F, 0.18F, 0.32F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(82, 0).mirror(false).addBox(-6.93F, -8.39F, -3.83F, 13.86F, 5.47F, 7.84F)
                        .texOffs(160, 0).mirror(false).addBox(-5.84F, -3.28F, -3.65F, 11.67F, 3.83F, 7.29F)
                        .texOffs(75, 101).mirror(false).addBox(5.11F, -3.46F, -3.28F, 1.46F, 0.82F, 2.92F)
                        .texOffs(86, 101).mirror(false).addBox(5.11F, -2.28F, -2.92F, 1.46F, 0.82F, 2.92F)
                        .texOffs(97, 101).mirror(false).addBox(5.11F, -1.09F, -2.55F, 1.46F, 0.82F, 2.92F)
                        .texOffs(108, 101).mirror().addBox(-6.57F, -3.46F, -3.28F, 1.46F, 0.82F, 2.92F)
                        .texOffs(119, 101).mirror().addBox(-6.57F, -2.28F, -2.92F, 1.46F, 0.82F, 2.92F)
                        .texOffs(130, 101).mirror().addBox(-6.57F, -1.09F, -2.55F, 1.46F, 0.82F, 2.92F)
                        .texOffs(182, 36).mirror(false).addBox(-3.1F, -10.58F, -2.01F, 6.2F, 2.55F, 5.47F)
                        .texOffs(83, 111).mirror(false).addBox(-5.47F, -6.2F, -4.97F, 2.74F, 1.64F, 0.36F)
                        .texOffs(92, 111).mirror(false).addBox(2.85F, -8.38F, -5.33F, 3.22F, 1.97F, 0.46F)
                        .texOffs(103, 111).mirror(false).addBox(0.62F, -6.66F, -5.33F, 3.22F, 1.97F, 0.46F)
                        .texOffs(114, 111).mirror(false).addBox(-1.61F, -4.95F, -5.33F, 3.22F, 1.97F, 0.46F)
                        .texOffs(125, 111).mirror(false).addBox(-3.84F, -3.24F, -5.33F, 3.22F, 1.97F, 0.46F)
                        .texOffs(136, 111).mirror(false).addBox(-6.08F, -1.52F, -5.33F, 3.22F, 1.97F, 0.46F)
                        .texOffs(147, 111).mirror(false).addBox(-6.08F, -8.38F, 4.88F, 3.22F, 1.97F, 0.46F)
                        .texOffs(158, 111).mirror(false).addBox(-3.84F, -6.66F, 4.88F, 3.22F, 1.97F, 0.46F)
                        .texOffs(169, 111).mirror(false).addBox(-1.61F, -4.95F, 4.88F, 3.22F, 1.97F, 0.46F)
                        .texOffs(180, 111).mirror(false).addBox(0.62F, -3.24F, 4.88F, 3.22F, 1.97F, 0.46F)
                        .texOffs(191, 111).mirror(false).addBox(2.85F, -1.52F, 4.88F, 3.22F, 1.97F, 0.46F)
                        .texOffs(202, 111).mirror(false).addBox(-0.64F, -4.56F, -5.52F, 1.28F, 1.28F, 0.36F),
                PartPose.offsetAndRotation(0F, -6.02F, 0F, 0.1F, 0F, 0F));
        p_chest.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(147, 75).mirror(false).addBox(0F, 0F, -0.91F, 5.65F, 3.65F, 1.28F)
                        .texOffs(0, 127).mirror(false).addBox(3.28F, 2.55F, -1.05F, 0.73F, 0.64F, 0.36F)
                        .texOffs(5, 127).mirror(false).addBox(0.27F, 3.56F, -0.73F, 5.11F, 0.36F, 0.73F),
                PartPose.offsetAndRotation(0.18F, -7.84F, -3.83F, 0.05F, -0.1F, 0F));
        p_chest.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(232, 57).mirror(false).addBox(0F, 0F, -0.36F, 5.65F, 4.92F, 1.09F),
                PartPose.offsetAndRotation(0.36F, -8.02F, 3.83F, 0F, 0.12F, 0F));
        p_chest.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(209, 36).mirror(false).addBox(0F, -1.28F, -2.74F, 5.11F, 2.19F, 5.47F),
                PartPose.offsetAndRotation(1.46F, -8.57F, 0.36F, 0F, 0F, 0.32F));
        p_chest.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(164, 75).mirror().addBox(-5.65F, 0F, -0.91F, 5.65F, 3.65F, 1.28F)
                        .texOffs(20, 127).mirror().addBox(-4.01F, 2.55F, -1.05F, 0.73F, 0.64F, 0.36F)
                        .texOffs(25, 127).mirror().addBox(-5.38F, 3.56F, -0.73F, 5.11F, 0.36F, 0.73F),
                PartPose.offsetAndRotation(-0.18F, -7.84F, -3.83F, 0.05F, 0.1F, 0F));
        p_chest.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(0, 67).mirror().addBox(-5.65F, 0F, -0.36F, 5.65F, 4.92F, 1.09F),
                PartPose.offsetAndRotation(-0.36F, -8.02F, 3.83F, 0F, -0.12F, 0F));
        p_chest.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(0, 47).mirror().addBox(-5.11F, -1.28F, -2.74F, 5.11F, 2.19F, 5.47F),
                PartPose.offsetAndRotation(-1.46F, -8.57F, 0.36F, 0F, 0F, -0.32F));
        p_chest.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(209, 111).mirror(false).addBox(-0.64F, -0.64F, -0.36F, 1.28F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(0F, -9.3F, 4.29F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(216, 111).mirror(false).addBox(-0.64F, -0.64F, -0.36F, 1.28F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(0F, -7.29F, 4.65F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(223, 111).mirror(false).addBox(-0.64F, -0.64F, -0.36F, 1.28F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(0F, -5.29F, 4.65F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(230, 111).mirror(false).addBox(-0.64F, -0.64F, -0.36F, 1.28F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(0F, -3.28F, 4.29F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(237, 111).mirror(false).addBox(-0.64F, -0.64F, -0.36F, 1.28F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(0F, -1.28F, 4.29F, -0.3F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(25, 47).mirror(false).addBox(-2.92F, -2.37F, -2.92F, 5.84F, 3.1F, 4.92F),
                PartPose.offsetAndRotation(0F, -8.94F, -2.74F, -0.16F, 0F, 0F));
        p_neck.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(181, 75).mirror(false).addBox(-0.55F, 0F, -0.46F, 1.09F, 3.1F, 1.09F),
                PartPose.offsetAndRotation(2.01F, -2.19F, -2.74F, 0F, 0F, -0.25F));
        p_neck.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(190, 75).mirror().addBox(-0.55F, 0F, -0.46F, 1.09F, 3.1F, 1.09F),
                PartPose.offsetAndRotation(-2.01F, -2.19F, -2.74F, 0F, 0F, 0.25F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(201, 0).mirror(false).addBox(-3.46F, -6.38F, -3.65F, 6.93F, 4.92F, 6.75F)
                        .texOffs(17, 67).mirror(false).addBox(-2.83F, -7.02F, -2.92F, 5.65F, 0.91F, 5.29F)
                        .texOffs(42, 67).mirror(false).addBox(-2.92F, -2.37F, -4.19F, 5.84F, 1.73F, 4.01F)
                        .texOffs(224, 89).mirror(false).addBox(-2.55F, -1F, -4.01F, 5.11F, 0.55F, 3.1F)
                        .texOffs(72, 57).mirror(false).addBox(3.1F, -2.92F, -2.74F, 0.82F, 3.1F, 3.1F)
                        .texOffs(83, 57).mirror().addBox(-3.92F, -2.92F, -2.74F, 0.82F, 3.1F, 3.1F),
                PartPose.offsetAndRotation(0F, -2.01F, -1.46F, -0.26F, 0F, 0F));
        PartDefinition p_d61 = p_head.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(244, 111).mirror(false).addBox(-1.09F, -0.73F, -0.27F, 2.19F, 1.55F, 0.91F)
                        .texOffs(40, 127).mirror(false).addBox(-0.73F, -0.41F, -0.59F, 1.46F, 0.82F, 0.55F)
                        .texOffs(47, 127).mirror(false).addBox(-0.18F, -0.41F, -0.68F, 0.35F, 0.82F, 0.27F),
                PartPose.offsetAndRotation(1.73F, -3.92F, -3.74F, 0F, -0.16F, -0.26F));
        p_d61.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(0, 115).mirror(false).addBox(-0.86F, 0F, -0.58F, 1.71F, 1.08F, 0.98F),
                PartPose.offsetAndRotation(0F, -0.54F, -0.32F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(7, 115).mirror(false).addBox(-1.37F, -0.68F, -0.87F, 2.74F, 0.91F, 1.73F)
                        .texOffs(18, 115).mirror(false).addBox(-0.82F, -1.14F, -0.36F, 1.82F, 0.64F, 1.37F),
                PartPose.offsetAndRotation(1.73F, -4.59F, -3.83F, 0.12F, -0.16F, -0.36F));
        p_head.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(141, 101).mirror(false).addBox(-1.19F, -0.55F, -0.46F, 2.19F, 1.19F, 1.46F),
                PartPose.offsetAndRotation(2.46F, -2.64F, -3.83F, 0.1F, -0.4F, 0.2F));
        p_head.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(27, 115).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1.28F, 0.36F),
                PartPose.offsetAndRotation(1F, -2.19F, -4.29F, 0F, 0F, -0.25F));
        p_head.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(52, 127).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.44F, 0.5F)
                        .texOffs(57, 127).mirror(false).addBox(-0.15F, 0.36F, -0.15F, 0.3F, 0.36F, 0.3F),
                PartPose.offsetAndRotation(0.46F, -0.82F, -4.01F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(62, 127).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.36F, 0.5F)
                        .texOffs(67, 127).mirror(false).addBox(-0.15F, 0.3F, -0.15F, 0.3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(1.19F, -0.82F, -4.01F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(72, 127).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.27F, 0.5F)
                        .texOffs(77, 127).mirror(false).addBox(-0.15F, 0.23F, -0.15F, 0.3F, 0.23F, 0.3F),
                PartPose.offsetAndRotation(1.91F, -0.82F, -4.01F, 0F, 0F, 0F));
        PartDefinition p_d68 = p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(32, 115).mirror().addBox(-1.09F, -0.73F, -0.27F, 2.19F, 1.55F, 0.91F)
                        .texOffs(82, 127).mirror().addBox(-0.73F, -0.41F, -0.59F, 1.46F, 0.82F, 0.55F)
                        .texOffs(89, 127).mirror().addBox(-0.18F, -0.41F, -0.68F, 0.35F, 0.82F, 0.27F),
                PartPose.offsetAndRotation(-1.73F, -3.92F, -3.74F, 0F, 0.16F, 0.26F));
        p_d68.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(41, 115).mirror(false).addBox(-0.86F, 0F, -0.58F, 1.71F, 1.08F, 0.98F),
                PartPose.offsetAndRotation(0F, -0.54F, -0.32F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(48, 115).mirror().addBox(-1.37F, -0.68F, -0.87F, 2.74F, 0.91F, 1.73F)
                        .texOffs(59, 115).mirror().addBox(-0.82F, -1.14F, -0.36F, 1.82F, 0.64F, 1.37F),
                PartPose.offsetAndRotation(-1.73F, -4.59F, -3.83F, 0.12F, 0.16F, 0.36F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(152, 101).mirror().addBox(-1F, -0.55F, -0.46F, 2.19F, 1.19F, 1.46F),
                PartPose.offsetAndRotation(-2.46F, -2.64F, -3.83F, 0.1F, 0.4F, -0.2F));
        p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(68, 115).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1.28F, 0.36F),
                PartPose.offsetAndRotation(-1F, -2.19F, -4.29F, 0F, 0F, 0.25F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(94, 127).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.44F, 0.5F)
                        .texOffs(99, 127).mirror(false).addBox(-0.15F, 0.36F, -0.15F, 0.3F, 0.36F, 0.3F),
                PartPose.offsetAndRotation(-0.46F, -0.82F, -4.01F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(104, 127).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.36F, 0.5F)
                        .texOffs(109, 127).mirror(false).addBox(-0.15F, 0.3F, -0.15F, 0.3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(-1.19F, -0.82F, -4.01F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(114, 127).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.27F, 0.5F)
                        .texOffs(119, 127).mirror(false).addBox(-0.15F, 0.23F, -0.15F, 0.3F, 0.23F, 0.3F),
                PartPose.offsetAndRotation(-1.91F, -0.82F, -4.01F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(163, 101).mirror(false).addBox(-0.73F, 0F, -0.82F, 1.46F, 1.64F, 1.09F)
                        .texOffs(172, 101).mirror(false).addBox(-1.37F, 0.91F, -1.09F, 2.74F, 1.09F, 1.46F)
                        .texOffs(124, 127).mirror(false).addBox(-0.91F, 0.18F, -0.96F, 1.82F, 0.36F, 0.55F)
                        .texOffs(131, 127).mirror(false).addBox(0.32F, 1.37F, -1.23F, 0.64F, 0.46F, 0.36F)
                        .texOffs(136, 127).mirror().addBox(-0.96F, 1.37F, -1.23F, 0.64F, 0.46F, 0.36F),
                PartPose.offsetAndRotation(0F, -4.01F, -3.74F, -0.14F, 0F, 0F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(141, 127).mirror(false).addBox(-0.55F, 0.46F, 1.09F, 1.09F, 1F, 0.46F)
                        .texOffs(148, 127).mirror(false).addBox(-0.55F, 0.55F, 1.91F, 1.09F, 0.73F, 0.36F),
                PartPose.offsetAndRotation(3.46F, -4.19F, -0.36F, 0.15F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(245, 89).mirror(false).addBox(-0.32F, -0.55F, 0F, 0.64F, 1.09F, 2.97F)
                        .texOffs(73, 115).mirror(false).addBox(0.27F, -0.27F, 0.36F, 0.18F, 0.55F, 1.73F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, -0.25F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(199, 75).mirror(false).addBox(-0.32F, -0.55F, 0F, 0.64F, 1.09F, 3.14F)
                        .texOffs(80, 115).mirror(false).addBox(0.27F, -0.27F, 0.36F, 0.18F, 0.55F, 1.82F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(0, 95).mirror(false).addBox(-0.32F, -0.55F, 0F, 0.64F, 1.09F, 2.32F)
                        .texOffs(87, 115).mirror(false).addBox(0.27F, -0.27F, 0.36F, 0.18F, 0.55F, 1.37F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(155, 127).mirror().addBox(-0.55F, 0.46F, 1.09F, 1.09F, 1F, 0.46F)
                        .texOffs(162, 127).mirror().addBox(-0.55F, 0.55F, 1.91F, 1.09F, 0.73F, 0.36F),
                PartPose.offsetAndRotation(-3.46F, -4.19F, -0.36F, 0.15F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(9, 95).mirror().addBox(-0.32F, -0.55F, 0F, 0.64F, 1.09F, 2.97F)
                        .texOffs(94, 115).mirror().addBox(-0.46F, -0.27F, 0.36F, 0.18F, 0.55F, 1.73F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, -0.25F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(210, 75).mirror().addBox(-0.32F, -0.55F, 0F, 0.64F, 1.09F, 3.14F)
                        .texOffs(101, 115).mirror().addBox(-0.46F, -0.27F, 0.36F, 0.18F, 0.55F, 1.82F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(18, 95).mirror().addBox(-0.32F, -0.55F, 0F, 0.64F, 1.09F, 2.32F)
                        .texOffs(108, 115).mirror().addBox(-0.46F, -0.27F, 0.36F, 0.18F, 0.55F, 1.37F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(65, 67).mirror(false).addBox(-3.37F, 0.27F, -2.37F, 6.75F, 2.19F, 3.46F)
                        .texOffs(221, 75).mirror(false).addBox(-2.83F, 0.36F, -4.01F, 5.65F, 2.01F, 2.01F)
                        .texOffs(183, 101).mirror(false).addBox(-1.55F, 1.28F, -4.56F, 3.1F, 1.28F, 1.09F)
                        .texOffs(169, 127).mirror(false).addBox(-2.64F, 0F, -4.19F, 5.29F, 0.55F, 0.82F)
                        .texOffs(27, 95).mirror(false).addBox(-2.19F, -0.09F, -3.46F, 4.38F, 0.46F, 3.1F)
                        .texOffs(115, 115).mirror(false).addBox(1.55F, -0.55F, -4.38F, 1.37F, 0.41F, 1.37F)
                        .texOffs(124, 115).mirror(false).addBox(-2.92F, -0.55F, -4.38F, 1.37F, 0.41F, 1.37F),
                PartPose.offsetAndRotation(0F, -1.09F, -1.09F, 0F, 0F, 0F));
        PartDefinition p_d82 = p_jaw.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(196, 101).mirror(false).addBox(-0.59F, -1.37F, -0.59F, 1.19F, 1.64F, 1.19F),
                PartPose.offsetAndRotation(2.1F, 0.27F, -3.65F, 0.12F, 0F, 0.14F));
        PartDefinition p_d83 = p_d82.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(133, 115).mirror(false).addBox(-0.46F, -1.28F, -0.46F, 0.91F, 1.55F, 0.91F),
                PartPose.offsetAndRotation(0F, -1.23F, 0F, 0.18F, 0F, 0.12F));
        p_d83.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(138, 115).mirror(false).addBox(-0.25F, -1F, -0.25F, 0.5F, 1.28F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.14F, 0F, 0.18F, 0F, 0.1F));
        p_jaw.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(184, 127).mirror(false).addBox(-0.27F, -0.44F, -0.27F, 0.55F, 0.44F, 0.55F)
                        .texOffs(189, 127).mirror(false).addBox(-0.16F, -0.73F, -0.16F, 0.33F, 0.36F, 0.33F),
                PartPose.offsetAndRotation(0.41F, 0.09F, -3.92F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(194, 127).mirror(false).addBox(-0.27F, -0.33F, -0.27F, 0.55F, 0.33F, 0.55F)
                        .texOffs(199, 127).mirror(false).addBox(-0.16F, -0.55F, -0.16F, 0.33F, 0.27F, 0.33F),
                PartPose.offsetAndRotation(1.14F, 0.09F, -3.92F, 0F, 0F, 0F));
        PartDefinition p_d87 = p_jaw.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(205, 101).mirror().addBox(-0.59F, -1.37F, -0.59F, 1.19F, 1.64F, 1.19F),
                PartPose.offsetAndRotation(-2.1F, 0.27F, -3.65F, 0.12F, 0F, -0.14F));
        PartDefinition p_d88 = p_d87.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(143, 115).mirror().addBox(-0.46F, -1.28F, -0.46F, 0.91F, 1.55F, 0.91F),
                PartPose.offsetAndRotation(0F, -1.23F, 0F, 0.18F, 0F, -0.12F));
        p_d88.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(148, 115).mirror().addBox(-0.25F, -1F, -0.25F, 0.5F, 1.28F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.14F, 0F, 0.18F, 0F, -0.1F));
        p_jaw.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(204, 127).mirror(false).addBox(-0.27F, -0.44F, -0.27F, 0.55F, 0.44F, 0.55F)
                        .texOffs(209, 127).mirror(false).addBox(-0.16F, -0.73F, -0.16F, 0.33F, 0.36F, 0.33F),
                PartPose.offsetAndRotation(-0.41F, 0.09F, -3.92F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(214, 127).mirror(false).addBox(-0.27F, -0.33F, -0.27F, 0.55F, 0.33F, 0.55F)
                        .texOffs(219, 127).mirror(false).addBox(-0.16F, -0.55F, -0.16F, 0.33F, 0.27F, 0.33F),
                PartPose.offsetAndRotation(-1.14F, 0.09F, -3.92F, 0F, 0F, 0F));
        PartDefinition p_topknot = p_head.addOrReplaceChild("topknot", CubeListBuilder.create()
                        .texOffs(240, 75).mirror(false).addBox(-0.72F, 0F, -0.72F, 1.44F, 3.37F, 1.44F)
                        .texOffs(214, 101).mirror(false).addBox(-1.28F, 0.18F, -1.28F, 2.55F, 0.55F, 2.55F)
                        .texOffs(227, 101).mirror(false).addBox(-1.19F, 1.09F, -1.19F, 2.37F, 0.46F, 2.37F),
                PartPose.offsetAndRotation(0F, -6.38F, 1.46F, 0.55F, 0F, 0F));
        p_topknot.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(240, 101).mirror(false).addBox(-0.6F, 0F, -0.4F, 1.2F, 2.68F, 0.8F)
                        .texOffs(153, 115).mirror(false).addBox(-0.35F, 2.26F, -0.26F, 0.7F, 1.93F, 0.51F),
                PartPose.offsetAndRotation(0F, 0.27F, 0.6F, 0.12F, 0F, 0F));
        p_topknot.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(247, 101).mirror(false).addBox(-0.6F, 0F, -0.4F, 1.2F, 2.68F, 0.8F)
                        .texOffs(158, 115).mirror(false).addBox(-0.35F, 2.26F, -0.26F, 0.7F, 1.93F, 0.51F),
                PartPose.offsetAndRotation(0.6F, 0.27F, 0F, 0F, 0F, -0.12F));
        p_topknot.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(0, 106).mirror(false).addBox(-0.6F, 0F, -0.4F, 1.2F, 2.68F, 0.8F)
                        .texOffs(163, 115).mirror(false).addBox(-0.35F, 2.26F, -0.26F, 0.7F, 1.93F, 0.51F),
                PartPose.offsetAndRotation(0F, 0.27F, -0.6F, -0.12F, 0F, 0F));
        p_topknot.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(7, 106).mirror(false).addBox(-0.6F, 0F, -0.4F, 1.2F, 2.68F, 0.8F)
                        .texOffs(168, 115).mirror(false).addBox(-0.35F, 2.26F, -0.26F, 0.7F, 1.93F, 0.51F),
                PartPose.offsetAndRotation(-0.6F, 0.27F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_topknot_2 = p_topknot.addOrReplaceChild("topknot_2", CubeListBuilder.create()
                        .texOffs(0, 82).mirror(false).addBox(-0.61F, 0F, -0.61F, 1.21F, 3.37F, 1.21F),
                PartPose.offsetAndRotation(0F, 3.1F, 0F, 0.25F, 0F, 0F));
        p_topknot_2.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(14, 106).mirror(false).addBox(-0.51F, 0F, -0.34F, 1.01F, 2.68F, 0.67F)
                        .texOffs(173, 115).mirror(false).addBox(-0.29F, 2.26F, -0.22F, 0.59F, 1.93F, 0.43F),
                PartPose.offsetAndRotation(0.33F, 0.27F, 0.39F, 0.092F, 0F, -0.077F));
        p_topknot_2.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(21, 106).mirror(false).addBox(-0.51F, 0F, -0.34F, 1.01F, 2.68F, 0.67F)
                        .texOffs(178, 115).mirror(false).addBox(-0.29F, 2.26F, -0.22F, 0.59F, 1.93F, 0.43F),
                PartPose.offsetAndRotation(0.39F, 0.27F, -0.33F, -0.077F, 0F, -0.092F));
        p_topknot_2.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(28, 106).mirror(false).addBox(-0.51F, 0F, -0.34F, 1.01F, 2.68F, 0.67F)
                        .texOffs(183, 115).mirror(false).addBox(-0.29F, 2.26F, -0.22F, 0.59F, 1.93F, 0.43F),
                PartPose.offsetAndRotation(-0.33F, 0.27F, -0.39F, -0.092F, 0F, 0.077F));
        p_topknot_2.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(35, 106).mirror(false).addBox(-0.51F, 0F, -0.34F, 1.01F, 2.68F, 0.67F)
                        .texOffs(188, 115).mirror(false).addBox(-0.29F, 2.26F, -0.22F, 0.59F, 1.93F, 0.43F),
                PartPose.offsetAndRotation(-0.39F, 0.27F, 0.33F, 0.077F, 0F, 0.092F));
        PartDefinition p_topknot_3 = p_topknot_2.addOrReplaceChild("topknot_3", CubeListBuilder.create()
                        .texOffs(46, 95).mirror(false).addBox(-0.49F, 0F, -0.49F, 0.98F, 3.37F, 0.98F),
                PartPose.offsetAndRotation(0F, 3.1F, 0F, 0.25F, 0F, 0F));
        p_topknot_3.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(42, 106).mirror(false).addBox(-0.41F, 0F, -0.27F, 0.82F, 2.68F, 0.55F)
                        .texOffs(193, 115).mirror(false).addBox(-0.24F, 2.26F, -0.18F, 0.48F, 1.93F, 0.35F),
                PartPose.offsetAndRotation(0.4F, 0.27F, 0.07F, 0.02F, 0F, -0.118F));
        p_topknot_3.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(47, 106).mirror(false).addBox(-0.41F, 0F, -0.27F, 0.82F, 2.68F, 0.55F)
                        .texOffs(198, 115).mirror(false).addBox(-0.24F, 2.26F, -0.18F, 0.48F, 1.93F, 0.35F),
                PartPose.offsetAndRotation(0.07F, 0.27F, -0.4F, -0.118F, 0F, -0.02F));
        p_topknot_3.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(52, 106).mirror(false).addBox(-0.41F, 0F, -0.27F, 0.82F, 2.68F, 0.55F)
                        .texOffs(203, 115).mirror(false).addBox(-0.24F, 2.26F, -0.18F, 0.48F, 1.93F, 0.35F),
                PartPose.offsetAndRotation(-0.4F, 0.27F, -0.07F, -0.02F, 0F, 0.118F));
        p_topknot_3.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(57, 106).mirror(false).addBox(-0.41F, 0F, -0.27F, 0.82F, 2.68F, 0.55F)
                        .texOffs(208, 115).mirror(false).addBox(-0.24F, 2.26F, -0.18F, 0.48F, 1.93F, 0.35F),
                PartPose.offsetAndRotation(-0.07F, 0.27F, 0.4F, 0.118F, 0F, 0.02F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(230, 0).mirror(false).addBox(-2.74F, -2.19F, -2.83F, 5.47F, 4.56F, 5.65F)
                        .texOffs(55, 24).mirror(false).addBox(-2.55F, 1.82F, -2.64F, 5.11F, 3.46F, 5.29F)
                        .texOffs(48, 47).mirror(false).addBox(-2.1F, 4.56F, -2.19F, 4.19F, 3.46F, 4.38F)
                        .texOffs(9, 82).mirror(false).addBox(-1.82F, 1.82F, -3.1F, 3.65F, 3.28F, 1.09F),
                PartPose.offsetAndRotation(8.02F, -7.29F, 0F, -0.38F, 0F, -0.16F));
        p_left_arm.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(88, 67).mirror(false).addBox(-2.69F, -0.27F, -2.92F, 5.38F, 0.46F, 5.65F),
                PartPose.offsetAndRotation(0F, 2.74F, 0F, 0.05F, 0F, 0.08F));
        p_left_arm.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(113, 67).mirror(false).addBox(-2.69F, -0.27F, -2.92F, 5.38F, 0.46F, 5.65F),
                PartPose.offsetAndRotation(0F, 3.65F, 0F, 0.05F, 0F, 0.08F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(62, 106).mirror(false).addBox(-1.46F, -0.73F, 1.09F, 2.92F, 1.64F, 1.64F)
                        .texOffs(80, 24).mirror(false).addBox(-2.37F, 0F, -2.46F, 4.74F, 4.1F, 4.92F)
                        .texOffs(69, 47).mirror(false).addBox(-1.73F, 3.37F, -1.82F, 3.46F, 4.1F, 3.65F)
                        .texOffs(101, 24).mirror(false).addBox(-2.69F, 0.18F, -2.78F, 5.38F, 3.1F, 5.56F)
                        .texOffs(138, 67).mirror(false).addBox(-2.87F, 0.09F, -2.96F, 5.74F, 0.5F, 5.93F)
                        .texOffs(163, 67).mirror(false).addBox(-2.87F, 2.87F, -2.96F, 5.74F, 0.5F, 5.93F)
                        .texOffs(73, 106).mirror(false).addBox(-0.86F, 0.55F, -3.24F, 1.72F, 2.37F, 0.64F),
                PartPose.offsetAndRotation(0F, 7.84F, 0.18F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(22, 82).mirror(false).addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 3.46F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(43, 82).mirror(false).addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 4.38F, 0F, -0.1F, 0F, -0.1F));
        p_left_forearm.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(64, 82).mirror(false).addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 5.29F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(85, 82).mirror(false).addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 6.2F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(94, 57).mirror(false).addBox(-1.34F, -0.18F, -2.2F, 2.68F, 2.37F, 4.4F),
                PartPose.offsetAndRotation(0F, 7.11F, 0F, 0F, 0F, 0F));
        PartDefinition p_d110 = p_left_hand.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(213, 115).mirror(false).addBox(-0.46F, 0F, -0.46F, 0.92F, 1.37F, 0.92F),
                PartPose.offsetAndRotation(0.25F, 2.1F, -1.65F, -0.105F, 0F, 0.248F));
        p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(218, 115).mirror(false).addBox(-0.4F, 0F, -0.4F, 0.79F, 1.25F, 0.79F)
                        .texOffs(224, 127).mirror(false).addBox(-0.24F, 1.15F, -0.24F, 0.48F, 0.73F, 0.48F),
                PartPose.offsetAndRotation(0F, 1.25F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d112 = p_left_hand.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(223, 115).mirror(false).addBox(-0.46F, 0F, -0.46F, 0.92F, 1.59F, 0.92F),
                PartPose.offsetAndRotation(0.25F, 2.1F, -0.55F, -0.035F, 0F, 0.248F));
        p_d112.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(228, 115).mirror(false).addBox(-0.4F, 0F, -0.4F, 0.79F, 1.45F, 0.79F)
                        .texOffs(229, 127).mirror(false).addBox(-0.24F, 1.33F, -0.24F, 0.48F, 0.73F, 0.48F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d114 = p_left_hand.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(233, 115).mirror(false).addBox(-0.46F, 0F, -0.46F, 0.92F, 1.59F, 0.92F),
                PartPose.offsetAndRotation(0.25F, 2.1F, 0.55F, 0.035F, 0F, 0.248F));
        p_d114.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(238, 115).mirror(false).addBox(-0.4F, 0F, -0.4F, 0.79F, 1.45F, 0.79F)
                        .texOffs(234, 127).mirror(false).addBox(-0.24F, 1.33F, -0.24F, 0.48F, 0.73F, 0.48F),
                PartPose.offsetAndRotation(0F, 1.45F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d116 = p_left_hand.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(243, 115).mirror(false).addBox(-0.46F, 0F, -0.46F, 0.92F, 1.37F, 0.92F),
                PartPose.offsetAndRotation(0.25F, 2.1F, 1.65F, 0.105F, 0F, 0.248F));
        p_d116.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(248, 115).mirror(false).addBox(-0.4F, 0F, -0.4F, 0.79F, 1.25F, 0.79F)
                        .texOffs(239, 127).mirror(false).addBox(-0.24F, 1.15F, -0.24F, 0.48F, 0.73F, 0.48F),
                PartPose.offsetAndRotation(0F, 1.25F, 0F, 0F, 0F, 0.45F));
        p_left_hand.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(0, 119).mirror(false).addBox(-0.5F, 0F, -0.5F, 0.99F, 1.92F, 0.99F)
                        .texOffs(244, 127).mirror(false).addBox(-0.28F, 1.8F, -0.28F, 0.55F, 0.58F, 0.55F),
                PartPose.offsetAndRotation(-0.42F, 0.65F, -2.02F, -0.55F, 0F, 0.15F));
        p_left_forearm.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(5, 119).mirror(false).addBox(-0.41F, -1.02F, -0.41F, 0.82F, 1.08F, 0.82F)
                        .texOffs(249, 127).mirror(false).addBox(-0.3F, -1.41F, -0.3F, 0.59F, 0.49F, 0.59F)
                        .texOffs(0, 130).mirror(false).addBox(-0.15F, -1.64F, -0.15F, 0.3F, 0.33F, 0.3F),
                PartPose.offsetAndRotation(2.64F, 1.73F, -1.46F, 0F, 0F, 1.57F));
        p_left_forearm.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(10, 119).mirror(false).addBox(-0.41F, -1.02F, -0.41F, 0.82F, 1.08F, 0.82F)
                        .texOffs(5, 130).mirror(false).addBox(-0.3F, -1.41F, -0.3F, 0.59F, 0.49F, 0.59F)
                        .texOffs(10, 130).mirror(false).addBox(-0.15F, -1.64F, -0.15F, 0.3F, 0.33F, 0.3F),
                PartPose.offsetAndRotation(2.64F, 1.73F, 1.46F, 0F, 0F, 1.57F));
        PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.55F, -2.37F, 0F, 0F, 0F, -0.18F));
        PartDefinition p_d121 = p_left_pauldron.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(86, 47).mirror(false).addBox(-2.63F, -2.01F, -3.14F, 5.27F, 1.28F, 6.28F),
                PartPose.offsetAndRotation(0.18F, 0.55F, 0F, 0F, 0F, 0.42F));
        p_d121.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(126, 24).mirror(false).addBox(-3.46F, -1F, -3.74F, 6.93F, 1.82F, 7.48F)
                        .texOffs(113, 47).mirror(false).addBox(-3.57F, 0.69F, -3.88F, 7.2F, 0.36F, 7.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.05F));
        p_d121.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(157, 24).mirror(false).addBox(-3.26F, -1F, -3.55F, 6.51F, 1.82F, 7.1F)
                        .texOffs(146, 47).mirror(false).addBox(-3.37F, 0.69F, -3.69F, 6.79F, 0.36F, 7.38F),
                PartPose.offsetAndRotation(0.32F, 1.31F, 0F, 0F, 0F, 0.07F));
        p_d121.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(177, 47).mirror(false).addBox(-3.05F, -1F, -3.36F, 6.1F, 1.82F, 6.73F)
                        .texOffs(111, 57).mirror(false).addBox(-3.16F, 0.69F, -3.5F, 6.37F, 0.36F, 7F),
                PartPose.offsetAndRotation(0.64F, 2.63F, 0F, 0F, 0F, 0.19F));
        PartDefinition p_pauldron_spike_0 = p_left_pauldron.addOrReplaceChild("pauldron_spike_0", CubeListBuilder.create()
                        .texOffs(15, 119).mirror(false).addBox(-0.82F, -0.55F, -0.82F, 1.64F, 0.73F, 1.64F),
                PartPose.offsetAndRotation(1.82F, -0.73F, -2.37F, 0F, 0F, 0.5F));
        p_pauldron_spike_0.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(51, 95).mirror(false).addBox(-0.59F, -2.26F, -0.59F, 1.19F, 2.41F, 1.19F)
                        .texOffs(24, 119).mirror(false).addBox(-0.43F, -3.14F, -0.43F, 0.85F, 1.09F, 0.85F)
                        .texOffs(15, 130).mirror(false).addBox(-0.21F, -3.65F, -0.21F, 0.43F, 0.73F, 0.43F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_pauldron_spike_1 = p_left_pauldron.addOrReplaceChild("pauldron_spike_1", CubeListBuilder.create()
                        .texOffs(29, 119).mirror(false).addBox(-0.82F, -0.55F, -0.82F, 1.64F, 0.73F, 1.64F),
                PartPose.offsetAndRotation(1.82F, -0.73F, 0F, 0F, 0F, 0.5F));
        p_pauldron_spike_1.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(60, 95).mirror(false).addBox(-0.59F, -2.26F, -0.59F, 1.19F, 2.41F, 1.19F)
                        .texOffs(38, 119).mirror(false).addBox(-0.43F, -3.14F, -0.43F, 0.85F, 1.09F, 0.85F)
                        .texOffs(20, 130).mirror(false).addBox(-0.21F, -3.65F, -0.21F, 0.43F, 0.73F, 0.43F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_pauldron_spike_2 = p_left_pauldron.addOrReplaceChild("pauldron_spike_2", CubeListBuilder.create()
                        .texOffs(43, 119).mirror(false).addBox(-0.82F, -0.55F, -0.82F, 1.64F, 0.73F, 1.64F),
                PartPose.offsetAndRotation(1.82F, -0.73F, 2.37F, 0F, 0F, 0.5F));
        p_pauldron_spike_2.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(69, 95).mirror(false).addBox(-0.59F, -2.26F, -0.59F, 1.19F, 2.41F, 1.19F)
                        .texOffs(52, 119).mirror(false).addBox(-0.43F, -3.14F, -0.43F, 0.85F, 1.09F, 0.85F)
                        .texOffs(25, 130).mirror(false).addBox(-0.21F, -3.65F, -0.21F, 0.43F, 0.73F, 0.43F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 24).mirror().addBox(-2.74F, -2.19F, -2.83F, 5.47F, 4.56F, 5.65F)
                        .texOffs(188, 24).mirror().addBox(-2.55F, 1.82F, -2.64F, 5.11F, 3.46F, 5.29F)
                        .texOffs(206, 47).mirror().addBox(-2.1F, 4.56F, -2.19F, 4.19F, 3.46F, 4.38F)
                        .texOffs(106, 82).mirror().addBox(-1.82F, 1.82F, -3.1F, 3.65F, 3.28F, 1.09F),
                PartPose.offsetAndRotation(-8.02F, -7.29F, 0F, -0.38F, 0F, 0.16F));
        p_right_arm.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(188, 67).mirror().addBox(-2.69F, -0.27F, -2.92F, 5.38F, 0.46F, 5.65F),
                PartPose.offsetAndRotation(0F, 2.74F, 0F, 0.05F, 0F, -0.08F));
        p_right_arm.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(213, 67).mirror().addBox(-2.69F, -0.27F, -2.92F, 5.38F, 0.46F, 5.65F),
                PartPose.offsetAndRotation(0F, 3.65F, 0F, 0.05F, 0F, -0.08F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(80, 106).mirror().addBox(-1.46F, -0.73F, 1.09F, 2.92F, 1.64F, 1.64F)
                        .texOffs(213, 24).mirror().addBox(-2.37F, 0F, -2.46F, 4.74F, 4.1F, 4.92F)
                        .texOffs(227, 47).mirror().addBox(-1.73F, 3.37F, -1.82F, 3.46F, 4.1F, 3.65F),
                PartPose.offsetAndRotation(0F, 7.84F, 0.18F, -0.32F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(119, 82).mirror().addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 3.46F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(140, 82).mirror().addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 4.38F, 0F, -0.1F, 0F, -0.1F));
        p_right_forearm.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(161, 82).mirror().addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 5.29F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(182, 82).mirror().addBox(-2.37F, -0.46F, -2.46F, 4.74F, 0.82F, 4.92F),
                PartPose.offsetAndRotation(0F, 6.2F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(140, 57).mirror().addBox(-1.89F, -0.18F, -1.68F, 3.77F, 3.46F, 3.57F)
                        .texOffs(57, 119).mirror().addBox(-2.1F, -0.05F, -2.6F, 4.19F, 0.69F, 1.43F)
                        .texOffs(72, 119).mirror().addBox(-2.1F, 0.77F, -2.6F, 4.19F, 0.69F, 1.43F)
                        .texOffs(87, 119).mirror().addBox(-2.1F, 1.58F, -2.6F, 4.19F, 0.69F, 1.43F)
                        .texOffs(102, 119).mirror().addBox(-2.1F, 2.4F, -2.6F, 4.19F, 0.69F, 1.43F),
                PartPose.offsetAndRotation(0F, 7.11F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(78, 95).mirror().addBox(-0.55F, 0F, -1.76F, 1.09F, 1.04F, 2.6F),
                PartPose.offsetAndRotation(1.76F, 0.51F, -1.26F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.73F, -0.73F, -14.59F, 1.46F, 1.46F, 20.06F)
                        .texOffs(117, 119).mirror(false).addBox(-0.91F, -0.91F, -2.37F, 1.82F, 1.82F, 0.82F)
                        .texOffs(124, 119).mirror(false).addBox(-0.91F, -0.91F, -1.28F, 1.82F, 1.82F, 0.82F)
                        .texOffs(131, 119).mirror(false).addBox(-0.91F, -0.91F, -0.18F, 1.82F, 1.82F, 0.82F)
                        .texOffs(138, 119).mirror(false).addBox(-0.91F, -0.91F, 0.91F, 1.82F, 1.82F, 0.82F)
                        .texOffs(145, 119).mirror(false).addBox(-0.91F, -0.91F, 2.01F, 1.82F, 1.82F, 0.82F)
                        .texOffs(152, 119).mirror(false).addBox(-0.91F, -0.91F, -8.21F, 1.82F, 1.82F, 0.82F)
                        .texOffs(159, 119).mirror(false).addBox(-0.91F, -0.91F, -9.12F, 1.82F, 1.82F, 0.82F)
                        .texOffs(157, 57).mirror(false).addBox(-0.91F, -1.09F, -14.77F, 1.82F, 2.37F, 4.01F)
                        .texOffs(203, 82).mirror(false).addBox(-0.59F, 0.91F, -15.14F, 1.19F, 1.28F, 3.65F)
                        .texOffs(238, 67).mirror(false).addBox(-0.54F, 2.05F, -15.5F, 1.07F, 1.28F, 4.7F)
                        .texOffs(172, 57).mirror(false).addBox(-0.48F, 3.19F, -15.87F, 0.96F, 1.28F, 5.74F)
                        .texOffs(0, 57).mirror(false).addBox(-0.42F, 4.33F, -16.23F, 0.84F, 1.28F, 6.79F)
                        .texOffs(234, 24).mirror(false).addBox(-0.36F, 5.47F, -16.59F, 0.73F, 1.28F, 7.84F)
                        .texOffs(0, 36).mirror(false).addBox(-0.23F, 6.57F, -16.78F, 0.46F, 1F, 8.02F)
                        .texOffs(30, 130).mirror(false).addBox(-0.27F, 7.2F, -15.32F, 0.55F, 0.55F, 0.55F)
                        .texOffs(35, 130).mirror(false).addBox(-0.27F, 7.2F, -12.22F, 0.55F, 0.55F, 0.55F)
                        .texOffs(40, 130).mirror(false).addBox(-0.27F, 7.2F, -10.03F, 0.55F, 0.55F, 0.55F)
                        .texOffs(89, 95).mirror(false).addBox(-0.55F, -1.82F, -14.04F, 1.09F, 1.19F, 2.19F)
                        .texOffs(91, 106).mirror(false).addBox(-0.44F, -2.83F, -13.77F, 0.88F, 1.19F, 1.55F)
                        .texOffs(166, 119).mirror(false).addBox(-0.33F, -3.83F, -13.49F, 0.66F, 1.19F, 0.91F),
                PartPose.offsetAndRotation(0F, 1.82F, 0F, 0.2F, 0F, 0F));
        p_weapon.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(100, 95).mirror(false).addBox(-0.98F, -1.86F, -0.88F, 1.97F, 1.53F, 2.08F)
                        .texOffs(45, 130).mirror(false).addBox(-1.09F, -1.64F, -1.15F, 2.19F, 0.49F, 0.77F)
                        .texOffs(171, 119).mirror(false).addBox(-0.66F, -1.26F, -2.52F, 1.31F, 0.71F, 1.86F)
                        .texOffs(54, 130).mirror(false).addBox(-0.49F, -1.09F, -2.95F, 0.98F, 0.55F, 0.66F)
                        .texOffs(180, 119).mirror(false).addBox(-0.71F, -0.38F, -1.97F, 1.42F, 0.33F, 1.97F)
                        .texOffs(59, 130).mirror(false).addBox(0.3F, -1.26F, -1.09F, 0.6F, 0.55F, 0.33F)
                        .texOffs(64, 130).mirror(false).addBox(0.08F, -1.04F, -3.01F, 0.25F, 0.27F, 0.16F)
                        .texOffs(69, 130).mirror(false).addBox(0.44F, -0.6F, -2.74F, 0.22F, 0.44F, 0.27F)
                        .texOffs(74, 130).mirror(false).addBox(0.44F, -0.6F, -2.26F, 0.22F, 0.28F, 0.27F)
                        .texOffs(79, 130).mirror(false).addBox(0.44F, -0.6F, -1.79F, 0.22F, 0.36F, 0.27F)
                        .texOffs(84, 130).mirror(false).addBox(0.44F, -0.6F, -1.31F, 0.22F, 0.23F, 0.27F)
                        .texOffs(89, 130).mirror().addBox(-0.9F, -1.26F, -1.09F, 0.6F, 0.55F, 0.33F)
                        .texOffs(94, 130).mirror().addBox(-0.33F, -1.04F, -3.01F, 0.25F, 0.27F, 0.16F)
                        .texOffs(99, 130).mirror().addBox(-0.66F, -0.6F, -2.74F, 0.22F, 0.44F, 0.27F)
                        .texOffs(104, 130).mirror().addBox(-0.66F, -0.6F, -2.26F, 0.22F, 0.28F, 0.27F)
                        .texOffs(109, 130).mirror().addBox(-0.66F, -0.6F, -1.79F, 0.22F, 0.36F, 0.27F)
                        .texOffs(114, 130).mirror().addBox(-0.66F, -0.6F, -1.31F, 0.22F, 0.23F, 0.27F),
                PartPose.offsetAndRotation(0F, 0.55F, -15.14F, 0F, 0F, 0F));
        PartDefinition p_d136 = p_weapon.addOrReplaceChild("d136", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.91F, 4.92F, 0F, 0F, 0F));
        PartDefinition p_d137 = p_d136.addOrReplaceChild("d137", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.571F, 0F));
        p_d137.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(98, 106).mirror(false).addBox(-0.4F, 0F, -0.14F, 0.8F, 2.42F, 0.27F)
                        .texOffs(189, 119).mirror(false).addBox(-0.4F, 2.35F, -0.18F, 0.8F, 1.1F, 0.36F)
                        .texOffs(119, 130).mirror(false).addBox(-0.33F, 3.36F, -0.11F, 0.23F, 0.98F, 0.22F)
                        .texOffs(124, 130).mirror(false).addBox(0.04F, 3.36F, -0.11F, 0.23F, 0.92F, 0.22F),
                PartPose.offsetAndRotation(-0.36F, 0F, -0.16F, 0F, 0F, 0F));
        p_d137.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(103, 106).mirror(false).addBox(-0.4F, 0F, -0.14F, 0.8F, 2.29F, 0.27F)
                        .texOffs(194, 119).mirror(false).addBox(-0.4F, 2.23F, -0.18F, 0.8F, 1.05F, 0.36F)
                        .texOffs(129, 130).mirror(false).addBox(-0.33F, 3.18F, -0.11F, 0.23F, 0.73F, 0.22F)
                        .texOffs(134, 130).mirror(false).addBox(0.04F, 3.18F, -0.11F, 0.23F, 0.69F, 0.22F),
                PartPose.offsetAndRotation(0.36F, 0F, 0.16F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(199, 119).mirror(false).addBox(-0.27F, -1.23F, -0.09F, 0.55F, 1.73F, 0.27F),
                PartPose.offsetAndRotation(-5.11F, -6.2F, -5.01F, 0.05F, 0.1F, -0.3F));
        p_chest.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(204, 119).mirror(false).addBox(-0.27F, -1.5F, -0.09F, 0.55F, 1.73F, 0.27F),
                PartPose.offsetAndRotation(-4.42F, -6.2F, -5.01F, 0.05F, 0.1F, -0.1F));
        p_chest.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(209, 119).mirror(false).addBox(-0.27F, -1.5F, -0.09F, 0.55F, 1.73F, 0.27F),
                PartPose.offsetAndRotation(-3.74F, -6.2F, -5.01F, 0.05F, 0.1F, 0.1F));
        p_chest.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(214, 119).mirror(false).addBox(-0.27F, -1.23F, -0.09F, 0.55F, 1.73F, 0.27F),
                PartPose.offsetAndRotation(-3.05F, -6.2F, -5.01F, 0.05F, 0.1F, 0.3F));
        p_chest.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(219, 119).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(0F, -10.39F, -3.46F, 0F, 0F, 0.3F));
        p_chest.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(228, 119).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(2.36F, -10.32F, -2.77F, 0F, -0.628F, -0.3F));
        p_chest.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(237, 119).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(3.82F, -10.14F, -0.94F, 0F, -1.257F, 0.3F));
        p_chest.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(246, 119).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(3.82F, -9.92F, 1.31F, 0F, -1.885F, -0.3F));
        p_chest.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(0, 123).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(2.36F, -9.73F, 3.13F, 0F, -2.513F, 0.3F));
        p_chest.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(9, 123).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(0F, -9.67F, 3.83F, 0F, -3.142F, -0.3F));
        p_chest.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(18, 123).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(-2.36F, -9.73F, 3.13F, 0F, -3.77F, 0.3F));
        p_chest.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(27, 123).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(-3.82F, -9.92F, 1.31F, 0F, -4.398F, -0.3F));
        p_chest.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(36, 123).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(-3.82F, -10.14F, -0.94F, 0F, -5.027F, 0.3F));
        p_chest.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(45, 123).mirror(false).addBox(-1.37F, -0.64F, -0.46F, 2.74F, 1.28F, 0.91F),
                PartPose.offsetAndRotation(-2.36F, -10.32F, -2.77F, 0F, -5.655F, -0.3F));
        return LayerDefinition.create(mesh, 256, 256);
        // GENERATED-END orc_brute
    }

    public static LayerDefinition createRavagerLayer() {
        // GENERATED-START orc_ravager (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(132, 0).mirror(false).addBox(-3.31F, -1.64F, -2.71F, 6.63F, 3.78F, 5.42F)
                        .texOffs(201, 0).mirror(false).addBox(-3.73F, -2.05F, -3.12F, 7.46F, 1.56F, 6.25F)
                        .texOffs(141, 65).mirror(false).addBox(-1.17F, -2.22F, -3.41F, 2.34F, 1.89F, 0.41F)
                        .texOffs(150, 65).mirror(false).addBox(-0.55F, -1.93F, -3.53F, 1.09F, 1.31F, 0.25F)
                        .texOffs(40, 82).mirror(false).addBox(-2.85F, -1.51F, -3.25F, 0.33F, 0.33F, 0.25F)
                        .texOffs(45, 82).mirror(false).addBox(-1.8F, -1.51F, -3.25F, 0.33F, 0.33F, 0.25F)
                        .texOffs(50, 82).mirror(false).addBox(1.62F, -1.51F, -3.25F, 0.33F, 0.33F, 0.25F)
                        .texOffs(55, 82).mirror(false).addBox(2.67F, -1.51F, -3.25F, 0.33F, 0.33F, 0.25F)
                        .texOffs(54, 54).mirror(false).addBox(1.64F, -1.27F, -4.03F, 1.64F, 1.81F, 1.07F)
                        .texOffs(157, 65).mirror(false).addBox(1.56F, -1.43F, -4.15F, 1.81F, 0.74F, 1.19F)
                        .texOffs(60, 82).mirror(false).addBox(2.3F, -0.7F, -4.27F, 0.33F, 0.37F, 0.25F)
                        .texOffs(63, 54).mirror(false).addBox(-3.98F, -1.27F, -4.03F, 1.4F, 1.81F, 1.07F)
                        .texOffs(166, 65).mirror(false).addBox(-4.06F, -1.43F, -4.15F, 1.56F, 0.74F, 1.19F)
                        .texOffs(65, 82).mirror(false).addBox(-3.44F, -0.7F, -4.27F, 0.33F, 0.37F, 0.25F),
                PartPose.offsetAndRotation(0F, 12.82F, 0.82F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(70, 82).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.74F, 0.49F)
                        .texOffs(75, 82).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(-1.48F, -0.49F, -3.37F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(80, 82).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.64F, 0.49F)
                        .texOffs(85, 82).mirror(false).addBox(-0.15F, 0.53F, -0.15F, 0.3F, 0.53F, 0.3F),
                PartPose.offsetAndRotation(-0.66F, -0.49F, -3.37F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(90, 82).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.74F, 0.49F)
                        .texOffs(95, 82).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(0.16F, -0.49F, -3.37F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(100, 82).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.64F, 0.49F)
                        .texOffs(105, 82).mirror(false).addBox(-0.15F, 0.53F, -0.15F, 0.3F, 0.53F, 0.3F),
                PartPose.offsetAndRotation(0.99F, -0.49F, -3.37F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(110, 82).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.74F, 0.49F)
                        .texOffs(115, 82).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(1.81F, -0.49F, -3.37F, 0F, 0F, 0F));
        PartDefinition p_front_flap = p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(120, 82).mirror(false).addBox(-1.48F, 1.48F, -0.62F, 0.49F, 0.49F, 0.41F)
                        .texOffs(125, 82).mirror(false).addBox(-0.16F, 2.63F, -0.62F, 0.49F, 0.49F, 0.41F)
                        .texOffs(130, 82).mirror(false).addBox(1.15F, 1.48F, -0.62F, 0.49F, 0.49F, 0.41F),
                PartPose.offsetAndRotation(0F, -0.33F, -2.96F, -0.05F, 0F, 0F));
        PartDefinition p_d5 = p_front_flap.addOrReplaceChild("d5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(106, 41).mirror(false).addBox(-0.63F, 0F, -0.29F, 1.27F, 3.89F, 0.58F)
                        .texOffs(175, 65).mirror(false).addBox(-0.63F, 3.78F, -0.37F, 1.27F, 1.78F, 0.75F)
                        .texOffs(135, 82).mirror(false).addBox(-0.52F, 5.48F, -0.23F, 0.37F, 0.97F, 0.46F)
                        .texOffs(140, 82).mirror(false).addBox(0.06F, 5.48F, -0.23F, 0.37F, 0.91F, 0.46F),
                PartPose.offsetAndRotation(-1.73F, 0F, -0.16F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(113, 41).mirror(false).addBox(-0.63F, 0F, -0.29F, 1.27F, 3.77F, 0.58F)
                        .texOffs(182, 65).mirror(false).addBox(-0.63F, 3.66F, -0.37F, 1.27F, 1.72F, 0.75F)
                        .texOffs(145, 82).mirror(false).addBox(-0.52F, 5.3F, -0.23F, 0.37F, 0.72F, 0.46F)
                        .texOffs(150, 82).mirror(false).addBox(0.06F, 5.3F, -0.23F, 0.37F, 0.68F, 0.46F),
                PartPose.offsetAndRotation(-0.58F, 0F, 0.16F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(120, 41).mirror(false).addBox(-0.63F, 0F, -0.29F, 1.27F, 3.37F, 0.58F)
                        .texOffs(189, 65).mirror(false).addBox(-0.63F, 3.27F, -0.37F, 1.27F, 1.54F, 0.75F)
                        .texOffs(155, 82).mirror(false).addBox(-0.52F, 4.73F, -0.23F, 0.37F, 0.93F, 0.46F)
                        .texOffs(160, 82).mirror(false).addBox(0.06F, 4.73F, -0.23F, 0.37F, 0.43F, 0.46F),
                PartPose.offsetAndRotation(0.58F, 0F, -0.16F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(127, 41).mirror(false).addBox(-0.63F, 0F, -0.29F, 1.27F, 4F, 0.58F)
                        .texOffs(196, 65).mirror(false).addBox(-0.63F, 3.88F, -0.37F, 1.27F, 1.83F, 0.75F)
                        .texOffs(165, 82).mirror(false).addBox(-0.52F, 5.63F, -0.23F, 0.37F, 0.96F, 0.46F)
                        .texOffs(170, 82).mirror(false).addBox(0.06F, 5.63F, -0.23F, 0.37F, 0.67F, 0.46F),
                PartPose.offsetAndRotation(1.73F, 0F, 0.16F, 0F, 0F, 0F));
        PartDefinition p_back_flap = p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.33F, 2.96F, 0.08F, 0F, 0F));
        p_back_flap.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(72, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(203, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(-2.22F, 0F, -0.33F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(79, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(208, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.33F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(86, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(213, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(0.74F, 0F, -0.33F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(93, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(218, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(2.22F, 0F, -0.33F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(100, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(223, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(-2.22F, 1.48F, -0.08F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(107, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(228, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(-0.74F, 1.48F, -0.08F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(114, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(233, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(0.74F, 1.48F, -0.08F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(121, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(238, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(2.22F, 1.48F, -0.08F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(128, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(243, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(-2.22F, 2.96F, 0.16F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(135, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(248, 65).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(-0.74F, 2.96F, 0.16F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(142, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(0, 70).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(0.74F, 2.96F, 0.16F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(149, 54).mirror(false).addBox(-0.86F, 0F, -0.37F, 1.73F, 2.21F, 0.74F)
                        .texOffs(5, 70).mirror(false).addBox(-0.5F, 1.86F, -0.24F, 1F, 1.59F, 0.47F),
                PartPose.offsetAndRotation(2.22F, 2.96F, 0.16F, 0.12F, 0F, -0.105F));
        p_hips.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(226, 25).mirror(false).addBox(-0.37F, 0F, -1.07F, 0.74F, 2.63F, 2.14F)
                        .texOffs(156, 54).mirror(false).addBox(-0.21F, 2.22F, -0.68F, 0.43F, 1.89F, 1.37F),
                PartPose.offsetAndRotation(3.38F, -0.66F, -1.81F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(235, 25).mirror(false).addBox(-0.37F, 0F, -1.07F, 0.74F, 2.63F, 2.14F)
                        .texOffs(163, 54).mirror(false).addBox(-0.21F, 2.22F, -0.68F, 0.43F, 1.89F, 1.37F),
                PartPose.offsetAndRotation(3.38F, -0.66F, 0F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(244, 25).mirror(false).addBox(-0.37F, 0F, -1.07F, 0.74F, 2.63F, 2.14F)
                        .texOffs(170, 54).mirror(false).addBox(-0.21F, 2.22F, -0.68F, 0.43F, 1.89F, 1.37F),
                PartPose.offsetAndRotation(3.38F, -0.66F, 1.81F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(0, 34).mirror(false).addBox(-0.37F, 0F, -1.07F, 0.74F, 2.63F, 2.14F)
                        .texOffs(177, 54).mirror(false).addBox(-0.21F, 2.22F, -0.68F, 0.43F, 1.89F, 1.37F),
                PartPose.offsetAndRotation(-3.38F, -0.66F, -1.81F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(9, 34).mirror(false).addBox(-0.37F, 0F, -1.07F, 0.74F, 2.63F, 2.14F)
                        .texOffs(184, 54).mirror(false).addBox(-0.21F, 2.22F, -0.68F, 0.43F, 1.89F, 1.37F),
                PartPose.offsetAndRotation(-3.38F, -0.66F, 0F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(18, 34).mirror(false).addBox(-0.37F, 0F, -1.07F, 0.74F, 2.63F, 2.14F)
                        .texOffs(191, 54).mirror(false).addBox(-0.21F, 2.22F, -0.68F, 0.43F, 1.89F, 1.37F),
                PartPose.offsetAndRotation(-3.38F, -0.66F, 1.81F, 0F, 0F, 0.16F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(232, 0).mirror(false).addBox(-2.14F, -0.66F, -2.22F, 4.27F, 3.12F, 4.44F)
                        .texOffs(123, 15).mirror(false).addBox(-1.64F, 1.81F, -1.81F, 3.29F, 3.12F, 3.62F)
                        .texOffs(140, 15).mirror(false).addBox(-2.22F, -0.58F, -2.3F, 4.44F, 2.3F, 4.6F)
                        .texOffs(198, 54).mirror(false).addBox(-1.4F, 1.81F, -2.47F, 2.63F, 2.47F, 0.82F),
                PartPose.offsetAndRotation(2.14F, 1.31F, 0F, -0.32F, 0F, -0.07F));
        p_left_thigh.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(175, 82).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.4F, 0.95F, 0.49F)
                        .texOffs(182, 82).mirror(false).addBox(-0.41F, 0.8F, -0.16F, 0.81F, 0.68F, 0.32F),
                PartPose.offsetAndRotation(-1.4F, 1.31F, -2.14F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(10, 70).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.49F, 0.95F, 1.4F)
                        .texOffs(187, 82).mirror(false).addBox(-0.14F, 0.8F, -0.45F, 0.29F, 0.68F, 0.89F),
                PartPose.offsetAndRotation(2.14F, 1.31F, -1.4F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(17, 70).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.4F, 1.37F, 0.49F)
                        .texOffs(192, 82).mirror(false).addBox(-0.41F, 1.15F, -0.16F, 0.81F, 0.98F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.31F, -2.14F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(207, 54).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.49F, 1.37F, 1.4F)
                        .texOffs(197, 82).mirror(false).addBox(-0.14F, 1.15F, -0.45F, 0.29F, 0.98F, 0.89F),
                PartPose.offsetAndRotation(2.14F, 1.31F, 0F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(202, 82).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.4F, 0.95F, 0.49F)
                        .texOffs(209, 82).mirror(false).addBox(-0.41F, 0.8F, -0.16F, 0.81F, 0.68F, 0.32F),
                PartPose.offsetAndRotation(1.4F, 1.31F, -2.14F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(24, 70).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.49F, 0.95F, 1.4F)
                        .texOffs(214, 82).mirror(false).addBox(-0.14F, 0.8F, -0.45F, 0.29F, 0.68F, 0.89F),
                PartPose.offsetAndRotation(2.14F, 1.31F, 1.4F, 0F, 0F, -0.08F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(128, 25).mirror(false).addBox(-1.64F, 0F, -1.73F, 3.29F, 2.71F, 3.45F)
                        .texOffs(27, 34).mirror(false).addBox(-1.31F, 2.05F, -1.31F, 2.63F, 2.71F, 2.63F)
                        .texOffs(134, 41).mirror(false).addBox(-1.23F, 0.33F, 0.99F, 2.47F, 2.14F, 1.07F)
                        .texOffs(31, 70).mirror(false).addBox(-1.48F, -1.07F, -2.22F, 2.96F, 1.81F, 0.82F)
                        .texOffs(40, 70).mirror(false).addBox(-0.49F, -0.82F, -2.63F, 0.99F, 1.23F, 0.58F),
                PartPose.offsetAndRotation(0F, 4.85F, -0.16F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(145, 41).mirror(false).addBox(-1.73F, -0.33F, -1.81F, 3.45F, 0.62F, 3.62F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(162, 41).mirror(false).addBox(-1.66F, -0.33F, -1.74F, 3.32F, 0.62F, 3.48F),
                PartPose.offsetAndRotation(0F, 2.26F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(179, 41).mirror(false).addBox(-1.59F, -0.33F, -1.68F, 3.19F, 0.62F, 3.35F),
                PartPose.offsetAndRotation(0F, 2.96F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(196, 41).mirror(false).addBox(-1.53F, -0.33F, -1.61F, 3.06F, 0.62F, 3.22F),
                PartPose.offsetAndRotation(0F, 3.66F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(40, 34).mirror(false).addBox(-1.66F, 0F, -2.14F, 3.31F, 1.48F, 3.57F)
                        .texOffs(213, 41).mirror(false).addBox(-1.92F, 0.41F, -3.16F, 0.89F, 1.07F, 2.38F)
                        .texOffs(219, 82).mirror(false).addBox(-1.7F, 0.86F, -3.68F, 0.43F, 0.62F, 0.66F)
                        .texOffs(222, 41).mirror(false).addBox(-0.94F, 0.41F, -3.37F, 0.89F, 1.07F, 2.38F)
                        .texOffs(224, 82).mirror(false).addBox(-0.71F, 0.86F, -3.9F, 0.43F, 0.62F, 0.66F)
                        .texOffs(231, 41).mirror(false).addBox(0.05F, 0.41F, -3.37F, 0.89F, 1.07F, 2.38F)
                        .texOffs(229, 82).mirror(false).addBox(0.28F, 0.86F, -3.9F, 0.43F, 0.62F, 0.66F)
                        .texOffs(240, 41).mirror(false).addBox(1.04F, 0.41F, -3.16F, 0.89F, 1.07F, 2.38F)
                        .texOffs(234, 82).mirror(false).addBox(1.26F, 0.86F, -3.68F, 0.43F, 0.62F, 0.66F)
                        .texOffs(214, 54).mirror(false).addBox(-1.81F, 0.16F, -0.99F, 3.62F, 0.58F, 2.14F),
                PartPose.offsetAndRotation(0F, 4.11F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(0, 15).mirror().addBox(-2.14F, -0.66F, -2.22F, 4.27F, 3.12F, 4.44F)
                        .texOffs(161, 15).mirror().addBox(-1.64F, 1.81F, -1.81F, 3.29F, 3.12F, 3.62F)
                        .texOffs(178, 15).mirror().addBox(-2.22F, -0.58F, -2.3F, 4.44F, 2.3F, 4.6F)
                        .texOffs(229, 54).mirror().addBox(-1.23F, 1.81F, -2.47F, 2.63F, 2.47F, 0.82F),
                PartPose.offsetAndRotation(-2.14F, 1.31F, 0F, -0.32F, 0F, 0.07F));
        p_right_thigh.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(239, 82).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.4F, 0.95F, 0.49F)
                        .texOffs(246, 82).mirror(false).addBox(-0.41F, 0.8F, -0.16F, 0.81F, 0.68F, 0.32F),
                PartPose.offsetAndRotation(-1.4F, 1.31F, -2.14F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(45, 70).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.49F, 0.95F, 1.4F)
                        .texOffs(251, 82).mirror(false).addBox(-0.14F, 0.8F, -0.45F, 0.29F, 0.68F, 0.89F),
                PartPose.offsetAndRotation(-2.14F, 1.31F, -1.4F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(52, 70).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.4F, 1.37F, 0.49F)
                        .texOffs(0, 86).mirror(false).addBox(-0.41F, 1.15F, -0.16F, 0.81F, 0.98F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.31F, -2.14F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(238, 54).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.49F, 1.37F, 1.4F)
                        .texOffs(5, 86).mirror(false).addBox(-0.14F, 1.15F, -0.45F, 0.29F, 0.98F, 0.89F),
                PartPose.offsetAndRotation(-2.14F, 1.31F, 0F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(10, 86).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.4F, 0.95F, 0.49F)
                        .texOffs(17, 86).mirror(false).addBox(-0.41F, 0.8F, -0.16F, 0.81F, 0.68F, 0.32F),
                PartPose.offsetAndRotation(1.4F, 1.31F, -2.14F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(59, 70).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.49F, 0.95F, 1.4F)
                        .texOffs(22, 86).mirror(false).addBox(-0.14F, 0.8F, -0.45F, 0.29F, 0.68F, 0.89F),
                PartPose.offsetAndRotation(-2.14F, 1.31F, 1.4F, 0F, 0F, 0.08F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(145, 25).mirror().addBox(-1.64F, 0F, -1.73F, 3.29F, 2.71F, 3.45F)
                        .texOffs(57, 34).mirror().addBox(-1.31F, 2.05F, -1.31F, 2.63F, 2.71F, 2.63F)
                        .texOffs(0, 48).mirror().addBox(-1.23F, 0.33F, 0.99F, 2.47F, 2.14F, 1.07F)
                        .texOffs(66, 70).mirror().addBox(-1.48F, -1.07F, -2.22F, 2.96F, 1.81F, 0.82F)
                        .texOffs(75, 70).mirror().addBox(-0.49F, -0.82F, -2.63F, 0.99F, 1.23F, 0.58F),
                PartPose.offsetAndRotation(0F, 4.85F, -0.16F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(11, 48).mirror().addBox(-1.73F, -0.33F, -1.81F, 3.45F, 0.62F, 3.62F),
                PartPose.offsetAndRotation(0F, 1.56F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(28, 48).mirror().addBox(-1.66F, -0.33F, -1.74F, 3.32F, 0.62F, 3.48F),
                PartPose.offsetAndRotation(0F, 2.26F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(45, 48).mirror().addBox(-1.59F, -0.33F, -1.68F, 3.19F, 0.62F, 3.35F),
                PartPose.offsetAndRotation(0F, 2.96F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(62, 48).mirror().addBox(-1.53F, -0.33F, -1.61F, 3.06F, 0.62F, 3.22F),
                PartPose.offsetAndRotation(0F, 3.66F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(70, 34).mirror().addBox(-1.66F, 0F, -2.14F, 3.31F, 1.48F, 3.57F)
                        .texOffs(79, 48).mirror().addBox(-1.92F, 0.41F, -3.16F, 0.89F, 1.07F, 2.38F)
                        .texOffs(27, 86).mirror().addBox(-1.7F, 0.86F, -3.68F, 0.43F, 0.62F, 0.66F)
                        .texOffs(88, 48).mirror().addBox(-0.94F, 0.41F, -3.37F, 0.89F, 1.07F, 2.38F)
                        .texOffs(32, 86).mirror().addBox(-0.71F, 0.86F, -3.9F, 0.43F, 0.62F, 0.66F)
                        .texOffs(97, 48).mirror().addBox(0.05F, 0.41F, -3.37F, 0.89F, 1.07F, 2.38F)
                        .texOffs(37, 86).mirror().addBox(0.28F, 0.86F, -3.9F, 0.43F, 0.62F, 0.66F)
                        .texOffs(106, 48).mirror().addBox(1.04F, 0.41F, -3.16F, 0.89F, 1.07F, 2.38F)
                        .texOffs(42, 86).mirror().addBox(1.26F, 0.86F, -3.68F, 0.43F, 0.62F, 0.66F)
                        .texOffs(0, 60).mirror().addBox(-1.81F, 0.16F, -0.99F, 3.62F, 0.58F, 2.14F),
                PartPose.offsetAndRotation(0F, 4.11F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.73F, -5.92F, -3.12F, 7.46F, 6.41F, 6.25F)
                        .texOffs(21, 15).mirror(false).addBox(3.18F, -4.6F, -2.14F, 0.97F, 3.62F, 4.27F)
                        .texOffs(34, 15).mirror().addBox(-4.14F, -4.6F, -2.14F, 0.97F, 3.62F, 4.27F),
                PartPose.offsetAndRotation(0F, -1.31F, 0.16F, 0.32F, 0F, 0F));
        p_torso.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(80, 70).mirror(false).addBox(-0.83F, -0.58F, -0.33F, 1.66F, 1.15F, 0.66F),
                PartPose.offsetAndRotation(0.9F, -4.44F, -3.29F, 0F, 0F, 0.08F));
        p_torso.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(87, 70).mirror().addBox(-0.83F, -0.58F, -0.33F, 1.66F, 1.15F, 0.66F),
                PartPose.offsetAndRotation(-0.9F, -4.44F, -3.29F, 0F, 0F, -0.08F));
        p_torso.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(94, 70).mirror(false).addBox(-0.83F, -0.58F, -0.33F, 1.66F, 1.15F, 0.66F),
                PartPose.offsetAndRotation(0.9F, -3.04F, -3.29F, 0F, 0F, 0.08F));
        p_torso.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(101, 70).mirror().addBox(-0.83F, -0.58F, -0.33F, 1.66F, 1.15F, 0.66F),
                PartPose.offsetAndRotation(-0.9F, -3.04F, -3.29F, 0F, 0F, -0.08F));
        p_torso.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(108, 70).mirror(false).addBox(-0.83F, -0.58F, -0.33F, 1.66F, 1.15F, 0.66F),
                PartPose.offsetAndRotation(0.9F, -1.64F, -3.29F, 0F, 0F, 0.08F));
        p_torso.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(115, 70).mirror().addBox(-0.83F, -0.58F, -0.33F, 1.66F, 1.15F, 0.66F),
                PartPose.offsetAndRotation(-0.9F, -1.64F, -3.29F, 0F, 0F, -0.08F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(31, 0).mirror(false).addBox(-5.25F, -7.56F, -3.45F, 10.49F, 4.93F, 7.07F)
                        .texOffs(99, 0).mirror(false).addBox(-4.42F, -2.96F, -3.29F, 8.84F, 3.45F, 6.57F)
                        .texOffs(15, 60).mirror(false).addBox(3.87F, -3.12F, -2.96F, 1.1F, 0.74F, 2.63F)
                        .texOffs(26, 60).mirror(false).addBox(3.87F, -2.05F, -2.63F, 1.1F, 0.74F, 2.63F)
                        .texOffs(37, 60).mirror(false).addBox(3.87F, -0.99F, -2.3F, 1.1F, 0.74F, 2.63F)
                        .texOffs(48, 60).mirror().addBox(-4.97F, -3.12F, -2.96F, 1.1F, 0.74F, 2.63F)
                        .texOffs(59, 60).mirror().addBox(-4.97F, -2.05F, -2.63F, 1.1F, 0.74F, 2.63F)
                        .texOffs(70, 60).mirror().addBox(-4.97F, -0.99F, -2.3F, 1.1F, 0.74F, 2.63F)
                        .texOffs(199, 15).mirror(false).addBox(-2.35F, -9.53F, -1.81F, 4.69F, 2.3F, 4.93F)
                        .texOffs(122, 70).mirror(false).addBox(2.34F, -7.88F, -4.73F, 2.65F, 1.81F, 0.41F)
                        .texOffs(131, 70).mirror(false).addBox(0.51F, -6.3F, -4.73F, 2.65F, 1.81F, 0.41F)
                        .texOffs(140, 70).mirror(false).addBox(-1.32F, -4.73F, -4.73F, 2.65F, 1.81F, 0.41F)
                        .texOffs(149, 70).mirror(false).addBox(-3.16F, -3.15F, -4.73F, 2.65F, 1.81F, 0.41F)
                        .texOffs(158, 70).mirror(false).addBox(-4.99F, -1.57F, -4.73F, 2.65F, 1.81F, 0.41F)
                        .texOffs(167, 70).mirror(false).addBox(-4.99F, -7.88F, 4.31F, 2.65F, 1.81F, 0.41F)
                        .texOffs(176, 70).mirror(false).addBox(-3.16F, -6.3F, 4.31F, 2.65F, 1.81F, 0.41F)
                        .texOffs(185, 70).mirror(false).addBox(-1.32F, -4.73F, 4.31F, 2.65F, 1.81F, 0.41F)
                        .texOffs(194, 70).mirror(false).addBox(0.51F, -3.15F, 4.31F, 2.65F, 1.81F, 0.41F)
                        .texOffs(203, 70).mirror(false).addBox(2.34F, -1.57F, 4.31F, 2.65F, 1.81F, 0.41F)
                        .texOffs(212, 70).mirror(false).addBox(-0.58F, -4.36F, -4.89F, 1.15F, 1.15F, 0.33F),
                PartPose.offsetAndRotation(0F, -5.42F, 0F, 0.1F, 0F, 0F));
        p_chest.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(87, 34).mirror(false).addBox(0F, 0F, -0.82F, 4.28F, 3.29F, 1.15F)
                        .texOffs(47, 86).mirror(false).addBox(2.49F, 2.3F, -0.95F, 0.66F, 0.58F, 0.33F)
                        .texOffs(52, 86).mirror(false).addBox(0.25F, 3.21F, -0.66F, 3.87F, 0.33F, 0.66F),
                PartPose.offsetAndRotation(0.16F, -7.07F, -3.45F, 0.05F, -0.1F, 0F));
        p_chest.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(102, 34).mirror(false).addBox(0F, 0F, -0.33F, 4.28F, 4.44F, 0.99F),
                PartPose.offsetAndRotation(0.33F, -7.23F, 3.45F, 0F, 0.12F, 0F));
        p_chest.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(162, 25).mirror(false).addBox(0F, -1.15F, -2.47F, 3.87F, 1.97F, 4.93F),
                PartPose.offsetAndRotation(1.31F, -7.73F, 0.33F, 0F, 0F, 0.32F));
        p_chest.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(115, 34).mirror().addBox(-4.28F, 0F, -0.82F, 4.28F, 3.29F, 1.15F)
                        .texOffs(63, 86).mirror().addBox(-3.14F, 2.3F, -0.95F, 0.66F, 0.58F, 0.33F)
                        .texOffs(68, 86).mirror().addBox(-4.11F, 3.21F, -0.66F, 3.87F, 0.33F, 0.66F),
                PartPose.offsetAndRotation(-0.16F, -7.07F, -3.45F, 0.05F, 0.1F, 0F));
        p_chest.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(130, 34).mirror().addBox(-4.28F, 0F, -0.33F, 4.28F, 4.44F, 0.99F),
                PartPose.offsetAndRotation(-0.33F, -7.23F, 3.45F, 0F, -0.12F, 0F));
        p_chest.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(181, 25).mirror().addBox(-3.87F, -1.15F, -2.47F, 3.87F, 1.97F, 4.93F),
                PartPose.offsetAndRotation(-1.31F, -7.73F, 0.33F, 0F, 0F, -0.32F));
        p_chest.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(219, 70).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.15F, 1.15F, 0.82F),
                PartPose.offsetAndRotation(0F, -8.38F, 3.86F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(226, 70).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.15F, 1.15F, 0.82F),
                PartPose.offsetAndRotation(0F, -6.57F, 4.19F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(233, 70).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.15F, 1.15F, 0.82F),
                PartPose.offsetAndRotation(0F, -4.77F, 4.19F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(240, 70).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.15F, 1.15F, 0.82F),
                PartPose.offsetAndRotation(0F, -2.96F, 3.86F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(247, 70).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.15F, 1.15F, 0.82F),
                PartPose.offsetAndRotation(0F, -1.15F, 3.86F, -0.3F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(220, 15).mirror(false).addBox(-2.63F, -2.14F, -2.63F, 5.26F, 2.79F, 4.44F),
                PartPose.offsetAndRotation(0F, -8.05F, -2.47F, -0.16F, 0F, 0F));
        p_neck.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(81, 60).mirror(false).addBox(-0.49F, 0F, -0.41F, 0.99F, 2.79F, 0.99F),
                PartPose.offsetAndRotation(1.81F, -1.97F, -2.47F, 0F, 0F, -0.25F));
        p_neck.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(86, 60).mirror().addBox(-0.49F, 0F, -0.41F, 0.99F, 2.79F, 0.99F),
                PartPose.offsetAndRotation(-1.81F, -1.97F, -2.47F, 0F, 0F, 0.25F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(70, 0).mirror(false).addBox(-3.12F, -5.75F, -3.29F, 6.25F, 4.44F, 6.08F)
                        .texOffs(143, 34).mirror(false).addBox(-2.55F, -6.33F, -2.63F, 5.1F, 0.82F, 4.77F)
                        .texOffs(166, 34).mirror(false).addBox(-2.63F, -2.14F, -3.78F, 5.26F, 1.56F, 3.62F)
                        .texOffs(91, 60).mirror(false).addBox(-2.3F, -0.9F, -3.62F, 4.6F, 0.49F, 2.79F)
                        .texOffs(187, 34).mirror(false).addBox(2.79F, -2.63F, -2.47F, 0.74F, 2.79F, 2.79F)
                        .texOffs(196, 34).mirror().addBox(-3.53F, -2.63F, -2.47F, 0.74F, 2.79F, 2.79F)
                        .texOffs(79, 86).mirror(false).addBox(0.82F, -2.79F, -4.07F, 1.48F, 0.41F, 0.41F)
                        .texOffs(86, 86).mirror().addBox(-2.3F, -2.79F, -4.07F, 1.48F, 0.41F, 0.41F),
                PartPose.offsetAndRotation(0F, -1.81F, -1.31F, -0.26F, 0F, 0F));
        PartDefinition p_d67 = p_head.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(0, 74).mirror(false).addBox(-0.99F, -0.66F, -0.25F, 1.97F, 1.4F, 0.82F)
                        .texOffs(93, 86).mirror(false).addBox(-0.66F, -0.37F, -0.53F, 1.31F, 0.74F, 0.49F)
                        .texOffs(100, 86).mirror(false).addBox(-0.16F, -0.37F, -0.62F, 0.32F, 0.74F, 0.25F),
                PartPose.offsetAndRotation(1.56F, -3.53F, -3.37F, 0F, -0.16F, -0.26F));
        p_d67.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(105, 86).mirror(false).addBox(-0.77F, 0F, -0.53F, 1.55F, 0.97F, 0.89F),
                PartPose.offsetAndRotation(0F, -0.48F, -0.29F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(7, 74).mirror(false).addBox(-1.23F, -0.62F, -0.78F, 2.47F, 0.82F, 1.56F)
                        .texOffs(18, 74).mirror(false).addBox(-0.74F, -1.03F, -0.33F, 1.64F, 0.58F, 1.23F),
                PartPose.offsetAndRotation(1.56F, -4.13F, -3.45F, 0.12F, -0.16F, -0.36F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(108, 60).mirror(false).addBox(-1.07F, -0.49F, -0.41F, 1.97F, 1.07F, 1.31F),
                PartPose.offsetAndRotation(2.22F, -2.38F, -3.45F, 0.1F, -0.4F, 0.2F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(27, 74).mirror(false).addBox(-0.16F, 0F, -0.16F, 0.33F, 1.15F, 0.33F),
                PartPose.offsetAndRotation(0.9F, -1.97F, -3.86F, 0F, 0F, -0.25F));
        p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(112, 86).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.45F, 0.39F, 0.45F)
                        .texOffs(117, 86).mirror(false).addBox(-0.14F, 0.33F, -0.14F, 0.27F, 0.33F, 0.27F),
                PartPose.offsetAndRotation(0.41F, -0.74F, -3.62F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(122, 86).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.45F, 0.32F, 0.45F)
                        .texOffs(127, 86).mirror(false).addBox(-0.14F, 0.27F, -0.14F, 0.27F, 0.27F, 0.27F),
                PartPose.offsetAndRotation(1.07F, -0.74F, -3.62F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(132, 86).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.45F, 0.25F, 0.45F)
                        .texOffs(137, 86).mirror(false).addBox(-0.14F, 0.21F, -0.14F, 0.27F, 0.21F, 0.27F),
                PartPose.offsetAndRotation(1.73F, -0.74F, -3.62F, 0F, 0F, 0F));
        PartDefinition p_d74 = p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(32, 74).mirror().addBox(-0.99F, -0.66F, -0.25F, 1.97F, 1.4F, 0.82F)
                        .texOffs(142, 86).mirror().addBox(-0.66F, -0.37F, -0.53F, 1.31F, 0.74F, 0.49F)
                        .texOffs(149, 86).mirror().addBox(-0.16F, -0.37F, -0.62F, 0.32F, 0.74F, 0.25F),
                PartPose.offsetAndRotation(-1.56F, -3.53F, -3.37F, 0F, 0.16F, 0.26F));
        p_d74.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(154, 86).mirror(false).addBox(-0.77F, 0F, -0.53F, 1.55F, 0.97F, 0.89F),
                PartPose.offsetAndRotation(0F, -0.48F, -0.29F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(39, 74).mirror().addBox(-1.23F, -0.62F, -0.78F, 2.47F, 0.82F, 1.56F)
                        .texOffs(50, 74).mirror().addBox(-0.74F, -1.03F, -0.33F, 1.64F, 0.58F, 1.23F),
                PartPose.offsetAndRotation(-1.56F, -4.13F, -3.45F, 0.12F, 0.16F, 0.36F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(117, 60).mirror().addBox(-0.9F, -0.49F, -0.41F, 1.97F, 1.07F, 1.31F),
                PartPose.offsetAndRotation(-2.22F, -2.38F, -3.45F, 0.1F, 0.4F, -0.2F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(59, 74).mirror(false).addBox(-0.16F, 0F, -0.16F, 0.33F, 1.15F, 0.33F),
                PartPose.offsetAndRotation(-0.9F, -1.97F, -3.86F, 0F, 0F, 0.25F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(161, 86).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.45F, 0.39F, 0.45F)
                        .texOffs(166, 86).mirror(false).addBox(-0.14F, 0.33F, -0.14F, 0.27F, 0.33F, 0.27F),
                PartPose.offsetAndRotation(-0.41F, -0.74F, -3.62F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(171, 86).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.45F, 0.32F, 0.45F)
                        .texOffs(176, 86).mirror(false).addBox(-0.14F, 0.27F, -0.14F, 0.27F, 0.27F, 0.27F),
                PartPose.offsetAndRotation(-1.07F, -0.74F, -3.62F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(181, 86).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.45F, 0.25F, 0.45F)
                        .texOffs(186, 86).mirror(false).addBox(-0.14F, 0.21F, -0.14F, 0.27F, 0.21F, 0.27F),
                PartPose.offsetAndRotation(-1.73F, -0.74F, -3.62F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(64, 74).mirror(false).addBox(-0.66F, 0F, -0.74F, 1.31F, 1.48F, 0.99F)
                        .texOffs(71, 74).mirror(false).addBox(-1.23F, 0.82F, -0.99F, 2.47F, 0.99F, 1.31F)
                        .texOffs(191, 86).mirror(false).addBox(-0.82F, 0.16F, -0.86F, 1.64F, 0.33F, 0.49F)
                        .texOffs(198, 86).mirror(false).addBox(0.29F, 1.23F, -1.11F, 0.58F, 0.41F, 0.33F)
                        .texOffs(203, 86).mirror().addBox(-0.86F, 1.23F, -1.11F, 0.58F, 0.41F, 0.33F),
                PartPose.offsetAndRotation(0F, -3.62F, -3.37F, -0.14F, 0F, 0F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(208, 86).mirror(false).addBox(-0.49F, 0.41F, 0.99F, 0.99F, 0.9F, 0.41F)
                        .texOffs(213, 86).mirror(false).addBox(-0.49F, 0.49F, 1.73F, 0.99F, 0.66F, 0.33F),
                PartPose.offsetAndRotation(3.12F, -3.78F, -0.33F, 0.15F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(126, 60).mirror(false).addBox(-0.29F, -0.49F, 0F, 0.58F, 0.99F, 2.68F)
                        .texOffs(82, 74).mirror(false).addBox(0.25F, -0.25F, 0.33F, 0.16F, 0.49F, 1.56F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, -0.25F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(135, 60).mirror(false).addBox(-0.29F, -0.49F, 0F, 0.58F, 0.99F, 2.83F)
                        .texOffs(89, 74).mirror(false).addBox(0.25F, -0.25F, 0.33F, 0.16F, 0.49F, 1.64F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(144, 60).mirror(false).addBox(-0.29F, -0.49F, 0F, 0.58F, 0.99F, 2.09F)
                        .texOffs(96, 74).mirror(false).addBox(0.25F, -0.25F, 0.33F, 0.16F, 0.49F, 1.23F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(218, 86).mirror().addBox(-0.49F, 0.41F, 0.99F, 0.99F, 0.9F, 0.41F)
                        .texOffs(223, 86).mirror().addBox(-0.49F, 0.49F, 1.73F, 0.99F, 0.66F, 0.33F),
                PartPose.offsetAndRotation(-3.12F, -3.78F, -0.33F, 0.15F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(153, 60).mirror().addBox(-0.29F, -0.49F, 0F, 0.58F, 0.99F, 2.68F)
                        .texOffs(103, 74).mirror().addBox(-0.41F, -0.25F, 0.33F, 0.16F, 0.49F, 1.56F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, -0.25F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(162, 60).mirror().addBox(-0.29F, -0.49F, 0F, 0.58F, 0.99F, 2.83F)
                        .texOffs(110, 74).mirror().addBox(-0.41F, -0.25F, 0.33F, 0.16F, 0.49F, 1.64F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(171, 60).mirror().addBox(-0.29F, -0.49F, 0F, 0.58F, 0.99F, 2.09F)
                        .texOffs(117, 74).mirror().addBox(-0.41F, -0.25F, 0.33F, 0.16F, 0.49F, 1.23F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(205, 34).mirror(false).addBox(-3.04F, 0.25F, -2.14F, 6.08F, 1.97F, 3.12F)
                        .texOffs(180, 60).mirror(false).addBox(-2.55F, 0.33F, -3.62F, 5.1F, 1.81F, 1.81F)
                        .texOffs(124, 74).mirror(false).addBox(-1.4F, 1.15F, -4.11F, 2.79F, 1.15F, 0.99F)
                        .texOffs(228, 86).mirror(false).addBox(-2.38F, 0F, -3.78F, 4.77F, 0.49F, 0.74F)
                        .texOffs(197, 60).mirror(false).addBox(-1.97F, -0.08F, -3.12F, 3.94F, 0.41F, 2.79F)
                        .texOffs(133, 74).mirror(false).addBox(1.4F, -0.49F, -3.94F, 1.23F, 0.37F, 1.23F)
                        .texOffs(142, 74).mirror(false).addBox(-2.63F, -0.49F, -3.94F, 1.23F, 0.37F, 1.23F),
                PartPose.offsetAndRotation(0F, -0.99F, -0.99F, 0F, 0F, 0F));
        PartDefinition p_d88 = p_jaw.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(212, 60).mirror(false).addBox(-0.53F, -0.99F, -0.53F, 1.07F, 1.23F, 1.07F),
                PartPose.offsetAndRotation(1.89F, 0.25F, -3.29F, 0.12F, 0F, 0.14F));
        PartDefinition p_d89 = p_d88.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(151, 74).mirror(false).addBox(-0.41F, -0.92F, -0.41F, 0.82F, 1.17F, 0.82F),
                PartPose.offsetAndRotation(0F, -0.86F, 0F, 0.18F, 0F, 0.12F));
        p_d89.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(241, 86).mirror(false).addBox(-0.23F, -0.72F, -0.23F, 0.45F, 0.97F, 0.45F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.18F, 0F, 0.1F));
        p_jaw.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(246, 86).mirror(false).addBox(-0.25F, -0.39F, -0.25F, 0.49F, 0.39F, 0.49F)
                        .texOffs(251, 86).mirror(false).addBox(-0.15F, -0.66F, -0.15F, 0.3F, 0.33F, 0.3F),
                PartPose.offsetAndRotation(0.37F, 0.08F, -3.53F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(0, 89).mirror(false).addBox(-0.25F, -0.3F, -0.25F, 0.49F, 0.3F, 0.49F)
                        .texOffs(5, 89).mirror(false).addBox(-0.15F, -0.49F, -0.15F, 0.3F, 0.25F, 0.3F),
                PartPose.offsetAndRotation(1.03F, 0.08F, -3.53F, 0F, 0F, 0F));
        PartDefinition p_d93 = p_jaw.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(221, 60).mirror().addBox(-0.53F, -0.99F, -0.53F, 1.07F, 1.23F, 1.07F),
                PartPose.offsetAndRotation(-1.89F, 0.25F, -3.29F, 0.12F, 0F, -0.14F));
        PartDefinition p_d94 = p_d93.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(156, 74).mirror().addBox(-0.41F, -0.92F, -0.41F, 0.82F, 1.17F, 0.82F),
                PartPose.offsetAndRotation(0F, -0.86F, 0F, 0.18F, 0F, -0.12F));
        p_d94.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(10, 89).mirror().addBox(-0.23F, -0.72F, -0.23F, 0.45F, 0.97F, 0.45F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.18F, 0F, -0.1F));
        p_jaw.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(15, 89).mirror(false).addBox(-0.25F, -0.39F, -0.25F, 0.49F, 0.39F, 0.49F)
                        .texOffs(20, 89).mirror(false).addBox(-0.15F, -0.66F, -0.15F, 0.3F, 0.33F, 0.3F),
                PartPose.offsetAndRotation(-0.37F, 0.08F, -3.53F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(25, 89).mirror(false).addBox(-0.25F, -0.3F, -0.25F, 0.49F, 0.3F, 0.49F)
                        .texOffs(30, 89).mirror(false).addBox(-0.15F, -0.49F, -0.15F, 0.3F, 0.25F, 0.3F),
                PartPose.offsetAndRotation(-1.03F, 0.08F, -3.53F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(161, 74).mirror(false).addBox(-0.49F, -1.79F, -0.37F, 0.99F, 1.79F, 0.74F)
                        .texOffs(166, 74).mirror(false).addBox(-0.29F, -2.79F, -0.24F, 0.57F, 1.29F, 0.47F),
                PartPose.offsetAndRotation(-0.45F, -6F, -2.63F, -0.35F, 0F, -0.125F));
        p_head.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(171, 74).mirror(false).addBox(-0.49F, -1.79F, -0.37F, 0.99F, 1.79F, 0.74F)
                        .texOffs(176, 74).mirror(false).addBox(-0.29F, -2.79F, -0.24F, 0.57F, 1.29F, 0.47F),
                PartPose.offsetAndRotation(0.45F, -6F, -2.63F, -0.35F, 0F, 0.125F));
        p_head.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(181, 74).mirror(false).addBox(-0.49F, -1.96F, -0.37F, 0.99F, 1.96F, 0.74F)
                        .texOffs(186, 74).mirror(false).addBox(-0.29F, -3.07F, -0.24F, 0.57F, 1.41F, 0.47F),
                PartPose.offsetAndRotation(-0.45F, -5.96F, -1.77F, -0.45F, 0F, -0.125F));
        p_head.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(191, 74).mirror(false).addBox(-0.49F, -1.96F, -0.37F, 0.99F, 1.96F, 0.74F)
                        .texOffs(196, 74).mirror(false).addBox(-0.29F, -3.07F, -0.24F, 0.57F, 1.41F, 0.47F),
                PartPose.offsetAndRotation(0.45F, -5.96F, -1.77F, -0.45F, 0F, 0.125F));
        p_head.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(230, 60).mirror(false).addBox(-0.49F, -2.14F, -0.37F, 0.99F, 2.14F, 0.74F)
                        .texOffs(201, 74).mirror(false).addBox(-0.29F, -3.34F, -0.24F, 0.57F, 1.54F, 0.47F),
                PartPose.offsetAndRotation(-0.45F, -5.92F, -0.9F, -0.55F, 0F, -0.125F));
        p_head.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(235, 60).mirror(false).addBox(-0.49F, -2.14F, -0.37F, 0.99F, 2.14F, 0.74F)
                        .texOffs(206, 74).mirror(false).addBox(-0.29F, -3.34F, -0.24F, 0.57F, 1.54F, 0.47F),
                PartPose.offsetAndRotation(0.45F, -5.92F, -0.9F, -0.55F, 0F, 0.125F));
        p_head.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(240, 60).mirror(false).addBox(-0.49F, -2.1F, -0.37F, 0.99F, 2.1F, 0.74F)
                        .texOffs(211, 74).mirror(false).addBox(-0.29F, -3.29F, -0.24F, 0.57F, 1.51F, 0.47F),
                PartPose.offsetAndRotation(-0.45F, -5.88F, -0.04F, -0.65F, 0F, -0.125F));
        p_head.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(245, 60).mirror(false).addBox(-0.49F, -2.1F, -0.37F, 0.99F, 2.1F, 0.74F)
                        .texOffs(216, 74).mirror(false).addBox(-0.29F, -3.29F, -0.24F, 0.57F, 1.51F, 0.47F),
                PartPose.offsetAndRotation(0.45F, -5.88F, -0.04F, -0.65F, 0F, 0.125F));
        p_head.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(221, 74).mirror(false).addBox(-0.49F, -1.93F, -0.37F, 0.99F, 1.93F, 0.74F)
                        .texOffs(226, 74).mirror(false).addBox(-0.29F, -3.01F, -0.24F, 0.57F, 1.39F, 0.47F),
                PartPose.offsetAndRotation(-0.45F, -5.83F, 0.82F, -0.75F, 0F, -0.125F));
        p_head.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(231, 74).mirror(false).addBox(-0.49F, -1.93F, -0.37F, 0.99F, 1.93F, 0.74F)
                        .texOffs(236, 74).mirror(false).addBox(-0.29F, -3.01F, -0.24F, 0.57F, 1.39F, 0.47F),
                PartPose.offsetAndRotation(0.45F, -5.83F, 0.82F, -0.75F, 0F, 0.125F));
        p_head.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(241, 74).mirror(false).addBox(-0.49F, -1.75F, -0.37F, 0.99F, 1.75F, 0.74F)
                        .texOffs(246, 74).mirror(false).addBox(-0.29F, -2.74F, -0.24F, 0.57F, 1.26F, 0.47F),
                PartPose.offsetAndRotation(-0.45F, -5.79F, 1.68F, -0.85F, 0F, -0.125F));
        p_head.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(251, 74).mirror(false).addBox(-0.49F, -1.75F, -0.37F, 0.99F, 1.75F, 0.74F)
                        .texOffs(0, 78).mirror(false).addBox(-0.29F, -2.74F, -0.24F, 0.57F, 1.26F, 0.47F),
                PartPose.offsetAndRotation(0.45F, -5.79F, 1.68F, -0.85F, 0F, 0.125F));
        p_head.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(5, 78).mirror(false).addBox(-0.49F, -1.58F, -0.37F, 0.99F, 1.58F, 0.74F)
                        .texOffs(10, 78).mirror(false).addBox(-0.29F, -2.47F, -0.24F, 0.57F, 1.13F, 0.47F),
                PartPose.offsetAndRotation(-0.45F, -5.75F, 2.55F, -0.95F, 0F, -0.125F));
        p_head.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(15, 78).mirror(false).addBox(-0.49F, -1.58F, -0.37F, 0.99F, 1.58F, 0.74F)
                        .texOffs(20, 78).mirror(false).addBox(-0.29F, -2.47F, -0.24F, 0.57F, 1.13F, 0.47F),
                PartPose.offsetAndRotation(0.45F, -5.75F, 2.55F, -0.95F, 0F, 0.125F));
        PartDefinition p_topknot = p_head.addOrReplaceChild("topknot", CubeListBuilder.create()
                        .texOffs(228, 34).mirror(false).addBox(-0.53F, 0F, -0.53F, 1.07F, 3.04F, 1.07F)
                        .texOffs(25, 78).mirror(false).addBox(-0.99F, 0.16F, -0.99F, 1.97F, 0.49F, 1.97F)
                        .texOffs(34, 78).mirror(false).addBox(-0.9F, 0.99F, -0.9F, 1.81F, 0.41F, 1.81F),
                PartPose.offsetAndRotation(0F, -5.92F, 2.47F, 0.9F, 0F, 0F));
        p_topknot.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(250, 60).mirror(false).addBox(-0.44F, 0F, -0.3F, 0.89F, 2.42F, 0.59F)
                        .texOffs(43, 78).mirror(false).addBox(-0.26F, 2.04F, -0.19F, 0.51F, 1.74F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.25F, 0.44F, 0.12F, 0F, 0F));
        p_topknot.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(0, 65).mirror(false).addBox(-0.44F, 0F, -0.3F, 0.89F, 2.42F, 0.59F)
                        .texOffs(48, 78).mirror(false).addBox(-0.26F, 2.04F, -0.19F, 0.51F, 1.74F, 0.38F),
                PartPose.offsetAndRotation(0.44F, 0.25F, 0F, 0F, 0F, -0.12F));
        p_topknot.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(5, 65).mirror(false).addBox(-0.44F, 0F, -0.3F, 0.89F, 2.42F, 0.59F)
                        .texOffs(53, 78).mirror(false).addBox(-0.26F, 2.04F, -0.19F, 0.51F, 1.74F, 0.38F),
                PartPose.offsetAndRotation(0F, 0.25F, -0.44F, -0.12F, 0F, 0F));
        p_topknot.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(10, 65).mirror(false).addBox(-0.44F, 0F, -0.3F, 0.89F, 2.42F, 0.59F)
                        .texOffs(58, 78).mirror(false).addBox(-0.26F, 2.04F, -0.19F, 0.51F, 1.74F, 0.38F),
                PartPose.offsetAndRotation(-0.44F, 0.25F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_topknot_2 = p_topknot.addOrReplaceChild("topknot_2", CubeListBuilder.create()
                        .texOffs(115, 48).mirror(false).addBox(-0.43F, 0F, -0.43F, 0.86F, 3.04F, 0.86F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.25F, 0F, 0F));
        p_topknot_2.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(15, 65).mirror(false).addBox(-0.36F, 0F, -0.24F, 0.71F, 2.42F, 0.48F)
                        .texOffs(63, 78).mirror(false).addBox(-0.21F, 2.04F, -0.15F, 0.41F, 1.74F, 0.31F),
                PartPose.offsetAndRotation(0.23F, 0.25F, 0.27F, 0.092F, 0F, -0.077F));
        p_topknot_2.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(20, 65).mirror(false).addBox(-0.36F, 0F, -0.24F, 0.71F, 2.42F, 0.48F)
                        .texOffs(68, 78).mirror(false).addBox(-0.21F, 2.04F, -0.15F, 0.41F, 1.74F, 0.31F),
                PartPose.offsetAndRotation(0.27F, 0.25F, -0.23F, -0.077F, 0F, -0.092F));
        p_topknot_2.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(25, 65).mirror(false).addBox(-0.36F, 0F, -0.24F, 0.71F, 2.42F, 0.48F)
                        .texOffs(73, 78).mirror(false).addBox(-0.21F, 2.04F, -0.15F, 0.41F, 1.74F, 0.31F),
                PartPose.offsetAndRotation(-0.23F, 0.25F, -0.27F, -0.092F, 0F, 0.077F));
        p_topknot_2.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(30, 65).mirror(false).addBox(-0.36F, 0F, -0.24F, 0.71F, 2.42F, 0.48F)
                        .texOffs(78, 78).mirror(false).addBox(-0.21F, 2.04F, -0.15F, 0.41F, 1.74F, 0.31F),
                PartPose.offsetAndRotation(-0.27F, 0.25F, 0.23F, 0.077F, 0F, 0.092F));
        PartDefinition p_topknot_3 = p_topknot_2.addOrReplaceChild("topknot_3", CubeListBuilder.create()
                        .texOffs(120, 48).mirror(false).addBox(-0.33F, 0F, -0.33F, 0.65F, 3.04F, 0.65F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.25F, 0F, 0F));
        p_topknot_3.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(35, 65).mirror(false).addBox(-0.27F, 0F, -0.18F, 0.54F, 2.42F, 0.36F)
                        .texOffs(83, 78).mirror(false).addBox(-0.16F, 2.04F, -0.12F, 0.31F, 1.74F, 0.23F),
                PartPose.offsetAndRotation(0.27F, 0.25F, 0.05F, 0.02F, 0F, -0.118F));
        p_topknot_3.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(40, 65).mirror(false).addBox(-0.27F, 0F, -0.18F, 0.54F, 2.42F, 0.36F)
                        .texOffs(88, 78).mirror(false).addBox(-0.16F, 2.04F, -0.12F, 0.31F, 1.74F, 0.23F),
                PartPose.offsetAndRotation(0.05F, 0.25F, -0.27F, -0.118F, 0F, -0.02F));
        p_topknot_3.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(45, 65).mirror(false).addBox(-0.27F, 0F, -0.18F, 0.54F, 2.42F, 0.36F)
                        .texOffs(93, 78).mirror(false).addBox(-0.16F, 2.04F, -0.12F, 0.31F, 1.74F, 0.23F),
                PartPose.offsetAndRotation(-0.27F, 0.25F, -0.05F, -0.02F, 0F, 0.118F));
        p_topknot_3.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(50, 65).mirror(false).addBox(-0.27F, 0F, -0.18F, 0.54F, 2.42F, 0.36F)
                        .texOffs(98, 78).mirror(false).addBox(-0.16F, 2.04F, -0.12F, 0.31F, 1.74F, 0.23F),
                PartPose.offsetAndRotation(-0.05F, 0.25F, 0.27F, 0.118F, 0F, 0.02F));
        p_head.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(103, 78).mirror(false).addBox(-0.29F, 0F, -0.16F, 0.58F, 1.97F, 0.41F),
                PartPose.offsetAndRotation(1.97F, -2.79F, -3.94F, 0F, 0F, 0.1F));
        p_head.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(108, 78).mirror(false).addBox(-0.29F, 0F, -0.16F, 0.58F, 1.97F, 0.41F),
                PartPose.offsetAndRotation(-1.97F, -2.79F, -3.94F, 0F, 0F, -0.1F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(159, 0).mirror(false).addBox(-2.12F, -1.97F, -2.19F, 4.24F, 4.11F, 4.38F)
                        .texOffs(47, 15).mirror(false).addBox(-1.98F, 1.64F, -2.05F, 3.96F, 3.12F, 4.1F)
                        .texOffs(0, 25).mirror(false).addBox(-1.63F, 4.11F, -1.7F, 3.25F, 3.12F, 3.39F)
                        .texOffs(55, 65).mirror(false).addBox(-1.41F, 1.64F, -2.4F, 2.83F, 2.96F, 0.99F),
                PartPose.offsetAndRotation(6.15F, -6.57F, 0F, -0.38F, 0F, -0.16F));
        p_left_arm.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(0, 41).mirror(false).addBox(-2.08F, -0.25F, -2.26F, 4.17F, 0.41F, 4.38F),
                PartPose.offsetAndRotation(0F, 2.47F, 0F, 0.05F, 0F, 0.08F));
        p_left_arm.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(21, 41).mirror(false).addBox(-2.08F, -0.25F, -2.26F, 4.17F, 0.41F, 4.38F),
                PartPose.offsetAndRotation(0F, 3.29F, 0F, 0.05F, 0F, 0.08F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(64, 65).mirror(false).addBox(-1.31F, -0.66F, 0.99F, 2.63F, 1.48F, 1.48F)
                        .texOffs(17, 25).mirror(false).addBox(-1.84F, 0F, -1.91F, 3.68F, 3.7F, 3.82F)
                        .texOffs(200, 25).mirror(false).addBox(-1.34F, 3.04F, -1.41F, 2.69F, 3.7F, 2.83F),
                PartPose.offsetAndRotation(0F, 7.07F, 0.16F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(125, 48).mirror(false).addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 3.12F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(142, 48).mirror(false).addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 3.94F, 0F, -0.1F, 0F, -0.1F));
        p_left_forearm.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(159, 48).mirror(false).addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 4.77F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(176, 48).mirror(false).addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 5.59F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(34, 25).mirror(false).addBox(-1.7F, -0.16F, -1.51F, 3.4F, 3.12F, 3.21F)
                        .texOffs(113, 78).mirror(false).addBox(-1.89F, -0.04F, -2.34F, 3.78F, 0.62F, 1.29F)
                        .texOffs(126, 78).mirror(false).addBox(-1.89F, 0.69F, -2.34F, 3.78F, 0.62F, 1.29F)
                        .texOffs(139, 78).mirror(false).addBox(-1.89F, 1.43F, -2.34F, 3.78F, 0.62F, 1.29F)
                        .texOffs(152, 78).mirror(false).addBox(-1.89F, 2.16F, -2.34F, 3.78F, 0.62F, 1.29F),
                PartPose.offsetAndRotation(0F, 6.41F, 0F, 0F, 0F, 0F));
        p_left_hand.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(75, 65).mirror(false).addBox(-0.49F, 0F, -1.59F, 0.98F, 0.94F, 2.34F),
                PartPose.offsetAndRotation(-1.59F, 0.46F, -1.13F, 0.5F, 0F, 0F));
        PartDefinition p_offhand = p_left_hand.addOrReplaceChild("offhand", CubeListBuilder.create()
                        .texOffs(193, 48).mirror(false).addBox(-0.49F, -0.49F, -1.48F, 0.99F, 0.99F, 3.29F)
                        .texOffs(165, 78).mirror(false).addBox(-0.62F, -0.62F, -0.99F, 1.23F, 1.23F, 0.49F)
                        .texOffs(172, 78).mirror(false).addBox(-0.62F, -0.62F, 0F, 1.23F, 1.23F, 0.49F)
                        .texOffs(179, 78).mirror(false).addBox(-0.62F, -0.62F, 0.99F, 1.23F, 1.23F, 0.49F)
                        .texOffs(186, 78).mirror(false).addBox(-0.74F, -0.74F, 1.64F, 1.48F, 1.48F, 0.74F)
                        .texOffs(84, 65).mirror(false).addBox(-0.58F, -1.31F, -1.97F, 1.15F, 2.63F, 0.58F)
                        .texOffs(42, 41).mirror(false).addBox(-0.29F, -0.74F, -5.75F, 0.58F, 1.81F, 3.94F)
                        .texOffs(51, 25).mirror(false).addBox(-0.25F, -0.74F, -9.86F, 0.49F, 2.14F, 4.44F)
                        .texOffs(66, 15).mirror(false).addBox(-0.35F, -0.9F, -9.53F, 0.69F, 0.49F, 7.4F),
                PartPose.offsetAndRotation(0F, 1.64F, 0F, 0.45F, 0F, 0F));
        p_offhand.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(35, 89).mirror(false).addBox(-0.21F, -0.61F, -0.21F, 0.41F, 0.65F, 0.41F)
                        .texOffs(40, 89).mirror(false).addBox(-0.15F, -0.85F, -0.15F, 0.3F, 0.3F, 0.3F)
                        .texOffs(45, 89).mirror(false).addBox(-0.07F, -0.99F, -0.07F, 0.15F, 0.2F, 0.15F),
                PartPose.offsetAndRotation(0F, 1.15F, -4.11F, 3F, 0F, 0F));
        p_offhand.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(50, 89).mirror(false).addBox(-0.21F, -0.61F, -0.21F, 0.41F, 0.65F, 0.41F)
                        .texOffs(55, 89).mirror(false).addBox(-0.15F, -0.85F, -0.15F, 0.3F, 0.3F, 0.3F)
                        .texOffs(60, 89).mirror(false).addBox(-0.07F, -0.99F, -0.07F, 0.15F, 0.2F, 0.15F),
                PartPose.offsetAndRotation(0F, 1.15F, -6.25F, 3F, 0F, 0F));
        p_offhand.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(65, 89).mirror(false).addBox(-0.21F, -0.61F, -0.21F, 0.41F, 0.65F, 0.41F)
                        .texOffs(70, 89).mirror(false).addBox(-0.15F, -0.85F, -0.15F, 0.3F, 0.3F, 0.3F)
                        .texOffs(75, 89).mirror(false).addBox(-0.07F, -0.99F, -0.07F, 0.15F, 0.2F, 0.15F),
                PartPose.offsetAndRotation(0F, 1.15F, -8.05F, 3F, 0F, 0F));
        PartDefinition p_offhand_hook = p_offhand.addOrReplaceChild("offhand_hook", CubeListBuilder.create()
                        .texOffs(204, 48).mirror(false).addBox(-0.25F, -0.9F, -1.97F, 0.49F, 1.97F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.33F, -9.86F, 0.9F, 0F, 0F));
        p_offhand_hook.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(91, 65).mirror(false).addBox(-0.21F, -0.74F, -1.64F, 0.41F, 1.4F, 1.81F)
                        .texOffs(193, 78).mirror(false).addBox(-0.16F, -0.49F, -2.63F, 0.33F, 0.74F, 1.15F),
                PartPose.offsetAndRotation(0F, 0F, -1.81F, 0.5F, 0F, 0F));
        PartDefinition p_d137 = p_offhand.addOrReplaceChild("d137", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.49F, 1.97F, 0F, 0F, 0F));
        PartDefinition p_d138 = p_d137.addOrReplaceChild("d138", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d138.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(200, 78).mirror(false).addBox(-0.45F, 0F, -0.12F, 0.9F, 1.74F, 0.25F)
                        .texOffs(80, 89).mirror(false).addBox(-0.45F, 1.69F, -0.16F, 0.9F, 0.8F, 0.32F)
                        .texOffs(85, 89).mirror(false).addBox(-0.37F, 2.41F, -0.1F, 0.26F, 0.71F, 0.2F)
                        .texOffs(90, 89).mirror(false).addBox(0.04F, 2.41F, -0.1F, 0.26F, 0.66F, 0.2F),
                PartPose.offsetAndRotation(0F, 0F, -0.14F, 0.05F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(180, 0).mirror().addBox(-2.12F, -1.97F, -2.19F, 4.24F, 4.11F, 4.38F)
                        .texOffs(85, 15).mirror().addBox(-1.98F, 1.64F, -2.05F, 3.96F, 3.12F, 4.1F)
                        .texOffs(64, 25).mirror().addBox(-1.63F, 4.11F, -1.7F, 3.25F, 3.12F, 3.39F)
                        .texOffs(98, 65).mirror().addBox(-1.41F, 1.64F, -2.4F, 2.83F, 2.96F, 0.99F),
                PartPose.offsetAndRotation(-6.15F, -6.57F, 0F, -0.38F, 0F, 0.16F));
        p_right_arm.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(53, 41).mirror().addBox(-2.08F, -0.25F, -2.26F, 4.17F, 0.41F, 4.38F),
                PartPose.offsetAndRotation(0F, 2.47F, 0F, 0.05F, 0F, -0.08F));
        p_right_arm.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(74, 41).mirror().addBox(-2.08F, -0.25F, -2.26F, 4.17F, 0.41F, 4.38F),
                PartPose.offsetAndRotation(0F, 3.29F, 0F, 0.05F, 0F, -0.08F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(107, 65).mirror().addBox(-1.31F, -0.66F, 0.99F, 2.63F, 1.48F, 1.48F)
                        .texOffs(81, 25).mirror().addBox(-1.84F, 0F, -1.91F, 3.68F, 3.7F, 3.82F)
                        .texOffs(213, 25).mirror().addBox(-1.34F, 3.04F, -1.41F, 2.69F, 3.7F, 2.83F),
                PartPose.offsetAndRotation(0F, 7.07F, 0.16F, -0.32F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(213, 48).mirror().addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 3.12F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(230, 48).mirror().addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 3.94F, 0F, -0.1F, 0F, -0.1F));
        p_right_forearm.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(0, 54).mirror().addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 4.77F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(17, 54).mirror().addBox(-1.84F, -0.41F, -1.91F, 3.68F, 0.74F, 3.82F),
                PartPose.offsetAndRotation(0F, 5.59F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(98, 25).mirror().addBox(-1.7F, -0.16F, -1.51F, 3.4F, 3.12F, 3.21F)
                        .texOffs(205, 78).mirror().addBox(-1.89F, -0.04F, -2.34F, 3.78F, 0.62F, 1.29F)
                        .texOffs(218, 78).mirror().addBox(-1.89F, 0.69F, -2.34F, 3.78F, 0.62F, 1.29F)
                        .texOffs(231, 78).mirror().addBox(-1.89F, 1.43F, -2.34F, 3.78F, 0.62F, 1.29F)
                        .texOffs(244, 78).mirror().addBox(-1.89F, 2.16F, -2.34F, 3.78F, 0.62F, 1.29F),
                PartPose.offsetAndRotation(0F, 6.41F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(118, 65).mirror().addBox(-0.49F, 0F, -1.59F, 0.98F, 0.94F, 2.34F),
                PartPose.offsetAndRotation(1.59F, 0.46F, -1.13F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(34, 54).mirror(false).addBox(-0.49F, -0.49F, -1.48F, 0.99F, 0.99F, 3.29F)
                        .texOffs(0, 82).mirror(false).addBox(-0.62F, -0.62F, -0.99F, 1.23F, 1.23F, 0.49F)
                        .texOffs(7, 82).mirror(false).addBox(-0.62F, -0.62F, 0F, 1.23F, 1.23F, 0.49F)
                        .texOffs(14, 82).mirror(false).addBox(-0.62F, -0.62F, 0.99F, 1.23F, 1.23F, 0.49F)
                        .texOffs(21, 82).mirror(false).addBox(-0.74F, -0.74F, 1.64F, 1.48F, 1.48F, 0.74F)
                        .texOffs(127, 65).mirror(false).addBox(-0.58F, -1.31F, -1.97F, 1.15F, 2.63F, 0.58F)
                        .texOffs(95, 41).mirror(false).addBox(-0.29F, -0.74F, -5.75F, 0.58F, 1.81F, 3.94F)
                        .texOffs(115, 25).mirror(false).addBox(-0.25F, -0.74F, -9.86F, 0.49F, 2.14F, 4.44F)
                        .texOffs(104, 15).mirror(false).addBox(-0.35F, -0.9F, -9.53F, 0.69F, 0.49F, 7.4F),
                PartPose.offsetAndRotation(0F, 1.64F, 0F, 0.45F, 0F, 0F));
        p_weapon.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(95, 89).mirror(false).addBox(-0.21F, -0.61F, -0.21F, 0.41F, 0.65F, 0.41F)
                        .texOffs(100, 89).mirror(false).addBox(-0.15F, -0.85F, -0.15F, 0.3F, 0.3F, 0.3F)
                        .texOffs(105, 89).mirror(false).addBox(-0.07F, -0.99F, -0.07F, 0.15F, 0.2F, 0.15F),
                PartPose.offsetAndRotation(0F, 1.15F, -4.11F, 3F, 0F, 0F));
        p_weapon.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(110, 89).mirror(false).addBox(-0.21F, -0.61F, -0.21F, 0.41F, 0.65F, 0.41F)
                        .texOffs(115, 89).mirror(false).addBox(-0.15F, -0.85F, -0.15F, 0.3F, 0.3F, 0.3F)
                        .texOffs(120, 89).mirror(false).addBox(-0.07F, -0.99F, -0.07F, 0.15F, 0.2F, 0.15F),
                PartPose.offsetAndRotation(0F, 1.15F, -6.25F, 3F, 0F, 0F));
        p_weapon.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(125, 89).mirror(false).addBox(-0.21F, -0.61F, -0.21F, 0.41F, 0.65F, 0.41F)
                        .texOffs(130, 89).mirror(false).addBox(-0.15F, -0.85F, -0.15F, 0.3F, 0.3F, 0.3F)
                        .texOffs(135, 89).mirror(false).addBox(-0.07F, -0.99F, -0.07F, 0.15F, 0.2F, 0.15F),
                PartPose.offsetAndRotation(0F, 1.15F, -8.05F, 3F, 0F, 0F));
        PartDefinition p_weapon_hook = p_weapon.addOrReplaceChild("weapon_hook", CubeListBuilder.create()
                        .texOffs(45, 54).mirror(false).addBox(-0.25F, -0.9F, -1.97F, 0.49F, 1.97F, 2.3F),
                PartPose.offsetAndRotation(0F, 0.33F, -9.86F, 0.9F, 0F, 0F));
        p_weapon_hook.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(134, 65).mirror(false).addBox(-0.21F, -0.74F, -1.64F, 0.41F, 1.4F, 1.81F)
                        .texOffs(28, 82).mirror(false).addBox(-0.16F, -0.49F, -2.63F, 0.33F, 0.74F, 1.15F),
                PartPose.offsetAndRotation(0F, 0F, -1.81F, 0.5F, 0F, 0F));
        PartDefinition p_d151 = p_weapon.addOrReplaceChild("d151", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.49F, 1.97F, 0F, 0F, 0F));
        PartDefinition p_d152 = p_d151.addOrReplaceChild("d152", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(35, 82).mirror(false).addBox(-0.45F, 0F, -0.12F, 0.9F, 1.74F, 0.25F)
                        .texOffs(140, 89).mirror(false).addBox(-0.45F, 1.69F, -0.16F, 0.9F, 0.8F, 0.32F)
                        .texOffs(145, 89).mirror(false).addBox(-0.37F, 2.41F, -0.1F, 0.26F, 0.71F, 0.2F)
                        .texOffs(150, 89).mirror(false).addBox(0.04F, 2.41F, -0.1F, 0.26F, 0.66F, 0.2F),
                PartPose.offsetAndRotation(0F, 0F, -0.14F, 0.05F, 0F, 0F));
        p_chest.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(155, 89).mirror(false).addBox(0F, 0F, -0.29F, 3.78F, 0.58F, 0.41F)
                        .texOffs(166, 89).mirror(false).addBox(0.99F, 0.82F, -0.25F, 2.14F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0.66F, -6.57F, -4.27F, 0.05F, -0.1F, 0.22F));
        p_chest.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(175, 89).mirror().addBox(-3.78F, 0F, -0.29F, 3.78F, 0.58F, 0.41F)
                        .texOffs(186, 89).mirror().addBox(-3.12F, 0.82F, -0.25F, 2.14F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(-0.66F, -6.57F, -4.27F, 0.05F, 0.1F, -0.22F));
        p_chest.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(195, 89).mirror(false).addBox(0F, 0F, -0.29F, 3.78F, 0.58F, 0.41F)
                        .texOffs(206, 89).mirror(false).addBox(0.99F, 0.82F, -0.25F, 2.14F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0.66F, -4.6F, -4.27F, 0.05F, -0.1F, 0.22F));
        p_chest.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(215, 89).mirror().addBox(-3.78F, 0F, -0.29F, 3.78F, 0.58F, 0.41F)
                        .texOffs(226, 89).mirror().addBox(-3.12F, 0.82F, -0.25F, 2.14F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(-0.66F, -4.6F, -4.27F, 0.05F, 0.1F, -0.22F));
        p_chest.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(235, 89).mirror(false).addBox(0F, 0F, -0.29F, 3.78F, 0.58F, 0.41F)
                        .texOffs(246, 89).mirror(false).addBox(0.99F, 0.82F, -0.25F, 2.14F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0.66F, -2.14F, -3.37F, 0.05F, -0.1F, 0.22F));
        p_chest.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(0, 92).mirror().addBox(-3.78F, 0F, -0.29F, 3.78F, 0.58F, 0.41F)
                        .texOffs(11, 92).mirror().addBox(-3.12F, 0.82F, -0.25F, 2.14F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(-0.66F, -2.14F, -3.37F, 0.05F, 0.1F, -0.22F));
        p_chest.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(20, 92).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.74F, 0.49F)
                        .texOffs(25, 92).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(-2.63F, -6.57F, -4.85F, 0F, 0F, 0.3F));
        p_chest.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(30, 92).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.74F, 0.49F)
                        .texOffs(35, 92).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(-0.99F, -4.93F, -4.85F, 0F, 0F, 0.3F));
        p_chest.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(40, 92).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.74F, 0.49F)
                        .texOffs(45, 92).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(0.66F, -3.29F, -4.85F, 0F, 0F, 0.3F));
        p_chest.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(50, 92).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.49F, 0.74F, 0.49F)
                        .texOffs(55, 92).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(2.3F, -1.64F, -4.85F, 0F, 0F, 0.3F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END orc_ravager
    }

    public static LayerDefinition createBonecallerLayer() {
        // GENERATED-START orc_bonecaller (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(152, 0).mirror(false).addBox(-3.42F, -1.74F, -2.87F, 6.84F, 3.99F, 5.73F)
                        .texOffs(0, 15).mirror(false).addBox(-3.85F, -2.17F, -3.3F, 7.69F, 1.65F, 6.6F)
                        .texOffs(56, 84).mirror(false).addBox(-1.24F, -2.34F, -3.6F, 2.48F, 2F, 0.43F)
                        .texOffs(65, 84).mirror(false).addBox(-0.58F, -2.04F, -3.73F, 1.16F, 1.39F, 0.26F)
                        .texOffs(0, 101).mirror(false).addBox(-2.94F, -1.59F, -3.43F, 0.35F, 0.35F, 0.26F)
                        .texOffs(5, 101).mirror(false).addBox(-1.87F, -1.59F, -3.43F, 0.35F, 0.35F, 0.26F)
                        .texOffs(10, 101).mirror(false).addBox(1.67F, -1.59F, -3.43F, 0.35F, 0.35F, 0.26F)
                        .texOffs(15, 101).mirror(false).addBox(2.75F, -1.59F, -3.43F, 0.35F, 0.35F, 0.26F)
                        .texOffs(0, 69).mirror(false).addBox(1.67F, -1.35F, -4.26F, 1.74F, 1.91F, 1.13F)
                        .texOffs(72, 84).mirror(false).addBox(1.58F, -1.51F, -4.39F, 1.91F, 0.78F, 1.26F)
                        .texOffs(20, 101).mirror(false).addBox(2.36F, -0.74F, -4.52F, 0.35F, 0.39F, 0.26F)
                        .texOffs(9, 69).mirror(false).addBox(-4.12F, -1.35F, -4.26F, 1.48F, 1.91F, 1.13F)
                        .texOffs(81, 84).mirror(false).addBox(-4.21F, -1.51F, -4.39F, 1.65F, 0.78F, 1.26F)
                        .texOffs(25, 101).mirror(false).addBox(-3.56F, -0.74F, -4.52F, 0.35F, 0.39F, 0.26F),
                PartPose.offsetAndRotation(0F, 12.19F, 0.87F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(30, 101).mirror(false).addBox(-0.26F, 0F, -0.26F, 0.52F, 0.78F, 0.52F)
                        .texOffs(35, 101).mirror(false).addBox(-0.16F, 0.65F, -0.16F, 0.31F, 0.65F, 0.31F),
                PartPose.offsetAndRotation(-1.56F, -0.52F, -3.56F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(40, 101).mirror(false).addBox(-0.26F, 0F, -0.26F, 0.52F, 0.68F, 0.52F)
                        .texOffs(45, 101).mirror(false).addBox(-0.16F, 0.56F, -0.16F, 0.31F, 0.56F, 0.31F),
                PartPose.offsetAndRotation(-0.69F, -0.52F, -3.56F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(50, 101).mirror(false).addBox(-0.26F, 0F, -0.26F, 0.52F, 0.78F, 0.52F)
                        .texOffs(55, 101).mirror(false).addBox(-0.16F, 0.65F, -0.16F, 0.31F, 0.65F, 0.31F),
                PartPose.offsetAndRotation(0.17F, -0.52F, -3.56F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(60, 101).mirror(false).addBox(-0.26F, 0F, -0.26F, 0.52F, 0.68F, 0.52F)
                        .texOffs(65, 101).mirror(false).addBox(-0.16F, 0.56F, -0.16F, 0.31F, 0.56F, 0.31F),
                PartPose.offsetAndRotation(1.04F, -0.52F, -3.56F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(70, 101).mirror(false).addBox(-0.26F, 0F, -0.26F, 0.52F, 0.78F, 0.52F)
                        .texOffs(75, 101).mirror(false).addBox(-0.16F, 0.65F, -0.16F, 0.31F, 0.65F, 0.31F),
                PartPose.offsetAndRotation(1.91F, -0.52F, -3.56F, 0F, 0F, 0F));
        PartDefinition p_front_flap = p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(80, 101).mirror(false).addBox(-1.56F, 1.56F, -0.65F, 0.52F, 0.52F, 0.43F)
                        .texOffs(85, 101).mirror(false).addBox(-0.17F, 2.78F, -0.65F, 0.52F, 0.52F, 0.43F)
                        .texOffs(90, 101).mirror(false).addBox(1.22F, 1.56F, -0.65F, 0.52F, 0.52F, 0.43F),
                PartPose.offsetAndRotation(0F, -0.35F, -3.13F, -0.05F, 0F, 0F));
        PartDefinition p_d5 = p_front_flap.addOrReplaceChild("d5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(138, 35).mirror(false).addBox(-0.67F, 0F, -0.3F, 1.34F, 4.11F, 0.61F)
                        .texOffs(90, 84).mirror(false).addBox(-0.67F, 3.99F, -0.4F, 1.34F, 1.88F, 0.79F)
                        .texOffs(97, 84).mirror(false).addBox(-0.55F, 5.79F, -0.24F, 0.39F, 1.02F, 0.49F)
                        .texOffs(95, 101).mirror(false).addBox(0.06F, 5.79F, -0.24F, 0.39F, 0.96F, 0.49F),
                PartPose.offsetAndRotation(-1.82F, 0F, -0.17F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(133, 50).mirror(false).addBox(-0.67F, 0F, -0.3F, 1.34F, 3.98F, 0.61F)
                        .texOffs(102, 84).mirror(false).addBox(-0.67F, 3.87F, -0.4F, 1.34F, 1.82F, 0.79F)
                        .texOffs(100, 101).mirror(false).addBox(-0.55F, 5.6F, -0.24F, 0.39F, 0.76F, 0.49F)
                        .texOffs(105, 101).mirror(false).addBox(0.06F, 5.6F, -0.24F, 0.39F, 0.72F, 0.49F),
                PartPose.offsetAndRotation(-0.61F, 0F, 0.17F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(140, 50).mirror(false).addBox(-0.67F, 0F, -0.3F, 1.34F, 3.56F, 0.61F)
                        .texOffs(109, 84).mirror(false).addBox(-0.67F, 3.46F, -0.4F, 1.34F, 1.63F, 0.79F)
                        .texOffs(110, 101).mirror(false).addBox(-0.55F, 5F, -0.24F, 0.39F, 0.98F, 0.49F)
                        .texOffs(115, 101).mirror(false).addBox(0.06F, 5F, -0.24F, 0.39F, 0.45F, 0.49F),
                PartPose.offsetAndRotation(0.61F, 0F, -0.17F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(145, 35).mirror(false).addBox(-0.67F, 0F, -0.3F, 1.34F, 4.23F, 0.61F)
                        .texOffs(116, 84).mirror(false).addBox(-0.67F, 4.1F, -0.4F, 1.34F, 1.93F, 0.79F)
                        .texOffs(123, 84).mirror(false).addBox(-0.55F, 5.95F, -0.24F, 0.39F, 1.02F, 0.49F)
                        .texOffs(120, 101).mirror(false).addBox(0.06F, 5.95F, -0.24F, 0.39F, 0.71F, 0.49F),
                PartPose.offsetAndRotation(1.82F, 0F, 0.17F, 0F, 0F, 0F));
        PartDefinition p_back_flap = p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.35F, 3.13F, 0.08F, 0F, 0F));
        p_back_flap.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(18, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(128, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(-2.34F, 0F, -0.35F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(25, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(135, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(-0.78F, 0F, -0.35F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(32, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(142, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(0.78F, 0F, -0.35F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(39, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(149, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(2.34F, 0F, -0.35F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(46, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(156, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(-2.34F, 1.56F, -0.09F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(53, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(163, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(-0.78F, 1.56F, -0.09F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(60, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(170, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(0.78F, 1.56F, -0.09F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(67, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(177, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(2.34F, 1.56F, -0.09F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(74, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(184, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(-2.34F, 3.13F, 0.17F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(81, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(191, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(-0.78F, 3.13F, 0.17F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(88, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(198, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(0.78F, 3.13F, 0.17F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(95, 69).mirror(false).addBox(-0.91F, 0F, -0.39F, 1.82F, 2.33F, 0.78F)
                        .texOffs(205, 84).mirror(false).addBox(-0.53F, 1.97F, -0.25F, 1.06F, 1.68F, 0.5F),
                PartPose.offsetAndRotation(2.34F, 3.13F, 0.17F, 0.12F, 0F, -0.105F));
        p_hips.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(152, 35).mirror(false).addBox(-0.39F, 0F, -1.13F, 0.78F, 2.78F, 2.26F)
                        .texOffs(102, 69).mirror(false).addBox(-0.23F, 2.34F, -0.72F, 0.45F, 2F, 1.45F),
                PartPose.offsetAndRotation(3.49F, -0.69F, -1.91F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(161, 35).mirror(false).addBox(-0.39F, 0F, -1.13F, 0.78F, 2.78F, 2.26F)
                        .texOffs(109, 69).mirror(false).addBox(-0.23F, 2.34F, -0.72F, 0.45F, 2F, 1.45F),
                PartPose.offsetAndRotation(3.49F, -0.69F, 0F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(170, 35).mirror(false).addBox(-0.39F, 0F, -1.13F, 0.78F, 2.78F, 2.26F)
                        .texOffs(116, 69).mirror(false).addBox(-0.23F, 2.34F, -0.72F, 0.45F, 2F, 1.45F),
                PartPose.offsetAndRotation(3.49F, -0.69F, 1.91F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(179, 35).mirror(false).addBox(-0.39F, 0F, -1.13F, 0.78F, 2.78F, 2.26F)
                        .texOffs(123, 69).mirror(false).addBox(-0.23F, 2.34F, -0.72F, 0.45F, 2F, 1.45F),
                PartPose.offsetAndRotation(-3.49F, -0.69F, -1.91F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(188, 35).mirror(false).addBox(-0.39F, 0F, -1.13F, 0.78F, 2.78F, 2.26F)
                        .texOffs(130, 69).mirror(false).addBox(-0.23F, 2.34F, -0.72F, 0.45F, 2F, 1.45F),
                PartPose.offsetAndRotation(-3.49F, -0.69F, 0F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(197, 35).mirror(false).addBox(-0.39F, 0F, -1.13F, 0.78F, 2.78F, 2.26F)
                        .texOffs(137, 69).mirror(false).addBox(-0.23F, 2.34F, -0.72F, 0.45F, 2F, 1.45F),
                PartPose.offsetAndRotation(-3.49F, -0.69F, 1.91F, 0F, 0F, 0.16F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(31, 15).mirror(false).addBox(-2.26F, -0.69F, -2.34F, 4.52F, 3.3F, 4.69F)
                        .texOffs(63, 25).mirror(false).addBox(-1.74F, 1.91F, -1.91F, 3.47F, 3.3F, 3.82F)
                        .texOffs(80, 25).mirror(false).addBox(-2.34F, -0.61F, -2.43F, 4.69F, 2.43F, 4.86F)
                        .texOffs(144, 69).mirror(false).addBox(-1.48F, 1.91F, -2.61F, 2.78F, 2.61F, 0.87F),
                PartPose.offsetAndRotation(2.21F, 1.39F, 0F, -0.32F, 0F, -0.07F));
        p_left_thigh.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(125, 101).mirror(false).addBox(-0.74F, 0F, -0.26F, 1.48F, 1F, 0.52F)
                        .texOffs(132, 101).mirror(false).addBox(-0.43F, 0.84F, -0.17F, 0.86F, 0.72F, 0.33F),
                PartPose.offsetAndRotation(-1.48F, 1.39F, -2.26F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(212, 84).mirror(false).addBox(-0.26F, 0F, -0.74F, 0.52F, 1F, 1.48F)
                        .texOffs(137, 101).mirror(false).addBox(-0.15F, 0.84F, -0.47F, 0.3F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(2.26F, 1.39F, -1.48F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(219, 84).mirror(false).addBox(-0.74F, 0F, -0.26F, 1.48F, 1.45F, 0.52F)
                        .texOffs(226, 84).mirror(false).addBox(-0.43F, 1.22F, -0.17F, 0.86F, 1.04F, 0.33F),
                PartPose.offsetAndRotation(0F, 1.39F, -2.26F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(153, 69).mirror(false).addBox(-0.26F, 0F, -0.74F, 0.52F, 1.45F, 1.48F)
                        .texOffs(231, 84).mirror(false).addBox(-0.15F, 1.22F, -0.47F, 0.3F, 1.04F, 0.94F),
                PartPose.offsetAndRotation(2.26F, 1.39F, 0F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(142, 101).mirror(false).addBox(-0.74F, 0F, -0.26F, 1.48F, 1F, 0.52F)
                        .texOffs(149, 101).mirror(false).addBox(-0.43F, 0.84F, -0.17F, 0.86F, 0.72F, 0.33F),
                PartPose.offsetAndRotation(1.48F, 1.39F, -2.26F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(236, 84).mirror(false).addBox(-0.26F, 0F, -0.74F, 0.52F, 1F, 1.48F)
                        .texOffs(154, 101).mirror(false).addBox(-0.15F, 0.84F, -0.47F, 0.3F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(2.26F, 1.39F, 1.48F, 0F, 0F, -0.08F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(0, 35).mirror(false).addBox(-1.74F, 0F, -1.82F, 3.47F, 2.87F, 3.65F)
                        .texOffs(206, 35).mirror(false).addBox(-1.39F, 2.17F, -1.39F, 2.78F, 2.87F, 2.78F)
                        .texOffs(147, 50).mirror(false).addBox(-1.3F, 0.35F, 1.04F, 2.61F, 2.26F, 1.13F)
                        .texOffs(243, 84).mirror(false).addBox(-1.56F, -1.13F, -2.34F, 3.13F, 1.91F, 0.87F)
                        .texOffs(0, 89).mirror(false).addBox(-0.52F, -0.87F, -2.78F, 1.04F, 1.3F, 0.61F),
                PartPose.offsetAndRotation(0F, 5.12F, -0.17F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(158, 50).mirror(false).addBox(-1.82F, -0.35F, -1.91F, 3.65F, 0.65F, 3.82F),
                PartPose.offsetAndRotation(0F, 1.65F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(175, 50).mirror(false).addBox(-1.75F, -0.35F, -1.84F, 3.51F, 0.65F, 3.68F),
                PartPose.offsetAndRotation(0F, 2.39F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(192, 50).mirror(false).addBox(-1.68F, -0.35F, -1.77F, 3.37F, 0.65F, 3.54F),
                PartPose.offsetAndRotation(0F, 3.13F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(209, 50).mirror(false).addBox(-1.62F, -0.35F, -1.7F, 3.23F, 0.65F, 3.4F),
                PartPose.offsetAndRotation(0F, 3.86F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(219, 35).mirror(false).addBox(-1.75F, 0F, -2.27F, 3.5F, 1.56F, 3.78F)
                        .texOffs(226, 50).mirror(false).addBox(-2.03F, 0.44F, -3.34F, 0.94F, 1.13F, 2.52F)
                        .texOffs(159, 101).mirror(false).addBox(-1.79F, 0.91F, -3.89F, 0.46F, 0.66F, 0.69F)
                        .texOffs(235, 50).mirror(false).addBox(-0.99F, 0.44F, -3.56F, 0.94F, 1.13F, 2.52F)
                        .texOffs(164, 101).mirror(false).addBox(-0.75F, 0.91F, -4.12F, 0.46F, 0.66F, 0.69F)
                        .texOffs(244, 50).mirror(false).addBox(0.05F, 0.44F, -3.56F, 0.94F, 1.13F, 2.52F)
                        .texOffs(169, 101).mirror(false).addBox(0.29F, 0.91F, -4.12F, 0.46F, 0.66F, 0.69F)
                        .texOffs(0, 57).mirror(false).addBox(1.09F, 0.44F, -3.34F, 0.94F, 1.13F, 2.52F)
                        .texOffs(174, 101).mirror(false).addBox(1.33F, 0.91F, -3.89F, 0.46F, 0.66F, 0.69F)
                        .texOffs(160, 69).mirror(false).addBox(-1.91F, 0.17F, -1.04F, 3.82F, 0.61F, 2.26F),
                PartPose.offsetAndRotation(0F, 4.34F, 0.09F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(52, 15).mirror().addBox(-2.26F, -0.69F, -2.34F, 4.52F, 3.3F, 4.69F)
                        .texOffs(101, 25).mirror().addBox(-1.74F, 1.91F, -1.91F, 3.47F, 3.3F, 3.82F)
                        .texOffs(118, 25).mirror().addBox(-2.34F, -0.61F, -2.43F, 4.69F, 2.43F, 4.86F)
                        .texOffs(175, 69).mirror().addBox(-1.3F, 1.91F, -2.61F, 2.78F, 2.61F, 0.87F),
                PartPose.offsetAndRotation(-2.21F, 1.39F, 0F, -0.32F, 0F, 0.07F));
        p_right_thigh.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(179, 101).mirror(false).addBox(-0.74F, 0F, -0.26F, 1.48F, 1F, 0.52F)
                        .texOffs(186, 101).mirror(false).addBox(-0.43F, 0.84F, -0.17F, 0.86F, 0.72F, 0.33F),
                PartPose.offsetAndRotation(-1.48F, 1.39F, -2.26F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(7, 89).mirror(false).addBox(-0.26F, 0F, -0.74F, 0.52F, 1F, 1.48F)
                        .texOffs(191, 101).mirror(false).addBox(-0.15F, 0.84F, -0.47F, 0.3F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(-2.26F, 1.39F, -1.48F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(14, 89).mirror(false).addBox(-0.74F, 0F, -0.26F, 1.48F, 1.45F, 0.52F)
                        .texOffs(21, 89).mirror(false).addBox(-0.43F, 1.22F, -0.17F, 0.86F, 1.04F, 0.33F),
                PartPose.offsetAndRotation(0F, 1.39F, -2.26F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(184, 69).mirror(false).addBox(-0.26F, 0F, -0.74F, 0.52F, 1.45F, 1.48F)
                        .texOffs(26, 89).mirror(false).addBox(-0.15F, 1.22F, -0.47F, 0.3F, 1.04F, 0.94F),
                PartPose.offsetAndRotation(-2.26F, 1.39F, 0F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(196, 101).mirror(false).addBox(-0.74F, 0F, -0.26F, 1.48F, 1F, 0.52F)
                        .texOffs(203, 101).mirror(false).addBox(-0.43F, 0.84F, -0.17F, 0.86F, 0.72F, 0.33F),
                PartPose.offsetAndRotation(1.48F, 1.39F, -2.26F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(31, 89).mirror(false).addBox(-0.26F, 0F, -0.74F, 0.52F, 1F, 1.48F)
                        .texOffs(208, 101).mirror(false).addBox(-0.15F, 0.84F, -0.47F, 0.3F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(-2.26F, 1.39F, 1.48F, 0F, 0F, 0.08F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(17, 35).mirror().addBox(-1.74F, 0F, -1.82F, 3.47F, 2.87F, 3.65F)
                        .texOffs(236, 35).mirror().addBox(-1.39F, 2.17F, -1.39F, 2.78F, 2.87F, 2.78F)
                        .texOffs(9, 57).mirror().addBox(-1.3F, 0.35F, 1.04F, 2.61F, 2.26F, 1.13F)
                        .texOffs(38, 89).mirror().addBox(-1.56F, -1.13F, -2.34F, 3.13F, 1.91F, 0.87F)
                        .texOffs(49, 89).mirror().addBox(-0.52F, -0.87F, -2.78F, 1.04F, 1.3F, 0.61F),
                PartPose.offsetAndRotation(0F, 5.12F, -0.17F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(20, 57).mirror().addBox(-1.82F, -0.35F, -1.91F, 3.65F, 0.65F, 3.82F),
                PartPose.offsetAndRotation(0F, 1.65F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(37, 57).mirror().addBox(-1.75F, -0.35F, -1.84F, 3.51F, 0.65F, 3.68F),
                PartPose.offsetAndRotation(0F, 2.39F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(54, 57).mirror().addBox(-1.68F, -0.35F, -1.77F, 3.37F, 0.65F, 3.54F),
                PartPose.offsetAndRotation(0F, 3.13F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(71, 57).mirror().addBox(-1.62F, -0.35F, -1.7F, 3.23F, 0.65F, 3.4F),
                PartPose.offsetAndRotation(0F, 3.86F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(0, 43).mirror().addBox(-1.75F, 0F, -2.27F, 3.5F, 1.56F, 3.78F)
                        .texOffs(88, 57).mirror().addBox(-2.03F, 0.44F, -3.34F, 0.94F, 1.13F, 2.52F)
                        .texOffs(213, 101).mirror().addBox(-1.79F, 0.91F, -3.89F, 0.46F, 0.66F, 0.69F)
                        .texOffs(97, 57).mirror().addBox(-0.99F, 0.44F, -3.56F, 0.94F, 1.13F, 2.52F)
                        .texOffs(218, 101).mirror().addBox(-0.75F, 0.91F, -4.12F, 0.46F, 0.66F, 0.69F)
                        .texOffs(106, 57).mirror().addBox(0.05F, 0.44F, -3.56F, 0.94F, 1.13F, 2.52F)
                        .texOffs(223, 101).mirror().addBox(0.29F, 0.91F, -4.12F, 0.46F, 0.66F, 0.69F)
                        .texOffs(115, 57).mirror().addBox(1.09F, 0.44F, -3.34F, 0.94F, 1.13F, 2.52F)
                        .texOffs(228, 101).mirror().addBox(1.33F, 0.91F, -3.89F, 0.46F, 0.66F, 0.69F)
                        .texOffs(191, 69).mirror().addBox(-1.91F, 0.17F, -1.04F, 3.82F, 0.61F, 2.26F),
                PartPose.offsetAndRotation(0F, 4.34F, 0.09F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.85F, -6.25F, -3.3F, 7.69F, 6.77F, 6.6F)
                        .texOffs(73, 15).mirror(false).addBox(3.28F, -4.86F, -2.26F, 1F, 3.82F, 4.52F)
                        .texOffs(86, 15).mirror().addBox(-4.27F, -4.86F, -2.26F, 1F, 3.82F, 4.52F),
                PartPose.offsetAndRotation(0F, -1.39F, 0.17F, 0.48F, 0F, 0F));
        p_torso.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(56, 89).mirror(false).addBox(-0.85F, -0.61F, -0.35F, 1.71F, 1.22F, 0.69F),
                PartPose.offsetAndRotation(0.93F, -4.69F, -3.47F, 0F, 0F, 0.08F));
        p_torso.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(63, 89).mirror().addBox(-0.85F, -0.61F, -0.35F, 1.71F, 1.22F, 0.69F),
                PartPose.offsetAndRotation(-0.93F, -4.69F, -3.47F, 0F, 0F, -0.08F));
        p_torso.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(70, 89).mirror(false).addBox(-0.85F, -0.61F, -0.35F, 1.71F, 1.22F, 0.69F),
                PartPose.offsetAndRotation(0.93F, -3.21F, -3.47F, 0F, 0F, 0.08F));
        p_torso.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(77, 89).mirror().addBox(-0.85F, -0.61F, -0.35F, 1.71F, 1.22F, 0.69F),
                PartPose.offsetAndRotation(-0.93F, -3.21F, -3.47F, 0F, 0F, -0.08F));
        p_torso.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(84, 89).mirror(false).addBox(-0.85F, -0.61F, -0.35F, 1.71F, 1.22F, 0.69F),
                PartPose.offsetAndRotation(0.93F, -1.74F, -3.47F, 0F, 0F, 0.08F));
        p_torso.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(91, 89).mirror().addBox(-0.85F, -0.61F, -0.35F, 1.71F, 1.22F, 0.69F),
                PartPose.offsetAndRotation(-0.93F, -1.74F, -3.47F, 0F, 0F, -0.08F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(31, 0).mirror(false).addBox(-5.41F, -7.99F, -3.65F, 10.82F, 5.21F, 7.47F)
                        .texOffs(108, 0).mirror(false).addBox(-4.56F, -3.13F, -3.47F, 9.12F, 3.65F, 6.95F)
                        .texOffs(206, 69).mirror(false).addBox(3.99F, -3.3F, -3.13F, 1.14F, 0.78F, 2.78F)
                        .texOffs(217, 69).mirror(false).addBox(3.99F, -2.17F, -2.78F, 1.14F, 0.78F, 2.78F)
                        .texOffs(228, 69).mirror(false).addBox(3.99F, -1.04F, -2.43F, 1.14F, 0.78F, 2.78F)
                        .texOffs(239, 69).mirror().addBox(-5.13F, -3.3F, -3.13F, 1.14F, 0.78F, 2.78F)
                        .texOffs(0, 74).mirror().addBox(-5.13F, -2.17F, -2.78F, 1.14F, 0.78F, 2.78F)
                        .texOffs(11, 74).mirror().addBox(-5.13F, -1.04F, -2.43F, 1.14F, 0.78F, 2.78F)
                        .texOffs(99, 15).mirror(false).addBox(-2.42F, -10.07F, -1.91F, 4.84F, 2.43F, 5.21F),
                PartPose.offsetAndRotation(0F, -5.73F, 0F, 0.1F, 0F, 0F));
        p_chest.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(17, 43).mirror(false).addBox(0F, 0F, -0.87F, 4.42F, 3.47F, 1.22F)
                        .texOffs(233, 101).mirror(false).addBox(2.56F, 2.43F, -1F, 0.69F, 0.61F, 0.35F)
                        .texOffs(238, 101).mirror(false).addBox(0.26F, 3.39F, -0.69F, 3.99F, 0.35F, 0.69F),
                PartPose.offsetAndRotation(0.17F, -7.47F, -3.65F, 0.05F, -0.1F, 0F));
        p_chest.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(34, 35).mirror(false).addBox(0F, 0F, -0.35F, 4.42F, 4.69F, 1.04F),
                PartPose.offsetAndRotation(0.35F, -7.64F, 3.65F, 0F, 0.12F, 0F));
        p_chest.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(122, 15).mirror(false).addBox(0F, -1.22F, -2.61F, 3.99F, 2.08F, 5.21F),
                PartPose.offsetAndRotation(1.39F, -8.16F, 0.35F, 0F, 0F, 0.32F));
        p_chest.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(32, 43).mirror().addBox(-4.42F, 0F, -0.87F, 4.42F, 3.47F, 1.22F)
                        .texOffs(249, 101).mirror().addBox(-3.26F, 2.43F, -1F, 0.69F, 0.61F, 0.35F)
                        .texOffs(0, 104).mirror().addBox(-4.25F, 3.39F, -0.69F, 3.99F, 0.35F, 0.69F),
                PartPose.offsetAndRotation(-0.17F, -7.47F, -3.65F, 0.05F, 0.1F, 0F));
        p_chest.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(49, 35).mirror().addBox(-4.42F, 0F, -0.35F, 4.42F, 4.69F, 1.04F),
                PartPose.offsetAndRotation(-0.35F, -7.64F, 3.65F, 0F, -0.12F, 0F));
        p_chest.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(143, 15).mirror().addBox(-3.99F, -1.22F, -2.61F, 3.99F, 2.08F, 5.21F),
                PartPose.offsetAndRotation(-1.39F, -8.16F, 0.35F, 0F, 0F, -0.32F));
        p_chest.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(98, 89).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.87F),
                PartPose.offsetAndRotation(0F, -8.86F, 4.08F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(105, 89).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.87F),
                PartPose.offsetAndRotation(0F, -6.95F, 4.43F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(112, 89).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.87F),
                PartPose.offsetAndRotation(0F, -5.04F, 4.43F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(119, 89).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.87F),
                PartPose.offsetAndRotation(0F, -3.13F, 4.08F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(126, 89).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.87F),
                PartPose.offsetAndRotation(0F, -1.22F, 4.08F, -0.3F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(139, 25).mirror(false).addBox(-2.78F, -2.26F, -2.78F, 5.56F, 2.95F, 4.69F),
                PartPose.offsetAndRotation(0F, -8.51F, -2.61F, -0.24F, 0F, 0F));
        p_neck.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(124, 57).mirror(false).addBox(-0.52F, 0F, -0.43F, 1.04F, 2.95F, 1.04F),
                PartPose.offsetAndRotation(1.91F, -2.08F, -2.61F, 0F, 0F, -0.25F));
        p_neck.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(133, 57).mirror().addBox(-0.52F, 0F, -0.43F, 1.04F, 2.95F, 1.04F),
                PartPose.offsetAndRotation(-1.91F, -2.08F, -2.61F, 0F, 0F, 0.25F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(79, 0).mirror(false).addBox(-3.3F, -6.08F, -3.47F, 6.6F, 4.69F, 6.43F)
                        .texOffs(64, 35).mirror(false).addBox(-2.69F, -6.69F, -2.78F, 5.38F, 0.87F, 5.04F)
                        .texOffs(47, 43).mirror(false).addBox(-2.78F, -2.26F, -3.99F, 5.56F, 1.65F, 3.82F)
                        .texOffs(22, 74).mirror(false).addBox(-2.43F, -0.96F, -3.82F, 4.86F, 0.52F, 2.95F)
                        .texOffs(68, 43).mirror(false).addBox(2.95F, -2.78F, -2.61F, 0.78F, 2.95F, 2.95F)
                        .texOffs(77, 43).mirror().addBox(-3.73F, -2.78F, -2.61F, 0.78F, 2.95F, 2.95F)
                        .texOffs(11, 104).mirror(false).addBox(1.04F, -1.74F, -4.21F, 1.39F, 0.35F, 0.35F)
                        .texOffs(18, 104).mirror().addBox(-2.43F, -1.74F, -4.21F, 1.39F, 0.35F, 0.35F),
                PartPose.offsetAndRotation(0F, -1.91F, -1.39F, -0.34F, 0F, 0F));
        PartDefinition p_d67 = p_head.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(133, 89).mirror(false).addBox(-1.04F, -0.69F, -0.26F, 2.08F, 1.48F, 0.87F)
                        .texOffs(25, 104).mirror(false).addBox(-0.69F, -0.39F, -0.56F, 1.39F, 0.78F, 0.52F)
                        .texOffs(32, 104).mirror(false).addBox(-0.17F, -0.39F, -0.65F, 0.33F, 0.78F, 0.26F),
                PartPose.offsetAndRotation(1.65F, -3.73F, -3.56F, 0F, -0.16F, -0.26F));
        p_d67.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(142, 89).mirror(false).addBox(-0.82F, 0F, -0.56F, 1.63F, 1.02F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.51F, -0.3F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(149, 89).mirror(false).addBox(-1.3F, -0.65F, -0.83F, 2.61F, 0.87F, 1.65F)
                        .texOffs(160, 89).mirror(false).addBox(-0.78F, -1.09F, -0.35F, 1.74F, 0.61F, 1.3F),
                PartPose.offsetAndRotation(1.65F, -4.37F, -3.65F, 0.12F, -0.16F, -0.36F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(39, 74).mirror(false).addBox(-1.13F, -0.52F, -0.43F, 2.08F, 1.13F, 1.39F),
                PartPose.offsetAndRotation(2.34F, -2.52F, -3.65F, 0.1F, -0.4F, 0.2F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(169, 89).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 1.22F, 0.35F),
                PartPose.offsetAndRotation(0.96F, -2.08F, -4.08F, 0F, 0F, -0.25F));
        p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(37, 104).mirror(false).addBox(-0.24F, 0F, -0.24F, 0.48F, 0.42F, 0.48F)
                        .texOffs(42, 104).mirror(false).addBox(-0.14F, 0.35F, -0.14F, 0.29F, 0.35F, 0.29F),
                PartPose.offsetAndRotation(0.43F, -0.78F, -3.82F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(47, 104).mirror(false).addBox(-0.24F, 0F, -0.24F, 0.48F, 0.34F, 0.48F)
                        .texOffs(52, 104).mirror(false).addBox(-0.14F, 0.28F, -0.14F, 0.29F, 0.28F, 0.29F),
                PartPose.offsetAndRotation(1.13F, -0.78F, -3.82F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(57, 104).mirror(false).addBox(-0.24F, 0F, -0.24F, 0.48F, 0.26F, 0.48F)
                        .texOffs(62, 104).mirror(false).addBox(-0.14F, 0.22F, -0.14F, 0.29F, 0.22F, 0.29F),
                PartPose.offsetAndRotation(1.82F, -0.78F, -3.82F, 0F, 0F, 0F));
        PartDefinition p_d74 = p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(174, 89).mirror().addBox(-1.04F, -0.69F, -0.26F, 2.08F, 1.48F, 0.87F)
                        .texOffs(67, 104).mirror().addBox(-0.69F, -0.39F, -0.56F, 1.39F, 0.78F, 0.52F)
                        .texOffs(74, 104).mirror().addBox(-0.17F, -0.39F, -0.65F, 0.33F, 0.78F, 0.26F),
                PartPose.offsetAndRotation(-1.65F, -3.73F, -3.56F, 0F, 0.16F, 0.26F));
        p_d74.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(183, 89).mirror(false).addBox(-0.82F, 0F, -0.56F, 1.63F, 1.02F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.51F, -0.3F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(190, 89).mirror().addBox(-1.3F, -0.65F, -0.83F, 2.61F, 0.87F, 1.65F)
                        .texOffs(201, 89).mirror().addBox(-0.78F, -1.09F, -0.35F, 1.74F, 0.61F, 1.3F),
                PartPose.offsetAndRotation(-1.65F, -4.37F, -3.65F, 0.12F, 0.16F, 0.36F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(50, 74).mirror().addBox(-0.96F, -0.52F, -0.43F, 2.08F, 1.13F, 1.39F),
                PartPose.offsetAndRotation(-2.34F, -2.52F, -3.65F, 0.1F, 0.4F, -0.2F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(210, 89).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 1.22F, 0.35F),
                PartPose.offsetAndRotation(-0.96F, -2.08F, -4.08F, 0F, 0F, 0.25F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(79, 104).mirror(false).addBox(-0.24F, 0F, -0.24F, 0.48F, 0.42F, 0.48F)
                        .texOffs(84, 104).mirror(false).addBox(-0.14F, 0.35F, -0.14F, 0.29F, 0.35F, 0.29F),
                PartPose.offsetAndRotation(-0.43F, -0.78F, -3.82F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(89, 104).mirror(false).addBox(-0.24F, 0F, -0.24F, 0.48F, 0.34F, 0.48F)
                        .texOffs(94, 104).mirror(false).addBox(-0.14F, 0.28F, -0.14F, 0.29F, 0.28F, 0.29F),
                PartPose.offsetAndRotation(-1.13F, -0.78F, -3.82F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(99, 104).mirror(false).addBox(-0.24F, 0F, -0.24F, 0.48F, 0.26F, 0.48F)
                        .texOffs(104, 104).mirror(false).addBox(-0.14F, 0.22F, -0.14F, 0.29F, 0.22F, 0.29F),
                PartPose.offsetAndRotation(-1.82F, -0.78F, -3.82F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(61, 74).mirror(false).addBox(-0.69F, 0F, -0.78F, 1.39F, 1.56F, 1.04F)
                        .texOffs(70, 74).mirror(false).addBox(-1.3F, 0.87F, -1.04F, 2.61F, 1.04F, 1.39F)
                        .texOffs(109, 104).mirror(false).addBox(-0.87F, 0.17F, -0.91F, 1.74F, 0.35F, 0.52F)
                        .texOffs(116, 104).mirror(false).addBox(0.3F, 1.3F, -1.17F, 0.61F, 0.43F, 0.35F)
                        .texOffs(121, 104).mirror().addBox(-0.91F, 1.3F, -1.17F, 0.61F, 0.43F, 0.35F),
                PartPose.offsetAndRotation(0F, -3.82F, -3.56F, -0.14F, 0F, 0F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(126, 104).mirror(false).addBox(-0.52F, 0.43F, 1.04F, 1.04F, 0.96F, 0.43F)
                        .texOffs(133, 104).mirror(false).addBox(-0.52F, 0.52F, 1.82F, 1.04F, 0.69F, 0.35F),
                PartPose.offsetAndRotation(3.3F, -3.99F, -0.35F, 0.15F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(142, 57).mirror(false).addBox(-0.3F, -0.52F, 0F, 0.61F, 1.04F, 2.83F)
                        .texOffs(215, 89).mirror(false).addBox(0.26F, -0.26F, 0.35F, 0.17F, 0.52F, 1.65F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, -0.25F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(151, 57).mirror(false).addBox(-0.3F, -0.52F, 0F, 0.61F, 1.04F, 2.99F)
                        .texOffs(222, 89).mirror(false).addBox(0.26F, -0.26F, 0.35F, 0.17F, 0.52F, 1.74F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(160, 57).mirror(false).addBox(-0.3F, -0.52F, 0F, 0.61F, 1.04F, 2.21F)
                        .texOffs(229, 89).mirror(false).addBox(0.26F, -0.26F, 0.35F, 0.17F, 0.52F, 1.3F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(140, 104).mirror().addBox(-0.52F, 0.43F, 1.04F, 1.04F, 0.96F, 0.43F)
                        .texOffs(147, 104).mirror().addBox(-0.52F, 0.52F, 1.82F, 1.04F, 0.69F, 0.35F),
                PartPose.offsetAndRotation(-3.3F, -3.99F, -0.35F, 0.15F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(169, 57).mirror().addBox(-0.3F, -0.52F, 0F, 0.61F, 1.04F, 2.83F)
                        .texOffs(236, 89).mirror().addBox(-0.43F, -0.26F, 0.35F, 0.17F, 0.52F, 1.65F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, -0.25F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(178, 57).mirror().addBox(-0.3F, -0.52F, 0F, 0.61F, 1.04F, 2.99F)
                        .texOffs(243, 89).mirror().addBox(-0.43F, -0.26F, 0.35F, 0.17F, 0.52F, 1.74F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(187, 57).mirror().addBox(-0.3F, -0.52F, 0F, 0.61F, 1.04F, 2.21F)
                        .texOffs(250, 89).mirror().addBox(-0.43F, -0.26F, 0.35F, 0.17F, 0.52F, 1.3F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(89, 35).mirror(false).addBox(-3.21F, 0.26F, -2.26F, 6.43F, 2.08F, 3.3F)
                        .texOffs(81, 74).mirror(false).addBox(-2.69F, 0.35F, -3.82F, 5.38F, 1.91F, 1.91F)
                        .texOffs(98, 74).mirror(false).addBox(-1.48F, 1.22F, -4.34F, 2.95F, 1.22F, 1.04F)
                        .texOffs(154, 104).mirror(false).addBox(-2.52F, 0F, -3.99F, 5.04F, 0.52F, 0.78F)
                        .texOffs(109, 74).mirror(false).addBox(-2.08F, -0.09F, -3.3F, 4.17F, 0.43F, 2.95F)
                        .texOffs(0, 93).mirror(false).addBox(1.48F, -0.52F, -4.17F, 1.3F, 0.39F, 1.3F)
                        .texOffs(9, 93).mirror(false).addBox(-2.78F, -0.52F, -4.17F, 1.3F, 0.39F, 1.3F),
                PartPose.offsetAndRotation(0F, -1.04F, -1.04F, 0F, 0F, 0F));
        PartDefinition p_d88 = p_jaw.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(126, 74).mirror(false).addBox(-0.56F, -1.04F, -0.56F, 1.13F, 1.3F, 1.13F),
                PartPose.offsetAndRotation(2F, 0.26F, -3.47F, 0.12F, 0F, 0.14F));
        PartDefinition p_d89 = p_d88.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(18, 93).mirror(false).addBox(-0.43F, -0.97F, -0.43F, 0.87F, 1.23F, 0.87F),
                PartPose.offsetAndRotation(0F, -0.91F, 0F, 0.18F, 0F, 0.12F));
        p_d89.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(23, 93).mirror(false).addBox(-0.24F, -0.76F, -0.24F, 0.48F, 1.02F, 0.48F),
                PartPose.offsetAndRotation(0F, -0.84F, 0F, 0.18F, 0F, 0.1F));
        p_jaw.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(169, 104).mirror(false).addBox(-0.26F, -0.42F, -0.26F, 0.52F, 0.42F, 0.52F)
                        .texOffs(174, 104).mirror(false).addBox(-0.16F, -0.69F, -0.16F, 0.31F, 0.35F, 0.31F),
                PartPose.offsetAndRotation(0.39F, 0.09F, -3.73F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(179, 104).mirror(false).addBox(-0.26F, -0.31F, -0.26F, 0.52F, 0.31F, 0.52F)
                        .texOffs(184, 104).mirror(false).addBox(-0.16F, -0.52F, -0.16F, 0.31F, 0.26F, 0.31F),
                PartPose.offsetAndRotation(1.09F, 0.09F, -3.73F, 0F, 0F, 0F));
        PartDefinition p_d93 = p_jaw.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(135, 74).mirror().addBox(-0.56F, -1.04F, -0.56F, 1.13F, 1.3F, 1.13F),
                PartPose.offsetAndRotation(-2F, 0.26F, -3.47F, 0.12F, 0F, -0.14F));
        PartDefinition p_d94 = p_d93.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(28, 93).mirror().addBox(-0.43F, -0.97F, -0.43F, 0.87F, 1.23F, 0.87F),
                PartPose.offsetAndRotation(0F, -0.91F, 0F, 0.18F, 0F, -0.12F));
        p_d94.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(33, 93).mirror().addBox(-0.24F, -0.76F, -0.24F, 0.48F, 1.02F, 0.48F),
                PartPose.offsetAndRotation(0F, -0.84F, 0F, 0.18F, 0F, -0.1F));
        p_jaw.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(189, 104).mirror(false).addBox(-0.26F, -0.42F, -0.26F, 0.52F, 0.42F, 0.52F)
                        .texOffs(194, 104).mirror(false).addBox(-0.16F, -0.69F, -0.16F, 0.31F, 0.35F, 0.31F),
                PartPose.offsetAndRotation(-0.39F, 0.09F, -3.73F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(199, 104).mirror(false).addBox(-0.26F, -0.31F, -0.26F, 0.52F, 0.31F, 0.52F)
                        .texOffs(204, 104).mirror(false).addBox(-0.16F, -0.52F, -0.16F, 0.31F, 0.26F, 0.31F),
                PartPose.offsetAndRotation(-1.09F, 0.09F, -3.73F, 0F, 0F, 0F));
        PartDefinition p_skull_mask = p_head.addOrReplaceChild("skull_mask", CubeListBuilder.create()
                        .texOffs(164, 15).mirror(false).addBox(-3.73F, -1.22F, -2.95F, 7.47F, 1.74F, 6.77F)
                        .texOffs(162, 25).mirror(false).addBox(-3.13F, -2F, -2.43F, 6.25F, 1.04F, 5.73F)
                        .texOffs(86, 43).mirror(false).addBox(3.39F, 0.17F, -1.22F, 0.69F, 2.26F, 2.61F)
                        .texOffs(95, 43).mirror().addBox(-4.08F, 0.17F, -1.22F, 0.69F, 2.26F, 2.61F),
                PartPose.offsetAndRotation(0F, -6.08F, -0.87F, -0.12F, 0F, 0F));
        PartDefinition p_d98 = p_skull_mask.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(144, 74).mirror(false).addBox(-2.08F, -0.35F, -1.56F, 4.17F, 1.74F, 1.91F)
                        .texOffs(196, 57).mirror(false).addBox(-1.48F, -0.17F, -3.65F, 2.95F, 1.48F, 2.43F)
                        .texOffs(159, 74).mirror(false).addBox(-1.04F, 0.09F, -4.86F, 2.08F, 1.13F, 1.56F)
                        .texOffs(209, 104).mirror(false).addBox(0.26F, 0.26F, -4.99F, 0.52F, 0.52F, 0.35F)
                        .texOffs(214, 104).mirror(false).addBox(1.04F, 1.13F, -4.52F, 0.43F, 0.96F, 0.52F)
                        .texOffs(219, 104).mirror(false).addBox(1.16F, 1.13F, -3.79F, 0.43F, 0.64F, 0.52F)
                        .texOffs(224, 104).mirror(false).addBox(1.29F, 1.13F, -3.06F, 0.43F, 0.86F, 0.52F)
                        .texOffs(229, 104).mirror(false).addBox(1.41F, 1.13F, -2.33F, 0.43F, 0.57F, 0.52F)
                        .texOffs(234, 104).mirror(false).addBox(1.53F, 1.13F, -1.6F, 0.43F, 0.76F, 0.52F)
                        .texOffs(239, 104).mirror(false).addBox(1.65F, 1.13F, -0.87F, 0.43F, 0.5F, 0.52F)
                        .texOffs(244, 104).mirror().addBox(-0.78F, 0.26F, -4.99F, 0.52F, 0.52F, 0.35F)
                        .texOffs(249, 104).mirror().addBox(-1.48F, 1.13F, -4.52F, 0.43F, 0.96F, 0.52F)
                        .texOffs(0, 107).mirror().addBox(-1.6F, 1.13F, -3.79F, 0.43F, 0.64F, 0.52F)
                        .texOffs(5, 107).mirror().addBox(-1.72F, 1.13F, -3.06F, 0.43F, 0.86F, 0.52F)
                        .texOffs(10, 107).mirror().addBox(-1.84F, 1.13F, -2.33F, 0.43F, 0.57F, 0.52F)
                        .texOffs(15, 107).mirror().addBox(-1.96F, 1.13F, -1.6F, 0.43F, 0.76F, 0.52F)
                        .texOffs(20, 107).mirror().addBox(-2.08F, 1.13F, -0.87F, 0.43F, 0.5F, 0.52F),
                PartPose.offsetAndRotation(0F, -0.87F, -2.95F, 0.16F, 0F, 0F));
        p_d98.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(25, 107).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.61F, 0.99F, 0.61F)
                        .texOffs(30, 107).mirror(false).addBox(-0.18F, 0.83F, -0.18F, 0.36F, 0.83F, 0.36F),
                PartPose.offsetAndRotation(0.78F, 1.13F, -4.52F, 0F, 0F, 0F));
        p_d98.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(35, 107).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.61F, 0.99F, 0.61F)
                        .texOffs(40, 107).mirror(false).addBox(-0.18F, 0.83F, -0.18F, 0.36F, 0.83F, 0.36F),
                PartPose.offsetAndRotation(-0.78F, 1.13F, -4.52F, 0F, 0F, 0F));
        p_skull_mask.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(38, 93).mirror(false).addBox(-0.96F, -0.61F, -0.26F, 1.91F, 1.22F, 0.61F)
                        .texOffs(45, 107).mirror(false).addBox(-0.35F, -0.22F, -0.39F, 0.69F, 0.43F, 0.35F)
                        .texOffs(45, 93).mirror(false).addBox(-1.22F, -1.13F, -0.61F, 2.43F, 0.69F, 1.13F),
                PartPose.offsetAndRotation(2F, -0.35F, -3.21F, 0.1F, -0.35F, -0.25F));
        p_skull_mask.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(56, 93).mirror().addBox(-0.96F, -0.61F, -0.26F, 1.91F, 1.22F, 0.61F)
                        .texOffs(50, 107).mirror().addBox(-0.35F, -0.22F, -0.39F, 0.69F, 0.43F, 0.35F)
                        .texOffs(63, 93).mirror().addBox(-1.22F, -1.13F, -0.61F, 2.43F, 0.69F, 1.13F),
                PartPose.offsetAndRotation(-2F, -0.35F, -3.21F, 0.1F, 0.35F, 0.25F));
        PartDefinition p_left_horn = p_skull_mask.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(209, 57).mirror(false).addBox(-0.87F, -1.74F, -0.87F, 1.74F, 2.08F, 1.74F)
                        .texOffs(74, 93).mirror(false).addBox(-1F, -1.22F, -1F, 2F, 0.52F, 2F),
                PartPose.offsetAndRotation(3.3F, -0.87F, 0.43F, 0.5F, 0F, 0.9F));
        p_left_horn.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(218, 57).mirror(false).addBox(-0.69F, -1.91F, -0.69F, 1.39F, 2.08F, 1.39F),
                PartPose.offsetAndRotation(0F, -1.56F, 0F, 0.15F, 0F, -0.1F));
        PartDefinition p_left_horn_tip = p_left_horn.addOrReplaceChild("left_horn_tip", CubeListBuilder.create()
                        .texOffs(170, 74).mirror(false).addBox(-0.56F, -1.74F, -0.56F, 1.13F, 2F, 1.13F),
                PartPose.offsetAndRotation(0F, -3.3F, 0F, 0.6F, 0F, 0F));
        p_left_horn_tip.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(179, 74).mirror(false).addBox(-0.35F, -1.91F, -0.35F, 0.69F, 2.08F, 0.69F),
                PartPose.offsetAndRotation(0F, -1.65F, 0F, 0.35F, 0F, -0.3F));
        PartDefinition p_right_horn = p_skull_mask.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(227, 57).mirror().addBox(-0.87F, -1.74F, -0.87F, 1.74F, 2.08F, 1.74F)
                        .texOffs(83, 93).mirror().addBox(-1F, -1.22F, -1F, 2F, 0.52F, 2F),
                PartPose.offsetAndRotation(-3.3F, -0.87F, 0.43F, 0.5F, 0F, -0.9F));
        p_right_horn.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(236, 57).mirror().addBox(-0.69F, -1.91F, -0.69F, 1.39F, 2.08F, 1.39F),
                PartPose.offsetAndRotation(0F, -1.56F, 0F, 0.15F, 0F, 0.1F));
        PartDefinition p_right_horn_tip = p_right_horn.addOrReplaceChild("right_horn_tip", CubeListBuilder.create()
                        .texOffs(184, 74).mirror().addBox(-0.56F, -1.74F, -0.56F, 1.13F, 2F, 1.13F),
                PartPose.offsetAndRotation(0F, -3.3F, 0F, 0.6F, 0F, 0F));
        p_right_horn_tip.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(193, 74).mirror().addBox(-0.35F, -1.91F, -0.35F, 0.69F, 2.08F, 0.69F),
                PartPose.offsetAndRotation(0F, -1.65F, 0F, 0.35F, 0F, 0.3F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(179, 0).mirror(false).addBox(-2.24F, -2.08F, -2.32F, 4.48F, 4.34F, 4.63F)
                        .texOffs(195, 15).mirror(false).addBox(-2.09F, 1.74F, -2.17F, 4.18F, 3.3F, 4.33F)
                        .texOffs(189, 25).mirror(false).addBox(-1.72F, 4.34F, -1.79F, 3.44F, 3.3F, 3.58F)
                        .texOffs(104, 43).mirror(false).addBox(-1.49F, 1.74F, -2.54F, 2.99F, 3.13F, 1.04F),
                PartPose.offsetAndRotation(6.36F, -6.95F, 0F, -0.54F, 0F, -0.16F));
        p_left_arm.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(115, 43).mirror(false).addBox(-2.2F, -0.26F, -2.39F, 4.41F, 0.43F, 4.63F),
                PartPose.offsetAndRotation(0F, 2.61F, 0F, 0.05F, 0F, 0.08F));
        p_left_arm.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(136, 43).mirror(false).addBox(-2.2F, -0.26F, -2.39F, 4.41F, 0.43F, 4.63F),
                PartPose.offsetAndRotation(0F, 3.47F, 0F, 0.05F, 0F, 0.08F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(198, 74).mirror(false).addBox(-1.39F, -0.69F, 1.04F, 2.78F, 1.56F, 1.56F)
                        .texOffs(216, 15).mirror(false).addBox(-1.94F, 0F, -2.02F, 3.88F, 3.91F, 4.03F)
                        .texOffs(112, 35).mirror(false).addBox(-1.42F, 3.21F, -1.49F, 2.84F, 3.91F, 2.99F),
                PartPose.offsetAndRotation(0F, 7.47F, 0.17F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(157, 43).mirror(false).addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 3.3F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(176, 43).mirror(false).addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 4.17F, 0F, -0.1F, 0F, -0.1F));
        p_left_forearm.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(195, 43).mirror(false).addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 5.04F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(214, 43).mirror(false).addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 5.91F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(206, 25).mirror(false).addBox(-1.28F, -0.17F, -2.1F, 2.56F, 2.26F, 4.19F),
                PartPose.offsetAndRotation(0F, 6.77F, 0F, 0F, 0F, 0F));
        PartDefinition p_d113 = p_left_hand.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(92, 93).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 1.31F, 0.88F),
                PartPose.offsetAndRotation(0.24F, 2F, -1.57F, -0.105F, 0F, 0.248F));
        p_d113.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(97, 93).mirror(false).addBox(-0.38F, 0F, -0.38F, 0.76F, 1.19F, 0.76F)
                        .texOffs(55, 107).mirror(false).addBox(-0.23F, 1.09F, -0.23F, 0.46F, 0.69F, 0.46F),
                PartPose.offsetAndRotation(0F, 1.19F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d115 = p_left_hand.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(102, 93).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 1.52F, 0.88F),
                PartPose.offsetAndRotation(0.24F, 2F, -0.52F, -0.035F, 0F, 0.248F));
        p_d115.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(107, 93).mirror(false).addBox(-0.38F, 0F, -0.38F, 0.76F, 1.38F, 0.76F)
                        .texOffs(60, 107).mirror(false).addBox(-0.23F, 1.27F, -0.23F, 0.46F, 0.69F, 0.46F),
                PartPose.offsetAndRotation(0F, 1.38F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d117 = p_left_hand.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(112, 93).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 1.52F, 0.88F),
                PartPose.offsetAndRotation(0.24F, 2F, 0.52F, 0.035F, 0F, 0.248F));
        p_d117.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(117, 93).mirror(false).addBox(-0.38F, 0F, -0.38F, 0.76F, 1.38F, 0.76F)
                        .texOffs(65, 107).mirror(false).addBox(-0.23F, 1.27F, -0.23F, 0.46F, 0.69F, 0.46F),
                PartPose.offsetAndRotation(0F, 1.38F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d119 = p_left_hand.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(122, 93).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 1.31F, 0.88F),
                PartPose.offsetAndRotation(0.24F, 2F, 1.57F, 0.105F, 0F, 0.248F));
        p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(127, 93).mirror(false).addBox(-0.38F, 0F, -0.38F, 0.76F, 1.19F, 0.76F)
                        .texOffs(70, 107).mirror(false).addBox(-0.23F, 1.09F, -0.23F, 0.46F, 0.69F, 0.46F),
                PartPose.offsetAndRotation(0F, 1.19F, 0F, 0F, 0F, 0.45F));
        p_left_hand.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(132, 93).mirror(false).addBox(-0.47F, 0F, -0.47F, 0.94F, 1.83F, 0.94F)
                        .texOffs(75, 107).mirror(false).addBox(-0.26F, 1.71F, -0.26F, 0.52F, 0.56F, 0.52F),
                PartPose.offsetAndRotation(-0.4F, 0.62F, -1.92F, -0.55F, 0F, 0.15F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(200, 0).mirror().addBox(-2.24F, -2.08F, -2.32F, 4.48F, 4.34F, 4.63F)
                        .texOffs(235, 15).mirror().addBox(-2.09F, 1.74F, -2.17F, 4.18F, 3.3F, 4.33F)
                        .texOffs(223, 25).mirror().addBox(-1.72F, 4.34F, -1.79F, 3.44F, 3.3F, 3.58F)
                        .texOffs(233, 43).mirror().addBox(-1.49F, 1.74F, -2.54F, 2.99F, 3.13F, 1.04F),
                PartPose.offsetAndRotation(-6.36F, -6.95F, 0F, -0.54F, 0F, 0.16F));
        p_right_arm.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(0, 50).mirror().addBox(-2.2F, -0.26F, -2.39F, 4.41F, 0.43F, 4.63F),
                PartPose.offsetAndRotation(0F, 2.61F, 0F, 0.05F, 0F, -0.08F));
        p_right_arm.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(21, 50).mirror().addBox(-2.2F, -0.26F, -2.39F, 4.41F, 0.43F, 4.63F),
                PartPose.offsetAndRotation(0F, 3.47F, 0F, 0.05F, 0F, -0.08F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(209, 74).mirror().addBox(-1.39F, -0.69F, 1.04F, 2.78F, 1.56F, 1.56F)
                        .texOffs(0, 25).mirror().addBox(-1.94F, 0F, -2.02F, 3.88F, 3.91F, 4.03F)
                        .texOffs(125, 35).mirror().addBox(-1.42F, 3.21F, -1.49F, 2.84F, 3.91F, 2.99F),
                PartPose.offsetAndRotation(0F, 7.47F, 0.17F, -0.32F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(42, 50).mirror().addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 3.3F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(61, 50).mirror().addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 4.17F, 0F, -0.1F, 0F, -0.1F));
        p_right_forearm.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(80, 50).mirror().addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 5.04F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(99, 50).mirror().addBox(-1.94F, -0.43F, -2.02F, 3.88F, 0.78F, 4.03F),
                PartPose.offsetAndRotation(0F, 5.91F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(240, 25).mirror().addBox(-1.8F, -0.17F, -1.6F, 3.6F, 3.3F, 3.4F)
                        .texOffs(137, 93).mirror().addBox(-2F, -0.04F, -2.48F, 3.99F, 0.66F, 1.36F)
                        .texOffs(150, 93).mirror().addBox(-2F, 0.73F, -2.48F, 3.99F, 0.66F, 1.36F)
                        .texOffs(163, 93).mirror().addBox(-2F, 1.51F, -2.48F, 3.99F, 0.66F, 1.36F)
                        .texOffs(176, 93).mirror().addBox(-2F, 2.28F, -2.48F, 3.99F, 0.66F, 1.36F),
                PartPose.offsetAndRotation(0F, 6.77F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(220, 74).mirror().addBox(-0.52F, 0F, -1.68F, 1.04F, 0.99F, 2.48F),
                PartPose.offsetAndRotation(1.68F, 0.49F, -1.2F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(189, 93).mirror(false).addBox(-0.83F, -11.81F, -0.83F, 1.65F, 0.52F, 1.65F)
                        .texOffs(198, 93).mirror(false).addBox(-0.83F, -11.12F, -0.83F, 1.65F, 0.52F, 1.65F)
                        .texOffs(207, 93).mirror(false).addBox(-0.83F, -3.99F, -0.83F, 1.65F, 0.52F, 1.65F)
                        .texOffs(216, 93).mirror(false).addBox(-0.83F, -3.3F, -0.83F, 1.65F, 0.52F, 1.65F)
                        .texOffs(225, 93).mirror(false).addBox(-0.83F, -1.04F, -0.83F, 1.65F, 0.52F, 1.65F)
                        .texOffs(234, 93).mirror(false).addBox(-0.83F, 0F, -0.83F, 1.65F, 0.52F, 1.65F)
                        .texOffs(243, 93).mirror(false).addBox(-0.83F, 1.04F, -0.83F, 1.65F, 0.52F, 1.65F)
                        .texOffs(0, 97).mirror(false).addBox(-0.96F, -17.72F, -0.96F, 1.91F, 0.78F, 1.91F)
                        .texOffs(9, 97).mirror(false).addBox(-0.96F, -16.41F, -0.96F, 1.91F, 0.78F, 1.91F)
                        .texOffs(18, 97).mirror(false).addBox(-0.96F, -15.11F, -0.96F, 1.91F, 0.78F, 1.91F)
                        .texOffs(27, 97).mirror(false).addBox(-0.96F, -13.81F, -0.96F, 1.91F, 0.78F, 1.91F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.45F, 0F, 0F));
        p_weapon.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(221, 0).mirror(false).addBox(-0.61F, 0F, -0.61F, 1.22F, 7.82F, 1.22F),
                PartPose.offsetAndRotation(0.13F, -19.11F, 0F, 0.03F, 0F, 0.03F));
        p_weapon.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(143, 0).mirror(false).addBox(-0.61F, 0F, -0.61F, 1.22F, 8.34F, 1.22F),
                PartPose.offsetAndRotation(-0.13F, -11.64F, 0.09F, -0.03F, 0.4F, -0.03F));
        p_weapon.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(70, 0).mirror(false).addBox(-0.61F, 0F, -0.61F, 1.22F, 10.59F, 1.22F),
                PartPose.offsetAndRotation(0.13F, -3.65F, 0.17F, 0.03F, 0.8F, 0.03F));
        p_weapon.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(80, 107).mirror(false).addBox(-0.26F, -0.81F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(85, 107).mirror(false).addBox(-0.19F, -1.12F, -0.19F, 0.38F, 0.39F, 0.38F)
                        .texOffs(90, 107).mirror(false).addBox(-0.09F, -1.3F, -0.09F, 0.19F, 0.26F, 0.19F),
                PartPose.offsetAndRotation(0F, -17.28F, 0.87F, -1.4F, 0F, 0F));
        p_weapon.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(95, 107).mirror(false).addBox(-0.26F, -0.81F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(100, 107).mirror(false).addBox(-0.19F, -1.12F, -0.19F, 0.38F, 0.39F, 0.38F)
                        .texOffs(105, 107).mirror(false).addBox(-0.09F, -1.3F, -0.09F, 0.19F, 0.26F, 0.19F),
                PartPose.offsetAndRotation(0F, -15.98F, 0.87F, -1.4F, 0F, 0F));
        p_weapon.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(110, 107).mirror(false).addBox(-0.26F, -0.81F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(115, 107).mirror(false).addBox(-0.19F, -1.12F, -0.19F, 0.38F, 0.39F, 0.38F)
                        .texOffs(120, 107).mirror(false).addBox(-0.09F, -1.3F, -0.09F, 0.19F, 0.26F, 0.19F),
                PartPose.offsetAndRotation(0F, -14.68F, 0.87F, -1.4F, 0F, 0F));
        p_weapon.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(125, 107).mirror(false).addBox(-0.26F, -0.81F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(130, 107).mirror(false).addBox(-0.19F, -1.12F, -0.19F, 0.38F, 0.39F, 0.38F)
                        .texOffs(135, 107).mirror(false).addBox(-0.09F, -1.3F, -0.09F, 0.19F, 0.26F, 0.19F),
                PartPose.offsetAndRotation(0F, -13.37F, 0.87F, -1.4F, 0F, 0F));
        p_weapon.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(19, 25).mirror(false).addBox(-1.95F, -3.69F, -1.74F, 3.91F, 3.04F, 4.13F)
                        .texOffs(36, 97).mirror(false).addBox(-2.17F, -3.26F, -2.28F, 4.34F, 0.98F, 1.52F)
                        .texOffs(118, 50).mirror(false).addBox(-1.3F, -2.5F, -4.99F, 2.61F, 1.41F, 3.69F)
                        .texOffs(231, 74).mirror(false).addBox(-0.98F, -2.17F, -5.86F, 1.95F, 1.09F, 1.3F)
                        .texOffs(0, 63).mirror(false).addBox(-1.41F, -0.76F, -3.91F, 2.82F, 0.65F, 3.91F)
                        .texOffs(51, 97).mirror(false).addBox(0.6F, -2.5F, -2.17F, 1.19F, 1.09F, 0.65F)
                        .texOffs(140, 107).mirror(false).addBox(0.16F, -2.06F, -5.97F, 0.49F, 0.54F, 0.33F)
                        .texOffs(145, 107).mirror(false).addBox(0.87F, -1.19F, -5.43F, 0.43F, 0.87F, 0.54F)
                        .texOffs(150, 107).mirror(false).addBox(0.87F, -1.19F, -4.49F, 0.43F, 0.56F, 0.54F)
                        .texOffs(155, 107).mirror(false).addBox(0.87F, -1.19F, -3.55F, 0.43F, 0.72F, 0.54F)
                        .texOffs(160, 107).mirror(false).addBox(0.87F, -1.19F, -2.61F, 0.43F, 0.46F, 0.54F)
                        .texOffs(58, 97).mirror().addBox(-1.79F, -2.5F, -2.17F, 1.19F, 1.09F, 0.65F)
                        .texOffs(165, 107).mirror().addBox(-0.65F, -2.06F, -5.97F, 0.49F, 0.54F, 0.33F)
                        .texOffs(170, 107).mirror().addBox(-1.3F, -1.19F, -5.43F, 0.43F, 0.87F, 0.54F)
                        .texOffs(175, 107).mirror().addBox(-1.3F, -1.19F, -4.49F, 0.43F, 0.56F, 0.54F)
                        .texOffs(180, 107).mirror().addBox(-1.3F, -1.19F, -3.55F, 0.43F, 0.72F, 0.54F)
                        .texOffs(185, 107).mirror().addBox(-1.3F, -1.19F, -2.61F, 0.43F, 0.46F, 0.54F),
                PartPose.offsetAndRotation(0F, -18.76F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_staff_left_horn = p_weapon.addOrReplaceChild("staff_left_horn", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.65F, -21.71F, 0.52F, 0.3F, 0F, 1.3F));
        PartDefinition p_d137 = p_staff_left_horn.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(240, 74).mirror(false).addBox(-0.61F, -1.56F, -0.61F, 1.22F, 1.82F, 1.22F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d138 = p_d137.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(0, 79).mirror(false).addBox(-0.52F, -1.56F, -0.52F, 1.04F, 1.82F, 1.04F),
                PartPose.offsetAndRotation(0F, -1.43F, 0F, 0.3F, 0F, 0.6F));
        PartDefinition p_d139 = p_d138.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(65, 97).mirror(false).addBox(-0.39F, -1.48F, -0.39F, 0.78F, 1.74F, 0.78F),
                PartPose.offsetAndRotation(0F, -1.43F, 0F, 0.4F, 0F, 0.6F));
        p_d139.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(70, 97).mirror(false).addBox(-0.24F, -1.22F, -0.24F, 0.48F, 1.48F, 0.48F),
                PartPose.offsetAndRotation(0F, -1.35F, 0F, 0.4F, 0F, 0.5F));
        PartDefinition p_staff_right_horn = p_weapon.addOrReplaceChild("staff_right_horn", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.65F, -21.71F, 0.52F, 0.3F, 0F, -1.3F));
        PartDefinition p_d141 = p_staff_right_horn.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(9, 79).mirror().addBox(-0.61F, -1.56F, -0.61F, 1.22F, 1.82F, 1.22F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d142 = p_d141.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(18, 79).mirror().addBox(-0.52F, -1.56F, -0.52F, 1.04F, 1.82F, 1.04F),
                PartPose.offsetAndRotation(0F, -1.43F, 0F, 0.3F, 0F, -0.6F));
        PartDefinition p_d143 = p_d142.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(75, 97).mirror().addBox(-0.39F, -1.48F, -0.39F, 0.78F, 1.74F, 0.78F),
                PartPose.offsetAndRotation(0F, -1.43F, 0F, 0.4F, 0F, -0.6F));
        p_d143.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(80, 97).mirror().addBox(-0.24F, -1.22F, -0.24F, 0.48F, 1.48F, 0.48F),
                PartPose.offsetAndRotation(0F, -1.35F, 0F, 0.4F, 0F, -0.5F));
        PartDefinition p_staff_fetish = p_weapon.addOrReplaceChild("staff_fetish", CubeListBuilder.create()
                        .texOffs(27, 79).mirror(false).addBox(-0.91F, 0F, -0.13F, 0.26F, 2.95F, 0.26F)
                        .texOffs(190, 107).mirror(false).addBox(-1.26F, 1.56F, -0.48F, 0.96F, 0.65F, 0.96F)
                        .texOffs(195, 107).mirror(false).addBox(-1.26F, 2.43F, -0.48F, 0.96F, 0.65F, 0.96F)
                        .texOffs(200, 107).mirror(false).addBox(-1.26F, 3.3F, -0.48F, 0.96F, 0.65F, 0.96F)
                        .texOffs(15, 63).mirror(false).addBox(0.65F, 0F, -0.13F, 0.26F, 3.82F, 0.26F)
                        .texOffs(205, 107).mirror(false).addBox(0.3F, 2.43F, -0.48F, 0.96F, 0.65F, 0.96F)
                        .texOffs(210, 107).mirror(false).addBox(0.3F, 3.3F, -0.48F, 0.96F, 0.65F, 0.96F)
                        .texOffs(215, 107).mirror(false).addBox(0.3F, 4.17F, -0.48F, 0.96F, 0.65F, 0.96F),
                PartPose.offsetAndRotation(0F, -18.24F, -0.87F, 0F, 0F, 0F));
        p_staff_fetish.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(85, 97).mirror(false).addBox(-0.39F, 0F, -0.13F, 0.78F, 1.33F, 0.26F)
                        .texOffs(220, 107).mirror(false).addBox(-0.23F, 1.13F, -0.08F, 0.45F, 0.96F, 0.17F),
                PartPose.offsetAndRotation(-0.78F, 3.99F, 0F, 0F, 0F, 0F));
        p_staff_fetish.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(90, 97).mirror(false).addBox(-0.39F, 0F, -0.13F, 0.78F, 1.33F, 0.26F)
                        .texOffs(225, 107).mirror(false).addBox(-0.23F, 1.13F, -0.08F, 0.45F, 0.96F, 0.17F),
                PartPose.offsetAndRotation(0.78F, 4.86F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(230, 107).mirror(false).addBox(-0.39F, -0.39F, -0.39F, 0.78F, 0.78F, 0.78F),
                PartPose.offsetAndRotation(-3.9F, -7.59F, -4.95F, 0F, 0F, 0.81F));
        PartDefinition p_d148 = p_chest.addOrReplaceChild("d148", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.52F, -6.94F, -4.95F, 0F, 0F, 0.648F));
        p_d148.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(235, 107).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.61F, 0.89F, 0.61F)
                        .texOffs(240, 107).mirror(false).addBox(-0.18F, 0.74F, -0.18F, 0.36F, 0.74F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(245, 107).mirror(false).addBox(-0.39F, -0.39F, -0.39F, 0.78F, 0.78F, 0.78F),
                PartPose.offsetAndRotation(-2.89F, -6.37F, -4.95F, 0F, 0F, 0.486F));
        PartDefinition p_d151 = p_chest.addOrReplaceChild("d151", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.05F, -5.93F, -4.95F, 0F, 0F, 0.324F));
        p_d151.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(250, 107).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.61F, 0.89F, 0.61F)
                        .texOffs(0, 110).mirror(false).addBox(-0.18F, 0.74F, -0.18F, 0.36F, 0.74F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(5, 110).mirror(false).addBox(-0.39F, -0.39F, -0.39F, 0.78F, 0.78F, 0.78F),
                PartPose.offsetAndRotation(-1.07F, -5.65F, -4.95F, 0F, 0F, 0.162F));
        PartDefinition p_d154 = p_chest.addOrReplaceChild("d154", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.56F, -4.95F, 0F, 0F, 0F));
        p_d154.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(10, 110).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.61F, 0.89F, 0.61F)
                        .texOffs(15, 110).mirror(false).addBox(-0.18F, 0.74F, -0.18F, 0.36F, 0.74F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(20, 110).mirror(false).addBox(-0.39F, -0.39F, -0.39F, 0.78F, 0.78F, 0.78F),
                PartPose.offsetAndRotation(1.07F, -5.65F, -4.95F, 0F, 0F, -0.162F));
        PartDefinition p_d157 = p_chest.addOrReplaceChild("d157", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.05F, -5.93F, -4.95F, 0F, 0F, -0.324F));
        p_d157.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(25, 110).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.61F, 0.89F, 0.61F)
                        .texOffs(30, 110).mirror(false).addBox(-0.18F, 0.74F, -0.18F, 0.36F, 0.74F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(35, 110).mirror(false).addBox(-0.39F, -0.39F, -0.39F, 0.78F, 0.78F, 0.78F),
                PartPose.offsetAndRotation(2.89F, -6.37F, -4.95F, 0F, 0F, -0.486F));
        PartDefinition p_d160 = p_chest.addOrReplaceChild("d160", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.52F, -6.94F, -4.95F, 0F, 0F, -0.648F));
        p_d160.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(40, 110).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.61F, 0.89F, 0.61F)
                        .texOffs(45, 110).mirror(false).addBox(-0.18F, 0.74F, -0.18F, 0.36F, 0.74F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(50, 110).mirror(false).addBox(-0.39F, -0.39F, -0.39F, 0.78F, 0.78F, 0.78F),
                PartPose.offsetAndRotation(3.9F, -7.59F, -4.95F, 0F, 0F, -0.81F));
        p_chest.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(55, 110).mirror(false).addBox(0F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(0.43F, -4.69F, -4.65F, 0F, 0F, 0.2F));
        p_chest.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(66, 110).mirror(false).addBox(-3.3F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(-0.43F, -4.69F, -4.65F, 0F, 0F, -0.2F));
        p_chest.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(77, 110).mirror(false).addBox(0F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(0.43F, -3.56F, -3.6F, 0F, 0F, 0.2F));
        p_chest.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(88, 110).mirror(false).addBox(-3.3F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(-0.43F, -3.56F, -3.6F, 0F, 0F, -0.2F));
        p_chest.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(99, 110).mirror(false).addBox(0F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(0.43F, -2.43F, -3.6F, 0F, 0F, 0.2F));
        p_chest.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(110, 110).mirror(false).addBox(-3.3F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(-0.43F, -2.43F, -3.6F, 0F, 0F, -0.2F));
        p_chest.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(121, 110).mirror(false).addBox(0F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(0.43F, -1.3F, -3.6F, 0F, 0F, 0.2F));
        p_chest.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(132, 110).mirror(false).addBox(-3.3F, -0.22F, -0.17F, 3.3F, 0.43F, 0.43F),
                PartPose.offsetAndRotation(-0.43F, -1.3F, -3.6F, 0F, 0F, -0.2F));
        PartDefinition p_cape = p_chest.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(38, 25).mirror(false).addBox(-5.21F, 0F, -0.35F, 10.42F, 7.82F, 0.52F),
                PartPose.offsetAndRotation(0F, -8.68F, 3.82F, 0.12F, 0F, 0F));
        PartDefinition p_cape_2 = p_cape.addOrReplaceChild("cape_2", CubeListBuilder.create()
                        .texOffs(20, 63).mirror(false).addBox(-4.86F, 0F, -0.35F, 9.73F, 3.82F, 0.52F),
                PartPose.offsetAndRotation(0F, 7.64F, 0F, 0.08F, 0F, 0F));
        p_cape_2.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(32, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(95, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(-3.91F, 0.17F, 0.43F, 0.18F, 0F, 0.125F));
        p_cape_2.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(43, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(39, 79).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(-2.17F, 0.17F, 0.43F, 0.18F, 0F, 0.075F));
        p_cape_2.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(46, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(53, 79).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(-0.43F, 0.17F, 0.43F, 0.18F, 0F, 0.025F));
        p_cape_2.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(60, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(102, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(1.3F, 0.17F, 0.43F, 0.18F, 0F, -0.025F));
        p_cape_2.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(50, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(67, 79).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(3.04F, 0.17F, 0.43F, 0.18F, 0F, -0.075F));
        p_cape_2.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(74, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(81, 79).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(4.78F, 0.17F, 0.43F, 0.18F, 0F, -0.125F));
        p_cape_2.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(88, 79).mirror(false).addBox(-0.87F, 0F, -0.3F, 1.74F, 2.56F, 0.61F)
                        .texOffs(109, 97).mirror(false).addBox(-0.5F, 2.16F, -0.19F, 1.01F, 1.84F, 0.39F),
                PartPose.offsetAndRotation(-4.13F, 2.61F, 0.17F, 0.08F, 0F, 0.15F));
        p_cape_2.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(95, 79).mirror(false).addBox(-0.87F, 0F, -0.3F, 1.74F, 2.95F, 0.61F)
                        .texOffs(102, 79).mirror(false).addBox(-0.5F, 2.49F, -0.19F, 1.01F, 2.12F, 0.39F),
                PartPose.offsetAndRotation(-2.48F, 2.61F, 0.17F, 0.08F, 0F, 0.09F));
        p_cape_2.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(57, 63).mirror(false).addBox(-0.87F, 0F, -0.3F, 1.74F, 3.33F, 0.61F)
                        .texOffs(109, 79).mirror(false).addBox(-0.5F, 2.81F, -0.19F, 1.01F, 2.4F, 0.39F),
                PartPose.offsetAndRotation(-0.83F, 2.61F, 0.17F, 0.08F, 0F, 0.03F));
        p_cape_2.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(116, 79).mirror(false).addBox(-0.87F, 0F, -0.3F, 1.74F, 2.56F, 0.61F)
                        .texOffs(116, 97).mirror(false).addBox(-0.5F, 2.16F, -0.19F, 1.01F, 1.84F, 0.39F),
                PartPose.offsetAndRotation(0.83F, 2.61F, 0.17F, 0.08F, 0F, -0.03F));
        p_cape_2.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(123, 79).mirror(false).addBox(-0.87F, 0F, -0.3F, 1.74F, 2.95F, 0.61F)
                        .texOffs(130, 79).mirror(false).addBox(-0.5F, 2.49F, -0.19F, 1.01F, 2.12F, 0.39F),
                PartPose.offsetAndRotation(2.48F, 2.61F, 0.17F, 0.08F, 0F, -0.09F));
        p_cape_2.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(64, 63).mirror(false).addBox(-0.87F, 0F, -0.3F, 1.74F, 3.33F, 0.61F)
                        .texOffs(137, 79).mirror(false).addBox(-0.5F, 2.81F, -0.19F, 1.01F, 2.4F, 0.39F),
                PartPose.offsetAndRotation(4.13F, 2.61F, 0.17F, 0.08F, 0F, -0.15F));
        p_cape.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(144, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(123, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(-4.34F, 0F, 0.43F, 0.18F, 0F, 0.125F));
        p_cape.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(71, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(151, 79).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(-2.61F, 0F, 0.43F, 0.18F, 0F, 0.075F));
        p_cape.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(158, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(165, 79).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(-0.87F, 0F, 0.43F, 0.18F, 0F, 0.025F));
        p_cape.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(172, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(130, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(0.87F, 0F, 0.43F, 0.18F, 0F, -0.025F));
        p_cape.addOrReplaceChild("d187", CubeListBuilder.create()
                        .texOffs(78, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(179, 79).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(2.61F, 0F, 0.43F, 0.18F, 0F, -0.075F));
        p_cape.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(186, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(193, 79).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(4.34F, 0F, 0.43F, 0.18F, 0F, -0.125F));
        p_cape.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(200, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(207, 79).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(-3.91F, 2.26F, 0.43F, 0.18F, 0F, 0.125F));
        p_cape.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(214, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(137, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(-2.17F, 2.26F, 0.43F, 0.18F, 0F, 0.075F));
        p_cape.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(85, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(221, 79).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(-0.43F, 2.26F, 0.43F, 0.18F, 0F, 0.025F));
        p_cape.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(228, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(235, 79).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(1.3F, 2.26F, 0.43F, 0.18F, 0F, -0.025F));
        p_cape.addOrReplaceChild("d193", CubeListBuilder.create()
                        .texOffs(242, 79).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(144, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(3.04F, 2.26F, 0.43F, 0.18F, 0F, -0.075F));
        p_cape.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(92, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(249, 79).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(4.78F, 2.26F, 0.43F, 0.18F, 0F, -0.125F));
        p_cape.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(99, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(0, 84).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(-4.34F, 4.52F, 0.43F, 0.18F, 0F, 0.125F));
        p_cape.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(7, 84).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(14, 84).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(-2.61F, 4.52F, 0.43F, 0.18F, 0F, 0.075F));
        p_cape.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(21, 84).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(151, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(-0.87F, 4.52F, 0.43F, 0.18F, 0F, 0.025F));
        p_cape.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(106, 63).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 3.11F, 0.78F)
                        .texOffs(28, 84).mirror(false).addBox(-0.58F, 2.63F, -0.25F, 1.16F, 2.24F, 0.5F),
                PartPose.offsetAndRotation(0.87F, 4.52F, 0.43F, 0.18F, 0F, -0.025F));
        p_cape.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(35, 84).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.83F, 0.78F)
                        .texOffs(42, 84).mirror(false).addBox(-0.58F, 2.39F, -0.25F, 1.16F, 2.04F, 0.5F),
                PartPose.offsetAndRotation(2.61F, 4.52F, 0.43F, 0.18F, 0F, -0.075F));
        p_cape.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(49, 84).mirror(false).addBox(-1F, 0F, -0.39F, 2F, 2.56F, 0.78F)
                        .texOffs(158, 97).mirror(false).addBox(-0.58F, 2.16F, -0.25F, 1.16F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(4.34F, 4.52F, 0.43F, 0.18F, 0F, -0.125F));
        p_chest.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(113, 63).mirror(false).addBox(-1.04F, -2.15F, -0.52F, 2.08F, 2.15F, 1.04F)
                        .texOffs(165, 97).mirror(false).addBox(-0.6F, -3.36F, -0.33F, 1.21F, 1.54F, 0.67F),
                PartPose.offsetAndRotation(-2.24F, -6.86F, 0.52F, -1.05F, 0F, -2.6F));
        p_chest.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(124, 63).mirror(false).addBox(-1.04F, -2.56F, -0.52F, 2.08F, 2.56F, 1.04F)
                        .texOffs(172, 97).mirror(false).addBox(-0.6F, -3.99F, -0.33F, 1.21F, 1.84F, 0.67F),
                PartPose.offsetAndRotation(-3.59F, -7.31F, 0.52F, -1.05F, 0F, -2.167F));
        p_chest.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(135, 63).mirror(false).addBox(-1.04F, -2.15F, -0.52F, 2.08F, 2.15F, 1.04F)
                        .texOffs(179, 97).mirror(false).addBox(-0.6F, -3.36F, -0.33F, 1.21F, 1.54F, 0.67F),
                PartPose.offsetAndRotation(-4.28F, -7.92F, 0.52F, -1.05F, 0F, -1.733F));
        p_chest.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(146, 63).mirror(false).addBox(-1.04F, -2.56F, -0.52F, 2.08F, 2.56F, 1.04F)
                        .texOffs(186, 97).mirror(false).addBox(-0.6F, -3.99F, -0.33F, 1.21F, 1.84F, 0.67F),
                PartPose.offsetAndRotation(-4.18F, -8.57F, 0.52F, -1.05F, 0F, -1.3F));
        p_chest.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(157, 63).mirror(false).addBox(-1.04F, -2.15F, -0.52F, 2.08F, 2.15F, 1.04F)
                        .texOffs(193, 97).mirror(false).addBox(-0.6F, -3.36F, -0.33F, 1.21F, 1.54F, 0.67F),
                PartPose.offsetAndRotation(-3.31F, -9.15F, 0.52F, -1.05F, 0F, -0.867F));
        p_chest.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(168, 63).mirror(false).addBox(-1.04F, -2.56F, -0.52F, 2.08F, 2.56F, 1.04F)
                        .texOffs(200, 97).mirror(false).addBox(-0.6F, -3.99F, -0.33F, 1.21F, 1.84F, 0.67F),
                PartPose.offsetAndRotation(-1.82F, -9.54F, 0.52F, -1.05F, 0F, -0.433F));
        p_chest.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(179, 63).mirror(false).addBox(-1.04F, -2.15F, -0.52F, 2.08F, 2.15F, 1.04F)
                        .texOffs(207, 97).mirror(false).addBox(-0.6F, -3.36F, -0.33F, 1.21F, 1.54F, 0.67F),
                PartPose.offsetAndRotation(0F, -9.68F, 0.52F, -1.05F, 0F, 0F));
        p_chest.addOrReplaceChild("d208", CubeListBuilder.create()
                        .texOffs(190, 63).mirror(false).addBox(-1.04F, -2.56F, -0.52F, 2.08F, 2.56F, 1.04F)
                        .texOffs(214, 97).mirror(false).addBox(-0.6F, -3.99F, -0.33F, 1.21F, 1.84F, 0.67F),
                PartPose.offsetAndRotation(1.82F, -9.54F, 0.52F, -1.05F, 0F, 0.433F));
        p_chest.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(201, 63).mirror(false).addBox(-1.04F, -2.15F, -0.52F, 2.08F, 2.15F, 1.04F)
                        .texOffs(221, 97).mirror(false).addBox(-0.6F, -3.36F, -0.33F, 1.21F, 1.54F, 0.67F),
                PartPose.offsetAndRotation(3.31F, -9.15F, 0.52F, -1.05F, 0F, 0.867F));
        p_chest.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(212, 63).mirror(false).addBox(-1.04F, -2.56F, -0.52F, 2.08F, 2.56F, 1.04F)
                        .texOffs(228, 97).mirror(false).addBox(-0.6F, -3.99F, -0.33F, 1.21F, 1.84F, 0.67F),
                PartPose.offsetAndRotation(4.18F, -8.57F, 0.52F, -1.05F, 0F, 1.3F));
        p_chest.addOrReplaceChild("d211", CubeListBuilder.create()
                        .texOffs(223, 63).mirror(false).addBox(-1.04F, -2.15F, -0.52F, 2.08F, 2.15F, 1.04F)
                        .texOffs(235, 97).mirror(false).addBox(-0.6F, -3.36F, -0.33F, 1.21F, 1.54F, 0.67F),
                PartPose.offsetAndRotation(4.28F, -7.92F, 0.52F, -1.05F, 0F, 1.733F));
        p_chest.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(234, 63).mirror(false).addBox(-1.04F, -2.56F, -0.52F, 2.08F, 2.56F, 1.04F)
                        .texOffs(242, 97).mirror(false).addBox(-0.6F, -3.99F, -0.33F, 1.21F, 1.84F, 0.67F),
                PartPose.offsetAndRotation(3.59F, -7.31F, 0.52F, -1.05F, 0F, 2.167F));
        p_chest.addOrReplaceChild("d213", CubeListBuilder.create()
                        .texOffs(245, 63).mirror(false).addBox(-1.04F, -2.15F, -0.52F, 2.08F, 2.15F, 1.04F)
                        .texOffs(249, 97).mirror(false).addBox(-0.6F, -3.36F, -0.33F, 1.21F, 1.54F, 0.67F),
                PartPose.offsetAndRotation(2.24F, -6.86F, 0.52F, -1.05F, 0F, 2.6F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END orc_bonecaller
    }

    public static LayerDefinition createRiderLayer() {
        // GENERATED-START warg_rider (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(184, 0).mirror(false).addBox(-3.58F, -1.66F, -2.74F, 7.16F, 3.81F, 5.47F)
                        .texOffs(21, 15).mirror(false).addBox(-4.03F, -2.07F, -3.15F, 8.06F, 1.57F, 6.3F)
                        .texOffs(36, 88).mirror(false).addBox(-1.18F, -2.24F, -3.44F, 2.36F, 1.91F, 0.41F)
                        .texOffs(45, 88).mirror(false).addBox(-0.55F, -1.95F, -3.56F, 1.1F, 1.33F, 0.25F)
                        .texOffs(224, 97).mirror(false).addBox(-3.07F, -1.52F, -3.27F, 0.33F, 0.33F, 0.25F)
                        .texOffs(229, 97).mirror(false).addBox(-1.94F, -1.52F, -3.27F, 0.33F, 0.33F, 0.25F)
                        .texOffs(234, 97).mirror(false).addBox(1.77F, -1.52F, -3.27F, 0.33F, 0.33F, 0.25F)
                        .texOffs(239, 97).mirror(false).addBox(2.9F, -1.52F, -3.27F, 0.33F, 0.33F, 0.25F)
                        .texOffs(165, 67).mirror(false).addBox(1.83F, -1.28F, -4.06F, 1.66F, 1.82F, 1.08F)
                        .texOffs(52, 88).mirror(false).addBox(1.75F, -1.44F, -4.19F, 1.82F, 0.75F, 1.2F)
                        .texOffs(244, 97).mirror(false).addBox(2.49F, -0.7F, -4.31F, 0.33F, 0.37F, 0.25F)
                        .texOffs(174, 67).mirror(false).addBox(-4.25F, -1.28F, -4.06F, 1.41F, 1.82F, 1.08F)
                        .texOffs(61, 88).mirror(false).addBox(-4.33F, -1.44F, -4.19F, 1.57F, 0.75F, 1.2F)
                        .texOffs(249, 97).mirror(false).addBox(-3.71F, -0.7F, -4.31F, 0.33F, 0.37F, 0.25F),
                PartPose.offsetAndRotation(0F, 12.73F, 0.83F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(0, 101).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.75F, 0.5F)
                        .texOffs(5, 101).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(-1.49F, -0.5F, -3.4F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(10, 101).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.65F, 0.5F)
                        .texOffs(15, 101).mirror(false).addBox(-0.15F, 0.54F, -0.15F, 0.3F, 0.54F, 0.3F),
                PartPose.offsetAndRotation(-0.66F, -0.5F, -3.4F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(20, 101).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.75F, 0.5F)
                        .texOffs(25, 101).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(0.17F, -0.5F, -3.4F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(30, 101).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.65F, 0.5F)
                        .texOffs(35, 101).mirror(false).addBox(-0.15F, 0.54F, -0.15F, 0.3F, 0.54F, 0.3F),
                PartPose.offsetAndRotation(0.99F, -0.5F, -3.4F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(40, 101).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 0.75F, 0.5F)
                        .texOffs(45, 101).mirror(false).addBox(-0.15F, 0.62F, -0.15F, 0.3F, 0.62F, 0.3F),
                PartPose.offsetAndRotation(1.82F, -0.5F, -3.4F, 0F, 0F, 0F));
        PartDefinition p_front_flap = p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(50, 101).mirror(false).addBox(-1.49F, 1.49F, -0.62F, 0.5F, 0.5F, 0.41F)
                        .texOffs(55, 101).mirror(false).addBox(-0.17F, 2.65F, -0.62F, 0.5F, 0.5F, 0.41F)
                        .texOffs(60, 101).mirror(false).addBox(1.16F, 1.49F, -0.62F, 0.5F, 0.5F, 0.41F),
                PartPose.offsetAndRotation(0F, -0.33F, -2.98F, -0.05F, 0F, 0F));
        PartDefinition p_d5 = p_front_flap.addOrReplaceChild("d5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(157, 60).mirror(false).addBox(-0.64F, 0F, -0.29F, 1.28F, 3.93F, 0.58F)
                        .texOffs(70, 88).mirror(false).addBox(-0.64F, 3.81F, -0.38F, 1.28F, 1.79F, 0.75F)
                        .texOffs(65, 101).mirror(false).addBox(-0.52F, 5.52F, -0.23F, 0.37F, 0.98F, 0.46F)
                        .texOffs(70, 101).mirror(false).addBox(0.06F, 5.52F, -0.23F, 0.37F, 0.92F, 0.46F),
                PartPose.offsetAndRotation(-1.74F, 0F, -0.17F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(164, 60).mirror(false).addBox(-0.64F, 0F, -0.29F, 1.28F, 3.8F, 0.58F)
                        .texOffs(77, 88).mirror(false).addBox(-0.64F, 3.69F, -0.38F, 1.28F, 1.74F, 0.75F)
                        .texOffs(75, 101).mirror(false).addBox(-0.52F, 5.35F, -0.23F, 0.37F, 0.72F, 0.46F)
                        .texOffs(80, 101).mirror(false).addBox(0.06F, 5.35F, -0.23F, 0.37F, 0.69F, 0.46F),
                PartPose.offsetAndRotation(-0.58F, 0F, 0.17F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(171, 60).mirror(false).addBox(-0.64F, 0F, -0.29F, 1.28F, 3.4F, 0.58F)
                        .texOffs(84, 88).mirror(false).addBox(-0.64F, 3.3F, -0.38F, 1.28F, 1.55F, 0.75F)
                        .texOffs(85, 101).mirror(false).addBox(-0.52F, 4.77F, -0.23F, 0.37F, 0.93F, 0.46F)
                        .texOffs(90, 101).mirror(false).addBox(0.06F, 4.77F, -0.23F, 0.37F, 0.43F, 0.46F),
                PartPose.offsetAndRotation(0.58F, 0F, -0.17F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(9, 45).mirror(false).addBox(-0.64F, 0F, -0.29F, 1.28F, 4.03F, 0.58F)
                        .texOffs(91, 88).mirror(false).addBox(-0.64F, 3.92F, -0.38F, 1.28F, 1.84F, 0.75F)
                        .texOffs(95, 101).mirror(false).addBox(-0.52F, 5.68F, -0.23F, 0.37F, 0.97F, 0.46F)
                        .texOffs(100, 101).mirror(false).addBox(0.06F, 5.68F, -0.23F, 0.37F, 0.68F, 0.46F),
                PartPose.offsetAndRotation(1.74F, 0F, 0.17F, 0F, 0F, 0F));
        PartDefinition p_back_flap = p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.33F, 2.98F, 0.08F, 0F, 0F));
        p_back_flap.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(183, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(98, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(-2.24F, 0F, -0.33F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(190, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(105, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(-0.75F, 0F, -0.33F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(197, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(112, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(0.75F, 0F, -0.33F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(204, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(119, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(2.24F, 0F, -0.33F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(211, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(126, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(-2.24F, 1.49F, -0.08F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(218, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(133, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(-0.75F, 1.49F, -0.08F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(225, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(140, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(0.75F, 1.49F, -0.08F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(232, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(147, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(2.24F, 1.49F, -0.08F, 0.12F, 0F, -0.105F));
        p_back_flap.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(239, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(154, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(-2.24F, 2.98F, 0.17F, 0.12F, 0F, 0.105F));
        p_back_flap.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(246, 67).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(161, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(-0.75F, 2.98F, 0.17F, 0.12F, 0F, 0.035F));
        p_back_flap.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(0, 73).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(168, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(0.75F, 2.98F, 0.17F, 0.12F, 0F, -0.035F));
        p_back_flap.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(7, 73).mirror(false).addBox(-0.87F, 0F, -0.37F, 1.74F, 2.23F, 0.75F)
                        .texOffs(175, 88).mirror(false).addBox(-0.5F, 1.88F, -0.24F, 1.01F, 1.6F, 0.48F),
                PartPose.offsetAndRotation(2.24F, 2.98F, 0.17F, 0.12F, 0F, -0.105F));
        p_hips.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(16, 45).mirror(false).addBox(-0.37F, 0F, -1.08F, 0.75F, 2.65F, 2.16F)
                        .texOffs(14, 73).mirror(false).addBox(-0.22F, 2.24F, -0.69F, 0.43F, 1.91F, 1.38F),
                PartPose.offsetAndRotation(3.66F, -0.66F, -1.82F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(25, 45).mirror(false).addBox(-0.37F, 0F, -1.08F, 0.75F, 2.65F, 2.16F)
                        .texOffs(21, 73).mirror(false).addBox(-0.22F, 2.24F, -0.69F, 0.43F, 1.91F, 1.38F),
                PartPose.offsetAndRotation(3.66F, -0.66F, 0F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(34, 45).mirror(false).addBox(-0.37F, 0F, -1.08F, 0.75F, 2.65F, 2.16F)
                        .texOffs(28, 73).mirror(false).addBox(-0.22F, 2.24F, -0.69F, 0.43F, 1.91F, 1.38F),
                PartPose.offsetAndRotation(3.66F, -0.66F, 1.82F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(43, 45).mirror(false).addBox(-0.37F, 0F, -1.08F, 0.75F, 2.65F, 2.16F)
                        .texOffs(35, 73).mirror(false).addBox(-0.22F, 2.24F, -0.69F, 0.43F, 1.91F, 1.38F),
                PartPose.offsetAndRotation(-3.66F, -0.66F, -1.82F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(52, 45).mirror(false).addBox(-0.37F, 0F, -1.08F, 0.75F, 2.65F, 2.16F)
                        .texOffs(42, 73).mirror(false).addBox(-0.22F, 2.24F, -0.69F, 0.43F, 1.91F, 1.38F),
                PartPose.offsetAndRotation(-3.66F, -0.66F, 0F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(61, 45).mirror(false).addBox(-0.37F, 0F, -1.08F, 0.75F, 2.65F, 2.16F)
                        .texOffs(49, 73).mirror(false).addBox(-0.22F, 2.24F, -0.69F, 0.43F, 1.91F, 1.38F),
                PartPose.offsetAndRotation(-3.66F, -0.66F, 1.82F, 0F, 0F, 0.16F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(54, 15).mirror(false).addBox(-2.16F, -0.66F, -2.24F, 4.31F, 3.15F, 4.48F)
                        .texOffs(50, 26).mirror(false).addBox(-1.66F, 1.82F, -1.82F, 3.32F, 3.15F, 3.65F)
                        .texOffs(67, 26).mirror(false).addBox(-2.24F, -0.58F, -2.32F, 4.48F, 2.32F, 4.64F)
                        .texOffs(56, 73).mirror(false).addBox(-1.41F, 1.82F, -2.49F, 2.65F, 2.49F, 0.83F),
                PartPose.offsetAndRotation(2.31F, 1.33F, 0F, -0.32F, 0F, -0.07F));
        p_left_thigh.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(105, 101).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.41F, 0.95F, 0.5F)
                        .texOffs(112, 101).mirror(false).addBox(-0.41F, 0.81F, -0.16F, 0.82F, 0.69F, 0.32F),
                PartPose.offsetAndRotation(-1.41F, 1.33F, -2.16F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(182, 88).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.5F, 0.95F, 1.41F)
                        .texOffs(117, 101).mirror(false).addBox(-0.14F, 0.81F, -0.45F, 0.29F, 0.69F, 0.9F),
                PartPose.offsetAndRotation(2.16F, 1.33F, -1.41F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(189, 88).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.41F, 1.38F, 0.5F)
                        .texOffs(122, 101).mirror(false).addBox(-0.41F, 1.16F, -0.16F, 0.82F, 0.99F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.33F, -2.16F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(65, 73).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.5F, 1.38F, 1.41F)
                        .texOffs(127, 101).mirror(false).addBox(-0.14F, 1.16F, -0.45F, 0.29F, 0.99F, 0.9F),
                PartPose.offsetAndRotation(2.16F, 1.33F, 0F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(132, 101).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.41F, 0.95F, 0.5F)
                        .texOffs(139, 101).mirror(false).addBox(-0.41F, 0.81F, -0.16F, 0.82F, 0.69F, 0.32F),
                PartPose.offsetAndRotation(1.41F, 1.33F, -2.16F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(196, 88).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.5F, 0.95F, 1.41F)
                        .texOffs(144, 101).mirror(false).addBox(-0.14F, 0.81F, -0.45F, 0.29F, 0.69F, 0.9F),
                PartPose.offsetAndRotation(2.16F, 1.33F, 1.41F, 0F, 0F, -0.08F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(49, 36).mirror(false).addBox(-1.66F, 0F, -1.74F, 3.32F, 2.74F, 3.48F)
                        .texOffs(70, 45).mirror(false).addBox(-1.33F, 2.07F, -1.33F, 2.65F, 2.74F, 2.65F)
                        .texOffs(178, 60).mirror(false).addBox(-1.24F, 0.33F, 0.99F, 2.49F, 2.16F, 1.08F)
                        .texOffs(203, 88).mirror(false).addBox(-1.49F, -1.08F, -2.24F, 2.98F, 1.82F, 0.83F)
                        .texOffs(212, 88).mirror(false).addBox(-0.5F, -0.83F, -2.65F, 0.99F, 1.24F, 0.58F),
                PartPose.offsetAndRotation(0F, 4.89F, -0.17F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(189, 60).mirror(false).addBox(-1.74F, -0.33F, -1.82F, 3.48F, 0.62F, 3.65F),
                PartPose.offsetAndRotation(0F, 1.57F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(206, 60).mirror(false).addBox(-1.67F, -0.33F, -1.76F, 3.35F, 0.62F, 3.51F),
                PartPose.offsetAndRotation(0F, 2.28F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(223, 60).mirror(false).addBox(-1.61F, -0.33F, -1.69F, 3.22F, 0.62F, 3.38F),
                PartPose.offsetAndRotation(0F, 2.98F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(240, 60).mirror(false).addBox(-1.54F, -0.33F, -1.62F, 3.08F, 0.62F, 3.25F),
                PartPose.offsetAndRotation(0F, 3.69F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(83, 45).mirror(false).addBox(-1.67F, 0F, -2.16F, 3.34F, 1.49F, 3.61F)
                        .texOffs(0, 67).mirror(false).addBox(-1.94F, 0.42F, -3.19F, 0.9F, 1.07F, 2.4F)
                        .texOffs(149, 101).mirror(false).addBox(-1.71F, 0.87F, -3.72F, 0.44F, 0.63F, 0.66F)
                        .texOffs(9, 67).mirror(false).addBox(-0.94F, 0.42F, -3.4F, 0.9F, 1.07F, 2.4F)
                        .texOffs(154, 101).mirror(false).addBox(-0.72F, 0.87F, -3.93F, 0.44F, 0.63F, 0.66F)
                        .texOffs(18, 67).mirror(false).addBox(0.05F, 0.42F, -3.4F, 0.9F, 1.07F, 2.4F)
                        .texOffs(159, 101).mirror(false).addBox(0.28F, 0.87F, -3.93F, 0.44F, 0.63F, 0.66F)
                        .texOffs(27, 67).mirror(false).addBox(1.04F, 0.42F, -3.19F, 0.9F, 1.07F, 2.4F)
                        .texOffs(164, 101).mirror(false).addBox(1.27F, 0.87F, -3.72F, 0.44F, 0.63F, 0.66F)
                        .texOffs(72, 73).mirror(false).addBox(-1.82F, 0.17F, -0.99F, 3.65F, 0.58F, 2.16F),
                PartPose.offsetAndRotation(0F, 4.14F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(75, 15).mirror().addBox(-2.16F, -0.66F, -2.24F, 4.31F, 3.15F, 4.48F)
                        .texOffs(88, 26).mirror().addBox(-1.66F, 1.82F, -1.82F, 3.32F, 3.15F, 3.65F)
                        .texOffs(105, 26).mirror().addBox(-2.24F, -0.58F, -2.32F, 4.48F, 2.32F, 4.64F)
                        .texOffs(87, 73).mirror().addBox(-1.24F, 1.82F, -2.49F, 2.65F, 2.49F, 0.83F),
                PartPose.offsetAndRotation(-2.31F, 1.33F, 0F, -0.32F, 0F, 0.07F));
        p_right_thigh.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(169, 101).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.41F, 0.95F, 0.5F)
                        .texOffs(176, 101).mirror(false).addBox(-0.41F, 0.81F, -0.16F, 0.82F, 0.69F, 0.32F),
                PartPose.offsetAndRotation(-1.41F, 1.33F, -2.16F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(217, 88).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.5F, 0.95F, 1.41F)
                        .texOffs(181, 101).mirror(false).addBox(-0.14F, 0.81F, -0.45F, 0.29F, 0.69F, 0.9F),
                PartPose.offsetAndRotation(-2.16F, 1.33F, -1.41F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(224, 88).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.41F, 1.38F, 0.5F)
                        .texOffs(186, 101).mirror(false).addBox(-0.41F, 1.16F, -0.16F, 0.82F, 0.99F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.33F, -2.16F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(96, 73).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.5F, 1.38F, 1.41F)
                        .texOffs(191, 101).mirror(false).addBox(-0.14F, 1.16F, -0.45F, 0.29F, 0.99F, 0.9F),
                PartPose.offsetAndRotation(-2.16F, 1.33F, 0F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(196, 101).mirror(false).addBox(-0.7F, 0F, -0.25F, 1.41F, 0.95F, 0.5F)
                        .texOffs(203, 101).mirror(false).addBox(-0.41F, 0.81F, -0.16F, 0.82F, 0.69F, 0.32F),
                PartPose.offsetAndRotation(1.41F, 1.33F, -2.16F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(231, 88).mirror(false).addBox(-0.25F, 0F, -0.7F, 0.5F, 0.95F, 1.41F)
                        .texOffs(208, 101).mirror(false).addBox(-0.14F, 0.81F, -0.45F, 0.29F, 0.69F, 0.9F),
                PartPose.offsetAndRotation(-2.16F, 1.33F, 1.41F, 0F, 0F, 0.08F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(66, 36).mirror().addBox(-1.66F, 0F, -1.74F, 3.32F, 2.74F, 3.48F)
                        .texOffs(100, 45).mirror().addBox(-1.33F, 2.07F, -1.33F, 2.65F, 2.74F, 2.65F)
                        .texOffs(36, 67).mirror().addBox(-1.24F, 0.33F, 0.99F, 2.49F, 2.16F, 1.08F)
                        .texOffs(238, 88).mirror().addBox(-1.49F, -1.08F, -2.24F, 2.98F, 1.82F, 0.83F)
                        .texOffs(247, 88).mirror().addBox(-0.5F, -0.83F, -2.65F, 0.99F, 1.24F, 0.58F),
                PartPose.offsetAndRotation(0F, 4.89F, -0.17F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(47, 67).mirror().addBox(-1.74F, -0.33F, -1.82F, 3.48F, 0.62F, 3.65F),
                PartPose.offsetAndRotation(0F, 1.57F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(64, 67).mirror().addBox(-1.67F, -0.33F, -1.76F, 3.35F, 0.62F, 3.51F),
                PartPose.offsetAndRotation(0F, 2.28F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(81, 67).mirror().addBox(-1.61F, -0.33F, -1.69F, 3.22F, 0.62F, 3.38F),
                PartPose.offsetAndRotation(0F, 2.98F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(98, 67).mirror().addBox(-1.54F, -0.33F, -1.62F, 3.08F, 0.62F, 3.25F),
                PartPose.offsetAndRotation(0F, 3.69F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(113, 45).mirror().addBox(-1.67F, 0F, -2.16F, 3.34F, 1.49F, 3.61F)
                        .texOffs(115, 67).mirror().addBox(-1.94F, 0.42F, -3.19F, 0.9F, 1.07F, 2.4F)
                        .texOffs(213, 101).mirror().addBox(-1.71F, 0.87F, -3.72F, 0.44F, 0.63F, 0.66F)
                        .texOffs(124, 67).mirror().addBox(-0.94F, 0.42F, -3.4F, 0.9F, 1.07F, 2.4F)
                        .texOffs(218, 101).mirror().addBox(-0.72F, 0.87F, -3.93F, 0.44F, 0.63F, 0.66F)
                        .texOffs(133, 67).mirror().addBox(0.05F, 0.42F, -3.4F, 0.9F, 1.07F, 2.4F)
                        .texOffs(223, 101).mirror().addBox(0.28F, 0.87F, -3.93F, 0.44F, 0.63F, 0.66F)
                        .texOffs(142, 67).mirror().addBox(1.04F, 0.42F, -3.19F, 0.9F, 1.07F, 2.4F)
                        .texOffs(228, 101).mirror().addBox(1.27F, 0.87F, -3.72F, 0.44F, 0.63F, 0.66F)
                        .texOffs(103, 73).mirror().addBox(-1.82F, 0.17F, -0.99F, 3.65F, 0.58F, 2.16F),
                PartPose.offsetAndRotation(0F, 4.14F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-4.03F, -5.97F, -3.15F, 8.06F, 6.47F, 6.3F)
                        .texOffs(126, 26).mirror(false).addBox(-3.13F, -5.31F, -3.9F, 6.27F, 5.31F, 1.16F)
                        .texOffs(130, 45).mirror(false).addBox(-2.54F, -3.81F, -4.48F, 5.07F, 3.65F, 1.16F)
                        .texOffs(233, 101).mirror(false).addBox(-0.29F, -1.99F, -4.64F, 0.58F, 0.58F, 0.33F)
                        .texOffs(96, 15).mirror(false).addBox(3.43F, -4.64F, -2.16F, 1.04F, 3.65F, 4.31F)
                        .texOffs(111, 15).mirror().addBox(-4.48F, -4.64F, -2.16F, 1.04F, 3.65F, 4.31F),
                PartPose.offsetAndRotation(0F, -1.33F, 0.17F, 0.32F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(33, 0).mirror(false).addBox(-5.67F, -7.63F, -3.48F, 11.34F, 4.97F, 7.13F)
                        .texOffs(103, 0).mirror(false).addBox(-4.77F, -2.98F, -3.32F, 9.55F, 3.48F, 6.63F)
                        .texOffs(118, 73).mirror(false).addBox(4.18F, -3.15F, -2.98F, 1.19F, 0.75F, 2.65F)
                        .texOffs(129, 73).mirror(false).addBox(4.18F, -2.07F, -2.65F, 1.19F, 0.75F, 2.65F)
                        .texOffs(140, 73).mirror(false).addBox(4.18F, -0.99F, -2.32F, 1.19F, 0.75F, 2.65F)
                        .texOffs(151, 73).mirror().addBox(-5.37F, -3.15F, -2.98F, 1.19F, 0.75F, 2.65F)
                        .texOffs(162, 73).mirror().addBox(-5.37F, -2.07F, -2.65F, 1.19F, 0.75F, 2.65F)
                        .texOffs(173, 73).mirror().addBox(-5.37F, -0.99F, -2.32F, 1.19F, 0.75F, 2.65F)
                        .texOffs(145, 26).mirror(false).addBox(-2.54F, -9.62F, -1.82F, 5.07F, 2.32F, 4.97F)
                        .texOffs(147, 45).mirror(false).addBox(-5.47F, -4.97F, 3.15F, 10.94F, 4.97F, 0.75F),
                PartPose.offsetAndRotation(0F, -5.47F, 0F, 0.1F, 0F, 0F));
        p_chest.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(172, 45).mirror(false).addBox(0F, 0F, -0.83F, 4.63F, 3.32F, 1.16F)
                        .texOffs(238, 101).mirror(false).addBox(2.69F, 2.32F, -0.95F, 0.66F, 0.58F, 0.33F)
                        .texOffs(243, 101).mirror(false).addBox(0.25F, 3.23F, -0.66F, 4.18F, 0.33F, 0.66F),
                PartPose.offsetAndRotation(0.17F, -7.13F, -3.48F, 0.05F, -0.1F, 0F));
        p_chest.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(187, 45).mirror(false).addBox(0F, 0F, -0.33F, 4.63F, 4.48F, 0.99F),
                PartPose.offsetAndRotation(0.33F, -7.29F, 3.48F, 0F, 0.12F, 0F));
        p_chest.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(83, 36).mirror(false).addBox(0F, -1.16F, -2.49F, 4.18F, 1.99F, 4.97F),
                PartPose.offsetAndRotation(1.33F, -7.79F, 0.33F, 0F, 0F, 0.32F));
        p_chest.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(200, 45).mirror().addBox(-4.63F, 0F, -0.83F, 4.63F, 3.32F, 1.16F)
                        .texOffs(0, 104).mirror().addBox(-3.35F, 2.32F, -0.95F, 0.66F, 0.58F, 0.33F)
                        .texOffs(5, 104).mirror().addBox(-4.43F, 3.23F, -0.66F, 4.18F, 0.33F, 0.66F),
                PartPose.offsetAndRotation(-0.17F, -7.13F, -3.48F, 0.05F, 0.1F, 0F));
        p_chest.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(215, 45).mirror().addBox(-4.63F, 0F, -0.33F, 4.63F, 4.48F, 0.99F),
                PartPose.offsetAndRotation(-0.33F, -7.29F, 3.48F, 0F, -0.12F, 0F));
        p_chest.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(104, 36).mirror().addBox(-4.18F, -1.16F, -2.49F, 4.18F, 1.99F, 4.97F),
                PartPose.offsetAndRotation(-1.33F, -7.79F, 0.33F, 0F, 0F, -0.32F));
        p_chest.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(0, 93).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.16F, 1.16F, 0.83F),
                PartPose.offsetAndRotation(0F, -8.45F, 3.9F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(7, 93).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.16F, 1.16F, 0.83F),
                PartPose.offsetAndRotation(0F, -6.63F, 4.23F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(14, 93).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.16F, 1.16F, 0.83F),
                PartPose.offsetAndRotation(0F, -4.81F, 4.23F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(21, 93).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.16F, 1.16F, 0.83F),
                PartPose.offsetAndRotation(0F, -2.98F, 3.9F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(28, 93).mirror(false).addBox(-0.58F, -0.58F, -0.33F, 1.16F, 1.16F, 0.83F),
                PartPose.offsetAndRotation(0F, -1.16F, 3.9F, -0.3F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(168, 26).mirror(false).addBox(-2.65F, -2.16F, -2.65F, 5.31F, 2.82F, 4.48F),
                PartPose.offsetAndRotation(0F, -8.12F, -2.49F, -0.16F, 0F, 0F));
        p_neck.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(184, 73).mirror(false).addBox(-0.5F, 0F, -0.41F, 0.99F, 2.82F, 0.99F),
                PartPose.offsetAndRotation(1.82F, -1.99F, -2.49F, 0F, 0F, -0.25F));
        p_neck.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(189, 73).mirror().addBox(-0.5F, 0F, -0.41F, 0.99F, 2.82F, 0.99F),
                PartPose.offsetAndRotation(-1.82F, -1.99F, -2.49F, 0F, 0F, 0.25F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 0).mirror(false).addBox(-3.15F, -5.8F, -3.32F, 6.3F, 4.48F, 6.13F)
                        .texOffs(228, 45).mirror(false).addBox(-2.57F, -6.38F, -2.65F, 5.14F, 0.83F, 4.81F)
                        .texOffs(0, 53).mirror(false).addBox(-2.65F, -2.16F, -3.81F, 5.31F, 1.57F, 3.65F)
                        .texOffs(194, 73).mirror(false).addBox(-2.32F, -0.91F, -3.65F, 4.64F, 0.5F, 2.82F)
                        .texOffs(21, 53).mirror(false).addBox(2.82F, -2.65F, -2.49F, 0.75F, 2.82F, 2.82F)
                        .texOffs(30, 53).mirror().addBox(-3.56F, -2.65F, -2.49F, 0.75F, 2.82F, 2.82F),
                PartPose.offsetAndRotation(0F, -1.82F, -1.33F, -0.26F, 0F, 0F));
        PartDefinition p_d61 = p_head.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(35, 93).mirror(false).addBox(-0.99F, -0.66F, -0.25F, 1.99F, 1.41F, 0.83F)
                        .texOffs(18, 104).mirror(false).addBox(-0.66F, -0.37F, -0.54F, 1.33F, 0.75F, 0.5F)
                        .texOffs(25, 104).mirror(false).addBox(-0.16F, -0.37F, -0.62F, 0.32F, 0.75F, 0.25F),
                PartPose.offsetAndRotation(1.57F, -3.56F, -3.4F, 0F, -0.16F, -0.26F));
        p_d61.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(30, 104).mirror(false).addBox(-0.78F, 0F, -0.53F, 1.56F, 0.98F, 0.9F),
                PartPose.offsetAndRotation(0F, -0.49F, -0.29F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(42, 93).mirror(false).addBox(-1.24F, -0.62F, -0.79F, 2.49F, 0.83F, 1.57F)
                        .texOffs(53, 93).mirror(false).addBox(-0.75F, -1.04F, -0.33F, 1.66F, 0.58F, 1.24F),
                PartPose.offsetAndRotation(1.57F, -4.17F, -3.48F, 0.12F, -0.16F, -0.36F));
        p_head.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(211, 73).mirror(false).addBox(-1.08F, -0.5F, -0.41F, 1.99F, 1.08F, 1.33F),
                PartPose.offsetAndRotation(2.24F, -2.4F, -3.48F, 0.1F, -0.4F, 0.2F));
        p_head.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(62, 93).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.33F, 1.16F, 0.33F),
                PartPose.offsetAndRotation(0.91F, -1.99F, -3.9F, 0F, 0F, -0.25F));
        p_head.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(37, 104).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 0.4F, 0.46F)
                        .texOffs(42, 104).mirror(false).addBox(-0.14F, 0.33F, -0.14F, 0.27F, 0.33F, 0.27F),
                PartPose.offsetAndRotation(0.41F, -0.75F, -3.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(47, 104).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 0.32F, 0.46F)
                        .texOffs(52, 104).mirror(false).addBox(-0.14F, 0.27F, -0.14F, 0.27F, 0.27F, 0.27F),
                PartPose.offsetAndRotation(1.08F, -0.75F, -3.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(57, 104).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 0.25F, 0.46F)
                        .texOffs(62, 104).mirror(false).addBox(-0.14F, 0.21F, -0.14F, 0.27F, 0.21F, 0.27F),
                PartPose.offsetAndRotation(1.74F, -0.75F, -3.65F, 0F, 0F, 0F));
        PartDefinition p_d68 = p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(67, 93).mirror().addBox(-0.99F, -0.66F, -0.25F, 1.99F, 1.41F, 0.83F)
                        .texOffs(67, 104).mirror().addBox(-0.66F, -0.37F, -0.54F, 1.33F, 0.75F, 0.5F)
                        .texOffs(74, 104).mirror().addBox(-0.16F, -0.37F, -0.62F, 0.32F, 0.75F, 0.25F),
                PartPose.offsetAndRotation(-1.57F, -3.56F, -3.4F, 0F, 0.16F, 0.26F));
        p_d68.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(79, 104).mirror(false).addBox(-0.78F, 0F, -0.53F, 1.56F, 0.98F, 0.9F),
                PartPose.offsetAndRotation(0F, -0.49F, -0.29F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(74, 93).mirror().addBox(-1.24F, -0.62F, -0.79F, 2.49F, 0.83F, 1.57F)
                        .texOffs(85, 93).mirror().addBox(-0.75F, -1.04F, -0.33F, 1.66F, 0.58F, 1.24F),
                PartPose.offsetAndRotation(-1.57F, -4.17F, -3.48F, 0.12F, 0.16F, 0.36F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(220, 73).mirror().addBox(-0.91F, -0.5F, -0.41F, 1.99F, 1.08F, 1.33F),
                PartPose.offsetAndRotation(-2.24F, -2.4F, -3.48F, 0.1F, 0.4F, -0.2F));
        p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(94, 93).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.33F, 1.16F, 0.33F),
                PartPose.offsetAndRotation(-0.91F, -1.99F, -3.9F, 0F, 0F, 0.25F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(86, 104).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 0.4F, 0.46F)
                        .texOffs(91, 104).mirror(false).addBox(-0.14F, 0.33F, -0.14F, 0.27F, 0.33F, 0.27F),
                PartPose.offsetAndRotation(-0.41F, -0.75F, -3.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(96, 104).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 0.32F, 0.46F)
                        .texOffs(101, 104).mirror(false).addBox(-0.14F, 0.27F, -0.14F, 0.27F, 0.27F, 0.27F),
                PartPose.offsetAndRotation(-1.08F, -0.75F, -3.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(106, 104).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 0.25F, 0.46F)
                        .texOffs(111, 104).mirror(false).addBox(-0.14F, 0.21F, -0.14F, 0.27F, 0.21F, 0.27F),
                PartPose.offsetAndRotation(-1.74F, -0.75F, -3.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(99, 93).mirror(false).addBox(-0.66F, 0F, -0.75F, 1.33F, 1.49F, 0.99F)
                        .texOffs(106, 93).mirror(false).addBox(-1.24F, 0.83F, -0.99F, 2.49F, 0.99F, 1.33F)
                        .texOffs(116, 104).mirror(false).addBox(-0.83F, 0.17F, -0.87F, 1.66F, 0.33F, 0.5F)
                        .texOffs(123, 104).mirror(false).addBox(0.29F, 1.24F, -1.12F, 0.58F, 0.41F, 0.33F)
                        .texOffs(128, 104).mirror().addBox(-0.87F, 1.24F, -1.12F, 0.58F, 0.41F, 0.33F),
                PartPose.offsetAndRotation(0F, -3.65F, -3.4F, -0.14F, 0F, 0F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(133, 104).mirror(false).addBox(-0.5F, 0.41F, 0.99F, 0.99F, 0.91F, 0.41F)
                        .texOffs(138, 104).mirror(false).addBox(-0.5F, 0.5F, 1.74F, 0.99F, 0.66F, 0.33F),
                PartPose.offsetAndRotation(3.15F, -3.81F, -0.33F, 0.15F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(229, 73).mirror(false).addBox(-0.29F, -0.5F, 0F, 0.58F, 0.99F, 2.7F)
                        .texOffs(117, 93).mirror(false).addBox(0.25F, -0.25F, 0.33F, 0.17F, 0.5F, 1.57F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, -0.25F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(238, 73).mirror(false).addBox(-0.29F, -0.5F, 0F, 0.58F, 0.99F, 2.85F)
                        .texOffs(124, 93).mirror(false).addBox(0.25F, -0.25F, 0.33F, 0.17F, 0.5F, 1.66F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(247, 73).mirror(false).addBox(-0.29F, -0.5F, 0F, 0.58F, 0.99F, 2.11F)
                        .texOffs(131, 93).mirror(false).addBox(0.25F, -0.25F, 0.33F, 0.17F, 0.5F, 1.24F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(143, 104).mirror().addBox(-0.5F, 0.41F, 0.99F, 0.99F, 0.91F, 0.41F)
                        .texOffs(148, 104).mirror().addBox(-0.5F, 0.5F, 1.74F, 0.99F, 0.66F, 0.33F),
                PartPose.offsetAndRotation(-3.15F, -3.81F, -0.33F, 0.15F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(0, 78).mirror().addBox(-0.29F, -0.5F, 0F, 0.58F, 0.99F, 2.7F)
                        .texOffs(138, 93).mirror().addBox(-0.41F, -0.25F, 0.33F, 0.17F, 0.5F, 1.57F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, -0.25F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(9, 78).mirror().addBox(-0.29F, -0.5F, 0F, 0.58F, 0.99F, 2.85F)
                        .texOffs(145, 93).mirror().addBox(-0.41F, -0.25F, 0.33F, 0.17F, 0.5F, 1.66F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(18, 78).mirror().addBox(-0.29F, -0.5F, 0F, 0.58F, 0.99F, 2.11F)
                        .texOffs(152, 93).mirror().addBox(-0.41F, -0.25F, 0.33F, 0.17F, 0.5F, 1.24F),
                PartPose.offsetAndRotation(0F, 0.08F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(39, 53).mirror(false).addBox(-3.07F, 0.25F, -2.16F, 6.13F, 1.99F, 3.15F)
                        .texOffs(27, 78).mirror(false).addBox(-2.57F, 0.33F, -3.65F, 5.14F, 1.82F, 1.82F)
                        .texOffs(159, 93).mirror(false).addBox(-1.41F, 1.16F, -4.14F, 2.82F, 1.16F, 0.99F)
                        .texOffs(153, 104).mirror(false).addBox(-2.4F, 0F, -3.81F, 4.81F, 0.5F, 0.75F)
                        .texOffs(44, 78).mirror(false).addBox(-1.99F, -0.08F, -3.15F, 3.98F, 0.41F, 2.82F)
                        .texOffs(168, 93).mirror(false).addBox(1.41F, -0.5F, -3.98F, 1.24F, 0.37F, 1.24F)
                        .texOffs(177, 93).mirror(false).addBox(-2.65F, -0.5F, -3.98F, 1.24F, 0.37F, 1.24F),
                PartPose.offsetAndRotation(0F, -0.99F, -0.99F, 0F, 0F, 0F));
        PartDefinition p_d82 = p_jaw.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(59, 78).mirror(false).addBox(-0.54F, -0.99F, -0.54F, 1.08F, 1.24F, 1.08F),
                PartPose.offsetAndRotation(1.91F, 0.25F, -3.32F, 0.12F, 0F, 0.14F));
        PartDefinition p_d83 = p_d82.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(186, 93).mirror(false).addBox(-0.41F, -0.93F, -0.41F, 0.83F, 1.18F, 0.83F),
                PartPose.offsetAndRotation(0F, -0.87F, 0F, 0.18F, 0F, 0.12F));
        p_d83.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(166, 104).mirror(false).addBox(-0.23F, -0.73F, -0.23F, 0.46F, 0.98F, 0.46F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.18F, 0F, 0.1F));
        p_jaw.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(171, 104).mirror(false).addBox(-0.25F, -0.4F, -0.25F, 0.5F, 0.4F, 0.5F)
                        .texOffs(176, 104).mirror(false).addBox(-0.15F, -0.66F, -0.15F, 0.3F, 0.33F, 0.3F),
                PartPose.offsetAndRotation(0.37F, 0.08F, -3.56F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(181, 104).mirror(false).addBox(-0.25F, -0.3F, -0.25F, 0.5F, 0.3F, 0.5F)
                        .texOffs(186, 104).mirror(false).addBox(-0.15F, -0.5F, -0.15F, 0.3F, 0.25F, 0.3F),
                PartPose.offsetAndRotation(1.04F, 0.08F, -3.56F, 0F, 0F, 0F));
        PartDefinition p_d87 = p_jaw.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(68, 78).mirror().addBox(-0.54F, -0.99F, -0.54F, 1.08F, 1.24F, 1.08F),
                PartPose.offsetAndRotation(-1.91F, 0.25F, -3.32F, 0.12F, 0F, -0.14F));
        PartDefinition p_d88 = p_d87.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(191, 93).mirror().addBox(-0.41F, -0.93F, -0.41F, 0.83F, 1.18F, 0.83F),
                PartPose.offsetAndRotation(0F, -0.87F, 0F, 0.18F, 0F, -0.12F));
        p_d88.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(191, 104).mirror().addBox(-0.23F, -0.73F, -0.23F, 0.46F, 0.98F, 0.46F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.18F, 0F, -0.1F));
        p_jaw.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(196, 104).mirror(false).addBox(-0.25F, -0.4F, -0.25F, 0.5F, 0.4F, 0.5F)
                        .texOffs(201, 104).mirror(false).addBox(-0.15F, -0.66F, -0.15F, 0.3F, 0.33F, 0.3F),
                PartPose.offsetAndRotation(-0.37F, 0.08F, -3.56F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(206, 104).mirror(false).addBox(-0.25F, -0.3F, -0.25F, 0.5F, 0.3F, 0.5F)
                        .texOffs(211, 104).mirror(false).addBox(-0.15F, -0.5F, -0.15F, 0.3F, 0.25F, 0.3F),
                PartPose.offsetAndRotation(-1.04F, 0.08F, -3.56F, 0F, 0F, 0F));
        PartDefinition p_topknot = p_head.addOrReplaceChild("topknot", CubeListBuilder.create()
                        .texOffs(62, 53).mirror(false).addBox(-0.66F, 0F, -0.66F, 1.31F, 3.07F, 1.31F)
                        .texOffs(77, 78).mirror(false).addBox(-1.16F, 0.17F, -1.16F, 2.32F, 0.5F, 2.32F)
                        .texOffs(90, 78).mirror(false).addBox(-1.08F, 0.99F, -1.08F, 2.16F, 0.41F, 2.16F),
                PartPose.offsetAndRotation(0F, -5.8F, 1.33F, 0.55F, 0F, 0F));
        p_topknot.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(103, 78).mirror(false).addBox(-0.55F, 0F, -0.36F, 1.09F, 2.44F, 0.73F)
                        .texOffs(196, 93).mirror(false).addBox(-0.32F, 2.06F, -0.23F, 0.63F, 1.75F, 0.47F),
                PartPose.offsetAndRotation(0F, 0.25F, 0.55F, 0.12F, 0F, 0F));
        p_topknot.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(110, 78).mirror(false).addBox(-0.55F, 0F, -0.36F, 1.09F, 2.44F, 0.73F)
                        .texOffs(201, 93).mirror(false).addBox(-0.32F, 2.06F, -0.23F, 0.63F, 1.75F, 0.47F),
                PartPose.offsetAndRotation(0.55F, 0.25F, 0F, 0F, 0F, -0.12F));
        p_topknot.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(117, 78).mirror(false).addBox(-0.55F, 0F, -0.36F, 1.09F, 2.44F, 0.73F)
                        .texOffs(206, 93).mirror(false).addBox(-0.32F, 2.06F, -0.23F, 0.63F, 1.75F, 0.47F),
                PartPose.offsetAndRotation(0F, 0.25F, -0.55F, -0.12F, 0F, 0F));
        p_topknot.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(124, 78).mirror(false).addBox(-0.55F, 0F, -0.36F, 1.09F, 2.44F, 0.73F)
                        .texOffs(211, 93).mirror(false).addBox(-0.32F, 2.06F, -0.23F, 0.63F, 1.75F, 0.47F),
                PartPose.offsetAndRotation(-0.55F, 0.25F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_topknot_2 = p_topknot.addOrReplaceChild("topknot_2", CubeListBuilder.create()
                        .texOffs(71, 53).mirror(false).addBox(-0.55F, 0F, -0.55F, 1.1F, 3.07F, 1.1F),
                PartPose.offsetAndRotation(0F, 2.82F, 0F, 0.25F, 0F, 0F));
        p_topknot_2.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(131, 78).mirror(false).addBox(-0.46F, 0F, -0.31F, 0.92F, 2.44F, 0.61F)
                        .texOffs(216, 93).mirror(false).addBox(-0.27F, 2.06F, -0.2F, 0.53F, 1.75F, 0.39F),
                PartPose.offsetAndRotation(0.3F, 0.25F, 0.35F, 0.092F, 0F, -0.077F));
        p_topknot_2.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(136, 78).mirror(false).addBox(-0.46F, 0F, -0.31F, 0.92F, 2.44F, 0.61F)
                        .texOffs(221, 93).mirror(false).addBox(-0.27F, 2.06F, -0.2F, 0.53F, 1.75F, 0.39F),
                PartPose.offsetAndRotation(0.35F, 0.25F, -0.3F, -0.077F, 0F, -0.092F));
        p_topknot_2.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(141, 78).mirror(false).addBox(-0.46F, 0F, -0.31F, 0.92F, 2.44F, 0.61F)
                        .texOffs(226, 93).mirror(false).addBox(-0.27F, 2.06F, -0.2F, 0.53F, 1.75F, 0.39F),
                PartPose.offsetAndRotation(-0.3F, 0.25F, -0.35F, -0.092F, 0F, 0.077F));
        p_topknot_2.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(146, 78).mirror(false).addBox(-0.46F, 0F, -0.31F, 0.92F, 2.44F, 0.61F)
                        .texOffs(231, 93).mirror(false).addBox(-0.27F, 2.06F, -0.2F, 0.53F, 1.75F, 0.39F),
                PartPose.offsetAndRotation(-0.35F, 0.25F, 0.3F, 0.077F, 0F, 0.092F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(138, 0).mirror(false).addBox(-2.49F, -1.99F, -2.57F, 4.97F, 4.14F, 5.14F)
                        .texOffs(126, 15).mirror(false).addBox(-2.32F, 1.66F, -2.4F, 4.64F, 3.15F, 4.81F)
                        .texOffs(191, 26).mirror(false).addBox(-1.91F, 4.14F, -1.99F, 3.81F, 3.15F, 3.98F)
                        .texOffs(151, 78).mirror(false).addBox(-1.66F, 1.66F, -2.82F, 3.32F, 2.98F, 0.99F),
                PartPose.offsetAndRotation(6.61F, -6.63F, 0F, -0.38F, 0F, -0.16F));
        p_left_arm.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(125, 36).mirror(false).addBox(-2.45F, -0.25F, -2.65F, 4.89F, 0.41F, 5.14F),
                PartPose.offsetAndRotation(0F, 2.49F, 0F, 0.05F, 0F, 0.08F));
        p_left_arm.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(148, 36).mirror(false).addBox(-2.45F, -0.25F, -2.65F, 4.89F, 0.41F, 5.14F),
                PartPose.offsetAndRotation(0F, 3.32F, 0F, 0.05F, 0F, 0.08F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(162, 78).mirror(false).addBox(-1.33F, -0.66F, 0.99F, 2.65F, 1.49F, 1.49F)
                        .texOffs(147, 15).mirror(false).addBox(-2.16F, 0F, -2.24F, 4.31F, 3.73F, 4.48F)
                        .texOffs(208, 26).mirror(false).addBox(-1.57F, 3.07F, -1.66F, 3.15F, 3.73F, 3.32F),
                PartPose.offsetAndRotation(0F, 7.13F, 0.17F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(80, 53).mirror(false).addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 3.15F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(101, 53).mirror(false).addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 3.98F, 0F, -0.1F, 0F, -0.1F));
        p_left_forearm.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(122, 53).mirror(false).addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 4.81F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(143, 53).mirror(false).addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 5.64F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(171, 36).mirror(false).addBox(-1.22F, -0.17F, -2F, 2.44F, 2.16F, 4F),
                PartPose.offsetAndRotation(0F, 6.47F, 0F, 0F, 0F, 0F));
        PartDefinition p_d106 = p_left_hand.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(236, 93).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 1.25F, 0.84F),
                PartPose.offsetAndRotation(0.23F, 1.91F, -1.5F, -0.105F, 0F, 0.248F));
        p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(241, 93).mirror(false).addBox(-0.36F, 0F, -0.36F, 0.72F, 1.13F, 0.72F)
                        .texOffs(216, 104).mirror(false).addBox(-0.22F, 1.04F, -0.22F, 0.44F, 0.66F, 0.44F),
                PartPose.offsetAndRotation(0F, 1.13F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d108 = p_left_hand.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(246, 93).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 1.45F, 0.84F),
                PartPose.offsetAndRotation(0.23F, 1.91F, -0.5F, -0.035F, 0F, 0.248F));
        p_d108.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(251, 93).mirror(false).addBox(-0.36F, 0F, -0.36F, 0.72F, 1.32F, 0.72F)
                        .texOffs(221, 104).mirror(false).addBox(-0.22F, 1.21F, -0.22F, 0.44F, 0.66F, 0.44F),
                PartPose.offsetAndRotation(0F, 1.32F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d110 = p_left_hand.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(0, 97).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 1.45F, 0.84F),
                PartPose.offsetAndRotation(0.23F, 1.91F, 0.5F, 0.035F, 0F, 0.248F));
        p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(5, 97).mirror(false).addBox(-0.36F, 0F, -0.36F, 0.72F, 1.32F, 0.72F)
                        .texOffs(226, 104).mirror(false).addBox(-0.22F, 1.21F, -0.22F, 0.44F, 0.66F, 0.44F),
                PartPose.offsetAndRotation(0F, 1.32F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d112 = p_left_hand.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(10, 97).mirror(false).addBox(-0.42F, 0F, -0.42F, 0.84F, 1.25F, 0.84F),
                PartPose.offsetAndRotation(0.23F, 1.91F, 1.5F, 0.105F, 0F, 0.248F));
        p_d112.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(15, 97).mirror(false).addBox(-0.36F, 0F, -0.36F, 0.72F, 1.13F, 0.72F)
                        .texOffs(231, 104).mirror(false).addBox(-0.22F, 1.04F, -0.22F, 0.44F, 0.66F, 0.44F),
                PartPose.offsetAndRotation(0F, 1.13F, 0F, 0F, 0F, 0.45F));
        p_left_hand.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(20, 97).mirror(false).addBox(-0.45F, 0F, -0.45F, 0.9F, 1.75F, 0.9F)
                        .texOffs(236, 104).mirror(false).addBox(-0.25F, 1.63F, -0.25F, 0.5F, 0.53F, 0.5F),
                PartPose.offsetAndRotation(-0.38F, 0.59F, -1.84F, -0.55F, 0F, 0.15F));
        PartDefinition p_buckler = p_left_forearm.addOrReplaceChild("buckler", CubeListBuilder.create()
                        .texOffs(164, 53).mirror(false).addBox(0.75F, -1.24F, -1.24F, 0.66F, 2.49F, 2.49F),
                PartPose.offsetAndRotation(2.32F, 2.98F, 0F, 0F, 0F, 0F));
        p_buckler.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(213, 0).mirror(false).addBox(0F, -3.23F, -1.41F, 0.83F, 6.47F, 2.82F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_buckler.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(222, 0).mirror(false).addBox(0F, -3.23F, -1.41F, 0.88F, 6.47F, 2.82F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.785F, 0F, 0F));
        p_buckler.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(231, 0).mirror(false).addBox(0F, -3.23F, -1.41F, 0.93F, 6.47F, 2.82F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.571F, 0F, 0F));
        p_buckler.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(240, 0).mirror(false).addBox(0F, -3.23F, -1.41F, 0.98F, 6.47F, 2.82F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 2.356F, 0F, 0F));
        p_buckler.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(173, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(241, 104).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, -2.91F, 1.2F, -0.39F, 0F, 0F));
        p_buckler.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(182, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(246, 104).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, -1.21F, 2.91F, -1.175F, 0F, 0F));
        p_buckler.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(191, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(251, 104).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, 1.2F, 2.91F, -1.961F, 0F, 0F));
        p_buckler.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(200, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(0, 107).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, 2.91F, 1.21F, -2.746F, 0F, 0F));
        p_buckler.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(209, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(5, 107).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, 2.91F, -1.2F, -3.532F, 0F, 0F));
        p_buckler.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(218, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(10, 107).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, 1.21F, -2.91F, -4.317F, 0F, 0F));
        p_buckler.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(227, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(15, 107).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, -1.2F, -2.91F, -5.102F, 0F, 0F));
        p_buckler.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(236, 78).mirror(false).addBox(-0.25F, -0.41F, -1.41F, 0.91F, 0.75F, 2.82F)
                        .texOffs(20, 107).mirror(false).addBox(0.58F, -0.17F, -0.25F, 0.33F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0.33F, -2.91F, -1.21F, -5.888F, 0F, 0F));
        p_buckler.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(245, 78).mirror(false).addBox(-0.58F, -1.03F, -0.58F, 1.16F, 1.09F, 1.16F)
                        .texOffs(25, 107).mirror(false).addBox(-0.42F, -1.43F, -0.42F, 0.84F, 0.5F, 0.84F)
                        .texOffs(30, 107).mirror(false).addBox(-0.21F, -1.66F, -0.21F, 0.42F, 0.33F, 0.42F),
                PartPose.offsetAndRotation(1.24F, 0F, 0F, 0F, 0F, 1.57F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(161, 0).mirror().addBox(-2.49F, -1.99F, -2.57F, 4.97F, 4.14F, 5.14F)
                        .texOffs(168, 15).mirror().addBox(-2.32F, 1.66F, -2.4F, 4.64F, 3.15F, 4.81F)
                        .texOffs(225, 26).mirror().addBox(-1.91F, 4.14F, -1.99F, 3.81F, 3.15F, 3.98F)
                        .texOffs(0, 83).mirror().addBox(-1.66F, 1.66F, -2.82F, 3.32F, 2.98F, 0.99F),
                PartPose.offsetAndRotation(-6.61F, -6.63F, 0F, -0.38F, 0F, 0.16F));
        p_right_arm.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(186, 36).mirror().addBox(-2.45F, -0.25F, -2.65F, 4.89F, 0.41F, 5.14F),
                PartPose.offsetAndRotation(0F, 2.49F, 0F, 0.05F, 0F, -0.08F));
        p_right_arm.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(209, 36).mirror().addBox(-2.45F, -0.25F, -2.65F, 4.89F, 0.41F, 5.14F),
                PartPose.offsetAndRotation(0F, 3.32F, 0F, 0.05F, 0F, -0.08F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(11, 83).mirror().addBox(-1.33F, -0.66F, 0.99F, 2.65F, 1.49F, 1.49F)
                        .texOffs(189, 15).mirror().addBox(-2.16F, 0F, -2.24F, 4.31F, 3.73F, 4.48F)
                        .texOffs(0, 36).mirror().addBox(-1.57F, 3.07F, -1.66F, 3.15F, 3.73F, 3.32F),
                PartPose.offsetAndRotation(0F, 7.13F, 0.17F, -0.32F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(173, 53).mirror().addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 3.15F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(194, 53).mirror().addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 3.98F, 0F, -0.1F, 0F, -0.1F));
        p_right_forearm.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(215, 53).mirror().addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 4.81F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(236, 53).mirror().addBox(-2.16F, -0.41F, -2.24F, 4.31F, 0.75F, 4.48F),
                PartPose.offsetAndRotation(0F, 5.64F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(17, 36).mirror().addBox(-1.72F, -0.17F, -1.53F, 3.43F, 3.15F, 3.24F)
                        .texOffs(25, 97).mirror().addBox(-1.91F, -0.04F, -2.36F, 3.81F, 0.63F, 1.3F)
                        .texOffs(38, 97).mirror().addBox(-1.91F, 0.7F, -2.36F, 3.81F, 0.63F, 1.3F)
                        .texOffs(51, 97).mirror().addBox(-1.91F, 1.44F, -2.36F, 3.81F, 0.63F, 1.3F)
                        .texOffs(64, 97).mirror().addBox(-1.91F, 2.18F, -2.36F, 3.81F, 0.63F, 1.3F),
                PartPose.offsetAndRotation(0F, 6.47F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(22, 83).mirror().addBox(-0.5F, 0F, -1.6F, 0.99F, 0.94F, 2.36F),
                PartPose.offsetAndRotation(1.6F, 0.46F, -1.14F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 60).mirror(false).addBox(-0.54F, -0.54F, -1.49F, 1.08F, 1.08F, 3.48F)
                        .texOffs(77, 97).mirror(false).addBox(-0.66F, -0.66F, -0.99F, 1.33F, 1.33F, 0.5F)
                        .texOffs(84, 97).mirror(false).addBox(-0.66F, -0.66F, 0F, 1.33F, 1.33F, 0.5F)
                        .texOffs(91, 97).mirror(false).addBox(-0.66F, -0.66F, 0.99F, 1.33F, 1.33F, 0.5F)
                        .texOffs(98, 97).mirror(false).addBox(-0.79F, -0.79F, 1.82F, 1.57F, 1.57F, 0.91F)
                        .texOffs(151, 67).mirror(false).addBox(-0.75F, -1.49F, -2.16F, 1.49F, 3.15F, 0.66F)
                        .texOffs(232, 36).mirror(false).addBox(-0.41F, -0.83F, -5.31F, 0.83F, 2.16F, 3.32F)
                        .texOffs(243, 36).mirror(false).addBox(-0.35F, -0.83F, -8.62F, 0.7F, 2.82F, 3.48F)
                        .texOffs(0, 45).mirror(false).addBox(-0.31F, -0.66F, -11.44F, 0.63F, 3.65F, 2.98F)
                        .texOffs(34, 36).mirror(false).addBox(-0.21F, 1.82F, -11.27F, 0.41F, 1.66F, 5.8F)
                        .texOffs(0, 15).mirror(false).addBox(-0.46F, -0.99F, -11.11F, 0.91F, 0.58F, 8.79F)
                        .texOffs(158, 67).mirror(false).addBox(-0.25F, 0.5F, -12.43F, 0.5F, 2.65F, 1.33F)
                        .texOffs(35, 107).mirror(false).addBox(-0.23F, 3.15F, -10.44F, 0.46F, 0.41F, 0.5F)
                        .texOffs(40, 107).mirror(false).addBox(-0.23F, 3.15F, -8.95F, 0.46F, 0.41F, 0.5F)
                        .texOffs(45, 107).mirror(false).addBox(-0.23F, 3.15F, -7.13F, 0.46F, 0.41F, 0.5F),
                PartPose.offsetAndRotation(0F, 1.66F, 0F, 0.4F, 0F, 0F));
        PartDefinition p_d135 = p_weapon.addOrReplaceChild("d135", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.66F, 2.32F, 0F, 0F, 0F));
        PartDefinition p_d136 = p_d135.addOrReplaceChild("d136", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d136.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(105, 97).mirror(false).addBox(-0.55F, 0F, -0.12F, 1.09F, 1.87F, 0.25F)
                        .texOffs(50, 107).mirror(false).addBox(-0.55F, 1.81F, -0.16F, 1.09F, 0.85F, 0.32F)
                        .texOffs(57, 107).mirror(false).addBox(-0.45F, 2.58F, -0.1F, 0.32F, 0.76F, 0.2F)
                        .texOffs(62, 107).mirror(false).addBox(0.05F, 2.58F, -0.1F, 0.32F, 0.71F, 0.2F),
                PartPose.offsetAndRotation(0F, 0F, -0.15F, 0.05F, 0F, 0F));
        PartDefinition p_mantle = p_chest.addOrReplaceChild("mantle", CubeListBuilder.create()
                        .texOffs(210, 15).mirror(false).addBox(-4.97F, -0.66F, -2.98F, 9.95F, 1.66F, 6.13F),
                PartPose.offsetAndRotation(0F, -8.79F, 0.33F, 0F, 0F, 0F));
        p_mantle.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(13, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(31, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(4.97F, -0.33F, -2.82F, 0F, 0F, -0.85F));
        p_mantle.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(22, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(38, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(6.13F, 0.5F, -2.82F, 0F, 0F, -0.5F));
        p_mantle.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(31, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(45, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(4.97F, -0.33F, -0.83F, 0F, 0F, -0.85F));
        p_mantle.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(40, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(52, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(6.13F, 0.5F, -0.83F, 0F, 0F, -0.5F));
        p_mantle.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(49, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(59, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(4.97F, -0.33F, 1.16F, 0F, 0F, -0.85F));
        p_mantle.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(58, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(66, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(6.13F, 0.5F, 1.16F, 0F, 0F, -0.5F));
        p_mantle.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(67, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(73, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(4.97F, -0.33F, 3.15F, 0F, 0F, -0.85F));
        p_mantle.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(76, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(80, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(6.13F, 0.5F, 3.15F, 0F, 0F, -0.5F));
        p_mantle.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(85, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(87, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-4.97F, -0.33F, -2.82F, 0F, 0F, 0.85F));
        p_mantle.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(94, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(94, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-6.13F, 0.5F, -2.82F, 0F, 0F, 0.5F));
        p_mantle.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(103, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(101, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-4.97F, -0.33F, -0.83F, 0F, 0F, 0.85F));
        p_mantle.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(112, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(108, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-6.13F, 0.5F, -0.83F, 0F, 0F, 0.5F));
        p_mantle.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(121, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(115, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-4.97F, -0.33F, 1.16F, 0F, 0F, 0.85F));
        p_mantle.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(130, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(122, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-6.13F, 0.5F, 1.16F, 0F, 0F, 0.5F));
        p_mantle.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(139, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(129, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-4.97F, -0.33F, 3.15F, 0F, 0F, 0.85F));
        p_mantle.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(148, 60).mirror(false).addBox(-0.46F, 0F, -1.16F, 0.91F, 2.33F, 2.32F)
                        .texOffs(136, 83).mirror(false).addBox(-0.26F, 1.97F, -0.74F, 0.53F, 1.68F, 1.49F),
                PartPose.offsetAndRotation(-6.13F, 0.5F, 3.15F, 0F, 0F, 0.5F));
        p_mantle.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(143, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(112, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(-4.77F, 0F, 2.98F, 0.4F, 0F, 0.15F));
        p_mantle.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(152, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.12F, 0.83F)
                        .texOffs(119, 97).mirror(false).addBox(-0.63F, 1.79F, -0.27F, 1.25F, 1.53F, 0.53F),
                PartPose.offsetAndRotation(-4.77F, 0.17F, -3.32F, -0.35F, 0F, 0.15F));
        p_mantle.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(161, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(126, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(-4.77F, 0.91F, 2.98F, 0.2F, 0F, 0.15F));
        p_mantle.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(170, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(133, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(-2.86F, 0F, 2.98F, 0.4F, 0F, 0.09F));
        p_mantle.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(179, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.12F, 0.83F)
                        .texOffs(140, 97).mirror(false).addBox(-0.63F, 1.79F, -0.27F, 1.25F, 1.53F, 0.53F),
                PartPose.offsetAndRotation(-2.86F, 0.17F, -3.32F, -0.35F, 0F, 0.09F));
        p_mantle.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(188, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(147, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(-2.86F, 0.91F, 2.98F, 0.2F, 0F, 0.09F));
        p_mantle.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(197, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(154, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(-0.95F, 0F, 2.98F, 0.4F, 0F, 0.03F));
        p_mantle.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(206, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(161, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(-0.95F, 0.91F, 2.98F, 0.2F, 0F, 0.03F));
        p_mantle.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(215, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(168, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(0.95F, 0F, 2.98F, 0.4F, 0F, -0.03F));
        p_mantle.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(224, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(175, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(0.95F, 0.91F, 2.98F, 0.2F, 0F, -0.03F));
        p_mantle.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(233, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(182, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(2.86F, 0F, 2.98F, 0.4F, 0F, -0.09F));
        p_mantle.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(242, 83).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.12F, 0.83F)
                        .texOffs(189, 97).mirror(false).addBox(-0.63F, 1.79F, -0.27F, 1.25F, 1.53F, 0.53F),
                PartPose.offsetAndRotation(2.86F, 0.17F, -3.32F, -0.35F, 0F, -0.09F));
        p_mantle.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(0, 88).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(196, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(2.86F, 0.91F, 2.98F, 0.2F, 0F, -0.09F));
        p_mantle.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(9, 88).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(203, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(4.77F, 0F, 2.98F, 0.4F, 0F, -0.15F));
        p_mantle.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(18, 88).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.12F, 0.83F)
                        .texOffs(210, 97).mirror(false).addBox(-0.63F, 1.79F, -0.27F, 1.25F, 1.53F, 0.53F),
                PartPose.offsetAndRotation(4.77F, 0.17F, -3.32F, -0.35F, 0F, -0.15F));
        p_mantle.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(27, 88).mirror(false).addBox(-1.08F, 0F, -0.41F, 2.16F, 2.55F, 0.83F)
                        .texOffs(217, 97).mirror(false).addBox(-0.63F, 2.15F, -0.27F, 1.25F, 1.83F, 0.53F),
                PartPose.offsetAndRotation(4.77F, 0.91F, 2.98F, 0.2F, 0F, -0.15F));
        p_chest.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(0, 26).mirror(false).addBox(0F, 0F, -0.99F, 5.31F, 7.29F, 0.99F)
                        .texOffs(15, 26).mirror(false).addBox(0F, 0F, -1.16F, 0.66F, 7.29F, 0.41F)
                        .texOffs(20, 26).mirror(false).addBox(4.64F, 0F, -1.08F, 0.66F, 7.29F, 0.83F)
                        .texOffs(67, 107).mirror(false).addBox(1.66F, 1.16F, -1.2F, 0.58F, 0.58F, 0.33F)
                        .texOffs(72, 107).mirror(false).addBox(2.98F, 3.15F, -1.2F, 0.58F, 0.58F, 0.33F)
                        .texOffs(77, 107).mirror(false).addBox(1.66F, 5.14F, -1.2F, 0.58F, 0.58F, 0.33F),
                PartPose.offsetAndRotation(0.29F, -7.13F, -3.65F, 0.03F, -0.09F, 0F));
        p_chest.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(25, 26).mirror().addBox(-5.31F, 0F, -0.99F, 5.31F, 7.29F, 0.99F)
                        .texOffs(40, 26).mirror().addBox(-0.66F, 0F, -1.16F, 0.66F, 7.29F, 0.41F)
                        .texOffs(45, 26).mirror().addBox(-5.31F, 0F, -1.08F, 0.66F, 7.29F, 0.83F)
                        .texOffs(82, 107).mirror().addBox(-2.24F, 1.16F, -1.2F, 0.58F, 0.58F, 0.33F)
                        .texOffs(87, 107).mirror().addBox(-3.56F, 3.15F, -1.2F, 0.58F, 0.58F, 0.33F)
                        .texOffs(92, 107).mirror().addBox(-2.24F, 5.14F, -1.2F, 0.58F, 0.58F, 0.33F),
                PartPose.offsetAndRotation(-0.29F, -7.13F, -3.65F, 0.03F, 0.09F, 0F));
        p_chest.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(97, 107).mirror(false).addBox(-0.75F, -0.17F, -0.12F, 1.49F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0F, -6.3F, -4.81F, 0F, 0F, 0.5F));
        p_chest.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(104, 107).mirror(false).addBox(-0.75F, -0.17F, -0.12F, 1.49F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0F, -4.89F, -4.81F, 0F, 0F, -0.5F));
        p_chest.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(111, 107).mirror(false).addBox(-0.75F, -0.17F, -0.12F, 1.49F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0F, -3.48F, -4.81F, 0F, 0F, 0.5F));
        p_chest.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(118, 107).mirror(false).addBox(-0.75F, -0.17F, -0.12F, 1.49F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0F, -2.07F, -4.81F, 0F, 0F, -0.5F));
        p_chest.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(125, 107).mirror(false).addBox(-0.75F, -0.17F, -0.12F, 1.49F, 0.33F, 0.33F),
                PartPose.offsetAndRotation(0F, -0.66F, -4.81F, 0F, 0F, 0.5F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END warg_rider
    }

    public static LayerDefinition createWarbossLayer() {
        // GENERATED-START orc_warboss (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(269, 0).mirror(false).addBox(-6.02F, -2.32F, -3.83F, 12.03F, 5.34F, 7.66F)
                        .texOffs(0, 44).mirror(false).addBox(-6.77F, -2.9F, -4.41F, 13.54F, 2.2F, 8.82F)
                        .texOffs(382, 113).mirror(false).addBox(-1.65F, -3.13F, -4.82F, 3.31F, 2.67F, 0.58F)
                        .texOffs(330, 124).mirror(false).addBox(-0.77F, -2.73F, -4.99F, 1.54F, 1.86F, 0.35F)
                        .texOffs(387, 129).mirror(false).addBox(-5.11F, -2.13F, -4.58F, 0.46F, 0.46F, 0.35F)
                        .texOffs(392, 129).mirror(false).addBox(-3.21F, -2.13F, -4.58F, 0.46F, 0.46F, 0.35F)
                        .texOffs(397, 129).mirror(false).addBox(3.02F, -2.13F, -4.58F, 0.46F, 0.46F, 0.35F)
                        .texOffs(402, 129).mirror(false).addBox(4.91F, -2.13F, -4.58F, 0.46F, 0.46F, 0.35F)
                        .texOffs(163, 106).mirror(false).addBox(3.31F, -1.8F, -5.69F, 2.32F, 2.55F, 1.51F)
                        .texOffs(393, 113).mirror(false).addBox(3.19F, -2.02F, -5.86F, 2.55F, 1.04F, 1.68F)
                        .texOffs(407, 129).mirror(false).addBox(4.23F, -0.99F, -6.03F, 0.46F, 0.52F, 0.35F)
                        .texOffs(174, 106).mirror(false).addBox(-6.94F, -1.8F, -5.69F, 1.97F, 2.55F, 1.51F)
                        .texOffs(404, 113).mirror(false).addBox(-7.06F, -2.02F, -5.86F, 2.2F, 1.04F, 1.68F)
                        .texOffs(412, 129).mirror(false).addBox(-6.19F, -0.99F, -6.03F, 0.46F, 0.52F, 0.35F),
                PartPose.offsetAndRotation(0F, 8.22F, 1.16F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(337, 124).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(417, 129).mirror(false).addBox(-0.21F, 0.87F, -0.21F, 0.42F, 0.87F, 0.42F),
                PartPose.offsetAndRotation(-2.09F, -0.7F, -4.76F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(422, 129).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 0.91F, 0.7F)
                        .texOffs(427, 129).mirror(false).addBox(-0.21F, 0.75F, -0.21F, 0.42F, 0.75F, 0.42F),
                PartPose.offsetAndRotation(-0.93F, -0.7F, -4.76F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(342, 124).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(432, 129).mirror(false).addBox(-0.21F, 0.87F, -0.21F, 0.42F, 0.87F, 0.42F),
                PartPose.offsetAndRotation(0.23F, -0.7F, -4.76F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(437, 129).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 0.91F, 0.7F)
                        .texOffs(442, 129).mirror(false).addBox(-0.21F, 0.75F, -0.21F, 0.42F, 0.75F, 0.42F),
                PartPose.offsetAndRotation(1.39F, -0.7F, -4.76F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(347, 124).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(447, 129).mirror(false).addBox(-0.21F, 0.87F, -0.21F, 0.42F, 0.87F, 0.42F),
                PartPose.offsetAndRotation(2.55F, -0.7F, -4.76F, 0F, 0F, 0F));
        PartDefinition p_front_flap = p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(452, 129).mirror(false).addBox(-2.09F, 2.09F, -0.87F, 0.7F, 0.7F, 0.58F)
                        .texOffs(457, 129).mirror(false).addBox(-0.23F, 3.71F, -0.87F, 0.7F, 0.7F, 0.58F)
                        .texOffs(462, 129).mirror(false).addBox(1.62F, 2.09F, -0.87F, 0.7F, 0.7F, 0.58F),
                PartPose.offsetAndRotation(0F, -0.46F, -4.18F, -0.05F, 0F, 0F));
        PartDefinition p_d5 = p_front_flap.addOrReplaceChild("d5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(178, 90).mirror(false).addBox(-0.89F, 0F, -0.41F, 1.79F, 5.5F, 0.81F)
                        .texOffs(183, 106).mirror(false).addBox(-0.89F, 5.34F, -0.53F, 1.79F, 2.51F, 1.06F)
                        .texOffs(352, 124).mirror(false).addBox(-0.73F, 7.73F, -0.32F, 0.52F, 1.37F, 0.65F)
                        .texOffs(357, 124).mirror(false).addBox(0.08F, 7.73F, -0.32F, 0.52F, 1.28F, 0.65F),
                PartPose.offsetAndRotation(-2.44F, 0F, -0.23F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(185, 90).mirror(false).addBox(-0.89F, 0F, -0.41F, 1.79F, 5.32F, 0.81F)
                        .texOffs(192, 106).mirror(false).addBox(-0.89F, 5.17F, -0.53F, 1.79F, 2.43F, 1.06F)
                        .texOffs(362, 124).mirror(false).addBox(-0.73F, 7.49F, -0.32F, 0.52F, 1.01F, 0.65F)
                        .texOffs(467, 129).mirror(false).addBox(0.08F, 7.49F, -0.32F, 0.52F, 0.96F, 0.65F),
                PartPose.offsetAndRotation(-0.81F, 0F, 0.23F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(467, 90).mirror(false).addBox(-0.89F, 0F, -0.41F, 1.79F, 4.76F, 0.81F)
                        .texOffs(201, 106).mirror(false).addBox(-0.89F, 4.62F, -0.53F, 1.79F, 2.18F, 1.06F)
                        .texOffs(367, 124).mirror(false).addBox(-0.73F, 6.68F, -0.32F, 0.52F, 1.31F, 0.65F)
                        .texOffs(472, 129).mirror(false).addBox(0.08F, 6.68F, -0.32F, 0.52F, 0.6F, 0.65F),
                PartPose.offsetAndRotation(0.81F, 0F, -0.23F, 0F, 0F, 0F));
        p_d5.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(192, 90).mirror(false).addBox(-0.89F, 0F, -0.41F, 1.79F, 5.65F, 0.81F)
                        .texOffs(210, 106).mirror(false).addBox(-0.89F, 5.48F, -0.53F, 1.79F, 2.58F, 1.06F)
                        .texOffs(372, 124).mirror(false).addBox(-0.73F, 7.95F, -0.32F, 0.52F, 1.36F, 0.65F)
                        .texOffs(477, 129).mirror(false).addBox(0.08F, 7.95F, -0.32F, 0.52F, 0.95F, 0.65F),
                PartPose.offsetAndRotation(2.44F, 0F, 0.23F, 0F, 0F, 0F));
        PartDefinition p_back_flap = p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.46F, 4.18F, 0.08F, 0F, 0F));
        PartDefinition p_d10 = p_back_flap.addOrReplaceChild("d10", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d10.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(384, 80).mirror(false).addBox(-0.92F, 0F, -0.35F, 1.84F, 6.19F, 0.7F)
                        .texOffs(415, 113).mirror(false).addBox(-0.92F, 6.02F, -0.45F, 1.84F, 2.83F, 0.91F)
                        .texOffs(422, 113).mirror(false).addBox(-0.75F, 8.73F, -0.28F, 0.53F, 2.19F, 0.56F)
                        .texOffs(427, 113).mirror(false).addBox(0.08F, 8.73F, -0.28F, 0.53F, 2.05F, 0.56F),
                PartPose.offsetAndRotation(-3.34F, 0F, -0.2F, 0F, 0F, 0F));
        p_d10.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(199, 90).mirror(false).addBox(-0.92F, 0F, -0.35F, 1.84F, 5.92F, 0.7F)
                        .texOffs(432, 113).mirror(false).addBox(-0.92F, 5.75F, -0.45F, 1.84F, 2.71F, 0.91F)
                        .texOffs(377, 124).mirror(false).addBox(-0.75F, 8.34F, -0.28F, 0.53F, 1.62F, 0.56F)
                        .texOffs(382, 124).mirror(false).addBox(0.08F, 8.34F, -0.28F, 0.53F, 1.54F, 0.56F),
                PartPose.offsetAndRotation(-1.67F, 0F, 0.2F, 0F, 0F, 0F));
        p_d10.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(206, 90).mirror(false).addBox(-0.92F, 0F, -0.35F, 1.84F, 5.02F, 0.7F)
                        .texOffs(439, 113).mirror(false).addBox(-0.92F, 4.87F, -0.45F, 1.84F, 2.29F, 0.91F)
                        .texOffs(446, 113).mirror(false).addBox(-0.75F, 7.05F, -0.28F, 0.53F, 2.09F, 0.56F)
                        .texOffs(482, 129).mirror(false).addBox(0.08F, 7.05F, -0.28F, 0.53F, 0.96F, 0.56F),
                PartPose.offsetAndRotation(0F, 0F, -0.2F, 0F, 0F, 0F));
        p_d10.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(391, 80).mirror(false).addBox(-0.92F, 0F, -0.35F, 1.84F, 6.43F, 0.7F)
                        .texOffs(451, 113).mirror(false).addBox(-0.92F, 6.25F, -0.45F, 1.84F, 2.94F, 0.91F)
                        .texOffs(458, 113).mirror(false).addBox(-0.75F, 9.08F, -0.28F, 0.53F, 2.17F, 0.56F)
                        .texOffs(387, 124).mirror(false).addBox(0.08F, 9.08F, -0.28F, 0.53F, 1.52F, 0.56F),
                PartPose.offsetAndRotation(1.67F, 0F, 0.2F, 0F, 0F, 0F));
        p_d10.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(474, 90).mirror(false).addBox(-0.92F, 0F, -0.35F, 1.84F, 4.76F, 0.7F)
                        .texOffs(463, 113).mirror(false).addBox(-0.92F, 4.63F, -0.45F, 1.84F, 2.18F, 0.91F)
                        .texOffs(487, 129).mirror(false).addBox(-0.75F, 6.69F, -0.28F, 0.53F, 0.82F, 0.56F)
                        .texOffs(392, 124).mirror(false).addBox(0.08F, 6.69F, -0.28F, 0.53F, 1.54F, 0.56F),
                PartPose.offsetAndRotation(3.34F, 0F, -0.2F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(398, 80).mirror(false).addBox(-0.52F, 0F, -1.51F, 1.04F, 3.71F, 3.02F)
                        .texOffs(219, 106).mirror(false).addBox(-0.3F, 3.13F, -0.97F, 0.61F, 2.67F, 1.93F),
                PartPose.offsetAndRotation(6.14F, -0.93F, -2.55F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(411, 80).mirror(false).addBox(-0.52F, 0F, -1.51F, 1.04F, 3.71F, 3.02F)
                        .texOffs(226, 106).mirror(false).addBox(-0.3F, 3.13F, -0.97F, 0.61F, 2.67F, 1.93F),
                PartPose.offsetAndRotation(6.14F, -0.93F, 0F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(424, 80).mirror(false).addBox(-0.52F, 0F, -1.51F, 1.04F, 3.71F, 3.02F)
                        .texOffs(233, 106).mirror(false).addBox(-0.3F, 3.13F, -0.97F, 0.61F, 2.67F, 1.93F),
                PartPose.offsetAndRotation(6.14F, -0.93F, 2.55F, 0F, 0F, -0.16F));
        p_hips.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(437, 80).mirror(false).addBox(-0.52F, 0F, -1.51F, 1.04F, 3.71F, 3.02F)
                        .texOffs(240, 106).mirror(false).addBox(-0.3F, 3.13F, -0.97F, 0.61F, 2.67F, 1.93F),
                PartPose.offsetAndRotation(-6.14F, -0.93F, -2.55F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(450, 80).mirror(false).addBox(-0.52F, 0F, -1.51F, 1.04F, 3.71F, 3.02F)
                        .texOffs(247, 106).mirror(false).addBox(-0.3F, 3.13F, -0.97F, 0.61F, 2.67F, 1.93F),
                PartPose.offsetAndRotation(-6.14F, -0.93F, 0F, 0F, 0F, 0.16F));
        p_hips.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(463, 80).mirror(false).addBox(-0.52F, 0F, -1.51F, 1.04F, 3.71F, 3.02F)
                        .texOffs(254, 106).mirror(false).addBox(-0.3F, 3.13F, -0.97F, 0.61F, 2.67F, 1.93F),
                PartPose.offsetAndRotation(-6.14F, -0.93F, 2.55F, 0F, 0F, 0.16F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(47, 44).mirror(false).addBox(-3.02F, -0.93F, -3.13F, 6.03F, 4.41F, 6.27F)
                        .texOffs(334, 44).mirror(false).addBox(-2.32F, 2.55F, -2.55F, 4.64F, 4.41F, 5.11F)
                        .texOffs(357, 44).mirror(false).addBox(-3.13F, -0.81F, -3.25F, 6.27F, 3.25F, 6.5F)
                        .texOffs(481, 90).mirror(false).addBox(-1.97F, 2.55F, -3.48F, 3.71F, 3.48F, 1.16F),
                PartPose.offsetAndRotation(3.89F, 1.86F, 0F, -0.32F, 0F, -0.07F));
        p_left_thigh.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(397, 124).mirror(false).addBox(-0.99F, 0F, -0.35F, 1.97F, 1.34F, 0.7F)
                        .texOffs(492, 129).mirror(false).addBox(-0.57F, 1.13F, -0.22F, 1.14F, 0.96F, 0.45F),
                PartPose.offsetAndRotation(-1.97F, 1.86F, -3.02F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(470, 113).mirror(false).addBox(-0.35F, 0F, -0.99F, 0.7F, 1.34F, 1.97F)
                        .texOffs(404, 124).mirror(false).addBox(-0.2F, 1.13F, -0.63F, 0.4F, 0.96F, 1.26F),
                PartPose.offsetAndRotation(3.02F, 1.86F, -1.97F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(411, 124).mirror(false).addBox(-0.99F, 0F, -0.35F, 1.97F, 1.93F, 0.7F)
                        .texOffs(418, 124).mirror(false).addBox(-0.57F, 1.63F, -0.22F, 1.14F, 1.39F, 0.45F),
                PartPose.offsetAndRotation(0F, 1.86F, -3.02F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(477, 113).mirror(false).addBox(-0.35F, 0F, -0.99F, 0.7F, 1.93F, 1.97F)
                        .texOffs(484, 113).mirror(false).addBox(-0.2F, 1.63F, -0.63F, 0.4F, 1.39F, 1.26F),
                PartPose.offsetAndRotation(3.02F, 1.86F, 0F, 0F, 0F, -0.08F));
        p_left_thigh.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(425, 124).mirror(false).addBox(-0.99F, 0F, -0.35F, 1.97F, 1.34F, 0.7F)
                        .texOffs(499, 129).mirror(false).addBox(-0.57F, 1.13F, -0.22F, 1.14F, 0.96F, 0.45F),
                PartPose.offsetAndRotation(1.97F, 1.86F, -3.02F, -0.08F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(491, 113).mirror(false).addBox(-0.35F, 0F, -0.99F, 0.7F, 1.34F, 1.97F)
                        .texOffs(432, 124).mirror(false).addBox(-0.2F, 1.13F, -0.63F, 0.4F, 0.96F, 1.26F),
                PartPose.offsetAndRotation(3.02F, 1.86F, 1.97F, 0F, 0F, -0.08F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(76, 69).mirror(false).addBox(-2.32F, 0F, -2.44F, 4.64F, 3.83F, 4.87F)
                        .texOffs(476, 80).mirror(false).addBox(-1.86F, 2.9F, -1.86F, 3.71F, 3.83F, 3.71F)
                        .texOffs(494, 90).mirror(false).addBox(-1.74F, 0.46F, 1.39F, 3.48F, 3.02F, 1.51F)
                        .texOffs(261, 106).mirror(false).addBox(-2.09F, -1.51F, -3.13F, 4.18F, 2.55F, 1.16F)
                        .texOffs(439, 124).mirror(false).addBox(-0.7F, -1.16F, -3.71F, 1.39F, 1.74F, 0.81F),
                PartPose.offsetAndRotation(0F, 6.85F, -0.23F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(213, 90).mirror(false).addBox(-2.44F, -0.46F, -2.55F, 4.87F, 0.87F, 5.11F),
                PartPose.offsetAndRotation(0F, 2.2F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(0, 99).mirror(false).addBox(-2.34F, -0.46F, -2.46F, 4.69F, 0.87F, 4.92F),
                PartPose.offsetAndRotation(0F, 3.19F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(21, 99).mirror(false).addBox(-2.25F, -0.46F, -2.37F, 4.5F, 0.87F, 4.73F),
                PartPose.offsetAndRotation(0F, 4.18F, 0F, 0.09F, 0F, 0.12F));
        p_left_shin.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(42, 99).mirror(false).addBox(-2.16F, -0.46F, -2.27F, 4.32F, 0.87F, 4.55F),
                PartPose.offsetAndRotation(0F, 5.16F, 0F, -0.09F, 0F, -0.12F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(97, 69).mirror(false).addBox(-2.34F, 0F, -3.03F, 4.68F, 2.09F, 5.05F)
                        .texOffs(63, 99).mirror(false).addBox(-2.72F, 0.58F, -4.46F, 1.25F, 1.5F, 3.37F)
                        .texOffs(506, 129).mirror(false).addBox(-2.4F, 1.21F, -5.2F, 0.61F, 0.88F, 0.93F)
                        .texOffs(76, 99).mirror(false).addBox(-1.32F, 0.58F, -4.76F, 1.25F, 1.5F, 3.37F)
                        .texOffs(0, 133).mirror(false).addBox(-1F, 1.21F, -5.5F, 0.61F, 0.88F, 0.93F)
                        .texOffs(89, 99).mirror(false).addBox(0.07F, 0.58F, -4.76F, 1.25F, 1.5F, 3.37F)
                        .texOffs(5, 133).mirror(false).addBox(0.39F, 1.21F, -5.5F, 0.61F, 0.88F, 0.93F)
                        .texOffs(102, 99).mirror(false).addBox(1.46F, 0.58F, -4.46F, 1.25F, 1.5F, 3.37F)
                        .texOffs(10, 133).mirror(false).addBox(1.78F, 1.21F, -5.2F, 0.61F, 0.88F, 0.93F)
                        .texOffs(276, 106).mirror(false).addBox(-2.55F, 0.23F, -1.39F, 5.11F, 0.81F, 3.02F),
                PartPose.offsetAndRotation(0F, 5.8F, 0.12F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(76, 44).mirror().addBox(-3.02F, -0.93F, -3.13F, 6.03F, 4.41F, 6.27F)
                        .texOffs(386, 44).mirror().addBox(-2.32F, 2.55F, -2.55F, 4.64F, 4.41F, 5.11F)
                        .texOffs(409, 44).mirror().addBox(-3.13F, -0.81F, -3.25F, 6.27F, 3.25F, 6.5F)
                        .texOffs(115, 99).mirror().addBox(-1.74F, 2.55F, -3.48F, 3.71F, 3.48F, 1.16F),
                PartPose.offsetAndRotation(-3.89F, 1.86F, 0F, -0.32F, 0F, 0.07F));
        p_right_thigh.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(446, 124).mirror(false).addBox(-0.99F, 0F, -0.35F, 1.97F, 1.34F, 0.7F)
                        .texOffs(15, 133).mirror(false).addBox(-0.57F, 1.13F, -0.22F, 1.14F, 0.96F, 0.45F),
                PartPose.offsetAndRotation(-1.97F, 1.86F, -3.02F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(498, 113).mirror(false).addBox(-0.35F, 0F, -0.99F, 0.7F, 1.34F, 1.97F)
                        .texOffs(453, 124).mirror(false).addBox(-0.2F, 1.13F, -0.63F, 0.4F, 0.96F, 1.26F),
                PartPose.offsetAndRotation(-3.02F, 1.86F, -1.97F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(460, 124).mirror(false).addBox(-0.99F, 0F, -0.35F, 1.97F, 1.93F, 0.7F)
                        .texOffs(467, 124).mirror(false).addBox(-0.57F, 1.63F, -0.22F, 1.14F, 1.39F, 0.45F),
                PartPose.offsetAndRotation(0F, 1.86F, -3.02F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(505, 113).mirror(false).addBox(-0.35F, 0F, -0.99F, 0.7F, 1.93F, 1.97F)
                        .texOffs(0, 119).mirror(false).addBox(-0.2F, 1.63F, -0.63F, 0.4F, 1.39F, 1.26F),
                PartPose.offsetAndRotation(-3.02F, 1.86F, 0F, 0F, 0F, 0.08F));
        p_right_thigh.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(474, 124).mirror(false).addBox(-0.99F, 0F, -0.35F, 1.97F, 1.34F, 0.7F)
                        .texOffs(22, 133).mirror(false).addBox(-0.57F, 1.13F, -0.22F, 1.14F, 0.96F, 0.45F),
                PartPose.offsetAndRotation(1.97F, 1.86F, -3.02F, -0.08F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(7, 119).mirror(false).addBox(-0.35F, 0F, -0.99F, 0.7F, 1.34F, 1.97F)
                        .texOffs(481, 124).mirror(false).addBox(-0.2F, 1.13F, -0.63F, 0.4F, 0.96F, 1.26F),
                PartPose.offsetAndRotation(-3.02F, 1.86F, 1.97F, 0F, 0F, 0.08F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(120, 69).mirror().addBox(-2.32F, 0F, -2.44F, 4.64F, 3.83F, 4.87F)
                        .texOffs(493, 80).mirror().addBox(-1.86F, 2.9F, -1.86F, 3.71F, 3.83F, 3.71F)
                        .texOffs(128, 99).mirror().addBox(-1.74F, 0.46F, 1.39F, 3.48F, 3.02F, 1.51F)
                        .texOffs(297, 106).mirror().addBox(-2.09F, -1.51F, -3.13F, 4.18F, 2.55F, 1.16F)
                        .texOffs(488, 124).mirror().addBox(-0.7F, -1.16F, -3.71F, 1.39F, 1.74F, 0.81F),
                PartPose.offsetAndRotation(0F, 6.85F, -0.23F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(236, 90).mirror().addBox(-2.44F, -0.46F, -2.55F, 4.87F, 0.87F, 5.11F),
                PartPose.offsetAndRotation(0F, 2.2F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(141, 99).mirror().addBox(-2.34F, -0.46F, -2.46F, 4.69F, 0.87F, 4.92F),
                PartPose.offsetAndRotation(0F, 3.19F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(162, 99).mirror().addBox(-2.25F, -0.46F, -2.37F, 4.5F, 0.87F, 4.73F),
                PartPose.offsetAndRotation(0F, 4.18F, 0F, 0.09F, 0F, 0.12F));
        p_right_shin.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(183, 99).mirror().addBox(-2.16F, -0.46F, -2.27F, 4.32F, 0.87F, 4.55F),
                PartPose.offsetAndRotation(0F, 5.16F, 0F, -0.09F, 0F, -0.12F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(141, 69).mirror().addBox(-2.34F, 0F, -3.03F, 4.68F, 2.09F, 5.05F)
                        .texOffs(204, 99).mirror().addBox(-2.72F, 0.58F, -4.46F, 1.25F, 1.5F, 3.37F)
                        .texOffs(29, 133).mirror().addBox(-2.4F, 1.21F, -5.2F, 0.61F, 0.88F, 0.93F)
                        .texOffs(217, 99).mirror().addBox(-1.32F, 0.58F, -4.76F, 1.25F, 1.5F, 3.37F)
                        .texOffs(34, 133).mirror().addBox(-1F, 1.21F, -5.5F, 0.61F, 0.88F, 0.93F)
                        .texOffs(230, 99).mirror().addBox(0.07F, 0.58F, -4.76F, 1.25F, 1.5F, 3.37F)
                        .texOffs(39, 133).mirror().addBox(0.39F, 1.21F, -5.5F, 0.61F, 0.88F, 0.93F)
                        .texOffs(243, 99).mirror().addBox(1.46F, 0.58F, -4.46F, 1.25F, 1.5F, 3.37F)
                        .texOffs(44, 133).mirror().addBox(1.78F, 1.21F, -5.2F, 0.61F, 0.88F, 0.93F)
                        .texOffs(312, 106).mirror().addBox(-2.55F, 0.23F, -1.39F, 5.11F, 0.81F, 3.02F),
                PartPose.offsetAndRotation(0F, 5.8F, 0.12F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(9, 0).mirror(false).addBox(-6.77F, -8.36F, -4.41F, 13.54F, 9.05F, 8.82F)
                        .texOffs(339, 57).mirror(false).addBox(-5.26F, -7.43F, -5.45F, 10.53F, 7.43F, 1.62F)
                        .texOffs(0, 90).mirror(false).addBox(-4.26F, -5.34F, -6.27F, 8.52F, 5.11F, 1.62F)
                        .texOffs(49, 133).mirror(false).addBox(-0.41F, -2.79F, -6.5F, 0.81F, 0.81F, 0.46F)
                        .texOffs(115, 29).mirror(false).addBox(5.77F, -6.5F, -3.02F, 1.75F, 5.11F, 6.03F)
                        .texOffs(134, 29).mirror().addBox(-7.52F, -6.5F, -3.02F, 1.75F, 5.11F, 6.03F),
                PartPose.offsetAndRotation(0F, -1.86F, 0.23F, 0.32F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(71, 0).mirror(false).addBox(-9.53F, -10.68F, -4.87F, 19.05F, 6.96F, 9.98F)
                        .texOffs(199, 0).mirror(false).addBox(-8.02F, -4.18F, -4.64F, 16.04F, 4.87F, 9.28F)
                        .texOffs(256, 99).mirror(false).addBox(7.02F, -4.41F, -4.18F, 2.01F, 1.04F, 3.71F)
                        .texOffs(271, 99).mirror(false).addBox(7.02F, -2.9F, -3.71F, 2.01F, 1.04F, 3.71F)
                        .texOffs(286, 99).mirror(false).addBox(7.02F, -1.39F, -3.25F, 2.01F, 1.04F, 3.71F)
                        .texOffs(301, 99).mirror().addBox(-9.02F, -4.41F, -4.18F, 2.01F, 1.04F, 3.71F)
                        .texOffs(316, 99).mirror().addBox(-9.02F, -2.9F, -3.71F, 2.01F, 1.04F, 3.71F)
                        .texOffs(331, 99).mirror().addBox(-9.02F, -1.39F, -3.25F, 2.01F, 1.04F, 3.71F)
                        .texOffs(438, 44).mirror(false).addBox(-4.26F, -13.46F, -2.55F, 8.52F, 3.25F, 6.96F)
                        .texOffs(14, 119).mirror(false).addBox(-2.32F, -7.66F, -7.43F, 3.95F, 2.32F, 0.58F)
                        .texOffs(471, 44).mirror(false).addBox(-8.59F, -9.98F, 4.87F, 17.18F, 8.82F, 1.39F),
                PartPose.offsetAndRotation(0F, -7.66F, 0F, 0.1F, 0F, 0F));
        p_chest.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(259, 90).mirror(false).addBox(0F, 0F, -1.16F, 7.77F, 4.64F, 1.62F)
                        .texOffs(54, 133).mirror(false).addBox(4.51F, 3.25F, -1.33F, 0.93F, 0.81F, 0.46F)
                        .texOffs(59, 133).mirror(false).addBox(0.35F, 4.53F, -0.93F, 7.02F, 0.46F, 0.93F),
                PartPose.offsetAndRotation(0.23F, -9.98F, -4.87F, 0.05F, -0.1F, 0F));
        p_chest.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(164, 69).mirror(false).addBox(0F, 0F, -0.46F, 7.77F, 6.27F, 1.39F),
                PartPose.offsetAndRotation(0.46F, -10.21F, 4.87F, 0F, 0.12F, 0F));
        p_chest.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(366, 57).mirror(false).addBox(0F, -1.62F, -3.48F, 7.02F, 2.79F, 6.96F),
                PartPose.offsetAndRotation(1.86F, -10.91F, 0.46F, 0F, 0F, 0.32F));
        p_chest.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(280, 90).mirror().addBox(-7.77F, 0F, -1.16F, 7.77F, 4.64F, 1.62F)
                        .texOffs(78, 133).mirror().addBox(-5.44F, 3.25F, -1.33F, 0.93F, 0.81F, 0.46F)
                        .texOffs(83, 133).mirror().addBox(-7.37F, 4.53F, -0.93F, 7.02F, 0.46F, 0.93F),
                PartPose.offsetAndRotation(-0.23F, -9.98F, -4.87F, 0.05F, 0.1F, 0F));
        p_chest.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(185, 69).mirror().addBox(-7.77F, 0F, -0.46F, 7.77F, 6.27F, 1.39F),
                PartPose.offsetAndRotation(-0.46F, -10.21F, 4.87F, 0F, -0.12F, 0F));
        p_chest.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(397, 57).mirror().addBox(-7.02F, -1.62F, -3.48F, 7.02F, 2.79F, 6.96F),
                PartPose.offsetAndRotation(-1.86F, -10.91F, 0.46F, 0F, 0F, -0.32F));
        p_chest.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(25, 119).mirror(false).addBox(-0.81F, -0.81F, -0.46F, 1.62F, 1.62F, 1.16F),
                PartPose.offsetAndRotation(0F, -11.84F, 5.45F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(34, 119).mirror(false).addBox(-0.81F, -0.81F, -0.46F, 1.62F, 1.62F, 1.16F),
                PartPose.offsetAndRotation(0F, -9.28F, 5.92F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(43, 119).mirror(false).addBox(-0.81F, -0.81F, -0.46F, 1.62F, 1.62F, 1.16F),
                PartPose.offsetAndRotation(0F, -6.73F, 5.92F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(52, 119).mirror(false).addBox(-0.81F, -0.81F, -0.46F, 1.62F, 1.62F, 1.16F),
                PartPose.offsetAndRotation(0F, -4.18F, 5.45F, -0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(61, 119).mirror(false).addBox(-0.81F, -0.81F, -0.46F, 1.62F, 1.62F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.62F, 5.45F, -0.3F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 57).mirror(false).addBox(-3.71F, -3.02F, -3.71F, 7.43F, 3.95F, 6.27F),
                PartPose.offsetAndRotation(0F, -11.37F, -3.48F, -0.16F, 0F, 0F));
        p_neck.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(346, 99).mirror(false).addBox(-0.7F, 0F, -0.58F, 1.39F, 3.95F, 1.39F),
                PartPose.offsetAndRotation(2.55F, -2.79F, -3.48F, 0F, 0F, -0.25F));
        p_neck.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(355, 99).mirror().addBox(-0.7F, 0F, -0.58F, 1.39F, 3.95F, 1.39F),
                PartPose.offsetAndRotation(-2.55F, -2.79F, -3.48F, 0F, 0F, 0.25F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(147, 0).mirror(false).addBox(-4.41F, -8.12F, -4.64F, 8.82F, 6.27F, 8.59F)
                        .texOffs(206, 69).mirror(false).addBox(-3.6F, -8.94F, -3.71F, 7.19F, 1.16F, 6.73F)
                        .texOffs(237, 69).mirror(false).addBox(-3.71F, -3.02F, -5.34F, 7.43F, 2.2F, 5.11F)
                        .texOffs(333, 106).mirror(false).addBox(-3.25F, -1.28F, -5.11F, 6.5F, 0.7F, 3.95F)
                        .texOffs(23, 90).mirror(false).addBox(3.95F, -3.71F, -3.48F, 1.04F, 3.95F, 3.95F)
                        .texOffs(36, 90).mirror().addBox(-4.99F, -3.71F, -3.48F, 1.04F, 3.95F, 3.95F),
                PartPose.offsetAndRotation(0F, -2.55F, -1.86F, -0.26F, 0F, 0F));
        PartDefinition p_d55 = p_head.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(70, 119).mirror(false).addBox(-1.39F, -0.93F, -0.35F, 2.79F, 1.97F, 1.16F)
                        .texOffs(495, 124).mirror(false).addBox(-0.93F, -0.52F, -0.75F, 1.86F, 1.04F, 0.7F)
                        .texOffs(502, 124).mirror(false).addBox(-0.22F, -0.52F, -0.87F, 0.45F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(2.2F, -4.99F, -4.76F, 0F, -0.16F, -0.26F));
        p_d55.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(81, 119).mirror(false).addBox(-1.09F, 0F, -0.74F, 2.18F, 1.37F, 1.25F),
                PartPose.offsetAndRotation(0F, -0.68F, -0.41F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(356, 106).mirror(false).addBox(-1.74F, -0.87F, -1.1F, 3.48F, 1.16F, 2.2F)
                        .texOffs(0, 129).mirror(false).addBox(-1.04F, -1.45F, -0.46F, 2.32F, 0.81F, 1.74F),
                PartPose.offsetAndRotation(2.2F, -5.84F, -4.87F, 0.12F, -0.16F, -0.36F));
        p_head.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(92, 119).mirror(false).addBox(-1.51F, -0.7F, -0.58F, 2.79F, 1.51F, 1.86F),
                PartPose.offsetAndRotation(3.13F, -3.37F, -4.87F, 0.1F, -0.4F, 0.2F));
        p_head.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(11, 129).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 1.62F, 0.46F),
                PartPose.offsetAndRotation(1.28F, -2.79F, -5.45F, 0F, 0F, -0.25F));
        p_head.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(102, 133).mirror(false).addBox(-0.32F, 0F, -0.32F, 0.64F, 0.56F, 0.64F)
                        .texOffs(107, 133).mirror(false).addBox(-0.19F, 0.46F, -0.19F, 0.38F, 0.46F, 0.38F),
                PartPose.offsetAndRotation(0.58F, -1.04F, -5.11F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(112, 133).mirror(false).addBox(-0.32F, 0F, -0.32F, 0.64F, 0.45F, 0.64F)
                        .texOffs(117, 133).mirror(false).addBox(-0.19F, 0.38F, -0.19F, 0.38F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(1.51F, -1.04F, -5.11F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(122, 133).mirror(false).addBox(-0.32F, 0F, -0.32F, 0.64F, 0.35F, 0.64F)
                        .texOffs(127, 133).mirror(false).addBox(-0.19F, 0.29F, -0.19F, 0.38F, 0.29F, 0.38F),
                PartPose.offsetAndRotation(2.44F, -1.04F, -5.11F, 0F, 0F, 0F));
        PartDefinition p_d62 = p_head.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(103, 119).mirror().addBox(-1.39F, -0.93F, -0.35F, 2.79F, 1.97F, 1.16F)
                        .texOffs(16, 129).mirror().addBox(-0.93F, -0.52F, -0.75F, 1.86F, 1.04F, 0.7F)
                        .texOffs(23, 129).mirror().addBox(-0.22F, -0.52F, -0.87F, 0.45F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(-2.2F, -4.99F, -4.76F, 0F, 0.16F, 0.26F));
        p_d62.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(114, 119).mirror(false).addBox(-1.09F, 0F, -0.74F, 2.18F, 1.37F, 1.25F),
                PartPose.offsetAndRotation(0F, -0.68F, -0.41F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(371, 106).mirror().addBox(-1.74F, -0.87F, -1.1F, 3.48F, 1.16F, 2.2F)
                        .texOffs(28, 129).mirror().addBox(-1.04F, -1.45F, -0.46F, 2.32F, 0.81F, 1.74F),
                PartPose.offsetAndRotation(-2.2F, -5.84F, -4.87F, 0.12F, 0.16F, 0.36F));
        p_head.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(125, 119).mirror().addBox(-1.28F, -0.7F, -0.58F, 2.79F, 1.51F, 1.86F),
                PartPose.offsetAndRotation(-3.13F, -3.37F, -4.87F, 0.1F, 0.4F, -0.2F));
        p_head.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(39, 129).mirror(false).addBox(-0.23F, 0F, -0.23F, 0.46F, 1.62F, 0.46F),
                PartPose.offsetAndRotation(-1.28F, -2.79F, -5.45F, 0F, 0F, 0.25F));
        p_head.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(132, 133).mirror(false).addBox(-0.32F, 0F, -0.32F, 0.64F, 0.56F, 0.64F)
                        .texOffs(137, 133).mirror(false).addBox(-0.19F, 0.46F, -0.19F, 0.38F, 0.46F, 0.38F),
                PartPose.offsetAndRotation(-0.58F, -1.04F, -5.11F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(142, 133).mirror(false).addBox(-0.32F, 0F, -0.32F, 0.64F, 0.45F, 0.64F)
                        .texOffs(147, 133).mirror(false).addBox(-0.19F, 0.38F, -0.19F, 0.38F, 0.38F, 0.38F),
                PartPose.offsetAndRotation(-1.51F, -1.04F, -5.11F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(152, 133).mirror(false).addBox(-0.32F, 0F, -0.32F, 0.64F, 0.35F, 0.64F)
                        .texOffs(157, 133).mirror(false).addBox(-0.19F, 0.29F, -0.19F, 0.38F, 0.29F, 0.38F),
                PartPose.offsetAndRotation(-2.44F, -1.04F, -5.11F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(386, 106).mirror(false).addBox(-0.93F, 0F, -1.04F, 1.86F, 2.09F, 1.39F)
                        .texOffs(136, 119).mirror(false).addBox(-1.74F, 1.16F, -1.39F, 3.48F, 1.39F, 1.86F)
                        .texOffs(162, 133).mirror(false).addBox(-1.16F, 0.23F, -1.22F, 2.32F, 0.46F, 0.7F)
                        .texOffs(171, 133).mirror(false).addBox(0.41F, 1.74F, -1.57F, 0.81F, 0.58F, 0.46F)
                        .texOffs(176, 133).mirror().addBox(-1.22F, 1.74F, -1.57F, 0.81F, 0.58F, 0.46F),
                PartPose.offsetAndRotation(0F, -5.11F, -4.76F, -0.14F, 0F, 0F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(44, 129).mirror(false).addBox(-0.7F, 0.58F, 1.39F, 1.39F, 1.28F, 0.58F)
                        .texOffs(181, 133).mirror(false).addBox(-0.7F, 0.7F, 2.44F, 1.39F, 0.93F, 0.46F),
                PartPose.offsetAndRotation(4.41F, -5.34F, -0.46F, 0.15F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(364, 99).mirror(false).addBox(-0.41F, -0.7F, 0F, 0.81F, 1.39F, 3.78F)
                        .texOffs(149, 119).mirror(false).addBox(0.35F, -0.35F, 0.46F, 0.23F, 0.7F, 2.2F),
                PartPose.offsetAndRotation(0F, 0.12F, 0F, -0.25F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(375, 99).mirror(false).addBox(-0.41F, -0.7F, 0F, 0.81F, 1.39F, 3.99F)
                        .texOffs(158, 119).mirror(false).addBox(0.35F, -0.35F, 0.46F, 0.23F, 0.7F, 2.32F),
                PartPose.offsetAndRotation(0F, 0.12F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(395, 106).mirror(false).addBox(-0.41F, -0.7F, 0F, 0.81F, 1.39F, 2.95F)
                        .texOffs(51, 129).mirror(false).addBox(0.35F, -0.35F, 0.46F, 0.23F, 0.7F, 1.74F),
                PartPose.offsetAndRotation(0F, 0.12F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(58, 129).mirror().addBox(-0.7F, 0.58F, 1.39F, 1.39F, 1.28F, 0.58F)
                        .texOffs(188, 133).mirror().addBox(-0.7F, 0.7F, 2.44F, 1.39F, 0.93F, 0.46F),
                PartPose.offsetAndRotation(-4.41F, -5.34F, -0.46F, 0.15F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(386, 99).mirror().addBox(-0.41F, -0.7F, 0F, 0.81F, 1.39F, 3.78F)
                        .texOffs(167, 119).mirror().addBox(-0.58F, -0.35F, 0.46F, 0.23F, 0.7F, 2.2F),
                PartPose.offsetAndRotation(0F, 0.12F, 0F, -0.25F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(397, 99).mirror().addBox(-0.41F, -0.7F, 0F, 0.81F, 1.39F, 3.99F)
                        .texOffs(176, 119).mirror().addBox(-0.58F, -0.35F, 0.46F, 0.23F, 0.7F, 2.32F),
                PartPose.offsetAndRotation(0F, 0.12F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(404, 106).mirror().addBox(-0.41F, -0.7F, 0F, 0.81F, 1.39F, 2.95F)
                        .texOffs(65, 129).mirror().addBox(-0.58F, -0.35F, 0.46F, 0.23F, 0.7F, 1.74F),
                PartPose.offsetAndRotation(0F, 0.12F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(49, 90).mirror(false).addBox(-4.29F, 0.35F, -3.02F, 8.59F, 2.79F, 4.41F)
                        .texOffs(408, 99).mirror(false).addBox(-3.6F, 0.46F, -5.11F, 7.19F, 2.55F, 2.55F)
                        .texOffs(185, 119).mirror(false).addBox(-1.97F, 1.62F, -5.8F, 3.95F, 1.62F, 1.39F)
                        .texOffs(72, 129).mirror(false).addBox(-3.37F, 0F, -5.34F, 6.73F, 0.7F, 1.04F)
                        .texOffs(413, 106).mirror(false).addBox(-2.79F, -0.12F, -4.41F, 5.57F, 0.58F, 3.95F)
                        .texOffs(91, 129).mirror(false).addBox(1.97F, -0.7F, -5.57F, 1.74F, 0.52F, 1.74F)
                        .texOffs(100, 129).mirror(false).addBox(-3.71F, -0.7F, -5.57F, 1.74F, 0.52F, 1.74F),
                PartPose.offsetAndRotation(0F, -1.39F, -1.39F, 0F, 0F, 0F));
        PartDefinition p_d76 = p_jaw.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(434, 106).mirror(false).addBox(-0.75F, -1.74F, -0.75F, 1.51F, 2.09F, 1.51F),
                PartPose.offsetAndRotation(2.67F, 0.35F, -4.64F, 0.12F, 0F, 0.14F));
        PartDefinition p_d77 = p_d76.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(198, 119).mirror(false).addBox(-0.58F, -1.62F, -0.58F, 1.16F, 1.97F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.57F, 0F, 0.18F, 0F, 0.12F));
        p_d77.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(109, 129).mirror(false).addBox(-0.32F, -1.28F, -0.32F, 0.64F, 1.62F, 0.64F),
                PartPose.offsetAndRotation(0F, -1.45F, 0F, 0.18F, 0F, 0.1F));
        p_jaw.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(195, 133).mirror(false).addBox(-0.35F, -0.56F, -0.35F, 0.7F, 0.56F, 0.7F)
                        .texOffs(200, 133).mirror(false).addBox(-0.21F, -0.93F, -0.21F, 0.42F, 0.46F, 0.42F),
                PartPose.offsetAndRotation(0.52F, 0.12F, -4.99F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(205, 133).mirror(false).addBox(-0.35F, -0.42F, -0.35F, 0.7F, 0.42F, 0.7F)
                        .texOffs(210, 133).mirror(false).addBox(-0.21F, -0.7F, -0.21F, 0.42F, 0.35F, 0.42F),
                PartPose.offsetAndRotation(1.45F, 0.12F, -4.99F, 0F, 0F, 0F));
        PartDefinition p_d81 = p_jaw.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(443, 106).mirror().addBox(-0.75F, -1.74F, -0.75F, 1.51F, 2.09F, 1.51F),
                PartPose.offsetAndRotation(-2.67F, 0.35F, -4.64F, 0.12F, 0F, -0.14F));
        PartDefinition p_d82 = p_d81.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(207, 119).mirror().addBox(-0.58F, -1.62F, -0.58F, 1.16F, 1.97F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.57F, 0F, 0.18F, 0F, -0.12F));
        p_d82.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(114, 129).mirror().addBox(-0.32F, -1.28F, -0.32F, 0.64F, 1.62F, 0.64F),
                PartPose.offsetAndRotation(0F, -1.45F, 0F, 0.18F, 0F, -0.1F));
        p_jaw.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(215, 133).mirror(false).addBox(-0.35F, -0.56F, -0.35F, 0.7F, 0.56F, 0.7F)
                        .texOffs(220, 133).mirror(false).addBox(-0.21F, -0.93F, -0.21F, 0.42F, 0.46F, 0.42F),
                PartPose.offsetAndRotation(-0.52F, 0.12F, -4.99F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(225, 133).mirror(false).addBox(-0.35F, -0.42F, -0.35F, 0.7F, 0.42F, 0.7F)
                        .texOffs(230, 133).mirror(false).addBox(-0.21F, -0.7F, -0.21F, 0.42F, 0.35F, 0.42F),
                PartPose.offsetAndRotation(-1.45F, 0.12F, -4.99F, 0F, 0F, 0F));
        PartDefinition p_helm = p_head.addOrReplaceChild("helm", CubeListBuilder.create()
                        .texOffs(105, 44).mirror(false).addBox(-5.18F, 0.62F, -4.95F, 10.35F, 1.18F, 9.89F)
                        .texOffs(312, 0).mirror(false).addBox(-3.73F, 0.62F, -5.53F, 7.45F, 1.01F, 11.05F)
                        .texOffs(428, 57).mirror(false).addBox(-5.76F, 0.62F, -3.56F, 11.51F, 1.01F, 7.12F)
                        .texOffs(31, 57).mirror(false).addBox(-4.62F, -0.39F, -4.41F, 9.24F, 1.18F, 8.83F)
                        .texOffs(148, 44).mirror(false).addBox(-3.33F, -0.39F, -4.99F, 6.65F, 1.01F, 9.99F)
                        .texOffs(266, 69).mirror(false).addBox(-5.2F, -0.39F, -3.18F, 10.4F, 1.01F, 6.36F)
                        .texOffs(78, 90).mirror(false).addBox(-3.13F, -1.39F, -2.99F, 6.27F, 1.18F, 5.99F)
                        .texOffs(469, 57).mirror(false).addBox(-2.26F, -1.39F, -3.57F, 4.51F, 1.01F, 7.15F)
                        .texOffs(301, 90).mirror(false).addBox(-3.71F, -1.39F, -2.16F, 7.43F, 1.01F, 4.31F)
                        .texOffs(153, 29).mirror(false).addBox(-5.45F, 0.7F, -5.22F, 10.91F, 1.28F, 10.21F)
                        .texOffs(235, 133).mirror(false).addBox(1.39F, 0.99F, -5.51F, 0.7F, 0.7F, 0.58F)
                        .texOffs(240, 133).mirror(false).addBox(2.9F, 0.99F, -5.51F, 0.7F, 0.7F, 0.58F)
                        .texOffs(245, 133).mirror(false).addBox(4.41F, 0.99F, -5.51F, 0.7F, 0.7F, 0.58F)
                        .texOffs(250, 133).mirror().addBox(-2.09F, 0.99F, -5.51F, 0.7F, 0.7F, 0.58F)
                        .texOffs(255, 133).mirror().addBox(-3.6F, 0.99F, -5.51F, 0.7F, 0.7F, 0.58F)
                        .texOffs(260, 133).mirror().addBox(-5.11F, 0.99F, -5.51F, 0.7F, 0.7F, 0.58F),
                PartPose.offsetAndRotation(0F, -8.36F, -0.46F, 0F, 0F, 0F));
        p_helm.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(496, 57).mirror(false).addBox(-0.81F, -3.02F, -0.58F, 1.62F, 7.19F, 1.04F),
                PartPose.offsetAndRotation(0F, 0.7F, -5.22F, 0.05F, 0F, 0F));
        p_helm.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(216, 119).mirror(false).addBox(-0.58F, -1.65F, -0.58F, 1.16F, 1.76F, 1.16F)
                        .texOffs(265, 133).mirror(false).addBox(-0.42F, -2.3F, -0.42F, 0.84F, 0.8F, 0.84F)
                        .texOffs(270, 133).mirror(false).addBox(-0.21F, -2.67F, -0.21F, 0.42F, 0.53F, 0.42F),
                PartPose.offsetAndRotation(0F, -1.16F, -3.95F, -0.5F, 0F, 0F));
        p_helm.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(225, 119).mirror(false).addBox(-0.58F, -1.87F, -0.58F, 1.16F, 1.99F, 1.16F)
                        .texOffs(275, 133).mirror(false).addBox(-0.42F, -2.59F, -0.42F, 0.84F, 0.91F, 0.84F)
                        .texOffs(280, 133).mirror(false).addBox(-0.21F, -3.02F, -0.21F, 0.42F, 0.6F, 0.42F),
                PartPose.offsetAndRotation(0F, -1.45F, -1.97F, -0.5F, 0F, 0F));
        p_helm.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(234, 119).mirror(false).addBox(-0.58F, -1.65F, -0.58F, 1.16F, 1.76F, 1.16F)
                        .texOffs(285, 133).mirror(false).addBox(-0.42F, -2.3F, -0.42F, 0.84F, 0.8F, 0.84F)
                        .texOffs(290, 133).mirror(false).addBox(-0.21F, -2.67F, -0.21F, 0.42F, 0.53F, 0.42F),
                PartPose.offsetAndRotation(0F, -1.74F, 0F, -0.5F, 0F, 0F));
        p_helm.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(243, 119).mirror(false).addBox(-0.58F, -1.44F, -0.58F, 1.16F, 1.53F, 1.16F)
                        .texOffs(295, 133).mirror(false).addBox(-0.42F, -2F, -0.42F, 0.84F, 0.7F, 0.84F)
                        .texOffs(300, 133).mirror(false).addBox(-0.21F, -2.32F, -0.21F, 0.42F, 0.46F, 0.42F),
                PartPose.offsetAndRotation(0F, -1.45F, 1.97F, -0.5F, 0F, 0F));
        p_helm.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(252, 119).mirror(false).addBox(-0.58F, -1.22F, -0.58F, 1.16F, 1.3F, 1.16F)
                        .texOffs(305, 133).mirror(false).addBox(-0.42F, -1.7F, -0.42F, 0.84F, 0.59F, 0.84F)
                        .texOffs(310, 133).mirror(false).addBox(-0.21F, -1.97F, -0.21F, 0.42F, 0.39F, 0.42F),
                PartPose.offsetAndRotation(0F, -1.16F, 3.95F, -0.5F, 0F, 0F));
        p_helm.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(0, 69).mirror(false).addBox(-0.46F, 0F, -2.79F, 1.04F, 3.95F, 5.34F)
                        .texOffs(328, 90).mirror(false).addBox(-0.7F, 3.71F, -3.25F, 1.04F, 2.32F, 3.48F)
                        .texOffs(341, 90).mirror(false).addBox(-0.58F, -0.23F, -3.02F, 1.28F, 0.58F, 5.8F)
                        .texOffs(261, 119).mirror(false).addBox(0.35F, 1.39F, -0.7F, 0.58F, 1.16F, 1.16F),
                PartPose.offsetAndRotation(4.76F, 1.62F, -1.62F, 0F, 0F, 0.03F));
        PartDefinition p_left_horn = p_helm.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(431, 99).mirror(false).addBox(-1.51F, -0.93F, -1.51F, 3.02F, 1.62F, 3.02F)
                        .texOffs(358, 90).mirror(false).addBox(-1.16F, -3.02F, -1.16F, 2.32F, 3.02F, 2.32F)
                        .texOffs(268, 119).mirror(false).addBox(-1.28F, -2.55F, -1.28F, 2.55F, 0.58F, 2.55F),
                PartPose.offsetAndRotation(5.11F, -0.46F, 0.46F, 0.3F, 0F, 1.2F));
        p_left_horn.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(448, 99).mirror(false).addBox(-1.04F, -2.55F, -1.04F, 2.09F, 2.9F, 2.09F),
                PartPose.offsetAndRotation(0F, -2.79F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_left_horn_tip = p_left_horn.addOrReplaceChild("left_horn_tip", CubeListBuilder.create()
                        .texOffs(452, 106).mirror(false).addBox(-0.81F, -2.55F, -0.81F, 1.62F, 2.9F, 1.62F),
                PartPose.offsetAndRotation(-0.58F, -5.11F, 0F, 0F, 0F, -0.7F));
        p_left_horn_tip.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(281, 119).mirror(false).addBox(-0.49F, -2.55F, -0.49F, 0.97F, 2.79F, 0.97F),
                PartPose.offsetAndRotation(0F, -2.32F, 0F, 0F, 0F, -0.25F));
        p_helm.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(17, 69).mirror().addBox(-0.58F, 0F, -2.79F, 1.04F, 3.95F, 5.34F)
                        .texOffs(371, 90).mirror().addBox(-0.35F, 3.71F, -3.25F, 1.04F, 2.32F, 3.48F)
                        .texOffs(384, 90).mirror().addBox(-0.7F, -0.23F, -3.02F, 1.28F, 0.58F, 5.8F)
                        .texOffs(286, 119).mirror().addBox(-0.93F, 1.39F, -0.7F, 0.58F, 1.16F, 1.16F),
                PartPose.offsetAndRotation(-4.76F, 1.62F, -1.62F, 0F, 0F, -0.03F));
        PartDefinition p_right_horn = p_helm.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(461, 99).mirror().addBox(-1.51F, -0.93F, -1.51F, 3.02F, 1.62F, 3.02F)
                        .texOffs(401, 90).mirror().addBox(-1.16F, -3.02F, -1.16F, 2.32F, 3.02F, 2.32F)
                        .texOffs(293, 119).mirror().addBox(-1.28F, -2.55F, -1.28F, 2.55F, 0.58F, 2.55F),
                PartPose.offsetAndRotation(-5.11F, -0.46F, 0.46F, 0.3F, 0F, -1.2F));
        p_right_horn.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(478, 99).mirror().addBox(-1.04F, -2.55F, -1.04F, 2.09F, 2.9F, 2.09F),
                PartPose.offsetAndRotation(0F, -2.79F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_right_horn_tip = p_right_horn.addOrReplaceChild("right_horn_tip", CubeListBuilder.create()
                        .texOffs(461, 106).mirror().addBox(-0.81F, -2.55F, -0.81F, 1.62F, 2.9F, 1.62F),
                PartPose.offsetAndRotation(0.58F, -5.11F, 0F, 0F, 0F, 0.7F));
        p_right_horn_tip.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(306, 119).mirror().addBox(-0.49F, -2.55F, -0.49F, 0.97F, 2.79F, 0.97F),
                PartPose.offsetAndRotation(0F, -2.32F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(353, 0).mirror(false).addBox(-3.48F, -2.79F, -3.6F, 6.96F, 5.8F, 7.19F)
                        .texOffs(183, 44).mirror(false).addBox(-3.25F, 2.32F, -3.37F, 6.5F, 4.41F, 6.73F)
                        .texOffs(70, 57).mirror(false).addBox(-2.67F, 5.8F, -2.79F, 5.34F, 4.41F, 5.57F)
                        .texOffs(414, 90).mirror(false).addBox(-2.32F, 2.32F, -3.95F, 4.64F, 4.18F, 1.39F),
                PartPose.offsetAndRotation(10.97F, -9.28F, 0F, -0.38F, 0F, -0.16F));
        p_left_arm.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(303, 69).mirror(false).addBox(-3.42F, -0.35F, -3.71F, 6.85F, 0.58F, 7.19F),
                PartPose.offsetAndRotation(0F, 3.48F, 0F, 0.05F, 0F, 0.08F));
        p_left_arm.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(334, 69).mirror(false).addBox(-3.42F, -0.35F, -3.71F, 6.85F, 0.58F, 7.19F),
                PartPose.offsetAndRotation(0F, 4.64F, 0F, 0.05F, 0F, 0.08F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(491, 99).mirror(false).addBox(-1.86F, -0.93F, 1.39F, 3.71F, 2.09F, 2.09F)
                        .texOffs(198, 29).mirror(false).addBox(-3.02F, 0F, -3.13F, 6.03F, 5.22F, 6.27F)
                        .texOffs(95, 57).mirror(false).addBox(-2.2F, 4.29F, -2.32F, 4.41F, 5.22F, 4.64F)
                        .texOffs(227, 29).mirror(false).addBox(-3.48F, 0.23F, -3.6F, 6.96F, 4.18F, 7.19F)
                        .texOffs(365, 69).mirror(false).addBox(-3.71F, 0.12F, -3.83F, 7.43F, 0.64F, 7.66F)
                        .texOffs(398, 69).mirror(false).addBox(-3.71F, 3.89F, -3.83F, 7.43F, 0.64F, 7.66F)
                        .texOffs(470, 106).mirror(false).addBox(-1.11F, 0.7F, -4.18F, 2.23F, 3.25F, 0.81F),
                PartPose.offsetAndRotation(0F, 9.98F, 0.23F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(431, 69).mirror(false).addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 4.41F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(460, 69).mirror(false).addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 5.57F, 0F, -0.1F, 0F, -0.1F));
        p_left_forearm.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(0, 80).mirror(false).addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 6.73F, 0F, 0.1F, 0F, 0.1F));
        p_left_forearm.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(29, 80).mirror(false).addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 7.89F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(34, 69).mirror(false).addBox(-1.71F, -0.23F, -2.8F, 3.42F, 3.02F, 5.61F),
                PartPose.offsetAndRotation(0F, 9.05F, 0F, 0F, 0F, 0F));
        PartDefinition p_d104 = p_left_hand.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(311, 119).mirror(false).addBox(-0.59F, 0F, -0.59F, 1.18F, 1.75F, 1.18F),
                PartPose.offsetAndRotation(0.32F, 2.67F, -2.1F, -0.105F, 0F, 0.248F));
        p_d104.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(320, 119).mirror(false).addBox(-0.5F, 0F, -0.5F, 1.01F, 1.59F, 1.01F)
                        .texOffs(315, 133).mirror(false).addBox(-0.31F, 1.46F, -0.31F, 0.62F, 0.93F, 0.62F),
                PartPose.offsetAndRotation(0F, 1.59F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d106 = p_left_hand.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(479, 106).mirror(false).addBox(-0.59F, 0F, -0.59F, 1.18F, 2.03F, 1.18F),
                PartPose.offsetAndRotation(0.32F, 2.67F, -0.7F, -0.035F, 0F, 0.248F));
        p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(329, 119).mirror(false).addBox(-0.5F, 0F, -0.5F, 1.01F, 1.84F, 1.01F)
                        .texOffs(320, 133).mirror(false).addBox(-0.31F, 1.7F, -0.31F, 0.62F, 0.93F, 0.62F),
                PartPose.offsetAndRotation(0F, 1.84F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d108 = p_left_hand.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(488, 106).mirror(false).addBox(-0.59F, 0F, -0.59F, 1.18F, 2.03F, 1.18F),
                PartPose.offsetAndRotation(0.32F, 2.67F, 0.7F, 0.035F, 0F, 0.248F));
        p_d108.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(338, 119).mirror(false).addBox(-0.5F, 0F, -0.5F, 1.01F, 1.84F, 1.01F)
                        .texOffs(325, 133).mirror(false).addBox(-0.31F, 1.7F, -0.31F, 0.62F, 0.93F, 0.62F),
                PartPose.offsetAndRotation(0F, 1.84F, 0F, 0F, 0F, 0.45F));
        PartDefinition p_d110 = p_left_hand.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(347, 119).mirror(false).addBox(-0.59F, 0F, -0.59F, 1.18F, 1.75F, 1.18F),
                PartPose.offsetAndRotation(0.32F, 2.67F, 2.1F, 0.105F, 0F, 0.248F));
        p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(356, 119).mirror(false).addBox(-0.5F, 0F, -0.5F, 1.01F, 1.59F, 1.01F)
                        .texOffs(330, 133).mirror(false).addBox(-0.31F, 1.46F, -0.31F, 0.62F, 0.93F, 0.62F),
                PartPose.offsetAndRotation(0F, 1.59F, 0F, 0F, 0F, 0.45F));
        p_left_hand.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(497, 106).mirror(false).addBox(-0.63F, 0F, -0.63F, 1.26F, 2.45F, 1.26F)
                        .texOffs(335, 133).mirror(false).addBox(-0.35F, 2.29F, -0.35F, 0.7F, 0.74F, 0.7F),
                PartPose.offsetAndRotation(-0.53F, 0.82F, -2.57F, -0.55F, 0F, 0.15F));
        p_left_forearm.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(365, 119).mirror(false).addBox(-0.52F, -1.44F, -0.52F, 1.04F, 1.53F, 1.04F)
                        .texOffs(340, 133).mirror(false).addBox(-0.38F, -2F, -0.38F, 0.75F, 0.7F, 0.75F)
                        .texOffs(345, 133).mirror(false).addBox(-0.19F, -2.32F, -0.19F, 0.38F, 0.46F, 0.38F),
                PartPose.offsetAndRotation(3.48F, 2.32F, -1.97F, 0F, 0F, 1.57F));
        p_left_forearm.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(374, 119).mirror(false).addBox(-0.52F, -1.44F, -0.52F, 1.04F, 1.53F, 1.04F)
                        .texOffs(350, 133).mirror(false).addBox(-0.38F, -2F, -0.38F, 0.75F, 0.7F, 0.75F)
                        .texOffs(355, 133).mirror(false).addBox(-0.19F, -2.32F, -0.19F, 0.38F, 0.46F, 0.38F),
                PartPose.offsetAndRotation(3.48F, 2.32F, 1.97F, 0F, 0F, 1.57F));
        PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                        .texOffs(383, 119).mirror(false).addBox(1.74F, -1.62F, -3.83F, 2.09F, 0.93F, 2.09F)
                        .texOffs(396, 119).mirror(false).addBox(2.44F, -1.62F, -0.81F, 2.09F, 0.93F, 2.09F)
                        .texOffs(409, 119).mirror(false).addBox(1.51F, -1.62F, 1.97F, 2.09F, 0.93F, 2.09F),
                PartPose.offsetAndRotation(0.7F, -3.02F, 0F, 0F, 0F, -0.22F));
        PartDefinition p_d115 = p_left_pauldron.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(116, 57).mirror(false).addBox(-3.79F, -2.81F, -4.48F, 7.58F, 1.79F, 8.97F),
                PartPose.offsetAndRotation(0.23F, 0.46F, 0F, 0F, 0F, 0.46F));
        p_d115.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(384, 0).mirror(false).addBox(-4.99F, -1.4F, -5.34F, 9.98F, 2.55F, 10.68F)
                        .texOffs(258, 29).mirror(false).addBox(-5.13F, 0.97F, -5.51F, 10.33F, 0.46F, 11.02F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.05F));
        p_d115.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(427, 0).mirror(false).addBox(-4.69F, -1.4F, -5.07F, 9.38F, 2.55F, 10.14F)
                        .texOffs(212, 44).mirror(false).addBox(-4.83F, 0.97F, -5.25F, 9.73F, 0.46F, 10.49F),
                PartPose.offsetAndRotation(0.41F, 1.84F, 0F, 0F, 0F, 0.07F));
        p_d115.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(305, 29).mirror(false).addBox(-4.39F, -1.4F, -4.8F, 8.78F, 2.55F, 9.61F)
                        .texOffs(151, 57).mirror(false).addBox(-4.53F, 0.97F, -4.98F, 9.13F, 0.46F, 9.96F),
                PartPose.offsetAndRotation(0.81F, 3.68F, 0F, 0F, 0F, 0.19F));
        PartDefinition p_d119 = p_left_pauldron.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(0, 113).mirror(false).addBox(-0.75F, -2.09F, -0.75F, 1.51F, 2.44F, 1.51F),
                PartPose.offsetAndRotation(2.79F, -0.93F, -2.79F, 0F, 0F, 0.55F));
        PartDefinition p_d120 = p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(9, 113).mirror(false).addBox(-0.58F, -1.86F, -0.58F, 1.16F, 2.2F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.91F, 0F, 0F, 0F, -0.3F));
        p_d120.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(119, 129).mirror(false).addBox(-0.35F, -1.51F, -0.35F, 0.7F, 1.86F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d122 = p_left_pauldron.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(18, 113).mirror(false).addBox(-0.75F, -2.09F, -0.75F, 1.51F, 2.44F, 1.51F),
                PartPose.offsetAndRotation(3.48F, -0.93F, 0.23F, 0F, 0F, 0.55F));
        PartDefinition p_d123 = p_d122.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(27, 113).mirror(false).addBox(-0.58F, -1.86F, -0.58F, 1.16F, 2.2F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.91F, 0F, 0F, 0F, -0.3F));
        p_d123.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(124, 129).mirror(false).addBox(-0.35F, -1.51F, -0.35F, 0.7F, 1.86F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d125 = p_left_pauldron.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(36, 113).mirror(false).addBox(-0.75F, -2.09F, -0.75F, 1.51F, 2.44F, 1.51F),
                PartPose.offsetAndRotation(2.55F, -0.93F, 3.02F, 0F, 0F, 0.55F));
        PartDefinition p_d126 = p_d125.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(45, 113).mirror(false).addBox(-0.58F, -1.86F, -0.58F, 1.16F, 2.2F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.91F, 0F, 0F, 0F, -0.3F));
        p_d126.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(129, 129).mirror(false).addBox(-0.35F, -1.51F, -0.35F, 0.7F, 1.86F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(470, 0).mirror().addBox(-3.48F, -2.79F, -3.6F, 6.96F, 5.8F, 7.19F)
                        .texOffs(255, 44).mirror().addBox(-3.25F, 2.32F, -3.37F, 6.5F, 4.41F, 6.73F)
                        .texOffs(192, 57).mirror().addBox(-2.67F, 5.8F, -2.79F, 5.34F, 4.41F, 5.57F)
                        .texOffs(429, 90).mirror().addBox(-2.32F, 2.32F, -3.95F, 4.64F, 4.18F, 1.39F),
                PartPose.offsetAndRotation(-10.97F, -9.28F, 0F, -0.38F, 0F, 0.16F));
        p_right_arm.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(58, 80).mirror().addBox(-3.42F, -0.35F, -3.71F, 6.85F, 0.58F, 7.19F),
                PartPose.offsetAndRotation(0F, 3.48F, 0F, 0.05F, 0F, -0.08F));
        p_right_arm.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(89, 80).mirror().addBox(-3.42F, -0.35F, -3.71F, 6.85F, 0.58F, 7.19F),
                PartPose.offsetAndRotation(0F, 4.64F, 0F, 0.05F, 0F, -0.08F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(0, 106).mirror().addBox(-1.86F, -0.93F, 1.39F, 3.71F, 2.09F, 2.09F)
                        .texOffs(344, 29).mirror().addBox(-3.02F, 0F, -3.13F, 6.03F, 5.22F, 6.27F)
                        .texOffs(217, 57).mirror().addBox(-2.2F, 4.29F, -2.32F, 4.41F, 5.22F, 4.64F)
                        .texOffs(373, 29).mirror().addBox(-3.48F, 0.23F, -3.6F, 6.96F, 4.18F, 7.19F)
                        .texOffs(120, 80).mirror().addBox(-3.71F, 0.12F, -3.83F, 7.43F, 0.64F, 7.66F)
                        .texOffs(153, 80).mirror().addBox(-3.71F, 3.89F, -3.83F, 7.43F, 0.64F, 7.66F)
                        .texOffs(54, 113).mirror().addBox(-1.11F, 0.7F, -4.18F, 2.23F, 3.25F, 0.81F),
                PartPose.offsetAndRotation(0F, 9.98F, 0.23F, -0.32F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(186, 80).mirror().addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 4.41F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(215, 80).mirror().addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 5.57F, 0F, -0.1F, 0F, -0.1F));
        p_right_forearm.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(244, 80).mirror().addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 6.73F, 0F, 0.1F, 0F, 0.1F));
        p_right_forearm.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(273, 80).mirror().addBox(-3.02F, -0.58F, -3.13F, 6.03F, 1.04F, 6.27F),
                PartPose.offsetAndRotation(0F, 7.89F, 0F, -0.1F, 0F, -0.1F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(55, 69).mirror().addBox(-2.4F, -0.23F, -2.14F, 4.8F, 4.41F, 4.54F)
                        .texOffs(134, 129).mirror().addBox(-2.67F, -0.06F, -3.31F, 5.34F, 0.88F, 1.81F)
                        .texOffs(151, 129).mirror().addBox(-2.67F, 0.98F, -3.31F, 5.34F, 0.88F, 1.81F)
                        .texOffs(168, 129).mirror().addBox(-2.67F, 2.01F, -3.31F, 5.34F, 0.88F, 1.81F)
                        .texOffs(185, 129).mirror().addBox(-2.67F, 3.05F, -3.31F, 5.34F, 0.88F, 1.81F),
                PartPose.offsetAndRotation(0F, 9.05F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(15, 106).mirror().addBox(-0.69F, 0F, -2.24F, 1.39F, 1.32F, 3.31F),
                PartPose.offsetAndRotation(2.24F, 0.65F, -1.6F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 29).mirror(false).addBox(-1.04F, -1.04F, -6.96F, 2.09F, 2.09F, 10.44F)
                        .texOffs(63, 113).mirror(false).addBox(-1.39F, -1.39F, 3.48F, 2.79F, 2.79F, 1.39F)
                        .texOffs(254, 0).mirror(false).addBox(-0.75F, -2.55F, -11.37F, 1.51F, 9.52F, 4.87F)
                        .texOffs(105, 90).mirror(false).addBox(-0.35F, 6.73F, -11.6F, 0.7F, 2.09F, 4.64F)
                        .texOffs(360, 133).mirror(false).addBox(-0.39F, 8.36F, -10.44F, 0.79F, 0.7F, 0.81F)
                        .texOffs(28, 106).mirror(false).addBox(-0.99F, -3.02F, -11.02F, 1.97F, 1.16F, 3.95F)
                        .texOffs(184, 0).mirror(false).addBox(-0.7F, -2.32F, -16.01F, 1.39F, 10.56F, 4.87F)
                        .texOffs(118, 90).mirror(false).addBox(-0.35F, 7.78F, -16.25F, 0.7F, 2.09F, 4.64F)
                        .texOffs(365, 133).mirror(false).addBox(-0.39F, 9.4F, -13.46F, 0.79F, 0.7F, 0.81F)
                        .texOffs(41, 106).mirror(false).addBox(-0.99F, -2.79F, -15.67F, 1.97F, 1.16F, 3.95F)
                        .texOffs(132, 0).mirror(false).addBox(-0.64F, -2.55F, -20.66F, 1.28F, 11.6F, 4.87F)
                        .texOffs(131, 90).mirror(false).addBox(-0.35F, 8.82F, -20.89F, 0.7F, 2.09F, 4.64F)
                        .texOffs(370, 133).mirror(false).addBox(-0.39F, 10.44F, -19.73F, 0.79F, 0.7F, 0.81F)
                        .texOffs(54, 106).mirror(false).addBox(-0.99F, -3.02F, -20.31F, 1.97F, 1.16F, 3.95F)
                        .texOffs(56, 0).mirror(false).addBox(-0.58F, -2.32F, -25.3F, 1.16F, 12.65F, 4.87F)
                        .texOffs(144, 90).mirror(false).addBox(-0.35F, 9.86F, -25.53F, 0.7F, 2.09F, 4.64F)
                        .texOffs(375, 133).mirror(false).addBox(-0.39F, 11.49F, -22.75F, 0.79F, 0.7F, 0.81F)
                        .texOffs(67, 106).mirror(false).addBox(-0.99F, -2.79F, -24.95F, 1.97F, 1.16F, 3.95F)
                        .texOffs(284, 44).mirror(false).addBox(-0.46F, -1.16F, -27.16F, 0.93F, 9.98F, 1.86F)
                        .texOffs(80, 106).mirror(false).addBox(-0.87F, -0.7F, -23.91F, 1.74F, 2.09F, 2.09F)
                        .texOffs(380, 133).mirror(false).addBox(-0.99F, 1.86F, -9.75F, 1.97F, 0.93F, 0.93F)
                        .texOffs(387, 133).mirror(false).addBox(-0.99F, 1.86F, -14.62F, 1.97F, 0.93F, 0.93F)
                        .texOffs(394, 133).mirror(false).addBox(-0.99F, 1.86F, -19.26F, 1.97F, 0.93F, 0.93F),
                PartPose.offsetAndRotation(0F, 2.32F, 0F, 0.2F, 0F, 0F));
        p_weapon.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(422, 119).mirror(false).addBox(-1.33F, -1.33F, -0.46F, 2.67F, 2.67F, 0.81F),
                PartPose.offsetAndRotation(0F, 0F, -5.57F, 0F, 0F, 0F));
        p_weapon.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(431, 119).mirror(false).addBox(-1.33F, -1.33F, -0.46F, 2.67F, 2.67F, 0.81F),
                PartPose.offsetAndRotation(0F, 0F, -4.06F, 0F, 0F, 0.78F));
        p_weapon.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(440, 119).mirror(false).addBox(-1.33F, -1.33F, -0.46F, 2.67F, 2.67F, 0.81F),
                PartPose.offsetAndRotation(0F, 0F, -2.55F, 0F, 0F, 0F));
        p_weapon.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(449, 119).mirror(false).addBox(-1.33F, -1.33F, -0.46F, 2.67F, 2.67F, 0.81F),
                PartPose.offsetAndRotation(0F, 0F, -1.04F, 0F, 0F, 0.78F));
        p_weapon.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(458, 119).mirror(false).addBox(-1.33F, -1.33F, -0.46F, 2.67F, 2.67F, 0.81F),
                PartPose.offsetAndRotation(0F, 0F, 0.46F, 0F, 0F, 0F));
        p_weapon.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(467, 119).mirror(false).addBox(-1.33F, -1.33F, -0.46F, 2.67F, 2.67F, 0.81F),
                PartPose.offsetAndRotation(0F, 0F, 1.97F, 0F, 0F, 0.78F));
        p_weapon.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(476, 119).mirror(false).addBox(-0.7F, -1.3F, -0.7F, 1.39F, 1.38F, 1.39F)
                        .texOffs(401, 133).mirror(false).addBox(-0.5F, -1.8F, -0.5F, 1F, 0.63F, 1F)
                        .texOffs(406, 133).mirror(false).addBox(-0.25F, -2.09F, -0.25F, 0.5F, 0.42F, 0.5F),
                PartPose.offsetAndRotation(0F, 0F, 4.64F, -1.57F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(485, 119).mirror(false).addBox(-0.52F, -1.44F, -0.52F, 1.04F, 1.53F, 1.04F)
                        .texOffs(411, 133).mirror(false).addBox(-0.38F, -2F, -0.38F, 0.75F, 0.7F, 0.75F)
                        .texOffs(416, 133).mirror(false).addBox(-0.19F, -2.32F, -0.19F, 0.38F, 0.46F, 0.38F),
                PartPose.offsetAndRotation(-3.48F, 2.32F, -1.97F, 0F, 0F, -1.57F));
        p_right_forearm.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(494, 119).mirror(false).addBox(-0.52F, -1.44F, -0.52F, 1.04F, 1.53F, 1.04F)
                        .texOffs(421, 133).mirror(false).addBox(-0.38F, -2F, -0.38F, 0.75F, 0.7F, 0.75F)
                        .texOffs(426, 133).mirror(false).addBox(-0.19F, -2.32F, -0.19F, 0.38F, 0.46F, 0.38F),
                PartPose.offsetAndRotation(-3.48F, 2.32F, 1.97F, 0F, 0F, -1.57F));
        PartDefinition p_right_pauldron = p_right_arm.addOrReplaceChild("right_pauldron", CubeListBuilder.create()
                        .texOffs(0, 124).mirror(false).addBox(-3.83F, -1.62F, -3.83F, 2.09F, 0.93F, 2.09F)
                        .texOffs(13, 124).mirror(false).addBox(-4.53F, -1.62F, -0.81F, 2.09F, 0.93F, 2.09F)
                        .texOffs(26, 124).mirror(false).addBox(-3.6F, -1.62F, 1.97F, 2.09F, 0.93F, 2.09F),
                PartPose.offsetAndRotation(-0.7F, -3.02F, 0F, 0F, 0F, 0.22F));
        PartDefinition p_d144 = p_right_pauldron.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(238, 57).mirror().addBox(-3.79F, -2.81F, -4.48F, 7.58F, 1.79F, 8.97F),
                PartPose.offsetAndRotation(-0.23F, 0.46F, 0F, 0F, 0F, -0.46F));
        p_d144.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(29, 29).mirror().addBox(-4.99F, -1.4F, -5.34F, 9.98F, 2.55F, 10.68F)
                        .texOffs(404, 29).mirror().addBox(-5.2F, 0.97F, -5.51F, 10.33F, 0.46F, 11.02F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.05F));
        p_d144.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(72, 29).mirror().addBox(-4.69F, -1.4F, -5.07F, 9.38F, 2.55F, 10.14F)
                        .texOffs(291, 44).mirror().addBox(-4.9F, 0.97F, -5.25F, 9.73F, 0.46F, 10.49F),
                PartPose.offsetAndRotation(-0.41F, 1.84F, 0F, 0F, 0F, -0.07F));
        p_d144.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(451, 29).mirror().addBox(-4.39F, -1.4F, -4.8F, 8.78F, 2.55F, 9.61F)
                        .texOffs(273, 57).mirror().addBox(-4.6F, 0.97F, -4.98F, 9.13F, 0.46F, 9.96F),
                PartPose.offsetAndRotation(-0.81F, 3.68F, 0F, 0F, 0F, -0.19F));
        PartDefinition p_d148 = p_right_pauldron.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(74, 113).mirror().addBox(-0.75F, -2.09F, -0.75F, 1.51F, 2.44F, 1.51F),
                PartPose.offsetAndRotation(-2.79F, -0.93F, -2.79F, 0F, 0F, -0.55F));
        PartDefinition p_d149 = p_d148.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(83, 113).mirror().addBox(-0.58F, -1.86F, -0.58F, 1.16F, 2.2F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.91F, 0F, 0F, 0F, 0.3F));
        p_d149.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(202, 129).mirror().addBox(-0.35F, -1.51F, -0.35F, 0.7F, 1.86F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d151 = p_right_pauldron.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(92, 113).mirror().addBox(-0.75F, -2.09F, -0.75F, 1.51F, 2.44F, 1.51F),
                PartPose.offsetAndRotation(-3.48F, -0.93F, 0.23F, 0F, 0F, -0.55F));
        PartDefinition p_d152 = p_d151.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(101, 113).mirror().addBox(-0.58F, -1.86F, -0.58F, 1.16F, 2.2F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.91F, 0F, 0F, 0F, 0.3F));
        p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(207, 129).mirror().addBox(-0.35F, -1.51F, -0.35F, 0.7F, 1.86F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d154 = p_right_pauldron.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(110, 113).mirror().addBox(-0.75F, -2.09F, -0.75F, 1.51F, 2.44F, 1.51F),
                PartPose.offsetAndRotation(-2.55F, -0.93F, 3.02F, 0F, 0F, -0.55F));
        PartDefinition p_d155 = p_d154.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(119, 113).mirror().addBox(-0.58F, -1.86F, -0.58F, 1.16F, 2.2F, 1.16F),
                PartPose.offsetAndRotation(0F, -1.91F, 0F, 0F, 0F, 0.3F));
        p_d155.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(212, 129).mirror().addBox(-0.35F, -1.51F, -0.35F, 0.7F, 1.86F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.68F, 0F, 0F, 0F, 0.3F));
        p_chest.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(302, 80).mirror(false).addBox(0F, 0F, -1.28F, 9.28F, 5.34F, 2.09F)
                        .texOffs(128, 113).mirror(false).addBox(0F, -0.46F, -1.62F, 9.52F, 1.04F, 2.55F)
                        .texOffs(91, 106).mirror(false).addBox(0F, 5.11F, -1.04F, 8.12F, 3.95F, 1.62F)
                        .texOffs(431, 133).mirror(false).addBox(0F, 4.87F, -1.51F, 8.59F, 0.58F, 0.93F)
                        .texOffs(452, 133).mirror(false).addBox(1.86F, 1.04F, -1.62F, 0.81F, 0.81F, 0.58F)
                        .texOffs(457, 133).mirror(false).addBox(4.18F, 1.04F, -1.62F, 0.81F, 0.81F, 0.58F)
                        .texOffs(462, 133).mirror(false).addBox(6.5F, 1.04F, -1.62F, 0.81F, 0.81F, 0.58F),
                PartPose.offsetAndRotation(0.12F, -10.68F, -5.69F, 0.06F, -0.11F, 0F));
        p_chest.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(329, 80).mirror().addBox(-9.28F, 0F, -1.28F, 9.28F, 5.34F, 2.09F)
                        .texOffs(155, 113).mirror().addBox(-9.52F, -0.46F, -1.62F, 9.52F, 1.04F, 2.55F)
                        .texOffs(114, 106).mirror().addBox(-8.12F, 5.11F, -1.04F, 8.12F, 3.95F, 1.62F)
                        .texOffs(467, 133).mirror().addBox(-8.59F, 4.87F, -1.51F, 8.59F, 0.58F, 0.93F)
                        .texOffs(488, 133).mirror().addBox(-2.67F, 1.04F, -1.62F, 0.81F, 0.81F, 0.58F)
                        .texOffs(493, 133).mirror().addBox(-4.99F, 1.04F, -1.62F, 0.81F, 0.81F, 0.58F)
                        .texOffs(498, 133).mirror().addBox(-7.31F, 1.04F, -1.62F, 0.81F, 0.81F, 0.58F),
                PartPose.offsetAndRotation(-0.12F, -10.68F, -5.69F, 0.06F, 0.11F, 0F));
        p_chest.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(39, 124).mirror(false).addBox(-0.39F, -1.8F, -0.12F, 0.79F, 2.44F, 0.46F),
                PartPose.offsetAndRotation(-1.86F, -7.66F, -7.43F, 0.05F, 0F, -0.3F));
        p_chest.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(44, 124).mirror(false).addBox(-0.39F, -2.15F, -0.12F, 0.79F, 2.44F, 0.46F),
                PartPose.offsetAndRotation(-0.87F, -7.66F, -7.43F, 0.05F, 0F, -0.1F));
        p_chest.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(49, 124).mirror(false).addBox(-0.39F, -2.15F, -0.12F, 0.79F, 2.44F, 0.46F),
                PartPose.offsetAndRotation(0.12F, -7.66F, -7.43F, 0.05F, 0F, 0.1F));
        p_chest.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(54, 124).mirror(false).addBox(-0.39F, -1.8F, -0.12F, 0.79F, 2.44F, 0.46F),
                PartPose.offsetAndRotation(1.1F, -7.66F, -7.43F, 0.05F, 0F, 0.3F));
        PartDefinition p_trophy_pole = p_chest.addOrReplaceChild("trophy_pole", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.93F, -23.21F, -0.93F, 1.86F, 25.53F, 1.86F)
                        .texOffs(59, 124).mirror(false).addBox(-1.16F, -20.42F, -1.16F, 2.32F, 0.81F, 2.32F)
                        .texOffs(72, 124).mirror(false).addBox(-1.16F, -19.03F, -1.16F, 2.32F, 0.81F, 2.32F)
                        .texOffs(85, 124).mirror(false).addBox(-1.16F, -10.44F, -1.16F, 2.32F, 0.81F, 2.32F)
                        .texOffs(98, 124).mirror(false).addBox(-1.16F, -2.32F, -1.16F, 2.32F, 0.81F, 2.32F)
                        .texOffs(111, 124).mirror(false).addBox(-1.16F, -1.16F, -1.16F, 2.32F, 0.81F, 2.32F)
                        .texOffs(217, 129).mirror(false).addBox(5.16F, -19.5F, -0.17F, 0.35F, 1.62F, 0.35F)
                        .texOffs(222, 129).mirror(false).addBox(-5.51F, -19.5F, -0.17F, 0.35F, 1.62F, 0.35F),
                PartPose.offsetAndRotation(3.02F, -6.96F, 5.8F, -0.15F, 0F, -0.12F));
        p_trophy_pole.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(124, 124).mirror(false).addBox(-6.27F, -0.81F, -0.81F, 12.53F, 1.62F, 1.62F),
                PartPose.offsetAndRotation(0F, -19.96F, 0F, 0F, 0F, 0.04F));
        PartDefinition p_d164 = p_trophy_pole.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(314, 57).mirror(false).addBox(-2.82F, -5.33F, -2.51F, 5.64F, 4.39F, 5.95F)
                        .texOffs(182, 113).mirror(false).addBox(-3.13F, -4.7F, -3.29F, 6.27F, 1.41F, 2.19F)
                        .texOffs(356, 80).mirror(false).addBox(-1.88F, -3.6F, -7.21F, 3.76F, 2.04F, 5.33F)
                        .texOffs(155, 124).mirror(false).addBox(-1.41F, -3.13F, -8.46F, 2.82F, 1.57F, 1.88F)
                        .texOffs(444, 90).mirror(false).addBox(-2.04F, -1.1F, -5.64F, 4.07F, 0.94F, 5.64F)
                        .texOffs(227, 129).mirror(false).addBox(0.86F, -3.6F, -3.13F, 1.72F, 1.57F, 0.94F)
                        .texOffs(503, 133).mirror(false).addBox(0.23F, -2.98F, -8.62F, 0.7F, 0.78F, 0.47F)
                        .texOffs(234, 129).mirror(false).addBox(1.25F, -1.72F, -7.83F, 0.63F, 1.25F, 0.78F)
                        .texOffs(508, 133).mirror(false).addBox(1.25F, -1.72F, -6.48F, 0.63F, 0.8F, 0.78F)
                        .texOffs(239, 129).mirror(false).addBox(1.25F, -1.72F, -5.12F, 0.63F, 1.04F, 0.78F)
                        .texOffs(0, 136).mirror(false).addBox(1.25F, -1.72F, -3.76F, 0.63F, 0.66F, 0.78F)
                        .texOffs(244, 129).mirror().addBox(-2.58F, -3.6F, -3.13F, 1.72F, 1.57F, 0.94F)
                        .texOffs(5, 136).mirror().addBox(-0.94F, -2.98F, -8.62F, 0.7F, 0.78F, 0.47F)
                        .texOffs(251, 129).mirror().addBox(-1.88F, -1.72F, -7.83F, 0.63F, 1.25F, 0.78F)
                        .texOffs(10, 136).mirror().addBox(-1.88F, -1.72F, -6.48F, 0.63F, 0.8F, 0.78F)
                        .texOffs(256, 129).mirror().addBox(-1.88F, -1.72F, -5.12F, 0.63F, 1.04F, 0.78F)
                        .texOffs(15, 136).mirror().addBox(-1.88F, -1.72F, -3.76F, 0.63F, 0.66F, 0.78F),
                PartPose.offsetAndRotation(0F, -22.75F, 0F, 0.15F, 0F, 0F));
        PartDefinition p_d165 = p_d164.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(203, 113).mirror(false).addBox(-0.78F, -2.51F, -0.78F, 1.57F, 2.85F, 1.57F),
                PartPose.offsetAndRotation(2.51F, -4.39F, 0.63F, 0F, 0F, 0.9F));
        PartDefinition p_d166 = p_d165.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(212, 113).mirror(false).addBox(-0.63F, -2.35F, -0.63F, 1.25F, 2.7F, 1.25F),
                PartPose.offsetAndRotation(0F, -2.33F, 0F, 0.2F, 0F, -0.3F));
        p_d166.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(166, 124).mirror(false).addBox(-0.39F, -1.88F, -0.39F, 0.78F, 2.23F, 0.78F),
                PartPose.offsetAndRotation(0F, -2.18F, 0F, 0.2F, 0F, -0.3F));
        PartDefinition p_d168 = p_d164.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(221, 113).mirror().addBox(-0.78F, -2.51F, -0.78F, 1.57F, 2.85F, 1.57F),
                PartPose.offsetAndRotation(-2.51F, -4.39F, 0.63F, 0F, 0F, -0.9F));
        PartDefinition p_d169 = p_d168.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(230, 113).mirror().addBox(-0.63F, -2.35F, -0.63F, 1.25F, 2.7F, 1.25F),
                PartPose.offsetAndRotation(0F, -2.33F, 0F, 0.2F, 0F, 0.3F));
        p_d169.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(171, 124).mirror().addBox(-0.39F, -1.88F, -0.39F, 0.78F, 2.23F, 0.78F),
                PartPose.offsetAndRotation(0F, -2.18F, 0F, 0.2F, 0F, 0.3F));
        p_trophy_pole.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(137, 106).mirror(false).addBox(-1.36F, -2.56F, -1.21F, 2.72F, 2.11F, 2.87F)
                        .texOffs(261, 129).mirror(false).addBox(-1.51F, -2.26F, -1.58F, 3.02F, 0.68F, 1.06F)
                        .texOffs(176, 124).mirror(false).addBox(-0.91F, -1.73F, -3.47F, 1.81F, 0.98F, 2.56F)
                        .texOffs(20, 136).mirror(false).addBox(-0.68F, -1.51F, -4.07F, 1.36F, 0.75F, 0.91F)
                        .texOffs(187, 124).mirror(false).addBox(-0.98F, -0.53F, -2.72F, 1.96F, 0.45F, 2.72F)
                        .texOffs(27, 136).mirror(false).addBox(0.41F, -1.73F, -1.51F, 0.83F, 0.75F, 0.45F)
                        .texOffs(32, 136).mirror(false).addBox(0.11F, -1.43F, -4.15F, 0.34F, 0.38F, 0.23F)
                        .texOffs(37, 136).mirror(false).addBox(0.6F, -0.83F, -3.77F, 0.3F, 0.6F, 0.38F)
                        .texOffs(42, 136).mirror(false).addBox(0.6F, -0.83F, -3.12F, 0.3F, 0.39F, 0.38F)
                        .texOffs(47, 136).mirror(false).addBox(0.6F, -0.83F, -2.46F, 0.3F, 0.5F, 0.38F)
                        .texOffs(52, 136).mirror(false).addBox(0.6F, -0.83F, -1.81F, 0.3F, 0.32F, 0.38F)
                        .texOffs(57, 136).mirror().addBox(-1.24F, -1.73F, -1.51F, 0.83F, 0.75F, 0.45F)
                        .texOffs(62, 136).mirror().addBox(-0.45F, -1.43F, -4.15F, 0.34F, 0.38F, 0.23F)
                        .texOffs(67, 136).mirror().addBox(-0.91F, -0.83F, -3.77F, 0.3F, 0.6F, 0.38F)
                        .texOffs(72, 136).mirror().addBox(-0.91F, -0.83F, -3.12F, 0.3F, 0.39F, 0.38F)
                        .texOffs(77, 136).mirror().addBox(-0.91F, -0.83F, -2.46F, 0.3F, 0.5F, 0.38F)
                        .texOffs(82, 136).mirror().addBox(-0.91F, -0.83F, -1.81F, 0.3F, 0.32F, 0.38F),
                PartPose.offsetAndRotation(5.34F, -16.71F, -0.23F, 0.1F, -0.2F, 0.1F));
        p_trophy_pole.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(150, 106).mirror(false).addBox(-1.36F, -2.56F, -1.21F, 2.72F, 2.11F, 2.87F)
                        .texOffs(274, 129).mirror(false).addBox(-1.51F, -2.26F, -1.58F, 3.02F, 0.68F, 1.06F)
                        .texOffs(198, 124).mirror(false).addBox(-0.91F, -1.73F, -3.47F, 1.81F, 0.98F, 2.56F)
                        .texOffs(87, 136).mirror(false).addBox(-0.68F, -1.51F, -4.07F, 1.36F, 0.75F, 0.91F)
                        .texOffs(209, 124).mirror(false).addBox(-0.98F, -0.53F, -2.72F, 1.96F, 0.45F, 2.72F)
                        .texOffs(94, 136).mirror(false).addBox(0.41F, -1.73F, -1.51F, 0.83F, 0.75F, 0.45F)
                        .texOffs(99, 136).mirror(false).addBox(0.11F, -1.43F, -4.15F, 0.34F, 0.38F, 0.23F)
                        .texOffs(104, 136).mirror(false).addBox(0.6F, -0.83F, -3.77F, 0.3F, 0.6F, 0.38F)
                        .texOffs(109, 136).mirror(false).addBox(0.6F, -0.83F, -3.12F, 0.3F, 0.39F, 0.38F)
                        .texOffs(114, 136).mirror(false).addBox(0.6F, -0.83F, -2.46F, 0.3F, 0.5F, 0.38F)
                        .texOffs(119, 136).mirror(false).addBox(0.6F, -0.83F, -1.81F, 0.3F, 0.32F, 0.38F)
                        .texOffs(124, 136).mirror().addBox(-1.24F, -1.73F, -1.51F, 0.83F, 0.75F, 0.45F)
                        .texOffs(129, 136).mirror().addBox(-0.45F, -1.43F, -4.15F, 0.34F, 0.38F, 0.23F)
                        .texOffs(134, 136).mirror().addBox(-0.91F, -0.83F, -3.77F, 0.3F, 0.6F, 0.38F)
                        .texOffs(139, 136).mirror().addBox(-0.91F, -0.83F, -3.12F, 0.3F, 0.39F, 0.38F)
                        .texOffs(144, 136).mirror().addBox(-0.91F, -0.83F, -2.46F, 0.3F, 0.5F, 0.38F)
                        .texOffs(149, 136).mirror().addBox(-0.91F, -0.83F, -1.81F, 0.3F, 0.32F, 0.38F),
                PartPose.offsetAndRotation(-5.34F, -16.71F, -0.23F, 0.1F, 0.2F, -0.1F));
        PartDefinition p_rag_0 = p_trophy_pole.addOrReplaceChild("rag_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.71F, -19.26F, 0F, 0F, 0F, 0F));
        PartDefinition p_d173 = p_rag_0.addOrReplaceChild("d173", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d173.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(157, 90).mirror(false).addBox(-0.83F, 0F, -0.2F, 1.66F, 6.46F, 0.41F)
                        .texOffs(220, 124).mirror(false).addBox(-0.83F, 6.27F, -0.26F, 1.66F, 2.95F, 0.53F)
                        .texOffs(227, 124).mirror(false).addBox(-0.68F, 9.11F, -0.16F, 0.48F, 2.63F, 0.32F)
                        .texOffs(232, 124).mirror(false).addBox(0.08F, 9.11F, -0.16F, 0.48F, 2.46F, 0.32F),
                PartPose.offsetAndRotation(-0.75F, 0F, -0.2F, 0F, 0F, 0F));
        p_d173.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(164, 90).mirror(false).addBox(-0.83F, 0F, -0.2F, 1.66F, 6.13F, 0.41F)
                        .texOffs(237, 124).mirror(false).addBox(-0.83F, 5.95F, -0.26F, 1.66F, 2.8F, 0.53F)
                        .texOffs(287, 129).mirror(false).addBox(-0.68F, 8.64F, -0.16F, 0.48F, 1.94F, 0.32F)
                        .texOffs(292, 129).mirror(false).addBox(0.08F, 8.64F, -0.16F, 0.48F, 1.85F, 0.32F),
                PartPose.offsetAndRotation(0.75F, 0F, 0.2F, 0F, 0F, 0F));
        PartDefinition p_rag_1 = p_trophy_pole.addOrReplaceChild("rag_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.55F, -19.26F, 0F, 0F, 0F, 0F));
        PartDefinition p_d176 = p_rag_1.addOrReplaceChild("d176", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d176.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(377, 80).mirror(false).addBox(-0.83F, 0F, -0.2F, 1.66F, 7.23F, 0.41F)
                        .texOffs(239, 113).mirror(false).addBox(-0.83F, 7.02F, -0.26F, 1.66F, 3.3F, 0.53F)
                        .texOffs(244, 124).mirror(false).addBox(-0.68F, 10.21F, -0.16F, 0.48F, 2.94F, 0.32F)
                        .texOffs(249, 124).mirror(false).addBox(0.08F, 10.21F, -0.16F, 0.48F, 2.76F, 0.32F),
                PartPose.offsetAndRotation(-0.75F, 0F, -0.2F, 0F, 0F, 0F));
        p_d176.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(171, 90).mirror(false).addBox(-0.83F, 0F, -0.2F, 1.66F, 6.86F, 0.41F)
                        .texOffs(246, 113).mirror(false).addBox(-0.83F, 6.66F, -0.26F, 1.66F, 3.13F, 0.53F)
                        .texOffs(254, 124).mirror(false).addBox(-0.68F, 9.68F, -0.16F, 0.48F, 2.17F, 0.32F)
                        .texOffs(259, 124).mirror(false).addBox(0.08F, 9.68F, -0.16F, 0.48F, 2.07F, 0.32F),
                PartPose.offsetAndRotation(0.75F, 0F, 0.2F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(253, 113).mirror(false).addBox(-1.15F, -2.17F, -1.02F, 2.3F, 1.79F, 2.43F)
                        .texOffs(154, 136).mirror(false).addBox(-1.28F, -1.91F, -1.34F, 2.55F, 0.57F, 0.89F)
                        .texOffs(264, 124).mirror(false).addBox(-0.77F, -1.47F, -2.94F, 1.53F, 0.83F, 2.17F)
                        .texOffs(163, 136).mirror(false).addBox(-0.57F, -1.28F, -3.45F, 1.15F, 0.64F, 0.77F)
                        .texOffs(275, 124).mirror(false).addBox(-0.83F, -0.45F, -2.3F, 1.66F, 0.38F, 2.3F)
                        .texOffs(170, 136).mirror(false).addBox(0.35F, -1.47F, -1.28F, 0.7F, 0.64F, 0.38F)
                        .texOffs(175, 136).mirror(false).addBox(0.1F, -1.21F, -3.51F, 0.29F, 0.32F, 0.19F)
                        .texOffs(180, 136).mirror(false).addBox(0.51F, -0.7F, -3.19F, 0.26F, 0.51F, 0.32F)
                        .texOffs(185, 136).mirror(false).addBox(0.51F, -0.7F, -2.64F, 0.26F, 0.33F, 0.32F)
                        .texOffs(190, 136).mirror(false).addBox(0.51F, -0.7F, -2.08F, 0.26F, 0.43F, 0.32F)
                        .texOffs(195, 136).mirror(false).addBox(0.51F, -0.7F, -1.53F, 0.26F, 0.27F, 0.32F)
                        .texOffs(200, 136).mirror().addBox(-1.05F, -1.47F, -1.28F, 0.7F, 0.64F, 0.38F)
                        .texOffs(205, 136).mirror().addBox(-0.38F, -1.21F, -3.51F, 0.29F, 0.32F, 0.19F)
                        .texOffs(210, 136).mirror().addBox(-0.77F, -0.7F, -3.19F, 0.26F, 0.51F, 0.32F)
                        .texOffs(215, 136).mirror().addBox(-0.77F, -0.7F, -2.64F, 0.26F, 0.33F, 0.32F)
                        .texOffs(220, 136).mirror().addBox(-0.77F, -0.7F, -2.08F, 0.26F, 0.43F, 0.32F)
                        .texOffs(225, 136).mirror().addBox(-0.77F, -0.7F, -1.53F, 0.26F, 0.27F, 0.32F),
                PartPose.offsetAndRotation(-3.95F, 0.93F, -4.87F, 0.15F, 0.2F, 0F));
        p_hips.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(266, 113).mirror(false).addBox(-1.15F, -2.17F, -1.02F, 2.3F, 1.79F, 2.43F)
                        .texOffs(230, 136).mirror(false).addBox(-1.28F, -1.91F, -1.34F, 2.55F, 0.57F, 0.89F)
                        .texOffs(286, 124).mirror(false).addBox(-0.77F, -1.47F, -2.94F, 1.53F, 0.83F, 2.17F)
                        .texOffs(239, 136).mirror(false).addBox(-0.57F, -1.28F, -3.45F, 1.15F, 0.64F, 0.77F)
                        .texOffs(297, 124).mirror(false).addBox(-0.83F, -0.45F, -2.3F, 1.66F, 0.38F, 2.3F)
                        .texOffs(246, 136).mirror(false).addBox(0.35F, -1.47F, -1.28F, 0.7F, 0.64F, 0.38F)
                        .texOffs(251, 136).mirror(false).addBox(0.1F, -1.21F, -3.51F, 0.29F, 0.32F, 0.19F)
                        .texOffs(256, 136).mirror(false).addBox(0.51F, -0.7F, -3.19F, 0.26F, 0.51F, 0.32F)
                        .texOffs(261, 136).mirror(false).addBox(0.51F, -0.7F, -2.64F, 0.26F, 0.33F, 0.32F)
                        .texOffs(266, 136).mirror(false).addBox(0.51F, -0.7F, -2.08F, 0.26F, 0.43F, 0.32F)
                        .texOffs(271, 136).mirror(false).addBox(0.51F, -0.7F, -1.53F, 0.26F, 0.27F, 0.32F)
                        .texOffs(276, 136).mirror().addBox(-1.05F, -1.47F, -1.28F, 0.7F, 0.64F, 0.38F)
                        .texOffs(281, 136).mirror().addBox(-0.38F, -1.21F, -3.51F, 0.29F, 0.32F, 0.19F)
                        .texOffs(286, 136).mirror().addBox(-0.77F, -0.7F, -3.19F, 0.26F, 0.51F, 0.32F)
                        .texOffs(291, 136).mirror().addBox(-0.77F, -0.7F, -2.64F, 0.26F, 0.33F, 0.32F)
                        .texOffs(296, 136).mirror().addBox(-0.77F, -0.7F, -2.08F, 0.26F, 0.43F, 0.32F)
                        .texOffs(301, 136).mirror().addBox(-0.77F, -0.7F, -1.53F, 0.26F, 0.27F, 0.32F),
                PartPose.offsetAndRotation(0F, 0.93F, -4.87F, 0.15F, 0F, 0F));
        p_hips.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(279, 113).mirror(false).addBox(-1.15F, -2.17F, -1.02F, 2.3F, 1.79F, 2.43F)
                        .texOffs(306, 136).mirror(false).addBox(-1.28F, -1.91F, -1.34F, 2.55F, 0.57F, 0.89F)
                        .texOffs(308, 124).mirror(false).addBox(-0.77F, -1.47F, -2.94F, 1.53F, 0.83F, 2.17F)
                        .texOffs(315, 136).mirror(false).addBox(-0.57F, -1.28F, -3.45F, 1.15F, 0.64F, 0.77F)
                        .texOffs(319, 124).mirror(false).addBox(-0.83F, -0.45F, -2.3F, 1.66F, 0.38F, 2.3F)
                        .texOffs(322, 136).mirror(false).addBox(0.35F, -1.47F, -1.28F, 0.7F, 0.64F, 0.38F)
                        .texOffs(327, 136).mirror(false).addBox(0.1F, -1.21F, -3.51F, 0.29F, 0.32F, 0.19F)
                        .texOffs(332, 136).mirror(false).addBox(0.51F, -0.7F, -3.19F, 0.26F, 0.51F, 0.32F)
                        .texOffs(337, 136).mirror(false).addBox(0.51F, -0.7F, -2.64F, 0.26F, 0.33F, 0.32F)
                        .texOffs(342, 136).mirror(false).addBox(0.51F, -0.7F, -2.08F, 0.26F, 0.43F, 0.32F)
                        .texOffs(347, 136).mirror(false).addBox(0.51F, -0.7F, -1.53F, 0.26F, 0.27F, 0.32F)
                        .texOffs(352, 136).mirror().addBox(-1.05F, -1.47F, -1.28F, 0.7F, 0.64F, 0.38F)
                        .texOffs(357, 136).mirror().addBox(-0.38F, -1.21F, -3.51F, 0.29F, 0.32F, 0.19F)
                        .texOffs(362, 136).mirror().addBox(-0.77F, -0.7F, -3.19F, 0.26F, 0.51F, 0.32F)
                        .texOffs(367, 136).mirror().addBox(-0.77F, -0.7F, -2.64F, 0.26F, 0.33F, 0.32F)
                        .texOffs(372, 136).mirror().addBox(-0.77F, -0.7F, -2.08F, 0.26F, 0.43F, 0.32F)
                        .texOffs(377, 136).mirror().addBox(-0.77F, -0.7F, -1.53F, 0.26F, 0.27F, 0.32F),
                PartPose.offsetAndRotation(3.95F, 0.93F, -4.87F, 0.15F, -0.2F, 0F));
        p_hips.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(292, 113).mirror(false).addBox(-2.44F, 0F, -0.81F, 4.87F, 2.32F, 1.28F)
                        .texOffs(297, 129).mirror(false).addBox(-2.5F, 1.86F, -0.99F, 4.99F, 0.58F, 1.62F)
                        .texOffs(307, 113).mirror(false).addBox(-2.32F, 1.97F, -0.95F, 4.64F, 2.32F, 1.28F)
                        .texOffs(312, 129).mirror(false).addBox(-2.38F, 3.83F, -1.13F, 4.76F, 0.58F, 1.62F)
                        .texOffs(322, 113).mirror(false).addBox(-2.2F, 3.95F, -1.09F, 4.41F, 2.32F, 1.28F)
                        .texOffs(327, 129).mirror(false).addBox(-2.26F, 5.8F, -1.26F, 4.53F, 0.58F, 1.62F),
                PartPose.offsetAndRotation(4.64F, -0.7F, -3.95F, -0.12F, -0.3F, 0F));
        p_hips.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(337, 113).mirror().addBox(-2.44F, 0F, -0.81F, 4.87F, 2.32F, 1.28F)
                        .texOffs(342, 129).mirror().addBox(-2.5F, 1.86F, -0.99F, 4.99F, 0.58F, 1.62F)
                        .texOffs(352, 113).mirror().addBox(-2.32F, 1.97F, -0.95F, 4.64F, 2.32F, 1.28F)
                        .texOffs(357, 129).mirror().addBox(-2.38F, 3.83F, -1.13F, 4.76F, 0.58F, 1.62F)
                        .texOffs(367, 113).mirror().addBox(-2.2F, 3.95F, -1.09F, 4.41F, 2.32F, 1.28F)
                        .texOffs(372, 129).mirror().addBox(-2.26F, 5.8F, -1.26F, 4.53F, 0.58F, 1.62F),
                PartPose.offsetAndRotation(-4.64F, -0.7F, -3.95F, -0.12F, 0.3F, 0F));
        return LayerDefinition.create(mesh, 512, 256);
        // GENERATED-END orc_warboss
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);

        // ---- breathing: the gut and shoulders heave
        float breath = CreatureLife.breath(entity, ageInTicks);
        chest.xRot += breath * 0.03F;
        leftArm.zRot -= breath * 0.025F;
        rightArm.zRot += breath * 0.025F;
        jaw.xRot += Math.max(0F, breath) * 0.04F;

        if (riding) {
            // astride the warg: knees spread round its ribs, shins hanging back, back upright
            leftThigh.xRot = -1.30F;
            rightThigh.xRot = -1.30F;
            leftThigh.zRot = -0.55F;
            rightThigh.zRot = 0.55F;
            leftShin.xRot = 1.25F;
            rightShin.xRot = 1.25F;
            leftFoot.xRot = 0.1F;
            rightFoot.xRot = 0.1F;
            torso.xRot -= 0.15F;
            // the warg's back sits about 4 px above its hitbox top, where the game puts the rider's feet,
            // so drop the seat onto the back instead of floating over it
            float bob = Mth.sin(ageInTicks * 0.5F) * amt;
            hips.y += 6.0F + bob * 0.6F;
            leftArm.xRot -= 0.25F;
            rightArm.xRot -= 0.35F;
        } else {
            // ---- a heavy, rolling walk: hips sway, the shoulders counter-swing
            float w = limbSwing * 0.6F;
            float stride = Mth.cos(w);
            hips.y += Math.abs(Mth.sin(w)) * -0.9F * amt;
            hips.yRot += stride * 0.10F * amt;
            torso.yRot -= stride * 0.14F * amt;
            torso.zRot += stride * 0.05F * amt;
            leftThigh.xRot += stride * 0.8F * amt;
            rightThigh.xRot -= stride * 0.8F * amt;
            leftShin.xRot += Math.max(0F, -Mth.sin(w)) * 0.8F * amt;
            rightShin.xRot += Math.max(0F, Mth.sin(w)) * 0.8F * amt;
            leftFoot.xRot -= stride * 0.25F * amt;
            rightFoot.xRot += stride * 0.25F * amt;
            leftArm.xRot -= stride * 0.55F * amt;
            rightArm.xRot += stride * 0.4F * amt;   // the weapon arm swings less
        }

        // ---- combat stance while it has a target: crouched, weapon up, chin down
        if (entity.isAggressive() && !riding) {
            hips.y += 1.2F;
            leftThigh.xRot -= 0.12F;
            rightThigh.xRot -= 0.12F;
            leftShin.xRot += 0.22F;
            rightShin.xRot += 0.22F;
            rightArm.xRot -= 0.35F;
            rightForearm.xRot -= 0.25F;
            leftArm.xRot -= 0.2F;
            leftForearm.xRot -= 0.3F;
            head.xRot += 0.1F;
        }

        // ---- look: the neck takes part of the turn, the head the rest
        float yaw = netHeadYaw * Mth.DEG_TO_RAD;
        float pitch = headPitch * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.35F;
        head.yRot += yaw * 0.55F;
        head.xRot += pitch * 0.7F;

        // ---- secondary motion
        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.10F, 0.82F);
        for (int i = 0; i < topknot.length; i++) {
            float lag = 0.4F + i * 0.2F;
            topknot[i].zRot += st.swing * lag + Mth.sin(ageInTicks * 0.1F - i * 0.7F) * 0.05F;
            topknot[i].xRot += st.sag * 0.2F * lag + amt * 0.25F;
        }
        frontFlap.xRot -= amt * 0.35F + Math.abs(Mth.cos(limbSwing * 0.6F)) * 0.25F * amt;
        backFlap.xRot += amt * 0.45F + st.sag * 0.2F;
        backFlap.zRot += st.swing * 0.3F;
        if (cape != null) {
            cape.xRot += amt * 0.5F + st.sag * 0.25F + Mth.sin(ageInTicks * 0.06F) * 0.03F;
            cape.zRot += st.swing * 0.2F;
            cape2.xRot += amt * 0.25F + st.sag * 0.15F;
        }
        if (fetish != null) {
            fetish.zRot += st.swing * 0.8F + Mth.sin(ageInTicks * 0.12F) * 0.12F;
            fetish.xRot += st.sag * 0.4F + amt * 0.3F;
        }
        for (int i = 0; i < rags.length; i++) {
            rags[i].xRot += amt * 0.6F + st.sag * 0.3F + Mth.sin(ageInTicks * 0.15F + i * 1.7F) * 0.12F;
            rags[i].zRot += st.swing * 0.5F;
        }
        leftEar.yRot += st.swing * 0.2F;
        rightEar.yRot += st.swing * 0.2F;

        OrcPoses.apply(this, entity, ageInTicks);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
