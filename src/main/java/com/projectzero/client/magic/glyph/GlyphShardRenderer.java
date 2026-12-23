package com.projectzero.client.magic.glyph;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.den.DenRules;
import com.projectzero.den.mob.GlyphShardEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws the shards of the roof circles as small solid models, point first along their flight (DESIGN-DOCUMENT §38). */
public class GlyphShardRenderer extends EntityRenderer<GlyphShardEntity> {
    private static final ResourceLocation BEAM = ProjectZero.id("textures/entity/magic/beam.png");
    private static final float SCALE = 1.3F;

    public GlyphShardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(GlyphShardEntity s) {
        return ProjectZero.id("textures/entity/magic/enemy/shard/" + s.kind().name().toLowerCase(java.util.Locale.ROOT) + ".png");
    }

    @Override
    public void render(GlyphShardEntity s, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = s.since() + partial, grow = 1F, sink = 0F;
        Vector3f d = new Vector3f(s.heading());
        pose.pushPose();
        switch (s.state()) {
            case GlyphShardEntity.FORMING -> {
                grow = Mth.clamp(t / (DenRules.SHARD_FORM_TICKS * 0.8F), 0.02F, 1F);
                // Drawn back a little before it is let go.
                sink = -0.5F * Mth.clamp((t - DenRules.SHARD_FORM_TICKS + 6F) / 6F, 0F, 1F);
            }
            case GlyphShardEntity.STUCK -> {
                sink = 0.4F;
                float shake = 0.09F * Math.max(0F, 1F - t / 7F);                      // it quivers where it struck
                d.add(Mth.sin(t * 2.6F) * shake, 0F, Mth.cos(t * 2.3F) * shake).normalize();
            }
            default -> { }
        }
        if (s.kind() == GlyphShardEntity.Kind.NEEDLE && s.state() != GlyphShardEntity.FORMING) thread(s, d, partial, pose, buffers);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), d));
        if (s.state() == GlyphShardEntity.FORMING) pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((1F - grow) * 540F));
        pose.scale(SCALE * grow, SCALE * grow, SCALE * grow);
        pose.translate(0, 0, sink);
        model(s.kind(), pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(s))), 1F);
        model(s.kind(), pose.last(), buffers.getBuffer(RenderType.eyes(getTextureLocation(s))), s.state() == GlyphShardEntity.FORMING ? 0.9F - 0.5F * grow : 0.35F);
        pose.popPose();
        super.render(s, yaw, partial, pose, buffers, light);
    }

    /** The parts of each shard: from z, half width, half height, to z, half width, half height. The point is at z 0. */
    private static void model(GlyphShardEntity.Kind kind, PoseStack.Pose p, VertexConsumer vc, float k) {
        switch (kind) {
            case STAR -> {
                prism(p, vc, -1.9F, 0F, 0F, -0.75F, 0.2F, 0.2F, k);
                prism(p, vc, -0.75F, 0.2F, 0.2F, 0F, 0F, 0F, k);
                prism(p, vc, -1.25F, 0F, 0.04F, -0.75F, 0.46F, 0.04F, k);
                prism(p, vc, -0.75F, 0.46F, 0.04F, -0.45F, 0F, 0.04F, k);
                prism(p, vc, -1.25F, 0.04F, 0F, -0.75F, 0.04F, 0.46F, k);
                prism(p, vc, -0.75F, 0.04F, 0.46F, -0.45F, 0.04F, 0F, k);
            }
            case NAIL -> {
                prism(p, vc, -1.75F, 0.075F, 0.075F, -0.3F, 0.06F, 0.06F, k);
                prism(p, vc, -0.3F, 0.06F, 0.06F, 0F, 0F, 0F, k);
                prism(p, vc, -1.9F, 0.2F, 0.2F, -1.75F, 0.17F, 0.17F, k);
                prism(p, vc, -1.6F, 0.3F, 0.012F, -0.75F, 0.3F, 0.012F, k);           // the slip with the sentence on it
            }
            case BLADE -> {
                prism(p, vc, -1.35F, 0.17F, 0.045F, -0.35F, 0.19F, 0.045F, k);
                prism(p, vc, -0.35F, 0.19F, 0.045F, 0F, 0F, 0.01F, k);
                prism(p, vc, -1.47F, 0.4F, 0.09F, -1.35F, 0.4F, 0.09F, k);
                prism(p, vc, -1.9F, 0.055F, 0.055F, -1.47F, 0.055F, 0.055F, k);
                prism(p, vc, -2.02F, 0.1F, 0.1F, -1.9F, 0.1F, 0.1F, k);
            }
            case SPEAR -> {
                prism(p, vc, -2.4F, 0.05F, 0.05F, -0.75F, 0.05F, 0.05F, k);
                prism(p, vc, -0.85F, 0.11F, 0.11F, -0.7F, 0.11F, 0.11F, k);
                prism(p, vc, -0.7F, 0.07F, 0.05F, -0.45F, 0.24F, 0.05F, k);
                prism(p, vc, -0.45F, 0.24F, 0.05F, 0F, 0F, 0.01F, k);
            }
            case CHALK -> {
                prism(p, vc, -1.7F, 0.13F, 0.13F, -0.4F, 0.13F, 0.13F, k);
                prism(p, vc, -0.4F, 0.13F, 0.13F, 0F, 0F, 0F, k);
                prism(p, vc, -1.55F, 0.15F, 0.15F, -1.4F, 0.15F, 0.15F, k);
            }
            case NEEDLE -> {
                prism(p, vc, -2.0F, 0.045F, 0.045F, 0F, 0F, 0F, k);
                prism(p, vc, -2.4F, 0.03F, 0.03F, -2.2F, 0.11F, 0.03F, k);
                prism(p, vc, -2.2F, 0.11F, 0.03F, -2.0F, 0.045F, 0.03F, k);
            }
            case ICICLE -> icicle(p, vc, k);
            case SWORD -> {
                prism(p, vc, -1.55F, 0.12F, 0.035F, -0.3F, 0.1F, 0.035F, k);
                prism(p, vc, -0.3F, 0.1F, 0.035F, 0F, 0F, 0.01F, k);
                prism(p, vc, -1.66F, 0.34F, 0.06F, -1.55F, 0.3F, 0.06F, k);
                prism(p, vc, -2.05F, 0.045F, 0.045F, -1.66F, 0.045F, 0.045F, k);
                prism(p, vc, -2.18F, 0.09F, 0.09F, -2.05F, 0.09F, 0.09F, k);
            }
        }
    }

    /** A long icicle with two smaller ones frozen to its root; also the arrow of the Hoarkin. */
    static void icicle(PoseStack.Pose p, VertexConsumer vc, float k) {
        prism(p, vc, -2.0F, 0.06F, 0.06F, -1.75F, 0.26F, 0.26F, k);
        prism(p, vc, -1.75F, 0.26F, 0.26F, -0.9F, 0.15F, 0.15F, k);
        prism(p, vc, -0.9F, 0.15F, 0.15F, 0F, 0F, 0F, k);
        prism(p, vc, -1.9F, 0.38F, 0.08F, -1.05F, 0.2F, 0.02F, k);
        prism(p, vc, -1.85F, 0.08F, 0.36F, -1.2F, 0.02F, 0.2F, k);
    }

    /** A four-sided piece between two cross sections, shaded side by side, with caps. */
    static void prism(PoseStack.Pose p, VertexConsumer vc, float z0, float w0, float h0, float z1, float w1, float h1, float k) {
        float[][] a = {{-w0, -h0}, {w0, -h0}, {w0, h0}, {-w0, h0}}, b = {{-w1, -h1}, {w1, -h1}, {w1, h1}, {-w1, h1}};
        float[] shade = {0.62F, 0.85F, 1F, 0.75F};
        float v0 = 1F + z0 / 2.4F, v1 = 1F + z1 / 2.4F;                               // the texture runs from the butt (top) to the point
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            put(p, vc, a[i][0], a[i][1], z0, 0.03F, v0, shade[i] * k);
            put(p, vc, a[j][0], a[j][1], z0, 0.97F, v0, shade[i] * k);
            put(p, vc, b[j][0], b[j][1], z1, 0.97F, v1, shade[i] * k);
            put(p, vc, b[i][0], b[i][1], z1, 0.03F, v1, shade[i] * k);
        }
        for (float[][] cap : new float[][][] {a, b}) for (float[] c : cap) put(p, vc, c[0], c[1], cap == a ? z0 : z1, c[0] < 0 ? 0.03F : 0.97F, cap == a ? v0 : v1, 0.9F * k);
    }

    private static void put(PoseStack.Pose p, VertexConsumer vc, float x, float y, float z, float u, float v, float c) {
        vc.addVertex(p, x, y, z).setColor(c, c, c, 1F).setUv(u, Mth.clamp(v, 0.01F, 0.99F)).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
    }

    /** The puppeteer's thread from the needle's eye to her hands. */
    private static void thread(GlyphShardEntity s, Vector3f d, float partial, PoseStack pose, MultiBufferSource buffers) {
        Entity maker = s.maker();
        if (maker == null) return;
        Vec3 a = new Vec3(d).scale(-2.5), b = maker.getPosition(partial).add(0, maker.getBbHeight() * 0.7, 0).subtract(s.getPosition(partial));
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(BEAM));
        Vec3 dir = b.subtract(a), side = dir.cross(new Vec3(0, 1, 0)).normalize().scale(0.035), up = new Vec3(0, 0.035, 0);
        int n = 10;
        for (Vec3 w : new Vec3[] {side, up}) for (int i = 0; i < n; i++) {
            Vec3 p = sag(a, b, i / (float) n), q = sag(a, b, (i + 1F) / n);
            Vec3[] c = {p.subtract(w), p.add(w), q.add(w), q.subtract(w)};
            float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
            for (int side2 = 0; side2 < 2; side2++) for (int k = 0; k < 4; k++) {
                int m = side2 == 0 ? k : 3 - k;
                vc.addVertex(pose.last(), (float) c[m].x, (float) c[m].y, (float) c[m].z).setColor(1F, 0.55F, 0.6F, 1F).setUv(uv[m][0], uv[m][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            }
        }
    }

    private static Vec3 sag(Vec3 a, Vec3 b, float f) {
        return a.lerp(b, f).add(0, -Mth.sin(f * Mth.PI) * 0.5, 0);
    }
}
