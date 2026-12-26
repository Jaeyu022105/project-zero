package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.LoomMatronEntity;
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
 * Loom Matron: built in {@code tools/mobs/beasts.py}. Slow, heavy spider gait with the abdomen swaying behind;
 * the web panel on her loom shivers at idle.
 * Attacks: {@code fang_strike} (head drops, palps spread, fangs stab down), {@code web_snare} (the loom tips
 * forward and the front legs pull the web taut, then fling), {@code loom_sweep} (she rears on her hind legs
 * with the front pairs raised, then slams them down and across).
 */
public class LoomMatronModel extends HierarchicalModel<LoomMatronEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("loom_matron"), "main");

    private final ModelPart root, body, head, abdomen, loom, web, leftFang, rightFang, leftPalp, rightPalp;
    private final ModelPart[] left = new ModelPart[4];
    private final ModelPart[] right = new ModelPart[4];
    private final ModelPart[] leftShin = new ModelPart[4];
    private final ModelPart[] rightShin = new ModelPart[4];

    public LoomMatronModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        abdomen = body.getChild("abdomen");
        loom = abdomen.getChild("loom");
        web = loom.getChild("web");
        leftFang = head.getChild("left_fang");
        rightFang = head.getChild("right_fang");
        leftPalp = head.getChild("left_palp");
        rightPalp = head.getChild("right_palp");
        for (int i = 0; i < 4; i++) {
            left[i] = body.getChild("left_leg" + i);
            right[i] = body.getChild("right_leg" + i);
            leftShin[i] = left[i].getChild("left_shin" + i);
            rightShin[i] = right[i].getChild("right_shin" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(86, 0).mirror(false).addBox(-4.4F, -3F, -5F, 8.8F, 6F, 9F)
                        .texOffs(154, 0).mirror(false).addBox(-5.1F, -2.2F, -3.8F, 10.2F, 4.4F, 6.6F)
                        .texOffs(20, 21).mirror(false).addBox(-2.8F, 2.4F, -4.2F, 5.6F, 1.4F, 7.6F),
                PartPose.offsetAndRotation(0F, 14F, -3F, 0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(219, 21).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(94, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(-2.76F, -2.35F, -4F, -0.2F, 0F, -0.28F));
        p_body.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(232, 21).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(105, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F)
                        .texOffs(90, 83).mirror(false).addBox(-0.42F, -1.88F, 0.108F, 0.84F, 0.8F, 0.864F),
                PartPose.offsetAndRotation(0F, -2.8F, -4F, -0.2F, 0F, 0F));
        p_body.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(0, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(116, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(2.76F, -2.35F, -4F, -0.2F, 0F, 0.28F));
        p_body.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(13, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(127, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(-2.76F, -2.35F, -1.867F, -0.2F, 0F, -0.28F));
        p_body.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(26, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(138, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F)
                        .texOffs(95, 83).mirror(false).addBox(-0.42F, -1.88F, 0.108F, 0.84F, 0.8F, 0.864F),
                PartPose.offsetAndRotation(0F, -2.8F, -1.867F, -0.2F, 0F, 0F));
        p_body.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(39, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(149, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(2.76F, -2.35F, -1.867F, -0.2F, 0F, 0.28F));
        p_body.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(52, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(160, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(-2.76F, -2.35F, 0.267F, -0.2F, 0F, -0.28F));
        p_body.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(65, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(171, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F)
                        .texOffs(100, 83).mirror(false).addBox(-0.42F, -1.88F, 0.108F, 0.84F, 0.8F, 0.864F),
                PartPose.offsetAndRotation(0F, -2.8F, 0.267F, -0.2F, 0F, 0F));
        p_body.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(78, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(182, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(2.76F, -2.35F, 0.267F, -0.2F, 0F, 0.28F));
        p_body.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(91, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(193, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(-2.76F, -2.35F, 2.4F, -0.2F, 0F, -0.28F));
        p_body.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(104, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(204, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F)
                        .texOffs(105, 83).mirror(false).addBox(-0.42F, -1.88F, 0.108F, 0.84F, 0.8F, 0.864F),
                PartPose.offsetAndRotation(0F, -2.8F, 2.4F, -0.2F, 0F, 0F));
        p_body.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(117, 33).mirror(false).addBox(-1.5F, -0.9F, -0.648F, 3F, 1.08F, 2.16F)
                        .texOffs(215, 70).mirror(false).addBox(-1.14F, -1.215F, 0F, 2.28F, 0.45F, 1.555F),
                PartPose.offsetAndRotation(2.76F, -2.35F, 2.4F, -0.2F, 0F, 0.28F));
        p_body.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(221, 39).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 1.761F, 1.5F)
                        .texOffs(226, 70).mirror(false).addBox(-0.203F, 1.486F, -0.48F, 0.406F, 1.266F, 0.96F),
                PartPose.offsetAndRotation(4.895F, -1.2F, -3.4F, 0.5F, 0F, -0.5F));
        p_body.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(228, 39).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 1.761F, 1.5F)
                        .texOffs(231, 70).mirror(false).addBox(-0.203F, 1.486F, -0.48F, 0.406F, 1.266F, 0.96F),
                PartPose.offsetAndRotation(-4.895F, -1.2F, -3.4F, 0.5F, 0F, 0.5F));
        p_body.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(130, 33).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 2.335F, 1.5F)
                        .texOffs(236, 70).mirror(false).addBox(-0.203F, 1.97F, -0.48F, 0.406F, 1.678F, 0.96F),
                PartPose.offsetAndRotation(4.895F, -1.2F, -2.022F, 0.5F, 0F, -0.5F));
        p_body.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(137, 33).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 2.335F, 1.5F)
                        .texOffs(241, 70).mirror(false).addBox(-0.203F, 1.97F, -0.48F, 0.406F, 1.678F, 0.96F),
                PartPose.offsetAndRotation(-4.895F, -1.2F, -2.022F, 0.5F, 0F, 0.5F));
        p_body.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(144, 33).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 2.144F, 1.5F)
                        .texOffs(246, 70).mirror(false).addBox(-0.203F, 1.809F, -0.48F, 0.406F, 1.541F, 0.96F),
                PartPose.offsetAndRotation(4.895F, -1.2F, -0.644F, 0.5F, 0F, -0.5F));
        p_body.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(151, 33).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 2.144F, 1.5F)
                        .texOffs(251, 70).mirror(false).addBox(-0.203F, 1.809F, -0.48F, 0.406F, 1.541F, 0.96F),
                PartPose.offsetAndRotation(-4.895F, -1.2F, -0.644F, 0.5F, 0F, 0.5F));
        p_body.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(235, 39).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 1.952F, 1.5F)
                        .texOffs(0, 75).mirror(false).addBox(-0.203F, 1.647F, -0.48F, 0.406F, 1.403F, 0.96F),
                PartPose.offsetAndRotation(4.895F, -1.2F, 0.733F, 0.5F, 0F, -0.5F));
        p_body.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(242, 39).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 1.952F, 1.5F)
                        .texOffs(5, 75).mirror(false).addBox(-0.203F, 1.647F, -0.48F, 0.406F, 1.403F, 0.96F),
                PartPose.offsetAndRotation(-4.895F, -1.2F, 0.733F, 0.5F, 0F, 0.5F));
        p_body.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(249, 39).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 1.761F, 1.5F)
                        .texOffs(10, 75).mirror(false).addBox(-0.203F, 1.486F, -0.48F, 0.406F, 1.266F, 0.96F),
                PartPose.offsetAndRotation(4.895F, -1.2F, 2.111F, 0.5F, 0F, -0.5F));
        p_body.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(0, 45).mirror(false).addBox(-0.35F, 0F, -0.75F, 0.7F, 1.761F, 1.5F)
                        .texOffs(15, 75).mirror(false).addBox(-0.203F, 1.486F, -0.48F, 0.406F, 1.266F, 0.96F),
                PartPose.offsetAndRotation(-4.895F, -1.2F, 2.111F, 0.5F, 0F, 0.5F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(88, 21).mirror(false).addBox(-2.9F, -2.4F, -3.6F, 5.8F, 4.6F, 4F)
                        .texOffs(7, 45).mirror(false).addBox(-2.2F, -3F, -3F, 4.4F, 1F, 3F)
                        .texOffs(24, 45).mirror(false).addBox(-2.5F, -2.5F, -4F, 5F, 2.7F, 0.8F)
                        .texOffs(20, 75).mirror(false).addBox(-1.375F, -1.575F, -4.35F, 1.25F, 1.25F, 0.6F)
                        .texOffs(27, 75).mirror(false).addBox(0.125F, -1.575F, -4.35F, 1.25F, 1.25F, 0.6F)
                        .texOffs(110, 83).mirror(false).addBox(-2.4F, -1.7F, -4.35F, 0.8F, 0.8F, 0.6F)
                        .texOffs(115, 83).mirror(false).addBox(1.6F, -1.7F, -4.35F, 0.8F, 0.8F, 0.6F)
                        .texOffs(120, 83).mirror(false).addBox(-0.95F, -2.45F, -4.35F, 0.7F, 0.7F, 0.6F)
                        .texOffs(125, 83).mirror(false).addBox(0.25F, -2.45F, -4.35F, 0.7F, 0.7F, 0.6F)
                        .texOffs(130, 83).mirror(false).addBox(-1.85F, -2.45F, -4.35F, 0.5F, 0.5F, 0.6F)
                        .texOffs(135, 83).mirror(false).addBox(1.35F, -2.45F, -4.35F, 0.5F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 0.2F, 0F, 0F));
        p_head.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(34, 75).mirror(false).addBox(-1.6F, -0.6F, -0.7F, 3.2F, 0.9F, 1.6F),
                PartPose.offsetAndRotation(1.3F, -2.7F, -3.9F, 0.25F, -0.2F, -0.18F));
        p_head.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(109, 21).mirror(false).addBox(-0.4F, -1.4F, -1F, 0.9F, 3.4F, 3.2F),
                PartPose.offsetAndRotation(2.7F, -0.6F, -3F, 0F, 0.3F, 0.1F));
        p_head.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(158, 33).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 3.2F, 0.6F)
                        .texOffs(37, 45).mirror(false).addBox(-0.377F, 2.7F, -0.192F, 0.754F, 2.3F, 0.384F),
                PartPose.offsetAndRotation(1F, -2.6F, -0.6F, 0.55F, 0F, -0.25F));
        p_head.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(42, 45).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 2.816F, 0.6F)
                        .texOffs(49, 45).mirror(false).addBox(-0.377F, 2.376F, -0.192F, 0.754F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(1.8F, -2.1F, -0.3F, 0.55F, 0F, -0.5F));
        p_head.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(54, 45).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 2.432F, 0.6F)
                        .texOffs(47, 75).mirror(false).addBox(-0.377F, 2.052F, -0.192F, 0.754F, 1.748F, 0.384F),
                PartPose.offsetAndRotation(2.6F, -1.6F, 0F, 0.55F, 0F, -0.75F));
        p_head.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(52, 75).mirror().addBox(-1.6F, -0.6F, -0.7F, 3.2F, 0.9F, 1.6F),
                PartPose.offsetAndRotation(-1.3F, -2.7F, -3.9F, 0.25F, 0.2F, 0.18F));
        p_head.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(120, 21).mirror().addBox(-0.5F, -1.4F, -1F, 0.9F, 3.4F, 3.2F),
                PartPose.offsetAndRotation(-2.7F, -0.6F, -3F, 0F, -0.3F, -0.1F));
        p_head.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(165, 33).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 3.2F, 0.6F)
                        .texOffs(61, 45).mirror(false).addBox(-0.377F, 2.7F, -0.192F, 0.754F, 2.3F, 0.384F),
                PartPose.offsetAndRotation(-1F, -2.6F, -0.6F, 0.55F, 0F, 0.25F));
        p_head.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(66, 45).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 2.816F, 0.6F)
                        .texOffs(73, 45).mirror(false).addBox(-0.377F, 2.376F, -0.192F, 0.754F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(-1.8F, -2.1F, -0.3F, 0.55F, 0F, 0.5F));
        p_head.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(78, 45).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 2.432F, 0.6F)
                        .texOffs(65, 75).mirror(false).addBox(-0.377F, 2.052F, -0.192F, 0.754F, 1.748F, 0.384F),
                PartPose.offsetAndRotation(-2.6F, -1.6F, 0F, 0.55F, 0F, 0.75F));
        PartDefinition p_left_fang = p_head.addOrReplaceChild("left_fang", CubeListBuilder.create()
                        .texOffs(172, 33).mirror(false).addBox(-1F, -0.8F, -1.1F, 2F, 2.6F, 2F)
                        .texOffs(70, 75).mirror(false).addBox(-0.8F, -1F, -1.35F, 1.6F, 1.2F, 0.6F)
                        .texOffs(140, 83).mirror().addBox(-1.2F, 0.2F, -0.9F, 0.5F, 0.35F, 0.5F)
                        .texOffs(145, 83).mirror().addBox(-1.2F, 0.8F, -0.9F, 0.5F, 0.35F, 0.5F)
                        .texOffs(150, 83).mirror().addBox(-1.2F, 1.4F, -0.9F, 0.5F, 0.35F, 0.5F),
                PartPose.offsetAndRotation(1.2F, 1.4F, -3.6F, 0.12F, 0F, 0.12F));
        PartDefinition p_d32 = p_left_fang.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(77, 75).mirror(false).addBox(-0.5F, 0F, -0.5F, 1F, 1.9F, 1F),
                PartPose.offsetAndRotation(0F, 1.6F, -0.4F, 0.3F, 0F, -0.1F));
        p_d32.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(82, 75).mirror(false).addBox(-0.32F, 0F, -0.32F, 0.64F, 1.7F, 0.64F),
                PartPose.offsetAndRotation(0F, 1.8F, 0F, 0.4F, 0F, -0.15F));
        PartDefinition p_left_palp = p_head.addOrReplaceChild("left_palp", CubeListBuilder.create()
                        .texOffs(181, 33).mirror(false).addBox(-0.55F, -0.55F, -2.2F, 1.1F, 1.1F, 2.4F),
                PartPose.offsetAndRotation(2.4F, 1.4F, -3.4F, -0.35F, -0.2F, 0.2F));
        PartDefinition p_d34 = p_left_palp.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(85, 45).mirror(false).addBox(-0.5F, -0.5F, -2F, 1F, 1F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, -2.1F, 0.75F, 0F, 0F));
        PartDefinition p_d35 = p_d34.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(94, 45).mirror(false).addBox(-0.65F, -0.6F, -1.5F, 1.3F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.6F, 0F, 0F));
        p_d35.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(155, 83).mirror(false).addBox(-0.15F, -0.15F, -0.9F, 0.3F, 0.3F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -1.4F, 0F, -0.3F, 0F));
        p_d35.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(160, 83).mirror(false).addBox(-0.15F, -0.15F, -0.9F, 0.3F, 0.3F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -1.4F, 0F, 0.3F, 0F));
        PartDefinition p_right_fang = p_head.addOrReplaceChild("right_fang", CubeListBuilder.create()
                        .texOffs(192, 33).mirror().addBox(-1F, -0.8F, -1.1F, 2F, 2.6F, 2F)
                        .texOffs(87, 75).mirror().addBox(-0.8F, -1F, -1.35F, 1.6F, 1.2F, 0.6F)
                        .texOffs(165, 83).mirror(false).addBox(0.7F, 0.2F, -0.9F, 0.5F, 0.35F, 0.5F)
                        .texOffs(170, 83).mirror(false).addBox(0.7F, 0.8F, -0.9F, 0.5F, 0.35F, 0.5F)
                        .texOffs(175, 83).mirror(false).addBox(0.7F, 1.4F, -0.9F, 0.5F, 0.35F, 0.5F),
                PartPose.offsetAndRotation(-1.2F, 1.4F, -3.6F, 0.12F, 0F, -0.12F));
        PartDefinition p_d38 = p_right_fang.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(94, 75).mirror().addBox(-0.5F, 0F, -0.5F, 1F, 1.9F, 1F),
                PartPose.offsetAndRotation(0F, 1.6F, -0.4F, 0.3F, 0F, 0.1F));
        p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(99, 75).mirror().addBox(-0.32F, 0F, -0.32F, 0.64F, 1.7F, 0.64F),
                PartPose.offsetAndRotation(0F, 1.8F, 0F, 0.4F, 0F, 0.15F));
        PartDefinition p_right_palp = p_head.addOrReplaceChild("right_palp", CubeListBuilder.create()
                        .texOffs(201, 33).mirror().addBox(-0.55F, -0.55F, -2.2F, 1.1F, 1.1F, 2.4F),
                PartPose.offsetAndRotation(-2.4F, 1.4F, -3.4F, -0.35F, 0.2F, -0.2F));
        PartDefinition p_d40 = p_right_palp.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(103, 45).mirror().addBox(-0.5F, -0.5F, -2F, 1F, 1F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, -2.1F, 0.75F, 0F, 0F));
        PartDefinition p_d41 = p_d40.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(112, 45).mirror().addBox(-0.65F, -0.6F, -1.5F, 1.3F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.6F, 0F, 0F));
        p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(180, 83).mirror(false).addBox(-0.15F, -0.15F, -0.9F, 0.3F, 0.3F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -1.4F, 0F, -0.3F, 0F));
        p_d41.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(185, 83).mirror(false).addBox(-0.15F, -0.15F, -0.9F, 0.3F, 0.3F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -1.4F, 0F, 0.3F, 0F));
        PartDefinition p_abdomen = p_body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(204, 21).mirror(false).addBox(-1.6F, -1.4F, -1.6F, 3.2F, 2.8F, 2.4F)
                        .texOffs(123, 0).mirror(false).addBox(-5.4F, -4.6F, 0F, 10.8F, 8.6F, 3.4F)
                        .texOffs(0, 0).mirror(false).addBox(-7F, -5.6F, 2.4F, 14F, 10.4F, 8.8F)
                        .texOffs(47, 0).mirror(false).addBox(-6F, -6.6F, 3.4F, 12F, 12.2F, 7F)
                        .texOffs(191, 0).mirror(false).addBox(-5.2F, -4.8F, 10.6F, 10.4F, 8.6F, 3F)
                        .texOffs(131, 21).mirror(false).addBox(-3.2F, -3.2F, 13.2F, 6.4F, 5.4F, 1.6F)
                        .texOffs(49, 21).mirror(false).addBox(-4.6F, 5.2F, 2.6F, 9.2F, 0.9F, 8.6F),
                PartPose.offsetAndRotation(0F, -1.5F, 4F, -0.45F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(121, 45).mirror(false).addBox(-2.3F, -0.8F, -0.635F, 4.6F, 0.96F, 2.115F)
                        .texOffs(104, 75).mirror(false).addBox(-1.748F, -1.08F, 0F, 3.496F, 0.4F, 1.523F),
                PartPose.offsetAndRotation(0F, -6.4F, 1.6F, -0.12F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(138, 45).mirror(false).addBox(-2.3F, -0.8F, -0.635F, 4.6F, 0.96F, 2.115F)
                        .texOffs(117, 75).mirror(false).addBox(-1.748F, -1.08F, 0F, 3.496F, 0.4F, 1.523F),
                PartPose.offsetAndRotation(0F, -6.4F, 3.48F, -0.12F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(155, 45).mirror(false).addBox(-2.3F, -0.8F, -0.635F, 4.6F, 0.96F, 2.115F)
                        .texOffs(130, 75).mirror(false).addBox(-1.748F, -1.08F, 0F, 3.496F, 0.4F, 1.523F),
                PartPose.offsetAndRotation(0F, -6.4F, 5.36F, -0.12F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(172, 45).mirror(false).addBox(-2.3F, -0.8F, -0.635F, 4.6F, 0.96F, 2.115F)
                        .texOffs(143, 75).mirror(false).addBox(-1.748F, -1.08F, 0F, 3.496F, 0.4F, 1.523F),
                PartPose.offsetAndRotation(0F, -6.4F, 7.24F, -0.12F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(189, 45).mirror(false).addBox(-2.3F, -0.8F, -0.635F, 4.6F, 0.96F, 2.115F)
                        .texOffs(156, 75).mirror(false).addBox(-1.748F, -1.08F, 0F, 3.496F, 0.4F, 1.523F),
                PartPose.offsetAndRotation(0F, -6.4F, 9.12F, -0.12F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(206, 45).mirror(false).addBox(-2.3F, -0.8F, -0.635F, 4.6F, 0.96F, 2.115F)
                        .texOffs(169, 75).mirror(false).addBox(-1.748F, -1.08F, 0F, 3.496F, 0.4F, 1.523F),
                PartPose.offsetAndRotation(0F, -6.4F, 11F, -0.12F, 0F, 0F));
        p_abdomen.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(223, 45).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(230, 45).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -3.6F, 2.4F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(237, 45).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(244, 45).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -3.6F, 2.4F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(212, 33).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(0, 50).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -3.6F, 3.964F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(219, 33).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(7, 50).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -3.6F, 3.964F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(226, 33).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(14, 50).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -3.6F, 5.527F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(233, 33).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(21, 50).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -3.6F, 5.527F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(240, 33).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(28, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -3.6F, 7.091F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(247, 33).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(35, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -3.6F, 7.091F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(42, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(49, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -3.6F, 8.655F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(56, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(63, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -3.6F, 8.655F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(0, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(70, 50).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -3.6F, 10.218F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(7, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(77, 50).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -3.6F, 10.218F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(14, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(84, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -0.8F, 3.182F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(21, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(91, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -0.8F, 3.182F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(98, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(105, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -0.8F, 4.745F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(112, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(119, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -0.8F, 4.745F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(28, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(126, 50).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -0.8F, 6.309F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(35, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(133, 50).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -0.8F, 6.309F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(42, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(140, 50).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -0.8F, 7.873F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(49, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(147, 50).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -0.8F, 7.873F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(56, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(154, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -0.8F, 9.436F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(63, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(161, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -0.8F, 9.436F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(168, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(175, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(6.795F, -0.8F, 11F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(182, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(189, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, -0.8F, 11F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(70, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(196, 50).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(6.795F, 1.8F, 2.4F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(77, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(203, 50).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, 1.8F, 2.4F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(84, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(210, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(6.795F, 1.8F, 3.964F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(91, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(217, 50).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, 1.8F, 3.964F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(224, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(231, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(6.795F, 1.8F, 5.527F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(238, 50).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 1.981F, 1.8F)
                        .texOffs(245, 50).mirror(false).addBox(-0.203F, 1.672F, -0.576F, 0.406F, 1.424F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, 1.8F, 5.527F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(98, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(0, 55).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(6.795F, 1.8F, 7.091F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(105, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.627F, 1.8F)
                        .texOffs(7, 55).mirror(false).addBox(-0.203F, 2.216F, -0.576F, 0.406F, 1.888F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, 1.8F, 7.091F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(112, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(14, 55).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(6.795F, 1.8F, 8.655F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(119, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.412F, 1.8F)
                        .texOffs(21, 55).mirror(false).addBox(-0.203F, 2.035F, -0.576F, 0.406F, 1.733F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, 1.8F, 8.655F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(126, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(28, 55).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(6.795F, 1.8F, 10.218F, 0.9F, 0F, -0.28F));
        p_abdomen.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(133, 39).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.196F, 1.8F)
                        .texOffs(35, 55).mirror(false).addBox(-0.203F, 1.853F, -0.576F, 0.406F, 1.579F, 1.152F),
                PartPose.offsetAndRotation(-6.795F, 1.8F, 10.218F, 0.9F, 0F, 0.28F));
        p_abdomen.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(42, 55).mirror(false).addBox(-0.8F, -0.5F, -1.2F, 1.8F, 0.5F, 2.6F),
                PartPose.offsetAndRotation(3F, -6.3F, 4.2F, 0F, 0.5F, 0.35F));
        p_abdomen.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(53, 55).mirror(false).addBox(-0.8F, -0.5F, -1.2F, 1.8F, 0.5F, 2.6F),
                PartPose.offsetAndRotation(3.7F, -5.6F, 6.6F, 0F, 0.5F, 0.35F));
        p_abdomen.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(64, 55).mirror(false).addBox(-0.8F, -0.5F, -1.2F, 1.8F, 0.5F, 2.6F),
                PartPose.offsetAndRotation(4.4F, -4.9F, 9F, 0F, 0.5F, 0.35F));
        p_abdomen.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(75, 55).mirror(false).addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 1.8F)
                        .texOffs(190, 83).mirror(false).addBox(-0.3F, -0.3F, 1.6F, 0.6F, 0.6F, 1F),
                PartPose.offsetAndRotation(1F, 1.4F, 14.2F, 0.4F, 0.25F, 0F));
        p_abdomen.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(84, 55).mirror().addBox(-1F, -0.5F, -1.2F, 1.8F, 0.5F, 2.6F),
                PartPose.offsetAndRotation(-3F, -6.3F, 4.2F, 0F, -0.5F, -0.35F));
        p_abdomen.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(95, 55).mirror().addBox(-1F, -0.5F, -1.2F, 1.8F, 0.5F, 2.6F),
                PartPose.offsetAndRotation(-3.7F, -5.6F, 6.6F, 0F, -0.5F, -0.35F));
        p_abdomen.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(106, 55).mirror().addBox(-1F, -0.5F, -1.2F, 1.8F, 0.5F, 2.6F),
                PartPose.offsetAndRotation(-4.4F, -4.9F, 9F, 0F, -0.5F, -0.35F));
        p_abdomen.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(117, 55).mirror().addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 1.8F)
                        .texOffs(195, 83).mirror().addBox(-0.3F, -0.3F, 1.6F, 0.6F, 0.6F, 1F),
                PartPose.offsetAndRotation(-1F, 1.4F, 14.2F, 0.4F, -0.25F, 0F));
        PartDefinition p_loom = p_abdomen.addOrReplaceChild("loom", CubeListBuilder.create()
                        .texOffs(200, 83).mirror(false).addBox(6.6F, -9.6F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(205, 83).mirror(false).addBox(6.6F, -7.3F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(210, 83).mirror(false).addBox(6.6F, -5F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(215, 83).mirror(false).addBox(6.6F, -2.7F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(220, 83).mirror().addBox(-7.5F, -9.6F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(225, 83).mirror().addBox(-7.5F, -7.3F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(230, 83).mirror().addBox(-7.5F, -5F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(235, 83).mirror().addBox(-7.5F, -2.7F, -0.25F, 0.9F, 0.45F, 0.5F)
                        .texOffs(126, 55).mirror(false).addBox(-7F, -12F, -1F, 14F, 1.5F, 2F)
                        .texOffs(182, 75).mirror(false).addBox(-5.6F, -12.4F, -0.6F, 11.2F, 0.6F, 1.2F)
                        .texOffs(211, 75).mirror(false).addBox(-6F, -1.5F, -0.6F, 12F, 1F, 1.2F)
                        .texOffs(240, 75).mirror(false).addBox(-5.1F, -10.6F, 0.7F, 0.2F, 1.4F, 0.2F)
                        .texOffs(159, 55).mirror(false).addBox(-3.44F, -10.6F, 0.7F, 0.2F, 2.1F, 0.2F)
                        .texOffs(164, 55).mirror(false).addBox(-3.94F, -8.5F, 0.2F, 1.2F, 1.9F, 1.2F)
                        .texOffs(173, 55).mirror(false).addBox(-3.74F, -8.7F, 0.4F, 0.8F, 2.5F, 0.8F)
                        .texOffs(178, 55).mirror(false).addBox(-1.78F, -10.6F, 0.7F, 0.2F, 2.8F, 0.2F)
                        .texOffs(140, 39).mirror(false).addBox(-0.12F, -10.6F, 0.7F, 0.2F, 3.5F, 0.2F)
                        .texOffs(183, 55).mirror(false).addBox(-0.62F, -7.1F, 0.2F, 1.2F, 1.9F, 1.2F)
                        .texOffs(192, 55).mirror(false).addBox(-0.42F, -7.3F, 0.4F, 0.8F, 2.5F, 0.8F)
                        .texOffs(245, 75).mirror(false).addBox(1.54F, -10.6F, 0.7F, 0.2F, 1.4F, 0.2F)
                        .texOffs(197, 55).mirror(false).addBox(3.2F, -10.6F, 0.7F, 0.2F, 2.1F, 0.2F)
                        .texOffs(202, 55).mirror(false).addBox(2.7F, -8.5F, 0.2F, 1.2F, 1.9F, 1.2F)
                        .texOffs(211, 55).mirror(false).addBox(2.9F, -8.7F, 0.4F, 0.8F, 2.5F, 0.8F)
                        .texOffs(216, 55).mirror(false).addBox(4.86F, -10.6F, 0.7F, 0.2F, 2.8F, 0.2F),
                PartPose.offsetAndRotation(0F, -6.4F, 6F, 0.35F, 0F, 0F));
        p_loom.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(150, 21).mirror(false).addBox(-0.8F, -4F, -0.8F, 1.6F, 4.3F, 1.6F)
                        .texOffs(0, 79).mirror(false).addBox(-0.95F, -0.7F, -0.95F, 1.9F, 0.7F, 1.9F),
                PartPose.offsetAndRotation(6F, 0F, 0F, 0F, -0.15F, -0.03F));
        p_loom.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(159, 21).mirror(false).addBox(-0.72F, -4F, -0.72F, 1.44F, 4.3F, 1.44F)
                        .texOffs(9, 79).mirror(false).addBox(-0.95F, -0.7F, -0.95F, 1.9F, 0.7F, 1.9F),
                PartPose.offsetAndRotation(6.227F, -3.7F, 0F, 0F, 0F, 0F));
        p_loom.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(168, 21).mirror(false).addBox(-0.64F, -4F, -0.64F, 1.28F, 4.3F, 1.28F)
                        .texOffs(18, 79).mirror(false).addBox(-0.95F, -0.7F, -0.95F, 1.9F, 0.7F, 1.9F),
                PartPose.offsetAndRotation(5.811F, -7.4F, 0F, 0F, 0.15F, 0.03F));
        p_loom.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(145, 39).mirror(false).addBox(-0.7F, -0.8F, -0.7F, 1.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(5.6F, 0.2F, 0.2F, 0.5F, 0F, 0.3F));
        p_loom.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(154, 39).mirror(false).addBox(-0.7F, -2.6F, -0.8F, 1.4F, 2.8F, 1.6F)
                        .texOffs(27, 79).mirror(false).addBox(-0.4F, -3.6F, -0.5F, 0.8F, 1.2F, 1F),
                PartPose.offsetAndRotation(7F, -11.4F, 0F, 0F, 0F, 0.75F));
        p_loom.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(177, 21).mirror().addBox(-0.8F, -4F, -0.8F, 1.6F, 4.3F, 1.6F)
                        .texOffs(32, 79).mirror().addBox(-0.95F, -0.7F, -0.95F, 1.9F, 0.7F, 1.9F),
                PartPose.offsetAndRotation(-6F, 0F, 0F, 0F, -0.15F, 0.03F));
        p_loom.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(186, 21).mirror().addBox(-0.72F, -4F, -0.72F, 1.44F, 4.3F, 1.44F)
                        .texOffs(41, 79).mirror().addBox(-0.95F, -0.7F, -0.95F, 1.9F, 0.7F, 1.9F),
                PartPose.offsetAndRotation(-6.227F, -3.7F, 0F, 0F, 0F, 0F));
        p_loom.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(195, 21).mirror().addBox(-0.64F, -4F, -0.64F, 1.28F, 4.3F, 1.28F)
                        .texOffs(50, 79).mirror().addBox(-0.95F, -0.7F, -0.95F, 1.9F, 0.7F, 1.9F),
                PartPose.offsetAndRotation(-5.811F, -7.4F, 0F, 0F, 0.15F, -0.03F));
        p_loom.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(163, 39).mirror().addBox(-0.7F, -0.8F, -0.7F, 1.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(-5.6F, 0.2F, 0.2F, 0.5F, 0F, -0.3F));
        p_loom.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(172, 39).mirror().addBox(-0.7F, -2.6F, -0.8F, 1.4F, 2.8F, 1.6F)
                        .texOffs(59, 79).mirror().addBox(-0.4F, -3.6F, -0.5F, 0.8F, 1.2F, 1F),
                PartPose.offsetAndRotation(-7F, -11.4F, 0F, 0F, 0F, -0.75F));
        PartDefinition p_web = p_loom.addOrReplaceChild("web", CubeListBuilder.create()
                        .texOffs(220, 0).mirror(false).addBox(-5.2F, -5F, -0.1F, 10.4F, 9.5F, 0.2F),
                PartPose.offsetAndRotation(0F, -6F, 0F, 0F, 0F, 0F));
        p_web.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(245, 0).mirror(false).addBox(-0.12F, -4.8F, -0.12F, 0.24F, 9.6F, 0.24F),
                PartPose.offsetAndRotation(0F, -0.3F, -0.2F, 0F, 0F, 0F));
        p_web.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(250, 0).mirror(false).addBox(-0.12F, -4.8F, -0.12F, 0.24F, 9.6F, 0.24F),
                PartPose.offsetAndRotation(0F, -0.3F, -0.2F, 0F, 0F, 0.524F));
        p_web.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(0, 21).mirror(false).addBox(-0.12F, -4.8F, -0.12F, 0.24F, 9.6F, 0.24F),
                PartPose.offsetAndRotation(0F, -0.3F, -0.2F, 0F, 0F, 1.047F));
        p_web.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(5, 21).mirror(false).addBox(-0.12F, -4.8F, -0.12F, 0.24F, 9.6F, 0.24F),
                PartPose.offsetAndRotation(0F, -0.3F, -0.2F, 0F, 0F, 1.571F));
        p_web.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(10, 21).mirror(false).addBox(-0.12F, -4.8F, -0.12F, 0.24F, 9.6F, 0.24F),
                PartPose.offsetAndRotation(0F, -0.3F, -0.2F, 0F, 0F, 2.094F));
        p_web.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(15, 21).mirror(false).addBox(-0.12F, -4.8F, -0.12F, 0.24F, 9.6F, 0.24F),
                PartPose.offsetAndRotation(0F, -0.3F, -0.2F, 0F, 0F, 2.618F));
        p_web.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(64, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(1.372F, -0.022F, -0.25F, 0F, 0F, 0.2F));
        p_web.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(69, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(0.774F, 0.867F, -0.25F, 0F, 0F, 0.985F));
        p_web.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(74, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(-0.278F, 1.072F, -0.25F, 0F, 0F, 1.771F));
        p_web.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(79, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(-1.167F, 0.474F, -0.25F, 0F, 0F, 2.556F));
        p_web.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(84, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(-1.372F, -0.578F, -0.25F, 0F, 0F, 3.342F));
        p_web.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(89, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(-0.774F, -1.467F, -0.25F, 0F, 0F, 4.127F));
        p_web.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(94, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(0.278F, -1.672F, -0.25F, 0F, 0F, 4.912F));
        p_web.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(99, 79).mirror(false).addBox(-0.1F, -0.588F, -0.1F, 0.2F, 1.176F, 0.2F),
                PartPose.offsetAndRotation(1.167F, -1.074F, -0.25F, 0F, 0F, 5.698F));
        p_web.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(221, 55).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(2.744F, 0.256F, -0.25F, 0F, 0F, 0.2F));
        p_web.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(226, 55).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(1.547F, 2.034F, -0.25F, 0F, 0F, 0.985F));
        p_web.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(231, 55).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(-0.556F, 2.444F, -0.25F, 0F, 0F, 1.771F));
        p_web.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(236, 55).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(-2.334F, 1.247F, -0.25F, 0F, 0F, 2.556F));
        p_web.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(241, 55).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(-2.744F, -0.856F, -0.25F, 0F, 0F, 3.342F));
        p_web.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(246, 55).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(-1.547F, -2.634F, -0.25F, 0F, 0F, 4.127F));
        p_web.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(251, 55).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(0.556F, -3.044F, -0.25F, 0F, 0F, 4.912F));
        p_web.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(0, 60).mirror(false).addBox(-0.1F, -1.176F, -0.1F, 0.2F, 2.352F, 0.2F),
                PartPose.offsetAndRotation(2.334F, -1.847F, -0.25F, 0F, 0F, 5.698F));
        p_web.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(181, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(4.018F, 0.515F, -0.25F, 0F, 0F, 0.2F));
        p_web.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(186, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(2.265F, 3.117F, -0.25F, 0F, 0F, 0.985F));
        p_web.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(191, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(-0.815F, 3.718F, -0.25F, 0F, 0F, 1.771F));
        p_web.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(196, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(-3.417F, 1.965F, -0.25F, 0F, 0F, 2.556F));
        p_web.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(201, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(-4.018F, -1.115F, -0.25F, 0F, 0F, 3.342F));
        p_web.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(206, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(-2.265F, -3.717F, -0.25F, 0F, 0F, 4.127F));
        p_web.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(211, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(0.815F, -4.318F, -0.25F, 0F, 0F, 4.912F));
        p_web.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(216, 39).mirror(false).addBox(-0.1F, -1.722F, -0.1F, 0.2F, 3.444F, 0.2F),
                PartPose.offsetAndRotation(3.417F, -2.565F, -0.25F, 0F, 0F, 5.698F));
        PartDefinition p_left_leg0 = p_body.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(5, 60).mirror(false).addBox(-0.425F, -0.85F, -0.85F, 3.946F, 1.7F, 1.7F)
                        .texOffs(18, 60).mirror(false).addBox(3.182F, -0.646F, -0.646F, 3.5F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(4.4F, 1F, -3.5F, 0F, 0.7F, -0.5F));
        p_left_leg0.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(104, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(2.227F, -0.595F, -0.425F, -0.25F, 0F, 0.7F));
        p_left_leg0.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(109, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(4.773F, -0.595F, 0.425F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin0 = p_left_leg0.addOrReplaceChild("left_shin0", CubeListBuilder.create()
                        .texOffs(31, 60).mirror(false).addBox(-0.365F, -0.731F, -0.731F, 3.63F, 1.462F, 1.462F)
                        .texOffs(44, 60).mirror(false).addBox(2.927F, -0.556F, -0.556F, 3.22F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(6.364F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin0.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(114, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(2.049F, -0.512F, -0.365F, -0.25F, 0F, 0.7F));
        p_left_shin0.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(119, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(4.391F, -0.512F, 0.365F, 0.25F, 0F, 0.7F));
        PartDefinition p_d138 = p_left_shin0.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(57, 60).mirror(false).addBox(-0.255F, -0.51F, -0.51F, 3.867F, 1.02F, 1.02F)
                        .texOffs(240, 83).mirror(false).addBox(3.118F, -0.388F, -0.388F, 3.43F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(5.855F, 0F, 0F, 0F, 0F, 0.52F));
        p_d138.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(124, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(2.183F, -0.357F, -0.255F, -0.25F, 0F, 0.7F));
        p_d138.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(129, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(4.678F, -0.357F, 0.255F, 0.25F, 0F, 0.7F));
        p_d138.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(0, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(6.237F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d138.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(7, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(6.237F, 0F, 0F, 0F, 0.4F, 0.35F));
        PartDefinition p_left_leg1 = p_body.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(70, 60).mirror(false).addBox(-0.425F, -0.85F, -0.85F, 4.479F, 1.7F, 1.7F)
                        .texOffs(85, 60).mirror(false).addBox(3.612F, -0.646F, -0.646F, 3.973F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(4.4F, 1F, -1.167F, 0F, 0.25F, -0.5F));
        p_left_leg1.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(134, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(2.528F, -0.595F, -0.425F, -0.25F, 0F, 0.7F));
        p_left_leg1.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(139, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(5.418F, -0.595F, 0.425F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin1 = p_left_leg1.addOrReplaceChild("left_shin1", CubeListBuilder.create()
                        .texOffs(98, 60).mirror(false).addBox(-0.365F, -0.731F, -0.731F, 4.121F, 1.462F, 1.462F)
                        .texOffs(113, 60).mirror(false).addBox(3.323F, -0.556F, -0.556F, 3.655F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(7.224F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin1.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(144, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(2.326F, -0.512F, -0.365F, -0.25F, 0F, 0.7F));
        p_left_shin1.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(149, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(4.985F, -0.512F, 0.365F, 0.25F, 0F, 0.7F));
        PartDefinition p_d147 = p_left_shin1.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(126, 60).mirror(false).addBox(-0.255F, -0.51F, -0.51F, 4.389F, 1.02F, 1.02F)
                        .texOffs(14, 87).mirror(false).addBox(3.54F, -0.388F, -0.388F, 3.894F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(6.646F, 0F, 0F, 0F, 0F, 0.52F));
        p_d147.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(154, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(2.478F, -0.357F, -0.255F, -0.25F, 0F, 0.7F));
        p_d147.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(159, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(5.31F, -0.357F, 0.255F, 0.25F, 0F, 0.7F));
        p_d147.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(25, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(7.08F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d147.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(32, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(7.08F, 0F, 0F, 0F, 0.4F, 0.35F));
        PartDefinition p_left_leg2 = p_body.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(141, 60).mirror(false).addBox(-0.425F, -0.85F, -0.85F, 4.905F, 1.7F, 1.7F)
                        .texOffs(156, 60).mirror(false).addBox(3.956F, -0.646F, -0.646F, 4.352F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(4.4F, 1F, 1.167F, 0F, -0.2F, -0.5F));
        p_left_leg2.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(164, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(2.769F, -0.595F, -0.425F, -0.25F, 0F, 0.7F));
        p_left_leg2.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(169, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(5.934F, -0.595F, 0.425F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin2 = p_left_leg2.addOrReplaceChild("left_shin2", CubeListBuilder.create()
                        .texOffs(171, 60).mirror(false).addBox(-0.365F, -0.731F, -0.731F, 4.513F, 1.462F, 1.462F)
                        .texOffs(186, 60).mirror(false).addBox(3.64F, -0.556F, -0.556F, 4.003F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(7.912F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin2.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(174, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(2.548F, -0.512F, -0.365F, -0.25F, 0F, 0.7F));
        p_left_shin2.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(179, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(5.459F, -0.512F, 0.365F, 0.25F, 0F, 0.7F));
        PartDefinition p_d156 = p_left_shin2.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(201, 60).mirror(false).addBox(-0.255F, -0.51F, -0.51F, 4.807F, 1.02F, 1.02F)
                        .texOffs(39, 87).mirror(false).addBox(3.877F, -0.388F, -0.388F, 4.265F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(7.279F, 0F, 0F, 0F, 0F, 0.52F));
        p_d156.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(184, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(2.714F, -0.357F, -0.255F, -0.25F, 0F, 0.7F));
        p_d156.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(189, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(5.815F, -0.357F, 0.255F, 0.25F, 0F, 0.7F));
        p_d156.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(52, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(7.754F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d156.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(59, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(7.754F, 0F, 0F, 0F, 0.4F, 0.35F));
        PartDefinition p_left_leg3 = p_body.addOrReplaceChild("left_leg3", CubeListBuilder.create()
                        .texOffs(216, 60).mirror(false).addBox(-0.425F, -0.85F, -0.85F, 5.332F, 1.7F, 1.7F)
                        .texOffs(233, 60).mirror(false).addBox(4.3F, -0.646F, -0.646F, 4.73F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(4.4F, 1F, 3.5F, 0F, -0.65F, -0.5F));
        p_left_leg3.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(194, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(3.01F, -0.595F, -0.425F, -0.25F, 0F, 0.7F));
        p_left_leg3.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(199, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(6.45F, -0.595F, 0.425F, 0.25F, 0F, 0.7F));
        PartDefinition p_left_shin3 = p_left_leg3.addOrReplaceChild("left_shin3", CubeListBuilder.create()
                        .texOffs(0, 65).mirror(false).addBox(-0.365F, -0.731F, -0.731F, 4.905F, 1.462F, 1.462F)
                        .texOffs(15, 65).mirror(false).addBox(3.956F, -0.556F, -0.556F, 4.352F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(8.6F, 0F, 0F, 0F, 0F, 1.2F));
        p_left_shin3.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(204, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(2.769F, -0.512F, -0.365F, -0.25F, 0F, 0.7F));
        p_left_shin3.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(209, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(5.934F, -0.512F, 0.365F, 0.25F, 0F, 0.7F));
        PartDefinition p_d165 = p_left_shin3.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(30, 65).mirror(false).addBox(-0.255F, -0.51F, -0.51F, 5.225F, 1.02F, 1.02F)
                        .texOffs(66, 87).mirror(false).addBox(4.214F, -0.388F, -0.388F, 4.635F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(7.912F, 0F, 0F, 0F, 0F, 0.52F));
        p_d165.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(214, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(2.95F, -0.357F, -0.255F, -0.25F, 0F, 0.7F));
        p_d165.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(219, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(6.321F, -0.357F, 0.255F, 0.25F, 0F, 0.7F));
        p_d165.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(79, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(8.428F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d165.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(86, 87).mirror(false).addBox(-0.1F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(8.428F, 0F, 0F, 0F, 0.4F, 0.35F));
        PartDefinition p_right_leg0 = p_body.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(47, 65).mirror().addBox(-3.521F, -0.85F, -0.85F, 3.946F, 1.7F, 1.7F)
                        .texOffs(60, 65).mirror().addBox(-6.682F, -0.646F, -0.646F, 3.5F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(-4.4F, 1F, -3.5F, 0F, -0.7F, 0.5F));
        p_right_leg0.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(224, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-2.227F, -0.595F, -0.425F, -0.25F, 0F, -0.7F));
        p_right_leg0.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(229, 79).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-4.773F, -0.595F, 0.425F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin0 = p_right_leg0.addOrReplaceChild("right_shin0", CubeListBuilder.create()
                        .texOffs(73, 65).mirror().addBox(-3.265F, -0.731F, -0.731F, 3.63F, 1.462F, 1.462F)
                        .texOffs(86, 65).mirror().addBox(-6.148F, -0.556F, -0.556F, 3.22F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(-6.364F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin0.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(234, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-2.049F, -0.512F, -0.365F, -0.25F, 0F, -0.7F));
        p_right_shin0.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(239, 79).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-4.391F, -0.512F, 0.365F, 0.25F, 0F, -0.7F));
        PartDefinition p_d174 = p_right_shin0.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(99, 65).mirror().addBox(-3.612F, -0.51F, -0.51F, 3.867F, 1.02F, 1.02F)
                        .texOffs(93, 87).mirror().addBox(-6.549F, -0.388F, -0.388F, 3.43F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(-5.855F, 0F, 0F, 0F, 0F, -0.52F));
        p_d174.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(244, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-2.183F, -0.357F, -0.255F, -0.25F, 0F, -0.7F));
        p_d174.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(249, 79).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-4.678F, -0.357F, 0.255F, 0.25F, 0F, -0.7F));
        p_d174.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(104, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-6.237F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d174.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(111, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-6.237F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_right_leg1 = p_body.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(112, 65).mirror().addBox(-4.054F, -0.85F, -0.85F, 4.479F, 1.7F, 1.7F)
                        .texOffs(127, 65).mirror().addBox(-7.585F, -0.646F, -0.646F, 3.973F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(-4.4F, 1F, -1.167F, 0F, -0.25F, 0.5F));
        p_right_leg1.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(0, 83).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-2.528F, -0.595F, -0.425F, -0.25F, 0F, -0.7F));
        p_right_leg1.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(5, 83).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-5.418F, -0.595F, 0.425F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin1 = p_right_leg1.addOrReplaceChild("right_shin1", CubeListBuilder.create()
                        .texOffs(140, 65).mirror().addBox(-3.755F, -0.731F, -0.731F, 4.121F, 1.462F, 1.462F)
                        .texOffs(155, 65).mirror().addBox(-6.978F, -0.556F, -0.556F, 3.655F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(-7.224F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin1.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(10, 83).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-2.326F, -0.512F, -0.365F, -0.25F, 0F, -0.7F));
        p_right_shin1.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(15, 83).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-4.985F, -0.512F, 0.365F, 0.25F, 0F, -0.7F));
        PartDefinition p_d183 = p_right_shin1.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(168, 65).mirror().addBox(-4.134F, -0.51F, -0.51F, 4.389F, 1.02F, 1.02F)
                        .texOffs(118, 87).mirror().addBox(-7.433F, -0.388F, -0.388F, 3.894F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(-6.646F, 0F, 0F, 0F, 0F, -0.52F));
        p_d183.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(20, 83).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-2.478F, -0.357F, -0.255F, -0.25F, 0F, -0.7F));
        p_d183.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(25, 83).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-5.31F, -0.357F, 0.255F, 0.25F, 0F, -0.7F));
        p_d183.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(129, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-7.08F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d183.addOrReplaceChild("d187", CubeListBuilder.create()
                        .texOffs(136, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-7.08F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_right_leg2 = p_body.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(183, 65).mirror().addBox(-4.48F, -0.85F, -0.85F, 4.905F, 1.7F, 1.7F)
                        .texOffs(198, 65).mirror().addBox(-8.308F, -0.646F, -0.646F, 4.352F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(-4.4F, 1F, 1.167F, 0F, 0.2F, 0.5F));
        p_right_leg2.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(30, 83).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-2.769F, -0.595F, -0.425F, -0.25F, 0F, -0.7F));
        p_right_leg2.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(35, 83).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-5.934F, -0.595F, 0.425F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin2 = p_right_leg2.addOrReplaceChild("right_shin2", CubeListBuilder.create()
                        .texOffs(213, 65).mirror().addBox(-4.148F, -0.731F, -0.731F, 4.513F, 1.462F, 1.462F)
                        .texOffs(228, 65).mirror().addBox(-7.643F, -0.556F, -0.556F, 4.003F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(-7.912F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin2.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(40, 83).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-2.548F, -0.512F, -0.365F, -0.25F, 0F, -0.7F));
        p_right_shin2.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(45, 83).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-5.459F, -0.512F, 0.365F, 0.25F, 0F, -0.7F));
        PartDefinition p_d192 = p_right_shin2.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(0, 70).mirror().addBox(-4.552F, -0.51F, -0.51F, 4.807F, 1.02F, 1.02F)
                        .texOffs(143, 87).mirror().addBox(-8.141F, -0.388F, -0.388F, 4.265F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(-7.279F, 0F, 0F, 0F, 0F, -0.52F));
        p_d192.addOrReplaceChild("d193", CubeListBuilder.create()
                        .texOffs(50, 83).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-2.714F, -0.357F, -0.255F, -0.25F, 0F, -0.7F));
        p_d192.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(55, 83).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-5.815F, -0.357F, 0.255F, 0.25F, 0F, -0.7F));
        p_d192.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(156, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-7.754F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d192.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(163, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-7.754F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_right_leg3 = p_body.addOrReplaceChild("right_leg3", CubeListBuilder.create()
                        .texOffs(15, 70).mirror().addBox(-4.907F, -0.85F, -0.85F, 5.332F, 1.7F, 1.7F)
                        .texOffs(32, 70).mirror().addBox(-9.03F, -0.646F, -0.646F, 4.73F, 1.292F, 1.292F),
                PartPose.offsetAndRotation(-4.4F, 1F, 3.5F, 0F, 0.65F, 0.5F));
        p_right_leg3.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(60, 83).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-3.01F, -0.595F, -0.425F, -0.25F, 0F, -0.7F));
        p_right_leg3.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(65, 83).mirror(false).addBox(-0.204F, -1.87F, -0.204F, 0.408F, 1.87F, 0.408F),
                PartPose.offsetAndRotation(-6.45F, -0.595F, 0.425F, 0.25F, 0F, -0.7F));
        PartDefinition p_right_shin3 = p_right_leg3.addOrReplaceChild("right_shin3", CubeListBuilder.create()
                        .texOffs(47, 70).mirror().addBox(-4.54F, -0.731F, -0.731F, 4.905F, 1.462F, 1.462F)
                        .texOffs(62, 70).mirror().addBox(-8.308F, -0.556F, -0.556F, 4.352F, 1.111F, 1.111F),
                PartPose.offsetAndRotation(-8.6F, 0F, 0F, 0F, 0F, -1.2F));
        p_right_shin3.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(70, 83).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-2.769F, -0.512F, -0.365F, -0.25F, 0F, -0.7F));
        p_right_shin3.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(75, 83).mirror(false).addBox(-0.175F, -1.608F, -0.175F, 0.351F, 1.608F, 0.351F),
                PartPose.offsetAndRotation(-5.934F, -0.512F, 0.365F, 0.25F, 0F, -0.7F));
        PartDefinition p_d201 = p_right_shin3.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(77, 70).mirror().addBox(-4.97F, -0.51F, -0.51F, 5.225F, 1.02F, 1.02F)
                        .texOffs(170, 87).mirror().addBox(-8.849F, -0.388F, -0.388F, 4.635F, 0.775F, 0.775F),
                PartPose.offsetAndRotation(-7.912F, 0F, 0F, 0F, 0F, -0.52F));
        p_d201.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(80, 83).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-2.95F, -0.357F, -0.255F, -0.25F, 0F, -0.7F));
        p_d201.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(85, 83).mirror(false).addBox(-0.122F, -1.122F, -0.122F, 0.245F, 1.122F, 0.245F),
                PartPose.offsetAndRotation(-6.321F, -0.357F, 0.255F, 0.25F, 0F, -0.7F));
        p_d201.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(183, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-8.428F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d201.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(190, 87).mirror().addBox(-1.226F, -0.224F, -0.224F, 1.326F, 0.449F, 0.449F),
                PartPose.offsetAndRotation(-8.428F, 0F, 0F, 0F, 0.4F, -0.35F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LoomMatronEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1F, limbSwingAmount);
        float w = limbSwing * 1.1F;
        for (int i = 0; i < 4; i++) {
            float ph = (i % 2 == 0) ? 0F : Mth.PI;
            left[i].yRot += Mth.cos(w + ph) * 0.3F * amt;
            right[i].yRot -= Mth.cos(w + ph + Mth.PI) * 0.3F * amt;
            left[i].zRot += Math.max(0F, Mth.sin(w + ph)) * 0.25F * amt;
            right[i].zRot -= Math.max(0F, Mth.sin(w + ph + Mth.PI)) * 0.25F * amt;
        }
        body.y -= Math.abs(Mth.sin(w)) * 0.5F * amt;
        abdomen.yRot += Mth.sin(w * 0.5F) * 0.08F * amt;
        float breath = CreatureLife.breath(e, age);
        abdomen.xRot += breath * 0.03F;
        web.zRot += Mth.sin(age * 0.6F) * 0.015F;
        loom.xRot += breath * 0.02F;
        leftPalp.xRot += Mth.sin(age * 0.2F) * 0.1F;
        rightPalp.xRot += Mth.sin(age * 0.2F + 1.5F) * 0.1F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.4F;

        float t = BeastAnim.phaseT(e, age, 8F);
        String atk = e.syncedAttackId();
        boolean coil = BeastAnim.coiling(e), rel = BeastAnim.releasing(e);
        switch (atk) {
            case "fang_strike" -> {
                if (coil) {
                    body.xRot -= 0.2F * t; head.xRot -= 0.35F * t;
                    leftPalp.zRot += 0.5F * t; rightPalp.zRot -= 0.5F * t;
                    leftFang.xRot -= 0.6F * t; rightFang.xRot -= 0.6F * t;
                } else if (rel) {
                    body.xRot += 0.2F; head.xRot += 0.4F;
                    leftFang.xRot += 0.5F; rightFang.xRot += 0.5F;
                }
            }
            case "web_snare" -> {
                if (coil) {
                    loom.xRot -= 0.6F * t; abdomen.xRot += 0.2F * t;
                    left[0].zRot -= 0.8F * t; right[0].zRot += 0.8F * t;
                    left[0].yRot += 0.5F * t; right[0].yRot -= 0.5F * t;
                } else if (rel) {
                    loom.xRot += 0.4F; abdomen.xRot -= 0.15F;
                    left[0].yRot -= 0.6F; right[0].yRot += 0.6F;
                }
            }
            case "loom_sweep" -> {
                if (coil) {
                    body.xRot -= 0.55F * t; body.y -= 3F * t;
                    for (int i = 0; i < 2; i++) { left[i].zRot -= 1.1F * t; right[i].zRot += 1.1F * t; }
                } else if (rel) {
                    body.xRot += 0.15F;
                    for (int i = 0; i < 2; i++) {
                        left[i].zRot += 0.3F; right[i].zRot -= 0.3F;
                        left[i].yRot -= 0.7F * (1F - t); right[i].yRot += 0.7F * (1F - t);
                    }
                }
            }
            default -> { }
        }
        if (e.syncedAttackPhase() == EnemyAttackPhase.STAGGER) {
            body.zRot += 0.18F; head.xRot += 0.3F;
            for (int i = 0; i < 4; i++) { leftShin[i].zRot += 0.3F; rightShin[i].zRot -= 0.3F; }
        }

        float f = BeastAnim.flinch(e, age) * 0.5F;               // a mini-boss barely flinches
        body.xRot -= f * 0.2F;
        float d = BeastAnim.death(e, age);
        for (int i = 0; i < 4; i++) {
            left[i].zRot -= d * 0.9F; right[i].zRot += d * 0.9F;
            leftShin[i].zRot -= d * 0.6F; rightShin[i].zRot += d * 0.6F;
        }
        loom.xRot += d * 0.6F;
        CreatureLife.animate(root, e, age, yaw, pitch);
    }
}
