package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.slime.SlimeKind;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;

/**
 * Core slimes (DESIGN-DOCUMENT §22f), one build per kind from {@code tools/mobs/slimes.py} (edit there and
 * re-run; it rewrites each GENERATED block and the textures). Each build is one block wide and has three
 * parts that {@link CoreSlimeRenderer} draws separately: the see-through {@code jelly}, the solid
 * {@code deco} caught in or growing on it (crystals, salt crust, sulfur vent, lily pad and reeds, icicles),
 * and the full-bright {@code core}, drawn at the entity's moving core offset.
 */
public class CoreSlimeModel extends Model {
    public static final ModelLayerLocation MANA = new ModelLayerLocation(ProjectZero.id("mana_slime"), "main");
    public static final ModelLayerLocation BRINE = new ModelLayerLocation(ProjectZero.id("brine_slime"), "main");
    public static final ModelLayerLocation SULFUR = new ModelLayerLocation(ProjectZero.id("sulfur_slime"), "main");
    public static final ModelLayerLocation BOG = new ModelLayerLocation(ProjectZero.id("bog_slime"), "main");
    public static final ModelLayerLocation RIME = new ModelLayerLocation(ProjectZero.id("rime_slime"), "main");

    final ModelPart jelly, deco, core;
    final ModelPart[] bubbles;

    public CoreSlimeModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        jelly = root.getChild("jelly");
        deco = root.getChild("deco");
        core = root.getChild("core");
        java.util.List<ModelPart> b = new java.util.ArrayList<>();
        for (int i = 0; i < 4; i++) {
            try {
                b.add(deco.getChild("bubble_" + i));
            } catch (java.util.NoSuchElementException e) {
                break;
            }
        }
        bubbles = b.toArray(new ModelPart[0]);
    }

    public static ModelLayerLocation layerFor(SlimeKind kind) {
        return switch (kind) {
            case MANA -> MANA;
            case BRINE -> BRINE;
            case SULFUR -> SULFUR;
            case BOG -> BOG;
            case RIME -> RIME;
        };
    }

    public static LayerDefinition createManaLayer() {
        // GENERATED-START mana_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-8.6F, -1.6F, -4.3F, 17.2F, 1.6F, 8.6F)
                        .texOffs(180, 24).mirror(false).addBox(-7.396F, -1.6F, -6.88F, 14.792F, 1.6F, 2.58F)
                        .texOffs(217, 24).mirror(false).addBox(-7.396F, -1.6F, 4.3F, 14.792F, 1.6F, 2.58F)
                        .texOffs(99, 37).mirror(false).addBox(-4.816F, -1.6F, -8.6F, 9.632F, 1.6F, 1.72F)
                        .texOffs(124, 37).mirror(false).addBox(-4.816F, -1.6F, 6.88F, 9.632F, 1.6F, 1.72F)
                        .texOffs(0, 0).mirror(false).addBox(-8.4F, -4F, -4.2F, 16.8F, 2.4F, 8.4F)
                        .texOffs(121, 13).mirror(false).addBox(-7.224F, -4F, -6.72F, 14.448F, 2.4F, 2.52F)
                        .texOffs(158, 13).mirror(false).addBox(-7.224F, -4F, 4.2F, 14.448F, 2.4F, 2.52F)
                        .texOffs(0, 31).mirror(false).addBox(-4.704F, -4F, -8.4F, 9.408F, 2.4F, 1.68F)
                        .texOffs(25, 31).mirror(false).addBox(-4.704F, -4F, 6.72F, 9.408F, 2.4F, 1.68F)
                        .texOffs(108, 0).mirror(false).addBox(-8F, -7F, -4F, 16F, 3F, 8F)
                        .texOffs(195, 13).mirror(false).addBox(-6.88F, -7F, -6.4F, 13.76F, 3F, 2.4F)
                        .texOffs(0, 24).mirror(false).addBox(-6.88F, -7F, 4F, 13.76F, 3F, 2.4F)
                        .texOffs(50, 31).mirror(false).addBox(-4.48F, -7F, -8F, 8.96F, 3F, 1.6F)
                        .texOffs(73, 31).mirror(false).addBox(-4.48F, -7F, 6.4F, 8.96F, 3F, 1.6F)
                        .texOffs(157, 0).mirror(false).addBox(-7.3F, -9.6F, -3.65F, 14.6F, 2.6F, 7.3F)
                        .texOffs(35, 24).mirror(false).addBox(-6.278F, -9.6F, -5.84F, 12.556F, 2.6F, 2.19F)
                        .texOffs(68, 24).mirror(false).addBox(-6.278F, -9.6F, 3.65F, 12.556F, 2.6F, 2.19F)
                        .texOffs(96, 31).mirror(false).addBox(-4.088F, -9.6F, -7.3F, 8.176F, 2.6F, 1.46F)
                        .texOffs(119, 31).mirror(false).addBox(-4.088F, -9.6F, 5.84F, 8.176F, 2.6F, 1.46F)
                        .texOffs(204, 0).mirror(false).addBox(-6.4F, -11.8F, -3.2F, 12.8F, 2.2F, 6.4F)
                        .texOffs(142, 31).mirror(false).addBox(-5.504F, -11.8F, -5.12F, 11.008F, 2.2F, 1.92F)
                        .texOffs(171, 31).mirror(false).addBox(-5.504F, -11.8F, 3.2F, 11.008F, 2.2F, 1.92F)
                        .texOffs(200, 31).mirror(false).addBox(-3.584F, -11.8F, -6.4F, 7.168F, 2.2F, 1.28F)
                        .texOffs(221, 31).mirror(false).addBox(-3.584F, -11.8F, 5.12F, 7.168F, 2.2F, 1.28F)
                        .texOffs(39, 13).mirror(false).addBox(-5.2F, -13.6F, -2.6F, 10.4F, 1.8F, 5.2F)
                        .texOffs(149, 37).mirror(false).addBox(-4.472F, -13.6F, -4.16F, 8.944F, 1.8F, 1.56F)
                        .texOffs(172, 37).mirror(false).addBox(-4.472F, -13.6F, 2.6F, 8.944F, 1.8F, 1.56F)
                        .texOffs(195, 37).mirror(false).addBox(-2.912F, -13.6F, -5.2F, 5.824F, 1.8F, 1.04F)
                        .texOffs(212, 37).mirror(false).addBox(-2.912F, -13.6F, 4.16F, 5.824F, 1.8F, 1.04F)
                        .texOffs(101, 24).mirror(false).addBox(-3.9F, -15F, -1.95F, 7.8F, 1.4F, 3.9F)
                        .texOffs(229, 37).mirror(false).addBox(-3.354F, -15F, -3.12F, 6.708F, 1.4F, 1.17F)
                        .texOffs(0, 43).mirror(false).addBox(-3.354F, -15F, 1.95F, 6.708F, 1.4F, 1.17F)
                        .texOffs(198, 43).mirror(false).addBox(-2.184F, -15F, -3.9F, 4.368F, 1.4F, 0.78F)
                        .texOffs(211, 43).mirror(false).addBox(-2.184F, -15F, 3.12F, 4.368F, 1.4F, 0.78F)
                        .texOffs(19, 43).mirror(false).addBox(-2.4F, -16F, -1.2F, 4.8F, 1F, 2.4F)
                        .texOffs(157, 48).mirror(false).addBox(-2.064F, -16F, -1.92F, 4.128F, 1F, 0.72F)
                        .texOffs(170, 48).mirror(false).addBox(-2.064F, -16F, 1.2F, 4.128F, 1F, 0.72F)
                        .texOffs(183, 48).mirror(false).addBox(-1.344F, -16F, -2.4F, 2.688F, 1F, 0.48F)
                        .texOffs(192, 48).mirror(false).addBox(-1.344F, -16F, 1.92F, 2.688F, 1F, 0.48F)
                        .texOffs(87, 13).mirror(false).addBox(8.6F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(224, 43).mirror(false).addBox(-2.6F, -0.9F, 8.6F, 5.2F, 0.9F, 1.4F)
                        .texOffs(104, 13).mirror(false).addBox(-10F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(0, 48).mirror(false).addBox(-2.6F, -0.9F, -10F, 5.2F, 0.9F, 1.4F)
                        .texOffs(36, 43).mirror(false).addBox(10F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(201, 48).mirror(false).addBox(-1.4F, -0.9F, 10F, 2.8F, 0.9F, 0.9F)
                        .texOffs(45, 43).mirror(false).addBox(-10.9F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(210, 48).mirror(false).addBox(-1.4F, -0.9F, -10.9F, 2.8F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_d0 = p_deco.addOrReplaceChild("d0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1F, -14.8F, 0.6F, 0F, -2.111F, 0F));
        PartDefinition p_d1 = p_d0.addOrReplaceChild("d1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.117F, 0F, 0F));
        p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(74, 13).mirror(false).addBox(-1.05F, -4.464F, -1.05F, 2.1F, 4.752F, 2.1F)
                        .texOffs(242, 31).mirror(false).addBox(-0.756F, -6.192F, -0.756F, 1.512F, 2.16F, 1.512F)
                        .texOffs(17, 48).mirror(false).addBox(-0.378F, -7.2F, -0.378F, 0.756F, 1.44F, 0.756F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d1.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(126, 24).mirror(false).addBox(-0.778F, -3.364F, -0.778F, 1.556F, 3.581F, 1.556F)
                        .texOffs(54, 43).mirror(false).addBox(-0.56F, -4.666F, -0.56F, 1.12F, 1.628F, 1.12F)
                        .texOffs(22, 48).mirror(false).addBox(-0.28F, -5.425F, -0.28F, 0.56F, 1.085F, 0.56F),
                PartPose.offsetAndRotation(-0.251F, 0F, 1.127F, -0.537F, -0.066F, -0.12F));
        p_d1.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(135, 24).mirror(false).addBox(-0.695F, -2.971F, -0.695F, 1.391F, 3.163F, 1.391F)
                        .texOffs(63, 43).mirror(false).addBox(-0.501F, -4.121F, -0.501F, 1.002F, 1.438F, 1.002F)
                        .texOffs(219, 48).mirror(false).addBox(-0.25F, -4.792F, -0.25F, 0.501F, 0.958F, 0.501F),
                PartPose.offsetAndRotation(1.034F, 0F, 0.514F, -0.245F, 0.333F, 0.493F));
        p_d1.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(144, 24).mirror(false).addBox(-0.602F, -3.298F, -0.602F, 1.204F, 3.511F, 1.204F)
                        .texOffs(27, 48).mirror(false).addBox(-0.434F, -4.575F, -0.434F, 0.867F, 1.596F, 0.867F)
                        .texOffs(32, 48).mirror(false).addBox(-0.217F, -5.32F, -0.217F, 0.434F, 1.064F, 0.434F),
                PartPose.offsetAndRotation(0.591F, 0F, -0.992F, 0.472F, 0.781F, 0.282F));
        p_d1.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(153, 24).mirror(false).addBox(-0.691F, -3.351F, -0.691F, 1.382F, 3.567F, 1.382F)
                        .texOffs(37, 48).mirror(false).addBox(-0.498F, -4.648F, -0.498F, 0.995F, 1.621F, 0.995F)
                        .texOffs(42, 48).mirror(false).addBox(-0.249F, -5.404F, -0.249F, 0.498F, 1.081F, 0.498F),
                PartPose.offsetAndRotation(-0.391F, 0F, -1.087F, 0.518F, 1.046F, -0.186F));
        p_d1.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-0.694F, -2.42F, -0.694F, 1.389F, 2.577F, 1.389F)
                        .texOffs(47, 48).mirror(false).addBox(-0.5F, -3.357F, -0.5F, 1F, 1.171F, 1F)
                        .texOffs(224, 48).mirror(false).addBox(-0.25F, -3.904F, -0.25F, 0.5F, 0.781F, 0.5F),
                PartPose.offsetAndRotation(-1.029F, 0F, 0.525F, -0.25F, 1.555F, -0.49F));
        PartDefinition p_d8 = p_deco.addOrReplaceChild("d8", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.8F, -12.4F, 1.8F, 0F, 1.93F, 0F));
        PartDefinition p_d9 = p_d8.addOrReplaceChild("d9", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.513F, 0F, 0F));
        p_d9.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(162, 24).mirror(false).addBox(-0.95F, -3.472F, -0.95F, 1.9F, 3.696F, 1.9F)
                        .texOffs(72, 43).mirror(false).addBox(-0.684F, -4.816F, -0.684F, 1.368F, 1.68F, 1.368F)
                        .texOffs(52, 48).mirror(false).addBox(-0.342F, -5.6F, -0.342F, 0.684F, 1.12F, 0.684F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d9.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(9, 37).mirror(false).addBox(-0.536F, -2.747F, -0.536F, 1.072F, 2.925F, 1.072F)
                        .texOffs(57, 48).mirror(false).addBox(-0.386F, -3.811F, -0.386F, 0.772F, 1.329F, 0.772F)
                        .texOffs(229, 48).mirror(false).addBox(-0.193F, -4.431F, -0.193F, 0.386F, 0.886F, 0.386F),
                PartPose.offsetAndRotation(0.282F, 0F, 1.006F, -0.53F, 0.082F, 0.149F));
        p_d9.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(18, 37).mirror(false).addBox(-0.697F, -2.655F, -0.697F, 1.395F, 2.827F, 1.395F)
                        .texOffs(81, 43).mirror(false).addBox(-0.502F, -3.683F, -0.502F, 1.004F, 1.285F, 1.004F)
                        .texOffs(234, 48).mirror(false).addBox(-0.251F, -4.283F, -0.251F, 0.502F, 0.857F, 0.502F),
                PartPose.offsetAndRotation(1.013F, 0F, 0.258F, -0.136F, 0.397F, 0.533F));
        p_d9.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(27, 37).mirror(false).addBox(-0.666F, -2.224F, -0.666F, 1.333F, 2.367F, 1.333F)
                        .texOffs(62, 48).mirror(false).addBox(-0.48F, -3.085F, -0.48F, 0.96F, 1.076F, 0.96F)
                        .texOffs(239, 48).mirror(false).addBox(-0.24F, -3.587F, -0.24F, 0.48F, 0.717F, 0.48F),
                PartPose.offsetAndRotation(-0.106F, 0F, -1.04F, 0.547F, 0.973F, -0.056F));
        p_d9.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(36, 37).mirror(false).addBox(-0.56F, -2.447F, -0.56F, 1.12F, 2.605F, 1.12F)
                        .texOffs(67, 48).mirror(false).addBox(-0.403F, -3.395F, -0.403F, 0.807F, 1.184F, 0.807F)
                        .texOffs(244, 48).mirror(false).addBox(-0.202F, -3.947F, -0.202F, 0.403F, 0.789F, 0.403F),
                PartPose.offsetAndRotation(-1.043F, 0F, 0.067F, -0.035F, 1.433F, -0.549F));
        PartDefinition p_d15 = p_deco.addOrReplaceChild("d15", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.2F, -10.6F, 3.6F, 0F, -2.176F, 0F));
        PartDefinition p_d16 = p_d15.addOrReplaceChild("d16", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.632F, 0F, 0F));
        p_d16.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(171, 24).mirror(false).addBox(-0.8F, -2.852F, -0.8F, 1.6F, 3.036F, 1.6F)
                        .texOffs(90, 43).mirror(false).addBox(-0.576F, -3.956F, -0.576F, 1.152F, 1.38F, 1.152F)
                        .texOffs(249, 48).mirror(false).addBox(-0.288F, -4.6F, -0.288F, 0.576F, 0.92F, 0.576F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d16.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(45, 37).mirror(false).addBox(-0.514F, -2.037F, -0.514F, 1.028F, 2.168F, 1.028F)
                        .texOffs(0, 52).mirror(false).addBox(-0.37F, -2.825F, -0.37F, 0.74F, 0.986F, 0.74F)
                        .texOffs(5, 52).mirror(false).addBox(-0.185F, -3.285F, -0.185F, 0.37F, 0.657F, 0.37F),
                PartPose.offsetAndRotation(-0.138F, 0F, 0.869F, -0.543F, -0.047F, -0.086F));
        p_d16.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(99, 43).mirror(false).addBox(-0.453F, -2.088F, -0.453F, 0.906F, 2.223F, 0.906F)
                        .texOffs(72, 48).mirror(false).addBox(-0.326F, -2.897F, -0.326F, 0.652F, 1.01F, 0.652F)
                        .texOffs(10, 52).mirror(false).addBox(-0.163F, -3.368F, -0.163F, 0.326F, 0.674F, 0.326F),
                PartPose.offsetAndRotation(0.733F, 0F, -0.487F, 0.304F, 0.647F, 0.458F));
        p_d16.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(104, 43).mirror(false).addBox(-0.492F, -2.222F, -0.492F, 0.984F, 2.366F, 0.984F)
                        .texOffs(77, 48).mirror(false).addBox(-0.354F, -3.082F, -0.354F, 0.708F, 1.075F, 0.708F)
                        .texOffs(15, 52).mirror(false).addBox(-0.177F, -3.584F, -0.177F, 0.354F, 0.717F, 0.354F),
                PartPose.offsetAndRotation(-0.603F, 0F, -0.641F, 0.401F, 1.169F, -0.377F));
        PartDefinition p_d21 = p_deco.addOrReplaceChild("d21", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.6F, -10.6F, -5.4F, 0F, 0.449F, 0F));
        PartDefinition p_d22 = p_d21.addOrReplaceChild("d22", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.599F, 0F, 0F));
        p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(54, 37).mirror(false).addBox(-0.75F, -2.728F, -0.75F, 1.5F, 2.904F, 1.5F)
                        .texOffs(109, 43).mirror(false).addBox(-0.54F, -3.784F, -0.54F, 1.08F, 1.32F, 1.08F)
                        .texOffs(20, 52).mirror(false).addBox(-0.27F, -4.4F, -0.27F, 0.54F, 0.88F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d22.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(82, 48).mirror(false).addBox(-0.487F, -1.698F, -0.487F, 0.974F, 1.808F, 0.974F)
                        .texOffs(25, 52).mirror(false).addBox(-0.35F, -2.356F, -0.35F, 0.701F, 0.822F, 0.701F)
                        .texOffs(30, 52).mirror(false).addBox(-0.175F, -2.739F, -0.175F, 0.35F, 0.548F, 0.35F),
                PartPose.offsetAndRotation(-0.13F, 0F, 0.815F, -0.543F, -0.048F, -0.087F));
        p_d22.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(87, 48).mirror(false).addBox(-0.488F, -1.676F, -0.488F, 0.976F, 1.785F, 0.976F)
                        .texOffs(35, 52).mirror(false).addBox(-0.351F, -2.325F, -0.351F, 0.702F, 0.811F, 0.702F)
                        .texOffs(40, 52).mirror(false).addBox(-0.176F, -2.704F, -0.176F, 0.351F, 0.541F, 0.351F),
                PartPose.offsetAndRotation(0.784F, 0F, -0.257F, 0.171F, 0.566F, 0.523F));
        p_d22.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(63, 37).mirror(false).addBox(-0.556F, -2.113F, -0.556F, 1.112F, 2.25F, 1.112F)
                        .texOffs(92, 48).mirror(false).addBox(-0.4F, -2.931F, -0.4F, 0.801F, 1.023F, 0.801F)
                        .texOffs(45, 52).mirror(false).addBox(-0.2F, -3.408F, -0.2F, 0.4F, 0.682F, 0.4F),
                PartPose.offsetAndRotation(-0.794F, 0F, -0.222F, 0.148F, 1.332F, -0.53F));
        PartDefinition p_d27 = p_deco.addOrReplaceChild("d27", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.4F, -8.4F, -3.4F, 0F, -1.082F, 0F));
        PartDefinition p_d28 = p_d27.addOrReplaceChild("d28", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.725F, 0F, 0F));
        p_d28.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(72, 37).mirror(false).addBox(-0.7F, -2.356F, -0.7F, 1.4F, 2.508F, 1.4F)
                        .texOffs(118, 43).mirror(false).addBox(-0.504F, -3.268F, -0.504F, 1.008F, 1.14F, 1.008F)
                        .texOffs(50, 52).mirror(false).addBox(-0.252F, -3.8F, -0.252F, 0.504F, 0.76F, 0.504F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d28.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(127, 43).mirror(false).addBox(-0.524F, -1.828F, -0.524F, 1.048F, 1.946F, 1.048F)
                        .texOffs(55, 52).mirror(false).addBox(-0.377F, -2.536F, -0.377F, 0.755F, 0.885F, 0.755F)
                        .texOffs(60, 52).mirror(false).addBox(-0.189F, -2.949F, -0.189F, 0.377F, 0.59F, 0.377F),
                PartPose.offsetAndRotation(0.057F, 0F, 0.768F, -0.549F, 0.022F, 0.041F));
        p_d28.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(136, 43).mirror(false).addBox(-0.546F, -1.827F, -0.546F, 1.093F, 1.945F, 1.093F)
                        .texOffs(65, 52).mirror(false).addBox(-0.393F, -2.535F, -0.393F, 0.787F, 0.884F, 0.787F)
                        .texOffs(70, 52).mirror(false).addBox(-0.197F, -2.947F, -0.197F, 0.393F, 0.589F, 0.393F),
                PartPose.offsetAndRotation(-0.202F, 0F, -0.743F, 0.531F, 1.022F, -0.144F));
        PartDefinition p_d32 = p_deco.addOrReplaceChild("d32", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.2F, -8.4F, 6.6F, 0F, 2.962F, 0F));
        PartDefinition p_d33 = p_d32.addOrReplaceChild("d33", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.671F, 0F, 0F));
        p_d33.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(81, 37).mirror(false).addBox(-0.75F, -2.604F, -0.75F, 1.5F, 2.772F, 1.5F)
                        .texOffs(145, 43).mirror(false).addBox(-0.54F, -3.612F, -0.54F, 1.08F, 1.26F, 1.08F)
                        .texOffs(75, 52).mirror(false).addBox(-0.27F, -4.2F, -0.27F, 0.54F, 0.84F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d33.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(90, 37).mirror(false).addBox(-0.503F, -2.04F, -0.503F, 1.007F, 2.171F, 1.007F)
                        .texOffs(80, 52).mirror(false).addBox(-0.362F, -2.829F, -0.362F, 0.725F, 0.987F, 0.725F)
                        .texOffs(85, 52).mirror(false).addBox(-0.181F, -3.29F, -0.181F, 0.362F, 0.658F, 0.362F),
                PartPose.offsetAndRotation(0.144F, 0F, 0.812F, -0.542F, 0.053F, 0.096F));
        p_d33.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(154, 43).mirror(false).addBox(-0.537F, -1.581F, -0.537F, 1.074F, 1.683F, 1.074F)
                        .texOffs(90, 52).mirror(false).addBox(-0.386F, -2.193F, -0.386F, 0.773F, 0.765F, 0.773F)
                        .texOffs(95, 52).mirror(false).addBox(-0.193F, -2.55F, -0.193F, 0.386F, 0.51F, 0.386F),
                PartPose.offsetAndRotation(0.766F, 0F, -0.306F, 0.204F, 0.585F, 0.511F));
        p_d33.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(163, 43).mirror(false).addBox(-0.482F, -2.005F, -0.482F, 0.965F, 2.134F, 0.965F)
                        .texOffs(100, 52).mirror(false).addBox(-0.347F, -2.781F, -0.347F, 0.695F, 0.97F, 0.695F)
                        .texOffs(105, 52).mirror(false).addBox(-0.174F, -3.234F, -0.174F, 0.347F, 0.647F, 0.347F),
                PartPose.offsetAndRotation(-0.707F, 0F, -0.425F, 0.283F, 1.251F, -0.471F));
        p_deco.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(97, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(110, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(115, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(0F, -5.918F, 4.448F, 1.273F, 0F, -0.103F));
        p_deco.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(102, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(120, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(125, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(3.124F, -6.112F, -3.411F, -0.946F, 2.4F, 0.036F));
        p_deco.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(107, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(130, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(135, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(-4.996F, -7.551F, 0.439F, -1.218F, 4.8F, -0.59F));
        p_deco.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(112, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(140, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(145, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(2.611F, -7.668F, 2.002F, 0.58F, 7.2F, -1.374F));
        p_deco.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(117, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(150, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(155, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(-1.071F, -8.753F, -6.049F, 0.462F, 9.6F, 0.347F));
        p_deco.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(122, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(160, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(165, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(-1.88F, -2.105F, 2.957F, 0.085F, 12F, -1.321F));
        p_deco.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(127, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(170, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(175, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(3.485F, -3.694F, -0.938F, -1.41F, 14.4F, -0.108F));
        p_deco.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(132, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(180, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(185, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(-3.914F, -7.897F, -2.031F, 0.057F, 16.8F, 0.421F));
        p_deco.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(137, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(190, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(195, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(1.579F, -6.637F, 4.32F, -0.128F, 19.2F, -0.666F));
        p_deco.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(142, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(200, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(205, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(2.361F, -8.97F, -5.725F, 1.021F, 21.6F, 0.623F));
        p_deco.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(147, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(210, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(215, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(-3.63F, -3.608F, 1.7F, -0.633F, 24F, -1.289F));
        p_deco.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(152, 48).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(220, 52).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(225, 52).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(5.203F, -4.803F, 1.63F, 1.04F, 26.4F, -0.34F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(0, 13).mirror(false).addBox(-1.3F, -3.2F, -1.3F, 2.6F, 6.4F, 2.6F)
                        .texOffs(13, 13).mirror(false).addBox(-0.7F, -4F, -0.7F, 1.4F, 8F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(22, 13).mirror(false).addBox(-1.7F, -2.2F, -1.7F, 3.4F, 4.4F, 3.4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.785F, 0F));
        p_core.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(168, 43).mirror(false).addBox(-0.4F, -1.5F, -0.3F, 0.8F, 3F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.4F, 1.9F, 0.5F, 0F, 0F));
        p_core.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(173, 43).mirror(false).addBox(-0.4F, -1.5F, -0.3F, 0.8F, 3F, 0.8F),
                PartPose.offsetAndRotation(1.645F, -0.4F, 0.95F, -0.5F, 1.047F, 0F));
        p_core.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(178, 43).mirror(false).addBox(-0.4F, -1.5F, -0.3F, 0.8F, 3F, 0.8F),
                PartPose.offsetAndRotation(1.645F, 0.4F, -0.95F, 0.5F, 2.094F, 0F));
        p_core.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(183, 43).mirror(false).addBox(-0.4F, -1.5F, -0.3F, 0.8F, 3F, 0.8F),
                PartPose.offsetAndRotation(0F, -0.4F, -1.9F, -0.5F, 3.142F, 0F));
        p_core.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(188, 43).mirror(false).addBox(-0.4F, -1.5F, -0.3F, 0.8F, 3F, 0.8F),
                PartPose.offsetAndRotation(-1.645F, 0.4F, -0.95F, 0.5F, 4.189F, 0F));
        p_core.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(193, 43).mirror(false).addBox(-0.4F, -1.5F, -0.3F, 0.8F, 3F, 0.8F),
                PartPose.offsetAndRotation(-1.645F, -0.4F, 0.95F, -0.5F, 5.236F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END mana_slime
    }

    public static LayerDefinition createBrineLayer() {
        // GENERATED-START brine_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-8.6F, -1.6F, -4.3F, 17.2F, 1.6F, 8.6F)
                        .texOffs(156, 22).mirror(false).addBox(-7.396F, -1.6F, -6.88F, 14.792F, 1.6F, 2.58F)
                        .texOffs(193, 22).mirror(false).addBox(-7.396F, -1.6F, 4.3F, 14.792F, 1.6F, 2.58F)
                        .texOffs(188, 35).mirror(false).addBox(-4.816F, -1.6F, -8.6F, 9.632F, 1.6F, 1.72F)
                        .texOffs(213, 35).mirror(false).addBox(-4.816F, -1.6F, 6.88F, 9.632F, 1.6F, 1.72F)
                        .texOffs(0, 0).mirror(false).addBox(-8.4F, -4F, -4.2F, 16.8F, 2.4F, 8.4F)
                        .texOffs(86, 13).mirror(false).addBox(-7.224F, -4F, -6.72F, 14.448F, 2.4F, 2.52F)
                        .texOffs(123, 13).mirror(false).addBox(-7.224F, -4F, 4.2F, 14.448F, 2.4F, 2.52F)
                        .texOffs(230, 22).mirror(false).addBox(-4.704F, -4F, -8.4F, 9.408F, 2.4F, 1.68F)
                        .texOffs(0, 29).mirror(false).addBox(-4.704F, -4F, 6.72F, 9.408F, 2.4F, 1.68F)
                        .texOffs(108, 0).mirror(false).addBox(-8F, -7F, -4F, 16F, 3F, 8F)
                        .texOffs(160, 13).mirror(false).addBox(-6.88F, -7F, -6.4F, 13.76F, 3F, 2.4F)
                        .texOffs(195, 13).mirror(false).addBox(-6.88F, -7F, 4F, 13.76F, 3F, 2.4F)
                        .texOffs(25, 29).mirror(false).addBox(-4.48F, -7F, -8F, 8.96F, 3F, 1.6F)
                        .texOffs(48, 29).mirror(false).addBox(-4.48F, -7F, 6.4F, 8.96F, 3F, 1.6F)
                        .texOffs(157, 0).mirror(false).addBox(-7.3F, -9.6F, -3.65F, 14.6F, 2.6F, 7.3F)
                        .texOffs(0, 22).mirror(false).addBox(-6.278F, -9.6F, -5.84F, 12.556F, 2.6F, 2.19F)
                        .texOffs(33, 22).mirror(false).addBox(-6.278F, -9.6F, 3.65F, 12.556F, 2.6F, 2.19F)
                        .texOffs(71, 29).mirror(false).addBox(-4.088F, -9.6F, -7.3F, 8.176F, 2.6F, 1.46F)
                        .texOffs(94, 29).mirror(false).addBox(-4.088F, -9.6F, 5.84F, 8.176F, 2.6F, 1.46F)
                        .texOffs(204, 0).mirror(false).addBox(-6.4F, -11.8F, -3.2F, 12.8F, 2.2F, 6.4F)
                        .texOffs(117, 29).mirror(false).addBox(-5.504F, -11.8F, -5.12F, 11.008F, 2.2F, 1.92F)
                        .texOffs(146, 29).mirror(false).addBox(-5.504F, -11.8F, 3.2F, 11.008F, 2.2F, 1.92F)
                        .texOffs(175, 29).mirror(false).addBox(-3.584F, -11.8F, -6.4F, 7.168F, 2.2F, 1.28F)
                        .texOffs(196, 29).mirror(false).addBox(-3.584F, -11.8F, 5.12F, 7.168F, 2.2F, 1.28F)
                        .texOffs(0, 13).mirror(false).addBox(-5.2F, -13.6F, -2.6F, 10.4F, 1.8F, 5.2F)
                        .texOffs(0, 41).mirror(false).addBox(-4.472F, -13.6F, -4.16F, 8.944F, 1.8F, 1.56F)
                        .texOffs(23, 41).mirror(false).addBox(-4.472F, -13.6F, 2.6F, 8.944F, 1.8F, 1.56F)
                        .texOffs(46, 41).mirror(false).addBox(-2.912F, -13.6F, -5.2F, 5.824F, 1.8F, 1.04F)
                        .texOffs(63, 41).mirror(false).addBox(-2.912F, -13.6F, 4.16F, 5.824F, 1.8F, 1.04F)
                        .texOffs(66, 22).mirror(false).addBox(-3.9F, -15F, -1.95F, 7.8F, 1.4F, 3.9F)
                        .texOffs(80, 41).mirror(false).addBox(-3.354F, -15F, -3.12F, 6.708F, 1.4F, 1.17F)
                        .texOffs(99, 41).mirror(false).addBox(-3.354F, -15F, 1.95F, 6.708F, 1.4F, 1.17F)
                        .texOffs(99, 51).mirror(false).addBox(-2.184F, -15F, -3.9F, 4.368F, 1.4F, 0.78F)
                        .texOffs(112, 51).mirror(false).addBox(-2.184F, -15F, 3.12F, 4.368F, 1.4F, 0.78F)
                        .texOffs(118, 41).mirror(false).addBox(-2.4F, -16F, -1.2F, 4.8F, 1F, 2.4F)
                        .texOffs(101, 60).mirror(false).addBox(-2.064F, -16F, -1.92F, 4.128F, 1F, 0.72F)
                        .texOffs(114, 60).mirror(false).addBox(-2.064F, -16F, 1.2F, 4.128F, 1F, 0.72F)
                        .texOffs(127, 60).mirror(false).addBox(-1.344F, -16F, -2.4F, 2.688F, 1F, 0.48F)
                        .texOffs(136, 60).mirror(false).addBox(-1.344F, -16F, 1.92F, 2.688F, 1F, 0.48F)
                        .texOffs(52, 13).mirror(false).addBox(8.6F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(125, 51).mirror(false).addBox(-2.6F, -0.9F, 8.6F, 5.2F, 0.9F, 1.4F)
                        .texOffs(69, 13).mirror(false).addBox(-10F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(142, 51).mirror(false).addBox(-2.6F, -0.9F, -10F, 5.2F, 0.9F, 1.4F)
                        .texOffs(135, 41).mirror(false).addBox(10F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(145, 60).mirror(false).addBox(-1.4F, -0.9F, 10F, 2.8F, 0.9F, 0.9F)
                        .texOffs(144, 41).mirror(false).addBox(-10.9F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(154, 60).mirror(false).addBox(-1.4F, -0.9F, -10.9F, 2.8F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(159, 51).mirror(false).addBox(-1.012F, -0.54F, -0.893F, 2.025F, 0.9F, 1.786F)
                        .texOffs(170, 51).mirror(false).addBox(-0.607F, -0.945F, -0.5F, 1.215F, 0.54F, 1.071F),
                PartPose.offsetAndRotation(-0.498F, -15.1F, 3.281F, 0.065F, -0.414F, 0.012F));
        p_deco.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(217, 29).mirror(false).addBox(-1.161F, -0.54F, -1.626F, 2.323F, 0.9F, 3.252F)
                        .texOffs(179, 51).mirror(false).addBox(-0.697F, -0.945F, -0.911F, 1.394F, 0.54F, 1.951F),
                PartPose.offsetAndRotation(1.691F, -15.1F, 2.426F, 0.109F, 0.318F, -0.042F));
        p_deco.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(188, 51).mirror(false).addBox(-1.049F, -0.54F, -0.955F, 2.098F, 0.9F, 1.911F)
                        .texOffs(199, 51).mirror(false).addBox(-0.629F, -0.945F, -0.535F, 1.259F, 0.54F, 1.146F),
                PartPose.offsetAndRotation(3.325F, -15.1F, 0.286F, -0.056F, -0.343F, -0.083F));
        p_deco.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(208, 51).mirror(false).addBox(-1.52F, -0.54F, -0.974F, 3.041F, 0.9F, 1.948F)
                        .texOffs(221, 51).mirror(false).addBox(-0.912F, -0.945F, -0.545F, 1.824F, 0.54F, 1.169F),
                PartPose.offsetAndRotation(3.214F, -15.1F, -0.96F, -0.054F, 0.152F, -0.08F));
        p_deco.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(153, 41).mirror(false).addBox(-1.56F, -0.54F, -1.104F, 3.121F, 0.9F, 2.207F)
                        .texOffs(230, 51).mirror(false).addBox(-0.936F, -0.945F, -0.618F, 1.872F, 0.54F, 1.324F),
                PartPose.offsetAndRotation(0.581F, -15.1F, -2.847F, -0.089F, -0.301F, -0.015F));
        p_deco.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(232, 29).mirror(false).addBox(-1.052F, -0.54F, -1.65F, 2.104F, 0.9F, 3.3F)
                        .texOffs(239, 51).mirror(false).addBox(-0.631F, -0.945F, -0.924F, 1.262F, 0.54F, 1.98F),
                PartPose.offsetAndRotation(-1.134F, -15.1F, -3.201F, -0.029F, 0.531F, 0.028F));
        p_deco.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(168, 41).mirror(false).addBox(-1.618F, -0.54F, -1.315F, 3.236F, 0.9F, 2.63F)
                        .texOffs(248, 51).mirror(false).addBox(-0.971F, -0.945F, -0.736F, 1.942F, 0.54F, 1.578F),
                PartPose.offsetAndRotation(-2.278F, -15.1F, -0.863F, 0.04F, 0.418F, 0.057F));
        p_deco.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(183, 41).mirror(false).addBox(-1.181F, -0.54F, -1.059F, 2.363F, 0.9F, 2.119F)
                        .texOffs(0, 56).mirror(false).addBox(-0.709F, -0.945F, -0.593F, 1.418F, 0.54F, 1.271F),
                PartPose.offsetAndRotation(-3.463F, -15.1F, 0.543F, 0.006F, -0.32F, 0.087F));
        p_deco.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(196, 41).mirror(false).addBox(-0.873F, -0.54F, -1.216F, 1.746F, 0.9F, 2.433F)
                        .texOffs(9, 56).mirror(false).addBox(-0.524F, -0.945F, -0.681F, 1.048F, 0.54F, 1.46F),
                PartPose.offsetAndRotation(-2.108F, -15.1F, 1.676F, 0.122F, 0.023F, 0.053F));
        p_deco.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(207, 41).mirror(false).addBox(-0.931F, -0.54F, -1.406F, 1.861F, 0.9F, 2.813F)
                        .texOffs(18, 56).mirror(false).addBox(-0.558F, -0.945F, -0.788F, 1.117F, 0.54F, 1.688F),
                PartPose.offsetAndRotation(1.041F, -13.7F, 4.59F, 0.045F, 0.496F, -0.026F));
        p_deco.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(218, 41).mirror(false).addBox(-0.965F, -0.54F, -1.192F, 1.931F, 0.9F, 2.385F)
                        .texOffs(27, 56).mirror(false).addBox(-0.579F, -0.945F, -0.668F, 1.158F, 0.54F, 1.431F),
                PartPose.offsetAndRotation(2.208F, -11.9F, 5.039F, 0.14F, 0.161F, -0.055F));
        p_deco.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(36, 56).mirror(false).addBox(-0.891F, -0.54F, -0.855F, 1.782F, 0.9F, 1.711F)
                        .texOffs(45, 56).mirror(false).addBox(-0.535F, -0.945F, -0.479F, 1.069F, 0.54F, 1.027F),
                PartPose.offsetAndRotation(4.65F, -13.7F, 1.879F, 0.004F, 0.318F, -0.116F));
        p_deco.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(54, 56).mirror(false).addBox(-1.098F, -0.54F, -0.96F, 2.196F, 0.9F, 1.92F)
                        .texOffs(65, 56).mirror(false).addBox(-0.659F, -0.945F, -0.537F, 1.318F, 0.54F, 1.152F),
                PartPose.offsetAndRotation(5.207F, -11.9F, -0.884F, -0.029F, -0.549F, -0.13F));
        p_deco.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(0, 35).mirror(false).addBox(-1.461F, -0.54F, -1.664F, 2.923F, 0.9F, 3.328F)
                        .texOffs(74, 56).mirror(false).addBox(-0.877F, -0.945F, -0.932F, 1.754F, 0.54F, 1.997F),
                PartPose.offsetAndRotation(3.924F, -11.9F, -3.465F, -0.164F, -0.253F, -0.098F));
        p_deco.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(15, 35).mirror(false).addBox(-1.575F, -0.54F, -1.583F, 3.15F, 0.9F, 3.165F)
                        .texOffs(83, 56).mirror(false).addBox(-0.945F, -0.945F, -0.886F, 1.89F, 0.54F, 1.899F),
                PartPose.offsetAndRotation(0.503F, -11.9F, -5.233F, -0.102F, -0.507F, -0.013F));
        p_deco.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(229, 41).mirror(false).addBox(-1.063F, -0.54F, -1.025F, 2.126F, 0.9F, 2.05F)
                        .texOffs(92, 56).mirror(false).addBox(-0.638F, -0.945F, -0.574F, 1.275F, 0.54F, 1.23F),
                PartPose.offsetAndRotation(-1.282F, -13.7F, -4.483F, -0.096F, -0.409F, 0.032F));
        p_deco.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(101, 56).mirror(false).addBox(-0.84F, -0.54F, -0.953F, 1.681F, 0.9F, 1.905F)
                        .texOffs(110, 56).mirror(false).addBox(-0.504F, -0.945F, -0.533F, 1.008F, 0.54F, 1.143F),
                PartPose.offsetAndRotation(-3.194F, -13.7F, -3.912F, -0.052F, -0.165F, 0.08F));
        p_deco.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(119, 56).mirror(false).addBox(-1.195F, -0.54F, -0.987F, 2.391F, 0.9F, 1.973F)
                        .texOffs(130, 56).mirror(false).addBox(-0.717F, -0.945F, -0.552F, 1.434F, 0.54F, 1.184F),
                PartPose.offsetAndRotation(-5.567F, -11.9F, -0.992F, 0.042F, -0.464F, 0.139F));
        p_deco.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(242, 41).mirror(false).addBox(-1.463F, -0.54F, -1.336F, 2.927F, 0.9F, 2.672F)
                        .texOffs(139, 56).mirror(false).addBox(-0.878F, -0.945F, -0.748F, 1.756F, 0.54F, 1.603F),
                PartPose.offsetAndRotation(-4.392F, -13.7F, 2.024F, 0.126F, 0.128F, 0.11F));
        p_deco.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(148, 56).mirror(false).addBox(-1.089F, -0.54F, -0.832F, 2.179F, 0.9F, 1.664F)
                        .texOffs(163, 60).mirror(false).addBox(-0.654F, -0.945F, -0.466F, 1.307F, 0.54F, 0.998F),
                PartPose.offsetAndRotation(-2.849F, -13.7F, 4.177F, 0.158F, -0.249F, 0.071F));
        p_deco.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(0, 46).mirror(false).addBox(-1.23F, -0.54F, -1.018F, 2.46F, 0.9F, 2.035F)
                        .texOffs(159, 56).mirror(false).addBox(-0.738F, -0.945F, -0.57F, 1.476F, 0.54F, 1.221F),
                PartPose.offsetAndRotation(-0.131F, -16.1F, 1.038F, 0.012F, -0.556F, 0.003F));
        p_deco.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(32, 35).mirror(false).addBox(-1.024F, -0.54F, -1.6F, 2.047F, 0.9F, 3.201F)
                        .texOffs(168, 56).mirror(false).addBox(-0.614F, -0.945F, -0.896F, 1.228F, 0.54F, 1.92F),
                PartPose.offsetAndRotation(1.301F, -16.1F, 0.183F, 0.058F, -0.002F, -0.033F));
        p_deco.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(13, 46).mirror(false).addBox(-1.029F, -0.54F, -1.018F, 2.058F, 0.9F, 2.036F)
                        .texOffs(177, 56).mirror(false).addBox(-0.617F, -0.945F, -0.57F, 1.235F, 0.54F, 1.222F),
                PartPose.offsetAndRotation(1.177F, -16.1F, -0.62F, -0.062F, -0.322F, -0.029F));
        p_deco.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(47, 35).mirror(false).addBox(-1.093F, -0.54F, -1.602F, 2.185F, 0.9F, 3.204F)
                        .texOffs(186, 56).mirror(false).addBox(-0.656F, -0.945F, -0.897F, 1.311F, 0.54F, 1.922F),
                PartPose.offsetAndRotation(-0.895F, -16.1F, -1.009F, -0.055F, -0.46F, 0.022F));
        p_deco.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(195, 56).mirror(false).addBox(-1.245F, -0.54F, -0.884F, 2.49F, 0.9F, 1.767F)
                        .texOffs(206, 56).mirror(false).addBox(-0.747F, -0.945F, -0.495F, 1.494F, 0.54F, 1.06F),
                PartPose.offsetAndRotation(-1.056F, -16.1F, 0.593F, -0.031F, 0.449F, 0.026F));
        p_deco.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(26, 46).mirror(false).addBox(-1.176F, -0.54F, -1.193F, 2.352F, 0.9F, 2.386F)
                        .texOffs(215, 56).mirror(false).addBox(-0.706F, -0.945F, -0.668F, 1.411F, 0.54F, 1.432F),
                PartPose.offsetAndRotation(0.348F, -9.7F, 7.146F, 0.176F, -0.286F, -0.009F));
        p_deco.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(224, 56).mirror(false).addBox(-1.098F, -0.54F, -0.982F, 2.195F, 0.9F, 1.964F)
                        .texOffs(235, 56).mirror(false).addBox(-0.659F, -0.945F, -0.55F, 1.317F, 0.54F, 1.179F),
                PartPose.offsetAndRotation(5.441F, -9.7F, 4.683F, 0.159F, -0.152F, -0.136F));
        p_deco.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(244, 56).mirror(false).addBox(-0.993F, -0.54F, -0.819F, 1.987F, 0.9F, 1.638F)
                        .texOffs(170, 60).mirror(false).addBox(-0.596F, -0.945F, -0.459F, 1.192F, 0.54F, 0.983F),
                PartPose.offsetAndRotation(6.318F, -9.7F, 2.603F, 0.125F, 0.493F, -0.158F));
        p_deco.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(39, 46).mirror(false).addBox(-1.038F, -0.54F, -1.12F, 2.076F, 0.9F, 2.239F)
                        .texOffs(0, 60).mirror(false).addBox(-0.623F, -0.945F, -0.627F, 1.246F, 0.54F, 1.344F),
                PartPose.offsetAndRotation(6.078F, -9.7F, -3.489F, -0.051F, 0.195F, -0.152F));
        p_deco.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(9, 60).mirror(false).addBox(-0.901F, -0.54F, -0.756F, 1.803F, 0.9F, 1.512F)
                        .texOffs(177, 60).mirror(false).addBox(-0.541F, -0.945F, -0.423F, 1.082F, 0.54F, 0.907F),
                PartPose.offsetAndRotation(2.297F, -9.7F, -6.41F, -0.112F, 0.366F, -0.057F));
        p_deco.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(52, 46).mirror(false).addBox(-1.153F, -0.54F, -1.12F, 2.307F, 0.9F, 2.241F)
                        .texOffs(18, 60).mirror(false).addBox(-0.692F, -0.945F, -0.627F, 1.384F, 0.54F, 1.345F),
                PartPose.offsetAndRotation(-2.298F, -9.7F, -6.002F, -0.103F, -0.483F, 0.057F));
        p_deco.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(65, 46).mirror(false).addBox(-1.197F, -0.54F, -1.248F, 2.393F, 0.9F, 2.495F)
                        .texOffs(27, 60).mirror(false).addBox(-0.718F, -0.945F, -0.699F, 1.436F, 0.54F, 1.497F),
                PartPose.offsetAndRotation(-5.976F, -9.7F, -4.089F, -0.104F, 0.399F, 0.149F));
        p_deco.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(36, 60).mirror(false).addBox(-1.08F, -0.54F, -0.847F, 2.16F, 0.9F, 1.694F)
                        .texOffs(47, 60).mirror(false).addBox(-0.648F, -0.945F, -0.474F, 1.296F, 0.54F, 1.016F),
                PartPose.offsetAndRotation(-7.151F, -9.7F, 0.244F, -0.005F, -0.171F, 0.179F));
        p_deco.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(78, 46).mirror(false).addBox(-1F, -0.54F, -1.107F, 2F, 0.9F, 2.214F)
                        .texOffs(56, 60).mirror(false).addBox(-0.6F, -0.945F, -0.62F, 1.2F, 0.54F, 1.329F),
                PartPose.offsetAndRotation(-3.85F, -11.9F, 4.933F, 0.075F, 0.13F, 0.096F));
        p_deco.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(91, 46).mirror(false).addBox(-1.091F, -1.583F, -0.7F, 2.181F, 1.583F, 1.5F),
                PartPose.offsetAndRotation(0F, 0F, 8.5F, 0.1F, -0.209F, 0F));
        p_deco.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(102, 46).mirror(false).addBox(-0.919F, -1.13F, -0.7F, 1.839F, 1.13F, 1.5F)
                        .texOffs(184, 60).mirror(false).addBox(-0.552F, -1.83F, -0.5F, 1.011F, 0.9F, 1F),
                PartPose.offsetAndRotation(2.395F, 0F, 8.156F, 0.1F, 0.307F, 0F));
        p_deco.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(111, 46).mirror(false).addBox(-0.722F, -1.104F, -0.7F, 1.445F, 1.104F, 1.5F),
                PartPose.offsetAndRotation(4.595F, 0F, 7.151F, 0.1F, 0.576F, 0F));
        p_deco.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(120, 46).mirror(false).addBox(-0.754F, -1.781F, -0.7F, 1.509F, 1.781F, 1.5F)
                        .texOffs(191, 60).mirror(false).addBox(-0.453F, -2.481F, -0.5F, 0.83F, 0.9F, 1F),
                PartPose.offsetAndRotation(6.424F, 0F, 5.566F, 0.1F, 0.599F, 0F));
        p_deco.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(129, 46).mirror(false).addBox(-0.774F, -1.764F, -0.7F, 1.549F, 1.764F, 1.5F),
                PartPose.offsetAndRotation(7.732F, 0F, 3.531F, 0.1F, 1.339F, 0F));
        p_deco.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(138, 46).mirror(false).addBox(-1.269F, -1.402F, -0.7F, 2.537F, 1.402F, 1.5F)
                        .texOffs(196, 60).mirror(false).addBox(-0.761F, -2.102F, -0.5F, 1.395F, 0.9F, 1F),
                PartPose.offsetAndRotation(8.413F, 0F, 1.21F, 0.1F, 1.504F, 0F));
        p_deco.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(62, 35).mirror(false).addBox(-1.286F, -2.039F, -0.7F, 2.572F, 2.039F, 1.5F),
                PartPose.offsetAndRotation(8.413F, 0F, -1.21F, 0.1F, 1.652F, 0F));
        p_deco.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(149, 46).mirror(false).addBox(-0.874F, -1.084F, -0.7F, 1.748F, 1.084F, 1.5F)
                        .texOffs(203, 60).mirror(false).addBox(-0.524F, -1.784F, -0.5F, 0.961F, 0.9F, 1F),
                PartPose.offsetAndRotation(7.732F, 0F, -3.531F, 0.1F, 2.214F, 0F));
        p_deco.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(158, 46).mirror(false).addBox(-0.885F, -1.26F, -0.7F, 1.77F, 1.26F, 1.5F),
                PartPose.offsetAndRotation(6.424F, 0F, -5.566F, 0.1F, 2.055F, 0F));
        p_deco.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(73, 35).mirror(false).addBox(-1.049F, -2.469F, -0.7F, 2.098F, 2.469F, 1.5F)
                        .texOffs(208, 60).mirror(false).addBox(-0.629F, -3.169F, -0.5F, 1.154F, 0.9F, 1F),
                PartPose.offsetAndRotation(4.595F, 0F, -7.151F, 0.1F, 2.379F, 0F));
        p_deco.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(84, 35).mirror(false).addBox(-1.029F, -2.15F, -0.7F, 2.057F, 2.15F, 1.5F),
                PartPose.offsetAndRotation(2.395F, 0F, -8.156F, 0.1F, 2.779F, 0F));
        p_deco.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(167, 46).mirror(false).addBox(-0.824F, -1.113F, -0.7F, 1.647F, 1.113F, 1.5F)
                        .texOffs(215, 60).mirror(false).addBox(-0.494F, -1.813F, -0.5F, 0.906F, 0.9F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -8.5F, 0.1F, 2.877F, 0F));
        p_deco.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(95, 35).mirror(false).addBox(-0.888F, -2.225F, -0.7F, 1.777F, 2.225F, 1.5F),
                PartPose.offsetAndRotation(-2.395F, 0F, -8.156F, 0.1F, 3.384F, 0F));
        p_deco.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(104, 35).mirror(false).addBox(-0.88F, -2.054F, -0.7F, 1.76F, 2.054F, 1.5F)
                        .texOffs(220, 60).mirror(false).addBox(-0.528F, -2.754F, -0.5F, 0.968F, 0.9F, 1F),
                PartPose.offsetAndRotation(-4.595F, 0F, -7.151F, 0.1F, 3.685F, 0F));
        p_deco.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(113, 35).mirror(false).addBox(-0.846F, -2.43F, -0.7F, 1.693F, 2.43F, 1.5F),
                PartPose.offsetAndRotation(-6.424F, 0F, -5.566F, 0.1F, 4.118F, 0F));
        p_deco.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(122, 35).mirror(false).addBox(-1.225F, -2.034F, -0.7F, 2.45F, 2.034F, 1.5F)
                        .texOffs(225, 60).mirror(false).addBox(-0.735F, -2.734F, -0.5F, 1.348F, 0.9F, 1F),
                PartPose.offsetAndRotation(-7.732F, 0F, -3.531F, 0.1F, 4.299F, 0F));
        p_deco.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(133, 35).mirror(false).addBox(-1.288F, -2.313F, -0.7F, 2.576F, 2.313F, 1.5F),
                PartPose.offsetAndRotation(-8.413F, 0F, -1.21F, 0.1F, 4.442F, 0F));
        p_deco.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(176, 46).mirror(false).addBox(-1.154F, -1.213F, -0.7F, 2.309F, 1.213F, 1.5F)
                        .texOffs(232, 60).mirror(false).addBox(-0.693F, -1.913F, -0.5F, 1.27F, 0.9F, 1F),
                PartPose.offsetAndRotation(-8.413F, 0F, 1.21F, 0.1F, 4.806F, 0F));
        p_deco.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(187, 46).mirror(false).addBox(-0.724F, -1.274F, -0.7F, 1.447F, 1.274F, 1.5F),
                PartPose.offsetAndRotation(-7.732F, 0F, 3.531F, 0.1F, 5.134F, 0F));
        p_deco.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(144, 35).mirror(false).addBox(-1.044F, -2.203F, -0.7F, 2.088F, 2.203F, 1.5F)
                        .texOffs(239, 60).mirror(false).addBox(-0.626F, -2.903F, -0.5F, 1.148F, 0.9F, 1F),
                PartPose.offsetAndRotation(-6.424F, 0F, 5.566F, 0.1F, 5.585F, 0F));
        p_deco.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(155, 35).mirror(false).addBox(-1.117F, -2.576F, -0.7F, 2.234F, 2.576F, 1.5F),
                PartPose.offsetAndRotation(-4.595F, 0F, 7.151F, 0.1F, 5.6F, 0F));
        p_deco.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(166, 35).mirror(false).addBox(-0.974F, -2.07F, -0.7F, 1.947F, 2.07F, 1.5F)
                        .texOffs(246, 60).mirror(false).addBox(-0.584F, -2.77F, -0.5F, 1.071F, 0.9F, 1F),
                PartPose.offsetAndRotation(-2.395F, 0F, 8.156F, 0.1F, 6.046F, 0F));
        p_deco.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(91, 22).mirror(false).addBox(-1.5F, -2.6F, -1.5F, 3F, 2.6F, 3F)
                        .texOffs(65, 60).mirror(false).addBox(-1F, -3.4F, -1F, 2F, 0.9F, 2F)
                        .texOffs(196, 46).mirror(false).addBox(0.5F, -1.5F, -2.2F, 1.8F, 1.5F, 1.8F),
                PartPose.offsetAndRotation(1.8F, -15.4F, 0.8F, 0.12F, 2F, 0.1F));
        p_deco.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(104, 22).mirror(false).addBox(-1.2F, -2.08F, -1.2F, 2.4F, 2.08F, 2.4F)
                        .texOffs(74, 60).mirror(false).addBox(-0.8F, -2.72F, -0.8F, 1.6F, 0.72F, 1.6F)
                        .texOffs(205, 46).mirror(false).addBox(0.4F, -1.2F, -1.76F, 1.44F, 1.2F, 1.44F),
                PartPose.offsetAndRotation(-2.4F, -14.4F, 1.6F, 0.12F, 1.6F, 0.1F));
        p_deco.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(175, 35).mirror(false).addBox(-1.05F, -1.82F, -1.05F, 2.1F, 1.82F, 2.1F)
                        .texOffs(83, 60).mirror(false).addBox(-0.7F, -2.38F, -0.7F, 1.4F, 0.63F, 1.4F)
                        .texOffs(214, 46).mirror(false).addBox(0.35F, -1.05F, -1.54F, 1.26F, 1.05F, 1.26F),
                PartPose.offsetAndRotation(3.6F, -13F, -3F, 0.12F, 1.4F, 0.1F));
        p_deco.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(117, 22).mirror(false).addBox(-1.2F, -2.08F, -1.2F, 2.4F, 2.08F, 2.4F)
                        .texOffs(92, 60).mirror(false).addBox(-0.8F, -2.72F, -0.8F, 1.6F, 0.72F, 1.6F)
                        .texOffs(223, 46).mirror(false).addBox(0.4F, -1.2F, -1.76F, 1.44F, 1.2F, 1.44F),
                PartPose.offsetAndRotation(-3.6F, -13F, -3.2F, 0.12F, 1.6F, 0.1F));
        p_deco.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(232, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0F, -2F, 3.6F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(241, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(3.8F, -5F, -2.766F, 1F, 0.7F, 0F));
        p_deco.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(0, 51).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-5.519F, -8F, -1.783F, 2F, 1.4F, 0F));
        p_deco.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(9, 51).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(1.122F, -3F, 3.421F, 3F, 2.1F, 0F));
        p_deco.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(18, 51).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(2.749F, -6F, -3.812F, 4F, 2.8F, 0F));
        p_deco.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(27, 51).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-5.8F, -9F, 0.026F, 5F, 3.5F, 0F));
        p_deco.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(36, 51).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(2.131F, -4F, 2.901F, 6F, 4.2F, 0F));
        p_deco.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(45, 51).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(1.425F, -7F, -4.479F, 7F, 4.9F, 0F));
        p_deco.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(54, 51).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-5.503F, -2F, 1.831F, 8F, 5.6F, 0F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(35, 13).mirror(false).addBox(-1.9F, -1.9F, -1.9F, 3.8F, 3.8F, 3.8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(130, 22).mirror(false).addBox(-1.1F, -1.1F, -1.1F, 2.2F, 2.2F, 2.2F),
                PartPose.offsetAndRotation(1.5F, -1.6F, 1F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(143, 22).mirror(false).addBox(-1.2F, -1.2F, -1.2F, 2.4F, 2.4F, 2.4F),
                PartPose.offsetAndRotation(-1.6F, 1.2F, -1.2F, 0.35F, 0.5F, 0.2F));
        p_core.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(63, 51).mirror(false).addBox(-0.8F, -0.8F, -0.8F, 1.6F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-1.3F, -1.7F, 1.4F, 0.7F, 1F, 0.4F));
        p_core.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(72, 51).mirror(false).addBox(-0.9F, -0.9F, -0.9F, 1.8F, 1.8F, 1.8F),
                PartPose.offsetAndRotation(1.4F, 1.3F, -1.6F, 1.05F, 1.5F, 0.6F));
        p_core.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(81, 51).mirror(false).addBox(-0.8F, -0.8F, -0.8F, 1.6F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(1.9F, 0.4F, -0.3F, 1.4F, 2F, 0.8F));
        p_core.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(90, 51).mirror(false).addBox(-0.9F, -0.9F, -0.9F, 1.8F, 1.8F, 1.8F),
                PartPose.offsetAndRotation(0.2F, -2F, -1.2F, 1.75F, 2.5F, 1F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END brine_slime
    }

    public static LayerDefinition createSulfurLayer() {
        // GENERATED-START sulfur_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-8.6F, -1.6F, -4.3F, 17.2F, 1.6F, 8.6F)
                        .texOffs(0, 29).mirror(false).addBox(-7.396F, -1.6F, -6.88F, 14.792F, 1.6F, 2.58F)
                        .texOffs(37, 29).mirror(false).addBox(-7.396F, -1.6F, 4.3F, 14.792F, 1.6F, 2.58F)
                        .texOffs(164, 35).mirror(false).addBox(-4.816F, -1.6F, -8.6F, 9.632F, 1.6F, 1.72F)
                        .texOffs(189, 35).mirror(false).addBox(-4.816F, -1.6F, 6.88F, 9.632F, 1.6F, 1.72F)
                        .texOffs(0, 0).mirror(false).addBox(-8.4F, -4F, -4.2F, 16.8F, 2.4F, 8.4F)
                        .texOffs(191, 13).mirror(false).addBox(-7.224F, -4F, -6.72F, 14.448F, 2.4F, 2.52F)
                        .texOffs(0, 22).mirror(false).addBox(-7.224F, -4F, 4.2F, 14.448F, 2.4F, 2.52F)
                        .texOffs(74, 29).mirror(false).addBox(-4.704F, -4F, -8.4F, 9.408F, 2.4F, 1.68F)
                        .texOffs(99, 29).mirror(false).addBox(-4.704F, -4F, 6.72F, 9.408F, 2.4F, 1.68F)
                        .texOffs(108, 0).mirror(false).addBox(-8F, -7F, -4F, 16F, 3F, 8F)
                        .texOffs(37, 22).mirror(false).addBox(-6.88F, -7F, -6.4F, 13.76F, 3F, 2.4F)
                        .texOffs(72, 22).mirror(false).addBox(-6.88F, -7F, 4F, 13.76F, 3F, 2.4F)
                        .texOffs(124, 29).mirror(false).addBox(-4.48F, -7F, -8F, 8.96F, 3F, 1.6F)
                        .texOffs(147, 29).mirror(false).addBox(-4.48F, -7F, 6.4F, 8.96F, 3F, 1.6F)
                        .texOffs(157, 0).mirror(false).addBox(-7.3F, -9.6F, -3.65F, 14.6F, 2.6F, 7.3F)
                        .texOffs(107, 22).mirror(false).addBox(-6.278F, -9.6F, -5.84F, 12.556F, 2.6F, 2.19F)
                        .texOffs(140, 22).mirror(false).addBox(-6.278F, -9.6F, 3.65F, 12.556F, 2.6F, 2.19F)
                        .texOffs(170, 29).mirror(false).addBox(-4.088F, -9.6F, -7.3F, 8.176F, 2.6F, 1.46F)
                        .texOffs(193, 29).mirror(false).addBox(-4.088F, -9.6F, 5.84F, 8.176F, 2.6F, 1.46F)
                        .texOffs(204, 0).mirror(false).addBox(-6.4F, -11.8F, -3.2F, 12.8F, 2.2F, 6.4F)
                        .texOffs(216, 29).mirror(false).addBox(-5.504F, -11.8F, -5.12F, 11.008F, 2.2F, 1.92F)
                        .texOffs(0, 35).mirror(false).addBox(-5.504F, -11.8F, 3.2F, 11.008F, 2.2F, 1.92F)
                        .texOffs(29, 35).mirror(false).addBox(-3.584F, -11.8F, -6.4F, 7.168F, 2.2F, 1.28F)
                        .texOffs(50, 35).mirror(false).addBox(-3.584F, -11.8F, 5.12F, 7.168F, 2.2F, 1.28F)
                        .texOffs(0, 13).mirror(false).addBox(-5.2F, -13.6F, -2.6F, 10.4F, 1.8F, 5.2F)
                        .texOffs(214, 35).mirror(false).addBox(-4.472F, -13.6F, -4.16F, 8.944F, 1.8F, 1.56F)
                        .texOffs(0, 41).mirror(false).addBox(-4.472F, -13.6F, 2.6F, 8.944F, 1.8F, 1.56F)
                        .texOffs(23, 41).mirror(false).addBox(-2.912F, -13.6F, -5.2F, 5.824F, 1.8F, 1.04F)
                        .texOffs(40, 41).mirror(false).addBox(-2.912F, -13.6F, 4.16F, 5.824F, 1.8F, 1.04F)
                        .texOffs(173, 22).mirror(false).addBox(-3.9F, -15F, -1.95F, 7.8F, 1.4F, 3.9F)
                        .texOffs(57, 41).mirror(false).addBox(-3.354F, -15F, -3.12F, 6.708F, 1.4F, 1.17F)
                        .texOffs(76, 41).mirror(false).addBox(-3.354F, -15F, 1.95F, 6.708F, 1.4F, 1.17F)
                        .texOffs(219, 46).mirror(false).addBox(-2.184F, -15F, -3.9F, 4.368F, 1.4F, 0.78F)
                        .texOffs(232, 46).mirror(false).addBox(-2.184F, -15F, 3.12F, 4.368F, 1.4F, 0.78F)
                        .texOffs(95, 41).mirror(false).addBox(-2.4F, -16F, -1.2F, 4.8F, 1F, 2.4F)
                        .texOffs(137, 55).mirror(false).addBox(-2.064F, -16F, -1.92F, 4.128F, 1F, 0.72F)
                        .texOffs(150, 55).mirror(false).addBox(-2.064F, -16F, 1.2F, 4.128F, 1F, 0.72F)
                        .texOffs(163, 55).mirror(false).addBox(-1.344F, -16F, -2.4F, 2.688F, 1F, 0.48F)
                        .texOffs(172, 55).mirror(false).addBox(-1.344F, -16F, 1.92F, 2.688F, 1F, 0.48F)
                        .texOffs(80, 13).mirror(false).addBox(8.6F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(0, 51).mirror(false).addBox(-2.6F, -0.9F, 8.6F, 5.2F, 0.9F, 1.4F)
                        .texOffs(97, 13).mirror(false).addBox(-10F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(17, 51).mirror(false).addBox(-2.6F, -0.9F, -10F, 5.2F, 0.9F, 1.4F)
                        .texOffs(112, 41).mirror(false).addBox(10F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(181, 55).mirror(false).addBox(-1.4F, -0.9F, 10F, 2.8F, 0.9F, 0.9F)
                        .texOffs(121, 41).mirror(false).addBox(-10.9F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(190, 55).mirror(false).addBox(-1.4F, -0.9F, -10.9F, 2.8F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(71, 35).mirror(false).addBox(-1.632F, -0.54F, -1.654F, 3.265F, 0.9F, 3.307F)
                        .texOffs(34, 51).mirror(false).addBox(-0.979F, -0.945F, -0.926F, 1.959F, 0.54F, 1.984F),
                PartPose.offsetAndRotation(-0.511F, -15.1F, 3.728F, 0.156F, -0.5F, 0.013F));
        p_deco.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(130, 41).mirror(false).addBox(-1.141F, -0.54F, -1.122F, 2.283F, 0.9F, 2.245F)
                        .texOffs(43, 51).mirror(false).addBox(-0.685F, -0.945F, -0.628F, 1.37F, 0.54F, 1.347F),
                PartPose.offsetAndRotation(2.285F, -15.1F, 2.817F, 0.107F, -0.279F, -0.057F));
        p_deco.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(88, 35).mirror(false).addBox(-1.358F, -0.54F, -1.611F, 2.716F, 0.9F, 3.223F)
                        .texOffs(52, 51).mirror(false).addBox(-0.815F, -0.945F, -0.902F, 1.63F, 0.54F, 1.934F),
                PartPose.offsetAndRotation(3.588F, -15.1F, -0.443F, -0.074F, 0.578F, -0.09F));
        p_deco.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(143, 41).mirror(false).addBox(-0.818F, -0.54F, -1.365F, 1.635F, 0.9F, 2.73F)
                        .texOffs(61, 51).mirror(false).addBox(-0.491F, -0.945F, -0.764F, 0.981F, 0.54F, 1.638F),
                PartPose.offsetAndRotation(2.336F, -15.1F, -2.166F, -0.065F, 0.325F, -0.058F));
        p_deco.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(154, 41).mirror(false).addBox(-1.33F, -0.54F, -1.392F, 2.66F, 0.9F, 2.784F)
                        .texOffs(68, 51).mirror(false).addBox(-0.798F, -0.945F, -0.78F, 1.596F, 0.54F, 1.671F),
                PartPose.offsetAndRotation(-0.105F, -13.7F, -3.95F, -0.079F, 0.565F, 0.003F));
        p_deco.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(167, 41).mirror(false).addBox(-1.672F, -0.54F, -1.053F, 3.343F, 0.9F, 2.106F)
                        .texOffs(77, 51).mirror(false).addBox(-1.003F, -0.945F, -0.59F, 2.006F, 0.54F, 1.264F),
                PartPose.offsetAndRotation(-2.058F, -15.1F, -2.375F, 0.017F, 0.088F, 0.051F));
        p_deco.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(182, 41).mirror(false).addBox(-1.446F, -0.54F, -1.332F, 2.892F, 0.9F, 2.663F)
                        .texOffs(88, 51).mirror(false).addBox(-0.868F, -0.945F, -0.746F, 1.735F, 0.54F, 1.598F),
                PartPose.offsetAndRotation(-3.81F, -15.1F, 0.801F, 0.012F, 0.171F, 0.095F));
        p_deco.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(195, 41).mirror(false).addBox(-1.28F, -0.54F, -1.406F, 2.56F, 0.9F, 2.812F)
                        .texOffs(97, 51).mirror(false).addBox(-0.768F, -0.945F, -0.787F, 1.536F, 0.54F, 1.687F),
                PartPose.offsetAndRotation(-2.048F, -15.1F, 2.509F, 0.066F, 0.099F, 0.051F));
        p_deco.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(208, 41).mirror(false).addBox(-1.184F, -0.54F, -1.311F, 2.367F, 0.9F, 2.622F)
                        .texOffs(106, 51).mirror(false).addBox(-0.71F, -0.945F, -0.734F, 1.42F, 0.54F, 1.573F),
                PartPose.offsetAndRotation(0.978F, -11.9F, 5.141F, 0.199F, -0.263F, -0.024F));
        p_deco.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(221, 41).mirror(false).addBox(-1.133F, -0.54F, -1.06F, 2.265F, 0.9F, 2.119F)
                        .texOffs(115, 51).mirror(false).addBox(-0.68F, -0.945F, -0.593F, 1.359F, 0.54F, 1.272F),
                PartPose.offsetAndRotation(3.992F, -11.9F, 3.616F, 0.059F, 0.333F, -0.1F));
        p_deco.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(234, 41).mirror(false).addBox(-0.935F, -0.54F, -1.358F, 1.869F, 0.9F, 2.715F)
                        .texOffs(124, 51).mirror(false).addBox(-0.561F, -0.945F, -0.76F, 1.121F, 0.54F, 1.629F),
                PartPose.offsetAndRotation(5.435F, -11.9F, 1.572F, -0.022F, 0.354F, -0.136F));
        p_deco.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(133, 51).mirror(false).addBox(-1.095F, -0.54F, -0.928F, 2.191F, 0.9F, 1.856F)
                        .texOffs(144, 51).mirror(false).addBox(-0.657F, -0.945F, -0.52F, 1.315F, 0.54F, 1.114F),
                PartPose.offsetAndRotation(6.216F, -11.9F, -1.147F, 0.011F, -0.48F, -0.155F));
        p_deco.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(153, 51).mirror(false).addBox(-1.204F, -0.54F, -0.83F, 2.409F, 0.9F, 1.661F)
                        .texOffs(199, 55).mirror(false).addBox(-0.723F, -0.945F, -0.465F, 1.445F, 0.54F, 0.996F),
                PartPose.offsetAndRotation(3.504F, -11.9F, -5.011F, -0.104F, -0.128F, -0.088F));
        p_deco.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(103, 35).mirror(false).addBox(-1.418F, -0.54F, -1.676F, 2.837F, 0.9F, 3.353F)
                        .texOffs(245, 41).mirror(false).addBox(-0.851F, -0.945F, -0.939F, 1.702F, 0.54F, 2.012F),
                PartPose.offsetAndRotation(-1.021F, -11.9F, -5.183F, -0.081F, 0.539F, 0.026F));
        p_deco.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(118, 35).mirror(false).addBox(-1.112F, -0.54F, -1.677F, 2.223F, 0.9F, 3.354F)
                        .texOffs(0, 46).mirror(false).addBox(-0.667F, -0.945F, -0.939F, 1.334F, 0.54F, 2.012F),
                PartPose.offsetAndRotation(-4.158F, -11.9F, -3.958F, -0.119F, -0.368F, 0.104F));
        p_deco.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(164, 51).mirror(false).addBox(-1.219F, -0.54F, -0.977F, 2.439F, 0.9F, 1.954F)
                        .texOffs(175, 51).mirror(false).addBox(-0.732F, -0.945F, -0.547F, 1.463F, 0.54F, 1.172F),
                PartPose.offsetAndRotation(-5.632F, -11.9F, -2.503F, 0.007F, 0.541F, 0.141F));
        p_deco.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(11, 46).mirror(false).addBox(-0.893F, -0.54F, -1.276F, 1.786F, 0.9F, 2.552F)
                        .texOffs(184, 51).mirror(false).addBox(-0.536F, -0.945F, -0.715F, 1.072F, 0.54F, 1.531F),
                PartPose.offsetAndRotation(-5.409F, -11.9F, 2.986F, 0.022F, 0.052F, 0.135F));
        p_deco.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(193, 51).mirror(false).addBox(-0.89F, -0.54F, -0.948F, 1.78F, 0.9F, 1.897F)
                        .texOffs(202, 51).mirror(false).addBox(-0.534F, -0.945F, -0.531F, 1.068F, 0.54F, 1.138F),
                PartPose.offsetAndRotation(-3.418F, -11.9F, 4.892F, 0.044F, 0.314F, 0.085F));
        PartDefinition p_vent = p_deco.addOrReplaceChild("vent", CubeListBuilder.create()
                        .texOffs(133, 35).mirror(false).addBox(-1.1F, -2F, -1.1F, 2.2F, 1.6F, 2.2F),
                PartPose.offsetAndRotation(0.8F, -14.6F, -0.4F, 0.1F, 0F, -0.12F));
        p_vent.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(198, 22).mirror(false).addBox(-0.8F, -3.4F, -1.4F, 1.6F, 4F, 1.2F)
                        .texOffs(211, 51).mirror(false).addBox(-0.56F, -1.6F, -0.5F, 1.12F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, 2.2F, 0.38F, 0F, 0F));
        p_vent.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(114, 13).mirror(false).addBox(-0.95F, -3.9F, -1.4F, 1.9F, 4.5F, 1.2F)
                        .texOffs(218, 51).mirror(false).addBox(-0.665F, -1.6F, -0.5F, 1.33F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(1.556F, 0.6F, 1.556F, 0.38F, 0.785F, 0F));
        p_vent.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(123, 13).mirror(false).addBox(-0.8F, -4.4F, -1.4F, 1.6F, 5F, 1.2F)
                        .texOffs(225, 51).mirror(false).addBox(-0.56F, -1.6F, -0.5F, 1.12F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(2.2F, 0.6F, 0F, 0.38F, 1.571F, 0F));
        p_vent.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(207, 22).mirror(false).addBox(-0.95F, -3.4F, -1.4F, 1.9F, 4F, 1.2F)
                        .texOffs(232, 51).mirror(false).addBox(-0.665F, -1.6F, -0.5F, 1.33F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(1.556F, 0.6F, -1.556F, 0.38F, 2.356F, 0F));
        p_vent.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(132, 13).mirror(false).addBox(-0.8F, -3.9F, -1.4F, 1.6F, 4.5F, 1.2F)
                        .texOffs(239, 51).mirror(false).addBox(-0.56F, -1.6F, -0.5F, 1.12F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, -2.2F, 0.38F, 3.142F, 0F));
        p_vent.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(141, 13).mirror(false).addBox(-0.95F, -4.4F, -1.4F, 1.9F, 5F, 1.2F)
                        .texOffs(246, 51).mirror(false).addBox(-0.665F, -1.6F, -0.5F, 1.33F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(-1.556F, 0.6F, -1.556F, 0.38F, 3.927F, 0F));
        p_vent.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(216, 22).mirror(false).addBox(-0.8F, -3.4F, -1.4F, 1.6F, 4F, 1.2F)
                        .texOffs(0, 55).mirror(false).addBox(-0.56F, -1.6F, -0.5F, 1.12F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(-2.2F, 0.6F, 0F, 0.38F, 4.712F, 0F));
        p_vent.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(150, 13).mirror(false).addBox(-0.95F, -3.9F, -1.4F, 1.9F, 4.5F, 1.2F)
                        .texOffs(7, 55).mirror(false).addBox(-0.665F, -1.6F, -0.5F, 1.33F, 1.4F, 0.6F),
                PartPose.offsetAndRotation(-1.556F, 0.6F, 1.556F, 0.38F, 5.498F, 0F));
        PartDefinition p_d26 = p_deco.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(14, 55).mirror(false).addBox(-0.56F, -1.33F, -0.56F, 1.12F, 0.98F, 1.12F),
                PartPose.offsetAndRotation(-4.4F, -11.3F, 2.8F, -0.252F, 0F, -0.396F));
        p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(22, 46).mirror(false).addBox(-0.665F, -1.96F, -0.42F, 1.33F, 2.1F, 0.77F),
                PartPose.offsetAndRotation(0F, 0F, 1.19F, 0.35F, 0F, 0F));
        p_d26.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(29, 46).mirror(false).addBox(-0.665F, -1.96F, -0.42F, 1.33F, 2.1F, 0.77F),
                PartPose.offsetAndRotation(1.132F, 0F, 0.367F, 0.35F, 1.257F, 0F));
        p_d26.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(36, 46).mirror(false).addBox(-0.665F, -1.96F, -0.42F, 1.33F, 2.1F, 0.77F),
                PartPose.offsetAndRotation(0.699F, 0F, -0.963F, 0.35F, 2.514F, 0F));
        p_d26.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(43, 46).mirror(false).addBox(-0.665F, -1.96F, -0.42F, 1.33F, 2.1F, 0.77F),
                PartPose.offsetAndRotation(-0.701F, 0F, -0.962F, 0.35F, 3.771F, 0F));
        p_d26.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(50, 46).mirror(false).addBox(-0.665F, -1.96F, -0.42F, 1.33F, 2.1F, 0.77F),
                PartPose.offsetAndRotation(-1.131F, 0F, 0.369F, 0.35F, 5.028F, 0F));
        PartDefinition p_d32 = p_deco.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(206, 55).mirror(false).addBox(-0.48F, -1.14F, -0.48F, 0.96F, 0.84F, 0.96F),
                PartPose.offsetAndRotation(4.4F, -11.3F, 3.8F, -0.342F, 0F, 0.396F));
        p_d32.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(23, 55).mirror(false).addBox(-0.57F, -1.68F, -0.36F, 1.14F, 1.8F, 0.66F),
                PartPose.offsetAndRotation(0F, 0F, 1.02F, 0.35F, 0F, 0F));
        p_d32.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(30, 55).mirror(false).addBox(-0.57F, -1.68F, -0.36F, 1.14F, 1.8F, 0.66F),
                PartPose.offsetAndRotation(0.97F, 0F, 0.315F, 0.35F, 1.257F, 0F));
        p_d32.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(37, 55).mirror(false).addBox(-0.57F, -1.68F, -0.36F, 1.14F, 1.8F, 0.66F),
                PartPose.offsetAndRotation(0.599F, 0F, -0.826F, 0.35F, 2.514F, 0F));
        p_d32.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(44, 55).mirror(false).addBox(-0.57F, -1.68F, -0.36F, 1.14F, 1.8F, 0.66F),
                PartPose.offsetAndRotation(-0.6F, 0F, -0.825F, 0.35F, 3.771F, 0F));
        p_d32.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(51, 55).mirror(false).addBox(-0.57F, -1.68F, -0.36F, 1.14F, 1.8F, 0.66F),
                PartPose.offsetAndRotation(-0.97F, 0F, 0.317F, 0.35F, 5.028F, 0F));
        PartDefinition p_d38 = p_deco.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(211, 55).mirror(false).addBox(-0.44F, -1.045F, -0.44F, 0.88F, 0.77F, 0.88F),
                PartPose.offsetAndRotation(-3F, -11.3F, -5F, 0.45F, 0F, -0.27F));
        p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(58, 55).mirror(false).addBox(-0.522F, -1.54F, -0.33F, 1.045F, 1.65F, 0.605F),
                PartPose.offsetAndRotation(0F, 0F, 0.935F, 0.35F, 0F, 0F));
        p_d38.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(65, 55).mirror(false).addBox(-0.522F, -1.54F, -0.33F, 1.045F, 1.65F, 0.605F),
                PartPose.offsetAndRotation(0.889F, 0F, 0.289F, 0.35F, 1.257F, 0F));
        p_d38.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(72, 55).mirror(false).addBox(-0.522F, -1.54F, -0.33F, 1.045F, 1.65F, 0.605F),
                PartPose.offsetAndRotation(0.549F, 0F, -0.757F, 0.35F, 2.514F, 0F));
        p_d38.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(79, 55).mirror(false).addBox(-0.522F, -1.54F, -0.33F, 1.045F, 1.65F, 0.605F),
                PartPose.offsetAndRotation(-0.55F, 0F, -0.756F, 0.35F, 3.771F, 0F));
        p_d38.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(86, 55).mirror(false).addBox(-0.522F, -1.54F, -0.33F, 1.045F, 1.65F, 0.605F),
                PartPose.offsetAndRotation(-0.889F, 0F, 0.29F, 0.35F, 5.028F, 0F));
        p_deco.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(57, 46).mirror(false).addBox(-0.66F, -1.274F, -0.66F, 1.32F, 1.357F, 1.32F)
                        .texOffs(216, 55).mirror(false).addBox(-0.475F, -1.768F, -0.475F, 0.95F, 0.617F, 0.95F)
                        .texOffs(221, 55).mirror(false).addBox(-0.238F, -2.056F, -0.238F, 0.475F, 0.411F, 0.475F),
                PartPose.offsetAndRotation(0.528F, 0.2F, 8.283F, 0.599F, 0F, -0.038F));
        p_deco.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(93, 55).mirror(false).addBox(-0.499F, -1.698F, -0.499F, 0.997F, 1.808F, 0.997F)
                        .texOffs(226, 55).mirror(false).addBox(-0.359F, -2.356F, -0.359F, 0.718F, 0.822F, 0.718F)
                        .texOffs(231, 55).mirror(false).addBox(-0.179F, -2.739F, -0.179F, 0.359F, 0.548F, 0.359F),
                PartPose.offsetAndRotation(4.675F, 0.2F, 6.858F, 0.496F, 0F, -0.338F));
        p_deco.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(66, 46).mirror(false).addBox(-0.639F, -1.247F, -0.639F, 1.279F, 1.328F, 1.279F)
                        .texOffs(236, 55).mirror(false).addBox(-0.46F, -1.73F, -0.46F, 0.921F, 0.604F, 0.921F)
                        .texOffs(241, 55).mirror(false).addBox(-0.23F, -2.012F, -0.23F, 0.46F, 0.402F, 0.46F),
                PartPose.offsetAndRotation(5.808F, 0.2F, 5.929F, 0.429F, 0F, -0.42F));
        p_deco.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(75, 46).mirror(false).addBox(-0.631F, -1.781F, -0.631F, 1.262F, 1.896F, 1.262F)
                        .texOffs(246, 55).mirror(false).addBox(-0.454F, -2.47F, -0.454F, 0.909F, 0.862F, 0.909F)
                        .texOffs(251, 55).mirror(false).addBox(-0.227F, -2.872F, -0.227F, 0.454F, 0.574F, 0.454F),
                PartPose.offsetAndRotation(8.191F, 0.2F, 1.342F, 0.097F, 0F, -0.592F));
        p_deco.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(146, 35).mirror(false).addBox(-0.666F, -1.974F, -0.666F, 1.333F, 2.101F, 1.333F)
                        .texOffs(0, 59).mirror(false).addBox(-0.48F, -2.737F, -0.48F, 0.96F, 0.955F, 0.96F)
                        .texOffs(5, 59).mirror(false).addBox(-0.24F, -3.183F, -0.24F, 0.48F, 0.637F, 0.48F),
                PartPose.offsetAndRotation(8.123F, 0.2F, -1.704F, -0.123F, 0F, -0.587F));
        p_deco.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(155, 35).mirror(false).addBox(-0.579F, -1.948F, -0.579F, 1.158F, 2.073F, 1.158F)
                        .texOffs(10, 59).mirror(false).addBox(-0.417F, -2.702F, -0.417F, 0.834F, 0.942F, 0.834F)
                        .texOffs(15, 59).mirror(false).addBox(-0.209F, -3.141F, -0.209F, 0.417F, 0.628F, 0.417F),
                PartPose.offsetAndRotation(7.042F, 0.2F, -4.394F, -0.318F, 0F, -0.509F));
        p_deco.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(84, 46).mirror(false).addBox(-0.561F, -1.38F, -0.561F, 1.122F, 1.469F, 1.122F)
                        .texOffs(20, 59).mirror(false).addBox(-0.404F, -1.915F, -0.404F, 0.808F, 0.668F, 0.808F)
                        .texOffs(25, 59).mirror(false).addBox(-0.202F, -2.226F, -0.202F, 0.404F, 0.445F, 0.404F),
                PartPose.offsetAndRotation(3.056F, 0.2F, -7.717F, -0.558F, 0F, -0.221F));
        p_deco.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(98, 55).mirror(false).addBox(-0.471F, -1.776F, -0.471F, 0.943F, 1.891F, 0.943F)
                        .texOffs(30, 59).mirror(false).addBox(-0.339F, -2.464F, -0.339F, 0.679F, 0.859F, 0.679F)
                        .texOffs(35, 59).mirror(false).addBox(-0.17F, -2.865F, -0.17F, 0.339F, 0.573F, 0.339F),
                PartPose.offsetAndRotation(-1.125F, 0.2F, -8.223F, -0.594F, 0F, 0.081F));
        p_deco.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(103, 55).mirror(false).addBox(-0.489F, -1.4F, -0.489F, 0.979F, 1.49F, 0.979F)
                        .texOffs(40, 59).mirror(false).addBox(-0.352F, -1.942F, -0.352F, 0.705F, 0.677F, 0.705F)
                        .texOffs(45, 59).mirror(false).addBox(-0.176F, -2.258F, -0.176F, 0.352F, 0.452F, 0.352F),
                PartPose.offsetAndRotation(-4.351F, 0.2F, -7.068F, -0.511F, 0F, 0.315F));
        p_deco.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(93, 46).mirror(false).addBox(-0.586F, -1.435F, -0.586F, 1.171F, 1.527F, 1.171F)
                        .texOffs(50, 59).mirror(false).addBox(-0.422F, -1.99F, -0.422F, 0.843F, 0.694F, 0.843F)
                        .texOffs(55, 59).mirror(false).addBox(-0.211F, -2.314F, -0.211F, 0.422F, 0.463F, 0.422F),
                PartPose.offsetAndRotation(-6.176F, 0.2F, -5.545F, -0.401F, 0F, 0.446F));
        p_deco.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(102, 46).mirror(false).addBox(-0.681F, -1.39F, -0.681F, 1.362F, 1.48F, 1.362F)
                        .texOffs(60, 59).mirror(false).addBox(-0.49F, -1.929F, -0.49F, 0.981F, 0.673F, 0.981F)
                        .texOffs(65, 59).mirror(false).addBox(-0.245F, -2.243F, -0.245F, 0.49F, 0.449F, 0.49F),
                PartPose.offsetAndRotation(-8.253F, 0.2F, -0.881F, -0.064F, 0F, 0.597F));
        p_deco.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(108, 55).mirror(false).addBox(-0.467F, -1.2F, -0.467F, 0.935F, 1.278F, 0.935F)
                        .texOffs(70, 59).mirror(false).addBox(-0.337F, -1.665F, -0.337F, 0.673F, 0.581F, 0.673F)
                        .texOffs(75, 59).mirror(false).addBox(-0.168F, -1.936F, -0.168F, 0.337F, 0.387F, 0.337F),
                PartPose.offsetAndRotation(-7.817F, 0.2F, 2.79F, 0.202F, 0F, 0.565F));
        p_deco.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(111, 46).mirror(false).addBox(-0.65F, -1.827F, -0.65F, 1.3F, 1.945F, 1.3F)
                        .texOffs(80, 59).mirror(false).addBox(-0.468F, -2.534F, -0.468F, 0.936F, 0.884F, 0.936F)
                        .texOffs(85, 59).mirror(false).addBox(-0.234F, -2.947F, -0.234F, 0.468F, 0.589F, 0.468F),
                PartPose.offsetAndRotation(-6.225F, 0.2F, 5.49F, 0.397F, 0F, 0.45F));
        p_deco.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(120, 46).mirror(false).addBox(-0.665F, -1.347F, -0.665F, 1.33F, 1.434F, 1.33F)
                        .texOffs(90, 59).mirror(false).addBox(-0.479F, -1.869F, -0.479F, 0.958F, 0.652F, 0.958F)
                        .texOffs(95, 59).mirror(false).addBox(-0.239F, -2.173F, -0.239F, 0.479F, 0.435F, 0.479F),
                PartPose.offsetAndRotation(-2.462F, 0.2F, 7.926F, 0.573F, 0F, 0.178F));
        p_deco.addOrReplaceChild("bubble_0", CubeListBuilder.create()
                        .texOffs(129, 46).mirror(false).addBox(-0.8F, -0.528F, -0.528F, 1.6F, 1.056F, 1.056F)
                        .texOffs(138, 46).mirror(false).addBox(-0.528F, -0.8F, -0.528F, 1.056F, 1.6F, 1.056F)
                        .texOffs(147, 46).mirror(false).addBox(-0.528F, -0.528F, -0.8F, 1.056F, 1.056F, 1.6F),
                PartPose.offsetAndRotation(-3F, -5F, 2F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("bubble_1", CubeListBuilder.create()
                        .texOffs(100, 59).mirror(false).addBox(-0.6F, -0.396F, -0.396F, 1.2F, 0.792F, 0.792F)
                        .texOffs(113, 55).mirror(false).addBox(-0.396F, -0.6F, -0.396F, 0.792F, 1.2F, 0.792F)
                        .texOffs(118, 55).mirror(false).addBox(-0.396F, -0.396F, -0.6F, 0.792F, 0.792F, 1.2F),
                PartPose.offsetAndRotation(2.5F, -8F, -2.5F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("bubble_2", CubeListBuilder.create()
                        .texOffs(107, 59).mirror(false).addBox(-0.5F, -0.33F, -0.33F, 1F, 0.66F, 0.66F)
                        .texOffs(112, 59).mirror(false).addBox(-0.33F, -0.5F, -0.33F, 0.66F, 1F, 0.66F)
                        .texOffs(117, 59).mirror(false).addBox(-0.33F, -0.33F, -0.5F, 0.66F, 0.66F, 1F),
                PartPose.offsetAndRotation(-1F, -11F, -3F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("bubble_3", CubeListBuilder.create()
                        .texOffs(122, 59).mirror(false).addBox(-0.7F, -0.462F, -0.462F, 1.4F, 0.924F, 0.924F)
                        .texOffs(125, 55).mirror(false).addBox(-0.462F, -0.7F, -0.462F, 0.924F, 1.4F, 0.924F)
                        .texOffs(130, 55).mirror(false).addBox(-0.462F, -0.462F, -0.7F, 0.924F, 0.924F, 1.4F),
                PartPose.offsetAndRotation(4F, -3F, 3F, 0F, 0F, 0F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(225, 22).mirror(false).addBox(-2.2F, -1.5F, -1.5F, 4.4F, 3F, 3F)
                        .texOffs(35, 13).mirror(false).addBox(-1.5F, -2.2F, -1.5F, 3F, 4.4F, 3F)
                        .texOffs(48, 13).mirror(false).addBox(-1.5F, -1.5F, -2.2F, 3F, 3F, 4.4F)
                        .texOffs(159, 13).mirror(false).addBox(-1.9F, -1.9F, -1.1F, 3.8F, 3.8F, 2.2F)
                        .texOffs(65, 13).mirror(false).addBox(-1.1F, -1.9F, -1.9F, 2.2F, 3.8F, 3.8F)
                        .texOffs(174, 13).mirror(false).addBox(-1.9F, -1.1F, -1.9F, 3.8F, 2.2F, 3.8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(156, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 1.9F, 0.889F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(165, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(1.632F, -0.245F, 1.295F, 0F, 0.9F, 0F));
        p_core.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(174, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0.986F, -1.837F, -0.23F, 0F, 1.8F, 0F));
        p_core.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(183, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0.842F, 0.718F, -1.782F, 0F, 2.7F, 0F));
        p_core.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(192, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-0.572F, 1.652F, -1.159F, 0F, 3.6F, 0F));
        p_core.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(201, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-1.719F, -1.144F, -0.371F, 0F, 4.5F, 0F));
        p_core.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(210, 46).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-1.236F, -1.357F, 1.015F, 0F, 5.4F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END sulfur_slime
    }

    public static LayerDefinition createBogLayer() {
        // GENERATED-START bog_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-8.6F, -1.6F, -4.3F, 17.2F, 1.6F, 8.6F)
                        .texOffs(151, 23).mirror(false).addBox(-7.396F, -1.6F, -6.88F, 14.792F, 1.6F, 2.58F)
                        .texOffs(188, 23).mirror(false).addBox(-7.396F, -1.6F, 4.3F, 14.792F, 1.6F, 2.58F)
                        .texOffs(184, 36).mirror(false).addBox(-4.816F, -1.6F, -8.6F, 9.632F, 1.6F, 1.72F)
                        .texOffs(209, 36).mirror(false).addBox(-4.816F, -1.6F, 6.88F, 9.632F, 1.6F, 1.72F)
                        .texOffs(0, 0).mirror(false).addBox(-8.4F, -4F, -4.2F, 16.8F, 2.4F, 8.4F)
                        .texOffs(139, 13).mirror(false).addBox(-7.224F, -4F, -6.72F, 14.448F, 2.4F, 2.52F)
                        .texOffs(176, 13).mirror(false).addBox(-7.224F, -4F, 4.2F, 14.448F, 2.4F, 2.52F)
                        .texOffs(225, 23).mirror(false).addBox(-4.704F, -4F, -8.4F, 9.408F, 2.4F, 1.68F)
                        .texOffs(0, 30).mirror(false).addBox(-4.704F, -4F, 6.72F, 9.408F, 2.4F, 1.68F)
                        .texOffs(108, 0).mirror(false).addBox(-8F, -7F, -4F, 16F, 3F, 8F)
                        .texOffs(213, 13).mirror(false).addBox(-6.88F, -7F, -6.4F, 13.76F, 3F, 2.4F)
                        .texOffs(0, 23).mirror(false).addBox(-6.88F, -7F, 4F, 13.76F, 3F, 2.4F)
                        .texOffs(25, 30).mirror(false).addBox(-4.48F, -7F, -8F, 8.96F, 3F, 1.6F)
                        .texOffs(48, 30).mirror(false).addBox(-4.48F, -7F, 6.4F, 8.96F, 3F, 1.6F)
                        .texOffs(157, 0).mirror(false).addBox(-7.3F, -9.6F, -3.65F, 14.6F, 2.6F, 7.3F)
                        .texOffs(35, 23).mirror(false).addBox(-6.278F, -9.6F, -5.84F, 12.556F, 2.6F, 2.19F)
                        .texOffs(68, 23).mirror(false).addBox(-6.278F, -9.6F, 3.65F, 12.556F, 2.6F, 2.19F)
                        .texOffs(71, 30).mirror(false).addBox(-4.088F, -9.6F, -7.3F, 8.176F, 2.6F, 1.46F)
                        .texOffs(94, 30).mirror(false).addBox(-4.088F, -9.6F, 5.84F, 8.176F, 2.6F, 1.46F)
                        .texOffs(204, 0).mirror(false).addBox(-6.4F, -11.8F, -3.2F, 12.8F, 2.2F, 6.4F)
                        .texOffs(117, 30).mirror(false).addBox(-5.504F, -11.8F, -5.12F, 11.008F, 2.2F, 1.92F)
                        .texOffs(146, 30).mirror(false).addBox(-5.504F, -11.8F, 3.2F, 11.008F, 2.2F, 1.92F)
                        .texOffs(175, 30).mirror(false).addBox(-3.584F, -11.8F, -6.4F, 7.168F, 2.2F, 1.28F)
                        .texOffs(196, 30).mirror(false).addBox(-3.584F, -11.8F, 5.12F, 7.168F, 2.2F, 1.28F)
                        .texOffs(13, 13).mirror(false).addBox(-5.2F, -13.6F, -2.6F, 10.4F, 1.8F, 5.2F)
                        .texOffs(234, 36).mirror(false).addBox(-4.472F, -13.6F, -4.16F, 8.944F, 1.8F, 1.56F)
                        .texOffs(0, 42).mirror(false).addBox(-4.472F, -13.6F, 2.6F, 8.944F, 1.8F, 1.56F)
                        .texOffs(23, 42).mirror(false).addBox(-2.912F, -13.6F, -5.2F, 5.824F, 1.8F, 1.04F)
                        .texOffs(40, 42).mirror(false).addBox(-2.912F, -13.6F, 4.16F, 5.824F, 1.8F, 1.04F)
                        .texOffs(101, 23).mirror(false).addBox(-3.9F, -15F, -1.95F, 7.8F, 1.4F, 3.9F)
                        .texOffs(57, 42).mirror(false).addBox(-3.354F, -15F, -3.12F, 6.708F, 1.4F, 1.17F)
                        .texOffs(76, 42).mirror(false).addBox(-3.354F, -15F, 1.95F, 6.708F, 1.4F, 1.17F)
                        .texOffs(228, 47).mirror(false).addBox(-2.184F, -15F, -3.9F, 4.368F, 1.4F, 0.78F)
                        .texOffs(241, 47).mirror(false).addBox(-2.184F, -15F, 3.12F, 4.368F, 1.4F, 0.78F)
                        .texOffs(95, 42).mirror(false).addBox(-2.4F, -16F, -1.2F, 4.8F, 1F, 2.4F)
                        .texOffs(169, 56).mirror(false).addBox(-2.064F, -16F, -1.92F, 4.128F, 1F, 0.72F)
                        .texOffs(182, 56).mirror(false).addBox(-2.064F, -16F, 1.2F, 4.128F, 1F, 0.72F)
                        .texOffs(195, 56).mirror(false).addBox(-1.344F, -16F, -2.4F, 2.688F, 1F, 0.48F)
                        .texOffs(204, 56).mirror(false).addBox(-1.344F, -16F, 1.92F, 2.688F, 1F, 0.48F)
                        .texOffs(74, 13).mirror(false).addBox(8.6F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(0, 52).mirror(false).addBox(-2.6F, -0.9F, 8.6F, 5.2F, 0.9F, 1.4F)
                        .texOffs(91, 13).mirror(false).addBox(-10F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(17, 52).mirror(false).addBox(-2.6F, -0.9F, -10F, 5.2F, 0.9F, 1.4F)
                        .texOffs(112, 42).mirror(false).addBox(10F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(213, 56).mirror(false).addBox(-1.4F, -0.9F, 10F, 2.8F, 0.9F, 0.9F)
                        .texOffs(121, 42).mirror(false).addBox(-10.9F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(222, 56).mirror(false).addBox(-1.4F, -0.9F, -10.9F, 2.8F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_lily_pad = p_deco.addOrReplaceChild("lily_pad", CubeListBuilder.create()
                        .texOffs(108, 13).mirror(false).addBox(-4.4F, -0.35F, -2.64F, 8.8F, 0.4F, 5.28F)
                        .texOffs(34, 52).mirror(false).addBox(-3.08F, -0.34F, 2.42F, 6.16F, 0.4F, 1.848F)
                        .texOffs(53, 52).mirror(false).addBox(0.528F, -0.34F, -4.4F, 2.64F, 0.4F, 1.98F)
                        .texOffs(64, 52).mirror().addBox(-3.168F, -0.34F, -4.4F, 2.64F, 0.4F, 1.98F),
                PartPose.offsetAndRotation(-1.4F, -16.5F, 1.2F, 0.014F, 0.4F, -0.042F));
        p_lily_pad.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(217, 30).mirror(false).addBox(-0.18F, -0.12F, -4.048F, 0.36F, 0.25F, 3.96F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.88F, 0F, 0.94F, 0F));
        p_lily_pad.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(228, 30).mirror(false).addBox(-0.18F, -0.12F, -4.048F, 0.36F, 0.25F, 3.96F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.88F, 0F, 2.04F, 0F));
        p_lily_pad.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(239, 30).mirror(false).addBox(-0.18F, -0.12F, -4.048F, 0.36F, 0.25F, 3.96F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.88F, 0F, 3.14F, 0F));
        p_lily_pad.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(0, 36).mirror(false).addBox(-0.18F, -0.12F, -4.048F, 0.36F, 0.25F, 3.96F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.88F, 0F, 4.24F, 0F));
        p_lily_pad.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(11, 36).mirror(false).addBox(-0.18F, -0.12F, -4.048F, 0.36F, 0.25F, 3.96F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.88F, 0F, 5.34F, 0F));
        p_lily_pad.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(231, 56).mirror(false).addBox(-1.232F, -0.8F, -0.2F, 2.464F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(1.962F, -0.2F, 3.591F, -0.5F, 0.5F, 0F));
        p_lily_pad.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(240, 56).mirror(false).addBox(-1.232F, -0.8F, -0.2F, 2.464F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(4.091F, -0.2F, 0.097F, -0.5F, 1.547F, 0F));
        p_lily_pad.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(0, 60).mirror(false).addBox(-1.232F, -0.8F, -0.2F, 2.464F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(2.13F, -0.2F, -3.494F, -0.5F, 2.594F, 0F));
        p_lily_pad.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(9, 60).mirror(false).addBox(-1.232F, -0.8F, -0.2F, 2.464F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-1.96F, -0.2F, -3.592F, -0.5F, 3.641F, 0F));
        p_lily_pad.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(18, 60).mirror(false).addBox(-1.232F, -0.8F, -0.2F, 2.464F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-4.091F, -0.2F, -0.1F, -0.5F, 4.688F, 0F));
        p_lily_pad.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(27, 60).mirror(false).addBox(-1.232F, -0.8F, -0.2F, 2.464F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-2.133F, -0.2F, 3.492F, -0.5F, 5.735F, 0F));
        PartDefinition p_lily_pad1 = p_deco.addOrReplaceChild("lily_pad1", CubeListBuilder.create()
                        .texOffs(22, 36).mirror(false).addBox(-2.7F, -0.35F, -1.62F, 5.4F, 0.4F, 3.24F)
                        .texOffs(75, 52).mirror(false).addBox(-1.89F, -0.34F, 1.485F, 3.78F, 0.4F, 1.134F)
                        .texOffs(88, 52).mirror(false).addBox(0.324F, -0.34F, -2.7F, 1.62F, 0.4F, 1.215F)
                        .texOffs(97, 52).mirror().addBox(-1.944F, -0.34F, -2.7F, 1.62F, 0.4F, 1.215F),
                PartPose.offsetAndRotation(4.6F, -12.4F, 3.4F, -0.052F, 1.9F, 0.138F));
        p_lily_pad1.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(130, 42).mirror(false).addBox(-0.18F, -0.12F, -2.484F, 0.36F, 0.25F, 2.43F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.54F, 0F, 0.94F, 0F));
        p_lily_pad1.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(139, 42).mirror(false).addBox(-0.18F, -0.12F, -2.484F, 0.36F, 0.25F, 2.43F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.54F, 0F, 2.04F, 0F));
        p_lily_pad1.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(148, 42).mirror(false).addBox(-0.18F, -0.12F, -2.484F, 0.36F, 0.25F, 2.43F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.54F, 0F, 3.14F, 0F));
        p_lily_pad1.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(157, 42).mirror(false).addBox(-0.18F, -0.12F, -2.484F, 0.36F, 0.25F, 2.43F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.54F, 0F, 4.24F, 0F));
        p_lily_pad1.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(166, 42).mirror(false).addBox(-0.18F, -0.12F, -2.484F, 0.36F, 0.25F, 2.43F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.54F, 0F, 5.34F, 0F));
        p_lily_pad1.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(36, 60).mirror(false).addBox(-0.756F, -0.8F, -0.2F, 1.512F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(1.204F, -0.2F, 2.204F, -0.5F, 0.5F, 0F));
        p_lily_pad1.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(43, 60).mirror(false).addBox(-0.756F, -0.8F, -0.2F, 1.512F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(2.51F, -0.2F, 0.06F, -0.5F, 1.547F, 0F));
        p_lily_pad1.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(50, 60).mirror(false).addBox(-0.756F, -0.8F, -0.2F, 1.512F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(1.307F, -0.2F, -2.144F, -0.5F, 2.594F, 0F));
        p_lily_pad1.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(57, 60).mirror(false).addBox(-0.756F, -0.8F, -0.2F, 1.512F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-1.203F, -0.2F, -2.204F, -0.5F, 3.641F, 0F));
        p_lily_pad1.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(64, 60).mirror(false).addBox(-0.756F, -0.8F, -0.2F, 1.512F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-2.51F, -0.2F, -0.061F, -0.5F, 4.688F, 0F));
        p_lily_pad1.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(71, 60).mirror(false).addBox(-0.756F, -0.8F, -0.2F, 1.512F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-1.309F, -0.2F, 2.143F, -0.5F, 5.735F, 0F));
        PartDefinition p_lily_pad2 = p_deco.addOrReplaceChild("lily_pad2", CubeListBuilder.create()
                        .texOffs(175, 42).mirror(false).addBox(-2.4F, -0.35F, -1.44F, 4.8F, 0.4F, 2.88F)
                        .texOffs(106, 52).mirror(false).addBox(-1.68F, -0.34F, 1.32F, 3.36F, 0.4F, 1.008F)
                        .texOffs(119, 52).mirror(false).addBox(0.288F, -0.34F, -2.4F, 1.44F, 0.4F, 1.08F)
                        .texOffs(128, 52).mirror().addBox(-1.728F, -0.34F, -2.4F, 1.44F, 0.4F, 1.08F),
                PartPose.offsetAndRotation(-4.4F, -12.5F, -4.4F, 0.182F, 3.6F, -0.132F));
        p_lily_pad2.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(192, 42).mirror(false).addBox(-0.18F, -0.12F, -2.208F, 0.36F, 0.25F, 2.16F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.48F, 0F, 0.94F, 0F));
        p_lily_pad2.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(201, 42).mirror(false).addBox(-0.18F, -0.12F, -2.208F, 0.36F, 0.25F, 2.16F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.48F, 0F, 2.04F, 0F));
        p_lily_pad2.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(210, 42).mirror(false).addBox(-0.18F, -0.12F, -2.208F, 0.36F, 0.25F, 2.16F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.48F, 0F, 3.14F, 0F));
        p_lily_pad2.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(219, 42).mirror(false).addBox(-0.18F, -0.12F, -2.208F, 0.36F, 0.25F, 2.16F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.48F, 0F, 4.24F, 0F));
        p_lily_pad2.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(228, 42).mirror(false).addBox(-0.18F, -0.12F, -2.208F, 0.36F, 0.25F, 2.16F),
                PartPose.offsetAndRotation(0F, -0.45F, -0.48F, 0F, 5.34F, 0F));
        p_lily_pad2.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(78, 60).mirror(false).addBox(-0.672F, -0.8F, -0.2F, 1.344F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(1.07F, -0.2F, 1.959F, -0.5F, 0.5F, 0F));
        p_lily_pad2.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(85, 60).mirror(false).addBox(-0.672F, -0.8F, -0.2F, 1.344F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(2.231F, -0.2F, 0.053F, -0.5F, 1.547F, 0F));
        p_lily_pad2.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(92, 60).mirror(false).addBox(-0.672F, -0.8F, -0.2F, 1.344F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(1.162F, -0.2F, -1.906F, -0.5F, 2.594F, 0F));
        p_lily_pad2.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(99, 60).mirror(false).addBox(-0.672F, -0.8F, -0.2F, 1.344F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-1.069F, -0.2F, -1.959F, -0.5F, 3.641F, 0F));
        p_lily_pad2.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(106, 60).mirror(false).addBox(-0.672F, -0.8F, -0.2F, 1.344F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-2.231F, -0.2F, -0.054F, -0.5F, 4.688F, 0F));
        p_lily_pad2.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(113, 60).mirror(false).addBox(-0.672F, -0.8F, -0.2F, 1.344F, 0.9F, 0.35F),
                PartPose.offsetAndRotation(-1.163F, -0.2F, 1.905F, -0.5F, 5.735F, 0F));
        PartDefinition p_d33 = p_deco.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(237, 42).mirror(false).addBox(-0.6F, -1.5F, -0.6F, 1.2F, 1.5F, 1.2F),
                PartPose.offsetAndRotation(-2.4F, -15.9F, 1.8F, 0.1F, 0.3F, 0.1F));
        p_d33.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(137, 52).mirror(false).addBox(-0.6F, -1.82F, -0.2F, 1.2F, 1.82F, 0.4F)
                        .texOffs(144, 52).mirror(false).addBox(-0.32F, -2.6F, -0.15F, 0.64F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(0F, 0F, 0.5F, -0.95F, 0F, 0F));
        p_d33.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(149, 52).mirror(false).addBox(-0.6F, -1.82F, -0.2F, 1.2F, 1.82F, 0.4F)
                        .texOffs(156, 52).mirror(false).addBox(-0.32F, -2.6F, -0.15F, 0.64F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(0.391F, 0F, 0.312F, -0.95F, 0.898F, 0F));
        p_d33.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(161, 52).mirror(false).addBox(-0.6F, -1.82F, -0.2F, 1.2F, 1.82F, 0.4F)
                        .texOffs(168, 52).mirror(false).addBox(-0.32F, -2.6F, -0.15F, 0.64F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(0.487F, 0F, -0.111F, -0.95F, 1.795F, 0F));
        p_d33.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(173, 52).mirror(false).addBox(-0.6F, -1.82F, -0.2F, 1.2F, 1.82F, 0.4F)
                        .texOffs(180, 52).mirror(false).addBox(-0.32F, -2.6F, -0.15F, 0.64F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(0.217F, 0F, -0.45F, -0.95F, 2.693F, 0F));
        p_d33.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(185, 52).mirror(false).addBox(-0.6F, -1.82F, -0.2F, 1.2F, 1.82F, 0.4F)
                        .texOffs(192, 52).mirror(false).addBox(-0.32F, -2.6F, -0.15F, 0.64F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(-0.217F, 0F, -0.45F, -0.95F, 3.59F, 0F));
        p_d33.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(197, 52).mirror(false).addBox(-0.6F, -1.82F, -0.2F, 1.2F, 1.82F, 0.4F)
                        .texOffs(204, 52).mirror(false).addBox(-0.32F, -2.6F, -0.15F, 0.64F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(-0.487F, 0F, -0.111F, -0.95F, 4.488F, 0F));
        p_d33.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(209, 52).mirror(false).addBox(-0.6F, -1.82F, -0.2F, 1.2F, 1.82F, 0.4F)
                        .texOffs(216, 52).mirror(false).addBox(-0.32F, -2.6F, -0.15F, 0.64F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(-0.391F, 0F, 0.312F, -0.95F, 5.386F, 0F));
        p_d33.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(221, 52).mirror(false).addBox(-0.6F, -1.54F, -0.2F, 1.2F, 1.54F, 0.4F)
                        .texOffs(120, 60).mirror(false).addBox(-0.32F, -2.2F, -0.15F, 0.64F, 0.88F, 0.35F),
                PartPose.offsetAndRotation(0.195F, 0F, 0.461F, -0.5F, 0.4F, 0F));
        p_d33.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(228, 52).mirror(false).addBox(-0.6F, -1.54F, -0.2F, 1.2F, 1.54F, 0.4F)
                        .texOffs(125, 60).mirror(false).addBox(-0.32F, -2.2F, -0.15F, 0.64F, 0.88F, 0.35F),
                PartPose.offsetAndRotation(0.496F, 0F, 0.062F, -0.5F, 1.447F, 0F));
        p_d33.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(235, 52).mirror(false).addBox(-0.6F, -1.54F, -0.2F, 1.2F, 1.54F, 0.4F)
                        .texOffs(130, 60).mirror(false).addBox(-0.32F, -2.2F, -0.15F, 0.64F, 0.88F, 0.35F),
                PartPose.offsetAndRotation(0.301F, 0F, -0.399F, -0.5F, 2.494F, 0F));
        p_d33.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(242, 52).mirror(false).addBox(-0.6F, -1.54F, -0.2F, 1.2F, 1.54F, 0.4F)
                        .texOffs(135, 60).mirror(false).addBox(-0.32F, -2.2F, -0.15F, 0.64F, 0.88F, 0.35F),
                PartPose.offsetAndRotation(-0.195F, 0F, -0.461F, -0.5F, 3.542F, 0F));
        p_d33.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(249, 52).mirror(false).addBox(-0.6F, -1.54F, -0.2F, 1.2F, 1.54F, 0.4F)
                        .texOffs(140, 60).mirror(false).addBox(-0.32F, -2.2F, -0.15F, 0.64F, 0.88F, 0.35F),
                PartPose.offsetAndRotation(-0.496F, 0F, -0.062F, -0.5F, 4.589F, 0F));
        p_d33.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(0, 56).mirror(false).addBox(-0.6F, -1.54F, -0.2F, 1.2F, 1.54F, 0.4F)
                        .texOffs(145, 60).mirror(false).addBox(-0.32F, -2.2F, -0.15F, 0.64F, 0.88F, 0.35F),
                PartPose.offsetAndRotation(-0.301F, 0F, 0.399F, -0.5F, 5.636F, 0F));
        PartDefinition p_reed_0 = p_deco.addOrReplaceChild("reed_0", CubeListBuilder.create()
                        .texOffs(126, 23).mirror(false).addBox(-0.35F, -4.95F, -0.35F, 0.7F, 4.95F, 0.7F),
                PartPose.offsetAndRotation(3.6F, -12.6F, -2.4F, 0.1F, 0F, 0.18F));
        p_reed_0.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(131, 23).mirror(false).addBox(-0.28F, -4.5F, -0.28F, 0.56F, 4.5F, 0.56F)
                        .texOffs(246, 42).mirror(false).addBox(-0.75F, -4.5F, -0.5F, 1.5F, 2.8F, 1F)
                        .texOffs(43, 36).mirror(false).addBox(-0.5F, -4.5F, -0.75F, 1F, 2.8F, 1.5F)
                        .texOffs(7, 56).mirror(false).addBox(-0.2F, -5.7F, -0.2F, 0.4F, 1.3F, 0.4F),
                PartPose.offsetAndRotation(0F, -4.86F, 0F, 0.06F, 0F, 0.08F));
        p_reed_0.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(136, 23).mirror(false).addBox(-0.45F, -4.32F, -0.15F, 0.9F, 4.32F, 0.3F)
                        .texOffs(50, 36).mirror(false).addBox(-0.261F, -6.75F, -0.096F, 0.522F, 3.105F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 0F, 0.12F));
        p_reed_0.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(55, 36).mirror(false).addBox(-0.45F, -3.629F, -0.15F, 0.9F, 3.629F, 0.3F)
                        .texOffs(0, 47).mirror(false).addBox(-0.261F, -5.67F, -0.096F, 0.522F, 2.608F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 2.1F, 0.12F));
        p_reed_0.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(5, 47).mirror(false).addBox(-0.45F, -2.938F, -0.15F, 0.9F, 2.938F, 0.3F)
                        .texOffs(10, 47).mirror(false).addBox(-0.261F, -4.59F, -0.096F, 0.522F, 2.111F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 4.2F, 0.12F));
        PartDefinition p_reed_1 = p_deco.addOrReplaceChild("reed_1", CubeListBuilder.create()
                        .texOffs(141, 23).mirror(false).addBox(-0.35F, -4.125F, -0.35F, 0.7F, 4.125F, 0.7F),
                PartPose.offsetAndRotation(4.8F, -12.6F, 0.4F, -0.1F, 0F, 0.35F));
        p_reed_1.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(60, 36).mirror(false).addBox(-0.28F, -3.75F, -0.28F, 0.56F, 3.75F, 0.56F),
                PartPose.offsetAndRotation(0F, -4.05F, 0F, 0.06F, 0F, 0.08F));
        p_reed_1.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(65, 36).mirror(false).addBox(-0.45F, -3.6F, -0.15F, 0.9F, 3.6F, 0.3F)
                        .texOffs(15, 47).mirror(false).addBox(-0.261F, -5.625F, -0.096F, 0.522F, 2.587F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 1F, 0.12F));
        p_reed_1.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(70, 36).mirror(false).addBox(-0.45F, -3.024F, -0.15F, 0.9F, 3.024F, 0.3F)
                        .texOffs(20, 47).mirror(false).addBox(-0.261F, -4.725F, -0.096F, 0.522F, 2.173F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 3.1F, 0.12F));
        p_reed_1.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(25, 47).mirror(false).addBox(-0.45F, -2.448F, -0.15F, 0.9F, 2.448F, 0.3F)
                        .texOffs(12, 56).mirror(false).addBox(-0.261F, -3.825F, -0.096F, 0.522F, 1.76F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 5.2F, 0.12F));
        PartDefinition p_reed_2 = p_deco.addOrReplaceChild("reed_2", CubeListBuilder.create()
                        .texOffs(146, 23).mirror(false).addBox(-0.35F, -4.4F, -0.35F, 0.7F, 4.4F, 0.7F),
                PartPose.offsetAndRotation(-4.6F, -12.6F, -2F, 0.12F, 0F, -0.25F));
        p_reed_2.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(75, 36).mirror(false).addBox(-0.28F, -4F, -0.28F, 0.56F, 4F, 0.56F)
                        .texOffs(30, 47).mirror(false).addBox(-0.75F, -4F, -0.5F, 1.5F, 2.8F, 1F)
                        .texOffs(80, 36).mirror(false).addBox(-0.5F, -4F, -0.75F, 1F, 2.8F, 1.5F)
                        .texOffs(17, 56).mirror(false).addBox(-0.2F, -5.2F, -0.2F, 0.4F, 1.3F, 0.4F),
                PartPose.offsetAndRotation(0F, -4.32F, 0F, 0.06F, 0F, 0.08F));
        p_reed_2.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(87, 36).mirror(false).addBox(-0.45F, -3.84F, -0.15F, 0.9F, 3.84F, 0.3F)
                        .texOffs(37, 47).mirror(false).addBox(-0.261F, -6F, -0.096F, 0.522F, 2.76F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 2F, 0.12F));
        p_reed_2.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(92, 36).mirror(false).addBox(-0.45F, -3.226F, -0.15F, 0.9F, 3.226F, 0.3F)
                        .texOffs(42, 47).mirror(false).addBox(-0.261F, -5.04F, -0.096F, 0.522F, 2.318F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 4.1F, 0.12F));
        p_reed_2.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(47, 47).mirror(false).addBox(-0.45F, -2.611F, -0.15F, 0.9F, 2.611F, 0.3F)
                        .texOffs(22, 56).mirror(false).addBox(-0.261F, -4.08F, -0.096F, 0.522F, 1.877F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 6.2F, 0.12F));
        PartDefinition p_reed_3 = p_deco.addOrReplaceChild("reed_3", CubeListBuilder.create()
                        .texOffs(97, 36).mirror(false).addBox(-0.35F, -3.3F, -0.35F, 0.7F, 3.3F, 0.7F),
                PartPose.offsetAndRotation(2.8F, -10.8F, -4.4F, 0.3F, 0F, 0.1F));
        p_reed_3.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(52, 47).mirror(false).addBox(-0.28F, -3F, -0.28F, 0.56F, 3F, 0.56F)
                        .texOffs(57, 47).mirror(false).addBox(-0.75F, -3F, -0.5F, 1.5F, 2.8F, 1F)
                        .texOffs(102, 36).mirror(false).addBox(-0.5F, -3F, -0.75F, 1F, 2.8F, 1.5F)
                        .texOffs(27, 56).mirror(false).addBox(-0.2F, -4.2F, -0.2F, 0.4F, 1.3F, 0.4F),
                PartPose.offsetAndRotation(0F, -3.24F, 0F, 0.06F, 0F, 0.08F));
        p_reed_3.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(64, 47).mirror(false).addBox(-0.45F, -2.88F, -0.15F, 0.9F, 2.88F, 0.3F)
                        .texOffs(69, 47).mirror(false).addBox(-0.261F, -4.5F, -0.096F, 0.522F, 2.07F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 3F, 0.12F));
        p_reed_3.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(74, 47).mirror(false).addBox(-0.45F, -2.419F, -0.15F, 0.9F, 2.419F, 0.3F)
                        .texOffs(32, 56).mirror(false).addBox(-0.261F, -3.78F, -0.096F, 0.522F, 1.739F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 5.1F, 0.12F));
        p_reed_3.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(37, 56).mirror(false).addBox(-0.45F, -1.958F, -0.15F, 0.9F, 1.958F, 0.3F)
                        .texOffs(42, 56).mirror(false).addBox(-0.261F, -3.06F, -0.096F, 0.522F, 1.408F, 0.192F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 7.2F, 0.12F));
        p_deco.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(150, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(157, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-0.983F, -11.95F, 5.634F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(162, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(169, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(2.307F, -13.75F, 4.529F, 0F, 1F, 0F));
        p_deco.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(174, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(181, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(4.152F, -11.95F, 4.014F, 0F, 2F, 0F));
        p_deco.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(186, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(193, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(6.111F, -11.95F, 1.498F, 0F, 3F, 0F));
        p_deco.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(198, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(205, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(5.874F, -11.95F, -0.083F, 0F, 4F, 0F));
        p_deco.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(210, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(217, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(4.171F, -13.75F, -2.703F, 0F, 5F, 0F));
        p_deco.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(222, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(229, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(3.301F, -11.95F, -4.326F, 0F, 6F, 0F));
        p_deco.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(234, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(241, 60).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(2.523F, -9.75F, -6.353F, 0F, 7F, 0F));
        p_deco.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(246, 60).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(0, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(0.615F, -11.95F, -6.162F, 0F, 8F, 0F));
        p_deco.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(5, 63).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(12, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-2.836F, -9.75F, -6.244F, 0F, 9F, 0F));
        p_deco.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(17, 63).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(24, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-3.518F, -11.95F, -5.084F, 0F, 10F, 0F));
        p_deco.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(29, 63).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(36, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-4.779F, -13.75F, -1.285F, 0F, 11F, 0F));
        p_deco.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(41, 63).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(48, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-6.294F, -11.95F, 0.782F, 0F, 12F, 0F));
        p_deco.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(53, 63).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(60, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-5.714F, -11.95F, 2.576F, 0F, 13F, 0F));
        p_deco.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(65, 63).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(72, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-3.548F, -13.75F, 3.654F, 0F, 14F, 0F));
        p_deco.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(77, 63).mirror(false).addBox(-0.7F, -0.15F, -0.5F, 1.4F, 0.35F, 1F)
                        .texOffs(84, 63).mirror(false).addBox(-0.1F, -0.2F, 0.2F, 0.9F, 0.35F, 0.9F),
                PartPose.offsetAndRotation(-2.479F, -11.95F, 5.157F, 0F, 15F, 0F));
        p_deco.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(79, 47).mirror(false).addBox(-0.686F, 0F, -0.25F, 1.372F, 2.196F, 0.5F)
                        .texOffs(47, 56).mirror(false).addBox(-0.398F, 1.853F, -0.16F, 0.796F, 1.579F, 0.32F),
                PartPose.offsetAndRotation(0.105F, -9.4F, 7.499F, 0.06F, 0.014F, 0F));
        p_deco.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(109, 36).mirror(false).addBox(-0.743F, 0F, -0.25F, 1.485F, 3.402F, 0.5F)
                        .texOffs(86, 47).mirror(false).addBox(-0.431F, 2.87F, -0.16F, 0.862F, 2.445F, 0.32F),
                PartPose.offsetAndRotation(2.778F, -9.4F, 6.967F, 0.06F, 0.379F, 0F));
        p_deco.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(91, 47).mirror(false).addBox(-0.738F, 0F, -0.25F, 1.476F, 2.678F, 0.5F)
                        .texOffs(52, 56).mirror(false).addBox(-0.428F, 2.26F, -0.16F, 0.856F, 1.925F, 0.32F),
                PartPose.offsetAndRotation(5.736F, -6.8F, 5.719F, 0.06F, 0.787F, 0F));
        p_deco.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(98, 47).mirror(false).addBox(-0.505F, 0F, -0.25F, 1.011F, 2.258F, 0.5F)
                        .texOffs(57, 56).mirror(false).addBox(-0.293F, 1.905F, -0.16F, 0.586F, 1.623F, 0.32F),
                PartPose.offsetAndRotation(6.454F, -9.4F, 3.821F, 0.06F, 1.036F, 0F));
        p_deco.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(116, 36).mirror(false).addBox(-0.66F, 0F, -0.25F, 1.32F, 3.315F, 0.5F)
                        .texOffs(105, 47).mirror(false).addBox(-0.383F, 2.797F, -0.16F, 0.766F, 2.383F, 0.32F),
                PartPose.offsetAndRotation(7.385F, -9.4F, 1.308F, 0.06F, 1.395F, 0F));
        p_deco.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(110, 47).mirror(false).addBox(-0.725F, 0F, -0.25F, 1.45F, 2.731F, 0.5F)
                        .texOffs(62, 56).mirror(false).addBox(-0.42F, 2.304F, -0.16F, 0.841F, 1.963F, 0.32F),
                PartPose.offsetAndRotation(7.922F, -6.8F, -1.688F, 0.06F, 1.781F, 0F));
        p_deco.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(117, 47).mirror(false).addBox(-0.703F, 0F, -0.25F, 1.405F, 2.277F, 0.5F)
                        .texOffs(67, 56).mirror(false).addBox(-0.408F, 1.921F, -0.16F, 0.815F, 1.637F, 0.32F),
                PartPose.offsetAndRotation(6.355F, -9.4F, -3.983F, 0.06F, 2.131F, 0F));
        p_deco.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(72, 56).mirror(false).addBox(-0.747F, 0F, -0.25F, 1.493F, 1.791F, 0.5F)
                        .texOffs(79, 56).mirror(false).addBox(-0.433F, 1.511F, -0.16F, 0.866F, 1.287F, 0.32F),
                PartPose.offsetAndRotation(4.361F, -9.4F, -6.101F, 0.06F, 2.521F, 0F));
        p_deco.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(124, 47).mirror(false).addBox(-0.669F, 0F, -0.25F, 1.339F, 2.649F, 0.5F)
                        .texOffs(84, 56).mirror(false).addBox(-0.388F, 2.235F, -0.16F, 0.776F, 1.904F, 0.32F),
                PartPose.offsetAndRotation(2.974F, -6.8F, -7.534F, 0.06F, 2.766F, 0F));
        p_deco.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(131, 47).mirror(false).addBox(-0.584F, 0F, -0.25F, 1.167F, 2.248F, 0.5F)
                        .texOffs(89, 56).mirror(false).addBox(-0.339F, 1.897F, -0.16F, 0.677F, 1.616F, 0.32F),
                PartPose.offsetAndRotation(0.291F, -6.8F, -8.095F, 0.06F, 3.106F, 0F));
        p_deco.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(123, 36).mirror(false).addBox(-0.641F, 0F, -0.25F, 1.281F, 3.352F, 0.5F)
                        .texOffs(138, 47).mirror(false).addBox(-0.372F, 2.828F, -0.16F, 0.743F, 2.409F, 0.32F),
                PartPose.offsetAndRotation(-2.415F, -9.4F, -7.1F, 0.06F, 3.47F, 0F));
        p_deco.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(94, 56).mirror(false).addBox(-0.422F, 0F, -0.25F, 0.844F, 1.843F, 0.5F)
                        .texOffs(99, 56).mirror(false).addBox(-0.245F, 1.555F, -0.16F, 0.49F, 1.325F, 0.32F),
                PartPose.offsetAndRotation(-4.664F, -9.4F, -5.874F, 0.06F, 3.813F, 0F));
        p_deco.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(143, 47).mirror(false).addBox(-0.42F, 0F, -0.25F, 0.84F, 2.193F, 0.5F)
                        .texOffs(104, 56).mirror(false).addBox(-0.244F, 1.85F, -0.16F, 0.487F, 1.576F, 0.32F),
                PartPose.offsetAndRotation(-6.714F, -9.4F, -3.343F, 0.06F, 4.25F, 0F));
        p_deco.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(148, 47).mirror(false).addBox(-0.637F, 0F, -0.25F, 1.274F, 2.41F, 0.5F)
                        .texOffs(109, 56).mirror(false).addBox(-0.369F, 2.033F, -0.16F, 0.739F, 1.732F, 0.32F),
                PartPose.offsetAndRotation(-7.296F, -9.4F, -1.739F, 0.06F, 4.478F, 0F));
        p_deco.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(155, 47).mirror(false).addBox(-0.606F, 0F, -0.25F, 1.213F, 2.536F, 0.5F)
                        .texOffs(114, 56).mirror(false).addBox(-0.352F, 2.14F, -0.16F, 0.703F, 1.823F, 0.32F),
                PartPose.offsetAndRotation(-7.948F, -6.8F, 1.562F, 0.06F, 4.906F, 0F));
        p_deco.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(162, 47).mirror(false).addBox(-0.425F, 0F, -0.25F, 0.849F, 2.588F, 0.5F)
                        .texOffs(119, 56).mirror(false).addBox(-0.246F, 2.183F, -0.16F, 0.493F, 1.86F, 0.32F),
                PartPose.offsetAndRotation(-6.704F, -6.8F, 4.545F, 0.06F, 5.308F, 0F));
        p_deco.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(130, 36).mirror(false).addBox(-0.439F, 0F, -0.25F, 0.878F, 3.34F, 0.5F)
                        .texOffs(167, 47).mirror(false).addBox(-0.255F, 2.818F, -0.16F, 0.509F, 2.4F, 0.32F),
                PartPose.offsetAndRotation(-5.355F, -6.8F, 6.077F, 0.06F, 5.561F, 0F));
        p_deco.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(135, 36).mirror(false).addBox(-0.653F, 0F, -0.25F, 1.306F, 3.339F, 0.5F)
                        .texOffs(172, 47).mirror(false).addBox(-0.379F, 2.818F, -0.16F, 0.758F, 2.4F, 0.32F),
                PartPose.offsetAndRotation(-3.495F, -6.8F, 7.307F, 0.06F, 5.837F, 0F));
        p_deco.addOrReplaceChild("bone", CubeListBuilder.create()
                        .texOffs(48, 13).mirror(false).addBox(-0.6F, -3F, -0.6F, 1.2F, 6F, 1.2F)
                        .texOffs(177, 47).mirror(false).addBox(0F, -3.6F, -0.8F, 1.2F, 1.4F, 1.6F)
                        .texOffs(186, 47).mirror().addBox(-1.2F, -3.6F, -0.8F, 1.2F, 1.4F, 1.6F)
                        .texOffs(195, 47).mirror(false).addBox(0F, 2.4F, -0.8F, 1.2F, 1.4F, 1.6F)
                        .texOffs(204, 47).mirror().addBox(-1.2F, 2.4F, -0.8F, 1.2F, 1.4F, 1.6F),
                PartPose.offsetAndRotation(1F, -5F, -1F, 0.3F, 0.6F, 0.9F));
        PartDefinition p_d97 = p_deco.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(213, 47).mirror(false).addBox(-0.35F, -2.4F, -0.35F, 0.7F, 2.4F, 0.7F),
                PartPose.offsetAndRotation(-3F, -3F, 3.4F, 0.3F, 0F, 0.5F));
        p_d97.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(124, 56).mirror(false).addBox(-0.3F, -2F, -0.3F, 0.6F, 2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.3F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d99 = p_deco.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(218, 47).mirror(false).addBox(-0.35F, -2.4F, -0.35F, 0.7F, 2.4F, 0.7F),
                PartPose.offsetAndRotation(-1.4F, -4F, 3.4F, 0.3F, 0.3F, 0.5F));
        p_d99.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(129, 56).mirror(false).addBox(-0.3F, -2F, -0.3F, 0.6F, 2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.3F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_d101 = p_deco.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(223, 47).mirror(false).addBox(-0.35F, -2.4F, -0.35F, 0.7F, 2.4F, 0.7F),
                PartPose.offsetAndRotation(0.2F, -5F, 3.4F, 0.3F, 0.6F, 0.5F));
        p_d101.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(134, 56).mirror(false).addBox(-0.3F, -2F, -0.3F, 0.6F, 2F, 0.6F),
                PartPose.offsetAndRotation(0F, -2.3F, 0F, -0.7F, 0F, 0F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(57, 13).mirror(false).addBox(-1.7F, -2F, -1.7F, 3.4F, 4F, 3.4F)
                        .texOffs(0, 13).mirror(false).addBox(-1.1F, -2.8F, -1.1F, 2.2F, 5.6F, 2.2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(142, 36).mirror(false).addBox(-0.7F, -1.7F, -0.3F, 1.4F, 3.2F, 0.8F),
                PartPose.offsetAndRotation(0F, -0.4F, 1.7F, 0.22F, 0F, 0F));
        p_core.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(139, 56).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 1.9F, 0.5F),
                PartPose.offsetAndRotation(0F, 2.2F, 0.9F, 0.45F, 0F, 0F));
        p_core.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(149, 36).mirror(false).addBox(-0.7F, -1.7F, -0.3F, 1.4F, 3.2F, 0.8F),
                PartPose.offsetAndRotation(1.472F, -0.4F, 0.85F, 0.22F, 1.047F, 0F));
        p_core.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(144, 56).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 1.9F, 0.5F),
                PartPose.offsetAndRotation(0.779F, 2.2F, 0.45F, 0.45F, 1.047F, 0F));
        p_core.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(156, 36).mirror(false).addBox(-0.7F, -1.7F, -0.3F, 1.4F, 3.2F, 0.8F),
                PartPose.offsetAndRotation(1.472F, -0.4F, -0.85F, 0.22F, 2.094F, 0F));
        p_core.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(149, 56).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 1.9F, 0.5F),
                PartPose.offsetAndRotation(0.779F, 2.2F, -0.45F, 0.45F, 2.094F, 0F));
        p_core.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(163, 36).mirror(false).addBox(-0.7F, -1.7F, -0.3F, 1.4F, 3.2F, 0.8F),
                PartPose.offsetAndRotation(0F, -0.4F, -1.7F, 0.22F, 3.142F, 0F));
        p_core.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(154, 56).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 1.9F, 0.5F),
                PartPose.offsetAndRotation(0F, 2.2F, -0.9F, 0.45F, 3.142F, 0F));
        p_core.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(170, 36).mirror(false).addBox(-0.7F, -1.7F, -0.3F, 1.4F, 3.2F, 0.8F),
                PartPose.offsetAndRotation(-1.472F, -0.4F, -0.85F, 0.22F, 4.189F, 0F));
        p_core.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(159, 56).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 1.9F, 0.5F),
                PartPose.offsetAndRotation(-0.779F, 2.2F, -0.45F, 0.45F, 4.189F, 0F));
        p_core.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(177, 36).mirror(false).addBox(-0.7F, -1.7F, -0.3F, 1.4F, 3.2F, 0.8F),
                PartPose.offsetAndRotation(-1.472F, -0.4F, 0.85F, 0.22F, 5.236F, 0F));
        p_core.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(164, 56).mirror(false).addBox(-0.25F, 0F, -0.25F, 0.5F, 1.9F, 0.5F),
                PartPose.offsetAndRotation(-0.779F, 2.2F, 0.45F, 0.45F, 5.236F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END bog_slime
    }

    public static LayerDefinition createRimeLayer() {
        // GENERATED-START rime_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-8.6F, -1.6F, -4.3F, 17.2F, 1.6F, 8.6F)
                        .texOffs(185, 22).mirror(false).addBox(-7.396F, -1.6F, -6.88F, 14.792F, 1.6F, 2.58F)
                        .texOffs(0, 29).mirror(false).addBox(-7.396F, -1.6F, 4.3F, 14.792F, 1.6F, 2.58F)
                        .texOffs(180, 35).mirror(false).addBox(-4.816F, -1.6F, -8.6F, 9.632F, 1.6F, 1.72F)
                        .texOffs(205, 35).mirror(false).addBox(-4.816F, -1.6F, 6.88F, 9.632F, 1.6F, 1.72F)
                        .texOffs(0, 0).mirror(false).addBox(-8.4F, -4F, -4.2F, 16.8F, 2.4F, 8.4F)
                        .texOffs(95, 13).mirror(false).addBox(-7.224F, -4F, -6.72F, 14.448F, 2.4F, 2.52F)
                        .texOffs(132, 13).mirror(false).addBox(-7.224F, -4F, 4.2F, 14.448F, 2.4F, 2.52F)
                        .texOffs(37, 29).mirror(false).addBox(-4.704F, -4F, -8.4F, 9.408F, 2.4F, 1.68F)
                        .texOffs(62, 29).mirror(false).addBox(-4.704F, -4F, 6.72F, 9.408F, 2.4F, 1.68F)
                        .texOffs(108, 0).mirror(false).addBox(-8F, -7F, -4F, 16F, 3F, 8F)
                        .texOffs(169, 13).mirror(false).addBox(-6.88F, -7F, -6.4F, 13.76F, 3F, 2.4F)
                        .texOffs(204, 13).mirror(false).addBox(-6.88F, -7F, 4F, 13.76F, 3F, 2.4F)
                        .texOffs(87, 29).mirror(false).addBox(-4.48F, -7F, -8F, 8.96F, 3F, 1.6F)
                        .texOffs(110, 29).mirror(false).addBox(-4.48F, -7F, 6.4F, 8.96F, 3F, 1.6F)
                        .texOffs(157, 0).mirror(false).addBox(-7.3F, -9.6F, -3.65F, 14.6F, 2.6F, 7.3F)
                        .texOffs(0, 22).mirror(false).addBox(-6.278F, -9.6F, -5.84F, 12.556F, 2.6F, 2.19F)
                        .texOffs(33, 22).mirror(false).addBox(-6.278F, -9.6F, 3.65F, 12.556F, 2.6F, 2.19F)
                        .texOffs(133, 29).mirror(false).addBox(-4.088F, -9.6F, -7.3F, 8.176F, 2.6F, 1.46F)
                        .texOffs(156, 29).mirror(false).addBox(-4.088F, -9.6F, 5.84F, 8.176F, 2.6F, 1.46F)
                        .texOffs(204, 0).mirror(false).addBox(-6.4F, -11.8F, -3.2F, 12.8F, 2.2F, 6.4F)
                        .texOffs(179, 29).mirror(false).addBox(-5.504F, -11.8F, -5.12F, 11.008F, 2.2F, 1.92F)
                        .texOffs(208, 29).mirror(false).addBox(-5.504F, -11.8F, 3.2F, 11.008F, 2.2F, 1.92F)
                        .texOffs(0, 35).mirror(false).addBox(-3.584F, -11.8F, -6.4F, 7.168F, 2.2F, 1.28F)
                        .texOffs(21, 35).mirror(false).addBox(-3.584F, -11.8F, 5.12F, 7.168F, 2.2F, 1.28F)
                        .texOffs(0, 13).mirror(false).addBox(-5.2F, -13.6F, -2.6F, 10.4F, 1.8F, 5.2F)
                        .texOffs(230, 35).mirror(false).addBox(-4.472F, -13.6F, -4.16F, 8.944F, 1.8F, 1.56F)
                        .texOffs(0, 41).mirror(false).addBox(-4.472F, -13.6F, 2.6F, 8.944F, 1.8F, 1.56F)
                        .texOffs(23, 41).mirror(false).addBox(-2.912F, -13.6F, -5.2F, 5.824F, 1.8F, 1.04F)
                        .texOffs(40, 41).mirror(false).addBox(-2.912F, -13.6F, 4.16F, 5.824F, 1.8F, 1.04F)
                        .texOffs(66, 22).mirror(false).addBox(-3.9F, -15F, -1.95F, 7.8F, 1.4F, 3.9F)
                        .texOffs(57, 41).mirror(false).addBox(-3.354F, -15F, -3.12F, 6.708F, 1.4F, 1.17F)
                        .texOffs(76, 41).mirror(false).addBox(-3.354F, -15F, 1.95F, 6.708F, 1.4F, 1.17F)
                        .texOffs(234, 46).mirror(false).addBox(-2.184F, -15F, -3.9F, 4.368F, 1.4F, 0.78F)
                        .texOffs(0, 51).mirror(false).addBox(-2.184F, -15F, 3.12F, 4.368F, 1.4F, 0.78F)
                        .texOffs(95, 41).mirror(false).addBox(-2.4F, -16F, -1.2F, 4.8F, 1F, 2.4F)
                        .texOffs(128, 59).mirror(false).addBox(-2.064F, -16F, -1.92F, 4.128F, 1F, 0.72F)
                        .texOffs(141, 59).mirror(false).addBox(-2.064F, -16F, 1.2F, 4.128F, 1F, 0.72F)
                        .texOffs(154, 59).mirror(false).addBox(-1.344F, -16F, -2.4F, 2.688F, 1F, 0.48F)
                        .texOffs(163, 59).mirror(false).addBox(-1.344F, -16F, 1.92F, 2.688F, 1F, 0.48F)
                        .texOffs(61, 13).mirror(false).addBox(8.6F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(13, 51).mirror(false).addBox(-2.6F, -0.9F, 8.6F, 5.2F, 0.9F, 1.4F)
                        .texOffs(78, 13).mirror(false).addBox(-10F, -0.9F, -2.6F, 1.4F, 0.9F, 5.2F)
                        .texOffs(30, 51).mirror(false).addBox(-2.6F, -0.9F, -10F, 5.2F, 0.9F, 1.4F)
                        .texOffs(112, 41).mirror(false).addBox(10F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(172, 59).mirror(false).addBox(-1.4F, -0.9F, 10F, 2.8F, 0.9F, 0.9F)
                        .texOffs(121, 41).mirror(false).addBox(-10.9F, -0.9F, -1.4F, 0.9F, 0.9F, 2.8F)
                        .texOffs(181, 59).mirror(false).addBox(-1.4F, -0.9F, -10.9F, 2.8F, 0.9F, 0.9F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_d0 = p_deco.addOrReplaceChild("d0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.4F, -14.8F, 0.2F, 0F, -2.034F, 0F));
        PartDefinition p_d1 = p_d0.addOrReplaceChild("d1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.045F, 0F, 0F));
        p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(35, 13).mirror(false).addBox(-1F, -4.712F, -1F, 2F, 5.016F, 2F)
                        .texOffs(42, 35).mirror(false).addBox(-0.72F, -6.536F, -0.72F, 1.44F, 2.28F, 1.44F)
                        .texOffs(47, 51).mirror(false).addBox(-0.36F, -7.6F, -0.36F, 0.72F, 1.52F, 0.72F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d1.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(51, 35).mirror(false).addBox(-0.592F, -2.804F, -0.592F, 1.183F, 2.985F, 1.183F)
                        .texOffs(52, 51).mirror(false).addBox(-0.426F, -3.89F, -0.426F, 0.852F, 1.357F, 0.852F)
                        .texOffs(190, 59).mirror(false).addBox(-0.213F, -4.523F, -0.213F, 0.426F, 0.905F, 0.426F),
                PartPose.offsetAndRotation(-0.078F, 0F, 1.097F, -0.499F, -0.021F, -0.036F));
        p_d1.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(91, 22).mirror(false).addBox(-0.723F, -3.218F, -0.723F, 1.445F, 3.425F, 1.445F)
                        .texOffs(130, 41).mirror(false).addBox(-0.52F, -4.463F, -0.52F, 1.04F, 1.557F, 1.04F)
                        .texOffs(57, 51).mirror(false).addBox(-0.26F, -5.19F, -0.26F, 0.52F, 1.038F, 0.52F),
                PartPose.offsetAndRotation(1.059F, 0F, 0.299F, -0.136F, 0.389F, 0.481F));
        p_d1.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(100, 22).mirror(false).addBox(-0.733F, -2.986F, -0.733F, 1.466F, 3.179F, 1.466F)
                        .texOffs(139, 41).mirror(false).addBox(-0.528F, -4.142F, -0.528F, 1.055F, 1.445F, 1.055F)
                        .texOffs(195, 59).mirror(false).addBox(-0.264F, -4.816F, -0.264F, 0.528F, 0.963F, 0.528F),
                PartPose.offsetAndRotation(0.935F, 0F, -0.58F, 0.264F, 0.638F, 0.425F));
        p_d1.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(109, 22).mirror(false).addBox(-0.715F, -3.46F, -0.715F, 1.431F, 3.683F, 1.431F)
                        .texOffs(148, 41).mirror(false).addBox(-0.515F, -4.799F, -0.515F, 1.03F, 1.674F, 1.03F)
                        .texOffs(62, 51).mirror(false).addBox(-0.258F, -5.58F, -0.258F, 0.515F, 1.116F, 0.515F),
                PartPose.offsetAndRotation(-0.05F, 0F, -1.099F, 0.499F, 0.956F, -0.023F));
        p_d1.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(118, 22).mirror(false).addBox(-0.589F, -3.053F, -0.589F, 1.178F, 3.25F, 1.178F)
                        .texOffs(67, 51).mirror(false).addBox(-0.424F, -4.234F, -0.424F, 0.848F, 1.477F, 0.848F)
                        .texOffs(200, 59).mirror(false).addBox(-0.212F, -4.924F, -0.212F, 0.424F, 0.985F, 0.424F),
                PartPose.offsetAndRotation(-1.044F, 0F, -0.346F, 0.157F, 1.318F, -0.475F));
        p_d1.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(127, 22).mirror(false).addBox(-0.592F, -3.39F, -0.592F, 1.184F, 3.609F, 1.184F)
                        .texOffs(72, 51).mirror(false).addBox(-0.426F, -4.703F, -0.426F, 0.852F, 1.641F, 0.852F)
                        .texOffs(77, 51).mirror(false).addBox(-0.213F, -5.468F, -0.213F, 0.426F, 1.094F, 0.426F),
                PartPose.offsetAndRotation(-1.046F, 0F, 0.339F, -0.154F, 1.508F, -0.476F));
        PartDefinition p_d9 = p_deco.addOrReplaceChild("d9", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4F, -12.4F, 2F, 0F, 2.034F, 0F));
        PartDefinition p_d10 = p_d9.addOrReplaceChild("d10", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.447F, 0F, 0F));
        p_d10.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(136, 22).mirror(false).addBox(-0.85F, -3.472F, -0.85F, 1.7F, 3.696F, 1.7F)
                        .texOffs(157, 41).mirror(false).addBox(-0.612F, -4.816F, -0.612F, 1.224F, 1.68F, 1.224F)
                        .texOffs(82, 51).mirror(false).addBox(-0.306F, -5.6F, -0.306F, 0.612F, 1.12F, 0.612F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d10.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(60, 35).mirror(false).addBox(-0.526F, -1.992F, -0.526F, 1.052F, 2.121F, 1.052F)
                        .texOffs(205, 59).mirror(false).addBox(-0.379F, -2.763F, -0.379F, 0.757F, 0.964F, 0.757F)
                        .texOffs(210, 59).mirror(false).addBox(-0.189F, -3.213F, -0.189F, 0.379F, 0.643F, 0.379F),
                PartPose.offsetAndRotation(0.078F, 0F, 0.932F, -0.548F, 0.025F, 0.046F));
        p_d10.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(69, 35).mirror(false).addBox(-0.611F, -2.574F, -0.611F, 1.223F, 2.74F, 1.223F)
                        .texOffs(87, 51).mirror(false).addBox(-0.44F, -3.571F, -0.44F, 0.88F, 1.246F, 0.88F)
                        .texOffs(215, 59).mirror(false).addBox(-0.22F, -4.152F, -0.22F, 0.44F, 0.83F, 0.44F),
                PartPose.offsetAndRotation(0.922F, 0F, 0.155F, -0.091F, 0.421F, 0.542F));
        p_d10.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(78, 35).mirror(false).addBox(-0.557F, -2.043F, -0.557F, 1.114F, 2.175F, 1.114F)
                        .texOffs(220, 59).mirror(false).addBox(-0.401F, -2.833F, -0.401F, 0.802F, 0.988F, 0.802F)
                        .texOffs(225, 59).mirror(false).addBox(-0.201F, -3.295F, -0.201F, 0.401F, 0.659F, 0.401F),
                PartPose.offsetAndRotation(-0.218F, 0F, -0.909F, 0.535F, 1.013F, -0.128F));
        p_d10.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(87, 35).mirror(false).addBox(-0.575F, -2.151F, -0.575F, 1.15F, 2.289F, 1.15F)
                        .texOffs(92, 51).mirror(false).addBox(-0.414F, -2.983F, -0.414F, 0.828F, 1.041F, 0.828F)
                        .texOffs(230, 59).mirror(false).addBox(-0.207F, -3.469F, -0.207F, 0.414F, 0.694F, 0.414F),
                PartPose.offsetAndRotation(-0.898F, 0F, -0.26F, 0.153F, 1.329F, -0.528F));
        PartDefinition p_d16 = p_deco.addOrReplaceChild("d16", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4F, -12.4F, -2.6F, 0F, -0.994F, 0F));
        PartDefinition p_d17 = p_d16.addOrReplaceChild("d17", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.477F, 0F, 0F));
        p_d17.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(145, 22).mirror(false).addBox(-0.85F, -3.596F, -0.85F, 1.7F, 3.828F, 1.7F)
                        .texOffs(166, 41).mirror(false).addBox(-0.612F, -4.988F, -0.612F, 1.224F, 1.74F, 1.224F)
                        .texOffs(97, 51).mirror(false).addBox(-0.306F, -5.8F, -0.306F, 0.612F, 1.16F, 0.612F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d17.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(175, 41).mirror(false).addBox(-0.498F, -2.623F, -0.498F, 0.996F, 2.792F, 0.996F)
                        .texOffs(102, 51).mirror(false).addBox(-0.359F, -3.638F, -0.359F, 0.717F, 1.269F, 0.717F)
                        .texOffs(235, 59).mirror(false).addBox(-0.179F, -4.231F, -0.179F, 0.359F, 0.846F, 0.359F),
                PartPose.offsetAndRotation(-0.256F, 0F, 0.899F, -0.529F, -0.083F, -0.15F));
        p_d17.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(96, 35).mirror(false).addBox(-0.636F, -2.602F, -0.636F, 1.272F, 2.77F, 1.272F)
                        .texOffs(107, 51).mirror(false).addBox(-0.458F, -3.609F, -0.458F, 0.916F, 1.259F, 0.916F)
                        .texOffs(240, 59).mirror(false).addBox(-0.229F, -4.197F, -0.229F, 0.458F, 0.839F, 0.458F),
                PartPose.offsetAndRotation(0.935F, 0F, 0.021F, -0.012F, 0.464F, 0.55F));
        p_d17.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(180, 41).mirror(false).addBox(-0.472F, -2.454F, -0.472F, 0.943F, 2.612F, 0.943F)
                        .texOffs(112, 51).mirror(false).addBox(-0.34F, -3.404F, -0.34F, 0.679F, 1.187F, 0.679F)
                        .texOffs(245, 59).mirror(false).addBox(-0.17F, -3.958F, -0.17F, 0.34F, 0.792F, 0.34F),
                PartPose.offsetAndRotation(0.026F, 0F, -0.935F, 0.55F, 0.934F, 0.015F));
        p_d17.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(105, 35).mirror(false).addBox(-0.649F, -2.346F, -0.649F, 1.297F, 2.497F, 1.297F)
                        .texOffs(117, 51).mirror(false).addBox(-0.467F, -3.254F, -0.467F, 0.934F, 1.135F, 0.934F)
                        .texOffs(250, 59).mirror(false).addBox(-0.234F, -3.784F, -0.234F, 0.467F, 0.757F, 0.467F),
                PartPose.offsetAndRotation(-0.934F, 0F, -0.038F, 0.022F, 1.402F, -0.55F));
        PartDefinition p_d23 = p_deco.addOrReplaceChild("d23", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, -10.6F, 4.6F, 0F, -2.564F, 0F));
        PartDefinition p_d24 = p_d23.addOrReplaceChild("d24", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.549F, 0F, 0F));
        p_d24.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(154, 22).mirror(false).addBox(-0.75F, -2.976F, -0.75F, 1.5F, 3.168F, 1.5F)
                        .texOffs(185, 41).mirror(false).addBox(-0.54F, -4.128F, -0.54F, 1.08F, 1.44F, 1.08F)
                        .texOffs(0, 63).mirror(false).addBox(-0.27F, -4.8F, -0.27F, 0.54F, 0.96F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d24.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(114, 35).mirror(false).addBox(-0.574F, -2.111F, -0.574F, 1.148F, 2.248F, 1.148F)
                        .texOffs(122, 51).mirror(false).addBox(-0.413F, -2.929F, -0.413F, 0.827F, 1.022F, 0.827F)
                        .texOffs(5, 63).mirror(false).addBox(-0.207F, -3.405F, -0.207F, 0.413F, 0.681F, 0.413F),
                PartPose.offsetAndRotation(-0.045F, 0F, 0.824F, -0.549F, -0.016F, -0.03F));
        p_d24.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(194, 41).mirror(false).addBox(-0.418F, -1.899F, -0.418F, 0.836F, 2.022F, 0.836F)
                        .texOffs(10, 63).mirror(false).addBox(-0.301F, -2.634F, -0.301F, 0.602F, 0.919F, 0.602F)
                        .texOffs(15, 63).mirror(false).addBox(-0.15F, -3.063F, -0.15F, 0.301F, 0.613F, 0.301F),
                PartPose.offsetAndRotation(0.781F, 0F, -0.267F, 0.178F, 0.57F, 0.52F));
        p_d24.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(127, 51).mirror(false).addBox(-0.442F, -1.754F, -0.442F, 0.884F, 1.867F, 0.884F)
                        .texOffs(20, 63).mirror(false).addBox(-0.318F, -2.433F, -0.318F, 0.636F, 0.849F, 0.636F)
                        .texOffs(25, 63).mirror(false).addBox(-0.159F, -2.83F, -0.159F, 0.318F, 0.566F, 0.318F),
                PartPose.offsetAndRotation(-0.602F, 0F, -0.565F, 0.376F, 1.188F, -0.401F));
        PartDefinition p_d29 = p_deco.addOrReplaceChild("d29", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.4F, -10.6F, -4.2F, 0F, 0.681F, 0F));
        PartDefinition p_d30 = p_d29.addOrReplaceChild("d30", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.54F, 0F, 0F));
        p_d30.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(163, 22).mirror(false).addBox(-0.75F, -3.1F, -0.75F, 1.5F, 3.3F, 1.5F)
                        .texOffs(199, 41).mirror(false).addBox(-0.54F, -4.3F, -0.54F, 1.08F, 1.5F, 1.08F)
                        .texOffs(30, 63).mirror(false).addBox(-0.27F, -5F, -0.27F, 0.54F, 1F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.4F, 0F));
        p_d30.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(208, 41).mirror(false).addBox(-0.428F, -2.149F, -0.428F, 0.856F, 2.288F, 0.856F)
                        .texOffs(132, 51).mirror(false).addBox(-0.308F, -2.981F, -0.308F, 0.616F, 1.04F, 0.616F)
                        .texOffs(35, 63).mirror(false).addBox(-0.154F, -3.466F, -0.154F, 0.308F, 0.693F, 0.308F),
                PartPose.offsetAndRotation(-0.113F, 0F, 0.817F, -0.545F, -0.041F, -0.075F));
        p_d30.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(137, 51).mirror(false).addBox(-0.415F, -1.855F, -0.415F, 0.829F, 1.975F, 0.829F)
                        .texOffs(40, 63).mirror(false).addBox(-0.298F, -2.574F, -0.298F, 0.597F, 0.898F, 0.597F)
                        .texOffs(45, 63).mirror(false).addBox(-0.149F, -2.992F, -0.149F, 0.298F, 0.598F, 0.298F),
                PartPose.offsetAndRotation(0.751F, 0F, -0.342F, 0.228F, 0.599F, 0.501F));
        p_d30.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(213, 41).mirror(false).addBox(-0.471F, -1.887F, -0.471F, 0.942F, 2.009F, 0.942F)
                        .texOffs(50, 63).mirror(false).addBox(-0.339F, -2.618F, -0.339F, 0.678F, 0.913F, 0.678F)
                        .texOffs(55, 63).mirror(false).addBox(-0.169F, -3.044F, -0.169F, 0.339F, 0.609F, 0.339F),
                PartPose.offsetAndRotation(-0.655F, 0F, -0.501F, 0.334F, 1.218F, -0.437F));
        p_deco.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(142, 51).mirror(false).addBox(-0.45F, 0F, -0.4F, 0.9F, 1.777F, 0.8F)
                        .texOffs(147, 51).mirror(false).addBox(-0.261F, 1.5F, -0.256F, 0.522F, 1.278F, 0.512F),
                PartPose.offsetAndRotation(0.509F, -7F, 8.184F, 0F, 0.062F, 0F));
        p_deco.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(152, 51).mirror(false).addBox(-0.407F, 0F, -0.4F, 0.814F, 1.684F, 0.8F)
                        .texOffs(157, 51).mirror(false).addBox(-0.236F, 1.421F, -0.256F, 0.472F, 1.21F, 0.512F),
                PartPose.offsetAndRotation(2.978F, -7F, 7.64F, 0F, 0.372F, 0F));
        p_deco.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(162, 51).mirror(false).addBox(-0.587F, 0F, -0.4F, 1.174F, 1.065F, 0.8F)
                        .texOffs(60, 63).mirror(false).addBox(-0.34F, 0.899F, -0.256F, 0.681F, 0.766F, 0.512F),
                PartPose.offsetAndRotation(4.908F, -7F, 6.569F, 0F, 0.642F, 0F));
        p_deco.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(218, 41).mirror(false).addBox(-0.43F, 0F, -0.4F, 0.86F, 2.08F, 0.8F)
                        .texOffs(169, 51).mirror(false).addBox(-0.249F, 1.755F, -0.256F, 0.499F, 1.495F, 0.512F),
                PartPose.offsetAndRotation(6.286F, -7F, 5.266F, 0F, 0.874F, 0F));
        p_deco.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(223, 41).mirror(false).addBox(-0.384F, 0F, -0.4F, 0.768F, 2.201F, 0.8F)
                        .texOffs(174, 51).mirror(false).addBox(-0.223F, 1.857F, -0.256F, 0.445F, 1.582F, 0.512F),
                PartPose.offsetAndRotation(7.926F, -7F, 2.102F, 0F, 1.312F, 0F));
        p_deco.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(228, 41).mirror(false).addBox(-0.592F, 0F, -0.4F, 1.184F, 2.22F, 0.8F)
                        .texOffs(179, 51).mirror(false).addBox(-0.343F, 1.873F, -0.256F, 0.687F, 1.596F, 0.512F),
                PartPose.offsetAndRotation(8.2F, -7F, -0.036F, 0F, 1.575F, 0F));
        p_deco.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(184, 51).mirror(false).addBox(-0.594F, 0F, -0.4F, 1.187F, 1.637F, 0.8F)
                        .texOffs(191, 51).mirror(false).addBox(-0.344F, 1.381F, -0.256F, 0.689F, 1.176F, 0.512F),
                PartPose.offsetAndRotation(7.947F, -7F, -2.021F, 0F, 1.82F, 0F));
        p_deco.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(196, 51).mirror(false).addBox(-0.466F, 0F, -0.4F, 0.933F, 1.119F, 0.8F)
                        .texOffs(65, 63).mirror(false).addBox(-0.271F, 0.944F, -0.256F, 0.541F, 0.804F, 0.512F),
                PartPose.offsetAndRotation(6.889F, -7F, -4.448F, 0F, 2.144F, 0F));
        p_deco.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(201, 51).mirror(false).addBox(-0.486F, 0F, -0.4F, 0.972F, 1.164F, 0.8F)
                        .texOffs(70, 63).mirror(false).addBox(-0.282F, 0.982F, -0.256F, 0.564F, 0.837F, 0.512F),
                PartPose.offsetAndRotation(4.552F, -7F, -6.821F, 0F, 2.553F, 0F));
        p_deco.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(235, 41).mirror(false).addBox(-0.477F, 0F, -0.4F, 0.953F, 2.02F, 0.8F)
                        .texOffs(206, 51).mirror(false).addBox(-0.276F, 1.705F, -0.256F, 0.553F, 1.452F, 0.512F),
                PartPose.offsetAndRotation(2.873F, -7F, -7.68F, 0F, 2.784F, 0F));
        p_deco.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(211, 51).mirror(false).addBox(-0.377F, 0F, -0.4F, 0.753F, 1.478F, 0.8F)
                        .texOffs(216, 51).mirror(false).addBox(-0.218F, 1.247F, -0.256F, 0.437F, 1.062F, 0.512F),
                PartPose.offsetAndRotation(0.295F, -7F, -8.195F, 0F, 3.106F, 0F));
        p_deco.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(240, 41).mirror(false).addBox(-0.434F, 0F, -0.4F, 0.868F, 2.14F, 0.8F)
                        .texOffs(221, 51).mirror(false).addBox(-0.252F, 1.806F, -0.256F, 0.503F, 1.538F, 0.512F),
                PartPose.offsetAndRotation(-1.991F, -7F, -7.955F, 0F, 3.387F, 0F));
        p_deco.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(245, 41).mirror(false).addBox(-0.425F, 0F, -0.4F, 0.851F, 2.014F, 0.8F)
                        .texOffs(226, 51).mirror(false).addBox(-0.247F, 1.699F, -0.256F, 0.494F, 1.447F, 0.512F),
                PartPose.offsetAndRotation(-4.478F, -7F, -6.869F, 0F, 3.719F, 0F));
        p_deco.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(231, 51).mirror(false).addBox(-0.379F, 0F, -0.4F, 0.757F, 1.342F, 0.8F)
                        .texOffs(75, 63).mirror(false).addBox(-0.22F, 1.132F, -0.256F, 0.439F, 0.964F, 0.512F),
                PartPose.offsetAndRotation(-6.398F, -7F, -5.129F, 0F, 4.037F, 0F));
        p_deco.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(236, 51).mirror(false).addBox(-0.528F, 0F, -0.4F, 1.056F, 1.89F, 0.8F)
                        .texOffs(243, 51).mirror(false).addBox(-0.306F, 1.595F, -0.256F, 0.612F, 1.359F, 0.512F),
                PartPose.offsetAndRotation(-7.842F, -7F, -2.396F, 0F, 4.416F, 0F));
        p_deco.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(248, 51).mirror(false).addBox(-0.421F, 0F, -0.4F, 0.842F, 1.172F, 0.8F)
                        .texOffs(80, 63).mirror(false).addBox(-0.244F, 0.989F, -0.256F, 0.488F, 0.843F, 0.512F),
                PartPose.offsetAndRotation(-8.18F, -7F, -0.571F, 0F, 4.643F, 0F));
        p_deco.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(0, 55).mirror(false).addBox(-0.441F, 0F, -0.4F, 0.883F, 1.986F, 0.8F)
                        .texOffs(5, 55).mirror(false).addBox(-0.256F, 1.675F, -0.256F, 0.512F, 1.427F, 0.512F),
                PartPose.offsetAndRotation(-7.774F, -7F, 2.609F, 0F, 5.036F, 0F));
        p_deco.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(10, 55).mirror(false).addBox(-0.496F, 0F, -0.4F, 0.991F, 1.244F, 0.8F)
                        .texOffs(85, 63).mirror(false).addBox(-0.287F, 1.049F, -0.256F, 0.575F, 0.894F, 0.512F),
                PartPose.offsetAndRotation(-6.581F, -7F, 4.892F, 0F, 5.352F, 0F));
        p_deco.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(15, 55).mirror(false).addBox(-0.366F, 0F, -0.4F, 0.733F, 1.153F, 0.8F)
                        .texOffs(90, 63).mirror(false).addBox(-0.213F, 0.973F, -0.256F, 0.425F, 0.829F, 0.512F),
                PartPose.offsetAndRotation(-4.775F, -7F, 6.667F, 0F, 5.662F, 0F));
        p_deco.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(20, 55).mirror(false).addBox(-0.394F, 0F, -0.4F, 0.787F, 1.025F, 0.8F)
                        .texOffs(95, 63).mirror(false).addBox(-0.228F, 0.865F, -0.256F, 0.457F, 0.737F, 0.512F),
                PartPose.offsetAndRotation(-2.083F, -7F, 7.931F, 0F, 6.026F, 0F));
        p_deco.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(25, 55).mirror(false).addBox(-0.396F, 0F, -0.4F, 0.793F, 1.038F, 0.8F)
                        .texOffs(100, 63).mirror(false).addBox(-0.23F, 0.875F, -0.256F, 0.46F, 0.746F, 0.512F),
                PartPose.offsetAndRotation(0.256F, -9.6F, 7.396F, 0F, 0.035F, 0F));
        p_deco.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(105, 63).mirror(false).addBox(-0.585F, 0F, -0.4F, 1.17F, 0.789F, 0.8F)
                        .texOffs(112, 63).mirror(false).addBox(-0.339F, 0.666F, -0.256F, 0.679F, 0.567F, 0.512F),
                PartPose.offsetAndRotation(2.913F, -9.6F, 6.802F, 0F, 0.405F, 0F));
        p_deco.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(30, 55).mirror(false).addBox(-0.359F, 0F, -0.4F, 0.718F, 1.462F, 0.8F)
                        .texOffs(35, 55).mirror(false).addBox(-0.208F, 1.234F, -0.256F, 0.416F, 1.051F, 0.512F),
                PartPose.offsetAndRotation(5.356F, -9.6F, 5.106F, 0F, 0.809F, 0F));
        p_deco.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(40, 55).mirror(false).addBox(-0.371F, 0F, -0.4F, 0.743F, 1.119F, 0.8F)
                        .texOffs(117, 63).mirror(false).addBox(-0.215F, 0.944F, -0.256F, 0.431F, 0.804F, 0.512F),
                PartPose.offsetAndRotation(6.774F, -9.6F, 2.978F, 0F, 1.157F, 0F));
        p_deco.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(45, 55).mirror(false).addBox(-0.384F, 0F, -0.4F, 0.768F, 1.109F, 0.8F)
                        .texOffs(122, 63).mirror(false).addBox(-0.223F, 0.936F, -0.256F, 0.445F, 0.797F, 0.512F),
                PartPose.offsetAndRotation(7.398F, -9.6F, -0.178F, 0F, 1.595F, 0F));
        p_deco.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(50, 55).mirror(false).addBox(-0.555F, 0F, -0.4F, 1.11F, 1.42F, 0.8F)
                        .texOffs(57, 55).mirror(false).addBox(-0.322F, 1.198F, -0.256F, 0.644F, 1.021F, 0.512F),
                PartPose.offsetAndRotation(6.703F, -9.6F, -3.136F, 0F, 2.008F, 0F));
        p_deco.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(127, 63).mirror(false).addBox(-0.526F, 0F, -0.4F, 1.052F, 0.901F, 0.8F)
                        .texOffs(134, 63).mirror(false).addBox(-0.305F, 0.761F, -0.256F, 0.61F, 0.648F, 0.512F),
                PartPose.offsetAndRotation(5.257F, -9.6F, -5.208F, 0F, 2.352F, 0F));
        p_deco.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(139, 63).mirror(false).addBox(-0.428F, 0F, -0.4F, 0.856F, 0.886F, 0.8F)
                        .texOffs(144, 63).mirror(false).addBox(-0.248F, 0.748F, -0.256F, 0.496F, 0.637F, 0.512F),
                PartPose.offsetAndRotation(2.959F, -9.6F, -6.783F, 0F, 2.73F, 0F));
        p_deco.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(62, 55).mirror(false).addBox(-0.363F, 0F, -0.4F, 0.726F, 1.642F, 0.8F)
                        .texOffs(67, 55).mirror(false).addBox(-0.211F, 1.386F, -0.256F, 0.421F, 1.18F, 0.512F),
                PartPose.offsetAndRotation(0.543F, -9.6F, -7.38F, 0F, 3.068F, 0F));
        p_deco.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(72, 55).mirror(false).addBox(-0.43F, 0F, -0.4F, 0.86F, 1.356F, 0.8F)
                        .texOffs(149, 63).mirror(false).addBox(-0.249F, 1.144F, -0.256F, 0.499F, 0.975F, 0.512F),
                PartPose.offsetAndRotation(-2.697F, -9.6F, -6.891F, 0F, 3.515F, 0F));
        p_deco.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(77, 55).mirror(false).addBox(-0.574F, 0F, -0.4F, 1.149F, 1.585F, 0.8F)
                        .texOffs(84, 55).mirror(false).addBox(-0.333F, 1.337F, -0.256F, 0.666F, 1.139F, 0.512F),
                PartPose.offsetAndRotation(-5.417F, -9.6F, -5.041F, 0F, 3.963F, 0F));
        p_deco.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(89, 55).mirror(false).addBox(-0.412F, 0F, -0.4F, 0.824F, 1.117F, 0.8F)
                        .texOffs(154, 63).mirror(false).addBox(-0.239F, 0.942F, -0.256F, 0.478F, 0.803F, 0.512F),
                PartPose.offsetAndRotation(-6.619F, -9.6F, -3.309F, 0F, 4.249F, 0F));
        p_deco.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(159, 63).mirror(false).addBox(-0.489F, 0F, -0.4F, 0.978F, 0.984F, 0.8F)
                        .texOffs(164, 63).mirror(false).addBox(-0.284F, 0.83F, -0.256F, 0.567F, 0.707F, 0.512F),
                PartPose.offsetAndRotation(-7.396F, -9.6F, -0.229F, 0F, 4.681F, 0F));
        p_deco.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(94, 55).mirror(false).addBox(-0.432F, 0F, -0.4F, 0.864F, 1.569F, 0.8F)
                        .texOffs(99, 55).mirror(false).addBox(-0.251F, 1.324F, -0.256F, 0.501F, 1.128F, 0.512F),
                PartPose.offsetAndRotation(-6.642F, -9.6F, 3.262F, 0F, 5.169F, 0F));
        p_deco.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(104, 55).mirror(false).addBox(-0.515F, 0F, -0.4F, 1.031F, 1.012F, 0.8F)
                        .texOffs(169, 63).mirror(false).addBox(-0.299F, 0.854F, -0.256F, 0.598F, 0.727F, 0.512F),
                PartPose.offsetAndRotation(-4.864F, -9.6F, 5.577F, 0F, 5.566F, 0F));
        p_deco.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(111, 55).mirror(false).addBox(-0.599F, 0F, -0.4F, 1.197F, 1.595F, 0.8F)
                        .texOffs(118, 55).mirror(false).addBox(-0.347F, 1.346F, -0.256F, 0.694F, 1.146F, 0.512F),
                PartPose.offsetAndRotation(-3.309F, -9.6F, 6.619F, 0F, 5.82F, 0F));
        p_deco.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(0, 46).mirror(false).addBox(-0.521F, -1.872F, -0.521F, 1.043F, 1.992F, 1.043F)
                        .texOffs(174, 63).mirror(false).addBox(-0.375F, -2.596F, -0.375F, 0.751F, 0.906F, 0.751F)
                        .texOffs(179, 63).mirror(false).addBox(-0.188F, -3.019F, -0.188F, 0.375F, 0.604F, 0.375F),
                PartPose.offsetAndRotation(-0.017F, 0.2F, 8.4F, 0.95F, 0F, 0.002F));
        p_deco.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(123, 35).mirror(false).addBox(-0.653F, -2.088F, -0.653F, 1.306F, 2.223F, 1.306F)
                        .texOffs(123, 55).mirror(false).addBox(-0.47F, -2.896F, -0.47F, 0.94F, 1.01F, 0.94F)
                        .texOffs(184, 63).mirror(false).addBox(-0.235F, -3.368F, -0.235F, 0.47F, 0.674F, 0.47F),
                PartPose.offsetAndRotation(2.264F, 0.2F, 8.089F, 0.915F, 0F, -0.256F));
        p_deco.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(9, 46).mirror(false).addBox(-0.797F, -1.19F, -0.797F, 1.594F, 1.267F, 1.594F)
                        .texOffs(128, 55).mirror(false).addBox(-0.574F, -1.651F, -0.574F, 1.147F, 0.576F, 1.147F)
                        .texOffs(189, 63).mirror(false).addBox(-0.287F, -1.92F, -0.287F, 0.574F, 0.384F, 0.574F),
                PartPose.offsetAndRotation(5.487F, 0.2F, 6.36F, 0.719F, 0F, -0.621F));
        p_deco.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(18, 46).mirror(false).addBox(-0.712F, -1.827F, -0.712F, 1.424F, 1.945F, 1.424F)
                        .texOffs(137, 55).mirror(false).addBox(-0.512F, -2.534F, -0.512F, 1.025F, 0.884F, 1.025F)
                        .texOffs(194, 63).mirror(false).addBox(-0.256F, -2.947F, -0.256F, 0.512F, 0.589F, 0.512F),
                PartPose.offsetAndRotation(6.943F, 0.2F, 4.728F, 0.535F, 0F, -0.785F));
        p_deco.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(27, 46).mirror(false).addBox(-0.819F, -1.283F, -0.819F, 1.639F, 1.366F, 1.639F)
                        .texOffs(146, 55).mirror(false).addBox(-0.59F, -1.78F, -0.59F, 1.18F, 0.621F, 1.18F)
                        .texOffs(199, 63).mirror(false).addBox(-0.295F, -2.07F, -0.295F, 0.59F, 0.414F, 0.59F),
                PartPose.offsetAndRotation(7.701F, 0.2F, 3.356F, 0.38F, 0F, -0.871F));
        p_deco.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(36, 46).mirror(false).addBox(-0.73F, -1.847F, -0.73F, 1.46F, 1.967F, 1.46F)
                        .texOffs(155, 55).mirror(false).addBox(-0.526F, -2.562F, -0.526F, 1.051F, 0.894F, 1.051F)
                        .texOffs(204, 63).mirror(false).addBox(-0.263F, -2.98F, -0.263F, 0.526F, 0.596F, 0.526F),
                PartPose.offsetAndRotation(8.358F, 0.2F, 0.836F, 0.095F, 0F, -0.945F));
        p_deco.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(45, 46).mirror(false).addBox(-0.531F, -1.344F, -0.531F, 1.062F, 1.431F, 1.062F)
                        .texOffs(209, 63).mirror(false).addBox(-0.382F, -1.864F, -0.382F, 0.764F, 0.65F, 0.764F)
                        .texOffs(214, 63).mirror(false).addBox(-0.191F, -2.168F, -0.191F, 0.382F, 0.434F, 0.382F),
                PartPose.offsetAndRotation(7.868F, 0.2F, -2.941F, -0.333F, 0F, -0.89F));
        p_deco.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(54, 46).mirror(false).addBox(-0.712F, -1.85F, -0.712F, 1.424F, 1.969F, 1.424F)
                        .texOffs(164, 55).mirror(false).addBox(-0.513F, -2.566F, -0.513F, 1.025F, 0.895F, 1.025F)
                        .texOffs(219, 63).mirror(false).addBox(-0.256F, -2.983F, -0.256F, 0.513F, 0.597F, 0.513F),
                PartPose.offsetAndRotation(6.751F, 0.2F, -4.999F, -0.565F, 0F, -0.763F));
        p_deco.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(63, 46).mirror(false).addBox(-0.729F, -1.328F, -0.729F, 1.457F, 1.414F, 1.457F)
                        .texOffs(173, 55).mirror(false).addBox(-0.525F, -1.842F, -0.525F, 1.049F, 0.643F, 1.049F)
                        .texOffs(224, 63).mirror(false).addBox(-0.262F, -2.142F, -0.262F, 0.525F, 0.428F, 0.525F),
                PartPose.offsetAndRotation(5.573F, 0.2F, -6.285F, -0.711F, 0F, -0.63F));
        p_deco.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(72, 46).mirror(false).addBox(-0.554F, -1.608F, -0.554F, 1.109F, 1.712F, 1.109F)
                        .texOffs(229, 63).mirror(false).addBox(-0.399F, -2.231F, -0.399F, 0.798F, 0.778F, 0.798F)
                        .texOffs(234, 63).mirror(false).addBox(-0.2F, -2.594F, -0.2F, 0.399F, 0.519F, 0.399F),
                PartPose.offsetAndRotation(2.848F, 0.2F, -7.903F, -0.894F, 0F, -0.322F));
        p_deco.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(81, 46).mirror(false).addBox(-0.719F, -1.399F, -0.719F, 1.438F, 1.49F, 1.438F)
                        .texOffs(182, 55).mirror(false).addBox(-0.518F, -1.941F, -0.518F, 1.036F, 0.677F, 1.036F)
                        .texOffs(239, 63).mirror(false).addBox(-0.259F, -2.257F, -0.259F, 0.518F, 0.451F, 0.518F),
                PartPose.offsetAndRotation(0.411F, 0.2F, -8.39F, -0.949F, 0F, -0.047F));
        p_deco.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(90, 46).mirror(false).addBox(-0.615F, -1.411F, -0.615F, 1.23F, 1.502F, 1.23F)
                        .texOffs(244, 63).mirror(false).addBox(-0.443F, -1.957F, -0.443F, 0.886F, 0.683F, 0.886F)
                        .texOffs(249, 63).mirror(false).addBox(-0.221F, -2.275F, -0.221F, 0.443F, 0.455F, 0.443F),
                PartPose.offsetAndRotation(-1.98F, 0.2F, -8.163F, -0.923F, 0F, 0.224F));
        p_deco.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(99, 46).mirror(false).addBox(-0.848F, -1.702F, -0.848F, 1.696F, 1.812F, 1.696F)
                        .texOffs(191, 55).mirror(false).addBox(-0.611F, -2.361F, -0.611F, 1.221F, 0.824F, 1.221F)
                        .texOffs(0, 66).mirror(false).addBox(-0.305F, -2.746F, -0.305F, 0.611F, 0.549F, 0.611F),
                PartPose.offsetAndRotation(-4.655F, 0.2F, -6.992F, -0.791F, 0F, 0.526F));
        p_deco.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(132, 35).mirror(false).addBox(-0.725F, -2.091F, -0.725F, 1.449F, 2.226F, 1.449F)
                        .texOffs(108, 46).mirror(false).addBox(-0.522F, -2.9F, -0.522F, 1.044F, 1.012F, 1.044F)
                        .texOffs(5, 66).mirror(false).addBox(-0.261F, -3.372F, -0.261F, 0.522F, 0.674F, 0.522F),
                PartPose.offsetAndRotation(-7.137F, 0.2F, -4.429F, -0.501F, 0F, 0.807F));
        p_deco.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(117, 46).mirror(false).addBox(-0.666F, -1.385F, -0.666F, 1.333F, 1.474F, 1.333F)
                        .texOffs(10, 66).mirror(false).addBox(-0.48F, -1.921F, -0.48F, 0.96F, 0.67F, 0.96F)
                        .texOffs(15, 66).mirror(false).addBox(-0.24F, -2.234F, -0.24F, 0.48F, 0.447F, 0.48F),
                PartPose.offsetAndRotation(-7.984F, 0.2F, -2.611F, -0.295F, 0F, 0.903F));
        p_deco.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(126, 46).mirror(false).addBox(-0.818F, -1.593F, -0.818F, 1.636F, 1.696F, 1.636F)
                        .texOffs(200, 55).mirror(false).addBox(-0.589F, -2.21F, -0.589F, 1.178F, 0.771F, 1.178F)
                        .texOffs(20, 66).mirror(false).addBox(-0.294F, -2.57F, -0.294F, 0.589F, 0.514F, 0.589F),
                PartPose.offsetAndRotation(-8.389F, 0.2F, -0.437F, -0.049F, 0F, 0.949F));
        p_deco.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(135, 46).mirror(false).addBox(-0.826F, -1.642F, -0.826F, 1.652F, 1.748F, 1.652F)
                        .texOffs(209, 55).mirror(false).addBox(-0.595F, -2.278F, -0.595F, 1.19F, 0.794F, 1.19F)
                        .texOffs(25, 66).mirror(false).addBox(-0.297F, -2.648F, -0.297F, 0.595F, 0.53F, 0.595F),
                PartPose.offsetAndRotation(-7.905F, 0.2F, 2.841F, 0.321F, 0F, 0.894F));
        p_deco.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(141, 35).mirror(false).addBox(-0.748F, -1.905F, -0.748F, 1.496F, 2.028F, 1.496F)
                        .texOffs(218, 55).mirror(false).addBox(-0.538F, -2.642F, -0.538F, 1.077F, 0.922F, 1.077F)
                        .texOffs(30, 66).mirror(false).addBox(-0.269F, -3.072F, -0.269F, 0.538F, 0.614F, 0.538F),
                PartPose.offsetAndRotation(-7.098F, 0.2F, 4.493F, 0.508F, 0F, 0.803F));
        p_deco.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(144, 46).mirror(false).addBox(-0.651F, -1.241F, -0.651F, 1.302F, 1.321F, 1.302F)
                        .texOffs(35, 66).mirror(false).addBox(-0.469F, -1.721F, -0.469F, 0.938F, 0.6F, 0.938F)
                        .texOffs(40, 66).mirror(false).addBox(-0.234F, -2.001F, -0.234F, 0.469F, 0.4F, 0.469F),
                PartPose.offsetAndRotation(-4.327F, 0.2F, 7.2F, 0.814F, 0F, 0.489F));
        p_deco.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(153, 46).mirror(false).addBox(-0.776F, -1.16F, -0.776F, 1.552F, 1.234F, 1.552F)
                        .texOffs(227, 55).mirror(false).addBox(-0.559F, -1.608F, -0.559F, 1.117F, 0.561F, 1.117F)
                        .texOffs(45, 66).mirror(false).addBox(-0.279F, -1.87F, -0.279F, 0.559F, 0.374F, 0.559F),
                PartPose.offsetAndRotation(-2.303F, 0.2F, 8.078F, 0.914F, 0F, 0.26F));
        p_deco.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(236, 55).mirror(false).addBox(-1.084F, -0.42F, -0.792F, 2.167F, 0.7F, 1.585F)
                        .texOffs(50, 66).mirror(false).addBox(-0.65F, -0.735F, -0.444F, 1.3F, 0.42F, 0.951F),
                PartPose.offsetAndRotation(-0.315F, -11.9F, 5.335F, 0.167F, -0.237F, 0.008F));
        p_deco.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(162, 46).mirror(false).addBox(-0.816F, -0.42F, -1.376F, 1.632F, 0.7F, 2.753F)
                        .texOffs(247, 55).mirror(false).addBox(-0.49F, -0.735F, -0.771F, 0.979F, 0.42F, 1.652F),
                PartPose.offsetAndRotation(3.214F, -11.9F, 4.242F, 0.166F, -0.471F, -0.08F));
        p_deco.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(173, 46).mirror(false).addBox(-1.234F, -0.42F, -1.09F, 2.467F, 0.7F, 2.179F)
                        .texOffs(0, 59).mirror(false).addBox(-0.74F, -0.735F, -0.61F, 1.48F, 0.42F, 1.308F),
                PartPose.offsetAndRotation(4.966F, -11.9F, 1.693F, 0.044F, -0.034F, -0.124F));
        p_deco.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(9, 59).mirror(false).addBox(-0.997F, -0.42F, -0.793F, 1.993F, 0.7F, 1.585F)
                        .texOffs(57, 66).mirror(false).addBox(-0.598F, -0.735F, -0.444F, 1.196F, 0.42F, 0.951F),
                PartPose.offsetAndRotation(4.78F, -11.9F, -2.125F, -0.026F, 0.541F, -0.12F));
        p_deco.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(186, 46).mirror(false).addBox(-1.355F, -0.42F, -1.189F, 2.711F, 0.7F, 2.378F)
                        .texOffs(18, 59).mirror(false).addBox(-0.813F, -0.735F, -0.666F, 1.627F, 0.42F, 1.427F),
                PartPose.offsetAndRotation(1.904F, -11.9F, -5.53F, -0.203F, -0.314F, -0.048F));
        p_deco.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(199, 46).mirror(false).addBox(-1.355F, -0.42F, -1.1F, 2.71F, 0.7F, 2.2F)
                        .texOffs(27, 59).mirror(false).addBox(-0.813F, -0.735F, -0.616F, 1.626F, 0.42F, 1.32F),
                PartPose.offsetAndRotation(-2.669F, -13.7F, -4.434F, -0.146F, -0.434F, 0.067F));
        p_deco.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(212, 46).mirror(false).addBox(-0.84F, -0.42F, -1.256F, 1.68F, 0.7F, 2.513F)
                        .texOffs(36, 59).mirror(false).addBox(-0.504F, -0.735F, -0.704F, 1.008F, 0.42F, 1.508F),
                PartPose.offsetAndRotation(-4.554F, -11.9F, -2.927F, -0.018F, 0.13F, 0.114F));
        p_deco.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(223, 46).mirror(false).addBox(-0.768F, -0.42F, -1.101F, 1.537F, 0.7F, 2.202F)
                        .texOffs(45, 59).mirror(false).addBox(-0.461F, -0.735F, -0.616F, 0.922F, 0.42F, 1.321F),
                PartPose.offsetAndRotation(-5.249F, -11.9F, -0.068F, 0.013F, 0.236F, 0.131F));
        p_deco.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(52, 59).mirror(false).addBox(-0.803F, -0.42F, -0.931F, 1.606F, 0.7F, 1.862F)
                        .texOffs(61, 59).mirror(false).addBox(-0.482F, -0.735F, -0.521F, 0.963F, 0.42F, 1.117F),
                PartPose.offsetAndRotation(-3.344F, -11.9F, 4.522F, 0.119F, -0.217F, 0.084F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(172, 22).mirror(false).addBox(-1.1F, -1.1F, -1.1F, 2.2F, 2.2F, 2.2F)
                        .texOffs(44, 13).mirror(false).addBox(-0.6F, -0.6F, -2.6F, 1.2F, 1.2F, 5.2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d100 = p_core.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(150, 35).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d100.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(68, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, 0.95F));
        p_d100.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(73, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, -0.95F));
        PartDefinition p_d103 = p_core.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(155, 35).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.047F));
        p_d103.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(78, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, 0.95F));
        p_d103.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(83, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, -0.95F));
        PartDefinition p_d106 = p_core.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(160, 35).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 2.094F));
        p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(88, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, 0.95F));
        p_d106.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(93, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, -0.95F));
        PartDefinition p_d109 = p_core.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(165, 35).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 3.141F));
        p_d109.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(98, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, 0.95F));
        p_d109.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(103, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, -0.95F));
        PartDefinition p_d112 = p_core.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(170, 35).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 4.188F));
        p_d112.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(108, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, 0.95F));
        p_d112.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(113, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, -0.95F));
        PartDefinition p_d115 = p_core.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(175, 35).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 3.5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 5.235F));
        p_d115.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(118, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, 0.95F));
        p_d115.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(123, 59).mirror(false).addBox(-0.3F, -1.5F, -0.35F, 0.6F, 1.5F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.9F, 0F, 0F, 0F, -0.95F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END rime_slime
    }

    /** Sulfur bubbles rise through the jelly and start again at the bottom. */
    void animate(float ageInTicks) {
        for (int i = 0; i < bubbles.length; i++) {
            bubbles[i].resetPose();
            float t = (ageInTicks * 0.04F + i * 0.27F) % 1.0F;
            bubbles[i].y = -2.0F - t * 11.0F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        jelly.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
