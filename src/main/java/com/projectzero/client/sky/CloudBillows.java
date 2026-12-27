package com.projectzero.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.Util;
import net.minecraft.util.Mth;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;

/**
 * The block of repeating 3D noise the cumulus is carved with: round lumps in three sizes (r, g, b) and soft noise (a).
 * Minecraft's shaders only know flat textures, so it sits on a texture unit the game does not use and is bound by hand.
 */
final class CloudBillows {
    private CloudBillows() {}

    private static final int SIZE = 64;
    /** Past the twelve units the game keeps track of. */
    private static final int UNIT = 13;

    private static CompletableFuture<ByteBuffer> pixels;
    private static int texture;

    /** Starts working the noise out, away from the render thread. */
    static void prepare() {
        if (pixels == null && texture == 0) pixels = CompletableFuture.supplyAsync(CloudBillows::make, Util.backgroundExecutor());
    }

    static void upload() {
        if (texture != 0) return;
        prepare();
        texture = GL11.glGenTextures();
        int active = GlStateManager._getActiveTexture();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL12.GL_TEXTURE_WRAP_R, GL11.GL_REPEAT);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL11.GL_RGBA8, SIZE, SIZE, SIZE, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels.join());
        GL13.glActiveTexture(active);
        pixels = null;
    }

    /** Puts the noise where the shader looks for it. */
    static void bind(int program) {
        int active = GlStateManager._getActiveTexture();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIT);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL13.glActiveTexture(active);
        int before = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GlStateManager._glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "Billows"), UNIT);
        GlStateManager._glUseProgram(before);
    }

    private static ByteBuffer make() {
        int n = SIZE;
        ByteBuffer out = BufferUtils.createByteBuffer(n * n * n * 4);
        float[][] large = dots(4, 1), mid = dots(8, 2), small = dots(16, 3);
        for (int z = 0; z < n; z++) {
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    float u = x / (float) n, v = y / (float) n, w = z / (float) n;
                    float a = lump(large, 4, u, v, w), b = lump(mid, 8, u, v, w), c = lump(small, 16, u, v, w);
                    float soft = value(u, v, w, 8, 5) * 0.62F + value(u, v, w, 16, 6) * 0.38F;
                    out.put(byteOf(a * 0.7F + b * 0.2F + c * 0.1F));
                    out.put(byteOf(b * 0.75F + c * 0.25F));
                    out.put(byteOf(c));
                    out.put(byteOf(soft));
                }
            }
        }
        return out.flip();
    }

    private static byte byteOf(float f) { return (byte) Mth.clamp((int) (f * 255F + 0.5F), 0, 255); }

    /** One point in each cell of a repeating grid. */
    private static float[][] dots(int cells, int seed) {
        java.util.Random rnd = new java.util.Random(seed * 7919L);
        float[][] at = new float[cells * cells * cells][3];
        for (float[] p : at) for (int i = 0; i < 3; i++) p[i] = rnd.nextFloat();
        return at;
    }

    /** 1 at a point, falling to 0 halfway to the next: packed round lumps with creases between them. */
    private static float lump(float[][] dots, int cells, float u, float v, float w) {
        float x = u * cells, y = v * cells, z = w * cells, best = 9F;
        int ix = (int) x, iy = (int) y, iz = (int) z;
        for (int k = -1; k <= 1; k++) for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            int cx = ix + i, cy = iy + j, cz = iz + k;
            float[] p = dots[(Math.floorMod(cz, cells) * cells + Math.floorMod(cy, cells)) * cells + Math.floorMod(cx, cells)];
            float dx = cx + p[0] - x, dy = cy + p[1] - y, dz = cz + p[2] - z;
            best = Math.min(best, dx * dx + dy * dy + dz * dz);
        }
        return Mth.clamp(1F - Mth.sqrt(best), 0F, 1F);
    }

    /** Smooth repeating value noise. */
    private static float value(float u, float v, float w, int cells, int seed) {
        float x = u * cells, y = v * cells, z = w * cells;
        int ix = (int) x, iy = (int) y, iz = (int) z;
        float fx = ease(x - ix), fy = ease(y - iy), fz = ease(z - iz);
        return (float) Mth.lerp3(fx, fy, fz,
                at(ix, iy, iz, cells, seed), at(ix + 1, iy, iz, cells, seed), at(ix, iy + 1, iz, cells, seed), at(ix + 1, iy + 1, iz, cells, seed),
                at(ix, iy, iz + 1, cells, seed), at(ix + 1, iy, iz + 1, cells, seed), at(ix, iy + 1, iz + 1, cells, seed), at(ix + 1, iy + 1, iz + 1, cells, seed));
    }

    private static float ease(float t) { return t * t * (3F - 2F * t); }

    private static float at(int x, int y, int z, int cells, int seed) {
        return SkyTextures.hash(x % cells + seed * 7919, y % cells * 131 + z % cells * 7001 - seed * 31);
    }
}
