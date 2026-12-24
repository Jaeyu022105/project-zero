package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.SpitbloomEntity;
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
 * Spitbloom (DESIGN-DOCUMENT §22f), built in {@code tools/mobs/plants.py}: a turret flower. Its stem sways and
 * its head tracks the target. Before it spits, the stem bends back, the pod swells and the petals flare; then the
 * stem whips forward and the pod squeezes the seed out of its mouth.
 */
public class SpitbloomModel extends HierarchicalModel<SpitbloomEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("spitbloom"), "main");

    final ModelPart root, head, mouth;
    final ModelPart[] stem = new ModelPart[3];
    final ModelPart[] petals = new ModelPart[6];
    final ModelPart[] leaves = new ModelPart[4];

    public SpitbloomModel(ModelPart root) {
        this.root = root;
        ModelPart base = root.getChild("base");
        stem[0] = base.getChild("stem");
        stem[1] = stem[0].getChild("stem_2");
        stem[2] = stem[1].getChild("stem_3");
        head = stem[2].getChild("head");
        mouth = head.getChild("mouth");
        for (int i = 0; i < 6; i++) petals[i] = head.getChild("petal_" + i);
        for (int i = 0; i < 4; i++) leaves[i] = base.getChild("leaf_" + i);
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/plants.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 87).mirror(false).addBox(-3F, -2F, -1.35F, 6F, 2F, 2.7F)
                        .texOffs(21, 22).mirror(false).addBox(-1.35F, -2F, -3F, 2.7F, 2F, 6F)
                        .texOffs(25, 41).mirror(false).addBox(-2.28F, -2F, -2.28F, 4.56F, 2F, 4.56F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        p_base.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(18, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.76F, 2.91F, 0F, 0F, 0F));
        p_base.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(23, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(2.058F, -1.76F, 2.058F, 0F, 0.785F, 0F));
        p_base.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(28, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(2.91F, -1.76F, 0F, 0F, 1.571F, 0F));
        p_base.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(33, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(2.058F, -1.76F, -2.058F, 0F, 2.356F, 0F));
        p_base.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(38, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(0F, -1.76F, -2.91F, 0F, 3.142F, 0F));
        p_base.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(43, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(-2.058F, -1.76F, -2.058F, 0F, 3.927F, 0F));
        p_base.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(48, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(-2.91F, -1.76F, 0F, 0F, 4.712F, 0F));
        p_base.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(53, 246).mirror(false).addBox(-0.39F, 0F, -0.2F, 0.78F, 1.52F, 0.5F),
                PartPose.offsetAndRotation(-2.058F, -1.76F, 2.058F, 0F, 5.498F, 0F));
        PartDefinition p_d8 = p_base.addOrReplaceChild("d8", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.355F, -1.1F, 1.981F, 0F, 0.6F, 0F));
        PartDefinition p_d9 = p_d8.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(19, 87).mirror(false).addBox(-0.75F, -0.75F, -0.3F, 1.5F, 1.5F, 2.7F)
                        .texOffs(0, 141).mirror(false).addBox(-0.42F, -0.93F, 0F, 0.6F, 0.45F, 2.04F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_d10 = p_d9.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(9, 141).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(18, 141).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.3F, 0.25F, 0F));
        p_d10.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(58, 246).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 1.9F)
                        .texOffs(0, 251).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.36F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.24F, -0.25F, 0F));
        PartDefinition p_d12 = p_base.addOrReplaceChild("d12", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.303F, -1.1F, -0.677F, 0F, 1.857F, 0F));
        PartDefinition p_d13 = p_d12.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(30, 87).mirror(false).addBox(-0.75F, -0.75F, -0.3F, 1.5F, 1.5F, 2.7F)
                        .texOffs(27, 141).mirror(false).addBox(-0.42F, -0.93F, 0F, 0.6F, 0.45F, 2.04F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_d14 = p_d13.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(36, 141).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(45, 141).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.3F, 0.25F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(7, 251).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 1.9F)
                        .texOffs(14, 251).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.36F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.24F, -0.25F, 0F));
        PartDefinition p_d16 = p_base.addOrReplaceChild("d16", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.068F, -1.1F, -2.399F, 0F, 3.113F, 0F));
        PartDefinition p_d17 = p_d16.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(41, 87).mirror(false).addBox(-0.75F, -0.75F, -0.3F, 1.5F, 1.5F, 2.7F)
                        .texOffs(54, 141).mirror(false).addBox(-0.42F, -0.93F, 0F, 0.6F, 0.45F, 2.04F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_d18 = p_d17.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(0, 146).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(9, 146).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.3F, 0.25F, 0F));
        p_d18.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(21, 251).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 1.9F)
                        .texOffs(28, 251).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.36F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.24F, -0.25F, 0F));
        PartDefinition p_d20 = p_base.addOrReplaceChild("d20", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.261F, -1.1F, -0.806F, 0F, 4.37F, 0F));
        PartDefinition p_d21 = p_d20.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(52, 87).mirror(false).addBox(-0.75F, -0.75F, -0.3F, 1.5F, 1.5F, 2.7F)
                        .texOffs(18, 146).mirror(false).addBox(-0.42F, -0.93F, 0F, 0.6F, 0.45F, 2.04F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_d22 = p_d21.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(27, 146).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(36, 146).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.3F, 0.25F, 0F));
        p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(35, 251).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 1.9F)
                        .texOffs(42, 251).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.36F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.24F, -0.25F, 0F));
        PartDefinition p_d24 = p_base.addOrReplaceChild("d24", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.465F, -1.1F, 1.901F, 0F, 5.627F, 0F));
        PartDefinition p_d25 = p_d24.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(0, 93).mirror(false).addBox(-0.75F, -0.75F, -0.3F, 1.5F, 1.5F, 2.7F)
                        .texOffs(45, 146).mirror(false).addBox(-0.42F, -0.93F, 0F, 0.6F, 0.45F, 2.04F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_d26 = p_d25.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(54, 146).mirror(false).addBox(-0.5F, -0.5F, -0.3F, 1F, 1F, 2.7F)
                        .texOffs(0, 151).mirror(false).addBox(-0.28F, -0.62F, 0F, 0.4F, 0.3F, 2.04F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, -0.3F, 0.25F, 0F));
        p_d26.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(49, 251).mirror(false).addBox(-0.3F, -0.3F, -0.3F, 0.6F, 0.6F, 1.9F)
                        .texOffs(56, 251).mirror(false).addBox(-0.168F, -0.372F, 0F, 0.24F, 0.18F, 1.36F),
                PartPose.offsetAndRotation(0F, 0.05F, 2.4F, 0.24F, -0.25F, 0F));
        PartDefinition p_leaf_0 = p_base.addOrReplaceChild("leaf_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.7F, 0F, 0.45F, 0.3F, 0F));
        PartDefinition p_d28 = p_leaf_0.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(11, 93).mirror(false).addBox(-1.3F, -0.2F, -3.6F, 2.6F, 0.5F, 3.8F)
                        .texOffs(26, 93).mirror(false).addBox(-0.3F, -0.5F, -3.6F, 0.6F, 0.45F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.5F, -0.95F, 0F, 0F));
        PartDefinition p_d29 = p_d28.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(0, 66).mirror(false).addBox(-2.5F, -0.2F, -4F, 5F, 0.5F, 4.2F)
                        .texOffs(37, 93).mirror(false).addBox(-0.3F, -0.5F, -4F, 0.6F, 0.45F, 4F),
                PartPose.offsetAndRotation(0F, 0F, -3.4F, 0.5F, 0F, 0F));
        p_d29.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(9, 151).mirror(false).addBox(-1.8F, -0.2F, -2.4F, 3.6F, 0.45F, 2.6F)
                        .texOffs(0, 255).mirror(false).addBox(-0.8F, -0.18F, -3.8F, 1.6F, 0.4F, 1.6F)
                        .texOffs(24, 151).mirror(false).addBox(-0.3F, -0.5F, -3F, 0.6F, 0.45F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -3.8F, 0.55F, 0F, 0F));
        p_d29.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(33, 151).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -0.4F, 0F, 0.9F, 0F));
        p_d29.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(9, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -0.5F, 0F, -0.7F, 0F));
        p_d29.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(42, 151).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -1.4F, 0F, 0.9F, 0F));
        p_d29.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(14, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -1.5F, 0F, -0.7F, 0F));
        p_d29.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(51, 151).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -2.4F, 0F, 0.9F, 0F));
        p_d29.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(19, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -2.5F, 0F, -0.7F, 0F));
        p_d29.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(0, 156).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -3.4F, 0F, 0.9F, 0F));
        p_d29.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(24, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -3.5F, 0F, -0.7F, 0F));
        p_d29.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(9, 156).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -0.4F, 0F, -0.9F, 0F));
        p_d29.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(29, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -0.5F, 0F, 0.7F, 0F));
        p_d29.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(18, 156).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -1.4F, 0F, -0.9F, 0F));
        p_d29.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(34, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -1.5F, 0F, 0.7F, 0F));
        p_d29.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(27, 156).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -2.4F, 0F, -0.9F, 0F));
        p_d29.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(39, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -2.5F, 0F, 0.7F, 0F));
        p_d29.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(36, 156).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -3.4F, 0F, -0.9F, 0F));
        p_d29.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(44, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -3.5F, 0F, 0.7F, 0F));
        PartDefinition p_leaf_1 = p_base.addOrReplaceChild("leaf_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.7F, 0F, 0.45F, 1.9F, 0F));
        PartDefinition p_d47 = p_leaf_1.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(48, 93).mirror(false).addBox(-1.3F, -0.2F, -3.6F, 2.6F, 0.5F, 3.8F)
                        .texOffs(0, 99).mirror(false).addBox(-0.3F, -0.5F, -3.6F, 0.6F, 0.45F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.5F, -0.95F, 0F, 0F));
        PartDefinition p_d48 = p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(21, 66).mirror(false).addBox(-2.5F, -0.2F, -4F, 5F, 0.5F, 4.2F)
                        .texOffs(11, 99).mirror(false).addBox(-0.3F, -0.5F, -4F, 0.6F, 0.45F, 4F),
                PartPose.offsetAndRotation(0F, 0F, -3.4F, 0.5F, 0F, 0F));
        p_d48.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(45, 156).mirror(false).addBox(-1.8F, -0.2F, -2.4F, 3.6F, 0.45F, 2.6F)
                        .texOffs(9, 255).mirror(false).addBox(-0.8F, -0.18F, -3.8F, 1.6F, 0.4F, 1.6F)
                        .texOffs(0, 161).mirror(false).addBox(-0.3F, -0.5F, -3F, 0.6F, 0.45F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -3.8F, 0.55F, 0F, 0F));
        p_d48.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(9, 161).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -0.4F, 0F, 0.9F, 0F));
        p_d48.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(49, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -0.5F, 0F, -0.7F, 0F));
        p_d48.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(18, 161).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -1.4F, 0F, 0.9F, 0F));
        p_d48.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(54, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -1.5F, 0F, -0.7F, 0F));
        p_d48.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(27, 161).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -2.4F, 0F, 0.9F, 0F));
        p_d48.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(59, 295).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -2.5F, 0F, -0.7F, 0F));
        p_d48.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(36, 161).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -3.4F, 0F, 0.9F, 0F));
        p_d48.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(0, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -3.5F, 0F, -0.7F, 0F));
        p_d48.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(45, 161).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -0.4F, 0F, -0.9F, 0F));
        p_d48.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(5, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -0.5F, 0F, 0.7F, 0F));
        p_d48.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(54, 161).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -1.4F, 0F, -0.9F, 0F));
        p_d48.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(10, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -1.5F, 0F, 0.7F, 0F));
        p_d48.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(0, 166).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -2.4F, 0F, -0.9F, 0F));
        p_d48.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(15, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -2.5F, 0F, 0.7F, 0F));
        p_d48.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(9, 166).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -3.4F, 0F, -0.9F, 0F));
        p_d48.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(20, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -3.5F, 0F, 0.7F, 0F));
        PartDefinition p_leaf_2 = p_base.addOrReplaceChild("leaf_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.7F, 0F, 0.45F, 3.4F, 0F));
        PartDefinition p_d66 = p_leaf_2.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(22, 99).mirror(false).addBox(-1.3F, -0.2F, -3.6F, 2.6F, 0.5F, 3.8F)
                        .texOffs(37, 99).mirror(false).addBox(-0.3F, -0.5F, -3.6F, 0.6F, 0.45F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.5F, -0.95F, 0F, 0F));
        PartDefinition p_d67 = p_d66.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(42, 66).mirror(false).addBox(-2.5F, -0.2F, -4F, 5F, 0.5F, 4.2F)
                        .texOffs(48, 99).mirror(false).addBox(-0.3F, -0.5F, -4F, 0.6F, 0.45F, 4F),
                PartPose.offsetAndRotation(0F, 0F, -3.4F, 0.5F, 0F, 0F));
        p_d67.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(18, 166).mirror(false).addBox(-1.8F, -0.2F, -2.4F, 3.6F, 0.45F, 2.6F)
                        .texOffs(18, 255).mirror(false).addBox(-0.8F, -0.18F, -3.8F, 1.6F, 0.4F, 1.6F)
                        .texOffs(33, 166).mirror(false).addBox(-0.3F, -0.5F, -3F, 0.6F, 0.45F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -3.8F, 0.55F, 0F, 0F));
        p_d67.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(42, 166).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -0.4F, 0F, 0.9F, 0F));
        p_d67.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(25, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -0.5F, 0F, -0.7F, 0F));
        p_d67.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(51, 166).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -1.4F, 0F, 0.9F, 0F));
        p_d67.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(30, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -1.5F, 0F, -0.7F, 0F));
        p_d67.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(0, 171).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -2.4F, 0F, 0.9F, 0F));
        p_d67.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(35, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -2.5F, 0F, -0.7F, 0F));
        p_d67.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(9, 171).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -3.4F, 0F, 0.9F, 0F));
        p_d67.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(40, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -3.5F, 0F, -0.7F, 0F));
        p_d67.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(18, 171).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -0.4F, 0F, -0.9F, 0F));
        p_d67.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(45, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -0.5F, 0F, 0.7F, 0F));
        p_d67.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(27, 171).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -1.4F, 0F, -0.9F, 0F));
        p_d67.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(50, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -1.5F, 0F, 0.7F, 0F));
        p_d67.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(36, 171).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -2.4F, 0F, -0.9F, 0F));
        p_d67.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(55, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -2.5F, 0F, 0.7F, 0F));
        p_d67.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(45, 171).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -3.4F, 0F, -0.9F, 0F));
        p_d67.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(60, 299).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -3.5F, 0F, 0.7F, 0F));
        PartDefinition p_leaf_3 = p_base.addOrReplaceChild("leaf_3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1.7F, 0F, 0.45F, 5F, 0F));
        PartDefinition p_d85 = p_leaf_3.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(0, 105).mirror(false).addBox(-1.3F, -0.2F, -3.6F, 2.6F, 0.5F, 3.8F)
                        .texOffs(15, 105).mirror(false).addBox(-0.3F, -0.5F, -3.6F, 0.6F, 0.45F, 3.6F),
                PartPose.offsetAndRotation(0F, 0F, -1.5F, -0.95F, 0F, 0F));
        PartDefinition p_d86 = p_d85.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(0, 73).mirror(false).addBox(-2.5F, -0.2F, -4F, 5F, 0.5F, 4.2F)
                        .texOffs(26, 105).mirror(false).addBox(-0.3F, -0.5F, -4F, 0.6F, 0.45F, 4F),
                PartPose.offsetAndRotation(0F, 0F, -3.4F, 0.5F, 0F, 0F));
        p_d86.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(0, 176).mirror(false).addBox(-1.8F, -0.2F, -2.4F, 3.6F, 0.45F, 2.6F)
                        .texOffs(27, 255).mirror(false).addBox(-0.8F, -0.18F, -3.8F, 1.6F, 0.4F, 1.6F)
                        .texOffs(15, 176).mirror(false).addBox(-0.3F, -0.5F, -3F, 0.6F, 0.45F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -3.8F, 0.55F, 0F, 0F));
        p_d86.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(24, 176).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -0.4F, 0F, 0.9F, 0F));
        p_d86.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(0, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -0.5F, 0F, -0.7F, 0F));
        p_d86.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(33, 176).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -1.4F, 0F, 0.9F, 0F));
        p_d86.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(5, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -1.5F, 0F, -0.7F, 0F));
        p_d86.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(42, 176).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -2.4F, 0F, 0.9F, 0F));
        p_d86.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(10, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -2.5F, 0F, -0.7F, 0F));
        p_d86.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(51, 176).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(0.2F, -0.3F, -3.4F, 0F, 0.9F, 0F));
        p_d86.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(15, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(2.4F, 0F, -3.5F, 0F, -0.7F, 0F));
        p_d86.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(0, 181).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -0.4F, 0F, -0.9F, 0F));
        p_d86.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(20, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -0.5F, 0F, 0.7F, 0F));
        p_d86.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(9, 181).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -1.4F, 0F, -0.9F, 0F));
        p_d86.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(25, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -1.5F, 0F, 0.7F, 0F));
        p_d86.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(18, 181).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -2.4F, 0F, -0.9F, 0F));
        p_d86.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(30, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -2.5F, 0F, 0.7F, 0F));
        p_d86.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(27, 181).mirror(false).addBox(-0.12F, -0.1F, -2.6F, 0.24F, 0.25F, 2.6F),
                PartPose.offsetAndRotation(-0.2F, -0.3F, -3.4F, 0F, -0.9F, 0F));
        p_d86.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(35, 302).mirror(false).addBox(-0.4F, -0.15F, -0.9F, 0.8F, 0.4F, 0.9F),
                PartPose.offsetAndRotation(-2.4F, 0F, -3.5F, 0F, 0.7F, 0F));
        PartDefinition p_stem = p_base.addOrReplaceChild("stem", CubeListBuilder.create()
                        .texOffs(46, 41).mirror(false).addBox(-1.768F, -4.6F, -0.796F, 3.536F, 4.9F, 1.591F)
                        .texOffs(25, 0).mirror(false).addBox(-0.796F, -4.6F, -1.768F, 1.591F, 4.9F, 3.536F)
                        .texOffs(40, 22).mirror(false).addBox(-1.344F, -4.6F, -1.344F, 2.687F, 4.9F, 2.687F)
                        .texOffs(36, 255).mirror(false).addBox(-2.04F, -4.6F, -0.918F, 4.08F, 0.8F, 1.836F)
                        .texOffs(21, 73).mirror(false).addBox(-0.918F, -4.6F, -2.04F, 1.836F, 0.8F, 4.08F)
                        .texOffs(37, 105).mirror(false).addBox(-1.55F, -4.6F, -1.55F, 3.101F, 0.8F, 3.101F),
                PartPose.offsetAndRotation(0F, -1.5F, 0F, 0.05F, 0F, 0F));
        p_stem.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(54, 105).mirror(false).addBox(-0.23F, 0F, -0.2F, 0.46F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(0F, -4.012F, 1.715F, 0F, 0F, 0F));
        p_stem.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(59, 105).mirror(false).addBox(-0.23F, 0F, -0.2F, 0.46F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(1.341F, -4.012F, 1.069F, 0F, 0.898F, 0F));
        p_stem.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(0, 111).mirror(false).addBox(-0.23F, 0F, -0.2F, 0.46F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(1.672F, -4.012F, -0.382F, 0F, 1.795F, 0F));
        p_stem.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(5, 111).mirror(false).addBox(-0.23F, 0F, -0.2F, 0.46F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(0.744F, -4.012F, -1.545F, 0F, 2.693F, 0F));
        p_stem.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(10, 111).mirror(false).addBox(-0.23F, 0F, -0.2F, 0.46F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(-0.744F, -4.012F, -1.545F, 0F, 3.59F, 0F));
        p_stem.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(15, 111).mirror(false).addBox(-0.23F, 0F, -0.2F, 0.46F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(-1.672F, -4.012F, -0.382F, 0F, 4.488F, 0F));
        p_stem.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(20, 111).mirror(false).addBox(-0.23F, 0F, -0.2F, 0.46F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(-1.341F, -4.012F, 1.069F, 0F, 5.386F, 0F));
        PartDefinition p_d111 = p_stem.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(51, 255).mirror(false).addBox(-0.72F, -1.32F, -0.2F, 1.44F, 1.32F, 0.4F)
                        .texOffs(58, 255).mirror(false).addBox(-1F, -2.728F, -0.22F, 2F, 1.936F, 0.44F)
                        .texOffs(36, 181).mirror(false).addBox(-0.14F, -2.64F, 0.12F, 0.28F, 2.64F, 0.25F),
                PartPose.offsetAndRotation(0F, -4.1F, 0F, -0.95F, 1.2F, 0F));
        p_d111.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(0, 259).mirror(false).addBox(-0.72F, -1.144F, -0.18F, 1.44F, 1.144F, 0.38F)
                        .texOffs(7, 259).mirror(false).addBox(-0.32F, -1.936F, -0.15F, 0.64F, 1.056F, 0.32F),
                PartPose.offsetAndRotation(0F, -2.552F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_d113 = p_stem.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(12, 259).mirror(false).addBox(-0.72F, -1.32F, -0.2F, 1.44F, 1.32F, 0.4F)
                        .texOffs(19, 259).mirror(false).addBox(-1F, -2.728F, -0.22F, 2F, 1.936F, 0.44F)
                        .texOffs(41, 181).mirror(false).addBox(-0.14F, -2.64F, 0.12F, 0.28F, 2.64F, 0.25F),
                PartPose.offsetAndRotation(0F, -4.1F, 0F, -0.95F, 4.1F, 0F));
        p_d113.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(26, 259).mirror(false).addBox(-0.72F, -1.144F, -0.18F, 1.44F, 1.144F, 0.38F)
                        .texOffs(33, 259).mirror(false).addBox(-0.32F, -1.936F, -0.15F, 0.64F, 1.056F, 0.32F),
                PartPose.offsetAndRotation(0F, -2.552F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_d115 = p_stem.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(40, 302).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(45, 302).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(0.815F, -1.125F, 1.492F, -1.15F, 0.5F, 0F));
        p_d115.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(50, 302).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d117 = p_stem.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(55, 302).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(60, 302).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(0.876F, -2.025F, -1.457F, -1.15F, 2.6F, 0F));
        p_d117.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(0, 305).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d119 = p_stem.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(5, 305).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(10, 305).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(-1.7F, -2.925F, -0.021F, -1.15F, 4.7F, 0F));
        p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(15, 305).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_stem_2 = p_stem.addOrReplaceChild("stem_2", CubeListBuilder.create()
                        .texOffs(0, 50).mirror(false).addBox(-1.56F, -4.6F, -0.702F, 3.12F, 4.9F, 1.404F)
                        .texOffs(38, 0).mirror(false).addBox(-0.702F, -4.6F, -1.56F, 1.404F, 4.9F, 3.12F)
                        .texOffs(0, 32).mirror(false).addBox(-1.186F, -4.6F, -1.186F, 2.371F, 4.9F, 2.371F)
                        .texOffs(38, 259).mirror(false).addBox(-1.8F, -4.6F, -0.81F, 3.6F, 0.8F, 1.62F)
                        .texOffs(25, 111).mirror(false).addBox(-0.81F, -4.6F, -1.8F, 1.62F, 0.8F, 3.6F)
                        .texOffs(46, 181).mirror(false).addBox(-1.368F, -4.6F, -1.368F, 2.736F, 0.8F, 2.736F),
                PartPose.offsetAndRotation(0F, -4.3F, 0F, -0.08F, 0F, 0F));
        p_stem_2.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(38, 111).mirror(false).addBox(-0.203F, 0F, -0.2F, 0.406F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(0F, -4.012F, 1.513F, 0F, 0F, 0F));
        p_stem_2.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(43, 111).mirror(false).addBox(-0.203F, 0F, -0.2F, 0.406F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(1.183F, -4.012F, 0.943F, 0F, 0.898F, 0F));
        p_stem_2.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(48, 111).mirror(false).addBox(-0.203F, 0F, -0.2F, 0.406F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(1.475F, -4.012F, -0.337F, 0F, 1.795F, 0F));
        p_stem_2.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(53, 111).mirror(false).addBox(-0.203F, 0F, -0.2F, 0.406F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(0.657F, -4.012F, -1.363F, 0F, 2.693F, 0F));
        p_stem_2.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(58, 111).mirror(false).addBox(-0.203F, 0F, -0.2F, 0.406F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(-0.657F, -4.012F, -1.363F, 0F, 3.59F, 0F));
        p_stem_2.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(0, 117).mirror(false).addBox(-0.203F, 0F, -0.2F, 0.406F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(-1.475F, -4.012F, -0.337F, 0F, 4.488F, 0F));
        p_stem_2.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(5, 117).mirror(false).addBox(-0.203F, 0F, -0.2F, 0.406F, 3.724F, 0.5F),
                PartPose.offsetAndRotation(-1.183F, -4.012F, 0.943F, 0F, 5.386F, 0F));
        PartDefinition p_d128 = p_stem_2.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(51, 259).mirror(false).addBox(-0.63F, -1.14F, -0.2F, 1.26F, 1.14F, 0.4F)
                        .texOffs(58, 259).mirror(false).addBox(-0.875F, -2.356F, -0.22F, 1.75F, 1.672F, 0.44F)
                        .texOffs(59, 181).mirror(false).addBox(-0.123F, -2.28F, 0.12F, 0.245F, 2.28F, 0.25F),
                PartPose.offsetAndRotation(0F, -4.1F, 0F, -0.95F, 2.5F, 0F));
        p_d128.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(20, 305).mirror(false).addBox(-0.63F, -0.988F, -0.18F, 1.26F, 0.988F, 0.38F)
                        .texOffs(27, 305).mirror(false).addBox(-0.28F, -1.672F, -0.15F, 0.56F, 0.912F, 0.32F),
                PartPose.offsetAndRotation(0F, -2.204F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_d130 = p_stem_2.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(0, 263).mirror(false).addBox(-0.63F, -1.14F, -0.2F, 1.26F, 1.14F, 0.4F)
                        .texOffs(7, 263).mirror(false).addBox(-0.875F, -2.356F, -0.22F, 1.75F, 1.672F, 0.44F)
                        .texOffs(0, 186).mirror(false).addBox(-0.123F, -2.28F, 0.12F, 0.245F, 2.28F, 0.25F),
                PartPose.offsetAndRotation(0F, -4.1F, 0F, -0.95F, 5.4F, 0F));
        p_d130.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(32, 305).mirror(false).addBox(-0.63F, -0.988F, -0.18F, 1.26F, 0.988F, 0.38F)
                        .texOffs(39, 305).mirror(false).addBox(-0.28F, -1.672F, -0.15F, 0.56F, 0.912F, 0.32F),
                PartPose.offsetAndRotation(0F, -2.204F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_d132 = p_stem_2.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(44, 305).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(49, 305).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(1.496F, -1.125F, 0.106F, -1.15F, 1.5F, 0F));
        p_d132.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(54, 305).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d134 = p_stem_2.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(59, 305).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(0, 308).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(-0.664F, -2.025F, -1.345F, -1.15F, 3.6F, 0F));
        p_d134.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(5, 308).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d136 = p_stem_2.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(10, 308).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(15, 308).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(-0.826F, -2.925F, 1.252F, -1.15F, 5.7F, 0F));
        p_d136.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(20, 308).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_stem_3 = p_stem_2.addOrReplaceChild("stem_3", CubeListBuilder.create()
                        .texOffs(13, 50).mirror(false).addBox(-1.404F, -4.1F, -0.632F, 2.808F, 4.4F, 1.264F)
                        .texOffs(13, 32).mirror(false).addBox(-0.632F, -4.1F, -1.404F, 1.264F, 4.4F, 2.808F)
                        .texOffs(24, 32).mirror(false).addBox(-1.067F, -4.1F, -1.067F, 2.134F, 4.4F, 2.134F)
                        .texOffs(14, 263).mirror(false).addBox(-1.62F, -4.1F, -0.729F, 3.24F, 0.8F, 1.458F)
                        .texOffs(10, 117).mirror(false).addBox(-0.729F, -4.1F, -1.62F, 1.458F, 0.8F, 3.24F)
                        .texOffs(5, 186).mirror(false).addBox(-1.231F, -4.1F, -1.231F, 2.462F, 0.8F, 2.462F),
                PartPose.offsetAndRotation(0F, -4.3F, 0F, 0.06F, 0F, 0F));
        p_stem_3.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(23, 117).mirror(false).addBox(-0.183F, 0F, -0.2F, 0.365F, 3.344F, 0.5F),
                PartPose.offsetAndRotation(0F, -3.572F, 1.362F, 0F, 0F, 0F));
        p_stem_3.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(28, 117).mirror(false).addBox(-0.183F, 0F, -0.2F, 0.365F, 3.344F, 0.5F),
                PartPose.offsetAndRotation(1.065F, -3.572F, 0.849F, 0F, 0.898F, 0F));
        p_stem_3.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(33, 117).mirror(false).addBox(-0.183F, 0F, -0.2F, 0.365F, 3.344F, 0.5F),
                PartPose.offsetAndRotation(1.328F, -3.572F, -0.303F, 0F, 1.795F, 0F));
        p_stem_3.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(38, 117).mirror(false).addBox(-0.183F, 0F, -0.2F, 0.365F, 3.344F, 0.5F),
                PartPose.offsetAndRotation(0.591F, -3.572F, -1.227F, 0F, 2.693F, 0F));
        p_stem_3.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(43, 117).mirror(false).addBox(-0.183F, 0F, -0.2F, 0.365F, 3.344F, 0.5F),
                PartPose.offsetAndRotation(-0.591F, -3.572F, -1.227F, 0F, 3.59F, 0F));
        p_stem_3.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(48, 117).mirror(false).addBox(-0.183F, 0F, -0.2F, 0.365F, 3.344F, 0.5F),
                PartPose.offsetAndRotation(-1.328F, -3.572F, -0.303F, 0F, 4.488F, 0F));
        p_stem_3.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(53, 117).mirror(false).addBox(-0.183F, 0F, -0.2F, 0.365F, 3.344F, 0.5F),
                PartPose.offsetAndRotation(-1.065F, -3.572F, 0.849F, 0F, 5.386F, 0F));
        PartDefinition p_d145 = p_stem_3.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(25, 308).mirror(false).addBox(-0.54F, -0.96F, -0.2F, 1.08F, 0.96F, 0.4F)
                        .texOffs(27, 263).mirror(false).addBox(-0.75F, -1.984F, -0.22F, 1.5F, 1.408F, 0.44F)
                        .texOffs(34, 263).mirror(false).addBox(-0.105F, -1.92F, 0.12F, 0.21F, 1.92F, 0.25F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, -0.95F, 3.8F, 0F));
        p_d145.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(32, 308).mirror(false).addBox(-0.54F, -0.832F, -0.18F, 1.08F, 0.832F, 0.38F)
                        .texOffs(39, 308).mirror(false).addBox(-0.24F, -1.408F, -0.15F, 0.48F, 0.768F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.856F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_d147 = p_stem_3.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(44, 308).mirror(false).addBox(-0.54F, -0.96F, -0.2F, 1.08F, 0.96F, 0.4F)
                        .texOffs(39, 263).mirror(false).addBox(-0.75F, -1.984F, -0.22F, 1.5F, 1.408F, 0.44F)
                        .texOffs(46, 263).mirror(false).addBox(-0.105F, -1.92F, 0.12F, 0.21F, 1.92F, 0.25F),
                PartPose.offsetAndRotation(0F, -3.6F, 0F, -0.95F, 6.7F, 0F));
        p_d147.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(51, 308).mirror(false).addBox(-0.54F, -0.832F, -0.18F, 1.08F, 0.832F, 0.38F)
                        .texOffs(58, 308).mirror(false).addBox(-0.24F, -1.408F, -0.15F, 0.48F, 0.768F, 0.32F),
                PartPose.offsetAndRotation(0F, -1.856F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_d149 = p_stem_3.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(0, 311).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(5, 311).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(0.808F, -1F, -1.082F, -1.15F, 2.5F, 0F));
        p_d149.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(10, 311).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d151 = p_stem_3.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(15, 311).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(20, 311).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(-1.341F, -1.8F, -0.151F, -1.15F, 4.6F, 0F));
        p_d151.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(25, 311).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_d153 = p_stem_3.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(30, 311).mirror(false).addBox(-0.3F, -0.585F, -0.3F, 0.6F, 0.65F, 0.6F)
                        .texOffs(35, 311).mirror(false).addBox(-0.198F, -0.975F, -0.198F, 0.396F, 0.455F, 0.396F),
                PartPose.offsetAndRotation(0.547F, -2.6F, 1.234F, -1.15F, 6.7F, 0F));
        p_d153.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(40, 311).mirror(false).addBox(-0.102F, -0.442F, -0.102F, 0.204F, 0.442F, 0.204F),
                PartPose.offsetAndRotation(0F, -0.936F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_head = p_stem_3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 123).mirror(false).addBox(-2.6F, -1.4F, -1.17F, 5.2F, 1.4F, 2.34F)
                        .texOffs(37, 32).mirror(false).addBox(-1.17F, -1.4F, -2.6F, 2.34F, 1.4F, 5.2F)
                        .texOffs(36, 73).mirror(false).addBox(-1.976F, -1.4F, -1.976F, 3.952F, 1.4F, 3.952F)
                        .texOffs(0, 80).mirror(false).addBox(-3.5F, -3F, -1.575F, 7F, 1.8F, 3.15F)
                        .texOffs(0, 12).mirror(false).addBox(-1.575F, -3F, -3.5F, 3.15F, 1.8F, 7F)
                        .texOffs(0, 41).mirror(false).addBox(-2.66F, -3F, -2.66F, 5.32F, 1.8F, 5.32F)
                        .texOffs(24, 50).mirror(false).addBox(-3.9F, -5.4F, -1.755F, 7.8F, 2.6F, 3.51F)
                        .texOffs(0, 0).mirror(false).addBox(-1.755F, -5.4F, -3.9F, 3.51F, 2.6F, 7.8F)
                        .texOffs(23, 12).mirror(false).addBox(-2.964F, -5.4F, -2.964F, 5.928F, 2.6F, 5.928F)
                        .texOffs(19, 123).mirror(false).addBox(-3.2F, -7F, -1.44F, 6.4F, 1.8F, 2.88F)
                        .texOffs(0, 22).mirror(false).addBox(-1.44F, -7F, -3.2F, 2.88F, 1.8F, 6.4F)
                        .texOffs(0, 58).mirror(false).addBox(-2.432F, -7F, -2.432F, 4.864F, 1.8F, 4.864F)
                        .texOffs(18, 186).mirror(false).addBox(-2.2F, -8F, -0.99F, 4.4F, 1.2F, 1.98F)
                        .texOffs(21, 58).mirror(false).addBox(-0.99F, -8F, -2.2F, 1.98F, 1.2F, 4.4F)
                        .texOffs(23, 80).mirror(false).addBox(-1.672F, -8F, -1.672F, 3.344F, 1.2F, 3.344F)
                        .texOffs(45, 311).mirror(false).addBox(-1.1F, -8.6F, -0.495F, 2.2F, 0.8F, 0.99F)
                        .texOffs(33, 186).mirror(false).addBox(-0.495F, -8.6F, -1.1F, 0.99F, 0.8F, 2.2F)
                        .texOffs(51, 263).mirror(false).addBox(-0.836F, -8.6F, -0.836F, 1.672F, 0.8F, 1.672F)
                        .texOffs(42, 186).mirror(false).addBox(1.782F, -3.528F, 1.98F, 1.6F, 1.056F, 1.056F)
                        .texOffs(51, 186).mirror(false).addBox(2.054F, -3.8F, 1.98F, 1.056F, 1.6F, 1.056F)
                        .texOffs(0, 191).mirror(false).addBox(2.054F, -3.528F, 1.708F, 1.056F, 1.056F, 1.6F)
                        .texOffs(9, 191).mirror(false).addBox(2.759F, -4.528F, 0.013F, 1.6F, 1.056F, 1.056F)
                        .texOffs(18, 191).mirror(false).addBox(3.031F, -4.8F, 0.013F, 1.056F, 1.6F, 1.056F)
                        .texOffs(27, 191).mirror(false).addBox(3.031F, -4.528F, -0.259F, 1.056F, 1.056F, 1.6F)
                        .texOffs(36, 191).mirror(false).addBox(2.411F, -5.528F, -2.156F, 1.6F, 1.056F, 1.056F)
                        .texOffs(45, 191).mirror(false).addBox(2.683F, -5.8F, -2.156F, 1.056F, 1.6F, 1.056F)
                        .texOffs(54, 191).mirror(false).addBox(2.683F, -5.528F, -2.428F, 1.056F, 1.056F, 1.6F)
                        .texOffs(0, 196).mirror(false).addBox(0.867F, -6.528F, 2.663F, 1.6F, 1.056F, 1.056F)
                        .texOffs(9, 196).mirror(false).addBox(1.139F, -6.8F, 2.663F, 1.056F, 1.6F, 1.056F)
                        .texOffs(18, 196).mirror(false).addBox(1.139F, -6.528F, 2.391F, 1.056F, 1.056F, 1.6F)
                        .texOffs(27, 196).mirror(false).addBox(-1.297F, -3.528F, 3.038F, 1.6F, 1.056F, 1.056F)
                        .texOffs(36, 196).mirror(false).addBox(-1.025F, -3.8F, 3.038F, 1.056F, 1.6F, 1.056F)
                        .texOffs(45, 196).mirror(false).addBox(-1.025F, -3.528F, 2.766F, 1.056F, 1.056F, 1.6F)
                        .texOffs(54, 196).mirror(false).addBox(-3.276F, -4.528F, 2.085F, 1.6F, 1.056F, 1.056F)
                        .texOffs(0, 201).mirror(false).addBox(-3.004F, -4.8F, 2.085F, 1.056F, 1.6F, 1.056F)
                        .texOffs(9, 201).mirror(false).addBox(-3.004F, -4.528F, 1.813F, 1.056F, 1.056F, 1.6F)
                        .texOffs(18, 201).mirror(false).addBox(-4.334F, -5.528F, 0.16F, 1.6F, 1.056F, 1.056F)
                        .texOffs(27, 201).mirror(false).addBox(-4.062F, -5.8F, 0.16F, 1.056F, 1.6F, 1.056F)
                        .texOffs(36, 201).mirror(false).addBox(-4.062F, -5.528F, -0.112F, 1.056F, 1.056F, 1.6F)
                        .texOffs(45, 201).mirror(false).addBox(-4.076F, -6.528F, -2.021F, 1.6F, 1.056F, 1.056F)
                        .texOffs(54, 201).mirror(false).addBox(-3.804F, -6.8F, -2.021F, 1.056F, 1.6F, 1.056F)
                        .texOffs(0, 206).mirror(false).addBox(-3.804F, -6.528F, -2.293F, 1.056F, 1.056F, 1.6F)
                        .texOffs(9, 206).mirror(false).addBox(-2.599F, -3.528F, -3.646F, 1.6F, 1.056F, 1.056F)
                        .texOffs(18, 206).mirror(false).addBox(-2.327F, -3.8F, -3.646F, 1.056F, 1.6F, 1.056F)
                        .texOffs(27, 206).mirror(false).addBox(-2.327F, -3.528F, -3.918F, 1.056F, 1.056F, 1.6F),
                PartPose.offsetAndRotation(0F, -3.8F, 0F, 0F, 0F, 0F));
        PartDefinition p_d155 = p_head.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(40, 123).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(1.369F, -5.4F, 3.33F, 0F, 0.39F, 0F));
        p_d155.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(36, 206).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        PartDefinition p_d157 = p_head.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(45, 123).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(3.322F, -5.4F, 1.387F, 0F, 1.175F, 0F));
        p_d157.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(41, 206).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        PartDefinition p_d159 = p_head.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(50, 123).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(3.33F, -5.4F, -1.369F, 0F, 1.961F, 0F));
        p_d159.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(46, 206).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        PartDefinition p_d161 = p_head.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(55, 123).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(1.387F, -5.4F, -3.322F, 0F, 2.746F, 0F));
        p_d161.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(51, 206).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        PartDefinition p_d163 = p_head.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(60, 123).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(-1.369F, -5.4F, -3.33F, 0F, 3.532F, 0F));
        p_d163.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(56, 206).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        PartDefinition p_d165 = p_head.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(0, 129).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(-3.322F, -5.4F, -1.387F, 0F, 4.317F, 0F));
        p_d165.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(0, 211).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        PartDefinition p_d167 = p_head.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(5, 129).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(-3.33F, -5.4F, 1.369F, 0F, 5.102F, 0F));
        p_d167.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(5, 211).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        PartDefinition p_d169 = p_head.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(10, 129).mirror(false).addBox(-0.3F, -0.4F, -0.1F, 0.6F, 3.2F, 0.5F),
                PartPose.offsetAndRotation(-1.387F, -5.4F, 3.322F, 0F, 5.888F, 0F));
        p_d169.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(10, 211).mirror(false).addBox(-0.26F, -2.4F, -0.2F, 0.52F, 2.6F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.2F, 0.1F, 0.75F, 0F, 0F));
        p_head.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(60, 263).mirror(false).addBox(-0.2F, -1.8F, -0.2F, 0.4F, 1.9F, 0.4F)
                        .texOffs(54, 311).mirror(false).addBox(-0.3F, -2.3F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -8.4F, 0.7F, -0.5F, 0F, 0F));
        p_head.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(0, 267).mirror(false).addBox(-0.2F, -1.8F, -0.2F, 0.4F, 1.9F, 0.4F)
                        .texOffs(59, 311).mirror(false).addBox(-0.3F, -2.3F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0.547F, -8.4F, 0.436F, -0.5F, 0.898F, 0F));
        p_head.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(5, 267).mirror(false).addBox(-0.2F, -1.8F, -0.2F, 0.4F, 1.9F, 0.4F)
                        .texOffs(0, 314).mirror(false).addBox(-0.3F, -2.3F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0.682F, -8.4F, -0.156F, -0.5F, 1.795F, 0F));
        p_head.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(10, 267).mirror(false).addBox(-0.2F, -1.8F, -0.2F, 0.4F, 1.9F, 0.4F)
                        .texOffs(5, 314).mirror(false).addBox(-0.3F, -2.3F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0.304F, -8.4F, -0.631F, -0.5F, 2.693F, 0F));
        p_head.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(15, 267).mirror(false).addBox(-0.2F, -1.8F, -0.2F, 0.4F, 1.9F, 0.4F)
                        .texOffs(10, 314).mirror(false).addBox(-0.3F, -2.3F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-0.304F, -8.4F, -0.631F, -0.5F, 3.59F, 0F));
        p_head.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(20, 267).mirror(false).addBox(-0.2F, -1.8F, -0.2F, 0.4F, 1.9F, 0.4F)
                        .texOffs(15, 314).mirror(false).addBox(-0.3F, -2.3F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-0.682F, -8.4F, -0.156F, -0.5F, 4.488F, 0F));
        p_head.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(25, 267).mirror(false).addBox(-0.2F, -1.8F, -0.2F, 0.4F, 1.9F, 0.4F)
                        .texOffs(20, 314).mirror(false).addBox(-0.3F, -2.3F, -0.3F, 0.6F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(-0.547F, -8.4F, 0.436F, -0.5F, 5.386F, 0F));
        PartDefinition p_d178 = p_head.addOrReplaceChild("d178", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1F, 2.4F, 1.05F, 0F, 0F));
        PartDefinition p_d179 = p_d178.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(30, 267).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(37, 267).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(15, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d179.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(25, 314).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(32, 314).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_d181 = p_head.addOrReplaceChild("d181", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.697F, -1F, 1.697F, 1.05F, 0.785F, 0F));
        PartDefinition p_d182 = p_d181.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(44, 267).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(51, 267).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(20, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d182.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(37, 314).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(44, 314).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_d184 = p_head.addOrReplaceChild("d184", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.4F, -1F, 0F, 1.05F, 1.571F, 0F));
        PartDefinition p_d185 = p_d184.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(58, 267).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(0, 271).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(25, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d185.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(49, 314).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(56, 314).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_d187 = p_head.addOrReplaceChild("d187", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.697F, -1F, -1.697F, 1.05F, 2.356F, 0F));
        PartDefinition p_d188 = p_d187.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(7, 271).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(14, 271).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(30, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d188.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(0, 317).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(7, 317).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_d190 = p_head.addOrReplaceChild("d190", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -1F, -2.4F, 1.05F, 3.142F, 0F));
        PartDefinition p_d191 = p_d190.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(21, 271).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(28, 271).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(35, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d191.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(12, 317).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(19, 317).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_d193 = p_head.addOrReplaceChild("d193", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.697F, -1F, -1.697F, 1.05F, 3.927F, 0F));
        PartDefinition p_d194 = p_d193.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(35, 271).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(42, 271).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(40, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d194.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(24, 317).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(31, 317).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_d196 = p_head.addOrReplaceChild("d196", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.4F, -1F, 0F, 1.05F, 4.712F, 0F));
        PartDefinition p_d197 = p_d196.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(49, 271).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(56, 271).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(45, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d197.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(36, 317).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(43, 317).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_d199 = p_head.addOrReplaceChild("d199", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.697F, -1F, 1.697F, 1.05F, 5.498F, 0F));
        PartDefinition p_d200 = p_d199.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(0, 275).mirror(false).addBox(-0.72F, 0F, -0.2F, 1.44F, 1.08F, 0.4F)
                        .texOffs(7, 275).mirror(false).addBox(-1F, 0.648F, -0.22F, 2F, 1.584F, 0.44F)
                        .texOffs(50, 211).mirror(false).addBox(-0.14F, 0F, 0.12F, 0.28F, 2.16F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d200.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(48, 317).mirror(false).addBox(-0.72F, 0F, -0.18F, 1.44F, 0.936F, 0.38F)
                        .texOffs(55, 317).mirror(false).addBox(-0.32F, 0.72F, -0.15F, 0.64F, 0.864F, 0.32F),
                PartPose.offsetAndRotation(0F, 2.088F, 0F, -0.5F, 0F, 0F));
        PartDefinition p_mouth = p_head.addOrReplaceChild("mouth", CubeListBuilder.create()
                        .texOffs(40, 80).mirror(false).addBox(-2F, -1.3F, -1.8F, 4F, 2.6F, 2.2F)
                        .texOffs(0, 216).mirror(false).addBox(-1.7F, -1.105F, -2.6F, 3.4F, 2.21F, 1F)
                        .texOffs(36, 58).mirror(false).addBox(-1.3F, -2F, -1.8F, 2.6F, 4F, 2.2F)
                        .texOffs(15, 129).mirror(false).addBox(-1.105F, -1.7F, -2.6F, 2.21F, 3.4F, 1F)
                        .texOffs(49, 58).mirror(false).addBox(-1.7F, -1.7F, -1.8F, 3.4F, 3.4F, 2.2F)
                        .texOffs(11, 216).mirror(false).addBox(-1.445F, -1.445F, -2.6F, 2.89F, 2.89F, 1F)
                        .texOffs(14, 275).mirror(false).addBox(-1F, -1F, -2.75F, 2F, 2F, 0.4F)
                        .texOffs(21, 275).mirror(false).addBox(-0.6F, -0.6F, -2.85F, 1.2F, 1.2F, 0.4F),
                PartPose.offsetAndRotation(0F, -4F, -3.5F, 0F, 0F, 0F));
        p_mouth.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(28, 275).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(0F, -1.35F, -2.5F, 0F, 0F, 0F));
        p_mouth.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(37, 275).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(0.955F, -0.955F, -2.5F, 0F, 0F, 0.785F));
        p_mouth.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(46, 275).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(1.35F, 0F, -2.5F, 0F, 0F, 1.571F));
        p_mouth.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(55, 275).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(0.955F, 0.955F, -2.5F, 0F, 0F, 2.356F));
        p_mouth.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(0, 279).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(0F, 1.35F, -2.5F, 0F, 0F, 3.142F));
        p_mouth.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(9, 279).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(-0.955F, 0.955F, -2.5F, 0F, 0F, 3.927F));
        p_mouth.addOrReplaceChild("d208", CubeListBuilder.create()
                        .texOffs(18, 279).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(-1.35F, 0F, -2.5F, 0F, 0F, 4.712F));
        p_mouth.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(27, 279).mirror(false).addBox(-0.55F, -0.5F, -1F, 1.1F, 1F, 1.4F),
                PartPose.offsetAndRotation(-0.955F, -0.955F, -2.5F, 0F, 0F, 5.498F));
        p_mouth.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(36, 279).mirror(false).addBox(-0.2F, 0F, -0.2F, 0.4F, 1.5F, 0.4F),
                PartPose.offsetAndRotation(-0.5F, 1.3F, -3F, 0.05F, 0F, 0F));
        p_mouth.addOrReplaceChild("d211", CubeListBuilder.create()
                        .texOffs(20, 216).mirror(false).addBox(-0.2F, 0F, -0.2F, 0.4F, 2.2F, 0.4F),
                PartPose.offsetAndRotation(0.35F, 1.3F, -3F, 0.05F, 0F, 0F));
        PartDefinition p_petal_0 = p_head.addOrReplaceChild("petal_0", CubeListBuilder.create()
                        .texOffs(25, 216).mirror(false).addBox(-1.3F, -0.25F, -0.4F, 2.6F, 0.5F, 2.2F)
                        .texOffs(41, 279).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.8F),
                PartPose.offsetAndRotation(0F, -1.7F, -3F, 0.9F, 3.142F, 0F));
        PartDefinition p_d212 = p_petal_0.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(38, 216).mirror(false).addBox(-2.3F, -0.25F, 0F, 4.6F, 0.5F, 2.8F)
                        .texOffs(55, 216).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 2.7F)
                        .texOffs(60, 317).mirror(false).addBox(0.9F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F)
                        .texOffs(0, 320).mirror().addBox(-1.5F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 1.6F, -0.1F, 0F, 0F));
        p_d212.addOrReplaceChild("d213", CubeListBuilder.create()
                        .texOffs(48, 279).mirror(false).addBox(-1.8F, -0.22F, 0F, 3.6F, 0.45F, 1.5F)
                        .texOffs(5, 320).mirror(false).addBox(-1F, -0.2F, 1.3F, 2F, 0.4F, 1F)
                        .texOffs(0, 283).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.7F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.7F, 0F, 0F));
        p_d212.addOrReplaceChild("d214", CubeListBuilder.create()
                        .texOffs(0, 221).mirror(false).addBox(-0.3F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(2.2F, 0F, 0.2F, 0F, 0F, -0.5F));
        p_d212.addOrReplaceChild("d215", CubeListBuilder.create()
                        .texOffs(9, 221).mirror(false).addBox(-0.7F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(-2.2F, 0F, 0.2F, 0F, 0F, 0.5F));
        PartDefinition p_d216 = p_head.addOrReplaceChild("d216", CubeListBuilder.create()
                        .texOffs(24, 129).mirror(false).addBox(-1.4F, -0.2F, 0F, 2.8F, 0.4F, 3.6F),
                PartPose.offsetAndRotation(1.292F, -1.2F, -2.256F, 0.35F, 2.622F, 0F));
        p_d216.addOrReplaceChild("d217", CubeListBuilder.create()
                        .texOffs(7, 283).mirror(false).addBox(-0.9F, -0.18F, 0F, 1.8F, 0.36F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, -0.6F, 0F, 0F));
        PartDefinition p_petal_1 = p_head.addOrReplaceChild("petal_1", CubeListBuilder.create()
                        .texOffs(18, 221).mirror(false).addBox(-1.3F, -0.25F, -0.4F, 2.6F, 0.5F, 2.2F)
                        .texOffs(16, 283).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.8F),
                PartPose.offsetAndRotation(2.598F, -1.7F, -1.5F, 0.9F, 2.094F, 0F));
        PartDefinition p_d218 = p_petal_1.addOrReplaceChild("d218", CubeListBuilder.create()
                        .texOffs(31, 221).mirror(false).addBox(-2.3F, -0.25F, 0F, 4.6F, 0.5F, 2.8F)
                        .texOffs(48, 221).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 2.7F)
                        .texOffs(12, 320).mirror(false).addBox(0.9F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F)
                        .texOffs(17, 320).mirror().addBox(-1.5F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 1.6F, -0.1F, 0F, 0F));
        p_d218.addOrReplaceChild("d219", CubeListBuilder.create()
                        .texOffs(23, 283).mirror(false).addBox(-1.8F, -0.22F, 0F, 3.6F, 0.45F, 1.5F)
                        .texOffs(22, 320).mirror(false).addBox(-1F, -0.2F, 1.3F, 2F, 0.4F, 1F)
                        .texOffs(36, 283).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.7F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.7F, 0F, 0F));
        p_d218.addOrReplaceChild("d220", CubeListBuilder.create()
                        .texOffs(0, 226).mirror(false).addBox(-0.3F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(2.2F, 0F, 0.2F, 0F, 0F, -0.5F));
        p_d218.addOrReplaceChild("d221", CubeListBuilder.create()
                        .texOffs(9, 226).mirror(false).addBox(-0.7F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(-2.2F, 0F, 0.2F, 0F, 0F, 0.5F));
        PartDefinition p_d222 = p_head.addOrReplaceChild("d222", CubeListBuilder.create()
                        .texOffs(39, 129).mirror(false).addBox(-1.4F, -0.2F, 0F, 2.8F, 0.4F, 3.6F),
                PartPose.offsetAndRotation(2.6F, -1.2F, -0.009F, 0.35F, 1.574F, 0F));
        p_d222.addOrReplaceChild("d223", CubeListBuilder.create()
                        .texOffs(43, 283).mirror(false).addBox(-0.9F, -0.18F, 0F, 1.8F, 0.36F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, -0.6F, 0F, 0F));
        PartDefinition p_petal_2 = p_head.addOrReplaceChild("petal_2", CubeListBuilder.create()
                        .texOffs(18, 226).mirror(false).addBox(-1.3F, -0.25F, -0.4F, 2.6F, 0.5F, 2.2F)
                        .texOffs(52, 283).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.8F),
                PartPose.offsetAndRotation(2.598F, -1.7F, 1.5F, 0.9F, 1.047F, 0F));
        PartDefinition p_d224 = p_petal_2.addOrReplaceChild("d224", CubeListBuilder.create()
                        .texOffs(31, 226).mirror(false).addBox(-2.3F, -0.25F, 0F, 4.6F, 0.5F, 2.8F)
                        .texOffs(48, 226).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 2.7F)
                        .texOffs(29, 320).mirror(false).addBox(0.9F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F)
                        .texOffs(34, 320).mirror().addBox(-1.5F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 1.6F, -0.1F, 0F, 0F));
        p_d224.addOrReplaceChild("d225", CubeListBuilder.create()
                        .texOffs(0, 287).mirror(false).addBox(-1.8F, -0.22F, 0F, 3.6F, 0.45F, 1.5F)
                        .texOffs(39, 320).mirror(false).addBox(-1F, -0.2F, 1.3F, 2F, 0.4F, 1F)
                        .texOffs(13, 287).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.7F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.7F, 0F, 0F));
        p_d224.addOrReplaceChild("d226", CubeListBuilder.create()
                        .texOffs(0, 231).mirror(false).addBox(-0.3F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(2.2F, 0F, 0.2F, 0F, 0F, -0.5F));
        p_d224.addOrReplaceChild("d227", CubeListBuilder.create()
                        .texOffs(9, 231).mirror(false).addBox(-0.7F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(-2.2F, 0F, 0.2F, 0F, 0F, 0.5F));
        PartDefinition p_d228 = p_head.addOrReplaceChild("d228", CubeListBuilder.create()
                        .texOffs(0, 135).mirror(false).addBox(-1.4F, -0.2F, 0F, 2.8F, 0.4F, 3.6F),
                PartPose.offsetAndRotation(1.308F, -1.2F, 2.247F, 0.35F, 0.527F, 0F));
        p_d228.addOrReplaceChild("d229", CubeListBuilder.create()
                        .texOffs(20, 287).mirror(false).addBox(-0.9F, -0.18F, 0F, 1.8F, 0.36F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, -0.6F, 0F, 0F));
        PartDefinition p_petal_3 = p_head.addOrReplaceChild("petal_3", CubeListBuilder.create()
                        .texOffs(18, 231).mirror(false).addBox(-1.3F, -0.25F, -0.4F, 2.6F, 0.5F, 2.2F)
                        .texOffs(29, 287).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.8F),
                PartPose.offsetAndRotation(0F, -1.7F, 3F, 0.9F, 0F, 0F));
        PartDefinition p_d230 = p_petal_3.addOrReplaceChild("d230", CubeListBuilder.create()
                        .texOffs(31, 231).mirror(false).addBox(-2.3F, -0.25F, 0F, 4.6F, 0.5F, 2.8F)
                        .texOffs(48, 231).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 2.7F)
                        .texOffs(46, 320).mirror(false).addBox(0.9F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F)
                        .texOffs(51, 320).mirror().addBox(-1.5F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 1.6F, -0.1F, 0F, 0F));
        p_d230.addOrReplaceChild("d231", CubeListBuilder.create()
                        .texOffs(36, 287).mirror(false).addBox(-1.8F, -0.22F, 0F, 3.6F, 0.45F, 1.5F)
                        .texOffs(56, 320).mirror(false).addBox(-1F, -0.2F, 1.3F, 2F, 0.4F, 1F)
                        .texOffs(49, 287).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.7F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.7F, 0F, 0F));
        p_d230.addOrReplaceChild("d232", CubeListBuilder.create()
                        .texOffs(0, 236).mirror(false).addBox(-0.3F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(2.2F, 0F, 0.2F, 0F, 0F, -0.5F));
        p_d230.addOrReplaceChild("d233", CubeListBuilder.create()
                        .texOffs(9, 236).mirror(false).addBox(-0.7F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(-2.2F, 0F, 0.2F, 0F, 0F, 0.5F));
        PartDefinition p_d234 = p_head.addOrReplaceChild("d234", CubeListBuilder.create()
                        .texOffs(15, 135).mirror(false).addBox(-1.4F, -0.2F, 0F, 2.8F, 0.4F, 3.6F),
                PartPose.offsetAndRotation(-1.292F, -1.2F, 2.256F, 0.35F, -0.52F, 0F));
        p_d234.addOrReplaceChild("d235", CubeListBuilder.create()
                        .texOffs(56, 287).mirror(false).addBox(-0.9F, -0.18F, 0F, 1.8F, 0.36F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, -0.6F, 0F, 0F));
        PartDefinition p_petal_4 = p_head.addOrReplaceChild("petal_4", CubeListBuilder.create()
                        .texOffs(18, 236).mirror(false).addBox(-1.3F, -0.25F, -0.4F, 2.6F, 0.5F, 2.2F)
                        .texOffs(0, 291).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.8F),
                PartPose.offsetAndRotation(-2.598F, -1.7F, 1.5F, 0.9F, -1.047F, 0F));
        PartDefinition p_d236 = p_petal_4.addOrReplaceChild("d236", CubeListBuilder.create()
                        .texOffs(31, 236).mirror(false).addBox(-2.3F, -0.25F, 0F, 4.6F, 0.5F, 2.8F)
                        .texOffs(48, 236).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 2.7F)
                        .texOffs(0, 323).mirror(false).addBox(0.9F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F)
                        .texOffs(5, 323).mirror().addBox(-1.5F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 1.6F, -0.1F, 0F, 0F));
        p_d236.addOrReplaceChild("d237", CubeListBuilder.create()
                        .texOffs(7, 291).mirror(false).addBox(-1.8F, -0.22F, 0F, 3.6F, 0.45F, 1.5F)
                        .texOffs(10, 323).mirror(false).addBox(-1F, -0.2F, 1.3F, 2F, 0.4F, 1F)
                        .texOffs(20, 291).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.7F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.7F, 0F, 0F));
        p_d236.addOrReplaceChild("d238", CubeListBuilder.create()
                        .texOffs(0, 241).mirror(false).addBox(-0.3F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(2.2F, 0F, 0.2F, 0F, 0F, -0.5F));
        p_d236.addOrReplaceChild("d239", CubeListBuilder.create()
                        .texOffs(9, 241).mirror(false).addBox(-0.7F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(-2.2F, 0F, 0.2F, 0F, 0F, 0.5F));
        PartDefinition p_d240 = p_head.addOrReplaceChild("d240", CubeListBuilder.create()
                        .texOffs(30, 135).mirror(false).addBox(-1.4F, -0.2F, 0F, 2.8F, 0.4F, 3.6F),
                PartPose.offsetAndRotation(-2.6F, -1.2F, 0.009F, 0.35F, -1.567F, 0F));
        p_d240.addOrReplaceChild("d241", CubeListBuilder.create()
                        .texOffs(27, 291).mirror(false).addBox(-0.9F, -0.18F, 0F, 1.8F, 0.36F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, -0.6F, 0F, 0F));
        PartDefinition p_petal_5 = p_head.addOrReplaceChild("petal_5", CubeListBuilder.create()
                        .texOffs(18, 241).mirror(false).addBox(-1.3F, -0.25F, -0.4F, 2.6F, 0.5F, 2.2F)
                        .texOffs(36, 291).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.8F),
                PartPose.offsetAndRotation(-2.598F, -1.7F, -1.5F, 0.9F, -2.094F, 0F));
        PartDefinition p_d242 = p_petal_5.addOrReplaceChild("d242", CubeListBuilder.create()
                        .texOffs(31, 241).mirror(false).addBox(-2.3F, -0.25F, 0F, 4.6F, 0.5F, 2.8F)
                        .texOffs(48, 241).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 2.7F)
                        .texOffs(17, 323).mirror(false).addBox(0.9F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F)
                        .texOffs(22, 323).mirror().addBox(-1.5F, -0.36F, 0.8F, 0.6F, 0.3F, 0.6F),
                PartPose.offsetAndRotation(0F, 0F, 1.6F, -0.1F, 0F, 0F));
        p_d242.addOrReplaceChild("d243", CubeListBuilder.create()
                        .texOffs(43, 291).mirror(false).addBox(-1.8F, -0.22F, 0F, 3.6F, 0.45F, 1.5F)
                        .texOffs(27, 323).mirror(false).addBox(-1F, -0.2F, 1.3F, 2F, 0.4F, 1F)
                        .texOffs(56, 291).mirror(false).addBox(-0.25F, -0.42F, 0F, 0.5F, 0.35F, 1.7F),
                PartPose.offsetAndRotation(0F, 0F, 2.6F, -0.7F, 0F, 0F));
        p_d242.addOrReplaceChild("d244", CubeListBuilder.create()
                        .texOffs(0, 246).mirror(false).addBox(-0.3F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(2.2F, 0F, 0.2F, 0F, 0F, -0.5F));
        p_d242.addOrReplaceChild("d245", CubeListBuilder.create()
                        .texOffs(9, 246).mirror(false).addBox(-0.7F, -0.2F, 0F, 1F, 0.4F, 2.2F),
                PartPose.offsetAndRotation(-2.2F, 0F, 0.2F, 0F, 0F, 0.5F));
        PartDefinition p_d246 = p_head.addOrReplaceChild("d246", CubeListBuilder.create()
                        .texOffs(45, 135).mirror(false).addBox(-1.4F, -0.2F, 0F, 2.8F, 0.4F, 3.6F),
                PartPose.offsetAndRotation(-1.308F, -1.2F, -2.247F, 0.35F, -2.614F, 0F));
        p_d246.addOrReplaceChild("d247", CubeListBuilder.create()
                        .texOffs(0, 295).mirror(false).addBox(-0.9F, -0.18F, 0F, 1.8F, 0.36F, 1.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.4F, -0.6F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 512);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SpitbloomEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.xScale = head.yScale = head.zScale = 1F;   // scales are not part of the pose; reset them
        mouth.zScale = 1F;
        for (int i = 0; i < 3; i++) {
            stem[i].zRot += Mth.sin(ageInTicks * 0.06F + i * 0.8F) * 0.05F;
            stem[i].xRot += Mth.cos(ageInTicks * 0.05F + i) * 0.03F;
        }
        for (int i = 0; i < 4; i++) {
            leaves[i].xRot += Mth.sin(ageInTicks * 0.08F + i * 1.3F) * 0.05F;
        }
        stem[2].yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;

        PlantPoses.Drive d = PlantPoses.drive(entity, ageInTicks);
        float pulse = 1F + d.wind() * (0.15F + Mth.sin(ageInTicks * 1.1F) * 0.03F) - d.hit() * 0.08F;
        head.xScale = head.zScale = pulse;
        head.yScale = 1F + d.wind() * 0.1F - d.hit() * 0.1F;
        mouth.zScale = 1F + d.hit() * 0.6F;
        for (int i = 0; i < 3; i++) {
            stem[i].xRot += -0.22F * d.wind() + 0.18F * d.hit() - 0.15F * d.stagger();
        }
        head.xRot += -0.2F * d.wind() + 0.35F * d.hit();
        for (ModelPart p : petals) {
            p.xRot += -0.35F * d.wind() + 0.2F * d.hit();   // flare open, then fold in
        }
    }
}
