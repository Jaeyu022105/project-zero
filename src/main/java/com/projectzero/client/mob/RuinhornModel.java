package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.ruinhorn.RuinhornEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Ruinhorn, the Gatebreaker (built in {@code tools/mobs/ruinhorn.py}). A heavy knuckle-walk (diagonal pairs,
 * forearms folding on the lift, the barrel rolling over each step), idle breathing with a slow tail sway and
 * head look, and keyed poses for every attack phase in {@code enemy_attacks/ruinhorn/}, the rear-up roar
 * between phases, the stagger (chest and head down on the ground: the punish window), a flinch and a
 * collapse. Every pose is a target the drawn pose eases toward per entity, so nothing snaps between phases or
 * chained attacks (game-feel skill §8).
 */
public class RuinhornModel extends HierarchicalModel<RuinhornEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("ruinhorn"), "main");

    private final ModelPart root, body, head, jaw, leftHorn, rightHorn, crownHorn;
    private final ModelPart lArm, lFore, rArm, rFore, lLeg, lShin, rLeg, rShin;
    private final ModelPart tail1, tail2, tail3, club;
    private final ModelPart[] spines;

    public RuinhornModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        leftHorn = head.getChild("left_horn");
        rightHorn = head.getChild("right_horn");
        crownHorn = head.getChild("crown_horn");
        lArm = body.getChild("left_arm");
        lFore = lArm.getChild("left_forearm");
        rArm = body.getChild("right_arm");
        rFore = rArm.getChild("right_forearm");
        lLeg = body.getChild("left_leg");
        lShin = lLeg.getChild("left_shin");
        rLeg = body.getChild("right_leg");
        rShin = rLeg.getChild("right_shin");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        club = tail3.getChild("tail_club");
        spines = new ModelPart[]{body.getChild("spine0"), body.getChild("spine1"), body.getChild("spine2")};
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/ruinhorn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-8.5F, -6F, -12F, 17F, 12F, 22F)
                        .texOffs(79, 0).mirror(false).addBox(-10.5F, -11.5F, -14.5F, 21F, 10.5F, 12F)
                        .texOffs(80, 74).mirror(false).addBox(-8F, -8.2F, -3F, 16F, 3F, 8F)
                        .texOffs(129, 74).mirror(false).addBox(-8.5F, -7.5F, 5F, 17F, 4.5F, 5.5F)
                        .texOffs(27, 74).mirror(false).addBox(-0.8F, -12.2F, -14F, 1.6F, 0.8F, 10.5F)
                        .texOffs(137, 57).mirror(false).addBox(-0.6F, -8.9F, -3F, 1.2F, 0.8F, 13F)
                        .texOffs(36, 100).mirror(false).addBox(9.95F, -8F, -12.5F, 0.3F, 1F, 6F)
                        .texOffs(224, 100).mirror(false).addBox(9.95F, -5F, -7.5F, 0.3F, 3F, 1F)
                        .texOffs(80, 100).mirror(false).addBox(8.55F, -3F, 2F, 0.3F, 1F, 5F)
                        .texOffs(51, 100).mirror().addBox(-10.25F, -8F, -12.5F, 0.3F, 1F, 6F)
                        .texOffs(229, 100).mirror().addBox(-10.25F, -5F, -7.5F, 0.3F, 3F, 1F)
                        .texOffs(93, 100).mirror().addBox(-10.25F, -3F, 2F, 0.3F, 1F, 5F),
                PartPose.offsetAndRotation(0F, 3F, 0F, -0.05F, 0F, 0F));
        p_body.addOrReplaceChild("spine0", CubeListBuilder.create()
                        .texOffs(66, 88).mirror(false).addBox(-1.2F, -6.5F, -1.2F, 2.4F, 6.5F, 2.4F),
                PartPose.offsetAndRotation(0F, -11.5F, -12.5F, -0.45F, 0F, 0F));
        p_body.addOrReplaceChild("spine1", CubeListBuilder.create()
                        .texOffs(176, 74).mirror(false).addBox(-1.2F, -8F, -1.2F, 2.4F, 8F, 2.4F),
                PartPose.offsetAndRotation(0F, -11.5F, -8.5F, -0.5F, 0F, 0F));
        p_body.addOrReplaceChild("spine2", CubeListBuilder.create()
                        .texOffs(162, 88).mirror(false).addBox(-1.2F, -5.5F, -1.2F, 2.4F, 5.5F, 2.4F),
                PartPose.offsetAndRotation(0F, -8.5F, -4.5F, -0.55F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(146, 0).mirror(false).addBox(-6.5F, -5.5F, -11F, 13F, 11F, 11F)
                        .texOffs(33, 35).mirror(false).addBox(-7.5F, -8F, -13.5F, 15F, 7.5F, 9F)
                        .texOffs(66, 100).mirror(false).addBox(-3F, -8.1F, -13.6F, 0.8F, 5.5F, 0.3F)
                        .texOffs(127, 100).mirror(false).addBox(1.6F, -6.9F, -13.6F, 0.8F, 4F, 0.3F)
                        .texOffs(79, 88).mirror(false).addBox(-4.5F, -1F, -14.5F, 9F, 6F, 4F)
                        .texOffs(0, 110).mirror(false).addBox(-3.2F, 0.2F, -14.7F, 1.6F, 1.2F, 0.3F)
                        .texOffs(7, 110).mirror().addBox(1.6F, 0.2F, -14.7F, 1.6F, 1.2F, 0.3F)
                        .texOffs(132, 100).mirror(false).addBox(-6.6F, -2.4F, -8.8F, 0.3F, 1.4F, 2.2F)
                        .texOffs(141, 100).mirror().addBox(6.3F, -2.4F, -8.8F, 0.3F, 1.4F, 2.2F),
                PartPose.offsetAndRotation(0F, -2F, -14F, 0.15F, 0F, 0F));
        PartDefinition p_left_horn = p_head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(82, 35).mirror(false).addBox(-2.1F, -10F, -2.1F, 4.2F, 10.2F, 4.2F),
                PartPose.offsetAndRotation(5.2F, -6.5F, -9F, 0.95F, -0.35F, 0.3F));
        p_left_horn.addOrReplaceChild("left_horn_tip", CubeListBuilder.create()
                        .texOffs(54, 74).mirror(false).addBox(-1.4F, -8F, -1.4F, 2.8F, 8.2F, 2.8F),
                PartPose.offsetAndRotation(0F, -9.6F, 0F, 0.55F, 0F, 0.1F));
        PartDefinition p_right_horn = p_head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(103, 35).mirror().addBox(-2.1F, -10F, -2.1F, 4.2F, 10.2F, 4.2F),
                PartPose.offsetAndRotation(-5.2F, -6.5F, -9F, 0.95F, 0.35F, -0.3F));
        p_right_horn.addOrReplaceChild("right_horn_tip", CubeListBuilder.create()
                        .texOffs(67, 74).mirror().addBox(-1.4F, -8F, -1.4F, 2.8F, 8.2F, 2.8F),
                PartPose.offsetAndRotation(0F, -9.6F, 0F, 0.55F, 0F, -0.1F));
        PartDefinition p_crown_horn = p_head.addOrReplaceChild("crown_horn", CubeListBuilder.create()
                        .texOffs(175, 88).mirror(false).addBox(-1.5F, -5F, -1.5F, 3F, 5.2F, 3F),
                PartPose.offsetAndRotation(0F, -7.2F, -7F, 0.45F, 0F, 0F));
        p_crown_horn.addOrReplaceChild("crown_tip", CubeListBuilder.create()
                        .texOffs(71, 100).mirror(false).addBox(-1F, -4.5F, -1F, 2F, 4.6F, 2F),
                PartPose.offsetAndRotation(0F, -4.8F, 0F, 0.25F, 0F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(168, 57).mirror(false).addBox(-4.2F, 0F, -10.2F, 8.4F, 2.6F, 10F)
                        .texOffs(106, 88).mirror(false).addBox(-3.6F, -0.3F, -9.8F, 7.2F, 0.4F, 8.5F)
                        .texOffs(234, 100).mirror(false).addBox(-3.8F, -1.4F, -10F, 1.2F, 1.4F, 1.2F)
                        .texOffs(243, 100).mirror().addBox(2.6F, -1.4F, -10F, 1.2F, 1.4F, 1.2F),
                PartPose.offsetAndRotation(0F, 4.6F, -4F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(195, 0).mirror(false).addBox(-4F, -2F, -4F, 8F, 12.5F, 8F)
                        .texOffs(124, 35).mirror(false).addBox(-4.8F, -3.5F, -4.8F, 9.6F, 6F, 9.6F)
                        .texOffs(150, 100).mirror(false).addBox(4.6F, -3F, -1F, 0.3F, 4F, 1F),
                PartPose.offsetAndRotation(9F, 1F, -9F, 0F, 0F, 0F));
        p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(165, 35).mirror(false).addBox(-3.5F, -0.5F, -3.5F, 7F, 9F, 7F)
                        .texOffs(155, 100).mirror(false).addBox(-3.9F, 1F, -4.1F, 7.8F, 3F, 1.2F)
                        .texOffs(189, 74).mirror(false).addBox(-4.2F, 8F, -5F, 8.4F, 2F, 8.4F),
                PartPose.offsetAndRotation(0F, 10F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_leg = p_body.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(194, 35).mirror(false).addBox(-3F, -1F, -3F, 6F, 9.5F, 6F)
                        .texOffs(226, 74).mirror(false).addBox(-3.5F, -1.8F, -3.5F, 7F, 3.6F, 7F),
                PartPose.offsetAndRotation(7.5F, 3F, 7F, 0F, 0F, 0F));
        p_left_leg.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(95, 57).mirror(false).addBox(-2.5F, -0.5F, -2.5F, 5F, 9.5F, 5F)
                        .texOffs(188, 88).mirror(false).addBox(-3F, 8.5F, -3.8F, 6F, 1.5F, 6.6F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 35).mirror().addBox(-4F, -2F, -4F, 8F, 12.5F, 8F)
                        .texOffs(0, 57).mirror().addBox(-4.8F, -3.5F, -4.8F, 9.6F, 6F, 9.6F)
                        .texOffs(176, 100).mirror().addBox(-4.9F, -3F, -1F, 0.3F, 4F, 1F),
                PartPose.offsetAndRotation(-9F, 1F, -9F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(41, 57).mirror().addBox(-3.5F, -0.5F, -3.5F, 7F, 9F, 7F)
                        .texOffs(181, 100).mirror().addBox(-3.9F, 1F, -4.1F, 7.8F, 3F, 1.2F)
                        .texOffs(0, 88).mirror().addBox(-4.2F, 8F, -5F, 8.4F, 2F, 8.4F),
                PartPose.offsetAndRotation(0F, 10F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_leg = p_body.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(70, 57).mirror().addBox(-3F, -1F, -3F, 6F, 9.5F, 6F)
                        .texOffs(37, 88).mirror().addBox(-3.5F, -1.8F, -3.5F, 7F, 3.6F, 7F),
                PartPose.offsetAndRotation(-7.5F, 3F, 7F, 0F, 0F, 0F));
        p_right_leg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(116, 57).mirror().addBox(-2.5F, -0.5F, -2.5F, 5F, 9.5F, 5F)
                        .texOffs(215, 88).mirror().addBox(-3F, 8.5F, -3.8F, 6F, 1.5F, 6.6F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0F, 0F, 0F));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(207, 57).mirror(false).addBox(-2.6F, -2.6F, 0F, 5.2F, 5.2F, 6.2F)
                        .texOffs(106, 100).mirror(false).addBox(-2.2F, -3.2F, 0.6F, 4.4F, 0.8F, 4.8F),
                PartPose.offsetAndRotation(0F, -3F, 10F, -0.45F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(141, 88).mirror(false).addBox(-2F, -2F, 0F, 4F, 4F, 6F)
                        .texOffs(202, 100).mirror(false).addBox(-0.5F, -2.4F, 1F, 1F, 0.5F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.25F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(0, 100).mirror(false).addBox(-1.6F, -1.6F, 0F, 3.2F, 3.2F, 5F),
                PartPose.offsetAndRotation(0F, 0F, 5.6F, -0.15F, 0F, 0F));
        p_tail3.addOrReplaceChild("tail_club", CubeListBuilder.create()
                        .texOffs(0, 74).mirror(false).addBox(-3.2F, -3.2F, 0F, 6.4F, 6.4F, 5.6F)
                        .texOffs(19, 100).mirror(false).addBox(-3.45F, -3.45F, 2.2F, 6.9F, 6.9F, 1F)
                        .texOffs(213, 100).mirror(false).addBox(-1F, -4.4F, 1F, 2F, 1.4F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 4.6F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
    }

    @Override
    public ModelPart root() {
        return root;
    }

    // ---------------------------------------------------------------- pose keys

    /** Offsets added on top of the rest pose. Angles in radians, offsets in model pixels. */
    static final class Key {
        float bodyX, bodyY, bodyZ, bodyYaw, bodyRoll;   // body pitch / drop / forward / twist / roll
        float headX, headY, jaw;
        float lArmX, lFore, rArmX, rFore, armSplay;     // armSplay spreads both arms sideways
        float lLegX, rLegX, legBend;                    // legBend folds both shins (crouch)
        float tailY, tailX;

        Key body(float x, float y, float z) { bodyX = x; bodyY = y; bodyZ = z; return this; }
        Key twist(float yaw, float roll) { bodyYaw = yaw; bodyRoll = roll; return this; }
        Key head(float x, float y, float j) { headX = x; headY = y; jaw = j; return this; }
        Key arms(float lx, float lf, float rx, float rf) { lArmX = lx; lFore = lf; rArmX = rx; rFore = rf; return this; }
        Key splay(float s) { armSplay = s; return this; }
        Key legs(float lx, float rx, float bend) { lLegX = lx; rLegX = rx; legBend = bend; return this; }
        Key tail(float y, float x) { tailY = y; tailX = x; return this; }

        void approach(Key t, float f) {
            bodyX += (t.bodyX - bodyX) * f; bodyY += (t.bodyY - bodyY) * f; bodyZ += (t.bodyZ - bodyZ) * f;
            bodyYaw += (t.bodyYaw - bodyYaw) * f; bodyRoll += (t.bodyRoll - bodyRoll) * f;
            headX += (t.headX - headX) * f; headY += (t.headY - headY) * f; jaw += (t.jaw - jaw) * f;
            lArmX += (t.lArmX - lArmX) * f; lFore += (t.lFore - lFore) * f;
            rArmX += (t.rArmX - rArmX) * f; rFore += (t.rFore - rFore) * f; armSplay += (t.armSplay - armSplay) * f;
            lLegX += (t.lLegX - lLegX) * f; rLegX += (t.rLegX - rLegX) * f; legBend += (t.legBend - legBend) * f;
            tailY += (t.tailY - tailY) * f; tailX += (t.tailX - tailX) * f;
        }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.bodyX = Mth.lerp(t, a.bodyX, b.bodyX); k.bodyY = Mth.lerp(t, a.bodyY, b.bodyY); k.bodyZ = Mth.lerp(t, a.bodyZ, b.bodyZ);
            k.bodyYaw = Mth.lerp(t, a.bodyYaw, b.bodyYaw); k.bodyRoll = Mth.lerp(t, a.bodyRoll, b.bodyRoll);
            k.headX = Mth.lerp(t, a.headX, b.headX); k.headY = Mth.lerp(t, a.headY, b.headY); k.jaw = Mth.lerp(t, a.jaw, b.jaw);
            k.lArmX = Mth.lerp(t, a.lArmX, b.lArmX); k.lFore = Mth.lerp(t, a.lFore, b.lFore);
            k.rArmX = Mth.lerp(t, a.rArmX, b.rArmX); k.rFore = Mth.lerp(t, a.rFore, b.rFore);
            k.armSplay = Mth.lerp(t, a.armSplay, b.armSplay);
            k.lLegX = Mth.lerp(t, a.lLegX, b.lLegX); k.rLegX = Mth.lerp(t, a.rLegX, b.rLegX); k.legBend = Mth.lerp(t, a.legBend, b.legBend);
            k.tailY = Mth.lerp(t, a.tailY, b.tailY); k.tailX = Mth.lerp(t, a.tailX, b.tailX);
            return k;
        }
    }

    private static final Key REST = new Key();

    /** Per-entity drawn pose, eased toward each frame's target. */
    private static final class Smooth {
        final Key key = new Key();
        float lastAge = Float.NaN;
    }

    private static final Map<RuinhornEntity, Smooth> SMOOTH = new WeakHashMap<>();

    /** The target pose for an attack in a phase (wind-up = the coil, signal = held coil, strike = release). */
    private static Key attackKey(String id, EnemyAttackPhase phase) {
        boolean coil = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        boolean sig = phase == EnemyAttackPhase.SIGNAL;
        Key k = new Key();
        switch (id) {
            case "horn_gore", "gore_a" -> {
                // head dips low to its right, forelegs brace; then hooks up and across to the left
                if (coil) k.body(0.12F, 2.0F, 1.0F).twist(0.18F, 0.04F).head(0.55F, 0.45F + (sig ? 0.08F : 0F), 0.1F)
                        .arms(0.15F, 0.25F, 0.3F, 0.35F).legs(0.1F, 0.1F, 0.3F).tail(-0.3F, 0F);
                else k.body(-0.08F, -0.5F, -3.0F).twist(-0.2F, -0.05F).head(-0.6F, -0.5F, 0.3F)
                        .arms(-0.35F, 0.1F, -0.2F, 0.05F).legs(-0.2F, -0.2F, 0F).tail(0.35F, 0.1F);
            }
            case "gore_b" -> {
                // backhand: swings low to the left, then rips up to the right
                if (coil) k.body(0.1F, 1.5F, 0.5F).twist(-0.22F, -0.04F).head(0.5F, -0.55F, 0.15F)
                        .arms(0.3F, 0.35F, 0.1F, 0.2F).legs(0.1F, 0.1F, 0.25F).tail(0.35F, 0F);
                else k.body(-0.06F, -0.5F, -2.5F).twist(0.22F, 0.05F).head(-0.55F, 0.55F, 0.3F)
                        .arms(-0.2F, 0.05F, -0.35F, 0.1F).legs(-0.15F, -0.15F, 0F).tail(-0.4F, 0.1F);
            }
            case "gore_c" -> {
                // the overhead: rears the head and shoulders back, then drives the brow plate into the floor
                if (coil) k.body(-0.3F, -1.5F, 2.0F).head(-0.85F - (sig ? 0.1F : 0F), 0F, 0.35F)
                        .arms(-0.5F, 0.6F, -0.5F, 0.6F).legs(0.25F, 0.25F, 0.35F).tail(0F, -0.3F);
                else k.body(0.22F, 3.0F, -3.5F).head(0.95F, 0F, 0.05F)
                        .arms(-0.4F, 0.2F, -0.4F, 0.2F).legs(-0.25F, -0.25F, 0.1F).tail(0F, 0.35F);
            }
            case "forefoot_stomp" -> {
                // shifts its weight left and raises the right fist high, forearm folded; then slams it down
                if (coil) k.body(-0.16F, -0.5F, 1.0F).twist(0.05F, -0.12F).head(-0.2F, -0.2F, 0.25F)
                        .arms(0.1F, 0.1F, -1.55F - (sig ? 0.15F : 0F), 1.1F).legs(0.05F, 0.05F, 0.2F).tail(0.2F, 0F);
                else k.body(0.12F, 1.5F, -1.5F).twist(-0.04F, 0.06F).head(0.3F, 0.1F, 0.4F)
                        .arms(0.05F, 0.05F, 0.35F, 0F).legs(0F, 0F, 0.15F).tail(-0.2F, 0F);
            }
            case "tail_sweep" -> {
                // winds the hips and tail one way, then whips the club round behind it
                if (coil) k.body(0.05F, 1.0F, 0F).twist(0.35F, 0.05F).head(0.15F, 0.6F, 0.1F)
                        .arms(0.15F, 0.2F, -0.1F, 0.15F).legs(-0.15F, 0.2F, 0.25F).tail(-1.0F - (sig ? 0.15F : 0F), 0.3F);
                else k.body(0.05F, 0.5F, 0F).twist(-0.45F, -0.06F).head(0.1F, -0.55F, 0.1F)
                        .arms(-0.1F, 0.15F, 0.2F, 0.2F).legs(0.2F, -0.2F, 0.1F).tail(1.25F, 0.15F);
            }
            case "ram_charge" -> {
                // head down, haunches up, right fist paws the floor twice; the strike is a full-tilt gallop
                if (coil) k.body(0.22F, 2.5F, 1.5F).head(0.7F, 0F, 0.05F)
                        .arms(0.25F, 0.35F, -0.25F, 0.4F).legs(-0.3F, -0.3F, 0.45F).tail(0F, 0.4F);
                else k.body(0.18F, 1.5F, -4.0F).head(0.75F, 0F, 0.2F)
                        .arms(-0.8F, 0.1F, -0.5F, 0.3F).legs(0.7F, 0.5F, 0.1F).tail(0F, 0.6F);
            }
            case "rear_quake" -> {
                // rears up on the hind legs, fists high and spread; then drops the whole front onto the floor
                if (coil) k.body(-0.8F - (sig ? 0.08F : 0F), -3.5F, 4.0F).head(-0.35F, 0F, 0.5F)
                        .arms(-1.1F, 0.7F, -1.1F, 0.7F).splay(0.25F).legs(0.55F, 0.55F, 0.4F).tail(0F, -0.55F);
                else k.body(0.2F, 3.0F, -2.0F).head(0.55F, 0F, 0.45F)
                        .arms(0.1F, 0F, 0.1F, 0F).splay(0.1F).legs(-0.25F, -0.25F, 0.15F).tail(0F, 0.4F);
            }
            case "rift_breath" -> {
                // pulls the head up and back, chest swelling, jaw cracking open; then thrusts it forward, jaw wide
                if (coil) k.body(-0.2F, -1.0F, 2.0F).head(-0.55F, 0F, sig ? 0.45F : 0.15F)
                        .arms(-0.2F, 0.25F, -0.2F, 0.25F).legs(0.15F, 0.15F, 0.25F).tail(0F, -0.2F);
                else k.body(0.1F, 1.0F, -1.5F).head(0.3F, 0F, 0.95F)
                        .arms(0.1F, 0.1F, 0.1F, 0.1F).legs(-0.1F, -0.1F, 0.1F).tail(0F, 0.2F);
            }
            default -> {
                return REST;
            }
        }
        return k;
    }

    private static final Key ROAR = new Key().body(-0.55F, -2.0F, 2.5F).head(-0.75F, 0F, 1.0F)
            .arms(-0.8F, 0.6F, -0.8F, 0.6F).splay(0.3F).legs(0.35F, 0.35F, 0.3F).tail(0F, -0.4F);
    private static final Key STAGGER = new Key().body(0.32F, 7.0F, -1.0F).twist(0F, 0.08F).head(0.55F, 0.2F, 0.5F)
            .arms(-0.55F, 1.3F, -0.45F, 1.2F).splay(0.2F).legs(-0.1F, -0.1F, 0.55F).tail(0.3F, 0.5F);

    private static Key target(RuinhornEntity e) {
        EnemyAttackPhase phase = e.syncedAttackPhase();
        return switch (phase) {
            case IDLE -> REST;
            case STAGGER -> STAGGER;
            case TRANSITION -> ROAR;
            case RECOVER -> Key.lerp(attackKey(e.syncedAttackId(), EnemyAttackPhase.STRIKE), REST,
                    Mth.clamp(e.syncedPhaseTick() / 14F, 0F, 1F));
            case END_POSE -> attackKey(e.syncedAttackId(), EnemyAttackPhase.STRIKE);
            default -> attackKey(e.syncedAttackId(), phase);
        };
    }

    /** Ease rate per tick: fast into a strike, slow and weighty everywhere else. */
    private static float rate(RuinhornEntity e) {
        return switch (e.syncedAttackPhase()) {
            case STRIKE -> 0.75F;
            case STAGGER -> 0.45F;
            case SIGNAL -> 0.3F;
            case WINDUP, TRANSITION -> 0.18F;
            default -> 0.14F;
        };
    }

    // ---------------------------------------------------------------- animation

    @Override
    public void setupAnim(RuinhornEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        Smooth s = SMOOTH.computeIfAbsent(e, k -> new Smooth());
        float dt = Float.isNaN(s.lastAge) ? 20F : Mth.clamp(age - s.lastAge, 0F, 20F);
        s.lastAge = age;
        float f = 1F - (float) Math.pow(1F - rate(e), dt);
        s.key.approach(target(e), f);
        Key k = s.key;

        boolean attacking = e.syncedAttackPhase() != EnemyAttackPhase.IDLE;
        float amt = Math.min(1F, limbSwingAmount * 1.4F) * (attacking ? 0.25F : 1F);
        float w = limbSwing * 0.42F;

        // ---- knuckle-walk: diagonal pairs (left fist with right hind), forearms fold on the lift
        float sw = Mth.cos(w);
        float lift = Math.max(0F, Mth.sin(w)), liftB = Math.max(0F, -Mth.sin(w));
        lArm.xRot += sw * 0.42F * amt;
        rArm.xRot -= sw * 0.42F * amt;
        lFore.xRot += lift * 0.5F * amt;
        rFore.xRot += liftB * 0.5F * amt;
        rLeg.xRot += sw * 0.38F * amt;
        lLeg.xRot -= sw * 0.38F * amt;
        rShin.xRot += lift * 0.45F * amt;
        lShin.xRot += liftB * 0.45F * amt;
        body.y += Math.abs(Mth.sin(w)) * 1.1F * amt;             // bob twice per cycle
        body.zRot += Mth.sin(w) * 0.035F * amt;                  // the barrel rolls over each fist
        body.yRot += Mth.sin(w) * 0.03F * amt;
        head.zRot -= Mth.sin(w) * 0.04F * amt;                   // head counters the roll
        head.xRot += Math.abs(Mth.cos(w)) * 0.05F * amt;

        // ---- idle: breathing, a slow tail sway, the jaw working, the head looking about
        float breath = Mth.sin(age * 0.07F);
        body.y += breath * 0.35F;
        body.xRot += breath * 0.01F;
        jaw.xRot += 0.04F + breath * 0.03F;
        tail1.yRot += Mth.sin(age * 0.045F) * 0.22F;
        tail2.yRot += Mth.sin(age * 0.045F - 0.8F) * 0.18F;
        tail3.yRot += Mth.sin(age * 0.045F - 1.6F) * 0.14F;
        tail1.xRot += Mth.sin(age * 0.06F) * 0.04F;
        float look = attacking ? 0.15F : 0.6F;
        head.yRot += Mth.clamp(yaw, -40F, 40F) * Mth.DEG_TO_RAD * look;
        head.xRot += Mth.clamp(pitch, -25F, 25F) * Mth.DEG_TO_RAD * look * 0.6F;

        // ---- the keyed pose
        body.xRot += k.bodyX;
        body.y += k.bodyY;
        body.z += k.bodyZ;
        body.yRot += k.bodyYaw;
        body.zRot += k.bodyRoll;
        head.xRot += k.headX - k.bodyX * 0.6F;                   // the head keeps its eyes on the player
        head.yRot += k.headY;
        jaw.xRot += k.jaw;
        // arms and legs hang from the body: take the body pitch back out so feet stay planted
        lArm.xRot += k.lArmX - k.bodyX;
        rArm.xRot += k.rArmX - k.bodyX;
        lFore.xRot += k.lFore;
        rFore.xRot += k.rFore;
        lArm.zRot += k.armSplay;
        rArm.zRot -= k.armSplay;
        lLeg.xRot += k.lLegX - k.bodyX;
        rLeg.xRot += k.rLegX - k.bodyX;
        lLeg.xRot -= k.legBend * 0.5F;
        rLeg.xRot -= k.legBend * 0.5F;
        lShin.xRot += k.legBend;
        rShin.xRot += k.legBend;
        tail1.yRot += k.tailY * 0.55F;
        tail2.yRot += k.tailY * 0.3F;
        tail3.yRot += k.tailY * 0.2F;
        tail1.xRot += k.tailX * 0.6F;
        tail2.xRot += k.tailX * 0.25F;

        // a charge or the rear-up roar: the crystal spines rattle
        if (e.syncedAttackPhase() == EnemyAttackPhase.TRANSITION || ("ram_charge".equals(e.syncedAttackId())
                && e.syncedAttackPhase() == EnemyAttackPhase.SIGNAL)) {
            float r = Mth.sin(age * 2.1F) * 0.06F;
            for (ModelPart sp : spines) sp.zRot += r;
            rArm.xRot += Mth.sin(age * 0.9F) * 0.25F;                // pawing the ground
        }
        if (e.bossPhase() >= 2) {
            // enraged: spines bristle up, the horn crown lifts, the jaw hangs open
            for (ModelPart sp : spines) sp.xRot += 0.2F;
            crownHorn.xRot -= 0.1F;
            jaw.xRot += 0.08F;
        }

        // ---- hurt flinch: small, a boss only rocks (game-feel §8)
        if (e.hurtTime > 0) {
            float fl = Mth.clamp((e.hurtTime - (age - (int) age)) / 10F, 0F, 1F) * 0.4F;
            body.xRot -= fl * 0.06F;
            head.xRot -= fl * 0.2F;
            leftHorn.zRot += fl * 0.05F;
            rightHorn.zRot -= fl * 0.05F;
        }
        // ---- death: the forelegs buckle and the head drops before vanilla tips it over
        if (e.deathTime > 0) {
            float d = Mth.clamp((e.deathTime + (age - (int) age)) / 14F, 0F, 1F);
            body.y += d * 6F;
            body.xRot += d * 0.25F;
            lArm.xRot -= d * 0.6F; rArm.xRot -= d * 0.6F;
            lFore.xRot += d * 1.3F; rFore.xRot += d * 1.3F;
            lShin.xRot += d * 0.6F; rShin.xRot += d * 0.6F;
            head.xRot += d * 0.5F;
            jaw.xRot += d * 0.4F;
        }
    }
}
