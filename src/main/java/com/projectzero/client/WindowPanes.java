package com.projectzero.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The windows of moving trains and airships. The game draws these with its creatures, before water, clouds and rain. A
 * pane that kept its depth hid the sea behind it, and one that didn't let sea and clouds run over the window's frame. So
 * the panes wait here until all of that is drawn, and then go over it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WindowPanes extends RenderType {
    private WindowPanes() {
        super("projectzero_window_panes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true, () -> {}, () -> {});
    }

    /** Marks a mesh's glass; its corners go to {@link #buffer()}, never to the game's own buffers. */
    static final RenderType PANE = create("projectzero_window_panes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
            1 << 16, true, true, CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_CULL_SHADER)
                    .setTextureState(BLOCK_SHEET_MIPPED)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private static final MultiBufferSource.BufferSource WAITING = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 16));
    private static boolean any;

    static VertexConsumer buffer() {
        any = true;
        return WAITING.getBuffer(PANE);
    }

    /** Where a mesh's quads of this kind go. */
    static VertexConsumer buffer(RenderType type, MultiBufferSource buffers) {
        return type == PANE ? buffer() : buffers.getBuffer(type);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || !any) return;
        any = false;
        WAITING.endBatch();
        // the pass this runs in keeps depth off, and the game counts on it
        if (!Minecraft.useShaderTransparency()) RenderSystem.depthMask(false);
    }
}
