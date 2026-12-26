package com.projectzero.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientAfterimageCache;
import com.projectzero.client.anim.PlayerPoses;
import com.projectzero.config.ClientConfig;
import com.projectzero.fx.Fx;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * First-draft renderer for Shadow Step afterimages (DESIGN-DOCUMENT.md §4):
 * draws a frozen translucent near-black silhouette with a faint violet rim shell using the
 * player's {@link PlayerRenderer} model, fading from ~0.62 alpha to 0 while drifting smoke
 * and violet wisps rise off it. Purely client-visual (no entity, no hitbox, nothing saved).
 *
 * <p>TODO(claude-art): polish with a dedicated rim/dissolve shader, worn armor / held item
 * silhouette, and jointed elbow/knee pose capture.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AfterimageRenderer {
    private AfterimageRenderer() {}

    private static int wispSpawns;

    public static int wispSpawns() { return wispSpawns; }
    public static void resetWispSpawns() { wispSpawns = 0; }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) return;
        List<ClientAfterimageCache.Entry> entries = ClientAfterimageCache.entries();
        if (entries.isEmpty()) return;

        boolean enabled = ClientConfig.SHADOW_AFTERIMAGE.get();
        ParticleStatus particles = mc.options.particles().get();
        RandomSource r = level.random;
        List<ClientAfterimageCache.Entry> expired = null;

        for (ClientAfterimageCache.Entry e : entries) {
            e.age++;
            if (e.age >= e.durationTicks) {
                if (expired == null) expired = new ArrayList<>();
                expired.add(e);
                continue;
            }
            if (!enabled || particles == ParticleStatus.MINIMAL) continue;
            if (particles == ParticleStatus.DECREASED && (e.age & 1) == 1) continue;

            // Smoke + violet wisps rising off the shadow silhouette as it dissolves.
            double px = e.x + (r.nextDouble() - 0.5) * 0.7;
            double py = e.y + 0.25 + r.nextDouble() * 1.45;
            double pz = e.z + (r.nextDouble() - 0.5) * 0.7;
            level.addParticle(ParticleTypes.SMOKE, px, py, pz,
                    (r.nextDouble() - 0.5) * 0.015, 0.02 + r.nextDouble() * 0.025, (r.nextDouble() - 0.5) * 0.015);
            if (r.nextFloat() < 0.75F) {
                level.addParticle(Fx.mote(e.tintRgb, 0.9F), px, py, pz,
                        (r.nextDouble() - 0.5) * 0.02, 0.015 + r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.02);
            }
            wispSpawns++;
        }

        if (expired != null) {
            entries.removeAll(expired);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (!ClientConfig.SHADOW_AFTERIMAGE.get()) return;
        List<ClientAfterimageCache.Entry> entries = ClientAfterimageCache.entries();
        if (entries.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;

        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(event.getPoseStack());
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (ClientAfterimageCache.Entry e : entries) {
            float progress = Mth.clamp((e.age + partial) / (float) e.durationTicks, 0.0F, 1.0F);
            float alpha = 0.62F * (1.0F - progress);
            if (alpha <= 0.02F) continue;

            Entity raw = level.getEntity(e.playerId);
            AbstractClientPlayer subject = raw instanceof AbstractClientPlayer p ? p : mc.player;
            EntityRenderer<?> renderer = mc.getEntityRenderDispatcher().getRenderer(subject);
            if (!(renderer instanceof PlayerRenderer playerRenderer)) continue;

            PlayerModel<AbstractClientPlayer> model = playerRenderer.getModel();
            ResourceLocation skin = subject.getSkin().texture();

            // Snapshot and apply frozen pose cleanly.
            model.setAllVisible(true);
            model.crouching = e.crouching;
            model.attackTime = 0.0F;
            model.riding = false;
            model.young = false;
            model.setupAnim(subject, 0.0F, 0.0F, 0.0F, Mth.wrapDegrees(e.headYaw - e.bodyYaw), e.pitch);

            if (e.animId >= 0) {
                PlayerAnim anim = PlayerAnim.byId(e.animId);
                PlayerPoses.Key[] keys = PlayerPoses.keys(anim);
                float t = Mth.clamp(e.animProgress, 0.0F, 1.0F);
                float w = PlayerPoses.weight(t, keys);
                PlayerPoses.Key k = PlayerPoses.sample(keys, t);
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, k.rx());
                model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, k.ry());
                model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, k.rz());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, k.lx());
                model.leftArm.yRot = Mth.lerp(w, model.leftArm.yRot, k.ly());
                model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, k.lz());
                model.rightSleeve.copyFrom(model.rightArm);
                model.leftSleeve.copyFrom(model.leftArm);
            }

            poseStack.pushPose();
            poseStack.translate(e.x - camPos.x, e.y - camPos.y, e.z - camPos.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - e.bodyYaw));
            poseStack.scale(-0.9375F, -0.9375F, 0.9375F);
            poseStack.translate(0.0F, -1.501F, 0.0F);

            // Pass 1: faint violet rim silhouette (slightly expanded shell).
            int rimR = (e.tintRgb >> 16) & 0xFF;
            int rimG = (e.tintRgb >> 8) & 0xFF;
            int rimB = e.tintRgb & 0xFF;
            int rimColor = FastColor.ARGB32.color(Mth.clamp((int) (alpha * 0.55F * 255.0F), 0, 255), rimR, rimG, rimB);
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.75F, 0.0F);
            poseStack.scale(1.05F, 1.03F, 1.05F);
            poseStack.translate(0.0F, -0.75F, 0.0F);
            VertexConsumer rimConsumer = buffers.getBuffer(RenderType.entityTranslucent(skin));
            model.renderToBuffer(poseStack, rimConsumer, 0x00F000F0, OverlayTexture.NO_OVERLAY, rimColor);
            poseStack.popPose();

            // Pass 2: core smoky near-black silhouette.
            int coreColor = FastColor.ARGB32.color(Mth.clamp((int) (alpha * 255.0F), 0, 255), 18, 10, 28);
            VertexConsumer coreConsumer = buffers.getBuffer(RenderType.entityTranslucent(skin));
            model.renderToBuffer(poseStack, coreConsumer, 0x00F000F0, OverlayTexture.NO_OVERLAY, coreColor);

            poseStack.popPose();
        }

        buffers.endBatch();
    }
}
