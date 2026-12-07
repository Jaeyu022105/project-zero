package com.projectzero.client.mob;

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
                        .texOffs(57, 41).mirror(false).addBox(-4.62F, -1.85F, -3.14F, 9.24F, 4.25F, 6.28F)
                        .texOffs(52, 57).mirror(false).addBox(-4.99F, -2.22F, -3.51F, 9.98F, 1.48F, 7.02F)
                        .texOffs(60, 118).mirror(false).addBox(-1.29F, -2.49F, -3.88F, 2.59F, 2.03F, 0.55F),
                PartPose.offsetAndRotation(0F, 11.44F, 0.92F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(111, 101).mirror(false).addBox(-2.59F, 0F, -0.37F, 5.17F, 6F, 0.74F),
                PartPose.offsetAndRotation(0F, 0.74F, -3.33F, -0.05F, 0F, 0F));
        p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create()
                        .texOffs(48, 91).mirror(false).addBox(-3.14F, 0F, -0.37F, 6.28F, 6.47F, 0.74F),
                PartPose.offsetAndRotation(0F, 0.74F, 3.33F, 0.08F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(92, 41).mirror(false).addBox(-2.31F, -0.92F, -2.4F, 4.62F, 6.65F, 4.8F)
                        .texOffs(77, 70).mirror(false).addBox(-2.49F, -0.55F, -2.59F, 4.99F, 2.96F, 5.17F),
                PartPose.offsetAndRotation(2.86F, 1.48F, 0F, -0.32F, 0F, -0.07F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(89, 57).mirror(false).addBox(-1.94F, 0F, -1.94F, 3.88F, 5.17F, 3.88F)
                        .texOffs(65, 91).mirror(false).addBox(-2.22F, 2.22F, -2.22F, 4.43F, 2.59F, 4.43F),
                PartPose.offsetAndRotation(0F, 5.45F, -0.18F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(86, 91).mirror(false).addBox(-2.12F, 0F, -4.06F, 4.25F, 1.66F, 5.54F)
                        .texOffs(26, 125).mirror(false).addBox(-1.76F, 0.83F, -4.62F, 0.92F, 0.74F, 0.65F)
                        .texOffs(31, 125).mirror(false).addBox(-0.46F, 0.83F, -4.62F, 0.92F, 0.74F, 0.65F)
                        .texOffs(36, 125).mirror(false).addBox(0.83F, 0.83F, -4.62F, 0.92F, 0.74F, 0.65F),
                PartPose.offsetAndRotation(0F, 4.62F, 0.09F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(0, 57).mirror().addBox(-2.31F, -0.92F, -2.4F, 4.62F, 6.65F, 4.8F)
                        .texOffs(100, 70).mirror().addBox(-2.49F, -0.55F, -2.59F, 4.99F, 2.96F, 5.17F),
                PartPose.offsetAndRotation(-2.86F, 1.48F, 0F, -0.32F, 0F, 0.07F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(106, 57).mirror().addBox(-1.94F, 0F, -1.94F, 3.88F, 5.17F, 3.88F)
                        .texOffs(0, 101).mirror().addBox(-2.22F, 2.22F, -2.22F, 4.43F, 2.59F, 4.43F),
                PartPose.offsetAndRotation(0F, 5.45F, -0.18F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(21, 101).mirror().addBox(-2.12F, 0F, -4.06F, 4.25F, 1.66F, 5.54F)
                        .texOffs(41, 125).mirror(false).addBox(-1.76F, 0.83F, -4.62F, 0.92F, 0.74F, 0.65F)
                        .texOffs(46, 125).mirror(false).addBox(-0.46F, 0.83F, -4.62F, 0.92F, 0.74F, 0.65F)
                        .texOffs(51, 125).mirror(false).addBox(0.83F, 0.83F, -4.62F, 0.92F, 0.74F, 0.65F),
                PartPose.offsetAndRotation(0F, 4.62F, 0.09F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 24).mirror(false).addBox(-5.17F, -6.65F, -3.7F, 10.35F, 7.02F, 7.39F)
                        .texOffs(44, 101).mirror(false).addBox(-4.06F, -6.28F, -4.43F, 8.13F, 5.91F, 1.11F),
                PartPose.offsetAndRotation(0F, -1.48F, 0.18F, 0.32F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(47, 0).mirror(false).addBox(-7.39F, -8.68F, -4.25F, 14.78F, 9.05F, 8.5F)
                        .texOffs(35, 110).mirror(false).addBox(-5.17F, -7.94F, -4.8F, 10.35F, 4.25F, 0.92F)
                        .texOffs(0, 81).mirror(false).addBox(-5.54F, -10.72F, -2.03F, 11.09F, 2.4F, 5.73F)
                        .texOffs(69, 118).mirror(false).addBox(-6.47F, -5.54F, -4.53F, 2.77F, 2.77F, 0.37F)
                        .texOffs(37, 81).mirror(false).addBox(-3.88F, -10.16F, -3.33F, 7.76F, 1.48F, 6.65F),
                PartPose.offsetAndRotation(0F, -6.1F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 70).mirror(false).addBox(-3.14F, -2.4F, -3.14F, 6.28F, 3.14F, 5.17F),
                PartPose.offsetAndRotation(0F, -9.05F, -2.77F, -0.16F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(39, 24).mirror(false).addBox(-3.7F, -6.65F, -4.06F, 7.39F, 6.84F, 7.21F)
                        .texOffs(78, 118).mirror(false).addBox(-4.06F, -5.73F, -4.8F, 8.13F, 1.48F, 1.48F)
                        .texOffs(13, 118).mirror(false).addBox(-1.29F, -4.43F, -5.27F, 2.59F, 2.22F, 1.29F)
                        .texOffs(56, 125).mirror(false).addBox(-1.02F, -2.68F, -5.31F, 2.03F, 0.46F, 0.18F)
                        .texOffs(60, 110).mirror(false).addBox(-3.97F, -3.33F, -4.25F, 7.94F, 2.77F, 2.22F)
                        .texOffs(65, 125).mirror(false).addBox(-2.96F, -4.16F, -4.3F, 1.66F, 0.83F, 0.18F)
                        .texOffs(72, 125).mirror().addBox(1.29F, -4.16F, -4.3F, 1.66F, 0.83F, 0.18F),
                PartPose.offsetAndRotation(0F, -2.03F, -1.48F, -0.26F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(0, 110).mirror(false).addBox(-0.37F, -1.02F, 0F, 0.92F, 2.03F, 3.14F)
                        .texOffs(79, 125).mirror(false).addBox(-0.55F, 0.37F, 1.11F, 0.92F, 0.92F, 0.74F),
                PartPose.offsetAndRotation(3.7F, -4.25F, -0.37F, 0.15F, -0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(11, 110).mirror().addBox(-0.55F, -1.02F, 0F, 0.92F, 2.03F, 3.14F)
                        .texOffs(84, 125).mirror(false).addBox(-0.37F, 0.37F, 1.11F, 0.92F, 0.92F, 0.74F),
                PartPose.offsetAndRotation(-3.7F, -4.25F, -0.37F, 0.15F, 0.55F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(67, 101).mirror(false).addBox(-3.51F, 0F, -4.06F, 7.02F, 2.59F, 4.62F)
                        .texOffs(89, 125).mirror(false).addBox(-2.77F, -0.18F, -4.34F, 5.54F, 0.74F, 0.55F)
                        .texOffs(83, 110).mirror(false).addBox(1.66F, -2.77F, -4.06F, 1.11F, 3.14F, 1.11F)
                        .texOffs(92, 110).mirror().addBox(-2.77F, -2.77F, -4.06F, 1.11F, 3.14F, 1.11F)
                        .texOffs(104, 125).mirror(false).addBox(-1.11F, -0.46F, -4.25F, 0.55F, 0.55F, 0.37F)
                        .texOffs(109, 125).mirror().addBox(0.55F, -0.46F, -4.25F, 0.55F, 0.55F, 0.37F),
                PartPose.offsetAndRotation(0F, -1.11F, -1.11F, 0F, 0F, 0F));
        PartDefinition p_topknot = p_head.addOrReplaceChild("topknot", CubeListBuilder.create()
                        .texOffs(22, 110).mirror(false).addBox(-1.02F, 0F, -1.02F, 2.03F, 3.33F, 2.03F)
                        .texOffs(101, 118).mirror(false).addBox(-1.29F, 0.37F, -1.29F, 2.59F, 0.74F, 2.59F),
                PartPose.offsetAndRotation(0F, -6.47F, 1.48F, 0.55F, 0F, 0F));
        PartDefinition p_topknot_2 = p_topknot.addOrReplaceChild("topknot_2", CubeListBuilder.create()
                        .texOffs(101, 110).mirror(false).addBox(-0.85F, 0F, -0.85F, 1.71F, 3.33F, 1.71F),
                PartPose.offsetAndRotation(0F, 3.14F, 0F, 0.25F, 0F, 0F));
        p_topknot_2.addOrReplaceChild("topknot_3", CubeListBuilder.create()
                        .texOffs(110, 110).mirror(false).addBox(-0.69F, 0F, -0.69F, 1.39F, 3.33F, 1.39F),
                PartPose.offsetAndRotation(0F, 3.14F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(72, 24).mirror(false).addBox(-2.77F, -2.03F, -2.86F, 5.54F, 8.87F, 5.73F),
                PartPose.offsetAndRotation(8.13F, -7.39F, 0F, -0.38F, 0F, -0.16F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(15, 41).mirror(false).addBox(-2.49F, 0F, -2.49F, 4.99F, 7.39F, 4.99F)
                        .texOffs(27, 70).mirror(false).addBox(-2.77F, 3.33F, -2.77F, 5.54F, 3.33F, 5.54F)
                        .texOffs(68, 81).mirror(false).addBox(-2.86F, 0.18F, -2.86F, 5.73F, 2.96F, 5.73F),
                PartPose.offsetAndRotation(0F, 7.94F, 0.18F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(93, 81).mirror(false).addBox(-2.12F, 0F, -2.22F, 4.25F, 3.33F, 4.43F)
                        .texOffs(0, 125).mirror(false).addBox(-2.31F, 0.55F, -2.49F, 4.62F, 1.11F, 0.92F),
                PartPose.offsetAndRotation(0F, 7.21F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                        .texOffs(21, 57).mirror(false).addBox(-2.59F, -1.48F, -3.51F, 6.47F, 2.96F, 7.02F)
                        .texOffs(0, 91).mirror(false).addBox(-2.22F, 1.29F, -3.14F, 5.91F, 1.48F, 6.28F),
                PartPose.offsetAndRotation(0.55F, -2.4F, 0F, 0F, 0F, -0.18F));
        p_left_pauldron.addOrReplaceChild("pauldron_spike_0", CubeListBuilder.create()
                        .texOffs(24, 118).mirror(false).addBox(-0.55F, -2.96F, -0.55F, 1.11F, 2.96F, 1.11F),
                PartPose.offsetAndRotation(2.4F, -1.11F, -2.22F, 0F, 0F, -0.5F));
        p_left_pauldron.addOrReplaceChild("pauldron_spike_1", CubeListBuilder.create()
                        .texOffs(33, 118).mirror(false).addBox(-0.55F, -2.96F, -0.55F, 1.11F, 2.96F, 1.11F),
                PartPose.offsetAndRotation(2.4F, -1.11F, 0F, 0F, 0F, -0.5F));
        p_left_pauldron.addOrReplaceChild("pauldron_spike_2", CubeListBuilder.create()
                        .texOffs(42, 118).mirror(false).addBox(-0.55F, -2.96F, -0.55F, 1.11F, 2.96F, 1.11F),
                PartPose.offsetAndRotation(2.4F, -1.11F, 2.22F, 0F, 0F, -0.5F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(97, 24).mirror().addBox(-2.77F, -2.03F, -2.86F, 5.54F, 8.87F, 5.73F),
                PartPose.offsetAndRotation(-8.13F, -7.39F, 0F, -0.38F, 0F, 0.16F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(36, 41).mirror().addBox(-2.49F, 0F, -2.49F, 4.99F, 7.39F, 4.99F)
                        .texOffs(52, 70).mirror().addBox(-2.77F, 3.33F, -2.77F, 5.54F, 3.33F, 5.54F),
                PartPose.offsetAndRotation(0F, 7.94F, 0.18F, -0.32F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(27, 91).mirror().addBox(-2.12F, 0F, -2.22F, 4.25F, 3.33F, 4.43F)
                        .texOffs(13, 125).mirror().addBox(-2.31F, 0.55F, -2.49F, 4.62F, 1.11F, 0.92F),
                PartPose.offsetAndRotation(0F, 7.21F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.74F, -0.74F, -14.78F, 1.48F, 1.48F, 20.32F)
                        .texOffs(0, 118).mirror(false).addBox(-0.92F, -0.92F, -1.85F, 1.85F, 1.85F, 3.7F)
                        .texOffs(0, 41).mirror(false).addBox(-0.46F, -1.29F, -15.15F, 0.92F, 8.31F, 5.54F)
                        .texOffs(94, 101).mirror(false).addBox(-0.55F, 6.28F, -15.33F, 1.11F, 1.11F, 5.91F)
                        .texOffs(51, 118).mirror(false).addBox(-0.55F, -3.88F, -13.49F, 1.11F, 2.77F, 1.85F)
                        .texOffs(114, 118).mirror(false).addBox(-0.92F, -0.92F, -16.07F, 1.85F, 1.85F, 1.11F),
                PartPose.offsetAndRotation(0F, 1.85F, 0F, 0.2F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END orc_brute
    }

    public static LayerDefinition createRavagerLayer() {
        // GENERATED-START orc_ravager (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(42, 31).mirror(false).addBox(-3.4F, -1.62F, -2.75F, 6.8F, 3.73F, 5.51F)
                        .texOffs(69, 31).mirror(false).addBox(-3.67F, -1.94F, -3.08F, 7.35F, 1.3F, 6.15F)
                        .texOffs(47, 76).mirror(false).addBox(-1.13F, -2.19F, -3.4F, 2.27F, 1.78F, 0.49F),
                PartPose.offsetAndRotation(0F, 12.99F, 0.81F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(67, 53).mirror(false).addBox(-2.27F, 0F, -0.32F, 4.53F, 5.26F, 0.65F),
                PartPose.offsetAndRotation(0F, 0.65F, -2.92F, -0.05F, 0F, 0F));
        p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create()
                        .texOffs(80, 53).mirror(false).addBox(-2.75F, 0F, -0.32F, 5.51F, 5.67F, 0.65F),
                PartPose.offsetAndRotation(0F, 0.65F, 2.92F, 0.08F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(71, 17).mirror(false).addBox(-2.02F, -0.81F, -2.11F, 4.05F, 5.83F, 4.21F)
                        .texOffs(55, 43).mirror(false).addBox(-2.19F, -0.49F, -2.27F, 4.37F, 2.59F, 4.53F),
                PartPose.offsetAndRotation(2.11F, 1.3F, 0F, -0.32F, 0F, -0.07F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(100, 31).mirror(false).addBox(-1.7F, 0F, -1.7F, 3.4F, 4.53F, 3.4F)
                        .texOffs(95, 53).mirror(false).addBox(-1.94F, 1.94F, -1.94F, 3.89F, 2.27F, 3.89F),
                PartPose.offsetAndRotation(0F, 4.78F, -0.16F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(0, 62).mirror(false).addBox(-1.86F, 0F, -3.56F, 3.73F, 1.46F, 4.86F)
                        .texOffs(84, 76).mirror(false).addBox(-1.54F, 0.73F, -4.05F, 0.81F, 0.65F, 0.57F)
                        .texOffs(89, 76).mirror(false).addBox(-0.4F, 0.73F, -4.05F, 0.81F, 0.65F, 0.57F)
                        .texOffs(94, 76).mirror(false).addBox(0.73F, 0.73F, -4.05F, 0.81F, 0.65F, 0.57F),
                PartPose.offsetAndRotation(0F, 4.05F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(92, 17).mirror().addBox(-2.02F, -0.81F, -2.11F, 4.05F, 5.83F, 4.21F)
                        .texOffs(76, 43).mirror().addBox(-2.19F, -0.49F, -2.27F, 4.37F, 2.59F, 4.53F),
                PartPose.offsetAndRotation(-2.11F, 1.3F, 0F, -0.32F, 0F, 0.07F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(0, 43).mirror().addBox(-1.7F, 0F, -1.7F, 3.4F, 4.53F, 3.4F)
                        .texOffs(19, 62).mirror().addBox(-1.94F, 1.94F, -1.94F, 3.89F, 2.27F, 3.89F),
                PartPose.offsetAndRotation(0F, 4.78F, -0.16F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(36, 62).mirror().addBox(-1.86F, 0F, -3.56F, 3.73F, 1.46F, 4.86F)
                        .texOffs(99, 76).mirror(false).addBox(-1.54F, 0.73F, -4.05F, 0.81F, 0.65F, 0.57F)
                        .texOffs(104, 76).mirror(false).addBox(-0.4F, 0.73F, -4.05F, 0.81F, 0.65F, 0.57F)
                        .texOffs(109, 76).mirror(false).addBox(0.73F, 0.73F, -4.05F, 0.81F, 0.65F, 0.57F),
                PartPose.offsetAndRotation(0F, 4.05F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(39, 0).mirror(false).addBox(-3.81F, -5.83F, -3.24F, 7.62F, 6.15F, 6.48F)
                        .texOffs(55, 62).mirror(false).addBox(-2.99F, -5.51F, -3.89F, 5.99F, 5.18F, 0.97F),
                PartPose.offsetAndRotation(0F, -1.3F, 0.16F, 0.32F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-5.44F, -7.61F, -3.73F, 10.88F, 7.94F, 7.45F)
                        .texOffs(0, 70).mirror(false).addBox(-3.81F, -6.96F, -4.21F, 7.62F, 3.73F, 0.81F)
                        .texOffs(17, 43).mirror(false).addBox(-4.08F, -9.39F, -1.78F, 8.16F, 2.11F, 5.02F)
                        .texOffs(0, 81).mirror(false).addBox(-5.67F, -6.96F, -3.85F, 9.52F, 0.81F, 0.24F)
                        .texOffs(23, 81).mirror(false).addBox(-5.67F, -4.53F, -3.85F, 9.52F, 0.81F, 0.24F)
                        .texOffs(46, 81).mirror(false).addBox(-5.67F, -2.11F, -3.85F, 9.52F, 0.81F, 0.24F)
                        .texOffs(48, 43).mirror(false).addBox(-5.18F, -7.77F, -3.97F, 1.62F, 7.94F, 0.4F)
                        .texOffs(56, 76).mirror(false).addBox(-4.7F, -4.86F, -4.29F, 0.81F, 1.13F, 0.4F),
                PartPose.offsetAndRotation(0F, -5.34F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(97, 43).mirror(false).addBox(-2.75F, -2.11F, -2.75F, 5.51F, 2.75F, 4.53F),
                PartPose.offsetAndRotation(0F, -7.94F, -2.43F, -0.16F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 17).mirror(false).addBox(-3.24F, -5.83F, -3.56F, 6.48F, 5.99F, 6.32F)
                        .texOffs(0, 76).mirror(false).addBox(-3.56F, -5.02F, -4.21F, 7.13F, 1.3F, 1.3F)
                        .texOffs(21, 76).mirror(false).addBox(-1.13F, -3.89F, -4.62F, 2.27F, 1.94F, 1.13F)
                        .texOffs(69, 81).mirror(false).addBox(-0.89F, -2.35F, -4.66F, 1.78F, 0.4F, 0.16F)
                        .texOffs(19, 70).mirror(false).addBox(-3.48F, -2.92F, -3.73F, 6.96F, 2.43F, 1.94F)
                        .texOffs(76, 81).mirror(false).addBox(-2.59F, -3.64F, -3.77F, 1.46F, 0.73F, 0.16F)
                        .texOffs(83, 81).mirror().addBox(1.13F, -3.64F, -3.77F, 1.46F, 0.73F, 0.16F)
                        .texOffs(38, 70).mirror(false).addBox(-0.73F, -7.77F, -2.59F, 1.46F, 2.11F, 1.62F)
                        .texOffs(47, 70).mirror(false).addBox(-0.73F, -7.53F, -0.97F, 1.46F, 2.11F, 1.62F)
                        .texOffs(56, 70).mirror(false).addBox(-0.73F, -7.29F, 0.65F, 1.46F, 2.11F, 1.62F)
                        .texOffs(90, 81).mirror(false).addBox(-3.28F, -4.53F, -3.64F, 6.56F, 0.65F, 0.16F),
                PartPose.offsetAndRotation(0F, -1.78F, -1.3F, -0.26F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(65, 70).mirror(false).addBox(-0.32F, -0.89F, 0F, 0.81F, 1.78F, 2.75F)
                        .texOffs(107, 81).mirror(false).addBox(-0.49F, 0.32F, 0.97F, 0.81F, 0.81F, 0.65F),
                PartPose.offsetAndRotation(3.24F, -3.73F, -0.32F, 0.15F, -0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(74, 70).mirror().addBox(-0.49F, -0.89F, 0F, 0.81F, 1.78F, 2.75F)
                        .texOffs(112, 81).mirror(false).addBox(-0.32F, 0.32F, 0.97F, 0.81F, 0.81F, 0.65F),
                PartPose.offsetAndRotation(-3.24F, -3.73F, -0.32F, 0.15F, 0.55F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 53).mirror(false).addBox(-3.08F, 0F, -3.56F, 6.15F, 2.27F, 4.05F)
                        .texOffs(0, 84).mirror(false).addBox(-2.43F, -0.16F, -3.81F, 4.86F, 0.65F, 0.49F)
                        .texOffs(32, 76).mirror(false).addBox(1.46F, -1.94F, -3.56F, 0.97F, 2.27F, 0.97F)
                        .texOffs(37, 76).mirror().addBox(-2.43F, -1.94F, -3.56F, 0.97F, 2.27F, 0.97F)
                        .texOffs(13, 84).mirror(false).addBox(-0.97F, -0.4F, -3.73F, 0.49F, 0.49F, 0.32F)
                        .texOffs(18, 84).mirror().addBox(0.49F, -0.4F, -3.73F, 0.49F, 0.49F, 0.32F),
                PartPose.offsetAndRotation(0F, -0.97F, -0.97F, 0F, 0F, 0F));
        PartDefinition p_topknot = p_head.addOrReplaceChild("topknot", CubeListBuilder.create()
                        .texOffs(83, 70).mirror(false).addBox(-0.73F, 0F, -0.73F, 1.46F, 2.92F, 1.46F)
                        .texOffs(61, 76).mirror(false).addBox(-0.97F, 0.32F, -0.97F, 1.94F, 0.65F, 1.94F),
                PartPose.offsetAndRotation(0F, -5.83F, 2.43F, 0.9F, 0F, 0F));
        PartDefinition p_topknot_2 = p_topknot.addOrReplaceChild("topknot_2", CubeListBuilder.create()
                        .texOffs(92, 70).mirror(false).addBox(-0.59F, 0F, -0.59F, 1.17F, 2.92F, 1.17F),
                PartPose.offsetAndRotation(0F, 2.75F, 0F, 0.25F, 0F, 0F));
        p_topknot_2.addOrReplaceChild("topknot_3", CubeListBuilder.create()
                        .texOffs(42, 76).mirror(false).addBox(-0.45F, 0F, -0.45F, 0.89F, 2.92F, 0.89F),
                PartPose.offsetAndRotation(0F, 2.75F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(70, 0).mirror(false).addBox(-2.43F, -1.78F, -2.51F, 4.86F, 7.77F, 5.02F),
                PartPose.offsetAndRotation(6.06F, -6.48F, 0F, -0.38F, 0F, -0.16F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(29, 17).mirror(false).addBox(-2.19F, 0F, -2.19F, 4.37F, 6.48F, 4.37F)
                        .texOffs(25, 53).mirror(false).addBox(-2.43F, 2.92F, -2.43F, 4.86F, 2.92F, 4.86F),
                PartPose.offsetAndRotation(0F, 6.96F, 0.16F, -0.32F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(70, 62).mirror(false).addBox(-1.86F, 0F, -1.94F, 3.73F, 2.92F, 3.89F)
                        .texOffs(23, 84).mirror(false).addBox(-2.02F, 0.49F, -2.19F, 4.05F, 0.97F, 0.81F),
                PartPose.offsetAndRotation(0F, 6.32F, 0F, 0F, 0F, 0F));
        PartDefinition p_offhand = p_left_hand.addOrReplaceChild("offhand", CubeListBuilder.create()
                        .texOffs(101, 70).mirror(false).addBox(-0.57F, -0.57F, -1.3F, 1.13F, 1.13F, 2.92F)
                        .texOffs(0, 31).mirror(false).addBox(-0.24F, -0.65F, -9.72F, 0.49F, 1.94F, 8.42F)
                        .texOffs(70, 76).mirror(false).addBox(-0.73F, -0.73F, -1.78F, 1.46F, 1.46F, 0.49F),
                PartPose.offsetAndRotation(0F, 1.62F, 0F, 0.45F, 0F, 0F));
        p_offhand.addOrReplaceChild("offhand_hook", CubeListBuilder.create()
                        .texOffs(104, 62).mirror(false).addBox(-0.24F, -0.65F, -2.92F, 0.49F, 1.62F, 3.08F),
                PartPose.offsetAndRotation(0F, 0.32F, -9.72F, 0.9F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(93, 0).mirror().addBox(-2.43F, -1.78F, -2.51F, 4.86F, 7.77F, 5.02F),
                PartPose.offsetAndRotation(-6.06F, -6.48F, 0F, -0.38F, 0F, 0.16F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(50, 17).mirror().addBox(-2.19F, 0F, -2.19F, 4.37F, 6.48F, 4.37F)
                        .texOffs(46, 53).mirror().addBox(-2.43F, 2.92F, -2.43F, 4.86F, 2.92F, 4.86F),
                PartPose.offsetAndRotation(0F, 6.96F, 0.16F, -0.32F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(87, 62).mirror().addBox(-1.86F, 0F, -1.94F, 3.73F, 2.92F, 3.89F)
                        .texOffs(36, 84).mirror().addBox(-2.02F, 0.49F, -2.19F, 4.05F, 0.97F, 0.81F),
                PartPose.offsetAndRotation(0F, 6.32F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(112, 70).mirror(false).addBox(-0.57F, -0.57F, -1.3F, 1.13F, 1.13F, 2.92F)
                        .texOffs(21, 31).mirror(false).addBox(-0.24F, -0.65F, -9.72F, 0.49F, 1.94F, 8.42F)
                        .texOffs(77, 76).mirror(false).addBox(-0.73F, -0.73F, -1.78F, 1.46F, 1.46F, 0.49F),
                PartPose.offsetAndRotation(0F, 1.62F, 0F, 0.45F, 0F, 0F));
        p_weapon.addOrReplaceChild("weapon_hook", CubeListBuilder.create()
                        .texOffs(115, 62).mirror(false).addBox(-0.24F, -0.65F, -2.92F, 0.49F, 1.62F, 3.08F),
                PartPose.offsetAndRotation(0F, 0.32F, -9.72F, 0.9F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END orc_ravager
    }

    public static LayerDefinition createBonecallerLayer() {
        // GENERATED-START orc_bonecaller (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(33, 44).mirror(false).addBox(-3.43F, -1.67F, -2.84F, 6.86F, 3.85F, 5.69F)
                        .texOffs(0, 56).mirror(false).addBox(-3.7F, -2.01F, -3.18F, 7.41F, 1.34F, 6.36F)
                        .texOffs(115, 93).mirror(false).addBox(-1.17F, -2.26F, -3.51F, 2.34F, 1.84F, 0.5F),
                PartPose.offsetAndRotation(0F, 12.62F, 0.84F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(107, 76).mirror(false).addBox(-2.34F, 0F, -0.33F, 4.69F, 5.44F, 0.67F),
                PartPose.offsetAndRotation(0F, 0.67F, -3.01F, -0.05F, 0F, 0F));
        p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create()
                        .texOffs(0, 85).mirror(false).addBox(-2.84F, 0F, -0.33F, 5.69F, 5.86F, 0.67F),
                PartPose.offsetAndRotation(0F, 0.67F, 3.01F, 0.08F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(29, 29).mirror(false).addBox(-2.09F, -0.84F, -2.18F, 4.18F, 6.02F, 4.35F)
                        .texOffs(44, 66).mirror(false).addBox(-2.26F, -0.5F, -2.34F, 4.52F, 2.68F, 4.69F),
                PartPose.offsetAndRotation(2.13F, 1.34F, 0F, -0.32F, 0F, -0.07F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(31, 56).mirror(false).addBox(-1.76F, 0F, -1.76F, 3.51F, 4.69F, 3.51F)
                        .texOffs(65, 66).mirror(false).addBox(-2.01F, 2.01F, -2.01F, 4.02F, 2.34F, 4.02F),
                PartPose.offsetAndRotation(0F, 4.94F, -0.17F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(86, 66).mirror(false).addBox(-1.92F, 0F, -3.68F, 3.85F, 1.51F, 5.02F)
                        .texOffs(38, 99).mirror(false).addBox(-1.59F, 0.75F, -4.18F, 0.84F, 0.67F, 0.59F)
                        .texOffs(43, 99).mirror(false).addBox(-0.42F, 0.75F, -4.18F, 0.84F, 0.67F, 0.59F)
                        .texOffs(48, 99).mirror(false).addBox(0.75F, 0.75F, -4.18F, 0.84F, 0.67F, 0.59F),
                PartPose.offsetAndRotation(0F, 4.18F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(50, 29).mirror().addBox(-2.09F, -0.84F, -2.18F, 4.18F, 6.02F, 4.35F)
                        .texOffs(107, 66).mirror().addBox(-2.26F, -0.5F, -2.34F, 4.52F, 2.68F, 4.69F),
                PartPose.offsetAndRotation(-2.13F, 1.34F, 0F, -0.32F, 0F, 0.07F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(48, 56).mirror().addBox(-1.76F, 0F, -1.76F, 3.51F, 4.69F, 3.51F)
                        .texOffs(0, 76).mirror().addBox(-2.01F, 2.01F, -2.01F, 4.02F, 2.34F, 4.02F),
                PartPose.offsetAndRotation(0F, 4.94F, -0.17F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(21, 76).mirror().addBox(-1.92F, 0F, -3.68F, 3.85F, 1.51F, 5.02F)
                        .texOffs(53, 99).mirror(false).addBox(-1.59F, 0.75F, -4.18F, 0.84F, 0.67F, 0.59F)
                        .texOffs(58, 99).mirror(false).addBox(-0.42F, 0.75F, -4.18F, 0.84F, 0.67F, 0.59F)
                        .texOffs(63, 99).mirror(false).addBox(0.75F, 0.75F, -4.18F, 0.84F, 0.67F, 0.59F),
                PartPose.offsetAndRotation(0F, 4.18F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(98, 0).mirror(false).addBox(-3.84F, -6.02F, -3.35F, 7.68F, 6.36F, 6.69F)
                        .texOffs(15, 85).mirror(false).addBox(-3.02F, -5.69F, -4.02F, 6.04F, 5.35F, 1F),
                PartPose.offsetAndRotation(0F, -1.34F, 0.17F, 0.48F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(9, 0).mirror(false).addBox(-5.49F, -7.86F, -3.85F, 10.98F, 8.2F, 7.7F)
                        .texOffs(0, 93).mirror(false).addBox(-3.84F, -7.19F, -4.35F, 7.68F, 3.85F, 0.84F)
                        .texOffs(65, 56).mirror(false).addBox(-4.12F, -9.7F, -1.84F, 8.23F, 2.18F, 5.19F)
                        .texOffs(124, 93).mirror(false).addBox(-3.76F, -5.4F, -4.43F, 0.84F, 1.34F, 0.5F)
                        .texOffs(0, 99).mirror(false).addBox(-2.09F, -5.9F, -4.43F, 0.84F, 1.34F, 0.5F)
                        .texOffs(5, 99).mirror(false).addBox(-0.42F, -6.4F, -4.43F, 0.84F, 1.34F, 0.5F)
                        .texOffs(10, 99).mirror(false).addBox(1.25F, -6.15F, -4.43F, 0.84F, 1.34F, 0.5F)
                        .texOffs(15, 99).mirror(false).addBox(2.93F, -5.65F, -4.43F, 0.84F, 1.34F, 0.5F)
                        .texOffs(68, 99).mirror(false).addBox(-2.84F, -4.69F, -4.35F, 5.69F, 0.67F, 0.33F)
                        .texOffs(83, 99).mirror(false).addBox(-2.51F, -3.35F, -4.35F, 5.02F, 0.67F, 0.33F),
                PartPose.offsetAndRotation(0F, -5.52F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(42, 76).mirror(false).addBox(-2.84F, -2.18F, -2.84F, 5.69F, 2.84F, 4.69F),
                PartPose.offsetAndRotation(0F, -8.2F, -2.51F, -0.24F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 29).mirror(false).addBox(-3.35F, -6.02F, -3.68F, 6.69F, 6.19F, 6.53F)
                        .texOffs(48, 93).mirror(false).addBox(-3.68F, -5.19F, -4.35F, 7.36F, 1.34F, 1.34F)
                        .texOffs(19, 93).mirror(false).addBox(-1.17F, -4.02F, -4.77F, 2.34F, 2.01F, 1.17F)
                        .texOffs(98, 99).mirror(false).addBox(-0.92F, -2.43F, -4.81F, 1.84F, 0.42F, 0.17F)
                        .texOffs(57, 85).mirror(false).addBox(-3.6F, -3.01F, -3.85F, 7.19F, 2.51F, 2.01F)
                        .texOffs(105, 99).mirror(false).addBox(-2.68F, -3.76F, -3.89F, 1.51F, 0.75F, 0.17F)
                        .texOffs(112, 99).mirror().addBox(1.17F, -3.76F, -3.89F, 1.51F, 0.75F, 0.17F),
                PartPose.offsetAndRotation(0F, -1.84F, -1.34F, -0.34F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(30, 93).mirror(false).addBox(-0.33F, -0.92F, 0F, 0.84F, 1.84F, 2.84F)
                        .texOffs(119, 99).mirror(false).addBox(-0.5F, 0.33F, 1F, 0.84F, 0.84F, 0.67F),
                PartPose.offsetAndRotation(3.35F, -3.85F, -0.33F, 0.15F, -0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(39, 93).mirror().addBox(-0.5F, -0.92F, 0F, 0.84F, 1.84F, 2.84F)
                        .texOffs(124, 99).mirror(false).addBox(-0.33F, 0.33F, 1F, 0.84F, 0.84F, 0.67F),
                PartPose.offsetAndRotation(-3.35F, -3.85F, -0.33F, 0.15F, 0.55F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(65, 76).mirror(false).addBox(-3.18F, 0F, -3.68F, 6.36F, 2.34F, 4.18F)
                        .texOffs(0, 103).mirror(false).addBox(-2.51F, -0.17F, -3.93F, 5.02F, 0.67F, 0.5F)
                        .texOffs(69, 93).mirror(false).addBox(1.51F, -2.01F, -3.68F, 1F, 2.34F, 1F)
                        .texOffs(74, 93).mirror().addBox(-2.51F, -2.01F, -3.68F, 1F, 2.34F, 1F)
                        .texOffs(15, 103).mirror(false).addBox(-1F, -0.42F, -3.85F, 0.5F, 0.5F, 0.33F)
                        .texOffs(20, 103).mirror().addBox(0.5F, -0.42F, -3.85F, 0.5F, 0.5F, 0.33F),
                PartPose.offsetAndRotation(0F, -1F, -1F, 0F, 0F, 0F));
        PartDefinition p_skull_mask = p_head.addOrReplaceChild("skull_mask", CubeListBuilder.create()
                        .texOffs(0, 44).mirror(false).addBox(-3.68F, -1.34F, -3.51F, 7.36F, 2.01F, 7.19F)
                        .texOffs(80, 85).mirror(false).addBox(-1.67F, -1F, -6.36F, 3.35F, 1.84F, 3.01F)
                        .texOffs(25, 103).mirror(false).addBox(-1F, -0.33F, -5.02F, 0.67F, 0.67F, 0.17F)
                        .texOffs(30, 103).mirror().addBox(0.33F, -0.33F, -5.02F, 0.67F, 0.67F, 0.17F),
                PartPose.offsetAndRotation(0F, -5.86F, -0.84F, -0.12F, 0F, 0F));
        PartDefinition p_left_horn = p_skull_mask.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(97, 85).mirror(false).addBox(-0.67F, -3.35F, -0.67F, 1.34F, 3.35F, 1.34F),
                PartPose.offsetAndRotation(3.35F, -0.67F, 0.42F, 0.5F, 0F, -0.9F));
        p_left_horn.addOrReplaceChild("left_horn_tip", CubeListBuilder.create()
                        .texOffs(79, 93).mirror(false).addBox(-0.5F, -2.84F, -0.5F, 1F, 2.84F, 1F),
                PartPose.offsetAndRotation(0F, -3.18F, 0F, 0.6F, 0F, 0F));
        PartDefinition p_right_horn = p_skull_mask.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(106, 85).mirror().addBox(-0.67F, -3.35F, -0.67F, 1.34F, 3.35F, 1.34F),
                PartPose.offsetAndRotation(-3.35F, -0.67F, 0.42F, 0.5F, 0F, 0.9F));
        p_right_horn.addOrReplaceChild("right_horn_tip", CubeListBuilder.create()
                        .texOffs(84, 93).mirror().addBox(-0.5F, -2.84F, -0.5F, 1F, 2.84F, 1F),
                PartPose.offsetAndRotation(0F, -3.18F, 0F, 0.6F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(48, 0).mirror(false).addBox(-2.51F, -1.84F, -2.59F, 5.02F, 8.03F, 5.19F),
                PartPose.offsetAndRotation(6.13F, -6.69F, 0F, -0.54F, 0F, -0.16F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(71, 29).mirror(false).addBox(-2.26F, 0F, -2.26F, 4.52F, 6.69F, 4.52F)
                        .texOffs(60, 44).mirror(false).addBox(-2.51F, 3.01F, -2.51F, 5.02F, 3.01F, 5.02F),
                PartPose.offsetAndRotation(0F, 7.19F, 0.17F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(96, 56).mirror(false).addBox(-1.92F, 0F, -2.01F, 3.85F, 3.01F, 4.02F)
                        .texOffs(35, 103).mirror(false).addBox(-2.09F, 0.5F, -2.26F, 4.18F, 1F, 0.84F),
                PartPose.offsetAndRotation(0F, 6.53F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(73, 0).mirror().addBox(-2.51F, -1.84F, -2.59F, 5.02F, 8.03F, 5.19F),
                PartPose.offsetAndRotation(-6.13F, -6.69F, 0F, -0.54F, 0F, 0.16F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(92, 29).mirror().addBox(-2.26F, 0F, -2.26F, 4.52F, 6.69F, 4.52F)
                        .texOffs(85, 44).mirror().addBox(-2.51F, 3.01F, -2.51F, 5.02F, 3.01F, 5.02F),
                PartPose.offsetAndRotation(0F, 7.19F, 0.17F, -0.32F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(0, 66).mirror().addBox(-1.92F, 0F, -2.01F, 3.85F, 3.01F, 4.02F)
                        .texOffs(48, 103).mirror().addBox(-2.09F, 0.5F, -2.26F, 4.18F, 1F, 0.84F),
                PartPose.offsetAndRotation(0F, 6.53F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.59F, -18.41F, -0.59F, 1.17F, 25.1F, 1.17F)
                        .texOffs(20, 99).mirror(false).addBox(-0.84F, -5.02F, -0.84F, 1.67F, 0.84F, 1.67F)
                        .texOffs(29, 99).mirror(false).addBox(-0.84F, 2.51F, -0.84F, 1.67F, 0.84F, 1.67F)
                        .texOffs(90, 76).mirror(false).addBox(-1.51F, -21.75F, -2.01F, 3.01F, 3.35F, 3.68F)
                        .texOffs(89, 93).mirror(false).addBox(-1F, -20.75F, -3.68F, 2.01F, 1.84F, 1.67F)
                        .texOffs(61, 103).mirror(false).addBox(-1.17F, -21.08F, -2.18F, 0.67F, 0.67F, 0.17F)
                        .texOffs(66, 103).mirror().addBox(0.5F, -21.08F, -2.18F, 0.67F, 0.67F, 0.17F),
                PartPose.offsetAndRotation(0F, 1.67F, 0F, 0.45F, 0F, 0F));
        p_weapon.addOrReplaceChild("staff_left_horn", CubeListBuilder.create()
                        .texOffs(100, 93).mirror(false).addBox(-0.42F, -2.51F, -0.42F, 0.84F, 2.51F, 0.84F),
                PartPose.offsetAndRotation(1.34F, -20.92F, 0.33F, 0.3F, 0F, -1.3F));
        p_weapon.addOrReplaceChild("staff_right_horn", CubeListBuilder.create()
                        .texOffs(105, 93).mirror().addBox(-0.42F, -2.51F, -0.42F, 0.84F, 2.51F, 0.84F),
                PartPose.offsetAndRotation(-1.34F, -20.92F, 0.33F, 0.3F, 0F, 1.3F));
        p_weapon.addOrReplaceChild("staff_fetish", CubeListBuilder.create()
                        .texOffs(110, 93).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.33F, 2.51F, 0.33F)
                        .texOffs(71, 103).mirror(false).addBox(-0.5F, 2.51F, -0.5F, 1F, 0.84F, 1F)
                        .texOffs(76, 103).mirror(false).addBox(-0.42F, 3.51F, -0.42F, 0.84F, 0.84F, 0.84F),
                PartPose.offsetAndRotation(0F, -18.07F, 0F, 0F, 0F, 0F));
        PartDefinition p_cape = p_chest.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(19, 66).mirror(false).addBox(-5.35F, 0F, -0.42F, 10.71F, 7.53F, 0.84F),
                PartPose.offsetAndRotation(0F, -8.37F, 3.68F, 0.12F, 0F, 0F));
        p_cape.addOrReplaceChild("cape_2", CubeListBuilder.create()
                        .texOffs(32, 85).mirror(false).addBox(-5.02F, 0F, -0.42F, 10.04F, 5.86F, 0.84F),
                PartPose.offsetAndRotation(0F, 7.36F, 0F, 0.08F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END orc_bonecaller
    }

    public static LayerDefinition createRiderLayer() {
        // GENERATED-START warg_rider (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(84, 33).mirror(false).addBox(-3.78F, -1.68F, -2.86F, 7.56F, 3.86F, 5.71F)
                        .texOffs(50, 46).mirror(false).addBox(-4.08F, -2.02F, -3.19F, 8.16F, 1.34F, 6.38F)
                        .texOffs(50, 92).mirror(false).addBox(-1.18F, -2.27F, -3.53F, 2.35F, 1.85F, 0.5F),
                PartPose.offsetAndRotation(0F, 12.58F, 0.84F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(67, 76).mirror(false).addBox(-2.35F, 0F, -0.34F, 4.7F, 5.46F, 0.67F),
                PartPose.offsetAndRotation(0F, 0.67F, -3.02F, -0.05F, 0F, 0F));
        p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create()
                        .texOffs(80, 76).mirror(false).addBox(-2.86F, 0F, -0.34F, 5.71F, 5.88F, 0.67F),
                PartPose.offsetAndRotation(0F, 0.67F, 3.02F, 0.08F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(0, 33).mirror(false).addBox(-2.1F, -0.84F, -2.18F, 4.2F, 6.05F, 4.37F)
                        .texOffs(0, 67).mirror(false).addBox(-2.27F, -0.5F, -2.35F, 4.53F, 2.69F, 4.7F),
                PartPose.offsetAndRotation(2.34F, 1.34F, 0F, -0.32F, 0F, -0.07F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(83, 46).mirror(false).addBox(-1.76F, 0F, -1.76F, 3.53F, 4.7F, 3.53F)
                        .texOffs(21, 67).mirror(false).addBox(-2.02F, 2.02F, -2.02F, 4.03F, 2.35F, 4.03F),
                PartPose.offsetAndRotation(0F, 4.95F, -0.17F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(42, 67).mirror(false).addBox(-1.93F, 0F, -3.7F, 3.86F, 1.51F, 5.04F)
                        .texOffs(85, 92).mirror(false).addBox(-1.6F, 0.76F, -4.2F, 0.84F, 0.67F, 0.59F)
                        .texOffs(90, 92).mirror(false).addBox(-0.42F, 0.76F, -4.2F, 0.84F, 0.67F, 0.59F)
                        .texOffs(95, 92).mirror(false).addBox(0.76F, 0.76F, -4.2F, 0.84F, 0.67F, 0.59F),
                PartPose.offsetAndRotation(0F, 4.2F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(21, 33).mirror().addBox(-2.1F, -0.84F, -2.18F, 4.2F, 6.05F, 4.37F)
                        .texOffs(63, 67).mirror().addBox(-2.27F, -0.5F, -2.35F, 4.53F, 2.69F, 4.7F),
                PartPose.offsetAndRotation(-2.34F, 1.34F, 0F, -0.32F, 0F, 0.07F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(100, 46).mirror().addBox(-1.76F, 0F, -1.76F, 3.53F, 4.7F, 3.53F)
                        .texOffs(84, 67).mirror().addBox(-2.02F, 2.02F, -2.02F, 4.03F, 2.35F, 4.03F),
                PartPose.offsetAndRotation(0F, 4.95F, -0.17F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(105, 67).mirror().addBox(-1.93F, 0F, -3.7F, 3.86F, 1.51F, 5.04F)
                        .texOffs(100, 92).mirror(false).addBox(-1.6F, 0.76F, -4.2F, 0.84F, 0.67F, 0.59F)
                        .texOffs(105, 92).mirror(false).addBox(-0.42F, 0.76F, -4.2F, 0.84F, 0.67F, 0.59F)
                        .texOffs(110, 92).mirror(false).addBox(0.76F, 0.76F, -4.2F, 0.84F, 0.67F, 0.59F),
                PartPose.offsetAndRotation(0F, 4.2F, 0.08F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(93, 0).mirror(false).addBox(-4.23F, -6.05F, -3.36F, 8.47F, 6.38F, 6.72F)
                        .texOffs(0, 76).mirror(false).addBox(-3.33F, -5.71F, -4.03F, 6.65F, 5.37F, 1.01F),
                PartPose.offsetAndRotation(0F, -1.34F, 0.17F, 0.32F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-6.05F, -7.89F, -3.86F, 12.09F, 8.23F, 7.73F)
                        .texOffs(33, 85).mirror(false).addBox(-4.23F, -7.22F, -4.37F, 8.47F, 3.86F, 0.84F)
                        .texOffs(0, 57).mirror(false).addBox(-4.53F, -9.74F, -1.85F, 9.07F, 2.18F, 5.21F)
                        .texOffs(33, 57).mirror(false).addBox(-6.21F, -7.39F, -4.2F, 12.43F, 7.05F, 0.84F)
                        .texOffs(62, 57).mirror(false).addBox(-0.5F, -7.39F, -4.45F, 1.01F, 7.05F, 0.34F)
                        .texOffs(101, 85).mirror(false).addBox(2.52F, -6.21F, -4.53F, 2.18F, 2.18F, 0.25F),
                PartPose.offsetAndRotation(0F, -5.54F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(19, 76).mirror(false).addBox(-2.86F, -2.18F, -2.86F, 5.71F, 2.86F, 4.7F),
                PartPose.offsetAndRotation(0F, -8.23F, -2.52F, -0.16F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 18).mirror(false).addBox(-3.36F, -6.05F, -3.7F, 6.72F, 6.21F, 6.55F)
                        .texOffs(0, 92).mirror(false).addBox(-3.7F, -5.21F, -4.37F, 7.39F, 1.34F, 1.34F)
                        .texOffs(54, 85).mirror(false).addBox(-1.18F, -4.03F, -4.79F, 2.35F, 2.02F, 1.18F)
                        .texOffs(115, 92).mirror(false).addBox(-0.92F, -2.44F, -4.83F, 1.85F, 0.42F, 0.17F)
                        .texOffs(95, 76).mirror(false).addBox(-3.61F, -3.02F, -3.86F, 7.22F, 2.52F, 2.02F)
                        .texOffs(122, 92).mirror(false).addBox(-2.69F, -3.78F, -3.91F, 1.51F, 0.76F, 0.17F)
                        .texOffs(0, 97).mirror().addBox(1.18F, -3.78F, -3.91F, 1.51F, 0.76F, 0.17F),
                PartPose.offsetAndRotation(0F, -1.85F, -1.34F, -0.26F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(65, 85).mirror(false).addBox(-0.34F, -0.92F, 0F, 0.84F, 1.85F, 2.86F)
                        .texOffs(7, 97).mirror(false).addBox(-0.5F, 0.34F, 1.01F, 0.84F, 0.84F, 0.67F),
                PartPose.offsetAndRotation(3.36F, -3.86F, -0.34F, 0.15F, -0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(74, 85).mirror().addBox(-0.5F, -0.92F, 0F, 0.84F, 1.85F, 2.86F)
                        .texOffs(12, 97).mirror(false).addBox(-0.34F, 0.34F, 1.01F, 0.84F, 0.84F, 0.67F),
                PartPose.offsetAndRotation(-3.36F, -3.86F, -0.34F, 0.15F, 0.55F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(42, 76).mirror(false).addBox(-3.19F, 0F, -3.7F, 6.38F, 2.35F, 4.2F)
                        .texOffs(17, 97).mirror(false).addBox(-2.52F, -0.17F, -3.95F, 5.04F, 0.67F, 0.5F)
                        .texOffs(83, 85).mirror(false).addBox(1.51F, -2.02F, -3.7F, 1.01F, 2.35F, 1.01F)
                        .texOffs(92, 85).mirror().addBox(-2.52F, -2.02F, -3.7F, 1.01F, 2.35F, 1.01F)
                        .texOffs(32, 97).mirror(false).addBox(-1.01F, -0.42F, -3.86F, 0.5F, 0.5F, 0.34F)
                        .texOffs(37, 97).mirror().addBox(0.5F, -0.42F, -3.86F, 0.5F, 0.5F, 0.34F),
                PartPose.offsetAndRotation(0F, -1.01F, -1.01F, 0F, 0F, 0F));
        PartDefinition p_topknot = p_head.addOrReplaceChild("topknot", CubeListBuilder.create()
                        .texOffs(118, 76).mirror(false).addBox(-0.92F, 0F, -0.92F, 1.85F, 3.02F, 1.85F)
                        .texOffs(21, 92).mirror(false).addBox(-1.18F, 0.34F, -1.18F, 2.35F, 0.67F, 2.35F),
                PartPose.offsetAndRotation(0F, -5.88F, 1.34F, 0.55F, 0F, 0F));
        p_topknot.addOrReplaceChild("topknot_2", CubeListBuilder.create()
                        .texOffs(0, 85).mirror(false).addBox(-0.78F, 0F, -0.78F, 1.55F, 3.02F, 1.55F),
                PartPose.offsetAndRotation(0F, 2.86F, 0F, 0.25F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(43, 0).mirror(false).addBox(-2.52F, -1.85F, -2.6F, 5.04F, 8.06F, 5.21F),
                PartPose.offsetAndRotation(6.7F, -6.72F, 0F, -0.38F, 0F, -0.16F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(42, 33).mirror(false).addBox(-2.27F, 0F, -2.27F, 4.53F, 6.72F, 4.53F)
                        .texOffs(0, 46).mirror(false).addBox(-2.52F, 3.02F, -2.52F, 5.04F, 3.02F, 5.04F),
                PartPose.offsetAndRotation(0F, 7.22F, 0.17F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(69, 57).mirror(false).addBox(-1.93F, 0F, -2.02F, 3.86F, 3.02F, 4.03F)
                        .texOffs(59, 92).mirror(false).addBox(-2.1F, 0.5F, -2.27F, 4.2F, 1.01F, 0.84F),
                PartPose.offsetAndRotation(0F, 6.55F, 0F, 0F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("buckler", CubeListBuilder.create()
                        .texOffs(29, 18).mirror(false).addBox(0F, -3.02F, -3.02F, 0.84F, 6.05F, 6.05F)
                        .texOffs(88, 57).mirror(false).addBox(0.17F, -3.36F, -0.5F, 0.76F, 6.72F, 1.01F)
                        .texOffs(34, 92).mirror(false).addBox(0.67F, -0.84F, -0.84F, 0.76F, 1.68F, 1.68F),
                PartPose.offsetAndRotation(2.35F, 3.02F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(68, 0).mirror().addBox(-2.52F, -1.85F, -2.6F, 5.04F, 8.06F, 5.21F),
                PartPose.offsetAndRotation(-6.7F, -6.72F, 0F, -0.38F, 0F, 0.16F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(63, 33).mirror().addBox(-2.27F, 0F, -2.27F, 4.53F, 6.72F, 4.53F)
                        .texOffs(25, 46).mirror().addBox(-2.52F, 3.02F, -2.52F, 5.04F, 3.02F, 5.04F),
                PartPose.offsetAndRotation(0F, 7.22F, 0.17F, -0.32F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(95, 57).mirror().addBox(-1.93F, 0F, -2.02F, 3.86F, 3.02F, 4.03F)
                        .texOffs(72, 92).mirror().addBox(-2.1F, 0.5F, -2.27F, 4.2F, 1.01F, 0.84F),
                PartPose.offsetAndRotation(0F, 6.55F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(9, 85).mirror(false).addBox(-0.59F, -0.59F, -1.34F, 1.18F, 1.18F, 3.19F)
                        .texOffs(41, 92).mirror(false).addBox(-1.01F, -1.01F, -2.02F, 2.02F, 2.02F, 0.67F)
                        .texOffs(46, 18).mirror(false).addBox(-0.34F, -0.84F, -10.92F, 0.67F, 3.02F, 8.9F)
                        .texOffs(22, 85).mirror(false).addBox(-0.38F, 1.51F, -11.25F, 0.76F, 1.18F, 3.36F),
                PartPose.offsetAndRotation(0F, 1.68F, 0F, 0.4F, 0F, 0F));
        p_chest.addOrReplaceChild("mantle", CubeListBuilder.create()
                        .texOffs(67, 18).mirror(false).addBox(-6.55F, -0.84F, -3.86F, 13.1F, 3.02F, 8.06F),
                PartPose.offsetAndRotation(0F, -8.9F, 0.34F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END warg_rider
    }

    public static LayerDefinition createWarbossLayer() {
        // GENERATED-START orc_warboss (tools/mobs/orc.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(166, 32).mirror(false).addBox(-6.03F, -2.23F, -3.8F, 12.06F, 5.14F, 7.6F)
                        .texOffs(0, 66).mirror(false).addBox(-6.51F, -2.68F, -4.24F, 13.03F, 1.79F, 8.49F)
                        .texOffs(222, 101).mirror(false).addBox(-1.56F, -3.02F, -4.69F, 3.13F, 2.46F, 0.67F)
                        .texOffs(131, 101).mirror(false).addBox(-5.59F, 2.23F, -4.69F, 11.17F, 3.35F, 0.89F),
                PartPose.offsetAndRotation(0F, 8.81F, 1.12F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("front_flap", CubeListBuilder.create()
                        .texOffs(137, 90).mirror(false).addBox(-3.13F, 0F, -0.45F, 6.26F, 7.26F, 0.89F),
                PartPose.offsetAndRotation(0F, 0.89F, -4.02F, -0.05F, 0F, 0F));
        p_hips.addOrReplaceChild("back_flap", CubeListBuilder.create()
                        .texOffs(154, 90).mirror(false).addBox(-3.8F, 0F, -0.45F, 7.6F, 7.82F, 0.89F),
                PartPose.offsetAndRotation(0F, 0.89F, 4.02F, 0.08F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(116, 32).mirror(false).addBox(-2.79F, -1.12F, -2.9F, 5.59F, 8.04F, 5.81F)
                        .texOffs(47, 66).mirror(false).addBox(-3.02F, -0.67F, -3.13F, 6.03F, 3.57F, 6.26F),
                PartPose.offsetAndRotation(3.74F, 1.79F, 0F, -0.32F, 0F, -0.07F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(152, 51).mirror(false).addBox(-2.35F, 0F, -2.35F, 4.69F, 6.26F, 4.69F)
                        .texOffs(172, 78).mirror(false).addBox(-2.68F, 2.68F, -2.68F, 5.36F, 3.13F, 5.36F),
                PartPose.offsetAndRotation(0F, 6.59F, -0.22F, 0.62F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(197, 78).mirror(false).addBox(-2.57F, 0F, -4.92F, 5.14F, 2.01F, 6.7F)
                        .texOffs(174, 109).mirror(false).addBox(-2.12F, 1.01F, -5.59F, 1.12F, 0.89F, 0.78F)
                        .texOffs(181, 109).mirror(false).addBox(-0.56F, 1.01F, -5.59F, 1.12F, 0.89F, 0.78F)
                        .texOffs(188, 109).mirror(false).addBox(1.01F, 1.01F, -5.59F, 1.12F, 0.89F, 0.78F),
                PartPose.offsetAndRotation(0F, 5.59F, 0.11F, -0.3F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(141, 32).mirror().addBox(-2.79F, -1.12F, -2.9F, 5.59F, 8.04F, 5.81F)
                        .texOffs(76, 66).mirror().addBox(-3.02F, -0.67F, -3.13F, 6.03F, 3.57F, 6.26F),
                PartPose.offsetAndRotation(-3.74F, 1.79F, 0F, -0.32F, 0F, 0.07F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(173, 51).mirror().addBox(-2.35F, 0F, -2.35F, 4.69F, 6.26F, 4.69F)
                        .texOffs(224, 78).mirror().addBox(-2.68F, 2.68F, -2.68F, 5.36F, 3.13F, 5.36F),
                PartPose.offsetAndRotation(0F, 6.59F, -0.22F, 0.62F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(0, 90).mirror().addBox(-2.57F, 0F, -4.92F, 5.14F, 2.01F, 6.7F)
                        .texOffs(195, 109).mirror(false).addBox(-2.12F, 1.01F, -5.59F, 1.12F, 0.89F, 0.78F)
                        .texOffs(202, 109).mirror(false).addBox(-0.56F, 1.01F, -5.59F, 1.12F, 0.89F, 0.78F)
                        .texOffs(209, 109).mirror(false).addBox(1.01F, 1.01F, -5.59F, 1.12F, 0.89F, 0.78F),
                PartPose.offsetAndRotation(0F, 5.59F, 0.11F, -0.3F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(158, 0).mirror(false).addBox(-6.76F, -8.04F, -4.47F, 13.51F, 8.49F, 8.94F)
                        .texOffs(27, 90).mirror(false).addBox(-5.31F, -7.6F, -5.36F, 10.62F, 7.15F, 1.34F),
                PartPose.offsetAndRotation(0F, -1.79F, 0.22F, 0.32F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(52, 0).mirror(false).addBox(-9.65F, -10.5F, -5.14F, 19.3F, 10.95F, 10.28F)
                        .texOffs(180, 90).mirror(false).addBox(-6.76F, -9.61F, -5.81F, 13.51F, 5.14F, 1.12F)
                        .texOffs(54, 90).mirror(false).addBox(-7.24F, -12.96F, -2.46F, 14.48F, 2.9F, 6.93F)
                        .texOffs(105, 66).mirror(false).addBox(-9.61F, -10.05F, -5.81F, 19.21F, 8.49F, 1.34F)
                        .texOffs(0, 109).mirror(false).addBox(-9.83F, -10.95F, -6.03F, 19.66F, 1.34F, 1.56F)
                        .texOffs(158, 101).mirror(false).addBox(-2.23F, -8.04F, -6.26F, 3.8F, 3.8F, 0.45F),
                PartPose.offsetAndRotation(0F, -7.37F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(150, 66).mirror(false).addBox(-3.8F, -2.9F, -3.8F, 7.6F, 3.8F, 6.26F),
                PartPose.offsetAndRotation(0F, -10.95F, -3.35F, -0.16F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(205, 0).mirror(false).addBox(-4.47F, -8.04F, -4.92F, 8.94F, 8.27F, 8.71F)
                        .texOffs(45, 109).mirror(false).addBox(-4.92F, -6.93F, -5.81F, 9.83F, 1.79F, 1.79F)
                        .texOffs(169, 101).mirror(false).addBox(-1.56F, -5.36F, -6.37F, 3.13F, 2.68F, 1.56F)
                        .texOffs(216, 109).mirror(false).addBox(-1.23F, -3.24F, -6.42F, 2.46F, 0.56F, 0.22F)
                        .texOffs(0, 101).mirror(false).addBox(-4.8F, -4.02F, -5.14F, 9.61F, 3.35F, 2.68F)
                        .texOffs(142, 109).mirror(false).addBox(-3.57F, -5.03F, -5.19F, 2.01F, 1.01F, 0.22F)
                        .texOffs(151, 109).mirror().addBox(1.56F, -5.03F, -5.19F, 2.01F, 1.01F, 0.22F),
                PartPose.offsetAndRotation(0F, -2.46F, -1.79F, -0.26F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(27, 101).mirror(false).addBox(-0.45F, -1.23F, 0F, 1.12F, 2.46F, 3.8F)
                        .texOffs(160, 109).mirror(false).addBox(-0.67F, 0.45F, 1.34F, 1.12F, 1.12F, 0.89F),
                PartPose.offsetAndRotation(4.47F, -5.14F, -0.45F, 0.15F, -0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(40, 101).mirror().addBox(-0.67F, -1.23F, 0F, 1.12F, 2.46F, 3.8F)
                        .texOffs(167, 109).mirror(false).addBox(-0.45F, 0.45F, 1.34F, 1.12F, 1.12F, 0.89F),
                PartPose.offsetAndRotation(-4.47F, -5.14F, -0.45F, 0.15F, 0.55F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(99, 90).mirror(false).addBox(-4.24F, 0F, -4.92F, 8.49F, 3.13F, 5.59F)
                        .texOffs(225, 109).mirror(false).addBox(-3.35F, -0.22F, -5.25F, 6.7F, 0.89F, 0.67F)
                        .texOffs(95, 101).mirror(false).addBox(2.01F, -3.35F, -4.92F, 1.34F, 3.8F, 1.34F)
                        .texOffs(104, 101).mirror().addBox(-3.35F, -3.35F, -4.92F, 1.34F, 3.8F, 1.34F)
                        .texOffs(242, 109).mirror(false).addBox(-1.34F, -0.56F, -5.14F, 0.67F, 0.67F, 0.45F)
                        .texOffs(247, 109).mirror().addBox(0.67F, -0.56F, -5.14F, 0.67F, 0.67F, 0.45F),
                PartPose.offsetAndRotation(0F, -1.34F, -1.34F, 0F, 0F, 0F));
        PartDefinition p_helm = p_head.addOrReplaceChild("helm", CubeListBuilder.create()
                        .texOffs(209, 32).mirror(false).addBox(-5.14F, -1.34F, -5.14F, 10.28F, 3.8F, 9.83F)
                        .texOffs(107, 51).mirror(false).addBox(-5.36F, 1.79F, -5.36F, 10.72F, 1.12F, 10.28F)
                        .texOffs(53, 101).mirror(false).addBox(-0.67F, -2.23F, -5.59F, 1.34F, 4.69F, 1.34F)
                        .texOffs(181, 66).mirror(false).addBox(3.91F, 2.68F, -4.02F, 1.12F, 4.47F, 5.14F)
                        .texOffs(198, 66).mirror().addBox(-5.03F, 2.68F, -4.02F, 1.12F, 4.47F, 5.14F),
                PartPose.offsetAndRotation(0F, -8.04F, -0.45F, 0F, 0F, 0F));
        PartDefinition p_left_horn = p_helm.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(213, 90).mirror(false).addBox(-1.12F, -4.92F, -1.12F, 2.23F, 4.92F, 2.23F),
                PartPose.offsetAndRotation(4.92F, -0.45F, 0.45F, 0.3F, 0F, -1.2F));
        p_left_horn.addOrReplaceChild("left_horn_tip", CubeListBuilder.create()
                        .texOffs(62, 101).mirror(false).addBox(-0.78F, -4.47F, -0.78F, 1.56F, 4.47F, 1.56F),
                PartPose.offsetAndRotation(0F, -4.69F, 0F, 0F, 0F, 0.9F));
        PartDefinition p_right_horn = p_helm.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(226, 90).mirror().addBox(-1.12F, -4.92F, -1.12F, 2.23F, 4.92F, 2.23F),
                PartPose.offsetAndRotation(-4.92F, -0.45F, 0.45F, 0.3F, 0F, 1.2F));
        p_right_horn.addOrReplaceChild("right_horn_tip", CubeListBuilder.create()
                        .texOffs(71, 101).mirror().addBox(-0.78F, -4.47F, -0.78F, 1.56F, 4.47F, 1.56F),
                PartPose.offsetAndRotation(0F, -4.69F, 0F, 0F, 0F, -0.9F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 32).mirror(false).addBox(-3.35F, -2.46F, -3.46F, 6.7F, 10.72F, 6.93F),
                PartPose.offsetAndRotation(10.56F, -8.94F, 0F, -0.38F, 0F, -0.16F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(58, 32).mirror(false).addBox(-3.02F, 0F, -3.02F, 6.03F, 8.94F, 6.03F)
                        .texOffs(194, 51).mirror(false).addBox(-3.35F, 4.02F, -3.35F, 6.7F, 4.02F, 6.7F)
                        .texOffs(215, 66).mirror(false).addBox(-3.46F, 0.22F, -3.46F, 6.93F, 3.8F, 6.93F),
                PartPose.offsetAndRotation(0F, 9.61F, 0.22F, -0.32F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(0, 78).mirror(false).addBox(-2.57F, 0F, -2.68F, 5.14F, 4.02F, 5.36F)
                        .texOffs(70, 109).mirror(false).addBox(-2.79F, 0.67F, -3.02F, 5.59F, 1.34F, 1.12F),
                PartPose.offsetAndRotation(0F, 8.71F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                        .texOffs(0, 51).mirror(false).addBox(-4.24F, -2.01F, -4.69F, 8.49F, 3.8F, 9.38F)
                        .texOffs(25, 78).mirror(false).addBox(-3.8F, 1.56F, -4.24F, 7.6F, 1.79F, 8.49F)
                        .texOffs(113, 101).mirror(false).addBox(2.23F, -4.92F, -2.23F, 1.34F, 3.35F, 1.34F)
                        .texOffs(182, 101).mirror(false).addBox(2.23F, -4.02F, 1.34F, 1.34F, 2.46F, 1.34F),
                PartPose.offsetAndRotation(0.67F, -2.9F, 0F, 0F, 0F, -0.22F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(29, 32).mirror().addBox(-3.35F, -2.46F, -3.46F, 6.7F, 10.72F, 6.93F),
                PartPose.offsetAndRotation(-10.56F, -8.94F, 0F, -0.38F, 0F, 0.16F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(87, 32).mirror().addBox(-3.02F, 0F, -3.02F, 6.03F, 8.94F, 6.03F)
                        .texOffs(223, 51).mirror().addBox(-3.35F, 4.02F, -3.35F, 6.7F, 4.02F, 6.7F)
                        .texOffs(60, 78).mirror().addBox(-3.46F, 0.22F, -3.46F, 6.93F, 3.8F, 6.93F),
                PartPose.offsetAndRotation(0F, 9.61F, 0.22F, -0.32F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(89, 78).mirror().addBox(-2.57F, 0F, -2.68F, 5.14F, 4.02F, 5.36F)
                        .texOffs(87, 109).mirror().addBox(-2.79F, 0.67F, -3.02F, 5.59F, 1.34F, 1.12F),
                PartPose.offsetAndRotation(0F, 8.71F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(39, 51).mirror(false).addBox(-1.01F, -1.01F, -6.7F, 2.01F, 2.01F, 10.05F)
                        .texOffs(191, 101).mirror(false).addBox(-1.01F, -1.23F, -2.9F, 2.01F, 2.46F, 1.12F)
                        .texOffs(202, 101).mirror(false).addBox(-1.01F, -1.23F, -5.14F, 2.01F, 2.46F, 1.12F)
                        .texOffs(0, 0).mirror(false).addBox(-0.56F, -2.23F, -24.58F, 1.12F, 11.17F, 18.32F)
                        .texOffs(115, 0).mirror(false).addBox(-0.67F, 8.49F, -25.02F, 1.34F, 1.34F, 18.77F)
                        .texOffs(104, 109).mirror(false).addBox(-0.67F, -0.67F, -23.01F, 1.34F, 1.79F, 1.79F),
                PartPose.offsetAndRotation(0F, 2.23F, 0F, 0.2F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_pauldron", CubeListBuilder.create()
                        .texOffs(68, 51).mirror().addBox(-4.24F, -2.01F, -4.69F, 8.49F, 3.8F, 9.38F)
                        .texOffs(114, 78).mirror().addBox(-3.8F, 1.56F, -4.24F, 7.6F, 1.79F, 8.49F)
                        .texOffs(122, 101).mirror().addBox(-3.57F, -4.92F, -2.23F, 1.34F, 3.35F, 1.34F)
                        .texOffs(213, 101).mirror().addBox(-3.57F, -4.02F, 1.34F, 1.34F, 2.46F, 1.34F),
                PartPose.offsetAndRotation(-0.67F, -2.9F, 0F, 0F, 0F, 0.22F));
        PartDefinition p_trophy_pole = p_chest.addOrReplaceChild("trophy_pole", CubeListBuilder.create()
                        .texOffs(43, 0).mirror(false).addBox(-0.89F, -22.34F, -0.89F, 1.79F, 24.58F, 1.79F)
                        .texOffs(113, 109).mirror(false).addBox(-5.59F, -20.11F, -0.78F, 11.17F, 1.56F, 1.56F)
                        .texOffs(149, 78).mirror(false).addBox(-2.23F, -26.81F, -2.9F, 4.47F, 4.47F, 5.14F)
                        .texOffs(80, 101).mirror(false).addBox(-1.34F, -25.47F, -6.03F, 2.68F, 2.23F, 3.35F)
                        .texOffs(252, 109).mirror(false).addBox(-1.56F, -25.69F, -3.13F, 0.89F, 0.89F, 0.22F)
                        .texOffs(0, 114).mirror().addBox(0.67F, -25.69F, -3.13F, 0.89F, 0.89F, 0.22F),
                PartPose.offsetAndRotation(2.9F, -6.7F, 5.59F, -0.15F, 0F, -0.12F));
        p_trophy_pole.addOrReplaceChild("rag_0", CubeListBuilder.create()
                        .texOffs(173, 90).mirror(false).addBox(0F, 0F, -0.22F, 1.56F, 7.82F, 0.45F),
                PartPose.offsetAndRotation(-4.92F, -19.33F, 0F, 0F, 0F, 0F));
        p_trophy_pole.addOrReplaceChild("rag_1", CubeListBuilder.create()
                        .texOffs(130, 90).mirror(false).addBox(0F, 0F, -0.22F, 1.56F, 8.94F, 0.45F),
                PartPose.offsetAndRotation(3.57F, -19.33F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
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
        float breath = Mth.sin(ageInTicks * 0.08F);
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
    }
}
