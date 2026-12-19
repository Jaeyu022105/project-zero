package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.LoomMatronEntity;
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
 * Loom Matron: built in {@code tools/mobs/beasts.py}. Slow, heavy spider gait with the abdomen swaying behind;
 * the web panel on her loom shivers at idle.
 * Attacks: {@code fang_strike} (head drops, palps spread, fangs stab down), {@code web_snare} (the loom tips
 * forward and the front legs pull the web taut, then fling), {@code loom_sweep} (she rears on her hind legs
 * with the front pairs raised, then slams them down and across).
 */
public class LoomMatronModel extends HierarchicalModel<LoomMatronEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("loom_matron"), "main");

    private final ModelPart root, body, head, abdomen, loom, web, leftFang, rightFang, leftPalp, rightPalp;
    private final ModelPart[] left = new ModelPart[4];
    private final ModelPart[] right = new ModelPart[4];
    private final ModelPart[] leftShin = new ModelPart[4];
    private final ModelPart[] rightShin = new ModelPart[4];

    public LoomMatronModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        abdomen = body.getChild("abdomen");
        loom = abdomen.getChild("loom");
        web = loom.getChild("web");
        leftFang = head.getChild("left_fang");
        rightFang = head.getChild("right_fang");
        leftPalp = head.getChild("left_palp");
        rightPalp = head.getChild("right_palp");
        for (int i = 0; i < 4; i++) {
            left[i] = body.getChild("left_leg" + i);
            right[i] = body.getChild("right_leg" + i);
            leftShin[i] = left[i].getChild("left_shin" + i);
            rightShin[i] = right[i].getChild("right_shin" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/beasts.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(57, 0).mirror(false).addBox(-5F, -3.5F, -5F, 10F, 7F, 9F)
                        .texOffs(0, 38).mirror(false).addBox(-4F, -4.2F, -4F, 8F, 1F, 7F),
                PartPose.offsetAndRotation(0F, 14F, -3F, 0.12F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(103, 26).mirror(false).addBox(-3F, -2.6F, -4.2F, 6F, 5F, 4.4F)
                        .texOffs(29, 62).mirror(false).addBox(-2.25F, -2.25F, -4.4F, 0.9F, 0.9F, 0.3F)
                        .texOffs(34, 62).mirror(false).addBox(-1.05F, -2.65F, -4.4F, 0.9F, 0.9F, 0.3F)
                        .texOffs(39, 62).mirror().addBox(0.15F, -2.65F, -4.4F, 0.9F, 0.9F, 0.3F)
                        .texOffs(44, 62).mirror().addBox(1.35F, -2.25F, -4.4F, 0.9F, 0.9F, 0.3F)
                        .texOffs(49, 62).mirror(false).addBox(-1.65F, -1.25F, -4.4F, 0.9F, 0.9F, 0.3F)
                        .texOffs(54, 62).mirror().addBox(0.75F, -1.25F, -4.4F, 0.9F, 0.9F, 0.3F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 0.2F, 0F, 0F));
        p_head.addOrReplaceChild("left_fang", CubeListBuilder.create()
                        .texOffs(31, 38).mirror(false).addBox(-0.6F, 0F, -0.6F, 1.2F, 3.4F, 1.2F),
                PartPose.offsetAndRotation(1.2F, 2.2F, -3.6F, 0.3F, 0F, 0.15F));
        p_head.addOrReplaceChild("left_palp", CubeListBuilder.create()
                        .texOffs(49, 38).mirror(false).addBox(-0.5F, -0.5F, -3F, 1F, 1F, 3.2F),
                PartPose.offsetAndRotation(2.4F, 1.4F, -3.8F, -0.4F, 0F, 0.2F));
        p_head.addOrReplaceChild("right_fang", CubeListBuilder.create()
                        .texOffs(40, 38).mirror().addBox(-0.6F, 0F, -0.6F, 1.2F, 3.4F, 1.2F),
                PartPose.offsetAndRotation(-1.2F, 2.2F, -3.6F, 0.3F, 0F, -0.15F));
        p_head.addOrReplaceChild("right_palp", CubeListBuilder.create()
                        .texOffs(60, 38).mirror().addBox(-0.5F, -0.5F, -3F, 1F, 1F, 3.2F),
                PartPose.offsetAndRotation(-2.4F, 1.4F, -3.8F, -0.4F, 0F, -0.2F));
        PartDefinition p_abdomen = p_body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-7F, -6F, 0F, 14F, 11F, 14F)
                        .texOffs(0, 26).mirror(false).addBox(-3F, -6.6F, 2F, 6F, 0.8F, 10F)
                        .texOffs(33, 26).mirror(false).addBox(-6F, 4.6F, 2F, 12F, 1F, 10F),
                PartPose.offsetAndRotation(0F, -1.5F, 4F, -0.45F, 0F, 0F));
        PartDefinition p_loom = p_abdomen.addOrReplaceChild("loom", CubeListBuilder.create()
                        .texOffs(96, 0).mirror(false).addBox(5.25F, -11F, -0.75F, 1.5F, 11F, 1.5F)
                        .texOffs(105, 0).mirror().addBox(-6.75F, -11F, -0.75F, 1.5F, 11F, 1.5F)
                        .texOffs(71, 38).mirror(false).addBox(-7F, -12F, -1F, 14F, 1.5F, 2F)
                        .texOffs(0, 62).mirror(false).addBox(-6F, -1.5F, -0.6F, 12F, 1F, 1.2F),
                PartPose.offsetAndRotation(0F, -6.4F, 6F, 0.35F, 0F, 0F));
        p_loom.addOrReplaceChild("web", CubeListBuilder.create()
                        .texOffs(78, 26).mirror(false).addBox(-5.2F, -5F, -0.1F, 10.4F, 9.5F, 0.2F),
                PartPose.offsetAndRotation(0F, -6F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_leg0 = p_body.addOrReplaceChild("left_leg0", CubeListBuilder.create()
                        .texOffs(104, 38).mirror(false).addBox(0F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(4.6F, 1F, -3.5F, 0F, 0.7F, -0.75F));
        p_left_leg0.addOrReplaceChild("left_shin0", CubeListBuilder.create()
                        .texOffs(0, 47).mirror(false).addBox(0F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(9F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_left_leg1 = p_body.addOrReplaceChild("left_leg1", CubeListBuilder.create()
                        .texOffs(27, 47).mirror(false).addBox(0F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(4.6F, 1F, -1.167F, 0F, 0.25F, -0.75F));
        p_left_leg1.addOrReplaceChild("left_shin1", CubeListBuilder.create()
                        .texOffs(50, 47).mirror(false).addBox(0F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(9F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_left_leg2 = p_body.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                        .texOffs(77, 47).mirror(false).addBox(0F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(4.6F, 1F, 1.167F, 0F, -0.2F, -0.75F));
        p_left_leg2.addOrReplaceChild("left_shin2", CubeListBuilder.create()
                        .texOffs(100, 47).mirror(false).addBox(0F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(9F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_left_leg3 = p_body.addOrReplaceChild("left_leg3", CubeListBuilder.create()
                        .texOffs(0, 52).mirror(false).addBox(0F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(4.6F, 1F, 3.5F, 0F, -0.65F, -0.75F));
        p_left_leg3.addOrReplaceChild("left_shin3", CubeListBuilder.create()
                        .texOffs(23, 52).mirror(false).addBox(0F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(9F, 0F, 0F, 0F, 0F, 1.55F));
        PartDefinition p_right_leg0 = p_body.addOrReplaceChild("right_leg0", CubeListBuilder.create()
                        .texOffs(50, 52).mirror().addBox(-9F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-4.6F, 1F, -3.5F, 0F, -0.7F, 0.75F));
        p_right_leg0.addOrReplaceChild("right_shin0", CubeListBuilder.create()
                        .texOffs(73, 52).mirror().addBox(-10.35F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(-9F, 0F, 0F, 0F, 0F, -1.55F));
        PartDefinition p_right_leg1 = p_body.addOrReplaceChild("right_leg1", CubeListBuilder.create()
                        .texOffs(100, 52).mirror().addBox(-9F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-4.6F, 1F, -1.167F, 0F, -0.25F, 0.75F));
        p_right_leg1.addOrReplaceChild("right_shin1", CubeListBuilder.create()
                        .texOffs(0, 57).mirror().addBox(-10.35F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(-9F, 0F, 0F, 0F, 0F, -1.55F));
        PartDefinition p_right_leg2 = p_body.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                        .texOffs(27, 57).mirror().addBox(-9F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-4.6F, 1F, 1.167F, 0F, 0.2F, 0.75F));
        p_right_leg2.addOrReplaceChild("right_shin2", CubeListBuilder.create()
                        .texOffs(50, 57).mirror().addBox(-10.35F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(-9F, 0F, 0F, 0F, 0F, -1.55F));
        PartDefinition p_right_leg3 = p_body.addOrReplaceChild("right_leg3", CubeListBuilder.create()
                        .texOffs(77, 57).mirror().addBox(-9F, -0.8F, -0.8F, 9F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-4.6F, 1F, 3.5F, 0F, 0.65F, 0.75F));
        p_right_leg3.addOrReplaceChild("right_shin3", CubeListBuilder.create()
                        .texOffs(100, 57).mirror().addBox(-10.35F, -0.64F, -0.64F, 10.35F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(-9F, 0F, 0F, 0F, 0F, -1.55F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LoomMatronEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1F, limbSwingAmount);
        float w = limbSwing * 1.1F;
        for (int i = 0; i < 4; i++) {
            float ph = (i % 2 == 0) ? 0F : Mth.PI;
            left[i].yRot += Mth.cos(w + ph) * 0.3F * amt;
            right[i].yRot -= Mth.cos(w + ph + Mth.PI) * 0.3F * amt;
            left[i].zRot += Math.max(0F, Mth.sin(w + ph)) * 0.25F * amt;
            right[i].zRot -= Math.max(0F, Mth.sin(w + ph + Mth.PI)) * 0.25F * amt;
        }
        body.y -= Math.abs(Mth.sin(w)) * 0.5F * amt;
        abdomen.yRot += Mth.sin(w * 0.5F) * 0.08F * amt;
        float breath = Mth.sin(age * 0.08F);
        abdomen.xRot += breath * 0.03F;
        web.zRot += Mth.sin(age * 0.6F) * 0.015F;
        loom.xRot += breath * 0.02F;
        leftPalp.xRot += Mth.sin(age * 0.2F) * 0.1F;
        rightPalp.xRot += Mth.sin(age * 0.2F + 1.5F) * 0.1F;
        head.yRot += yaw * Mth.DEG_TO_RAD * 0.4F;

        float t = BeastAnim.phaseT(e, age, 8F);
        String atk = e.syncedAttackId();
        boolean coil = BeastAnim.coiling(e), rel = BeastAnim.releasing(e);
        switch (atk) {
            case "fang_strike" -> {
                if (coil) {
                    body.xRot -= 0.2F * t; head.xRot -= 0.35F * t;
                    leftPalp.zRot += 0.5F * t; rightPalp.zRot -= 0.5F * t;
                    leftFang.xRot -= 0.6F * t; rightFang.xRot -= 0.6F * t;
                } else if (rel) {
                    body.xRot += 0.2F; head.xRot += 0.4F;
                    leftFang.xRot += 0.5F; rightFang.xRot += 0.5F;
                }
            }
            case "web_snare" -> {
                if (coil) {
                    loom.xRot -= 0.6F * t; abdomen.xRot += 0.2F * t;
                    left[0].zRot -= 0.8F * t; right[0].zRot += 0.8F * t;
                    left[0].yRot += 0.5F * t; right[0].yRot -= 0.5F * t;
                } else if (rel) {
                    loom.xRot += 0.4F; abdomen.xRot -= 0.15F;
                    left[0].yRot -= 0.6F; right[0].yRot += 0.6F;
                }
            }
            case "loom_sweep" -> {
                if (coil) {
                    body.xRot -= 0.55F * t; body.y -= 3F * t;
                    for (int i = 0; i < 2; i++) { left[i].zRot -= 1.1F * t; right[i].zRot += 1.1F * t; }
                } else if (rel) {
                    body.xRot += 0.15F;
                    for (int i = 0; i < 2; i++) {
                        left[i].zRot += 0.3F; right[i].zRot -= 0.3F;
                        left[i].yRot -= 0.7F * (1F - t); right[i].yRot += 0.7F * (1F - t);
                    }
                }
            }
            default -> { }
        }
        if (e.syncedAttackPhase() == EnemyAttackPhase.STAGGER) {
            body.zRot += 0.18F; head.xRot += 0.3F;
            for (int i = 0; i < 4; i++) { leftShin[i].zRot += 0.3F; rightShin[i].zRot -= 0.3F; }
        }

        float f = BeastAnim.flinch(e, age) * 0.5F;               // a mini-boss barely flinches
        body.xRot -= f * 0.2F;
        float d = BeastAnim.death(e, age);
        for (int i = 0; i < 4; i++) {
            left[i].zRot -= d * 0.9F; right[i].zRot += d * 0.9F;
            leftShin[i].zRot -= d * 0.6F; rightShin[i].zRot += d * 0.6F;
        }
        loom.xRot += d * 0.6F;
    }
}
