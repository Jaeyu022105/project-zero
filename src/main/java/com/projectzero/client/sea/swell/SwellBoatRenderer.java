package com.projectzero.client.sea.swell;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** The game's own boats, leaning with the wave they sit on. */
public final class SwellBoatRenderer extends BoatRenderer {
    public SwellBoatRenderer(EntityRendererProvider.Context ctx, boolean chest) {
        super(ctx, chest);
    }

    @Override
    public void render(Boat boat, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        SeaService.Sea sea = ClientSwell.sea();
        Vec3 at = boat.getPosition(partial);
        if (sea == null || Math.abs(at.y - sea.cover.still()) > 16 || sea.surface(at.x, at.z) - at.y < -0.6 || sea.cover.open(at.x, at.z) <= 0) {
            super.render(boat, yaw, partial, pose, buffers, light);
            return;
        }
        Vec3 n = sea.normal(at.x, at.z, 1.6);
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) n.x, (float) n.y, (float) n.z));
        super.render(boat, yaw, partial, pose, buffers, light);
        pose.popPose();
    }
}
