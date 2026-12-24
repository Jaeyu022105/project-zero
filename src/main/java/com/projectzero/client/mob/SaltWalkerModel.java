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
import com.projectzero.mobs.undead.SaltWalkerEntity;

/**
 * Salt-walker (built in {@code tools/mobs/round2.py}): crusted, it trudges heavily with its arms hanging forward;
 * the crust plates drop away one by one as the crust is broken or washed off, and bare ({@code STATE_BARE}) it
 * straightens and lopes. Attacks: {@code salt_swipe} (a crusted arm brought down) and {@code brine_grab}.
 */
public class SaltWalkerModel extends Round2BipedModel<SaltWalkerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("salt_walker"), "main");

    private final ModelPart[] crust;

    public SaltWalkerModel(ModelPart root) {
        super(root);
        crust = new ModelPart[]{
                head.getChild("crust_head"), body.getChild("crust_back"), body.getChild("crust_chest"),
                leftArm.getChild("crust_left_arm"), rightArm.getChild("crust_right_arm"),
                leftLeg.getChild("crust_left_leg"), rightLeg.getChild("crust_right_leg"),
                leftArm.getChild("crust_left_fist"), rightArm.getChild("crust_right_fist")};
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 12).mirror(false).addBox(-3.52F, -12F, -1.9F, 7.04F, 2.16F, 3.8F)
                        .texOffs(0, 0).mirror(false).addBox(-2.72F, -10.32F, -1.5F, 5.44F, 6.72F, 3.2F)
                        .texOffs(25, 12).mirror(false).addBox(-2.16F, -4.32F, -1.3F, 4.32F, 3.12F, 2.8F)
                        .texOffs(42, 12).mirror(false).addBox(-3.04F, -1.92F, -1.8F, 6.08F, 2.04F, 3.6F)
                        .texOffs(27, 20).mirror(false).addBox(2.99F, -10.3F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(38, 20).mirror().addBox(-3.69F, -10.3F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(183, 58).mirror(false).addBox(-3.14F, -10.5F, 1.5F, 6.28F, 0.7F, 0.6F)
                        .texOffs(49, 20).mirror(false).addBox(2.79F, -8.92F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(60, 20).mirror().addBox(-3.49F, -8.92F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(200, 58).mirror(false).addBox(-2.94F, -9.12F, 1.5F, 5.88F, 0.7F, 0.6F)
                        .texOffs(71, 20).mirror(false).addBox(2.59F, -7.54F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(82, 20).mirror().addBox(-3.29F, -7.54F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(215, 58).mirror(false).addBox(-2.74F, -7.74F, 1.5F, 5.48F, 0.7F, 0.6F)
                        .texOffs(93, 20).mirror(false).addBox(2.39F, -6.16F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(104, 20).mirror().addBox(-3.09F, -6.16F, -1.7F, 0.7F, 0.75F, 3.6F)
                        .texOffs(230, 58).mirror(false).addBox(-2.54F, -6.36F, 1.5F, 5.08F, 0.7F, 0.6F)
                        .texOffs(65, 12).mirror(false).addBox(-0.5F, -10.08F, -2.15F, 1F, 5.04F, 0.6F)
                        .texOffs(245, 58).mirror(false).addBox(-0.5F, -11.28F, 1.8F, 1F, 1F, 1F)
                        .texOffs(250, 58).mirror(false).addBox(-0.5F, -9.36F, 1.8F, 1F, 1F, 1F)
                        .texOffs(0, 62).mirror(false).addBox(-0.5F, -7.44F, 1.8F, 1F, 1F, 1F)
                        .texOffs(5, 62).mirror(false).addBox(-0.5F, -5.52F, 1.8F, 1F, 1F, 1F)
                        .texOffs(10, 62).mirror(false).addBox(-0.5F, -3.6F, 1.8F, 1F, 1F, 1F)
                        .texOffs(15, 62).mirror(false).addBox(-0.5F, -1.68F, 1.8F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 12F, 0F, 0.15F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(21, 0).mirror(false).addBox(-2.8F, -6.8F, -2.7F, 5.6F, 4.216F, 5.6F)
                        .texOffs(143, 0).mirror(false).addBox(-2.3F, -2.856F, -2.6F, 4.6F, 2.04F, 4.6F)
                        .texOffs(115, 20).mirror(false).addBox(-1.6F, -1.2F, -1.2F, 3.2F, 1.6F, 2.6F)
                        .texOffs(43, 49).mirror(false).addBox(1.568F, -2.176F, -2.82F, 0.896F, 1.36F, 0.4F)
                        .texOffs(130, 20).mirror(false).addBox(2.016F, -1.768F, -2.6F, 0.952F, 1.768F, 2.7F)
                        .texOffs(48, 49).mirror().addBox(-2.464F, -2.176F, -2.82F, 0.896F, 1.36F, 0.4F)
                        .texOffs(139, 20).mirror().addBox(-2.968F, -1.768F, -2.6F, 0.952F, 1.768F, 2.7F)
                        .texOffs(20, 62).mirror(false).addBox(-1.5F, -1.156F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(25, 62).mirror(false).addBox(-0.98F, -1.156F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(30, 62).mirror(false).addBox(-0.46F, -1.156F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(35, 62).mirror(false).addBox(0.06F, -1.156F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(40, 62).mirror(false).addBox(0.58F, -1.156F, -2.75F, 0.4F, 0.75F, 0.5F)
                        .texOffs(45, 62).mirror(false).addBox(1.1F, -1.156F, -2.75F, 0.4F, 0.75F, 0.5F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(53, 49).mirror(false).addBox(-1.075F, -0.85F, -0.25F, 2.15F, 1.8F, 1F)
                        .texOffs(50, 62).mirror(false).addBox(-0.675F, -0.5F, -0.6F, 1.35F, 1F, 0.6F),
                PartPose.offsetAndRotation(1.344F, -3.808F, -2.7F, 0F, -0.12F, -0.18F));
        p_head.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(62, 49).mirror(false).addBox(-1.375F, -0.75F, -0.95F, 2.75F, 1F, 1.9F)
                        .texOffs(73, 49).mirror(false).addBox(-0.775F, -1.25F, -0.4F, 1.75F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(1.344F, -4.658F, -2.8F, 0.12F, -0.12F, -0.28F));
        p_head.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(82, 49).mirror(false).addBox(-0.84F, -0.4F, -0.45F, 1.68F, 0.9F, 1.2F),
                PartPose.offsetAndRotation(1.68F, -2.652F, -2.7F, 0.1F, -0.35F, 0.2F));
        p_head.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(35, 33).mirror(false).addBox(-0.2F, -0.72F, -0.4F, 0.68F, 1.6F, 1.04F)
                        .texOffs(57, 62).mirror(false).addBox(0.38F, -0.4F, -0.24F, 0.2F, 0.88F, 0.56F),
                PartPose.offsetAndRotation(2.8F, -3.608F, 0.27F, 0F, -0.35F, 0F));
        p_head.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(91, 49).mirror().addBox(-1.075F, -0.85F, -0.25F, 2.15F, 1.8F, 1F)
                        .texOffs(62, 62).mirror().addBox(-0.675F, -0.5F, -0.6F, 1.35F, 1F, 0.6F),
                PartPose.offsetAndRotation(-1.344F, -3.808F, -2.7F, 0F, 0.12F, 0.18F));
        p_head.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(100, 49).mirror().addBox(-1.375F, -0.75F, -0.95F, 2.75F, 1F, 1.9F)
                        .texOffs(111, 49).mirror().addBox(-0.775F, -1.25F, -0.4F, 1.75F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-1.344F, -4.658F, -2.8F, 0.12F, 0.12F, 0.28F));
        p_head.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(120, 49).mirror().addBox(-0.84F, -0.4F, -0.45F, 1.68F, 0.9F, 1.2F),
                PartPose.offsetAndRotation(-1.68F, -2.652F, -2.7F, 0.1F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(42, 33).mirror().addBox(-0.48F, -0.72F, -0.4F, 0.68F, 1.6F, 1.04F)
                        .texOffs(69, 62).mirror().addBox(-0.58F, -0.4F, -0.24F, 0.2F, 0.88F, 0.56F),
                PartPose.offsetAndRotation(-2.8F, -3.608F, 0.27F, 0F, 0.35F, 0F));
        p_head.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(129, 49).mirror(false).addBox(-0.248F, 0F, -0.413F, 0.495F, 1.496F, 0.55F)
                        .texOffs(74, 62).mirror(false).addBox(-0.385F, 1.02F, -0.55F, 0.77F, 0.68F, 0.66F),
                PartPose.offsetAndRotation(0F, -4.008F, -2.7F, -0.22F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(161, 12).mirror(false).addBox(-2.2F, 0.3F, -1.9F, 4.4F, 1.2F, 3.4F)
                        .texOffs(49, 33).mirror(false).addBox(-1.5F, 0.2F, -1.6F, 3F, 0.5F, 3F)
                        .texOffs(79, 62).mirror(false).addBox(-1.1F, 0.9F, -2.3F, 2.2F, 0.9F, 0.9F)
                        .texOffs(88, 62).mirror(false).addBox(-1.3F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(93, 62).mirror(false).addBox(-0.76F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(98, 62).mirror(false).addBox(-0.22F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(103, 62).mirror(false).addBox(0.32F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(108, 62).mirror(false).addBox(0.86F, -0.35F, -1.95F, 0.4F, 0.8F, 0.45F)
                        .texOffs(148, 20).mirror(false).addBox(1.7F, -1.4F, 0.2F, 0.7F, 2.2F, 1.2F)
                        .texOffs(155, 20).mirror().addBox(-2.4F, -1.4F, 0.2F, 0.7F, 2.2F, 1.2F),
                PartPose.offsetAndRotation(0F, -1.6F, -1F, 0.2F, 0F, 0F));
        PartDefinition p_crust_head = p_head.addOrReplaceChild("crust_head", CubeListBuilder.create()
                        .texOffs(46, 0).mirror(false).addBox(-3.2F, -0.9F, -2.9F, 6.4F, 1.9F, 6.2F)
                        .texOffs(70, 12).mirror(false).addBox(-2.2F, -1.8F, -2F, 4.8F, 1.2F, 4.6F)
                        .texOffs(162, 20).mirror(false).addBox(0.4F, -2.8F, -0.9F, 2.2F, 1.6F, 2.2F),
                PartPose.offsetAndRotation(0F, -6.8F, 0F, 0F, 0F, 0F));
        p_crust_head.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(113, 62).mirror(false).addBox(-0.866F, -0.466F, -0.575F, 1.731F, 0.933F, 0.822F),
                PartPose.offsetAndRotation(-1.933F, 0.416F, -2.9F, -0.115F, 0F, -0.231F));
        p_crust_head.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(134, 49).mirror(false).addBox(-0.804F, -0.834F, -0.204F, 1.609F, 1.668F, 0.68F),
                PartPose.offsetAndRotation(0.026F, -0.67F, 3.3F, -0.09F, 0F, -0.18F));
        p_crust_head.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(62, 33).mirror(false).addBox(-0.656F, -0.872F, -0.579F, 0.937F, 1.745F, 1.158F),
                PartPose.offsetAndRotation(-3.2F, 0.611F, -0.845F, -0.033F, 0F, -0.016F));
        p_crust_head.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(69, 33).mirror(false).addBox(-0.265F, -0.554F, -0.943F, 0.885F, 1.108F, 1.886F),
                PartPose.offsetAndRotation(3.2F, -0.198F, 2.354F, -0.22F, 0F, -0.11F));
        p_crust_head.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(76, 33).mirror(false).addBox(-0.51F, -0.741F, -0.513F, 1.021F, 1.058F, 1.026F),
                PartPose.offsetAndRotation(1.117F, -0.9F, 0.38F, 0.098F, 0.197F, 0F));
        p_crust_head.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(141, 49).mirror(false).addBox(-1.083F, -0.696F, -0.597F, 2.165F, 1.392F, 0.853F),
                PartPose.offsetAndRotation(1.875F, -0.16F, -2.9F, 0.041F, 0F, 0.082F));
        p_crust_head.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(120, 62).mirror(false).addBox(-0.575F, -0.495F, -0.243F, 1.15F, 0.99F, 0.81F),
                PartPose.offsetAndRotation(-2.044F, -0.356F, 3.3F, -0.067F, 0F, -0.135F));
        p_crust_head.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(85, 33).mirror(false).addBox(-0.847F, -0.631F, -0.516F, 1.211F, 1.261F, 1.031F),
                PartPose.offsetAndRotation(-3.2F, 0.309F, -0.482F, -0.216F, 0F, -0.108F));
        p_crust_head.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(94, 33).mirror(false).addBox(-0.319F, -0.894F, -0.906F, 1.062F, 1.789F, 1.812F),
                PartPose.offsetAndRotation(3.2F, -0.462F, 1.28F, -0.21F, 0F, -0.105F));
        p_crust_head.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(175, 20).mirror(false).addBox(-0.697F, -0.78F, -1.093F, 1.393F, 1.114F, 2.186F),
                PartPose.offsetAndRotation(-0.855F, -0.9F, 1.531F, -0.09F, -0.179F, 0F));
        p_crust_head.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(150, 49).mirror(false).addBox(-0.486F, -0.984F, -0.647F, 0.973F, 1.968F, 0.925F),
                PartPose.offsetAndRotation(2.009F, 0.152F, -2.9F, -0.139F, 0F, -0.278F));
        p_crust_head.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(155, 49).mirror(false).addBox(-0.917F, -0.588F, -0.276F, 1.833F, 1.176F, 0.921F),
                PartPose.offsetAndRotation(-0.2F, -0.307F, 3.3F, 0.133F, 0F, 0.265F));
        p_crust_head.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(103, 33).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(112, 33).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-1.28F, -0.6F, -1.16F, 0.4F, 0.6F, 0.5F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(180, 12).mirror(false).addBox(-1.3F, -1.1F, -1.3F, 2.6F, 2.2F, 2.6F),
                PartPose.offsetAndRotation(5F, -10.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d22 = p_left_arm.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(186, 20).mirror(false).addBox(-0.9F, 0F, -0.9F, 1.8F, 2.916F, 1.8F)
                        .texOffs(195, 20).mirror(false).addBox(-0.7F, 2.116F, -0.75F, 1.4F, 2.916F, 1.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.14F, 0F, 0F));
        PartDefinition p_d23 = p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(204, 20).mirror(false).addBox(-0.85F, 0F, -0.8F, 1.7F, 2.916F, 1.6F)
                        .texOffs(213, 20).mirror(false).addBox(-0.6F, 2.116F, -0.6F, 1.2F, 2.916F, 1.2F)
                        .texOffs(162, 49).mirror(false).addBox(-0.714F, -0.9F, 0.16F, 1.428F, 1.8F, 0.72F)
                        .texOffs(121, 33).mirror(false).addBox(-1F, -0.9F, -1F, 2F, 1.7F, 2F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, -0.44F, 0F, 0F));
        PartDefinition p_d24 = p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(222, 20).mirror(false).addBox(-0.768F, 0F, -1.26F, 1.536F, 1.6F, 2.52F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d25 = p_d24.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(169, 49).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, -0.945F, -0.18F, 0F, 0.165F));
        p_d25.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(174, 49).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(127, 62).mirror(false).addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d27 = p_d24.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(179, 49).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, -0.315F, -0.06F, 0F, 0.165F));
        p_d27.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(184, 49).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(132, 62).mirror(false).addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d29 = p_d24.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(189, 49).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, 0.315F, 0.06F, 0F, 0.165F));
        p_d29.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(194, 49).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(137, 62).mirror(false).addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d31 = p_d24.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(199, 49).mirror(false).addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(0.144F, 1.5F, 0.945F, 0.18F, 0F, 0.165F));
        p_d31.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(204, 49).mirror(false).addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(142, 62).mirror(false).addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, 0.3F));
        p_d24.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(209, 49).mirror(false).addBox(-0.284F, 0F, -0.284F, 0.567F, 1.612F, 0.567F)
                        .texOffs(147, 62).mirror(false).addBox(-0.158F, 1.508F, -0.158F, 0.315F, 0.72F, 0.315F),
                PartPose.offsetAndRotation(-0.24F, 0.56F, -1.06F, -0.55F, 0F, 0.15F));
        PartDefinition p_crust_left_arm = p_left_arm.addOrReplaceChild("crust_left_arm", CubeListBuilder.create()
                        .texOffs(75, 0).mirror(false).addBox(-1.7F, -3F, -1.7F, 3.4F, 4.2F, 3.4F),
                PartPose.offsetAndRotation(0F, 2F, 0F, 0F, 0F, 0F));
        p_crust_left_arm.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(130, 33).mirror(false).addBox(-0.475F, -0.903F, -0.905F, 0.95F, 1.805F, 1.293F),
                PartPose.offsetAndRotation(0.513F, -2.256F, -1.7F, -0.042F, 0F, -0.083F));
        p_crust_left_arm.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(214, 49).mirror(false).addBox(-0.839F, -0.846F, -0.284F, 1.678F, 1.692F, 0.945F),
                PartPose.offsetAndRotation(0.91F, -0.742F, 1.7F, -0.041F, 0F, -0.082F));
        p_crust_left_arm.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(137, 33).mirror(false).addBox(-0.489F, -0.732F, -0.941F, 0.698F, 1.464F, 1.882F),
                PartPose.offsetAndRotation(-1.7F, -2.064F, -0.97F, -0.251F, 0F, -0.126F));
        p_crust_left_arm.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(144, 33).mirror(false).addBox(-0.351F, -0.992F, -0.554F, 1.17F, 1.985F, 1.109F),
                PartPose.offsetAndRotation(1.7F, -0.647F, 0.017F, 0.062F, 0F, 0.031F));
        p_crust_left_arm.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(152, 62).mirror(false).addBox(-0.695F, -0.548F, -0.482F, 1.39F, 0.783F, 0.964F),
                PartPose.offsetAndRotation(-0.864F, -3F, -0.611F, -0.14F, -0.281F, 0F));
        p_crust_left_arm.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(153, 33).mirror(false).addBox(-0.5F, -0.855F, -0.764F, 1F, 1.711F, 1.092F),
                PartPose.offsetAndRotation(-1.134F, 0.259F, -1.7F, 0.048F, 0F, 0.096F));
        p_crust_left_arm.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(221, 49).mirror(false).addBox(-0.747F, -0.871F, -0.264F, 1.495F, 1.741F, 0.879F),
                PartPose.offsetAndRotation(0.52F, -2.019F, 1.7F, 0.009F, 0F, 0.018F));
        p_crust_left_arm.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(233, 20).mirror(false).addBox(-0.867F, -0.958F, -1.001F, 1.238F, 1.915F, 2.003F),
                PartPose.offsetAndRotation(-1.7F, -0.322F, 0.59F, -0.148F, 0F, -0.074F));
        p_crust_left_arm.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(162, 33).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(171, 33).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-0.68F, -2.7F, -0.68F, 0.4F, 0.6F, 0.5F));
        PartDefinition p_crust_left_fist = p_left_arm.addOrReplaceChild("crust_left_fist", CubeListBuilder.create()
                        .texOffs(164, 0).mirror(false).addBox(-1.8F, -1.6F, -2.3F, 3.6F, 3.8F, 3.8F),
                PartPose.offsetAndRotation(0F, 9.5F, 0F, 0F, 0F, 0F));
        p_crust_left_fist.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(228, 49).mirror(false).addBox(-0.627F, -0.767F, -0.602F, 1.253F, 1.534F, 0.86F),
                PartPose.offsetAndRotation(-0.043F, -0.871F, -2.3F, -0.153F, 0F, -0.306F));
        p_crust_left_fist.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(244, 20).mirror(false).addBox(-0.975F, -1.072F, -0.327F, 1.95F, 2.143F, 1.089F),
                PartPose.offsetAndRotation(-1.186F, -0.394F, 1.5F, 0.128F, 0F, 0.255F));
        p_crust_left_fist.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(0, 27).mirror(false).addBox(-0.66F, -0.55F, -1.032F, 0.943F, 1.1F, 2.065F),
                PartPose.offsetAndRotation(-1.8F, -1.046F, -1.432F, 0.072F, 0F, 0.036F));
        p_crust_left_fist.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(235, 49).mirror(false).addBox(-0.351F, -0.658F, -0.471F, 1.172F, 1.317F, 0.942F),
                PartPose.offsetAndRotation(1.8F, -0.947F, -1.573F, 0.296F, 0F, 0.148F));
        p_crust_left_fist.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(180, 33).mirror(false).addBox(-0.938F, -0.785F, -0.656F, 1.877F, 1.121F, 1.312F),
                PartPose.offsetAndRotation(0.084F, -1.6F, -0.288F, 0.139F, 0.278F, 0F));
        p_crust_left_fist.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(189, 33).mirror(false).addBox(-0.861F, -0.854F, -0.759F, 1.722F, 1.707F, 1.085F),
                PartPose.offsetAndRotation(-1.204F, 1.545F, -2.3F, 0.03F, 0F, 0.06F));
        p_crust_left_fist.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(198, 33).mirror(false).addBox(-1.043F, -0.678F, -0.354F, 2.085F, 1.357F, 1.18F),
                PartPose.offsetAndRotation(0.579F, 0.069F, 1.5F, -0.08F, 0F, -0.16F));
        p_crust_left_fist.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(209, 33).mirror(false).addBox(-0.528F, -0.7F, -0.586F, 0.755F, 1.401F, 1.173F),
                PartPose.offsetAndRotation(-1.8F, -0.051F, -1.595F, -0.029F, 0F, -0.014F));
        p_crust_left_fist.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(9, 27).mirror(false).addBox(-0.322F, -0.848F, -1.024F, 1.072F, 1.696F, 2.047F),
                PartPose.offsetAndRotation(1.8F, 1.126F, -0.024F, 0.028F, 0F, 0.014F));
        p_crust_left_fist.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(216, 33).mirror(false).addBox(-0.657F, -0.749F, -0.559F, 1.314F, 1.071F, 1.119F),
                PartPose.offsetAndRotation(1.217F, -1.6F, -1.608F, -0.144F, -0.288F, 0F));
        p_crust_left_fist.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(225, 33).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(234, 33).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-0.72F, -1.3F, -0.92F, 0.4F, 0.6F, 0.5F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(193, 12).mirror().addBox(-1.3F, -1.1F, -1.3F, 2.6F, 2.2F, 2.6F),
                PartPose.offsetAndRotation(-5F, -10.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_d54 = p_right_arm.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(20, 27).mirror().addBox(-0.9F, 0F, -0.9F, 1.8F, 2.916F, 1.8F)
                        .texOffs(29, 27).mirror().addBox(-0.7F, 2.116F, -0.75F, 1.4F, 2.916F, 1.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.14F, 0F, 0F));
        PartDefinition p_d55 = p_d54.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(38, 27).mirror().addBox(-0.85F, 0F, -0.8F, 1.7F, 2.916F, 1.6F)
                        .texOffs(47, 27).mirror().addBox(-0.6F, 2.116F, -0.6F, 1.2F, 2.916F, 1.2F)
                        .texOffs(242, 49).mirror().addBox(-0.714F, -0.9F, 0.16F, 1.428F, 1.8F, 0.72F)
                        .texOffs(243, 33).mirror().addBox(-1F, -0.9F, -1F, 2F, 1.7F, 2F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, -0.44F, 0F, 0F));
        PartDefinition p_d56 = p_d55.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(56, 27).mirror().addBox(-0.768F, 0F, -1.26F, 1.536F, 1.6F, 2.52F),
                PartPose.offsetAndRotation(0F, 4.832F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d57 = p_d56.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(249, 49).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, -0.945F, -0.18F, 0F, -0.165F));
        p_d57.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(0, 54).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(159, 62).mirror().addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d59 = p_d56.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(5, 54).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, -0.315F, -0.06F, 0F, -0.165F));
        p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(10, 54).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(164, 62).mirror().addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d61 = p_d56.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(15, 54).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.337F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, 0.315F, 0.06F, 0F, -0.165F));
        p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(20, 54).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.216F, 0.454F)
                        .texOffs(169, 62).mirror().addBox(-0.139F, 1.118F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.216F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_d63 = p_d56.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(25, 54).mirror().addBox(-0.265F, 0F, -0.265F, 0.529F, 1.151F, 0.529F),
                PartPose.offsetAndRotation(-0.144F, 1.5F, 0.945F, 0.18F, 0F, -0.165F));
        p_d63.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(30, 54).mirror().addBox(-0.227F, 0F, -0.227F, 0.454F, 1.046F, 0.454F)
                        .texOffs(174, 62).mirror().addBox(-0.139F, 0.963F, -0.139F, 0.277F, 0.9F, 0.277F),
                PartPose.offsetAndRotation(0F, 1.046F, 0F, 0F, 0F, -0.3F));
        p_d56.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(35, 54).mirror().addBox(-0.284F, 0F, -0.284F, 0.567F, 1.612F, 0.567F)
                        .texOffs(179, 62).mirror().addBox(-0.158F, 1.508F, -0.158F, 0.315F, 0.72F, 0.315F),
                PartPose.offsetAndRotation(0.24F, 0.56F, -1.06F, -0.55F, 0F, -0.15F));
        PartDefinition p_crust_right_arm = p_right_arm.addOrReplaceChild("crust_right_arm", CubeListBuilder.create()
                        .texOffs(92, 0).mirror().addBox(-1.7F, -3F, -1.7F, 3.4F, 4.2F, 3.4F),
                PartPose.offsetAndRotation(0F, 2F, 0F, 0F, 0F, 0F));
        p_crust_right_arm.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(40, 54).mirror(false).addBox(-0.716F, -0.802F, -0.544F, 1.431F, 1.605F, 0.777F),
                PartPose.offsetAndRotation(-1.217F, -2.188F, -1.7F, -0.088F, 0F, -0.176F));
        p_crust_right_arm.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(0, 39).mirror(false).addBox(-0.456F, -0.552F, -0.334F, 0.911F, 1.104F, 1.115F),
                PartPose.offsetAndRotation(0.346F, -0.594F, 1.7F, -0.063F, 0F, -0.126F));
        p_crust_right_arm.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(7, 39).mirror(false).addBox(-0.496F, -0.886F, -0.948F, 0.709F, 1.771F, 1.896F),
                PartPose.offsetAndRotation(-1.7F, -2.204F, 0.303F, 0.219F, 0F, 0.109F));
        p_crust_right_arm.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(47, 54).mirror(false).addBox(-0.219F, -0.512F, -0.496F, 0.731F, 1.023F, 0.991F),
                PartPose.offsetAndRotation(1.7F, -2.462F, 1.213F, 0.08F, 0F, 0.04F));
        p_crust_right_arm.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(52, 54).mirror(false).addBox(-0.701F, -0.549F, -0.76F, 1.402F, 0.784F, 1.52F),
                PartPose.offsetAndRotation(-0.651F, -3F, -1.226F, -0.077F, -0.155F, 0F));
        p_crust_right_arm.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(14, 39).mirror(false).addBox(-0.888F, -0.981F, -0.79F, 1.776F, 1.962F, 1.129F),
                PartPose.offsetAndRotation(0.503F, 0.257F, -1.7F, 0.076F, 0F, 0.153F));
        p_crust_right_arm.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(23, 39).mirror(false).addBox(-0.977F, -0.69F, -0.323F, 1.955F, 1.38F, 1.076F),
                PartPose.offsetAndRotation(0.105F, -1.796F, 1.7F, 0.029F, 0F, 0.058F));
        p_crust_right_arm.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(32, 39).mirror(false).addBox(-0.922F, -0.966F, -0.746F, 1.317F, 1.932F, 1.492F),
                PartPose.offsetAndRotation(-1.7F, -0.102F, 1.223F, 0.074F, 0F, 0.037F));
        p_crust_right_arm.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(41, 39).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(50, 39).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-0.68F, -2.7F, -0.68F, 0.4F, 0.6F, 0.5F));
        PartDefinition p_crust_right_fist = p_right_arm.addOrReplaceChild("crust_right_fist", CubeListBuilder.create()
                        .texOffs(181, 0).mirror().addBox(-1.8F, -1.6F, -2.3F, 3.6F, 3.8F, 3.8F),
                PartPose.offsetAndRotation(0F, 9.5F, 0F, 0F, 0F, 0F));
        p_crust_right_fist.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(59, 39).mirror(false).addBox(-1.027F, -0.71F, -0.733F, 2.055F, 1.42F, 1.047F),
                PartPose.offsetAndRotation(0.368F, -0.758F, -2.3F, 0.124F, 0F, 0.248F));
        p_crust_right_fist.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(61, 54).mirror(false).addBox(-0.8F, -0.972F, -0.212F, 1.599F, 1.943F, 0.706F),
                PartPose.offsetAndRotation(0.889F, 1.343F, 1.5F, -0.058F, 0F, -0.115F));
        p_crust_right_fist.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(67, 27).mirror(false).addBox(-0.614F, -1.048F, -0.538F, 0.878F, 2.095F, 1.076F),
                PartPose.offsetAndRotation(-1.8F, -0.01F, 0.358F, 0.136F, 0F, 0.068F));
        p_crust_right_fist.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(70, 39).mirror(false).addBox(-0.29F, -0.684F, -0.908F, 0.967F, 1.368F, 1.817F),
                PartPose.offsetAndRotation(1.8F, 0.435F, 0.319F, -0.272F, 0F, -0.136F));
        p_crust_right_fist.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(68, 54).mirror(false).addBox(-0.521F, -0.667F, -0.597F, 1.042F, 0.953F, 1.194F),
                PartPose.offsetAndRotation(-0.949F, -1.6F, -0.112F, 0.069F, 0.138F, 0F));
        p_crust_right_fist.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(77, 39).mirror(false).addBox(-1.02F, -0.846F, -0.865F, 2.04F, 1.692F, 1.235F),
                PartPose.offsetAndRotation(-0.542F, 1.13F, -2.3F, -0.101F, 0F, -0.202F));
        p_crust_right_fist.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(88, 39).mirror(false).addBox(-0.582F, -0.525F, -0.395F, 1.165F, 1.049F, 1.316F),
                PartPose.offsetAndRotation(0.561F, -0.265F, 1.5F, 0.069F, 0F, 0.139F));
        p_crust_right_fist.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(97, 39).mirror(false).addBox(-0.721F, -0.978F, -0.942F, 1.03F, 1.955F, 1.883F),
                PartPose.offsetAndRotation(-1.8F, 0.509F, 0.326F, -0.086F, 0F, -0.043F));
        p_crust_right_fist.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(106, 39).mirror(false).addBox(-0.236F, -0.562F, -0.828F, 0.785F, 1.123F, 1.657F),
                PartPose.offsetAndRotation(1.8F, -0.195F, 0.297F, -0.068F, 0F, -0.034F));
        p_crust_right_fist.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(113, 39).mirror(false).addBox(-0.822F, -0.863F, -0.887F, 1.643F, 1.232F, 1.775F),
                PartPose.offsetAndRotation(0.441F, -1.6F, 0.991F, -0.031F, -0.061F, 0F));
        p_crust_right_fist.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(122, 39).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(131, 39).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-0.72F, -1.3F, -0.92F, 0.4F, 0.6F, 0.5F));
        p_body.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(184, 62).mirror(false).addBox(0.3F, -0.35F, -0.35F, 3.14F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -9.6F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(195, 62).mirror().addBox(-3.44F, -0.35F, -0.35F, 3.14F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -9.6F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(206, 62).mirror(false).addBox(0.3F, -0.35F, -0.35F, 2.94F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -8.22F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(215, 62).mirror().addBox(-3.24F, -0.35F, -0.35F, 2.94F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -8.22F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(224, 62).mirror(false).addBox(0.3F, -0.35F, -0.35F, 2.74F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -6.84F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(233, 62).mirror().addBox(-3.04F, -0.35F, -0.35F, 2.74F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -6.84F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(242, 62).mirror(false).addBox(0.3F, -0.35F, -0.35F, 2.54F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -5.46F, -1.75F, 0F, -0.12F, 0.16F));
        p_body.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(0, 65).mirror().addBox(-2.84F, -0.35F, -0.35F, 2.54F, 0.75F, 0.7F),
                PartPose.offsetAndRotation(0F, -5.46F, -1.75F, 0F, 0.12F, -0.16F));
        p_body.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(9, 65).mirror(false).addBox(0.4F, -0.35F, -0.4F, 3.36F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, -11.28F, -1.9F, 0F, 0F, -0.12F));
        p_body.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(20, 65).mirror().addBox(-3.76F, -0.35F, -0.4F, 3.36F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, -11.28F, -1.9F, 0F, 0F, 0.12F));
        PartDefinition p_d96 = p_body.addOrReplaceChild("d96", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.56F, -1.9F, 0F, 0F, 0F));
        p_d96.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(140, 39).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.933F, 0.45F)
                        .texOffs(77, 54).mirror(false).addBox(-0.902F, 2.849F, -0.293F, 1.804F, 1.341F, 0.585F)
                        .texOffs(31, 65).mirror(false).addBox(-0.738F, 4.09F, -0.18F, 0.525F, 0.814F, 0.36F)
                        .texOffs(84, 54).mirror(false).addBox(0.082F, 4.09F, -0.18F, 0.525F, 1.439F, 0.36F),
                PartPose.offsetAndRotation(-2.46F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d96.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(74, 27).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.373F, 0.45F)
                        .texOffs(89, 54).mirror(false).addBox(-0.902F, 3.277F, -0.293F, 1.804F, 1.542F, 0.585F)
                        .texOffs(96, 54).mirror(false).addBox(-0.738F, 4.719F, -0.18F, 0.525F, 1.295F, 0.36F)
                        .texOffs(101, 54).mirror(false).addBox(0.082F, 4.719F, -0.18F, 0.525F, 1.082F, 0.36F),
                PartPose.offsetAndRotation(-0.82F, 0F, 0.175F, -0.06F, 0F, 0F));
        p_d96.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(81, 27).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.399F, 0.45F)
                        .texOffs(106, 54).mirror(false).addBox(-0.902F, 3.301F, -0.293F, 1.804F, 1.554F, 0.585F)
                        .texOffs(113, 54).mirror(false).addBox(-0.738F, 4.755F, -0.18F, 0.525F, 1.259F, 0.36F)
                        .texOffs(36, 65).mirror(false).addBox(0.082F, 4.755F, -0.18F, 0.525F, 0.672F, 0.36F),
                PartPose.offsetAndRotation(0.82F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d96.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(147, 39).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.741F, 0.45F)
                        .texOffs(118, 54).mirror(false).addBox(-0.902F, 2.663F, -0.293F, 1.804F, 1.253F, 0.585F)
                        .texOffs(41, 65).mirror(false).addBox(-0.738F, 3.816F, -0.18F, 0.525F, 0.712F, 0.36F)
                        .texOffs(46, 65).mirror(false).addBox(0.082F, 3.816F, -0.18F, 0.525F, 0.738F, 0.36F),
                PartPose.offsetAndRotation(2.46F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_d101 = p_body.addOrReplaceChild("d101", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.56F, 1.9F, 0F, 3.142F, 0F));
        p_d101.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(154, 39).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.381F, 0.45F)
                        .texOffs(125, 54).mirror(false).addBox(-0.902F, 2.313F, -0.293F, 1.804F, 1.088F, 0.585F)
                        .texOffs(132, 54).mirror(false).addBox(-0.738F, 3.301F, -0.18F, 0.525F, 1.161F, 0.36F)
                        .texOffs(137, 54).mirror(false).addBox(0.082F, 3.301F, -0.18F, 0.525F, 1.53F, 0.36F),
                PartPose.offsetAndRotation(-2.46F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d101.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(88, 27).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.384F, 0.45F)
                        .texOffs(142, 54).mirror(false).addBox(-0.902F, 3.287F, -0.293F, 1.804F, 1.547F, 0.585F)
                        .texOffs(149, 54).mirror(false).addBox(-0.738F, 4.734F, -0.18F, 0.525F, 1.497F, 0.36F)
                        .texOffs(154, 54).mirror(false).addBox(0.082F, 4.734F, -0.18F, 0.525F, 1.094F, 0.36F),
                PartPose.offsetAndRotation(-0.82F, 0F, 0.175F, -0.06F, 0F, 0F));
        p_d101.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(161, 39).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 2.436F, 0.45F)
                        .texOffs(159, 54).mirror(false).addBox(-0.902F, 2.366F, -0.293F, 1.804F, 1.114F, 0.585F)
                        .texOffs(51, 65).mirror(false).addBox(-0.738F, 3.38F, -0.18F, 0.525F, 0.838F, 0.36F)
                        .texOffs(166, 54).mirror(false).addBox(0.082F, 3.38F, -0.18F, 0.525F, 1.056F, 0.36F),
                PartPose.offsetAndRotation(0.82F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d101.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(95, 27).mirror(false).addBox(-0.902F, 0F, -0.225F, 1.804F, 3.033F, 0.45F)
                        .texOffs(171, 54).mirror(false).addBox(-0.902F, 2.946F, -0.293F, 1.804F, 1.386F, 0.585F)
                        .texOffs(178, 54).mirror(false).addBox(-0.738F, 4.233F, -0.18F, 0.525F, 1.037F, 0.36F)
                        .texOffs(183, 54).mirror(false).addBox(0.082F, 4.233F, -0.18F, 0.525F, 1.533F, 0.36F),
                PartPose.offsetAndRotation(2.46F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_d106 = p_body.addOrReplaceChild("d106", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.28F, -1.56F, 0F, 0F, 1.571F, 0F));
        p_d106.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(188, 54).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.823F, 0.45F)
                        .texOffs(56, 65).mirror(false).addBox(-1.045F, 1.771F, -0.293F, 2.09F, 0.833F, 0.585F)
                        .texOffs(65, 65).mirror(false).addBox(-0.855F, 2.504F, -0.18F, 0.608F, 0.8F, 0.36F)
                        .texOffs(70, 65).mirror(false).addBox(0.095F, 2.504F, -0.18F, 0.608F, 0.655F, 0.36F),
                PartPose.offsetAndRotation(-0.95F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d106.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(197, 54).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 1.752F, 0.45F)
                        .texOffs(75, 65).mirror(false).addBox(-1.045F, 1.702F, -0.293F, 2.09F, 0.801F, 0.585F)
                        .texOffs(84, 65).mirror(false).addBox(-0.855F, 2.403F, -0.18F, 0.608F, 0.855F, 0.36F)
                        .texOffs(89, 65).mirror(false).addBox(0.095F, 2.403F, -0.18F, 0.608F, 0.776F, 0.36F),
                PartPose.offsetAndRotation(0.95F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_d109 = p_body.addOrReplaceChild("d109", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.28F, -1.56F, 0F, 0F, -1.571F, 0F));
        p_d109.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(102, 27).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 3.103F, 0.45F)
                        .texOffs(206, 54).mirror(false).addBox(-1.045F, 3.015F, -0.293F, 2.09F, 1.419F, 0.585F)
                        .texOffs(215, 54).mirror(false).addBox(-0.855F, 4.333F, -0.18F, 0.608F, 1.828F, 0.36F)
                        .texOffs(94, 65).mirror(false).addBox(0.095F, 4.333F, -0.18F, 0.608F, 0.783F, 0.36F),
                PartPose.offsetAndRotation(-0.95F, 0F, -0.175F, -0.06F, 0F, 0F));
        p_d109.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(168, 39).mirror(false).addBox(-1.045F, 0F, -0.225F, 2.09F, 2.267F, 0.45F)
                        .texOffs(220, 54).mirror(false).addBox(-1.045F, 2.202F, -0.293F, 2.09F, 1.036F, 0.585F)
                        .texOffs(99, 65).mirror(false).addBox(-0.855F, 3.138F, -0.18F, 0.608F, 0.731F, 0.36F)
                        .texOffs(104, 65).mirror(false).addBox(0.095F, 3.138F, -0.18F, 0.608F, 0.934F, 0.36F),
                PartPose.offsetAndRotation(0.95F, 0F, 0.175F, -0.06F, 0F, 0F));
        PartDefinition p_crust_chest = p_body.addOrReplaceChild("crust_chest", CubeListBuilder.create()
                        .texOffs(198, 0).mirror(false).addBox(-4.5F, -0.6F, -2.7F, 9F, 3.4F, 3.4F)
                        .texOffs(111, 27).mirror(false).addBox(-3.9F, 2.6F, -2.8F, 7.8F, 2.4F, 2F)
                        .texOffs(132, 27).mirror(false).addBox(-2.2F, 4.8F, -2.5F, 4.4F, 2.6F, 1.4F),
                PartPose.offsetAndRotation(0F, -11.5F, 0F, 0F, 0F, 0F));
        p_crust_chest.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(177, 39).mirror(false).addBox(-0.748F, -1.021F, -0.575F, 1.496F, 2.041F, 0.822F),
                PartPose.offsetAndRotation(0.938F, 0.301F, -2.7F, 0.053F, 0F, 0.105F));
        p_crust_chest.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(229, 54).mirror(false).addBox(-0.945F, -0.63F, -0.285F, 1.891F, 1.26F, 0.951F),
                PartPose.offsetAndRotation(2.71F, 0.093F, 0.7F, -0.151F, 0F, -0.302F));
        p_crust_chest.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(184, 39).mirror(false).addBox(-0.855F, -0.853F, -0.867F, 1.221F, 1.705F, 1.734F),
                PartPose.offsetAndRotation(-4.5F, 0.592F, -0.244F, -0.286F, 0F, -0.143F));
        p_crust_chest.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(193, 39).mirror(false).addBox(-0.333F, -0.661F, -0.613F, 1.109F, 1.323F, 1.226F),
                PartPose.offsetAndRotation(4.5F, 0.848F, 0.23F, 0.015F, 0F, 0.007F));
        p_crust_chest.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(202, 39).mirror(false).addBox(-0.482F, -0.811F, -0.985F, 0.964F, 1.159F, 1.97F),
                PartPose.offsetAndRotation(-2.368F, -0.6F, -1.918F, -0.087F, -0.175F, 0F));
        p_crust_chest.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(209, 39).mirror(false).addBox(-0.651F, -0.987F, -0.824F, 1.301F, 1.974F, 1.178F),
                PartPose.offsetAndRotation(0.589F, 1.078F, -2.7F, -0.109F, 0F, -0.219F));
        p_crust_chest.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(218, 39).mirror(false).addBox(-0.786F, -0.561F, -0.319F, 1.571F, 1.122F, 1.062F),
                PartPose.offsetAndRotation(-2.814F, 1.403F, 0.7F, 0.027F, 0F, 0.055F));
        p_crust_chest.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(227, 39).mirror(false).addBox(-0.672F, -0.997F, -0.523F, 0.959F, 1.993F, 1.046F),
                PartPose.offsetAndRotation(-4.5F, 2.115F, -0.642F, -0.018F, 0F, -0.009F));
        p_crust_chest.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(234, 39).mirror(false).addBox(-0.379F, -0.745F, -0.854F, 1.262F, 1.489F, 1.708F),
                PartPose.offsetAndRotation(4.5F, 2.345F, -1.654F, 0.313F, 0F, 0.156F));
        p_crust_chest.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(243, 39).mirror(false).addBox(-0.974F, -0.83F, -0.845F, 1.948F, 1.186F, 1.689F),
                PartPose.offsetAndRotation(-2.682F, -0.6F, -0.363F, 0.071F, 0.143F, 0F));
        p_crust_chest.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(236, 54).mirror(false).addBox(-0.573F, -0.463F, -0.702F, 1.147F, 0.925F, 1.003F),
                PartPose.offsetAndRotation(-1.898F, 1.867F, -2.7F, -0.083F, 0F, -0.166F));
        p_crust_chest.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(0, 44).mirror(false).addBox(-0.921F, -0.561F, -0.388F, 1.842F, 1.123F, 1.293F),
                PartPose.offsetAndRotation(-2.238F, 0.658F, 0.7F, 0.055F, 0F, 0.11F));
        p_crust_chest.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(245, 54).mirror(false).addBox(-0.488F, -0.487F, -0.952F, 0.697F, 0.975F, 1.905F),
                PartPose.offsetAndRotation(-4.5F, 1.568F, -1.742F, 0.004F, 0F, 0.002F));
        p_crust_chest.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(147, 27).mirror(false).addBox(-0.247F, -0.652F, -1.097F, 0.824F, 1.304F, 2.195F),
                PartPose.offsetAndRotation(4.5F, 2.315F, -0.331F, 0.193F, 0F, 0.096F));
        p_crust_chest.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(0, 58).mirror(false).addBox(-0.477F, -0.606F, -0.553F, 0.954F, 0.866F, 1.105F),
                PartPose.offsetAndRotation(-1.346F, -0.6F, -1.289F, 0.094F, 0.187F, 0F));
        p_crust_chest.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(9, 44).mirror(false).addBox(-0.885F, -0.727F, -0.795F, 1.771F, 1.454F, 1.136F),
                PartPose.offsetAndRotation(2.788F, 1.154F, -2.7F, 0.01F, 0F, 0.021F));
        p_crust_chest.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(18, 44).mirror(false).addBox(-0.832F, -0.616F, -0.383F, 1.663F, 1.232F, 1.276F),
                PartPose.offsetAndRotation(2.914F, 1.34F, 0.7F, -0.153F, 0F, -0.306F));
        p_crust_chest.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(7, 58).mirror(false).addBox(-0.811F, -0.688F, -0.477F, 1.158F, 1.375F, 0.953F),
                PartPose.offsetAndRotation(-4.5F, 2.262F, -0.961F, -0.297F, 0F, -0.148F));
        p_crust_chest.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(156, 27).mirror(false).addBox(-0.389F, -0.648F, -1.097F, 1.297F, 1.297F, 2.193F),
                PartPose.offsetAndRotation(4.5F, 1.288F, -1.811F, -0.214F, 0F, -0.107F));
        p_crust_chest.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(14, 58).mirror(false).addBox(-0.462F, -0.617F, -0.926F, 0.924F, 0.882F, 1.852F),
                PartPose.offsetAndRotation(-0.113F, -0.6F, -0.493F, 0.033F, 0.065F, 0F));
        p_crust_chest.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(27, 44).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(36, 44).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-1.8F, -0.3F, -1.08F, 0.4F, 0.6F, 0.5F));
        PartDefinition p_crust_back = p_body.addOrReplaceChild("crust_back", CubeListBuilder.create()
                        .texOffs(225, 0).mirror(false).addBox(-4.2F, -0.6F, -1.2F, 8.4F, 5F, 2.4F)
                        .texOffs(206, 12).mirror(false).addBox(-3.2F, 4.2F, -0.8F, 6.4F, 3.8F, 1.8F)
                        .texOffs(225, 12).mirror(false).addBox(-2F, -1.8F, -0.2F, 4.6F, 3F, 2.2F),
                PartPose.offsetAndRotation(0F, -12F, 2.2F, 0F, 0F, 0F));
        p_crust_back.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(45, 44).mirror(false).addBox(-0.698F, -0.6F, -0.879F, 1.395F, 1.2F, 1.255F),
                PartPose.offsetAndRotation(2.531F, 1.034F, -1.2F, -0.037F, 0F, -0.073F));
        p_crust_back.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(54, 44).mirror(false).addBox(-0.63F, -1.004F, -0.2F, 1.26F, 2.008F, 0.666F),
                PartPose.offsetAndRotation(3.178F, -0.027F, 1.2F, -0.08F, 0F, -0.161F));
        p_crust_back.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(242, 12).mirror(false).addBox(-0.609F, -1.091F, -1.067F, 0.87F, 2.183F, 2.133F),
                PartPose.offsetAndRotation(-4.2F, 2.235F, 0.349F, -0.155F, 0F, -0.078F));
        p_crust_back.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(61, 44).mirror(false).addBox(-0.37F, -0.832F, -0.528F, 1.232F, 1.664F, 1.056F),
                PartPose.offsetAndRotation(4.2F, 2.805F, -0.518F, 0.218F, 0F, 0.109F));
        p_crust_back.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(21, 58).mirror(false).addBox(-0.926F, -0.471F, -0.531F, 1.852F, 0.672F, 1.063F),
                PartPose.offsetAndRotation(-2.275F, -0.6F, 0.77F, -0.128F, -0.257F, 0F));
        p_crust_back.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(70, 44).mirror(false).addBox(-0.566F, -0.623F, -0.748F, 1.131F, 1.247F, 1.069F),
                PartPose.offsetAndRotation(-2.03F, 3.451F, -1.2F, 0.035F, 0F, 0.069F));
        p_crust_back.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(30, 58).mirror(false).addBox(-1F, -0.646F, -0.219F, 2F, 1.292F, 0.73F),
                PartPose.offsetAndRotation(-3.055F, 2.526F, 1.2F, -0.13F, 0F, -0.26F));
        p_crust_back.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(167, 27).mirror(false).addBox(-0.524F, -0.6F, -1.009F, 0.749F, 1.2F, 2.017F),
                PartPose.offsetAndRotation(-4.2F, 1.603F, 0.416F, -0.027F, 0F, -0.013F));
        p_crust_back.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(79, 44).mirror(false).addBox(-0.328F, -0.801F, -0.934F, 1.092F, 1.602F, 1.868F),
                PartPose.offsetAndRotation(4.2F, 0.163F, -0.659F, -0.114F, 0F, -0.057F));
        p_crust_back.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(176, 27).mirror(false).addBox(-0.476F, -0.918F, -1.011F, 0.951F, 1.311F, 2.021F),
                PartPose.offsetAndRotation(2.521F, -0.6F, -0.167F, 0.066F, 0.131F, 0F));
        p_crust_back.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(39, 58).mirror(false).addBox(-0.911F, -0.505F, -0.655F, 1.823F, 1.011F, 0.936F),
                PartPose.offsetAndRotation(2.947F, 0.867F, -1.2F, 0.111F, 0F, 0.223F));
        p_crust_back.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(88, 44).mirror(false).addBox(-0.734F, -0.927F, -0.341F, 1.469F, 1.853F, 1.137F),
                PartPose.offsetAndRotation(-2.662F, 2.574F, 1.2F, 0.092F, 0F, 0.185F));
        p_crust_back.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(185, 27).mirror(false).addBox(-0.59F, -1.054F, -0.802F, 0.843F, 2.108F, 1.605F),
                PartPose.offsetAndRotation(-4.2F, 3.598F, -0.318F, 0.254F, 0F, 0.127F));
        p_crust_back.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(192, 27).mirror(false).addBox(-0.343F, -1.025F, -0.697F, 1.143F, 2.051F, 1.394F),
                PartPose.offsetAndRotation(4.2F, 0.024F, -0.612F, -0.183F, 0F, -0.091F));
        p_crust_back.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(97, 44).mirror(false).addBox(-0.567F, -0.918F, -0.883F, 1.135F, 1.312F, 1.767F),
                PartPose.offsetAndRotation(0.783F, -0.6F, -0.014F, 0.015F, 0.03F, 0F));
        p_crust_back.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(46, 58).mirror(false).addBox(-0.529F, -0.7F, -0.517F, 1.059F, 1.399F, 0.738F),
                PartPose.offsetAndRotation(0.63F, 2.752F, -1.2F, 0.159F, 0F, 0.318F));
        p_crust_back.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(106, 44).mirror(false).addBox(-0.809F, -0.774F, -0.375F, 1.618F, 1.547F, 1.25F),
                PartPose.offsetAndRotation(-3.001F, 2.258F, 1.2F, 0.103F, 0F, 0.206F));
        p_crust_back.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(201, 27).mirror(false).addBox(-0.701F, -0.865F, -1.062F, 1.002F, 1.73F, 2.124F),
                PartPose.offsetAndRotation(-4.2F, 3.791F, -0.162F, 0.269F, 0F, 0.134F));
        p_crust_back.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(115, 44).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(124, 44).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-1.68F, -0.3F, -0.48F, 0.4F, 0.6F, 0.5F));
        p_crust_back.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(212, 27).mirror(false).addBox(-0.7F, -1.984F, -0.7F, 1.4F, 2.112F, 1.4F)
                        .texOffs(53, 58).mirror(false).addBox(-0.504F, -2.752F, -0.504F, 1.008F, 0.96F, 1.008F)
                        .texOffs(109, 65).mirror(false).addBox(-0.252F, -3.2F, -0.252F, 0.504F, 0.64F, 0.504F),
                PartPose.offsetAndRotation(-3.4F, -0.4F, 0.6F, -0.6F, 0F, -0.6F));
        p_crust_back.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(0, 20).mirror(false).addBox(-0.7F, -2.852F, -0.7F, 1.4F, 3.036F, 1.4F)
                        .texOffs(133, 44).mirror(false).addBox(-0.504F, -3.956F, -0.504F, 1.008F, 1.38F, 1.008F)
                        .texOffs(114, 65).mirror(false).addBox(-0.252F, -4.6F, -0.252F, 0.504F, 0.92F, 0.504F),
                PartPose.offsetAndRotation(-1.2F, -0.4F, 0.6F, -0.8F, 0F, -0.2F));
        p_crust_back.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(221, 27).mirror(false).addBox(-0.7F, -2.356F, -0.7F, 1.4F, 2.508F, 1.4F)
                        .texOffs(142, 44).mirror(false).addBox(-0.504F, -3.268F, -0.504F, 1.008F, 1.14F, 1.008F)
                        .texOffs(119, 65).mirror(false).addBox(-0.252F, -3.8F, -0.252F, 0.504F, 0.76F, 0.504F),
                PartPose.offsetAndRotation(1.4F, -0.4F, 0.6F, -0.8F, 0F, 0.25F));
        p_crust_back.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(151, 44).mirror(false).addBox(-0.7F, -1.86F, -0.7F, 1.4F, 1.98F, 1.4F)
                        .texOffs(62, 58).mirror(false).addBox(-0.504F, -2.58F, -0.504F, 1.008F, 0.9F, 1.008F)
                        .texOffs(124, 65).mirror(false).addBox(-0.252F, -3F, -0.252F, 0.504F, 0.6F, 0.504F),
                PartPose.offsetAndRotation(3.4F, -0.4F, 0.6F, -0.5F, 0F, 0.65F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.2F, 12F, 0F, 0F, 0F, 0F));
        PartDefinition p_d156 = p_left_leg.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(91, 12).mirror(false).addBox(-1.35F, 0F, -1.45F, 2.7F, 3.24F, 2.9F)
                        .texOffs(104, 12).mirror(false).addBox(-0.95F, 2.44F, -1.05F, 1.9F, 3.24F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.16F, 0F, 0F));
        PartDefinition p_d157 = p_d156.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(115, 12).mirror(false).addBox(-1F, 0F, -1.1F, 2F, 3.24F, 2.2F)
                        .texOffs(9, 20).mirror(false).addBox(-0.75F, 2.44F, -0.75F, 1.5F, 3.24F, 1.5F)
                        .texOffs(71, 58).mirror(false).addBox(-0.84F, -0.9F, -1.21F, 1.68F, 1.8F, 0.99F)
                        .texOffs(230, 27).mirror(false).addBox(-1.2F, -1F, -1.5F, 2.4F, 1.9F, 2.2F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, 0.34F, 0F, 0F));
        p_d157.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(243, 27).mirror(false).addBox(-1.176F, 0F, -1.53F, 2.352F, 1.2F, 2.55F)
                        .texOffs(78, 58).mirror(false).addBox(-1.34F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(129, 65).mirror(false).addBox(-1.204F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F)
                        .texOffs(85, 58).mirror(false).addBox(-0.64F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(134, 65).mirror(false).addBox(-0.504F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(92, 58).mirror(false).addBox(0.06F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(139, 65).mirror(false).addBox(0.196F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(99, 58).mirror(false).addBox(0.76F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(144, 65).mirror(false).addBox(0.896F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, -0.18F, 0F, 0F));
        PartDefinition p_crust_left_leg = p_left_leg.addOrReplaceChild("crust_left_leg", CubeListBuilder.create()
                        .texOffs(109, 0).mirror(false).addBox(-2F, -0.6F, -2.4F, 4F, 4.4F, 4F),
                PartPose.offsetAndRotation(0F, 3F, 0F, 0F, 0F, 0F));
        p_crust_left_leg.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(160, 44).mirror(false).addBox(-0.679F, -0.73F, -0.726F, 1.357F, 1.459F, 1.037F),
                PartPose.offsetAndRotation(-0.345F, 2.007F, -2.4F, -0.078F, 0F, -0.155F));
        p_crust_left_leg.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(106, 58).mirror(false).addBox(-0.967F, -0.878F, -0.198F, 1.934F, 1.756F, 0.66F),
                PartPose.offsetAndRotation(0.888F, 2.388F, 1.6F, 0.142F, 0F, 0.283F));
        p_crust_left_leg.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(113, 58).mirror(false).addBox(-0.724F, -0.98F, -0.456F, 1.035F, 1.96F, 0.912F),
                PartPose.offsetAndRotation(-2F, 1.104F, -0.329F, -0.173F, 0F, -0.086F));
        p_crust_left_leg.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(169, 44).mirror(false).addBox(-0.34F, -0.472F, -1.073F, 1.133F, 0.943F, 2.145F),
                PartPose.offsetAndRotation(2F, 1.864F, -0.881F, -0.094F, 0F, -0.047F));
        p_crust_left_leg.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(180, 44).mirror(false).addBox(-0.577F, -0.885F, -0.963F, 1.155F, 1.264F, 1.925F),
                PartPose.offsetAndRotation(-0.505F, -0.6F, -0.839F, -0.149F, -0.297F, 0F));
        p_crust_left_leg.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(120, 58).mirror(false).addBox(-0.699F, -0.801F, -0.507F, 1.399F, 1.602F, 0.724F),
                PartPose.offsetAndRotation(-0.83F, 2.301F, -2.4F, 0.119F, 0F, 0.238F));
        p_crust_left_leg.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(189, 44).mirror(false).addBox(-0.668F, -0.756F, -0.351F, 1.335F, 1.512F, 1.17F),
                PartPose.offsetAndRotation(0.532F, 0.848F, 1.6F, 0.033F, 0F, 0.067F));
        p_crust_left_leg.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(198, 44).mirror(false).addBox(-0.888F, -0.605F, -0.952F, 1.269F, 1.211F, 1.905F),
                PartPose.offsetAndRotation(-2F, 1.543F, -0.201F, -0.092F, 0F, -0.046F));
        p_crust_left_leg.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(207, 44).mirror(false).addBox(-0.301F, -0.707F, -0.816F, 1.003F, 1.414F, 1.632F),
                PartPose.offsetAndRotation(2F, 2.802F, -1.574F, -0.179F, 0F, -0.089F));
        p_crust_left_leg.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(216, 44).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(225, 44).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-0.8F, -0.3F, -0.96F, 0.4F, 0.6F, 0.5F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.2F, 12F, 0F, 0F, 0F, 0F));
        PartDefinition p_d169 = p_right_leg.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(126, 12).mirror().addBox(-1.35F, 0F, -1.45F, 2.7F, 3.24F, 2.9F)
                        .texOffs(139, 12).mirror().addBox(-0.95F, 2.44F, -1.05F, 1.9F, 3.24F, 2.1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.16F, 0F, 0F));
        PartDefinition p_d170 = p_d169.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(150, 12).mirror().addBox(-1F, 0F, -1.1F, 2F, 3.24F, 2.2F)
                        .texOffs(18, 20).mirror().addBox(-0.75F, 2.44F, -0.75F, 1.5F, 3.24F, 1.5F)
                        .texOffs(127, 58).mirror().addBox(-0.84F, -0.9F, -1.21F, 1.68F, 1.8F, 0.99F)
                        .texOffs(0, 33).mirror().addBox(-1.2F, -1F, -1.5F, 2.4F, 1.9F, 2.2F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, 0.34F, 0F, 0F));
        p_d170.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(13, 33).mirror().addBox(-1.176F, 0F, -1.53F, 2.352F, 1.2F, 2.55F)
                        .texOffs(134, 58).mirror().addBox(-1.34F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(149, 65).mirror().addBox(-1.204F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F)
                        .texOffs(141, 58).mirror().addBox(-0.64F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(154, 65).mirror().addBox(-0.504F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(148, 58).mirror().addBox(0.06F, 0.336F, -2.405F, 0.58F, 0.864F, 1.7F)
                        .texOffs(159, 65).mirror().addBox(0.196F, 0.696F, -2.805F, 0.308F, 0.504F, 0.5F)
                        .texOffs(155, 58).mirror().addBox(0.76F, 0.336F, -2.253F, 0.58F, 0.864F, 1.7F)
                        .texOffs(164, 65).mirror().addBox(0.896F, 0.696F, -2.653F, 0.308F, 0.504F, 0.5F),
                PartPose.offsetAndRotation(0F, 5.479F, 0F, -0.18F, 0F, 0F));
        PartDefinition p_crust_right_leg = p_right_leg.addOrReplaceChild("crust_right_leg", CubeListBuilder.create()
                        .texOffs(126, 0).mirror().addBox(-2F, -0.6F, -2.4F, 4F, 4.4F, 4F),
                PartPose.offsetAndRotation(0F, 3F, 0F, 0F, 0F, 0F));
        p_crust_right_leg.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(234, 44).mirror(false).addBox(-0.806F, -0.536F, -0.709F, 1.613F, 1.071F, 1.013F),
                PartPose.offsetAndRotation(0.016F, 2.353F, -2.4F, 0.094F, 0F, 0.188F));
        p_crust_right_leg.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(162, 58).mirror(false).addBox(-0.733F, -0.551F, -0.219F, 1.467F, 1.101F, 0.731F),
                PartPose.offsetAndRotation(-0.857F, 1.641F, 1.6F, 0.048F, 0F, 0.096F));
        p_crust_right_leg.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(26, 33).mirror(false).addBox(-0.475F, -0.551F, -1.003F, 0.678F, 1.101F, 2.005F),
                PartPose.offsetAndRotation(-2F, 2.206F, -1.517F, -0.049F, 0F, -0.024F));
        p_crust_right_leg.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(243, 44).mirror(false).addBox(-0.256F, -0.487F, -1.068F, 0.853F, 0.974F, 2.136F),
                PartPose.offsetAndRotation(2F, 2.803F, -0.893F, -0.103F, 0F, -0.051F));
        p_crust_right_leg.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(0, 49).mirror(false).addBox(-0.627F, -0.877F, -0.871F, 1.253F, 1.253F, 1.742F),
                PartPose.offsetAndRotation(-0.449F, -0.6F, -0.6F, 0.042F, 0.084F, 0F));
        p_crust_right_leg.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(169, 58).mirror(false).addBox(-0.58F, -0.967F, -0.59F, 1.16F, 1.933F, 0.843F),
                PartPose.offsetAndRotation(-0.641F, 0.866F, -2.4F, -0.043F, 0F, -0.086F));
        p_crust_right_leg.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(176, 58).mirror(false).addBox(-0.773F, -0.526F, -0.243F, 1.546F, 1.051F, 0.809F),
                PartPose.offsetAndRotation(-0.086F, 2.174F, 1.6F, 0.155F, 0F, 0.311F));
        p_crust_right_leg.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(9, 49).mirror(false).addBox(-0.823F, -0.522F, -0.958F, 1.176F, 1.044F, 1.917F),
                PartPose.offsetAndRotation(-2F, -0.157F, 0.775F, -0.05F, 0F, -0.025F));
        p_crust_right_leg.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(18, 49).mirror(false).addBox(-0.291F, -0.894F, -0.828F, 0.97F, 1.789F, 1.657F),
                PartPose.offsetAndRotation(2F, 1.138F, -1.449F, 0.067F, 0F, 0.033F));
        p_crust_right_leg.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(25, 49).mirror(false).addBox(-0.8F, -1.4F, -0.8F, 1.6F, 1.6F, 1.6F)
                        .texOffs(34, 49).mirror(false).addBox(0.2F, -2.1F, 0.1F, 1.1F, 1.1F, 1.1F),
                PartPose.offsetAndRotation(-0.8F, -0.3F, -0.96F, 0.4F, 0.6F, 0.5F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "salt_swipe" -> Style.OVERHEAD;
            case "brine_grab" -> Style.GRAB;
            default -> null;
        };
    }

    @Override
    protected boolean running(SaltWalkerEntity e) {
        return false;
    }

    @Override
    protected void poseState(SaltWalkerEntity e, float age, float walk) {
        float left = e.crustFraction();
        // plates drop in list order: the first goes once a tenth of the crust is gone, the last only when it is bare
        for (int i = 0; i < crust.length; i++) crust[i].visible = left > (i + 1F) / (crust.length + 1F);
        boolean bare = e.beastState() == SaltWalkerEntity.STATE_BARE;
        if (bare) {
            leftArm.xRot -= 0.3F; rightArm.xRot -= 0.3F;
            body.xRot -= 0.1F;
            head.yRot += Mth.sin(age * 0.3F) * 0.1F;                         // twitchy, quick
        } else {
            leftArm.xRot -= 0.55F; rightArm.xRot -= 0.5F;                   // heavy arms hang ahead
            body.y += 0.6F;
            body.zRot += Mth.sin(age * 0.6662F * 0.5F) * 0.06F * walk;       // trudging roll
        }
    }
}
