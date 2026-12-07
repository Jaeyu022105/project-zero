package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.WargEntity;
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
 * Bloodmoon Warg (DESIGN-DOCUMENT §22f): a heavy-shouldered wolf-beast built in {@code tools/mobs/warg.py}
 * (edit there and re-run; it rewrites the GENERATED block and the texture). Poses in {@link WargPoses}.
 * It trots at walking pace and gallops when it runs; its mane, neck and brush tail lag behind turns
 * ({@link SecondaryMotion}). It carries its head low when it has a target.
 */
public class WargModel extends HierarchicalModel<WargEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("warg"), "main");

    final ModelPart root;
    final ModelPart chest, loins, neck, head, jaw, leftEar, rightEar;
    final ModelPart leftFront, rightFront, leftFrontShin, rightFrontShin;
    final ModelPart leftThigh, rightThigh, leftShank, rightShank;
    final ModelPart[] tail = new ModelPart[4];
    final ModelPart[] mane = new ModelPart[4];

    public WargModel(ModelPart root) {
        this.root = root;
        chest = root.getChild("chest");
        loins = chest.getChild("loins");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftFront = chest.getChild("left_front_leg");
        rightFront = chest.getChild("right_front_leg");
        leftFrontShin = leftFront.getChild("left_front_shin");
        rightFrontShin = rightFront.getChild("right_front_shin");
        leftThigh = loins.getChild("left_thigh");
        rightThigh = loins.getChild("right_thigh");
        leftShank = leftThigh.getChild("left_shank");
        rightShank = rightThigh.getChild("right_shank");
        ModelPart seg = loins;
        for (int i = 0; i < tail.length; i++) {
            seg = seg.getChild("tail" + (i + 1));
            tail[i] = seg;
        }
        for (int i = 0; i < mane.length; i++) {
            mane[i] = chest.getChild("mane_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/warg.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-5F, -5.5F, -6.5F, 10F, 11F, 12F)
                        .texOffs(0, 38).mirror(false).addBox(-3.5F, 4F, -6F, 7F, 2.2F, 9F)
                        .texOffs(33, 38).mirror(false).addBox(-4.5F, -6.2F, -4F, 9F, 2F, 10F),
                PartPose.offsetAndRotation(0F, 8.5F, -4F, -0.08F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_0", CubeListBuilder.create()
                        .texOffs(0, 72).mirror(false).addBox(-3.5F, -4.5F, -1.2F, 7F, 4.5F, 2.6F),
                PartPose.offsetAndRotation(0F, -5.8F, -6F, -0.45F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_1", CubeListBuilder.create()
                        .texOffs(84, 72).mirror(false).addBox(-3.1F, -4F, -1.2F, 6.2F, 4F, 2.6F),
                PartPose.offsetAndRotation(0F, -5.8F, -3F, -0.45F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_2", CubeListBuilder.create()
                        .texOffs(105, 72).mirror(false).addBox(-2.7F, -3.2F, -1.2F, 5.4F, 3.2F, 2.6F),
                PartPose.offsetAndRotation(0F, -5.8F, 0F, -0.45F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_3", CubeListBuilder.create()
                        .texOffs(42, 81).mirror(false).addBox(-2.3F, -2.4F, -1.2F, 4.6F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(0F, -5.8F, 3F, -0.45F, 0F, 0F));
        p_chest.addOrReplaceChild("left_ruff", CubeListBuilder.create()
                        .texOffs(84, 51).mirror(false).addBox(-0.8F, -2.5F, -1.2F, 1.6F, 4.5F, 3.6F),
                PartPose.offsetAndRotation(5F, -2F, -5F, 0F, -0.3F, -0.35F));
        p_chest.addOrReplaceChild("right_ruff", CubeListBuilder.create()
                        .texOffs(97, 51).mirror().addBox(-0.8F, -2.5F, -1.2F, 1.6F, 4.5F, 3.6F),
                PartPose.offsetAndRotation(-5F, -2F, -5F, 0F, 0.3F, 0.35F));
        PartDefinition p_loins = p_chest.addOrReplaceChild("loins", CubeListBuilder.create()
                        .texOffs(45, 0).mirror(false).addBox(-4F, -4F, 0F, 8F, 8.5F, 10F)
                        .texOffs(72, 38).mirror(false).addBox(-3.5F, -4.6F, 0.5F, 7F, 1.5F, 8.5F)
                        .texOffs(0, 51).mirror(false).addBox(-2.8F, 3.8F, 0.5F, 5.6F, 1.2F, 8F),
                PartPose.offsetAndRotation(0F, -1F, 5F, 0.16F, 0F, 0F));
        PartDefinition p_left_thigh = p_loins.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(0, 24).mirror(false).addBox(-1.8F, -1.5F, -2.6F, 3.6F, 7F, 5.2F),
                PartPose.offsetAndRotation(3.2F, 1F, 7F, 0.35F, 0F, 0F));
        PartDefinition p_left_shank = p_left_thigh.addOrReplaceChild("left_shank", CubeListBuilder.create()
                        .texOffs(110, 51).mirror(false).addBox(-1.5F, 0F, -1.6F, 3F, 5F, 3.2F),
                PartPose.offsetAndRotation(0F, 5.3F, 0.6F, -0.9F, 0F, 0F));
        PartDefinition p_left_hock = p_left_shank.addOrReplaceChild("left_hock", CubeListBuilder.create()
                        .texOffs(0, 62).mirror(false).addBox(-1.1F, 0F, -1.1F, 2.2F, 5.6F, 2.2F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.68F, 0F, 0F));
        p_left_hock.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .texOffs(59, 81).mirror(false).addBox(-1.6F, 0F, -2.6F, 3.2F, 1.5F, 3.6F)
                        .texOffs(24, 96).mirror(false).addBox(-1.3F, 0.6F, -3.3F, 0.7F, 0.7F, 0.9F)
                        .texOffs(29, 96).mirror(false).addBox(-0.4F, 0.6F, -3.3F, 0.7F, 0.7F, 0.9F)
                        .texOffs(34, 96).mirror(false).addBox(0.5F, 0.6F, -3.3F, 0.7F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_right_thigh = p_loins.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(21, 24).mirror().addBox(-1.8F, -1.5F, -2.6F, 3.6F, 7F, 5.2F),
                PartPose.offsetAndRotation(-3.2F, 1F, 7F, 0.35F, 0F, 0F));
        PartDefinition p_right_shank = p_right_thigh.addOrReplaceChild("right_shank", CubeListBuilder.create()
                        .texOffs(13, 62).mirror().addBox(-1.5F, 0F, -1.6F, 3F, 5F, 3.2F),
                PartPose.offsetAndRotation(0F, 5.3F, 0.6F, -0.9F, 0F, 0F));
        PartDefinition p_right_hock = p_right_shank.addOrReplaceChild("right_hock", CubeListBuilder.create()
                        .texOffs(28, 62).mirror().addBox(-1.1F, 0F, -1.1F, 2.2F, 5.6F, 2.2F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.68F, 0F, 0F));
        p_right_hock.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(76, 81).mirror().addBox(-1.6F, 0F, -2.6F, 3.2F, 1.5F, 3.6F)
                        .texOffs(39, 96).mirror(false).addBox(-1.3F, 0.6F, -3.3F, 0.7F, 0.7F, 0.9F)
                        .texOffs(44, 96).mirror(false).addBox(-0.4F, 0.6F, -3.3F, 0.7F, 0.7F, 0.9F)
                        .texOffs(49, 96).mirror(false).addBox(0.5F, 0.6F, -3.3F, 0.7F, 0.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_tail1 = p_loins.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(41, 62).mirror(false).addBox(-1.4F, -1.4F, 0F, 2.8F, 2.8F, 6F),
                PartPose.offsetAndRotation(0F, -2.6F, 9.6F, -0.65F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(29, 51).mirror(false).addBox(-1.7F, -1.7F, 0F, 3.4F, 3.4F, 5.5F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.25F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(60, 62).mirror(false).addBox(-1.8F, -1.8F, 0F, 3.6F, 3.6F, 5F),
                PartPose.offsetAndRotation(0F, 0F, 5.1F, -0.15F, 0F, 0F));
        p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(21, 72).mirror(false).addBox(-1.5F, -1.5F, 0F, 3F, 3F, 4.5F),
                PartPose.offsetAndRotation(0F, 0F, 4.6F, -0.1F, 0F, 0F));
        PartDefinition p_left_front_leg = p_chest.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(42, 24).mirror(false).addBox(-2.1F, -1F, -2.4F, 4.2F, 7.5F, 4.8F),
                PartPose.offsetAndRotation(3.6F, 2.4F, -3F, 0.08F, 0F, 0F));
        PartDefinition p_left_front_shin = p_left_front_leg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(50, 51).mirror(false).addBox(-1.7F, 0F, -1.7F, 3.4F, 5.5F, 3.4F),
                PartPose.offsetAndRotation(0F, 6.3F, 0F, -0.06F, 0F, 0F));
        p_left_front_shin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .texOffs(93, 81).mirror(false).addBox(-1.9F, 0F, -2.6F, 3.8F, 1.7F, 4F)
                        .texOffs(59, 89).mirror(false).addBox(-1.7F, 1.2F, -2.4F, 3.4F, 0.5F, 3.6F)
                        .texOffs(54, 96).mirror(false).addBox(-1.6F, 0.7F, -3.4F, 0.8F, 0.8F, 1F)
                        .texOffs(59, 96).mirror(false).addBox(-0.5F, 0.7F, -3.4F, 0.8F, 0.8F, 1F)
                        .texOffs(64, 96).mirror(false).addBox(0.6F, 0.7F, -3.4F, 0.8F, 0.8F, 1F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_front_leg = p_chest.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(63, 24).mirror().addBox(-2.1F, -1F, -2.4F, 4.2F, 7.5F, 4.8F),
                PartPose.offsetAndRotation(-3.6F, 2.4F, -3F, 0.08F, 0F, 0F));
        PartDefinition p_right_front_shin = p_right_front_leg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(67, 51).mirror().addBox(-1.7F, 0F, -1.7F, 3.4F, 5.5F, 3.4F),
                PartPose.offsetAndRotation(0F, 6.3F, 0F, -0.06F, 0F, 0F));
        p_right_front_shin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(110, 81).mirror().addBox(-1.9F, 0F, -2.6F, 3.8F, 1.7F, 4F)
                        .texOffs(76, 89).mirror().addBox(-1.7F, 1.2F, -2.4F, 3.4F, 0.5F, 3.6F)
                        .texOffs(69, 96).mirror(false).addBox(-1.6F, 0.7F, -3.4F, 0.8F, 0.8F, 1F)
                        .texOffs(74, 96).mirror(false).addBox(-0.5F, 0.7F, -3.4F, 0.8F, 0.8F, 1F)
                        .texOffs(79, 96).mirror(false).addBox(0.6F, 0.7F, -3.4F, 0.8F, 0.8F, 1F),
                PartPose.offsetAndRotation(0F, 5.4F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(82, 0).mirror(false).addBox(-3.4F, -3.4F, -6F, 6.8F, 6.8F, 7F)
                        .texOffs(38, 72).mirror(false).addBox(-2.6F, 2.6F, -5.6F, 5.2F, 1.6F, 6F),
                PartPose.offsetAndRotation(0F, -2F, -6F, 0.35F, 0F, 0F));
        p_neck.addOrReplaceChild("neck_mane", CubeListBuilder.create()
                        .texOffs(79, 62).mirror(false).addBox(-2.6F, -3.4F, -2.5F, 5.2F, 3.4F, 5F),
                PartPose.offsetAndRotation(0F, -3.2F, -2.5F, -0.5F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(84, 24).mirror(false).addBox(-3.4F, -3.2F, -5.6F, 6.8F, 6F, 6.2F)
                        .texOffs(93, 89).mirror(false).addBox(-3.6F, -3.8F, -5.9F, 7.2F, 1.4F, 3F)
                        .texOffs(102, 62).mirror(false).addBox(-1.9F, -1.6F, -11.4F, 3.8F, 3F, 6F)
                        .texOffs(0, 89).mirror(false).addBox(-1.6F, -1.9F, -11F, 3.2F, 0.6F, 5F)
                        .texOffs(116, 89).mirror(false).addBox(-1.2F, -1.8F, -12.1F, 2.4F, 1.6F, 1F)
                        .texOffs(0, 81).mirror(false).addBox(-2F, 1F, -11.3F, 4F, 0.6F, 5.6F)
                        .texOffs(0, 96).mirror(false).addBox(-1.8F, 1.2F, -10.9F, 0.6F, 1.4F, 0.6F)
                        .texOffs(5, 96).mirror().addBox(1.2F, 1.2F, -10.9F, 0.6F, 1.4F, 0.6F)
                        .texOffs(10, 96).mirror(false).addBox(-3.45F, -2.4F, -5.2F, 0.2F, 0.9F, 1.4F)
                        .texOffs(17, 96).mirror().addBox(3.25F, -2.4F, -5.2F, 0.2F, 0.9F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, -5.5F, -0.32F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(19, 89).mirror(false).addBox(-1F, -3.2F, -0.6F, 2F, 3.2F, 1.2F),
                PartPose.offsetAndRotation(2.2F, -3F, -1.6F, 0.75F, 0F, 0.25F));
        p_head.addOrReplaceChild("left_cheek", CubeListBuilder.create()
                        .texOffs(28, 89).mirror(false).addBox(-0.6F, -1.4F, -0.8F, 1.2F, 3F, 2.8F),
                PartPose.offsetAndRotation(3.2F, 0F, -2.2F, 0F, -0.4F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(39, 89).mirror().addBox(-1F, -3.2F, -0.6F, 2F, 3.2F, 1.2F),
                PartPose.offsetAndRotation(-2.2F, -3F, -1.6F, 0.75F, 0F, -0.25F));
        p_head.addOrReplaceChild("right_cheek", CubeListBuilder.create()
                        .texOffs(48, 89).mirror().addBox(-0.6F, -1.4F, -0.8F, 1.2F, 3F, 2.8F),
                PartPose.offsetAndRotation(-3.2F, 0F, -2.2F, 0F, 0.4F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(63, 72).mirror(false).addBox(-1.7F, 0F, -6F, 3.4F, 1.4F, 6F)
                        .texOffs(21, 81).mirror(false).addBox(-2.2F, 1F, -4F, 4.4F, 1.2F, 4.6F)
                        .texOffs(84, 96).mirror(false).addBox(-1.5F, -0.6F, -5.8F, 0.5F, 0.7F, 0.5F)
                        .texOffs(89, 96).mirror().addBox(1F, -0.6F, -5.8F, 0.5F, 0.7F, 0.5F),
                PartPose.offsetAndRotation(0F, 1.6F, -5F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WargEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);
        boolean gallop = limbSwingAmount > 0.55F;

        if (gallop) {
            // Rotary gallop: front pair then back pair, the spine bending between the strides.
            float w = limbSwing * 0.75F;
            float flex = Mth.sin(w);
            chest.xRot += flex * 0.10F;
            chest.y -= Math.max(0F, flex) * 1.4F;
            loins.xRot -= flex * 0.18F;
            leftFront.xRot += Mth.cos(w) * 1.0F;
            rightFront.xRot += Mth.cos(w + 0.5F) * 1.0F;
            leftFrontShin.xRot += Math.max(0F, Mth.sin(w)) * 0.8F;
            rightFrontShin.xRot += Math.max(0F, Mth.sin(w + 0.5F)) * 0.8F;
            leftThigh.xRot -= Mth.cos(w + 0.3F) * 0.9F;
            rightThigh.xRot -= Mth.cos(w + 0.8F) * 0.9F;
            leftShank.xRot += Math.max(0F, -Mth.sin(w + 0.3F)) * 0.6F;
            rightShank.xRot += Math.max(0F, -Mth.sin(w + 0.8F)) * 0.6F;
        } else {
            // Trot: diagonal pairs.
            float w = limbSwing * 0.9F;
            float a = Mth.cos(w) * 0.7F * amt;
            leftFront.xRot += a;
            rightThigh.xRot += a;
            rightFront.xRot -= a;
            leftThigh.xRot -= a;
            leftFrontShin.xRot += Math.max(0F, Mth.sin(w)) * 0.5F * amt;
            rightFrontShin.xRot += Math.max(0F, -Mth.sin(w)) * 0.5F * amt;
            chest.y -= Math.abs(Mth.sin(w)) * 0.6F * amt;
        }

        // Breathing, panting and a low, stalking head when it hunts.
        float breath = Mth.sin(ageInTicks * (entity.isAggressive() ? 0.35F : 0.1F));
        chest.xRot += breath * 0.015F;
        jaw.xRot += entity.isAggressive() ? 0.12F + breath * 0.08F : 0F;
        if (entity.isAggressive()) {
            neck.xRot += 0.25F;
            head.xRot -= 0.2F;
            leftEar.xRot += 0.25F;
            rightEar.xRot += 0.25F;
        }
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;

        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.12F, 0.8F);
        neck.yRot -= st.swing * 0.25F;      // the head leads the turn, the tail trails it
        for (int i = 0; i < tail.length; i++) {
            float lag = 0.4F + i * 0.2F;
            tail[i].yRot += st.swing * lag + Mth.sin(ageInTicks * 0.12F - i * 0.6F) * 0.06F;
            tail[i].xRot += st.sag * 0.25F * lag - (gallop ? 0.35F : amt * 0.15F) * (i == 0 ? 1F : 0.3F);
        }
        for (int i = 0; i < mane.length; i++) {
            mane[i].xRot += st.sag * 0.3F + amt * 0.15F;
            mane[i].zRot += st.swing * 0.2F;
        }

        WargPoses.apply(this, entity, ageInTicks);
    }
}
