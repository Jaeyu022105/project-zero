package com.projectzero.client.anim;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * When each part of the body reaches each key of an attack pose (DESIGN-DOCUMENT.md §26a, "weight").
 *
 * <p>{@link PlayerPoses} says what an attack looks like; this says when. The keys are laid over the move's
 * real wind-up, active and recovery ticks, so the drawn strike lands on the ticks that hit. In order: a quick
 * gather, a pause at the top that keeps sinking deeper (never a dead freeze), a small dip the wrong way, a
 * strike that speeds up into the hit, the blade stuck where it landed, then a slow heave back up. The longer
 * the wind-up, the longer both pauses. Legs and hips run ahead of the arms, elbows and wrist behind them.
 *
 * <p>{@code tools/anim/pose_timing.py} is the same maths for previews. Change both together.
 */
public final class PoseTiming {
    private PoseTiming() {}

    /** Everything a renderer needs for one frame of a body animation. */
    public static final class Frame {
        public PlayerPoses.Key key;
        /** Main elbow, off elbow, knees. */
        public float[] joints;
        public float wrist;
        /** First-person place of the off-hand dagger in a double dagger move, else null. */
        public float @org.jetbrains.annotations.Nullable [] offHand;
        /** How far each part has left its normal movement for the pose. */
        public float arms, body, legs;
        /** Where the arms are on the pose's own 0..1 key times (whip rope beats). */
        public float poseTime;
        /** Extra whole-body turn in degrees for the spinning moves. */
        public float spin;
        /** 1 as a heavy blow lands, fading over a few ticks. */
        public float impact;
    }

    /** Which keys are the strike: first and last key of it, and the follow-through key the blade rests on. */
    private record Beats(int first, int last, int over) {}

    private static Beats beats(PlayerAnim anim, int keys) {
        return switch (anim) {
            case HEAVY_SPIN, BLADE_SPIN_CUT, DAGGER_SPIN, MACE_PIVOT_SWEEP, TWIN_WHIRL, TWIN_CYCLONE, BOX_BACKFIST,
                    DAGGER_SHADOWTURN, BLADE_CRESCENT_MOON, SPEAR_WHEEL, CHOP_AVALANCHE -> new Beats(2, 3, 3);
            case BLADE_CROSS_CUT, DAGGER_FLURRY -> new Beats(1, 3, 4);
            case RAPIER_DOUBLE, TWIN_FLURRY, KATANA_SWALLOW, RAPIER_TRIAD, SPEAR_RAIN -> new Beats(1, 3, 3);
            case ART_BOX, ART_RAPIER -> new Beats(1, 5, 5);
            case ART_DAGGER, ART_TWIN, ART_CHOP, ART_HEAVY -> new Beats(1, 4, 4);
            case ART_BLADE, ART_SPEAR -> new Beats(1, 3, 3);
            case PLUNGE_ATTACK -> new Beats(2, 2, 2);
            case KATANA_FLASH -> new Beats(2, 2, 3);
            default -> switch (keys) {
                case 1 -> new Beats(0, 0, 0);
                case 2 -> new Beats(1, 1, 1);
                case 3 -> new Beats(1, 1, 2);
                case 4, 5 -> new Beats(2, 2, 3);
                default -> new Beats(3, 3, 4);
            };
        };
    }

    /** A place in the key list: {@code f} of the way from key {@code seg} to the next (below 0 = pulled back past it). */
    private record Pos(int seg, float f) {}

    /** One attack's beats in ticks. */
    public static final class Timeline {
        final PlayerPoses.Key[] keys;
        final Beats beats;
        final boolean spins;
        final int turns;            // whole turns a spin makes
        final float spinShare;      // how much of the strike they take; the rest is the blow they end in
        final float heft;           // 0 dagger .. 1 greatsword slam
        final float sink;           // how much deeper the pause at the top goes, as a share of the strike
        final float total;
        final float gatherEnd, strikeStart, firstHit, lastHit, followEnd, plantEnd, heaveEnd;

        Timeline(PlayerAnim anim, PlayerPoses.Key[] keys, int windup, int active, int total) {
            this.keys = keys;
            this.beats = beats(anim, keys.length);
            this.spins = isSpin(anim);
            this.total = total;
            turns = anim.isArt() ? 2 : 1;
            spinShare = anim == PlayerAnim.ART_HEAVY ? 0.7F : anim == PlayerAnim.ART_TWIN ? 0.8F : 1F;
            heft = Mth.clamp((windup - 4F) / 8F, 0F, 1F);
            sink = 0.02F + 0.05F * heft;
            boolean single = beats.first == beats.last;
            strikeStart = windup - Math.min(windup * 0.45F, 1.4F + heft);
            gatherEnd = strikeStart * (0.62F - 0.17F * heft);
            lastHit = single ? windup + 0.4F : windup + active;
            firstHit = single ? lastHit
                    : strikeStart + (lastHit - strikeStart) * (spins && turns == 1 ? 0.3F : 1F / (beats.last - beats.first + 1));
            followEnd = lastHit + (beats.over > beats.last ? 1.2F + 0.8F * heft : 0F);
            float landed = Math.max(followEnd, windup + active);
            plantEnd = landed + Math.max(0F, total - landed) * (0.15F + 0.27F * heft);
            heaveEnd = plantEnd + (total - plantEnd) * 0.65F;
        }

        Pos at(float tick) {
            int hold = beats.first - 1;
            if (tick < strikeStart) return windUp(Math.max(0F, tick), hold);
            if (tick < lastHit) return strike(tick, hold);
            int end = keys.length - 1;
            if (tick < followEnd) return new Pos(beats.last, easeOut((tick - lastHit) / (followEnd - lastHit)));
            if (tick < plantEnd) {
                // Stuck where it landed: a short rebound, then a slow give toward the way out.
                float x = (tick - followEnd) / (plantEnd - followEnd);
                float f = -0.10F * heft * (float) Math.exp(-3F * x) * Mth.sin(x * Mth.TWO_PI * 1.5F);
                if (beats.over < end) f = Math.max(0F, f) + GIVE * x;
                else return beats.over == 0 ? new Pos(0, 0F) : new Pos(beats.over - 1, 1F - Math.abs(f));
                return new Pos(beats.over, f);
            }
            if (beats.over >= end) return end == 0 ? new Pos(0, 0F) : new Pos(end - 1, 1F);
            float x = Math.min(1F, (tick - plantEnd) / Math.max(0.01F, heaveEnd - plantEnd)) * (end - beats.over);
            int seg = Math.min(end - 1, beats.over + (int) x);
            float f = smooth(Math.min(1F, x - (seg - beats.over)));
            return new Pos(seg, seg == beats.over ? GIVE + (1F - GIVE) * f : f);
        }

        private Pos windUp(float tick, int hold) {
            if (hold < 0) return new Pos(0, 0F);
            if (hold == 0) return new Pos(0, -sink * tick / strikeStart);
            if (hold == 1) {
                if (tick < gatherEnd) return new Pos(0, easeOut(tick / gatherEnd));
                return new Pos(1, -sink * (tick - gatherEnd) / (strikeStart - gatherEnd));
            }
            // Leaps: coil low, keep sinking until the spring (the server jumps halfway), then up to the apex.
            float spring = strikeStart * 0.55F;
            if (tick < spring) {
                float x = tick / spring;
                return new Pos(0, x < 0.6F ? 0.8F * easeOut(x / 0.6F) : 0.8F + 0.2F * (x - 0.6F) / 0.4F);
            }
            return new Pos(1, smooth((tick - spring) / (strikeStart - spring)));
        }

        private Pos strike(float tick, int hold) {
            if (hold < 0) return new Pos(0, 0F);
            if (tick < firstHit) {
                float x = (tick - strikeStart) / (firstHit - strikeStart);
                float c = 1.1F * heft;                       // dips back first, then falls faster and faster
                float f = x * x * ((c + 1F) * x - c);
                float from = hold > 1 ? 0F : -sink;
                return new Pos(hold, from + (1F - from) * f);
            }
            float x = (tick - firstHit) / (lastHit - firstHit) * (beats.last - beats.first);
            int seg = Math.min(beats.last - 1, beats.first + (int) x);
            float f = Math.min(1F, x - (seg - beats.first));
            return new Pos(seg, spins ? f : smooth(f));
        }

        float weight(float tick) {
            float in = Mth.clamp(tick / Math.max(1F, gatherEnd * 0.7F), 0F, 1F);
            float fade = plantEnd + (total - plantEnd) * (beats.over < keys.length - 1 ? 0.4F : 0.1F);
            float out = Mth.clamp((total - tick) / Math.max(0.5F, total - fade), 0F, 1F);
            return smooth(Math.min(in, out));
        }

        /** One whole turn (two in an art) through the strike, carried a little too far and pulled back by heavy weapons. */
        float spin(float tick) {
            if (!spins || tick <= strikeStart) return 0F;
            if (tick < lastHit) {
                return 360F * turns * smooth(Math.min(1F, (tick - strikeStart) / ((lastHit - strikeStart) * spinShare)));
            }
            float x = Math.min(1F, (tick - lastHit) / 6F);
            return 14F * heft * Mth.sin(x * Mth.PI);
        }
    }

    private static final float GIVE = 0.10F;

    public static boolean isSpin(PlayerAnim anim) {
        return switch (anim) {
            case HEAVY_SPIN, BLADE_SPIN_CUT, DAGGER_SPIN, MACE_PIVOT_SWEEP, TWIN_WHIRL, TWIN_CYCLONE, BOX_BACKFIST,
                 DAGGER_SHADOWTURN, BLADE_CRESCENT_MOON, SPEAR_WHEEL, CHOP_AVALANCHE,
                 ART_TWIN, ART_SPEAR, ART_HEAVY -> true;
            default -> false;
        };
    }

    /** The body pose for this animation right now. */
    public static Frame frame(ClientSkillVisuals.Visual v, float partial) {
        PlayerAnim anim = PlayerAnim.byId(v.rgb);
        PlayerPoses.Key[] keys = PlayerPoses.keys(anim);
        Frame out = new Frame();
        float blendIn;
        if (v.windup <= 0) {
            float t = v.progress(partial);
            out.key = PlayerPoses.sample(keys, t);
            out.joints = PlayerPoses.sampleJoints(keys, t);
            out.wrist = PlayerPoses.sampleWrist(keys, t);
            out.arms = out.body = out.legs = PlayerPoses.weight(t, keys);
            out.poseTime = t;
            blendIn = t < keys[0].t() ? out.arms : 1F;
            if (isSpin(anim)) out.spin = 360F * smooth(Mth.clamp((t - 0.30F) / 0.32F, 0F, 1F)) % 360F;
        } else {
            if (v.timeline == null) v.timeline = new Timeline(anim, keys, v.windup, v.active, v.total);
            Timeline line = v.timeline;
            float tick = v.progress(partial) * v.total;
            float h = line.heft;
            float legTick = tick + 0.4F + 0.8F * h, bodyTick = tick + 0.2F + 0.5F * h;
            Pos arm = line.at(tick), torso = line.at(bodyTick), leg = line.at(legTick);
            Pos elbow = line.at(tick - 0.2F - 0.3F * h), hand = line.at(tick - 0.3F - 0.4F * h);
            PlayerPoses.Key a = PlayerPoses.between(keys, arm.seg, arm.f);
            PlayerPoses.Key b = PlayerPoses.between(keys, torso.seg, torso.f);
            PlayerPoses.Key l = PlayerPoses.between(keys, leg.seg, leg.f);
            out.key = new PlayerPoses.Key(a.t(), a.rx(), a.ry(), a.rz(), a.lx(), a.ly(), a.lz(), b.body(), b.lean(),
                    b.torsoPitch(), l.rightLeg(), l.leftLeg(), a.fp());
            float[] bend = PlayerPoses.jointsBetween(keys, elbow.seg, elbow.f);
            out.joints = new float[] {bend[0], bend[1], PlayerPoses.jointsBetween(keys, leg.seg, leg.f)[2]};
            out.wrist = PlayerPoses.wristBetween(keys, hand.seg, hand.f);
            out.offHand = MasteryPoses.offHand(anim, arm.seg, arm.f);
            out.arms = line.weight(tick);
            out.body = line.weight(bodyTick);
            out.legs = line.weight(legTick);
            out.poseTime = a.t();
            out.spin = line.spin(tick);
            if (tick > line.firstHit) out.impact = h * (float) Math.exp(-(tick - line.firstHit) / 3F) * out.arms;
            blendIn = tick < line.gatherEnd ? out.arms : 1F;
        }
        if (v.from != null && blendIn < 1F) carryOver(out, v.from);
        return out;
    }

    /** A chained move starts from wherever the last one left the body instead of snapping back to rest. */
    private static void carryOver(Frame to, Frame from) {
        float arms = from.arms * (1F - to.arms), body = from.body * (1F - to.body), legs = from.legs * (1F - to.legs);
        float wa = arms + to.arms, wb = body + to.body, wl = legs + to.legs;
        float fa = wa <= 1.0E-4F ? 0F : arms / wa, fb = wb <= 1.0E-4F ? 0F : body / wb, fl = wl <= 1.0E-4F ? 0F : legs / wl;
        PlayerPoses.Key a = to.key, b = from.key;
        float[] fp = new float[6];
        for (int i = 0; i < 6; i++) fp[i] = Mth.lerp(fa, a.fp()[i], b.fp()[i]);
        to.key = new PlayerPoses.Key(a.t(), Mth.lerp(fa, a.rx(), b.rx()), Mth.lerp(fa, a.ry(), b.ry()), Mth.lerp(fa, a.rz(), b.rz()),
                Mth.lerp(fa, a.lx(), b.lx()), Mth.lerp(fa, a.ly(), b.ly()), Mth.lerp(fa, a.lz(), b.lz()),
                Mth.lerp(fb, a.body(), b.body()), Mth.lerp(fb, a.lean(), b.lean()), Mth.lerp(fb, a.torsoPitch(), b.torsoPitch()),
                Mth.lerp(fl, a.rightLeg(), b.rightLeg()), Mth.lerp(fl, a.leftLeg(), b.leftLeg()), fp);
        to.joints = new float[] {Mth.lerp(fa, to.joints[0], from.joints[0]), Mth.lerp(fa, to.joints[1], from.joints[1]),
                Mth.lerp(fl, to.joints[2], from.joints[2])};
        to.wrist = Mth.lerp(fa, to.wrist, from.wrist);
        if (to.offHand != null && from.offHand != null) {
            for (int i = 0; i < 6; i++) to.offHand[i] = Mth.lerp(fa, to.offHand[i], from.offHand[i]);
        }
        to.arms = wa;
        to.body = wb;
        to.legs = wl;
    }

    /** How hard this attack works the body, 0 for light weapons and anything that isn't an attack. */
    public static float effort(ClientSkillVisuals.Visual v) {
        return v == null || v.windup <= 0 ? 0F : Mth.clamp((v.windup - 6F) / 6F, 0F, 1F);
    }

    /** A plunge hangs in its dive until the ground arrives, the way the server holds the hit back. */
    public static boolean hangsInAir(ClientSkillVisuals.Visual v) {
        if (v.windup <= 0 || PlayerAnim.byId(v.rgb) != PlayerAnim.PLUNGE_ATTACK || v.age >= v.windup) return false;
        net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
        Entity e = level == null ? null : level.getEntity(v.entityId);
        if (e == null) return false;
        boolean landed = e.onGround() || e.isInWater();
        if (landed && v.airTicks == 0) return false;          // started on the ground: runs like any other move
        if (landed || ++v.airTicks > PLUNGE_MAX_AIR_TICKS) {
            v.age = v.windup;
            v.hanging = false;
            return true;
        }
        v.hanging = v.age >= v.windup - 2;
        return v.hanging;
    }

    /** Same limit as MoveRunner's. */
    private static final int PLUNGE_MAX_AIR_TICKS = 80;

    private static float easeOut(float x) {
        return 1F - (1F - x) * (1F - x) * (1F - x);
    }

    private static float smooth(float x) {
        return x * x * (3F - 2F * x);
    }
}
