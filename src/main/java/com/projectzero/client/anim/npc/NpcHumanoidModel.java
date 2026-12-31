package com.projectzero.client.anim.npc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.client.anim.Joints;
import com.projectzero.client.manners.Gaze;
import com.projectzero.client.manners.HumanClips;
import com.projectzero.client.manners.WalkStyles;
import com.projectzero.manners.WalkStyle;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.anim.NpcAnimRules;
import com.projectzero.npc.anim.NpcTemperament;
import com.projectzero.npc.anim.NpcWalkStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.PathfinderMob;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Shared jointed humanoid model for ALL Project Zero NPCs (uses {@link Joints#PLAYER} and
 * {@link Joints#PLAYER_SLIM} so NPCs bend elbows and knees like players do).
 *
 * <p>Features:
 * <ul>
 *     <li>Smooth 6-tick pose crossfade between animations &amp; moments (nothing ever snaps).</li>
 *     <li>Role-driven walk variants (brisk staff, slow elders, Ysolde's cane limp &amp; post-cure
 *         straighter walk, fleeing run).</li>
 *     <li>Additive breathing, subtle weight shift, and head glance toward nearby players on top of
 *         every pose.</li>
 *     <li>Per-NPC seeded variation &amp; temperament modulation.</li>
 *     <li>Held items ride the jointed forearm via {@link Joints#rotateLower}.</li>
 * </ul>
 */
public class NpcHumanoidModel<T extends PathfinderMob> extends PlayerModel<T> {
    /** Client-only per-entity blend state (never ticks outside render distance). */
    public static final class BlendState {
        NpcAnimId lastAnim = NpcAnimId.NONE;
        String lastMoment = "";
        NpcPose prevPose = NpcPose.ZERO;
        NpcPose currentPose = NpcPose.ZERO;
        float blendStartAge = -100F;
        float lastLimbSwing = Float.NaN;
        float stridePhase = 0F;
        /** How far the animation has each part of the body: head, torso, right arm, left arm, legs. */
        final float[] hold = {1F, 1F, 1F, 1F, 1F};
        int parts = HumanClips.ALL;
        float lastAge = Float.NaN;
        final com.projectzero.client.manners.IdleHabits habits = new com.projectzero.client.manners.IdleHabits();
        public float lastWholePitchDeg = 0F;
        public float lastWholeRollDeg = 0F;
        public float lastBodyDropPx = 0F;
    }

    private static final Map<PathfinderMob, BlendState> BLENDS = new WeakHashMap<>();

    public static BlendState stateOf(PathfinderMob mob) {
        return BLENDS.computeIfAbsent(mob, k -> new BlendState());
    }

    private Joints.Angles joints = Joints.Angles.ZERO;

    public NpcHumanoidModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // Reset pixel offsets modified on previous frames before layering this frame's pose.
        // Vanilla setupAnim never resets head.zRot, so the additive weight shift below used to
        // pile up frame after frame until the head was rolled over onto its side.
        head.zRot = 0.0F;
        head.y = 0.0F;
        body.y = 0.0F;
        rightArm.y = 2.0F;
        leftArm.y = 2.0F;
        rightLeg.y = 12.0F;
        leftLeg.y = 12.0F;
        rightArm.x = -5.0F;
        leftArm.x = 5.0F;
        rightArm.z = 0.0F;
        leftArm.z = 0.0F;
        body.zRot = 0.0F;

        if (!(entity instanceof AnimatedNpc npc)) {
            joints = Joints.Angles.ZERO;
            applyJoints();
            return;
        }

        BlendState st = stateOf(entity);
        NpcAnimId anim = npc.syncedAnim();
        String momentId = npc.syncedMomentId();
        NpcTemperament temp = npc.temperament();
        int seedHash = entity.getUUID().hashCode();
        float partial = Mth.clamp(ageInTicks - entity.tickCount, 0F, 1F);
        float elapsed = Math.max(0F, (entity.tickCount - npc.syncedAnimStartTick()) + partial);

        // 1. Check for EnemyAttackMob active combat phases (Sect sparring, combat hunters/rogues).
        boolean inEnemyAttackPhase = false;
        NpcPose targetPose = NpcPose.ZERO;
        float poseWeight = 0.0F;

        if (entity instanceof EnemyAttackMob attackMob && attackMob.syncedAttackPhase() != EnemyAttackPhase.IDLE) {
            inEnemyAttackPhase = true;
            targetPose = NpcPoses.sampleEnemyAttackPhase(
                    attackMob.syncedAttackPhase(), attackMob.syncedAttackId(), attackMob.syncedPhaseTick());
            poseWeight = 1.0F;
        } else if (anim != NpcAnimId.NONE && anim != NpcAnimId.WALK_BRISK && anim != NpcAnimId.WALK_SLOW
                && anim != NpcAnimId.WALK_LIMP_CANE && anim != NpcAnimId.WALK_CURED_CANE
                && anim != NpcAnimId.RUN_FLEE) {
            targetPose = NpcPoses.sample(anim, momentId, elapsed, temp, seedHash);
            poseWeight = 1.0F;
        }

        // 2. Smooth 6-tick crossfade whenever animation or moment changes!
        if (anim != st.lastAnim || !momentId.equals(st.lastMoment)) {
            st.prevPose = st.currentPose;
            st.lastAnim = anim;
            st.lastMoment = momentId;
            st.blendStartAge = ageInTicks;
        }
        float blendProgress = Mth.clamp((ageInTicks - st.blendStartAge) / NpcAnimRules.BLEND_TICKS, 0F, 1F);
        NpcPose effectiveTarget = poseWeight > 0F ? targetPose : NpcPose.ZERO;
        NpcPose blended = NpcPose.lerp(st.prevPose, effectiveTarget, blendProgress);
        st.currentPose = blended;
        st.lastWholePitchDeg = blended.wholePitchDeg();
        st.lastWholeRollDeg = blended.wholeRollDeg();
        st.lastBodyDropPx = blended.bodyDropPx();

        float effectiveWeight = poseWeight > 0F ? 1.0F : (1.0F - blendProgress);
        if (poseWeight <= 0F && blendProgress >= 1.0F) {
            effectiveWeight = 0.0F;
        }

        // 3. Role-driven jointed locomotion (brisk staff, slow elders, Ysolde cane limp/cured, flee run).
        float[] locoJoints = applyLocomotion(entity, npc, st, anim, limbSwing, limbSwingAmount, ageInTicks, effectiveWeight);
        float rElbow = locoJoints[0];
        float lElbow = locoJoints[1];
        float rKnee = locoJoints[2];
        float lKnee = locoJoints[3];

        // 4. Blend the keyframed animation / Life Moment pose over locomotion.
        // An everyday gesture (§48) only holds the parts it uses: the other arm keeps swinging.
        if (anim != NpcAnimId.NONE) st.parts = HumanClips.of(anim) != null ? HumanClips.of(anim).parts : HumanClips.ALL;
        float since = Float.isNaN(st.lastAge) ? 100F : Mth.clamp(ageInTicks - st.lastAge, 0F, 20F);
        st.lastAge = ageInTicks;
        for (int i = 0; i < 5; i++) {
            st.hold[i] = Mth.approach(st.hold[i], (st.parts & 1 << i) != 0 ? 1F : 0F, since / NpcAnimRules.BLEND_TICKS);
        }
        if (effectiveWeight > 0.001F || inEnemyAttackPhase) {
            float w = inEnemyAttackPhase ? 1.0F : (poseWeight > 0F ? 1.0F : effectiveWeight);
            // a train passenger's body stays in the seat, so the head does all the turning
            float headShare = anim.trainSeat() ? 1.0F : 0.35F;
            float hw = w * st.hold[0], bw = w * st.hold[1], rw = w * st.hold[2], lw = w * st.hold[3], gw = w * st.hold[4];
            if (HumanClips.of(anim) != null) headShare = 1.0F;   // eyes stay on whoever the gesture is for
            head.xRot = Mth.lerp(hw, head.xRot, blended.headX() + headPitch * Mth.DEG_TO_RAD * headShare);
            head.yRot = Mth.lerp(hw, head.yRot, blended.headY() + netHeadYaw * Mth.DEG_TO_RAD * headShare);
            head.zRot = Mth.lerp(hw, head.zRot, blended.headZ());
            body.xRot = Mth.lerp(bw, body.xRot, blended.bodyX());
            body.yRot = Mth.lerp(bw, body.yRot, blended.bodyY());
            body.zRot = Mth.lerp(bw, body.zRot, blended.bodyZ());

            rightArm.xRot = Mth.lerp(rw, rightArm.xRot, blended.rArmX());
            rightArm.yRot = Mth.lerp(rw, rightArm.yRot, blended.rArmY());
            rightArm.zRot = Mth.lerp(rw, rightArm.zRot, blended.rArmZ());
            leftArm.xRot = Mth.lerp(lw, leftArm.xRot, blended.lArmX());
            leftArm.yRot = Mth.lerp(lw, leftArm.yRot, blended.lArmY());
            leftArm.zRot = Mth.lerp(lw, leftArm.zRot, blended.lArmZ());

            // Keep legs walking if NPC is still moving while playing an upper-body talk/greet/work anim!
            boolean upperOnlyMove = limbSwingAmount > 0.06F && !anim.isMomentPhase()
                    && anim != NpcAnimId.SIT_BENCH && anim != NpcAnimId.EAT_DRINK && !anim.trainSeat()
                    && anim != NpcAnimId.SECT_MEDITATE && anim != NpcAnimId.WORK_FARMER_KNEEL;
            if (!upperOnlyMove) {
                rightLeg.xRot = Mth.lerp(gw, rightLeg.xRot, blended.rLegX());
                rightLeg.yRot = Mth.lerp(gw, rightLeg.yRot, blended.rLegY());
                rightLeg.zRot = Mth.lerp(gw, rightLeg.zRot, blended.rLegZ());
                leftLeg.xRot = Mth.lerp(gw, leftLeg.xRot, blended.lLegX());
                leftLeg.yRot = Mth.lerp(gw, leftLeg.yRot, blended.lLegY());
                leftLeg.zRot = Mth.lerp(gw, leftLeg.zRot, blended.lLegZ());
                rKnee = Mth.lerp(gw, rKnee, blended.rKnee());
                lKnee = Mth.lerp(gw, lKnee, blended.lKnee());
            }

            rElbow = Mth.lerp(rw, rElbow, blended.rElbow());
            lElbow = Mth.lerp(lw, lElbow, blended.lElbow());

            float drop = blended.bodyDropPx() * w;
            rightArm.y += drop;
            leftArm.y += drop;
            if (drop > 0F) {         // a negative drop is a shrug: only the shoulders go up, the waist stays whole
                head.y += drop;
                body.y += drop;
            }
            if (drop > 2.5F) {
                rightLeg.y += drop * 0.88F;
                leftLeg.y += drop * 0.88F;
            }
        }

        // Small habits while nothing else is going on (§48).
        boolean busyHands = !entity.getMainHandItem().isEmpty() || !entity.getOffhandItem().isEmpty();
        float[] bends = {rElbow, lElbow, rKnee, lKnee};
        boolean idle = anim == NpcAnimId.NONE && limbSwingAmount < 0.05F && !inEnemyAttackPhase && !entity.isPassenger();
        int free = anim == NpcAnimId.NONE ? HumanClips.ALL : 0;
        if (busyHands) free &= ~(HumanClips.RIGHT | HumanClips.LEFT);
        st.habits.play(this, bends, entity, ageInTicks, idle, free, 1F, temp);
        rElbow = bends[0];
        lElbow = bends[1];
        rKnee = bends[2];
        lKnee = bends[3];

        // 5. Additive idle life layer on top of everything: breathing, slow weight shift, head-glance to nearby player!
        applyAdditiveIdleLayer(entity, temp, seedHash, ageInTicks, limbSwingAmount, anim);

        // Keep shoulders attached to twisting torso.
        float by = body.yRot;
        rightArm.z = Mth.sin(by) * 5.0F;
        rightArm.x = -Mth.cos(by) * 5.0F;
        leftArm.z = -Mth.sin(by) * 5.0F;
        leftArm.x = Mth.cos(by) * 5.0F;

        // Legs hang from the torso's own lower corners, so a lean or a bow doesn't pull the waist apart.
        rightLeg.x = -1.9F;
        leftLeg.x = 1.9F;
        if (!anim.isMomentPhase() && !anim.trainSeat() && st.lastBodyDropPx < 2.5F && anim != NpcAnimId.SLEEP_BED) {
            com.projectzero.client.anim.AnimatedPlayerModel.attachHips(this);
        } else {
            rightLeg.z = 0.1F;
            leftLeg.z = 0.1F;
        }

        // Apply jointed elbow & knee bends and mirror onto outer skin layers (sleeves, pants, jacket, hat).
        joints = new Joints.Angles(rElbow, lElbow, rKnee, lKnee);
        copySkins();
        applyJoints();
    }

    /** Full 2-step stride cycle length (blocks) per walk style; matched to leg length (0.75 b) for zero foot slip. */
    private static final float STRIDE_NORMAL_BLOCKS = 1.45F;
    private static final float STRIDE_BRISK_BLOCKS = 1.60F;
    private static final float STRIDE_SLOW_BLOCKS = 1.20F;
    private static final float STRIDE_LIMP_BLOCKS = 1.15F;
    private static final float STRIDE_CURED_BLOCKS = 1.35F;
    private static final float STRIDE_FLEE_BLOCKS = 2.30F;
    /** 4 * legLength (4 * 0.75 blocks = 3.0) for full 2-step horizontal foot arc. */
    private static final float FULL_CYCLE_LEG_SPAN = 3.0F;

    private float[] applyLocomotion(T entity, AnimatedNpc npc, BlendState st, NpcAnimId anim,
                                    float limbSwing, float amount, float age, float poseWeight) {
        NpcWalkStyle style = npc.walkStyle();
        if (anim == NpcAnimId.WALK_BRISK) style = NpcWalkStyle.BRISK;
        else if (anim == NpcAnimId.WALK_SLOW) style = NpcWalkStyle.SLOW;
        else if (anim == NpcAnimId.WALK_LIMP_CANE) style = NpcWalkStyle.YSOLDE_LIMP;
        else if (anim == NpcAnimId.WALK_CURED_CANE) style = NpcWalkStyle.YSOLDE_CURED;

        boolean fleeing = anim == NpcAnimId.RUN_FLEE;
        float move = Mth.clamp(amount, 0F, 1F);
        // If testing a walk override via /pz npc anim while standing still, drive a synthetic stride!
        boolean forcedWalkDemo = (anim == NpcAnimId.WALK_BRISK || anim == NpcAnimId.WALK_SLOW
                || anim == NpcAnimId.WALK_LIMP_CANE || anim == NpcAnimId.WALK_CURED_CANE)
                && move < 0.08F;
        // Never run in place: a fleeing NPC that isn't moving (cornered, path blocked) keeps a plain stance.
        if (fleeing && move < 0.08F) fleeing = false;

        float strideLen = fleeing ? STRIDE_FLEE_BLOCKS : switch (style) {
            case BRISK -> STRIDE_BRISK_BLOCKS;
            case SLOW -> STRIDE_SLOW_BLOCKS;
            case YSOLDE_LIMP -> STRIDE_LIMP_BLOCKS;
            case YSOLDE_CURED -> STRIDE_CURED_BLOCKS;
            case NORMAL -> STRIDE_NORMAL_BLOCKS;
        };

        float phase;
        float moveRamp;
        if (forcedWalkDemo) {
            move = 0.26F;
            moveRamp = 1.0F;
            float demoBlocksPerTick = style == NpcWalkStyle.SLOW ? 0.050F : (style == NpcWalkStyle.BRISK ? 0.072F : 0.065F);
            phase = age * demoBlocksPerTick * (Mth.TWO_PI / strideLen);
        } else {
            // Vanilla WalkAnimationState advances limbSwing by 4.0 * horizontalDistanceMoved (up to 5 b/s),
            // so deltaLimb * 0.25 is actual horizontal blocks travelled since the previous frame.
            if (Float.isNaN(st.lastLimbSwing)) {
                st.lastLimbSwing = limbSwing;
                st.stridePhase = (limbSwing * 0.25F) * (Mth.TWO_PI / strideLen);
            } else {
                float deltaLimb = limbSwing - st.lastLimbSwing;
                if (deltaLimb > 0F && deltaLimb < 4.0F) {
                    float deltaDistBlocks = deltaLimb * 0.25F;
                    st.stridePhase += deltaDistBlocks * (Mth.TWO_PI / strideLen);
                }
                st.lastLimbSwing = limbSwing;
            }
            phase = st.stridePhase;
            // Ramp smoothly from 0 (standing) to full zero-slip stride angle by ~1.1 b/s (move ~= 0.22).
            moveRamp = Mth.clamp(move / (fleeing ? 0.45F : 0.22F), 0F, 1F);
        }

        // Zero-slip leg amplitude: 4 * L * sin(theta) == strideLen -> foot speed matches ground speed.
        float zeroSlipAngle = (float) Math.asin(Mth.clamp(strideLen / FULL_CYCLE_LEG_SPAN, 0.15F, 0.92F));
        float legAmp = zeroSlipAngle * moveRamp;
        float armAmp = legAmp * (fleeing ? 0.92F : 0.72F);

        rightLeg.xRot = Mth.cos(phase) * legAmp;
        leftLeg.xRot = Mth.cos(phase + Mth.PI) * legAmp;
        rightArm.xRot = Mth.cos(phase + Mth.PI) * armAmp;
        leftArm.xRot = Mth.cos(phase) * armAmp;

        float bob = Math.abs(Mth.cos(phase)) * moveRamp * (fleeing ? 1.15F : 0.42F);
        float twist = Mth.sin(phase) * moveRamp * (fleeing ? 0.22F : 0.08F);

        if (fleeing) {
            body.xRot += 0.28F * move;
            rightArm.xRot -= 0.45F * move;
            leftArm.xRot -= 0.45F * move;
            rightArm.zRot += 0.22F * move;
            leftArm.zRot -= 0.22F * move;
        } else if (style == NpcWalkStyle.BRISK) {
            body.xRot += 0.06F * move;
        } else if (style == NpcWalkStyle.SLOW) {
            body.xRot += 0.05F;
            rightArm.xRot *= 0.6F;
            leftArm.xRot *= 0.6F;
        } else if (style == NpcWalkStyle.YSOLDE_LIMP || style == NpcWalkStyle.YSOLDE_CURED) {
            // Ysolde's signature cane walk: right hand grips & plants the cane, bad left knee gives on her step.
            float limpStrength = style == NpcWalkStyle.YSOLDE_LIMP ? 1.0F : 0.35F;
            float caneCycle = Math.max(0F, Mth.sin(phase));
            body.xRot += (0.14F * limpStrength) + caneCycle * 0.08F * move * limpStrength;
            body.zRot += caneCycle * 0.09F * move * limpStrength;
            bob += caneCycle * 1.15F * move * limpStrength;
            // Right arm holds the cane slightly forward and plants it on the limp beat
            rightArm.xRot = Mth.lerp(0.85F, rightArm.xRot, -0.42F - caneCycle * 0.22F * move);
            rightArm.zRot = 0.08F;
            leftLeg.xRot *= (1.0F - 0.32F * limpStrength);
        }

        if (poseWeight < 0.5F) {
            head.y += bob;
            body.y += bob;
            rightArm.y += bob;
            leftArm.y += bob;
            body.yRot += twist;
        }

        float idle = 1.0F - Math.min(1.0F, move * 3.0F);
        float elbowBase = 0.14F * idle + move * (fleeing ? 1.15F : 0.32F);
        float rElbow = elbowBase + Math.max(0F, -rightArm.xRot) * 0.28F;
        float lElbow = elbowBase + Math.max(0F, -leftArm.xRot) * 0.28F;
        if (style == NpcWalkStyle.YSOLDE_LIMP || style == NpcWalkStyle.YSOLDE_CURED) {
            rElbow = Math.max(rElbow, 0.38F);
        }
        float kneeK = move * (fleeing ? 1.15F : 0.58F);
        float rKnee = 0.08F * move + Math.max(0F, Mth.sin(phase)) * kneeK;
        float lKnee = 0.08F * move + Math.max(0F, -Mth.sin(phase)) * kneeK;
        if (style == NpcWalkStyle.YSOLDE_LIMP) {
            lKnee += 0.22F * move;
        }
        float[] bends = {rElbow, lElbow, rKnee, lKnee};
        if (!fleeing && style != NpcWalkStyle.YSOLDE_LIMP && style != NpcWalkStyle.YSOLDE_CURED) {
            WalkStyle own = style == NpcWalkStyle.BRISK ? WalkStyle.BRISK
                    : style == NpcWalkStyle.SLOW ? WalkStyle.NORMAL : naturalWalk(entity, npc);
            boolean carrying = !entity.getMainHandItem().isEmpty() || !entity.getOffhandItem().isEmpty();
            WalkStyles.apply(this, bends, own, phase, forcedWalkDemo ? 1F : moveRamp, age, 1.0F - poseWeight, carrying ? 0F : 1F);
        }
        return bends;
    }

    /** How this one walks, by nature: most of the lively hop along, the grumpy trudge, the dreamy stroll. */
    private static WalkStyle naturalWalk(PathfinderMob mob, AnimatedNpc npc) {
        String role = npc.npcRoleTag();
        int roll = Math.floorMod(mob.getUUID().hashCode() >>> 7, 100);
        if (role.contains("guard") || role.contains("conductor")) return roll < 60 ? WalkStyle.PROUD : WalkStyle.NORMAL;
        if (role.contains("commuter")) return roll < 65 ? WalkStyle.BRISK : roll < 85 ? WalkStyle.WEARY : WalkStyle.NONCHALANT;
        return switch (npc.temperament()) {
            case LIVELY -> roll < 60 ? WalkStyle.JOLLY : roll < 80 ? WalkStyle.PROUD : WalkStyle.BRISK;
            case CALM -> roll < 40 ? WalkStyle.NONCHALANT : roll < 60 ? WalkStyle.DREAMY : WalkStyle.NORMAL;
            case SHY -> roll < 65 ? WalkStyle.SHY : WalkStyle.NORMAL;
            case GRUMPY -> roll < 45 ? WalkStyle.WEARY : roll < 75 ? WalkStyle.PROUD : WalkStyle.NONCHALANT;
            case DREAMY -> roll < 60 ? WalkStyle.DREAMY : WalkStyle.NONCHALANT;
            case RESTLESS -> roll < 55 ? WalkStyle.BRISK : roll < 75 ? WalkStyle.JOLLY : WalkStyle.NORMAL;
        };
    }

    private void applyAdditiveIdleLayer(T entity, NpcTemperament temp, int seedHash,
                                        float age, float limbSwingAmount, NpcAnimId anim) {
        if (anim == NpcAnimId.SLEEP_BED) {
            // Soft sleeping breath only
            float sleepBreath = Mth.sin(age * 0.055F + seedHash * 0.01F) * 0.28F;
            body.y += sleepBreath;
            return;
        }

        float phaseOff = (Math.floorMod(seedHash, 628)) * 0.01F;
        float breathRate = 0.072F * temp.tempo();
        float breath = Mth.sin(age * breathRate + phaseOff);
        float weightShift = Mth.sin(age * 0.024F * temp.tempo() + phaseOff * 1.7F);

        float calmScale = 1.0F - Math.min(1.0F, limbSwingAmount * 2.5F);
        body.y += breath * 0.24F * calmScale;
        head.y += breath * 0.20F * calmScale;
        rightArm.y += breath * 0.28F * calmScale;
        leftArm.y += breath * 0.28F * calmScale;
        rightArm.zRot += breath * 0.025F * calmScale;
        leftArm.zRot -= breath * 0.025F * calmScale;

        // Slow natural weight shift while standing
        if (!anim.isMomentPhase() && anim != NpcAnimId.SIT_BENCH && anim != NpcAnimId.SECT_MEDITATE && !anim.trainSeat()) {
            body.zRot += weightShift * 0.028F * calmScale;
            head.zRot -= weightShift * 0.020F * calmScale;
        }

        // The eyes, and a head that turns to a player who looks straight at them (§48).
        if (Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(entity) < 30 * 30) {
            Gaze gaze = Gaze.of(entity);
            gaze.update(entity, age, temp, anim, entity.yBodyRot + head.yRot * Mth.RAD_TO_DEG, head.xRot * Mth.RAD_TO_DEG);
            boolean mayTurn = !(entity instanceof EnemyAttackMob foe && foe.syncedAttackPhase() != EnemyAttackPhase.IDLE);
            float turn = mayTurn ? gaze.headTurn(entity.yBodyRot) * 0.85F : 0F;
            if (turn > 0.01F) {
                float rel = Mth.clamp(Mth.wrapDegrees(gaze.turnYaw() - entity.yBodyRot), -75F, 75F);
                head.yRot = Mth.lerp(turn, head.yRot, rel * Mth.DEG_TO_RAD);
                head.xRot = Mth.lerp(turn * 0.8F, head.xRot, gaze.turnPitch() * Mth.DEG_TO_RAD);
            }
        }
    }

    private void copySkins() {
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        jacket.copyFrom(body);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
        hat.copyFrom(head);
    }

    private void applyJoints() {
        Joints.apply(this, joints);
        Joints.lower(rightSleeve).xRot = Joints.lower(rightArm).xRot;
        Joints.lower(leftSleeve).xRot = Joints.lower(leftArm).xRot;
        Joints.lower(rightPants).xRot = Joints.lower(rightLeg).xRot;
        Joints.lower(leftPants).xRot = Joints.lower(leftLeg).xRot;
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack pose) {
        super.translateToHand(side, pose);
        Joints.rotateLower(side == HumanoidArm.LEFT ? leftArm : rightArm, pose);
    }
}
