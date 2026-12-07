package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.SpitbloomEntity;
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
 * Spitbloom (DESIGN-DOCUMENT §22f), built in {@code tools/mobs/plants.py}: a turret flower. Its stem sways and
 * its head tracks the target. Before it spits, the stem bends back, the pod swells and the petals flare; then the
 * stem whips forward and the pod squeezes the seed out of its mouth.
 */
public class SpitbloomModel extends HierarchicalModel<SpitbloomEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("spitbloom"), "main");

    final ModelPart root, head, mouth;
    final ModelPart[] stem = new ModelPart[3];
    final ModelPart[] petals = new ModelPart[6];
    final ModelPart[] leaves = new ModelPart[4];

    public SpitbloomModel(ModelPart root) {
        this.root = root;
        ModelPart base = root.getChild("base");
        stem[0] = base.getChild("stem");
        stem[1] = stem[0].getChild("stem_2");
        stem[2] = stem[1].getChild("stem_3");
        head = stem[2].getChild("head");
        mouth = head.getChild("mouth");
        for (int i = 0; i < 6; i++) petals[i] = head.getChild("petal_" + i);
        for (int i = 0; i < 4; i++) leaves[i] = base.getChild("leaf_" + i);
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 15).mirror(false).addBox(-3.5F, -2F, -3.5F, 7F, 2F, 7F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_base.addOrReplaceChild("leaf_0", CubeListBuilder.create()
                        .texOffs(29, 15).mirror(false).addBox(-2.5F, -0.5F, -9F, 5F, 0.6F, 8F)
                        .texOffs(0, 25).mirror(false).addBox(-0.4F, -0.7F, -8.5F, 0.8F, 0.4F, 7.5F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0.45F, 0.3F, 0F));
        p_base.addOrReplaceChild("leaf_1", CubeListBuilder.create()
                        .texOffs(19, 25).mirror(false).addBox(-2.5F, -0.5F, -9F, 5F, 0.6F, 8F)
                        .texOffs(46, 25).mirror(false).addBox(-0.4F, -0.7F, -8.5F, 0.8F, 0.4F, 7.5F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0.45F, 1.9F, 0F));
        p_base.addOrReplaceChild("leaf_2", CubeListBuilder.create()
                        .texOffs(0, 35).mirror(false).addBox(-2.5F, -0.5F, -9F, 5F, 0.6F, 8F)
                        .texOffs(27, 35).mirror(false).addBox(-0.4F, -0.7F, -8.5F, 0.8F, 0.4F, 7.5F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0.45F, 3.4F, 0F));
        p_base.addOrReplaceChild("leaf_3", CubeListBuilder.create()
                        .texOffs(0, 45).mirror(false).addBox(-2.5F, -0.5F, -9F, 5F, 0.6F, 8F)
                        .texOffs(27, 45).mirror(false).addBox(-0.4F, -0.7F, -8.5F, 0.8F, 0.4F, 7.5F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0.45F, 5F, 0F));
        PartDefinition p_stem = p_base.addOrReplaceChild("stem", CubeListBuilder.create()
                        .texOffs(46, 45).mirror(false).addBox(-1.7F, -4.5F, -1.7F, 3.4F, 4.5F, 3.4F)
                        .texOffs(46, 80).mirror(false).addBox(-1.9F, -4F, -0.4F, 0.4F, 3.5F, 0.8F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_stem_2 = p_stem.addOrReplaceChild("stem_2", CubeListBuilder.create()
                        .texOffs(0, 55).mirror(false).addBox(-1.5F, -4.5F, -1.5F, 3F, 4.5F, 3F)
                        .texOffs(51, 80).mirror(false).addBox(-1.7F, -4F, -0.4F, 0.4F, 3.5F, 0.8F),
                PartPose.offsetAndRotation(0F, -4.3F, 0F, -0.08F, 0F, 0F));
        PartDefinition p_stem_3 = p_stem_2.addOrReplaceChild("stem_3", CubeListBuilder.create()
                        .texOffs(38, 55).mirror(false).addBox(-1.35F, -4F, -1.35F, 2.7F, 4F, 2.7F)
                        .texOffs(56, 80).mirror(false).addBox(-1.55F, -3.5F, -0.4F, 0.4F, 3F, 0.8F),
                PartPose.offsetAndRotation(0F, -4.3F, 0F, 0.06F, 0F, 0F));
        PartDefinition p_head = p_stem_3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.5F, -7F, -3.5F, 7F, 7F, 7F)
                        .texOffs(13, 55).mirror(false).addBox(-2.6F, -8.2F, -2.6F, 5.2F, 1.4F, 5.2F)
                        .texOffs(29, 0).mirror(false).addBox(-3.8F, -1.2F, -3.8F, 7.6F, 1.4F, 7.6F),
                PartPose.offsetAndRotation(0F, -3.8F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("mouth", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-2F, -2F, -2F, 4F, 4F, 2.2F)
                        .texOffs(0, 88).mirror(false).addBox(-1F, -1F, -2.2F, 2F, 2F, 0.4F),
                PartPose.offsetAndRotation(0F, -4F, -3.5F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("petal_0", CubeListBuilder.create()
                        .texOffs(15, 64).mirror(false).addBox(-2.2F, -0.3F, 0F, 4.4F, 0.6F, 6F),
                PartPose.offsetAndRotation(0F, -2F, -3.4F, 0.9F, 3.142F, 0F));
        p_head.addOrReplaceChild("petal_1", CubeListBuilder.create()
                        .texOffs(38, 64).mirror(false).addBox(-2.2F, -0.3F, 0F, 4.4F, 0.6F, 6F),
                PartPose.offsetAndRotation(2.944F, -2F, -1.7F, 0.9F, 2.094F, 0F));
        p_head.addOrReplaceChild("petal_2", CubeListBuilder.create()
                        .texOffs(0, 72).mirror(false).addBox(-2.2F, -0.3F, 0F, 4.4F, 0.6F, 6F),
                PartPose.offsetAndRotation(2.944F, -2F, 1.7F, 0.9F, 1.047F, 0F));
        p_head.addOrReplaceChild("petal_3", CubeListBuilder.create()
                        .texOffs(23, 72).mirror(false).addBox(-2.2F, -0.3F, 0F, 4.4F, 0.6F, 6F),
                PartPose.offsetAndRotation(0F, -2F, 3.4F, 0.9F, 0F, 0F));
        p_head.addOrReplaceChild("petal_4", CubeListBuilder.create()
                        .texOffs(0, 80).mirror(false).addBox(-2.2F, -0.3F, 0F, 4.4F, 0.6F, 6F),
                PartPose.offsetAndRotation(-2.944F, -2F, 1.7F, 0.9F, -1.047F, 0F));
        p_head.addOrReplaceChild("petal_5", CubeListBuilder.create()
                        .texOffs(23, 80).mirror(false).addBox(-2.2F, -0.3F, 0F, 4.4F, 0.6F, 6F),
                PartPose.offsetAndRotation(-2.944F, -2F, -1.7F, 0.9F, -2.094F, 0F));
        return LayerDefinition.create(mesh, 64, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SpitbloomEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.xScale = head.yScale = head.zScale = 1F;   // scales are not part of the pose; reset them
        mouth.zScale = 1F;
        for (int i = 0; i < 3; i++) {
            stem[i].zRot += Mth.sin(ageInTicks * 0.06F + i * 0.8F) * 0.05F;
            stem[i].xRot += Mth.cos(ageInTicks * 0.05F + i) * 0.03F;
        }
        for (int i = 0; i < 4; i++) {
            leaves[i].xRot += Mth.sin(ageInTicks * 0.08F + i * 1.3F) * 0.05F;
        }
        stem[2].yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;

        PlantPoses.Drive d = PlantPoses.drive(entity, ageInTicks);
        float pulse = 1F + d.wind() * (0.15F + Mth.sin(ageInTicks * 1.1F) * 0.03F) - d.hit() * 0.08F;
        head.xScale = head.zScale = pulse;
        head.yScale = 1F + d.wind() * 0.1F - d.hit() * 0.1F;
        mouth.zScale = 1F + d.hit() * 0.6F;
        for (int i = 0; i < 3; i++) {
            stem[i].xRot += -0.22F * d.wind() + 0.18F * d.hit() - 0.15F * d.stagger();
        }
        head.xRot += -0.2F * d.wind() + 0.35F * d.hit();
        for (ModelPart p : petals) {
            p.xRot += -0.35F * d.wind() + 0.2F * d.hit();   // flare open, then fold in
        }
    }
}
