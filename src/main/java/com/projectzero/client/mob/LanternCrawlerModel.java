package com.projectzero.client.mob;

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
                        .texOffs(0, 0).mirror(false).addBox(-2.6F, -1.8F, -3.5F, 5.2F, 3.4F, 3.8F)
                        .texOffs(26, 27).mirror(false).addBox(-2F, -2.6F, -3F, 4F, 1F, 3F)
                        .texOffs(48, 44).mirror(false).addBox(-2.65F, -1.2F, -3.2F, 0.2F, 0.8F, 0.8F)
                        .texOffs(53, 44).mirror().addBox(2.45F, -1.2F, -3.2F, 0.2F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, 21F, -12F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                        .texOffs(41, 27).mirror(false).addBox(-0.4F, -0.4F, -2.4F, 0.8F, 0.8F, 2.6F),
                PartPose.offsetAndRotation(1.4F, 0.8F, -3.4F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                        .texOffs(0, 27).mirror(false).addBox(-0.2F, -0.2F, -5F, 0.4F, 0.4F, 5F),
                PartPose.offsetAndRotation(1F, -1.8F, -3.2F, -0.7F, -0.4F, 0F));
        p_head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                        .texOffs(50, 27).mirror().addBox(-0.4F, -0.4F, -2.4F, 0.8F, 0.8F, 2.6F),
                PartPose.offsetAndRotation(-1.4F, 0.8F, -3.4F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                        .texOffs(13, 27).mirror().addBox(-0.2F, -0.2F, -5F, 0.4F, 0.4F, 5F),
                PartPose.offsetAndRotation(-1F, -1.8F, -3.2F, -0.7F, 0.4F, 0F));
        PartDefinition p_seg0 = p_head.addOrReplaceChild("seg0", CubeListBuilder.create()
                        .texOffs(21, 0).mirror(false).addBox(-2.7F, -1.6F, 0F, 5.4F, 3.2F, 3.6F)
                        .texOffs(0, 34).mirror(false).addBox(-2.1F, -2.5F, 0.4F, 4.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_seg0.addOrReplaceChild("leg0_left", CubeListBuilder.create()
                        .texOffs(0, 49).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(2.7F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg0.addOrReplaceChild("leg0_right", CubeListBuilder.create()
                        .texOffs(9, 49).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-2.7F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        PartDefinition p_seg1 = p_seg0.addOrReplaceChild("seg1", CubeListBuilder.create()
                        .texOffs(42, 0).mirror(false).addBox(-2.7F, -1.6F, 0F, 5.4F, 3.2F, 3.6F)
                        .texOffs(17, 34).mirror(false).addBox(-2.1F, -2.5F, 0.4F, 4.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg1.addOrReplaceChild("leg1_left", CubeListBuilder.create()
                        .texOffs(18, 49).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(2.7F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg1.addOrReplaceChild("leg1_right", CubeListBuilder.create()
                        .texOffs(27, 49).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-2.7F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        PartDefinition p_seg2 = p_seg1.addOrReplaceChild("seg2", CubeListBuilder.create()
                        .texOffs(0, 9).mirror(false).addBox(-2.7F, -1.6F, 0F, 5.4F, 3.2F, 3.6F)
                        .texOffs(34, 34).mirror(false).addBox(-2.1F, -2.5F, 0.4F, 4.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg2.addOrReplaceChild("leg2_left", CubeListBuilder.create()
                        .texOffs(36, 49).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(2.7F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg2.addOrReplaceChild("leg2_right", CubeListBuilder.create()
                        .texOffs(45, 49).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-2.7F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        PartDefinition p_seg3 = p_seg2.addOrReplaceChild("seg3", CubeListBuilder.create()
                        .texOffs(21, 9).mirror(false).addBox(-2.7F, -1.6F, 0F, 5.4F, 3.2F, 3.6F)
                        .texOffs(0, 39).mirror(false).addBox(-2.4F, -2F, 0.3F, 4.8F, 0.6F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg3.addOrReplaceChild("leg3_left", CubeListBuilder.create()
                        .texOffs(54, 49).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(2.7F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg3.addOrReplaceChild("leg3_right", CubeListBuilder.create()
                        .texOffs(0, 52).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-2.7F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        PartDefinition p_seg4 = p_seg3.addOrReplaceChild("seg4", CubeListBuilder.create()
                        .texOffs(42, 9).mirror(false).addBox(-2.7F, -1.6F, 0F, 5.4F, 3.2F, 3.6F)
                        .texOffs(17, 39).mirror(false).addBox(-2.1F, -2.5F, 0.4F, 4.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg4.addOrReplaceChild("leg4_left", CubeListBuilder.create()
                        .texOffs(9, 52).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(2.7F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg4.addOrReplaceChild("leg4_right", CubeListBuilder.create()
                        .texOffs(18, 52).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-2.7F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        PartDefinition p_seg5 = p_seg4.addOrReplaceChild("seg5", CubeListBuilder.create()
                        .texOffs(0, 18).mirror(false).addBox(-2.45F, -1.6F, 0F, 4.9F, 3.2F, 3.6F)
                        .texOffs(34, 39).mirror(false).addBox(-2.15F, -2F, 0.3F, 4.3F, 0.6F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg5.addOrReplaceChild("leg5_left", CubeListBuilder.create()
                        .texOffs(27, 52).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(2.45F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg5.addOrReplaceChild("leg5_right", CubeListBuilder.create()
                        .texOffs(36, 52).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-2.45F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        PartDefinition p_seg6 = p_seg5.addOrReplaceChild("seg6", CubeListBuilder.create()
                        .texOffs(19, 18).mirror(false).addBox(-2.2F, -1.6F, 0F, 4.4F, 3.2F, 3.6F)
                        .texOffs(0, 44).mirror(false).addBox(-1.6F, -2.5F, 0.4F, 3.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg6.addOrReplaceChild("leg6_left", CubeListBuilder.create()
                        .texOffs(45, 52).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(2.2F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg6.addOrReplaceChild("leg6_right", CubeListBuilder.create()
                        .texOffs(54, 52).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-2.2F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        PartDefinition p_seg7 = p_seg6.addOrReplaceChild("seg7", CubeListBuilder.create()
                        .texOffs(38, 18).mirror(false).addBox(-1.95F, -1.6F, 0F, 3.9F, 3.2F, 3.6F)
                        .texOffs(15, 44).mirror(false).addBox(-1.65F, -2F, 0.3F, 3.3F, 0.6F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 3.6F, 0F, 0F, 0F));
        p_seg7.addOrReplaceChild("leg7_left", CubeListBuilder.create()
                        .texOffs(0, 55).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(1.95F, 0.6F, 1.8F, 0F, 0F, -0.7F));
        p_seg7.addOrReplaceChild("leg7_right", CubeListBuilder.create()
                        .texOffs(9, 55).mirror().addBox(-2.7F, -0.3F, -0.3F, 3F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-1.95F, 0.6F, 1.8F, 0F, 0F, 0.7F));
        p_seg7.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(30, 44).mirror(false).addBox(0.5F, -0.3F, 0F, 0.6F, 0.6F, 3F)
                        .texOffs(39, 44).mirror().addBox(-1.1F, -0.3F, 0F, 0.6F, 0.6F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, 0.2F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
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
    }
}
