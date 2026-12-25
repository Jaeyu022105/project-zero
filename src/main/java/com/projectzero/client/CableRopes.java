package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.transport.CableLine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Draws the ropes of the cable cars: whole curves from station to station, over any number of chunks. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CableRopes {
    private CableRopes() {}

    private static final float THICK = 0.09F;
    private static final double PIECE = 8;
    private static List<CableLine> lines = List.of();

    public static void set(List<CableLine> now) { lines = List.copyOf(now); }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) { lines = List.of(); }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || lines.isEmpty() || mc.level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        double seen = mc.gameRenderer.getRenderDistance() + 16;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        TextureAtlasSprite steel = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/gray_concrete"));
        PoseStack pose = new PoseStack();
        VertexConsumer out = null;
        for (CableLine line : lines) for (int side = -1; side <= 1; side += 2) {
            double[][] r = line.rope(side);
            for (int i = 1; i < r.length; i++) {
                double[] a = r[i - 1], b = r[i];
                double span = b[3] - a[3], sag = CableLine.sag(span);
                int n = Math.max(1, (int) Math.ceil(span / PIECE));
                // in the stations the rope runs on over the car to the wheel behind it
                double first = i == 1 ? -6 / span : 0, last = i == r.length - 1 ? 1 + 6 / span : 1;
                Vec3 from = point(a, b, first, sag);
                for (int k = 1; k <= n; k++) {
                    Vec3 to = point(a, b, Mth.lerp(k / (double) n, first, last), sag);
                    if (Math.min(from.distanceTo(cam), to.distanceTo(cam)) < seen) {
                        if (out == null) out = buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
                        BlockPos at = BlockPos.containing(from.lerp(to, 0.5));
                        int light = mc.level.isLoaded(at) ? LevelRenderer.getLightColor(mc.level, at) : LightTexture.pack(0, 15);
                        tube(out, pose, from.subtract(cam), to.subtract(cam), steel, light);
                    }
                    from = to;
                }
            }
        }
        if (out != null) buffers.endBatch(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
    }

    private static Vec3 point(double[] a, double[] b, double t, double sag) {
        return new Vec3(Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]) - sag * 4 * t * (1 - t), Mth.lerp(t, a[2], b[2]));
    }

    private static void tube(VertexConsumer out, PoseStack pose, Vec3 a, Vec3 b, TextureAtlasSprite tex, int light) {
        // far off it would be thinner than a pixel and break up into dots
        double r = Math.max(THICK, Math.min(a.length(), b.length()) * 0.0009);
        Vec3 dir = b.subtract(a).normalize(), w = new Vec3(-dir.z, 0, dir.x).normalize(), h = dir.cross(w).normalize();
        if (h.y < 0) h = h.scale(-1);
        Vec3[] n = {h, w, h.scale(-1), w.scale(-1)};
        for (int k = 0; k < 4; k++) {
            Vec3 o = n[k].scale(r), s = n[(k + 1) % 4].scale(r);
            Vec3[] c = {a.add(o).subtract(s), a.add(o).add(s), b.add(o).add(s), b.add(o).subtract(s)};
            boolean flip = c[1].subtract(c[0]).cross(c[2].subtract(c[1])).dot(n[k]) < 0;
            for (int j = 0; j < 4; j++) {
                Vec3 v = c[flip ? 3 - j : j];
                out.addVertex(pose.last(), (float) v.x, (float) v.y, (float) v.z).setColor(1F, 1F, 1F, 1F)
                        .setUv(tex.getU(j < 2 ? 0 : 1), tex.getV(j == 0 || j == 3 ? 0 : 1)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose.last(), (float) n[k].x, (float) n[k].y, (float) n[k].z);
            }
        }
    }
}
