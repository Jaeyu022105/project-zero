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
import com.projectzero.mobs.scalekin.ScalekinBroodPriestEntity;

/**
 * Scalekin Brood-priest (built in {@code tools/mobs/round2.py}): stooped, leaning on the charm staff, which it plants
 * ahead with each step. Attacks: {@code lay_clutch} (staff and claw raised high, head back) and {@code staff_jab}.
 */
public class ScalekinBroodPriestModel extends Round2BipedModel<ScalekinBroodPriestEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("scalekin_brood_priest"), "main");

    private final ModelPart cloak;

    public ScalekinBroodPriestModel(ModelPart root) {
        super(root);
        cloak = body.getChild("cloak");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(42, 0).mirror(false).addBox(-4F, -11F, -2.5F, 8F, 11F, 5F),
                PartPose.offsetAndRotation(0F, 15F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(34, 25).mirror(false).addBox(-2.7F, -4F, -3F, 5.4F, 4F, 5F)
                        .texOffs(0, 38).mirror(false).addBox(-1.9F, -3F, -6.4F, 3.8F, 2.2F, 3.4F)
                        .texOffs(27, 46).mirror(false).addBox(-2.75F, -3.2F, -2.2F, 0.2F, 1F, 1.2F)
                        .texOffs(34, 46).mirror().addBox(2.55F, -3.2F, -2.2F, 0.2F, 1F, 1.2F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("hood", CubeListBuilder.create()
                        .texOffs(95, 0).mirror(false).addBox(-3.6F, -5F, -2.4F, 7.2F, 5.2F, 5.8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(92, 25).mirror(false).addBox(-1.7F, 0F, -4.4F, 3.4F, 1.2F, 5.2F),
                PartPose.offsetAndRotation(0F, -0.8F, -2F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_frill", CubeListBuilder.create()
                        .texOffs(47, 38).mirror(false).addBox(-0.2F, -2.2F, -0.5F, 0.8F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(2.7F, -3F, 0.5F, 0F, 0F, 0.5F));
        p_head.addOrReplaceChild("right_frill", CubeListBuilder.create()
                        .texOffs(56, 38).mirror().addBox(-0.6F, -2.2F, -0.5F, 0.8F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(-2.7F, -3F, 0.5F, 0F, 0F, -0.5F));
        p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(69, 0).mirror(false).addBox(-1.4F, -1F, -1.4F, 2.8F, 10F, 2.8F),
                PartPose.offsetAndRotation(5.4F, -9.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(82, 0).mirror().addBox(-1.4F, -1F, -1.4F, 2.8F, 10F, 2.8F),
                PartPose.offsetAndRotation(-5.4F, -9.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 8.5F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.6F, -14F, -0.6F, 1.2F, 22F, 1.2F)
                        .texOffs(0, 46).mirror(false).addBox(0.5F, -13F, -0.7F, 1.4F, 1.8F, 1.4F)
                        .texOffs(9, 46).mirror().addBox(-2.1F, -11.5F, -0.7F, 1.4F, 1.8F, 1.4F)
                        .texOffs(18, 46).mirror(false).addBox(0.3F, -10F, -0.7F, 1.4F, 1.8F, 1.4F)
                        .texOffs(65, 38).mirror(false).addBox(-1.2F, -16.5F, -1.2F, 2.4F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(0F, 0.5F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("cloak", CubeListBuilder.create()
                        .texOffs(9, 0).mirror(false).addBox(-4.6F, 0F, -3F, 9.2F, 13F, 6F)
                        .texOffs(57, 25).mirror(false).addBox(-5F, -0.5F, -3.2F, 10F, 2F, 6.4F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(17, 38).mirror(false).addBox(-1.4F, -1.4F, 0F, 2.8F, 2.8F, 4F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.5F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(32, 38).mirror(false).addBox(-1.027F, -1.027F, 0F, 2.053F, 2.053F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 3.7F, -0.12F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(78, 38).mirror(false).addBox(-0.653F, -0.653F, 0F, 1.307F, 1.307F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 3.7F, -0.12F, 0F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 25).mirror(false).addBox(-1.7F, 0F, -1.7F, 3.4F, 8F, 3.4F)
                        .texOffs(91, 38).mirror(false).addBox(-1.9F, 8F, -2.7F, 3.8F, 1F, 4.6F),
                PartPose.offsetAndRotation(2.2F, 15F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(17, 25).mirror().addBox(-1.7F, 0F, -1.7F, 3.4F, 8F, 3.4F)
                        .texOffs(110, 38).mirror().addBox(-1.9F, 8F, -2.7F, 3.8F, 1F, 4.6F),
                PartPose.offsetAndRotation(-2.2F, 15F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "lay_clutch" -> Style.RAISE;
            case "staff_jab" -> Style.THRUST;
            default -> null;
        };
    }

    @Override
    protected float armSwing(ScalekinBroodPriestEntity e) {
        return 0.3F;
    }

    @Override
    protected void poseState(ScalekinBroodPriestEntity e, float age, float walk) {
        rightArm.xRot -= 0.55F + Math.max(0F, Mth.sin(age * 0.6662F * 0.5F)) * 0.25F * walk;   // staff planted ahead
        if (weapon != null) weapon.xRot += 0.55F;                          // keep the staff upright
        cloak.xRot -= Math.max(0F, body.xRot) * 0.5F + walk * 0.12F;       // the hem hangs and trails
        head.xRot -= 0.2F;
    }
}
