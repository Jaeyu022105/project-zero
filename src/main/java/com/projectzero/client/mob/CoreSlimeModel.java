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
                        .texOffs(0, 22).mirror(false).addBox(-8.6F, -1.6F, -8.6F, 17.2F, 1.6F, 17.2F)
                        .texOffs(0, 0).mirror(false).addBox(-8F, -6F, -8F, 16F, 4.4F, 16F)
                        .texOffs(0, 43).mirror(false).addBox(-7.5F, -11F, -7.5F, 15F, 5F, 15F)
                        .texOffs(61, 43).mirror(false).addBox(-6F, -14F, -6F, 12F, 3F, 12F)
                        .texOffs(0, 64).mirror(false).addBox(-4F, -16F, -4F, 8F, 2F, 8F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create()
                        .texOffs(99, 64).mirror(false).addBox(-4F, -6F, -3F, 1.6F, 1.6F, 1.6F)
                        .texOffs(108, 64).mirror(false).addBox(3F, -9F, 1.5F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("shard_0", CubeListBuilder.create()
                        .texOffs(46, 64).mirror(false).addBox(-1F, -6F, -1F, 2F, 6F, 2F)
                        .texOffs(117, 64).mirror(false).addBox(-0.6F, -7.2F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(2F, -14F, -1F, -0.3F, 0F, -0.4F));
        p_deco.addOrReplaceChild("shard_1", CubeListBuilder.create()
                        .texOffs(72, 64).mirror(false).addBox(-1F, -5F, -1F, 2F, 5F, 2F)
                        .texOffs(0, 75).mirror(false).addBox(-0.6F, -6.2F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-4.5F, -10F, 2F, 0.2F, 0.4F, 0.7F));
        p_deco.addOrReplaceChild("shard_2", CubeListBuilder.create()
                        .texOffs(81, 64).mirror(false).addBox(-1F, -4F, -1F, 2F, 4F, 2F)
                        .texOffs(9, 75).mirror(false).addBox(-0.6F, -5.2F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(5F, -8F, 4F, 0.5F, 0.8F, -0.9F));
        p_deco.addOrReplaceChild("shard_3", CubeListBuilder.create()
                        .texOffs(90, 64).mirror(false).addBox(-1F, -4F, -1F, 2F, 4F, 2F)
                        .texOffs(18, 75).mirror(false).addBox(-0.6F, -5.2F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-1F, -15F, 2.5F, 0.4F, 1.2F, 0.2F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(33, 64).mirror(false).addBox(-1.5F, -3F, -1.5F, 3F, 6F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("core_facet", CubeListBuilder.create()
                        .texOffs(55, 64).mirror(false).addBox(-2F, -2F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.785F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END mana_slime
    }

    public static LayerDefinition createBrineLayer() {
        // GENERATED-START brine_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-8.6F, -1.6F, -8.6F, 17.2F, 1.6F, 17.2F)
                        .texOffs(0, 0).mirror(false).addBox(-8F, -6F, -8F, 16F, 4.4F, 16F)
                        .texOffs(0, 43).mirror(false).addBox(-7.5F, -11F, -7.5F, 15F, 5F, 15F)
                        .texOffs(61, 43).mirror(false).addBox(-6F, -14F, -6F, 12F, 3F, 12F)
                        .texOffs(40, 64).mirror(false).addBox(-4F, -16F, -4F, 8F, 2F, 8F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("deco", CubeListBuilder.create()
                        .texOffs(23, 77).mirror(false).addBox(-6.4F, -14.4F, -5F, 6F, 0.8F, 5F)
                        .texOffs(0, 77).mirror(false).addBox(0.5F, -14.3F, -2F, 5F, 0.6F, 6F)
                        .texOffs(46, 77).mirror(false).addBox(-3F, -16.4F, -3F, 5F, 0.6F, 4F)
                        .texOffs(0, 64).mirror(false).addBox(-8.8F, -2.6F, -6F, 1F, 2.2F, 9F)
                        .texOffs(21, 64).mirror(false).addBox(7.8F, -2.6F, -2F, 1F, 2.2F, 8F)
                        .texOffs(65, 77).mirror(false).addBox(-5F, -2.6F, 7.8F, 8F, 2.2F, 1F)
                        .texOffs(84, 77).mirror(false).addBox(-2F, -2.6F, -8.8F, 9F, 2.2F, 1F)
                        .texOffs(105, 77).mirror(false).addBox(-2F, -7F, 2F, 1.5F, 1.5F, 1.5F)
                        .texOffs(114, 77).mirror(false).addBox(3F, -4F, -3F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(73, 64).mirror(false).addBox(-2F, -2F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("core_facet", CubeListBuilder.create()
                        .texOffs(90, 64).mirror(false).addBox(-1.6F, -1.6F, -1.6F, 3.2F, 3.2F, 3.2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.6F, 0.785F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END brine_slime
    }

    public static LayerDefinition createSulfurLayer() {
        // GENERATED-START sulfur_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-8.6F, -1.6F, -8.6F, 17.2F, 1.6F, 17.2F)
                        .texOffs(0, 0).mirror(false).addBox(-8F, -6F, -8F, 16F, 4.4F, 16F)
                        .texOffs(0, 43).mirror(false).addBox(-7.5F, -11F, -7.5F, 15F, 5F, 15F)
                        .texOffs(61, 43).mirror(false).addBox(-6F, -14F, -6F, 12F, 3F, 12F)
                        .texOffs(0, 64).mirror(false).addBox(-4F, -16F, -4F, 8F, 2F, 8F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create()
                        .texOffs(63, 64).mirror(false).addBox(-5.8F, -14.4F, -4F, 7F, 0.8F, 6F)
                        .texOffs(0, 75).mirror(false).addBox(1F, -11.4F, 2F, 6F, 0.8F, 4.5F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("vent", CubeListBuilder.create()
                        .texOffs(90, 64).mirror(false).addBox(-1.6F, -2.4F, -1.6F, 3.2F, 2.4F, 3.2F)
                        .texOffs(42, 75).mirror(false).addBox(-1.9F, -0.6F, -1.9F, 3.8F, 0.8F, 3.8F),
                PartPose.offsetAndRotation(2F, -15.4F, -1F, 0.1F, 0F, -0.15F));
        p_deco.addOrReplaceChild("bubble_0", CubeListBuilder.create()
                        .texOffs(59, 75).mirror(false).addBox(-0.8F, -0.8F, -0.8F, 1.6F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-3F, -5F, 2F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("bubble_1", CubeListBuilder.create()
                        .texOffs(68, 75).mirror(false).addBox(-0.6F, -0.6F, -0.6F, 1.2F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(2.5F, -8F, -2.5F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("bubble_2", CubeListBuilder.create()
                        .texOffs(86, 75).mirror(false).addBox(-0.5F, -0.5F, -0.5F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(-1F, -11F, -3F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("bubble_3", CubeListBuilder.create()
                        .texOffs(77, 75).mirror(false).addBox(-0.7F, -0.7F, -0.7F, 1.4F, 1.4F, 1.4F),
                PartPose.offsetAndRotation(4F, -3F, 3F, 0F, 0F, 0F));
        root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(46, 64).mirror(false).addBox(-2F, -2F, -2F, 4F, 4F, 4F)
                        .texOffs(33, 64).mirror(false).addBox(-1.4F, -2.8F, -1.4F, 2.8F, 5.6F, 2.8F)
                        .texOffs(23, 75).mirror(false).addBox(-2.8F, -1.4F, -1.4F, 5.6F, 2.8F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END sulfur_slime
    }

    public static LayerDefinition createBogLayer() {
        // GENERATED-START bog_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-8.6F, -1.6F, -8.6F, 17.2F, 1.6F, 17.2F)
                        .texOffs(0, 0).mirror(false).addBox(-8F, -6F, -8F, 16F, 4.4F, 16F)
                        .texOffs(0, 43).mirror(false).addBox(-7.5F, -11F, -7.5F, 15F, 5F, 15F)
                        .texOffs(61, 43).mirror(false).addBox(-6F, -14F, -6F, 12F, 3F, 12F)
                        .texOffs(0, 64).mirror(false).addBox(-4F, -16F, -4F, 8F, 2F, 8F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create()
                        .texOffs(36, 75).mirror(false).addBox(-6F, -11.2F, 3F, 1.4F, 0.3F, 1.4F)
                        .texOffs(45, 75).mirror(false).addBox(3F, -11.2F, 4.5F, 1.4F, 0.3F, 1.4F)
                        .texOffs(54, 75).mirror(false).addBox(5.5F, -11.2F, -4F, 1.4F, 0.3F, 1.4F)
                        .texOffs(63, 75).mirror(false).addBox(-3F, -11.2F, -5.5F, 1.4F, 0.3F, 1.4F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("lily_pad", CubeListBuilder.create()
                        .texOffs(38, 64).mirror(false).addBox(-4F, -0.4F, -4F, 8F, 0.4F, 8F)
                        .texOffs(72, 75).mirror(false).addBox(-2.5F, -0.4F, 4F, 5F, 0.4F, 1.4F),
                PartPose.offsetAndRotation(-1.5F, -16.2F, 1F, 0.05F, 0.4F, -0.05F));
        p_deco.addOrReplaceChild("reed_0", CubeListBuilder.create()
                        .texOffs(33, 64).mirror(false).addBox(-0.4F, -9F, -0.4F, 0.8F, 9F, 0.8F)
                        .texOffs(0, 75).mirror(false).addBox(-0.7F, -9.2F, -0.7F, 1.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(4F, -12.3F, -2F, 0F, 0F, -0.2F));
        p_deco.addOrReplaceChild("reed_1", CubeListBuilder.create()
                        .texOffs(114, 64).mirror(false).addBox(-0.4F, -7F, -0.4F, 0.8F, 7F, 0.8F),
                PartPose.offsetAndRotation(5F, -12F, 0.5F, 0.1F, 0F, -0.35F));
        p_deco.addOrReplaceChild("reed_2", CubeListBuilder.create()
                        .texOffs(71, 64).mirror(false).addBox(-0.4F, -8F, -0.4F, 0.8F, 8F, 0.8F)
                        .texOffs(9, 75).mirror(false).addBox(-0.7F, -8.2F, -0.7F, 1.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(-5F, -12F, -3F, 0.2F, 0F, 0.25F));
        p_deco.addOrReplaceChild("bone", CubeListBuilder.create()
                        .texOffs(119, 64).mirror(false).addBox(-0.6F, -3F, -0.6F, 1.2F, 6F, 1.2F)
                        .texOffs(18, 75).mirror(false).addBox(-1F, -3.6F, -1F, 2F, 1.2F, 2F)
                        .texOffs(27, 75).mirror(false).addBox(-1F, 2.4F, -1F, 2F, 1.2F, 2F),
                PartPose.offsetAndRotation(1F, -5F, -1F, 0.3F, 0.6F, 0.9F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(76, 64).mirror(false).addBox(-2.2F, -1.8F, -2.2F, 4.4F, 3.6F, 4.4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("core_facet", CubeListBuilder.create()
                        .texOffs(97, 64).mirror(false).addBox(-1.6F, -2.4F, -1.6F, 3.2F, 4.8F, 3.2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.785F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END bog_slime
    }

    public static LayerDefinition createRimeLayer() {
        // GENERATED-START rime_slime (tools/mobs/slimes.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("jelly", CubeListBuilder.create()
                        .texOffs(0, 22).mirror(false).addBox(-8.6F, -1.6F, -8.6F, 17.2F, 1.6F, 17.2F)
                        .texOffs(0, 0).mirror(false).addBox(-8F, -6F, -8F, 16F, 4.4F, 16F)
                        .texOffs(0, 43).mirror(false).addBox(-7.5F, -11F, -7.5F, 15F, 5F, 15F)
                        .texOffs(0, 64).mirror(false).addBox(-6F, -14F, -6F, 12F, 3F, 12F)
                        .texOffs(49, 64).mirror(false).addBox(-4F, -16F, -4F, 8F, 2F, 8F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_deco = root.addOrReplaceChild("deco", CubeListBuilder.create()
                        .texOffs(61, 43).mirror(false).addBox(-8.9F, -1.4F, -7F, 0.8F, 1.4F, 14F)
                        .texOffs(92, 43).mirror(false).addBox(8.1F, -1.4F, -7F, 0.8F, 1.4F, 14F)
                        .texOffs(54, 80).mirror(false).addBox(-7F, -1.4F, 8.1F, 14F, 1.4F, 0.8F)
                        .texOffs(85, 80).mirror(false).addBox(-7F, -1.4F, -8.9F, 14F, 1.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("spike_0", CubeListBuilder.create()
                        .texOffs(118, 64).mirror(false).addBox(-1F, -3.6F, -1F, 2F, 3.6F, 2F)
                        .texOffs(40, 80).mirror(false).addBox(-0.5F, -6F, -0.5F, 1F, 2.4F, 1F),
                PartPose.offsetAndRotation(0F, -15F, 0F, 0F, 0F, 0F));
        p_deco.addOrReplaceChild("spike_1", CubeListBuilder.create()
                        .texOffs(13, 80).mirror(false).addBox(-1F, -2.4F, -1F, 2F, 2.4F, 2F)
                        .texOffs(116, 80).mirror(false).addBox(-0.5F, -4F, -0.5F, 1F, 1.6F, 1F),
                PartPose.offsetAndRotation(-3.5F, -13.5F, 1.5F, 0.2F, 0F, 0.35F));
        p_deco.addOrReplaceChild("spike_2", CubeListBuilder.create()
                        .texOffs(22, 80).mirror(false).addBox(-1F, -3F, -1F, 2F, 3F, 2F)
                        .texOffs(121, 80).mirror(false).addBox(-0.5F, -5F, -0.5F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(3F, -13.5F, -2F, -0.3F, 0F, -0.3F));
        p_deco.addOrReplaceChild("spike_3", CubeListBuilder.create()
                        .texOffs(45, 80).mirror(false).addBox(-1F, -1.8F, -1F, 2F, 1.8F, 2F)
                        .texOffs(0, 87).mirror(false).addBox(-0.5F, -3F, -0.5F, 1F, 1.2F, 1F),
                PartPose.offsetAndRotation(2F, -13.5F, 3F, 0.4F, 0F, -0.2F));
        p_deco.addOrReplaceChild("spike_4", CubeListBuilder.create()
                        .texOffs(31, 80).mirror(false).addBox(-1F, -2.1F, -1F, 2F, 2.1F, 2F)
                        .texOffs(5, 87).mirror(false).addBox(-0.5F, -3.5F, -0.5F, 1F, 1.4F, 1F),
                PartPose.offsetAndRotation(-2.5F, -13.5F, -3F, -0.4F, 0F, 0.3F));
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(82, 64).mirror(false).addBox(-0.8F, -3.2F, -0.8F, 1.6F, 6.4F, 1.6F)
                        .texOffs(0, 80).mirror(false).addBox(-1.4F, -1.4F, -1.4F, 2.8F, 2.8F, 2.8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_core.addOrReplaceChild("core_ray_0", CubeListBuilder.create()
                        .texOffs(91, 64).mirror(false).addBox(-0.7F, -3F, -0.7F, 1.4F, 6F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.523F));
        p_core.addOrReplaceChild("core_ray_1", CubeListBuilder.create()
                        .texOffs(100, 64).mirror(false).addBox(-0.7F, -3F, -0.7F, 1.4F, 6F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.571F));
        p_core.addOrReplaceChild("core_ray_2", CubeListBuilder.create()
                        .texOffs(109, 64).mirror(false).addBox(-0.7F, -3F, -0.7F, 1.4F, 6F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 2.617F));
        return LayerDefinition.create(mesh, 128, 128);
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
