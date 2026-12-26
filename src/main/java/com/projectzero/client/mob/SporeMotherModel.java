package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.SporeMotherEntity;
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
 * The Spore Mother (DESIGN-DOCUMENT §22d): a fungal matriarch on six root legs, built in
 * {@code tools/mobs/spore_mother.py} (edit there and re-run; it rewrites the GENERATED block and the
 * textures). Poses in {@link SporeMotherPoses}. Her tendrils writhe on their own and trail her turns, the
 * cap and gill fringe sway and bounce ({@link SecondaryMotion}), the bud sacs pulse.
 */
public class SporeMotherModel extends HierarchicalModel<SporeMotherEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("spore_mother"), "main");

    static final int TENDRILS = 4;
    static final int TENDRIL_SEGMENTS = 5;
    /** The tendril that hangs over her maw, used for the grab. */
    static final int GRAB_TENDRIL = 2;

    final ModelPart root;
    final ModelPart base, stalk, upperStalk, cap;
    final ModelPart[] legUpper = new ModelPart[6];
    final ModelPart[] legLower = new ModelPart[6];
    final ModelPart[] buds = new ModelPart[4];
    final ModelPart[] fringe = new ModelPart[8];
    final ModelPart[][] tendril = new ModelPart[TENDRILS][TENDRIL_SEGMENTS];

    public SporeMotherModel(ModelPart root) {
        this.root = root;
        base = root.getChild("base");
        stalk = base.getChild("stalk");
        upperStalk = stalk.getChild("upper_stalk");
        cap = upperStalk.getChild("cap");
        for (int i = 0; i < legUpper.length; i++) {
            legUpper[i] = base.getChild("root_leg_" + i).getChild("root_leg_" + i + "_upper");
            legLower[i] = legUpper[i].getChild("root_leg_" + i + "_lower");
        }
        for (int i = 0; i < buds.length; i++) buds[i] = stalk.getChild("bud_" + i);
        for (int i = 0; i < fringe.length; i++) fringe[i] = cap.getChild("fringe_" + i);
        for (int k = 0; k < TENDRILS; k++) {
            ModelPart seg = cap.getChild("tendril_" + k);
            tendril[k][0] = seg;
            for (int j = 1; j < TENDRIL_SEGMENTS; j++) {
                seg = seg.getChild("tendril_" + k + "_" + j);
                tendril[k][j] = seg;
            }
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/spore_mother.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 62).mirror(false).addBox(-8F, -3F, -8F, 16F, 4F, 16F)
                        .texOffs(183, 62).mirror(false).addBox(-6F, 1F, -6F, 12F, 1.5F, 12F),
                PartPose.offsetAndRotation(0F, 21F, 0F, 0F, 0F, 0F));
        PartDefinition p_root_leg_0 = p_base.addOrReplaceChild("root_leg_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.5F, -0.5F, 6.062F, 0F, 0.524F, 0F));
        PartDefinition p_root_leg_0_upper = p_root_leg_0.addOrReplaceChild("root_leg_0_upper", CubeListBuilder.create()
                        .texOffs(154, 83).mirror(false).addBox(-1.6F, -1.2F, 0F, 3.2F, 2.6F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.22F, 0F, 0F));
        p_root_leg_0_upper.addOrReplaceChild("root_leg_0_lower", CubeListBuilder.create()
                        .texOffs(125, 96).mirror(false).addBox(-1.1F, -0.9F, 0F, 2.2F, 2F, 4.5F)
                        .texOffs(176, 106).mirror(false).addBox(-0.6F, -0.5F, 4.3F, 1.2F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.35F, 0F, 0F));
        PartDefinition p_root_leg_1 = p_base.addOrReplaceChild("root_leg_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(7F, -0.5F, 0F, 0F, 1.571F, 0F));
        PartDefinition p_root_leg_1_upper = p_root_leg_1.addOrReplaceChild("root_leg_1_upper", CubeListBuilder.create()
                        .texOffs(175, 83).mirror(false).addBox(-1.6F, -1.2F, 0F, 3.2F, 2.6F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.22F, 0F, 0F));
        p_root_leg_1_upper.addOrReplaceChild("root_leg_1_lower", CubeListBuilder.create()
                        .texOffs(142, 96).mirror(false).addBox(-1.1F, -0.9F, 0F, 2.2F, 2F, 4.5F)
                        .texOffs(185, 106).mirror(false).addBox(-0.6F, -0.5F, 4.3F, 1.2F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.35F, 0F, 0F));
        PartDefinition p_root_leg_2 = p_base.addOrReplaceChild("root_leg_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.5F, -0.5F, -6.062F, 0F, 2.618F, 0F));
        PartDefinition p_root_leg_2_upper = p_root_leg_2.addOrReplaceChild("root_leg_2_upper", CubeListBuilder.create()
                        .texOffs(196, 83).mirror(false).addBox(-1.6F, -1.2F, 0F, 3.2F, 2.6F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.22F, 0F, 0F));
        p_root_leg_2_upper.addOrReplaceChild("root_leg_2_lower", CubeListBuilder.create()
                        .texOffs(159, 96).mirror(false).addBox(-1.1F, -0.9F, 0F, 2.2F, 2F, 4.5F)
                        .texOffs(194, 106).mirror(false).addBox(-0.6F, -0.5F, 4.3F, 1.2F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.35F, 0F, 0F));
        PartDefinition p_root_leg_3 = p_base.addOrReplaceChild("root_leg_3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.5F, -0.5F, -6.062F, 0F, 3.665F, 0F));
        PartDefinition p_root_leg_3_upper = p_root_leg_3.addOrReplaceChild("root_leg_3_upper", CubeListBuilder.create()
                        .texOffs(217, 83).mirror(false).addBox(-1.6F, -1.2F, 0F, 3.2F, 2.6F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.22F, 0F, 0F));
        p_root_leg_3_upper.addOrReplaceChild("root_leg_3_lower", CubeListBuilder.create()
                        .texOffs(176, 96).mirror(false).addBox(-1.1F, -0.9F, 0F, 2.2F, 2F, 4.5F)
                        .texOffs(203, 106).mirror(false).addBox(-0.6F, -0.5F, 4.3F, 1.2F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.35F, 0F, 0F));
        PartDefinition p_root_leg_4 = p_base.addOrReplaceChild("root_leg_4", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-7F, -0.5F, 0F, 0F, 4.712F, 0F));
        PartDefinition p_root_leg_4_upper = p_root_leg_4.addOrReplaceChild("root_leg_4_upper", CubeListBuilder.create()
                        .texOffs(0, 96).mirror(false).addBox(-1.6F, -1.2F, 0F, 3.2F, 2.6F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.22F, 0F, 0F));
        p_root_leg_4_upper.addOrReplaceChild("root_leg_4_lower", CubeListBuilder.create()
                        .texOffs(193, 96).mirror(false).addBox(-1.1F, -0.9F, 0F, 2.2F, 2F, 4.5F)
                        .texOffs(212, 106).mirror(false).addBox(-0.6F, -0.5F, 4.3F, 1.2F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.35F, 0F, 0F));
        PartDefinition p_root_leg_5 = p_base.addOrReplaceChild("root_leg_5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.5F, -0.5F, 6.062F, 0F, 5.76F, 0F));
        PartDefinition p_root_leg_5_upper = p_root_leg_5.addOrReplaceChild("root_leg_5_upper", CubeListBuilder.create()
                        .texOffs(21, 96).mirror(false).addBox(-1.6F, -1.2F, 0F, 3.2F, 2.6F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.22F, 0F, 0F));
        p_root_leg_5_upper.addOrReplaceChild("root_leg_5_lower", CubeListBuilder.create()
                        .texOffs(210, 96).mirror(false).addBox(-1.1F, -0.9F, 0F, 2.2F, 2F, 4.5F)
                        .texOffs(221, 106).mirror(false).addBox(-0.6F, -0.5F, 4.3F, 1.2F, 1.2F, 1.6F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.35F, 0F, 0F));
        PartDefinition p_stalk = p_base.addOrReplaceChild("stalk", CubeListBuilder.create()
                        .texOffs(105, 33).mirror(false).addBox(-6F, -14F, -6F, 12F, 14F, 12F)
                        .texOffs(0, 83).mirror(false).addBox(-6.4F, -10F, 3F, 12.8F, 8F, 3.2F)
                        .texOffs(62, 83).mirror(false).addBox(-1.6F, -12.5F, -6.3F, 3.2F, 10F, 0.6F)
                        .texOffs(163, 114).mirror(false).addBox(-2.6F, -11.5F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(168, 114).mirror().addBox(1.6F, -10.3F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(173, 114).mirror(false).addBox(-2.6F, -9F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(178, 114).mirror().addBox(1.6F, -7.8F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(183, 114).mirror(false).addBox(-2.6F, -6.5F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(188, 114).mirror().addBox(1.6F, -5.3F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(193, 114).mirror(false).addBox(-2.6F, -4F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(198, 114).mirror().addBox(1.6F, -2.8F, -6.6F, 1F, 0.8F, 0.8F)
                        .texOffs(35, 83).mirror(false).addBox(-3.2F, -13F, -6.9F, 1.6F, 11F, 1F)
                        .texOffs(42, 83).mirror().addBox(1.6F, -13F, -6.9F, 1.6F, 11F, 1F),
                PartPose.offsetAndRotation(0F, -2.5F, 0.5F, 0.08F, 0F, 0.04F));
        PartDefinition p_upper_stalk = p_stalk.addOrReplaceChild("upper_stalk", CubeListBuilder.create()
                        .texOffs(154, 33).mirror(false).addBox(-5F, -12F, -5F, 10F, 12F, 10F)
                        .texOffs(49, 83).mirror(false).addBox(-5.3F, -11F, -5.3F, 3F, 9F, 3F)
                        .texOffs(73, 83).mirror().addBox(2.3F, -8F, 2.3F, 3F, 7F, 3F)
                        .texOffs(130, 62).mirror(false).addBox(-6.2F, -11.6F, -6.2F, 12.4F, 1.4F, 12.4F),
                PartPose.offsetAndRotation(0F, -13.5F, 0F, -0.06F, 0F, -0.07F));
        PartDefinition p_cap = p_upper_stalk.addOrReplaceChild("cap", CubeListBuilder.create()
                        .texOffs(0, 33).mirror(false).addBox(-13F, -0.4F, -13F, 26F, 1.2F, 26F)
                        .texOffs(0, 0).mirror(false).addBox(-14.5F, -2.4F, -14.5F, 29F, 2.2F, 29F)
                        .texOffs(117, 0).mirror(false).addBox(-12F, -7.4F, -12F, 24F, 5.2F, 24F)
                        .texOffs(65, 62).mirror(false).addBox(-8F, -11F, -8F, 16F, 3.8F, 16F)
                        .texOffs(42, 96).mirror(false).addBox(-4.5F, -12.6F, -3F, 8F, 1.8F, 7F)
                        .texOffs(73, 114).mirror(false).addBox(-9.5F, -7.9F, -6F, 2F, 0.6F, 2F)
                        .texOffs(230, 106).mirror(false).addBox(6.5F, -7.9F, -8.5F, 2.4F, 0.6F, 2.4F)
                        .texOffs(82, 114).mirror(false).addBox(8.5F, -7.9F, 5F, 1.8F, 0.6F, 1.8F)
                        .texOffs(243, 106).mirror(false).addBox(-6F, -7.9F, 8F, 2.2F, 0.6F, 2.2F)
                        .texOffs(91, 114).mirror(false).addBox(0.5F, -7.9F, -10.5F, 1.6F, 0.6F, 1.6F)
                        .texOffs(100, 114).mirror(false).addBox(-10.5F, -7.9F, 3F, 1.8F, 0.6F, 1.8F)
                        .texOffs(109, 114).mirror(false).addBox(3.5F, -7.9F, 9.5F, 2F, 0.6F, 2F)
                        .texOffs(118, 114).mirror(false).addBox(-5F, -11.3F, -4F, 1.4F, 0.4F, 1.4F)
                        .texOffs(127, 114).mirror(false).addBox(4F, -11.3F, -2F, 1.4F, 0.4F, 1.4F)
                        .texOffs(136, 114).mirror(false).addBox(-1F, -11.3F, 4.5F, 1.4F, 0.4F, 1.4F)
                        .texOffs(145, 114).mirror(false).addBox(5.5F, -11.3F, 4F, 1.4F, 0.4F, 1.4F)
                        .texOffs(154, 114).mirror(false).addBox(-6.5F, -11.3F, 2F, 1.4F, 0.4F, 1.4F)
                        .texOffs(203, 114).mirror(false).addBox(-11F, -2.6F, -11F, 1F, 0.3F, 1F)
                        .texOffs(208, 114).mirror(false).addBox(10F, -2.6F, -10.5F, 1F, 0.3F, 1F)
                        .texOffs(213, 114).mirror(false).addBox(-10.5F, -2.6F, 10F, 1F, 0.3F, 1F)
                        .texOffs(218, 114).mirror(false).addBox(11F, -2.6F, 9.5F, 1F, 0.3F, 1F)
                        .texOffs(223, 114).mirror(false).addBox(0F, -2.6F, -13.6F, 1F, 0.3F, 1F)
                        .texOffs(228, 114).mirror(false).addBox(0F, -2.6F, 12.6F, 1F, 0.3F, 1F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0.18F, 0F, -0.1F));
        p_cap.addOrReplaceChild("fringe_0", CubeListBuilder.create()
                        .texOffs(0, 114).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 3F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.6F, 12.5F, 0F, 0F, 0F));
        p_cap.addOrReplaceChild("fringe_1", CubeListBuilder.create()
                        .texOffs(131, 106).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 4F, 0.8F),
                PartPose.offsetAndRotation(8.839F, 0.6F, 8.839F, 0F, 0.785F, 0F));
        p_cap.addOrReplaceChild("fringe_2", CubeListBuilder.create()
                        .texOffs(81, 106).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 5F, 0.8F),
                PartPose.offsetAndRotation(12.5F, 0.6F, 0F, 0F, 1.571F, 0F));
        p_cap.addOrReplaceChild("fringe_3", CubeListBuilder.create()
                        .texOffs(15, 114).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 3F, 0.8F),
                PartPose.offsetAndRotation(8.839F, 0.6F, -8.839F, 0F, 2.356F, 0F));
        p_cap.addOrReplaceChild("fringe_4", CubeListBuilder.create()
                        .texOffs(146, 106).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 4F, 0.8F),
                PartPose.offsetAndRotation(0F, 0.6F, -12.5F, 0F, 3.142F, 0F));
        p_cap.addOrReplaceChild("fringe_5", CubeListBuilder.create()
                        .texOffs(96, 106).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 5F, 0.8F),
                PartPose.offsetAndRotation(-8.839F, 0.6F, -8.839F, 0F, 3.927F, 0F));
        p_cap.addOrReplaceChild("fringe_6", CubeListBuilder.create()
                        .texOffs(30, 114).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 3F, 0.8F),
                PartPose.offsetAndRotation(-12.5F, 0.6F, 0F, 0F, 4.712F, 0F));
        p_cap.addOrReplaceChild("fringe_7", CubeListBuilder.create()
                        .texOffs(161, 106).mirror(false).addBox(-3F, 0F, -0.4F, 6F, 4F, 0.8F),
                PartPose.offsetAndRotation(-8.839F, 0.6F, 8.839F, 0F, 5.498F, 0F));
        PartDefinition p_tendril_0 = p_cap.addOrReplaceChild("tendril_0", CubeListBuilder.create()
                        .texOffs(73, 96).mirror(false).addBox(-1.1F, 0F, -1.1F, 2.2F, 5F, 2.2F),
                PartPose.offsetAndRotation(2.87F, 0.8F, 6.929F, 0.15F, 0.393F, 0F));
        PartDefinition p_tendril_0_1 = p_tendril_0.addOrReplaceChild("tendril_0_1", CubeListBuilder.create()
                        .texOffs(227, 96).mirror(false).addBox(-0.86F, 0F, -0.86F, 1.72F, 4.8F, 1.72F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_0_2 = p_tendril_0_1.addOrReplaceChild("tendril_0_2", CubeListBuilder.create()
                        .texOffs(236, 96).mirror(false).addBox(-0.72F, 0F, -0.72F, 1.44F, 4.8F, 1.44F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_0_3 = p_tendril_0_2.addOrReplaceChild("tendril_0_3", CubeListBuilder.create()
                        .texOffs(245, 96).mirror(false).addBox(-0.58F, 0F, -0.58F, 1.16F, 4.8F, 1.16F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        p_tendril_0_3.addOrReplaceChild("tendril_0_4", CubeListBuilder.create()
                        .texOffs(111, 106).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 4.8F, 0.88F)
                        .texOffs(233, 114).mirror(false).addBox(-0.4F, 4.4F, -0.4F, 0.8F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_1 = p_cap.addOrReplaceChild("tendril_1", CubeListBuilder.create()
                        .texOffs(86, 96).mirror(false).addBox(-1.1F, 0F, -1.1F, 2.2F, 5F, 2.2F),
                PartPose.offsetAndRotation(6.929F, 0.8F, -2.87F, 0.15F, 1.963F, 0F));
        PartDefinition p_tendril_1_1 = p_tendril_1.addOrReplaceChild("tendril_1_1", CubeListBuilder.create()
                        .texOffs(0, 106).mirror(false).addBox(-0.86F, 0F, -0.86F, 1.72F, 4.8F, 1.72F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_1_2 = p_tendril_1_1.addOrReplaceChild("tendril_1_2", CubeListBuilder.create()
                        .texOffs(9, 106).mirror(false).addBox(-0.72F, 0F, -0.72F, 1.44F, 4.8F, 1.44F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_1_3 = p_tendril_1_2.addOrReplaceChild("tendril_1_3", CubeListBuilder.create()
                        .texOffs(18, 106).mirror(false).addBox(-0.58F, 0F, -0.58F, 1.16F, 4.8F, 1.16F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        p_tendril_1_3.addOrReplaceChild("tendril_1_4", CubeListBuilder.create()
                        .texOffs(116, 106).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 4.8F, 0.88F)
                        .texOffs(238, 114).mirror(false).addBox(-0.4F, 4.4F, -0.4F, 0.8F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_2 = p_cap.addOrReplaceChild("tendril_2", CubeListBuilder.create()
                        .texOffs(99, 96).mirror(false).addBox(-1.1F, 0F, -1.1F, 2.2F, 5F, 2.2F),
                PartPose.offsetAndRotation(-2.87F, 0.8F, -6.929F, 0.15F, 3.534F, 0F));
        PartDefinition p_tendril_2_1 = p_tendril_2.addOrReplaceChild("tendril_2_1", CubeListBuilder.create()
                        .texOffs(27, 106).mirror(false).addBox(-0.86F, 0F, -0.86F, 1.72F, 4.8F, 1.72F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_2_2 = p_tendril_2_1.addOrReplaceChild("tendril_2_2", CubeListBuilder.create()
                        .texOffs(36, 106).mirror(false).addBox(-0.72F, 0F, -0.72F, 1.44F, 4.8F, 1.44F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_2_3 = p_tendril_2_2.addOrReplaceChild("tendril_2_3", CubeListBuilder.create()
                        .texOffs(45, 106).mirror(false).addBox(-0.58F, 0F, -0.58F, 1.16F, 4.8F, 1.16F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        p_tendril_2_3.addOrReplaceChild("tendril_2_4", CubeListBuilder.create()
                        .texOffs(121, 106).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 4.8F, 0.88F)
                        .texOffs(243, 114).mirror(false).addBox(-0.4F, 4.4F, -0.4F, 0.8F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_3 = p_cap.addOrReplaceChild("tendril_3", CubeListBuilder.create()
                        .texOffs(112, 96).mirror(false).addBox(-1.1F, 0F, -1.1F, 2.2F, 5F, 2.2F),
                PartPose.offsetAndRotation(-6.929F, 0.8F, 2.87F, 0.15F, 5.105F, 0F));
        PartDefinition p_tendril_3_1 = p_tendril_3.addOrReplaceChild("tendril_3_1", CubeListBuilder.create()
                        .texOffs(54, 106).mirror(false).addBox(-0.86F, 0F, -0.86F, 1.72F, 4.8F, 1.72F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_3_2 = p_tendril_3_1.addOrReplaceChild("tendril_3_2", CubeListBuilder.create()
                        .texOffs(63, 106).mirror(false).addBox(-0.72F, 0F, -0.72F, 1.44F, 4.8F, 1.44F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        PartDefinition p_tendril_3_3 = p_tendril_3_2.addOrReplaceChild("tendril_3_3", CubeListBuilder.create()
                        .texOffs(72, 106).mirror(false).addBox(-0.58F, 0F, -0.58F, 1.16F, 4.8F, 1.16F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        p_tendril_3_3.addOrReplaceChild("tendril_3_4", CubeListBuilder.create()
                        .texOffs(126, 106).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.88F, 4.8F, 0.88F)
                        .texOffs(248, 114).mirror(false).addBox(-0.4F, 4.4F, -0.4F, 0.8F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(0F, 4.6F, 0F, 0.12F, 0F, 0F));
        p_stalk.addOrReplaceChild("bud_0", CubeListBuilder.create()
                        .texOffs(86, 83).mirror(false).addBox(-2.4F, -2.2F, -2.2F, 3F, 4.4F, 4.4F)
                        .texOffs(45, 114).mirror(false).addBox(-2.8F, -0.8F, -0.8F, 1F, 1.6F, 1.6F)
                        .texOffs(0, 119).mirror(false).addBox(-3F, -0.4F, -0.4F, 0.4F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(-6.2F, -9F, -2.5F, 0F, 0F, 0F));
        p_stalk.addOrReplaceChild("bud_1", CubeListBuilder.create()
                        .texOffs(103, 83).mirror(false).addBox(-2.4F, -2.2F, -2.2F, 3F, 4.4F, 4.4F)
                        .texOffs(52, 114).mirror(false).addBox(-2.8F, -0.8F, -0.8F, 1F, 1.6F, 1.6F)
                        .texOffs(5, 119).mirror(false).addBox(-3F, -0.4F, -0.4F, 0.4F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(6.2F, -6F, 1F, 0F, 3.142F, 0F));
        p_stalk.addOrReplaceChild("bud_2", CubeListBuilder.create()
                        .texOffs(120, 83).mirror(false).addBox(-2.4F, -2.2F, -2.2F, 3F, 4.4F, 4.4F)
                        .texOffs(59, 114).mirror(false).addBox(-2.8F, -0.8F, -0.8F, 1F, 1.6F, 1.6F)
                        .texOffs(10, 119).mirror(false).addBox(-3F, -0.4F, -0.4F, 0.4F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(-4F, -4F, 5.8F, 0F, 0F, 0F));
        p_stalk.addOrReplaceChild("bud_3", CubeListBuilder.create()
                        .texOffs(137, 83).mirror(false).addBox(-2.4F, -2.2F, -2.2F, 3F, 4.4F, 4.4F)
                        .texOffs(66, 114).mirror(false).addBox(-2.8F, -0.8F, -0.8F, 1F, 1.6F, 1.6F)
                        .texOffs(15, 119).mirror(false).addBox(-3F, -0.4F, -0.4F, 0.4F, 0.8F, 0.8F),
                PartPose.offsetAndRotation(4.5F, -11F, 5.2F, 0F, 3.142F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SporeMotherEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);

        // Creeping: the root legs ripple round the base in a wave, the whole mass heaves.
        for (int i = 0; i < legUpper.length; i++) {
            float wave = Mth.sin(limbSwing * 0.6F - i * (Mth.TWO_PI / legUpper.length));
            legUpper[i].xRot += Math.max(0F, wave) * 0.55F * amt;   // positive lifts the leg
            legLower[i].xRot += wave * 0.3F * amt;
            legLower[i].xRot += Mth.sin(ageInTicks * 0.05F + i) * 0.04F;   // idle twitch
        }
        base.y -= Math.abs(Mth.sin(limbSwing * 0.6F)) * 0.8F * amt;
        stalk.zRot += Mth.sin(limbSwing * 0.3F) * 0.05F * amt;

        // Breathing: the cap swells and settles, the buds pulse out of step with it.
        float breath = CreatureLife.breath(entity, ageInTicks);
        // Scales are not part of PartPose, so resetPose leaves them alone: set them every frame.
        cap.xScale = cap.zScale = 1.0F + breath * 0.025F;
        cap.yScale = 1.0F;
        cap.y += breath * 0.3F;
        for (int i = 0; i < buds.length; i++) {
            float p = 1.0F + Mth.sin(ageInTicks * 0.11F + i * 1.7F) * 0.08F;
            buds[i].xScale = buds[i].yScale = buds[i].zScale = p;
        }
        upperStalk.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.25F;

        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.08F, 0.86F);
        cap.zRot += st.swing * 0.12F;
        cap.xRot += st.sag * 0.08F;
        for (int i = 0; i < fringe.length; i++) {
            fringe[i].xRot += st.sag * 0.35F + Mth.sin(ageInTicks * 0.09F + i) * 0.05F + amt * 0.1F;
        }
        for (int k = 0; k < TENDRILS; k++) {
            for (int j = 0; j < TENDRIL_SEGMENTS; j++) {
                float ph = ageInTicks * 0.08F + k * 1.6F - j * 0.7F;
                tendril[k][j].xRot += Mth.sin(ph) * (0.08F + j * 0.04F) + st.sag * 0.1F * j;
                tendril[k][j].zRot += Mth.cos(ph * 0.8F) * (0.06F + j * 0.03F) + st.swing * (0.1F + j * 0.08F);
            }
        }

        SporeMotherPoses.apply(this, entity, ageInTicks);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
