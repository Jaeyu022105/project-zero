package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.beast.GravemothEntity;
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
 * Gravemoth: built in {@code tools/mobs/beasts.py}. Wings beat in a figure-eight (fore and hind wings a beat
 * apart) with the body bobbing on each downstroke; at rest on the ground the wings fold flat like a tent.
 * Attacks: {@code dust_veil} (wings lift high and hold, then three hard beats shed the dust) and
 * {@code moth_nip} (the abdomen tucks, the head darts down).
 */
public class GravemothModel extends HierarchicalModel<GravemothEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("gravemoth"), "main");

    private final ModelPart root, body, head, abdomen, leftWing, rightWing, leftHind, rightHind, leftAntenna, rightAntenna;

    public GravemothModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        abdomen = body.getChild("abdomen");
        leftWing = body.getChild("left_wing");
        rightWing = body.getChild("right_wing");
        leftHind = body.getChild("left_hindwing");
        rightHind = body.getChild("right_hindwing");
        leftAntenna = head.getChild("left_antenna");
        rightAntenna = head.getChild("right_antenna");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-1.6F, -1.6F, -3F, 3.2F, 3.2F, 4F),
                PartPose.offsetAndRotation(0F, 16F, 0F, 0.25F, 0F, 0F));
        p_body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(43, 11).mirror(false).addBox(-1.3F, -1.3F, 0F, 2.6F, 2.6F, 6F)
                        .texOffs(49, 40).mirror(false).addBox(-1.4F, -1F, 1.5F, 2.8F, 0.4F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 1F, -0.2F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(33, 31).mirror(false).addBox(-1.4F, -1.4F, -2.6F, 2.8F, 2.8F, 2.6F)
                        .texOffs(13, 40).mirror(false).addBox(-1.5F, -0.8F, -2.2F, 0.3F, 1.2F, 1.2F)
                        .texOffs(20, 40).mirror().addBox(1.2F, -0.8F, -2.2F, 0.3F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 0F, -3F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                        .texOffs(46, 31).mirror(false).addBox(-0.15F, -0.15F, -4.5F, 0.3F, 0.3F, 4.5F)
                        .texOffs(27, 40).mirror(false).addBox(-0.8F, -0.1F, -4.3F, 1.4F, 0.2F, 3F),
                PartPose.offsetAndRotation(0.7F, -1.3F, -2.2F, -0.9F, -0.35F, 0F));
        p_head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                        .texOffs(0, 40).mirror().addBox(-0.15F, -0.15F, -4.5F, 0.3F, 0.3F, 4.5F)
                        .texOffs(38, 40).mirror().addBox(-0.6F, -0.1F, -4.3F, 1.4F, 0.2F, 3F),
                PartPose.offsetAndRotation(-0.7F, -1.3F, -2.2F, -0.9F, 0.35F, 0F));
        p_body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(0F, -0.1F, -2F, 12F, 0.2F, 8.5F),
                PartPose.offsetAndRotation(1.4F, -1.2F, -1.5F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("left_hindwing", CubeListBuilder.create()
                        .texOffs(17, 22).mirror(false).addBox(0F, -0.1F, 0F, 8.5F, 0.2F, 6.5F),
                PartPose.offsetAndRotation(1.2F, -0.8F, 1.5F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(0, 47).mirror(false).addBox(0F, -0.15F, -0.15F, 3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(1.2F, 1.4F, -2F, 0F, 0F, -0.9F));
        p_body.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(9, 47).mirror(false).addBox(0F, -0.15F, -0.15F, 3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(1.2F, 1.4F, -0.6F, 0F, 0F, -0.9F));
        p_body.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(18, 47).mirror(false).addBox(0F, -0.15F, -0.15F, 3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(1.2F, 1.4F, 0.8F, 0F, 0F, -0.9F));
        p_body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 11).mirror().addBox(-12F, -0.1F, -2F, 12F, 0.2F, 8.5F),
                PartPose.offsetAndRotation(-1.4F, -1.2F, -1.5F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("right_hindwing", CubeListBuilder.create()
                        .texOffs(0, 31).mirror().addBox(-8.5F, -0.1F, 0F, 8.5F, 0.2F, 6.5F),
                PartPose.offsetAndRotation(-1.2F, -0.8F, 1.5F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(27, 47).mirror().addBox(-3F, -0.15F, -0.15F, 3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(-1.2F, 1.4F, -2F, 0F, 0F, 0.9F));
        p_body.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(36, 47).mirror().addBox(-3F, -0.15F, -0.15F, 3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(-1.2F, 1.4F, -0.6F, 0F, 0F, 0.9F));
        p_body.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(45, 47).mirror().addBox(-3F, -0.15F, -0.15F, 3F, 0.3F, 0.3F),
                PartPose.offsetAndRotation(-1.2F, 1.4F, 0.8F, 0F, 0F, 0.9F));
        return LayerDefinition.create(mesh, 64, 64);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GravemothEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float t = BeastAnim.phaseT(e, age, 6F);
        boolean dust = "dust_veil".equals(e.syncedAttackId());
        boolean resting = e.onGround() && e.syncedAttackId().isEmpty();
        if (resting) {
            leftWing.zRot -= 0.25F; rightWing.zRot += 0.25F;     // folded into a low tent
            leftWing.yRot += 0.5F; rightWing.yRot -= 0.5F;
            leftHind.yRot += 0.6F; rightHind.yRot -= 0.6F;
            leftWing.zRot += Mth.sin(age * 0.05F) * 0.05F;
        } else {
            float speed = dust && BeastAnim.releasing(e) ? 1.6F : 0.9F;
            float beat = Mth.sin(age * speed);
            leftWing.zRot -= beat * 0.9F;
            rightWing.zRot += beat * 0.9F;
            leftWing.yRot += Mth.cos(age * speed) * 0.2F;          // figure-eight sweep
            rightWing.yRot -= Mth.cos(age * speed) * 0.2F;
            float hb = Mth.sin(age * speed - 0.6F);
            leftHind.zRot -= hb * 0.7F;
            rightHind.zRot += hb * 0.7F;
            body.y += Math.max(0F, beat) * 1.0F;
        }
        abdomen.xRot += Mth.sin(age * 0.12F) * 0.06F;
        leftAntenna.xRot += Mth.sin(age * 0.3F) * 0.1F;
        rightAntenna.xRot += Mth.sin(age * 0.3F + 1F) * 0.1F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.4F;

        if (dust && BeastAnim.coiling(e)) {
            leftWing.zRot -= 0.9F * t; rightWing.zRot += 0.9F * t;  // wings held high, body tipped back
            leftHind.zRot -= 0.6F * t; rightHind.zRot += 0.6F * t;
            body.xRot -= 0.35F * t;
        } else if (!dust && !e.syncedAttackId().isEmpty()) {
            if (BeastAnim.coiling(e)) {
                abdomen.xRot += 0.5F * t; head.xRot -= 0.3F * t;
            } else if (BeastAnim.releasing(e)) {
                body.xRot += 0.5F; head.xRot += 0.4F;
            }
        }

        float f = BeastAnim.flinch(e, age);
        body.zRot += f * 0.4F;
        float d = BeastAnim.death(e, age);
        leftWing.zRot += d * 1.2F; rightWing.zRot -= d * 1.2F;
        abdomen.xRot += d * 0.5F;
    }
}
