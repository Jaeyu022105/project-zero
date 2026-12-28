package com.projectzero.client.sea.swell;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.sea.ship.ShipEntity;
import com.projectzero.client.farview.FarRenderer;
import com.projectzero.client.water.WaterLook;
import com.projectzero.sea.swell.SeaCover;
import com.projectzero.sea.swell.SeaService;
import com.projectzero.sea.swell.SwellRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.io.IOException;
import java.util.List;

/**
 * Draws the moving sea (DESIGN-DOCUMENT §36l): one sheet of water round the camera, fine near it and coarse far away,
 * bent into waves on the graphics card ({@code shaders/core/swell}). It lies over the sea's blocks and fades into them
 * toward the shore and up the rivers, so no block changes and the edge doesn't show. What water looks like is the same for both
 * ({@code client/water/WaterLook}, {@code shaders/include/water.glsl}).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SeaSheet {
    private SeaSheet() {}

    /** Grid steps in blocks and how far out each goes. Every reach is a multiple of the next step. */
    private static final int[] STEP = {1, 2, 4, 8}, REACH = {48, 112, 240, 560};
    /** The sheet moves with the camera in jumps of this, so its corners stay on the same spots of the sea. */
    private static final int SNAP = 8;
    /** Cells of the cover texture; it wraps round, and holds as far as anyone sees. */
    private static final int COVER = 256, COVER_BLOCKS = COVER * SeaCover.CELL;

    private static ShaderInstance shader;
    private static VertexBuffer mesh;
    private static DynamicTexture cover, shore;
    /** Which chunk each part of {@link #shore} shows, and which of its versions. */
    private static final long[] SHORE = new long[(COVER / 4) * (COVER / 4)];
    private static final int[] SHORE_VERSION = new int[SHORE.length];
    /** Rows of the cover with sea in them, and rows still to look at before all of them are known to be up to date. */
    private static final java.util.BitSet SEA = new java.util.BitSet(COVER / 4);
    private static int readAt, stale;
    private static long middle;
    static final float[] DEEP = {0.03F, 0.12F, 0.2F};

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("swell"), DefaultVertexFormat.POSITION), s -> shader = s);
        } catch (IOException | RuntimeException ex) {
            ProjectZero.LOGGER.warn("Sea: could not load the wave shader; the sea lies flat", ex);
        }
    }

    static boolean wanted(SeaService.Sea sea, Vec3 cam) {
        return shader != null && cam.y > sea.cover.still() - 24 - sea.swell.whirl.depth * sea.swell.whirl.open;
    }

    /** Land came in or changed: look at every row again soon. */
    static void stale() { stale = COVER / 4; }

    /** Copies the depth and openness of the loaded sea into a texture, a few rows of chunks a tick. */
    static void readCover(SeaService.Sea sea, Vec3 cam) {
        boolean first = cover == null;
        if (first) {
            cover = new DynamicTexture(new NativeImage(NativeImage.Format.RGBA, COVER, COVER, true));
            repeat(cover);
            shore = new DynamicTexture(new NativeImage(NativeImage.Format.RGBA, COVER_BLOCKS, COVER_BLOCKS, false));
            NativeImage all = shore.getPixels();
            if (all != null) all.fillRect(0, 0, COVER_BLOCKS, COVER_BLOCKS, -1);
            shore.upload();
            java.util.Arrays.fill(SHORE, Long.MIN_VALUE);
        }
        NativeImage img = cover.getPixels();
        if (img == null) return;
        int far = Math.min(COVER / 8 - 1, Minecraft.getInstance().options.getEffectiveRenderDistance() + 1);
        int mx = Mth.floor(cam.x) >> 4, mz = Mth.floor(cam.z) >> 4, rows = COVER / 4;
        long here = net.minecraft.world.level.ChunkPos.asLong(mx, mz);
        if (here != middle) {
            middle = here;
            stale = rows;
        }
        boolean changed = false;
        // rows by their place in the world, so every one comes round in turn however the camera moves
        for (int n = stale > 0 ? 8 : 2; n > 0; n--) {
            boolean seen = false, news = false;
            readAt = (readAt + 1) % rows;
            int cz = mz + Math.floorMod(readAt - mz + rows / 2, rows) - rows / 2;
            for (int cx = mx - rows / 2; cx < mx + rows / 2; cx++) {
                SeaCover.Tile t = beyond(cx - mx, cz - mz, far) ? null : sea.cover.tile(cx, cz);
                shore(cx, cz, t);
                for (int i = 0; i < 16; i++) {
                    int px = Math.floorMod(cx * 4 + (i & 3), COVER), pz = Math.floorMod(cz * 4 + (i >> 2), COVER);
                    // no sea drawn, but deep and open: else the sheet's edge, where the far sea goes on, gets a shore's foam
                    int rgba = 0xFF00FFFF;
                    if (t != null) {
                        rgba = colour(t, i);
                        seen |= t.wet[i] && t.sea[i] > 0;
                    } else {
                        // the first chunk beyond goes on as the last one ends, with water in its first cell: the coarse sheet
                        // blends that far, and a dark rim would show along its edge
                        for (int d = 0; d < 4; d++) {
                            int dx = d == 0 ? -1 : d == 1 ? 1 : 0, dz = d == 2 ? -1 : d == 3 ? 1 : 0;
                            SeaCover.Tile next = beyond(cx + dx - mx, cz + dz - mz, far) ? null : sea.cover.tile(cx + dx, cz + dz);
                            if (next == null) continue;
                            int x = i & 3, z = i >> 2, off = dx < 0 ? x : dx > 0 ? 3 - x : dz < 0 ? z : 3 - z;
                            rgba = colour(next, dx != 0 ? z * 4 + (dx < 0 ? 3 : 0) : (dz < 0 ? 12 : 0) + x);
                            if (off > 0) rgba &= 0xFF00FFFF;
                            break;
                        }
                    }
                    if (img.getPixelRGBA(px, pz) == rgba) continue;
                    img.setPixelRGBA(px, pz, rgba);
                    news = true;
                }
            }
            SEA.set(readAt, seen);
            changed |= news;
            stale = news ? rows : Math.max(0, stale - 1);
        }
        if (changed || first) WaterLook.upload(cover);
    }

    /** Notes which blocks of a chunk have the sea's water; where nothing is known, all of them. */
    private static void shore(int cx, int cz, SeaCover.Tile t) {
        int side = COVER / 4, px = Math.floorMod(cx, side), pz = Math.floorMod(cz, side), slot = pz * side + px;
        long at = t == null ? Long.MIN_VALUE : net.minecraft.world.level.ChunkPos.asLong(cx, cz);
        int version = t == null ? 0 : t.version;
        NativeImage img = shore.getPixels();
        if (img == null || SHORE[slot] == at && SHORE_VERSION[slot] == version) return;
        SHORE[slot] = at;
        SHORE_VERSION[slot] = version;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) img.setPixelRGBA(px * 16 + x, pz * 16 + z, t == null || (t.water[z] >> x & 1) != 0 ? -1 : 0);
        }
        shore.bind();
        img.upload(0, px * 16, pz * 16, px * 16, pz * 16, 16, 16, false, false);
    }

    private static boolean beyond(int dx, int dz, int far) { return Math.abs(dx) > far || Math.abs(dz) > far; }

    /** Red how freely it moves, green how deep it is, blue whether there is water at all, alpha how much of that is sea. */
    private static int colour(SeaCover.Tile t, int i) {
        return (int) (t.sea[i] * 255F) << 24 | (t.wet[i] ? 0xFF0000 : 0) | (int) (t.depth[i] * 255F / SeaCover.DEEPEST) << 8 | (int) (t.open[i] * 255F + 0.5F);
    }

    static void repeat(DynamicTexture t) { WaterLook.repeat(t.getId()); }

    /** 0 dark to 1 day, never quite dark: the moon and stars leave something on the water. */
    static float daylight(ClientLevel level, float partial) {
        float day = Mth.clamp((level.getSkyDarken(partial) - 0.2F) / 0.8F, 0F, 1F);
        return Mth.lerp(day, 0.09F + 0.05F * level.getMoonBrightness(), 1F);
    }

    /**
     * Hands a shader what the sea looks like: its waves, colours and light. The far land's shader draws the same sea on where
     * this sheet ends (client/farview).
     */
    public static void look(ShaderInstance shader, SeaService.Sea sea, ClientLevel level, Vec3 cam, float partial) {
        double ox = Math.floor(cam.x / SNAP) * SNAP, oz = Math.floor(cam.z / SNAP) * SNAP;

        double was = sea.swell.time;
        sea.swell.set(Mth.lerp(partial, sea.roughBefore, sea.rough), sea.share, ClientSwell.clock(partial));
        Matrix4f[] waves = {new Matrix4f(), new Matrix4f()};
        for (int i = 0; i < SwellRules.WAVES; i++) {
            double k = 2 * Math.PI / SwellRules.LENGTH[i];
            double p0 = sea.swell.phase(i, ox, oz), px = sea.swell.phase(i, ox + 1, oz) - p0, pz = sea.swell.phase(i, ox, oz + 1) - p0;
            double turn = p0 - Math.floor(p0 / (2 * Math.PI)) * 2 * Math.PI;
            Matrix4f m = waves[i >> 2];
            m.setRowColumn(0, i & 3, (float) px);
            m.setRowColumn(1, i & 3, (float) pz);
            m.setRowColumn(2, i & 3, (float) turn);
            m.setRowColumn(3, i & 3, (float) sea.swell.amp[i]);
        }
        float lift = (float) sea.swell.lift, soft = (float) sea.swell.soft;
        shader.safeGetUniform("Crest").set((float) sea.swell.steep, (float) sea.swell.breaks);
        sea.swell.set(sea.rough, sea.share, was);

        colours(level, cam, sea.rough);
        WaterLook.light(shader, level, cam, partial);
        shader.safeGetUniform("WaveA").set(waves[0]);
        shader.safeGetUniform("WaveB").set(waves[1]);
        shader.safeGetUniform("Shape").set(lift, soft, (float) SwellRules.PINCH, sea.rough);
        shader.safeGetUniform("Origin").set((float) Mth.positiveModulo(ox, COVER_BLOCKS), (float) Mth.positiveModulo(oz, COVER_BLOCKS),
                (float) COVER_BLOCKS, FoamMap.BLOCKS);
        shader.safeGetUniform("Eye").set((float) (cam.x - ox), (float) (cam.y - sea.cover.still()), (float) (cam.z - oz));
    }

    /** Tells the blocks' water where the sheet will lie, which is all the look of the sea there. */
    public static void over(ShaderInstance blocks, RenderLevelStageEvent event) {
        SeaService.Sea sea = ClientSwell.sea();
        Vec3 cam = event.getCamera().getPosition();
        boolean drawn = sea != null && cover != null && !SEA.isEmpty() && wanted(sea, cam);
        blocks.setSampler("Cover", cover == null ? 0 : cover.getId());
        blocks.safeGetUniform("Sheet").set(drawn ? (float) (sea.cover.still() - cam.y) : 0F, drawn ? REACH[REACH.length - 1] - SNAP : 0F, (float) COVER_BLOCKS);
    }

    static void render(SeaService.Sea sea, RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Vec3 cam = event.getCamera().getPosition();
        if (level == null || cover == null || SEA.isEmpty() || !wanted(sea, cam)) return;
        if (mesh == null) build();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        double ox = Math.floor(cam.x / SNAP) * SNAP, oz = Math.floor(cam.z / SNAP) * SNAP;

        look(shader, sea, level, cam, partial);
        shader.setSampler("Cover", cover.getId());
        shader.setSampler("Shore", shore.getId());
        shader.setSampler("Tint", WaterLook.tints());
        mc.gameRenderer.lightTexture().turnOnLightLayer();
        shader.setSampler("LightMap", RenderSystem.getShaderTexture(2));
        mc.gameRenderer.lightTexture().turnOffLightLayer();
        WaterLook.apply(shader, event);
        int land = FarRenderer.depth();
        shader.setSampler("Land", land != 0 ? land : cover.getId());
        shader.safeGetUniform("Far").set(land != 0 ? FarRenderer.depthA() : 0F, FarRenderer.depthB());
        shader.setSampler("Foam", FoamMap.id());
        com.projectzero.sea.swell.Whirl w = sea.swell.whirl;
        shader.safeGetUniform("Whirl").set((float) (w.x - ox), (float) (w.z - oz), (float) w.radius, Mth.lerp(partial, w.openBefore, w.open));
        shader.safeGetUniform("Spin").set((float) w.depth, (float) (w.turned + (partial - 1) * (0.02 + 0.05 * w.open)), w.hole);

        float ringAge = w.ringAge < 0 ? -1 : w.ringAge + partial - 1;
        shader.safeGetUniform("Ring").set((float) (com.projectzero.sea.swell.Whirl.RING_START + com.projectzero.sea.swell.Whirl.RING_SPEED * ringAge), (float) w.ringCrest());

        hulls(level, cam, partial);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        // where the sea lies still the sheet is on the very face of the blocks' water, and has to win
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1F, -4F);
        FogRenderer.levelFogColor();
        Matrix4f view = new Matrix4f(event.getPoseStack()).translate((float) (ox - cam.x), (float) (sea.cover.still() - cam.y), (float) (oz - cam.z));
        mesh.bind();
        mesh.drawWithShader(view, event.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.polygonOffset(0F, 0F);
        RenderSystem.disablePolygonOffset();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** Cuts the sheet out of the hull the eye is in, or whoever sits there would sit in water. Seen from outside, the lid over
     *  a ship's mouth does that ({@code ShipRenderer}), and a cut would show under a stem that lifts out of a wave. */
    private static void hulls(ClientLevel level, Vec3 cam, float partial) {
        Matrix4f hulls = new Matrix4f().zero();
        float[] slim = {1, 1, 1, 1};
        List<ShipEntity> near = level.getEntitiesOfClass(ShipEntity.class, AABB.ofSize(cam, 32, 16, 32));
        near.removeIf(s -> {
            Vec3 d = cam.subtract(s.getPosition(partial));
            double a = Math.toRadians(s.getViewYRot(partial)), z = d.z * Math.cos(a) - d.x * Math.sin(a), x = d.x * Math.cos(a) + d.z * Math.sin(a);
            return Math.abs(z) > s.kind.length * 0.5 || Math.abs(x) > s.halfWidth(z) + 0.1 || d.y < s.kind.draft || d.y > s.kind.side + 3;
        });
        for (int i = 0; i < 4; i++) {
            if (i >= near.size()) {
                hulls.setRowColumn(0, i, 1.0E6F);
                hulls.setRowColumn(2, i, 1F);
                continue;
            }
            ShipEntity s = near.get(i);
            Vec3 at = s.getPosition(partial);
            double a = Math.toRadians(s.getViewYRot(partial)), half = s.kind.length * 0.468;
            hulls.setRowColumn(0, i, (float) (at.x - cam.x));
            hulls.setRowColumn(1, i, (float) (at.z - cam.z));
            hulls.setRowColumn(2, i, (float) (-Math.sin(a) / half));
            hulls.setRowColumn(3, i, (float) (Math.cos(a) / half));
            slim[i] = (float) (half / (s.kind.beam * 0.5));
        }
        shader.safeGetUniform("Hulls").set(hulls);
        shader.safeGetUniform("Slim").set(slim[0], slim[1], slim[2], slim[3]);
    }

    /** The sea takes its colour from the biome's water: near black far out, clear and bright over a near floor. */
    private static void colours(ClientLevel level, Vec3 cam, float rough) {
        int c = level.getBiome(BlockPos.containing(cam.x, level.getSeaLevel(), cam.z)).value().getWaterColor();
        float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, b = (c & 255) / 255F;
        // a storm takes the blue out of it and leaves green and grey
        float q = rough * 0.75F;
        ease(DEEP, Mth.lerp(q, 0.02F + r * 0.10F, 0.05F), Mth.lerp(q, 0.09F + g * 0.42F, 0.19F), Mth.lerp(q, 0.12F + b * 0.36F, 0.19F));
    }

    private static void ease(float[] c, float r, float g, float b) {
        c[0] += (r - c[0]) * 0.02F;
        c[1] += (g - c[1]) * 0.02F;
        c[2] += (b - c[2]) * 0.02F;
    }

    // ------------------------------------------------------------------ the sheet

    /**
     * Rings of squares, each ring twice as coarse as the one inside it. A corner in the middle of a coarser neighbour's
     * edge says so in its y (1 along x, 2 along z), and the shader puts it on that edge: no cracks.
     */
    private static void build() {
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int r = 0; r < STEP.length; r++) {
            int s = STEP[r], out = REACH[r], in = r == 0 ? 0 : REACH[r - 1];
            for (int z = -out; z < out; z += s) {
                for (int x = -out; x < out; x += s) {
                    if (x >= -in && x < in && z >= -in && z < in) continue;
                    corner(buf, x, z, s, out);
                    corner(buf, x, z + s, s, out);
                    corner(buf, x + s, z + s, s, out);
                    corner(buf, x + s, z, s, out);
                }
            }
        }
        mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
        mesh.bind();
        mesh.upload(buf.buildOrThrow());
        VertexBuffer.unbind();
    }

    private static void corner(BufferBuilder buf, int x, int z, int s, int out) {
        float y = 0;
        if (Math.abs(z) == out && Math.floorMod(x, 2 * s) != 0) y = s;
        else if (Math.abs(x) == out && Math.floorMod(z, 2 * s) != 0) y = -s;
        buf.addVertex(x, y, z);
    }
}
