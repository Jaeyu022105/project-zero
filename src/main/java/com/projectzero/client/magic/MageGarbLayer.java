package com.projectzero.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.client.ClientWornGear;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.magic.armor.MageArmorItem;
import com.projectzero.magic.armor.MageSet;
import com.projectzero.network.CastStatePacket;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeHooksClient;

/**
 * Mantle, cape and robe glow (MAGIC-COMBAT-PLAN §10h, §9). The mantle sits on the shoulders with one
 * glowing stitched ring per Mage Circle (Storm: copper rods that spark; Blight: mushrooms); the cape
 * hangs from the shoulders and sways with speed and lifts in the mana updraft. Trim and embroidery on
 * worn robe pieces glow, brighter with each charge tier and flashing on release (emissive pixels, no
 * bloom shader).
 */
public final class MageGarbLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ProjectZero.id("mage_garb"), "main");
    private static final ResourceLocation CLOTH = ProjectZero.id("textures/models/armor/mage_cloth.png");
    private static final ResourceLocation RING = ProjectZero.id("textures/models/armor/mage_ring.png");
    private final ModelPart mantle, rods, mushrooms, cape;
    private final ModelPart[] rings = new ModelPart[7];

    public MageGarbLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        mantle = root.getChild("mantle");
        rods = mantle.getChild("rods");
        mushrooms = mantle.getChild("mushrooms");
        for (int i = 0; i < rings.length; i++) rings[i] = mantle.getChild("ring" + i);
        cape = root.getChild("cape");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition mantle = root.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(64, 52)
                .addBox(-6F, -1.6F, -3F, 12, 3, 6, new CubeDeformation(0.35F)), PartPose.ZERO);
        mantle.addOrReplaceChild("rods", CubeListBuilder.create().texOffs(110, 32)
                .addBox(-6.2F, -6.4F, -0.5F, 1, 5, 1)
                .texOffs(110, 32).addBox(5.2F, -6.4F, -0.5F, 1, 5, 1), PartPose.ZERO);
        mantle.addOrReplaceChild("mushrooms", CubeListBuilder.create().texOffs(114, 32)
                .addBox(-5.6F, -3.4F, -1F, 2, 2, 2)
                .texOffs(114, 32).addBox(3.8F, -3.2F, 0.4F, 2, 2, 2), PartPose.ZERO);
        // One stitched ring per Circle across the back of the mantle.
        for (int i = 0; i < 7; i++) {
            mantle.addOrReplaceChild("ring" + i, CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-3.6F + i * 1.2F, -0.6F, 3.38F, 1, 1, 0), PartPose.ZERO);
        }
        root.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(100, 48)
                .addBox(-5F, 0F, 0F, 10, 14, 1), PartPose.offset(0F, 0.4F, 2.7F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partial, float age, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        PlayerModel<AbstractClientPlayer> parent = getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0F);
        float glow = glow(player);
        renderRobeGlow(pose, buffers, player, parent, partial, glow);

        ClientWornGear.Garb garb = ClientWornGear.garb(player.getId());
        boolean armored = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        float out = armored && !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof MageArmorItem) ? 0.06F : 0.02F;
        if (garb.mantleSet() >= 0) {
            MageSet set = MageSet.byId(garb.mantleSet());
            pose.pushPose();
            parent.body.translateAndRotate(pose);
            rods.visible = set == MageSet.STORM;
            mushrooms.visible = set == MageSet.BLIGHT;
            for (ModelPart r : rings) r.visible = false;
            mantle.render(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(CLOTH)), light, overlay, 0xFF000000 | garb.mantleColor());
            mantle.render(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(trim(set))), light, overlay);
            // Circle rings glow; the mantle trim glows with the cast.
            for (int i = 0; i < rings.length; i++) rings[i].visible = i < garb.circle();
            boolean any = garb.circle() > 0;
            rods.visible = mushrooms.visible = false;
            if (any) {
                mantle.skipDraw = true;
                mantle.render(pose, buffers.getBuffer(RenderType.eyes(RING)), 0xF000F0, overlay, 0xFF000000 | set.trim);
                mantle.skipDraw = false;
            }
            for (ModelPart r : rings) r.visible = false;
            pose.popPose();
        }
        if (garb.cloakSet() >= 0) {
            MageSet set = MageSet.byId(garb.cloakSet());
            pose.pushPose();
            parent.body.translateAndRotate(pose);
            pose.translate(0F, 0F, out);
            Vec3 v = player.getDeltaMovement();
            float yaw = Mth.lerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
            double back = v.x * Mth.sin(yaw) - v.z * Mth.cos(yaw);   // moving forward = positive
            double side = v.x * Mth.cos(yaw) + v.z * Mth.sin(yaw);
            float speed = (float) Mth.clamp(back * 6.0, -0.2, 1.2);
            float sway = Mth.sin((player.tickCount + partial) * 0.12F) * 0.03F;
            float lift = MageRobeClient.updraft(player) * 0.25F;
            cape.xRot = 0.08F + Math.max(0F, speed) * 0.9F + sway + lift + (player.isCrouching() ? 0.35F : 0F);
            cape.zRot = (float) Mth.clamp(side * 2.0, -0.25, 0.25);
            cape.render(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(CLOTH)), light, overlay, 0xFF000000 | garb.cloakColor());
            cape.render(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(trim(set))), light, overlay);
            if (glow > 0.05F) cape.render(pose, buffers.getBuffer(RenderType.eyes(glowTex(set))), 0xF000F0, overlay, grey(glow));
            pose.popPose();
        }
    }

    /** Robe embroidery glow: brighter with each charge tier, a flash on release. */
    private void renderRobeGlow(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player,
                                PlayerModel<AbstractClientPlayer> parent, float partial, float glow) {
        if (glow < 0.05F || !MageRobeClient.wearsRobes(player)) return;
        MageRobeModel m = MageRobeClient.model();
        for (EquipmentSlot slot : MageArmor.CORE) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof MageArmorItem)) continue;
            ForgeHooksClient.copyModelProperties(parent, m);
            copyLower(parent.rightArm, m.rightArm);
            copyLower(parent.leftArm, m.leftArm);
            copyLower(parent.rightLeg, m.rightLeg);
            copyLower(parent.leftLeg, m.leftLeg);
            m.showFor(slot);
            m.prepare(slot, stack);
            m.swingSkirt(player, MageRobeClient.updraft(player), partial);
            m.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glowTex(MageArmor.set(stack)))), 0xF000F0,
                    LivingEntityRenderer.getOverlayCoords(player, 0F), grey(glow));
        }
    }

    private static void copyLower(ModelPart from, ModelPart to) {
        try {
            MageRobeModel.lower(to).xRot = from.getChild("lower").xRot;
        } catch (java.util.NoSuchElementException e) {
            MageRobeModel.lower(to).xRot = 0F;
        }
    }

    /** 0.3 at rest for school robes, up to 1 at full charge, 1 for a moment on release. */
    private static float glow(AbstractClientPlayer player) {
        ClientCastCache.Cast c = ClientCastCache.get(player.getId());
        float base = 0.3F;
        if (c == null) return base;
        if (c.ending()) return c.endPhase == CastStatePacket.PHASE_RELEASE ? Math.max(base, 1F - c.endAge / 8F) : base;
        if (c.phase == CastStatePacket.PHASE_CHARGING && c.maxTier > 0) return base + 0.7F * Math.min(1F, (c.tier + 0.5F) / (c.maxTier + 0.5F));
        if (c.phase == CastStatePacket.PHASE_OPENING || c.phase == CastStatePacket.PHASE_CHANNEL) return 0.6F;
        return base;
    }

    private static int grey(float k) {
        int g = (int) (Mth.clamp(k, 0F, 1F) * 255);
        return 0xFF000000 | g << 16 | g << 8 | g;
    }

    private static ResourceLocation trim(MageSet set) {
        return ProjectZero.id("textures/models/armor/mage_trim_" + set.id() + ".png");
    }

    private static ResourceLocation glowTex(MageSet set) {
        return ProjectZero.id("textures/models/armor/mage_glow_" + set.id() + ".png");
    }
}
