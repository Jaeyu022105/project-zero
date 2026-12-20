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
import com.projectzero.mobs.undead.SaltWalkerEntity;

/**
 * Salt-walker (built in {@code tools/mobs/round2.py}): crusted, it trudges heavily with its arms hanging forward;
 * the crust plates drop away one by one as the crust is broken or washed off, and bare ({@code STATE_BARE}) it
 * straightens and lopes. Attacks: {@code salt_swipe} (a crusted arm brought down) and {@code brine_grab}.
 */
public class SaltWalkerModel extends Round2BipedModel<SaltWalkerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("salt_walker"), "main");

    private final ModelPart[] crust;

    public SaltWalkerModel(ModelPart root) {
        super(root);
        crust = new ModelPart[]{
                head.getChild("crust_head"), body.getChild("crust_back"), body.getChild("crust_chest"),
                leftArm.getChild("crust_left_arm"), rightArm.getChild("crust_right_arm"),
                leftLeg.getChild("crust_left_leg"), rightLeg.getChild("crust_right_leg"),
                leftArm.getChild("crust_left_fist"), rightArm.getChild("crust_right_fist")};
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-4F, -12F, -2.2F, 8F, 12F, 4.4F),
                PartPose.offsetAndRotation(0F, 12F, 0F, 0.15F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(87, 0).mirror(false).addBox(-3F, -6.8F, -3F, 6F, 6.8F, 6F)
                        .texOffs(52, 42).mirror(false).addBox(-2.2F, -4.5F, -3.1F, 1F, 0.8F, 0.2F)
                        .texOffs(57, 42).mirror().addBox(1.2F, -4.5F, -3.1F, 1F, 0.8F, 0.2F),
                PartPose.offsetAndRotation(0F, -12F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(76, 32).mirror(false).addBox(-2.4F, 0F, -2F, 4.8F, 1.4F, 3.6F),
                PartPose.offsetAndRotation(0F, -1.4F, -1F, 0.15F, 0F, 0F));
        p_head.addOrReplaceChild("crust_head", CubeListBuilder.create()
                        .texOffs(56, 18).mirror(false).addBox(-3.6F, -1.6F, -3.4F, 7.2F, 2.6F, 7F)
                        .texOffs(19, 42).mirror(false).addBox(0.8F, -3.2F, -1F, 2F, 1.8F, 2F),
                PartPose.offsetAndRotation(0F, -6.8F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(27, 0).mirror(false).addBox(-1.5F, -1F, -1.5F, 3F, 12F, 3F),
                PartPose.offsetAndRotation(5.5F, -10.5F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("crust_left_arm", CubeListBuilder.create()
                        .texOffs(0, 32).mirror(false).addBox(-2F, -2.6F, -2F, 4F, 5F, 4F),
                PartPose.offsetAndRotation(0F, 2F, 0F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("crust_left_fist", CubeListBuilder.create()
                        .texOffs(17, 32).mirror(false).addBox(-2.1F, -1F, -2.1F, 4.2F, 3.6F, 4.2F),
                PartPose.offsetAndRotation(0F, 9.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(40, 0).mirror().addBox(-1.5F, -1F, -1.5F, 3F, 12F, 3F),
                PartPose.offsetAndRotation(-5.5F, -10.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 10.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("crust_right_arm", CubeListBuilder.create()
                        .texOffs(38, 32).mirror().addBox(-2F, -2.6F, -2F, 4F, 5F, 4F),
                PartPose.offsetAndRotation(0F, 2F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("crust_right_fist", CubeListBuilder.create()
                        .texOffs(55, 32).mirror().addBox(-2.1F, -1F, -2.1F, 4.2F, 3.6F, 4.2F),
                PartPose.offsetAndRotation(0F, 9.5F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("crust_chest", CubeListBuilder.create()
                        .texOffs(0, 18).mirror(false).addBox(-4.8F, 0F, -3F, 9.6F, 6.5F, 6F)
                        .texOffs(28, 42).mirror(false).addBox(-2.5F, 6.5F, -2.9F, 5F, 3F, 1F),
                PartPose.offsetAndRotation(0F, -11.5F, 0F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("crust_back", CubeListBuilder.create()
                        .texOffs(33, 18).mirror(false).addBox(-4.4F, -1F, 0F, 8.8F, 9F, 2F)
                        .texOffs(41, 42).mirror(false).addBox(-1.5F, -2.6F, 0.5F, 3F, 2F, 1.4F),
                PartPose.offsetAndRotation(0F, -12F, 2.2F, 0F, 0F, 0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(53, 0).mirror(false).addBox(-1.7F, 0F, -1.7F, 3.4F, 11F, 3.4F)
                        .texOffs(95, 32).mirror(false).addBox(-1.9F, 11F, -2.7F, 3.8F, 1F, 4.6F),
                PartPose.offsetAndRotation(2.2F, 12F, 0F, 0F, 0F, 0F));
        p_left_leg.addOrReplaceChild("crust_left_leg", CubeListBuilder.create()
                        .texOffs(87, 18).mirror(false).addBox(-2.3F, -1F, -2.3F, 4.6F, 5F, 4.6F),
                PartPose.offsetAndRotation(0F, 3F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(70, 0).mirror().addBox(-1.7F, 0F, -1.7F, 3.4F, 11F, 3.4F)
                        .texOffs(0, 42).mirror().addBox(-1.9F, 11F, -2.7F, 3.8F, 1F, 4.6F),
                PartPose.offsetAndRotation(-2.2F, 12F, 0F, 0F, 0F, 0F));
        p_right_leg.addOrReplaceChild("crust_right_leg", CubeListBuilder.create()
                        .texOffs(108, 18).mirror().addBox(-2.3F, -1F, -2.3F, 4.6F, 5F, 4.6F),
                PartPose.offsetAndRotation(0F, 3F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "salt_swipe" -> Style.OVERHEAD;
            case "brine_grab" -> Style.GRAB;
            default -> null;
        };
    }

    @Override
    protected boolean running(SaltWalkerEntity e) {
        return false;
    }

    @Override
    protected void poseState(SaltWalkerEntity e, float age, float walk) {
        float left = e.crustFraction();
        // plates drop in list order: the first goes once a tenth of the crust is gone, the last only when it is bare
        for (int i = 0; i < crust.length; i++) crust[i].visible = left > (i + 1F) / (crust.length + 1F);
        boolean bare = e.beastState() == SaltWalkerEntity.STATE_BARE;
        if (bare) {
            leftArm.xRot -= 0.3F; rightArm.xRot -= 0.3F;
            body.xRot -= 0.1F;
            head.yRot += Mth.sin(age * 0.3F) * 0.1F;                         // twitchy, quick
        } else {
            leftArm.xRot -= 0.55F; rightArm.xRot -= 0.5F;                   // heavy arms hang ahead
            body.y += 0.6F;
            body.zRot += Mth.sin(age * 0.6662F * 0.5F) * 0.06F * walk;       // trudging roll
        }
    }
}
