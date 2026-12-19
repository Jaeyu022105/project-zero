package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.beast.SilkfangBroodEntity;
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
 * Silkfang Brood: built in {@code tools/mobs/beasts.py}. Alternating-tetrapod spider gait, a twitching
 * abdomen at idle; while hanging it shows its thread and draws its legs in, swaying slowly.
 * Attack {@code silk_bite}: rears onto its back legs with front legs raised, then pounces fangs-first.
 */
public class SilkfangBroodModel extends HierarchicalModel<SilkfangBroodEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("silkfang_brood"), "main");

    private final ModelPart root, body, abdomen, thread;
    private final ModelPart[] left = new ModelPart[4];
    private final ModelPart[] right = new ModelPart[4];

    public SilkfangBroodModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        abdomen = body.getChild("abdomen");
        thread = root.getChild("thread");
        for (int i = 0; i < 4; i++) {
            left[i] = body.getChild("left_leg" + i);
            right[i] = body.getChild("right_leg" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(26, 0).mirror(false).addBox(-1.5F, -1.2F, -1.8F, 3F, 2.2F, 3F)
                        .texOffs(52, 0).mirror(false).addBox(-1F, -0.9F, -1.85F, 2F, 0.6F, 0.2F)
                        .texOffs(59, 0).mirror(false).addBox(-0.9F, 0.6F, -2.4F, 0.6F, 1F, 0.6F)
                        .texOffs(0, 50).mirror().addBox(0.3F, 0.6F, -2.4F, 0.6F, 1F, 0.6F),
                PartPose.offsetAndRotation(0F, 21.5F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(5, 0).mirror(false).addBox(-2.2F, -2F, 0F, 4.4F, 3.6F, 4.6F)
                        .texOffs(39, 0).mirror(false).addBox(-1.2F, -2.2F, 0.8F, 2.4F, 0.4F, 3F),
                PartPose.offsetAndRotation(0F, -0.6F, 1.2F, -0.3F, 0F, 0F));
        PartDefinition p_left_leg0 = p_body.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(5, 50).mirror(false).addBox(0F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(1.4F, 0.2F, -1.2F, 0F, 0.7F, -0.75F));
        p_left_leg0.addOrReplaceChild("left_shin0", CubeListBuilder.create()
                        .texOffs(14, 50).mirror(false).addBox(0F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_left_leg1 = p_body.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(25, 50).mirror(false).addBox(0F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(1.4F, 0.2F, -0.4F, 0F, 0.25F, -0.75F));
        p_left_leg1.addOrReplaceChild("left_shin1", CubeListBuilder.create()
                        .texOffs(34, 50).mirror(false).addBox(0F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_left_leg2 = p_body.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(45, 50).mirror(false).addBox(0F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(1.4F, 0.2F, 0.4F, 0F, -0.2F, -0.75F));
        p_left_leg2.addOrReplaceChild("left_shin2", CubeListBuilder.create()
                        .texOffs(54, 50).mirror(false).addBox(0F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_left_leg3 = p_body.addOrReplaceChild("left_leg3", CubeListBuilder.create()
                        .texOffs(0, 53).mirror(false).addBox(0F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(1.4F, 0.2F, 1.2F, 0F, -0.65F, -0.75F));
        p_left_leg3.addOrReplaceChild("left_shin3", CubeListBuilder.create()
                        .texOffs(9, 53).mirror(false).addBox(0F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(2.8F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_right_leg0 = p_body.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(20, 53).mirror().addBox(-2.8F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-1.4F, 0.2F, -1.2F, 0F, -0.7F, 0.75F));
        p_right_leg0.addOrReplaceChild("right_shin0", CubeListBuilder.create()
                        .texOffs(29, 53).mirror().addBox(-3.22F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(-2.8F, 0F, 0F, 0F, 0F, -1.55F));
        PartDefinition p_right_leg1 = p_body.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(40, 53).mirror().addBox(-2.8F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-1.4F, 0.2F, -0.4F, 0F, -0.25F, 0.75F));
        p_right_leg1.addOrReplaceChild("right_shin1", CubeListBuilder.create()
                        .texOffs(49, 53).mirror().addBox(-3.22F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(-2.8F, 0F, 0F, 0F, 0F, -1.55F));
        PartDefinition p_right_leg2 = p_body.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(0, 56).mirror().addBox(-2.8F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-1.4F, 0.2F, 0.4F, 0F, 0.2F, 0.75F));
        p_right_leg2.addOrReplaceChild("right_shin2", CubeListBuilder.create()
                        .texOffs(9, 56).mirror().addBox(-3.22F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(-2.8F, 0F, 0F, 0F, 0F, -1.55F));
        PartDefinition p_right_leg3 = p_body.addOrReplaceChild("right_leg3", CubeListBuilder.create()
                        .texOffs(20, 56).mirror().addBox(-2.8F, -0.3F, -0.3F, 2.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-1.4F, 0.2F, 1.2F, 0F, 0.65F, 0.75F));
        p_right_leg3.addOrReplaceChild("right_shin3", CubeListBuilder.create()
                        .texOffs(29, 56).mirror().addBox(-3.22F, -0.24F, -0.24F, 3.22F, 0.48F, 0.48F),
                PartPose.offsetAndRotation(-2.8F, 0F, 0F, 0F, 0F, -1.55F));
        root.addOrReplaceChild("thread", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.15F, -48F, -0.15F, 0.3F, 48F, 0.3F),
                PartPose.offsetAndRotation(0F, 19.6F, 1.4F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SilkfangBroodEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean hanging = e.isHanging();
        thread.visible = hanging;
        float amt = Math.min(1F, limbSwingAmount);
        float w = limbSwing * 2.2F;
        for (int i = 0; i < 4; i++) {
            float ph = (i % 2 == 0) ? 0F : Mth.PI;               // legs 0,2 of one side move with 1,3 of the other
            left[i].yRot += Mth.cos(w + ph) * 0.4F * amt;
            right[i].yRot -= Mth.cos(w + ph + Mth.PI) * 0.4F * amt;
            left[i].zRot += Math.max(0F, Mth.sin(w + ph)) * 0.3F * amt;
            right[i].zRot -= Math.max(0F, Mth.sin(w + ph + Mth.PI)) * 0.3F * amt;
        }
        body.y -= Math.abs(Mth.sin(w)) * 0.3F * amt;
        abdomen.xRot += Mth.sin(age * 0.3F) * 0.05F;
        body.yRot += yaw * Mth.DEG_TO_RAD * 0.3F;

        if (hanging) {
            body.zRot += Mth.sin(age * 0.05F) * 0.08F;
            for (int i = 0; i < 4; i++) { left[i].zRot -= 0.7F; right[i].zRot += 0.7F; }   // legs drawn in
        }

        float t = BeastAnim.phaseT(e, age, 4F);
        if (BeastAnim.coiling(e)) {
            body.xRot -= 0.5F * t;
            left[0].zRot -= 0.9F * t; right[0].zRot += 0.9F * t;
            left[1].zRot -= 0.5F * t; right[1].zRot += 0.5F * t;
        } else if (BeastAnim.releasing(e)) {
            body.xRot += 0.3F;
            left[0].yRot -= 0.6F; right[0].yRot += 0.6F;
        }

        float f = BeastAnim.flinch(e, age);
        body.xRot -= f * 0.3F;
        float d = BeastAnim.death(e, age);
        for (int i = 0; i < 4; i++) { left[i].zRot -= d * 1.1F; right[i].zRot += d * 1.1F; }
    }
}
