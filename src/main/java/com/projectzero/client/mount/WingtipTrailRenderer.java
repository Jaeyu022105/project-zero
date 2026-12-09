package com.projectzero.client.mount;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.client.mob.YoungWyvernModel;
import com.projectzero.client.mob.YoungWyvernRenderer;
import com.projectzero.mobs.wyvern.WyvernRidingRules;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Client-side wingtip wind vortex ribbon renderer for {@link YoungWyvernEntity} (DESIGN-DOCUMENT §23f).
 *
 * <p>Consumes the exact world-space wingtip positions recorded during the current frame's entity render
 * pass in {@link YoungWyvernRenderer} (from the live posed {@link YoungWyvernModel} bone chain), so
 * every ribbon originates directly at the outermost wing finger tip with zero offset and zero one-frame
 * lag at any flap, fold, bank, loop, dive, or growth stage.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WingtipTrailRenderer {
    private WingtipTrailRenderer() {}

    private record Sample(Vec3 pos, float alpha, float halfWidth, long nanos) {}

    private static final class WyvernRibbon {
        final ArrayDeque<Sample> left = new ArrayDeque<>(WyvernRidingRules.TRAIL_MAX_SAMPLES + 2);
        final ArrayDeque<Sample> right = new ArrayDeque<>(WyvernRidingRules.TRAIL_MAX_SAMPLES + 2);
        Sample liveLeft;
        Sample liveRight;
        Vec3 prevTipL;
        Vec3 prevTipR;
        long prevTipNanos;
        long lastSeenNanos;
    }

    private static final Map<Integer, WyvernRibbon> RIBBONS = new HashMap<>();
    private static boolean worldEntityRenderActive = false;

    /** True only while LevelRenderer is rendering world entities (excludes GUI/inventory previews). */
    public static boolean isWorldEntityRenderActive() {
        return worldEntityRenderActive;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RIBBONS.clear();
        worldEntityRenderActive = false;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) {
            worldEntityRenderActive = true;
            return;
        }
        if (stage == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            worldEntityRenderActive = false;
            return;
        }
        if (stage != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;

        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        long now = System.nanoTime();
        Vec3 camPos = event.getCamera().getPosition();

        // Clear transient per-frame live tips before refreshing active wyverns.
        for (WyvernRibbon r : RIBBONS.values()) {
            r.liveLeft = null;
            r.liveRight = null;
        }

        // 1. Ingest exact wingtip positions recorded by YoungWyvernRenderer during this frame.
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof YoungWyvernEntity wyvern) || !wyvern.isAlive()) continue;
            if (wyvern.distanceToSqr(camPos) > 160.0 * 160.0) continue;
            if (!wyvern.hasFreshWingtips(now, WyvernRidingRules.TRAIL_STALE_NANOS)) continue;

            WyvernRibbon ribbon = RIBBONS.computeIfAbsent(wyvern.getId(), id -> new WyvernRibbon());
            ribbon.lastSeenNanos = now;

            Vec3 tipL = wyvern.lastWingtipL();
            Vec3 tipR = wyvern.lastWingtipR();
            float tipSpeedPerTick = 0.0F;
            if (ribbon.prevTipL != null && ribbon.prevTipR != null && ribbon.prevTipNanos > 0L) {
                double dtSec = (now - ribbon.prevTipNanos) * 1.0E-9;
                if (dtSec > 1.0E-4 && dtSec < 0.25) {
                    double dL = tipL.distanceTo(ribbon.prevTipL);
                    double dR = tipR.distanceTo(ribbon.prevTipR);
                    // Convert blocks/sec to blocks/tick (divide by 20)
                    tipSpeedPerTick = (float) (Math.max(dL, dR) / (dtSec * 20.0));
                }
            }
            ribbon.prevTipL = tipL;
            ribbon.prevTipR = tipR;
            ribbon.prevTipNanos = now;

            float fold = wyvern.wingFold(partial);
            float bodySpeed = Math.max(wyvern.airspeed(partial), (float) wyvern.getDeltaMovement().length());
            // Include actual wingtip motion so hovering & flapping slowly still emits attached downstroke wisps.
            float effectiveSpeed = Math.max(bodySpeed, tipSpeedPerTick * 0.55F);
            if (fold > WyvernRidingRules.TRAIL_MAX_FOLD || wyvern.isInWater() || effectiveSpeed < WyvernRidingRules.TRAIL_MIN_SPEED) {
                continue;
            }

            float speedFactor = Mth.clamp((effectiveSpeed - WyvernRidingRules.TRAIL_MIN_SPEED) / 0.85F, 0.0F, 1.0F);
            float turn = wyvern.turnIntensity();
            float downstroke = YoungWyvernModel.wingDownstroke(wyvern, partial);
            float tipAlpha = (speedFactor * 0.14F
                    + turn * speedFactor * 0.12F
                    + downstroke * speedFactor * 0.09F)
                    * Mth.clamp(1.0F - fold * 2.5F, 0.0F, 1.0F);
            tipAlpha = Mth.clamp(tipAlpha, 0.0F, WyvernRidingRules.TRAIL_ALPHA_MAX);
            if (tipAlpha <= 0.012F) continue;

            float v = wyvern.visualScale();
            float width = Mth.lerp(Mth.clamp(turn + downstroke * 0.5F, 0.0F, 1.0F),
                    WyvernRidingRules.TRAIL_WIDTH_MIN, WyvernRidingRules.TRAIL_WIDTH_MAX) * v;
            float halfW = width * 0.5F;

            ribbon.liveLeft = new Sample(tipL, tipAlpha, halfW, now);
            ribbon.liveRight = new Sample(tipR, tipAlpha, halfW, now);
            pushSample(ribbon.left, ribbon.liveLeft);
            pushSample(ribbon.right, ribbon.liveRight);
        }

        if (RIBBONS.isEmpty()) return;

        // 2. Render all active camera-facing wingtip ribbons.
        // Note: At AFTER_TRANSLUCENT_BLOCKS in MC 1.21.1 / Forge 52, RenderSystem.getModelViewMatrix()
        // ALREADY holds the camera view rotation matrix (pFrustumMatrix). Emit vertices directly in
        // camera-relative world coordinates (pos - camPos) without multiplying by event.getPoseStack(),
        // or the shader would apply the camera rotation twice and offset the trails sideways.
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Iterator<Map.Entry<Integer, WyvernRibbon>> it = RIBBONS.entrySet().iterator();
        while (it.hasNext()) {
            WyvernRibbon ribbon = it.next().getValue();
            prune(ribbon.left, now);
            prune(ribbon.right, now);
            drawStrip(ribbon.left, ribbon.liveLeft, camPos, now);
            drawStrip(ribbon.right, ribbon.liveRight, camPos, now);
            if (ribbon.left.isEmpty() && ribbon.right.isEmpty()
                    && ribbon.liveLeft == null && ribbon.liveRight == null
                    && now - ribbon.lastSeenNanos > 2_000_000_000L) {
                it.remove();
            }
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void pushSample(ArrayDeque<Sample> deque, Sample next) {
        Sample last = deque.peekLast();
        if (last != null) {
            double distSq = last.pos.distanceToSqr(next.pos);
            if (distSq > 64.0) {
                deque.clear();
            } else if (distSq < WyvernRidingRules.TRAIL_MIN_SAMPLE_DIST_SQ
                    && (next.nanos - last.nanos) < WyvernRidingRules.TRAIL_MIN_SAMPLE_DT_NANOS) {
                return;
            }
        }
        deque.addLast(next);
        while (deque.size() > WyvernRidingRules.TRAIL_MAX_SAMPLES) {
            deque.removeFirst();
        }
    }

    private static void prune(ArrayDeque<Sample> deque, long now) {
        while (!deque.isEmpty() && (now - deque.peekFirst().nanos) > WyvernRidingRules.TRAIL_LIFE_NANOS) {
            deque.removeFirst();
        }
    }

    private static void drawStrip(ArrayDeque<Sample> samples, Sample liveTip, Vec3 camPos, long now) {
        int histSize = samples.size();
        boolean appendLive = liveTip != null && (histSize == 0 || samples.peekLast().pos.distanceToSqr(liveTip.pos) > 1.0E-6);
        int n = histSize + (appendLive ? 1 : 0);
        if (n < 2) return;

        Sample[] arr = new Sample[n];
        int k = 0;
        for (Sample s : samples) {
            arr[k++] = s;
        }
        if (appendLive) {
            arr[k] = liveTip;
        }

        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < n; i++) {
            Sample s = arr[i];
            float ageFrac = 1.0F - Mth.clamp((now - s.nanos) / (float) WyvernRidingRules.TRAIL_LIFE_NANOS, 0.0F, 1.0F);
            float idxFrac = i / (float) (n - 1); // 0 at tail, 1 at exact live wingtip
            float fade = idxFrac * idxFrac * ageFrac;
            float a = s.alpha * fade;
            float hw = s.halfWidth * (0.25F + 0.75F * idxFrac);

            Vec3 tangent;
            if (i == 0) {
                tangent = arr[1].pos.subtract(s.pos);
            } else if (i == n - 1) {
                tangent = s.pos.subtract(arr[n - 2].pos);
            } else {
                tangent = arr[i + 1].pos.subtract(arr[i - 1].pos);
            }
            Vec3 toCam = camPos.subtract(s.pos);
            Vec3 side = tangent.cross(toCam);
            double sideLenSq = side.lengthSqr();
            if (sideLenSq < 1.0E-8) {
                side = new Vec3(0.0, hw, 0.0);
            } else {
                side = side.scale(hw / Math.sqrt(sideLenSq));
            }

            float rx = (float) (s.pos.x - camPos.x);
            float ry = (float) (s.pos.y - camPos.y);
            float rz = (float) (s.pos.z - camPos.z);
            float sx = (float) side.x;
            float sy = (float) side.y;
            float sz = (float) side.z;

            bb.addVertex(rx - sx, ry - sy, rz - sz).setColor(0.95F, 0.98F, 1.0F, a);
            bb.addVertex(rx + sx, ry + sy, rz + sz).setColor(0.95F, 0.98F, 1.0F, a);
        }

        MeshData mesh = bb.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }
}
