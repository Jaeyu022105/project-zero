package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackMob;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Mob;

/**
 * The skeleton the Rootwalker and Old Mossback share (both built in {@code tools/mobs/treant.py}), so
 * {@link TreantPoses} can pose either one: root-bundle legs, a trunk in two pieces, a bark face with a jaw,
 * and long branch arms.
 */
public abstract class TreantModel<T extends Mob & EnemyAttackMob> extends HierarchicalModel<T> {
    final ModelPart root;
    final ModelPart hips, torso, chest, head, jaw;
    final ModelPart leftArm, rightArm, leftForearm, rightForearm, leftHand, rightHand;
    final ModelPart leftThigh, rightThigh, leftShin, rightShin, leftFoot, rightFoot;

    protected TreantModel(ModelPart root, ModelPart head) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        chest = torso.getChild("chest");
        this.head = head;
        jaw = head.getChild("jaw");
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        leftHand = leftForearm.getChild("left_hand");
        rightHand = rightForearm.getChild("right_hand");
        leftThigh = hips.getChild("left_thigh");
        rightThigh = hips.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
        leftFoot = leftShin.getChild("left_foot");
        rightFoot = rightShin.getChild("right_foot");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** A slow, heavy stride: the trunk rolls over each planted root-foot. */
    protected void walk(float limbSwing, float amt, float speed, float stride) {
        float w = limbSwing * speed;
        float c = net.minecraft.util.Mth.cos(w);
        float s = net.minecraft.util.Mth.sin(w);
        hips.y += Math.abs(s) * -0.8F * amt;
        hips.zRot += c * 0.05F * amt;
        torso.yRot -= c * 0.08F * amt;
        leftThigh.xRot += c * stride * amt;
        rightThigh.xRot -= c * stride * amt;
        leftShin.xRot += Math.max(0F, -s) * stride * amt;
        rightShin.xRot += Math.max(0F, s) * stride * amt;
        leftFoot.xRot -= c * 0.2F * amt;
        rightFoot.xRot += c * 0.2F * amt;
        leftArm.xRot -= c * stride * 0.7F * amt;
        rightArm.xRot += c * stride * 0.7F * amt;
    }
}
