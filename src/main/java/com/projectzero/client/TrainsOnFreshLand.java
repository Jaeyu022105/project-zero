package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.transport.LineTrainEntity;
import com.projectzero.transport.TrainEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The game leaves an entity out while the 16-block section it stands in has not been drawn yet. A train stands, for
 * that rule, at its engine, which is always first into fresh land: the whole train and everybody aboard blinked out
 * round the rider. Here it is drawn anyway in just those frames.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TrainsOnFreshLand {
    private TrainsOnFreshLand() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MultiBufferSource.BufferSource buffers = null;
        PoseStack pose = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LineTrainEntity) && !(e instanceof TrainEntity)) continue;
            if (mc.level.isOutsideBuildHeight(e.blockPosition().getY())
                    || event.getLevelRenderer().isSectionCompiled(e.blockPosition())) continue;
            // A train at a platform stands in a section that nobody has looked into, mostly because it is out of sight under
            // the ground. Drawing those took a quarter of the time of a whole frame in town (2026-12-28).
            if (e instanceof TrainEntity && !near(mc.player, e)) continue;
            Vec3 cam = event.getCamera().getPosition();
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            if (!dispatcher.shouldRender(e, event.getFrustum(), cam.x, cam.y, cam.z)) continue;
            if (pose == null) {
                // the turn of the view is in the render system's own matrix already, as for every other entity: with
                // the event's pose on top it was turned twice and the train jumped aside in just these frames
                pose = new PoseStack();
                buffers = mc.renderBuffers().bufferSource();
            }
            // the event's own partial tick is how long the frame took, not how far into the tick it is: with that the
            // train shook against its passengers' view
            float pt = event.getCamera().getPartialTickTime();
            dispatcher.render(e, Mth.lerp(pt, e.xOld, e.getX()) - cam.x, Mth.lerp(pt, e.yOld, e.getY()) - cam.y,
                    Mth.lerp(pt, e.zOld, e.getZ()) - cam.z, e.getViewYRot(pt), pt, pose, buffers,
                    dispatcher.getPackedLightCoords(e, pt));
        }
        if (buffers != null) buffers.endBatch();
    }

    private static boolean near(@org.jetbrains.annotations.Nullable Entity player, Entity train) {
        return player != null && (player.getVehicle() == train || player.distanceToSqr(train) < 48 * 48 && Math.abs(player.getY() - train.getY()) < 12);
    }
}
