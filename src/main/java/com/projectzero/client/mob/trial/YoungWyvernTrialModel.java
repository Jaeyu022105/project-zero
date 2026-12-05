package com.projectzero.client.mob.trial;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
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
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * High-detail anatomical 3D trial model for Young Wyvern (v2 — larger, realistic proportions):
 * - 3-segment sculpted torso (deep keel ribcage, tucked waist, angled pelvis) + belly scutes + dorsal crest fins
 * - 4-segment S-curved articulated neck with individual spine ridges
 * - Sculpted draconic skull (brow ridges, tapered snout, nostrils, fangs, articulated jaw, 2-segment curved horns, cheek spikes)
 * - True wyvern wing anatomy: humerus + forearm + wrist thumb-claw + 4 splayed finger spars & angled layered membranes (~8.5-block wingspan!)
 * - Digitigrade hind legs (angled thigh -> reverse-angled shin -> ankle -> 3 splayed talons + dewclaw)
 * - 5-segment tapering whip tail with dorsal fins and sculpted forked barb
 * Claude may polish or overwrite this model freely.
 */
public class YoungWyvernTrialModel extends HierarchicalModel<YoungWyvernEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ProjectZero.id("young_wyvern_trial"), "main");

    private final ModelPart root;
    private final ModelPart chest;
    private final ModelPart waist;
    private final ModelPart neck1, neck2, neck3, neck4;
    private final ModelPart head, jaw;
    private final ModelPart leftWingArm, leftWingForearm, leftWingHand;
    private final ModelPart rightWingArm, rightWingForearm, rightWingHand;
    private final ModelPart tail1, tail2, tail3, tail4, tail5;
    private final ModelPart leftThigh, leftShin, leftFoot;
    private final ModelPart rightThigh, rightShin, rightFoot;

    public YoungWyvernTrialModel(ModelPart root) {
        this.root = root;
        this.chest = root.getChild("chest");
        this.waist = this.chest.getChild("waist");

        this.neck1 = this.chest.getChild("neck1");
        this.neck2 = this.neck1.getChild("neck2");
        this.neck3 = this.neck2.getChild("neck3");
        this.neck4 = this.neck3.getChild("neck4");
        this.head = this.neck4.getChild("head");
        this.jaw = this.head.getChild("jaw");

        this.leftWingArm = this.chest.getChild("left_wing_arm");
        this.leftWingForearm = this.leftWingArm.getChild("left_wing_forearm");
        this.leftWingHand = this.leftWingForearm.getChild("left_wing_hand");

        this.rightWingArm = this.chest.getChild("right_wing_arm");
        this.rightWingForearm = this.rightWingArm.getChild("right_wing_forearm");
        this.rightWingHand = this.rightWingForearm.getChild("right_wing_hand");

        this.tail1 = this.waist.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.tail5 = this.tail4.getChild("tail5");

        this.leftThigh = this.waist.getChild("left_thigh");
        this.leftShin = this.leftThigh.getChild("left_shin");
        this.leftFoot = this.leftShin.getChild("left_foot");

        this.rightThigh = this.waist.getChild("right_thigh");
        this.rightShin = this.rightThigh.getChild("right_shin");
        this.rightFoot = this.rightShin.getChild("right_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ---- 1. SCULPTED TORSO: Deep barrel chest + sternum keel + dorsal crest spines ----
        PartDefinition chest = root.addOrReplaceChild("chest",
                CubeListBuilder.create()
                        // Main deep muscular ribcage
                        .texOffs(0, 0).addBox(-7.0F, -6.5F, -11.0F, 14, 13, 18)
                        // Sternum keel (tapered belly plates underneath)
                        .texOffs(0, 32).addBox(-5.0F, 5.0F, -9.5F, 10, 4, 15)
                        // Shoulder muscle bulges
                        .texOffs(64, 0).addBox(-8.5F, -5.0F, -9.5F, 3, 9, 10)
                        .texOffs(64, 0).mirror().addBox(5.5F, -5.0F, -9.5F, 3, 9, 10),
                PartPose.offsetAndRotation(0.0F, 4.0F, -2.0F, -0.18F, 0.0F, 0.0F));

        // Individual swept dorsal spine fins along chest
        for (int i = 0; i < 4; i++) {
            chest.addOrReplaceChild("chest_spine_" + i,
                    CubeListBuilder.create().texOffs(96, 0).addBox(-1.0F, -5.0F, -1.5F, 2, 6, 3),
                    PartPose.offsetAndRotation(0.0F, -6.2F, -8.5F + i * 4.5F, -0.42F, 0.0F, 0.0F));
        }

        // Tucked muscular waist & pelvis (slimmer than ribcage for real predator silhouette!)
        PartDefinition waist = chest.addOrReplaceChild("waist",
                CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-5.2F, -4.5F, 0.0F, 10, 9, 14)
                        .texOffs(50, 52).addBox(-4.0F, 3.8F, 1.0F, 8, 2, 11),
                PartPose.offsetAndRotation(0.0F, 0.5F, 6.0F, 0.14F, 0.0F, 0.0F));

        for (int i = 0; i < 3; i++) {
            waist.addOrReplaceChild("waist_spine_" + i,
                    CubeListBuilder.create().texOffs(96, 0).addBox(-0.8F, -4.2F, -1.2F, 1.6F, 5, 2.5F),
                    PartPose.offsetAndRotation(0.0F, -4.5F, 2.5F + i * 4.0F, -0.45F, 0.0F, 0.0F));
        }

        // ---- 2. 4-SEGMENT S-CURVED ARTICULATED NECK ----
        PartDefinition neck1 = chest.addOrReplaceChild("neck1",
                CubeListBuilder.create()
                        .texOffs(0, 76).addBox(-4.5F, -4.5F, -7.5F, 9, 9, 9)
                        .texOffs(36, 76).addBox(-3.2F, 3.5F, -7.0F, 6, 2, 8),
                PartPose.offsetAndRotation(0.0F, -2.5F, -9.5F, -0.32F, 0.0F, 0.0F));
        neck1.addOrReplaceChild("n1_spine",
                CubeListBuilder.create().texOffs(96, 0).addBox(-0.8F, -4.0F, -1.2F, 1.6F, 4.5F, 2.4F),
                PartPose.offsetAndRotation(0.0F, -4.5F, -3.5F, -0.45F, 0.0F, 0.0F));

        PartDefinition neck2 = neck1.addOrReplaceChild("neck2",
                CubeListBuilder.create()
                        .texOffs(0, 96).addBox(-3.8F, -3.8F, -7.5F, 7.6F, 7.6F, 8.5F)
                        .texOffs(36, 88).addBox(-2.8F, 3.0F, -7.0F, 5.6F, 1.8F, 7.5F),
                PartPose.offsetAndRotation(0.0F, -0.6F, -6.8F, -0.18F, 0.0F, 0.0F));
        neck2.addOrReplaceChild("n2_spine",
                CubeListBuilder.create().texOffs(96, 0).addBox(-0.7F, -3.5F, -1.0F, 1.4F, 4.0F, 2.2F),
                PartPose.offsetAndRotation(0.0F, -3.8F, -3.5F, -0.45F, 0.0F, 0.0F));

        PartDefinition neck3 = neck2.addOrReplaceChild("neck3",
                CubeListBuilder.create()
                        .texOffs(0, 114).addBox(-3.3F, -3.3F, -7.0F, 6.6F, 6.6F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -0.3F, -6.8F, 0.22F, 0.0F, 0.0F));

        PartDefinition neck4 = neck3.addOrReplaceChild("neck4",
                CubeListBuilder.create()
                        .texOffs(32, 114).addBox(-2.9F, -2.9F, -6.0F, 5.8F, 5.8F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.2F, -6.2F, 0.28F, 0.0F, 0.0F));

        // ---- 3. SCULPTED DRACONIC SKULL + CURVED HORNS + FANGS + ARTICULATED JAW ----
        PartDefinition head = neck4.addOrReplaceChild("head",
                CubeListBuilder.create()
                        // Cranium
                        .texOffs(64, 76).addBox(-4.0F, -3.6F, -6.5F, 8, 6, 7.5F)
                        // Sharp angled brow ridges
                        .texOffs(96, 76).addBox(-4.6F, -4.4F, -6.0F, 3, 2, 5.5F)
                        .texOffs(96, 76).mirror().addBox(1.6F, -4.4F, -6.0F, 3, 2, 5.5F)
                        // Mid-snout bridge (tapered!)
                        .texOffs(64, 92).addBox(-3.0F, -2.6F, -12.5F, 6, 4.2F, 6.5F)
                        // Snout tip & flared nostril crest
                        .texOffs(64, 104).addBox(-2.3F, -2.0F, -16.5F, 4.6F, 3.2F, 4.5F)
                        .texOffs(96, 86).addBox(-2.7F, -2.8F, -16.0F, 1.4F, 1.5F, 2.0F)
                        .texOffs(96, 86).mirror().addBox(1.3F, -2.8F, -16.0F, 1.4F, 1.5F, 2.0F)
                        // Upper fangs (ivory teeth!)
                        .texOffs(114, 0).addBox(-2.2F, 1.0F, -15.5F, 0.9F, 1.8F, 0.9F)
                        .texOffs(114, 0).addBox(1.3F, 1.0F, -15.5F, 0.9F, 1.8F, 0.9F)
                        .texOffs(114, 0).addBox(-2.6F, 1.0F, -11.5F, 0.8F, 1.4F, 0.8F)
                        .texOffs(114, 0).addBox(1.8F, 1.0F, -11.5F, 0.8F, 1.4F, 0.8F),
                PartPose.offsetAndRotation(0.0F, -0.6F, -5.2F, 0.16F, 0.0F, 0.0F));

        // 2-segment swept-back curved main horns + cheek spikes
        PartDefinition hornL1 = head.addOrReplaceChild("horn_l1",
                CubeListBuilder.create().texOffs(96, 12).addBox(-1.2F, -1.2F, 0.0F, 2.4F, 2.4F, 8.5F),
                PartPose.offsetAndRotation(3.0F, -3.2F, -1.0F, 0.36F, 0.24F, 0.0F));
        hornL1.addOrReplaceChild("horn_l2",
                CubeListBuilder.create().texOffs(96, 26).addBox(-0.8F, -0.8F, 0.0F, 1.6F, 1.6F, 7.5F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, 0.24F, 0.10F, 0.0F));

        PartDefinition hornR1 = head.addOrReplaceChild("horn_r1",
                CubeListBuilder.create().texOffs(96, 12).mirror().addBox(-1.2F, -1.2F, 0.0F, 2.4F, 2.4F, 8.5F),
                PartPose.offsetAndRotation(-3.0F, -3.2F, -1.0F, 0.36F, -0.24F, 0.0F));
        hornR1.addOrReplaceChild("horn_r2",
                CubeListBuilder.create().texOffs(96, 26).mirror().addBox(-0.8F, -0.8F, 0.0F, 1.6F, 1.6F, 7.5F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, 0.24F, -0.10F, 0.0F));

        // Cheek frill spikes
        head.addOrReplaceChild("cheek_l",
                CubeListBuilder.create().texOffs(96, 38).addBox(-0.6F, -0.8F, 0.0F, 1.2F, 1.6F, 5.5F),
                PartPose.offsetAndRotation(3.8F, 0.2F, -2.5F, -0.15F, 0.42F, 0.0F));
        head.addOrReplaceChild("cheek_r",
                CubeListBuilder.create().texOffs(96, 38).mirror().addBox(-0.6F, -0.8F, 0.0F, 1.2F, 1.6F, 5.5F),
                PartPose.offsetAndRotation(-3.8F, 0.2F, -2.5F, -0.15F, -0.42F, 0.0F));

        // Articulated lower jaw with chin spike & lower teeth
        head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(64, 114).addBox(-2.4F, 0.0F, -11.5F, 4.8F, 2.2F, 11.5F)
                        .texOffs(96, 48).addBox(-1.2F, 1.8F, -10.5F, 2.4F, 1.6F, 3.0F),
                PartPose.offset(0.0F, 1.6F, -4.5F));

        // ---- 4. REAL ANATOMICAL WYVERN WINGS (Humerus -> Forearm -> Wrist Claw -> 4 Splayed Fingers + Layered Membranes) ----
        buildWing(chest, true);
        buildWing(chest, false);

        // ---- 5. DIGITIGRADE HIND LEGS (Angled Thigh -> Reverse Shin -> Ankle -> 3 Splayed Talons + Dewclaw) ----
        buildLeg(waist, true);
        buildLeg(waist, false);

        // ---- 6. 5-SEGMENT TAPERING WHIP TAIL + DORSAL FINS + FORKED BARB ----
        PartDefinition tail1 = waist.addOrReplaceChild("tail1",
                CubeListBuilder.create().texOffs(128, 0).addBox(-4.0F, -3.8F, 0.0F, 8, 7.6F, 13),
                PartPose.offsetAndRotation(0.0F, -0.4F, 12.8F, -0.06F, 0.0F, 0.0F));
        tail1.addOrReplaceChild("t1_fin",
                CubeListBuilder.create().texOffs(96, 0).addBox(-0.7F, -3.5F, 2.0F, 1.4F, 4.0F, 8.0F),
                PartPose.offset(0.0F, -3.8F, 0.0F));

        PartDefinition tail2 = tail1.addOrReplaceChild("tail2",
                CubeListBuilder.create().texOffs(128, 22).addBox(-3.1F, -3.0F, 0.0F, 6.2F, 6.0F, 13),
                PartPose.offsetAndRotation(0.0F, 0.2F, 12.2F, -0.04F, 0.0F, 0.0F));

        PartDefinition tail3 = tail2.addOrReplaceChild("tail3",
                CubeListBuilder.create().texOffs(128, 42).addBox(-2.3F, -2.3F, 0.0F, 4.6F, 4.6F, 13),
                PartPose.offsetAndRotation(0.0F, 0.1F, 12.2F, 0.05F, 0.0F, 0.0F));

        PartDefinition tail4 = tail3.addOrReplaceChild("tail4",
                CubeListBuilder.create().texOffs(128, 60).addBox(-1.6F, -1.6F, 0.0F, 3.2F, 3.2F, 12),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.2F, 0.08F, 0.0F, 0.0F));

        PartDefinition tail5 = tail4.addOrReplaceChild("tail5",
                CubeListBuilder.create().texOffs(128, 76).addBox(-1.1F, -1.1F, 0.0F, 2.2F, 2.2F, 11),
                PartPose.offsetAndRotation(0.0F, 0.0F, 11.2F, 0.08F, 0.0F, 0.0F));

        // Sculpted twin-blade diamond spade barb at tail tip
        tail5.addOrReplaceChild("tail_blade_l",
                CubeListBuilder.create().texOffs(164, 0).addBox(0.0F, -0.6F, 0.0F, 6.5F, 1.2F, 8.0F),
                PartPose.offsetAndRotation(0.4F, 0.0F, 5.5F, 0.0F, -0.45F, 0.0F));
        tail5.addOrReplaceChild("tail_blade_r",
                CubeListBuilder.create().texOffs(164, 0).mirror().addBox(-6.5F, -0.6F, 0.0F, 6.5F, 1.2F, 8.0F),
                PartPose.offsetAndRotation(-0.4F, 0.0F, 5.5F, 0.0F, 0.45F, 0.0F));

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void buildWing(PartDefinition chest, boolean left) {
        String p = left ? "left" : "right";
        float s = left ? 1.0F : -1.0F;

        // 1. Humerus (muscular upper wing arm angled slightly up & back)
        PartDefinition arm = chest.addOrReplaceChild(p + "_wing_arm",
                CubeListBuilder.create()
                        .texOffs(0, 140).mirror(!left).addBox(left ? 0.0F : -18.0F, -2.2F, -2.2F, 18, 4.4F, 4.4F)
                        // Inner shoulder-to-elbow leather membrane
                        .texOffs(0, 152).mirror(!left).addBox(left ? 0.0F : -18.0F, 0.0F, 1.5F, 18, 0.8F, 18.0F),
                PartPose.offsetAndRotation(s * 7.2F, -4.5F, -6.5F, 0.08F, s * -0.18F, s * -0.22F));

        // 2. Forearm (angled forward & out)
        PartDefinition forearm = arm.addOrReplaceChild(p + "_wing_forearm",
                CubeListBuilder.create()
                        .texOffs(0, 174).mirror(!left).addBox(left ? 0.0F : -22.0F, -1.7F, -1.7F, 22, 3.4F, 3.4F)
                        .texOffs(0, 184).mirror(!left).addBox(left ? 0.0F : -22.0F, 0.0F, 1.2F, 22, 0.8F, 22.0F),
                PartPose.offsetAndRotation(s * 17.5F, 0.0F, 0.0F, 0.0F, s * 0.28F, s * 0.16F));

        // 3. Wing wrist / hand joint with wicked thumb-claw + 4 splayed wing fingers!
        PartDefinition hand = forearm.addOrReplaceChild(p + "_wing_hand",
                CubeListBuilder.create()
                        // Thumb claw jutting forward at the wing bend
                        .texOffs(96, 56).mirror(!left).addBox(left ? -1.0F : -2.0F, -1.4F, -6.5F, 2.4F, 2.4F, 6.5F),
                PartPose.offsetAndRotation(s * 21.5F, 0.0F, 0.0F, 0.0F, s * -0.12F, s * 0.18F));

        // Finger 1 (leading edge spar — longest, extends full wingspan!)
        hand.addOrReplaceChild(p + "_finger_1",
                CubeListBuilder.create()
                        .texOffs(76, 140).mirror(!left).addBox(left ? 0.0F : -30.0F, -1.1F, -1.1F, 30, 2.2F, 2.2F)
                        .texOffs(76, 150).mirror(!left).addBox(left ? 0.0F : -28.0F, 0.0F, 0.8F, 28, 0.7F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, s * -0.05F, 0.0F));

        // Finger 2 (mid-outer fan spar + angled membrane)
        hand.addOrReplaceChild(p + "_finger_2",
                CubeListBuilder.create()
                        .texOffs(76, 166).mirror(!left).addBox(left ? 0.0F : -27.0F, -0.9F, -0.9F, 27, 1.8F, 1.8F)
                        .texOffs(76, 174).mirror(!left).addBox(left ? 0.0F : -25.0F, 0.0F, 0.6F, 25, 0.7F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.2F, 0.8F, 0.0F, s * -0.44F, s * 0.06F));

        // Finger 3 (mid-inner fan spar + angled membrane)
        hand.addOrReplaceChild(p + "_finger_3",
                CubeListBuilder.create()
                        .texOffs(76, 192).mirror(!left).addBox(left ? 0.0F : -23.0F, -0.8F, -0.8F, 23, 1.6F, 1.6F)
                        .texOffs(76, 200).mirror(!left).addBox(left ? 0.0F : -21.0F, 0.0F, 0.5F, 21, 0.7F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, 1.4F, 0.0F, s * -0.88F, s * 0.10F));

        // Finger 4 (trailing inner spar connecting back toward flank)
        hand.addOrReplaceChild(p + "_finger_4",
                CubeListBuilder.create()
                        .texOffs(76, 218).mirror(!left).addBox(left ? 0.0F : -18.0F, -0.7F, -0.7F, 18, 1.4F, 1.4F),
                PartPose.offsetAndRotation(0.0F, 0.4F, 1.8F, 0.0F, s * -1.28F, s * 0.12F));
    }

    private static void buildLeg(PartDefinition waist, boolean left) {
        String p = left ? "left" : "right";
        float s = left ? 1.0F : -1.0F;

        // Thick muscular thigh angled forward
        PartDefinition thigh = waist.addOrReplaceChild(p + "_thigh",
                CubeListBuilder.create()
                        .texOffs(164, 24).mirror(!left).addBox(-3.2F, -1.5F, -3.8F, 6.4F, 11.5F, 7.6F),
                PartPose.offsetAndRotation(s * 6.0F, 1.5F, 8.0F, -0.42F, 0.0F, 0.0F));

        // Reverse-angled digitigrade shin/calf
        PartDefinition shin = thigh.addOrReplaceChild(p + "_shin",
                CubeListBuilder.create()
                        .texOffs(164, 46).mirror(!left).addBox(-2.2F, 0.0F, -2.4F, 4.4F, 11.5F, 4.8F),
                PartPose.offsetAndRotation(0.0F, 9.2F, 1.0F, 0.78F, 0.0F, 0.0F));

        // Ankle + 3 splayed clawed talons + rear dewclaw
        PartDefinition foot = shin.addOrReplaceChild(p + "_foot",
                CubeListBuilder.create()
                        .texOffs(164, 66).mirror(!left).addBox(-2.4F, -0.5F, -3.5F, 4.8F, 2.5F, 5.5F),
                PartPose.offsetAndRotation(0.0F, 10.8F, 0.0F, -0.32F, 0.0F, 0.0F));

        foot.addOrReplaceChild(p + "_toe_mid",
                CubeListBuilder.create()
                        .texOffs(164, 76).addBox(-0.9F, -0.4F, -6.0F, 1.8F, 1.8F, 5.0F)
                        .texOffs(114, 0).addBox(-0.6F, 0.2F, -8.5F, 1.2F, 1.4F, 2.8F),
                PartPose.offset(0.0F, 0.5F, -2.0F));

        foot.addOrReplaceChild(p + "_toe_in",
                CubeListBuilder.create()
                        .texOffs(164, 76).addBox(-0.8F, -0.4F, -5.2F, 1.6F, 1.6F, 4.5F)
                        .texOffs(114, 0).addBox(-0.5F, 0.2F, -7.4F, 1.0F, 1.3F, 2.4F),
                PartPose.offsetAndRotation(-s * 1.4F, 0.5F, -1.8F, 0.0F, s * 0.42F, 0.0F));

        foot.addOrReplaceChild(p + "_toe_out",
                CubeListBuilder.create()
                        .texOffs(164, 76).addBox(-0.8F, -0.4F, -5.2F, 1.6F, 1.6F, 4.5F)
                        .texOffs(114, 0).addBox(-0.5F, 0.2F, -7.4F, 1.0F, 1.3F, 2.4F),
                PartPose.offsetAndRotation(s * 1.4F, 0.5F, -1.8F, 0.0F, s * -0.42F, 0.0F));

        foot.addOrReplaceChild(p + "_dewclaw",
                CubeListBuilder.create()
                        .texOffs(114, 0).addBox(-0.7F, 0.0F, 0.0F, 1.4F, 1.5F, 3.8F),
                PartPose.offsetAndRotation(0.0F, 0.4F, 1.6F, -0.18F, 0.0F, 0.0F));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(YoungWyvernEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        // Organic breathing & head tracking distributed across the S-curved neck!
        float breath = Mth.sin(ageInTicks * 0.08F) * 0.035F;
        this.chest.xRot += breath;
        float yawRad = netHeadYaw * Mth.DEG_TO_RAD;
        float pitchRad = headPitch * Mth.DEG_TO_RAD;
        this.neck1.yRot = yawRad * 0.15F;
        this.neck2.yRot = yawRad * 0.20F;
        this.neck3.yRot = yawRad * 0.25F;
        this.neck4.yRot = yawRad * 0.20F;
        this.head.yRot = yawRad * 0.20F;
        this.head.xRot += pitchRad * 0.55F;

        // Powerful articulated multi-joint wing flap (sweeping wave from shoulder -> elbow -> wingtips!)
        boolean airborne = !entity.onGround();
        float flapSpeed = airborne ? 0.30F : 0.11F;
        float flapAmp = airborne ? 0.68F : 0.18F;
        float w1 = Mth.sin(ageInTicks * flapSpeed) * flapAmp;
        float w2 = Mth.sin(ageInTicks * flapSpeed - 0.65F) * (flapAmp * 0.72F);
        float w3 = Mth.sin(ageInTicks * flapSpeed - 1.25F) * (flapAmp * 0.55F);

        this.leftWingArm.zRot += w1;
        this.leftWingForearm.zRot += w2;
        this.leftWingHand.zRot += w3;

        this.rightWingArm.zRot -= w1;
        this.rightWingForearm.zRot -= w2;
        this.rightWingHand.zRot -= w3;

        // 5-segment serpentine tail wave
        this.tail1.yRot = Mth.sin(ageInTicks * 0.11F) * 0.14F;
        this.tail2.yRot = Mth.sin(ageInTicks * 0.11F - 0.6F) * 0.18F;
        this.tail3.yRot = Mth.sin(ageInTicks * 0.11F - 1.2F) * 0.22F;
        this.tail4.yRot = Mth.sin(ageInTicks * 0.11F - 1.8F) * 0.26F;
        this.tail5.yRot = Mth.sin(ageInTicks * 0.11F - 2.4F) * 0.30F;

        // Heavy digitigrade stride
        float stride = Mth.cos(limbSwing * 0.6F) * 0.70F * limbSwingAmount;
        this.leftThigh.xRot += stride;
        this.leftShin.xRot -= stride * 0.45F;
        this.rightThigh.xRot -= stride;
        this.rightShin.xRot += stride * 0.45F;

        // Idle jaw breath
        this.jaw.xRot = 0.06F + Mth.sin(ageInTicks * 0.10F) * 0.04F;

        // Attack animations
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            if ("wyvern_fireball".equals(id)) {
                this.neck1.xRot -= 0.28F;
                this.neck2.xRot -= 0.22F;
                this.jaw.xRot = 0.72F;
            } else if ("tail_whip".equals(id)) {
                this.tail1.yRot = -0.65F;
                this.tail2.yRot = -0.55F;
                this.tail3.yRot = -0.45F;
            } else if ("wing_rake".equals(id)) {
                this.leftWingArm.zRot -= 0.55F;
                this.rightWingArm.zRot += 0.55F;
                this.chest.xRot -= 0.25F;
            }
        } else if (phase == EnemyAttackPhase.STRIKE) {
            if ("wyvern_fireball".equals(id)) {
                this.neck3.xRot += 0.35F;
                this.jaw.xRot = 0.55F;
            } else if ("tail_whip".equals(id)) {
                this.tail1.yRot = 0.75F;
                this.tail2.yRot = 0.65F;
                this.tail3.yRot = 0.55F;
            } else if ("wing_rake".equals(id)) {
                this.leftWingArm.zRot += 0.75F;
                this.rightWingArm.zRot -= 0.75F;
                this.chest.xRot += 0.30F;
            }
        }
    }
}
