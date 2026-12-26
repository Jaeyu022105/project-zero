package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.trimaw.TrimawEntity;
import com.projectzero.mobs.trimaw.TrimawHead;
import com.projectzero.mobs.trimaw.TrimawRules;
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
 * Trimaw, the three-headed hound (built in {@code tools/mobs/trimaw.py}). A heavy mastiff's walk that breaks into a
 * lumbering gallop for the pounce and the blind charge, three heads that breathe, look about and snarl on their own
 * clocks, keyed poses for every attack in {@code enemy_attacks/trimaw/}, the reel when a head dies (its neck goes
 * limp and stays hanging), the stagger with every jaw on the ground, a flinch and a collapse. Every pose is a target
 * the drawn pose eases toward per entity, so nothing snaps.
 */
public class TrimawModel extends HierarchicalModel<TrimawEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("trimaw"), "main");

    private final ModelPart root, body;
    private final ModelPart[] neck = new ModelPart[3], head = new ModelPart[3], jaw = new ModelPart[3];
    private final ModelPart[] lEar = new ModelPart[3], rEar = new ModelPart[3], drool = new ModelPart[3];
    private final ModelPart lArm, lFore, lPaw, rArm, rFore, rPaw, lLeg, lShank, lFoot, rLeg, rShank, rFoot;
    private final ModelPart tail1, tail2, tail3;

    public TrimawModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        for (int i = 0; i < 3; i++) {
            String k = TrimawHead.byIndex(i).key;
            neck[i] = body.getChild(k + "_neck");
            head[i] = neck[i].getChild(k + "_head");
            jaw[i] = head[i].getChild(k + "_jaw");
            lEar[i] = head[i].getChild(k + "_left_ear");
            rEar[i] = head[i].getChild(k + "_right_ear");
        }
        for (int i = 0; i < 3; i++) drool[i] = jaw[2].getChild("sulfur_drool" + i);
        lArm = body.getChild("left_arm");
        lFore = lArm.getChild("left_forearm");
        lPaw = lFore.getChild("left_paw");
        rArm = body.getChild("right_arm");
        rFore = rArm.getChild("right_forearm");
        rPaw = rFore.getChild("right_paw");
        lLeg = body.getChild("left_leg");
        lShank = lLeg.getChild("left_shank");
        lFoot = lShank.getChild("left_foot");
        rLeg = body.getChild("right_leg");
        rShank = rLeg.getChild("right_shank");
        rFoot = rShank.getChild("right_foot");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/trimaw.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-9F, -7F, -15F, 18F, 15F, 17F)
                        .texOffs(66, 33).mirror(false).addBox(-7.5F, 6.5F, -14F, 15F, 2.6F, 15F)
                        .texOffs(122, 0).mirror(false).addBox(-7F, -5F, 1F, 14F, 12F, 9F)
                        .texOffs(71, 0).mirror(false).addBox(-7.5F, -4.8F, 8F, 15F, 12F, 10F)
                        .texOffs(39, 54).mirror(false).addBox(-9.8F, -8.6F, -13.5F, 19.6F, 5F, 11F)
                        .texOffs(180, 102).mirror(false).addBox(-7.6F, -10.2F, -11.5F, 15.2F, 2.2F, 8F)
                        .texOffs(208, 72).mirror(false).addBox(-9.6F, -3.8F, -11F, 1.2F, 5F, 8F)
                        .texOffs(229, 72).mirror().addBox(8.4F, -3.8F, -11F, 1.2F, 5F, 8F)
                        .texOffs(187, 88).mirror(false).addBox(-6.4F, -6.6F, -1.5F, 12.8F, 3F, 9F)
                        .texOffs(0, 102).mirror(false).addBox(-8F, -6F, 9F, 16F, 3.4F, 7.5F)
                        .texOffs(229, 102).mirror(false).addBox(-9.15F, 2F, -12F, 0.3F, 1F, 10F)
                        .texOffs(97, 115).mirror().addBox(8.85F, 3.2F, -11F, 0.3F, 1F, 9F)
                        .texOffs(206, 138).mirror(false).addBox(-7.65F, 0.6F, 9.5F, 0.3F, 1F, 6F)
                        .texOffs(221, 138).mirror().addBox(7.35F, -0.4F, 9.5F, 0.3F, 1F, 6F)
                        .texOffs(171, 155).mirror(false).addBox(-7.15F, 1.4F, 1.8F, 0.3F, 0.9F, 5F)
                        .texOffs(184, 155).mirror().addBox(6.85F, 2.4F, 1.8F, 0.3F, 0.9F, 5F),
                PartPose.offsetAndRotation(0F, 3F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("chimney0", CubeListBuilder.create()
                        .texOffs(49, 102).mirror(false).addBox(-2.1F, -6F, -2.1F, 4.2F, 7F, 4.2F)
                        .texOffs(0, 138).mirror(false).addBox(-2.6F, -2.7F, -2.6F, 5.2F, 1.4F, 5.2F)
                        .texOffs(158, 163).mirror(false).addBox(-1.5F, -7.6F, -1.5F, 3F, 1.8F, 3F)
                        .texOffs(148, 176).mirror(false).addBox(-1F, -7.75F, -1F, 2F, 0.4F, 2F),
                PartPose.offsetAndRotation(-3.6F, -9.8F, -8.5F, -0.18F, 0F, -0.22F));
        p_body.addOrReplaceChild("chimney1", CubeListBuilder.create()
                        .texOffs(118, 115).mirror(false).addBox(-1.9F, -5F, -1.9F, 3.8F, 6F, 3.8F)
                        .texOffs(236, 138).mirror(false).addBox(-2.4F, -2.25F, -2.4F, 4.8F, 1.4F, 4.8F)
                        .texOffs(171, 163).mirror(false).addBox(-1.3F, -6.6F, -1.3F, 2.6F, 1.8F, 2.6F)
                        .texOffs(157, 176).mirror(false).addBox(-0.8F, -6.75F, -0.8F, 1.6F, 0.4F, 1.6F),
                PartPose.offsetAndRotation(3.8F, -9.8F, -7F, -0.18F, 0F, 0.26F));
        p_body.addOrReplaceChild("chimney2", CubeListBuilder.create()
                        .texOffs(0, 88).mirror(false).addBox(-2.2F, -7F, -2.2F, 4.4F, 8F, 4.4F)
                        .texOffs(25, 138).mirror(false).addBox(-2.7F, -3.15F, -2.7F, 5.4F, 1.4F, 5.4F)
                        .texOffs(197, 155).mirror(false).addBox(-1.6F, -8.6F, -1.6F, 3.2F, 1.8F, 3.2F)
                        .texOffs(233, 170).mirror(false).addBox(-1.1F, -8.75F, -1.1F, 2.2F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(0.4F, -9.6F, -4.4F, -0.18F, 0F, 0.04F));
        p_body.addOrReplaceChild("chimney3", CubeListBuilder.create()
                        .texOffs(135, 115).mirror(false).addBox(-1.7F, -4.2F, -1.7F, 3.4F, 5.2F, 3.4F)
                        .texOffs(0, 147).mirror(false).addBox(-2.2F, -1.89F, -2.2F, 4.4F, 1.4F, 4.4F)
                        .texOffs(184, 163).mirror(false).addBox(-1.1F, -5.8F, -1.1F, 2.2F, 1.8F, 2.2F)
                        .texOffs(166, 176).mirror(false).addBox(-0.6F, -5.95F, -0.6F, 1.2F, 0.4F, 1.2F),
                PartPose.offsetAndRotation(-2.8F, -6.2F, 3F, -0.18F, 0F, -0.25F));
        p_body.addOrReplaceChild("chimney4", CubeListBuilder.create()
                        .texOffs(130, 127).mirror(false).addBox(-1.6F, -3.8F, -1.6F, 3.2F, 4.8F, 3.2F)
                        .texOffs(21, 147).mirror(false).addBox(-2.1F, -1.71F, -2.1F, 4.2F, 1.4F, 4.2F)
                        .texOffs(246, 170).mirror(false).addBox(-1F, -5.4F, -1F, 2F, 1.8F, 2F)
                        .texOffs(80, 181).mirror(false).addBox(-0.5F, -5.55F, -0.5F, 1F, 0.4F, 1F),
                PartPose.offsetAndRotation(2.6F, -5.8F, 11.5F, -0.18F, 0F, 0.2F));
        p_body.addOrReplaceChild("spine0", CubeListBuilder.create()
                        .texOffs(50, 138).mirror(false).addBox(-1.2F, -3.3F, -1.2F, 2.4F, 4.3F, 2.4F)
                        .texOffs(197, 163).mirror(false).addBox(-0.7F, -5.5F, -0.7F, 1.4F, 2.75F, 1.4F),
                PartPose.offsetAndRotation(-8.6F, -6.5F, -11F, -0.35F, 0F, -0.85F));
        p_body.addOrReplaceChild("spine1", CubeListBuilder.create()
                        .texOffs(63, 138).mirror(false).addBox(-1.2F, -3.3F, -1.2F, 2.4F, 4.3F, 2.4F)
                        .texOffs(206, 163).mirror(false).addBox(-0.7F, -5.5F, -0.7F, 1.4F, 2.75F, 1.4F),
                PartPose.offsetAndRotation(8.6F, -6.5F, -11F, -0.35F, 0F, 0.85F));
        p_body.addOrReplaceChild("spine2", CubeListBuilder.create()
                        .texOffs(42, 147).mirror(false).addBox(-1.2F, -2.7F, -1.2F, 2.4F, 3.7F, 2.4F)
                        .texOffs(215, 163).mirror(false).addBox(-0.7F, -4.5F, -0.7F, 1.4F, 2.25F, 1.4F),
                PartPose.offsetAndRotation(-9F, -5.5F, -6F, -0.6F, 0F, -1.1F));
        p_body.addOrReplaceChild("spine3", CubeListBuilder.create()
                        .texOffs(55, 147).mirror(false).addBox(-1.2F, -2.7F, -1.2F, 2.4F, 3.7F, 2.4F)
                        .texOffs(224, 163).mirror(false).addBox(-0.7F, -4.5F, -0.7F, 1.4F, 2.25F, 1.4F),
                PartPose.offsetAndRotation(9F, -5.5F, -6F, -0.6F, 0F, 1.1F));
        p_body.addOrReplaceChild("spine4", CubeListBuilder.create()
                        .texOffs(68, 147).mirror(false).addBox(-1.2F, -2.7F, -1.2F, 2.4F, 3.7F, 2.4F)
                        .texOffs(233, 163).mirror(false).addBox(-0.7F, -4.5F, -0.7F, 1.4F, 2.25F, 1.4F),
                PartPose.offsetAndRotation(-6.4F, -8F, -12.5F, 0.1F, 0F, -0.6F));
        p_body.addOrReplaceChild("spine5", CubeListBuilder.create()
                        .texOffs(81, 147).mirror(false).addBox(-1.2F, -2.7F, -1.2F, 2.4F, 3.7F, 2.4F)
                        .texOffs(242, 163).mirror(false).addBox(-0.7F, -4.5F, -0.7F, 1.4F, 2.25F, 1.4F),
                PartPose.offsetAndRotation(6.4F, -8F, -12.5F, 0.1F, 0F, 0.6F));
        PartDefinition p_flame_neck = p_body.addOrReplaceChild("flame_neck", CubeListBuilder.create()
                        .texOffs(201, 33).mirror(false).addBox(-4.1F, -4.1F, -6F, 8.2F, 8.4F, 8F)
                        .texOffs(102, 54).mirror(false).addBox(-3.5F, -3.5F, -12F, 7F, 7.2F, 8F)
                        .texOffs(76, 138).mirror(false).addBox(-3.4F, -5F, -5.5F, 6.8F, 1.6F, 6F)
                        .texOffs(214, 155).mirror(false).addBox(-2.6F, -4.3F, -10.5F, 5.2F, 1.4F, 4F)
                        .texOffs(235, 155).mirror(false).addBox(-3.65F, -0.6F, -11F, 0.3F, 0.9F, 5F)
                        .texOffs(0, 163).mirror().addBox(3.35F, 0.6F, -10.5F, 0.3F, 0.9F, 5F),
                PartPose.offsetAndRotation(6.8F, -0.5F, -12.5F, 0.24F, -0.66F, 0F));
        PartDefinition p_flame_head = p_flame_neck.addOrReplaceChild("flame_head", CubeListBuilder.create()
                        .texOffs(133, 54).mirror(false).addBox(-4F, -3.8F, -7.5F, 8F, 7.6F, 7.5F)
                        .texOffs(21, 88).mirror(false).addBox(-2.7F, -2.2F, -14.5F, 5.4F, 4.4F, 7.5F)
                        .texOffs(0, 176).mirror(false).addBox(-1.404F, -2.55F, -15F, 2.808F, 1.5F, 1.2F)
                        .texOffs(0, 170).mirror(false).addBox(-2.5F, 2F, -14.1F, 1.1F, 2.4F, 1.1F)
                        .texOffs(94, 147).mirror(false).addBox(-2.65F, 2.1F, -12.6F, 0.6F, 2F, 4.9F)
                        .texOffs(9, 170).mirror(false).addBox(-4.15F, -1.52F, -6.8F, 0.3F, 1.3F, 2.4F)
                        .texOffs(175, 176).mirror(false).addBox(-3.5F, -1.52F, -7.65F, 1.6F, 1.2F, 0.3F)
                        .texOffs(18, 170).mirror().addBox(1.4F, 2F, -14.1F, 1.1F, 2.4F, 1.1F)
                        .texOffs(107, 147).mirror().addBox(2.05F, 2.1F, -12.6F, 0.6F, 2F, 4.9F)
                        .texOffs(27, 170).mirror().addBox(3.85F, -1.52F, -6.8F, 0.3F, 1.3F, 2.4F)
                        .texOffs(182, 176).mirror().addBox(1.9F, -1.52F, -7.65F, 1.6F, 1.2F, 0.3F)
                        .texOffs(120, 147).mirror(false).addBox(-3.4F, -4.7F, -7.8F, 6.8F, 1.4F, 5F)
                        .texOffs(103, 138).mirror(false).addBox(-0.45F, -1.75F, -14.2F, 0.9F, 0.35F, 7F),
                PartPose.offsetAndRotation(0F, -0.4F, -11F, -0.06F, 0.36F, 0F));
        p_flame_head.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(36, 170).mirror(false).addBox(-0.29F, 0F, -1.34F, 0.58F, 1.58F, 2.68F),
                PartPose.offsetAndRotation(-4F, -1.66F, -5.6F, 0F, 0F, 0F));
        p_flame_head.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(189, 176).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.48F, 0.58F),
                PartPose.offsetAndRotation(-2.7F, -1.66F, -7.5F, 0F, 0F, 0F));
        p_flame_head.addOrReplaceChild("flame_right_brow", CubeListBuilder.create()
                        .texOffs(145, 147).mirror().addBox(-0.9F, -1F, -1.2F, 3.5F, 1.4F, 4.6F),
                PartPose.offsetAndRotation(-3.6F, -2.02F, -7.3F, 0.35F, 0F, 0.35F));
        p_flame_head.addOrReplaceChild("blink2", CubeListBuilder.create()
                        .texOffs(45, 170).mirror(false).addBox(-0.29F, 0F, -1.34F, 0.58F, 1.58F, 2.68F),
                PartPose.offsetAndRotation(4F, -1.66F, -5.6F, 0F, 0F, 0F));
        p_flame_head.addOrReplaceChild("blink3", CubeListBuilder.create()
                        .texOffs(196, 176).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.48F, 0.58F),
                PartPose.offsetAndRotation(2.7F, -1.66F, -7.5F, 0F, 0F, 0F));
        p_flame_head.addOrReplaceChild("flame_left_brow", CubeListBuilder.create()
                        .texOffs(164, 147).mirror(false).addBox(-2.6F, -1F, -1.2F, 3.5F, 1.4F, 4.6F),
                PartPose.offsetAndRotation(3.6F, -2.02F, -7.3F, 0.35F, 0F, -0.35F));
        p_flame_head.addOrReplaceChild("flame_jaw", CubeListBuilder.create()
                        .texOffs(70, 102).mirror(false).addBox(-2.4F, 0F, -8.1F, 4.8F, 2.4F, 8.7F)
                        .texOffs(147, 127).mirror(false).addBox(-1.9F, -0.25F, -7.6F, 3.8F, 0.4F, 7.5F)
                        .texOffs(203, 176).mirror(false).addBox(-1.85F, -1.7F, -7.9F, 0.9F, 1.8F, 0.9F)
                        .texOffs(208, 176).mirror().addBox(0.95F, -1.7F, -7.9F, 0.9F, 1.8F, 0.9F)
                        .texOffs(13, 163).mirror(false).addBox(-2.85F, 0.6F, -6.5F, 0.3F, 0.8F, 5F)
                        .texOffs(26, 163).mirror().addBox(2.55F, 0.6F, -6.5F, 0.3F, 0.8F, 5F),
                PartPose.offsetAndRotation(0F, 2.5F, -5.9F, 0.06F, 0F, 0F));
        PartDefinition p_flame_left_horn = p_flame_head.addOrReplaceChild("flame_left_horn", CubeListBuilder.create()
                        .texOffs(172, 127).mirror(false).addBox(-1.2F, -1.2F, 0F, 2.4F, 2.4F, 6F),
                PartPose.offsetAndRotation(3.2F, -3.2F, -2.5F, 0F, 0.42F, 0.12F));
        p_flame_left_horn.addOrReplaceChild("flame_left_horn_tip", CubeListBuilder.create()
                        .texOffs(183, 147).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 5F)
                        .texOffs(213, 176).mirror(false).addBox(-0.45F, -0.45F, 4.6F, 0.9F, 0.9F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, 0.5F, 0F, 0F));
        PartDefinition p_flame_right_horn = p_flame_head.addOrReplaceChild("flame_right_horn", CubeListBuilder.create()
                        .texOffs(191, 127).mirror().addBox(-1.2F, -1.2F, 0F, 2.4F, 2.4F, 6F),
                PartPose.offsetAndRotation(-3.2F, -3.2F, -2.5F, 0F, -0.42F, -0.12F));
        p_flame_right_horn.addOrReplaceChild("flame_right_horn_tip", CubeListBuilder.create()
                        .texOffs(198, 147).mirror().addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 5F)
                        .texOffs(220, 176).mirror().addBox(-0.45F, -0.45F, 4.6F, 0.9F, 0.9F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, 0.5F, 0F, 0F));
        p_flame_head.addOrReplaceChild("flame_crest0", CubeListBuilder.create()
                        .texOffs(54, 170).mirror(false).addBox(-0.7F, -2.6F, -0.7F, 1.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(0F, -4.2F, -5.5F, -0.5F, 0F, 0F));
        p_flame_head.addOrReplaceChild("flame_crest1", CubeListBuilder.create()
                        .texOffs(39, 163).mirror(false).addBox(-0.7F, -3.6F, -0.7F, 1.4F, 3.6F, 1.4F),
                PartPose.offsetAndRotation(0F, -4.2F, -2.6F, -0.65F, 0F, 0F));
        p_flame_head.addOrReplaceChild("flame_crest2", CubeListBuilder.create()
                        .texOffs(63, 170).mirror(false).addBox(-0.7F, -3F, -0.7F, 1.4F, 3F, 1.4F),
                PartPose.offsetAndRotation(0F, -4.2F, 0.2F, -0.8F, 0F, 0F));
        p_flame_head.addOrReplaceChild("flame_left_ear", CubeListBuilder.create()
                        .texOffs(48, 163).mirror(false).addBox(-1.3F, -3.6F, -0.6F, 2.6F, 4F, 1.2F),
                PartPose.offsetAndRotation(3.9F, -1.8F, -1.2F, 0.35F, 0F, 1.25F));
        p_flame_head.addOrReplaceChild("flame_right_ear", CubeListBuilder.create()
                        .texOffs(59, 163).mirror().addBox(-1.3F, -3.6F, -0.6F, 2.6F, 4F, 1.2F),
                PartPose.offsetAndRotation(-3.9F, -1.8F, -1.2F, 0.35F, 0F, -1.25F));
        PartDefinition p_steam_neck = p_body.addOrReplaceChild("steam_neck", CubeListBuilder.create()
                        .texOffs(127, 33).mirror(false).addBox(-5F, -4.8F, -5F, 10F, 10F, 8F)
                        .texOffs(164, 33).mirror(false).addBox(-4.3F, -4.3F, -12F, 8.6F, 8.8F, 9F)
                        .texOffs(99, 102).mirror(false).addBox(-4.9F, -5.3F, -8.5F, 9.8F, 3F, 8.5F)
                        .texOffs(152, 115).mirror(false).addBox(-5F, -1.8F, -6F, 1F, 5F, 5F)
                        .texOffs(165, 115).mirror().addBox(4F, -1.8F, -6F, 1F, 5F, 5F),
                PartPose.offsetAndRotation(0F, -4.6F, -14F, -0.16F, 0F, 0F));
        PartDefinition p_steam_head = p_steam_neck.addOrReplaceChild("steam_head", CubeListBuilder.create()
                        .texOffs(0, 54).mirror(false).addBox(-5.2F, -4.5F, -8F, 10.4F, 9F, 8F)
                        .texOffs(50, 88).mirror(false).addBox(-3.8F, -2.5F, -14F, 7.6F, 5.4F, 6.5F)
                        .texOffs(11, 176).mirror(false).addBox(-1.976F, -2.85F, -14.5F, 3.952F, 1.5F, 1.2F)
                        .texOffs(72, 170).mirror(false).addBox(-3.6F, 2.7F, -13.6F, 1.1F, 2.4F, 1.1F)
                        .texOffs(70, 163).mirror(false).addBox(-3.75F, 2.8F, -12.1F, 0.6F, 2F, 3.9F)
                        .texOffs(81, 170).mirror(false).addBox(-5.35F, -1.8F, -7.3F, 0.3F, 1.3F, 2.4F)
                        .texOffs(227, 176).mirror(false).addBox(-4.7F, -1.8F, -8.15F, 1.6F, 1.2F, 0.3F)
                        .texOffs(90, 170).mirror().addBox(2.5F, 2.7F, -13.6F, 1.1F, 2.4F, 1.1F)
                        .texOffs(81, 163).mirror().addBox(3.15F, 2.8F, -12.1F, 0.6F, 2F, 3.9F)
                        .texOffs(99, 170).mirror().addBox(5.05F, -1.8F, -7.3F, 0.3F, 1.3F, 2.4F)
                        .texOffs(234, 176).mirror().addBox(3.1F, -1.8F, -8.15F, 1.6F, 1.2F, 0.3F)
                        .texOffs(178, 115).mirror(false).addBox(-5.6F, -5.6F, -8.6F, 11.2F, 2.6F, 7F)
                        .texOffs(120, 138).mirror(false).addBox(-3.2F, -3.3F, -13.5F, 6.4F, 1.2F, 6F)
                        .texOffs(217, 115).mirror(false).addBox(-5.9F, -1F, -5F, 1.2F, 5F, 4.5F)
                        .texOffs(232, 115).mirror().addBox(4.7F, -1F, -5F, 1.2F, 5F, 4.5F),
                PartPose.offsetAndRotation(0F, -0.4F, -11F, 0.28F, 0F, 0F));
        p_steam_head.addOrReplaceChild("blink4", CubeListBuilder.create()
                        .texOffs(108, 170).mirror(false).addBox(-0.29F, 0F, -1.34F, 0.58F, 1.58F, 2.68F),
                PartPose.offsetAndRotation(-5.2F, -1.94F, -6.1F, 0F, 0F, 0F));
        p_steam_head.addOrReplaceChild("blink5", CubeListBuilder.create()
                        .texOffs(241, 176).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.48F, 0.58F),
                PartPose.offsetAndRotation(-3.9F, -1.94F, -8F, 0F, 0F, 0F));
        p_steam_head.addOrReplaceChild("steam_right_brow", CubeListBuilder.create()
                        .texOffs(213, 147).mirror().addBox(-0.9F, -1F, -1.2F, 3.5F, 1.4F, 4.6F),
                PartPose.offsetAndRotation(-4.8F, -2.3F, -7.8F, 0.35F, 0F, 0.35F));
        p_steam_head.addOrReplaceChild("blink6", CubeListBuilder.create()
                        .texOffs(117, 170).mirror(false).addBox(-0.29F, 0F, -1.34F, 0.58F, 1.58F, 2.68F),
                PartPose.offsetAndRotation(5.2F, -1.94F, -6.1F, 0F, 0F, 0F));
        p_steam_head.addOrReplaceChild("blink7", CubeListBuilder.create()
                        .texOffs(248, 176).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.48F, 0.58F),
                PartPose.offsetAndRotation(3.9F, -1.94F, -8F, 0F, 0F, 0F));
        p_steam_head.addOrReplaceChild("steam_left_brow", CubeListBuilder.create()
                        .texOffs(232, 147).mirror(false).addBox(-2.6F, -1F, -1.2F, 3.5F, 1.4F, 4.6F),
                PartPose.offsetAndRotation(4.8F, -2.3F, -7.8F, 0.35F, 0F, -0.35F));
        p_steam_head.addOrReplaceChild("steam_jaw", CubeListBuilder.create()
                        .texOffs(0, 115).mirror(false).addBox(-3.5F, 0F, -7.1F, 7F, 2.4F, 7.7F)
                        .texOffs(147, 138).mirror(false).addBox(-3F, -0.25F, -6.6F, 6F, 0.4F, 6.5F)
                        .texOffs(0, 181).mirror(false).addBox(-2.95F, -1.7F, -6.9F, 0.9F, 1.8F, 0.9F)
                        .texOffs(5, 181).mirror().addBox(2.05F, -1.7F, -6.9F, 0.9F, 1.8F, 0.9F)
                        .texOffs(0, 127).mirror(false).addBox(-4.5F, -0.4F, -5F, 1.2F, 3.4F, 5.5F)
                        .texOffs(17, 127).mirror().addBox(3.3F, -0.4F, -5F, 1.2F, 3.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 3.2F, -6.4F, 0.06F, 0F, 0F));
        p_steam_head.addOrReplaceChild("steam_vent0", CubeListBuilder.create()
                        .texOffs(92, 163).mirror(false).addBox(-1.3F, -2.4F, -1.3F, 2.6F, 2.4F, 2.6F)
                        .texOffs(10, 181).mirror(false).addBox(-0.75F, -2.55F, -0.75F, 1.5F, 0.4F, 1.5F),
                PartPose.offsetAndRotation(0F, -5.4F, -5.6F, -0.2F, 0F, 0F));
        p_steam_head.addOrReplaceChild("steam_vent1", CubeListBuilder.create()
                        .texOffs(126, 170).mirror(false).addBox(-1.3F, -1.8F, -1.3F, 2.6F, 1.8F, 2.6F)
                        .texOffs(19, 181).mirror(false).addBox(-0.75F, -1.95F, -0.75F, 1.5F, 0.4F, 1.5F),
                PartPose.offsetAndRotation(-3F, -5.4F, -3.4F, -0.2F, 0F, -0.15F));
        p_steam_head.addOrReplaceChild("steam_vent2", CubeListBuilder.create()
                        .texOffs(139, 170).mirror(false).addBox(-1.3F, -1.8F, -1.3F, 2.6F, 1.8F, 2.6F)
                        .texOffs(28, 181).mirror(false).addBox(-0.75F, -1.95F, -0.75F, 1.5F, 0.4F, 1.5F),
                PartPose.offsetAndRotation(3F, -5.4F, -3.4F, -0.2F, 0F, 0.15F));
        p_steam_head.addOrReplaceChild("steam_left_ear", CubeListBuilder.create()
                        .texOffs(105, 163).mirror(false).addBox(-1.3F, -3.6F, -0.6F, 2.6F, 4F, 1.2F),
                PartPose.offsetAndRotation(5F, -3F, -0.8F, 0.35F, 0F, 1.1F));
        p_steam_head.addOrReplaceChild("steam_right_ear", CubeListBuilder.create()
                        .texOffs(116, 163).mirror().addBox(-1.3F, -3.6F, -0.6F, 2.6F, 4F, 1.2F),
                PartPose.offsetAndRotation(-5F, -3F, -0.8F, 0.35F, 0F, -1.1F));
        PartDefinition p_sulfur_neck = p_body.addOrReplaceChild("sulfur_neck", CubeListBuilder.create()
                        .texOffs(166, 54).mirror(false).addBox(-3.8F, -3.9F, -6F, 7.6F, 7.8F, 8F)
                        .texOffs(199, 54).mirror(false).addBox(-3.1F, -3.3F, -13F, 6.2F, 6.6F, 9F)
                        .texOffs(0, 155).mirror(false).addBox(-3.2F, -4.8F, -5.5F, 6.4F, 1.8F, 5F)
                        .texOffs(25, 155).mirror(false).addBox(-3.5F, -3.8F, -11F, 3.6F, 2.6F, 4F)
                        .texOffs(42, 155).mirror(false).addBox(-2.6F, 2.8F, -9F, 5.2F, 1.2F, 5F),
                PartPose.offsetAndRotation(-6.8F, -0.5F, -12.5F, 0.3F, 0.7F, 0F));
        PartDefinition p_sulfur_head = p_sulfur_neck.addOrReplaceChild("sulfur_head", CubeListBuilder.create()
                        .texOffs(100, 72).mirror(false).addBox(-3.5F, -3.4F, -7F, 7F, 6.8F, 7F)
                        .texOffs(81, 88).mirror(false).addBox(-2.1F, -1.8F, -15.5F, 4.2F, 3.6F, 9F)
                        .texOffs(24, 176).mirror(false).addBox(-1.092F, -2.15F, -16F, 2.184F, 1.5F, 1.2F)
                        .texOffs(152, 170).mirror(false).addBox(-1.9F, 1.6F, -15.1F, 1.1F, 2.4F, 1.1F)
                        .texOffs(210, 127).mirror(false).addBox(-2.05F, 1.7F, -13.6F, 0.6F, 2F, 6.4F)
                        .texOffs(161, 170).mirror(false).addBox(-3.65F, -1.36F, -6.3F, 0.3F, 1.3F, 2.4F)
                        .texOffs(37, 181).mirror(false).addBox(-3F, -1.36F, -7.15F, 1.6F, 1.2F, 0.3F)
                        .texOffs(170, 170).mirror().addBox(0.8F, 1.6F, -15.1F, 1.1F, 2.4F, 1.1F)
                        .texOffs(227, 127).mirror().addBox(1.45F, 1.7F, -13.6F, 0.6F, 2F, 6.4F)
                        .texOffs(179, 170).mirror().addBox(3.35F, -1.36F, -6.3F, 0.3F, 1.3F, 2.4F)
                        .texOffs(44, 181).mirror().addBox(1.4F, -1.36F, -7.15F, 1.6F, 1.2F, 0.3F)
                        .texOffs(174, 138).mirror(false).addBox(-3.8F, -4F, -6.5F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(0F, -0.2F, -12F, -0.14F, -0.38F, 0F));
        p_sulfur_head.addOrReplaceChild("blink8", CubeListBuilder.create()
                        .texOffs(188, 170).mirror(false).addBox(-0.29F, 0F, -1.34F, 0.58F, 1.58F, 2.68F),
                PartPose.offsetAndRotation(-3.5F, -1.5F, -5.1F, 0F, 0F, 0F));
        p_sulfur_head.addOrReplaceChild("blink9", CubeListBuilder.create()
                        .texOffs(51, 181).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.48F, 0.58F),
                PartPose.offsetAndRotation(-2.2F, -1.5F, -7F, 0F, 0F, 0F));
        p_sulfur_head.addOrReplaceChild("sulfur_right_brow", CubeListBuilder.create()
                        .texOffs(65, 155).mirror().addBox(-0.9F, -1F, -1.2F, 3.5F, 1.4F, 4.6F),
                PartPose.offsetAndRotation(-3.1F, -1.86F, -6.8F, 0.35F, 0F, 0.35F));
        p_sulfur_head.addOrReplaceChild("blink10", CubeListBuilder.create()
                        .texOffs(197, 170).mirror(false).addBox(-0.29F, 0F, -1.34F, 0.58F, 1.58F, 2.68F),
                PartPose.offsetAndRotation(3.5F, -1.5F, -5.1F, 0F, 0F, 0F));
        p_sulfur_head.addOrReplaceChild("blink11", CubeListBuilder.create()
                        .texOffs(58, 181).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.48F, 0.58F),
                PartPose.offsetAndRotation(2.2F, -1.5F, -7F, 0F, 0F, 0F));
        p_sulfur_head.addOrReplaceChild("sulfur_left_brow", CubeListBuilder.create()
                        .texOffs(84, 155).mirror(false).addBox(-2.6F, -1F, -1.2F, 3.5F, 1.4F, 4.6F),
                PartPose.offsetAndRotation(3.1F, -1.86F, -6.8F, 0.35F, 0F, -0.35F));
        PartDefinition p_sulfur_jaw = p_sulfur_head.addOrReplaceChild("sulfur_jaw", CubeListBuilder.create()
                        .texOffs(129, 72).mirror(false).addBox(-1.8F, 0F, -9.6F, 3.6F, 2.4F, 10.2F)
                        .texOffs(34, 127).mirror(false).addBox(-1.3F, -0.25F, -9.1F, 2.6F, 0.4F, 9F)
                        .texOffs(65, 181).mirror(false).addBox(-1.25F, -1.7F, -9.4F, 0.9F, 1.8F, 0.9F)
                        .texOffs(70, 181).mirror().addBox(0.35F, -1.7F, -9.4F, 0.9F, 1.8F, 0.9F),
                PartPose.offsetAndRotation(0F, 2.1F, -5.4F, 0.06F, 0F, 0F));
        p_sulfur_jaw.addOrReplaceChild("sulfur_drool0", CubeListBuilder.create()
                        .texOffs(206, 170).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 3.4F, 0.6F),
                PartPose.offsetAndRotation(-1.7F, 1.9F, -8F, 0F, 0F, 0F));
        p_sulfur_jaw.addOrReplaceChild("sulfur_drool1", CubeListBuilder.create()
                        .texOffs(35, 176).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 2.4F, 0.6F),
                PartPose.offsetAndRotation(1.5F, 1.9F, -6.2F, 0F, 0F, 0F));
        p_sulfur_jaw.addOrReplaceChild("sulfur_drool2", CubeListBuilder.create()
                        .texOffs(75, 181).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 2F, 0.6F),
                PartPose.offsetAndRotation(0.3F, 1.9F, -8.6F, 0F, 0F, 0F));
        p_sulfur_head.addOrReplaceChild("sulfur_crystal0", CubeListBuilder.create()
                        .texOffs(197, 138).mirror(false).addBox(-0.95F, -5.5F, -0.95F, 1.9F, 5.5F, 1.9F),
                PartPose.offsetAndRotation(-2.4F, -3.2F, -4.5F, -0.35F, 0F, -0.55F));
        p_sulfur_head.addOrReplaceChild("sulfur_crystal1", CubeListBuilder.create()
                        .texOffs(59, 127).mirror(false).addBox(-1.1F, -7F, -1.1F, 2.2F, 7F, 2.2F),
                PartPose.offsetAndRotation(-0.6F, -3.4F, -2.4F, -0.55F, 0F, -0.1F));
        p_sulfur_head.addOrReplaceChild("sulfur_crystal2", CubeListBuilder.create()
                        .texOffs(103, 155).mirror(false).addBox(-0.85F, -4.6F, -0.85F, 1.7F, 4.6F, 1.7F),
                PartPose.offsetAndRotation(1.6F, -3F, -1.4F, -0.8F, 0F, 0.4F));
        p_sulfur_head.addOrReplaceChild("sulfur_crystal3", CubeListBuilder.create()
                        .texOffs(127, 163).mirror(false).addBox(-0.8F, -4F, -0.8F, 1.6F, 4F, 1.6F),
                PartPose.offsetAndRotation(-3.2F, -1F, -2.6F, -0.5F, 0F, -1.2F));
        p_sulfur_head.addOrReplaceChild("sulfur_left_ear", CubeListBuilder.create()
                        .texOffs(136, 163).mirror(false).addBox(-1.3F, -3.6F, -0.6F, 2.6F, 4F, 1.2F),
                PartPose.offsetAndRotation(3.2F, -2.4F, -0.6F, 0.35F, 0F, 0.9F));
        p_sulfur_head.addOrReplaceChild("sulfur_right_ear", CubeListBuilder.create()
                        .texOffs(147, 163).mirror().addBox(-1.3F, -3.6F, -0.6F, 2.6F, 4F, 1.2F),
                PartPose.offsetAndRotation(-3.2F, -2.4F, -0.6F, 0.35F, 0F, -0.9F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 33).mirror(false).addBox(-3.6F, -3F, -4F, 7.2F, 12F, 8F)
                        .texOffs(110, 88).mirror(false).addBox(-0.8F, -4F, -3.4F, 4.8F, 6F, 6.8F),
                PartPose.offsetAndRotation(7.6F, 1.5F, -8.5F, 0F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(232, 54).mirror(false).addBox(-2.8F, -0.5F, -2.8F, 5.6F, 9F, 5.6F)
                        .texOffs(112, 155).mirror(false).addBox(-3.2F, 1F, -3.3F, 6.4F, 4.4F, 2F),
                PartPose.offsetAndRotation(0F, 8.6F, 0.4F, 0F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_paw", CubeListBuilder.create()
                        .texOffs(31, 115).mirror(false).addBox(-3.7F, 0F, -5F, 7.4F, 2.9F, 8F)
                        .texOffs(40, 176).mirror(false).addBox(-3F, 1.1F, -6.6F, 1.4F, 1.8F, 2F)
                        .texOffs(49, 176).mirror(false).addBox(-0.7F, 1.1F, -6.6F, 1.4F, 1.8F, 2F)
                        .texOffs(58, 176).mirror(false).addBox(1.6F, 1.1F, -6.6F, 1.4F, 1.8F, 2F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_leg = p_body.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(169, 0).mirror(false).addBox(-3.2F, -3F, -4F, 6.4F, 12F, 8.4F)
                        .texOffs(138, 102).mirror(false).addBox(1F, -3.6F, -3.4F, 2.8F, 5F, 6.4F),
                PartPose.offsetAndRotation(6F, 1F, 13F, 0.15F, 0F, 0F));
        PartDefinition p_left_shank = p_left_leg.addOrReplaceChild("left_shank", CubeListBuilder.create()
                        .texOffs(0, 72).mirror(false).addBox(-2.4F, -0.5F, -2.4F, 4.8F, 9.4F, 4.8F),
                PartPose.offsetAndRotation(0F, 8.4F, 1.6F, -0.4F, 0F, 0F));
        p_left_shank.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(72, 127).mirror(false).addBox(-3.2F, 0F, -4.4F, 6.4F, 2.8F, 7F)
                        .texOffs(67, 176).mirror(false).addBox(-2.6F, 1.1F, -5.8F, 1.2F, 1.7F, 1.8F)
                        .texOffs(76, 176).mirror(false).addBox(-0.6F, 1.1F, -5.8F, 1.2F, 1.7F, 1.8F)
                        .texOffs(85, 176).mirror(false).addBox(1.4F, 1.1F, -5.8F, 1.2F, 1.7F, 1.8F),
                PartPose.offsetAndRotation(0F, 8.6F, -0.2F, 0.25F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(33, 33).mirror().addBox(-3.6F, -3F, -4F, 7.2F, 12F, 8F)
                        .texOffs(135, 88).mirror().addBox(-4F, -4F, -3.4F, 4.8F, 6F, 6.8F),
                PartPose.offsetAndRotation(-7.6F, 1.5F, -8.5F, 0F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(21, 72).mirror().addBox(-2.8F, -0.5F, -2.8F, 5.6F, 9F, 5.6F)
                        .texOffs(131, 155).mirror().addBox(-3.2F, 1F, -3.3F, 6.4F, 4.4F, 2F),
                PartPose.offsetAndRotation(0F, 8.6F, 0.4F, 0F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_paw", CubeListBuilder.create()
                        .texOffs(64, 115).mirror().addBox(-3.7F, 0F, -5F, 7.4F, 2.9F, 8F)
                        .texOffs(94, 176).mirror().addBox(-3F, 1.1F, -6.6F, 1.4F, 1.8F, 2F)
                        .texOffs(103, 176).mirror().addBox(-0.7F, 1.1F, -6.6F, 1.4F, 1.8F, 2F)
                        .texOffs(112, 176).mirror().addBox(1.6F, 1.1F, -6.6F, 1.4F, 1.8F, 2F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_leg = p_body.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(202, 0).mirror().addBox(-3.2F, -3F, -4F, 6.4F, 12F, 8.4F)
                        .texOffs(159, 102).mirror().addBox(-3.8F, -3.6F, -3.4F, 2.8F, 5F, 6.4F),
                PartPose.offsetAndRotation(-6F, 1F, 13F, 0.15F, 0F, 0F));
        PartDefinition p_right_shank = p_right_leg.addOrReplaceChild("right_shank", CubeListBuilder.create()
                        .texOffs(46, 72).mirror().addBox(-2.4F, -0.5F, -2.4F, 4.8F, 9.4F, 4.8F),
                PartPose.offsetAndRotation(0F, 8.4F, 1.6F, -0.4F, 0F, 0F));
        p_right_shank.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(101, 127).mirror().addBox(-3.2F, 0F, -4.4F, 6.4F, 2.8F, 7F)
                        .texOffs(121, 176).mirror().addBox(-2.6F, 1.1F, -5.8F, 1.2F, 1.7F, 1.8F)
                        .texOffs(130, 176).mirror().addBox(-0.6F, 1.1F, -5.8F, 1.2F, 1.7F, 1.8F)
                        .texOffs(139, 176).mirror().addBox(1.4F, 1.1F, -5.8F, 1.2F, 1.7F, 1.8F),
                PartPose.offsetAndRotation(0F, 8.6F, -0.2F, 0.25F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(160, 72).mirror(false).addBox(-3F, -3F, 0F, 6F, 6F, 8F)
                        .texOffs(150, 155).mirror(false).addBox(-2.4F, -3.8F, 1F, 4.8F, 1.4F, 5F),
                PartPose.offsetAndRotation(0F, -2F, 17F, -0.45F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(160, 88).mirror(false).addBox(-2.4F, -2.4F, 0F, 4.8F, 4.8F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 7.4F, -0.15F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(67, 72).mirror(false).addBox(-3.6F, -3.4F, 0F, 7.2F, 7F, 7.5F)
                        .texOffs(189, 72).mirror(false).addBox(-2.4F, -4.8F, 1.6F, 4.8F, 9.6F, 4F)
                        .texOffs(211, 170).mirror(false).addBox(-3.75F, -0.6F, 1.5F, 0.3F, 1F, 4F)
                        .texOffs(222, 170).mirror().addBox(3.45F, 0.2F, 1.5F, 0.3F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 7.4F, 0.3F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    // ---------------------------------------------------------------- pose keys

    private static final int FLAME = 0, STEAM = 1, SULFUR = 2;

    /** Offsets on top of the rest pose, in one array so blending is one loop. Angles in radians, offsets in pixels. */
    static final class Key {
        private static final int BODY_X = 0, BODY_Y = 1, BODY_Z = 2, BODY_YAW = 3, BODY_ROLL = 4,
                L_ARM = 5, L_FORE = 6, R_ARM = 7, R_FORE = 8, SPLAY = 9, L_LEG = 10, R_LEG = 11, LEG_BEND = 12,
                TAIL_Y = 13, TAIL_X = 14, HEADS = 15;
        /** Per head: neck pitch, neck yaw, head pitch, jaw. */
        final float[] v = new float[HEADS + 12];

        Key body(float x, float y, float z) { v[BODY_X] = x; v[BODY_Y] = y; v[BODY_Z] = z; return this; }
        Key twist(float yaw, float roll) { v[BODY_YAW] = yaw; v[BODY_ROLL] = roll; return this; }
        Key arms(float la, float lf, float ra, float rf) { v[L_ARM] = la; v[L_FORE] = lf; v[R_ARM] = ra; v[R_FORE] = rf; return this; }
        Key splay(float s) { v[SPLAY] = s; return this; }
        Key legs(float l, float r, float bend) { v[L_LEG] = l; v[R_LEG] = r; v[LEG_BEND] = bend; return this; }
        Key tail(float y, float x) { v[TAIL_Y] = y; v[TAIL_X] = x; return this; }
        Key head(int i, float neckPitch, float neckYaw, float headPitch, float jaw) {
            int o = HEADS + i * 4;
            v[o] = neckPitch; v[o + 1] = neckYaw; v[o + 2] = headPitch; v[o + 3] = jaw;
            return this;
        }
        /** Every head at once; the outer two spread by {@code spread}. */
        Key heads(float neckPitch, float spread, float headPitch, float jaw) {
            return head(FLAME, neckPitch, -spread, headPitch, jaw).head(STEAM, neckPitch, 0F, headPitch, jaw)
                    .head(SULFUR, neckPitch, spread, headPitch, jaw);
        }

        void approach(Key t, float f) {
            for (int i = 0; i < v.length; i++) v[i] += (t.v[i] - v[i]) * f;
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
        final float[] dead = new float[3];
        float lastAge = Float.NaN;
    }

    private static final Map<TrimawEntity, Smooth> SMOOTH = new WeakHashMap<>();

    /** One head draws back and up with its jaw open, then snaps to the ground; the other two lean out of its way. */
    private static Key bite(int h, boolean coil, float hold) {
        // the outer necks swing in front of the chest to bite, so what they hit is what stands ahead
        float inward = h == FLAME ? 0.55F : h == SULFUR ? -0.55F : 0F;
        float side = h == FLAME ? 1F : h == SULFUR ? -1F : 0F;
        Key k = new Key();
        if (coil) {
            k.body(-0.10F, -0.4F, 2.5F).twist(side * -0.10F, side * 0.04F).arms(0.15F, 0.2F, 0.15F, 0.2F).legs(0.12F, 0.12F, 0.3F).tail(side * -0.3F, -0.1F);
            for (int i = 0; i < 3; i++) {
                if (i == h) k.head(i, -0.75F - hold, inward * -0.3F, 0.45F, 0.75F);
                else k.head(i, 0.12F, i == FLAME ? -0.18F : i == SULFUR ? 0.18F : side * 0.25F, 0F, 0.15F);
            }
        } else {
            k.body(0.16F, 1.8F, -3.5F).twist(side * 0.12F, side * -0.05F).arms(-0.35F, 0.15F, -0.35F, 0.15F).legs(-0.25F, -0.25F, 0.05F).tail(side * 0.35F, 0.2F);
            for (int i = 0; i < 3; i++) {
                if (i == h) k.head(i, h == STEAM ? 0.95F : 0.62F, inward, h == STEAM ? -0.35F : -0.10F, 0.04F);
                else k.head(i, -0.22F, i == FLAME ? -0.22F : i == SULFUR ? 0.22F : side * 0.3F, 0.1F, 0.25F);
            }
        }
        return k;
    }

    private static Key attackKey(String id, EnemyAttackPhase phase, float progress) {
        boolean coil = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        boolean sig = phase == EnemyAttackPhase.SIGNAL;
        float hold = sig ? 0.12F : 0F;
        Key k = new Key();
        switch (id) {
            case "flame_bite", "flame_snap" -> { return bite(FLAME, coil, hold); }
            case "steam_bite", "steam_snap" -> { return bite(STEAM, coil, hold); }
            case "sulfur_bite", "sulfur_snap" -> { return bite(SULFUR, coil, hold); }
            case "flame_breath" -> {
                // fills its chest, the flame head cocked to its right; then the jet swings across in front of it
                if (coil) k.body(-0.14F, 0F, 3.0F).twist(-0.08F, 0.03F).arms(0.1F, 0.15F, 0.1F, 0.15F).legs(0.15F, 0.15F, 0.35F)
                        .head(FLAME, -0.45F - hold, 1.05F, 0.35F, 0.25F + hold * 3F).head(STEAM, -0.25F, 0.2F, 0F, 0F).head(SULFUR, 0F, 0.3F, 0F, 0F);
                else k.body(0.10F, 1.5F, -1.5F).arms(-0.3F, 0.2F, -0.3F, 0.2F).splay(0.08F).legs(-0.2F, -0.2F, 0.1F).tail(0.2F, 0.1F)
                        .head(FLAME, 0.18F, Mth.lerp(progress, 1.05F, -0.15F), 0F, 0.85F)
                        .head(STEAM, -0.45F, 0.15F, 0.2F, 0.1F).head(SULFUR, -0.1F, 0.35F, 0F, 0.1F);
            }
            case "steam_geysers" -> {
                // the middle head rears, holds the breath, then screams into the ground between its paws
                if (coil) k.body(-0.24F, 0.5F, 3.5F).arms(0.1F, 0.1F, 0.1F, 0.1F).legs(0.3F, 0.3F, 0.6F).tail(0F, 0.2F)
                        .head(FLAME, 0.1F, -0.2F, 0F, 0.1F).head(STEAM, -0.7F - hold, 0F, 0.1F, 0.1F).head(SULFUR, 0.1F, 0.2F, 0F, 0.1F);
                else k.body(0.22F, 2.5F, -2.5F).arms(-0.45F, 0.25F, -0.45F, 0.25F).splay(0.14F).legs(-0.2F, -0.2F, 0.1F).tail(0F, 0.4F)
                        .head(FLAME, -0.1F, -0.3F, 0F, 0.2F).head(STEAM, 0.85F, 0F, -0.1F, 0.9F).head(SULFUR, -0.1F, 0.3F, 0F, 0.2F);
            }
            case "sulfur_spit" -> {
                // the sulfur head gags and swells back along its own neck, then whips forward and up
                if (coil) k.body(-0.06F, 0.3F, 2.0F).twist(0.12F, -0.04F).arms(0.1F, 0.1F, 0.1F, 0.1F).legs(0.1F, 0.1F, 0.3F)
                        .head(FLAME, 0F, -0.25F, 0F, 0F).head(STEAM, -0.15F, -0.25F, 0F, 0F).head(SULFUR, -0.25F, 0.15F, 0.75F + hold, 0.1F);
                else k.body(0.08F, 0.8F, -2.0F).twist(-0.1F, 0.03F).arms(-0.2F, 0.1F, -0.2F, 0.1F).legs(-0.15F, -0.15F, 0F)
                        .head(FLAME, 0F, -0.25F, 0F, 0.1F).head(STEAM, -0.25F, -0.25F, 0F, 0.1F).head(SULFUR, 0.05F, -0.45F, -0.45F, 0.95F);
            }
            case "paw_slam", "paw_slam_b" -> {
                // rears clear off the ground, forepaws tucked, and drops its whole weight
                if (coil) k.body(-0.55F - hold * 0.6F, -3.5F, 5.0F).arms(-0.9F, 1.1F, -0.9F, 1.1F).splay(-0.05F).legs(0.55F, 0.55F, 0.55F).tail(0F, -0.5F)
                        .heads(0.25F, 0.15F, 0.1F, 0.35F);
                else k.body(0.16F, 3.5F, -2.5F).arms(-0.45F, 0.5F, -0.45F, 0.5F).splay(0.22F).legs(-0.2F, -0.2F, 0.35F).tail(0F, 0.6F)
                        .heads(0.05F, 0.25F, -0.1F, 0.7F);
            }
            case "tail_club" -> {
                // looks back over its shoulder, hips swing away, and the stone club comes round behind it
                if (coil) k.body(0.05F, 1.0F, 0F).twist(-0.35F, 0F).arms(0F, 0.2F, 0F, 0.2F).legs(0.1F, -0.1F, 0.35F).tail(-1.1F, -0.35F)
                        .head(FLAME, -0.1F, -0.6F, 0F, 0.2F).head(STEAM, -0.1F, -0.7F, 0F, 0.3F).head(SULFUR, 0F, 0.2F, 0F, 0.1F);
                else k.body(0.05F, 1.2F, 0F).twist(0.45F, 0.05F).arms(-0.1F, 0.2F, 0.1F, 0.2F).legs(-0.1F, 0.1F, 0.3F).tail(1.5F, 0.15F)
                        .head(FLAME, -0.1F, -0.3F, 0F, 0.4F).head(STEAM, -0.1F, -0.4F, 0F, 0.4F).head(SULFUR, -0.1F, 0.4F, 0F, 0.3F);
            }
            case "pounce" -> {
                if (coil) k.body(0.10F, 4.5F, 3.5F).arms(0.5F, 1.0F, 0.5F, 1.0F).legs(0.35F, 0.35F, 0.95F).tail(0F, 0.15F)
                        .heads(-0.05F, 0.05F, 0F, 0.2F + hold * 2F);
                else k.body(-0.28F, -2.0F, -2.0F).arms(-1.25F, 0.15F, -1.25F, 0.15F).splay(0.14F).legs(0.95F, 0.95F, -0.2F).tail(0F, 0.55F)
                        .heads(0.25F, 0.25F, -0.2F, 0.9F);
            }
            case "vent_burst" -> {
                // plants all four feet, arches its back and shakes as the pressure climbs; then every chimney blows
                if (coil) k.body(0.10F, 5.0F, 0F).arms(-0.25F, 0.75F, -0.25F, 0.75F).splay(0.20F).legs(0.2F, 0.2F, 0.7F).tail(0F, 0.7F)
                        .heads(0.35F, -0.15F, 0.35F, 0.05F);
                else k.body(-0.05F, -2.0F, 0F).arms(0F, 0F, 0F, 0F).splay(0.12F).legs(0F, 0F, 0F).tail(0F, -0.7F)
                        .heads(-0.55F, 0.35F, -0.15F, 0.95F);
            }
            case "blind_charge" -> {
                if (coil) k.body(0.20F, 3.0F, 2.5F).arms(0.25F, 0.4F, -0.5F, 0.8F).legs(-0.2F, -0.2F, 0.5F).tail(0F, 0.3F)
                        .heads(0.35F, -0.1F, 0.25F, 0.3F);
                else k.body(0.10F, 1.5F, -2.0F).tail(0F, 0.6F).heads(0.25F, -0.1F, 0.1F, 0.7F);
            }
            default -> {
                return REST;
            }
        }
        return k;
    }

    /** A head has just died: the body rears away from it, then the others throw back and howl. */
    private static Key reel(float t) {
        if (t < 0.4F) return new Key().body(-0.20F, 1.0F, 5.0F).twist(0.2F, 0.14F).arms(0.3F, 0.3F, 0.5F, 0.6F).splay(0.12F)
                .legs(0.3F, 0.3F, 0.7F).tail(0.5F, -0.4F).heads(-0.2F, 0.3F, 0.3F, 0.6F);
        return new Key().body(-0.16F, 0.5F, 2.0F).arms(-0.1F, 0.1F, -0.1F, 0.1F).splay(0.14F).legs(0.25F, 0.25F, 0.5F).tail(0F, 0.6F)
                .heads(-0.75F, 0.2F, -0.25F, 1.0F);
    }

    private static final Key STAGGER = new Key().body(0.24F, 8.5F, -1.0F).twist(0F, 0.08F).arms(-0.6F, 1.4F, -0.5F, 1.3F).splay(0.28F)
            .legs(-0.1F, -0.1F, 0.7F).tail(0.3F, 0.7F)
            .head(FLAME, 0.15F, -0.1F, 0.1F, 0.5F).head(STEAM, 0.75F, 0F, -0.2F, 0.6F).head(SULFUR, 0.15F, 0.1F, 0.1F, 0.5F);

    private static Key target(TrimawEntity e) {
        EnemyAttackPhase phase = e.syncedAttackPhase();
        String id = e.syncedAttackId();
        return switch (phase) {
            case IDLE -> REST;
            case STAGGER -> STAGGER;
            case TRANSITION -> reel(e.syncedPhaseTick() / (float) TrimawRules.HEAD_DEATH_TICKS);
            // it eats the ground for a moment before it lifts the head again: that is the opening
            case RECOVER -> Key.lerp(attackKey(id, EnemyAttackPhase.STRIKE, 1F), REST, Mth.clamp((e.syncedPhaseTick() - 10) / 14F, 0F, 1F));
            case END_POSE -> attackKey(id, EnemyAttackPhase.STRIKE, 1F);
            default -> attackKey(id, phase, Mth.clamp(e.syncedPhaseTick() / 30F, 0F, 1F));
        };
    }

    private static float rate(TrimawEntity e) {
        return switch (e.syncedAttackPhase()) {
            case STRIKE -> 0.65F;
            case STAGGER -> 0.4F;
            case SIGNAL -> 0.3F;
            case WINDUP, TRANSITION -> 0.16F;
            default -> 0.13F;
        };
    }

    private static boolean galloping(TrimawEntity e) {
        String id = e.syncedAttackId();
        return e.syncedAttackPhase() == EnemyAttackPhase.STRIKE && ("blind_charge".equals(id) || "pounce".equals(id));
    }

    // ---------------------------------------------------------------- animation

    @Override
    public void setupAnim(TrimawEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        Smooth s = SMOOTH.computeIfAbsent(e, x -> new Smooth());
        float dt = Float.isNaN(s.lastAge) ? 20F : Mth.clamp(age - s.lastAge, 0F, 20F);
        s.lastAge = age;
        s.key.approach(target(e), 1F - (float) Math.pow(1F - rate(e), dt));
        float[] k = s.key.v;
        for (int i = 0; i < 3; i++) {
            float to = e.isHeadDead(TrimawHead.byIndex(i)) ? 1F : 0F;
            s.dead[i] += (to - s.dead[i]) * (1F - (float) Math.pow(0.86F, dt));
        }

        boolean attacking = e.syncedAttackPhase() != EnemyAttackPhase.IDLE;
        boolean pouncing = "pounce".equals(e.syncedAttackId());
        boolean gallop = galloping(e);
        float amt = gallop ? (pouncing ? 0.2F : 1F) : Math.min(1F, limbSwingAmount * 1.5F) * (attacking ? 0.25F : 1F);
        float w = gallop ? age * 0.6F : limbSwing * 0.45F;

        if (gallop) {
            float front = Mth.cos(w), hind = Mth.cos(w + 2.4F);
            lArm.xRot += front * 0.7F * amt;
            rArm.xRot += Mth.cos(w + 0.4F) * 0.7F * amt;
            lFore.xRot += Math.max(0F, Mth.sin(w)) * 0.8F * amt;
            rFore.xRot += Math.max(0F, Mth.sin(w + 0.4F)) * 0.8F * amt;
            lLeg.xRot += hind * 0.65F * amt;
            rLeg.xRot += Mth.cos(w + 2.8F) * 0.65F * amt;
            lShank.xRot -= Math.max(0F, Mth.sin(w + 2.4F)) * 0.5F * amt;
            rShank.xRot -= Math.max(0F, Mth.sin(w + 2.8F)) * 0.5F * amt;
            body.xRot += Mth.sin(w) * 0.08F * amt;
            body.y += Mth.sin(w) * 1.6F * amt;
        } else {
            // a heavy four-beat walk: each foot in turn, the shoulders rolling over the planted leg
            leg(lArm, lFore, w, amt, 0.38F, 0.55F);
            leg(rArm, rFore, w + Mth.PI, amt, 0.38F, 0.55F);
            leg(rLeg, rShank, w + 0.8F, amt, 0.34F, -0.35F);
            leg(lLeg, lShank, w + 0.8F + Mth.PI, amt, 0.34F, -0.35F);
            body.y += Math.abs(Mth.sin(w)) * 0.7F * amt;
            body.zRot += Mth.sin(w) * 0.035F * amt;
            body.yRot += Mth.cos(w) * 0.03F * amt;
        }
        lPaw.xRot -= (lArm.xRot + lFore.xRot) * 0.55F;              // paws stay flat-ish to the ground
        rPaw.xRot -= (rArm.xRot + rFore.xRot) * 0.55F;

        // ---- idle: one chest breathing for three heads, each on its own clock
        float breath = CreatureLife.breath(e, age);
        body.y += breath * 0.35F;
        body.xRot += breath * 0.008F;
        int rage = e.bossPhase() - 1;
        float look = attacking ? 0.15F : 0.55F;
        for (int i = 0; i < 3; i++) {
            float alive = 1F - s.dead[i], clock = age * (0.045F + i * 0.011F) + i * 2.1F;
            neck[i].xRot += (Mth.sin(clock) * 0.05F - breath * 0.02F + Mth.cos(w * 2F + i) * 0.03F * amt) * alive;
            neck[i].yRot += Mth.sin(clock * 0.7F) * 0.07F * alive;
            head[i].zRot += Mth.sin(clock * 0.6F + 1F) * 0.06F * alive;
            jaw[i].xRot += (0.05F + Math.max(0F, Mth.sin(clock * 1.7F)) * 0.10F + rage * 0.10F) * alive;
            if (Mth.sin(clock * 2.3F) > 0.96F) (i == 1 ? rEar[i] : lEar[i]).zRot += 0.3F * alive;
            // the living heads all watch the target
            neck[i].yRot += Mth.clamp(yaw, -40F, 40F) * Mth.DEG_TO_RAD * look * 0.5F * alive;
            head[i].yRot += Mth.clamp(yaw, -40F, 40F) * Mth.DEG_TO_RAD * look * 0.4F * alive;
            head[i].xRot += Mth.clamp(pitch, -20F, 30F) * Mth.DEG_TO_RAD * look * 0.6F * alive;
            drool[i].xRot -= neck[2].xRot + head[2].xRot + jaw[2].xRot + body.xRot;       // acid hangs straight down
            drool[i].yScale = 1F + 0.35F * Mth.sin(age * 0.09F + i * 2F);
        }
        tail1.yRot += Mth.sin(age * 0.045F) * 0.16F;
        tail2.yRot += Mth.sin(age * 0.045F - 0.8F) * 0.14F;
        tail3.yRot += Mth.sin(age * 0.045F - 1.6F) * 0.10F;

        // ---- the keyed pose
        body.xRot += k[Key.BODY_X];
        body.y += k[Key.BODY_Y];
        body.z += k[Key.BODY_Z];
        body.yRot += k[Key.BODY_YAW];
        body.zRot += k[Key.BODY_ROLL];
        for (int i = 0; i < 3; i++) {
            float alive = 1F - s.dead[i];
            int o = Key.HEADS + i * 4;
            neck[i].xRot += (k[o] - k[Key.BODY_X] * 0.6F) * alive;
            neck[i].yRot += k[o + 1] * alive;
            head[i].xRot += k[o + 2] * alive;
            jaw[i].xRot += k[o + 3] * alive;
            lEar[i].xRot -= k[o + 3] * 0.6F * alive;
            rEar[i].xRot -= k[o + 3] * 0.6F * alive;
            // a dead head: the neck hangs from the shoulder and swings with every step
            float d = s.dead[i];
            float swing = Mth.sin(w + i) * 0.10F * amt + Mth.sin(age * 0.05F + i) * 0.02F;
            neck[i].xRot += d * ((i == 1 ? 1.25F : 0.62F) - body.xRot + swing);
            neck[i].zRot += d * swing * 0.8F;
            head[i].xRot += d * (0.30F + swing * 0.5F);
            head[i].zRot += d * (i == 0 ? 0.25F : -0.25F);
            jaw[i].xRot += d * 0.35F;
        }
        lArm.xRot += k[Key.L_ARM] - k[Key.BODY_X];
        rArm.xRot += k[Key.R_ARM] - k[Key.BODY_X];
        lFore.xRot += k[Key.L_FORE];
        rFore.xRot += k[Key.R_FORE];
        lArm.zRot -= k[Key.SPLAY];
        rArm.zRot += k[Key.SPLAY];
        float bend = k[Key.LEG_BEND];
        lLeg.xRot += k[Key.L_LEG] - k[Key.BODY_X] - bend * 0.4F;
        rLeg.xRot += k[Key.R_LEG] - k[Key.BODY_X] - bend * 0.4F;
        lShank.xRot += bend;
        rShank.xRot += bend;
        lFoot.xRot -= bend * 0.5F;
        rFoot.xRot -= bend * 0.5F;
        tail1.yRot += k[Key.TAIL_Y] * 0.5F;
        tail2.yRot += k[Key.TAIL_Y] * 0.3F;
        tail3.yRot += k[Key.TAIL_Y] * 0.25F;
        tail1.xRot += k[Key.TAIL_X] * 0.6F;
        tail2.xRot += k[Key.TAIL_X] * 0.25F;

        // the pressure before a vent burst, and the shock of losing a head: the whole body shudders
        boolean shaking = e.syncedAttackPhase() == EnemyAttackPhase.TRANSITION
                || ("vent_burst".equals(e.syncedAttackId()) && (e.syncedAttackPhase() == EnemyAttackPhase.WINDUP || e.syncedAttackPhase() == EnemyAttackPhase.SIGNAL));
        if (shaking) {
            body.zRot += Mth.sin(age * 2.1F) * 0.03F;
            body.y += Mth.sin(age * 2.7F) * 0.25F;
        }

        // ---- hurt flinch: small, a boss only rocks
        if (e.hurtTime > 0) {
            float fl = Mth.clamp((e.hurtTime - (age - (int) age)) / 10F, 0F, 1F) * 0.4F;
            body.xRot -= fl * 0.04F;
            for (int i = 0; i < 3; i++) neck[i].xRot -= fl * 0.15F * (1F - s.dead[i]);
        }
        // ---- death: the legs give, the heads fall one after another
        if (e.deathTime > 0) {
            float t = e.deathTime + (age - (int) age), d = Mth.clamp(t / 14F, 0F, 1F);
            body.y += d * 8.5F;
            body.zRot += d * 0.10F;
            lArm.xRot -= d * 0.7F;
            rArm.xRot -= d * 0.7F;
            lFore.xRot += d * 1.4F;
            rFore.xRot += d * 1.4F;
            lShank.xRot += d * 0.8F;
            rShank.xRot += d * 0.8F;
            for (int i = 0; i < 3; i++) neck[i].xRot -= Mth.clamp((t - i * 3F) / 10F, 0F, 1F) * s.dead[i] * (i == 1 ? 0.5F : 0.35F);
            tail1.xRot += d * 0.4F;
        }
        CreatureLife.animate(root, e, age, yaw, pitch);
        for (int i = 0; i < 3; i++) if (s.dead[i] > 0.3F) CreatureLife.shut(head[i], s.dead[i]);
    }

    /** One leg of the walk: swings through on the lift, folds, and plants straight. */
    private static void leg(ModelPart upper, ModelPart lower, float w, float amt, float swing, float fold) {
        upper.xRot += Mth.cos(w) * swing * amt;
        lower.xRot += Math.max(0F, Mth.sin(w)) * fold * amt;
    }
}
