package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.RiftVineEntity;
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
 * Rift-vine (DESIGN-DOCUMENT §22f, §9), built in {@code tools/mobs/plants.py}: three corrupted vines from a bulb
 * on rift-cracked ground, their magenta veins glowing ({@code rift_vine_glow.png}). The vines writhe all the
 * time, each segment a little behind the one below it; before the lash the tall vine coils back on itself, then
 * it straightens and whips its hooked bud forward.
 */
public class RiftVineModel extends HierarchicalModel<RiftVineEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("rift_vine"), "main");

    final ModelPart root, bulb, bud;
    final ModelPart[] main = new ModelPart[5];
    final ModelPart[][] side = new ModelPart[2][4];

    public RiftVineModel(ModelPart root) {
        this.root = root;
        bulb = root.getChild("base").getChild("bulb");
        ModelPart seg = bulb;
        for (int k = 0; k < main.length; k++) {
            seg = seg.getChild("vine_main_" + k);
            main[k] = seg;
        }
        bud = seg.getChild("bud");
        for (int v = 0; v < 2; v++) {
            seg = bulb;
            for (int k = 0; k < 4; k++) {
                seg = seg.getChild("vine_" + (v + 1) + "_" + k);
                side[v][k] = seg;
            }
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-6F, -1F, -6F, 12F, 1F, 12F)
                        .texOffs(0, 61).mirror(false).addBox(-5F, -1.05F, -0.3F, 10F, 0.1F, 0.6F)
                        .texOffs(17, 27).mirror(false).addBox(-0.3F, -1.05F, -5F, 0.6F, 0.1F, 6F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_bulb = p_base.addOrReplaceChild("bulb", CubeListBuilder.create()
                        .texOffs(0, 14).mirror(false).addBox(-3.6F, -4F, -3.6F, 7.2F, 4F, 7.2F)
                        .texOffs(33, 14).mirror(false).addBox(-2.6F, -5.4F, -2.6F, 5.2F, 1.6F, 5.2F)
                        .texOffs(54, 44).mirror(false).addBox(-3.65F, -3F, -1F, 0.1F, 2F, 2F)
                        .texOffs(0, 51).mirror(false).addBox(3.55F, -2.5F, 0F, 0.1F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0F, 0F, 0F));
        PartDefinition p_vine_main_0 = p_bulb.addOrReplaceChild("vine_main_0", CubeListBuilder.create()
                        .texOffs(32, 27).mirror(false).addBox(-1.3F, -3.8F, -1.3F, 2.6F, 3.8F, 2.6F)
                        .texOffs(7, 51).mirror(false).addBox(-1.35F, -3.2F, -0.3F, 0.1F, 2.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -5F, -0.5F, -0.08F, 0F, 0.05F));
        PartDefinition p_vine_main_1 = p_vine_main_0.addOrReplaceChild("vine_main_1", CubeListBuilder.create()
                        .texOffs(45, 27).mirror(false).addBox(-1.175F, -3.8F, -1.175F, 2.35F, 3.8F, 2.35F)
                        .texOffs(12, 51).mirror(false).addBox(-1.225F, -3.2F, -0.3F, 0.1F, 2.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        p_vine_main_1.addOrReplaceChild("vine_main_thorn_1", CubeListBuilder.create()
                        .texOffs(10, 56).mirror(false).addBox(-0.3F, -1.4F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(1.175F, -1.9F, 0F, 0F, 0F, 1.1F));
        PartDefinition p_vine_main_2 = p_vine_main_1.addOrReplaceChild("vine_main_2", CubeListBuilder.create()
                        .texOffs(0, 36).mirror(false).addBox(-1.05F, -3.8F, -1.05F, 2.1F, 3.8F, 2.1F)
                        .texOffs(17, 51).mirror(false).addBox(-1.1F, -3.2F, -0.3F, 0.1F, 2.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        PartDefinition p_vine_main_3 = p_vine_main_2.addOrReplaceChild("vine_main_3", CubeListBuilder.create()
                        .texOffs(13, 36).mirror(false).addBox(-0.925F, -3.8F, -0.925F, 1.85F, 3.8F, 1.85F)
                        .texOffs(22, 51).mirror(false).addBox(-0.975F, -3.2F, -0.3F, 0.1F, 2.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        p_vine_main_3.addOrReplaceChild("vine_main_thorn_3", CubeListBuilder.create()
                        .texOffs(15, 56).mirror(false).addBox(-0.3F, -1.4F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0.925F, -1.9F, 0F, 0F, 0F, 1.1F));
        PartDefinition p_vine_main_4 = p_vine_main_3.addOrReplaceChild("vine_main_4", CubeListBuilder.create()
                        .texOffs(22, 36).mirror(false).addBox(-0.8F, -3.8F, -0.8F, 1.6F, 3.8F, 1.6F)
                        .texOffs(27, 51).mirror(false).addBox(-0.85F, -3.2F, -0.3F, 0.1F, 2.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        PartDefinition p_bud = p_vine_main_4.addOrReplaceChild("bud", CubeListBuilder.create()
                        .texOffs(0, 27).mirror(false).addBox(-1.8F, -4F, -1.8F, 3.6F, 4F, 3.6F)
                        .texOffs(20, 56).mirror(false).addBox(-1F, -3F, -1.9F, 2F, 2F, 0.1F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, 0F, 0F, 0F));
        PartDefinition p_hook = p_bud.addOrReplaceChild("hook", CubeListBuilder.create()
                        .texOffs(45, 44).mirror(false).addBox(-0.6F, -3F, -0.6F, 1.2F, 3F, 1.2F),
                PartPose.offsetAndRotation(0F, -4F, 0F, -0.9F, 0F, 0F));
        p_hook.addOrReplaceChild("hook_tip", CubeListBuilder.create()
                        .texOffs(27, 56).mirror(false).addBox(-0.4F, -2F, -0.4F, 0.8F, 2F, 0.8F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.9F, 0F, 0F));
        PartDefinition p_vine_1_0 = p_bulb.addOrReplaceChild("vine_1_0", CubeListBuilder.create()
                        .texOffs(31, 36).mirror(false).addBox(-1F, -3.4F, -1F, 2F, 3.4F, 2F)
                        .texOffs(32, 51).mirror(false).addBox(-1.05F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(-2.2F, -5F, 1.5F, 0.15F, 0F, 0.35F));
        PartDefinition p_vine_1_1 = p_vine_1_0.addOrReplaceChild("vine_1_1", CubeListBuilder.create()
                        .texOffs(40, 36).mirror(false).addBox(-0.85F, -3.4F, -0.85F, 1.7F, 3.4F, 1.7F)
                        .texOffs(37, 51).mirror(false).addBox(-0.9F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_1_1.addOrReplaceChild("vine_1_thorn_1", CubeListBuilder.create()
                        .texOffs(32, 56).mirror(false).addBox(-0.3F, -1.4F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0.85F, -1.7F, 0F, 0F, 0F, 1.1F));
        PartDefinition p_vine_1_2 = p_vine_1_1.addOrReplaceChild("vine_1_2", CubeListBuilder.create()
                        .texOffs(49, 36).mirror(false).addBox(-0.7F, -3.4F, -0.7F, 1.4F, 3.4F, 1.4F)
                        .texOffs(42, 51).mirror(false).addBox(-0.75F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_vine_1_3 = p_vine_1_2.addOrReplaceChild("vine_1_3", CubeListBuilder.create()
                        .texOffs(0, 44).mirror(false).addBox(-0.55F, -3.4F, -0.55F, 1.1F, 3.4F, 1.1F)
                        .texOffs(47, 51).mirror(false).addBox(-0.6F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_1_3.addOrReplaceChild("vine_1_thorn_3", CubeListBuilder.create()
                        .texOffs(37, 56).mirror(false).addBox(-0.3F, -1.4F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0.55F, -1.7F, 0F, 0F, 0F, 1.1F));
        p_vine_1_3.addOrReplaceChild("vine_1_tip", CubeListBuilder.create()
                        .texOffs(42, 56).mirror(false).addBox(-0.4F, -2F, -0.4F, 0.8F, 2F, 0.8F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_vine_2_0 = p_bulb.addOrReplaceChild("vine_2_0", CubeListBuilder.create()
                        .texOffs(9, 44).mirror(false).addBox(-1F, -3.4F, -1F, 2F, 3.4F, 2F)
                        .texOffs(52, 51).mirror(false).addBox(-1.05F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(2.4F, -5F, 1.2F, 0.2F, 0F, -0.4F));
        PartDefinition p_vine_2_1 = p_vine_2_0.addOrReplaceChild("vine_2_1", CubeListBuilder.create()
                        .texOffs(18, 44).mirror(false).addBox(-0.85F, -3.4F, -0.85F, 1.7F, 3.4F, 1.7F)
                        .texOffs(57, 51).mirror(false).addBox(-0.9F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_2_1.addOrReplaceChild("vine_2_thorn_1", CubeListBuilder.create()
                        .texOffs(47, 56).mirror(false).addBox(-0.3F, -1.4F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0.85F, -1.7F, 0F, 0F, 0F, 1.1F));
        PartDefinition p_vine_2_2 = p_vine_2_1.addOrReplaceChild("vine_2_2", CubeListBuilder.create()
                        .texOffs(27, 44).mirror(false).addBox(-0.7F, -3.4F, -0.7F, 1.4F, 3.4F, 1.4F)
                        .texOffs(0, 56).mirror(false).addBox(-0.75F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_vine_2_3 = p_vine_2_2.addOrReplaceChild("vine_2_3", CubeListBuilder.create()
                        .texOffs(36, 44).mirror(false).addBox(-0.55F, -3.4F, -0.55F, 1.1F, 3.4F, 1.1F)
                        .texOffs(5, 56).mirror(false).addBox(-0.6F, -2.8F, -0.3F, 0.1F, 2.2F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        p_vine_2_3.addOrReplaceChild("vine_2_thorn_3", CubeListBuilder.create()
                        .texOffs(52, 56).mirror(false).addBox(-0.3F, -1.4F, -0.3F, 0.6F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0.55F, -1.7F, 0F, 0F, 0F, 1.1F));
        p_vine_2_3.addOrReplaceChild("vine_2_tip", CubeListBuilder.create()
                        .texOffs(57, 56).mirror(false).addBox(-0.4F, -2F, -0.4F, 0.8F, 2F, 0.8F),
                PartPose.offsetAndRotation(0F, -3.2F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RiftVineEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        bulb.xScale = bulb.zScale = 1F + Mth.sin(ageInTicks * 0.12F) * 0.04F;   // the bulb throbs
        for (int k = 0; k < main.length; k++) {
            main[k].zRot += Mth.sin(ageInTicks * 0.09F - k * 0.7F) * 0.10F;
            main[k].xRot += Mth.cos(ageInTicks * 0.07F - k * 0.6F) * 0.07F;
        }
        for (int v = 0; v < 2; v++) {
            for (int k = 0; k < 4; k++) {
                side[v][k].zRot += Mth.sin(ageInTicks * 0.11F - k * 0.8F + v * 2F) * 0.14F;
                side[v][k].xRot += Mth.cos(ageInTicks * 0.08F - k * 0.7F + v) * 0.1F;
            }
        }
        main[0].yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        bud.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;

        PlantPoses.Drive d = PlantPoses.drive(entity, ageInTicks);
        for (int k = 0; k < main.length; k++) {
            main[k].xRot += -0.42F * d.wind() + 0.30F * d.hit() - 0.2F * d.stagger();
        }
        bud.xRot += -0.5F * d.wind() + 0.6F * d.hit();
        for (int v = 0; v < 2; v++) {
            side[v][0].zRot += (v == 0 ? 0.25F : -0.25F) * d.wind();   // the small vines shy aside
        }
    }
}
