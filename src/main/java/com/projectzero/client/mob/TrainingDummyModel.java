package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.training.TrainingDummyEntity;
import com.projectzero.training.TrainingRules;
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
 * The training yard's straw dummy and sparring post (built in {@code tools/mobs/training_dummy.py}).
 * Both sway a little in the wind. A hit rocks the whole post away from the blow on a damped spring, the
 * stuffed sleeves flop and the sack head nods after it. The sparring post draws its arm back (wind-up),
 * sweeps the padded club through the front (strike) and lets it drift home (recover), leaning into it.
 * A dummy that is removed with /kill tips over backwards instead of the red death flip.
 */
public class TrainingDummyModel extends HierarchicalModel<TrainingDummyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("training_dummy"), "main");

    private final ModelPart root, post, torso, head, arms, lArm, rArm, collar, swing, club;

    public TrainingDummyModel(ModelPart root) {
        this.root = root;
        post = root.getChild("post");
        torso = post.getChild("torso");
        head = torso.getChild("head");
        arms = torso.getChild("arms");
        lArm = arms.getChild("left_arm");
        rArm = arms.getChild("right_arm");
        collar = post.getChild("collar");
        swing = collar.getChild("swing");
        club = swing.getChild("club");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/training_dummy.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_stand = root.addOrReplaceChild("stand", CubeListBuilder.create()
                        .texOffs(9, 69).mirror(false).addBox(-8F, -2F, -1.5F, 16F, 2F, 3F)
                        .texOffs(13, 0).mirror(false).addBox(-1.5F, -2F, -8F, 3F, 2F, 16F)
                        .texOffs(64, 52).mirror(false).addBox(-2.5F, -3.5F, -2.5F, 5F, 1.5F, 5F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_stand.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(44, 26).mirror(false).addBox(-0.6F, -8F, -0.6F, 1.2F, 8.4F, 1.2F),
                PartPose.offsetAndRotation(0F, -2F, 6.4F, 0.75F, 0F, 0F));
        p_stand.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(14, 109).mirror(false).addBox(-0.5F, -2.3F, -0.5F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 7F, 0F, 0.3F, 0F));
        p_stand.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(0, 82).mirror(false).addBox(-1.5F, -1.44F, -0.72F, 3F, 1.08F, 1.44F)
                        .texOffs(11, 82).mirror(false).addBox(-0.9F, -1.8F, -0.72F, 1.8F, 1.8F, 1.44F)
                        .texOffs(48, 69).mirror(false).addBox(-0.9F, -1.44F, -1.2F, 1.8F, 1.08F, 2.4F),
                PartPose.offsetAndRotation(3.235F, 0F, 3.27F, 0F, 0F, 0F));
        p_stand.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(53, 26).mirror(false).addBox(-0.6F, -8F, -0.6F, 1.2F, 8.4F, 1.2F),
                PartPose.offsetAndRotation(6.4F, -2F, 0F, 0.75F, 1.571F, 0F));
        p_stand.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(19, 109).mirror(false).addBox(-0.5F, -2.3F, -0.5F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(7F, 0F, 0F, 0F, 1.871F, 0F));
        p_stand.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(20, 82).mirror(false).addBox(-1.5F, -1.44F, -0.72F, 3F, 1.08F, 1.44F)
                        .texOffs(31, 82).mirror(false).addBox(-0.9F, -1.8F, -0.72F, 1.8F, 1.8F, 1.44F)
                        .texOffs(59, 69).mirror(false).addBox(-0.9F, -1.44F, -1.2F, 1.8F, 1.08F, 2.4F),
                PartPose.offsetAndRotation(3.27F, 0F, -3.235F, 0F, 1.571F, 0F));
        p_stand.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(62, 26).mirror(false).addBox(-0.6F, -8F, -0.6F, 1.2F, 8.4F, 1.2F),
                PartPose.offsetAndRotation(0F, -2F, -6.4F, 0.75F, 3.142F, 0F));
        p_stand.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(24, 109).mirror(false).addBox(-0.5F, -2.3F, -0.5F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -7F, 0F, 3.442F, 0F));
        p_stand.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(40, 82).mirror(false).addBox(-1.5F, -1.44F, -0.72F, 3F, 1.08F, 1.44F)
                        .texOffs(51, 82).mirror(false).addBox(-0.9F, -1.8F, -0.72F, 1.8F, 1.8F, 1.44F)
                        .texOffs(70, 69).mirror(false).addBox(-0.9F, -1.44F, -1.2F, 1.8F, 1.08F, 2.4F),
                PartPose.offsetAndRotation(-3.235F, 0F, -3.27F, 0F, 3.142F, 0F));
        p_stand.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(71, 26).mirror(false).addBox(-0.6F, -8F, -0.6F, 1.2F, 8.4F, 1.2F),
                PartPose.offsetAndRotation(-6.4F, -2F, 0F, 0.75F, 4.712F, 0F));
        p_stand.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(29, 109).mirror(false).addBox(-0.5F, -2.3F, -0.5F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(-7F, 0F, 0F, 0F, 5.012F, 0F));
        p_stand.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(60, 82).mirror(false).addBox(-1.5F, -1.44F, -0.72F, 3F, 1.08F, 1.44F)
                        .texOffs(71, 82).mirror(false).addBox(-0.9F, -1.8F, -0.72F, 1.8F, 1.8F, 1.44F)
                        .texOffs(81, 69).mirror(false).addBox(-0.9F, -1.44F, -1.2F, 1.8F, 1.08F, 2.4F),
                PartPose.offsetAndRotation(-3.27F, 0F, 3.235F, 0F, 4.712F, 0F));
        PartDefinition p_post = root.addOrReplaceChild("post", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-1.5F, -22F, -1.5F, 3F, 22F, 3F)
                        .texOffs(92, 69).mirror(false).addBox(-1.75F, -16.5F, -1.75F, 3.5F, 0.9F, 3.5F)
                        .texOffs(109, 69).mirror(false).addBox(-1.75F, -5F, -1.75F, 3.5F, 0.9F, 3.5F),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 0F, 0F));
        PartDefinition p_torso = p_post.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(75, 0).mirror(false).addBox(-4.5F, -11F, -2.5F, 9F, 12F, 5F)
                        .texOffs(85, 52).mirror(false).addBox(-4.8F, -8.5F, -2.8F, 9.6F, 1F, 5.6F)
                        .texOffs(0, 61).mirror(false).addBox(-4.8F, -2.5F, -2.8F, 9.6F, 1F, 5.6F)
                        .texOffs(80, 82).mirror(false).addBox(-4F, -7.5F, -2.7F, 2.5F, 3F, 0.3F)
                        .texOffs(0, 76).mirror(false).addBox(-2.5F, -12F, -1.5F, 5F, 1.2F, 3F)
                        .texOffs(23, 41).mirror(false).addBox(-4.75F, -7.2F, -1.85F, 9.5F, 4.4F, 3.7F)
                        .texOffs(106, 41).mirror(false).addBox(-4F, -7.2F, 0F, 8F, 4.4F, 2.75F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        PartDefinition p_skirt = p_torso.addOrReplaceChild("skirt", CubeListBuilder.create()
                        .texOffs(52, 41).mirror(false).addBox(-4.2F, 0F, -2.3F, 8.4F, 3.2F, 4.6F),
                PartPose.offsetAndRotation(0F, 1F, 0F, 0F, 0F, 0F));
        p_skirt.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(89, 82).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.176F, 0.6F)
                        .texOffs(89, 92).mirror(false).addBox(-0.319F, 1.836F, -0.192F, 0.638F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(0F, -0.4F, 2.2F, 0.22F, 0F, 0F));
        p_skirt.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(96, 82).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.496F, 0.6F)
                        .texOffs(94, 92).mirror(false).addBox(-0.319F, 2.106F, -0.192F, 0.638F, 1.794F, 0.384F),
                PartPose.offsetAndRotation(1.368F, -0.4F, 2.067F, 0.22F, 0.349F, 0F));
        p_skirt.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(103, 82).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.816F, 0.6F)
                        .texOffs(110, 82).mirror(false).addBox(-0.319F, 2.376F, -0.192F, 0.638F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(2.571F, -0.4F, 1.685F, 0.22F, 0.698F, 0F));
        p_skirt.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(17, 76).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 3.136F, 0.6F)
                        .texOffs(115, 82).mirror(false).addBox(-0.319F, 2.646F, -0.192F, 0.638F, 2.254F, 0.384F),
                PartPose.offsetAndRotation(3.464F, -0.4F, 1.1F, 0.22F, 1.047F, 0F));
        p_skirt.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(120, 82).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.176F, 0.6F)
                        .texOffs(99, 92).mirror(false).addBox(-0.319F, 1.836F, -0.192F, 0.638F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(3.939F, -0.4F, 0.382F, 0.22F, 1.396F, 0F));
        p_skirt.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(0, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.496F, 0.6F)
                        .texOffs(104, 92).mirror(false).addBox(-0.319F, 2.106F, -0.192F, 0.638F, 1.794F, 0.384F),
                PartPose.offsetAndRotation(3.939F, -0.4F, -0.382F, 0.22F, 1.745F, 0F));
        p_skirt.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(7, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.816F, 0.6F)
                        .texOffs(14, 87).mirror(false).addBox(-0.319F, 2.376F, -0.192F, 0.638F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(3.464F, -0.4F, -1.1F, 0.22F, 2.094F, 0F));
        p_skirt.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(24, 76).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 3.136F, 0.6F)
                        .texOffs(19, 87).mirror(false).addBox(-0.319F, 2.646F, -0.192F, 0.638F, 2.254F, 0.384F),
                PartPose.offsetAndRotation(2.571F, -0.4F, -1.685F, 0.22F, 2.443F, 0F));
        p_skirt.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(24, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.176F, 0.6F)
                        .texOffs(109, 92).mirror(false).addBox(-0.319F, 1.836F, -0.192F, 0.638F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(1.368F, -0.4F, -2.067F, 0.22F, 2.793F, 0F));
        p_skirt.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(31, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.496F, 0.6F)
                        .texOffs(114, 92).mirror(false).addBox(-0.319F, 2.106F, -0.192F, 0.638F, 1.794F, 0.384F),
                PartPose.offsetAndRotation(0F, -0.4F, -2.2F, 0.22F, 3.142F, 0F));
        p_skirt.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(38, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.816F, 0.6F)
                        .texOffs(45, 87).mirror(false).addBox(-0.319F, 2.376F, -0.192F, 0.638F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(-1.368F, -0.4F, -2.067F, 0.22F, 3.491F, 0F));
        p_skirt.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(31, 76).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 3.136F, 0.6F)
                        .texOffs(50, 87).mirror(false).addBox(-0.319F, 2.646F, -0.192F, 0.638F, 2.254F, 0.384F),
                PartPose.offsetAndRotation(-2.571F, -0.4F, -1.685F, 0.22F, 3.84F, 0F));
        p_skirt.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(55, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.176F, 0.6F)
                        .texOffs(119, 92).mirror(false).addBox(-0.319F, 1.836F, -0.192F, 0.638F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(-3.464F, -0.4F, -1.1F, 0.22F, 4.189F, 0F));
        p_skirt.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(62, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.496F, 0.6F)
                        .texOffs(124, 92).mirror(false).addBox(-0.319F, 2.106F, -0.192F, 0.638F, 1.794F, 0.384F),
                PartPose.offsetAndRotation(-3.939F, -0.4F, -0.382F, 0.22F, 4.538F, 0F));
        p_skirt.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(69, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.816F, 0.6F)
                        .texOffs(76, 87).mirror(false).addBox(-0.319F, 2.376F, -0.192F, 0.638F, 2.024F, 0.384F),
                PartPose.offsetAndRotation(-3.939F, -0.4F, 0.382F, 0.22F, 4.887F, 0F));
        p_skirt.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(38, 76).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 3.136F, 0.6F)
                        .texOffs(81, 87).mirror(false).addBox(-0.319F, 2.646F, -0.192F, 0.638F, 2.254F, 0.384F),
                PartPose.offsetAndRotation(-3.464F, -0.4F, 1.1F, 0.22F, 5.236F, 0F));
        p_skirt.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(86, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.176F, 0.6F)
                        .texOffs(0, 97).mirror(false).addBox(-0.319F, 1.836F, -0.192F, 0.638F, 1.564F, 0.384F),
                PartPose.offsetAndRotation(-2.571F, -0.4F, 1.685F, 0.22F, 5.585F, 0F));
        p_skirt.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(93, 87).mirror(false).addBox(-0.55F, 0F, -0.3F, 1.1F, 2.496F, 0.6F)
                        .texOffs(5, 97).mirror(false).addBox(-0.319F, 2.106F, -0.192F, 0.638F, 1.794F, 0.384F),
                PartPose.offsetAndRotation(-1.368F, -0.4F, 2.067F, 0.22F, 5.934F, 0F));
        PartDefinition p_head = p_torso.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 26).mirror(false).addBox(-3.5F, -7F, -3.5F, 7F, 7F, 7F)
                        .texOffs(33, 61).mirror(false).addBox(-2.3F, -0.9F, -2.3F, 4.6F, 1F, 4.6F)
                        .texOffs(54, 61).mirror(false).addBox(-2F, -8F, -2F, 4F, 1.2F, 4F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(10, 97).mirror(false).addBox(-0.45F, -1.536F, -0.25F, 0.9F, 1.536F, 0.5F)
                        .texOffs(15, 97).mirror(false).addBox(-0.261F, -2.4F, -0.16F, 0.522F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(0F, -6.8F, 1.6F, -0.35F, 0F, 0F));
        p_head.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(20, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(34, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(0F, -0.6F, 2.2F, 0.6F, 0F, 0F));
        p_head.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(100, 87).mirror(false).addBox(-0.45F, -2.304F, -0.25F, 0.9F, 2.304F, 0.5F)
                        .texOffs(25, 97).mirror(false).addBox(-0.261F, -3.6F, -0.16F, 0.522F, 1.656F, 0.32F),
                PartPose.offsetAndRotation(0.8F, -6.8F, 1.386F, -0.35F, 0.524F, 0F));
        p_head.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(30, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(39, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(1.1F, -0.6F, 1.905F, 0.6F, 0.524F, 0F));
        p_head.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(35, 97).mirror(false).addBox(-0.45F, -1.92F, -0.25F, 0.9F, 1.92F, 0.5F)
                        .texOffs(40, 97).mirror(false).addBox(-0.261F, -3F, -0.16F, 0.522F, 1.38F, 0.32F),
                PartPose.offsetAndRotation(1.386F, -6.8F, 0.8F, -0.35F, 1.047F, 0F));
        p_head.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(45, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(44, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(1.905F, -0.6F, 1.1F, 0.6F, 1.047F, 0F));
        p_head.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(50, 97).mirror(false).addBox(-0.45F, -1.536F, -0.25F, 0.9F, 1.536F, 0.5F)
                        .texOffs(55, 97).mirror(false).addBox(-0.261F, -2.4F, -0.16F, 0.522F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(1.6F, -6.8F, 0F, -0.35F, 1.571F, 0F));
        p_head.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(60, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(49, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(2.2F, -0.6F, 0F, 0.6F, 1.571F, 0F));
        p_head.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(105, 87).mirror(false).addBox(-0.45F, -2.304F, -0.25F, 0.9F, 2.304F, 0.5F)
                        .texOffs(65, 97).mirror(false).addBox(-0.261F, -3.6F, -0.16F, 0.522F, 1.656F, 0.32F),
                PartPose.offsetAndRotation(1.386F, -6.8F, -0.8F, -0.35F, 2.094F, 0F));
        p_head.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(70, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(54, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(1.905F, -0.6F, -1.1F, 0.6F, 2.094F, 0F));
        p_head.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(75, 97).mirror(false).addBox(-0.45F, -1.92F, -0.25F, 0.9F, 1.92F, 0.5F)
                        .texOffs(80, 97).mirror(false).addBox(-0.261F, -3F, -0.16F, 0.522F, 1.38F, 0.32F),
                PartPose.offsetAndRotation(0.8F, -6.8F, -1.386F, -0.35F, 2.618F, 0F));
        p_head.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(85, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(59, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(1.1F, -0.6F, -1.905F, 0.6F, 2.618F, 0F));
        p_head.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(90, 97).mirror(false).addBox(-0.45F, -1.536F, -0.25F, 0.9F, 1.536F, 0.5F)
                        .texOffs(95, 97).mirror(false).addBox(-0.261F, -2.4F, -0.16F, 0.522F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(0F, -6.8F, -1.6F, -0.35F, 3.142F, 0F));
        p_head.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(100, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(64, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(0F, -0.6F, -2.2F, 0.6F, 3.142F, 0F));
        p_head.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(110, 87).mirror(false).addBox(-0.45F, -2.304F, -0.25F, 0.9F, 2.304F, 0.5F)
                        .texOffs(105, 97).mirror(false).addBox(-0.261F, -3.6F, -0.16F, 0.522F, 1.656F, 0.32F),
                PartPose.offsetAndRotation(-0.8F, -6.8F, -1.386F, -0.35F, 3.665F, 0F));
        p_head.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(110, 97).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(69, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(-1.1F, -0.6F, -1.905F, 0.6F, 3.665F, 0F));
        p_head.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(115, 97).mirror(false).addBox(-0.45F, -1.92F, -0.25F, 0.9F, 1.92F, 0.5F)
                        .texOffs(120, 97).mirror(false).addBox(-0.261F, -3F, -0.16F, 0.522F, 1.38F, 0.32F),
                PartPose.offsetAndRotation(-1.386F, -6.8F, -0.8F, -0.35F, 4.189F, 0F));
        p_head.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(0, 101).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(74, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(-1.905F, -0.6F, -1.1F, 0.6F, 4.189F, 0F));
        p_head.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(5, 101).mirror(false).addBox(-0.45F, -1.536F, -0.25F, 0.9F, 1.536F, 0.5F)
                        .texOffs(10, 101).mirror(false).addBox(-0.261F, -2.4F, -0.16F, 0.522F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(-1.6F, -6.8F, 0F, -0.35F, 4.712F, 0F));
        p_head.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(15, 101).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(79, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(-2.2F, -0.6F, 0F, 0.6F, 4.712F, 0F));
        p_head.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(115, 87).mirror(false).addBox(-0.45F, -2.304F, -0.25F, 0.9F, 2.304F, 0.5F)
                        .texOffs(20, 101).mirror(false).addBox(-0.261F, -3.6F, -0.16F, 0.522F, 1.656F, 0.32F),
                PartPose.offsetAndRotation(-1.386F, -6.8F, 0.8F, -0.35F, 5.236F, 0F));
        p_head.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(25, 101).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(84, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(-1.905F, -0.6F, 1.1F, 0.6F, 5.236F, 0F));
        p_head.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(30, 101).mirror(false).addBox(-0.45F, -1.92F, -0.25F, 0.9F, 1.92F, 0.5F)
                        .texOffs(35, 101).mirror(false).addBox(-0.261F, -3F, -0.16F, 0.522F, 1.38F, 0.32F),
                PartPose.offsetAndRotation(-0.8F, -6.8F, 1.386F, -0.35F, 5.76F, 0F));
        p_head.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(40, 101).mirror(false).addBox(-0.4F, 0F, -0.25F, 0.8F, 1.152F, 0.5F)
                        .texOffs(89, 109).mirror(false).addBox(-0.232F, 0.972F, -0.16F, 0.464F, 0.828F, 0.32F),
                PartPose.offsetAndRotation(-1.1F, -0.6F, 1.905F, 0.6F, 5.76F, 0F));
        p_head.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(45, 76).mirror(false).addBox(-0.9F, -1.8F, -0.9F, 1.8F, 2.2F, 1.8F),
                PartPose.offsetAndRotation(3.2F, -6.6F, 0F, 0F, 0F, 0.7F));
        p_head.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(54, 76).mirror(false).addBox(-0.9F, -1.8F, -0.9F, 1.8F, 2.2F, 1.8F),
                PartPose.offsetAndRotation(-3.2F, -6.6F, 0F, 0F, 0F, -0.7F));
        p_head.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(45, 101).mirror(false).addBox(-0.6F, -0.7F, -0.6F, 1.2F, 1.6F, 0.8F),
                PartPose.offsetAndRotation(0F, -3F, -3.5F, 0.1F, 0F, 0F));
        PartDefinition p_arms = p_torso.addOrReplaceChild("arms", CubeListBuilder.create()
                        .texOffs(0, 92).mirror(false).addBox(-10F, -0.75F, -0.75F, 20F, 1.5F, 1.5F),
                PartPose.offsetAndRotation(0F, -9F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_arms.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 52).mirror(false).addBox(0F, -1.8F, -1.8F, 5.5F, 3.6F, 3.6F)
                        .texOffs(21, 52).mirror(false).addBox(4.2F, -2F, -2F, 1F, 4F, 4F)
                        .texOffs(71, 61).mirror(false).addBox(5.5F, -1.3F, -1.3F, 1.5F, 2.6F, 2.6F),
                PartPose.offsetAndRotation(4.5F, 0F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(94, 109).mirror(false).addBox(0F, -1.4F, -0.4F, 2.8F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(5.4F, 0F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(103, 109).mirror(false).addBox(0F, -1.4F, -0.4F, 3.1F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(5.4F, 0F, 0F, 1.047F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(114, 109).mirror(false).addBox(0F, -1.4F, -0.4F, 2.8F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(5.4F, 0F, 0F, 2.094F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(0, 113).mirror(false).addBox(0F, -1.4F, -0.4F, 3.1F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(5.4F, 0F, 0F, 3.141F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(11, 113).mirror(false).addBox(0F, -1.4F, -0.4F, 2.8F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(5.4F, 0F, 0F, 4.188F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(20, 113).mirror(false).addBox(0F, -1.4F, -0.4F, 3.1F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(5.4F, 0F, 0F, 5.235F, 0F, 0F));
        p_left_arm.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(52, 101).mirror(false).addBox(-0.9F, -1F, -0.2F, 1.8F, 2F, 0.4F),
                PartPose.offsetAndRotation(2.4F, 0F, -1.8F, 0F, 0F, 0.3F));
        PartDefinition p_right_arm = p_arms.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(32, 52).mirror().addBox(-5.5F, -1.8F, -1.8F, 5.5F, 3.6F, 3.6F)
                        .texOffs(53, 52).mirror().addBox(-5.2F, -2F, -2F, 1F, 4F, 4F)
                        .texOffs(82, 61).mirror().addBox(-7F, -1.3F, -1.3F, 1.5F, 2.6F, 2.6F),
                PartPose.offsetAndRotation(-4.5F, 0F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(31, 113).mirror(false).addBox(-2.8F, -1.4F, -0.4F, 2.8F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(-5.4F, 0F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(40, 113).mirror(false).addBox(-3.1F, -1.4F, -0.4F, 3.1F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(-5.4F, 0F, 0F, 1.047F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(51, 113).mirror(false).addBox(-2.8F, -1.4F, -0.4F, 2.8F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(-5.4F, 0F, 0F, 2.094F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(60, 113).mirror(false).addBox(-3.1F, -1.4F, -0.4F, 3.1F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(-5.4F, 0F, 0F, 3.141F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(71, 113).mirror(false).addBox(-2.8F, -1.4F, -0.4F, 2.8F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(-5.4F, 0F, 0F, 4.188F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(80, 113).mirror(false).addBox(-3.1F, -1.4F, -0.4F, 3.1F, 0.7F, 0.8F),
                PartPose.offsetAndRotation(-5.4F, 0F, 0F, 5.235F, 0F, 0F));
        p_right_arm.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(59, 101).mirror(false).addBox(-0.9F, -1F, -0.2F, 1.8F, 2F, 0.4F),
                PartPose.offsetAndRotation(-2.4F, 0F, -1.8F, 0F, 0F, 0.3F));
        p_torso.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(66, 101).mirror(false).addBox(-0.4F, -1.28F, -0.25F, 0.8F, 1.28F, 0.5F)
                        .texOffs(91, 113).mirror(false).addBox(-0.232F, -2F, -0.16F, 0.464F, 0.92F, 0.32F),
                PartPose.offsetAndRotation(0F, -11F, 1.5F, -0.5F, 0F, 0F));
        p_torso.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(71, 101).mirror(false).addBox(-0.4F, -1.536F, -0.25F, 0.8F, 1.536F, 0.5F)
                        .texOffs(76, 101).mirror(false).addBox(-0.232F, -2.4F, -0.16F, 0.464F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(1.1F, -11F, 1.299F, -0.5F, 0.524F, 0F));
        p_torso.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(81, 101).mirror(false).addBox(-0.4F, -1.792F, -0.25F, 0.8F, 1.792F, 0.5F)
                        .texOffs(86, 101).mirror(false).addBox(-0.232F, -2.8F, -0.16F, 0.464F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(1.905F, -11F, 0.75F, -0.5F, 1.047F, 0F));
        p_torso.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(91, 101).mirror(false).addBox(-0.4F, -1.28F, -0.25F, 0.8F, 1.28F, 0.5F)
                        .texOffs(96, 113).mirror(false).addBox(-0.232F, -2F, -0.16F, 0.464F, 0.92F, 0.32F),
                PartPose.offsetAndRotation(2.2F, -11F, 0F, -0.5F, 1.571F, 0F));
        p_torso.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(96, 101).mirror(false).addBox(-0.4F, -1.536F, -0.25F, 0.8F, 1.536F, 0.5F)
                        .texOffs(101, 101).mirror(false).addBox(-0.232F, -2.4F, -0.16F, 0.464F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(1.905F, -11F, -0.75F, -0.5F, 2.094F, 0F));
        p_torso.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(106, 101).mirror(false).addBox(-0.4F, -1.792F, -0.25F, 0.8F, 1.792F, 0.5F)
                        .texOffs(111, 101).mirror(false).addBox(-0.232F, -2.8F, -0.16F, 0.464F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(1.1F, -11F, -1.299F, -0.5F, 2.618F, 0F));
        p_torso.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(116, 101).mirror(false).addBox(-0.4F, -1.28F, -0.25F, 0.8F, 1.28F, 0.5F)
                        .texOffs(101, 113).mirror(false).addBox(-0.232F, -2F, -0.16F, 0.464F, 0.92F, 0.32F),
                PartPose.offsetAndRotation(0F, -11F, -1.5F, -0.5F, 3.142F, 0F));
        p_torso.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(121, 101).mirror(false).addBox(-0.4F, -1.536F, -0.25F, 0.8F, 1.536F, 0.5F)
                        .texOffs(0, 105).mirror(false).addBox(-0.232F, -2.4F, -0.16F, 0.464F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(-1.1F, -11F, -1.299F, -0.5F, 3.665F, 0F));
        p_torso.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(5, 105).mirror(false).addBox(-0.4F, -1.792F, -0.25F, 0.8F, 1.792F, 0.5F)
                        .texOffs(10, 105).mirror(false).addBox(-0.232F, -2.8F, -0.16F, 0.464F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(-1.905F, -11F, -0.75F, -0.5F, 4.189F, 0F));
        p_torso.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(15, 105).mirror(false).addBox(-0.4F, -1.28F, -0.25F, 0.8F, 1.28F, 0.5F)
                        .texOffs(106, 113).mirror(false).addBox(-0.232F, -2F, -0.16F, 0.464F, 0.92F, 0.32F),
                PartPose.offsetAndRotation(-2.2F, -11F, 0F, -0.5F, 4.712F, 0F));
        p_torso.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(20, 105).mirror(false).addBox(-0.4F, -1.536F, -0.25F, 0.8F, 1.536F, 0.5F)
                        .texOffs(25, 105).mirror(false).addBox(-0.232F, -2.4F, -0.16F, 0.464F, 1.104F, 0.32F),
                PartPose.offsetAndRotation(-1.905F, -11F, 0.75F, -0.5F, 5.236F, 0F));
        p_torso.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(30, 105).mirror(false).addBox(-0.4F, -1.792F, -0.25F, 0.8F, 1.792F, 0.5F)
                        .texOffs(35, 105).mirror(false).addBox(-0.232F, -2.8F, -0.16F, 0.464F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(-1.1F, -11F, 1.299F, -0.5F, 5.76F, 0F));
        p_torso.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(40, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(111, 113).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(-3.9F, -6.6F, -2.2F, -0.7F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(45, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(116, 113).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(-3.9F, -5.9F, -2.2F, -0.7F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(50, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(121, 113).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(-3.9F, -5.2F, -2.2F, -0.7F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(55, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(0, 116).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(4.2F, -4.4F, -2.2F, -0.7F, 0F, -0.6F));
        p_torso.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(60, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(5, 116).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(4.2F, -3.7F, -2.2F, -0.7F, 0F, -0.6F));
        p_torso.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(65, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(10, 116).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(4.2F, -3F, -2.2F, -0.7F, 0F, -0.6F));
        p_torso.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(70, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(15, 116).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(3.2F, 0.2F, -2.2F, -0.7F, 0F, -0.6F));
        p_torso.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(75, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(20, 116).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(3.2F, 0.9F, -2.2F, -0.7F, 0F, -0.6F));
        p_torso.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(80, 105).mirror(false).addBox(-0.25F, 0F, -0.2F, 0.5F, 1.152F, 0.4F)
                        .texOffs(25, 116).mirror(false).addBox(-0.145F, 0.972F, -0.128F, 0.29F, 0.828F, 0.256F),
                PartPose.offsetAndRotation(3.2F, 1.6F, -2.2F, -0.7F, 0F, -0.6F));
        p_torso.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(85, 105).mirror(false).addBox(-0.3F, 0F, -0.25F, 0.6F, 1.792F, 0.5F)
                        .texOffs(90, 105).mirror(false).addBox(-0.174F, 1.512F, -0.16F, 0.348F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(2F, -8F, -3F, 0.05F, 0F, -0.2F));
        p_torso.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(95, 105).mirror(false).addBox(-0.3F, 0F, -0.25F, 0.6F, 1.792F, 0.5F)
                        .texOffs(100, 105).mirror(false).addBox(-0.174F, 1.512F, -0.16F, 0.348F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(2F, -2F, -3F, 0.05F, 0F, -0.2F));
        p_torso.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(105, 105).mirror(false).addBox(-0.3F, 0F, -0.25F, 0.6F, 1.792F, 0.5F)
                        .texOffs(110, 105).mirror(false).addBox(-0.174F, 1.512F, -0.16F, 0.348F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(3.8F, -8F, -3F, 0.05F, 0F, 0.16F));
        p_torso.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(115, 105).mirror(false).addBox(-0.3F, 0F, -0.25F, 0.6F, 1.792F, 0.5F)
                        .texOffs(120, 105).mirror(false).addBox(-0.174F, 1.512F, -0.16F, 0.348F, 1.288F, 0.32F),
                PartPose.offsetAndRotation(3.8F, -2F, -3F, 0.05F, 0F, 0.16F));
        p_torso.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(0, 109).mirror(false).addBox(-0.9F, -0.8F, -0.5F, 1.8F, 1.6F, 1F),
                PartPose.offsetAndRotation(3F, -8F, -3F, 0F, 0F, 0.4F));
        p_torso.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(7, 109).mirror(false).addBox(-0.9F, -0.8F, -0.5F, 1.8F, 1.6F, 1F),
                PartPose.offsetAndRotation(3F, -2F, -3F, 0F, 0F, -0.3F));
        PartDefinition p_collar = p_post.addOrReplaceChild("collar", CubeListBuilder.create()
                        .texOffs(81, 41).mirror(false).addBox(-2.7F, -1.5F, -2.7F, 5.4F, 3F, 5.4F),
                PartPose.offsetAndRotation(0F, -20F, 0F, 0F, 0F, 0F));
        PartDefinition p_swing = p_collar.addOrReplaceChild("swing", CubeListBuilder.create()
                        .texOffs(45, 92).mirror(false).addBox(-15F, -1F, -1F, 13F, 2F, 2F)
                        .texOffs(93, 61).mirror(false).addBox(-9F, -1.3F, -1.3F, 1F, 2.6F, 2.6F)
                        .texOffs(102, 61).mirror(false).addBox(-13F, -1.25F, -1.25F, 1.6F, 2.5F, 2.5F)
                        .texOffs(113, 61).mirror(false).addBox(-5F, -1.25F, -1.25F, 1.6F, 2.5F, 2.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_club = p_swing.addOrReplaceChild("club", CubeListBuilder.create()
                        .texOffs(80, 26).mirror(false).addBox(-5F, -2.5F, -2.5F, 5F, 5F, 5F)
                        .texOffs(29, 26).mirror(false).addBox(-2.8F, -2.8F, -2.8F, 1F, 5.6F, 5.6F)
                        .texOffs(101, 26).mirror(false).addBox(-5.4F, -2.7F, -2F, 4.6F, 5.4F, 4F)
                        .texOffs(0, 41).mirror(false).addBox(-5.4F, -2F, -2.7F, 4.6F, 4F, 5.4F),
                PartPose.offsetAndRotation(-15F, 0F, 0F, 0F, 0F, 0F));
        p_club.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(30, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, 0F, 2.6F, 0F, 0F, 0F));
        p_club.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(35, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, 1.838F, 1.838F, -0.785F, 0F, 0F));
        p_club.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(40, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, 2.6F, 0F, -1.571F, 0F, 0F));
        p_club.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(45, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, 1.838F, -1.838F, -2.356F, 0F, 0F));
        p_club.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(50, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, 0F, -2.6F, -3.142F, 0F, 0F));
        p_club.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(55, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, -1.838F, -1.838F, -3.927F, 0F, 0F));
        p_club.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(60, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, -2.6F, 0F, -4.712F, 0F, 0F));
        p_club.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(65, 116).mirror(false).addBox(-1.6F, -0.35F, -0.2F, 0.7F, 0.7F, 0.6F),
                PartPose.offsetAndRotation(-2.4F, -1.838F, 1.838F, -5.498F, 0F, 0F));
        PartDefinition p_board = p_swing.addOrReplaceChild("board", CubeListBuilder.create()
                        .texOffs(76, 92).mirror(false).addBox(0F, -1F, -1F, 4F, 2F, 2F)
                        .texOffs(52, 0).mirror(false).addBox(4F, -4.5F, -4.5F, 1.5F, 9F, 9F)
                        .texOffs(0, 69).mirror(false).addBox(3.6F, -1.5F, -1.5F, 0.5F, 3F, 3F),
                PartPose.offsetAndRotation(2.5F, 0F, 0F, 0F, 0F, 0F));
        p_board.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(63, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, 0F, 4.7F, 0F, 0F, 0F));
        p_board.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(70, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, 3.323F, 3.323F, -0.785F, 0F, 0F));
        p_board.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(77, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, 4.7F, 0F, -1.571F, 0F, 0F));
        p_board.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(84, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, 3.323F, -3.323F, -2.356F, 0F, 0F));
        p_board.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(91, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, 0F, -4.7F, -3.142F, 0F, 0F));
        p_board.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(98, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, -3.323F, -3.323F, -3.927F, 0F, 0F));
        p_board.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(105, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, -4.7F, 0F, -4.712F, 0F, 0F));
        p_board.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(112, 76).mirror(false).addBox(-0.9F, -2F, -0.35F, 1.9F, 4F, 0.7F),
                PartPose.offsetAndRotation(4.7F, -3.323F, 3.323F, -5.498F, 0F, 0F));
        p_collar.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(70, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, 0F, 0F, 0F));
        p_collar.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(75, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(1.838F, 0F, 1.838F, 0F, 0.785F, 0F));
        p_collar.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(80, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(2.6F, 0F, 0F, 0F, 1.571F, 0F));
        p_collar.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(85, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(1.838F, 0F, -1.838F, 0F, 2.356F, 0F));
        p_collar.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(90, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, -2.6F, 0F, 3.142F, 0F));
        p_collar.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(95, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(-1.838F, 0F, -1.838F, 0F, 3.927F, 0F));
        p_collar.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(100, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(-2.6F, 0F, 0F, 0F, 4.712F, 0F));
        p_collar.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(105, 116).mirror(false).addBox(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 0.7F),
                PartPose.offsetAndRotation(-1.838F, 0F, 1.838F, 0F, 5.498F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(TrainingDummyEntity e, float limbSwing, float limbAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        boolean sparring = e.isSparring();
        arms.visible = !sparring;
        collar.visible = sparring;

        float partial = Mth.clamp(ageInTicks - e.tickCount, 0F, 1F);
        float seed = (e.getId() % 17) * 0.7F;

        // wind
        float px = 0.014F * Mth.sin(ageInTicks * 0.05F + seed);
        float pz = 0.02F * Mth.sin(ageInTicks * 0.037F + seed * 1.3F);
        float sleeve = 0.06F * Mth.sin(ageInTicks * 0.08F + seed);

        // hit wobble: a damped spring, tipping the post away from the blow
        float hitAge = e.tickCount + partial - e.hitTick();
        if (e.hitTick() > 0 && hitAge >= 0 && hitAge < 60) {
            float amp = e.hitPower() * (float) Math.exp(-hitAge / 9.0) * Mth.cos(hitAge * 0.75F);
            float lag = e.hitPower() * (float) Math.exp(-hitAge / 11.0) * Mth.sin(hitAge * 0.75F);
            double a = Math.toRadians(e.hitAngle());
            double yaw = Math.toRadians(e.yBodyRot);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);         // entity forward
            double lx = Math.cos(yaw), lz = Math.sin(yaw);          // entity left (model +x)
            double wx = Math.cos(a), wz = Math.sin(a);              // world push direction
            float dx = (float) (wx * lx + wz * lz);
            float dz = (float) -(wx * fx + wz * fz);
            pz += -amp * dz;
            px += amp * dx;
            head.xRot += lag * dz * 0.9F;
            head.zRot += -lag * dx * 0.9F;
            sleeve += lag * 1.6F;
        }
        post.xRot += pz;
        post.zRot += px;
        lArm.zRot = 0.18F + sleeve;
        rArm.zRot = -0.18F - sleeve;
        lArm.xRot = 0.05F * Mth.sin(ageInTicks * 0.06F + seed);
        rArm.xRot = -0.05F * Mth.sin(ageInTicks * 0.06F + seed);

        if (sparring) {
            animateSwing(e, partial);
        }

        if (e.deathTime > 0) {
            float k = Math.min(1F, (e.deathTime + partial) / 14F);
            post.xRot = -k * k * 1.45F;
            head.xRot = k * 0.4F;
        }
    }

    private void animateSwing(TrainingDummyEntity e, float partial) {
        int phase = e.swingPhase();
        float t = e.tickCount + partial - e.swingStart();
        float rot = 0F, lean = 0F, twist = 0F, clubTilt = 0F;
        switch (phase) {
            case TrainingDummyEntity.SWING_WINDUP -> {
                float k = Mth.clamp(t / TrainingRules.SWING_WINDUP_TICKS, 0F, 1F);
                float ease = 1F - (1F - k) * (1F - k);
                rot = 1.15F * ease;                             // club draws back behind the dummy
                twist = 0.18F * ease;
                lean = 0.06F * ease;                            // leans back, a readable tell
                clubTilt = 0.25F * ease;
                rot += 0.03F * Mth.sin(t * 2.2F) * k;           // creaking shiver at full draw
            }
            case TrainingDummyEntity.SWING_STRIKE -> {
                float k = Mth.clamp(t / TrainingRules.SWING_STRIKE_TICKS, 0F, 1F);
                rot = Mth.lerp(k * k * (3 - 2 * k), 1.15F, -2.5F);   // sweeps through the front
                twist = Mth.lerp(k, 0.18F, -0.22F);
                lean = Mth.lerp(k, 0.06F, -0.1F);
                clubTilt = Mth.lerp(k, 0.25F, -0.15F);
            }
            case TrainingDummyEntity.SWING_RECOVER -> {
                float k = Mth.clamp(t / TrainingRules.SWING_RECOVER_TICKS, 0F, 1F);
                float ease = k * k * (3 - 2 * k);
                rot = Mth.lerp(ease, -2.5F, 0F) + 0.12F * Mth.sin(k * Mth.PI);   // drifts home past rest
                twist = Mth.lerp(ease, -0.22F, 0F);
                lean = Mth.lerp(ease, -0.1F, 0F);
                clubTilt = Mth.lerp(ease, -0.15F, 0F);
            }
            default -> rot = 0.05F * Mth.sin((e.tickCount + partial) * 0.04F);
        }
        swing.yRot = rot;
        club.zRot = clubTilt;
        post.yRot += twist;
        post.xRot += lean;
    }
}
