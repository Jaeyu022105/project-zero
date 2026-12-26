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
import com.projectzero.mobs.scalekin.ScalekinWarriorEntity;

/**
 * Scalekin Warrior (built in {@code tools/mobs/round2.py}): a squat waddle with the tail swinging, club hung low;
 * braced ({@code STATE_GUARD}) it crouches behind the salt buckler with its head tucked. Attacks: {@code club_smash}
 * (club up over the shoulder, then down) and {@code shell_rush} (head down, shell first). Hatchlings use the same
 * model at a smaller scale.
 */
public class ScalekinWarriorModel extends Round2BipedModel<ScalekinWarriorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("scalekin_warrior"), "main");

    private final ModelPart shell;

    public ScalekinWarriorModel(ModelPart root) {
        super(root);
        shell = body.getChild("shell");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(34, 0).mirror(false).addBox(-4.6F, -10F, -3F, 9.2F, 5.5F, 6F)
                        .texOffs(118, 0).mirror(false).addBox(-4F, -5.5F, -2.76F, 8F, 3.8F, 5.52F)
                        .texOffs(195, 0).mirror(false).addBox(-4.3F, -2.4F, -2.88F, 8.6F, 2.6F, 5.76F)
                        .texOffs(213, 15).mirror(false).addBox(-3.4F, -10.7F, -2.16F, 6.8F, 1.4F, 4.8F)
                        .texOffs(0, 15).mirror(false).addBox(-4.7F, -1.9F, -3.2F, 9.4F, 1.2F, 6.4F),
                PartPose.offsetAndRotation(0F, 16F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(147, 0).mirror(false).addBox(-3F, -4F, -3F, 6F, 3.8F, 5.2F)
                        .texOffs(77, 33).mirror(false).addBox(-2.16F, -4.7F, -2.2F, 4.32F, 0.9F, 4.2F)
                        .texOffs(0, 25).mirror(false).addBox(-2.52F, -1.2F, -2.4F, 5.04F, 1.4F, 4.4F)
                        .texOffs(68, 41).mirror(false).addBox(-2.4F, -3F, -3.933F, 4.8F, 2.5F, 1.733F)
                        .texOffs(83, 41).mirror(false).addBox(-1.95F, -2.86F, -5.067F, 3.9F, 2.1F, 1.733F)
                        .texOffs(104, 48).mirror(false).addBox(-1.5F, -2.72F, -6.2F, 3F, 1.7F, 1.733F)
                        .texOffs(108, 72).mirror(false).addBox(-0.76F, -3F, -6.8F, 1.52F, 0.96F, 0.96F)
                        .texOffs(115, 72).mirror(false).addBox(0.176F, -2.64F, -6.88F, 0.4F, 0.336F, 0.3F)
                        .texOffs(120, 72).mirror().addBox(-0.576F, -2.64F, -6.88F, 0.4F, 0.336F, 0.3F)
                        .texOffs(180, 59).mirror(false).addBox(-0.22F, -2.08F, -6.4F, 0.44F, 1.06F, 0.4F)
                        .texOffs(96, 41).mirror(false).addBox(1.15F, -1.77F, -6.1F, 0.5F, 0.95F, 3.128F)
                        .texOffs(125, 72).mirror(false).addBox(0.15F, -1.12F, -6.15F, 0.45F, 0.7F, 0.45F)
                        .texOffs(130, 72).mirror(false).addBox(0.75F, -1.12F, -6.15F, 0.4F, 0.6F, 0.45F)
                        .texOffs(135, 72).mirror(false).addBox(0.95F, -1.12F, -4.5F, 0.5F, 0.95F, 0.6F)
                        .texOffs(140, 72).mirror(false).addBox(1.16F, -1.12F, -4.2F, 0.5F, 0.61F, 0.6F)
                        .texOffs(145, 72).mirror(false).addBox(1.37F, -1.12F, -3.9F, 0.5F, 0.792F, 0.6F)
                        .texOffs(150, 72).mirror(false).addBox(1.58F, -1.12F, -3.6F, 0.5F, 0.499F, 0.6F)
                        .texOffs(107, 41).mirror().addBox(-1.65F, -1.77F, -6.1F, 0.5F, 0.95F, 3.128F)
                        .texOffs(155, 72).mirror().addBox(-0.6F, -1.12F, -6.15F, 0.45F, 0.7F, 0.45F)
                        .texOffs(160, 72).mirror().addBox(-1.15F, -1.12F, -6.15F, 0.4F, 0.6F, 0.45F)
                        .texOffs(165, 72).mirror().addBox(-1.45F, -1.12F, -4.5F, 0.5F, 0.95F, 0.6F)
                        .texOffs(170, 72).mirror().addBox(-1.66F, -1.12F, -4.2F, 0.5F, 0.61F, 0.6F)
                        .texOffs(175, 72).mirror().addBox(-1.87F, -1.12F, -3.9F, 0.5F, 0.792F, 0.6F)
                        .texOffs(180, 72).mirror().addBox(-2.08F, -1.12F, -3.6F, 0.5F, 0.499F, 0.6F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(118, 41).mirror(false).addBox(-0.96F, -0.35F, -3.5F, 1.92F, 0.9F, 3.8F),
                PartPose.offsetAndRotation(0F, -3.25F, -2.4F, 0.082F, 0F, 0F));
        p_head.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(185, 72).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 0.78F, 0.75F)
                        .texOffs(190, 72).mirror(false).addBox(-0.225F, 0.65F, -0.225F, 0.45F, 0.65F, 0.45F),
                PartPose.offsetAndRotation(1F, -1.22F, -5.5F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(195, 72).mirror(false).addBox(-0.375F, 0F, -0.375F, 0.75F, 0.78F, 0.75F)
                        .texOffs(200, 72).mirror(false).addBox(-0.225F, 0.65F, -0.225F, 0.45F, 0.65F, 0.45F),
                PartPose.offsetAndRotation(-1F, -1.22F, -5.5F, 0F, 0F, 0F));
        PartDefinition p_d3 = p_head.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(185, 59).mirror(false).addBox(-1.15F, -0.875F, -0.3F, 2.3F, 1.85F, 1F)
                        .texOffs(194, 59).mirror(false).addBox(-0.75F, -0.525F, -0.65F, 1.5F, 1.05F, 0.6F)
                        .texOffs(201, 59).mirror(false).addBox(-0.18F, -0.525F, -0.75F, 0.36F, 1.05F, 0.3F),
                PartPose.offsetAndRotation(2.04F, -3.35F, -3F, 0F, -0.62F, -0.18F));
        p_d3.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(115, 48).mirror(false).addBox(-0.89F, 0F, -0.64F, 1.78F, 1.33F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.665F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(206, 59).mirror(false).addBox(-1.45F, -0.75F, -0.95F, 2.9F, 1F, 1.9F)
                        .texOffs(217, 59).mirror(false).addBox(-0.85F, -1.25F, -0.4F, 1.9F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(2.04F, -4.225F, -3.1F, 0.12F, -0.62F, -0.28F));
        p_head.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(124, 48).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(3F, -2.6F, -1.4F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(131, 48).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(3F, -1.9F, -0.5F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(138, 48).mirror(false).addBox(-0.3F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(3F, -1.2F, 0.4F, 0F, 0.3F, 0F));
        PartDefinition p_d8 = p_head.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(226, 59).mirror().addBox(-1.15F, -0.875F, -0.3F, 2.3F, 1.85F, 1F)
                        .texOffs(235, 59).mirror().addBox(-0.75F, -0.525F, -0.65F, 1.5F, 1.05F, 0.6F)
                        .texOffs(242, 59).mirror().addBox(-0.18F, -0.525F, -0.75F, 0.36F, 1.05F, 0.3F),
                PartPose.offsetAndRotation(-2.04F, -3.35F, -3F, 0F, 0.62F, 0.18F));
        p_d8.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(145, 48).mirror(false).addBox(-0.89F, 0F, -0.64F, 1.78F, 1.33F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.665F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(0, 64).mirror().addBox(-1.45F, -0.75F, -0.95F, 2.9F, 1F, 1.9F)
                        .texOffs(11, 64).mirror().addBox(-0.85F, -1.25F, -0.4F, 1.9F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-2.04F, -4.225F, -3.1F, 0.12F, 0.62F, 0.28F));
        p_head.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(154, 48).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-3F, -2.6F, -1.4F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(161, 48).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-3F, -1.9F, -0.5F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(168, 48).mirror().addBox(-0.5F, -0.7F, -0.8F, 0.8F, 1.3F, 1.9F),
                PartPose.offsetAndRotation(-3F, -1.2F, 0.4F, 0F, -0.3F, 0F));
        PartDefinition p_left_frill = p_head.addOrReplaceChild("left_frill", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, -3F, 0.5F, 0F, 0F, 0.5F));
        p_left_frill.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(131, 41).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(20, 64).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.2F, 0.6F, -0.5F, 0F, 0.05F));
        p_left_frill.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(138, 41).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(25, 64).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, 1.1F, -0.85F, 0F, 0.37F));
        p_left_frill.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(145, 41).mirror(false).addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(30, 64).mirror(false).addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 1F, 1.6F, -1.2F, 0F, 0.69F));
        PartDefinition p_right_frill = p_head.addOrReplaceChild("right_frill", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, -3F, 0.5F, 0F, 0F, -0.5F));
        p_right_frill.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(152, 41).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(35, 64).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.2F, 0.6F, -0.5F, 0F, -0.05F));
        p_right_frill.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(159, 41).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(40, 64).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.6F, 1.1F, -0.85F, 0F, -0.37F));
        p_right_frill.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(166, 41).mirror().addBox(-0.45F, -2.3F, -0.5F, 0.9F, 2.6F, 1.3F)
                        .texOffs(45, 64).mirror().addBox(-0.2F, -3.3F, -0.2F, 0.4F, 1.2F, 0.6F),
                PartPose.offsetAndRotation(0F, 1F, 1.6F, -1.2F, 0F, -0.69F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(173, 41).mirror(false).addBox(-2.16F, 0F, -2.31F, 4.32F, 1.1F, 2.91F)
                        .texOffs(175, 48).mirror(false).addBox(-1.38F, 0.1F, -4.2F, 2.76F, 0.902F, 2.1F)
                        .texOffs(188, 48).mirror(false).addBox(-0.828F, 0.77F, -3.78F, 1.656F, 0.495F, 2.52F)
                        .texOffs(98, 33).mirror(false).addBox(-1.08F, -0.25F, -3.9F, 2.16F, 0.5F, 4.2F)
                        .texOffs(190, 41).mirror(false).addBox(-0.745F, -0.6F, -3.612F, 1.49F, 0.5F, 3.276F)
                        .texOffs(203, 41).mirror(false).addBox(1.08F, -0.3F, -4F, 0.45F, 0.7F, 3.78F)
                        .texOffs(205, 72).mirror(false).addBox(0.83F, -0.75F, -2.6F, 0.5F, 0.85F, 0.6F)
                        .texOffs(210, 72).mirror(false).addBox(0.83F, -0.445F, -2.223F, 0.5F, 0.545F, 0.6F)
                        .texOffs(215, 72).mirror(false).addBox(0.83F, -0.608F, -1.847F, 0.5F, 0.708F, 0.6F)
                        .texOffs(220, 72).mirror(false).addBox(0.83F, -0.346F, -1.47F, 0.5F, 0.446F, 0.6F)
                        .texOffs(214, 41).mirror().addBox(-1.53F, -0.3F, -4F, 0.45F, 0.7F, 3.78F)
                        .texOffs(225, 72).mirror().addBox(-1.33F, -0.75F, -2.6F, 0.5F, 0.85F, 0.6F)
                        .texOffs(230, 72).mirror().addBox(-1.33F, -0.445F, -2.223F, 0.5F, 0.545F, 0.6F)
                        .texOffs(235, 72).mirror().addBox(-1.33F, -0.608F, -1.847F, 0.5F, 0.708F, 0.6F)
                        .texOffs(240, 72).mirror().addBox(-1.33F, -0.346F, -1.47F, 0.5F, 0.446F, 0.6F),
                PartPose.offsetAndRotation(0F, -0.8F, -2F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(245, 72).mirror(false).addBox(-0.35F, -0.6F, -0.35F, 0.7F, 0.6F, 0.7F)
                        .texOffs(250, 72).mirror(false).addBox(-0.21F, -1F, -0.21F, 0.42F, 0.5F, 0.42F),
                PartPose.offsetAndRotation(0.83F, 0.1F, -3.7F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(0, 76).mirror(false).addBox(-0.35F, -0.6F, -0.35F, 0.7F, 0.6F, 0.7F)
                        .texOffs(5, 76).mirror(false).addBox(-0.21F, -1F, -0.21F, 0.42F, 0.5F, 0.42F),
                PartPose.offsetAndRotation(-0.83F, 0.1F, -3.7F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(71, 15).mirror(false).addBox(-1.98F, -1.2F, -2.16F, 3.96F, 2.6F, 4.32F),
                PartPose.offsetAndRotation(6F, -8.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d21 = p_left_arm.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(23, 25).mirror(false).addBox(-1.71F, 0F, -1.8F, 3.42F, 2.181F, 3.6F)
                        .texOffs(115, 33).mirror(false).addBox(-1.35F, 1.381F, -1.44F, 2.7F, 2.181F, 2.88F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 0F, 0F));
        PartDefinition p_d22 = p_d21.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(40, 25).mirror(false).addBox(-1.476F, 0F, -1.53F, 2.952F, 2.181F, 3.06F)
                        .texOffs(128, 33).mirror(false).addBox(-1.116F, 1.381F, -1.116F, 2.232F, 2.181F, 2.232F)
                        .texOffs(199, 48).mirror(false).addBox(-1.24F, -0.9F, 0.306F, 2.48F, 1.8F, 1.377F),
                PartPose.offsetAndRotation(0F, 3.362F, 0F, -0.62F, 0F, 0F));
        PartDefinition p_d23 = p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(141, 33).mirror(false).addBox(-1.094F, 0F, -1.796F, 2.189F, 1.3F, 3.591F),
                PartPose.offsetAndRotation(0F, 3.362F, 0F, 0.34F, 0F, 0F));
        PartDefinition p_d24 = p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(50, 64).mirror(false).addBox(-0.503F, 0F, -0.503F, 1.005F, 0.813F, 1.005F),
                PartPose.offsetAndRotation(0.205F, 1.2F, -1.197F, -0.2F, 0F, 0.193F));
        p_d24.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(10, 76).mirror(false).addBox(-0.431F, 0F, -0.431F, 0.862F, 0.739F, 0.862F)
                        .texOffs(15, 76).mirror(false).addBox(-0.263F, 0.68F, -0.263F, 0.527F, 1F, 0.527F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d26 = p_d23.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(59, 64).mirror(false).addBox(-0.503F, 0F, -0.503F, 1.005F, 0.935F, 1.005F),
                PartPose.offsetAndRotation(0.205F, 1.2F, 0F, 0F, 0F, 0.193F));
        p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(20, 76).mirror(false).addBox(-0.431F, 0F, -0.431F, 0.862F, 0.85F, 0.862F)
                        .texOffs(25, 76).mirror(false).addBox(-0.263F, 0.782F, -0.263F, 0.527F, 1F, 0.527F),
                PartPose.offsetAndRotation(0F, 0.85F, 0F, 0F, 0F, 0.35F));
        PartDefinition p_d28 = p_d23.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(68, 64).mirror(false).addBox(-0.503F, 0F, -0.503F, 1.005F, 0.813F, 1.005F),
                PartPose.offsetAndRotation(0.205F, 1.2F, 1.197F, 0.2F, 0F, 0.193F));
        p_d28.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(30, 76).mirror(false).addBox(-0.431F, 0F, -0.431F, 0.862F, 0.739F, 0.862F)
                        .texOffs(35, 76).mirror(false).addBox(-0.263F, 0.68F, -0.263F, 0.527F, 1F, 0.527F),
                PartPose.offsetAndRotation(0F, 0.739F, 0F, 0F, 0F, 0.35F));
        p_d23.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(210, 48).mirror(false).addBox(-0.539F, 0F, -0.539F, 1.077F, 1.054F, 1.077F)
                        .texOffs(40, 76).mirror(false).addBox(-0.299F, 0.986F, -0.299F, 0.599F, 0.8F, 0.599F),
                PartPose.offsetAndRotation(-0.342F, 0.455F, -1.596F, -0.55F, 0F, 0.15F));
        p_d22.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(77, 64).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(1.08F, 0.6F, 1.08F, 0.5F, 0F, -0.2F));
        p_d22.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(82, 64).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(1.08F, 1.7F, 1.08F, 0.5F, 0F, -0.2F));
        p_d22.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(87, 64).mirror(false).addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(1.08F, 2.8F, 1.08F, 0.5F, 0F, -0.2F));
        PartDefinition p_d34 = p_left_arm.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(55, 25).mirror(false).addBox(-1.672F, -1.65F, -2.1F, 3.344F, 1.05F, 4.2F),
                PartPose.offsetAndRotation(0.4F, -1F, 0F, 0F, 0F, 0.2F));
        p_d34.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(74, 25).mirror(false).addBox(-2.2F, -0.825F, -2.5F, 4.4F, 1.5F, 5F)
                        .texOffs(95, 25).mirror(false).addBox(-2.32F, 0.57F, -2.65F, 4.7F, 0.4F, 5.3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.05F));
        p_d34.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(118, 25).mirror(false).addBox(-2.068F, -0.825F, -2.375F, 4.136F, 1.5F, 4.75F)
                        .texOffs(139, 25).mirror(false).addBox(-2.188F, 0.57F, -2.525F, 4.436F, 0.4F, 5.05F),
                PartPose.offsetAndRotation(0.35F, 1.08F, 0F, 0F, 0F, 0.07F));
        p_d34.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(45, 76).mirror(false).addBox(-0.489F, -0.498F, -0.462F, 0.978F, 0.712F, 0.924F),
                PartPose.offsetAndRotation(-0.442F, -1.6F, -0.116F, 0.057F, 0.113F, 0F));
        p_d34.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(92, 64).mirror(false).addBox(-0.531F, -0.726F, -0.45F, 1.063F, 1.037F, 0.9F),
                PartPose.offsetAndRotation(1.221F, -1.6F, 1.444F, -0.106F, -0.212F, 0F));
        p_d34.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(50, 76).mirror(false).addBox(-0.477F, -0.467F, -0.401F, 0.954F, 0.667F, 0.801F),
                PartPose.offsetAndRotation(1.16F, -1.6F, 0.289F, 0.002F, 0.004F, 0F));
        p_d34.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(99, 64).mirror(false).addBox(-0.582F, -0.806F, -0.465F, 1.165F, 1.151F, 0.93F),
                PartPose.offsetAndRotation(-0.754F, -1.6F, 0.938F, -0.094F, -0.189F, 0F));
        PartDefinition p_buckler = p_left_arm.addOrReplaceChild("buckler", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(0F, -3.9F, -2.6F, 0.9F, 7.8F, 5.2F)
                        .texOffs(15, 0).mirror(false).addBox(0F, -2.6F, -3.9F, 0.9F, 5.2F, 7.8F)
                        .texOffs(67, 0).mirror(false).addBox(0.7F, -2.9F, -2.9F, 0.9F, 5.8F, 5.8F)
                        .texOffs(90, 15).mirror(false).addBox(1.4F, -1.6F, -1.6F, 0.8F, 3.2F, 3.2F)
                        .texOffs(162, 25).mirror(false).addBox(-0.5F, -0.8F, -2.4F, 0.6F, 1.6F, 4.8F),
                PartPose.offsetAndRotation(1.8F, 4.8F, -0.6F, 0F, 0F, 0F));
        p_buckler.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(219, 48).mirror(false).addBox(0F, -3.9F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 0F, 0F, 0F));
        p_buckler.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(224, 48).mirror(false).addBox(0F, -4.2F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 0.785F, 0F, 0F));
        p_buckler.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(229, 48).mirror(false).addBox(0F, -4.5F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 1.571F, 0F, 0F));
        p_buckler.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(234, 48).mirror(false).addBox(0F, -3.9F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 2.356F, 0F, 0F));
        p_buckler.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(239, 48).mirror(false).addBox(0F, -4.2F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 3.142F, 0F, 0F));
        p_buckler.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(244, 48).mirror(false).addBox(0F, -4.5F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 3.927F, 0F, 0F));
        p_buckler.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(249, 48).mirror(false).addBox(0F, -3.9F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 4.712F, 0F, 0F));
        p_buckler.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(0, 54).mirror(false).addBox(0F, -4.2F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(1.1F, 0F, 0F, 5.498F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(101, 15).mirror().addBox(-1.98F, -1.2F, -2.16F, 3.96F, 2.6F, 4.32F),
                PartPose.offsetAndRotation(-6F, -8.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(82, 0).mirror(false).addBox(-0.55F, -2.2F, -0.55F, 1.1F, 9.6F, 1.1F)
                        .texOffs(106, 64).mirror(false).addBox(-0.75F, -1.4F, -0.75F, 1.5F, 0.6F, 1.5F)
                        .texOffs(115, 64).mirror(false).addBox(-0.75F, -0.4F, -0.75F, 1.5F, 0.6F, 1.5F)
                        .texOffs(124, 64).mirror(false).addBox(-0.75F, 0.6F, -0.75F, 1.5F, 0.6F, 1.5F)
                        .texOffs(133, 64).mirror(false).addBox(-0.75F, 1.6F, -0.75F, 1.5F, 0.6F, 1.5F)
                        .texOffs(225, 41).mirror(false).addBox(-0.9F, 5F, -0.9F, 1.8F, 2.4F, 1.8F)
                        .texOffs(35, 15).mirror(false).addBox(-1.9F, 6.6F, -1.7F, 3.8F, 4.2F, 3.4F)
                        .texOffs(120, 15).mirror(false).addBox(-1.5F, 7.2F, -2.3F, 3F, 3F, 4.6F)
                        .texOffs(234, 41).mirror(false).addBox(-2.05F, 6.92F, -1.85F, 4.1F, 0.6F, 3.7F)
                        .texOffs(0, 48).mirror(false).addBox(-2.05F, 7.7F, -1.85F, 4.1F, 0.6F, 3.7F),
                PartPose.offsetAndRotation(0F, 0.5F, -0.5F, 1.4F, 0F, 0F));
        p_weapon.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(5, 54).mirror(false).addBox(-0.557F, -0.695F, -0.724F, 1.114F, 1.39F, 1.035F),
                PartPose.offsetAndRotation(0.234F, 9.055F, -1.9F, -0.008F, 0F, -0.017F));
        p_weapon.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(142, 64).mirror(false).addBox(-0.859F, -0.661F, -0.193F, 1.718F, 1.322F, 0.644F),
                PartPose.offsetAndRotation(0.118F, 8.867F, 1.9F, 0.069F, 0F, 0.139F));
        p_weapon.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(14, 54).mirror(false).addBox(-0.618F, -0.837F, -0.629F, 0.883F, 1.675F, 1.257F),
                PartPose.offsetAndRotation(-1.9F, 9.511F, 0.067F, 0.236F, 0F, 0.118F));
        p_weapon.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(149, 64).mirror(false).addBox(-0.211F, -0.479F, -0.752F, 0.703F, 0.958F, 1.504F),
                PartPose.offsetAndRotation(1.9F, 8.608F, 1.056F, -0.3F, 0F, -0.15F));
        p_weapon.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(156, 64).mirror(false).addBox(-0.773F, -0.527F, -0.845F, 1.547F, 0.753F, 1.691F),
                PartPose.offsetAndRotation(-0.16F, 6.6F, 1.324F, 0.096F, 0.193F, 0F));
        p_weapon.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(55, 76).mirror(false).addBox(-0.845F, -0.494F, -0.565F, 1.691F, 0.988F, 0.807F),
                PartPose.offsetAndRotation(0.497F, 9.637F, -1.9F, -0.077F, 0F, -0.155F));
        p_weapon.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(165, 64).mirror(false).addBox(-0.835F, -0.64F, -0.255F, 1.67F, 1.279F, 0.85F),
                PartPose.offsetAndRotation(-0.267F, 7.801F, 1.9F, 0.011F, 0F, 0.022F));
        p_weapon.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(21, 54).mirror(false).addBox(-0.702F, -0.862F, -0.602F, 1.002F, 1.724F, 1.203F),
                PartPose.offsetAndRotation(-1.9F, 7.568F, 0.495F, 0.314F, 0F, 0.157F));
        p_weapon.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(30, 54).mirror(false).addBox(-0.278F, -0.884F, -0.837F, 0.925F, 1.768F, 1.675F),
                PartPose.offsetAndRotation(1.9F, 8.947F, 0.958F, -0.185F, 0F, -0.092F));
        p_weapon.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(62, 76).mirror(false).addBox(-0.578F, -0.411F, -0.479F, 1.156F, 0.588F, 0.957F),
                PartPose.offsetAndRotation(-0.259F, 6.6F, -1.062F, 0.096F, 0.192F, 0F));
        PartDefinition p_d59 = p_right_arm.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(175, 25).mirror().addBox(-1.71F, 0F, -1.8F, 3.42F, 2.181F, 3.6F)
                        .texOffs(156, 33).mirror().addBox(-1.35F, 1.381F, -1.44F, 2.7F, 2.181F, 2.88F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.28F, 0F, 0F));
        PartDefinition p_d60 = p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(192, 25).mirror().addBox(-1.476F, 0F, -1.53F, 2.952F, 2.181F, 3.06F)
                        .texOffs(169, 33).mirror().addBox(-1.116F, 1.381F, -1.116F, 2.232F, 2.181F, 2.232F)
                        .texOffs(37, 54).mirror().addBox(-1.24F, -0.9F, 0.306F, 2.48F, 1.8F, 1.377F),
                PartPose.offsetAndRotation(0F, 3.362F, 0F, -0.62F, 0F, 0F));
        PartDefinition p_d61 = p_d60.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(182, 33).mirror().addBox(-1.539F, -0.4F, -1.368F, 3.078F, 2.2F, 2.907F)
                        .texOffs(172, 64).mirror().addBox(-1.71F, -0.25F, -2.12F, 3.42F, 0.44F, 1.163F)
                        .texOffs(185, 64).mirror().addBox(-1.71F, 0.267F, -2.12F, 3.42F, 0.44F, 1.163F)
                        .texOffs(198, 64).mirror().addBox(-1.71F, 0.784F, -2.12F, 3.42F, 0.44F, 1.163F)
                        .texOffs(211, 64).mirror().addBox(-1.71F, 1.301F, -2.12F, 3.42F, 0.44F, 1.163F),
                PartPose.offsetAndRotation(0F, 3.362F, 0F, 0.34F, 0F, 0F));
        p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(48, 54).mirror().addBox(-0.445F, 0F, -1.436F, 0.889F, 0.66F, 2.12F),
                PartPose.offsetAndRotation(1.436F, 0.04F, -1.026F, 0.5F, 0F, 0F));
        p_d60.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(224, 64).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-1.08F, 0.6F, 1.08F, 0.5F, 0F, 0.2F));
        p_d60.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(229, 64).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-1.08F, 1.7F, 1.08F, 0.5F, 0F, 0.2F));
        p_d60.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(234, 64).mirror().addBox(-0.45F, -0.3F, -0.2F, 0.9F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(-1.08F, 2.8F, 1.08F, 0.5F, 0F, 0.2F));
        p_body.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(239, 64).mirror(false).addBox(-2.89F, 0F, -0.45F, 5.78F, 1.583F, 0.7F),
                PartPose.offsetAndRotation(0F, -9.2F, -3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(0, 68).mirror(false).addBox(-3.007F, 0F, -0.45F, 6.013F, 1.583F, 0.7F),
                PartPose.offsetAndRotation(0F, -7.7F, -3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(17, 68).mirror(false).addBox(-3.077F, 0F, -0.45F, 6.153F, 1.583F, 0.7F),
                PartPose.offsetAndRotation(0F, -6.2F, -3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(34, 68).mirror(false).addBox(-2.96F, 0F, -0.45F, 5.92F, 1.583F, 0.7F),
                PartPose.offsetAndRotation(0F, -4.7F, -3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(49, 68).mirror(false).addBox(-2.843F, 0F, -0.45F, 5.687F, 1.583F, 0.7F),
                PartPose.offsetAndRotation(0F, -3.2F, -3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(64, 68).mirror(false).addBox(-2.727F, 0F, -0.45F, 5.453F, 1.583F, 0.7F),
                PartPose.offsetAndRotation(0F, -1.7F, -3F, -0.12F, 0F, 0F));
        p_body.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(57, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -9F, -2.4F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(64, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -9F, -2.4F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(71, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -9F, -0.76F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(78, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -9F, -0.76F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(85, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -9F, 0.88F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(92, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -9F, 0.88F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(99, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -7.3F, -1.58F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(106, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -7.3F, -1.58F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(113, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -7.3F, 0.06F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(120, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -7.3F, 0.06F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(127, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -7.3F, 1.7F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(134, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -7.3F, 1.7F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(141, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -5.6F, -2.4F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(148, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -5.6F, -2.4F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(155, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -5.6F, -0.76F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(162, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -5.6F, -0.76F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(169, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -5.6F, 0.88F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(176, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -5.6F, 0.88F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(183, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -3.9F, -1.58F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(190, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -3.9F, -1.58F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(197, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -3.9F, 0.06F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(204, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -3.9F, 0.06F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(211, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -3.9F, 1.7F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(218, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -3.9F, 1.7F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(225, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -2.2F, -2.4F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(232, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -2.2F, -2.4F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(239, 54).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -2.2F, -0.76F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(246, 54).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -2.2F, -0.76F, 0F, 0F, 0.18F));
        p_body.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(0, 59).mirror(false).addBox(-0.2F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(4.4F, -2.2F, 0.88F, 0F, 0F, -0.18F));
        p_body.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(7, 59).mirror().addBox(-0.3F, 0F, 0F, 0.5F, 1.6F, 1.84F),
                PartPose.offsetAndRotation(-4.4F, -2.2F, 0.88F, 0F, 0F, 0.18F));
        PartDefinition p_shell = p_body.addOrReplaceChild("shell", CubeListBuilder.create()
                        .texOffs(91, 0).mirror(false).addBox(-5.2F, 0F, -0.4F, 10.4F, 9F, 1.6F)
                        .texOffs(172, 0).mirror(false).addBox(-4.4F, 0.8F, 1F, 8.8F, 7.4F, 1.2F)
                        .texOffs(207, 25).mirror(false).addBox(-3F, 1.8F, 2F, 6F, 5.2F, 1F),
                PartPose.offsetAndRotation(0F, -9.5F, 3F, 0.1F, 0F, 0F));
        p_shell.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(14, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(79, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(-3.2F, 1.6F, 1.2F, -0.1F, -0.35F, 0F));
        p_shell.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(23, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(86, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(0F, 1.6F, 2F, -0.1F, 0F, 0F));
        p_shell.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(32, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(93, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(3.2F, 1.6F, 1.2F, -0.1F, 0.35F, 0F));
        p_shell.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(41, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(100, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(-1.6F, 4.4F, 1.6F, 0F, -0.175F, 0F));
        p_shell.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(50, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(107, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(1.6F, 4.4F, 1.6F, 0F, 0.175F, 0F));
        p_shell.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(59, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(114, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(-3.2F, 7.2F, 1.2F, 0.1F, -0.35F, 0F));
        p_shell.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(68, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(121, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(0F, 7.2F, 2F, 0.1F, 0F, 0F));
        p_shell.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(77, 59).mirror(false).addBox(-1.4F, -1.2F, -0.3F, 2.8F, 2.5F, 1F)
                        .texOffs(128, 68).mirror(false).addBox(-0.9F, -0.8F, 0.5F, 1.8F, 1.7F, 0.6F),
                PartPose.offsetAndRotation(3.2F, 7.2F, 1.2F, 0.1F, 0.35F, 0F));
        p_shell.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(86, 59).mirror(false).addBox(-0.696F, -0.734F, -0.68F, 0.994F, 1.468F, 1.361F),
                PartPose.offsetAndRotation(-5.2F, 1.273F, 0.342F, 0.177F, 0F, 0.088F));
        p_shell.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(135, 68).mirror(false).addBox(-0.224F, -0.567F, -0.471F, 0.746F, 1.135F, 0.941F),
                PartPose.offsetAndRotation(5.2F, 6.165F, 0.343F, -0.255F, 0F, -0.127F));
        p_shell.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(69, 76).mirror(false).addBox(-0.584F, -0.438F, -0.482F, 1.167F, 0.626F, 0.964F),
                PartPose.offsetAndRotation(-2.855F, 0F, 1.026F, 0.095F, 0.19F, 0F));
        p_shell.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(76, 76).mirror(false).addBox(-0.457F, -0.401F, -0.196F, 0.914F, 0.802F, 0.653F),
                PartPose.offsetAndRotation(3.813F, 7.181F, 2F, -0.091F, 0F, -0.182F));
        p_shell.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(93, 59).mirror(false).addBox(-0.447F, -0.833F, -0.53F, 0.638F, 1.665F, 1.06F),
                PartPose.offsetAndRotation(-5.2F, 7.849F, 0.247F, 0.3F, 0F, 0.15F));
        p_shell.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(140, 68).mirror(false).addBox(-0.189F, -0.41F, -0.572F, 0.63F, 0.819F, 1.145F),
                PartPose.offsetAndRotation(5.2F, 3.07F, 0.007F, -0.227F, 0F, -0.113F));
        p_shell.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(81, 76).mirror(false).addBox(-0.671F, -0.403F, -0.402F, 1.343F, 0.576F, 0.803F),
                PartPose.offsetAndRotation(-1.533F, 0F, 1.177F, -0.046F, -0.093F, 0F));
        p_shell.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(147, 68).mirror(false).addBox(-0.483F, -0.613F, -0.171F, 0.966F, 1.225F, 0.571F),
                PartPose.offsetAndRotation(-3.771F, 6.299F, 2F, 0.152F, 0F, 0.304F));
        p_shell.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(152, 68).mirror(false).addBox(-0.516F, -0.408F, -0.78F, 0.738F, 0.816F, 1.56F),
                PartPose.offsetAndRotation(-5.2F, 1.236F, -0.095F, 0.05F, 0F, 0.025F));
        p_shell.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(159, 68).mirror(false).addBox(-0.181F, -0.83F, -0.481F, 0.604F, 1.66F, 0.963F),
                PartPose.offsetAndRotation(5.2F, 4.228F, 1.383F, -0.163F, 0F, -0.081F));
        p_shell.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(164, 68).mirror(false).addBox(-0.631F, -0.671F, -0.802F, 1.261F, 0.959F, 1.603F),
                PartPose.offsetAndRotation(1.963F, 0F, 1.371F, -0.125F, -0.251F, 0F));
        p_shell.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(88, 76).mirror(false).addBox(-0.787F, -0.416F, -0.196F, 1.574F, 0.833F, 0.653F),
                PartPose.offsetAndRotation(-1.086F, 1.967F, 2F, 0.004F, 0F, 0.008F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(52, 15).mirror(false).addBox(-1.7F, -1.7F, 0F, 3.4F, 3.4F, 4.5F)
                        .texOffs(137, 15).mirror(false).addBox(-2.108F, -1.02F, 0.2F, 4.216F, 2.21F, 4.1F)
                        .texOffs(197, 33).mirror(false).addBox(-1.156F, 1.428F, 0.1F, 2.312F, 0.5F, 4.3F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.5F, 0F, 0F));
        p_tail1.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(173, 68).mirror(false).addBox(-0.935F, -0.5F, -0.547F, 1.87F, 0.6F, 1.823F)
                        .texOffs(182, 68).mirror(false).addBox(-0.711F, -0.675F, 0F, 1.421F, 0.25F, 1.312F)
                        .texOffs(191, 68).mirror(false).addBox(-0.262F, -1.79F, 0.091F, 0.524F, 1.19F, 0.729F),
                PartPose.offsetAndRotation(0F, -1.7F, 0.8F, -0.25F, 0F, 0F));
        p_tail1.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(196, 68).mirror(false).addBox(-0.935F, -0.5F, -0.547F, 1.87F, 0.6F, 1.823F)
                        .texOffs(205, 68).mirror(false).addBox(-0.711F, -0.675F, 0F, 1.421F, 0.25F, 1.312F)
                        .texOffs(214, 68).mirror(false).addBox(-0.262F, -1.79F, 0.091F, 0.524F, 1.19F, 0.729F),
                PartPose.offsetAndRotation(0F, -1.7F, 3.5F, -0.25F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(158, 15).mirror(false).addBox(-1.275F, -1.275F, 0F, 2.55F, 2.55F, 4.5F)
                        .texOffs(222, 25).mirror(false).addBox(-1.581F, -0.765F, 0.2F, 3.162F, 1.657F, 4.1F)
                        .texOffs(214, 33).mirror(false).addBox(-0.867F, 1.071F, 0.1F, 1.734F, 0.5F, 4.3F),
                PartPose.offsetAndRotation(0F, 0F, 4.2F, -0.12F, 0F, 0F));
        p_tail2.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(219, 68).mirror(false).addBox(-0.701F, -0.5F, -0.547F, 1.403F, 0.6F, 1.823F)
                        .texOffs(228, 68).mirror(false).addBox(-0.533F, -0.675F, 0F, 1.066F, 0.25F, 1.312F)
                        .texOffs(95, 76).mirror(false).addBox(-0.196F, -1.492F, 0.091F, 0.393F, 0.892F, 0.729F),
                PartPose.offsetAndRotation(0F, -1.275F, 0.8F, -0.25F, 0F, 0F));
        p_tail2.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(237, 68).mirror(false).addBox(-0.701F, -0.5F, -0.547F, 1.403F, 0.6F, 1.823F)
                        .texOffs(246, 68).mirror(false).addBox(-0.533F, -0.675F, 0F, 1.066F, 0.25F, 1.312F)
                        .texOffs(100, 76).mirror(false).addBox(-0.196F, -1.492F, 0.091F, 0.393F, 0.892F, 0.729F),
                PartPose.offsetAndRotation(0F, -1.275F, 3.5F, -0.25F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(241, 25).mirror(false).addBox(-0.85F, -0.85F, 0F, 1.7F, 1.7F, 4.5F)
                        .texOffs(0, 33).mirror(false).addBox(-1.054F, -0.51F, 0.2F, 2.108F, 1.105F, 4.1F)
                        .texOffs(229, 33).mirror(false).addBox(-0.578F, 0.714F, 0.1F, 1.156F, 0.5F, 4.3F)
                        .texOffs(0, 72).mirror(false).addBox(-0.35F, -0.35F, 4.2F, 0.7F, 0.7F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 4.2F, -0.12F, 0F, 0F));
        p_tail3.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(7, 72).mirror(false).addBox(-0.468F, -0.5F, -0.547F, 0.935F, 0.6F, 1.823F)
                        .texOffs(14, 72).mirror(false).addBox(-0.355F, -0.675F, 0F, 0.711F, 0.25F, 1.312F)
                        .texOffs(105, 76).mirror(false).addBox(-0.131F, -1.195F, 0.091F, 0.262F, 0.595F, 0.729F),
                PartPose.offsetAndRotation(0F, -0.85F, 0.8F, -0.25F, 0F, 0F));
        p_tail3.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(21, 72).mirror(false).addBox(-0.468F, -0.5F, -0.547F, 0.935F, 0.6F, 1.823F)
                        .texOffs(28, 72).mirror(false).addBox(-0.355F, -0.675F, 0F, 0.711F, 0.25F, 1.312F)
                        .texOffs(110, 76).mirror(false).addBox(-0.131F, -1.195F, 0.091F, 0.262F, 0.595F, 0.729F),
                PartPose.offsetAndRotation(0F, -0.85F, 3.5F, -0.25F, 0F, 0F));
        PartDefinition p_d128 = p_body.addOrReplaceChild("d128", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.9F, -3.2F, 0F, 0F, 0F));
        p_d128.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(100, 59).mirror(false).addBox(-0.623F, 0F, -0.225F, 1.247F, 2.99F, 0.45F)
                        .texOffs(35, 72).mirror(false).addBox(-0.623F, 2.905F, -0.293F, 1.247F, 1.367F, 0.585F)
                        .texOffs(115, 76).mirror(false).addBox(-0.51F, 4.172F, -0.18F, 0.363F, 0.721F, 0.36F)
                        .texOffs(120, 76).mirror(false).addBox(0.057F, 4.172F, -0.18F, 0.363F, 0.6F, 0.36F),
                PartPose.offsetAndRotation(-1.133F, 0F, -0.175F, -0.2F, 0F, 0F));
        p_d128.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(107, 59).mirror(false).addBox(-0.623F, 0F, -0.225F, 1.247F, 2.637F, 0.45F)
                        .texOffs(42, 72).mirror(false).addBox(-0.623F, 2.561F, -0.293F, 1.247F, 1.205F, 0.585F)
                        .texOffs(125, 76).mirror(false).addBox(-0.51F, 3.667F, -0.18F, 0.363F, 0.777F, 0.36F)
                        .texOffs(130, 76).mirror(false).addBox(0.057F, 3.667F, -0.18F, 0.363F, 0.39F, 0.36F),
                PartPose.offsetAndRotation(0F, 0F, 0.175F, -0.2F, 0F, 0F));
        p_d128.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(19, 48).mirror(false).addBox(-0.623F, 0F, -0.225F, 1.247F, 3.207F, 0.45F)
                        .texOffs(49, 72).mirror(false).addBox(-0.623F, 3.116F, -0.293F, 1.247F, 1.466F, 0.585F)
                        .texOffs(135, 76).mirror(false).addBox(-0.51F, 4.482F, -0.18F, 0.363F, 0.923F, 0.36F)
                        .texOffs(140, 76).mirror(false).addBox(0.057F, 4.482F, -0.18F, 0.363F, 0.524F, 0.36F),
                PartPose.offsetAndRotation(1.133F, 0F, -0.175F, -0.2F, 0F, 0F));
        p_body.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(145, 76).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(150, 76).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(-3.4F, -0.9F, -3.4F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(56, 72).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 1.08F, 0.6F)
                        .texOffs(155, 76).mirror(false).addBox(-0.18F, 0.9F, -0.18F, 0.36F, 0.9F, 0.36F),
                PartPose.offsetAndRotation(-2.2F, -0.9F, -3.4F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(160, 76).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 0.9F, 0.6F)
                        .texOffs(165, 76).mirror(false).addBox(-0.18F, 0.75F, -0.18F, 0.36F, 0.75F, 0.36F),
                PartPose.offsetAndRotation(2.4F, -0.9F, -3.4F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(61, 72).mirror(false).addBox(-0.3F, 0F, -0.3F, 0.6F, 1.08F, 0.6F)
                        .texOffs(170, 76).mirror(false).addBox(-0.18F, 0.9F, -0.18F, 0.36F, 0.9F, 0.36F),
                PartPose.offsetAndRotation(3.5F, -0.9F, -3.4F, 0F, 0F, 0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.7F, 16F, 0F, 0F, 0F, 0F));
        PartDefinition p_d136 = p_left_leg.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(175, 15).mirror(false).addBox(-1.995F, 0F, -2.375F, 3.99F, 2.082F, 4.75F)
                        .texOffs(17, 33).mirror(false).addBox(-1.615F, 1.282F, -1.9F, 3.23F, 2.082F, 3.8F)
                        .texOffs(34, 33).mirror(false).addBox(1.14F, 0.2F, -1.71F, 1.14F, 2.08F, 3.42F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.42F, 0F, 0F));
        PartDefinition p_d137 = p_d136.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(0, 41).mirror(false).addBox(-1.52F, 0F, -1.615F, 3.04F, 1.856F, 3.23F)
                        .texOffs(26, 48).mirror(false).addBox(-1.14F, 1.056F, -1.14F, 2.28F, 1.856F, 2.28F),
                PartPose.offsetAndRotation(0F, 3.164F, 0F, 1.04F, 0F, 0F));
        PartDefinition p_d138 = p_d137.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(39, 48).mirror(false).addBox(-1.14F, 0F, -1.178F, 2.28F, 1.404F, 2.356F)
                        .texOffs(52, 48).mirror(false).addBox(-1.254F, 0.604F, -1.33F, 2.508F, 1.404F, 2.66F),
                PartPose.offsetAndRotation(0F, 2.712F, 0F, -0.96F, 0F, 0F));
        p_d138.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(17, 41).mirror(false).addBox(-1.995F, 0F, -2.308F, 3.99F, 1.2F, 3.848F)
                        .texOffs(114, 59).mirror(false).addBox(-2.315F, 0.336F, -3.437F, 1.463F, 0.864F, 2.565F)
                        .texOffs(66, 72).mirror(false).addBox(-1.932F, 0.696F, -4.317F, 0.697F, 0.504F, 1.1F)
                        .texOffs(125, 59).mirror(false).addBox(-0.732F, 0.336F, -3.745F, 1.463F, 0.864F, 2.565F)
                        .texOffs(73, 72).mirror(false).addBox(-0.348F, 0.696F, -4.625F, 0.697F, 0.504F, 1.1F)
                        .texOffs(136, 59).mirror(false).addBox(0.852F, 0.336F, -3.437F, 1.463F, 0.864F, 2.565F)
                        .texOffs(80, 72).mirror(false).addBox(1.235F, 0.696F, -4.317F, 0.697F, 0.504F, 1.1F),
                PartPose.offsetAndRotation(0F, 1.808F, 0F, 0.34F, 0F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.7F, 16F, 0F, 0F, 0F, 0F));
        PartDefinition p_d140 = p_right_leg.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(194, 15).mirror().addBox(-1.995F, 0F, -2.375F, 3.99F, 2.082F, 4.75F)
                        .texOffs(47, 33).mirror().addBox(-1.615F, 1.282F, -1.9F, 3.23F, 2.082F, 3.8F)
                        .texOffs(64, 33).mirror().addBox(-2.28F, 0.2F, -1.71F, 1.14F, 2.08F, 3.42F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.42F, 0F, 0F));
        PartDefinition p_d141 = p_d140.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(34, 41).mirror().addBox(-1.52F, 0F, -1.615F, 3.04F, 1.856F, 3.23F)
                        .texOffs(65, 48).mirror().addBox(-1.14F, 1.056F, -1.14F, 2.28F, 1.856F, 2.28F),
                PartPose.offsetAndRotation(0F, 3.164F, 0F, 1.04F, 0F, 0F));
        PartDefinition p_d142 = p_d141.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(78, 48).mirror().addBox(-1.14F, 0F, -1.178F, 2.28F, 1.404F, 2.356F)
                        .texOffs(91, 48).mirror().addBox(-1.254F, 0.604F, -1.33F, 2.508F, 1.404F, 2.66F),
                PartPose.offsetAndRotation(0F, 2.712F, 0F, -0.96F, 0F, 0F));
        p_d142.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(51, 41).mirror().addBox(-1.995F, 0F, -2.308F, 3.99F, 1.2F, 3.848F)
                        .texOffs(147, 59).mirror().addBox(-2.315F, 0.336F, -3.437F, 1.463F, 0.864F, 2.565F)
                        .texOffs(87, 72).mirror().addBox(-1.932F, 0.696F, -4.317F, 0.697F, 0.504F, 1.1F)
                        .texOffs(158, 59).mirror().addBox(-0.732F, 0.336F, -3.745F, 1.463F, 0.864F, 2.565F)
                        .texOffs(94, 72).mirror().addBox(-0.348F, 0.696F, -4.625F, 0.697F, 0.504F, 1.1F)
                        .texOffs(169, 59).mirror().addBox(0.852F, 0.336F, -3.437F, 1.463F, 0.864F, 2.565F)
                        .texOffs(101, 72).mirror().addBox(1.235F, 0.696F, -4.317F, 0.697F, 0.504F, 1.1F),
                PartPose.offsetAndRotation(0F, 1.808F, 0F, 0.34F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "club_smash" -> Style.OVERHEAD;
            case "shell_rush" -> Style.CHARGE;
            default -> null;
        };
    }

    @Override
    protected float armSwing(ScalekinWarriorEntity e) {
        return e.isGuarding() ? 0F : 0.5F;
    }

    @Override
    protected void poseState(ScalekinWarriorEntity e, float age, float walk) {
        body.zRot += Mth.sin(age * 0.6662F * 0.5F) * 0.05F * walk;      // waddle
        if (weapon != null) weapon.xRot -= 0.5F;                            // club hangs toward the ground
        if (e.beastState() == ScalekinWarriorEntity.STATE_GUARD) {
            body.xRot += 0.4F; body.y += 1.6F;
            head.xRot += 0.35F; head.y += 1.0F;
            leftArm.xRot -= 1.35F; leftArm.yRot -= 0.55F;
            rightArm.xRot += 0.2F;
            leftLeg.xRot -= 0.45F; rightLeg.xRot += 0.35F;
            shell.xRot -= 0.1F;
        }
    }
}
