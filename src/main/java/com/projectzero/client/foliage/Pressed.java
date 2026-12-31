package com.projectzero.client.foliage;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.client.water.WaterLook;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Where plants lie flat (§48): under feet, along the way somebody came, round a blow on the ground and under a dragon's
 * wings. A picture of 64 by 64 blocks round the camera, two pixels to a block, wrapped. Red and green are the way they
 * lean, blue how flat they lie, alpha the height of the ground they grow on. What is trodden stands up again in
 * {@value #RISE} ticks.
 */
public final class Pressed {
    private Pressed() {}

    static final int SIZE = 128, MASK = SIZE - 1, HALF = SIZE / 2;
    private static final int RISE = 120;

    private static final float[] FLAT = new float[SIZE * SIZE], PUSH_X = new float[SIZE * SIZE], PUSH_Z = new float[SIZE * SIZE];
    private static final byte[] HIGH = new byte[SIZE * SIZE];
    private static DynamicTexture texture;
    private static int midX = Integer.MIN_VALUE, midZ, left;

    static void clear() {
        java.util.Arrays.fill(FLAT, 0F);
        midX = Integer.MIN_VALUE;
        left = 1;
    }

    static void tick(ClientLevel level, Vec3 cam) {
        follow(Mth.floor(cam.x * 2), Mth.floor(cam.z * 2));
        if (left > 0) {
            left--;
            for (int i = 0; i < FLAT.length; i++) if (FLAT[i] > 0F) FLAT[i] = Math.max(0F, FLAT[i] - 1F / RISE);
        }
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity) || e.isSpectator() || Math.abs(e.getX() - cam.x) > 34 || Math.abs(e.getZ() - cam.z) > 34) continue;
            if (e.getBbWidth() < 0.35F) continue;
            if (e.onGround()) {
                step(e.getX(), e.getY(), e.getZ(), e.getBbWidth() * 0.5 + 0.35, 1F);
            } else if (e instanceof AbstractWyrmEntity) {
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, e.getBlockX(), e.getBlockZ());
                double over = e.getY() - ground;
                if (over > 0 && over < 12) step(e.getX(), ground, e.getZ(), 3 + e.getBbWidth(), (float) (0.6 * (1 - over / 12)));
            }
        }
        if (left > 0) upload();
    }

    /** Presses plants down and outward round a place on the ground. */
    public static void step(double x, double y, double z, double radius, float strength) {
        if (midX == Integer.MIN_VALUE) return;
        double cx = x * 2, cz = z * 2, r = radius * 2;
        byte high = (byte) Mth.floor(y + 0.3);
        for (int tz = Mth.floor(cz - r); tz <= Mth.floor(cz + r); tz++) {
            for (int tx = Mth.floor(cx - r); tx <= Mth.floor(cx + r); tx++) {
                if (tx < midX - HALF || tx >= midX + HALF || tz < midZ - HALF || tz >= midZ + HALF) continue;
                double dx = tx + 0.5 - cx, dz = tz + 0.5 - cz, d = Math.sqrt(dx * dx + dz * dz);
                if (d >= r) continue;
                float f = strength * (float) Math.min(1, (1 - d / r) * 2.2);
                int i = (tz & MASK) * SIZE + (tx & MASK);
                if (f < FLAT[i] && HIGH[i] == high) continue;
                if (d > 0.01) {
                    PUSH_X[i] = (float) (dx / d);
                    PUSH_Z[i] = (float) (dz / d);
                }
                FLAT[i] = f;
                HIGH[i] = high;
                left = RISE + 1;
            }
        }
    }

    private static void follow(int x, int z) {
        if (midX == Integer.MIN_VALUE || Math.abs(x - midX) >= SIZE || Math.abs(z - midZ) >= SIZE) {
            java.util.Arrays.fill(FLAT, 0F);
            midX = x;
            midZ = z;
            left = Math.max(left, 1);
            return;
        }
        while (midX != x) {
            int s = Integer.signum(x - midX);
            midX += s;
            int col = (s > 0 ? midX + HALF - 1 : midX - HALF) & MASK;
            for (int r = 0; r < SIZE; r++) FLAT[r * SIZE + col] = 0F;
        }
        while (midZ != z) {
            int s = Integer.signum(z - midZ);
            midZ += s;
            int row = ((s > 0 ? midZ + HALF - 1 : midZ - HALF) & MASK) * SIZE;
            java.util.Arrays.fill(FLAT, row, row + SIZE, 0F);
        }
    }

    private static void upload() {
        if (texture == null) {
            texture = new DynamicTexture(new NativeImage(NativeImage.Format.RGBA, SIZE, SIZE, true));
            WaterLook.upload(texture);
            WaterLook.repeat(texture.getId());
        }
        NativeImage img = texture.getPixels();
        if (img == null) return;
        for (int z = 0, i = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++, i++) {
                // it stays down for a while, then rises faster and faster
                float f = FLAT[i], lie = f <= 0F ? 0F : 1F - (1F - f) * (1F - f);
                img.setPixelRGBA(x, z, (HIGH[i] & 255) << 24 | part(lie) << 16 | part(PUSH_Z[i] * 0.5F + 0.5F) << 8 | part(PUSH_X[i] * 0.5F + 0.5F));
            }
        }
        WaterLook.upload(texture);
    }

    private static int part(float v) { return Mth.clamp(Math.round(v * 255F), 0, 255); }

    static int id() {
        if (texture == null) upload();
        return texture == null ? 0 : texture.getId();
    }
}
