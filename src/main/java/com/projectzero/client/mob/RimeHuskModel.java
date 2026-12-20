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
import com.projectzero.mobs.undead.RimeHuskEntity;

/**
 * Rime Husk (built in {@code tools/mobs/round2.py}): a stiff, stooped shamble with the arms reaching ahead; thawed
 * ({@code STATE_THAWED}) the icicles have dropped off and it slumps. Attacks: {@code rime_claw} (a wide rake) and
 * {@code frost_breath} (head back, then the jaw drops open).
 */
public class RimeHuskModel extends Round2BipedModel<RimeHuskEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("rime_husk"), "main");

    private final ModelPart icicles, leftIce, rightIce;

    public RimeHuskModel(ModelPart root) {
        super(root);
        icicles = jaw.getChild("icicles");
        leftIce = leftArm.getChild("left_icicles");
        rightIce = rightArm.getChild("right_icicles");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-4F, -12F, -2.1F, 8F, 12F, 4.2F),
                PartPose.offsetAndRotation(0F, 12F, 0F, 0.22F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(87, 0).mirror(false).addBox(-3F, -6.5F, -3F, 6F, 6.5F, 6F)
                        .texOffs(33, 18).mirror(false).addBox(-3.4F, -7.2F, -3.4F, 6.8F, 3F, 6.8F)
                        .texOffs(90, 32).mirror(false).addBox(-2.2F, -4.6F, -3.1F, 1.2F, 0.8F, 0.2F)
                        .texOffs(97, 32).mirror().addBox(1F, -4.6F, -3.1F, 1.2F, 0.8F, 0.2F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0F, 0F, 0F));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(96, 18).mirror(false).addBox(-2.4F, 0F, -2F, 4.8F, 1.6F, 3.6F),
                PartPose.offsetAndRotation(0F, -1.6F, -1F, 0.2F, 0F, 0F));
        p_jaw.addOrReplaceChild("icicles", CubeListBuilder.create()
                        .texOffs(80, 32).mirror(false).addBox(-2F, 0F, -0.4F, 0.8F, 3F, 0.8F)
                        .texOffs(115, 18).mirror(false).addBox(-0.8F, 0F, -0.4F, 0.8F, 4.2F, 0.8F)
                        .texOffs(85, 32).mirror(false).addBox(0.4F, 0F, -0.4F, 0.8F, 2.6F, 0.8F)
                        .texOffs(38, 32).mirror(false).addBox(1.4F, 0F, -0.4F, 0.8F, 3.4F, 0.8F),
                PartPose.offsetAndRotation(0F, 1.6F, -1F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(27, 0).mirror(false).addBox(-1.3F, -1F, -1.3F, 2.6F, 12F, 2.6F),
                PartPose.offsetAndRotation(5.3F, -10.5F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("left_icicles", CubeListBuilder.create()
                        .texOffs(62, 18).mirror(false).addBox(-1.7F, -3F, -1.7F, 3.4F, 3.4F, 3.4F)
                        .texOffs(43, 32).mirror(false).addBox(-1.15F, 0.4F, -0.35F, 0.7F, 3.4F, 0.7F)
                        .texOffs(48, 32).mirror(false).addBox(0.45F, 0.4F, -0.35F, 0.7F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(0F, 9F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(40, 0).mirror().addBox(-1.3F, -1F, -1.3F, 2.6F, 12F, 2.6F),
                PartPose.offsetAndRotation(-5.3F, -10.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_icicles", CubeListBuilder.create()
                        .texOffs(79, 18).mirror().addBox(-1.7F, -3F, -1.7F, 3.4F, 3.4F, 3.4F)
                        .texOffs(53, 32).mirror().addBox(-1.15F, 0.4F, -0.35F, 0.7F, 3.4F, 0.7F)
                        .texOffs(58, 32).mirror().addBox(0.45F, 0.4F, -0.35F, 0.7F, 3.4F, 0.7F),
                PartPose.offsetAndRotation(0F, 9F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("rime", CubeListBuilder.create()
                        .texOffs(0, 18).mirror(false).addBox(-4.6F, 0.5F, -2.8F, 9.2F, 7F, 5.6F)
                        .texOffs(63, 32).mirror(false).addBox(-3F, 7.5F, 2F, 6F, 3F, 1.2F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-1.7F, 0F, -1.7F, 3.4F, 11F, 3.4F)
                        .texOffs(0, 32).mirror(false).addBox(-1.9F, 11F, -2.7F, 3.8F, 1F, 4.6F),
                PartPose.offsetAndRotation(2.2F, 12F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(70, 0).mirror().addBox(-1.7F, 0F, -1.7F, 3.4F, 11F, 3.4F)
                        .texOffs(19, 32).mirror().addBox(-1.9F, 11F, -2.7F, 3.8F, 1F, 4.6F),
                PartPose.offsetAndRotation(-2.2F, 12F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "rime_claw" -> Style.SWEEP;
            case "frost_breath" -> Style.BREATH;
            default -> null;
        };
    }

    @Override
    protected float armSwing(RimeHuskEntity e) {
        return 0.15F;
    }

    @Override
    protected void poseState(RimeHuskEntity e, float age, float walk) {
        leftArm.xRot -= 0.9F; rightArm.xRot -= 0.85F;                       // reaching ahead
        body.zRot += Mth.sin(age * 0.05F) * 0.03F;                          // creaking sway
        head.zRot += Mth.sin(age * 0.04F + 1F) * 0.06F;
        boolean thawed = e.beastState() == RimeHuskEntity.STATE_THAWED;
        icicles.visible = leftIce.visible = rightIce.visible = !thawed;
        if (thawed) {
            body.xRot += 0.2F; head.xRot += 0.25F;
            leftArm.xRot += 0.35F; rightArm.xRot += 0.35F;
        }
    }
}
