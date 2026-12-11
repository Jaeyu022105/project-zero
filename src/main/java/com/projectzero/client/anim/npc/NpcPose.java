package com.projectzero.client.anim.npc;

import net.minecraft.util.Mth;

/**
 * Full-body jointed humanoid pose snapshot for NPCs (all rotations in radians, body offset in pixels,
 * whole-body pitch/roll in degrees for sitting/lying/leaning perches). Interpolated via {@link #lerp}
 * across {@code NpcAnimRules.BLEND_TICKS} so transitions never snap.
 */
public record NpcPose(
        float headX, float headY, float headZ,
        float bodyX, float bodyY, float bodyZ,
        float rArmX, float rArmY, float rArmZ,
        float lArmX, float lArmY, float lArmZ,
        float rLegX, float rLegY, float rLegZ,
        float lLegX, float lLegY, float lLegZ,
        float rElbow, float lElbow, float rKnee, float lKnee,
        float bodyDropPx,
        float wholePitchDeg,
        float wholeRollDeg
) {
    public static final NpcPose ZERO = new NpcPose(
            0, 0, 0,
            0, 0, 0,
            0, 0, 0,
            0, 0, 0,
            0, 0, 0,
            0, 0, 0,
            0.12F, 0.12F, 0F, 0F,
            0F, 0F, 0F);

    public static NpcPose lerp(NpcPose a, NpcPose b, float t) {
        if (t <= 0F) return a;
        if (t >= 1F) return b;
        float e = t * t * (3F - 2F * t);
        return new NpcPose(
                Mth.lerp(e, a.headX, b.headX), Mth.lerp(e, a.headY, b.headY), Mth.lerp(e, a.headZ, b.headZ),
                Mth.lerp(e, a.bodyX, b.bodyX), Mth.lerp(e, a.bodyY, b.bodyY), Mth.lerp(e, a.bodyZ, b.bodyZ),
                Mth.lerp(e, a.rArmX, b.rArmX), Mth.lerp(e, a.rArmY, b.rArmY), Mth.lerp(e, a.rArmZ, b.rArmZ),
                Mth.lerp(e, a.lArmX, b.lArmX), Mth.lerp(e, a.lArmY, b.lArmY), Mth.lerp(e, a.lArmZ, b.lArmZ),
                Mth.lerp(e, a.rLegX, b.rLegX), Mth.lerp(e, a.rLegY, b.rLegY), Mth.lerp(e, a.rLegZ, b.rLegZ),
                Mth.lerp(e, a.lLegX, b.lLegX), Mth.lerp(e, a.lLegY, b.lLegY), Mth.lerp(e, a.lLegZ, b.lLegZ),
                Mth.lerp(e, a.rElbow, b.rElbow), Mth.lerp(e, a.lElbow, b.lElbow),
                Mth.lerp(e, a.rKnee, b.rKnee), Mth.lerp(e, a.lKnee, b.lKnee),
                Mth.lerp(e, a.bodyDropPx, b.bodyDropPx),
                Mth.lerp(e, a.wholePitchDeg, b.wholePitchDeg),
                Mth.lerp(e, a.wholeRollDeg, b.wholeRollDeg)
        );
    }

    public NpcPose withDropAndTilt(float dropPx, float pitchDeg, float rollDeg) {
        return new NpcPose(headX, headY, headZ, bodyX, bodyY, bodyZ,
                rArmX, rArmY, rArmZ, lArmX, lArmY, lArmZ,
                rLegX, rLegY, rLegZ, lLegX, lLegY, lLegZ,
                rElbow, lElbow, rKnee, lKnee,
                dropPx, pitchDeg, rollDeg);
    }
}
