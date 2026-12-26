package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.TuskedRampagerEntity;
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
 * Tusked Rampager: built in {@code tools/mobs/beasts.py}. A heavy trot, a gallop with the head low while
 * charging, ears and tail flicking at idle, and a wobbling dazed sway after it rams a wall.
 * Attacks: {@code rampage_charge} (head drops, a front hoof scrapes the ground twice, then the run) and
 * {@code tusk_hook} (head swings low to one side, then hooks up and across).
 */
public class TuskedRampagerModel extends HierarchicalModel<TuskedRampagerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("tusked_rampager"), "main");

    private final ModelPart root, body, head, jaw, leftEar, rightEar, tail;
    private final ModelPart lf, rf, lh, rh, lfs, rfs, lhs, rhs;

    public TuskedRampagerModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        tail = body.getChild("tail");
        lf = body.getChild("left_front_leg");
        rf = body.getChild("right_front_leg");
        lh = body.getChild("left_hind_leg");
        rh = body.getChild("right_hind_leg");
        lfs = lf.getChild("left_front_shin");
        rfs = rf.getChild("right_front_shin");
        lhs = lh.getChild("left_hind_shin");
        rhs = rh.getChild("right_hind_shin");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-7.6F, -7.4F, -12F, 15.2F, 14.6F, 12F)
                        .texOffs(167, 0).mirror(false).addBox(-8.2F, -4.8F, -10.4F, 16.4F, 10.4F, 9F)
                        .texOffs(57, 0).mirror(false).addBox(-6.8F, -6.2F, -1F, 13.6F, 13F, 9F)
                        .texOffs(0, 28).mirror(false).addBox(-7.2F, -5.2F, 6F, 14.4F, 11F, 6F)
                        .texOffs(193, 28).mirror(false).addBox(-5.6F, -4F, 11.4F, 11.2F, 8.6F, 1.6F)
                        .texOffs(104, 0).mirror(false).addBox(-5.2F, 6.4F, -11F, 10.4F, 1.8F, 20F)
                        .texOffs(43, 28).mirror(false).addBox(-6.4F, -9F, -10.4F, 12.8F, 2.4F, 11F)
                        .texOffs(92, 28).mirror(false).addBox(-5.4F, -8F, -0.2F, 10.8F, 2.4F, 9.8F),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.05F, 0F, 0F));
        p_body.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(199, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(78, 97).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(7.535F, -2F, -10.6F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(210, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(85, 97).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, -2F, -10.6F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(206, 58).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(92, 97).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(7.535F, -2F, -7.431F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(217, 58).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(99, 97).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, -2F, -7.431F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(228, 58).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(106, 97).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(7.535F, -2F, -4.262F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(239, 58).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(113, 97).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, -2F, -4.262F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(0, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(120, 97).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(7.535F, -2F, -1.092F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(11, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(127, 97).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, -2F, -1.092F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(221, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(134, 97).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(7.535F, -2F, 2.077F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(232, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(141, 97).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, -2F, 2.077F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(22, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(148, 97).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(7.535F, -2F, 5.246F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(33, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(155, 97).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, -2F, 5.246F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(44, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(162, 97).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(7.535F, -2F, 8.415F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(55, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(169, 97).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, -2F, 8.415F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(66, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(176, 97).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 1.6F, -9.015F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(77, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(183, 97).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 1.6F, -9.015F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(243, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(190, 97).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 1.6F, -5.846F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(0, 83).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(197, 97).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 1.6F, -5.846F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(88, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(204, 97).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 1.6F, -2.677F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(99, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(211, 97).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 1.6F, -2.677F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(110, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(218, 97).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 1.6F, 0.492F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(121, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(225, 97).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 1.6F, 0.492F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(132, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(232, 97).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 1.6F, 3.662F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(143, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(239, 97).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 1.6F, 3.662F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(11, 83).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(246, 97).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 1.6F, 6.831F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(22, 83).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(0, 104).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 1.6F, 6.831F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(154, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(7, 104).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 1.6F, 10F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(165, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(14, 104).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 1.6F, 10F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(176, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(21, 104).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 4.6F, -10.6F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(187, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(28, 104).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 4.6F, -10.6F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(198, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(35, 104).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 4.6F, -7.431F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(209, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(42, 104).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 4.6F, -7.431F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(33, 83).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(49, 104).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 4.6F, -4.262F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(44, 83).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(56, 104).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 4.6F, -4.262F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(220, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(63, 104).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 4.6F, -1.092F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(231, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.94F, 3F)
                        .texOffs(70, 104).mirror(false).addBox(-0.319F, 3.324F, -0.96F, 0.638F, 2.832F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 4.6F, -1.092F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(242, 67).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(77, 104).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 4.6F, 2.077F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(0, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.617F, 3F)
                        .texOffs(84, 104).mirror(false).addBox(-0.319F, 3.052F, -0.96F, 0.638F, 2.6F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 4.6F, 2.077F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(11, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(91, 104).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 4.6F, 5.246F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(22, 75).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 3.295F, 3F)
                        .texOffs(98, 104).mirror(false).addBox(-0.319F, 2.78F, -0.96F, 0.638F, 2.368F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 4.6F, 5.246F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(55, 83).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(105, 104).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(7.535F, 4.6F, 8.415F, 0.6F, 0F, -0.16F));
        p_body.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(66, 83).mirror(false).addBox(-0.55F, 0F, -1.5F, 1.1F, 2.972F, 3F)
                        .texOffs(112, 104).mirror(false).addBox(-0.319F, 2.508F, -0.96F, 0.638F, 2.136F, 1.92F),
                PartPose.offsetAndRotation(-7.535F, 4.6F, 8.415F, 0.6F, 0F, 0.16F));
        p_body.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(77, 83).mirror(false).addBox(-1.747F, -1.005F, -1.89F, 3.495F, 1.435F, 3.78F),
                PartPose.offsetAndRotation(-2.441F, -9F, -7.912F, 0.088F, 0.177F, 0F));
        p_body.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(119, 104).mirror(false).addBox(-1.188F, -0.754F, -1.446F, 2.376F, 1.077F, 2.892F),
                PartPose.offsetAndRotation(-2.439F, -9F, 2.414F, -0.127F, -0.255F, 0F));
        p_body.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(159, 116).mirror(false).addBox(-1.49F, -0.633F, -1.218F, 2.98F, 0.904F, 2.437F),
                PartPose.offsetAndRotation(-3.514F, -9F, 0.685F, 0.095F, 0.19F, 0F));
        p_body.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(172, 116).mirror(false).addBox(-1.152F, -0.66F, -1.002F, 2.304F, 0.943F, 2.004F),
                PartPose.offsetAndRotation(4.693F, -9F, 4.561F, -0.091F, -0.182F, 0F));
        p_body.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(94, 83).mirror(false).addBox(-1.347F, -0.645F, -2.154F, 2.694F, 0.922F, 4.308F),
                PartPose.offsetAndRotation(-2.949F, -9F, 5.969F, 0.15F, 0.3F, 0F));
        p_body.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(185, 116).mirror(false).addBox(-1.46F, -0.637F, -1.026F, 2.92F, 0.909F, 2.052F),
                PartPose.offsetAndRotation(-4.23F, -9F, -4.119F, -0.113F, -0.227F, 0F));
        p_body.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(198, 116).mirror(false).addBox(-1.724F, -0.582F, -1.004F, 3.447F, 0.831F, 2.008F),
                PartPose.offsetAndRotation(-1.887F, -9F, 1.886F, -0.046F, -0.093F, 0F));
        p_body.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(132, 104).mirror(false).addBox(-1.222F, -0.577F, -1.567F, 2.443F, 0.824F, 3.134F),
                PartPose.offsetAndRotation(-4.642F, -9F, 2.697F, 0.152F, 0.304F, 0F));
        p_body.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(147, 104).mirror(false).addBox(-2.014F, -0.746F, -1.022F, 4.028F, 1.066F, 2.043F),
                PartPose.offsetAndRotation(-4.776F, -9F, -7.99F, 0.025F, 0.05F, 0F));
        p_body.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(111, 83).mirror(false).addBox(-1.217F, -0.611F, -2.146F, 2.434F, 0.873F, 4.292F),
                PartPose.offsetAndRotation(3.108F, -9F, -1.674F, -0.081F, -0.163F, 0F));
        p_body.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(33, 75).mirror(false).addBox(-1.615F, -0.969F, -2.071F, 3.23F, 1.385F, 4.143F),
                PartPose.offsetAndRotation(2.416F, -9F, 3.418F, -0.125F, -0.251F, 0F));
        p_body.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(213, 116).mirror(false).addBox(-2.032F, -0.66F, -1.044F, 4.063F, 0.943F, 2.088F),
                PartPose.offsetAndRotation(-1.336F, -9F, -6.447F, 0.004F, 0.008F, 0F));
        p_body.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(128, 83).mirror(false).addBox(-1.331F, -0.717F, -1.843F, 2.662F, 1.024F, 3.686F),
                PartPose.offsetAndRotation(-3.137F, -9F, -7.511F, -0.059F, -0.117F, 0F));
        p_body.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(164, 104).mirror(false).addBox(-1.179F, -0.634F, -1.827F, 2.357F, 0.906F, 3.654F),
                PartPose.offsetAndRotation(4.735F, -9F, -0.59F, -0.144F, -0.289F, 0F));
        p_body.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(179, 104).mirror(false).addBox(-1.487F, -0.997F, -1.285F, 2.974F, 1.425F, 2.57F),
                PartPose.offsetAndRotation(-0.761F, -9F, -7.853F, -0.014F, -0.028F, 0F));
        p_body.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(192, 104).mirror(false).addBox(-2.099F, -0.728F, -1.039F, 4.199F, 1.041F, 2.079F),
                PartPose.offsetAndRotation(4.682F, -9F, -0.126F, -0.094F, -0.187F, 0F));
        p_body.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(209, 104).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 3.456F, 1F)
                        .texOffs(230, 116).mirror(false).addBox(-0.261F, 2.916F, -0.32F, 0.522F, 2.484F, 0.64F),
                PartPose.offsetAndRotation(6.6F, -8F, -9.8F, 0.1F, 0F, -0.1F));
        p_body.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(222, 46).mirror(false).addBox(-0.6F, 0F, -1.4F, 1.2F, 4.4F, 2.6F),
                PartPose.offsetAndRotation(7F, -7.6F, -9.8F, 0.1F, 0F, -0.12F));
        p_body.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(149, 127).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 1.92F, 1F)
                        .texOffs(154, 127).mirror(false).addBox(-0.261F, 1.62F, -0.32F, 0.522F, 1.38F, 0.64F),
                PartPose.offsetAndRotation(6.6F, -8F, -7F, 0.1F, 0F, -0.1F));
        p_body.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(214, 104).mirror(false).addBox(-0.6F, 0F, -1.4F, 1.2F, 2F, 2.6F),
                PartPose.offsetAndRotation(7F, -7.6F, -7F, 0.1F, 0F, -0.12F));
        p_body.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(235, 116).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 2.432F, 1F)
                        .texOffs(159, 127).mirror(false).addBox(-0.261F, 2.052F, -0.32F, 0.522F, 1.748F, 0.64F),
                PartPose.offsetAndRotation(6.6F, -8F, -4.2F, 0.1F, 0F, -0.1F));
        p_body.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(143, 83).mirror(false).addBox(-0.6F, 0F, -1.4F, 1.2F, 2.8F, 2.6F),
                PartPose.offsetAndRotation(7F, -7.6F, -4.2F, 0.1F, 0F, -0.12F));
        p_body.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(240, 116).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 2.944F, 1F)
                        .texOffs(245, 116).mirror(false).addBox(-0.261F, 2.484F, -0.32F, 0.522F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(6.6F, -8F, -1.4F, 0.1F, 0F, -0.1F));
        p_body.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(52, 75).mirror(false).addBox(-0.6F, 0F, -1.4F, 1.2F, 3.6F, 2.6F),
                PartPose.offsetAndRotation(7F, -7.6F, -1.4F, 0.1F, 0F, -0.12F));
        p_body.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(225, 104).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 3.456F, 1F)
                        .texOffs(250, 116).mirror(false).addBox(-0.261F, 2.916F, -0.32F, 0.522F, 2.484F, 0.64F),
                PartPose.offsetAndRotation(6F, -7.1F, 1.4F, 0.1F, 0F, -0.1F));
        p_body.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(233, 46).mirror(false).addBox(-0.6F, 0F, -1.4F, 1.2F, 4.4F, 2.6F),
                PartPose.offsetAndRotation(6.4F, -6.7F, 1.4F, 0.1F, 0F, -0.12F));
        p_body.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(164, 127).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 1.92F, 1F)
                        .texOffs(169, 127).mirror(false).addBox(-0.261F, 1.62F, -0.32F, 0.522F, 1.38F, 0.64F),
                PartPose.offsetAndRotation(6F, -7.1F, 4.2F, 0.1F, 0F, -0.1F));
        p_body.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(230, 104).mirror(false).addBox(-0.6F, 0F, -1.4F, 1.2F, 2F, 2.6F),
                PartPose.offsetAndRotation(6.4F, -6.7F, 4.2F, 0.1F, 0F, -0.12F));
        p_body.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(0, 122).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 2.432F, 1F)
                        .texOffs(174, 127).mirror(false).addBox(-0.261F, 2.052F, -0.32F, 0.522F, 1.748F, 0.64F),
                PartPose.offsetAndRotation(6F, -7.1F, 7F, 0.1F, 0F, -0.1F));
        p_body.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(154, 83).mirror(false).addBox(-0.6F, 0F, -1.4F, 1.2F, 2.8F, 2.6F),
                PartPose.offsetAndRotation(6.4F, -6.7F, 7F, 0.1F, 0F, -0.12F));
        p_body.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(5, 122).mirror(false).addBox(-0.4F, -2.2F, -0.4F, 0.8F, 2.2F, 0.8F)
                        .texOffs(10, 122).mirror(false).addBox(-1.2F, -2.9F, -1.2F, 2.4F, 0.9F, 2.4F)
                        .texOffs(179, 127).mirror(false).addBox(-0.8F, -3.4F, -0.8F, 1.6F, 0.6F, 1.6F),
                PartPose.offsetAndRotation(4F, -8.8F, -6.5F, -0.1F, 0F, 0.3F));
        p_body.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(188, 127).mirror(false).addBox(-0.4F, -1.7F, -0.4F, 0.8F, 1.7F, 0.8F)
                        .texOffs(23, 122).mirror(false).addBox(-1.2F, -2.4F, -1.2F, 2.4F, 0.9F, 2.4F)
                        .texOffs(193, 127).mirror(false).addBox(-0.8F, -2.9F, -0.8F, 1.6F, 0.6F, 1.6F),
                PartPose.offsetAndRotation(4F, -8.8F, 3F, -0.1F, 0F, 0.3F));
        p_body.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(241, 104).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 3.456F, 1F)
                        .texOffs(36, 122).mirror(false).addBox(-0.261F, 2.916F, -0.32F, 0.522F, 2.484F, 0.64F),
                PartPose.offsetAndRotation(-6.6F, -8F, -9.8F, 0.1F, 0F, 0.1F));
        p_body.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(244, 46).mirror().addBox(-0.6F, 0F, -1.4F, 1.2F, 4.4F, 2.6F),
                PartPose.offsetAndRotation(-7F, -7.6F, -9.8F, 0.1F, 0F, 0.12F));
        p_body.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(202, 127).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 1.92F, 1F)
                        .texOffs(207, 127).mirror(false).addBox(-0.261F, 1.62F, -0.32F, 0.522F, 1.38F, 0.64F),
                PartPose.offsetAndRotation(-6.6F, -8F, -7F, 0.1F, 0F, 0.1F));
        p_body.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(246, 104).mirror().addBox(-0.6F, 0F, -1.4F, 1.2F, 2F, 2.6F),
                PartPose.offsetAndRotation(-7F, -7.6F, -7F, 0.1F, 0F, 0.12F));
        p_body.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(41, 122).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 2.432F, 1F)
                        .texOffs(212, 127).mirror(false).addBox(-0.261F, 2.052F, -0.32F, 0.522F, 1.748F, 0.64F),
                PartPose.offsetAndRotation(-6.6F, -8F, -4.2F, 0.1F, 0F, 0.1F));
        p_body.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(165, 83).mirror().addBox(-0.6F, 0F, -1.4F, 1.2F, 2.8F, 2.6F),
                PartPose.offsetAndRotation(-7F, -7.6F, -4.2F, 0.1F, 0F, 0.12F));
        p_body.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(46, 122).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 2.944F, 1F)
                        .texOffs(51, 122).mirror(false).addBox(-0.261F, 2.484F, -0.32F, 0.522F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-6.6F, -8F, -1.4F, 0.1F, 0F, 0.1F));
        p_body.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(63, 75).mirror().addBox(-0.6F, 0F, -1.4F, 1.2F, 3.6F, 2.6F),
                PartPose.offsetAndRotation(-7F, -7.6F, -1.4F, 0.1F, 0F, 0.12F));
        p_body.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(0, 110).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 3.456F, 1F)
                        .texOffs(56, 122).mirror(false).addBox(-0.261F, 2.916F, -0.32F, 0.522F, 2.484F, 0.64F),
                PartPose.offsetAndRotation(-6F, -7.1F, 1.4F, 0.1F, 0F, 0.1F));
        p_body.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(0, 58).mirror().addBox(-0.6F, 0F, -1.4F, 1.2F, 4.4F, 2.6F),
                PartPose.offsetAndRotation(-6.4F, -6.7F, 1.4F, 0.1F, 0F, 0.12F));
        p_body.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(217, 127).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 1.92F, 1F)
                        .texOffs(222, 127).mirror(false).addBox(-0.261F, 1.62F, -0.32F, 0.522F, 1.38F, 0.64F),
                PartPose.offsetAndRotation(-6F, -7.1F, 4.2F, 0.1F, 0F, 0.1F));
        p_body.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(5, 110).mirror().addBox(-0.6F, 0F, -1.4F, 1.2F, 2F, 2.6F),
                PartPose.offsetAndRotation(-6.4F, -6.7F, 4.2F, 0.1F, 0F, 0.12F));
        p_body.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(61, 122).mirror(false).addBox(-0.45F, 0F, -0.5F, 0.9F, 2.432F, 1F)
                        .texOffs(227, 127).mirror(false).addBox(-0.261F, 2.052F, -0.32F, 0.522F, 1.748F, 0.64F),
                PartPose.offsetAndRotation(-6F, -7.1F, 7F, 0.1F, 0F, 0.1F));
        p_body.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(176, 83).mirror().addBox(-0.6F, 0F, -1.4F, 1.2F, 2.8F, 2.6F),
                PartPose.offsetAndRotation(-6.4F, -6.7F, 7F, 0.1F, 0F, 0.12F));
        p_body.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(66, 122).mirror(false).addBox(-0.4F, -2.2F, -0.4F, 0.8F, 2.2F, 0.8F)
                        .texOffs(71, 122).mirror(false).addBox(-1.2F, -2.9F, -1.2F, 2.4F, 0.9F, 2.4F)
                        .texOffs(232, 127).mirror(false).addBox(-0.8F, -3.4F, -0.8F, 1.6F, 0.6F, 1.6F),
                PartPose.offsetAndRotation(-4F, -8.8F, -6.5F, -0.1F, 0F, -0.3F));
        p_body.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(241, 127).mirror(false).addBox(-0.4F, -1.7F, -0.4F, 0.8F, 1.7F, 0.8F)
                        .texOffs(84, 122).mirror(false).addBox(-1.2F, -2.4F, -1.2F, 2.4F, 0.9F, 2.4F)
                        .texOffs(246, 127).mirror(false).addBox(-0.8F, -2.9F, -0.8F, 1.6F, 0.6F, 1.6F),
                PartPose.offsetAndRotation(-4F, -8.8F, 3F, -0.1F, 0F, -0.3F));
        p_body.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(187, 83).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(0.5F, -9.4F, -11.4F, 0F, 0.35F, 0F));
        p_body.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(200, 83).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(-0.5F, -9.4F, -8.7F, 0F, -0.35F, 0F));
        p_body.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(213, 83).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(0.5F, -9.4F, -6F, 0F, 0.35F, 0F));
        p_body.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(226, 83).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(-0.5F, -9.4F, -3.3F, 0F, -0.35F, 0F));
        p_body.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(239, 83).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(0.5F, -8.2F, -0.6F, 0F, 0.35F, 0F));
        p_body.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(0, 90).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(-0.5F, -8.2F, 2.1F, 0F, -0.35F, 0F));
        p_body.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(13, 90).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(0.5F, -8.2F, 4.8F, 0F, 0.35F, 0F));
        p_body.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(26, 90).mirror(false).addBox(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 3.2F),
                PartPose.offsetAndRotation(-0.5F, -8.2F, 7.5F, 0F, -0.35F, 0F));
        p_body.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(39, 90).mirror(false).addBox(-0.75F, -3.482F, -0.8F, 1.5F, 3.482F, 1.6F)
                        .texOffs(16, 110).mirror(false).addBox(-0.435F, -5.44F, -0.512F, 0.87F, 2.502F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -8.4F, -11.6F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(48, 90).mirror(false).addBox(-0.75F, -3.482F, -0.8F, 1.5F, 3.482F, 1.6F)
                        .texOffs(23, 110).mirror(false).addBox(-0.435F, -5.44F, -0.512F, 0.87F, 2.502F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -8.4F, -11.6F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(57, 90).mirror(false).addBox(-0.75F, -3.808F, -0.8F, 1.5F, 3.808F, 1.6F)
                        .texOffs(30, 110).mirror(false).addBox(-0.435F, -5.95F, -0.512F, 0.87F, 2.737F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -8.4F, -9.1F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(66, 90).mirror(false).addBox(-0.75F, -3.808F, -0.8F, 1.5F, 3.808F, 1.6F)
                        .texOffs(37, 110).mirror(false).addBox(-0.435F, -5.95F, -0.512F, 0.87F, 2.737F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -8.4F, -9.1F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(44, 110).mirror(false).addBox(-0.75F, -2.992F, -0.8F, 1.5F, 2.992F, 1.6F)
                        .texOffs(53, 110).mirror(false).addBox(-0.435F, -4.675F, -0.512F, 0.87F, 2.151F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -8.4F, -6.6F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(60, 110).mirror(false).addBox(-0.75F, -2.992F, -0.8F, 1.5F, 2.992F, 1.6F)
                        .texOffs(69, 110).mirror(false).addBox(-0.435F, -4.675F, -0.512F, 0.87F, 2.151F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -8.4F, -6.6F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(75, 90).mirror(false).addBox(-0.75F, -3.232F, -0.8F, 1.5F, 3.232F, 1.6F)
                        .texOffs(76, 110).mirror(false).addBox(-0.435F, -5.05F, -0.512F, 0.87F, 2.323F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -8.4F, -4.1F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(84, 90).mirror(false).addBox(-0.75F, -3.232F, -0.8F, 1.5F, 3.232F, 1.6F)
                        .texOffs(83, 110).mirror(false).addBox(-0.435F, -5.05F, -0.512F, 0.87F, 2.323F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -8.4F, -4.1F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(90, 110).mirror(false).addBox(-0.75F, -2.502F, -0.8F, 1.5F, 2.502F, 1.6F)
                        .texOffs(97, 122).mirror(false).addBox(-0.435F, -3.91F, -0.512F, 0.87F, 1.799F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -8.4F, -1.6F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(99, 110).mirror(false).addBox(-0.75F, -2.502F, -0.8F, 1.5F, 2.502F, 1.6F)
                        .texOffs(104, 122).mirror(false).addBox(-0.435F, -3.91F, -0.512F, 0.87F, 1.799F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -8.4F, -1.6F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(108, 110).mirror(false).addBox(-0.75F, -2.656F, -0.8F, 1.5F, 2.656F, 1.6F)
                        .texOffs(111, 122).mirror(false).addBox(-0.435F, -4.15F, -0.512F, 0.87F, 1.909F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -7.4F, 0.9F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(117, 110).mirror(false).addBox(-0.75F, -2.656F, -0.8F, 1.5F, 2.656F, 1.6F)
                        .texOffs(118, 122).mirror(false).addBox(-0.435F, -4.15F, -0.512F, 0.87F, 1.909F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -7.4F, 0.9F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(126, 110).mirror(false).addBox(-0.75F, -2.013F, -0.8F, 1.5F, 2.013F, 1.6F)
                        .texOffs(125, 122).mirror(false).addBox(-0.435F, -3.145F, -0.512F, 0.87F, 1.447F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -7.4F, 3.4F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(135, 110).mirror(false).addBox(-0.75F, -2.013F, -0.8F, 1.5F, 2.013F, 1.6F)
                        .texOffs(132, 122).mirror(false).addBox(-0.435F, -3.145F, -0.512F, 0.87F, 1.447F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -7.4F, 3.4F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(144, 110).mirror(false).addBox(-0.75F, -2.08F, -0.8F, 1.5F, 2.08F, 1.6F)
                        .texOffs(139, 122).mirror(false).addBox(-0.435F, -3.25F, -0.512F, 0.87F, 1.495F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -7.4F, 5.9F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(153, 110).mirror(false).addBox(-0.75F, -2.08F, -0.8F, 1.5F, 2.08F, 1.6F)
                        .texOffs(146, 122).mirror(false).addBox(-0.435F, -3.25F, -0.512F, 0.87F, 1.495F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -7.4F, 5.9F, -0.75F, 0F, -0.16F));
        p_body.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(153, 122).mirror(false).addBox(-0.75F, -1.523F, -0.8F, 1.5F, 1.523F, 1.6F)
                        .texOffs(162, 122).mirror(false).addBox(-0.435F, -2.38F, -0.512F, 0.87F, 1.095F, 1.024F),
                PartPose.offsetAndRotation(1.5F, -7.4F, 8.4F, -0.75F, 0F, 0.16F));
        p_body.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(169, 122).mirror(false).addBox(-0.75F, -1.523F, -0.8F, 1.5F, 1.523F, 1.6F)
                        .texOffs(178, 122).mirror(false).addBox(-0.435F, -2.38F, -0.512F, 0.87F, 1.095F, 1.024F),
                PartPose.offsetAndRotation(-1.5F, -7.4F, 8.4F, -0.75F, 0F, -0.16F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(220, 0).mirror(false).addBox(-5.4F, -6F, -6.4F, 10.8F, 10.4F, 7F)
                        .texOffs(11, 58).mirror(false).addBox(-4.4F, -6.8F, -5F, 8.8F, 1.4F, 5.4F)
                        .texOffs(222, 28).mirror(false).addBox(-4.4F, -3.6F, -8.6F, 8.8F, 7.6F, 3F)
                        .texOffs(92, 46).mirror(false).addBox(-3.6F, -2.4F, -11F, 7.2F, 6F, 3F)
                        .texOffs(42, 58).mirror(false).addBox(-3F, -1.7F, -12.8F, 6F, 5F, 2.4F)
                        .texOffs(61, 58).mirror(false).addBox(-3.5F, -2F, -13.8F, 7F, 5.4F, 1.4F)
                        .texOffs(0, 132).mirror(false).addBox(-2.9F, -2.3F, -14F, 5.8F, 0.7F, 1.4F)
                        .texOffs(17, 132).mirror(false).addBox(0.7F, -0.6F, -14F, 1.6F, 1.8F, 0.4F)
                        .texOffs(15, 140).mirror(false).addBox(0.5F, -0.9F, -14.1F, 2F, 0.5F, 0.5F)
                        .texOffs(54, 46).mirror(false).addBox(2.7F, 2.7F, -13F, 0.9F, 1.4F, 7.4F)
                        .texOffs(24, 132).mirror().addBox(-2.3F, -0.6F, -14F, 1.6F, 1.8F, 0.4F)
                        .texOffs(22, 140).mirror().addBox(-2.5F, -0.9F, -14.1F, 2F, 0.5F, 0.5F)
                        .texOffs(73, 46).mirror().addBox(-3.6F, 2.7F, -13F, 0.9F, 1.4F, 7.4F),
                PartPose.offsetAndRotation(0F, 1F, -12F, 0.25F, 0F, 0F));
        p_head.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(115, 46).mirror(false).addBox(-2F, -0.5F, -6.6F, 4F, 1.4F, 7F),
                PartPose.offsetAndRotation(0F, -4.9F, -6.2F, 0.42F, 0F, 0F));
        p_head.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(29, 140).mirror(false).addBox(-2.6F, -0.5F, -0.4F, 5.2F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, -2.9F, -8.8F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(44, 140).mirror(false).addBox(-2.4F, -0.5F, -0.4F, 4.8F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, -2.2F, -10.1F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(57, 140).mirror(false).addBox(-2.2F, -0.5F, -0.4F, 4.4F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, -1.5F, -11.4F, 0.5F, 0F, 0F));
        PartDefinition p_d120 = p_head.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(185, 122).mirror(false).addBox(-1.35F, -0.975F, -0.3F, 2.7F, 2.05F, 1F)
                        .texOffs(31, 132).mirror(false).addBox(-0.95F, -0.625F, -0.65F, 1.9F, 1.25F, 0.6F)
                        .texOffs(38, 132).mirror(false).addBox(-0.228F, -0.625F, -0.75F, 0.456F, 1.25F, 0.3F),
                PartPose.offsetAndRotation(3.5F, -2.9F, -8.6F, 0F, -0.45F, -0.38F));
        p_d120.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(194, 122).mirror(false).addBox(-1.09F, 0F, -0.64F, 2.18F, 1.53F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.765F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(43, 132).mirror(false).addBox(-1.65F, -0.75F, -0.95F, 3.3F, 1F, 1.9F)
                        .texOffs(56, 132).mirror(false).addBox(-1.05F, -1.25F, -0.4F, 2.3F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(3.5F, -3.875F, -8.7F, 0.12F, -0.45F, -0.48F));
        p_head.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(80, 58).mirror(false).addBox(-0.9F, -1.6F, -0.6F, 1.8F, 3.2F, 3.3F)
                        .texOffs(205, 122).mirror(false).addBox(-0.55F, -1F, 3F, 1.1F, 2F, 2F),
                PartPose.offsetAndRotation(5F, -2.6F, -4.8F, 0.18F, 0.42F, 0F));
        p_head.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(93, 58).mirror(false).addBox(-0.9F, -1.6F, -0.6F, 1.8F, 3.2F, 3.96F)
                        .texOffs(162, 110).mirror(false).addBox(-0.55F, -1F, 3.6F, 1.1F, 2F, 2.4F),
                PartPose.offsetAndRotation(5F, 0.4F, -4.8F, -0.045F, 0.42F, 0F));
        p_head.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(106, 58).mirror(false).addBox(-0.9F, -1.6F, -0.6F, 1.8F, 3.2F, 3.3F)
                        .texOffs(214, 122).mirror(false).addBox(-0.55F, -1F, 3F, 1.1F, 2F, 2F),
                PartPose.offsetAndRotation(5F, 3.2F, -4.8F, -0.315F, 0.42F, 0F));
        PartDefinition p_d125 = p_head.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(223, 122).mirror().addBox(-1.35F, -0.975F, -0.3F, 2.7F, 2.05F, 1F)
                        .texOffs(67, 132).mirror().addBox(-0.95F, -0.625F, -0.65F, 1.9F, 1.25F, 0.6F)
                        .texOffs(74, 132).mirror().addBox(-0.228F, -0.625F, -0.75F, 0.456F, 1.25F, 0.3F),
                PartPose.offsetAndRotation(-3.5F, -2.9F, -8.6F, 0F, 0.45F, 0.38F));
        p_d125.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(232, 122).mirror(false).addBox(-1.09F, 0F, -0.64F, 2.18F, 1.53F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.765F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(79, 132).mirror().addBox(-1.65F, -0.75F, -0.95F, 3.3F, 1F, 1.9F)
                        .texOffs(92, 132).mirror().addBox(-1.05F, -1.25F, -0.4F, 2.3F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-3.5F, -3.875F, -8.7F, 0.12F, 0.45F, 0.48F));
        p_head.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(119, 58).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.8F, 3.2F, 3.3F)
                        .texOffs(243, 122).mirror().addBox(-0.55F, -1F, 3F, 1.1F, 2F, 2F),
                PartPose.offsetAndRotation(-5F, -2.6F, -4.8F, 0.18F, -0.42F, 0F));
        p_head.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(132, 58).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.8F, 3.2F, 3.96F)
                        .texOffs(173, 110).mirror().addBox(-0.55F, -1F, 3.6F, 1.1F, 2F, 2.4F),
                PartPose.offsetAndRotation(-5F, 0.4F, -4.8F, -0.045F, -0.42F, 0F));
        p_head.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(145, 58).mirror().addBox(-0.9F, -1.6F, -0.6F, 1.8F, 3.2F, 3.3F)
                        .texOffs(0, 127).mirror().addBox(-0.55F, -1F, 3F, 1.1F, 2F, 2F),
                PartPose.offsetAndRotation(-5F, 3.2F, -4.8F, -0.315F, -0.42F, 0F));
        PartDefinition p_left_tusk = p_head.addOrReplaceChild("left_tusk", CubeListBuilder.create()
                        .texOffs(93, 90).mirror(false).addBox(-1.3F, -1.2F, -1.3F, 2.6F, 2.2F, 2.6F)
                        .texOffs(74, 75).mirror(false).addBox(-1F, -4.4F, -1F, 2F, 4.6F, 2F),
                PartPose.offsetAndRotation(3.5F, 3F, -11.2F, -0.15F, 0F, 0.72F));
        PartDefinition p_d130 = p_left_tusk.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(106, 90).mirror(false).addBox(-0.8F, -3.2F, -0.8F, 1.6F, 3.4F, 1.6F),
                PartPose.offsetAndRotation(0F, -4.2F, 0F, -0.15F, 0F, -0.32F));
        p_d130.addOrReplaceChild("left_tusk_tip", CubeListBuilder.create()
                        .texOffs(184, 110).mirror(false).addBox(-0.55F, -2.4F, -0.55F, 1.1F, 2.6F, 1.1F)
                        .texOffs(103, 132).mirror(false).addBox(-0.3F, -3.6F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.2F, 0F, -0.3F));
        p_head.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(193, 110).mirror(false).addBox(-0.55F, -2.4F, -0.55F, 1.1F, 2.6F, 1.1F)
                        .texOffs(70, 140).mirror(false).addBox(-0.3F, -3.2F, -0.3F, 0.6F, 1F, 0.6F),
                PartPose.offsetAndRotation(2.9F, 2.4F, -12.4F, 0.1F, 0F, 0.95F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(202, 110).mirror(false).addBox(-1.5F, -2.31F, -0.55F, 3F, 2.71F, 1.1F)
                        .texOffs(108, 132).mirror(false).addBox(-1.08F, -3.528F, -0.462F, 2.16F, 1.512F, 0.924F)
                        .texOffs(117, 132).mirror(false).addBox(-0.54F, -4.2F, -0.352F, 1.08F, 1.008F, 0.704F)
                        .texOffs(9, 127).mirror(false).addBox(-0.84F, -2.772F, -0.67F, 1.68F, 2.604F, 0.3F)
                        .texOffs(75, 140).mirror(false).addBox(0.9F, -1.764F, -0.33F, 0.72F, 0.7F, 0.77F),
                PartPose.offsetAndRotation(4.3F, -5.8F, -2.6F, 0.25F, -0.3F, 0.65F));
        p_left_ear.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(124, 132).mirror(false).addBox(-0.45F, -1.075F, -0.25F, 0.9F, 1.075F, 0.5F)
                        .texOffs(80, 140).mirror(false).addBox(-0.261F, -1.68F, -0.16F, 0.522F, 0.773F, 0.32F),
                PartPose.offsetAndRotation(-0.6F, 0.2F, -0.55F, -0.35F, 0F, -0.25F));
        p_left_ear.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(129, 132).mirror(false).addBox(-0.45F, -1.075F, -0.25F, 0.9F, 1.075F, 0.5F)
                        .texOffs(85, 140).mirror(false).addBox(-0.261F, -1.68F, -0.16F, 0.522F, 0.773F, 0.32F),
                PartPose.offsetAndRotation(0.6F, 0.2F, -0.55F, -0.35F, 0F, 0.25F));
        PartDefinition p_right_tusk = p_head.addOrReplaceChild("right_tusk", CubeListBuilder.create()
                        .texOffs(115, 90).mirror().addBox(-1.3F, -1.2F, -1.3F, 2.6F, 2.2F, 2.6F)
                        .texOffs(83, 75).mirror().addBox(-1F, -4.4F, -1F, 2F, 4.6F, 2F),
                PartPose.offsetAndRotation(-3.5F, 3F, -11.2F, -0.15F, 0F, -0.72F));
        PartDefinition p_d134 = p_right_tusk.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(128, 90).mirror().addBox(-0.8F, -3.2F, -0.8F, 1.6F, 3.4F, 1.6F),
                PartPose.offsetAndRotation(0F, -4.2F, 0F, -0.15F, 0F, 0.32F));
        p_d134.addOrReplaceChild("right_tusk_tip", CubeListBuilder.create()
                        .texOffs(213, 110).mirror().addBox(-0.55F, -2.4F, -0.55F, 1.1F, 2.6F, 1.1F)
                        .texOffs(134, 132).mirror().addBox(-0.3F, -3.6F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.2F, 0F, 0.3F));
        p_head.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(222, 110).mirror().addBox(-0.55F, -2.4F, -0.55F, 1.1F, 2.6F, 1.1F)
                        .texOffs(90, 140).mirror().addBox(-0.3F, -3.2F, -0.3F, 0.6F, 1F, 0.6F),
                PartPose.offsetAndRotation(-2.9F, 2.4F, -12.4F, 0.1F, 0F, -0.95F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(231, 110).mirror().addBox(-1.5F, -2.31F, -0.55F, 3F, 2.71F, 1.1F)
                        .texOffs(139, 132).mirror().addBox(-1.08F, -3.528F, -0.462F, 2.16F, 1.512F, 0.924F)
                        .texOffs(148, 132).mirror().addBox(-0.54F, -4.2F, -0.352F, 1.08F, 1.008F, 0.704F)
                        .texOffs(16, 127).mirror().addBox(-0.84F, -2.772F, -0.67F, 1.68F, 2.604F, 0.3F),
                PartPose.offsetAndRotation(-4.3F, -5.8F, -2.6F, 0.25F, 0.3F, -0.65F));
        p_right_ear.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(155, 132).mirror(false).addBox(-0.45F, -1.075F, -0.25F, 0.9F, 1.075F, 0.5F)
                        .texOffs(95, 140).mirror(false).addBox(-0.261F, -1.68F, -0.16F, 0.522F, 0.773F, 0.32F),
                PartPose.offsetAndRotation(0.6F, 0.2F, -0.55F, -0.35F, 0F, 0.25F));
        p_right_ear.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(160, 132).mirror(false).addBox(-0.45F, -1.075F, -0.25F, 0.9F, 1.075F, 0.5F)
                        .texOffs(100, 140).mirror(false).addBox(-0.261F, -1.68F, -0.16F, 0.522F, 0.773F, 0.32F),
                PartPose.offsetAndRotation(-0.6F, 0.2F, -0.55F, -0.35F, 0F, -0.25F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(158, 58).mirror(false).addBox(-3.2F, 0F, -3.52F, 6.4F, 2.2F, 4.12F)
                        .texOffs(137, 90).mirror(false).addBox(-2.2F, 0.1F, -6.4F, 4.4F, 1.804F, 3.2F)
                        .texOffs(242, 110).mirror(false).addBox(-1.32F, 1.54F, -5.76F, 2.64F, 0.99F, 3.84F)
                        .texOffs(183, 58).mirror(false).addBox(-1.9F, -0.25F, -6.1F, 3.8F, 0.5F, 6.4F)
                        .texOffs(156, 90).mirror(false).addBox(-1.188F, -0.6F, -5.504F, 2.376F, 0.5F, 4.992F)
                        .texOffs(92, 75).mirror(false).addBox(1.9F, -0.3F, -6.2F, 0.45F, 0.7F, 5.76F)
                        .texOffs(105, 140).mirror(false).addBox(1.65F, -0.75F, -4.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(110, 140).mirror(false).addBox(1.65F, -0.421F, -3.52F, 0.5F, 0.521F, 0.6F)
                        .texOffs(115, 140).mirror(false).addBox(1.65F, -0.537F, -2.24F, 0.5F, 0.637F, 0.6F)
                        .texOffs(107, 75).mirror().addBox(-2.35F, -0.3F, -6.2F, 0.45F, 0.7F, 5.76F)
                        .texOffs(120, 140).mirror().addBox(-2.15F, -0.75F, -4.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(125, 140).mirror().addBox(-2.15F, -0.421F, -3.52F, 0.5F, 0.521F, 0.6F)
                        .texOffs(130, 140).mirror().addBox(-2.15F, -0.537F, -2.24F, 0.5F, 0.637F, 0.6F),
                PartPose.offsetAndRotation(0F, 4.4F, -6F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(135, 140).mirror(false).addBox(-0.35F, -0.72F, -0.35F, 0.7F, 0.72F, 0.7F)
                        .texOffs(140, 140).mirror(false).addBox(-0.21F, -1.2F, -0.21F, 0.42F, 0.6F, 0.42F),
                PartPose.offsetAndRotation(1.65F, 0.1F, -5.9F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(145, 140).mirror(false).addBox(-0.35F, -0.72F, -0.35F, 0.7F, 0.72F, 0.7F)
                        .texOffs(150, 140).mirror(false).addBox(-0.21F, -1.2F, -0.21F, 0.42F, 0.6F, 0.42F),
                PartPose.offsetAndRotation(-1.65F, 0.1F, -5.9F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(0, 116).mirror(false).addBox(-0.7F, 0F, -0.55F, 1.4F, 2.365F, 1.1F)
                        .texOffs(165, 132).mirror(false).addBox(-0.406F, 1.996F, -0.352F, 0.812F, 1.7F, 0.704F),
                PartPose.offsetAndRotation(-1.2F, 1.8F, -4.5F, 0.4F, 0F, 0.08F));
        p_jaw.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(9, 116).mirror(false).addBox(-0.7F, 0F, -0.55F, 1.4F, 2.816F, 1.1F)
                        .texOffs(23, 127).mirror(false).addBox(-0.406F, 2.376F, -0.352F, 0.812F, 2.024F, 0.704F),
                PartPose.offsetAndRotation(0F, 1.8F, -5F, 0.4F, 0F, 0F));
        p_jaw.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(18, 116).mirror(false).addBox(-0.7F, 0F, -0.55F, 1.4F, 2.365F, 1.1F)
                        .texOffs(170, 132).mirror(false).addBox(-0.406F, 1.996F, -0.352F, 0.812F, 1.7F, 0.704F),
                PartPose.offsetAndRotation(1.2F, 1.8F, -4.5F, 0.4F, 0F, -0.08F));
        PartDefinition p_left_front_leg = p_body.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(0, 46).mirror(false).addBox(-2.8F, 0F, -3.3F, 5.6F, 3.121F, 6.6F)
                        .texOffs(138, 46).mirror(false).addBox(-2.1F, 2.321F, -2.4F, 4.2F, 3.121F, 4.8F),
                PartPose.offsetAndRotation(5F, 3.4F, -7.5F, 0.41F, 0F, 0F));
        PartDefinition p_left_front_shin = p_left_front_leg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(122, 75).mirror(false).addBox(-1.85F, 0F, -1.95F, 3.7F, 2.466F, 3.9F)
                        .texOffs(173, 90).mirror(false).addBox(-1.35F, 1.666F, -1.4F, 2.7F, 2.466F, 2.8F),
                PartPose.offsetAndRotation(0F, 5.242F, 0F, -0.66F, 0F, 0F));
        PartDefinition p_d143 = p_left_front_shin.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(27, 116).mirror(false).addBox(-1.25F, 0F, -1.3F, 2.5F, 1.374F, 2.6F)
                        .texOffs(40, 116).mirror(false).addBox(-1.35F, 0.574F, -1.4F, 2.7F, 1.374F, 2.8F),
                PartPose.offsetAndRotation(0F, 3.931F, 0F, 0.4F, 0F, 0F));
        PartDefinition p_d144 = p_d143.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(186, 90).mirror(false).addBox(-1.8F, 0.72F, -2.232F, 1.72F, 1.68F, 3.96F)
                        .texOffs(175, 132).mirror(false).addBox(-1.512F, 1.44F, -2.952F, 1.08F, 0.96F, 1.08F)
                        .texOffs(199, 90).mirror(false).addBox(0.08F, 0.72F, -2.232F, 1.72F, 1.68F, 3.96F)
                        .texOffs(184, 132).mirror(false).addBox(0.368F, 1.44F, -2.952F, 1.08F, 0.96F, 1.08F)
                        .texOffs(155, 140).mirror(false).addBox(-1.26F, 1.08F, 1.512F, 2.52F, 0.84F, 0.9F),
                PartPose.offsetAndRotation(0F, 1.747F, 0F, -0.1F, 0F, 0F));
        p_d144.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(193, 132).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(200, 132).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(1.222F, -0.36F, -0.89F, -0.206F, 0F, -0.283F));
        p_d144.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(207, 132).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(214, 132).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(1.348F, -0.36F, 0.686F, 0.159F, 0F, -0.312F));
        p_d144.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(221, 132).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(228, 132).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(0F, -0.36F, 1.512F, 0.35F, 0F, 0F));
        p_d144.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(235, 132).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(242, 132).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(-1.348F, -0.36F, 0.686F, 0.159F, 0F, 0.312F));
        p_d144.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(249, 132).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(0, 136).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(-1.222F, -0.36F, -0.89F, -0.206F, 0F, 0.283F));
        p_left_front_leg.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(28, 127).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(35, 127).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-1.2F, 3.4F, 2.2F, 0.55F, 0F, 0F));
        p_left_front_leg.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(42, 127).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(49, 127).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(1.2F, 3.4F, 2.2F, 0.55F, 0F, 0F));
        PartDefinition p_left_hind_leg = p_body.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(135, 28).mirror(false).addBox(-2.7F, 0F, -3.7F, 5.4F, 3.318F, 7.4F)
                        .texOffs(159, 46).mirror(false).addBox(-2.1F, 2.518F, -2.5F, 4.2F, 3.318F, 5F),
                PartPose.offsetAndRotation(5F, 2F, 8F, -0.35F, 0F, 0F));
        PartDefinition p_left_hind_shin = p_left_hind_leg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .texOffs(139, 75).mirror(false).addBox(-1.8F, 0F, -2F, 3.6F, 2.55F, 4F)
                        .texOffs(212, 90).mirror(false).addBox(-1.3F, 1.75F, -1.35F, 2.6F, 2.55F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.636F, 0F, 1.02F, 0F, 0F));
        PartDefinition p_d152 = p_left_hind_shin.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(53, 116).mirror(false).addBox(-1.2F, 0F, -1.3F, 2.4F, 1.909F, 2.6F)
                        .texOffs(66, 116).mirror(false).addBox(-1.25F, 1.109F, -1.3F, 2.5F, 1.909F, 2.6F),
                PartPose.offsetAndRotation(0F, 4.099F, 0F, -0.8F, 0F, 0F));
        PartDefinition p_d153 = p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(225, 90).mirror(false).addBox(-1.7F, 0.69F, -2.108F, 1.62F, 1.61F, 3.74F)
                        .texOffs(7, 136).mirror(false).addBox(-1.428F, 1.38F, -2.788F, 1.02F, 0.92F, 1.02F)
                        .texOffs(238, 90).mirror(false).addBox(0.08F, 0.69F, -2.108F, 1.62F, 1.61F, 3.74F)
                        .texOffs(16, 136).mirror(false).addBox(0.352F, 1.38F, -2.788F, 1.02F, 0.92F, 1.02F)
                        .texOffs(164, 140).mirror(false).addBox(-1.19F, 1.035F, 1.428F, 2.38F, 0.805F, 0.85F),
                PartPose.offsetAndRotation(0F, 2.818F, 0F, 0.18F, 0F, 0F));
        p_d153.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(25, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(32, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(1.155F, -0.345F, -0.84F, -0.206F, 0F, -0.283F));
        p_d153.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(37, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(44, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(1.273F, -0.345F, 0.648F, 0.159F, 0F, -0.312F));
        p_d153.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(49, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(56, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(0F, -0.345F, 1.428F, 0.35F, 0F, 0F));
        p_d153.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(61, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(68, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(-1.273F, -0.345F, 0.648F, 0.159F, 0F, 0.312F));
        p_d153.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(73, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(80, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(-1.155F, -0.345F, -0.84F, -0.206F, 0F, 0.283F));
        p_left_hind_leg.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(79, 116).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 3.072F, 1F)
                        .texOffs(56, 127).mirror(false).addBox(-0.58F, 2.592F, -0.32F, 1.16F, 2.208F, 0.64F),
                PartPose.offsetAndRotation(-1.2F, 2.4F, 3F, 0.7F, 0F, 0F));
        p_left_hind_leg.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(86, 116).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 3.072F, 1F)
                        .texOffs(63, 127).mirror(false).addBox(-0.58F, 2.592F, -0.32F, 1.16F, 2.208F, 0.64F),
                PartPose.offsetAndRotation(1.2F, 2.4F, 3F, 0.7F, 0F, 0F));
        PartDefinition p_right_front_leg = p_body.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(27, 46).mirror().addBox(-2.8F, 0F, -3.3F, 5.6F, 3.121F, 6.6F)
                        .texOffs(180, 46).mirror().addBox(-2.1F, 2.321F, -2.4F, 4.2F, 3.121F, 4.8F),
                PartPose.offsetAndRotation(-5F, 3.4F, -7.5F, 0.41F, 0F, 0F));
        PartDefinition p_right_front_shin = p_right_front_leg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(156, 75).mirror().addBox(-1.85F, 0F, -1.95F, 3.7F, 2.466F, 3.9F)
                        .texOffs(0, 97).mirror().addBox(-1.35F, 1.666F, -1.4F, 2.7F, 2.466F, 2.8F),
                PartPose.offsetAndRotation(0F, 5.242F, 0F, -0.66F, 0F, 0F));
        PartDefinition p_d161 = p_right_front_shin.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(93, 116).mirror().addBox(-1.25F, 0F, -1.3F, 2.5F, 1.374F, 2.6F)
                        .texOffs(106, 116).mirror().addBox(-1.35F, 0.574F, -1.4F, 2.7F, 1.374F, 2.8F),
                PartPose.offsetAndRotation(0F, 3.931F, 0F, 0.4F, 0F, 0F));
        PartDefinition p_d162 = p_d161.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(13, 97).mirror().addBox(-1.8F, 0.72F, -2.232F, 1.72F, 1.68F, 3.96F)
                        .texOffs(85, 136).mirror().addBox(-1.512F, 1.44F, -2.952F, 1.08F, 0.96F, 1.08F)
                        .texOffs(26, 97).mirror().addBox(0.08F, 0.72F, -2.232F, 1.72F, 1.68F, 3.96F)
                        .texOffs(94, 136).mirror().addBox(0.368F, 1.44F, -2.952F, 1.08F, 0.96F, 1.08F)
                        .texOffs(173, 140).mirror().addBox(-1.26F, 1.08F, 1.512F, 2.52F, 0.84F, 0.9F),
                PartPose.offsetAndRotation(0F, 1.747F, 0F, -0.1F, 0F, 0F));
        p_d162.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(103, 136).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(110, 136).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(1.222F, -0.36F, -0.89F, -0.206F, 0F, -0.283F));
        p_d162.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(117, 136).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(124, 136).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(1.348F, -0.36F, 0.686F, 0.159F, 0F, -0.312F));
        p_d162.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(131, 136).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(138, 136).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(0F, -0.36F, 1.512F, 0.35F, 0F, 0F));
        p_d162.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(145, 136).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(152, 136).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(-1.348F, -0.36F, 0.686F, 0.159F, 0F, 0.312F));
        p_d162.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(159, 136).mirror(false).addBox(-0.9F, 0F, -0.3F, 1.8F, 1.459F, 0.6F)
                        .texOffs(166, 136).mirror(false).addBox(-0.522F, 1.231F, -0.192F, 1.044F, 1.049F, 0.384F),
                PartPose.offsetAndRotation(-1.222F, -0.36F, -0.89F, -0.206F, 0F, 0.283F));
        p_right_front_leg.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(70, 127).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(77, 127).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(-1.2F, 3.4F, 2.2F, 0.55F, 0F, 0F));
        p_right_front_leg.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(84, 127).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 2.944F, 1F)
                        .texOffs(91, 127).mirror(false).addBox(-0.58F, 2.484F, -0.32F, 1.16F, 2.116F, 0.64F),
                PartPose.offsetAndRotation(1.2F, 3.4F, 2.2F, 0.55F, 0F, 0F));
        PartDefinition p_right_hind_leg = p_body.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(164, 28).mirror().addBox(-2.7F, 0F, -3.7F, 5.4F, 3.318F, 7.4F)
                        .texOffs(201, 46).mirror().addBox(-2.1F, 2.518F, -2.5F, 4.2F, 3.318F, 5F),
                PartPose.offsetAndRotation(-5F, 2F, 8F, -0.35F, 0F, 0F));
        PartDefinition p_right_hind_shin = p_right_hind_leg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(173, 75).mirror().addBox(-1.8F, 0F, -2F, 3.6F, 2.55F, 4F)
                        .texOffs(39, 97).mirror().addBox(-1.3F, 1.75F, -1.35F, 2.6F, 2.55F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.636F, 0F, 1.02F, 0F, 0F));
        PartDefinition p_d170 = p_right_hind_shin.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(119, 116).mirror().addBox(-1.2F, 0F, -1.3F, 2.4F, 1.909F, 2.6F)
                        .texOffs(132, 116).mirror().addBox(-1.25F, 1.109F, -1.3F, 2.5F, 1.909F, 2.6F),
                PartPose.offsetAndRotation(0F, 4.099F, 0F, -0.8F, 0F, 0F));
        PartDefinition p_d171 = p_d170.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(52, 97).mirror().addBox(-1.7F, 0.69F, -2.108F, 1.62F, 1.61F, 3.74F)
                        .texOffs(173, 136).mirror().addBox(-1.428F, 1.38F, -2.788F, 1.02F, 0.92F, 1.02F)
                        .texOffs(65, 97).mirror().addBox(0.08F, 0.69F, -2.108F, 1.62F, 1.61F, 3.74F)
                        .texOffs(182, 136).mirror().addBox(0.352F, 1.38F, -2.788F, 1.02F, 0.92F, 1.02F)
                        .texOffs(182, 140).mirror().addBox(-1.19F, 1.035F, 1.428F, 2.38F, 0.805F, 0.85F),
                PartPose.offsetAndRotation(0F, 2.818F, 0F, 0.18F, 0F, 0F));
        p_d171.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(191, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(198, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(1.155F, -0.345F, -0.84F, -0.206F, 0F, -0.283F));
        p_d171.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(203, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(210, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(1.273F, -0.345F, 0.648F, 0.159F, 0F, -0.312F));
        p_d171.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(215, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(222, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(0F, -0.345F, 1.428F, 0.35F, 0F, 0F));
        p_d171.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(227, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(234, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(-1.273F, -0.345F, 0.648F, 0.159F, 0F, 0.312F));
        p_d171.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(239, 136).mirror(false).addBox(-0.85F, 0F, -0.3F, 1.7F, 1.398F, 0.6F)
                        .texOffs(246, 136).mirror(false).addBox(-0.493F, 1.18F, -0.192F, 0.986F, 1.005F, 0.384F),
                PartPose.offsetAndRotation(-1.155F, -0.345F, -0.84F, -0.206F, 0F, 0.283F));
        p_right_hind_leg.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(145, 116).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 3.072F, 1F)
                        .texOffs(98, 127).mirror(false).addBox(-0.58F, 2.592F, -0.32F, 1.16F, 2.208F, 0.64F),
                PartPose.offsetAndRotation(-1.2F, 2.4F, 3F, 0.7F, 0F, 0F));
        p_right_hind_leg.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(152, 116).mirror(false).addBox(-1F, 0F, -0.5F, 2F, 3.072F, 1F)
                        .texOffs(105, 127).mirror(false).addBox(-0.58F, 2.592F, -0.32F, 1.16F, 2.208F, 0.64F),
                PartPose.offsetAndRotation(1.2F, 2.4F, 3F, 0.7F, 0F, 0F));
        PartDefinition p_tail = p_body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(190, 75).mirror(false).addBox(-0.7F, 0F, -0.7F, 1.4F, 4.4F, 1.4F)
                        .texOffs(112, 127).mirror(false).addBox(-1F, 3.2F, -1F, 2F, 1.2F, 2F),
                PartPose.offsetAndRotation(0F, -3.4F, 12.6F, 0.6F, 0F, 0F));
        p_tail.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(121, 127).mirror(false).addBox(-0.55F, 0F, -0.4F, 1.1F, 2.304F, 0.8F)
                        .texOffs(251, 136).mirror(false).addBox(-0.319F, 1.944F, -0.256F, 0.638F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(0F, 3.6F, 0.4F, 0.3F, 0F, 0F));
        p_tail.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(128, 127).mirror(false).addBox(-0.55F, 0F, -0.4F, 1.1F, 2.304F, 0.8F)
                        .texOffs(0, 140).mirror(false).addBox(-0.319F, 1.944F, -0.256F, 0.638F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(0.4F, 3.6F, 0F, 0F, 0F, -0.3F));
        p_tail.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(135, 127).mirror(false).addBox(-0.55F, 0F, -0.4F, 1.1F, 2.304F, 0.8F)
                        .texOffs(5, 140).mirror(false).addBox(-0.319F, 1.944F, -0.256F, 0.638F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(0F, 3.6F, -0.4F, -0.3F, 0F, 0F));
        p_tail.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(142, 127).mirror(false).addBox(-0.55F, 0F, -0.4F, 1.1F, 2.304F, 0.8F)
                        .texOffs(10, 140).mirror(false).addBox(-0.319F, 1.944F, -0.256F, 0.638F, 1.656F, 0.512F),
                PartPose.offsetAndRotation(-0.4F, 3.6F, 0F, 0F, 0F, 0.3F));
        return LayerDefinition.create(mesh, 256, 256);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(TuskedRampagerEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean charging = e.beastState() == TuskedRampagerEntity.STATE_CHARGING;
        float amt = charging ? 1F : Math.min(1F, limbSwingAmount);
        float w = (charging ? age * 0.9F : limbSwing * 0.8F);
        if (charging) {
            // gallop: front pair, then back pair; the spine flexes, the head stays low and level
            float flex = Mth.sin(w);
            lf.xRot += Mth.cos(w) * 1.0F; rf.xRot += Mth.cos(w + 0.4F) * 1.0F;
            lh.xRot -= Mth.cos(w + 0.3F) * 0.9F; rh.xRot -= Mth.cos(w + 0.7F) * 0.9F;
            body.y -= Math.max(0F, flex) * 1.5F;
            body.xRot += flex * 0.06F;
            head.xRot += 0.35F;
            leftEar.xRot -= 0.9F; rightEar.xRot -= 0.9F;
        } else {
            float a = Mth.cos(w) * 0.6F * amt;
            lf.xRot += a; rh.xRot += a; rf.xRot -= a; lh.xRot -= a;
            lfs.xRot += Math.max(0F, Mth.sin(w)) * 0.4F * amt;
            rfs.xRot += Math.max(0F, -Mth.sin(w)) * 0.4F * amt;
            body.y -= Math.abs(Mth.sin(w)) * 0.7F * amt;
            body.zRot += Mth.sin(w) * 0.03F * amt;
        }
        float breath = CreatureLife.breath(e, age);
        body.xRot += breath * 0.012F;
        jaw.xRot += 0.05F + breath * 0.03F;
        leftEar.zRot += Mth.sin(age * 0.23F) * 0.1F;
        rightEar.zRot -= Mth.sin(age * 0.19F + 2F) * 0.1F;
        tail.zRot += Mth.sin(age * 0.5F) * 0.35F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.35F;
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.3F;

        if (e.beastState() == TuskedRampagerEntity.STATE_DAZED) {
            body.zRot += Mth.sin(age * 0.35F) * 0.12F;              // reeling on its legs
            head.xRot += 0.45F;
            head.zRot += Mth.sin(age * 0.35F + 1F) * 0.25F;
            jaw.xRot += 0.3F;
            lf.zRot += 0.2F; rf.zRot -= 0.2F;
        }

        float t = BeastAnim.phaseT(e, age, 8F);
        String atk = e.syncedAttackId();
        if ("rampage_charge".equals(atk) && BeastAnim.coiling(e)) {
            head.xRot += 0.5F * t;
            body.xRot += 0.1F * t;
            body.y += 1.2F * t;
            float scrape = Mth.sin(age * 0.7F);                   // the front hoof paws the ground
            rf.xRot += -0.6F * t + scrape * 0.7F * t;
            rfs.xRot += Math.max(0F, scrape) * 0.6F * t;
            lh.xRot -= 0.3F * t; rh.xRot -= 0.3F * t;
        } else if ("tusk_hook".equals(atk)) {
            if (BeastAnim.coiling(e)) {
                head.yRot += 0.5F * t; head.xRot += 0.45F * t;
                body.yRot += 0.12F * t;
            } else if (BeastAnim.releasing(e)) {
                head.yRot -= 0.55F; head.xRot -= 0.45F;
                body.yRot -= 0.12F;
                jaw.xRot += 0.4F * (1F - t);
            }
        }
        if (e.syncedAttackPhase() == EnemyAttackPhase.STAGGER) {
            body.zRot += 0.15F; head.xRot += 0.3F;
        }

        float f = BeastAnim.flinch(e, age) * 0.6F;
        body.xRot -= f * 0.15F; head.xRot -= f * 0.25F;
        float d = BeastAnim.death(e, age);
        BeastAnim.curl(d, lf, rf, lh, rh);
        head.xRot += d * 0.6F;
        CreatureLife.animate(root, e, age, yaw, pitch);
    }
}
