package com.projectzero.client.map;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * The world map as a scale model on a table (DESIGN §40): the land the player has seen stands up in blocks, seen at a
 * slant, with lit tops, shaded sides and the shadows of the hills. Places not explored yet lie under drifting clouds.
 * The land is one mesh per map tile, built again only when the view leaves it or new land is drawn in.
 */
final class MapRelief {
    private static final int TILE = MapTileCache.TILE_BLOCKS;
    private static final int SEA = 63;
    /** Spare land around the window, in pixels, so dragging does not build a new mesh every frame. */
    private static final int MARGIN = 90;
    private static final int MOST_CELLS = 70_000;
    private static final int REBUILD_MILLIS = 400;
    /** Shade of a wall by the way it faces: north, south, west, east. The light comes from the north-west. */
    private static final float[] WALL = {0.86F, 0.62F, 0.78F, 0.54F};
    private static final float SHADOW = 0.70F;
    private static final int SHADOW_STEPS = 5;
    private static final int CLOUD_PIXELS = 7;

    static final float LEAST_TILT = 25F, MOST_TILT = 80F;

    /** Turn of the model and how far the eye looks down on it (90 is straight from above), in degrees. */
    float yaw = 0F, tilt = 48F;
    private double centerX, centerZ, scale;
    private float originX, originY, width, height;
    private float ground = Float.NaN;
    private float sinYaw, cosYaw = 1F, sinTilt, cosTilt, lift;

    private record Piece(ResourceLocation texture, VertexBuffer mesh) {}
    private final List<Piece> pieces = new ArrayList<>();
    private int meshMinX, meshMaxX, meshMinZ, meshMaxZ, meshCell, meshRevision = -1;
    private long builtAt;

    /** Sets the view: window in GUI pixels, the world place in its middle, pixels per block. */
    void look(float x, float y, float w, float h, double centerX, double centerZ, double scale) {
        this.originX = x + w / 2F;
        this.originY = y + h / 2F;
        this.width = w;
        this.height = h;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.scale = scale;
        sinYaw = Mth.sin(yaw * Mth.DEG_TO_RAD);
        cosYaw = Mth.cos(yaw * Mth.DEG_TO_RAD);
        sinTilt = Mth.sin(tilt * Mth.DEG_TO_RAD);
        cosTilt = Mth.cos(tilt * Mth.DEG_TO_RAD);
        // From far off real heights would look flat, so they are drawn taller the farther out you zoom.
        lift = (float) (scale * Math.pow(Math.max(1.0, 1.0 / scale), 0.42));
        short middle = MapTileCache.heightAt(Mth.floor(centerX), Mth.floor(centerZ));
        float target = middle == MapTileCache.NO_HEIGHT ? SEA : middle;
        ground = Float.isNaN(ground) ? target : ground + (target - ground) * 0.06F;
    }

    float[] project(double x, double z, double y) {
        double dx = (x - centerX) * scale, dz = (z - centerZ) * scale;
        double along = dx * cosYaw - dz * sinYaw, away = dx * sinYaw + dz * cosYaw;
        return new float[]{(float) (originX + along), (float) (originY + away * sinTilt - (y - ground) * lift * cosTilt)};
    }

    /** Where a drag of (px, py) pixels moves the middle of the map, in blocks. */
    double[] drag(double px, double py) {
        double away = py / sinTilt;
        return new double[]{(px * cosYaw + away * sinYaw) / scale, (-px * sinYaw + away * cosYaw) / scale};
    }

    /** The world place under a screen point: walks towards the eye until the land hides what is behind it. */
    double[] pick(double sx, double sy) {
        double[] at = null;
        for (int y = 340; y >= 40; y -= 4) {
            double away = (sy - originY + (y - ground) * lift * cosTilt) / sinTilt, along = sx - originX;
            double x = centerX + (along * cosYaw + away * sinYaw) / scale;
            double z = centerZ + (-along * sinYaw + away * cosYaw) / scale;
            at = new double[]{x, z};
            short land = MapTileCache.heightAt(Mth.floor(x), Mth.floor(z));
            if ((land == MapTileCache.NO_HEIGHT ? SEA : land) >= y) break;
        }
        return at;
    }

    void draw(GuiGraphics g, ResourceLocation dimension) {
        g.flush();
        ensureMesh();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        Matrix4f place = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(g.pose().last().pose()).mul(model());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        for (Piece piece : pieces) {
            RenderSystem.setShaderTexture(0, piece.texture);
            piece.mesh.bind();
            piece.mesh.drawWithShader(place, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        }
        VertexBuffer.unbind();
        clouds(new Matrix4f(g.pose().last().pose()).mul(model()), dimension);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** Blocks around the mesh's corner to GUI pixels; z comes towards the eye. */
    private Matrix4f model() {
        float s = (float) scale;
        Matrix4f m = new Matrix4f(
                s * cosYaw, s * sinYaw * sinTilt, s * sinYaw * cosTilt, 0F,
                0F, -lift * cosTilt, lift * sinTilt, 0F,
                -s * sinYaw, s * cosYaw * sinTilt, s * cosYaw * cosTilt, 0F,
                originX, originY, 0F, 1F);
        return m.translate((float) (meshMinX - centerX), -ground, (float) (meshMinZ - centerZ));
    }

    private void ensureMesh() {
        double halfAcross = width / 2.0 / scale;
        double halfDeep = height / 2.0 / sinTilt / scale;
        // Mountains south of the window still reach up into it.
        double tall = 200.0 * lift * cosTilt / sinTilt / scale;
        double reachX = Math.abs(cosYaw) * halfAcross + Math.abs(sinYaw) * (halfDeep + tall);
        double reachZ = Math.abs(sinYaw) * halfAcross + Math.abs(cosYaw) * (halfDeep + tall);
        boolean leaves = centerX - reachX < meshMinX || centerX + reachX > meshMaxX
                || centerZ - reachZ < meshMinZ || centerZ + reachZ > meshMaxZ;
        double margin = MARGIN / scale;
        int cell = cell((reachX + margin) * 2.0, (reachZ + margin) * 2.0);
        boolean stale = meshRevision != MapTileCache.revision() && System.currentTimeMillis() - builtAt > REBUILD_MILLIS;
        if (!leaves && !stale && cell == meshCell && meshRevision != -1) return;
        meshCell = cell;
        meshMinX = Mth.floor((centerX - reachX - margin) / cell) * cell;
        meshMaxX = Mth.ceil((centerX + reachX + margin) / cell) * cell;
        meshMinZ = Mth.floor((centerZ - reachZ - margin) / cell) * cell;
        meshMaxZ = Mth.ceil((centerZ + reachZ + margin) / cell) * cell;
        meshRevision = MapTileCache.revision();
        builtAt = System.currentTimeMillis();
        build();
    }

    private int cell(double across, double deep) {
        int cell = 1;
        while (cell * scale < 3.5 || across / cell * (deep / cell) > MOST_CELLS) cell *= 2;
        return cell;
    }

    private void build() {
        clear();
        int cell = meshCell;
        int across = (meshMaxX - meshMinX) / cell, deep = (meshMaxZ - meshMinZ) / cell;
        short[] land = new short[(across + 2) * (deep + 2)];
        int row = across + 2;
        for (int j = -1; j <= deep; j++) {
            for (int i = -1; i <= across; i++) {
                land[(j + 1) * row + i + 1] = MapTileCache.heightAt(meshMinX + i * cell + cell / 2, meshMinZ + j * cell + cell / 2);
            }
        }
        // Cells wider than one screen pixel per block show the drawn map on top, farther out one plain colour each.
        boolean detailed = scale >= 1.0;
        float drop = cell * 0.62F;
        for (int tz = Math.floorDiv(meshMinZ, TILE); tz <= Math.floorDiv(meshMaxZ - 1, TILE); tz++) {
            for (int tx = Math.floorDiv(meshMinX, TILE); tx <= Math.floorDiv(meshMaxX - 1, TILE); tx++) {
                ResourceLocation texture = MapTileCache.texture(tx, tz);
                if (texture == null) continue;
                try (ByteBufferBuilder memory = new ByteBufferBuilder(1 << 18)) {
                    BufferBuilder b = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                    int fromI = Math.max(0, Math.floorDiv(tx * TILE - meshMinX, cell)), toI = Math.min(across, Math.floorDiv((tx + 1) * TILE - meshMinX, cell));
                    int fromJ = Math.max(0, Math.floorDiv(tz * TILE - meshMinZ, cell)), toJ = Math.min(deep, Math.floorDiv((tz + 1) * TILE - meshMinZ, cell));
                    for (int j = fromJ; j < toJ; j++) {
                        for (int i = fromI; i < toI; i++) {
                            int at = (j + 1) * row + i + 1;
                            short top = land[at];
                            if (top == MapTileCache.NO_HEIGHT) continue;
                            float light = 1F;
                            for (int k = 1; k <= SHADOW_STEPS && i + 1 - k >= 0 && j + 1 - k >= 0; k++) {
                                short other = land[at - k * row - k];
                                if (other != MapTileCache.NO_HEIGHT && other - top > k * drop * 1.5F + 1F) {
                                    light = SHADOW;
                                    break;
                                }
                            }
                            float x0 = i * cell, x1 = x0 + cell, z0 = j * cell, z1 = z0 + cell;
                            float u0 = (meshMinX + x0 - tx * TILE) / TILE, v0 = (meshMinZ + z0 - tz * TILE) / TILE;
                            float size = (float) cell / TILE;
                            float uc = u0 + size / 2F + 0.0005F, vc = v0 + size / 2F + 0.0005F;
                            float u1 = u0 + size, v1 = v0 + size;
                            if (!detailed) {
                                u0 = u1 = uc;
                                v0 = v1 = vc;
                            }
                            b.addVertex(x0, top, z0).setUv(u0, v0).setColor(light, light, light, 1F);
                            b.addVertex(x0, top, z1).setUv(u0, v1).setColor(light, light, light, 1F);
                            b.addVertex(x1, top, z1).setUv(u1, v1).setColor(light, light, light, 1F);
                            b.addVertex(x1, top, z0).setUv(u1, v0).setColor(light, light, light, 1F);
                            wall(b, x0, z0, x1, z0, top, land[at - row], uc, vc, WALL[0]);
                            wall(b, x0, z1, x1, z1, top, land[at + row], uc, vc, WALL[1]);
                            wall(b, x0, z0, x0, z1, top, land[at - 1], uc, vc, WALL[2]);
                            wall(b, x1, z0, x1, z1, top, land[at + 1], uc, vc, WALL[3]);
                        }
                    }
                    MeshData mesh = b.build();
                    if (mesh == null) continue;
                    VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                    buffer.bind();
                    buffer.upload(mesh);
                    VertexBuffer.unbind();
                    pieces.add(new Piece(texture, buffer));
                }
            }
        }
    }

    private static void wall(BufferBuilder b, float x0, float z0, float x1, float z1, short top, short next,
                             float u, float v, float light) {
        float low = next == MapTileCache.NO_HEIGHT ? Math.min(top, SEA) - 12F : next;
        if (low >= top) return;
        // Darker towards the foot, so steps read even where the colours are the same.
        float foot = light * Math.max(0.62F, 1F - (top - low) * 0.02F);
        b.addVertex(x0, top, z0).setUv(u, v).setColor(light, light, light, 1F);
        b.addVertex(x0, low, z0).setUv(u, v).setColor(foot, foot, foot, 1F);
        b.addVertex(x1, low, z1).setUv(u, v).setColor(foot, foot, foot, 1F);
        b.addVertex(x1, top, z1).setUv(u, v).setColor(light, light, light, 1F);
    }

    /** Puffy, slowly drifting blocks of cloud over everything not explored yet, thin and low where they meet the land. */
    private void clouds(Matrix4f m, ResourceLocation dimension) {
        int cell = 2;
        while (cell * scale < CLOUD_PIXELS) cell *= 2;
        // The cloud lies about as high as the land in the middle, so explored land doesn't stand on a tower.
        float floor = Math.max(SEA, ground) - 8F;
        int minI = Math.floorDiv(meshMinX, cell), maxI = Math.floorDiv(meshMaxX, cell);
        int minJ = Math.floorDiv(meshMinZ, cell), maxJ = Math.floorDiv(meshMaxZ, cell);
        int across = maxI - minI + 1, deep = maxJ - minJ + 1;
        byte[] cover = new byte[across * deep]; // 0 land, 1 charted, 2 cloud
        for (int j = 0; j < deep; j++) {
            for (int i = 0; i < across; i++) {
                int x = (minI + i) * cell + cell / 2, z = (minJ + j) * cell + cell / 2;
                boolean seen = ClientExploration.discovered(dimension, x, z) && MapTileCache.heightAt(x, z) != MapTileCache.NO_HEIGHT;
                cover[j * across + i] = (byte) (seen ? 0 : ClientExploration.charted(dimension, x, z) ? 1 : 2);
            }
        }
        double drift = (System.currentTimeMillis() % 3_600_000L) / 5200.0;
        float unit = (float) (1.0 / lift);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] tops = new float[across * deep];
        for (int j = 0; j < deep; j++) {
            for (int i = 0; i < across; i++) {
                int at = j * across + i;
                if (cover[at] != 2) continue;
                double nx = (minI + i) * (cell * scale) * 0.021 + drift, nz = (minJ + j) * (cell * scale) * 0.021;
                float puff = noise(nx, nz) * 0.6F + noise(nx * 2.3 + 11.0, nz * 2.3 - drift) * 0.4F;
                tops[at] = Math.round(puff * 8F) * 4F * unit + 6F * unit;
            }
        }
        for (int j = 0; j < deep; j++) {
            for (int i = 0; i < across; i++) {
                int at = j * across + i;
                if (cover[at] == 0) {
                    wisp(b, m, cover, across, deep, i, j, minI, minJ, cell, unit);
                    continue;
                }
                float x0 = (minI + i) * (float) cell - meshMinX, z0 = (minJ + j) * (float) cell - meshMinZ;
                float x1 = x0 + cell, z1 = z0 + cell;
                if (cover[at] == 1) {
                    flat(b, m, x0, z0, x1, z1, floor, 0.16F, 0.38F, 0.46F, 0.85F);
                    continue;
                }
                int land = 0;
                for (int dj = -1; dj <= 1; dj++) {
                    for (int di = -1; di <= 1; di++) {
                        int ni = i + di, nj = j + dj;
                        if (ni >= 0 && nj >= 0 && ni < across && nj < deep && cover[nj * across + ni] != 2) land++;
                    }
                }
                float alpha = land == 0 ? 1F : Math.max(0.35F, 0.85F - land * 0.09F);
                float top = floor + tops[at] * (land == 0 ? 1F : 0.55F);
                float k = 0.72F + Math.min(1F, tops[at] / (36F * unit)) * 0.27F;
                flat(b, m, x0, z0, x1, z1, top, k * 0.95F, k * 0.98F, Math.min(1F, k * 1.06F), alpha);
                side(b, m, x0, z1, x1, z1, top, j + 1 < deep ? tops[at + across] + floor : floor, k * 0.80F, alpha);
                side(b, m, x1, z0, x1, z1, top, i + 1 < across ? tops[at + 1] + floor : floor, k * 0.74F, alpha);
                side(b, m, x0, z0, x0, z1, top, i > 0 ? tops[at - 1] + floor : floor, k * 0.88F, alpha);
                side(b, m, x0, z0, x1, z0, top, j > 0 ? tops[at - across] + floor : floor, k * 0.92F, alpha);
            }
        }
        MeshData mesh = b.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
    }

    /** A thin veil over explored land right beside the clouds, so the edge of the known world is soft. */
    private void wisp(BufferBuilder b, Matrix4f m, byte[] cover, int across, int deep, int i, int j, int minI, int minJ,
                      int cell, float unit) {
        int near = 0;
        for (int dj = -2; dj <= 2; dj++) {
            for (int di = -2; di <= 2; di++) {
                int ni = i + di, nj = j + dj;
                if (ni < 0 || nj < 0 || ni >= across || nj >= deep || cover[nj * across + ni] != 2) continue;
                near = Math.max(near, 3 - Math.max(Math.abs(di), Math.abs(dj)));
            }
        }
        if (near == 0) return;
        short top = MapTileCache.heightAt((minI + i) * cell + cell / 2, (minJ + j) * cell + cell / 2);
        float x0 = (minI + i) * (float) cell - meshMinX, z0 = (minJ + j) * (float) cell - meshMinZ;
        flat(b, m, x0, z0, x0 + cell, z0 + cell, top + 5F * unit, 0.90F, 0.94F, 1F, near == 2 ? 0.55F : 0.25F);
    }

    private static void flat(BufferBuilder b, Matrix4f m, float x0, float z0, float x1, float z1, float y,
                             float red, float green, float blue, float alpha) {
        b.addVertex(m, x0, y, z0).setColor(red, green, blue, alpha);
        b.addVertex(m, x0, y, z1).setColor(red, green, blue, alpha);
        b.addVertex(m, x1, y, z1).setColor(red, green, blue, alpha);
        b.addVertex(m, x1, y, z0).setColor(red, green, blue, alpha);
    }

    private static void side(BufferBuilder b, Matrix4f m, float x0, float z0, float x1, float z1, float top, float low,
                             float light, float alpha) {
        if (low >= top) return;
        float blue = Math.min(1F, light * 1.08F);
        b.addVertex(m, x0, top, z0).setColor(light * 0.95F, light, blue, alpha);
        b.addVertex(m, x0, low, z0).setColor(light * 0.95F, light, blue, alpha);
        b.addVertex(m, x1, low, z1).setColor(light * 0.95F, light, blue, alpha);
        b.addVertex(m, x1, top, z1).setColor(light * 0.95F, light, blue, alpha);
    }

    /** Smooth value noise, 0 to 1. */
    private static float noise(double x, double z) {
        int xi = Mth.floor(x), zi = Mth.floor(z);
        float fx = (float) Mth.smoothstep(x - xi), fz = (float) Mth.smoothstep(z - zi);
        return Mth.lerp(fz, Mth.lerp(fx, spot(xi, zi), spot(xi + 1, zi)), Mth.lerp(fx, spot(xi, zi + 1), spot(xi + 1, zi + 1)));
    }

    private static float spot(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535F;
    }

    void clear() {
        for (Piece piece : pieces) piece.mesh.close();
        pieces.clear();
    }
}
