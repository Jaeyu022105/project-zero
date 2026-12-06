package com.projectzero.client.magic;

import com.projectzero.ProjectZero;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.magic.armor.MageSet;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Our own 3D mage robe (MAGIC-COMBAT-PLAN §10h) on a 128x64 sheet: a brimmed hat with a drooping
 * three-step cone (or a hood with a back drape), a robe top with a collar and wide cuffs, a skirt of
 * four hanging panels hinged at the hips (never at the knees, so they don't clip), and soft boots.
 * Sleeves and boots are split at the elbow and knee like the jointed player. Small school details:
 * Arcane crystal pin, Hex veil, Frost icicle fringe, Sun sunburst clasp, Soul belt lantern,
 * Geomancy stone pauldron.
 */
public class MageRobeModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("mage_robe"), "main");

    private final ModelPart brim, cone, pin, veil, hood, drape, icicles;
    private final ModelPart collar, clasp, lantern, pauldron, rightCuff, leftCuff;
    private final ModelPart skirtFront, skirtBack, skirtLeft, skirtRight;

    public MageRobeModel(ModelPart root) {
        super(root);
        brim = head.getChild("brim");
        cone = head.getChild("cone");
        pin = head.getChild("pin");
        veil = head.getChild("veil");
        hood = head.getChild("hood");
        drape = hood.getChild("drape");
        icicles = hood.getChild("icicles");
        collar = body.getChild("collar");
        clasp = body.getChild("clasp");
        lantern = body.getChild("lantern");
        pauldron = leftArm.getChild("pauldron");
        rightCuff = lower(rightArm).getChild("cuff");
        leftCuff = lower(leftArm).getChild("cuff");
        skirtFront = body.getChild("skirt_front");
        skirtBack = body.getChild("skirt_back");
        skirtLeft = body.getChild("skirt_left");
        skirtRight = body.getChild("skirt_right");
    }

    public static LayerDefinition create() {
        CubeDeformation robe = new CubeDeformation(0.6F);
        MeshDefinition mesh = HumanoidModel.createMesh(robe, 0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4F, -8F, -4F, 8, 8, 8, robe), PartPose.ZERO);
        // Hat: a wide brim, then a cone of three shrinking steps that leans back and droops.
        head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(64, 0)
                .addBox(-6F, -9F, -6F, 12, 1, 12), PartPose.ZERO);
        PartDefinition c1 = head.addOrReplaceChild("cone", CubeListBuilder.create().texOffs(64, 14)
                .addBox(-3.5F, -3F, -3.5F, 7, 3, 7), PartPose.offsetAndRotation(0F, -9F, 0F, -0.08F, 0F, 0F));
        PartDefinition c2 = c1.addOrReplaceChild("cone2", CubeListBuilder.create().texOffs(92, 14)
                .addBox(-2.5F, -3F, -2.5F, 5, 3, 5), PartPose.offsetAndRotation(0F, -3F, 0.3F, -0.18F, 0F, 0F));
        PartDefinition c3 = c2.addOrReplaceChild("cone3", CubeListBuilder.create().texOffs(112, 14)
                .addBox(-1.5F, -3F, -1.5F, 3, 3, 3), PartPose.offsetAndRotation(0F, -3F, 0.3F, -0.3F, 0F, 0F));
        c3.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(112, 0)
                .addBox(-1F, -2F, -1F, 2, 2, 2), PartPose.offsetAndRotation(0F, -3F, 0.2F, -0.5F, 0F, 0F));
        head.addOrReplaceChild("pin", CubeListBuilder.create().texOffs(98, 32)
                .addBox(2.5F, -11F, -6.4F, 1, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("veil", CubeListBuilder.create().texOffs(84, 44)
                .addBox(-4F, -4.2F, -4.75F, 8, 4, 0), PartPose.ZERO);
        // Hood: a shell over the head with a drape down the back and (Frost) an icicle fringe.
        PartDefinition hood = head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-4F, -8F, -4F, 8, 8, 8, new CubeDeformation(0.85F)), PartPose.ZERO);
        hood.addOrReplaceChild("drape", CubeListBuilder.create().texOffs(32, 32)
                .addBox(-4F, -2F, 4.4F, 8, 6, 1), PartPose.ZERO);
        hood.addOrReplaceChild("icicles", CubeListBuilder.create().texOffs(106, 44)
                .addBox(-4F, -8.4F, -4.95F, 8, 2, 0), PartPose.ZERO);

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-4F, 0F, -2F, 8, 12, 4, robe), PartPose.ZERO);
        body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(50, 32)
                .addBox(-4.5F, -1.2F, -2.5F, 9, 2, 5, new CubeDeformation(0.3F)), PartPose.ZERO);
        body.addOrReplaceChild("clasp", CubeListBuilder.create().texOffs(100, 44)
                .addBox(-1.5F, 1F, -2.75F, 3, 3, 0), PartPose.ZERO);
        body.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(102, 32)
                .addBox(3.6F, 9.5F, -2.2F, 2, 3, 2), PartPose.ZERO);
        // Skirt: four panels hinged at the hips (y 12), each its own part so they swing apart.
        body.addOrReplaceChild("skirt_front", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-4.5F, 0F, -0.5F, 9, 11, 1), PartPose.offset(0F, 11.5F, -2.7F));
        body.addOrReplaceChild("skirt_back", CubeListBuilder.create().texOffs(20, 48)
                .addBox(-4.5F, 0F, -0.5F, 9, 11, 1), PartPose.offset(0F, 11.5F, 2.7F));
        body.addOrReplaceChild("skirt_left", CubeListBuilder.create().texOffs(40, 48)
                .addBox(-0.5F, 0F, -2.5F, 1, 11, 5), PartPose.offset(4.7F, 11.5F, 0F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create().texOffs(52, 48).mirror()
                .addBox(-0.5F, 0F, -2.5F, 1, 11, 5), PartPose.offset(-4.7F, 11.5F, 0F));

        arm(root, "right_arm", -3F, false, -5F, robe);
        arm(root, "left_arm", -1F, true, 5F, robe);
        root.getChild("left_arm").addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(64, 44)
                .addBox(-1F, -3.6F, -2.5F, 5, 3, 5, new CubeDeformation(0.2F)), PartPose.ZERO);
        CubeDeformation boot = new CubeDeformation(0.45F);
        leg(root, "right_leg", false, -1.9F, boot);
        leg(root, "left_leg", true, 1.9F, boot);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Jointed sleeve (upper + "lower" forearm with a wide cuff), same split as the jointed player. */
    private static void arm(PartDefinition root, String name, float x0, boolean mirror, float px, CubeDeformation def) {
        PartDefinition upper = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(40, 16).mirror(mirror)
                .addBox(x0, -2F, -2F, 4, 6, 4, def), PartPose.offset(px, 2F, 0F));
        PartDefinition lower = upper.addOrReplaceChild("lower", CubeListBuilder.create().texOffs(40, 21).mirror(mirror)
                .addBox(-2F, -1F, -2F, 4, 7, 4, def), PartPose.offset(x0 + 2F, 4F, 0F));
        lower.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(78, 32).mirror(mirror)
                .addBox(-2.5F, 2.5F, -2.5F, 5, 4, 5, new CubeDeformation(0.35F)), PartPose.ZERO);
    }

    private static void leg(PartDefinition root, String name, boolean mirror, float px, CubeDeformation def) {
        PartDefinition upper = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 16).mirror(mirror)
                .addBox(-2F, 0F, -2F, 4, 6, 4, def), PartPose.offset(px, 12F, 0F));
        upper.addOrReplaceChild("lower", CubeListBuilder.create().texOffs(0, 21).mirror(mirror)
                .addBox(-2F, -1F, -2F, 4, 7, 4, def), PartPose.offset(0F, 6F, 0F));
    }

    static ModelPart lower(ModelPart limb) {
        return limb.getChild("lower");
    }

    /** Like the vanilla armor layer: only the parts a piece in {@code slot} covers. */
    public void showFor(EquipmentSlot slot) {
        setAllVisible(false);
        switch (slot) {
            case HEAD -> head.visible = true;
            case CHEST -> body.visible = rightArm.visible = leftArm.visible = true;
            case LEGS -> body.visible = rightLeg.visible = leftLeg.visible = true;
            case FEET -> rightLeg.visible = leftLeg.visible = true;
            default -> {}
        }
    }

    /**
     * Shows only what {@code slot}'s piece draws. Called before every piece is rendered: the same
     * model serves all four slots.
     */
    public void prepare(EquipmentSlot slot, ItemStack stack) {
        MageSet set = MageArmor.set(stack);
        boolean hoodOn = MageArmor.hood(stack);
        hat.visible = false;
        head.skipDraw = true;
        brim.visible = cone.visible = slot == EquipmentSlot.HEAD && !hoodOn;
        hood.visible = slot == EquipmentSlot.HEAD && hoodOn;
        icicles.visible = hood.visible && set == MageSet.FROST;
        pin.visible = brim.visible && set == MageSet.ARCANE;
        veil.visible = slot == EquipmentSlot.HEAD && set == MageSet.HEX;

        boolean top = slot == EquipmentSlot.CHEST, skirt = slot == EquipmentSlot.LEGS;
        body.skipDraw = !top;
        collar.visible = top;
        clasp.visible = top && set == MageSet.SUN;
        lantern.visible = top && set == MageSet.SOUL;
        pauldron.visible = top && (set == MageSet.GEOMANCY || MageArmor.battlemage(stack));
        rightCuff.visible = leftCuff.visible = top;
        skirtFront.visible = skirtBack.visible = skirtLeft.visible = skirtRight.visible = skirt;
        // Boots draw the legs; the skirt replaces trousers entirely.
        boolean boots = slot == EquipmentSlot.FEET;
        rightLeg.skipDraw = leftLeg.skipDraw = !boots;
        lower(rightLeg).skipDraw = lower(leftLeg).skipDraw = !boots;
    }

    /**
     * Skirt panels follow the legs and flare: the front lifts with the leading leg, the back with the
     * trailing one, the sides with the stride; charging a spell lifts them in the mana updraft.
     */
    public void swingSkirt(LivingEntity entity, float updraft, float partial) {
        float r = rightLeg.xRot, l = leftLeg.xRot;
        float forward = Math.min(0F, Math.min(r, l)), back = Math.max(0F, Math.max(r, l));
        float time = entity.tickCount + partial;
        float flutter = Mth.sin(time * 0.35F) * 0.04F * updraft;
        skirtFront.xRot = forward * 0.9F - 0.05F - updraft * 0.25F + flutter;
        skirtBack.xRot = back * 0.9F + 0.05F + updraft * 0.25F - flutter;
        float stride = Math.abs(r - l) * 0.25F;
        skirtLeft.zRot = -0.06F - stride - updraft * 0.25F - flutter;
        skirtRight.zRot = 0.06F + stride + updraft * 0.25F + flutter;
        if (crouching) {
            skirtFront.xRot -= 0.35F;
            skirtBack.xRot += 0.15F;
        }
        // The hat tip bounces a little with the walk.
        cone.xRot = -0.08F - Math.abs(Mth.sin(entity.walkAnimation.position(partial) * 0.6662F))
                * entity.walkAnimation.speed(partial) * 0.12F;
    }
}
