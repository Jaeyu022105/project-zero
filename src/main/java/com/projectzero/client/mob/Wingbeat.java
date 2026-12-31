package com.projectzero.client.mob;

import net.minecraft.util.Mth;

/**
 * The timing of one wing beat, shared by every dragon (DESIGN §48d). The drive down takes a little more than half of
 * the beat, spread wide and flat; the way back up is quicker and folded. The wrist breaks first, while the arm still
 * goes down, the elbow draws in as the arm rises, so half way up the wing makes an M, and at the top the hand is the
 * last to snap open.
 */
public final class Wingbeat {
    private Wingbeat() {}

    /** How much the beat lingers in the drive down: 0 would be an even swing. */
    private static final float LINGER = 0.25F;

    /** The even clock of the air (AeroState.phase) turned into the uneven one of a wing; sin rises on the way down. */
    public static float phase(float clock) {
        return clock - LINGER * Mth.sin(clock);
    }

    /** 0..1: how far the elbow is drawn in. */
    public static float elbow(float p) {
        return eased(-Mth.cos(p - 0.15F));
    }

    /** 0..1: how far the wrist is folded; starts before the elbow and opens after it. */
    public static float wrist(float p) {
        return eased((0.3F - Mth.cos(p - 0.2F)) / 1.3F);
    }

    private static float eased(float v) {
        v = Mth.clamp(v, 0F, 1F);
        return v * v * (3F - 2F * v) * 0.5F + v * 0.5F;
    }
}
