package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The Spitbloom's poison seed, built in {@code tools/mobs/plants.py}. */
public class PoisonSeedModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("poison_seed"), "main");

    final ModelPart seed;

    public PoisonSeedModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        seed = root.getChild("seed");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_seed = root.addOrReplaceChild("seed", CubeListBuilder.create()
                        .texOffs(0, 9).mirror(false).addBox(-1.5F, -1F, -2F, 3F, 2F, 4F)
                        .texOffs(17, 0).mirror(false).addBox(-1F, -1.5F, -2F, 2F, 3F, 4F)
                        .texOffs(0, 0).mirror(false).addBox(-1.25F, -1.25F, -2.3F, 2.5F, 2.5F, 4.6F)
                        .texOffs(11, 28).mirror(false).addBox(-0.8F, -0.8F, 1.8F, 1.6F, 1.6F, 1F)
                        .texOffs(18, 28).mirror(false).addBox(-0.9F, -0.9F, -2.7F, 1.8F, 1.8F, 0.7F)
                        .texOffs(14, 34).mirror(false).addBox(-0.5F, -0.5F, -3.2F, 1F, 1F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_seed.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(15, 9).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 0F, 0F));
        p_seed.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(0, 16).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0.99F, -0.99F, 0F, 0F, 0F, 0.785F));
        p_seed.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(11, 16).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(1.4F, 0F, 0F, 0F, 0F, 1.571F));
        p_seed.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(22, 16).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0.99F, 0.99F, 0F, 0F, 0F, 2.356F));
        p_seed.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(0F, 1.4F, 0F, 0F, 0F, 3.142F));
        p_seed.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(11, 22).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(-0.99F, 0.99F, 0F, 0F, 0F, 3.927F));
        p_seed.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(22, 22).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(-1.4F, 0F, 0F, 0F, 0F, 4.712F));
        p_seed.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(0, 28).mirror(false).addBox(-0.2F, -0.25F, -1.9F, 0.4F, 0.5F, 3.6F),
                PartPose.offsetAndRotation(-0.99F, -0.99F, 0F, 0F, 0F, 5.498F));
        p_seed.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(19, 34).mirror(false).addBox(-0.4F, -0.3F, -0.9F, 0.8F, 0.5F, 1F),
                PartPose.offsetAndRotation(0F, -0.8F, -2.5F, 0.35F, 0F, 0F));
        p_seed.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(24, 34).mirror(false).addBox(-0.4F, -0.3F, -0.9F, 0.8F, 0.5F, 1F),
                PartPose.offsetAndRotation(0.761F, -0.247F, -2.5F, 0.35F, 0F, 1.257F));
        p_seed.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(0, 38).mirror(false).addBox(-0.4F, -0.3F, -0.9F, 0.8F, 0.5F, 1F),
                PartPose.offsetAndRotation(0.47F, 0.648F, -2.5F, 0.35F, 0F, 2.514F));
        p_seed.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(5, 38).mirror(false).addBox(-0.4F, -0.3F, -0.9F, 0.8F, 0.5F, 1F),
                PartPose.offsetAndRotation(-0.471F, 0.647F, -2.5F, 0.35F, 0F, 3.771F));
        p_seed.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(10, 38).mirror(false).addBox(-0.4F, -0.3F, -0.9F, 0.8F, 0.5F, 1F),
                PartPose.offsetAndRotation(-0.76F, -0.248F, -2.5F, 0.35F, 0F, 5.028F));
        p_seed.addOrReplaceChild("spike_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 0F, 0F, 0.785F));
        p_seed.addOrReplaceChild("spike_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 1.57F, 0F, 0.785F));
        p_seed.addOrReplaceChild("spike_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 0F, 1.57F, 0.785F));
        p_seed.addOrReplaceChild("spike_3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, 0.8F, 0.8F, 0.785F));
        PartDefinition p_d13 = p_seed.addOrReplaceChild("d13", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.3F, -1.2F, 0F, 0F, 0F));
        PartDefinition p_d14 = p_d13.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(15, 38).mirror(false).addBox(-0.275F, -0.765F, -0.275F, 0.55F, 0.85F, 0.55F)
                        .texOffs(20, 38).mirror(false).addBox(-0.182F, -1.275F, -0.182F, 0.363F, 0.595F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(25, 38).mirror(false).addBox(-0.094F, -0.578F, -0.094F, 0.187F, 0.578F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.224F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d16 = p_seed.addOrReplaceChild("d16", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.126F, -0.65F, -1.2F, 0F, 0F, 1.047F));
        PartDefinition p_d17 = p_d16.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(0, 41).mirror(false).addBox(-0.275F, -0.765F, -0.275F, 0.55F, 0.85F, 0.55F)
                        .texOffs(5, 41).mirror(false).addBox(-0.182F, -1.275F, -0.182F, 0.363F, 0.595F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d17.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(10, 41).mirror(false).addBox(-0.094F, -0.578F, -0.094F, 0.187F, 0.578F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.224F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d19 = p_seed.addOrReplaceChild("d19", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.126F, 0.65F, -1.2F, 0F, 0F, 2.094F));
        PartDefinition p_d20 = p_d19.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(15, 41).mirror(false).addBox(-0.275F, -0.765F, -0.275F, 0.55F, 0.85F, 0.55F)
                        .texOffs(20, 41).mirror(false).addBox(-0.182F, -1.275F, -0.182F, 0.363F, 0.595F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d20.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(25, 41).mirror(false).addBox(-0.094F, -0.578F, -0.094F, 0.187F, 0.578F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.224F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d22 = p_seed.addOrReplaceChild("d22", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 1.3F, -1.2F, 0F, 0F, 3.142F));
        PartDefinition p_d23 = p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(0, 44).mirror(false).addBox(-0.275F, -0.765F, -0.275F, 0.55F, 0.85F, 0.55F)
                        .texOffs(5, 44).mirror(false).addBox(-0.182F, -1.275F, -0.182F, 0.363F, 0.595F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(10, 44).mirror(false).addBox(-0.094F, -0.578F, -0.094F, 0.187F, 0.578F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.224F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d25 = p_seed.addOrReplaceChild("d25", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.126F, 0.65F, -1.2F, 0F, 0F, 4.189F));
        PartDefinition p_d26 = p_d25.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(15, 44).mirror(false).addBox(-0.275F, -0.765F, -0.275F, 0.55F, 0.85F, 0.55F)
                        .texOffs(20, 44).mirror(false).addBox(-0.182F, -1.275F, -0.182F, 0.363F, 0.595F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(25, 44).mirror(false).addBox(-0.094F, -0.578F, -0.094F, 0.187F, 0.578F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.224F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d28 = p_seed.addOrReplaceChild("d28", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.126F, -0.65F, -1.2F, 0F, 0F, 5.236F));
        PartDefinition p_d29 = p_d28.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(0, 47).mirror(false).addBox(-0.275F, -0.765F, -0.275F, 0.55F, 0.85F, 0.55F)
                        .texOffs(5, 47).mirror(false).addBox(-0.182F, -1.275F, -0.182F, 0.363F, 0.595F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d29.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(10, 47).mirror(false).addBox(-0.094F, -0.578F, -0.094F, 0.187F, 0.578F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.224F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d31 = p_seed.addOrReplaceChild("d31", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.623F, -1.141F, 0.2F, 0F, 0F, 0.5F));
        PartDefinition p_d32 = p_d31.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(15, 47).mirror(false).addBox(-0.275F, -0.675F, -0.275F, 0.55F, 0.75F, 0.55F)
                        .texOffs(20, 47).mirror(false).addBox(-0.182F, -1.125F, -0.182F, 0.363F, 0.525F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d32.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(25, 47).mirror(false).addBox(-0.094F, -0.51F, -0.094F, 0.187F, 0.51F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d34 = p_seed.addOrReplaceChild("d34", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.3F, -0.031F, 0.2F, 0F, 0F, 1.547F));
        PartDefinition p_d35 = p_d34.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(0, 50).mirror(false).addBox(-0.275F, -0.675F, -0.275F, 0.55F, 0.75F, 0.55F)
                        .texOffs(5, 50).mirror(false).addBox(-0.182F, -1.125F, -0.182F, 0.363F, 0.525F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d35.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(10, 50).mirror(false).addBox(-0.094F, -0.51F, -0.094F, 0.187F, 0.51F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d37 = p_seed.addOrReplaceChild("d37", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.676F, 1.11F, 0.2F, 0F, 0F, 2.594F));
        PartDefinition p_d38 = p_d37.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(15, 50).mirror(false).addBox(-0.275F, -0.675F, -0.275F, 0.55F, 0.75F, 0.55F)
                        .texOffs(20, 50).mirror(false).addBox(-0.182F, -1.125F, -0.182F, 0.363F, 0.525F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(25, 50).mirror(false).addBox(-0.094F, -0.51F, -0.094F, 0.187F, 0.51F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d40 = p_seed.addOrReplaceChild("d40", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.623F, 1.141F, 0.2F, 0F, 0F, 3.642F));
        PartDefinition p_d41 = p_d40.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(0, 53).mirror(false).addBox(-0.275F, -0.675F, -0.275F, 0.55F, 0.75F, 0.55F)
                        .texOffs(5, 53).mirror(false).addBox(-0.182F, -1.125F, -0.182F, 0.363F, 0.525F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(10, 53).mirror(false).addBox(-0.094F, -0.51F, -0.094F, 0.187F, 0.51F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d43 = p_seed.addOrReplaceChild("d43", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.3F, 0.031F, 0.2F, 0F, 0F, 4.689F));
        PartDefinition p_d44 = p_d43.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(15, 53).mirror(false).addBox(-0.275F, -0.675F, -0.275F, 0.55F, 0.75F, 0.55F)
                        .texOffs(20, 53).mirror(false).addBox(-0.182F, -1.125F, -0.182F, 0.363F, 0.525F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d44.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(25, 53).mirror(false).addBox(-0.094F, -0.51F, -0.094F, 0.187F, 0.51F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d46 = p_seed.addOrReplaceChild("d46", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.676F, -1.11F, 0.2F, 0F, 0F, 5.736F));
        PartDefinition p_d47 = p_d46.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(0, 56).mirror(false).addBox(-0.275F, -0.675F, -0.275F, 0.55F, 0.75F, 0.55F)
                        .texOffs(5, 56).mirror(false).addBox(-0.182F, -1.125F, -0.182F, 0.363F, 0.525F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(10, 56).mirror(false).addBox(-0.094F, -0.51F, -0.094F, 0.187F, 0.51F, 0.187F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d49 = p_seed.addOrReplaceChild("d49", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.094F, -0.702F, 1.6F, 0F, 0F, 1F));
        PartDefinition p_d50 = p_d49.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(15, 56).mirror(false).addBox(-0.275F, -0.585F, -0.275F, 0.55F, 0.65F, 0.55F)
                        .texOffs(20, 56).mirror(false).addBox(-0.182F, -0.975F, -0.182F, 0.363F, 0.455F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d50.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(25, 56).mirror(false).addBox(-0.094F, -0.442F, -0.094F, 0.187F, 0.442F, 0.187F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d52 = p_seed.addOrReplaceChild("d52", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.155F, 0.596F, 1.6F, 0F, 0F, 2.047F));
        PartDefinition p_d53 = p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(0, 59).mirror(false).addBox(-0.275F, -0.585F, -0.275F, 0.55F, 0.65F, 0.55F)
                        .texOffs(5, 59).mirror(false).addBox(-0.182F, -0.975F, -0.182F, 0.363F, 0.455F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d53.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(10, 59).mirror(false).addBox(-0.094F, -0.442F, -0.094F, 0.187F, 0.442F, 0.187F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d55 = p_seed.addOrReplaceChild("d55", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.061F, 1.299F, 1.6F, 0F, 0F, 3.094F));
        PartDefinition p_d56 = p_d55.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(15, 59).mirror(false).addBox(-0.275F, -0.585F, -0.275F, 0.55F, 0.65F, 0.55F)
                        .texOffs(20, 59).mirror(false).addBox(-0.182F, -0.975F, -0.182F, 0.363F, 0.455F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d56.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(25, 59).mirror(false).addBox(-0.094F, -0.442F, -0.094F, 0.187F, 0.442F, 0.187F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d58 = p_seed.addOrReplaceChild("d58", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.094F, 0.702F, 1.6F, 0F, 0F, 4.142F));
        PartDefinition p_d59 = p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(0, 62).mirror(false).addBox(-0.275F, -0.585F, -0.275F, 0.55F, 0.65F, 0.55F)
                        .texOffs(5, 62).mirror(false).addBox(-0.182F, -0.975F, -0.182F, 0.363F, 0.455F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(10, 62).mirror(false).addBox(-0.094F, -0.442F, -0.094F, 0.187F, 0.442F, 0.187F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d61 = p_seed.addOrReplaceChild("d61", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.155F, -0.596F, 1.6F, 0F, 0F, 5.189F));
        PartDefinition p_d62 = p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(15, 62).mirror(false).addBox(-0.275F, -0.585F, -0.275F, 0.55F, 0.65F, 0.55F)
                        .texOffs(20, 62).mirror(false).addBox(-0.182F, -0.975F, -0.182F, 0.363F, 0.455F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d62.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(25, 62).mirror(false).addBox(-0.094F, -0.442F, -0.094F, 0.187F, 0.442F, 0.187F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d64 = p_seed.addOrReplaceChild("d64", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.061F, -1.299F, 1.6F, 0F, 0F, 6.236F));
        PartDefinition p_d65 = p_d64.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(0, 65).mirror(false).addBox(-0.275F, -0.585F, -0.275F, 0.55F, 0.65F, 0.55F)
                        .texOffs(5, 65).mirror(false).addBox(-0.182F, -0.975F, -0.182F, 0.363F, 0.455F, 0.363F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.35F, 0F, 0F));
        p_d65.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(10, 65).mirror(false).addBox(-0.094F, -0.442F, -0.094F, 0.187F, 0.442F, 0.187F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        p_seed.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(25, 28).mirror(false).addBox(-0.15F, -0.15F, 0F, 0.3F, 0.3F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.25F, 0.25F, 0F));
        p_seed.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(0, 34).mirror(false).addBox(-0.15F, -0.15F, 0F, 0.3F, 0.3F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, 0F, -0.25F, 0F));
        p_seed.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(7, 34).mirror(false).addBox(-0.15F, -0.15F, 0F, 0.3F, 0.3F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, 0.25F, 0.25F, 0F));
        return LayerDefinition.create(mesh, 32, 128);
        // GENERATED-END
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        seed.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
