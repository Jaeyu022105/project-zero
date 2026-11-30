package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import net.minecraft.client.model.PlayerModel;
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
import net.minecraft.world.entity.EquipmentSlot;

/** A backpack shell parented to the animated torso, so it follows body twist and lean. */
public final class BackpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation WIDE = new ModelLayerLocation(ProjectZero.id("backpack"), "wide");
    public static final ModelLayerLocation SLIM = new ModelLayerLocation(ProjectZero.id("backpack"), "slim");
    private static final ResourceLocation SATCHEL = ProjectZero.id("textures/entity/backpacks/leather_satchel.png");
    private static final ResourceLocation HUNTER = ProjectZero.id("textures/entity/backpacks/hunters_pack.png");
    private static final ResourceLocation RANK = ProjectZero.id("textures/entity/backpacks/rank_pack.png");
    private final ModelPart pack, bag, crystal;

    public BackpackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                         net.minecraft.client.model.geom.EntityModelSet models, boolean slim) {
        super(parent);
        ModelPart root = models.bakeLayer(slim ? SLIM : WIDE);
        pack = root.getChild("pack");
        bag = pack.getChild("bag");
        crystal = pack.getChild("crystal");
    }

    public static LayerDefinition create(boolean slim) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        float width = slim ? 7.5F : 9F;
        float x = -width / 2F;
        PartDefinition pack = root.addOrReplaceChild("pack", CubeListBuilder.create(), PartPose.offset(0F, 4F, 0F));
        pack.addOrReplaceChild("bag", CubeListBuilder.create()
                .texOffs(0, 0).addBox(x, -4.5F, 2.45F, width, 9F, 3.5F, CubeDeformation.NONE)
                .texOffs(32, 0).addBox(x, 3.5F, 2.2F, width, 1.2F, 1F, CubeDeformation.NONE), PartPose.ZERO);
        pack.addOrReplaceChild("strap_left", CubeListBuilder.create()
                .texOffs(24, 0).addBox(x + 0.45F, -6F, 2.15F, 1.1F, 9F, 1F, CubeDeformation.NONE), PartPose.ZERO);
        pack.addOrReplaceChild("strap_right", CubeListBuilder.create()
                .texOffs(24, 0).addBox(width / 2F - 1.55F, -6F, 2.15F, 1.1F, 9F, 1F, CubeDeformation.NONE), PartPose.ZERO);
        pack.addOrReplaceChild("bedroll", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-4F, -5.5F, 2.5F, 8F, 1.5F, 2F, CubeDeformation.NONE), PartPose.ZERO);
        pack.addOrReplaceChild("pelt", CubeListBuilder.create()
                .texOffs(40, 5).addBox(-4.5F, -4.5F, 5.5F, 9F, 9F, 0.6F, CubeDeformation.NONE), PartPose.ZERO);
        pack.addOrReplaceChild("crystal", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-1.5F, -1.2F, 5.4F, 3F, 2.4F, 0.8F, CubeDeformation.NONE), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        ClientWornGear.WornBackpack worn = ClientWornGear.backpack(player.getId());
        if (worn == null) return;
        ResourceLocation texture = texture(worn.itemId());
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0F);
        boolean armored = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();

        pose.pushPose();
        model.body.translateAndRotate(pose);
        // Positive Z is the player's back; shift outward to clear the chestplate's rear shell.
        pose.translate(0F, 0F, armored ? 0.055F : 0F);
        float walk = limbSwing * 2F;
        float amount = net.minecraft.util.Mth.clamp(limbSwingAmount, 0F, 1F);
        float turn = net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(player.getYRot() - player.yRotO), -30F, 30F);
        pack.xRot = (float) Math.sin(walk) * amount * 0.035F + BackpackMotion.landing(player.getId()) * -0.12F;
        pack.yRot = turn * 0.0007F;
        pack.zRot = (float) Math.sin(walk * 0.5F) * amount * 0.025F + turn * 0.0005F;
        pack.translateAndRotate(pose);
        bag.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
        boolean satchel = texture == SATCHEL;
        boolean hunter = texture == HUNTER;
        if (!satchel) {
            pack.getChild("strap_left").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
            pack.getChild("strap_right").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
        } else {
            pack.getChild("strap_left").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
        }
        if (hunter) pack.getChild("bedroll").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
        if (texture == RANK) {
            pack.getChild("pelt").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
            crystal.render(pose, buffers.getBuffer(RenderType.eyes(texture)), 0xF000F0, overlay);
        }
        pack.xRot = pack.yRot = pack.zRot = 0F;
        pose.popPose();
    }

    private ResourceLocation texture(ResourceLocation itemId) {
        if (itemId.equals(ProjectZero.id("hunters_pack"))) return HUNTER;
        if (itemId.equals(ProjectZero.id("rank_pack"))) return RANK;
        return SATCHEL;
    }
}
