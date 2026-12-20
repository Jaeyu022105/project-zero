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
import com.projectzero.mobs.scalekin.ScalekinWarriorEntity;

/**
 * Scalekin Warrior (built in {@code tools/mobs/round2.py}): a squat waddle with the tail swinging, club hung low;
 * braced ({@code STATE_GUARD}) it crouches behind the salt buckler with its head tucked. Attacks: {@code club_smash}
 * (club up over the shoulder, then down) and {@code shell_rush} (head down, shell first). Hatchlings use the same
 * model at a smaller scale.
 */
public class ScalekinWarriorModel extends Round2BipedModel<ScalekinWarriorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("scalekin_warrior"), "main");

    private final ModelPart shell;

    public ScalekinWarriorModel(ModelPart root) {
        super(root);
        shell = body.getChild("shell");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-5F, -10F, -3F, 10F, 10F, 6F)
                        .texOffs(51, 17).mirror(false).addBox(-3.5F, -9F, -3.2F, 7F, 8F, 0.4F),
                PartPose.offsetAndRotation(0F, 16F, 0F, 0.18F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(68, 17).mirror(false).addBox(-3F, -4F, -3F, 6F, 4F, 5F)
                        .texOffs(0, 39).mirror(false).addBox(-2.2F, -3F, -6F, 4.4F, 2.2F, 3F)
                        .texOffs(44, 39).mirror(false).addBox(-3.05F, -3.2F, -2.2F, 0.2F, 1F, 1.2F)
                        .texOffs(51, 39).mirror().addBox(2.85F, -3.2F, -2.2F, 0.2F, 1F, 1.2F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(36, 30).mirror(false).addBox(-2F, 0F, -4F, 4F, 1.2F, 4.8F),
                PartPose.offsetAndRotation(0F, -0.8F, -2F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_frill", CubeListBuilder.create()
                        .texOffs(17, 39).mirror(false).addBox(-0.2F, -2.2F, -0.5F, 0.8F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(3F, -3F, 0.5F, 0F, 0F, 0.5F));
        p_head.addOrReplaceChild("right_frill", CubeListBuilder.create()
                        .texOffs(26, 39).mirror().addBox(-0.6F, -2.2F, -0.5F, 0.8F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(-3F, -3F, 0.5F, 0F, 0F, -0.5F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(52, 0).mirror(false).addBox(-1.8F, -1F, -1.8F, 3.6F, 9F, 3.6F),
                PartPose.offsetAndRotation(6.8F, -8.5F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("buckler", CubeListBuilder.create()
                        .texOffs(33, 0).mirror(false).addBox(0F, -3.5F, -3.5F, 1.4F, 7F, 7F),
                PartPose.offsetAndRotation(1.6F, 4F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(69, 0).mirror().addBox(-1.8F, -1F, -1.8F, 3.6F, 9F, 3.6F),
                PartPose.offsetAndRotation(-6.8F, -8.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(35, 39).mirror(false).addBox(-0.7F, -0.7F, -0.7F, 1.4F, 1.4F, 1.4F),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(42, 17).mirror(false).addBox(-0.7F, -1F, -0.7F, 1.4F, 9F, 1.4F)
                        .texOffs(110, 17).mirror(false).addBox(-2F, 6.5F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0.5F, -0.5F, 1.4F, 0F, 0F));
        p_body.addOrReplaceChild("shell", CubeListBuilder.create()
                        .texOffs(86, 0).mirror(false).addBox(-5.5F, 0F, 0F, 11F, 9F, 2.4F)
                        .texOffs(0, 30).mirror(false).addBox(-4F, 1F, 2.4F, 8F, 6.5F, 1F),
                PartPose.offsetAndRotation(0F, -9.5F, 3F, 0.1F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(91, 17).mirror(false).addBox(-1.7F, -1.7F, 0F, 3.4F, 3.4F, 4.5F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.5F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(19, 30).mirror(false).addBox(-1.247F, -1.247F, 0F, 2.493F, 2.493F, 4.5F),
                PartPose.offsetAndRotation(0F, 0F, 4.2F, -0.12F, 0F, 0F));
        p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(55, 30).mirror(false).addBox(-0.793F, -0.793F, 0F, 1.587F, 1.587F, 4.5F),
                PartPose.offsetAndRotation(0F, 0F, 4.2F, -0.12F, 0F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 17).mirror(false).addBox(-2.2F, 0F, -2.2F, 4.4F, 7F, 4.4F)
                        .texOffs(70, 30).mirror(false).addBox(-2.4F, 7F, -3.2F, 4.8F, 1F, 5.6F),
                PartPose.offsetAndRotation(2.7F, 16F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(21, 17).mirror().addBox(-2.2F, 0F, -2.2F, 4.4F, 7F, 4.4F)
                        .texOffs(93, 30).mirror().addBox(-2.4F, 7F, -3.2F, 4.8F, 1F, 5.6F),
                PartPose.offsetAndRotation(-2.7F, 16F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "club_smash" -> Style.OVERHEAD;
            case "shell_rush" -> Style.CHARGE;
            default -> null;
        };
    }

    @Override
    protected float armSwing(ScalekinWarriorEntity e) {
        return e.isGuarding() ? 0F : 0.5F;
    }

    @Override
    protected void poseState(ScalekinWarriorEntity e, float age, float walk) {
        body.zRot += Mth.sin(age * 0.6662F * 0.5F) * 0.05F * walk;      // waddle
        if (weapon != null) weapon.xRot -= 0.5F;                            // club hangs toward the ground
        if (e.beastState() == ScalekinWarriorEntity.STATE_GUARD) {
            body.xRot += 0.4F; body.y += 1.6F;
            head.xRot += 0.35F; head.y += 1.0F;
            leftArm.xRot -= 1.35F; leftArm.yRot -= 0.55F;
            rightArm.xRot += 0.2F;
            leftLeg.xRot -= 0.45F; rightLeg.xRot += 0.35F;
            shell.xRot -= 0.1F;
        }
    }
}
