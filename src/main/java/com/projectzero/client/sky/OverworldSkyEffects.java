package com.projectzero.client.sky;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import org.joml.Matrix4f;

/**
 * The vanilla overworld effects with our volumetric clouds ({@link SkyVolume}, or the {@link SkyClouds} sprites
 * as a fallback) in place of the box clouds, and sky light that takes the sun's colour.
 * Sky, fog colour and lightmap stay vanilla here; {@link SkyAtmosphere} adds to them through events.
 * In dimensions that borrow the overworld effects (gate caves, the Library) the vanilla clouds still draw.
 */
public final class OverworldSkyEffects extends DimensionSpecialEffects.OverworldEffects {
    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack,
                                double camX, double camY, double camZ, Matrix4f viewMatrix) {
        // Forge hands the camera's view matrix in the last slot (LevelRenderer#renderClouds).
        if (SkyVolume.render(level, partialTick, viewMatrix)) return true;
        return SkyClouds.render(level, partialTick, camX, camY, camZ, viewMatrix);
    }

    /** Aboard a moving train the weather stays outside the carriages. */
    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, net.minecraft.client.renderer.LightTexture lightTexture,
                                     double camX, double camY, double camZ) {
        return com.projectzero.client.TrainRain.render(level, ticks, partialTick, lightTexture, camX, camY, camZ);
    }

    /**
     * Sunlight gets a colour: warm gold on sunlit ground at dawn and dusk, a cool blue at night, grey in storms.
     * Only the sky-lit share of each light level changes, so torches and lanterns keep their own colour.
     */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker,
                                     float skyLight, int pixelX, int pixelY, org.joml.Vector3f colors) {
        if (!SkyState.atmosphereOn(level)) return;
        float skyShare = (pixelY / 15F) * (1F - pixelX / 15F * 0.85F);
        if (skyShare <= 0.01F) return;
        float lr = SkyState.LIGHT.x, lg = SkyState.LIGHT.y, lb = SkyState.LIGHT.z;
        float max = Math.max(lr, Math.max(lg, lb));
        if (max < 1e-3F) return;
        float k = skyShare * (0.32F * SkyState.dusk * SkyState.day + 0.18F * SkyState.night);
        float tr = lr / max, tg = lg / max, tb = lb / max;
        if (SkyState.night > 0.5F) { tr = 0.78F; tg = 0.86F; tb = 1.08F; }
        colors.set(Math.min(1F, colors.x * (1F + (tr - 1F) * k)), Math.min(1F, colors.y * (1F + (tg - 1F) * k)),
                Math.min(1F, colors.z * (1F + (tb - 1F) * k)));
    }
}
