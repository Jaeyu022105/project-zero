package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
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
                        .texOffs(63, 0).mirror(false).addBox(-2.79F, -1.31F, -1.66F, 5.58F, 2.88F, 3.32F)
                        .texOffs(21, 18).mirror(false).addBox(-3.05F, -1.57F, -1.88F, 6.11F, 0.96F, 3.75F)
                        .texOffs(198, 47).mirror(false).addBox(-0.72F, -1.75F, -2.18F, 1.44F, 1.31F, 0.44F)
                        .texOffs(230, 56).mirror(false).addBox(-0.34F, -1.44F, -2.31F, 0.67F, 0.7F, 0.26F)
                        .texOffs(235, 56).mirror(false).addBox(-2.37F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(240, 56).mirror(false).addBox(-1.52F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(245, 56).mirror(false).addBox(1.29F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(250, 56).mirror(false).addBox(2.15F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(0, 60).mirror(false).addBox(-0.44F, -1.53F, -2.49F, 0.87F, 0.87F, 0.35F)
                        .texOffs(205, 47).mirror(false).addBox(1.92F, -0.35F, -2.53F, 1.31F, 1.66F, 0.87F)
                        .texOffs(5, 60).mirror(false).addBox(2.36F, 0.17F, -2.66F, 0.44F, 0.44F, 0.26F),
                PartPose.offsetAndRotation(0F, 11.61F, 0F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(215, 0).mirror(false).addBox(-3.14F, -0.26F, -2.01F, 6.28F, 0.52F, 4.01F),
                PartPose.offsetAndRotation(0F, -0.87F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_d1 = p_hips.addOrReplaceChild("d1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.52F, -1.75F, 0F, 0F, 0F));
        p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(185, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.65F, 0.35F)
                        .texOffs(212, 47).mirror(false).addBox(-0.74F, 2.58F, -0.23F, 1.49F, 1.21F, 0.45F)
                        .texOffs(10, 60).mirror(false).addBox(-0.61F, 3.7F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(15, 60).mirror(false).addBox(0.07F, 3.7F, -0.14F, 0.43F, 0.24F, 0.28F),
                PartPose.offsetAndRotation(-2.03F, 0F, -0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(192, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.62F, 0.35F)
                        .texOffs(219, 47).mirror(false).addBox(-0.74F, 2.54F, -0.23F, 1.49F, 1.2F, 0.45F)
                        .texOffs(20, 60).mirror(false).addBox(-0.61F, 3.65F, -0.14F, 0.43F, 0.19F, 0.28F)
                        .texOffs(25, 60).mirror(false).addBox(0.07F, 3.65F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(-0.68F, 0F, 0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(199, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.51F, 0.35F)
                        .texOffs(226, 47).mirror(false).addBox(-0.74F, 2.44F, -0.23F, 1.49F, 1.15F, 0.45F)
                        .texOffs(30, 60).mirror(false).addBox(-0.61F, 3.5F, -0.14F, 0.43F, 0.25F, 0.28F)
                        .texOffs(35, 60).mirror(false).addBox(0.07F, 3.5F, -0.14F, 0.43F, 0.11F, 0.28F),
                PartPose.offsetAndRotation(0.68F, 0F, -0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(206, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.68F, 0.35F)
                        .texOffs(233, 47).mirror(false).addBox(-0.74F, 2.6F, -0.23F, 1.49F, 1.23F, 0.45F)
                        .texOffs(40, 60).mirror(false).addBox(-0.61F, 3.74F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(45, 60).mirror(false).addBox(0.07F, 3.74F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(2.03F, 0F, 0.13F, -0.08F, 0F, 0F));
        PartDefinition p_d6 = p_hips.addOrReplaceChild("d6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.52F, 1.75F, 0F, 0F, 0F));
        p_d6.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(213, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.65F, 0.35F)
                        .texOffs(240, 47).mirror(false).addBox(-0.74F, 2.58F, -0.23F, 1.49F, 1.21F, 0.45F)
                        .texOffs(50, 60).mirror(false).addBox(-0.61F, 3.7F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(55, 60).mirror(false).addBox(0.07F, 3.7F, -0.14F, 0.43F, 0.24F, 0.28F),
                PartPose.offsetAndRotation(-2.03F, 0F, -0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(220, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.62F, 0.35F)
                        .texOffs(247, 47).mirror(false).addBox(-0.74F, 2.54F, -0.23F, 1.49F, 1.2F, 0.45F)
                        .texOffs(60, 60).mirror(false).addBox(-0.61F, 3.65F, -0.14F, 0.43F, 0.19F, 0.28F)
                        .texOffs(65, 60).mirror(false).addBox(0.07F, 3.65F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(-0.68F, 0F, 0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(227, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.51F, 0.35F)
                        .texOffs(0, 52).mirror(false).addBox(-0.74F, 2.44F, -0.23F, 1.49F, 1.15F, 0.45F)
                        .texOffs(70, 60).mirror(false).addBox(-0.61F, 3.5F, -0.14F, 0.43F, 0.25F, 0.28F)
                        .texOffs(75, 60).mirror(false).addBox(0.07F, 3.5F, -0.14F, 0.43F, 0.11F, 0.28F),
                PartPose.offsetAndRotation(0.68F, 0F, -0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(234, 31).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.68F, 0.35F)
                        .texOffs(7, 52).mirror(false).addBox(-0.74F, 2.6F, -0.23F, 1.49F, 1.23F, 0.45F)
                        .texOffs(80, 60).mirror(false).addBox(-0.61F, 3.74F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(85, 60).mirror(false).addBox(0.07F, 3.74F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(2.03F, 0F, 0.13F, 0.08F, 0F, 0F));
        PartDefinition p_d11 = p_hips.addOrReplaceChild("d11", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.79F, 0.52F, 0F, 0F, 1.571F, 0F));
        p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(241, 31).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.15F, 0.35F)
                        .texOffs(90, 60).mirror(false).addBox(-0.82F, 2.09F, -0.23F, 1.63F, 0.98F, 0.45F)
                        .texOffs(97, 60).mirror(false).addBox(-0.67F, 2.99F, -0.14F, 0.47F, 0.32F, 0.28F)
                        .texOffs(102, 60).mirror(false).addBox(0.07F, 2.99F, -0.14F, 0.47F, 0.3F, 0.28F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, 0.1F, 0F, 0F));
        p_d11.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(248, 31).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.11F, 0.35F)
                        .texOffs(107, 60).mirror(false).addBox(-0.82F, 2.05F, -0.23F, 1.63F, 0.97F, 0.45F)
                        .texOffs(114, 60).mirror(false).addBox(-0.67F, 2.93F, -0.14F, 0.47F, 0.23F, 0.28F)
                        .texOffs(119, 60).mirror(false).addBox(0.07F, 2.93F, -0.14F, 0.47F, 0.22F, 0.28F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, 0.1F, 0F, 0F));
        PartDefinition p_d14 = p_hips.addOrReplaceChild("d14", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.79F, 0.52F, 0F, 0F, 1.571F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.15F, 0.35F)
                        .texOffs(124, 60).mirror(false).addBox(-0.82F, 2.09F, -0.23F, 1.63F, 0.98F, 0.45F)
                        .texOffs(131, 60).mirror(false).addBox(-0.67F, 2.99F, -0.14F, 0.47F, 0.32F, 0.28F)
                        .texOffs(136, 60).mirror(false).addBox(0.07F, 2.99F, -0.14F, 0.47F, 0.3F, 0.28F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, -0.1F, 0F, 0F));
        p_d14.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(7, 37).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.11F, 0.35F)
                        .texOffs(141, 60).mirror(false).addBox(-0.82F, 2.05F, -0.23F, 1.63F, 0.97F, 0.45F)
                        .texOffs(148, 60).mirror(false).addBox(-0.67F, 2.93F, -0.14F, 0.47F, 0.23F, 0.28F)
                        .texOffs(153, 60).mirror(false).addBox(0.07F, 2.93F, -0.14F, 0.47F, 0.22F, 0.28F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, -0.1F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(84, 0).mirror(false).addBox(-1.35F, -0.44F, -1.44F, 2.7F, 3.32F, 2.88F)
                        .texOffs(97, 0).mirror(false).addBox(-1.05F, 2.18F, -1.18F, 2.09F, 3.32F, 2.36F),
                PartPose.offsetAndRotation(1.57F, 1.22F, 0F, -0.04F, 0F, -0.03F));
        p_left_thigh.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(14, 37).mirror(false).addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 2.27F, 0F, 0.06F, 0F, 0.1F));
        p_left_thigh.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(27, 37).mirror(false).addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 3.4F, 0F, 0.06F, 0F, 0.1F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(240, 0).mirror(false).addBox(-1.13F, 0F, -1.22F, 2.27F, 2.79F, 2.44F)
                        .texOffs(44, 18).mirror(false).addBox(-0.87F, 2.09F, -0.96F, 1.75F, 2.79F, 1.92F)
                        .texOffs(53, 18).mirror(false).addBox(-1.27F, 0.52F, -1.53F, 2.53F, 3.66F, 0.7F)
                        .texOffs(40, 37).mirror(false).addBox(-1.31F, 1.22F, -1.31F, 2.62F, 0.44F, 2.7F)
                        .texOffs(53, 37).mirror(false).addBox(-1.31F, 2.97F, -1.31F, 2.62F, 0.44F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(62, 18).mirror(false).addBox(-1.22F, 0.35F, -1.83F, 0.74F, 3.93F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(67, 18).mirror(false).addBox(-0.38F, 0.66F, -1.83F, 0.74F, 3.51F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(72, 18).mirror(false).addBox(0.47F, 0.51F, -1.83F, 0.74F, 3.72F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(66, 37).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.2F, 0.22F),
                PartPose.offsetAndRotation(0.3F, 1.26F, -1.89F, 0F, 0F, 0.3F));
        p_left_shin.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(14, 52).mirror(false).addBox(-1.05F, -1.05F, -0.52F, 2.09F, 1.66F, 0.87F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.4F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(23, 52).mirror(false).addBox(-0.35F, -0.97F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(158, 60).mirror(false).addBox(-0.25F, -1.35F, -0.25F, 0.5F, 0.47F, 0.5F)
                        .texOffs(163, 60).mirror(false).addBox(-0.13F, -1.57F, -0.13F, 0.25F, 0.31F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.52F, -1.75F, 0.5F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(77, 18).mirror(false).addBox(-1.08F, -0.44F, -1.08F, 2.17F, 1.66F, 2.24F)
                        .texOffs(71, 37).mirror(false).addBox(-1.25F, -0.61F, -1.25F, 2.5F, 0.7F, 2.54F)
                        .texOffs(90, 18).mirror(false).addBox(-1.18F, 0.39F, -2.06F, 2.36F, 0.83F, 3.32F)
                        .texOffs(168, 60).mirror(false).addBox(-0.99F, 0.53F, -2.59F, 1.98F, 0.66F, 0.8F)
                        .texOffs(105, 18).mirror(false).addBox(-1.25F, 0.83F, -2.32F, 2.5F, 0.39F, 3.65F)
                        .texOffs(175, 60).mirror(false).addBox(-0.7F, 0.44F, -3.05F, 1.4F, 0.79F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.54F, 0F, -0.04F, 0F, 0F));
        p_left_foot.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(28, 52).mirror(false).addBox(-0.35F, -0.17F, -0.87F, 0.7F, 0.52F, 1.05F),
                PartPose.offsetAndRotation(0F, 0.52F, -2.97F, -0.5F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(110, 0).mirror().addBox(-1.35F, -0.44F, -1.44F, 2.7F, 3.32F, 2.88F)
                        .texOffs(123, 0).mirror().addBox(-1.05F, 2.18F, -1.18F, 2.09F, 3.32F, 2.36F),
                PartPose.offsetAndRotation(-1.57F, 1.22F, 0F, -0.04F, 0F, 0.03F));
        p_right_thigh.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(84, 37).mirror().addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 2.27F, 0F, 0.06F, 0F, -0.1F));
        p_right_thigh.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(97, 37).mirror().addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 3.4F, 0F, 0.06F, 0F, -0.1F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(0, 11).mirror().addBox(-1.13F, 0F, -1.22F, 2.27F, 2.79F, 2.44F)
                        .texOffs(120, 18).mirror().addBox(-0.87F, 2.09F, -0.96F, 1.75F, 2.79F, 1.92F)
                        .texOffs(129, 18).mirror().addBox(-1.27F, 0.52F, -1.53F, 2.53F, 3.66F, 0.7F)
                        .texOffs(110, 37).mirror().addBox(-1.31F, 1.22F, -1.31F, 2.62F, 0.44F, 2.7F)
                        .texOffs(123, 37).mirror().addBox(-1.31F, 2.97F, -1.31F, 2.62F, 0.44F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(138, 18).mirror().addBox(0.48F, 0.35F, -1.83F, 0.74F, 3.93F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(143, 18).mirror().addBox(-0.36F, 0.66F, -1.83F, 0.74F, 3.51F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(148, 18).mirror().addBox(-1.2F, 0.51F, -1.83F, 0.74F, 3.72F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(136, 37).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.2F, 0.22F),
                PartPose.offsetAndRotation(-0.3F, 1.26F, -1.89F, 0F, 0F, -0.3F));
        p_right_shin.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(35, 52).mirror().addBox(-1.05F, -1.05F, -0.52F, 2.09F, 1.66F, 0.87F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.4F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(44, 52).mirror(false).addBox(-0.35F, -0.97F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(182, 60).mirror(false).addBox(-0.25F, -1.35F, -0.25F, 0.5F, 0.47F, 0.5F)
                        .texOffs(187, 60).mirror(false).addBox(-0.13F, -1.57F, -0.13F, 0.25F, 0.31F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.52F, -1.75F, 0.5F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(153, 18).mirror().addBox(-1.08F, -0.44F, -1.08F, 2.17F, 1.66F, 2.24F)
                        .texOffs(141, 37).mirror().addBox(-1.25F, -0.61F, -1.25F, 2.5F, 0.7F, 2.54F)
                        .texOffs(166, 18).mirror().addBox(-1.18F, 0.39F, -2.06F, 2.36F, 0.83F, 3.32F)
                        .texOffs(192, 60).mirror().addBox(-0.99F, 0.53F, -2.59F, 1.98F, 0.66F, 0.8F)
                        .texOffs(181, 18).mirror().addBox(-1.25F, 0.83F, -2.32F, 2.5F, 0.39F, 3.65F)
                        .texOffs(199, 60).mirror().addBox(-0.7F, 0.44F, -3.05F, 1.4F, 0.79F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.54F, 0F, -0.04F, 0F, 0F));
        p_right_foot.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(49, 52).mirror().addBox(-0.35F, -0.17F, -0.87F, 0.7F, 0.52F, 1.05F),
                PartPose.offsetAndRotation(0F, 0.52F, -2.97F, -0.5F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(44, 0).mirror(false).addBox(-2.53F, -4.36F, -1.48F, 5.06F, 4.54F, 2.97F)
                        .texOffs(196, 18).mirror(false).addBox(-2.66F, -3.66F, -1.66F, 5.32F, 0.7F, 3.32F)
                        .texOffs(217, 18).mirror(false).addBox(-2.66F, -2.44F, -1.66F, 5.32F, 0.7F, 3.32F)
                        .texOffs(0, 25).mirror(false).addBox(-2.66F, -1.22F, -1.66F, 5.32F, 0.7F, 3.32F),
                PartPose.offsetAndRotation(0F, -1.31F, 0F, 0.02F, 0F, 0F));
        p_torso.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(206, 60).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -3.32F, -1.75F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(211, 60).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -2.09F, -1.75F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(216, 60).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -0.87F, -1.75F, 0F, 0F, 0.6F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.14F, -5.58F, -1.75F, 6.28F, 5.67F, 3.49F)
                        .texOffs(21, 25).mirror(false).addBox(2.88F, -4.01F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(32, 25).mirror(false).addBox(2.79F, -2.09F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(43, 25).mirror().addBox(-3.32F, -4.01F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(54, 25).mirror().addBox(-3.23F, -2.09F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(56, 52).mirror(false).addBox(1.49F, -5.51F, -3.01F, 1.68F, 1.2F, 0.44F)
                        .texOffs(63, 52).mirror(false).addBox(0.32F, -4.47F, -3.01F, 1.68F, 1.2F, 0.44F)
                        .texOffs(70, 52).mirror(false).addBox(-0.84F, -3.42F, -3.01F, 1.68F, 1.2F, 0.44F)
                        .texOffs(77, 52).mirror(false).addBox(-2F, -2.37F, -3.01F, 1.68F, 1.2F, 0.44F)
                        .texOffs(84, 52).mirror(false).addBox(-3.16F, -1.33F, -3.01F, 1.68F, 1.2F, 0.44F)
                        .texOffs(91, 52).mirror(false).addBox(-3.16F, -5.51F, 2.57F, 1.68F, 1.2F, 0.44F)
                        .texOffs(98, 52).mirror(false).addBox(-2F, -4.47F, 2.57F, 1.68F, 1.2F, 0.44F)
                        .texOffs(105, 52).mirror(false).addBox(-0.84F, -3.42F, 2.57F, 1.68F, 1.2F, 0.44F)
                        .texOffs(112, 52).mirror(false).addBox(0.32F, -2.37F, 2.57F, 1.68F, 1.2F, 0.44F)
                        .texOffs(119, 52).mirror(false).addBox(1.49F, -1.33F, 2.57F, 1.68F, 1.2F, 0.44F)
                        .texOffs(126, 52).mirror(false).addBox(-0.61F, -3.4F, -3.18F, 1.22F, 1.22F, 0.35F),
                PartPose.offsetAndRotation(0F, -4.36F, 0F, 0F, 0F, 0F));
        PartDefinition p_d38 = p_chest.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(154, 37).mirror(false).addBox(0.17F, 0F, -0.52F, 3.05F, 2.97F, 0.87F),
                PartPose.offsetAndRotation(0F, -5.32F, -1.83F, 0.04F, -0.12F, 0F));
        p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(65, 25).mirror(false).addBox(0.22F, -0.17F, -0.83F, 0.91F, 3.23F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(165, 37).mirror(false).addBox(1.24F, 0.14F, -0.83F, 0.91F, 2.81F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(70, 25).mirror(false).addBox(2.25F, -0.02F, -0.83F, 0.91F, 3.02F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(133, 52).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.78F, 0.22F),
                PartPose.offsetAndRotation(2.07F, 0.59F, -0.89F, 0F, 0F, 0.3F));
        PartDefinition p_d43 = p_chest.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(170, 37).mirror(false).addBox(0.17F, 0F, -0.44F, 2.62F, 2.44F, 0.7F),
                PartPose.offsetAndRotation(0F, -2.62F, -1.75F, -0.05F, -0.1F, 0F));
        p_d43.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(179, 37).mirror(false).addBox(0.22F, -0.17F, -0.74F, 0.77F, 2.7F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d43.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(184, 37).mirror(false).addBox(1.09F, 0.14F, -0.74F, 0.77F, 2.29F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d43.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(189, 37).mirror(false).addBox(1.96F, -0.02F, -0.74F, 0.77F, 2.5F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d47 = p_chest.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(13, 11).mirror(false).addBox(0.17F, 0F, 0F, 2.88F, 4.19F, 0.61F),
                PartPose.offsetAndRotation(0F, -5.24F, 1.4F, 0F, 0.08F, 0F));
        p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(22, 11).mirror(false).addBox(0.22F, -0.17F, 0.39F, 0.86F, 4.45F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d47.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(27, 11).mirror(false).addBox(1.18F, 0.14F, 0.39F, 0.86F, 4.03F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d47.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(32, 11).mirror(false).addBox(2.14F, -0.02F, 0.39F, 0.86F, 4.24F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(37, 11).mirror(false).addBox(-1.22F, -0.79F, -1.48F, 2.44F, 1.13F, 3.05F),
                PartPose.offsetAndRotation(1.22F, -5.67F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d52 = p_chest.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(194, 37).mirror().addBox(-3.23F, 0F, -0.52F, 3.05F, 2.97F, 0.87F),
                PartPose.offsetAndRotation(0F, -5.32F, -1.83F, 0.04F, 0.12F, 0F));
        p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(75, 25).mirror().addBox(-1.13F, -0.17F, -0.83F, 0.91F, 3.23F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(205, 37).mirror().addBox(-2.15F, 0.14F, -0.83F, 0.91F, 2.81F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(80, 25).mirror().addBox(-3.17F, -0.02F, -0.83F, 0.91F, 3.02F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(138, 52).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.78F, 0.22F),
                PartPose.offsetAndRotation(-2.07F, 0.59F, -0.89F, 0F, 0F, -0.3F));
        PartDefinition p_d57 = p_chest.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(210, 37).mirror().addBox(-2.79F, 0F, -0.44F, 2.62F, 2.44F, 0.7F),
                PartPose.offsetAndRotation(0F, -2.62F, -1.75F, -0.05F, 0.1F, 0F));
        p_d57.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(219, 37).mirror().addBox(-0.99F, -0.17F, -0.74F, 0.77F, 2.7F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d57.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(224, 37).mirror().addBox(-1.86F, 0.14F, -0.74F, 0.77F, 2.29F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d57.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(229, 37).mirror().addBox(-2.73F, -0.02F, -0.74F, 0.77F, 2.5F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d61 = p_chest.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(52, 11).mirror().addBox(-3.05F, 0F, 0F, 2.88F, 4.19F, 0.61F),
                PartPose.offsetAndRotation(0F, -5.24F, 1.4F, 0F, -0.08F, 0F));
        p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(61, 11).mirror().addBox(-1.07F, -0.17F, 0.39F, 0.86F, 4.45F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d61.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(66, 11).mirror().addBox(-2.03F, 0.14F, 0.39F, 0.86F, 4.03F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d61.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(71, 11).mirror().addBox(-2.99F, -0.02F, 0.39F, 0.86F, 4.24F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(76, 11).mirror().addBox(-1.22F, -0.79F, -1.48F, 2.44F, 1.13F, 3.05F),
                PartPose.offsetAndRotation(-1.22F, -5.67F, 0F, 0F, 0F, -0.3F));
        p_chest.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(143, 52).mirror(false).addBox(-0.96F, -0.96F, -0.26F, 1.92F, 1.92F, 0.61F),
                PartPose.offsetAndRotation(0F, -3.66F, -2.62F, 0F, 0F, 0.78F));
        p_chest.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(150, 52).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.7F),
                PartPose.offsetAndRotation(0F, -3.66F, -2.79F, 0F, 0F, 0.78F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(234, 37).mirror(false).addBox(-0.83F, -1.57F, -0.83F, 1.66F, 1.92F, 1.66F),
                PartPose.offsetAndRotation(0F, -5.67F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(23, 0).mirror(false).addBox(-2.01F, -4.89F, -2.09F, 4.01F, 3.84F, 4.19F)
                        .texOffs(85, 25).mirror(false).addBox(-1.57F, -1.4F, -2.09F, 3.14F, 1.05F, 2.97F)
                        .texOffs(157, 52).mirror(false).addBox(-0.87F, -0.52F, -2.36F, 1.75F, 0.79F, 1.4F)
                        .texOffs(221, 60).mirror(false).addBox(1.12F, -1.61F, -2.2F, 0.64F, 0.98F, 0.35F)
                        .texOffs(100, 25).mirror(false).addBox(1.44F, -1.27F, -2.01F, 0.68F, 1.27F, 2.09F)
                        .texOffs(226, 60).mirror().addBox(-1.77F, -1.61F, -2.2F, 0.64F, 0.98F, 0.35F)
                        .texOffs(109, 25).mirror().addBox(-2.13F, -1.27F, -2.01F, 0.68F, 1.27F, 2.09F)
                        .texOffs(136, 0).mirror(false).addBox(-2.01F, -4.54F, 1.4F, 4.01F, 4.01F, 1.05F)
                        .texOffs(231, 60).mirror(false).addBox(-1.75F, -1.75F, -2.57F, 3.49F, 0.79F, 0.87F)
                        .texOffs(242, 60).mirror(false).addBox(-1.53F, -1.09F, -2.68F, 3.05F, 0.79F, 0.87F)
                        .texOffs(0, 63).mirror(false).addBox(-1.31F, -0.44F, -2.78F, 2.62F, 0.79F, 0.87F)
                        .texOffs(91, 11).mirror(false).addBox(1.66F, -1.92F, -2.27F, 0.52F, 1.92F, 3.84F)
                        .texOffs(102, 11).mirror().addBox(-2.18F, -1.92F, -2.27F, 0.52F, 1.92F, 3.84F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 0F, 0F));
        PartDefinition p_d68 = p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(166, 52).mirror(false).addBox(-0.85F, -0.55F, -0.22F, 1.7F, 1.18F, 0.87F)
                        .texOffs(9, 63).mirror(false).addBox(-0.5F, -0.24F, -0.52F, 1F, 0.48F, 0.52F),
                PartPose.offsetAndRotation(0.96F, -2.79F, -2.09F, 0F, -0.12F, -0.3F));
        p_d68.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(14, 63).mirror(false).addBox(-0.62F, 0F, -0.56F, 1.25F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.36F, -0.26F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(173, 52).mirror(false).addBox(-1.11F, -0.65F, -0.83F, 2.22F, 0.87F, 1.66F)
                        .texOffs(184, 52).mirror(false).addBox(-0.59F, -1.09F, -0.35F, 1.35F, 0.61F, 1.31F),
                PartPose.offsetAndRotation(0.96F, -3.33F, -2.18F, 0.12F, -0.12F, -0.4F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(193, 52).mirror(false).addBox(-0.6F, -0.35F, -0.39F, 1.2F, 0.79F, 1.05F),
                PartPose.offsetAndRotation(1.2F, -1.95F, -2.09F, 0.1F, -0.35F, 0.2F));
        PartDefinition p_d71 = p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(202, 52).mirror().addBox(-0.85F, -0.55F, -0.22F, 1.7F, 1.18F, 0.87F)
                        .texOffs(21, 63).mirror().addBox(-0.5F, -0.24F, -0.52F, 1F, 0.48F, 0.52F),
                PartPose.offsetAndRotation(-0.96F, -2.79F, -2.09F, 0F, 0.12F, 0.3F));
        p_d71.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(26, 63).mirror(false).addBox(-0.62F, 0F, -0.56F, 1.25F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.36F, -0.26F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(209, 52).mirror().addBox(-1.11F, -0.65F, -0.83F, 2.22F, 0.87F, 1.66F)
                        .texOffs(220, 52).mirror().addBox(-0.59F, -1.09F, -0.35F, 1.35F, 0.61F, 1.31F),
                PartPose.offsetAndRotation(-0.96F, -3.33F, -2.18F, 0.12F, 0.12F, 0.4F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(229, 52).mirror().addBox(-0.6F, -0.35F, -0.39F, 1.2F, 0.79F, 1.05F),
                PartPose.offsetAndRotation(-1.2F, -1.95F, -2.09F, 0.1F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(238, 52).mirror(false).addBox(-0.24F, 0F, -0.41F, 0.49F, 1.07F, 0.54F)
                        .texOffs(33, 63).mirror(false).addBox(-0.38F, 0.73F, -0.54F, 0.76F, 0.49F, 0.65F),
                PartPose.offsetAndRotation(0F, -2.96F, -2.09F, -0.22F, 0F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(243, 52).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.31F, 0.26F),
                PartPose.offsetAndRotation(0.96F, -2.27F, -2.22F, 0F, 0F, 0.06F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(248, 52).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.31F, 0.26F),
                PartPose.offsetAndRotation(-0.96F, -2.27F, -2.22F, 0F, 0F, -0.06F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(113, 11).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(-1.66F, -4.68F, -2.09F, 0F, 0F, -0.2F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(118, 25).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(243, 37).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(-1.66F, -4.97F, 1.92F, 0.25F, 0F, 0.1F));
        p_head.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(126, 11).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(-0.83F, -4.78F, -2.09F, 0F, 0F, -0.1F));
        p_head.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(123, 25).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(248, 37).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(-0.83F, -4.97F, 1.92F, 0.25F, 0F, 0.05F));
        p_head.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(139, 11).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(0F, -4.89F, -2.09F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(128, 25).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(0, 42).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(0F, -4.97F, 1.92F, 0.25F, 0F, 0F));
        p_head.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(152, 11).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(0.83F, -4.78F, -2.09F, 0F, 0F, 0.1F));
        p_head.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(133, 25).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(5, 42).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(0.83F, -4.97F, 1.92F, 0.25F, 0F, -0.05F));
        p_head.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(165, 11).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(1.66F, -4.68F, -2.09F, 0F, 0F, 0.2F));
        p_head.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(138, 25).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(10, 42).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(1.66F, -4.97F, 1.92F, 0.25F, 0F, -0.1F));
        p_head.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(178, 11).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.13F, 1.22F)
                        .texOffs(15, 42).mirror(false).addBox(-0.15F, 2.64F, -0.39F, 0.3F, 2.25F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.54F, -0.79F, 0.1F, 0F, -0.08F));
        p_head.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(185, 11).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.29F, 1.22F)
                        .texOffs(20, 42).mirror(false).addBox(-0.15F, 2.78F, -0.39F, 0.3F, 2.37F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.28F, 0.35F, 0.2F, 0F, -0.08F));
        p_head.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(192, 11).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.46F, 1.22F)
                        .texOffs(25, 42).mirror(false).addBox(-0.15F, 2.92F, -0.39F, 0.3F, 2.49F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.01F, 1.48F, 0.3F, 0F, -0.08F));
        p_head.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(30, 42).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.61F, 2.57F, 0.44F)
                        .texOffs(0, 56).mirror(false).addBox(-0.18F, 2.17F, -0.14F, 0.35F, 1.85F, 0.28F),
                PartPose.offsetAndRotation(1.66F, -4.8F, -2.09F, -0.05F, 0F, -0.16F));
        p_head.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(199, 11).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.13F, 1.22F)
                        .texOffs(35, 42).mirror(false).addBox(-0.15F, 2.64F, -0.39F, 0.3F, 2.25F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.54F, -0.79F, 0.1F, 0F, 0.08F));
        p_head.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(206, 11).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.29F, 1.22F)
                        .texOffs(40, 42).mirror(false).addBox(-0.15F, 2.78F, -0.39F, 0.3F, 2.37F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.28F, 0.35F, 0.2F, 0F, 0.08F));
        p_head.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(213, 11).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.46F, 1.22F)
                        .texOffs(45, 42).mirror(false).addBox(-0.15F, 2.92F, -0.39F, 0.3F, 2.49F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.01F, 1.48F, 0.3F, 0F, 0.08F));
        p_head.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(50, 42).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.61F, 2.57F, 0.44F)
                        .texOffs(5, 56).mirror(false).addBox(-0.18F, 2.17F, -0.14F, 0.35F, 1.85F, 0.28F),
                PartPose.offsetAndRotation(-1.66F, -4.8F, -2.09F, -0.05F, 0F, 0.16F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(10, 56).mirror(false).addBox(-0.19F, -0.48F, 3.32F, 0.38F, 0.61F, 1.13F)
                        .texOffs(38, 63).mirror(false).addBox(-0.14F, -0.44F, 4.19F, 0.28F, 0.35F, 0.7F)
                        .texOffs(55, 42).mirror(false).addBox(0.17F, -0.26F, 0.35F, 0.17F, 0.61F, 2.27F)
                        .texOffs(43, 63).mirror(false).addBox(-0.35F, 0.26F, 1.22F, 0.7F, 0.61F, 0.26F)
                        .texOffs(48, 63).mirror(false).addBox(-0.35F, 0.35F, 1.92F, 0.7F, 0.52F, 0.26F),
                PartPose.offsetAndRotation(1.92F, -2.79F, 0.17F, 0.45F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(64, 42).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0.17F, 0F, -0.16F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(143, 25).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 3.66F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(73, 42).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(17, 56).mirror().addBox(-0.19F, -0.48F, 3.32F, 0.38F, 0.61F, 1.13F)
                        .texOffs(53, 63).mirror().addBox(-0.14F, -0.44F, 4.19F, 0.28F, 0.35F, 0.7F)
                        .texOffs(82, 42).mirror().addBox(-0.35F, -0.26F, 0.35F, 0.17F, 0.61F, 2.27F)
                        .texOffs(58, 63).mirror().addBox(-0.35F, 0.26F, 1.22F, 0.7F, 0.61F, 0.26F)
                        .texOffs(63, 63).mirror().addBox(-0.35F, 0.35F, 1.92F, 0.7F, 0.52F, 0.26F),
                PartPose.offsetAndRotation(-1.92F, -2.79F, 0.17F, 0.45F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(91, 42).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0.17F, 0F, -0.16F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(154, 25).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 3.66F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(100, 42).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.62F, 2.44F, 0.12F, 0F, 0F));
        PartDefinition p_hair_2 = p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(68, 63).mirror(false).addBox(-1.66F, 0.52F, -0.44F, 3.32F, 0.44F, 0.96F),
                PartPose.offsetAndRotation(0F, 4.19F, 0F, 0.05F, 0F, 0F));
        p_hair_2.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(109, 42).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.4F, 0.61F)
                        .texOffs(24, 56).mirror(false).addBox(-0.28F, 2.03F, -0.2F, 0.56F, 1.73F, 0.39F),
                PartPose.offsetAndRotation(-1.24F, -0.52F, 0F, 0.03F, 0F, 0.045F));
        p_hair_2.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(114, 42).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.74F, 0.61F)
                        .texOffs(29, 56).mirror(false).addBox(-0.28F, 2.31F, -0.2F, 0.56F, 1.97F, 0.39F),
                PartPose.offsetAndRotation(-0.41F, -0.52F, 0.09F, 0.03F, 0F, 0.015F));
        p_hair_2.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(119, 42).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.74F, 0.61F)
                        .texOffs(34, 56).mirror(false).addBox(-0.28F, 2.31F, -0.2F, 0.56F, 1.97F, 0.39F),
                PartPose.offsetAndRotation(0.41F, -0.52F, 0F, 0.03F, 0F, -0.015F));
        p_hair_2.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(124, 42).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.4F, 0.61F)
                        .texOffs(39, 56).mirror(false).addBox(-0.28F, 2.03F, -0.2F, 0.56F, 1.73F, 0.39F),
                PartPose.offsetAndRotation(1.24F, -0.52F, 0.09F, 0.03F, 0F, -0.045F));
        p_hair.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(165, 25).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(129, 42).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(-1.51F, 0F, 0F, 0F, 0F, 0.045F));
        p_hair.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(172, 25).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(134, 42).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(-0.5F, 0F, 0.09F, 0.02F, 0F, 0.015F));
        p_hair.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(179, 25).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(139, 42).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(0.5F, 0F, 0F, 0F, 0F, -0.015F));
        p_hair.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(186, 25).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(144, 42).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(1.51F, 0F, 0.09F, 0.02F, 0F, -0.045F));
        p_head.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(79, 63).mirror(false).addBox(-0.09F, 0F, -0.09F, 0.17F, 0.96F, 0.26F),
                PartPose.offsetAndRotation(0.44F, -1.4F, -2.79F, 0F, 0F, 0.5F));
        p_head.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(84, 63).mirror(false).addBox(-0.09F, 0F, -0.09F, 0.17F, 0.96F, 0.26F),
                PartPose.offsetAndRotation(-0.44F, -1.4F, -2.79F, 0F, 0F, -0.5F));
        p_head.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(44, 56).mirror(false).addBox(-0.52F, 0F, -0.44F, 1.05F, 1.4F, 0.79F),
                PartPose.offsetAndRotation(0F, -2.09F, -2.53F, 0.3F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(193, 25).mirror(false).addBox(-1.09F, -1.05F, -1.22F, 2.18F, 1.75F, 2.44F)
                        .texOffs(220, 11).mirror(false).addBox(-1F, 0.35F, -1.09F, 2.01F, 2.79F, 2.18F)
                        .texOffs(206, 25).mirror(false).addBox(-0.83F, 2.44F, -0.92F, 1.66F, 2.79F, 1.83F),
                PartPose.offsetAndRotation(4.01F, -4.8F, 0F, 0F, 0F, -0.06F));
        p_left_arm.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(149, 42).mirror(false).addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 1.4F, 0F, 0.08F, 0F, 0.14F));
        p_left_arm.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(162, 42).mirror(false).addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.08F, 0F, 0.14F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(215, 25).mirror(false).addBox(-0.87F, 0F, -0.96F, 1.75F, 2.62F, 1.92F)
                        .texOffs(224, 25).mirror(false).addBox(-0.65F, 1.92F, -0.7F, 1.31F, 2.62F, 1.4F)
                        .texOffs(151, 0).mirror(false).addBox(-0.92F, 0.44F, -1F, 1.83F, 3.14F, 2.01F)
                        .texOffs(233, 25).mirror(false).addBox(-0.79F, 0.35F, -1.31F, 1.57F, 3.32F, 0.52F)
                        .texOffs(175, 42).mirror(false).addBox(-0.1F, 0.87F, -1.44F, 0.21F, 2.09F, 0.26F)
                        .texOffs(180, 42).mirror(false).addBox(-1.05F, 0.79F, -1.13F, 2.18F, 0.35F, 2.27F)
                        .texOffs(193, 42).mirror(false).addBox(-1.05F, 2.62F, -1.13F, 2.18F, 0.35F, 2.27F),
                PartPose.offsetAndRotation(0F, 4.89F, 0F, -0.12F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(233, 11).mirror(false).addBox(0.7F, 0.17F, -0.87F, 0.61F, 3.66F, 1.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(206, 42).mirror(false).addBox(-0.5F, 0F, -0.82F, 1.01F, 1.13F, 1.65F),
                PartPose.offsetAndRotation(0F, 4.36F, 0F, 0F, 0F, 0F));
        PartDefinition p_d115 = p_left_hand.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(89, 63).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.85F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, -0.62F, -0.15F, 0F, 0.138F));
        p_d115.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(94, 63).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.77F, 0.3F)
                        .texOffs(99, 63).mirror(false).addBox(-0.09F, 0.71F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.77F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d117 = p_left_hand.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(104, 63).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.99F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, -0.21F, -0.05F, 0F, 0.138F));
        p_d117.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(109, 63).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.9F, 0.3F)
                        .texOffs(114, 63).mirror(false).addBox(-0.09F, 0.83F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.9F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d119 = p_left_hand.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(119, 63).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.99F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, 0.21F, 0.05F, 0F, 0.138F));
        p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(124, 63).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.9F, 0.3F)
                        .texOffs(129, 63).mirror(false).addBox(-0.09F, 0.83F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.9F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d121 = p_left_hand.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(134, 63).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.85F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, 0.62F, 0.15F, 0F, 0.138F));
        p_d121.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(139, 63).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.77F, 0.3F)
                        .texOffs(144, 63).mirror(false).addBox(-0.09F, 0.71F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.77F, 0F, 0F, 0F, 0.25F));
        p_left_hand.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(51, 56).mirror(false).addBox(-0.19F, 0F, -0.19F, 0.37F, 1.19F, 0.37F)
                        .texOffs(149, 63).mirror(false).addBox(-0.1F, 1.11F, -0.1F, 0.21F, 0.35F, 0.21F),
                PartPose.offsetAndRotation(-0.16F, 0.4F, -0.65F, -0.55F, 0F, 0.15F));
        PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.35F, -0.87F, 0F, 0F, 0F, 0.2F));
        PartDefinition p_d124 = p_left_pauldron.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(215, 42).mirror(false).addBox(-1.19F, -1.06F, -1.47F, 2.39F, 0.67F, 2.93F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.15F));
        p_d124.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(240, 25).mirror(false).addBox(-1.57F, -0.53F, -1.75F, 3.14F, 0.96F, 3.49F)
                        .texOffs(0, 31).mirror(false).addBox(-1.68F, 0.36F, -1.88F, 3.4F, 0.35F, 3.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.05F));
        p_d124.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(17, 31).mirror(false).addBox(-1.48F, -0.53F, -1.66F, 2.95F, 0.96F, 3.32F)
                        .texOffs(32, 31).mirror(false).addBox(-1.58F, 0.36F, -1.79F, 3.21F, 0.35F, 3.58F),
                PartPose.offsetAndRotation(0.31F, 0.69F, 0F, 0F, 0F, 0.07F));
        p_d124.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(49, 31).mirror(false).addBox(-1.38F, -0.53F, -1.57F, 2.76F, 0.96F, 3.14F)
                        .texOffs(64, 31).mirror(false).addBox(-1.49F, 0.36F, -1.7F, 3.03F, 0.35F, 3.4F),
                PartPose.offsetAndRotation(0.61F, 1.38F, 0F, 0F, 0F, 0.19F));
        PartDefinition p_pauldron_crystal = p_left_pauldron.addOrReplaceChild("pauldron_crystal", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.87F, -0.79F, 0F, 0.2F, 0F, 0.5F));
        PartDefinition p_d128 = p_pauldron_crystal.addOrReplaceChild("d128", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d128.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(56, 56).mirror(false).addBox(-0.39F, -1.51F, -0.39F, 0.79F, 1.61F, 0.79F)
                        .texOffs(154, 63).mirror(false).addBox(-0.28F, -2.1F, -0.28F, 0.57F, 0.73F, 0.57F)
                        .texOffs(159, 63).mirror(false).addBox(-0.14F, -2.44F, -0.14F, 0.28F, 0.49F, 0.28F),
                PartPose.offsetAndRotation(0F, 0.17F, 0F, 0F, 0F, 0F));
        p_d128.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(164, 63).mirror(false).addBox(-0.27F, -0.86F, -0.27F, 0.55F, 0.92F, 0.55F)
                        .texOffs(169, 63).mirror(false).addBox(-0.2F, -1.2F, -0.2F, 0.4F, 0.42F, 0.4F)
                        .texOffs(174, 63).mirror(false).addBox(-0.1F, -1.39F, -0.1F, 0.2F, 0.28F, 0.2F),
                PartPose.offsetAndRotation(-0.16F, 0.17F, -0.61F, 0.338F, 0F, -0.089F));
        p_d128.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(61, 56).mirror(false).addBox(-0.27F, -1.05F, -0.27F, 0.55F, 1.11F, 0.55F)
                        .texOffs(179, 63).mirror(false).addBox(-0.2F, -1.45F, -0.2F, 0.4F, 0.51F, 0.4F)
                        .texOffs(184, 63).mirror(false).addBox(-0.1F, -1.69F, -0.1F, 0.2F, 0.34F, 0.2F),
                PartPose.offsetAndRotation(-0.29F, 0.17F, 0.56F, -0.31F, 0F, -0.163F));
        p_d128.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(189, 63).mirror(false).addBox(-0.27F, -0.68F, -0.27F, 0.55F, 0.73F, 0.55F)
                        .texOffs(194, 63).mirror(false).addBox(-0.2F, -0.95F, -0.2F, 0.4F, 0.33F, 0.4F)
                        .texOffs(199, 63).mirror(false).addBox(-0.1F, -1.1F, -0.1F, 0.2F, 0.22F, 0.2F),
                PartPose.offsetAndRotation(0.59F, 0.17F, -0.21F, 0.119F, 0F, 0.329F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(81, 31).mirror().addBox(-1.09F, -1.05F, -1.22F, 2.18F, 1.75F, 2.44F)
                        .texOffs(240, 11).mirror().addBox(-1F, 0.35F, -1.09F, 2.01F, 2.79F, 2.18F)
                        .texOffs(94, 31).mirror().addBox(-0.83F, 2.44F, -0.92F, 1.66F, 2.79F, 1.83F),
                PartPose.offsetAndRotation(-4.01F, -4.8F, 0F, 0F, 0F, 0.06F));
        p_right_arm.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(228, 42).mirror().addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 1.4F, 0F, 0.08F, 0F, -0.14F));
        p_right_arm.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(241, 42).mirror().addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.08F, 0F, -0.14F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(103, 31).mirror().addBox(-0.87F, 0F, -0.96F, 1.75F, 2.62F, 1.92F)
                        .texOffs(112, 31).mirror().addBox(-0.65F, 1.92F, -0.7F, 1.31F, 2.62F, 1.4F)
                        .texOffs(162, 0).mirror().addBox(-0.92F, 0.44F, -1F, 1.83F, 3.14F, 2.01F)
                        .texOffs(121, 31).mirror().addBox(-0.79F, 0.35F, -1.31F, 1.57F, 3.32F, 0.52F)
                        .texOffs(0, 47).mirror().addBox(-0.1F, 0.87F, -1.44F, 0.21F, 2.09F, 0.26F)
                        .texOffs(5, 47).mirror().addBox(-1.05F, 0.79F, -1.13F, 2.18F, 0.35F, 2.27F)
                        .texOffs(18, 47).mirror().addBox(-1.05F, 2.62F, -1.13F, 2.18F, 0.35F, 2.27F),
                PartPose.offsetAndRotation(0F, 4.89F, 0F, -0.12F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(0, 18).mirror().addBox(-1.31F, 0.17F, -0.87F, 0.61F, 3.66F, 1.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(128, 31).mirror().addBox(-0.75F, 0F, -0.66F, 1.49F, 2.09F, 1.41F)
                        .texOffs(204, 63).mirror().addBox(-0.83F, 0.13F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(211, 63).mirror().addBox(-0.83F, 0.62F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(218, 63).mirror().addBox(-0.83F, 1.12F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(225, 63).mirror().addBox(-0.83F, 1.61F, -1.03F, 1.66F, 0.42F, 0.56F),
                PartPose.offsetAndRotation(0F, 4.36F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(66, 56).mirror().addBox(-0.22F, 0F, -0.7F, 0.43F, 0.63F, 1.03F),
                PartPose.offsetAndRotation(0.7F, 0.42F, -0.5F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(31, 47).mirror(false).addBox(-0.39F, -0.39F, -1.05F, 0.79F, 0.79F, 2.79F)
                        .texOffs(232, 63).mirror(false).addBox(-0.48F, -0.48F, -0.61F, 0.96F, 0.96F, 0.35F)
                        .texOffs(237, 63).mirror(false).addBox(-0.48F, -0.48F, 0.17F, 0.96F, 0.96F, 0.35F)
                        .texOffs(242, 63).mirror(false).addBox(-0.48F, -0.48F, 0.96F, 0.96F, 0.96F, 0.35F),
                PartPose.offsetAndRotation(0F, 1.22F, 0F, 0.6F, 0F, 0F));
        p_weapon.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(247, 63).mirror(false).addBox(-0.35F, -0.65F, -0.35F, 0.7F, 0.69F, 0.7F)
                        .texOffs(252, 63).mirror(false).addBox(-0.25F, -0.9F, -0.25F, 0.5F, 0.31F, 0.5F)
                        .texOffs(0, 66).mirror(false).addBox(-0.13F, -1.05F, -0.13F, 0.25F, 0.21F, 0.25F),
                PartPose.offsetAndRotation(0F, 0F, 1.66F, -1.57F, 0F, 0F));
        p_weapon.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(73, 56).mirror(false).addBox(-0.31F, -0.44F, -1.4F, 0.61F, 0.87F, 1.66F),
                PartPose.offsetAndRotation(0F, 0.35F, -1.31F, 0.5F, 0F, 0F));
        p_weapon.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(80, 56).mirror(false).addBox(-0.31F, -0.44F, -1.4F, 0.61F, 0.87F, 1.66F),
                PartPose.offsetAndRotation(0F, -0.35F, -1.31F, -0.5F, 0F, 0F));
        p_weapon.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(137, 31).mirror(false).addBox(-0.19F, -0.61F, -2.18F, 0.38F, 1.13F, 2.36F)
                        .texOffs(40, 47).mirror(false).addBox(-0.12F, 0.39F, -2.18F, 0.24F, 0.44F, 2.36F)
                        .texOffs(87, 56).mirror(false).addBox(-0.26F, -0.7F, -1.92F, 0.52F, 0.31F, 1.66F),
                PartPose.offsetAndRotation(0F, 0F, -1.57F, 0F, 0F, 0F));
        p_weapon.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(146, 31).mirror(false).addBox(-0.19F, -0.61F, -2.18F, 0.38F, 1.09F, 2.36F)
                        .texOffs(49, 47).mirror(false).addBox(-0.12F, 0.35F, -2.18F, 0.24F, 0.44F, 2.36F)
                        .texOffs(94, 56).mirror(false).addBox(-0.26F, -0.7F, -1.92F, 0.52F, 0.31F, 1.66F),
                PartPose.offsetAndRotation(0F, -0.04F, -3.62F, -0.03F, 0F, 0F));
        p_weapon.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(155, 31).mirror(false).addBox(-0.19F, -0.61F, -2.18F, 0.38F, 1.05F, 2.36F)
                        .texOffs(58, 47).mirror(false).addBox(-0.12F, 0.31F, -2.18F, 0.24F, 0.44F, 2.36F)
                        .texOffs(101, 56).mirror(false).addBox(-0.26F, -0.7F, -1.92F, 0.52F, 0.31F, 1.66F),
                PartPose.offsetAndRotation(0F, -0.17F, -5.67F, -0.06F, 0F, 0F));
        p_weapon.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(67, 47).mirror(false).addBox(-0.19F, -0.61F, -2.18F, 0.38F, 1F, 2.36F)
                        .texOffs(76, 47).mirror(false).addBox(-0.12F, 0.26F, -2.18F, 0.24F, 0.44F, 2.36F)
                        .texOffs(108, 56).mirror(false).addBox(-0.26F, -0.7F, -1.92F, 0.52F, 0.31F, 1.66F),
                PartPose.offsetAndRotation(0F, -0.39F, -7.72F, -0.09F, 0F, 0F));
        PartDefinition p_weapon_tip = p_weapon.addOrReplaceChild("weapon_tip", CubeListBuilder.create()
                        .texOffs(115, 56).mirror(false).addBox(-0.17F, -0.48F, -1.66F, 0.35F, 0.96F, 1.83F)
                        .texOffs(122, 56).mirror(false).addBox(-0.12F, 0.35F, -1.57F, 0.24F, 0.35F, 1.66F),
                PartPose.offsetAndRotation(0F, -0.35F, -9.6F, -0.35F, 0F, 0F));
        p_weapon_tip.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(129, 56).mirror(false).addBox(-0.14F, -0.35F, -1.75F, 0.28F, 0.7F, 1.92F)
                        .texOffs(136, 56).mirror(false).addBox(-0.1F, 0.17F, -1.57F, 0.21F, 0.31F, 1.4F),
                PartPose.offsetAndRotation(0F, -0.09F, -1.48F, -0.3F, 0F, 0F));
        PartDefinition p_cloak = p_chest.addOrReplaceChild("cloak", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.41F, 2.09F, 0.08F, 0F, 0F));
        PartDefinition p_d145 = p_cloak.addOrReplaceChild("d145", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d145.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(173, 0).mirror(false).addBox(-0.61F, 0F, -0.22F, 1.22F, 5.13F, 0.44F)
                        .texOffs(85, 47).mirror(false).addBox(-0.61F, 4.98F, -0.28F, 1.22F, 2.35F, 0.57F),
                PartPose.offsetAndRotation(-2.76F, 0F, -0.2F, 0F, 0F, 0F));
        p_d145.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(180, 0).mirror(false).addBox(-0.61F, 0F, -0.22F, 1.22F, 5.13F, 0.44F)
                        .texOffs(92, 47).mirror(false).addBox(-0.61F, 4.98F, -0.28F, 1.22F, 2.35F, 0.57F),
                PartPose.offsetAndRotation(-1.66F, 0F, 0.2F, 0F, 0F, 0F));
        p_d145.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(187, 0).mirror(false).addBox(-0.61F, 0F, -0.22F, 1.22F, 5.13F, 0.44F)
                        .texOffs(99, 47).mirror(false).addBox(-0.61F, 4.98F, -0.28F, 1.22F, 2.35F, 0.57F),
                PartPose.offsetAndRotation(-0.55F, 0F, -0.2F, 0F, 0F, 0F));
        p_d145.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(194, 0).mirror(false).addBox(-0.61F, 0F, -0.22F, 1.22F, 5.13F, 0.44F)
                        .texOffs(106, 47).mirror(false).addBox(-0.61F, 4.98F, -0.28F, 1.22F, 2.35F, 0.57F),
                PartPose.offsetAndRotation(0.55F, 0F, 0.2F, 0F, 0F, 0F));
        p_d145.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(201, 0).mirror(false).addBox(-0.61F, 0F, -0.22F, 1.22F, 5.13F, 0.44F)
                        .texOffs(113, 47).mirror(false).addBox(-0.61F, 4.98F, -0.28F, 1.22F, 2.35F, 0.57F),
                PartPose.offsetAndRotation(1.66F, 0F, -0.2F, 0F, 0F, 0F));
        p_d145.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(208, 0).mirror(false).addBox(-0.61F, 0F, -0.22F, 1.22F, 5.13F, 0.44F)
                        .texOffs(120, 47).mirror(false).addBox(-0.61F, 4.98F, -0.28F, 1.22F, 2.35F, 0.57F),
                PartPose.offsetAndRotation(2.76F, 0F, 0.2F, 0F, 0F, 0F));
        PartDefinition p_cloak_2 = p_cloak.addOrReplaceChild("cloak_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 6.81F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_d152 = p_cloak_2.addOrReplaceChild("d152", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(7, 18).mirror(false).addBox(-0.63F, 0F, -0.22F, 1.26F, 4.05F, 0.44F)
                        .texOffs(143, 56).mirror(false).addBox(-0.66F, 3.93F, -0.28F, 1.31F, 1.85F, 0.57F)
                        .texOffs(150, 56).mirror(false).addBox(-0.52F, 5.69F, -0.17F, 0.37F, 1.65F, 0.35F)
                        .texOffs(155, 56).mirror(false).addBox(0.06F, 5.69F, -0.17F, 0.37F, 1.54F, 0.35F),
                PartPose.offsetAndRotation(-2.87F, 0F, -0.2F, 0F, 0F, 0.042F));
        p_d152.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(164, 31).mirror(false).addBox(-0.63F, 0F, -0.22F, 1.26F, 3.84F, 0.44F)
                        .texOffs(160, 56).mirror(false).addBox(-0.66F, 3.73F, -0.28F, 1.31F, 1.76F, 0.57F)
                        .texOffs(167, 56).mirror(false).addBox(-0.52F, 5.4F, -0.17F, 0.37F, 1.22F, 0.35F)
                        .texOffs(172, 56).mirror(false).addBox(0.06F, 5.4F, -0.17F, 0.37F, 1.16F, 0.35F),
                PartPose.offsetAndRotation(-1.72F, 0F, 0.2F, 0F, 0F, 0.025F));
        p_d152.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(171, 31).mirror(false).addBox(-0.63F, 0F, -0.22F, 1.26F, 3.16F, 0.44F)
                        .texOffs(177, 56).mirror(false).addBox(-0.66F, 3.07F, -0.28F, 1.31F, 1.45F, 0.57F)
                        .texOffs(184, 56).mirror(false).addBox(-0.52F, 4.43F, -0.17F, 0.37F, 1.57F, 0.35F)
                        .texOffs(5, 66).mirror(false).addBox(0.06F, 4.43F, -0.17F, 0.37F, 0.73F, 0.35F),
                PartPose.offsetAndRotation(-0.57F, 0F, -0.2F, 0F, 0F, 0.008F));
        p_d152.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(14, 18).mirror(false).addBox(-0.63F, 0F, -0.22F, 1.26F, 4.23F, 0.44F)
                        .texOffs(189, 56).mirror(false).addBox(-0.66F, 4.11F, -0.28F, 1.31F, 1.93F, 0.57F)
                        .texOffs(196, 56).mirror(false).addBox(-0.52F, 5.95F, -0.17F, 0.37F, 1.63F, 0.35F)
                        .texOffs(201, 56).mirror(false).addBox(0.06F, 5.95F, -0.17F, 0.37F, 1.14F, 0.35F),
                PartPose.offsetAndRotation(0.57F, 0F, 0.2F, 0F, 0F, -0.008F));
        p_d152.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(127, 47).mirror(false).addBox(-0.63F, 0F, -0.22F, 1.26F, 2.97F, 0.44F)
                        .texOffs(206, 56).mirror(false).addBox(-0.66F, 2.89F, -0.28F, 1.31F, 1.36F, 0.57F)
                        .texOffs(10, 66).mirror(false).addBox(-0.52F, 4.16F, -0.17F, 0.37F, 0.61F, 0.35F)
                        .texOffs(213, 56).mirror(false).addBox(0.06F, 4.16F, -0.17F, 0.37F, 1.15F, 0.35F),
                PartPose.offsetAndRotation(1.72F, 0F, -0.2F, 0F, 0F, -0.025F));
        p_d152.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(178, 31).mirror(false).addBox(-0.63F, 0F, -0.22F, 1.26F, 3.04F, 0.44F)
                        .texOffs(218, 56).mirror(false).addBox(-0.66F, 2.95F, -0.28F, 1.31F, 1.39F, 0.57F)
                        .texOffs(15, 66).mirror(false).addBox(-0.52F, 4.26F, -0.17F, 0.37F, 0.89F, 0.35F)
                        .texOffs(225, 56).mirror(false).addBox(0.06F, 4.26F, -0.17F, 0.37F, 1.77F, 0.35F),
                PartPose.offsetAndRotation(2.87F, 0F, 0.2F, 0F, 0F, -0.042F));
        p_chest.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(134, 47).mirror(false).addBox(-0.79F, -1.92F, -0.22F, 1.57F, 2.44F, 0.44F),
                PartPose.offsetAndRotation(1.79F, -5.5F, -0.62F, -0.136F, -1.1F, 0F));
        p_chest.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(141, 47).mirror(false).addBox(-0.79F, -1.92F, -0.22F, 1.57F, 2.44F, 0.44F),
                PartPose.offsetAndRotation(1.96F, -5.5F, 0.54F, 0.062F, -1.781F, 0F));
        p_chest.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(148, 47).mirror(false).addBox(-0.79F, -1.92F, -0.22F, 1.57F, 2.44F, 0.44F),
                PartPose.offsetAndRotation(1.26F, -5.5F, 1.53F, 0.233F, -2.461F, 0F));
        p_chest.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(155, 47).mirror(false).addBox(-0.79F, -1.92F, -0.22F, 1.57F, 2.44F, 0.44F),
                PartPose.offsetAndRotation(0F, -5.5F, 1.92F, 0.3F, -3.142F, 0F));
        p_chest.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(162, 47).mirror(false).addBox(-0.79F, -1.92F, -0.22F, 1.57F, 2.44F, 0.44F),
                PartPose.offsetAndRotation(-1.26F, -5.5F, 1.53F, 0.233F, -3.822F, 0F));
        p_chest.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(169, 47).mirror(false).addBox(-0.79F, -1.92F, -0.22F, 1.57F, 2.44F, 0.44F),
                PartPose.offsetAndRotation(-1.96F, -5.5F, 0.54F, 0.062F, -4.503F, 0F));
        p_chest.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(176, 47).mirror(false).addBox(-0.79F, -1.92F, -0.22F, 1.57F, 2.44F, 0.44F),
                PartPose.offsetAndRotation(-1.79F, -5.5F, -0.62F, -0.136F, -5.183F, 0F));
        p_hips.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(183, 47).mirror(false).addBox(-0.26F, -0.52F, -0.17F, 0.35F, 2.27F, 0.35F),
                PartPose.offsetAndRotation(-2.97F, -0.87F, -1.05F, 0F, 0F, 0.12F));
        p_hips.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(188, 47).mirror(false).addBox(-0.26F, -0.52F, -0.17F, 0.35F, 2.27F, 0.35F),
                PartPose.offsetAndRotation(-2.97F, -0.87F, -0.09F, 0F, 0F, 0.12F));
        p_hips.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(193, 47).mirror(false).addBox(-0.26F, -0.52F, -0.17F, 0.35F, 2.27F, 0.35F),
                PartPose.offsetAndRotation(-2.97F, -0.87F, 0.87F, 0F, 0F, 0.12F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END dusk_blade
    }

    public static LayerDefinition createArcherLayer() {
        // GENERATED-START dusk_archer (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(77, 0).mirror(false).addBox(-2.79F, -1.31F, -1.66F, 5.58F, 2.88F, 3.32F)
                        .texOffs(225, 19).mirror(false).addBox(-3.05F, -1.57F, -1.88F, 6.11F, 0.96F, 3.75F)
                        .texOffs(144, 54).mirror(false).addBox(-0.72F, -1.75F, -2.18F, 1.44F, 1.31F, 0.44F)
                        .texOffs(10, 67).mirror(false).addBox(-0.34F, -1.44F, -2.31F, 0.67F, 0.7F, 0.26F)
                        .texOffs(15, 67).mirror(false).addBox(-2.37F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(20, 67).mirror(false).addBox(-1.52F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(25, 67).mirror(false).addBox(1.29F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(30, 67).mirror(false).addBox(2.15F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(35, 67).mirror(false).addBox(-0.44F, -1.53F, -2.49F, 0.87F, 0.87F, 0.35F)
                        .texOffs(151, 54).mirror(false).addBox(1.92F, -0.35F, -2.53F, 1.31F, 1.66F, 0.87F)
                        .texOffs(40, 67).mirror(false).addBox(2.36F, 0.17F, -2.66F, 0.44F, 0.44F, 0.26F),
                PartPose.offsetAndRotation(0F, 11.61F, 0F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(204, 0).mirror(false).addBox(-3.14F, -0.26F, -2.01F, 6.28F, 0.52F, 4.01F),
                PartPose.offsetAndRotation(0F, -0.87F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_d1 = p_hips.addOrReplaceChild("d1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.52F, -1.75F, 0F, 0F, 0F));
        p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(21, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.65F, 0.35F)
                        .texOffs(158, 54).mirror(false).addBox(-0.74F, 2.58F, -0.23F, 1.49F, 1.21F, 0.45F)
                        .texOffs(45, 67).mirror(false).addBox(-0.61F, 3.7F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(50, 67).mirror(false).addBox(0.07F, 3.7F, -0.14F, 0.43F, 0.24F, 0.28F),
                PartPose.offsetAndRotation(-2.03F, 0F, -0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(28, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.62F, 0.35F)
                        .texOffs(165, 54).mirror(false).addBox(-0.74F, 2.54F, -0.23F, 1.49F, 1.2F, 0.45F)
                        .texOffs(55, 67).mirror(false).addBox(-0.61F, 3.65F, -0.14F, 0.43F, 0.19F, 0.28F)
                        .texOffs(60, 67).mirror(false).addBox(0.07F, 3.65F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(-0.68F, 0F, 0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(35, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.51F, 0.35F)
                        .texOffs(172, 54).mirror(false).addBox(-0.74F, 2.44F, -0.23F, 1.49F, 1.15F, 0.45F)
                        .texOffs(65, 67).mirror(false).addBox(-0.61F, 3.5F, -0.14F, 0.43F, 0.25F, 0.28F)
                        .texOffs(70, 67).mirror(false).addBox(0.07F, 3.5F, -0.14F, 0.43F, 0.11F, 0.28F),
                PartPose.offsetAndRotation(0.68F, 0F, -0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(42, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.68F, 0.35F)
                        .texOffs(179, 54).mirror(false).addBox(-0.74F, 2.6F, -0.23F, 1.49F, 1.23F, 0.45F)
                        .texOffs(75, 67).mirror(false).addBox(-0.61F, 3.74F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(80, 67).mirror(false).addBox(0.07F, 3.74F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(2.03F, 0F, 0.13F, -0.08F, 0F, 0F));
        PartDefinition p_d6 = p_hips.addOrReplaceChild("d6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.52F, 1.75F, 0F, 0F, 0F));
        p_d6.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(49, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.65F, 0.35F)
                        .texOffs(186, 54).mirror(false).addBox(-0.74F, 2.58F, -0.23F, 1.49F, 1.21F, 0.45F)
                        .texOffs(85, 67).mirror(false).addBox(-0.61F, 3.7F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(90, 67).mirror(false).addBox(0.07F, 3.7F, -0.14F, 0.43F, 0.24F, 0.28F),
                PartPose.offsetAndRotation(-2.03F, 0F, -0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(56, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.62F, 0.35F)
                        .texOffs(193, 54).mirror(false).addBox(-0.74F, 2.54F, -0.23F, 1.49F, 1.2F, 0.45F)
                        .texOffs(95, 67).mirror(false).addBox(-0.61F, 3.65F, -0.14F, 0.43F, 0.19F, 0.28F)
                        .texOffs(100, 67).mirror(false).addBox(0.07F, 3.65F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(-0.68F, 0F, 0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(63, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.51F, 0.35F)
                        .texOffs(200, 54).mirror(false).addBox(-0.74F, 2.44F, -0.23F, 1.49F, 1.15F, 0.45F)
                        .texOffs(105, 67).mirror(false).addBox(-0.61F, 3.5F, -0.14F, 0.43F, 0.25F, 0.28F)
                        .texOffs(110, 67).mirror(false).addBox(0.07F, 3.5F, -0.14F, 0.43F, 0.11F, 0.28F),
                PartPose.offsetAndRotation(0.68F, 0F, -0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(70, 38).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.68F, 0.35F)
                        .texOffs(207, 54).mirror(false).addBox(-0.74F, 2.6F, -0.23F, 1.49F, 1.23F, 0.45F)
                        .texOffs(115, 67).mirror(false).addBox(-0.61F, 3.74F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(120, 67).mirror(false).addBox(0.07F, 3.74F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(2.03F, 0F, 0.13F, 0.08F, 0F, 0F));
        PartDefinition p_d11 = p_hips.addOrReplaceChild("d11", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.79F, 0.52F, 0F, 0F, 1.571F, 0F));
        p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(77, 38).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.15F, 0.35F)
                        .texOffs(125, 67).mirror(false).addBox(-0.82F, 2.09F, -0.23F, 1.63F, 0.98F, 0.45F)
                        .texOffs(132, 67).mirror(false).addBox(-0.67F, 2.99F, -0.14F, 0.47F, 0.32F, 0.28F)
                        .texOffs(137, 67).mirror(false).addBox(0.07F, 2.99F, -0.14F, 0.47F, 0.3F, 0.28F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, 0.1F, 0F, 0F));
        p_d11.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(84, 38).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.11F, 0.35F)
                        .texOffs(142, 67).mirror(false).addBox(-0.82F, 2.05F, -0.23F, 1.63F, 0.97F, 0.45F)
                        .texOffs(149, 67).mirror(false).addBox(-0.67F, 2.93F, -0.14F, 0.47F, 0.23F, 0.28F)
                        .texOffs(154, 67).mirror(false).addBox(0.07F, 2.93F, -0.14F, 0.47F, 0.22F, 0.28F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, 0.1F, 0F, 0F));
        PartDefinition p_d14 = p_hips.addOrReplaceChild("d14", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.79F, 0.52F, 0F, 0F, 1.571F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(91, 38).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.15F, 0.35F)
                        .texOffs(159, 67).mirror(false).addBox(-0.82F, 2.09F, -0.23F, 1.63F, 0.98F, 0.45F)
                        .texOffs(166, 67).mirror(false).addBox(-0.67F, 2.99F, -0.14F, 0.47F, 0.32F, 0.28F)
                        .texOffs(171, 67).mirror(false).addBox(0.07F, 2.99F, -0.14F, 0.47F, 0.3F, 0.28F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, -0.1F, 0F, 0F));
        p_d14.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(98, 38).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.11F, 0.35F)
                        .texOffs(176, 67).mirror(false).addBox(-0.82F, 2.05F, -0.23F, 1.63F, 0.97F, 0.45F)
                        .texOffs(183, 67).mirror(false).addBox(-0.67F, 2.93F, -0.14F, 0.47F, 0.23F, 0.28F)
                        .texOffs(188, 67).mirror(false).addBox(0.07F, 2.93F, -0.14F, 0.47F, 0.22F, 0.28F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, -0.1F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(98, 0).mirror(false).addBox(-1.35F, -0.44F, -1.44F, 2.7F, 3.32F, 2.88F)
                        .texOffs(111, 0).mirror(false).addBox(-1.05F, 2.18F, -1.18F, 2.09F, 3.32F, 2.36F),
                PartPose.offsetAndRotation(1.57F, 1.22F, 0F, -0.04F, 0F, -0.03F));
        p_left_thigh.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(105, 38).mirror(false).addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 2.27F, 0F, 0.06F, 0F, 0.1F));
        p_left_thigh.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(118, 38).mirror(false).addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 3.4F, 0F, 0.06F, 0F, 0.1F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(229, 0).mirror(false).addBox(-1.13F, 0F, -1.22F, 2.27F, 2.79F, 2.44F)
                        .texOffs(248, 19).mirror(false).addBox(-0.87F, 2.09F, -0.96F, 1.75F, 2.79F, 1.92F)
                        .texOffs(0, 26).mirror(false).addBox(-1.27F, 0.52F, -1.53F, 2.53F, 3.66F, 0.7F)
                        .texOffs(131, 38).mirror(false).addBox(-1.31F, 1.22F, -1.31F, 2.62F, 0.44F, 2.7F)
                        .texOffs(144, 38).mirror(false).addBox(-1.31F, 2.97F, -1.31F, 2.62F, 0.44F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(9, 26).mirror(false).addBox(-1.22F, 0.35F, -1.83F, 0.74F, 3.93F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(14, 26).mirror(false).addBox(-0.38F, 0.66F, -1.83F, 0.74F, 3.51F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(19, 26).mirror(false).addBox(0.47F, 0.51F, -1.83F, 0.74F, 3.72F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(157, 38).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.2F, 0.22F),
                PartPose.offsetAndRotation(0.3F, 1.26F, -1.89F, 0F, 0F, 0.3F));
        p_left_shin.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(214, 54).mirror(false).addBox(-1.05F, -1.05F, -0.52F, 2.09F, 1.66F, 0.87F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.4F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(223, 54).mirror(false).addBox(-0.35F, -0.97F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(193, 67).mirror(false).addBox(-0.25F, -1.35F, -0.25F, 0.5F, 0.47F, 0.5F)
                        .texOffs(198, 67).mirror(false).addBox(-0.13F, -1.57F, -0.13F, 0.25F, 0.31F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.52F, -1.75F, 0.5F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(24, 26).mirror(false).addBox(-1.08F, -0.44F, -1.08F, 2.17F, 1.66F, 2.24F)
                        .texOffs(162, 38).mirror(false).addBox(-1.25F, -0.61F, -1.25F, 2.5F, 0.7F, 2.54F)
                        .texOffs(37, 26).mirror(false).addBox(-1.18F, 0.39F, -2.06F, 2.36F, 0.83F, 3.32F)
                        .texOffs(203, 67).mirror(false).addBox(-0.99F, 0.53F, -2.59F, 1.98F, 0.66F, 0.8F)
                        .texOffs(52, 26).mirror(false).addBox(-1.25F, 0.83F, -2.32F, 2.5F, 0.39F, 3.65F)
                        .texOffs(210, 67).mirror(false).addBox(-0.7F, 0.44F, -3.05F, 1.4F, 0.79F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.54F, 0F, -0.04F, 0F, 0F));
        p_left_foot.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(228, 54).mirror(false).addBox(-0.35F, -0.17F, -0.87F, 0.7F, 0.52F, 1.05F),
                PartPose.offsetAndRotation(0F, 0.52F, -2.97F, -0.5F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(124, 0).mirror().addBox(-1.35F, -0.44F, -1.44F, 2.7F, 3.32F, 2.88F)
                        .texOffs(137, 0).mirror().addBox(-1.05F, 2.18F, -1.18F, 2.09F, 3.32F, 2.36F),
                PartPose.offsetAndRotation(-1.57F, 1.22F, 0F, -0.04F, 0F, 0.03F));
        p_right_thigh.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(175, 38).mirror().addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 2.27F, 0F, 0.06F, 0F, -0.1F));
        p_right_thigh.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(188, 38).mirror().addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 3.4F, 0F, 0.06F, 0F, -0.1F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(242, 0).mirror().addBox(-1.13F, 0F, -1.22F, 2.27F, 2.79F, 2.44F)
                        .texOffs(67, 26).mirror().addBox(-0.87F, 2.09F, -0.96F, 1.75F, 2.79F, 1.92F)
                        .texOffs(76, 26).mirror().addBox(-1.27F, 0.52F, -1.53F, 2.53F, 3.66F, 0.7F)
                        .texOffs(201, 38).mirror().addBox(-1.31F, 1.22F, -1.31F, 2.62F, 0.44F, 2.7F)
                        .texOffs(214, 38).mirror().addBox(-1.31F, 2.97F, -1.31F, 2.62F, 0.44F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(85, 26).mirror().addBox(0.48F, 0.35F, -1.83F, 0.74F, 3.93F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(90, 26).mirror().addBox(-0.36F, 0.66F, -1.83F, 0.74F, 3.51F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(95, 26).mirror().addBox(-1.2F, 0.51F, -1.83F, 0.74F, 3.72F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(227, 38).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.2F, 0.22F),
                PartPose.offsetAndRotation(-0.3F, 1.26F, -1.89F, 0F, 0F, -0.3F));
        p_right_shin.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(235, 54).mirror().addBox(-1.05F, -1.05F, -0.52F, 2.09F, 1.66F, 0.87F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.4F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(244, 54).mirror(false).addBox(-0.35F, -0.97F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(217, 67).mirror(false).addBox(-0.25F, -1.35F, -0.25F, 0.5F, 0.47F, 0.5F)
                        .texOffs(222, 67).mirror(false).addBox(-0.13F, -1.57F, -0.13F, 0.25F, 0.31F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.52F, -1.75F, 0.5F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(100, 26).mirror().addBox(-1.08F, -0.44F, -1.08F, 2.17F, 1.66F, 2.24F)
                        .texOffs(232, 38).mirror().addBox(-1.25F, -0.61F, -1.25F, 2.5F, 0.7F, 2.54F)
                        .texOffs(113, 26).mirror().addBox(-1.18F, 0.39F, -2.06F, 2.36F, 0.83F, 3.32F)
                        .texOffs(227, 67).mirror().addBox(-0.99F, 0.53F, -2.59F, 1.98F, 0.66F, 0.8F)
                        .texOffs(128, 26).mirror().addBox(-1.25F, 0.83F, -2.32F, 2.5F, 0.39F, 3.65F)
                        .texOffs(234, 67).mirror().addBox(-0.7F, 0.44F, -3.05F, 1.4F, 0.79F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.54F, 0F, -0.04F, 0F, 0F));
        p_right_foot.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(249, 54).mirror().addBox(-0.35F, -0.17F, -0.87F, 0.7F, 0.52F, 1.05F),
                PartPose.offsetAndRotation(0F, 0.52F, -2.97F, -0.5F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(58, 0).mirror(false).addBox(-2.53F, -4.36F, -1.48F, 5.06F, 4.54F, 2.97F)
                        .texOffs(143, 26).mirror(false).addBox(-2.66F, -3.66F, -1.66F, 5.32F, 0.7F, 3.32F)
                        .texOffs(164, 26).mirror(false).addBox(-2.66F, -2.44F, -1.66F, 5.32F, 0.7F, 3.32F)
                        .texOffs(185, 26).mirror(false).addBox(-2.66F, -1.22F, -1.66F, 5.32F, 0.7F, 3.32F),
                PartPose.offsetAndRotation(0F, -1.31F, 0F, 0.02F, 0F, 0F));
        p_torso.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(241, 67).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -3.32F, -1.75F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(246, 67).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -2.09F, -1.75F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(251, 67).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -0.87F, -1.75F, 0F, 0F, 0.6F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(5, 0).mirror(false).addBox(-3.14F, -5.58F, -1.75F, 6.28F, 5.67F, 3.49F)
                        .texOffs(206, 26).mirror(false).addBox(2.88F, -4.01F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(217, 26).mirror(false).addBox(2.79F, -2.09F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(228, 26).mirror().addBox(-3.32F, -4.01F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(239, 26).mirror().addBox(-3.23F, -2.09F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(0, 59).mirror(false).addBox(-3.08F, -5.34F, -2.92F, 1.63F, 1.2F, 0.44F)
                        .texOffs(7, 59).mirror(false).addBox(-1.95F, -4.29F, -2.92F, 1.63F, 1.2F, 0.44F)
                        .texOffs(14, 59).mirror(false).addBox(-0.82F, -3.25F, -2.92F, 1.63F, 1.2F, 0.44F)
                        .texOffs(21, 59).mirror(false).addBox(0.31F, -2.2F, -2.92F, 1.63F, 1.2F, 0.44F)
                        .texOffs(28, 59).mirror(false).addBox(1.44F, -1.15F, -2.92F, 1.63F, 1.2F, 0.44F)
                        .texOffs(35, 59).mirror(false).addBox(1.44F, -5.34F, 2.49F, 1.63F, 1.2F, 0.44F)
                        .texOffs(42, 59).mirror(false).addBox(0.31F, -4.29F, 2.49F, 1.63F, 1.2F, 0.44F)
                        .texOffs(49, 59).mirror(false).addBox(-0.82F, -3.25F, 2.49F, 1.63F, 1.2F, 0.44F)
                        .texOffs(56, 59).mirror(false).addBox(-1.95F, -2.2F, 2.49F, 1.63F, 1.2F, 0.44F)
                        .texOffs(63, 59).mirror(false).addBox(-3.08F, -1.15F, 2.49F, 1.63F, 1.2F, 0.44F)
                        .texOffs(70, 59).mirror(false).addBox(-0.61F, -3.23F, -3.1F, 1.22F, 1.22F, 0.35F),
                PartPose.offsetAndRotation(0F, -4.36F, 0F, 0F, 0F, 0F));
        PartDefinition p_d38 = p_chest.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(245, 38).mirror(false).addBox(0.17F, 0F, -0.52F, 3.05F, 2.97F, 0.87F),
                PartPose.offsetAndRotation(0F, -5.32F, -1.83F, 0.04F, -0.12F, 0F));
        p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(250, 26).mirror(false).addBox(0.22F, -0.17F, -0.83F, 0.91F, 3.23F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(0, 44).mirror(false).addBox(1.24F, 0.14F, -0.83F, 0.91F, 2.81F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(0, 32).mirror(false).addBox(2.25F, -0.02F, -0.83F, 0.91F, 3.02F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(77, 59).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.78F, 0.22F),
                PartPose.offsetAndRotation(2.07F, 0.59F, -0.89F, 0F, 0F, 0.3F));
        PartDefinition p_d43 = p_chest.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(5, 44).mirror(false).addBox(0.17F, 0F, -0.44F, 2.62F, 2.44F, 0.7F),
                PartPose.offsetAndRotation(0F, -2.62F, -1.75F, -0.05F, -0.1F, 0F));
        p_d43.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(14, 44).mirror(false).addBox(0.22F, -0.17F, -0.74F, 0.77F, 2.7F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d43.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(19, 44).mirror(false).addBox(1.09F, 0.14F, -0.74F, 0.77F, 2.29F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d43.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(24, 44).mirror(false).addBox(1.96F, -0.02F, -0.74F, 0.77F, 2.5F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d47 = p_chest.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(0, 19).mirror(false).addBox(0.17F, 0F, 0F, 2.88F, 4.19F, 0.61F),
                PartPose.offsetAndRotation(0F, -5.24F, 1.4F, 0F, 0.08F, 0F));
        p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(9, 19).mirror(false).addBox(0.22F, -0.17F, 0.39F, 0.86F, 4.45F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d47.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(14, 19).mirror(false).addBox(1.18F, 0.14F, 0.39F, 0.86F, 4.03F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d47.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(19, 19).mirror(false).addBox(2.14F, -0.02F, 0.39F, 0.86F, 4.24F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(24, 19).mirror(false).addBox(-1.22F, -0.79F, -1.48F, 2.44F, 1.13F, 3.05F),
                PartPose.offsetAndRotation(1.22F, -5.67F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d52 = p_chest.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(29, 44).mirror().addBox(-3.23F, 0F, -0.52F, 3.05F, 2.97F, 0.87F),
                PartPose.offsetAndRotation(0F, -5.32F, -1.83F, 0.04F, 0.12F, 0F));
        p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(5, 32).mirror().addBox(-1.13F, -0.17F, -0.83F, 0.91F, 3.23F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(40, 44).mirror().addBox(-2.15F, 0.14F, -0.83F, 0.91F, 2.81F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(10, 32).mirror().addBox(-3.17F, -0.02F, -0.83F, 0.91F, 3.02F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(82, 59).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.78F, 0.22F),
                PartPose.offsetAndRotation(-2.07F, 0.59F, -0.89F, 0F, 0F, -0.3F));
        PartDefinition p_d57 = p_chest.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(45, 44).mirror().addBox(-2.79F, 0F, -0.44F, 2.62F, 2.44F, 0.7F),
                PartPose.offsetAndRotation(0F, -2.62F, -1.75F, -0.05F, 0.1F, 0F));
        p_d57.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(54, 44).mirror().addBox(-0.99F, -0.17F, -0.74F, 0.77F, 2.7F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d57.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(59, 44).mirror().addBox(-1.86F, 0.14F, -0.74F, 0.77F, 2.29F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d57.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(64, 44).mirror().addBox(-2.73F, -0.02F, -0.74F, 0.77F, 2.5F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d61 = p_chest.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(39, 19).mirror().addBox(-3.05F, 0F, 0F, 2.88F, 4.19F, 0.61F),
                PartPose.offsetAndRotation(0F, -5.24F, 1.4F, 0F, -0.08F, 0F));
        p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(48, 19).mirror().addBox(-1.07F, -0.17F, 0.39F, 0.86F, 4.45F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d61.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(53, 19).mirror().addBox(-2.03F, 0.14F, 0.39F, 0.86F, 4.03F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d61.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(58, 19).mirror().addBox(-2.99F, -0.02F, 0.39F, 0.86F, 4.24F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(63, 19).mirror().addBox(-1.22F, -0.79F, -1.48F, 2.44F, 1.13F, 3.05F),
                PartPose.offsetAndRotation(-1.22F, -5.67F, 0F, 0F, 0F, -0.3F));
        p_chest.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(87, 59).mirror(false).addBox(-0.96F, -0.96F, -0.26F, 1.92F, 1.92F, 0.61F),
                PartPose.offsetAndRotation(0F, -3.66F, -2.62F, 0F, 0F, 0.78F));
        p_chest.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(94, 59).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.7F),
                PartPose.offsetAndRotation(0F, -3.66F, -2.79F, 0F, 0F, 0.78F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(69, 44).mirror(false).addBox(-0.83F, -1.57F, -0.83F, 1.66F, 1.92F, 1.66F),
                PartPose.offsetAndRotation(0F, -5.67F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 0).mirror(false).addBox(-2.01F, -4.89F, -2.09F, 4.01F, 3.84F, 4.19F)
                        .texOffs(15, 32).mirror(false).addBox(-1.57F, -1.4F, -2.09F, 3.14F, 1.05F, 2.97F)
                        .texOffs(101, 59).mirror(false).addBox(-0.87F, -0.52F, -2.36F, 1.75F, 0.79F, 1.4F)
                        .texOffs(0, 71).mirror(false).addBox(1.12F, -1.61F, -2.2F, 0.64F, 0.98F, 0.35F)
                        .texOffs(30, 32).mirror(false).addBox(1.44F, -1.27F, -2.01F, 0.68F, 1.27F, 2.09F)
                        .texOffs(5, 71).mirror().addBox(-1.77F, -1.61F, -2.2F, 0.64F, 0.98F, 0.35F)
                        .texOffs(39, 32).mirror().addBox(-2.13F, -1.27F, -2.01F, 0.68F, 1.27F, 2.09F)
                        .texOffs(10, 71).mirror(false).addBox(-0.88F, -0.92F, -2.4F, 1.77F, 0.39F, 0.44F)
                        .texOffs(17, 71).mirror(false).addBox(-0.76F, -0.57F, -2.29F, 1.53F, 0.31F, 0.35F)
                        .texOffs(24, 71).mirror(false).addBox(-0.68F, -0.31F, -2.37F, 1.36F, 0.35F, 0.44F)
                        .texOffs(31, 71).mirror(false).addBox(-0.64F, -0.34F, -2.4F, 1.28F, 0.49F, 0.7F)
                        .texOffs(150, 0).mirror(false).addBox(-2.01F, -4.54F, 1.4F, 4.01F, 4.01F, 1.05F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 0F, 0F));
        PartDefinition p_d68 = p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(110, 59).mirror(false).addBox(-0.85F, -0.55F, -0.22F, 1.7F, 1.18F, 0.87F)
                        .texOffs(38, 71).mirror(false).addBox(-0.5F, -0.24F, -0.52F, 1F, 0.48F, 0.52F),
                PartPose.offsetAndRotation(0.96F, -2.79F, -2.09F, 0F, -0.12F, -0.3F));
        p_d68.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(43, 71).mirror(false).addBox(-0.62F, 0F, -0.56F, 1.25F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.36F, -0.26F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(117, 59).mirror(false).addBox(-1.11F, -0.65F, -0.83F, 2.22F, 0.87F, 1.66F)
                        .texOffs(128, 59).mirror(false).addBox(-0.59F, -1.09F, -0.35F, 1.35F, 0.61F, 1.31F),
                PartPose.offsetAndRotation(0.96F, -3.33F, -2.18F, 0.12F, -0.12F, -0.4F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(137, 59).mirror(false).addBox(-0.6F, -0.35F, -0.39F, 1.2F, 0.79F, 1.05F),
                PartPose.offsetAndRotation(1.2F, -1.95F, -2.09F, 0.1F, -0.35F, 0.2F));
        PartDefinition p_d71 = p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(146, 59).mirror().addBox(-0.85F, -0.55F, -0.22F, 1.7F, 1.18F, 0.87F)
                        .texOffs(50, 71).mirror().addBox(-0.5F, -0.24F, -0.52F, 1F, 0.48F, 0.52F),
                PartPose.offsetAndRotation(-0.96F, -2.79F, -2.09F, 0F, 0.12F, 0.3F));
        p_d71.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(55, 71).mirror(false).addBox(-0.62F, 0F, -0.56F, 1.25F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.36F, -0.26F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(153, 59).mirror().addBox(-1.11F, -0.65F, -0.83F, 2.22F, 0.87F, 1.66F)
                        .texOffs(164, 59).mirror().addBox(-0.59F, -1.09F, -0.35F, 1.35F, 0.61F, 1.31F),
                PartPose.offsetAndRotation(-0.96F, -3.33F, -2.18F, 0.12F, 0.12F, 0.4F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(173, 59).mirror().addBox(-0.6F, -0.35F, -0.39F, 1.2F, 0.79F, 1.05F),
                PartPose.offsetAndRotation(-1.2F, -1.95F, -2.09F, 0.1F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(182, 59).mirror(false).addBox(-0.24F, 0F, -0.41F, 0.49F, 1.07F, 0.54F)
                        .texOffs(62, 71).mirror(false).addBox(-0.38F, 0.73F, -0.54F, 0.76F, 0.49F, 0.65F),
                PartPose.offsetAndRotation(0F, -2.96F, -2.09F, -0.22F, 0F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(187, 59).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.31F, 0.26F),
                PartPose.offsetAndRotation(0.96F, -2.27F, -2.22F, 0F, 0F, 0.06F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(192, 59).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.31F, 0.26F),
                PartPose.offsetAndRotation(-0.96F, -2.27F, -2.22F, 0F, 0F, -0.06F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(78, 19).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(-1.66F, -4.68F, -2.09F, 0F, 0F, -0.2F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(48, 32).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(78, 44).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(-1.66F, -4.97F, 1.92F, 0.25F, 0F, 0.1F));
        p_head.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(91, 19).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(-0.83F, -4.78F, -2.09F, 0F, 0F, -0.1F));
        p_head.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(53, 32).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(83, 44).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(-0.83F, -4.97F, 1.92F, 0.25F, 0F, 0.05F));
        p_head.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(104, 19).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(0F, -4.89F, -2.09F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(58, 32).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(88, 44).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(0F, -4.97F, 1.92F, 0.25F, 0F, 0F));
        p_head.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(117, 19).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(0.83F, -4.78F, -2.09F, 0F, 0F, 0.1F));
        p_head.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(63, 32).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(93, 44).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(0.83F, -4.97F, 1.92F, 0.25F, 0F, -0.05F));
        p_head.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(130, 19).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(1.66F, -4.68F, -2.09F, 0F, 0F, 0.2F));
        p_head.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(68, 32).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(98, 44).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(1.66F, -4.97F, 1.92F, 0.25F, 0F, -0.1F));
        p_head.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(143, 19).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.13F, 1.22F)
                        .texOffs(103, 44).mirror(false).addBox(-0.15F, 2.64F, -0.39F, 0.3F, 2.25F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.54F, -0.79F, 0.1F, 0F, -0.08F));
        p_head.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(150, 19).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.29F, 1.22F)
                        .texOffs(108, 44).mirror(false).addBox(-0.15F, 2.78F, -0.39F, 0.3F, 2.37F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.28F, 0.35F, 0.2F, 0F, -0.08F));
        p_head.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(157, 19).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.46F, 1.22F)
                        .texOffs(113, 44).mirror(false).addBox(-0.15F, 2.92F, -0.39F, 0.3F, 2.49F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.01F, 1.48F, 0.3F, 0F, -0.08F));
        p_head.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(118, 44).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.61F, 2.57F, 0.44F)
                        .texOffs(197, 59).mirror(false).addBox(-0.18F, 2.17F, -0.14F, 0.35F, 1.85F, 0.28F),
                PartPose.offsetAndRotation(1.66F, -4.8F, -2.09F, -0.05F, 0F, -0.16F));
        p_head.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(164, 19).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.13F, 1.22F)
                        .texOffs(123, 44).mirror(false).addBox(-0.15F, 2.64F, -0.39F, 0.3F, 2.25F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.54F, -0.79F, 0.1F, 0F, 0.08F));
        p_head.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(171, 19).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.29F, 1.22F)
                        .texOffs(128, 44).mirror(false).addBox(-0.15F, 2.78F, -0.39F, 0.3F, 2.37F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.28F, 0.35F, 0.2F, 0F, 0.08F));
        p_head.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(178, 19).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.46F, 1.22F)
                        .texOffs(133, 44).mirror(false).addBox(-0.15F, 2.92F, -0.39F, 0.3F, 2.49F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.01F, 1.48F, 0.3F, 0F, 0.08F));
        p_head.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(138, 44).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.61F, 2.57F, 0.44F)
                        .texOffs(202, 59).mirror(false).addBox(-0.18F, 2.17F, -0.14F, 0.35F, 1.85F, 0.28F),
                PartPose.offsetAndRotation(-1.66F, -4.8F, -2.09F, -0.05F, 0F, 0.16F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(207, 59).mirror(false).addBox(-0.19F, -0.48F, 3.32F, 0.38F, 0.61F, 1.13F)
                        .texOffs(67, 71).mirror(false).addBox(-0.14F, -0.44F, 4.19F, 0.28F, 0.35F, 0.7F)
                        .texOffs(143, 44).mirror(false).addBox(0.17F, -0.26F, 0.35F, 0.17F, 0.61F, 2.27F)
                        .texOffs(72, 71).mirror(false).addBox(-0.35F, 0.26F, 1.22F, 0.7F, 0.61F, 0.26F)
                        .texOffs(77, 71).mirror(false).addBox(-0.35F, 0.35F, 1.92F, 0.7F, 0.52F, 0.26F),
                PartPose.offsetAndRotation(1.92F, -2.79F, 0.17F, 0.45F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(152, 44).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0.17F, 0F, -0.16F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(73, 32).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 3.66F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(161, 44).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(214, 59).mirror().addBox(-0.19F, -0.48F, 3.32F, 0.38F, 0.61F, 1.13F)
                        .texOffs(82, 71).mirror().addBox(-0.14F, -0.44F, 4.19F, 0.28F, 0.35F, 0.7F)
                        .texOffs(170, 44).mirror().addBox(-0.35F, -0.26F, 0.35F, 0.17F, 0.61F, 2.27F)
                        .texOffs(87, 71).mirror().addBox(-0.35F, 0.26F, 1.22F, 0.7F, 0.61F, 0.26F)
                        .texOffs(92, 71).mirror().addBox(-0.35F, 0.35F, 1.92F, 0.7F, 0.52F, 0.26F),
                PartPose.offsetAndRotation(-1.92F, -2.79F, 0.17F, 0.45F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(179, 44).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0.17F, 0F, -0.16F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(84, 32).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 3.66F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(188, 44).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.62F, 2.44F, 0.12F, 0F, 0F));
        PartDefinition p_hair_2 = p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(97, 71).mirror(false).addBox(-1.66F, 0.52F, -0.44F, 3.32F, 0.44F, 0.96F),
                PartPose.offsetAndRotation(0F, 4.19F, 0F, 0.05F, 0F, 0F));
        p_hair_2.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(197, 44).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.4F, 0.61F)
                        .texOffs(221, 59).mirror(false).addBox(-0.28F, 2.03F, -0.2F, 0.56F, 1.73F, 0.39F),
                PartPose.offsetAndRotation(-1.24F, -0.52F, 0F, 0.03F, 0F, 0.045F));
        p_hair_2.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(202, 44).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.74F, 0.61F)
                        .texOffs(226, 59).mirror(false).addBox(-0.28F, 2.31F, -0.2F, 0.56F, 1.97F, 0.39F),
                PartPose.offsetAndRotation(-0.41F, -0.52F, 0.09F, 0.03F, 0F, 0.015F));
        p_hair_2.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(207, 44).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.74F, 0.61F)
                        .texOffs(231, 59).mirror(false).addBox(-0.28F, 2.31F, -0.2F, 0.56F, 1.97F, 0.39F),
                PartPose.offsetAndRotation(0.41F, -0.52F, 0F, 0.03F, 0F, -0.015F));
        p_hair_2.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(212, 44).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.4F, 0.61F)
                        .texOffs(236, 59).mirror(false).addBox(-0.28F, 2.03F, -0.2F, 0.56F, 1.73F, 0.39F),
                PartPose.offsetAndRotation(1.24F, -0.52F, 0.09F, 0.03F, 0F, -0.045F));
        p_hair.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(95, 32).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(217, 44).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(-1.51F, 0F, 0F, 0F, 0F, 0.045F));
        p_hair.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(102, 32).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(222, 44).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(-0.5F, 0F, 0.09F, 0.02F, 0F, 0.015F));
        p_hair.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(109, 32).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(227, 44).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(0.5F, 0F, 0F, 0F, 0F, -0.015F));
        p_hair.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(116, 32).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(232, 44).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(1.51F, 0F, 0.09F, 0.02F, 0F, -0.045F));
        PartDefinition p_hood = p_head.addOrReplaceChild("hood", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.62F, 0.35F, 0F, 0F, 0F));
        p_hood.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(237, 44).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(0, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(108, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(-1.88F, 1.5F, -2.27F, 0F, 0F, -2.1F));
        p_hood.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(11, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(22, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(115, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(-2.18F, 0.19F, -2.27F, 0F, 0F, -1.575F));
        p_hood.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(33, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(44, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(122, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(-1.89F, -1.13F, -2.27F, 0F, 0F, -1.05F));
        p_hood.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(55, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(66, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(129, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(-1.09F, -2.09F, -2.27F, 0F, 0F, -0.525F));
        p_hood.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(77, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(88, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(136, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(0F, -2.44F, -2.27F, 0F, 0F, 0F));
        p_hood.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(99, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(110, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(143, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(1.09F, -2.09F, -2.27F, 0F, 0F, 0.525F));
        p_hood.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(121, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(132, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(150, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(1.89F, -1.13F, -2.27F, 0F, 0F, 1.05F));
        p_hood.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(143, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(154, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(157, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(2.18F, 0.19F, -2.27F, 0F, 0F, 1.575F));
        p_hood.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(165, 49).mirror(false).addBox(-0.83F, -0.52F, -0.35F, 1.66F, 0.79F, 2.62F)
                        .texOffs(176, 49).mirror(false).addBox(-0.74F, -0.74F, 1.4F, 1.48F, 0.79F, 2.97F)
                        .texOffs(164, 71).mirror(false).addBox(-0.83F, -0.61F, -0.52F, 1.66F, 0.31F, 0.35F),
                PartPose.offsetAndRotation(1.88F, 1.5F, -2.27F, 0F, 0F, 2.1F));
        PartDefinition p_d118 = p_hood.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(123, 32).mirror(false).addBox(-1.4F, -0.52F, -0.35F, 2.79F, 1.4F, 2.09F),
                PartPose.offsetAndRotation(0F, -2.27F, 2.27F, 0.5F, 0F, 0F));
        p_d118.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(187, 49).mirror(false).addBox(-0.79F, -0.44F, 0F, 1.57F, 1.05F, 1.92F),
                PartPose.offsetAndRotation(0F, 0.17F, 1.57F, -0.5F, 0F, 0F));
        PartDefinition p_d120 = p_hood.addOrReplaceChild("d120", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.17F, 2.44F, 0F, 0F, 0F));
        p_d120.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(136, 32).mirror(false).addBox(-0.65F, 0F, -0.2F, 1.3F, 3.07F, 0.39F)
                        .texOffs(241, 59).mirror(false).addBox(-0.65F, 2.98F, -0.26F, 1.3F, 1.4F, 0.51F)
                        .texOffs(171, 71).mirror(false).addBox(-0.53F, 4.3F, -0.16F, 0.38F, 0.76F, 0.31F)
                        .texOffs(176, 71).mirror(false).addBox(0.06F, 4.3F, -0.16F, 0.38F, 0.72F, 0.31F),
                PartPose.offsetAndRotation(-1.77F, 0F, -0.15F, 0.1F, 0F, 0F));
        p_d120.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(196, 49).mirror(false).addBox(-0.65F, 0F, -0.2F, 1.3F, 2.97F, 0.39F)
                        .texOffs(248, 59).mirror(false).addBox(-0.65F, 2.89F, -0.26F, 1.3F, 1.36F, 0.51F)
                        .texOffs(181, 71).mirror(false).addBox(-0.53F, 4.16F, -0.16F, 0.38F, 0.56F, 0.31F)
                        .texOffs(186, 71).mirror(false).addBox(0.06F, 4.16F, -0.16F, 0.38F, 0.54F, 0.31F),
                PartPose.offsetAndRotation(-0.59F, 0F, 0.15F, 0.1F, 0F, 0F));
        p_d120.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(203, 49).mirror(false).addBox(-0.65F, 0F, -0.2F, 1.3F, 2.66F, 0.39F)
                        .texOffs(0, 63).mirror(false).addBox(-0.65F, 2.58F, -0.26F, 1.3F, 1.22F, 0.51F)
                        .texOffs(191, 71).mirror(false).addBox(-0.53F, 3.71F, -0.16F, 0.38F, 0.73F, 0.31F)
                        .texOffs(196, 71).mirror(false).addBox(0.06F, 3.71F, -0.16F, 0.38F, 0.34F, 0.31F),
                PartPose.offsetAndRotation(0.59F, 0F, -0.15F, 0.1F, 0F, 0F));
        p_d120.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(143, 32).mirror(false).addBox(-0.65F, 0F, -0.2F, 1.3F, 3.15F, 0.39F)
                        .texOffs(7, 63).mirror(false).addBox(-0.65F, 3.06F, -0.26F, 1.3F, 1.44F, 0.51F)
                        .texOffs(201, 71).mirror(false).addBox(-0.53F, 4.42F, -0.16F, 0.38F, 0.76F, 0.31F)
                        .texOffs(206, 71).mirror(false).addBox(0.06F, 4.42F, -0.16F, 0.38F, 0.53F, 0.31F),
                PartPose.offsetAndRotation(1.77F, 0F, 0.15F, 0.1F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(150, 32).mirror(false).addBox(-1.09F, -1.05F, -1.22F, 2.18F, 1.75F, 2.44F)
                        .texOffs(185, 19).mirror(false).addBox(-1F, 0.35F, -1.09F, 2.01F, 2.79F, 2.18F)
                        .texOffs(163, 32).mirror(false).addBox(-0.83F, 2.44F, -0.92F, 1.66F, 2.79F, 1.83F),
                PartPose.offsetAndRotation(4.01F, -4.8F, 0F, 0F, 0F, -0.06F));
        p_left_arm.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(210, 49).mirror(false).addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 1.4F, 0F, 0.08F, 0F, 0.14F));
        p_left_arm.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(223, 49).mirror(false).addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.08F, 0F, 0.14F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(172, 32).mirror(false).addBox(-0.87F, 0F, -0.96F, 1.75F, 2.62F, 1.92F)
                        .texOffs(181, 32).mirror(false).addBox(-0.65F, 1.92F, -0.7F, 1.31F, 2.62F, 1.4F)
                        .texOffs(165, 0).mirror(false).addBox(-0.92F, 0.44F, -1F, 1.83F, 3.14F, 2.01F)
                        .texOffs(190, 32).mirror(false).addBox(-0.79F, 0.35F, -1.31F, 1.57F, 3.32F, 0.52F)
                        .texOffs(236, 49).mirror(false).addBox(-0.1F, 0.87F, -1.44F, 0.21F, 2.09F, 0.26F)
                        .texOffs(241, 49).mirror(false).addBox(-1.05F, 0.79F, -1.13F, 2.18F, 0.35F, 2.27F)
                        .texOffs(0, 54).mirror(false).addBox(-1.05F, 2.62F, -1.13F, 2.18F, 0.35F, 2.27F),
                PartPose.offsetAndRotation(0F, 4.89F, 0F, -0.12F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(198, 19).mirror(false).addBox(0.7F, 0.17F, -0.87F, 0.61F, 3.66F, 1.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(197, 32).mirror(false).addBox(-0.75F, 0F, -0.66F, 1.49F, 2.09F, 1.41F)
                        .texOffs(211, 71).mirror(false).addBox(-0.83F, 0.13F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(218, 71).mirror(false).addBox(-0.83F, 0.62F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(225, 71).mirror(false).addBox(-0.83F, 1.12F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(232, 71).mirror(false).addBox(-0.83F, 1.61F, -1.03F, 1.66F, 0.42F, 0.56F),
                PartPose.offsetAndRotation(0F, 4.36F, 0F, 0F, 0F, 0F));
        p_left_hand.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(14, 63).mirror(false).addBox(-0.22F, 0F, -0.7F, 0.43F, 0.63F, 1.03F),
                PartPose.offsetAndRotation(-0.7F, 0.42F, -0.5F, 0.5F, 0F, 0F));
        PartDefinition p_bow = p_left_hand.addOrReplaceChild("bow", CubeListBuilder.create()
                        .texOffs(13, 54).mirror(false).addBox(-0.44F, -1.13F, -0.44F, 0.87F, 2.27F, 0.87F)
                        .texOffs(21, 63).mirror(false).addBox(-0.52F, -0.79F, -0.52F, 1.05F, 0.31F, 1.05F)
                        .texOffs(30, 63).mirror(false).addBox(-0.52F, 0F, -0.52F, 1.05F, 0.31F, 1.05F)
                        .texOffs(39, 63).mirror(false).addBox(-0.52F, 0.7F, -0.52F, 1.05F, 0.31F, 1.05F)
                        .texOffs(0, 0).mirror(false).addBox(-0.07F, -8.29F, 1.4F, 0.14F, 16.58F, 0.14F),
                PartPose.offsetAndRotation(0F, 1.22F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_bow_upper = p_bow.addOrReplaceChild("bow_upper", CubeListBuilder.create()
                        .texOffs(206, 32).mirror(false).addBox(-0.44F, -3.14F, -0.44F, 0.87F, 3.14F, 0.87F)
                        .texOffs(211, 32).mirror(false).addBox(-0.33F, -6.11F, -0.33F, 0.66F, 3.32F, 0.66F)
                        .texOffs(239, 71).mirror(false).addBox(-0.52F, -1.35F, -0.61F, 1.05F, 0.61F, 0.7F)
                        .texOffs(246, 71).mirror(false).addBox(-0.52F, -3.27F, -0.61F, 1.05F, 0.61F, 0.7F)
                        .texOffs(0, 74).mirror(false).addBox(-0.52F, -5.02F, -0.61F, 1.05F, 0.61F, 0.7F),
                PartPose.offsetAndRotation(0F, -0.87F, 0F, -0.18F, 0F, 0F));
        p_bow_upper.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(7, 74).mirror(false).addBox(-0.22F, -0.76F, -0.22F, 0.44F, 0.81F, 0.44F)
                        .texOffs(12, 74).mirror(false).addBox(-0.16F, -1.05F, -0.16F, 0.31F, 0.37F, 0.31F)
                        .texOffs(17, 74).mirror(false).addBox(-0.08F, -1.22F, -0.08F, 0.16F, 0.24F, 0.16F),
                PartPose.offsetAndRotation(0F, -2.97F, -0.44F, 1.07F, 0F, 0F));
        p_bow_upper.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(48, 63).mirror(false).addBox(-0.17F, -0.79F, -0.35F, 0.35F, 1.57F, 0.44F),
                PartPose.offsetAndRotation(0F, -4.01F, -0.44F, -0.5F, 0F, 0F));
        PartDefinition p_bow_upper_tip = p_bow_upper.addOrReplaceChild("bow_upper_tip", CubeListBuilder.create()
                        .texOffs(18, 54).mirror(false).addBox(-0.26F, -2.09F, -0.26F, 0.52F, 2.09F, 0.52F),
                PartPose.offsetAndRotation(0F, -5.93F, 0F, 0.6F, 0F, 0F));
        p_bow_upper_tip.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(53, 63).mirror(false).addBox(-0.35F, -1.08F, -0.35F, 0.7F, 1.15F, 0.7F)
                        .texOffs(22, 74).mirror(false).addBox(-0.25F, -1.5F, -0.25F, 0.5F, 0.52F, 0.5F)
                        .texOffs(27, 74).mirror(false).addBox(-0.13F, -1.75F, -0.13F, 0.25F, 0.35F, 0.25F),
                PartPose.offsetAndRotation(0F, -1.75F, 0F, 0F, 0F, 0F));
        PartDefinition p_bow_lower = p_bow.addOrReplaceChild("bow_lower", CubeListBuilder.create()
                        .texOffs(216, 32).mirror(false).addBox(-0.44F, 0F, -0.44F, 0.87F, 3.14F, 0.87F)
                        .texOffs(221, 32).mirror(false).addBox(-0.33F, 2.79F, -0.33F, 0.66F, 3.32F, 0.66F)
                        .texOffs(32, 74).mirror(false).addBox(-0.52F, 0.74F, -0.61F, 1.05F, 0.61F, 0.7F)
                        .texOffs(39, 74).mirror(false).addBox(-0.52F, 2.66F, -0.61F, 1.05F, 0.61F, 0.7F)
                        .texOffs(46, 74).mirror(false).addBox(-0.52F, 4.41F, -0.61F, 1.05F, 0.61F, 0.7F),
                PartPose.offsetAndRotation(0F, 0.87F, 0F, 0.18F, 0F, 0F));
        p_bow_lower.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(53, 74).mirror(false).addBox(-0.22F, -0.76F, -0.22F, 0.44F, 0.81F, 0.44F)
                        .texOffs(58, 74).mirror(false).addBox(-0.16F, -1.05F, -0.16F, 0.31F, 0.37F, 0.31F)
                        .texOffs(63, 74).mirror(false).addBox(-0.08F, -1.22F, -0.08F, 0.16F, 0.24F, 0.16F),
                PartPose.offsetAndRotation(0F, 2.97F, -0.44F, 2.07F, 0F, 0F));
        p_bow_lower.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(58, 63).mirror(false).addBox(-0.17F, -0.79F, -0.35F, 0.35F, 1.57F, 0.44F),
                PartPose.offsetAndRotation(0F, 4.01F, -0.44F, 0.5F, 0F, 0F));
        PartDefinition p_bow_lower_tip = p_bow_lower.addOrReplaceChild("bow_lower_tip", CubeListBuilder.create()
                        .texOffs(23, 54).mirror(false).addBox(-0.26F, 0F, -0.26F, 0.52F, 2.09F, 0.52F),
                PartPose.offsetAndRotation(0F, 5.93F, 0F, -0.6F, 0F, 0F));
        p_bow_lower_tip.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(63, 63).mirror(false).addBox(-0.35F, -1.08F, -0.35F, 0.7F, 1.15F, 0.7F)
                        .texOffs(68, 74).mirror(false).addBox(-0.25F, -1.5F, -0.25F, 0.5F, 0.52F, 0.5F)
                        .texOffs(73, 74).mirror(false).addBox(-0.13F, -1.75F, -0.13F, 0.25F, 0.35F, 0.25F),
                PartPose.offsetAndRotation(0F, 1.75F, 0F, 3.142F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(226, 32).mirror().addBox(-1.09F, -1.05F, -1.22F, 2.18F, 1.75F, 2.44F)
                        .texOffs(205, 19).mirror().addBox(-1F, 0.35F, -1.09F, 2.01F, 2.79F, 2.18F)
                        .texOffs(239, 32).mirror().addBox(-0.83F, 2.44F, -0.92F, 1.66F, 2.79F, 1.83F),
                PartPose.offsetAndRotation(-4.01F, -4.8F, 0F, 0F, 0F, 0.06F));
        p_right_arm.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(28, 54).mirror().addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 1.4F, 0F, 0.08F, 0F, -0.14F));
        p_right_arm.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(41, 54).mirror().addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.08F, 0F, -0.14F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(248, 32).mirror().addBox(-0.87F, 0F, -0.96F, 1.75F, 2.62F, 1.92F)
                        .texOffs(0, 38).mirror().addBox(-0.65F, 1.92F, -0.7F, 1.31F, 2.62F, 1.4F)
                        .texOffs(176, 0).mirror().addBox(-0.92F, 0.44F, -1F, 1.83F, 3.14F, 2.01F)
                        .texOffs(9, 38).mirror().addBox(-0.79F, 0.35F, -1.31F, 1.57F, 3.32F, 0.52F)
                        .texOffs(54, 54).mirror().addBox(-0.1F, 0.87F, -1.44F, 0.21F, 2.09F, 0.26F)
                        .texOffs(59, 54).mirror().addBox(-1.05F, 0.79F, -1.13F, 2.18F, 0.35F, 2.27F)
                        .texOffs(72, 54).mirror().addBox(-1.05F, 2.62F, -1.13F, 2.18F, 0.35F, 2.27F),
                PartPose.offsetAndRotation(0F, 4.89F, 0F, -0.12F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(218, 19).mirror().addBox(-1.31F, 0.17F, -0.87F, 0.61F, 3.66F, 1.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(85, 54).mirror().addBox(-0.5F, 0F, -0.82F, 1.01F, 1.13F, 1.65F)
                        .texOffs(94, 54).mirror().addBox(-0.87F, 0.09F, -0.96F, 1.75F, 1.22F, 1.92F)
                        .texOffs(103, 54).mirror().addBox(-0.92F, 0F, -1F, 1.83F, 0.35F, 2.01F),
                PartPose.offsetAndRotation(0F, 4.36F, 0F, 0F, 0F, 0F));
        PartDefinition p_d138 = p_right_hand.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(78, 74).mirror().addBox(-0.17F, 0F, -0.17F, 0.35F, 0.85F, 0.35F),
                PartPose.offsetAndRotation(-0.09F, 1.05F, -0.62F, -0.15F, 0F, -0.138F));
        p_d138.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(83, 74).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.77F, 0.3F)
                        .texOffs(88, 74).mirror().addBox(-0.09F, 0.71F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.77F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_d140 = p_right_hand.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(93, 74).mirror().addBox(-0.17F, 0F, -0.17F, 0.35F, 0.99F, 0.35F),
                PartPose.offsetAndRotation(-0.09F, 1.05F, -0.21F, -0.05F, 0F, -0.138F));
        p_d140.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(98, 74).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.9F, 0.3F)
                        .texOffs(103, 74).mirror().addBox(-0.09F, 0.83F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.9F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_d142 = p_right_hand.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(108, 74).mirror().addBox(-0.17F, 0F, -0.17F, 0.35F, 0.99F, 0.35F),
                PartPose.offsetAndRotation(-0.09F, 1.05F, 0.21F, 0.05F, 0F, -0.138F));
        p_d142.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(113, 74).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.9F, 0.3F)
                        .texOffs(118, 74).mirror().addBox(-0.09F, 0.83F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.9F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_d144 = p_right_hand.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(123, 74).mirror().addBox(-0.17F, 0F, -0.17F, 0.35F, 0.85F, 0.35F),
                PartPose.offsetAndRotation(-0.09F, 1.05F, 0.62F, 0.15F, 0F, -0.138F));
        p_d144.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(128, 74).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.77F, 0.3F)
                        .texOffs(133, 74).mirror().addBox(-0.09F, 0.71F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.77F, 0F, 0F, 0F, -0.25F));
        p_right_hand.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(68, 63).mirror().addBox(-0.19F, 0F, -0.19F, 0.37F, 1.19F, 0.37F)
                        .texOffs(138, 74).mirror().addBox(-0.1F, 1.11F, -0.1F, 0.21F, 0.35F, 0.21F),
                PartPose.offsetAndRotation(0.16F, 0.4F, -0.65F, -0.55F, 0F, -0.15F));
        PartDefinition p_d147 = p_chest.addOrReplaceChild("d147", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.76F, -2.09F, 0F, 0F, 0F));
        p_d147.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(73, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.46F, 0.39F)
                        .texOffs(143, 74).mirror(false).addBox(-0.91F, 1.42F, -0.26F, 1.82F, 0.67F, 0.51F)
                        .texOffs(150, 74).mirror(false).addBox(-0.75F, 2F, -0.16F, 0.53F, 0.18F, 0.31F)
                        .texOffs(155, 74).mirror(false).addBox(0.08F, 2F, -0.16F, 0.53F, 0.33F, 0.31F),
                PartPose.offsetAndRotation(-2.49F, 0F, -0.15F, -0.25F, 0F, 0F));
        p_d147.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(80, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.56F, 0.39F)
                        .texOffs(160, 74).mirror(false).addBox(-0.91F, 1.51F, -0.26F, 1.82F, 0.71F, 0.51F)
                        .texOffs(167, 74).mirror(false).addBox(-0.75F, 2.14F, -0.16F, 0.53F, 0.29F, 0.31F)
                        .texOffs(172, 74).mirror(false).addBox(0.08F, 2.14F, -0.16F, 0.53F, 0.25F, 0.31F),
                PartPose.offsetAndRotation(-0.83F, 0F, 0.15F, -0.25F, 0F, 0F));
        p_d147.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(87, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.56F, 0.39F)
                        .texOffs(177, 74).mirror(false).addBox(-0.91F, 1.52F, -0.26F, 1.82F, 0.72F, 0.51F)
                        .texOffs(184, 74).mirror(false).addBox(-0.75F, 2.15F, -0.16F, 0.53F, 0.29F, 0.31F)
                        .texOffs(189, 74).mirror(false).addBox(0.08F, 2.15F, -0.16F, 0.53F, 0.15F, 0.31F),
                PartPose.offsetAndRotation(0.83F, 0F, -0.15F, -0.25F, 0F, 0F));
        p_d147.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(94, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.42F, 0.39F)
                        .texOffs(194, 74).mirror(false).addBox(-0.91F, 1.38F, -0.26F, 1.82F, 0.65F, 0.51F)
                        .texOffs(201, 74).mirror(false).addBox(-0.75F, 1.94F, -0.16F, 0.53F, 0.16F, 0.31F)
                        .texOffs(206, 74).mirror(false).addBox(0.08F, 1.94F, -0.16F, 0.53F, 0.17F, 0.31F),
                PartPose.offsetAndRotation(2.49F, 0F, 0.15F, -0.25F, 0F, 0F));
        PartDefinition p_d152 = p_chest.addOrReplaceChild("d152", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.76F, 2.09F, 0F, 3.142F, 0F));
        p_d152.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(101, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.33F, 0.39F)
                        .texOffs(211, 74).mirror(false).addBox(-0.91F, 1.3F, -0.26F, 1.82F, 0.61F, 0.51F)
                        .texOffs(218, 74).mirror(false).addBox(-0.75F, 1.82F, -0.16F, 0.53F, 0.26F, 0.31F)
                        .texOffs(223, 74).mirror(false).addBox(0.08F, 1.82F, -0.16F, 0.53F, 0.35F, 0.31F),
                PartPose.offsetAndRotation(-2.49F, 0F, -0.15F, -0.25F, 0F, 0F));
        p_d152.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(108, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.56F, 0.39F)
                        .texOffs(228, 74).mirror(false).addBox(-0.91F, 1.52F, -0.26F, 1.82F, 0.71F, 0.51F)
                        .texOffs(235, 74).mirror(false).addBox(-0.75F, 2.14F, -0.16F, 0.53F, 0.34F, 0.31F)
                        .texOffs(240, 74).mirror(false).addBox(0.08F, 2.14F, -0.16F, 0.53F, 0.25F, 0.31F),
                PartPose.offsetAndRotation(-0.83F, 0F, 0.15F, -0.25F, 0F, 0F));
        p_d152.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(115, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.35F, 0.39F)
                        .texOffs(245, 74).mirror(false).addBox(-0.91F, 1.31F, -0.26F, 1.82F, 0.62F, 0.51F)
                        .texOffs(252, 74).mirror(false).addBox(-0.75F, 1.84F, -0.16F, 0.53F, 0.19F, 0.31F)
                        .texOffs(0, 77).mirror(false).addBox(0.08F, 1.84F, -0.16F, 0.53F, 0.24F, 0.31F),
                PartPose.offsetAndRotation(0.83F, 0F, -0.15F, -0.25F, 0F, 0F));
        p_d152.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(122, 63).mirror(false).addBox(-0.91F, 0F, -0.2F, 1.82F, 1.48F, 0.39F)
                        .texOffs(5, 77).mirror(false).addBox(-0.91F, 1.44F, -0.26F, 1.82F, 0.68F, 0.51F)
                        .texOffs(12, 77).mirror(false).addBox(-0.75F, 2.03F, -0.16F, 0.53F, 0.24F, 0.31F)
                        .texOffs(17, 77).mirror(false).addBox(0.08F, 2.03F, -0.16F, 0.53F, 0.35F, 0.31F),
                PartPose.offsetAndRotation(2.49F, 0F, 0.15F, -0.25F, 0F, 0F));
        PartDefinition p_d157 = p_chest.addOrReplaceChild("d157", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.32F, -5.76F, 0F, 0F, 1.571F, 0F));
        p_d157.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(129, 63).mirror(false).addBox(-0.77F, 0F, -0.2F, 1.54F, 1.21F, 0.39F)
                        .texOffs(22, 77).mirror(false).addBox(-0.77F, 1.17F, -0.26F, 1.54F, 0.55F, 0.51F)
                        .texOffs(29, 77).mirror(false).addBox(-0.63F, 1.64F, -0.16F, 0.45F, 0.18F, 0.31F)
                        .texOffs(34, 77).mirror(false).addBox(0.07F, 1.64F, -0.16F, 0.45F, 0.15F, 0.31F),
                PartPose.offsetAndRotation(-1.4F, 0F, -0.15F, -0.25F, 0F, 0F));
        p_d157.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(136, 63).mirror(false).addBox(-0.77F, 0F, -0.2F, 1.54F, 1.19F, 0.39F)
                        .texOffs(39, 77).mirror(false).addBox(-0.77F, 1.16F, -0.26F, 1.54F, 0.54F, 0.51F)
                        .texOffs(46, 77).mirror(false).addBox(-0.63F, 1.61F, -0.16F, 0.45F, 0.19F, 0.31F)
                        .texOffs(51, 77).mirror(false).addBox(0.07F, 1.61F, -0.16F, 0.45F, 0.18F, 0.31F),
                PartPose.offsetAndRotation(0F, 0F, 0.15F, -0.25F, 0F, 0F));
        p_d157.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(143, 63).mirror(false).addBox(-0.77F, 0F, -0.2F, 1.54F, 1.33F, 0.39F)
                        .texOffs(56, 77).mirror(false).addBox(-0.77F, 1.29F, -0.26F, 1.54F, 0.61F, 0.51F)
                        .texOffs(63, 77).mirror(false).addBox(-0.63F, 1.81F, -0.16F, 0.45F, 0.24F, 0.31F)
                        .texOffs(68, 77).mirror(false).addBox(0.07F, 1.81F, -0.16F, 0.45F, 0.39F, 0.31F),
                PartPose.offsetAndRotation(1.4F, 0F, -0.15F, -0.25F, 0F, 0F));
        PartDefinition p_d161 = p_chest.addOrReplaceChild("d161", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.32F, -5.76F, 0F, 0F, -1.571F, 0F));
        p_d161.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(150, 63).mirror(false).addBox(-0.77F, 0F, -0.2F, 1.54F, 1.5F, 0.39F)
                        .texOffs(73, 77).mirror(false).addBox(-0.77F, 1.46F, -0.26F, 1.54F, 0.68F, 0.51F)
                        .texOffs(80, 77).mirror(false).addBox(-0.63F, 2.05F, -0.16F, 0.45F, 0.41F, 0.31F)
                        .texOffs(85, 77).mirror(false).addBox(0.07F, 2.05F, -0.16F, 0.45F, 0.18F, 0.31F),
                PartPose.offsetAndRotation(-1.4F, 0F, -0.15F, -0.25F, 0F, 0F));
        p_d161.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(157, 63).mirror(false).addBox(-0.77F, 0F, -0.2F, 1.54F, 1.31F, 0.39F)
                        .texOffs(90, 77).mirror(false).addBox(-0.77F, 1.27F, -0.26F, 1.54F, 0.6F, 0.51F)
                        .texOffs(97, 77).mirror(false).addBox(-0.63F, 1.78F, -0.16F, 0.45F, 0.17F, 0.31F)
                        .texOffs(102, 77).mirror(false).addBox(0.07F, 1.78F, -0.16F, 0.45F, 0.21F, 0.31F),
                PartPose.offsetAndRotation(0F, 0F, 0.15F, -0.25F, 0F, 0F));
        p_d161.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(164, 63).mirror(false).addBox(-0.77F, 0F, -0.2F, 1.54F, 1.19F, 0.39F)
                        .texOffs(107, 77).mirror(false).addBox(-0.77F, 1.16F, -0.26F, 1.54F, 0.54F, 0.51F)
                        .texOffs(114, 77).mirror(false).addBox(-0.63F, 1.61F, -0.16F, 0.45F, 0.2F, 0.31F)
                        .texOffs(119, 77).mirror(false).addBox(0.07F, 1.61F, -0.16F, 0.45F, 0.32F, 0.31F),
                PartPose.offsetAndRotation(1.4F, 0F, -0.15F, -0.25F, 0F, 0F));
        PartDefinition p_quiver = p_chest.addOrReplaceChild("quiver", CubeListBuilder.create()
                        .texOffs(49, 0).mirror(false).addBox(-0.87F, -2.62F, -0.7F, 1.75F, 6.98F, 1.57F)
                        .texOffs(171, 63).mirror(false).addBox(-1F, -2.79F, -0.83F, 2.01F, 0.61F, 1.83F)
                        .texOffs(182, 63).mirror(false).addBox(-1F, 0.17F, -0.83F, 2.01F, 0.61F, 1.83F)
                        .texOffs(193, 63).mirror(false).addBox(-1F, 3.84F, -0.83F, 2.01F, 0.61F, 1.83F)
                        .texOffs(187, 0).mirror(false).addBox(-0.79F, -1.92F, 0.52F, 1.57F, 5.41F, 0.44F),
                PartPose.offsetAndRotation(1.4F, -3.49F, 2.44F, 0.2F, 0F, -0.45F));
        p_quiver.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(194, 0).mirror(false).addBox(-0.74F, -2.09F, 0.74F, 0.68F, 5.67F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_quiver.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(199, 0).mirror(false).addBox(0.04F, -1.78F, 0.74F, 0.68F, 5.25F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_quiver.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(16, 38).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 3.25F, 0.22F),
                PartPose.offsetAndRotation(0.19F, -0.84F, 1.05F, 0F, 0F, 0.3F));
        PartDefinition p_d168 = p_quiver.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(114, 54).mirror(false).addBox(-0.1F, -2.09F, -0.1F, 0.21F, 2.27F, 0.21F),
                PartPose.offsetAndRotation(-0.57F, -2.62F, -0.31F, 0F, 0F, -0.06F));
        p_d168.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(204, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 0F, 0F));
        p_d168.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(209, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 1.57F, 0F));
        PartDefinition p_d171 = p_quiver.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(119, 54).mirror(false).addBox(-0.1F, -2.53F, -0.1F, 0.21F, 2.27F, 0.21F),
                PartPose.offsetAndRotation(0F, -2.62F, -0.31F, 0F, 0F, 0F));
        p_d171.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(214, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.83F, 0F, 0F, 0F, 0F));
        p_d171.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(219, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.83F, 0F, 0F, 1.57F, 0F));
        PartDefinition p_d174 = p_quiver.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(124, 54).mirror(false).addBox(-0.1F, -2.09F, -0.1F, 0.21F, 2.27F, 0.21F),
                PartPose.offsetAndRotation(0.57F, -2.62F, -0.31F, 0F, 0F, 0.06F));
        p_d174.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(224, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 0F, 0F));
        p_d174.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(229, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 1.57F, 0F));
        PartDefinition p_d177 = p_quiver.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(129, 54).mirror(false).addBox(-0.1F, -2.53F, -0.1F, 0.21F, 2.27F, 0.21F),
                PartPose.offsetAndRotation(-0.57F, -2.62F, 0.31F, 0.05F, 0F, -0.06F));
        p_d177.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(234, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.83F, 0F, 0F, 0F, 0F));
        p_d177.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(239, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.83F, 0F, 0F, 1.57F, 0F));
        PartDefinition p_d180 = p_quiver.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(134, 54).mirror(false).addBox(-0.1F, -2.09F, -0.1F, 0.21F, 2.27F, 0.21F),
                PartPose.offsetAndRotation(0F, -2.62F, 0.31F, 0.05F, 0F, 0F));
        p_d180.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(244, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 0F, 0F));
        p_d180.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(249, 63).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 1.57F, 0F));
        PartDefinition p_d183 = p_quiver.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(139, 54).mirror(false).addBox(-0.1F, -2.53F, -0.1F, 0.21F, 2.27F, 0.21F),
                PartPose.offsetAndRotation(0.57F, -2.62F, 0.31F, 0.05F, 0F, 0.06F));
        p_d183.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(0, 67).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.83F, 0F, 0F, 0F, 0F));
        p_d183.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(5, 67).mirror(false).addBox(-0.39F, -0.79F, -0.05F, 0.79F, 1.13F, 0.1F),
                PartPose.offsetAndRotation(0F, -1.83F, 0F, 0F, 1.57F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END dusk_archer
    }

    public static LayerDefinition createHexweaverLayer() {
        // GENERATED-START hexweaver (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(100, 0).mirror(false).addBox(-2.87F, -1.34F, -1.7F, 5.73F, 2.96F, 3.4F)
                        .texOffs(70, 18).mirror(false).addBox(-3.13F, -1.61F, -1.93F, 6.27F, 0.99F, 3.85F)
                        .texOffs(235, 48).mirror(false).addBox(-0.74F, -1.79F, -2.24F, 1.48F, 1.34F, 0.45F)
                        .texOffs(7, 61).mirror(false).addBox(-0.34F, -1.48F, -2.37F, 0.69F, 0.72F, 0.27F)
                        .texOffs(12, 61).mirror(false).addBox(-2.44F, -1.27F, -2.06F, 0.36F, 0.36F, 0.27F)
                        .texOffs(17, 61).mirror(false).addBox(-1.56F, -1.27F, -2.06F, 0.36F, 0.36F, 0.27F)
                        .texOffs(22, 61).mirror(false).addBox(1.33F, -1.27F, -2.06F, 0.36F, 0.36F, 0.27F)
                        .texOffs(27, 61).mirror(false).addBox(2.2F, -1.27F, -2.06F, 0.36F, 0.36F, 0.27F)
                        .texOffs(32, 61).mirror(false).addBox(-0.45F, -1.57F, -2.55F, 0.9F, 0.9F, 0.36F)
                        .texOffs(242, 48).mirror(false).addBox(1.97F, -0.36F, -2.6F, 1.34F, 1.7F, 0.9F)
                        .texOffs(37, 61).mirror(false).addBox(2.42F, 0.18F, -2.73F, 0.45F, 0.45F, 0.27F),
                PartPose.offsetAndRotation(0F, 11.28F, 0F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(210, 0).mirror(false).addBox(-3.22F, -0.27F, -2.06F, 6.45F, 0.54F, 4.12F),
                PartPose.offsetAndRotation(0F, -0.9F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(121, 0).mirror(false).addBox(-1.39F, -0.45F, -1.48F, 2.78F, 3.4F, 2.96F)
                        .texOffs(134, 0).mirror(false).addBox(-1.07F, 2.24F, -1.21F, 2.15F, 3.4F, 2.42F),
                PartPose.offsetAndRotation(1.61F, 1.25F, 0F, -0.04F, 0F, -0.03F));
        p_left_thigh.addOrReplaceChild("d1", CubeListBuilder.create()
                        .texOffs(93, 18).mirror(false).addBox(-1.43F, -0.22F, -1.52F, 2.87F, 0.45F, 3.04F),
                PartPose.offsetAndRotation(0F, 2.33F, 0F, 0.06F, 0F, 0.1F));
        p_left_thigh.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(108, 18).mirror(false).addBox(-1.43F, -0.22F, -1.52F, 2.87F, 0.45F, 3.04F),
                PartPose.offsetAndRotation(0F, 3.49F, 0F, 0.06F, 0F, 0.1F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(235, 0).mirror(false).addBox(-1.16F, 0F, -1.25F, 2.33F, 2.87F, 2.51F)
                        .texOffs(123, 18).mirror(false).addBox(-0.9F, 2.15F, -0.99F, 1.79F, 2.87F, 1.97F)
                        .texOffs(132, 18).mirror(false).addBox(-1.3F, 0.54F, -1.57F, 2.6F, 3.76F, 0.72F)
                        .texOffs(77, 37).mirror(false).addBox(-1.34F, 1.25F, -1.34F, 2.69F, 0.45F, 2.78F)
                        .texOffs(90, 37).mirror(false).addBox(-1.34F, 3.04F, -1.34F, 2.69F, 0.45F, 2.78F),
                PartPose.offsetAndRotation(0F, 5.55F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(248, 0).mirror(false).addBox(-1.25F, 0.36F, -1.88F, 0.76F, 4.03F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(141, 18).mirror(false).addBox(-0.39F, 0.68F, -1.88F, 0.76F, 3.6F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(146, 18).mirror(false).addBox(0.48F, 0.52F, -1.88F, 0.76F, 3.81F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d6", CubeListBuilder.create()
                        .texOffs(103, 37).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.26F, 0.22F),
                PartPose.offsetAndRotation(0.31F, 1.29F, -1.94F, 0F, 0F, 0.3F));
        p_left_shin.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(0, 53).mirror(false).addBox(-1.07F, -1.07F, -0.54F, 2.15F, 1.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.43F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(9, 53).mirror(false).addBox(-0.36F, -1F, -0.36F, 0.72F, 1.06F, 0.72F)
                        .texOffs(42, 61).mirror(false).addBox(-0.26F, -1.39F, -0.26F, 0.52F, 0.48F, 0.52F)
                        .texOffs(47, 61).mirror(false).addBox(-0.13F, -1.61F, -0.13F, 0.26F, 0.32F, 0.26F),
                PartPose.offsetAndRotation(0F, -0.54F, -1.79F, 0.5F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(151, 18).mirror(false).addBox(-1.11F, -0.45F, -1.11F, 2.22F, 1.7F, 2.3F)
                        .texOffs(108, 37).mirror(false).addBox(-1.28F, -0.63F, -1.28F, 2.56F, 0.72F, 2.61F)
                        .texOffs(164, 18).mirror(false).addBox(-1.21F, 0.4F, -2.11F, 2.42F, 0.85F, 3.4F)
                        .texOffs(52, 61).mirror(false).addBox(-1.02F, 0.54F, -2.65F, 2.03F, 0.68F, 0.82F)
                        .texOffs(179, 18).mirror(false).addBox(-1.28F, 0.85F, -2.38F, 2.56F, 0.4F, 3.74F)
                        .texOffs(61, 61).mirror(false).addBox(-0.72F, 0.45F, -3.13F, 1.43F, 0.81F, 0.9F),
                PartPose.offsetAndRotation(0F, 4.66F, 0F, -0.04F, 0F, 0F));
        p_left_foot.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(14, 53).mirror(false).addBox(-0.36F, -0.18F, -0.9F, 0.72F, 0.54F, 1.07F),
                PartPose.offsetAndRotation(0F, 0.54F, -3.04F, -0.5F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(147, 0).mirror().addBox(-1.39F, -0.45F, -1.48F, 2.78F, 3.4F, 2.96F)
                        .texOffs(160, 0).mirror().addBox(-1.07F, 2.24F, -1.21F, 2.15F, 3.4F, 2.42F),
                PartPose.offsetAndRotation(-1.61F, 1.25F, 0F, -0.04F, 0F, 0.03F));
        p_right_thigh.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(194, 18).mirror().addBox(-1.43F, -0.22F, -1.52F, 2.87F, 0.45F, 3.04F),
                PartPose.offsetAndRotation(0F, 2.33F, 0F, 0.06F, 0F, -0.1F));
        p_right_thigh.addOrReplaceChild("d11", CubeListBuilder.create()
                        .texOffs(209, 18).mirror().addBox(-1.43F, -0.22F, -1.52F, 2.87F, 0.45F, 3.04F),
                PartPose.offsetAndRotation(0F, 3.49F, 0F, 0.06F, 0F, -0.1F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(0, 11).mirror().addBox(-1.16F, 0F, -1.25F, 2.33F, 2.87F, 2.51F)
                        .texOffs(224, 18).mirror().addBox(-0.9F, 2.15F, -0.99F, 1.79F, 2.87F, 1.97F)
                        .texOffs(233, 18).mirror().addBox(-1.3F, 0.54F, -1.57F, 2.6F, 3.76F, 0.72F)
                        .texOffs(121, 37).mirror().addBox(-1.34F, 1.25F, -1.34F, 2.69F, 0.45F, 2.78F)
                        .texOffs(134, 37).mirror().addBox(-1.34F, 3.04F, -1.34F, 2.69F, 0.45F, 2.78F),
                PartPose.offsetAndRotation(0F, 5.55F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(13, 11).mirror().addBox(0.5F, 0.36F, -1.88F, 0.76F, 4.03F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(242, 18).mirror().addBox(-0.37F, 0.68F, -1.88F, 0.76F, 3.6F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d14", CubeListBuilder.create()
                        .texOffs(247, 18).mirror().addBox(-1.24F, 0.52F, -1.88F, 0.76F, 3.81F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(147, 37).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.26F, 0.22F),
                PartPose.offsetAndRotation(-0.31F, 1.29F, -1.94F, 0F, 0F, -0.3F));
        p_right_shin.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(21, 53).mirror().addBox(-1.07F, -1.07F, -0.54F, 2.15F, 1.7F, 0.9F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.43F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(30, 53).mirror(false).addBox(-0.36F, -1F, -0.36F, 0.72F, 1.06F, 0.72F)
                        .texOffs(68, 61).mirror(false).addBox(-0.26F, -1.39F, -0.26F, 0.52F, 0.48F, 0.52F)
                        .texOffs(73, 61).mirror(false).addBox(-0.13F, -1.61F, -0.13F, 0.26F, 0.32F, 0.26F),
                PartPose.offsetAndRotation(0F, -0.54F, -1.79F, 0.5F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(0, 25).mirror().addBox(-1.11F, -0.45F, -1.11F, 2.22F, 1.7F, 2.3F)
                        .texOffs(152, 37).mirror().addBox(-1.28F, -0.63F, -1.28F, 2.56F, 0.72F, 2.61F)
                        .texOffs(13, 25).mirror().addBox(-1.21F, 0.4F, -2.11F, 2.42F, 0.85F, 3.4F)
                        .texOffs(78, 61).mirror().addBox(-1.02F, 0.54F, -2.65F, 2.03F, 0.68F, 0.82F)
                        .texOffs(28, 25).mirror().addBox(-1.28F, 0.85F, -2.38F, 2.56F, 0.4F, 3.74F)
                        .texOffs(87, 61).mirror().addBox(-0.72F, 0.45F, -3.13F, 1.43F, 0.81F, 0.9F),
                PartPose.offsetAndRotation(0F, 4.66F, 0F, -0.04F, 0F, 0F));
        p_right_foot.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(35, 53).mirror().addBox(-0.36F, -0.18F, -0.9F, 0.72F, 0.54F, 1.07F),
                PartPose.offsetAndRotation(0F, 0.54F, -3.04F, -0.5F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(23, 0).mirror(false).addBox(-2.6F, -4.48F, -1.52F, 5.19F, 4.66F, 3.04F)
                        .texOffs(43, 25).mirror(false).addBox(-2.73F, -3.76F, -1.7F, 5.46F, 0.72F, 3.4F)
                        .texOffs(64, 25).mirror(false).addBox(-2.73F, -2.51F, -1.7F, 5.46F, 0.72F, 3.4F)
                        .texOffs(85, 25).mirror(false).addBox(-2.73F, -1.25F, -1.7F, 5.46F, 0.72F, 3.4F),
                PartPose.offsetAndRotation(0F, -1.34F, 0F, 0.02F, 0F, 0F));
        p_torso.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(94, 61).mirror(false).addBox(-0.45F, -0.09F, -0.09F, 0.9F, 0.18F, 0.27F),
                PartPose.offsetAndRotation(0F, -3.4F, -1.79F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(99, 61).mirror(false).addBox(-0.45F, -0.09F, -0.09F, 0.9F, 0.18F, 0.27F),
                PartPose.offsetAndRotation(0F, -2.15F, -1.79F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(104, 61).mirror(false).addBox(-0.45F, -0.09F, -0.09F, 0.9F, 0.18F, 0.27F),
                PartPose.offsetAndRotation(0F, -0.9F, -1.79F, 0F, 0F, 0.6F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-3.22F, -5.73F, -1.79F, 6.45F, 5.82F, 3.58F)
                        .texOffs(106, 25).mirror(false).addBox(2.96F, -4.12F, -1.61F, 0.45F, 0.63F, 3.4F)
                        .texOffs(117, 25).mirror(false).addBox(2.87F, -2.15F, -1.61F, 0.45F, 0.63F, 3.4F)
                        .texOffs(128, 25).mirror().addBox(-3.4F, -4.12F, -1.61F, 0.45F, 0.63F, 3.4F)
                        .texOffs(139, 25).mirror().addBox(-3.31F, -2.15F, -1.61F, 0.45F, 0.63F, 3.4F),
                PartPose.offsetAndRotation(0F, -4.48F, 0F, 0F, 0F, 0F));
        PartDefinition p_d22 = p_chest.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(150, 25).mirror(false).addBox(0.18F, 0F, -0.54F, 3.13F, 3.04F, 0.9F),
                PartPose.offsetAndRotation(0F, -5.46F, -1.88F, 0.04F, -0.12F, 0F));
        p_d22.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(161, 25).mirror(false).addBox(0.22F, -0.18F, -0.85F, 0.94F, 3.31F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d22.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(165, 37).mirror(false).addBox(1.27F, 0.14F, -0.85F, 0.94F, 2.88F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d22.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(166, 25).mirror(false).addBox(2.31F, -0.02F, -0.85F, 0.94F, 3.1F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d22.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(42, 53).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.83F, 0.22F),
                PartPose.offsetAndRotation(2.12F, 0.61F, -0.91F, 0F, 0F, 0.3F));
        PartDefinition p_d27 = p_chest.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(170, 37).mirror(false).addBox(0.18F, 0F, -0.45F, 2.69F, 2.51F, 0.72F),
                PartPose.offsetAndRotation(0F, -2.69F, -1.79F, -0.05F, -0.1F, 0F));
        p_d27.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(179, 37).mirror(false).addBox(0.22F, -0.18F, -0.76F, 0.79F, 2.78F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d27.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(184, 37).mirror(false).addBox(1.12F, 0.14F, -0.76F, 0.79F, 2.35F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d27.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(189, 37).mirror(false).addBox(2.01F, -0.02F, -0.76F, 0.79F, 2.56F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d31 = p_chest.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(18, 11).mirror(false).addBox(0.18F, 0F, 0F, 2.96F, 4.3F, 0.63F),
                PartPose.offsetAndRotation(0F, -5.37F, 1.43F, 0F, 0.08F, 0F));
        p_d31.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(27, 11).mirror(false).addBox(0.22F, -0.18F, 0.4F, 0.88F, 4.57F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d31.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(32, 11).mirror(false).addBox(1.21F, 0.14F, 0.4F, 0.88F, 4.14F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d31.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(37, 11).mirror(false).addBox(2.19F, -0.02F, 0.4F, 0.88F, 4.35F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(42, 11).mirror(false).addBox(-1.25F, -0.81F, -1.52F, 2.51F, 1.16F, 3.13F),
                PartPose.offsetAndRotation(1.25F, -5.82F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d36 = p_chest.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(171, 25).mirror().addBox(-3.31F, 0F, -0.54F, 3.13F, 3.04F, 0.9F),
                PartPose.offsetAndRotation(0F, -5.46F, -1.88F, 0.04F, 0.12F, 0F));
        p_d36.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(182, 25).mirror().addBox(-1.16F, -0.18F, -0.85F, 0.94F, 3.31F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d36.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(194, 37).mirror().addBox(-2.21F, 0.14F, -0.85F, 0.94F, 2.88F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d36.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(187, 25).mirror().addBox(-3.25F, -0.02F, -0.85F, 0.94F, 3.1F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d36.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(47, 53).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.83F, 0.22F),
                PartPose.offsetAndRotation(-2.12F, 0.61F, -0.91F, 0F, 0F, -0.3F));
        PartDefinition p_d41 = p_chest.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(199, 37).mirror().addBox(-2.87F, 0F, -0.45F, 2.69F, 2.51F, 0.72F),
                PartPose.offsetAndRotation(0F, -2.69F, -1.79F, -0.05F, 0.1F, 0F));
        p_d41.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(208, 37).mirror().addBox(-1.01F, -0.18F, -0.76F, 0.79F, 2.78F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d41.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(213, 37).mirror().addBox(-1.91F, 0.14F, -0.76F, 0.79F, 2.35F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d41.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(218, 37).mirror().addBox(-2.8F, -0.02F, -0.76F, 0.79F, 2.56F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d45 = p_chest.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(57, 11).mirror().addBox(-3.13F, 0F, 0F, 2.96F, 4.3F, 0.63F),
                PartPose.offsetAndRotation(0F, -5.37F, 1.43F, 0F, -0.08F, 0F));
        p_d45.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(66, 11).mirror().addBox(-1.1F, -0.18F, 0.4F, 0.88F, 4.57F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d45.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(71, 11).mirror().addBox(-2.09F, 0.14F, 0.4F, 0.88F, 4.14F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d45.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(76, 11).mirror().addBox(-3.07F, -0.02F, 0.4F, 0.88F, 4.35F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(81, 11).mirror().addBox(-1.25F, -0.81F, -1.52F, 2.51F, 1.16F, 3.13F),
                PartPose.offsetAndRotation(-1.25F, -5.82F, 0F, 0F, 0F, -0.3F));
        p_chest.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(52, 53).mirror(false).addBox(-0.99F, -0.99F, -0.27F, 1.97F, 1.97F, 0.63F),
                PartPose.offsetAndRotation(0F, -3.76F, -2.69F, 0F, 0F, 0.78F));
        p_chest.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(59, 53).mirror(false).addBox(-0.63F, -0.63F, -0.36F, 1.25F, 1.25F, 0.72F),
                PartPose.offsetAndRotation(0F, -3.76F, -2.87F, 0F, 0F, 0.78F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(223, 37).mirror(false).addBox(-0.85F, -1.61F, -0.85F, 1.7F, 1.97F, 1.7F),
                PartPose.offsetAndRotation(0F, -5.82F, -0.18F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(44, 0).mirror(false).addBox(-2.06F, -5.01F, -2.15F, 4.12F, 3.94F, 4.3F)
                        .texOffs(96, 11).mirror(false).addBox(-1.61F, -1.43F, -2.15F, 3.22F, 1.07F, 3.04F)
                        .texOffs(66, 53).mirror(false).addBox(-0.9F, -0.54F, -2.42F, 1.79F, 0.81F, 1.43F)
                        .texOffs(109, 61).mirror(false).addBox(1.15F, -1.65F, -2.26F, 0.66F, 1F, 0.36F)
                        .texOffs(192, 25).mirror(false).addBox(1.48F, -1.3F, -2.06F, 0.7F, 1.3F, 2.15F)
                        .texOffs(114, 61).mirror().addBox(-1.81F, -1.65F, -2.26F, 0.66F, 1F, 0.36F)
                        .texOffs(201, 25).mirror().addBox(-2.18F, -1.3F, -2.06F, 0.7F, 1.3F, 2.15F)
                        .texOffs(119, 61).mirror(false).addBox(-0.91F, -0.94F, -2.46F, 1.81F, 0.4F, 0.45F)
                        .texOffs(126, 61).mirror(false).addBox(-0.78F, -0.58F, -2.35F, 1.57F, 0.31F, 0.36F)
                        .texOffs(133, 61).mirror(false).addBox(-0.7F, -0.32F, -2.44F, 1.4F, 0.36F, 0.45F)
                        .texOffs(140, 61).mirror(false).addBox(-0.66F, -0.35F, -2.46F, 1.32F, 0.5F, 0.72F)
                        .texOffs(173, 0).mirror(false).addBox(-2.06F, -4.66F, 1.43F, 4.12F, 4.12F, 1.07F),
                PartPose.offsetAndRotation(0F, -1.43F, 0F, 0F, 0F, 0F));
        PartDefinition p_d52 = p_head.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(75, 53).mirror(false).addBox(-0.87F, -0.56F, -0.22F, 1.75F, 1.21F, 0.9F)
                        .texOffs(147, 61).mirror(false).addBox(-0.51F, -0.25F, -0.54F, 1.03F, 0.49F, 0.54F),
                PartPose.offsetAndRotation(0.99F, -2.86F, -2.15F, 0F, -0.12F, -0.3F));
        p_d52.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(154, 61).mirror(false).addBox(-0.64F, 0F, -0.57F, 1.28F, 0.74F, 0.97F),
                PartPose.offsetAndRotation(0F, -0.37F, -0.27F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(82, 53).mirror(false).addBox(-1.14F, -0.67F, -0.85F, 2.28F, 0.9F, 1.7F)
                        .texOffs(93, 53).mirror(false).addBox(-0.6F, -1.12F, -0.36F, 1.39F, 0.63F, 1.34F),
                PartPose.offsetAndRotation(0.99F, -3.42F, -2.24F, 0.12F, -0.12F, -0.4F));
        p_head.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(102, 53).mirror(false).addBox(-0.62F, -0.36F, -0.4F, 1.24F, 0.81F, 1.07F),
                PartPose.offsetAndRotation(1.24F, -2.01F, -2.15F, 0.1F, -0.35F, 0.2F));
        PartDefinition p_d55 = p_head.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(111, 53).mirror().addBox(-0.87F, -0.56F, -0.22F, 1.75F, 1.21F, 0.9F)
                        .texOffs(161, 61).mirror().addBox(-0.51F, -0.25F, -0.54F, 1.03F, 0.49F, 0.54F),
                PartPose.offsetAndRotation(-0.99F, -2.86F, -2.15F, 0F, 0.12F, 0.3F));
        p_d55.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(168, 61).mirror(false).addBox(-0.64F, 0F, -0.57F, 1.28F, 0.74F, 0.97F),
                PartPose.offsetAndRotation(0F, -0.37F, -0.27F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(118, 53).mirror().addBox(-1.14F, -0.67F, -0.85F, 2.28F, 0.9F, 1.7F)
                        .texOffs(129, 53).mirror().addBox(-0.6F, -1.12F, -0.36F, 1.39F, 0.63F, 1.34F),
                PartPose.offsetAndRotation(-0.99F, -3.42F, -2.24F, 0.12F, 0.12F, 0.4F));
        p_head.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(138, 53).mirror().addBox(-0.62F, -0.36F, -0.4F, 1.24F, 0.81F, 1.07F),
                PartPose.offsetAndRotation(-1.24F, -2.01F, -2.15F, 0.1F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(147, 53).mirror(false).addBox(-0.25F, 0F, -0.42F, 0.5F, 1.1F, 0.56F)
                        .texOffs(175, 61).mirror(false).addBox(-0.39F, 0.75F, -0.56F, 0.78F, 0.5F, 0.67F),
                PartPose.offsetAndRotation(0F, -3.04F, -2.15F, -0.22F, 0F, 0F));
        p_head.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(152, 53).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.34F, 0.27F),
                PartPose.offsetAndRotation(0.99F, -2.33F, -2.28F, 0F, 0F, 0.06F));
        p_head.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(157, 53).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.34F, 0.27F),
                PartPose.offsetAndRotation(-0.99F, -2.33F, -2.28F, 0F, 0F, -0.06F));
        p_head.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(113, 11).mirror(false).addBox(-0.49F, -0.45F, -0.09F, 0.99F, 0.72F, 4.66F),
                PartPose.offsetAndRotation(-1.7F, -4.8F, -2.15F, 0F, 0F, -0.2F));
        p_head.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(210, 25).mirror(false).addBox(-0.51F, 0F, -0.36F, 1.03F, 3.21F, 0.72F)
                        .texOffs(232, 37).mirror(false).addBox(-0.3F, 2.71F, -0.23F, 0.6F, 2.31F, 0.46F),
                PartPose.offsetAndRotation(-1.7F, -5.1F, 1.97F, 0.25F, 0F, 0.1F));
        p_head.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(126, 11).mirror(false).addBox(-0.49F, -0.45F, -0.09F, 0.99F, 0.72F, 4.66F),
                PartPose.offsetAndRotation(-0.85F, -4.91F, -2.15F, 0F, 0F, -0.1F));
        p_head.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(217, 25).mirror(false).addBox(-0.51F, 0F, -0.36F, 1.03F, 3.21F, 0.72F)
                        .texOffs(237, 37).mirror(false).addBox(-0.3F, 2.71F, -0.23F, 0.6F, 2.31F, 0.46F),
                PartPose.offsetAndRotation(-0.85F, -5.1F, 1.97F, 0.25F, 0F, 0.05F));
        p_head.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(139, 11).mirror(false).addBox(-0.49F, -0.45F, -0.09F, 0.99F, 0.72F, 4.66F),
                PartPose.offsetAndRotation(0F, -5.01F, -2.15F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(224, 25).mirror(false).addBox(-0.51F, 0F, -0.36F, 1.03F, 3.21F, 0.72F)
                        .texOffs(242, 37).mirror(false).addBox(-0.3F, 2.71F, -0.23F, 0.6F, 2.31F, 0.46F),
                PartPose.offsetAndRotation(0F, -5.1F, 1.97F, 0.25F, 0F, 0F));
        p_head.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(152, 11).mirror(false).addBox(-0.49F, -0.45F, -0.09F, 0.99F, 0.72F, 4.66F),
                PartPose.offsetAndRotation(0.85F, -4.91F, -2.15F, 0F, 0F, 0.1F));
        p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(231, 25).mirror(false).addBox(-0.51F, 0F, -0.36F, 1.03F, 3.21F, 0.72F)
                        .texOffs(247, 37).mirror(false).addBox(-0.3F, 2.71F, -0.23F, 0.6F, 2.31F, 0.46F),
                PartPose.offsetAndRotation(0.85F, -5.1F, 1.97F, 0.25F, 0F, -0.05F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(165, 11).mirror(false).addBox(-0.49F, -0.45F, -0.09F, 0.99F, 0.72F, 4.66F),
                PartPose.offsetAndRotation(1.7F, -4.8F, -2.15F, 0F, 0F, 0.2F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(238, 25).mirror(false).addBox(-0.51F, 0F, -0.36F, 1.03F, 3.21F, 0.72F)
                        .texOffs(252, 37).mirror(false).addBox(-0.3F, 2.71F, -0.23F, 0.6F, 2.31F, 0.46F),
                PartPose.offsetAndRotation(1.7F, -5.1F, 1.97F, 0.25F, 0F, -0.1F));
        p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(178, 11).mirror(false).addBox(-0.27F, 0F, -0.63F, 0.54F, 3.21F, 1.25F)
                        .texOffs(0, 43).mirror(false).addBox(-0.16F, 2.71F, -0.4F, 0.31F, 2.31F, 0.8F),
                PartPose.offsetAndRotation(2.1F, -4.66F, -0.81F, 0.1F, 0F, -0.08F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(185, 11).mirror(false).addBox(-0.27F, 0F, -0.63F, 0.54F, 3.38F, 1.25F)
                        .texOffs(5, 43).mirror(false).addBox(-0.16F, 2.85F, -0.4F, 0.31F, 2.43F, 0.8F),
                PartPose.offsetAndRotation(2.1F, -4.39F, 0.36F, 0.2F, 0F, -0.08F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(192, 11).mirror(false).addBox(-0.27F, 0F, -0.63F, 0.54F, 3.55F, 1.25F)
                        .texOffs(10, 43).mirror(false).addBox(-0.16F, 3F, -0.4F, 0.31F, 2.55F, 0.8F),
                PartPose.offsetAndRotation(2.1F, -4.12F, 1.52F, 0.3F, 0F, -0.08F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(15, 43).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.63F, 2.64F, 0.45F)
                        .texOffs(162, 53).mirror(false).addBox(-0.18F, 2.22F, -0.14F, 0.36F, 1.89F, 0.29F),
                PartPose.offsetAndRotation(1.7F, -4.93F, -2.15F, -0.05F, 0F, -0.16F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(199, 11).mirror(false).addBox(-0.27F, 0F, -0.63F, 0.54F, 3.21F, 1.25F)
                        .texOffs(20, 43).mirror(false).addBox(-0.16F, 2.71F, -0.4F, 0.31F, 2.31F, 0.8F),
                PartPose.offsetAndRotation(-2.1F, -4.66F, -0.81F, 0.1F, 0F, 0.08F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(206, 11).mirror(false).addBox(-0.27F, 0F, -0.63F, 0.54F, 3.38F, 1.25F)
                        .texOffs(25, 43).mirror(false).addBox(-0.16F, 2.85F, -0.4F, 0.31F, 2.43F, 0.8F),
                PartPose.offsetAndRotation(-2.1F, -4.39F, 0.36F, 0.2F, 0F, 0.08F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(213, 11).mirror(false).addBox(-0.27F, 0F, -0.63F, 0.54F, 3.55F, 1.25F)
                        .texOffs(30, 43).mirror(false).addBox(-0.16F, 3F, -0.4F, 0.31F, 2.55F, 0.8F),
                PartPose.offsetAndRotation(-2.1F, -4.12F, 1.52F, 0.3F, 0F, 0.08F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(35, 43).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.63F, 2.64F, 0.45F)
                        .texOffs(167, 53).mirror(false).addBox(-0.18F, 2.22F, -0.14F, 0.36F, 1.89F, 0.29F),
                PartPose.offsetAndRotation(-1.7F, -4.93F, -2.15F, -0.05F, 0F, 0.16F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(172, 53).mirror(false).addBox(-0.2F, -0.49F, 3.4F, 0.39F, 0.63F, 1.16F)
                        .texOffs(180, 61).mirror(false).addBox(-0.14F, -0.45F, 4.3F, 0.29F, 0.36F, 0.72F)
                        .texOffs(40, 43).mirror(false).addBox(0.18F, -0.27F, 0.36F, 0.18F, 0.63F, 2.33F)
                        .texOffs(185, 61).mirror(false).addBox(-0.36F, 0.27F, 1.25F, 0.72F, 0.63F, 0.27F)
                        .texOffs(190, 61).mirror(false).addBox(-0.36F, 0.36F, 1.97F, 0.72F, 0.54F, 0.27F),
                PartPose.offsetAndRotation(1.97F, -2.87F, 0.18F, 0.45F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(245, 25).mirror(false).addBox(-0.25F, -0.49F, 0F, 0.5F, 0.9F, 3.04F),
                PartPose.offsetAndRotation(0F, 0.18F, 0F, -0.16F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(0, 31).mirror(false).addBox(-0.25F, -0.49F, 0F, 0.5F, 0.9F, 3.76F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(11, 31).mirror(false).addBox(-0.25F, -0.49F, 0F, 0.5F, 0.9F, 3.04F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(179, 53).mirror().addBox(-0.2F, -0.49F, 3.4F, 0.39F, 0.63F, 1.16F)
                        .texOffs(195, 61).mirror().addBox(-0.14F, -0.45F, 4.3F, 0.29F, 0.36F, 0.72F)
                        .texOffs(49, 43).mirror().addBox(-0.36F, -0.27F, 0.36F, 0.18F, 0.63F, 2.33F)
                        .texOffs(200, 61).mirror().addBox(-0.36F, 0.27F, 1.25F, 0.72F, 0.63F, 0.27F)
                        .texOffs(205, 61).mirror().addBox(-0.36F, 0.36F, 1.97F, 0.72F, 0.54F, 0.27F),
                PartPose.offsetAndRotation(-1.97F, -2.87F, 0.18F, 0.45F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(22, 31).mirror().addBox(-0.25F, -0.49F, 0F, 0.5F, 0.9F, 3.04F),
                PartPose.offsetAndRotation(0F, 0.18F, 0F, -0.16F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(33, 31).mirror().addBox(-0.25F, -0.49F, 0F, 0.5F, 0.9F, 3.76F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(44, 31).mirror().addBox(-0.25F, -0.49F, 0F, 0.5F, 0.9F, 3.04F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.69F, 2.51F, 0.12F, 0F, 0F));
        PartDefinition p_hair_2 = p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(210, 61).mirror(false).addBox(-1.7F, 0.54F, -0.45F, 3.4F, 0.45F, 0.99F),
                PartPose.offsetAndRotation(0F, 4.3F, 0F, 0.05F, 0F, 0F));
        p_hair_2.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(58, 43).mirror(false).addBox(-0.49F, 0F, -0.31F, 0.99F, 2.46F, 0.63F)
                        .texOffs(186, 53).mirror(false).addBox(-0.29F, 2.08F, -0.2F, 0.57F, 1.77F, 0.4F),
                PartPose.offsetAndRotation(-1.28F, -0.54F, 0F, 0.03F, 0F, 0.045F));
        p_hair_2.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(63, 43).mirror(false).addBox(-0.49F, 0F, -0.31F, 0.99F, 2.81F, 0.63F)
                        .texOffs(68, 43).mirror(false).addBox(-0.29F, 2.37F, -0.2F, 0.57F, 2.02F, 0.4F),
                PartPose.offsetAndRotation(-0.43F, -0.54F, 0.09F, 0.03F, 0F, 0.015F));
        p_hair_2.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(73, 43).mirror(false).addBox(-0.49F, 0F, -0.31F, 0.99F, 2.81F, 0.63F)
                        .texOffs(78, 43).mirror(false).addBox(-0.29F, 2.37F, -0.2F, 0.57F, 2.02F, 0.4F),
                PartPose.offsetAndRotation(0.43F, -0.54F, 0F, 0.03F, 0F, -0.015F));
        p_hair_2.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(83, 43).mirror(false).addBox(-0.49F, 0F, -0.31F, 0.99F, 2.46F, 0.63F)
                        .texOffs(191, 53).mirror(false).addBox(-0.29F, 2.08F, -0.2F, 0.57F, 1.77F, 0.4F),
                PartPose.offsetAndRotation(1.28F, -0.54F, 0.09F, 0.03F, 0F, -0.045F));
        p_hair.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(55, 31).mirror(false).addBox(-0.58F, 0F, -0.4F, 1.16F, 3.55F, 0.81F)
                        .texOffs(88, 43).mirror(false).addBox(-0.34F, 3F, -0.26F, 0.68F, 2.55F, 0.52F),
                PartPose.offsetAndRotation(-1.54F, 0F, 0F, 0F, 0F, 0.045F));
        p_hair.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(62, 31).mirror(false).addBox(-0.58F, 0F, -0.4F, 1.16F, 3.55F, 0.81F)
                        .texOffs(93, 43).mirror(false).addBox(-0.34F, 3F, -0.26F, 0.68F, 2.55F, 0.52F),
                PartPose.offsetAndRotation(-0.51F, 0F, 0.09F, 0.02F, 0F, 0.015F));
        p_hair.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(69, 31).mirror(false).addBox(-0.58F, 0F, -0.4F, 1.16F, 3.55F, 0.81F)
                        .texOffs(98, 43).mirror(false).addBox(-0.34F, 3F, -0.26F, 0.68F, 2.55F, 0.52F),
                PartPose.offsetAndRotation(0.51F, 0F, 0F, 0F, 0F, -0.015F));
        p_hair.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(76, 31).mirror(false).addBox(-0.58F, 0F, -0.4F, 1.16F, 3.55F, 0.81F)
                        .texOffs(103, 43).mirror(false).addBox(-0.34F, 3F, -0.26F, 0.68F, 2.55F, 0.52F),
                PartPose.offsetAndRotation(1.54F, 0F, 0.09F, 0.02F, 0F, -0.045F));
        PartDefinition p_circlet = p_head.addOrReplaceChild("circlet", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -4.84F, 0F, 0.1F, 0F, 0F));
        p_circlet.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(221, 61).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, -2.51F, 0F, 0F, 0.12F));
        p_circlet.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(228, 61).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(1.37F, 0F, -2.03F, 0F, -0.628F, -0.12F));
        p_circlet.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(235, 61).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(2.21F, 0F, -0.77F, 0F, -1.257F, 0.12F));
        p_circlet.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(242, 61).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(2.21F, 0F, 0.77F, 0F, -1.885F, -0.12F));
        p_circlet.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(249, 61).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(1.37F, 0F, 2.03F, 0F, -2.513F, 0.12F));
        p_circlet.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(0, 65).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, 2.51F, 0F, -3.142F, -0.12F));
        p_circlet.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(7, 65).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(-1.37F, 0F, 2.03F, 0F, -3.77F, 0.12F));
        p_circlet.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(14, 65).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(-2.21F, 0F, 0.77F, 0F, -4.398F, -0.12F));
        p_circlet.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(21, 65).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(-2.21F, 0F, -0.77F, 0F, -5.027F, 0.12F));
        p_circlet.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(28, 65).mirror(false).addBox(-0.9F, -0.36F, -0.27F, 1.79F, 0.63F, 0.54F),
                PartPose.offsetAndRotation(-1.37F, 0F, -2.03F, 0F, -5.655F, -0.12F));
        PartDefinition p_twig_0 = p_circlet.addOrReplaceChild("twig_0", CubeListBuilder.create()
                        .texOffs(108, 43).mirror(false).addBox(-0.25F, -2.65F, -0.25F, 0.5F, 2.65F, 0.5F),
                PartPose.offsetAndRotation(-1.43F, -0.27F, -2.33F, -0.3F, 0F, -0.5F));
        p_twig_0.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(196, 53).mirror(false).addBox(-0.16F, -1.34F, -0.16F, 0.32F, 1.43F, 0.32F)
                        .texOffs(35, 65).mirror(false).addBox(-0.18F, -1.61F, -0.18F, 0.36F, 0.36F, 0.36F),
                PartPose.offsetAndRotation(0F, -1.59F, 0F, -0.2F, 0F, 0.7F));
        p_twig_0.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(201, 53).mirror(false).addBox(-0.16F, -1.34F, -0.16F, 0.32F, 1.43F, 0.32F)
                        .texOffs(40, 65).mirror(false).addBox(-0.18F, -1.61F, -0.18F, 0.36F, 0.36F, 0.36F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, -0.2F, 0F, -0.7F));
        p_twig_0.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(45, 65).mirror(false).addBox(-0.2F, -0.56F, -0.2F, 0.4F, 0.59F, 0.4F)
                        .texOffs(50, 65).mirror(false).addBox(-0.15F, -0.77F, -0.15F, 0.29F, 0.27F, 0.29F)
                        .texOffs(55, 65).mirror(false).addBox(-0.07F, -0.9F, -0.07F, 0.15F, 0.18F, 0.15F),
                PartPose.offsetAndRotation(0F, -2.47F, 0F, 0F, 0F, 0F));
        PartDefinition p_twig_1 = p_circlet.addOrReplaceChild("twig_1", CubeListBuilder.create()
                        .texOffs(83, 31).mirror(false).addBox(-0.25F, -3.22F, -0.25F, 0.5F, 3.22F, 0.5F),
                PartPose.offsetAndRotation(0F, -0.27F, -2.33F, -0.3F, 0F, 0F));
        p_twig_1.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(206, 53).mirror(false).addBox(-0.16F, -1.34F, -0.16F, 0.32F, 1.43F, 0.32F)
                        .texOffs(60, 65).mirror(false).addBox(-0.18F, -1.61F, -0.18F, 0.36F, 0.36F, 0.36F),
                PartPose.offsetAndRotation(0F, -1.93F, 0F, -0.2F, 0F, 0.7F));
        p_twig_1.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(211, 53).mirror(false).addBox(-0.16F, -1.34F, -0.16F, 0.32F, 1.43F, 0.32F)
                        .texOffs(65, 65).mirror(false).addBox(-0.18F, -1.61F, -0.18F, 0.36F, 0.36F, 0.36F),
                PartPose.offsetAndRotation(0F, -0.97F, 0F, -0.2F, 0F, -0.7F));
        p_twig_1.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(70, 65).mirror(false).addBox(-0.2F, -0.56F, -0.2F, 0.4F, 0.59F, 0.4F)
                        .texOffs(75, 65).mirror(false).addBox(-0.15F, -0.77F, -0.15F, 0.29F, 0.27F, 0.29F)
                        .texOffs(80, 65).mirror(false).addBox(-0.07F, -0.9F, -0.07F, 0.15F, 0.18F, 0.15F),
                PartPose.offsetAndRotation(0F, -3.04F, 0F, 0F, 0F, 0F));
        PartDefinition p_twig_2 = p_circlet.addOrReplaceChild("twig_2", CubeListBuilder.create()
                        .texOffs(113, 43).mirror(false).addBox(-0.25F, -2.65F, -0.25F, 0.5F, 2.65F, 0.5F),
                PartPose.offsetAndRotation(1.43F, -0.27F, -2.33F, -0.3F, 0F, 0.5F));
        p_twig_2.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(216, 53).mirror(false).addBox(-0.16F, -1.34F, -0.16F, 0.32F, 1.43F, 0.32F)
                        .texOffs(85, 65).mirror(false).addBox(-0.18F, -1.61F, -0.18F, 0.36F, 0.36F, 0.36F),
                PartPose.offsetAndRotation(0F, -1.59F, 0F, -0.2F, 0F, 0.7F));
        p_twig_2.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(221, 53).mirror(false).addBox(-0.16F, -1.34F, -0.16F, 0.32F, 1.43F, 0.32F)
                        .texOffs(90, 65).mirror(false).addBox(-0.18F, -1.61F, -0.18F, 0.36F, 0.36F, 0.36F),
                PartPose.offsetAndRotation(0F, -0.8F, 0F, -0.2F, 0F, -0.7F));
        p_twig_2.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(95, 65).mirror(false).addBox(-0.2F, -0.56F, -0.2F, 0.4F, 0.59F, 0.4F)
                        .texOffs(100, 65).mirror(false).addBox(-0.15F, -0.77F, -0.15F, 0.29F, 0.27F, 0.29F)
                        .texOffs(105, 65).mirror(false).addBox(-0.07F, -0.9F, -0.07F, 0.15F, 0.18F, 0.15F),
                PartPose.offsetAndRotation(0F, -2.47F, 0F, 0F, 0F, 0F));
        p_circlet.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(118, 43).mirror(false).addBox(-0.27F, -1.89F, -0.27F, 0.54F, 2.01F, 0.54F)
                        .texOffs(110, 65).mirror(false).addBox(-0.19F, -2.62F, -0.19F, 0.39F, 0.91F, 0.39F)
                        .texOffs(115, 65).mirror(false).addBox(-0.1F, -3.04F, -0.1F, 0.19F, 0.61F, 0.19F),
                PartPose.offsetAndRotation(2.33F, 0F, 0.54F, -0.6F, 0F, 0.6F));
        p_circlet.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(123, 43).mirror(false).addBox(-0.27F, -1.89F, -0.27F, 0.54F, 2.01F, 0.54F)
                        .texOffs(120, 65).mirror(false).addBox(-0.19F, -2.62F, -0.19F, 0.39F, 0.91F, 0.39F)
                        .texOffs(125, 65).mirror(false).addBox(-0.1F, -3.04F, -0.1F, 0.19F, 0.61F, 0.19F),
                PartPose.offsetAndRotation(-2.33F, 0F, 0.54F, -0.6F, 0F, -0.6F));
        p_circlet.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(130, 65).mirror(false).addBox(-0.49F, -0.49F, -0.27F, 0.99F, 0.99F, 0.54F),
                PartPose.offsetAndRotation(0F, 0F, -2.78F, 0F, 0F, 0.78F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(88, 31).mirror(false).addBox(-1.12F, -1.07F, -1.25F, 2.24F, 1.79F, 2.51F)
                        .texOffs(220, 11).mirror(false).addBox(-1.03F, 0.36F, -1.12F, 2.06F, 2.87F, 2.24F)
                        .texOffs(101, 31).mirror(false).addBox(-0.85F, 2.51F, -0.94F, 1.7F, 2.87F, 1.88F),
                PartPose.offsetAndRotation(4.12F, -4.93F, 0F, 0F, 0F, -0.06F));
        p_left_arm.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(128, 43).mirror(false).addBox(-1.16F, -0.27F, -1.25F, 2.33F, 0.54F, 2.51F),
                PartPose.offsetAndRotation(0F, 1.43F, 0F, 0.08F, 0F, 0.14F));
        p_left_arm.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(141, 43).mirror(false).addBox(-1.16F, -0.27F, -1.25F, 2.33F, 0.54F, 2.51F),
                PartPose.offsetAndRotation(0F, 2.87F, 0F, 0.08F, 0F, 0.14F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(110, 31).mirror(false).addBox(-0.9F, 0F, -0.99F, 1.79F, 2.69F, 1.97F)
                        .texOffs(119, 31).mirror(false).addBox(-0.67F, 1.97F, -0.72F, 1.34F, 2.69F, 1.43F)
                        .texOffs(188, 0).mirror(false).addBox(-0.94F, 0.45F, -1.03F, 1.88F, 3.22F, 2.06F)
                        .texOffs(128, 31).mirror(false).addBox(-0.81F, 0.36F, -1.34F, 1.61F, 3.4F, 0.54F)
                        .texOffs(154, 43).mirror(false).addBox(-0.11F, 0.9F, -1.48F, 0.21F, 2.15F, 0.27F)
                        .texOffs(159, 43).mirror(false).addBox(-1.07F, 0.81F, -1.16F, 2.24F, 0.36F, 2.33F)
                        .texOffs(172, 43).mirror(false).addBox(-1.07F, 2.69F, -1.16F, 2.24F, 0.36F, 2.33F),
                PartPose.offsetAndRotation(0F, 5.01F, 0F, -0.12F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(233, 11).mirror(false).addBox(0.72F, 0.18F, -0.9F, 0.63F, 3.76F, 1.79F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(185, 43).mirror(false).addBox(-0.52F, 0F, -0.85F, 1.03F, 1.16F, 1.69F),
                PartPose.offsetAndRotation(0F, 4.48F, 0F, 0F, 0F, 0F));
        PartDefinition p_d118 = p_left_hand.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(135, 65).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 0.87F, 0.36F),
                PartPose.offsetAndRotation(0.1F, 1.07F, -0.63F, -0.15F, 0F, 0.138F));
        p_d118.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(140, 65).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.79F, 0.3F)
                        .texOffs(145, 65).mirror(false).addBox(-0.09F, 0.73F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.79F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d120 = p_left_hand.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(226, 53).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1.01F, 0.36F),
                PartPose.offsetAndRotation(0.1F, 1.07F, -0.21F, -0.05F, 0F, 0.138F));
        p_d120.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(150, 65).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.92F, 0.3F)
                        .texOffs(155, 65).mirror(false).addBox(-0.09F, 0.85F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.92F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d122 = p_left_hand.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(231, 53).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 1.01F, 0.36F),
                PartPose.offsetAndRotation(0.1F, 1.07F, 0.21F, 0.05F, 0F, 0.138F));
        p_d122.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(160, 65).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.92F, 0.3F)
                        .texOffs(165, 65).mirror(false).addBox(-0.09F, 0.85F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.92F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d124 = p_left_hand.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(170, 65).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.36F, 0.87F, 0.36F),
                PartPose.offsetAndRotation(0.1F, 1.07F, 0.63F, 0.15F, 0F, 0.138F));
        p_d124.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(175, 65).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.79F, 0.3F)
                        .texOffs(180, 65).mirror(false).addBox(-0.09F, 0.73F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.79F, 0F, 0F, 0F, 0.25F));
        p_left_hand.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(236, 53).mirror(false).addBox(-0.19F, 0F, -0.19F, 0.38F, 1.22F, 0.38F)
                        .texOffs(185, 65).mirror(false).addBox(-0.11F, 1.14F, -0.11F, 0.21F, 0.36F, 0.21F),
                PartPose.offsetAndRotation(-0.16F, 0.41F, -0.67F, -0.55F, 0F, 0.15F));
        PartDefinition p_focus = p_left_hand.addOrReplaceChild("focus", CubeListBuilder.create()
                        .texOffs(194, 43).mirror(false).addBox(-0.72F, -0.9F, -0.72F, 1.43F, 1.79F, 1.43F),
                PartPose.offsetAndRotation(0F, 3.76F, -1.43F, 0F, 0F, 0F));
        p_focus.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(203, 43).mirror(false).addBox(-0.54F, -1.22F, -0.54F, 1.07F, 1.3F, 1.07F)
                        .texOffs(190, 65).mirror(false).addBox(-0.39F, -1.69F, -0.39F, 0.77F, 0.59F, 0.77F)
                        .texOffs(195, 65).mirror(false).addBox(-0.19F, -1.97F, -0.19F, 0.39F, 0.39F, 0.39F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_focus.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(212, 43).mirror(false).addBox(-0.54F, -1.22F, -0.54F, 1.07F, 1.3F, 1.07F)
                        .texOffs(200, 65).mirror(false).addBox(-0.39F, -1.69F, -0.39F, 0.77F, 0.59F, 0.77F)
                        .texOffs(205, 65).mirror(false).addBox(-0.19F, -1.97F, -0.19F, 0.39F, 0.39F, 0.39F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 3.142F, 0F, 0F));
        PartDefinition p_focus_facet = p_focus.addOrReplaceChild("focus_facet", CubeListBuilder.create()
                        .texOffs(221, 43).mirror(false).addBox(-0.67F, -0.81F, -0.67F, 1.34F, 1.61F, 1.34F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.785F, 0F));
        p_focus_facet.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(241, 53).mirror(false).addBox(-0.22F, -0.54F, -0.22F, 0.45F, 1.07F, 0.45F),
                PartPose.offsetAndRotation(0F, 0.27F, 1.52F, 0.4F, 0F, 0.3F));
        p_focus_facet.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(210, 65).mirror(false).addBox(-0.81F, -0.11F, -0.11F, 1.61F, 0.21F, 0.21F),
                PartPose.offsetAndRotation(0.94F, 0F, 0.95F, 0F, 0.78F, 0F));
        p_focus_facet.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(246, 53).mirror(false).addBox(-0.22F, -0.54F, -0.22F, 0.45F, 1.07F, 0.45F),
                PartPose.offsetAndRotation(1.52F, -0.27F, 0F, 0.4F, 1.571F, 0.3F));
        p_focus_facet.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(217, 65).mirror(false).addBox(-0.81F, -0.11F, -0.11F, 1.61F, 0.21F, 0.21F),
                PartPose.offsetAndRotation(0.95F, 0F, -0.94F, 0F, 2.351F, 0F));
        p_focus_facet.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(251, 53).mirror(false).addBox(-0.22F, -0.54F, -0.22F, 0.45F, 1.07F, 0.45F),
                PartPose.offsetAndRotation(0F, 0.27F, -1.52F, 0.4F, 3.142F, 0.3F));
        p_focus_facet.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(224, 65).mirror(false).addBox(-0.81F, -0.11F, -0.11F, 1.61F, 0.21F, 0.21F),
                PartPose.offsetAndRotation(-0.94F, 0F, -0.95F, 0F, 3.922F, 0F));
        p_focus_facet.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(0, 57).mirror(false).addBox(-0.22F, -0.54F, -0.22F, 0.45F, 1.07F, 0.45F),
                PartPose.offsetAndRotation(-1.52F, -0.27F, 0F, 0.4F, 4.712F, 0.3F));
        p_focus_facet.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(231, 65).mirror(false).addBox(-0.81F, -0.11F, -0.11F, 1.61F, 0.21F, 0.21F),
                PartPose.offsetAndRotation(-0.95F, 0F, 0.94F, 0F, 5.492F, 0F));
        PartDefinition p_left_sleeve = p_left_forearm.addOrReplaceChild("left_sleeve", CubeListBuilder.create()
                        .texOffs(135, 31).mirror(false).addBox(-1.34F, -0.54F, -1.34F, 2.69F, 1.61F, 2.69F),
                PartPose.offsetAndRotation(0F, 0.45F, 0F, 0F, 0F, 0F));
        PartDefinition p_d137 = p_left_sleeve.addOrReplaceChild("d137", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.54F, -1.25F, 0F, 0F, 0F));
        p_d137.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(230, 43).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(5, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(238, 65).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d137.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(237, 43).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(12, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(245, 65).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d140 = p_left_sleeve.addOrReplaceChild("d140", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.54F, 1.25F, 0F, 3.142F, 0F));
        p_d140.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(244, 43).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(19, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(0, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d140.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(0, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(26, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(7, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d143 = p_left_sleeve.addOrReplaceChild("d143", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.25F, 0.54F, 0F, 0F, 1.571F, 0F));
        p_d143.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(7, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(33, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(14, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d143.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(14, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(40, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(21, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d146 = p_left_sleeve.addOrReplaceChild("d146", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.25F, 0.54F, 0F, 0F, -1.571F, 0F));
        p_d146.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(21, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(47, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(28, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d146.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(28, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(54, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(35, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d149 = p_left_sleeve.addOrReplaceChild("d149", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.54F, 1.34F, 0F, 0F, 0F));
        p_d149.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(148, 31).mirror(false).addBox(-0.64F, 0F, -0.2F, 1.28F, 3.76F, 0.4F)
                        .texOffs(61, 57).mirror(false).addBox(-0.64F, 3.65F, -0.26F, 1.28F, 1.72F, 0.52F)
                        .texOffs(42, 68).mirror(false).addBox(-0.67F, 4.84F, -0.33F, 1.33F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.58F, 0F, -0.16F, 0.25F, 0F, 0F));
        p_d149.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(155, 31).mirror(false).addBox(-0.64F, 0F, -0.2F, 1.28F, 3.76F, 0.4F)
                        .texOffs(68, 57).mirror(false).addBox(-0.64F, 3.65F, -0.26F, 1.28F, 1.72F, 0.52F)
                        .texOffs(49, 68).mirror(false).addBox(-0.67F, 4.84F, -0.33F, 1.33F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.58F, 0F, 0.16F, 0.25F, 0F, 0F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(162, 31).mirror().addBox(-1.12F, -1.07F, -1.25F, 2.24F, 1.79F, 2.51F)
                        .texOffs(240, 11).mirror().addBox(-1.03F, 0.36F, -1.12F, 2.06F, 2.87F, 2.24F)
                        .texOffs(175, 31).mirror().addBox(-0.85F, 2.51F, -0.94F, 1.7F, 2.87F, 1.88F),
                PartPose.offsetAndRotation(-4.12F, -4.93F, 0F, 0F, 0F, 0.06F));
        p_right_arm.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(35, 48).mirror().addBox(-1.16F, -0.27F, -1.25F, 2.33F, 0.54F, 2.51F),
                PartPose.offsetAndRotation(0F, 1.43F, 0F, 0.08F, 0F, -0.14F));
        p_right_arm.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(48, 48).mirror().addBox(-1.16F, -0.27F, -1.25F, 2.33F, 0.54F, 2.51F),
                PartPose.offsetAndRotation(0F, 2.87F, 0F, 0.08F, 0F, -0.14F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(184, 31).mirror().addBox(-0.9F, 0F, -0.99F, 1.79F, 2.69F, 1.97F)
                        .texOffs(193, 31).mirror().addBox(-0.67F, 1.97F, -0.72F, 1.34F, 2.69F, 1.43F)
                        .texOffs(199, 0).mirror().addBox(-0.94F, 0.45F, -1.03F, 1.88F, 3.22F, 2.06F)
                        .texOffs(202, 31).mirror().addBox(-0.81F, 0.36F, -1.34F, 1.61F, 3.4F, 0.54F)
                        .texOffs(61, 48).mirror().addBox(-0.11F, 0.9F, -1.48F, 0.21F, 2.15F, 0.27F)
                        .texOffs(66, 48).mirror().addBox(-1.07F, 0.81F, -1.16F, 2.24F, 0.36F, 2.33F)
                        .texOffs(79, 48).mirror().addBox(-1.07F, 2.69F, -1.16F, 2.24F, 0.36F, 2.33F),
                PartPose.offsetAndRotation(0F, 5.01F, 0F, -0.12F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(0, 18).mirror().addBox(-1.34F, 0.18F, -0.9F, 0.63F, 3.76F, 1.79F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(92, 48).mirror().addBox(-0.52F, 0F, -0.85F, 1.03F, 1.16F, 1.69F),
                PartPose.offsetAndRotation(0F, 4.48F, 0F, 0F, 0F, 0F));
        PartDefinition p_d155 = p_right_hand.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(56, 68).mirror().addBox(-0.18F, 0F, -0.18F, 0.36F, 0.87F, 0.36F),
                PartPose.offsetAndRotation(-0.1F, 1.07F, -0.63F, -0.15F, 0F, -0.138F));
        p_d155.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(61, 68).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.79F, 0.3F)
                        .texOffs(66, 68).mirror().addBox(-0.09F, 0.73F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.79F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_d157 = p_right_hand.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(75, 57).mirror().addBox(-0.18F, 0F, -0.18F, 0.36F, 1.01F, 0.36F),
                PartPose.offsetAndRotation(-0.1F, 1.07F, -0.21F, -0.05F, 0F, -0.138F));
        p_d157.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(71, 68).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.92F, 0.3F)
                        .texOffs(76, 68).mirror().addBox(-0.09F, 0.85F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.92F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_d159 = p_right_hand.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(80, 57).mirror().addBox(-0.18F, 0F, -0.18F, 0.36F, 1.01F, 0.36F),
                PartPose.offsetAndRotation(-0.1F, 1.07F, 0.21F, 0.05F, 0F, -0.138F));
        p_d159.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(81, 68).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.92F, 0.3F)
                        .texOffs(86, 68).mirror().addBox(-0.09F, 0.85F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.92F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_d161 = p_right_hand.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(91, 68).mirror().addBox(-0.18F, 0F, -0.18F, 0.36F, 0.87F, 0.36F),
                PartPose.offsetAndRotation(-0.1F, 1.07F, 0.63F, 0.15F, 0F, -0.138F));
        p_d161.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(96, 68).mirror().addBox(-0.15F, 0F, -0.15F, 0.3F, 0.79F, 0.3F)
                        .texOffs(101, 68).mirror().addBox(-0.09F, 0.73F, -0.09F, 0.19F, 0.45F, 0.19F),
                PartPose.offsetAndRotation(0F, 0.79F, 0F, 0F, 0F, -0.25F));
        p_right_hand.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(85, 57).mirror().addBox(-0.19F, 0F, -0.19F, 0.38F, 1.22F, 0.38F)
                        .texOffs(106, 68).mirror().addBox(-0.11F, 1.14F, -0.11F, 0.21F, 0.36F, 0.21F),
                PartPose.offsetAndRotation(0.16F, 0.41F, -0.67F, -0.55F, 0F, -0.15F));
        PartDefinition p_right_sleeve = p_right_forearm.addOrReplaceChild("right_sleeve", CubeListBuilder.create()
                        .texOffs(209, 31).mirror().addBox(-1.34F, -0.54F, -1.34F, 2.69F, 1.61F, 2.69F),
                PartPose.offsetAndRotation(0F, 0.45F, 0F, 0F, 0F, 0F));
        PartDefinition p_d164 = p_right_sleeve.addOrReplaceChild("d164", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.54F, -1.25F, 0F, 0F, 0F));
        p_d164.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(101, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(90, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(111, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d164.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(108, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(97, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(118, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d167 = p_right_sleeve.addOrReplaceChild("d167", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.54F, 1.25F, 0F, 3.142F, 0F));
        p_d167.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(115, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(104, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(125, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d167.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(122, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(111, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(132, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d170 = p_right_sleeve.addOrReplaceChild("d170", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.25F, 0.54F, 0F, 0F, 1.571F, 0F));
        p_d170.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(129, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(118, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(139, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d170.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(136, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(125, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(146, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d173 = p_right_sleeve.addOrReplaceChild("d173", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.25F, 0.54F, 0F, 0F, -1.571F, 0F));
        p_d173.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(143, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(132, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(153, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, -0.2F, 0F, 0F));
        p_d173.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(150, 48).mirror(false).addBox(-0.69F, 0F, -0.2F, 1.38F, 2.26F, 0.4F)
                        .texOffs(139, 57).mirror(false).addBox(-0.69F, 2.19F, -0.26F, 1.38F, 1.03F, 0.52F)
                        .texOffs(160, 68).mirror(false).addBox(-0.72F, 2.69F, -0.33F, 1.43F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, -0.2F, 0F, 0F));
        PartDefinition p_d176 = p_right_sleeve.addOrReplaceChild("d176", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.54F, 1.34F, 0F, 0F, 0F));
        p_d176.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(222, 31).mirror(false).addBox(-0.64F, 0F, -0.2F, 1.28F, 3.76F, 0.4F)
                        .texOffs(146, 57).mirror(false).addBox(-0.64F, 3.65F, -0.26F, 1.28F, 1.72F, 0.52F)
                        .texOffs(167, 68).mirror(false).addBox(-0.67F, 4.84F, -0.33F, 1.33F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(-0.58F, 0F, -0.16F, 0.25F, 0F, 0F));
        p_d176.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(229, 31).mirror(false).addBox(-0.64F, 0F, -0.2F, 1.28F, 3.76F, 0.4F)
                        .texOffs(153, 57).mirror(false).addBox(-0.64F, 3.65F, -0.26F, 1.28F, 1.72F, 0.52F)
                        .texOffs(174, 68).mirror(false).addBox(-0.67F, 4.84F, -0.33F, 1.33F, 0.54F, 0.67F),
                PartPose.offsetAndRotation(0.58F, 0F, 0.16F, 0.25F, 0F, 0F));
        p_chest.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(160, 57).mirror(false).addBox(-0.36F, -1.78F, -0.36F, 0.72F, 1.89F, 0.72F)
                        .texOffs(181, 68).mirror(false).addBox(-0.26F, -2.46F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(186, 68).mirror(false).addBox(-0.13F, -2.87F, -0.13F, 0.26F, 0.57F, 0.26F),
                PartPose.offsetAndRotation(-2.69F, -5.37F, 0.9F, -0.5F, 0F, -0.56F));
        p_chest.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(157, 48).mirror(false).addBox(-0.36F, -2.17F, -0.36F, 0.72F, 2.3F, 0.72F)
                        .texOffs(165, 57).mirror(false).addBox(-0.26F, -3F, -0.26F, 0.52F, 1.05F, 0.52F)
                        .texOffs(191, 68).mirror(false).addBox(-0.13F, -3.49F, -0.13F, 0.26F, 0.7F, 0.26F),
                PartPose.offsetAndRotation(-1.34F, -5.37F, 1.25F, -0.5F, 0F, -0.28F));
        p_chest.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(162, 48).mirror(false).addBox(-0.36F, -2.55F, -0.36F, 0.72F, 2.72F, 0.72F)
                        .texOffs(170, 57).mirror(false).addBox(-0.26F, -3.54F, -0.26F, 0.52F, 1.24F, 0.52F)
                        .texOffs(196, 68).mirror(false).addBox(-0.13F, -4.12F, -0.13F, 0.26F, 0.82F, 0.26F),
                PartPose.offsetAndRotation(0F, -5.37F, 1.61F, -0.5F, 0F, 0F));
        p_chest.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(167, 48).mirror(false).addBox(-0.36F, -2.17F, -0.36F, 0.72F, 2.3F, 0.72F)
                        .texOffs(175, 57).mirror(false).addBox(-0.26F, -3F, -0.26F, 0.52F, 1.05F, 0.52F)
                        .texOffs(201, 68).mirror(false).addBox(-0.13F, -3.49F, -0.13F, 0.26F, 0.7F, 0.26F),
                PartPose.offsetAndRotation(1.34F, -5.37F, 1.25F, -0.5F, 0F, 0.28F));
        p_chest.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(180, 57).mirror(false).addBox(-0.36F, -1.78F, -0.36F, 0.72F, 1.89F, 0.72F)
                        .texOffs(206, 68).mirror(false).addBox(-0.26F, -2.46F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(211, 68).mirror(false).addBox(-0.13F, -2.87F, -0.13F, 0.26F, 0.57F, 0.26F),
                PartPose.offsetAndRotation(2.69F, -5.37F, 0.9F, -0.5F, 0F, 0.56F));
        PartDefinition p_robe_front = p_hips.addOrReplaceChild("robe_front", CubeListBuilder.create()
                        .texOffs(93, 0).mirror(false).addBox(-0.9F, 0F, -0.09F, 1.79F, 6.27F, 0.36F)
                        .texOffs(185, 57).mirror(false).addBox(-0.09F, 0.81F, -0.22F, 0.18F, 1.07F, 0.18F)
                        .texOffs(190, 57).mirror(false).addBox(-0.09F, 2.78F, -0.22F, 0.18F, 1.07F, 0.18F)
                        .texOffs(195, 57).mirror(false).addBox(-0.09F, 4.75F, -0.22F, 0.18F, 1.07F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.54F, -1.88F, -0.06F, 0F, 0F));
        PartDefinition p_robe_front_2 = p_robe_front.addOrReplaceChild("robe_front_2", CubeListBuilder.create()
                        .texOffs(236, 31).mirror(false).addBox(-0.9F, 0F, -0.09F, 1.79F, 3.04F, 0.36F),
                PartPose.offsetAndRotation(0F, 6.09F, 0F, -0.04F, 0F, 0F));
        PartDefinition p_d184 = p_robe_front_2.addOrReplaceChild("d184", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.24F, 0F, 0F, 0F, 0F, 0F));
        p_d184.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(243, 31).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 3.38F, 0.45F)
                        .texOffs(200, 57).mirror(false).addBox(-0.69F, 3.29F, -0.29F, 1.38F, 1.55F, 0.58F)
                        .texOffs(216, 68).mirror(false).addBox(-0.72F, 4.3F, -0.36F, 1.43F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, 0F, 0F, 0F));
        p_d184.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(250, 31).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 3.38F, 0.45F)
                        .texOffs(207, 57).mirror(false).addBox(-0.69F, 3.29F, -0.29F, 1.38F, 1.55F, 0.58F)
                        .texOffs(223, 68).mirror(false).addBox(-0.72F, 4.3F, -0.36F, 1.43F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, 0F, 0F, 0F));
        PartDefinition p_d187 = p_robe_front_2.addOrReplaceChild("d187", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.24F, 0F, 0F, 0F, 0F, 0F));
        p_d187.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(0, 37).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 3.38F, 0.45F)
                        .texOffs(214, 57).mirror(false).addBox(-0.69F, 3.29F, -0.29F, 1.38F, 1.55F, 0.58F)
                        .texOffs(230, 68).mirror(false).addBox(-0.72F, 4.3F, -0.36F, 1.43F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(-0.63F, 0F, -0.16F, 0F, 0F, 0F));
        p_d187.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(7, 37).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 3.38F, 0.45F)
                        .texOffs(221, 57).mirror(false).addBox(-0.69F, 3.29F, -0.29F, 1.38F, 1.55F, 0.58F)
                        .texOffs(237, 68).mirror(false).addBox(-0.72F, 4.3F, -0.36F, 1.43F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(0.63F, 0F, 0.16F, 0F, 0F, 0F));
        PartDefinition p_d190 = p_robe_front.addOrReplaceChild("d190", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.15F, 0F, 0F, 0F, 0F, 0F));
        p_d190.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(7, 18).mirror(false).addBox(-0.64F, 0F, -0.22F, 1.28F, 4.51F, 0.45F)
                        .texOffs(172, 48).mirror(false).addBox(-0.64F, 4.38F, -0.29F, 1.28F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(-0.58F, 0F, -0.16F, 0F, 0F, 0F));
        p_d190.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(14, 18).mirror(false).addBox(-0.64F, 0F, -0.22F, 1.28F, 4.51F, 0.45F)
                        .texOffs(179, 48).mirror(false).addBox(-0.64F, 4.38F, -0.29F, 1.28F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(0.58F, 0F, 0.16F, 0F, 0F, 0F));
        PartDefinition p_d193 = p_robe_front.addOrReplaceChild("d193", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.15F, 0F, 0F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(21, 18).mirror(false).addBox(-0.64F, 0F, -0.22F, 1.28F, 4.51F, 0.45F)
                        .texOffs(186, 48).mirror(false).addBox(-0.64F, 4.38F, -0.29F, 1.28F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(-0.58F, 0F, -0.16F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(28, 18).mirror(false).addBox(-0.64F, 0F, -0.22F, 1.28F, 4.51F, 0.45F)
                        .texOffs(193, 48).mirror(false).addBox(-0.64F, 4.38F, -0.29F, 1.28F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(0.58F, 0F, 0.16F, 0F, 0F, 0F));
        p_robe_front.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(244, 68).mirror(false).addBox(-0.36F, -0.11F, -0.09F, 0.72F, 0.21F, 0.27F),
                PartPose.offsetAndRotation(0F, 1.25F, -0.18F, 0F, 0F, 0.4F));
        p_robe_front.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(249, 68).mirror(false).addBox(-0.36F, -0.11F, -0.09F, 0.72F, 0.21F, 0.27F),
                PartPose.offsetAndRotation(0F, 3.22F, -0.18F, 0F, 0F, 0.78F));
        p_robe_front.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(0, 71).mirror(false).addBox(-0.36F, -0.11F, -0.09F, 0.72F, 0.21F, 0.27F),
                PartPose.offsetAndRotation(0F, 5.19F, -0.18F, 0F, 0F, 0.4F));
        PartDefinition p_robe_back = p_hips.addOrReplaceChild("robe_back", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.54F, 1.88F, 0.06F, 0F, 0F));
        PartDefinition p_robe_back_2 = p_robe_back.addOrReplaceChild("robe_back_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 6.09F, 0F, 0.04F, 0F, 0F));
        PartDefinition p_d199 = p_robe_back_2.addOrReplaceChild("d199", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d199.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(14, 37).mirror(false).addBox(-0.73F, 0F, -0.22F, 1.46F, 3.38F, 0.45F)
                        .texOffs(228, 57).mirror(false).addBox(-0.73F, 3.29F, -0.29F, 1.46F, 1.55F, 0.58F)
                        .texOffs(5, 71).mirror(false).addBox(-0.76F, 4.3F, -0.36F, 1.51F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(-2.65F, 0F, -0.16F, 0F, 0F, 0F));
        p_d199.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(21, 37).mirror(false).addBox(-0.73F, 0F, -0.22F, 1.46F, 3.38F, 0.45F)
                        .texOffs(235, 57).mirror(false).addBox(-0.73F, 3.29F, -0.29F, 1.46F, 1.55F, 0.58F)
                        .texOffs(12, 71).mirror(false).addBox(-0.76F, 4.3F, -0.36F, 1.51F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(-1.33F, 0F, 0.16F, 0F, 0F, 0F));
        p_d199.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(28, 37).mirror(false).addBox(-0.73F, 0F, -0.22F, 1.46F, 3.38F, 0.45F)
                        .texOffs(242, 57).mirror(false).addBox(-0.73F, 3.29F, -0.29F, 1.46F, 1.55F, 0.58F)
                        .texOffs(19, 71).mirror(false).addBox(-0.76F, 4.3F, -0.36F, 1.51F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(0F, 0F, -0.16F, 0F, 0F, 0F));
        p_d199.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(35, 37).mirror(false).addBox(-0.73F, 0F, -0.22F, 1.46F, 3.38F, 0.45F)
                        .texOffs(249, 57).mirror(false).addBox(-0.73F, 3.29F, -0.29F, 1.46F, 1.55F, 0.58F)
                        .texOffs(26, 71).mirror(false).addBox(-0.76F, 4.3F, -0.36F, 1.51F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(1.33F, 0F, 0.16F, 0F, 0F, 0F));
        p_d199.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(42, 37).mirror(false).addBox(-0.73F, 0F, -0.22F, 1.46F, 3.38F, 0.45F)
                        .texOffs(0, 61).mirror(false).addBox(-0.73F, 3.29F, -0.29F, 1.46F, 1.55F, 0.58F)
                        .texOffs(33, 71).mirror(false).addBox(-0.76F, 4.3F, -0.36F, 1.51F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(2.65F, 0F, -0.16F, 0F, 0F, 0F));
        PartDefinition p_d205 = p_robe_back.addOrReplaceChild("d205", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d205.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(35, 18).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 4.51F, 0.45F)
                        .texOffs(200, 48).mirror(false).addBox(-0.69F, 4.38F, -0.29F, 1.38F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(-2.51F, 0F, -0.16F, 0F, 0F, 0F));
        p_d205.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(42, 18).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 4.51F, 0.45F)
                        .texOffs(207, 48).mirror(false).addBox(-0.69F, 4.38F, -0.29F, 1.38F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(-1.25F, 0F, 0.16F, 0F, 0F, 0F));
        p_d205.addOrReplaceChild("d208", CubeListBuilder.create()
                        .texOffs(49, 18).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 4.51F, 0.45F)
                        .texOffs(214, 48).mirror(false).addBox(-0.69F, 4.38F, -0.29F, 1.38F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(0F, 0F, -0.16F, 0F, 0F, 0F));
        p_d205.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(56, 18).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 4.51F, 0.45F)
                        .texOffs(221, 48).mirror(false).addBox(-0.69F, 4.38F, -0.29F, 1.38F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(1.25F, 0F, 0.16F, 0F, 0F, 0F));
        p_d205.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(63, 18).mirror(false).addBox(-0.69F, 0F, -0.22F, 1.38F, 4.51F, 0.45F)
                        .texOffs(228, 48).mirror(false).addBox(-0.69F, 4.38F, -0.29F, 1.38F, 2.06F, 0.58F),
                PartPose.offsetAndRotation(2.51F, 0F, -0.16F, 0F, 0F, 0F));
        PartDefinition p_d211 = p_hips.addOrReplaceChild("d211", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.96F, 0.54F, 0F, 0F, 1.571F, 0F));
        p_d211.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(65, 0).mirror(false).addBox(-0.99F, 0F, -0.22F, 1.97F, 7.52F, 0.45F)
                        .texOffs(49, 37).mirror(false).addBox(-0.99F, 7.31F, -0.29F, 1.97F, 3.44F, 0.58F)
                        .texOffs(40, 71).mirror(false).addBox(-1.01F, 10.21F, -0.36F, 2.02F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(-0.9F, 0F, -0.16F, 0.05F, 0F, 0F));
        p_d211.addOrReplaceChild("d213", CubeListBuilder.create()
                        .texOffs(72, 0).mirror(false).addBox(-0.99F, 0F, -0.22F, 1.97F, 7.52F, 0.45F)
                        .texOffs(56, 37).mirror(false).addBox(-0.99F, 7.31F, -0.29F, 1.97F, 3.44F, 0.58F)
                        .texOffs(49, 71).mirror(false).addBox(-1.01F, 10.21F, -0.36F, 2.02F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(0.9F, 0F, 0.16F, 0.05F, 0F, 0F));
        PartDefinition p_d214 = p_hips.addOrReplaceChild("d214", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.96F, 0.54F, 0F, 0F, 1.571F, 0F));
        p_d214.addOrReplaceChild("d215", CubeListBuilder.create()
                        .texOffs(79, 0).mirror(false).addBox(-0.99F, 0F, -0.22F, 1.97F, 7.52F, 0.45F)
                        .texOffs(63, 37).mirror(false).addBox(-0.99F, 7.31F, -0.29F, 1.97F, 3.44F, 0.58F)
                        .texOffs(58, 71).mirror(false).addBox(-1.01F, 10.21F, -0.36F, 2.02F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(-0.9F, 0F, -0.16F, -0.05F, 0F, 0F));
        p_d214.addOrReplaceChild("d216", CubeListBuilder.create()
                        .texOffs(86, 0).mirror(false).addBox(-0.99F, 0F, -0.22F, 1.97F, 7.52F, 0.45F)
                        .texOffs(70, 37).mirror(false).addBox(-0.99F, 7.31F, -0.29F, 1.97F, 3.44F, 0.58F)
                        .texOffs(67, 71).mirror(false).addBox(-1.01F, 10.21F, -0.36F, 2.02F, 0.54F, 0.73F),
                PartPose.offsetAndRotation(0.9F, 0F, 0.16F, -0.05F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END hexweaver
    }

    public static LayerDefinition createWardenLayer() {
        // GENERATED-START dusk_warden (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(69, 24).mirror(false).addBox(-3.33F, -1.56F, -1.98F, 6.65F, 3.43F, 3.95F)
                        .texOffs(153, 34).mirror(false).addBox(-3.64F, -1.87F, -2.24F, 7.28F, 1.14F, 4.47F)
                        .texOffs(72, 122).mirror(false).addBox(-0.86F, -2.08F, -2.6F, 1.72F, 1.56F, 0.52F)
                        .texOffs(150, 131).mirror(false).addBox(-0.4F, -1.72F, -2.75F, 0.8F, 0.83F, 0.31F)
                        .texOffs(155, 131).mirror(false).addBox(-2.83F, -1.47F, -2.39F, 0.42F, 0.42F, 0.31F)
                        .texOffs(160, 131).mirror(false).addBox(-1.81F, -1.47F, -2.39F, 0.42F, 0.42F, 0.31F)
                        .texOffs(165, 131).mirror(false).addBox(1.54F, -1.47F, -2.39F, 0.42F, 0.42F, 0.31F)
                        .texOffs(170, 131).mirror(false).addBox(2.56F, -1.47F, -2.39F, 0.42F, 0.42F, 0.31F)
                        .texOffs(79, 122).mirror(false).addBox(-0.52F, -1.82F, -2.96F, 1.04F, 1.04F, 0.42F)
                        .texOffs(161, 106).mirror(false).addBox(2.29F, -0.42F, -3.01F, 1.56F, 1.98F, 1.04F)
                        .texOffs(175, 131).mirror(false).addBox(2.81F, 0.21F, -3.17F, 0.52F, 0.52F, 0.31F),
                PartPose.offsetAndRotation(0F, 9.24F, 0F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(174, 59).mirror(false).addBox(-3.74F, -0.31F, -2.39F, 7.48F, 0.62F, 4.78F),
                PartPose.offsetAndRotation(0F, -1.04F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_d1 = p_hips.addOrReplaceChild("d1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.62F, -2.08F, 0F, 0F, 0F));
        p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(116, 81).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 3.16F, 0.42F)
                        .texOffs(86, 122).mirror(false).addBox(-0.89F, 3.07F, -0.27F, 1.77F, 1.44F, 0.54F)
                        .texOffs(180, 131).mirror(false).addBox(-0.73F, 4.41F, -0.17F, 0.52F, 0.31F, 0.33F)
                        .texOffs(185, 131).mirror(false).addBox(0.08F, 4.41F, -0.17F, 0.52F, 0.29F, 0.33F),
                PartPose.offsetAndRotation(-2.42F, 0F, -0.16F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(123, 81).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 3.12F, 0.42F)
                        .texOffs(93, 122).mirror(false).addBox(-0.89F, 3.03F, -0.27F, 1.77F, 1.43F, 0.54F)
                        .texOffs(190, 131).mirror(false).addBox(-0.73F, 4.35F, -0.17F, 0.52F, 0.23F, 0.33F)
                        .texOffs(195, 131).mirror(false).addBox(0.08F, 4.35F, -0.17F, 0.52F, 0.22F, 0.33F),
                PartPose.offsetAndRotation(-0.81F, 0F, 0.16F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(170, 106).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 2.99F, 0.42F)
                        .texOffs(100, 122).mirror(false).addBox(-0.89F, 2.91F, -0.27F, 1.77F, 1.37F, 0.54F)
                        .texOffs(200, 131).mirror(false).addBox(-0.73F, 4.17F, -0.17F, 0.52F, 0.29F, 0.33F)
                        .texOffs(205, 131).mirror(false).addBox(0.08F, 4.17F, -0.17F, 0.52F, 0.14F, 0.33F),
                PartPose.offsetAndRotation(0.81F, 0F, -0.16F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(130, 81).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 3.19F, 0.42F)
                        .texOffs(107, 122).mirror(false).addBox(-0.89F, 3.1F, -0.27F, 1.77F, 1.46F, 0.54F)
                        .texOffs(210, 131).mirror(false).addBox(-0.73F, 4.46F, -0.17F, 0.52F, 0.31F, 0.33F)
                        .texOffs(215, 131).mirror(false).addBox(0.08F, 4.46F, -0.17F, 0.52F, 0.21F, 0.33F),
                PartPose.offsetAndRotation(2.42F, 0F, 0.16F, -0.08F, 0F, 0F));
        PartDefinition p_d6 = p_hips.addOrReplaceChild("d6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.62F, 2.08F, 0F, 0F, 0F));
        p_d6.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(137, 81).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 3.16F, 0.42F)
                        .texOffs(114, 122).mirror(false).addBox(-0.89F, 3.07F, -0.27F, 1.77F, 1.44F, 0.54F)
                        .texOffs(220, 131).mirror(false).addBox(-0.73F, 4.41F, -0.17F, 0.52F, 0.31F, 0.33F)
                        .texOffs(225, 131).mirror(false).addBox(0.08F, 4.41F, -0.17F, 0.52F, 0.29F, 0.33F),
                PartPose.offsetAndRotation(-2.42F, 0F, -0.16F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(144, 81).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 3.12F, 0.42F)
                        .texOffs(121, 122).mirror(false).addBox(-0.89F, 3.03F, -0.27F, 1.77F, 1.43F, 0.54F)
                        .texOffs(230, 131).mirror(false).addBox(-0.73F, 4.35F, -0.17F, 0.52F, 0.23F, 0.33F)
                        .texOffs(235, 131).mirror(false).addBox(0.08F, 4.35F, -0.17F, 0.52F, 0.22F, 0.33F),
                PartPose.offsetAndRotation(-0.81F, 0F, 0.16F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(177, 106).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 2.99F, 0.42F)
                        .texOffs(128, 122).mirror(false).addBox(-0.89F, 2.91F, -0.27F, 1.77F, 1.37F, 0.54F)
                        .texOffs(240, 131).mirror(false).addBox(-0.73F, 4.17F, -0.17F, 0.52F, 0.29F, 0.33F)
                        .texOffs(245, 131).mirror(false).addBox(0.08F, 4.17F, -0.17F, 0.52F, 0.14F, 0.33F),
                PartPose.offsetAndRotation(0.81F, 0F, -0.16F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(151, 81).mirror(false).addBox(-0.89F, 0F, -0.21F, 1.77F, 3.19F, 0.42F)
                        .texOffs(135, 122).mirror(false).addBox(-0.89F, 3.1F, -0.27F, 1.77F, 1.46F, 0.54F)
                        .texOffs(250, 131).mirror(false).addBox(-0.73F, 4.46F, -0.17F, 0.52F, 0.31F, 0.33F)
                        .texOffs(0, 135).mirror(false).addBox(0.08F, 4.46F, -0.17F, 0.52F, 0.21F, 0.33F),
                PartPose.offsetAndRotation(2.42F, 0F, 0.16F, 0.08F, 0F, 0F));
        PartDefinition p_d11 = p_hips.addOrReplaceChild("d11", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.33F, 0.62F, 0F, 0F, 1.571F, 0F));
        p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(184, 106).mirror(false).addBox(-0.97F, 0F, -0.21F, 1.94F, 2.57F, 0.42F)
                        .texOffs(142, 122).mirror(false).addBox(-0.97F, 2.49F, -0.27F, 1.94F, 1.17F, 0.54F)
                        .texOffs(5, 135).mirror(false).addBox(-0.8F, 3.56F, -0.17F, 0.57F, 0.38F, 0.33F)
                        .texOffs(10, 135).mirror(false).addBox(0.09F, 3.56F, -0.17F, 0.57F, 0.35F, 0.33F),
                PartPose.offsetAndRotation(-0.88F, 0F, -0.18F, 0.1F, 0F, 0F));
        p_d11.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(191, 106).mirror(false).addBox(-0.97F, 0F, -0.21F, 1.94F, 2.52F, 0.42F)
                        .texOffs(149, 122).mirror(false).addBox(-0.97F, 2.45F, -0.27F, 1.94F, 1.15F, 0.54F)
                        .texOffs(15, 135).mirror(false).addBox(-0.8F, 3.5F, -0.17F, 0.57F, 0.28F, 0.33F)
                        .texOffs(20, 135).mirror(false).addBox(0.09F, 3.5F, -0.17F, 0.57F, 0.27F, 0.33F),
                PartPose.offsetAndRotation(0.88F, 0F, 0.18F, 0.1F, 0F, 0F));
        PartDefinition p_d14 = p_hips.addOrReplaceChild("d14", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.33F, 0.62F, 0F, 0F, 1.571F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(198, 106).mirror(false).addBox(-0.97F, 0F, -0.21F, 1.94F, 2.57F, 0.42F)
                        .texOffs(156, 122).mirror(false).addBox(-0.97F, 2.49F, -0.27F, 1.94F, 1.17F, 0.54F)
                        .texOffs(25, 135).mirror(false).addBox(-0.8F, 3.56F, -0.17F, 0.57F, 0.38F, 0.33F)
                        .texOffs(30, 135).mirror(false).addBox(0.09F, 3.56F, -0.17F, 0.57F, 0.35F, 0.33F),
                PartPose.offsetAndRotation(-0.88F, 0F, -0.18F, -0.1F, 0F, 0F));
        p_d14.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(205, 106).mirror(false).addBox(-0.97F, 0F, -0.21F, 1.94F, 2.52F, 0.42F)
                        .texOffs(163, 122).mirror(false).addBox(-0.97F, 2.45F, -0.27F, 1.94F, 1.15F, 0.54F)
                        .texOffs(35, 135).mirror(false).addBox(-0.8F, 3.5F, -0.17F, 0.57F, 0.28F, 0.33F)
                        .texOffs(40, 135).mirror(false).addBox(0.09F, 3.5F, -0.17F, 0.57F, 0.27F, 0.33F),
                PartPose.offsetAndRotation(0.88F, 0F, 0.18F, -0.1F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(92, 24).mirror(false).addBox(-1.61F, -0.52F, -1.72F, 3.22F, 3.95F, 3.43F)
                        .texOffs(180, 34).mirror(false).addBox(-1.25F, 2.6F, -1.4F, 2.49F, 3.95F, 2.81F),
                PartPose.offsetAndRotation(1.87F, 1.46F, 0F, -0.04F, 0F, -0.03F));
        p_left_thigh.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(158, 81).mirror(false).addBox(-1.66F, -0.26F, -1.77F, 3.33F, 0.52F, 3.53F),
                PartPose.offsetAndRotation(0F, 2.7F, 0F, 0.06F, 0F, 0.1F));
        p_left_thigh.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(175, 81).mirror(false).addBox(-1.66F, -0.26F, -1.77F, 3.33F, 0.52F, 3.53F),
                PartPose.offsetAndRotation(0F, 4.05F, 0F, 0.06F, 0F, 0.1F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(193, 34).mirror(false).addBox(-1.35F, 0F, -1.46F, 2.7F, 3.33F, 2.91F)
                        .texOffs(206, 34).mirror(false).addBox(-1.04F, 2.49F, -1.14F, 2.08F, 3.33F, 2.29F)
                        .texOffs(201, 59).mirror(false).addBox(-1.51F, 0.62F, -1.82F, 3.01F, 4.37F, 0.83F)
                        .texOffs(192, 81).mirror(false).addBox(-1.56F, 1.46F, -1.56F, 3.12F, 0.52F, 3.22F)
                        .texOffs(209, 81).mirror(false).addBox(-1.56F, 3.53F, -1.56F, 3.12F, 0.52F, 3.22F)
                        .texOffs(200, 0).mirror(false).addBox(-1.61F, 0.62F, -1.77F, 3.22F, 4.57F, 3.53F)
                        .texOffs(226, 81).mirror(false).addBox(-1.82F, 0.52F, -1.98F, 3.64F, 0.57F, 3.95F)
                        .texOffs(0, 88).mirror(false).addBox(-1.82F, 4.73F, -1.98F, 3.64F, 0.57F, 3.95F)
                        .texOffs(17, 88).mirror(false).addBox(-0.52F, 1.04F, -2.29F, 1.03F, 3.74F, 0.73F),
                PartPose.offsetAndRotation(0F, 6.45F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(212, 59).mirror(false).addBox(-1.46F, 0.42F, -2.18F, 0.88F, 4.68F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(217, 59).mirror(false).addBox(-0.45F, 0.79F, -2.18F, 0.88F, 4.18F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(222, 59).mirror(false).addBox(0.55F, 0.6F, -2.18F, 0.88F, 4.43F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(212, 106).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.62F, 0.26F),
                PartPose.offsetAndRotation(0.36F, 1.5F, -2.26F, 0F, 0F, 0.3F));
        p_left_shin.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(217, 106).mirror(false).addBox(-1.25F, -1.25F, -0.62F, 2.49F, 1.98F, 1.04F),
                PartPose.offsetAndRotation(0F, 0.1F, -1.66F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(170, 122).mirror(false).addBox(-0.42F, -1.16F, -0.42F, 0.83F, 1.23F, 0.83F)
                        .texOffs(45, 135).mirror(false).addBox(-0.3F, -1.61F, -0.3F, 0.6F, 0.56F, 0.6F)
                        .texOffs(50, 135).mirror(false).addBox(-0.15F, -1.87F, -0.15F, 0.3F, 0.37F, 0.3F),
                PartPose.offsetAndRotation(0F, -0.62F, -2.08F, 0.5F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(24, 88).mirror(false).addBox(-1.29F, -0.52F, -1.29F, 2.58F, 1.98F, 2.67F)
                        .texOffs(37, 88).mirror(false).addBox(-1.49F, -0.73F, -1.49F, 2.98F, 0.83F, 3.03F)
                        .texOffs(52, 88).mirror(false).addBox(-1.4F, 0.47F, -2.45F, 2.81F, 0.99F, 3.95F)
                        .texOffs(55, 135).mirror(false).addBox(-1.18F, 0.63F, -3.08F, 2.36F, 0.79F, 0.95F)
                        .texOffs(227, 59).mirror(false).addBox(-1.49F, 0.99F, -2.77F, 2.98F, 0.47F, 4.35F)
                        .texOffs(175, 122).mirror(false).addBox(-0.83F, 0.52F, -3.64F, 1.66F, 0.94F, 1.04F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, -0.04F, 0F, 0F));
        p_left_foot.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(184, 122).mirror(false).addBox(-0.42F, -0.21F, -1.04F, 0.83F, 0.62F, 1.25F),
                PartPose.offsetAndRotation(0F, 0.62F, -3.53F, -0.5F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(228, 106).mirror(false).addBox(-0.57F, -1.68F, -0.57F, 1.14F, 1.78F, 1.14F)
                        .texOffs(64, 135).mirror(false).addBox(-0.41F, -2.32F, -0.41F, 0.82F, 0.81F, 0.82F)
                        .texOffs(69, 135).mirror(false).addBox(-0.21F, -2.7F, -0.21F, 0.41F, 0.54F, 0.41F),
                PartPose.offsetAndRotation(0F, -0.21F, -2.18F, 0.45F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(109, 24).mirror().addBox(-1.61F, -0.52F, -1.72F, 3.22F, 3.95F, 3.43F)
                        .texOffs(219, 34).mirror().addBox(-1.25F, 2.6F, -1.4F, 2.49F, 3.95F, 2.81F),
                PartPose.offsetAndRotation(-1.87F, 1.46F, 0F, -0.04F, 0F, 0.03F));
        p_right_thigh.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(67, 88).mirror().addBox(-1.66F, -0.26F, -1.77F, 3.33F, 0.52F, 3.53F),
                PartPose.offsetAndRotation(0F, 2.7F, 0F, 0.06F, 0F, -0.1F));
        p_right_thigh.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(84, 88).mirror().addBox(-1.66F, -0.26F, -1.77F, 3.33F, 0.52F, 3.53F),
                PartPose.offsetAndRotation(0F, 4.05F, 0F, 0.06F, 0F, -0.1F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(232, 34).mirror().addBox(-1.35F, 0F, -1.46F, 2.7F, 3.33F, 2.91F)
                        .texOffs(0, 43).mirror().addBox(-1.04F, 2.49F, -1.14F, 2.08F, 3.33F, 2.29F)
                        .texOffs(244, 59).mirror().addBox(-1.51F, 0.62F, -1.82F, 3.01F, 4.37F, 0.83F)
                        .texOffs(101, 88).mirror().addBox(-1.56F, 1.46F, -1.56F, 3.12F, 0.52F, 3.22F)
                        .texOffs(118, 88).mirror().addBox(-1.56F, 3.53F, -1.56F, 3.12F, 0.52F, 3.22F)
                        .texOffs(217, 0).mirror().addBox(-1.61F, 0.62F, -1.77F, 3.22F, 4.57F, 3.53F)
                        .texOffs(135, 88).mirror().addBox(-1.82F, 0.52F, -1.98F, 3.64F, 0.57F, 3.95F)
                        .texOffs(152, 88).mirror().addBox(-1.82F, 4.73F, -1.98F, 3.64F, 0.57F, 3.95F)
                        .texOffs(169, 88).mirror().addBox(-0.52F, 1.04F, -2.29F, 1.03F, 3.74F, 0.73F),
                PartPose.offsetAndRotation(0F, 6.45F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(0, 67).mirror().addBox(0.58F, 0.42F, -2.18F, 0.88F, 4.68F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(5, 67).mirror().addBox(-0.43F, 0.79F, -2.18F, 0.88F, 4.18F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(10, 67).mirror().addBox(-1.43F, 0.6F, -2.18F, 0.88F, 4.43F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(237, 106).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.62F, 0.26F),
                PartPose.offsetAndRotation(-0.36F, 1.5F, -2.26F, 0F, 0F, -0.3F));
        p_right_shin.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(242, 106).mirror().addBox(-1.25F, -1.25F, -0.62F, 2.49F, 1.98F, 1.04F),
                PartPose.offsetAndRotation(0F, 0.1F, -1.66F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(191, 122).mirror(false).addBox(-0.42F, -1.16F, -0.42F, 0.83F, 1.23F, 0.83F)
                        .texOffs(74, 135).mirror(false).addBox(-0.3F, -1.61F, -0.3F, 0.6F, 0.56F, 0.6F)
                        .texOffs(79, 135).mirror(false).addBox(-0.15F, -1.87F, -0.15F, 0.3F, 0.37F, 0.3F),
                PartPose.offsetAndRotation(0F, -0.62F, -2.08F, 0.5F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(176, 88).mirror().addBox(-1.29F, -0.52F, -1.29F, 2.58F, 1.98F, 2.67F)
                        .texOffs(189, 88).mirror().addBox(-1.49F, -0.73F, -1.49F, 2.98F, 0.83F, 3.03F)
                        .texOffs(204, 88).mirror().addBox(-1.4F, 0.47F, -2.45F, 2.81F, 0.99F, 3.95F)
                        .texOffs(84, 135).mirror().addBox(-1.18F, 0.63F, -3.08F, 2.36F, 0.79F, 0.95F)
                        .texOffs(15, 67).mirror().addBox(-1.49F, 0.99F, -2.77F, 2.98F, 0.47F, 4.35F)
                        .texOffs(196, 122).mirror().addBox(-0.83F, 0.52F, -3.64F, 1.66F, 0.94F, 1.04F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, -0.04F, 0F, 0F));
        p_right_foot.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(205, 122).mirror().addBox(-0.42F, -0.21F, -1.04F, 0.83F, 0.62F, 1.25F),
                PartPose.offsetAndRotation(0F, 0.62F, -3.53F, -0.5F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(0, 112).mirror(false).addBox(-0.57F, -1.68F, -0.57F, 1.14F, 1.78F, 1.14F)
                        .texOffs(93, 135).mirror(false).addBox(-0.41F, -2.32F, -0.41F, 0.82F, 0.81F, 0.82F)
                        .texOffs(98, 135).mirror(false).addBox(-0.21F, -2.7F, -0.21F, 0.41F, 0.54F, 0.41F),
                PartPose.offsetAndRotation(0F, -0.21F, -2.18F, 0.45F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(133, 0).mirror(false).addBox(-3.01F, -5.2F, -1.77F, 6.03F, 5.41F, 3.53F)
                        .texOffs(219, 88).mirror(false).addBox(-3.17F, -4.37F, -1.98F, 6.34F, 0.83F, 3.95F)
                        .texOffs(0, 94).mirror(false).addBox(-3.17F, -2.91F, -1.98F, 6.34F, 0.83F, 3.95F)
                        .texOffs(23, 94).mirror(false).addBox(-3.17F, -1.46F, -1.98F, 6.34F, 0.83F, 3.95F)
                        .texOffs(13, 43).mirror(false).addBox(-3.43F, -5.2F, -2.39F, 6.86F, 1.46F, 4.78F)
                        .texOffs(32, 67).mirror(false).addBox(-3.53F, -4.11F, -2.49F, 7.07F, 0.36F, 4.99F)
                        .texOffs(126, 24).mirror(false).addBox(-3.56F, -4F, -2.52F, 7.11F, 1.46F, 5.03F)
                        .texOffs(38, 43).mirror(false).addBox(-3.66F, -2.91F, -2.62F, 7.32F, 0.36F, 5.24F)
                        .texOffs(155, 24).mirror(false).addBox(-3.68F, -2.81F, -2.64F, 7.36F, 1.46F, 5.28F)
                        .texOffs(67, 43).mirror(false).addBox(-3.78F, -1.72F, -2.74F, 7.57F, 0.36F, 5.49F)
                        .texOffs(184, 24).mirror(false).addBox(-3.8F, -1.61F, -2.77F, 7.61F, 1.46F, 5.53F)
                        .texOffs(96, 43).mirror(false).addBox(-3.91F, -0.52F, -2.87F, 7.82F, 0.36F, 5.74F),
                PartPose.offsetAndRotation(0F, -1.56F, 0F, 0.02F, 0F, 0F));
        p_torso.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(103, 135).mirror(false).addBox(-0.52F, -0.1F, -0.1F, 1.04F, 0.21F, 0.31F),
                PartPose.offsetAndRotation(0F, -3.95F, -2.08F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(110, 135).mirror(false).addBox(-0.52F, -0.1F, -0.1F, 1.04F, 0.21F, 0.31F),
                PartPose.offsetAndRotation(0F, -2.49F, -2.08F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(117, 135).mirror(false).addBox(-0.52F, -0.1F, -0.1F, 1.04F, 0.21F, 0.31F),
                PartPose.offsetAndRotation(0F, -1.04F, -2.08F, 0F, 0F, 0.6F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(81, 0).mirror(false).addBox(-3.74F, -6.65F, -2.08F, 7.48F, 6.76F, 4.16F)
                        .texOffs(46, 94).mirror(false).addBox(3.43F, -4.78F, -1.87F, 0.52F, 0.73F, 3.95F)
                        .texOffs(57, 94).mirror(false).addBox(3.33F, -2.49F, -1.87F, 0.52F, 0.73F, 3.95F)
                        .texOffs(68, 94).mirror().addBox(-3.95F, -4.78F, -1.87F, 0.52F, 0.73F, 3.95F)
                        .texOffs(79, 94).mirror().addBox(-3.85F, -2.49F, -1.87F, 0.52F, 0.73F, 3.95F)
                        .texOffs(47, 0).mirror(false).addBox(3.74F, -6.65F, -2.49F, 1.04F, 6.24F, 5.2F)
                        .texOffs(64, 0).mirror().addBox(-4.78F, -6.65F, -2.49F, 1.04F, 6.24F, 5.2F),
                PartPose.offsetAndRotation(0F, -5.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_d40 = p_chest.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(59, 67).mirror(false).addBox(0.21F, 0F, -0.62F, 3.64F, 3.53F, 1.04F),
                PartPose.offsetAndRotation(0F, -6.34F, -2.18F, 0.04F, -0.12F, 0F));
        p_d40.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(90, 94).mirror(false).addBox(0.26F, -0.21F, -0.99F, 1.09F, 3.85F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d40.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(97, 94).mirror(false).addBox(1.47F, 0.17F, -0.99F, 1.09F, 3.35F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d40.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(104, 94).mirror(false).addBox(2.69F, -0.02F, -0.99F, 1.09F, 3.6F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d40.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(9, 112).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.12F, 0.26F),
                PartPose.offsetAndRotation(2.46F, 0.71F, -1.06F, 0F, 0F, 0.3F));
        PartDefinition p_d45 = p_chest.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(14, 112).mirror(false).addBox(0.21F, 0F, -0.52F, 3.12F, 2.91F, 0.83F),
                PartPose.offsetAndRotation(0F, -3.12F, -2.08F, -0.05F, -0.1F, 0F));
        p_d45.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(111, 94).mirror(false).addBox(0.26F, -0.21F, -0.88F, 0.91F, 3.22F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d45.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(25, 112).mirror(false).addBox(1.3F, 0.17F, -0.88F, 0.91F, 2.72F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d45.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(30, 112).mirror(false).addBox(2.34F, -0.02F, -0.88F, 0.91F, 2.97F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d49 = p_chest.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(72, 67).mirror(false).addBox(0.21F, 0F, 0F, 3.43F, 4.99F, 0.73F),
                PartPose.offsetAndRotation(0F, -6.24F, 1.66F, 0F, 0.08F, 0F));
        p_d49.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(125, 43).mirror(false).addBox(0.26F, -0.21F, 0.47F, 1.02F, 5.3F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d49.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(83, 67).mirror(false).addBox(1.4F, 0.17F, 0.47F, 1.02F, 4.8F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d49.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(132, 43).mirror(false).addBox(2.55F, -0.02F, 0.47F, 1.02F, 5.05F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(90, 67).mirror(false).addBox(-1.46F, -0.94F, -1.77F, 2.91F, 1.35F, 3.64F),
                PartPose.offsetAndRotation(1.46F, -6.76F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d54 = p_chest.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(105, 67).mirror().addBox(-3.85F, 0F, -0.62F, 3.64F, 3.53F, 1.04F),
                PartPose.offsetAndRotation(0F, -6.34F, -2.18F, 0.04F, 0.12F, 0F));
        p_d54.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(116, 94).mirror().addBox(-1.35F, -0.21F, -0.99F, 1.09F, 3.85F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d54.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(123, 94).mirror().addBox(-2.56F, 0.17F, -0.99F, 1.09F, 3.35F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d54.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(130, 94).mirror().addBox(-3.77F, -0.02F, -0.99F, 1.09F, 3.6F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d54.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(35, 112).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.12F, 0.26F),
                PartPose.offsetAndRotation(-2.46F, 0.71F, -1.06F, 0F, 0F, -0.3F));
        PartDefinition p_d59 = p_chest.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(40, 112).mirror().addBox(-3.33F, 0F, -0.52F, 3.12F, 2.91F, 0.83F),
                PartPose.offsetAndRotation(0F, -3.12F, -2.08F, -0.05F, 0.1F, 0F));
        p_d59.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(137, 94).mirror().addBox(-1.17F, -0.21F, -0.88F, 0.91F, 3.22F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d59.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(51, 112).mirror().addBox(-2.21F, 0.17F, -0.88F, 0.91F, 2.72F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d59.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(56, 112).mirror().addBox(-3.25F, -0.02F, -0.88F, 0.91F, 2.97F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d63 = p_chest.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(118, 67).mirror().addBox(-3.64F, 0F, 0F, 3.43F, 4.99F, 0.73F),
                PartPose.offsetAndRotation(0F, -6.24F, 1.66F, 0F, -0.08F, 0F));
        p_d63.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(139, 43).mirror().addBox(-1.28F, -0.21F, 0.47F, 1.02F, 5.3F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d63.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(129, 67).mirror().addBox(-2.42F, 0.17F, 0.47F, 1.02F, 4.8F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d63.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(146, 43).mirror().addBox(-3.57F, -0.02F, 0.47F, 1.02F, 5.05F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(136, 67).mirror().addBox(-1.46F, -0.94F, -1.77F, 2.91F, 1.35F, 3.64F),
                PartPose.offsetAndRotation(-1.46F, -6.76F, 0F, 0F, 0F, -0.3F));
        p_chest.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(61, 112).mirror(false).addBox(-1.14F, -1.14F, -0.31F, 2.29F, 2.29F, 0.73F),
                PartPose.offsetAndRotation(0F, -4.37F, -3.12F, 0F, 0F, 0.78F));
        p_chest.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(212, 122).mirror(false).addBox(-0.73F, -0.73F, -0.42F, 1.46F, 1.46F, 0.83F),
                PartPose.offsetAndRotation(0F, -4.37F, -3.33F, 0F, 0F, 0.78F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(142, 94).mirror(false).addBox(-0.99F, -1.87F, -0.99F, 1.98F, 2.29F, 1.98F),
                PartPose.offsetAndRotation(0F, -6.76F, -0.21F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(156, 0).mirror(false).addBox(-2.39F, -5.82F, -2.49F, 4.78F, 4.57F, 4.99F)
                        .texOffs(151, 67).mirror(false).addBox(-1.87F, -1.66F, -2.49F, 3.74F, 1.25F, 3.53F)
                        .texOffs(219, 122).mirror(false).addBox(-1.04F, -0.62F, -2.81F, 2.08F, 0.94F, 1.66F)
                        .texOffs(230, 122).mirror(false).addBox(1.34F, -1.92F, -2.62F, 0.77F, 1.16F, 0.42F)
                        .texOffs(151, 94).mirror(false).addBox(1.72F, -1.51F, -2.39F, 0.81F, 1.51F, 2.49F)
                        .texOffs(235, 122).mirror().addBox(-2.1F, -1.92F, -2.62F, 0.77F, 1.16F, 0.42F)
                        .texOffs(160, 94).mirror().addBox(-2.53F, -1.51F, -2.39F, 0.81F, 1.51F, 2.49F)
                        .texOffs(124, 135).mirror(false).addBox(-1.05F, -1.09F, -2.86F, 2.1F, 0.47F, 0.52F)
                        .texOffs(133, 135).mirror(false).addBox(-0.91F, -0.68F, -2.72F, 1.82F, 0.36F, 0.42F)
                        .texOffs(140, 135).mirror(false).addBox(-0.81F, -0.37F, -2.83F, 1.63F, 0.42F, 0.52F)
                        .texOffs(147, 135).mirror(false).addBox(-0.77F, -0.41F, -2.86F, 1.53F, 0.58F, 0.83F),
                PartPose.offsetAndRotation(0F, -1.66F, 0F, 0F, 0F, 0F));
        PartDefinition p_d70 = p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(70, 112).mirror(false).addBox(-1.01F, -0.65F, -0.26F, 2.03F, 1.4F, 1.04F)
                        .texOffs(154, 135).mirror(false).addBox(-0.6F, -0.29F, -0.62F, 1.2F, 0.57F, 0.62F),
                PartPose.offsetAndRotation(1.15F, -3.32F, -2.49F, 0F, -0.12F, -0.3F));
        p_d70.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(240, 122).mirror(false).addBox(-0.74F, 0F, -0.67F, 1.49F, 0.86F, 1.12F),
                PartPose.offsetAndRotation(0F, -0.43F, -0.31F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(81, 112).mirror(false).addBox(-1.33F, -0.78F, -0.99F, 2.65F, 1.04F, 1.98F)
                        .texOffs(0, 127).mirror(false).addBox(-0.7F, -1.3F, -0.42F, 1.61F, 0.73F, 1.56F),
                PartPose.offsetAndRotation(1.15F, -3.97F, -2.6F, 0.12F, -0.12F, -0.4F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(9, 127).mirror(false).addBox(-0.72F, -0.42F, -0.47F, 1.43F, 0.94F, 1.25F),
                PartPose.offsetAndRotation(1.43F, -2.33F, -2.49F, 0.1F, -0.35F, 0.2F));
        PartDefinition p_d73 = p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(92, 112).mirror().addBox(-1.01F, -0.65F, -0.26F, 2.03F, 1.4F, 1.04F)
                        .texOffs(161, 135).mirror().addBox(-0.6F, -0.29F, -0.62F, 1.2F, 0.57F, 0.62F),
                PartPose.offsetAndRotation(-1.15F, -3.32F, -2.49F, 0F, 0.12F, 0.3F));
        p_d73.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(18, 127).mirror(false).addBox(-0.74F, 0F, -0.67F, 1.49F, 0.86F, 1.12F),
                PartPose.offsetAndRotation(0F, -0.43F, -0.31F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(103, 112).mirror().addBox(-1.33F, -0.78F, -0.99F, 2.65F, 1.04F, 1.98F)
                        .texOffs(27, 127).mirror().addBox(-0.7F, -1.3F, -0.42F, 1.61F, 0.73F, 1.56F),
                PartPose.offsetAndRotation(-1.15F, -3.97F, -2.6F, 0.12F, 0.12F, 0.4F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(36, 127).mirror().addBox(-0.72F, -0.42F, -0.47F, 1.43F, 0.94F, 1.25F),
                PartPose.offsetAndRotation(-1.43F, -2.33F, -2.49F, 0.1F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(45, 127).mirror(false).addBox(-0.29F, 0F, -0.48F, 0.58F, 1.28F, 0.64F)
                        .texOffs(168, 135).mirror(false).addBox(-0.45F, 0.87F, -0.64F, 0.9F, 0.58F, 0.77F),
                PartPose.offsetAndRotation(0F, -3.53F, -2.49F, -0.22F, 0F, 0F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(50, 127).mirror(false).addBox(-0.08F, 0F, -0.1F, 0.17F, 1.56F, 0.31F),
                PartPose.offsetAndRotation(1.14F, -2.7F, -2.65F, 0F, 0F, 0.06F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(55, 127).mirror(false).addBox(-0.08F, 0F, -0.1F, 0.17F, 1.56F, 0.31F),
                PartPose.offsetAndRotation(-1.14F, -2.7F, -2.65F, 0F, 0F, -0.06F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(60, 127).mirror(false).addBox(-0.23F, -0.57F, 3.95F, 0.46F, 0.73F, 1.35F)
                        .texOffs(173, 135).mirror(false).addBox(-0.17F, -0.52F, 4.99F, 0.33F, 0.42F, 0.83F)
                        .texOffs(114, 112).mirror(false).addBox(0.21F, -0.31F, 0.42F, 0.21F, 0.73F, 2.7F)
                        .texOffs(178, 135).mirror(false).addBox(-0.42F, 0.31F, 1.46F, 0.83F, 0.73F, 0.31F)
                        .texOffs(183, 135).mirror(false).addBox(-0.42F, 0.42F, 2.29F, 0.83F, 0.62F, 0.31F),
                PartPose.offsetAndRotation(2.29F, -3.33F, 0.21F, 0.45F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(168, 67).mirror(false).addBox(-0.29F, -0.57F, 0F, 0.58F, 1.04F, 3.53F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, -0.16F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(153, 43).mirror(false).addBox(-0.29F, -0.57F, 0F, 0.58F, 1.04F, 4.37F),
                PartPose.offsetAndRotation(0F, 0.1F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(179, 67).mirror(false).addBox(-0.29F, -0.57F, 0F, 0.58F, 1.04F, 3.53F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(67, 127).mirror().addBox(-0.23F, -0.57F, 3.95F, 0.46F, 0.73F, 1.35F)
                        .texOffs(188, 135).mirror().addBox(-0.17F, -0.52F, 4.99F, 0.33F, 0.42F, 0.83F)
                        .texOffs(123, 112).mirror().addBox(-0.42F, -0.31F, 0.42F, 0.21F, 0.73F, 2.7F)
                        .texOffs(193, 135).mirror().addBox(-0.42F, 0.31F, 1.46F, 0.83F, 0.73F, 0.31F)
                        .texOffs(198, 135).mirror().addBox(-0.42F, 0.42F, 2.29F, 0.83F, 0.62F, 0.31F),
                PartPose.offsetAndRotation(-2.29F, -3.33F, 0.21F, 0.45F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(190, 67).mirror().addBox(-0.29F, -0.57F, 0F, 0.58F, 1.04F, 3.53F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, -0.16F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(166, 43).mirror().addBox(-0.29F, -0.57F, 0F, 0.58F, 1.04F, 4.37F),
                PartPose.offsetAndRotation(0F, 0.1F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(201, 67).mirror().addBox(-0.29F, -0.57F, 0F, 0.58F, 1.04F, 3.53F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -3.12F, 2.91F, 0.12F, 0F, 0F));
        PartDefinition p_hair_2 = p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(74, 127).mirror(false).addBox(-1.98F, 0.62F, -0.52F, 3.95F, 0.52F, 1.14F),
                PartPose.offsetAndRotation(0F, 4.99F, 0F, 0.05F, 0F, 0F));
        p_hair_2.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(132, 112).mirror(false).addBox(-0.57F, 0F, -0.36F, 1.14F, 2.86F, 0.73F)
                        .texOffs(139, 112).mirror(false).addBox(-0.33F, 2.41F, -0.23F, 0.66F, 2.06F, 0.47F),
                PartPose.offsetAndRotation(-1.48F, -0.62F, 0F, 0.03F, 0F, 0.045F));
        p_hair_2.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(169, 94).mirror(false).addBox(-0.57F, 0F, -0.36F, 1.14F, 3.26F, 0.73F)
                        .texOffs(144, 112).mirror(false).addBox(-0.33F, 2.75F, -0.23F, 0.66F, 2.34F, 0.47F),
                PartPose.offsetAndRotation(-0.49F, -0.62F, 0.1F, 0.03F, 0F, 0.015F));
        p_hair_2.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(176, 94).mirror(false).addBox(-0.57F, 0F, -0.36F, 1.14F, 3.26F, 0.73F)
                        .texOffs(149, 112).mirror(false).addBox(-0.33F, 2.75F, -0.23F, 0.66F, 2.34F, 0.47F),
                PartPose.offsetAndRotation(0.49F, -0.62F, 0F, 0.03F, 0F, -0.015F));
        p_hair_2.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(154, 112).mirror(false).addBox(-0.57F, 0F, -0.36F, 1.14F, 2.86F, 0.73F)
                        .texOffs(161, 112).mirror(false).addBox(-0.33F, 2.41F, -0.23F, 0.66F, 2.06F, 0.47F),
                PartPose.offsetAndRotation(1.48F, -0.62F, 0.1F, 0.03F, 0F, -0.045F));
        p_hair.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(212, 67).mirror(false).addBox(-0.68F, 0F, -0.47F, 1.35F, 4.12F, 0.94F)
                        .texOffs(166, 112).mirror(false).addBox(-0.39F, 3.48F, -0.3F, 0.78F, 2.96F, 0.6F),
                PartPose.offsetAndRotation(-1.79F, 0F, 0F, 0F, 0F, 0.045F));
        p_hair.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(219, 67).mirror(false).addBox(-0.68F, 0F, -0.47F, 1.35F, 4.12F, 0.94F)
                        .texOffs(171, 112).mirror(false).addBox(-0.39F, 3.48F, -0.3F, 0.78F, 2.96F, 0.6F),
                PartPose.offsetAndRotation(-0.6F, 0F, 0.1F, 0.02F, 0F, 0.015F));
        p_hair.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(226, 67).mirror(false).addBox(-0.68F, 0F, -0.47F, 1.35F, 4.12F, 0.94F)
                        .texOffs(176, 112).mirror(false).addBox(-0.39F, 3.48F, -0.3F, 0.78F, 2.96F, 0.6F),
                PartPose.offsetAndRotation(0.6F, 0F, 0F, 0F, 0F, -0.015F));
        p_hair.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(233, 67).mirror(false).addBox(-0.68F, 0F, -0.47F, 1.35F, 4.12F, 0.94F)
                        .texOffs(181, 112).mirror(false).addBox(-0.39F, 3.48F, -0.3F, 0.78F, 2.96F, 0.6F),
                PartPose.offsetAndRotation(1.79F, 0F, 0.1F, 0.02F, 0F, -0.045F));
        PartDefinition p_helm = p_head.addOrReplaceChild("helm", CubeListBuilder.create()
                        .texOffs(108, 0).mirror(false).addBox(-2.7F, -3.12F, -2.91F, 5.41F, 4.99F, 5.61F)
                        .texOffs(203, 135).mirror(false).addBox(0.31F, -1.3F, -3.27F, 2.18F, 0.94F, 0.42F)
                        .texOffs(212, 135).mirror().addBox(-2.49F, -1.3F, -3.27F, 2.18F, 0.94F, 0.42F)
                        .texOffs(179, 43).mirror(false).addBox(-2.58F, -3.47F, -2.68F, 5.15F, 0.71F, 5.36F)
                        .texOffs(213, 24).mirror(false).addBox(-1.85F, -3.47F, -3.2F, 3.71F, 0.55F, 6.4F)
                        .texOffs(183, 94).mirror(false).addBox(-3.1F, -3.47F, -1.93F, 6.19F, 0.55F, 3.86F)
                        .texOffs(0, 74).mirror(false).addBox(-2.3F, -4.02F, -2.39F, 4.6F, 0.71F, 4.78F)
                        .texOffs(204, 43).mirror(false).addBox(-1.65F, -4.02F, -2.91F, 3.31F, 0.55F, 5.82F)
                        .texOffs(206, 94).mirror(false).addBox(-2.82F, -4.02F, -1.72F, 5.64F, 0.55F, 3.44F)
                        .texOffs(227, 94).mirror(false).addBox(-1.56F, -4.57F, -1.62F, 3.12F, 0.71F, 3.24F)
                        .texOffs(21, 74).mirror(false).addBox(-1.12F, -4.57F, -2.14F, 2.25F, 0.55F, 4.28F)
                        .texOffs(186, 112).mirror(false).addBox(-2.08F, -4.57F, -1.17F, 4.16F, 0.55F, 2.34F),
                PartPose.offsetAndRotation(0F, -3.12F, 0F, 0F, 0F, 0F));
        PartDefinition p_d93 = p_helm.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(203, 112).mirror(false).addBox(0.16F, 0.31F, -0.52F, 2.7F, 2.49F, 0.83F),
                PartPose.offsetAndRotation(0F, -0.62F, -3.01F, 0.03F, -0.18F, 0F));
        p_d93.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(212, 112).mirror(false).addBox(0.21F, 0.1F, -0.88F, 0.78F, 2.81F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d93.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(217, 112).mirror(false).addBox(1.11F, 0.48F, -0.88F, 0.78F, 2.31F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d93.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(222, 112).mirror(false).addBox(2.01F, 0.29F, -0.88F, 0.78F, 2.56F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d97 = p_helm.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(227, 112).mirror(false).addBox(0F, 0F, -0.52F, 2.91F, 2.08F, 0.83F),
                PartPose.offsetAndRotation(0F, -3.33F, -3.01F, -0.1F, -0.14F, 0F));
        p_d97.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(236, 112).mirror(false).addBox(0.05F, -0.21F, -0.88F, 0.85F, 2.39F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d97.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(87, 127).mirror(false).addBox(1.02F, 0.17F, -0.88F, 0.85F, 1.89F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d97.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(241, 112).mirror(false).addBox(1.99F, -0.02F, -0.88F, 0.85F, 2.14F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_helm.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(221, 135).mirror(false).addBox(-0.62F, -0.21F, -0.16F, 1.25F, 0.42F, 0.31F),
                PartPose.offsetAndRotation(1.35F, -0.83F, -3.43F, 0F, 0F, -0.2F));
        PartDefinition p_d102 = p_helm.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(38, 74).mirror(false).addBox(-2.49F, 0F, -0.31F, 4.99F, 4.78F, 0.62F),
                PartPose.offsetAndRotation(2.7F, -3.12F, 0F, 0F, -1.571F, 0F));
        p_d102.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(225, 43).mirror(false).addBox(-2.44F, -0.21F, -0.68F, 1.12F, 5.09F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d102.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(51, 74).mirror(false).addBox(-1.2F, 0.17F, -0.68F, 1.12F, 4.59F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d102.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(58, 74).mirror(false).addBox(0.05F, -0.02F, -0.68F, 1.12F, 4.84F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d102.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(232, 43).mirror(false).addBox(1.3F, -0.21F, -0.68F, 1.12F, 5.09F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d107 = p_helm.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(244, 94).mirror(false).addBox(-0.68F, -1.77F, -0.68F, 1.35F, 2.08F, 1.35F),
                PartPose.offsetAndRotation(2.6F, -2.49F, -0.62F, -0.3F, 0F, 0.7F));
        PartDefinition p_d108 = p_d107.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(0, 100).mirror(false).addBox(-0.52F, -1.77F, -0.52F, 1.04F, 2.08F, 1.04F),
                PartPose.offsetAndRotation(0F, -1.61F, 0F, -0.2F, 0F, -0.3F));
        p_d108.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(92, 127).mirror(false).addBox(-0.31F, -1.66F, -0.31F, 0.62F, 1.98F, 0.62F),
                PartPose.offsetAndRotation(0F, -1.61F, 0F, -0.2F, 0F, -0.3F));
        PartDefinition p_d110 = p_helm.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(246, 112).mirror().addBox(-2.86F, 0.31F, -0.52F, 2.7F, 2.49F, 0.83F),
                PartPose.offsetAndRotation(0F, -0.62F, -3.01F, 0.03F, 0.18F, 0F));
        p_d110.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(0, 117).mirror().addBox(-0.98F, 0.1F, -0.88F, 0.78F, 2.81F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d110.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(5, 117).mirror().addBox(-1.89F, 0.48F, -0.88F, 0.78F, 2.31F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d110.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(10, 117).mirror().addBox(-2.79F, 0.29F, -0.88F, 0.78F, 2.56F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d114 = p_helm.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(15, 117).mirror().addBox(-2.91F, 0F, -0.52F, 2.91F, 2.08F, 0.83F),
                PartPose.offsetAndRotation(0F, -3.33F, -3.01F, -0.1F, 0.14F, 0F));
        p_d114.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(24, 117).mirror().addBox(-0.9F, -0.21F, -0.88F, 0.85F, 2.39F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d114.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(97, 127).mirror().addBox(-1.87F, 0.17F, -0.88F, 0.85F, 1.89F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d114.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(29, 117).mirror().addBox(-2.84F, -0.02F, -0.88F, 0.85F, 2.14F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_helm.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(228, 135).mirror(false).addBox(-0.62F, -0.21F, -0.16F, 1.25F, 0.42F, 0.31F),
                PartPose.offsetAndRotation(-1.35F, -0.83F, -3.43F, 0F, 0F, 0.2F));
        PartDefinition p_d119 = p_helm.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(65, 74).mirror(false).addBox(-2.49F, 0F, -0.31F, 4.99F, 4.78F, 0.62F),
                PartPose.offsetAndRotation(-2.7F, -3.12F, 0F, 0F, 1.571F, 0F));
        p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(239, 43).mirror(false).addBox(-2.44F, -0.21F, -0.68F, 1.12F, 5.09F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d119.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(78, 74).mirror(false).addBox(-1.2F, 0.17F, -0.68F, 1.12F, 4.59F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d119.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(85, 74).mirror(false).addBox(0.05F, -0.02F, -0.68F, 1.12F, 4.84F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d119.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(246, 43).mirror(false).addBox(1.3F, -0.21F, -0.68F, 1.12F, 5.09F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d124 = p_helm.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(9, 100).mirror().addBox(-0.68F, -1.77F, -0.68F, 1.35F, 2.08F, 1.35F),
                PartPose.offsetAndRotation(-2.6F, -2.49F, -0.62F, -0.3F, 0F, -0.7F));
        PartDefinition p_d125 = p_d124.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(18, 100).mirror().addBox(-0.52F, -1.77F, -0.52F, 1.04F, 2.08F, 1.04F),
                PartPose.offsetAndRotation(0F, -1.61F, 0F, -0.2F, 0F, 0.3F));
        p_d125.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(102, 127).mirror().addBox(-0.31F, -1.66F, -0.31F, 0.62F, 1.98F, 0.62F),
                PartPose.offsetAndRotation(0F, -1.61F, 0F, -0.2F, 0F, 0.3F));
        PartDefinition p_crest = p_helm.addOrReplaceChild("crest", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -3.95F, -0.52F, -0.25F, 0F, 0F));
        p_crest.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(34, 117).mirror(false).addBox(-0.49F, -2.45F, -0.49F, 0.99F, 2.61F, 0.99F)
                        .texOffs(107, 127).mirror(false).addBox(-0.36F, -3.4F, -0.36F, 0.71F, 1.19F, 0.71F)
                        .texOffs(235, 135).mirror(false).addBox(-0.18F, -3.95F, -0.18F, 0.36F, 0.79F, 0.36F),
                PartPose.offsetAndRotation(0F, 0.21F, -1.66F, 0F, 0F, 0.1F));
        p_crest.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(27, 100).mirror(false).addBox(-0.49F, -2.96F, -0.49F, 0.99F, 3.16F, 0.99F)
                        .texOffs(112, 127).mirror(false).addBox(-0.36F, -4.11F, -0.36F, 0.71F, 1.43F, 0.71F)
                        .texOffs(240, 135).mirror(false).addBox(-0.18F, -4.78F, -0.18F, 0.36F, 0.96F, 0.36F),
                PartPose.offsetAndRotation(0F, 0.21F, -0.68F, -0.15F, 0F, -0.1F));
        p_crest.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(39, 117).mirror(false).addBox(-0.49F, -2.45F, -0.49F, 0.99F, 2.61F, 0.99F)
                        .texOffs(117, 127).mirror(false).addBox(-0.36F, -3.4F, -0.36F, 0.71F, 1.19F, 0.71F)
                        .texOffs(245, 135).mirror(false).addBox(-0.18F, -3.95F, -0.18F, 0.36F, 0.79F, 0.36F),
                PartPose.offsetAndRotation(0F, 0.21F, 0.31F, -0.3F, 0F, 0.1F));
        p_crest.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(44, 117).mirror(false).addBox(-0.49F, -1.93F, -0.49F, 0.99F, 2.06F, 0.99F)
                        .texOffs(250, 135).mirror(false).addBox(-0.36F, -2.68F, -0.36F, 0.71F, 0.94F, 0.71F)
                        .texOffs(0, 138).mirror(false).addBox(-0.18F, -3.12F, -0.18F, 0.36F, 0.62F, 0.36F),
                PartPose.offsetAndRotation(0F, 0.21F, 1.3F, -0.45F, 0F, -0.1F));
        p_crest.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(122, 127).mirror(false).addBox(-0.49F, -1.42F, -0.49F, 0.99F, 1.51F, 0.99F)
                        .texOffs(5, 138).mirror(false).addBox(-0.36F, -1.97F, -0.36F, 0.71F, 0.69F, 0.71F)
                        .texOffs(10, 138).mirror(false).addBox(-0.18F, -2.29F, -0.18F, 0.36F, 0.46F, 0.36F),
                PartPose.offsetAndRotation(0F, 0.21F, 2.29F, -0.6F, 0F, 0.1F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(92, 74).mirror(false).addBox(-1.3F, -1.25F, -1.46F, 2.6F, 2.08F, 2.91F)
                        .texOffs(0, 51).mirror(false).addBox(-1.2F, 0.42F, -1.3F, 2.39F, 3.33F, 2.6F)
                        .texOffs(13, 51).mirror(false).addBox(-0.99F, 2.91F, -1.09F, 1.98F, 3.33F, 2.18F),
                PartPose.offsetAndRotation(4.78F, -5.72F, 0F, 0F, 0F, -0.06F));
        p_left_arm.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(49, 117).mirror(false).addBox(-1.35F, -0.31F, -1.46F, 2.7F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 1.66F, 0F, 0.08F, 0F, 0.14F));
        p_left_arm.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(62, 117).mirror(false).addBox(-1.35F, -0.31F, -1.46F, 2.7F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 3.33F, 0F, 0.08F, 0F, 0.14F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(24, 51).mirror(false).addBox(-1.04F, 0F, -1.14F, 2.08F, 3.12F, 2.29F)
                        .texOffs(105, 74).mirror(false).addBox(-0.78F, 2.29F, -0.83F, 1.56F, 3.12F, 1.66F)
                        .texOffs(37, 51).mirror(false).addBox(-1.09F, 0.52F, -1.2F, 2.18F, 3.74F, 2.39F)
                        .texOffs(32, 100).mirror(false).addBox(-0.94F, 0.42F, -1.56F, 1.87F, 3.95F, 0.62F)
                        .texOffs(75, 117).mirror(false).addBox(-0.12F, 1.04F, -1.72F, 0.25F, 2.49F, 0.31F)
                        .texOffs(80, 117).mirror(false).addBox(-1.25F, 0.94F, -1.35F, 2.6F, 0.42F, 2.7F)
                        .texOffs(93, 117).mirror(false).addBox(-1.25F, 3.12F, -1.35F, 2.6F, 0.42F, 2.7F)
                        .texOffs(234, 0).mirror(false).addBox(-1.51F, 0.21F, -1.61F, 3.01F, 4.57F, 3.22F)
                        .texOffs(39, 100).mirror(false).addBox(-1.72F, 0.1F, -1.82F, 3.43F, 0.57F, 3.64F)
                        .texOffs(56, 100).mirror(false).addBox(-1.72F, 4.31F, -1.82F, 3.43F, 0.57F, 3.64F)
                        .texOffs(73, 100).mirror(false).addBox(-0.48F, 0.62F, -2.13F, 0.96F, 3.74F, 0.73F),
                PartPose.offsetAndRotation(0F, 5.82F, 0F, -0.12F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d134", CubeListBuilder.create()
                        .texOffs(236, 24).mirror(false).addBox(0.83F, 0.21F, -1.04F, 0.73F, 4.37F, 2.08F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(106, 117).mirror(false).addBox(-0.6F, 0F, -0.98F, 1.2F, 1.35F, 1.96F),
                PartPose.offsetAndRotation(0F, 5.2F, 0F, 0F, 0F, 0F));
        PartDefinition p_d135 = p_left_hand.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(127, 127).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.41F, 1.01F, 0.41F),
                PartPose.offsetAndRotation(0.11F, 1.25F, -0.74F, -0.15F, 0F, 0.138F));
        p_d135.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(15, 138).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.35F, 0.92F, 0.35F)
                        .texOffs(20, 138).mirror(false).addBox(-0.11F, 0.85F, -0.11F, 0.22F, 0.52F, 0.22F),
                PartPose.offsetAndRotation(0F, 0.92F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d137 = p_left_hand.addOrReplaceChild("d137", CubeListBuilder.create()
                        .texOffs(132, 127).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.41F, 1.18F, 0.41F),
                PartPose.offsetAndRotation(0.11F, 1.25F, -0.25F, -0.05F, 0F, 0.138F));
        p_d137.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(137, 127).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.35F, 1.07F, 0.35F)
                        .texOffs(25, 138).mirror(false).addBox(-0.11F, 0.98F, -0.11F, 0.22F, 0.52F, 0.22F),
                PartPose.offsetAndRotation(0F, 1.07F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d139 = p_left_hand.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(142, 127).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.41F, 1.18F, 0.41F),
                PartPose.offsetAndRotation(0.11F, 1.25F, 0.25F, 0.05F, 0F, 0.138F));
        p_d139.addOrReplaceChild("d140", CubeListBuilder.create()
                        .texOffs(147, 127).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.35F, 1.07F, 0.35F)
                        .texOffs(30, 138).mirror(false).addBox(-0.11F, 0.98F, -0.11F, 0.22F, 0.52F, 0.22F),
                PartPose.offsetAndRotation(0F, 1.07F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d141 = p_left_hand.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(152, 127).mirror(false).addBox(-0.21F, 0F, -0.21F, 0.41F, 1.01F, 0.41F),
                PartPose.offsetAndRotation(0.11F, 1.25F, 0.74F, 0.15F, 0F, 0.138F));
        p_d141.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(35, 138).mirror(false).addBox(-0.18F, 0F, -0.18F, 0.35F, 0.92F, 0.35F)
                        .texOffs(40, 138).mirror(false).addBox(-0.11F, 0.85F, -0.11F, 0.22F, 0.52F, 0.22F),
                PartPose.offsetAndRotation(0F, 0.92F, 0F, 0F, 0F, 0.25F));
        p_left_hand.addOrReplaceChild("d143", CubeListBuilder.create()
                        .texOffs(157, 127).mirror(false).addBox(-0.22F, 0F, -0.22F, 0.44F, 1.42F, 0.44F)
                        .texOffs(45, 138).mirror(false).addBox(-0.12F, 1.33F, -0.12F, 0.25F, 0.42F, 0.25F),
                PartPose.offsetAndRotation(-0.19F, 0.47F, -0.77F, -0.55F, 0F, 0.15F));
        p_left_forearm.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(162, 127).mirror(false).addBox(-0.47F, -1.55F, -0.47F, 0.94F, 1.65F, 0.94F)
                        .texOffs(50, 138).mirror(false).addBox(-0.34F, -2.15F, -0.34F, 0.67F, 0.75F, 0.67F)
                        .texOffs(55, 138).mirror(false).addBox(-0.17F, -2.49F, -0.17F, 0.34F, 0.5F, 0.34F),
                PartPose.offsetAndRotation(1.35F, 0.62F, 0.62F, -0.4F, 0F, 0.7F));
        PartDefinition p_left_pauldron = p_left_arm.addOrReplaceChild("left_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.42F, -1.25F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d145 = p_left_pauldron.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(50, 51).mirror(false).addBox(-1.9F, -1.6F, -2.18F, 3.79F, 1.02F, 4.37F),
                PartPose.offsetAndRotation(0.1F, 0F, 0F, 0F, 0F, 0.12F));
        p_d145.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(0, 34).mirror(false).addBox(-2.49F, -0.8F, -2.6F, 4.99F, 1.46F, 5.2F)
                        .texOffs(69, 51).mirror(false).addBox(-2.62F, 0.55F, -2.75F, 5.3F, 0.42F, 5.51F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.05F));
        p_d145.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(94, 51).mirror(false).addBox(-2.35F, -0.8F, -2.47F, 4.69F, 1.46F, 4.94F)
                        .texOffs(115, 51).mirror(false).addBox(-2.47F, 0.55F, -2.62F, 5F, 0.42F, 5.25F),
                PartPose.offsetAndRotation(0.36F, 1.05F, 0F, 0F, 0F, 0.07F));
        p_d145.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(138, 51).mirror(false).addBox(-2.2F, -0.8F, -2.34F, 4.39F, 1.46F, 4.68F)
                        .texOffs(114, 74).mirror(false).addBox(-2.32F, 0.55F, -2.49F, 4.7F, 0.42F, 4.99F),
                PartPose.offsetAndRotation(0.73F, 2.1F, 0F, 0F, 0F, 0.19F));
        p_d145.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(159, 51).mirror(false).addBox(-2.05F, -0.8F, -2.21F, 4.09F, 1.46F, 4.42F)
                        .texOffs(135, 74).mirror(false).addBox(-2.17F, 0.55F, -2.36F, 4.4F, 0.42F, 4.73F),
                PartPose.offsetAndRotation(1.09F, 3.14F, 0F, 0F, 0F, 0.31F));
        PartDefinition p_left_crystal_0 = p_left_pauldron.addOrReplaceChild("left_crystal_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.83F, -1.25F, -0.83F, -0.2F, 0F, 0.4F));
        PartDefinition p_d150 = p_left_crystal_0.addOrReplaceChild("d150", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d150.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(78, 100).mirror(false).addBox(-0.57F, -2.19F, -0.57F, 1.14F, 2.33F, 1.14F)
                        .texOffs(167, 127).mirror(false).addBox(-0.41F, -3.04F, -0.41F, 0.82F, 1.06F, 0.82F)
                        .texOffs(60, 138).mirror(false).addBox(-0.21F, -3.53F, -0.21F, 0.41F, 0.71F, 0.41F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, 0F, 0F, 0F));
        p_d150.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(172, 127).mirror(false).addBox(-0.4F, -1.25F, -0.4F, 0.8F, 1.33F, 0.8F)
                        .texOffs(65, 138).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 0.6F, 0.58F)
                        .texOffs(70, 138).mirror(false).addBox(-0.14F, -2.01F, -0.14F, 0.29F, 0.4F, 0.29F),
                PartPose.offsetAndRotation(-0.23F, 0.21F, -0.88F, 0.338F, 0F, -0.089F));
        p_d150.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(177, 127).mirror(false).addBox(-0.4F, -1.51F, -0.4F, 0.8F, 1.61F, 0.8F)
                        .texOffs(75, 138).mirror(false).addBox(-0.29F, -2.1F, -0.29F, 0.58F, 0.73F, 0.58F)
                        .texOffs(80, 138).mirror(false).addBox(-0.14F, -2.44F, -0.14F, 0.29F, 0.49F, 0.29F),
                PartPose.offsetAndRotation(-0.43F, 0.21F, 0.81F, -0.31F, 0F, -0.163F));
        p_d150.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(182, 127).mirror(false).addBox(-0.4F, -0.99F, -0.4F, 0.8F, 1.05F, 0.8F)
                        .texOffs(85, 138).mirror(false).addBox(-0.29F, -1.37F, -0.29F, 0.58F, 0.48F, 0.58F)
                        .texOffs(90, 138).mirror(false).addBox(-0.14F, -1.59F, -0.14F, 0.29F, 0.32F, 0.29F),
                PartPose.offsetAndRotation(0.86F, 0.21F, -0.31F, 0.119F, 0F, 0.329F));
        PartDefinition p_left_crystal_1 = p_left_pauldron.addOrReplaceChild("left_crystal_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.46F, -1.25F, 1.04F, 0.3F, 0F, 0.7F));
        PartDefinition p_d155 = p_left_crystal_1.addOrReplaceChild("d155", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d155.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(115, 117).mirror(false).addBox(-0.57F, -1.68F, -0.57F, 1.14F, 1.78F, 1.14F)
                        .texOffs(95, 138).mirror(false).addBox(-0.41F, -2.32F, -0.41F, 0.82F, 0.81F, 0.82F)
                        .texOffs(100, 138).mirror(false).addBox(-0.21F, -2.7F, -0.21F, 0.41F, 0.54F, 0.41F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, 0F, 0F, 0F));
        p_d155.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(187, 127).mirror(false).addBox(-0.4F, -0.96F, -0.4F, 0.8F, 1.02F, 0.8F)
                        .texOffs(105, 138).mirror(false).addBox(-0.29F, -1.32F, -0.29F, 0.58F, 0.46F, 0.58F)
                        .texOffs(110, 138).mirror(false).addBox(-0.14F, -1.54F, -0.14F, 0.29F, 0.31F, 0.29F),
                PartPose.offsetAndRotation(-0.87F, 0.21F, -0.28F, 0.108F, 0F, -0.333F));
        p_d155.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(192, 127).mirror(false).addBox(-0.4F, -1.16F, -0.4F, 0.8F, 1.23F, 0.8F)
                        .texOffs(115, 138).mirror(false).addBox(-0.29F, -1.6F, -0.29F, 0.58F, 0.56F, 0.58F)
                        .texOffs(120, 138).mirror(false).addBox(-0.14F, -1.86F, -0.14F, 0.29F, 0.37F, 0.29F),
                PartPose.offsetAndRotation(0.45F, 0.21F, 0.8F, -0.304F, 0F, 0.173F));
        p_d155.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(125, 138).mirror(false).addBox(-0.4F, -0.75F, -0.4F, 0.8F, 0.8F, 0.8F)
                        .texOffs(130, 138).mirror(false).addBox(-0.29F, -1.05F, -0.29F, 0.58F, 0.36F, 0.58F)
                        .texOffs(135, 138).mirror(false).addBox(-0.14F, -1.22F, -0.14F, 0.29F, 0.24F, 0.29F),
                PartPose.offsetAndRotation(0.2F, 0.21F, -0.89F, 0.341F, 0F, 0.078F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(156, 74).mirror().addBox(-1.3F, -1.25F, -1.46F, 2.6F, 2.08F, 2.91F)
                        .texOffs(180, 51).mirror().addBox(-1.2F, 0.42F, -1.3F, 2.39F, 3.33F, 2.6F)
                        .texOffs(193, 51).mirror().addBox(-0.99F, 2.91F, -1.09F, 1.98F, 3.33F, 2.18F),
                PartPose.offsetAndRotation(-4.78F, -5.72F, 0F, 0F, 0F, 0.06F));
        p_right_arm.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(124, 117).mirror().addBox(-1.35F, -0.31F, -1.46F, 2.7F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 1.66F, 0F, 0.08F, 0F, -0.14F));
        p_right_arm.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(137, 117).mirror().addBox(-1.35F, -0.31F, -1.46F, 2.7F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 3.33F, 0F, 0.08F, 0F, -0.14F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(204, 51).mirror().addBox(-1.04F, 0F, -1.14F, 2.08F, 3.12F, 2.29F)
                        .texOffs(169, 74).mirror().addBox(-0.78F, 2.29F, -0.83F, 1.56F, 3.12F, 1.66F)
                        .texOffs(217, 51).mirror().addBox(-1.09F, 0.52F, -1.2F, 2.18F, 3.74F, 2.39F)
                        .texOffs(87, 100).mirror().addBox(-0.94F, 0.42F, -1.56F, 1.87F, 3.95F, 0.62F)
                        .texOffs(150, 117).mirror().addBox(-0.12F, 1.04F, -1.72F, 0.25F, 2.49F, 0.31F)
                        .texOffs(155, 117).mirror().addBox(-1.25F, 0.94F, -1.35F, 2.6F, 0.42F, 2.7F)
                        .texOffs(168, 117).mirror().addBox(-1.25F, 3.12F, -1.35F, 2.6F, 0.42F, 2.7F)
                        .texOffs(0, 24).mirror().addBox(-1.51F, 0.21F, -1.61F, 3.01F, 4.57F, 3.22F)
                        .texOffs(94, 100).mirror().addBox(-1.72F, 0.1F, -1.82F, 3.43F, 0.57F, 3.64F)
                        .texOffs(111, 100).mirror().addBox(-1.72F, 4.31F, -1.82F, 3.43F, 0.57F, 3.64F)
                        .texOffs(128, 100).mirror().addBox(-0.48F, 0.62F, -2.13F, 0.96F, 3.74F, 0.73F),
                PartPose.offsetAndRotation(0F, 5.82F, 0F, -0.12F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(23, 34).mirror().addBox(-1.56F, 0.21F, -1.04F, 0.73F, 4.37F, 2.08F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(133, 100).mirror().addBox(-0.89F, 0F, -0.79F, 1.78F, 2.49F, 1.68F)
                        .texOffs(140, 138).mirror().addBox(-0.99F, 0.16F, -1.22F, 1.98F, 0.5F, 0.67F)
                        .texOffs(147, 138).mirror().addBox(-0.99F, 0.74F, -1.22F, 1.98F, 0.5F, 0.67F)
                        .texOffs(154, 138).mirror().addBox(-0.99F, 1.33F, -1.22F, 1.98F, 0.5F, 0.67F)
                        .texOffs(161, 138).mirror().addBox(-0.99F, 1.91F, -1.22F, 1.98F, 0.5F, 0.67F),
                PartPose.offsetAndRotation(0F, 5.2F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(197, 127).mirror().addBox(-0.26F, 0F, -0.83F, 0.51F, 0.75F, 1.22F),
                PartPose.offsetAndRotation(0.83F, 0.5F, -0.59F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.52F, -0.52F, -14.55F, 1.04F, 1.04F, 20.79F)
                        .texOffs(204, 127).mirror(false).addBox(-0.68F, -0.68F, -1.87F, 1.35F, 1.35F, 0.83F)
                        .texOffs(211, 127).mirror(false).addBox(-0.68F, -0.68F, -0.62F, 1.35F, 1.35F, 0.83F)
                        .texOffs(218, 127).mirror(false).addBox(-0.68F, -0.68F, 0.62F, 1.35F, 1.35F, 0.83F)
                        .texOffs(225, 127).mirror(false).addBox(-0.68F, -0.68F, 1.87F, 1.35F, 1.35F, 0.83F)
                        .texOffs(142, 100).mirror(false).addBox(-1.04F, -1.04F, -15.39F, 2.08F, 2.08F, 1.87F)
                        .texOffs(230, 51).mirror(false).addBox(-0.35F, -1.46F, -18.09F, 0.71F, 3.12F, 2.91F)
                        .texOffs(239, 51).mirror(false).addBox(-0.35F, -1.66F, -20.58F, 0.71F, 3.74F, 2.7F)
                        .texOffs(248, 51).mirror(false).addBox(-0.35F, -1.35F, -22.87F, 0.71F, 3.12F, 2.49F)
                        .texOffs(153, 100).mirror(false).addBox(-0.35F, -0.73F, -24.74F, 0.71F, 1.98F, 2.08F)
                        .texOffs(232, 127).mirror(false).addBox(-0.35F, -0.21F, -26.2F, 0.71F, 0.94F, 1.66F)
                        .texOffs(177, 0).mirror(false).addBox(-0.52F, -0.31F, -23.91F, 1.04F, 0.62F, 8.32F)
                        .texOffs(181, 117).mirror(false).addBox(-0.73F, -0.73F, 5.61F, 1.46F, 1.46F, 1.04F),
                PartPose.offsetAndRotation(0F, 1.46F, 0F, 0.35F, 0F, 0F));
        p_weapon.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(190, 117).mirror(false).addBox(-0.64F, -0.31F, -1.46F, 1.29F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 0F, -12.89F, 0F, 0F, 0F));
        p_weapon.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(201, 117).mirror(false).addBox(-0.64F, -0.31F, -1.46F, 1.29F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 0F, -9.56F, 0F, 0F, 0.6F));
        p_weapon.addOrReplaceChild("d166", CubeListBuilder.create()
                        .texOffs(212, 117).mirror(false).addBox(-0.64F, -0.31F, -1.46F, 1.29F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 0F, -6.24F, 0F, 0F, 1.2F));
        p_weapon.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(223, 117).mirror(false).addBox(-0.64F, -0.31F, -1.46F, 1.29F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 0F, -2.91F, 0F, 0F, 1.8F));
        p_weapon.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(234, 117).mirror(false).addBox(-0.64F, -0.31F, -1.46F, 1.29F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 0F, 0.42F, 0F, 0F, 2.4F));
        p_weapon.addOrReplaceChild("d169", CubeListBuilder.create()
                        .texOffs(245, 117).mirror(false).addBox(-0.64F, -0.31F, -1.46F, 1.29F, 0.62F, 2.91F),
                PartPose.offsetAndRotation(0F, 0F, 3.74F, 0F, 0F, 3F));
        p_weapon.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(162, 100).mirror(false).addBox(-0.26F, -0.36F, -3.74F, 0.52F, 0.73F, 3.95F),
                PartPose.offsetAndRotation(0.52F, 0.83F, -15.18F, 0.12F, 0.1F, 0F));
        p_weapon.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(173, 100).mirror(false).addBox(-0.26F, -0.36F, -3.74F, 0.52F, 0.73F, 3.95F),
                PartPose.offsetAndRotation(0.52F, -0.83F, -15.18F, -0.12F, 0.1F, 0F));
        p_weapon.addOrReplaceChild("d172", CubeListBuilder.create()
                        .texOffs(184, 100).mirror(false).addBox(-0.26F, -0.36F, -3.74F, 0.52F, 0.73F, 3.95F),
                PartPose.offsetAndRotation(-0.52F, 0.83F, -15.18F, 0.12F, -0.1F, 0F));
        p_weapon.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(195, 100).mirror(false).addBox(-0.26F, -0.36F, -3.74F, 0.52F, 0.73F, 3.95F),
                PartPose.offsetAndRotation(-0.52F, -0.83F, -15.18F, -0.12F, -0.1F, 0F));
        p_weapon.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(239, 127).mirror(false).addBox(-0.36F, -1.55F, -0.36F, 0.73F, 1.65F, 0.73F)
                        .texOffs(168, 138).mirror(false).addBox(-0.26F, -2.15F, -0.26F, 0.52F, 0.75F, 0.52F)
                        .texOffs(173, 138).mirror(false).addBox(-0.13F, -2.49F, -0.13F, 0.26F, 0.5F, 0.26F),
                PartPose.offsetAndRotation(0F, -1.46F, -17.26F, 0.6F, 0F, 0F));
        p_weapon.addOrReplaceChild("d175", CubeListBuilder.create()
                        .texOffs(244, 127).mirror(false).addBox(-0.47F, -1.29F, -0.47F, 0.94F, 1.37F, 0.94F)
                        .texOffs(178, 138).mirror(false).addBox(-0.34F, -1.79F, -0.34F, 0.67F, 0.62F, 0.67F)
                        .texOffs(183, 138).mirror(false).addBox(-0.17F, -2.08F, -0.17F, 0.34F, 0.42F, 0.34F),
                PartPose.offsetAndRotation(0F, 0F, 6.24F, -1.57F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(249, 127).mirror(false).addBox(-0.47F, -1.55F, -0.47F, 0.94F, 1.65F, 0.94F)
                        .texOffs(188, 138).mirror(false).addBox(-0.34F, -2.15F, -0.34F, 0.67F, 0.75F, 0.67F)
                        .texOffs(193, 138).mirror(false).addBox(-0.17F, -2.49F, -0.17F, 0.34F, 0.5F, 0.34F),
                PartPose.offsetAndRotation(-1.35F, 0.62F, 0.62F, -0.4F, 0F, -0.7F));
        PartDefinition p_right_pauldron = p_right_arm.addOrReplaceChild("right_pauldron", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.42F, -1.25F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_d177 = p_right_pauldron.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(0, 59).mirror().addBox(-1.9F, -1.6F, -2.18F, 3.79F, 1.02F, 4.37F),
                PartPose.offsetAndRotation(-0.1F, 0F, 0F, 0F, 0F, -0.12F));
        p_d177.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(32, 34).mirror().addBox(-2.49F, -0.8F, -2.6F, 4.99F, 1.46F, 5.2F)
                        .texOffs(19, 59).mirror().addBox(-2.68F, 0.55F, -2.75F, 5.3F, 0.42F, 5.51F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.05F));
        p_d177.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(44, 59).mirror().addBox(-2.35F, -0.8F, -2.47F, 4.69F, 1.46F, 4.94F)
                        .texOffs(65, 59).mirror().addBox(-2.53F, 0.55F, -2.62F, 5F, 0.42F, 5.25F),
                PartPose.offsetAndRotation(-0.36F, 1.05F, 0F, 0F, 0F, -0.07F));
        p_d177.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(88, 59).mirror().addBox(-2.2F, -0.8F, -2.34F, 4.39F, 1.46F, 4.68F)
                        .texOffs(178, 74).mirror().addBox(-2.38F, 0.55F, -2.49F, 4.7F, 0.42F, 4.99F),
                PartPose.offsetAndRotation(-0.73F, 2.1F, 0F, 0F, 0F, -0.19F));
        p_d177.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(109, 59).mirror().addBox(-2.05F, -0.8F, -2.21F, 4.09F, 1.46F, 4.42F)
                        .texOffs(199, 74).mirror().addBox(-2.23F, 0.55F, -2.36F, 4.4F, 0.42F, 4.73F),
                PartPose.offsetAndRotation(-1.09F, 3.14F, 0F, 0F, 0F, -0.31F));
        PartDefinition p_right_crystal_0 = p_right_pauldron.addOrReplaceChild("right_crystal_0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.83F, -1.25F, -0.83F, -0.2F, 0F, -0.4F));
        PartDefinition p_d182 = p_right_crystal_0.addOrReplaceChild("d182", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d182.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(206, 100).mirror(false).addBox(-0.57F, -2.19F, -0.57F, 1.14F, 2.33F, 1.14F)
                        .texOffs(0, 131).mirror(false).addBox(-0.41F, -3.04F, -0.41F, 0.82F, 1.06F, 0.82F)
                        .texOffs(198, 138).mirror(false).addBox(-0.21F, -3.53F, -0.21F, 0.41F, 0.71F, 0.41F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, 0F, 0F, 0F));
        p_d182.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(5, 131).mirror(false).addBox(-0.4F, -1.25F, -0.4F, 0.8F, 1.33F, 0.8F)
                        .texOffs(203, 138).mirror(false).addBox(-0.29F, -1.73F, -0.29F, 0.58F, 0.6F, 0.58F)
                        .texOffs(208, 138).mirror(false).addBox(-0.14F, -2.01F, -0.14F, 0.29F, 0.4F, 0.29F),
                PartPose.offsetAndRotation(-0.23F, 0.21F, -0.88F, 0.338F, 0F, -0.089F));
        p_d182.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(10, 131).mirror(false).addBox(-0.4F, -1.51F, -0.4F, 0.8F, 1.61F, 0.8F)
                        .texOffs(213, 138).mirror(false).addBox(-0.29F, -2.1F, -0.29F, 0.58F, 0.73F, 0.58F)
                        .texOffs(218, 138).mirror(false).addBox(-0.14F, -2.44F, -0.14F, 0.29F, 0.49F, 0.29F),
                PartPose.offsetAndRotation(-0.43F, 0.21F, 0.81F, -0.31F, 0F, -0.163F));
        p_d182.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(15, 131).mirror(false).addBox(-0.4F, -0.99F, -0.4F, 0.8F, 1.05F, 0.8F)
                        .texOffs(223, 138).mirror(false).addBox(-0.29F, -1.37F, -0.29F, 0.58F, 0.48F, 0.58F)
                        .texOffs(228, 138).mirror(false).addBox(-0.14F, -1.59F, -0.14F, 0.29F, 0.32F, 0.29F),
                PartPose.offsetAndRotation(0.86F, 0.21F, -0.31F, 0.119F, 0F, 0.329F));
        PartDefinition p_right_crystal_1 = p_right_pauldron.addOrReplaceChild("right_crystal_1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.46F, -1.25F, 1.04F, 0.3F, 0F, -0.7F));
        PartDefinition p_d187 = p_right_crystal_1.addOrReplaceChild("d187", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d187.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(0, 122).mirror(false).addBox(-0.57F, -1.68F, -0.57F, 1.14F, 1.78F, 1.14F)
                        .texOffs(233, 138).mirror(false).addBox(-0.41F, -2.32F, -0.41F, 0.82F, 0.81F, 0.82F)
                        .texOffs(238, 138).mirror(false).addBox(-0.21F, -2.7F, -0.21F, 0.41F, 0.54F, 0.41F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, 0F, 0F, 0F));
        p_d187.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(20, 131).mirror(false).addBox(-0.4F, -0.96F, -0.4F, 0.8F, 1.02F, 0.8F)
                        .texOffs(243, 138).mirror(false).addBox(-0.29F, -1.32F, -0.29F, 0.58F, 0.46F, 0.58F)
                        .texOffs(248, 138).mirror(false).addBox(-0.14F, -1.54F, -0.14F, 0.29F, 0.31F, 0.29F),
                PartPose.offsetAndRotation(-0.87F, 0.21F, -0.28F, 0.108F, 0F, -0.333F));
        p_d187.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(25, 131).mirror(false).addBox(-0.4F, -1.16F, -0.4F, 0.8F, 1.23F, 0.8F)
                        .texOffs(0, 141).mirror(false).addBox(-0.29F, -1.6F, -0.29F, 0.58F, 0.56F, 0.58F)
                        .texOffs(5, 141).mirror(false).addBox(-0.14F, -1.86F, -0.14F, 0.29F, 0.37F, 0.29F),
                PartPose.offsetAndRotation(0.45F, 0.21F, 0.8F, -0.304F, 0F, 0.173F));
        p_d187.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(10, 141).mirror(false).addBox(-0.4F, -0.75F, -0.4F, 0.8F, 0.8F, 0.8F)
                        .texOffs(15, 141).mirror(false).addBox(-0.29F, -1.05F, -0.29F, 0.58F, 0.36F, 0.58F)
                        .texOffs(20, 141).mirror(false).addBox(-0.14F, -1.22F, -0.14F, 0.29F, 0.24F, 0.29F),
                PartPose.offsetAndRotation(0.2F, 0.21F, -0.89F, 0.341F, 0F, 0.078F));
        PartDefinition p_d192 = p_chest.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(130, 59).mirror(false).addBox(0.21F, 0F, -0.83F, 4.78F, 4.37F, 1.46F),
                PartPose.offsetAndRotation(0F, -7.07F, -2.7F, 0.05F, -0.12F, 0F));
        p_d192.addOrReplaceChild("d193", CubeListBuilder.create()
                        .texOffs(220, 74).mirror(false).addBox(0.26F, -0.21F, -1.2F, 1.07F, 4.68F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d192.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(227, 74).mirror(false).addBox(1.46F, 0.17F, -1.2F, 1.07F, 4.18F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d192.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(234, 74).mirror(false).addBox(2.65F, -0.02F, -1.2F, 1.07F, 4.43F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d192.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(241, 74).mirror(false).addBox(3.85F, -0.21F, -1.2F, 1.07F, 4.68F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d192.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(9, 122).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.62F, 0.26F),
                PartPose.offsetAndRotation(3.17F, 0.87F, -1.27F, 0F, 0F, 0.3F));
        PartDefinition p_d198 = p_chest.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(215, 100).mirror(false).addBox(0.21F, 0F, -0.62F, 4.37F, 2.7F, 1.25F),
                PartPose.offsetAndRotation(0F, -2.91F, -2.6F, -0.06F, -0.1F, 0F));
        p_d198.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(230, 100).mirror(false).addBox(0.26F, -0.21F, -0.99F, 0.97F, 3.01F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d198.addOrReplaceChild("d200", CubeListBuilder.create()
                        .texOffs(14, 122).mirror(false).addBox(1.35F, 0.17F, -0.99F, 0.97F, 2.52F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d198.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(19, 122).mirror(false).addBox(2.44F, -0.02F, -0.99F, 0.97F, 2.77F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d198.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(235, 100).mirror(false).addBox(3.53F, -0.21F, -0.99F, 0.97F, 3.01F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d203 = p_chest.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(17, 24).mirror(false).addBox(0.21F, 0F, 0F, 4.57F, 6.65F, 1.25F),
                PartPose.offsetAndRotation(0F, -7.07F, 2.29F, -0.03F, 0.1F, 0F));
        p_d203.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(55, 34).mirror(false).addBox(0.26F, -0.21F, 0.99F, 1.02F, 6.96F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d203.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(62, 34).mirror(false).addBox(1.4F, 0.17F, 0.99F, 1.02F, 6.47F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d203.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(69, 34).mirror(false).addBox(2.55F, -0.02F, 0.99F, 1.02F, 6.72F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d203.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(76, 34).mirror(false).addBox(3.69F, -0.21F, 0.99F, 1.02F, 6.96F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d208 = p_chest.addOrReplaceChild("d208", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.7F, -6.86F, 2.7F, -0.5F, 0F, 0F));
        p_d208.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(240, 100).mirror(false).addBox(-0.52F, -2.58F, -0.52F, 1.04F, 2.74F, 1.04F)
                        .texOffs(30, 131).mirror(false).addBox(-0.37F, -3.58F, -0.37F, 0.75F, 1.25F, 0.75F)
                        .texOffs(25, 141).mirror(false).addBox(-0.19F, -4.16F, -0.19F, 0.37F, 0.83F, 0.37F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, 0F, 0F, 0F));
        p_d208.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(35, 131).mirror(false).addBox(-0.36F, -1.47F, -0.36F, 0.73F, 1.56F, 0.73F)
                        .texOffs(30, 141).mirror(false).addBox(-0.26F, -2.04F, -0.26F, 0.52F, 0.71F, 0.52F)
                        .texOffs(35, 141).mirror(false).addBox(-0.13F, -2.37F, -0.13F, 0.26F, 0.47F, 0.26F),
                PartPose.offsetAndRotation(-0.64F, 0.21F, 0.53F, -0.222F, 0F, -0.27F));
        p_d208.addOrReplaceChild("d211", CubeListBuilder.create()
                        .texOffs(40, 131).mirror(false).addBox(-0.36F, -1.78F, -0.36F, 0.73F, 1.89F, 0.73F)
                        .texOffs(40, 141).mirror(false).addBox(-0.26F, -2.47F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(45, 141).mirror(false).addBox(-0.13F, -2.87F, -0.13F, 0.26F, 0.57F, 0.26F),
                PartPose.offsetAndRotation(0.83F, 0.21F, 0.04F, -0.019F, 0F, 0.349F));
        p_d208.addOrReplaceChild("d212", CubeListBuilder.create()
                        .texOffs(45, 131).mirror(false).addBox(-0.36F, -1.16F, -0.36F, 0.73F, 1.23F, 0.73F)
                        .texOffs(50, 141).mirror(false).addBox(-0.26F, -1.61F, -0.26F, 0.52F, 0.56F, 0.52F)
                        .texOffs(55, 141).mirror(false).addBox(-0.13F, -1.87F, -0.13F, 0.26F, 0.37F, 0.26F),
                PartPose.offsetAndRotation(-0.58F, 0.21F, -0.59F, 0.25F, 0F, -0.245F));
        PartDefinition p_d213 = p_chest.addOrReplaceChild("d213", CubeListBuilder.create()
                        .texOffs(145, 59).mirror().addBox(-4.99F, 0F, -0.83F, 4.78F, 4.37F, 1.46F),
                PartPose.offsetAndRotation(0F, -7.07F, -2.7F, 0.05F, 0.12F, 0F));
        p_d213.addOrReplaceChild("d214", CubeListBuilder.create()
                        .texOffs(248, 74).mirror().addBox(-1.33F, -0.21F, -1.2F, 1.07F, 4.68F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d213.addOrReplaceChild("d215", CubeListBuilder.create()
                        .texOffs(0, 81).mirror().addBox(-2.53F, 0.17F, -1.2F, 1.07F, 4.18F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d213.addOrReplaceChild("d216", CubeListBuilder.create()
                        .texOffs(7, 81).mirror().addBox(-3.72F, -0.02F, -1.2F, 1.07F, 4.43F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d213.addOrReplaceChild("d217", CubeListBuilder.create()
                        .texOffs(14, 81).mirror().addBox(-4.92F, -0.21F, -1.2F, 1.07F, 4.68F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d213.addOrReplaceChild("d218", CubeListBuilder.create()
                        .texOffs(24, 122).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.62F, 0.26F),
                PartPose.offsetAndRotation(-3.17F, 0.87F, -1.27F, 0F, 0F, -0.3F));
        PartDefinition p_d219 = p_chest.addOrReplaceChild("d219", CubeListBuilder.create()
                        .texOffs(0, 106).mirror().addBox(-4.57F, 0F, -0.62F, 4.37F, 2.7F, 1.25F),
                PartPose.offsetAndRotation(0F, -2.91F, -2.6F, -0.06F, 0.1F, 0F));
        p_d219.addOrReplaceChild("d220", CubeListBuilder.create()
                        .texOffs(15, 106).mirror().addBox(-1.23F, -0.21F, -0.99F, 0.97F, 3.01F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d219.addOrReplaceChild("d221", CubeListBuilder.create()
                        .texOffs(29, 122).mirror().addBox(-2.32F, 0.17F, -0.99F, 0.97F, 2.52F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d219.addOrReplaceChild("d222", CubeListBuilder.create()
                        .texOffs(34, 122).mirror().addBox(-3.41F, -0.02F, -0.99F, 0.97F, 2.77F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d219.addOrReplaceChild("d223", CubeListBuilder.create()
                        .texOffs(20, 106).mirror().addBox(-4.5F, -0.21F, -0.99F, 0.97F, 3.01F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d224 = p_chest.addOrReplaceChild("d224", CubeListBuilder.create()
                        .texOffs(32, 24).mirror().addBox(-4.78F, 0F, 0F, 4.57F, 6.65F, 1.25F),
                PartPose.offsetAndRotation(0F, -7.07F, 2.29F, -0.03F, -0.1F, 0F));
        p_d224.addOrReplaceChild("d225", CubeListBuilder.create()
                        .texOffs(83, 34).mirror().addBox(-1.28F, -0.21F, 0.99F, 1.02F, 6.96F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d224.addOrReplaceChild("d226", CubeListBuilder.create()
                        .texOffs(90, 34).mirror().addBox(-2.42F, 0.17F, 0.99F, 1.02F, 6.47F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d224.addOrReplaceChild("d227", CubeListBuilder.create()
                        .texOffs(97, 34).mirror().addBox(-3.57F, -0.02F, 0.99F, 1.02F, 6.72F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d224.addOrReplaceChild("d228", CubeListBuilder.create()
                        .texOffs(104, 34).mirror().addBox(-4.71F, -0.21F, 0.99F, 1.02F, 6.96F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d229 = p_chest.addOrReplaceChild("d229", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.7F, -6.86F, 2.7F, -0.5F, 0F, 0F));
        p_d229.addOrReplaceChild("d230", CubeListBuilder.create()
                        .texOffs(25, 106).mirror(false).addBox(-0.52F, -2.58F, -0.52F, 1.04F, 2.74F, 1.04F)
                        .texOffs(50, 131).mirror(false).addBox(-0.37F, -3.58F, -0.37F, 0.75F, 1.25F, 0.75F)
                        .texOffs(60, 141).mirror(false).addBox(-0.19F, -4.16F, -0.19F, 0.37F, 0.83F, 0.37F),
                PartPose.offsetAndRotation(0F, 0.21F, 0F, 0F, 0F, 0F));
        p_d229.addOrReplaceChild("d231", CubeListBuilder.create()
                        .texOffs(55, 131).mirror(false).addBox(-0.36F, -1.47F, -0.36F, 0.73F, 1.56F, 0.73F)
                        .texOffs(65, 141).mirror(false).addBox(-0.26F, -2.04F, -0.26F, 0.52F, 0.71F, 0.52F)
                        .texOffs(70, 141).mirror(false).addBox(-0.13F, -2.37F, -0.13F, 0.26F, 0.47F, 0.26F),
                PartPose.offsetAndRotation(-0.21F, 0.21F, -0.8F, 0.338F, 0F, -0.089F));
        p_d229.addOrReplaceChild("d232", CubeListBuilder.create()
                        .texOffs(60, 131).mirror(false).addBox(-0.36F, -1.78F, -0.36F, 0.73F, 1.89F, 0.73F)
                        .texOffs(75, 141).mirror(false).addBox(-0.26F, -2.47F, -0.26F, 0.52F, 0.86F, 0.52F)
                        .texOffs(80, 141).mirror(false).addBox(-0.13F, -2.87F, -0.13F, 0.26F, 0.57F, 0.26F),
                PartPose.offsetAndRotation(-0.39F, 0.21F, 0.74F, -0.31F, 0F, -0.163F));
        p_d229.addOrReplaceChild("d233", CubeListBuilder.create()
                        .texOffs(65, 131).mirror(false).addBox(-0.36F, -1.16F, -0.36F, 0.73F, 1.23F, 0.73F)
                        .texOffs(85, 141).mirror(false).addBox(-0.26F, -1.61F, -0.26F, 0.52F, 0.56F, 0.52F)
                        .texOffs(90, 141).mirror(false).addBox(-0.13F, -1.87F, -0.13F, 0.26F, 0.37F, 0.26F),
                PartPose.offsetAndRotation(0.78F, 0.21F, -0.28F, 0.119F, 0F, 0.329F));
        p_chest.addOrReplaceChild("d234", CubeListBuilder.create()
                        .texOffs(39, 122).mirror(false).addBox(-1.46F, -1.46F, -0.31F, 2.91F, 2.91F, 0.83F),
                PartPose.offsetAndRotation(0F, -4.37F, -4.16F, 0F, 0F, 0.78F));
        p_chest.addOrReplaceChild("d235", CubeListBuilder.create()
                        .texOffs(70, 131).mirror(false).addBox(-0.99F, -0.99F, -0.52F, 1.98F, 1.98F, 0.94F),
                PartPose.offsetAndRotation(0F, -4.37F, -4.47F, 0F, 0F, 0.78F));
        PartDefinition p_cloak = p_chest.addOrReplaceChild("cloak", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -6.86F, 3.74F, 0.08F, 0F, 0F));
        PartDefinition p_d236 = p_cloak.addOrReplaceChild("d236", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d236.addOrReplaceChild("d237", CubeListBuilder.create()
                        .texOffs(111, 34).mirror(false).addBox(-0.8F, 0F, -0.26F, 1.6F, 6.84F, 0.52F)
                        .texOffs(34, 106).mirror(false).addBox(-0.8F, 6.64F, -0.34F, 1.6F, 3.13F, 0.68F),
                PartPose.offsetAndRotation(-3.64F, 0F, -0.23F, 0F, 0F, 0F));
        p_d236.addOrReplaceChild("d238", CubeListBuilder.create()
                        .texOffs(118, 34).mirror(false).addBox(-0.8F, 0F, -0.26F, 1.6F, 6.84F, 0.52F)
                        .texOffs(41, 106).mirror(false).addBox(-0.8F, 6.64F, -0.34F, 1.6F, 3.13F, 0.68F),
                PartPose.offsetAndRotation(-2.18F, 0F, 0.23F, 0F, 0F, 0F));
        p_d236.addOrReplaceChild("d239", CubeListBuilder.create()
                        .texOffs(125, 34).mirror(false).addBox(-0.8F, 0F, -0.26F, 1.6F, 6.84F, 0.52F)
                        .texOffs(48, 106).mirror(false).addBox(-0.8F, 6.64F, -0.34F, 1.6F, 3.13F, 0.68F),
                PartPose.offsetAndRotation(-0.73F, 0F, -0.23F, 0F, 0F, 0F));
        p_d236.addOrReplaceChild("d240", CubeListBuilder.create()
                        .texOffs(132, 34).mirror(false).addBox(-0.8F, 0F, -0.26F, 1.6F, 6.84F, 0.52F)
                        .texOffs(55, 106).mirror(false).addBox(-0.8F, 6.64F, -0.34F, 1.6F, 3.13F, 0.68F),
                PartPose.offsetAndRotation(0.73F, 0F, 0.23F, 0F, 0F, 0F));
        p_d236.addOrReplaceChild("d241", CubeListBuilder.create()
                        .texOffs(139, 34).mirror(false).addBox(-0.8F, 0F, -0.26F, 1.6F, 6.84F, 0.52F)
                        .texOffs(62, 106).mirror(false).addBox(-0.8F, 6.64F, -0.34F, 1.6F, 3.13F, 0.68F),
                PartPose.offsetAndRotation(2.18F, 0F, -0.23F, 0F, 0F, 0F));
        p_d236.addOrReplaceChild("d242", CubeListBuilder.create()
                        .texOffs(146, 34).mirror(false).addBox(-0.8F, 0F, -0.26F, 1.6F, 6.84F, 0.52F)
                        .texOffs(69, 106).mirror(false).addBox(-0.8F, 6.64F, -0.34F, 1.6F, 3.13F, 0.68F),
                PartPose.offsetAndRotation(3.64F, 0F, 0.23F, 0F, 0F, 0F));
        PartDefinition p_cloak_2 = p_cloak.addOrReplaceChild("cloak_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 9.15F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_d243 = p_cloak_2.addOrReplaceChild("d243", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d243.addOrReplaceChild("d244", CubeListBuilder.create()
                        .texOffs(21, 81).mirror(false).addBox(-0.83F, 0F, -0.26F, 1.66F, 4.54F, 0.52F)
                        .texOffs(48, 122).mirror(false).addBox(-0.86F, 4.41F, -0.34F, 1.73F, 2.08F, 0.68F)
                        .texOffs(77, 131).mirror(false).addBox(-0.68F, 6.39F, -0.21F, 0.48F, 1.85F, 0.42F)
                        .texOffs(82, 131).mirror(false).addBox(0.08F, 6.39F, -0.21F, 0.48F, 1.73F, 0.42F),
                PartPose.offsetAndRotation(-3.78F, 0F, -0.23F, 0F, 0F, 0.042F));
        p_d243.addOrReplaceChild("d245", CubeListBuilder.create()
                        .texOffs(28, 81).mirror(false).addBox(-0.83F, 0F, -0.26F, 1.66F, 4.31F, 0.52F)
                        .texOffs(87, 131).mirror(false).addBox(-0.86F, 4.19F, -0.34F, 1.73F, 1.97F, 0.68F)
                        .texOffs(94, 131).mirror(false).addBox(-0.68F, 6.06F, -0.21F, 0.48F, 1.37F, 0.42F)
                        .texOffs(99, 131).mirror(false).addBox(0.08F, 6.06F, -0.21F, 0.48F, 1.3F, 0.42F),
                PartPose.offsetAndRotation(-2.27F, 0F, 0.23F, 0F, 0F, 0.025F));
        p_d243.addOrReplaceChild("d246", CubeListBuilder.create()
                        .texOffs(76, 106).mirror(false).addBox(-0.83F, 0F, -0.26F, 1.66F, 3.55F, 0.52F)
                        .texOffs(104, 131).mirror(false).addBox(-0.86F, 3.45F, -0.34F, 1.73F, 1.62F, 0.68F)
                        .texOffs(111, 131).mirror(false).addBox(-0.68F, 4.97F, -0.21F, 0.48F, 1.77F, 0.42F)
                        .texOffs(95, 141).mirror(false).addBox(0.08F, 4.97F, -0.21F, 0.48F, 0.81F, 0.42F),
                PartPose.offsetAndRotation(-0.76F, 0F, -0.23F, 0F, 0F, 0.008F));
        p_d243.addOrReplaceChild("d247", CubeListBuilder.create()
                        .texOffs(35, 81).mirror(false).addBox(-0.83F, 0F, -0.26F, 1.66F, 4.75F, 0.52F)
                        .texOffs(55, 122).mirror(false).addBox(-0.86F, 4.61F, -0.34F, 1.73F, 2.17F, 0.68F)
                        .texOffs(116, 131).mirror(false).addBox(-0.68F, 6.68F, -0.21F, 0.48F, 1.83F, 0.42F)
                        .texOffs(121, 131).mirror(false).addBox(0.08F, 6.68F, -0.21F, 0.48F, 1.28F, 0.42F),
                PartPose.offsetAndRotation(0.76F, 0F, 0.23F, 0F, 0F, -0.008F));
        p_d243.addOrReplaceChild("d248", CubeListBuilder.create()
                        .texOffs(83, 106).mirror(false).addBox(-0.83F, 0F, -0.26F, 1.66F, 3.34F, 0.52F)
                        .texOffs(126, 131).mirror(false).addBox(-0.86F, 3.24F, -0.34F, 1.73F, 1.53F, 0.68F)
                        .texOffs(100, 141).mirror(false).addBox(-0.68F, 4.67F, -0.21F, 0.48F, 0.69F, 0.42F)
                        .texOffs(133, 131).mirror(false).addBox(0.08F, 4.67F, -0.21F, 0.48F, 1.3F, 0.42F),
                PartPose.offsetAndRotation(2.27F, 0F, -0.23F, 0F, 0F, -0.025F));
        p_d243.addOrReplaceChild("d249", CubeListBuilder.create()
                        .texOffs(90, 106).mirror(false).addBox(-0.83F, 0F, -0.26F, 1.66F, 3.42F, 0.52F)
                        .texOffs(138, 131).mirror(false).addBox(-0.86F, 3.32F, -0.34F, 1.73F, 1.56F, 0.68F)
                        .texOffs(105, 141).mirror(false).addBox(-0.68F, 4.78F, -0.21F, 0.48F, 1F, 0.42F)
                        .texOffs(145, 131).mirror(false).addBox(0.08F, 4.78F, -0.21F, 0.48F, 1.98F, 0.42F),
                PartPose.offsetAndRotation(3.78F, 0F, 0.23F, 0F, 0F, -0.042F));
        PartDefinition p_d250 = p_hips.addOrReplaceChild("d250", CubeListBuilder.create()
                        .texOffs(97, 106).mirror(false).addBox(-1.2F, 0F, -0.36F, 2.39F, 3.95F, 0.73F),
                PartPose.offsetAndRotation(-2.49F, -0.42F, -2.7F, -0.16F, 0F, 0.06F));
        p_d250.addOrReplaceChild("d251", CubeListBuilder.create()
                        .texOffs(42, 81).mirror(false).addBox(-1.14F, -0.21F, -0.73F, 1.07F, 4.26F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d250.addOrReplaceChild("d252", CubeListBuilder.create()
                        .texOffs(106, 106).mirror(false).addBox(0.05F, 0.17F, -0.73F, 1.07F, 3.76F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d253 = p_hips.addOrReplaceChild("d253", CubeListBuilder.create()
                        .texOffs(49, 81).mirror(false).addBox(-1.2F, 0F, -0.36F, 2.39F, 4.78F, 0.73F),
                PartPose.offsetAndRotation(0F, -0.42F, -2.7F, -0.16F, 0F, 0F));
        p_d253.addOrReplaceChild("d254", CubeListBuilder.create()
                        .texOffs(160, 59).mirror(false).addBox(-1.14F, -0.21F, -0.73F, 1.07F, 5.09F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d253.addOrReplaceChild("d255", CubeListBuilder.create()
                        .texOffs(58, 81).mirror(false).addBox(0.05F, 0.17F, -0.73F, 1.07F, 4.59F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d253.addOrReplaceChild("d256", CubeListBuilder.create()
                        .texOffs(62, 122).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.87F, 0.26F),
                PartPose.offsetAndRotation(0.29F, 0.96F, -0.8F, 0F, 0F, 0.3F));
        PartDefinition p_d257 = p_hips.addOrReplaceChild("d257", CubeListBuilder.create()
                        .texOffs(113, 106).mirror(false).addBox(-1.2F, 0F, -0.36F, 2.39F, 3.95F, 0.73F),
                PartPose.offsetAndRotation(2.49F, -0.42F, -2.7F, -0.16F, 0F, -0.06F));
        p_d257.addOrReplaceChild("d258", CubeListBuilder.create()
                        .texOffs(65, 81).mirror(false).addBox(-1.14F, -0.21F, -0.73F, 1.07F, 4.26F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d257.addOrReplaceChild("d259", CubeListBuilder.create()
                        .texOffs(122, 106).mirror(false).addBox(0.05F, 0.17F, -0.73F, 1.07F, 3.76F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d260 = p_hips.addOrReplaceChild("d260", CubeListBuilder.create()
                        .texOffs(129, 106).mirror(false).addBox(-1.2F, 0F, -0.31F, 2.39F, 3.95F, 0.73F),
                PartPose.offsetAndRotation(-2.49F, -0.42F, 2.7F, 0.16F, 0F, 0.06F));
        p_d260.addOrReplaceChild("d261", CubeListBuilder.create()
                        .texOffs(72, 81).mirror(false).addBox(-1.14F, -0.21F, 0.16F, 1.07F, 4.26F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d260.addOrReplaceChild("d262", CubeListBuilder.create()
                        .texOffs(138, 106).mirror(false).addBox(0.05F, 0.17F, 0.16F, 1.07F, 3.76F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d263 = p_hips.addOrReplaceChild("d263", CubeListBuilder.create()
                        .texOffs(79, 81).mirror(false).addBox(-1.2F, 0F, -0.31F, 2.39F, 4.78F, 0.73F),
                PartPose.offsetAndRotation(0F, -0.42F, 2.7F, 0.16F, 0F, 0F));
        p_d263.addOrReplaceChild("d264", CubeListBuilder.create()
                        .texOffs(167, 59).mirror(false).addBox(-1.14F, -0.21F, 0.16F, 1.07F, 5.09F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d263.addOrReplaceChild("d265", CubeListBuilder.create()
                        .texOffs(88, 81).mirror(false).addBox(0.05F, 0.17F, 0.16F, 1.07F, 4.59F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d263.addOrReplaceChild("d266", CubeListBuilder.create()
                        .texOffs(67, 122).mirror(false).addBox(-0.09F, 0F, -0.08F, 0.19F, 2.87F, 0.26F),
                PartPose.offsetAndRotation(0.29F, 0.96F, 0.52F, 0F, 0F, 0.3F));
        PartDefinition p_d267 = p_hips.addOrReplaceChild("d267", CubeListBuilder.create()
                        .texOffs(145, 106).mirror(false).addBox(-1.2F, 0F, -0.31F, 2.39F, 3.95F, 0.73F),
                PartPose.offsetAndRotation(2.49F, -0.42F, 2.7F, 0.16F, 0F, -0.06F));
        p_d267.addOrReplaceChild("d268", CubeListBuilder.create()
                        .texOffs(95, 81).mirror(false).addBox(-1.14F, -0.21F, 0.16F, 1.07F, 4.26F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d267.addOrReplaceChild("d269", CubeListBuilder.create()
                        .texOffs(154, 106).mirror(false).addBox(0.05F, 0.17F, 0.16F, 1.07F, 3.76F, 0.62F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d270", CubeListBuilder.create()
                        .texOffs(47, 24).mirror(false).addBox(-0.31F, 0F, -1.98F, 0.83F, 4.16F, 3.95F)
                        .texOffs(102, 81).mirror(false).addBox(0.31F, 0.42F, -0.52F, 0.52F, 3.33F, 1.04F),
                PartPose.offsetAndRotation(3.85F, -0.42F, 0F, 0F, 0F, -0.2F));
        p_hips.addOrReplaceChild("d271", CubeListBuilder.create()
                        .texOffs(58, 24).mirror().addBox(-0.52F, 0F, -1.98F, 0.83F, 4.16F, 3.95F)
                        .texOffs(109, 81).mirror().addBox(-0.83F, 0.42F, -0.52F, 0.52F, 3.33F, 1.04F),
                PartPose.offsetAndRotation(-3.85F, -0.42F, 0F, 0F, 0F, 0.2F));
        return LayerDefinition.create(mesh, 256, 256);
        // GENERATED-END dusk_warden
    }

    public static LayerDefinition createSpellbladeLayer() {
        // GENERATED-START duskborn_spellblade (tools/mobs/duskborn.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(103, 0).mirror(false).addBox(-2.79F, -1.31F, -1.66F, 5.58F, 2.88F, 3.32F)
                        .texOffs(113, 20).mirror(false).addBox(-3.05F, -1.57F, -1.88F, 6.11F, 0.96F, 3.75F)
                        .texOffs(157, 55).mirror(false).addBox(-0.72F, -1.75F, -2.18F, 1.44F, 1.31F, 0.44F)
                        .texOffs(171, 64).mirror(false).addBox(-0.34F, -1.44F, -2.31F, 0.67F, 0.7F, 0.26F)
                        .texOffs(176, 64).mirror(false).addBox(-2.37F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(181, 64).mirror(false).addBox(-1.52F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(186, 64).mirror(false).addBox(1.29F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(191, 64).mirror(false).addBox(2.15F, -1.23F, -2.01F, 0.35F, 0.35F, 0.26F)
                        .texOffs(196, 64).mirror(false).addBox(-0.44F, -1.53F, -2.49F, 0.87F, 0.87F, 0.35F)
                        .texOffs(164, 55).mirror(false).addBox(1.92F, -0.35F, -2.53F, 1.31F, 1.66F, 0.87F)
                        .texOffs(201, 64).mirror(false).addBox(2.36F, 0.17F, -2.66F, 0.44F, 0.44F, 0.26F)
                        .texOffs(124, 0).mirror(false).addBox(-3.14F, -0.79F, -2.05F, 6.28F, 1.05F, 4.1F),
                PartPose.offsetAndRotation(0F, 11.61F, 0F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("d0", CubeListBuilder.create()
                        .texOffs(11, 12).mirror(false).addBox(-3.14F, -0.26F, -2.01F, 6.28F, 0.52F, 4.01F),
                PartPose.offsetAndRotation(0F, -0.87F, 0F, 0F, 0F, 0.12F));
        PartDefinition p_d1 = p_hips.addOrReplaceChild("d1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.52F, -1.75F, 0F, 0F, 0F));
        p_d1.addOrReplaceChild("d2", CubeListBuilder.create()
                        .texOffs(42, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.65F, 0.35F)
                        .texOffs(171, 55).mirror(false).addBox(-0.74F, 2.58F, -0.23F, 1.49F, 1.21F, 0.45F)
                        .texOffs(206, 64).mirror(false).addBox(-0.61F, 3.7F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(211, 64).mirror(false).addBox(0.07F, 3.7F, -0.14F, 0.43F, 0.24F, 0.28F),
                PartPose.offsetAndRotation(-2.03F, 0F, -0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d3", CubeListBuilder.create()
                        .texOffs(49, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.62F, 0.35F)
                        .texOffs(178, 55).mirror(false).addBox(-0.74F, 2.54F, -0.23F, 1.49F, 1.2F, 0.45F)
                        .texOffs(216, 64).mirror(false).addBox(-0.61F, 3.65F, -0.14F, 0.43F, 0.19F, 0.28F)
                        .texOffs(221, 64).mirror(false).addBox(0.07F, 3.65F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(-0.68F, 0F, 0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d4", CubeListBuilder.create()
                        .texOffs(56, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.51F, 0.35F)
                        .texOffs(185, 55).mirror(false).addBox(-0.74F, 2.44F, -0.23F, 1.49F, 1.15F, 0.45F)
                        .texOffs(226, 64).mirror(false).addBox(-0.61F, 3.5F, -0.14F, 0.43F, 0.25F, 0.28F)
                        .texOffs(231, 64).mirror(false).addBox(0.07F, 3.5F, -0.14F, 0.43F, 0.11F, 0.28F),
                PartPose.offsetAndRotation(0.68F, 0F, -0.13F, -0.08F, 0F, 0F));
        p_d1.addOrReplaceChild("d5", CubeListBuilder.create()
                        .texOffs(63, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.68F, 0.35F)
                        .texOffs(192, 55).mirror(false).addBox(-0.74F, 2.6F, -0.23F, 1.49F, 1.23F, 0.45F)
                        .texOffs(236, 64).mirror(false).addBox(-0.61F, 3.74F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(241, 64).mirror(false).addBox(0.07F, 3.74F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(2.03F, 0F, 0.13F, -0.08F, 0F, 0F));
        PartDefinition p_d6 = p_hips.addOrReplaceChild("d6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0.52F, 1.75F, 0F, 0F, 0F));
        p_d6.addOrReplaceChild("d7", CubeListBuilder.create()
                        .texOffs(70, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.65F, 0.35F)
                        .texOffs(199, 55).mirror(false).addBox(-0.74F, 2.58F, -0.23F, 1.49F, 1.21F, 0.45F)
                        .texOffs(246, 64).mirror(false).addBox(-0.61F, 3.7F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(251, 64).mirror(false).addBox(0.07F, 3.7F, -0.14F, 0.43F, 0.24F, 0.28F),
                PartPose.offsetAndRotation(-2.03F, 0F, -0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d8", CubeListBuilder.create()
                        .texOffs(77, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.62F, 0.35F)
                        .texOffs(206, 55).mirror(false).addBox(-0.74F, 2.54F, -0.23F, 1.49F, 1.2F, 0.45F)
                        .texOffs(0, 68).mirror(false).addBox(-0.61F, 3.65F, -0.14F, 0.43F, 0.19F, 0.28F)
                        .texOffs(5, 68).mirror(false).addBox(0.07F, 3.65F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(-0.68F, 0F, 0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d9", CubeListBuilder.create()
                        .texOffs(84, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.51F, 0.35F)
                        .texOffs(213, 55).mirror(false).addBox(-0.74F, 2.44F, -0.23F, 1.49F, 1.15F, 0.45F)
                        .texOffs(10, 68).mirror(false).addBox(-0.61F, 3.5F, -0.14F, 0.43F, 0.25F, 0.28F)
                        .texOffs(15, 68).mirror(false).addBox(0.07F, 3.5F, -0.14F, 0.43F, 0.11F, 0.28F),
                PartPose.offsetAndRotation(0.68F, 0F, -0.13F, 0.08F, 0F, 0F));
        p_d6.addOrReplaceChild("d10", CubeListBuilder.create()
                        .texOffs(91, 39).mirror(false).addBox(-0.74F, 0F, -0.17F, 1.49F, 2.68F, 0.35F)
                        .texOffs(220, 55).mirror(false).addBox(-0.74F, 2.6F, -0.23F, 1.49F, 1.23F, 0.45F)
                        .texOffs(20, 68).mirror(false).addBox(-0.61F, 3.74F, -0.14F, 0.43F, 0.26F, 0.28F)
                        .texOffs(25, 68).mirror(false).addBox(0.07F, 3.74F, -0.14F, 0.43F, 0.18F, 0.28F),
                PartPose.offsetAndRotation(2.03F, 0F, 0.13F, 0.08F, 0F, 0F));
        PartDefinition p_d11 = p_hips.addOrReplaceChild("d11", CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.79F, 0.52F, 0F, 0F, 1.571F, 0F));
        p_d11.addOrReplaceChild("d12", CubeListBuilder.create()
                        .texOffs(98, 39).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.15F, 0.35F)
                        .texOffs(30, 68).mirror(false).addBox(-0.82F, 2.09F, -0.23F, 1.63F, 0.98F, 0.45F)
                        .texOffs(37, 68).mirror(false).addBox(-0.67F, 2.99F, -0.14F, 0.47F, 0.32F, 0.28F)
                        .texOffs(42, 68).mirror(false).addBox(0.07F, 2.99F, -0.14F, 0.47F, 0.3F, 0.28F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, 0.1F, 0F, 0F));
        p_d11.addOrReplaceChild("d13", CubeListBuilder.create()
                        .texOffs(105, 39).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.11F, 0.35F)
                        .texOffs(47, 68).mirror(false).addBox(-0.82F, 2.05F, -0.23F, 1.63F, 0.97F, 0.45F)
                        .texOffs(54, 68).mirror(false).addBox(-0.67F, 2.93F, -0.14F, 0.47F, 0.23F, 0.28F)
                        .texOffs(59, 68).mirror(false).addBox(0.07F, 2.93F, -0.14F, 0.47F, 0.22F, 0.28F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, 0.1F, 0F, 0F));
        PartDefinition p_d14 = p_hips.addOrReplaceChild("d14", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.79F, 0.52F, 0F, 0F, 1.571F, 0F));
        p_d14.addOrReplaceChild("d15", CubeListBuilder.create()
                        .texOffs(112, 39).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.15F, 0.35F)
                        .texOffs(64, 68).mirror(false).addBox(-0.82F, 2.09F, -0.23F, 1.63F, 0.98F, 0.45F)
                        .texOffs(71, 68).mirror(false).addBox(-0.67F, 2.99F, -0.14F, 0.47F, 0.32F, 0.28F)
                        .texOffs(76, 68).mirror(false).addBox(0.07F, 2.99F, -0.14F, 0.47F, 0.3F, 0.28F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, -0.1F, 0F, 0F));
        p_d14.addOrReplaceChild("d16", CubeListBuilder.create()
                        .texOffs(119, 39).mirror(false).addBox(-0.82F, 0F, -0.17F, 1.63F, 2.11F, 0.35F)
                        .texOffs(81, 68).mirror(false).addBox(-0.82F, 2.05F, -0.23F, 1.63F, 0.97F, 0.45F)
                        .texOffs(88, 68).mirror(false).addBox(-0.67F, 2.93F, -0.14F, 0.47F, 0.23F, 0.28F)
                        .texOffs(93, 68).mirror(false).addBox(0.07F, 2.93F, -0.14F, 0.47F, 0.22F, 0.28F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, -0.1F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(149, 0).mirror(false).addBox(-1.35F, -0.44F, -1.44F, 2.7F, 3.32F, 2.88F)
                        .texOffs(162, 0).mirror(false).addBox(-1.05F, 2.18F, -1.18F, 2.09F, 3.32F, 2.36F),
                PartPose.offsetAndRotation(1.57F, 1.22F, 0F, -0.04F, 0F, -0.03F));
        p_left_thigh.addOrReplaceChild("d17", CubeListBuilder.create()
                        .texOffs(126, 39).mirror(false).addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 2.27F, 0F, 0.06F, 0F, 0.1F));
        p_left_thigh.addOrReplaceChild("d18", CubeListBuilder.create()
                        .texOffs(139, 39).mirror(false).addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 3.4F, 0F, 0.06F, 0F, 0.1F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(36, 12).mirror(false).addBox(-1.13F, 0F, -1.22F, 2.27F, 2.79F, 2.44F)
                        .texOffs(136, 20).mirror(false).addBox(-0.87F, 2.09F, -0.96F, 1.75F, 2.79F, 1.92F)
                        .texOffs(145, 20).mirror(false).addBox(-1.27F, 0.52F, -1.53F, 2.53F, 3.66F, 0.7F)
                        .texOffs(152, 39).mirror(false).addBox(-1.31F, 1.22F, -1.31F, 2.62F, 0.44F, 2.7F)
                        .texOffs(165, 39).mirror(false).addBox(-1.31F, 2.97F, -1.31F, 2.62F, 0.44F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, 0.08F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d19", CubeListBuilder.create()
                        .texOffs(154, 20).mirror(false).addBox(-1.22F, 0.35F, -1.83F, 0.74F, 3.93F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d20", CubeListBuilder.create()
                        .texOffs(159, 20).mirror(false).addBox(-0.38F, 0.66F, -1.83F, 0.74F, 3.51F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d21", CubeListBuilder.create()
                        .texOffs(164, 20).mirror(false).addBox(0.47F, 0.51F, -1.83F, 0.74F, 3.72F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d22", CubeListBuilder.create()
                        .texOffs(178, 39).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.2F, 0.22F),
                PartPose.offsetAndRotation(0.3F, 1.26F, -1.89F, 0F, 0F, 0.3F));
        p_left_shin.addOrReplaceChild("d23", CubeListBuilder.create()
                        .texOffs(227, 55).mirror(false).addBox(-1.05F, -1.05F, -0.52F, 2.09F, 1.66F, 0.87F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.4F, 0.3F, 0F, 0F));
        p_left_shin.addOrReplaceChild("d24", CubeListBuilder.create()
                        .texOffs(236, 55).mirror(false).addBox(-0.35F, -0.97F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(98, 68).mirror(false).addBox(-0.25F, -1.35F, -0.25F, 0.5F, 0.47F, 0.5F)
                        .texOffs(103, 68).mirror(false).addBox(-0.13F, -1.57F, -0.13F, 0.25F, 0.31F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.52F, -1.75F, 0.5F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(169, 20).mirror(false).addBox(-1.08F, -0.44F, -1.08F, 2.17F, 1.66F, 2.24F)
                        .texOffs(183, 39).mirror(false).addBox(-1.25F, -0.61F, -1.25F, 2.5F, 0.7F, 2.54F)
                        .texOffs(182, 20).mirror(false).addBox(-1.18F, 0.39F, -2.06F, 2.36F, 0.83F, 3.32F)
                        .texOffs(108, 68).mirror(false).addBox(-0.99F, 0.53F, -2.59F, 1.98F, 0.66F, 0.8F)
                        .texOffs(197, 20).mirror(false).addBox(-1.25F, 0.83F, -2.32F, 2.5F, 0.39F, 3.65F)
                        .texOffs(115, 68).mirror(false).addBox(-0.7F, 0.44F, -3.05F, 1.4F, 0.79F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.54F, 0F, -0.04F, 0F, 0F));
        p_left_foot.addOrReplaceChild("d25", CubeListBuilder.create()
                        .texOffs(241, 55).mirror(false).addBox(-0.35F, -0.17F, -0.87F, 0.7F, 0.52F, 1.05F),
                PartPose.offsetAndRotation(0F, 0.52F, -2.97F, -0.5F, 0F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(175, 0).mirror().addBox(-1.35F, -0.44F, -1.44F, 2.7F, 3.32F, 2.88F)
                        .texOffs(188, 0).mirror().addBox(-1.05F, 2.18F, -1.18F, 2.09F, 3.32F, 2.36F),
                PartPose.offsetAndRotation(-1.57F, 1.22F, 0F, -0.04F, 0F, 0.03F));
        p_right_thigh.addOrReplaceChild("d26", CubeListBuilder.create()
                        .texOffs(196, 39).mirror().addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 2.27F, 0F, 0.06F, 0F, -0.1F));
        p_right_thigh.addOrReplaceChild("d27", CubeListBuilder.create()
                        .texOffs(209, 39).mirror().addBox(-1.4F, -0.22F, -1.48F, 2.79F, 0.44F, 2.97F),
                PartPose.offsetAndRotation(0F, 3.4F, 0F, 0.06F, 0F, -0.1F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(49, 12).mirror().addBox(-1.13F, 0F, -1.22F, 2.27F, 2.79F, 2.44F)
                        .texOffs(212, 20).mirror().addBox(-0.87F, 2.09F, -0.96F, 1.75F, 2.79F, 1.92F)
                        .texOffs(221, 20).mirror().addBox(-1.27F, 0.52F, -1.53F, 2.53F, 3.66F, 0.7F)
                        .texOffs(222, 39).mirror().addBox(-1.31F, 1.22F, -1.31F, 2.62F, 0.44F, 2.7F)
                        .texOffs(235, 39).mirror().addBox(-1.31F, 2.97F, -1.31F, 2.62F, 0.44F, 2.7F),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, 0.08F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d28", CubeListBuilder.create()
                        .texOffs(230, 20).mirror().addBox(0.48F, 0.35F, -1.83F, 0.74F, 3.93F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d29", CubeListBuilder.create()
                        .texOffs(235, 20).mirror().addBox(-0.36F, 0.66F, -1.83F, 0.74F, 3.51F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d30", CubeListBuilder.create()
                        .texOffs(240, 20).mirror().addBox(-1.2F, 0.51F, -1.83F, 0.74F, 3.72F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d31", CubeListBuilder.create()
                        .texOffs(248, 39).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 2.2F, 0.22F),
                PartPose.offsetAndRotation(-0.3F, 1.26F, -1.89F, 0F, 0F, -0.3F));
        p_right_shin.addOrReplaceChild("d32", CubeListBuilder.create()
                        .texOffs(248, 55).mirror().addBox(-1.05F, -1.05F, -0.52F, 2.09F, 1.66F, 0.87F),
                PartPose.offsetAndRotation(0F, 0.09F, -1.4F, 0.3F, 0F, 0F));
        p_right_shin.addOrReplaceChild("d33", CubeListBuilder.create()
                        .texOffs(0, 60).mirror(false).addBox(-0.35F, -0.97F, -0.35F, 0.7F, 1.04F, 0.7F)
                        .texOffs(122, 68).mirror(false).addBox(-0.25F, -1.35F, -0.25F, 0.5F, 0.47F, 0.5F)
                        .texOffs(127, 68).mirror(false).addBox(-0.13F, -1.57F, -0.13F, 0.25F, 0.31F, 0.25F),
                PartPose.offsetAndRotation(0F, -0.52F, -1.75F, 0.5F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(0, 27).mirror().addBox(-1.08F, -0.44F, -1.08F, 2.17F, 1.66F, 2.24F)
                        .texOffs(0, 45).mirror().addBox(-1.25F, -0.61F, -1.25F, 2.5F, 0.7F, 2.54F)
                        .texOffs(13, 27).mirror().addBox(-1.18F, 0.39F, -2.06F, 2.36F, 0.83F, 3.32F)
                        .texOffs(132, 68).mirror().addBox(-0.99F, 0.53F, -2.59F, 1.98F, 0.66F, 0.8F)
                        .texOffs(28, 27).mirror().addBox(-1.25F, 0.83F, -2.32F, 2.5F, 0.39F, 3.65F)
                        .texOffs(139, 68).mirror().addBox(-0.7F, 0.44F, -3.05F, 1.4F, 0.79F, 0.87F),
                PartPose.offsetAndRotation(0F, 4.54F, 0F, -0.04F, 0F, 0F));
        p_right_foot.addOrReplaceChild("d34", CubeListBuilder.create()
                        .texOffs(5, 60).mirror().addBox(-0.35F, -0.17F, -0.87F, 0.7F, 0.52F, 1.05F),
                PartPose.offsetAndRotation(0F, 0.52F, -2.97F, -0.5F, 0F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(84, 0).mirror(false).addBox(-2.53F, -4.36F, -1.48F, 5.06F, 4.54F, 2.97F)
                        .texOffs(43, 27).mirror(false).addBox(-2.66F, -3.66F, -1.66F, 5.32F, 0.7F, 3.32F)
                        .texOffs(64, 27).mirror(false).addBox(-2.66F, -2.44F, -1.66F, 5.32F, 0.7F, 3.32F)
                        .texOffs(85, 27).mirror(false).addBox(-2.66F, -1.22F, -1.66F, 5.32F, 0.7F, 3.32F),
                PartPose.offsetAndRotation(0F, -1.31F, 0F, 0.02F, 0F, 0F));
        p_torso.addOrReplaceChild("d35", CubeListBuilder.create()
                        .texOffs(146, 68).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -3.32F, -1.75F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d36", CubeListBuilder.create()
                        .texOffs(151, 68).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -2.09F, -1.75F, 0F, 0F, 0.6F));
        p_torso.addOrReplaceChild("d37", CubeListBuilder.create()
                        .texOffs(156, 68).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -0.87F, -1.75F, 0F, 0F, 0.6F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(23, 0).mirror(false).addBox(-3.14F, -5.58F, -1.75F, 6.28F, 5.67F, 3.49F)
                        .texOffs(106, 27).mirror(false).addBox(2.88F, -4.01F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(117, 27).mirror(false).addBox(2.79F, -2.09F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(128, 27).mirror().addBox(-3.32F, -4.01F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(139, 27).mirror().addBox(-3.23F, -2.09F, -1.57F, 0.44F, 0.61F, 3.32F)
                        .texOffs(201, 0).mirror(false).addBox(-1.13F, -5.24F, -2.75F, 2.27F, 5.41F, 0.35F)
                        .texOffs(62, 12).mirror(false).addBox(-0.09F, -4.89F, -2.97F, 0.17F, 4.71F, 0.26F),
                PartPose.offsetAndRotation(0F, -4.36F, 0F, 0F, 0F, 0F));
        PartDefinition p_d38 = p_chest.addOrReplaceChild("d38", CubeListBuilder.create()
                        .texOffs(13, 45).mirror(false).addBox(0.17F, 0F, -0.52F, 3.05F, 2.97F, 0.87F),
                PartPose.offsetAndRotation(0F, -5.32F, -1.83F, 0.04F, -0.12F, 0F));
        p_d38.addOrReplaceChild("d39", CubeListBuilder.create()
                        .texOffs(150, 27).mirror(false).addBox(0.22F, -0.17F, -0.83F, 0.91F, 3.23F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d40", CubeListBuilder.create()
                        .texOffs(24, 45).mirror(false).addBox(1.24F, 0.14F, -0.83F, 0.91F, 2.81F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d41", CubeListBuilder.create()
                        .texOffs(155, 27).mirror(false).addBox(2.25F, -0.02F, -0.83F, 0.91F, 3.02F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d38.addOrReplaceChild("d42", CubeListBuilder.create()
                        .texOffs(12, 60).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.78F, 0.22F),
                PartPose.offsetAndRotation(2.07F, 0.59F, -0.89F, 0F, 0F, 0.3F));
        PartDefinition p_d43 = p_chest.addOrReplaceChild("d43", CubeListBuilder.create()
                        .texOffs(29, 45).mirror(false).addBox(0.17F, 0F, -0.44F, 2.62F, 2.44F, 0.7F),
                PartPose.offsetAndRotation(0F, -2.62F, -1.75F, -0.05F, -0.1F, 0F));
        p_d43.addOrReplaceChild("d44", CubeListBuilder.create()
                        .texOffs(38, 45).mirror(false).addBox(0.22F, -0.17F, -0.74F, 0.77F, 2.7F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d43.addOrReplaceChild("d45", CubeListBuilder.create()
                        .texOffs(43, 45).mirror(false).addBox(1.09F, 0.14F, -0.74F, 0.77F, 2.29F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d43.addOrReplaceChild("d46", CubeListBuilder.create()
                        .texOffs(48, 45).mirror(false).addBox(1.96F, -0.02F, -0.74F, 0.77F, 2.5F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d47 = p_chest.addOrReplaceChild("d47", CubeListBuilder.create()
                        .texOffs(67, 12).mirror(false).addBox(0.17F, 0F, 0F, 2.88F, 4.19F, 0.61F),
                PartPose.offsetAndRotation(0F, -5.24F, 1.4F, 0F, 0.08F, 0F));
        p_d47.addOrReplaceChild("d48", CubeListBuilder.create()
                        .texOffs(76, 12).mirror(false).addBox(0.22F, -0.17F, 0.39F, 0.86F, 4.45F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d47.addOrReplaceChild("d49", CubeListBuilder.create()
                        .texOffs(81, 12).mirror(false).addBox(1.18F, 0.14F, 0.39F, 0.86F, 4.03F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d47.addOrReplaceChild("d50", CubeListBuilder.create()
                        .texOffs(86, 12).mirror(false).addBox(2.14F, -0.02F, 0.39F, 0.86F, 4.24F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d51", CubeListBuilder.create()
                        .texOffs(91, 12).mirror(false).addBox(-1.22F, -0.79F, -1.48F, 2.44F, 1.13F, 3.05F),
                PartPose.offsetAndRotation(1.22F, -5.67F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_d52 = p_chest.addOrReplaceChild("d52", CubeListBuilder.create()
                        .texOffs(53, 45).mirror().addBox(-3.23F, 0F, -0.52F, 3.05F, 2.97F, 0.87F),
                PartPose.offsetAndRotation(0F, -5.32F, -1.83F, 0.04F, 0.12F, 0F));
        p_d52.addOrReplaceChild("d53", CubeListBuilder.create()
                        .texOffs(160, 27).mirror().addBox(-1.13F, -0.17F, -0.83F, 0.91F, 3.23F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d54", CubeListBuilder.create()
                        .texOffs(64, 45).mirror().addBox(-2.15F, 0.14F, -0.83F, 0.91F, 2.81F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d55", CubeListBuilder.create()
                        .texOffs(165, 27).mirror().addBox(-3.17F, -0.02F, -0.83F, 0.91F, 3.02F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d52.addOrReplaceChild("d56", CubeListBuilder.create()
                        .texOffs(17, 60).mirror(false).addBox(-0.08F, 0F, -0.07F, 0.16F, 1.78F, 0.22F),
                PartPose.offsetAndRotation(-2.07F, 0.59F, -0.89F, 0F, 0F, -0.3F));
        PartDefinition p_d57 = p_chest.addOrReplaceChild("d57", CubeListBuilder.create()
                        .texOffs(69, 45).mirror().addBox(-2.79F, 0F, -0.44F, 2.62F, 2.44F, 0.7F),
                PartPose.offsetAndRotation(0F, -2.62F, -1.75F, -0.05F, 0.1F, 0F));
        p_d57.addOrReplaceChild("d58", CubeListBuilder.create()
                        .texOffs(78, 45).mirror().addBox(-0.99F, -0.17F, -0.74F, 0.77F, 2.7F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d57.addOrReplaceChild("d59", CubeListBuilder.create()
                        .texOffs(83, 45).mirror().addBox(-1.86F, 0.14F, -0.74F, 0.77F, 2.29F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d57.addOrReplaceChild("d60", CubeListBuilder.create()
                        .texOffs(88, 45).mirror().addBox(-2.73F, -0.02F, -0.74F, 0.77F, 2.5F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_d61 = p_chest.addOrReplaceChild("d61", CubeListBuilder.create()
                        .texOffs(106, 12).mirror().addBox(-3.05F, 0F, 0F, 2.88F, 4.19F, 0.61F),
                PartPose.offsetAndRotation(0F, -5.24F, 1.4F, 0F, -0.08F, 0F));
        p_d61.addOrReplaceChild("d62", CubeListBuilder.create()
                        .texOffs(115, 12).mirror().addBox(-1.07F, -0.17F, 0.39F, 0.86F, 4.45F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d61.addOrReplaceChild("d63", CubeListBuilder.create()
                        .texOffs(120, 12).mirror().addBox(-2.03F, 0.14F, 0.39F, 0.86F, 4.03F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d61.addOrReplaceChild("d64", CubeListBuilder.create()
                        .texOffs(125, 12).mirror().addBox(-2.99F, -0.02F, 0.39F, 0.86F, 4.24F, 0.52F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("d65", CubeListBuilder.create()
                        .texOffs(130, 12).mirror().addBox(-1.22F, -0.79F, -1.48F, 2.44F, 1.13F, 3.05F),
                PartPose.offsetAndRotation(-1.22F, -5.67F, 0F, 0F, 0F, -0.3F));
        p_chest.addOrReplaceChild("d66", CubeListBuilder.create()
                        .texOffs(22, 60).mirror(false).addBox(-0.96F, -0.96F, -0.26F, 1.92F, 1.92F, 0.61F),
                PartPose.offsetAndRotation(0F, -3.66F, -2.62F, 0F, 0F, 0.78F));
        p_chest.addOrReplaceChild("d67", CubeListBuilder.create()
                        .texOffs(29, 60).mirror(false).addBox(-0.61F, -0.61F, -0.35F, 1.22F, 1.22F, 0.7F),
                PartPose.offsetAndRotation(0F, -3.66F, -2.79F, 0F, 0F, 0.78F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(93, 45).mirror(false).addBox(-0.83F, -1.57F, -0.83F, 1.66F, 1.92F, 1.66F),
                PartPose.offsetAndRotation(0F, -5.67F, -0.17F, 0F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(46, 0).mirror(false).addBox(-2.01F, -4.89F, -2.09F, 4.01F, 3.84F, 4.19F)
                        .texOffs(170, 27).mirror(false).addBox(-1.57F, -1.4F, -2.09F, 3.14F, 1.05F, 2.97F)
                        .texOffs(36, 60).mirror(false).addBox(-0.87F, -0.52F, -2.36F, 1.75F, 0.79F, 1.4F)
                        .texOffs(161, 68).mirror(false).addBox(1.12F, -1.61F, -2.2F, 0.64F, 0.98F, 0.35F)
                        .texOffs(185, 27).mirror(false).addBox(1.44F, -1.27F, -2.01F, 0.68F, 1.27F, 2.09F)
                        .texOffs(166, 68).mirror().addBox(-1.77F, -1.61F, -2.2F, 0.64F, 0.98F, 0.35F)
                        .texOffs(194, 27).mirror().addBox(-2.13F, -1.27F, -2.01F, 0.68F, 1.27F, 2.09F)
                        .texOffs(171, 68).mirror(false).addBox(-0.88F, -0.92F, -2.4F, 1.77F, 0.39F, 0.44F)
                        .texOffs(178, 68).mirror(false).addBox(-0.76F, -0.57F, -2.29F, 1.53F, 0.31F, 0.35F)
                        .texOffs(185, 68).mirror(false).addBox(-0.68F, -0.31F, -2.37F, 1.36F, 0.35F, 0.44F)
                        .texOffs(192, 68).mirror(false).addBox(-0.64F, -0.34F, -2.4F, 1.28F, 0.49F, 0.7F)
                        .texOffs(210, 0).mirror(false).addBox(-2.01F, -4.54F, 1.4F, 4.01F, 4.01F, 1.05F)
                        .texOffs(145, 12).mirror(false).addBox(1.92F, -4.54F, -2.18F, 0.35F, 0.61F, 4.19F)
                        .texOffs(158, 12).mirror().addBox(-2.27F, -4.54F, -2.18F, 0.35F, 0.61F, 4.19F),
                PartPose.offsetAndRotation(0F, -1.4F, 0F, 0F, 0F, 0F));
        PartDefinition p_d68 = p_head.addOrReplaceChild("d68", CubeListBuilder.create()
                        .texOffs(45, 60).mirror(false).addBox(-0.85F, -0.55F, -0.22F, 1.7F, 1.18F, 0.87F)
                        .texOffs(199, 68).mirror(false).addBox(-0.5F, -0.24F, -0.52F, 1F, 0.48F, 0.52F),
                PartPose.offsetAndRotation(0.96F, -2.79F, -2.09F, 0F, -0.12F, -0.3F));
        p_d68.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(204, 68).mirror(false).addBox(-0.62F, 0F, -0.56F, 1.25F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.36F, -0.26F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d69", CubeListBuilder.create()
                        .texOffs(52, 60).mirror(false).addBox(-1.11F, -0.65F, -0.83F, 2.22F, 0.87F, 1.66F)
                        .texOffs(63, 60).mirror(false).addBox(-0.59F, -1.09F, -0.35F, 1.35F, 0.61F, 1.31F),
                PartPose.offsetAndRotation(0.96F, -3.33F, -2.18F, 0.12F, -0.12F, -0.4F));
        p_head.addOrReplaceChild("d70", CubeListBuilder.create()
                        .texOffs(72, 60).mirror(false).addBox(-0.6F, -0.35F, -0.39F, 1.2F, 0.79F, 1.05F),
                PartPose.offsetAndRotation(1.2F, -1.95F, -2.09F, 0.1F, -0.35F, 0.2F));
        PartDefinition p_d71 = p_head.addOrReplaceChild("d71", CubeListBuilder.create()
                        .texOffs(81, 60).mirror().addBox(-0.85F, -0.55F, -0.22F, 1.7F, 1.18F, 0.87F)
                        .texOffs(211, 68).mirror().addBox(-0.5F, -0.24F, -0.52F, 1F, 0.48F, 0.52F),
                PartPose.offsetAndRotation(-0.96F, -2.79F, -2.09F, 0F, 0.12F, 0.3F));
        p_d71.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(216, 68).mirror(false).addBox(-0.62F, 0F, -0.56F, 1.25F, 0.72F, 0.94F),
                PartPose.offsetAndRotation(0F, -0.36F, -0.26F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d72", CubeListBuilder.create()
                        .texOffs(88, 60).mirror().addBox(-1.11F, -0.65F, -0.83F, 2.22F, 0.87F, 1.66F)
                        .texOffs(99, 60).mirror().addBox(-0.59F, -1.09F, -0.35F, 1.35F, 0.61F, 1.31F),
                PartPose.offsetAndRotation(-0.96F, -3.33F, -2.18F, 0.12F, 0.12F, 0.4F));
        p_head.addOrReplaceChild("d73", CubeListBuilder.create()
                        .texOffs(108, 60).mirror().addBox(-0.6F, -0.35F, -0.39F, 1.2F, 0.79F, 1.05F),
                PartPose.offsetAndRotation(-1.2F, -1.95F, -2.09F, 0.1F, 0.35F, -0.2F));
        p_head.addOrReplaceChild("d74", CubeListBuilder.create()
                        .texOffs(117, 60).mirror(false).addBox(-0.24F, 0F, -0.41F, 0.49F, 1.07F, 0.54F)
                        .texOffs(223, 68).mirror(false).addBox(-0.38F, 0.73F, -0.54F, 0.76F, 0.49F, 0.65F),
                PartPose.offsetAndRotation(0F, -2.96F, -2.09F, -0.22F, 0F, 0F));
        p_head.addOrReplaceChild("d75", CubeListBuilder.create()
                        .texOffs(122, 60).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.31F, 0.26F),
                PartPose.offsetAndRotation(0.96F, -2.27F, -2.22F, 0F, 0F, 0.06F));
        p_head.addOrReplaceChild("d76", CubeListBuilder.create()
                        .texOffs(127, 60).mirror(false).addBox(-0.07F, 0F, -0.09F, 0.14F, 1.31F, 0.26F),
                PartPose.offsetAndRotation(-0.96F, -2.27F, -2.22F, 0F, 0F, -0.06F));
        p_head.addOrReplaceChild("d77", CubeListBuilder.create()
                        .texOffs(171, 12).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(-1.66F, -4.68F, -2.09F, 0F, 0F, -0.2F));
        p_head.addOrReplaceChild("d78", CubeListBuilder.create()
                        .texOffs(203, 27).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(102, 45).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(-1.66F, -4.97F, 1.92F, 0.25F, 0F, 0.1F));
        p_head.addOrReplaceChild("d79", CubeListBuilder.create()
                        .texOffs(184, 12).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(-0.83F, -4.78F, -2.09F, 0F, 0F, -0.1F));
        p_head.addOrReplaceChild("d80", CubeListBuilder.create()
                        .texOffs(208, 27).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(107, 45).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(-0.83F, -4.97F, 1.92F, 0.25F, 0F, 0.05F));
        p_head.addOrReplaceChild("d81", CubeListBuilder.create()
                        .texOffs(197, 12).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(0F, -4.89F, -2.09F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("d82", CubeListBuilder.create()
                        .texOffs(213, 27).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(112, 45).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(0F, -4.97F, 1.92F, 0.25F, 0F, 0F));
        p_head.addOrReplaceChild("d83", CubeListBuilder.create()
                        .texOffs(210, 12).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(0.83F, -4.78F, -2.09F, 0F, 0F, 0.1F));
        p_head.addOrReplaceChild("d84", CubeListBuilder.create()
                        .texOffs(218, 27).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(117, 45).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(0.83F, -4.97F, 1.92F, 0.25F, 0F, -0.05F));
        p_head.addOrReplaceChild("d85", CubeListBuilder.create()
                        .texOffs(223, 12).mirror(false).addBox(-0.48F, -0.44F, -0.09F, 0.96F, 0.7F, 4.54F),
                PartPose.offsetAndRotation(1.66F, -4.68F, -2.09F, 0F, 0F, 0.2F));
        p_head.addOrReplaceChild("d86", CubeListBuilder.create()
                        .texOffs(223, 27).mirror(false).addBox(-0.5F, 0F, -0.35F, 1F, 3.13F, 0.7F)
                        .texOffs(122, 45).mirror(false).addBox(-0.29F, 2.64F, -0.22F, 0.58F, 2.25F, 0.45F),
                PartPose.offsetAndRotation(1.66F, -4.97F, 1.92F, 0.25F, 0F, -0.1F));
        p_head.addOrReplaceChild("d87", CubeListBuilder.create()
                        .texOffs(236, 12).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.13F, 1.22F)
                        .texOffs(127, 45).mirror(false).addBox(-0.15F, 2.64F, -0.39F, 0.3F, 2.25F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.54F, -0.79F, 0.1F, 0F, -0.08F));
        p_head.addOrReplaceChild("d88", CubeListBuilder.create()
                        .texOffs(243, 12).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.29F, 1.22F)
                        .texOffs(132, 45).mirror(false).addBox(-0.15F, 2.78F, -0.39F, 0.3F, 2.37F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.28F, 0.35F, 0.2F, 0F, -0.08F));
        p_head.addOrReplaceChild("d89", CubeListBuilder.create()
                        .texOffs(250, 12).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.46F, 1.22F)
                        .texOffs(137, 45).mirror(false).addBox(-0.15F, 2.92F, -0.39F, 0.3F, 2.49F, 0.78F),
                PartPose.offsetAndRotation(2.05F, -4.01F, 1.48F, 0.3F, 0F, -0.08F));
        p_head.addOrReplaceChild("d90", CubeListBuilder.create()
                        .texOffs(142, 45).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.61F, 2.57F, 0.44F)
                        .texOffs(132, 60).mirror(false).addBox(-0.18F, 2.17F, -0.14F, 0.35F, 1.85F, 0.28F),
                PartPose.offsetAndRotation(1.66F, -4.8F, -2.09F, -0.05F, 0F, -0.16F));
        p_head.addOrReplaceChild("d91", CubeListBuilder.create()
                        .texOffs(0, 20).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.13F, 1.22F)
                        .texOffs(147, 45).mirror(false).addBox(-0.15F, 2.64F, -0.39F, 0.3F, 2.25F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.54F, -0.79F, 0.1F, 0F, 0.08F));
        p_head.addOrReplaceChild("d92", CubeListBuilder.create()
                        .texOffs(7, 20).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.29F, 1.22F)
                        .texOffs(152, 45).mirror(false).addBox(-0.15F, 2.78F, -0.39F, 0.3F, 2.37F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.28F, 0.35F, 0.2F, 0F, 0.08F));
        p_head.addOrReplaceChild("d93", CubeListBuilder.create()
                        .texOffs(14, 20).mirror(false).addBox(-0.26F, 0F, -0.61F, 0.52F, 3.46F, 1.22F)
                        .texOffs(157, 45).mirror(false).addBox(-0.15F, 2.92F, -0.39F, 0.3F, 2.49F, 0.78F),
                PartPose.offsetAndRotation(-2.05F, -4.01F, 1.48F, 0.3F, 0F, 0.08F));
        p_head.addOrReplaceChild("d94", CubeListBuilder.create()
                        .texOffs(162, 45).mirror(false).addBox(-0.31F, 0F, -0.22F, 0.61F, 2.57F, 0.44F)
                        .texOffs(137, 60).mirror(false).addBox(-0.18F, 2.17F, -0.14F, 0.35F, 1.85F, 0.28F),
                PartPose.offsetAndRotation(-1.66F, -4.8F, -2.09F, -0.05F, 0F, 0.16F));
        PartDefinition p_left_ear = p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(142, 60).mirror(false).addBox(-0.19F, -0.48F, 3.32F, 0.38F, 0.61F, 1.13F)
                        .texOffs(228, 68).mirror(false).addBox(-0.14F, -0.44F, 4.19F, 0.28F, 0.35F, 0.7F)
                        .texOffs(167, 45).mirror(false).addBox(0.17F, -0.26F, 0.35F, 0.17F, 0.61F, 2.27F)
                        .texOffs(233, 68).mirror(false).addBox(-0.35F, 0.26F, 1.22F, 0.7F, 0.61F, 0.26F)
                        .texOffs(238, 68).mirror(false).addBox(-0.35F, 0.35F, 1.92F, 0.7F, 0.52F, 0.26F),
                PartPose.offsetAndRotation(1.92F, -2.79F, 0.17F, 0.45F, 0.55F, 0F));
        p_left_ear.addOrReplaceChild("d95", CubeListBuilder.create()
                        .texOffs(176, 45).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0.17F, 0F, -0.16F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d96", CubeListBuilder.create()
                        .texOffs(228, 27).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 3.66F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_left_ear.addOrReplaceChild("d97", CubeListBuilder.create()
                        .texOffs(185, 45).mirror(false).addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_right_ear = p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(149, 60).mirror().addBox(-0.19F, -0.48F, 3.32F, 0.38F, 0.61F, 1.13F)
                        .texOffs(243, 68).mirror().addBox(-0.14F, -0.44F, 4.19F, 0.28F, 0.35F, 0.7F)
                        .texOffs(194, 45).mirror().addBox(-0.35F, -0.26F, 0.35F, 0.17F, 0.61F, 2.27F)
                        .texOffs(248, 68).mirror().addBox(-0.35F, 0.26F, 1.22F, 0.7F, 0.61F, 0.26F)
                        .texOffs(0, 71).mirror().addBox(-0.35F, 0.35F, 1.92F, 0.7F, 0.52F, 0.26F),
                PartPose.offsetAndRotation(-1.92F, -2.79F, 0.17F, 0.45F, -0.55F, 0F));
        p_right_ear.addOrReplaceChild("d98", CubeListBuilder.create()
                        .texOffs(203, 45).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0.17F, 0F, -0.16F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d99", CubeListBuilder.create()
                        .texOffs(239, 27).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 3.66F),
                PartPose.offsetAndRotation(0F, 0.09F, 0F, 0F, 0F, 0F));
        p_right_ear.addOrReplaceChild("d100", CubeListBuilder.create()
                        .texOffs(212, 45).mirror().addBox(-0.24F, -0.48F, 0F, 0.49F, 0.87F, 2.97F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.16F, 0F, 0F));
        PartDefinition p_hair = p_head.addOrReplaceChild("hair", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -2.62F, 2.44F, 0.12F, 0F, 0F));
        PartDefinition p_hair_2 = p_hair.addOrReplaceChild("hair_2", CubeListBuilder.create()
                        .texOffs(5, 71).mirror(false).addBox(-1.66F, 0.52F, -0.44F, 3.32F, 0.44F, 0.96F),
                PartPose.offsetAndRotation(0F, 4.19F, 0F, 0.05F, 0F, 0F));
        p_hair_2.addOrReplaceChild("d101", CubeListBuilder.create()
                        .texOffs(221, 45).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.4F, 0.61F)
                        .texOffs(156, 60).mirror(false).addBox(-0.28F, 2.03F, -0.2F, 0.56F, 1.73F, 0.39F),
                PartPose.offsetAndRotation(-1.24F, -0.52F, 0F, 0.03F, 0F, 0.045F));
        p_hair_2.addOrReplaceChild("d102", CubeListBuilder.create()
                        .texOffs(226, 45).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.74F, 0.61F)
                        .texOffs(161, 60).mirror(false).addBox(-0.28F, 2.31F, -0.2F, 0.56F, 1.97F, 0.39F),
                PartPose.offsetAndRotation(-0.41F, -0.52F, 0.09F, 0.03F, 0F, 0.015F));
        p_hair_2.addOrReplaceChild("d103", CubeListBuilder.create()
                        .texOffs(231, 45).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.74F, 0.61F)
                        .texOffs(166, 60).mirror(false).addBox(-0.28F, 2.31F, -0.2F, 0.56F, 1.97F, 0.39F),
                PartPose.offsetAndRotation(0.41F, -0.52F, 0F, 0.03F, 0F, -0.015F));
        p_hair_2.addOrReplaceChild("d104", CubeListBuilder.create()
                        .texOffs(236, 45).mirror(false).addBox(-0.48F, 0F, -0.31F, 0.96F, 2.4F, 0.61F)
                        .texOffs(171, 60).mirror(false).addBox(-0.28F, 2.03F, -0.2F, 0.56F, 1.73F, 0.39F),
                PartPose.offsetAndRotation(1.24F, -0.52F, 0.09F, 0.03F, 0F, -0.045F));
        p_hair.addOrReplaceChild("d105", CubeListBuilder.create()
                        .texOffs(250, 27).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(241, 45).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(-1.51F, 0F, 0F, 0F, 0F, 0.045F));
        p_hair.addOrReplaceChild("d106", CubeListBuilder.create()
                        .texOffs(0, 33).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(246, 45).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(-0.5F, 0F, 0.09F, 0.02F, 0F, 0.015F));
        p_hair.addOrReplaceChild("d107", CubeListBuilder.create()
                        .texOffs(7, 33).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(251, 45).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(0.5F, 0F, 0F, 0F, 0F, -0.015F));
        p_hair.addOrReplaceChild("d108", CubeListBuilder.create()
                        .texOffs(14, 33).mirror(false).addBox(-0.57F, 0F, -0.39F, 1.13F, 3.46F, 0.79F)
                        .texOffs(0, 50).mirror(false).addBox(-0.33F, 2.92F, -0.25F, 0.66F, 2.49F, 0.5F),
                PartPose.offsetAndRotation(1.51F, 0F, 0.09F, 0.02F, 0F, -0.045F));
        p_head.addOrReplaceChild("d109", CubeListBuilder.create()
                        .texOffs(16, 71).mirror(false).addBox(0F, -0.35F, -0.26F, 2.09F, 0.61F, 0.52F),
                PartPose.offsetAndRotation(0F, -4.36F, -2.27F, 0F, -0.06F, -0.14F));
        p_head.addOrReplaceChild("d110", CubeListBuilder.create()
                        .texOffs(25, 71).mirror(false).addBox(-2.09F, -0.35F, -0.26F, 2.09F, 0.61F, 0.52F),
                PartPose.offsetAndRotation(0F, -4.36F, -2.27F, 0F, 0.06F, 0.14F));
        p_head.addOrReplaceChild("d111", CubeListBuilder.create()
                        .texOffs(34, 71).mirror(false).addBox(-0.39F, -0.39F, -0.22F, 0.79F, 0.79F, 0.44F),
                PartPose.offsetAndRotation(0F, -4.36F, -2.57F, 0F, 0F, 0.78F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(21, 33).mirror(false).addBox(-1.09F, -1.05F, -1.22F, 2.18F, 1.75F, 2.44F)
                        .texOffs(21, 20).mirror(false).addBox(-1F, 0.35F, -1.09F, 2.01F, 2.79F, 2.18F)
                        .texOffs(34, 33).mirror(false).addBox(-0.83F, 2.44F, -0.92F, 1.66F, 2.79F, 1.83F),
                PartPose.offsetAndRotation(4.01F, -4.8F, 0F, 0F, 0F, -0.06F));
        p_left_arm.addOrReplaceChild("d112", CubeListBuilder.create()
                        .texOffs(5, 50).mirror(false).addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 1.4F, 0F, 0.08F, 0F, 0.14F));
        p_left_arm.addOrReplaceChild("d113", CubeListBuilder.create()
                        .texOffs(18, 50).mirror(false).addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.08F, 0F, 0.14F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(43, 33).mirror(false).addBox(-0.87F, 0F, -0.96F, 1.75F, 2.62F, 1.92F)
                        .texOffs(52, 33).mirror(false).addBox(-0.65F, 1.92F, -0.7F, 1.31F, 2.62F, 1.4F)
                        .texOffs(225, 0).mirror(false).addBox(-0.92F, 0.44F, -1F, 1.83F, 3.14F, 2.01F)
                        .texOffs(61, 33).mirror(false).addBox(-0.79F, 0.35F, -1.31F, 1.57F, 3.32F, 0.52F)
                        .texOffs(31, 50).mirror(false).addBox(-0.1F, 0.87F, -1.44F, 0.21F, 2.09F, 0.26F)
                        .texOffs(36, 50).mirror(false).addBox(-1.05F, 0.79F, -1.13F, 2.18F, 0.35F, 2.27F)
                        .texOffs(49, 50).mirror(false).addBox(-1.05F, 2.62F, -1.13F, 2.18F, 0.35F, 2.27F)
                        .texOffs(236, 0).mirror(false).addBox(-1.18F, 0.26F, -1.4F, 2.44F, 3.66F, 2.79F)
                        .texOffs(62, 50).mirror(false).addBox(-1.27F, 0.7F, -1.48F, 2.62F, 0.19F, 2.97F)
                        .texOffs(75, 50).mirror(false).addBox(-1.27F, 1.53F, -1.48F, 2.62F, 0.19F, 2.97F)
                        .texOffs(88, 50).mirror(false).addBox(-1.27F, 2.36F, -1.48F, 2.62F, 0.19F, 2.97F)
                        .texOffs(101, 50).mirror(false).addBox(-1.27F, 3.18F, -1.48F, 2.62F, 0.19F, 2.97F),
                PartPose.offsetAndRotation(0F, 4.89F, 0F, -0.12F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("d114", CubeListBuilder.create()
                        .texOffs(34, 20).mirror(false).addBox(0.7F, 0.17F, -0.87F, 0.61F, 3.66F, 1.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(114, 50).mirror(false).addBox(-0.5F, 0F, -0.82F, 1.01F, 1.13F, 1.65F),
                PartPose.offsetAndRotation(0F, 4.36F, 0F, 0F, 0F, 0F));
        PartDefinition p_d115 = p_left_hand.addOrReplaceChild("d115", CubeListBuilder.create()
                        .texOffs(39, 71).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.85F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, -0.62F, -0.15F, 0F, 0.138F));
        p_d115.addOrReplaceChild("d116", CubeListBuilder.create()
                        .texOffs(44, 71).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.77F, 0.3F)
                        .texOffs(49, 71).mirror(false).addBox(-0.09F, 0.71F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.77F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d117 = p_left_hand.addOrReplaceChild("d117", CubeListBuilder.create()
                        .texOffs(54, 71).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.99F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, -0.21F, -0.05F, 0F, 0.138F));
        p_d117.addOrReplaceChild("d118", CubeListBuilder.create()
                        .texOffs(59, 71).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.9F, 0.3F)
                        .texOffs(64, 71).mirror(false).addBox(-0.09F, 0.83F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.9F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d119 = p_left_hand.addOrReplaceChild("d119", CubeListBuilder.create()
                        .texOffs(69, 71).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.99F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, 0.21F, 0.05F, 0F, 0.138F));
        p_d119.addOrReplaceChild("d120", CubeListBuilder.create()
                        .texOffs(74, 71).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.9F, 0.3F)
                        .texOffs(79, 71).mirror(false).addBox(-0.09F, 0.83F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.9F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_d121 = p_left_hand.addOrReplaceChild("d121", CubeListBuilder.create()
                        .texOffs(84, 71).mirror(false).addBox(-0.17F, 0F, -0.17F, 0.35F, 0.85F, 0.35F),
                PartPose.offsetAndRotation(0.09F, 1.05F, 0.62F, 0.15F, 0F, 0.138F));
        p_d121.addOrReplaceChild("d122", CubeListBuilder.create()
                        .texOffs(89, 71).mirror(false).addBox(-0.15F, 0F, -0.15F, 0.3F, 0.77F, 0.3F)
                        .texOffs(94, 71).mirror(false).addBox(-0.09F, 0.71F, -0.09F, 0.18F, 0.44F, 0.18F),
                PartPose.offsetAndRotation(0F, 0.77F, 0F, 0F, 0F, 0.25F));
        p_left_hand.addOrReplaceChild("d123", CubeListBuilder.create()
                        .texOffs(176, 60).mirror(false).addBox(-0.19F, 0F, -0.19F, 0.37F, 1.19F, 0.37F)
                        .texOffs(99, 71).mirror(false).addBox(-0.1F, 1.11F, -0.1F, 0.21F, 0.35F, 0.21F),
                PartPose.offsetAndRotation(-0.16F, 0.4F, -0.65F, -0.55F, 0F, 0.15F));
        PartDefinition p_focus = p_left_hand.addOrReplaceChild("focus", CubeListBuilder.create()
                        .texOffs(181, 60).mirror(false).addBox(-0.39F, -0.52F, -0.39F, 0.79F, 1.05F, 0.79F),
                PartPose.offsetAndRotation(0F, 3.32F, -1.22F, 0F, 0F, 0F));
        p_focus.addOrReplaceChild("d124", CubeListBuilder.create()
                        .texOffs(104, 71).mirror(false).addBox(-0.31F, -0.76F, -0.31F, 0.61F, 0.81F, 0.61F)
                        .texOffs(109, 71).mirror(false).addBox(-0.22F, -1.05F, -0.22F, 0.44F, 0.37F, 0.44F)
                        .texOffs(114, 71).mirror(false).addBox(-0.11F, -1.22F, -0.11F, 0.22F, 0.24F, 0.22F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_focus.addOrReplaceChild("d125", CubeListBuilder.create()
                        .texOffs(119, 71).mirror(false).addBox(-0.31F, -0.76F, -0.31F, 0.61F, 0.81F, 0.61F)
                        .texOffs(124, 71).mirror(false).addBox(-0.22F, -1.05F, -0.22F, 0.44F, 0.37F, 0.44F)
                        .texOffs(129, 71).mirror(false).addBox(-0.11F, -1.22F, -0.11F, 0.22F, 0.24F, 0.22F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 3.142F, 0F, 0F));
        PartDefinition p_focus_facet = p_focus.addOrReplaceChild("focus_facet", CubeListBuilder.create()
                        .texOffs(134, 71).mirror(false).addBox(-0.37F, -0.44F, -0.37F, 0.73F, 0.87F, 0.73F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.785F, 0F));
        p_focus_facet.addOrReplaceChild("d126", CubeListBuilder.create()
                        .texOffs(139, 71).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.17F),
                PartPose.offsetAndRotation(0F, 0F, 1.13F, 0F, 0F, 0F));
        p_focus_facet.addOrReplaceChild("d127", CubeListBuilder.create()
                        .texOffs(144, 71).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.17F),
                PartPose.offsetAndRotation(0.98F, 0F, 0.57F, 0F, 1.047F, 0F));
        p_focus_facet.addOrReplaceChild("d128", CubeListBuilder.create()
                        .texOffs(149, 71).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.17F),
                PartPose.offsetAndRotation(0.98F, 0F, -0.57F, 0F, 2.094F, 0F));
        p_focus_facet.addOrReplaceChild("d129", CubeListBuilder.create()
                        .texOffs(154, 71).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.17F),
                PartPose.offsetAndRotation(0F, 0F, -1.13F, 0F, 3.142F, 0F));
        p_focus_facet.addOrReplaceChild("d130", CubeListBuilder.create()
                        .texOffs(159, 71).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.17F),
                PartPose.offsetAndRotation(-0.98F, 0F, -0.57F, 0F, 4.189F, 0F));
        p_focus_facet.addOrReplaceChild("d131", CubeListBuilder.create()
                        .texOffs(164, 71).mirror(false).addBox(-0.44F, -0.09F, -0.09F, 0.87F, 0.17F, 0.17F),
                PartPose.offsetAndRotation(-0.98F, 0F, 0.57F, 0F, 5.236F, 0F));
        p_left_forearm.addOrReplaceChild("d132", CubeListBuilder.create()
                        .texOffs(169, 71).mirror(false).addBox(-0.26F, -0.92F, -0.26F, 0.52F, 0.98F, 0.52F)
                        .texOffs(174, 71).mirror(false).addBox(-0.19F, -1.28F, -0.19F, 0.38F, 0.44F, 0.38F)
                        .texOffs(179, 71).mirror(false).addBox(-0.09F, -1.48F, -0.09F, 0.19F, 0.3F, 0.19F),
                PartPose.offsetAndRotation(1.22F, 1.05F, -0.79F, 0F, 0F, 0.9F));
        p_left_forearm.addOrReplaceChild("d133", CubeListBuilder.create()
                        .texOffs(184, 71).mirror(false).addBox(-0.26F, -0.92F, -0.26F, 0.52F, 0.98F, 0.52F)
                        .texOffs(189, 71).mirror(false).addBox(-0.19F, -1.28F, -0.19F, 0.38F, 0.44F, 0.38F)
                        .texOffs(194, 71).mirror(false).addBox(-0.09F, -1.48F, -0.09F, 0.19F, 0.3F, 0.19F),
                PartPose.offsetAndRotation(1.22F, 1.05F, 0.79F, 0F, 0F, 0.9F));
        PartDefinition p_left_mantle = p_left_arm.addOrReplaceChild("left_mantle", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.17F, -1.13F, 0F, 0F, 0F, 0.15F));
        PartDefinition p_d134 = p_left_mantle.addOrReplaceChild("d134", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.35F, -1.57F, 0F, 0F, 0F));
        p_d134.addOrReplaceChild("d135", CubeListBuilder.create()
                        .texOffs(123, 50).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(186, 60).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(199, 71).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d134.addOrReplaceChild("d136", CubeListBuilder.create()
                        .texOffs(130, 50).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(193, 60).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(206, 71).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d137 = p_left_mantle.addOrReplaceChild("d137", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.35F, 1.57F, 0F, 3.142F, 0F));
        p_d137.addOrReplaceChild("d138", CubeListBuilder.create()
                        .texOffs(137, 50).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(200, 60).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(213, 71).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d137.addOrReplaceChild("d139", CubeListBuilder.create()
                        .texOffs(144, 50).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(207, 60).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(220, 71).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d140 = p_left_mantle.addOrReplaceChild("d140", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.48F, -0.35F, 0F, 0F, 1.571F, 0F));
        p_d140.addOrReplaceChild("d141", CubeListBuilder.create()
                        .texOffs(151, 50).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(214, 60).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(227, 71).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.79F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d140.addOrReplaceChild("d142", CubeListBuilder.create()
                        .texOffs(158, 50).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(221, 60).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(234, 71).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.79F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d143 = p_left_mantle.addOrReplaceChild("d143", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.48F, -0.35F, 0F, 0F, -1.571F, 0F));
        p_d143.addOrReplaceChild("d144", CubeListBuilder.create()
                        .texOffs(165, 50).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(228, 60).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(241, 71).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.79F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d143.addOrReplaceChild("d145", CubeListBuilder.create()
                        .texOffs(172, 50).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(235, 60).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(248, 71).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.79F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d146 = p_left_mantle.addOrReplaceChild("d146", CubeListBuilder.create()
                        .texOffs(179, 50).mirror(false).addBox(-1.19F, -0.96F, -1.39F, 2.39F, 0.61F, 2.79F),
                PartPose.offsetAndRotation(0F, -0.09F, 0F, 0F, 0F, 0.12F));
        p_d146.addOrReplaceChild("d147", CubeListBuilder.create()
                        .texOffs(68, 33).mirror(false).addBox(-1.57F, -0.48F, -1.66F, 3.14F, 0.87F, 3.32F)
                        .texOffs(85, 33).mirror(false).addBox(-1.68F, 0.33F, -1.79F, 3.4F, 0.35F, 3.58F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.05F));
        p_d146.addOrReplaceChild("d148", CubeListBuilder.create()
                        .texOffs(102, 33).mirror(false).addBox(-1.48F, -0.48F, -1.57F, 2.95F, 0.87F, 3.15F)
                        .texOffs(117, 33).mirror(false).addBox(-1.58F, 0.33F, -1.71F, 3.21F, 0.35F, 3.41F),
                PartPose.offsetAndRotation(0.31F, 0.63F, 0F, 0F, 0F, 0.07F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(134, 33).mirror().addBox(-1.09F, -1.05F, -1.22F, 2.18F, 1.75F, 2.44F)
                        .texOffs(41, 20).mirror().addBox(-1F, 0.35F, -1.09F, 2.01F, 2.79F, 2.18F)
                        .texOffs(147, 33).mirror().addBox(-0.83F, 2.44F, -0.92F, 1.66F, 2.79F, 1.83F),
                PartPose.offsetAndRotation(-4.01F, -4.8F, 0F, 0F, 0F, 0.06F));
        p_right_arm.addOrReplaceChild("d149", CubeListBuilder.create()
                        .texOffs(192, 50).mirror().addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 1.4F, 0F, 0.08F, 0F, -0.14F));
        p_right_arm.addOrReplaceChild("d150", CubeListBuilder.create()
                        .texOffs(205, 50).mirror().addBox(-1.13F, -0.26F, -1.22F, 2.27F, 0.52F, 2.44F),
                PartPose.offsetAndRotation(0F, 2.79F, 0F, 0.08F, 0F, -0.14F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(156, 33).mirror().addBox(-0.87F, 0F, -0.96F, 1.75F, 2.62F, 1.92F)
                        .texOffs(165, 33).mirror().addBox(-0.65F, 1.92F, -0.7F, 1.31F, 2.62F, 1.4F)
                        .texOffs(0, 12).mirror().addBox(-0.92F, 0.44F, -1F, 1.83F, 3.14F, 2.01F)
                        .texOffs(174, 33).mirror().addBox(-0.79F, 0.35F, -1.31F, 1.57F, 3.32F, 0.52F)
                        .texOffs(218, 50).mirror().addBox(-0.1F, 0.87F, -1.44F, 0.21F, 2.09F, 0.26F)
                        .texOffs(223, 50).mirror().addBox(-1.05F, 0.79F, -1.13F, 2.18F, 0.35F, 2.27F)
                        .texOffs(236, 50).mirror().addBox(-1.05F, 2.62F, -1.13F, 2.18F, 0.35F, 2.27F),
                PartPose.offsetAndRotation(0F, 4.89F, 0F, -0.12F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("d151", CubeListBuilder.create()
                        .texOffs(54, 20).mirror().addBox(-1.31F, 0.17F, -0.87F, 0.61F, 3.66F, 1.75F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(181, 33).mirror().addBox(-0.75F, 0F, -0.66F, 1.49F, 2.09F, 1.41F)
                        .texOffs(0, 74).mirror().addBox(-0.83F, 0.13F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(7, 74).mirror().addBox(-0.83F, 0.62F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(14, 74).mirror().addBox(-0.83F, 1.12F, -1.03F, 1.66F, 0.42F, 0.56F)
                        .texOffs(21, 74).mirror().addBox(-0.83F, 1.61F, -1.03F, 1.66F, 0.42F, 0.56F),
                PartPose.offsetAndRotation(0F, 4.36F, 0F, 0F, 0F, 0F));
        p_right_hand.addOrReplaceChild("d152", CubeListBuilder.create()
                        .texOffs(242, 60).mirror().addBox(-0.22F, 0F, -0.7F, 0.43F, 0.63F, 1.03F),
                PartPose.offsetAndRotation(0.7F, 0.42F, -0.5F, 0.5F, 0F, 0F));
        PartDefinition p_weapon = p_right_hand.addOrReplaceChild("weapon", CubeListBuilder.create()
                        .texOffs(0, 55).mirror(false).addBox(-0.37F, -0.37F, -1.05F, 0.73F, 0.73F, 2.53F)
                        .texOffs(28, 74).mirror(false).addBox(-0.45F, -0.45F, -0.61F, 0.91F, 0.91F, 0.26F)
                        .texOffs(33, 74).mirror(false).addBox(-0.45F, -0.45F, 0.09F, 0.91F, 0.91F, 0.26F)
                        .texOffs(38, 74).mirror(false).addBox(-0.45F, -0.45F, 0.79F, 0.91F, 0.91F, 0.26F)
                        .texOffs(9, 55).mirror(false).addBox(-0.35F, -0.7F, -2.79F, 0.7F, 1.4F, 1.57F)
                        .texOffs(67, 0).mirror(false).addBox(-0.21F, -0.61F, -8.73F, 0.42F, 1.22F, 6.11F)
                        .texOffs(16, 55).mirror(false).addBox(-0.17F, -0.48F, -11.34F, 0.35F, 0.96F, 2.79F)
                        .texOffs(0, 0).mirror(false).addBox(-0.26F, -0.16F, -10.82F, 0.52F, 0.31F, 9.07F),
                PartPose.offsetAndRotation(0F, 1.22F, 0F, 0.6F, 0F, 0F));
        p_weapon.addOrReplaceChild("d153", CubeListBuilder.create()
                        .texOffs(43, 74).mirror(false).addBox(-0.39F, -0.76F, -0.39F, 0.79F, 0.81F, 0.79F)
                        .texOffs(48, 74).mirror(false).addBox(-0.28F, -1.05F, -0.28F, 0.57F, 0.37F, 0.57F)
                        .texOffs(53, 74).mirror(false).addBox(-0.14F, -1.22F, -0.14F, 0.28F, 0.24F, 0.28F),
                PartPose.offsetAndRotation(0F, 0F, 1.4F, -1.57F, 0F, 0F));
        p_weapon.addOrReplaceChild("d154", CubeListBuilder.create()
                        .texOffs(58, 74).mirror(false).addBox(-0.61F, -0.26F, -0.31F, 1.22F, 0.52F, 0.61F),
                PartPose.offsetAndRotation(0F, -1.05F, -1.22F, 0F, 0F, 0F));
        p_weapon.addOrReplaceChild("d155", CubeListBuilder.create()
                        .texOffs(65, 74).mirror(false).addBox(-0.61F, -0.26F, -0.31F, 1.22F, 0.52F, 0.61F),
                PartPose.offsetAndRotation(0.91F, -0.52F, -1.22F, 0F, 0F, 1.047F));
        p_weapon.addOrReplaceChild("d156", CubeListBuilder.create()
                        .texOffs(72, 74).mirror(false).addBox(-0.61F, -0.26F, -0.31F, 1.22F, 0.52F, 0.61F),
                PartPose.offsetAndRotation(0.91F, 0.52F, -1.22F, 0F, 0F, 2.094F));
        p_weapon.addOrReplaceChild("d157", CubeListBuilder.create()
                        .texOffs(79, 74).mirror(false).addBox(-0.61F, -0.26F, -0.31F, 1.22F, 0.52F, 0.61F),
                PartPose.offsetAndRotation(0F, 1.05F, -1.22F, 0F, 0F, 3.142F));
        p_weapon.addOrReplaceChild("d158", CubeListBuilder.create()
                        .texOffs(86, 74).mirror(false).addBox(-0.61F, -0.26F, -0.31F, 1.22F, 0.52F, 0.61F),
                PartPose.offsetAndRotation(-0.91F, 0.52F, -1.22F, 0F, 0F, 4.189F));
        p_weapon.addOrReplaceChild("d159", CubeListBuilder.create()
                        .texOffs(93, 74).mirror(false).addBox(-0.61F, -0.26F, -0.31F, 1.22F, 0.52F, 0.61F),
                PartPose.offsetAndRotation(-0.91F, -0.52F, -1.22F, 0F, 0F, 5.236F));
        p_weapon.addOrReplaceChild("d160", CubeListBuilder.create()
                        .texOffs(249, 60).mirror(false).addBox(-0.26F, -0.26F, -1.66F, 0.52F, 0.52F, 1.75F),
                PartPose.offsetAndRotation(0F, 1.13F, -1.22F, 0.35F, 0F, 0F));
        p_weapon.addOrReplaceChild("d161", CubeListBuilder.create()
                        .texOffs(0, 64).mirror(false).addBox(-0.26F, -0.26F, -1.66F, 0.52F, 0.52F, 1.75F),
                PartPose.offsetAndRotation(0F, -1.13F, -1.22F, -0.35F, 0F, 0F));
        p_weapon.addOrReplaceChild("d162", CubeListBuilder.create()
                        .texOffs(100, 74).mirror(false).addBox(-0.25F, -0.35F, -0.09F, 0.51F, 0.7F, 0.17F),
                PartPose.offsetAndRotation(0F, 0F, -3.14F, 0.7F, 0F, 0F));
        p_weapon.addOrReplaceChild("d163", CubeListBuilder.create()
                        .texOffs(105, 74).mirror(false).addBox(-0.25F, -0.35F, -0.09F, 0.51F, 0.7F, 0.17F),
                PartPose.offsetAndRotation(0F, 0F, -5.06F, 0.7F, 0F, 0F));
        p_weapon.addOrReplaceChild("d164", CubeListBuilder.create()
                        .texOffs(110, 74).mirror(false).addBox(-0.25F, -0.35F, -0.09F, 0.51F, 0.7F, 0.17F),
                PartPose.offsetAndRotation(0F, 0F, -6.98F, 0.7F, 0F, 0F));
        p_weapon.addOrReplaceChild("d165", CubeListBuilder.create()
                        .texOffs(115, 74).mirror(false).addBox(-0.25F, -0.35F, -0.09F, 0.51F, 0.7F, 0.17F),
                PartPose.offsetAndRotation(0F, 0F, -8.9F, 0.7F, 0F, 0F));
        p_weapon.addOrReplaceChild("weapon_tip", CubeListBuilder.create()
                        .texOffs(7, 64).mirror(false).addBox(-0.15F, -0.37F, -1.05F, 0.3F, 0.73F, 1.22F)
                        .texOffs(120, 74).mirror(false).addBox(-0.11F, -0.19F, -1.75F, 0.23F, 0.38F, 0.87F),
                PartPose.offsetAndRotation(0F, 0F, -11.34F, 0F, 0F, 0F));
        PartDefinition p_right_mantle = p_right_arm.addOrReplaceChild("right_mantle", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-0.17F, -1.13F, 0F, 0F, 0F, -0.15F));
        PartDefinition p_d166 = p_right_mantle.addOrReplaceChild("d166", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.35F, -1.57F, 0F, 0F, 0F));
        p_d166.addOrReplaceChild("d167", CubeListBuilder.create()
                        .texOffs(25, 55).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(14, 64).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(125, 74).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d166.addOrReplaceChild("d168", CubeListBuilder.create()
                        .texOffs(32, 55).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(21, 64).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(132, 74).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d169 = p_right_mantle.addOrReplaceChild("d169", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -0.35F, 1.57F, 0F, 3.142F, 0F));
        p_d169.addOrReplaceChild("d170", CubeListBuilder.create()
                        .texOffs(39, 55).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(28, 64).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(139, 74).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.74F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d169.addOrReplaceChild("d171", CubeListBuilder.create()
                        .texOffs(46, 55).mirror(false).addBox(-0.82F, 0F, -0.2F, 1.63F, 2.32F, 0.39F)
                        .texOffs(35, 64).mirror(false).addBox(-0.82F, 2.25F, -0.26F, 1.63F, 1.06F, 0.51F)
                        .texOffs(146, 74).mirror(false).addBox(-0.84F, 2.79F, -0.33F, 1.68F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.74F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d172 = p_right_mantle.addOrReplaceChild("d172", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.48F, -0.35F, 0F, 0F, 1.571F, 0F));
        p_d172.addOrReplaceChild("d173", CubeListBuilder.create()
                        .texOffs(53, 55).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(42, 64).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(153, 74).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.79F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d172.addOrReplaceChild("d174", CubeListBuilder.create()
                        .texOffs(60, 55).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(49, 64).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(160, 74).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.79F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d175 = p_right_mantle.addOrReplaceChild("d175", CubeListBuilder.create(),
                PartPose.offsetAndRotation(1.48F, -0.35F, 0F, 0F, -1.571F, 0F));
        p_d175.addOrReplaceChild("d176", CubeListBuilder.create()
                        .texOffs(67, 55).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(56, 64).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(167, 74).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(-0.79F, 0F, -0.15F, -0.12F, 0F, 0F));
        p_d175.addOrReplaceChild("d177", CubeListBuilder.create()
                        .texOffs(74, 55).mirror(false).addBox(-0.86F, 0F, -0.2F, 1.73F, 2.32F, 0.39F)
                        .texOffs(63, 64).mirror(false).addBox(-0.86F, 2.25F, -0.26F, 1.73F, 1.06F, 0.51F)
                        .texOffs(174, 74).mirror(false).addBox(-0.89F, 2.79F, -0.33F, 1.78F, 0.52F, 0.65F),
                PartPose.offsetAndRotation(0.79F, 0F, 0.15F, -0.12F, 0F, 0F));
        PartDefinition p_d178 = p_right_mantle.addOrReplaceChild("d178", CubeListBuilder.create()
                        .texOffs(81, 55).mirror().addBox(-1.19F, -0.96F, -1.39F, 2.39F, 0.61F, 2.79F),
                PartPose.offsetAndRotation(0F, -0.09F, 0F, 0F, 0F, -0.12F));
        p_d178.addOrReplaceChild("d179", CubeListBuilder.create()
                        .texOffs(190, 33).mirror().addBox(-1.57F, -0.48F, -1.66F, 3.14F, 0.87F, 3.32F)
                        .texOffs(207, 33).mirror().addBox(-1.73F, 0.33F, -1.79F, 3.4F, 0.35F, 3.58F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.05F));
        p_d178.addOrReplaceChild("d180", CubeListBuilder.create()
                        .texOffs(224, 33).mirror().addBox(-1.48F, -0.48F, -1.57F, 2.95F, 0.87F, 3.15F)
                        .texOffs(239, 33).mirror().addBox(-1.63F, 0.33F, -1.71F, 3.21F, 0.35F, 3.41F),
                PartPose.offsetAndRotation(-0.31F, 0.63F, 0F, 0F, 0F, -0.07F));
        p_chest.addOrReplaceChild("d181", CubeListBuilder.create()
                        .texOffs(94, 55).mirror(false).addBox(-1.05F, -2.44F, -0.22F, 2.09F, 2.79F, 0.44F)
                        .texOffs(181, 74).mirror(false).addBox(-1.05F, -2.53F, -0.28F, 2.09F, 0.22F, 0.56F),
                PartPose.offsetAndRotation(1.49F, -5.24F, -1.47F, 0.117F, -0.75F, 0F));
        p_chest.addOrReplaceChild("d182", CubeListBuilder.create()
                        .texOffs(103, 55).mirror(false).addBox(-1.05F, -2.44F, -0.22F, 2.09F, 2.79F, 0.44F)
                        .texOffs(190, 74).mirror(false).addBox(-1.05F, -2.53F, -0.28F, 2.09F, 0.22F, 0.56F),
                PartPose.offsetAndRotation(2.18F, -5.24F, -0.05F, 0.004F, -1.547F, 0F));
        p_chest.addOrReplaceChild("d183", CubeListBuilder.create()
                        .texOffs(112, 55).mirror(false).addBox(-1.05F, -2.44F, -0.22F, 2.09F, 2.79F, 0.44F)
                        .texOffs(199, 74).mirror(false).addBox(-1.05F, -2.53F, -0.28F, 2.09F, 0.22F, 0.56F),
                PartPose.offsetAndRotation(1.56F, -5.24F, 1.4F, -0.112F, -2.344F, 0F));
        p_chest.addOrReplaceChild("d184", CubeListBuilder.create()
                        .texOffs(121, 55).mirror(false).addBox(-1.05F, -2.44F, -0.22F, 2.09F, 2.79F, 0.44F)
                        .texOffs(208, 74).mirror(false).addBox(-1.05F, -2.53F, -0.28F, 2.09F, 0.22F, 0.56F),
                PartPose.offsetAndRotation(0F, -5.24F, 2.01F, -0.16F, -3.142F, 0F));
        p_chest.addOrReplaceChild("d185", CubeListBuilder.create()
                        .texOffs(130, 55).mirror(false).addBox(-1.05F, -2.44F, -0.22F, 2.09F, 2.79F, 0.44F)
                        .texOffs(217, 74).mirror(false).addBox(-1.05F, -2.53F, -0.28F, 2.09F, 0.22F, 0.56F),
                PartPose.offsetAndRotation(-1.56F, -5.24F, 1.4F, -0.112F, -3.939F, 0F));
        p_chest.addOrReplaceChild("d186", CubeListBuilder.create()
                        .texOffs(139, 55).mirror(false).addBox(-1.05F, -2.44F, -0.22F, 2.09F, 2.79F, 0.44F)
                        .texOffs(226, 74).mirror(false).addBox(-1.05F, -2.53F, -0.28F, 2.09F, 0.22F, 0.56F),
                PartPose.offsetAndRotation(-2.18F, -5.24F, -0.05F, 0.004F, -4.736F, 0F));
        p_chest.addOrReplaceChild("d187", CubeListBuilder.create()
                        .texOffs(148, 55).mirror(false).addBox(-1.05F, -2.44F, -0.22F, 2.09F, 2.79F, 0.44F)
                        .texOffs(235, 74).mirror(false).addBox(-1.05F, -2.53F, -0.28F, 2.09F, 0.22F, 0.56F),
                PartPose.offsetAndRotation(-1.49F, -5.24F, -1.47F, 0.117F, -5.533F, 0F));
        p_chest.addOrReplaceChild("d188", CubeListBuilder.create()
                        .texOffs(244, 74).mirror(false).addBox(-0.48F, -0.09F, -0.09F, 0.96F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -4.54F, -2.88F, 0F, 0F, 0.6F));
        p_chest.addOrReplaceChild("d189", CubeListBuilder.create()
                        .texOffs(249, 74).mirror(false).addBox(-0.48F, -0.09F, -0.09F, 0.96F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -3.49F, -2.88F, 0F, 0F, -0.6F));
        p_chest.addOrReplaceChild("d190", CubeListBuilder.create()
                        .texOffs(0, 77).mirror(false).addBox(-0.48F, -0.09F, -0.09F, 0.96F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -2.44F, -2.88F, 0F, 0F, 0.6F));
        p_chest.addOrReplaceChild("d191", CubeListBuilder.create()
                        .texOffs(5, 77).mirror(false).addBox(-0.48F, -0.09F, -0.09F, 0.96F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -1.4F, -2.88F, 0F, 0F, -0.6F));
        p_chest.addOrReplaceChild("d192", CubeListBuilder.create()
                        .texOffs(10, 77).mirror(false).addBox(-0.48F, -0.09F, -0.09F, 0.96F, 0.17F, 0.26F),
                PartPose.offsetAndRotation(0F, -0.35F, -2.88F, 0F, 0F, 0.6F));
        PartDefinition p_cloak = p_chest.addOrReplaceChild("cloak", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -5.41F, 2.09F, 0.08F, 0F, 0F));
        PartDefinition p_d193 = p_cloak.addOrReplaceChild("d193", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d194", CubeListBuilder.create()
                        .texOffs(61, 20).mirror(false).addBox(-0.58F, 0F, -0.22F, 1.15F, 4.15F, 0.44F)
                        .texOffs(70, 64).mirror(false).addBox(-0.58F, 4.03F, -0.28F, 1.15F, 1.9F, 0.57F),
                PartPose.offsetAndRotation(-2.62F, 0F, -0.2F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d195", CubeListBuilder.create()
                        .texOffs(68, 20).mirror(false).addBox(-0.58F, 0F, -0.22F, 1.15F, 4.15F, 0.44F)
                        .texOffs(77, 64).mirror(false).addBox(-0.58F, 4.03F, -0.28F, 1.15F, 1.9F, 0.57F),
                PartPose.offsetAndRotation(-1.57F, 0F, 0.2F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d196", CubeListBuilder.create()
                        .texOffs(75, 20).mirror(false).addBox(-0.58F, 0F, -0.22F, 1.15F, 4.15F, 0.44F)
                        .texOffs(84, 64).mirror(false).addBox(-0.58F, 4.03F, -0.28F, 1.15F, 1.9F, 0.57F),
                PartPose.offsetAndRotation(-0.52F, 0F, -0.2F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d197", CubeListBuilder.create()
                        .texOffs(82, 20).mirror(false).addBox(-0.58F, 0F, -0.22F, 1.15F, 4.15F, 0.44F)
                        .texOffs(91, 64).mirror(false).addBox(-0.58F, 4.03F, -0.28F, 1.15F, 1.9F, 0.57F),
                PartPose.offsetAndRotation(0.52F, 0F, 0.2F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d198", CubeListBuilder.create()
                        .texOffs(89, 20).mirror(false).addBox(-0.58F, 0F, -0.22F, 1.15F, 4.15F, 0.44F)
                        .texOffs(98, 64).mirror(false).addBox(-0.58F, 4.03F, -0.28F, 1.15F, 1.9F, 0.57F),
                PartPose.offsetAndRotation(1.57F, 0F, -0.2F, 0F, 0F, 0F));
        p_d193.addOrReplaceChild("d199", CubeListBuilder.create()
                        .texOffs(96, 20).mirror(false).addBox(-0.58F, 0F, -0.22F, 1.15F, 4.15F, 0.44F)
                        .texOffs(105, 64).mirror(false).addBox(-0.58F, 4.03F, -0.28F, 1.15F, 1.9F, 0.57F),
                PartPose.offsetAndRotation(2.62F, 0F, 0.2F, 0F, 0F, 0F));
        PartDefinition p_cloak_2 = p_cloak.addOrReplaceChild("cloak_2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 5.41F, 0F, 0.05F, 0F, 0F));
        PartDefinition p_d200 = p_cloak_2.addOrReplaceChild("d200", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d200.addOrReplaceChild("d201", CubeListBuilder.create()
                        .texOffs(0, 39).mirror(false).addBox(-0.6F, 0F, -0.22F, 1.2F, 3.05F, 0.44F)
                        .texOffs(112, 64).mirror(false).addBox(-0.62F, 2.97F, -0.28F, 1.24F, 1.4F, 0.57F)
                        .texOffs(15, 77).mirror(false).addBox(-0.65F, 3.84F, -0.35F, 1.29F, 0.52F, 0.71F),
                PartPose.offsetAndRotation(-2.72F, 0F, -0.2F, 0F, 0F, 0.042F));
        p_d200.addOrReplaceChild("d202", CubeListBuilder.create()
                        .texOffs(7, 39).mirror(false).addBox(-0.6F, 0F, -0.22F, 1.2F, 3.05F, 0.44F)
                        .texOffs(119, 64).mirror(false).addBox(-0.62F, 2.97F, -0.28F, 1.24F, 1.4F, 0.57F)
                        .texOffs(22, 77).mirror(false).addBox(-0.65F, 3.84F, -0.35F, 1.29F, 0.52F, 0.71F),
                PartPose.offsetAndRotation(-1.63F, 0F, 0.2F, 0F, 0F, 0.025F));
        p_d200.addOrReplaceChild("d203", CubeListBuilder.create()
                        .texOffs(14, 39).mirror(false).addBox(-0.6F, 0F, -0.22F, 1.2F, 3.05F, 0.44F)
                        .texOffs(126, 64).mirror(false).addBox(-0.62F, 2.97F, -0.28F, 1.24F, 1.4F, 0.57F)
                        .texOffs(29, 77).mirror(false).addBox(-0.65F, 3.84F, -0.35F, 1.29F, 0.52F, 0.71F),
                PartPose.offsetAndRotation(-0.54F, 0F, -0.2F, 0F, 0F, 0.008F));
        p_d200.addOrReplaceChild("d204", CubeListBuilder.create()
                        .texOffs(21, 39).mirror(false).addBox(-0.6F, 0F, -0.22F, 1.2F, 3.05F, 0.44F)
                        .texOffs(133, 64).mirror(false).addBox(-0.62F, 2.97F, -0.28F, 1.24F, 1.4F, 0.57F)
                        .texOffs(36, 77).mirror(false).addBox(-0.65F, 3.84F, -0.35F, 1.29F, 0.52F, 0.71F),
                PartPose.offsetAndRotation(0.54F, 0F, 0.2F, 0F, 0F, -0.008F));
        p_d200.addOrReplaceChild("d205", CubeListBuilder.create()
                        .texOffs(28, 39).mirror(false).addBox(-0.6F, 0F, -0.22F, 1.2F, 3.05F, 0.44F)
                        .texOffs(140, 64).mirror(false).addBox(-0.62F, 2.97F, -0.28F, 1.24F, 1.4F, 0.57F)
                        .texOffs(43, 77).mirror(false).addBox(-0.65F, 3.84F, -0.35F, 1.29F, 0.52F, 0.71F),
                PartPose.offsetAndRotation(1.63F, 0F, -0.2F, 0F, 0F, -0.025F));
        p_d200.addOrReplaceChild("d206", CubeListBuilder.create()
                        .texOffs(35, 39).mirror(false).addBox(-0.6F, 0F, -0.22F, 1.2F, 3.05F, 0.44F)
                        .texOffs(147, 64).mirror(false).addBox(-0.62F, 2.97F, -0.28F, 1.24F, 1.4F, 0.57F)
                        .texOffs(50, 77).mirror(false).addBox(-0.65F, 3.84F, -0.35F, 1.29F, 0.52F, 0.71F),
                PartPose.offsetAndRotation(2.72F, 0F, 0.2F, 0F, 0F, -0.042F));
        p_hips.addOrReplaceChild("d207", CubeListBuilder.create()
                        .texOffs(154, 64).mirror(false).addBox(-0.7F, -0.7F, -0.35F, 1.4F, 1.22F, 0.7F),
                PartPose.offsetAndRotation(-2.27F, -0.26F, -2.18F, 0F, 0F, 0.5F));
        PartDefinition p_sash_tail = p_hips.addOrReplaceChild("sash_tail", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-2.27F, 0.17F, -2.27F, 0F, 0F, 0.12F));
        PartDefinition p_d208 = p_sash_tail.addOrReplaceChild("d208", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        p_d208.addOrReplaceChild("d209", CubeListBuilder.create()
                        .texOffs(103, 20).mirror(false).addBox(-0.43F, 0F, -0.15F, 0.86F, 4.28F, 0.31F)
                        .texOffs(161, 64).mirror(false).addBox(-0.43F, 4.15F, -0.2F, 0.86F, 1.95F, 0.4F)
                        .texOffs(57, 77).mirror(false).addBox(-0.46F, 5.58F, -0.27F, 0.92F, 0.52F, 0.54F),
                PartPose.offsetAndRotation(-0.39F, 0F, -0.15F, 0F, 0F, 0F));
        p_d208.addOrReplaceChild("d210", CubeListBuilder.create()
                        .texOffs(108, 20).mirror(false).addBox(-0.43F, 0F, -0.15F, 0.86F, 4.28F, 0.31F)
                        .texOffs(166, 64).mirror(false).addBox(-0.43F, 4.15F, -0.2F, 0.86F, 1.95F, 0.4F)
                        .texOffs(62, 77).mirror(false).addBox(-0.46F, 5.58F, -0.27F, 0.92F, 0.52F, 0.54F),
                PartPose.offsetAndRotation(0.39F, 0F, 0.15F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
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
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }
}
