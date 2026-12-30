package com.projectzero.client.wave;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.client.lords.LordPose;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The shared animator for the whole mob wave. Bodies come from {@code tools/mobs/wave.py}
 * ({@link WaveLayers}); this finds parts by name and moves whichever a mob has:
 * <ul>
 *   <li>Locomotion: four- and six-legged diagonal gaits, two-legged strides, hoppers, wing beats in the air
 *       (folded on the ground), floating bob, undulating swimmers and burrowers, orbiting motes and lanterns.</li>
 *   <li>Life: breathing, head look, tail and segment sway with lag, ear twitches.</li>
 *   <li>Actions ({@link WaveAnimated}): eat, sleep, alert (puff, rear, ears up), the attack's coil / strike /
 *       recover in its style, the mob's special, rising out of a sigil, sinking away, hiding.</li>
 *   <li>Joints ({@link WaveJoints}): knees fold and soles stay flat in the stride, elbows close in a wind-up and open in
 *       the blow; and everything that hangs or grows sways ({@link WaveSway}).</li>
 *   <li>Idle habits: every so often a mob standing about looks round, scratches the ground, shakes itself or yawns.</li>
 *   <li>Hurt flinch and a death curl; summon forms show their f2_ / f3_ parts.</li>
 * </ul>
 */
public class WaveModel<T extends Mob & WaveAnimated> extends HierarchicalModel<T> {
    private final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private final WaveRig rig;
    private final List<ModelPart> tails = new ArrayList<>(), segs = new ArrayList<>(), orbs = new ArrayList<>(),
            f2 = new ArrayList<>(), f3 = new ArrayList<>(), f2Hide = new ArrayList<>();
    /** Every named part but the ones that circle: what is carried over from one action to the next. */
    private final List<ModelPart> posed = new ArrayList<>();
    private final List<float[]> orbRest = new ArrayList<>();
    private final @Nullable ModelPart body, head, neck, jaw, earL, earR, tongue, lid, sac, mane, shell, core,
            wingL, wingR, wingL2, wingR2, armL, armR, handR, legL, legR, clawL, clawR;
    private final ModelPart[] quadFront, quadBack, quadMid;
    /** Many-legged bodies: legs from front to back, left ones first in each pair, and the pincers. */
    private final List<ModelPart> steps = new ArrayList<>();
    private final @Nullable ModelPart mandL, mandR;
    /** Wings with finger bones (the Pyrehold's demons): worn folded like a cloak, opened in the air and in the second half. */
    private final boolean batWings;
    /** The biome lords' own wings, tails and blows (§22j); null for everybody else. */
    private final @Nullable LordPose lord;
    private final WaveJoints joints;
    private final WaveSway sway;
    /** See {@link #findLieDrop}; 0 for bodies that lie down some other way. */
    private final float lieDrop;
    private final @Nullable WaveJoints.Limb elbowL, elbowR;
    /** How far below level the weapon in the right hand points when the mob stands at rest (radians). */
    private final float weaponPitch;
    /** Arms made of many segments (feelers, lashes): they ripple instead of bending at one elbow. */
    private final List<ModelPart> lashL = new ArrayList<>(), lashR = new ArrayList<>();

    public WaveModel(ModelPart root, String id, WaveRig rig) {
        this.root = root;
        this.rig = rig;
        String[] paths = WaveLayers.PATHS.getOrDefault(id, new String[0]);
        for (String path : paths) {
            ModelPart p = root;
            for (String step : path.split("/")) p = p.getChild(step);
            String name = path.substring(path.lastIndexOf('/') + 1);
            parts.put(name, p);
            if (name.startsWith("f2_")) f2.add(p);
            if (name.startsWith("f3_")) f3.add(p);
        }
        body = part("body"); head = part("head"); neck = part("neck"); jaw = part("jaw");
        earL = part("ear_l"); earR = part("ear_r"); tongue = part("tongue"); lid = part("lid");
        sac = part("sac"); mane = part("mane"); shell = part("shell"); core = part("core");
        wingL = part("wing_l"); wingR = part("wing_r"); wingL2 = part("wing_l2"); wingR2 = part("wing_r2");
        armL = part("arm_l"); armR = part("arm_r"); handR = part("hand_r"); legL = part("leg_l"); legR = part("leg_r");
        clawL = part("claw_l"); clawR = part("claw_r");
        batWings = parts.containsKey("finger_l0") && parts.containsKey("finger_r0");
        lord = LordPose.of(id, root, parts);
        joints = new WaveJoints(WaveLayers.JOINTS.getOrDefault(id, new String[0]), parts);
        sway = new WaveSway(paths, parts);
        for (int i = 1; parts.containsKey("arm_l_" + i); i++) lashL.add(parts.get("arm_l_" + i));
        for (int i = 1; parts.containsKey("arm_r_" + i); i++) lashR.add(parts.get("arm_r_" + i));
        elbowL = lashL.isEmpty() ? joints.limb("arm_l") : null;
        elbowR = lashR.isEmpty() ? joints.limb("arm_r") : null;
        weaponPitch = handR != null && armR != null ? pitchOfWeapon() : 0F;
        quadFront = present("leg_fl", "leg_fr");
        quadBack = present("leg_bl", "leg_br");
        quadMid = present("leg_ml", "leg_mr", "leg_ml2", "leg_mr2");
        for (int i = 1; parts.containsKey("tail" + i); i++) tails.add(parts.get("tail" + i));
        for (int i = 1; parts.containsKey("seg" + i); i++) segs.add(parts.get("seg" + i));
        mandL = part("mand_l"); mandR = part("mand_r");
        for (int i = 0; parts.containsKey("step_l" + i) && parts.containsKey("step_r" + i); i++) { steps.add(parts.get("step_l" + i)); steps.add(parts.get("step_r" + i)); }
        lieDrop = findLieDrop();
        for (String name : parts.keySet()) {
            if (!name.contains("orb") && !name.startsWith("blink")) posed.add(parts.get(name));
            if (name.startsWith("orb") || name.startsWith("f2_orb")) {
                ModelPart o = parts.get(name);
                orbs.add(o);
                orbRest.add(new float[]{o.x, o.y, o.z});
            }
        }
        // Form 1's own small bits that a bigger form replaces (the inkling's drip orbs hide when it unrolls).
        if (parts.containsKey("f3_wyrm")) for (int i = 1; parts.containsKey("orb" + i); i++) f2Hide.add(parts.get("orb" + i));
    }

    private @Nullable ModelPart part(String name) {
        return parts.get(name);
    }

    private ModelPart[] present(String... names) {
        List<ModelPart> out = new ArrayList<>();
        for (String n : names) if (parts.containsKey(n)) out.add(parts.get(n));
        return out.toArray(new ModelPart[0]);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    @Override
    public void setupAnim(T e, float limbSwing, float limbAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = age - (int) age;
        int form = e.waveForm();
        for (ModelPart p : f2) p.visible = form >= 2;
        for (ModelPart p : f3) p.visible = form >= 3;
        for (ModelPart p : f2Hide) p.visible = form < 3;

        if (e.waveStone()) return;

        int act = e.waveAction();
        float at = e.waveActionTime(partial);
        boolean air = !e.onGround() && !e.isInWater();
        float amt = Math.min(1F, limbAmount);
        float w = limbSwing * rig.gait();

        // ---- locomotion
        if (rig.hop() > 0F) {
            float h = Math.abs(Mth.sin(w * 0.5F)) * rig.hop() * amt;
            if (body != null) body.y -= h;
            for (ModelPart l : quadFront) { l.y -= h; l.xRot -= 0.6F * amt; }
            for (ModelPart l : quadBack) { l.y -= h; l.xRot += Mth.sin(w * 0.5F) * 0.9F * amt; }
        } else if (!(air && (rig.hover() || wingL != null))) {
            float s = rig.stride();
            for (int i = 0; i < quadFront.length; i++) {
                float sgn = i == 0 ? 1F : -1F;
                quadFront[i].xRot += Mth.cos(w) * s * amt * sgn;
                if (i < quadBack.length) quadBack[i].xRot -= Mth.cos(w) * s * amt * sgn;
            }
            for (int i = 0; i < quadMid.length; i++) quadMid[i].xRot += Mth.cos(w + (i < 2 ? 1.6F : 3.9F)) * s * amt * (i % 2 == 0 ? 1F : -1F);
            if (legL != null) legL.xRot += Mth.cos(w) * s * amt;
            if (legR != null) legR.xRot -= Mth.cos(w) * s * amt;
            if (armL != null && (wingL == null || batWings)) armL.xRot -= Mth.cos(w) * s * 0.7F * amt;
            if (armR != null && (wingR == null || batWings)) armR.xRot += Mth.cos(w) * s * 0.7F * amt;
            if (body != null) {
                body.y -= Math.abs(Mth.sin(w)) * rig.bob() * amt;
                body.zRot += Mth.sin(w) * 0.03F * amt;
            }
            if (head != null && legL != null && wingL != null) head.z += Mth.sin(w * 2F) * 0.6F * amt;   // bird head-bob
        }
        // many legs: a wave runs from the head to the tail, left and right half a beat apart
        for (int i = 0; i < steps.size(); i++) {
            float side = i % 2 == 0 ? 1F : -1F, beat = w * 1.7F - (i / 2) * 0.95F + (side > 0 ? 0F : Mth.PI);
            ModelPart l = steps.get(i);
            l.yRot += Mth.cos(beat) * 0.42F * amt + Mth.sin(age * 0.07F - i * 0.6F) * 0.03F;
            l.zRot -= side * Math.max(0F, Mth.sin(beat)) * 0.32F * amt;
        }
        // wings: folded on the ground, beating in the air or while hovering
        if (lord != null && lord.winged()) lord.wings(e, act, at, age, w, amt, air, rig.flapRate(), rig.flapAmp());
        else if (batWings) openWings(form, act, at, age, air);
        else if (wingL != null && wingR != null) {
            boolean flap = air || rig.hover() || act == WaveAnimated.ACT_ALERT && legL != null;
            float beat = flap ? Mth.sin(age * rig.flapRate()) * rig.flapAmp() : 0F;
            if (rig.swim()) beat = Mth.sin(age * rig.flapRate()) * rig.flapAmp() * 0.5F;
            boolean side = legL != null || quadFront.length > 0 || rig.hover() && parts.containsKey("arm_l");
            if (side && !rig.hover() && !rig.swim()) {
                // feathered arms / bird wings: beat about the body's long axis (z)
                wingL.zRot -= flap ? 0.4F + beat : 0.05F;
                wingR.zRot += flap ? 0.4F + beat : 0.05F;
                if (!flap) { wingL.yRot -= 0.1F; wingR.yRot += 0.1F; }
            } else {
                wingL.zRot += beat;
                wingR.zRot -= beat;
            }
            if (wingL2 != null) wingL2.zRot -= beat * 0.6F + (flap ? 0F : 0.3F);
            if (wingR2 != null) wingR2.zRot += beat * 0.6F + (flap ? 0F : 0.3F);
            if (air && !rig.hover()) {
                if (legL != null) legL.xRot += 0.9F;
                if (legR != null) legR.xRot += 0.9F;
                for (ModelPart l : quadFront) l.xRot -= 0.8F;
                for (ModelPart l : quadBack) l.xRot += 0.8F;
            }
        }
        float fold = e.waveWingFold(partial), song = e.waveSong(partial);
        if (fold > 0F && wingL != null && wingR != null) {
            float down = fold * (1.22F - 0.62F * song + Mth.sin(age * 0.045F) * 0.10F * song);
            wingL.zRot += down; wingR.zRot -= down;
            wingL.yRot -= fold * (0.55F - 0.35F * song); wingR.yRot += fold * (0.55F - 0.35F * song);
        }
        if (song > 0F) sing(song, age);
        if (rig.hover() && body != null) body.y += Mth.sin(age * 0.1F) * 1.2F;

        // ---- life: breathing, look, tail, segments, ears, orbits
        float breath = CreatureLife.breath(e, age);
        if (body != null) body.xRot += breath * 0.012F;
        if (jaw != null) jaw.xRot += Math.max(0F, breath) * 0.04F;
        ModelPart look = neck != null ? neck : head;
        if (look != null) {
            look.yRot += yaw * Mth.DEG_TO_RAD * (neck != null ? 0.5F : 0.9F);
            if (head != null) head.xRot += pitch * Mth.DEG_TO_RAD * 0.7F;
            if (neck != null && head != null) head.yRot += yaw * Mth.DEG_TO_RAD * 0.4F;
        }
        float moveK = Math.max(amt, air ? 0.6F : 0F);
        for (int i = 0; i < tails.size(); i++) {
            ModelPart t = tails.get(i);
            t.yRot += Mth.sin(age * 0.12F - i * 0.7F) * rig.tail() * 0.6F + Mth.sin(w - i * 0.6F) * rig.tail() * amt;
            t.xRot += Mth.sin(age * 0.08F - i) * 0.04F;
        }
        float swimAmp = rig.swim() ? 0.25F + 0.35F * moveK : 0.05F + 0.15F * amt;
        for (int i = 0; i < segs.size(); i++) {
            segs.get(i).yRot += Mth.sin(age * (rig.swim() ? 0.35F : 0.15F) - i * 0.9F) * swimAmp * rig.tail() * 3F;
        }
        if (rig.swim() && head != null) head.yRot -= Mth.sin(age * 0.35F + 0.9F) * swimAmp * 0.3F;
        float twitch = Mth.sin(age * 0.05F) > 0.97F ? 0.35F : 0F;
        if (earL != null) earL.zRot += twitch;
        if (earR != null) earR.zRot -= twitch * 0.7F;
        for (int i = 0; i < orbs.size(); i++) {
            float[] r = orbRest.get(i);
            float a = age * rig.orbit() + i * 0.3F;
            float c = Mth.cos(a), s = Mth.sin(a);
            ModelPart o = orbs.get(i);
            o.x = r[0] * c - r[2] * s;
            o.z = r[0] * s + r[2] * c;
            o.y = r[1] + Mth.sin(age * 0.15F + i * 1.7F) * 1.0F;
            o.yRot = -a;
        }
        if (core != null) {
            float pulse = 1F + Mth.sin(age * 0.2F) * 0.06F;
            core.xScale = core.yScale = core.zScale = pulse;
        }

        if (act == WaveAnimated.ACT_NONE && !air && amt < 0.15F && e.hurtTime == 0 && e.deathTime == 0) habit(e, age);

        // ---- actions
        switch (act) {
            case WaveAnimated.ACT_EAT -> {
                float t = ease(at / 8F);
                if (neck != null) neck.xRot += 1.0F * t;
                if (head != null) head.xRot += (neck != null ? 0.4F : 0.9F) * t;
                if (jaw != null) jaw.xRot += (0.15F + Mth.sin(age * 0.9F) * 0.15F) * t;
                if (body != null && legL != null) body.xRot += 0.4F * t;   // birds peck from the hips
            }
            case WaveAnimated.ACT_DRINK -> {
                float t = ease(at / 10F), lap = Mth.sin(age * 0.8F);
                if (neck != null) neck.xRot += 1.05F * t;
                if (head != null) head.xRot += ((neck != null ? 0.25F : 0.85F) + lap * 0.04F) * t;
                if (jaw != null) jaw.xRot += (0.10F + lap * 0.09F) * t;
                if (tongue != null) tongue.xRot += lap * 0.25F * t;
                if (body != null && legL != null) body.xRot += 0.4F * t;
                if (quadFront.length > 1) { quadFront[0].zRot -= 0.10F * t; quadFront[1].zRot += 0.10F * t; }   // forefeet apart
            }
            case WaveAnimated.ACT_SNIFF -> {
                // the nose goes along the ground from side to side in short pulls of air
                if (armR != null && quadFront.length == 0) {      // whoever walks upright listens and looks round instead
                    float q = ease(at / 9F);
                    if (look != null) { look.yRot += Mth.sin(at * 0.10F) * 0.65F * q; look.xRot += 0.10F * q; }
                    if (body != null) body.yRot += Mth.sin(at * 0.10F - 0.7F) * 0.14F * q;
                    break;
                }
                float t = ease(at / 9F), pull = Math.max(0F, Mth.sin(age * 1.5F)) * (Mth.sin(age * 0.23F) > -0.2F ? 1F : 0F);
                if (neck != null) { neck.xRot += 0.85F * t; neck.yRot += Mth.sin(age * 0.11F) * 0.30F * t; }
                if (head != null) {
                    head.xRot += ((neck != null ? 0.15F : 0.75F) - pull * 0.07F) * t;
                    head.yRot += Mth.sin(age * 0.11F + 0.5F) * (neck != null ? 0.18F : 0.40F) * t;
                }
                if (body != null && quadFront.length > 0) body.xRot += 0.05F * t;
                for (ModelPart tl : tails) tl.xRot += 0.06F * t;
            }
            case WaveAnimated.ACT_STRETCH -> {
                // chest down over straight forelegs, then up again with a yawn
                float t = window(at, 0F, 26F), yawn = window(at, 10F, 36F);
                if (body != null && quadFront.length > 0) { body.xRot += 0.26F * t; body.y += 1.6F * t; }
                for (ModelPart l : quadFront) { l.xRot -= 0.75F * t; l.y += 1.2F * t; }
                for (ModelPart l : quadBack) l.xRot += 0.12F * t;
                if (armL != null && quadFront.length == 0) { armL.xRot -= 0.9F * t; armL.zRot -= 0.5F * t; }
                if (armR != null && quadFront.length == 0) { armR.xRot -= 0.9F * t; armR.zRot += 0.5F * t; }
                if (look != null) look.xRot -= 0.40F * t + 0.22F * yawn;
                if (jaw != null) jaw.xRot += 0.60F * yawn;
                if (earL != null) earL.zRot += 0.35F * yawn;
                if (earR != null) earR.zRot -= 0.35F * yawn;
                for (ModelPart tl : tails) tl.xRot += 0.16F * t;
            }
            case WaveAnimated.ACT_GROOM -> {
                float t = ease(at / 12F), side = e.getId() % 2 == 0 ? 1F : -1F, nib = Mth.sin(age * 1.1F);
                if (look != null) { look.yRot += 1.05F * side * t; look.xRot += 0.35F * t; }
                if (neck != null && head != null) { head.yRot += 0.75F * side * t; head.xRot += (0.25F + nib * 0.06F) * t; }
                else if (head != null) head.xRot += nib * 0.06F * t;
                if (jaw != null) jaw.xRot += (0.08F + nib * 0.07F) * t;
                if (body != null) body.yRot += 0.07F * side * t;
            }
            case WaveAnimated.ACT_SLEEP, WaveAnimated.ACT_LIE -> {
                float t = ease(at / 20F);
                boolean sleeps = act == WaveAnimated.ACT_SLEEP;
                float drop = lieDrop > 0F ? lieDrop : rig.sleepDrop();
                if (body != null) body.y += drop * t;
                for (ModelPart l : quadFront) { if (lieDrop <= 0F) l.xRot -= 1.4F * t; l.y += drop * t; }
                for (ModelPart l : quadBack) { if (lieDrop <= 0F) l.xRot += 1.4F * t; l.y += drop * t; }
                for (ModelPart l : quadMid) if (lieDrop > 0F) l.y += drop * t; else { l.zRot += (l.x > 0 ? -1.2F : 1.2F) * t; l.y += rig.sleepDrop() * t; }
                if (legL != null) { legL.xRot -= 1.3F * t; legL.y += rig.sleepDrop() * t; }
                if (legR != null) { legR.xRot -= 1.3F * t; legR.y += rig.sleepDrop() * t; }
                if (look != null && sleeps) { look.xRot += (neck != null ? 0.75F : 0.45F) * t; look.yRot += 0.75F * t; }
                if (jaw != null && !sleeps) { jaw.xRot += Math.max(0F, Mth.sin(age * 0.45F)) * 0.10F * t; jaw.yRot += Mth.cos(age * 0.45F) * 0.05F * t; }
                for (ModelPart tl : tails) tl.yRot += 0.5F * t;
            }
            case WaveAnimated.ACT_ALERT -> {
                float t = ease(at / 4F) * (1F - ease((at - 10F) / 6F) * 0.3F);
                if (look != null) look.xRot -= 0.35F * t;
                if (earL != null) earL.xRot -= 0.5F * t;
                if (earR != null) earR.xRot -= 0.5F * t;
                if (sac != null) { float k = 1F + 0.45F * t; sac.xScale = sac.zScale = k; sac.yScale = 1F + 0.3F * t; }
                if (mane != null) mane.yScale = 1F + 0.35F * t;
                if (body != null && quadFront.length > 0 && rig.hop() == 0F) {
                    body.xRot -= 0.15F * t;
                    for (ModelPart l : quadFront) l.xRot -= 0.3F * t;
                }
                for (ModelPart tl : tails) tl.xRot -= 0.4F * t;
            }
            case WaveAnimated.ACT_COIL, WaveAnimated.ACT_STRIKE, WaveAnimated.ACT_RECOVER -> attack(e, act, at, age);
            case WaveAnimated.ACT_SPECIAL -> special(e, at, age);
            case WaveAnimated.ACT_SPAWN -> {
                float t = ease(at / 20F);
                if (body != null) {
                    body.y += (1F - t) * 14F;
                    float k = 0.2F + 0.8F * t;
                    body.xScale = body.yScale = body.zScale = k;
                }
                if (look != null) look.xRot -= 0.5F * (1F - t);
            }
            case WaveAnimated.ACT_VANISH -> {
                float t = ease(at / 16F);
                if (body != null) {
                    body.y += t * 14F;
                    float k = 1F - 0.8F * t;
                    body.xScale = body.yScale = body.zScale = k;
                }
                for (ModelPart l : quadFront) l.y += t * 14F;
                for (ModelPart l : quadBack) l.y += t * 14F;
                if (legL != null) legL.y += t * 14F;
                if (legR != null) legR.y += t * 14F;
            }
            case WaveAnimated.ACT_HIDE -> {
                float t = ease(at / 10F);
                if (lid != null) {
                    lid.xRot = 0F;           // a closed chest: perfectly still, only the lock breathes
                    if (tongue != null) tongue.visible = false;
                    for (ModelPart l : quadFront) l.y -= 6F * t;
                    for (ModelPart l : quadBack) l.y -= 6F * t;
                    for (ModelPart l : quadMid) l.y -= 6F * t;
                    if (body != null) body.y += 6F * t;
                } else if (shell != null && quadFront.length == 0) {
                    if (head != null) { head.z += 4F * t; head.yScale = 1F - 0.8F * t; }
                } else {
                    // burrowed: only the back (or dorsal fin) shows above the floor
                    if (body != null) body.y += 10F * t;
                    for (ModelPart s : segs) s.yRot *= 0.4F;
                    if (head != null) head.xRot += 0.5F * t;
                    for (ModelPart l : quadFront) l.y += 10F * t;
                    for (ModelPart l : quadBack) l.y += 10F * t;
                }
            }
            case WaveAnimated.ACT_SALUTE -> {
                float t = ease(at / 12F);
                if (armR != null) { armR.xRot -= 1.25F * t; armR.zRot += 0.35F * t; }
                if (handR != null) handR.xRot += (1.25F - forearm() - handR.xRot) * t;           // the point goes straight up
                if (look != null) look.xRot += 0.12F * t;
                if (body != null) body.xRot -= 0.04F * t;
            }
            default -> {
                if (lid != null) lid.xRot -= 0.05F + Math.max(0F, breath) * 0.08F;   // awake maw: lid ajar, breathing
            }
        }

        if (lord != null) lord.own(e, act, at, age);
        bend(e, act, at, age, w, amt, air);

        // ---- hurt and death
        if (e.hurtTime > 0) {
            float f = Mth.clamp((e.hurtTime - partial) / 10F, 0F, 1F);
            if (body != null) body.xRot -= f * 0.12F;
            if (look != null) look.xRot -= f * 0.3F;
            if (earL != null) earL.zRot += f * 0.4F;
            if (earR != null) earR.zRot -= f * 0.4F;
            for (ModelPart tl : tails) tl.xRot += f * 0.3F;
        }
        if (e.deathTime > 0) {
            float d = Mth.clamp((e.deathTime + partial) / 12F, 0F, 1F);
            for (ModelPart l : quadFront) l.xRot -= d * 0.9F;
            for (ModelPart l : quadBack) l.xRot += d * 0.9F;
            if (legL != null) legL.xRot -= d * 0.8F;
            if (legR != null) legR.xRot -= d * 0.6F;
            if (look != null) look.xRot += d * 0.5F;
            if (lord == null && wingL != null) wingL.zRot -= d * (batWings ? -0.4F : 0.8F);
            if (lord == null && wingR != null) wingR.zRot += d * (batWings ? -0.4F : 0.8F);
            for (ModelPart o : orbs) o.y += d * 8F;
        }
        float jolt = e.hurtTime > 0 ? Mth.clamp((e.hurtTime - partial) / 10F, 0F, 1F)
                : act == WaveAnimated.ACT_RECOVER ? (1F - ease(at / 9F)) * 0.6F : 0F;
        sway.move(age + e.getId() * 13F, w, amt, body != null ? Mth.clamp(body.yRot - body.getInitialPose().yRot, -1F, 1F) : 0F, jolt);
        if (e.deathTime == 0) CreatureLife.carry(e, age, act, posed);
        CreatureLife.animate(root, e, age, yaw, pitch);
    }

    /** Knees, ankles and elbows, on top of whatever the hips and shoulders already do. */
    private void bend(T e, int act, float at, float age, float w, float amt, boolean air) {
        boolean asleep = act == WaveAnimated.ACT_SLEEP || act == WaveAnimated.ACT_LIE, dying = e.deathTime > 0;
        if (!joints.isEmpty() && rig.hop() == 0F) {
            float tuck = dying ? Mth.clamp(e.deathTime / 12F, 0F, 1F) * 0.8F : asleep ? ease(at / 20F) * 0.9F : air ? 0.55F : 0F;
            if (act == WaveAnimated.ACT_COIL && (e.waveAttackStyle().equals("pounce") || e.waveAttackStyle().equals("quake"))) tuck = 0.4F * ease(at / 8F);
            boolean walks = !(air && (rig.hover() || wingL != null)) && !rig.swim();
            if (asleep && lieDrop > 0F) tuck = 0F;
            joints.legs(w, walks ? rig.stride() * amt : 0F, walks ? amt : 0F, tuck, !air && !asleep && !dying);
        } else if (!joints.isEmpty()) {
            joints.legs(w * 0.5F, 0F, amt, air ? 0.7F : asleep ? 0.9F : 0F, false);
        }
        if (asleep && lieDrop > 0F && !dying) joints.lie(lieDrop, ease(at / 20F));
        boolean strides = legL != null && !air;
        if (strides && wingL == null && body != null) {
            // the shoulders turn against the hips, and the head stays on what it looks at
            float twist = Mth.cos(w) * 0.09F * amt, lean = 0.10F * amt;
            body.yRot += twist;
            body.xRot += lean;
            ModelPart look = neck != null ? neck : head;
            if (look != null) { look.yRot -= twist; look.xRot -= lean * 0.8F; }
        }
        if (elbowL != null) elbowL.close(elbow(e, act, at, age, w, amt, true));
        if (elbowR != null) {
            float k = elbow(e, act, at, age, w, amt, false);
            float before = elbowR.turned();
            elbowR.close(k);
            String style = e.waveAttackStyle();
            boolean attack = act == WaveAnimated.ACT_COIL || act == WaveAnimated.ACT_STRIKE || act == WaveAnimated.ACT_RECOVER;
            // a thrust keeps its point level and a guard its blade upright, however the elbow bends
            if (handR != null && (act == WaveAnimated.ACT_SALUTE || attack && (style.equals("thrust") || style.equals("bow") || style.equals("guard"))))
                handR.xRot -= elbowR.turned() - before;
        }
        ripple(lashL, act, at, age, 0F);
        ripple(lashR, act, at, age, 2.1F);
    }

    /** How far an elbow closes (radians; negative straightens the arm), by what the mob is doing. */
    private float elbow(T e, int act, float at, float age, float w, float amt, boolean left) {
        float breath = Mth.sin(age * 0.09F + (left ? 0F : 0.6F)) * 0.03F;
        if (e.deathTime > 0) return 0.7F * Mth.clamp(e.deathTime / 12F, 0F, 1F);
        if (e.hurtTime > 0) breath += 0.35F * e.hurtTime / 10F;
        float forward = Math.max(0F, left ? Mth.cos(w) : -Mth.cos(w));
        float walk = breath + (0.12F + (!left && handR != null ? 0.12F : 0.40F) * forward) * amt;   // a hand with a weapon in it swings less
        if (act == WaveAnimated.ACT_SPECIAL) return walk + 0.45F * ease(at / 8F) * (1F - ease((at - 30F) / 10F)) * (1F + 0.5F * Mth.sin(age * 0.5F));
        if (act == WaveAnimated.ACT_SALUTE) return left ? 0F : 0.55F * ease(at / 12F);
        if (act != WaveAnimated.ACT_COIL && act != WaveAnimated.ACT_STRIKE && act != WaveAnimated.ACT_RECOVER) return walk;
        boolean coiling = act == WaveAnimated.ACT_COIL;
        float coil = coiling ? ease(at / 8F) : 1F, rel = coiling ? 0F : act == WaveAnimated.ACT_STRIKE ? ease(at / 3F) : 1F;
        float back = act == WaveAnimated.ACT_RECOVER ? 1F - ease(at / 10F) : 1F;
        float shut, open;                                       // at the end of the wind-up, and as the blow lands
        switch (e.waveAttackStyle()) {
            case "claw" -> { shut = left ? 0.45F : 1.15F; open = left ? 0.6F : -0.5F; }
            case "slam", "quake" -> { shut = 0.95F; open = -0.4F; }
            case "thrust", "bow" -> { shut = left ? 0.5F : 1.1F; open = left ? 0.25F : -0.6F; }
            case "dash" -> { shut = left ? 0.7F : 0.5F; open = left ? 0.3F : -0.4F; }
            case "guard" -> { shut = left ? 0.9F : 0.7F; open = shut; }
            case "shove" -> { shut = left ? 1.0F : 0.6F; open = left ? -0.3F : 0.7F; }
            case "haul" -> { shut = left ? 0.6F : 0.4F; open = left ? -0.5F : 0.5F; if (left && act == WaveAnimated.ACT_RECOVER) return walk + 1.1F * Mth.sin(ease(at / 10F) * Mth.PI); }
            case "cast" -> { shut = left ? 0.5F : 0.55F; open = left ? 0.6F : -0.4F; }
            case "invoke" -> { shut = 0.6F; open = -0.2F; }
            case "draw" -> { shut = left ? 0.6F : 0.35F + 0.3F * Mth.cos(coil * Mth.TWO_PI); open = left ? 0.6F : -0.4F; }
            case "call" -> { shut = 0.6F; open = 0.5F + 0.1F * Mth.sin(age * 1.4F); }
            case "sweep" -> { shut = left ? 0.4F : 0.8F; open = left ? 0.4F : -0.4F; }
            case "shoot" -> {
                if (left) { shut = -0.4F; open = -0.4F; }
                else { shut = 1.3F * (at >= 100F ? 1F : ease((at - 5F) / 11F)); if (!coiling) shut = 1.3F; open = 0.2F; }
            }
            default -> { shut = 0.3F; open = 0.1F; }
        }
        return walk * (1F - coil * back) + Mth.lerp(rel, shut * coil, open) * back;
    }

    /** How far the body can sink until its belly is on the ground, for bodies on four jointed legs that stand beside it. */
    private float findLieDrop() {
        if (body == null || quadFront.length == 0 || quadBack.length == 0 || joints.wide) return 0F;
        for (String n : new String[]{"leg_fl", "leg_fr", "leg_bl", "leg_br"}) if (parts.containsKey(n) && joints.limb(n) == null) return 0F;
        float[] low = {0F};
        root.visit(new PoseStack(), (at, path, index, cube) -> {
            if (!path.contains("/body") || path.matches(".*/(head|neck|tail|jaw|wing|arm|fin|leg|sway|rein|strap).*")) return;
            for (int i = 0; i < 8; i++) low[0] = Math.max(low[0], at.pose().transformPosition(new Vector3f((i & 1) == 0 ? cube.minX : cube.maxX,
                    (i & 2) == 0 ? cube.minY : cube.maxY, (i & 4) == 0 ? cube.minZ : cube.maxZ).div(16F)).y() * 16F);
        });
        return low[0] <= 0F ? 0F : Math.max(0F, 24.6F - low[0]);
    }

    private float pitchOfWeapon() {
        float[] tip = {0F, 0F, 0F};
        PoseStack pose = new PoseStack();
        handR.visit(pose, (at, path, index, cube) -> {
            for (int i = 0; i < 8; i++) {
                Vector3f v = at.pose().transformPosition(new Vector3f((i & 1) == 0 ? cube.minX : cube.maxX,
                        (i & 2) == 0 ? cube.minY : cube.maxY, (i & 4) == 0 ? cube.minZ : cube.maxZ).div(16F));
                float y = v.y() - handR.y / 16F, z = v.z() - handR.z / 16F, d = y * y + z * z;
                if (d > tip[0]) { tip[0] = d; tip[1] = y; tip[2] = z; }
            }
        });
        float above = armR.hasChild("hand_r") || elbowR == null ? 0F : elbowR.bentBy();
        return (float) Mth.atan2(tip[1], -tip[2]) + armR.xRot + above;
    }

    private static void ripple(List<ModelPart> lash, int act, float at, float age, float phase) {
        for (int i = 0; i < lash.size(); i++) {
            ModelPart p = lash.get(i);
            p.xRot += Mth.sin(age * 0.09F - i * 0.75F + phase) * 0.09F;
            p.zRot += Mth.sin(age * 0.07F - i * 0.60F + phase * 1.7F) * 0.08F;
            // a lash: it rolls up from the tip, and the blow runs down it one segment after the other
            if (act == WaveAnimated.ACT_COIL) p.xRot -= 0.32F * ease((at - i * 0.8F) / 8F);
            else if (act == WaveAnimated.ACT_STRIKE) p.xRot += Mth.lerp(ease((at - i * 0.7F) / 3F), -0.32F, 0.26F);
            else if (act == WaveAnimated.ACT_RECOVER) p.xRot += 0.26F * (1F - ease((at - i) / 10F));
        }
    }

    /** Small things a mob does when nothing is going on, each at its own time. */
    private void habit(T e, float age) {
        final float every = 170F, lasts = 46F;
        float clock = age + (e.getId() * 61 % 170), t = clock % every;
        if (t > lasts) return;
        int pick = Math.floorMod((int) (clock / every) * 31 + e.getId() * 5, 7);
        float k = Mth.sin(Mth.PI * t / lasts), q = Math.min(1F, k * 1.8F), run = t / lasts * Mth.TWO_PI;
        ModelPart look = neck != null ? neck : head;
        boolean four = quadFront.length > 0 && !joints.wide;
        switch (pick) {
            case 0 -> {                                                     // looks about, one side and then the other
                if (look != null) { look.yRot += Mth.sin(run) * 0.55F; look.xRot -= 0.06F * k; }
                if (earL != null) earL.yRot += Mth.sin(run) * 0.2F;
                if (earR != null) earR.yRot += Mth.sin(run) * 0.2F;
            }
            case 1 -> { if (head != null) { head.zRot += 0.24F * q; head.xRot += 0.05F * q; } }   // cocks its head
            case 2 -> {
                if (four && quadFront.length > 1) {                         // scrapes the ground with a forefoot
                    WaveJoints.Limb leg = joints.limb("leg_fr");
                    quadFront[1].xRot -= (0.35F - 0.30F * Mth.sin(run * 3F)) * q;
                    if (leg != null) leg.close(0.5F * q * (0.5F + 0.5F * Mth.cos(run * 3F)));
                    if (look != null) look.xRot += 0.22F * q;
                } else if (armL != null && armR != null) {                   // rolls its shoulders
                    armL.zRot -= 0.16F * k; armR.zRot += 0.16F * k;
                    armL.xRot += Mth.sin(run) * 0.18F; armR.xRot += Mth.sin(run + 0.6F) * 0.18F;
                    if (body != null) body.xRot -= 0.05F * k;
                }
            }
            case 3 -> {
                if (four && rig.hop() == 0F) {                               // shakes itself, from the head back to the tail
                    float sh = Mth.sin(age * 1.9F);
                    if (look != null) look.zRot += sh * 0.22F * window(t, 4F, 26F);
                    if (body != null) body.zRot += Mth.sin(age * 1.9F - 1.1F) * 0.055F * window(t, 9F, 32F);
                    for (int i = 0; i < tails.size(); i++) tails.get(i).zRot += Mth.sin(age * 1.9F - 2F - i * 0.5F) * 0.14F * window(t, 14F, 40F);
                } else if (armR != null) {                                   // lifts its hand or weapon and looks it over
                    armR.xRot -= 0.45F * q;
                    if (elbowR != null) elbowR.close(0.5F * q);
                    if (handR != null) handR.zRot += Mth.sin(run * 1.5F) * 0.16F * q;
                    if (look != null) { look.yRot += 0.28F * q; look.xRot += 0.22F * q; }
                }
            }
            case 4 -> {                                                     // yawns or bares its teeth
                if (jaw != null) jaw.xRot += 0.55F * q;
                if (look != null && jaw != null) look.xRot -= 0.28F * q;
            }
            default -> { }
        }
        if (body != null) body.zRot += Mth.sin(run) * 0.012F * k;           // weight from one side to the other
    }

    /** Rises after {@code from} and is gone by {@code to}. */
    private static float window(float t, float from, float to) {
        return t <= from || t >= to ? 0F : Mth.sin(Mth.PI * (t - from) / (to - from));
    }

    /** What the arm above the weapon hand adds to its angle: a pose that sets the hand against the arm takes it off. */
    private float forearm() {
        WaveJoints.Limb arm = elbowR;
        return arm == null || handR == null || armR == null || armR.hasChild("hand_r") ? 0F : arm.bentBy();
    }

    /** Lifts the arm bones, swings the tips out and fans the fingers; the skin between them is stretched by their x scale. */
    private void openWings(int form, int act, float at, float age, boolean air) {
        float open = form >= 2 ? (act == WaveAnimated.ACT_SPECIAL ? ease(at / 14F) : 1F) : act == WaveAnimated.ACT_SPECIAL ? ease(at / 14F) * (1F - ease((at - 30F) / 10F)) : 0F;
        if (air) open = Math.max(open, 0.9F);
        float beat = (air ? Mth.sin(age * rig.flapRate()) * rig.flapAmp() : Mth.sin(age * 0.07F) * 0.05F) * (0.3F + 0.7F * open);
        for (int side = -1; side <= 1; side += 2) {
            String n = side > 0 ? "l" : "r";
            ModelPart arm = side > 0 ? wingL : wingR, tip = part("wingtip_" + n);
            if (arm != null) { arm.zRot += side * (0.45F * open + beat * 0.5F); arm.xRot -= 0.1F * open; }
            if (tip != null) { tip.zRot -= side * (1.45F * open + beat); tip.xRot -= 0.1F * open; }
            for (int i = 0; tip != null && parts.containsKey("finger_" + n + i); i++) {
                ModelPart f = parts.get("finger_" + n + i);
                f.zRot += side * (0.75F - 0.25F * i) * open;
                f.xScale = 1F + 1.1F * open;
            }
        }
    }

    private void attack(T e, int act, float at, float age) {
        String style = e.waveAttackStyle();
        float coil = act == WaveAnimated.ACT_COIL ? ease(at / 8F) : 1F;
        float rel = act == WaveAnimated.ACT_STRIKE ? ease(at / 3F) : act == WaveAnimated.ACT_RECOVER ? 1F : 0F;
        float back = act == WaveAnimated.ACT_RECOVER ? 1F - ease(at / 10F) : 1F;
        boolean coiling = act == WaveAnimated.ACT_COIL;
        ModelPart look = neck != null ? neck : head;
        switch (style) {
            case "bite", "peck" -> {
                if (look != null) look.xRot += coiling ? -0.5F * coil : (-0.5F + 1.1F * rel) * back;
                if (jaw != null) jaw.xRot += coiling ? 0.7F * coil : 0.7F * (1F - rel) * back;
                if (head != null) head.z -= coiling ? -1F * coil : 2.5F * rel * back;
                if (body != null) body.xRot += coiling ? -0.1F * coil : 0.2F * rel * back;
                for (ModelPart l : quadBack) l.xRot += coiling ? 0.3F * coil : -0.4F * rel * back;
            }
            case "pincer" -> {
                // the front rises off the ground with the pincers wide, then it drops onto its prey and they shut
                float up = coiling ? coil : (1F - rel) * back, hit = coiling ? 0F : rel * back;
                pincers(coiling ? 0.75F * coil : (0.75F * (1F - rel) - 0.3F * rel) * back);
                if (look != null) look.xRot += -0.75F * up + 0.35F * hit;
                if (head != null) { head.xRot += 0.5F * up - 0.1F * hit; head.z -= 0.8F * hit; }
                if (jaw != null) jaw.xRot += 0.6F * up;
                if (body != null) { body.xRot -= 0.22F * up - 0.08F * hit; body.z -= -2F * up + 4F * hit; }
                if (!segs.isEmpty()) segs.get(0).xRot += 0.22F * up - 0.08F * hit;
                for (int i = 0; i < Math.min(4, steps.size()); i++) steps.get(i).zRot -= (i % 2 == 0 ? 1F : -1F) * 0.55F * up;
            }
            case "lash" -> {
                // the tail climbs over the back like a scorpion's, hangs there, and comes down in front of the head
                for (int i = 1; i < segs.size(); i++) segs.get(i).xRot += coiling ? 0.32F * coil : (0.32F + (i < 5 ? 0.3F : -0.2F) * rel) * back;
                if (body != null) { body.xRot += (coiling ? 0.12F * coil : 0.12F - 0.1F * rel) * back; body.y += 1.2F * (coiling ? coil : 1F) * back; }
                if (look != null) look.xRot -= 0.15F * (coiling ? coil : 1F) * back;
                pincers(0.3F * (coiling ? coil : 1F) * back);
                for (int i = 4; i < steps.size(); i++) steps.get(i).yRot += Mth.sin(age * 1.4F - i) * 0.25F * (coiling ? coil : 1F) * back;
            }
            case "dive" -> {
                // nose first into the ground, gone for a breath, then straight up out of it with everything open
                float under = coiling ? ease(at / 11F) : 1F - ease(at / 3F);
                float rear = coiling ? 0F : rel * back;
                if (body != null) { body.y += 30F * under - 5F * rear; body.xRot += coiling ? 0.7F * Mth.sin(under * Mth.PI) : -0.95F * rear; body.z += 5F * rear; }
                for (int i = 0; i < segs.size(); i++) segs.get(i).xRot += coiling ? -0.12F * Mth.sin(under * Mth.PI) : (i < 3 ? 0.32F : 0.02F) * rear;
                if (look != null) look.xRot += coiling ? 0.4F * under : -0.35F * rear;
                if (jaw != null) jaw.xRot += 0.8F * rear;
                pincers(0.8F * rear);
                for (int i = 0; i < steps.size(); i++) steps.get(i).yRot += Mth.sin(age * 1.8F - i) * 0.4F * (coiling ? 1F - under : rear);
            }
            case "charge" -> {
                if (body != null) body.xRot += (coiling ? 0.25F * coil : 0.35F) * back;
                if (look != null) look.xRot += (coiling ? 0.5F * coil : 0.6F) * back;
                if (!coiling) {
                    float g = age * 1.2F;
                    for (int i = 0; i < quadFront.length; i++) quadFront[i].xRot += Mth.cos(g + i * 3.14F) * 1.2F * back;
                    for (int i = 0; i < quadBack.length; i++) quadBack[i].xRot -= Mth.cos(g + i * 3.14F) * 1.2F * back;
                    if (legL != null) legL.xRot += Mth.cos(g) * 1.2F * back;
                    if (legR != null) legR.xRot -= Mth.cos(g) * 1.2F * back;
                } else for (ModelPart l : quadFront) l.xRot -= 0.6F * coil;   // pawing the ground
            }
            case "claw" -> {
                ModelPart arm = armR != null ? armR : quadFront.length > 1 ? quadFront[1] : null;
                if (arm != null) {
                    arm.xRot += coiling ? -2.4F * coil : (-2.4F + 3.0F * rel) * back;
                    arm.zRot += coiling ? 0.3F * coil : 0.3F * (1F - rel) * back;
                }
                if (body != null) {
                    body.yRot += coiling ? 0.35F * coil : (0.35F - 0.7F * rel) * back;
                    if (quadFront.length > 0) body.xRot -= coiling ? 0.2F * coil : 0.2F * (1F - rel) * back;
                }
            }
            case "shoot" -> {
                // the bow arm goes out and stays; the other hand walks the string back to the ear, then snaps open
                float k = (coiling ? Math.min(1F, coil * 1.6F) : 1F) * back, pull = (coiling ? ease((at - 5F) / 11F) : 1F - rel) * back;
                if (at >= 100F && coiling) pull = 1F;
                if (body != null) body.yRot += 0.55F * k;
                if (look != null) look.yRot -= 0.55F * k;
                if (armL != null) { armL.xRot -= 1.5F * k; armL.yRot -= 0.5F * k; }
                if (armR != null) { armR.xRot -= 1.5F * k; armR.yRot += (0.1F - 0.75F * pull) * k; armR.zRot += 0.35F * pull; armR.z += 2.2F * pull; }
                if (legL != null) legL.xRot -= 0.3F * k;
                if (legR != null) legR.xRot += 0.3F * k;
            }
            case "dash" -> {
                // low, the blade dragged behind, then across the whole front in one line
                float low = (coiling ? coil : 1F) * back;
                if (body != null) { body.xRot += 0.42F * low; body.y += 2.2F * low; body.yRot += (coiling ? -0.7F * coil : -0.7F + 1.6F * rel) * back; }
                if (look != null) { look.xRot -= 0.35F * low; look.yRot -= (coiling ? -0.6F * coil : -0.6F + 1.2F * rel) * back; }
                if (armR != null) { armR.xRot += (coiling ? 0.9F * coil : 0.9F - 2.3F * rel) * back; armR.zRot += (coiling ? 0.5F * coil : 0.5F - 0.9F * rel) * back; }
                if (armL != null) { armL.xRot += (coiling ? -0.6F * coil : -0.6F + 1.4F * rel) * back; armL.zRot -= 0.4F * low; }
                if (legL != null) { legL.xRot -= 0.8F * low; legL.y += 0.4F * low; }
                if (legR != null) legR.xRot += 0.9F * low;
            }
            case "guard" -> {
                // the blade comes up across the body and does not move again until somebody touches it
                float k = (coiling ? coil : 1F) * back;
                if (armR != null) { armR.xRot -= 1.35F * k; armR.zRot += 0.75F * k; }
                if (armL != null) { armL.xRot -= 1.2F * k; armL.zRot -= 0.55F * k; }
                if (handR != null) handR.xRot += (1.0F - forearm() - handR.xRot) * k;
                if (body != null) { body.y += 1.6F * k; body.xRot += 0.12F * k; body.yRot += 0.3F * k + Mth.sin(age * 0.25F) * 0.015F; }
                if (legL != null) legL.xRot -= 0.35F * k;
                if (legR != null) legR.xRot += 0.4F * k;
            }
            case "shove" -> {
                // the shield arm leads, shoulder behind it
                if (armL != null) { armL.xRot -= (coiling ? 0.9F * coil : 0.9F + 0.6F * rel) * back; armL.z += (coiling ? 2F * coil : 2F - 5F * rel) * back; }
                if (armR != null) armR.xRot += 0.5F * (coiling ? coil : 1F) * back;
                if (body != null) { body.yRot += (coiling ? 0.5F * coil : 0.5F - 0.9F * rel) * back; body.xRot += (coiling ? 0F : 0.3F * rel) * back; }
                if (legL != null) legL.xRot -= rel * 0.6F * back;
                if (legR != null) legR.xRot += rel * 0.5F * back;
            }
            case "haul" -> {
                // the left arm swings the hook back, throws it out level, then the whole body leans away and drags it home
                float out = coiling ? 0F : rel * back, pull = act == WaveAnimated.ACT_RECOVER ? Mth.sin(ease(at / 10F) * Mth.PI) : 0F;
                if (armL != null) { armL.xRot += coiling ? 1.1F * coil : 1.1F * back - 2.7F * out - 0.5F * pull; armL.zRot -= (coiling ? 0.5F * coil : 0.5F * (1F - rel)) * back; }
                if (armR != null) armR.xRot -= coiling ? 0.5F * coil : 0.5F * back - 0.8F * pull;
                if (body != null) { body.yRot -= coiling ? 0.5F * coil : 0.5F * back - 1.0F * out; body.xRot += coiling ? -0.1F * coil : 0.25F * out - 0.5F * pull; }
                if (look != null) look.yRot += coiling ? 0.4F * coil : 0.4F * (1F - rel) * back;
                if (legL != null) legL.xRot -= 0.5F * out;
                if (legR != null) legR.xRot += 0.5F * out;
            }
            case "slam" -> {
                float k = coiling ? coil : 1F;
                if (armL != null) armL.xRot += coiling ? -2.9F * k : (-2.9F + 3.4F * rel) * back;
                if (armR != null) armR.xRot += coiling ? -2.9F * k : (-2.9F + 3.4F * rel) * back;
                if (body != null) body.xRot += coiling ? -0.2F * k : (-0.2F + 0.6F * rel) * back;
                if (legL != null) legL.xRot -= rel * 0.3F * back;
                if (wingL != null && armL == null) { wingL.zRot -= 1.2F * k * back; wingR.zRot += 1.2F * k * back; }
            }
            case "spit" -> {
                if (look != null) look.xRot += coiling ? -0.6F * coil : (-0.6F + 0.9F * rel) * back;
                if (jaw != null) jaw.xRot += coiling ? 0.1F * coil : 0.9F * back;
                if (sac != null) { float s = 1F + (coiling ? 0.6F * coil : 0.6F * (1F - rel)) * back; sac.xScale = sac.yScale = sac.zScale = s; }
                if (body != null) body.xRot += coiling ? -0.1F * coil : 0.15F * rel * back;
            }
            case "pounce" -> {
                if (coiling) {
                    if (body != null) { body.y += 2.5F * coil; body.xRot += 0.15F * coil; }
                    for (ModelPart l : quadBack) l.xRot -= 0.5F * coil;
                    for (ModelPart tl : tails) tl.yRot += Mth.sin(age * 0.8F) * 0.3F * coil;
                } else {
                    if (body != null) body.xRot -= 0.35F * back;
                    for (ModelPart l : quadFront) l.xRot -= 1.3F * back;
                    for (ModelPart l : quadBack) l.xRot += 1.0F * back;
                    if (jaw != null) jaw.xRot += 0.6F * back;
                }
            }
            case "snap" -> {
                for (ModelPart c : new ModelPart[]{clawL, clawR}) {
                    if (c == null) continue;
                    c.xRot += coiling ? -0.8F * coil : (-0.8F + 1.1F * rel) * back;
                    c.yRot += (c == clawL ? -1F : 1F) * (coiling ? 0.3F * coil : 0.3F * (1F - rel)) * back;
                }
                if (body != null) body.xRot += coiling ? -0.1F * coil : 0.1F * rel * back;
            }
            case "lid" -> {
                if (lid != null) lid.xRot += coiling ? -0.3F * coil : (-1.4F + 0.6F * rel) * back;
                if (tongue != null) { tongue.visible = true; tongue.z -= coiling ? 0F : 4F * (1F - rel) * back; tongue.xRot += coiling ? 0F : 0.3F * back; }
                if (body != null) body.y -= coiling ? 1F * coil : 2F * back;
            }
            case "sting" -> {
                for (int i = 0; i < tails.size(); i++) tails.get(i).xRot += (coiling ? -0.6F * coil : (-0.6F + 1.2F * rel)) * back;
                for (int i = 0; i < segs.size(); i++) segs.get(i).xRot += (coiling ? -0.4F * coil : 0.4F * rel) * back;
            }
            case "call" -> {
                // head back, jaws and arms wide, held through the strike
                float k = (coiling ? coil : 1F) * back;
                if (look != null) look.xRot -= 0.7F * k;
                if (jaw != null) jaw.xRot += 0.8F * k;
                if (clawL != null) clawL.yRot -= 0.45F * k;
                if (clawR != null) clawR.yRot += 0.45F * k;
                if (armL != null) { armL.xRot -= 1.6F * k; armL.zRot -= 0.6F * k; }
                if (armR != null) { armR.xRot -= 1.6F * k; armR.zRot += 0.6F * k; }
                if (body != null) body.xRot -= 0.18F * k;
                if (!coiling && body != null) body.y += Mth.sin(age * 2.2F) * 0.4F * back;
            }
            case "sweep" -> {
                // wind the whole length up one way, then let it go the other
                float turn = coiling ? -0.8F * coil : (-0.8F + 2.4F * rel) * back;
                if (body != null) body.yRot += turn * 0.8F;
                for (int i = 0; i < segs.size(); i++) segs.get(i).yRot += turn * (0.12F + 0.03F * i);
                for (ModelPart tl : tails) tl.yRot += turn * 0.35F;
                if (look != null) look.yRot -= turn * 0.5F;
                if (armR != null) { armR.xRot += (coiling ? -1.1F * coil : -1.1F) * back; armR.zRot += turn * 0.5F; }
            }
            case "quake" -> {
                // rise on the legs and drop the whole weight
                float up = coiling ? coil : (1F - rel) * back;
                float down = coiling ? 0F : rel * back;
                if (body != null) { body.y -= 5F * up; body.y += 3F * down; body.xRot -= 0.25F * up; }
                for (int i = 0; i < tails.size(); i++) tails.get(i).xRot += (0.22F * up - 0.12F * down) * (i + 1) * 0.5F;
                if (armL != null) armL.xRot -= 2.2F * up - 0.4F * down;
                if (armR != null) armR.xRot -= 2.2F * up - 0.4F * down;
            }
            case "cast" -> {
                // the staff arm goes up, then points at whoever it is meant for
                if (armR != null) armR.xRot += coiling ? -2.7F * coil : (-2.7F + 1.2F * rel) * back;
                if (armL != null) { armL.xRot += -0.8F * (coiling ? coil : 1F) * back; armL.zRot -= 0.4F * (coiling ? coil : 1F) * back; }
                if (look != null) look.xRot += coiling ? -0.3F * coil : (-0.3F + 0.4F * rel) * back;
                if (body != null) body.yRot += coiling ? 0.2F * coil : (0.2F - 0.35F * rel) * back;
            }
            case "invoke" -> {
                // both hands lift something heavy out of the air, higher and higher, then open wide
                float k = (coiling ? coil : 1F) * back, open = coiling ? 0F : rel * back, shiver = Mth.sin(age * 1.7F) * 0.05F * k;
                if (armL != null) { armL.xRot -= 2.5F * k - 0.5F * open + shiver; armL.zRot += (0.45F * k - 1.3F * open); }
                if (armR != null) { armR.xRot -= 2.5F * k - 0.5F * open - shiver; armR.zRot -= (0.45F * k - 1.3F * open); }
                if (look != null) look.xRot -= 0.55F * k;
                if (body != null) { body.xRot -= 0.12F * k; body.y -= (rig.hover() ? 5F : 1.2F) * k; }
                if (legL != null) legL.y -= (rig.hover() ? 5F : 0F) * k;
                if (legR != null) legR.y -= (rig.hover() ? 5F : 0F) * k;
            }
            case "draw" -> {
                // the hand draws a whole circle in the air, then stamps it
                float turn = (coiling ? coil : 1F) * Mth.TWO_PI, k = (coiling ? Math.min(1F, coil * 3F) : 1F) * back;
                if (armR != null) { armR.xRot -= (1.7F + 0.55F * Mth.cos(turn) - 0.9F * rel) * k; armR.zRot += 0.55F * Mth.sin(turn) * k; }
                if (armL != null) { armL.xRot -= 0.5F * k; armL.zRot -= 0.35F * k; }
                if (look != null) { look.xRot -= 0.15F * Mth.cos(turn) * k; look.yRot += 0.2F * Mth.sin(turn) * k; }
                if (body != null) { body.yRot += 0.15F * Mth.sin(turn) * k; body.xRot += 0.25F * rel * back; }
            }
            case "thrust", "bow" -> {
                // the arm goes back and shoots out with the point level; a bow hides it behind good manners
                float arm = coiling ? 0.7F * coil : (0.7F - 2.1F * rel) * back;
                boolean bow = style.equals("bow");
                if (armR != null) armR.xRot += arm;
                if (handR != null) {
                    handR.xRot -= arm;
                    handR.xRot -= (weaponPitch + 0.35F) * rel * back;      // and it comes up level, against the lean of the body
                }
                if (armL != null) { armL.xRot -= (coiling ? 0.9F * coil : 0.9F * (1F - rel)) * back; armL.zRot -= 0.5F * (coiling ? coil : 1F) * back; }
                if (body != null) {
                    body.xRot += coiling ? (bow ? 0.75F : -0.1F) * coil : ((bow ? 0.75F : -0.1F) * (1F - rel) + 0.35F * rel) * back;
                    body.yRot += coiling ? 0.35F * coil : (0.35F - 0.7F * rel) * back;
                }
                if (legL != null) legL.xRot -= rel * 0.7F * back;
                if (legR != null) legR.xRot += rel * 0.6F * back;
            }
            default -> {
                if (body != null) body.xRot += coiling ? -0.2F * coil : 0.3F * rel * back;
            }
        }
    }

    private void pincers(float open) {
        if (mandL != null) mandL.yRot -= open;
        if (mandR != null) mandR.yRot += open;
    }

    /** Each mob's signature move, picked by the parts it has. */
    /** Long breaths, the throat alight, both arms held out to whoever listens. */
    private void sing(float k, float age) {
        float swell = 0.5F + 0.5F * Mth.sin(age * 0.045F), sway = Mth.sin(age * 0.032F);
        if (body != null) { body.zRot += 0.05F * sway * k; body.xRot -= 0.05F * swell * k; }
        ModelPart look = neck != null ? neck : head;
        if (look != null) { look.xRot -= (0.10F + 0.16F * swell) * k; look.zRot -= 0.10F * sway * k; }
        if (jaw != null) jaw.xRot += (0.10F + 0.16F * swell + 0.03F * Mth.sin(age * 0.6F)) * k;
        if (armL != null) { armL.xRot -= (0.75F + 0.30F * swell) * k; armL.zRot -= (0.28F + 0.18F * swell) * k; }
        if (armR != null) { armR.xRot -= (0.75F + 0.30F * Mth.sin(age * 0.045F + 0.7F)) * k; armR.zRot += (0.28F + 0.18F * swell) * k; }
        if (sac != null) sac.xScale = sac.yScale = sac.zScale = 1F + (0.25F + 0.35F * swell) * k;
    }

    private void special(T e, float at, float age) {
        float t = ease(at / 8F) * (1F - ease((at - 30F) / 10F));
        ModelPart look = neck != null ? neck : head;
        if (sac != null && look != null && quadFront.length > 0) {
            // croak / swell / howl
            float k = 1F + 0.7F * t * (0.8F + 0.2F * Mth.sin(age * 0.8F));
            sac.xScale = sac.yScale = sac.zScale = k;
            look.xRot -= 0.4F * t;
        } else if (look != null && quadFront.length > 0) {
            // rear up and call (howl, roar, bellow)
            if (body != null) body.xRot -= 0.5F * t;
            for (ModelPart l : quadFront) l.xRot -= 1.0F * t;
            look.xRot -= 0.7F * t;
            if (jaw != null) jaw.xRot += 0.7F * t;
        } else if (armL != null && armR != null) {
            // raise both arms (taunt, rally, cast)
            armL.xRot -= 2.6F * t; armR.xRot -= 2.6F * t;
            armL.zRot += 0.4F * t; armR.zRot -= 0.4F * t;
            if (look != null) look.xRot -= 0.4F * t;
        } else if (body != null) {
            // spin in place (orbiters, wisps, the inkling writing a seal)
            body.yRot += at * 0.4F;
            body.y -= 2F * t;
        }
        if (wingL != null && wingR != null && !batWings) { wingL.zRot -= 1.0F * t; wingR.zRot += 1.0F * t; }
    }
}
