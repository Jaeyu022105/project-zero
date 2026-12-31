package com.projectzero.giants.titan;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The titan's body as both sides know it (DESIGN-DOCUMENT §36u): eight bones placed from a handful of numbers, the arms by
 * reaching for a point, and the boxes a climber holds on to. Lengths are model pixels in the tables and blocks everywhere
 * else. Body space: x to the titan's left, y up, z ahead, the hips at the origin. The model is made by tools/mobs/titan.py
 * with the same numbers.
 */
public final class TitanRig {
    private TitanRig() {}

    /** Blocks per model pixel: six times the usual size. */
    public static final float PX = 6F / 16F;
    public static final int TORSO = 0, HEAD = 1, UPPER_L = 2, FORE_L = 3, HAND_L = 4, UPPER_R = 5, FORE_R = 6, HAND_R = 7, BONES = 8;
    public static final String[] NAMES = {"torso", "head", "upper_l", "fore_l", "hand_l", "upper_r", "fore_r", "hand_r"};

    /** The numbers of a pose. Hands are the wrists' places in body space; flat 1 lays the palm on the ground. */
    public static final int YAW = 0, LEAN = 1, TWIST = 2, SWAY = 3, HEAD_YAW = 4, HEAD_PITCH = 5, LX = 6, LY = 7, LZ = 8, L_FLAT = 9, RX = 10, RY = 11, RZ = 12, R_FLAT = 13, SINK = 14, SIZE = 15;

    private static final float ARM = 26 * PX;
    private static final Vector3f NECK = px(0, 44, 5), SHOULDER = px(24, 38, 0);

    /** Boxes to climb on, six numbers each: x0 y0 z0 x1 y1 z1, y up from the bone's joint. */
    static final float[][][] BOXES = {
            {{-14, -6, -9, 14, 16, 9}, {-20, 14, -11, 20, 42, 10}, {-17, 40, -12, 17, 48, 4}},
            {{-9, -1, -8, 9, 19, 9}, {-7, -10, 5, 7, 2, 12}},
            arm(7.5F, 6.5F, -28, 7), arm(7F, 7F, -28, 3), {{-8, -7, -3.5F, 8, 1, 3.5F}, {-8, -16, -2.5F, 8, -6, 2.5F}},
            arm(7.5F, 6.5F, -28, 7), arm(7F, 7F, -28, 3), {{-8, -7, -3.5F, 8, 1, 3.5F}, {-8, -16, -2.5F, 8, -6, 2.5F}},
    };

    private static float[][] arm(float w, float d, float low, float high) { return new float[][]{{-w, low, -d, w, high, d}}; }

    /** The places that count: seal on the left shoulder, on the right one, on the nape, and the brow. Bone, then pixels. */
    static final float[][] SPOTS = {{TORSO, 13, 49, -4}, {TORSO, -13, 49, -4}, {TORSO, 0, 44, -13}, {HEAD, 0, 13, 10}};

    private static Vector3f px(float x, float y, float z) { return new Vector3f(x, y, z).mul(PX); }

    /** Where every bone is, in body space, for a pose. */
    public static Matrix4f[] solve(float[] p) {
        Matrix4f[] m = new Matrix4f[BONES];
        m[TORSO] = new Matrix4f().translate(0, p[SINK], 0).rotateY(p[TWIST]).rotateX(p[LEAN]).rotateZ(p[SWAY]);
        m[HEAD] = new Matrix4f(m[TORSO]).translate(NECK).rotateX(-p[LEAN] * 0.7F).rotateY(p[HEAD_YAW]).rotateX(p[HEAD_PITCH]);
        arm(m, 1, new Vector3f(p[LX], p[LY], p[LZ]), p[L_FLAT], UPPER_L);
        arm(m, -1, new Vector3f(p[RX], p[RY], p[RZ]), p[R_FLAT], UPPER_R);
        return m;
    }

    private static void arm(Matrix4f[] m, int side, Vector3f wrist, float flat, int first) {
        Vector3f from = m[TORSO].transformPosition(new Vector3f(SHOULDER).mul(side, 1, 1));
        Vector3f d = new Vector3f(wrist).sub(from);
        float far = Mth.clamp(d.length(), ARM * 0.5F, ARM * 1.985F);
        d.normalize();
        Vector3f pole = new Vector3f(side * 0.9F, 0.25F, -0.55F);
        pole.sub(new Vector3f(d).mul(pole.dot(d)));
        if (pole.lengthSquared() < 1e-4F) pole.set(side, 0, 0);
        pole.normalize();
        float half = far / 2, out = Mth.sqrt(Math.max(0, ARM * ARM - half * half));
        Vector3f elbow = new Vector3f(from).add(new Vector3f(d).mul(half)).add(new Vector3f(pole).mul(out));
        Vector3f end = new Vector3f(from).add(new Vector3f(d).mul(far));
        Vector3f front = new Vector3f(pole).negate();
        m[first] = bone(from, new Vector3f(from).sub(elbow), front);
        m[first + 1] = bone(elbow, new Vector3f(elbow).sub(end), front);
        Vector3f fore = new Vector3f(end).sub(elbow).normalize(), away = new Vector3f(end.x - from.x * 0.6F, 0, end.z);
        if (away.lengthSquared() < 0.01F) away.set(0, 0, 1);
        away.normalize();
        Vector3f fingers = fore.lerp(away, flat);
        Vector3f back = front.lerp(new Vector3f(0, 1, 0), flat);
        m[first + 2] = bone(end, fingers.negate(), back);
    }

    /** A bone at {@code at} whose length runs down against {@code up}, turned so that its front looks as near {@code front} as it can. */
    private static Matrix4f bone(Vector3f at, Vector3f up, Vector3f front) {
        Vector3f y = new Vector3f(up).normalize(), z = new Vector3f(front).sub(new Vector3f(y).mul(front.dot(y)));
        if (z.lengthSquared() < 1e-5F) z = Math.abs(y.y) < 0.9F ? new Vector3f(0, 1, 0).sub(new Vector3f(y).mul(y.y)) : new Vector3f(0, 0, 1).sub(new Vector3f(y).mul(y.z));
        z.normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Matrix4f(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, at.x, at.y, at.z, 1);
    }

    /** A point of a bone, given in pixels, in body space. */
    public static Vector3f at(Matrix4f[] bones, int bone, float x, float y, float z) { return bones[bone].transformPosition(px(x, y, z)); }

    static Vector3f spot(Matrix4f[] bones, int i) { return at(bones, (int) SPOTS[i][0], SPOTS[i][1], SPOTS[i][2], SPOTS[i][3]); }

    /** The nearest hold to a point: how far its surface is (negative inside), which way is out, and whose it is. */
    public record Hold(float distance, Vector3f out, int bone) {}

    public static Hold nearest(Matrix4f[] bones, Vector3f p) {
        float best = Float.MAX_VALUE;
        Vector3f out = new Vector3f(0, 1, 0);
        int whose = 0;
        for (int b = 0; b < BONES; b++) {
            Vector3f q = new Matrix4f(bones[b]).invertAffine().transformPosition(new Vector3f(p));
            for (float[] box : BOXES[b]) {
                float[] d = new float[3], sign = new float[3];
                for (int i = 0; i < 3; i++) {
                    float lo = box[i] * PX, hi = box[i + 3] * PX, c = q.get(i) - (lo + hi) / 2;
                    sign[i] = c < 0 ? -1 : 1;
                    d[i] = Math.abs(c) - (hi - lo) / 2;
                }
                float ox = Math.max(d[0], 0), oy = Math.max(d[1], 0), oz = Math.max(d[2], 0);
                float outside = Mth.sqrt(ox * ox + oy * oy + oz * oz), inside = Math.max(d[0], Math.max(d[1], d[2]));
                float dist = outside > 0 ? outside : inside;
                if (dist >= best) continue;
                best = dist;
                whose = b;
                Vector3f n = outside > 1e-5F ? new Vector3f(ox * sign[0], oy * sign[1], oz * sign[2]).div(outside)
                        : inside == d[1] ? new Vector3f(0, sign[1], 0) : inside == d[0] ? new Vector3f(sign[0], 0, 0) : new Vector3f(0, 0, sign[2]);
                out = bones[b].transformDirection(n);
            }
        }
        return new Hold(best, out, whose);
    }

    /** Slides a point onto the surface; returns what it then holds. */
    public static Hold settle(Matrix4f[] bones, Vector3f p) {
        Hold h = nearest(bones, p);
        for (int i = 0; i < 4 && Math.abs(h.distance) > 0.01F; i++) {
            p.sub(new Vector3f(h.out).mul(h.distance));
            Hold next = nearest(bones, p);
            h = new Hold(next.distance, Math.abs(next.distance) < 0.02F ? h.out : next.out, next.bone);
        }
        return h;
    }
}
