package com.projectzero.client.transit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.city.transit.ElevatorBlockEntity;
import com.projectzero.city.transit.ElevatorPanelBlock;
import com.projectzero.city.transit.ElevatorPanelBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The small screen on a call panel: which floor the car is on and which way it is going. */
public class ElevatorPanelRenderer implements BlockEntityRenderer<ElevatorPanelBlockEntity> {
    private final Font font;

    public ElevatorPanelRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(ElevatorPanelBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ElevatorBlockEntity car = be.car();
        if (car == null) return;
        pose.pushPose();
        TransitClient.face(pose, be.getBlockState().getValue(ElevatorPanelBlock.FACING).getOpposite());
        pose.translate(0.5, 0.935, 1.25 / 16);
        ElevatorRenderer.text(font, pose, buffers, ElevatorRenderer.arrow(car.way()) + car.label(car.nearestStop()), 0.0125F, 0xFFFFA63C);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 24;
    }
}
