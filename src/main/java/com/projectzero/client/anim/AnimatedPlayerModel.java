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
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.Items;
import com.projectzero.combat.ShieldKind;
import com.projectzero.combat.ShieldRules;
import com.projectzero.combat.HunterShieldItem;
import com.projectzero.client.ClientGuardHandler;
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
    /** Main-hand wrist cock this frame, radians (PlayerPoses.sampleWrist), and which arm holds the main hand. */
    private float mainWrist = 0F;
    private boolean mainLeft = false;
    /** Double dagger moves cock the off wrist by the same amount. */
    private float offWrist = 0F;
    /** The wrist of the stance under the current pose. */
    private float restWrist = 0F;

    public AnimatedPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        if (com.projectzero.client.manners.PlayerLife.previewing()) {      // the figure in the Manners window walks on the spot
            limbSwing = com.projectzero.client.manners.PlayerLife.previewStride();
            limbSwingAmount = 0.75F;
        }
        super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        head.zRot = 0F;       // vanilla never puts these back
        body.zRot = 0F;
        // The first-person arm calls this with all zeros: keep it plain and straight, or it flies off.
        mainWrist = 0F;
        offWrist = 0F;
        restWrist = 0F;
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
        boolean vanillaShieldBlock = player.isUsingItem() && player.getUseItem().is(Items.SHIELD);
        if (!vanillaShieldBlock && !player.isSwimming() && !player.isFallFlying() && !player.isSleeping()) {
            loco = locomotion(player, limbSwing, limbSwingAmount, ageInTicks, partial);
            com.projectzero.client.manners.PlayerLife.walk(this, loco, player, limbSwing, limbSwingAmount, ageInTicks, partial);
        }
        joints = new Joints.Angles(loco[0], loco[1], loco[2], loco[3]);
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        MoveState st = MoveState.of(player);
        // Bare hands: a loose boxing guard while you've been punching, under any punch.
        float guard = st.boxing(partial);
        if (guard > 0.01F) applyPose(PlayerPoses.BOX_GUARD, 0.5F, guard, left);
        if (!vanillaShieldBlock) applyStance(player, st, limbSwingAmount, partial, left);
        PlayerPoses.Key[] keys = null;
        PoseTiming.Frame frame = null;
        float t = 0F;
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM);
        if (v != null && !vanillaShieldBlock) {
            keys = PlayerPoses.keys(PlayerAnim.byId(v.rgb));
            frame = PoseTiming.frame(v, partial);
            t = frame.poseTime;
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
        if (frame != null) {
            applyPose(frame.key, frame.joints, frame.wrist, frame.arms, frame.body, frame.legs, left);
            if (PlayerAnim.byId(v.rgb).isTwin()) offWrist = mainWrist;
            mainWrist += restWrist * (1F - frame.arms);
            if (frame.impact > 0.01F && player.onGround()) landBlow(frame.impact);
        } else if (keys != null && !vanillaShieldBlock) {
            applyPose(keys, t, PlayerPoses.weight(t, keys), left);
            mainWrist += restWrist * (1F - PlayerPoses.weight(t, keys));
        }
        applyHeavyCarry(player, keys == null && !vanillaShieldBlock, left);
        applySwordRide(player, keys == null && !vanillaShieldBlock, left, ageInTicks);
        if (!vanillaShieldBlock) {
            float[] j = {joints.rightElbow(), joints.leftElbow(), joints.rightKnee(), joints.leftKnee()};
            com.projectzero.client.manners.PlayerLife.gestures(this, j, player, keys != null, ageInTicks, partial);
            joints = new Joints.Angles(j[0], j[1], j[2], j[3]);
        }
        applyHunterShieldGuard(player, v, partial);
        applyBountySlipHold(player);
        // hopping on or off a dragon (client/mount/MountHop)
        float hopKnee = com.projectzero.client.mount.MountHop.applyPose(this, player, partial);
        if (hopKnee > 0F) {
            joints = new Joints.Angles(joints.rightElbow(), joints.leftElbow(),
                    Math.max(joints.rightKnee(), hopKnee), Math.max(joints.leftKnee(), hopKnee));
        }
        Joints.Angles cycling = com.projectzero.client.city.BicycleRiderPose.apply(this, player, partial);
        if (cycling != null) joints = cycling;
        Joints.Angles climbing = com.projectzero.client.giants.TitanClimb.apply(this, player, partial);
        if (climbing != null) joints = climbing;
        attachHips();
        copySkins();
        applyJoints();
        // Slash ribbons only while actually attacking (not idle, walking or switching items); the whip's rope
        // keeps simulating either way and draws its own ribbon when lashing.
        boolean slashing = keys != null && (v == null || MeleeAttackClient.swingsWeapon(v));
        if (WhipRope.isWhip(player.getMainHandItem())) WhipRope.recordWorld(this, player, partial, slashing ? t : -1F);
        else if (slashing && isBlade(player.getMainHandItem())) {
            BladeTrail.recordWorld(this, player, partial, false);
            if (v != null && PlayerAnim.byId(v.rgb).isTwin()) BladeTrail.recordWorld(this, player, partial, true);
        }
    }

    /**
     * A Minecraft body has no hips: the torso turns round its neck pivot while the legs hang from fixed
     * points, so a strong lean or twist pulls the bottom of the torso off the legs (owner playtest
     * 2026-12-14). Here the legs are re-hung from the torso's own bottom corners every frame, and if the
     * torso has lifted above the legs it is lowered (with the head and arms) until they meet again.
     * Overlap (the stride bob pushing the torso down) is left alone, it reads as the hips giving.
     */
    private void attachHips() { attachHips(this); }

    public static void attachHips(PlayerModel<?> m) {
        ModelPart body = m.body, head = m.head, hat = m.hat, rightArm = m.rightArm, leftArm = m.leftArm,
                rightLeg = m.rightLeg, leftLeg = m.leftLeg;
        org.joml.Matrix3f r = new org.joml.Matrix3f().rotationZYX(body.zRot, body.yRot, body.xRot);
        org.joml.Vector3f bottom = r.transform(new org.joml.Vector3f(0F, 12F, 0F));
        float legTop = Math.min(rightLeg.y, leftLeg.y);
        float gap = legTop - (body.y + bottom.y);
        if (gap > 0.01F) {
            body.y += gap;
            head.y += gap;
            hat.y += gap;
            rightArm.y += gap;
            leftArm.y += gap;
        }
        org.joml.Vector3f rh = r.transform(new org.joml.Vector3f(-1.9F, 12F, 0F));
        org.joml.Vector3f lh = r.transform(new org.joml.Vector3f(1.9F, 12F, 0F));
        rightLeg.x = body.x + rh.x;
        rightLeg.z = body.z + rh.z;
        leftLeg.x = body.x + lh.x;
        leftLeg.z = body.z + lh.z;
    }

    /** Smoothed blend into the heavy-blade drag, per player. */
    private static final java.util.Map<AbstractClientPlayer, float[]> CARRY = new java.util.WeakHashMap<>();
    /** Smoothed blend into the sword-riding stance, per player. */
    private static final java.util.Map<AbstractClientPlayer, float[]> RIDE = new java.util.WeakHashMap<>();

    /**
     * How this weapon is held between attacks ({@link StancePoses}): an easy carry while things are quiet, a guard
     * around a fight. It lies under every attack pose, so a swing leaves from it and comes back to it.
     */
    private void applyStance(AbstractClientPlayer player, MoveState st, float limbSwingAmount, float partial, boolean left) {
        if (st.stance == null) return;
        PlayerPoses.Key[] rest = StancePoses.rest(st.stance), guard = StancePoses.ready(st.stance);
        if (guard == null) return;
        float moving = Math.min(1F, limbSwingAmount * 3F), air = st.air(partial);
        float w = st.armed(partial) * (1F - 0.7F * st.sprint(partial)) * (1F - 0.5F * air);
        float ready = st.ready(partial);
        boolean twin = st.stance == com.projectzero.combat.WeaponClass.TWIN_DAGGERS;
        boolean offBusy = !player.getOffhandItem().isEmpty() && !(player.getOffhandItem().getItem() instanceof ShieldItem);
        ModelPart main = left ? leftArm : rightArm;
        float swing = main.xRot;
        if (rest != null) stancePose(rest, w * (1F - ready), w * (1F - ready), 0F, left, twin);
        float settled = ready * (1F - moving) * (1F - air) * (1F - st.crouch(partial)) * st.armed(partial);
        stancePose(guard, w * ready, w * ready * (1F - 0.4F * moving), settled, left,
                twin || !offBusy || StancePoses.twoHanded(guard));
        if (twin) offWrist = mainWrist;
        restWrist = mainWrist;
        // Still alive in it: the arm keeps some of its stride, and the weapon rises and falls with your breath.
        main.xRot += swing * 0.25F * w * moving;
        float breath = Mth.sin(st.breathPhase(partial)) * (0.03F + 0.03F * st.effort(partial)) * w;
        rightArm.xRot += breath;
        leftArm.xRot += breath;
    }

    /** One stance pose; {@code bothArms} false leaves the off arm swinging as it was. */
    private void stancePose(PlayerPoses.Key[] pose, float w, float torso, float legs, boolean left, boolean bothArms) {
        if (w <= 0.01F) return;
        ModelPart off = left ? rightArm : leftArm;
        float x = off.xRot, y = off.yRot - body.yRot, z = off.zRot;
        float elbow = left ? joints.rightElbow() : joints.leftElbow(), wrist = mainWrist;
        applyPose(PlayerPoses.sample(pose, 0.5F), PlayerPoses.sampleJoints(pose, 0.5F), PlayerPoses.sampleWrist(pose, 0.5F),
                w, torso, legs, left);
        mainWrist += wrist;
        if (bothArms) return;
        off.xRot = x;
        off.yRot = y + body.yRot;
        off.zRot = z;
        joints = left ? new Joints.Angles(elbow, joints.leftElbow(), joints.rightKnee(), joints.leftKnee())
                : new Joints.Angles(joints.rightElbow(), elbow, joints.rightKnee(), joints.leftKnee());
    }

    /** Heavy two-handed blades trail low behind when sprinting (§26a); their resting carry is a stance. */
    private void applyHeavyCarry(AbstractClientPlayer player, boolean free, boolean left) {
        HeavyCarry carry = free ? HeavyCarry.of(player) : HeavyCarry.NONE;
        float[] w = CARRY.computeIfAbsent(player, k -> new float[1]);
        w[0] += ((carry == HeavyCarry.DRAGGING ? 1F : 0F) - w[0]) * 0.15F;
        if (!free || w[0] <= 0.01F) return;
        // Only the arms carry: keep the walk/run legs, torso pitch and the off arm's natural swing.
        float rl = rightLeg.xRot, ll = leftLeg.xRot, bx = body.xRot;
        ModelPart off = left ? rightArm : leftArm;
        float ox = off.xRot;
        applyPose(StancePoses.HEAVY_DRAG, 0.5F, w[0], left);
        rightLeg.xRot = rl;
        leftLeg.xRot = ll;
        body.xRot = bx;
        off.xRot = ox;
    }

    private void applyBountySlipHold(AbstractClientPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        boolean mainSlip = main.is(com.projectzero.registry.ModItems.BOUNTY_SLIP.get());
        boolean offSlip = off.is(com.projectzero.registry.ModItems.BOUNTY_SLIP.get());
        if (!mainSlip && !offSlip) return;

        boolean leftMain = player.getMainArm() == HumanoidArm.LEFT;
        if (mainSlip && off.isEmpty()) {
            // Two-handed map reading hold: both arms raised forward and angled slightly inward.
            rightArm.xRot = -0.88F;
            rightArm.yRot = -0.32F;
            leftArm.xRot = -0.88F;
            leftArm.yRot = 0.32F;
            return;
        }
        if ((mainSlip && !leftMain) || (offSlip && leftMain)) {
            rightArm.xRot = -0.82F;
            rightArm.yRot = -0.18F;
        }
        if ((mainSlip && leftMain) || (offSlip && !leftMain)) {
            leftArm.xRot = -0.82F;
            leftArm.yRot = 0.18F;
        }
    }

    private void applyHunterShieldGuard(AbstractClientPlayer player, ClientSkillVisuals.Visual visual, float partial) {
        if (player.isUsingItem() && player.getUseItem().is(Items.SHIELD)) return;
        ItemStack used = player.isUsingItem() && player.getUseItem().getItem() instanceof ShieldItem
                ? player.getUseItem() : ItemStack.EMPTY;
        ItemStack shield = used.isEmpty() ? player.getOffhandItem() : used;
        HunterShieldItem hunter;
        if (shield.getItem() instanceof HunterShieldItem custom) {
            hunter = custom;
        } else {
            shield = player.getMainHandItem();
            if (!(shield.getItem() instanceof HunterShieldItem mainShield)) return;
            hunter = mainShield;
        }
        boolean poseGuard = player.isUsingItem() && player.getUseItem().getItem() instanceof ShieldItem
                || (player == Minecraft.getInstance().player && ClientGuardHandler.isGuarding())
                || (visual != null && PlayerAnim.byId(visual.rgb) == PlayerAnim.GUARD);
        if (!poseGuard) return;
        ShieldKind kind = hunter.kind();
        boolean mainHand = shield == player.getMainHandItem();
        boolean left = mainHand == (player.getMainArm() == HumanoidArm.LEFT);
        ModelPart arm = left ? leftArm : rightArm;
        float target = kind == ShieldKind.TOWER ? -0.78F : kind == ShieldKind.BUCKLER ? -1.38F : -1.15F;
        arm.xRot = Mth.lerp(0.92F, arm.xRot, target);
        arm.yRot = Mth.lerp(0.92F, arm.yRot, left ? 0.22F : -0.22F);
        arm.zRot = Mth.lerp(0.92F, arm.zRot, left ? -0.22F : 0.22F);
        if (kind == ShieldKind.TOWER) arm.y += 1.2F;
        else if (kind == ShieldKind.BUCKLER) arm.y -= 0.35F;
        ModelPart support = left ? rightArm : leftArm;
        support.xRot = Mth.lerp(0.45F, support.xRot, -0.48F);
    }

    /** Blends a keyed pose (arms, torso twist, elbows, knees) over the current one with weight w. */
    /** Riding a flying sword (§31): ease into a side-on balance stance, swaying with the blade under you. */
    private void applySwordRide(AbstractClientPlayer player, boolean free, boolean left, float ageInTicks) {
        boolean riding = ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.SWORD_RIDE) != null;
        float[] w = RIDE.computeIfAbsent(player, k -> new float[1]);
        w[0] += ((riding && free ? 1F : 0F) - w[0]) * 0.18F;
        if (w[0] <= 0.01F) return;
        applyPose(PlayerPoses.SWORD_RIDE_STANCE, 0.5F, w[0], left);
        float sway = Mth.sin(ageInTicks * 0.09F) * w[0];
        body.zRot += sway * 0.06F;
        rightArm.zRot += sway * 0.12F;
        leftArm.zRot += sway * 0.12F;
        rightArm.xRot += Mth.sin(ageInTicks * 0.13F) * 0.08F * w[0];
        leftArm.xRot -= Mth.sin(ageInTicks * 0.13F) * 0.08F * w[0];
    }

    private void applyPose(PlayerPoses.Key[] keys, float t, float w, boolean left) {
        applyPose(PlayerPoses.sample(keys, t), PlayerPoses.sampleJoints(keys, t), PlayerPoses.sampleWrist(keys, t), w, w, w, left);
    }

    /** A heavy blow landing: the body drops into the knees for a moment and comes back up. */
    private void landBlow(float impact) {
        float sink = impact * 1.3F;
        body.y += sink;
        head.y += sink;
        hat.y += sink;
        rightArm.y += sink;
        leftArm.y += sink;
        joints = new Joints.Angles(joints.rightElbow(), joints.leftElbow(),
                joints.rightKnee() + impact * 0.22F, joints.leftKnee() + impact * 0.22F);
    }

    /** One pose over the current one, with its own weight for the arms, the torso and the legs. */
    private void applyPose(PlayerPoses.Key p, float[] j, float wrist, float w, float torso, float legs, boolean left) {
        if (w <= 0F && torso <= 0F && legs <= 0F) return;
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
        body.yRot = Mth.lerp(torso, body.yRot, p.body() * m * POSE_EXAGGERATION);
        body.xRot = Mth.lerp(torso, body.xRot, p.torsoPitch() * POSE_EXAGGERATION);
        rightLeg.xRot = Mth.lerp(legs, rightLeg.xRot, p.rightLeg() * m * POSE_EXAGGERATION);
        leftLeg.xRot = Mth.lerp(legs, leftLeg.xRot, p.leftLeg() * m * POSE_EXAGGERATION);
        // Arms follow the twisting torso, like vanilla's attack swing.
        float by = body.yRot;
        rightArm.z = Mth.sin(by) * 5F;
        rightArm.x = -Mth.cos(by) * 5F;
        leftArm.z = -Mth.sin(by) * 5F;
        leftArm.x = Mth.cos(by) * 5F;
        rightArm.yRot += by;
        leftArm.yRot += by;
        float mainElbow = left ? joints.leftElbow() : joints.rightElbow(), offElbow = left ? joints.rightElbow() : joints.leftElbow();
        mainElbow = Mth.lerp(w, mainElbow, j[0] * 1.08F);
        offElbow = Mth.lerp(w, offElbow, j[1] * 1.08F);
        float rk = Mth.lerp(legs, joints.rightKnee(), Math.max(joints.rightKnee(), j[2] * 1.08F));
        float lk = Mth.lerp(legs, joints.leftKnee(), Math.max(joints.leftKnee(), j[2] * 1.08F));
        joints = left ? new Joints.Angles(offElbow, mainElbow, rk, lk) : new Joints.Angles(mainElbow, offElbow, rk, lk);
        mainWrist = wrist * w;
        mainLeft = left;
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
        ModelPart arm = side == HumanoidArm.LEFT ? leftArm : rightArm;
        Joints.rotateLower(arm, pose);
        // Thrusts cock the wrist so the blade runs on from the arm instead of sitting square to the forearm
        // (owner playtest 2026-12-21: rapier lunges hid the blade end-on at the hip). Pivot: the fist,
        // 5.5 px down the forearm and 1 px in front, as in tools/anim/souls_poses.py.
        float wrist = (side == HumanoidArm.LEFT) == mainLeft ? mainWrist : offWrist;
        if (wrist != 0F) {
            ModelPart lower = Joints.lower(arm);
            float hx = lower.x / 16F, hy = (lower.y + 5.5F) / 16F, hz = (lower.z - 1F) / 16F;
            pose.translate(hx, hy, hz);
            pose.mulPose(com.mojang.math.Axis.XP.rotation(wrist));
            pose.translate(-hx, -hy, -hz);
        }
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
        float move = Mth.clamp(amount, 0F, 1F) * (1F - air) * walkKeep;
        float ground = 1F - air;
        rightLeg.xRot *= ground * walkKeep; leftLeg.xRot *= ground * walkKeep;
        rightArm.xRot *= ground * walkKeep; leftArm.xRot *= ground * walkKeep;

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
        // Heavy swings leave you breathing deeper and faster for a few seconds.
        float breathe = Mth.sin(st.breathPhase(pt)) * (0.42F + 0.55F * st.effort(pt)) * idle;
        // Airborne: keep the take-off leg lead and arm phase, then ease both toward the landing pose.
        float rise = Math.max(0F, st.rise), fall = Math.max(0F, -st.rise);
        if (air > 0.01F) st.captureJumpPose(phase);
        float jumpSpeed = Mth.clamp((float) player.getDeltaMovement().horizontalDistance() / 0.28F, 0F, 1F);
        float legSplit = Mth.lerp(jumpSpeed, 0.12F, 0.62F);
        float lead = st.jumpLead();
        float airArmCycle = Mth.sin(st.jumpArmPhase()) * 0.18F / (1F + st.airTicks() * 0.08F);
        rightArm.xRot += air * (airArmCycle - 0.18F * rise + 0.10F + fall * 0.16F);
        leftArm.xRot += air * (-airArmCycle - 0.18F * rise + 0.10F + fall * 0.16F);
        rightArm.zRot += air * 0.44F;
        leftArm.zRot -= air * 0.44F;
        float rightAir = lead * legSplit * (0.72F + 0.22F * rise - 0.2F * fall) - 0.42F * rise + 0.22F * fall;
        float leftAir = -lead * legSplit * (0.72F + 0.22F * rise - 0.2F * fall) - 0.42F * rise + 0.22F * fall;
        rightLeg.xRot = Mth.lerp(air, rightLeg.xRot, rightAir);
        leftLeg.xRot = Mth.lerp(air, leftLeg.xRot, leftAir);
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
            float forward = st.flyForward(pt), side = st.flyStrafe(pt);
            float back = Math.max(0F, -forward), ahead = Math.max(0F, forward);
            rightLeg.xRot += fly * (0.20F + flySpeed * (0.22F + ahead * 0.13F) - back * 0.42F + drift * 0.06F + down * 0.2F);
            leftLeg.xRot += fly * (0.32F + flySpeed * (0.22F + ahead * 0.13F) - back * 0.42F - drift * 0.06F + down * 0.3F);
            rightLeg.zRot += fly * (0.04F - side * 0.24F);
            leftLeg.zRot -= fly * (0.04F - side * 0.24F);
            rightArm.xRot += fly * (ahead * 0.55F - back * 0.18F + drift * 0.05F - up * 0.1F);
            leftArm.xRot += fly * (ahead * 0.55F - back * 0.18F - drift * 0.05F - up * 0.1F);
            rightArm.zRot += fly * (0.15F + up * 0.15F + side * 0.18F);
            leftArm.zRot -= fly * (0.15F + up * 0.15F - side * 0.18F);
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
        rKnee += air * (lead > 0F ? 0.68F + 0.28F * rise : 0.28F * rise + 0.3F * fall) + land * 1.1F + crouch * 0.62F + fly * (0.3F + 0.25F * fall);
        lKnee += air * (lead < 0F ? 0.68F + 0.28F * rise : 0.28F * rise + 0.3F * fall) + land * 1.1F + crouch * 0.62F + fly * (0.52F + 0.25F * fall);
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
        PoseTiming.Frame frame = PoseTiming.frame(v, partial);
        return frame.key.lean() * 1.15F * frame.body;
    }
}
