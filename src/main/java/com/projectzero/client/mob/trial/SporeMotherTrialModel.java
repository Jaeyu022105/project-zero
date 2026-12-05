package com.projectzero.client.mob.trial;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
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
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * Trial 3D model for The Spore Mother (C-rank Capwood biome lord):
 * massive multi-tiered 3D mushroom canopy with under-gills and rim nodules, bulbous fungal
 * stalk body with glowing bud sacs, rooted skirt base, and 4 articulated writhing tendrils.
 * Claude may polish or overwrite this model freely.
 */
public class SporeMotherTrialModel extends HierarchicalModel<SporeMotherEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ProjectZero.id("spore_mother_trial"), "main");

    private final ModelPart root;
    private final ModelPart stalk;
    private final ModelPart canopy;
    private final ModelPart tendrilFL;
    private final ModelPart tendrilFR;
    private final ModelPart tendrilBL;
    private final ModelPart tendrilBR;

    public SporeMotherTrialModel(ModelPart root) {
        this.root = root;
        this.stalk = root.getChild("stalk");
        this.canopy = this.stalk.getChild("canopy");
        this.tendrilFL = this.stalk.getChild("tendril_fl");
        this.tendrilFR = this.stalk.getChild("tendril_fr");
        this.tendrilBL = this.stalk.getChild("tendril_bl");
        this.tendrilBR = this.stalk.getChild("tendril_br");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Thick rooted fungal skirt + bulbous stalk (~45 px tall = 2.8 blocks!)
        PartDefinition stalk = root.addOrReplaceChild("stalk",
                CubeListBuilder.create()
                        // Rooted wide base skirt
                        .texOffs(0, 44).addBox(-11.0F, -8.0F, -11.0F, 22, 8, 22)
                        // Bulbous lower torso
                        .texOffs(0, 14).addBox(-8.5F, -22.0F, -8.5F, 17, 15, 17)
                        // Upper neck column
                        .texOffs(68, 0).addBox(-6.0F, -32.0F, -6.0F, 12, 11, 12)
                        // Glowing hatching bud sacs protruding on flanks
                        .texOffs(88, 24).addBox(-11.0F, -18.0F, -4.0F, 4, 7, 7)
                        .texOffs(88, 24).mirror().addBox(7.0F, -17.0F, -3.0F, 4, 7, 7)
                        .texOffs(88, 38).addBox(-4.5F, -16.0F, -10.5F, 9, 6, 3),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        // Massive 3-tier layered mushroom canopy with glowing gills underneath
        PartDefinition canopy = stalk.addOrReplaceChild("canopy",
                CubeListBuilder.create()
                        // Underside spore gills (bright bioluminescent yellow-green)
                        .texOffs(0, 74).addBox(-14.0F, -2.0F, -14.0F, 28, 3, 28)
                        // Wide main cap brim
                        .texOffs(0, 105).addBox(-16.0F, -7.0F, -16.0F, 32, 6, 32)
                        // Mid dome tier
                        .texOffs(68, 46).addBox(-12.0F, -12.0F, -12.0F, 24, 5, 24)
                        // Crown peak cap
                        .texOffs(88, 76).addBox(-7.0F, -15.5F, -7.0F, 14, 4, 14),
                PartPose.offset(0.0F, -32.0F, 0.0F));

        // 4 articulated hanging tendrils (two-segment vines)
        stalk.addOrReplaceChild("tendril_fl",
                CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1.5F, 0.0F, -1.5F, 3, 14, 3)
                        .texOffs(112, 18).addBox(-1.0F, 13.0F, -1.0F, 2, 10, 2),
                PartPose.offset(-9.5F, -26.0F, -8.5F));

        stalk.addOrReplaceChild("tendril_fr",
                CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1.5F, 0.0F, -1.5F, 3, 14, 3)
                        .texOffs(112, 18).addBox(-1.0F, 13.0F, -1.0F, 2, 10, 2),
                PartPose.offset(9.5F, -26.0F, -8.5F));

        stalk.addOrReplaceChild("tendril_bl",
                CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1.5F, 0.0F, -1.5F, 3, 14, 3)
                        .texOffs(112, 18).addBox(-1.0F, 13.0F, -1.0F, 2, 10, 2),
                PartPose.offset(-9.5F, -26.0F, 8.5F));

        stalk.addOrReplaceChild("tendril_br",
                CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1.5F, 0.0F, -1.5F, 3, 14, 3)
                        .texOffs(112, 18).addBox(-1.0F, 13.0F, -1.0F, 2, 10, 2),
                PartPose.offset(9.5F, -26.0F, 8.5F));

        return LayerDefinition.create(mesh, 128, 144);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SporeMotherEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        float pulse = Mth.sin(ageInTicks * 0.09F);
        this.canopy.y = -32.0F + pulse * 0.7F;
        this.canopy.zRot = Mth.sin(ageInTicks * 0.05F) * 0.06F;
        this.stalk.zRot = Mth.cos(limbSwing * 0.5F) * 0.08F * limbSwingAmount;

        float sway = Mth.sin(ageInTicks * 0.14F) * 0.22F;
        this.tendrilFL.zRot = 0.25F + sway;
        this.tendrilFR.zRot = -0.25F - sway;
        this.tendrilBL.zRot = 0.22F - sway;
        this.tendrilBR.zRot = -0.22F + sway;

        if (entity.isGrabbing()) {
            this.tendrilFL.xRot = -1.35F;
            this.tendrilFR.xRot = -1.35F;
            return;
        }

        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            if ("spore_cloud".equals(id)) {
                this.canopy.y = -35.0F;
                this.tendrilFL.zRot = 0.85F;
                this.tendrilFR.zRot = -0.85F;
            } else {
                this.tendrilFL.xRot = -1.4F;
                this.tendrilFR.xRot = -1.4F;
            }
        } else if (phase == EnemyAttackPhase.STRIKE) {
            this.canopy.y = -29.5F;
            this.tendrilFL.xRot = -0.6F;
            this.tendrilFR.xRot = -0.6F;
        }
    }
}
