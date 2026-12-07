package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.SnapjawEntity;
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
 * Snapjaw (DESIGN-DOCUMENT §22f), built in {@code tools/mobs/plants.py}. Hidden, it is a round leafy bush with
 * its jaws shut and only its leaves stirring. Revealed, it rises on its stalk and the upper jaw hangs open,
 * breathing; it gapes wide and rears back before a bite, then snaps shut as it lunges.
 */
public class SnapjawModel extends HierarchicalModel<SnapjawEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("snapjaw"), "main");

    final ModelPart root, base, stalk, lower, upper;
    final ModelPart[] leaves = new ModelPart[4];

    public SnapjawModel(ModelPart root) {
        this.root = root;
        base = root.getChild("base");
        stalk = base.getChild("stalk");
        lower = stalk.getChild("lower_jaw");
        upper = lower.getChild("upper_jaw");
        for (int i = 0; i < leaves.length; i++) {
            leaves[i] = upper.getChild("leaf_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(87, 51).mirror(false).addBox(-4F, -2.5F, -4F, 8F, 2.5F, 8F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_base.addOrReplaceChild("root_0", CubeListBuilder.create()
                        .texOffs(50, 64).mirror(false).addBox(-0.9F, -0.6F, -8F, 1.8F, 1.4F, 5F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.25F, 0.3F, 0F));
        p_base.addOrReplaceChild("root_1", CubeListBuilder.create()
                        .texOffs(65, 64).mirror(false).addBox(-0.9F, -0.6F, -8F, 1.8F, 1.4F, 5F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.25F, 1.9F, 0F));
        p_base.addOrReplaceChild("root_2", CubeListBuilder.create()
                        .texOffs(80, 64).mirror(false).addBox(-0.9F, -0.6F, -8F, 1.8F, 1.4F, 5F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.25F, 3.4F, 0F));
        p_base.addOrReplaceChild("root_3", CubeListBuilder.create()
                        .texOffs(95, 64).mirror(false).addBox(-0.9F, -0.6F, -8F, 1.8F, 1.4F, 5F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, 0.25F, 5F, 0F));
        PartDefinition p_stalk = p_base.addOrReplaceChild("stalk", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-2.2F, -1.5F, -2.2F, 4.4F, 4.5F, 4.4F),
                PartPose.offsetAndRotation(0F, -2F, 0F, 0F, 0F, 0F));
        PartDefinition p_lower_jaw = p_stalk.addOrReplaceChild("lower_jaw", CubeListBuilder.create()
                        .texOffs(57, 0).mirror(false).addBox(-6.5F, -3F, -6.5F, 13F, 3.2F, 13F)
                        .texOffs(0, 22).mirror(false).addBox(-7F, -1.2F, -6F, 14F, 1.8F, 12F)
                        .texOffs(0, 51).mirror(false).addBox(-5.5F, -3.2F, -5.5F, 11F, 0.4F, 11F)
                        .texOffs(107, 75).mirror(false).addBox(-5F, -4.4F, -6F, 1F, 1.4F, 1F)
                        .texOffs(112, 75).mirror(false).addBox(-2.7F, -4.4F, -6F, 1F, 1.4F, 1F)
                        .texOffs(117, 75).mirror(false).addBox(-0.5F, -4.4F, -6F, 1F, 1.4F, 1F)
                        .texOffs(122, 75).mirror(false).addBox(1.7F, -4.4F, -6F, 1F, 1.4F, 1F)
                        .texOffs(0, 83).mirror(false).addBox(4F, -4.4F, -6F, 1F, 1.4F, 1F)
                        .texOffs(5, 83).mirror(false).addBox(-6F, -4.2F, -4F, 1F, 1.2F, 1F)
                        .texOffs(10, 83).mirror().addBox(5F, -4.2F, -4F, 1F, 1.2F, 1F)
                        .texOffs(15, 83).mirror(false).addBox(-6F, -4.2F, -1.5F, 1F, 1.2F, 1F)
                        .texOffs(20, 83).mirror().addBox(5F, -4.2F, -1.5F, 1F, 1.2F, 1F)
                        .texOffs(25, 83).mirror(false).addBox(-6F, -4.2F, 1F, 1F, 1.2F, 1F)
                        .texOffs(30, 83).mirror().addBox(5F, -4.2F, 1F, 1F, 1.2F, 1F)
                        .texOffs(35, 83).mirror(false).addBox(-6F, -4.2F, 3.5F, 1F, 1.2F, 1F)
                        .texOffs(40, 83).mirror().addBox(5F, -4.2F, 3.5F, 1F, 1.2F, 1F)
                        .texOffs(53, 22).mirror(false).addBox(-7.4F, -2.6F, -5F, 0.8F, 2.4F, 10F)
                        .texOffs(76, 22).mirror().addBox(6.6F, -2.6F, -5F, 0.8F, 2.4F, 10F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_upper_jaw = p_lower_jaw.addOrReplaceChild("upper_jaw", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-6.8F, -6.5F, -12.8F, 13.6F, 6.5F, 13.6F)
                        .texOffs(0, 37).mirror(false).addBox(-5.5F, -8F, -11.5F, 11F, 1.6F, 11F)
                        .texOffs(21, 64).mirror(false).addBox(-3.5F, -9.2F, -9F, 7F, 1.4F, 7F)
                        .texOffs(45, 37).mirror(false).addBox(-5.8F, -0.4F, -12.2F, 11.6F, 0.4F, 12F)
                        .texOffs(45, 83).mirror(false).addBox(-5F, -0.2F, -12.4F, 1F, 1.4F, 1F)
                        .texOffs(50, 83).mirror(false).addBox(-2.7F, -0.2F, -12.4F, 1F, 1.4F, 1F)
                        .texOffs(55, 83).mirror(false).addBox(-0.5F, -0.2F, -12.4F, 1F, 1.4F, 1F)
                        .texOffs(60, 83).mirror(false).addBox(1.7F, -0.2F, -12.4F, 1F, 1.4F, 1F)
                        .texOffs(65, 83).mirror(false).addBox(4F, -0.2F, -12.4F, 1F, 1.4F, 1F)
                        .texOffs(70, 83).mirror(false).addBox(-6.3F, -0.2F, -10F, 1F, 1.2F, 1F)
                        .texOffs(75, 83).mirror().addBox(5.3F, -0.2F, -10F, 1F, 1.2F, 1F)
                        .texOffs(80, 83).mirror(false).addBox(-6.3F, -0.2F, -7.5F, 1F, 1.2F, 1F)
                        .texOffs(85, 83).mirror().addBox(5.3F, -0.2F, -7.5F, 1F, 1.2F, 1F)
                        .texOffs(90, 83).mirror(false).addBox(-6.3F, -0.2F, -5F, 1F, 1.2F, 1F)
                        .texOffs(95, 83).mirror().addBox(5.3F, -0.2F, -5F, 1F, 1.2F, 1F)
                        .texOffs(100, 83).mirror(false).addBox(-6.3F, -0.2F, -2.5F, 1F, 1.2F, 1F)
                        .texOffs(105, 83).mirror().addBox(5.3F, -0.2F, -2.5F, 1F, 1.2F, 1F)
                        .texOffs(45, 51).mirror(false).addBox(-7.6F, -4.6F, -10.5F, 1.2F, 4F, 8F)
                        .texOffs(66, 51).mirror().addBox(6.4F, -4.6F, -10F, 1.2F, 4F, 8F)
                        .texOffs(84, 75).mirror(false).addBox(-5F, -5F, -13.6F, 10F, 4F, 1F),
                PartPose.offsetAndRotation(0F, -3F, 6F, 0F, 0F, 0F));
        p_upper_jaw.addOrReplaceChild("leaf_0", CubeListBuilder.create()
                        .texOffs(0, 75).mirror(false).addBox(-2F, -0.6F, -3F, 4F, 0.6F, 6F),
                PartPose.offsetAndRotation(-5F, -6F, -9F, -0.3F, 0F, 0.6F));
        p_upper_jaw.addOrReplaceChild("leaf_1", CubeListBuilder.create()
                        .texOffs(21, 75).mirror(false).addBox(-2F, -0.6F, -3F, 4F, 0.6F, 6F),
                PartPose.offsetAndRotation(4.5F, -6F, -4F, 0.2F, 0F, -0.7F));
        p_upper_jaw.addOrReplaceChild("leaf_2", CubeListBuilder.create()
                        .texOffs(42, 75).mirror(false).addBox(-2F, -0.6F, -3F, 4F, 0.6F, 6F),
                PartPose.offsetAndRotation(0F, -6F, -2F, 0.6F, 0F, 0.1F));
        p_upper_jaw.addOrReplaceChild("leaf_3", CubeListBuilder.create()
                        .texOffs(63, 75).mirror(false).addBox(-2F, -0.6F, -3F, 4F, 0.6F, 6F),
                PartPose.offsetAndRotation(-3F, -6F, -3F, 0.3F, 0F, 0.5F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SnapjawEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        for (int i = 0; i < leaves.length; i++) {
            leaves[i].zRot += Mth.sin(ageInTicks * 0.07F + i * 1.7F) * 0.06F;   // wind in the leaves
        }
        if (!entity.isRevealed()) return;   // just a bush

        float breath = Mth.sin(ageInTicks * 0.15F);
        stalk.y -= 2.5F;
        upper.xRot -= 0.3F + breath * 0.08F;
        stalk.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        float amt = Math.min(1F, limbSwingAmount);
        stalk.zRot += Mth.sin(limbSwing * 0.9F) * 0.15F * amt;      // it waddles on its roots
        base.y -= Math.abs(Mth.sin(limbSwing * 0.9F)) * 1.2F * amt;

        PlantPoses.Drive d = PlantPoses.drive(entity, ageInTicks);
        // anticipation: gape wide, rear back. strike: snap shut, lunge forward
        upper.xRot += -0.9F * d.wind() + (0.3F + breath * 0.08F) * d.hit();
        stalk.xRot += -0.35F * d.wind() + 0.45F * d.hit();
        stalk.z += 2.5F * d.wind() - 3.0F * d.hit();
        lower.xRot += 0.1F * d.wind();
        upper.xRot -= 0.5F * d.stagger();
        stalk.xRot -= 0.4F * d.stagger();
    }
}
