package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmKind;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * One animated rig for the five winged wild kinds (DESIGN-DOCUMENT §26d), built in {@code tools/mobs/wyrms.py}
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
    }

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
    }

    private void pose(AbstractWyrmEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        applyGenes(e.genes());
        float partial = ageInTicks - e.tickCount;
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
        float still = fold * (1F - walk);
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
        float p = open > 0.05F ? Wingbeat.phase(aero.phase(partial) * beatScale) : ageInTicks * (rig.drake() ? 0.26F : 0.32F);
        float flapAmp = open * Mth.lerp(effort, 0.06F, 0.64F) * (1F - dive * 0.85F) * (1F - flare * 0.3F) + open * kick * 0.25F;
        body.y += impact * 1.6F * fold;
        body.xRot -= flare * 0.35F * (1F - (e.isFreeFlying() ? 1F : 0F));
        float gait = limbSwing * (rig.drake() ? 0.45F : 0.55F);
        float stride = Mth.cos(gait) * limbSwingAmount;
        float[] f = rig.fold();
        // the menace loom half-opens the folded wings (a mantle of membrane), the arms stay planted
        float loom = smooth(loomBlend(e, ageInTicks)) * fold;
        float wingFold = fold * (1F - 0.4F * loom);
        for (Wing w : new Wing[]{left, right}) {
            float s = w.side;
            // fold layout: arm, arm2, forearm, fore2, hand (xyz each), thumb x; fitted for the left wing
            ModelPart[] bones = w.bones;
            for (int b = 0; b < bones.length; b++) {
                // the arm itself keeps its planted fold; the bones past the elbow open up
                float bf = b < 2 ? fold : wingFold;
                bones[b].xRot += f[b * 3] * bf;
                bones[b].yRot += s * f[b * 3 + 1] * bf;
                bones[b].zRot += s * f[b * 3 + 2] * bf;
            }
            w.thumb.xRot += f[15] * fold;
            for (int k = 0; k < w.fingers.length; k++) w.fingers[k].yRot += s * rig.foldFingers()[k] * wingFold;

            // the beat rolls out along the arm as a wave, each bone a little behind the one before
            // working hard, the wings all but meet over the back before the drive down
            w.arm.zRot += s * (Mth.sin(p) + 0.25F) * flapAmp * (0.8F + 0.45F * effort);
            // on the way up the wrist folds and the tips trail, so the wing slips through the air it just pushed
            float elbow = Wingbeat.elbow(p) * flapAmp, wrist = Wingbeat.wrist(p) * flapAmp;
            w.arm.yRot -= s * elbow * 0.70F;         // the elbow back, the wrist forward, the fingers back: the M
            w.forearm.yRot += s * elbow * 1.15F;
            w.hand.yRot -= s * wrist * 1.75F;
            w.hand.zRot += s * wrist * 0.35F;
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
            float rearFold = fold * (1F - 0.35F * loom);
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
                w.arm.yRot -= s * Wingbeat.elbow(rp) * rAmp * 0.5F;
                w.forearm.yRot += s * Wingbeat.elbow(rp) * rAmp * 0.9F;
                w.hand.yRot -= s * Wingbeat.wrist(rp) * rAmp * 1.4F;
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
