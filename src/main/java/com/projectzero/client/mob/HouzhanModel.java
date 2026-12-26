package com.projectzero.client.mob;

import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Houzhan, the Cloudstep Ape (DESIGN-DOCUMENT §22c, §23e): a tall lean ape about 2.75 blocks high, built in
 * {@code tools/mobs/houzhan.py}. Edit the geometry in Python, re-run it, and it rewrites the block between
 * the GENERATED markers and the texture. Poses live in {@link HouzhanPoses}, one method per attack.
 *
 * <p>Secondary motion: the tail, mane and cheek fur lag behind turns and bounce on landings
 * ({@link SecondaryMotion}). The staff's outer segments slide out for the Reaching Thrust and the
 * Pillar Slam. The same model, generic over the entity, draws his Mist Doubles.
 */
public class HouzhanModel<T extends LivingEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("houzhan"), "main");

    /** Rest lean of the torso (tools/mobs/houzhan.py TORSO_LEAN). */
    static final float TORSO_LEAN = 0.62F;
    /** Rest offsets of the telescoping staff segments along the shaft. */
    static final float STAFF_HEAD_REST = -9.0F;
    static final float STAFF_TAIL_REST = 9.0F;

    final ModelPart root;
    final ModelPart hips, torso, chest, neck, head, jaw;
    final ModelPart leftThigh, rightThigh, leftShin, rightShin, leftFoot, rightFoot;
    final ModelPart leftArm, rightArm, leftForearm, rightForearm, leftHand, rightHand;
    final ModelPart staff, staffHead, staffTail;
    final ModelPart[] tail = new ModelPart[6];
    final ModelPart[] mane = new ModelPart[4];
    final ModelPart leftCheek, rightCheek, leftRuff, rightRuff;

    public HouzhanModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        chest = torso.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        leftCheek = head.getChild("left_cheek_fur");
        rightCheek = head.getChild("right_cheek_fur");
        leftRuff = chest.getChild("left_ruff");
        rightRuff = chest.getChild("right_ruff");
        leftThigh = hips.getChild("left_thigh");
        rightThigh = hips.getChild("right_thigh");
        leftShin = leftThigh.getChild("left_shin");
        rightShin = rightThigh.getChild("right_shin");
        leftFoot = leftShin.getChild("left_foot");
        rightFoot = rightShin.getChild("right_foot");
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightForearm = rightArm.getChild("right_forearm");
        leftHand = leftForearm.getChild("left_hand");
        rightHand = rightForearm.getChild("right_hand");
        staff = rightHand.getChild("staff");
        staffHead = staff.getChild("staff_head");
        staffTail = staff.getChild("staff_tail");
        ModelPart seg = hips;
        for (int i = 0; i < tail.length; i++) {
            seg = seg.getChild("tail" + (i + 1));
            tail[i] = seg;
        }
        for (int i = 0; i < mane.length; i++) {
            mane[i] = chest.getChild("mane_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        // GENERATED-START (tools/mobs/houzhan.py)
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(50, 25).mirror(false).addBox(-5F, -4F, -3.5F, 10F, 7F, 7F)
                        .texOffs(222, 53).mirror(false).addBox(-4F, 2F, -3F, 8F, 2F, 6F),
                PartPose.offsetAndRotation(0F, 7F, 2F, 0F, 0F, 0F));
        p_hips.addOrReplaceChild("hip_tuft", CubeListBuilder.create()
                        .texOffs(77, 80).mirror(false).addBox(-4F, -1F, 0F, 8F, 3F, 2F),
                PartPose.offsetAndRotation(0F, -2.5F, 3.5F, 0.5F, 0F, 0F));
        PartDefinition p_left_thigh = p_hips.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(0, 25).mirror(false).addBox(-2.6F, -1F, -2.6F, 5.2F, 9F, 5.2F)
                        .texOffs(98, 80).mirror(false).addBox(-2.9F, 1F, -2.9F, 5.8F, 3F, 2F),
                PartPose.offsetAndRotation(3.6F, 1.5F, 0F, -0.55F, 0F, -0.12F));
        PartDefinition p_left_shin = p_left_thigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(85, 25).mirror(false).addBox(-2.2F, 0F, -2.2F, 4.4F, 8.5F, 4.4F)
                        .texOffs(162, 72).mirror(false).addBox(-2.6F, 1F, -2.8F, 5.2F, 4F, 1.6F)
                        .texOffs(0, 63).mirror(false).addBox(-2.5F, 5.5F, -2.5F, 5F, 2.5F, 5F),
                PartPose.offsetAndRotation(0F, 7.6F, 0.2F, 1.05F, 0F, 0F));
        PartDefinition p_left_foot = p_left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(169, 25).mirror(false).addBox(-2.4F, 0F, -6.4F, 4.8F, 2.2F, 8F)
                        .texOffs(177, 87).mirror(false).addBox(-2.4F, -0.6F, 0F, 4.8F, 1.2F, 1.8F),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.5F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_0", CubeListBuilder.create()
                        .texOffs(115, 80).mirror(false).addBox(0F, -0.9F, -2.2F, 1.3F, 1.8F, 2.2F)
                        .texOffs(219, 93).mirror(false).addBox(0.15F, -1F, -2.6F, 1F, 1F, 0.6F),
                PartPose.offsetAndRotation(-2.2F, 1F, -6.4F, 0.15F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_1", CubeListBuilder.create()
                        .texOffs(126, 80).mirror(false).addBox(0F, -0.9F, -2.2F, 1.3F, 1.8F, 2.2F)
                        .texOffs(224, 93).mirror(false).addBox(0.15F, -1F, -2.6F, 1F, 1F, 0.6F),
                PartPose.offsetAndRotation(-0.75F, 1F, -6.4F, 0.15F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_toe_2", CubeListBuilder.create()
                        .texOffs(137, 80).mirror(false).addBox(0F, -0.9F, -2.2F, 1.3F, 1.8F, 2.2F)
                        .texOffs(229, 93).mirror(false).addBox(0.15F, -1F, -2.6F, 1F, 1F, 0.6F),
                PartPose.offsetAndRotation(0.7F, 1F, -6.4F, 0.15F, 0F, 0F));
        p_left_foot.addOrReplaceChild("left_big_toe", CubeListBuilder.create()
                        .texOffs(148, 80).mirror(false).addBox(-0.7F, -0.8F, -2.6F, 1.4F, 1.6F, 2.6F),
                PartPose.offsetAndRotation(2.4F, 0.9F, -3F, 0F, -0.8F, 0F));
        PartDefinition p_right_thigh = p_hips.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(25, 25).mirror().addBox(-2.6F, -1F, -2.6F, 5.2F, 9F, 5.2F)
                        .texOffs(159, 80).mirror().addBox(-2.9F, 1F, -2.9F, 5.8F, 3F, 2F),
                PartPose.offsetAndRotation(-3.6F, 1.5F, 0F, -0.55F, 0F, 0.12F));
        PartDefinition p_right_shin = p_right_thigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(106, 25).mirror().addBox(-2.2F, 0F, -2.2F, 4.4F, 8.5F, 4.4F)
                        .texOffs(179, 72).mirror().addBox(-2.6F, 1F, -2.8F, 5.2F, 4F, 1.6F)
                        .texOffs(21, 63).mirror().addBox(-2.5F, 5.5F, -2.5F, 5F, 2.5F, 5F),
                PartPose.offsetAndRotation(0F, 7.6F, 0.2F, 1.05F, 0F, 0F));
        PartDefinition p_right_foot = p_right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(196, 25).mirror().addBox(-2.4F, 0F, -6.4F, 4.8F, 2.2F, 8F)
                        .texOffs(192, 87).mirror().addBox(-2.4F, -0.6F, 0F, 4.8F, 1.2F, 1.8F),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.5F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_0", CubeListBuilder.create()
                        .texOffs(176, 80).mirror().addBox(0F, -0.9F, -2.2F, 1.3F, 1.8F, 2.2F)
                        .texOffs(234, 93).mirror().addBox(0.15F, -1F, -2.6F, 1F, 1F, 0.6F),
                PartPose.offsetAndRotation(0.9F, 1F, -6.4F, 0.15F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_1", CubeListBuilder.create()
                        .texOffs(187, 80).mirror().addBox(0F, -0.9F, -2.2F, 1.3F, 1.8F, 2.2F)
                        .texOffs(239, 93).mirror().addBox(0.15F, -1F, -2.6F, 1F, 1F, 0.6F),
                PartPose.offsetAndRotation(-0.55F, 1F, -6.4F, 0.15F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_toe_2", CubeListBuilder.create()
                        .texOffs(198, 80).mirror().addBox(0F, -0.9F, -2.2F, 1.3F, 1.8F, 2.2F)
                        .texOffs(244, 93).mirror().addBox(0.15F, -1F, -2.6F, 1F, 1F, 0.6F),
                PartPose.offsetAndRotation(-2F, 1F, -6.4F, 0.15F, 0F, 0F));
        p_right_foot.addOrReplaceChild("right_big_toe", CubeListBuilder.create()
                        .texOffs(209, 80).mirror().addBox(-0.7F, -0.8F, -2.6F, 1.4F, 1.6F, 2.6F),
                PartPose.offsetAndRotation(-2.4F, 0.9F, -3F, 0F, 0.8F, 0F));
        PartDefinition p_torso = p_hips.addOrReplaceChild("torso", CubeListBuilder.create()
                        .texOffs(169, 0).mirror(false).addBox(-5.2F, -8F, -3.8F, 10.4F, 8.5F, 7.6F)
                        .texOffs(42, 63).mirror(false).addBox(-4F, -7.5F, -4.3F, 8F, 7F, 1F),
                PartPose.offsetAndRotation(0F, -3F, 0F, 0.62F, 0F, 0F));
        PartDefinition p_chest = p_torso.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(18, 0).mirror(false).addBox(-7.5F, -11F, -5F, 15F, 11F, 10F)
                        .texOffs(77, 41).mirror(false).addBox(-5.5F, -10F, -5.6F, 11F, 8.5F, 1F)
                        .texOffs(102, 41).mirror(false).addBox(-6F, -13.5F, -2.5F, 12F, 3F, 7F),
                PartPose.offsetAndRotation(0F, -7.5F, 0F, 0F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_0", CubeListBuilder.create()
                        .texOffs(0, 72).mirror(false).addBox(-6.5F, 0F, -0.5F, 13F, 3.6F, 3F),
                PartPose.offsetAndRotation(0F, -13.5F, 4.4F, 0.18F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_1", CubeListBuilder.create()
                        .texOffs(33, 72).mirror(false).addBox(-7F, 0F, -0.5F, 14F, 3.6F, 2.6F),
                PartPose.offsetAndRotation(0F, -10.5F, 4.4F, 0.24F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_2", CubeListBuilder.create()
                        .texOffs(68, 72).mirror(false).addBox(-6.25F, 0F, -0.5F, 12.5F, 3.6F, 2.4F),
                PartPose.offsetAndRotation(0F, -7F, 4.4F, 0.3F, 0F, 0F));
        p_chest.addOrReplaceChild("mane_3", CubeListBuilder.create()
                        .texOffs(196, 72).mirror(false).addBox(-5.5F, 0F, -0.5F, 11F, 3.6F, 2F),
                PartPose.offsetAndRotation(0F, -3.5F, 4.4F, 0.36F, 0F, 0F));
        PartDefinition p_left_shoulder_rock = p_chest.addOrReplaceChild("left_shoulder_rock", CubeListBuilder.create()
                        .texOffs(223, 25).mirror(false).addBox(-3F, -2.4F, -3.2F, 6F, 3.2F, 6.4F),
                PartPose.offsetAndRotation(6.6F, -12.2F, -0.5F, 0.2F, 0F, 0.35F));
        p_left_shoulder_rock.addOrReplaceChild("left_shoulder_rock_b", CubeListBuilder.create()
                        .texOffs(61, 63).mirror(false).addBox(-2F, -2.2F, -2.2F, 4F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(0.8F, -2F, 0.6F, -0.3F, 0.4F, 0.25F));
        p_left_shoulder_rock.addOrReplaceChild("left_shoulder_rock_c", CubeListBuilder.create()
                        .texOffs(220, 80).mirror(false).addBox(-1.4F, -1.8F, -1.4F, 2.8F, 2F, 2.8F),
                PartPose.offsetAndRotation(-1F, -1.6F, -2.4F, 0.45F, 0F, -0.2F));
        p_chest.addOrReplaceChild("left_ruff", CubeListBuilder.create()
                        .texOffs(127, 25).mirror(false).addBox(-1.2F, -3F, -4F, 2F, 6F, 8F),
                PartPose.offsetAndRotation(7.4F, -6F, 0F, 0F, 0F, -0.25F));
        PartDefinition p_right_shoulder_rock = p_chest.addOrReplaceChild("right_shoulder_rock", CubeListBuilder.create()
                        .texOffs(0, 41).mirror().addBox(-3F, -2.4F, -3.2F, 6F, 3.2F, 6.4F),
                PartPose.offsetAndRotation(-6.6F, -12.2F, -0.5F, 0.2F, 0F, -0.35F));
        p_right_shoulder_rock.addOrReplaceChild("right_shoulder_rock_b", CubeListBuilder.create()
                        .texOffs(80, 63).mirror().addBox(-2F, -2.2F, -2.2F, 4F, 2.4F, 4.4F),
                PartPose.offsetAndRotation(-0.8F, -2F, 0.6F, -0.3F, -0.4F, -0.25F));
        p_right_shoulder_rock.addOrReplaceChild("right_shoulder_rock_c", CubeListBuilder.create()
                        .texOffs(233, 80).mirror().addBox(-1.4F, -1.8F, -1.4F, 2.8F, 2F, 2.8F),
                PartPose.offsetAndRotation(1F, -1.6F, -2.4F, 0.45F, 0F, 0.2F));
        p_chest.addOrReplaceChild("right_ruff", CubeListBuilder.create()
                        .texOffs(148, 25).mirror().addBox(-0.8F, -3F, -4F, 2F, 6F, 8F),
                PartPose.offsetAndRotation(-7.4F, -6F, 0F, 0F, 0F, 0.25F));
        PartDefinition p_neck = p_chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(213, 41).mirror(false).addBox(-3.5F, -3F, -3.5F, 7F, 4F, 5F),
                PartPose.offsetAndRotation(0F, -11F, -4F, -0.341F, 0F, 0F));
        PartDefinition p_head = p_neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(208, 0).mirror(false).addBox(-4.2F, -8.2F, -4.6F, 8.4F, 8F, 8.2F)
                        .texOffs(101, 72).mirror(false).addBox(-3.4F, -6.4F, -5.2F, 6.8F, 5.6F, 1F)
                        .texOffs(0, 87).mirror(false).addBox(-4.4F, -7.4F, -5.9F, 8.8F, 1.8F, 2.4F)
                        .texOffs(99, 63).mirror(false).addBox(-2.6F, -3.6F, -8F, 5.2F, 3.4F, 3.2F)
                        .texOffs(0, 98).mirror(false).addBox(-1.5F, -3.6F, -8.25F, 3F, 1F, 0.4F)
                        .texOffs(114, 93).mirror(false).addBox(-2.9F, -5.6F, -5.3F, 1.9F, 1.1F, 0.2F)
                        .texOffs(121, 93).mirror().addBox(1F, -5.6F, -5.3F, 1.9F, 1.1F, 0.2F)
                        .texOffs(0, 53).mirror(false).addBox(-4.8F, -9F, -2F, 9.6F, 2F, 6.5F),
                PartPose.offsetAndRotation(0F, -2.6F, -2.6F, -0.279F, 0F, 0F));
        p_head.addOrReplaceChild("blink0", CubeListBuilder.create()
                        .texOffs(128, 93).mirror(false).addBox(-1.09F, 0F, -0.24F, 2.18F, 1.38F, 0.48F),
                PartPose.offsetAndRotation(-1.95F, -5.74F, -5.2F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("blink1", CubeListBuilder.create()
                        .texOffs(137, 93).mirror(false).addBox(-1.09F, 0F, -0.24F, 2.18F, 1.38F, 0.48F),
                PartPose.offsetAndRotation(1.95F, -5.74F, -5.2F, 0F, 0F, 0F));
        p_head.addOrReplaceChild("left_cheek_fur", CubeListBuilder.create()
                        .texOffs(35, 53).mirror(false).addBox(-1F, -2.5F, -1F, 3F, 5F, 4F),
                PartPose.offsetAndRotation(4F, -3F, -3F, 0F, -0.35F, -0.3F));
        p_head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(223, 72).mirror(false).addBox(-0.5F, -1.4F, -1.2F, 1F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(4.3F, -5.4F, -0.6F, 0F, 0.3F, 0F));
        p_head.addOrReplaceChild("right_cheek_fur", CubeListBuilder.create()
                        .texOffs(50, 53).mirror().addBox(-2F, -2.5F, -1F, 3F, 5F, 4F),
                PartPose.offsetAndRotation(-4F, -3F, -3F, 0F, 0.35F, 0.3F));
        p_head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(232, 72).mirror().addBox(-0.5F, -1.4F, -1.2F, 1F, 2.6F, 2.4F),
                PartPose.offsetAndRotation(-4.3F, -5.4F, -0.6F, 0F, -0.3F, 0F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(118, 72).mirror(false).addBox(-2.4F, 0F, -4F, 4.8F, 1.8F, 4.2F)
                        .texOffs(139, 72).mirror(false).addBox(-3.2F, 0.8F, -2.6F, 6.4F, 2.2F, 3.8F)
                        .texOffs(9, 98).mirror(false).addBox(-2F, -0.5F, -3.8F, 0.8F, 0.6F, 0.6F)
                        .texOffs(14, 98).mirror().addBox(1.2F, -0.5F, -3.8F, 0.8F, 0.6F, 0.6F),
                PartPose.offsetAndRotation(0F, -0.6F, -4F, 0.05F, 0F, 0F));
        p_head.addOrReplaceChild("circlet", CubeListBuilder.create()
                        .texOffs(207, 87).mirror(false).addBox(-4.7F, -0.7F, -5.2F, 9.4F, 1.4F, 1.2F)
                        .texOffs(146, 93).mirror(false).addBox(-4.7F, -0.7F, 3.9F, 9.4F, 1.4F, 0.7F)
                        .texOffs(141, 41).mirror(false).addBox(-4.7F, -0.7F, -4F, 0.7F, 1.4F, 7.9F)
                        .texOffs(160, 41).mirror().addBox(4F, -0.7F, -4F, 0.7F, 1.4F, 7.9F)
                        .texOffs(232, 87).mirror(false).addBox(-0.9F, -1.5F, -5.6F, 1.8F, 2.2F, 0.8F),
                PartPose.offsetAndRotation(0F, -8F, -0.4F, 0.08F, 0F, 0F));
        PartDefinition p_left_arm = p_chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(69, 0).mirror(false).addBox(-2.8F, -1.5F, -2.7F, 5.4F, 13F, 5.4F)
                        .texOffs(179, 41).mirror(false).addBox(-3.1F, 2F, 1.2F, 6F, 8F, 2F),
                PartPose.offsetAndRotation(8F, -9.5F, -0.5F, -0.47F, 0F, -0.12F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                        .texOffs(119, 0).mirror(false).addBox(-2.6F, 0F, -2.6F, 5.2F, 12F, 5.2F)
                        .texOffs(27, 41).mirror(false).addBox(-3F, 2F, -3F, 6F, 5F, 6F)
                        .texOffs(65, 53).mirror(false).addBox(-3.2F, 4F, -3.2F, 6.4F, 1.2F, 6.4F)
                        .texOffs(120, 63).mirror(false).addBox(-3F, 7.5F, 1F, 6F, 4.5F, 2.4F),
                PartPose.offsetAndRotation(0F, 11F, 0F, -0.35F, 0F, 0F));
        p_left_forearm.addOrReplaceChild("left_bracer_spur", CubeListBuilder.create()
                        .texOffs(25, 87).mirror(false).addBox(-0.8F, -2.6F, -0.8F, 1.6F, 2.6F, 1.6F),
                PartPose.offsetAndRotation(2.6F, 3.2F, 1.2F, 0.3F, 0F, 0.5F));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                        .texOffs(94, 53).mirror(false).addBox(-2.4F, 0F, -2.6F, 4.8F, 3.6F, 5F),
                PartPose.offsetAndRotation(0F, 12F, 0F, 0.2F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_0", CubeListBuilder.create()
                        .texOffs(241, 72).mirror(false).addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(19, 98).mirror(false).addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(-1.8F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_1", CubeListBuilder.create()
                        .texOffs(0, 80).mirror(false).addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(24, 98).mirror(false).addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(-0.6F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_2", CubeListBuilder.create()
                        .texOffs(11, 80).mirror(false).addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(29, 98).mirror(false).addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(0.6F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_finger_3", CubeListBuilder.create()
                        .texOffs(22, 80).mirror(false).addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(34, 98).mirror(false).addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(1.8F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_left_hand.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                        .texOffs(34, 87).mirror(false).addBox(-0.6F, 0F, -0.6F, 1.2F, 2.8F, 1.2F),
                PartPose.offsetAndRotation(-2F, 1.6F, -2F, 0.5F, 0F, 0.6F));
        PartDefinition p_right_arm = p_chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(94, 0).mirror().addBox(-2.6F, -1.5F, -2.7F, 5.4F, 13F, 5.4F)
                        .texOffs(196, 41).mirror().addBox(-2.9F, 2F, 1.2F, 6F, 8F, 2F),
                PartPose.offsetAndRotation(-8F, -9.5F, -0.5F, -0.47F, 0F, 0.12F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                        .texOffs(144, 0).mirror().addBox(-2.4F, 0F, -2.6F, 5.2F, 12F, 5.2F)
                        .texOffs(52, 41).mirror().addBox(-2.8F, 2F, -3F, 6F, 5F, 6F)
                        .texOffs(115, 53).mirror().addBox(-3F, 4F, -3.2F, 6.4F, 1.2F, 6.4F)
                        .texOffs(139, 63).mirror().addBox(-2.8F, 7.5F, 1F, 6F, 4.5F, 2.4F),
                PartPose.offsetAndRotation(0.2F, 11F, 0F, -0.35F, 0F, 0F));
        p_right_forearm.addOrReplaceChild("right_bracer_spur", CubeListBuilder.create()
                        .texOffs(43, 87).mirror().addBox(-0.8F, -2.6F, -0.8F, 1.6F, 2.6F, 1.6F),
                PartPose.offsetAndRotation(-2.6F, 3.2F, 1.2F, 0.3F, 0F, -0.5F));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                        .texOffs(144, 53).mirror().addBox(-2.4F, 0F, -2.6F, 4.8F, 3.6F, 5F),
                PartPose.offsetAndRotation(0.2F, 12F, 0F, 0.2F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_0", CubeListBuilder.create()
                        .texOffs(33, 80).mirror().addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(39, 98).mirror().addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(-1.8F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_1", CubeListBuilder.create()
                        .texOffs(44, 80).mirror().addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(44, 98).mirror().addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(-0.6F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_2", CubeListBuilder.create()
                        .texOffs(55, 80).mirror().addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(49, 98).mirror().addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(0.6F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_finger_3", CubeListBuilder.create()
                        .texOffs(66, 80).mirror().addBox(-0.55F, 0F, -1.2F, 1.1F, 2.6F, 2.4F)
                        .texOffs(54, 98).mirror().addBox(-0.5F, 2.5F, -1.25F, 1F, 0.6F, 1F),
                PartPose.offsetAndRotation(1.8F, 3.4F, -1.4F, 0.7F, 0F, 0F));
        p_right_hand.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                        .texOffs(52, 87).mirror().addBox(-0.6F, 0F, -0.6F, 1.2F, 2.8F, 1.2F),
                PartPose.offsetAndRotation(2F, 1.6F, -2F, 0.5F, 0F, -0.6F));
        PartDefinition p_staff = p_right_hand.addOrReplaceChild("staff", CubeListBuilder.create()
                        .texOffs(61, 87).mirror(false).addBox(-1F, -10F, -1F, 2F, 2.6F, 2F)
                        .texOffs(239, 87).mirror(false).addBox(-1F, -7.4F, -1F, 2F, 1.2F, 2F)
                        .texOffs(248, 87).mirror(false).addBox(-1F, -6.2F, -1F, 2F, 1.8F, 2F)
                        .texOffs(70, 87).mirror(false).addBox(-1F, -4.4F, -1F, 2F, 3F, 2F)
                        .texOffs(169, 93).mirror(false).addBox(-1F, -1.4F, -1F, 2F, 1F, 2F)
                        .texOffs(79, 87).mirror(false).addBox(-1F, -0.4F, -1F, 2F, 2.6F, 2F)
                        .texOffs(0, 93).mirror(false).addBox(-1F, 2.2F, -1F, 2F, 1.2F, 2F)
                        .texOffs(9, 93).mirror(false).addBox(-1F, 3.4F, -1F, 2F, 1.8F, 2F)
                        .texOffs(88, 87).mirror(false).addBox(-1F, 5.2F, -1F, 2F, 3F, 2F)
                        .texOffs(178, 93).mirror(false).addBox(-1F, 8.2F, -1F, 2F, 1F, 2F)
                        .texOffs(187, 93).mirror(false).addBox(-1F, 9.2F, -1F, 2F, 0.8F, 2F)
                        .texOffs(18, 93).mirror(false).addBox(-1.15F, -6F, 0.6F, 0.5F, 2.4F, 0.6F)
                        .texOffs(23, 93).mirror(false).addBox(0.65F, -2F, -1.2F, 0.5F, 2.4F, 0.6F)
                        .texOffs(28, 93).mirror(false).addBox(-1.15F, 3F, -0.9F, 0.5F, 2.4F, 0.6F)
                        .texOffs(196, 93).mirror(false).addBox(0.65F, 6.8F, 0.4F, 0.5F, 2F, 0.6F),
                PartPose.offsetAndRotation(0F, 2.2F, 0F, 1.321F, 0F, 0F));
        p_staff.addOrReplaceChild("staff_head", CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-0.6F, 0F, -0.6F, 1.2F, 22F, 1.2F)
                        .texOffs(97, 87).mirror(false).addBox(-0.85F, -12F, -0.85F, 1.7F, 2.6F, 1.7F)
                        .texOffs(33, 93).mirror(false).addBox(-0.85F, -9.4F, -0.85F, 1.7F, 1.2F, 1.7F)
                        .texOffs(42, 93).mirror(false).addBox(-0.85F, -8.2F, -0.85F, 1.7F, 1.8F, 1.7F)
                        .texOffs(106, 87).mirror(false).addBox(-0.85F, -6.4F, -0.85F, 1.7F, 3F, 1.7F)
                        .texOffs(201, 93).mirror(false).addBox(-0.85F, -3.4F, -0.85F, 1.7F, 1F, 1.7F)
                        .texOffs(115, 87).mirror(false).addBox(-0.85F, -2.4F, -0.85F, 1.7F, 2.4F, 1.7F)
                        .texOffs(124, 87).mirror(false).addBox(-1.1F, -13F, -1.1F, 2.2F, 1.4F, 2.2F)
                        .texOffs(51, 93).mirror(false).addBox(-1.15F, -9F, -1.15F, 2.3F, 0.8F, 2.3F)
                        .texOffs(64, 93).mirror(false).addBox(0.7F, -7F, -0.4F, 0.45F, 2.6F, 0.8F),
                PartPose.offsetAndRotation(0F, -9F, 0F, 0F, 0.4F, 0F));
        p_staff.addOrReplaceChild("staff_tail", CubeListBuilder.create()
                        .texOffs(9, 0).mirror(false).addBox(-0.6F, -22F, -0.6F, 1.2F, 22F, 1.2F)
                        .texOffs(137, 87).mirror(false).addBox(-0.85F, 0F, -0.85F, 1.7F, 2.6F, 1.7F)
                        .texOffs(69, 93).mirror(false).addBox(-0.85F, 2.6F, -0.85F, 1.7F, 1.2F, 1.7F)
                        .texOffs(78, 93).mirror(false).addBox(-0.85F, 3.8F, -0.85F, 1.7F, 1.8F, 1.7F)
                        .texOffs(146, 87).mirror(false).addBox(-0.85F, 5.6F, -0.85F, 1.7F, 3F, 1.7F)
                        .texOffs(210, 93).mirror(false).addBox(-0.85F, 8.6F, -0.85F, 1.7F, 1F, 1.7F)
                        .texOffs(155, 87).mirror(false).addBox(-0.85F, 9.6F, -0.85F, 1.7F, 2.4F, 1.7F)
                        .texOffs(164, 87).mirror(false).addBox(-1.1F, 11.6F, -1.1F, 2.2F, 1.4F, 2.2F)
                        .texOffs(87, 93).mirror(false).addBox(-1.15F, 8F, -1.15F, 2.3F, 0.8F, 2.3F)
                        .texOffs(100, 93).mirror(false).addBox(-1.15F, 4F, -0.4F, 0.45F, 2.6F, 0.8F),
                PartPose.offsetAndRotation(0F, 9F, 0F, 0F, -0.4F, 0F));
        PartDefinition p_tail1 = p_hips.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(165, 53).mirror(false).addBox(-1.4F, -1.4F, 0F, 2.8F, 2.8F, 5.2F),
                PartPose.offsetAndRotation(0F, -1.5F, 3.4F, 0.75F, 0F, 0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(184, 53).mirror(false).addBox(-1.25F, -1.25F, 0F, 2.5F, 2.5F, 5.2F),
                PartPose.offsetAndRotation(0F, 0F, 5F, 0.15F, 0F, 0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(203, 53).mirror(false).addBox(-1.1F, -1.1F, 0F, 2.2F, 2.2F, 5.2F),
                PartPose.offsetAndRotation(0F, 0F, 5F, 0.05F, 0F, 0F));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(158, 63).mirror(false).addBox(-0.95F, -0.95F, 0F, 1.9F, 1.9F, 5.2F),
                PartPose.offsetAndRotation(0F, 0F, 5F, -0.15F, 0F, 0F));
        PartDefinition p_tail5 = p_tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                        .texOffs(175, 63).mirror(false).addBox(-0.8F, -0.8F, 0F, 1.6F, 1.6F, 5.2F),
                PartPose.offsetAndRotation(0F, 0F, 5F, -0.3F, 0F, 0F));
        PartDefinition p_tail6 = p_tail5.addOrReplaceChild("tail6", CubeListBuilder.create()
                        .texOffs(192, 63).mirror(false).addBox(-0.65F, -0.65F, 0F, 1.3F, 1.3F, 5.2F),
                PartPose.offsetAndRotation(0F, 0F, 5F, -0.35F, 0F, 0F));
        p_tail6.addOrReplaceChild("tail_tuft", CubeListBuilder.create()
                        .texOffs(209, 63).mirror(false).addBox(-1.6F, -1.6F, 0F, 3.2F, 3.2F, 4F)
                        .texOffs(105, 93).mirror(false).addBox(-1F, -1F, 4F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 4.6F, 0.15F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
        // GENERATED-END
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

        // ---- breathing and a heavy, rolling ape gait
        float breath = CreatureLife.breath(entity, ageInTicks);
        chest.xRot += breath * 0.025F;
        leftArm.zRot -= breath * 0.02F;
        rightArm.zRot += breath * 0.02F;

        float w = limbSwing * 0.55F;
        float stride = Mth.cos(w);
        hips.y += Math.abs(Mth.sin(w)) * -1.2F * amt;
        hips.yRot += stride * 0.08F * amt;
        torso.zRot += stride * 0.06F * amt;
        leftThigh.xRot += stride * 0.75F * amt;
        rightThigh.xRot -= stride * 0.75F * amt;
        leftShin.xRot += Math.max(0F, -Mth.sin(w)) * 0.7F * amt;
        rightShin.xRot += Math.max(0F, Mth.sin(w)) * 0.7F * amt;
        leftFoot.xRot -= stride * 0.25F * amt;
        rightFoot.xRot += stride * 0.25F * amt;
        leftArm.xRot -= stride * 0.6F * amt;
        rightArm.xRot += stride * 0.35F * amt;
        leftForearm.xRot -= Math.max(0F, stride) * 0.4F * amt;

        // ---- look: the neck takes part of the turn, the head the rest
        float yaw = netHeadYaw * Mth.DEG_TO_RAD;
        float pitch = headPitch * Mth.DEG_TO_RAD;
        neck.yRot += yaw * 0.4F;
        head.yRot += yaw * 0.5F;
        head.xRot += pitch * 0.7F;

        // ---- secondary motion: tail, mane and cheek fur trail the body
        SecondaryMotion.State st = SecondaryMotion.update(entity, ageInTicks, 0.09F, 0.84F);
        for (int i = 0; i < tail.length; i++) {
            float lag = 0.35F + i * 0.14F;
            tail[i].yRot += st.swing * lag + Mth.sin(ageInTicks * 0.09F - i * 0.6F) * 0.10F;
            tail[i].xRot += Mth.cos(ageInTicks * 0.07F - i * 0.5F) * 0.05F + st.sag * 0.12F * lag
                    + amt * 0.06F * i;   // the tail streams out behind him when he runs
        }
        for (int i = 0; i < mane.length; i++) {
            mane[i].xRot += st.sag * 0.25F + amt * 0.12F + Mth.sin(ageInTicks * 0.13F - i) * 0.02F;
            mane[i].zRot += st.swing * 0.15F;
        }
        leftCheek.yRot += st.swing * 0.3F;
        rightCheek.yRot += st.swing * 0.3F;
        leftRuff.zRot -= st.sag * 0.15F;
        rightRuff.zRot += st.sag * 0.15F;

        HouzhanPoses.apply(this, entity, ageInTicks);
        CreatureLife.animate(root, entity, ageInTicks, netHeadYaw, headPitch);
    }

    /** Slides the staff's outer segments out by {@code amount} pixels (0 = rest). */
    void extendStaff(float amount) {
        staffHead.y = STAFF_HEAD_REST - amount;
        staffTail.y = STAFF_TAIL_REST + amount * 0.4F;
    }
}
