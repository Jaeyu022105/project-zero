package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** The mossy boulder a Rootwalker or Old Mossback tears up and throws, from {@code tools/mobs/treant.py}. */
public class RootBoulderModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("root_boulder"), "main");

    final ModelPart boulder;

    public RootBoulderModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.boulder = root.getChild("boulder");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/treant.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_boulder = root.addOrReplaceChild("boulder", CubeListBuilder.create()
                        .texOffs(70, 0).mirror(false).addBox(-4.8F, -3.84F, -3.84F, 9.6F, 7.68F, 7.68F)
                        .texOffs(0, 0).mirror(false).addBox(-3.84F, -4.8F, -3.84F, 7.68F, 9.6F, 7.68F)
                        .texOffs(33, 0).mirror(false).addBox(-3.84F, -3.84F, -4.8F, 7.68F, 7.68F, 9.6F),
                PartPose.offsetAndRotation(0F, 19F, 0F, 0F, 0F, 0F));
        p_boulder.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(54, 37).mirror(false).addBox(-0.965F, -0.872F, -0.621F, 1.93F, 1.744F, 0.887F),
                PartPose.offsetAndRotation(-3.357F, 0.364F, -4.6F, -0.131F, 0F, -0.262F));
        p_boulder.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(7, 26).mirror(false).addBox(-1.003F, -1.493F, -0.22F, 2.005F, 2.986F, 0.733F),
                PartPose.offsetAndRotation(-1.561F, -2.409F, 4.6F, 0.012F, 0F, 0.023F));
        p_boulder.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(16, 26).mirror(false).addBox(-0.768F, -0.95F, -0.874F, 1.097F, 1.9F, 1.749F),
                PartPose.offsetAndRotation(-4.6F, -2.256F, 2.101F, 0.196F, 0F, 0.098F));
        p_boulder.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(107, 0).mirror(false).addBox(-0.196F, -1.239F, -1.017F, 0.652F, 2.478F, 2.034F),
                PartPose.offsetAndRotation(4.6F, 0.044F, 1.201F, 0.068F, 0F, 0.034F));
        p_boulder.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(66, 19).mirror(false).addBox(-0.924F, -0.817F, -1.132F, 1.849F, 1.167F, 2.263F),
                PartPose.offsetAndRotation(3.092F, -4.6F, 2.506F, 0.102F, 0.203F, 0F));
        p_boulder.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(77, 19).mirror(false).addBox(-0.805F, -1.004F, -0.776F, 1.61F, 2.009F, 1.109F),
                PartPose.offsetAndRotation(-0.602F, 0.728F, -4.6F, 0.003F, 0F, 0.005F));
        p_boulder.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(61, 37).mirror(false).addBox(-1.102F, -0.913F, -0.227F, 2.203F, 1.826F, 0.756F),
                PartPose.offsetAndRotation(-2.929F, -0.275F, 4.6F, 0.095F, 0F, 0.19F));
        p_boulder.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(116, 0).mirror(false).addBox(-0.714F, -1.163F, -1.498F, 1.021F, 2.326F, 2.996F),
                PartPose.offsetAndRotation(-4.6F, -3.191F, 1.215F, -0.227F, 0F, -0.114F));
        p_boulder.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(0, 19).mirror(false).addBox(-0.23F, -1.245F, -1.439F, 0.766F, 2.489F, 2.879F),
                PartPose.offsetAndRotation(4.6F, -1.32F, 1.727F, -0.092F, 0F, -0.046F));
        p_boulder.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(86, 19).mirror(false).addBox(-1.191F, -0.773F, -1.433F, 2.382F, 1.104F, 2.866F),
                PartPose.offsetAndRotation(-1.556F, -4.6F, 0.605F, 0.067F, 0.133F, 0F));
        p_boulder.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(70, 37).mirror(false).addBox(-1.403F, -0.886F, -0.542F, 2.807F, 1.771F, 0.775F),
                PartPose.offsetAndRotation(-0.999F, -3.072F, -4.6F, -0.152F, 0F, -0.304F));
        p_boulder.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(79, 37).mirror(false).addBox(-1.475F, -1F, -0.183F, 2.95F, 2F, 0.611F),
                PartPose.offsetAndRotation(3.258F, 2.026F, 4.6F, -0.068F, 0F, -0.135F));
        p_boulder.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(9, 19).mirror(false).addBox(-0.543F, -1.46F, -1.087F, 0.776F, 2.921F, 2.175F),
                PartPose.offsetAndRotation(-4.6F, -2.676F, -0.391F, -0.197F, 0F, -0.099F));
        p_boulder.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(18, 19).mirror(false).addBox(-0.283F, -1.473F, -1.067F, 0.944F, 2.947F, 2.134F),
                PartPose.offsetAndRotation(4.6F, -0.992F, -0.316F, -0.087F, 0F, -0.044F));
        p_boulder.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(25, 26).mirror(false).addBox(-1.363F, -0.605F, -1.498F, 2.726F, 0.864F, 2.996F),
                PartPose.offsetAndRotation(2.912F, -4.6F, -2.844F, -0.094F, -0.187F, 0F));
        p_boulder.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(38, 26).mirror(false).addBox(-0.844F, -1.316F, -0.675F, 1.687F, 2.632F, 0.964F),
                PartPose.offsetAndRotation(0.578F, -1.314F, -4.6F, 0.015F, 0F, 0.03F));
        p_boulder.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(99, 19).mirror(false).addBox(-0.825F, -1.384F, -0.319F, 1.65F, 2.769F, 1.064F),
                PartPose.offsetAndRotation(3.41F, -0.164F, 4.6F, -0.029F, 0F, -0.058F));
        p_boulder.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(108, 19).mirror(false).addBox(-0.512F, -1.087F, -0.969F, 0.731F, 2.175F, 1.939F),
                PartPose.offsetAndRotation(-4.6F, -0.531F, 1.031F, -0.036F, 0F, -0.018F));
        p_boulder.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(45, 26).mirror(false).addBox(-0.226F, -0.931F, -0.951F, 0.753F, 1.863F, 1.902F),
                PartPose.offsetAndRotation(4.6F, -1.976F, -2.041F, -0.165F, 0F, -0.082F));
        p_boulder.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(52, 26).mirror(false).addBox(-1.409F, -0.794F, -0.899F, 2.818F, 1.135F, 1.798F),
                PartPose.offsetAndRotation(-2.679F, -4.6F, 0.513F, -0.059F, -0.119F, 0F));
        p_boulder.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(63, 26).mirror(false).addBox(-1.474F, -1.257F, -0.628F, 2.948F, 2.514F, 0.897F),
                PartPose.offsetAndRotation(-2.021F, 2.751F, -4.6F, -0.13F, 0F, -0.261F));
        p_boulder.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(72, 26).mirror(false).addBox(-1.43F, -1.447F, -0.233F, 2.86F, 2.894F, 0.778F),
                PartPose.offsetAndRotation(2.802F, -1.361F, 4.6F, -0.009F, 0F, -0.018F));
        p_boulder.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(115, 19).mirror(false).addBox(-0.562F, -0.951F, -1.094F, 0.803F, 1.901F, 2.188F),
                PartPose.offsetAndRotation(-4.6F, 2.639F, -0.025F, -0.069F, 0F, -0.035F));
        p_boulder.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(0, 26).mirror(false).addBox(-0.188F, -1.24F, -0.996F, 0.627F, 2.479F, 1.992F),
                PartPose.offsetAndRotation(4.6F, 3.448F, -2.604F, 0.255F, 0F, 0.128F));
        p_boulder.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(81, 26).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(0F, -4.8F, 2.6F, 0.1F, 0F, 0.1F));
        p_boulder.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(88, 37).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 1.536F, 0.6F)
                        .texOffs(95, 37).mirror(false).addBox(-0.406F, 1.296F, -0.192F, 0.812F, 1.104F, 0.384F),
                PartPose.offsetAndRotation(0F, -4.2F, 4.8F, 0.1F, 0F, 0F));
        p_boulder.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(94, 26).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(1.675F, -4.8F, 1.989F, 0.1F, 0.7F, 0.1F));
        p_boulder.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(107, 26).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 2.176F, 0.6F)
                        .texOffs(100, 37).mirror(false).addBox(-0.406F, 1.836F, -0.192F, 0.812F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(3.092F, -4.2F, 3.671F, 0.1F, 0.7F, 0F));
        p_boulder.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(114, 26).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(2.562F, -4.8F, 0.442F, 0.1F, 1.4F, 0.1F));
        p_boulder.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(0, 32).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 2.816F, 0.6F)
                        .texOffs(7, 32).mirror(false).addBox(-0.406F, 2.376F, -0.192F, 0.812F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(4.73F, -4.2F, 0.816F, 0.1F, 1.4F, 0F));
        p_boulder.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(12, 32).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(2.244F, -4.8F, -1.313F, 0.1F, 2.1F, 0.1F));
        p_boulder.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(105, 37).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 1.536F, 0.6F)
                        .texOffs(112, 37).mirror(false).addBox(-0.406F, 1.296F, -0.192F, 0.812F, 1.104F, 0.384F),
                PartPose.offsetAndRotation(4.143F, -4.2F, -2.423F, 0.1F, 2.1F, 0F));
        p_boulder.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(25, 32).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(0.871F, -4.8F, -2.45F, 0.1F, 2.8F, 0.1F));
        p_boulder.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(38, 32).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 2.176F, 0.6F)
                        .texOffs(117, 37).mirror(false).addBox(-0.406F, 1.836F, -0.192F, 0.812F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(1.608F, -4.2F, -4.523F, 0.1F, 2.8F, 0F));
        p_boulder.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(45, 32).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(-0.912F, -4.8F, -2.435F, 0.1F, 3.5F, 0.1F));
        p_boulder.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(58, 32).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 2.816F, 0.6F)
                        .texOffs(65, 32).mirror(false).addBox(-0.406F, 2.376F, -0.192F, 0.812F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(-1.684F, -4.2F, -4.495F, 0.1F, 3.5F, 0F));
        p_boulder.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(70, 32).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(-2.266F, -4.8F, -1.275F, 0.1F, 4.2F, 0.1F));
        p_boulder.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(122, 37).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 1.536F, 0.6F)
                        .texOffs(0, 42).mirror(false).addBox(-0.406F, 1.296F, -0.192F, 0.812F, 1.104F, 0.384F),
                PartPose.offsetAndRotation(-4.184F, -4.2F, -2.353F, 0.1F, 4.2F, 0F));
        p_boulder.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(83, 32).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(-2.554F, -4.8F, 0.485F, 0.1F, 4.9F, 0.1F));
        p_boulder.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(96, 32).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 2.176F, 0.6F)
                        .texOffs(5, 42).mirror(false).addBox(-0.406F, 1.836F, -0.192F, 0.812F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(-4.716F, -4.2F, 0.895F, 0.1F, 4.9F, 0F));
        p_boulder.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(103, 32).mirror(false).addBox(-1.4F, -0.7F, -1.2F, 2.8F, 1F, 2.8F),
                PartPose.offsetAndRotation(-1.641F, -4.8F, 2.016F, 0.1F, 5.6F, 0.1F));
        p_boulder.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(116, 32).mirror(false).addBox(-0.7F, 0F, -0.3F, 1.4F, 2.816F, 0.6F)
                        .texOffs(123, 32).mirror(false).addBox(-0.406F, 2.376F, -0.192F, 0.812F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(-3.03F, -4.2F, 3.723F, 0.1F, 5.6F, 0F));
        PartDefinition p_root_0 = p_boulder.addOrReplaceChild("root_0", CubeListBuilder.create()
                        .texOffs(27, 19).mirror(false).addBox(-0.7F, -0.7F, 0F, 1.4F, 1.4F, 4F),
                PartPose.offsetAndRotation(-2F, 2F, 4.4F, 0.6F, 0.3F, 0F));
        p_root_0.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-0.35F, -0.35F, 0F, 0.7F, 0.7F, 2.6F),
                PartPose.offsetAndRotation(0.3F, 0F, 2F, 0.3F, 0.8F, 0F));
        PartDefinition p_root_0_tip = p_root_0.addOrReplaceChild("root_0_tip", CubeListBuilder.create()
                        .texOffs(9, 37).mirror(false).addBox(-0.45F, -0.45F, 0F, 0.9F, 0.9F, 2.4F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.5F, 0F, 0F));
        p_root_0_tip.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(10, 42).mirror(false).addBox(-0.25F, -0.25F, 0F, 0.5F, 0.5F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 2.2F, 0.3F, 0.5F, 0F));
        p_root_0_tip.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(17, 42).mirror(false).addBox(-0.25F, -0.25F, 0F, 0.5F, 0.5F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 2.2F, 0.3F, -0.5F, 0F));
        PartDefinition p_root_1 = p_boulder.addOrReplaceChild("root_1", CubeListBuilder.create()
                        .texOffs(40, 19).mirror(false).addBox(-0.7F, -0.7F, 0F, 1.4F, 1.4F, 4F),
                PartPose.offsetAndRotation(2.4F, 2F, 4F, 0.6F, -0.4F, 0F));
        p_root_1.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(18, 37).mirror(false).addBox(-0.35F, -0.35F, 0F, 0.7F, 0.7F, 2.6F),
                PartPose.offsetAndRotation(0.3F, 0F, 2F, 0.3F, 0.8F, 0F));
        PartDefinition p_root_1_tip = p_root_1.addOrReplaceChild("root_1_tip", CubeListBuilder.create()
                        .texOffs(27, 37).mirror(false).addBox(-0.45F, -0.45F, 0F, 0.9F, 0.9F, 2.4F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.5F, 0F, 0F));
        p_root_1_tip.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(24, 42).mirror(false).addBox(-0.25F, -0.25F, 0F, 0.5F, 0.5F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 2.2F, 0.3F, 0.5F, 0F));
        p_root_1_tip.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(31, 42).mirror(false).addBox(-0.25F, -0.25F, 0F, 0.5F, 0.5F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 2.2F, 0.3F, -0.5F, 0F));
        PartDefinition p_root_2 = p_boulder.addOrReplaceChild("root_2", CubeListBuilder.create()
                        .texOffs(53, 19).mirror(false).addBox(-0.7F, -0.7F, 0F, 1.4F, 1.4F, 4F),
                PartPose.offsetAndRotation(0F, 2F, -4.4F, 0.6F, 3F, 0F));
        p_root_2.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(36, 37).mirror(false).addBox(-0.35F, -0.35F, 0F, 0.7F, 0.7F, 2.6F),
                PartPose.offsetAndRotation(0.3F, 0F, 2F, 0.3F, 0.8F, 0F));
        PartDefinition p_root_2_tip = p_root_2.addOrReplaceChild("root_2_tip", CubeListBuilder.create()
                        .texOffs(45, 37).mirror(false).addBox(-0.45F, -0.45F, 0F, 0.9F, 0.9F, 2.4F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, 0.5F, 0F, 0F));
        p_root_2_tip.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(38, 42).mirror(false).addBox(-0.25F, -0.25F, 0F, 0.5F, 0.5F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 2.2F, 0.3F, 0.5F, 0F));
        p_root_2_tip.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(45, 42).mirror(false).addBox(-0.25F, -0.25F, 0F, 0.5F, 0.5F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 2.2F, 0.3F, -0.5F, 0F));
        return LayerDefinition.create(mesh, 128, 64);
        // GENERATED-END
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        boulder.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
