package com.projectzero.client.manners;

import com.projectzero.manners.WalkStyle;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;

/**
 * Ways of walking (§48), laid over the plain walk of players and townspeople. The legs keep the pace of the ground;
 * a style changes what the rest of the body does with each step.
 */
public final class WalkStyles {
    private WalkStyles() {}

    /**
     * @param j     right elbow, left elbow, right knee, left knee
     * @param phase the stride: the right leg swings with its cosine, so feet are together where the sine is 1 or -1
     * @param move  0 standing .. 1 at full walking pace
     * @param w     how much of the style shows
     * @param arms  how much of it the arms show (less with something to hold)
     */
    public static void apply(PlayerModel<?> m, float[] j, WalkStyle style, float phase, float move, float age, float w, float arms) {
        float s = move * w, a = arms * w;
        if (style == WalkStyle.NORMAL || w <= 0.01F) return;
        float cos = Mth.cos(phase), sin = Mth.sin(phase);
        float roll = 0F, lift = 0F;
        // Nobody strolls in leaps: calmer walks take shorter steps.
        float step = Mth.lerp(s, 1F, switch (style) {
            case JOLLY -> 0.74F;
            case NONCHALANT -> 0.72F;
            case PROUD -> 0.72F;
            case SHY -> 0.62F;
            case WEARY -> 0.58F;
            case DREAMY -> 0.60F;
            case HURT -> 0.70F;
            default -> 0.92F;
        });
        m.rightLeg.xRot *= step;
        m.leftLeg.xRot *= step;
        switch (style) {
            case JOLLY -> {
                // Off the ground a little with every step, landing soft, rolling over the leg that carries.
                float spring = (float) Math.pow(Math.abs(sin), 0.7);
                lift = -s * (spring * 2.3F - 0.6F);
                float hop = -s * Math.max(0F, spring - 0.45F) * 2.2F;
                m.rightLeg.y += hop;
                m.leftLeg.y += hop;
                roll = sin * 0.10F * s;
                m.body.yRot += cos * 0.14F * s;
                m.head.zRot += -sin * 0.13F * s;
                m.head.xRot += -0.07F * s;
                m.rightArm.xRot += -cos * 0.42F * s * a;
                m.leftArm.xRot += cos * 0.42F * s * a;
                m.rightArm.zRot += (0.16F + 0.12F * spring) * s * a;
                m.leftArm.zRot -= (0.16F + 0.12F * spring) * s * a;
                j[0] += 0.40F * s * a;
                j[1] += 0.40F * s * a;
                j[2] += Math.max(0F, sin) * 0.45F * s;
                j[3] += Math.max(0F, -sin) * 0.45F * s;
            }
            case NONCHALANT -> {
                roll = sin * 0.035F * s;
                m.body.xRot += -0.07F * (0.4F * w + 0.6F * s);
                m.body.yRot += cos * 0.09F * s;
                m.head.xRot += -0.05F * w;
                m.head.zRot += 0.05F * w - sin * 0.03F * s;
                // one hand stays in the pocket, standing still too
                arm(m, j, true, 0.20F, -0.41F, 0.03F, 0.72F, a);
                m.leftArm.xRot = Mth.lerp(s * a, m.leftArm.xRot, cos * 0.30F + 0.05F);
                j[1] = Mth.lerp(s * a, j[1], 0.22F);
            }
            case PROUD -> {
                roll = sin * 0.05F * s;
                lift = -Math.abs(sin) * 0.5F * s;
                m.body.xRot += -0.09F * w;
                m.body.yRot += cos * 0.12F * s;
                m.head.xRot += -0.10F * w;
                m.rightArm.zRot += 0.17F * a;
                m.leftArm.zRot -= 0.17F * a;
                m.rightArm.xRot += (0.10F - cos * 0.10F * move) * a;
                m.leftArm.xRot += (0.10F + cos * 0.10F * move) * a;
                j[0] += 0.18F * a;
                j[1] += 0.18F * a;
                j[2] *= 1F - 0.25F * s;
                j[3] *= 1F - 0.25F * s;
            }
            case BRISK -> {
                m.body.xRot += 0.06F * s;
                m.body.yRot += cos * 0.06F * s;
                m.rightArm.xRot += (-cos * 0.22F - 0.12F) * s * a;
                m.leftArm.xRot += (cos * 0.22F - 0.12F) * s * a;
                j[0] = Mth.lerp(s * a, j[0], 1.05F);
                j[1] = Mth.lerp(s * a, j[1], 1.05F);
            }
            case SHY -> {
                m.body.xRot += 0.09F * w;
                m.head.xRot += 0.17F * w;
                m.head.yRot += Mth.sin(age * 0.045F) * 0.10F * w;
                // hands held together in front
                arm(m, j, true, -0.18F + sin * 0.03F * move, -0.95F, 0.05F, 0.80F, a);
                arm(m, j, false, -0.18F + sin * 0.03F * move, -0.95F, 0.05F, 0.80F, a);
            }
            case WEARY -> {
                lift = Math.abs(cos) * 0.8F * s;
                roll = sin * 0.06F * s;
                m.body.xRot += (0.17F + Math.abs(cos) * 0.03F * move) * w;
                m.head.xRot += (0.20F + Mth.cos(phase * 2F - 0.8F) * 0.05F * move) * w;
                m.head.zRot += sin * 0.05F * s;
                m.rightArm.xRot = Mth.lerp(a, m.rightArm.xRot, -0.22F - cos * 0.18F * move);
                m.leftArm.xRot = Mth.lerp(a, m.leftArm.xRot, -0.22F + cos * 0.18F * move);
                j[0] = Mth.lerp(a, j[0], 0.10F);
                j[1] = Mth.lerp(a, j[1], 0.10F);
                j[2] += 0.14F * s;
                j[3] += 0.14F * s;
            }
            case DREAMY -> {
                roll = sin * 0.04F * s;
                m.body.xRot += -0.04F * w;
                m.head.xRot += (-0.12F + Mth.sin(age * 0.021F) * 0.14F) * w;
                m.head.yRot += Mth.sin(age * 0.033F) * 0.30F * w;
                m.head.zRot += Mth.sin(age * 0.027F + 1F) * 0.08F * w;
                // hands clasped behind the back
                arm(m, j, true, 0.45F, 0.62F, -0.24F, 0.55F, a);
                arm(m, j, false, 0.45F, 0.62F, -0.24F, 0.55F, a);
            }
            case HURT -> {
                float down = Math.max(0F, cos);       // the bad left leg carries
                lift = down * 1.2F * s;
                roll = -down * 0.10F * s;
                m.body.xRot += (0.16F + down * 0.06F * move) * w;
                m.head.xRot += 0.10F * w;
                m.leftLeg.xRot *= 1F - 0.40F * w;
                j[3] = Mth.lerp(w, j[3], 0.12F);
                arm(m, j, false, -0.13F, -0.96F, 0.07F, 1.02F, a);
            }
            default -> { }
        }
        // With the legs apart the hips come down, so the feet stay on the ground.
        lift += (12F - Math.max(reach(m.rightLeg.xRot, j[2]), reach(m.leftLeg.xRot, j[3]))) * 0.85F * s;
        lean(m, roll);
        m.head.y += lift;
        m.body.y += lift;
        m.rightArm.y += lift;
        m.leftArm.y += lift;
    }

    /** How far below the hip a foot is, in pixels. */
    private static float reach(float hip, float knee) { return 6F * Mth.cos(hip) + 6F * Mth.cos(hip + knee); }

    /** An arm held in place; angles as for the right one. */
    private static void arm(PlayerModel<?> m, float[] j, boolean right, float x, float y, float z, float elbow, float w) {
        var part = right ? m.rightArm : m.leftArm;
        float side = right ? 1F : -1F;
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y * side);
        part.zRot = Mth.lerp(w, part.zRot, z * side);
        j[right ? 0 : 1] = Mth.lerp(w, j[right ? 0 : 1], elbow);
    }

    /** Leans the torso sideways and lets the shoulders go with it. */
    private static void lean(PlayerModel<?> m, float roll) {
        m.body.zRot += roll;
        float s = Mth.sin(roll) * 5F;
        m.rightArm.y -= s;
        m.leftArm.y += s;
    }
}
