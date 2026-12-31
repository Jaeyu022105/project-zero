package com.projectzero.client.foliage;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.projectzero.ProjectZero;
import com.projectzero.client.sky.SkyState;
import com.projectzero.config.ClientConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Grass, ferns, flowers and leaves that cover the ground round the player, wave in the wind, part under feet and stand up
 * again (DESIGN-DOCUMENT.md §48). Nothing of it is a block: it is drawn on grass, moss and podzol as they are, so it is
 * there in every world. Each 16-block section is one mesh on the graphics card, made once, away from the drawing thread;
 * a frame only names the sections in view. The farther a section is, the fewer of its layers are drawn.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class Foliage {
    private Foliage() {}

    private static final ResourceLocation PICTURES = ProjectZero.id("textures/misc/foliage.png");
    /** Sections are looked for this far above and below the eye. */
    private static final int BELOW = 5, ABOVE = 3;
    /** Chunks looked at in each tick besides the nearest; those round the player are looked at again every {@value #NEAR_TURN} ticks. */
    private static final int CHUNKS_A_TICK = 4, NEAR_TURN = 9;

    private static @Nullable ShaderInstance shader;
    private static @Nullable Boolean shaderMod;

    private static final Map<Long, CoverMesh> MESHES = new HashMap<>();
    private static final Set<Long> MAKING = new HashSet<>();
    private record Done(long key, int era, CoverMesh.Ground ground, CoverMesh.Built built) {}
    private static final ConcurrentLinkedQueue<Done> DONE = new ConcurrentLinkedQueue<>();
    /** Goes up when everything made so far is of no use: another world, another setting. */
    private static int era, layers, reach;
    private static @Nullable ClientLevel world;
    private static int turn, near;
    private static List<int[]> ring = List.of();

    @Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void onRegisterShaders(RegisterShadersEvent event) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("ground_cover"), DefaultVertexFormat.BLOCK), s -> shader = s);
            } catch (IOException | RuntimeException ex) {
                shader = null;
                ProjectZero.LOGGER.warn("Ground cover: could not load its shader, so there will be none", ex);
            }
        }
    }

    static boolean shaderMod() {
        if (shaderMod == null) shaderMod = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
        return shaderMod;
    }

    private static boolean on() {
        return shader != null && !shaderMod() && ClientConfig.FOLIAGE.get() != FoliageDetail.OFF;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) { drop(); }

    private static void drop() {
        era++;
        MESHES.values().forEach(CoverMesh::close);
        MESHES.clear();
        MAKING.clear();
        GroundCover.forget();
        Pressed.clear();
        world = null;
    }

    // ------------------------------------------------------------------ looking at the ground

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        PlantWind.tick(level);
        if (!shaderMod()) Pressed.tick(level, cam);
        if (!on()) {
            if (world != null) drop();
            return;
        }
        int wantLayers = ClientConfig.FOLIAGE.get().layers;
        int wantReach = Math.min(ClientConfig.FOLIAGE_CHUNKS.get(), mc.options.getEffectiveRenderDistance());
        if (level != world || wantLayers != layers || wantReach != reach) {
            drop();
            world = level;
            layers = wantLayers;
            reach = wantReach;
            ring = new ArrayList<>();
            for (int z = -reach; z <= reach; z++) for (int x = -reach; x <= reach; x++) if (x * x + z * z <= reach * reach + 1) ring.add(new int[]{x, z});
            ring.sort(Comparator.comparingInt(a -> a[0] * a[0] + a[1] * a[1]));
            turn = 0;
        }
        int cx = Mth.floor(cam.x) >> 4, cy = Mth.floor(cam.y) >> 4, cz = Mth.floor(cam.z) >> 4;
        int close = Math.min(9, ring.size());
        look(level, cx, cy, cz, ring.get(near++ % close));
        for (int i = 0; i < CHUNKS_A_TICK && MAKING.size() < 24; i++) look(level, cx, cy, cz, ring.get(turn++ % ring.size()));

        if (turn % 40 < CHUNKS_A_TICK) {
            for (Iterator<Map.Entry<Long, CoverMesh>> it = MESHES.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<Long, CoverMesh> e = it.next();
                int dx = Math.abs(SectionPos.x(e.getKey()) - cx), dy = SectionPos.y(e.getKey()) - cy, dz = Math.abs(SectionPos.z(e.getKey()) - cz);
                if (dx <= reach + 2 && dz <= reach + 2 && dy >= -BELOW - 2 && dy <= ABOVE + 2) continue;
                e.getValue().close();
                it.remove();
            }
        }
    }

    private static void look(ClientLevel level, int cx, int cy, int cz, int[] at) {
        int x = cx + at[0], z = cz + at[1];
        LevelChunk chunk = level.getChunkSource().getChunk(x, z, false);
        if (chunk == null) return;
        for (int y = Math.max(level.getMinSection(), cy - BELOW); y <= Math.min(level.getMaxSection() - 1, cy + ABOVE); y++) {
            long key = SectionPos.asLong(x, y, z);
            if (MAKING.contains(key)) continue;
            LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(y));
            CoverMesh old = MESHES.get(key);
            if (!CoverMesh.any(section)) {
                if (old != null) {
                    old.close();
                    MESHES.remove(key);
                }
                continue;
            }
            CoverMesh.Ground ground = CoverMesh.look(level, section, x, y, z);
            if (old != null && old.ground.mark == ground.mark) continue;
            MAKING.add(key);
            int now = era, n = layers;
            Util.backgroundExecutor().execute(() -> DONE.add(new Done(key, now, ground, CoverMesh.build(ground, n))));
        }
    }

    // ------------------------------------------------------------------ drawing

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            PlantWind.prepare(event.getCamera().getPosition());
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) return;
        for (Done d; (d = DONE.poll()) != null; ) {
            if (d.era != era) {
                d.built.bytes().close();
                continue;
            }
            MAKING.remove(d.key);
            CoverMesh old = MESHES.put(d.key, new CoverMesh(d.ground, d.built));
            if (old != null) old.close();
        }
        com.projectzero.client.FrameTimer.mark("mod: before the grass");
        VertexBuffer.unbind();
        ShaderInstance s = shader;
        Minecraft mc = Minecraft.getInstance();
        if (!on() || s == null || MESHES.isEmpty() || mc.level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        float far = reach * 16F;

        mc.gameRenderer.lightTexture().turnOnLightLayer();
        RenderSystem.setShader(() -> s);
        RenderSystem.setShaderTexture(0, PICTURES);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        FogRenderer.levelFogColor();
        PlantWind.apply(s);
        s.safeGetUniform("Reach").set(far);
        s.setDefaultUniforms(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, event.getPoseStack(), event.getProjectionMatrix(), mc.getWindow());
        s.apply();
        com.mojang.blaze3d.shaders.Uniform offset = s.CHUNK_OFFSET;
        for (CoverMesh m : MESHES.values()) {
            if (m.empty()) continue;
            double x = m.ground.x - cam.x, y = m.ground.y - cam.y, z = m.ground.z - cam.z;
            double dx = Math.max(0, Math.max(x, -x - 16)), dz = Math.max(0, Math.max(z, -z - 16)), d = Math.sqrt(dx * dx + dz * dz);
            if (d >= far) continue;
            if (!event.getFrustum().isVisible(new AABB(m.ground.x - 1, m.ground.y, m.ground.z - 1, m.ground.x + 17, m.ground.y + 18, m.ground.z + 17))) continue;
            // the shader sinks a layer into the ground at far * (0.30 .. 1); those are not sent at all
            int n = d <= far * 0.30 ? layers : Math.max(1, Mth.ceil((1 - (d / far - 0.30) / 0.70) * (layers - 1)) + 1);
            if (offset != null) {
                offset.set((float) x, (float) y, (float) z);
                offset.upload();
            }
            m.draw(n);
        }
        if (offset != null) offset.set(0F, 0F, 0F);
        s.clear();
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        mc.gameRenderer.lightTexture().turnOffLightLayer();
        com.projectzero.client.FrameTimer.mark("mod: grass");
    }

    /** Which way the wind blows, for all plants. */
    static float windX() { return SkyState.windDirX; }
    static float windZ() { return SkyState.windDirZ; }
}
