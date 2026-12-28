package com.projectzero.client.water;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.projectzero.ProjectZero;
import com.projectzero.client.sky.SkyState;
import com.projectzero.config.ClientConfig;
import com.projectzero.sea.swell.SeaKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;

/**
 * What every water surface needs to look like water (DESIGN-DOCUMENT §36l): a copy of the picture without water, to look
 * through it and to mirror in it, the wind's ripples, and what kind of water lies in each chunk. The drawing is in
 * {@code shaders/include/water.glsl}; it is used by the blocks' water ({@code minecraft:rendertype_translucent}, which the
 * mod replaces) and by the moving sea over it ({@code projectzero:swell}).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WaterLook {
    private WaterLook() {}

    /** Patterns repeat within this many blocks, and the textures of chunks wrap round after it. */
    public static final int WRAP = 1024;
    private static final int CHUNKS = WRAP / 16;

    private static RenderTarget scene;
    private static boolean copied;
    private static DynamicTexture kinds, tints;
    private static final long[] SLOT = new long[CHUNKS * CHUNKS];
    private static int row;
    private static boolean dirty;
    /** How far the wind has pushed the ripples, in blocks. */
    private static double driftX, driftZ, lastX, lastZ;
    private static Boolean shaderMod;

    static { Arrays.fill(SLOT, Long.MIN_VALUE); }

    public static WaterQuality quality() {
        if (shaderMod == null) shaderMod = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
        return shaderMod ? WaterQuality.OFF : ClientConfig.WATER_QUALITY.get();
    }

    /** Whether what is under water can really be seen through it this frame. */
    public static boolean clear() { return copied; }

    // ------------------------------------------------------------------ what lies where

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) return;
        lastX = driftX;
        lastZ = driftZ;
        double speed = 0.055 + level.getRainLevel(1F) * 0.04 + level.getThunderLevel(1F) * 0.06;
        driftX += SkyState.windDirX * speed;
        driftZ += SkyState.windDirZ * speed;
        // every pattern moves by a whole number of quarters of this, so nothing jumps here
        if (Math.abs(driftX) >= 4 * WRAP) lastX -= Math.signum(driftX) * 4 * WRAP;
        if (Math.abs(driftX) >= 4 * WRAP) driftX -= Math.signum(driftX) * 4 * WRAP;
        if (Math.abs(driftZ) >= 4 * WRAP) lastZ -= Math.signum(driftZ) * 4 * WRAP;
        if (Math.abs(driftZ) >= 4 * WRAP) driftZ -= Math.signum(driftZ) * 4 * WRAP;
        chart(level, mc.gameRenderer.getMainCamera().getPosition());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Arrays.fill(SLOT, Long.MIN_VALUE);
        copied = false;
    }

    /** Notes the kind and colour of the water of a few rows of chunks; a chunk is asked once. */
    private static void chart(ClientLevel level, Vec3 cam) {
        if (kinds == null) {
            kinds = wrapped(CHUNKS);
            tints = wrapped(CHUNKS);
        }
        NativeImage kind = kinds.getPixels(), tint = tints.getPixels();
        if (kind == null || tint == null) return;
        int mx = Mth.floor(cam.x) >> 4, mz = Mth.floor(cam.z) >> 4;
        int far = Math.min(CHUNKS / 2 - 1, Minecraft.getInstance().options.getEffectiveRenderDistance() + 1);
        for (int n = 0; n < 4; n++) {
            row = (row + 1) % CHUNKS;
            int cz = mz + Math.floorMod(row - mz + CHUNKS / 2, CHUNKS) - CHUNKS / 2;
            for (int cx = mx - CHUNKS / 2; cx < mx + CHUNKS / 2; cx++) {
                // beyond the loaded land it goes on as at its edge
                int x = Mth.clamp(cx, mx - far, mx + far), z = Mth.clamp(cz, mz - far, mz + far);
                int px = Math.floorMod(cx, CHUNKS), pz = Math.floorMod(cz, CHUNKS), slot = pz * CHUNKS + px;
                long at = ChunkPos.asLong(x, z);
                if (SLOT[slot] == at || !level.hasChunk(x, z)) continue;
                SLOT[slot] = at;
                Holder<Biome> biome = level.getBiome(new BlockPos(x * 16 + 8, level.getSeaLevel(), z * 16 + 8));
                SeaKind k = SeaKind.of(biome);
                int c = biome.value().getWaterColor();
                kind.setPixelRGBA(px, pz, 0xFF000000 | part(k.caps / 2) << 16 | part(k.murk / 4) << 8 | part(k.chop / 2));
                tint.setPixelRGBA(px, pz, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255);
                dirty = true;
            }
        }
        if (!dirty) return;
        dirty = false;
        upload(kinds);
        upload(tints);
    }

    private static int part(float v) { return Mth.clamp(Math.round(v * 255), 0, 255); }

    private static DynamicTexture wrapped(int size) {
        DynamicTexture t = new DynamicTexture(new NativeImage(NativeImage.Format.RGBA, size, size, true));
        upload(t);
        repeat(t.getId());
        return t;
    }

    /** The game's own upload makes a texture coarse again each time. This one stays smooth between its pixels. */
    public static void upload(DynamicTexture t) {
        NativeImage img = t.getPixels();
        if (img == null) return;
        t.bind();
        img.upload(0, 0, 0, 0, 0, img.getWidth(), img.getHeight(), true, false, false, false);
    }

    public static void repeat(int texture) {
        GlStateManager._bindTexture(texture);
        GlStateManager._texParameter(3553, 10242, 10497); // GL_TEXTURE_WRAP_S = GL_REPEAT
        GlStateManager._texParameter(3553, 10243, 10497); // GL_TEXTURE_WRAP_T = GL_REPEAT
    }

    // ------------------------------------------------------------------ the picture without water

    /** Everything solid is drawn, no water yet. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        copied = false;
        ShaderInstance blocks = GameRenderer.getRendertypeTranslucentShader();
        Minecraft mc = Minecraft.getInstance();
        if (blocks == null || mc.level == null) return;
        if (quality() == WaterQuality.OFF || kinds == null) {
            blocks.safeGetUniform("Look").set(0F, 0F);
            return;
        }
        // half clear creatures come after this stage, but have to be in the picture to show through the water
        MultiBufferSource.BufferSource left = mc.renderBuffers().bufferSource();
        left.endLastBatch();
        for (RenderType t : new RenderType[]{Sheets.translucentCullBlockSheet(), Sheets.bannerSheet(), Sheets.shieldSheet(), RenderType.armorEntityGlint(),
                RenderType.glint(), RenderType.glintTranslucent(), RenderType.entityGlint(), RenderType.entityGlintDirect()}) left.endBatch(t);
        RenderTarget main = mc.getMainRenderTarget();
        if (scene == null || scene.width != main.width || scene.height != main.height) {
            if (scene != null) scene.destroyBuffers();
            scene = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) scene.enableStencil();
            scene.setFilterMode(9729); // GL_LINEAR
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                GL30.GL_COLOR_BUFFER_BIT | GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
        main.bindWrite(false);
        copied = true;

        TextureAtlasSprite still = sprite(IClientFluidTypeExtensions.of(Fluids.WATER).getStillTexture());
        TextureAtlasSprite flow = sprite(IClientFluidTypeExtensions.of(Fluids.WATER).getFlowingTexture());
        TextureAtlasSprite side = sprite(IClientFluidTypeExtensions.of(Fluids.WATER).getOverlayTexture());
        blocks.safeGetUniform("Still").set(still.getU0(), still.getV0(), still.getU1(), still.getV1());
        blocks.safeGetUniform("Flow").set(flow.getU0(), flow.getV0(), flow.getU1(), flow.getV1());
        blocks.safeGetUniform("Side").set(side.getU0(), side.getV0(), side.getU1(), side.getV1());
        apply(blocks, event);
        com.projectzero.client.sea.swell.SeaSheet.over(blocks, event);
    }

    private static TextureAtlasSprite sprite(net.minecraft.resources.ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    /** Hands a shader that includes {@code water.glsl} all that it asks for, but for the light. */
    public static void apply(ShaderInstance shader, RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        // not the event's own: Forge hands the view matrix over in its place at one of these stages
        Matrix4f proj = com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix();
        shader.safeGetUniform("Look").set(!copied ? 0F : quality() == WaterQuality.FANCY ? 2F : 1F, Math.max(level.getRainLevel(partial) * 0.5F, level.getThunderLevel(partial)));
        shader.safeGetUniform("ToScreen").set(new Matrix4f(proj).mul(event.getPoseStack()));
        // depth in the buffer is a + b / distance, whatever the bobbing of the view does to the rest of the matrix
        float a = proj.m22() / proj.m23(), b = proj.m32() - a * proj.m33();
        RenderTarget main = mc.getMainRenderTarget();
        shader.safeGetUniform("Lens").set(a, b, 1F / main.width, 1F / main.height);
        shader.safeGetUniform("Cam").set((float) Mth.positiveModulo(cam.x, WRAP), (float) cam.y, (float) Mth.positiveModulo(cam.z, WRAP),
                event.getCamera().getFluidInCamera() == FogType.WATER ? 1F : 0F);
        light(shader, level, cam, partial);
        shader.setSampler("Kinds", kinds == null ? 0 : kinds.getId());
        if (scene != null) {
            shader.setSampler("Scene", scene.getColorTextureId());
            shader.setSampler("SceneDepth", scene.getDepthTextureId());
        }
    }

    /** The part of the look that needs no picture: wind, sky, sun and moon. The far sea is drawn with this alone. */
    public static void light(ShaderInstance shader, ClientLevel level, Vec3 cam, float partial) {
        Vec3 sky = level.getSkyColor(cam, partial);
        float a = level.getSunAngle(partial), sx = -Mth.sin(a), sy = Mth.cos(a);
        boolean moon = sy < -0.05F;
        float shine = moon ? 0.35F * level.getMoonBrightness() * Mth.clamp((-sy - 0.05F) * 6F, 0F, 1F) : Mth.clamp((sy + 0.05F) * 6F, 0F, 1F);
        if (!level.dimensionType().hasSkyLight()) shine = 0F;
        shine *= 1F - level.getRainLevel(partial) * 0.85F;
        shader.setSampler("Ripples", Ripples.id());
        shader.safeGetUniform("SkyCol").set((float) sky.x, (float) sky.y, (float) sky.z);
        shader.safeGetUniform("LightDir").set(moon ? -sx : sx, moon ? -sy : sy, 0.12F);
        shader.safeGetUniform("Drift").set((float) Mth.lerp(partial, lastX, driftX), (float) Mth.lerp(partial, lastZ, driftZ), shine, moon ? 0F : 1F);
    }

    /** The colour of the biomes' water, chunk by chunk. */
    public static int tints() { return tints == null ? 0 : tints.getId(); }
}
