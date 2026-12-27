package com.projectzero.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;

/** The float textures the cloud shader reads: the noise, the marks of {@link CloudMarks}, and the ground that shades lightning. */
final class CloudTextures {
    private CloudTextures() {}

    /** The ground map: this many cells a side, each this many blocks. */
    private static final int CELLS = 128, CELL = 6;
    /** It is read again when the camera has gone this far, or after this long. */
    private static final int MOVED = 96, STALE = 200;

    private static final FloatBuffer DATA = BufferUtils.createFloatBuffer(CloudMarks.COLUMNS * CloudMarks.ROWS * 4);
    private static final FloatBuffer HEIGHTS = BufferUtils.createFloatBuffer(CELLS * CELLS);
    private static int data, ground;
    private static ClientLevel groundLevel;
    private static int groundX, groundZ;
    private static long groundAt;

    /** Packs and uploads this frame's marks; returns the texture. */
    static int marks(ClientLevel level, Vec3 cam, float partial) {
        CloudMarks.pack(DATA, level, cam, partial);
        boolean fresh = data == 0;
        if (fresh) data = create(false);
        if (fresh || CloudMarks.marks > 0 || CloudMarks.lights > 0) {
            upload(data, fresh, GL30.GL_RGBA32F, CloudMarks.COLUMNS, CloudMarks.ROWS, GL11.GL_RGBA, DATA);
        }
        return data;
    }

    /** The heights of the loaded land round the camera, read only while something lights the clouds. */
    static int ground(ClientLevel level, Vec3 cam) {
        boolean fresh = ground == 0;
        if (fresh) ground = create(true);
        int x = Mth.floor(cam.x) - CELLS * CELL / 2, z = Mth.floor(cam.z) - CELLS * CELL / 2;
        long now = level.getGameTime();
        if (fresh || CloudMarks.lights > 0 && (groundLevel != level || Math.abs(x - groundX) > MOVED || Math.abs(z - groundZ) > MOVED
                || Math.abs(now - groundAt) > STALE)) {
            groundLevel = level;
            groundX = x;
            groundZ = z;
            groundAt = now;
            for (int j = 0; j < CELLS; j++) {
                for (int i = 0; i < CELLS; i++) {
                    int bx = x + i * CELL + CELL / 2, bz = z + j * CELL + CELL / 2;
                    // land that is not loaded casts no shadow
                    HEIGHTS.put(j * CELLS + i, level.hasChunk(bx >> 4, bz >> 4) ? level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) : -1000F);
                }
            }
            upload(ground, fresh, GL30.GL_R32F, CELLS, CELLS, GL11.GL_RED, HEIGHTS);
        }
        return ground;
    }

    static float groundX(Vec3 cam) { return (float) (groundX - cam.x); }

    static float groundZ(Vec3 cam) { return (float) (groundZ - cam.z); }

    static float groundScale() { return 1F / (CELLS * CELL); }

    /** The repeating noise the cloud layers are laid out with. */
    static int noise(int size, FloatBuffer pixels) {
        int id = create(true);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        upload(id, true, GL30.GL_RGBA32F, size, size, GL11.GL_RGBA, pixels);
        return id;
    }

    private static int create(boolean smooth) {
        int id = TextureUtil.generateTextureId();
        GlStateManager._bindTexture(id);
        int filter = smooth ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL30.GL_CLAMP_TO_EDGE);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL30.GL_CLAMP_TO_EDGE);
        return id;
    }

    private static void upload(int id, boolean fresh, int internal, int w, int h, int format, FloatBuffer pixels) {
        GlStateManager._bindTexture(id);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
        if (fresh) GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, w, h, 0, format, GL11.GL_FLOAT, pixels);
        else GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, w, h, format, GL11.GL_FLOAT, pixels);
    }
}
