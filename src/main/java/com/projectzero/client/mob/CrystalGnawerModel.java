package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.beast.CrystalGnawerEntity;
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
 * Crystal Gnawer: built in {@code tools/mobs/beasts.py}. A scurry gait (front pair, then back pair), whisker
 * twitch and sniffing at idle, a gnaw cycle while chewing crystal, ears pinned back while fleeing.
 * Attacks: {@code gnaw_bite} (rears and snaps), {@code crystal_lunge} (crouches, springs incisors-first).
 */
public class CrystalGnawerModel extends HierarchicalModel<CrystalGnawerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("crystal_gnawer"), "main");

    private final ModelPart root, body, head, jaw, leftEar, rightEar;
    private final ModelPart lf, rf, lh, rh, lfs, rfs, lhs, rhs;
    private final ModelPart[] tail = new ModelPart[3];

    public CrystalGnawerModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        lf = body.getChild("left_front_leg");
        rf = body.getChild("right_front_leg");
        lh = body.getChild("left_hind_leg");
        rh = body.getChild("right_hind_leg");
        lfs = lf.getChild("left_front_shin");
        rfs = rf.getChild("right_front_shin");
        lhs = lh.getChild("left_hind_shin");
        rhs = rh.getChild("right_hind_shin");
        ModelPart seg = body;
        for (int i = 0; i < tail.length; i++) {
            seg = seg.getChild("tail" + (i + 1));
            tail[i] = seg;
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.5F, -3.5F, -5F, 7F, 6.5F, 10F)
                        .texOffs(0, 18).mirror(false).addBox(-2.5F, 2.6F, -4F, 5F, 0.8F, 8F),
                PartPose.offsetAndRotation(0F, 17F, 1F, 0.08F, 0F, 0F));
        p_body.addOrReplaceChild("shard_0", CubeListBuilder.create()
                        .texOffs(26, 28).mirror(false).addBox(-0.9F, -3F, -0.9F, 1.8F, 3F, 1.8F),
                PartPose.offsetAndRotation(0F, -3.4F, -3.5F, -0.25F, 0F, -0.15F));
        p_body.addOrReplaceChild("shard_1", CubeListBuilder.create()
                        .texOffs(27, 18).mirror(false).addBox(-0.9F, -3.8F, -0.9F, 1.8F, 3.8F, 1.8F),
                PartPose.offsetAndRotation(0F, -3.4F, -0.5F, -0.05F, 0F, 0F));
        p_body.addOrReplaceChild("shard_2", CubeListBuilder.create()
                        .texOffs(35, 28).mirror(false).addBox(-0.9F, -2.6F, -0.9F, 1.8F, 2.6F, 1.8F),
                PartPose.offsetAndRotation(0F, -3.4F, 2.5F, 0.15F, 0F, 0.15F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(35, 0).mirror(false).addBox(-2.6F, -2.5F, -4.5F, 5.2F, 4.6F, 4.8F)
                        .texOffs(11, 41).mirror(false).addBox(-1.3F, -0.6F, -6F, 2.6F, 1.8F, 1.6F)
                        .texOffs(22, 41).mirror(false).addBox(-1.1F, 1F, -6F, 0.9F, 2.4F, 0.8F)
                        .texOffs(27, 41).mirror().addBox(0.2F, 1F, -6F, 0.9F, 2.4F, 0.8F)
                        .texOffs(40, 47).mirror(false).addBox(-2.65F, -1.4F, -3.6F, 0.2F, 1F, 1F)
                        .texOffs(45, 47).mirror().addBox(2.45F, -1.4F, -3.6F, 0.2F, 1F, 1F),
                PartPose.offsetAndRotation(0F, -0.5F, -5F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(26, 47).mirror(false).addBox(-1F, -2F, -0.3F, 2F, 2F, 0.6F),
                PartPose.offsetAndRotation(1.8F, -2.4F, -1.2F, -0.2F, 0F, 0.4F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(33, 47).mirror().addBox(-1F, -2F, -0.3F, 2F, 2F, 0.6F),
                PartPose.offsetAndRotation(-1.8F, -2.4F, -1.2F, -0.2F, 0F, -0.4F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(44, 28).mirror(false).addBox(-1.8F, 0F, -3.8F, 3.6F, 1F, 3.8F),
                PartPose.offsetAndRotation(0F, 1.8F, -1F, 0F, 0F, 0F));
        PartDefinition p_left_front_leg = p_body.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(36, 18).mirror(false).addBox(-1.1F, -0.5F, -1.1F, 2.2F, 2.7F, 2.2F),
                PartPose.offsetAndRotation(2.6F, 2F, -3F, 0F, 0F, 0F));
        p_left_front_leg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(0, 35).mirror(false).addBox(-0.85F, 0F, -0.85F, 1.7F, 2.2F, 1.7F)
                        .texOffs(32, 41).mirror(false).addBox(-1.1F, 1.2F, -1.7F, 2.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 2.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hind_leg = p_body.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(49, 18).mirror(false).addBox(-1.1F, -0.5F, -1.1F, 2.2F, 2.7F, 2.2F),
                PartPose.offsetAndRotation(2.6F, 2F, 3.2F, 0F, 0F, 0F));
        p_left_hind_leg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .texOffs(9, 35).mirror(false).addBox(-0.85F, 0F, -0.85F, 1.7F, 2.2F, 1.7F)
                        .texOffs(45, 41).mirror(false).addBox(-1.1F, 1.2F, -1.7F, 2.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 2.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_front_leg = p_body.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 28).mirror().addBox(-1.1F, -0.5F, -1.1F, 2.2F, 2.7F, 2.2F),
                PartPose.offsetAndRotation(-2.6F, 2F, -3F, 0F, 0F, 0F));
        p_right_front_leg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(18, 35).mirror().addBox(-0.85F, 0F, -0.85F, 1.7F, 2.2F, 1.7F)
                        .texOffs(0, 47).mirror().addBox(-1.1F, 1.2F, -1.7F, 2.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 2.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hind_leg = p_body.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(13, 28).mirror().addBox(-1.1F, -0.5F, -1.1F, 2.2F, 2.7F, 2.2F),
                PartPose.offsetAndRotation(-2.6F, 2F, 3.2F, 0F, 0F, 0F));
        p_right_hind_leg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(27, 35).mirror().addBox(-0.85F, 0F, -0.85F, 1.7F, 2.2F, 1.7F)
                        .texOffs(13, 47).mirror().addBox(-1.1F, 1.2F, -1.7F, 2.2F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, 2.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(36, 35).mirror(false).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 3.2F),
                PartPose.offsetAndRotation(0F, -1F, 5F, -0.3F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(47, 35).mirror(false).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 3.2F),
                PartPose.offsetAndRotation(0F, 0F, 3F, 0.15F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(0, 41).mirror(false).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 3.2F),
                PartPose.offsetAndRotation(0F, 0F, 3F, 0.15F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CrystalGnawerEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1F, limbSwingAmount);
        float w = limbSwing * 1.4F;
        // scurry: front pair together, back pair together, half a cycle apart; body bobs twice per cycle
        float a = Mth.cos(w) * 0.9F * amt;
        lf.xRot += a; rf.xRot += a * 0.8F;
        lh.xRot -= a; rh.xRot -= a * 0.8F;
        lfs.xRot += Math.max(0F, Mth.sin(w)) * 0.6F * amt;
        rfs.xRot += Math.max(0F, Mth.sin(w)) * 0.6F * amt;
        lhs.xRot -= Math.max(0F, -Mth.sin(w)) * 0.5F * amt;
        rhs.xRot -= Math.max(0F, -Mth.sin(w)) * 0.5F * amt;
        body.y -= Math.abs(Mth.sin(w)) * 0.8F * amt;
        body.xRot += Mth.sin(w) * 0.06F * amt;

        // idle: breathing, sniff, whisker/ear twitch
        float breath = Mth.sin(age * 0.2F);
        body.xRot += breath * 0.015F;
        head.xRot += Mth.sin(age * 0.9F) * 0.03F * (1F - amt);
        leftEar.zRot += Mth.sin(age * 0.3F) * 0.08F;
        rightEar.zRot -= Mth.sin(age * 0.3F + 1F) * 0.08F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.7F;
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.6F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.25F - i * 0.7F) * 0.18F + Mth.sin(w) * 0.2F * amt;
        }

        switch (e.beastState()) {
            case CrystalGnawerEntity.STATE_CHEWING -> {
                body.xRot += 0.25F;
                head.xRot += 0.35F;
                jaw.xRot += 0.15F + Math.max(0F, Mth.sin(age * 1.6F)) * 0.35F;
                lf.xRot -= 0.5F; rf.xRot -= 0.5F;                 // forepaws hold the cluster
            }
            case CrystalGnawerEntity.STATE_FLEEING -> {
                leftEar.xRot -= 0.8F; rightEar.xRot -= 0.8F;
                body.xRot -= 0.08F;
                tail[0].xRot -= 0.3F;
            }
            default -> { }
        }

        float t = BeastAnim.phaseT(e, age, 4F);
        String atk = e.syncedAttackId();
        if ("crystal_lunge".equals(atk)) {
            if (BeastAnim.coiling(e)) {
                body.y += 1.6F * t; body.xRot -= 0.15F * t;
                lh.xRot -= 0.6F * t; rh.xRot -= 0.6F * t;
                lhs.xRot += 0.7F * t; rhs.xRot += 0.7F * t;
                head.xRot -= 0.2F * t; jaw.xRot += 0.3F * t;
            } else if (BeastAnim.releasing(e)) {
                body.xRot -= 0.25F; lf.xRot -= 1.3F; rf.xRot -= 1.2F;
                lh.xRot += 0.9F; rh.xRot += 0.9F; jaw.xRot += 0.6F * (1F - t);
            }
        } else if (!atk.isEmpty()) {
            if (BeastAnim.coiling(e)) {
                body.xRot -= 0.3F * t; head.xRot -= 0.35F * t;
                jaw.xRot += 0.55F * t;
                lf.xRot -= 0.6F * t; rf.xRot -= 0.6F * t;
            } else if (BeastAnim.releasing(e)) {
                body.xRot += 0.2F; head.xRot += 0.35F;
                jaw.xRot += 0.55F * (1F - t);
            }
        }
        if (e.syncedAttackPhase() == com.projectzero.combat.enemy.EnemyAttackPhase.STAGGER) {
            body.zRot += 0.25F; head.xRot -= 0.3F;
        }

        float f = BeastAnim.flinch(e, age);
        body.xRot -= f * 0.25F; head.xRot -= f * 0.3F;
        float d = BeastAnim.death(e, age);
        BeastAnim.curl(d, lf, rf, lh, rh);
        head.xRot += d * 0.5F;
    }
}
