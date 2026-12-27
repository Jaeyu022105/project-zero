package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.transport.SkyCraftEntity;
import com.projectzero.transport.TrainConsist;
import net.minecraft.client.Minecraft;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Draws an {@link SkyCraftEntity} (an airship or a cable car): the block models {@link LineTrainRenderer} bakes for trains, all turned as one. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class AirshipRenderer extends EntityRenderer<SkyCraftEntity> {
    public AirshipRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.0F;
    }

    /** Craft drawn in this frame. */
    private static final Set<Integer> DRAWN = new HashSet<>();

    /**
     * The game leaves out an entity whose 16-block section of land the client has not built yet. For a craft that flies
     * into new land that is often the very section it is in, and its passengers would sit in the open air: draw it here.
     */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null) return;
        // the event's own partial tick is the time since the last frame in this Forge version
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean any = false;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof SkyCraftEntity craft) || DRAWN.contains(e.getId()) || craft.consist() == null
                    || !event.getFrustum().isVisible(e.getBoundingBoxForCulling())) continue;
            any = true;
            mc.getEntityRenderDispatcher().render(craft, Mth.lerp(partial, e.xOld, e.getX()) - cam.x, Mth.lerp(partial, e.yOld, e.getY()) - cam.y,
                    Mth.lerp(partial, e.zOld, e.getZ()) - cam.z, e.getYRot(), partial, new PoseStack(), buffers,
                    mc.getEntityRenderDispatcher().getPackedLightCoords(craft, partial));
        }
        if (any) buffers.endBatch();
        DRAWN.clear();
    }

    /** A ferry's bow wave and wake (§36m). */
    @SubscribeEvent
    public static void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        com.projectzero.sea.swell.SeaService.Sea sea = com.projectzero.client.sea.swell.ClientSwell.sea();
        if (mc.level == null || sea == null || mc.isPaused()) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof com.projectzero.transport.FerryEntity ferry)) continue;
            double speed = Math.hypot(e.getX() - e.xo, e.getZ() - e.zo), a = ferry.drawnAngle(1F);
            Vec3 fore = new Vec3(-Math.cos(a), 0, Math.sin(a));
            com.projectzero.client.sea.ship.ShipClient.wake(sea, e.position().add(fore.scale(18)), e.position().subtract(fore.scale(18)),
                    (float) Math.toDegrees(Math.atan2(-fore.x, fore.z)), 4.5, speed, 1.0);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SkyCraftEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(SkyCraftEntity e, Frustum frustum, double x, double y, double z) {
        return e.consist() != null && frustum.isVisible(e.getBoundingBoxForCulling());
    }

    @Override
    public void render(SkyCraftEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        TrainConsist c = e.consist();
        if (c == null || c.anchor == null) return;
        DRAWN.add(e.getId());
        List<LineTrainRenderer.Cell> mesh = LineTrainRenderer.mesh(c, 0);
        Set<RenderType> types = new LinkedHashSet<>();
        for (LineTrainRenderer.Cell cell : mesh) types.addAll(cell.quads.keySet());
        LineTrainRenderer.glassLast(types);
        // in the open sky one light does for the whole ship; its own lamps burn on
        int light = TrainWalker.lamplight(LevelRenderer.getLightColor(e.level(), BlockPos.containing(e.getX(), e.getY() + 3, e.getZ())));
        int lamp = LightTexture.pack(15, LightTexture.sky(light));
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotateY((float) e.drawnAngle(partialTick)));
        pose.translate(0, e.sway(0, partialTick), 0);
        pose.mulPose(new Quaternionf().rotateZ(-e.sway(1, partialTick)).rotateX(-e.sway(2, partialTick)));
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
