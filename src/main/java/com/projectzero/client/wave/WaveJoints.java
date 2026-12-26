package com.projectzero.client.wave;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The knees, ankles, elbows and wrists of a body, found by {@code tools/mobs/joints.py} ({@link WaveLayers#JOINTS}, and
 * the goblins' and other {@code KinModel} builds). The model swings a limb from the hip or the shoulder as before; this bends it on the way: a leg folds while it is
 * carried forward and its foot stays flat while it carries weight, an insect's leg lifts and reaches instead of twisting,
 * and an arm closes in a wind-up and opens in the blow.
 */
public final class WaveJoints {
    /** One limb: where it hangs, its joints from top to bottom and which way each of them folds. */
    public static final class Limb {
        final ModelPart hip;
        final ModelPart[] joints;
        final float[] fold;
        final float restX;
        /** Reaches out to the side (insects, crabs, lizards): it steps by turning about the upright axis. */
        final boolean wide;
        /** +1 on the mob's left, -1 on its right. */
        final int side;

        Limb(ModelPart hip, ModelPart[] joints, boolean wide, int side, boolean arm) {
            this.hip = hip;
            this.joints = joints;
            this.wide = wide;
            this.side = side;
            restX = hip.getInitialPose().xRot;
            fold = new float[joints.length];
            for (int i = 0; i < joints.length; i++) {
                float r = joints[i].getInitialPose().xRot;
                fold[i] = r < -0.12F ? -1F : r > 0.12F ? 1F : arm ? -1F : 1F;
            }
        }

        /** Closes the limb by {@code k} radians at its first joint (negative opens it, never past straight). */
        public void close(float k) {
            ModelPart j = joints[0];
            if (k < 0F) k = -Math.min(-k, Math.abs(j.getInitialPose().xRot) * 0.95F);
            j.xRot += fold[0] * k;
        }

        /**
         * Folds the leg under a body that lies down: each bone goes the other way from the last (knee forward, hoof
         * back) and drops no lower than the ground, {@code room} pixels under the hip. {@code front} legs and hind legs
         * both start forward. {@code t} 0 to 1.
         */
        void lie(float room, float t) {
            float turned = 0F, left = room - 1.2F;
            for (int i = 0; i <= joints.length; i++) {
                ModelPart bone = i == 0 ? hip : joints[i - 1];
                float along = 0F, length = 3F;
                if (i < joints.length) {
                    along = (float) Mth.atan2(joints[i].getInitialPose().z, joints[i].getInitialPose().y);
                    length = Mth.sqrt(joints[i].getInitialPose().z * joints[i].getInitialPose().z + joints[i].getInitialPose().y * joints[i].getInitialPose().y);
                }
                float down = Mth.clamp(left / Math.max(0.5F, length), 0.04F, 0.92F);
                float want = (float) Math.acos(down) * (i % 2 == 0 ? -1F : 1F);
                if (i == joints.length) want = turned >= 0F ? 1.5F : -1.5F;      // the hoof lies along the bone above it
                left -= down * length;
                float turn = want - along;
                bone.xRot = Mth.lerp(t, bone.xRot, turn - turned);
                turned = turn;
            }
        }

        /** Puts the joints back; for models that do not reset every part each frame. */
        public void rest() {
            for (ModelPart j : joints) j.resetPose();
        }

        /** How far the joints are turned away from rest, all together. */
        float turned() {
            float sum = 0F;
            for (ModelPart j : joints) sum += j.xRot - j.getInitialPose().xRot;
            return sum;
        }

        /** The angle from the first joint to the last, all together. */
        public float bentBy() {
            float sum = 0F;
            for (ModelPart j : joints) sum += j.xRot;
            return sum;
        }
    }

    private static final float[] QUAD = {0.95F, 0.80F, 0.45F}, BIPED = {1.05F, 0.35F, 0.35F};

    private final Map<String, Limb> limbs = new HashMap<>();
    private final List<Limb> legs = new ArrayList<>();
    private final List<Float> legSign = new ArrayList<>(), legPhase = new ArrayList<>();
    private final boolean biped;
    final boolean wide;

    /** @param lines "leg_l:knee,ankle" per limb; {@code parts} holds the limbs and joints by name */
    public WaveJoints(String[] lines, Map<String, ModelPart> parts) {
        boolean anyWide = false;
        for (String line : lines) {
            int colon = line.indexOf(':');
            boolean w = line.charAt(colon - 1) == '~';
            String name = line.substring(0, w ? colon - 1 : colon);
            List<ModelPart> js = new ArrayList<>();
            for (String j : line.substring(colon + 1).split(",")) if (parts.containsKey(j)) js.add(parts.get(j));
            ModelPart hip = parts.get(name);
            if (hip == null || js.isEmpty()) continue;
            boolean left = name.startsWith("left") || name.endsWith("_l") || name.matches("leg_.l\\d?");
            Limb limb = new Limb(hip, js.toArray(new ModelPart[0]), w, left ? 1 : -1, name.contains("arm"));
            limbs.put(name, limb);
            if (name.contains("leg")) {
                anyWide |= w;
                legs.add(limb);
                // the same phases WaveModel swings the hips with
                legSign.add(switch (name) {
                    case "leg_fl", "leg_br", "leg_l", "right_leg", "leg_ml", "leg_ml2" -> 1F;
                    default -> -1F;
                });
                legPhase.add(name.startsWith("leg_m") ? name.endsWith("2") ? 3.9F : 1.6F : 0F);
            }
        }
        wide = anyWide;
        biped = !limbs.containsKey("leg_fl") && !limbs.containsKey("leg_bl");
    }

    public Limb limb(String name) {
        return limbs.get(name);
    }

    public Collection<Limb> all() {
        return limbs.values();
    }

    /** Folds every leg under a body that has sunk {@code drop} pixels to lie down. */
    void lie(float drop, float t) {
        for (Limb l : legs) l.lie(24F - l.hip.getInitialPose().y - drop, t);
    }

    boolean isEmpty() {
        return limbs.isEmpty();
    }

    /**
     * Bends the legs. {@code swing} is the stride angle at the hip, {@code walk} 0 to 1 how much the mob is walking,
     * {@code tuck} 0 to 1 folds every leg (in the air, asleep, dying), {@code level} whether the soles stay flat.
     */
    public void legs(float w, float swing, float walk, float tuck, boolean level) {
        for (int i = 0; i < legs.size(); i++) {
            Limb l = legs.get(i);
            float sign = legSign.get(i), phase = w + legPhase.get(i);
            float lift = Math.max(0F, sign * Mth.sin(phase)) * Math.min(1F, walk * 1.5F);
            if (l.wide) {
                // step in a wave down the body: reach forward with the leg up, push back with it down
                float gait = sign * Mth.cos(phase) * swing;
                l.hip.xRot = l.restX + (l.hip.xRot - l.restX - gait) * 0.25F;
                l.hip.yRot -= l.side * gait * 0.65F;
                l.hip.zRot -= l.side * (lift * 0.30F + tuck * 0.25F);
                l.joints[0].zRot += l.side * (lift * 0.34F + tuck * 0.55F);
                if (l.joints.length > 1) l.joints[1].zRot += l.side * tuck * 0.3F;
                continue;
            }
            int n = l.joints.length;
            float[] by = biped ? BIPED : QUAD;
            float before = l.hip.xRot - l.restX;
            if (n > 1) {
                if (biped) { l.hip.xRot -= 0.22F * lift; before -= 0.22F * lift; }
                for (int j = 0; j < n; j++) {
                    float d = l.fold[j] * by[j] * (lift + tuck * 0.9F);
                    l.joints[j].xRot += d;
                    if (j < n - 1) before += d;
                }
            }
            if (level) l.joints[n - 1].xRot -= Mth.clamp(before, -0.8F, 0.8F) * 0.85F * (1F - lift * 0.8F);
        }
    }
}
