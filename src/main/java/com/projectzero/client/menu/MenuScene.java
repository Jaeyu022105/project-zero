package com.projectzero.client.menu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.client.mob.GlasswingModel;
import com.projectzero.client.mob.RainmaneRig;
import com.projectzero.client.mob.VarghastModel;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.projectzero.client.menu.Ease.*;

/**
 * The living scenes behind the title: a shot of our own world with one of our world bosses acting in front
 * of it in real 3D. Sunset: Varghast walks out of the gate on stones that rise under it, and roars. Night: Glasswing hovers at it. Day: Rainmane
 * flies through. There is no level here, so the models are posed directly instead of through an entity.
 *
 * <p>Scene space is the preview's: eye at the origin looking down -z, y up, one unit per model pixel.
 */
final class MenuScene {
    enum Kind {
        SUNSET("sunset", 0xFFAAC8, 0xFFC4A8, 13F), NIGHT("night", 0x78BEFF, 0xB4CCFF, 9F), DAY("day", 0xFFFFFF, 0xFFFFFF, 14F);

        final ResourceLocation plate;
        final int glow, tint;
        final float seconds;

        Kind(String name, int glow, int tint, float seconds) {
            this.plate = ProjectZero.id("textures/gui/menu/" + name + ".png");
            this.glow = glow;
            this.tint = tint;
            this.seconds = seconds;
        }

        Kind next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** The gate in the plates: centre and radius on a 1280x720 picture. */
    static final float GATE_X = 922F, GATE_Y = 373F, GATE_R = 139.5F;
    /** The painted gate is a little wider than high. */
    private static final float GATE_SQUASH = .966F;
    private static final float GX = 36.5F, GY = -1.7F, GATE_Z = -100F;
    private static final int LINKS = 30;

    /** A model with its parts by name. */
    private static final class Rig {
        final ModelPart root;
        final Map<String, ModelPart> parts = new HashMap<>();
        final ResourceLocation skin, glow;

        Rig(EntityModelSet models, ModelLayerLocation layer, String texture) {
            root = models.bakeLayer(layer);
            CreatureLife.shut(root, 0F);
            skin = ProjectZero.id("textures/entity/" + texture + ".png");
            glow = ProjectZero.id("textures/entity/" + texture + "_glow.png");
            collect(root);
        }

        @SuppressWarnings("unchecked")
        private void collect(ModelPart part) {
            try {
                Map<String, ModelPart> children = (Map<String, ModelPart>) CHILDREN.get(part);
                children.forEach((name, child) -> {
                    parts.put(name, child);
                    collect(child);
                });
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException(ex);
            }
        }

        /** Rest pose plus these angles. */
        void turn(String name, float x, float y, float z) {
            ModelPart p = parts.get(name);
            if (p == null) return;
            p.resetPose();
            p.xRot += x;
            p.yRot += y;
            p.zRot += z;
        }

        void turn(String name, float x) {
            turn(name, x, 0F, 0F);
        }
    }

    private static final Field CHILDREN;

    static {
        try {
            CHILDREN = ModelPart.class.getDeclaredField("children");
            CHILDREN.setAccessible(true);
        } catch (NoSuchFieldException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private final Rig varghast, glasswing, head, body, leg, tail, pearl;
    private final Path path = new Path();

    MenuScene(Minecraft mc) {
        EntityModelSet m = mc.getEntityModels();
        varghast = new Rig(m, VarghastModel.LAYER, "varghast");
        glasswing = new Rig(m, GlasswingModel.LAYER, "glasswing");
        head = new Rig(m, RainmaneRig.HEAD, "rainmane");
        body = new Rig(m, RainmaneRig.BODY, "rainmane");
        leg = new Rig(m, RainmaneRig.LEG, "rainmane");
        tail = new Rig(m, RainmaneRig.TAIL, "rainmane");
        pearl = new Rig(m, RainmaneRig.PEARL, "rainmane");
    }

    // ---------------------------------------------------------------- the whole picture

    static float scale(int w, int h) {
        return Math.max(w / 1280F, h / 720F);
    }

    static float gateX(int w, int h) {
        return w / 2F + (GATE_X - 640F) * scale(w, h);
    }

    static float gateY(int w, int h) {
        return h / 2F + (GATE_Y - 360F) * scale(w, h);
    }

    /**
     * @param t    running clock
     * @param age  seconds since this scene came up
     * @param wolf what Varghast is doing, for the sunset
     */
    void draw(GuiGraphics g, int w, int h, Kind kind, float t, float age, Wolf wolf) {
        MenuBackdrop.cover(g, kind.plate, w, h, 1.015F, 0F, 0F, 1F);
        if (kind != Kind.DAY) gateGlow(w, h, t, kind.glow, 1.015F, 0F);
        else motes(g, w, h, t, 0xFFFFFF, .5F);
        g.flush();
        mobs(g, w, h, kind, t, age, wolf);
        if (kind == Kind.SUNSET && wolf.roar >= 0F) roarFx(w, h, wolf);
    }

    /** Light breathing round the gate and dust spiralling into it. Zoom and dx are those the picture is drawn with, so the light stays on the ring. */
    static void gateGlow(int w, int h, float t, int rgb, float zoom, float dx) {
        float k = scale(w, h) * zoom, cx = 0F, cy = 0F, r = GATE_R * k;
        Matrix4f m = new Matrix4f().translate(w / 2F + (GATE_X - 640F) * k + dx * w, h / 2F + (GATE_Y - 360F) * k, 0F).scale(1F, GATE_SQUASH, 1F);
        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferBuilder b = PanelFx.quads();
        float breath = 1F + .02F * sin(t * 2.1F), a = .5F + .12F * sin(t * 2.1F);
        ring(b, m, cx, cy, r, r * 1.10F * breath, PanelFx.argb(a, rgb), PanelFx.argb(.16F, rgb));
        ring(b, m, cx, cy, r * 1.10F * breath, r * 1.45F * breath, PanelFx.argb(.16F, rgb), PanelFx.argb(0F, rgb));
        for (int i = 0; i < 46; i++) {
            float p = (t * .42F * (.6F + rnd(i) * .8F) + rnd(i + 70)) % 1F, an = rnd(i + 20) * 6.28F + p * 1.4F;
            float d = mix(r * (1.9F + rnd(i + 5)), r * .4F, p * p), s = mix(2F, 5F, rnd(i + 9)) * (1F - p * .5F) * k;
            float x = cx + cos(an) * d, y = cy + sin(an) * d;
            PanelFx.quad(b, m, x, y, x + s, y + s, 0F, PanelFx.argb(sin(p * 3.14F) * .8F, rgb));
        }
        PanelFx.draw(b);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    static void ring(BufferBuilder b, Matrix4f m, float cx, float cy, float r0, float r1, int in, int out) {
        int n = 72;
        for (int i = 0; i < n; i++) {
            float a0 = i * 6.2831855F / n, a1 = (i + 1) * 6.2831855F / n;
            b.addVertex(m, cx + cos(a0) * r0, cy + sin(a0) * r0, 0F).setColor(in);
            b.addVertex(m, cx + cos(a0) * r1, cy + sin(a0) * r1, 0F).setColor(out);
            b.addVertex(m, cx + cos(a1) * r1, cy + sin(a1) * r1, 0F).setColor(out);
            b.addVertex(m, cx + cos(a1) * r0, cy + sin(a1) * r0, 0F).setColor(in);
        }
    }

    /** Slow specks of mana drifting up. */
    static void motes(GuiGraphics g, int w, int h, float t, int rgb, float strength) {
        for (int i = 0; i < 26; i++) {
            float p = (t * (.018F + rnd(i) * .03F) + rnd(i + 40)) % 1F;
            int x = (int) (rnd(i + 80) * w + sin(t * .5F + i) * 8F), y = (int) (h - p * (h + 10));
            int s = rnd(i + 120) > .7F ? 2 : 1;
            g.fill(x, y, x + s, y + s, PanelFx.argb(sin(p * 3.14F) * strength, rgb));
        }
    }

    // ---------------------------------------------------------------- mobs

    private void mobs(GuiGraphics g, int w, int h, Kind kind, float t, float age, Wolf wolf) {
        float k = scale(w, h);
        Matrix4f proj = new Matrix4f().scaling(1280F * k / w, 720F * k / h, 1F)
                .perspective((float) Math.toRadians(50), 16F / 9F, .5F, 600F);
        RenderSystem.clear(256, Minecraft.ON_OSX);
        PanelFx.use(proj);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        switch (kind) {
            case SUNSET -> {
                gateWall();
                light(new Vector3f(-.5F, .55F, .75F), new Vector3f(.7F, .1F, -.5F));
                causeway(buffers, wolf, kind.tint);
                varghast(buffers, t, wolf, kind.tint);
                buffers.endBatch();
                dust(wolf);
            }
            case NIGHT -> {
                light(new Vector3f(-.45F, .6F, .7F), new Vector3f(.3F, -.2F, -.9F));
                glasswing(buffers, age, kind.tint);
            }
            case DAY -> {
                light(new Vector3f(-.45F, .75F, .55F), new Vector3f(.5F, .5F, .4F));
                rainmane(buffers, age, kind.tint);
            }
        }
        buffers.endBatch();
        PanelFx.end3d();
        RenderSystem.clear(256, Minecraft.ON_OSX);
    }

    private static void light(Vector3f a, Vector3f b) {
        RenderSystem.setShaderLights(a.normalize(), b.normalize());
    }

    /** An invisible wall in the gate's plane: what has not come through the gate yet stays hidden. */
    private static void gateWall() {
        BufferBuilder b = PanelFx.quads();
        PanelFx.quad(b, new Matrix4f(), -300F, -200F, 300F, 200F, GATE_Z, 0xFFFFFFFF);
        RenderSystem.colorMask(false, false, false, false);
        PanelFx.draw(b);
        RenderSystem.colorMask(true, true, true, true);
    }

    private static void render(MultiBufferSource buffers, Rig rig, PoseStack ps, int tint) {
        render(buffers, rig, ps, tint, true);
    }

    private static void render(MultiBufferSource buffers, Rig rig, PoseStack ps, int tint, boolean glow) {
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotationX((float) Math.PI));
        ps.scale(16F, 16F, 16F);
        VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(rig.skin));
        rig.root.render(ps, skin, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF000000 | tint);
        if (glow) rig.root.render(ps, buffers.getBuffer(RenderType.eyes(rig.glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        ps.popPose();
    }

    // ---------------------------------------------------------------- Varghast

    /**
     * @param walk  seconds since it started walking; from {@link #WALK} on it stands in front of the gate
     * @param roar  seconds into a roar, or -1
     * @param lunge 0 at rest, then 0 to 1 as it leaps at the viewer
     */
    record Wolf(float walk, float roar, float lunge) {}

    /** Seconds of walking, one full stride, how long a roar lasts, and when the voice breaks out in it. */
    static final float WALK = 5.6F, STRIDE = 1.6F, ROAR = 2.1F, VOICE = .42F;
    /** Size in the scene, how far a leg swings each way, and the part of a stride its paw is on the ground. */
    private static final float WOLF = .8F, SWING = .36F, STANCE = .65F;
    private static final float SPEED = 2F * SWING * 22F * WOLF / (STANCE * STRIDE);
    private static final float GROUND = -17.5F, STAND_Z = -86F, HEADING = -.85F, BLOCK = 4F;
    /** It walks a little across the view, so neck and head each turn this much toward the viewer. */
    private static final float LOOK = -.22F;

    /** Forepaws set down so far: each one is a thud. */
    static int footfalls(float walk) {
        float t = Math.min(walk, WALK - .3F) / STRIDE;
        return (int) Math.floor(t + .25F) + (int) Math.floor(t + .75F);
    }

    /** How far it still has to go; the last half second it slows down. */
    private static float ahead(float walk) {
        if (walk >= WALK) return 0F;
        float slow = Math.max(0F, walk - (WALK - .5F));
        return SPEED * (WALK - .25F) - SPEED * (walk - slow * slow);
    }

    /** A point on its way: {@code along} units in front of where it stops, {@code side} to its left. */
    private static Vector3f way(float along, float side, float y) {
        float sx = sin(HEADING), sz = cos(HEADING), x0 = GX + (STAND_Z - GATE_Z) * sx / sz;
        return new Vector3f(x0 + sx * along + sz * side, y, STAND_Z + sz * along - sx * side);
    }

    private static float voice(float roar) {
        return roar < 0F ? 0F : smooth(seg(roar, VOICE - .1F, VOICE + .1F)) * (1F - smooth(seg(roar, ROAR - .6F, ROAR - .1F)));
    }

    private void varghast(MultiBufferSource buffers, float t, Wolf wolf, int tint) {
        float bite = wolf.lunge, lunge = (float) Math.pow(seg(bite, .32F, 1F), 2.1);
        float coil = smooth(seg(bite, 0F, .3F)) * (1F - seg(bite, .32F, .5F)), side = smooth(seg(bite, .25F, .8F)), calm = 1F - lunge;
        float going = 1F - smooth(seg(wolf.walk, WALK - .5F, WALK)), cycle = wolf.walk / STRIDE;
        float inhale = wolf.roar < 0F ? 0F : smooth(seg(wolf.roar, 0F, VOICE - .08F)) * (1F - smooth(seg(wolf.roar, VOICE - .08F, VOICE + .08F)));
        float voice = voice(wolf.roar), tremble = voice * sin(t * 71F) * .022F;

        Vector3f at = way(-ahead(wolf.walk), 0F, GROUND + 24F * WOLF);
        float x = mix(at.x, 0F, side), y = mix(at.y, -3F, lunge) - coil * 2F, z = mix(at.z - coil * 5F, -38F, lunge);
        float yaw = mix(HEADING, (float) -Math.atan2(x, -z) * .95F, smooth(seg(bite, .05F, .4F)));
        float look = LOOK * (1F - smooth(seg(bite, .05F, .4F)));
        float snarl = Math.max(0F, sin(t * 2.3F)) * .1F;
        float jaw = bite > 0F ? smooth(seg(bite, .12F, .45F)) * .95F * (1F - (float) Math.pow(seg(bite, .86F, .98F), 2)) : .06F + snarl + voice * (.95F + tremble * 2F);

        Rig r = varghast;
        // Two dips a stride, as the weight comes down on each forepaw; the shoulders roll toward it.
        float dip = cos((cycle + .25F) * 12.566F) * going;
        r.turn("body", voice * .07F - inhale * .10F, sin(cycle * 6.283F) * .035F * going, sin((cycle + .25F) * 6.283F) * .045F * going);
        ModelPart body = r.parts.get("body");
        if (body != null) body.y += dip * .55F + sin(t * 1.7F) * .25F * calm + voice * 1.6F - inhale * .8F;
        r.turn("neck", .16F * going + dip * .05F + sin(t * 1.7F) * .04F - coil * .3F + lunge * .25F - inhale * .16F + voice * .14F,
                (sin(t * .9F) * .10F * (1F - voice) + look) * calm, 0F);
        r.turn("head", .04F * going - dip * .05F + sin(t * 1.7F + 1F) * .04F - jaw * .28F + inhale * .16F + tremble,
                (sin(t * .9F - .6F) * .12F * (1F - voice) + look) * calm + voice * sin(t * 9F) * .05F, sin(t * .6F) * .05F * calm + tremble);
        r.turn("jaw", jaw);
        for (int i = 1; i <= 3; i++) r.turn("tail" + i, voice * .12F, sin(cycle * 6.283F - i * .7F) * .13F * going + sin(t * 1.3F - i * .7F) * .1F, 0F);
        for (int q = 1; q >= -1; q -= 2) {
            String s = q > 0 ? "left" : "right";
            r.turn(s + "_ear", -.4F * jaw - voice * .3F, sin(t * 5F + q) * .05F, 0F);
            // Four beats: each hind paw, then the forepaw on its side.
            float[] fore = step(cycle + (q > 0 ? .75F : .25F)), hind = step(cycle + (q > 0 ? .5F : 0F));
            float arm = fore[0] * going, fold = fore[1] * going, leg = hind[0] * going, tuck = hind[1] * going;
            float brace = voice * .12F, reach = -lunge;
            float upper = arm - fold * .25F - brace + reach, lower = fold * .75F + brace * .6F + lunge * .05F;
            r.turn(s + "_arm", upper, 0F, -q * (voice * .07F + lunge * .45F));
            r.turn(s + "_forearm", lower);
            r.turn(s + "_paw", mix(-(upper + lower) + fold * .5F, -.4F, lunge));
            r.turn(s + "_leg", leg - tuck * .3F);
            r.turn(s + "_shank", tuck * .65F);
            r.turn(s + "_foot", -leg - tuck * .1F);
        }
        PoseStack ps = new PoseStack();
        ps.translate(x, y, z);
        ps.mulPose(new Quaternionf().rotationY(yaw));
        float size = mix(WOLF, .98F, lunge);
        ps.scale(size, size, size);
        render(buffers, r, ps, tint);
    }

    /** One leg at a point of its stride: how far it is swung (forward is negative), and how high the paw is lifted. */
    private static float[] step(float cycle) {
        float u = cycle - (float) Math.floor(cycle);
        if (u < STANCE) return new float[]{mix(-SWING, SWING, u / STANCE), 0F};
        float k = (u - STANCE) / (1F - STANCE);
        return new float[]{mix(SWING, -SWING, smooth(k)), sin(k * 3.1416F)};
    }

    /** Floating stones that rise out of the drop just before a paw needs them. */
    private static void causeway(MultiBufferSource buffers, Wolf wolf, int tint) {
        float nose = -ahead(wolf.walk) + 30F;
        int first = -Math.round((STAND_Z - GATE_Z) / cos(HEADING) / BLOCK) - 3, last = 5;
        for (int skin = 0; skin < STONES.length; skin++) {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(STONES[skin]));
            for (int row = first; row <= last; row++) {
                for (int col = -3; col <= 3; col++) {
                    float pick = rnd(row * 13 + col * 7 + 400), edge = Math.abs(col) == 3 ? .3F : row == last ? .4F : 0F;
                    if (pick < edge || (rnd(row * 5 + col * 31 + 900) > .84F ? 1 : 0) != skin) continue;
                    float rise = out(seg(nose - row * BLOCK - rnd(row * 3 + col + 50) * 4F, 0F, 9F));
                    if (rise <= 0F) continue;
                    float drop = (1F - rise) * (16F + pick * 10F), sag = Math.abs(col) == 3 || row == last ? rnd(row + col * 17 + 77) * 1.6F : 0F;
                    int deep = 1 + (rnd(row * 11 + col * 3 + 210) > .55F && Math.abs(col) < 3 ? 1 : 0);
                    PoseStack ps = new PoseStack();
                    Vector3f at = way(row * BLOCK, col * BLOCK, GROUND - drop - sag);
                    ps.translate(at.x, at.y, at.z);
                    ps.mulPose(new Quaternionf().rotationY(HEADING).rotateX((1F - rise) * (pick - .5F) * 2F));
                    for (int d = 0; d < deep; d++) cube(out, ps.last(), -BLOCK / 2F, -(d + 1) * BLOCK, -BLOCK / 2F, BLOCK, 0xFF000000 | tint);
                }
            }
        }
    }

    private static final ResourceLocation[] STONES = {ResourceLocation.withDefaultNamespace("textures/block/deepslate_tiles.png"),
            ResourceLocation.withDefaultNamespace("textures/block/crying_obsidian.png")};

    private static void cube(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float s, int c) {
        float[][] faces = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
        for (float[] f : faces) {
            Vector3f n = new Vector3f(f[0], f[1], f[2]);
            Vector3f up = Math.abs(n.y) > .5F ? new Vector3f(0F, 0F, -n.y) : new Vector3f(0F, 1F, 0F), right = new Vector3f(up).cross(n);
            float mid = s / 2F;
            for (int i = 0; i < 4; i++) {
                float a = i == 0 || i == 3 ? -1F : 1F, b = i < 2 ? -1F : 1F;
                out.addVertex(pose, x + mid + (n.x + right.x * a + up.x * b) * mid, y + mid + (n.y + right.y * a + up.y * b) * mid, z + mid + (n.z + right.z * a + up.z * b) * mid)
                        .setColor(c).setUv((a + 1F) / 2F, (1F - b) / 2F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, n.x, n.y, n.z);
            }
        }
    }

    /** Grit thrown up by each forepaw, and blown off the stones by the roar. */
    private static void dust(Wolf wolf) {
        BufferBuilder b = PanelFx.quads();
        Matrix4f m = new Matrix4f();
        PanelFx.quad(b, m, 0F, 0F, 0F, 0F, -90F, 0); // never empty
        for (int q = 1; q >= -1; q -= 2) {
            float cycle = Math.min(wolf.walk, WALK - .3F) / STRIDE + (q > 0 ? .75F : .25F);
            float landed = (float) Math.floor(cycle), since = wolf.walk - (landed - (q > 0 ? .75F : .25F)) * STRIDE;
            if (landed < 1F || since > .9F) continue;
            float along = -ahead(wolf.walk - since) + (10F + 22F * SWING) * WOLF;
            for (int i = 0; i < 16; i++) puff(b, m, along, q * 5F * WOLF, i + (int) landed * 40, since / .9F, 7F, 5F);
        }
        float since = wolf.roar - VOICE;
        if (since > 0F && since < 1.4F) for (int i = 0; i < 60; i++) {
            float k = since * 1.2F - rnd(i + 640) * .7F;
            if (k > 0F && k < 1F) puff(b, m, 10F, 0F, i + 300, k, 30F, 12F);
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        PanelFx.draw(b);
        RenderSystem.depthMask(true);
    }

    private static void puff(BufferBuilder b, Matrix4f m, float along, float side, int seed, float k, float reach, float high) {
        float a = rnd(seed) * 6.283F, d = out(k) * reach * (.4F + rnd(seed + 11) * .6F);
        Vector3f at = way(along + cos(a) * d, side + sin(a) * d, GROUND + .4F + sin(k * 2.2F) * high * rnd(seed + 23) * .6F);
        float s = (.35F + rnd(seed + 31) * .6F) * (1F + k);
        if (at.z < GATE_Z + 1F) return;
        PanelFx.quad(b, m, at.x - s, at.y - s, at.x + s, at.y + s, at.z, PanelFx.argb((1F - k) * .7F, rnd(seed + 5) > .5F ? 0xE8B09A : 0x9A6A66));
    }

    /** The roar over the picture: rings of pressure out of the mouth, manhwa speed lines, and a red edge. */
    private static void roarFx(int w, int h, Wolf wolf) {
        float power = voice(wolf.roar) * (1F - seg(wolf.lunge, .2F, .5F)), since = wolf.roar - VOICE;
        if (since < -.02F) return;
        Vector3f mouth = way(30F * WOLF, 0F, GROUND + 25F * WOLF);
        float k = scale(w, h), px = 360F / (float) Math.tan(Math.toRadians(25)) / -mouth.z * k, cx = w / 2F + mouth.x * px, cy = h / 2F - mouth.y * px, far = (float) Math.hypot(w, h);
        Matrix4f m = new Matrix4f();
        BufferBuilder b = PanelFx.quads();
        PanelFx.quad(b, m, 0F, 0F, 0F, 0F, 0F, 0);
        for (int i = 0; i < 6; i++) {
            float p = (since - i * .17F) / .75F;
            if (p <= 0F || p >= 1F) continue;
            float r = mix(12F * k, far * .62F, out(p)), thick = mix(14F, 70F, p) * k, a = (float) Math.pow(1F - p, 1.4) * .95F;
            ring(b, m, cx, cy, r - thick, r, PanelFx.argb(0F, 0xFF8A64), PanelFx.argb(a, 0xFFE2D2));
            ring(b, m, cx, cy, r, r + thick * .35F, PanelFx.argb(a, 0xFFE2D2), PanelFx.argb(0F, 0xFF6A50));
        }
        if (power > 0F && ClientConfig.PANEL_ANIMATIONS.get()) {
            int beat = (int) (since * 16F);
            for (int i = 0; i < 90; i++) {
                int seed = i * 7 + beat * 131;
                float a = (i + rnd(seed)) * 6.283F / 90F, in = far * mix(.15F, .34F, rnd(seed + 3)), half = mix(.003F, .017F, rnd(seed + 9)), edge = far * .8F;
                int c = PanelFx.argb(power * mix(.35F, .95F, rnd(seed + 5)), i % 2 == 0 ? 0x1A0508 : 0xFFF0E6);
                b.addVertex(m, cx + cos(a) * in, cy + sin(a) * in, 0F).setColor(c & 0xFFFFFF);
                b.addVertex(m, cx + cos(a) * in, cy + sin(a) * in, 0F).setColor(c & 0xFFFFFF);
                b.addVertex(m, cx + cos(a - half) * edge, cy + sin(a - half) * edge, 0F).setColor(c);
                b.addVertex(m, cx + cos(a + half) * edge, cy + sin(a + half) * edge, 0F).setColor(c);
            }
            int red = PanelFx.argb(power * (.5F + .1F * sin(since * 40F)), 0x7A0A12);
            ring(b, m, cx, cy, far * .14F, far * .5F, red & 0xFFFFFF, red);
            ring(b, m, cx, cy, far * .5F, far * 1.1F, red, red);
        }
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PanelFx.draw(b);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    /** Down strokes, cries and roars so far in a scene, for the sounds. */
    static int wingBeats(float t) {
        return (int) Math.floor((t * 4.6F - 1.5707964F) / 6.2831855F);
    }

    static int glasswingCries(float t) {
        return (int) Math.floor((t - 2.6F) / 6F);
    }

    static int rainmaneRoars(float t) {
        return (int) Math.floor((t - 1.85F) / 5F);
    }

    private void glasswing(MultiBufferSource buffers, float t, int tint) {
        float w = t * 4.6F, f = sin(w), in = out(seg(t, 0F, 1.6F));
        Rig r = glasswing;
        for (int q = 1; q >= -1; q -= 2) {
            String s = q > 0 ? "left" : "right";
            r.turn(s + "_wing", 0F, q * .1F, q * (-.22F + f * .62F));
            r.turn(s + "_wing_fore", 0F, q * .1F, q * (.1F + sin(w - .8F) * .42F));
            for (int i = 0; i < 8; i++) r.turn(s + "_fin" + i, 0F, q * (-.12F + i * .185F), q * sin(w - 1.3F - i * .12F) * .1F);
            r.turn(s + "_arm", .35F + sin(w) * .06F);
            r.turn(s + "_leg", .75F + sin(w + .6F) * .06F);
        }
        float c = t % 6F, jaw = smooth(seg(c, 2.5F, 2.8F)) * (1F - smooth(seg(c, 3.7F, 4F)));
        for (int i = 0; i < 4; i++) r.turn("neck" + i, .27F + sin(t * 1.8F - i * .6F) * .05F - jaw * .05F, sin(t * 1.1F - i * .7F) * .08F, 0F);
        r.turn("head", .3F - jaw * .2F);
        r.turn("jaw", .06F + jaw * .75F);
        for (int i = 0; i < 6; i++) r.turn("tail" + i, sin(t * 2F - i * .7F) * .09F - .08F, sin(t * 1.3F - i * .7F) * .13F, 0F);
        PoseStack ps = new PoseStack();
        ps.translate(mix(52F, 31F + sin(t * .5F) * 1.5F, in), mix(26F, 5F, in) - f * 1.3F, mix(-130F, -74F, in));
        ps.mulPose(new Quaternionf().rotationXYZ(-.3F, -.62F + sin(t * .6F) * .1F, .03F * sin(t)));
        ps.scale(.34F, .34F, .34F);
        render(buffers, r, ps, tint);
    }

    private void rainmane(MultiBufferSource buffers, float t, int tint) {
        float step = 10.6F * .6F, front = 90F + t * 46F;
        float roar = t % 5F, jaw = smooth(seg(roar, 1.8F, 2.1F)) * (1F - smooth(seg(roar, 3.1F, 3.4F)));
        head.turn("jaw", .08F + jaw * .6F);
        for (int q = 1; q >= -1; q -= 2)
            for (int k = 0; k < RainmaneRig.WHISKER_LINKS; k++)
                head.turn((q > 0 ? "left" : "right") + "_whisker" + k, sin(t * 4F - k * .5F) * .09F, q * sin(t * 3F - k * .45F) * .07F, 0F);
        Vector3f p = new Vector3f(), d = new Vector3f();
        for (int i = 0; i <= LINKS + 1; i++) {
            float s = front - i * step;
            if (s <= 1F || s >= path.length) continue;
            path.at(s, p, d);
            p.y += sin(t * 3F - i * .42F) * .8F;
            PoseStack ps = new PoseStack();
            ps.translate(p.x, p.y, p.z);
            Vector3f side = new Vector3f(0F, 1F, 0F).cross(d).normalize(), up = new Vector3f(d).cross(side);
            ps.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(side, up, d)));
            ps.scale(.6F, .6F, .6F);
            render(buffers, i == 0 ? head : i <= LINKS ? body : tail, ps, tint);
            if (i == 7 || i == 21) {
                for (int q = 1; q >= -1; q -= 2) {
                    String n = q > 0 ? "left" : "right";
                    ModelPart upper = leg.parts.get(n + "_upper");
                    if (upper == null) continue;
                    upper.resetPose();
                    upper.setPos(q * 8.5F, 5F, 0F);
                    upper.setRotation(.55F + sin(t * 3F + q) * .22F, 0F, q * -.32F);
                    set(leg.parts.get(n + "_lower"), -.75F + sin(t * 3F + q - .6F) * .2F);
                    set(leg.parts.get(n + "_foot"), .45F);
                }
                render(buffers, leg, ps, tint);
            }
            if (i == 0) {
                PoseStack ball = new PoseStack();
                ball.translate(p.x + d.x * 18F, p.y + d.y * 18F - 6F + sin(t * 4F), p.z + d.z * 18F);
                ball.scale(.6F, .6F, .6F);
                render(buffers, pearl, ball, 0xFFFFFF);
            }
        }
    }

    private static void set(ModelPart p, float x) {
        if (p != null) p.setRotation(x, 0F, 0F);
    }

    /** How long Rainmane needs to cross, so the scene does not sit empty. */
    float rainmaneSeconds() {
        return (path.length + LINKS * 6.36F - 90F) / 46F;
    }

    /** Rainmane's way through the peaks: a smooth curve walked at even speed. */
    private static final class Path {
        private static final float[][] KNOTS = {{230, -10, -210}, {150, 22, -200}, {80, 34, -180}, {24, 24, -150}, {12, -2, -112},
                {34, -17, -86}, {56, -6, -78}, {58, 14, -92}, {36, 26, -112}, {14, 12, -104}, {10, -12, -84}, {40, -26, -66}, {90, -30, -60}};
        private final List<Vector3f> points = new ArrayList<>();
        private final float[] along;
        final float length;

        Path() {
            for (int i = 0; i < KNOTS.length - 1; i++) for (int s = 0; s < 40; s++) points.add(spline(i, s / 40F));
            points.add(new Vector3f(KNOTS[KNOTS.length - 1]));
            along = new float[points.size()];
            for (int i = 1; i < along.length; i++) along[i] = along[i - 1] + points.get(i).distance(points.get(i - 1));
            length = along[along.length - 1];
        }

        private static Vector3f knot(int i) {
            if (i < 0) return new Vector3f(KNOTS[0]).mul(2F).sub(new Vector3f(KNOTS[1]));
            int n = KNOTS.length - 1;
            if (i > n) return new Vector3f(KNOTS[n]).mul(2F).sub(new Vector3f(KNOTS[n - 1]));
            return new Vector3f(KNOTS[i]);
        }

        /** Centripetal Catmull-Rom between knot {@code i} and the next. */
        private static Vector3f spline(int i, float u) {
            Vector3f a = knot(i - 1), b = knot(i), c = knot(i + 1), d = knot(i + 2);
            float t0 = 0F, t1 = t0 + (float) Math.sqrt(a.distance(b)), t2 = t1 + (float) Math.sqrt(b.distance(c)), t3 = t2 + (float) Math.sqrt(c.distance(d));
            float t = mix(t1, t2, u);
            Vector3f ab = lerp(a, b, t, t0, t1), bc = lerp(b, c, t, t1, t2), cd = lerp(c, d, t, t2, t3);
            return lerp(lerp(ab, bc, t, t0, t2), lerp(bc, cd, t, t1, t3), t, t1, t2);
        }

        private static Vector3f lerp(Vector3f a, Vector3f b, float t, float t0, float t1) {
            return new Vector3f(a).lerp(b, (t - t0) / (t1 - t0));
        }

        void at(float s, Vector3f p, Vector3f d) {
            int lo = 0, hi = along.length - 1;
            while (hi - lo > 1) {
                int mid = (lo + hi) / 2;
                if (along[mid] <= s) lo = mid;
                else hi = mid;
            }
            Vector3f a = points.get(lo), b = points.get(hi);
            p.set(a).lerp(b, (s - along[lo]) / Math.max(1e-4F, along[hi] - along[lo]));
            Vector3f before = points.get(Math.max(0, lo - 1)), after = points.get(Math.min(points.size() - 1, hi + 1));
            d.set(after).sub(before).normalize();
        }
    }
}
