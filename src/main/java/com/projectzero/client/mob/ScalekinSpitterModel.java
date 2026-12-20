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
import com.projectzero.mobs.scalekin.ScalekinSpitterEntity;

/**
 * Scalekin Spitter (built in {@code tools/mobs/round2.py}): a lean stalk with the long neck bobbing and the brine sac
 * pulsing at the throat. Attacks: {@code brine_spit} (neck rears, sac swells, then the head snaps forward) and
 * {@code tail_lash} (a full turn with the whip tail).
 */
public class ScalekinSpitterModel extends Round2BipedModel<ScalekinSpitterEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("scalekin_spitter"), "main");

    private final ModelPart sac;

    public ScalekinSpitterModel(ModelPart root) {
        super(root);
        sac = head.getChild("sac");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/round2.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.5F, -9F, -2.3F, 7F, 9F, 4.6F)
                        .texOffs(77, 0).mirror(false).addBox(-2.5F, -8.5F, -2.5F, 5F, 7.5F, 0.4F),
                PartPose.offsetAndRotation(0F, 15F, 0F, 0.25F, 0F, 0F));
        p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(25, 0).mirror(false).addBox(-1.3F, -1F, -1.3F, 2.6F, 8.5F, 2.6F),
                PartPose.offsetAndRotation(4.8F, -7.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(38, 0).mirror().addBox(-1.3F, -1F, -1.3F, 2.6F, 8.5F, 2.6F),
                PartPose.offsetAndRotation(-4.8F, -7.5F, 0F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(49, 24).mirror(false).addBox(-1F, 0F, -1.2F, 2F, 1.4F, 1.4F),
                PartPose.offsetAndRotation(0F, 7F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck = p_body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(90, 0).mirror(false).addBox(-1.6F, -4.5F, -1.6F, 3.2F, 5F, 3.2F),
                PartPose.offsetAndRotation(0F, -9F, -0.5F, -0.5F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(107, 0).mirror(false).addBox(-2.5F, -4F, -3F, 5F, 4F, 5F)
                        .texOffs(19, 15).mirror(false).addBox(-1.7F, -3F, -7F, 3.4F, 2.2F, 4F)
                        .texOffs(79, 24).mirror(false).addBox(-2.55F, -3.2F, -2.2F, 0.2F, 1F, 1.2F)
                        .texOffs(86, 24).mirror().addBox(2.35F, -3.2F, -2.2F, 0.2F, 1F, 1.2F),
                PartPose.offsetAndRotation(0F, -4.5F, 0F, 0.5F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 15).mirror(false).addBox(-1.5F, 0F, -5F, 3F, 1.2F, 5.8F),
                PartPose.offsetAndRotation(0F, -0.8F, -2F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_frill", CubeListBuilder.create()
                        .texOffs(83, 15).mirror(false).addBox(-0.2F, -2.2F, -0.5F, 0.8F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(2.5F, -3F, 0.5F, 0F, 0F, 0.5F));
        p_head.addOrReplaceChild("right_frill", CubeListBuilder.create()
                        .texOffs(92, 15).mirror().addBox(-0.6F, -2.2F, -0.5F, 0.8F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(-2.5F, -3F, 0.5F, 0F, 0F, -0.5F));
        p_head.addOrReplaceChild("sac", CubeListBuilder.create()
                        .texOffs(36, 15).mirror(false).addBox(-1.8F, 0F, -1.8F, 3.6F, 2.8F, 3.4F),
                PartPose.offsetAndRotation(0F, 0.4F, -1.5F, 0F, 0F, 0F));
        p_body.addOrReplaceChild("spine0", CubeListBuilder.create()
                        .texOffs(58, 24).mirror(false).addBox(-0.4F, -1.8F, 0F, 0.8F, 1.8F, 1.4F),
                PartPose.offsetAndRotation(0F, -8F, 2.3F, -0.4F, 0F, 0F));
        p_body.addOrReplaceChild("spine1", CubeListBuilder.create()
                        .texOffs(65, 24).mirror(false).addBox(-0.4F, -1.8F, 0F, 0.8F, 1.8F, 1.4F),
                PartPose.offsetAndRotation(0F, -5.4F, 2.3F, -0.4F, 0F, 0F));
        p_body.addOrReplaceChild("spine2", CubeListBuilder.create()
                        .texOffs(72, 24).mirror(false).addBox(-0.4F, -1.8F, 0F, 0.8F, 1.8F, 1.4F),
                PartPose.offsetAndRotation(0F, -2.8F, 2.3F, -0.4F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(53, 15).mirror(false).addBox(-1.3F, -1.3F, 0F, 2.6F, 2.6F, 3.8F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.5F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(68, 15).mirror(false).addBox(-1.092F, -1.092F, 0F, 2.184F, 2.184F, 3.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(101, 15).mirror(false).addBox(-0.884F, -0.884F, 0F, 1.768F, 1.768F, 3.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(114, 15).mirror(false).addBox(-0.676F, -0.676F, 0F, 1.352F, 1.352F, 3.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        p_tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(38, 24).mirror(false).addBox(-0.468F, -0.468F, 0F, 0.936F, 0.936F, 3.8F),
                PartPose.offsetAndRotation(0F, 0F, 3.5F, -0.12F, 0F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(51, 0).mirror(false).addBox(-1.45F, 0F, -1.45F, 2.9F, 8F, 2.9F)
                        .texOffs(0, 24).mirror(false).addBox(-1.65F, 8F, -2.45F, 3.3F, 1F, 4.1F),
                PartPose.offsetAndRotation(1.95F, 15F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(64, 0).mirror().addBox(-1.45F, 0F, -1.45F, 2.9F, 8F, 2.9F)
                        .texOffs(19, 24).mirror().addBox(-1.65F, 8F, -2.45F, 3.3F, 1F, 4.1F),
                PartPose.offsetAndRotation(-1.95F, 15F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    protected @Nullable Style styleFor(String id) {
        return switch (id) {
            case "brine_spit" -> Style.BREATH;
            case "tail_lash" -> Style.TAIL;
            default -> null;
        };
    }

    @Override
    protected void poseState(ScalekinSpitterEntity e, float age, float walk) {
        if (neck != null) neck.xRot += Mth.sin(age * 0.6662F * 0.5F) * 0.08F * walk + Mth.sin(age * 0.07F) * 0.05F;
        float swell = 1F + Math.max(0F, Mth.sin(age * 0.11F)) * 0.08F;
        if ("brine_spit".equals(e.syncedAttackId()) && BeastAnim.coiling(e)) swell = 1F + 0.45F * BeastAnim.phaseT(e, age, 10F);
        sac.xScale = sac.yScale = sac.zScale = swell;
        leftArm.xRot -= 0.35F; rightArm.xRot -= 0.35F;                    // claws held up in front
    }
}
