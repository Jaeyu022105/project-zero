package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import com.projectzero.mobs.scalekin.ScalekinBroodPriestEntity;

/**
 * Scalekin Brood-priest (built in {@code tools/mobs/round2.py}): stooped, leaning on the charm staff, which it plants
 * ahead with each step. Attacks: {@code lay_clutch} (staff and claw raised high, head back) and {@code staff_jab}.
 */
public class ScalekinBroodPriestModel extends Round2BipedModel<ScalekinBroodPriestEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("scalekin_brood_priest"), "main");

    private final ModelPart cloak;

    public ScalekinBroodPriestModel(ModelPart root) {
        super(root);
        cloak = body.getChild("cloak");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(5, 0).mirror(false).addBox(-3.404F, -11F, -2.4F, 6.808F, 6.05F, 4.8F)
                        .texOffs(30, 0).mirror(false).addBox(-2.96F, -6.05F, -2.208F, 5.92F, 4.18F, 4.416F)
                        .texOffs(139, 0).mirror(false).addBox(-3.182F, -2.64F, -2.304F, 6.364F, 2.86F, 4.608F)
                        .texOffs(118, 23).mirror(false).addBox(-2.516F, -11.7F, -1.728F, 5.032F, 1.4F, 3.84F),
                PartPose.offsetAndRotation(0F, 15F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-2.7F, -4F, -3F, 5.4F, 3.8F, 5.2F)
                        .texOffs(139, 23).mirror(false).addBox(-1.944F, -4.7F, -2.2F, 3.888F, 0.9F, 4.2F)
                        .texOffs(192, 0).mirror(false).addBox(-2.268F, -1.2F, -2.4F, 4.536F, 1.4F, 4.4F)
                        .texOffs(197, 31).mirror(false).addBox(-2.16F, -3F, -4F, 4.32F, 2.5F, 1.8F)
                        .texOffs(212, 31).mirror(false).addBox(-1.755F, -2.86F, -5.2F, 3.51F, 2.1F, 1.8F)
                        .texOffs(13, 44).mirror(false).addBox(-1.35F, -2.72F, -6.4F, 2.7F, 1.7F, 1.8F)
                        .texOffs(0, 72).mirror(false).addBox(-0.76F, -3F, -7F, 1.52F, 0.96F, 0.96F)
                        .texOffs(7, 72).mirror(false).addBox(0.176F, -2.64F, -7.08F, 0.4F, 0.336F, 0.3F)
                        .texOffs(12, 72).mirror().addBox(-0.576F, -2.64F, -7.08F, 0.4F, 0.336F, 0.3F)
                        .texOffs(199, 55).mirror(false).addBox(-0.22F, -2.08F, -6.6F, 0.44F, 1.06F, 0.4F)
                        .texOffs(225, 31).mirror(false).addBox(1F, -1.77F, -6.3F, 0.5F, 0.95F, 3.312F)
                        .texOffs(17, 72).mirror(false).addBox(0.15F, -1.12F, -6.35F, 0.45F, 0.7F, 0.45F)
                        .texOffs(22, 72).mirror(false).addBox(0.75F, -1.12F, -6.35F, 0.4F, 0.6F, 0.45F)
                        .texOffs(27, 72).mirror(false).addBox(0.8F, -1.12F, -4.7F, 0.5F, 0.95F, 0.6F)
                        .texOffs(32, 72).mirror(false).addBox(0.989F, -1.12F, -4.333F, 0.5F, 0.61F, 0.6F)
                        .texOffs(37, 72).mirror(false).addBox(1.178F, -1.12F, -3.967F, 0.5F, 0.792F, 0.6F)
                        .texOffs(42, 72).mirror(false).addBox(1.367F, -1.12F, -3.6F, 0.5F, 0.499F, 0.6F)
                        .texOffs(236, 31).mirror().addBox(-1.5F, -1.77F, -6.3F, 0.5F, 0.95F, 3.312F)
                        .texOffs(47, 72).mirror().addBox(-0.6F, -1.12F, -6.35F, 0.45F, 0.7F, 0.45F)
                        .texOffs(52, 72).mirror().addBox(-1.15F, -1.12F, -6.35F, 0.4F, 0.6F, 0.45F)
                        .texOffs(57, 72).mirror().addBox(-1.3F, -1.12F, -4.7F, 0.5F, 0.95F, 0.6F)
                        .texOffs(62, 72).mirror().addBox(-1.489F, -1.12F, -4.333F, 0.5F, 0.61F, 0.6F)
                        .texOffs(67, 72).mirror().addBox(-1.678F, -1.12F, -3.967F, 0.5F, 0.792F, 0.6F)
                        .texOffs(72, 72).mirror().addBox(-1.867F, -1.12F, -3.6F, 0.5F, 0.499F, 0.6F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        PartDefinition p_hood = p_head.addOrReplaceChild("hood", CubeListBuilder.create()
                        .texOffs(158, 23).mirror(false).addBox(-3.4F, -5.3F, -1.2F, 6.8F, 1F, 5F)
                        .texOffs(213, 0).mirror(false).addBox(-3.5F, -4.8F, 2F, 7F, 5F, 1.6F)
                        .texOffs(78, 0).mirror(false).addBox(2.7F, -4.8F, -1.6F, 0.9F, 4.8F, 4.6F)
                        .texOffs(91, 0).mirror().addBox(-3.6F, -4.8F, -1.6F, 0.9F, 4.8F, 4.6F)
                        .texOffs(204, 55).mirror(false).addBox(-3F, -5.6F, -2.2F, 6F, 0.8F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_hood.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(247, 31).mirror(false).addBox(-0.5F, 0F, -0.3F, 1F, 3.328F, 0.6F)
                        .texOffs(24, 44).mirror(false).addBox(-0.29F, 2.808F, -0.192F, 0.58F, 2.392F, 0.384F),
                PartPose.offsetAndRotation(3F, -4.6F, -1.7F, 0.05F, 0F, -0.05F));
        p_hood.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(252, 31).mirror(false).addBox(-0.5F, 0F, -0.3F, 1F, 3.328F, 0.6F)
                        .texOffs(29, 44).mirror(false).addBox(-0.29F, 2.808F, -0.192F, 0.58F, 2.392F, 0.384F),
                PartPose.offsetAndRotation(-3F, -4.6F, -1.7F, 0.05F, 0F, 0.05F));
        PartDefinition p_d2 = p_hood.addOrReplaceChild("d2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.4F, 3.2F, 0F, 0F, 0F));
        p_d2.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(34, 44).mirror(false).addBox(-0.99F, 0F, -0.225F, 1.98F, 2.496F, 0.45F)
                        .texOffs(221, 55).mirror(false).addBox(-0.99F, 2.425F, -0.293F, 1.98F, 1.141F, 0.585F)
                        .texOffs(228, 55).mirror(false).addBox(-0.81F, 3.466F, -0.18F, 0.576F, 1.086F, 0.36F)
                        .texOffs(77, 72).mirror(false).addBox(0.09F, 3.466F, -0.18F, 0.576F, 0.417F, 0.36F),
                PartPose.offsetAndRotation(-1.8F, 0F, -0.175F, 0.25F, 0F, 0F));
        p_d2.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(0, 38).mirror(false).addBox(-0.99F, 0F, -0.225F, 1.98F, 3.411F, 0.45F)
                        .texOffs(233, 55).mirror(false).addBox(-0.99F, 3.313F, -0.293F, 1.98F, 1.559F, 0.585F)
                        .texOffs(240, 55).mirror(false).addBox(-0.81F, 4.773F, -0.18F, 0.576F, 1.002F, 0.36F)
                        .texOffs(82, 72).mirror(false).addBox(0.09F, 4.773F, -0.18F, 0.576F, 0.927F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, 0.25F, 0F, 0F));
        p_d2.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(41, 44).mirror(false).addBox(-0.99F, 0F, -0.225F, 1.98F, 2.797F, 0.45F)
                        .texOffs(245, 55).mirror(false).addBox(-0.99F, 2.717F, -0.293F, 1.98F, 1.279F, 0.585F)
                        .texOffs(87, 72).mirror(false).addBox(-0.81F, 3.895F, -0.18F, 0.576F, 0.606F, 0.36F)
                        .texOffs(92, 72).mirror(false).addBox(0.09F, 3.895F, -0.18F, 0.576F, 0.829F, 0.36F),
                PartPose.offsetAndRotation(1.8F, 0F, -0.175F, 0.25F, 0F, 0F));
        p_head.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(7, 38).mirror(false).addBox(-0.864F, -0.35F, -3.7F, 1.728F, 0.9F, 4F),
                PartPose.offsetAndRotation(0F, -3.25F, -2.4F, 0.078F, 0F, 0F));
        p_head.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(97, 72).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 0.78F, 0.75F)
                        .texOffs(102, 72).mirror(false).addBox(-0.225F, 0.65F, -0.225F, 0.45F, 0.65F, 0.45F),
                PartPose.offsetAndRotation(0.85F, -1.22F, -5.7F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(107, 72).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 0.78F, 0.75F)
                        .texOffs(112, 72).mirror(false).addBox(-0.225F, 0.65F, -0.225F, 0.45F, 0.65F, 0.45F),
                PartPose.offsetAndRotation(-0.85F, -1.22F, -5.7F, 0F, 0F, 0F));
        PartDefinition p_d9 = p_head.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(0, 60).mirror(false).addBox(-1.15F, -0.875F, -0.3F, 2.3F, 1.85F, 1F)
                        .texOffs(9, 60).mirror(false).addBox(-0.75F, -0.525F, -0.65F, 1.5F, 1.05F, 0.6F)
                        .texOffs(16, 60).mirror(false).addBox(-0.18F, -0.525F, -0.75F, 0.36F, 1.05F, 0.3F),
                PartPose.offsetAndRotation(1.836F, -3.35F, -3F, 0F, -0.62F, -0.18F));
        p_d9.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(48, 44).mirror(false).addBox(-0.89F, 0F, -0.64F, 1.78F, 1.33F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.665F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(21, 60).mirror(false).addBox(-1.45F, -0.75F, -0.95F, 2.9F, 1F, 1.9F)
                        .texOffs(32, 60).mirror(false).addBox(-0.85F, -1.25F, -0.4F, 1.9F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(1.836F, -4.225F, -3.1F, 0.12F, -0.62F, -0.28F));
        p_head.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(57, 44).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(2.7F, -2.6F, -1.4F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(64, 44).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(2.7F, -1.9F, -0.5F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(71, 44).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(2.7F, -1.2F, 0.4F, 0F, 0.3F, 0F));
        PartDefinition p_d14 = p_head.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(41, 60).mirror().addBox(-1.15F, -0.875F, -0.3F, 2.3F, 1.85F, 1F)
                        .texOffs(50, 60).mirror().addBox(-0.75F, -0.525F, -0.65F, 1.5F, 1.05F, 0.6F)
                        .texOffs(57, 60).mirror().addBox(-0.18F, -0.525F, -0.75F, 0.36F, 1.05F, 0.3F),
                PartPose.offsetAndRotation(-1.836F, -3.35F, -3F, 0F, 0.62F, 0.18F));
        p_d14.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(78, 44).mirror(false).addBox(-0.89F, 0F, -0.64F, 1.78F, 1.33F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.665F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(62, 60).mirror().addBox(-1.45F, -0.75F, -0.95F, 2.9F, 1F, 1.9F)
                        .texOffs(73, 60).mirror().addBox(-0.85F, -1.25F, -0.4F, 1.9F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-1.836F, -4.225F, -3.1F, 0.12F, 0.62F, 0.28F));
        p_head.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(87, 44).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-2.7F, -2.6F, -1.4F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(94, 44).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-2.7F, -1.9F, -0.5F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(101, 44).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-2.7F, -1.2F, 0.4F, 0F, -0.3F, 0F));
        PartDefinition p_left_frill = p_head.addOrReplaceChild("left_frill", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.7F, -3F, 0.5F, 0F, 0F, 0.5F));
        p_left_frill.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(20, 38).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(82, 60).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.2F, 0.6F, -0.5F, 0F, 0.05F));
        p_left_frill.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(27, 38).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(87, 60).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, 1.1F, -0.85F, 0F, 0.37F));
        PartDefinition p_right_frill = p_head.addOrReplaceChild("right_frill", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.7F, -3F, 0.5F, 0F, 0F, -0.5F));
        p_right_frill.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(34, 38).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(92, 60).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.2F, 0.6F, -0.5F, 0F, -0.05F));
        p_right_frill.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(41, 38).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(97, 60).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, 1.1F, -0.85F, 0F, -0.37F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(183, 23).mirror(false).addBox(-1.944F, 0F, -2.42F, 3.888F, 1.1F, 3.02F)
                        .texOffs(108, 44).mirror(false).addBox(-1.242F, 0.1F, -4.4F, 2.484F, 0.902F, 2.2F)
                        .texOffs(121, 44).mirror(false).addBox(-0.745F, 0.77F, -3.96F, 1.49F, 0.495F, 2.64F)
                        .texOffs(200, 23).mirror(false).addBox(-0.942F, -0.25F, -4.1F, 1.884F, 0.5F, 4.4F)
                        .texOffs(48, 38).mirror(false).addBox(-0.671F, -0.6F, -3.784F, 1.341F, 0.5F, 3.432F)
                        .texOffs(61, 38).mirror(false).addBox(0.942F, -0.3F, -4.2F, 0.45F, 0.7F, 3.96F)
                        .texOffs(117, 72).mirror(false).addBox(0.692F, -0.75F, -2.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(122, 72).mirror(false).addBox(0.692F, -0.445F, -2.38F, 0.5F, 0.545F, 0.6F)
                        .texOffs(127, 72).mirror(false).addBox(0.692F, -0.608F, -1.96F, 0.5F, 0.708F, 0.6F)
                        .texOffs(132, 72).mirror(false).addBox(0.692F, -0.346F, -1.54F, 0.5F, 0.446F, 0.6F)
                        .texOffs(72, 38).mirror().addBox(-1.392F, -0.3F, -4.2F, 0.45F, 0.7F, 3.96F)
                        .texOffs(137, 72).mirror().addBox(-1.192F, -0.75F, -2.8F, 0.5F, 0.85F, 0.6F)
                        .texOffs(142, 72).mirror().addBox(-1.192F, -0.445F, -2.38F, 0.5F, 0.545F, 0.6F)
                        .texOffs(147, 72).mirror().addBox(-1.192F, -0.608F, -1.96F, 0.5F, 0.708F, 0.6F)
                        .texOffs(152, 72).mirror().addBox(-1.192F, -0.346F, -1.54F, 0.5F, 0.446F, 0.6F),
                PartPose.offsetAndRotation(0F, -0.8F, -2F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(157, 72).mirror(false).addBox(-0.35F, -0.6F, -0.35F, 0.7F, 0.6F, 0.7F)
                        .texOffs(162, 72).mirror(false).addBox(-0.21F, -1F, -0.21F, 0.42F, 0.5F, 0.42F),
                PartPose.offsetAndRotation(0.692F, 0.1F, -3.9F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(167, 72).mirror(false).addBox(-0.35F, -0.6F, -0.35F, 0.7F, 0.6F, 0.7F)
                        .texOffs(172, 72).mirror(false).addBox(-0.21F, -1F, -0.21F, 0.42F, 0.5F, 0.42F),
                PartPose.offsetAndRotation(-0.692F, 0.1F, -3.9F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(102, 60).mirror(false).addBox(-0.35F, 0F, -0.2F, 0.7F, 1.828F, 0.4F)
                        .texOffs(107, 60).mirror(false).addBox(-0.203F, 1.542F, -0.128F, 0.406F, 1.314F, 0.256F),
                PartPose.offsetAndRotation(-0.8F, 0.8F, -2.7F, 0.3F, 0F, 0.08F));
        p_jaw.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(132, 44).mirror(false).addBox(-0.35F, 0F, -0.2F, 0.7F, 2.176F, 0.4F)
                        .texOffs(112, 60).mirror(false).addBox(-0.203F, 1.836F, -0.128F, 0.406F, 1.564F, 0.256F),
                PartPose.offsetAndRotation(0F, 0.8F, -3.2F, 0.3F, 0F, 0F));
        p_jaw.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(117, 60).mirror(false).addBox(-0.35F, 0F, -0.2F, 0.7F, 1.828F, 0.4F)
                        .texOffs(122, 60).mirror(false).addBox(-0.203F, 1.542F, -0.128F, 0.406F, 1.314F, 0.256F),
                PartPose.offsetAndRotation(0.8F, 0.8F, -2.7F, 0.3F, 0F, -0.08F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(232, 0).mirror(false).addBox(-1.54F, -1.2F, -1.68F, 3.08F, 2.6F, 3.36F),
                PartPose.offsetAndRotation(5F, -9.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d28 = p_left_arm.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(215, 23).mirror(false).addBox(-1.33F, 0F, -1.4F, 2.66F, 2.443F, 2.8F)
                        .texOffs(228, 23).mirror(false).addBox(-1.05F, 1.643F, -1.12F, 2.1F, 2.443F, 2.24F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 0F, 0F));
        PartDefinition p_d29 = p_d28.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(241, 23).mirror(false).addBox(-1.148F, 0F, -1.19F, 2.296F, 2.443F, 2.38F)
                        .texOffs(83, 38).mirror(false).addBox(-0.868F, 1.643F, -0.868F, 1.736F, 2.443F, 1.736F)
                        .texOffs(137, 44).mirror(false).addBox(-0.964F, -0.9F, 0.238F, 1.929F, 1.8F, 1.071F),
                PartPose.offsetAndRotation(0F, 3.887F, 0F, -0.62F, 0F, 0F));
        PartDefinition p_d30 = p_d29.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(92, 38).mirror(false).addBox(-0.851F, 0F, -1.396F, 1.702F, 1.3F, 2.793F),
                PartPose.offsetAndRotation(0F, 3.887F, 0F, 0.34F, 0F, 0F));
        PartDefinition p_d31 = p_d30.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(177, 72).mirror(false).addBox(-0.391F, 0F, -0.391F, 0.782F, 0.813F, 0.782F),
                PartPose.offsetAndRotation(0.16F, 1.2F, -0.931F, -0.2F, 0F, 0.193F));
        p_d31.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(182, 72).mirror(false).addBox(-0.335F, 0F, -0.335F, 0.67F, 0.739F, 0.67F)
                        .texOffs(187, 72).mirror(false).addBox(-0.205F, 0.68F, -0.205F, 0.41F, 1F, 0.41F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d33 = p_d30.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(192, 72).mirror(false).addBox(-0.391F, 0F, -0.391F, 0.782F, 0.935F, 0.782F),
                PartPose.offsetAndRotation(0.16F, 1.2F, 0F, 0F, 0F, 0.193F));
        p_d33.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(197, 72).mirror(false).addBox(-0.335F, 0F, -0.335F, 0.67F, 0.85F, 0.67F)
                        .texOffs(202, 72).mirror(false).addBox(-0.205F, 0.782F, -0.205F, 0.41F, 1F, 0.41F),
                PartPose.offsetAndRotation(0F, 0.85F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d35 = p_d30.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(207, 72).mirror(false).addBox(-0.391F, 0F, -0.391F, 0.782F, 0.813F, 0.782F),
                PartPose.offsetAndRotation(0.16F, 1.2F, 0.931F, 0.2F, 0F, 0.193F));
        p_d35.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(212, 72).mirror(false).addBox(-0.335F, 0F, -0.335F, 0.67F, 0.739F, 0.67F)
                        .texOffs(217, 72).mirror(false).addBox(-0.205F, 0.68F, -0.205F, 0.41F, 1F, 0.41F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, 0.35F));
        p_d30.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(127, 60).mirror(false).addBox(-0.419F, 0F, -0.419F, 0.838F, 1.054F, 0.838F)
                        .texOffs(222, 72).mirror(false).addBox(-0.233F, 0.986F, -0.233F, 0.465F, 0.8F, 0.465F),
                PartPose.offsetAndRotation(-0.266F, 0.455F, -1.196F, -0.55F, 0F, 0.15F));
        p_d29.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(132, 60).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(0.84F, 0.6F, 0.84F, 0.5F, 0F, -0.2F));
        p_d29.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(137, 60).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(0.84F, 1.7F, 0.84F, 0.5F, 0F, -0.2F));
        p_d29.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(142, 60).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(0.84F, 2.8F, 0.84F, 0.5F, 0F, -0.2F));
        PartDefinition p_d41 = p_left_arm.addOrReplaceChild("d41", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.7F, -1.4F, 0F, 0F, -1.571F, 0F));
        p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(146, 44).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.521F, 0.45F)
                        .texOffs(147, 60).mirror(false).addBox(-0.77F, 2.449F, -0.293F, 1.54F, 1.153F, 0.585F)
                        .texOffs(227, 72).mirror(false).addBox(-0.63F, 3.502F, -0.18F, 0.448F, 0.729F, 0.36F)
                        .texOffs(232, 72).mirror(false).addBox(0.07F, 3.502F, -0.18F, 0.448F, 0.735F, 0.36F),
                PartPose.offsetAndRotation(-1.4F, 0F, -0.175F, -0.15F, 0F, 0F));
        p_d41.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(153, 44).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.814F, 0.45F)
                        .texOffs(154, 60).mirror(false).addBox(-0.77F, 2.734F, -0.293F, 1.54F, 1.287F, 0.585F)
                        .texOffs(237, 72).mirror(false).addBox(-0.63F, 3.92F, -0.18F, 0.448F, 0.322F, 0.36F)
                        .texOffs(242, 72).mirror(false).addBox(0.07F, 3.92F, -0.18F, 0.448F, 0.551F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.15F, 0F, 0F));
        p_d41.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(160, 44).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.698F, 0.45F)
                        .texOffs(161, 60).mirror(false).addBox(-0.77F, 2.621F, -0.293F, 1.54F, 1.234F, 0.585F)
                        .texOffs(247, 72).mirror(false).addBox(-0.63F, 3.755F, -0.18F, 0.448F, 0.826F, 0.36F)
                        .texOffs(252, 72).mirror(false).addBox(0.07F, 3.755F, -0.18F, 0.448F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(1.4F, 0F, -0.175F, -0.15F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 23).mirror().addBox(-1.54F, -1.2F, -1.68F, 3.08F, 2.6F, 3.36F),
                PartPose.offsetAndRotation(-5F, -9.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 8.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.5F, -13F, -0.5F, 1F, 21F, 1F)
                        .texOffs(168, 60).mirror(false).addBox(-0.75F, -11.6F, -0.75F, 1.5F, 0.9F, 1.5F)
                        .texOffs(177, 60).mirror(false).addBox(-0.75F, -7.4F, -0.75F, 1.5F, 0.9F, 1.5F)
                        .texOffs(186, 60).mirror(false).addBox(-0.75F, -3F, -0.75F, 1.5F, 0.9F, 1.5F)
                        .texOffs(195, 60).mirror(false).addBox(-0.75F, 3.6F, -0.75F, 1.5F, 0.9F, 1.5F)
                        .texOffs(204, 60).mirror(false).addBox(-0.75F, 6.4F, -0.75F, 1.5F, 0.9F, 1.5F)
                        .texOffs(213, 60).mirror(false).addBox(-0.65F, -1.4F, -0.65F, 1.3F, 0.55F, 1.3F)
                        .texOffs(222, 60).mirror(false).addBox(-0.65F, -0.5F, -0.65F, 1.3F, 0.55F, 1.3F)
                        .texOffs(231, 60).mirror(false).addBox(-0.65F, 0.4F, -0.65F, 1.3F, 0.55F, 1.3F)
                        .texOffs(240, 60).mirror(false).addBox(-0.65F, 1.3F, -0.65F, 1.3F, 0.55F, 1.3F)
                        .texOffs(0, 31).mirror(false).addBox(-1.2F, -16.4F, -1.2F, 2.4F, 2.8F, 2.4F)
                        .texOffs(13, 31).mirror(false).addBox(-0.8F, -17F, -0.8F, 1.6F, 4F, 1.6F)
                        .texOffs(167, 44).mirror(false).addBox(-1.45F, -15.8F, -0.9F, 2.9F, 1.7F, 1.8F),
                PartPose.offsetAndRotation(0F, 0.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d45 = p_weapon.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(103, 38).mirror(false).addBox(-0.35F, -3.2F, -0.35F, 0.7F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(0F, -12.4F, 0F, 0.507F, 0F, 0.214F));
        p_d45.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(178, 44).mirror(false).addBox(-0.25F, -2F, -0.25F, 0.5F, 2.1F, 0.5F),
                PartPose.offsetAndRotation(0F, -3.1F, 0F, -0.829F, 0F, -0.35F));
        PartDefinition p_d47 = p_weapon.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(108, 38).mirror(false).addBox(-0.35F, -3.2F, -0.35F, 0.7F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(0F, -12.4F, 0F, -0.214F, 0F, 0.507F));
        p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(183, 44).mirror(false).addBox(-0.25F, -2F, -0.25F, 0.5F, 2.1F, 0.5F),
                PartPose.offsetAndRotation(0F, -3.1F, 0F, 0.35F, 0F, -0.829F));
        PartDefinition p_d49 = p_weapon.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(113, 38).mirror(false).addBox(-0.35F, -3.2F, -0.35F, 0.7F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(0F, -12.4F, 0F, -0.507F, 0F, -0.214F));
        p_d49.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(188, 44).mirror(false).addBox(-0.25F, -2F, -0.25F, 0.5F, 2.1F, 0.5F),
                PartPose.offsetAndRotation(0F, -3.1F, 0F, 0.829F, 0F, 0.35F));
        PartDefinition p_d51 = p_weapon.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(118, 38).mirror(false).addBox(-0.35F, -3.2F, -0.35F, 0.7F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(0F, -12.4F, 0F, 0.214F, 0F, -0.507F));
        p_d51.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(193, 44).mirror(false).addBox(-0.25F, -2F, -0.25F, 0.5F, 2.1F, 0.5F),
                PartPose.offsetAndRotation(0F, -3.1F, 0F, -0.35F, 0F, 0.829F));
        p_weapon.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(249, 60).mirror(false).addBox(-0.1F, 0F, -0.1F, 0.2F, 1.8F, 0.2F)
                        .texOffs(198, 44).mirror(false).addBox(-0.55F, 1.7F, -0.55F, 1.1F, 1.5F, 1.1F),
                PartPose.offsetAndRotation(0.7F, -11F, -0.3F, 0F, 0F, -0.196F));
        p_weapon.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(207, 44).mirror(false).addBox(-0.1F, 0F, -0.1F, 0.2F, 2.2F, 0.2F)
                        .texOffs(212, 44).mirror(false).addBox(-0.55F, 2.1F, -0.55F, 1.1F, 1.5F, 1.1F),
                PartPose.offsetAndRotation(-0.7F, -10.6F, 0F, 0F, 0F, 0.196F));
        p_weapon.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(221, 44).mirror(false).addBox(-0.1F, 0F, -0.1F, 0.2F, 2.6F, 0.2F)
                        .texOffs(226, 44).mirror(false).addBox(-0.55F, 2.5F, -0.55F, 1.1F, 1.5F, 1.1F),
                PartPose.offsetAndRotation(0.45F, -9.6F, -0.3F, 0F, 0F, -0.126F));
        p_weapon.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(235, 44).mirror(false).addBox(-0.1F, 0F, -0.1F, 0.2F, 3F, 0.2F)
                        .texOffs(240, 44).mirror(false).addBox(-0.55F, 2.9F, -0.55F, 1.1F, 1.5F, 1.1F),
                PartPose.offsetAndRotation(-0.4F, -9.2F, 0F, 0F, 0F, 0.112F));
        PartDefinition p_d57 = p_right_arm.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(22, 31).mirror().addBox(-1.33F, 0F, -1.4F, 2.66F, 2.443F, 2.8F)
                        .texOffs(35, 31).mirror().addBox(-1.05F, 1.643F, -1.12F, 2.1F, 2.443F, 2.24F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 0F, 0F));
        PartDefinition p_d58 = p_d57.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(48, 31).mirror().addBox(-1.148F, 0F, -1.19F, 2.296F, 2.443F, 2.38F)
                        .texOffs(123, 38).mirror().addBox(-0.868F, 1.643F, -0.868F, 1.736F, 2.443F, 1.736F)
                        .texOffs(0, 50).mirror().addBox(-0.964F, -0.9F, 0.238F, 1.929F, 1.8F, 1.071F),
                PartPose.offsetAndRotation(0F, 3.887F, 0F, -0.62F, 0F, 0F));
        PartDefinition p_d59 = p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(61, 31).mirror().addBox(-1.197F, -0.4F, -1.064F, 2.394F, 2.2F, 2.261F)
                        .texOffs(0, 75).mirror().addBox(-1.33F, -0.25F, -1.649F, 2.66F, 0.44F, 0.904F)
                        .texOffs(9, 75).mirror().addBox(-1.33F, 0.267F, -1.649F, 2.66F, 0.44F, 0.904F)
                        .texOffs(18, 75).mirror().addBox(-1.33F, 0.784F, -1.649F, 2.66F, 0.44F, 0.904F)
                        .texOffs(27, 75).mirror().addBox(-1.33F, 1.301F, -1.649F, 2.66F, 0.44F, 0.904F),
                PartPose.offsetAndRotation(0F, 3.887F, 0F, 0.34F, 0F, 0F));
        p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(0, 64).mirror().addBox(-0.346F, 0F, -1.117F, 0.692F, 0.66F, 1.649F),
                PartPose.offsetAndRotation(1.117F, 0.04F, -0.798F, 0.5F, 0F, 0F));
        p_d58.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(7, 64).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-0.84F, 0.6F, 0.84F, 0.5F, 0F, 0.2F));
        p_d58.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(12, 64).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-0.84F, 1.7F, 0.84F, 0.5F, 0F, 0.2F));
        p_d58.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(17, 64).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-0.84F, 2.8F, 0.84F, 0.5F, 0F, 0.2F));
        PartDefinition p_d64 = p_right_arm.addOrReplaceChild("d64", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.7F, -1.4F, 0F, 0F, 1.571F, 0F));
        p_d64.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(9, 50).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.436F, 0.45F)
                        .texOffs(22, 64).mirror(false).addBox(-0.77F, 2.366F, -0.293F, 1.54F, 1.114F, 0.585F)
                        .texOffs(36, 75).mirror(false).addBox(-0.63F, 3.38F, -0.18F, 0.448F, 0.585F, 0.36F)
                        .texOffs(41, 75).mirror(false).addBox(0.07F, 3.38F, -0.18F, 0.448F, 0.679F, 0.36F),
                PartPose.offsetAndRotation(-1.4F, 0F, -0.175F, -0.15F, 0F, 0F));
        p_d64.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(16, 50).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.758F, 0.45F)
                        .texOffs(29, 64).mirror(false).addBox(-0.77F, 2.679F, -0.293F, 1.54F, 1.261F, 0.585F)
                        .texOffs(46, 75).mirror(false).addBox(-0.63F, 3.84F, -0.18F, 0.448F, 0.827F, 0.36F)
                        .texOffs(51, 75).mirror(false).addBox(0.07F, 3.84F, -0.18F, 0.448F, 0.834F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.15F, 0F, 0F));
        p_d64.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(23, 50).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.364F, 0.45F)
                        .texOffs(36, 64).mirror(false).addBox(-0.77F, 2.296F, -0.293F, 1.54F, 1.081F, 0.585F)
                        .texOffs(56, 75).mirror(false).addBox(-0.63F, 3.277F, -0.18F, 0.448F, 0.416F, 0.36F)
                        .texOffs(61, 75).mirror(false).addBox(0.07F, 3.277F, -0.18F, 0.448F, 0.643F, 0.36F),
                PartPose.offsetAndRotation(1.4F, 0F, -0.175F, -0.15F, 0F, 0F));
        p_body.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(43, 64).mirror(false).addBox(-2.139F, 0F, -0.45F, 4.277F, 1.493F, 0.7F),
                PartPose.offsetAndRotation(0F, -10.12F, -2.4F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(56, 64).mirror(false).addBox(-2.213F, 0F, -0.45F, 4.425F, 1.493F, 0.7F),
                PartPose.offsetAndRotation(0F, -8.706F, -2.4F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(69, 64).mirror(false).addBox(-2.287F, 0F, -0.45F, 4.573F, 1.493F, 0.7F),
                PartPose.offsetAndRotation(0F, -7.291F, -2.4F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(82, 64).mirror(false).addBox(-2.227F, 0F, -0.45F, 4.455F, 1.493F, 0.7F),
                PartPose.offsetAndRotation(0F, -5.877F, -2.4F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(95, 64).mirror(false).addBox(-2.153F, 0F, -0.45F, 4.307F, 1.493F, 0.7F),
                PartPose.offsetAndRotation(0F, -4.463F, -2.4F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(108, 64).mirror(false).addBox(-2.079F, 0F, -0.45F, 4.159F, 1.493F, 0.7F),
                PartPose.offsetAndRotation(0F, -3.049F, -2.4F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(121, 64).mirror(false).addBox(-2.005F, 0F, -0.45F, 4.011F, 1.493F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.634F, -2.4F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(30, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -9.9F, -1.92F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(37, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -9.9F, -1.92F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(44, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -9.9F, -0.608F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(51, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -9.9F, -0.608F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(58, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -9.9F, 0.704F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(65, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -9.9F, 0.704F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(72, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -8.2F, -1.264F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(79, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -8.2F, -1.264F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(86, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -8.2F, 0.048F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(93, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -8.2F, 0.048F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(100, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -8.2F, 1.36F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(107, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -8.2F, 1.36F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(114, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -6.5F, -1.92F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(121, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -6.5F, -1.92F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(128, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -6.5F, -0.608F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(135, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -6.5F, -0.608F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(142, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -6.5F, 0.704F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(149, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -6.5F, 0.704F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(156, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -4.8F, -1.264F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(163, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -4.8F, -1.264F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(170, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -4.8F, 0.048F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(177, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -4.8F, 0.048F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(184, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -4.8F, 1.36F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(191, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -4.8F, 1.36F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(198, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -3.1F, -1.92F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(205, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -3.1F, -1.92F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(212, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -3.1F, -0.608F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(219, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -3.1F, -0.608F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(226, 50).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(3.256F, -3.1F, 0.704F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(233, 50).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-3.256F, -3.1F, 0.704F, 0F, 0F, 0.18F));
        PartDefinition p_cloak = p_body.addOrReplaceChild("cloak", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        PartDefinition p_d105 = p_cloak.addOrReplaceChild("d105", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.6F, -2.8F, 0F, 0F, 0F));
        p_d105.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(134, 64).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.767F, 0.45F)
                        .texOffs(66, 75).mirror(false).addBox(-1.045F, 1.717F, -0.293F, 2.09F, 0.808F, 0.585F)
                        .texOffs(75, 75).mirror(false).addBox(-0.855F, 2.424F, -0.18F, 0.608F, 0.503F, 0.36F)
                        .texOffs(80, 75).mirror(false).addBox(0.095F, 2.424F, -0.18F, 0.608F, 0.368F, 0.36F),
                PartPose.offsetAndRotation(-2.85F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d105.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(240, 50).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 2.095F, 0.45F)
                        .texOffs(85, 75).mirror(false).addBox(-1.045F, 2.035F, -0.293F, 2.09F, 0.958F, 0.585F)
                        .texOffs(94, 75).mirror(false).addBox(-0.855F, 2.893F, -0.18F, 0.608F, 0.405F, 0.36F)
                        .texOffs(99, 75).mirror(false).addBox(0.095F, 2.893F, -0.18F, 0.608F, 0.362F, 0.36F),
                PartPose.offsetAndRotation(-0.95F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d105.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(143, 64).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.801F, 0.45F)
                        .texOffs(104, 75).mirror(false).addBox(-1.045F, 1.75F, -0.293F, 2.09F, 0.823F, 0.585F)
                        .texOffs(113, 75).mirror(false).addBox(-0.855F, 2.473F, -0.18F, 0.608F, 0.321F, 0.36F)
                        .texOffs(118, 75).mirror(false).addBox(0.095F, 2.473F, -0.18F, 0.608F, 0.391F, 0.36F),
                PartPose.offsetAndRotation(0.95F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d105.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(152, 64).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.913F, 0.45F)
                        .texOffs(123, 75).mirror(false).addBox(-1.045F, 1.859F, -0.293F, 2.09F, 0.875F, 0.585F)
                        .texOffs(132, 75).mirror(false).addBox(-0.855F, 2.633F, -0.18F, 0.608F, 0.563F, 0.36F)
                        .texOffs(137, 75).mirror(false).addBox(0.095F, 2.633F, -0.18F, 0.608F, 0.402F, 0.36F),
                PartPose.offsetAndRotation(2.85F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d110 = p_cloak.addOrReplaceChild("d110", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.6F, 2.8F, 0F, 3.142F, 0F));
        p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(161, 64).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.981F, 0.45F)
                        .texOffs(142, 75).mirror(false).addBox(-1.045F, 1.924F, -0.293F, 2.09F, 0.905F, 0.585F)
                        .texOffs(151, 75).mirror(false).addBox(-0.855F, 2.73F, -0.18F, 0.608F, 0.349F, 0.36F)
                        .texOffs(156, 75).mirror(false).addBox(0.095F, 2.73F, -0.18F, 0.608F, 0.255F, 0.36F),
                PartPose.offsetAndRotation(-2.85F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d110.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(170, 64).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.755F, 0.45F)
                        .texOffs(161, 75).mirror(false).addBox(-1.045F, 1.705F, -0.293F, 2.09F, 0.802F, 0.585F)
                        .texOffs(170, 75).mirror(false).addBox(-0.855F, 2.407F, -0.18F, 0.608F, 0.203F, 0.36F)
                        .texOffs(175, 75).mirror(false).addBox(0.095F, 2.407F, -0.18F, 0.608F, 0.401F, 0.36F),
                PartPose.offsetAndRotation(-0.95F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d110.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(179, 64).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.737F, 0.45F)
                        .texOffs(180, 75).mirror(false).addBox(-1.045F, 1.687F, -0.293F, 2.09F, 0.794F, 0.585F)
                        .texOffs(189, 75).mirror(false).addBox(-0.855F, 2.381F, -0.18F, 0.608F, 0.232F, 0.36F)
                        .texOffs(194, 75).mirror(false).addBox(0.095F, 2.381F, -0.18F, 0.608F, 0.422F, 0.36F),
                PartPose.offsetAndRotation(0.95F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d110.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(188, 64).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.895F, 0.45F)
                        .texOffs(199, 75).mirror(false).addBox(-1.045F, 1.841F, -0.293F, 2.09F, 0.866F, 0.585F)
                        .texOffs(208, 75).mirror(false).addBox(-0.855F, 2.607F, -0.18F, 0.608F, 0.216F, 0.36F)
                        .texOffs(213, 75).mirror(false).addBox(0.095F, 2.607F, -0.18F, 0.608F, 0.352F, 0.36F),
                PartPose.offsetAndRotation(2.85F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d115 = p_cloak.addOrReplaceChild("d115", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.8F, -0.6F, 0F, 0F, 1.571F, 0F));
        p_d115.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(249, 50).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.108F, 0.45F)
                        .texOffs(218, 75).mirror(false).addBox(-0.77F, 2.048F, -0.293F, 1.54F, 0.964F, 0.585F)
                        .texOffs(225, 75).mirror(false).addBox(-0.63F, 2.911F, -0.18F, 0.448F, 0.241F, 0.36F)
                        .texOffs(230, 75).mirror(false).addBox(0.07F, 2.911F, -0.18F, 0.448F, 0.358F, 0.36F),
                PartPose.offsetAndRotation(-2.1F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d115.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(0, 55).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.153F, 0.45F)
                        .texOffs(235, 75).mirror(false).addBox(-0.77F, 2.092F, -0.293F, 1.54F, 0.984F, 0.585F)
                        .texOffs(242, 75).mirror(false).addBox(-0.63F, 2.976F, -0.18F, 0.448F, 0.227F, 0.36F)
                        .texOffs(247, 75).mirror(false).addBox(0.07F, 2.976F, -0.18F, 0.448F, 0.361F, 0.36F),
                PartPose.offsetAndRotation(-0.7F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d115.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(197, 64).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 1.726F, 0.45F)
                        .texOffs(0, 78).mirror(false).addBox(-0.77F, 1.677F, -0.293F, 1.54F, 0.789F, 0.585F)
                        .texOffs(7, 78).mirror(false).addBox(-0.63F, 2.366F, -0.18F, 0.448F, 0.52F, 0.36F)
                        .texOffs(12, 78).mirror(false).addBox(0.07F, 2.366F, -0.18F, 0.448F, 0.506F, 0.36F),
                PartPose.offsetAndRotation(0.7F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d115.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(7, 55).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.116F, 0.45F)
                        .texOffs(17, 78).mirror(false).addBox(-0.77F, 2.055F, -0.293F, 1.54F, 0.967F, 0.585F)
                        .texOffs(24, 78).mirror(false).addBox(-0.63F, 2.922F, -0.18F, 0.448F, 0.415F, 0.36F)
                        .texOffs(29, 78).mirror(false).addBox(0.07F, 2.922F, -0.18F, 0.448F, 0.311F, 0.36F),
                PartPose.offsetAndRotation(2.1F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d120 = p_cloak.addOrReplaceChild("d120", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.8F, -0.6F, 0F, 0F, -1.571F, 0F));
        p_d120.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(14, 55).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.108F, 0.45F)
                        .texOffs(34, 78).mirror(false).addBox(-0.77F, 2.048F, -0.293F, 1.54F, 0.964F, 0.585F)
                        .texOffs(41, 78).mirror(false).addBox(-0.63F, 2.911F, -0.18F, 0.448F, 0.241F, 0.36F)
                        .texOffs(46, 78).mirror(false).addBox(0.07F, 2.911F, -0.18F, 0.448F, 0.358F, 0.36F),
                PartPose.offsetAndRotation(-2.1F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d120.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(21, 55).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.153F, 0.45F)
                        .texOffs(51, 78).mirror(false).addBox(-0.77F, 2.092F, -0.293F, 1.54F, 0.984F, 0.585F)
                        .texOffs(58, 78).mirror(false).addBox(-0.63F, 2.976F, -0.18F, 0.448F, 0.227F, 0.36F)
                        .texOffs(63, 78).mirror(false).addBox(0.07F, 2.976F, -0.18F, 0.448F, 0.361F, 0.36F),
                PartPose.offsetAndRotation(-0.7F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d120.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(204, 64).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 1.726F, 0.45F)
                        .texOffs(68, 78).mirror(false).addBox(-0.77F, 1.677F, -0.293F, 1.54F, 0.789F, 0.585F)
                        .texOffs(75, 78).mirror(false).addBox(-0.63F, 2.366F, -0.18F, 0.448F, 0.52F, 0.36F)
                        .texOffs(80, 78).mirror(false).addBox(0.07F, 2.366F, -0.18F, 0.448F, 0.506F, 0.36F),
                PartPose.offsetAndRotation(0.7F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d120.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(28, 55).mirror(false).addBox(-0.77F, 0F, -0.225F, 1.54F, 2.116F, 0.45F)
                        .texOffs(85, 78).mirror(false).addBox(-0.77F, 2.055F, -0.293F, 1.54F, 0.967F, 0.585F)
                        .texOffs(92, 78).mirror(false).addBox(-0.63F, 2.922F, -0.18F, 0.448F, 0.415F, 0.36F)
                        .texOffs(97, 78).mirror(false).addBox(0.07F, 2.922F, -0.18F, 0.448F, 0.311F, 0.36F),
                PartPose.offsetAndRotation(2.1F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d125 = p_cloak.addOrReplaceChild("d125", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.8F, -3.2F, 0F, 0F, 0F));
        p_d125.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(211, 64).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 1.93F, 0.45F)
                        .texOffs(102, 78).mirror(false).addBox(-1.238F, 1.875F, -0.293F, 2.475F, 0.882F, 0.585F)
                        .texOffs(111, 78).mirror(false).addBox(-1.012F, 2.657F, -0.18F, 0.72F, 0.244F, 0.36F)
                        .texOffs(116, 78).mirror(false).addBox(0.113F, 2.657F, -0.18F, 0.72F, 0.432F, 0.36F),
                PartPose.offsetAndRotation(-3.375F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d125.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(35, 55).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 2.062F, 0.45F)
                        .texOffs(121, 78).mirror(false).addBox(-1.238F, 2.003F, -0.293F, 2.475F, 0.943F, 0.585F)
                        .texOffs(130, 78).mirror(false).addBox(-1.012F, 2.846F, -0.18F, 0.72F, 0.388F, 0.36F)
                        .texOffs(135, 78).mirror(false).addBox(0.113F, 2.846F, -0.18F, 0.72F, 0.325F, 0.36F),
                PartPose.offsetAndRotation(-1.125F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d125.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(44, 55).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 2.07F, 0.45F)
                        .texOffs(140, 78).mirror(false).addBox(-1.238F, 2.01F, -0.293F, 2.475F, 0.946F, 0.585F)
                        .texOffs(149, 78).mirror(false).addBox(-1.012F, 2.857F, -0.18F, 0.72F, 0.378F, 0.36F)
                        .texOffs(154, 78).mirror(false).addBox(0.113F, 2.857F, -0.18F, 0.72F, 0.202F, 0.36F),
                PartPose.offsetAndRotation(1.125F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d125.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(220, 64).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 1.872F, 0.45F)
                        .texOffs(159, 78).mirror(false).addBox(-1.238F, 1.819F, -0.293F, 2.475F, 0.856F, 0.585F)
                        .texOffs(168, 78).mirror(false).addBox(-1.012F, 2.575F, -0.18F, 0.72F, 0.214F, 0.36F)
                        .texOffs(173, 78).mirror(false).addBox(0.113F, 2.575F, -0.18F, 0.72F, 0.222F, 0.36F),
                PartPose.offsetAndRotation(3.375F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d130 = p_cloak.addOrReplaceChild("d130", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.8F, 3.2F, 0F, 3.142F, 0F));
        p_d130.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(229, 64).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 1.91F, 0.45F)
                        .texOffs(178, 78).mirror(false).addBox(-1.238F, 1.856F, -0.293F, 2.475F, 0.873F, 0.585F)
                        .texOffs(187, 78).mirror(false).addBox(-1.012F, 2.629F, -0.18F, 0.72F, 0.368F, 0.36F)
                        .texOffs(192, 78).mirror(false).addBox(0.113F, 2.629F, -0.18F, 0.72F, 0.344F, 0.36F),
                PartPose.offsetAndRotation(-3.375F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d130.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(238, 64).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 1.865F, 0.45F)
                        .texOffs(197, 78).mirror(false).addBox(-1.238F, 1.812F, -0.293F, 2.475F, 0.853F, 0.585F)
                        .texOffs(206, 78).mirror(false).addBox(-1.012F, 2.565F, -0.18F, 0.72F, 0.341F, 0.36F)
                        .texOffs(211, 78).mirror(false).addBox(0.113F, 2.565F, -0.18F, 0.72F, 0.434F, 0.36F),
                PartPose.offsetAndRotation(-1.125F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d130.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(247, 64).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 1.964F, 0.45F)
                        .texOffs(216, 78).mirror(false).addBox(-1.238F, 1.908F, -0.293F, 2.475F, 0.898F, 0.585F)
                        .texOffs(225, 78).mirror(false).addBox(-1.012F, 2.706F, -0.18F, 0.72F, 0.426F, 0.36F)
                        .texOffs(230, 78).mirror(false).addBox(0.113F, 2.706F, -0.18F, 0.72F, 0.191F, 0.36F),
                PartPose.offsetAndRotation(1.125F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d130.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(0, 68).mirror(false).addBox(-1.238F, 0F, -0.225F, 2.475F, 1.941F, 0.45F)
                        .texOffs(235, 78).mirror(false).addBox(-1.238F, 1.886F, -0.293F, 2.475F, 0.888F, 0.585F)
                        .texOffs(244, 78).mirror(false).addBox(-1.012F, 2.673F, -0.18F, 0.72F, 0.313F, 0.36F)
                        .texOffs(249, 78).mirror(false).addBox(0.113F, 2.673F, -0.18F, 0.72F, 0.241F, 0.36F),
                PartPose.offsetAndRotation(3.375F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d135 = p_cloak.addOrReplaceChild("d135", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.5F, 0.8F, 0F, 0F, 1.571F, 0F));
        p_d135.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(9, 68).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 1.863F, 0.45F)
                        .texOffs(0, 81).mirror(false).addBox(-0.88F, 1.809F, -0.293F, 1.76F, 0.851F, 0.585F)
                        .texOffs(7, 81).mirror(false).addBox(-0.72F, 2.561F, -0.18F, 0.512F, 0.397F, 0.36F)
                        .texOffs(12, 81).mirror(false).addBox(0.08F, 2.561F, -0.18F, 0.512F, 0.534F, 0.36F),
                PartPose.offsetAndRotation(-2.4F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d135.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(16, 68).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 1.856F, 0.45F)
                        .texOffs(17, 81).mirror(false).addBox(-0.88F, 1.803F, -0.293F, 1.76F, 0.848F, 0.585F)
                        .texOffs(24, 81).mirror(false).addBox(-0.72F, 2.551F, -0.18F, 0.512F, 0.378F, 0.36F)
                        .texOffs(29, 81).mirror(false).addBox(0.08F, 2.551F, -0.18F, 0.512F, 0.408F, 0.36F),
                PartPose.offsetAndRotation(-0.8F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d135.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(53, 55).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 2.003F, 0.45F)
                        .texOffs(34, 81).mirror(false).addBox(-0.88F, 1.946F, -0.293F, 1.76F, 0.916F, 0.585F)
                        .texOffs(41, 81).mirror(false).addBox(-0.72F, 2.762F, -0.18F, 0.512F, 0.379F, 0.36F)
                        .texOffs(46, 81).mirror(false).addBox(0.08F, 2.762F, -0.18F, 0.512F, 0.424F, 0.36F),
                PartPose.offsetAndRotation(0.8F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d135.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(23, 68).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 1.684F, 0.45F)
                        .texOffs(51, 81).mirror(false).addBox(-0.88F, 1.636F, -0.293F, 1.76F, 0.77F, 0.585F)
                        .texOffs(58, 81).mirror(false).addBox(-0.72F, 2.305F, -0.18F, 0.512F, 0.223F, 0.36F)
                        .texOffs(63, 81).mirror(false).addBox(0.08F, 2.305F, -0.18F, 0.512F, 0.301F, 0.36F),
                PartPose.offsetAndRotation(2.4F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d140 = p_cloak.addOrReplaceChild("d140", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.5F, 0.8F, 0F, 0F, -1.571F, 0F));
        p_d140.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(30, 68).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 1.975F, 0.45F)
                        .texOffs(68, 81).mirror(false).addBox(-0.88F, 1.919F, -0.293F, 1.76F, 0.903F, 0.585F)
                        .texOffs(75, 81).mirror(false).addBox(-0.72F, 2.722F, -0.18F, 0.512F, 0.392F, 0.36F)
                        .texOffs(80, 81).mirror(false).addBox(0.08F, 2.722F, -0.18F, 0.512F, 0.326F, 0.36F),
                PartPose.offsetAndRotation(-2.4F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d140.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(37, 68).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 1.783F, 0.45F)
                        .texOffs(85, 81).mirror(false).addBox(-0.88F, 1.732F, -0.293F, 1.76F, 0.815F, 0.585F)
                        .texOffs(92, 81).mirror(false).addBox(-0.72F, 2.447F, -0.18F, 0.512F, 0.422F, 0.36F)
                        .texOffs(97, 81).mirror(false).addBox(0.08F, 2.447F, -0.18F, 0.512F, 0.212F, 0.36F),
                PartPose.offsetAndRotation(-0.8F, 0F, 0.175F, -0.28F, 0F, 0F));
        p_d140.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(60, 55).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 2.093F, 0.45F)
                        .texOffs(102, 81).mirror(false).addBox(-0.88F, 2.033F, -0.293F, 1.76F, 0.957F, 0.585F)
                        .texOffs(109, 81).mirror(false).addBox(-0.72F, 2.89F, -0.18F, 0.512F, 0.502F, 0.36F)
                        .texOffs(114, 81).mirror(false).addBox(0.08F, 2.89F, -0.18F, 0.512F, 0.285F, 0.36F),
                PartPose.offsetAndRotation(0.8F, 0F, -0.175F, -0.28F, 0F, 0F));
        p_d140.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(44, 68).mirror(false).addBox(-0.88F, 0F, -0.225F, 1.76F, 1.977F, 0.45F)
                        .texOffs(119, 81).mirror(false).addBox(-0.88F, 1.92F, -0.293F, 1.76F, 0.904F, 0.585F)
                        .texOffs(126, 81).mirror(false).addBox(-0.72F, 2.724F, -0.18F, 0.512F, 0.561F, 0.36F)
                        .texOffs(131, 81).mirror(false).addBox(0.08F, 2.724F, -0.18F, 0.512F, 0.364F, 0.36F),
                PartPose.offsetAndRotation(2.4F, 0F, 0.175F, -0.28F, 0F, 0F));
        PartDefinition p_d145 = p_cloak.addOrReplaceChild("d145", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 1.2F, 3F, 0F, 0F, 0F));
        p_d145.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(104, 0).mirror(false).addBox(-0.825F, 0F, -0.225F, 1.65F, 8.237F, 0.45F)
                        .texOffs(132, 38).mirror(false).addBox(-0.9F, 8.002F, -0.293F, 1.8F, 3.766F, 0.585F)
                        .texOffs(51, 68).mirror(false).addBox(-0.675F, 11.667F, -0.18F, 0.48F, 1.064F, 0.36F)
                        .texOffs(56, 68).mirror(false).addBox(0.075F, 11.667F, -0.18F, 0.48F, 1.581F, 0.36F),
                PartPose.offsetAndRotation(-3.75F, 0F, -0.175F, 0.1F, 0F, 0.104F));
        p_d145.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(111, 0).mirror(false).addBox(-0.825F, 0F, -0.225F, 1.65F, 8.437F, 0.45F)
                        .texOffs(139, 38).mirror(false).addBox(-0.9F, 8.196F, -0.293F, 1.8F, 3.857F, 0.585F)
                        .texOffs(136, 81).mirror(false).addBox(-0.675F, 11.953F, -0.18F, 0.48F, 0.999F, 0.36F)
                        .texOffs(61, 68).mirror(false).addBox(0.075F, 11.953F, -0.18F, 0.48F, 1.59F, 0.36F),
                PartPose.offsetAndRotation(-2.25F, 0F, 0.175F, 0.1F, 0F, 0.062F));
        p_d145.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(164, 0).mirror(false).addBox(-0.825F, 0F, -0.225F, 1.65F, 6.553F, 0.45F)
                        .texOffs(67, 55).mirror(false).addBox(-0.9F, 6.366F, -0.293F, 1.8F, 2.996F, 0.585F)
                        .texOffs(74, 55).mirror(false).addBox(-0.675F, 9.261F, -0.18F, 0.48F, 2.294F, 0.36F)
                        .texOffs(79, 55).mirror(false).addBox(0.075F, 9.261F, -0.18F, 0.48F, 2.232F, 0.36F),
                PartPose.offsetAndRotation(-0.75F, 0F, -0.175F, 0.1F, 0F, 0.021F));
        p_d145.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(118, 0).mirror(false).addBox(-0.825F, 0F, -0.225F, 1.65F, 8.272F, 0.45F)
                        .texOffs(146, 38).mirror(false).addBox(-0.9F, 8.036F, -0.293F, 1.8F, 3.781F, 0.585F)
                        .texOffs(66, 68).mirror(false).addBox(-0.675F, 11.717F, -0.18F, 0.48F, 1.829F, 0.36F)
                        .texOffs(71, 68).mirror(false).addBox(0.075F, 11.717F, -0.18F, 0.48F, 1.37F, 0.36F),
                PartPose.offsetAndRotation(0.75F, 0F, 0.175F, 0.1F, 0F, -0.021F));
        p_d145.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(125, 0).mirror(false).addBox(-0.825F, 0F, -0.225F, 1.65F, 8.394F, 0.45F)
                        .texOffs(153, 38).mirror(false).addBox(-0.9F, 8.154F, -0.293F, 1.8F, 3.837F, 0.585F)
                        .texOffs(76, 68).mirror(false).addBox(-0.675F, 11.891F, -0.18F, 0.48F, 1.069F, 0.36F)
                        .texOffs(81, 68).mirror(false).addBox(0.075F, 11.891F, -0.18F, 0.48F, 1.26F, 0.36F),
                PartPose.offsetAndRotation(2.25F, 0F, -0.175F, 0.1F, 0F, -0.062F));
        p_d145.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(171, 0).mirror(false).addBox(-0.825F, 0F, -0.225F, 1.65F, 6.53F, 0.45F)
                        .texOffs(84, 55).mirror(false).addBox(-0.9F, 6.343F, -0.293F, 1.8F, 2.985F, 0.585F)
                        .texOffs(91, 55).mirror(false).addBox(-0.675F, 9.228F, -0.18F, 0.48F, 2.344F, 0.36F)
                        .texOffs(96, 55).mirror(false).addBox(0.075F, 9.228F, -0.18F, 0.48F, 2.305F, 0.36F),
                PartPose.offsetAndRotation(3.75F, 0F, 0.175F, 0.1F, 0F, -0.104F));
        PartDefinition p_d152 = p_cloak.addOrReplaceChild("d152", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.2F, 2F, -3.1F, 0F, 0F, 0F));
        p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(178, 0).mirror(false).addBox(-0.715F, 0F, -0.225F, 1.43F, 6.499F, 0.45F)
                        .texOffs(101, 55).mirror(false).addBox(-0.715F, 6.314F, -0.293F, 1.43F, 2.971F, 0.585F)
                        .texOffs(86, 68).mirror(false).addBox(-0.585F, 9.185F, -0.18F, 0.416F, 1.146F, 0.36F)
                        .texOffs(141, 81).mirror(false).addBox(0.065F, 9.185F, -0.18F, 0.416F, 0.838F, 0.36F),
                PartPose.offsetAndRotation(-0.65F, 0F, -0.175F, -0.05F, 0F, 0F));
        p_d152.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(17, 23).mirror(false).addBox(-0.715F, 0F, -0.225F, 1.43F, 5.758F, 0.45F)
                        .texOffs(108, 55).mirror(false).addBox(-0.715F, 5.593F, -0.293F, 1.43F, 2.632F, 0.585F)
                        .texOffs(146, 81).mirror(false).addBox(-0.585F, 8.125F, -0.18F, 0.416F, 0.665F, 0.36F)
                        .texOffs(91, 68).mirror(false).addBox(0.065F, 8.125F, -0.18F, 0.416F, 1.316F, 0.36F),
                PartPose.offsetAndRotation(0.65F, 0F, 0.175F, -0.05F, 0F, 0F));
        PartDefinition p_d155 = p_cloak.addOrReplaceChild("d155", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.2F, 2F, -3.1F, 0F, 0F, 0F));
        p_d155.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(185, 0).mirror(false).addBox(-0.715F, 0F, -0.225F, 1.43F, 6.755F, 0.45F)
                        .texOffs(160, 38).mirror(false).addBox(-0.715F, 6.562F, -0.293F, 1.43F, 3.088F, 0.585F)
                        .texOffs(151, 81).mirror(false).addBox(-0.585F, 9.55F, -0.18F, 0.416F, 0.854F, 0.36F)
                        .texOffs(96, 68).mirror(false).addBox(0.065F, 9.55F, -0.18F, 0.416F, 1.511F, 0.36F),
                PartPose.offsetAndRotation(-0.65F, 0F, -0.175F, -0.05F, 0F, 0F));
        p_d155.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(132, 0).mirror(false).addBox(-0.715F, 0F, -0.225F, 1.43F, 7.217F, 0.45F)
                        .texOffs(167, 38).mirror(false).addBox(-0.715F, 7.011F, -0.293F, 1.43F, 3.299F, 0.585F)
                        .texOffs(101, 68).mirror(false).addBox(-0.585F, 10.21F, -0.18F, 0.416F, 1.36F, 0.36F)
                        .texOffs(106, 68).mirror(false).addBox(0.065F, 10.21F, -0.18F, 0.416F, 1.136F, 0.36F),
                PartPose.offsetAndRotation(0.65F, 0F, 0.175F, -0.05F, 0F, 0F));
        p_cloak.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(156, 81).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(161, 81).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(-2.796F, 2.18F, -3.7F, 0F, 0F, 0F));
        p_cloak.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(166, 81).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(171, 81).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(-2.152F, 2.715F, -3.7F, 0F, 0F, 0F));
        p_cloak.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(176, 81).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(181, 81).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(-1.168F, 3.074F, -3.7F, 0F, 0F, 0F));
        p_cloak.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(186, 81).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(191, 81).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(0F, 3.2F, -3.7F, 0F, 0F, 0F));
        p_cloak.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(196, 81).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(201, 81).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(1.168F, 3.074F, -3.7F, 0F, 0F, 0F));
        p_cloak.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(206, 81).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(211, 81).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(2.152F, 2.715F, -3.7F, 0F, 0F, 0F));
        p_cloak.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(216, 81).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(221, 81).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(2.796F, 2.18F, -3.7F, 0F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(24, 23).mirror(false).addBox(-1.4F, -1.4F, 0F, 2.8F, 2.8F, 4F)
                        .texOffs(74, 31).mirror(false).addBox(-1.736F, -0.84F, 0.2F, 3.472F, 1.82F, 3.6F)
                        .texOffs(174, 38).mirror(false).addBox(-0.952F, 1.176F, 0.1F, 1.904F, 0.5F, 3.8F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.5F, 0F, 0F));
        p_tail1.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(111, 68).mirror(false).addBox(-0.77F, -0.5F, -0.446F, 1.54F, 0.6F, 1.485F)
                        .texOffs(120, 68).mirror(false).addBox(-0.585F, -0.675F, 0F, 1.17F, 0.25F, 1.069F)
                        .texOffs(226, 81).mirror(false).addBox(-0.216F, -1.58F, 0.074F, 0.431F, 0.98F, 0.594F),
                PartPose.offsetAndRotation(0F, -1.4F, 0.8F, -0.25F, 0F, 0F));
        p_tail1.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(129, 68).mirror(false).addBox(-0.77F, -0.5F, -0.446F, 1.54F, 0.6F, 1.485F)
                        .texOffs(138, 68).mirror(false).addBox(-0.585F, -0.675F, 0F, 1.17F, 0.25F, 1.069F)
                        .texOffs(231, 81).mirror(false).addBox(-0.216F, -1.58F, 0.074F, 0.431F, 0.98F, 0.594F),
                PartPose.offsetAndRotation(0F, -1.4F, 3F, -0.25F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(39, 23).mirror(false).addBox(-1.05F, -1.05F, 0F, 2.1F, 2.1F, 4F)
                        .texOffs(91, 31).mirror(false).addBox(-1.302F, -0.63F, 0.2F, 2.604F, 1.365F, 3.6F)
                        .texOffs(187, 38).mirror(false).addBox(-0.714F, 0.882F, 0.1F, 1.428F, 0.5F, 3.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.7F, -0.12F, 0F, 0F));
        p_tail2.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(147, 68).mirror(false).addBox(-0.577F, -0.5F, -0.446F, 1.155F, 0.6F, 1.485F)
                        .texOffs(156, 68).mirror(false).addBox(-0.439F, -0.675F, 0F, 0.878F, 0.25F, 1.069F)
                        .texOffs(236, 81).mirror(false).addBox(-0.162F, -1.335F, 0.074F, 0.323F, 0.735F, 0.594F),
                PartPose.offsetAndRotation(0F, -1.05F, 0.8F, -0.25F, 0F, 0F));
        p_tail2.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(163, 68).mirror(false).addBox(-0.577F, -0.5F, -0.446F, 1.155F, 0.6F, 1.485F)
                        .texOffs(172, 68).mirror(false).addBox(-0.439F, -0.675F, 0F, 0.878F, 0.25F, 1.069F)
                        .texOffs(241, 81).mirror(false).addBox(-0.162F, -1.335F, 0.074F, 0.323F, 0.735F, 0.594F),
                PartPose.offsetAndRotation(0F, -1.05F, 3F, -0.25F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(106, 31).mirror(false).addBox(-0.7F, -0.7F, 0F, 1.4F, 1.4F, 4F)
                        .texOffs(200, 38).mirror(false).addBox(-0.868F, -0.42F, 0.2F, 1.736F, 0.91F, 3.6F)
                        .texOffs(213, 38).mirror(false).addBox(-0.476F, 0.588F, 0.1F, 0.952F, 0.5F, 3.8F)
                        .texOffs(179, 68).mirror(false).addBox(-0.35F, -0.35F, 3.7F, 0.7F, 0.7F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 3.7F, -0.12F, 0F, 0F));
        p_tail3.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(186, 68).mirror(false).addBox(-0.385F, -0.5F, -0.446F, 0.77F, 0.6F, 1.485F)
                        .texOffs(193, 68).mirror(false).addBox(-0.293F, -0.675F, 0F, 0.585F, 0.25F, 1.069F)
                        .texOffs(246, 81).mirror(false).addBox(-0.108F, -1.09F, 0.074F, 0.216F, 0.49F, 0.594F),
                PartPose.offsetAndRotation(0F, -0.7F, 0.8F, -0.25F, 0F, 0F));
        p_tail3.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(200, 68).mirror(false).addBox(-0.385F, -0.5F, -0.446F, 0.77F, 0.6F, 1.485F)
                        .texOffs(207, 68).mirror(false).addBox(-0.293F, -0.675F, 0F, 0.585F, 0.25F, 1.069F)
                        .texOffs(251, 81).mirror(false).addBox(-0.108F, -1.09F, 0.074F, 0.216F, 0.49F, 0.594F),
                PartPose.offsetAndRotation(0F, -0.7F, 3F, -0.25F, 0F, 0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.2F, 15F, 0F, 0F, 0F, 0F));
        PartDefinition p_d171 = p_left_leg.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(54, 23).mirror(false).addBox(-1.628F, 0F, -1.938F, 3.255F, 2.314F, 3.875F)
                        .texOffs(71, 23).mirror(false).addBox(-1.317F, 1.514F, -1.55F, 2.635F, 2.314F, 3.1F)
                        .texOffs(119, 31).mirror(false).addBox(0.93F, 0.2F, -1.395F, 0.93F, 2.34F, 2.79F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.42F, 0F, 0F));
        PartDefinition p_d172 = p_d171.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(128, 31).mirror(false).addBox(-1.24F, 0F, -1.317F, 2.48F, 2.055F, 2.635F)
                        .texOffs(224, 38).mirror(false).addBox(-0.93F, 1.255F, -0.93F, 1.86F, 2.055F, 1.86F),
                PartPose.offsetAndRotation(0F, 3.629F, 0F, 1.04F, 0F, 0F));
        PartDefinition p_d173 = p_d172.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(115, 55).mirror(false).addBox(-0.93F, 0F, -0.961F, 1.86F, 1.537F, 1.922F)
                        .texOffs(233, 38).mirror(false).addBox(-1.023F, 0.737F, -1.085F, 2.046F, 1.537F, 2.17F),
                PartPose.offsetAndRotation(0F, 3.11F, 0F, -0.96F, 0F, 0F));
        p_d173.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(141, 31).mirror(false).addBox(-1.627F, 0F, -1.883F, 3.255F, 1.2F, 3.139F)
                        .texOffs(124, 55).mirror(false).addBox(-1.877F, 0.336F, -2.804F, 1.172F, 0.864F, 2.093F)
                        .texOffs(214, 68).mirror(false).addBox(-1.576F, 0.696F, -3.684F, 0.568F, 0.504F, 1.1F)
                        .texOffs(135, 55).mirror(false).addBox(-0.586F, 0.336F, -3.055F, 1.172F, 0.864F, 2.093F)
                        .texOffs(221, 68).mirror(false).addBox(-0.284F, 0.696F, -3.935F, 0.568F, 0.504F, 1.1F)
                        .texOffs(146, 55).mirror(false).addBox(0.706F, 0.336F, -2.804F, 1.172F, 0.864F, 2.093F)
                        .texOffs(228, 68).mirror(false).addBox(1.008F, 0.696F, -3.684F, 0.568F, 0.504F, 1.1F),
                PartPose.offsetAndRotation(0F, 2.074F, 0F, 0.34F, 0F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.2F, 15F, 0F, 0F, 0F, 0F));
        PartDefinition p_d175 = p_right_leg.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(86, 23).mirror().addBox(-1.628F, 0F, -1.938F, 3.255F, 2.314F, 3.875F)
                        .texOffs(103, 23).mirror().addBox(-1.317F, 1.514F, -1.55F, 2.635F, 2.314F, 3.1F)
                        .texOffs(158, 31).mirror().addBox(-1.86F, 0.2F, -1.395F, 0.93F, 2.34F, 2.79F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.42F, 0F, 0F));
        PartDefinition p_d176 = p_d175.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(167, 31).mirror().addBox(-1.24F, 0F, -1.317F, 2.48F, 2.055F, 2.635F)
                        .texOffs(246, 38).mirror().addBox(-0.93F, 1.255F, -0.93F, 1.86F, 2.055F, 1.86F),
                PartPose.offsetAndRotation(0F, 3.629F, 0F, 1.04F, 0F, 0F));
        PartDefinition p_d177 = p_d176.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(157, 55).mirror().addBox(-0.93F, 0F, -0.961F, 1.86F, 1.537F, 1.922F)
                        .texOffs(0, 44).mirror().addBox(-1.023F, 0.737F, -1.085F, 2.046F, 1.537F, 2.17F),
                PartPose.offsetAndRotation(0F, 3.11F, 0F, -0.96F, 0F, 0F));
        p_d177.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(180, 31).mirror().addBox(-1.627F, 0F, -1.883F, 3.255F, 1.2F, 3.139F)
                        .texOffs(166, 55).mirror().addBox(-1.877F, 0.336F, -2.804F, 1.172F, 0.864F, 2.093F)
                        .texOffs(235, 68).mirror().addBox(-1.576F, 0.696F, -3.684F, 0.568F, 0.504F, 1.1F)
                        .texOffs(177, 55).mirror().addBox(-0.586F, 0.336F, -3.055F, 1.172F, 0.864F, 2.093F)
                        .texOffs(242, 68).mirror().addBox(-0.284F, 0.696F, -3.935F, 0.568F, 0.504F, 1.1F)
                        .texOffs(188, 55).mirror().addBox(0.706F, 0.336F, -2.804F, 1.172F, 0.864F, 2.093F)
                        .texOffs(249, 68).mirror().addBox(1.008F, 0.696F, -3.684F, 0.568F, 0.504F, 1.1F),
                PartPose.offsetAndRotation(0F, 2.074F, 0F, 0.34F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "lay_clutch" -> Style.RAISE;
            case "staff_jab" -> Style.THRUST;
            default -> null;
        };
    }

    @Override
    protected float armSwing(ScalekinBroodPriestEntity e) {
        return 0.3F;
    }

    @Override
    protected void poseState(ScalekinBroodPriestEntity e, float age, float walk) {
        rightArm.xRot -= 0.55F + Math.max(0F, Mth.sin(age * 0.6662F * 0.5F)) * 0.25F * walk;   // staff planted ahead
        if (weapon != null) weapon.xRot += 0.55F;                          // keep the staff upright
        cloak.xRot -= Math.max(0F, body.xRot) * 0.5F + walk * 0.12F;       // the hem hangs and trails
        head.xRot -= 0.2F;
    }
}
