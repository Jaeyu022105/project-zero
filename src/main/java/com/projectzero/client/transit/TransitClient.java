package com.projectzero.client.transit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client set-up for escalators, elevators and vending machines (DESIGN-DOCUMENT §37). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TransitClient {
    private TransitClient() {}

    static final ModelResourceLocation CAR = part("elevator_car"), CAR_DOOR = part("elevator_car_door"), LEAF = part("elevator_door_leaf");

    private static ModelResourceLocation part(String name) {
        return new ModelResourceLocation(ProjectZero.id("block/" + name), "standalone");
    }

    @SubscribeEvent
    public static void onModels(ModelEvent.RegisterAdditional event) {
        event.register(CAR);
        event.register(CAR_DOOR);
        event.register(LEAF);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ESCALATOR.get(), EscalatorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ELEVATOR.get(), ElevatorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ELEVATOR_DOOR.get(), ElevatorDoorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ELEVATOR_PANEL.get(), ElevatorPanelRenderer::new);
    }

    public static void openVending(BlockPos pos, String menu) {
        Minecraft.getInstance().setScreen(new VendingScreen(pos, menu));
    }

    /** Turns the block's space so that what is drawn facing north faces {@code front}. */
    static void face(PoseStack pose, Direction front) {
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - front.toYRot()));
        pose.translate(-0.5, 0, -0.5);
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation model, int light) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                mc.getModelManager().getModel(model), 1, 1, 1, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }
}
