package com.projectzero.client.city;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.city.BicycleRules;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The bicycle's shape (DESIGN-DOCUMENT §34h): a Japanese town bicycle with a low step-through frame, a wire basket in
 * front, mudguards, a covered chain, a rack and a stand. Tubes run at any angle between two points, which box models
 * cannot do. Lengths are in 1/32 block: x to the left, y up, z the way it goes. The sheet is drawn by
 * {@code tools/textures/bicycle.py}, one 16x16 tile per material.
 */
final class BicycleMesh {
    /** Materials, in the order of the tiles on the sheet (four to a row). */
    private static final int PAINT = 0, CHROME = 1, TYRE = 2, SADDLE = 3, BASKET = 4, GRIP = 5, GUARD = 6, COVER = 7,
            CHAIN = 8, REFLECTOR = 9, LAMP = 10, PEDAL = 11, BASKET_RIM = 12, SPOKE = 13, RACK = 14, BELL = 15;

    private static final float WHEEL = BicycleRules.WHEEL_RADIUS * 32F;
    private static final Vector3f REAR_HUB = new Vector3f(0F, WHEEL, -17F), FRONT_HUB = new Vector3f(0F, WHEEL, 18F);
    static final Vector3f CRANK = new Vector3f(0F, 9.5F, -2F);
    /** Middle of the pedals' circle to a pedal, and a pedal's distance from the middle line. */
    static final float CRANK_ARM = 5F, PEDAL_SIDE = 4.4F;
    /** The steering axis passes through this point, tilted back by {@link #HEAD_TILT}. */
    static final Vector3f HEAD = new Vector3f(0F, 20F, 13.2F);
    static final float HEAD_TILT = (float) Math.atan2(2.0, 6.5);
    /** Middle of the left grip with the handlebars straight; the right one mirrors it. */
    static final Vector3f GRIP_AT = new Vector3f(8.8F, 33F, 5F);

    private record Quad(Vector3f[] at, float[] uv, Vector3f normal) {}

    static final BicycleMesh FRAME = frame(), FORK = fork(), WHEEL_MESH = wheel(), CRANKS = cranks(), PEDAL_MESH = pedal(),
            STAND_DOWN = stand(false), STAND_UP = stand(true);

    private final List<Quad> quads = new ArrayList<>();

    /** Draws the whole bicycle; the pose stands on the ground between the wheels, facing +z. */
    static void render(PoseStack pose, VertexConsumer out, int light, float wheel, float crank, float steerDeg, boolean ridden) {
        pose.pushPose();
        pose.scale(1F / 32F, 1F / 32F, 1F / 32F);
        FRAME.draw(pose, out, light);
        (ridden ? STAND_UP : STAND_DOWN).draw(pose, out, light);
        spun(WHEEL_MESH, pose, out, light, REAR_HUB, wheel);
        spun(CRANKS, pose, out, light, CRANK, crank);
        for (int side = -1; side <= 1; side += 2) {
            Vector3f p = pedalAt(crank, side);
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            PEDAL_MESH.draw(pose, out, light);
            pose.popPose();
        }
        pose.pushPose();
        pose.mulPose(steering(steerDeg));
        FORK.draw(pose, out, light);
        spun(WHEEL_MESH, pose, out, light, FRONT_HUB, wheel);
        pose.popPose();
        pose.popPose();
    }

    /** Turns the fork, basket and handlebars about the tilted steering axis. */
    static Matrix4f steering(float steerDeg) {
        return new Matrix4f().translate(HEAD).rotateX(-HEAD_TILT).rotateY(steerDeg * Mth.DEG_TO_RAD).rotateX(HEAD_TILT)
                .translate(-HEAD.x, -HEAD.y, -HEAD.z);
    }

    /** Middle of a pedal: side 1 is the left one, -1 the right one, half a turn apart. */
    static Vector3f pedalAt(float crank, int side) {
        float a = crank + (side > 0 ? 0F : Mth.PI);
        return new Vector3f(PEDAL_SIDE * side, CRANK.y + Mth.cos(a) * CRANK_ARM, CRANK.z + Mth.sin(a) * CRANK_ARM);
    }

    private static void spun(BicycleMesh mesh, PoseStack pose, VertexConsumer out, int light, Vector3f at, float turn) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Matrix4f().rotationX(turn));
        mesh.draw(pose, out, light);
        pose.popPose();
    }

    private void draw(PoseStack pose, VertexConsumer out, int light) {
        PoseStack.Pose last = pose.last();
        for (Quad q : quads) {
            for (int i = 0; i < 4; i++) {
                Vector3f v = q.at[i];
                out.addVertex(last, v.x, v.y, v.z).setColor(-1).setUv(q.uv[i * 2], q.uv[i * 2 + 1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, q.normal.x, q.normal.y, q.normal.z);
            }
        }
    }

    // ------------------------------------------------------------------ parts

    private static BicycleMesh frame() {
        BicycleMesh m = new BicycleMesh();
        Vector3f headLow = v(0, 20.2F, 13.1F), headTop = v(0, 27F, 11F);
        m.tube(headLow, headTop, 1.15F, PAINT);
        // Two low tubes side by side in height: the step-through frame.
        Vector3f dip = v(0, 11.6F, 4F);
        m.tube(headLow.add(0, 0.6F, -0.2F, new Vector3f()), dip, 1F, PAINT);
        m.tube(dip, CRANK, 1F, PAINT);
        Vector3f dip2 = v(0, 16.2F, 2.6F);
        m.tube(headTop.add(0, -2F, 0.5F, new Vector3f()), dip2, 0.75F, PAINT);
        m.tube(dip2, v(0, 15.4F, -4.4F), 0.75F, PAINT);
        // Seat tube, post and saddle.
        m.tube(CRANK, v(0, 22F, -7.2F), 1F, PAINT);
        m.tube(v(0, 21.5F, -7F), v(0, 25.4F, -8.4F), 0.6F, CHROME);
        m.box(-1.3F, 21.2F, -8.4F, 1.3F, 22.2F, -5.9F, CHROME);
        m.box(-3.6F, 25F, -12.6F, 3.6F, 26.6F, -8F, SADDLE);
        m.box(-2.2F, 25.2F, -8F, 2.2F, 26.5F, -5.2F, SADDLE);
        m.box(-1.1F, 25.4F, -5.2F, 1.1F, 26.4F, -2.8F, SADDLE);
        for (int s = -1; s <= 1; s += 2) {
            m.tube(v(1.1F * s, 9.5F, -3F), v(2.1F * s, REAR_HUB.y, REAR_HUB.z), 0.55F, PAINT);
            m.tube(v(0.7F * s, 21F, -7F), v(2.1F * s, REAR_HUB.y, REAR_HUB.z), 0.5F, PAINT);
            m.tube(v(2.1F * s, REAR_HUB.y, REAR_HUB.z), v(3.1F * s, 23.6F, -23F), 0.35F, RACK); // rack stay
            m.box(2.9F * s - 0.35F, 23.4F, -27F, 2.9F * s + 0.35F, 24.1F, -9.5F, RACK);
            m.box(1F * s - 0.3F, 23.5F, -27F, 1F * s + 0.3F, 24F, -10F, RACK);
        }
        m.box(-3.2F, 23.4F, -27.5F, 3.2F, 24.1F, -26.8F, RACK);
        m.box(-3.2F, 23.4F, -19F, 3.2F, 24F, -18.3F, RACK);
        m.box(-3.2F, 23.4F, -11F, 3.2F, 24.1F, -10.3F, RACK);
        m.box(-0.8F, 23.4F, -10.6F, 0.8F, 24F, -7.4F, RACK);
        m.arc(REAR_HUB, WHEEL + 1.1F, 1.5F, -100F, 62F, 9, GUARD);
        m.box(-1.3F, 17F, -29.2F, 1.3F, 19F, -28.3F, REFLECTOR);
        // The chain runs inside a painted cover on the right.
        m.box(-3F, 7.4F, -17.6F, -2F, 12.6F, 1.6F, COVER);
        m.tube(v(-2.9F, WHEEL, -17F), v(2.9F, WHEEL, -17F), 0.6F, CHAIN);
        m.box(-1.6F, 8.1F, -3.4F, 1.6F, 10.9F, -0.6F, CHAIN);
        return m;
    }

    private static BicycleMesh fork() {
        BicycleMesh m = new BicycleMesh();
        m.box(-2.2F, 18.6F, 12.4F, 2.2F, 20.2F, 14.8F, CHROME);
        for (int s = -1; s <= 1; s += 2) {
            m.tube(v(1.9F * s, 19.4F, 13.6F), v(2F * s, 14F, 15.6F), 0.6F, PAINT);
            m.tube(v(2F * s, 14F, 15.6F), v(2F * s, FRONT_HUB.y, FRONT_HUB.z), 0.55F, PAINT);
            // Handlebars sweep back to the grips; brake levers run under them.
            m.tube(v(0, 31F, 9.7F), v(4.6F * s, 33.2F, 10F), 0.5F, CHROME);
            m.tube(v(4.6F * s, 33.2F, 10F), v(8.4F * s, 33F, 7.4F), 0.5F, CHROME);
            m.tube(v(8.3F * s, 33F, 7.6F), v(9.4F * s, 32.9F, 2.6F), 0.75F, GRIP);
            m.tube(v(7.6F * s, 32.4F, 9.2F), v(9.6F * s, 31.6F, 4.4F), 0.25F, CHROME);
            m.tube(v(3.2F * s, 19F, 19F), v(2F * s, FRONT_HUB.y, FRONT_HUB.z), 0.3F, RACK); // basket stay
        }
        m.tube(v(-2.6F, FRONT_HUB.y, 18F), v(2.6F, FRONT_HUB.y, 18F), 0.6F, CHAIN);
        m.tube(v(0, 26.6F, 11.1F), v(0, 31.4F, 9.6F), 0.7F, CHROME);
        m.box(3.4F, 33.4F, 9F, 5.4F, 34.8F, 11F, BELL);
        m.arc(FRONT_HUB, WHEEL + 1.1F, 1.5F, -62F, 52F, 7, GUARD);
        // Lamp on the mudguard, then the wire basket: open on top, drawn from both sides.
        m.box(-1.5F, 15.4F, 26.4F, 1.5F, 18.4F, 29F, CHAIN);
        m.box(-1.3F, 15.6F, 29F, 1.3F, 18.2F, 29.4F, LAMP);
        m.tube(v(0, 21.6F, 12.8F), v(0, 21.6F, 15F), 0.6F, RACK);
        float x0 = 5.4F, x1 = 7.2F, y0 = 20.2F, y1 = 29.4F, z0 = 14.6F, z1 = 24F;
        m.sheet(v(-x1, y1, z0 - 1F), v(x1, y1, z0 - 1F), v(x0, y0, z0), v(-x0, y0, z0), BASKET);
        m.sheet(v(x1, y1, z1 + 1.4F), v(-x1, y1, z1 + 1.4F), v(-x0, y0, z1), v(x0, y0, z1), BASKET);
        m.sheet(v(x1, y1, z0 - 1F), v(x1, y1, z1 + 1.4F), v(x0, y0, z1), v(x0, y0, z0), BASKET);
        m.sheet(v(-x1, y1, z1 + 1.4F), v(-x1, y1, z0 - 1F), v(-x0, y0, z0), v(-x0, y0, z1), BASKET);
        m.sheet(v(-x0, y0, z0), v(x0, y0, z0), v(x0, y0, z1), v(-x0, y0, z1), BASKET);
        m.tube(v(-x1, y1, z0 - 1F), v(x1, y1, z0 - 1F), 0.4F, BASKET_RIM);
        m.tube(v(-x1, y1, z1 + 1.4F), v(x1, y1, z1 + 1.4F), 0.4F, BASKET_RIM);
        m.tube(v(-x1, y1, z0 - 1F), v(-x1, y1, z1 + 1.4F), 0.4F, BASKET_RIM);
        m.tube(v(x1, y1, z0 - 1F), v(x1, y1, z1 + 1.4F), 0.4F, BASKET_RIM);
        return m;
    }

    private static BicycleMesh wheel() {
        BicycleMesh m = new BicycleMesh();
        Vector3f o = new Vector3f();
        m.ring(o, WHEEL - 1.5F, WHEEL, 0.8F, 16, TYRE);
        m.ring(o, WHEEL - 2.3F, WHEEL - 1.5F, 0.55F, 16, CHROME);
        m.tube(v(-1.5F, 0, 0), v(1.5F, 0, 0), 0.9F, CHROME);
        for (int i = 0; i < 12; i++) {
            float a = Mth.TWO_PI * i / 12F, side = (i & 1) == 0 ? 1.1F : -1.1F, r = WHEEL - 2F;
            m.tube(v(side, 0, 0), v(0, Mth.cos(a) * r, Mth.sin(a) * r), 0.13F, SPOKE);
        }
        return m;
    }

    /** Both crank arms and the chain wheel, round the axle. */
    private static BicycleMesh cranks() {
        BicycleMesh m = new BicycleMesh();
        m.tube(v(-3.6F, 0, 0), v(3.2F, 0, 0), 0.6F, CHAIN);
        m.tube(v(3F, -0.8F, 0), v(3F, CRANK_ARM, 0), 0.5F, CHROME);
        m.tube(v(-3.5F, 0.8F, 0), v(-3.5F, -CRANK_ARM, 0), 0.5F, CHROME);
        return m;
    }

    private static BicycleMesh pedal() {
        BicycleMesh m = new BicycleMesh();
        m.box(-1.5F, -0.55F, -1.5F, 1.5F, 0.55F, 1.5F, PEDAL);
        return m;
    }

    /** Two-legged stand under the rear hub, folded back along the wheel while somebody rides. */
    private static BicycleMesh stand(boolean up) {
        BicycleMesh m = new BicycleMesh();
        for (int s = -1; s <= 1; s += 2) {
            Vector3f foot = up ? v(3.2F * s, 7.6F, -26F) : v(4.4F * s, 0.4F, -18.5F);
            m.tube(v(2.5F * s, 10.4F, -17F), foot, 0.4F, CHROME);
        }
        if (!up) m.box(-4.4F, 0F, -19F, 4.4F, 0.8F, -18F, CHROME);
        return m;
    }

    // ------------------------------------------------------------------ building

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** A square bar from a to b, half as thick as {@code r} says each way. */
    private void tube(Vector3f a, Vector3f b, float r, int tile) {
        Vector3f along = b.sub(a, new Vector3f());
        float len = along.length();
        along.normalize();
        Vector3f side = Math.abs(along.x) > 0.9F ? v(0, 0, 1) : v(1, 0, 0);
        Vector3f up = along.cross(side, new Vector3f()).normalize();
        side = up.cross(along, new Vector3f()).normalize();
        Vector3f s = side.mul(r), u = up.mul(r);
        Vector3f[] ring = {v(0, 0, 0).add(s).add(u), v(0, 0, 0).sub(s).add(u), v(0, 0, 0).sub(s).sub(u), v(0, 0, 0).add(s).sub(u)};
        for (int i = 0; i < 4; i++) {
            Vector3f p = ring[i], q = ring[(i + 1) % 4];
            quad(a.add(p, v(0, 0, 0)), a.add(q, v(0, 0, 0)), b.add(q, v(0, 0, 0)), b.add(p, v(0, 0, 0)), r * 2F, len, tile,
                    p.add(q, v(0, 0, 0)).normalize());
        }
        quad(a.add(ring[0], v(0, 0, 0)), a.add(ring[1], v(0, 0, 0)), a.add(ring[2], v(0, 0, 0)), a.add(ring[3], v(0, 0, 0)),
                r * 2F, r * 2F, tile, along.negate(v(0, 0, 0)));
        quad(b.add(ring[0], v(0, 0, 0)), b.add(ring[1], v(0, 0, 0)), b.add(ring[2], v(0, 0, 0)), b.add(ring[3], v(0, 0, 0)),
                r * 2F, r * 2F, tile, along);
    }

    private void box(float x0, float y0, float z0, float x1, float y1, float z1, int tile) {
        float w = x1 - x0, h = y1 - y0, d = z1 - z0;
        quad(v(x0, y1, z0), v(x1, y1, z0), v(x1, y1, z1), v(x0, y1, z1), w, d, tile, v(0, 1, 0));
        quad(v(x0, y0, z0), v(x1, y0, z0), v(x1, y0, z1), v(x0, y0, z1), w, d, tile, v(0, -1, 0));
        quad(v(x0, y1, z1), v(x1, y1, z1), v(x1, y0, z1), v(x0, y0, z1), w, h, tile, v(0, 0, 1));
        quad(v(x0, y1, z0), v(x1, y1, z0), v(x1, y0, z0), v(x0, y0, z0), w, h, tile, v(0, 0, -1));
        quad(v(x1, y1, z0), v(x1, y1, z1), v(x1, y0, z1), v(x1, y0, z0), d, h, tile, v(1, 0, 0));
        quad(v(x0, y1, z0), v(x0, y1, z1), v(x0, y0, z1), v(x0, y0, z0), d, h, tile, v(-1, 0, 0));
    }

    /** A flat piece of wire mesh, the tile stretched over all of it. */
    private void sheet(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int tile) {
        Vector3f n = b.sub(a, v(0, 0, 0)).cross(d.sub(a, v(0, 0, 0))).normalize();
        quad(a, b, c, d, 16F, 12F, tile, n);
    }

    /** A closed ring round the x axis with a square section. */
    private void ring(Vector3f o, float r0, float r1, float half, int n, int tile) {
        for (int i = 0; i < n; i++) band(o, r0, r1, half, Mth.TWO_PI * i / n, Mth.TWO_PI * (i + 1) / n, tile);
    }

    /** Part of a ring: degrees from straight up, forward positive. */
    private void arc(Vector3f o, float r, float half, float from, float to, int n, int tile) {
        float a0 = from * Mth.DEG_TO_RAD, step = (to - from) * Mth.DEG_TO_RAD / n;
        for (int i = 0; i < n; i++) band(o, r, r + 0.5F, half, a0 + step * i, a0 + step * (i + 1), tile);
    }

    private void band(Vector3f o, float r0, float r1, float half, float a, float b, int tile) {
        float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b), mid = (a + b) / 2F;
        float len = Math.min(16F, r1 * (b - a));
        Vector3f out = v(0, Mth.cos(mid), Mth.sin(mid));
        quad(at(o, -half, r1, ca, sa), at(o, half, r1, ca, sa), at(o, half, r1, cb, sb), at(o, -half, r1, cb, sb), half * 2F, len, tile, out);
        quad(at(o, -half, r0, ca, sa), at(o, half, r0, ca, sa), at(o, half, r0, cb, sb), at(o, -half, r0, cb, sb), half * 2F, len, tile,
                out.negate(v(0, 0, 0)));
        for (int s = -1; s <= 1; s += 2) {
            quad(at(o, half * s, r1, ca, sa), at(o, half * s, r0, ca, sa), at(o, half * s, r0, cb, sb), at(o, half * s, r1, cb, sb),
                    r1 - r0, len, tile, v(s, 0, 0));
        }
    }

    private static Vector3f at(Vector3f o, float x, float r, float cos, float sin) {
        return v(o.x + x, o.y + r * cos, o.z + r * sin);
    }

    /** One face, w by h texels of its tile (longer faces stretch the tile). Drawn without culling, so winding is free. */
    private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float w, float h, int tile, Vector3f normal) {
        float u0 = (tile % 4) * 16F, v0 = (tile / 4) * 16F, in = 0.02F;
        float u1 = u0 + Mth.clamp(w, 1F, 16F) - in, v1 = v0 + Mth.clamp(h, 1F, 16F) - in;
        u0 += in;
        v0 += in;
        quads.add(new Quad(new Vector3f[]{a, b, c, d},
                new float[]{u0 / 64F, v0 / 64F, u1 / 64F, v0 / 64F, u1 / 64F, v1 / 64F, u0 / 64F, v1 / 64F}, normal));
    }
}
