package com.projectzero.client.mob;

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
                        .texOffs(0, 0).mirror(false).addBox(-8F, -7F, -12F, 16F, 15F, 24F)
                        .texOffs(0, 40).mirror(false).addBox(-7F, -8.8F, -10F, 14F, 2.4F, 19F)
                        .texOffs(67, 40).mirror(false).addBox(-8.4F, -6F, -9F, 1.4F, 6F, 14F)
                        .texOffs(0, 63).mirror().addBox(7F, -6F, -9F, 1.4F, 6F, 14F)
                        .texOffs(81, 0).mirror(false).addBox(-0.8F, -9.6F, -11F, 1.6F, 1.4F, 21F)
                        .texOffs(68, 95).mirror(false).addBox(-1.5F, -11F, -9F, 3F, 2.4F, 2.5F)
                        .texOffs(81, 95).mirror(false).addBox(-1.5F, -10F, -4F, 3F, 2.4F, 2.5F)
                        .texOffs(94, 95).mirror(false).addBox(-1.5F, -11F, 1F, 3F, 2.4F, 2.5F)
                        .texOffs(107, 95).mirror(false).addBox(-1.5F, -10F, 6F, 3F, 2.4F, 2.5F),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.05F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(33, 63).mirror(false).addBox(-6F, -6F, -9F, 12F, 11F, 9F)
                        .texOffs(76, 63).mirror(false).addBox(-3.5F, -1.5F, -13F, 7F, 6F, 4.5F)
                        .texOffs(9, 112).mirror(false).addBox(-2.5F, 0F, -13.2F, 1.4F, 1.4F, 0.3F)
                        .texOffs(16, 112).mirror().addBox(1.1F, 0F, -13.2F, 1.4F, 1.4F, 0.3F)
                        .texOffs(111, 105).mirror(false).addBox(-6.05F, -3F, -7F, 0.2F, 1.4F, 1.6F)
                        .texOffs(118, 105).mirror().addBox(5.85F, -3F, -7F, 0.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(0F, 1F, -12F, 0.25F, 0F, 0F));
        PartDefinition p_left_tusk = p_head.addOrReplaceChild("left_tusk", CubeListBuilder.create()
                        .texOffs(63, 84).mirror(false).addBox(-0.9F, -6.5F, -0.9F, 1.8F, 6.5F, 1.8F),
                PartPose.offsetAndRotation(3.6F, 3F, -11.5F, -0.25F, 0F, 0.5F));
        p_left_tusk.addOrReplaceChild("left_tusk_tip", CubeListBuilder.create()
                        .texOffs(120, 95).mirror(false).addBox(-0.6F, -3.5F, -0.6F, 1.2F, 3.5F, 1.2F),
                PartPose.offsetAndRotation(0F, -6.3F, 0F, -0.45F, 0F, -0.35F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(93, 105).mirror(false).addBox(-1.4F, -3.4F, -0.5F, 2.8F, 3.4F, 1F),
                PartPose.offsetAndRotation(4.5F, -5.6F, -3F, 0.3F, 0F, 0.6F));
        PartDefinition p_right_tusk = p_head.addOrReplaceChild("right_tusk", CubeListBuilder.create()
                        .texOffs(72, 84).mirror().addBox(-0.9F, -6.5F, -0.9F, 1.8F, 6.5F, 1.8F),
                PartPose.offsetAndRotation(-3.6F, 3F, -11.5F, -0.25F, 0F, -0.5F));
        p_right_tusk.addOrReplaceChild("right_tusk_tip", CubeListBuilder.create()
                        .texOffs(0, 105).mirror().addBox(-0.6F, -3.5F, -0.6F, 1.2F, 3.5F, 1.2F),
                PartPose.offsetAndRotation(0F, -6.3F, 0F, -0.45F, 0F, 0.35F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(102, 105).mirror().addBox(-1.4F, -3.4F, -0.5F, 2.8F, 3.4F, 1F),
                PartPose.offsetAndRotation(-4.5F, -5.6F, -3F, 0.3F, 0F, -0.6F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(34, 95).mirror(false).addBox(-3F, 0F, -6F, 6F, 2F, 6F),
                PartPose.offsetAndRotation(0F, 4.6F, -6F, 0F, 0F, 0F));
        PartDefinition p_left_front_leg = p_body.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(101, 63).mirror(false).addBox(-2.2F, -0.5F, -2.2F, 4.4F, 5F, 4.4F),
                PartPose.offsetAndRotation(5F, 7F, -7.5F, 0F, 0F, 0F));
        p_left_front_leg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(81, 84).mirror(false).addBox(-1.95F, 0F, -1.95F, 3.9F, 5F, 3.9F)
                        .texOffs(9, 105).mirror(false).addBox(-2.2F, 4F, -2.8F, 4.4F, 1F, 5F),
                PartPose.offsetAndRotation(0F, 4.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hind_leg = p_body.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 84).mirror(false).addBox(-2.2F, -0.5F, -2.2F, 4.4F, 5F, 4.4F),
                PartPose.offsetAndRotation(5F, 7F, 8F, 0F, 0F, 0F));
        p_left_hind_leg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .texOffs(98, 84).mirror(false).addBox(-1.95F, 0F, -1.95F, 3.9F, 5F, 3.9F)
                        .texOffs(30, 105).mirror(false).addBox(-2.2F, 4F, -2.8F, 4.4F, 1F, 5F),
                PartPose.offsetAndRotation(0F, 4.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_front_leg = p_body.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(21, 84).mirror().addBox(-2.2F, -0.5F, -2.2F, 4.4F, 5F, 4.4F),
                PartPose.offsetAndRotation(-5F, 7F, -7.5F, 0F, 0F, 0F));
        p_right_front_leg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(0, 95).mirror().addBox(-1.95F, 0F, -1.95F, 3.9F, 5F, 3.9F)
                        .texOffs(51, 105).mirror().addBox(-2.2F, 4F, -2.8F, 4.4F, 1F, 5F),
                PartPose.offsetAndRotation(0F, 4.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hind_leg = p_body.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(42, 84).mirror().addBox(-2.2F, -0.5F, -2.2F, 4.4F, 5F, 4.4F),
                PartPose.offsetAndRotation(-5F, 7F, 8F, 0F, 0F, 0F));
        p_right_hind_leg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(17, 95).mirror().addBox(-1.95F, 0F, -1.95F, 3.9F, 5F, 3.9F)
                        .texOffs(72, 105).mirror().addBox(-2.2F, 4F, -2.8F, 4.4F, 1F, 5F),
                PartPose.offsetAndRotation(0F, 4.5F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(59, 95).mirror(false).addBox(-0.6F, 0F, -0.6F, 1.2F, 5F, 1.2F)
                        .texOffs(0, 112).mirror(false).addBox(-1F, 4F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, -5F, 12F, 0.6F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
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
        float breath = Mth.sin(age * 0.1F);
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
    }
}
