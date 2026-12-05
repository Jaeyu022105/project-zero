package com.projectzero.client.mob.trial;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.orc.WargEntity;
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
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * Trial 3D quadruped wolf-beast model for Warg (muscular hunched shoulders & mane ruff,
 * elongated head with ears, snout & articulated snapping lower jaw, 4 legs, bushy tail).
 * Claude may polish or overwrite this model freely.
 */
public class WargTrialModel extends HierarchicalModel<WargEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ProjectZero.id("warg_trial"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart legFL;
    private final ModelPart legFR;
    private final ModelPart legBL;
    private final ModelPart legBR;
    private final ModelPart tail;

    public WargTrialModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.tail = this.body.getChild("tail");
        this.legFL = root.getChild("leg_fl");
        this.legFR = root.getChild("leg_fr");
        this.legBL = root.getChild("leg_bl");
        this.legBR = root.getChild("leg_br");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Muscular quadruped torso + thick shaggy shoulder mane ruff
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        // Hindquarters / waist
                        .texOffs(0, 22).addBox(-4.5F, -4.5F, -1.0F, 9, 8, 12)
                        // Broad deep ribcage & hunched shoulder mane
                        .texOffs(0, 0).addBox(-6.0F, -6.5F, -11.0F, 12, 11, 11)
                        // Dorsal spiky ruff ridge
                        .texOffs(46, 0).addBox(-2.5F, -8.5F, -10.0F, 5, 3, 10),
                PartPose.offset(0.0F, 13.0F, 1.0F));

        // Wolf head with upper snout, fangs & pointed ears
        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 42).addBox(-4.0F, -4.0F, -6.0F, 8, 7, 7)
                        // Upper snout
                        .texOffs(30, 42).addBox(-2.5F, -1.5F, -11.5F, 5, 3, 6)
                        // Pointed ears
                        .texOffs(30, 52).addBox(-4.0F, -7.0F, -2.0F, 2, 3, 2)
                        .texOffs(38, 52).addBox(2.0F, -7.0F, -2.0F, 2, 3, 2),
                PartPose.offset(0.0F, -2.0F, -11.0F));

        // Articulated snapping lower jaw
        head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(46, 42).addBox(-2.0F, 0.0F, -6.0F, 4, 2, 6),
                PartPose.offset(0.0F, 1.5F, -5.0F));

        // Bushy tail
        body.addOrReplaceChild("tail",
                CubeListBuilder.create()
                        .texOffs(46, 16).addBox(-2.0F, -1.5F, 0.0F, 4, 4, 11),
                PartPose.offset(0.0F, -2.0F, 10.5F));

        // 4 muscular legs
        root.addOrReplaceChild("leg_fl",
                CubeListBuilder.create().texOffs(46, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 11, 4),
                PartPose.offset(-4.0F, 13.0F, -7.0F));
        root.addOrReplaceChild("leg_fr",
                CubeListBuilder.create().texOffs(46, 32).mirror().addBox(-2.0F, 0.0F, -2.0F, 4, 11, 4),
                PartPose.offset(4.0F, 13.0F, -7.0F));
        root.addOrReplaceChild("leg_bl",
                CubeListBuilder.create().texOffs(46, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 11, 4),
                PartPose.offset(-3.5F, 13.0F, 8.0F));
        root.addOrReplaceChild("leg_br",
                CubeListBuilder.create().texOffs(46, 32).mirror().addBox(-2.0F, 0.0F, -2.0F, 4, 11, 4),
                PartPose.offset(3.5F, 13.0F, 8.0F));

        return LayerDefinition.create(mesh, 96, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WargEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F;

        // Quadruped gallop cycle
        float stride = Mth.cos(limbSwing * 0.75F) * 1.05F * limbSwingAmount;
        this.legFL.xRot = stride;
        this.legBR.xRot = stride;
        this.legFR.xRot = -stride;
        this.legBL.xRot = -stride;

        this.tail.yRot = Mth.sin(ageInTicks * 0.22F) * 0.35F;
        this.tail.xRot = -0.35F;

        // Snapping jaw on bite/pounce
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        switch (phase) {
            case WINDUP, SIGNAL -> {
                this.jaw.xRot = 0.65F;
                this.head.xRot -= 0.25F;
            }
            case STRIKE -> {
                this.jaw.xRot = 0.05F;
                this.head.xRot += 0.35F;
            }
            default -> this.jaw.xRot = 0.08F + Mth.sin(ageInTicks * 0.12F) * 0.06F;
        }
    }
}
