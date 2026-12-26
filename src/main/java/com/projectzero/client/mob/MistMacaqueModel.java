package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.MistMacaqueEntity;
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
 * Mist Macaque (DESIGN-DOCUMENT §22c): a small grey monkey on all fours, built in {@code tools/mobs/macaque.py}
 * (edit there and re-run; it rewrites the GENERATED block and the texture). Poses in {@link MistMacaquePoses}.
 * Its long tail lags behind turns and bounces on landings ({@link SecondaryMotion}).
 */
public class MistMacaqueModel extends HierarchicalModel<MistMacaqueEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("mist_macaque"), "main");

    final ModelPart root;
    final ModelPart hips, torso, neck, head, jaw, ruff;
    final ModelPart leftThigh, rightThigh, leftShin, rightShin;
    final ModelPart leftArm, rightArm, leftForearm, rightForearm;
    final ModelPart[] tail = new ModelPart[5];

    public MistMacaqueModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        neck = torso.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        ruff = head.getChild("ruff");
        leftThigh = hips.getChild("left_thigh");
        rightThigh = hips.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
        leftArm = torso.getChild("left_arm");
        rightArm = torso.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        ModelPart seg = hips;
        for (int i = 0; i < tail.length; i++) {
            seg = seg.getChild("tail" + (i + 1));
            tail[i] = seg;
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/macaque.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(83, 0).mirror(false).addBox(-2.2F, -2.2F, -2.2F, 4.4F, 4F, 3.8F)
                        .texOffs(33, 32).mirror(false).addBox(-1.8F, -2.6F, -1.4F, 3.6F, 0.9F, 3F)
                        .texOffs(36, 48).mirror(false).addBox(0.2F, -0.4F, 1.3F, 1.4F, 1.5F, 0.6F)
                        .texOffs(43, 48).mirror().addBox(-1.6F, -0.4F, 1.3F, 1.4F, 1.5F, 0.6F),
                PartPose.offsetAndRotation(0F, 14F, 3.5F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(50, 48).mirror(false).addBox(-0.6F, 0F, -0.3F, 1.2F, 1.28F, 0.6F)
                        .texOffs(35, 77).mirror(false).addBox(-0.348F, 1.08F, -0.192F, 0.696F, 0.92F, 0.384F),
                PartPose.offsetAndRotation(1F, -1.4F, 1.4F, 0.7F, 0F, -0.3F));
        p_hips.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(57, 48).mirror(false).addBox(-0.6F, 0F, -0.3F, 1.2F, 1.28F, 0.6F)
                        .texOffs(40, 77).mirror(false).addBox(-0.348F, 1.08F, -0.192F, 0.696F, 0.92F, 0.384F),
                PartPose.offsetAndRotation(1.9F, -0.9F, 1.4F, 0.7F, 0F, -0.3F));
        p_hips.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(64, 48).mirror(false).addBox(-0.6F, 0F, -0.3F, 1.2F, 1.28F, 0.6F)
                        .texOffs(45, 77).mirror(false).addBox(-0.348F, 1.08F, -0.192F, 0.696F, 0.92F, 0.384F),
                PartPose.offsetAndRotation(-1F, -1.4F, 1.4F, 0.7F, 0F, 0.3F));
        p_hips.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(71, 48).mirror(false).addBox(-0.6F, 0F, -0.3F, 1.2F, 1.28F, 0.6F)
                        .texOffs(50, 77).mirror(false).addBox(-0.348F, 1.08F, -0.192F, 0.696F, 0.92F, 0.384F),
                PartPose.offsetAndRotation(-1.9F, -0.9F, 1.4F, 0.7F, 0F, 0.3F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(102, 0).mirror(false).addBox(-1.25F, 0F, -1.5F, 2.5F, 3.202F, 3F)
                        .texOffs(77, 11).mirror(false).addBox(-0.9F, 2.402F, -1F, 1.8F, 3.202F, 2F),
                PartPose.offsetAndRotation(1.8F, 0.6F, 0F, -0.68F, 0F, 0F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(86, 11).mirror(false).addBox(-0.85F, 0F, -0.9F, 1.7F, 3.202F, 1.8F)
                        .texOffs(95, 11).mirror(false).addBox(-0.6F, 2.402F, -0.6F, 1.2F, 3.202F, 1.2F),
                PartPose.offsetAndRotation(0F, 5.404F, 0F, 1.3F, 0F, 0F));
        PartDefinition p_d4 = p_left_shin.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(48, 32).mirror(false).addBox(-0.8F, -0.1F, -1.5F, 1.6F, 0.9F, 2.4F),
                PartPose.offsetAndRotation(0F, 5.404F, 0F, -0.62F, 0F, 0F));
        p_d4.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(78, 48).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(55, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(-0.75F, 0.2F, -1.4F, 0F, 0.16F, 0F));
        p_d4.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(85, 48).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(60, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(-0.25F, 0.2F, -1.4F, 0F, 0.05F, 0F));
        p_d4.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(92, 48).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(65, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(0.25F, 0.2F, -1.4F, 0F, -0.06F, 0F));
        p_d4.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(99, 48).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(70, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(0.75F, 0.2F, -1.4F, 0F, -0.17F, 0F));
        p_d4.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(106, 48).mirror(false).addBox(-0.24F, -0.1F, -1.3F, 0.48F, 0.55F, 1.4F),
                PartPose.offsetAndRotation(-0.7F, 0.3F, -0.4F, 0F, 0.75F, 0F));
        p_left_shin.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(113, 48).mirror(false).addBox(-0.6F, 0F, -0.25F, 1.2F, 1.408F, 0.5F)
                        .texOffs(120, 48).mirror(false).addBox(-0.348F, 1.188F, -0.16F, 0.696F, 1.012F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.2F, 0.6F, 0.5F, 0F, 0F));
        p_left_thigh.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(0, 53).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.664F, 0.7F)
                        .texOffs(7, 53).mirror(false).addBox(-0.464F, 1.404F, -0.224F, 0.928F, 1.196F, 0.448F),
                PartPose.offsetAndRotation(0F, 1.4F, 1.1F, 0.8F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(115, 0).mirror().addBox(-1.25F, 0F, -1.5F, 2.5F, 3.202F, 3F)
                        .texOffs(104, 11).mirror().addBox(-0.9F, 2.402F, -1F, 1.8F, 3.202F, 2F),
                PartPose.offsetAndRotation(-1.8F, 0.6F, 0F, -0.68F, 0F, 0F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(113, 11).mirror().addBox(-0.85F, 0F, -0.9F, 1.7F, 3.202F, 1.8F)
                        .texOffs(0, 19).mirror().addBox(-0.6F, 2.402F, -0.6F, 1.2F, 3.202F, 1.2F),
                PartPose.offsetAndRotation(0F, 5.404F, 0F, 1.3F, 0F, 0F));
        PartDefinition p_d12 = p_right_shin.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(59, 32).mirror().addBox(-0.8F, -0.1F, -1.5F, 1.6F, 0.9F, 2.4F),
                PartPose.offsetAndRotation(0F, 5.404F, 0F, -0.62F, 0F, 0F));
        p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(12, 53).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(75, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(-0.75F, 0.2F, -1.4F, 0F, 0.16F, 0F));
        p_d12.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(19, 53).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(80, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(-0.25F, 0.2F, -1.4F, 0F, 0.05F, 0F));
        p_d12.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(26, 53).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(85, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(0.25F, 0.2F, -1.4F, 0F, -0.06F, 0F));
        p_d12.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(33, 53).mirror(false).addBox(-0.2F, -0.1F, -1.7F, 0.4F, 0.62F, 1.9F)
                        .texOffs(90, 77).mirror(false).addBox(-0.14F, 0.05F, -2.05F, 0.28F, 0.4F, 0.5F),
                PartPose.offsetAndRotation(0.75F, 0.2F, -1.4F, 0F, -0.17F, 0F));
        p_d12.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(40, 53).mirror().addBox(-0.24F, -0.1F, -1.3F, 0.48F, 0.55F, 1.4F),
                PartPose.offsetAndRotation(0.7F, 0.3F, -0.4F, 0F, -0.75F, 0F));
        p_right_shin.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(47, 53).mirror(false).addBox(-0.6F, 0F, -0.25F, 1.2F, 1.408F, 0.5F)
                        .texOffs(54, 53).mirror(false).addBox(-0.348F, 1.188F, -0.16F, 0.696F, 1.012F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.2F, 0.6F, 0.5F, 0F, 0F));
        p_right_thigh.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(59, 53).mirror(false).addBox(-0.8F, 0F, -0.35F, 1.6F, 1.664F, 0.7F)
                        .texOffs(66, 53).mirror(false).addBox(-0.464F, 1.404F, -0.224F, 0.928F, 1.196F, 0.448F),
                PartPose.offsetAndRotation(0F, 1.4F, 1.1F, 0.8F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(23, 0).mirror(false).addBox(-2.1F, -4.6F, -2F, 4.2F, 4.8F, 4F)
                        .texOffs(0, 0).mirror(false).addBox(-2.7F, -9F, -2.4F, 5.4F, 5F, 4.8F)
                        .texOffs(42, 0).mirror(false).addBox(-1.8F, -8.4F, -2.8F, 3.6F, 7.6F, 0.7F)
                        .texOffs(53, 0).mirror(false).addBox(-1.6F, -8.8F, 2F, 3.2F, 7.8F, 0.8F),
                PartPose.offsetAndRotation(0F, -1F, -1F, 1.15F, 0F, 0F));
        p_torso.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(92, 19).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(70, 32).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(2.5F, -8.4F, -0.6F, -0.12F, 0F, -0.26F));
        p_torso.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(77, 32).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(84, 32).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(2.4F, -7.6F, 1F, 0.18F, 0F, -0.22F));
        p_torso.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(99, 19).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(91, 32).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(-2.5F, -8.4F, -0.6F, -0.12F, 0F, 0.26F));
        p_torso.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(98, 32).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(105, 32).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(-2.4F, -7.6F, 1F, 0.18F, 0F, 0.22F));
        p_torso.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(71, 53).mirror(false).addBox(-0.85F, 0F, -0.35F, 1.7F, 1.92F, 0.7F)
                        .texOffs(78, 53).mirror(false).addBox(-0.493F, 1.62F, -0.224F, 0.986F, 1.38F, 0.448F),
                PartPose.offsetAndRotation(0.7F, -8.4F, 2.5F, 0.25F, 0F, 0.1F));
        p_torso.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(106, 19).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(112, 32).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(2.38F, -6.4F, -0.6F, -0.12F, 0F, -0.26F));
        p_torso.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(119, 32).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(0, 38).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(2.28F, -5.6F, 1F, 0.18F, 0F, -0.22F));
        p_torso.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(113, 19).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(7, 38).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(-2.38F, -6.4F, -0.6F, -0.12F, 0F, 0.26F));
        p_torso.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(14, 38).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(21, 38).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(-2.28F, -5.6F, 1F, 0.18F, 0F, 0.22F));
        p_torso.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(83, 53).mirror(false).addBox(-0.85F, 0F, -0.35F, 1.7F, 1.92F, 0.7F)
                        .texOffs(90, 53).mirror(false).addBox(-0.493F, 1.62F, -0.224F, 0.986F, 1.38F, 0.448F),
                PartPose.offsetAndRotation(-0.7F, -6.4F, 2.5F, 0.25F, 0F, -0.1F));
        p_torso.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(120, 19).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(28, 38).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(2.26F, -4.4F, -0.6F, -0.12F, 0F, -0.26F));
        p_torso.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(35, 38).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(42, 38).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(2.16F, -3.6F, 1F, 0.18F, 0F, -0.22F));
        p_torso.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(0, 26).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(49, 38).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(-2.26F, -4.4F, -0.6F, -0.12F, 0F, 0.26F));
        p_torso.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(56, 38).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(63, 38).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(-2.16F, -3.6F, 1F, 0.18F, 0F, 0.22F));
        p_torso.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(95, 53).mirror(false).addBox(-0.85F, 0F, -0.35F, 1.7F, 1.92F, 0.7F)
                        .texOffs(102, 53).mirror(false).addBox(-0.493F, 1.62F, -0.224F, 0.986F, 1.38F, 0.448F),
                PartPose.offsetAndRotation(0.7F, -4.4F, 2.5F, 0.25F, 0F, 0.1F));
        p_torso.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(7, 26).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(70, 38).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(2.14F, -2.4F, -0.6F, -0.12F, 0F, -0.26F));
        p_torso.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(77, 38).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(84, 38).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(2.04F, -1.6F, 1F, 0.18F, 0F, -0.22F));
        p_torso.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(14, 26).mirror(false).addBox(-0.35F, 0F, -0.9F, 0.7F, 2.048F, 1.8F)
                        .texOffs(91, 38).mirror(false).addBox(-0.203F, 1.728F, -0.576F, 0.406F, 1.472F, 1.152F),
                PartPose.offsetAndRotation(-2.14F, -2.4F, -0.6F, -0.12F, 0F, 0.26F));
        p_torso.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(98, 38).mirror(false).addBox(-0.4F, 0F, -0.85F, 0.8F, 1.92F, 1.7F)
                        .texOffs(105, 38).mirror(false).addBox(-0.232F, 1.62F, -0.544F, 0.464F, 1.38F, 1.088F),
                PartPose.offsetAndRotation(-2.04F, -1.6F, 1F, 0.18F, 0F, 0.22F));
        p_torso.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(107, 53).mirror(false).addBox(-0.85F, 0F, -0.35F, 1.7F, 1.92F, 0.7F)
                        .texOffs(114, 53).mirror(false).addBox(-0.493F, 1.62F, -0.224F, 0.986F, 1.38F, 0.448F),
                PartPose.offsetAndRotation(-0.7F, -2.4F, 2.5F, 0.25F, 0F, -0.1F));
        PartDefinition p_left_arm = p_torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 11).mirror(false).addBox(-1.2F, -0.9F, -1.4F, 2.4F, 3.6F, 2.8F)
                        .texOffs(13, 11).mirror(false).addBox(-0.95F, 2.4F, -1F, 1.9F, 4.8F, 2F),
                PartPose.offsetAndRotation(2.5F, -7.9F, 0F, -0.83F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(112, 38).mirror(false).addBox(-0.4F, 0F, -1F, 0.8F, 1.92F, 2F)
                        .texOffs(119, 38).mirror(false).addBox(-0.232F, 1.62F, -0.64F, 0.464F, 1.38F, 1.28F),
                PartPose.offsetAndRotation(0.7F, -0.6F, 0F, 0.15F, 0F, -0.25F));
        p_left_arm.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(0, 43).mirror(false).addBox(-0.75F, 0F, -0.3F, 1.5F, 2.176F, 0.6F)
                        .texOffs(119, 53).mirror(false).addBox(-0.435F, 1.836F, -0.192F, 0.87F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(0F, 3.4F, 0.9F, 0.4F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(9, 19).mirror(false).addBox(-0.95F, -0.5F, -1F, 1.9F, 3.4F, 2F)
                        .texOffs(22, 11).mirror(false).addBox(-0.7F, 2.6F, -0.75F, 1.4F, 4.1F, 1.5F),
                PartPose.offsetAndRotation(0F, 6.9F, 0F, -0.5F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(0, 57).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 1.6F, 0.6F)
                        .texOffs(7, 57).mirror(false).addBox(-0.377F, 1.35F, -0.192F, 0.754F, 1.15F, 0.384F),
                PartPose.offsetAndRotation(0F, 0.6F, 0.8F, 0.42F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(12, 57).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 1.6F, 0.6F)
                        .texOffs(19, 57).mirror(false).addBox(-0.377F, 1.35F, -0.192F, 0.754F, 1.15F, 0.384F),
                PartPose.offsetAndRotation(0F, 2.3F, 0.8F, 0.42F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(24, 57).mirror(false).addBox(-0.8F, -0.2F, -1F, 1.6F, 0.9F, 1.9F),
                PartPose.offsetAndRotation(0F, 6.5F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_d44 = p_left_hand.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(33, 57).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(-0.72F, 0.1F, -0.9F, 0.15F, 0.14F, 0F));
        p_d44.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(95, 77).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        PartDefinition p_d46 = p_left_hand.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(40, 57).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(-0.24F, 0.1F, -0.9F, 0.15F, 0.05F, 0F));
        p_d46.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(100, 77).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        PartDefinition p_d48 = p_left_hand.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(47, 57).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(0.24F, 0.1F, -0.9F, 0.15F, -0.04F, 0F));
        p_d48.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(105, 77).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        PartDefinition p_d50 = p_left_hand.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(54, 57).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(0.72F, 0.1F, -0.9F, 0.15F, -0.13F, 0F));
        p_d50.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(110, 77).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        p_left_hand.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(61, 57).mirror(false).addBox(-0.2F, -0.1F, -1F, 0.4F, 0.5F, 1.1F),
                PartPose.offsetAndRotation(-0.7F, 0.2F, 0F, 0.1F, 0.7F, 0F));
        PartDefinition p_right_arm = p_torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(31, 11).mirror().addBox(-1.2F, -0.9F, -1.4F, 2.4F, 3.6F, 2.8F)
                        .texOffs(44, 11).mirror().addBox(-0.95F, 2.4F, -1F, 1.9F, 4.8F, 2F),
                PartPose.offsetAndRotation(-2.5F, -7.9F, 0F, -0.83F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(7, 43).mirror(false).addBox(-0.4F, 0F, -1F, 0.8F, 1.92F, 2F)
                        .texOffs(14, 43).mirror(false).addBox(-0.232F, 1.62F, -0.64F, 0.464F, 1.38F, 1.28F),
                PartPose.offsetAndRotation(-0.7F, -0.6F, 0F, 0.15F, 0F, 0.25F));
        p_right_arm.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(21, 43).mirror(false).addBox(-0.75F, 0F, -0.3F, 1.5F, 2.176F, 0.6F)
                        .texOffs(68, 57).mirror(false).addBox(-0.435F, 1.836F, -0.192F, 0.87F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(0F, 3.4F, 0.9F, 0.4F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(18, 19).mirror().addBox(-0.95F, -0.5F, -1F, 1.9F, 3.4F, 2F)
                        .texOffs(53, 11).mirror().addBox(-0.7F, 2.6F, -0.75F, 1.4F, 4.1F, 1.5F),
                PartPose.offsetAndRotation(0F, 6.9F, 0F, -0.5F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(73, 57).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 1.6F, 0.6F)
                        .texOffs(80, 57).mirror(false).addBox(-0.377F, 1.35F, -0.192F, 0.754F, 1.15F, 0.384F),
                PartPose.offsetAndRotation(0F, 0.6F, 0.8F, 0.42F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(85, 57).mirror(false).addBox(-0.65F, 0F, -0.3F, 1.3F, 1.6F, 0.6F)
                        .texOffs(92, 57).mirror(false).addBox(-0.377F, 1.35F, -0.192F, 0.754F, 1.15F, 0.384F),
                PartPose.offsetAndRotation(0F, 2.3F, 0.8F, 0.42F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(97, 57).mirror().addBox(-0.8F, -0.2F, -1F, 1.6F, 0.9F, 1.9F),
                PartPose.offsetAndRotation(0F, 6.5F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_d57 = p_right_hand.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(106, 57).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(-0.72F, 0.1F, -0.9F, 0.15F, 0.14F, 0F));
        p_d57.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(115, 77).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        PartDefinition p_d59 = p_right_hand.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(113, 57).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(-0.24F, 0.1F, -0.9F, 0.15F, 0.05F, 0F));
        p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(120, 77).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        PartDefinition p_d61 = p_right_hand.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(120, 57).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(0.24F, 0.1F, -0.9F, 0.15F, -0.04F, 0F));
        p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(0, 81).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        PartDefinition p_d63 = p_right_hand.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(0, 61).mirror(false).addBox(-0.2F, -0.1F, -1.3F, 0.4F, 0.6F, 1.4F),
                PartPose.offsetAndRotation(0.72F, 0.1F, -0.9F, 0.15F, -0.13F, 0F));
        p_d63.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(5, 81).mirror(false).addBox(-0.18F, -0.05F, -0.8F, 0.36F, 0.45F, 0.9F),
                PartPose.offsetAndRotation(0F, 0F, -1.2F, 0.5F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(7, 61).mirror().addBox(-0.2F, -0.1F, -1F, 0.4F, 0.5F, 1.1F),
                PartPose.offsetAndRotation(0.7F, 0.2F, 0F, 0.1F, -0.7F, 0F));
        PartDefinition p_neck = p_torso.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(27, 19).mirror(false).addBox(-1.5F, -1.4F, -1.2F, 3F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(0F, -8.9F, -0.5F, -0.69F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(64, 0).mirror(false).addBox(-2.1F, -4.2F, -2.2F, 4.2F, 4.2F, 3.9F)
                        .texOffs(28, 43).mirror(false).addBox(-1.6F, -4.7F, -1.7F, 3.2F, 0.8F, 2.9F)
                        .texOffs(21, 26).mirror(false).addBox(-1.7F, -3.5F, -2.7F, 3.4F, 3.1F, 0.7F)
                        .texOffs(43, 43).mirror(false).addBox(-1.2F, -1.75F, -3.9F, 2.4F, 1.7F, 1.6F)
                        .texOffs(14, 61).mirror(false).addBox(-0.9F, -1.5F, -4.4F, 1.8F, 1.3F, 0.7F)
                        .texOffs(21, 61).mirror(false).addBox(-0.4F, -2.7F, -3.2F, 0.8F, 1.2F, 0.7F)
                        .texOffs(10, 81).mirror(false).addBox(-0.65F, -1.85F, -4.35F, 1.3F, 0.6F, 0.6F)
                        .texOffs(26, 61).mirror(false).addBox(-1.05F, -0.35F, -4.45F, 2.1F, 0.3F, 1.6F)
                        .texOffs(17, 81).mirror(false).addBox(0.12F, -1.6F, -4.5F, 0.36F, 0.32F, 0.3F)
                        .texOffs(22, 81).mirror().addBox(-0.48F, -1.6F, -4.5F, 0.36F, 0.32F, 0.3F),
                PartPose.offsetAndRotation(0F, -0.8F, -0.8F, -0.46F, 0F, 0F));
        PartDefinition p_d66 = p_head.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(37, 61).mirror(false).addBox(-0.875F, -0.71F, -0.3F, 1.75F, 1.52F, 1F)
                        .texOffs(27, 81).mirror(false).addBox(-0.475F, -0.36F, -0.65F, 0.95F, 0.72F, 0.6F)
                        .texOffs(32, 81).mirror(false).addBox(-0.114F, -0.36F, -0.75F, 0.228F, 0.72F, 0.3F),
                PartPose.offsetAndRotation(0.86F, -2.65F, -2.7F, 0F, -0.12F, -0.12F));
        p_d66.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(44, 61).mirror(false).addBox(-0.615F, 0F, -0.64F, 1.23F, 1F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.5F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(53, 61).mirror(false).addBox(-1.175F, -0.75F, -0.95F, 2.35F, 1F, 1.9F)
                        .texOffs(64, 61).mirror(false).addBox(-0.575F, -1.25F, -0.4F, 1.35F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(0.86F, -3.36F, -2.8F, 0.12F, -0.12F, -0.22F));
        p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(37, 81).mirror(false).addBox(-0.2F, 0F, -0.2F, 0.4F, 0.54F, 0.4F)
                        .texOffs(42, 81).mirror(false).addBox(-0.12F, 0.45F, -0.12F, 0.24F, 0.45F, 0.24F),
                PartPose.offsetAndRotation(0.8F, -0.25F, -4.2F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(73, 61).mirror(false).addBox(-0.55F, -1.408F, -0.35F, 1.1F, 1.408F, 0.7F)
                        .texOffs(80, 61).mirror(false).addBox(-0.319F, -2.2F, -0.224F, 0.638F, 1.012F, 0.448F),
                PartPose.offsetAndRotation(0.5F, -4.3F, -1.4F, -1F, 0F, 0.15F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(85, 61).mirror(false).addBox(-0.55F, -1.408F, -0.35F, 1.1F, 1.408F, 0.7F)
                        .texOffs(92, 61).mirror(false).addBox(-0.319F, -2.2F, -0.224F, 0.638F, 1.012F, 0.448F),
                PartPose.offsetAndRotation(1.15F, -3.95F, -0.9F, -1F, 0F, 0.4F));
        p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(97, 61).mirror(false).addBox(-0.55F, -1.408F, -0.35F, 1.1F, 1.408F, 0.7F)
                        .texOffs(104, 61).mirror(false).addBox(-0.319F, -2.2F, -0.224F, 0.638F, 1.012F, 0.448F),
                PartPose.offsetAndRotation(1.8F, -3.6F, -0.4F, -1F, 0F, 0.65F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(47, 81).mirror(false).addBox(-0.5F, -0.4F, -0.4F, 1F, 1F, 0.8F),
                PartPose.offsetAndRotation(1.2F, -1.6F, -2.9F, 0F, -0.4F, 0.15F));
        PartDefinition p_d73 = p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(109, 61).mirror().addBox(-0.875F, -0.71F, -0.3F, 1.75F, 1.52F, 1F)
                        .texOffs(52, 81).mirror().addBox(-0.475F, -0.36F, -0.65F, 0.95F, 0.72F, 0.6F)
                        .texOffs(57, 81).mirror().addBox(-0.114F, -0.36F, -0.75F, 0.228F, 0.72F, 0.3F),
                PartPose.offsetAndRotation(-0.86F, -2.65F, -2.7F, 0F, 0.12F, 0.12F));
        p_d73.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(116, 61).mirror(false).addBox(-0.615F, 0F, -0.64F, 1.23F, 1F, 1.08F),
                PartPose.offsetAndRotation(0F, -0.5F, -0.35F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(0, 65).mirror().addBox(-1.175F, -0.75F, -0.95F, 2.35F, 1F, 1.9F)
                        .texOffs(11, 65).mirror().addBox(-0.575F, -1.25F, -0.4F, 1.35F, 0.7F, 1.5F),
                PartPose.offsetAndRotation(-0.86F, -3.36F, -2.8F, 0.12F, 0.12F, 0.22F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(62, 81).mirror(false).addBox(-0.2F, 0F, -0.2F, 0.4F, 0.54F, 0.4F)
                        .texOffs(67, 81).mirror(false).addBox(-0.12F, 0.45F, -0.12F, 0.24F, 0.45F, 0.24F),
                PartPose.offsetAndRotation(-0.8F, -0.25F, -4.2F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(20, 65).mirror(false).addBox(-0.55F, -1.408F, -0.35F, 1.1F, 1.408F, 0.7F)
                        .texOffs(27, 65).mirror(false).addBox(-0.319F, -2.2F, -0.224F, 0.638F, 1.012F, 0.448F),
                PartPose.offsetAndRotation(-0.5F, -4.3F, -1.4F, -1F, 0F, -0.15F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(32, 65).mirror(false).addBox(-0.55F, -1.408F, -0.35F, 1.1F, 1.408F, 0.7F)
                        .texOffs(39, 65).mirror(false).addBox(-0.319F, -2.2F, -0.224F, 0.638F, 1.012F, 0.448F),
                PartPose.offsetAndRotation(-1.15F, -3.95F, -0.9F, -1F, 0F, -0.4F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(44, 65).mirror(false).addBox(-0.55F, -1.408F, -0.35F, 1.1F, 1.408F, 0.7F)
                        .texOffs(51, 65).mirror(false).addBox(-0.319F, -2.2F, -0.224F, 0.638F, 1.012F, 0.448F),
                PartPose.offsetAndRotation(-1.8F, -3.6F, -0.4F, -1F, 0F, -0.65F));
        p_head.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(72, 81).mirror().addBox(-0.5F, -0.4F, -0.4F, 1F, 1F, 0.8F),
                PartPose.offsetAndRotation(-1.2F, -1.6F, -2.9F, 0F, 0.4F, -0.15F));
        PartDefinition p_ruff = p_head.addOrReplaceChild("ruff", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.8F, -1F, 0F, 0F, 0F));
        p_ruff.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(56, 65).mirror(false).addBox(-0.6F, -1.536F, -0.4F, 1.2F, 1.536F, 0.8F)
                        .texOffs(63, 65).mirror(false).addBox(-0.348F, -2.4F, -0.256F, 0.696F, 1.104F, 0.512F),
                PartPose.offsetAndRotation(1.968F, -0.512F, -0.7F, -0.35F, 0F, 1.392F));
        p_ruff.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(68, 65).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(77, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(1.87F, -0.494F, 0.5F, -0.6F, 0F, 1.392F));
        p_ruff.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(75, 65).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(82, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(1.934F, 0.247F, -0.7F, -0.35F, 0F, 1.829F));
        p_ruff.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(82, 65).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(87, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(1.837F, 0.221F, 0.5F, -0.6F, 0F, 1.829F));
        p_ruff.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(89, 65).mirror(false).addBox(-0.6F, -1.536F, -0.4F, 1.2F, 1.536F, 0.8F)
                        .texOffs(96, 65).mirror(false).addBox(-0.348F, -2.4F, -0.256F, 0.696F, 1.104F, 0.512F),
                PartPose.offsetAndRotation(1.535F, 0.922F, -0.7F, -0.35F, 0F, 2.267F));
        p_ruff.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(101, 65).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(92, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(1.458F, 0.858F, 0.5F, -0.6F, 0F, 2.267F));
        p_ruff.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(108, 65).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(97, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(0.847F, 1.385F, -0.7F, -0.35F, 0F, 2.704F));
        p_ruff.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(115, 65).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(102, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(0.805F, 1.295F, 0.5F, -0.6F, 0F, 2.704F));
        p_ruff.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(122, 65).mirror(false).addBox(-0.6F, -1.536F, -0.4F, 1.2F, 1.536F, 0.8F)
                        .texOffs(0, 69).mirror(false).addBox(-0.348F, -2.4F, -0.256F, 0.696F, 1.104F, 0.512F),
                PartPose.offsetAndRotation(0F, 1.55F, -0.7F, -0.35F, 0F, 3.142F));
        p_ruff.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(5, 69).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(107, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(0F, 1.45F, 0.5F, -0.6F, 0F, 3.142F));
        p_ruff.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(12, 69).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(112, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(-0.847F, 1.385F, -0.7F, -0.35F, 0F, 3.579F));
        p_ruff.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(19, 69).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(117, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(-0.805F, 1.295F, 0.5F, -0.6F, 0F, 3.579F));
        p_ruff.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(26, 69).mirror(false).addBox(-0.6F, -1.536F, -0.4F, 1.2F, 1.536F, 0.8F)
                        .texOffs(33, 69).mirror(false).addBox(-0.348F, -2.4F, -0.256F, 0.696F, 1.104F, 0.512F),
                PartPose.offsetAndRotation(-1.535F, 0.922F, -0.7F, -0.35F, 0F, 4.017F));
        p_ruff.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(38, 69).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(122, 81).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(-1.458F, 0.858F, 0.5F, -0.6F, 0F, 4.017F));
        p_ruff.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(45, 69).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(0, 84).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(-1.934F, 0.247F, -0.7F, -0.35F, 0F, 4.454F));
        p_ruff.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(52, 69).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(5, 84).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(-1.837F, 0.221F, 0.5F, -0.6F, 0F, 4.454F));
        p_ruff.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(59, 69).mirror(false).addBox(-0.6F, -1.536F, -0.4F, 1.2F, 1.536F, 0.8F)
                        .texOffs(66, 69).mirror(false).addBox(-0.348F, -2.4F, -0.256F, 0.696F, 1.104F, 0.512F),
                PartPose.offsetAndRotation(-1.968F, -0.512F, -0.7F, -0.35F, 0F, 4.892F));
        p_ruff.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(71, 69).mirror(false).addBox(-0.6F, -1.216F, -0.4F, 1.2F, 1.216F, 0.8F)
                        .texOffs(10, 84).mirror(false).addBox(-0.348F, -1.9F, -0.256F, 0.696F, 0.874F, 0.512F),
                PartPose.offsetAndRotation(-1.87F, -0.494F, 0.5F, -0.6F, 0F, 4.892F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(78, 69).mirror(false).addBox(0F, -0.9F, -0.5F, 0.9F, 1.7F, 0.6F)
                        .texOffs(15, 84).mirror(false).addBox(0.2F, -0.55F, -0.6F, 0.5F, 1F, 0.3F),
                PartPose.offsetAndRotation(2.1F, -3F, -0.4F, 0F, -0.4F, 0.1F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(83, 69).mirror().addBox(-0.9F, -0.9F, -0.5F, 0.9F, 1.7F, 0.6F)
                        .texOffs(20, 84).mirror().addBox(-0.7F, -0.55F, -0.6F, 0.5F, 1F, 0.3F),
                PartPose.offsetAndRotation(-2.1F, -3F, -0.4F, 0F, 0.4F, -0.1F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(88, 69).mirror(false).addBox(-1F, 0F, -1.7F, 2F, 0.8F, 1.9F)
                        .texOffs(97, 69).mirror(false).addBox(-0.7F, -0.15F, -1.6F, 1.4F, 0.3F, 1.6F),
                PartPose.offsetAndRotation(0F, -0.2F, -2.4F, 0F, 0F, 0F));
        p_jaw.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(25, 84).mirror(false).addBox(-0.4F, 0F, -0.3F, 0.8F, 0.914F, 0.6F)
                        .texOffs(30, 84).mirror(false).addBox(-0.232F, 0.771F, -0.192F, 0.464F, 0.657F, 0.384F),
                PartPose.offsetAndRotation(-0.6F, 0.6F, -0.9F, 0.35F, 0F, 0.08F));
        p_jaw.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(106, 69).mirror(false).addBox(-0.4F, 0F, -0.3F, 0.8F, 1.088F, 0.6F)
                        .texOffs(35, 84).mirror(false).addBox(-0.232F, 0.918F, -0.192F, 0.464F, 0.782F, 0.384F),
                PartPose.offsetAndRotation(0F, 0.6F, -1.4F, 0.35F, 0F, 0F));
        p_jaw.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(40, 84).mirror(false).addBox(-0.4F, 0F, -0.3F, 0.8F, 0.914F, 0.6F)
                        .texOffs(45, 84).mirror(false).addBox(-0.232F, 0.771F, -0.192F, 0.464F, 0.657F, 0.384F),
                PartPose.offsetAndRotation(0.6F, 0.6F, -0.9F, 0.35F, 0F, -0.08F));
        PartDefinition p_tail1 = p_hips.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(62, 11).mirror(false).addBox(-0.532F, -0.532F, 0F, 1.064F, 1.064F, 4.2F),
                PartPose.offsetAndRotation(0F, -1F, 1.8F, 0.55F, 0F, 0F));
        p_tail1.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(54, 43).mirror(false).addBox(-0.28F, -0.28F, 0F, 0.56F, 0.56F, 2.749F)
                        .texOffs(111, 69).mirror(false).addBox(-0.154F, -0.154F, 2.592F, 0.308F, 0.308F, 1.335F),
                PartPose.offsetAndRotation(0F, -0.42F, 0.63F, 0.22F, 0F, 0F));
        p_tail1.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(32, 26).mirror(false).addBox(-0.28F, -0.28F, 0F, 0.56F, 0.56F, 3.234F)
                        .texOffs(118, 69).mirror(false).addBox(-0.154F, -0.154F, 3.049F, 0.308F, 0.308F, 1.571F),
                PartPose.offsetAndRotation(0.42F, 0F, 0.63F, 0F, 0.22F, 0F));
        p_tail1.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(63, 43).mirror(false).addBox(-0.28F, -0.28F, 0F, 0.56F, 0.56F, 2.749F)
                        .texOffs(0, 73).mirror(false).addBox(-0.154F, -0.154F, 2.592F, 0.308F, 0.308F, 1.335F),
                PartPose.offsetAndRotation(0F, 0.42F, 0.63F, -0.22F, 0F, 0F));
        p_tail1.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(43, 26).mirror(false).addBox(-0.28F, -0.28F, 0F, 0.56F, 0.56F, 3.234F)
                        .texOffs(7, 73).mirror(false).addBox(-0.154F, -0.154F, 3.049F, 0.308F, 0.308F, 1.571F),
                PartPose.offsetAndRotation(-0.42F, 0F, 0.63F, 0F, -0.22F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(40, 19).mirror(false).addBox(-0.486F, -0.486F, 0F, 0.973F, 0.973F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0.25F, 0F, 0F));
        p_tail2.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(72, 43).mirror(false).addBox(-0.256F, -0.256F, 0F, 0.512F, 0.512F, 2.749F)
                        .texOffs(14, 73).mirror(false).addBox(-0.141F, -0.141F, 2.592F, 0.282F, 0.282F, 1.335F),
                PartPose.offsetAndRotation(0F, -0.384F, 0.63F, 0.22F, 0F, 0F));
        p_tail2.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(54, 26).mirror(false).addBox(-0.256F, -0.256F, 0F, 0.512F, 0.512F, 3.234F)
                        .texOffs(21, 73).mirror(false).addBox(-0.141F, -0.141F, 3.049F, 0.282F, 0.282F, 1.571F),
                PartPose.offsetAndRotation(0.384F, 0F, 0.63F, 0F, 0.22F, 0F));
        p_tail2.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(81, 43).mirror(false).addBox(-0.256F, -0.256F, 0F, 0.512F, 0.512F, 2.749F)
                        .texOffs(28, 73).mirror(false).addBox(-0.141F, -0.141F, 2.592F, 0.282F, 0.282F, 1.335F),
                PartPose.offsetAndRotation(0F, 0.384F, 0.63F, -0.22F, 0F, 0F));
        p_tail2.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(65, 26).mirror(false).addBox(-0.256F, -0.256F, 0F, 0.512F, 0.512F, 3.234F)
                        .texOffs(35, 73).mirror(false).addBox(-0.141F, -0.141F, 3.049F, 0.282F, 0.282F, 1.571F),
                PartPose.offsetAndRotation(-0.384F, 0F, 0.63F, 0F, -0.22F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(53, 19).mirror(false).addBox(-0.441F, -0.441F, 0F, 0.882F, 0.882F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, 0.15F, 0F, 0F));
        p_tail3.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(90, 43).mirror(false).addBox(-0.232F, -0.232F, 0F, 0.464F, 0.464F, 2.749F)
                        .texOffs(42, 73).mirror(false).addBox(-0.128F, -0.128F, 2.592F, 0.255F, 0.255F, 1.335F),
                PartPose.offsetAndRotation(0F, -0.348F, 0.63F, 0.22F, 0F, 0F));
        p_tail3.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(76, 26).mirror(false).addBox(-0.232F, -0.232F, 0F, 0.464F, 0.464F, 3.234F)
                        .texOffs(49, 73).mirror(false).addBox(-0.128F, -0.128F, 3.049F, 0.255F, 0.255F, 1.571F),
                PartPose.offsetAndRotation(0.348F, 0F, 0.63F, 0F, 0.22F, 0F));
        p_tail3.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(99, 43).mirror(false).addBox(-0.232F, -0.232F, 0F, 0.464F, 0.464F, 2.749F)
                        .texOffs(56, 73).mirror(false).addBox(-0.128F, -0.128F, 2.592F, 0.255F, 0.255F, 1.335F),
                PartPose.offsetAndRotation(0F, 0.348F, 0.63F, -0.22F, 0F, 0F));
        p_tail3.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(87, 26).mirror(false).addBox(-0.232F, -0.232F, 0F, 0.464F, 0.464F, 3.234F)
                        .texOffs(63, 73).mirror(false).addBox(-0.128F, -0.128F, 3.049F, 0.255F, 0.255F, 1.571F),
                PartPose.offsetAndRotation(-0.348F, 0F, 0.63F, 0F, -0.22F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(66, 19).mirror(false).addBox(-0.395F, -0.395F, 0F, 0.79F, 0.79F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, -0.2F, 0F, 0F));
        p_tail4.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(108, 43).mirror(false).addBox(-0.208F, -0.208F, 0F, 0.416F, 0.416F, 2.749F)
                        .texOffs(70, 73).mirror(false).addBox(-0.114F, -0.114F, 2.592F, 0.229F, 0.229F, 1.335F),
                PartPose.offsetAndRotation(0F, -0.312F, 0.63F, 0.22F, 0F, 0F));
        p_tail4.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(98, 26).mirror(false).addBox(-0.208F, -0.208F, 0F, 0.416F, 0.416F, 3.234F)
                        .texOffs(77, 73).mirror(false).addBox(-0.114F, -0.114F, 3.049F, 0.229F, 0.229F, 1.571F),
                PartPose.offsetAndRotation(0.312F, 0F, 0.63F, 0F, 0.22F, 0F));
        p_tail4.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(117, 43).mirror(false).addBox(-0.208F, -0.208F, 0F, 0.416F, 0.416F, 2.749F)
                        .texOffs(84, 73).mirror(false).addBox(-0.114F, -0.114F, 2.592F, 0.229F, 0.229F, 1.335F),
                PartPose.offsetAndRotation(0F, 0.312F, 0.63F, -0.22F, 0F, 0F));
        p_tail4.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(109, 26).mirror(false).addBox(-0.208F, -0.208F, 0F, 0.416F, 0.416F, 3.234F)
                        .texOffs(91, 73).mirror(false).addBox(-0.114F, -0.114F, 3.049F, 0.229F, 0.229F, 1.571F),
                PartPose.offsetAndRotation(-0.312F, 0F, 0.63F, 0F, -0.22F, 0F));
        PartDefinition p_tail5 = p_tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(79, 19).mirror(false).addBox(-0.35F, -0.35F, 0F, 0.699F, 0.699F, 4.2F),
                PartPose.offsetAndRotation(0F, 0F, 4F, -0.55F, 0F, 0F));
        p_tail5.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(0, 48).mirror(false).addBox(-0.184F, -0.184F, 0F, 0.368F, 0.368F, 2.749F)
                        .texOffs(98, 73).mirror(false).addBox(-0.101F, -0.101F, 2.592F, 0.202F, 0.202F, 1.335F),
                PartPose.offsetAndRotation(0F, -0.276F, 0.63F, 0.22F, 0F, 0F));
        p_tail5.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(0, 32).mirror(false).addBox(-0.184F, -0.184F, 0F, 0.368F, 0.368F, 3.234F)
                        .texOffs(105, 73).mirror(false).addBox(-0.101F, -0.101F, 3.049F, 0.202F, 0.202F, 1.571F),
                PartPose.offsetAndRotation(0.276F, 0F, 0.63F, 0F, 0.22F, 0F));
        p_tail5.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(9, 48).mirror(false).addBox(-0.184F, -0.184F, 0F, 0.368F, 0.368F, 2.749F)
                        .texOffs(112, 73).mirror(false).addBox(-0.101F, -0.101F, 2.592F, 0.202F, 0.202F, 1.335F),
                PartPose.offsetAndRotation(0F, 0.276F, 0.63F, -0.22F, 0F, 0F));
        p_tail5.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(11, 32).mirror(false).addBox(-0.184F, -0.184F, 0F, 0.368F, 0.368F, 3.234F)
                        .texOffs(119, 73).mirror(false).addBox(-0.101F, -0.101F, 3.049F, 0.202F, 0.202F, 1.571F),
                PartPose.offsetAndRotation(-0.276F, 0F, 0.63F, 0F, -0.22F, 0F));
        PartDefinition p_tail_tip = p_tail5.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(22, 32).mirror(false).addBox(-0.646F, -0.646F, 0F, 1.292F, 1.292F, 2.4F),
                PartPose.offsetAndRotation(0F, 0F, 3.8F, -0.4F, 0F, 0F));
        p_tail_tip.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(0, 77).mirror(false).addBox(-0.34F, -0.34F, 0F, 0.68F, 0.68F, 1.785F)
                        .texOffs(50, 84).mirror(false).addBox(-0.187F, -0.187F, 1.683F, 0.374F, 0.374F, 0.867F),
                PartPose.offsetAndRotation(0F, -0.51F, 0.36F, 0.35F, 0F, 0F));
        p_tail_tip.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(18, 48).mirror(false).addBox(-0.34F, -0.34F, 0F, 0.68F, 0.68F, 2.1F)
                        .texOffs(7, 77).mirror(false).addBox(-0.187F, -0.187F, 1.98F, 0.374F, 0.374F, 1.02F),
                PartPose.offsetAndRotation(0.485F, -0.158F, 0.36F, 0.108F, 0.333F, 0F));
        p_tail_tip.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(14, 77).mirror(false).addBox(-0.34F, -0.34F, 0F, 0.68F, 0.68F, 1.785F)
                        .texOffs(55, 84).mirror(false).addBox(-0.187F, -0.187F, 1.683F, 0.374F, 0.374F, 0.867F),
                PartPose.offsetAndRotation(0.3F, 0.413F, 0.36F, -0.283F, 0.206F, 0F));
        p_tail_tip.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(27, 48).mirror(false).addBox(-0.34F, -0.34F, 0F, 0.68F, 0.68F, 2.1F)
                        .texOffs(21, 77).mirror(false).addBox(-0.187F, -0.187F, 1.98F, 0.374F, 0.374F, 1.02F),
                PartPose.offsetAndRotation(-0.3F, 0.413F, 0.36F, -0.283F, -0.206F, 0F));
        p_tail_tip.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(28, 77).mirror(false).addBox(-0.34F, -0.34F, 0F, 0.68F, 0.68F, 1.785F)
                        .texOffs(60, 84).mirror(false).addBox(-0.187F, -0.187F, 1.683F, 0.374F, 0.374F, 0.867F),
                PartPose.offsetAndRotation(-0.485F, -0.158F, 0.36F, 0.108F, -0.333F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MistMacaqueEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);

        // Quick bounding gait: the back legs push together, the front pair lands together, the spine flexes.
        float w = limbSwing * 0.9F;
        float bound = Mth.sin(w);
        hips.y -= Math.max(0F, bound) * 1.5F * amt;
        torso.xRot += bound * 0.12F * amt;
        leftThigh.xRot += Mth.cos(w) * 0.9F * amt;
        rightThigh.xRot += Mth.cos(w + 0.4F) * 0.9F * amt;
        leftShin.xRot += Math.max(0F, -Mth.cos(w)) * 0.6F * amt;
        rightShin.xRot += Math.max(0F, -Mth.cos(w + 0.4F)) * 0.6F * amt;
        leftArm.xRot -= Mth.cos(w) * 0.85F * amt;
        rightArm.xRot -= Mth.cos(w + 0.4F) * 0.85F * amt;
        leftForearm.xRot -= Math.max(0F, Mth.cos(w)) * 0.5F * amt;
        rightForearm.xRot -= Math.max(0F, Mth.cos(w + 0.4F)) * 0.5F * amt;

        // Twitchy head: quick looks and a chatter of the jaw now and then.
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        float chatter = Mth.sin(ageInTicks * 1.7F) > 0.6F && Mth.sin(ageInTicks * 0.13F) > 0.7F ? 0.25F : 0F;
        jaw.xRot += chatter;

        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.14F, 0.78F);
        for (int i = 0; i < tail.length; i++) {
            float lag = 0.4F + i * 0.18F;
            tail[i].yRot += st.swing * lag + Mth.sin(ageInTicks * 0.15F - i * 0.7F) * 0.08F;
            tail[i].xRot += st.sag * 0.2F * lag - amt * 0.08F * i + Mth.cos(ageInTicks * 0.1F - i) * 0.04F;
        }
        ruff.yRot += st.swing * 0.2F;

        MistMacaquePoses.apply(this, entity, ageInTicks);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
