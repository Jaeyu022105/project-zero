package com.projectzero.client.mob.trial;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.ape.HouzhanEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * Trial 3D model for Houzhan, the Cloudstep Ape (real ~2.75-block tall stone-plated primate:
 * hunched broad torso, extruded 3D stone shoulder/chest plates, primate brow & snout,
 * stone circlet, long knuckle-reaching arms, curled tail, and segmented Pillarstone Staff).
 * Claude may polish or overwrite this model freely.
 */
public class HouzhanTrialModel extends HierarchicalModel<HouzhanEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ProjectZero.id("houzhan_trial"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tail;
    private final ModelPart staff;

    public HouzhanTrialModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.tail = this.body.getChild("tail");
        this.staff = this.rightArm.getChild("staff");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Pelvis / torso anchored at y = 10 (16 px = 1 block; total model ~42 px = 2.65 blocks)
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        // Lower waist
                        .texOffs(0, 32).addBox(-6.0F, -7.0F, -4.0F, 12, 8, 8)
                        // Broad muscular upper chest (hunched forward)
                        .texOffs(0, 12).addBox(-8.5F, -19.0F, -6.0F, 17, 12, 10)
                        // Extruded 3D stone chestplate & belt plates
                        .texOffs(56, 0).addBox(-7.5F, -17.5F, -7.2F, 15, 9, 2)
                        .texOffs(56, 12).addBox(-6.5F, -4.0F, -4.8F, 13, 3, 10)
                        // Back stone ridge plates (depth from behind)
                        .texOffs(56, 26).addBox(-6.0F, -18.0F, 3.8F, 12, 10, 2),
                PartPose.offset(0.0F, 10.0F, 0.0F));

        // Primate head with protruding brow, muzzle, ears & 3D stone circlet
        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.5F, -5.0F, 9, 8, 8)
                        // Brow ridge
                        .texOffs(34, 0).addBox(-5.0F, -7.5F, -6.2F, 10, 2, 2)
                        // Snout / jaw
                        .texOffs(34, 4).addBox(-3.5F, -4.0F, -6.8F, 7, 4, 3)
                        // Ears
                        .texOffs(34, 12).addBox(-6.0F, -6.5F, -2.0F, 2, 3, 2)
                        .texOffs(42, 12).addBox(4.0F, -6.5F, -2.0F, 2, 3, 2)
                        // 3D Stone Circlet halo/crown
                        .texOffs(56, 40).addBox(-5.2F, -9.2F, -5.6F, 10, 2, 10, new CubeDeformation(0.2F)),
                PartPose.offset(0.0F, -18.5F, -3.5F));

        // Long powerful ape arms (reach past knees!) with 3D stone pauldrons & bracers
        PartDefinition rightArm = body.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        // Upper arm
                        .texOffs(0, 48).addBox(-4.5F, -2.0F, -3.0F, 5, 13, 6)
                        // Heavy forearm
                        .texOffs(22, 48).addBox(-5.0F, 10.5F, -3.5F, 6, 13, 7)
                        // 3D Stone Pauldron (angled layered armor)
                        .texOffs(56, 52).addBox(-6.0F, -3.5F, -4.0F, 7, 6, 8)
                        // 3D Stone Bracer
                        .texOffs(86, 0).addBox(-5.5F, 16.0F, -4.0F, 7, 5, 8),
                PartPose.offset(-9.0F, -16.5F, -1.5F));

        // 3D Segmented Pillarstone Staff held in right hand
        rightArm.addOrReplaceChild("staff",
                CubeListBuilder.create()
                        .texOffs(96, 16).addBox(-1.2F, -1.2F, -24.0F, 2.4F, 2.4F, 44.0F)
                        // Gold/jade end caps with extra depth
                        .texOffs(86, 16).addBox(-2.0F, -2.0F, -25.5F, 4.0F, 4.0F, 5.0F)
                        .texOffs(86, 26).addBox(-2.0F, -2.0F, 16.5F, 4.0F, 4.0F, 5.0F),
                PartPose.offset(-2.0F, 21.5F, -1.0F));

        body.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(0, 48).mirror().addBox(-0.5F, -2.0F, -3.0F, 5, 13, 6)
                        .texOffs(22, 48).mirror().addBox(-1.0F, 10.5F, -3.5F, 6, 13, 7)
                        .texOffs(56, 52).mirror().addBox(-1.0F, -3.5F, -4.0F, 7, 6, 8)
                        .texOffs(86, 0).mirror().addBox(-1.5F, 16.0F, -4.0F, 7, 5, 8),
                PartPose.offset(9.0F, -16.5F, -1.5F));

        // Curled cloud-ape tail (3 stepped segments)
        PartDefinition tail = body.addOrReplaceChild("tail",
                CubeListBuilder.create()
                        .texOffs(40, 32).addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9)
                        .texOffs(40, 44).addBox(-1.2F, -5.5F, 7.5F, 2.4F, 6, 3)
                        .texOffs(48, 44).addBox(-1.2F, -7.5F, 5.5F, 2.4F, 3, 4),
                PartPose.offset(0.0F, -2.0F, 4.0F));

        // Sturdy primate legs with stone shin guards
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(40, 18).addBox(-3.0F, 0.0F, -3.0F, 6, 14, 6)
                        .texOffs(86, 38).addBox(-3.5F, 6.0F, -3.6F, 7, 6, 7),
                PartPose.offset(-4.0F, 10.0F, 0.5F));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(40, 18).mirror().addBox(-3.0F, 0.0F, -3.0F, 6, 14, 6)
                        .texOffs(86, 38).mirror().addBox(-3.5F, 6.0F, -3.6F, 7, 6, 7),
                PartPose.offset(4.0F, 10.0F, 0.5F));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(HouzhanEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        // Ape hunch & breath
        float breath = Mth.sin(ageInTicks * 0.08F) * 0.04F;
        this.body.xRot = 0.14F + breath;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        this.head.xRot = -0.10F + headPitch * Mth.DEG_TO_RAD * 0.7F;

        // Heavy ape stride
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6F) * 0.75F * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6F + Mth.PI) * 0.75F * limbSwingAmount;
        this.rightArm.xRot = Mth.cos(limbSwing * 0.6F + Mth.PI) * 0.55F * limbSwingAmount - 0.25F;
        this.leftArm.xRot = Mth.cos(limbSwing * 0.6F) * 0.65F * limbSwingAmount;
        this.tail.yRot = Mth.sin(ageInTicks * 0.11F) * 0.32F;
        this.tail.xRot = 0.25F + Mth.cos(ageInTicks * 0.09F) * 0.12F;

        // Attack poses driven by EnemyAttackController phase
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        switch (phase) {
            case WINDUP -> {
                if ("long_sweep".equals(id)) {
                    this.body.yRot = -0.55F;
                    this.rightArm.xRot = -1.25F;
                    this.rightArm.zRot = 0.65F;
                } else if ("reaching_thrust".equals(id)) {
                    this.rightArm.xRot = -1.45F;
                    this.staff.z = -6.0F;
                } else {
                    this.rightArm.xRot = -2.35F;
                    this.leftArm.xRot = -1.65F;
                }
            }
            case SIGNAL -> {
                if ("long_sweep".equals(id)) {
                    this.body.yRot = -0.85F;
                    this.rightArm.xRot = -1.1F;
                    this.rightArm.zRot = 0.95F;
                } else if ("reaching_thrust".equals(id)) {
                    this.rightArm.xRot = -1.55F;
                    this.staff.z = -12.0F;
                } else {
                    this.rightArm.xRot = -2.65F;
                    this.leftArm.xRot = -2.15F;
                    this.body.xRot = -0.12F;
                }
            }
            case STRIKE -> {
                if ("long_sweep".equals(id)) {
                    this.body.yRot = 0.85F;
                    this.rightArm.xRot = -0.85F;
                    this.rightArm.zRot = -0.85F;
                } else if ("reaching_thrust".equals(id)) {
                    this.rightArm.xRot = -1.55F;
                    this.staff.z = -24.0F;
                } else {
                    this.body.xRot = 0.48F;
                    this.rightArm.xRot = 0.65F;
                    this.leftArm.xRot = 0.45F;
                }
            }
            case END_POSE -> {
                this.body.xRot = 0.32F;
                this.rightArm.xRot = 0.35F;
            }
            default -> {}
        }
    }
}
