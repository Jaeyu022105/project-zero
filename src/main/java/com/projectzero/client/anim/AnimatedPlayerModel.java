package com.projectzero.client.anim;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The player model with our animations layered on top of vanilla: skill poses ({@link PlayerAnim})
 * and a diagonal slice for sword and axe swings. Installed into the player renderers by
 * {@link PlayerAnimEvents#install}. Blocky part rotations only, so it still reads as Minecraft.
 */
public class AnimatedPlayerModel extends PlayerModel<AbstractClientPlayer> {
    private static final float POSE_EXAGGERATION = 1.12F;
    private Joints.Angles joints = Joints.Angles.ZERO;

    public AnimatedPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // The first-person arm calls this with all zeros: keep it plain and straight, or it flies off.
        if (ageInTicks == 0F && limbSwing == 0F && limbSwingAmount == 0F) {
            joints = Joints.Angles.ZERO;
            applyJoints();
            return;
        }
        float partial = Mth.clamp(ageInTicks - player.tickCount, 0F, 1F);
        // Push vanilla's basic stride farther into the pose before layering our movement accents.
        rightLeg.xRot *= 1.16F;
        leftLeg.xRot *= 1.16F;
        rightArm.xRot *= 1.10F;
        leftArm.xRot *= 1.10F;
        float[] loco = {0F, 0F, 0F, 0F};    // right elbow, left elbow, right knee, left knee
        if (!player.isSwimming() && !player.isFallFlying() && !player.isSleeping()) {
            loco = locomotion(player, limbSwing, limbSwingAmount, ageInTicks, partial);
        }
        joints = new Joints.Angles(loco[0], loco[1], loco[2], loco[3]);
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        MoveState st = MoveState.of(player);
        // Bare hands: a loose boxing guard while you've been punching, under any punch.
        float guard = st.boxing(partial);
        if (guard > 0.01F) applyPose(PlayerPoses.BOX_GUARD, 0.5F, guard, left);
        PlayerPoses.Key[] keys = null;
        float t = 0F;
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM);
        if (v != null) {
            keys = PlayerPoses.keys(PlayerAnim.byId(v.rgb));
            t = v.progress(partial);
        } else if (attackTime > 0F && !player.isUsingItem()) {
            // Every item family has its own swing (fists box, swords combo, picks peck, shovels scoop...).
            boolean logChop = false;
            Minecraft mc = Minecraft.getInstance();
            if (player == mc.player && mc.gameMode != null && mc.gameMode.isDestroying()
                    && mc.hitResult instanceof BlockHitResult hit && mc.level != null) {
                logChop = mc.level.getBlockState(hit.getBlockPos()).is(BlockTags.LOGS);
            }
            keys = PlayerPoses.forHeld(player.getMainHandItem(), st.combo, logChop, player.isSprinting());
            t = attackTime;
        }
        if (keys != null) applyPose(keys, t, PlayerPoses.weight(t, keys), left);
        copySkins();
        applyJoints();
        if (isBlade(player.getMainHandItem())) BladeTrail.recordWorld(this, player, partial);
    }

    /** Blends a keyed pose (arms, torso twist, elbows, knees) over the current one with weight w. */
    private void applyPose(PlayerPoses.Key[] keys, float t, float w, boolean left) {
        if (w <= 0F) return;
        PlayerPoses.Key p = PlayerPoses.sample(keys, t);
        // Mirror for left-handed players so the main hand leads.
        float m = left ? -1F : 1F;
        ModelPart main = left ? leftArm : rightArm, off = left ? rightArm : leftArm;
        // Undo the torso-follow from earlier passes before blending, then redo it.
        rightArm.yRot -= body.yRot;
        leftArm.yRot -= body.yRot;
        main.xRot = Mth.lerp(w, main.xRot, p.rx() * POSE_EXAGGERATION);
        main.yRot = Mth.lerp(w, main.yRot, p.ry() * m * POSE_EXAGGERATION);
        main.zRot = Mth.lerp(w, main.zRot, p.rz() * m * POSE_EXAGGERATION);
        off.xRot = Mth.lerp(w, off.xRot, p.lx() * POSE_EXAGGERATION);
        off.yRot = Mth.lerp(w, off.yRot, p.ly() * m * POSE_EXAGGERATION);
        off.zRot = Mth.lerp(w, off.zRot, p.lz() * m * POSE_EXAGGERATION);
        body.yRot = Mth.lerp(w, body.yRot, p.body() * m * POSE_EXAGGERATION);
        body.xRot = Mth.lerp(w, body.xRot, p.torsoPitch() * POSE_EXAGGERATION);
        rightLeg.xRot = Mth.lerp(w, rightLeg.xRot, p.rightLeg() * m * POSE_EXAGGERATION);
        leftLeg.xRot = Mth.lerp(w, leftLeg.xRot, p.leftLeg() * m * POSE_EXAGGERATION);
        // Arms follow the twisting torso, like vanilla's attack swing.
        float by = body.yRot;
        rightArm.z = Mth.sin(by) * 5F;
        rightArm.x = -Mth.cos(by) * 5F;
        leftArm.z = -Mth.sin(by) * 5F;
        leftArm.x = Mth.cos(by) * 5F;
        rightArm.yRot += by;
        leftArm.yRot += by;
        float[] j = PlayerPoses.sampleJoints(keys, t);
        float mainElbow = left ? joints.leftElbow() : joints.rightElbow(), offElbow = left ? joints.rightElbow() : joints.leftElbow();
        mainElbow = Mth.lerp(w, mainElbow, j[0] * 1.08F);
        offElbow = Mth.lerp(w, offElbow, j[1] * 1.08F);
        float rk = Mth.lerp(w, joints.rightKnee(), Math.max(joints.rightKnee(), j[2] * 1.08F));
        float lk = Mth.lerp(w, joints.leftKnee(), Math.max(joints.leftKnee(), j[2] * 1.08F));
        joints = left ? new Joints.Angles(offElbow, mainElbow, rk, lk) : new Joints.Angles(mainElbow, offElbow, rk, lk);
    }

    private void applyJoints() {
        Joints.apply(this, joints);
        Joints.lower(rightSleeve).xRot = Joints.lower(rightArm).xRot;
        Joints.lower(leftSleeve).xRot = Joints.lower(leftArm).xRot;
        Joints.lower(rightPants).xRot = Joints.lower(rightLeg).xRot;
        Joints.lower(leftPants).xRot = Joints.lower(leftLeg).xRot;
    }

    /** Armor uses the same whole-body pose and elbow/knee angles as the player skin. */
    @Override
    public void copyPropertiesTo(net.minecraft.client.model.HumanoidModel<AbstractClientPlayer> other) {
        super.copyPropertiesTo(other);
        if (other instanceof JointedArmorModel) Joints.apply(other, joints);
    }

    /** Held items ride the forearm: rotate about the elbow after the shoulder. */
    @Override
    public void translateToHand(HumanoidArm side, com.mojang.blaze3d.vertex.PoseStack pose) {
        super.translateToHand(side, pose);
        Joints.rotateLower(side == HumanoidArm.LEFT ? leftArm : rightArm, pose);
    }

    /**
     * Movement on top of vanilla's walk: a stride with body bob and torso counter-twist, a stronger
     * arm pump and forward arms when sprinting, idle breathing, jump/fall poses and a landing crouch.
     * Pixel offsets only (y + = down), so the blocky look stays.
     */
    private float[] locomotion(AbstractClientPlayer player, float limbSwing, float amount, float age, float pt) {
        MoveState st = MoveState.of(player);
        float sprint = st.sprint(pt), air = st.air(pt), land = st.land(pt) * st.landPower, crouch = st.crouch(pt);
        float phase = limbSwing * 0.6662F;
        float fly = st.fly(pt), flySpeed = st.flySpeed(pt);
        // Flying is not running: fade the walk cycle out and float instead.
        float walkKeep = 1F - fly;
        rightLeg.xRot *= walkKeep; leftLeg.xRot *= walkKeep;
        rightArm.xRot *= walkKeep; leftArm.xRot *= walkKeep;
        float move = Mth.clamp(amount, 0F, 1F) * (1F - air) * walkKeep;
        float ground = 1F - air;

        // Stride: the body dips twice per cycle (each footfall) and twists against the legs.
        float bob = Math.abs(Mth.cos(phase)) * move * (0.72F + sprint * 1.05F);
        float twist = Mth.sin(phase) * move * (0.11F + sprint * 0.16F);
        // Sprint: arms pump harder and bend forward; the head counters the twist so the view stays level.
        rightArm.xRot += Mth.cos(phase + Mth.PI) * move * sprint * 0.72F - sprint * move * 0.32F;
        leftArm.xRot += Mth.cos(phase) * move * sprint * 0.72F - sprint * move * 0.32F;
        rightArm.zRot += sprint * move * 0.18F;
        leftArm.zRot -= sprint * move * 0.18F;
        // Idle breathing: a slow chest rise and arm drift, fading out as you move.
        float idle = (1F - Math.min(1F, amount * 3F)) * ground;
        float breathe = Mth.sin(age * 0.075F) * 0.42F * idle;
        // Airborne: arms lift out for balance; tuck one leg rising, reach both down when falling.
        float rise = Math.max(0F, st.rise), fall = Math.max(0F, -st.rise);
        rightArm.zRot += air * 0.44F;
        leftArm.zRot -= air * 0.44F;
        rightArm.xRot += air * (-0.34F * rise + 0.12F);
        leftArm.xRot += air * (-0.34F * rise + 0.12F);
        rightLeg.xRot = Mth.lerp(air, rightLeg.xRot, -0.72F * rise - 0.2F * fall);
        leftLeg.xRot = Mth.lerp(air, leftLeg.xRot, 0.34F * rise - 0.2F * fall);
        // Landing: knees give and arms drop, scaled by how hard you landed.
        float dip = land * 2.7F;
        rightArm.zRot += land * 0.32F;
        leftArm.zRot -= land * 0.32F;
        rightLeg.xRot -= land * 0.44F * (1F - crouch);
        leftLeg.xRot -= land * 0.44F * (1F - crouch);

        // Crouching has a clear low, forward-ready silhouette even when standing still.
        body.y += crouch * 1.1F;
        head.y += crouch * 0.9F;
        rightArm.y += crouch * 0.6F;
        leftArm.y += crouch * 0.6F;
        body.xRot += crouch * 0.12F;
        rightArm.xRot += crouch * 0.14F;
        leftArm.xRot += crouch * 0.14F;

        // Flight: legs trail together and drift, arms hang back with speed, a slow float bob.
        if (fly > 0.01F) {
            float drift = Mth.sin(age * 0.09F);
            float up = Math.max(0F, st.rise), down = Math.max(0F, -st.rise);
            rightLeg.xRot += fly * (0.20F + flySpeed * 0.35F + drift * 0.06F + down * 0.2F);
            leftLeg.xRot += fly * (0.32F + flySpeed * 0.35F - drift * 0.06F + down * 0.3F);
            rightLeg.zRot += fly * 0.04F;
            leftLeg.zRot -= fly * 0.04F;
            rightArm.xRot += fly * (flySpeed * 0.55F + drift * 0.05F - up * 0.1F);
            leftArm.xRot += fly * (flySpeed * 0.55F - drift * 0.05F - up * 0.1F);
            rightArm.zRot += fly * (0.15F + up * 0.15F);
            leftArm.zRot -= fly * (0.15F + up * 0.15F);
        }
        float floatBob = fly * Mth.sin(age * 0.09F) * 0.5F;
        // Ladders: hand over hand, alternating feet, driven by how far you climb.
        float climb = st.climb(pt);
        if (climb > 0.01F) {
            float cp = st.climbPhase(pt);
            float reach = Mth.sin(cp), step = Mth.cos(cp);
            rightArm.xRot = Mth.lerp(climb, rightArm.xRot, -2.5F + reach * 0.35F);
            leftArm.xRot = Mth.lerp(climb, leftArm.xRot, -2.5F - reach * 0.35F);
            rightArm.zRot = Mth.lerp(climb, rightArm.zRot, 0.1F);
            leftArm.zRot = Mth.lerp(climb, leftArm.zRot, -0.1F);
            rightLeg.xRot = Mth.lerp(climb, rightLeg.xRot, -0.45F - Math.max(0F, step) * 0.5F);
            leftLeg.xRot = Mth.lerp(climb, leftLeg.xRot, -0.45F - Math.max(0F, -step) * 0.5F);
            move *= 1F - climb;
        }

        float dy = bob + breathe * 0.5F + dip + floatBob;
        head.y += dy;
        body.y += dy;
        rightArm.y += dy + breathe * 0.4F;
        leftArm.y += dy + breathe * 0.4F;
        float turnLag = st.turn(pt);
        body.yRot += twist - turnLag * 0.004F;
        head.yRot -= twist * 0.6F - turnLag * 0.0025F;
        // Arms ride the twisting torso.
        float by = body.yRot;
        rightArm.z = Mth.sin(by) * 5F;
        rightArm.x = -Mth.cos(by) * 5F;
        leftArm.z = -Mth.sin(by) * 5F;
        leftArm.x = Mth.cos(by) * 5F;
        rightArm.yRot += twist;
        leftArm.yRot += twist;
        hat.copyFrom(head);

        // Elbows: loose at rest, bent when walking, tucked when sprinting; a forward swing bends more.
        float elbowBase = 0.12F * idle + move * (0.25F + sprint * 0.85F) + air * 0.4F + land * 0.3F + fly * 0.3F;
        float rElbow = elbowBase + Math.max(0F, -rightArm.xRot) * 0.3F;
        float lElbow = elbowBase + Math.max(0F, -leftArm.xRot) * 0.3F;
        // Knees: the leg swinging forward folds; jumping tucks; landing and crouching give.
        float kneeK = move * (0.6F + sprint * 0.7F);
        float rKnee = 0.1F * move + Math.max(0F, Mth.sin(phase)) * kneeK + climb * (0.55F + Math.max(0F, Mth.cos(st.climbPhase(pt))) * 0.8F);
        float lKnee = 0.1F * move + Math.max(0F, -Mth.sin(phase)) * kneeK + climb * (0.55F + Math.max(0F, -Mth.cos(st.climbPhase(pt))) * 0.8F);
        rKnee += air * (1.3F * rise + 0.38F * fall) + land * 1.1F + crouch * 0.62F + fly * (0.3F + 0.25F * fall);
        lKnee += air * (0.5F * rise + 0.38F * fall) + land * 1.1F + crouch * 0.62F + fly * (0.52F + 0.25F * fall);
        return new float[] {rElbow, lElbow, rKnee, lKnee};
    }

    private void copySkins() {
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        jacket.copyFrom(body);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
        hat.copyFrom(head);
    }

    public static boolean isBlade(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem;
    }

    /** Whole-body lean in degrees for this frame (skill pose plus sprint lean is added by the events). */
    public static float animLean(AbstractClientPlayer player, float partial) {
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM);
        if (v == null) return 0F;
        PlayerPoses.Key[] keys = PlayerPoses.keys(PlayerAnim.byId(v.rgb));
        float t = v.progress(partial);
        return PlayerPoses.sample(keys, t).lean() * 1.15F * PlayerPoses.weight(t, keys);
    }
}
