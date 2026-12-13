package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.duskborn.AbstractDuskbornEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Duskborn (DESIGN-DOCUMENT §22f): the dead World Tree's elves, built in {@code tools/mobs/duskborn.py} (edit
 * there and re-run; it rewrites each GENERATED block and the textures). Tall and narrow with long swept ears,
 * ash-grey skin, ash-white hair, petrified-bark armour set with glowing amethyst. Four builds, each at its hitbox
 * height: Dusk Blade, Dusk Archer, Hexweaver, Dusk Warden, Duskborn Spellblade. They move with a light, gliding step; hair, cloaks and
 * robes trail on turns ({@link SecondaryMotion}); the Hexweaver's focus floats and turns over her palm. Attack
 * poses are in {@link DuskElfPoses}. (The Spellblade's behaviour is magic-team work; only its body is made here.)
 */
public class DuskElfModel<T extends AbstractDuskbornEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation BLADE = new ModelLayerLocation(ProjectZero.id("dusk_blade"), "main");
    public static final ModelLayerLocation ARCHER = new ModelLayerLocation(ProjectZero.id("dusk_archer"), "main");
    public static final ModelLayerLocation HEXWEAVER = new ModelLayerLocation(ProjectZero.id("hexweaver"), "main");
    public static final ModelLayerLocation WARDEN = new ModelLayerLocation(ProjectZero.id("dusk_warden"), "main");
    public static final ModelLayerLocation SPELLBLADE = new ModelLayerLocation(ProjectZero.id("duskborn_spellblade"), "main");

    final ModelPart root;
    final ModelPart hips, torso, chest, neck, head, hair, hair2;
    final ModelPart leftArm, rightArm, leftForearm, rightForearm, leftHand, rightHand;
    final ModelPart leftThigh, rightThigh, leftShin, rightShin, leftFoot, rightFoot;
    final ModelPart weapon, bow, focus, cloak, cloak2, robeFront, robeFront2, robeBack, robeBack2;

    public DuskElfModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        chest = torso.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        hair = head.getChild("hair");
        hair2 = hair.getChild("hair_2");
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
        weapon = opt(rightHand, "weapon");
        bow = opt(leftHand, "bow");
        focus = opt(leftHand, "focus");
        cloak = opt(chest, "cloak");
        cloak2 = cloak == null ? null : cloak.getChild("cloak_2");
        robeFront = opt(hips, "robe_front");
        robeFront2 = robeFront == null ? null : robeFront.getChild("robe_front_2");
        robeBack = opt(hips, "robe_back");
        robeBack2 = robeBack == null ? null : robeBack.getChild("robe_back_2");
    }

    static ModelPart opt(ModelPart parent, String name) {
        try {
            return parent.getChild(name);
        } catch (java.util.NoSuchElementException e) {
            return null;
        }
    }

    public static LayerDefinition createBladeLayer() {
        // GENERATED-START dusk_blade (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(32, 12).mirror(false).addBox(-2.96F, -1.3F, -1.74F, 5.92F, 3.04F, 3.48F)
                        .texOffs(86, 22).mirror(false).addBox(-3.13F, -1.57F, -1.91F, 6.26F, 1.04F, 3.83F)
                        .texOffs(67, 37).mirror(false).addBox(-0.52F, -1.65F, -2.09F, 1.04F, 1.04F, 0.35F),
                PartPose.offsetAndRotation(0F, 11.65F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(65, 0).mirror(false).addBox(-1.3F, -0.43F, -1.39F, 2.61F, 5.92F, 2.78F),
                PartPose.offsetAndRotation(1.57F, 1.22F, 0F, -0.04F, 0F, -0.03F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(53, 12).mirror(false).addBox(-1.13F, 0F, -1.22F, 2.26F, 4.7F, 2.44F)
                        .texOffs(109, 22).mirror(false).addBox(-1.3F, 0.35F, -1.48F, 2.61F, 4F, 1.04F),
                PartPose.offsetAndRotation(0F, 5.39F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(0, 30).mirror(false).addBox(-1.22F, 0F, -2.26F, 2.44F, 1.22F, 3.48F)
                        .texOffs(16, 44).mirror(false).addBox(-0.87F, 0.26F, -2.96F, 1.74F, 0.87F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.52F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(78, 0).mirror().addBox(-1.3F, -0.43F, -1.39F, 2.61F, 5.92F, 2.78F),
                PartPose.offsetAndRotation(-1.57F, 1.22F, 0F, -0.04F, 0F, 0.03F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(66, 12).mirror().addBox(-1.13F, 0F, -1.22F, 2.26F, 4.7F, 2.44F)
                        .texOffs(15, 30).mirror().addBox(-1.3F, 0.35F, -1.48F, 2.61F, 4F, 1.04F),
                PartPose.offsetAndRotation(0F, 5.39F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(26, 30).mirror().addBox(-1.22F, 0F, -2.26F, 2.44F, 1.22F, 3.48F)
                        .texOffs(23, 44).mirror().addBox(-0.87F, 0.26F, -2.96F, 1.74F, 0.87F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.52F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(91, 0).mirror(false).addBox(-2.61F, -4.35F, -1.57F, 5.22F, 4.52F, 3.13F),
                PartPose.offsetAndRotation(0F, -1.3F, 0F, 0.02F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(42, 0).mirror(false).addBox(-3.31F, -5.65F, -1.83F, 6.61F, 5.74F, 3.65F)
                        .texOffs(41, 30).mirror(false).addBox(-3.13F, -5.39F, -2.26F, 6.26F, 4.52F, 0.7F)
                        .texOffs(58, 30).mirror(false).addBox(-0.35F, -5.39F, -2.44F, 0.7F, 4.52F, 0.26F)
                        .texOffs(74, 37).mirror(false).addBox(-0.78F, -4.35F, -2.61F, 1.57F, 1.57F, 0.43F),
                PartPose.offsetAndRotation(0F, -4.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(29, 37).mirror(false).addBox(-0.87F, -1.57F, -0.87F, 1.74F, 1.74F, 1.74F),
                PartPose.offsetAndRotation(0F, -5.65F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-2.09F, -5.05F, -2.44F, 4.18F, 5.05F, 4.52F)
                        .texOffs(38, 37).mirror(false).addBox(-1.39F, -0.87F, -2.78F, 2.78F, 1.04F, 1.04F)
                        .texOffs(30, 44).mirror(false).addBox(-2.17F, -3.39F, -2.57F, 4.35F, 0.43F, 0.26F)
                        .texOffs(43, 44).mirror(false).addBox(-1.74F, -2.96F, -2.52F, 1.22F, 0.52F, 0.17F)
                        .texOffs(50, 44).mirror().addBox(0.52F, -2.96F, -2.52F, 1.22F, 0.52F, 0.17F)
                        .texOffs(81, 37).mirror(false).addBox(-0.35F, -2.78F, -2.87F, 0.7F, 1.39F, 0.52F)
                        .texOffs(0, 22).mirror(false).addBox(-2.26F, -5.39F, -2.09F, 4.52F, 1.39F, 4.7F)
                        .texOffs(21, 22).mirror(false).addBox(-2.35F, -4.35F, 0F, 4.7F, 4F, 2.61F)
                        .texOffs(86, 37).mirror(false).addBox(-2.17F, -2.26F, -2.7F, 4.35F, 1.74F, 0.43F),
                PartPose.offsetAndRotation(0F, -1.39F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(63, 30).mirror(false).addBox(-0.26F, -0.7F, 0F, 0.52F, 1.39F, 3.83F)
                        .texOffs(99, 37).mirror(false).addBox(-0.22F, -1.22F, 2.61F, 0.43F, 0.7F, 1.57F),
                PartPose.offsetAndRotation(2F, -2.78F, 0.17F, 0.45F, 0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(74, 30).mirror().addBox(-0.26F, -0.7F, 0F, 0.52F, 1.39F, 3.83F)
                        .texOffs(106, 37).mirror().addBox(-0.22F, -1.22F, 2.61F, 0.43F, 0.7F, 1.57F),
                PartPose.offsetAndRotation(-2F, -2.78F, 0.17F, 0.45F, -0.55F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create()
                        .texOffs(38, 22).mirror(false).addBox(-2.09F, 0F, -0.52F, 4.18F, 4.35F, 1.04F),
                PartPose.offsetAndRotation(0F, -2.61F, 2.44F, 0.12F, 0F, 0F));
        p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(85, 30).mirror(false).addBox(-1.74F, 0F, -0.52F, 3.48F, 3.48F, 1.04F),
                PartPose.offsetAndRotation(0F, 4.18F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(112, 0).mirror(false).addBox(-1.04F, -1.04F, -1.13F, 2.09F, 5.39F, 2.26F),
                PartPose.offsetAndRotation(4F, -4.78F, 0F, 0F, 0F, -0.06F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(53, 22).mirror(false).addBox(-0.87F, 0F, -0.96F, 1.74F, 4.35F, 1.91F)
                        .texOffs(98, 30).mirror(false).addBox(-1.13F, 0.52F, -1.22F, 2.26F, 2.96F, 2.44F),
                PartPose.offsetAndRotation(0F, 4.87F, 0F, -0.12F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(11, 37).mirror(false).addBox(-0.78F, 0F, -0.87F, 1.57F, 2.09F, 1.74F)
                        .texOffs(113, 37).mirror(false).addBox(-0.7F, 1.91F, -0.78F, 1.39F, 0.87F, 1.57F),
                PartPose.offsetAndRotation(0F, 4.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                        .texOffs(62, 22).mirror(false).addBox(-1.39F, -1.22F, -1.57F, 2.96F, 2.09F, 3.13F),
                PartPose.offsetAndRotation(0.35F, -0.87F, 0F, 0F, 0F, 0.2F));
        p_left_pauldron.addOrReplaceChild("pauldron_crystal", CubeListBuilder.create()
                        .texOffs(122, 37).mirror(false).addBox(-0.43F, -1.91F, -0.43F, 0.87F, 1.91F, 0.87F),
                PartPose.offsetAndRotation(0.87F, -1.04F, 0F, 0.2F, 0F, 0.5F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 12).mirror().addBox(-1.04F, -1.04F, -1.13F, 2.09F, 5.39F, 2.26F),
                PartPose.offsetAndRotation(-4F, -4.78F, 0F, 0F, 0F, 0.06F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(77, 22).mirror().addBox(-0.87F, 0F, -0.96F, 1.74F, 4.35F, 1.91F)
                        .texOffs(111, 30).mirror().addBox(-1.13F, 0.52F, -1.22F, 2.26F, 2.96F, 2.44F),
                PartPose.offsetAndRotation(0F, 4.87F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(20, 37).mirror().addBox(-0.78F, 0F, -0.87F, 1.57F, 2.09F, 1.74F)
                        .texOffs(0, 44).mirror().addBox(-0.7F, 1.91F, -0.78F, 1.39F, 0.87F, 1.57F),
                PartPose.offsetAndRotation(0F, 4.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(49, 37).mirror(false).addBox(-0.43F, -0.43F, -0.87F, 0.87F, 0.87F, 2.26F)
                        .texOffs(9, 44).mirror(false).addBox(-0.87F, -0.52F, -1.39F, 1.74F, 1.04F, 0.52F)
                        .texOffs(21, 0).mirror(false).addBox(-0.22F, -0.52F, -9.57F, 0.43F, 1.04F, 8.18F)
                        .texOffs(13, 12).mirror(false).addBox(-0.26F, 0.52F, -9.22F, 0.52F, 0.43F, 7.48F),
                PartPose.offsetAndRotation(0F, 1.22F, 0F, 0.6F, 0F, 0F));
        p_weapon.addOrReplaceChild("weapon_tip", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-0.22F, -0.52F, -3.13F, 0.43F, 1.04F, 3.13F)
                        .texOffs(58, 37).mirror(false).addBox(-0.26F, 0.52F, -2.96F, 0.52F, 0.35F, 2.61F),
                PartPose.offsetAndRotation(0F, 0F, -9.57F, -0.35F, 0F, 0F));
        PartDefinition p_cloak = p_chest.addOrReplaceChild("cloak", CubeListBuilder.create()
                        .texOffs(79, 12).mirror(false).addBox(-3.31F, 0F, -0.26F, 6.61F, 6.96F, 0.52F),
                PartPose.offsetAndRotation(0F, -5.39F, 1.91F, 0.08F, 0F, 0F));
        p_cloak.addOrReplaceChild("cloak_2", CubeListBuilder.create()
                        .texOffs(96, 12).mirror(false).addBox(-3.13F, 0F, -0.26F, 6.26F, 6.09F, 0.52F),
                PartPose.offsetAndRotation(0F, 6.79F, 0F, 0.05F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END dusk_blade
    }

    public static LayerDefinition createArcherLayer() {
        // GENERATED-START dusk_archer (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(35, 19).mirror(false).addBox(-2.92F, -1.29F, -1.72F, 5.85F, 3.01F, 3.44F)
                        .texOffs(50, 29).mirror(false).addBox(-3.1F, -1.55F, -1.89F, 6.19F, 1.03F, 3.78F)
                        .texOffs(35, 44).mirror(false).addBox(-0.52F, -1.63F, -2.06F, 1.03F, 1.03F, 0.34F),
                PartPose.offsetAndRotation(0F, 11.78F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(72, 0).mirror(false).addBox(-1.29F, -0.43F, -1.38F, 2.58F, 5.85F, 2.75F),
                PartPose.offsetAndRotation(1.55F, 1.2F, 0F, -0.04F, 0F, -0.03F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(56, 19).mirror(false).addBox(-1.12F, 0F, -1.2F, 2.24F, 4.65F, 2.41F)
                        .texOffs(73, 29).mirror(false).addBox(-1.29F, 0.34F, -1.46F, 2.58F, 3.96F, 1.03F),
                PartPose.offsetAndRotation(0F, 5.33F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(84, 29).mirror(false).addBox(-1.2F, 0F, -2.24F, 2.41F, 1.2F, 3.44F)
                        .texOffs(101, 44).mirror(false).addBox(-0.86F, 0.26F, -2.92F, 1.72F, 0.86F, 0.86F),
                PartPose.offsetAndRotation(0F, 4.47F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(85, 0).mirror().addBox(-1.29F, -0.43F, -1.38F, 2.58F, 5.85F, 2.75F),
                PartPose.offsetAndRotation(-1.55F, 1.2F, 0F, -0.04F, 0F, 0.03F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(69, 19).mirror().addBox(-1.12F, 0F, -1.2F, 2.24F, 4.65F, 2.41F)
                        .texOffs(99, 29).mirror().addBox(-1.29F, 0.34F, -1.46F, 2.58F, 3.96F, 1.03F),
                PartPose.offsetAndRotation(0F, 5.33F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(110, 29).mirror().addBox(-1.2F, 0F, -2.24F, 2.41F, 1.2F, 3.44F)
                        .texOffs(108, 44).mirror().addBox(-0.86F, 0.26F, -2.92F, 1.72F, 0.86F, 0.86F),
                PartPose.offsetAndRotation(0F, 4.47F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(98, 0).mirror(false).addBox(-2.58F, -4.3F, -1.55F, 5.16F, 4.47F, 3.1F),
                PartPose.offsetAndRotation(0F, -1.29F, 0F, 0.02F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(5, 0).mirror(false).addBox(-3.27F, -5.59F, -1.81F, 6.54F, 5.68F, 3.61F)
                        .texOffs(0, 37).mirror(false).addBox(-3.1F, -5.33F, -2.24F, 6.19F, 4.47F, 0.69F)
                        .texOffs(17, 37).mirror(false).addBox(-0.34F, -5.33F, -2.41F, 0.69F, 4.47F, 0.26F)
                        .texOffs(42, 44).mirror(false).addBox(-0.77F, -4.3F, -2.58F, 1.55F, 1.55F, 0.43F),
                PartPose.offsetAndRotation(0F, -4.3F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(120, 37).mirror(false).addBox(-0.86F, -1.55F, -0.86F, 1.72F, 1.72F, 1.72F),
                PartPose.offsetAndRotation(0F, -5.59F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 0).mirror(false).addBox(-2.06F, -4.99F, -2.41F, 4.13F, 4.99F, 4.47F)
                        .texOffs(0, 44).mirror(false).addBox(-1.38F, -0.86F, -2.75F, 2.75F, 1.03F, 1.03F)
                        .texOffs(115, 44).mirror(false).addBox(-2.15F, -3.35F, -2.54F, 4.3F, 0.43F, 0.26F)
                        .texOffs(0, 49).mirror(false).addBox(-1.72F, -2.92F, -2.49F, 1.2F, 0.52F, 0.17F)
                        .texOffs(7, 49).mirror().addBox(0.52F, -2.92F, -2.49F, 1.2F, 0.52F, 0.17F)
                        .texOffs(49, 44).mirror(false).addBox(-0.34F, -2.75F, -2.84F, 0.69F, 1.38F, 0.52F)
                        .texOffs(92, 19).mirror(false).addBox(-2.24F, -5.33F, -2.06F, 4.47F, 1.38F, 4.65F)
                        .texOffs(0, 29).mirror(false).addBox(-2.32F, -4.3F, 0F, 4.65F, 3.96F, 2.58F),
                PartPose.offsetAndRotation(0F, -1.38F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(22, 37).mirror(false).addBox(-0.26F, -0.69F, 0F, 0.52F, 1.38F, 3.78F)
                        .texOffs(54, 44).mirror(false).addBox(-0.22F, -1.2F, 2.58F, 0.43F, 0.69F, 1.55F),
                PartPose.offsetAndRotation(1.98F, -2.75F, 0.17F, 0.45F, 0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(33, 37).mirror().addBox(-0.26F, -0.69F, 0F, 0.52F, 1.38F, 3.78F)
                        .texOffs(61, 44).mirror().addBox(-0.22F, -1.2F, 2.58F, 0.43F, 0.69F, 1.55F),
                PartPose.offsetAndRotation(-1.98F, -2.75F, 0.17F, 0.45F, -0.55F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create()
                        .texOffs(17, 29).mirror(false).addBox(-2.06F, 0F, -0.52F, 4.13F, 4.3F, 1.03F),
                PartPose.offsetAndRotation(0F, -2.58F, 2.41F, 0.12F, 0F, 0F));
        p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(44, 37).mirror(false).addBox(-1.72F, 0F, -0.52F, 3.44F, 3.44F, 1.03F),
                PartPose.offsetAndRotation(0F, 4.13F, 0F, 0.05F, 0F, 0F));
        p_head.addOrReplaceChild("hood", CubeListBuilder.create()
                        .texOffs(49, 0).mirror(false).addBox(-2.49F, -3.1F, -2.58F, 4.99F, 3.96F, 5.16F)
                        .texOffs(57, 37).mirror(false).addBox(-2.49F, 0.86F, -0.86F, 4.99F, 1.72F, 3.44F),
                PartPose.offsetAndRotation(0F, -2.58F, 0.34F, 0F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 19).mirror(false).addBox(-1.03F, -1.03F, -1.12F, 2.06F, 5.33F, 2.24F),
                PartPose.offsetAndRotation(3.96F, -4.73F, 0F, 0F, 0F, -0.06F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(32, 29).mirror(false).addBox(-0.86F, 0F, -0.95F, 1.72F, 4.3F, 1.89F)
                        .texOffs(76, 37).mirror(false).addBox(-1.12F, 0.52F, -1.2F, 2.24F, 2.92F, 2.41F),
                PartPose.offsetAndRotation(0F, 4.82F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(102, 37).mirror(false).addBox(-0.77F, 0F, -0.86F, 1.55F, 2.06F, 1.72F)
                        .texOffs(68, 44).mirror(false).addBox(-0.69F, 1.89F, -0.77F, 1.38F, 0.86F, 1.55F),
                PartPose.offsetAndRotation(0F, 4.3F, 0F, 0F, 0F, 0F));
        PartDefinition p_bow = p_left_hand.addOrReplaceChild("bow", CubeListBuilder.create()
                        .texOffs(11, 44).mirror(false).addBox(-0.43F, -1.03F, -0.43F, 0.86F, 2.06F, 0.86F)
                        .texOffs(0, 0).mirror(false).addBox(-0.09F, -8.17F, 1.38F, 0.17F, 16.34F, 0.17F),
                PartPose.offsetAndRotation(0F, 1.2F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_bow_upper = p_bow.addOrReplaceChild("bow_upper", CubeListBuilder.create()
                        .texOffs(82, 19).mirror(false).addBox(-0.34F, -6.02F, -0.34F, 0.69F, 6.02F, 0.69F),
                PartPose.offsetAndRotation(0F, -0.86F, 0F, -0.18F, 0F, 0F));
        p_bow_upper.addOrReplaceChild("bow_upper_tip", CubeListBuilder.create()
                        .texOffs(16, 44).mirror(false).addBox(-0.26F, -2.06F, -0.26F, 0.52F, 2.06F, 0.52F)
                        .texOffs(14, 49).mirror(false).addBox(-0.39F, -2.58F, -0.39F, 0.77F, 0.86F, 0.77F),
                PartPose.offsetAndRotation(0F, -5.85F, 0F, 0.6F, 0F, 0F));
        PartDefinition p_bow_lower = p_bow.addOrReplaceChild("bow_lower", CubeListBuilder.create()
                        .texOffs(87, 19).mirror(false).addBox(-0.34F, 0F, -0.34F, 0.69F, 6.02F, 0.69F),
                PartPose.offsetAndRotation(0F, 0.86F, 0F, 0.18F, 0F, 0F));
        p_bow_lower.addOrReplaceChild("bow_lower_tip", CubeListBuilder.create()
                        .texOffs(21, 44).mirror(false).addBox(-0.26F, 0F, -0.26F, 0.52F, 2.06F, 0.52F)
                        .texOffs(19, 49).mirror(false).addBox(-0.39F, 1.72F, -0.39F, 0.77F, 0.86F, 0.77F),
                PartPose.offsetAndRotation(0F, 5.85F, 0F, -0.6F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(13, 19).mirror().addBox(-1.03F, -1.03F, -1.12F, 2.06F, 5.33F, 2.24F),
                PartPose.offsetAndRotation(-3.96F, -4.73F, 0F, 0F, 0F, 0.06F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(41, 29).mirror().addBox(-0.86F, 0F, -0.95F, 1.72F, 4.3F, 1.89F)
                        .texOffs(89, 37).mirror().addBox(-1.12F, 0.52F, -1.2F, 2.24F, 2.92F, 2.41F),
                PartPose.offsetAndRotation(0F, 4.82F, 0F, -0.12F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(111, 37).mirror().addBox(-0.77F, 0F, -0.86F, 1.55F, 2.06F, 1.72F)
                        .texOffs(77, 44).mirror().addBox(-0.69F, 1.89F, -0.77F, 1.38F, 0.86F, 1.55F)
                        .texOffs(26, 44).mirror().addBox(-0.86F, 0.34F, -0.95F, 1.72F, 1.2F, 1.89F),
                PartPose.offsetAndRotation(0F, 4.3F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("quiver", CubeListBuilder.create()
                        .texOffs(26, 19).mirror(false).addBox(-0.95F, -2.58F, -0.69F, 1.89F, 6.88F, 1.55F)
                        .texOffs(86, 44).mirror(false).addBox(-0.65F, -4.3F, -0.17F, 0.26F, 1.89F, 0.26F)
                        .texOffs(24, 49).mirror(false).addBox(-0.77F, -4.82F, -0.3F, 0.52F, 0.69F, 0.52F)
                        .texOffs(91, 44).mirror(false).addBox(-0.13F, -3.96F, -0.17F, 0.26F, 1.89F, 0.26F)
                        .texOffs(29, 49).mirror(false).addBox(-0.26F, -4.47F, -0.3F, 0.52F, 0.69F, 0.52F)
                        .texOffs(96, 44).mirror(false).addBox(0.39F, -3.61F, -0.17F, 0.26F, 1.89F, 0.26F)
                        .texOffs(34, 49).mirror(false).addBox(0.26F, -4.13F, -0.3F, 0.52F, 0.69F, 0.52F),
                PartPose.offsetAndRotation(1.38F, -3.44F, 2.06F, 0.2F, 0F, -0.45F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END dusk_archer
    }

    public static LayerDefinition createHexweaverLayer() {
        // GENERATED-START hexweaver (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 12).mirror(false).addBox(-3.04F, -1.34F, -1.79F, 6.07F, 3.12F, 3.57F)
                        .texOffs(104, 21).mirror(false).addBox(-3.21F, -1.61F, -1.96F, 6.43F, 1.07F, 3.93F)
                        .texOffs(76, 36).mirror(false).addBox(-0.54F, -1.7F, -2.14F, 1.07F, 1.07F, 0.36F),
                PartPose.offsetAndRotation(0F, 11.32F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(21, 0).mirror(false).addBox(-1.34F, -0.45F, -1.43F, 2.68F, 6.07F, 2.86F),
                PartPose.offsetAndRotation(1.61F, 1.25F, 0F, -0.04F, 0F, -0.03F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(23, 12).mirror(false).addBox(-1.16F, 0F, -1.25F, 2.32F, 4.82F, 2.5F)
                        .texOffs(66, 12).mirror(false).addBox(-1.34F, 0.36F, -1.52F, 2.68F, 4.11F, 1.07F),
                PartPose.offsetAndRotation(0F, 5.54F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(0, 29).mirror(false).addBox(-1.25F, 0F, -2.32F, 2.5F, 1.25F, 3.57F)
                        .texOffs(9, 43).mirror(false).addBox(-0.89F, 0.27F, -3.04F, 1.79F, 0.89F, 0.89F),
                PartPose.offsetAndRotation(0F, 4.64F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(34, 0).mirror().addBox(-1.34F, -0.45F, -1.43F, 2.68F, 6.07F, 2.86F),
                PartPose.offsetAndRotation(-1.61F, 1.25F, 0F, -0.04F, 0F, 0.03F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(36, 12).mirror().addBox(-1.16F, 0F, -1.25F, 2.32F, 4.82F, 2.5F)
                        .texOffs(77, 12).mirror().addBox(-1.34F, 0.36F, -1.52F, 2.68F, 4.11F, 1.07F),
                PartPose.offsetAndRotation(0F, 5.54F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(15, 29).mirror().addBox(-1.25F, 0F, -2.32F, 2.5F, 1.25F, 3.57F)
                        .texOffs(16, 43).mirror().addBox(-0.89F, 0.27F, -3.04F, 1.79F, 0.89F, 0.89F),
                PartPose.offsetAndRotation(0F, 4.64F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(70, 0).mirror(false).addBox(-2.68F, -4.46F, -1.61F, 5.36F, 4.64F, 3.21F),
                PartPose.offsetAndRotation(0F, -1.34F, 0F, 0.02F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(47, 0).mirror(false).addBox(-3.39F, -5.8F, -1.87F, 6.79F, 5.89F, 3.75F)
                        .texOffs(30, 29).mirror(false).addBox(-3.21F, -5.54F, -2.32F, 6.43F, 4.64F, 0.71F)
                        .texOffs(47, 29).mirror(false).addBox(-0.36F, -5.54F, -2.5F, 0.71F, 4.64F, 0.27F)
                        .texOffs(83, 36).mirror(false).addBox(-0.8F, -4.46F, -2.68F, 1.61F, 1.61F, 0.45F),
                PartPose.offsetAndRotation(0F, -4.46F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(42, 36).mirror(false).addBox(-0.89F, -1.61F, -0.89F, 1.79F, 1.79F, 1.79F),
                PartPose.offsetAndRotation(0F, -5.8F, -0.18F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-2.14F, -5.18F, -2.5F, 4.29F, 5.18F, 4.64F)
                        .texOffs(51, 36).mirror(false).addBox(-1.43F, -0.89F, -2.86F, 2.86F, 1.07F, 1.07F)
                        .texOffs(23, 43).mirror(false).addBox(-2.23F, -3.48F, -2.63F, 4.46F, 0.45F, 0.27F)
                        .texOffs(36, 43).mirror(false).addBox(-1.79F, -3.04F, -2.59F, 1.25F, 0.54F, 0.18F)
                        .texOffs(43, 43).mirror().addBox(0.54F, -3.04F, -2.59F, 1.25F, 0.54F, 0.18F)
                        .texOffs(90, 36).mirror(false).addBox(-0.36F, -2.86F, -2.95F, 0.71F, 1.43F, 0.54F)
                        .texOffs(88, 12).mirror(false).addBox(-2.32F, -5.54F, -2.14F, 4.64F, 1.43F, 4.82F)
                        .texOffs(49, 12).mirror(false).addBox(-2.41F, -4.46F, 0F, 4.82F, 4.11F, 2.68F),
                PartPose.offsetAndRotation(0F, -1.43F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(52, 29).mirror(false).addBox(-0.27F, -0.71F, 0F, 0.54F, 1.43F, 3.93F)
                        .texOffs(95, 36).mirror(false).addBox(-0.22F, -1.25F, 2.68F, 0.45F, 0.71F, 1.61F),
                PartPose.offsetAndRotation(2.05F, -2.86F, 0.18F, 0.45F, 0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(63, 29).mirror().addBox(-0.27F, -0.71F, 0F, 0.54F, 1.43F, 3.93F)
                        .texOffs(102, 36).mirror().addBox(-0.22F, -1.25F, 2.68F, 0.45F, 0.71F, 1.61F),
                PartPose.offsetAndRotation(-2.05F, -2.86F, 0.18F, 0.45F, -0.55F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create()
                        .texOffs(109, 12).mirror(false).addBox(-2.14F, 0F, -0.54F, 4.29F, 4.46F, 1.07F),
                PartPose.offsetAndRotation(0F, -2.68F, 2.5F, 0.12F, 0F, 0F));
        p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(74, 29).mirror(false).addBox(-1.79F, 0F, -0.54F, 3.57F, 3.57F, 1.07F),
                PartPose.offsetAndRotation(0F, 4.29F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_circlet = p_head.addOrReplaceChild("circlet", CubeListBuilder.create()
                        .texOffs(87, 29).mirror(false).addBox(-2.41F, -0.36F, -2.68F, 4.82F, 0.71F, 5F)
                        .texOffs(50, 43).mirror(false).addBox(-0.45F, -0.89F, -2.95F, 0.89F, 0.89F, 0.45F),
                PartPose.offsetAndRotation(0F, -4.82F, 0F, 0.1F, 0F, 0F));
        p_circlet.addOrReplaceChild("twig_0", CubeListBuilder.create()
                        .texOffs(109, 36).mirror(false).addBox(-0.27F, -1.75F, -0.27F, 0.54F, 1.75F, 0.54F),
                PartPose.offsetAndRotation(-1.43F, -0.27F, -2.32F, -0.3F, 0F, -0.5F));
        p_circlet.addOrReplaceChild("twig_1", CubeListBuilder.create()
                        .texOffs(62, 36).mirror(false).addBox(-0.27F, -2.32F, -0.27F, 0.54F, 2.32F, 0.54F),
                PartPose.offsetAndRotation(0F, -0.27F, -2.32F, -0.3F, 0F, 0F));
        p_circlet.addOrReplaceChild("twig_2", CubeListBuilder.create()
                        .texOffs(114, 36).mirror(false).addBox(-0.27F, -1.75F, -0.27F, 0.54F, 1.75F, 0.54F),
                PartPose.offsetAndRotation(1.43F, -0.27F, -2.32F, -0.3F, 0F, 0.5F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(91, 0).mirror(false).addBox(-1.07F, -1.07F, -1.16F, 2.14F, 5.54F, 2.32F),
                PartPose.offsetAndRotation(4.11F, -4.91F, 0F, 0F, 0F, -0.06F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(0, 21).mirror(false).addBox(-0.89F, 0F, -0.98F, 1.79F, 4.46F, 1.96F)
                        .texOffs(9, 21).mirror(false).addBox(-1.16F, 0.54F, -1.25F, 2.32F, 3.04F, 2.5F),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(15, 36).mirror(false).addBox(-0.8F, 0F, -0.89F, 1.61F, 2.14F, 1.79F)
                        .texOffs(119, 36).mirror(false).addBox(-0.71F, 1.96F, -0.8F, 1.43F, 0.89F, 1.61F),
                PartPose.offsetAndRotation(0F, 4.46F, 0F, 0F, 0F, 0F));
        PartDefinition p_focus = p_left_hand.addOrReplaceChild("focus", CubeListBuilder.create()
                        .texOffs(24, 36).mirror(false).addBox(-0.8F, -1.25F, -0.8F, 1.61F, 2.5F, 1.61F),
                PartPose.offsetAndRotation(0F, 3.21F, -1.43F, 0F, 0F, 0F));
        p_focus.addOrReplaceChild("focus_facet", CubeListBuilder.create()
                        .texOffs(67, 36).mirror(false).addBox(-0.62F, -0.8F, -0.62F, 1.25F, 1.61F, 1.25F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.785F, 0F));
        p_left_forearm.addOrReplaceChild("left_sleeve", CubeListBuilder.create()
                        .texOffs(22, 21).mirror(false).addBox(-1.43F, 0F, -1.43F, 2.86F, 3.93F, 2.86F),
                PartPose.offsetAndRotation(0F, 0.45F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(104, 0).mirror().addBox(-1.07F, -1.07F, -1.16F, 2.14F, 5.54F, 2.32F),
                PartPose.offsetAndRotation(-4.11F, -4.91F, 0F, 0F, 0F, 0.06F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(35, 21).mirror().addBox(-0.89F, 0F, -0.98F, 1.79F, 4.46F, 1.96F)
                        .texOffs(44, 21).mirror().addBox(-1.16F, 0.54F, -1.25F, 2.32F, 3.04F, 2.5F),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.12F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(33, 36).mirror().addBox(-0.8F, 0F, -0.89F, 1.61F, 2.14F, 1.79F)
                        .texOffs(0, 43).mirror().addBox(-0.71F, 1.96F, -0.8F, 1.43F, 0.89F, 1.61F),
                PartPose.offsetAndRotation(0F, 4.46F, 0F, 0F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_sleeve", CubeListBuilder.create()
                        .texOffs(57, 21).mirror().addBox(-1.43F, 0F, -1.43F, 2.86F, 3.93F, 2.86F),
                PartPose.offsetAndRotation(0F, 0.45F, 0F, 0F, 0F, 0F));
        PartDefinition p_robe_front = p_hips.addOrReplaceChild("robe_front", CubeListBuilder.create()
                        .texOffs(70, 21).mirror(false).addBox(-3.04F, 0F, -0.36F, 6.07F, 5.36F, 0.71F),
                PartPose.offsetAndRotation(0F, 1.43F, -1.87F, -0.06F, 0F, 0F));
        p_robe_front.addOrReplaceChild("robe_front_2", CubeListBuilder.create()
                        .texOffs(108, 29).mirror(false).addBox(-2.86F, 0F, -0.36F, 5.71F, 4.46F, 0.71F)
                        .texOffs(55, 43).mirror(false).addBox(-2.5F, 3.57F, -0.49F, 5F, 0.36F, 0.18F),
                PartPose.offsetAndRotation(0F, 5.18F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_robe_back = p_hips.addOrReplaceChild("robe_back", CubeListBuilder.create()
                        .texOffs(87, 21).mirror(false).addBox(-3.04F, 0F, -0.36F, 6.07F, 5.36F, 0.71F),
                PartPose.offsetAndRotation(0F, 1.43F, 1.87F, 0.06F, 0F, 0F));
        p_robe_back.addOrReplaceChild("robe_back_2", CubeListBuilder.create()
                        .texOffs(0, 36).mirror(false).addBox(-2.86F, 0F, -0.36F, 5.71F, 4.46F, 0.71F)
                        .texOffs(68, 43).mirror(false).addBox(-2.5F, 3.57F, 0.31F, 5F, 0.36F, 0.18F),
                PartPose.offsetAndRotation(0F, 5.18F, 0F, 0.04F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END hexweaver
    }

    public static LayerDefinition createWardenLayer() {
        // GENERATED-START dusk_warden (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(0, 50).mirror(false).addBox(-3.64F, -1.61F, -2.14F, 7.28F, 3.75F, 4.28F)
                        .texOffs(42, 70).mirror(false).addBox(-3.85F, -1.93F, -2.35F, 7.71F, 1.28F, 4.71F)
                        .texOffs(58, 94).mirror(false).addBox(-0.64F, -2.03F, -2.57F, 1.28F, 1.28F, 0.43F)
                        .texOffs(33, 87).mirror(false).addBox(-4.07F, 1.07F, -2.57F, 8.13F, 3.21F, 0.86F)
                        .texOffs(54, 87).mirror(false).addBox(-4.07F, 1.07F, 1.71F, 8.13F, 3.21F, 0.86F),
                PartPose.offsetAndRotation(0F, 8.8F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(73, 25).mirror(false).addBox(-1.61F, -0.54F, -1.71F, 3.21F, 7.28F, 3.42F),
                PartPose.offsetAndRotation(1.93F, 1.5F, 0F, -0.04F, 0F, -0.03F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(27, 50).mirror(false).addBox(-1.39F, 0F, -1.5F, 2.78F, 5.78F, 3F)
                        .texOffs(69, 70).mirror(false).addBox(-1.61F, 0.43F, -1.82F, 3.21F, 4.92F, 1.28F)
                        .texOffs(0, 39).mirror(false).addBox(-1.71F, 0.21F, -1.93F, 3.42F, 5.35F, 3.85F),
                PartPose.offsetAndRotation(0F, 6.64F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(82, 70).mirror(false).addBox(-1.5F, 0F, -2.78F, 3F, 1.5F, 4.28F)
                        .texOffs(111, 87).mirror(false).addBox(-1.07F, 0.32F, -3.64F, 2.14F, 1.07F, 1.07F),
                PartPose.offsetAndRotation(0F, 5.57F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(90, 25).mirror().addBox(-1.61F, -0.54F, -1.71F, 3.21F, 7.28F, 3.42F),
                PartPose.offsetAndRotation(-1.93F, 1.5F, 0F, -0.04F, 0F, 0.03F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(40, 50).mirror().addBox(-1.39F, 0F, -1.5F, 2.78F, 5.78F, 3F)
                        .texOffs(99, 70).mirror().addBox(-1.61F, 0.43F, -1.82F, 3.21F, 4.92F, 1.28F)
                        .texOffs(17, 39).mirror().addBox(-1.71F, 0.21F, -1.93F, 3.42F, 5.35F, 3.85F),
                PartPose.offsetAndRotation(0F, 6.64F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(112, 70).mirror().addBox(-1.5F, 0F, -2.78F, 3F, 1.5F, 4.28F)
                        .texOffs(0, 94).mirror().addBox(-1.07F, 0.32F, -3.64F, 2.14F, 1.07F, 1.07F),
                PartPose.offsetAndRotation(0F, 5.57F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(34, 39).mirror(false).addBox(-3.21F, -5.35F, -1.93F, 6.42F, 5.57F, 3.85F)
                        .texOffs(57, 39).mirror(false).addBox(-3.64F, -5.35F, -2.46F, 7.28F, 4.71F, 4.92F),
                PartPose.offsetAndRotation(0F, -1.61F, 0F, 0.02F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(84, 0).mirror(false).addBox(-4.07F, -6.96F, -2.25F, 8.13F, 7.06F, 4.5F)
                        .texOffs(0, 79).mirror(false).addBox(-3.85F, -6.64F, -2.78F, 7.71F, 5.57F, 0.86F)
                        .texOffs(19, 79).mirror(false).addBox(-0.43F, -6.64F, -3F, 0.86F, 5.57F, 0.32F)
                        .texOffs(65, 94).mirror(false).addBox(-0.96F, -5.35F, -3.21F, 1.93F, 1.93F, 0.54F)
                        .texOffs(49, 0).mirror(false).addBox(-4.92F, -7.28F, -3.1F, 9.85F, 6.85F, 6.21F)
                        .texOffs(53, 50).mirror(false).addBox(-5.14F, -1.28F, -3.21F, 10.27F, 1.28F, 6.42F),
                PartPose.offsetAndRotation(0F, -5.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(91, 79).mirror(false).addBox(-1.07F, -1.93F, -1.07F, 2.14F, 2.14F, 2.14F),
                PartPose.offsetAndRotation(0F, -6.96F, -0.21F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 25).mirror(false).addBox(-2.57F, -6.21F, -3F, 5.14F, 6.21F, 5.57F)
                        .texOffs(11, 94).mirror(false).addBox(-1.71F, -1.07F, -3.42F, 3.42F, 1.28F, 1.28F)
                        .texOffs(91, 94).mirror(false).addBox(-2.68F, -4.17F, -3.16F, 5.35F, 0.54F, 0.32F)
                        .texOffs(106, 94).mirror(false).addBox(-2.14F, -3.64F, -3.1F, 1.5F, 0.64F, 0.21F)
                        .texOffs(113, 94).mirror().addBox(0.64F, -3.64F, -3.1F, 1.5F, 0.64F, 0.21F)
                        .texOffs(72, 94).mirror(false).addBox(-0.43F, -3.42F, -3.53F, 0.86F, 1.71F, 0.64F)
                        .texOffs(47, 60).mirror(false).addBox(-2.78F, -6.64F, -2.57F, 5.57F, 1.71F, 5.78F)
                        .texOffs(90, 50).mirror(false).addBox(-2.89F, -5.35F, 0F, 5.78F, 4.92F, 3.21F),
                PartPose.offsetAndRotation(0F, -1.71F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(24, 79).mirror(false).addBox(-0.32F, -0.86F, 0F, 0.64F, 1.71F, 4.71F)
                        .texOffs(77, 94).mirror(false).addBox(-0.27F, -1.5F, 3.21F, 0.54F, 0.86F, 1.93F),
                PartPose.offsetAndRotation(2.46F, -3.42F, 0.21F, 0.45F, 0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(37, 79).mirror().addBox(-0.32F, -0.86F, 0F, 0.64F, 1.71F, 4.71F)
                        .texOffs(84, 94).mirror().addBox(-0.27F, -1.5F, 3.21F, 0.54F, 0.86F, 1.93F),
                PartPose.offsetAndRotation(-2.46F, -3.42F, 0.21F, 0.45F, -0.55F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create()
                        .texOffs(72, 60).mirror(false).addBox(-2.57F, 0F, -0.64F, 5.14F, 5.35F, 1.28F),
                PartPose.offsetAndRotation(0F, -3.21F, 3F, 0.12F, 0F, 0F));
        p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(50, 79).mirror(false).addBox(-2.14F, 0F, -0.64F, 4.28F, 4.28F, 1.28F),
                PartPose.offsetAndRotation(0F, 5.14F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_helm = p_head.addOrReplaceChild("helm", CubeListBuilder.create()
                        .texOffs(25, 25).mirror(false).addBox(-3F, -3.64F, -3.32F, 5.99F, 5.35F, 6.21F)
                        .texOffs(0, 99).mirror(false).addBox(-3.1F, -0.43F, -3.53F, 6.21F, 0.64F, 0.43F),
                PartPose.offsetAndRotation(0F, -3.21F, 0F, 0F, 0F, 0F));
        p_helm.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(89, 60).mirror(false).addBox(-0.43F, -3.21F, -1.71F, 0.86F, 3.21F, 3.42F)
                        .texOffs(24, 94).mirror(false).addBox(-0.32F, -4.5F, -0.64F, 0.64F, 1.28F, 1.71F),
                PartPose.offsetAndRotation(0F, -3.64F, -0.54F, -0.25F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(84, 39).mirror(false).addBox(-1.28F, -1.28F, -1.39F, 2.57F, 6.64F, 2.78F),
                PartPose.offsetAndRotation(4.92F, -5.89F, 0F, 0F, 0F, -0.06F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(111, 50).mirror(false).addBox(-1.07F, 0F, -1.18F, 2.14F, 5.35F, 2.35F)
                        .texOffs(65, 79).mirror(false).addBox(-1.39F, 0.64F, -1.5F, 2.78F, 3.64F, 3F)
                        .texOffs(0, 60).mirror(false).addBox(-1.61F, 0.21F, -1.71F, 3.21F, 4.71F, 3.42F),
                PartPose.offsetAndRotation(0F, 5.99F, 0F, -0.12F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(104, 79).mirror(false).addBox(-0.96F, 0F, -1.07F, 1.93F, 2.57F, 2.14F)
                        .texOffs(31, 94).mirror(false).addBox(-0.86F, 2.35F, -0.96F, 1.71F, 1.07F, 1.93F),
                PartPose.offsetAndRotation(0F, 5.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                        .texOffs(100, 60).mirror(false).addBox(-2.35F, -1.71F, -2.35F, 4.71F, 3F, 4.71F),
                PartPose.offsetAndRotation(0.43F, -1.28F, 0F, 0F, 0F, 0.25F));
        p_left_pauldron.addOrReplaceChild("left_crystal_0", CubeListBuilder.create()
                        .texOffs(115, 79).mirror(false).addBox(-0.64F, -3.21F, -0.64F, 1.28F, 3.21F, 1.28F),
                PartPose.offsetAndRotation(0.86F, -1.5F, -0.86F, -0.2F, 0F, 0.4F));
        p_left_pauldron.addOrReplaceChild("left_crystal_1", CubeListBuilder.create()
                        .texOffs(75, 87).mirror(false).addBox(-0.64F, -2.35F, -0.64F, 1.28F, 2.35F, 1.28F),
                PartPose.offsetAndRotation(1.5F, -1.5F, 1.07F, 0.3F, 0F, 0.7F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(97, 39).mirror().addBox(-1.28F, -1.28F, -1.39F, 2.57F, 6.64F, 2.78F),
                PartPose.offsetAndRotation(-4.92F, -5.89F, 0F, 0F, 0F, 0.06F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(17, 60).mirror().addBox(-1.07F, 0F, -1.18F, 2.14F, 5.35F, 2.35F)
                        .texOffs(78, 79).mirror().addBox(-1.39F, 0.64F, -1.5F, 2.78F, 3.64F, 3F)
                        .texOffs(30, 60).mirror().addBox(-1.61F, 0.21F, -1.71F, 3.21F, 4.71F, 3.42F),
                PartPose.offsetAndRotation(0F, 5.99F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(0, 87).mirror().addBox(-0.96F, 0F, -1.07F, 1.93F, 2.57F, 2.14F)
                        .texOffs(40, 94).mirror().addBox(-0.86F, 2.35F, -0.96F, 1.71F, 1.07F, 1.93F),
                PartPose.offsetAndRotation(0F, 5.35F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.54F, -0.54F, -14.98F, 1.07F, 1.07F, 21.41F)
                        .texOffs(11, 87).mirror(false).addBox(-0.64F, -0.64F, -1.61F, 1.28F, 1.28F, 3.21F)
                        .texOffs(84, 87).mirror(false).addBox(-1.07F, -1.07F, -15.63F, 2.14F, 2.14F, 1.71F)
                        .texOffs(52, 25).mirror(false).addBox(-0.32F, -1.71F, -23.55F, 0.64F, 3.42F, 8.13F)
                        .texOffs(95, 87).mirror(false).addBox(-0.27F, -1.07F, -25.26F, 0.54F, 2.14F, 1.93F)
                        .texOffs(49, 94).mirror(false).addBox(-0.64F, -0.64F, 6.42F, 1.28F, 1.28F, 1.28F),
                PartPose.offsetAndRotation(0F, 1.5F, 0F, 0.35F, 0F, 0F));
        PartDefinition p_right_pauldron = p_right_arm.addOrReplaceChild("right_pauldron", CubeListBuilder.create()
                        .texOffs(0, 70).mirror().addBox(-2.35F, -1.71F, -2.35F, 4.71F, 3F, 4.71F),
                PartPose.offsetAndRotation(-0.43F, -1.28F, 0F, 0F, 0F, -0.25F));
        p_right_pauldron.addOrReplaceChild("right_crystal_0", CubeListBuilder.create()
                        .texOffs(24, 87).mirror().addBox(-0.64F, -3.21F, -0.64F, 1.28F, 3.21F, 1.28F),
                PartPose.offsetAndRotation(-0.86F, -1.5F, -0.86F, -0.2F, 0F, -0.4F));
        p_right_pauldron.addOrReplaceChild("right_crystal_1", CubeListBuilder.create()
                        .texOffs(102, 87).mirror().addBox(-0.64F, -2.35F, -0.64F, 1.28F, 2.35F, 1.28F),
                PartPose.offsetAndRotation(-1.5F, -1.5F, 1.07F, 0.3F, 0F, -0.7F));
        PartDefinition p_cloak = p_chest.addOrReplaceChild("cloak", CubeListBuilder.create()
                        .texOffs(107, 25).mirror(false).addBox(-4.5F, 0F, -0.32F, 8.99F, 9.63F, 0.64F),
                PartPose.offsetAndRotation(0F, -7.06F, 3.21F, 0.1F, 0F, 0F));
        p_cloak.addOrReplaceChild("cloak_2", CubeListBuilder.create()
                        .texOffs(21, 70).mirror(false).addBox(-4.28F, 0F, -0.32F, 8.56F, 6.42F, 0.64F),
                PartPose.offsetAndRotation(0F, 9.42F, 0F, 0.05F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END dusk_warden
    }

    public static LayerDefinition createSpellbladeLayer() {
        // GENERATED-START duskborn_spellblade (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(47, 13).mirror(false).addBox(-2.96F, -1.3F, -1.74F, 5.92F, 3.04F, 3.48F)
                        .texOffs(0, 31).mirror(false).addBox(-3.13F, -1.57F, -1.91F, 6.26F, 1.04F, 3.83F)
                        .texOffs(70, 45).mirror(false).addBox(-0.52F, -1.65F, -2.09F, 1.04F, 1.04F, 0.35F)
                        .texOffs(23, 31).mirror(false).addBox(-3.22F, -0.52F, -2.09F, 6.44F, 0.7F, 4.18F),
                PartPose.offsetAndRotation(0F, 11.65F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(90, 0).mirror(false).addBox(-1.3F, -0.43F, -1.39F, 2.61F, 5.92F, 2.78F),
                PartPose.offsetAndRotation(1.57F, 1.22F, 0F, -0.04F, 0F, -0.03F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(68, 13).mirror(false).addBox(-1.13F, 0F, -1.22F, 2.26F, 4.7F, 2.44F)
                        .texOffs(48, 31).mirror(false).addBox(-1.3F, 0.35F, -1.48F, 2.61F, 4F, 1.04F),
                PartPose.offsetAndRotation(0F, 5.39F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(59, 31).mirror(false).addBox(-1.22F, 0F, -2.26F, 2.44F, 1.22F, 3.48F)
                        .texOffs(23, 51).mirror(false).addBox(-0.87F, 0.26F, -2.96F, 1.74F, 0.87F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.52F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(103, 0).mirror().addBox(-1.3F, -0.43F, -1.39F, 2.61F, 5.92F, 2.78F),
                PartPose.offsetAndRotation(-1.57F, 1.22F, 0F, -0.04F, 0F, 0.03F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(81, 13).mirror().addBox(-1.13F, 0F, -1.22F, 2.26F, 4.7F, 2.44F)
                        .texOffs(74, 31).mirror().addBox(-1.3F, 0.35F, -1.48F, 2.61F, 4F, 1.04F),
                PartPose.offsetAndRotation(0F, 5.39F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(85, 31).mirror().addBox(-1.22F, 0F, -2.26F, 2.44F, 1.22F, 3.48F)
                        .texOffs(30, 51).mirror().addBox(-0.87F, 0.26F, -2.96F, 1.74F, 0.87F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.52F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(0, 13).mirror(false).addBox(-2.61F, -4.35F, -1.57F, 5.22F, 4.52F, 3.13F),
                PartPose.offsetAndRotation(0F, -1.3F, 0F, 0.02F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(67, 0).mirror(false).addBox(-3.31F, -5.65F, -1.83F, 6.61F, 5.74F, 3.65F)
                        .texOffs(100, 31).mirror(false).addBox(-3.13F, -5.39F, -2.26F, 6.26F, 4.52F, 0.7F)
                        .texOffs(117, 31).mirror(false).addBox(-0.35F, -5.39F, -2.44F, 0.7F, 4.52F, 0.26F)
                        .texOffs(77, 45).mirror(false).addBox(-0.78F, -4.35F, -2.61F, 1.57F, 1.57F, 0.43F)
                        .texOffs(0, 23).mirror(false).addBox(-1.39F, -5.57F, -2.52F, 2.78F, 5.39F, 0.35F)
                        .texOffs(68, 38).mirror(false).addBox(-0.22F, -5.05F, -2.65F, 0.43F, 4F, 0.17F),
                PartPose.offsetAndRotation(0F, -4.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(15, 45).mirror(false).addBox(-0.87F, -1.57F, -0.87F, 1.74F, 1.74F, 1.74F),
                PartPose.offsetAndRotation(0F, -5.65F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(23, 0).mirror(false).addBox(-2.09F, -5.05F, -2.44F, 4.18F, 5.05F, 4.52F)
                        .texOffs(24, 45).mirror(false).addBox(-1.39F, -0.87F, -2.78F, 2.78F, 1.04F, 1.04F)
                        .texOffs(37, 51).mirror(false).addBox(-2.17F, -3.39F, -2.57F, 4.35F, 0.43F, 0.26F)
                        .texOffs(50, 51).mirror(false).addBox(-1.74F, -2.96F, -2.52F, 1.22F, 0.52F, 0.17F)
                        .texOffs(57, 51).mirror().addBox(0.52F, -2.96F, -2.52F, 1.22F, 0.52F, 0.17F)
                        .texOffs(84, 45).mirror(false).addBox(-0.35F, -2.78F, -2.87F, 0.7F, 1.39F, 0.52F)
                        .texOffs(9, 23).mirror(false).addBox(-2.26F, -5.39F, -2.09F, 4.52F, 1.39F, 4.7F)
                        .texOffs(30, 23).mirror(false).addBox(-2.35F, -4.35F, 0F, 4.7F, 4F, 2.61F)
                        .texOffs(73, 38).mirror(false).addBox(-2.26F, -1.22F, -2.61F, 4.52F, 1.39F, 2.09F)
                        .texOffs(64, 51).mirror(false).addBox(-2.26F, -5.13F, -2.52F, 4.52F, 0.61F, 0.35F)
                        .texOffs(77, 51).mirror(false).addBox(-0.35F, -5.22F, -2.7F, 0.7F, 0.7F, 0.26F),
                PartPose.offsetAndRotation(0F, -1.39F, 0F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(0, 38).mirror(false).addBox(-0.26F, -0.7F, 0F, 0.52F, 1.39F, 3.83F)
                        .texOffs(89, 45).mirror(false).addBox(-0.22F, -1.22F, 2.61F, 0.43F, 0.7F, 1.57F),
                PartPose.offsetAndRotation(2F, -2.78F, 0.17F, 0.45F, 0.55F, 0F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(11, 38).mirror().addBox(-0.26F, -0.7F, 0F, 0.52F, 1.39F, 3.83F)
                        .texOffs(96, 45).mirror().addBox(-0.22F, -1.22F, 2.61F, 0.43F, 0.7F, 1.57F),
                PartPose.offsetAndRotation(-2F, -2.78F, 0.17F, 0.45F, -0.55F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create()
                        .texOffs(47, 23).mirror(false).addBox(-2.09F, 0F, -0.52F, 4.18F, 4.35F, 1.04F),
                PartPose.offsetAndRotation(0F, -2.61F, 2.44F, 0.12F, 0F, 0F));
        p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(22, 38).mirror(false).addBox(-1.74F, 0F, -0.52F, 3.48F, 3.48F, 1.04F),
                PartPose.offsetAndRotation(0F, 4.18F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(21, 13).mirror(false).addBox(-1.04F, -1.04F, -1.13F, 2.09F, 5.39F, 2.26F),
                PartPose.offsetAndRotation(4F, -4.78F, 0F, 0F, 0F, -0.06F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(62, 23).mirror(false).addBox(-0.87F, 0F, -0.96F, 1.74F, 4.35F, 1.91F)
                        .texOffs(35, 38).mirror(false).addBox(-1.13F, 0.52F, -1.22F, 2.26F, 2.96F, 2.44F)
                        .texOffs(71, 23).mirror(false).addBox(-1.22F, 0.35F, -1.3F, 2.44F, 3.48F, 2.61F)
                        .texOffs(90, 38).mirror(false).addBox(-1.3F, 0.87F, -0.87F, 0.17F, 2.44F, 1.74F)
                        .texOffs(82, 51).mirror(false).addBox(-0.78F, 1.04F, -1.39F, 1.57F, 0.35F, 0.17F)
                        .texOffs(89, 51).mirror(false).addBox(-0.78F, 2.26F, -1.39F, 1.57F, 0.35F, 0.17F),
                PartPose.offsetAndRotation(0F, 4.87F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(97, 38).mirror(false).addBox(-0.78F, 0F, -0.87F, 1.57F, 2.09F, 1.74F)
                        .texOffs(103, 45).mirror(false).addBox(-0.7F, 1.91F, -0.78F, 1.39F, 0.87F, 1.57F),
                PartPose.offsetAndRotation(0F, 4.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_focus = p_left_hand.addOrReplaceChild("focus", CubeListBuilder.create()
                        .texOffs(112, 45).mirror(false).addBox(-0.43F, -0.78F, -0.43F, 0.87F, 1.57F, 0.87F),
                PartPose.offsetAndRotation(0F, 2.61F, -1.22F, 0F, 0F, 0F));
        p_focus.addOrReplaceChild("focus_facet", CubeListBuilder.create()
                        .texOffs(117, 45).mirror(false).addBox(-0.35F, -0.52F, -0.35F, 0.7F, 1.04F, 0.7F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.785F, 0F));
        p_left_arm.addOrReplaceChild("left_mantle", CubeListBuilder.create()
                        .texOffs(94, 13).mirror(false).addBox(-1.48F, -0.52F, -1.57F, 2.96F, 3.13F, 3.13F)
                        .texOffs(35, 45).mirror(false).addBox(-1.3F, -0.78F, -1.39F, 2.61F, 0.7F, 2.78F),
                PartPose.offsetAndRotation(0.17F, -1.13F, 0F, 0F, 0F, 0.15F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(34, 13).mirror().addBox(-1.04F, -1.04F, -1.13F, 2.09F, 5.39F, 2.26F),
                PartPose.offsetAndRotation(-4F, -4.78F, 0F, 0F, 0F, 0.06F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(84, 23).mirror().addBox(-0.87F, 0F, -0.96F, 1.74F, 4.35F, 1.91F)
                        .texOffs(48, 38).mirror().addBox(-1.13F, 0.52F, -1.22F, 2.26F, 2.96F, 2.44F),
                PartPose.offsetAndRotation(0F, 4.87F, 0F, -0.12F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(106, 38).mirror().addBox(-0.78F, 0F, -0.87F, 1.57F, 2.09F, 1.74F)
                        .texOffs(0, 51).mirror().addBox(-0.7F, 1.91F, -0.78F, 1.39F, 0.87F, 1.57F),
                PartPose.offsetAndRotation(0F, 4.35F, 0F, 0F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(48, 45).mirror(false).addBox(-0.39F, -0.39F, -0.87F, 0.78F, 0.78F, 2.26F)
                        .texOffs(96, 51).mirror(false).addBox(-0.43F, -0.43F, 1.39F, 0.87F, 0.87F, 0.87F)
                        .texOffs(101, 51).mirror(false).addBox(-1.22F, -0.43F, -1.3F, 2.44F, 0.87F, 0.43F)
                        .texOffs(9, 51).mirror(false).addBox(-0.52F, -0.78F, -1.39F, 1.04F, 1.57F, 0.61F)
                        .texOffs(0, 0).mirror(false).addBox(-0.22F, -0.61F, -11.31F, 0.43F, 1.22F, 9.92F)
                        .texOffs(44, 0).mirror(false).addBox(-0.26F, -0.22F, -10.79F, 0.52F, 0.43F, 9.05F),
                PartPose.offsetAndRotation(0F, 1.22F, 0F, 0.6F, 0F, 0F));
        p_weapon.addOrReplaceChild("weapon_tip", CubeListBuilder.create()
                        .texOffs(16, 51).mirror(false).addBox(-0.17F, -0.39F, -1.39F, 0.35F, 0.78F, 1.39F),
                PartPose.offsetAndRotation(0F, 0F, -11.31F, 0F, 0F, 0F));
        p_right_arm.addOrReplaceChild("right_mantle", CubeListBuilder.create()
                        .texOffs(109, 13).mirror().addBox(-1.48F, -0.52F, -1.57F, 2.96F, 3.13F, 3.13F)
                        .texOffs(57, 45).mirror().addBox(-1.3F, -0.78F, -1.39F, 2.61F, 0.7F, 2.78F),
                PartPose.offsetAndRotation(-0.17F, -1.13F, 0F, 0F, 0F, -0.15F));
        PartDefinition p_cloak = p_chest.addOrReplaceChild("cloak", CubeListBuilder.create()
                        .texOffs(93, 23).mirror(false).addBox(-3.13F, 0F, -0.26F, 6.26F, 5.57F, 0.52F),
                PartPose.offsetAndRotation(0F, -5.39F, 1.91F, 0.08F, 0F, 0F));
        p_cloak.addOrReplaceChild("cloak_2", CubeListBuilder.create()
                        .texOffs(0, 45).mirror(false).addBox(-2.78F, 0F, -0.26F, 5.57F, 4F, 0.52F)
                        .texOffs(110, 51).mirror(false).addBox(-2.61F, 3.48F, -0.35F, 5.22F, 0.35F, 0.17F),
                PartPose.offsetAndRotation(0F, 5.39F, 0F, 0.05F, 0F, 0F));
        p_hips.addOrReplaceChild("sash_tail", CubeListBuilder.create()
                        .texOffs(61, 38).mirror(false).addBox(-0.52F, 0F, -0.17F, 1.04F, 4.35F, 0.35F),
                PartPose.offsetAndRotation(-2.26F, 0.17F, -2F, 0.05F, 0F, 0.2F));
        return LayerDefinition.create(mesh, 128, 128);
        // GENERATED-END duskborn_spellblade
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amt = Math.min(1.0F, limbSwingAmount);

        chest.xRot += Mth.sin(ageInTicks * 0.07F) * 0.02F;

        // ---- a light, gliding stride: little bounce, long steps, arms held close
        float w = limbSwing * 0.62F;
        float c = Mth.cos(w);
        hips.y += Math.abs(Mth.sin(w)) * -0.4F * amt;
        torso.yRot -= c * 0.08F * amt;
        leftThigh.xRot += c * 0.75F * amt;
        rightThigh.xRot -= c * 0.75F * amt;
        leftShin.xRot += Math.max(0F, -Mth.sin(w)) * 0.9F * amt;
        rightShin.xRot += Math.max(0F, Mth.sin(w)) * 0.9F * amt;
        leftArm.xRot -= c * 0.4F * amt;
        rightArm.xRot += c * 0.4F * amt;

        // ---- on guard: a low, sideways stance
        if (entity.isAggressive()) {
            hips.y += 1.0F;
            leftThigh.xRot -= 0.15F;
            rightThigh.xRot -= 0.15F;
            leftShin.xRot += 0.25F;
            rightShin.xRot += 0.25F;
            torso.yRot += 0.25F;
            rightArm.xRot -= 0.3F;
            rightForearm.xRot -= 0.3F;
            leftArm.xRot -= 0.25F;
        }
        if (bow != null) {
            leftArm.xRot -= 0.35F;   // the bow is carried slightly forward
            leftForearm.xRot -= 0.2F;
        }

        float yaw = netHeadYaw * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.3F;
        head.yRot += yaw * 0.6F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F;

        // ---- secondary motion: hair, cloak and robes stream behind
        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.12F, 0.8F);
        hair.xRot += st.sag * 0.25F + amt * 0.3F - head.xRot * 0.5F;
        hair.zRot += st.swing * 0.3F;
        hair2.xRot += st.sag * 0.2F + amt * 0.15F;
        hair2.zRot += st.swing * 0.25F;
        if (cloak != null) {
            cloak.xRot += amt * 0.55F + st.sag * 0.3F + Mth.sin(ageInTicks * 0.09F) * 0.03F;
            cloak.zRot += st.swing * 0.25F;
            cloak2.xRot += amt * 0.3F + st.sag * 0.2F;
        }
        if (robeFront != null) {
            robeFront.xRot -= Math.max(0F, c) * 0.5F * amt;
            robeBack.xRot += Math.max(0F, -c) * 0.5F * amt + amt * 0.2F + st.sag * 0.2F;
            robeBack.zRot += st.swing * 0.2F;
            robeFront2.xRot -= amt * 0.1F;
            robeBack2.xRot += amt * 0.2F;
        }
        if (focus != null) {
            focus.y += Mth.sin(ageInTicks * 0.12F) * 0.6F;
            focus.yRot = ageInTicks * 0.08F;
        }

        DuskElfPoses.apply(this, entity, ageInTicks);
    }
}
