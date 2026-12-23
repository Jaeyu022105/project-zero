package com.projectzero.client.mob;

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
    private final ModelPart lArm, lFore, lPaw, rArm, rFore, rPaw, lLeg, lShank, lFoot, rLeg, rShank, rFoot;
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
                        .texOffs(0, 0).mirror(false).addBox(-7F, -6F, -16F, 14F, 13F, 16F)
                        .texOffs(27, 30).mirror(false).addBox(-5.5F, -4F, -1F, 11F, 10F, 9F)
                        .texOffs(61, 0).mirror(false).addBox(-6.5F, -5F, 7F, 13F, 11F, 11F)
                        .texOffs(110, 0).mirror(false).addBox(-8.5F, -9.5F, -18F, 17F, 8F, 13F)
                        .texOffs(0, 67).mirror(false).addBox(-6F, -7.5F, -6F, 12F, 3F, 8F)
                        .texOffs(161, 30).mirror(false).addBox(-6.2F, 5F, -15.5F, 12.4F, 3F, 12F)
                        .texOffs(73, 67).mirror(false).addBox(-7.15F, -3F, -12F, 0.3F, 1F, 9F)
                        .texOffs(115, 79).mirror().addBox(6.85F, -1F, -10F, 0.3F, 1F, 7F)
                        .texOffs(132, 79).mirror(false).addBox(-6.65F, -2F, 9F, 0.3F, 1F, 6F)
                        .texOffs(184, 79).mirror().addBox(6.35F, 0F, 10F, 0.3F, 1F, 5F)
                        .texOffs(147, 79).mirror().addBox(6.9F, -4F, -6F, 0.3F, 5.5F, 1F)
                        .texOffs(152, 79).mirror().addBox(6.9F, -3F, -4F, 0.3F, 5.5F, 1F),
                PartPose.offsetAndRotation(0F, 1F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("spine0", CubeListBuilder.create()
                        .texOffs(94, 67).mirror(false).addBox(-1F, -7.5F, -1F, 2F, 7.5F, 2F)
                        .texOffs(131, 89).mirror(false).addBox(-0.6F, -9.1F, -0.6F, 1.2F, 1.8F, 1.2F),
                PartPose.offsetAndRotation(0F, -9F, -14F, -0.35F, 0F, 0F));
        p_body.addOrReplaceChild("spine1", CubeListBuilder.create()
                        .texOffs(41, 67).mirror(false).addBox(-1F, -9F, -1F, 2F, 9F, 2F)
                        .texOffs(140, 89).mirror(false).addBox(-0.6F, -10.6F, -0.6F, 1.2F, 1.8F, 1.2F),
                PartPose.offsetAndRotation(0F, -9F, -10F, -0.5F, 0F, 0F));
        p_body.addOrReplaceChild("spine2", CubeListBuilder.create()
                        .texOffs(103, 67).mirror(false).addBox(-1F, -6.5F, -1F, 2F, 6.5F, 2F)
                        .texOffs(149, 89).mirror(false).addBox(-0.6F, -8.1F, -0.6F, 1.2F, 1.8F, 1.2F),
                PartPose.offsetAndRotation(0F, -9F, -6F, -0.6F, 0F, 0F));
        p_body.addOrReplaceChild("spine3", CubeListBuilder.create()
                        .texOffs(157, 79).mirror(false).addBox(-0.8F, -5F, -0.8F, 1.6F, 5F, 1.6F)
                        .texOffs(207, 89).mirror(false).addBox(-0.48F, -6.6F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(0F, -6F, 0F, -0.7F, 0F, 0F));
        p_body.addOrReplaceChild("spine4", CubeListBuilder.create()
                        .texOffs(197, 79).mirror(false).addBox(-0.8F, -4F, -0.8F, 1.6F, 4F, 1.6F)
                        .texOffs(212, 89).mirror(false).addBox(-0.48F, -5.6F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(0F, -6F, 6F, -0.8F, 0F, 0F));
        p_body.addOrReplaceChild("left_flank_thorn0", CubeListBuilder.create()
                        .texOffs(166, 79).mirror(false).addBox(-0.8F, -4.5F, -0.8F, 1.6F, 4.5F, 1.6F)
                        .texOffs(217, 89).mirror(false).addBox(-0.48F, -6.1F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(6.8F, -3F, -9F, 0F, 0F, 1.15F));
        p_body.addOrReplaceChild("left_flank_thorn1", CubeListBuilder.create()
                        .texOffs(206, 79).mirror(false).addBox(-0.7F, -3.5F, -0.7F, 1.4F, 3.5F, 1.4F)
                        .texOffs(222, 89).mirror(false).addBox(-0.42F, -5.1F, -0.42F, 0.84F, 1.8F, 0.84F),
                PartPose.offsetAndRotation(6.2F, -2F, 11F, -0.3F, 0F, 1.25F));
        p_body.addOrReplaceChild("right_flank_thorn0", CubeListBuilder.create()
                        .texOffs(175, 79).mirror(false).addBox(-0.8F, -4.5F, -0.8F, 1.6F, 4.5F, 1.6F)
                        .texOffs(227, 89).mirror(false).addBox(-0.48F, -6.1F, -0.48F, 0.96F, 1.8F, 0.96F),
                PartPose.offsetAndRotation(-6.8F, -3F, -9F, 0F, 0F, -1.15F));
        p_body.addOrReplaceChild("right_flank_thorn1", CubeListBuilder.create()
                        .texOffs(215, 79).mirror(false).addBox(-0.7F, -3.5F, -0.7F, 1.4F, 3.5F, 1.4F)
                        .texOffs(232, 89).mirror(false).addBox(-0.42F, -5.1F, -0.42F, 0.84F, 1.8F, 0.84F),
                PartPose.offsetAndRotation(-6.2F, -2F, 11F, -0.3F, 0F, -1.25F));
        PartDefinition p_neck = p_body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(68, 30).mirror(false).addBox(-5F, -5F, -8F, 10F, 10F, 9F)
                        .texOffs(77, 51).mirror(false).addBox(-6.5F, -6.5F, -6F, 13F, 7F, 7F)
                        .texOffs(212, 30).mirror(false).addBox(-5.6F, -5.4F, -4.8F, 11.2F, 11.2F, 2.4F)
                        .texOffs(224, 79).mirror(false).addBox(-1.5F, 5.6F, -5F, 3F, 2.4F, 2.8F),
                PartPose.offsetAndRotation(0F, -2.5F, -15F, -0.35F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(171, 0).mirror(false).addBox(-6F, -5.5F, -10F, 12F, 10F, 10F)
                        .texOffs(0, 51).mirror(false).addBox(-3.6F, -2F, -18.5F, 7.2F, 5.5F, 9F)
                        .texOffs(158, 89).mirror(false).addBox(-1.6F, -2.4F, -19F, 3.2F, 2F, 1.4F)
                        .texOffs(237, 89).mirror(false).addBox(-3.3F, 3.2F, -18F, 1F, 1.6F, 1F)
                        .texOffs(242, 89).mirror().addBox(2.3F, 3.2F, -18F, 1F, 1.6F, 1F)
                        .texOffs(0, 89).mirror(false).addBox(-3.2F, 3.2F, -15F, 6.4F, 0.8F, 4.5F)
                        .texOffs(25, 89).mirror(false).addBox(-6.05F, -3.6F, -9.6F, 0.3F, 1.4F, 2.6F)
                        .texOffs(171, 89).mirror().addBox(5.75F, -4.2F, -10.2F, 0.3F, 2.6F, 0.9F)
                        .texOffs(176, 89).mirror().addBox(5.75F, -3.4F, -9.4F, 0.3F, 0.8F, 2.6F)
                        .texOffs(112, 67).mirror(false).addBox(-0.4F, -5.65F, -10F, 0.8F, 0.3F, 8F),
                PartPose.offsetAndRotation(0F, -0.5F, -7F, 0.35F, 0F, 0F));
        p_head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                        .texOffs(185, 89).mirror().addBox(-1.8F, -1F, -0.4F, 3.6F, 2.2F, 0.8F)
                        .texOffs(64, 96).mirror(false).addBox(-1.25F, -0.1F, -0.65F, 2.5F, 0.7F, 0.4F),
                PartPose.offsetAndRotation(3.7F, -2.9F, -10F, 0F, -0.3F, -0.28F));
        p_head.addOrReplaceChild("left_brow", CubeListBuilder.create()
                        .texOffs(34, 89).mirror().addBox(-2.8F, -0.9F, -1F, 5.2F, 1.5F, 2.2F),
                PartPose.offsetAndRotation(3.4F, -4.3F, -10.4F, 0.1F, -0.2F, -0.34F));
        p_head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                        .texOffs(196, 89).mirror(false).addBox(-1.8F, -1F, -0.4F, 3.6F, 2.2F, 0.8F)
                        .texOffs(247, 89).mirror(false).addBox(-1.35F, -0.5F, -0.7F, 2.7F, 1.3F, 0.5F)
                        .texOffs(0, 96).mirror(false).addBox(-0.1F, -0.5F, -0.8F, 0.4F, 1.3F, 0.3F),
                PartPose.offsetAndRotation(-3.7F, -2.9F, -10F, 0F, 0.3F, 0.28F));
        p_head.addOrReplaceChild("right_brow", CubeListBuilder.create()
                        .texOffs(53, 89).mirror(false).addBox(-2.8F, -0.9F, -1F, 5.2F, 1.5F, 2.2F),
                PartPose.offsetAndRotation(-3.4F, -4.3F, -10.4F, 0.1F, 0.2F, 0.34F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(131, 67).mirror(false).addBox(-1.8F, -6F, -1.2F, 3.6F, 6F, 2.4F)
                        .texOffs(72, 89).mirror(false).addBox(-1F, -5F, -1.35F, 2F, 4F, 0.3F),
                PartPose.offsetAndRotation(3.6F, -5F, -3F, -0.15F, 0F, 0.2F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(146, 67).mirror().addBox(-1.8F, -6F, -1.2F, 3.6F, 6F, 2.4F)
                        .texOffs(79, 89).mirror().addBox(-1F, -5F, -1.35F, 2F, 4F, 0.3F),
                PartPose.offsetAndRotation(-3.6F, -5F, -3F, -0.15F, 0F, -0.2F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(208, 51).mirror(false).addBox(-3.2F, 0F, -8.8F, 6.4F, 2.6F, 9F)
                        .texOffs(161, 67).mirror(false).addBox(-2.7F, -0.3F, -8.4F, 5.4F, 0.4F, 8F)
                        .texOffs(5, 96).mirror(false).addBox(-2.9F, -1.5F, -8.4F, 1F, 1.5F, 1F)
                        .texOffs(10, 96).mirror().addBox(1.9F, -1.5F, -8.4F, 1F, 1.5F, 1F),
                PartPose.offsetAndRotation(0F, 3.4F, -9.5F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(216, 0).mirror(false).addBox(-2.8F, -2F, -3.2F, 5.6F, 12.5F, 6.4F),
                PartPose.offsetAndRotation(5F, 1F, -10F, 0.38F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(35, 51).mirror(false).addBox(-2.2F, -0.5F, -2.2F, 4.4F, 10F, 4.4F)
                        .texOffs(190, 67).mirror(false).addBox(-2.8F, 2.2F, -2.8F, 5.6F, 3F, 5.6F)
                        .texOffs(15, 96).mirror(false).addBox(-0.7F, 3F, -3.3F, 1.4F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 10F, 0.3F, -0.62F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_paw", CubeListBuilder.create()
                        .texOffs(215, 67).mirror(false).addBox(-2.8F, 0F, -4.2F, 5.6F, 2.5F, 6F)
                        .texOffs(22, 96).mirror(false).addBox(-2.4F, 1.4F, -5F, 1F, 1.1F, 1F)
                        .texOffs(27, 96).mirror(false).addBox(-0.5F, 1.4F, -5F, 1F, 1.1F, 1F)
                        .texOffs(32, 96).mirror(false).addBox(1.4F, 1.4F, -5F, 1F, 1.1F, 1F),
                PartPose.offsetAndRotation(0F, 9.5F, 0F, 0.24F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_chain_stub", CubeListBuilder.create()
                        .texOffs(86, 89).mirror(false).addBox(-0.8F, 0F, -0.8F, 1.6F, 2.6F, 1.6F)
                        .texOffs(95, 89).mirror(false).addBox(-0.6F, 2.4F, -0.6F, 1.2F, 2.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 5.2F, -2.8F, 0.2F, 0F, 0F));
        PartDefinition p_left_leg = p_body.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(107, 30).mirror(false).addBox(-3F, -2F, -3.5F, 6F, 11F, 7F),
                PartPose.offsetAndRotation(4.8F, 1F, 12F, -0.42F, 0F, 0F));
        PartDefinition p_left_shank = p_left_leg.addOrReplaceChild("left_shank", CubeListBuilder.create()
                        .texOffs(147, 51).mirror(false).addBox(-2F, -0.5F, -2F, 4F, 9F, 4F),
                PartPose.offsetAndRotation(0F, 8.6F, 0F, 0.95F, 0F, 0F));
        p_left_shank.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(240, 67).mirror(false).addBox(-1.7F, -1F, -1.4F, 3.4F, 5.6F, 2.8F)
                        .texOffs(0, 79).mirror(false).addBox(-2.6F, 4.2F, -3.8F, 5.2F, 2.8F, 5.5F)
                        .texOffs(73, 96).mirror(false).addBox(-2.2F, 6F, -4.5F, 1F, 1F, 1F)
                        .texOffs(78, 96).mirror(false).addBox(1.2F, 6F, -4.5F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 7.6F, 0F, -0.53F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 30).mirror().addBox(-2.8F, -2F, -3.2F, 5.6F, 12.5F, 6.4F),
                PartPose.offsetAndRotation(-5F, 1F, -10F, 0.38F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(56, 51).mirror().addBox(-2.2F, -0.5F, -2.2F, 4.4F, 10F, 4.4F)
                        .texOffs(25, 79).mirror().addBox(-2.8F, 2.2F, -2.8F, 5.6F, 3F, 5.6F)
                        .texOffs(37, 96).mirror().addBox(-0.7F, 3F, -3.3F, 1.4F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 10F, 0.3F, -0.62F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_paw", CubeListBuilder.create()
                        .texOffs(50, 79).mirror().addBox(-2.8F, 0F, -4.2F, 5.6F, 2.5F, 6F)
                        .texOffs(44, 96).mirror().addBox(-2.4F, 1.4F, -5F, 1F, 1.1F, 1F)
                        .texOffs(49, 96).mirror().addBox(-0.5F, 1.4F, -5F, 1F, 1.1F, 1F)
                        .texOffs(54, 96).mirror().addBox(1.4F, 1.4F, -5F, 1F, 1.1F, 1F),
                PartPose.offsetAndRotation(0F, 9.5F, 0F, 0.24F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_chain_stub", CubeListBuilder.create()
                        .texOffs(104, 89).mirror().addBox(-0.8F, 0F, -0.8F, 1.6F, 2.6F, 1.6F)
                        .texOffs(113, 89).mirror().addBox(-0.6F, 2.4F, -0.6F, 1.2F, 2.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 5.2F, -2.8F, 0.2F, 0F, 0F));
        PartDefinition p_right_leg = p_body.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(134, 30).mirror().addBox(-3F, -2F, -3.5F, 6F, 11F, 7F),
                PartPose.offsetAndRotation(-4.8F, 1F, 12F, -0.42F, 0F, 0F));
        PartDefinition p_right_shank = p_right_leg.addOrReplaceChild("right_shank", CubeListBuilder.create()
                        .texOffs(164, 51).mirror().addBox(-2F, -0.5F, -2F, 4F, 9F, 4F),
                PartPose.offsetAndRotation(0F, 8.6F, 0F, 0.95F, 0F, 0F));
        p_right_shank.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(75, 79).mirror().addBox(-1.7F, -1F, -1.4F, 3.4F, 5.6F, 2.8F)
                        .texOffs(90, 79).mirror().addBox(-2.6F, 4.2F, -3.8F, 5.2F, 2.8F, 5.5F)
                        .texOffs(83, 96).mirror().addBox(-2.2F, 6F, -4.5F, 1F, 1F, 1F)
                        .texOffs(88, 96).mirror().addBox(1.2F, 6F, -4.5F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 7.6F, 0F, -0.53F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(118, 51).mirror(false).addBox(-2.6F, -2.6F, 0F, 5.2F, 5.2F, 8F),
                PartPose.offsetAndRotation(0F, -3F, 17.5F, -0.75F, 0F, 0F));
        p_tail1.addOrReplaceChild("tail_thorn", CubeListBuilder.create()
                        .texOffs(122, 89).mirror(false).addBox(-0.6F, -2.8F, -0.6F, 1.2F, 2.8F, 1.2F)
                        .texOffs(59, 96).mirror(false).addBox(-0.36F, -4.4F, -0.36F, 0.72F, 1.8F, 0.72F),
                PartPose.offsetAndRotation(0F, -2.4F, 4F, 1F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(181, 51).mirror(false).addBox(-2.3F, -2.3F, 0F, 4.6F, 4.6F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 7.5F, -0.3F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(50, 67).mirror(false).addBox(-1.9F, -1.9F, 0F, 3.8F, 3.8F, 6.5F),
                PartPose.offsetAndRotation(0F, 0F, 7.5F, 0.15F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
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
            lShank.xRot -= Math.max(0F, Mth.sin(w + 2.4F)) * 0.6F * amt;
            rShank.xRot -= Math.max(0F, Mth.sin(w + 2.75F)) * 0.6F * amt;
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
            rShank.xRot -= lift * 0.4F * amt;
            lShank.xRot -= liftB * 0.4F * amt;
            body.y += Math.abs(Mth.sin(w)) * 0.8F * amt;
            body.zRot += Mth.sin(w) * 0.025F * amt;
            neck.xRot += Math.abs(Mth.cos(w)) * 0.05F * amt;
        }
        lPaw.xRot -= (lArm.xRot + lFore.xRot) * 0.5F;              // paws stay flat-ish to the ground
        rPaw.xRot -= (rArm.xRot + rFore.xRot) * 0.5F;
        lStub.xRot -= lArm.xRot + lFore.xRot;                      // broken chain links hang straight down
        rStub.xRot -= rArm.xRot + rFore.xRot;
        lStub.zRot += Mth.sin(age * 0.3F) * 0.08F * (0.3F + amt);
        rStub.zRot -= Mth.sin(age * 0.3F + 1F) * 0.08F * (0.3F + amt);

        // ---- idle: breathing, ear flicks, a heavy tail sway, the head looking about
        float breath = Mth.sin(age * 0.065F);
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
    }
}
