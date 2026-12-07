package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.MistMacaqueEntity;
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
 * Mist Macaque (DESIGN-DOCUMENT §22c): a small grey monkey on all fours, built in {@code tools/mobs/macaque.py}
 * (edit there and re-run; it rewrites the GENERATED block and the texture). Poses in {@link MistMacaquePoses}.
 * Its long tail lags behind turns and bounces on landings ({@link SecondaryMotion}).
 */
public class MistMacaqueModel extends HierarchicalModel<MistMacaqueEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("mist_macaque"), "main");

    final ModelPart root;
    final ModelPart hips, torso, neck, head, jaw, ruff;
    final ModelPart leftThigh, rightThigh, leftShin, rightShin;
    final ModelPart leftArm, rightArm, leftForearm, rightForearm;
    final ModelPart[] tail = new ModelPart[5];

    public MistMacaqueModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        neck = torso.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        ruff = head.getChild("ruff");
        leftThigh = hips.getChild("left_thigh");
        rightThigh = hips.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
        leftArm = torso.getChild("left_arm");
        rightArm = torso.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        ModelPart seg = hips;
        for (int i = 0; i < tail.length; i++) {
            seg = seg.getChild("tail" + (i + 1));
            tail[i] = seg;
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/macaque.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 15).mirror(false).addBox(-2.2F, -2F, -2F, 4.4F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 14F, 3.5F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(45, 0).mirror(false).addBox(-1.1F, -0.6F, -1.2F, 2.2F, 5.2F, 2.4F),
                PartPose.offsetAndRotation(1.8F, 0.8F, 0F, -0.45F, 0F, 0F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(37, 15).mirror(false).addBox(-0.9F, 0F, -0.9F, 1.8F, 4.6F, 1.8F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, 0.95F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(13, 24).mirror(false).addBox(-1F, 0F, -3.2F, 2F, 1F, 3.8F),
                PartPose.offsetAndRotation(0F, 4.4F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(58, 0).mirror().addBox(-1.1F, -0.6F, -1.2F, 2.2F, 5.2F, 2.4F),
                PartPose.offsetAndRotation(-1.8F, 0.8F, 0F, -0.45F, 0F, 0F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(46, 15).mirror().addBox(-0.9F, 0F, -0.9F, 1.8F, 4.6F, 1.8F),
                PartPose.offsetAndRotation(0F, 4.6F, 0.2F, 0.95F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(26, 24).mirror().addBox(-1F, 0F, -3.2F, 2F, 1F, 3.8F),
                PartPose.offsetAndRotation(0F, 4.4F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-2.6F, -9F, -2.2F, 5.2F, 9F, 4.6F)
                        .texOffs(71, 0).mirror(false).addBox(-2F, -8.5F, -2.6F, 4F, 8F, 0.6F)
                        .texOffs(82, 0).mirror(false).addBox(-2F, -9.1F, 2F, 4F, 7.5F, 0.8F),
                PartPose.offsetAndRotation(0F, -1F, -1F, 1.15F, 0F, 0F));
        PartDefinition p_left_arm = p_torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(23, 0).mirror(false).addBox(-1F, -0.5F, -1.1F, 2F, 6.6F, 2.2F),
                PartPose.offsetAndRotation(2.5F, -7.9F, 0F, -1.1F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(19, 15).mirror(false).addBox(-0.85F, 0F, -0.9F, 1.7F, 6F, 1.8F),
                PartPose.offsetAndRotation(0F, 6.2F, 0F, -0.1F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(50, 24).mirror(false).addBox(-0.9F, 0F, -1.6F, 1.8F, 1F, 2.6F),
                PartPose.offsetAndRotation(0F, 5.8F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_right_arm = p_torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(34, 0).mirror().addBox(-1F, -0.5F, -1.1F, 2F, 6.6F, 2.2F),
                PartPose.offsetAndRotation(-2.5F, -7.9F, 0F, -1.1F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(28, 15).mirror().addBox(-0.85F, 0F, -0.9F, 1.7F, 6F, 1.8F),
                PartPose.offsetAndRotation(0F, 6.2F, 0F, -0.1F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(61, 24).mirror().addBox(-0.9F, 0F, -1.6F, 1.8F, 1F, 2.6F),
                PartPose.offsetAndRotation(0F, 5.8F, 0F, 0.1F, 0F, 0F));
        PartDefinition p_neck = p_torso.addOrReplaceChild("neck", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -8.9F, -0.5F, -0.69F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(93, 0).mirror(false).addBox(-2.2F, -4.2F, -2.4F, 4.4F, 4.2F, 4F)
                        .texOffs(72, 24).mirror(false).addBox(-1.7F, -3.4F, -2.8F, 3.4F, 2.8F, 0.5F)
                        .texOffs(83, 24).mirror(false).addBox(-1.2F, -1.6F, -4.2F, 2.4F, 1.6F, 1.5F)
                        .texOffs(9, 31).mirror(false).addBox(-0.7F, -1.6F, -4.3F, 1.4F, 0.5F, 0.2F)
                        .texOffs(16, 31).mirror(false).addBox(-1.5F, -3F, -2.9F, 1.1F, 0.8F, 0.2F)
                        .texOffs(23, 31).mirror().addBox(0.4F, -3F, -2.9F, 1.1F, 0.8F, 0.2F)
                        .texOffs(30, 31).mirror(false).addBox(-2F, -3.6F, -3F, 4F, 0.6F, 0.8F),
                PartPose.offsetAndRotation(0F, -0.8F, -0.8F, -0.46F, 0F, 0F));
        p_head.addOrReplaceChild("ruff", CubeListBuilder.create()
                        .texOffs(55, 15).mirror(false).addBox(-3F, -2.6F, -1.4F, 0.9F, 3.6F, 2.4F)
                        .texOffs(64, 15).mirror().addBox(2.1F, -2.6F, -1.4F, 0.9F, 3.6F, 2.4F)
                        .texOffs(94, 24).mirror(false).addBox(-1.6F, 0F, -2F, 3.2F, 1.2F, 2F),
                PartPose.offsetAndRotation(0F, -1.8F, -1F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(107, 24).mirror(false).addBox(-0.3F, -0.8F, -0.6F, 0.6F, 1.4F, 1.2F),
                PartPose.offsetAndRotation(2.3F, -2.8F, 0F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(114, 24).mirror().addBox(-0.3F, -0.8F, -0.6F, 0.6F, 1.4F, 1.2F),
                PartPose.offsetAndRotation(-2.3F, -2.8F, 0F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 31).mirror(false).addBox(-1F, 0F, -1.6F, 2F, 0.7F, 1.8F),
                PartPose.offsetAndRotation(0F, -0.2F, -2.4F, 0F, 0F, 0F));
        PartDefinition p_tail1 = p_hips.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(73, 15).mirror(false).addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 4.2F),
                PartPose.offsetAndRotation(0F, -1F, 1.8F, 0.55F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(88, 15).mirror(false).addBox(-0.54F, -0.54F, 0F, 1.08F, 1.08F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0.25F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(103, 15).mirror(false).addBox(-0.48F, -0.48F, 0F, 0.96F, 0.96F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0.15F, 0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(116, 15).mirror(false).addBox(-0.42F, -0.42F, 0F, 0.84F, 0.84F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, -0.2F, 0F, 0F));
        PartDefinition p_tail5 = p_tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(0, 24).mirror(false).addBox(-0.36F, -0.36F, 0F, 0.72F, 0.72F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, -0.55F, 0F, 0F));
        p_tail5.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(39, 24).mirror(false).addBox(-0.6F, -0.6F, 0F, 1.2F, 1.2F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, -0.4F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 64);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MistMacaqueEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);

        // Quick bounding gait: the back legs push together, the front pair lands together, the spine flexes.
        float w = limbSwing * 0.9F;
        float bound = Mth.sin(w);
        hips.y -= Math.max(0F, bound) * 1.5F * amt;
        torso.xRot += bound * 0.12F * amt;
        leftThigh.xRot += Mth.cos(w) * 0.9F * amt;
        rightThigh.xRot += Mth.cos(w + 0.4F) * 0.9F * amt;
        leftShin.xRot += Math.max(0F, -Mth.cos(w)) * 0.6F * amt;
        rightShin.xRot += Math.max(0F, -Mth.cos(w + 0.4F)) * 0.6F * amt;
        leftArm.xRot -= Mth.cos(w) * 0.85F * amt;
        rightArm.xRot -= Mth.cos(w + 0.4F) * 0.85F * amt;
        leftForearm.xRot -= Math.max(0F, Mth.cos(w)) * 0.5F * amt;
        rightForearm.xRot -= Math.max(0F, Mth.cos(w + 0.4F)) * 0.5F * amt;

        // Twitchy head: quick looks and a chatter of the jaw now and then.
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        float chatter = Mth.sin(ageInTicks * 1.7F) > 0.6F && Mth.sin(ageInTicks * 0.13F) > 0.7F ? 0.25F : 0F;
        jaw.xRot += chatter;

        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.14F, 0.78F);
        for (int i = 0; i < tail.length; i++) {
            float lag = 0.4F + i * 0.18F;
            tail[i].yRot += st.swing * lag + Mth.sin(ageInTicks * 0.15F - i * 0.7F) * 0.08F;
            tail[i].xRot += st.sag * 0.2F * lag - amt * 0.08F * i + Mth.cos(ageInTicks * 0.1F - i) * 0.04F;
        }
        ruff.yRot += st.swing * 0.2F;

        MistMacaquePoses.apply(this, entity, ageInTicks);
    }
}
