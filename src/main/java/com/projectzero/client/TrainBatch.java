package com.projectzero.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The body of a moving train, kept on the graphics card. Every quad of it used to be sent again for every frame, which
 * took a quarter of the drawing thread's time with one train about (2026-12-28). Now a train's mesh is sent once, and a
 * frame only sends where its block columns lie; their lights go along once a tick. Windows, wheels and the folds of a
 * gangway are few and still drawn the old way by the renderers.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class TrainBatch {
    private TrainBatch() {}

    private static @Nullable ShaderInstance shader;
    private static @Nullable Boolean shaderMod;

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("train"),
                    DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
        } catch (IOException | RuntimeException ex) {
            shader = null;
            ProjectZero.LOGGER.warn("Trains: could not load their shader; drawing them quad by quad", ex);
        }
    }

    /** False with a shader mod, which puts its own shaders in place of the game's, and where the pose turns. */
    static boolean usable(PoseStack pose) {
        if (shaderMod == null) shaderMod = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
        return shader != null && !shaderMod && (pose.last().pose().properties() & org.joml.Matrix4fc.PROPERTY_TRANSLATION) != 0;
    }

    /** A train's mesh, by render type. Columns and lights are numbered by the renderer. */
    static final class Model {
        final int columns, lights;
        private final Map<RenderType, VertexBuffer> parts = new LinkedHashMap<>();
        private @Nullable Map<RenderType, BufferBuilder> building = new LinkedHashMap<>();
        private final Map<RenderType, ByteBufferBuilder> bytes = new HashMap<>();
        private final PoseStack.Pose at = new PoseStack().last();

        Model(int columns, int lights) {
            this.columns = columns;
            this.lights = lights;
        }

        /** The next quads stand at this place, from the middle of their column's floor. */
        void at(float x, float y, float z) {
            at.pose().translation(x, y, z);
        }

        void quad(RenderType type, BakedQuad quad, float r, float g, float b, int column, int light) {
            if (column < 0 || column >= columns || light < 0 || light >= lights) {
                throw new IllegalArgumentException("column " + column + " of " + columns + ", light " + light + " of " + lights);
            }
            BufferBuilder to = building.computeIfAbsent(type, k -> new BufferBuilder(
                    bytes.computeIfAbsent(k, t -> new ByteBufferBuilder(1 << 18)), VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY));
            // no entity overlay on a train: its place in the corners holds the column and the light
            to.putBulkData(at, quad, r, g, b, 1.0F, 0, column | light << 16);
        }

        Model done() {
            building.forEach((type, builder) -> {
                MeshData mesh = builder.build();
                if (mesh == null) return;
                VertexBuffer part = new VertexBuffer(VertexBuffer.Usage.STATIC);
                part.bind();
                part.upload(mesh);
                parts.put(type, part);
            });
            VertexBuffer.unbind();
            building = null;
            bytes.values().forEach(ByteBufferBuilder::close);
            bytes.clear();
            return this;
        }

        void close() {
            parts.values().forEach(VertexBuffer::close);
            parts.clear();
        }
    }

    /** What one train says of its columns. */
    static final class Live {
        private final Model model;
        private final int rows;
        private final FloatBuffer data;
        private int texture = -1;
        private int litTick = Integer.MIN_VALUE;

        private Live(Model model) {
            this.model = model;
            rows = 2 + (model.lights + 1) / 2;
            data = MemoryUtil.memCallocFloat(model.columns * rows * 4);
        }

        /** Column {@code i} lies here, from the camera; slant is how much it rises for each block toward its own +x. */
        void place(int i, double x, double y, double z, double turn, float slant) {
            int at = i * 4;
            data.put(at, (float) x).put(at + 1, (float) y).put(at + 2, (float) z).put(at + 3, (float) turn);
            at += model.columns * 4;
            data.put(at, slant).put(at + 1, 1.0F);
        }

        void hide(int i) {
            data.put((model.columns + i) * 4 + 1, 0.0F);
        }

        /** Whether the lights are due: once a tick. */
        boolean relight(int tick) {
            if (tick == litTick) return false;
            litTick = tick;
            return true;
        }

        void light(int column, int light, int packed) {
            int at = ((2 + light / 2) * model.columns + column) * 4 + (light & 1) * 2;
            data.put(at, packed & 0xFFFF).put(at + 1, packed >>> 16);
        }

        /** Whether a column was ever lit: one that has just come out of the tunnel may not have been. */
        boolean lit(int column) {
            int at = (2 * model.columns + column) * 4;
            return data.get(at) != 0.0F || data.get(at + 1) != 0.0F;
        }

        private void free() {
            if (texture != -1) RenderSystem.deleteTexture(texture);
            MemoryUtil.memFree(data);
        }
    }

    private static final Map<Entity, Live> LIVES = new HashMap<>();

    static Live live(Entity train, Model model) {
        Live l = LIVES.get(train);
        if (l != null && l.model == model) return l;
        LIVES.entrySet().removeIf(e -> {
            if (!e.getKey().isRemoved() && e.getKey() != train && e.getKey().level() == train.level()) return false;
            e.getValue().free();
            return true;
        });
        l = new Live(model);
        LIVES.put(train, l);
        return l;
    }

    static void draw(Live l) {
        ShaderInstance s = shader;
        if (s == null) return;
        int w = l.model.columns;
        RenderSystem.activeTexture(GL30C.GL_TEXTURE0);
        boolean fresh = l.texture == -1;
        if (fresh) l.texture = GlStateManager._genTexture();
        RenderSystem.bindTexture(l.texture);
        // whatever was uploaded last may have left these set
        GlStateManager._pixelStore(GL30C.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL30C.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL30C.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL30C.GL_UNPACK_ALIGNMENT, 4);
        if (fresh) {
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MIN_FILTER, GL30C.GL_NEAREST);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MAG_FILTER, GL30C.GL_NEAREST);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MAX_LEVEL, 0);
            GL30C.glTexImage2D(GL30C.GL_TEXTURE_2D, 0, GL30C.GL_RGBA32F, w, l.rows, 0, GL30C.GL_RGBA, GL30C.GL_FLOAT, l.data);
        } else {
            GL30C.glTexSubImage2D(GL30C.GL_TEXTURE_2D, 0, 0, 0, w, l.rows, GL30C.GL_RGBA, GL30C.GL_FLOAT, l.data);
        }
        l.model.parts.forEach((type, part) -> {
            type.setupRenderState();
            s.setSampler("Columns", l.texture);
            part.bind();
            part.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), s);
            type.clearRenderState();
        });
        VertexBuffer.unbind();
    }
}
