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
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Client-side wingtip wind vortex ribbon renderer for {@link YoungWyvernEntity} (DESIGN-DOCUMENT §23f).
 *
 * <p>Replaces vanilla cloud puffs with thin, translucent, camera-facing triangle-strip streaks sampled
 * directly from the animated wingtip bones ({@link YoungWyvernModel#wingtipWorldPositions}), so the
 * streaks rise and fall with every downstroke, fade in with airspeed, brighten on hard turns and
 * downstrokes, and vanish when hovering, folded, or in water.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WingtipTrailRenderer {
    private WingtipTrailRenderer() {}

    /** Max samples kept per wingtip (ring buffer). */
    private static final int MAX_SAMPLES = 28;
    /** Max lifetime of one sample in nanoseconds (~0.55 s so ribbons trail cleanly behind fast wyverns). */
    private static final long SAMPLE_LIFE_NANOS = 550_000_000L;
    /** Minimum spacing between consecutive samples so 240 Hz monitors don't compress the ribbon. */
    private static final double MIN_SAMPLE_DIST_SQ = 0.08 * 0.08;
    private static final long MIN_SAMPLE_DT_NANOS = 14_000_000L;

    private record Sample(Vec3 pos, float alpha, float halfWidth, long nanos) {}

    private static final class WyvernRibbon {
        final ArrayDeque<Sample> left = new ArrayDeque<>(MAX_SAMPLES + 2);
        final ArrayDeque<Sample> right = new ArrayDeque<>(MAX_SAMPLES + 2);
        long lastSeenNanos = 0L;
    }

    private static final Map<Integer, WyvernRibbon> RIBBONS = new HashMap<>();

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RIBBONS.clear();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;

        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        long now = System.nanoTime();
        Vec3 camPos = event.getCamera().getPosition();

        // 1. Sample active flying wyverns in view range.
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof YoungWyvernEntity wyvern) || !wyvern.isAlive()) continue;
            if (wyvern.distanceToSqr(camPos) > 160.0 * 160.0) continue;

            WyvernRibbon ribbon = RIBBONS.computeIfAbsent(wyvern.getId(), id -> new WyvernRibbon());
            ribbon.lastSeenNanos = now;

            float fold = wyvern.wingFold(partial);
            float speed = Math.max(wyvern.airspeed(partial), (float) wyvern.getDeltaMovement().length());
            if (fold > 0.35F || wyvern.isInWater() || speed < 0.28F) {
                continue;
            }

            float speedFactor = Mth.clamp((speed - 0.35F) / 0.85F, 0.0F, 1.0F);
            float turn = wyvern.turnIntensity();
            float downstroke = YoungWyvernModel.wingDownstroke(wyvern, partial);
            // Subtle wind vapour: ~0.08 at cruise, up to ~0.26 in fast turns / dives / power downstrokes.
            float tipAlpha = (speedFactor * 0.14F
                    + turn * speedFactor * 0.12F
                    + downstroke * speedFactor * 0.08F)
                    * Mth.clamp(1.0F - fold * 2.5F, 0.0F, 1.0F);
            tipAlpha = Mth.clamp(tipAlpha, 0.0F, 0.28F);
            if (tipAlpha <= 0.012F) continue;

            float v = wyvern.visualScale();
            float width = Mth.lerp(Mth.clamp(turn + downstroke * 0.5F, 0.0F, 1.0F), 0.08F, 0.14F) * v;
            Vec3[] tips = YoungWyvernModel.wingtipWorldPositions(wyvern, partial);

            pushSample(ribbon.left, tips[0], tipAlpha, width * 0.5F, now);
            pushSample(ribbon.right, tips[1], tipAlpha, width * 0.5F, now);
        }

        if (RIBBONS.isEmpty()) return;

        // 2. Render all active camera-facing wingtip ribbons.
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Matrix4f mv = new Matrix4f(event.getPoseStack());
        Iterator<Map.Entry<Integer, WyvernRibbon>> it = RIBBONS.entrySet().iterator();
        while (it.hasNext()) {
            WyvernRibbon ribbon = it.next().getValue();
            prune(ribbon.left, now);
            prune(ribbon.right, now);
            if (ribbon.left.size() >= 2) drawStrip(mv, ribbon.left, camPos, now);
            if (ribbon.right.size() >= 2) drawStrip(mv, ribbon.right, camPos, now);
            if (ribbon.left.isEmpty() && ribbon.right.isEmpty() && now - ribbon.lastSeenNanos > 2_000_000_000L) {
                it.remove();
            }
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void pushSample(ArrayDeque<Sample> deque, Vec3 pos, float alpha, float halfWidth, long now) {
        Sample last = deque.peekLast();
        if (last != null) {
            double distSq = last.pos.distanceToSqr(pos);
            // If teleported far away, start a fresh streak instead of stretching across the world.
            if (distSq > 64.0) {
                deque.clear();
            } else if (distSq < MIN_SAMPLE_DIST_SQ && (now - last.nanos) < MIN_SAMPLE_DT_NANOS) {
                return;
            }
        }
        deque.addLast(new Sample(pos, alpha, halfWidth, now));
        while (deque.size() > MAX_SAMPLES) {
            deque.removeFirst();
        }
    }

    private static void prune(ArrayDeque<Sample> deque, long now) {
        while (!deque.isEmpty() && (now - deque.peekFirst().nanos) > SAMPLE_LIFE_NANOS) {
            deque.removeFirst();
        }
    }

    private static void drawStrip(Matrix4f mv, ArrayDeque<Sample> samples, Vec3 camPos, long now) {
        Sample[] arr = samples.toArray(new Sample[0]);
        int n = arr.length;
        if (n < 2) return;

        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < n; i++) {
            Sample s = arr[i];
            float ageFrac = 1.0F - Mth.clamp((now - s.nanos) / (float) SAMPLE_LIFE_NANOS, 0.0F, 1.0F);
            float idxFrac = i / (float) (n - 1); // 0 at tail, 1 at live wingtip
            // Taper smoothly to zero at tail and softly at the very leading edge.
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
                side = new Vec3(0.0, 1.0, 0.0);
            } else {
                side = side.scale(hw / Math.sqrt(sideLenSq));
            }

            float rx = (float) (s.pos.x - camPos.x);
            float ry = (float) (s.pos.y - camPos.y);
            float rz = (float) (s.pos.z - camPos.z);
            float sx = (float) side.x;
            float sy = (float) side.y;
            float sz = (float) side.z;

            // Soft cool-white wind vapour tint.
            bb.addVertex(mv, rx - sx, ry - sy, rz - sz).setColor(0.95F, 0.98F, 1.0F, a);
            bb.addVertex(mv, rx + sx, ry + sy, rz + sz).setColor(0.95F, 0.98F, 1.0F, a);
        }

        MeshData mesh = bb.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }
}
