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
import com.projectzero.mobs.vowless.VowlessSwornEntity;

/**
 * Vowless Sworn (built in {@code tools/mobs/round2.py}): empty plate with a cold flame in the helm (it shrinks as the
 * flame burns down), sword and kite shield held forward. Salutes before its first blow and lowers its sword while it
 * waits in the duel line. Attacks: {@code oath_cut} (a wide cut) and {@code shield_bash}.
 */
public class VowlessSwornModel extends Round2BipedModel<VowlessSwornEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("vowless_sworn"), "main");

    private final ModelPart flame, plume;

    public VowlessSwornModel(ModelPart root) {
        super(root);
        flame = head.getChild("flame");
        plume = head.getChild("plume");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(19, 0).mirror(false).addBox(-4.5F, -13F, -2.5F, 9F, 13F, 5F)
                        .texOffs(53, 20).mirror(false).addBox(-4F, -2F, -2.6F, 8F, 3F, 5.2F)
                        .texOffs(32, 35).mirror(false).addBox(-4.7F, -13F, -2.7F, 9.4F, 1F, 5.4F),
                PartPose.offsetAndRotation(0F, 11F, 0F, 0F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(7, 20).mirror(false).addBox(-3F, -7F, -3F, 6F, 7F, 6F)
                        .texOffs(18, 44).mirror(false).addBox(-2.4F, -4.8F, -3.15F, 4.8F, 1F, 0.2F)
                        .texOffs(0, 35).mirror(false).addBox(-0.5F, -8.6F, -2.6F, 1F, 1.8F, 5.2F),
                PartPose.offsetAndRotation(0F, -13F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("flame", CubeListBuilder.create()
                        .texOffs(15, 35).mirror(false).addBox(-2F, -2.2F, -2F, 4F, 3.6F, 4F),
                PartPose.offsetAndRotation(0F, -4.3F, -1F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("plume", CubeListBuilder.create()
                        .texOffs(111, 35).mirror(false).addBox(-0.6F, -3.5F, -0.6F, 1.2F, 3.5F, 1.2F),
                PartPose.offsetAndRotation(0F, -7.5F, 1F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(48, 0).mirror(false).addBox(-1.7F, -1F, -1.7F, 3.4F, 12F, 3.4F),
                PartPose.offsetAndRotation(6.2F, -11.5F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("shield", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(0F, -5F, -4F, 1F, 11F, 8F)
                        .texOffs(0, 20).mirror(false).addBox(1F, -5.2F, -0.6F, 0.4F, 11.4F, 1.2F)
                        .texOffs(32, 20).mirror(false).addBox(1F, -1F, -4.2F, 0.4F, 1.2F, 8.4F),
                PartPose.offsetAndRotation(2F, 5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(65, 0).mirror().addBox(-1.7F, -1F, -1.7F, 3.4F, 12F, 3.4F),
                PartPose.offsetAndRotation(-6.2F, -11.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 44).mirror(false).addBox(-1.8F, -0.6F, -0.6F, 3.6F, 1.2F, 1.2F)
                        .texOffs(13, 44).mirror(false).addBox(-0.5F, -0.5F, -0.5F, 1F, 3F, 1F)
                        .texOffs(82, 0).mirror(false).addBox(-0.8F, -15F, -0.3F, 1.6F, 14.4F, 0.6F),
                PartPose.offsetAndRotation(0F, 0.5F, -0.5F, 1.571F, 0F, 0F));
        p_body.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                        .texOffs(82, 20).mirror(false).addBox(-2.4F, -1.4F, -2.6F, 4.8F, 3F, 5.2F),
                PartPose.offsetAndRotation(6.2F, -12.8F, 0F, 0F, 0F, -0.25F));
        p_body.addOrReplaceChild("right_pauldron", CubeListBuilder.create()
                        .texOffs(105, 20).mirror().addBox(-2.4F, -1.4F, -2.6F, 4.8F, 3F, 5.2F),
                PartPose.offsetAndRotation(-6.2F, -12.8F, 0F, 0F, 0F, 0.25F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(89, 0).mirror(false).addBox(-1.95F, 0F, -1.95F, 3.9F, 12F, 3.9F)
                        .texOffs(65, 35).mirror(false).addBox(-2.15F, 12F, -2.95F, 4.3F, 1F, 5.1F),
                PartPose.offsetAndRotation(2.45F, 11F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(106, 0).mirror().addBox(-1.95F, 0F, -1.95F, 3.9F, 12F, 3.9F)
                        .texOffs(88, 35).mirror().addBox(-2.15F, 12F, -2.95F, 4.3F, 1F, 5.1F),
                PartPose.offsetAndRotation(-2.45F, 11F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "oath_cut" -> Style.SWEEP;
            case "shield_bash" -> Style.BASH;
            default -> null;
        };
    }

    @Override
    protected float armSwing(VowlessSwornEntity e) {
        return e.beastState() == VowlessSwornEntity.STATE_HOLDING ? 0.2F : 0.6F;
    }

    @Override
    protected boolean running(VowlessSwornEntity e) {
        return e.beastState() == VowlessSwornEntity.STATE_CHARGING;
    }

    @Override
    protected void poseState(VowlessSwornEntity e, float age, float walk) {
        float frac = e.flameFraction();
        float flicker = 1F + Mth.sin(age * 0.9F) * 0.08F + Mth.sin(age * 1.7F) * 0.05F;
        flame.xScale = flame.zScale = 0.35F + 0.65F * frac;
        flame.yScale = (0.35F + 0.65F * frac) * flicker;
        plume.visible = frac > 0.5F;
        plume.yScale = flicker;
        switch (e.beastState()) {
            case VowlessSwornEntity.STATE_SALUTE -> {
                rightArm.xRot = -2.3F; rightArm.yRot = 0.35F; rightArm.zRot = 0.45F;  // blade raised to the helm
                head.xRot += 0.12F;
                leftArm.xRot += 0.1F;
            }
            case VowlessSwornEntity.STATE_HOLDING -> {
                rightArm.xRot += 0.25F;                                       // weapon lowered, waiting its turn
                if (weapon != null) weapon.xRot += 0.6F;
                head.xRot += 0.15F;
            }
            case VowlessSwornEntity.STATE_CHARGING -> {
                rightArm.xRot = -1.45F; rightArm.yRot = 0.2F;                 // lance couched
                body.xRot += 0.1F;
                head.xRot -= 0.2F;
            }
            default -> { }
        }
        leftArm.xRot -= 0.55F; leftArm.yRot -= 0.25F;                       // shield up
    }
}
