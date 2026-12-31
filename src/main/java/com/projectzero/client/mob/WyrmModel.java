package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmKind;
import com.projectzero.mobs.drake.habits.WyrmHabit;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * One animated rig for the winged wild kinds (DESIGN-DOCUMENT §26d, §26h), built in {@code tools/mobs/wyrms.py}
 * ({@link WyrmRigs}). Wyverns walk on their wing-arms, which arch high and reach ahead (unlike the Ember
 * Wyvern's own walk); drakes walk on four legs with the wings folded on the back. All of them breathe, look
 * round, lag their neck and tail through turns (the entity's spring chain), beat and glide in the air,
 * crawl on walls and ceilings (the renderer turns the whole body onto the surface), and swim.
 */
public class WyrmModel extends HierarchicalModel<AbstractWyrmEntity> {
    private final WyrmRigs.Rig rig;
    private final ModelPart root, body, hips, head, jaw;
    private final ModelPart[] neck, tail;
    private final Wing left, right;
    /** The Hailwing's second, shorter pair, folded on the back (null for every other kind). DESIGN §32d. */
    private final Wing leftRear, rightRear;
    private final Leg leftLeg, rightLeg;
    private final Leg leftFront, rightFront;

    /** Smoothed fold per entity (1 = wings folded on the ground). */
    private static final Map<AbstractWyrmEntity, float[]> FOLD = new WeakHashMap<>();
    private static final Map<AbstractWyrmEntity, float[]> CLIMB = new WeakHashMap<>();
    private static final Map<AbstractWyrmEntity, float[]> LOOM = new WeakHashMap<>();
    private static final float FOLDED_MEMBRANE_SHRINK = 0.85F;

    private record Panel(ModelPart inner, ModelPart edge, float out, int index) {}

    private static final class Wing {
        final float side;
        /** The wing-arm is two bones above the elbow and two below, so the folded arm bends in an even arch. */
        final ModelPart arm, arm2, forearm, fore2, hand, thumb;
        final ModelPart[] fingers, bones;
        final List<Panel> panels = new ArrayList<>();

        Wing(ModelPart body, String s, float side, WyrmRigs.Rig rig) {
            this.side = side;
            arm = body.getChild(s + "_wing_arm");
            arm2 = arm.getChild(s + "_wing_arm2");
            forearm = arm2.getChild(s + "_wing_forearm");
            fore2 = forearm.getChild(s + "_wing_fore2");
            hand = fore2.getChild(s + "_wing_hand");
            thumb = hand.getChild(s + "_thumb");
            bones = new ModelPart[]{arm, arm2, forearm, fore2, hand};
            fingers = new ModelPart[rig.fingers()];
            for (int k = 0; k < fingers.length; k++) fingers[k] = hand.getChild(s + "_finger_" + k);
            for (int i = 0; i < rig.panels().length; i++) {
                String name = s + "_" + rig.panels()[i];
                ModelPart owner = owner(rig.panelOwner()[i]);
                ModelPart inner = owner.getChild(name);
                panels.add(new Panel(inner, inner.getChild(name + "_edge"), rig.panelOut()[i], i));
            }
        }

        private ModelPart owner(String bone) {
            return switch (bone) {
                case "wing_arm" -> arm;
                case "wing_arm2" -> arm2;
                case "wing_forearm" -> forearm;
                case "wing_fore2" -> fore2;
                default -> fingers[Integer.parseInt(bone.substring("finger_".length()))];
            };
        }
    }

    private record Leg(ModelPart thigh, ModelPart shin, ModelPart ankle, ModelPart foot) {}

    public WyrmModel(ModelPart root, WyrmRigs.Rig rig) {
        this.rig = rig;
        this.root = root;
        body = root.getChild("body");
        hips = body.getChild("hips");
        neck = new ModelPart[rig.necks()];
        ModelPart p = body;
        for (int i = 0; i < neck.length; i++) {
            p = p.getChild("neck" + (i + 1));
            neck[i] = p;
        }
        head = p.getChild("head");
        jaw = head.getChild("jaw");
        tail = new ModelPart[rig.tails()];
        p = hips;
        for (int i = 0; i < tail.length; i++) {
            p = p.getChild("tail" + (i + 1));
            tail[i] = p;
        }
        left = new Wing(body, "left", 1F, rig);
        right = new Wing(body, "right", -1F, rig);
        if (rig.rearWings()) {
            leftRear = new Wing(body, "left_rear", 1F, rig);
            rightRear = new Wing(body, "right_rear", -1F, rig);
        } else {
            leftRear = rightRear = null;
        }
        leftLeg = hindLeg(hips, "left");
        rightLeg = hindLeg(hips, "right");
        if (rig.drake()) {
            leftFront = frontLeg(body, "left");
            rightFront = frontLeg(body, "right");
        } else {
            leftFront = rightFront = null;
        }
        collect();
        saddle = body.hasChild("saddle") ? body.getChild("saddle") : null;
        bell = body.hasChild("bell") ? body.getChild("bell") : null;
        ModelPart last = neck[neck.length - 1], before = neck[Math.max(0, neck.length - 2)];
        cowls = last.hasChild("left_cowl") ? new ModelPart[]{last.getChild("left_cowl"), last.getChild("right_cowl"),
                before.getChild("left_cowl_back"), before.getChild("right_cowl_back")} : null;
        float[] low = {0F};
        body.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, index, cube) -> {
            if (path.isEmpty()) low[0] = Math.max(low[0], cube.maxY);
        });
        belly = low[0];
    }

    /** Parts only some kinds have: the saddle (shown when worn), the Bellmane's bell, the Suncowl's hood. */
    private final @Nullable ModelPart saddle, bell;
    private final ModelPart @Nullable [] cowls;
    /** The underside of the trunk, below the body's own joint. */
    private final float belly;

    private static Leg hindLeg(ModelPart hips, String s) {
        ModelPart thigh = hips.getChild(s + "_thigh");
        ModelPart shin = thigh.getChild(s + "_shin");
        ModelPart ankle = shin.getChild(s + "_ankle");
        return new Leg(thigh, shin, ankle, ankle.getChild(s + "_foot"));
    }

    private static Leg frontLeg(ModelPart body, String s) {
        ModelPart up = body.getChild(s + "_front_leg");
        ModelPart shin = up.getChild(s + "_front_shin");
        return new Leg(up, shin, shin.getChild(s + "_front_foot"), null);
    }

    /** Parts whose size differs from one animal to the next (WyrmGenes). */
    private final List<ModelPart> horns = new ArrayList<>(), spines = new ArrayList<>(), frills = new ArrayList<>(),
            fans = new ArrayList<>();
    private int tint = -1;

    private void collect() {
        for (ModelPart part : root.getAllParts().toList()) {
            for (String side : new String[]{"left", "right"}) {
                add(horns, part, side + "_horn", side + "_ear");
                add(frills, part, side + "_frill");
                if (!part.hasChild(side + "_horn")) for (int i = 0; i < 6; i++) add(horns, part, side + "_horn_" + i, side + "_crystal_" + i);
            }
            add(frills, part, "nape_frill", "crest", "beard");
            add(fans, part, "tail_fan_upper", "tail_fan_lower", "tail_fan_side");
            add(spines, part, "hip_spine");
            for (int i = 0; i < 9; i++) {
                add(spines, part, "back" + i + "_spine", "neck" + i + "_spine", "tail" + i + "_spine");
                add(fans, part, "tail_crystal_" + i);
            }
        }
    }

    private static void add(List<ModelPart> to, ModelPart owner, String... names) {
        for (String n : names) if (owner.hasChild(n)) to.add(owner.getChild(n));
    }

    private void applyGenes(com.projectzero.mobs.drake.WyrmGenes g) {
        tint = g.tint();
        for (ModelPart h : horns) grow(h, g.horns(), g.horns());
        for (ModelPart s : spines) grow(s, 0.85F + 0.15F * g.spines(), g.spines());
        for (ModelPart f : frills) grow(f, g.frill(), g.frill());
        for (ModelPart f : fans) grow(f, g.fan(), g.fan());
    }

    private static void grow(ModelPart part, float across, float up) {
        part.xScale = across;
        part.yScale = up;
        part.zScale = across;
    }

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vc,
                               int light, int overlay, int color) {
        super.renderToBuffer(pose, vc, light, overlay, net.minecraft.util.FastColor.ARGB32.multiply(color, tint));
    }

    public WyrmRigs.Rig rig() {
        return rig;
    }

    /** Where the breath leaves the jaws, as drawn this frame. */
    public void recordMouth(AbstractWyrmEntity e, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.world.phys.Vec3 camPos) {
        pose.pushPose();
        body.translateAndRotate(pose);
        for (ModelPart n : neck) n.translateAndRotate(pose);
        head.translateAndRotate(pose);
        jaw.translateAndRotate(pose);
        org.joml.Vector4f at = new org.joml.Vector4f(0F, -1F / 16F, -7.5F / 16F, 1F);
        pose.last().pose().transform(at);
        pose.popPose();
        e.breath().drewMouth(camPos.add(at.x, at.y, at.z), System.nanoTime());
    }

    /** The animated torso the rider sits on (client/mount/RiderSync). */
    public ModelPart bodyPart() {
        return body;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** 0..1 fold of the wings, eased per entity (1 on the ground, 0 in the air). */
    public static float fold(AbstractWyrmEntity e, float ageInTicks) {
        float[] f = FOLD.computeIfAbsent(e, k -> new float[]{1F, ageInTicks});
        WyrmKind.MoveState ms = e.moveState();
        float target = switch (ms) {
            case FLYING, GLIDING -> 0F;
            case SWIMMING -> 0.45F;
            default -> 1F;
        };
        float dt = Mth.clamp(ageInTicks - f[1], 0F, 5F);
        f[1] = ageInTicks;
        f[0] += (target - f[0]) * (1F - (float) Math.pow(0.86F, dt));
        return f[0];
    }

    /** 0..1 blend into the climbing crawl, eased per entity so grabbing a wall and topping out flow. */
    private static float climbBlend(AbstractWyrmEntity e, float ageInTicks) {
        float[] c = CLIMB.computeIfAbsent(e, k -> new float[]{0F, ageInTicks});
        boolean on = e.moveState() == WyrmKind.MoveState.CLIMBING;
        float dt = Mth.clamp(ageInTicks - c[1], 0F, 5F);
        c[1] = ageInTicks;
        c[0] += ((on ? 1F : 0F) - c[0]) * (1F - (float) Math.pow(on ? 0.72F : 0.82F, dt));
        return c[0];
    }

    /** 0..1 blend into the menace loom (DESIGN §32j), eased per entity so rearing up and settling flow. */
    private static float loomBlend(AbstractWyrmEntity e, float ageInTicks) {
        float[] c = LOOM.computeIfAbsent(e, k -> new float[]{0F, ageInTicks});
        boolean on = e.habit() == com.projectzero.mobs.drake.habits.WyrmHabit.THREAT_LOOM;
        float dt = Mth.clamp(ageInTicks - c[1], 0F, 5F);
        c[1] = ageInTicks;
        c[0] += ((on ? 1F : 0F) - c[0]) * (1F - (float) Math.pow(on ? 0.80F : 0.88F, dt));
        return c[0];
    }

    @Override
    public void setupAnim(AbstractWyrmEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        pose(e, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        CreatureLife.animate(root, e, ageInTicks, netHeadYaw, headPitch);
        Mood m = MOOD.get(e);
        if (m != null && m.sleep > 0.05F && e.deathTime == 0) CreatureLife.shut(root, m.sleep);
    }

    private void pose(AbstractWyrmEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        applyGenes(e.genes());
        float partial = ageInTicks - e.tickCount;
        if (saddle != null) saddle.visible = e.isSaddled();
        Mood mood = mood(e, ageInTicks, limbSwingAmount);
        float fold = fold(e, ageInTicks);
        float open = 1F - fold;
        WyrmKind.MoveState ms = e.moveState();
        boolean gliding = ms == WyrmKind.MoveState.GLIDING;
        boolean climbing = ms == WyrmKind.MoveState.CLIMBING;
        boolean perched = ms == WyrmKind.MoveState.PERCHED;
        float walk = Mth.clamp(limbSwingAmount * 1.6F, 0F, 1F);

        // ---- breathing and idle looking round
        float breathOut = CreatureLife.breath(e, ageInTicks);
        body.xRot += breathOut * 0.025F;
        body.y -= (breathOut * 0.5F + 0.5F) * 0.4F * fold;
        neck[0].xRot -= breathOut * 0.02F;
        float still = fold * (1F - walk) * (1F - mood.hold);
        float look = Mth.sin(ageInTicks * 0.021F + e.getId()) * Mth.sin(ageInTicks * 0.013F) * 0.5F * still;
        float yaw = netHeadYaw * Mth.DEG_TO_RAD, pitch = headPitch * Mth.DEG_TO_RAD;
        float springYaw = e.neckYaw(partial) * Mth.DEG_TO_RAD, springPitch = e.neckPitch(partial) * Mth.DEG_TO_RAD;
        float share = 1F / (neck.length + 1);
        for (int i = 0; i < neck.length; i++) {
            neck[i].yRot += (yaw + look) * share - springYaw * 0.35F * (1F - i * 0.2F);
            neck[i].xRot -= springPitch * 0.2F;
        }
        head.yRot += (yaw + look) * share;
        head.zRot += look * 0.12F;
        head.xRot += pitch * 0.5F;
        neck[neck.length - 1].xRot += pitch * 0.3F;
        jaw.xRot += 0.008F + Mth.sin(ageInTicks * 0.09F) * 0.008F;   // mouth stays shut at rest
        if (perched) {
            // perched on a peak: neck up and alert, slow tail sway
            neck[0].xRot -= 0.25F;
            head.xRot += 0.2F;
        }

        // ---- wings: folded into walking arms (wyverns) or onto the back (drakes); beat or glide in the air
        // The air on the wings and tail (shared AeroState, owner 2026-12-19): the beat's size and speed wind up
        // and down with the effort instead of switching, and the wings tuck, flare, bend and steer.
        com.projectzero.mobs.flight.AeroState aero = e.aero();
        float effort = aero.effort(partial), dive = aero.tuck(partial) * open, flare = aero.flare(partial) * open;
        float aTurn = aero.turn(partial), aRoll = aero.roll(partial), aPull = aero.pull(partial);
        float aSlip = aero.slip(partial), aGust = aero.gust(partial), gear = aero.gear(partial);
        float kick = aero.kick(partial), impact = aero.impact(partial);
        float beatScale = rig.drake() ? 0.8F : 1F;           // heavy drakes beat slower and deeper
        float p = open > 0.05F ? aero.phase(partial) * beatScale : ageInTicks * (rig.drake() ? 0.26F : 0.32F);
        float flapAmp = open * Mth.lerp(effort, 0.06F, 0.64F) * (1F - dive * 0.85F) * (1F - flare * 0.3F) + open * kick * 0.25F;
        body.y += impact * 1.6F * fold;
        body.xRot -= flare * 0.35F * (1F - (e.isFreeFlying() ? 1F : 0F));
        float gait = limbSwing * (rig.drake() ? 0.45F : 0.55F);
        float stride = Mth.cos(gait) * limbSwingAmount;
        float[] f = rig.fold();
        // the menace loom half-opens the folded wings (a mantle of membrane), the arms stay planted
        float loom = smooth(loomBlend(e, ageInTicks)) * fold;
        for (Wing w : new Wing[]{left, right}) {
            float s = w.side;
            // basking, startled or preening it opens the wings on the ground as well
            float wide = (s > 0 ? mood.wideLeft : mood.wideRight) * fold;
            float wingFold = fold * (1F - 0.4F * loom) * (1F - wide);
            float armFold = fold * (rig.drake() ? 1F - wide : 1F - wide * mood.lie);
            // fold layout: arm, arm2, forearm, fore2, hand (xyz each), thumb x; fitted for the left wing
            ModelPart[] bones = w.bones;
            for (int b = 0; b < bones.length; b++) {
                // the arm itself keeps its planted fold; the bones past the elbow open up
                float bf = b < 2 ? armFold : wingFold;
                bones[b].xRot += f[b * 3] * bf;
                bones[b].yRot += s * f[b * 3 + 1] * bf;
                bones[b].zRot += s * f[b * 3 + 2] * bf;
            }
            w.arm.zRot += s * wide * 0.12F;                      // the tips rest on the ground
            w.thumb.xRot += f[15] * fold;
            for (int k = 0; k < w.fingers.length; k++) w.fingers[k].yRot += s * rig.foldFingers()[k] * wingFold;

            // the beat rolls out along the arm as a wave, each bone a little behind the one before
            // working hard, the wings all but meet over the back before the drive down
            w.arm.zRot += s * (Mth.sin(p) + 0.25F) * flapAmp * (0.8F + 0.45F * effort);
            // on the way up the wrist folds and the tips trail, so the wing slips through the air it just pushed
            float up1 = Math.max(0F, -Mth.cos(p - 0.35F)) * flapAmp;
            w.arm.yRot -= s * up1 * 0.18F;
            w.forearm.yRot -= s * up1 * 0.50F;
            w.hand.yRot += s * up1 * 0.62F;
            w.arm2.zRot += s * Mth.sin(p - 0.35F) * flapAmp * 0.25F;
            w.forearm.zRot += s * Mth.sin(p - 0.7F) * flapAmp * 0.4F;
            w.fore2.zRot += s * Mth.sin(p - 1.0F) * flapAmp * 0.25F;
            w.hand.zRot += s * Mth.sin(p - 1.3F) * flapAmp * 0.4F;
            for (int k = 0; k < w.fingers.length; k++) {
                w.fingers[k].zRot += s * Mth.sin(p - 1.6F - k * 0.3F) * flapAmp * 0.12F;
            }
            // dive: sweep the wings back and fold the tips in; flare: swing forward and cup the air
            w.arm.yRot -= s * dive * 0.8F;
            w.arm.zRot -= s * dive * 0.3F;
            w.forearm.yRot -= s * dive * 0.6F;
            w.hand.yRot += s * dive * 0.8F;
            w.arm.yRot += s * flare * 0.5F;
            w.arm.zRot -= s * flare * 0.28F;
            // each wing in the air: the rising wing of a roll pushes harder, the outside wing of a turn reaches
            // and the inside one draws in, tips bend up in a hard pull, gusts lift the span
            float outside = s * aTurn;
            w.arm.zRot -= s * (aRoll * s * 0.22F + aGust * 0.05F) * open;
            w.arm.yRot += s * (outside * 0.12F - Math.max(0F, s * aSlip) * 0.15F) * open;
            w.forearm.yRot += s * outside * 0.1F * open;
            w.hand.zRot -= s * aPull * 0.2F * open;
            w.fore2.zRot -= s * aPull * 0.1F * open;
            for (Panel pn : w.panels) {
                float beat = Mth.cos(p - pn.out() * 0.5F) * flapAmp * (0.15F + 0.2F * pn.out());
                float fill = (0.08F + 0.1F * pn.out()) + flare * 0.3F + aPull * 0.08F + aGust * 0.06F * pn.out()
                        // the skin between the fingers breathes: each field fills and sags in its own time
                        + Mth.sin(ageInTicks * 0.055F + pn.index() * 1.9F + s) * (0.035F + 0.03F * pn.out()) * (1F - dive);
                pn.inner().xRot += fill * open + beat - fold * 0.05F;
                pn.inner().zScale = 1F - wingFold * FOLDED_MEMBRANE_SHRINK;
                pn.edge().xRot += Mth.sin(ageInTicks * (1.3F + 0.8F * aGust) + pn.index() * 1.7F)
                        * (0.04F + 0.04F * aGust + 0.05F * flare) * open
                        + Mth.cos(p - pn.out() * 0.5F - 0.6F) * flapAmp * 0.2F;
            }
            if (!rig.drake()) {
                // Wing-arm crawl: the arched arm swings from the shoulder, lifts the wrist as it reaches,
                // plants the thumb claw and pushes back; diagonal to the hind leg on its side. Climbing
                // uses the same crawl with a longer reach.
                float reach = -s * Mth.cos(gait) * limbSwingAmount * fold * (climbing ? 1.3F : 1F);
                float up = Math.max(0F, s * Mth.sin(gait)) * limbSwingAmount * fold;
                preRotate(w.arm, -reach * 0.5F, -s * (up * 0.35F + breathOut * 0.03F));
                w.thumb.xRot -= up * 0.45F;
            } else {
                // Drakes keep the folded wings still against the back; a small settle with each step.
                w.arm.zRot -= s * Math.abs(Mth.sin(gait)) * limbSwingAmount * 0.05F * fold;
            }
        }

        // ---- the rear pair (Hailwing, DESIGN §32d): folded flat on the back like a drake's on the ground; in
        // the air it beats a quarter cycle behind the front pair with a shorter stroke, so lift never stops, and
        // sweeps back a little so the two pairs don't overlap. In a glide all four lock flat. The loom half
        // opens it too.
        if (leftRear != null) {
            float[] rf = rig.rearFold(), rff = rig.rearFoldFingers();
            float rearFold = fold * (1F - 0.35F * loom) * (1F - Math.min(mood.wideLeft, mood.wideRight));
            float rp = p - Mth.HALF_PI;
            float rAmp = flapAmp * 0.75F;
            for (Wing w : new Wing[]{leftRear, rightRear}) {
                float s = w.side;
                ModelPart[] bones = w.bones;
                for (int b = 0; b < bones.length; b++) {
                    bones[b].xRot += rf[b * 3] * rearFold;
                    bones[b].yRot += s * rf[b * 3 + 1] * rearFold;
                    bones[b].zRot += s * rf[b * 3 + 2] * rearFold;
                }
                w.thumb.xRot += rf[15] * rearFold;
                for (int k = 0; k < w.fingers.length; k++) w.fingers[k].yRot += s * rff[k] * rearFold;
                w.arm.yRot -= s * 0.35F * open;                       // swept back behind the front pair
                w.arm.zRot += s * (Mth.sin(rp) + 0.2F) * rAmp * 0.8F;
                w.forearm.zRot += s * Mth.sin(rp - 0.7F) * rAmp * 0.4F;
                w.hand.zRot += s * Mth.sin(rp - 1.3F) * rAmp * 0.4F;
                for (int k = 0; k < w.fingers.length; k++) {
                    w.fingers[k].zRot += s * Mth.sin(rp - 1.6F - k * 0.3F) * rAmp * 0.12F;
                }
                w.arm.yRot -= s * dive * 0.9F;                        // tucked tight in a dive
                w.hand.yRot += s * dive * 0.8F;
                w.arm.zRot -= s * (aRoll * s * 0.18F) * open;
                for (Panel pn : w.panels) {
                    float beat = Mth.cos(rp - pn.out() * 0.5F) * rAmp * (0.15F + 0.2F * pn.out());
                    pn.inner().xRot += (0.08F + 0.1F * pn.out() + flare * 0.25F) * open + beat - rearFold * 0.05F;
                    pn.inner().zScale = 1F - rearFold * FOLDED_MEMBRANE_SHRINK;
                    pn.edge().xRot += Mth.sin(ageInTicks * 1.4F + pn.index() * 1.3F) * 0.04F * open
                            + Mth.cos(rp - pn.out() * 0.5F - 0.6F) * rAmp * 0.2F;
                }
            }
        }

        // ---- legs: tucked in flight, reaching down to land, kicking straight on the takeoff spring
        float tuck = open * (0.9F - 0.75F * gear - 0.5F * kick);
        stepLeg(leftLeg, stride * fold, tuck);
        stepLeg(rightLeg, -stride * fold, tuck);
        if (rig.drake()) {
            // diagonal gait: the front leg moves with the opposite hind leg
            stepFront(leftFront, -stride * fold, tuck);
            stepFront(rightFront, stride * fold, tuck);
        }
        body.y += Math.abs(Mth.sin(gait)) * limbSwingAmount * 0.6F * fold;
        float roll = Mth.sin(gait) * limbSwingAmount * 0.06F * fold;
        body.zRot += roll;
        neck[0].zRot -= roll * 0.6F;

        // ---- climbing crawl (owner 2026-12-14: climbing needs its own animation). A lizard-like sprawl flat
        // against the stone: limbs splayed out to the sides and bent, the body pressed in and swinging side to
        // side with each diagonal reach, head raised along the climb, tail sweeping as a counterweight.
        // Wyverns pull with the wing-wrist claws spread wide; drakes with all four legs.
        float cl = climbBlend(e, ageInTicks);
        if (cl > 0.001F) {
            float cs = smooth(cl);
            float move = Mth.clamp(limbSwingAmount * 2.2F, 0F, 1F);
            float g = limbSwing * (rig.drake() ? 0.5F : 0.6F);
            float sw = Mth.sin(g), cw = Mth.cos(g);
            body.y += 1.6F * cs;                                     // pressed to the surface
            body.xRot -= 0.06F * cs;
            body.yRot += sw * 0.16F * move * cs;                     // spine swings into each reach
            body.zRot += cw * 0.05F * move * cs;
            neck[0].xRot -= 0.3F * cs;                               // head up the climb, eyes on the next hold
            neck[0].yRot -= sw * 0.12F * move * cs;
            head.xRot += 0.18F * cs;
            // hind legs: splay out and fold at the knee; the diagonal pair pushes while the other reaches
            for (int k = 0; k < 2; k++) {
                Leg leg = k == 0 ? leftLeg : rightLeg;
                float side = k == 0 ? 1F : -1F;
                float phase = side * cw;                             // + reaching forward, - pushing back
                float lift = Math.max(0F, side * sw);                // off the stone while it reaches
                leg.thigh().zRot -= side * (0.95F + 0.25F * lift * move) * cs;
                leg.thigh().xRot += (-0.35F - 0.55F * phase * move) * cs;
                leg.thigh().yRot += side * 0.25F * phase * move * cs;
                leg.shin().xRot -= (0.55F + 0.3F * lift * move) * cs;
                leg.ankle().xRot += (0.45F + 0.2F * phase * move) * cs;
                leg.foot().xRot += 0.3F * cs;                        // toes flat on the stone
            }
            if (rig.drake()) {
                for (int k = 0; k < 2; k++) {
                    Leg leg = k == 0 ? leftFront : rightFront;
                    float side = k == 0 ? 1F : -1F;
                    float phase = -side * cw;                        // diagonal to the hind leg on its side
                    float lift = Math.max(0F, -side * sw);
                    leg.thigh().zRot -= side * (0.9F + 0.3F * lift * move) * cs;
                    leg.thigh().xRot += (-0.5F - 0.6F * phase * move) * cs;
                    leg.shin().xRot += (0.6F + 0.35F * lift * move) * cs;
                    leg.ankle().xRot -= 0.35F * cs;
                }
            }
            for (Wing w : new Wing[]{left, right}) {
                float s = w.side;
                if (!rig.drake()) {
                    // wing-arms spread wide and forward, wrists hooked over the next hold
                    float reachW = -s * cw * move;
                    float liftW = Math.max(0F, -s * sw) * move;
                    preRotate(w.arm, (-0.25F - reachW * 0.35F) * cs, -s * (0.35F + liftW * 0.3F) * cs);
                    w.forearm.yRot -= s * 0.2F * cs;
                    w.thumb.xRot -= (0.3F + liftW * 0.4F) * cs;
                } else {
                    // drakes tuck the folded wings flat so they don't catch on the stone
                    w.arm.zRot += s * 0.08F * cs;
                }
            }
            for (int i = 0; i < tail.length; i++) {
                float t = (i + 1) / (float) tail.length;
                tail[i].yRot -= Mth.sin(g - 1.2F - i * 0.55F) * (0.08F + 0.1F * t) * move * cs;
                tail[i].xRot += 0.05F * cs;                          // laid along the surface
            }
        }

        // ---- the menace loom (DESIGN §32j, owner reference 2026-12-21): reared up over the threat on the
        // planted wing-arms (wyverns) or front legs (drakes), wings mantled, neck high and curled down at the
        // threat like a hook, jaws open with a tremble, slow side-to-side weave, tail raised and lashing.
        if (loom > 0.001F) {
            float weave = Mth.sin(ageInTicks * 0.16F + e.getId()) * loom;
            body.xRot -= (rig.drake() ? 0.22F : 0.38F) * loom;
            body.y -= (rig.drake() ? 1.2F : 2.4F) * loom;
            for (int i = 0; i < neck.length; i++) {
                float t = i / (float) Math.max(1, neck.length - 1);
                neck[i].xRot -= (0.42F - 0.6F * t) * loom;            // base rises, tip hooks down
                neck[i].yRot += weave * 0.09F;
            }
            head.xRot += 0.35F * loom;
            head.zRot -= weave * 0.08F;
            jaw.xRot += (0.38F + Mth.sin(ageInTicks * 1.9F) * 0.035F) * loom;
            for (Wing w : new Wing[]{left, right}) {
                w.arm.yRot += w.side * 0.18F * loom;                   // shoulders wide
                w.hand.zRot -= w.side * 0.35F * loom;                  // membrane hood raised
                w.thumb.xRot -= 0.3F * loom;                           // claws flexed into the ground
            }
            if (rig.drake()) {
                leftFront.thigh().xRot -= 0.3F * loom;
                rightFront.thigh().xRot -= 0.3F * loom;
            }
            leftLeg.thigh().xRot += 0.25F * loom;                     // hind legs braced under the rear
            rightLeg.thigh().xRot += 0.25F * loom;
            for (int i = 0; i < tail.length; i++) {
                float t = (i + 1) / (float) tail.length;
                tail[i].xRot -= 0.1F * loom * (1F - t);
                tail[i].yRot += Mth.sin(ageInTicks * 0.35F - i * 0.7F) * 0.09F * t * loom;
            }
        }

        // ---- tail: idle wave + the entity's spring chain through turns and climbs
        // The beat runs down it as a whip wave and bites the air (AeroState.tailBeat); in a glide it lies flat.
        float tailDrive = Mth.clamp(flapAmp / 0.6F, 0F, 1.15F) * open;
        body.y -= com.projectzero.mobs.flight.AeroState.heave(p, flapAmp * open);
        for (int i = 0; i < tail.length; i++) {
            int link = Math.min(i, AbstractWyrmEntity.TAIL_SPRING_LINKS - 1);
            float t = (i + 1) / (float) tail.length;
            // in the air the tail rudders against turns and slips, streamlines in a dive, drops as a brake
            tail[i].yRot += Mth.sin(ageInTicks * 0.09F - i * 0.55F) * (0.04F + 0.05F * t) * (1F - dive * 0.7F)
                    + e.tailYaw(link, partial) * Mth.DEG_TO_RAD * 0.25F
                    + (-aTurn * 0.16F - aSlip * 0.10F) * (0.4F + t) * open;
            tail[i].xRot += e.tailPitch(link, partial) * Mth.DEG_TO_RAD * 0.15F - 0.04F * open
                    + com.projectzero.mobs.flight.AeroState.tailBeat(i, tail.length, p, tailDrive)
                    + (flare * 0.16F - dive * 0.05F + aPull * 0.05F) * open;
            // the fan banks with the rudder and turns edge-on between drives
            tail[i].zRot += (aRoll * 0.05F - aTurn * 0.09F) * t * open
                    + com.projectzero.mobs.flight.AeroState.tailTwist(i, tail.length, p, tailDrive);
            if (climbing) tail[i].yRot += Mth.sin(gait - i * 0.6F) * limbSwingAmount * 0.12F;
        }

        habitPose(e, mood, ageInTicks, partial, limbSwing, limbSwingAmount, fold);
        ornaments(e, mood, ageInTicks, partial, gait, limbSwingAmount, loom);

        // ---- swimming: rows with half-open wings, sculls with the tail, head held up
        if (ms == WyrmKind.MoveState.SWIMMING) {
            float st = ageInTicks * 0.22F;
            for (Wing w : new Wing[]{left, right}) {
                w.arm.zRot -= w.side * (0.25F + 0.2F * Mth.sin(st));
                w.arm.yRot += w.side * 0.3F * Mth.cos(st);
            }
            for (int i = 0; i < tail.length; i++) tail[i].yRot += Mth.sin(st * 1.4F - i * 0.7F) * (0.10F + 0.05F * i);
            neck[0].xRot -= 0.3F;
            head.xRot += 0.2F;
        }

        // ---- attacks, from the synced phase: coil on the wind-up, snap on the strike
        float blow = e.breath().pose(partial);
        if (blow > 0.01F) {
            // The rider's held breath: neck thrown straight, jaw wide and shuddering, the body pushed back by it.
            float shudder = Mth.sin(ageInTicks * 2.1F) * 0.05F + Mth.sin(ageInTicks * 3.7F) * 0.025F;
            for (int i = 0; i < neck.length; i++) {
                neck[i].xRot += (i == 0 ? -0.08F : 0.34F / Math.max(1, neck.length - 1) + shudder * 0.4F) * blow;
            }
            head.xRot += (-0.12F + shudder * 0.6F) * blow;
            head.zRot += Mth.sin(ageInTicks * 0.55F) * 0.06F * blow;
            jaw.xRot += (0.95F + shudder) * blow;
            body.xRot -= (0.07F + shudder * 0.2F) * blow;
            body.z += 1.6F * blow;
            for (ModelPart t : tail) t.xRot += 0.04F * blow * open;
        }
        String id = e.syncedAttackId();
        if (id == null || id.isEmpty()) return;
        EnemyAttackPhase phase = e.syncedAttackPhase();
        float tick = e.syncedPhaseTick() + partial;
        float coil = 0F, strike = 0F;
        switch (phase) {
            case WINDUP, SIGNAL -> coil = Mth.clamp(tick / 8F, 0F, 1F);
            case STRIKE -> strike = Mth.clamp(tick / 3F, 0F, 1F);
            case END_POSE -> strike = 1F;
            case RECOVER -> strike = Mth.clamp(1F - tick / 10F, 0F, 1F);
            default -> { }
        }
        coil = smooth(coil);
        float held = phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE ? 1F : 0F;
        if (id.contains("breath")) {
            // The breath: the neck folds back into an S while the chest fills and the wings brace; then it whips
            // straight, the jaw drops open, and the whole body shudders and is pushed back while it blows.
            float shake = Mth.sin(ageInTicks * 2.4F) * 0.035F * held;
            for (int i = 0; i < neck.length; i++) {
                float t = i / (float) Math.max(1, neck.length - 1);
                neck[i].xRot += (-0.55F + 0.75F * t) * coil + (0.24F - 0.10F * t) * strike + shake;
            }
            head.xRot += -0.25F * coil + 0.12F * strike;
            jaw.xRot += 0.30F * coil + (0.95F + shake * 2F) * strike;
            body.xRot -= 0.14F * coil + 0.10F * strike;
            body.z += 2.2F * strike - 1.0F * coil;
            for (Wing w : new Wing[]{left, right}) {
                w.arm.yRot += w.side * (0.35F * coil + 0.2F * strike) * open;
                w.arm.zRot -= w.side * 0.22F * coil * open;
            }
            for (int i = 0; i < tail.length; i++) tail[i].xRot += (0.06F * coil - 0.10F * strike) * open;
        } else if (id.startsWith("dive")) {
            // hang for a heartbeat with the wings thrown up, then fold and fall; claws come through at the end
            for (Wing w : new Wing[]{left, right}) {
                w.arm.zRot -= w.side * 0.75F * coil;
                w.arm.yRot -= w.side * 0.85F * strike;
                w.forearm.yRot -= w.side * 0.6F * strike;
                w.hand.yRot += w.side * 0.8F * strike;
            }
            body.xRot += 0.35F * strike - 0.3F * coil;
            neck[0].xRot += 0.15F * coil - 0.2F * strike;
            jaw.xRot += 0.6F * strike;
            leftLeg.thigh().xRot -= 1.1F * strike;
            rightLeg.thigh().xRot -= 1.1F * strike;
            for (int i = 0; i < tail.length; i++) tail[i].xRot += (0.10F * coil - 0.03F * strike);
        } else if (id.contains("shriek") || id.contains("spit") || id.contains("bite")) {
            // neck draws back with the jaw creeping open, then thrusts forward with the jaw wide
            neck[0].xRot -= 0.35F * coil - 0.25F * strike;
            if (neck.length > 1) neck[1].xRot -= 0.25F * coil - 0.3F * strike;
            head.xRot += 0.15F * coil + 0.1F * strike;
            jaw.xRot += 0.35F * coil + (id.contains("bite") ? 0.6F * strike * (1F - strike) * 2F : 0.9F * strike);
            body.xRot -= 0.08F * coil;
            if (id.startsWith("rider")) {
                // the jaws come in from one side, then the other, with the head rolled over
                float side = id.contains("left") ? 1F : -1F;
                for (int i = 0; i < Math.min(2, neck.length); i++) neck[i].yRot += side * (0.30F * coil - 0.26F * strike);
                head.yRot += side * (-0.15F * coil - 0.25F * strike);
                head.zRot += side * (0.25F * coil - 0.45F * strike);
            }
            if (id.contains("shriek")) head.zRot += Mth.sin(ageInTicks * 2.3F) * 0.06F * strike;
        } else if (id.startsWith("bell") || id.startsWith("cowl") || id.startsWith("vent")) {
            // up on its hind legs with the chest out, then the forefeet come down and everything lets go at once
            float shake = Mth.sin(ageInTicks * 2.2F) * 0.05F * held;
            body.xRot -= 0.34F * coil - 0.10F * strike;
            body.y -= 2.0F * coil - 1.0F * strike;
            for (int i = 0; i < neck.length; i++) {
                float t = i / (float) Math.max(1, neck.length - 1);
                neck[i].xRot += (-0.30F + 0.50F * t) * coil + (0.10F - 0.05F * t) * strike + shake;
            }
            jaw.xRot += 0.15F * coil + (0.85F + shake) * strike;
            if (rig.drake()) {
                leftFront.thigh().xRot -= 0.55F * coil;
                rightFront.thigh().xRot -= 0.40F * coil;
                leftFront.shin().xRot -= 0.4F * coil;
                rightFront.shin().xRot -= 0.3F * coil;
            }
            for (int i = 0; i < tail.length; i++) tail[i].xRot += (0.05F * coil - 0.09F * strike) * (1F - i * 0.06F);
        } else if (id.contains("claw") && rig.drake()) {
            // one paw goes up and back with the weight on the other, and comes across
            boolean second = id.endsWith("2");
            Leg paw = second ? rightFront : leftFront;
            float side = second ? -1F : 1F;
            paw.thigh().xRot += -1.15F * coil - 0.75F * strike;
            paw.thigh().zRot += side * (-0.55F * coil + 0.65F * strike);
            paw.shin().xRot += 0.35F * coil - 0.25F * strike;
            paw.ankle().xRot += 0.6F * coil - 0.35F * strike;
            body.yRot += side * (-0.16F * coil + 0.24F * strike);
            body.zRot += side * (0.10F * coil - 0.08F * strike);
            for (ModelPart n : neck) n.yRot += side * (0.10F * coil - 0.12F * strike) / neck.length * 2F;
            jaw.xRot += 0.2F * coil + 0.4F * strike;
        } else if (id.startsWith("tail")) {
            for (int i = 0; i < tail.length; i++) {
                float lag = Mth.clamp(strike * 1.6F - i * 0.12F, 0F, 1F);
                tail[i].yRot += -0.35F * coil * (1F - i * 0.08F) + 0.45F * lag * (1F - i * 0.05F);
                if (id.contains("slam")) tail[i].xRot += -0.25F * coil + 0.35F * lag;
            }
            body.yRot += 0.25F * coil - 0.3F * strike;
        } else if (id.contains("horn_charge")) {
            // head down, horns forward
            neck[0].xRot += 0.35F * (coil + strike);
            head.xRot += 0.25F * (coil + strike);
            body.xRot += 0.08F * strike;
        } else if (id.contains("buffet")) {
            for (Wing w : new Wing[]{left, right}) {
                w.arm.zRot -= w.side * (0.6F * coil - 1.1F * strike);
                w.arm.yRot += w.side * 0.4F * coil;
            }
            body.xRot -= 0.3F * coil;
        } else {
            // pounce, drop, dive, rock throw: crouch and coil, then spring with claws and jaws forward
            body.xRot -= 0.25F * coil - 0.3F * strike;
            body.y += 1.5F * coil;
            jaw.xRot += 0.5F * strike;
            for (Wing w : new Wing[]{left, right}) {
                w.arm.yRot += w.side * 0.4F * strike * fold;
                w.thumb.xRot -= 0.5F * strike;
            }
            if (rig.drake()) {
                leftFront.thigh().xRot -= 0.6F * strike;
                rightFront.thigh().xRot -= 0.6F * strike;
            }
        }
    }

    // ---- habits, sitting and lying (DESIGN §26d, §26h)

    /** What an animal is up to, eased in and out so one pose flows into the next. */
    private static final class Mood {
        WyrmHabit habit = WyrmHabit.NONE;
        boolean sit, calm;
        /** How far into the pose, how still it stands, and since when (its own clock, for poses that unfold in time). */
        float k, still = 1F, clock, last = Float.NaN;
        float wideLeft, wideRight, lie, hold, sleep, cowl, cowlNow;
    }

    private static final Map<AbstractWyrmEntity, Mood> MOOD = new WeakHashMap<>();

    private static Mood mood(AbstractWyrmEntity e, float age, float walking) {
        Mood m = MOOD.computeIfAbsent(e, x -> new Mood());
        float dt = Float.isNaN(m.last) ? 1F : Mth.clamp(age - m.last, 0F, 5F);
        m.last = age;
        boolean quiet = !e.isVehicle() && e.syncedAttackId().isEmpty() && e.hurtTime == 0;
        WyrmHabit now = quiet && e.habit() != WyrmHabit.THREAT_LOOM ? e.habit() : WyrmHabit.NONE;
        boolean sit = quiet && e.isSitting(), calm = quiet && e.isCalm();
        boolean same = now == m.habit && sit == m.sit && calm == m.calm;
        float to = same && (now != WyrmHabit.NONE || sit || calm) ? 1F : 0F;
        m.k = Mth.approach(m.k, to, dt * (to > 0 ? 0.055F : quiet ? 0.09F : 0.25F));
        if (!same && m.k <= 0.001F) {
            m.habit = now;
            m.sit = sit;
            m.calm = calm;
            m.clock = 0F;
        }
        m.clock += dt;
        m.still += ((walking > 0.08F ? 0F : 1F) - m.still) * (1F - (float) Math.pow(0.88F, dt));
        float k = smooth(m.k) * m.still;
        float wide = 0F, left = 0F, lie = 0F, hold = 0F, sleep = 0F, cowl = 0F;
        if (m.habit != WyrmHabit.NONE) {
            switch (m.habit) {
                case SUN_BASK -> { wide = 0.92F; lie = 1F; sleep = 0.75F; }
                case REST -> { lie = 1F; sleep = 1F; hold = 1F; }
                case NEST_CIRCLE, WARM_THE_BED -> { lie = 1F; sleep = 0.6F; hold = 0.6F; }
                case EMBER_SIT -> { lie = 1F; sleep = 0.45F; }
                case PREEN -> { left = 0.5F; hold = 1F; sleep = 0.3F; }
                case STARTLE -> { wide = 0.75F * Mth.clamp(1.8F - m.clock / 26F, 0F, 1F); cowl = 1F; }
                case STATUE -> hold = 1F;
                case SNOW_ROLL, DUST_BATH -> { lie = 1F; wide = 0.25F; sleep = 0.4F; }
                case PURR, BACK_SCRATCH -> sleep = 0.6F;
                default -> { }
            }
        } else if (m.calm) {
            lie = 1F;
            sleep = 0.5F;
            hold = 1F;
        }
        m.wideLeft = Math.max(wide, left) * k;
        m.wideRight = wide * k;
        m.lie = lie * k;
        m.hold = hold * k;
        m.sleep = Math.max(0F, sleep * k * 1.2F - 0.2F * sleep);
        m.cowl = cowl * k;
        return m;
    }

    private void habitPose(AbstractWyrmEntity e, Mood m, float age, float partial, float limbSwing, float limbAmount, float fold) {
        if (m.k <= 0.001F || fold < 0.3F) return;
        float k = smooth(m.k) * fold, s = k * m.still, t = m.clock;
        float side = (e.getId() & 1) == 0 ? 1F : -1F;
        int links = neck.length;
        // where the feet are before the body moves: they stay there
        float[] feet = {footY(leftLeg, true), footY(rightLeg, true), rig.drake() ? footY(leftFront, false) : 0F, rig.drake() ? footY(rightFront, false) : 0F};
        float handL = rig.drake() ? 0F : handY(left), handR = rig.drake() ? 0F : handY(right);
        float room = Math.max(0F, 24F - body.y - belly - 0.6F);      // from the belly to the ground
        boolean planted = true;
        float down = 0F, tilt = 0F;                                  // share of that room, and nose-down lean
        if (m.habit == WyrmHabit.NONE) {
            if (m.calm) {                                            // beaten: down on its belly, chin on the ground, blowing
                down = s;
                neckTo(0.30F * s, -0.10F * s, 0.10F * s);
                jaw.xRot += (0.14F + 0.07F * Mth.sin(age * 0.35F)) * s;
            } else {                                                 // told to stay: sits on its haunches, looking about
                down = 0.34F * s;
                tilt = -0.36F * s;
                neckTo(0.10F * s, 0.10F * s, 0.12F * s);
                curlTail(side * 0.16F * s);
            }
        } else switch (m.habit) {
            case CURIOUS_SNIFF -> {
                float sniff = Math.max(0F, Mth.sin(age * 0.12F)) * Mth.sin(age * 1.5F);
                down = 0.10F * s;
                tilt = 0.08F * s;
                neckTo(0.34F * k, -0.12F * k, (-0.12F + 0.05F * sniff) * k);
                head.zRot += Mth.sin(age * 0.05F) * 0.38F * k;
                for (int i = 0; i < tail.length; i++) tail[i].yRot += Mth.sin(age * 0.18F - i * 0.4F) * 0.05F * k;
            }
            case SHINY_GRAB -> {
                // down with the snout to pick it up; then off with the head held high
                float dip = Mth.clamp(1F - Math.abs(t - 26F) / 16F, 0F, 1F) * s;
                down = 0.28F * dip;
                tilt = 0.20F * dip;
                neckTo(0.42F * dip - 0.12F * (k - dip), 0.10F * dip, 0.25F * dip - 0.05F * k);
                jaw.xRot += 0.28F * dip + 0.10F * k;
            }
            case SUN_BASK -> {
                down = s;
                neckTo(0.27F * s, -0.08F * s, 0.02F * s);
                head.zRot += side * 0.12F * s;
                for (int i = 0; i < tail.length; i++) tail[i].yRot += Mth.sin(age * 0.045F - i * 0.5F) * 0.07F * s;
            }
            case PREEN -> {
                // the neck comes round to the shoulder and the teeth work along the skin of the half-open wing
                float nibble = Mth.sin(age * 0.9F) * (Mth.sin(age * 0.11F) > -0.3F ? 1F : 0F);
                for (int i = 0; i < links; i++) {
                    neck[i].yRot -= 2.1F / links * s;
                    neck[i].xRot -= (0.16F - 0.05F * i) * s;
                }
                head.yRot -= 0.55F * s;
                head.xRot += (0.30F + 0.06F * nibble) * s;
                jaw.xRot += (0.16F + 0.12F * nibble) * s;
            }
            case NEST_CIRCLE, REST, WARM_THE_BED -> {
                float blowing = 0F;
                if (m.habit == WyrmHabit.WARM_THE_BED) {             // first it blows its bed warm
                    blowing = Mth.clamp((t - 8F) / 8F, 0F, 1F) * Mth.clamp((62F - t) / 14F, 0F, 1F) * s;
                    neckTo(0.32F * blowing, 0.04F * blowing, 0.30F * blowing);
                    jaw.xRot += 0.55F * blowing;
                    s *= Mth.clamp((t - 50F) / 26F, 0F, 1F);
                }
                if (m.habit == WyrmHabit.NEST_CIRCLE) neckTo(0.24F * (k - s), 0F, 0.1F * (k - s));   // nose to the ground on its rounds
                // nose to tail
                down = s;
                for (int i = 0; i < links; i++) {
                    neck[i].yRot -= side * 1.9F / links * s;
                    neck[i].xRot += (i == 0 ? 0.42F : 0.06F) * s;
                }
                head.yRot -= side * 0.45F * s;
                head.xRot += 0.10F * s;
                head.zRot += side * 0.16F * s;
                curlTail(-side * 2.5F / tail.length * s);
            }
            case EMBER_SIT -> {
                down = s;
                neckTo(0.02F * s, 0.04F * s, 0.08F * s);
                for (ModelPart n : neck) n.yRot += Mth.sin(age * 0.03F) * 0.10F * s;
                curlTail(side * 0.13F * s);
            }
            case CHASE_LIGHT -> {
                // a cat at a mouse hole: flat, hindquarters going, tail tip twitching
                down = 0.42F * s;
                tilt = 0.10F * s;
                float wiggle = Mth.sin(age * 1.1F) * Math.max(0F, Mth.sin(age * 0.13F));
                hips.yRot += 0.09F * wiggle * s;
                neckTo(0.18F * k, 0.02F * k, -0.12F * k);
                for (int i = 0; i < tail.length; i++) tail[i].yRot += Mth.sin(age * 0.6F - i * 0.5F) * 0.03F * (i + 1) * k;
            }
            case PURR -> {
                down = 0.30F * s;
                tilt = 0.12F * s;
                neckTo(0.24F * s, 0.02F * s, 0.05F * s);
                head.zRot += side * (0.34F + 0.05F * Mth.sin(age * 0.16F)) * s;
                body.zRot += side * 0.05F * s;
                body.x += Mth.sin(age * 1.9F) * 0.09F * s;           // you can feel it
                curlTail(side * 0.12F * s);
            }
            case PLAY_BOW -> {
                float bow = s * Mth.clamp(1.6F - Math.abs((t % 34F) - 17F) / 12F, 0F, 1F);
                down = 0.52F * bow;
                tilt = 0.36F * bow;
                neckTo(-0.10F * bow, -0.16F * bow, -0.10F * bow);
                jaw.xRot += 0.22F * k;
                for (int i = 0; i < tail.length; i++) {
                    tail[i].xRot += 0.10F * bow * (1F - i / (float) tail.length);
                    tail[i].yRot += Mth.sin(age * 0.75F - i * 0.5F) * 0.10F * k;
                }
            }
            case STARTLE -> {
                float shock = Mth.clamp(1.8F - t / 18F, 0F, 1F) * k, look = k - shock;
                tilt = -0.22F * shock + 0.06F * look;
                neckTo(-0.22F * shock + 0.22F * look, 0.10F * shock - 0.08F * look, 0.16F * shock);
                jaw.xRot += 0.40F * shock;
                head.zRot += Mth.sin(age * 0.09F) * 0.22F * look;
                for (int i = 0; i < tail.length; i++) tail[i].xRot += 0.09F * shock * (1F - i / (float) tail.length);
            }
            case TRUST_BOW -> {
                down = 0.34F * s;
                tilt = 0.20F * s;
                neckTo(0.34F * s, 0F, 0.16F * s);
                curlTail(side * 0.08F * s);
            }
            case SHADE_SHUFFLE -> {
                down = 0.36F * k * (0.5F + 0.5F * m.still);
                neckTo(0.30F * k, 0.02F * k, 0.20F * k);
                for (ModelPart n : neck) n.yRot -= side * 0.16F * k;
            }
            case FISHING -> {
                // watches the water over a bent neck, then the head goes in
                float strike = Mth.clamp(1F - Math.abs(t - 76F) / 6F, 0F, 1F) * s, wait = s - strike;
                down = 0.25F * s;
                tilt = 0.10F * s + 0.12F * strike;
                neckTo(0.05F * wait + 0.50F * strike, 0.16F * wait + 0.05F * strike, 0.30F * wait + 0.10F * strike);
                jaw.xRot += 0.45F * strike;
            }
            case SNOW_ROLL, DUST_BATH -> {
                // down, over on its back with the legs in the air, a good rub, and round again
                float over = smooth(Mth.clamp((t - 22F) / 16F, 0F, 1F)) * smooth(Mth.clamp((96F - t) / 16F, 0F, 1F)) * m.still * fold;
                float rub = Mth.sin(age * 0.55F) * over;
                down = s;
                neckTo(0.20F * s * (1F - over), 0F, 0F);
                for (int i = 0; i < links; i++) neck[i].yRot += rub * 0.16F;
                if (over > 0.01F) {
                    planted = false;
                    fold(leftLeg, s * (0.75F + 0.25F * Mth.sin(age * 0.5F)));
                    fold(rightLeg, s * (0.75F - 0.25F * Mth.sin(age * 0.5F)));
                    if (rig.drake()) {
                        foldFront(leftFront, s * (0.7F - 0.3F * Mth.sin(age * 0.45F)));
                        foldFront(rightFront, s * (0.7F + 0.3F * Mth.sin(age * 0.45F)));
                    }
                    float angle = side * (2.85F * over + 0.18F * rub);
                    body.y += room * s + (belly * 0.25F) * Mth.sin(Math.abs(angle));
                    body.zRot += angle;
                    body.yRot += rub * 0.10F;
                    jaw.xRot += 0.25F * over;
                }
            }
            case BACK_SCRATCH -> {
                float rub = Mth.sin(age * 0.42F);
                down = (0.16F + 0.12F * rub) * s;
                body.zRot += side * (0.16F + 0.04F * rub) * s;
                body.z += rub * 1.3F * s;
                neckTo(-0.16F * s, 0.02F * s, -0.10F * s);
                head.zRot -= side * 0.25F * s;
                jaw.xRot += (0.14F + 0.05F * rub) * s;
            }
            case STATUE -> {
                // haunches down, chest out, chin in
                down = 0.36F * s;
                tilt = -0.40F * s;
                neckTo(0.06F * s, 0.12F * s, 0.16F * s);
                curlTail(side * 0.20F * s);
            }
            case SPLASH_PLAY -> {
                planted = false;
                float beat = age * 0.26F;
                body.zRot += Mth.sin(beat * 0.5F) * 0.55F * k;
                for (int i = 0; i < tail.length; i++) tail[i].xRot += Mth.sin(beat - i * 0.35F) * 0.13F * k;
                neckTo(-0.12F * k, 0F, -0.12F * k);
                jaw.xRot += 0.2F * k;
            }
            default -> planted = false;
        }
        if (!planted) return;
        body.y += room * down;
        body.xRot += tilt;
        // leaning forward or back about the shoulders lifts or drops the hips: neck and tail stay level with the ground
        neck[0].xRot -= tilt * 0.7F;
        tail[0].xRot -= tilt * 0.8F;
        if (down > 0.6F) for (ModelPart part : tail) part.xRot += 0.018F * down;
        if (Math.abs(down) + Math.abs(tilt) < 0.004F) return;
        plant(leftLeg, true, feet[0]);
        plant(rightLeg, true, feet[1]);
        if (rig.drake()) {
            plant(leftFront, false, feet[2]);
            plant(rightFront, false, feet[3]);
        } else {
            plant(left, handL);
            plant(right, handR);
        }
    }

    /** Bends the neck: {@code base} at its first link, {@code rest} shared by the others, {@code nose} at the head. */
    private void neckTo(float base, float rest, float nose) {
        neck[0].xRot += base * 1.6F;
        for (int i = 1; i < neck.length; i++) neck[i].xRot += (rest * 3F + base * 0.4F) / (neck.length - 1);
        head.xRot += nose;
    }

    private void curlTail(float each) {
        for (int i = 0; i < tail.length; i++) tail[i].yRot += each * (0.5F + i / (float) tail.length);
    }

    // The leg folds by one number: 0 as it stands, 1 folded flat under the body, below 0 stretched.
    private static void fold(Leg leg, float f) {
        leg.thigh().xRot -= 0.85F * f;
        leg.shin().xRot += 1.20F * f;
        leg.ankle().xRot -= 1.35F * f;
        leg.foot().xRot += 1.00F * f;
    }

    private static void foldFront(Leg leg, float f) {
        leg.thigh().xRot += 0.90F * f;
        leg.shin().xRot -= 1.85F * f;
        leg.ankle().xRot += 0.95F * f;
    }

    private static final Matrix4f CHAIN = new Matrix4f();
    private static final Vector3f POINT = new Vector3f();

    private static void walk(ModelPart part) {
        CHAIN.translate(part.x, part.y, part.z).rotateZYX(part.zRot, part.yRot, part.xRot);
    }

    private float footY(Leg leg, boolean hind) {
        CHAIN.identity();
        walk(body);
        if (hind) walk(hips);
        walk(leg.thigh());
        walk(leg.shin());
        walk(leg.ankle());
        if (leg.foot() != null) walk(leg.foot());
        return CHAIN.transformPosition(POINT.set(0F, 0F, 0F)).y;
    }

    private float handY(Wing w) {
        CHAIN.identity();
        walk(body);
        for (ModelPart b : w.bones) walk(b);
        return CHAIN.transformPosition(POINT.set(0F, 0F, 0F)).y;
    }

    /** Finds the fold that puts the foot back on the ground it stood on. */
    private void plant(Leg leg, boolean hind, float ground) {
        float lo = -0.35F, hi = 1.05F, at = 0F;
        for (int i = 0; i < 9; i++) {
            float mid = (lo + hi) * 0.5F;
            if (hind) fold(leg, mid - at); else foldFront(leg, mid - at);
            at = mid;
            if (footY(leg, hind) > ground) lo = mid; else hi = mid;
        }
        // the sole stays level however the body leans
        ModelPart sole = leg.foot() != null ? leg.foot() : leg.ankle();
        sole.xRot -= body.xRot;
    }

    /** The wyverns' wing-arms spread until the wrist claw is back on the ground. */
    private void plant(Wing w, float ground) {
        float x = w.arm.xRot, y = w.arm.yRot, z = w.arm.zRot, lo = -0.3F, hi = 1.4F;
        for (int i = 0; i < 9; i++) {
            float mid = (lo + hi) * 0.5F;
            w.arm.setRotation(x, y, z);
            preRotate(w.arm, 0F, -w.side * mid);
            if (handY(w) > ground) lo = mid; else hi = mid;
        }
    }

    /** The bell swings with its step and rings out in the roar; the hood opens at whatever it means to scare. */
    private void ornaments(AbstractWyrmEntity e, Mood m, float age, float partial, float gait, float limbAmount, float loom) {
        String id = e.syncedAttackId();
        EnemyAttackPhase phase = e.syncedAttackPhase();
        boolean striking = phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE;
        if (bell != null) {
            float ring = id.startsWith("bell") && striking ? 1F : 0F;
            bell.xRot += -body.xRot + Mth.sin(gait * 2F + 0.6F) * limbAmount * 0.5F + Mth.sin(age * 1.5F) * 0.6F * ring
                    + Mth.sin(age * 0.05F) * 0.03F * (1F - m.hold) - e.neckPitch(partial) * 0.012F;
            bell.zRot += Mth.sin(gait + 1.1F) * limbAmount * 0.25F + e.neckYaw(partial) * 0.02F;
        }
        if (cowls != null) {
            float tick = e.syncedPhaseTick() + partial, open = Math.max(loom, m.cowl);
            if (id.startsWith("cowl")) {
                open = Math.max(open, switch (phase) {
                    case WINDUP -> 0.35F * Mth.clamp(tick / 8F, 0F, 1F);
                    case SIGNAL, STRIKE, END_POSE -> 1F;
                    case RECOVER -> Mth.clamp(1F - tick / 14F, 0F, 1F);
                    default -> 0F;
                });
            } else if (id.contains("breath") || e.isBreathing()) {
                open = Math.max(open, 0.7F);
            } else if (!id.isEmpty()) {
                open = Math.max(open, 0.3F);
            }
            m.cowlNow += (open - m.cowlNow) * 0.35F;
            float flutter = Mth.sin(age * 1.3F) * 0.05F * m.cowlNow + Mth.sin(age * 0.07F) * 0.03F;
            for (int i = 0; i < cowls.length; i++) {
                float s = i % 2 == 0 ? 1F : -1F;
                cowls[i].yRot += s * (m.cowlNow * 1.05F + flutter);
                cowls[i].xScale = cowls[i].zScale = 1F + 0.18F * m.cowlNow;
                cowls[i].yScale = 1F + 0.45F * m.cowlNow;
            }
        }
    }

    private static float smooth(float x) {
        return x * x * (3F - 2F * x);
    }

    private static void stepLeg(Leg leg, float stride, float tuck) {
        leg.thigh().xRot += stride * 0.6F + tuck * 0.8F;
        leg.shin().xRot += Math.max(0F, -stride) * 0.5F - tuck * 0.3F;
        leg.ankle().xRot += Math.max(0F, stride) * 0.3F + tuck * 0.6F;
        leg.foot().xRot -= stride * 0.25F;
    }

    private static void stepFront(Leg leg, float stride, float tuck) {
        leg.thigh().xRot += stride * 0.55F + tuck * 0.9F;
        leg.shin().xRot -= Math.max(0F, stride) * 0.6F + tuck * 0.9F;
        leg.ankle().xRot += Math.max(0F, stride) * 0.4F + tuck * 0.5F;
    }

    private static final Matrix3f ROT = new Matrix3f();

    /** Rotates about the parent's axes (outside the part's own pose), as in {@link YoungWyvernModel}. */
    private static void preRotate(ModelPart part, float rx, float rz) {
        if (rx == 0F && rz == 0F) return;
        ROT.rotationX(rx).rotateZ(rz).rotateZ(part.zRot).rotateY(part.yRot).rotateX(part.xRot);
        part.yRot = (float) Math.asin(Mth.clamp(-ROT.m02, -1F, 1F));
        part.xRot = (float) Math.atan2(ROT.m12, ROT.m22);
        part.zRot = (float) Math.atan2(ROT.m01, ROT.m00);
    }
}
