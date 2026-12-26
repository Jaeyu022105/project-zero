package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.LanternCrawlerEntity;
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
 * Lantern Crawler: built in {@code tools/mobs/beasts.py}. Eight chained segments; a travelling wave runs down
 * the body and down each leg pair (a metachronal ripple), the antennae feel ahead at idle, the head rears and
 * the mandibles spread before {@code mandible_snap}, and the whole front lifts before {@code ceiling_drop}.
 */
public class LanternCrawlerModel extends HierarchicalModel<LanternCrawlerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("lantern_crawler"), "main");
    private static final int SEGMENTS = 8;

    private final ModelPart root, head, leftMandible, rightMandible, leftAntenna, rightAntenna;
    private final ModelPart[] seg = new ModelPart[SEGMENTS];
    private final ModelPart[] legL = new ModelPart[SEGMENTS];
    private final ModelPart[] legR = new ModelPart[SEGMENTS];

    public LanternCrawlerModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        leftMandible = head.getChild("left_mandible");
        rightMandible = head.getChild("right_mandible");
        leftAntenna = head.getChild("left_antenna");
        rightAntenna = head.getChild("right_antenna");
        ModelPart p = head;
        for (int i = 0; i < SEGMENTS; i++) {
            p = p.getChild("seg" + i);
            seg[i] = p;
            legL[i] = p.getChild("leg" + i + "_left");
            legR[i] = p.getChild("leg" + i + "_right");
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 9).mirror(false).addBox(-2.4F, -1.6F, -3F, 4.8F, 3F, 3.4F)
                        .texOffs(97, 18).mirror(false).addBox(-1.8F, -1.3F, -3.8F, 3.6F, 2.4F, 1.2F)
                        .texOffs(36, 61).mirror(false).addBox(-2.7F, -1.9F, -0.9F, 5.4F, 1F, 1.4F)
                        .texOffs(110, 18).mirror(false).addBox(-1.7F, -2.6F, -2.7F, 3.4F, 1.2F, 2.6F)
                        .texOffs(0, 26).mirror(false).addBox(-1.8F, -2.8F, -2.8F, 0.5F, 1.4F, 2.8F)
                        .texOffs(9, 26).mirror(false).addBox(-0.25F, -2.8F, -2.8F, 0.5F, 1.4F, 2.8F)
                        .texOffs(18, 26).mirror(false).addBox(1.3F, -2.8F, -2.8F, 0.5F, 1.4F, 2.8F)
                        .texOffs(53, 70).mirror(false).addBox(-0.9F, 0.5F, -4F, 1.8F, 0.8F, 0.6F)
                        .texOffs(60, 70).mirror(false).addBox(2.2F, -0.8F, -2.4F, 0.5F, 0.9F, 0.9F)
                        .texOffs(65, 70).mirror(false).addBox(2.45F, -0.65F, -2.25F, 0.4F, 0.6F, 0.6F)
                        .texOffs(70, 70).mirror().addBox(-2.7F, -0.8F, -2.4F, 0.5F, 0.9F, 0.9F)
                        .texOffs(75, 70).mirror().addBox(-2.85F, -0.65F, -2.25F, 0.4F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0F, 21F, -12F, 0F, 0F, 0F));
        PartDefinition p_d0 = p_head.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(53, 61).mirror(false).addBox(-0.95F, -0.75F, -0.3F, 1.9F, 1.6F, 1F)
                        .texOffs(80, 70).mirror(false).addBox(-0.55F, -0.4F, -0.65F, 1.1F, 0.8F, 0.6F),
                PartPose.offsetAndRotation(1.45F, -0.7F, -3.7F, 0F, -0.5F, -0.25F));
        p_d0.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(53, 50).mirror(false).addBox(-0.69F, 0F, -0.64F, 1.38F, 1.08F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.54F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(60, 61).mirror(false).addBox(-1.25F, -0.75F, -0.95F, 2.5F, 1F, 1.9F)
                        .texOffs(71, 61).mirror(false).addBox(-0.65F, -1.25F, -0.4F, 1.5F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(1.45F, -1.45F, -3.8F, 0.12F, -0.5F, -0.35F));
        p_head.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(27, 26).mirror(false).addBox(-0.4F, -0.6F, -1.2F, 0.8F, 1.7F, 2.8F),
                PartPose.offsetAndRotation(2.3F, 0.3F, -1.4F, 0F, 0.35F, 0.25F));
        p_head.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(80, 61).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1.3F, 0.36F),
                PartPose.offsetAndRotation(0.5F, 1.2F, -3.4F, -0.6F, -0.15F, -0.2F));
        p_head.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(87, 70).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1F, 0.36F),
                PartPose.offsetAndRotation(1.1F, 1.2F, -3.4F, -0.6F, -0.15F, -0.2F));
        PartDefinition p_d5 = p_head.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(85, 61).mirror().addBox(-0.95F, -0.75F, -0.3F, 1.9F, 1.6F, 1F)
                        .texOffs(92, 70).mirror().addBox(-0.55F, -0.4F, -0.65F, 1.1F, 0.8F, 0.6F),
                PartPose.offsetAndRotation(-1.45F, -0.7F, -3.7F, 0F, 0.5F, 0.25F));
        p_d5.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(62, 50).mirror(false).addBox(-0.69F, 0F, -0.64F, 1.38F, 1.08F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.54F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(92, 61).mirror().addBox(-1.25F, -0.75F, -0.95F, 2.5F, 1F, 1.9F)
                        .texOffs(103, 61).mirror().addBox(-0.65F, -1.25F, -0.4F, 1.5F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-1.45F, -1.45F, -3.8F, 0.12F, 0.5F, 0.35F));
        p_head.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(36, 26).mirror().addBox(-0.4F, -0.6F, -1.2F, 0.8F, 1.7F, 2.8F),
                PartPose.offsetAndRotation(-2.3F, 0.3F, -1.4F, 0F, -0.35F, -0.25F));
        p_head.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(112, 61).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1.3F, 0.36F),
                PartPose.offsetAndRotation(-0.5F, 1.2F, -3.4F, -0.6F, 0.15F, 0.2F));
        p_head.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(99, 70).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1F, 0.36F),
                PartPose.offsetAndRotation(-1.1F, 1.2F, -3.4F, -0.6F, 0.15F, 0.2F));
        PartDefinition p_left_mandible = p_head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                        .texOffs(117, 61).mirror(false).addBox(-0.55F, -0.5F, -1.7F, 1.1F, 1F, 2F)
                        .texOffs(104, 70).mirror().addBox(-0.9F, -0.2F, -1.3F, 0.5F, 0.4F, 0.4F)
                        .texOffs(109, 70).mirror().addBox(-0.9F, -0.2F, -0.5F, 0.5F, 0.4F, 0.4F),
                PartPose.offsetAndRotation(1.7F, 0.8F, -3F, 0F, -0.45F, 0F));
        PartDefinition p_d10 = p_left_mandible.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(0, 66).mirror(false).addBox(-0.42F, -0.4F, -1.5F, 0.84F, 0.8F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.6F, 0F, 0.55F, 0F));
        p_d10.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(7, 66).mirror(false).addBox(-0.28F, -0.26F, -1.3F, 0.56F, 0.52F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, -1.4F, 0F, 0.6F, 0F));
        PartDefinition p_left_antenna = p_head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                        .texOffs(14, 66).mirror(false).addBox(-0.3F, -0.3F, -2F, 0.6F, 0.6F, 2F),
                PartPose.offsetAndRotation(1F, -1.6F, -3.4F, -0.6F, -0.45F, 0F));
        PartDefinition p_d12 = p_left_antenna.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(71, 50).mirror(false).addBox(-0.22F, -0.22F, -2F, 0.44F, 0.44F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.28F, -0.12F, 0F));
        PartDefinition p_d13 = p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(80, 50).mirror(false).addBox(-0.18F, -0.18F, -2F, 0.36F, 0.36F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.28F, -0.12F, 0F));
        p_d13.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(89, 50).mirror(false).addBox(-0.14F, -0.14F, -2F, 0.28F, 0.28F, 2.1F)
                        .texOffs(114, 70).mirror(false).addBox(-0.3F, -0.3F, -2.5F, 0.6F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.28F, -0.12F, 0F));
        PartDefinition p_right_mandible = p_head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                        .texOffs(21, 66).mirror().addBox(-0.55F, -0.5F, -1.7F, 1.1F, 1F, 2F)
                        .texOffs(119, 70).mirror(false).addBox(0.4F, -0.2F, -1.3F, 0.5F, 0.4F, 0.4F)
                        .texOffs(124, 70).mirror(false).addBox(0.4F, -0.2F, -0.5F, 0.5F, 0.4F, 0.4F),
                PartPose.offsetAndRotation(-1.7F, 0.8F, -3F, 0F, 0.45F, 0F));
        PartDefinition p_d15 = p_right_mandible.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(30, 66).mirror().addBox(-0.42F, -0.4F, -1.5F, 0.84F, 0.8F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.6F, 0F, -0.55F, 0F));
        p_d15.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(37, 66).mirror().addBox(-0.28F, -0.26F, -1.3F, 0.56F, 0.52F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, -1.4F, 0F, -0.6F, 0F));
        PartDefinition p_right_antenna = p_head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                        .texOffs(44, 66).mirror().addBox(-0.3F, -0.3F, -2F, 0.6F, 0.6F, 2F),
                PartPose.offsetAndRotation(-1F, -1.6F, -3.4F, -0.6F, 0.45F, 0F));
        PartDefinition p_d17 = p_right_antenna.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(98, 50).mirror().addBox(-0.22F, -0.22F, -2F, 0.44F, 0.44F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.28F, 0.12F, 0F));
        PartDefinition p_d18 = p_d17.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(107, 50).mirror().addBox(-0.18F, -0.18F, -2F, 0.36F, 0.36F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.28F, 0.12F, 0F));
        p_d18.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(116, 50).mirror().addBox(-0.14F, -0.14F, -2F, 0.28F, 0.28F, 2.1F)
                        .texOffs(0, 74).mirror(false).addBox(-0.3F, -0.3F, -2.5F, 0.6F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, -1.9F, 0.28F, 0.12F, 0F));
        PartDefinition p_seg0 = p_head.addOrReplaceChild("seg0", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-1.944F, -1.3F, -0.3F, 3.888F, 2.6F, 4.2F)
                        .texOffs(55, 9).mirror(false).addBox(-2.7F, -1.4F, 0.2F, 5.4F, 2.2F, 3.2F)
                        .texOffs(45, 26).mirror(false).addBox(-2.268F, -1.9F, 0F, 4.536F, 0.8F, 3.5F)
                        .texOffs(0, 56).mirror(false).addBox(-1.836F, 0.7F, 0.4F, 3.672F, 0.9F, 2.8F)
                        .texOffs(5, 74).mirror(false).addBox(-2.376F, -2.05F, 3.1F, 4.752F, 0.6F, 0.7F)
                        .texOffs(64, 26).mirror(false).addBox(-1.9F, -2.9F, 0.4F, 3.8F, 1.3F, 2.6F)
                        .texOffs(51, 66).mirror(false).addBox(-1.292F, -3.3F, 0.8F, 2.584F, 0.6F, 1.8F)
                        .texOffs(79, 26).mirror(false).addBox(-2.05F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(88, 26).mirror(false).addBox(-0.22F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(97, 26).mirror(false).addBox(1.6F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_seg0.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(106, 26).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(18, 74).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(2.7F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg0_left = p_seg0.addOrReplaceChild("leg0_left", CubeListBuilder.create()
                        .texOffs(23, 74).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(28, 74).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(2.5F, 0.5F, 1.8F, 0F, 0.35F, -0.45F));
        PartDefinition p_d21 = p_leg0_left.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(33, 74).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(38, 74).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d22 = p_d21.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(43, 74).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(50, 74).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(55, 74).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d22.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(60, 74).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg0.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(115, 26).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(65, 74).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-2.7F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg0_right = p_seg0.addOrReplaceChild("leg0_right", CubeListBuilder.create()
                        .texOffs(70, 74).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(75, 74).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-2.5F, 0.5F, 1.8F, 0F, -0.35F, 0.45F));
        PartDefinition p_d26 = p_leg0_right.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(80, 74).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(85, 74).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d27 = p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(90, 74).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(97, 74).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d27.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(102, 74).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d27.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(107, 74).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_seg1 = p_seg0.addOrReplaceChild("seg1", CubeListBuilder.create()
                        .texOffs(19, 0).mirror(false).addBox(-1.944F, -1.3F, -0.3F, 3.888F, 2.6F, 4.2F)
                        .texOffs(76, 9).mirror(false).addBox(-2.7F, -1.4F, 0.2F, 5.4F, 2.2F, 3.2F)
                        .texOffs(0, 32).mirror(false).addBox(-2.268F, -1.9F, 0F, 4.536F, 0.8F, 3.5F)
                        .texOffs(15, 56).mirror(false).addBox(-1.836F, 0.7F, 0.4F, 3.672F, 0.9F, 2.8F)
                        .texOffs(112, 74).mirror(false).addBox(-2.376F, -2.05F, 3.1F, 4.752F, 0.6F, 0.7F)
                        .texOffs(19, 32).mirror(false).addBox(-1.9F, -2.9F, 0.4F, 3.8F, 1.3F, 2.6F)
                        .texOffs(62, 66).mirror(false).addBox(-1.292F, -3.3F, 0.8F, 2.584F, 0.6F, 1.8F)
                        .texOffs(34, 32).mirror(false).addBox(-2.05F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(43, 32).mirror(false).addBox(-0.22F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(52, 32).mirror(false).addBox(1.6F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg1.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(61, 32).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(0, 77).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(2.7F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg1_left = p_seg1.addOrReplaceChild("leg1_left", CubeListBuilder.create()
                        .texOffs(5, 77).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(10, 77).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(2.5F, 0.5F, 1.8F, 0F, 0.25F, -0.45F));
        PartDefinition p_d31 = p_leg1_left.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(15, 77).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(20, 77).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d32 = p_d31.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(25, 77).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(32, 77).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d32.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(37, 77).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d32.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(42, 77).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg1.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(70, 32).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(47, 77).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-2.7F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg1_right = p_seg1.addOrReplaceChild("leg1_right", CubeListBuilder.create()
                        .texOffs(52, 77).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(57, 77).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-2.5F, 0.5F, 1.8F, 0F, -0.25F, 0.45F));
        PartDefinition p_d36 = p_leg1_right.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(62, 77).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(67, 77).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d37 = p_d36.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(72, 77).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(79, 77).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d37.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(84, 77).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d37.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(89, 77).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_seg2 = p_seg1.addOrReplaceChild("seg2", CubeListBuilder.create()
                        .texOffs(38, 0).mirror(false).addBox(-1.944F, -1.3F, -0.3F, 3.888F, 2.6F, 4.2F)
                        .texOffs(97, 9).mirror(false).addBox(-2.7F, -1.4F, 0.2F, 5.4F, 2.2F, 3.2F)
                        .texOffs(79, 32).mirror(false).addBox(-2.268F, -1.9F, 0F, 4.536F, 0.8F, 3.5F)
                        .texOffs(30, 56).mirror(false).addBox(-1.836F, 0.7F, 0.4F, 3.672F, 0.9F, 2.8F)
                        .texOffs(94, 77).mirror(false).addBox(-2.376F, -2.05F, 3.1F, 4.752F, 0.6F, 0.7F)
                        .texOffs(98, 32).mirror(false).addBox(-1.9F, -2.9F, 0.4F, 3.8F, 1.3F, 2.6F)
                        .texOffs(73, 66).mirror(false).addBox(-1.292F, -3.3F, 0.8F, 2.584F, 0.6F, 1.8F)
                        .texOffs(113, 32).mirror(false).addBox(-2.05F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(0, 38).mirror(false).addBox(-0.22F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(9, 38).mirror(false).addBox(1.6F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg2.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(18, 38).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(107, 77).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(2.7F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg2_left = p_seg2.addOrReplaceChild("leg2_left", CubeListBuilder.create()
                        .texOffs(112, 77).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(117, 77).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(2.5F, 0.5F, 1.8F, 0F, 0.15F, -0.45F));
        PartDefinition p_d41 = p_leg2_left.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(122, 77).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(0, 80).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d42 = p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(5, 80).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(12, 80).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d42.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(17, 80).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d42.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(22, 80).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg2.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(27, 38).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(27, 80).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-2.7F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg2_right = p_seg2.addOrReplaceChild("leg2_right", CubeListBuilder.create()
                        .texOffs(32, 80).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(37, 80).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-2.5F, 0.5F, 1.8F, 0F, -0.15F, 0.45F));
        PartDefinition p_d46 = p_leg2_right.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(42, 80).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(47, 80).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d47 = p_d46.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(52, 80).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(59, 80).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(64, 80).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d47.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(69, 80).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_seg3 = p_seg2.addOrReplaceChild("seg3", CubeListBuilder.create()
                        .texOffs(57, 0).mirror(false).addBox(-1.944F, -1.3F, -0.3F, 3.888F, 2.6F, 4.2F)
                        .texOffs(0, 18).mirror(false).addBox(-2.7F, -1.4F, 0.2F, 5.4F, 2.2F, 3.2F)
                        .texOffs(36, 38).mirror(false).addBox(-2.268F, -1.9F, 0F, 4.536F, 0.8F, 3.5F)
                        .texOffs(45, 56).mirror(false).addBox(-1.836F, 0.7F, 0.4F, 3.672F, 0.9F, 2.8F)
                        .texOffs(74, 80).mirror(false).addBox(-2.376F, -2.05F, 3.1F, 4.752F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg3.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(84, 66).mirror(false).addBox(-1.62F, -0.6F, -0.364F, 3.24F, 0.72F, 1.215F)
                        .texOffs(87, 80).mirror(false).addBox(-1.231F, -0.81F, 0F, 2.462F, 0.3F, 0.875F)
                        .texOffs(96, 80).mirror(false).addBox(-0.454F, -1.62F, 0.061F, 0.907F, 0.9F, 0.486F),
                PartPose.offsetAndRotation(0F, -1.7F, 0.6F, -0.25F, 0F, 0F));
        p_seg3.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(97, 66).mirror(false).addBox(-1.62F, -0.6F, -0.364F, 3.24F, 0.72F, 1.215F)
                        .texOffs(101, 80).mirror(false).addBox(-1.231F, -0.81F, 0F, 2.462F, 0.3F, 0.875F)
                        .texOffs(110, 80).mirror(false).addBox(-0.454F, -1.62F, 0.061F, 0.907F, 0.9F, 0.486F),
                PartPose.offsetAndRotation(0F, -1.7F, 2.4F, -0.25F, 0F, 0F));
        p_seg3.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(55, 38).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(115, 80).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(2.7F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg3_left = p_seg3.addOrReplaceChild("leg3_left", CubeListBuilder.create()
                        .texOffs(120, 80).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(0, 83).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(2.5F, 0.5F, 1.8F, 0F, 0.05F, -0.45F));
        PartDefinition p_d53 = p_leg3_left.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(5, 83).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(10, 83).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d54 = p_d53.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(15, 83).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(22, 83).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d54.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(27, 83).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d54.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(32, 83).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg3.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(64, 38).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(37, 83).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-2.7F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg3_right = p_seg3.addOrReplaceChild("leg3_right", CubeListBuilder.create()
                        .texOffs(42, 83).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(47, 83).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-2.5F, 0.5F, 1.8F, 0F, -0.05F, 0.45F));
        PartDefinition p_d58 = p_leg3_right.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(52, 83).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(57, 83).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d59 = p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(62, 83).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(69, 83).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(74, 83).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d59.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(79, 83).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_seg4 = p_seg3.addOrReplaceChild("seg4", CubeListBuilder.create()
                        .texOffs(76, 0).mirror(false).addBox(-1.944F, -1.3F, -0.3F, 3.888F, 2.6F, 4.2F)
                        .texOffs(21, 18).mirror(false).addBox(-2.7F, -1.4F, 0.2F, 5.4F, 2.2F, 3.2F)
                        .texOffs(73, 38).mirror(false).addBox(-2.268F, -1.9F, 0F, 4.536F, 0.8F, 3.5F)
                        .texOffs(60, 56).mirror(false).addBox(-1.836F, 0.7F, 0.4F, 3.672F, 0.9F, 2.8F)
                        .texOffs(84, 83).mirror(false).addBox(-2.376F, -2.05F, 3.1F, 4.752F, 0.6F, 0.7F)
                        .texOffs(92, 38).mirror(false).addBox(-1.9F, -2.9F, 0.4F, 3.8F, 1.3F, 2.6F)
                        .texOffs(110, 66).mirror(false).addBox(-1.292F, -3.3F, 0.8F, 2.584F, 0.6F, 1.8F)
                        .texOffs(107, 38).mirror(false).addBox(-2.05F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(116, 38).mirror(false).addBox(-0.22F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(0, 44).mirror(false).addBox(1.6F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg4.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(9, 44).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(97, 83).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(2.7F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg4_left = p_seg4.addOrReplaceChild("leg4_left", CubeListBuilder.create()
                        .texOffs(102, 83).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(107, 83).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(2.5F, 0.5F, 1.8F, 0F, -0.05F, -0.45F));
        PartDefinition p_d63 = p_leg4_left.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(112, 83).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(117, 83).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d64 = p_d63.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(122, 83).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(0, 86).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d64.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(5, 86).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d64.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(10, 86).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg4.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(18, 44).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(15, 86).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-2.7F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg4_right = p_seg4.addOrReplaceChild("leg4_right", CubeListBuilder.create()
                        .texOffs(20, 86).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(25, 86).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-2.5F, 0.5F, 1.8F, 0F, 0.05F, 0.45F));
        PartDefinition p_d68 = p_leg4_right.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(30, 86).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(35, 86).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d69 = p_d68.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(40, 86).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(47, 86).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d69.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(52, 86).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d69.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(57, 86).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_seg5 = p_seg4.addOrReplaceChild("seg5", CubeListBuilder.create()
                        .texOffs(95, 0).mirror(false).addBox(-1.764F, -1.3F, -0.3F, 3.528F, 2.6F, 4.2F)
                        .texOffs(42, 18).mirror(false).addBox(-2.45F, -1.4F, 0.2F, 4.9F, 2.2F, 3.2F)
                        .texOffs(27, 44).mirror(false).addBox(-2.058F, -1.9F, 0F, 4.116F, 0.8F, 3.5F)
                        .texOffs(75, 56).mirror(false).addBox(-1.666F, 0.7F, 0.4F, 3.332F, 0.9F, 2.8F)
                        .texOffs(62, 86).mirror(false).addBox(-2.156F, -2.05F, 3.1F, 4.312F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg5.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(0, 70).mirror(false).addBox(-1.47F, -0.6F, -0.364F, 2.94F, 0.72F, 1.215F)
                        .texOffs(75, 86).mirror(false).addBox(-1.117F, -0.81F, 0F, 2.234F, 0.3F, 0.875F)
                        .texOffs(84, 86).mirror(false).addBox(-0.412F, -1.62F, 0.061F, 0.823F, 0.9F, 0.486F),
                PartPose.offsetAndRotation(0F, -1.7F, 0.6F, -0.25F, 0F, 0F));
        p_seg5.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(11, 70).mirror(false).addBox(-1.47F, -0.6F, -0.364F, 2.94F, 0.72F, 1.215F)
                        .texOffs(89, 86).mirror(false).addBox(-1.117F, -0.81F, 0F, 2.234F, 0.3F, 0.875F)
                        .texOffs(98, 86).mirror(false).addBox(-0.412F, -1.62F, 0.061F, 0.823F, 0.9F, 0.486F),
                PartPose.offsetAndRotation(0F, -1.7F, 2.4F, -0.25F, 0F, 0F));
        p_seg5.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(46, 44).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(103, 86).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(2.45F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg5_left = p_seg5.addOrReplaceChild("leg5_left", CubeListBuilder.create()
                        .texOffs(108, 86).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(113, 86).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(2.25F, 0.5F, 1.8F, 0F, -0.15F, -0.45F));
        PartDefinition p_d75 = p_leg5_left.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(118, 86).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(123, 86).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d76 = p_d75.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(0, 89).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(7, 89).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d76.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(12, 89).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d76.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(17, 89).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg5.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(55, 44).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(22, 89).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-2.45F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg5_right = p_seg5.addOrReplaceChild("leg5_right", CubeListBuilder.create()
                        .texOffs(27, 89).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(32, 89).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-2.25F, 0.5F, 1.8F, 0F, 0.15F, 0.45F));
        PartDefinition p_d80 = p_leg5_right.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(37, 89).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(42, 89).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d81 = p_d80.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(47, 89).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(54, 89).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d81.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(59, 89).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d81.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(64, 89).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_seg6 = p_seg5.addOrReplaceChild("seg6", CubeListBuilder.create()
                        .texOffs(0, 9).mirror(false).addBox(-1.584F, -1.3F, -0.3F, 3.168F, 2.6F, 4.2F)
                        .texOffs(61, 18).mirror(false).addBox(-2.2F, -1.4F, 0.2F, 4.4F, 2.2F, 3.2F)
                        .texOffs(64, 44).mirror(false).addBox(-1.848F, -1.9F, 0F, 3.696F, 0.8F, 3.5F)
                        .texOffs(90, 56).mirror(false).addBox(-1.496F, 0.7F, 0.4F, 2.992F, 0.9F, 2.8F)
                        .texOffs(69, 89).mirror(false).addBox(-1.936F, -2.05F, 3.1F, 3.872F, 0.6F, 0.7F)
                        .texOffs(81, 44).mirror(false).addBox(-1.4F, -2.9F, 0.4F, 2.8F, 1.3F, 2.6F)
                        .texOffs(22, 70).mirror(false).addBox(-0.952F, -3.3F, 0.8F, 1.904F, 0.6F, 1.8F)
                        .texOffs(94, 44).mirror(false).addBox(-1.55F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(103, 44).mirror(false).addBox(-0.22F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F)
                        .texOffs(112, 44).mirror(false).addBox(1.1F, -3.05F, 0.3F, 0.45F, 1.3F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg6.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(0, 50).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(80, 89).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(2.2F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg6_left = p_seg6.addOrReplaceChild("leg6_left", CubeListBuilder.create()
                        .texOffs(85, 89).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(90, 89).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(2F, 0.5F, 1.8F, 0F, -0.25F, -0.45F));
        PartDefinition p_d85 = p_leg6_left.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(95, 89).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(100, 89).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d86 = p_d85.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(105, 89).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(112, 89).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d86.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(117, 89).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d86.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(122, 89).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg6.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(9, 50).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(0, 92).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-2.2F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg6_right = p_seg6.addOrReplaceChild("leg6_right", CubeListBuilder.create()
                        .texOffs(5, 92).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(10, 92).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-2F, 0.5F, 1.8F, 0F, 0.25F, 0.45F));
        PartDefinition p_d90 = p_leg6_right.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(15, 92).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(20, 92).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d91 = p_d90.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(25, 92).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(32, 92).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d91.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(37, 92).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d91.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(42, 92).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_seg7 = p_seg6.addOrReplaceChild("seg7", CubeListBuilder.create()
                        .texOffs(19, 9).mirror(false).addBox(-1.404F, -1.3F, -0.3F, 2.808F, 2.6F, 4.2F)
                        .texOffs(80, 18).mirror(false).addBox(-1.95F, -1.4F, 0.2F, 3.9F, 2.2F, 3.2F)
                        .texOffs(18, 50).mirror(false).addBox(-1.638F, -1.9F, 0F, 3.276F, 0.8F, 3.5F)
                        .texOffs(103, 56).mirror(false).addBox(-1.326F, 0.7F, 0.4F, 2.652F, 0.9F, 2.8F)
                        .texOffs(47, 92).mirror(false).addBox(-1.716F, -2.05F, 3.1F, 3.432F, 0.6F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg7.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(31, 70).mirror(false).addBox(-1.17F, -0.6F, -0.364F, 2.34F, 0.72F, 1.215F)
                        .texOffs(58, 92).mirror(false).addBox(-0.889F, -0.81F, 0F, 1.778F, 0.3F, 0.875F)
                        .texOffs(65, 92).mirror(false).addBox(-0.328F, -1.62F, 0.061F, 0.655F, 0.9F, 0.486F),
                PartPose.offsetAndRotation(0F, -1.7F, 0.6F, -0.25F, 0F, 0F));
        p_seg7.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(42, 70).mirror(false).addBox(-1.17F, -0.6F, -0.364F, 2.34F, 0.72F, 1.215F)
                        .texOffs(70, 92).mirror(false).addBox(-0.889F, -0.81F, 0F, 1.778F, 0.3F, 0.875F)
                        .texOffs(77, 92).mirror(false).addBox(-0.328F, -1.62F, 0.061F, 0.655F, 0.9F, 0.486F),
                PartPose.offsetAndRotation(0F, -1.7F, 2.4F, -0.25F, 0F, 0F));
        p_seg7.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(35, 50).mirror(false).addBox(-0.5F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(82, 92).mirror(false).addBox(-0.2F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(1.95F, -0.6F, 2.4F, 0F, 0.3F, 0.2F));
        PartDefinition p_leg7_left = p_seg7.addOrReplaceChild("leg7_left", CubeListBuilder.create()
                        .texOffs(87, 92).mirror(false).addBox(-0.212F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(92, 92).mirror(false).addBox(0.75F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(1.75F, 0.5F, 1.8F, 0F, -0.35F, -0.45F));
        PartDefinition p_d97 = p_leg7_left.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(97, 92).mirror(false).addBox(-0.163F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(102, 92).mirror(false).addBox(0.75F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.85F));
        PartDefinition p_d98 = p_d97.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(107, 92).mirror(false).addBox(-0.113F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(114, 92).mirror(false).addBox(0.85F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(1.5F, 0F, 0F, 0F, 0F, 0.6F));
        p_d98.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(119, 92).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, -0.4F, 0.35F));
        p_d98.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(124, 92).mirror(false).addBox(-0.1F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(1.7F, 0F, 0F, 0F, 0.4F, 0.35F));
        p_seg7.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(44, 50).mirror().addBox(-0.4F, -0.5F, -1F, 0.9F, 1.3F, 2.2F)
                        .texOffs(0, 95).mirror().addBox(-0.4F, -0.2F, 0.9F, 0.6F, 0.7F, 1F),
                PartPose.offsetAndRotation(-1.95F, -0.6F, 2.4F, 0F, -0.3F, -0.2F));
        PartDefinition p_leg7_right = p_seg7.addOrReplaceChild("leg7_right", CubeListBuilder.create()
                        .texOffs(5, 95).mirror().addBox(-0.717F, -0.425F, -0.425F, 0.93F, 0.85F, 0.85F)
                        .texOffs(10, 95).mirror().addBox(-1.575F, -0.323F, -0.323F, 0.825F, 0.646F, 0.646F),
                PartPose.offsetAndRotation(-1.75F, 0.5F, 1.8F, 0F, 0.35F, 0.45F));
        PartDefinition p_d102 = p_leg7_right.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(15, 95).mirror().addBox(-0.767F, -0.325F, -0.325F, 0.93F, 0.65F, 0.65F)
                        .texOffs(20, 95).mirror().addBox(-1.575F, -0.247F, -0.247F, 0.825F, 0.494F, 0.494F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.85F));
        PartDefinition p_d103 = p_d102.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(25, 95).mirror().addBox(-0.942F, -0.225F, -0.225F, 1.054F, 0.45F, 0.45F)
                        .texOffs(32, 95).mirror().addBox(-1.785F, -0.171F, -0.171F, 0.935F, 0.342F, 0.342F),
                PartPose.offsetAndRotation(-1.5F, 0F, 0F, 0F, 0F, -0.6F));
        p_d103.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(37, 95).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, -0.4F, -0.35F));
        p_d103.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(42, 95).mirror().addBox(-0.485F, -0.099F, -0.099F, 0.585F, 0.198F, 0.198F),
                PartPose.offsetAndRotation(-1.7F, 0F, 0F, 0F, 0.4F, -0.35F));
        PartDefinition p_tail = p_seg7.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(116, 56).mirror(false).addBox(-1.3F, -1F, -0.2F, 2.6F, 1.8F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, 0.2F, 0F, 0F));
        PartDefinition p_d106 = p_tail.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(0, 61).mirror(false).addBox(-0.35F, -0.35F, 0F, 0.7F, 0.7F, 2.2F),
                PartPose.offsetAndRotation(0.8F, 0F, 1F, 0F, 0.35F, 0F));
        p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(9, 61).mirror(false).addBox(-0.22F, -0.22F, 0F, 0.44F, 0.44F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, 2.1F, -0.2F, -0.25F, 0F));
        PartDefinition p_d108 = p_tail.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(18, 61).mirror().addBox(-0.35F, -0.35F, 0F, 0.7F, 0.7F, 2.2F),
                PartPose.offsetAndRotation(-0.8F, 0F, 1F, 0F, -0.35F, 0F));
        p_d108.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(27, 61).mirror().addBox(-0.22F, -0.22F, 0F, 0.44F, 0.44F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, 2.1F, -0.2F, 0.25F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LanternCrawlerEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1F, limbSwingAmount);
        float w = limbSwing * 1.6F;
        float idle = 1F - amt;
        for (int i = 0; i < SEGMENTS; i++) {
            // body wave: the head leads, each segment follows a little later
            seg[i].yRot += Mth.sin(w - i * 0.8F) * 0.16F * amt + Mth.sin(age * 0.08F - i * 0.5F) * 0.03F * idle;
            seg[i].xRot += Mth.sin(age * 0.12F - i * 0.6F) * 0.012F;
            // leg ripple: each pair a beat behind the one in front
            float lp = Mth.sin(w - i * 0.9F) * 0.6F * amt;
            legL[i].yRot += lp;
            legR[i].yRot += lp;
            legL[i].zRot -= Math.max(0F, Mth.cos(w - i * 0.9F)) * 0.35F * amt;
            legR[i].zRot += Math.max(0F, -Mth.cos(w - i * 0.9F)) * 0.35F * amt;
        }
        leftAntenna.yRot += Mth.sin(age * 0.21F) * 0.25F;
        rightAntenna.yRot -= Mth.sin(age * 0.19F + 1F) * 0.25F;
        leftAntenna.xRot += Mth.sin(age * 0.15F) * 0.15F;
        rightAntenna.xRot += Mth.sin(age * 0.17F + 2F) * 0.15F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.5F;
        float clack = Mth.sin(age * 0.4F) * 0.08F * idle;
        leftMandible.yRot -= clack;
        rightMandible.yRot += clack;

        if (e.beastState() == LanternCrawlerEntity.STATE_CLIMBING) {
            head.xRot -= 1.2F;                                     // up the wall, legs splayed flat
            for (int i = 0; i < SEGMENTS; i++) { legL[i].zRot += 0.4F; legR[i].zRot -= 0.4F; }
        }

        float t = BeastAnim.phaseT(e, age, 5F);
        boolean drop = "ceiling_drop".equals(e.syncedAttackId());
        if (BeastAnim.coiling(e)) {
            if (drop) {
                head.xRot += 0.5F * t;                             // curls its front down toward the prey
                for (int i = 0; i < 3; i++) seg[i].xRot -= 0.25F * t;
            } else {
                head.xRot -= 0.45F * t;                            // rears its lit head
                for (int i = 0; i < 3; i++) seg[i].xRot += 0.18F * t;
            }
            leftMandible.yRot += 0.55F * t;
            rightMandible.yRot -= 0.55F * t;
        } else if (BeastAnim.releasing(e)) {
            head.xRot += drop ? 0.3F : 0.35F;
            seg[0].xRot -= 0.15F;
            leftMandible.yRot -= 0.35F;
            rightMandible.yRot += 0.35F;
        } else if (e.syncedAttackPhase() == EnemyAttackPhase.STAGGER) {
            for (int i = 0; i < SEGMENTS; i++) seg[i].zRot += Mth.sin(age * 0.9F + i) * 0.12F;
        }

        float f = BeastAnim.flinch(e, age);
        for (int i = 0; i < SEGMENTS; i++) seg[i].yRot += f * 0.15F * Mth.sin(i * 1.3F);
        head.xRot -= f * 0.3F;
        float d = BeastAnim.death(e, age);
        for (int i = 0; i < SEGMENTS; i++) {
            seg[i].yRot += d * 0.35F;                              // curls into a ring as it dies
            legL[i].zRot += d * 0.9F;
            legR[i].zRot -= d * 0.9F;
        }
        CreatureLife.animate(root, e, age, yaw, pitch);
    }
}
