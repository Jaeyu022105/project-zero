package com.projectzero.client.sky;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import org.joml.Matrix4f;

/**
 * The vanilla overworld effects with our layered clouds ({@link SkyClouds}) in place of the box clouds.
 * Sky, fog colour and lightmap stay vanilla here; {@link SkyAtmosphere} adds to them through events.
 * In dimensions that borrow the overworld effects (gate caves, the Library) the vanilla clouds still draw.
 */
public final class OverworldSkyEffects extends DimensionSpecialEffects.OverworldEffects {
    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack,
                                double camX, double camY, double camZ, Matrix4f viewMatrix) {
        // Forge hands the camera's view matrix in the last slot (LevelRenderer#renderClouds).
        return SkyClouds.render(level, partialTick, camX, camY, camZ, viewMatrix);
    }
}
