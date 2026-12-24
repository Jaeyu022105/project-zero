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
            Vec3 cam = event.getCamera().getPosition();
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            if (!dispatcher.shouldRender(e, event.getFrustum(), cam.x, cam.y, cam.z)) continue;
            if (pose == null) {
                pose = new PoseStack();
                pose.mulPose(event.getPoseStack());
                buffers = mc.renderBuffers().bufferSource();
            }
            float pt = event.getPartialTick();
            dispatcher.render(e, Mth.lerp(pt, e.xOld, e.getX()) - cam.x, Mth.lerp(pt, e.yOld, e.getY()) - cam.y,
                    Mth.lerp(pt, e.zOld, e.getZ()) - cam.z, e.getViewYRot(pt), pt, pose, buffers,
                    dispatcher.getPackedLightCoords(e, pt));
        }
        if (buffers != null) buffers.endBatch();
    }
}
