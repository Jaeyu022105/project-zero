package com.projectzero.client.farview;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.farview.FarTile;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import java.util.List;

/**
 * Finds tiles of far land that lie wholly behind hills, trees, walls or real chunks, so that they need not be drawn
 * (DESIGN-DOCUMENT §43). After a frame's land is drawn the graphics card is asked for each tile whether any of the box
 * round it would show; the answer is there a frame or two later. A tile counts as seen until it is known not to be, and
 * its box is larger than it is, so that it is back before it comes into sight.
 */
final class FarHidden {
    private FarHidden() {}

    /** What is seen is asked about again only every so many frames, what is hidden in each. */
    private static final int SEEN_EVERY = 5;
    /** An answer older than this says nothing: the tile was out of the picture. */
    private static final int OLD = 6;

    static final class Test {
        private int query;
        private boolean waiting, hidden;
        private int asked = -100, told = -100;

        void close() {
            if (query != 0) GL15.glDeleteQueries(query);
            query = 0;
        }
    }

    static @Nullable ShaderInstance shader;
    private static @Nullable VertexBuffer cube;
    private static int frame;
    static int hidden;

    static void nextFrame() {
        frame++;
        hidden = 0;
    }

    /** Known to be behind something. */
    static boolean is(FarView.Tile t) {
        Test q = t.test;
        if (q.waiting && GL15.glGetQueryObjecti(q.query, GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
            q.hidden = GL15.glGetQueryObjecti(q.query, GL15.GL_QUERY_RESULT) == 0;
            q.waiting = false;
            q.told = q.asked;
        }
        boolean is = q.hidden && frame - q.told <= OLD;
        if (is) hidden++;
        return is;
    }

    /** Asks for the next frames. The land's own depth and stencil are bound, and nothing is written to them. */
    static void ask(List<FarView.Piece> pieces, Vec3 cam, Matrix4f view, Matrix4f proj) {
        ShaderInstance sh = shader;
        if (sh == null) return;
        if (cube == null) {
            cube = new VertexBuffer(VertexBuffer.Usage.STATIC);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            for (int d = 0; d < 3; d++) {
                for (int s = 0; s < 2; s++) {
                    for (int k = 0; k < 4; k++) {
                        float u = k == 1 || k == 2 ? 1 : 0, v = k >> 1;
                        b.addVertex(d == 0 ? s : u, d == 1 ? s : d == 0 ? u : v, d == 2 ? s : v);
                    }
                }
            }
            cube.bind();
            cube.upload(b.buildOrThrow());
        }
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        sh.safeGetUniform("ModelViewMat").set(view);
        sh.safeGetUniform("ProjMat").set(proj);
        sh.apply();
        cube.bind();
        Uniform at = sh.getUniform("BoxAt"), size = sh.getUniform("BoxSize");
        for (FarView.Piece p : pieces) {
            FarView.Tile t = p.tile();
            Test q = t.test;
            if (q.waiting || q.asked == frame || !q.hidden && frame - q.asked < SEEN_EVERY) continue;
            double x = t.x() - cam.x, z = t.z() - cam.z, y = t.low - cam.y, span = FarTile.span(FarTile.level(t.key)), high = t.high - t.low;
            double dx = Math.max(0, Math.max(x, -x - span)), dz = Math.max(0, Math.max(z, -z - span)), away = 12 + Math.hypot(dx, dz) * 0.02;
            x -= away;
            z -= away;
            y -= away;
            span += away * 2;
            high += away * 2;
            q.asked = frame;
            // round the camera itself there is no telling
            if (x < 16 && x + span > -16 && z < 16 && z + span > -16 && y < 16 && y + high > -16) {
                q.hidden = false;
                continue;
            }
            if (at == null || size == null) break;
            at.set((float) x, (float) y, (float) z);
            at.upload();
            size.set((float) span, (float) high, (float) span);
            size.upload();
            if (q.query == 0) q.query = GL15.glGenQueries();
            GL15.glBeginQuery(GL33.GL_ANY_SAMPLES_PASSED, q.query);
            cube.draw();
            GL15.glEndQuery(GL33.GL_ANY_SAMPLES_PASSED);
            q.waiting = true;
        }
        sh.clear();
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true, true, true, true);
        if (GL11.glGetError() != 0) shader = null;
    }
}
