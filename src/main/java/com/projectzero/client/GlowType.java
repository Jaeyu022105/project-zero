package com.projectzero.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * The game's {@link RenderType#eyes} without its sorting. Glow is added to what is behind it, so the order of its faces
 * makes no difference, but the game sorts them all by distance, for every creature in every frame.
 */
public final class GlowType extends RenderType {
    // the name starts like the game's own, which ShadeShroud looks for
    private GlowType() {
        super("eyes_unsorted", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, () -> {}, () -> {});
        throw new UnsupportedOperationException();
    }

    private static final Function<ResourceLocation, RenderType> TYPES = Util.memoize(texture -> create("eyes_unsorted",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    public static RenderType of(ResourceLocation texture) {
        return TYPES.apply(texture);
    }
}
