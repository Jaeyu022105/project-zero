package com.projectzero.client.magic;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.magic.VoidFx;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.io.IOException;

/**
 * Draws {@link com.projectzero.network.SpellFxPacket#KIND_VOID} effects with God Wand's Blue/Red/Purple shader,
 * ported to 1.21.1 with its author's permission (docs/permissions/godwand.md). The shader draws a procedural
 * effect per quad: the quad's UV says which (v = effect + 2 + local y, u = seed + local x), its vertex colour
 * tints it. See {@link VoidFx} for the effect ids and how a packet encodes them.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VoidFxRenderer {
    private VoidFxRenderer() {}

    private static ShaderInstance shader;
    private static final ResourceLocation WHITE = ProjectZero.id("textures/entity/magic/glow.png");

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("gw_bluered"),
                DefaultVertexFormat.POSITION_TEX_COLOR), s -> shader = s);
    }

    static boolean ready() {
        return shader != null;
    }

    /** Seconds for the shader's animation, wrapped every 20 minutes like the original. */
    private static float time() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0F;
        return ((mc.level.getGameTime() % 24000L) + mc.getTimer().getGameTimeDeltaPartialTick(false)) / 20F;
    }

    /** The render types: translucent (dark spheres, smoke) and additive (bolts, rays, flashes). */
    private static final class Types extends RenderType {
        private Types() {
            super("projectzero_void", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 256, false, true, () -> {}, () -> {});
        }

        private static final ShaderStateShard SHADER = new ShaderStateShard(() -> {
            if (shader != null) shader.safeGetUniform("VfxTime").set(time());
            return shader;
        });

        static final RenderType TRANSLUCENT = create("projectzero_void_translucent", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1 << 18, false, true, CompositeState.builder()
                        .setShaderState(SHADER)
                        .setTextureState(new TextureStateShard(WHITE, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        static final RenderType ADDITIVE = create("projectzero_void_additive", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1 << 17, false, true, CompositeState.builder()
                        .setShaderState(SHADER)
                        .setTextureState(new TextureStateShard(WHITE, false, false))
                        .setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    static RenderType type(int effect) {
        return VoidFx.additive(effect) ? Types.ADDITIVE : Types.TRANSLUCENT;
    }

    static void endBatch(MultiBufferSource.BufferSource buffers) {
        if (shader == null) return;
        buffers.endBatch(Types.TRANSLUCENT);
        buffers.endBatch(Types.ADDITIVE);
    }

    /** One effect from a packet. */
    static void render(PoseStack pose, MultiBufferSource buffers, Camera camera, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        if (shader == null) return;
        var m = fx.m;
        int extra = m.extra();
        int effect = VoidFx.effect(extra), seed = VoidFx.seed(extra), mode = VoidFx.mode(extra), flags = VoidFx.flags(extra);
        float k = fx.progress(partial);
        float scale = 1F, alpha = ((m.rgb() >>> 24) == 0 ? 255 : (m.rgb() >>> 24)) / 255F;
        if ((flags & VoidFx.GROW) != 0) scale *= ease(Math.min(1F, k / 0.25F));
        if ((flags & VoidFx.SHRINK) != 0 && k > 0.8F) scale *= 1F - (k - 0.8F) / 0.2F;
        if ((flags & VoidFx.FADE) != 0 && k > 0.7F) alpha *= 1F - (k - 0.7F) / 0.3F;
        if ((flags & VoidFx.FADE_IN) != 0) alpha *= Math.min(1F, k / 0.2F);
        if ((flags & VoidFx.PULSE) != 0) scale *= 1F + 0.06F * Mth.sin((fx.age + partial) * 0.9F);
        if (scale <= 0.001F || alpha <= 0.003F) return;
        int r = (m.rgb() >> 16) & 255, g = (m.rgb() >> 8) & 255, b = m.rgb() & 255, a = (int) (alpha * 255);
        Vec3 p0 = new Vec3(m.x0(), m.y0(), m.z0()), p1 = new Vec3(m.x1(), m.y1(), m.z1());
        VertexConsumer vc = buffers.getBuffer(type(effect));
        Matrix4f mat = pose.last().pose();
        float w = m.width() * scale;
        switch (mode) {
            case VoidFx.MODE_STRIP -> {
                Vec3 axis = p1.subtract(p0);
                if (axis.lengthSqr() < 1.0E-6) return;
                Vec3 mid = p0.add(p1).scale(0.5);
                Vec3 side = axis.cross(mid.subtract(cam));
                if (side.lengthSqr() < 1.0E-8) side = axis.cross(new Vec3(0, 1, 0.01));
                side = side.normalize().scale(w * 0.5);
                quad(vc, mat, cam, p0.subtract(side), p0.add(side), p1.add(side), p1.subtract(side), effect, seed, r, g, b, a);
            }
            case VoidFx.MODE_DISC -> {
                Vec3 n = p1.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : p1.normalize();
                Vec3 u = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                Vec3 e1 = u.cross(n).normalize(), e2 = n.cross(e1);
                if ((flags & VoidFx.SPIN) != 0) {
                    float ang = (fx.age + partial) * 0.05F;
                    Vec3 a1 = e1.scale(Mth.cos(ang)).add(e2.scale(Mth.sin(ang)));
                    e2 = n.cross(a1);
                    e1 = a1;
                }
                e1 = e1.scale(w);
                e2 = e2.scale(w);
                quad(vc, mat, cam, p0.subtract(e1).subtract(e2), p0.add(e1).subtract(e2), p0.add(e1).add(e2), p0.subtract(e1).add(e2),
                        effect, seed, r, g, b, a);
            }
            case VoidFx.MODE_CONE -> {
                Vec3 axis = p1.subtract(p0);
                if (axis.lengthSqr() < 1.0E-6) axis = new Vec3(0, -1, 0);
                axis = axis.normalize();
                float mk = (flags & VoidFx.LINEAR) != 0 ? k : ease(k);
                Vec3 apex = p0.add(p1.subtract(p0).scale(mk));
                Vec3 base = apex.subtract(axis.scale(seed * scale));
                Vec3 u = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), v = axis.cross(u);
                int n = 24;
                float spin = (fx.age + partial) * 0.35F;
                for (int i = 0; i < n; i++) {
                    double a0 = spin + i * Math.PI * 2 / n, a1 = spin + (i + 1) * Math.PI * 2 / n;
                    Vec3 b0 = base.add(u.scale(Math.cos(a0) * w)).add(v.scale(Math.sin(a0) * w));
                    Vec3 b1 = base.add(u.scale(Math.cos(a1) * w)).add(v.scale(Math.sin(a1) * w));
                    // x runs base (tail) to apex (head): FLOW streams to the tip.
                    float v0 = effect + 2F;
                    vert(vc, mat, cam, b0, i + 0.001F, v0 + 0.001F, r, g, b, a);
                    vert(vc, mat, cam, apex, i + 0.999F, v0 + 0.001F, r, g, b, a);
                    vert(vc, mat, cam, apex, i + 0.999F, v0 + 0.999F, r, g, b, a);
                    vert(vc, mat, cam, b1, i + 0.001F, v0 + 0.999F, r, g, b, a);
                }
                // Spiral grooves: three bright threads winding from the base to the tip, turning with the cone.
                if (effect == VoidFx.FLOW) {
                    VertexConsumer gv = buffers.getBuffer(type(VoidFx.RING));
                    double len = seed * scale;
                    int segs = 28;
                    for (int h = 0; h < 3; h++) {
                        Vec3 prev = null;
                        for (int j = 0; j <= segs; j++) {
                            double f = j / (double) segs;
                            double ang = spin * 1.3 + h * Math.PI * 2 / 3 + f * Math.PI * 5;
                            double rad = w * (1 - f) * 1.03;
                            Vec3 pt = base.add(axis.scale(len * f)).add(u.scale(Math.cos(ang) * rad)).add(v.scale(Math.sin(ang) * rad));
                            if (prev != null) {
                                Vec3 seg = pt.subtract(prev);
                                Vec3 mid = prev.add(pt).scale(0.5);
                                Vec3 side = seg.cross(mid.subtract(cam));
                                if (side.lengthSqr() > 1.0E-8) {
                                    side = side.normalize().scale(0.25 + w * 0.09 * (1 - f));
                                    quad(gv, mat, cam, prev.subtract(side), prev.add(side), pt.add(side), pt.subtract(side), VoidFx.RING, 40 + h,
                                            255, 236, 190, a);
                                }
                            }
                            prev = pt;
                        }
                    }
                }
            }
            default -> {
                Vec3 c = p0;
                if ((flags & VoidFx.MOVE) != 0) {
                    float mk = (flags & VoidFx.LINEAR) != 0 ? k : (flags & VoidFx.ACCEL) != 0 ? k * k : ease(k);
                    c = p0.add(p1.subtract(p0).scale(mk));
                }
                Vec3 left = new Vec3(camera.getLeftVector()), up = new Vec3(camera.getUpVector());
                if ((flags & VoidFx.SPIN) != 0) {
                    float ang = (fx.age + partial) * 0.04F;
                    Vec3 l2 = left.scale(Mth.cos(ang)).add(up.scale(Mth.sin(ang)));
                    up = up.scale(Mth.cos(ang)).subtract(left.scale(Mth.sin(ang)));
                    left = l2;
                }
                left = left.scale(w);
                up = up.scale(w);
                quad(vc, mat, cam, c.add(left).subtract(up), c.subtract(left).subtract(up), c.subtract(left).add(up), c.add(left).add(up),
                        effect, seed, r, g, b, a);
            }
        }
    }

    /**
     * A shaded sphere on an entity (Pull's blue orb and vortex, Push's red shot), drawn round the pose's origin:
     * {@code radius} blocks, energy rushing into it, a spinning vortex halo when {@code halo}.
     */
    public static void entityOrb(PoseStack pose, MultiBufferSource buffers, int variant, float radius, boolean halo, int age, float partial) {
        if (shader == null) return;
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Matrix4f mat = pose.last().pose();
        int tint = variant == VoidFx.RED ? VoidFx.TINT_RED : variant == VoidFx.BLUE ? VoidFx.TINT_BLUE : VoidFx.TINT_PURPLE;
        int r = (tint >> 16) & 255, g = (tint >> 8) & 255, b = tint & 255;
        Vec3 left = new Vec3(camera.getLeftVector()), up = new Vec3(camera.getUpVector());
        if (halo) {
            float ang = (age + partial) * 0.05F;
            Vec3 l = left.scale(Mth.cos(ang)).add(up.scale(Mth.sin(ang))).scale(radius * 2.6F);
            Vec3 u = up.scale(Mth.cos(ang)).subtract(left.scale(Mth.sin(ang))).scale(radius * 2.6F);
            quad(buffers.getBuffer(type(VoidFx.VORTEX)), mat, Vec3.ZERO, l.subtract(u), l.scale(-1).subtract(u), l.scale(-1).add(u), l.add(u),
                    VoidFx.VORTEX, 37, r, g, b, 220);
        }
        float s = radius * 1.55F;
        Vec3 l = left.scale(s), u = up.scale(s);
        quad(buffers.getBuffer(type(VoidFx.ORB)), mat, Vec3.ZERO, l.subtract(u), l.scale(-1).subtract(u), l.scale(-1).add(u), l.add(u),
                VoidFx.ORB, VoidFx.seedOrb(variant, VoidFx.RUSH + VoidFx.CHARGED), r, g, b, 255);
    }

    private static float ease(float t) {
        return t * t * (3F - 2F * t);
    }

    /** Corners in order (local 0,0) (1,0) (1,1) (0,1). */
    private static void quad(VertexConsumer vc, Matrix4f mat, Vec3 cam, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int effect, int seed,
                             int r, int g, int bl, int al) {
        float v0 = effect + 2F;
        vert(vc, mat, cam, a, seed + 0.001F, v0 + 0.001F, r, g, bl, al);
        vert(vc, mat, cam, b, seed + 0.999F, v0 + 0.001F, r, g, bl, al);
        vert(vc, mat, cam, c, seed + 0.999F, v0 + 0.999F, r, g, bl, al);
        vert(vc, mat, cam, d, seed + 0.001F, v0 + 0.999F, r, g, bl, al);
    }

    private static void vert(VertexConsumer vc, Matrix4f mat, Vec3 cam, Vec3 p, float u, float v, int r, int g, int b, int a) {
        vc.addVertex(mat, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).setUv(u, v).setColor(r, g, b, a);
    }
}
