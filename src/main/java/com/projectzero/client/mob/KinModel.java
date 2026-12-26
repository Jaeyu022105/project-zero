package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.client.wave.WaveJoints;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Our own creature bodies on the humanoid skeleton (DESIGN-DOCUMENT §22g "Mob art overhaul"). Goblins,
 * hobgoblins, the Riftbound Sentinel, the Rift Scavenger, the Mist Wraith, the hidden-dungeon stone
 * constructs and the Aurelline of the Drowned Colonnade all keep the six bones the enemy attack poses drive
 * ({@code head}, {@code body}, both arms, both legs), but each build has its own proportions, layered parts
 * and shaded skin from {@code tools/mobs/kin.py} ({@link KinLayers}).
 *
 * <p>Vanilla {@link HumanoidModel#setupAnim} writes player positions (arms at x ±5, legs at y 12...). This
 * model resets those before vanilla runs, lets vanilla and the mob's pose class rotate the bones, and then
 * moves every bone back onto its own rest pivot, keeping vanilla's offsets. So a goblin with shoulders at
 * y 10 and a hobgoblin with shoulders at y 3 both swing, crouch and attack from their own joints.
 *
 * <p>Extra parts follow a naming rule set by the generator: {@code sway_*} trail behind turns and flutter
 * when moving (cloth, rags, hair, feathers), {@code ear_*} twitch, {@code wisp_*} drift (mist), and
 * {@code spin_*} turn slowly (floating crystals).
 */
public class KinModel<T extends Mob> extends HumanoidModel<T> {
    /** Per-mob attack poses on the six bones, run after vanilla's walk cycle. */
    @FunctionalInterface
    public interface Poser<T extends Mob> {
        void pose(KinModel<T> model, T entity, float limbSwing, float limbSwingAmount, float ageInTicks);
    }

    private static final float[][] HUMAN = {
            {0F, 0F, 0F},     // head
            {0F, 0F, 0F},     // body
            {-5F, 2F, 0F},    // right arm
            {5F, 2F, 0F},     // left arm
            {-1.9F, 12F, 0F}, // right leg
            {1.9F, 12F, 0F},  // left leg
    };

    /** What the attack poses add to the six bones, carried from frame to frame so that one pose flows into the next. */
    private static final class Flow {
        final float[] by = new float[6 * 6 + 1];
        float age = Float.NaN;
    }

    private static final Map<Mob, Flow> FLOWS = new WeakHashMap<>();
    /** Weapons held square to the forearm, which a stab has to bring level. */
    private static final String[] GRIPS = {"spear", "greatblade", "sword", "knife", "staff"};

    private final ModelPart root, grip;
    private float level;
    private final ModelPart[] bones;
    private final PartPose[] rest;
    private final Map<String, ModelPart> named = new HashMap<>();
    private final List<ModelPart> sway = new ArrayList<>();
    private final List<ModelPart> ears = new ArrayList<>();
    private final List<ModelPart> wisps = new ArrayList<>();
    private final List<ModelPart> spins = new ArrayList<>();
    private final WaveJoints joints;
    private final float handReach;
    private final Poser<T> poser;

    /**
     * @param handReach pixels from the shoulder pivot to the grip (vanilla is 10), so held items sit in the hand
     * @param parts     every extra part path below the six bones, as {@code bone/child/grandchild}
     * @param bends     knees, elbows and so on, as {@link WaveJoints} reads them
     */
    public KinModel(ModelPart root, float handReach, String[] parts, String[] bends, Poser<T> poser) {
        super(root);
        this.root = root;
        this.bones = new ModelPart[]{head, body, rightArm, leftArm, rightLeg, leftLeg};
        this.rest = new PartPose[bones.length];
        for (int i = 0; i < bones.length; i++) rest[i] = bones[i].getInitialPose();
        this.handReach = handReach;
        this.poser = poser;
        for (String path : parts) {
            ModelPart p = root;
            for (String seg : path.split("/")) p = p.getChild(seg);
            String name = path.substring(path.lastIndexOf('/') + 1);
            named.put(name, p);
            if (name.startsWith("sway_")) sway.add(p);
            else if (name.startsWith("ear_")) ears.add(p);
            else if (name.startsWith("wisp_")) wisps.add(p);
            else if (name.startsWith("spin_")) spins.add(p);
        }
        Map<String, ModelPart> limbs = new HashMap<>(named);
        limbs.put("right_arm", rightArm);
        limbs.put("left_arm", leftArm);
        limbs.put("right_leg", rightLeg);
        limbs.put("left_leg", leftLeg);
        this.joints = new WaveJoints(bends, limbs);
        ModelPart held = null;
        for (String name : GRIPS) if (held == null) held = named.get(name);
        this.grip = held;
    }

    /** For the pose classes: the weapon points where the blow goes instead of standing up from a raised arm. */
    static void stab(HumanoidModel<?> model, EnemyAttackPhase phase, float progress) {
        if (model instanceof KinModel<?> kin) kin.level = phase == EnemyAttackPhase.RECOVER ? 1F - progress : 1F;
    }

    /** An extra part by its own name, or null if this build has none. */
    public ModelPart part(String name) {
        return named.get(name);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        for (int i = 0; i < bones.length; i++) {
            bones[i].x = HUMAN[i][0];
            bones[i].y = HUMAN[i][1];
            bones[i].z = HUMAN[i][2];
            bones[i].zRot = 0F;
            bones[i].xScale = bones[i].yScale = bones[i].zScale = 1F;
        }
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float vanillaTwist = body.yRot;
        level = 0F;
        if (poser != null) {
            float[] before = turns();
            poser.pose(this, entity, limbSwing, limbSwingAmount, ageInTicks);
            flow(entity, before, ageInTicks);
        }
        for (int i = 0; i < bones.length; i++) {
            ModelPart b = bones[i];
            b.x = rest[i].x + (b.x - HUMAN[i][0]);
            b.y = rest[i].y + (b.y - HUMAN[i][1]);
            b.z = rest[i].z + (b.z - HUMAN[i][2]);
        }
        // A torso twist from the attack poses carries the shoulders round with it (vanilla only does this
        // for its own swing), so a hobgoblin's wind-up turns its whole upper body, not just the chest.
        float twist = body.yRot;
        float extra = twist - vanillaTwist;
        if (twist != 0F) {
            float c = Mth.cos(twist), s = Mth.sin(twist);
            for (int i = 2; i <= 3; i++) {
                float ox = rest[i].x - rest[1].x, oz = rest[i].z - rest[1].z;
                bones[i].x = rest[1].x + ox * c + oz * s;
                bones[i].z = rest[1].z - ox * s + oz * c;
                bones[i].yRot += extra;
            }
        }
        bend(entity, limbSwing * 0.6662F, Math.min(1F, limbSwingAmount), ageInTicks);
        animateExtras(entity, limbSwing, limbSwingAmount, ageInTicks);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }

    /** Knees fold as a leg comes forward and soles stay flat; an elbow closes when its arm is drawn up for a blow. */
    private void bend(T entity, float w, float amount, float age) {
        for (WaveJoints.Limb limb : joints.all()) limb.rest();
        boolean ground = entity.onGround();
        joints.legs(w, 0F, ground ? amount : 0F, ground ? 0F : 0.45F, ground);
        WaveJoints.Limb right = joints.limb("right_arm"), left = joints.limb("left_arm");
        if (right != null) right.close(elbow(rightArm.xRot, Math.max(0F, -Mth.cos(w)) * amount * 0.12F, age));
        if (left != null && entity.getOffhandItem().isEmpty()) left.close(elbow(leftArm.xRot, Math.max(0F, Mth.cos(w)) * amount * 0.4F, age + 9F));
        if (grip != null) {
            float rest = grip.getInitialPose().xRot, arm = rightArm.xRot + (right != null ? right.bentBy() : 0F);
            grip.xRot = Mth.lerp(level, rest, -arm);
        }
    }

    private float[] turns() {
        float[] v = new float[bones.length * 6];
        for (int i = 0; i < bones.length; i++) {
            ModelPart b = bones[i];
            int k = i * 6;
            v[k] = b.xRot; v[k + 1] = b.yRot; v[k + 2] = b.zRot; v[k + 3] = b.x; v[k + 4] = b.y; v[k + 5] = b.z;
        }
        return v;
    }

    /** The poses are written as fixed stances; this eases from one to the next: slowly into a wind-up, at once in the blow. */
    private void flow(T entity, float[] before, float age) {
        Flow f = FLOWS.computeIfAbsent(entity, e -> new Flow());
        float dt = age - f.age;
        boolean fresh = !(dt >= 0F && dt < 10F);
        float rate = 0.35F;
        if (entity instanceof EnemyAttackMob mob) rate = switch (mob.syncedAttackPhase()) {
            case STRIKE -> 0.85F;
            case SIGNAL -> 0.55F;
            default -> 0.35F;
        };
        float k = fresh ? 1F : 1F - (float) Math.pow(1F - rate, dt);
        f.age = age;
        float[] now = turns();
        for (int i = 0; i < now.length; i++) f.by[i] += (now[i] - before[i] - f.by[i]) * k;
        int last = now.length;
        level = f.by[last] += (level - f.by[last]) * k;
        for (int i = 0; i < bones.length; i++) {
            ModelPart b = bones[i];
            int n = i * 6;
            b.xRot = before[n] + f.by[n]; b.yRot = before[n + 1] + f.by[n + 1]; b.zRot = before[n + 2] + f.by[n + 2];
            b.x = before[n + 3] + f.by[n + 3]; b.y = before[n + 4] + f.by[n + 4]; b.z = before[n + 5] + f.by[n + 5];
        }
    }

    private static float elbow(float shoulder, float walk, float age) {
        float up = Mth.clamp((-shoulder - 1.2F) / 1.3F, 0F, 1F);
        return walk + Mth.sin(age * 0.08F) * 0.025F + up * up * (3F - 2F * up) * 0.75F;
    }

    private void animateExtras(T entity, float limbSwing, float amount, float age) {
        SecondaryMotion.State st = SecondaryMotion.update(entity, age, 0.16F, 0.78F);
        int k = 0;
        for (ModelPart p : sway) {
            PartPose r = p.getInitialPose();
            float ph = k++ * 0.9F;
            p.xRot = r.xRot + Mth.sin(age * 0.09F + ph) * 0.05F + amount * 0.45F
                    + Mth.sin(limbSwing * 0.66F + ph) * amount * 0.12F - st.sag * 0.25F;
            p.zRot = r.zRot + st.swing * 0.6F + Mth.sin(age * 0.07F + ph) * 0.03F;
        }
        for (ModelPart p : ears) {
            PartPose r = p.getInitialPose();
            float twitch = Mth.sin(age * 0.05F + k++) > 0.96F ? 0.18F : 0F;
            p.yRot = r.yRot + Mth.sin(age * 0.11F + k) * 0.04F + twitch * Math.signum(r.yRot == 0F ? 1F : r.yRot);
            p.xRot = r.xRot - amount * 0.25F;
        }
        for (ModelPart p : wisps) {
            PartPose r = p.getInitialPose();
            float ph = k++ * 1.3F;
            p.xRot = r.xRot + 0.25F + amount * 0.5F + Mth.sin(age * 0.12F + ph) * 0.12F;
            p.zRot = r.zRot + Mth.sin(age * 0.09F + ph) * 0.15F + st.swing * 0.8F;
        }
        for (ModelPart p : spins) {
            PartPose r = p.getInitialPose();
            p.yRot = r.yRot + age * 0.06F;
            p.y = r.y + Mth.sin(age * 0.1F + k++) * 0.6F;
        }
    }

    @Override
    public void translateToHand(HumanoidArm arm, PoseStack poseStack) {
        super.translateToHand(arm, poseStack);
        poseStack.translate(0F, (handReach - 10F) / 16F, 0F);
    }
}
