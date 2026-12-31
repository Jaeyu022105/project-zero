package com.projectzero.client.manners;

import com.projectzero.client.anim.npc.NpcPose;
import com.projectzero.npc.anim.NpcAnimId;

import java.util.EnumMap;
import java.util.Map;

/**
 * Keyed poses for everyday gestures and small habits (§49), shared by townspeople and players. Keys are in ticks. A
 * clip only takes the body parts its keys set, so somebody can point with one arm while the other keeps swinging.
 *
 * <p>Arm angles come from {@code tools/anim/arm_reach.py}, which works out shoulder and elbow for a hand at a given
 * spot (the mouth, the back of the neck, the hip...). Both arms are written as the right arm; {@link P#l} mirrors.
 */
public final class HumanClips {
    private HumanClips() {}

    public static final int HEAD = 1, BODY = 2, RIGHT = 4, LEFT = 8, LEGS = 16, ALL = 31;

    /** One key: a pose at a tick. */
    static final class P {
        final float t;
        int parts;
        float hx, hy, hz, bx, by, bz, rx, ry, rz, re = 0.12F, lx, ly, lz, le = 0.12F, rl, ll, rk, lk, drop, rlz, llz;

        P(float t) { this.t = t; }

        P head(double x, double y, double z) { hx = (float) x; hy = (float) y; hz = (float) z; parts |= HEAD; return this; }
        P body(double x, double y, double z) { bx = (float) x; by = (float) y; bz = (float) z; parts |= BODY; return this; }
        P r(double x, double y, double z, double e) {
            rx = (float) x; ry = (float) y; rz = (float) z; re = (float) e; parts |= RIGHT; return this;
        }
        /** The left arm, written as if it were the right one. */
        P l(double x, double y, double z, double e) {
            lx = (float) x; ly = (float) -y; lz = (float) -z; le = (float) e; parts |= LEFT; return this;
        }
        P both(double x, double y, double z, double e) { return r(x, y, z, e).l(x, y, z, e); }
        P legs(double r, double l, double rKnee, double lKnee) {
            rl = (float) r; ll = (float) l; rk = (float) rKnee; lk = (float) lKnee; parts |= LEGS; return this;
        }
        P spread(double r, double l) { rlz = (float) r; llz = (float) -l; return this; }
        P drop(double px) { drop = (float) px; return this; }

        NpcPose pose() {
            return new NpcPose(hx, hy, hz, bx, by, bz, rx, ry, rz, lx, ly, lz, rl, 0F, rlz, ll, 0F, llz,
                    re, le, rk, lk, drop, 0F, 0F);
        }
    }

    /** Played past its end, a clip circles between {@code holdFrom} and {@code holdTo}, or stays on its last key. */
    public static final class Clip {
        final float[] at;
        final NpcPose[] poses;
        final float holdFrom, holdTo;
        public final int parts;
        public final float length;

        Clip(float holdFrom, float holdTo, P... keys) {
            this.holdFrom = holdFrom;
            this.holdTo = holdTo;
            at = new float[keys.length];
            poses = new NpcPose[keys.length];
            int all = 0;
            for (int i = 0; i < keys.length; i++) {
                at[i] = keys[i].t;
                poses[i] = keys[i].pose();
                all |= keys[i].parts;
            }
            parts = all;
            length = at[at.length - 1];
        }

        public NpcPose sample(float ticks) {
            float t = Math.max(0F, ticks);
            if (holdTo > holdFrom && t > holdTo) t = holdFrom + (t - holdFrom) % (holdTo - holdFrom);
            for (int i = 1; i < at.length; i++) {
                if (t <= at[i]) return NpcPose.lerp(poses[i - 1], poses[i], (t - at[i - 1]) / (at[i] - at[i - 1]));
            }
            return poses[poses.length - 1];
        }
    }

    private static P at(double t) { return new P((float) t); }
    private static Clip once(P... keys) { return new Clip(0F, 0F, keys); }
    private static Clip hold(double from, double to, P... keys) { return new Clip((float) from, (float) to, keys); }

    private static final Map<NpcAnimId, Clip> CLIPS = new EnumMap<>(NpcAnimId.class);

    public static Clip of(NpcAnimId anim) { return CLIPS.get(anim); }

    static {
        // Hand to the mouth, chest filling, then two hard blasts with the head pushed forward.
        CLIPS.put(NpcAnimId.GESTURE_WHISTLE, hold(12, 36,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.6, -0.2, 0.3, 0.9),
                at(7).head(-0.14, 0, 0).body(-0.08, 0, 0).r(-1.51, -0.05, 0.97, 1.36),
                at(12).head(-0.18, 0, 0).body(-0.10, 0, 0).r(-1.54, -0.05, 0.99, 1.38),
                at(15).head(0.12, 0, 0).body(0.07, 0, 0).r(-1.46, -0.05, 0.99, 1.42),
                at(21).head(0.10, 0, 0).body(0.06, 0, 0).r(-1.47, -0.05, 0.99, 1.41),
                at(24).head(-0.08, 0, 0).body(-0.05, 0, 0).r(-1.52, -0.05, 0.97, 1.37),
                at(27).head(0.13, 0, 0).body(0.08, 0, 0).r(-1.45, -0.05, 0.99, 1.43),
                at(36).head(-0.18, 0, 0).body(-0.10, 0, 0).r(-1.54, -0.05, 0.99, 1.38)));
        // Palm thrown out flat, a small push with it, then it stays there.
        CLIPS.put(NpcAnimId.GESTURE_HALT, hold(14, 54,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.7, -0.2, 0.2, 1.7),
                at(5).head(-0.05, 0, 0).body(-0.05, 0.10, 0).r(-1.25, -0.2, 0.2, 1.5),
                at(9).head(0.05, 0, 0).body(0.09, -0.20, 0).r(-1.62, -0.05, 0.12, 0.10),
                at(14).head(0.02, 0, 0).body(0.05, -0.14, 0).r(-1.54, -0.08, 0.13, 0.22),
                at(34).head(0.04, 0, 0.03).body(0.06, -0.15, 0).r(-1.57, -0.08, 0.13, 0.18),
                at(54).head(0.02, 0, 0).body(0.05, -0.14, 0).r(-1.54, -0.08, 0.13, 0.22)));
        CLIPS.put(NpcAnimId.GESTURE_POINT, hold(12, 40,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.5, -0.2, 0.2, 1.2),
                at(5).head(0, 0, 0).body(-0.03, 0.10, 0).r(-0.95, -0.2, 0.25, 1.5),
                at(9).head(0.03, 0, 0).body(0.07, -0.16, 0).r(-1.55, -0.05, 0.05, 0.03),
                at(12).head(0.02, 0, 0).body(0.05, -0.12, 0).r(-1.48, -0.05, 0.07, 0.10),
                at(26).head(-0.06, 0, 0).body(0.05, -0.12, 0).r(-1.52, -0.05, 0.07, 0.08),
                at(40).head(0.02, 0, 0).body(0.05, -0.12, 0).r(-1.48, -0.05, 0.07, 0.10)));
        CLIPS.put(NpcAnimId.GESTURE_BECKON, hold(8, 36,
                at(0).head(0, 0, 0).r(-0.4, -0.2, 0.2, 0.6),
                at(8).head(-0.06, 0, 0.05).r(-0.85, -0.21, 0.24, 0.75),
                at(15).head(-0.14, 0, 0.07).r(-0.70, -0.21, 0.31, 1.95),
                at(22).head(-0.06, 0, 0.05).r(-0.85, -0.21, 0.24, 0.80),
                at(29).head(-0.14, 0, 0.07).r(-0.70, -0.21, 0.31, 1.95),
                at(36).head(-0.06, 0, 0.05).r(-0.85, -0.21, 0.24, 0.75)));
        // An open hand held out for a ticket, with an impatient little lift now and then.
        CLIPS.put(NpcAnimId.GESTURE_ASK_PAPERS, hold(10, 60,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.3, -0.2, 0.1, 0.6),
                at(10).head(0.06, 0, 0).body(0.05, -0.08, 0).r(-0.80, -0.24, 0.05, 0.52),
                at(40).head(0.04, 0, 0.05).body(0.05, -0.08, 0).r(-0.78, -0.24, 0.05, 0.55),
                at(44).head(-0.04, 0, 0.05).body(0.05, -0.08, 0).r(-0.94, -0.24, 0.05, 0.60),
                at(49).head(0.06, 0, 0).body(0.05, -0.08, 0).r(-0.80, -0.24, 0.05, 0.52),
                at(60).head(0.06, 0, 0).body(0.05, -0.08, 0).r(-0.80, -0.24, 0.05, 0.52)));
        // Eyes down on the paper, along the lines, up at the face, down again.
        CLIPS.put(NpcAnimId.GESTURE_READ_PAPERS, hold(8, 68,
                at(0).head(0.1, 0, 0).body(0, 0, 0).both(-0.4, -0.4, 0.2, 0.9),
                at(8).head(0.46, 0.08, 0).body(0.08, 0, 0).both(-0.68, -0.54, 0.22, 1.18),
                at(22).head(0.48, -0.10, 0).body(0.08, 0, 0).both(-0.68, -0.54, 0.22, 1.20),
                at(28).head(0.46, 0.08, 0).body(0.08, 0, 0).both(-0.70, -0.54, 0.22, 1.18),
                at(40).head(0.50, -0.08, 0).body(0.08, 0, 0).both(-0.68, -0.54, 0.22, 1.20),
                at(46).head(-0.02, 0, 0.06).body(0.03, 0, 0).both(-0.62, -0.54, 0.22, 1.15),
                at(60).head(-0.02, 0, 0.08).body(0.03, 0, 0).both(-0.62, -0.54, 0.22, 1.15),
                at(68).head(0.46, 0.08, 0).body(0.08, 0, 0).both(-0.68, -0.54, 0.22, 1.18)));
        CLIPS.put(NpcAnimId.GESTURE_SALUTE, hold(9, 30,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.4, 0.2, 0.4, 0.8),
                at(6).head(-0.05, 0, 0).body(-0.05, 0, 0).r(-1.42, 0.84, 1.10, 1.26),
                at(9).head(-0.04, 0, 0).body(-0.04, 0, 0).r(-1.36, 0.84, 1.06, 1.19),
                at(30).head(-0.04, 0, 0).body(-0.04, 0, 0).r(-1.36, 0.84, 1.06, 1.19)));
        CLIPS.put(NpcAnimId.GESTURE_BOW, once(
                at(0).head(0, 0, 0).body(0, 0, 0).r(0, 0, 0, 0.12).l(0, 0, 0, 0.12),
                at(12).head(0.35, 0, 0).body(0.55, 0, 0).r(-0.61, -1.08, 0.59, 1.60).l(0.30, 0, 0.30, 0.2),
                at(24).head(0.38, 0, 0).body(0.58, 0, 0).r(-0.61, -1.08, 0.59, 1.60).l(0.34, 0, 0.32, 0.2),
                at(38).head(-0.05, 0, 0).body(-0.02, 0, 0).r(-0.3, -0.5, 0.3, 0.8).l(0.05, 0, 0.08, 0.15),
                at(44).head(0, 0, 0).body(0, 0, 0).r(0, 0, 0, 0.12).l(0, 0, 0, 0.12)));
        CLIPS.put(NpcAnimId.GESTURE_CLAP, hold(6, 26,
                at(0).head(0, 0, 0).both(-0.4, -0.4, 0.2, 0.9),
                at(6).head(-0.06, 0, 0.04).both(-0.95, -0.35, 0.30, 0.95),
                at(9).head(-0.02, 0, 0.04).both(-0.92, -0.80, 0.27, 0.97),
                at(13).head(-0.06, 0, 0).both(-0.95, -0.35, 0.30, 0.95),
                at(16).head(-0.02, 0, -0.04).both(-0.92, -0.80, 0.27, 0.97),
                at(20).head(-0.06, 0, -0.04).both(-0.95, -0.35, 0.30, 0.95),
                at(23).head(-0.02, 0, 0).both(-0.92, -0.80, 0.27, 0.97),
                at(26).head(-0.06, 0, 0.04).both(-0.95, -0.35, 0.30, 0.95)));
        // Chin in hand, elbow held by the other arm.
        CLIPS.put(NpcAnimId.GESTURE_THINK, hold(12, 72,
                at(0).head(0, 0, 0).body(0, 0, 0).both(-0.3, -0.3, 0.2, 0.6),
                at(12).head(0.12, 0.10, 0.10).body(0.03, 0.05, 0).r(-1.01, -0.63, 0.45, 1.74).l(-0.45, -1.05, -0.20, 0.95),
                at(34).head(-0.18, 0.22, 0.12).body(0, 0.06, 0).r(-1.06, -0.60, 0.45, 1.78).l(-0.45, -1.05, -0.20, 0.95),
                at(54).head(-0.12, -0.16, 0.04).body(0, 0.02, 0).r(-1.04, -0.60, 0.45, 1.76).l(-0.45, -1.05, -0.20, 0.95),
                at(72).head(0.12, 0.10, 0.10).body(0.03, 0.05, 0).r(-1.01, -0.63, 0.45, 1.74).l(-0.45, -1.05, -0.20, 0.95)));
        CLIPS.put(NpcAnimId.GESTURE_FACEPALM, hold(12, 40,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.4, 0, 0.3, 0.8),
                at(7).head(-0.12, 0, 0).body(-0.03, 0, 0).r(-1.95, 0.25, 0.75, 0.75),
                at(12).head(0.42, 0.05, 0.04).body(0.12, 0, 0).r(-1.72, 0.10, 0.90, 1.05),
                at(26).head(0.44, 0.18, 0.05).body(0.13, 0, 0).r(-1.72, 0.12, 0.90, 1.05),
                at(33).head(0.44, -0.12, 0.05).body(0.13, 0, 0).r(-1.72, 0.05, 0.90, 1.05),
                at(40).head(0.42, 0.05, 0.04).body(0.12, 0, 0).r(-1.72, 0.10, 0.90, 1.05)));
        CLIPS.put(NpcAnimId.GESTURE_CHEER, hold(8, 36,
                at(0).head(0, 0, 0).body(0.06, 0, 0).both(-0.6, 0, 0.3, 1.2).legs(0, 0, 0.25, 0.25).drop(0.8),
                at(8).head(-0.28, 0, 0).body(-0.10, 0, 0).both(-2.95, 0, 0.35, 0.10).legs(0, 0, 0, 0).drop(-0.8),
                at(15).head(-0.18, 0, 0.08).body(-0.04, 0, 0.04).both(-2.5, 0, 0.45, 0.85).legs(0, 0, 0.15, 0.15).drop(0.4),
                at(22).head(-0.28, 0, 0).body(-0.10, 0, 0).both(-2.95, 0, 0.35, 0.10).legs(0, 0, 0, 0).drop(-0.8),
                at(29).head(-0.18, 0, -0.08).body(-0.04, 0, -0.04).both(-2.5, 0, 0.45, 0.85).legs(0, 0, 0.15, 0.15).drop(0.4),
                at(36).head(-0.28, 0, 0).body(-0.10, 0, 0).both(-2.95, 0, 0.35, 0.10).legs(0, 0, 0, 0).drop(-0.8)));
        // Shoulders jump up to the ears, palms turn out, head drops to one side.
        CLIPS.put(NpcAnimId.GESTURE_SHRUG, once(
                at(0).head(0, 0, 0).both(-0.1, 0, 0.1, 0.3),
                at(7).head(0.02, 0.06, 0.20).both(-0.50, 0.35, 0.48, 1.35).drop(-0.9),
                at(20).head(0.04, 0.08, 0.24).both(-0.52, 0.38, 0.52, 1.30).drop(-0.8),
                at(28).head(0.04, 0, 0.06).both(-0.20, 0.10, 0.18, 0.55).drop(0.4),
                at(36).head(0, 0, 0).both(0, 0, 0.05, 0.12)));
        CLIPS.put(NpcAnimId.GESTURE_NOD, once(
                at(0).head(0, 0, 0), at(4).head(-0.10, 0, 0), at(10).head(0.32, 0, 0.02), at(16).head(-0.03, 0, 0),
                at(21).head(0.20, 0, 0.02), at(30).head(0, 0, 0)));
        CLIPS.put(NpcAnimId.GESTURE_SHAKE_HEAD, once(
                at(0).head(0, 0, 0), at(6).head(0.08, 0.38, 0.03), at(13).head(0.10, -0.40, -0.03),
                at(20).head(0.10, 0.30, 0.02), at(27).head(0.06, -0.18, 0), at(34).head(0, 0, 0)));
        CLIPS.put(NpcAnimId.GESTURE_WAVE, hold(8, 32,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.6, 0, 0.4, 0.8),
                at(8).head(-0.06, 0, 0.08).body(-0.02, 0, 0.02).r(-2.55, 0.20, 0.62, 0.55),
                at(14).head(-0.06, 0, 0.10).body(-0.02, 0, 0.02).r(-2.65, 0.20, 0.12, 0.70),
                at(20).head(-0.06, 0, 0.08).body(-0.02, 0, 0.02).r(-2.55, 0.20, 0.66, 0.55),
                at(26).head(-0.06, 0, 0.10).body(-0.02, 0, 0.02).r(-2.65, 0.20, 0.12, 0.70),
                at(32).head(-0.06, 0, 0.08).body(-0.02, 0, 0.02).r(-2.55, 0.20, 0.62, 0.55)));
        // Head thrown back, then doubled up with a hand on the belly, shoulders shaking.
        CLIPS.put(NpcAnimId.GESTURE_LAUGH, hold(10, 34,
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.1, -0.5, 0.1, 0.7),
                at(6).head(-0.40, 0, 0.05).body(-0.12, 0, 0).r(-0.09, -0.97, 0.2, 1.24),
                at(10).head(-0.30, 0.05, 0.05).body(-0.04, 0, 0).r(-0.09, -0.97, 0.2, 1.24).drop(0.4),
                at(13).head(-0.38, 0.05, 0.05).body(-0.10, 0, 0).r(-0.12, -0.97, 0.2, 1.24).drop(-0.3),
                at(16).head(-0.12, 0, 0.02).body(0.10, 0, 0).r(-0.09, -0.97, 0.2, 1.24).drop(0.5),
                at(19).head(0.12, 0, 0).body(0.26, 0, 0).r(-0.20, -0.97, 0.2, 1.24).drop(0),
                at(22).head(0.06, 0, 0).body(0.30, 0, 0).r(-0.24, -0.97, 0.2, 1.24).drop(0.6),
                at(25).head(0.12, 0, 0).body(0.24, 0, 0).r(-0.18, -0.97, 0.2, 1.24).drop(0),
                at(28).head(-0.06, 0, 0.03).body(0.12, 0, 0).r(-0.12, -0.97, 0.2, 1.24).drop(0.5),
                at(34).head(-0.30, 0.05, 0.05).body(-0.04, 0, 0).r(-0.09, -0.97, 0.2, 1.24).drop(0.4)));
        CLIPS.put(NpcAnimId.GESTURE_HANDS_ON_HIPS, hold(10, 80,
                at(0).head(0, 0, 0).body(0, 0, 0).both(0.2, -0.3, 0, 0.5),
                at(10).head(-0.06, 0, 0).body(-0.07, 0, 0).both(0.60, -0.91, 0.05, 1.11),
                at(45).head(-0.02, 0.10, 0.05).body(-0.05, 0.05, 0.03).both(0.62, -0.91, 0.07, 1.13),
                at(80).head(-0.06, 0, 0).body(-0.07, 0, 0).both(0.60, -0.91, 0.05, 1.11)));

        // ---- hands while talking ----
        // The edge of the hand marks each point.
        CLIPS.put(NpcAnimId.TALK_CHOP, once(
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.4, -0.2, 0.1, 0.8),
                at(7).head(-0.05, 0, 0).body(0, 0.05, 0).r(-0.95, -0.25, 0.12, 1.45),
                at(11).head(0.08, 0, 0).body(0.04, -0.03, 0).r(-0.72, -0.25, 0.10, 0.85),
                at(18).head(-0.04, 0.05, 0.03).body(0, 0.05, 0).r(-0.98, -0.05, 0.16, 1.45),
                at(22).head(0.08, 0.05, 0.03).body(0.04, -0.03, 0).r(-0.74, -0.05, 0.14, 0.85),
                at(30).head(-0.05, -0.05, 0).body(0, 0.05, 0).r(-0.98, 0.15, 0.20, 1.45),
                at(34).head(0.10, -0.05, 0).body(0.05, -0.03, 0).r(-0.72, 0.15, 0.18, 0.80),
                at(44).head(0, 0, 0).body(0, 0, 0).r(-0.2, 0, 0.08, 0.4)));
        CLIPS.put(NpcAnimId.TALK_HEART, once(
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.3, -0.5, 0.2, 0.8),
                at(9).head(0.10, 0, 0.08).body(0.05, 0, 0).r(-0.61, -1.08, 0.59, 1.60),
                at(28).head(0.04, 0, 0.10).body(0.03, 0, 0.02).r(-0.63, -1.08, 0.59, 1.58),
                at(37).head(-0.04, 0, 0.02).body(0, -0.05, 0).r(-0.72, 0, 0.30, 0.75),
                at(46).head(0, 0, 0).body(0, 0, 0).r(-0.1, 0, 0.06, 0.25)));
        // On the one hand, on the other.
        CLIPS.put(NpcAnimId.TALK_WEIGH, once(
                at(0).head(0, 0, 0).body(0, 0, 0).both(-0.3, 0, 0.1, 0.8),
                at(9).head(0.04, 0.14, 0.08).body(0, 0.08, 0.02).r(-0.90, 0.25, 0.25, 1.05).l(-0.42, 0.20, 0.18, 0.95),
                at(22).head(0.04, -0.14, -0.08).body(0, -0.08, -0.02).r(-0.42, 0.20, 0.18, 0.95).l(-0.90, 0.25, 0.25, 1.05),
                at(35).head(0, 0, 0.10).body(0, 0, 0).both(-0.62, 0.35, 0.38, 1.05).drop(-0.4),
                at(48).head(0, 0, 0).body(0, 0, 0).both(-0.1, 0, 0.06, 0.3)));
        // Counting the points off on the other hand.
        CLIPS.put(NpcAnimId.TALK_COUNT, once(
                at(0).head(0, 0, 0).body(0, 0, 0).both(-0.4, -0.3, 0.15, 0.9),
                at(8).head(0.22, -0.08, 0).body(0.04, 0, 0).r(-0.95, -0.55, 0.25, 1.35).l(-0.78, -0.70, 0.20, 1.05),
                at(12).head(0.26, -0.08, 0).body(0.04, 0, 0).r(-0.80, -0.70, 0.25, 1.05).l(-0.78, -0.70, 0.20, 1.05),
                at(18).head(0.00, 0, 0.04).body(0.02, 0, 0).r(-0.98, -0.50, 0.25, 1.40).l(-0.78, -0.70, 0.20, 1.05),
                at(23).head(0.24, -0.08, 0).body(0.04, 0, 0).r(-0.80, -0.70, 0.25, 1.05).l(-0.78, -0.70, 0.20, 1.05),
                at(30).head(-0.02, 0.05, 0.04).body(0.02, 0, 0).r(-0.98, -0.50, 0.25, 1.40).l(-0.78, -0.70, 0.20, 1.05),
                at(35).head(0.20, 0, 0).body(0.04, 0, 0).r(-0.80, -0.70, 0.25, 1.05).l(-0.78, -0.70, 0.20, 1.05),
                at(50).head(0, 0, 0).body(0, 0, 0).both(-0.1, 0, 0.06, 0.3)));
        CLIPS.put(NpcAnimId.TALK_WAVE_OFF, once(
                at(0).head(0, 0, 0).body(0, 0, 0).r(-0.3, -0.3, 0.1, 0.9),
                at(8).head(0.05, 0.12, 0).body(0, 0.06, 0).r(-0.75, -0.80, 0.25, 1.40),
                at(15).head(-0.05, -0.20, 0.05).body(0, -0.08, 0).r(-0.85, 0.55, 0.45, 0.50),
                at(22).head(0, -0.15, 0.05).body(0, -0.05, 0).r(-0.70, 0.45, 0.40, 0.65),
                at(40).head(0, 0, 0).body(0, 0, 0).r(-0.05, 0, 0.06, 0.2)));

        // ---- listening ----
        CLIPS.put(NpcAnimId.LISTEN_NOD, once(
                at(0).head(0, 0, 0), at(6).head(0.16, 0, 0.05), at(12).head(0.02, 0, 0.06), at(18).head(0.13, 0, 0.05),
                at(24).head(0.01, 0, 0.04), at(38).head(0, 0, 0)));
        CLIPS.put(NpcAnimId.LISTEN_TILT, once(
                at(0).head(0, 0, 0), at(9).head(0.03, 0.05, 0.22), at(36).head(0.05, 0.05, 0.24), at(48).head(0, 0, 0)));
        CLIPS.put(NpcAnimId.LISTEN_THINK, CLIPS.get(NpcAnimId.GESTURE_THINK));
    }

    // ------------------------------------------------------------------ small habits

    /** Something people do while nothing happens. Clients pick these on their own; nobody else needs to agree. */
    public enum Habit {
        // the head only
        TILT(once(at(0).head(0, 0, 0), at(10).head(0.02, 0.06, 0.20), at(38).head(0.03, 0.04, 0.22), at(50).head(0, 0, 0))),
        LOOK_ROUND(once(at(0).head(0, 0, 0), at(10).head(0.02, 0.62, 0.04), at(30).head(-0.04, 0.70, 0.04),
                at(44).head(0.04, -0.55, -0.03), at(64).head(0, -0.62, -0.03), at(78).head(0, 0, 0))),
        LOOK_UP(once(at(0).head(0, 0, 0), at(12).head(-0.42, 0.14, 0.05), at(40).head(-0.48, -0.10, 0.03), at(54).head(0, 0, 0))),
        LOOK_AT_FEET(once(at(0).head(0, 0, 0), at(9).head(0.50, 0.12, 0), at(30).head(0.52, -0.10, 0), at(42).head(0, 0, 0))),
        LOOSEN_NECK(once(at(0).head(0, 0, 0), at(9).head(0.10, 0, 0.24), at(18).head(0.32, 0, 0), at(27).head(0.10, 0, -0.24),
                at(36).head(-0.12, 0, 0), at(44).head(0, 0, 0))),
        // the weight
        LEAN_RIGHT(once(at(0).body(0, 0, 0).legs(0, 0, 0, 0),
                at(12).body(0, 0.06, 0.05).head(0, 0, -0.05).legs(0.02, -0.12, 0, 0.28).spread(-0.02, 0.10).drop(0.3),
                at(120).body(0, 0.06, 0.05).head(0, 0, -0.05).legs(0.02, -0.12, 0, 0.28).spread(-0.02, 0.10).drop(0.3),
                at(134).body(0, 0, 0).legs(0, 0, 0, 0))),
        LEAN_LEFT(once(at(0).body(0, 0, 0).legs(0, 0, 0, 0),
                at(12).body(0, -0.06, -0.05).head(0, 0, 0.05).legs(-0.12, 0.02, 0.28, 0).spread(0.10, -0.02).drop(0.3),
                at(120).body(0, -0.06, -0.05).head(0, 0, 0.05).legs(-0.12, 0.02, 0.28, 0).spread(0.10, -0.02).drop(0.3),
                at(134).body(0, 0, 0).legs(0, 0, 0, 0))),
        TAP_FOOT(once(at(0).legs(0, 0, 0, 0), at(6).legs(-0.24, 0, 0.10, 0), at(9).legs(-0.12, 0, 0.12, 0), at(12).legs(-0.24, 0, 0.10, 0),
                at(15).legs(-0.12, 0, 0.12, 0), at(18).legs(-0.24, 0, 0.10, 0), at(21).legs(-0.12, 0, 0.12, 0), at(24).legs(-0.24, 0, 0.10, 0),
                at(27).legs(-0.12, 0, 0.12, 0), at(36).legs(0, 0, 0, 0))),
        SCUFF_GROUND(once(at(0).head(0, 0, 0).legs(0, 0, 0, 0), at(9).head(0.40, 0.08, 0).legs(0.34, 0, 0.45, 0.04),
                at(15).head(0.44, 0.08, 0).legs(-0.42, 0, 0.12, 0.04), at(23).head(0.40, 0.08, 0).legs(0.28, 0, 0.42, 0.04),
                at(29).head(0.40, 0.08, 0).legs(-0.34, 0, 0.10, 0.04), at(42).head(0, 0, 0).legs(0, 0, 0, 0))),
        // one hand
        SCRATCH_HEAD(once(at(0).head(0, 0, 0).r(0, 0, 0.05, 0.12), at(10).head(0.10, 0.12, 0.16).r(-2.51, 0.90, 0.11, 1.16),
                at(15).head(0.10, 0.12, 0.17).r(-2.40, 0.80, 0.11, 1.28), at(20).head(0.10, 0.12, 0.16).r(-2.55, 0.92, 0.11, 1.12),
                at(25).head(0.10, 0.12, 0.17).r(-2.40, 0.80, 0.11, 1.28), at(30).head(0.10, 0.12, 0.16).r(-2.51, 0.90, 0.11, 1.16),
                at(44).head(0, 0, 0).r(0, 0, 0.05, 0.12))),
        RUB_NECK(once(at(0).head(0, 0, 0).l(0, 0, 0.05, 0.12), at(12).head(0.24, 0, -0.10).l(-2.75, 0.75, 0.10, 1.90),
                at(20).head(0.26, 0.10, -0.12).l(-2.65, 0.65, 0.10, 2.00), at(28).head(0.24, -0.05, -0.08).l(-2.80, 0.78, 0.10, 1.86),
                at(36).head(0.26, 0.08, -0.12).l(-2.65, 0.65, 0.10, 2.00), at(52).head(0, 0, 0).l(0, 0, 0.05, 0.12))),
        WIPE_BROW(once(at(0).head(0, 0, 0).r(0, 0, 0.05, 0.12), at(10).head(-0.08, 0.10, 0).r(-2.07, -0.05, 0.84, 0.95),
                at(20).head(-0.02, -0.14, 0).r(-2.05, 0.55, 0.90, 0.55), at(28).head(0, -0.05, 0).r(-1.0, 0.50, 0.55, 0.35),
                at(32).head(0, 0, 0).r(-0.8, 0.55, 0.60, 0.10), at(44).head(0, 0, 0).r(0, 0, 0.05, 0.12))),
        YAWN(once(at(0).head(0, 0, 0).body(0, 0, 0).r(0, 0, 0.05, 0.12), at(12).head(-0.16, 0, 0).body(-0.05, 0, 0).r(-1.60, -0.24, 0.88, 1.23),
                at(24).head(-0.40, 0, 0.05).body(-0.12, 0, 0).r(-1.92, -0.20, 0.80, 1.25).drop(-0.5),
                at(34).head(-0.34, 0, 0.04).body(-0.10, 0, 0).r(-1.86, -0.20, 0.82, 1.25).drop(-0.4),
                at(44).head(0.12, 0, 0).body(0.04, 0, 0).r(-0.9, -0.1, 0.4, 0.8).drop(0.4), at(56).head(0, 0, 0).body(0, 0, 0).r(0, 0, 0.05, 0.12))),
        HAND_ON_HIP(once(at(0).body(0, 0, 0).r(0, 0, 0.05, 0.12), at(12).body(-0.02, 0.05, 0.03).r(0.60, -0.91, 0.05, 1.11),
                at(110).body(-0.02, 0.05, 0.03).r(0.62, -0.91, 0.06, 1.13), at(124).body(0, 0, 0).r(0, 0, 0.05, 0.12))),
        FIX_COLLAR(once(at(0).head(0, 0, 0).r(0, 0, 0.05, 0.12), at(10).head(-0.14, 0.12, 0).r(-0.92, -0.72, 0.87, 1.98),
                at(16).head(-0.16, -0.10, 0).r(-0.98, -0.60, 0.87, 1.90), at(22).head(-0.14, 0.12, 0).r(-0.92, -0.74, 0.87, 1.98),
                at(36).head(0, 0, 0).r(0, 0, 0.05, 0.12))),
        LOOK_AT_NAILS(once(at(0).head(0, 0, 0).r(0, 0, 0.05, 0.12), at(12).head(0.30, 0.10, 0.06).r(-0.63, -0.54, 0.25, 1.21),
                at(26).head(0.32, 0.10, 0.10).r(-0.66, -0.40, 0.28, 1.26), at(42).head(0.30, 0.10, 0.06).r(-0.62, -0.58, 0.25, 1.20),
                at(56).head(0, 0, 0).r(0, 0, 0.05, 0.12))),
        // both hands
        SHRUG(once(at(0).head(0, 0, 0).both(0, 0, 0.05, 0.12), at(7).head(0.02, 0, 0.14).both(-0.20, 0.18, 0.28, 0.75).drop(-0.8),
                at(14).head(0.02, 0, 0.15).both(-0.21, 0.19, 0.30, 0.75).drop(-0.7), at(26).head(0, 0, 0).both(0, 0, 0.05, 0.12))),
        ROLL_SHOULDERS(once(at(0).body(0, 0, 0).both(0, 0, 0.05, 0.12), at(8).body(0.05, 0, 0).both(-0.28, 0, 0.16, 0.30).drop(-0.5),
                at(16).body(-0.08, 0, 0).both(0.10, 0, 0.26, 0.40).drop(-0.9), at(25).body(-0.10, 0, 0).both(0.34, 0, 0.18, 0.35).drop(0.2),
                at(38).body(0, 0, 0).both(0, 0, 0.05, 0.12))),
        DUST_OFF(once(at(0).head(0, 0, 0).both(0, 0, 0.05, 0.12), at(8).head(0.42, 0, 0).both(-0.45, -0.60, 0.15, 1.0),
                at(12).head(0.44, 0.05, 0).r(-0.10, -0.45, 0.10, 0.65).l(-0.55, -0.62, 0.15, 1.1),
                at(16).head(0.44, -0.05, 0).r(-0.55, -0.62, 0.15, 1.1).l(-0.10, -0.45, 0.10, 0.65),
                at(20).head(0.44, 0.05, 0).r(-0.10, -0.45, 0.10, 0.65).l(-0.55, -0.62, 0.15, 1.1),
                at(24).head(0.40, -0.05, 0).r(-0.55, -0.62, 0.15, 1.1).l(-0.10, -0.45, 0.10, 0.65),
                at(38).head(0, 0, 0).both(0, 0, 0.05, 0.12))),
        /** For the cold: rubs the hands, then blows on them. */
        RUB_HANDS(once(at(0).head(0, 0, 0).both(0, 0, 0.05, 0.12), at(9).head(0.14, 0, 0).both(-0.80, -0.81, 0.27, 0.97),
                at(12).head(0.14, 0, 0).r(-0.90, -0.80, 0.27, 0.90).l(-0.70, -0.80, 0.27, 1.05),
                at(15).head(0.14, 0, 0).r(-0.70, -0.80, 0.27, 1.05).l(-0.90, -0.80, 0.27, 0.90),
                at(18).head(0.14, 0, 0).r(-0.90, -0.80, 0.27, 0.90).l(-0.70, -0.80, 0.27, 1.05),
                at(21).head(0.14, 0, 0).r(-0.70, -0.80, 0.27, 1.05).l(-0.90, -0.80, 0.27, 0.90),
                at(24).head(0.14, 0, 0).r(-0.90, -0.80, 0.27, 0.90).l(-0.70, -0.80, 0.27, 1.05),
                at(32).head(0.30, 0, 0).both(-1.25, -0.62, 0.50, 1.50), at(48).head(0.32, 0, 0).both(-1.25, -0.62, 0.50, 1.50),
                at(62).head(0, 0, 0).both(0, 0, 0.05, 0.12))),
        /** For the rain: arms wrapped round the chest, shoulders up. */
        HUDDLE(once(at(0).head(0, 0, 0).body(0, 0, 0).both(0, 0, 0.05, 0.12),
                at(12).head(0.24, 0, 0).body(0.12, 0, 0).both(-0.57, -1.10, -0.30, 0.70).drop(-0.2),
                at(50).head(0.26, 0.12, 0).body(0.13, 0, 0).both(-0.58, -1.10, -0.30, 0.74).drop(-0.4),
                at(90).head(0.24, -0.10, 0).body(0.12, 0, 0).both(-0.57, -1.10, -0.30, 0.70).drop(-0.2),
                at(106).head(0, 0, 0).body(0, 0, 0).both(0, 0, 0.05, 0.12)));

        final Clip clip;

        Habit(Clip clip) { this.clip = clip; }

        /** Only the head and the legs: fine with something in the hands. */
        boolean handsFree() { return (clip.parts & (RIGHT | LEFT)) == 0; }
    }
}
