package com.projectzero.client.mob;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Client-side springs for secondary motion (DESIGN-DOCUMENT §23e): tails, necks, manes, caps and tendrils
 * that lag behind the body when it turns, and bounce when it lands or stops. One state per entity, kept
 * here so mob classes need no extra fields. Models read {@link State#swing} (radians of sideways lag,
 * positive when the body turned left) and {@link State#sag} (vertical lag, positive after a drop).
 */
public final class SecondaryMotion {
    private SecondaryMotion() {}

    public static final class State {
        float lastAge = Float.NaN;
        float lastYaw;
        double lastVy;
        /** Sideways lag, radians. */
        public float swing;
        float swingVel;
        /** Vertical lag, roughly -1..1. */
        public float sag;
        float sagVel;
    }

    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    /**
     * Advances the springs to {@code ageInTicks} and returns the state. Stiffer springs settle faster; a
     * heavy tail wants stiffness ~0.10, damping ~0.82; a light mane ~0.18 and ~0.75.
     */
    public static State update(LivingEntity e, float ageInTicks, float stiffness, float damping) {
        State st = STATES.computeIfAbsent(e, k -> new State());
        if (Float.isNaN(st.lastAge) || ageInTicks < st.lastAge || ageInTicks - st.lastAge > 20F) {
            st.lastAge = ageInTicks;
            st.lastYaw = e.yBodyRot;
            st.lastVy = e.getDeltaMovement().y;
            return st;
        }
        float dt = ageInTicks - st.lastAge;
        if (dt <= 0F) return st;
        st.lastAge = ageInTicks;

        float turn = Mth.wrapDegrees(e.yBodyRot - st.lastYaw) * Mth.DEG_TO_RAD;
        st.lastYaw = e.yBodyRot;
        if (Math.abs(turn) > 1.2F) turn = 0F;           // teleports and snaps don't fling the tail
        double vy = e.getDeltaMovement().y;
        float jolt = (float) Mth.clamp(st.lastVy - vy, -1.0, 1.0);
        st.lastVy = vy;

        // The turn kicks the swing once; integrate the rest in whole-tick steps so frame rate doesn't matter.
        st.swingVel -= turn * 0.9F;
        st.sagVel += jolt * 0.8F;
        while (dt > 0F) {
            float h = Math.min(1F, dt);
            st.swingVel = (st.swingVel - st.swing * stiffness * h) * (float) Math.pow(damping, h);
            st.swing = Mth.clamp(st.swing + st.swingVel * h, -1.0F, 1.0F);
            st.sagVel = (st.sagVel - st.sag * stiffness * 1.4F * h) * (float) Math.pow(damping, h);
            st.sag = Mth.clamp(st.sag + st.sagVel * h, -1.0F, 1.0F);
            dt -= h;
        }
        return st;
    }
}
