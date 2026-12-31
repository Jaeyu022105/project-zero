package com.projectzero.client.city;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.city.MillWheelBlock;
import com.projectzero.registry.ModMill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws the sails of a windmill and the rim, spokes and paddles of a water wheel, turning (DESIGN-DOCUMENT §50). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MillWheelClient {
    private MillWheelClient() {}

    private static final ModelResourceLocation SPAR = part("windmill_spar"), CLOTH = part("windmill_cloth"), SPOKE = part("water_wheel_spoke"), RIM = part("water_wheel_rim");

    private static ModelResourceLocation part(String name) { return new ModelResourceLocation(ProjectZero.id("block/" + name), "standalone"); }

    @SubscribeEvent
    public static void onModels(ModelEvent.RegisterAdditional e) {
        for (ModelResourceLocation m : new ModelResourceLocation[]{SPAR, CLOTH, SPOKE, RIM}) e.register(m);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ModMill.WHEEL_ENTITY.get(), c -> new Renderer());
    }

    /** The parts are drawn upright with their middle at (8, 8, 8), the axle along north and south. */
    private static final class Renderer implements BlockEntityRenderer<MillWheelBlock.Entity> {
        @Override
        public int getViewDistance() { return 160; }

        @Override
        public void render(MillWheelBlock.Entity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(be.getBlockState().getBlock() instanceof MillWheelBlock wheel)) return;
            VertexConsumer out = buffers.getBuffer(Sheets.cutoutBlockSheet());
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - be.getBlockState().getValue(MillWheelBlock.FACING).toYRot()));
            pose.mulPose(Axis.ZP.rotationDegrees(be.angle(partial, wheel.sails)));
            if (wheel.sails) {
                pose.translate(0, 0, -0.62);
                for (int i = 0; i < 4; i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotationDegrees(90 * i));
                    part(pose, out, SPAR, 0.7F, light);
                    pose.mulPose(Axis.YP.rotationDegrees(11));      // set at a slant to the wind
                    for (int k = 0; k < 3; k++) part(pose, out, CLOTH, 2.4F + 2 * k, light);
                    pose.popPose();
                }
            } else {
                for (int i = 0; i < 12; i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotationDegrees(30 * i));
                    part(pose, out, RIM, MillWheelBlock.WHEEL - 0.5F, light);
                    if (i % 2 == 0) part(pose, out, SPOKE, 1.9F, light);
                    pose.popPose();
                }
            }
            pose.popPose();
        }

        private static void part(PoseStack pose, VertexConsumer out, ModelResourceLocation model, float up, int light) {
            Minecraft mc = Minecraft.getInstance();
            pose.pushPose();
            pose.translate(-0.5, up - 0.5, -0.5);
            mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), out, null, mc.getModelManager().getModel(model), 1, 1, 1, light, OverlayTexture.NO_OVERLAY,
                    ModelData.EMPTY, null);
            pose.popPose();
        }
    }
}
