package com.projectzero.client.magic.glyph;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Builds the meshes of the monsters' circles and draws them texture by texture, so eighty circles on a floor cost a
 * handful of draw calls. A circle lies in the local XY plane; its art (tools/textures/enemy_glyphs.py) is white and
 * additive and gets its colour here. Discs are cut into wedges, so they can draw themselves in and break apart.
 */
public final class GlyphBatch {
    /** Share of a texture's half-width that the art fills. */
    private static final float FILL = 0.93F;
    private static final Set<String> ELEMENTS = Set.of("arcane", "sun", "frost", "storm", "hex", "soul", "blight", "geomancy");
    /** Figures that have a right way up; they sway instead of spinning. */
    private static final Set<String> UPRIGHT = Set.of("timetable", "forge", "ledger", "draft", "strings", "warpaint", "tide", "bones", "web");
    static final ResourceLocation RING = enemy("ring"), CONE = enemy("cone"), HAND = enemy("hand");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/magic/glow.png");
    private static final Map<String, Art> ARTS = new HashMap<>();

    /** The textures of a design; the players' element circles have two layers more. */
    record Art(ResourceLocation outer, ResourceLocation inner, @Nullable ResourceLocation band, @Nullable ResourceLocation centre,
               ResourceLocation sign, ResourceLocation wall, boolean upright, boolean clock) {}

    /** Height of the floor at a point of the circle's plane, relative to its centre. */
    interface Floor { float at(float x, float y); }

    private static final class Quads {
        float[] v = new float[8 * 256];
        int n;

        void add(float x, float y, float z, float u, float w, float r, float g, float b) {
            if (n + 8 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
            v[n++] = x; v[n++] = y; v[n++] = z; v[n++] = u; v[n++] = w; v[n++] = r; v[n++] = g; v[n++] = b;
        }
    }

    private final Map<ResourceLocation, Quads> quads = new LinkedHashMap<>();
    private final Vector3f tmp = new Vector3f();
    /** Seen from both sides (in the air) or from above only (on a floor). */
    private boolean twoSided = true;
    private boolean mirror;
    private @Nullable Floor floor;

    private static ResourceLocation enemy(String name) {
        return ProjectZero.id("textures/entity/magic/enemy/" + name + ".png");
    }

    static Art art(String style) {
        return ARTS.computeIfAbsent(style, s -> {
            if (!ELEMENTS.contains(s)) return new Art(enemy(s + "_outer"), enemy(s + "_inner"), null, null, enemy(s + "_sign"), enemy(s + "_wall"),
                    UPRIGHT.contains(s), s.equals("timetable"));
            String hd = "textures/entity/magic/hd/";
            return new Art(ProjectZero.id(hd + "outer_" + s + "_hi.png"), ProjectZero.id(hd + "inner_" + s + "_hi.png"), ProjectZero.id(hd + "band_" + s + "_hi.png"),
                    ProjectZero.id(hd + "sigil_" + s + "_hi.png"), ProjectZero.id(hd + "sub_" + s + ".png"), enemy("runes_wall"), false, false);
        });
    }

    /** What follows lies on a floor and is seen from above; null for circles in the air. */
    void onFloor(@Nullable Floor f) {
        floor = f;
        twoSided = f == null;
        mirror = f != null;
    }

    void flush(MultiBufferSource buffers) {
        quads.forEach((tex, q) -> {
            if (q.n == 0) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(tex));
            for (int i = 0; i < q.n; i += 8) {
                vc.addVertex(q.v[i], q.v[i + 1], q.v[i + 2]).setColor(q.v[i + 5], q.v[i + 6], q.v[i + 7], 1F).setUv(q.v[i + 3], q.v[i + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
            }
            q.n = 0;
        });
    }

    /** Textures used so far, for ending their batches. */
    Set<ResourceLocation> textures() { return quads.keySet(); }

    private void quad(ResourceLocation tex, Matrix4f m, float[][] p, int rgb, float k) {
        Quads q = quads.computeIfAbsent(tex, t -> new Quads());
        float r = Math.min(1F, (rgb >> 16 & 255) / 255F * k), g = Math.min(1F, (rgb >> 8 & 255) / 255F * k), b = Math.min(1F, (rgb & 255) / 255F * k);
        for (int side = 0; side < (twoSided ? 2 : 1); side++) for (int i = 0; i < 4; i++) {
            float[] c = p[side == 0 && twoSided ? i : 3 - i];                                // a floor circle faces up, which is away from its z
            m.transformPosition(c[0], c[1], c[2], tmp);
            q.add(tmp.x, tmp.y, tmp.z, c[3], c[4], r, g, b);
        }
    }

    /**
     * A ring-shaped piece of a disc texture, from {@code f0} to {@code f1} of the art's radius.
     *
     * @param sweep   how much of it is drawn yet, clockwise from the top
     * @param shatter 0 whole, up to 1 its wedges have flown apart
     */
    void disc(ResourceLocation tex, PoseStack pose, float radius, float f0, float f1, float rot, float sweep, float shatter, int rgb, float k) {
        if (k <= 0.01F || sweep <= 0F || radius <= 0.01F) return;
        Matrix4f m = pose.last().pose();
        int segs = Mth.clamp(12 + (int) (radius * 7), 16, 48) / 8 * 8;
        int rings = floor == null ? 1 : Math.max(1, Math.round(radius * (f1 - f0) / 0.7F));
        float drawn = segs * Math.min(1F, sweep), turn = rot * Mth.DEG_TO_RAD;
        for (int i = 0; i < Mth.ceil(drawn); i++) {
            float a0 = Mth.HALF_PI - i * Mth.TWO_PI / segs, a1 = Mth.HALF_PI - (i + Math.min(1F, drawn - i)) * Mth.TWO_PI / segs;
            float ox = 0, oy = 0, oz = 0, slip = 0;
            if (shatter > 0F) {
                int piece = i * 8 / segs;
                float mid = Mth.HALF_PI - (piece + 0.5F) * Mth.TWO_PI / 8, far = shatter * radius * (0.35F + 0.12F * (piece * 5 % 4));
                ox = Mth.cos(mid) * far;
                oy = Mth.sin(mid) * far;
                oz = (piece % 2 == 0 ? -1 : 1) * shatter * radius * 0.25F;
                slip = (piece % 3 - 1) * shatter * 0.5F;
            }
            for (int j = 0; j < rings; j++) {
                float g0 = Mth.lerp(j / (float) rings, f0, f1), g1 = Mth.lerp((j + 1F) / rings, f0, f1);
                quad(tex, m, new float[][] {corner(g0, a0, slip, radius, turn, ox, oy, oz), corner(g0, a1, slip, radius, turn, ox, oy, oz),
                        corner(g1, a1, slip, radius, turn, ox, oy, oz), corner(g1, a0, slip, radius, turn, ox, oy, oz)}, rgb, k);
            }
        }
    }

    private float[] corner(float f, float a, float slip, float radius, float turn, float ox, float oy, float oz) {
        float x = Mth.cos(a + slip) * f * radius + ox, y = Mth.sin(a + slip) * f * radius + oy;
        float t = a - turn, u = Mth.cos(t) * f * FILL * 0.5F;
        return new float[] {x, y, floor == null ? oz : -floor.at(x, y), 0.5F + (mirror ? -u : u), 0.5F - Mth.sin(t) * f * FILL * 0.5F};
    }

    /** A band standing on the rim: {@code tex} runs round it {@code reps} times, its foot at {@code z0}, its top at {@code z1}. */
    void wall(ResourceLocation tex, PoseStack pose, float r0, float r1, float z0, float z1, float rot, int reps, float sweep, int rgb, float k) {
        if (k <= 0.01F || sweep <= 0F) return;
        boolean was = twoSided;
        twoSided = true;
        Matrix4f m = pose.last().pose();
        int per = Math.max(4, 32 / reps), segs = per * reps;
        for (int i = 0; i < segs * Math.min(1F, sweep); i++) {
            float a0 = rot * Mth.DEG_TO_RAD + i * Mth.TWO_PI / segs, a1 = rot * Mth.DEG_TO_RAD + (i + 1) * Mth.TWO_PI / segs;
            float u0 = (i % per) / (float) per, u1 = u0 + 1F / per;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float d0 = floor == null ? 0 : -floor.at(c0 * r0, s0 * r0), d1 = floor == null ? 0 : -floor.at(c1 * r0, s1 * r0);
            quad(tex, m, new float[][] {{c0 * r0, s0 * r0, z0 + d0, u0, 1}, {c1 * r0, s1 * r0, z0 + d1, u1, 1},
                    {c1 * r1, s1 * r1, z1 + d1, u1, 0}, {c0 * r1, s0 * r1, z1 + d0, u0, 0}}, rgb, k);
        }
        twoSided = was;
    }

    private void glow(PoseStack pose, float s, int rgb, float k) {
        if (k <= 0.01F) return;
        float z = floor == null ? 0 : 0.01F;
        quad(GLOW, pose.last().pose(), new float[][] {{-s, -s, z, 0, 1}, {s, -s, z, 1, 1}, {s, s, z, 1, 0}, {-s, s, z, 0, 0}}, rgb, k);
    }

    /**
     * A whole circle.
     *
     * @param t      its age in ticks, for turning
     * @param grow   0 to 1 while it draws itself in
     * @param charge 0 to 1 towards the moment it goes off (the hands of the station clock run on this)
     * @param base   which way its figure stands, in degrees
     * @param wall   height of the letters on the rim, 0 for none; negative is up for a circle on the floor
     */
    void circle(Art art, PoseStack pose, float radius, float t, float grow, float charge, float base, float wall, float shatter, int core, int edge, float b) {
        if (b <= 0.01F || radius <= 0.02F) return;
        glow(pose, radius * 1.15F, edge, b * 0.22F * grow * (1F - shatter));
        float spin = base + t * 0.9F;
        disc(art.outer, pose, radius * (1F + 0.12F * (1F - Math.min(1F, grow * 1.6F))), art.band == null ? 0.64F : 0.78F, 1.07F, spin, Math.min(1F, grow * 1.6F), shatter, edge, b);
        float in = Mth.clamp(grow * 2F - 0.9F, 0F, 1F), size = radius * (1.3F - 0.3F * in);
        if (art.band != null) {
            disc(art.band, pose, radius, 0F, 0.86F, -t * 1.4F, in, shatter, edge, b * in);
            disc(art.inner, pose, size, 0F, 0.66F, t * 2F, 1F, shatter, core, b * in * 0.9F);
            disc(art.centre, pose, size, 0F, 0.5F, base, 1F, shatter, core, b * in);
        } else {
            float turn = art.upright ? base + 5F * Mth.sin(t * 0.07F) : -t * 1.2F;
            disc(art.inner, pose, size, 0F, 0.745F, turn, 1F, shatter, core, b * in);
        }
        if (art.clock && in > 0F && shatter <= 0F) {
            float full = (mirror ? 360F : -360F) * Math.min(1F, charge);              // clockwise, from whichever side it is seen
            hand(pose, radius * 0.66F, radius * 0.05F, base + full, core, b * in);
            hand(pose, radius * 0.42F, radius * 0.07F, base + full / 12F, core, b * in);
        }
        if (wall != 0F && shatter <= 0F) {
            wall(art.wall, pose, radius, radius * 1.04F, 0F, wall * in, -t * 1.1F, Math.max(1, Math.round(radius * 0.8F)), in, edge, b * 0.85F * in);
        }
    }

    private void hand(PoseStack pose, float length, float w, float deg, int rgb, float k) {
        float a = deg * Mth.DEG_TO_RAD, c = Mth.cos(a), s = Mth.sin(a), z = floor == null ? 0 : -0.02F;
        float dx = -s, dy = c;
        quad(HAND, pose.last().pose(), new float[][] {{-dy * w - dx * w, dx * w - dy * w, z, 0, 1}, {dy * w - dx * w, -dx * w - dy * w, z, 1, 1},
                {dy * w + dx * length, -dx * w + dy * length, z, 1, 0}, {-dy * w + dx * length, dx * w + dy * length, z, 0, 0}}, rgb, k);
    }

    /** A small circle in one piece. */
    void sign(Art art, PoseStack pose, float radius, float rot, float grow, float shatter, int core, int edge, float b) {
        glow(pose, radius * 1.3F, edge, b * 0.35F * grow);
        disc(art.sign, pose, radius * (0.6F + 0.4F * grow), 0F, 1.07F, rot, grow, shatter, core, b);
        disc(RING, pose, radius * 1.18F, 0.8F, 1.07F, 0F, grow, shatter, edge, b * 0.8F);
    }
}
