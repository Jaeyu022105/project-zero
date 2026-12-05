package com.projectzero.client.mob.trial;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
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
 * Trial 3D winged drake model for Young Wyvern (Shattered Sky Plateau):
 * horned dragon head with snapping jaw, arched neck, ribbed chest, 2 articulated multi-segment
 * wings with wing-claws and wide leather membranes, 2 hind talon legs, and a 3-segment barbed tail.
 * Claude may polish or overwrite this model freely.
 */
public class YoungWyvernTrialModel extends HierarchicalModel<YoungWyvernEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ProjectZero.id("young_wyvern_trial"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart leftWingInner;
    private final ModelPart leftWingOuter;
    private final ModelPart rightWingInner;
    private final ModelPart rightWingOuter;
    private final ModelPart tailBase;
    private final ModelPart tailTip;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public YoungWyvernTrialModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = this.body.getChild("neck");
        this.head = this.neck.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.leftWingInner = this.body.getChild("left_wing_inner");
        this.leftWingOuter = this.leftWingInner.getChild("left_wing_outer");
        this.rightWingInner = this.body.getChild("right_wing_inner");
        this.rightWingOuter = this.rightWingInner.getChild("right_wing_outer");
        this.tailBase = this.body.getChild("tail_base");
        this.tailTip = this.tailBase.getChild("tail_tip");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Deep draconic chest + dorsal spine ridge
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -5.0F, -10.0F, 12, 10, 20)
                        // Dorsal ridge spines
                        .texOffs(44, 0).addBox(-1.5F, -8.0F, -8.0F, 3, 3, 16),
                PartPose.offset(0.0F, 11.0F, 0.0F));

        // Arched scaly neck
        PartDefinition neck = body.addOrReplaceChild("neck",
                CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-3.5F, -3.5F, -10.0F, 7, 7, 11),
                PartPose.offset(0.0F, -2.0F, -9.5F));

        // Horned wyvern head + snout + swept-back horns
        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(36, 30).addBox(-4.0F, -4.0F, -7.0F, 8, 6, 8)
                        // Snout
                        .texOffs(36, 44).addBox(-2.5F, -2.0F, -13.0F, 5, 3, 6)
                        // Swept-back horns
                        .texOffs(68, 30).addBox(-4.2F, -6.0F, -2.0F, 2, 3, 7)
                        .texOffs(68, 30).mirror().addBox(2.2F, -6.0F, -2.0F, 2, 3, 7),
                PartPose.offset(0.0F, -1.0F, -9.5F));

        head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(58, 44).addBox(-2.2F, 0.0F, -7.5F, 4.4F, 2, 8),
                PartPose.offset(0.0F, 1.2F, -5.0F));

        // Articulated Left Wing (inner arm + membrane + outer fan)
        PartDefinition leftWingInner = body.addOrReplaceChild("left_wing_inner",
                CubeListBuilder.create()
                        // Wing bone spar
                        .texOffs(0, 48).addBox(0.0F, -1.5F, -1.5F, 16, 3, 3)
                        // Inner leather membrane
                        .texOffs(0, 56).addBox(0.0F, 0.0F, 1.0F, 16, 1, 14),
                PartPose.offset(5.5F, -3.5F, -6.0F));

        leftWingInner.addOrReplaceChild("left_wing_outer",
                CubeListBuilder.create()
                        .texOffs(0, 48).addBox(0.0F, -1.0F, -1.0F, 18, 2, 2)
                        .texOffs(46, 56).addBox(0.0F, 0.0F, 0.5F, 18, 1, 12),
                PartPose.offset(16.0F, 0.0F, 0.0F));

        // Articulated Right Wing
        PartDefinition rightWingInner = body.addOrReplaceChild("right_wing_inner",
                CubeListBuilder.create()
                        .texOffs(0, 48).mirror().addBox(-16.0F, -1.5F, -1.5F, 16, 3, 3)
                        .texOffs(0, 56).mirror().addBox(-16.0F, 0.0F, 1.0F, 16, 1, 14),
                PartPose.offset(-5.5F, -3.5F, -6.0F));

        rightWingInner.addOrReplaceChild("right_wing_outer",
                CubeListBuilder.create()
                        .texOffs(0, 48).mirror().addBox(-18.0F, -1.0F, -1.0F, 18, 2, 2)
                        .texOffs(46, 56).mirror().addBox(-18.0F, 0.0F, 0.5F, 18, 1, 12),
                PartPose.offset(-16.0F, 0.0F, 0.0F));

        // 2-segment barbed tail
        PartDefinition tailBase = body.addOrReplaceChild("tail_base",
                CubeListBuilder.create()
                        .texOffs(68, 0).addBox(-3.0F, -3.0F, 0.0F, 6, 6, 14),
                PartPose.offset(0.0F, -1.0F, 9.5F));

        tailBase.addOrReplaceChild("tail_tip",
                CubeListBuilder.create()
                        .texOffs(68, 20).addBox(-1.8F, -1.8F, 0.0F, 3.6F, 3.6F, 12)
                        // Barbed spade tip
                        .texOffs(98, 20).addBox(-4.0F, -1.0F, 10.0F, 8, 2, 5),
                PartPose.offset(0.0F, 0.0F, 13.5F));

        // 2 muscular hind legs + talons
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(92, 0).addBox(-2.5F, 0.0F, -2.5F, 5, 12, 5)
                        .texOffs(92, 34).addBox(-3.0F, 11.0F, -5.5F, 6, 2, 6),
                PartPose.offset(5.0F, 11.0F, 4.0F));

        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(92, 0).mirror().addBox(-2.5F, 0.0F, -2.5F, 5, 12, 5)
                        .texOffs(92, 34).mirror().addBox(-3.0F, 11.0F, -5.5F, 6, 2, 6),
                PartPose.offset(-5.0F, 11.0F, 4.0F));

        return LayerDefinition.create(mesh, 128, 80);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(YoungWyvernEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.75F;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F;
        this.neck.xRot = -0.22F;

        // Articulated wing flap (inner & outer wing phase-offset for organic flight!)
        float flapSpeed = entity.onGround() ? 0.14F : 0.34F;
        float flapAmp = entity.onGround() ? 0.25F : 0.65F;
        float flap = Mth.sin(ageInTicks * flapSpeed) * flapAmp;
        this.leftWingInner.zRot = -0.20F + flap;
        this.leftWingOuter.zRot = 0.25F + Mth.sin(ageInTicks * flapSpeed - 0.6F) * (flapAmp * 0.7F);
        this.rightWingInner.zRot = 0.20F - flap;
        this.rightWingOuter.zRot = -0.25F - Mth.sin(ageInTicks * flapSpeed - 0.6F) * (flapAmp * 0.7F);

        // Sweeping tail wave
        this.tailBase.yRot = Mth.sin(ageInTicks * 0.12F) * 0.22F;
        this.tailTip.yRot = Mth.sin(ageInTicks * 0.12F - 0.8F) * 0.32F;

        // Stride
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.65F) * 0.75F * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.65F + Mth.PI) * 0.75F * limbSwingAmount;

        // Attack animations
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            if ("wyvern_fireball".equals(id)) {
                this.jaw.xRot = 0.65F;
                this.neck.xRot = -0.45F;
            } else if ("tail_whip".equals(id)) {
                this.tailBase.yRot = -0.85F;
                this.tailTip.yRot = -0.65F;
            }
        } else if (phase == EnemyAttackPhase.STRIKE) {
            if ("wyvern_fireball".equals(id)) {
                this.jaw.xRot = 0.45F;
                this.neck.xRot = 0.10F;
            } else if ("tail_whip".equals(id)) {
                this.tailBase.yRot = 0.95F;
                this.tailTip.yRot = 0.85F;
            }
        }
    }
}
