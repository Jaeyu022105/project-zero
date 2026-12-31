package com.projectzero.client.manners;

import com.projectzero.manners.Gesture;
import com.projectzero.manners.WalkStyle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Your own gestures and walk as you see them from your own eyes (§47). */
public final class FirstPersonManners {
    private FirstPersonManners() {}

    /** The gesture you are making, or null. */
    public static PlayerManners.@Nullable Doing doing(LocalPlayer p, float age) { return PlayerManners.doing(p, age); }

    /**
     * Where the fist is for a gesture, in the layout of {@code PlayerAnimEvents.FIST_REST} (x, y, z, yaw in, pitch
     * forward, roll) for the right hand, or null if that hand has no part in it.
     */
    public static float @Nullable [] fist(Gesture g, boolean right, float t) {
        float s = Mth.sin(t * 0.55F);
        return switch (g) {
            case WAVE -> right ? tipped(0.36F + 0.07F * s, 0.02F, -0.80F, 10F, 16F * s) : null;
            case SHRUG -> q(0.44F, -0.24F + 0.05F * bump(t, 36), -0.76F, -32F, 62F, 70F);
            case POINT -> right ? q(0.12F, -0.10F, -1.0F + 0.10F * settle(t), 6F, 76F, 0F) : null;
            case HALT -> right ? q(0.12F, -0.02F, -1.0F + 0.14F * settle(t), 2F, 22F, 0F) : null;
            case BECKON -> right ? q(0.24F, -0.08F, -0.80F, 8F, 34F + 26F * s, 90F) : null;
            case SALUTE -> right ? q(0.20F, 0.16F, -0.56F, 68F, 62F, -40F) : null;
            case CLAP -> q(0.06F + 0.10F * Math.abs(Mth.sin(t * 0.5F)), -0.16F, -0.74F, 32F, 42F, 30F);
            case CHEER -> q(0.36F, 0.10F + 0.09F * Mth.sin(t * 0.7F), -0.80F, 0F, 12F, 0F);
            case THINK -> right ? q(0.10F, -0.26F, -0.52F, 26F, 22F, 0F) : q(0.12F, -0.46F, -0.56F, 62F, 80F, 0F);
            case FACEPALM -> right ? q(0.10F, -0.02F, -0.44F, 26F, 16F, 0F) : null;
            case WHISTLE -> right ? q(0.07F, -0.22F, -0.46F, 34F, 26F, 0F) : null;
            case LAUGH -> right ? q(0.16F, -0.42F + 0.02F * Mth.sin(t * 0.9F), -0.56F, 58F, 76F, 0F) : null;
            case TALK_OPEN_HAND, ASK_PAPERS -> right ? q(0.30F, -0.22F + 0.02F * s, -0.82F, -10F, 62F, 70F) : null;
            case TALK_CHOP -> right ? q(0.20F, -0.20F + 0.08F * s, -0.80F, 6F, 56F + 12F * s, 40F) : null;
            case TALK_HEART -> right ? q(0.10F, -0.36F, -0.52F, 48F, 52F, 0F) : null;
            case TALK_WEIGH -> q(0.32F, -0.24F + (right ? 0.06F : -0.06F) * Mth.sin(t * 0.3F), -0.80F, -8F, 62F, 70F);
            case TALK_COUNT -> right ? q(0.18F, -0.16F + 0.02F * s, -0.76F, 14F, 28F, 0F) : q(0.16F, -0.26F, -0.72F, 30F, 54F, 60F);
            case TALK_WAVE_OFF -> right ? tipped(0.26F + 0.12F * s, -0.10F, -0.80F, 26F, 26F * s) : null;
            default -> null;
        };
    }

    private static float[] q(float x, float y, float z, float yaw, float pitch, float roll) {
        return new float[]{x, y, z, yaw, pitch, roll};
    }

    /** An upright hand leaning out sideways by {@code side} degrees. */
    private static float[] tipped(float x, float y, float z, float forward, float side) {
        float lean = (float) Math.sqrt(forward * forward + side * side);
        float way = (float) Math.toDegrees(Math.atan2(-side, forward));
        return q(x, y, z, way, lean, -way);
    }

    private static float bump(float t, float len) { return Mth.sin(Mth.clamp(t / len, 0F, 1F) * Mth.PI); }

    /** 1 at the start, gone after a few ticks: the last bit of a thrust. */
    private static float settle(float t) {
        float k = 1F - Mth.clamp(t / 9F, 0F, 1F);
        return k * k;
    }

    /** What your walk adds to one hand: {x, y, z, pitch, roll}, for the stride {@code phase} and how fast you go. */
    public static float[] walk(LocalPlayer p, float phase, float speed, float i) {
        WalkStyle style = p.getHealth() <= p.getMaxHealth() * 0.25F ? WalkStyle.HURT : PlayerManners.walk(p);
        float step = Math.abs(Mth.cos(phase)), sway = Mth.sin(phase);
        float[] r = switch (style) {
            case JOLLY -> new float[]{sway * 0.045F, step * 0.075F, i * sway * 0.07F, i * sway * 7F, sway * 6F};
            case NONCHALANT -> i > 0 ? new float[]{0.01F, -0.05F, 0.02F, -4F, 3F} : new float[]{sway * 0.012F, -0.02F, 0F, 0F, sway * 2F};
            case PROUD -> new float[]{i * 0.045F, 0.012F, 0F, i * sway * 3F, i * -4F};
            case BRISK -> new float[]{0F, 0.03F, i * sway * 0.035F, i * sway * 5F, 0F};
            case SHY -> new float[]{i * -0.10F, -0.015F, 0.05F, 0F, i * 6F};
            case WEARY -> new float[]{sway * 0.02F, -0.06F - step * 0.02F, 0F, i * sway * -3F, sway * 3F};
            case DREAMY -> new float[]{sway * 0.02F, -0.09F, 0.04F, 0F, 0F};
            case HURT -> new float[]{i > 0 ? 0F : 0.12F, -0.04F - Math.max(0F, sway) * 0.05F, 0F, 0F, Math.max(0F, sway) * 5F};
            default -> new float[5];
        };
        for (int n = 0; n < 5; n++) r[n] *= speed;
        return r;
    }
}
