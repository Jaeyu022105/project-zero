package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.SnapjawEntity;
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
 * Snapjaw (DESIGN-DOCUMENT §22f), built in {@code tools/mobs/plants.py}. Hidden, it is a round leafy bush with
 * its jaws shut and only its leaves stirring. Revealed, it rises on its stalk and the upper jaw hangs open,
 * breathing; it gapes wide and rears back before a bite, then snaps shut as it lunges.
 */
public class SnapjawModel extends HierarchicalModel<SnapjawEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("snapjaw"), "main");

    final ModelPart root, base, stalk, lower, upper;
    final ModelPart[] leaves = new ModelPart[4];

    public SnapjawModel(ModelPart root) {
        this.root = root;
        base = root.getChild("base");
        stalk = base.getChild("stalk");
        lower = stalk.getChild("lower_jaw");
        upper = lower.getChild("upper_jaw");
        for (int i = 0; i < leaves.length; i++) {
            leaves[i] = upper.getChild("leaf_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 123).mirror(false).addBox(-3.6F, -2.4F, -1.62F, 7.2F, 2.4F, 3.24F)
                        .texOffs(86, 77).mirror(false).addBox(-1.62F, -2.4F, -3.6F, 3.24F, 2.4F, 7.2F)
                        .texOffs(0, 113).mirror(false).addBox(-2.736F, -2.4F, -2.736F, 5.472F, 2.4F, 5.472F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_base.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(70, 153).mirror(false).addBox(-0.468F, 0F, -0.2F, 0.936F, 1.824F, 0.5F),
                PartPose.offsetAndRotation(0F, -2.112F, 3.492F, 0F, 0F, 0F));
        p_base.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(75, 153).mirror(false).addBox(-0.468F, 0F, -0.2F, 0.936F, 1.824F, 0.5F),
                PartPose.offsetAndRotation(2.73F, -2.112F, 2.177F, 0F, 0.898F, 0F));
        p_base.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(80, 153).mirror(false).addBox(-0.468F, 0F, -0.2F, 0.936F, 1.824F, 0.5F),
                PartPose.offsetAndRotation(3.404F, -2.112F, -0.777F, 0F, 1.795F, 0F));
        p_base.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(85, 153).mirror(false).addBox(-0.468F, 0F, -0.2F, 0.936F, 1.824F, 0.5F),
                PartPose.offsetAndRotation(1.515F, -2.112F, -3.146F, 0F, 2.693F, 0F));
        p_base.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(90, 153).mirror(false).addBox(-0.468F, 0F, -0.2F, 0.936F, 1.824F, 0.5F),
                PartPose.offsetAndRotation(-1.515F, -2.112F, -3.146F, 0F, 3.59F, 0F));
        p_base.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(95, 153).mirror(false).addBox(-0.468F, 0F, -0.2F, 0.936F, 1.824F, 0.5F),
                PartPose.offsetAndRotation(-3.404F, -2.112F, -0.777F, 0F, 4.488F, 0F));
        p_base.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(100, 153).mirror(false).addBox(-0.468F, 0F, -0.2F, 0.936F, 1.824F, 0.5F),
                PartPose.offsetAndRotation(-2.73F, -2.112F, 2.177F, 0F, 5.386F, 0F));
        PartDefinition p_root_0 = p_base.addOrReplaceChild("root_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.6F, 0F, 0F, 0.3F, 0F));
        PartDefinition p_d7 = p_root_0.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(50, 123).mirror(false).addBox(-1F, -1F, -0.3F, 2F, 2F, 3.5F)
                        .texOffs(110, 131).mirror(false).addBox(-0.56F, -1.24F, 0F, 0.8F, 0.6F, 2.72F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.1F, 0F, 0F));
        PartDefinition p_d8 = p_d7.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(63, 123).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.3F)
                        .texOffs(119, 131).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.55F),
                PartPose.offsetAndRotation(0F, 0.05F, 3.2F, -0.35F, 0.25F, 0F));
        p_d8.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(0, 138).mirror(false).addBox(-0.45F, -0.45F, -0.3F, 0.9F, 0.9F, 2.5F)
                        .texOffs(105, 153).mirror(false).addBox(-0.252F, -0.558F, 0F, 0.36F, 0.27F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 3F, 0.28F, -0.25F, 0F));
        PartDefinition p_d10 = p_root_0.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(26, 131).mirror(false).addBox(-0.65F, -0.65F, -0.3F, 1.3F, 1.3F, 2.7F)
                        .texOffs(9, 138).mirror(false).addBox(-0.364F, -0.806F, 0F, 0.52F, 0.39F, 2.04F),
                PartPose.offsetAndRotation(0.6F, 0.6F, 2.4F, -0.05F, 0.75F, 0F));
        p_d10.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(18, 138).mirror(false).addBox(-0.4F, -0.4F, -0.3F, 0.8F, 0.8F, 2.5F)
                        .texOffs(112, 153).mirror(false).addBox(-0.224F, -0.496F, 0F, 0.32F, 0.24F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.35F, 0.25F, 0F));
        PartDefinition p_root_1 = p_base.addOrReplaceChild("root_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.6F, 0F, 0F, 1.9F, 0F));
        PartDefinition p_d12 = p_root_1.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(76, 123).mirror(false).addBox(-1F, -1F, -0.3F, 2F, 2F, 3.5F)
                        .texOffs(27, 138).mirror(false).addBox(-0.56F, -1.24F, 0F, 0.8F, 0.6F, 2.72F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.1F, 0F, 0F));
        PartDefinition p_d13 = p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(89, 123).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.3F)
                        .texOffs(36, 138).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.55F),
                PartPose.offsetAndRotation(0F, 0.05F, 3.2F, -0.35F, 0.25F, 0F));
        p_d13.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(45, 138).mirror(false).addBox(-0.45F, -0.45F, -0.3F, 0.9F, 0.9F, 2.5F)
                        .texOffs(119, 153).mirror(false).addBox(-0.252F, -0.558F, 0F, 0.36F, 0.27F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 3F, 0.28F, -0.25F, 0F));
        PartDefinition p_d15 = p_root_1.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(37, 131).mirror(false).addBox(-0.65F, -0.65F, -0.3F, 1.3F, 1.3F, 2.7F)
                        .texOffs(54, 138).mirror(false).addBox(-0.364F, -0.806F, 0F, 0.52F, 0.39F, 2.04F),
                PartPose.offsetAndRotation(0.6F, 0.6F, 2.4F, -0.05F, 0.75F, 0F));
        p_d15.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(63, 138).mirror(false).addBox(-0.4F, -0.4F, -0.3F, 0.8F, 0.8F, 2.5F)
                        .texOffs(0, 158).mirror(false).addBox(-0.224F, -0.496F, 0F, 0.32F, 0.24F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.35F, 0.25F, 0F));
        PartDefinition p_root_2 = p_base.addOrReplaceChild("root_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.6F, 0F, 0F, 3.4F, 0F));
        PartDefinition p_d17 = p_root_2.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(102, 123).mirror(false).addBox(-1F, -1F, -0.3F, 2F, 2F, 3.5F)
                        .texOffs(72, 138).mirror(false).addBox(-0.56F, -1.24F, 0F, 0.8F, 0.6F, 2.72F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.1F, 0F, 0F));
        PartDefinition p_d18 = p_d17.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(115, 123).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.3F)
                        .texOffs(81, 138).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.55F),
                PartPose.offsetAndRotation(0F, 0.05F, 3.2F, -0.35F, 0.25F, 0F));
        p_d18.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(90, 138).mirror(false).addBox(-0.45F, -0.45F, -0.3F, 0.9F, 0.9F, 2.5F)
                        .texOffs(7, 158).mirror(false).addBox(-0.252F, -0.558F, 0F, 0.36F, 0.27F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 3F, 0.28F, -0.25F, 0F));
        PartDefinition p_d20 = p_root_2.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(48, 131).mirror(false).addBox(-0.65F, -0.65F, -0.3F, 1.3F, 1.3F, 2.7F)
                        .texOffs(99, 138).mirror(false).addBox(-0.364F, -0.806F, 0F, 0.52F, 0.39F, 2.04F),
                PartPose.offsetAndRotation(0.6F, 0.6F, 2.4F, -0.05F, 0.75F, 0F));
        p_d20.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(108, 138).mirror(false).addBox(-0.4F, -0.4F, -0.3F, 0.8F, 0.8F, 2.5F)
                        .texOffs(14, 158).mirror(false).addBox(-0.224F, -0.496F, 0F, 0.32F, 0.24F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.35F, 0.25F, 0F));
        PartDefinition p_root_3 = p_base.addOrReplaceChild("root_3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.6F, 0F, 0F, 5F, 0F));
        PartDefinition p_d22 = p_root_3.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(0, 131).mirror(false).addBox(-1F, -1F, -0.3F, 2F, 2F, 3.5F)
                        .texOffs(117, 138).mirror(false).addBox(-0.56F, -1.24F, 0F, 0.8F, 0.6F, 2.72F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.1F, 0F, 0F));
        PartDefinition p_d23 = p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(13, 131).mirror(false).addBox(-0.7F, -0.7F, -0.3F, 1.4F, 1.4F, 3.3F)
                        .texOffs(0, 143).mirror(false).addBox(-0.392F, -0.868F, 0F, 0.56F, 0.42F, 2.55F),
                PartPose.offsetAndRotation(0F, 0.05F, 3.2F, -0.35F, 0.25F, 0F));
        p_d23.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(9, 143).mirror(false).addBox(-0.45F, -0.45F, -0.3F, 0.9F, 0.9F, 2.5F)
                        .texOffs(21, 158).mirror(false).addBox(-0.252F, -0.558F, 0F, 0.36F, 0.27F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 3F, 0.28F, -0.25F, 0F));
        PartDefinition p_d25 = p_root_3.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(59, 131).mirror(false).addBox(-0.65F, -0.65F, -0.3F, 1.3F, 1.3F, 2.7F)
                        .texOffs(18, 143).mirror(false).addBox(-0.364F, -0.806F, 0F, 0.52F, 0.39F, 2.04F),
                PartPose.offsetAndRotation(0.6F, 0.6F, 2.4F, -0.05F, 0.75F, 0F));
        p_d25.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(27, 143).mirror(false).addBox(-0.4F, -0.4F, -0.3F, 0.8F, 0.8F, 2.5F)
                        .texOffs(28, 158).mirror(false).addBox(-0.224F, -0.496F, 0F, 0.32F, 0.24F, 1.87F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.35F, 0.25F, 0F));
        PartDefinition p_stalk = p_base.addOrReplaceChild("stalk", CubeListBuilder.create()
                        .texOffs(67, 113).mirror(false).addBox(-2.3F, -1.5F, -1.035F, 4.6F, 4.5F, 2.07F)
                        .texOffs(39, 90).mirror(false).addBox(-1.035F, -1.5F, -2.3F, 2.07F, 4.5F, 4.6F)
                        .texOffs(25, 113).mirror(false).addBox(-1.748F, -1.5F, -1.748F, 3.496F, 4.5F, 3.496F),
                PartPose.offsetAndRotation(0F, -2F, 0F, 0F, 0F, 0F));
        p_stalk.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(70, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.96F, 2.231F, 0F, 0F, 0F));
        p_stalk.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(75, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(1.578F, -0.96F, 1.578F, 0F, 0.785F, 0F));
        p_stalk.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(80, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(2.231F, -0.96F, 0F, 0F, 1.571F, 0F));
        p_stalk.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(85, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(1.578F, -0.96F, -1.578F, 0F, 2.356F, 0F));
        p_stalk.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(90, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.96F, -2.231F, 0F, 3.142F, 0F));
        p_stalk.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(95, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(-1.578F, -0.96F, -1.578F, 0F, 3.927F, 0F));
        p_stalk.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(100, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(-2.231F, -0.96F, 0F, 0F, 4.712F, 0F));
        p_stalk.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(105, 131).mirror(false).addBox(-0.299F, 0F, -0.2F, 0.598F, 3.42F, 0.5F),
                PartPose.offsetAndRotation(-1.578F, -0.96F, 1.578F, 0F, 5.498F, 0F));
        PartDefinition p_d35 = p_stalk.addOrReplaceChild("d35", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1F, 2.3F, 0.7F, 0F, 0F));
        PartDefinition p_d36 = p_d35.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(72, 214).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 0.78F, 0.4F)
                        .texOffs(35, 158).mirror(false).addBox(-1F, 0.468F, -0.22F, 2F, 1.144F, 0.44F)
                        .texOffs(42, 158).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d36.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(79, 214).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.676F, 0.38F)
                        .texOffs(86, 214).mirror(false).addBox(-0.32F, 0.52F, -0.15F, 0.64F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.508F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d38 = p_stalk.addOrReplaceChild("d38", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.992F, -1F, 1.15F, 0.7F, 1.047F, 0F));
        PartDefinition p_d39 = p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(91, 214).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 0.78F, 0.4F)
                        .texOffs(47, 158).mirror(false).addBox(-1F, 0.468F, -0.22F, 2F, 1.144F, 0.44F)
                        .texOffs(54, 158).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d39.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(98, 214).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.676F, 0.38F)
                        .texOffs(105, 214).mirror(false).addBox(-0.32F, 0.52F, -0.15F, 0.64F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.508F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d41 = p_stalk.addOrReplaceChild("d41", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.992F, -1F, -1.15F, 0.7F, 2.094F, 0F));
        PartDefinition p_d42 = p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(110, 214).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 0.78F, 0.4F)
                        .texOffs(59, 158).mirror(false).addBox(-1F, 0.468F, -0.22F, 2F, 1.144F, 0.44F)
                        .texOffs(66, 158).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d42.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(117, 214).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.676F, 0.38F)
                        .texOffs(124, 214).mirror(false).addBox(-0.32F, 0.52F, -0.15F, 0.64F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.508F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d44 = p_stalk.addOrReplaceChild("d44", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1F, -2.3F, 0.7F, 3.142F, 0F));
        PartDefinition p_d45 = p_d44.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(0, 218).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 0.78F, 0.4F)
                        .texOffs(71, 158).mirror(false).addBox(-1F, 0.468F, -0.22F, 2F, 1.144F, 0.44F)
                        .texOffs(78, 158).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d45.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(7, 218).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.676F, 0.38F)
                        .texOffs(14, 218).mirror(false).addBox(-0.32F, 0.52F, -0.15F, 0.64F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.508F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d47 = p_stalk.addOrReplaceChild("d47", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.992F, -1F, -1.15F, 0.7F, 4.189F, 0F));
        PartDefinition p_d48 = p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(19, 218).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 0.78F, 0.4F)
                        .texOffs(83, 158).mirror(false).addBox(-1F, 0.468F, -0.22F, 2F, 1.144F, 0.44F)
                        .texOffs(90, 158).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d48.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(26, 218).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.676F, 0.38F)
                        .texOffs(33, 218).mirror(false).addBox(-0.32F, 0.52F, -0.15F, 0.64F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.508F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d50 = p_stalk.addOrReplaceChild("d50", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.992F, -1F, 1.15F, 0.7F, 5.236F, 0F));
        PartDefinition p_d51 = p_d50.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(38, 218).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 0.78F, 0.4F)
                        .texOffs(95, 158).mirror(false).addBox(-1F, 0.468F, -0.22F, 2F, 1.144F, 0.44F)
                        .texOffs(102, 158).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d51.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(45, 218).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.676F, 0.38F)
                        .texOffs(52, 218).mirror(false).addBox(-0.32F, 0.52F, -0.15F, 0.64F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.508F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_lower_jaw = p_stalk.addOrReplaceChild("lower_jaw", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-6.2F, -2.9F, -4.2F, 12.4F, 2.9F, 8.4F)
                        .texOffs(56, 90).mirror(false).addBox(-6.014F, -3.2F, -4.074F, 12.028F, 0.5F, 8.148F)
                        .texOffs(45, 0).mirror(false).addBox(-4.2F, -2.9F, -6.2F, 8.4F, 2.9F, 12.4F)
                        .texOffs(49, 18).mirror(false).addBox(-4.074F, -3.2F, -6.014F, 8.148F, 0.5F, 12.028F)
                        .texOffs(0, 35).mirror(false).addBox(-5.5F, -2.9F, -5.5F, 11F, 2.9F, 11F)
                        .texOffs(45, 64).mirror(false).addBox(-5.335F, -3.2F, -5.335F, 10.67F, 0.5F, 10.67F)
                        .texOffs(0, 77).mirror(false).addBox(-4.6F, -0.2F, -4.6F, 9.2F, 1.2F, 9.2F)
                        .texOffs(0, 102).mirror(false).addBox(-4.6F, -3.4F, -4.4F, 9.2F, 0.4F, 9F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0F, 0F, 0F));
        p_lower_jaw.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(36, 143).mirror(false).addBox(-2.1F, -0.7F, -2.6F, 4.2F, 0.8F, 2.8F)
                        .texOffs(53, 143).mirror(false).addBox(-0.25F, -0.85F, -2.6F, 0.5F, 0.3F, 2.6F)
                        .texOffs(57, 218).mirror(false).addBox(1.176F, -1F, -2F, 0.6F, 0.5F, 0.6F)
                        .texOffs(62, 218).mirror().addBox(-1.776F, -1F, -2F, 0.6F, 0.5F, 0.6F)
                        .texOffs(62, 143).mirror(false).addBox(-1.9F, -0.6F, -5F, 3.8F, 0.8F, 2.8F)
                        .texOffs(77, 143).mirror(false).addBox(-0.25F, -0.75F, -5F, 0.5F, 0.3F, 2.6F)
                        .texOffs(67, 218).mirror(false).addBox(1.064F, -0.9F, -4.4F, 0.6F, 0.5F, 0.6F)
                        .texOffs(72, 218).mirror().addBox(-1.664F, -0.9F, -4.4F, 0.6F, 0.5F, 0.6F)
                        .texOffs(86, 143).mirror(false).addBox(-1.4F, -0.5F, -6.8F, 2.8F, 0.8F, 2.8F)
                        .texOffs(99, 143).mirror(false).addBox(-0.25F, -0.65F, -6.8F, 0.5F, 0.3F, 2.6F)
                        .texOffs(77, 218).mirror(false).addBox(0.784F, -0.8F, -6.2F, 0.6F, 0.5F, 0.6F)
                        .texOffs(82, 218).mirror().addBox(-1.384F, -0.8F, -6.2F, 0.6F, 0.5F, 0.6F),
                PartPose.offsetAndRotation(0F, -3.4F, 3.6F, 0.06F, 0F, 0F));
        PartDefinition p_d54 = p_lower_jaw.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(107, 158).mirror(false).addBox(-0.475F, -0.99F, -0.475F, 0.95F, 1.1F, 0.95F)
                        .texOffs(87, 218).mirror(false).addBox(-0.314F, -1.65F, -0.314F, 0.627F, 0.77F, 0.627F),
                PartPose.offsetAndRotation(4.098F, -3.1F, 3.517F, 0.25F, 0.862F, 0F));
        p_d54.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(92, 218).mirror(false).addBox(-0.162F, -0.748F, -0.162F, 0.323F, 0.748F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d56 = p_lower_jaw.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(97, 218).mirror(false).addBox(-0.475F, -0.63F, -0.475F, 0.95F, 0.7F, 0.95F)
                        .texOffs(102, 218).mirror(false).addBox(-0.314F, -1.05F, -0.314F, 0.627F, 0.49F, 0.627F),
                PartPose.offsetAndRotation(5.11F, -3.1F, 1.746F, 0.25F, 1.242F, 0F));
        p_d56.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(107, 218).mirror(false).addBox(-0.162F, -0.476F, -0.162F, 0.323F, 0.476F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.008F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d58 = p_lower_jaw.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(112, 158).mirror(false).addBox(-0.475F, -0.99F, -0.475F, 0.95F, 1.1F, 0.95F)
                        .texOffs(112, 218).mirror(false).addBox(-0.314F, -1.65F, -0.314F, 0.627F, 0.77F, 0.627F),
                PartPose.offsetAndRotation(5.393F, -3.1F, -0.274F, 0.25F, 1.622F, 0F));
        p_d58.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(117, 218).mirror(false).addBox(-0.162F, -0.748F, -0.162F, 0.323F, 0.748F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d60 = p_lower_jaw.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(122, 218).mirror(false).addBox(-0.475F, -0.63F, -0.475F, 0.95F, 0.7F, 0.95F)
                        .texOffs(0, 221).mirror(false).addBox(-0.314F, -1.05F, -0.314F, 0.627F, 0.49F, 0.627F),
                PartPose.offsetAndRotation(4.907F, -3.1F, -2.255F, 0.25F, 2.002F, 0F));
        p_d60.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(5, 221).mirror(false).addBox(-0.162F, -0.476F, -0.162F, 0.323F, 0.476F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.008F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d62 = p_lower_jaw.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(117, 158).mirror(false).addBox(-0.475F, -0.99F, -0.475F, 0.95F, 1.1F, 0.95F)
                        .texOffs(10, 221).mirror(false).addBox(-0.314F, -1.65F, -0.314F, 0.627F, 0.77F, 0.627F),
                PartPose.offsetAndRotation(3.72F, -3.1F, -3.914F, 0.25F, 2.382F, 0F));
        p_d62.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(15, 221).mirror(false).addBox(-0.162F, -0.748F, -0.162F, 0.323F, 0.748F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d64 = p_lower_jaw.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(20, 221).mirror(false).addBox(-0.475F, -0.63F, -0.475F, 0.95F, 0.7F, 0.95F)
                        .texOffs(25, 221).mirror(false).addBox(-0.314F, -1.05F, -0.314F, 0.627F, 0.49F, 0.627F),
                PartPose.offsetAndRotation(2.003F, -3.1F, -5.015F, 0.25F, 2.762F, 0F));
        p_d64.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(30, 221).mirror(false).addBox(-0.162F, -0.476F, -0.162F, 0.323F, 0.476F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.008F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d66 = p_lower_jaw.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(122, 158).mirror(false).addBox(-0.475F, -0.99F, -0.475F, 0.95F, 1.1F, 0.95F)
                        .texOffs(35, 221).mirror(false).addBox(-0.314F, -1.65F, -0.314F, 0.627F, 0.77F, 0.627F),
                PartPose.offsetAndRotation(0F, -3.1F, -5.4F, 0.25F, 3.142F, 0F));
        p_d66.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(40, 221).mirror(false).addBox(-0.162F, -0.748F, -0.162F, 0.323F, 0.748F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d68 = p_lower_jaw.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(45, 221).mirror(false).addBox(-0.475F, -0.63F, -0.475F, 0.95F, 0.7F, 0.95F)
                        .texOffs(50, 221).mirror(false).addBox(-0.314F, -1.05F, -0.314F, 0.627F, 0.49F, 0.627F),
                PartPose.offsetAndRotation(-2.003F, -3.1F, -5.015F, 0.25F, 3.522F, 0F));
        p_d68.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(55, 221).mirror(false).addBox(-0.162F, -0.476F, -0.162F, 0.323F, 0.476F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.008F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d70 = p_lower_jaw.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(0, 162).mirror(false).addBox(-0.475F, -0.99F, -0.475F, 0.95F, 1.1F, 0.95F)
                        .texOffs(60, 221).mirror(false).addBox(-0.314F, -1.65F, -0.314F, 0.627F, 0.77F, 0.627F),
                PartPose.offsetAndRotation(-3.72F, -3.1F, -3.914F, 0.25F, 3.902F, 0F));
        p_d70.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(65, 221).mirror(false).addBox(-0.162F, -0.748F, -0.162F, 0.323F, 0.748F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d72 = p_lower_jaw.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(70, 221).mirror(false).addBox(-0.475F, -0.63F, -0.475F, 0.95F, 0.7F, 0.95F)
                        .texOffs(75, 221).mirror(false).addBox(-0.314F, -1.05F, -0.314F, 0.627F, 0.49F, 0.627F),
                PartPose.offsetAndRotation(-4.907F, -3.1F, -2.255F, 0.25F, 4.282F, 0F));
        p_d72.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(80, 221).mirror(false).addBox(-0.162F, -0.476F, -0.162F, 0.323F, 0.476F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.008F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d74 = p_lower_jaw.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(5, 162).mirror(false).addBox(-0.475F, -0.99F, -0.475F, 0.95F, 1.1F, 0.95F)
                        .texOffs(85, 221).mirror(false).addBox(-0.314F, -1.65F, -0.314F, 0.627F, 0.77F, 0.627F),
                PartPose.offsetAndRotation(-5.393F, -3.1F, -0.274F, 0.25F, 4.662F, 0F));
        p_d74.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(90, 221).mirror(false).addBox(-0.162F, -0.748F, -0.162F, 0.323F, 0.748F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d76 = p_lower_jaw.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(95, 221).mirror(false).addBox(-0.475F, -0.63F, -0.475F, 0.95F, 0.7F, 0.95F)
                        .texOffs(100, 221).mirror(false).addBox(-0.314F, -1.05F, -0.314F, 0.627F, 0.49F, 0.627F),
                PartPose.offsetAndRotation(-5.11F, -3.1F, 1.746F, 0.25F, 5.042F, 0F));
        p_d76.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(105, 221).mirror(false).addBox(-0.162F, -0.476F, -0.162F, 0.323F, 0.476F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.008F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d78 = p_lower_jaw.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(10, 162).mirror(false).addBox(-0.475F, -0.99F, -0.475F, 0.95F, 1.1F, 0.95F)
                        .texOffs(110, 221).mirror(false).addBox(-0.314F, -1.65F, -0.314F, 0.627F, 0.77F, 0.627F),
                PartPose.offsetAndRotation(-4.098F, -3.1F, 3.517F, 0.25F, 5.422F, 0F));
        p_d78.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(115, 221).mirror(false).addBox(-0.162F, -0.748F, -0.162F, 0.323F, 0.748F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.584F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d80 = p_lower_jaw.addOrReplaceChild("d80", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.6F, 6F, 0.55F, 0F, 0F));
        PartDefinition p_d81 = p_d80.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(15, 162).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(24, 162).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(108, 143).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d81.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(120, 221).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(0, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d83 = p_lower_jaw.addOrReplaceChild("d83", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, -2.6F, 5.196F, 0.55F, 0.524F, 0F));
        PartDefinition p_d84 = p_d83.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(35, 162).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(44, 162).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(113, 143).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d84.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(7, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(16, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d86 = p_lower_jaw.addOrReplaceChild("d86", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.196F, -2.6F, 3F, 0.55F, 1.047F, 0F));
        PartDefinition p_d87 = p_d86.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(55, 162).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(64, 162).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(118, 143).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d87.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(23, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(32, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d89 = p_lower_jaw.addOrReplaceChild("d89", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6F, -2.6F, 0F, 0.55F, 1.571F, 0F));
        PartDefinition p_d90 = p_d89.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(75, 162).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(84, 162).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(123, 143).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d90.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(39, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(48, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d92 = p_lower_jaw.addOrReplaceChild("d92", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.196F, -2.6F, -3F, 0.55F, 2.094F, 0F));
        PartDefinition p_d93 = p_d92.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(95, 162).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(104, 162).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(0, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d93.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(55, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(64, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d95 = p_lower_jaw.addOrReplaceChild("d95", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3F, -2.6F, -5.196F, 0.55F, 2.618F, 0F));
        PartDefinition p_d96 = p_d95.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(115, 162).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(0, 166).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(5, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d96.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(71, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(80, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d98 = p_lower_jaw.addOrReplaceChild("d98", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.6F, -6F, 0.55F, 3.142F, 0F));
        PartDefinition p_d99 = p_d98.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(11, 166).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(20, 166).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(10, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d99.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(87, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(96, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d101 = p_lower_jaw.addOrReplaceChild("d101", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, -2.6F, -5.196F, 0.55F, 3.665F, 0F));
        PartDefinition p_d102 = p_d101.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(31, 166).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(40, 166).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(15, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d102.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(103, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(112, 224).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d104 = p_lower_jaw.addOrReplaceChild("d104", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.196F, -2.6F, -3F, 0.55F, 4.189F, 0F));
        PartDefinition p_d105 = p_d104.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(51, 166).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(60, 166).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(20, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d105.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(119, 224).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(0, 227).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d107 = p_lower_jaw.addOrReplaceChild("d107", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6F, -2.6F, 0F, 0.55F, 4.712F, 0F));
        PartDefinition p_d108 = p_d107.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(71, 166).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(80, 166).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(25, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d108.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(7, 227).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(16, 227).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d110 = p_lower_jaw.addOrReplaceChild("d110", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.196F, -2.6F, 3F, 0.55F, 5.236F, 0F));
        PartDefinition p_d111 = p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(91, 166).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(100, 166).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(30, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d111.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(23, 227).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(32, 227).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d113 = p_lower_jaw.addOrReplaceChild("d113", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3F, -2.6F, 5.196F, 0.55F, 5.76F, 0F));
        PartDefinition p_d114 = p_d113.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(111, 166).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(0, 170).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(35, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d114.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(39, 227).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(48, 227).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d116 = p_lower_jaw.addOrReplaceChild("d116", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.9F, 5.6F, 0.65F, 0F, 0F));
        PartDefinition p_d117 = p_d116.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(55, 227).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(11, 170).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(22, 170).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d117.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(64, 227).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(73, 227).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d119 = p_lower_jaw.addOrReplaceChild("d119", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.028F, -0.9F, 4.711F, 0.65F, 0.571F, 0F));
        PartDefinition p_d120 = p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(80, 227).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(27, 170).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(38, 170).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d120.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(89, 227).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(98, 227).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d122 = p_lower_jaw.addOrReplaceChild("d122", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.094F, -0.9F, 2.326F, 0.65F, 1.142F, 0F));
        PartDefinition p_d123 = p_d122.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(105, 227).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(43, 170).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(54, 170).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d123.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(114, 227).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(0, 230).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d125 = p_lower_jaw.addOrReplaceChild("d125", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.543F, -0.9F, -0.797F, 0.65F, 1.714F, 0F));
        PartDefinition p_d126 = p_d125.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(7, 230).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(59, 170).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(70, 170).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d126.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(16, 230).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(25, 230).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d128 = p_lower_jaw.addOrReplaceChild("d128", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.232F, -0.9F, -3.667F, 0.65F, 2.285F, 0F));
        PartDefinition p_d129 = p_d128.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(32, 230).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(75, 170).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(86, 170).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d129.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(41, 230).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(50, 230).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d131 = p_lower_jaw.addOrReplaceChild("d131", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.578F, -0.9F, -5.373F, 0.65F, 2.856F, 0F));
        PartDefinition p_d132 = p_d131.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(57, 230).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(91, 170).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(102, 170).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d132.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(66, 230).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(75, 230).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d134 = p_lower_jaw.addOrReplaceChild("d134", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.578F, -0.9F, -5.373F, 0.65F, 3.427F, 0F));
        PartDefinition p_d135 = p_d134.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(82, 230).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(107, 170).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(118, 170).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d135.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(91, 230).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(100, 230).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d137 = p_lower_jaw.addOrReplaceChild("d137", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.232F, -0.9F, -3.667F, 0.65F, 3.998F, 0F));
        PartDefinition p_d138 = p_d137.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(107, 230).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(0, 174).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(11, 174).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d138.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(116, 230).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(0, 233).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d140 = p_lower_jaw.addOrReplaceChild("d140", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.543F, -0.9F, -0.797F, 0.65F, 4.57F, 0F));
        PartDefinition p_d141 = p_d140.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(7, 233).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(16, 174).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(27, 174).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d141.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(16, 233).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(25, 233).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d143 = p_lower_jaw.addOrReplaceChild("d143", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.094F, -0.9F, 2.326F, 0.65F, 5.141F, 0F));
        PartDefinition p_d144 = p_d143.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(32, 233).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(32, 174).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(43, 174).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d144.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(41, 233).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(50, 233).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d146 = p_lower_jaw.addOrReplaceChild("d146", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.028F, -0.9F, 4.711F, 0.65F, 5.712F, 0F));
        PartDefinition p_d147 = p_d146.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(57, 233).mirror(false).addBox(-1.152F, 0F, -0.2F, 2.304F, 0.9F, 0.4F)
                        .texOffs(48, 174).mirror(false).addBox(-1.6F, 0.54F, -0.22F, 3.2F, 1.32F, 0.44F)
                        .texOffs(59, 174).mirror(false).addBox(-0.224F, 0F, 0.12F, 0.448F, 1.8F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d147.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(66, 233).mirror(false).addBox(-1.152F, 0F, -0.18F, 2.304F, 0.78F, 0.38F)
                        .texOffs(75, 233).mirror(false).addBox(-0.512F, 0.6F, -0.15F, 1.024F, 0.72F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.74F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d149 = p_lower_jaw.addOrReplaceChild("d149", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.4F, 4.2F, 0.65F, 0F, 0F));
        PartDefinition p_d150 = p_d149.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(82, 233).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(89, 233).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(64, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d150.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(98, 233).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(105, 233).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d152 = p_lower_jaw.addOrReplaceChild("d152", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.97F, 0.4F, 2.97F, 0.65F, 0.785F, 0F));
        PartDefinition p_d153 = p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(110, 233).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(117, 233).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(69, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d153.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(0, 236).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(7, 236).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d155 = p_lower_jaw.addOrReplaceChild("d155", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.2F, 0.4F, 0F, 0.65F, 1.571F, 0F));
        PartDefinition p_d156 = p_d155.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(12, 236).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(19, 236).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(74, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d156.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(28, 236).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(35, 236).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d158 = p_lower_jaw.addOrReplaceChild("d158", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.97F, 0.4F, -2.97F, 0.65F, 2.356F, 0F));
        PartDefinition p_d159 = p_d158.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(40, 236).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(47, 236).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(79, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d159.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(56, 236).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(63, 236).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d161 = p_lower_jaw.addOrReplaceChild("d161", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.4F, -4.2F, 0.65F, 3.142F, 0F));
        PartDefinition p_d162 = p_d161.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(68, 236).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(75, 236).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(84, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d162.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(84, 236).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(91, 236).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d164 = p_lower_jaw.addOrReplaceChild("d164", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.97F, 0.4F, -2.97F, 0.65F, 3.927F, 0F));
        PartDefinition p_d165 = p_d164.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(96, 236).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(103, 236).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(89, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d165.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(112, 236).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(119, 236).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d167 = p_lower_jaw.addOrReplaceChild("d167", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.2F, 0.4F, 0F, 0.65F, 4.712F, 0F));
        PartDefinition p_d168 = p_d167.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(0, 239).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(7, 239).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(94, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.12F));
        p_d168.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(16, 239).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(23, 239).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d170 = p_lower_jaw.addOrReplaceChild("d170", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.97F, 0.4F, 2.97F, 0.65F, 5.498F, 0F));
        PartDefinition p_d171 = p_d170.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(28, 239).mirror(false).addBox(-0.936F, 0F, -0.2F, 1.872F, 0.6F, 0.4F)
                        .texOffs(35, 239).mirror(false).addBox(-1.3F, 0.36F, -0.22F, 2.6F, 0.88F, 0.44F)
                        .texOffs(99, 174).mirror(false).addBox(-0.182F, 0F, 0.12F, 0.364F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.12F));
        p_d171.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(44, 239).mirror(false).addBox(-0.936F, 0F, -0.18F, 1.872F, 0.52F, 0.38F)
                        .texOffs(51, 239).mirror(false).addBox(-0.416F, 0.4F, -0.15F, 0.832F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.16F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_upper_jaw = p_lower_jaw.addOrReplaceChild("upper_jaw", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -3F, 6F, 0F, 0F, 0F));
        PartDefinition p_d173 = p_upper_jaw.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(0, 50).mirror(false).addBox(-6.4F, -4.4F, -4.3F, 12.8F, 4F, 8.6F)
                        .texOffs(39, 102).mirror(false).addBox(-6.144F, -0.5F, -4.128F, 12.288F, 0.5F, 8.256F)
                        .texOffs(0, 90).mirror(false).addBox(-5.248F, -6.6F, -3.526F, 10.496F, 2.4F, 7.052F)
                        .texOffs(25, 123).mirror(false).addBox(-3.328F, -8.2F, -2.236F, 6.656F, 1.8F, 4.472F)
                        .texOffs(0, 0).mirror(false).addBox(-4.3F, -4.4F, -6.4F, 8.6F, 4F, 12.8F)
                        .texOffs(45, 35).mirror(false).addBox(-4.128F, -0.5F, -6.144F, 8.256F, 0.5F, 12.288F)
                        .texOffs(90, 35).mirror(false).addBox(-3.526F, -6.6F, -5.248F, 7.052F, 2.4F, 10.496F)
                        .texOffs(42, 113).mirror(false).addBox(-2.236F, -8.2F, -3.328F, 4.472F, 1.8F, 6.656F)
                        .texOffs(0, 18).mirror(false).addBox(-5.6F, -4.4F, -5.6F, 11.2F, 4F, 11.2F)
                        .texOffs(41, 77).mirror(false).addBox(-5.376F, -0.5F, -5.376F, 10.752F, 0.5F, 10.752F)
                        .texOffs(45, 50).mirror(false).addBox(-4.592F, -6.6F, -4.592F, 9.184F, 2.4F, 9.184F)
                        .texOffs(84, 113).mirror(false).addBox(-2.912F, -8.2F, -2.912F, 5.824F, 1.8F, 5.824F)
                        .texOffs(84, 102).mirror(false).addBox(-4.5F, -0.1F, -4.6F, 9F, 0.3F, 9F)
                        .texOffs(56, 239).mirror(false).addBox(-3.6F, 0.1F, -4F, 7.2F, 0.45F, 0.7F)
                        .texOffs(75, 239).mirror(false).addBox(-3.2F, 0.1F, -2.1F, 6.4F, 0.45F, 0.7F)
                        .texOffs(92, 239).mirror(false).addBox(-2.8F, 0.1F, -0.2F, 5.6F, 0.45F, 0.7F)
                        .texOffs(107, 239).mirror(false).addBox(-2.4F, 0.1F, 1.7F, 4.8F, 0.45F, 0.7F)
                        .texOffs(104, 174).mirror(false).addBox(-1.6F, 0.05F, 3.2F, 3.2F, 0.4F, 1.4F),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0F, 0F, 0F));
        PartDefinition p_d174 = p_d173.addOrReplaceChild("d174", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.862F, 0F, 2.779F, 3.142F, 0F, 0F));
        PartDefinition p_d175 = p_d174.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(117, 174).mirror(false).addBox(-0.475F, -1.08F, -0.475F, 0.95F, 1.2F, 0.95F)
                        .texOffs(120, 239).mirror(false).addBox(-0.314F, -1.8F, -0.314F, 0.627F, 0.84F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -1.052F, 0F));
        p_d175.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(0, 242).mirror(false).addBox(-0.162F, -0.816F, -0.162F, 0.323F, 0.816F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.728F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d177 = p_d173.addOrReplaceChild("d177", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.546F, 0F, 0.777F, 3.142F, 0F, 0F));
        PartDefinition p_d178 = p_d177.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(5, 242).mirror(false).addBox(-0.475F, -0.675F, -0.475F, 0.95F, 0.75F, 0.95F)
                        .texOffs(10, 242).mirror(false).addBox(-0.314F, -1.125F, -0.314F, 0.627F, 0.525F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -1.432F, 0F));
        p_d178.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(15, 242).mirror(false).addBox(-0.162F, -0.51F, -0.162F, 0.323F, 0.51F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d180 = p_d173.addOrReplaceChild("d180", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.438F, 0F, -1.335F, 3.142F, 0F, 0F));
        PartDefinition p_d181 = p_d180.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(122, 174).mirror(false).addBox(-0.475F, -1.08F, -0.475F, 0.95F, 1.2F, 0.95F)
                        .texOffs(20, 242).mirror(false).addBox(-0.314F, -1.8F, -0.314F, 0.627F, 0.84F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -1.812F, 0F));
        p_d181.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(25, 242).mirror(false).addBox(-0.162F, -0.816F, -0.162F, 0.323F, 0.816F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.728F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d183 = p_d173.addOrReplaceChild("d183", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.555F, 0F, -3.257F, 3.142F, 0F, 0F));
        PartDefinition p_d184 = p_d183.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(30, 242).mirror(false).addBox(-0.475F, -0.675F, -0.475F, 0.95F, 0.75F, 0.95F)
                        .texOffs(35, 242).mirror(false).addBox(-0.314F, -1.125F, -0.314F, 0.627F, 0.525F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -2.192F, 0F));
        p_d184.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(40, 242).mirror(false).addBox(-0.162F, -0.51F, -0.162F, 0.323F, 0.51F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d186 = p_d173.addOrReplaceChild("d186", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.022F, 0F, -4.715F, 3.142F, 0F, 0F));
        PartDefinition p_d187 = p_d186.addOrReplaceChild("d187", CubeListBuilder.create()
                        .texOffs(0, 178).mirror(false).addBox(-0.475F, -1.08F, -0.475F, 0.95F, 1.2F, 0.95F)
                        .texOffs(45, 242).mirror(false).addBox(-0.314F, -1.8F, -0.314F, 0.627F, 0.84F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -2.572F, 0F));
        p_d187.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(50, 242).mirror(false).addBox(-0.162F, -0.816F, -0.162F, 0.323F, 0.816F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.728F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d189 = p_d173.addOrReplaceChild("d189", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.058F, 0F, -5.499F, 3.142F, 0F, 0F));
        PartDefinition p_d190 = p_d189.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(55, 242).mirror(false).addBox(-0.475F, -0.675F, -0.475F, 0.95F, 0.75F, 0.95F)
                        .texOffs(60, 242).mirror(false).addBox(-0.314F, -1.125F, -0.314F, 0.627F, 0.525F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -2.952F, 0F));
        p_d190.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(65, 242).mirror(false).addBox(-0.162F, -0.51F, -0.162F, 0.323F, 0.51F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d192 = p_d173.addOrReplaceChild("d192", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.058F, 0F, -5.499F, 3.142F, 0F, 0F));
        PartDefinition p_d193 = p_d192.addOrReplaceChild("d193", CubeListBuilder.create()
                        .texOffs(5, 178).mirror(false).addBox(-0.475F, -1.08F, -0.475F, 0.95F, 1.2F, 0.95F)
                        .texOffs(70, 242).mirror(false).addBox(-0.314F, -1.8F, -0.314F, 0.627F, 0.84F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -3.332F, 0F));
        p_d193.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(75, 242).mirror(false).addBox(-0.162F, -0.816F, -0.162F, 0.323F, 0.816F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.728F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d195 = p_d173.addOrReplaceChild("d195", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.022F, 0F, -4.715F, 3.142F, 0F, 0F));
        PartDefinition p_d196 = p_d195.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(80, 242).mirror(false).addBox(-0.475F, -0.675F, -0.475F, 0.95F, 0.75F, 0.95F)
                        .texOffs(85, 242).mirror(false).addBox(-0.314F, -1.125F, -0.314F, 0.627F, 0.525F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -3.712F, 0F));
        p_d196.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(90, 242).mirror(false).addBox(-0.162F, -0.51F, -0.162F, 0.323F, 0.51F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d198 = p_d173.addOrReplaceChild("d198", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.555F, 0F, -3.257F, 3.142F, 0F, 0F));
        PartDefinition p_d199 = p_d198.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(10, 178).mirror(false).addBox(-0.475F, -1.08F, -0.475F, 0.95F, 1.2F, 0.95F)
                        .texOffs(95, 242).mirror(false).addBox(-0.314F, -1.8F, -0.314F, 0.627F, 0.84F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -4.092F, 0F));
        p_d199.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(100, 242).mirror(false).addBox(-0.162F, -0.816F, -0.162F, 0.323F, 0.816F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.728F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d201 = p_d173.addOrReplaceChild("d201", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.438F, 0F, -1.335F, 3.142F, 0F, 0F));
        PartDefinition p_d202 = p_d201.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(105, 242).mirror(false).addBox(-0.475F, -0.675F, -0.475F, 0.95F, 0.75F, 0.95F)
                        .texOffs(110, 242).mirror(false).addBox(-0.314F, -1.125F, -0.314F, 0.627F, 0.525F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -4.472F, 0F));
        p_d202.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(115, 242).mirror(false).addBox(-0.162F, -0.51F, -0.162F, 0.323F, 0.51F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d204 = p_d173.addOrReplaceChild("d204", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.546F, 0F, 0.777F, 3.142F, 0F, 0F));
        PartDefinition p_d205 = p_d204.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(15, 178).mirror(false).addBox(-0.475F, -1.08F, -0.475F, 0.95F, 1.2F, 0.95F)
                        .texOffs(120, 242).mirror(false).addBox(-0.314F, -1.8F, -0.314F, 0.627F, 0.84F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -4.852F, 0F));
        p_d205.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(0, 245).mirror(false).addBox(-0.162F, -0.816F, -0.162F, 0.323F, 0.816F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.728F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d207 = p_d173.addOrReplaceChild("d207", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.862F, 0F, 2.779F, 3.142F, 0F, 0F));
        PartDefinition p_d208 = p_d207.addOrReplaceChild("d208", CubeListBuilder.create()
                        .texOffs(5, 245).mirror(false).addBox(-0.475F, -0.675F, -0.475F, 0.95F, 0.75F, 0.95F)
                        .texOffs(10, 245).mirror(false).addBox(-0.314F, -1.125F, -0.314F, 0.627F, 0.525F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -5.232F, 0F));
        p_d208.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(15, 245).mirror(false).addBox(-0.162F, -0.51F, -0.162F, 0.323F, 0.51F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.08F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d210 = p_d173.addOrReplaceChild("d210", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.485F, 0F, 4.384F, 3.142F, 0F, 0F));
        PartDefinition p_d211 = p_d210.addOrReplaceChild("d211", CubeListBuilder.create()
                        .texOffs(20, 178).mirror(false).addBox(-0.475F, -1.08F, -0.475F, 0.95F, 1.2F, 0.95F)
                        .texOffs(20, 245).mirror(false).addBox(-0.314F, -1.8F, -0.314F, 0.627F, 0.84F, 0.627F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.15F, -5.612F, 0F));
        p_d211.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(25, 245).mirror(false).addBox(-0.162F, -0.816F, -0.162F, 0.323F, 0.816F, 0.323F),
                PartPose.offsetAndRotation(0F, -1.728F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d213 = p_d173.addOrReplaceChild("d213", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.013F, -2.2F, -3.649F, 0.35F, -2.2F, 0F));
        PartDefinition p_d214 = p_d213.addOrReplaceChild("d214", CubeListBuilder.create()
                        .texOffs(30, 245).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.898F, 0.4F)
                        .texOffs(25, 178).mirror(false).addBox(-1.65F, 0.539F, -0.22F, 3.3F, 1.316F, 0.44F)
                        .texOffs(36, 178).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d214.addOrReplaceChild("d215", CubeListBuilder.create()
                        .texOffs(39, 245).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.778F, 0.38F)
                        .texOffs(48, 245).mirror(false).addBox(-0.528F, 0.598F, -0.15F, 1.056F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d216 = p_d173.addOrReplaceChild("d216", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.134F, -2.2F, -0.901F, 0.35F, -1.717F, 0F));
        PartDefinition p_d217 = p_d216.addOrReplaceChild("d217", CubeListBuilder.create()
                        .texOffs(41, 178).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.02F, 0.4F)
                        .texOffs(50, 178).mirror(false).addBox(-1.65F, 0.612F, -0.22F, 3.3F, 1.496F, 0.44F)
                        .texOffs(40, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.04F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d217.addOrReplaceChild("d218", CubeListBuilder.create()
                        .texOffs(55, 245).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.884F, 0.38F)
                        .texOffs(64, 245).mirror(false).addBox(-0.528F, 0.68F, -0.15F, 1.056F, 0.816F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.972F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d219 = p_d173.addOrReplaceChild("d219", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.85F, -2.2F, 2.053F, 0.35F, -1.233F, 0F));
        PartDefinition p_d220 = p_d219.addOrReplaceChild("d220", CubeListBuilder.create()
                        .texOffs(61, 178).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.142F, 0.4F)
                        .texOffs(70, 178).mirror(false).addBox(-1.65F, 0.685F, -0.22F, 3.3F, 1.676F, 0.44F)
                        .texOffs(45, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.285F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d220.addOrReplaceChild("d221", CubeListBuilder.create()
                        .texOffs(71, 245).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.99F, 0.38F)
                        .texOffs(80, 245).mirror(false).addBox(-0.528F, 0.762F, -0.15F, 1.056F, 0.914F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.209F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d222 = p_d173.addOrReplaceChild("d222", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.226F, -2.2F, 4.536F, 0.35F, -0.75F, 0F));
        PartDefinition p_d223 = p_d222.addOrReplaceChild("d223", CubeListBuilder.create()
                        .texOffs(87, 245).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.898F, 0.4F)
                        .texOffs(81, 178).mirror(false).addBox(-1.65F, 0.539F, -0.22F, 3.3F, 1.316F, 0.44F)
                        .texOffs(92, 178).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d223.addOrReplaceChild("d224", CubeListBuilder.create()
                        .texOffs(96, 245).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.778F, 0.38F)
                        .texOffs(105, 245).mirror(false).addBox(-0.528F, 0.598F, -0.15F, 1.056F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d225 = p_d173.addOrReplaceChild("d225", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.634F, -2.2F, 5.981F, 0.35F, -0.267F, 0F));
        PartDefinition p_d226 = p_d225.addOrReplaceChild("d226", CubeListBuilder.create()
                        .texOffs(97, 178).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.02F, 0.4F)
                        .texOffs(106, 178).mirror(false).addBox(-1.65F, 0.612F, -0.22F, 3.3F, 1.496F, 0.44F)
                        .texOffs(50, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.04F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0.14F));
        p_d226.addOrReplaceChild("d227", CubeListBuilder.create()
                        .texOffs(112, 245).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.884F, 0.38F)
                        .texOffs(121, 245).mirror(false).addBox(-0.528F, 0.68F, -0.15F, 1.056F, 0.816F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.972F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d228 = p_d173.addOrReplaceChild("d228", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.333F, -2.2F, 6.055F, 0.35F, 0.217F, 0F));
        PartDefinition p_d229 = p_d228.addOrReplaceChild("d229", CubeListBuilder.create()
                        .texOffs(117, 178).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.142F, 0.4F)
                        .texOffs(0, 182).mirror(false).addBox(-1.65F, 0.685F, -0.22F, 3.3F, 1.676F, 0.44F)
                        .texOffs(55, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.285F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.14F));
        p_d229.addOrReplaceChild("d230", CubeListBuilder.create()
                        .texOffs(0, 248).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.99F, 0.38F)
                        .texOffs(9, 248).mirror(false).addBox(-0.528F, 0.762F, -0.15F, 1.056F, 0.914F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.209F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d231 = p_d173.addOrReplaceChild("d231", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.994F, -2.2F, 4.742F, 0.35F, 0.7F, 0F));
        PartDefinition p_d232 = p_d231.addOrReplaceChild("d232", CubeListBuilder.create()
                        .texOffs(16, 248).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.898F, 0.4F)
                        .texOffs(11, 182).mirror(false).addBox(-1.65F, 0.539F, -0.22F, 3.3F, 1.316F, 0.44F)
                        .texOffs(22, 182).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d232.addOrReplaceChild("d233", CubeListBuilder.create()
                        .texOffs(25, 248).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.778F, 0.38F)
                        .texOffs(34, 248).mirror(false).addBox(-0.528F, 0.598F, -0.15F, 1.056F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d234 = p_d173.addOrReplaceChild("d234", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.74F, -2.2F, 2.343F, 0.35F, 1.183F, 0F));
        PartDefinition p_d235 = p_d234.addOrReplaceChild("d235", CubeListBuilder.create()
                        .texOffs(27, 182).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.02F, 0.4F)
                        .texOffs(36, 182).mirror(false).addBox(-1.65F, 0.612F, -0.22F, 3.3F, 1.496F, 0.44F)
                        .texOffs(60, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.04F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d235.addOrReplaceChild("d236", CubeListBuilder.create()
                        .texOffs(41, 248).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.884F, 0.38F)
                        .texOffs(50, 248).mirror(false).addBox(-0.528F, 0.68F, -0.15F, 1.056F, 0.816F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.972F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d237 = p_d173.addOrReplaceChild("d237", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.172F, -2.2F, -0.593F, 0.35F, 1.667F, 0F));
        PartDefinition p_d238 = p_d237.addOrReplaceChild("d238", CubeListBuilder.create()
                        .texOffs(47, 182).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.142F, 0.4F)
                        .texOffs(56, 182).mirror(false).addBox(-1.65F, 0.685F, -0.22F, 3.3F, 1.676F, 0.44F)
                        .texOffs(65, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.285F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d238.addOrReplaceChild("d239", CubeListBuilder.create()
                        .texOffs(57, 248).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.99F, 0.38F)
                        .texOffs(66, 248).mirror(false).addBox(-0.528F, 0.762F, -0.15F, 1.056F, 0.914F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.209F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d240 = p_d173.addOrReplaceChild("d240", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.189F, -2.2F, -3.393F, 0.35F, 2.15F, 0F));
        PartDefinition p_d241 = p_d240.addOrReplaceChild("d241", CubeListBuilder.create()
                        .texOffs(73, 248).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.898F, 0.4F)
                        .texOffs(67, 182).mirror(false).addBox(-1.65F, 0.539F, -0.22F, 3.3F, 1.316F, 0.44F)
                        .texOffs(78, 182).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d241.addOrReplaceChild("d242", CubeListBuilder.create()
                        .texOffs(82, 248).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.778F, 0.38F)
                        .texOffs(91, 248).mirror(false).addBox(-0.528F, 0.598F, -0.15F, 1.056F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d243 = p_d173.addOrReplaceChild("d243", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.018F, -2.2F, -5.416F, 0.35F, 2.633F, 0F));
        PartDefinition p_d244 = p_d243.addOrReplaceChild("d244", CubeListBuilder.create()
                        .texOffs(83, 182).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.02F, 0.4F)
                        .texOffs(92, 182).mirror(false).addBox(-1.65F, 0.612F, -0.22F, 3.3F, 1.496F, 0.44F)
                        .texOffs(70, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.04F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0.14F));
        p_d244.addOrReplaceChild("d245", CubeListBuilder.create()
                        .texOffs(98, 248).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.884F, 0.38F)
                        .texOffs(107, 248).mirror(false).addBox(-0.528F, 0.68F, -0.15F, 1.056F, 0.816F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.972F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d246 = p_d173.addOrReplaceChild("d246", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.155F, -2.2F, -6.198F, 0.35F, 3.117F, 0F));
        PartDefinition p_d247 = p_d246.addOrReplaceChild("d247", CubeListBuilder.create()
                        .texOffs(103, 182).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.142F, 0.4F)
                        .texOffs(112, 182).mirror(false).addBox(-1.65F, 0.685F, -0.22F, 3.3F, 1.676F, 0.44F)
                        .texOffs(75, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.285F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.14F));
        p_d247.addOrReplaceChild("d248", CubeListBuilder.create()
                        .texOffs(114, 248).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.99F, 0.38F)
                        .texOffs(0, 251).mirror(false).addBox(-0.528F, 0.762F, -0.15F, 1.056F, 0.914F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.209F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d249 = p_d173.addOrReplaceChild("d249", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.743F, -2.2F, -5.56F, 0.35F, 3.6F, 0F));
        PartDefinition p_d250 = p_d249.addOrReplaceChild("d250", CubeListBuilder.create()
                        .texOffs(7, 251).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.898F, 0.4F)
                        .texOffs(0, 186).mirror(false).addBox(-1.65F, 0.539F, -0.22F, 3.3F, 1.316F, 0.44F)
                        .texOffs(11, 186).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d250.addOrReplaceChild("d251", CubeListBuilder.create()
                        .texOffs(16, 251).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.778F, 0.38F)
                        .texOffs(25, 251).mirror(false).addBox(-0.528F, 0.598F, -0.15F, 1.056F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d252 = p_d173.addOrReplaceChild("d252", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.317F, -4.2F, -2.991F, 0.6F, -4.2F, 0F));
        PartDefinition p_d253 = p_d252.addOrReplaceChild("d253", CubeListBuilder.create()
                        .texOffs(32, 251).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 0.95F, 0.4F)
                        .texOffs(16, 186).mirror(false).addBox(-1.7F, 0.57F, -0.22F, 3.4F, 1.394F, 0.44F)
                        .texOffs(27, 186).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d253.addOrReplaceChild("d254", CubeListBuilder.create()
                        .texOffs(41, 251).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.824F, 0.38F)
                        .texOffs(50, 251).mirror(false).addBox(-0.544F, 0.634F, -0.15F, 1.088F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d255 = p_d173.addOrReplaceChild("d255", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.109F, -4.2F, -5.248F, 0.6F, -3.676F, 0F));
        PartDefinition p_d256 = p_d255.addOrReplaceChild("d256", CubeListBuilder.create()
                        .texOffs(32, 186).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(41, 186).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(80, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d256.addOrReplaceChild("d257", CubeListBuilder.create()
                        .texOffs(57, 251).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(66, 251).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d258 = p_d173.addOrReplaceChild("d258", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.068F, -4.2F, -6.1F, 0.6F, -3.153F, 0F));
        PartDefinition p_d259 = p_d258.addOrReplaceChild("d259", CubeListBuilder.create()
                        .texOffs(52, 186).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.21F, 0.4F)
                        .texOffs(61, 186).mirror(false).addBox(-1.7F, 0.726F, -0.22F, 3.4F, 1.774F, 0.44F)
                        .texOffs(85, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.419F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d259.addOrReplaceChild("d260", CubeListBuilder.create()
                        .texOffs(72, 186).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 1.048F, 0.38F)
                        .texOffs(73, 251).mirror(false).addBox(-0.544F, 0.806F, -0.15F, 1.088F, 0.968F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.339F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d261 = p_d173.addOrReplaceChild("d261", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.991F, -4.2F, -5.317F, 0.6F, -2.629F, 0F));
        PartDefinition p_d262 = p_d261.addOrReplaceChild("d262", CubeListBuilder.create()
                        .texOffs(80, 251).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 0.95F, 0.4F)
                        .texOffs(81, 186).mirror(false).addBox(-1.7F, 0.57F, -0.22F, 3.4F, 1.394F, 0.44F)
                        .texOffs(92, 186).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d262.addOrReplaceChild("d263", CubeListBuilder.create()
                        .texOffs(89, 251).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.824F, 0.38F)
                        .texOffs(98, 251).mirror(false).addBox(-0.544F, 0.634F, -0.15F, 1.088F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d264 = p_d173.addOrReplaceChild("d264", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.248F, -4.2F, -3.109F, 0.6F, -2.106F, 0F));
        PartDefinition p_d265 = p_d264.addOrReplaceChild("d265", CubeListBuilder.create()
                        .texOffs(97, 186).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(106, 186).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(90, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0.14F));
        p_d265.addOrReplaceChild("d266", CubeListBuilder.create()
                        .texOffs(105, 251).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(114, 251).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d267 = p_d173.addOrReplaceChild("d267", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.1F, -4.2F, -0.068F, 0.6F, -1.582F, 0F));
        PartDefinition p_d268 = p_d267.addOrReplaceChild("d268", CubeListBuilder.create()
                        .texOffs(117, 186).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.21F, 0.4F)
                        .texOffs(0, 190).mirror(false).addBox(-1.7F, 0.726F, -0.22F, 3.4F, 1.774F, 0.44F)
                        .texOffs(95, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.419F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.14F));
        p_d268.addOrReplaceChild("d269", CubeListBuilder.create()
                        .texOffs(11, 190).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 1.048F, 0.38F)
                        .texOffs(121, 251).mirror(false).addBox(-0.544F, 0.806F, -0.15F, 1.088F, 0.968F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.339F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d270 = p_d173.addOrReplaceChild("d270", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.317F, -4.2F, 2.991F, 0.6F, -1.058F, 0F));
        PartDefinition p_d271 = p_d270.addOrReplaceChild("d271", CubeListBuilder.create()
                        .texOffs(0, 254).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 0.95F, 0.4F)
                        .texOffs(20, 190).mirror(false).addBox(-1.7F, 0.57F, -0.22F, 3.4F, 1.394F, 0.44F)
                        .texOffs(31, 190).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d271.addOrReplaceChild("d272", CubeListBuilder.create()
                        .texOffs(9, 254).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.824F, 0.38F)
                        .texOffs(18, 254).mirror(false).addBox(-0.544F, 0.634F, -0.15F, 1.088F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d273 = p_d173.addOrReplaceChild("d273", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.109F, -4.2F, 5.248F, 0.6F, -0.535F, 0F));
        PartDefinition p_d274 = p_d273.addOrReplaceChild("d274", CubeListBuilder.create()
                        .texOffs(36, 190).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(45, 190).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(100, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d274.addOrReplaceChild("d275", CubeListBuilder.create()
                        .texOffs(25, 254).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(34, 254).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d276 = p_d173.addOrReplaceChild("d276", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.068F, -4.2F, 6.1F, 0.6F, -0.011F, 0F));
        PartDefinition p_d277 = p_d276.addOrReplaceChild("d277", CubeListBuilder.create()
                        .texOffs(56, 190).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.21F, 0.4F)
                        .texOffs(65, 190).mirror(false).addBox(-1.7F, 0.726F, -0.22F, 3.4F, 1.774F, 0.44F)
                        .texOffs(105, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.419F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d277.addOrReplaceChild("d278", CubeListBuilder.create()
                        .texOffs(76, 190).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 1.048F, 0.38F)
                        .texOffs(41, 254).mirror(false).addBox(-0.544F, 0.806F, -0.15F, 1.088F, 0.968F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.339F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d279 = p_d173.addOrReplaceChild("d279", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.991F, -4.2F, 5.317F, 0.6F, 0.512F, 0F));
        PartDefinition p_d280 = p_d279.addOrReplaceChild("d280", CubeListBuilder.create()
                        .texOffs(48, 254).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 0.95F, 0.4F)
                        .texOffs(85, 190).mirror(false).addBox(-1.7F, 0.57F, -0.22F, 3.4F, 1.394F, 0.44F)
                        .texOffs(96, 190).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d280.addOrReplaceChild("d281", CubeListBuilder.create()
                        .texOffs(57, 254).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.824F, 0.38F)
                        .texOffs(66, 254).mirror(false).addBox(-0.544F, 0.634F, -0.15F, 1.088F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d282 = p_d173.addOrReplaceChild("d282", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.248F, -4.2F, 3.109F, 0.6F, 1.036F, 0F));
        PartDefinition p_d283 = p_d282.addOrReplaceChild("d283", CubeListBuilder.create()
                        .texOffs(101, 190).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.08F, 0.4F)
                        .texOffs(110, 190).mirror(false).addBox(-1.7F, 0.648F, -0.22F, 3.4F, 1.584F, 0.44F)
                        .texOffs(110, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0.14F));
        p_d283.addOrReplaceChild("d284", CubeListBuilder.create()
                        .texOffs(73, 254).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 0.936F, 0.38F)
                        .texOffs(82, 254).mirror(false).addBox(-0.544F, 0.72F, -0.15F, 1.088F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d285 = p_d173.addOrReplaceChild("d285", CubeListBuilder.create(),
                PartPose.offsetAndRotation(6.1F, -4.2F, 0.068F, 0.6F, 1.56F, 0F));
        PartDefinition p_d286 = p_d285.addOrReplaceChild("d286", CubeListBuilder.create()
                        .texOffs(0, 194).mirror(false).addBox(-1.224F, 0F, -0.2F, 2.448F, 1.21F, 0.4F)
                        .texOffs(9, 194).mirror(false).addBox(-1.7F, 0.726F, -0.22F, 3.4F, 1.774F, 0.44F)
                        .texOffs(115, 148).mirror(false).addBox(-0.238F, 0F, 0.12F, 0.476F, 2.419F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.14F));
        p_d286.addOrReplaceChild("d287", CubeListBuilder.create()
                        .texOffs(20, 194).mirror(false).addBox(-1.224F, 0F, -0.18F, 2.448F, 1.048F, 0.38F)
                        .texOffs(89, 254).mirror(false).addBox(-0.544F, 0.806F, -0.15F, 1.088F, 0.968F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.339F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d288 = p_d173.addOrReplaceChild("d288", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.407F, -6.2F, 4.883F, 0.85F, -6.2F, 0F));
        PartDefinition p_d289 = p_d288.addOrReplaceChild("d289", CubeListBuilder.create()
                        .texOffs(96, 254).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.95F, 0.4F)
                        .texOffs(29, 194).mirror(false).addBox(-1.65F, 0.57F, -0.22F, 3.3F, 1.394F, 0.44F)
                        .texOffs(40, 194).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d289.addOrReplaceChild("d290", CubeListBuilder.create()
                        .texOffs(105, 254).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.824F, 0.38F)
                        .texOffs(114, 254).mirror(false).addBox(-0.528F, 0.634F, -0.15F, 1.056F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d291 = p_d173.addOrReplaceChild("d291", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.2F, -6.2F, 3.711F, 0.85F, -5.572F, 0F));
        PartDefinition p_d292 = p_d291.addOrReplaceChild("d292", CubeListBuilder.create()
                        .texOffs(45, 194).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.08F, 0.4F)
                        .texOffs(54, 194).mirror(false).addBox(-1.65F, 0.648F, -0.22F, 3.3F, 1.584F, 0.44F)
                        .texOffs(120, 148).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d292.addOrReplaceChild("d293", CubeListBuilder.create()
                        .texOffs(0, 257).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.936F, 0.38F)
                        .texOffs(9, 257).mirror(false).addBox(-0.528F, 0.72F, -0.15F, 1.056F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d294 = p_d173.addOrReplaceChild("d294", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.77F, -6.2F, 1.122F, 0.85F, -4.943F, 0F));
        PartDefinition p_d295 = p_d294.addOrReplaceChild("d295", CubeListBuilder.create()
                        .texOffs(65, 194).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.21F, 0.4F)
                        .texOffs(74, 194).mirror(false).addBox(-1.65F, 0.726F, -0.22F, 3.3F, 1.774F, 0.44F)
                        .texOffs(0, 153).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.419F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d295.addOrReplaceChild("d296", CubeListBuilder.create()
                        .texOffs(85, 194).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 1.048F, 0.38F)
                        .texOffs(16, 257).mirror(false).addBox(-0.528F, 0.806F, -0.15F, 1.056F, 0.968F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.339F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d297 = p_d173.addOrReplaceChild("d297", CubeListBuilder.create(),
                PartPose.offsetAndRotation(4.518F, -6.2F, -1.896F, 0.85F, -4.315F, 0F));
        PartDefinition p_d298 = p_d297.addOrReplaceChild("d298", CubeListBuilder.create()
                        .texOffs(23, 257).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.95F, 0.4F)
                        .texOffs(94, 194).mirror(false).addBox(-1.65F, 0.57F, -0.22F, 3.3F, 1.394F, 0.44F)
                        .texOffs(105, 194).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d298.addOrReplaceChild("d299", CubeListBuilder.create()
                        .texOffs(32, 257).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.824F, 0.38F)
                        .texOffs(41, 257).mirror(false).addBox(-0.528F, 0.634F, -0.15F, 1.056F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d300 = p_d173.addOrReplaceChild("d300", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.541F, -6.2F, -4.19F, 0.85F, -3.687F, 0F));
        PartDefinition p_d301 = p_d300.addOrReplaceChild("d301", CubeListBuilder.create()
                        .texOffs(110, 194).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.08F, 0.4F)
                        .texOffs(0, 198).mirror(false).addBox(-1.65F, 0.648F, -0.22F, 3.3F, 1.584F, 0.44F)
                        .texOffs(5, 153).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0.14F));
        p_d301.addOrReplaceChild("d302", CubeListBuilder.create()
                        .texOffs(48, 257).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.936F, 0.38F)
                        .texOffs(57, 257).mirror(false).addBox(-0.528F, 0.72F, -0.15F, 1.056F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d303 = p_d173.addOrReplaceChild("d303", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.407F, -6.2F, -4.883F, 0.85F, -3.058F, 0F));
        PartDefinition p_d304 = p_d303.addOrReplaceChild("d304", CubeListBuilder.create()
                        .texOffs(11, 198).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.21F, 0.4F)
                        .texOffs(20, 198).mirror(false).addBox(-1.65F, 0.726F, -0.22F, 3.3F, 1.774F, 0.44F)
                        .texOffs(10, 153).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.419F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.14F));
        p_d304.addOrReplaceChild("d305", CubeListBuilder.create()
                        .texOffs(31, 198).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 1.048F, 0.38F)
                        .texOffs(64, 257).mirror(false).addBox(-0.528F, 0.806F, -0.15F, 1.056F, 0.968F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.339F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d306 = p_d173.addOrReplaceChild("d306", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.2F, -6.2F, -3.711F, 0.85F, -2.43F, 0F));
        PartDefinition p_d307 = p_d306.addOrReplaceChild("d307", CubeListBuilder.create()
                        .texOffs(71, 257).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.95F, 0.4F)
                        .texOffs(40, 198).mirror(false).addBox(-1.65F, 0.57F, -0.22F, 3.3F, 1.394F, 0.44F)
                        .texOffs(51, 198).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d307.addOrReplaceChild("d308", CubeListBuilder.create()
                        .texOffs(80, 257).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.824F, 0.38F)
                        .texOffs(89, 257).mirror(false).addBox(-0.528F, 0.634F, -0.15F, 1.056F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d309 = p_d173.addOrReplaceChild("d309", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.77F, -6.2F, -1.122F, 0.85F, -1.802F, 0F));
        PartDefinition p_d310 = p_d309.addOrReplaceChild("d310", CubeListBuilder.create()
                        .texOffs(56, 198).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.08F, 0.4F)
                        .texOffs(65, 198).mirror(false).addBox(-1.65F, 0.648F, -0.22F, 3.3F, 1.584F, 0.44F)
                        .texOffs(15, 153).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d310.addOrReplaceChild("d311", CubeListBuilder.create()
                        .texOffs(96, 257).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.936F, 0.38F)
                        .texOffs(105, 257).mirror(false).addBox(-0.528F, 0.72F, -0.15F, 1.056F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d312 = p_d173.addOrReplaceChild("d312", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-4.518F, -6.2F, 1.896F, 0.85F, -1.173F, 0F));
        PartDefinition p_d313 = p_d312.addOrReplaceChild("d313", CubeListBuilder.create()
                        .texOffs(76, 198).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 1.21F, 0.4F)
                        .texOffs(85, 198).mirror(false).addBox(-1.65F, 0.726F, -0.22F, 3.3F, 1.774F, 0.44F)
                        .texOffs(20, 153).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 2.419F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d313.addOrReplaceChild("d314", CubeListBuilder.create()
                        .texOffs(96, 198).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 1.048F, 0.38F)
                        .texOffs(112, 257).mirror(false).addBox(-0.528F, 0.806F, -0.15F, 1.056F, 0.968F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.339F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d315 = p_d173.addOrReplaceChild("d315", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.541F, -6.2F, 4.19F, 0.85F, -0.545F, 0F));
        PartDefinition p_d316 = p_d315.addOrReplaceChild("d316", CubeListBuilder.create()
                        .texOffs(119, 257).mirror(false).addBox(-1.188F, 0F, -0.2F, 2.376F, 0.95F, 0.4F)
                        .texOffs(105, 198).mirror(false).addBox(-1.65F, 0.57F, -0.22F, 3.3F, 1.394F, 0.44F)
                        .texOffs(116, 198).mirror(false).addBox(-0.231F, 0F, 0.12F, 0.462F, 1.901F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d316.addOrReplaceChild("d317", CubeListBuilder.create()
                        .texOffs(0, 260).mirror(false).addBox(-1.188F, 0F, -0.18F, 2.376F, 0.824F, 0.38F)
                        .texOffs(9, 260).mirror(false).addBox(-0.528F, 0.634F, -0.15F, 1.056F, 0.76F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.837F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d318 = p_d173.addOrReplaceChild("d318", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.162F, -7.7F, 0.491F, 1.15F, -7.7F, 0F));
        PartDefinition p_d319 = p_d318.addOrReplaceChild("d319", CubeListBuilder.create()
                        .texOffs(16, 260).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 0.898F, 0.4F)
                        .texOffs(0, 202).mirror(false).addBox(-1.5F, 0.539F, -0.22F, 3F, 1.316F, 0.44F)
                        .texOffs(9, 202).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d319.addOrReplaceChild("d320", CubeListBuilder.create()
                        .texOffs(25, 260).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.778F, 0.38F)
                        .texOffs(34, 260).mirror(false).addBox(-0.48F, 0.598F, -0.15F, 0.96F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d321 = p_d173.addOrReplaceChild("d321", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.889F, -7.7F, 2.583F, 1.15F, -6.915F, 0F));
        PartDefinition p_d322 = p_d321.addOrReplaceChild("d322", CubeListBuilder.create()
                        .texOffs(14, 202).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 1.02F, 0.4F)
                        .texOffs(23, 202).mirror(false).addBox(-1.5F, 0.612F, -0.22F, 3F, 1.496F, 0.44F)
                        .texOffs(25, 153).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 2.04F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d322.addOrReplaceChild("d323", CubeListBuilder.create()
                        .texOffs(39, 260).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.884F, 0.38F)
                        .texOffs(48, 260).mirror(false).addBox(-0.48F, 0.68F, -0.15F, 0.96F, 0.816F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.972F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d324 = p_d173.addOrReplaceChild("d324", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.491F, -7.7F, 3.162F, 1.15F, -6.129F, 0F));
        PartDefinition p_d325 = p_d324.addOrReplaceChild("d325", CubeListBuilder.create()
                        .texOffs(32, 202).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 1.142F, 0.4F)
                        .texOffs(41, 202).mirror(false).addBox(-1.5F, 0.685F, -0.22F, 3F, 1.676F, 0.44F)
                        .texOffs(30, 153).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 2.285F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d325.addOrReplaceChild("d326", CubeListBuilder.create()
                        .texOffs(53, 260).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.99F, 0.38F)
                        .texOffs(62, 260).mirror(false).addBox(-0.48F, 0.762F, -0.15F, 0.96F, 0.914F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.209F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d327 = p_d173.addOrReplaceChild("d327", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.583F, -7.7F, 1.889F, 1.15F, -5.344F, 0F));
        PartDefinition p_d328 = p_d327.addOrReplaceChild("d328", CubeListBuilder.create()
                        .texOffs(67, 260).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 0.898F, 0.4F)
                        .texOffs(50, 202).mirror(false).addBox(-1.5F, 0.539F, -0.22F, 3F, 1.316F, 0.44F)
                        .texOffs(59, 202).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d328.addOrReplaceChild("d329", CubeListBuilder.create()
                        .texOffs(76, 260).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.778F, 0.38F)
                        .texOffs(85, 260).mirror(false).addBox(-0.48F, 0.598F, -0.15F, 0.96F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d330 = p_d173.addOrReplaceChild("d330", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.162F, -7.7F, -0.491F, 1.15F, -4.558F, 0F));
        PartDefinition p_d331 = p_d330.addOrReplaceChild("d331", CubeListBuilder.create()
                        .texOffs(64, 202).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 1.02F, 0.4F)
                        .texOffs(73, 202).mirror(false).addBox(-1.5F, 0.612F, -0.22F, 3F, 1.496F, 0.44F)
                        .texOffs(35, 153).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 2.04F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0.14F));
        p_d331.addOrReplaceChild("d332", CubeListBuilder.create()
                        .texOffs(90, 260).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.884F, 0.38F)
                        .texOffs(99, 260).mirror(false).addBox(-0.48F, 0.68F, -0.15F, 0.96F, 0.816F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.972F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d333 = p_d173.addOrReplaceChild("d333", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.889F, -7.7F, -2.583F, 1.15F, -3.773F, 0F));
        PartDefinition p_d334 = p_d333.addOrReplaceChild("d334", CubeListBuilder.create()
                        .texOffs(82, 202).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 1.142F, 0.4F)
                        .texOffs(91, 202).mirror(false).addBox(-1.5F, 0.685F, -0.22F, 3F, 1.676F, 0.44F)
                        .texOffs(40, 153).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 2.285F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.14F));
        p_d334.addOrReplaceChild("d335", CubeListBuilder.create()
                        .texOffs(104, 260).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.99F, 0.38F)
                        .texOffs(113, 260).mirror(false).addBox(-0.48F, 0.762F, -0.15F, 0.96F, 0.914F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.209F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d336 = p_d173.addOrReplaceChild("d336", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.491F, -7.7F, -3.162F, 1.15F, -2.988F, 0F));
        PartDefinition p_d337 = p_d336.addOrReplaceChild("d337", CubeListBuilder.create()
                        .texOffs(118, 260).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 0.898F, 0.4F)
                        .texOffs(100, 202).mirror(false).addBox(-1.5F, 0.539F, -0.22F, 3F, 1.316F, 0.44F)
                        .texOffs(109, 202).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 1.795F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d337.addOrReplaceChild("d338", CubeListBuilder.create()
                        .texOffs(0, 263).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.778F, 0.38F)
                        .texOffs(9, 263).mirror(false).addBox(-0.48F, 0.598F, -0.15F, 0.96F, 0.718F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.735F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d339 = p_d173.addOrReplaceChild("d339", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.583F, -7.7F, -1.889F, 1.15F, -2.202F, 0F));
        PartDefinition p_d340 = p_d339.addOrReplaceChild("d340", CubeListBuilder.create()
                        .texOffs(114, 202).mirror(false).addBox(-1.08F, 0F, -0.2F, 2.16F, 1.02F, 0.4F)
                        .texOffs(0, 206).mirror(false).addBox(-1.5F, 0.612F, -0.22F, 3F, 1.496F, 0.44F)
                        .texOffs(45, 153).mirror(false).addBox(-0.21F, 0F, 0.12F, 0.42F, 2.04F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d340.addOrReplaceChild("d341", CubeListBuilder.create()
                        .texOffs(14, 263).mirror(false).addBox(-1.08F, 0F, -0.18F, 2.16F, 0.884F, 0.38F)
                        .texOffs(23, 263).mirror(false).addBox(-0.48F, 0.68F, -0.15F, 0.96F, 0.816F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.972F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d342 = p_d173.addOrReplaceChild("d342", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.734F, -8.6F, -0.679F, 1.35F, -8.6F, 0F));
        PartDefinition p_d343 = p_d342.addOrReplaceChild("d343", CubeListBuilder.create()
                        .texOffs(28, 263).mirror(false).addBox(-0.864F, 0F, -0.2F, 1.728F, 0.739F, 0.4F)
                        .texOffs(9, 206).mirror(false).addBox(-1.2F, 0.444F, -0.22F, 2.4F, 1.084F, 0.44F)
                        .texOffs(18, 206).mirror(false).addBox(-0.168F, 0F, 0.12F, 0.336F, 1.478F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0.14F));
        p_d343.addOrReplaceChild("d344", CubeListBuilder.create()
                        .texOffs(35, 263).mirror(false).addBox(-0.864F, 0F, -0.18F, 1.728F, 0.641F, 0.38F)
                        .texOffs(42, 263).mirror(false).addBox(-0.384F, 0.493F, -0.15F, 0.768F, 0.591F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.429F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d345 = p_d173.addOrReplaceChild("d345", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.872F, -8.6F, 0.489F, 1.35F, -7.343F, 0F));
        PartDefinition p_d346 = p_d345.addOrReplaceChild("d346", CubeListBuilder.create()
                        .texOffs(47, 263).mirror(false).addBox(-0.864F, 0F, -0.2F, 1.728F, 0.84F, 0.4F)
                        .texOffs(23, 206).mirror(false).addBox(-1.2F, 0.504F, -0.22F, 2.4F, 1.232F, 0.44F)
                        .texOffs(32, 206).mirror(false).addBox(-0.168F, 0F, 0.12F, 0.336F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, -0.14F));
        p_d346.addOrReplaceChild("d347", CubeListBuilder.create()
                        .texOffs(54, 263).mirror(false).addBox(-0.864F, 0F, -0.18F, 1.728F, 0.728F, 0.38F)
                        .texOffs(61, 263).mirror(false).addBox(-0.384F, 0.56F, -0.15F, 0.768F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.624F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d348 = p_d173.addOrReplaceChild("d348", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.195F, -8.6F, 0.981F, 1.35F, -6.087F, 0F));
        PartDefinition p_d349 = p_d348.addOrReplaceChild("d349", CubeListBuilder.create()
                        .texOffs(66, 263).mirror(false).addBox(-0.864F, 0F, -0.2F, 1.728F, 0.941F, 0.4F)
                        .texOffs(37, 206).mirror(false).addBox(-1.2F, 0.564F, -0.22F, 2.4F, 1.38F, 0.44F)
                        .texOffs(46, 206).mirror(false).addBox(-0.168F, 0F, 0.12F, 0.336F, 1.882F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.14F));
        p_d349.addOrReplaceChild("d350", CubeListBuilder.create()
                        .texOffs(73, 263).mirror(false).addBox(-0.864F, 0F, -0.18F, 1.728F, 0.815F, 0.38F)
                        .texOffs(80, 263).mirror(false).addBox(-0.384F, 0.627F, -0.15F, 0.768F, 0.753F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.819F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d351 = p_d173.addOrReplaceChild("d351", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.993F, -8.6F, 0.117F, 1.35F, -4.83F, 0F));
        PartDefinition p_d352 = p_d351.addOrReplaceChild("d352", CubeListBuilder.create()
                        .texOffs(85, 263).mirror(false).addBox(-0.864F, 0F, -0.2F, 1.728F, 0.739F, 0.4F)
                        .texOffs(51, 206).mirror(false).addBox(-1.2F, 0.444F, -0.22F, 2.4F, 1.084F, 0.44F)
                        .texOffs(60, 206).mirror(false).addBox(-0.168F, 0F, 0.12F, 0.336F, 1.478F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, -0.14F));
        p_d352.addOrReplaceChild("d353", CubeListBuilder.create()
                        .texOffs(92, 263).mirror(false).addBox(-0.864F, 0F, -0.18F, 1.728F, 0.641F, 0.38F)
                        .texOffs(99, 263).mirror(false).addBox(-0.384F, 0.493F, -0.15F, 0.768F, 0.591F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.429F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_d354 = p_d173.addOrReplaceChild("d354", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.419F, -8.6F, -0.908F, 1.35F, -3.573F, 0F));
        PartDefinition p_d355 = p_d354.addOrReplaceChild("d355", CubeListBuilder.create()
                        .texOffs(104, 263).mirror(false).addBox(-0.864F, 0F, -0.2F, 1.728F, 0.84F, 0.4F)
                        .texOffs(65, 206).mirror(false).addBox(-1.2F, 0.504F, -0.22F, 2.4F, 1.232F, 0.44F)
                        .texOffs(74, 206).mirror(false).addBox(-0.168F, 0F, 0.12F, 0.336F, 1.68F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0.14F));
        p_d355.addOrReplaceChild("d356", CubeListBuilder.create()
                        .texOffs(111, 263).mirror(false).addBox(-0.864F, 0F, -0.18F, 1.728F, 0.728F, 0.38F)
                        .texOffs(118, 263).mirror(false).addBox(-0.384F, 0.56F, -0.15F, 0.768F, 0.672F, 0.32F),
                PartPose.offsetAndRotation(0F, 1.624F, 0F, 0.3F, 0F, 0F));
        PartDefinition p_leaf_0 = p_upper_jaw.addOrReplaceChild("leaf_0", CubeListBuilder.create()
                        .texOffs(50, 153).mirror(false).addBox(-0.25F, -2.6F, -0.25F, 0.5F, 2.8F, 0.5F),
                PartPose.offsetAndRotation(-4F, -7.2F, -9F, -0.3F, 0F, 0.6F));
        PartDefinition p_d357 = p_leaf_0.addOrReplaceChild("d357", CubeListBuilder.create()
                        .texOffs(0, 266).mirror(false).addBox(-0.612F, -0.78F, -0.2F, 1.224F, 0.78F, 0.4F)
                        .texOffs(79, 206).mirror(false).addBox(-0.85F, -1.612F, -0.22F, 1.7F, 1.144F, 0.44F)
                        .texOffs(86, 206).mirror(false).addBox(-0.119F, -1.56F, 0.12F, 0.238F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.7F, 0F, -0.75F, 0F, 0F));
        p_d357.addOrReplaceChild("d358", CubeListBuilder.create()
                        .texOffs(7, 266).mirror(false).addBox(-0.612F, -0.676F, -0.18F, 1.224F, 0.676F, 0.38F)
                        .texOffs(14, 266).mirror(false).addBox(-0.272F, -1.144F, -0.15F, 0.544F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.508F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d359 = p_leaf_0.addOrReplaceChild("d359", CubeListBuilder.create()
                        .texOffs(19, 266).mirror(false).addBox(-0.612F, -0.72F, -0.2F, 1.224F, 0.72F, 0.4F)
                        .texOffs(91, 206).mirror(false).addBox(-0.85F, -1.488F, -0.22F, 1.7F, 1.056F, 0.44F)
                        .texOffs(98, 206).mirror(false).addBox(-0.119F, -1.44F, 0.12F, 0.238F, 1.44F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.25F, 0F, -0.75F, 1.7F, 0F));
        p_d359.addOrReplaceChild("d360", CubeListBuilder.create()
                        .texOffs(26, 266).mirror(false).addBox(-0.612F, -0.624F, -0.18F, 1.224F, 0.624F, 0.38F)
                        .texOffs(33, 266).mirror(false).addBox(-0.272F, -1.056F, -0.15F, 0.544F, 0.576F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.392F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d361 = p_leaf_0.addOrReplaceChild("d361", CubeListBuilder.create()
                        .texOffs(38, 266).mirror(false).addBox(-0.612F, -0.66F, -0.2F, 1.224F, 0.66F, 0.4F)
                        .texOffs(45, 266).mirror(false).addBox(-0.85F, -1.364F, -0.22F, 1.7F, 0.968F, 0.44F)
                        .texOffs(103, 206).mirror(false).addBox(-0.119F, -1.32F, 0.12F, 0.238F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.8F, 0F, -0.75F, 3.4F, 0F));
        p_d361.addOrReplaceChild("d362", CubeListBuilder.create()
                        .texOffs(52, 266).mirror(false).addBox(-0.612F, -0.572F, -0.18F, 1.224F, 0.572F, 0.38F)
                        .texOffs(59, 266).mirror(false).addBox(-0.272F, -0.968F, -0.15F, 0.544F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.276F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d363 = p_leaf_0.addOrReplaceChild("d363", CubeListBuilder.create()
                        .texOffs(64, 266).mirror(false).addBox(-0.612F, -0.6F, -0.2F, 1.224F, 0.6F, 0.4F)
                        .texOffs(71, 266).mirror(false).addBox(-0.85F, -1.24F, -0.22F, 1.7F, 0.88F, 0.44F)
                        .texOffs(108, 206).mirror(false).addBox(-0.119F, -1.2F, 0.12F, 0.238F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, -0.75F, 5.1F, 0F));
        p_d363.addOrReplaceChild("d364", CubeListBuilder.create()
                        .texOffs(78, 266).mirror(false).addBox(-0.612F, -0.52F, -0.18F, 1.224F, 0.52F, 0.38F)
                        .texOffs(85, 266).mirror(false).addBox(-0.272F, -0.88F, -0.15F, 0.544F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.16F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_leaf_1 = p_upper_jaw.addOrReplaceChild("leaf_1", CubeListBuilder.create()
                        .texOffs(55, 153).mirror(false).addBox(-0.25F, -2.6F, -0.25F, 0.5F, 2.8F, 0.5F),
                PartPose.offsetAndRotation(3.6F, -7.2F, -4F, 0.2F, 0F, -0.7F));
        PartDefinition p_d365 = p_leaf_1.addOrReplaceChild("d365", CubeListBuilder.create()
                        .texOffs(90, 266).mirror(false).addBox(-0.612F, -0.78F, -0.2F, 1.224F, 0.78F, 0.4F)
                        .texOffs(113, 206).mirror(false).addBox(-0.85F, -1.612F, -0.22F, 1.7F, 1.144F, 0.44F)
                        .texOffs(120, 206).mirror(false).addBox(-0.119F, -1.56F, 0.12F, 0.238F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.7F, 0F, -0.75F, 0F, 0F));
        p_d365.addOrReplaceChild("d366", CubeListBuilder.create()
                        .texOffs(97, 266).mirror(false).addBox(-0.612F, -0.676F, -0.18F, 1.224F, 0.676F, 0.38F)
                        .texOffs(104, 266).mirror(false).addBox(-0.272F, -1.144F, -0.15F, 0.544F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.508F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d367 = p_leaf_1.addOrReplaceChild("d367", CubeListBuilder.create()
                        .texOffs(109, 266).mirror(false).addBox(-0.612F, -0.72F, -0.2F, 1.224F, 0.72F, 0.4F)
                        .texOffs(0, 210).mirror(false).addBox(-0.85F, -1.488F, -0.22F, 1.7F, 1.056F, 0.44F)
                        .texOffs(7, 210).mirror(false).addBox(-0.119F, -1.44F, 0.12F, 0.238F, 1.44F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.25F, 0F, -0.75F, 1.7F, 0F));
        p_d367.addOrReplaceChild("d368", CubeListBuilder.create()
                        .texOffs(116, 266).mirror(false).addBox(-0.612F, -0.624F, -0.18F, 1.224F, 0.624F, 0.38F)
                        .texOffs(123, 266).mirror(false).addBox(-0.272F, -1.056F, -0.15F, 0.544F, 0.576F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.392F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d369 = p_leaf_1.addOrReplaceChild("d369", CubeListBuilder.create()
                        .texOffs(0, 269).mirror(false).addBox(-0.612F, -0.66F, -0.2F, 1.224F, 0.66F, 0.4F)
                        .texOffs(7, 269).mirror(false).addBox(-0.85F, -1.364F, -0.22F, 1.7F, 0.968F, 0.44F)
                        .texOffs(12, 210).mirror(false).addBox(-0.119F, -1.32F, 0.12F, 0.238F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.8F, 0F, -0.75F, 3.4F, 0F));
        p_d369.addOrReplaceChild("d370", CubeListBuilder.create()
                        .texOffs(14, 269).mirror(false).addBox(-0.612F, -0.572F, -0.18F, 1.224F, 0.572F, 0.38F)
                        .texOffs(21, 269).mirror(false).addBox(-0.272F, -0.968F, -0.15F, 0.544F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.276F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d371 = p_leaf_1.addOrReplaceChild("d371", CubeListBuilder.create()
                        .texOffs(26, 269).mirror(false).addBox(-0.612F, -0.6F, -0.2F, 1.224F, 0.6F, 0.4F)
                        .texOffs(33, 269).mirror(false).addBox(-0.85F, -1.24F, -0.22F, 1.7F, 0.88F, 0.44F)
                        .texOffs(17, 210).mirror(false).addBox(-0.119F, -1.2F, 0.12F, 0.238F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, -0.75F, 5.1F, 0F));
        p_d371.addOrReplaceChild("d372", CubeListBuilder.create()
                        .texOffs(40, 269).mirror(false).addBox(-0.612F, -0.52F, -0.18F, 1.224F, 0.52F, 0.38F)
                        .texOffs(47, 269).mirror(false).addBox(-0.272F, -0.88F, -0.15F, 0.544F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.16F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_leaf_2 = p_upper_jaw.addOrReplaceChild("leaf_2", CubeListBuilder.create()
                        .texOffs(60, 153).mirror(false).addBox(-0.25F, -2.6F, -0.25F, 0.5F, 2.8F, 0.5F),
                PartPose.offsetAndRotation(0F, -7.2F, -2F, 0.6F, 0F, 0.1F));
        PartDefinition p_d373 = p_leaf_2.addOrReplaceChild("d373", CubeListBuilder.create()
                        .texOffs(52, 269).mirror(false).addBox(-0.612F, -0.78F, -0.2F, 1.224F, 0.78F, 0.4F)
                        .texOffs(22, 210).mirror(false).addBox(-0.85F, -1.612F, -0.22F, 1.7F, 1.144F, 0.44F)
                        .texOffs(29, 210).mirror(false).addBox(-0.119F, -1.56F, 0.12F, 0.238F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.7F, 0F, -0.75F, 0F, 0F));
        p_d373.addOrReplaceChild("d374", CubeListBuilder.create()
                        .texOffs(59, 269).mirror(false).addBox(-0.612F, -0.676F, -0.18F, 1.224F, 0.676F, 0.38F)
                        .texOffs(66, 269).mirror(false).addBox(-0.272F, -1.144F, -0.15F, 0.544F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.508F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d375 = p_leaf_2.addOrReplaceChild("d375", CubeListBuilder.create()
                        .texOffs(71, 269).mirror(false).addBox(-0.612F, -0.72F, -0.2F, 1.224F, 0.72F, 0.4F)
                        .texOffs(34, 210).mirror(false).addBox(-0.85F, -1.488F, -0.22F, 1.7F, 1.056F, 0.44F)
                        .texOffs(41, 210).mirror(false).addBox(-0.119F, -1.44F, 0.12F, 0.238F, 1.44F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.25F, 0F, -0.75F, 1.7F, 0F));
        p_d375.addOrReplaceChild("d376", CubeListBuilder.create()
                        .texOffs(78, 269).mirror(false).addBox(-0.612F, -0.624F, -0.18F, 1.224F, 0.624F, 0.38F)
                        .texOffs(85, 269).mirror(false).addBox(-0.272F, -1.056F, -0.15F, 0.544F, 0.576F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.392F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d377 = p_leaf_2.addOrReplaceChild("d377", CubeListBuilder.create()
                        .texOffs(90, 269).mirror(false).addBox(-0.612F, -0.66F, -0.2F, 1.224F, 0.66F, 0.4F)
                        .texOffs(97, 269).mirror(false).addBox(-0.85F, -1.364F, -0.22F, 1.7F, 0.968F, 0.44F)
                        .texOffs(46, 210).mirror(false).addBox(-0.119F, -1.32F, 0.12F, 0.238F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.8F, 0F, -0.75F, 3.4F, 0F));
        p_d377.addOrReplaceChild("d378", CubeListBuilder.create()
                        .texOffs(104, 269).mirror(false).addBox(-0.612F, -0.572F, -0.18F, 1.224F, 0.572F, 0.38F)
                        .texOffs(111, 269).mirror(false).addBox(-0.272F, -0.968F, -0.15F, 0.544F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.276F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d379 = p_leaf_2.addOrReplaceChild("d379", CubeListBuilder.create()
                        .texOffs(116, 269).mirror(false).addBox(-0.612F, -0.6F, -0.2F, 1.224F, 0.6F, 0.4F)
                        .texOffs(0, 272).mirror(false).addBox(-0.85F, -1.24F, -0.22F, 1.7F, 0.88F, 0.44F)
                        .texOffs(51, 210).mirror(false).addBox(-0.119F, -1.2F, 0.12F, 0.238F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, -0.75F, 5.1F, 0F));
        p_d379.addOrReplaceChild("d380", CubeListBuilder.create()
                        .texOffs(7, 272).mirror(false).addBox(-0.612F, -0.52F, -0.18F, 1.224F, 0.52F, 0.38F)
                        .texOffs(14, 272).mirror(false).addBox(-0.272F, -0.88F, -0.15F, 0.544F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.16F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_leaf_3 = p_upper_jaw.addOrReplaceChild("leaf_3", CubeListBuilder.create()
                        .texOffs(65, 153).mirror(false).addBox(-0.25F, -2.6F, -0.25F, 0.5F, 2.8F, 0.5F),
                PartPose.offsetAndRotation(-2.4F, -7.2F, -3F, 0.3F, 0F, 0.5F));
        PartDefinition p_d381 = p_leaf_3.addOrReplaceChild("d381", CubeListBuilder.create()
                        .texOffs(19, 272).mirror(false).addBox(-0.612F, -0.78F, -0.2F, 1.224F, 0.78F, 0.4F)
                        .texOffs(56, 210).mirror(false).addBox(-0.85F, -1.612F, -0.22F, 1.7F, 1.144F, 0.44F)
                        .texOffs(63, 210).mirror(false).addBox(-0.119F, -1.56F, 0.12F, 0.238F, 1.56F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.7F, 0F, -0.75F, 0F, 0F));
        p_d381.addOrReplaceChild("d382", CubeListBuilder.create()
                        .texOffs(26, 272).mirror(false).addBox(-0.612F, -0.676F, -0.18F, 1.224F, 0.676F, 0.38F)
                        .texOffs(33, 272).mirror(false).addBox(-0.272F, -1.144F, -0.15F, 0.544F, 0.624F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.508F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d383 = p_leaf_3.addOrReplaceChild("d383", CubeListBuilder.create()
                        .texOffs(38, 272).mirror(false).addBox(-0.612F, -0.72F, -0.2F, 1.224F, 0.72F, 0.4F)
                        .texOffs(68, 210).mirror(false).addBox(-0.85F, -1.488F, -0.22F, 1.7F, 1.056F, 0.44F)
                        .texOffs(75, 210).mirror(false).addBox(-0.119F, -1.44F, 0.12F, 0.238F, 1.44F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.25F, 0F, -0.75F, 1.7F, 0F));
        p_d383.addOrReplaceChild("d384", CubeListBuilder.create()
                        .texOffs(45, 272).mirror(false).addBox(-0.612F, -0.624F, -0.18F, 1.224F, 0.624F, 0.38F)
                        .texOffs(52, 272).mirror(false).addBox(-0.272F, -1.056F, -0.15F, 0.544F, 0.576F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.392F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d385 = p_leaf_3.addOrReplaceChild("d385", CubeListBuilder.create()
                        .texOffs(57, 272).mirror(false).addBox(-0.612F, -0.66F, -0.2F, 1.224F, 0.66F, 0.4F)
                        .texOffs(64, 272).mirror(false).addBox(-0.85F, -1.364F, -0.22F, 1.7F, 0.968F, 0.44F)
                        .texOffs(80, 210).mirror(false).addBox(-0.119F, -1.32F, 0.12F, 0.238F, 1.32F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.8F, 0F, -0.75F, 3.4F, 0F));
        p_d385.addOrReplaceChild("d386", CubeListBuilder.create()
                        .texOffs(71, 272).mirror(false).addBox(-0.612F, -0.572F, -0.18F, 1.224F, 0.572F, 0.38F)
                        .texOffs(78, 272).mirror(false).addBox(-0.272F, -0.968F, -0.15F, 0.544F, 0.528F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.276F, 0F, -0.3F, 0F, 0F));
        PartDefinition p_d387 = p_leaf_3.addOrReplaceChild("d387", CubeListBuilder.create()
                        .texOffs(83, 272).mirror(false).addBox(-0.612F, -0.6F, -0.2F, 1.224F, 0.6F, 0.4F)
                        .texOffs(90, 272).mirror(false).addBox(-0.85F, -1.24F, -0.22F, 1.7F, 0.88F, 0.44F)
                        .texOffs(85, 210).mirror(false).addBox(-0.119F, -1.2F, 0.12F, 0.238F, 1.2F, 0.25F),
                PartPose.offsetAndRotation(0F, -2.35F, 0F, -0.75F, 5.1F, 0F));
        p_d387.addOrReplaceChild("d388", CubeListBuilder.create()
                        .texOffs(97, 272).mirror(false).addBox(-0.612F, -0.52F, -0.18F, 1.224F, 0.52F, 0.38F)
                        .texOffs(104, 272).mirror(false).addBox(-0.272F, -0.88F, -0.15F, 0.544F, 0.48F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.16F, 0F, -0.3F, 0F, 0F));
        p_upper_jaw.addOrReplaceChild("d389", CubeListBuilder.create()
                        .texOffs(109, 272).mirror(false).addBox(-0.65F, -0.829F, 0.271F, 1.3F, 0.858F, 0.858F)
                        .texOffs(90, 210).mirror(false).addBox(-0.429F, -1.05F, 0.271F, 0.858F, 1.3F, 0.858F)
                        .texOffs(95, 210).mirror(false).addBox(-0.429F, -0.829F, 0.05F, 0.858F, 0.858F, 1.3F)
                        .texOffs(116, 272).mirror(false).addBox(-0.046F, -1.129F, -0.782F, 1.3F, 0.858F, 0.858F)
                        .texOffs(102, 210).mirror(false).addBox(0.175F, -1.35F, -0.782F, 0.858F, 1.3F, 0.858F)
                        .texOffs(107, 210).mirror(false).addBox(0.175F, -1.129F, -1.003F, 0.858F, 0.858F, 1.3F)
                        .texOffs(0, 275).mirror(false).addBox(-1.26F, -1.429F, -0.772F, 1.3F, 0.858F, 0.858F)
                        .texOffs(114, 210).mirror(false).addBox(-1.039F, -1.65F, -0.772F, 0.858F, 1.3F, 0.858F)
                        .texOffs(119, 210).mirror(false).addBox(-1.039F, -1.429F, -0.993F, 0.858F, 0.858F, 1.3F),
                PartPose.offsetAndRotation(2.6F, -8F, -8.6F, 0F, 0F, 0F));
        p_upper_jaw.addOrReplaceChild("d390", CubeListBuilder.create()
                        .texOffs(7, 275).mirror(false).addBox(-0.65F, -0.829F, 0.271F, 1.3F, 0.858F, 0.858F)
                        .texOffs(0, 214).mirror(false).addBox(-0.429F, -1.05F, 0.271F, 0.858F, 1.3F, 0.858F)
                        .texOffs(5, 214).mirror(false).addBox(-0.429F, -0.829F, 0.05F, 0.858F, 0.858F, 1.3F)
                        .texOffs(14, 275).mirror(false).addBox(-0.046F, -1.129F, -0.782F, 1.3F, 0.858F, 0.858F)
                        .texOffs(12, 214).mirror(false).addBox(0.175F, -1.35F, -0.782F, 0.858F, 1.3F, 0.858F)
                        .texOffs(17, 214).mirror(false).addBox(0.175F, -1.129F, -1.003F, 0.858F, 0.858F, 1.3F)
                        .texOffs(21, 275).mirror(false).addBox(-1.26F, -1.429F, -0.772F, 1.3F, 0.858F, 0.858F)
                        .texOffs(24, 214).mirror(false).addBox(-1.039F, -1.65F, -0.772F, 0.858F, 1.3F, 0.858F)
                        .texOffs(29, 214).mirror(false).addBox(-1.039F, -1.429F, -0.993F, 0.858F, 0.858F, 1.3F),
                PartPose.offsetAndRotation(-2.2F, -8F, -5.2F, 0F, 0F, 0F));
        p_upper_jaw.addOrReplaceChild("d391", CubeListBuilder.create()
                        .texOffs(28, 275).mirror(false).addBox(-0.65F, -0.829F, 0.271F, 1.3F, 0.858F, 0.858F)
                        .texOffs(36, 214).mirror(false).addBox(-0.429F, -1.05F, 0.271F, 0.858F, 1.3F, 0.858F)
                        .texOffs(41, 214).mirror(false).addBox(-0.429F, -0.829F, 0.05F, 0.858F, 0.858F, 1.3F)
                        .texOffs(35, 275).mirror(false).addBox(-0.046F, -1.129F, -0.782F, 1.3F, 0.858F, 0.858F)
                        .texOffs(48, 214).mirror(false).addBox(0.175F, -1.35F, -0.782F, 0.858F, 1.3F, 0.858F)
                        .texOffs(53, 214).mirror(false).addBox(0.175F, -1.129F, -1.003F, 0.858F, 0.858F, 1.3F)
                        .texOffs(42, 275).mirror(false).addBox(-1.26F, -1.429F, -0.772F, 1.3F, 0.858F, 0.858F)
                        .texOffs(60, 214).mirror(false).addBox(-1.039F, -1.65F, -0.772F, 0.858F, 1.3F, 0.858F)
                        .texOffs(65, 214).mirror(false).addBox(-1.039F, -1.429F, -0.993F, 0.858F, 0.858F, 1.3F),
                PartPose.offsetAndRotation(3.4F, -8F, -3.6F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 512);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SnapjawEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        for (int i = 0; i < leaves.length; i++) {
            leaves[i].zRot += Mth.sin(ageInTicks * 0.07F + i * 1.7F) * 0.06F;   // wind in the leaves
        }
        if (!entity.isRevealed()) return;   // just a bush

        float breath = Mth.sin(ageInTicks * 0.15F);
        stalk.y -= 2.5F;
        upper.xRot -= 0.3F + breath * 0.08F;
        stalk.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        float amt = Math.min(1F, limbSwingAmount);
        stalk.zRot += Mth.sin(limbSwing * 0.9F) * 0.15F * amt;      // it waddles on its roots
        base.y -= Math.abs(Mth.sin(limbSwing * 0.9F)) * 1.2F * amt;

        PlantPoses.Drive d = PlantPoses.drive(entity, ageInTicks);
        // anticipation: gape wide, rear back. strike: snap shut, lunge forward
        upper.xRot += -0.9F * d.wind() + (0.3F + breath * 0.08F) * d.hit();
        stalk.xRot += -0.35F * d.wind() + 0.45F * d.hit();
        stalk.z += 2.5F * d.wind() - 3.0F * d.hit();
        lower.xRot += 0.1F * d.wind();
        upper.xRot -= 0.5F * d.stagger();
        stalk.xRot -= 0.4F * d.stagger();
    }
}
