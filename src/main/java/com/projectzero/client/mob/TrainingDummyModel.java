package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.training.TrainingDummyEntity;
import com.projectzero.training.TrainingRules;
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
 * The training yard's straw dummy and sparring post (built in {@code tools/mobs/training_dummy.py}).
 * Both sway a little in the wind. A hit rocks the whole post away from the blow on a damped spring, the
 * stuffed sleeves flop and the sack head nods after it. The sparring post draws its arm back (wind-up),
 * sweeps the padded club through the front (strike) and lets it drift home (recover), leaning into it.
 * A dummy that is removed with /kill tips over backwards instead of the red death flip.
 */
public class TrainingDummyModel extends HierarchicalModel<TrainingDummyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("training_dummy"), "main");

    private final ModelPart root, post, torso, head, arms, lArm, rArm, collar, swing, club;

    public TrainingDummyModel(ModelPart root) {
        this.root = root;
        post = root.getChild("post");
        torso = post.getChild("torso");
        head = torso.getChild("head");
        arms = torso.getChild("arms");
        lArm = arms.getChild("left_arm");
        rArm = arms.getChild("right_arm");
        collar = post.getChild("collar");
        swing = collar.getChild("swing");
        club = swing.getChild("club");
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/training_dummy.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("stand", CubeListBuilder.create()
                        .texOffs(0, 58).mirror(false).addBox(-8F, -2F, -1.5F, 16F, 2F, 3F)
                        .texOffs(13, 0).mirror(false).addBox(-1.5F, -2F, -8F, 3F, 2F, 16F)
                        .texOffs(53, 41).mirror(false).addBox(-2.5F, -3.5F, -2.5F, 5F, 1.5F, 5F),
                PartPose.offsetAndRotation(0F, 24F, 0F, 0F, 0F, 0F));
        PartDefinition p_post = root.addOrReplaceChild("post", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-1.5F, -22F, -1.5F, 3F, 22F, 3F),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 0F, 0F));
        PartDefinition p_torso = p_post.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(75, 0).mirror(false).addBox(-4.5F, -11F, -2.5F, 9F, 12F, 5F)
                        .texOffs(74, 41).mirror(false).addBox(-4.8F, -8.5F, -2.8F, 9.6F, 1F, 5.6F)
                        .texOffs(0, 50).mirror(false).addBox(-4.8F, -2.5F, -2.8F, 9.6F, 1F, 5.6F)
                        .texOffs(56, 58).mirror(false).addBox(-4F, -7.5F, -2.7F, 2.5F, 3F, 0.3F)
                        .texOffs(39, 58).mirror(false).addBox(-2.5F, -12F, -1.5F, 5F, 1.2F, 3F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        p_torso.addOrReplaceChild("skirt", CubeListBuilder.create()
                        .texOffs(65, 26).mirror(false).addBox(-4.2F, 0F, -2.3F, 8.4F, 3.2F, 4.6F),
                PartPose.offsetAndRotation(0F, 1F, 0F, 0F, 0F, 0F));
        p_torso.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 26).mirror(false).addBox(-3.5F, -7F, -3.5F, 7F, 7F, 7F)
                        .texOffs(33, 50).mirror(false).addBox(-2.3F, -0.9F, -2.3F, 4.6F, 1F, 4.6F)
                        .texOffs(54, 50).mirror(false).addBox(-2F, -8F, -2F, 4F, 1.2F, 4F),
                PartPose.offsetAndRotation(0F, -11F, 0F, 0F, 0F, 0F));
        PartDefinition p_arms = p_torso.addOrReplaceChild("arms", CubeListBuilder.create()
                        .texOffs(65, 58).mirror(false).addBox(-10F, -0.75F, -0.75F, 20F, 1.5F, 1.5F),
                PartPose.offsetAndRotation(0F, -9F, 0F, 0F, 0F, 0F));
        p_arms.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(94, 26).mirror(false).addBox(0F, -1.8F, -1.8F, 5.5F, 3.6F, 3.6F)
                        .texOffs(115, 26).mirror(false).addBox(4.2F, -2F, -2F, 1F, 4F, 4F)
                        .texOffs(71, 50).mirror(false).addBox(5.5F, -1.3F, -1.3F, 1.5F, 2.6F, 2.6F),
                PartPose.offsetAndRotation(4.5F, 0F, 0F, 0F, 0F, 0F));
        p_arms.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 41).mirror().addBox(-5.5F, -1.8F, -1.8F, 5.5F, 3.6F, 3.6F)
                        .texOffs(21, 41).mirror().addBox(-5.2F, -2F, -2F, 1F, 4F, 4F)
                        .texOffs(82, 50).mirror().addBox(-7F, -1.3F, -1.3F, 1.5F, 2.6F, 2.6F),
                PartPose.offsetAndRotation(-4.5F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_collar = p_post.addOrReplaceChild("collar", CubeListBuilder.create()
                        .texOffs(32, 41).mirror(false).addBox(-2.5F, -1.5F, -2.5F, 5F, 3F, 5F),
                PartPose.offsetAndRotation(0F, -20F, 0F, 0F, 0F, 0F));
        PartDefinition p_swing = p_collar.addOrReplaceChild("swing", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-15F, -1F, -1F, 13F, 2F, 2F)
                        .texOffs(93, 50).mirror(false).addBox(-9F, -1.3F, -1.3F, 1F, 2.6F, 2.6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_swing.addOrReplaceChild("club", CubeListBuilder.create()
                        .texOffs(44, 26).mirror(false).addBox(-5F, -2.5F, -2.5F, 5F, 5F, 5F)
                        .texOffs(29, 26).mirror(false).addBox(-2.8F, -2.8F, -2.8F, 1F, 5.6F, 5.6F),
                PartPose.offsetAndRotation(-15F, 0F, 0F, 0F, 0F, 0F));
        p_swing.addOrReplaceChild("board", CubeListBuilder.create()
                        .texOffs(31, 64).mirror(false).addBox(0F, -1F, -1F, 4F, 2F, 2F)
                        .texOffs(52, 0).mirror(false).addBox(4F, -4.5F, -4.5F, 1.5F, 9F, 9F)
                        .texOffs(102, 50).mirror(false).addBox(3.6F, -1.5F, -1.5F, 0.5F, 3F, 3F),
                PartPose.offsetAndRotation(2.5F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(TrainingDummyEntity e, float limbSwing, float limbAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        boolean sparring = e.isSparring();
        arms.visible = !sparring;
        collar.visible = sparring;

        float partial = Mth.clamp(ageInTicks - e.tickCount, 0F, 1F);
        float seed = (e.getId() % 17) * 0.7F;

        // wind
        float px = 0.014F * Mth.sin(ageInTicks * 0.05F + seed);
        float pz = 0.02F * Mth.sin(ageInTicks * 0.037F + seed * 1.3F);
        float sleeve = 0.06F * Mth.sin(ageInTicks * 0.08F + seed);

        // hit wobble: a damped spring, tipping the post away from the blow
        float hitAge = e.tickCount + partial - e.hitTick();
        if (e.hitTick() > 0 && hitAge >= 0 && hitAge < 60) {
            float amp = e.hitPower() * (float) Math.exp(-hitAge / 9.0) * Mth.cos(hitAge * 0.75F);
            float lag = e.hitPower() * (float) Math.exp(-hitAge / 11.0) * Mth.sin(hitAge * 0.75F);
            double a = Math.toRadians(e.hitAngle());
            double yaw = Math.toRadians(e.yBodyRot);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);         // entity forward
            double lx = Math.cos(yaw), lz = Math.sin(yaw);          // entity left (model +x)
            double wx = Math.cos(a), wz = Math.sin(a);              // world push direction
            float dx = (float) (wx * lx + wz * lz);
            float dz = (float) -(wx * fx + wz * fz);
            pz += -amp * dz;
            px += amp * dx;
            head.xRot += lag * dz * 0.9F;
            head.zRot += -lag * dx * 0.9F;
            sleeve += lag * 1.6F;
        }
        post.xRot += pz;
        post.zRot += px;
        lArm.zRot = 0.18F + sleeve;
        rArm.zRot = -0.18F - sleeve;
        lArm.xRot = 0.05F * Mth.sin(ageInTicks * 0.06F + seed);
        rArm.xRot = -0.05F * Mth.sin(ageInTicks * 0.06F + seed);

        if (sparring) {
            animateSwing(e, partial);
        }

        if (e.deathTime > 0) {
            float k = Math.min(1F, (e.deathTime + partial) / 14F);
            post.xRot = -k * k * 1.45F;
            head.xRot = k * 0.4F;
        }
    }

    private void animateSwing(TrainingDummyEntity e, float partial) {
        int phase = e.swingPhase();
        float t = e.tickCount + partial - e.swingStart();
        float rot = 0F, lean = 0F, twist = 0F, clubTilt = 0F;
        switch (phase) {
            case TrainingDummyEntity.SWING_WINDUP -> {
                float k = Mth.clamp(t / TrainingRules.SWING_WINDUP_TICKS, 0F, 1F);
                float ease = 1F - (1F - k) * (1F - k);
                rot = 1.15F * ease;                             // club draws back behind the dummy
                twist = 0.18F * ease;
                lean = 0.06F * ease;                            // leans back, a readable tell
                clubTilt = 0.25F * ease;
                rot += 0.03F * Mth.sin(t * 2.2F) * k;           // creaking shiver at full draw
            }
            case TrainingDummyEntity.SWING_STRIKE -> {
                float k = Mth.clamp(t / TrainingRules.SWING_STRIKE_TICKS, 0F, 1F);
                rot = Mth.lerp(k * k * (3 - 2 * k), 1.15F, -2.5F);   // sweeps through the front
                twist = Mth.lerp(k, 0.18F, -0.22F);
                lean = Mth.lerp(k, 0.06F, -0.1F);
                clubTilt = Mth.lerp(k, 0.25F, -0.15F);
            }
            case TrainingDummyEntity.SWING_RECOVER -> {
                float k = Mth.clamp(t / TrainingRules.SWING_RECOVER_TICKS, 0F, 1F);
                float ease = k * k * (3 - 2 * k);
                rot = Mth.lerp(ease, -2.5F, 0F) + 0.12F * Mth.sin(k * Mth.PI);   // drifts home past rest
                twist = Mth.lerp(ease, -0.22F, 0F);
                lean = Mth.lerp(ease, -0.1F, 0F);
                clubTilt = Mth.lerp(ease, -0.15F, 0F);
            }
            default -> rot = 0.05F * Mth.sin((e.tickCount + partial) * 0.04F);
        }
        swing.yRot = rot;
        club.zRot = clubTilt;
        post.yRot += twist;
        post.xRot += lean;
    }
}
