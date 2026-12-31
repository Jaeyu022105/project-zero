package com.projectzero.client.farview;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.client.sea.swell.ClientSwell;
import com.projectzero.client.sea.swell.SeaSheet;
import com.projectzero.client.sky.SkyState;
import com.projectzero.client.water.WaterLook;
import com.projectzero.config.ClientConfig;
import com.projectzero.farview.FarTile;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the far land (DESIGN-DOCUMENT §43), right after the solid blocks of the real chunks and only where the sky is
 * still open between them. It has a picture and a depth of its own, because the game's depth ends at four times the view
 * distance; the picture is then laid over the sky. The clouds ask {@link #depth()} for how far the land behind them is.
 * With it on, the game's fog moves out to where the land ends, and the haze grows evenly over both.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FarRenderer {
    private FarRenderer() {}

    private static final float NEAR = 6F;
    private static final double WRAP = 4096;

    /** For tiles in one piece, and for those with a part missing. */
    private static @Nullable ShaderInstance land, cut;
    private static @Nullable ShaderInstance lay, cover;
    private static @Nullable RenderTarget target;
    private static final List<FarView.Piece> DRAW = new ArrayList<>();
    static int drawn, corners;
    /** What a frame costs the processor, evened out. */
    static double nanos;
    private static boolean shown;
    private static float far;

    @Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void onShaders(RegisterShadersEvent event) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("far_land"), FarMesher.FORMAT), s -> cut = s);
                event.registerShader(new ShaderInstance(whole(event.getResourceProvider()), ProjectZero.id("far_land_whole"), FarMesher.FORMAT), s -> land = s);
                event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("far_cover"),
                        DefaultVertexFormat.POSITION), s -> cover = s);
                event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("far_box"),
                        DefaultVertexFormat.POSITION), s -> FarHidden.shader = s);
                event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("far_lay"),
                        DefaultVertexFormat.POSITION), s -> lay = s);
            } catch (IOException | RuntimeException e) {
                ProjectZero.LOGGER.warn("Far view: its shaders did not load, far land stays off", e);
            }
        }

        /** Answers for far_land_whole with far_land, less the lines that cut parts of it away. */
        private static ResourceProvider whole(ResourceProvider from) {
            return at -> {
                if (!at.getPath().contains("far_land_whole")) return from.getResource(at);
                return from.getResource(at.withPath(p -> p.replace("far_land_whole", "far_land"))).map(r -> new Resource(r.source(), () -> {
                    try (var in = r.open()) {
                        String s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        s = s.replaceAll("(?s)// CUT>.*?// <CUT", "").replace("projectzero:far_land\"", "projectzero:far_land_whole\"");
                        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
                    }
                }));
            };
        }

        @SubscribeEvent
        public static void onReload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) m -> FarView.repaint());
        }
    }

    // ---------------------------------------------------------------- what the clouds ask

    /** The far land's depth texture of this frame, 0 for none. */
    public static int depth() { return shown && target != null ? target.getDepthTextureId() : 0; }

    /** Turns that depth into blocks: {@code b / (a - (2 * depth - 1))}. */
    public static float depthA() { return (far + NEAR) / (far - NEAR); }

    public static float depthB() { return 2 * far * NEAR / (far - NEAR); }

    /** Blocks over which the air at sea level takes most of the colour out of the land. */
    public static float haze() {
        float h = Mth.lerp(SkyState.dusk, 2600F, 2200F);
        h = Mth.lerp(SkyState.rain, h, 1000F);
        return Mth.lerp(SkyState.thunder, h, 600F) / Math.max(0.05F, ClientConfig.FAR_VIEW_HAZE.get().floatValue());
    }

    // ---------------------------------------------------------------- fog

    private static boolean moved;

    /** Before everything else that shapes the fog: it starts from the end of the land, not of the chunks. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFogFirst(ViewportEvent.RenderFog event) {
        moved = false;
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE) return;
        float s = FarView.strength((float) event.getPartialTick());
        float view = Minecraft.getInstance().gameRenderer.getRenderDistance();
        // blindness, boss fog and the like have already drawn it in: leave those
        if (s <= 0 || event.getFarPlaneDistance() < view * 0.99F) return;
        float end = (float) FarView.reach() * 1.6F;
        end = between(SkyState.rain, end, Math.min(end, 3400F));
        end = between(SkyState.thunder, end, Math.min(end, 1900F));
        end = Math.max(view, end);
        event.setNearPlaneDistance(between(s, event.getNearPlaneDistance(), end * 0.62F));
        event.setFarPlaneDistance(between(s, event.getFarPlaneDistance(), end));
        moved = true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onFogLast(ViewportEvent.RenderFog event) {
        if (moved && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN) event.setCanceled(true);
    }

    /** From a to b in even steps of ratio, for distances of very different size; the plain way when they are alike. */
    public static float between(float t, float a, float b) {
        t = Mth.clamp(t, 0F, 1F);
        if (a <= 0 || b <= 0 || Math.max(a, b) < 8 * Math.min(a, b)) return Mth.lerp(t, a, b);
        return a * (float) Math.pow(b / a, t);
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) shown = false;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) return;
        long began = System.nanoTime();
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        FarView.upload();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false), s = FarView.strength(partial);
        Camera camera = event.getCamera();
        if (level == null || s <= 0 || land == null || cut == null || lay == null || cover == null || FarMask.texture() == 0 || camera.getFluidInCamera() != FogType.NONE) return;
        // the terrain's fog comes only after this stage; the far land must fade by the same one
        float view = Math.max(mc.gameRenderer.getRenderDistance(), 32F);
        Vec3 cam = camera.getPosition();
        boolean foggy = level.effects().isFoggyAt(Mth.floor(cam.x), Mth.floor(cam.z)) || mc.gui.getBossOverlay().shouldCreateWorldFog();
        float skyStart = RenderSystem.getShaderFogStart(), skyEnd = RenderSystem.getShaderFogEnd();
        var skyShape = RenderSystem.getShaderFogShape();
        FogRenderer.setupFog(camera, FogRenderer.FogMode.FOG_TERRAIN, view, foggy, partial);
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(skyStart);
        RenderSystem.setShaderFogEnd(skyEnd);
        RenderSystem.setShaderFogShape(skyShape);
        if (fogEnd < view * 0.8F) return;          // too thick to see any of it

        float reach = (float) FarView.reach();
        far = Math.max(reach * 1.5F, 1000F);
        Matrix4f view4 = event.getPoseStack();
        Matrix4f proj = new Matrix4f(RenderSystem.getProjectionMatrix());
        // the game's own projection with the depth stretched to the end of the land
        proj.m02(depthA() * proj.m03()).m12(depthA() * proj.m13()).m22(depthA() * proj.m23()).m32(depthA() * proj.m33() - depthB());

        DRAW.clear();
        FarView.eachRoot(cam, (lv, x, z) -> FarView.collect(lv, x, z, cam, null, DRAW));
        Frustum frustum = new Frustum(view4, proj);
        frustum.prepare(cam.x, cam.y, cam.z);
        DRAW.removeIf(t -> {
            FarView.touch(t.tile());
            return t.tile().high < t.tile().low || FarMask.hides(t.x(), t.z(), t.span())
                    || !frustum.isVisible(new AABB(t.x(), t.tile().low, t.z(), t.x() + t.span(), t.tile().high, t.z() + t.span()));
        });
        drawn = DRAW.size();
        corners = 0;
        if (DRAW.isEmpty()) return;
        // nearest first, so that hills hide what is behind them before it costs anything
        DRAW.sort(java.util.Comparator.comparingDouble(p ->
                Math.max(Math.abs(p.x() + p.span() / 2.0 - cam.x), Math.abs(p.z() + p.span() / 2.0 - cam.z)) - p.span() / 2.0));

        RenderTarget main = mc.getMainRenderTarget();
        if (target == null || target.width != main.width || target.height != main.height) {
            if (target != null) target.destroyBuffers();
            target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            target.setClearColor(0F, 0F, 0F, 0F);
            target.setFilterMode(9728); // GL_NEAREST
            target.enableStencil();
        }
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        cover(main);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();

        mc.gameRenderer.lightTexture().turnOnLightLayer();
        int light = RenderSystem.getShaderTexture(2);
        mc.gameRenderer.lightTexture().turnOffLightLayer();
        float[] fog = RenderSystem.getShaderFogColor();
        Vec3 sky = level.getSkyColor(cam, partial);
        List<FarView.Piece> whole = new ArrayList<>(DRAW.size()), parts = new ArrayList<>();
        FarHidden.nextFrame();
        for (FarView.Piece p : DRAW) if (!FarHidden.is(p.tile())) (p.span() == FarTile.span(FarTile.level(p.tile().key)) && FarMask.clearOf(p.x(), p.z(), p.span(), 1) ? whole : parts).add(p);
        // the cut ones are the nearest, and hide the most
        for (int k = 0; k < 2; k++) {
            ShaderInstance sh = k == 0 ? cut : land;
            List<FarView.Piece> pieces = k == 0 ? parts : whole;
            if (pieces.isEmpty()) continue;
            sh.setSampler("LightMap", light);
            sh.setSampler("Mask", FarMask.texture());
            sh.setSampler("Pictures", FarPictures.texture());
            sh.safeGetUniform("ModelViewMat").set(view4);
            sh.safeGetUniform("ProjMat").set(proj);
            sh.safeGetUniform("FogCol").set(fog[0], fog[1], fog[2]);
            sh.safeGetUniform("SkyCol").set((float) sky.x, (float) sky.y, (float) sky.z);
            sh.safeGetUniform("Fog").set(fogStart, fogEnd, view, haze());
            sh.safeGetUniform("Air").set((float) cam.y - level.getSeaLevel(), 500F);
            sh.safeGetUniform("Edge").set(reach * 0.82F, reach);
            sh.safeGetUniform("MaskAt").set((float) (FarMask.x0 * 16.0 - cam.x), (float) (FarMask.z0 * 16.0 - cam.z), FarMask.SIZE * 16F);
            sh.safeGetUniform("LightDir").set(SkyState.LIGHT_DIR.x, SkyState.LIGHT_DIR.y, SkyState.LIGHT_DIR.z);
            sh.safeGetUniform("Sun").set((1F - 0.8F * SkyState.rain) * (0.35F + 0.65F * SkyState.day), SkyState.dusk);
            sh.safeGetUniform("Night").set(1F - SkyState.day);
            // lit like the moving sea near by
            var swell = ClientSwell.sea();
            WaterLook.light(sh, level, cam, partial);
            if (swell != null) SeaSheet.look(sh, swell, level, cam, partial);
            sh.safeGetUniform("Waves").set(swell == null ? 0F : 1F);
            sh.apply();
            draw(sh, pieces, cam);
            sh.clear();
        }
        FarHidden.ask(DRAW, cam, view4, proj);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        RenderSystem.stencilMask(255);
        VertexBuffer.unbind();

        main.bindWrite(true);
        lay.setSampler("Land", target.getColorTextureId());
        lay.safeGetUniform("Strength").set(s);
        // at the very back: only where nothing stands yet
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        everywhere(lay, 1F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        shown = true;
        nanos += (System.nanoTime() - began - nanos) * 0.05;
    }

    /** Marks in the stencil where the real chunks stand already: hidden land is then left out before it costs anything. */
    private static void cover(RenderTarget main) {
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        RenderSystem.stencilMask(255);
        RenderSystem.clearStencil(0);
        RenderSystem.clear(GL11.GL_STENCIL_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.stencilFunc(GL11.GL_ALWAYS, 1, 255);
        RenderSystem.stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_REPLACE);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.disableBlend();
        cover.setSampler("Near", main.getDepthTextureId());
        everywhere(cover, 0F);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.stencilFunc(GL11.GL_EQUAL, 0, 255);
        RenderSystem.stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
        RenderSystem.stencilMask(0);
    }

    private static void everywhere(ShaderInstance with, float z) {
        RenderSystem.setShader(() -> with);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(-1F, -1F, z);
        b.addVertex(1F, -1F, z);
        b.addVertex(1F, 1F, z);
        b.addVertex(-1F, 1F, z);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void draw(ShaderInstance sh, List<FarView.Piece> pieces, Vec3 cam) {
        Uniform at = sh.getUniform("TileAt"), grain = sh.getUniform("TileGrain"), only = sh.getUniform("Only");
        for (FarView.Piece p : pieces) {
            FarView.Tile t = p.tile();
            if (at != null) {
                at.set((float) (t.x() - cam.x), (float) -cam.y, (float) (t.z() - cam.z), FarTile.cell(FarTile.level(t.key)));
                at.upload();
            }
            if (grain != null) {
                grain.set((float) (t.x() - Math.floor(t.x() / WRAP) * WRAP), (float) (t.z() - Math.floor(t.z() / WRAP) * WRAP));
                grain.upload();
            }
            if (only != null) {
                // the whole tile keeps what reaches a little over its edge
                float x = (float) (p.x() - cam.x), z = (float) (p.z() - cam.z), over = p.span() < FarTile.span(FarTile.level(t.key)) ? 0F : 64F;
                only.set(x - over, z - over, x + p.span() + over, z + p.span() + over);
                only.upload();
            }
            t.mesh.bind();
            draw(t, cam);
        }
    }

    /** Only the faces of a tile that can be turned this way: about half of them. */
    private static void draw(FarView.Tile t, Vec3 cam) {
        double x = t.x(), z = t.z(), span = FarTile.span(FarTile.level(t.key));
        var index = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS).type();
        int from = -1;
        for (int g = 0; g <= 6; g++) {
            boolean seen = switch (g) {
                case 0 -> cam.y >= t.low || FarTile.level(t.key) >= FarMesher.SLOPES;
                case 1 -> cam.y <= t.high;
                case 2 -> cam.z <= z + span;
                case 3 -> cam.z >= z;
                case 4 -> cam.x <= x + span;
                case 5 -> cam.x >= x;
                default -> false;
            };
            int start = g == 0 ? 0 : t.ends[g - 1];
            if (seen && from < 0) from = start;
            if (seen || from < 0) continue;
            if (start > from) {
                // six numbers for every four corners
                GL11.glDrawElements(GL11.GL_TRIANGLES, (start - from) / 4 * 6, index.asGLType, from / 4 * 6L * index.bytes);
                corners += start - from;
            }
            from = -1;
        }
    }

    @SubscribeEvent
    public static void onDebug(CustomizeGuiOverlayEvent.DebugText event) {
        if (Minecraft.getInstance().getDebugOverlay().showDebugScreen() && shown && event.getSide() == CustomizeGuiOverlayEvent.DebugText.Side.Left) event.getText().add(FarView.report());
    }
}
