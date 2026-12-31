package com.projectzero.client.lords;

import com.projectzero.lords.NeedlequeenEntity;
import com.projectzero.lords.NinelampEntity;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * What the shared animator does not know about the biome lords (DESIGN-DOCUMENT §22j): wings of three bones that are
 * modelled spread and fold on the ground, a wyvern that walks on its wing wrists, nine tails with lanterns, a beast
 * hanging on a wall, and the blows only they have.
 */
public final class LordPose {
    private static final Set<String> LORDS = Set.of("dawnantler", "goldhide", "needlequeen", "ninelamp", "stormroc", "rime_jarl", "vyre");
    /** Lanterns go out from the outer tails inward. */
    private static final int[] GOES_OUT = {1, 9, 2, 8, 3, 7, 4, 6, 5};

    private final Map<String, ModelPart> parts;
    private final ModelPart root;
    private final boolean wyvern;
    /** How far each one's wings are open (0 to 1), how far it is up a wall, and when that was last looked at. */
    private final Map<Mob, float[]> eased = new WeakHashMap<>();

    private LordPose(String id, ModelPart root, Map<String, ModelPart> parts) {
        this.root = root;
        this.parts = parts;
        this.wyvern = id.equals("vyre");
    }

    public static @Nullable LordPose of(String id, ModelPart root, Map<String, ModelPart> parts) {
        return LORDS.contains(id) ? new LordPose(id, root, parts) : null;
    }

    public boolean winged() { return parts.containsKey("wing_l_b"); }

    private static float ease(float t) {
        t = Mth.clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private float[] state(Mob e, float age) {
        float[] s = eased.computeIfAbsent(e, x -> new float[]{0F, 0F, age});
        return s;
    }

    /** Arms that are wings: folded and walked on, or open and beating. */
    public <T extends Mob & WaveAnimated> void wings(T e, int act, float at, float age, float w, float amt, boolean air, float flapRate, float flapAmp) {
        float[] s = state(e, age);
        float dt = Mth.clamp(age - s[2], 0F, 5F);
        s[2] = age;
        String style = e.waveAttackStyle();
        boolean striking = act == WaveAnimated.ACT_COIL || act == WaveAnimated.ACT_STRIKE || act == WaveAnimated.ACT_RECOVER;
        boolean blow = striking && (style.equals("gust") || style.equals("wingslam"));
        float want = air || blow && act != WaveAnimated.ACT_RECOVER || act == WaveAnimated.ACT_SPECIAL ? 1F : act == WaveAnimated.ACT_ALERT || striking && style.equals("call") ? 0.55F : 0F;
        s[0] += (want - s[0]) * Math.min(1F, dt * 0.16F);
        float open = ease(s[0]), shut = 1F - open;
        float beat = air ? age * flapRate : age * 0.05F, amp = air ? flapAmp : 0.04F;
        // a blow of the wings: up and back while it winds up, then forward and down
        float up = 0F, down = 0F;
        if (blow) {
            float coil = act == WaveAnimated.ACT_COIL ? ease(at / 10F) : 1F, rel = act == WaveAnimated.ACT_STRIKE ? ease(at / 4F) : act == WaveAnimated.ACT_RECOVER ? 1F : 0F;
            float back = act == WaveAnimated.ACT_RECOVER ? 1F - ease(at / 12F) : 1F;
            up = coil * (1F - rel) * back;
            down = rel * back;
        }
        for (int side = -1; side <= 1; side += 2) {
            String n = side > 0 ? "wing_l" : "wing_r";
            ModelPart a = parts.get(n), b = parts.get(n + "_b"), c = parts.get(n + "_c");
            if (a == null || b == null || c == null) continue;
            float f0 = Mth.sin(beat) * amp, f1 = Mth.sin(beat - 0.9F) * amp, f2 = Mth.sin(beat - 1.7F) * amp;
            a.zRot -= side * open * (0.15F + f0);
            b.zRot -= side * open * f1 * 0.7F;
            c.zRot -= side * open * f2 * 0.8F;
            a.zRot -= side * (0.75F * up - 0.75F * down);
            a.yRot += side * (-0.35F * up + 0.75F * down);
            b.zRot -= side * (0.25F * up - 0.45F * down);
            c.zRot += side * (0.45F * up + 0.15F * down);
            if (wyvern) {
                // the wrist is a forefoot: upper arm forward and down, forearm to the ground, the hand folded away behind
                float swing = side * Mth.cos(w) * 0.42F * amt, lift = Math.max(0F, side * Mth.sin(w)) * 0.22F * amt;
                a.yRot += side * shut * (0.42F + side * swing);
                a.zRot += side * shut * (0.52F - lift);
                b.zRot += side * shut * (0.86F + lift * 0.5F);
                b.yRot += side * shut * -0.20F;
                c.zRot -= side * shut * 2.62F;
                c.yRot += side * shut * -0.25F;
            } else {
                a.zRot += side * shut * 1.32F;
                a.yRot += side * shut * -0.30F;
                b.zRot -= side * shut * 2.70F;
                c.zRot += side * shut * 2.62F;
            }
        }
        if (air) {
            for (String leg : new String[]{"leg_l", "leg_r"}) if (parts.get(leg) != null) parts.get(leg).xRot += 0.95F * open;
            ModelPart body = parts.get("body"), neck = parts.get("neck");
            float climb = Mth.clamp((float) (e.getY() - e.yo) * 0.9F, -0.85F, 0.45F);
            if (body != null) body.xRot -= climb;
            if (neck != null) neck.xRot += climb * 0.7F;
        }
    }

    /** Blows of their own, lanterns, walls. After the shared attacks. */
    public <T extends Mob & WaveAnimated> void own(T e, int act, float at, float age) {
        if (e instanceof NinelampEntity fox) {
            int out = 9 - fox.lamps();
            for (int i = 0; i < GOES_OUT.length; i++) {
                ModelPart lamp = parts.get("lamp" + GOES_OUT[i]);
                if (lamp != null) lamp.visible = i >= out;
                ModelPart tail = parts.get("fan" + GOES_OUT[i]);
                if (tail != null && i < out) tail.xRot += 0.28F;                    // a tail without its light hangs lower
            }
        }
        if (e instanceof NeedlequeenEntity queen) {
            float[] s = state(e, age);
            float dt = Mth.clamp(age - s[2], 0F, 5F);
            s[2] = age;
            s[1] += ((queen.clinging() ? 1F : 0F) - s[1]) * Math.min(1F, dt * 0.25F);
            if (s[1] > 0.01F) {
                turnAbout(-1.42F * ease(s[1]), 24F);
                for (int i = 1; i <= 8; i++) if (parts.get("tail" + i) != null) parts.get("tail" + i).xRot -= 0.13F * ease(s[1]);
            }
        }
        if (act != WaveAnimated.ACT_COIL && act != WaveAnimated.ACT_STRIKE && act != WaveAnimated.ACT_RECOVER) return;
        boolean coiling = act == WaveAnimated.ACT_COIL;
        float coil = coiling ? ease(at / 9F) : 1F, rel = coiling ? 0F : act == WaveAnimated.ACT_STRIKE ? ease(at / 3F) : 1F;
        float back = act == WaveAnimated.ACT_RECOVER ? 1F - ease(at / 11F) : 1F, up = coil * (1F - rel) * back, hit = rel * back;
        ModelPart body = parts.get("body"), neck = parts.get("neck"), head = parts.get("head");
        switch (e.waveAttackStyle()) {
            case "stomp" -> {
                // up on the hind legs, forefeet drawn in, then the whole front comes down
                if (body != null) { body.xRot -= 0.50F * up - 0.10F * hit; body.y -= 2.5F * up - 1.2F * hit; }
                for (String leg : new String[]{"leg_fl", "leg_fr"}) {
                    ModelPart l = parts.get(leg);
                    if (l == null) continue;
                    l.y -= 8.5F * up;
                    l.z += 1.6F * up;
                    l.xRot -= (leg.equals("leg_fl") ? 1.15F : 0.8F) * up;
                }
                if (neck != null) neck.xRot -= 0.25F * up - 0.35F * hit;
            }
            case "toss" -> {
                // antlers to the ground, then up and across
                if (neck != null) { neck.xRot += 0.85F * up - 0.55F * hit; neck.yRot += 0.55F * up - 0.75F * hit; }
                if (head != null) { head.xRot += 0.45F * up - 0.25F * hit; head.zRot += 0.25F * hit; }
                if (body != null) { body.xRot += 0.10F * up; body.yRot += 0.15F * up - 0.25F * hit; }
            }
            case "fans" -> {
                // it bows, and all nine tails open over its back
                float k = coil * back, throwK = hit;
                if (body != null) { body.xRot += 0.16F * k; body.y += 1.2F * k; }
                if (neck != null) neck.xRot -= 0.30F * k;
                for (int i = 1; i <= 9; i++) {
                    ModelPart tail = parts.get("fan" + i), tip = parts.get("fan" + i + "_c");
                    if (tail == null) continue;
                    tail.zRot += (i - 5) * 0.055F * k;
                    tail.xRot += -0.34F * k * (1F - throwK) + 0.42F * throwK;
                    tail.yRot += Mth.sin(age * 0.5F + i) * 0.05F * k;
                    if (tip != null) tip.xRot += 0.35F * throwK - 0.20F * k;
                }
            }
            case "clubslam" -> {
                // both fists on the club, up behind the head, and down in front of his feet
                ModelPart l = parts.get("arm_l"), r = parts.get("arm_r"), hand = parts.get("hand_r");
                if (r != null) { r.xRot -= 2.75F * up + 0.75F * hit; r.zRot -= 0.12F * (up + hit); r.yRot -= 0.25F * hit; }
                if (l != null) { l.xRot -= 2.65F * up + 0.95F * hit; l.zRot += 0.10F * (up + hit); l.yRot += 0.35F * hit; }
                if (hand != null) hand.xRot -= 0.35F * up - 0.25F * hit;
                if (body != null) { body.xRot -= 0.22F * up - 0.55F * hit; body.y += 1.5F * hit; }
                if (head != null) head.xRot += 0.15F * up - 0.35F * hit;
            }
            case "clubsweep" -> {
                // the club goes out wide on its own side and comes all the way across at knee height
                ModelPart l = parts.get("arm_l"), r = parts.get("arm_r");
                if (r != null) { r.xRot -= 1.05F * up + 0.85F * hit; r.zRot += 0.95F * up - 0.10F * hit; r.yRot += 0.30F * up - 0.80F * hit; }
                if (l != null) { l.xRot -= 0.5F * up - 0.35F * hit; l.zRot -= 0.35F * (up + hit); }
                if (body != null) { body.yRot += 0.55F * up - 0.70F * hit; body.xRot += 0.10F * up + 0.24F * hit; }
                if (head != null) head.yRot -= 0.45F * up - 0.55F * hit;
            }
            case "gust", "wingslam" -> {
                if (body != null) { body.xRot -= 0.34F * up - 0.22F * hit; body.y -= 2F * up; }
                if (neck != null) neck.xRot += 0.22F * up - 0.25F * hit;
                if (parts.get("jaw") != null) parts.get("jaw").xRot += 0.5F * hit;
            }
            case "roll" -> {
                if (body != null) body.y += 2F * up;
                if (!coiling && at < 27F && act == WaveAnimated.ACT_STRIKE) {
                    float turn = at / 13F * Mth.TWO_PI;
                    turnAbout(turn, 11F);
                    if (neck != null) neck.xRot += 0.9F;
                    for (String leg : new String[]{"leg_fl", "leg_fr"}) if (parts.get(leg) != null) parts.get(leg).xRot += 0.7F;
                    for (String leg : new String[]{"leg_bl", "leg_br"}) if (parts.get(leg) != null) parts.get(leg).xRot -= 0.8F;
                }
            }
            default -> { }
        }
    }

    /** Turns the whole beast nose down (or up) round a point {@code y} below the top of the model's space. */
    private void turnAbout(float angle, float y) {
        root.xRot += angle;
        root.y += y - y * Mth.cos(angle);
        root.z -= y * Mth.sin(angle);
    }
}
