package com.projectzero.client.transit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.city.transit.ElevatorBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

/** The elevator car: its cabin, its two sliding doors, and the floor display over them. */
public class ElevatorRenderer implements BlockEntityRenderer<ElevatorBlockEntity> {
    /** The car is lit from its own ceiling. */
    private static final int CABIN_LIGHT = LightTexture.pack(14, 4);
    private static final double SEEN_FROM = 64;
    /** Model files may only reach from -16 to 32, so the cabin is drawn 12 pixels low. */
    private static final double CAR_LIFT = 0.75;
    private final Font font;

    public ElevatorRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(ElevatorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) return;
        pose.pushPose();
        TransitClient.face(pose, be.front());
        pose.translate(0, be.floorY(partial) - be.getBlockPos().getY(), 0);
        pose.pushPose();
        pose.translate(0, CAR_LIFT, 0);
        TransitClient.draw(pose, buffers, TransitClient.CAR, CABIN_LIGHT);
        pose.popPose();
        float slide = ease(be.doorsOpen(partial)) * 0.94F;
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            pose.translate(side == 0 ? -slide : 1 + slide, 0, 0);
            TransitClient.draw(pose, buffers, TransitClient.CAR_DOOR, CABIN_LIGHT);
            pose.popPose();
        }
        String text = arrow(be.way()) + be.label(be.nearestStop());
        pose.translate(1, 2.52, 0.112);
        text(font, pose, buffers, text, 0.02F, 0xFFFFA63C);
        pose.popPose();
    }

    static String arrow(int way) {
        return way > 0 ? "▲ " : way < 0 ? "▼ " : "";
    }

    /** Lit letters centred on a spot, facing south. */
    static void text(Font font, PoseStack pose, MultiBufferSource buffers, String text, float size, int color) {
        pose.pushPose();
        pose.scale(size, -size, size);
        font.drawInBatch(text, -font.width(text) / 2F, 0, color, false, pose.last().pose(), buffers,
                Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    @Override
    public boolean shouldRenderOffScreen(ElevatorBlockEntity be) {
        return true;
    }

    /** By distance along the ground: the car can be a hundred blocks above its machine. */
    @Override
    public boolean shouldRender(ElevatorBlockEntity be, Vec3 camera) {
        double dx = be.getBlockPos().getX() + 0.5 - camera.x, dz = be.getBlockPos().getZ() + 0.5 - camera.z;
        return dx * dx + dz * dz < SEEN_FROM * SEEN_FROM && Math.abs(be.floorY() - camera.y) < SEEN_FROM;
    }
}
