package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.varghast.VarghastEntity;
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
 * Varghast, the Unchained Wolf (built in {@code tools/mobs/varghast.py}). A wolf's trot (diagonal pairs)
 * that becomes a bounding gallop when it charges, idle breathing with ear flicks and a heavy tail, keyed
 * poses for every attack in {@code enemy_attacks/varghast/}, the chain strain (phase 2) and the sky howl
 * (phase 3) between phases, the stagger (chest and jaw on the ground: the punish window), a flinch and a
 * collapse. Every pose is a target the drawn pose eases toward per entity, so nothing snaps (game-feel §8).
 */
public class VarghastModel extends HierarchicalModel<VarghastEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("varghast"), "main");

    private final ModelPart root, body, neck, head, jaw, lEar, rEar;
    private final ModelPart lArm, lFore, lPaw, rArm, rFore, rPaw, lLeg, lShank, lFoot, rLeg, rShank, rFoot, lHindPaw, rHindPaw;
    private final ModelPart lStub, rStub, tail1, tail2, tail3;
    private final ModelPart[] spines;

    public VarghastModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        lEar = head.getChild("left_ear");
        rEar = head.getChild("right_ear");
        lArm = body.getChild("left_arm");
        lFore = lArm.getChild("left_forearm");
        lPaw = lFore.getChild("left_paw");
        lStub = lFore.getChild("left_chain_stub");
        rArm = body.getChild("right_arm");
        rFore = rArm.getChild("right_forearm");
        rPaw = rFore.getChild("right_paw");
        rStub = rFore.getChild("right_chain_stub");
        lLeg = body.getChild("left_leg");
        lShank = lLeg.getChild("left_shank");
        lFoot = lShank.getChild("left_foot");
        rLeg = body.getChild("right_leg");
        rShank = rLeg.getChild("right_shank");
        rFoot = rShank.getChild("right_foot");
        lHindPaw = lFoot.getChild("left_hindpaw");
        rHindPaw = rFoot.getChild("right_hindpaw");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        spines = new ModelPart[]{body.getChild("spine0"), body.getChild("spine1"), body.getChild("spine2"),
                body.getChild("spine3"), body.getChild("spine4")};
    }

    /** Parts the renderer walks to find where the three long chains leave the body (collar, left and right cuff). */
    public ModelPart[] collarPath() { return new ModelPart[]{root, body, neck}; }
    public ModelPart[] leftCuffPath() { return new ModelPart[]{root, body, lArm, lFore}; }
    public ModelPart[] rightCuffPath() { return new ModelPart[]{root, body, rArm, rFore}; }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/varghast.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-6.6F, -6F, -15F, 13.2F, 12F, 14F)
                        .texOffs(210, 27).mirror(false).addBox(-5.2F, 5.6F, -14.5F, 10.4F, 2.4F, 11F)
                        .texOffs(17, 72).mirror(false).addBox(-3.4F, 7.6F, -13.5F, 6.8F, 1F, 8F)
                        .texOffs(104, 0).mirror(false).addBox(-5.6F, -5F, -1.5F, 11.2F, 9.4F, 9F)
                        .texOffs(99, 45).mirror(false).addBox(-4.4F, 4F, -3F, 8.8F, 1.4F, 10F)
                        .texOffs(57, 0).mirror(false).addBox(-6.2F, -5.2F, 7F, 12.4F, 10.2F, 9.5F)
                        .texOffs(48, 72).mirror(false).addBox(-5F, -5.8F, 8F, 10F, 1.4F, 7F)
                        .texOffs(230, 45).mirror(false).addBox(-4.8F, -4.2F, 16F, 9.6F, 7.6F, 2.2F)
                        .texOffs(0, 45).mirror(false).addBox(-5.4F, -8.2F, -14F, 10.8F, 3F, 11F)
                        .texOffs(0, 60).mirror(false).addBox(-3.6F, -6.8F, -4F, 7.2F, 2.2F, 8F)
                        .texOffs(83, 72).mirror(false).addBox(-6.75F, -2.6F, -11.5F, 0.3F, 1F, 8F)
                        .texOffs(45, 93).mirror().addBox(6.45F, -1F, -10F, 0.3F, 1F, 7F)
                        .texOffs(75, 103).mirror(false).addBox(-6.35F, -2F, 9F, 0.3F, 1F, 6F)
                        .texOffs(224, 112).mirror().addBox(6.05F, 0F, 9.5F, 0.3F, 1F, 5F)
                        .texOffs(90, 103).mirror().addBox(6.5F, -4F, -6F, 0.3F, 5.5F, 0.8F)
                        .texOffs(95, 103).mirror().addBox(6.5F, -3.2F, -4.4F, 0.3F, 5.5F, 0.8F)
                        .texOffs(237, 112).mirror().addBox(6.5F, -2.4F, -2.8F, 0.3F, 4.5F, 0.8F),
                PartPose.offsetAndRotation(0F, 1F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("left_blade", CubeListBuilder.create()
                        .texOffs(29, 27).mirror(false).addBox(-1.6F, -2.6F, -3.4F, 3.2F, 9F, 7F),
                PartPose.offsetAndRotation(5.6F, -4.5F, -11F, 0.25F, 0F, -0.12F));
        p_body.addOrReplaceChild("left_hip", CubeListBuilder.create()
                        .texOffs(52, 27).mirror(false).addBox(-1.7F, -2.4F, -3.6F, 3.4F, 7.5F, 7.2F),
                PartPose.offsetAndRotation(5.2F, -2.5F, 12F, -0.35F, 0F, -0.08F));
        p_body.addOrReplaceChild("left_flank_fur0", CubeListBuilder.create()
                        .texOffs(102, 72).mirror(false).addBox(-0.7F, -0.6F, -1.6F, 1.4F, 5F, 3.2F),
                PartPose.offsetAndRotation(5.4F, 3.2F, -5F, 0.55F, 0F, -0.3F));
        p_body.addOrReplaceChild("left_flank_fur1", CubeListBuilder.create()
                        .texOffs(115, 72).mirror(false).addBox(-0.7F, -0.6F, -1.6F, 1.4F, 4.2F, 3.2F),
                PartPose.offsetAndRotation(5.4F, 3.8F, 0.5F, 0.55F, 0F, -0.22F));
        p_body.addOrReplaceChild("left_flank_fur2", CubeListBuilder.create()
                        .texOffs(128, 72).mirror(false).addBox(-0.7F, -0.6F, -1.6F, 1.4F, 4.6F, 3.2F),
                PartPose.offsetAndRotation(5.4F, 2.4F, 7.5F, 0.55F, 0F, -0.26F));
        p_body.addOrReplaceChild("right_blade", CubeListBuilder.create()
                        .texOffs(77, 27).mirror().addBox(-1.6F, -2.6F, -3.4F, 3.2F, 9F, 7F),
                PartPose.offsetAndRotation(-5.6F, -4.5F, -11F, 0.25F, 0F, 0.12F));
        p_body.addOrReplaceChild("right_hip", CubeListBuilder.create()
                        .texOffs(100, 27).mirror().addBox(-1.7F, -2.4F, -3.6F, 3.4F, 7.5F, 7.2F),
                PartPose.offsetAndRotation(-5.2F, -2.5F, 12F, -0.35F, 0F, 0.08F));
        p_body.addOrReplaceChild("right_flank_fur0", CubeListBuilder.create()
                        .texOffs(141, 72).mirror().addBox(-0.7F, -0.6F, -1.6F, 1.4F, 5F, 3.2F),
                PartPose.offsetAndRotation(-5.4F, 3.2F, -5F, 0.55F, 0F, 0.3F));
        p_body.addOrReplaceChild("right_flank_fur1", CubeListBuilder.create()
                        .texOffs(154, 72).mirror().addBox(-0.7F, -0.6F, -1.6F, 1.4F, 4.2F, 3.2F),
                PartPose.offsetAndRotation(-5.4F, 3.8F, 0.5F, 0.55F, 0F, 0.22F));
        p_body.addOrReplaceChild("right_flank_fur2", CubeListBuilder.create()
                        .texOffs(167, 72).mirror().addBox(-0.7F, -0.6F, -1.6F, 1.4F, 4.6F, 3.2F),
                PartPose.offsetAndRotation(-5.4F, 2.4F, 7.5F, 0.55F, 0F, 0.26F));
        p_body.addOrReplaceChild("chest_fur0", CubeListBuilder.create()
                        .texOffs(62, 93).mirror(false).addBox(-1.7F, -1F, -1F, 3.4F, 5.5F, 2F)
                        .texOffs(11, 127).mirror(false).addBox(-0.9F, 4.3F, -0.7F, 1.8F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(0F, 3.5F, -15F, 0.35F, 0F, 0F));
        p_body.addOrReplaceChild("chest_fur1", CubeListBuilder.create()
                        .texOffs(100, 103).mirror(false).addBox(-1.7F, -1F, -1F, 3.4F, 4.2F, 2F)
                        .texOffs(20, 127).mirror(false).addBox(-0.9F, 3F, -0.7F, 1.8F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(-3.2F, 2.6F, -14.6F, 0.28F, 0F, 0.16F));
        p_body.addOrReplaceChild("chest_fur2", CubeListBuilder.create()
                        .texOffs(113, 103).mirror(false).addBox(-1.7F, -1F, -1F, 3.4F, 4.2F, 2F)
                        .texOffs(29, 127).mirror(false).addBox(-0.9F, 3F, -0.7F, 1.8F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(3.2F, 2.6F, -14.6F, 0.28F, 0F, -0.16F));
        p_body.addOrReplaceChild("chest_fur3", CubeListBuilder.create()
                        .texOffs(126, 103).mirror(false).addBox(-1.7F, -1F, -1F, 3.4F, 4.4F, 2F)
                        .texOffs(38, 127).mirror(false).addBox(-0.9F, 3.2F, -0.7F, 1.8F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(0F, 0.5F, -15.8F, 0.2F, 0F, 0F));
        p_body.addOrReplaceChild("mane0_0", CubeListBuilder.create()
                        .texOffs(139, 103).mirror(false).addBox(-1.6F, -5F, -0.8F, 3.2F, 5F, 1.6F)
                        .texOffs(117, 134).mirror(false).addBox(-0.9F, -7F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-4.4F, -6.168F, -14.5F, -0.95F, 0F, -0.62F));
        p_body.addOrReplaceChild("mane0_1", CubeListBuilder.create()
                        .texOffs(152, 103).mirror(false).addBox(-1.6F, -5F, -0.8F, 3.2F, 5F, 1.6F)
                        .texOffs(124, 134).mirror(false).addBox(-0.9F, -7F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-1.7F, -6.924F, -14.5F, -0.95F, 0F, -0.22F));
        p_body.addOrReplaceChild("mane0_2", CubeListBuilder.create()
                        .texOffs(165, 103).mirror(false).addBox(-1.6F, -5F, -0.8F, 3.2F, 5F, 1.6F)
                        .texOffs(131, 134).mirror(false).addBox(-0.9F, -7F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(1.7F, -6.924F, -14.5F, -0.95F, 0F, 0.22F));
        p_body.addOrReplaceChild("mane0_3", CubeListBuilder.create()
                        .texOffs(178, 103).mirror(false).addBox(-1.6F, -5F, -0.8F, 3.2F, 5F, 1.6F)
                        .texOffs(138, 134).mirror(false).addBox(-0.9F, -7F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(4.4F, -6.168F, -14.5F, -0.95F, 0F, 0.62F));
        p_body.addOrReplaceChild("mane1_0", CubeListBuilder.create()
                        .texOffs(191, 103).mirror(false).addBox(-1.6F, -4.2F, -0.8F, 3.2F, 4.2F, 1.6F)
                        .texOffs(145, 134).mirror(false).addBox(-0.9F, -6.2F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-4.4F, -6.168F, -9.5F, -1.05F, 0F, -0.62F));
        p_body.addOrReplaceChild("mane1_1", CubeListBuilder.create()
                        .texOffs(204, 103).mirror(false).addBox(-1.6F, -4.2F, -0.8F, 3.2F, 4.2F, 1.6F)
                        .texOffs(152, 134).mirror(false).addBox(-0.9F, -6.2F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-1.7F, -6.924F, -9.5F, -1.05F, 0F, -0.22F));
        p_body.addOrReplaceChild("mane1_2", CubeListBuilder.create()
                        .texOffs(217, 103).mirror(false).addBox(-1.6F, -4.2F, -0.8F, 3.2F, 4.2F, 1.6F)
                        .texOffs(159, 134).mirror(false).addBox(-0.9F, -6.2F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(1.7F, -6.924F, -9.5F, -1.05F, 0F, 0.22F));
        p_body.addOrReplaceChild("mane1_3", CubeListBuilder.create()
                        .texOffs(230, 103).mirror(false).addBox(-1.6F, -4.2F, -0.8F, 3.2F, 4.2F, 1.6F)
                        .texOffs(166, 134).mirror(false).addBox(-0.9F, -6.2F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(4.4F, -6.168F, -9.5F, -1.05F, 0F, 0.62F));
        p_body.addOrReplaceChild("mane2_0", CubeListBuilder.create()
                        .texOffs(47, 127).mirror(false).addBox(-1.6F, -3F, -0.8F, 3.2F, 3F, 1.6F)
                        .texOffs(173, 134).mirror(false).addBox(-0.9F, -5F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-4.4F, -6.168F, -4.5F, -1.15F, 0F, -0.62F));
        p_body.addOrReplaceChild("mane2_1", CubeListBuilder.create()
                        .texOffs(60, 127).mirror(false).addBox(-1.6F, -3F, -0.8F, 3.2F, 3F, 1.6F)
                        .texOffs(180, 134).mirror(false).addBox(-0.9F, -5F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-1.7F, -6.924F, -4.5F, -1.15F, 0F, -0.22F));
        p_body.addOrReplaceChild("mane2_2", CubeListBuilder.create()
                        .texOffs(73, 127).mirror(false).addBox(-1.6F, -3F, -0.8F, 3.2F, 3F, 1.6F)
                        .texOffs(187, 134).mirror(false).addBox(-0.9F, -5F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(1.7F, -6.924F, -4.5F, -1.15F, 0F, 0.22F));
        p_body.addOrReplaceChild("mane2_3", CubeListBuilder.create()
                        .texOffs(86, 127).mirror(false).addBox(-1.6F, -3F, -0.8F, 3.2F, 3F, 1.6F)
                        .texOffs(194, 134).mirror(false).addBox(-0.9F, -5F, -0.5F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(4.4F, -6.168F, -4.5F, -1.15F, 0F, 0.62F));
        p_body.addOrReplaceChild("spine0", CubeListBuilder.create()
                        .texOffs(109, 60).mirror(false).addBox(-1F, -7.5F, -1F, 2F, 7.5F, 2F)
                        .texOffs(201, 134).mirror(false).addBox(-0.6F, -9.1F, -0.6F, 1.2F, 1.8F, 1.2F),
                PartPose.offsetAndRotation(0F, -8F, -14F, -0.35F, 0F, 0F));
        p_body.addOrReplaceChild("spine1", CubeListBuilder.create()
                        .texOffs(33, 60).mirror(false).addBox(-1F, -9F, -1F, 2F, 9F, 2F)
                        .texOffs(210, 134).mirror(false).addBox(-0.6F, -10.6F, -0.6F, 1.2F, 1.8F, 1.2F),
                PartPose.offsetAndRotation(0F, -8F, -10F, -0.5F, 0F, 0F));
        p_body.addOrReplaceChild("spine2", CubeListBuilder.create()
                        .texOffs(180, 72).mirror(false).addBox(-1F, -6.5F, -1F, 2F, 6.5F, 2F)
                        .texOffs(219, 134).mirror(false).addBox(-0.6F, -8.1F, -0.6F, 1.2F, 1.8F, 1.2F),
                PartPose.offsetAndRotation(0F, -8F, -6F, -0.6F, 0F, 0F));
        p_body.addOrReplaceChild("spine3", CubeListBuilder.create()
                        .texOffs(243, 103).mirror(false).addBox(-0.8F, -5F, -0.8F, 1.6F, 5F, 1.6F)
                        .texOffs(21, 145).mirror(false).addBox(-0.48F, -6.6F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(0F, -5.6F, 0F, -0.7F, 0F, 0F));
        p_body.addOrReplaceChild("spine4", CubeListBuilder.create()
                        .texOffs(242, 112).mirror(false).addBox(-0.8F, -4F, -0.8F, 1.6F, 4F, 1.6F)
                        .texOffs(26, 145).mirror(false).addBox(-0.48F, -5.6F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(0F, -5.6F, 6F, -0.8F, 0F, 0F));
        p_body.addOrReplaceChild("left_flank_thorn0", CubeListBuilder.create()
                        .texOffs(0, 112).mirror(false).addBox(-0.8F, -4.5F, -0.8F, 1.6F, 4.5F, 1.6F)
                        .texOffs(31, 145).mirror(false).addBox(-0.48F, -6.1F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(6.6F, -3F, -7F, 0F, 0F, 1.15F));
        p_body.addOrReplaceChild("left_flank_thorn1", CubeListBuilder.create()
                        .texOffs(0, 120).mirror(false).addBox(-0.7F, -3.5F, -0.7F, 1.4F, 3.5F, 1.4F)
                        .texOffs(36, 145).mirror(false).addBox(-0.42F, -5.1F, -0.42F, 0.84F, 1.8F, 0.84F),
                PartPose.offsetAndRotation(6.2F, -2F, 11F, -0.3F, 0F, 1.25F));
        p_body.addOrReplaceChild("right_flank_thorn0", CubeListBuilder.create()
                        .texOffs(9, 112).mirror(false).addBox(-0.8F, -4.5F, -0.8F, 1.6F, 4.5F, 1.6F)
                        .texOffs(41, 145).mirror(false).addBox(-0.48F, -6.1F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(-6.6F, -3F, -7F, 0F, 0F, -1.15F));
        p_body.addOrReplaceChild("right_flank_thorn1", CubeListBuilder.create()
                        .texOffs(9, 120).mirror(false).addBox(-0.7F, -3.5F, -0.7F, 1.4F, 3.5F, 1.4F)
                        .texOffs(46, 145).mirror(false).addBox(-0.42F, -5.1F, -0.42F, 0.84F, 1.8F, 0.84F),
                PartPose.offsetAndRotation(-6.2F, -2F, 11F, -0.3F, 0F, -1.25F));
        PartDefinition p_neck = p_body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(147, 0).mirror(false).addBox(-4.4F, -4.6F, -8F, 8.8F, 9.2F, 9F)
                        .texOffs(118, 60).mirror(false).addBox(-3.4F, -5.8F, -7F, 6.8F, 2F, 8F)
                        .texOffs(179, 27).mirror(false).addBox(-5.6F, -5.4F, -3.6F, 11.2F, 11.2F, 2.4F)
                        .texOffs(99, 127).mirror(false).addBox(-5.9F, -1.2F, -3.9F, 0.8F, 2F, 3F)
                        .texOffs(108, 127).mirror().addBox(5.1F, -1.2F, -3.9F, 0.8F, 2F, 3F)
                        .texOffs(18, 120).mirror(false).addBox(-1.5F, 5.6F, -3.8F, 3F, 2.4F, 2.8F),
                PartPose.offsetAndRotation(0F, -2.5F, -15F, -0.35F, 0F, 0F));
        p_neck.addOrReplaceChild("ruff0", CubeListBuilder.create()
                        .texOffs(18, 112).mirror(false).addBox(-1.7F, -3.6F, -0.7F, 3.4F, 4.4F, 1.5F)
                        .texOffs(228, 134).mirror(false).addBox(-0.9F, -5.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-3.344F, 3.303F, -6.2F, -0.75F, 0F, -2.35F));
        p_neck.addOrReplaceChild("ruff1", CubeListBuilder.create()
                        .texOffs(31, 120).mirror(false).addBox(-1.7F, -2.6F, -0.7F, 3.4F, 3.4F, 1.5F)
                        .texOffs(235, 134).mirror(false).addBox(-0.9F, -4.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-4.477F, 1.43F, -6.2F, -0.75F, 0F, -1.88F));
        p_neck.addOrReplaceChild("ruff2", CubeListBuilder.create()
                        .texOffs(31, 112).mirror(false).addBox(-1.7F, -3.6F, -0.7F, 3.4F, 4.4F, 1.5F)
                        .texOffs(242, 134).mirror(false).addBox(-0.9F, -5.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-4.639F, -0.752F, -6.2F, -0.75F, 0F, -1.41F));
        p_neck.addOrReplaceChild("ruff3", CubeListBuilder.create()
                        .texOffs(44, 120).mirror(false).addBox(-1.7F, -2.6F, -0.7F, 3.4F, 3.4F, 1.5F)
                        .texOffs(249, 134).mirror(false).addBox(-0.9F, -4.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-3.796F, -2.772F, -6.2F, -0.75F, 0F, -0.94F));
        p_neck.addOrReplaceChild("ruff4", CubeListBuilder.create()
                        .texOffs(44, 112).mirror(false).addBox(-1.7F, -3.6F, -0.7F, 3.4F, 4.4F, 1.5F)
                        .texOffs(0, 140).mirror(false).addBox(-0.9F, -5.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(-2.129F, -4.19F, -6.2F, -0.75F, 0F, -0.47F));
        p_neck.addOrReplaceChild("ruff5", CubeListBuilder.create()
                        .texOffs(57, 120).mirror(false).addBox(-1.7F, -2.6F, -0.7F, 3.4F, 3.4F, 1.5F)
                        .texOffs(7, 140).mirror(false).addBox(-0.9F, -4.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(0F, -4.7F, -6.2F, -0.75F, 0F, 0F));
        p_neck.addOrReplaceChild("ruff6", CubeListBuilder.create()
                        .texOffs(57, 112).mirror(false).addBox(-1.7F, -3.6F, -0.7F, 3.4F, 4.4F, 1.5F)
                        .texOffs(14, 140).mirror(false).addBox(-0.9F, -5.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(2.129F, -4.19F, -6.2F, -0.75F, 0F, 0.47F));
        p_neck.addOrReplaceChild("ruff7", CubeListBuilder.create()
                        .texOffs(70, 120).mirror(false).addBox(-1.7F, -2.6F, -0.7F, 3.4F, 3.4F, 1.5F)
                        .texOffs(21, 140).mirror(false).addBox(-0.9F, -4.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(3.796F, -2.772F, -6.2F, -0.75F, 0F, 0.94F));
        p_neck.addOrReplaceChild("ruff8", CubeListBuilder.create()
                        .texOffs(70, 112).mirror(false).addBox(-1.7F, -3.6F, -0.7F, 3.4F, 4.4F, 1.5F)
                        .texOffs(28, 140).mirror(false).addBox(-0.9F, -5.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(4.639F, -0.752F, -6.2F, -0.75F, 0F, 1.41F));
        p_neck.addOrReplaceChild("ruff9", CubeListBuilder.create()
                        .texOffs(83, 120).mirror(false).addBox(-1.7F, -2.6F, -0.7F, 3.4F, 3.4F, 1.5F)
                        .texOffs(35, 140).mirror(false).addBox(-0.9F, -4.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(4.477F, 1.43F, -6.2F, -0.75F, 0F, 1.88F));
        p_neck.addOrReplaceChild("ruff10", CubeListBuilder.create()
                        .texOffs(83, 112).mirror(false).addBox(-1.7F, -3.6F, -0.7F, 3.4F, 4.4F, 1.5F)
                        .texOffs(42, 140).mirror(false).addBox(-0.9F, -5.6F, -0.45F, 1.8F, 2.4F, 1F),
                PartPose.offsetAndRotation(3.344F, 3.303F, -6.2F, -0.75F, 0F, 2.35F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(184, 0).mirror(false).addBox(-4.4F, -5.2F, -7F, 8.8F, 8.6F, 7.4F)
                        .texOffs(75, 93).mirror(false).addBox(-3.2F, -6F, -5.6F, 6.4F, 1.2F, 5.2F)
                        .texOffs(189, 72).mirror(false).addBox(-4F, 2.8F, -6.6F, 8F, 1.4F, 6.4F)
                        .texOffs(220, 72).mirror(false).addBox(-3.2F, -1.7F, -10F, 6.4F, 4.8F, 3.6F)
                        .texOffs(0, 83).mirror(false).addBox(-2.7F, -1.2F, -13.4F, 5.4F, 4.2F, 3.8F)
                        .texOffs(102, 93).mirror(false).addBox(-2.2F, -0.9F, -16.2F, 4.4F, 3.6F, 3.2F)
                        .texOffs(49, 140).mirror(false).addBox(-1.5F, -1.7F, -17.3F, 3F, 2F, 1.8F)
                        .texOffs(193, 145).mirror(false).addBox(-1.2F, -0.9F, -17.45F, 0.8F, 0.7F, 0.4F)
                        .texOffs(198, 145).mirror().addBox(0.4F, -0.9F, -17.45F, 0.8F, 0.7F, 0.4F)
                        .texOffs(60, 140).mirror(false).addBox(-0.3F, 0.3F, -16.5F, 0.6F, 2.2F, 0.5F)
                        .texOffs(138, 45).mirror().addBox(1.9F, 1.9F, -16F, 0.6F, 1.3F, 9.2F)
                        .texOffs(65, 140).mirror().addBox(1.35F, 2.4F, -15.8F, 0.95F, 2.5F, 0.95F)
                        .texOffs(203, 145).mirror().addBox(0.35F, 2.5F, -16.1F, 0.6F, 0.9F, 0.6F)
                        .texOffs(51, 145).mirror().addBox(1.75F, 2.6F, -13.8F, 0.55F, 1.2F, 0.9F)
                        .texOffs(56, 145).mirror().addBox(1.87F, 2.6F, -12.3F, 0.55F, 1.08F, 0.9F)
                        .texOffs(61, 145).mirror().addBox(1.99F, 2.6F, -10.8F, 0.55F, 1.2F, 0.9F)
                        .texOffs(66, 145).mirror().addBox(2.11F, 2.6F, -9.3F, 0.55F, 1.08F, 0.9F)
                        .texOffs(161, 45).mirror(false).addBox(-2.5F, 1.9F, -16F, 0.6F, 1.3F, 9.2F)
                        .texOffs(70, 140).mirror(false).addBox(-2.3F, 2.4F, -15.8F, 0.95F, 2.5F, 0.95F)
                        .texOffs(208, 145).mirror(false).addBox(-0.95F, 2.5F, -16.1F, 0.6F, 0.9F, 0.6F)
                        .texOffs(71, 145).mirror(false).addBox(-2.3F, 2.6F, -13.8F, 0.55F, 1.2F, 0.9F)
                        .texOffs(76, 145).mirror(false).addBox(-2.42F, 2.6F, -12.3F, 0.55F, 1.08F, 0.9F)
                        .texOffs(81, 145).mirror(false).addBox(-2.54F, 2.6F, -10.8F, 0.55F, 1.2F, 0.9F)
                        .texOffs(86, 145).mirror(false).addBox(-2.66F, 2.6F, -9.3F, 0.55F, 1.08F, 0.9F),
                PartPose.offsetAndRotation(0F, -0.5F, -7F, 0.35F, 0F, 0F));
        p_head.addOrReplaceChild("forehead", CubeListBuilder.create()
                        .texOffs(21, 83).mirror(false).addBox(-2.6F, 0F, -5.4F, 5.2F, 2.4F, 5.6F)
                        .texOffs(96, 120).mirror(false).addBox(-0.4F, -0.25F, -5F, 0.8F, 0.4F, 5F),
                PartPose.offsetAndRotation(0F, -5.6F, -4.6F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("bridge", CubeListBuilder.create()
                        .texOffs(42, 60).mirror(false).addBox(-1.4F, -0.3F, -8F, 2.8F, 1.6F, 8.4F),
                PartPose.offsetAndRotation(0F, -2.3F, -8.4F, 0.13F, 0F, 0F));
        p_head.addOrReplaceChild("snarl0", CubeListBuilder.create()
                        .texOffs(91, 145).mirror(false).addBox(-2.5F, -0.7F, -0.4F, 5F, 1.2F, 0.9F),
                PartPose.offsetAndRotation(0F, -1.7F, -9.3F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("snarl1", CubeListBuilder.create()
                        .texOffs(104, 145).mirror(false).addBox(-2.2F, -0.7F, -0.4F, 4.4F, 1.2F, 0.9F),
                PartPose.offsetAndRotation(0F, -1.42F, -10.7F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("snarl2", CubeListBuilder.create()
                        .texOffs(117, 145).mirror(false).addBox(-1.9F, -0.7F, -0.4F, 3.8F, 1.2F, 0.9F),
                PartPose.offsetAndRotation(0F, -1.14F, -12F, 0.5F, 0F, 0F));
        PartDefinition p_left_eye = p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                        .texOffs(117, 127).mirror().addBox(-2.05F, -1.3F, -0.55F, 4.1F, 3.2F, 1F)
                        .texOffs(128, 145).mirror().addBox(-1.55F, -0.45F, -0.9F, 3.1F, 1.45F, 0.5F)
                        .texOffs(96, 112).mirror().addBox(1F, -2.9F, -0.95F, 0.6F, 5.6F, 0.5F),
                PartPose.offsetAndRotation(3F, -2.55F, -7.3F, 0F, -0.28F, -0.28F));
        p_left_eye.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(139, 145).mirror(false).addBox(-1.69F, 0F, -0.39F, 3.38F, 1.73F, 0.78F),
                PartPose.offsetAndRotation(0F, -0.59F, -0.65F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_brow", CubeListBuilder.create()
                        .texOffs(130, 127).mirror().addBox(-2.2F, -0.9F, -1F, 4.4F, 1.5F, 2.6F)
                        .texOffs(75, 140).mirror().addBox(-1.6F, -1.6F, -0.2F, 3.4F, 1F, 2.4F),
                PartPose.offsetAndRotation(2.8F, -4.6F, -7.5F, 0.12F, -0.32F, -0.36F));
        p_head.addOrReplaceChild("left_cheek0", CubeListBuilder.create()
                        .texOffs(101, 112).mirror().addBox(-0.8F, -1.4F, -0.6F, 1.6F, 2.8F, 3.4F)
                        .texOffs(147, 127).mirror().addBox(-0.5F, -0.8F, 2.6F, 1F, 1.6F, 2.4F),
                PartPose.offsetAndRotation(4F, -2.4F, -5F, 0.225F, 0.42F, 0F));
        p_head.addOrReplaceChild("left_cheek1", CubeListBuilder.create()
                        .texOffs(121, 93).mirror().addBox(-0.8F, -1.4F, -0.6F, 1.6F, 2.8F, 4.2F)
                        .texOffs(156, 127).mirror().addBox(-0.5F, -0.8F, 3.4F, 1F, 1.6F, 2.4F),
                PartPose.offsetAndRotation(4F, 0.2F, -5F, -0.045F, 0.42F, 0F));
        p_head.addOrReplaceChild("left_cheek2", CubeListBuilder.create()
                        .texOffs(114, 112).mirror().addBox(-0.8F, -1.4F, -0.6F, 1.6F, 2.8F, 3.2F)
                        .texOffs(165, 127).mirror().addBox(-0.5F, -0.8F, 2.4F, 1F, 1.6F, 2.4F),
                PartPose.offsetAndRotation(4F, 2.6F, -5F, -0.36F, 0.42F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(109, 120).mirror().addBox(-1.9F, -3F, -1F, 3.8F, 3.4F, 2F)
                        .texOffs(174, 127).mirror().addBox(-1.4F, -5.4F, -0.8F, 2.8F, 2.6F, 1.6F)
                        .texOffs(150, 145).mirror().addBox(0F, -6.6F, -0.5F, 1.1F, 1.4F, 1F)
                        .texOffs(122, 120).mirror().addBox(-1.1F, -4.6F, -1.25F, 2.2F, 4.4F, 0.4F),
                PartPose.offsetAndRotation(3.3F, -5.2F, -2.6F, -0.15F, -0.25F, 0.24F));
        p_head.addOrReplaceChild("left_brow_thorn", CubeListBuilder.create()
                        .texOffs(90, 140).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1F, 2.2F, 1F)
                        .texOffs(157, 145).mirror(false).addBox(-0.3F, -3.8F, -0.3F, 0.6F, 1.8F, 0.6F),
                PartPose.offsetAndRotation(3.9F, -4.6F, -5.4F, -0.75F, 0F, 0.75F));
        PartDefinition p_right_eye = p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                        .texOffs(185, 127).mirror(false).addBox(-2.05F, -1.3F, -0.55F, 4.1F, 3.2F, 1F)
                        .texOffs(95, 140).mirror(false).addBox(-1.65F, -0.8F, -0.95F, 3.3F, 2.2F, 0.6F)
                        .texOffs(106, 140).mirror(false).addBox(-0.05F, -0.8F, -1.05F, 0.45F, 2.2F, 0.3F),
                PartPose.offsetAndRotation(-3F, -2.55F, -7.3F, 0F, 0.28F, 0.28F));
        p_right_eye.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(111, 140).mirror(false).addBox(-1.79F, 0F, -0.49F, 3.58F, 2.48F, 0.98F),
                PartPose.offsetAndRotation(0F, -0.94F, -0.7F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("right_brow", CubeListBuilder.create()
                        .texOffs(198, 127).mirror(false).addBox(-2.2F, -0.9F, -1F, 4.4F, 1.5F, 2.6F)
                        .texOffs(122, 140).mirror(false).addBox(-1.6F, -1.6F, -0.2F, 3.4F, 1F, 2.4F),
                PartPose.offsetAndRotation(-2.8F, -4.6F, -7.5F, 0.12F, 0.32F, 0.36F));
        p_head.addOrReplaceChild("right_cheek0", CubeListBuilder.create()
                        .texOffs(127, 112).mirror(false).addBox(-0.8F, -1.4F, -0.6F, 1.6F, 2.8F, 3.4F)
                        .texOffs(215, 127).mirror(false).addBox(-0.5F, -0.8F, 2.6F, 1F, 1.6F, 2.4F),
                PartPose.offsetAndRotation(-4F, -2.4F, -5F, 0.225F, -0.42F, 0F));
        p_head.addOrReplaceChild("right_cheek1", CubeListBuilder.create()
                        .texOffs(136, 93).mirror(false).addBox(-0.8F, -1.4F, -0.6F, 1.6F, 2.8F, 4.2F)
                        .texOffs(224, 127).mirror(false).addBox(-0.5F, -0.8F, 3.4F, 1F, 1.6F, 2.4F),
                PartPose.offsetAndRotation(-4F, 0.2F, -5F, -0.045F, -0.42F, 0F));
        p_head.addOrReplaceChild("right_cheek2", CubeListBuilder.create()
                        .texOffs(140, 112).mirror(false).addBox(-0.8F, -1.4F, -0.6F, 1.6F, 2.8F, 3.2F)
                        .texOffs(233, 127).mirror(false).addBox(-0.5F, -0.8F, 2.4F, 1F, 1.6F, 2.4F),
                PartPose.offsetAndRotation(-4F, 2.6F, -5F, -0.36F, -0.42F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(131, 120).mirror(false).addBox(-1.9F, -3F, -1F, 3.8F, 3.4F, 2F)
                        .texOffs(242, 127).mirror(false).addBox(-1.4F, -5.4F, -0.8F, 2.8F, 2.6F, 1.6F)
                        .texOffs(162, 145).mirror(false).addBox(-0.7F, -7.2F, -0.5F, 1.4F, 2F, 1F)
                        .texOffs(144, 120).mirror(false).addBox(-1.1F, -4.6F, -1.25F, 2.2F, 4.4F, 0.4F),
                PartPose.offsetAndRotation(-3.3F, -5.2F, -2.6F, -0.15F, 0.25F, -0.24F));
        p_head.addOrReplaceChild("right_brow_thorn", CubeListBuilder.create()
                        .texOffs(137, 140).mirror(false).addBox(-0.5F, -2.2F, -0.5F, 1F, 2.2F, 1F)
                        .texOffs(169, 145).mirror(false).addBox(-0.3F, -3.8F, -0.3F, 0.6F, 1.8F, 0.6F),
                PartPose.offsetAndRotation(-3.9F, -4.6F, -5.4F, -0.75F, 0F, -0.75F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(46, 83).mirror(false).addBox(-2.8F, 0F, -4.6F, 5.6F, 2.4F, 5.4F)
                        .texOffs(153, 120).mirror(false).addBox(-2.1F, 0.1F, -8.3F, 4.2F, 1.9F, 4F)
                        .texOffs(71, 83).mirror(false).addBox(-2.3F, -0.35F, -8F, 0.5F, 0.8F, 7.4F)
                        .texOffs(90, 83).mirror().addBox(1.8F, -0.35F, -8F, 0.5F, 0.8F, 7.4F)
                        .texOffs(109, 83).mirror(false).addBox(-1.8F, -0.3F, -8F, 3.6F, 0.5F, 8F)
                        .texOffs(151, 93).mirror(false).addBox(-1.1F, -0.75F, -7.2F, 2.2F, 0.6F, 6.4F)
                        .texOffs(142, 140).mirror().addBox(1.1F, -2F, -8.2F, 0.8F, 2.1F, 0.8F)
                        .texOffs(213, 145).mirror().addBox(1.5F, -1.1F, -6.6F, 0.5F, 1F, 0.8F)
                        .texOffs(218, 145).mirror().addBox(1.5F, -1.1F, -5F, 0.5F, 1F, 0.8F)
                        .texOffs(223, 145).mirror().addBox(1.5F, -1.1F, -3.4F, 0.5F, 1F, 0.8F)
                        .texOffs(147, 140).mirror(false).addBox(-1.9F, -2F, -8.2F, 0.8F, 2.1F, 0.8F)
                        .texOffs(228, 145).mirror(false).addBox(-2F, -1.1F, -6.6F, 0.5F, 1F, 0.8F)
                        .texOffs(233, 145).mirror(false).addBox(-2F, -1.1F, -5F, 0.5F, 1F, 0.8F)
                        .texOffs(238, 145).mirror(false).addBox(-2F, -1.1F, -3.4F, 0.5F, 1F, 0.8F),
                PartPose.offsetAndRotation(0F, 3.4F, -7.5F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("beard", CubeListBuilder.create()
                        .texOffs(152, 140).mirror(false).addBox(-1.2F, -0.4F, -0.8F, 2.4F, 1.6F, 1.8F),
                PartPose.offsetAndRotation(0F, 1.8F, -5F, 0.45F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(125, 27).mirror(false).addBox(-2.7F, -2.4F, -3.3F, 5.4F, 8.2F, 6.6F)
                        .texOffs(67, 60).mirror(false).addBox(-2.2F, 5F, -2.4F, 4.4F, 5.2F, 4.8F),
                PartPose.offsetAndRotation(5F, 1F, -10F, 0.38F, 0F, 0F));
        p_left_arm.addOrReplaceChild("left_elbow_fur", CubeListBuilder.create()
                        .texOffs(153, 112).mirror(false).addBox(-1.3F, -1.6F, -0.6F, 2.6F, 4.4F, 1.6F),
                PartPose.offsetAndRotation(0F, 8.6F, 1.8F, 0.75F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(149, 60).mirror(false).addBox(-2.1F, -0.8F, -2.2F, 4.2F, 4.6F, 4.4F)
                        .texOffs(170, 60).mirror(false).addBox(-1.7F, 3.4F, -1.7F, 3.4F, 6F, 3.4F)
                        .texOffs(134, 83).mirror(false).addBox(-2.6F, 2.8F, -2.6F, 5.2F, 3F, 5.2F)
                        .texOffs(174, 145).mirror(false).addBox(-0.7F, 3.6F, -3.1F, 1.4F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 9.4F, 0.4F, -0.62F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_paw", CubeListBuilder.create()
                        .texOffs(164, 112).mirror(false).addBox(-1.7F, -0.8F, -1.7F, 3.4F, 3F, 3.4F)
                        .texOffs(159, 83).mirror(false).addBox(-2.5F, 1.7F, -3.2F, 5F, 2.7F, 5.2F)
                        .texOffs(172, 120).mirror(false).addBox(-2.55F, 2.3F, -4.6F, 1.1F, 2.1F, 2.4F)
                        .texOffs(163, 140).mirror(false).addBox(-2.3F, 3.1F, -5.8F, 0.6F, 1.2F, 1.4F)
                        .texOffs(183, 120).mirror(false).addBox(-1.2F, 2.3F, -5.3F, 1.1F, 2.1F, 2.4F)
                        .texOffs(170, 140).mirror(false).addBox(-0.95F, 3.1F, -6.5F, 0.6F, 1.2F, 1.4F)
                        .texOffs(194, 120).mirror(false).addBox(0.15F, 2.3F, -5.3F, 1.1F, 2.1F, 2.4F)
                        .texOffs(177, 140).mirror(false).addBox(0.4F, 3.1F, -6.5F, 0.6F, 1.2F, 1.4F)
                        .texOffs(205, 120).mirror(false).addBox(1.5F, 2.3F, -4.6F, 1.1F, 2.1F, 2.4F)
                        .texOffs(184, 140).mirror(false).addBox(1.75F, 3.1F, -5.8F, 0.6F, 1.2F, 1.4F),
                PartPose.offsetAndRotation(0F, 8.9F, 0F, 0.24F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_chain_stub", CubeListBuilder.create()
                        .texOffs(0, 134).mirror(false).addBox(-0.8F, 0F, -0.8F, 1.6F, 2.6F, 1.6F)
                        .texOffs(9, 134).mirror(false).addBox(-0.6F, 2.4F, -0.6F, 1.2F, 2.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 5.4F, -2.6F, 0.2F, 0F, 0F));
        PartDefinition p_left_leg = p_body.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(219, 0).mirror(false).addBox(-2.9F, -3.4F, -3.8F, 5.8F, 8.6F, 7.6F)
                        .texOffs(184, 45).mirror(false).addBox(-2.3F, 4.4F, -2.8F, 4.6F, 5.4F, 5.4F),
                PartPose.offsetAndRotation(4.8F, 1F, 13F, -0.48F, 0F, 0F));
        p_left_leg.addOrReplaceChild("left_breech_fur", CubeListBuilder.create()
                        .texOffs(172, 93).mirror(false).addBox(-1.7F, -2F, -0.8F, 3.4F, 5.6F, 1.8F),
                PartPose.offsetAndRotation(0F, 4F, 3.2F, 0.7F, 0F, 0F));
        PartDefinition p_left_shank = p_left_leg.addOrReplaceChild("left_shank", CubeListBuilder.create()
                        .texOffs(187, 60).mirror(false).addBox(-1.9F, -1F, -1.9F, 3.8F, 5.4F, 3.9F)
                        .texOffs(182, 83).mirror(false).addBox(-1.5F, 4F, -1.3F, 3F, 5.6F, 2.8F),
                PartPose.offsetAndRotation(0F, 9F, -0.6F, 1.08F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shank.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(195, 83).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 5.8F, 2.8F),
                PartPose.offsetAndRotation(0F, 8.8F, 0.2F, -0.7F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_hindpaw", CubeListBuilder.create()
                        .texOffs(185, 93).mirror(false).addBox(-2.3F, -0.4F, -2.8F, 4.6F, 2.5F, 4.6F)
                        .texOffs(18, 134).mirror(false).addBox(-2.35F, 0.1F, -4F, 1F, 2F, 2.2F)
                        .texOffs(191, 140).mirror(false).addBox(-2.15F, 0.9F, -5F, 0.6F, 1.1F, 1.2F)
                        .texOffs(27, 134).mirror(false).addBox(-1.1F, 0.1F, -4.6F, 1F, 2F, 2.2F)
                        .texOffs(198, 140).mirror(false).addBox(-0.9F, 0.9F, -5.6F, 0.6F, 1.1F, 1.2F)
                        .texOffs(36, 134).mirror(false).addBox(0.15F, 0.1F, -4.6F, 1F, 2F, 2.2F)
                        .texOffs(205, 140).mirror(false).addBox(0.35F, 0.9F, -5.6F, 0.6F, 1.1F, 1.2F)
                        .texOffs(45, 134).mirror(false).addBox(1.4F, 0.1F, -4F, 1F, 2F, 2.2F)
                        .texOffs(212, 140).mirror(false).addBox(1.6F, 0.9F, -5F, 0.6F, 1.1F, 1.2F),
                PartPose.offsetAndRotation(0F, 4.4F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(152, 27).mirror().addBox(-2.7F, -2.4F, -3.3F, 5.4F, 8.2F, 6.6F)
                        .texOffs(88, 60).mirror().addBox(-2.2F, 5F, -2.4F, 4.4F, 5.2F, 4.8F),
                PartPose.offsetAndRotation(-5F, 1F, -10F, 0.38F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_elbow_fur", CubeListBuilder.create()
                        .texOffs(181, 112).mirror().addBox(-1.3F, -1.6F, -0.6F, 2.6F, 4.4F, 1.6F),
                PartPose.offsetAndRotation(0F, 8.6F, 1.8F, 0.75F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(204, 60).mirror().addBox(-2.1F, -0.8F, -2.2F, 4.2F, 4.6F, 4.4F)
                        .texOffs(225, 60).mirror().addBox(-1.7F, 3.4F, -1.7F, 3.4F, 6F, 3.4F)
                        .texOffs(208, 83).mirror().addBox(-2.6F, 2.8F, -2.6F, 5.2F, 3F, 5.2F)
                        .texOffs(181, 145).mirror().addBox(-0.7F, 3.6F, -3.1F, 1.4F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 9.4F, 0.4F, -0.62F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_paw", CubeListBuilder.create()
                        .texOffs(192, 112).mirror().addBox(-1.7F, -0.8F, -1.7F, 3.4F, 3F, 3.4F)
                        .texOffs(233, 83).mirror().addBox(-2.5F, 1.7F, -3.2F, 5F, 2.7F, 5.2F)
                        .texOffs(216, 120).mirror().addBox(-2.55F, 2.3F, -4.6F, 1.1F, 2.1F, 2.4F)
                        .texOffs(219, 140).mirror().addBox(-2.3F, 3.1F, -5.8F, 0.6F, 1.2F, 1.4F)
                        .texOffs(227, 120).mirror().addBox(-1.2F, 2.3F, -5.3F, 1.1F, 2.1F, 2.4F)
                        .texOffs(226, 140).mirror().addBox(-0.95F, 3.1F, -6.5F, 0.6F, 1.2F, 1.4F)
                        .texOffs(238, 120).mirror().addBox(0.15F, 2.3F, -5.3F, 1.1F, 2.1F, 2.4F)
                        .texOffs(233, 140).mirror().addBox(0.4F, 3.1F, -6.5F, 0.6F, 1.2F, 1.4F)
                        .texOffs(0, 127).mirror().addBox(1.5F, 2.3F, -4.6F, 1.1F, 2.1F, 2.4F)
                        .texOffs(240, 140).mirror().addBox(1.75F, 3.1F, -5.8F, 0.6F, 1.2F, 1.4F),
                PartPose.offsetAndRotation(0F, 8.9F, 0F, 0.24F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_chain_stub", CubeListBuilder.create()
                        .texOffs(54, 134).mirror().addBox(-0.8F, 0F, -0.8F, 1.6F, 2.6F, 1.6F)
                        .texOffs(63, 134).mirror().addBox(-0.6F, 2.4F, -0.6F, 1.2F, 2.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 5.4F, -2.6F, 0.2F, 0F, 0F));
        PartDefinition p_right_leg = p_body.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 27).mirror().addBox(-2.9F, -3.4F, -3.8F, 5.8F, 8.6F, 7.6F)
                        .texOffs(207, 45).mirror().addBox(-2.3F, 4.4F, -2.8F, 4.6F, 5.4F, 5.4F),
                PartPose.offsetAndRotation(-4.8F, 1F, 13F, -0.48F, 0F, 0F));
        p_right_leg.addOrReplaceChild("right_breech_fur", CubeListBuilder.create()
                        .texOffs(206, 93).mirror().addBox(-1.7F, -2F, -0.8F, 3.4F, 5.6F, 1.8F),
                PartPose.offsetAndRotation(0F, 4F, 3.2F, 0.7F, 0F, 0F));
        PartDefinition p_right_shank = p_right_leg.addOrReplaceChild("right_shank", CubeListBuilder.create()
                        .texOffs(0, 72).mirror().addBox(-1.9F, -1F, -1.9F, 3.8F, 5.4F, 3.9F)
                        .texOffs(0, 93).mirror().addBox(-1.5F, 4F, -1.3F, 3F, 5.6F, 2.8F),
                PartPose.offsetAndRotation(0F, 9F, -0.6F, 1.08F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shank.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(13, 93).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 5.8F, 2.8F),
                PartPose.offsetAndRotation(0F, 8.8F, 0.2F, -0.7F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_hindpaw", CubeListBuilder.create()
                        .texOffs(219, 93).mirror().addBox(-2.3F, -0.4F, -2.8F, 4.6F, 2.5F, 4.6F)
                        .texOffs(72, 134).mirror().addBox(-2.35F, 0.1F, -4F, 1F, 2F, 2.2F)
                        .texOffs(247, 140).mirror().addBox(-2.15F, 0.9F, -5F, 0.6F, 1.1F, 1.2F)
                        .texOffs(81, 134).mirror().addBox(-1.1F, 0.1F, -4.6F, 1F, 2F, 2.2F)
                        .texOffs(0, 145).mirror().addBox(-0.9F, 0.9F, -5.6F, 0.6F, 1.1F, 1.2F)
                        .texOffs(90, 134).mirror().addBox(0.15F, 0.1F, -4.6F, 1F, 2F, 2.2F)
                        .texOffs(7, 145).mirror().addBox(0.35F, 0.9F, -5.6F, 0.6F, 1.1F, 1.2F)
                        .texOffs(99, 134).mirror().addBox(1.4F, 0.1F, -4F, 1F, 2F, 2.2F)
                        .texOffs(14, 145).mirror().addBox(1.6F, 0.9F, -5F, 0.6F, 1.1F, 1.2F),
                PartPose.offsetAndRotation(0F, 4.4F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(45, 45).mirror(false).addBox(-2F, -2F, -0.5F, 4F, 4F, 8.5F),
                PartPose.offsetAndRotation(0F, -3F, 17F, -0.75F, 0F, 0F));
        p_tail1.addOrReplaceChild("tail_thorn", CubeListBuilder.create()
                        .texOffs(108, 134).mirror(false).addBox(-0.6F, -2.8F, -0.6F, 1.2F, 2.8F, 1.2F)
                        .texOffs(188, 145).mirror(false).addBox(-0.36F, -4.4F, -0.36F, 0.72F, 1.8F, 0.72F),
                PartPose.offsetAndRotation(0F, -2F, 4F, 1F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(72, 45).mirror(false).addBox(-2.5F, -2.5F, 0F, 5F, 5F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 7.5F, -0.3F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(26, 93).mirror(false).addBox(-2F, -2F, 0F, 4F, 4F, 5F)
                        .texOffs(209, 112).mirror(false).addBox(-1.2F, -1.2F, 4.5F, 2.4F, 2.4F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, 7.5F, 0.15F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail_fur1_l", CubeListBuilder.create()
                        .texOffs(240, 93).mirror(false).addBox(-0.7F, -1.4F, 0F, 1.4F, 2.8F, 5F),
                PartPose.offsetAndRotation(1.8F, 1F, 3F, 0.25F, 0.35F, 0F));
        p_tail2.addOrReplaceChild("tail_fur1_r", CubeListBuilder.create()
                        .texOffs(0, 103).mirror().addBox(-0.7F, -1.4F, 0F, 1.4F, 2.8F, 5F),
                PartPose.offsetAndRotation(-1.8F, 1F, 3F, 0.25F, -0.35F, 0F));
        p_tail2.addOrReplaceChild("tail_fur2_l", CubeListBuilder.create()
                        .texOffs(15, 103).mirror(false).addBox(-0.7F, -1.4F, 0F, 1.4F, 2.8F, 5F),
                PartPose.offsetAndRotation(1.8F, 1F, 6.5F, 0.25F, 0.35F, 0F));
        p_tail2.addOrReplaceChild("tail_fur2_r", CubeListBuilder.create()
                        .texOffs(30, 103).mirror().addBox(-0.7F, -1.4F, 0F, 1.4F, 2.8F, 5F),
                PartPose.offsetAndRotation(-1.8F, 1F, 6.5F, 0.25F, -0.35F, 0F));
        p_tail1.addOrReplaceChild("tail_fur0_l", CubeListBuilder.create()
                        .texOffs(45, 103).mirror(false).addBox(-0.7F, -1.4F, 0F, 1.4F, 2.8F, 5F),
                PartPose.offsetAndRotation(1.8F, 1F, 5.5F, 0.25F, 0.35F, 0F));
        p_tail1.addOrReplaceChild("tail_fur0_r", CubeListBuilder.create()
                        .texOffs(60, 103).mirror().addBox(-0.7F, -1.4F, 0F, 1.4F, 2.8F, 5F),
                PartPose.offsetAndRotation(-1.8F, 1F, 5.5F, 0.25F, -0.35F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    // ---------------------------------------------------------------- pose keys

    /** Offsets added on top of the rest pose. Angles in radians, offsets in model pixels. */
    static final class Key {
        float bodyX, bodyY, bodyZ, bodyYaw, bodyRoll;
        float neckX, headY, jaw, ears;                  // ears: + flattens them back
        float lArmX, lFore, rArmX, rFore, armSplay;
        float lLegX, rLegX, legBend;
        float tailY, tailX;

        Key body(float x, float y, float z) { bodyX = x; bodyY = y; bodyZ = z; return this; }
        Key twist(float yaw, float roll) { bodyYaw = yaw; bodyRoll = roll; return this; }
        Key head(float x, float y, float j) { neckX = x; headY = y; jaw = j; return this; }
        Key ears(float e) { ears = e; return this; }
        Key arms(float lx, float lf, float rx, float rf) { lArmX = lx; lFore = lf; rArmX = rx; rFore = rf; return this; }
        Key splay(float s) { armSplay = s; return this; }
        Key legs(float lx, float rx, float bend) { lLegX = lx; rLegX = rx; legBend = bend; return this; }
        Key tail(float y, float x) { tailY = y; tailX = x; return this; }

        void approach(Key t, float f) {
            bodyX += (t.bodyX - bodyX) * f; bodyY += (t.bodyY - bodyY) * f; bodyZ += (t.bodyZ - bodyZ) * f;
            bodyYaw += (t.bodyYaw - bodyYaw) * f; bodyRoll += (t.bodyRoll - bodyRoll) * f;
            neckX += (t.neckX - neckX) * f; headY += (t.headY - headY) * f; jaw += (t.jaw - jaw) * f; ears += (t.ears - ears) * f;
            lArmX += (t.lArmX - lArmX) * f; lFore += (t.lFore - lFore) * f;
            rArmX += (t.rArmX - rArmX) * f; rFore += (t.rFore - rFore) * f; armSplay += (t.armSplay - armSplay) * f;
            lLegX += (t.lLegX - lLegX) * f; rLegX += (t.rLegX - rLegX) * f; legBend += (t.legBend - legBend) * f;
            tailY += (t.tailY - tailY) * f; tailX += (t.tailX - tailX) * f;
        }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.approach(a, 1F);
            k.approach(b, t);
            return k;
        }
    }

    private static final Key REST = new Key();

    private static final class Smooth {
        final Key key = new Key();
        float lastAge = Float.NaN;
    }

    private static final Map<VarghastEntity, Smooth> SMOOTH = new WeakHashMap<>();

    /** The target pose for an attack in a phase (wind-up = the coil, signal = held coil, strike = release). */
    private static Key attackKey(String id, EnemyAttackPhase phase) {
        boolean coil = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        boolean sig = phase == EnemyAttackPhase.SIGNAL;
        Key k = new Key();
        switch (id) {
            case "bite", "bite_a" -> {
                // draws the head back and up, lips peeled, ears flat; then snaps down and forward
                if (coil) k.body(-0.12F, -0.5F, 2.0F).head(-0.5F - (sig ? 0.08F : 0F), 0F, 0.7F).ears(0.6F)
                        .arms(0.15F, 0.2F, 0.15F, 0.2F).legs(0.15F, 0.15F, 0.35F).tail(0F, -0.15F);
                else k.body(0.14F, 1.2F, -3.0F).head(0.75F, 0F, 0.05F).ears(0.4F)
                        .arms(-0.35F, 0.1F, -0.25F, 0.05F).legs(-0.25F, -0.25F, 0F).tail(0F, 0.2F);
            }
            case "bite_b" -> {
                // a sideways rake: head low to the right, then tears across to the left
                if (coil) k.body(0.05F, 1.0F, 1.0F).twist(0.2F, 0.05F).head(0.35F, 0.55F, 0.6F).ears(0.5F)
                        .arms(0.2F, 0.3F, 0.05F, 0.2F).legs(0.1F, 0.1F, 0.3F).tail(-0.35F, 0F);
                else k.body(0.1F, 0.8F, -2.5F).twist(-0.25F, -0.05F).head(0.55F, -0.6F, 0.1F).ears(0.4F)
                        .arms(-0.1F, 0.1F, -0.35F, 0.1F).legs(-0.15F, -0.15F, 0F).tail(0.4F, 0.1F);
            }
            case "bite_c" -> {
                // rears onto the hind legs and comes down jaws first
                if (coil) k.body(-0.45F - (sig ? 0.06F : 0F), -2.5F, 3.0F).head(-0.35F, 0F, 0.9F).ears(0.6F)
                        .arms(-0.9F, 0.9F, -0.9F, 0.9F).legs(0.4F, 0.4F, 0.45F).tail(0F, -0.4F);
                else k.body(0.25F, 2.5F, -4.0F).head(0.85F, 0F, 0.1F).ears(0.5F)
                        .arms(-0.5F, 0.1F, -0.5F, 0.1F).legs(-0.3F, -0.3F, 0.05F).tail(0F, 0.35F);
            }
            case "claw_swipe" -> {
                // weight onto the left, the right forepaw lifts high and out; then rakes down across
                if (coil) k.body(-0.1F, -0.5F, 1.0F).twist(0.1F, -0.12F).head(0.1F, -0.3F, 0.35F).ears(0.4F)
                        .arms(0.1F, 0.1F, -1.4F - (sig ? 0.15F : 0F), 0.9F).splay(-0.1F).legs(0.05F, 0.05F, 0.25F).tail(0.2F, 0F);
                else k.body(0.12F, 1.2F, -1.5F).twist(-0.15F, 0.08F).head(0.25F, 0.3F, 0.25F).ears(0.3F)
                        .arms(0.05F, 0.05F, 0.45F, 0F).splay(0.1F).legs(0F, 0F, 0.15F).tail(-0.25F, 0F);
            }
            case "hind_kick" -> {
                // drops the chest, hind legs bunch under; then both hind legs fire out behind it
                if (coil) k.body(0.25F, 2.0F, -1.0F).head(0.3F, 0.4F, 0.2F).ears(0.3F)
                        .arms(-0.3F, 0.5F, -0.3F, 0.5F).legs(-0.4F, -0.4F, 0.7F).tail(0F, -0.5F);
                else k.body(0.35F, 2.5F, -2.0F).head(0.35F, -0.2F, 0.2F).ears(0.3F)
                        .arms(-0.4F, 0.4F, -0.4F, 0.4F).legs(1.3F, 1.3F, -0.3F).tail(0F, -0.9F);
            }
            case "lunge_bite" -> {
                // crouches flat, haunches loaded; then springs forward jaws open
                if (coil) k.body(0.1F, 3.0F, 2.0F).head(0.25F, 0F, 0.25F + (sig ? 0.35F : 0F)).ears(0.7F)
                        .arms(0.5F, 0.9F, 0.5F, 0.9F).legs(0.35F, 0.35F, 0.8F).tail(0F, 0.2F);
                else k.body(-0.05F, -1.0F, -4.0F).head(0.4F, 0F, 0.9F).ears(0.7F)
                        .arms(-0.9F, 0.2F, -0.9F, 0.2F).legs(0.7F, 0.7F, -0.2F).tail(0F, 0.35F);
            }
            case "chain_lash" -> {
                // throws its head back, yanking the collar chain taut; then whips it round in a long line
                if (coil) k.body(-0.2F, 0F, 3.0F).twist(0.35F, 0.06F).head(-0.6F, 0.6F, 0.6F).ears(0.5F)
                        .arms(-0.1F, 0.3F, 0.3F, 0.2F).legs(0.2F, 0.2F, 0.45F).tail(-0.5F, 0F);
                else k.body(0.1F, 0.8F, -1.5F).twist(-0.5F, -0.08F).head(0.4F, -0.8F, 0.35F).ears(0.4F)
                        .arms(0.25F, 0.1F, -0.2F, 0.2F).legs(-0.1F, -0.1F, 0.1F).tail(0.6F, 0.1F);
            }
            case "chain_charge" -> {
                // paws the ground, head low, hackles up; the strike is a flat-out gallop (gait does the legs)
                if (coil) k.body(0.18F, 2.5F, 1.5F).head(0.5F, 0F, 0.3F).ears(0.8F)
                        .arms(0.2F, 0.4F, -0.4F, 0.6F).legs(-0.2F, -0.2F, 0.5F).tail(0F, 0.25F);
                else k.body(0.08F, 1.0F, -2.0F).head(0.35F, 0F, 0.6F).ears(0.9F).tail(0F, 0.5F);
            }
            case "leap_slam" -> {
                // sinks low, then launches: forelegs reach out, hind legs trail, landing on the forepaws
                if (coil) k.body(0.05F, 3.5F, 2.5F).head(0.1F, 0F, 0.4F).ears(0.8F)
                        .arms(0.6F, 1.0F, 0.6F, 1.0F).legs(0.4F, 0.4F, 0.9F).tail(0F, 0.1F);
                else k.body(-0.25F, -1.5F, -2.0F).head(0.15F, 0F, 0.8F).ears(0.9F)
                        .arms(-1.2F, 0.1F, -1.2F, 0.1F).splay(0.12F).legs(0.9F, 0.9F, -0.2F).tail(0F, 0.6F);
            }
            case "howl_blast" -> {
                // sits back, chest swells, head rises; then the howl tears out straight up
                if (coil) k.body(-0.35F, 1.5F, 2.5F).head(-0.6F, 0F, 0.2F).ears(-0.2F)
                        .arms(-0.15F, 0.2F, -0.15F, 0.2F).legs(0.45F, 0.45F, 0.9F).tail(0F, 0.4F);
                else k.body(-0.5F, 1.5F, 2.5F).head(-1.2F, 0F, 0.9F).ears(0.5F)
                        .arms(-0.3F, 0.1F, -0.3F, 0.1F).splay(0.08F).legs(0.55F, 0.55F, 1.0F).tail(0F, 0.5F);
            }
            default -> {
                return REST;
            }
        }
        return k;
    }

    /** Phase 2 transition: braces and hauls against a chain until it snaps. */
    private static final Key STRAIN = new Key().body(-0.15F, 1.5F, 4.0F).twist(0.25F, 0.1F).head(0.2F, 0.5F, 0.8F).ears(0.9F)
            .arms(0.55F, 0.7F, 0.4F, 0.6F).splay(0.15F).legs(-0.35F, -0.35F, 0.6F).tail(0F, -0.3F);
    /** Phase 3 transition: sits back and howls at the sky. */
    private static final Key HOWL = new Key().body(-0.6F, 2.0F, 3.0F).head(-1.3F, 0F, 0.85F).ears(-0.3F)
            .arms(-0.25F, 0.1F, -0.25F, 0.1F).legs(0.6F, 0.6F, 1.1F).tail(0F, 0.6F);
    private static final Key STAGGER = new Key().body(0.3F, 9.0F, -1.0F).twist(0F, 0.1F).head(0.55F, 0.25F, 0.6F).ears(0.7F)
            .arms(-0.6F, 1.4F, -0.5F, 1.3F).splay(0.25F).legs(-0.1F, -0.1F, 0.7F).tail(0.3F, 0.7F);

    private static Key target(VarghastEntity e) {
        EnemyAttackPhase phase = e.syncedAttackPhase();
        return switch (phase) {
            case IDLE -> REST;
            case STAGGER -> STAGGER;
            case TRANSITION -> e.bossPhase() >= 3 ? HOWL : STRAIN;
            case RECOVER -> Key.lerp(attackKey(e.syncedAttackId(), EnemyAttackPhase.STRIKE), REST,
                    Mth.clamp(e.syncedPhaseTick() / 12F, 0F, 1F));
            case END_POSE -> attackKey(e.syncedAttackId(), EnemyAttackPhase.STRIKE);
            default -> attackKey(e.syncedAttackId(), phase);
        };
    }

    private static float rate(VarghastEntity e) {
        return switch (e.syncedAttackPhase()) {
            case STRIKE -> 0.7F;
            case STAGGER -> 0.45F;
            case SIGNAL -> 0.3F;
            case WINDUP, TRANSITION -> 0.17F;
            default -> 0.13F;
        };
    }

    private static boolean galloping(VarghastEntity e) {
        String id = e.syncedAttackId();
        return e.syncedAttackPhase() == EnemyAttackPhase.STRIKE && ("chain_charge".equals(id) || "leap_slam".equals(id));
    }

    // ---------------------------------------------------------------- animation

    /** Upper arm and forearm together at rest; the paw's own rest angle undoes it. */
    private static final float REST_FORELEG = 0.38F - 0.62F;
    /** Thigh, shank and hock together at rest. */
    private static final float REST_HINDLEG = -0.48F + 1.08F - 0.70F;

    @Override
    public void setupAnim(VarghastEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        Smooth s = SMOOTH.computeIfAbsent(e, x -> new Smooth());
        float dt = Float.isNaN(s.lastAge) ? 20F : Mth.clamp(age - s.lastAge, 0F, 20F);
        s.lastAge = age;
        s.key.approach(target(e), 1F - (float) Math.pow(1F - rate(e), dt));
        Key k = s.key;

        boolean attacking = e.syncedAttackPhase() != EnemyAttackPhase.IDLE;
        boolean gallop = galloping(e) || (!attacking && limbSwingAmount > 0.75F);
        float amt = Math.min(1F, limbSwingAmount * 1.4F) * (attacking && !gallop ? 0.25F : 1F);
        if (galloping(e)) amt = 1F;
        float w = gallop ? age * 0.55F : limbSwing * 0.5F;
        float sw = Mth.cos(w);

        if (gallop) {
            // bounding gallop: forelegs together, hind legs together half a beat later, the spine flexing
            float front = Mth.cos(w), hind = Mth.cos(w + 2.4F);
            lArm.xRot += front * 0.7F * amt;
            rArm.xRot += Mth.cos(w + 0.35F) * 0.7F * amt;
            lFore.xRot += Math.max(0F, Mth.sin(w)) * 0.8F * amt;
            rFore.xRot += Math.max(0F, Mth.sin(w + 0.35F)) * 0.8F * amt;
            lLeg.xRot += hind * 0.65F * amt;
            rLeg.xRot += Mth.cos(w + 2.75F) * 0.65F * amt;
            lShank.xRot += Math.max(0F, Mth.sin(w + 2.4F)) * 0.6F * amt;
            rShank.xRot += Math.max(0F, Mth.sin(w + 2.75F)) * 0.6F * amt;
            body.xRot += Mth.sin(w) * 0.08F * amt;
            body.y += Mth.sin(w) * 1.6F * amt;
            neck.xRot -= Mth.sin(w) * 0.1F * amt;
            tail1.xRot += Mth.cos(w) * 0.15F * amt;
        } else {
            // trot: diagonal pairs (left fore with right hind), forearms and hocks fold on the lift
            float lift = Math.max(0F, Mth.sin(w)), liftB = Math.max(0F, -Mth.sin(w));
            lArm.xRot += sw * 0.45F * amt;
            rArm.xRot -= sw * 0.45F * amt;
            lFore.xRot += lift * 0.55F * amt;
            rFore.xRot += liftB * 0.55F * amt;
            rLeg.xRot += sw * 0.42F * amt;
            lLeg.xRot -= sw * 0.42F * amt;
            rShank.xRot += lift * 0.4F * amt;
            lShank.xRot += liftB * 0.4F * amt;
            body.y += Math.abs(Mth.sin(w)) * 0.8F * amt;
            body.zRot += Mth.sin(w) * 0.025F * amt;
            neck.xRot += Math.abs(Mth.cos(w)) * 0.05F * amt;
        }
        lPaw.xRot -= (lArm.xRot + lFore.xRot - REST_FORELEG) * 0.5F;   // paws stay flat-ish to the ground
        rPaw.xRot -= (rArm.xRot + rFore.xRot - REST_FORELEG) * 0.5F;
        lStub.xRot -= lArm.xRot + lFore.xRot;                      // broken chain links hang straight down
        rStub.xRot -= rArm.xRot + rFore.xRot;
        lStub.zRot += Mth.sin(age * 0.3F) * 0.08F * (0.3F + amt);
        rStub.zRot -= Mth.sin(age * 0.3F + 1F) * 0.08F * (0.3F + amt);

        // ---- idle: breathing, ear flicks, a heavy tail sway, the head looking about
        float breath = CreatureLife.breath(e, age);
        body.y += breath * 0.3F;
        body.xRot += breath * 0.008F;
        neck.xRot -= breath * 0.02F;
        jaw.xRot += 0.05F + Math.max(0F, breath) * 0.05F;           // panting
        if (Mth.sin(age * 0.11F) > 0.97F) lEar.zRot += 0.25F;
        if (Mth.sin(age * 0.09F + 2F) > 0.97F) rEar.zRot -= 0.25F;
        tail1.yRot += Mth.sin(age * 0.05F) * 0.2F;
        tail2.yRot += Mth.sin(age * 0.05F - 0.8F) * 0.16F;
        tail3.yRot += Mth.sin(age * 0.05F - 1.6F) * 0.12F;
        float look = attacking ? 0.15F : 0.6F;
        neck.yRot += Mth.clamp(yaw, -40F, 40F) * Mth.DEG_TO_RAD * look * 0.5F;
        head.yRot += Mth.clamp(yaw, -40F, 40F) * Mth.DEG_TO_RAD * look * 0.5F;
        head.xRot += Mth.clamp(pitch, -25F, 25F) * Mth.DEG_TO_RAD * look * 0.6F;

        // ---- the keyed pose
        body.xRot += k.bodyX;
        body.y += k.bodyY;
        body.z += k.bodyZ;
        body.yRot += k.bodyYaw;
        body.zRot += k.bodyRoll;
        neck.xRot += k.neckX * 0.6F - k.bodyX * 0.5F;
        head.xRot += k.neckX * 0.4F;
        neck.yRot += k.headY * 0.6F;
        head.yRot += k.headY * 0.4F;
        jaw.xRot += k.jaw;
        lEar.xRot -= k.ears * 0.9F;
        rEar.xRot -= k.ears * 0.9F;
        lArm.xRot += k.lArmX - k.bodyX;
        rArm.xRot += k.rArmX - k.bodyX;
        lFore.xRot += k.lFore;
        rFore.xRot += k.rFore;
        lArm.zRot += k.armSplay;
        rArm.zRot -= k.armSplay;
        lLeg.xRot += k.lLegX - k.bodyX - k.legBend * 0.4F;
        rLeg.xRot += k.rLegX - k.bodyX - k.legBend * 0.4F;
        lShank.xRot += k.legBend;
        rShank.xRot += k.legBend;
        lFoot.xRot -= k.legBend * 0.5F;
        rFoot.xRot -= k.legBend * 0.5F;
        // hind paws stay on the ground when it sits back; a leg thrown far out still trails its toes
        lHindPaw.xRot -= Mth.clamp(body.xRot + lLeg.xRot + lShank.xRot + lFoot.xRot - REST_HINDLEG, -0.6F, 0.6F) * 0.85F;
        rHindPaw.xRot -= Mth.clamp(body.xRot + rLeg.xRot + rShank.xRot + rFoot.xRot - REST_HINDLEG, -0.6F, 0.6F) * 0.85F;
        tail1.yRot += k.tailY * 0.55F;
        tail2.yRot += k.tailY * 0.3F;
        tail3.yRot += k.tailY * 0.2F;
        tail1.xRot += k.tailX * 0.6F;
        tail2.xRot += k.tailX * 0.25F;

        // the chain strain: the whole body shudders against the pull
        if (e.syncedAttackPhase() == EnemyAttackPhase.TRANSITION && e.bossPhase() < 3) {
            float r = Mth.sin(age * 1.9F);
            body.zRot += r * 0.03F;
            neck.yRot += r * 0.06F;
        }
        if (e.bossPhase() >= 2) {
            for (ModelPart sp : spines) sp.xRot -= 0.15F;              // hackles and thorns bristle
            jaw.xRot += 0.05F;
        }
        if (e.bossPhase() >= 3) {
            lEar.xRot -= 0.3F;
            rEar.xRot -= 0.3F;
        }

        // ---- hurt flinch: small, a boss only rocks
        if (e.hurtTime > 0) {
            float fl = Mth.clamp((e.hurtTime - (age - (int) age)) / 10F, 0F, 1F) * 0.4F;
            body.xRot -= fl * 0.05F;
            neck.xRot -= fl * 0.18F;
            lEar.xRot -= fl * 0.4F;
            rEar.xRot -= fl * 0.4F;
        }
        // ---- death: the legs fold and the head sinks before vanilla tips it over
        if (e.deathTime > 0) {
            float d = Mth.clamp((e.deathTime + (age - (int) age)) / 14F, 0F, 1F);
            body.y += d * 8F;
            lArm.xRot -= d * 0.7F; rArm.xRot -= d * 0.7F;
            lFore.xRot += d * 1.4F; rFore.xRot += d * 1.4F;
            lShank.xRot += d * 0.8F; rShank.xRot += d * 0.8F;
            neck.xRot += d * 0.6F;
            jaw.xRot += d * 0.3F;
        }
        CreatureLife.animate(root, e, age, yaw, pitch);
    }
}
