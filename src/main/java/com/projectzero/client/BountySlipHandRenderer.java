package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * First-person map-style holding renderer for {@link com.projectzero.association.board.BountySlipItem}
 * (DESIGN-DOCUMENT.md §16c). Main hand with empty off hand draws the large two-handed reading view
 * that tilts with camera pitch; off hand or paired with another item draws the smaller one-handed view.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BountySlipHandRenderer {
    private BountySlipHandRenderer() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null) return;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        boolean twoHanded = main.is(ModItems.BOUNTY_SLIP.get()) && off.isEmpty();

        if (twoHanded) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                renderTwoHanded(player, main, event.getPoseStack(), event.getMultiBufferSource(),
                        event.getPackedLight(), event.getInterpolatedPitch(),
                        event.getEquipProgress(), event.getSwingProgress());
            }
            return;
        }

        if (event.getItemStack().is(ModItems.BOUNTY_SLIP.get())) {
            event.setCanceled(true);
            HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND
                    ? player.getMainArm()
                    : player.getMainArm().getOpposite();
            renderOneHanded(player, event.getItemStack(), arm, event.getPoseStack(),
                    event.getMultiBufferSource(), event.getPackedLight(),
                    event.getEquipProgress(), event.getSwingProgress());
        }
    }

    private static void renderTwoHanded(AbstractClientPlayer player, ItemStack stack, PoseStack pose,
                                        MultiBufferSource buffers, int light,
                                        float pitch, float equipProgress, float swingProgress) {
        float sqrtSwing = Mth.sqrt(swingProgress);
        float swingY = -0.2F * Mth.sin(swingProgress * (float) Math.PI);
        float swingZ = -0.4F * Mth.sin(sqrtSwing * (float) Math.PI);

        pose.pushPose();
        pose.translate(0.0F, -swingY / 2.0F, swingZ);

        // Smooth pitch-based map tilt: looking down brings the paper higher and flatter to read.
        float normalizedPitch = Mth.clamp(1.0F - (pitch / 45.0F + 0.1F), 0.0F, 1.0F);
        float tilt = -Mth.cos(normalizedPitch * (float) Math.PI) * 0.5F + 0.5F;

        pose.translate(0.0F, 0.04F + equipProgress * -1.2F + tilt * -0.5F, -0.72F);
        pose.mulPose(Axis.XP.rotationDegrees(tilt * -85.0F));

        if (!player.isInvisible()) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            renderSupportArm(player, HumanoidArm.RIGHT, pose, buffers, light);
            renderSupportArm(player, HumanoidArm.LEFT, pose, buffers, light);
            pose.popPose();
        }

        float swingRoll = Mth.sin(sqrtSwing * (float) Math.PI);
        pose.mulPose(Axis.XP.rotationDegrees(swingRoll * 20.0F));
        pose.scale(0.86F, 0.86F, 0.86F);
        BountySlipView.renderPaper(stack, pose, buffers, light);
        pose.popPose();
    }

    private static void renderOneHanded(AbstractClientPlayer player, ItemStack stack, HumanoidArm arm,
                                        PoseStack pose, MultiBufferSource buffers, int light,
                                        float equipProgress, float swingProgress) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        pose.pushPose();
        pose.translate(side * 0.125F, -0.125F, 0.0F);

        if (!player.isInvisible()) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(side * 10.0F));
            renderSingleArm(player, arm, pose, buffers, light, equipProgress, swingProgress);
            pose.popPose();
        }

        pose.pushPose();
        pose.translate(side * 0.51F, -0.08F + equipProgress * -1.2F, -0.75F);
        float sqrtSwing = Mth.sqrt(swingProgress);
        float sx = Mth.sin(sqrtSwing * (float) Math.PI);
        pose.translate(-0.5F * sx * side, 0.4F * Mth.sin(sqrtSwing * ((float) Math.PI * 2.0F)),
                -0.3F * Mth.sin(swingProgress * (float) Math.PI));
        pose.mulPose(Axis.XP.rotationDegrees(sx * -45.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * sx * -30.0F));

        pose.translate(-side * 0.12F, 0.12F, -0.02F);
        pose.scale(0.56F, 0.56F, 0.56F);
        BountySlipView.renderPaper(stack, pose, buffers, light);
        pose.popPose();

        pose.popPose();
    }

    private static void renderSupportArm(AbstractClientPlayer player, HumanoidArm arm, PoseStack pose,
                                         MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
        float sign = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(92.0F));
        pose.mulPose(Axis.XP.rotationDegrees(45.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(sign * -41.0F));
        pose.translate(sign * 0.3F, -1.1F, 0.45F);
        if (arm == HumanoidArm.RIGHT) {
            renderer.renderRightHand(pose, buffers, light, player);
        } else {
            renderer.renderLeftHand(pose, buffers, light, player);
        }
        pose.popPose();
    }

    private static void renderSingleArm(AbstractClientPlayer player, HumanoidArm arm, PoseStack pose,
                                        MultiBufferSource buffers, int light,
                                        float equipProgress, float swingProgress) {
        Minecraft mc = Minecraft.getInstance();
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
        float sign = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float sqrtSwing = Mth.sqrt(swingProgress);
        pose.pushPose();
        pose.translate(sign * (-0.3F * Mth.sin(sqrtSwing * (float) Math.PI) + 0.64F),
                0.4F * Mth.sin(sqrtSwing * ((float) Math.PI * 2.0F)) - 0.6F + equipProgress * -0.6F,
                -0.4F * Mth.sin(swingProgress * (float) Math.PI) - 0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(sign * 45.0F));
        pose.mulPose(Axis.YP.rotationDegrees(sign * Mth.sin(sqrtSwing * (float) Math.PI) * 70.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(sign * Mth.sin(swingProgress * swingProgress * (float) Math.PI) * -20.0F));
        pose.translate(sign * -1.0F, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(sign * 120.0F));
        pose.mulPose(Axis.XP.rotationDegrees(200.0F));
        pose.mulPose(Axis.YP.rotationDegrees(sign * -135.0F));
        pose.translate(sign * 5.6F, 0.0F, 0.0F);
        if (arm == HumanoidArm.RIGHT) {
            renderer.renderRightHand(pose, buffers, light, player);
        } else {
            renderer.renderLeftHand(pose, buffers, light, player);
        }
        pose.popPose();
    }
}
