package com.projectzero.client.wave;

import com.projectzero.shrine.mob.AuriethEntity;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.Map;

/** What the great creatures of the shrines (DESIGN-DOCUMENT §28) move that no other model has: a whale's slow stroke, Aurieth's third wings and her two stone hands. */
final class GrandPoses {
    private GrandPoses() {}

    private static float ease(float t) {
        t = Mth.clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    static <T extends Mob & WaveAnimated> void pose(String id, Map<String, ModelPart> parts, T e, int act, float at, float age) {
        if (id.startsWith("lanternwhale")) whale(parts, act, at, age * (id.endsWith("calf") ? 1.7F : 1F));
        else if (id.equals("aurieth")) aurieth(parts, e, act, at, age);
    }

    /** Flukes beat up and down, never sideways, and every joint a little after the one before it. */
    private static void whale(Map<String, ModelPart> parts, int act, float at, float age) {
        float beat = age * 0.075F;
        ModelPart body = parts.get("body");
        if (body != null) {
            body.xRot += Mth.sin(beat + 0.6F) * 0.035F;
            body.zRot += Mth.sin(age * 0.021F) * 0.05F;
        }
        for (int i = 1; parts.containsKey("seg" + i); i++) parts.get("seg" + i).xRot += Mth.sin(beat - i * 0.62F) * (0.045F + i * 0.03F);
        for (int i = 1; parts.containsKey("tail" + i); i++) parts.get("tail" + i).xRot += Mth.sin(beat - 2.6F - i * 0.5F) * 0.30F;
        ModelPart l = parts.get("wing_l"), r = parts.get("wing_r");
        float row = Mth.sin(beat * 0.8F);
        if (l != null) { l.zRot += row * 0.26F; l.yRot += Mth.cos(beat * 0.8F) * 0.16F; }
        if (r != null) { r.zRot -= row * 0.26F; r.yRot -= Mth.cos(beat * 0.8F) * 0.16F; }
        ModelPart jaw = parts.get("jaw");
        if (jaw != null && act == WaveAnimated.ACT_ALERT) jaw.xRot += 0.22F * ease(at / 14F) * (1F - ease((at - 55F) / 20F));    // the song
    }

    private static void aurieth(Map<String, ModelPart> parts, Mob e, int act, float at, float age) {
        ModelPart l = parts.get("wing_l"), r = parts.get("wing_r"), l3 = parts.get("wing_l3"), r3 = parts.get("wing_r3");
        if (l != null && l3 != null) {
            float d = l.zRot - l.getInitialPose().zRot, y = l.yRot - l.getInitialPose().yRot, lag = Mth.sin(age * 0.06F) * 0.05F;
            l3.zRot += d * 0.45F + lag;
            l3.yRot += y * 0.7F;
        }
        if (r != null && r3 != null) {
            float d = r.zRot - r.getInitialPose().zRot, y = r.yRot - r.getInitialPose().yRot, lag = Mth.sin(age * 0.06F) * 0.05F;
            r3.zRot += d * 0.45F - lag;
            r3.yRot += y * 0.7F;
        }
        ModelPart halo = parts.get("halo");
        if (halo != null) halo.zRot += age * 0.01F;
        ModelPart hl = parts.get("f2_grasp_l"), hr = parts.get("f2_grasp_r");
        if (hl == null || hr == null) return;
        if (e instanceof AuriethEntity a) {
            if (a.brokenHand(false)) hl.visible = false;
            if (a.brokenHand(true)) hr.visible = false;
        }
        float drift = Mth.sin(age * 0.05F);
        hl.y += drift * 1.2F;
        hr.y -= drift * 1.2F;
        if (act != WaveAnimated.ACT_COIL && act != WaveAnimated.ACT_STRIKE && act != WaveAnimated.ACT_RECOVER) return;
        String style = ((WaveAnimated) e).waveAttackStyle();
        float up = act == WaveAnimated.ACT_COIL ? ease(at / 16F) : act == WaveAnimated.ACT_STRIKE ? 1F - ease(at / 3F) : 0F;
        float down = act == WaveAnimated.ACT_STRIKE ? ease(at / 3F) : act == WaveAnimated.ACT_RECOVER ? 1F - ease(at / 22F) : 0F;
        switch (style) {
            case "slam" -> {                                               // the sword goes up behind her shoulder and comes down on the steps
                hr.y += -16F * up + 5F * down;
                hr.z += 8F * up - 13F * down;
                hr.xRot += -0.95F * up + 1.25F * down;
                hl.y += -4F * up;
            }
            case "haul" -> {                                               // round from the side, flat over the stair
                hr.yRot += -1.25F * up + 1.35F * down;
                hr.z += 6F * up - 12F * down;
                hr.x += -5F * up + 11F * down;
                hr.xRot += 0.5F * Math.max(up, down);
            }
            case "snap" -> {                                               // both hands close on one place
                float side = Math.signum(hl.x);
                hl.x += side * (6F * up - 7F * down);
                hr.x -= side * (6F * up - 7F * down);
                hl.z -= 13F * down;
                hr.z -= 13F * down;
                hl.yRot += side * 0.7F * down;
                hr.yRot -= side * 0.7F * down;
            }
            default -> { }
        }
    }
}
