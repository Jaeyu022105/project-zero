package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.glasswing.GlasswingEntity;
import com.projectzero.mobs.glasswing.GlasswingRules;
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
 * Glasswing, the Crystal Dragon (built in {@code tools/mobs/glasswing.py}). A low, prowling walk with the neck
 * swaying against the tail; wings whose blades fan out one after another to fly and stack shut to walk; keyed poses
 * for every attack in {@code enemy_attacks/glasswing/}. Every pose is a target the drawn one eases toward per entity,
 * and the neck, tail and blades trail behind it, so nothing snaps.
 */
public class GlasswingModel extends HierarchicalModel<GlasswingEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("glasswing"), "main");
    private static final int FINS = 8, NECKS = 4, TAILS = 6;

    private final ModelPart root, body, hips, head, jaw;
    private final ModelPart[] neck = new ModelPart[NECKS], tail = new ModelPart[TAILS], fan = new ModelPart[5];
    /** Index 0 is the left side, 1 the right. */
    private final ModelPart[] wing = new ModelPart[2], fore = new ModelPart[2];
    private final ModelPart[][] fin = new ModelPart[2][FINS], crest = new ModelPart[2][3];
    private final ModelPart[] arm = new ModelPart[2], armLow = new ModelPart[2], hand = new ModelPart[2];
    private final ModelPart[] leg = new ModelPart[2], legLow = new ModelPart[2], foot = new ModelPart[2];

    public GlasswingModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        hips = body.getChild("hips");
        ModelPart p = body;
        for (int i = 0; i < NECKS; i++) p = neck[i] = p.getChild("neck" + i);
        head = p.getChild("head");
        jaw = head.getChild("jaw");
        p = hips;
        for (int i = 0; i < TAILS; i++) p = tail[i] = p.getChild("tail" + i);
        for (int i = 0; i < 5; i++) fan[i] = p.getChild("fan" + i);
        for (int s = 0; s < 2; s++) {
            String side = s == 0 ? "left" : "right";
            wing[s] = body.getChild(side + "_wing");
            fore[s] = wing[s].getChild(side + "_wing_fore");
            for (int i = 0; i < FINS; i++) fin[s][i] = (i >= 3 ? fore[s] : wing[s]).getChild(side + "_fin" + i);
            for (int i = 0; i < 3; i++) crest[s][i] = head.getChild(side + "_crest" + i);
            arm[s] = body.getChild(side + "_arm");
            armLow[s] = arm[s].getChild(side + "_arm_lower");
            hand[s] = armLow[s].getChild(side + "_arm_foot");
            leg[s] = hips.getChild(side + "_leg");
            legLow[s] = leg[s].getChild(side + "_leg_lower");
            foot[s] = legLow[s].getChild(side + "_leg_foot");
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/glasswing.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-6.5F, -6.5F, -13F, 13F, 13F, 15F)
                        .texOffs(262, 29).mirror(false).addBox(-5.4F, 5.4F, -12.4F, 10.8F, 2.2F, 14F)
                        .texOffs(0, 67).mirror(false).addBox(-5F, -7.8F, -12F, 10F, 2F, 13F)
                        .texOffs(438, 98).mirror().addBox(-6.7F, -1F, -10F, 0.3F, 0.8F, 9F)
                        .texOffs(268, 122).mirror().addBox(-6.7F, 1.6F, -8F, 0.3F, 0.7F, 7F)
                        .texOffs(459, 98).mirror(false).addBox(6.4F, -1F, -10F, 0.3F, 0.8F, 9F)
                        .texOffs(285, 122).mirror(false).addBox(6.4F, 1.6F, -8F, 0.3F, 0.7F, 7F),
                PartPose.offsetAndRotation(0F, 4.9F, -2F, 0F, 0F, 0F));
        PartDefinition p_hips = p_body.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(57, 0).mirror(false).addBox(-5F, -5.4F, 0F, 10F, 11F, 12F)
                        .texOffs(417, 67).mirror(false).addBox(-4.2F, 4.6F, 0F, 8.4F, 1.8F, 12F)
                        .texOffs(102, 0).mirror(false).addBox(-5.8F, -5.8F, 11F, 11.6F, 11.6F, 10F)
                        .texOffs(147, 0).mirror(false).addBox(-4F, -6.6F, 0.5F, 8F, 1.8F, 19F),
                PartPose.offsetAndRotation(0F, 0F, 1.5F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("hip_fin0", CubeListBuilder.create()
                        .texOffs(21, 141).mirror(false).addBox(-1.9F, -3.15F, -0.6F, 3.8F, 3.15F, 1.2F)
                        .texOffs(46, 155).mirror(false).addBox(-1.558F, -5.85F, -0.468F, 3.116F, 2.85F, 0.936F)
                        .texOffs(223, 155).mirror(false).addBox(-0.95F, -7.5F, -0.336F, 1.9F, 1.8F, 0.672F),
                PartPose.offsetAndRotation(0F, -5.8F, 5F, -0.95F, 0F, 0F));
        p_hips.addOrReplaceChild("hip_fin1", CubeListBuilder.create()
                        .texOffs(0, 149).mirror(false).addBox(-1.7F, -2.73F, -0.6F, 3.4F, 2.73F, 1.2F)
                        .texOffs(57, 155).mirror(false).addBox(-1.394F, -5.07F, -0.468F, 2.788F, 2.47F, 0.936F)
                        .texOffs(230, 155).mirror(false).addBox(-0.85F, -6.5F, -0.336F, 1.7F, 1.56F, 0.672F),
                PartPose.offsetAndRotation(0F, -5.8F, 10F, -0.95F, 0F, 0F));
        p_hips.addOrReplaceChild("hip_fin2", CubeListBuilder.create()
                        .texOffs(13, 149).mirror(false).addBox(-1.5F, -2.52F, -0.6F, 3F, 2.52F, 1.2F)
                        .texOffs(66, 155).mirror(false).addBox(-1.23F, -4.68F, -0.468F, 2.46F, 2.28F, 0.936F)
                        .texOffs(237, 155).mirror(false).addBox(-0.75F, -6F, -0.336F, 1.5F, 1.44F, 0.672F),
                PartPose.offsetAndRotation(0F, -5.8F, 15F, -0.95F, 0F, 0F));
        PartDefinition p_left_leg = p_hips.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(325, 0).mirror(false).addBox(-3.3F, -2.5F, -3.9F, 6.6F, 11F, 7.8F)
                        .texOffs(276, 49).mirror(false).addBox(0.2F, -3.2F, -4.3F, 3.7F, 6.2F, 8.2F),
                PartPose.offsetAndRotation(5.6F, 3F, 15.5F, -0.42F, 0F, -0.1F));
        PartDefinition p_left_leg_lower = p_left_leg.addOrReplaceChild("left_leg_lower", CubeListBuilder.create()
                        .texOffs(460, 67).mirror(false).addBox(-2.5F, -0.5F, -2.5F, 5F, 8.6F, 5F),
                PartPose.offsetAndRotation(0F, 7.6F, 0.8F, 0.86F, 0F, 0.1F));
        p_left_leg_lower.addOrReplaceChild("left_leg_spur", CubeListBuilder.create()
                        .texOffs(24, 149).mirror(false).addBox(-1.1F, -0.4F, 0F, 2.2F, 0.8F, 3.36F)
                        .texOffs(39, 149).mirror(false).addBox(-0.902F, -0.312F, 3.2F, 1.804F, 0.624F, 3.04F)
                        .texOffs(244, 155).mirror(false).addBox(-0.55F, -0.224F, 6.08F, 1.1F, 0.448F, 1.92F),
                PartPose.offsetAndRotation(0F, 1F, 2.1F, 0.7F, 0F, 0F));
        p_left_leg_lower.addOrReplaceChild("left_leg_foot", CubeListBuilder.create()
                        .texOffs(480, 98).mirror(false).addBox(-3F, 0F, -4.2F, 6F, 2.4F, 6.6F)
                        .texOffs(52, 149).mirror(false).addBox(-2.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(63, 149).mirror(false).addBox(-0.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(74, 149).mirror(false).addBox(1.3F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, -0.44F, 0F, 0F));
        PartDefinition p_right_leg = p_hips.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(356, 0).mirror().addBox(-3.3F, -2.5F, -3.9F, 6.6F, 11F, 7.8F)
                        .texOffs(303, 49).mirror().addBox(-3.9F, -3.2F, -4.3F, 3.7F, 6.2F, 8.2F),
                PartPose.offsetAndRotation(-5.6F, 3F, 15.5F, -0.42F, 0F, 0.1F));
        PartDefinition p_right_leg_lower = p_right_leg.addOrReplaceChild("right_leg_lower", CubeListBuilder.create()
                        .texOffs(481, 67).mirror().addBox(-2.5F, -0.5F, -2.5F, 5F, 8.6F, 5F),
                PartPose.offsetAndRotation(0F, 7.6F, 0.8F, 0.86F, 0F, -0.1F));
        p_right_leg_lower.addOrReplaceChild("right_leg_spur", CubeListBuilder.create()
                        .texOffs(85, 149).mirror().addBox(-1.1F, -0.4F, 0F, 2.2F, 0.8F, 3.36F)
                        .texOffs(100, 149).mirror().addBox(-0.902F, -0.312F, 3.2F, 1.804F, 0.624F, 3.04F)
                        .texOffs(253, 155).mirror().addBox(-0.55F, -0.224F, 6.08F, 1.1F, 0.448F, 1.92F),
                PartPose.offsetAndRotation(0F, 1F, 2.1F, 0.7F, 0F, 0F));
        p_right_leg_lower.addOrReplaceChild("right_leg_foot", CubeListBuilder.create()
                        .texOffs(0, 111).mirror().addBox(-3F, 0F, -4.2F, 6F, 2.4F, 6.6F)
                        .texOffs(113, 149).mirror().addBox(-2.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(124, 149).mirror().addBox(-0.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(135, 149).mirror().addBox(1.3F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, -0.44F, 0F, 0F));
        PartDefinition p_tail0 = p_hips.addOrReplaceChild("tail0", CubeListBuilder.create()
                        .texOffs(202, 0).mirror(false).addBox(-4.2F, -4.2F, -1F, 8.4F, 8.4F, 12F)
                        .texOffs(42, 83).mirror(false).addBox(-3.5F, 3.4F, 0F, 7F, 1.3F, 11F),
                PartPose.offsetAndRotation(0F, -1F, 19.5F, -0.24F, 0F, 0F));
        p_tail0.addOrReplaceChild("tail_fin0", CubeListBuilder.create()
                        .texOffs(75, 155).mirror(false).addBox(-1.764F, -2.772F, -0.5F, 3.528F, 2.772F, 1F)
                        .texOffs(86, 155).mirror(false).addBox(-1.446F, -5.148F, -0.39F, 2.893F, 2.508F, 0.78F)
                        .texOffs(262, 155).mirror(false).addBox(-0.882F, -6.6F, -0.28F, 1.764F, 1.584F, 0.56F),
                PartPose.offsetAndRotation(0F, -3.7F, 5.5F, -1.05F, 0F, 0F));
        PartDefinition p_tail1 = p_tail0.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(387, 0).mirror(false).addBox(-3.5F, -3.5F, -1F, 7F, 7F, 12F)
                        .texOffs(79, 83).mirror(false).addBox(-2.8F, 2.7F, 0F, 5.6F, 1.3F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 10.4F, -0.02F, 0F, 0F));
        p_tail1.addOrReplaceChild("tail_fin1", CubeListBuilder.create()
                        .texOffs(95, 155).mirror(false).addBox(-1.47F, -2.562F, -0.5F, 2.94F, 2.562F, 1F)
                        .texOffs(104, 155).mirror(false).addBox(-1.205F, -4.758F, -0.39F, 2.411F, 2.318F, 0.78F)
                        .texOffs(269, 155).mirror(false).addBox(-0.735F, -6.1F, -0.28F, 1.47F, 1.464F, 0.56F),
                PartPose.offsetAndRotation(0F, -3F, 5.5F, -1.05F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(29, 29).mirror(false).addBox(-2.9F, -2.9F, -1F, 5.8F, 5.8F, 12F)
                        .texOffs(114, 83).mirror(false).addBox(-2.2F, 2.1F, 0F, 4.4F, 1.3F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 10.4F, 0.08F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail_fin2", CubeListBuilder.create()
                        .texOffs(113, 155).mirror(false).addBox(-1.218F, -2.352F, -0.5F, 2.436F, 2.352F, 1F)
                        .texOffs(122, 155).mirror(false).addBox(-0.999F, -4.368F, -0.39F, 1.998F, 2.128F, 0.78F)
                        .texOffs(276, 155).mirror(false).addBox(-0.609F, -5.6F, -0.28F, 1.218F, 1.344F, 0.56F),
                PartPose.offsetAndRotation(0F, -2.4F, 5.5F, -1.05F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(313, 29).mirror(false).addBox(-2.3F, -2.3F, -1F, 4.6F, 4.6F, 12F)
                        .texOffs(147, 83).mirror(false).addBox(-1.6F, 1.5F, 0F, 3.2F, 1.3F, 11F),
                PartPose.offsetAndRotation(0F, 0F, 10.4F, 0.1F, 0F, 0F));
        p_tail3.addOrReplaceChild("tail_fin3", CubeListBuilder.create()
                        .texOffs(129, 155).mirror(false).addBox(-0.966F, -2.142F, -0.5F, 1.932F, 2.142F, 1F)
                        .texOffs(283, 155).mirror(false).addBox(-0.792F, -3.978F, -0.39F, 1.584F, 1.938F, 0.78F)
                        .texOffs(290, 155).mirror(false).addBox(-0.483F, -5.1F, -0.28F, 0.966F, 1.224F, 0.56F),
                PartPose.offsetAndRotation(0F, -1.8F, 5.5F, -1.05F, 0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(47, 67).mirror(false).addBox(-1.8F, -1.8F, -1F, 3.6F, 3.6F, 11F)
                        .texOffs(448, 83).mirror(false).addBox(-1.1F, 1F, 0F, 2.2F, 1.3F, 10F),
                PartPose.offsetAndRotation(0F, 0F, 10.4F, 0.06F, 0F, 0F));
        p_tail4.addOrReplaceChild("tail_fin4", CubeListBuilder.create()
                        .texOffs(295, 155).mirror(false).addBox(-0.9F, -1.932F, -0.5F, 1.8F, 1.932F, 1F)
                        .texOffs(302, 155).mirror(false).addBox(-0.738F, -3.588F, -0.39F, 1.476F, 1.748F, 0.78F)
                        .texOffs(309, 155).mirror(false).addBox(-0.45F, -4.6F, -0.28F, 0.9F, 1.104F, 0.56F),
                PartPose.offsetAndRotation(0F, -1.3F, 5F, -1.05F, 0F, 0F));
        PartDefinition p_tail5 = p_tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(178, 83).mirror(false).addBox(-1.4F, -1.4F, -1F, 2.8F, 2.8F, 10F)
                        .texOffs(74, 98).mirror(false).addBox(-0.7F, 0.6F, 0F, 1.4F, 1.3F, 9F),
                PartPose.offsetAndRotation(0F, 0F, 9.4F, 0.02F, 0F, 0F));
        p_tail5.addOrReplaceChild("tail_fin5", CubeListBuilder.create()
                        .texOffs(314, 155).mirror(false).addBox(-0.9F, -1.722F, -0.5F, 1.8F, 1.722F, 1F)
                        .texOffs(321, 155).mirror(false).addBox(-0.738F, -3.198F, -0.39F, 1.476F, 1.558F, 0.78F)
                        .texOffs(414, 155).mirror(false).addBox(-0.45F, -4.1F, -0.28F, 0.9F, 0.984F, 0.56F),
                PartPose.offsetAndRotation(0F, -0.9F, 4.5F, -1.05F, 0F, 0F));
        p_tail5.addOrReplaceChild("fan0", CubeListBuilder.create()
                        .texOffs(88, 132).mirror(false).addBox(-2.6F, -0.5F, 0F, 5.2F, 1F, 5.88F)
                        .texOffs(113, 132).mirror(false).addBox(-2.132F, -0.39F, 5.6F, 4.264F, 0.78F, 5.32F)
                        .texOffs(146, 149).mirror(false).addBox(-1.3F, -0.28F, 10.64F, 2.6F, 0.56F, 3.36F),
                PartPose.offsetAndRotation(0F, 0F, 8F, 0F, -0.84F, 0F));
        p_tail5.addOrReplaceChild("fan1", CubeListBuilder.create()
                        .texOffs(302, 122).mirror(false).addBox(-2.6F, -0.5F, 0F, 5.2F, 1F, 6.93F)
                        .texOffs(329, 122).mirror(false).addBox(-2.132F, -0.39F, 6.6F, 4.264F, 0.78F, 6.27F)
                        .texOffs(161, 149).mirror(false).addBox(-1.3F, -0.28F, 12.54F, 2.6F, 0.56F, 3.96F),
                PartPose.offsetAndRotation(0F, 0.5F, 8F, 0F, -0.42F, 0F));
        p_tail5.addOrReplaceChild("fan2", CubeListBuilder.create()
                        .texOffs(374, 111).mirror(false).addBox(-2.6F, -0.5F, 0F, 5.2F, 1F, 7.98F)
                        .texOffs(403, 111).mirror(false).addBox(-2.132F, -0.39F, 7.6F, 4.264F, 0.78F, 7.22F)
                        .texOffs(34, 141).mirror(false).addBox(-1.3F, -0.28F, 14.44F, 2.6F, 0.56F, 4.56F),
                PartPose.offsetAndRotation(0F, 0F, 8F, 0F, 0F, 0F));
        p_tail5.addOrReplaceChild("fan3", CubeListBuilder.create()
                        .texOffs(354, 122).mirror(false).addBox(-2.6F, -0.5F, 0F, 5.2F, 1F, 6.93F)
                        .texOffs(381, 122).mirror(false).addBox(-2.132F, -0.39F, 6.6F, 4.264F, 0.78F, 6.27F)
                        .texOffs(176, 149).mirror(false).addBox(-1.3F, -0.28F, 12.54F, 2.6F, 0.56F, 3.96F),
                PartPose.offsetAndRotation(0F, 0.5F, 8F, 0F, 0.42F, 0F));
        p_tail5.addOrReplaceChild("fan4", CubeListBuilder.create()
                        .texOffs(136, 132).mirror(false).addBox(-2.6F, -0.5F, 0F, 5.2F, 1F, 5.88F)
                        .texOffs(161, 132).mirror(false).addBox(-2.132F, -0.39F, 5.6F, 4.264F, 0.78F, 5.32F)
                        .texOffs(191, 149).mirror(false).addBox(-1.3F, -0.28F, 10.64F, 2.6F, 0.56F, 3.36F),
                PartPose.offsetAndRotation(0F, 0F, 8F, 0F, 0.84F, 0F));
        p_body.addOrReplaceChild("back_fin0", CubeListBuilder.create()
                        .texOffs(51, 141).mirror(false).addBox(-2F, -3.36F, -0.65F, 4F, 3.36F, 1.3F)
                        .texOffs(64, 141).mirror(false).addBox(-1.64F, -6.24F, -0.507F, 3.28F, 3.04F, 1.014F)
                        .texOffs(328, 155).mirror(false).addBox(-1F, -8F, -0.364F, 2F, 1.92F, 0.728F),
                PartPose.offsetAndRotation(0F, -7F, -9.5F, -0.85F, 0F, 0F));
        p_body.addOrReplaceChild("back_fin1", CubeListBuilder.create()
                        .texOffs(77, 141).mirror(false).addBox(-2.2F, -3.99F, -0.65F, 4.4F, 3.99F, 1.3F)
                        .texOffs(92, 141).mirror(false).addBox(-1.804F, -7.41F, -0.507F, 3.608F, 3.61F, 1.014F)
                        .texOffs(136, 155).mirror(false).addBox(-1.1F, -9.5F, -0.364F, 2.2F, 2.28F, 0.728F),
                PartPose.offsetAndRotation(0F, -7F, -4.5F, -0.85F, 0F, 0F));
        p_body.addOrReplaceChild("back_fin2", CubeListBuilder.create()
                        .texOffs(105, 141).mirror(false).addBox(-2.1F, -3.57F, -0.65F, 4.2F, 3.57F, 1.3F)
                        .texOffs(120, 141).mirror(false).addBox(-1.722F, -6.63F, -0.507F, 3.444F, 3.23F, 1.014F)
                        .texOffs(145, 155).mirror(false).addBox(-1.05F, -8.5F, -0.364F, 2.1F, 2.04F, 0.728F),
                PartPose.offsetAndRotation(0F, -7F, 0.5F, -0.85F, 0F, 0F));
        PartDefinition p_neck0 = p_body.addOrReplaceChild("neck0", CubeListBuilder.create()
                        .texOffs(245, 0).mirror(false).addBox(-4.5F, -4.8F, -9F, 9F, 9.6F, 10.5F)
                        .texOffs(97, 98).mirror(false).addBox(-3.5F, 3.8F, -8.6F, 7F, 1.7F, 9F)
                        .texOffs(406, 122).mirror(false).addBox(-4.62F, 1.8F, -7.5F, 0.3F, 0.8F, 6.5F)
                        .texOffs(423, 122).mirror().addBox(4.32F, 1.8F, -7.5F, 0.3F, 0.8F, 6.5F),
                PartPose.offsetAndRotation(0F, -2.5F, -11.5F, -0.62F, 0F, 0F));
        p_neck0.addOrReplaceChild("neck_fin0", CubeListBuilder.create()
                        .texOffs(206, 149).mirror(false).addBox(-1.6F, -2.436F, -0.55F, 3.2F, 2.436F, 1.1F)
                        .texOffs(154, 155).mirror(false).addBox(-1.312F, -4.524F, -0.429F, 2.624F, 2.204F, 0.858F)
                        .texOffs(335, 155).mirror(false).addBox(-0.8F, -5.8F, -0.308F, 1.6F, 1.392F, 0.616F),
                PartPose.offsetAndRotation(0F, -4.2F, -4.05F, -1F, 0F, 0F));
        PartDefinition p_neck1 = p_neck0.addOrReplaceChild("neck1", CubeListBuilder.create()
                        .texOffs(286, 0).mirror(false).addBox(-3.9F, -4.1F, -9F, 7.8F, 8.2F, 10.5F)
                        .texOffs(130, 98).mirror(false).addBox(-2.9F, 3.1F, -8.6F, 5.8F, 1.7F, 9F)
                        .texOffs(440, 122).mirror(false).addBox(-4.02F, 1.1F, -7.5F, 0.3F, 0.8F, 6.5F)
                        .texOffs(457, 122).mirror().addBox(3.72F, 1.1F, -7.5F, 0.3F, 0.8F, 6.5F),
                PartPose.offsetAndRotation(0F, 0F, -8.2F, -0.3F, 0F, 0F));
        p_neck1.addOrReplaceChild("neck_fin1", CubeListBuilder.create()
                        .texOffs(219, 149).mirror(false).addBox(-1.6F, -2.604F, -0.55F, 3.2F, 2.604F, 1.1F)
                        .texOffs(163, 155).mirror(false).addBox(-1.312F, -4.836F, -0.429F, 2.624F, 2.356F, 0.858F)
                        .texOffs(342, 155).mirror(false).addBox(-0.8F, -6.2F, -0.308F, 1.6F, 1.488F, 0.616F),
                PartPose.offsetAndRotation(0F, -3.5F, -4.05F, -1F, 0F, 0F));
        PartDefinition p_neck2 = p_neck1.addOrReplaceChild("neck2", CubeListBuilder.create()
                        .texOffs(426, 0).mirror(false).addBox(-3.4F, -3.6F, -9F, 6.8F, 7.2F, 10.5F)
                        .texOffs(161, 98).mirror(false).addBox(-2.4F, 2.6F, -8.6F, 4.8F, 1.7F, 9F)
                        .texOffs(474, 122).mirror(false).addBox(-3.52F, 0.6F, -7.5F, 0.3F, 0.8F, 6.5F)
                        .texOffs(491, 122).mirror().addBox(3.22F, 0.6F, -7.5F, 0.3F, 0.8F, 6.5F),
                PartPose.offsetAndRotation(0F, 0F, -8.2F, 0.1F, 0F, 0F));
        p_neck2.addOrReplaceChild("neck_fin2", CubeListBuilder.create()
                        .texOffs(232, 149).mirror(false).addBox(-1.6F, -2.772F, -0.55F, 3.2F, 2.772F, 1.1F)
                        .texOffs(172, 155).mirror(false).addBox(-1.312F, -5.148F, -0.429F, 2.624F, 2.508F, 0.858F)
                        .texOffs(349, 155).mirror(false).addBox(-0.8F, -6.6F, -0.308F, 1.6F, 1.584F, 0.616F),
                PartPose.offsetAndRotation(0F, -3F, -4.05F, -1F, 0F, 0F));
        PartDefinition p_neck3 = p_neck2.addOrReplaceChild("neck3", CubeListBuilder.create()
                        .texOffs(348, 29).mirror(false).addBox(-3.1F, -3.3F, -8F, 6.2F, 6.6F, 9.5F)
                        .texOffs(27, 111).mirror(false).addBox(-2.1F, 2.3F, -7.6F, 4.2F, 1.7F, 8F)
                        .texOffs(184, 132).mirror(false).addBox(-3.22F, 0.3F, -6.5F, 0.3F, 0.8F, 5.5F)
                        .texOffs(199, 132).mirror().addBox(2.92F, 0.3F, -6.5F, 0.3F, 0.8F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, -8.2F, 0.34F, 0F, 0F));
        p_neck3.addOrReplaceChild("neck_fin3", CubeListBuilder.create()
                        .texOffs(245, 149).mirror(false).addBox(-1.6F, -2.94F, -0.55F, 3.2F, 2.94F, 1.1F)
                        .texOffs(181, 155).mirror(false).addBox(-1.312F, -5.46F, -0.429F, 2.624F, 2.66F, 0.858F)
                        .texOffs(356, 155).mirror(false).addBox(-0.8F, -7F, -0.308F, 1.6F, 1.68F, 0.616F),
                PartPose.offsetAndRotation(0F, -2.7F, -3.6F, -1F, 0F, 0F));
        PartDefinition p_head = p_neck3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(78, 67).mirror(false).addBox(-4.4F, -3.8F, -7.5F, 8.8F, 6.6F, 8F)
                        .texOffs(430, 111).mirror(false).addBox(-3.8F, -4.7F, -6.8F, 7.6F, 1.6F, 7F)
                        .texOffs(205, 83).mirror(false).addBox(-2.9F, -2.4F, -14.5F, 5.8F, 4.2F, 7.6F)
                        .texOffs(461, 111).mirror(false).addBox(-2.1F, -3.2F, -13.6F, 4.2F, 1.2F, 7F)
                        .texOffs(258, 149).mirror(false).addBox(-1.7F, -3F, -15.2F, 3.4F, 2.4F, 1.6F)
                        .texOffs(486, 111).mirror().addBox(-2.85F, 1.6F, -14F, 0.5F, 1.7F, 6.6F)
                        .texOffs(271, 149).mirror().addBox(-2.75F, 1.4F, -14.4F, 1.1F, 2.6F, 1.1F)
                        .texOffs(280, 149).mirror().addBox(-4.55F, -1.8F, -6.4F, 0.4F, 1.3F, 2.6F)
                        .texOffs(419, 155).mirror().addBox(-4.15F, -1.7F, -7.65F, 1.6F, 1F, 0.3F)
                        .texOffs(0, 122).mirror(false).addBox(2.35F, 1.6F, -14F, 0.5F, 1.7F, 6.6F)
                        .texOffs(289, 149).mirror(false).addBox(1.65F, 1.4F, -14.4F, 1.1F, 2.6F, 1.1F)
                        .texOffs(298, 149).mirror(false).addBox(4.15F, -1.8F, -6.4F, 0.4F, 1.3F, 2.6F)
                        .texOffs(426, 155).mirror(false).addBox(2.55F, -1.7F, -7.65F, 1.6F, 1F, 0.3F),
                PartPose.offsetAndRotation(0F, 0F, -6.8F, 0.46F, 0F, 0F));
        p_head.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(307, 149).mirror(false).addBox(-0.34F, 0F, -1.44F, 0.68F, 1.58F, 2.88F),
                PartPose.offsetAndRotation(-4.35F, -1.94F, -5.1F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(363, 155).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.28F, 0.58F),
                PartPose.offsetAndRotation(-3.35F, -1.84F, -7.5F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("right_brow", CubeListBuilder.create()
                        .texOffs(17, 122).mirror().addBox(-1.1F, -1.2F, -1.2F, 2.2F, 1.5F, 6.2F),
                PartPose.offsetAndRotation(-3.9F, -2.6F, -6.9F, 0.25F, -0.14F, 0.3F));
        p_head.addOrReplaceChild("right_crest0", CubeListBuilder.create()
                        .texOffs(54, 111).mirror().addBox(-1.8F, -0.55F, 0F, 3.6F, 1.1F, 7.14F)
                        .texOffs(0, 132).mirror().addBox(-1.476F, -0.429F, 6.8F, 2.952F, 0.858F, 6.46F)
                        .texOffs(133, 141).mirror().addBox(-0.9F, -0.308F, 12.92F, 1.8F, 0.616F, 4.08F),
                PartPose.offsetAndRotation(-2.6F, -3.8F, -0.8F, 0.5F, -0.16F, -0.55F));
        p_head.addOrReplaceChild("right_crest1", CubeListBuilder.create()
                        .texOffs(38, 122).mirror().addBox(-1.7F, -0.55F, 0F, 3.4F, 1.1F, 6.3F)
                        .texOffs(214, 132).mirror().addBox(-1.394F, -0.429F, 6F, 2.788F, 0.858F, 5.7F)
                        .texOffs(316, 149).mirror().addBox(-0.85F, -0.308F, 11.4F, 1.7F, 0.616F, 3.6F),
                PartPose.offsetAndRotation(-3.3F, -2F, -0.8F, 0.22F, -0.42F, -0.9F));
        p_head.addOrReplaceChild("right_crest2", CubeListBuilder.create()
                        .texOffs(233, 132).mirror().addBox(-1.5F, -0.55F, 0F, 3F, 1.1F, 4.62F)
                        .texOffs(148, 141).mirror().addBox(-1.23F, -0.429F, 4.4F, 2.46F, 0.858F, 4.18F)
                        .texOffs(190, 155).mirror().addBox(-0.75F, -0.308F, 8.36F, 1.5F, 0.616F, 2.64F),
                PartPose.offsetAndRotation(-4F, 0.2F, -0.8F, -0.08F, -0.66F, -1.25F));
        p_head.addOrReplaceChild("blink2", CubeListBuilder.create()
                        .texOffs(329, 149).mirror(false).addBox(-0.34F, 0F, -1.44F, 0.68F, 1.58F, 2.88F),
                PartPose.offsetAndRotation(4.35F, -1.94F, -5.1F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("blink3", CubeListBuilder.create()
                        .texOffs(370, 155).mirror(false).addBox(-0.94F, 0F, -0.29F, 1.88F, 1.28F, 0.58F),
                PartPose.offsetAndRotation(3.35F, -1.84F, -7.5F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_brow", CubeListBuilder.create()
                        .texOffs(61, 122).mirror(false).addBox(-1.1F, -1.2F, -1.2F, 2.2F, 1.5F, 6.2F),
                PartPose.offsetAndRotation(3.9F, -2.6F, -6.9F, 0.25F, 0.14F, -0.3F));
        p_head.addOrReplaceChild("left_crest0", CubeListBuilder.create()
                        .texOffs(79, 111).mirror(false).addBox(-1.8F, -0.55F, 0F, 3.6F, 1.1F, 7.14F)
                        .texOffs(21, 132).mirror(false).addBox(-1.476F, -0.429F, 6.8F, 2.952F, 0.858F, 6.46F)
                        .texOffs(165, 141).mirror(false).addBox(-0.9F, -0.308F, 12.92F, 1.8F, 0.616F, 4.08F),
                PartPose.offsetAndRotation(2.6F, -3.8F, -0.8F, 0.5F, 0.16F, 0.55F));
        p_head.addOrReplaceChild("left_crest1", CubeListBuilder.create()
                        .texOffs(82, 122).mirror(false).addBox(-1.7F, -0.55F, 0F, 3.4F, 1.1F, 6.3F)
                        .texOffs(250, 132).mirror(false).addBox(-1.394F, -0.429F, 6F, 2.788F, 0.858F, 5.7F)
                        .texOffs(338, 149).mirror(false).addBox(-0.85F, -0.308F, 11.4F, 1.7F, 0.616F, 3.6F),
                PartPose.offsetAndRotation(3.3F, -2F, -0.8F, 0.22F, 0.42F, 0.9F));
        p_head.addOrReplaceChild("left_crest2", CubeListBuilder.create()
                        .texOffs(269, 132).mirror(false).addBox(-1.5F, -0.55F, 0F, 3F, 1.1F, 4.62F)
                        .texOffs(180, 141).mirror(false).addBox(-1.23F, -0.429F, 4.4F, 2.46F, 0.858F, 4.18F)
                        .texOffs(201, 155).mirror(false).addBox(-0.75F, -0.308F, 8.36F, 1.5F, 0.616F, 2.64F),
                PartPose.offsetAndRotation(4F, 0.2F, -0.8F, -0.08F, 0.66F, 1.25F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(475, 83).mirror(false).addBox(-2.6F, 0F, -9F, 5.2F, 1.9F, 9.6F)
                        .texOffs(105, 122).mirror(false).addBox(-2.1F, -0.25F, -8.4F, 4.2F, 0.4F, 8F)
                        .texOffs(377, 155).mirror().addBox(-2.35F, -1.6F, -8.8F, 0.9F, 1.9F, 0.9F)
                        .texOffs(382, 155).mirror(false).addBox(1.45F, -1.6F, -8.8F, 0.9F, 1.9F, 0.9F),
                PartPose.offsetAndRotation(0F, 2.2F, -5.2F, 0.05F, 0F, 0F));
        p_jaw.addOrReplaceChild("chin_fin", CubeListBuilder.create()
                        .texOffs(351, 149).mirror(false).addBox(-1.2F, -0.45F, 0F, 2.4F, 0.9F, 3.15F)
                        .texOffs(212, 155).mirror(false).addBox(-0.984F, -0.351F, 3F, 1.968F, 0.702F, 2.85F)
                        .texOffs(387, 155).mirror(false).addBox(-0.6F, -0.252F, 5.7F, 1.2F, 0.504F, 1.8F),
                PartPose.offsetAndRotation(0F, 1.4F, -4.5F, 0.5F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(463, 0).mirror(false).addBox(-3F, -2.5F, -3.6F, 6F, 11F, 7.2F)
                        .texOffs(113, 67).mirror(false).addBox(0.2F, -3.2F, -4F, 3.4F, 6.2F, 7.6F),
                PartPose.offsetAndRotation(6.6F, 3F, -8.5F, 0.34F, 0F, -0.1F));
        PartDefinition p_left_arm_lower = p_left_arm.addOrReplaceChild("left_arm_lower", CubeListBuilder.create()
                        .texOffs(0, 83).mirror(false).addBox(-2.2F, -0.5F, -2.2F, 4.4F, 8.6F, 4.4F),
                PartPose.offsetAndRotation(0F, 7.6F, 0.2F, -0.52F, 0F, 0.1F));
        p_left_arm_lower.addOrReplaceChild("left_arm_spur", CubeListBuilder.create()
                        .texOffs(366, 149).mirror(false).addBox(-1.1F, -0.4F, 0F, 2.2F, 0.8F, 3.36F)
                        .texOffs(381, 149).mirror(false).addBox(-0.902F, -0.312F, 3.2F, 1.804F, 0.624F, 3.04F)
                        .texOffs(396, 155).mirror(false).addBox(-0.55F, -0.224F, 6.08F, 1.1F, 0.448F, 1.92F),
                PartPose.offsetAndRotation(0F, 1F, 1.8F, 0.7F, 0F, 0F));
        p_left_arm_lower.addOrReplaceChild("left_arm_foot", CubeListBuilder.create()
                        .texOffs(104, 111).mirror(false).addBox(-3F, 0F, -4.2F, 6F, 2.4F, 6.6F)
                        .texOffs(394, 149).mirror(false).addBox(-2.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(405, 149).mirror(false).addBox(-0.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(416, 149).mirror(false).addBox(1.3F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_left_wing = p_body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(234, 83).mirror(false).addBox(-1.5F, -3F, -3.2F, 7F, 6F, 6.4F)
                        .texOffs(132, 122).mirror(false).addBox(4F, -2F, -2.2F, 16F, 4F, 4.4F)
                        .texOffs(197, 141).mirror(false).addBox(3F, -2.8F, -2.6F, 12F, 1.8F, 3.4F),
                PartPose.offsetAndRotation(5.5F, -4.5F, -7F, 0F, 0F, 0F));
        PartDefinition p_left_wing_fore = p_left_wing.addOrReplaceChild("left_wing_fore", CubeListBuilder.create()
                        .texOffs(131, 111).mirror(false).addBox(-1.6F, -2.2F, -2.4F, 5F, 4.4F, 4.8F)
                        .texOffs(286, 132).mirror(false).addBox(2F, -1.5F, -1.6F, 20F, 3F, 3.2F)
                        .texOffs(427, 149).mirror(false).addBox(1F, -2.1F, -2F, 14F, 1.4F, 2.6F),
                PartPose.offsetAndRotation(19F, 0F, 0F, 0F, 0F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_wing_claw0", CubeListBuilder.create()
                        .texOffs(335, 132).mirror(false).addBox(-0.6F, -0.6F, -4F, 1.2F, 1.4F, 4.4F),
                PartPose.offsetAndRotation(20.5F, 0.4F, -1.4F, 0.5F, 0.5F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_wing_claw1", CubeListBuilder.create()
                        .texOffs(350, 132).mirror(false).addBox(-0.6F, -0.6F, -4F, 1.2F, 1.4F, 4.4F),
                PartPose.offsetAndRotation(18.9F, 0.4F, -1.4F, 0.6F, -0.1F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_wing_claw2", CubeListBuilder.create()
                        .texOffs(365, 132).mirror(false).addBox(-0.6F, -0.6F, -4F, 1.2F, 1.4F, 4.4F),
                PartPose.offsetAndRotation(17.3F, 0.4F, -1.4F, 0.7F, -0.7F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_fin3", CubeListBuilder.create()
                        .texOffs(330, 49).mirror(false).addBox(-3.5F, -0.45F, 0F, 7F, 0.9F, 14.7F)
                        .texOffs(138, 67).mirror(false).addBox(-2.87F, -0.351F, 14F, 5.74F, 0.702F, 13.3F)
                        .texOffs(152, 111).mirror(false).addBox(-1.75F, -0.252F, 26.6F, 3.5F, 0.504F, 8.4F)
                        .texOffs(230, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(1.5F, 1.05F, 1F, 0F, 0F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_fin4", CubeListBuilder.create()
                        .texOffs(383, 29).mirror(false).addBox(-3.4F, -0.45F, 0F, 6.8F, 0.9F, 15.96F)
                        .texOffs(375, 49).mirror(false).addBox(-2.788F, -0.351F, 15.2F, 5.576F, 0.702F, 14.44F)
                        .texOffs(190, 98).mirror(false).addBox(-1.7F, -0.252F, 28.88F, 3.4F, 0.504F, 9.12F)
                        .texOffs(245, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(6.1F, 0.5F, 1F, 0F, 0F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_fin5", CubeListBuilder.create()
                        .texOffs(66, 29).mirror(false).addBox(-3.3F, -0.45F, 0F, 6.6F, 0.9F, 16.8F)
                        .texOffs(430, 29).mirror(false).addBox(-2.706F, -0.351F, 16F, 5.412F, 0.702F, 15.2F)
                        .texOffs(219, 98).mirror(false).addBox(-1.65F, -0.252F, 30.4F, 3.3F, 0.504F, 9.6F)
                        .texOffs(260, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(10.7F, 1.05F, 1F, 0F, 0F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_fin6", CubeListBuilder.create()
                        .texOffs(115, 29).mirror(false).addBox(-3.2F, -0.45F, 0F, 6.4F, 0.9F, 16.8F)
                        .texOffs(0, 49).mirror(false).addBox(-2.624F, -0.351F, 16F, 5.248F, 0.702F, 15.2F)
                        .texOffs(248, 98).mirror(false).addBox(-1.6F, -0.252F, 30.4F, 3.2F, 0.504F, 9.6F)
                        .texOffs(275, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(15.3F, 0.5F, 1F, 0F, 0F, 0F));
        p_left_wing_fore.addOrReplaceChild("left_fin7", CubeListBuilder.create()
                        .texOffs(45, 49).mirror(false).addBox(-3.1F, -0.45F, 0F, 6.2F, 0.9F, 15.12F)
                        .texOffs(179, 67).mirror(false).addBox(-2.542F, -0.351F, 14.4F, 5.084F, 0.702F, 13.68F)
                        .texOffs(179, 111).mirror(false).addBox(-1.55F, -0.252F, 27.36F, 3.1F, 0.504F, 8.64F)
                        .texOffs(290, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(19.9F, 1.05F, 1F, 0F, 0F, 0F));
        p_left_wing.addOrReplaceChild("left_fin0", CubeListBuilder.create()
                        .texOffs(277, 98).mirror(false).addBox(-3.8F, -0.45F, 0F, 7.6F, 0.9F, 9.24F)
                        .texOffs(206, 111).mirror(false).addBox(-3.116F, -0.351F, 8.8F, 6.232F, 0.702F, 8.36F)
                        .texOffs(380, 132).mirror(false).addBox(-1.9F, -0.252F, 16.72F, 3.8F, 0.504F, 5.28F)
                        .texOffs(305, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(4.5F, 0.5F, 1F, 0F, 0F, 0F));
        p_left_wing.addOrReplaceChild("left_fin1", CubeListBuilder.create()
                        .texOffs(263, 83).mirror(false).addBox(-3.7F, -0.45F, 0F, 7.4F, 0.9F, 11.34F)
                        .texOffs(0, 98).mirror(false).addBox(-3.034F, -0.351F, 10.8F, 6.068F, 0.702F, 10.26F)
                        .texOffs(42, 132).mirror(false).addBox(-1.85F, -0.252F, 20.52F, 3.7F, 0.504F, 6.48F)
                        .texOffs(320, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(9.9F, 1.05F, 1F, 0F, 0F, 0F));
        p_left_wing.addOrReplaceChild("left_fin2", CubeListBuilder.create()
                        .texOffs(220, 67).mirror(false).addBox(-3.6F, -0.45F, 0F, 7.2F, 0.9F, 13.02F)
                        .texOffs(304, 83).mirror(false).addBox(-2.952F, -0.351F, 12.4F, 5.904F, 0.702F, 11.78F)
                        .texOffs(175, 122).mirror(false).addBox(-1.8F, -0.252F, 23.56F, 3.6F, 0.504F, 7.44F)
                        .texOffs(335, 141).mirror(false).addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(15.3F, 0.5F, 1F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 29).mirror().addBox(-3F, -2.5F, -3.6F, 6F, 11F, 7.2F)
                        .texOffs(265, 67).mirror().addBox(-3.6F, -3.2F, -4F, 3.4F, 6.2F, 7.6F),
                PartPose.offsetAndRotation(-6.6F, 3F, -8.5F, 0.34F, 0F, 0.1F));
        PartDefinition p_right_arm_lower = p_right_arm.addOrReplaceChild("right_arm_lower", CubeListBuilder.create()
                        .texOffs(21, 83).mirror().addBox(-2.2F, -0.5F, -2.2F, 4.4F, 8.6F, 4.4F),
                PartPose.offsetAndRotation(0F, 7.6F, 0.2F, -0.52F, 0F, -0.1F));
        p_right_arm_lower.addOrReplaceChild("right_arm_spur", CubeListBuilder.create()
                        .texOffs(462, 149).mirror().addBox(-1.1F, -0.4F, 0F, 2.2F, 0.8F, 3.36F)
                        .texOffs(477, 149).mirror().addBox(-0.902F, -0.312F, 3.2F, 1.804F, 0.624F, 3.04F)
                        .texOffs(405, 155).mirror().addBox(-0.55F, -0.224F, 6.08F, 1.1F, 0.448F, 1.92F),
                PartPose.offsetAndRotation(0F, 1F, 1.8F, 0.7F, 0F, 0F));
        p_right_arm_lower.addOrReplaceChild("right_arm_foot", CubeListBuilder.create()
                        .texOffs(239, 111).mirror().addBox(-3F, 0F, -4.2F, 6F, 2.4F, 6.6F)
                        .texOffs(490, 149).mirror().addBox(-2.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(501, 149).mirror().addBox(-0.7F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F)
                        .texOffs(0, 155).mirror().addBox(1.3F, 0.7F, -6.4F, 1.4F, 1.7F, 2.8F),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_right_wing = p_body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(341, 83).mirror().addBox(-5.5F, -3F, -3.2F, 7F, 6F, 6.4F)
                        .texOffs(200, 122).mirror().addBox(-20F, -2F, -2.2F, 16F, 4F, 4.4F)
                        .texOffs(350, 141).mirror().addBox(-15F, -2.8F, -2.6F, 12F, 1.8F, 3.4F),
                PartPose.offsetAndRotation(-5.5F, -4.5F, -7F, 0F, 0F, 0F));
        PartDefinition p_right_wing_fore = p_right_wing.addOrReplaceChild("right_wing_fore", CubeListBuilder.create()
                        .texOffs(266, 111).mirror().addBox(-3.4F, -2.2F, -2.4F, 5F, 4.4F, 4.8F)
                        .texOffs(401, 132).mirror().addBox(-22F, -1.5F, -1.6F, 20F, 3F, 3.2F)
                        .texOffs(11, 155).mirror().addBox(-15F, -2.1F, -2F, 14F, 1.4F, 2.6F),
                PartPose.offsetAndRotation(-19F, 0F, 0F, 0F, 0F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_wing_claw0", CubeListBuilder.create()
                        .texOffs(450, 132).mirror().addBox(-0.6F, -0.6F, -4F, 1.2F, 1.4F, 4.4F),
                PartPose.offsetAndRotation(-20.5F, 0.4F, -1.4F, 0.5F, -0.5F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_wing_claw1", CubeListBuilder.create()
                        .texOffs(465, 132).mirror().addBox(-0.6F, -0.6F, -4F, 1.2F, 1.4F, 4.4F),
                PartPose.offsetAndRotation(-18.9F, 0.4F, -1.4F, 0.6F, 0.1F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_wing_claw2", CubeListBuilder.create()
                        .texOffs(480, 132).mirror().addBox(-0.6F, -0.6F, -4F, 1.2F, 1.4F, 4.4F),
                PartPose.offsetAndRotation(-17.3F, 0.4F, -1.4F, 0.7F, 0.7F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_fin3", CubeListBuilder.create()
                        .texOffs(418, 49).mirror().addBox(-3.5F, -0.45F, 0F, 7F, 0.9F, 14.7F)
                        .texOffs(290, 67).mirror().addBox(-2.87F, -0.351F, 14F, 5.74F, 0.702F, 13.3F)
                        .texOffs(287, 111).mirror().addBox(-1.75F, -0.252F, 26.6F, 3.5F, 0.504F, 8.4F)
                        .texOffs(383, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-1.5F, 1.05F, 1F, 0F, 0F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_fin4", CubeListBuilder.create()
                        .texOffs(92, 49).mirror().addBox(-3.4F, -0.45F, 0F, 6.8F, 0.9F, 15.96F)
                        .texOffs(463, 49).mirror().addBox(-2.788F, -0.351F, 15.2F, 5.576F, 0.702F, 14.44F)
                        .texOffs(314, 98).mirror().addBox(-1.7F, -0.252F, 28.88F, 3.4F, 0.504F, 9.12F)
                        .texOffs(398, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-6.1F, 0.5F, 1F, 0F, 0F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_fin5", CubeListBuilder.create()
                        .texOffs(164, 29).mirror().addBox(-3.3F, -0.45F, 0F, 6.6F, 0.9F, 16.8F)
                        .texOffs(139, 49).mirror().addBox(-2.706F, -0.351F, 16F, 5.412F, 0.702F, 15.2F)
                        .texOffs(343, 98).mirror().addBox(-1.65F, -0.252F, 30.4F, 3.3F, 0.504F, 9.6F)
                        .texOffs(413, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-10.7F, 1.05F, 1F, 0F, 0F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_fin6", CubeListBuilder.create()
                        .texOffs(213, 29).mirror().addBox(-3.2F, -0.45F, 0F, 6.4F, 0.9F, 16.8F)
                        .texOffs(184, 49).mirror().addBox(-2.624F, -0.351F, 16F, 5.248F, 0.702F, 15.2F)
                        .texOffs(372, 98).mirror().addBox(-1.6F, -0.252F, 30.4F, 3.2F, 0.504F, 9.6F)
                        .texOffs(428, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-15.3F, 0.5F, 1F, 0F, 0F, 0F));
        p_right_wing_fore.addOrReplaceChild("right_fin7", CubeListBuilder.create()
                        .texOffs(229, 49).mirror().addBox(-3.1F, -0.45F, 0F, 6.2F, 0.9F, 15.12F)
                        .texOffs(331, 67).mirror().addBox(-2.542F, -0.351F, 14.4F, 5.084F, 0.702F, 13.68F)
                        .texOffs(314, 111).mirror().addBox(-1.55F, -0.252F, 27.36F, 3.1F, 0.504F, 8.64F)
                        .texOffs(443, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-19.9F, 1.05F, 1F, 0F, 0F, 0F));
        p_right_wing.addOrReplaceChild("right_fin0", CubeListBuilder.create()
                        .texOffs(401, 98).mirror().addBox(-3.8F, -0.45F, 0F, 7.6F, 0.9F, 9.24F)
                        .texOffs(341, 111).mirror().addBox(-3.116F, -0.351F, 8.8F, 6.232F, 0.702F, 8.36F)
                        .texOffs(0, 141).mirror().addBox(-1.9F, -0.252F, 16.72F, 3.8F, 0.504F, 5.28F)
                        .texOffs(458, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-4.5F, 0.5F, 1F, 0F, 0F, 0F));
        p_right_wing.addOrReplaceChild("right_fin1", CubeListBuilder.create()
                        .texOffs(370, 83).mirror().addBox(-3.7F, -0.45F, 0F, 7.4F, 0.9F, 11.34F)
                        .texOffs(37, 98).mirror().addBox(-3.034F, -0.351F, 10.8F, 6.068F, 0.702F, 10.26F)
                        .texOffs(65, 132).mirror().addBox(-1.85F, -0.252F, 20.52F, 3.7F, 0.504F, 6.48F)
                        .texOffs(473, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-9.9F, 1.05F, 1F, 0F, 0F, 0F));
        p_right_wing.addOrReplaceChild("right_fin2", CubeListBuilder.create()
                        .texOffs(372, 67).mirror().addBox(-3.6F, -0.45F, 0F, 7.2F, 0.9F, 13.02F)
                        .texOffs(411, 83).mirror().addBox(-2.952F, -0.351F, 12.4F, 5.904F, 0.702F, 11.78F)
                        .texOffs(243, 122).mirror().addBox(-1.8F, -0.252F, 23.56F, 3.6F, 0.504F, 7.44F)
                        .texOffs(488, 141).mirror().addBox(-1.5F, -1F, -1.4F, 3F, 2F, 3.6F),
                PartPose.offsetAndRotation(-15.3F, 0.5F, 1F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 512, 256);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    // ---------------------------------------------------------------- pose keys

    /** Offsets on top of the rest pose, in one array so blending is one loop. Angles in radians, offsets in pixels. */
    static final class Key {
        private static final int BODY_X = 0, BODY_Y = 1, BODY_Z = 2, BODY_YAW = 3, BODY_ROLL = 4, NECK_X = 5, NECK_Y = 6, NECK_CURL = 7,
                HEAD_X = 8, HEAD_Y = 9, JAW = 10, L_ARM = 11, L_LOW = 12, R_ARM = 13, R_LOW = 14, LEGS = 15, LEG_BEND = 16, TUCK = 17,
                TAIL_Y = 18, TAIL_X = 19, L_OPEN = 20, R_OPEN = 21, L_LIFT = 22, R_LIFT = 23, L_SWEEP = 24, R_SWEEP = 25, FLARE = 26, COUNT = 27;
        final float[] v = new float[COUNT];

        Key body(float x, float y, float z) { v[BODY_X] = x; v[BODY_Y] = y; v[BODY_Z] = z; return this; }
        Key twist(float yaw, float roll) { v[BODY_YAW] = yaw; v[BODY_ROLL] = roll; return this; }
        /** {@code curl} bends the root of the neck back while its top bends forward, into an S. */
        Key neck(float x, float y, float curl) { v[NECK_X] = x; v[NECK_Y] = y; v[NECK_CURL] = curl; return this; }
        Key head(float x, float y, float jaw) { v[HEAD_X] = x; v[HEAD_Y] = y; v[JAW] = jaw; return this; }
        Key arms(float l, float ll, float r, float rl) { v[L_ARM] = l; v[L_LOW] = ll; v[R_ARM] = r; v[R_LOW] = rl; return this; }
        Key legs(float x, float bend) { v[LEGS] = x; v[LEG_BEND] = bend; return this; }
        /** All four legs drawn up against the belly. */
        Key tuck(float t) { v[TUCK] = t; return this; }
        Key tail(float y, float x) { v[TAIL_Y] = y; v[TAIL_X] = x; return this; }
        /** Each wing: how far it is fanned out (0 to 1), how high it is raised, how far forward it is swung. */
        Key wing(int s, float open, float lift, float sweep) { v[L_OPEN + s] = open; v[L_LIFT + s] = lift; v[L_SWEEP + s] = sweep; return this; }
        Key wings(float open, float lift, float sweep) { return wing(0, open, lift, sweep).wing(1, open, lift, sweep); }
        /** Crest and tail fan spread. */
        Key flare(float f) { v[FLARE] = f; return this; }

        void approach(Key t, float f) {
            for (int i = 0; i < COUNT; i++) v[i] += (t.v[i] - v[i]) * f;
        }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.approach(a, 1F);
            k.approach(b, t);
            return k;
        }
    }

    private static final class Smooth {
        final Key key = new Key();
        float lastAge = Float.NaN;
        /** Wing beat phase and how much of it shows. */
        float beat, beating;
        float bodyYaw = Float.NaN, trailYaw;
    }

    private static final Map<GlasswingEntity, Smooth> SMOOTH = new WeakHashMap<>();
    private static final Key REST = new Key();
    /** In the air with nothing else to do. */
    private static final Key HOVER = new Key().body(-0.24F, 0F, 0F).neck(0.16F, 0F, 0.10F).head(0.14F, 0F, 0.10F).tuck(1F).tail(0F, 0.20F).wings(1F, 0F, 0F).flare(0.4F);
    private static final Key CROUCH = new Key().body(0.10F, 4.0F, 1.0F).neck(0.10F, 0F, 0.25F).head(0F, 0F, 0.05F).arms(0.25F, -0.5F, 0.25F, -0.5F).legs(-0.25F, 0.6F).wings(0.7F, 0.9F, 0F);
    private static final Key DOWN = new Key().body(0.12F, 6.2F, -1.0F).twist(0F, 0.12F).neck(0.42F, 0.10F, -0.20F).head(-0.35F, 0.12F, 0.45F)
            .arms(0.7F, -0.9F, -0.5F, -0.1F).legs(-0.35F, 0.7F).tail(0.25F, -0.10F).wing(0, 0.55F, -0.30F, 0F).wing(1, 0.7F, -0.12F, 0F);

    private static Key attackKey(GlasswingEntity e, String id, EnemyAttackPhase phase, float t) {
        boolean coil = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        boolean sig = phase == EnemyAttackPhase.SIGNAL;
        Key k = new Key();
        switch (id) {
            case "bite", "bite_b" -> {
                float side = "bite".equals(id) ? 1F : -1F;
                // draws the neck back into an S, then throws the whole length of it
                if (coil) return k.body(-0.10F, 0.5F, 2.5F).twist(side * 0.10F, 0F).neck(-0.10F, side * 0.16F, sig ? 0.52F : 0.42F).head(0.20F, 0F, sig ? 0.75F : 0.35F)
                        .arms(0.15F, 0F, 0.15F, 0F).legs(0.1F, 0.25F).tail(side * -0.25F, 0F).wings(0.12F, 0.12F, 0F).flare(0.6F);
                return k.body(0.16F, 2.2F, -4.5F).twist(side * -0.10F, 0F).neck(0.36F, side * -0.12F, -0.26F).head(-0.38F, 0F, 0.02F)
                        .arms(-0.35F, 0.1F, -0.2F, 0F).legs(-0.2F, 0F).tail(side * 0.25F, 0.1F).wings(0.2F, 0.25F, 0F).flare(0.2F);
            }
            case "wing_slash" -> {
                // the left wing goes up and back, fanned wide, then scythes flat across the front
                boolean leftGone = e.isWingBroken(GlasswingEntity.LEFT);
                int w = leftGone ? 1 : 0;
                float s = leftGone ? -1F : 1F;
                if (coil) return k.body(-0.06F, 1F, 1.5F).twist(s * -0.42F, s * -0.16F).neck(0F, s * 0.25F, 0.15F).head(0F, s * 0.1F, 0.15F)
                        .arms(0.1F, -0.1F, 0.1F, -0.1F).legs(0.05F, 0.3F).tail(s * 0.5F, 0F).wing(w, 1F, sig ? 0.75F : 0.6F, -0.35F).wing(1 - w, 0.15F, 0.1F, 0F).flare(0.7F);
                return k.body(0.12F, 2.5F, -2F).twist(s * 0.55F, s * 0.26F).neck(0.08F, s * -0.35F, 0F).head(0F, s * -0.1F, 0.4F)
                        .arms(-0.2F, 0F, -0.2F, 0F).legs(-0.1F, 0.25F).tail(s * -0.7F, 0F).wing(w, 1F, -0.62F, 1.15F).wing(1 - w, 0.4F, 0.4F, 0F).flare(0.3F);
            }
            case "tail_sweep" -> {
                if (coil) return k.body(0F, 1.5F, 0F).twist(-0.35F, 0F).neck(0F, -0.40F, 0.1F).head(0F, -0.35F, 0.25F).legs(0F, 0.35F).tail(-1.0F, 0.12F).wings(0.15F, 0.15F, 0F).flare(1F);
                return k.body(0F, 1.8F, 0F).twist(0.55F, 0F).neck(0F, -0.2F, 0.1F).head(0F, -0.3F, 0.35F).legs(0F, 0.3F).tail(1.7F, -0.05F).wings(0.35F, 0.3F, 0F).flare(1F);
            }
            case "shard_breath" -> {
                // the light climbs its throat; then the head swings with the jet, right to left
                if (coil) return k.body(-0.16F, 0F, 3F).neck(-0.16F, 0.30F, 0.36F).head(0.24F, 0.1F, sig ? 0.4F : 0.1F).arms(0.2F, -0.1F, 0.2F, -0.1F).legs(0.15F, 0.3F)
                        .tail(0.2F, 0.1F).wings(0.45F, 0.45F, 0F).flare(1F);
                return k.body(0.08F, 1.5F, -2F).neck(0.24F, Mth.lerp(t, 0.36F, -0.36F), -0.05F).head(-0.10F, Mth.lerp(t, 0.12F, -0.12F), 0.95F).arms(-0.25F, 0F, -0.25F, 0F)
                        .legs(-0.1F, 0.1F).tail(Mth.lerp(t, -0.3F, 0.3F), 0F).wings(0.6F, 0.3F, -0.2F).flare(1F);
            }
            case "dive" -> {
                if (phase == EnemyAttackPhase.SIGNAL) return Key.lerp(HOVER, new Key().body(0.55F, 0F, 0F).neck(-0.05F, 0F, 0.30F).head(0.1F, 0F, 0.5F).tuck(0.8F).wings(1F, 0.95F, -0.2F).flare(1F), 1F);
                if (!coil) return e.isFlying() ? k.body(0.95F, 0F, 0F).neck(-0.10F, 0F, 0F).head(0F, 0F, 0.6F).tuck(0.4F).tail(0F, -0.15F).wings(0.35F, 0.75F, -0.75F)
                        // buried to the wrists, jaw in the ice: the opening
                        : k.body(0.30F, 6.0F, -2F).neck(0.26F, 0F, -0.12F).head(-0.30F, 0F, 0.30F).arms(-0.75F, 0.3F, -0.75F, 0.3F).legs(-0.1F, 0.45F).tail(0F, 0.35F).wings(0.85F, 0.10F, 0.2F).flare(0.5F);
            }
            case "shard_rain" -> {
                if (!coil) return Key.lerp(HOVER, new Key().body(-0.42F, 0F, 0F).neck(0.30F, 0F, 0F).head(0.25F, 0F, 0.35F).tuck(0.9F).wings(1F, 0F, 0.15F).flare(1F), 0.7F);
            }
            case "strafe" -> {
                if (sig) return new Key().body(0.05F, 0F, 0F).neck(-0.05F, 0F, 0.3F).head(0.1F, 0F, 0.5F).tuck(1F).wings(1F, 0.5F, -0.1F).flare(1F);
                if (!coil) return new Key().body(0.10F, 0F, 0F).neck(0.18F, 0F, -0.06F).head(0.30F, 0F, 0.95F).tuck(1.1F).tail(0F, 0.05F).wings(1F, -0.02F, -0.15F).flare(0.4F);
            }
            case "white_glare" -> {
                // folds in on itself round the light, every blade shut over it, and bursts open
                if (coil) return e.isFlying() ? new Key().body(-0.35F, 0F, 0F).neck(0.42F, 0F, 0.1F).head(0.5F, 0F, 0F).tuck(1.2F).tail(0F, -0.35F).wings(0.62F, -0.10F, 1.50F).flare(0F) : CROUCH;
                return new Key().body(-0.50F, 0F, 0F).neck(-0.30F, 0F, 0F).head(-0.35F, 0F, 1.0F).tuck(0.3F).tail(0F, 0.4F).wings(1F, 0.35F, -0.45F).flare(1F);
            }
            default -> { return REST; }
        }
        return e.isFlying() ? HOVER : CROUCH;
    }

    private static Key target(GlasswingEntity e) {
        EnemyAttackPhase phase = e.syncedAttackPhase();
        String id = e.syncedAttackId();
        int t = e.syncedPhaseTick();
        return switch (phase) {
            case IDLE -> e.isFlying() ? HOVER : REST;
            case STAGGER -> DOWN;
            case TRANSITION -> t < 22 ? CROUCH : new Key().body(-0.30F, -1F, 3F).neck(-0.34F, 0F, 0F).head(-0.30F, 0F, 1.0F).arms(0.2F, 0F, 0.2F, 0F).legs(0.25F, 0.35F).tail(0F, 0.25F).wings(1F, 0.55F, 0F).flare(1F);
            case END_POSE -> e.isFlying() && !"dive".equals(id) ? HOVER : attackKey(e, id, EnemyAttackPhase.STRIKE, 1F);
            case RECOVER -> {
                if (e.isFlying()) yield HOVER;
                if ("white_glare".equals(id)) yield Key.lerp(DOWN, REST, Mth.clamp((t - 78) / 18F, 0F, 1F));       // it has spent itself
                float stay = "dive".equals(id) ? 34F : 8F;
                boolean flew = "shard_rain".equals(id) || "strafe".equals(id);
                yield flew ? REST : Key.lerp(attackKey(e, id, EnemyAttackPhase.STRIKE, 1F), REST, Mth.clamp((t - stay) / 14F, 0F, 1F));
            }
            default -> attackKey(e, id, phase, Mth.clamp(t / 34F, 0F, 1F));
        };
    }

    private static float rate(GlasswingEntity e) {
        return switch (e.syncedAttackPhase()) {
            case STRIKE -> 0.52F;
            case STAGGER -> 0.30F;
            case SIGNAL -> 0.26F;
            case WINDUP, TRANSITION -> 0.16F;
            default -> 0.12F;
        };
    }

    // ---------------------------------------------------------------- animation

    @Override
    public void setupAnim(GlasswingEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        Smooth s = SMOOTH.computeIfAbsent(e, x -> new Smooth());
        float dt = Float.isNaN(s.lastAge) ? 20F : Mth.clamp(age - s.lastAge, 0F, 20F);
        s.lastAge = age;
        boolean dead = e.deathTime > 0, fly = e.isFlying() && !dead;
        s.key.approach(dead ? DOWN : target(e), 1F - (float) Math.pow(1F - rate(e), dt));
        float[] k = s.key.v;

        EnemyAttackPhase phase = e.syncedAttackPhase();
        String id = e.syncedAttackId();
        boolean striking = phase == EnemyAttackPhase.STRIKE;
        // beats hard to climb and hover, holds still to glide, fall and glare
        boolean still = ("dive".equals(id) || "strafe".equals(id)) && (striking || phase == EnemyAttackPhase.SIGNAL) || "white_glare".equals(id) && !(phase == EnemyAttackPhase.RECOVER);
        s.beating += ((fly && !still ? 1F : 0F) - s.beating) * (1F - (float) Math.pow(0.86F, dt));
        s.beat += dt * (phase == EnemyAttackPhase.WINDUP ? 0.44F : 0.34F);

        // how fast it is turning, so neck and tail can lag behind it
        float by = e.yBodyRot;
        if (Float.isNaN(s.bodyYaw)) s.bodyYaw = by;
        float turned = Mth.wrapDegrees(by - s.bodyYaw);
        s.bodyYaw = by;
        s.trailYaw += (Mth.clamp(turned / Math.max(0.2F, dt), -8F, 8F) * 0.05F - s.trailYaw) * (1F - (float) Math.pow(0.88F, dt));

        // ---- the walk: diagonal pairs, low and slow, shoulders rolling
        boolean attacking = phase != EnemyAttackPhase.IDLE;
        float amt = fly || dead ? 0F : Math.min(1F, limbSwingAmount * 1.5F) * (attacking ? 0.2F : 1F), w = limbSwing * 0.42F;
        for (int i = 0; i < 2; i++) {
            float a = w + i * Mth.PI, b = a + Mth.PI * 0.75F;
            arm[i].xRot += Mth.cos(a) * 0.42F * amt;
            armLow[i].xRot -= Math.max(0F, Mth.sin(a)) * 0.65F * amt;
            hand[i].xRot += (Math.max(0F, Mth.sin(a)) * 0.55F - Mth.cos(a) * 0.25F) * amt;
            leg[i].xRot += Mth.cos(b) * 0.38F * amt;
            legLow[i].xRot += Math.max(0F, Mth.sin(b)) * 0.55F * amt;
            foot[i].xRot -= (Math.max(0F, Mth.sin(b)) * 0.35F + Mth.cos(b) * 0.2F) * amt;
        }
        body.y += Math.abs(Mth.sin(w)) * 0.8F * amt;
        body.zRot += Mth.sin(w) * 0.045F * amt;
        body.yRot += Mth.cos(w) * 0.05F * amt;
        hips.yRot -= Mth.cos(w) * 0.10F * amt;

        // ---- idle life
        float breath = CreatureLife.breath(e, age), alive = dead ? 0F : 1F;
        body.y += breath * 0.35F * alive;
        float look = (attacking ? 0.2F : 0.7F) * alive;
        for (int i = 0; i < NECKS; i++) {
            neck[i].yRot += (Mth.sin(age * 0.035F - i * 0.7F) * 0.045F - Mth.cos(w - i * 0.5F) * 0.03F * amt) * alive - s.trailYaw * 0.35F;
            neck[i].yRot += Mth.clamp(yaw, -50F, 50F) * Mth.DEG_TO_RAD * look * 0.22F;
            neck[i].xRot += Mth.sin(age * 0.05F - i * 0.6F) * 0.018F * alive;
        }
        head.xRot += Mth.clamp(pitch, -25F, 35F) * Mth.DEG_TO_RAD * look * 0.6F;
        head.yRot += Mth.clamp(yaw, -50F, 50F) * Mth.DEG_TO_RAD * look * 0.2F;
        head.zRot += Mth.sin(age * 0.027F) * 0.05F * alive;
        jaw.xRot += (0.03F + Math.max(0F, Mth.sin(age * 0.05F)) * 0.05F) * alive;
        for (int i = 0; i < TAILS; i++) {
            tail[i].yRot += (Mth.sin(age * 0.045F - i * 0.75F) * (0.06F + i * 0.012F) + Mth.cos(w - i * 0.6F) * 0.05F * amt) * alive + s.trailYaw * 0.4F;
            tail[i].xRot += Mth.sin(age * 0.038F - i * 0.7F) * 0.018F * alive;
        }

        // ---- the keyed pose
        float lift = Mth.sin(s.beat) * s.beating;
        body.xRot += k[Key.BODY_X];
        body.y += k[Key.BODY_Y] - lift * 2.4F;                               // the body sinks as the wings rise
        body.z += k[Key.BODY_Z];
        body.yRot += k[Key.BODY_YAW];
        body.zRot += k[Key.BODY_ROLL];
        for (int i = 0; i < NECKS; i++) {
            float curl = (i < 2 ? -1F : 1F) * k[Key.NECK_CURL];
            neck[i].xRot += k[Key.NECK_X] + curl - k[Key.BODY_X] * 0.22F;
            neck[i].yRot += k[Key.NECK_Y];
        }
        head.xRot += k[Key.HEAD_X];
        head.yRot += k[Key.HEAD_Y];
        jaw.xRot += k[Key.JAW];
        for (int i = 0; i < 2; i++) {
            float tuck = k[Key.TUCK];
            arm[i].xRot += k[Key.L_ARM + i * 2] - k[Key.BODY_X] * (1F - tuck) + tuck * 0.75F;
            armLow[i].xRot += k[Key.L_LOW + i * 2] - tuck * 1.35F;
            hand[i].xRot += tuck * 0.9F;
            leg[i].xRot += k[Key.LEGS] - k[Key.BODY_X] * (1F - tuck) - k[Key.LEG_BEND] * 0.5F + tuck * 0.85F;
            legLow[i].xRot += k[Key.LEG_BEND] + tuck * 0.35F;
            foot[i].xRot += -k[Key.LEG_BEND] * 0.5F + tuck * 0.7F;
        }
        for (int i = 0; i < TAILS; i++) {
            tail[i].yRot += k[Key.TAIL_Y] * 0.24F;
            tail[i].xRot += k[Key.TAIL_X] * 0.3F - (i == 0 ? k[Key.BODY_X] * 0.6F : 0F) - (dead ? 0F : lift * 0.03F);
        }
        float flare = k[Key.FLARE];
        for (int i = 0; i < 5; i++) fan[i].yRot += (i - 2) * 0.22F * flare;
        for (int i = 0; i < 2; i++) {
            float sg = i == 0 ? 1F : -1F;
            for (int c = 0; c < 3; c++) {
                crest[i][c].yRot += sg * (0.10F + c * 0.10F) * flare;
                crest[i][c].xRot += (Mth.sin(age * 0.06F + c) * 0.025F + flare * 0.14F) * alive;
            }
            wing(i, sg, k[Key.L_OPEN + i], k[Key.L_LIFT + i], k[Key.L_SWEEP + i], s, age, e.isWingBroken(i));
        }

        // ---- shaking: the roar between phases, and the light it can barely hold
        if (phase == EnemyAttackPhase.TRANSITION || "white_glare".equals(id) && phase == EnemyAttackPhase.WINDUP) {
            body.zRot += Mth.sin(age * 2.1F) * 0.018F;
            head.zRot += Mth.sin(age * 2.6F) * 0.03F;
        }
        if (e.hurtTime > 0) {
            float fl = Mth.clamp((e.hurtTime - (age - (int) age)) / 10F, 0F, 1F);
            neck[1].xRot -= fl * 0.05F;
            body.zRot += fl * 0.012F;
        }
        if (dead) {
            float d = Mth.clamp((e.deathTime + (age - (int) age)) / 30F, 0F, 1F);
            body.y += d * 2.6F;
            body.zRot += d * 0.16F;
        }
        CreatureLife.animate(root, e, age, yaw, pitch);
    }

    /**
     * One wing. {@code open} fans it: folded, the arm lies back along the flank and the blades stack over the hip; open,
     * the arm reaches out and the blades spread from it one after another. A broken wing is only the arm.
     */
    private void wing(int i, float s, float open, float lift, float sweep, Smooth m, float age, boolean broken) {
        float f = 1F - open, beat = Mth.sin(m.beat) * m.beating, late = Mth.sin(m.beat - 0.9F) * m.beating;
        wing[i].yRot += s * (-1.02F * f + 0.10F * open - sweep);
        wing[i].zRot += s * (-0.62F * f - 0.22F * open - lift - beat * 0.62F);
        wing[i].xRot += Mth.cos(m.beat) * m.beating * -0.12F;
        fore[i].yRot += s * (-0.42F * f + 0.10F * open - sweep * 0.25F);
        fore[i].zRot += s * (0.50F * f + 0.10F * open - late * 0.42F + (broken ? 0.35F : 0F));
        for (int n = 0; n < FINS; n++) {
            fin[i][n].visible = !broken;
            float shut = n >= 3 ? 1.18F + (n - 3) * 0.035F : 0.92F + n * 0.06F;
            fin[i][n].yRot += s * (open * (-0.12F + n * 0.185F) + f * shut);
            // each blade gives a little on the downstroke, the tips the most, and hums when it stands still
            fin[i][n].xRot += Mth.sin(m.beat - 1.3F - n * 0.12F) * m.beating * (0.06F + n * 0.018F) + Mth.sin(age * 0.07F + n * 0.8F) * 0.012F;
        }
    }
}
