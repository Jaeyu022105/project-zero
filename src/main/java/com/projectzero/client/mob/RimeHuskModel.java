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
import com.projectzero.mobs.undead.RimeHuskEntity;

/**
 * Rime Husk (built in {@code tools/mobs/round2.py}): a stiff, stooped shamble with the arms reaching ahead; thawed
 * ({@code STATE_THAWED}) the icicles have dropped off and it slumps. Attacks: {@code rime_claw} (a wide rake) and
 * {@code frost_breath} (head back, then the jaw drops open).
 */
public class RimeHuskModel extends Round2BipedModel<RimeHuskEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("rime_husk"), "main");

    private final ModelPart icicles, leftIce, rightIce;

    public RimeHuskModel(ModelPart root) {
        super(root);
        icicles = jaw.getChild("icicles");
        leftIce = leftArm.getChild("left_icicles");
        rightIce = rightArm.getChild("right_icicles");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(15, 12).mirror(false).addBox(-3.52F, -12F, -1.9F, 7.04F, 2.16F, 3.8F)
                        .texOffs(0, 0).mirror(false).addBox(-2.72F, -10.32F, -1.5F, 5.44F, 6.72F, 3.2F)
                        .texOffs(40, 12).mirror(false).addBox(-2.16F, -4.32F, -1.3F, 4.32F, 3.12F, 2.8F)
                        .texOffs(57, 12).mirror(false).addBox(-3.04F, -1.92F, -1.8F, 6.08F, 2.04F, 3.6F)
                        .texOffs(80, 29).mirror(false).addBox(2.99F, -10.3F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(91, 29).mirror().addBox(-3.69F, -10.3F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(73, 93).mirror(false).addBox(-3.14F, -10.5F, 1.5F, 6.28F, 0.7F, 0.6F)
                        .texOffs(102, 29).mirror(false).addBox(2.79F, -8.92F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(113, 29).mirror().addBox(-3.49F, -8.92F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(90, 93).mirror(false).addBox(-2.94F, -9.12F, 1.5F, 5.88F, 0.7F, 0.6F)
                        .texOffs(0, 36).mirror(false).addBox(2.59F, -7.54F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(11, 36).mirror().addBox(-3.29F, -7.54F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(105, 93).mirror(false).addBox(-2.74F, -7.74F, 1.5F, 5.48F, 0.7F, 0.6F)
                        .texOffs(22, 36).mirror(false).addBox(2.39F, -6.16F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(33, 36).mirror().addBox(-3.09F, -6.16F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(0, 97).mirror(false).addBox(-2.54F, -6.36F, 1.5F, 5.08F, 0.7F, 0.6F)
                        .texOffs(80, 12).mirror(false).addBox(-0.5F, -10.08F, -2.15F, 1F, 5.04F, 0.6F)
                        .texOffs(15, 97).mirror(false).addBox(-0.5F, -11.28F, 1.8F, 1F, 1F, 1F)
                        .texOffs(20, 97).mirror(false).addBox(-0.5F, -9.36F, 1.8F, 1F, 1F, 1F)
                        .texOffs(25, 97).mirror(false).addBox(-0.5F, -7.44F, 1.8F, 1F, 1F, 1F)
                        .texOffs(30, 97).mirror(false).addBox(-0.5F, -5.52F, 1.8F, 1F, 1F, 1F)
                        .texOffs(35, 97).mirror(false).addBox(-0.5F, -3.6F, 1.8F, 1F, 1F, 1F)
                        .texOffs(40, 97).mirror(false).addBox(-0.5F, -1.68F, 1.8F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 12F, 0F, 0.22F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(21, 0).mirror(false).addBox(-2.8F, -6.5F, -2.7F, 5.6F, 4.03F, 5.6F)
                        .texOffs(85, 12).mirror(false).addBox(-2.3F, -2.73F, -2.6F, 4.6F, 1.95F, 4.6F)
                        .texOffs(44, 36).mirror(false).addBox(-1.6F, -1.2F, -1.2F, 3.2F, 1.6F, 2.6F)
                        .texOffs(107, 64).mirror(false).addBox(1.568F, -2.08F, -2.82F, 0.896F, 1.3F, 0.4F)
                        .texOffs(59, 36).mirror(false).addBox(2.016F, -1.69F, -2.6F, 0.952F, 1.69F, 2.7F)
                        .texOffs(112, 64).mirror().addBox(-2.464F, -2.08F, -2.82F, 0.896F, 1.3F, 0.4F)
                        .texOffs(68, 36).mirror().addBox(-2.968F, -1.69F, -2.6F, 0.952F, 1.69F, 2.7F)
                        .texOffs(45, 97).mirror(false).addBox(-1.5F, -1.105F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(50, 97).mirror(false).addBox(-0.98F, -1.105F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(55, 97).mirror(false).addBox(-0.46F, -1.105F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(60, 97).mirror(false).addBox(0.06F, -1.105F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(65, 97).mirror(false).addBox(0.58F, -1.105F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(70, 97).mirror(false).addBox(1.1F, -1.105F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(69, 0).mirror(false).addBox(-3.1F, -7.2F, -3F, 6.2F, 1.9F, 6.2F)
                        .texOffs(83, 21).mirror(false).addBox(-2.5F, -7.9F, -2.2F, 5F, 1F, 4.8F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(117, 64).mirror(false).addBox(-1.075F, -0.85F, -0.25F, 2.15F, 1.8F, 1F)
                        .texOffs(75, 97).mirror(false).addBox(-0.675F, -0.5F, -0.6F, 1.35F, 1F, 0.6F),
                PartPose.offsetAndRotation(1.344F, -3.64F, -2.7F, 0F, -0.12F, -0.18F));
        p_head.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(0, 69).mirror(false).addBox(-1.375F, -0.75F, -0.95F, 2.75F, 1F, 1.9F)
                        .texOffs(11, 69).mirror(false).addBox(-0.775F, -1.25F, -0.4F, 1.75F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(1.344F, -4.49F, -2.8F, 0.12F, -0.12F, -0.28F));
        p_head.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(20, 69).mirror(false).addBox(-0.84F, -0.4F, -0.45F, 1.68F, 0.9F, 1.2F),
                PartPose.offsetAndRotation(1.68F, -2.535F, -2.7F, 0.1F, -0.35F, 0.2F));
        p_head.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(122, 48).mirror(false).addBox(-0.2F, -0.72F, -0.4F, 0.68F, 1.6F, 1.04F)
                        .texOffs(82, 97).mirror(false).addBox(0.38F, -0.4F, -0.24F, 0.2F, 0.88F, 0.56F),
                PartPose.offsetAndRotation(2.8F, -3.44F, 0.27F, 0F, -0.35F, 0F));
        p_head.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(29, 69).mirror().addBox(-1.075F, -0.85F, -0.25F, 2.15F, 1.8F, 1F)
                        .texOffs(87, 97).mirror().addBox(-0.675F, -0.5F, -0.6F, 1.35F, 1F, 0.6F),
                PartPose.offsetAndRotation(-1.344F, -3.64F, -2.7F, 0F, 0.12F, 0.18F));
        p_head.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(38, 69).mirror().addBox(-1.375F, -0.75F, -0.95F, 2.75F, 1F, 1.9F)
                        .texOffs(49, 69).mirror().addBox(-0.775F, -1.25F, -0.4F, 1.75F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-1.344F, -4.49F, -2.8F, 0.12F, 0.12F, 0.28F));
        p_head.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(58, 69).mirror().addBox(-0.84F, -0.4F, -0.45F, 1.68F, 0.9F, 1.2F),
                PartPose.offsetAndRotation(-1.68F, -2.535F, -2.7F, 0.1F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(0, 54).mirror().addBox(-0.48F, -0.72F, -0.4F, 0.68F, 1.6F, 1.04F)
                        .texOffs(94, 97).mirror().addBox(-0.58F, -0.4F, -0.24F, 0.2F, 0.88F, 0.56F),
                PartPose.offsetAndRotation(-2.8F, -3.44F, 0.27F, 0F, 0.35F, 0F));
        p_head.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(67, 69).mirror(false).addBox(-0.248F, 0F, -0.413F, 0.495F, 1.43F, 0.55F)
                        .texOffs(99, 97).mirror(false).addBox(-0.385F, 0.975F, -0.55F, 0.77F, 0.65F, 0.66F),
                PartPose.offsetAndRotation(0F, -3.84F, -2.7F, -0.22F, 0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(104, 21).mirror(false).addBox(-2.2F, 0.3F, -1.9F, 4.4F, 1.2F, 3.4F)
                        .texOffs(7, 54).mirror(false).addBox(-1.5F, 0.2F, -1.6F, 3F, 0.5F, 3F)
                        .texOffs(104, 97).mirror(false).addBox(-1.1F, 0.9F, -2.3F, 2.2F, 0.9F, 0.9F)
                        .texOffs(113, 97).mirror(false).addBox(-1.3F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(118, 97).mirror(false).addBox(-0.76F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(123, 97).mirror(false).addBox(-0.22F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(0, 100).mirror(false).addBox(0.32F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(5, 100).mirror(false).addBox(0.86F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(77, 36).mirror(false).addBox(1.7F, -1.4F, 0.2F, 0.7F, 2.2F, 1.2F)
                        .texOffs(84, 36).mirror().addBox(-2.4F, -1.4F, 0.2F, 0.7F, 2.2F, 1.2F),
                PartPose.offsetAndRotation(0F, -1.6F, -1F, 0.2F, 0F, 0F));
        p_jaw.addOrReplaceChild("icicles", CubeListBuilder.create()
                        .texOffs(72, 69).mirror(false).addBox(-2.18F, -0.2F, 0.02F, 0.76F, 1.44F, 0.76F)
                        .texOffs(77, 69).mirror(false).addBox(-2F, 1.2F, 0.2F, 0.4F, 1.2F, 0.4F)
                        .texOffs(82, 69).mirror(false).addBox(-1.58F, -0.2F, -1.08F, 0.76F, 1.92F, 0.76F)
                        .texOffs(87, 69).mirror(false).addBox(-1.4F, 1.6F, -0.9F, 0.4F, 1.6F, 0.4F)
                        .texOffs(20, 54).mirror(false).addBox(-0.78F, -0.2F, -1.38F, 0.76F, 2.64F, 0.76F)
                        .texOffs(25, 54).mirror(false).addBox(-0.6F, 2.2F, -1.2F, 0.4F, 2.2F, 0.4F)
                        .texOffs(30, 54).mirror(false).addBox(0.02F, -0.2F, -1.28F, 0.76F, 2.04F, 0.76F)
                        .texOffs(92, 69).mirror(false).addBox(0.2F, 1.7F, -1.1F, 0.4F, 1.7F, 0.4F)
                        .texOffs(97, 69).mirror(false).addBox(0.72F, -0.2F, -1.08F, 0.76F, 1.68F, 0.76F)
                        .texOffs(102, 69).mirror(false).addBox(0.9F, 1.4F, -0.9F, 0.4F, 1.4F, 0.4F)
                        .texOffs(35, 54).mirror(false).addBox(1.42F, -0.2F, 0.02F, 0.76F, 2.04F, 0.76F)
                        .texOffs(107, 69).mirror(false).addBox(1.6F, 1.7F, 0.2F, 0.4F, 1.7F, 0.4F)
                        .texOffs(112, 69).mirror(false).addBox(-0.38F, -0.2F, -0.38F, 0.76F, 1.32F, 0.76F)
                        .texOffs(117, 69).mirror(false).addBox(-0.2F, 1.1F, -0.2F, 0.4F, 1.1F, 0.4F),
                PartPose.offsetAndRotation(0F, 1.6F, -1F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(122, 69).mirror(false).addBox(-0.563F, -0.931F, -0.451F, 1.127F, 1.862F, 0.644F),
                PartPose.offsetAndRotation(-1.711F, -5.253F, -3F, -0.146F, 0F, -0.292F));
        p_head.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(0, 73).mirror(false).addBox(-0.703F, -0.65F, -0.236F, 1.406F, 1.301F, 0.788F),
                PartPose.offsetAndRotation(-0.024F, -6.54F, 3.2F, -0.015F, 0F, -0.03F));
        p_head.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(7, 73).mirror(false).addBox(-0.665F, -0.495F, -0.865F, 0.95F, 0.99F, 1.731F),
                PartPose.offsetAndRotation(-3.1F, -5.953F, 0.195F, 0.129F, 0F, 0.064F));
        p_head.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(40, 54).mirror(false).addBox(-0.178F, -0.813F, -0.906F, 0.592F, 1.626F, 1.811F),
                PartPose.offsetAndRotation(3.1F, -5.215F, -0.435F, 0.201F, 0F, 0.101F));
        p_head.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(10, 100).mirror(false).addBox(-0.504F, -0.639F, -0.479F, 1.008F, 0.913F, 0.958F),
                PartPose.offsetAndRotation(0.705F, -7.2F, 2.091F, -0.001F, -0.002F, 0F));
        p_head.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(14, 73).mirror(false).addBox(-0.741F, -0.521F, -0.582F, 1.482F, 1.042F, 0.831F),
                PartPose.offsetAndRotation(0.951F, -6.632F, -3F, -0.148F, 0F, -0.296F));
        p_head.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(21, 73).mirror(false).addBox(-0.88F, -0.678F, -0.208F, 1.76F, 1.356F, 0.694F),
                PartPose.offsetAndRotation(1.781F, -6.659F, 3.2F, -0.046F, 0F, -0.092F));
        p_head.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(28, 73).mirror(false).addBox(-0.643F, -0.499F, -0.832F, 0.919F, 0.998F, 1.664F),
                PartPose.offsetAndRotation(-3.1F, -5.892F, 1.719F, 0.288F, 0F, 0.144F));
        p_head.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(47, 54).mirror(false).addBox(-0.245F, -0.525F, -0.549F, 0.815F, 1.05F, 1.098F),
                PartPose.offsetAndRotation(3.1F, -5.885F, 2F, -0.274F, 0F, -0.137F));
        p_head.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(54, 54).mirror(false).addBox(-0.801F, -0.721F, -0.56F, 1.601F, 1.03F, 1.12F),
                PartPose.offsetAndRotation(-1.32F, -7.2F, -2.213F, -0.065F, -0.131F, 0F));
        p_head.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(35, 73).mirror(false).addBox(-0.577F, -0.599F, -0.444F, 1.155F, 1.198F, 0.635F),
                PartPose.offsetAndRotation(-1.573F, -5.561F, -3F, -0.033F, 0F, -0.066F));
        p_head.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(42, 73).mirror(false).addBox(-0.937F, -0.551F, -0.211F, 1.875F, 1.102F, 0.702F),
                PartPose.offsetAndRotation(1.245F, -6.229F, 3.2F, -0.156F, 0F, -0.312F));
        p_head.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(63, 54).mirror(false).addBox(-0.5F, -2.108F, -0.5F, 1F, 2.244F, 1F)
                        .texOffs(49, 73).mirror(false).addBox(-0.36F, -2.924F, -0.36F, 0.72F, 1.02F, 0.72F)
                        .texOffs(17, 100).mirror(false).addBox(-0.18F, -3.4F, -0.18F, 0.36F, 0.68F, 0.36F),
                PartPose.offsetAndRotation(-2F, -7.4F, 0.6F, -0.7F, 0F, -0.4F));
        p_head.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(68, 54).mirror(false).addBox(-0.5F, -2.728F, -0.5F, 1F, 2.904F, 1F)
                        .texOffs(54, 73).mirror(false).addBox(-0.36F, -3.784F, -0.36F, 0.72F, 1.32F, 0.72F)
                        .texOffs(22, 100).mirror(false).addBox(-0.18F, -4.4F, -0.18F, 0.36F, 0.88F, 0.36F),
                PartPose.offsetAndRotation(0.2F, -7.4F, 1F, -0.8F, 0F, 0F));
        p_head.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(73, 54).mirror(false).addBox(-0.5F, -1.984F, -0.5F, 1F, 2.112F, 1F)
                        .texOffs(27, 100).mirror(false).addBox(-0.36F, -2.752F, -0.36F, 0.72F, 0.96F, 0.72F)
                        .texOffs(32, 100).mirror(false).addBox(-0.18F, -3.2F, -0.18F, 0.36F, 0.64F, 0.36F),
                PartPose.offsetAndRotation(2F, -7.4F, 0.6F, -0.7F, 0F, 0.4F));
        p_head.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(59, 73).mirror(false).addBox(-0.5F, -1.364F, -0.5F, 1F, 1.452F, 1F)
                        .texOffs(37, 100).mirror(false).addBox(-0.36F, -1.892F, -0.36F, 0.72F, 0.66F, 0.72F)
                        .texOffs(42, 100).mirror(false).addBox(-0.18F, -2.2F, -0.18F, 0.36F, 0.44F, 0.36F),
                PartPose.offsetAndRotation(-0.8F, -7.4F, -1.2F, -0.3F, 0F, -0.1F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 29).mirror(false).addBox(-1.3F, -1.1F, -1.3F, 2.6F, 2.2F, 2.6F),
                PartPose.offsetAndRotation(5F, -10.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d25 = p_left_arm.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(91, 36).mirror(false).addBox(-0.9F, 0F, -0.9F, 1.8F, 2.916F, 1.8F)
                        .texOffs(100, 36).mirror(false).addBox(-0.7F, 2.116F, -0.75F, 1.4F, 2.916F, 1.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.14F, 0F, 0F));
        PartDefinition p_d26 = p_d25.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(109, 36).mirror(false).addBox(-0.85F, 0F, -0.8F, 1.7F, 2.916F, 1.6F)
                        .texOffs(118, 36).mirror(false).addBox(-0.6F, 2.116F, -0.6F, 1.2F, 2.916F, 1.2F)
                        .texOffs(64, 73).mirror(false).addBox(-0.714F, -0.9F, 0.16F, 1.428F, 1.8F, 0.72F)
                        .texOffs(78, 54).mirror(false).addBox(-1F, -0.9F, -1F, 2F, 1.7F, 2F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, -0.44F, 0F, 0F));
        PartDefinition p_d27 = p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(0, 42).mirror(false).addBox(-0.768F, 0F, -1.26F, 1.536F, 1.6F, 2.52F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d28 = p_d27.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(71, 73).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, -0.945F, -0.18F, 0F, 0.165F));
        p_d28.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(76, 73).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(47, 100).mirror(false).addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d30 = p_d27.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(81, 73).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, -0.315F, -0.06F, 0F, 0.165F));
        p_d30.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(86, 73).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(52, 100).mirror(false).addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d32 = p_d27.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(91, 73).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, 0.315F, 0.06F, 0F, 0.165F));
        p_d32.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(96, 73).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(57, 100).mirror(false).addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d34 = p_d27.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(101, 73).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, 0.945F, 0.18F, 0F, 0.165F));
        p_d34.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(106, 73).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(62, 100).mirror(false).addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, 0.3F));
        p_d27.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(111, 73).mirror(false).addBox(-0.284F, 0F, -0.284F, 0.567F, 1.612F, 0.567F)
                        .texOffs(67, 100).mirror(false).addBox(-0.158F, 1.508F, -0.158F, 0.315F, 0.72F, 0.315F),
                PartPose.offsetAndRotation(-0.24F, 0.56F, -1.06F, -0.55F, 0F, 0.15F));
        PartDefinition p_left_icicles = p_left_arm.addOrReplaceChild("left_icicles", CubeListBuilder.create()
                        .texOffs(106, 12).mirror(false).addBox(-1.45F, -4.2F, -1.9F, 2.9F, 3.6F, 3F),
                PartPose.offsetAndRotation(0F, 9F, 0F, 0F, 0F, 0F));
        p_left_icicles.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(116, 73).mirror(false).addBox(-0.517F, -0.708F, -0.555F, 1.033F, 1.417F, 0.793F),
                PartPose.offsetAndRotation(0.814F, -1.994F, -1.9F, 0.053F, 0F, 0.106F));
        p_left_icicles.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(72, 100).mirror(false).addBox(-0.484F, -0.432F, -0.251F, 0.969F, 0.864F, 0.837F),
                PartPose.offsetAndRotation(-0.824F, -1.87F, 1.1F, -0.15F, 0F, -0.301F));
        p_left_icicles.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(87, 54).mirror(false).addBox(-0.365F, -0.847F, -0.849F, 0.521F, 1.694F, 1.698F),
                PartPose.offsetAndRotation(-1.45F, -3.084F, 0.485F, 0.188F, 0F, 0.094F));
        p_left_icicles.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(94, 54).mirror(false).addBox(-0.258F, -0.597F, -0.603F, 0.861F, 1.193F, 1.206F),
                PartPose.offsetAndRotation(1.45F, -2.438F, 0.398F, -0.156F, 0F, -0.078F));
        p_left_icicles.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(0, 77).mirror(false).addBox(-0.74F, -0.654F, -0.561F, 1.48F, 1.308F, 0.802F),
                PartPose.offsetAndRotation(0.306F, -1.953F, -1.9F, 0.124F, 0F, 0.249F));
        p_left_icicles.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(7, 77).mirror(false).addBox(-0.556F, -0.668F, -0.243F, 1.111F, 1.335F, 0.812F),
                PartPose.offsetAndRotation(0.547F, -3.452F, 1.1F, 0.017F, 0F, 0.035F));
        p_left_icicles.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(101, 54).mirror(false).addBox(-0.435F, -0.6F, -0.705F, 0.621F, 1.199F, 1.409F),
                PartPose.offsetAndRotation(-1.45F, -2.771F, -0.728F, -0.205F, 0F, -0.103F));
        p_left_icicles.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(108, 54).mirror(false).addBox(-0.227F, -0.526F, -0.518F, 0.757F, 1.052F, 1.036F),
                PartPose.offsetAndRotation(1.45F, -1.287F, -0.251F, 0.032F, 0F, 0.016F));
        p_left_icicles.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(14, 77).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 1.8F, 0.7F)
                        .texOffs(19, 77).mirror(false).addBox(-0.18F, 1.5F, -0.18F, 0.36F, 1.5F, 0.36F),
                PartPose.offsetAndRotation(-1F, -0.9F, 0.9F, 0.12F, 0F, -0.06F));
        p_left_icicles.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(115, 54).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 2.52F, 0.7F)
                        .texOffs(120, 54).mirror(false).addBox(-0.18F, 2.1F, -0.18F, 0.36F, 2.1F, 0.36F),
                PartPose.offsetAndRotation(0.2F, -0.9F, 1.2F, 0.12F, 0F, -0.06F));
        p_left_icicles.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(24, 77).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 1.56F, 0.7F)
                        .texOffs(29, 77).mirror(false).addBox(-0.18F, 1.3F, -0.18F, 0.36F, 1.3F, 0.36F),
                PartPose.offsetAndRotation(1.1F, -0.9F, 0.5F, 0.12F, 0F, -0.06F));
        p_left_icicles.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(0, 59).mirror(false).addBox(-0.35F, 0F, -0.35F, 0.7F, 2.04F, 0.7F)
                        .texOffs(34, 77).mirror(false).addBox(-0.18F, 1.7F, -0.18F, 0.36F, 1.7F, 0.36F),
                PartPose.offsetAndRotation(1.2F, -0.9F, -0.6F, 0.12F, 0F, -0.06F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(13, 29).mirror().addBox(-1.3F, -1.1F, -1.3F, 2.6F, 2.2F, 2.6F),
                PartPose.offsetAndRotation(-5F, -10.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d49 = p_right_arm.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(11, 42).mirror().addBox(-0.9F, 0F, -0.9F, 1.8F, 2.916F, 1.8F)
                        .texOffs(20, 42).mirror().addBox(-0.7F, 2.116F, -0.75F, 1.4F, 2.916F, 1.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.14F, 0F, 0F));
        PartDefinition p_d50 = p_d49.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(29, 42).mirror().addBox(-0.85F, 0F, -0.8F, 1.7F, 2.916F, 1.6F)
                        .texOffs(38, 42).mirror().addBox(-0.6F, 2.116F, -0.6F, 1.2F, 2.916F, 1.2F)
                        .texOffs(39, 77).mirror().addBox(-0.714F, -0.9F, 0.16F, 1.428F, 1.8F, 0.72F)
                        .texOffs(5, 59).mirror().addBox(-1F, -0.9F, -1F, 2F, 1.7F, 2F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, -0.44F, 0F, 0F));
        PartDefinition p_d51 = p_d50.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(47, 42).mirror().addBox(-0.768F, 0F, -1.26F, 1.536F, 1.6F, 2.52F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d52 = p_d51.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(46, 77).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, -0.945F, -0.18F, 0F, -0.165F));
        p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(51, 77).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(77, 100).mirror().addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d54 = p_d51.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(56, 77).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, -0.315F, -0.06F, 0F, -0.165F));
        p_d54.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(61, 77).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(82, 100).mirror().addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d56 = p_d51.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(66, 77).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, 0.315F, 0.06F, 0F, -0.165F));
        p_d56.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(71, 77).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(87, 100).mirror().addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d58 = p_d51.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(76, 77).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, 0.945F, 0.18F, 0F, -0.165F));
        p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(81, 77).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(92, 100).mirror().addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, -0.3F));
        p_d51.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(86, 77).mirror().addBox(-0.284F, 0F, -0.284F, 0.567F, 1.612F, 0.567F)
                        .texOffs(97, 100).mirror().addBox(-0.158F, 1.508F, -0.158F, 0.315F, 0.72F, 0.315F),
                PartPose.offsetAndRotation(0.24F, 0.56F, -1.06F, -0.55F, 0F, -0.15F));
        PartDefinition p_right_icicles = p_right_arm.addOrReplaceChild("right_icicles", CubeListBuilder.create()
                        .texOffs(0, 21).mirror().addBox(-1.45F, -4.2F, -1.9F, 2.9F, 3.6F, 3F),
                PartPose.offsetAndRotation(0F, 9F, 0F, 0F, 0F, 0F));
        p_right_icicles.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(91, 77).mirror(false).addBox(-0.604F, -0.652F, -0.488F, 1.207F, 1.304F, 0.697F),
                PartPose.offsetAndRotation(-0.683F, -1.525F, -1.9F, 0.114F, 0F, 0.227F));
        p_right_icicles.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(98, 77).mirror(false).addBox(-0.614F, -0.676F, -0.158F, 1.228F, 1.353F, 0.525F),
                PartPose.offsetAndRotation(-0.902F, -1.508F, 1.1F, -0.063F, 0F, -0.126F));
        p_right_icicles.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(105, 77).mirror(false).addBox(-0.66F, -0.419F, -0.712F, 0.943F, 0.838F, 1.424F),
                PartPose.offsetAndRotation(-1.45F, -3.386F, -0.137F, 0.099F, 0F, 0.049F));
        p_right_icicles.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(112, 77).mirror(false).addBox(-0.149F, -0.638F, -0.407F, 0.497F, 1.276F, 0.814F),
                PartPose.offsetAndRotation(1.45F, -1.599F, -0.173F, 0.243F, 0F, 0.121F));
        p_right_icicles.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(117, 77).mirror(false).addBox(-0.547F, -0.666F, -0.51F, 1.094F, 1.332F, 0.729F),
                PartPose.offsetAndRotation(0F, -1.932F, -1.9F, 0.045F, 0F, 0.09F));
        p_right_icicles.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(0, 81).mirror(false).addBox(-0.606F, -0.525F, -0.246F, 1.212F, 1.05F, 0.82F),
                PartPose.offsetAndRotation(-0.596F, -3.008F, 1.1F, -0.059F, 0F, -0.118F));
        p_right_icicles.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(7, 81).mirror(false).addBox(-0.372F, -0.745F, -0.432F, 0.532F, 1.49F, 0.863F),
                PartPose.offsetAndRotation(-1.45F, -3.791F, -1.388F, -0.134F, 0F, -0.067F));
        p_right_icicles.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(12, 81).mirror(false).addBox(-0.212F, -0.496F, -0.708F, 0.706F, 0.992F, 1.416F),
                PartPose.offsetAndRotation(1.45F, -3.63F, -0.634F, 0.307F, 0F, 0.154F));
        p_right_icicles.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(19, 81).mirror().addBox(-0.35F, 0F, -0.35F, 0.7F, 1.8F, 0.7F)
                        .texOffs(24, 81).mirror().addBox(-0.18F, 1.5F, -0.18F, 0.36F, 1.5F, 0.36F),
                PartPose.offsetAndRotation(1F, -0.9F, 0.9F, 0.12F, 0F, 0.06F));
        p_right_icicles.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(14, 59).mirror().addBox(-0.35F, 0F, -0.35F, 0.7F, 2.52F, 0.7F)
                        .texOffs(19, 59).mirror().addBox(-0.18F, 2.1F, -0.18F, 0.36F, 2.1F, 0.36F),
                PartPose.offsetAndRotation(-0.2F, -0.9F, 1.2F, 0.12F, 0F, 0.06F));
        p_right_icicles.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(29, 81).mirror().addBox(-0.35F, 0F, -0.35F, 0.7F, 1.56F, 0.7F)
                        .texOffs(34, 81).mirror().addBox(-0.18F, 1.3F, -0.18F, 0.36F, 1.3F, 0.36F),
                PartPose.offsetAndRotation(-1.1F, -0.9F, 0.5F, 0.12F, 0F, 0.06F));
        p_right_icicles.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(24, 59).mirror().addBox(-0.35F, 0F, -0.35F, 0.7F, 2.04F, 0.7F)
                        .texOffs(39, 81).mirror().addBox(-0.18F, 1.7F, -0.18F, 0.36F, 1.7F, 0.36F),
                PartPose.offsetAndRotation(-1.2F, -0.9F, -0.6F, 0.12F, 0F, 0.06F));
        p_body.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(102, 100).mirror(false).addBox(0.3F, -0.35F, -0.35F, 3.14F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -9.6F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(113, 100).mirror().addBox(-3.44F, -0.35F, -0.35F, 3.14F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -9.6F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(0, 103).mirror(false).addBox(0.3F, -0.35F, -0.35F, 2.94F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -8.22F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(9, 103).mirror().addBox(-3.24F, -0.35F, -0.35F, 2.94F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -8.22F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(18, 103).mirror(false).addBox(0.3F, -0.35F, -0.35F, 2.74F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -6.84F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(27, 103).mirror().addBox(-3.04F, -0.35F, -0.35F, 2.74F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -6.84F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(36, 103).mirror(false).addBox(0.3F, -0.35F, -0.35F, 2.54F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -5.46F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(45, 103).mirror().addBox(-2.84F, -0.35F, -0.35F, 2.54F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -5.46F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(54, 103).mirror(false).addBox(0.4F, -0.35F, -0.4F, 3.36F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, -11.28F, -1.9F, 0F, 0F, -0.12F));
        p_body.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(65, 103).mirror().addBox(-3.76F, -0.35F, -0.4F, 3.36F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, -11.28F, -1.9F, 0F, 0F, 0.12F));
        PartDefinition p_d83 = p_body.addOrReplaceChild("d83", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.56F, -1.9F, 0F, 0F, 0F));
        p_d83.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(29, 59).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.933F, 0.45F)
                        .texOffs(44, 81).mirror(false).addBox(-0.902F, 2.849F, -0.293F, 1.804F, 1.341F, 0.585F)
                        .texOffs(76, 103).mirror(false).addBox(-0.738F, 4.09F, -0.18F, 0.525F, 0.814F, 0.36F)
                        .texOffs(51, 81).mirror(false).addBox(0.082F, 4.09F, -0.18F, 0.525F, 1.439F, 0.36F),
                PartPose.offsetAndRotation(-2.46F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d83.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(58, 42).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.373F, 0.45F)
                        .texOffs(56, 81).mirror(false).addBox(-0.902F, 3.277F, -0.293F, 1.804F, 1.542F, 0.585F)
                        .texOffs(63, 81).mirror(false).addBox(-0.738F, 4.719F, -0.18F, 0.525F, 1.295F, 0.36F)
                        .texOffs(68, 81).mirror(false).addBox(0.082F, 4.719F, -0.18F, 0.525F, 1.082F, 0.36F),
                PartPose.offsetAndRotation(-0.82F, 0F, 0.175F, -0.06F, 0F, 0F));
        p_d83.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(65, 42).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.399F, 0.45F)
                        .texOffs(73, 81).mirror(false).addBox(-0.902F, 3.301F, -0.293F, 1.804F, 1.554F, 0.585F)
                        .texOffs(80, 81).mirror(false).addBox(-0.738F, 4.755F, -0.18F, 0.525F, 1.259F, 0.36F)
                        .texOffs(81, 103).mirror(false).addBox(0.082F, 4.755F, -0.18F, 0.525F, 0.672F, 0.36F),
                PartPose.offsetAndRotation(0.82F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d83.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(36, 59).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.741F, 0.45F)
                        .texOffs(85, 81).mirror(false).addBox(-0.902F, 2.663F, -0.293F, 1.804F, 1.253F, 0.585F)
                        .texOffs(86, 103).mirror(false).addBox(-0.738F, 3.816F, -0.18F, 0.525F, 0.712F, 0.36F)
                        .texOffs(91, 103).mirror(false).addBox(0.082F, 3.816F, -0.18F, 0.525F, 0.738F, 0.36F),
                PartPose.offsetAndRotation(2.46F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_d88 = p_body.addOrReplaceChild("d88", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.56F, 1.9F, 0F, 3.142F, 0F));
        p_d88.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(43, 59).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.381F, 0.45F)
                        .texOffs(92, 81).mirror(false).addBox(-0.902F, 2.313F, -0.293F, 1.804F, 1.088F, 0.585F)
                        .texOffs(99, 81).mirror(false).addBox(-0.738F, 3.301F, -0.18F, 0.525F, 1.161F, 0.36F)
                        .texOffs(104, 81).mirror(false).addBox(0.082F, 3.301F, -0.18F, 0.525F, 1.53F, 0.36F),
                PartPose.offsetAndRotation(-2.46F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d88.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(72, 42).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.384F, 0.45F)
                        .texOffs(109, 81).mirror(false).addBox(-0.902F, 3.287F, -0.293F, 1.804F, 1.547F, 0.585F)
                        .texOffs(116, 81).mirror(false).addBox(-0.738F, 4.734F, -0.18F, 0.525F, 1.497F, 0.36F)
                        .texOffs(121, 81).mirror(false).addBox(0.082F, 4.734F, -0.18F, 0.525F, 1.094F, 0.36F),
                PartPose.offsetAndRotation(-0.82F, 0F, 0.175F, -0.06F, 0F, 0F));
        p_d88.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(50, 59).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.436F, 0.45F)
                        .texOffs(0, 85).mirror(false).addBox(-0.902F, 2.366F, -0.293F, 1.804F, 1.114F, 0.585F)
                        .texOffs(96, 103).mirror(false).addBox(-0.738F, 3.38F, -0.18F, 0.525F, 0.838F, 0.36F)
                        .texOffs(7, 85).mirror(false).addBox(0.082F, 3.38F, -0.18F, 0.525F, 1.056F, 0.36F),
                PartPose.offsetAndRotation(0.82F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d88.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(79, 42).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.033F, 0.45F)
                        .texOffs(12, 85).mirror(false).addBox(-0.902F, 2.946F, -0.293F, 1.804F, 1.386F, 0.585F)
                        .texOffs(19, 85).mirror(false).addBox(-0.738F, 4.233F, -0.18F, 0.525F, 1.037F, 0.36F)
                        .texOffs(24, 85).mirror(false).addBox(0.082F, 4.233F, -0.18F, 0.525F, 1.533F, 0.36F),
                PartPose.offsetAndRotation(2.46F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_d93 = p_body.addOrReplaceChild("d93", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.28F, -1.56F, 0F, 0F, 1.571F, 0F));
        p_d93.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(29, 85).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.823F, 0.45F)
                        .texOffs(101, 103).mirror(false).addBox(-1.045F, 1.771F, -0.293F, 2.09F, 0.833F, 0.585F)
                        .texOffs(110, 103).mirror(false).addBox(-0.855F, 2.504F, -0.18F, 0.608F, 0.8F, 0.36F)
                        .texOffs(115, 103).mirror(false).addBox(0.095F, 2.504F, -0.18F, 0.608F, 0.655F, 0.36F),
                PartPose.offsetAndRotation(-0.95F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d93.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(38, 85).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.752F, 0.45F)
                        .texOffs(120, 103).mirror(false).addBox(-1.045F, 1.702F, -0.293F, 2.09F, 0.801F, 0.585F)
                        .texOffs(0, 106).mirror(false).addBox(-0.855F, 2.403F, -0.18F, 0.608F, 0.855F, 0.36F)
                        .texOffs(5, 106).mirror(false).addBox(0.095F, 2.403F, -0.18F, 0.608F, 0.776F, 0.36F),
                PartPose.offsetAndRotation(0.95F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_d96 = p_body.addOrReplaceChild("d96", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.28F, -1.56F, 0F, 0F, -1.571F, 0F));
        p_d96.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(86, 42).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 3.103F, 0.45F)
                        .texOffs(47, 85).mirror(false).addBox(-1.045F, 3.015F, -0.293F, 2.09F, 1.419F, 0.585F)
                        .texOffs(56, 85).mirror(false).addBox(-0.855F, 4.333F, -0.18F, 0.608F, 1.828F, 0.36F)
                        .texOffs(10, 106).mirror(false).addBox(0.095F, 4.333F, -0.18F, 0.608F, 0.783F, 0.36F),
                PartPose.offsetAndRotation(-0.95F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d96.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(57, 59).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 2.267F, 0.45F)
                        .texOffs(61, 85).mirror(false).addBox(-1.045F, 2.202F, -0.293F, 2.09F, 1.036F, 0.585F)
                        .texOffs(15, 106).mirror(false).addBox(-0.855F, 3.138F, -0.18F, 0.608F, 0.731F, 0.36F)
                        .texOffs(20, 106).mirror(false).addBox(0.095F, 3.138F, -0.18F, 0.608F, 0.934F, 0.36F),
                PartPose.offsetAndRotation(0.95F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_rime = p_body.addOrReplaceChild("rime", CubeListBuilder.create()
                        .texOffs(98, 0).mirror(false).addBox(-4.3F, -0.3F, -2.5F, 8.6F, 2.6F, 5F)
                        .texOffs(46, 0).mirror(false).addBox(-3.9F, 2.2F, -2.6F, 4.4F, 3.4F, 5.2F)
                        .texOffs(0, 12).mirror(false).addBox(0.8F, 2.2F, 0.2F, 3.1F, 4.6F, 2.4F)
                        .texOffs(70, 85).mirror(false).addBox(-3.8F, 5F, -2.9F, 0.6F, 1.6F, 0.6F)
                        .texOffs(66, 59).mirror(false).addBox(-2.6F, 4F, -2.9F, 0.6F, 2.2F, 0.6F)
                        .texOffs(71, 59).mirror(false).addBox(-1.4F, 3F, -2.9F, 0.6F, 2.8F, 0.6F)
                        .texOffs(95, 42).mirror(false).addBox(-0.2F, 5F, -2.9F, 0.6F, 3.4F, 0.6F)
                        .texOffs(75, 85).mirror(false).addBox(1F, 4F, -2.9F, 0.6F, 1.6F, 0.6F)
                        .texOffs(76, 59).mirror(false).addBox(2.2F, 3F, -2.9F, 0.6F, 2.2F, 0.6F)
                        .texOffs(81, 59).mirror(false).addBox(3.4F, 5F, -2.9F, 0.6F, 2.8F, 0.6F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0F, 0F, 0F));
        p_rime.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(80, 85).mirror(false).addBox(-0.665F, -0.572F, -0.621F, 1.33F, 1.144F, 0.887F),
                PartPose.offsetAndRotation(-3.138F, 2.837F, -2.6F, -0.131F, 0F, -0.262F));
        p_rime.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(86, 59).mirror(false).addBox(-0.703F, -1.193F, -0.22F, 1.405F, 2.386F, 0.733F),
                PartPose.offsetAndRotation(-1.46F, 1.029F, 2.6F, 0.012F, 0F, 0.023F));
        p_rime.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(93, 59).mirror(false).addBox(-0.768F, -0.65F, -0.574F, 1.097F, 1.3F, 1.149F),
                PartPose.offsetAndRotation(-4.3F, 1.128F, 1.187F, 0.196F, 0F, 0.098F));
        p_rime.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(102, 59).mirror(false).addBox(-0.196F, -0.939F, -0.717F, 0.652F, 1.878F, 1.434F),
                PartPose.offsetAndRotation(4.3F, 2.629F, 0.679F, 0.068F, 0F, 0.034F));
        p_rime.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(109, 59).mirror(false).addBox(-0.624F, -0.817F, -0.832F, 1.249F, 1.167F, 1.663F),
                PartPose.offsetAndRotation(2.89F, -0.4F, 1.416F, 0.102F, 0.203F, 0F));
        p_rime.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(118, 59).mirror(false).addBox(-0.505F, -0.704F, -0.776F, 1.01F, 1.409F, 1.109F),
                PartPose.offsetAndRotation(-0.562F, 3.075F, -2.6F, 0.003F, 0F, 0.005F));
        p_rime.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(87, 85).mirror(false).addBox(-0.802F, -0.613F, -0.227F, 1.603F, 1.226F, 0.756F),
                PartPose.offsetAndRotation(-2.738F, 2.421F, 2.6F, 0.095F, 0F, 0.19F));
        p_rime.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(100, 42).mirror(false).addBox(-0.714F, -0.863F, -1.198F, 1.021F, 1.726F, 2.396F),
                PartPose.offsetAndRotation(-4.3F, 0.519F, 0.687F, -0.227F, 0F, -0.114F));
        p_rime.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(111, 42).mirror(false).addBox(-0.23F, -0.945F, -1.139F, 0.766F, 1.889F, 2.279F),
                PartPose.offsetAndRotation(4.3F, 1.739F, 0.976F, -0.092F, 0F, -0.046F));
        p_rime.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(0, 48).mirror(false).addBox(-0.891F, -0.773F, -1.133F, 1.782F, 1.104F, 2.266F),
                PartPose.offsetAndRotation(-1.454F, -0.4F, 0.342F, 0.067F, 0.133F, 0F));
        p_rime.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(94, 85).mirror(false).addBox(-1.103F, -0.586F, -0.542F, 2.207F, 1.171F, 0.775F),
                PartPose.offsetAndRotation(-0.934F, 0.597F, -2.6F, -0.152F, 0F, -0.304F));
        p_rime.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(103, 85).mirror(false).addBox(-1.175F, -0.7F, -0.183F, 2.35F, 1.4F, 0.611F),
                PartPose.offsetAndRotation(3.046F, 3.921F, 2.6F, -0.068F, 0F, -0.135F));
        p_rime.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(11, 48).mirror(false).addBox(-0.543F, -1.16F, -0.787F, 0.776F, 2.321F, 1.575F),
                PartPose.offsetAndRotation(-4.3F, 0.855F, -0.221F, -0.197F, 0F, -0.099F));
        p_rime.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(18, 48).mirror(false).addBox(-0.283F, -1.173F, -0.767F, 0.944F, 2.347F, 1.534F),
                PartPose.offsetAndRotation(4.3F, 1.953F, -0.179F, -0.087F, 0F, -0.044F));
        p_rime.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-1.063F, -0.605F, -1.198F, 2.126F, 0.864F, 2.396F),
                PartPose.offsetAndRotation(2.722F, -0.4F, -1.607F, -0.094F, -0.187F, 0F));
        p_rime.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(13, 64).mirror(false).addBox(-0.544F, -1.016F, -0.675F, 1.087F, 2.032F, 0.964F),
                PartPose.offsetAndRotation(0.54F, 1.743F, -2.6F, 0.015F, 0F, 0.03F));
        p_rime.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(25, 48).mirror(false).addBox(-0.525F, -1.084F, -0.319F, 1.05F, 2.169F, 1.064F),
                PartPose.offsetAndRotation(3.187F, 2.493F, 2.6F, -0.029F, 0F, -0.058F));
        p_rime.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(20, 64).mirror(false).addBox(-0.512F, -0.787F, -0.669F, 0.731F, 1.575F, 1.339F),
                PartPose.offsetAndRotation(-4.3F, 2.254F, 0.583F, -0.036F, 0F, -0.018F));
        p_rime.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(27, 64).mirror(false).addBox(-0.226F, -0.631F, -0.651F, 0.753F, 1.263F, 1.302F),
                PartPose.offsetAndRotation(4.3F, 1.311F, -1.154F, -0.165F, 0F, -0.082F));
        p_rime.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(34, 64).mirror(false).addBox(-1.109F, -0.794F, -0.599F, 2.218F, 1.135F, 1.198F),
                PartPose.offsetAndRotation(-2.504F, -0.4F, 0.29F, -0.059F, -0.119F, 0F));
        p_rime.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(112, 85).mirror(false).addBox(-1.174F, -0.957F, -0.628F, 2.348F, 1.914F, 0.897F),
                PartPose.offsetAndRotation(-1.889F, 4.394F, -2.6F, -0.13F, 0F, -0.261F));
        p_rime.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(45, 64).mirror(false).addBox(-1.13F, -1.147F, -0.233F, 2.26F, 2.294F, 0.778F),
                PartPose.offsetAndRotation(2.619F, 1.712F, 2.6F, -0.009F, 0F, -0.018F));
        p_rime.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(54, 64).mirror(false).addBox(-0.562F, -0.651F, -0.794F, 0.803F, 1.301F, 1.588F),
                PartPose.offsetAndRotation(-4.3F, 4.321F, -0.014F, -0.069F, 0F, -0.035F));
        p_rime.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(61, 64).mirror(false).addBox(-0.188F, -0.94F, -0.696F, 0.627F, 1.879F, 1.392F),
                PartPose.offsetAndRotation(4.3F, 4.849F, -1.472F, 0.255F, 0F, 0.128F));
        p_rime.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(68, 64).mirror(false).addBox(-0.967F, -0.709F, -0.542F, 1.934F, 1.013F, 1.085F),
                PartPose.offsetAndRotation(-0.182F, -0.4F, -0.4F, -0.011F, -0.023F, 0F));
        p_rime.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(34, 48).mirror(false).addBox(-0.773F, -1.059F, -0.807F, 1.547F, 2.117F, 1.153F),
                PartPose.offsetAndRotation(2.46F, 0.756F, -2.6F, -0.156F, 0F, -0.312F));
        p_rime.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(26, 29).mirror(false).addBox(-0.6F, -2.852F, -0.6F, 1.2F, 3.036F, 1.2F)
                        .texOffs(121, 85).mirror(false).addBox(-0.432F, -3.956F, -0.432F, 0.864F, 1.38F, 0.864F)
                        .texOffs(25, 106).mirror(false).addBox(-0.216F, -4.6F, -0.216F, 0.432F, 0.92F, 0.432F),
                PartPose.offsetAndRotation(-3.4F, 0F, 1.4F, -0.5F, 0F, -0.5F));
        p_rime.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(35, 29).mirror(false).addBox(-0.6F, -3.72F, -0.6F, 1.2F, 3.96F, 1.2F)
                        .texOffs(0, 89).mirror(false).addBox(-0.432F, -5.16F, -0.432F, 0.864F, 1.8F, 0.864F)
                        .texOffs(5, 89).mirror(false).addBox(-0.216F, -6F, -0.216F, 0.432F, 1.2F, 0.432F),
                PartPose.offsetAndRotation(-1.4F, 0F, 2.2F, -0.75F, 0F, -0.2F));
        p_rime.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(44, 29).mirror(false).addBox(-0.6F, -3.224F, -0.6F, 1.2F, 3.432F, 1.2F)
                        .texOffs(10, 89).mirror(false).addBox(-0.432F, -4.472F, -0.432F, 0.864F, 1.56F, 0.864F)
                        .texOffs(15, 89).mirror(false).addBox(-0.216F, -5.2F, -0.216F, 0.432F, 1.04F, 0.432F),
                PartPose.offsetAndRotation(1F, 0F, 2.2F, -0.7F, 0F, 0.18F));
        p_rime.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(53, 29).mirror(false).addBox(-0.6F, -2.976F, -0.6F, 1.2F, 3.168F, 1.2F)
                        .texOffs(20, 89).mirror(false).addBox(-0.432F, -4.128F, -0.432F, 0.864F, 1.44F, 0.864F)
                        .texOffs(30, 106).mirror(false).addBox(-0.216F, -4.8F, -0.216F, 0.432F, 0.96F, 0.432F),
                PartPose.offsetAndRotation(3.2F, 0F, 1.4F, -0.45F, 0F, 0.5F));
        p_rime.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(43, 48).mirror(false).addBox(-0.6F, -2.108F, -0.6F, 1.2F, 2.244F, 1.2F)
                        .texOffs(25, 89).mirror(false).addBox(-0.432F, -2.924F, -0.432F, 0.864F, 1.02F, 0.864F)
                        .texOffs(35, 106).mirror(false).addBox(-0.216F, -3.4F, -0.216F, 0.432F, 0.68F, 0.432F),
                PartPose.offsetAndRotation(0F, 0F, 0.8F, -0.3F, 0F, 0F));
        p_rime.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(52, 48).mirror(false).addBox(-0.6F, -1.984F, -0.6F, 1.2F, 2.112F, 1.2F)
                        .texOffs(40, 106).mirror(false).addBox(-0.432F, -2.752F, -0.432F, 0.864F, 0.96F, 0.864F)
                        .texOffs(45, 106).mirror(false).addBox(-0.216F, -3.2F, -0.216F, 0.432F, 0.64F, 0.432F),
                PartPose.offsetAndRotation(4F, 0F, -0.4F, 0F, 0F, 0.8F));
        p_rime.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(61, 48).mirror(false).addBox(-0.6F, -2.356F, -0.6F, 1.2F, 2.508F, 1.2F)
                        .texOffs(30, 89).mirror(false).addBox(-0.432F, -3.268F, -0.432F, 0.864F, 1.14F, 0.864F)
                        .texOffs(50, 106).mirror(false).addBox(-0.216F, -3.8F, -0.216F, 0.432F, 0.76F, 0.432F),
                PartPose.offsetAndRotation(-4F, 0F, -0.4F, 0F, 0F, -0.8F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.2F, 12F, 0F, 0F, 0F, 0F));
        PartDefinition p_d132 = p_left_leg.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(13, 21).mirror(false).addBox(-1.35F, 0F, -1.45F, 2.7F, 3.24F, 2.9F)
                        .texOffs(26, 21).mirror(false).addBox(-0.95F, 2.44F, -1.05F, 1.9F, 3.24F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.16F, 0F, 0F));
        PartDefinition p_d133 = p_d132.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(37, 21).mirror(false).addBox(-1F, 0F, -1.1F, 2F, 3.24F, 2.2F)
                        .texOffs(62, 29).mirror(false).addBox(-0.75F, 2.44F, -0.75F, 1.5F, 3.24F, 1.5F)
                        .texOffs(35, 89).mirror(false).addBox(-0.84F, -0.9F, -1.21F, 1.68F, 1.8F, 0.99F)
                        .texOffs(70, 48).mirror(false).addBox(-1.2F, -1F, -1.5F, 2.4F, 1.9F, 2.2F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, 0.34F, 0F, 0F));
        p_d133.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(83, 48).mirror(false).addBox(-1.176F, 0F, -1.53F, 2.352F, 1.2F, 2.55F)
                        .texOffs(42, 89).mirror(false).addBox(-1.34F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(55, 106).mirror(false).addBox(-1.204F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F)
                        .texOffs(49, 89).mirror(false).addBox(-0.64F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(60, 106).mirror(false).addBox(-0.504F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(56, 89).mirror(false).addBox(0.06F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(65, 106).mirror(false).addBox(0.196F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(63, 89).mirror(false).addBox(0.76F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(70, 106).mirror(false).addBox(0.896F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, -0.18F, 0F, 0F));
        p_left_leg.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(70, 89).mirror(false).addBox(-0.489F, -0.557F, -0.642F, 0.977F, 1.114F, 0.917F),
                PartPose.offsetAndRotation(-1.012F, 7.576F, -1.3F, -0.084F, 0F, -0.168F));
        p_left_leg.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(75, 89).mirror(false).addBox(-0.612F, -0.615F, -0.247F, 1.225F, 1.23F, 0.822F),
                PartPose.offsetAndRotation(0.812F, 8.746F, 1.7F, 0.142F, 0F, 0.285F));
        p_left_leg.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(82, 89).mirror(false).addBox(-0.576F, -0.828F, -0.45F, 0.823F, 1.655F, 0.901F),
                PartPose.offsetAndRotation(-1.4F, 8.154F, 0.822F, -0.009F, 0F, -0.005F));
        p_left_leg.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(77, 64).mirror(false).addBox(-0.175F, -0.913F, -0.594F, 0.584F, 1.825F, 1.188F),
                PartPose.offsetAndRotation(1.4F, 7.834F, 1.289F, -0.243F, 0F, -0.121F));
        p_left_leg.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(87, 89).mirror(false).addBox(-0.53F, -0.46F, -0.726F, 1.06F, 0.92F, 1.038F),
                PartPose.offsetAndRotation(-0.581F, 9.087F, -1.3F, 0.018F, 0F, 0.036F));
        p_left_leg.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(96, 89).mirror(false).addBox(-0.814F, -0.696F, -0.254F, 1.628F, 1.392F, 0.847F),
                PartPose.offsetAndRotation(0.575F, 9.507F, 1.7F, 0.024F, 0F, 0.048F));
        p_left_leg.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(84, 64).mirror(false).addBox(-0.629F, -0.615F, -0.565F, 0.898F, 1.229F, 1.129F),
                PartPose.offsetAndRotation(-1.4F, 9.892F, -0.28F, 0.218F, 0F, 0.109F));
        p_left_leg.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(103, 89).mirror(false).addBox(-0.234F, -0.455F, -0.847F, 0.781F, 0.909F, 1.693F),
                PartPose.offsetAndRotation(1.4F, 7.66F, -0.733F, 0.129F, 0F, 0.065F));
        p_left_leg.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(75, 106).mirror(false).addBox(-0.781F, -0.474F, -0.433F, 1.562F, 0.948F, 0.619F),
                PartPose.offsetAndRotation(0.19F, 9.164F, -1.3F, -0.142F, 0F, -0.284F));
        p_left_leg.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(110, 89).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(82, 106).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(87, 106).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(1.2F, 5.4F, -0.8F, 0.3F, 0F, 0.9F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.2F, 12F, 0F, 0F, 0F, 0F));
        PartDefinition p_d145 = p_right_leg.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(48, 21).mirror().addBox(-1.35F, 0F, -1.45F, 2.7F, 3.24F, 2.9F)
                        .texOffs(61, 21).mirror().addBox(-0.95F, 2.44F, -1.05F, 1.9F, 3.24F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.16F, 0F, 0F));
        PartDefinition p_d146 = p_d145.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(72, 21).mirror().addBox(-1F, 0F, -1.1F, 2F, 3.24F, 2.2F)
                        .texOffs(71, 29).mirror().addBox(-0.75F, 2.44F, -0.75F, 1.5F, 3.24F, 1.5F)
                        .texOffs(115, 89).mirror().addBox(-0.84F, -0.9F, -1.21F, 1.68F, 1.8F, 0.99F)
                        .texOffs(96, 48).mirror().addBox(-1.2F, -1F, -1.5F, 2.4F, 1.9F, 2.2F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, 0.34F, 0F, 0F));
        p_d146.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(109, 48).mirror().addBox(-1.176F, 0F, -1.53F, 2.352F, 1.2F, 2.55F)
                        .texOffs(122, 89).mirror().addBox(-1.34F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(92, 106).mirror().addBox(-1.204F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F)
                        .texOffs(0, 93).mirror().addBox(-0.64F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(97, 106).mirror().addBox(-0.504F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(7, 93).mirror().addBox(0.06F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(102, 106).mirror().addBox(0.196F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(14, 93).mirror().addBox(0.76F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(107, 106).mirror().addBox(0.896F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, -0.18F, 0F, 0F));
        p_right_leg.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(21, 93).mirror(false).addBox(-0.72F, -0.595F, -0.613F, 1.439F, 1.189F, 0.876F),
                PartPose.offsetAndRotation(1.015F, 7.611F, -1.3F, 0.105F, 0F, 0.209F));
        p_right_leg.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(28, 93).mirror(false).addBox(-0.638F, -0.517F, -0.237F, 1.276F, 1.034F, 0.789F),
                PartPose.offsetAndRotation(1.048F, 8.294F, 1.7F, 0.158F, 0F, 0.316F));
        p_right_leg.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(35, 93).mirror(false).addBox(-0.745F, -0.53F, -0.486F, 1.065F, 1.06F, 0.973F),
                PartPose.offsetAndRotation(-1.4F, 7.678F, 0.28F, 0.099F, 0F, 0.049F));
        p_right_leg.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(42, 93).mirror(false).addBox(-0.286F, -0.853F, -0.462F, 0.952F, 1.705F, 0.924F),
                PartPose.offsetAndRotation(1.4F, 9.688F, 0.596F, 0.042F, 0F, 0.021F));
        p_right_leg.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(91, 64).mirror(false).addBox(-0.898F, -0.506F, -0.731F, 1.795F, 1.012F, 1.044F),
                PartPose.offsetAndRotation(-0.407F, 8.537F, -1.3F, -0.119F, 0F, -0.237F));
        p_right_leg.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(47, 93).mirror(false).addBox(-0.703F, -0.519F, -0.181F, 1.407F, 1.038F, 0.604F),
                PartPose.offsetAndRotation(0.886F, 9.22F, 1.7F, -0.151F, 0F, -0.302F));
        p_right_leg.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(100, 64).mirror(false).addBox(-0.622F, -0.772F, -0.54F, 0.889F, 1.543F, 1.079F),
                PartPose.offsetAndRotation(-1.4F, 10.779F, 1.027F, 0.008F, 0F, 0.004F));
        p_right_leg.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(54, 93).mirror(false).addBox(-0.239F, -0.484F, -0.71F, 0.796F, 0.968F, 1.42F),
                PartPose.offsetAndRotation(1.4F, 8.333F, 1.186F, -0.009F, 0F, -0.005F));
        p_right_leg.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(61, 93).mirror(false).addBox(-0.578F, -0.798F, -0.637F, 1.156F, 1.595F, 0.91F),
                PartPose.offsetAndRotation(0.026F, 8.919F, -1.3F, 0.105F, 0F, 0.21F));
        p_right_leg.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(68, 93).mirror(false).addBox(-0.45F, -1.364F, -0.45F, 0.9F, 1.452F, 0.9F)
                        .texOffs(112, 106).mirror(false).addBox(-0.324F, -1.892F, -0.324F, 0.648F, 0.66F, 0.648F)
                        .texOffs(117, 106).mirror(false).addBox(-0.162F, -2.2F, -0.162F, 0.324F, 0.44F, 0.324F),
                PartPose.offsetAndRotation(-1.2F, 5.4F, -0.8F, 0.3F, 0F, -0.9F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "rime_claw" -> Style.SWEEP;
            case "frost_breath" -> Style.BREATH;
            default -> null;
        };
    }

    @Override
    protected float armSwing(RimeHuskEntity e) {
        return 0.15F;
    }

    @Override
    protected void poseState(RimeHuskEntity e, float age, float walk) {
        leftArm.xRot -= 0.9F; rightArm.xRot -= 0.85F;                       // reaching ahead
        body.zRot += Mth.sin(age * 0.05F) * 0.03F;                          // creaking sway
        head.zRot += Mth.sin(age * 0.04F + 1F) * 0.06F;
        boolean thawed = e.beastState() == RimeHuskEntity.STATE_THAWED;
        icicles.visible = leftIce.visible = rightIce.visible = !thawed;
        if (thawed) {
            body.xRot += 0.2F; head.xRot += 0.25F;
            leftArm.xRot += 0.35F; rightArm.xRot += 0.35F;
        }
    }
}
