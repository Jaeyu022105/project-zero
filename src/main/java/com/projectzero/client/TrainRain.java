package com.projectzero.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.transport.TrainConsist;
import com.projectzero.transport.TrainRiders;
import com.projectzero.transport.WalkableTrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Rain and snow as seen from aboard a moving train (DESIGN-DOCUMENT §16f). The game lets it fall down to the highest
 * block of each column, and a moving train is not made of blocks, so it rained through the carriage roof. This is the
 * game's own weather with the columns the train stands in left out: it still falls past the windows.
 */
public final class TrainRain {
    private TrainRain() {}

    private static final ResourceLocation RAIN = ResourceLocation.withDefaultNamespace("textures/environment/rain.png");
    private static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("textures/environment/snow.png");

    /** True when the weather was drawn here (or there is none), false when the game should draw it as usual. */
    public static boolean render(ClientLevel level, int ticks, float partial, LightTexture lights, double camX, double camY, double camZ) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !(p.getVehicle() instanceof WalkableTrain t)) return false;
        TrainConsist c = t.consist();
        double[] here = c == null ? null : nearest(t, c, camX, camZ);
        if (here == null) return false;
        float rain = level.getRainLevel(partial);
        if (rain <= 0) return true;
        lights.turnOnLightLayer();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(Minecraft.useShaderTransparency());
        RenderSystem.setShader(GameRenderer::getParticleShader);
        int cx = Mth.floor(camX), cy = Mth.floor(camY), cz = Mth.floor(camZ), reach = Minecraft.useFancyGraphics() ? 10 : 5;
        for (Biome.Precipitation kind : new Biome.Precipitation[]{Biome.Precipitation.RAIN, Biome.Precipitation.SNOW}) {
            BufferBuilder b = null;
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int z = cz - reach; z <= cz + reach; z++) {
                for (int x = cx - reach; x <= cx + reach; x++) {
                    double[] in = TrainRiders.toLocal(x + 0.5 - here[0], z + 0.5 - here[2], here[3]);
                    if (Math.abs(in[1]) < 3.4) continue;                // over the train
                    Biome biome = level.getBiome(at.set(x, cy, z)).value();
                    if (!biome.hasPrecipitation()) continue;
                    int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                    int lo = Math.max(cy - reach, ground), hi = Math.max(cy + reach, ground);
                    if (lo == hi || biome.getPrecipitationAt(at.set(x, lo, z)) != kind) continue;
                    if (b == null) {
                        RenderSystem.setShaderTexture(0, kind == Biome.Precipitation.RAIN ? RAIN : SNOW);
                        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
                    }
                    column(b, level, kind, ticks, partial, rain, x, z, lo, hi, Math.max(ground, cy), reach, camX, camY, camZ, at);
                }
            }
            if (b != null) BufferUploader.drawWithShader(b.buildOrThrow());
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        lights.turnOffLightLayer();
        return true;
    }

    /** The point on the train's middle line nearest to the camera, and how the train is turned there. */
    private static double @Nullable [] nearest(WalkableTrain t, TrainConsist c, double camX, double camZ) {
        double[] best = null;
        double bestD = Double.MAX_VALUE;
        for (int x = 0; x <= c.length; x += 2) {
            double[] w = t.world(x, 1.0, 2.5);
            if (w == null) return null;
            double d = (w[0] - camX) * (w[0] - camX) + (w[2] - camZ) * (w[2] - camZ);
            if (d < bestD) {
                bestD = d;
                best = w;
            }
        }
        return best;
    }

    private static void column(BufferBuilder b, ClientLevel level, Biome.Precipitation kind, int ticks, float partial, float rain,
                               int x, int z, int lo, int hi, int lightY, int reach, double camX, double camY, double camZ,
                               BlockPos.MutableBlockPos at) {
        RandomSource r = RandomSource.create(x * x * 3121 + x * 45238971 ^ z * z * 418711 + z * 13761);
        double ox = x + 0.5 - camX, oz = z + 0.5 - camZ, off = Math.max(0.01, Math.hypot(ox, oz));
        // each sheet of rain stands square to the view, half a block to each side
        float sx = (float) (-oz / off * 0.5), sz = (float) (ox / off * 0.5);
        float far = (float) (off / reach), u, v, alpha;
        int light = LevelRenderer.getLightColor(level, at.set(x, lightY, z));
        if (kind == Biome.Precipitation.RAIN) {
            int phase = x * x * 3121 + x * 45238971 + z * z * 418711 + z * 13761 & 0xFF;
            u = 0;
            v = -((ticks & 131071) + phase + partial) / 32.0F * (3.0F + r.nextFloat()) % 32.0F;
            alpha = ((1 - far * far) * 0.5F + 0.5F) * rain;
        } else {
            float time = ticks + partial;
            u = (float) (r.nextDouble() + time * 0.01 * r.nextGaussian());
            v = (float) (-((ticks & 511) + partial) / 512.0F + r.nextDouble() + time * r.nextGaussian() * 0.001);
            alpha = ((1 - far * far) * 0.3F + 0.5F) * rain;
            int sky = (light >> 16 & 65535) * 3 + 240 >> 2, block = (light & 65535) * 3 + 240 >> 2;
            light = sky << 16 | block;
        }
        alpha = Mth.clamp(alpha, 0.0F, 1.0F);
        float mx = (float) ox, mz = (float) oz, top = (float) (hi - camY), low = (float) (lo - camY);
        b.addVertex(mx - sx, top, mz - sz).setUv(u, lo * 0.25F + v).setColor(1.0F, 1.0F, 1.0F, alpha).setLight(light);
        b.addVertex(mx + sx, top, mz + sz).setUv(u + 1, lo * 0.25F + v).setColor(1.0F, 1.0F, 1.0F, alpha).setLight(light);
        b.addVertex(mx + sx, low, mz + sz).setUv(u + 1, hi * 0.25F + v).setColor(1.0F, 1.0F, 1.0F, alpha).setLight(light);
        b.addVertex(mx - sx, low, mz - sz).setUv(u, hi * 0.25F + v).setColor(1.0F, 1.0F, 1.0F, alpha).setLight(light);
    }
}
