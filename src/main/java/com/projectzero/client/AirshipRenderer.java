package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.transport.AirshipEntity;
import com.projectzero.transport.TrainConsist;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Draws an {@link AirshipEntity}: the block models {@link LineTrainRenderer} bakes for trains, all turned as one. */
public class AirshipRenderer extends EntityRenderer<AirshipEntity> {
    public AirshipRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(AirshipEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(AirshipEntity e, Frustum frustum, double x, double y, double z) {
        return e.consist() != null && frustum.isVisible(e.getBoundingBoxForCulling());
    }

    @Override
    public void render(AirshipEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        TrainConsist c = e.consist();
        if (c == null || c.anchor == null) return;
        List<LineTrainRenderer.Cell> mesh = LineTrainRenderer.mesh(c);
        Set<RenderType> types = new LinkedHashSet<>();
        for (LineTrainRenderer.Cell cell : mesh) types.addAll(cell.quads.keySet());
        // in the open sky one light does for the whole ship; its own lamps burn on
        int light = TrainWalker.lamplight(LevelRenderer.getLightColor(e.level(), BlockPos.containing(e.getX(), e.getY() + 3, e.getZ())));
        int lamp = LightTexture.pack(15, LightTexture.sky(light));
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotateY((float) e.drawnAngle(partialTick)));
        pose.translate(-c.anchor[0] - 0.5, 0, -c.anchor[1] - 0.5);
        for (RenderType rt : types) {
            VertexConsumer vc = buffers.getBuffer(rt);
            for (LineTrainRenderer.Cell cell : mesh) {
                List<LineTrainRenderer.Q> quads = cell.quads.get(rt);
                if (quads == null) continue;
                pose.pushPose();
                pose.translate(cell.x, cell.y, cell.z);
                for (LineTrainRenderer.Q q : quads) {
                    vc.putBulkData(pose.last(), q.quad(), q.r(), q.g(), q.b(), 1.0F, cell.glows ? lamp : light, OverlayTexture.NO_OVERLAY);
                }
                pose.popPose();
            }
        }
        pose.popPose();
        super.render(e, yaw, partialTick, pose, buffers, packedLight);
    }
}
