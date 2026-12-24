package com.projectzero.client.anim;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDefinition;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Constructor;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Elbows and knees on the animated player. Each arm, leg, sleeve and trouser leg is split into an
 * upper box and a lower box. The lower box is a child named "lower" that hinges at the joint, so a bend
 * never detaches anything. The lower box reaches 1 px up into the upper one to fill the gap on the
 * outside of a bend. UVs are the same skin/armor layout cut in half, so any skin or armor works.
 */
public final class Joints {
    private Joints() {}

    public static final ModelLayerLocation PLAYER = new ModelLayerLocation(ProjectZero.id("player_jointed"), "main");
    public static final ModelLayerLocation PLAYER_SLIM = new ModelLayerLocation(ProjectZero.id("player_slim_jointed"), "main");
    public static final ModelLayerLocation ARMOR_INNER = new ModelLayerLocation(ProjectZero.id("player_jointed"), "inner_armor");
    public static final ModelLayerLocation ARMOR_OUTER = new ModelLayerLocation(ProjectZero.id("player_jointed"), "outer_armor");

    public static final CubeDeformation INNER = new CubeDeformation(0.5F), OUTER = new CubeDeformation(1.0F);

    /** How far a skin's second layer (sleeves, trousers) stands off the first. */
    private static final float SKIN_SHELL = 0.25F;

    public static LayerDefinition player(boolean slim) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        PartDefinition root = mesh.getRoot();
        CubeDeformation none = CubeDeformation.NONE, sleeve = none.extend(SKIN_SHELL);
        if (slim) {
            arm(root, "right_arm", 40, 16, -2F, 3, none, 0F, false, -5F, 2.5F);
            arm(root, "left_arm", 32, 48, -1F, 3, none, 0F, false, 5F, 2.5F);
            arm(root, "right_sleeve", 40, 32, -2F, 3, sleeve, SKIN_SHELL, false, -5F, 2.5F);
            arm(root, "left_sleeve", 48, 48, -1F, 3, sleeve, SKIN_SHELL, false, 5F, 2.5F);
        } else {
            arm(root, "right_arm", 40, 16, -3F, 4, none, 0F, false, -5F, 2F);
            arm(root, "left_arm", 32, 48, -1F, 4, none, 0F, false, 5F, 2F);
            arm(root, "right_sleeve", 40, 32, -3F, 4, sleeve, SKIN_SHELL, false, -5F, 2F);
            arm(root, "left_sleeve", 48, 48, -1F, 4, sleeve, SKIN_SHELL, false, 5F, 2F);
        }
        leg(root, "right_leg", 0, 16, none, 0F, false, -1.9F);
        leg(root, "left_leg", 16, 48, none, 0F, false, 1.9F);
        leg(root, "right_pants", 0, 32, sleeve, SKIN_SHELL, false, -1.9F);
        leg(root, "left_pants", 0, 48, sleeve, SKIN_SHELL, false, 1.9F);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Split armor on its native 64x32 UV atlas so armor follows the animated elbows and knees. */
    public static LayerDefinition armor(CubeDeformation def, boolean inner) {
        return LayerDefinition.create(armorMesh(def, inner), 64, 32);
    }

    /** The split armor mesh on its own, so a 3D armor model can hang extra parts off the jointed limbs. */
    public static MeshDefinition armorMesh(CubeDeformation def, boolean inner) {
        MeshDefinition mesh = HumanoidModel.createMesh(def, 0F);
        PartDefinition root = mesh.getRoot();
        float grow = inner ? 0.5F : 1F;
        arm(root, "right_arm", 40, 16, -3F, 4, def, grow, false, -5F, 2F);
        arm(root, "left_arm", 40, 16, -1F, 4, def, grow, true, 5F, 2F);
        CubeDeformation legDef = inner ? def.extend(-0.1F) : def;
        float legGrow = inner ? 0.4F : 1F;
        leg(root, "right_leg", 0, 16, legDef, legGrow, false, -1.9F);
        leg(root, "left_leg", 0, 16, legDef, legGrow, true, 1.9F);
        return mesh;
    }

    private static void arm(PartDefinition root, String name, int u, int v, float x0, int w, CubeDeformation def,
                            float capGrow, boolean mirror, float px, float py) {
        PartDefinition upper = root.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v).mirror(mirror).addBox(x0, -2F, -2F, w, 6, 4, def),
                PartPose.offset(px, py, 0F));
        LowerLimb lower = new LowerLimb(u, v, -w / 2F, w, def, capGrow, mirror);
        upper.addOrReplaceChild("lower",
                lower, PartPose.offset(x0 + w / 2F, 4F, 0F));
    }

    private static void leg(PartDefinition root, String name, int u, int v, CubeDeformation def,
                            float capGrow, boolean mirror, float px) {
        PartDefinition upper = root.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v).mirror(mirror).addBox(-2F, 0F, -2F, 4, 6, 4, def),
                PartPose.offset(px, 12F, 0F));
        LowerLimb lower = new LowerLimb(u, v, -2F, 4, def, capGrow, mirror);
        upper.addOrReplaceChild("lower",
                lower, PartPose.offset(0F, 6F, 0F));
    }

    /**
     * The lower box of a limb. Its ends would sample the wrong pixels: they lie 5 px down the skin's side strip,
     * and a skin with hair or a pattern there got dark flaps around the hand. So the box is drawn without its end,
     * and a paper-thin cap shows the end from the skin's own cap pixels, outward face only.
     */
    private static final class LowerLimb extends CubeListBuilder {
        private static final Constructor<CubeDefinition> CUBE = ObfuscationReflectionHelper.findConstructor(
                CubeDefinition.class, String.class, float.class, float.class, float.class, float.class, float.class,
                float.class, float.class, float.class, CubeDeformation.class, boolean.class, float.class, float.class,
                Set.class);
        private final List<CubeDefinition> boxes;

        /** In a model box UP is the far end (hand or foot) and DOWN the end at the joint. */
        LowerLimb(int u, int v, float x, int w, CubeDeformation def, float capGrow, boolean mirror) {
            Set<Direction> sides = EnumSet.allOf(Direction.class);
            sides.remove(Direction.UP);
            if (capGrow == SKIN_SHELL) sides.remove(Direction.DOWN);   // see-through sleeves would show it at the elbow
            boxes = List.of(
                    cube(u, v + 5, x, -1F, w, 7F, def, mirror, sides),
                    cube(u, v, x, 6F + capGrow + 0.001F, w, 0.01F, new CubeDeformation(capGrow, 0F, capGrow), mirror,
                            EnumSet.of(Direction.UP)));
        }

        private static CubeDefinition cube(int u, int v, float x, float y, float w, float h, CubeDeformation def,
                                           boolean mirror, Set<Direction> faces) {
            try {
                return CUBE.newInstance(null, (float) u, (float) v, x, y, -2F, w, h, 4F, def, mirror, 1F, 1F, faces);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not build a jointed limb", e);
            }
        }

        @Override
        public List<CubeDefinition> getCubes() {
            return boxes;
        }
    }

    /** A part's lower half, or an empty stand-in if the model was not built with joints. */
    public static ModelPart lower(ModelPart limb) {
        try {
            return limb.getChild("lower");
        } catch (java.util.NoSuchElementException e) {
            return EMPTY;
        }
    }

    private static final ModelPart EMPTY = new ModelPart(java.util.List.of(), java.util.Map.of());

    /** After {@code limb.translateAndRotate(pose)}: also bend about the joint, so things worn on the lower half follow it. */
    public static void rotateLower(ModelPart limb, com.mojang.blaze3d.vertex.PoseStack pose) {
        ModelPart lower = lower(limb);
        if (lower.xRot == 0F) return;
        pose.translate(lower.x / 16F, lower.y / 16F, lower.z / 16F);
        pose.mulPose(com.mojang.math.Axis.XP.rotation(lower.xRot));
        pose.translate(-lower.x / 16F, -lower.y / 16F, -lower.z / 16F);
    }

    /** Joint angles in radians: elbows bend the forearm forward, knees bend the shin back. */
    public record Angles(float rightElbow, float leftElbow, float rightKnee, float leftKnee) {
        public static final Angles ZERO = new Angles(0, 0, 0, 0);
    }

    /** Applies joint angles to a humanoid model built with joints (player or armor). */
    public static void apply(HumanoidModel<?> m, Angles a) {
        lower(m.rightArm).xRot = -a.rightElbow();
        lower(m.leftArm).xRot = -a.leftElbow();
        lower(m.rightLeg).xRot = a.rightKnee();
        lower(m.leftLeg).xRot = a.leftKnee();
    }
}
