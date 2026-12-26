package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Shared animator for the Phase 2 round 2 bipeds (Scalekin, Vowless Knights, Rime Husk, Salt-walker), whose
 * bodies come from {@code tools/mobs/round2.py} on one skeleton: root -> body, left/right_leg; body -> head
 * (or neck -> head), left/right_arm, tail1..; right_arm -> right_hand -> weapon. Walk and run, idle breathing,
 * head look, tail sway, the five attack phases (by {@link Style}), stagger, hurt flinch and death are here;
 * each mob's model adds its own states (guard, salute, thaw...) in {@link #poseState} and maps its attack ids
 * to styles in {@link #styleFor}.
 */
public abstract class Round2BipedModel<T extends AbstractBeastEntity> extends HierarchicalModel<T> {
    /** How an attack moves the body. */
    protected enum Style { OVERHEAD, THRUST, SWEEP, CHARGE, BREATH, RAISE, TAIL, BASH, GRAB }

    protected final ModelPart root, body, head, leftArm, rightArm, rightHand, leftLeg, rightLeg;
    protected final @Nullable ModelPart neck, jaw, weapon;
    protected final ModelPart[] tail;

    protected Round2BipedModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        neck = body.hasChild("neck") ? body.getChild("neck") : null;
        head = neck != null ? neck.getChild("head") : body.getChild("head");
        jaw = head.hasChild("jaw") ? head.getChild("jaw") : null;
        leftArm = body.getChild("left_arm");
        rightArm = body.getChild("right_arm");
        rightHand = rightArm.getChild("right_hand");
        weapon = rightHand.hasChild("weapon") ? rightHand.getChild("weapon") : null;
        java.util.List<ModelPart> t = new java.util.ArrayList<>();
        ModelPart seg = body;
        for (int i = 1; seg.hasChild("tail" + i); i++) {
            seg = seg.getChild("tail" + i);
            t.add(seg);
        }
        tail = t.toArray(new ModelPart[0]);
    }

    protected static @Nullable ModelPart opt(ModelPart parent, String name) {
        return parent.hasChild(name) ? parent.getChild(name) : null;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Which style the given attack id plays, or null for none. */
    protected abstract @Nullable Style styleFor(String attackId);

    /** The mob's own body language for its synced state (and anything else per frame). */
    protected void poseState(T e, float age, float walk) {}

    /** How far the arms swing while walking (0 for arms held still, like a braced shield). */
    protected float armSwing(T e) {
        return 0.8F;
    }

    /** Run gait: faster, longer strides (charging knights and rushing warriors). */
    protected boolean running(T e) {
        return false;
    }

    @Override
    public void setupAnim(T e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean run = running(e);
        float amt = run ? 1F : Math.min(1F, limbSwingAmount);
        float w = run ? age * 0.85F : limbSwing * 0.6662F;
        float stride = run ? 1.3F : 1.0F;
        leftLeg.xRot += Mth.cos(w) * stride * amt;
        rightLeg.xRot -= Mth.cos(w) * stride * amt;
        float arms = armSwing(e);
        leftArm.xRot -= Mth.cos(w) * arms * amt;
        rightArm.xRot += Mth.cos(w) * arms * amt;
        body.y += Math.abs(Mth.sin(w)) * (run ? 1.2F : 0.6F) * amt;
        body.zRot += Mth.sin(w) * 0.04F * amt;
        if (run) body.xRot += 0.3F;

        float breath = CreatureLife.breath(e, age);
        body.xRot += breath * 0.015F;
        leftArm.zRot += 0.05F + breath * 0.03F;
        rightArm.zRot -= 0.05F + breath * 0.03F;
        if (jaw != null) jaw.xRot += 0.04F + Math.max(0F, breath) * 0.05F;
        ModelPart look = neck != null ? neck : head;
        look.yRot += yaw * Mth.DEG_TO_RAD * (neck != null ? 0.5F : 1F);
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.8F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.12F - i * 0.7F) * 0.12F + Mth.sin(w - i * 0.6F) * 0.18F * amt;
            tail[i].xRot += Mth.sin(age * 0.08F - i) * 0.03F;
        }

        poseState(e, age, amt);
        attack(e, age);

        if (e.syncedAttackPhase() == EnemyAttackPhase.STAGGER) {
            body.xRot -= 0.25F;
            head.xRot -= 0.35F;
            leftArm.xRot -= 0.4F; rightArm.xRot -= 0.3F;
            leftArm.zRot += 0.5F; rightArm.zRot -= 0.5F;
            leftLeg.xRot -= 0.3F;
        }
        float f = BeastAnim.flinch(e, age) * 0.6F;
        body.xRot -= f * 0.2F;
        head.xRot -= f * 0.3F;
        leftArm.zRot += f * 0.3F; rightArm.zRot -= f * 0.3F;
        float d = BeastAnim.death(e, age);
        leftArm.xRot -= d * 1.2F; rightArm.xRot -= d * 1.0F;
        head.xRot += d * 0.5F;
        BeastAnim.curl(d * 0.5F, leftLeg, rightLeg);
        CreatureLife.animate(root, e, age, yaw, pitch);
    }

    private void attack(T e, float age) {
        String id = e.syncedAttackId();
        if (id == null || id.isEmpty()) return;
        Style s = styleFor(id);
        if (s == null) return;
        boolean coil = BeastAnim.coiling(e);
        boolean release = BeastAnim.releasing(e);
        boolean recover = e.syncedAttackPhase() == EnemyAttackPhase.RECOVER;
        if (!coil && !release && !recover) return;
        float tc = coil ? BeastAnim.phaseT(e, age, 10F) : 1F;
        float tr = release ? (e.syncedAttackPhase() == EnemyAttackPhase.END_POSE ? 1F : BeastAnim.phaseT(e, age, 3F)) : 0F;
        // RECOVER eases back from the end pose to rest.
        float back = recover ? 1F - BeastAnim.phaseT(e, age, 12F) : 1F;
        if (recover) { tr = 1F; coil = false; release = true; }
        switch (s) {
            case OVERHEAD -> {
                if (coil) {
                    rightArm.xRot -= 2.7F * tc; rightArm.zRot -= 0.15F * tc;
                    body.xRot -= 0.15F * tc; body.yRot += 0.25F * tc;
                    head.xRot -= 0.15F * tc;
                } else {
                    rightArm.xRot += (-2.7F + 3.3F * tr) * back; rightArm.zRot -= 0.15F * (1F - tr) * back;
                    body.xRot += (-0.15F + 0.45F * tr) * back; body.yRot += (0.25F - 0.45F * tr) * back;
                    head.xRot += 0.15F * tr * back;
                    leftLeg.xRot -= 0.35F * tr * back; rightLeg.xRot += 0.25F * tr * back;
                }
            }
            case THRUST -> {
                if (coil) {
                    rightArm.xRot -= 1.2F * tc; rightArm.z += 2.0F * tc;
                    body.yRot += 0.45F * tc; body.xRot -= 0.05F * tc;
                } else {
                    rightArm.xRot -= 1.57F * back; rightArm.z -= 3.0F * tr * back;
                    body.yRot -= 0.25F * tr * back; body.xRot += 0.25F * tr * back;
                    leftLeg.xRot -= 0.5F * tr * back; rightLeg.xRot += 0.3F * tr * back;
                }
            }
            case SWEEP -> {
                if (coil) {
                    rightArm.xRot -= 1.5F * tc; rightArm.yRot += 1.0F * tc; rightArm.zRot -= 0.6F * tc;
                    body.yRot += 0.55F * tc;
                } else {
                    rightArm.xRot -= 1.5F * back; rightArm.yRot += (1.0F - 2.3F * tr) * back;
                    rightArm.zRot -= 0.6F * (1F - tr) * back;
                    body.yRot += (0.55F - 1.1F * tr) * back; body.xRot += 0.15F * tr * back;
                }
            }
            case CHARGE -> {
                if (coil) {
                    body.xRot += 0.45F * tc; body.y += 1.5F * tc;
                    head.xRot -= 0.35F * tc;
                    leftLeg.xRot -= 0.6F * tc; rightLeg.xRot += 0.5F * tc;
                    leftArm.xRot -= 0.5F * tc; rightArm.xRot -= 0.5F * tc;
                } else {
                    body.xRot += 0.55F * back; head.xRot -= 0.4F * back;
                    float g = age * 1.1F;
                    leftLeg.xRot += Mth.cos(g) * 1.3F * back; rightLeg.xRot -= Mth.cos(g) * 1.3F * back;
                    leftArm.xRot -= 0.9F * back; rightArm.xRot -= 0.9F * back;
                }
            }
            case BREATH -> {
                ModelPart h = neck != null ? neck : head;
                if (coil) {
                    h.xRot -= 0.6F * tc; body.xRot -= 0.15F * tc;
                    if (jaw != null) jaw.xRot += 0.3F * tc;
                } else {
                    h.xRot += 0.35F * back; body.xRot += 0.2F * tr * back;
                    if (jaw != null) jaw.xRot += 0.9F * back;
                }
            }
            case RAISE -> {
                if (coil) {
                    leftArm.xRot -= 2.8F * tc; rightArm.xRot -= 2.8F * tc;
                    leftArm.zRot += 0.3F * tc; rightArm.zRot -= 0.3F * tc;
                    head.xRot -= 0.45F * tc; body.xRot -= 0.1F * tc;
                } else {
                    leftArm.xRot -= 3.0F * back; rightArm.xRot -= 3.0F * back;
                    head.xRot -= 0.5F * back;
                    body.y -= 1.0F * (1F - tr) * back;
                }
            }
            case TAIL -> {
                if (coil) {
                    body.yRot += 0.7F * tc;
                    for (ModelPart t : tail) t.yRot -= 0.35F * tc;
                } else {
                    body.yRot += (0.7F - 2.4F * tr) * back;
                    for (ModelPart t : tail) t.yRot += 0.45F * tr * back;
                    leftLeg.xRot -= 0.3F * tr * back;
                }
            }
            case BASH -> {
                if (coil) {
                    leftArm.xRot -= 1.2F * tc; leftArm.yRot -= 0.5F * tc;
                    body.yRot -= 0.4F * tc; body.xRot -= 0.05F * tc;
                } else {
                    leftArm.xRot -= 1.5F * back; leftArm.yRot += 0.2F * back;
                    body.yRot += 0.25F * tr * back; body.xRot += 0.3F * tr * back;
                    leftLeg.xRot -= 0.5F * tr * back;
                }
            }
            case GRAB -> {
                if (coil) {
                    leftArm.xRot -= 1.1F * tc; rightArm.xRot -= 1.1F * tc;
                    leftArm.zRot += 0.6F * tc; rightArm.zRot -= 0.6F * tc;
                    body.xRot -= 0.1F * tc;
                } else {
                    leftArm.xRot -= 1.6F * back; rightArm.xRot -= 1.6F * back;
                    leftArm.zRot += 0.6F * (1F - tr) * back; rightArm.zRot -= 0.6F * (1F - tr) * back;
                    body.xRot += 0.4F * tr * back;
                    leftLeg.xRot -= 0.5F * tr * back;
                }
            }
        }
    }
}
