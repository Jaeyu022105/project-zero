package com.projectzero.client.sea.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.sea.ship.ShipKind;
import com.projectzero.sea.ship.ShipPiece;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of a ship (DESIGN-DOCUMENT §36l), in blocks: x to the left, y up from the keel, z ahead. The hull is laid
 * plank over plank between ribs, as the old northern ships were. Straight planks and whole pixels keep it Minecraft.
 * The sheet comes from {@code tools/textures/ships.py}.
 */
final class ShipMesh {
    /** Tiles of the sheet: left, top, in pixels. All are 16 high; the first three are 32 wide. */
    private static final int[] TAR = {0, 0}, OAK = {32, 0}, DECK = {64, 0}, CARVED = {96, 0}, MAST = {112, 0}, ROPE = {0, 16}, IRON = {16, 16},
            LANTERN = {32, 16}, EYE = {96, 16}, FLEECE = {0, 32}, INSIDE = {16, 32}, TOOTH = {32, 32}, CHEST = {48, 32};
    private static final int[][] SHIELDS = {{48, 16}, {64, 16}, {80, 16}, {112, 16}};
    private static final float SHEET = 128F;

    private record Quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1, float v1, Vector3f n, boolean glows) {}

    private static final ShipMesh[] MADE = new ShipMesh[ShipKind.values().length];

    static ShipMesh of(ShipKind kind) {
        ShipMesh m = MADE[kind.ordinal()];
        if (m == null) MADE[kind.ordinal()] = m = new ShipMesh(kind);
        return m;
    }

    private final ShipKind kind;
    private final boolean big;
    private final List<Quad> quads = new ArrayList<>();
    /** The same planks, sorted by the piece they go with when she breaks. */
    private final java.util.Map<ShipPiece, List<Quad>> pieces = new java.util.EnumMap<>(ShipPiece.class);
    /** The steering oar, about its own pivot. */
    private final List<Quad> oar = new ArrayList<>();
    final Vector3f oarAt;
    /** The mouth of the hull from stern to stem: half width and height at each station. No sea is drawn below it. */
    final float[][] mouth;
    /** Foot and top of the mast, and the sail's width and height when it is set. */
    final float mastZ, mastFoot, mastTop, sailWide, sailHigh;

    private List<Quad> into = quads;

    private ShipMesh(ShipKind kind) {
        this.kind = kind;
        big = kind == ShipKind.LONGSHIP;
        mastZ = big ? 0.6F : 0.35F;
        mastFoot = big ? 0.85F : 0.32F;
        mastTop = big ? 11.2F : 4.3F;
        sailWide = big ? 9.6F : 3.1F;
        sailHigh = big ? 7.2F : 2.55F;
        int stations = big ? 16 : 8, strakes = big ? 7 : 4;
        mouth = new float[stations + 1][];
        hull(stations, strakes);
        ends();
        inside(stations);
        int hull = quads.size();
        rig();
        for (int i = 0; i < quads.size(); i++) {
            Quad q = quads.get(i);
            // ropes have nothing left to hold
            if (i >= hull && q.u0 * SHEET < ROPE[0] + 16 && q.v1 * SHEET >= ROPE[1] && q.v1 * SHEET < ROPE[1] + 16) continue;
            ShipPiece piece = i >= hull ? ShipPiece.MAST : ShipPiece.at(kind, (q.a.x + q.c.x) / 2, (q.a.z + q.c.z) / 2);
            pieces.computeIfAbsent(piece, k -> new ArrayList<>()).add(q);
        }
        oarAt = p(-0.62F, 0.93F, 0).add(-0.12F, 0.1F, 0);
        into = oar;
        steeringOar();
        into = quads;
    }

    // ------------------------------------------------------------------ the lines of the hull

    /** A point of the hull's skin: s from -1 at the stern to 1 at the stem, h from 0 at the keel to 1 at the rail; left side. */
    private Vector3f p(float s, float h, float out) {
        float a = Math.abs(s), full = (float) (1 - Math.pow(a, 2.6));
        float keel = (float) ((big ? 0.75 : 0.28) * Math.pow(a, 5)), rail = (float) (kind.side + (big ? 1.55 : 0.55) * Math.pow(a, 3.2));
        float wide = (float) (kind.beam * 0.5 * full * Math.pow(h, 0.30 + 0.45 * a)) + out;
        return new Vector3f(Math.max(0.02F, wide), Mth.lerp(h, keel, rail), (float) (s * kind.length * 0.5 * (0.87 + 0.13 * h)));
    }

    private static Vector3f flip(Vector3f v) { return new Vector3f(-v.x, v.y, v.z); }

    private void hull(int stations, int strakes) {
        for (int i = 0; i < stations; i++) {
            float s0 = i * 2F / stations - 1, s1 = (i + 1) * 2F / stations - 1;
            for (int k = 0; k < strakes; k++) {
                float h0 = Math.max(0, (k - 0.12F) / strakes), h1 = (k + 1F) / strakes;
                float thick = big ? 0.09F : 0.055F;
                int[] skin = k >= strakes - 2 && (big ? k == strakes - 1 : true) ? OAK : TAR;
                float v = (k & 1) * 8, len = p(s0, h1, 0).distance(p(s1, h1, 0)) * 16;
                float u = (i * 13) % Math.max(1, (int) (32 - len));
                // each plank laps over the one below it
                Vector3f a = p(s0, h0, thick * 1.7F), b = p(s1, h0, thick * 1.7F), c = p(s1, h1, thick), d = p(s0, h1, thick);
                Vector3f a2 = p(s0, h0, 0), b2 = p(s1, h0, 0), c2 = p(s1, h1, 0), d2 = p(s0, h1, 0);
                both(a, b, c, d, skin[0] + u, skin[1] + v + 8, skin[0] + u + len, skin[1] + v);
                both(b2, a2, d2, c2, INSIDE[0], INSIDE[1] + 8, INSIDE[0] + 16, INSIDE[1]);
                both(a2, b2, b, a, TAR[0], TAR[1], TAR[0] + len, TAR[1] + 1);
            }
            // the rail
            for (int side = -1; side <= 1; side += 2) {
                Vector3f a = p(s0, 1, 0.02F), b = p(s1, 1, 0.02F);
                if (side < 0) {
                    a = flip(a);
                    b = flip(b);
                }
                bar(a, b, big ? 0.11F : 0.06F, big ? 0.10F : 0.05F, OAK);
            }
        }
        for (int i = 0; i <= stations; i++) {
            Vector3f r = p(i * 2F / stations - 1, 1, -0.02F);
            mouth[i] = new float[]{r.x, r.y - 0.04F, r.z};
        }
        // the keel under it all
        for (int i = 0; i < stations; i++) {
            Vector3f a = p(i * 2F / stations - 1, 0, 0), b = p((i + 1) * 2F / stations - 1, 0, 0);
            a.x = b.x = 0;
            bar(a, b, big ? 0.13F : 0.07F, big ? 0.16F : 0.09F, TAR);
        }
    }

    /** Stem and stern: posts that sweep up out of the planks; a beast in front and a curled tail behind on the longship. */
    private void ends() {
        for (int end = -1; end <= 1; end += 2) {
            Vector3f foot = p(end, 0, 0), top = p(end, 1, 0);
            foot.x = top.x = 0;
            Vector3f from = foot;
            float w = big ? 0.17F : 0.085F;
            for (int i = 1; i <= 4; i++) {
                Vector3f to = p(end, i / 4F, 0);
                to.x = 0;
                to.z += end * 0.05F;
                bar(from, to, w, w * 1.5F, CARVED);
                from = to;
            }
            if (!big) {
                Vector3f tip = new Vector3f(0, from.y + 0.42F, from.z + end * 0.10F);
                bar(from, tip, w * 0.9F, w * 1.2F, CARVED);
                box(-0.12F, tip.y - 0.06F, tip.z - 0.12F, 0.12F, tip.y + 0.12F, tip.z + 0.12F, OAK, false);
                continue;
            }
            // the neck or tail: a rising curve of ever thinner timbers
            float[][] curve = end > 0
                    ? new float[][]{{0.55F, 0.75F}, {0.85F, 1.6F}, {0.75F, 2.45F}, {0.95F, 3.1F}}
                    : new float[][]{{-0.5F, 0.8F}, {-0.75F, 1.7F}, {-0.55F, 2.6F}, {0.05F, 3.05F}, {0.62F, 2.85F}, {0.72F, 2.35F}, {0.4F, 2.1F}};
            float baseY = from.y, baseZ = from.z;
            for (int i = 0; i < curve.length; i++) {
                Vector3f to = new Vector3f(0, baseY + curve[i][1], baseZ + curve[i][0]);
                float t = w * (1.15F - i * (end > 0 ? 0.06F : 0.10F));
                bar(from, to, t, t * 1.45F, CARVED);
                // a crest of spikes down its back
                if (end > 0) bar(mid(from, to).add(0, 0.05F, -0.2F), mid(from, to).add(0, 0.38F, -0.46F), 0.05F, 0.09F, TAR);
                from = to;
            }
            if (end > 0) head(from.y, from.z);
            else {
                // the stern lantern hangs where the helmsman sees by it
                bar(new Vector3f(0, baseY + 0.9F, baseZ - 0.4F), new Vector3f(0, baseY + 1.5F, baseZ + 0.62F), 0.05F, 0.05F, IRON);
                box(-0.03F, baseY + 1.2F, baseZ + 0.55F, 0.03F, baseY + 1.45F, baseZ + 0.61F, IRON, false);
                box(-0.17F, baseY + 0.78F, baseZ + 0.41F, 0.17F, baseY + 1.2F, baseZ + 0.75F, LANTERN, true);
                box(-0.21F, baseY + 1.18F, baseZ + 0.37F, 0.21F, baseY + 1.26F, baseZ + 0.79F, IRON, false);
                box(-0.21F, baseY + 0.72F, baseZ + 0.37F, 0.21F, baseY + 0.8F, baseZ + 0.79F, IRON, false);
            }
        }
    }

    /** The beast at the stem: long jaws, open, with teeth, horns laid back and a painted eye. */
    private void head(float y, float z) {
        box(-0.24F, y - 0.22F, z - 0.32F, 0.24F, y + 0.32F, z + 0.38F, CARVED, false);
        box(-0.17F, y + 0.0F, z + 0.36F, 0.17F, y + 0.24F, z + 1.12F, CARVED, false);
        box(-0.12F, y + 0.22F, z + 0.9F, 0.12F, y + 0.34F, z + 1.1F, TAR, false);
        bar(new Vector3f(0, y - 0.18F, z + 0.2F), new Vector3f(0, y - 0.34F, z + 0.98F), 0.14F, 0.07F, CARVED);
        for (int side = -1; side <= 1; side += 2) {
            for (int t = 0; t < 4; t++) {
                float tz = z + 0.52F + t * 0.16F;
                box(side * 0.13F - 0.03F, y - 0.1F, tz, side * 0.13F + 0.03F, y + 0.02F, tz + 0.06F, TOOTH, false);
                box(side * 0.10F - 0.025F, y - 0.26F - t * 0.03F, tz - 0.06F, side * 0.10F + 0.025F, y - 0.15F - t * 0.03F, tz, TOOTH, false);
            }
            float x = side * 0.245F;
            Vector3f a = new Vector3f(x, y + 0.02F, z + 0.06F), b = new Vector3f(x, y + 0.02F, z + 0.34F), c = new Vector3f(x, y + 0.26F, z + 0.34F), d = new Vector3f(x, y + 0.26F, z + 0.06F);
            quad(a, b, c, d, EYE[0] + 4, EYE[1] + 11, EYE[0] + 12, EYE[1] + 5, false);
            bar(new Vector3f(side * 0.16F, y + 0.28F, z - 0.1F), new Vector3f(side * 0.34F, y + 0.62F, z - 0.55F), 0.07F, 0.07F, TOOTH);
            bar(new Vector3f(side * 0.34F, y + 0.62F, z - 0.55F), new Vector3f(side * 0.30F, y + 0.95F, z - 0.72F), 0.045F, 0.045F, TOOTH);
            bar(new Vector3f(side * 0.22F, y + 0.02F, z - 0.2F), new Vector3f(side * 0.46F, y + 0.12F, z - 0.52F), 0.03F, 0.11F, TAR);
        }
    }

    private void inside(int stations) {
        // the boards lie above the water she floats in, or a calm sea would stand on them
        float deck = big ? 1.10F : 0.44F;
        for (int i = 1; i < stations - 1; i++) {
            float s0 = i * 2F / stations - 1, s1 = (i + 1) * 2F / stations - 1;
            float a = at(s0, deck), b = at(s1, deck), z0 = p(s0, 0.3F, 0).z, z1 = p(s1, 0.3F, 0).z;
            if (a < 0.1F || b < 0.1F) continue;
            float len = (z1 - z0) * 16;
            for (int side = -1; side <= 1; side += 2) {
                for (float x = 0; x < Math.max(a, b); x += 1) {
                    float x0 = Math.min(a, x), x1 = Math.min(a, x + 1), y0 = Math.min(b, x), y1 = Math.min(b, x + 1);
                    quad(new Vector3f(side * x0, deck, z0), new Vector3f(side * x1, deck, z0), new Vector3f(side * y1, deck, z1), new Vector3f(side * y0, deck, z1),
                            DECK[0], DECK[1], DECK[0] + len, DECK[1] + 16, false, true);
                }
            }
        }
        for (int i = 1; i < stations; i += big ? 1 : 2) {
            float s = i * 2F / stations - 1;
            Vector3f from = p(s, 0.05F, -0.05F);
            for (float h : new float[]{0.3F, 0.65F, 0.97F}) {
                Vector3f to = p(s, h, -0.06F);
                if (to.x > 0.12F) {
                    bar(from, to, big ? 0.07F : 0.04F, big ? 0.07F : 0.04F, OAK);
                    bar(flip(from), flip(to), big ? 0.07F : 0.04F, big ? 0.07F : 0.04F, OAK);
                }
                from = to;
            }
        }
        // benches: a plank from side to side for the small boat, sea chests with a fleece for the big one
        for (int i = 0; i < kind.seats.length; i++) {
            float x = (float) kind.seats[i].x, y = (float) kind.seats[i].y, z = (float) kind.seats[i].z;
            if (big && i > 0) {
                box(x - 0.42F, deck, z - 0.26F, x + 0.42F, y - 0.06F, z + 0.26F, CHEST, false);
                box(x - 0.45F, y - 0.06F, z - 0.29F, x + 0.45F, y, z + 0.29F, FLEECE, false);
            } else {
                float half = at(z / ((float) kind.length * 0.5F * 0.94F), y - 0.05F) - 0.02F;
                bar(new Vector3f(-half, y - 0.05F, z), new Vector3f(half, y - 0.05F, z), 0.05F, big ? 0.32F : 0.17F, DECK);
                if (big) {
                    // the helmsman sits high, to see over the rail and past the sail
                    box(-0.45F, y - 0.01F, z - 0.27F, 0.45F, y + 0.03F, z + 0.27F, FLEECE, false);
                    box(-0.55F, deck, z - 0.3F, 0.55F, y - 0.1F, z + 0.3F, CHEST, false);
                }
            }
        }
        if (!big) return;
        // shields along the rail, overlapping
        int n = 11;
        for (int i = 0; i < n; i++) {
            float s = (i - (n - 1) / 2F) * 0.112F;
            Vector3f a = p(s, 0.93F, 0.17F), b = p(s + 0.01F, 0.93F, 0.17F), low = p(s, 0.72F, 0.21F);
            Vector3f along = b.sub(a, new Vector3f()).normalize().mul(0.62F), up = a.sub(low, new Vector3f()).normalize().mul(0.62F);
            for (int side = -1; side <= 1; side += 2) {
                int[] t = SHIELDS[Math.floorMod(i * 3 + (side > 0 ? 1 : 0), SHIELDS.length)];
                for (int layer = 0; layer < 2; layer++) {
                    float off = layer * 0.05F;
                    Vector3f c = new Vector3f(a).add(off, 0, 0);
                    Vector3f q0 = new Vector3f(c).sub(along).sub(up), q1 = new Vector3f(c).add(along).sub(up), q2 = new Vector3f(c).add(along).add(up), q3 = new Vector3f(c).sub(along).add(up);
                    if (side < 0) quad(flip(q0), flip(q1), flip(q2), flip(q3), t[0], t[1] + 16, t[0] + 16, t[1], false);
                    else quad(q0, q1, q2, q3, t[0], t[1] + 16, t[0] + 16, t[1], false);
                }
            }
        }
        // barrels and coiled rope fore and aft
        box(-0.35F, deck, 6.1F, 0.35F, deck + 0.8F, 6.8F, CHEST, false);
        box(-0.4F, deck + 0.24F, 6.05F, 0.4F, deck + 0.32F, 6.85F, IRON, false);
        box(-0.45F, deck, -6.15F, 0.05F, deck + 0.18F, -5.65F, ROPE, false);
    }

    /** Half width of the inside at a height. */
    private float at(float s, float y) {
        float lo = 0, hi = 1;
        for (int i = 0; i < 12; i++) {
            float m = (lo + hi) / 2;
            if (p(s, m, 0).y < y) lo = m;
            else hi = m;
        }
        Vector3f v = p(s, lo, 0);
        return p(s, 0, 0).y > y ? 0 : v.x;
    }

    private void rig() {
        float w = big ? 0.17F : 0.07F;
        box(-w * 2.2F, mastFoot, mastZ - w * 3, w * 2.2F, mastFoot + (big ? 0.62F : 0.22F), mastZ + w * 3, OAK, false);
        for (float y = mastFoot; y < mastTop; y += 1) box(-w, y, mastZ - w, w, Math.min(mastTop, y + 1), mastZ + w, MAST, false);
        box(-w * 1.5F, mastTop, mastZ - w * 1.5F, w * 1.5F, mastTop + w * 1.2F, mastZ + w * 1.5F, IRON, false);
        Vector3f top = new Vector3f(0, mastTop - 0.15F, mastZ);
        float r = big ? 0.028F : 0.015F;
        Vector3f stem = p(0.98F, 1, 0), stern = p(-0.98F, 1, 0);
        stem.x = stern.x = 0;
        bar(top, stem, r, r, ROPE);
        bar(top, stern, r, r, ROPE);
        for (float s : big ? new float[]{-0.18F, -0.08F, 0.02F} : new float[]{-0.08F}) {
            Vector3f rail = p(s, 1, 0.02F);
            bar(top, rail, r, r, ROPE);
            bar(top, flip(rail), r, r, ROPE);
        }
    }

    /** On the right of the stern; the pivot is at the rail and the blade hangs down behind and beside it. */
    private void steeringOar() {
        float l = big ? 2.9F : 1.05F, w = big ? 0.075F : 0.04F;
        bar(new Vector3f(0, big ? 0.75F : 0.35F, 0.10F), new Vector3f(0, -l * 0.55F, -l * 0.14F), w, w, MAST);
        bar(new Vector3f(0, -l * 0.5F, -l * 0.13F), new Vector3f(0, -l, -l * 0.25F), w * 0.7F, w * 4.2F, OAK);
        bar(new Vector3f(0, big ? 0.7F : 0.32F, 0.10F), new Vector3f(big ? 1.1F : 0.5F, big ? 0.8F : 0.38F, 0.12F), w * 0.8F, w * 0.8F, MAST);
    }

    // ------------------------------------------------------------------ carpentry

    private static Vector3f mid(Vector3f a, Vector3f b) { return new Vector3f(a).add(b).mul(0.5F); }

    private void both(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1, float v1) {
        quad(a, b, c, d, u0, v0, u1, v1, false);
        quad(flip(b), flip(a), flip(d), flip(c), u1, v0, u0, v1, false);
    }

    private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1, float v1, boolean glows) {
        quad(a, b, c, d, u0, v0, u1, v1, glows, false);
    }

    private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1, float v1, boolean glows, boolean up) {
        Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
        if (n.lengthSquared() < 1.0E-10F) return;
        n.normalize();
        if (up && n.y < 0) n.negate();
        into.add(new Quad(a, b, c, d, u0 / SHEET, v0 / SHEET, u1 / SHEET, v1 / SHEET, n, glows));
    }

    private void box(float x0, float y0, float z0, float x1, float y1, float z1, int[] t, boolean glows) {
        faces(new Vector3f[]{new Vector3f(x0, y0, z0), new Vector3f(x1, y0, z0), new Vector3f(x1, y1, z0), new Vector3f(x0, y1, z0),
                new Vector3f(x0, y0, z1), new Vector3f(x1, y0, z1), new Vector3f(x1, y1, z1), new Vector3f(x0, y1, z1)}, t, glows, x1 - x0, y1 - y0, z1 - z0);
    }

    /** Corners: 0-3 round the back, 4-7 the same round the front. */
    private void faces(Vector3f[] c, int[] t, boolean glows, float w, float h, float l) {
        float pw = px(w), ph = px(h), pl = px(l);
        if (glows) pw = ph = pl = 16;
        quad(c[1], c[0], c[3], c[2], t[0], t[1] + ph, t[0] + pw, t[1], glows);
        quad(c[4], c[5], c[6], c[7], t[0], t[1] + ph, t[0] + pw, t[1], glows);
        quad(c[0], c[4], c[7], c[3], t[0], t[1] + ph, t[0] + pl, t[1], glows);
        quad(c[5], c[1], c[2], c[6], t[0], t[1] + ph, t[0] + pl, t[1], glows);
        quad(c[3], c[7], c[6], c[2], t[0], t[1] + pw, t[0] + pl, t[1], glows);
        quad(c[0], c[1], c[5], c[4], t[0], t[1] + pw, t[0] + pl, t[1], glows);
    }

    private static float px(float blocks) { return Mth.clamp(blocks * 16, 1, 16); }

    /** A timber from a to b, half as thick as given to its sides and its other way; cut in lengths of a block. */
    private void bar(Vector3f a, Vector3f b, float w, float h, int[] t) {
        Vector3f dir = new Vector3f(b).sub(a);
        float len = dir.length();
        if (len < 1.0E-4F) return;
        dir.div(len);
        Vector3f side = Math.abs(dir.x) > 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        side.sub(new Vector3f(dir).mul(side.dot(dir))).normalize();
        Vector3f other = new Vector3f(dir).cross(side).mul(h);
        side.mul(w);
        int n = Math.max(1, Mth.ceil(len - 0.05F));
        for (int i = 0; i < n; i++) {
            Vector3f[] c = new Vector3f[8];
            for (int k = 0; k < 8; k++) {
                float at = len * (i + (k >> 2)) / n;
                int q = k & 3;
                c[k] = new Vector3f(dir).mul(at).add(a).add(new Vector3f(side).mul(q == 0 || q == 3 ? -1 : 1)).add(new Vector3f(other).mul(q < 2 ? -1 : 1));
            }
            faces(c, t, false, w * 2, h * 2, len / n);
        }
    }

    // ------------------------------------------------------------------ drawing

    void draw(PoseStack pose, VertexConsumer out, int light) { draw(quads, pose, out, light); }

    /** One piece of the broken ship, still where it was in the whole one. */
    void drawPiece(ShipPiece piece, PoseStack pose, VertexConsumer out, int light) { draw(pieces.getOrDefault(piece, List.of()), pose, out, light); }

    /** A loose plank or a barrel, about its own middle. */
    static void drawLoose(ShipPiece piece, boolean big, PoseStack pose, VertexConsumer out, int light) {
        ShipMesh t = SCRATCH;
        t.quads.clear();
        if (piece == ShipPiece.BARREL) {
            t.box(-0.34F, -0.34F, -0.42F, 0.34F, 0.34F, 0.42F, CHEST, false);
            t.box(-0.39F, -0.27F, -0.36F, 0.39F, 0.27F, 0.36F, CHEST, false);
            t.box(-0.27F, -0.39F, -0.36F, 0.27F, 0.39F, 0.36F, CHEST, false);
            for (float z : new float[]{-0.3F, 0.2F}) t.box(-0.37F, -0.37F, z, 0.37F, 0.37F, z + 0.09F, IRON, false);
        } else {
            float l = big ? 1.5F : 0.9F;
            t.box(-0.2F, -0.05F, -l, 0.2F, 0.05F, l * 0.8F, DECK, false);
            t.box(-0.2F, -0.05F, l * 0.8F, 0.03F, 0.05F, l, DECK, false);
            t.box(0.21F, -0.07F, -l * 0.55F, 0.5F, 0.03F, l * 0.6F, TAR, false);
        }
        draw(t.quads, pose, out, light);
    }

    void drawOar(PoseStack pose, VertexConsumer out, int light) { draw(oar, pose, out, light); }

    private static void draw(List<Quad> quads, PoseStack pose, VertexConsumer out, int light) {
        PoseStack.Pose last = pose.last();
        for (Quad q : quads) {
            int l = q.glows ? LightTexture.FULL_BRIGHT : light;
            put(out, last, q.a, q.u0, q.v0, l, q.n);
            put(out, last, q.b, q.u1, q.v0, l, q.n);
            put(out, last, q.c, q.u1, q.v1, l, q.n);
            put(out, last, q.d, q.u0, q.v1, l, q.n);
        }
    }

    static void put(VertexConsumer out, PoseStack.Pose pose, Vector3f v, float u, float t, int light, Vector3f n) {
        out.addVertex(pose, v.x, v.y, v.z).setColor(-1).setUv(u, t).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    /**
     * The sail on its yard: hoisted by {@code set} (0 furled to 1), braced round by {@code brace} radians toward the wind,
     * filled by {@code fill}; the cloth ripples, and shakes when the wind is not in it.
     */
    void sail(PoseStack pose, VertexConsumer out, int light, float set, float brace, float fill, float time) {
        PoseStack.Pose last = pose.last();
        float yard = mastTop - (big ? 0.7F : 0.35F), ahead = big ? 0.26F : 0.12F, cos = Mth.cos(brace), sin = Mth.sin(brace);
        int nx = big ? 12 : 8, ny = big ? 9 : 6;
        float high = sailHigh * (0.07F + 0.93F * set);
        Vector3f[][] g = new Vector3f[ny + 1][nx + 1];
        for (int j = 0; j <= ny; j++) {
            for (int i = 0; i <= nx; i++) {
                float u = i / (float) nx, v = j / (float) ny, x = (u - 0.5F) * sailWide * (1 - 0.10F * v * (1 - v));
                // full in the middle and low down, held at the yard and the two lower corners
                float belly = Mth.sin(u * Mth.PI) * 0.8F + 0.2F * (1 - Math.abs(2 * u - 1) * v);
                float bag = belly * Mth.sin(Math.min(1, v * 0.62F + 0.02F) * Mth.PI) * sailWide * 0.27F * fill * set;
                float shake = (1.25F - fill) * 0.10F * sailWide * 0.12F * v * set;
                float ripple = Mth.sin(time * 0.55F + u * 9 - v * 6) * shake + Mth.sin(time * 0.31F + v * 11 + u * 3) * shake * 0.6F;
                float foot = v * v * Mth.sin(u * Mth.PI) * high * 0.07F * fill;
                float fold = set < 0.999F ? Mth.sin(v * Mth.PI) * (1 - set) * (big ? 0.22F : 0.1F) : 0;
                float z = ahead + bag + ripple + fold;
                g[j][i] = new Vector3f(x * cos + z * sin, yard - v * high + foot, mastZ - x * sin + z * cos);
            }
        }
        float u0 = big ? 0 : 0.5F, span = 0.5F;
        for (int j = 0; j < ny; j++) {
            for (int i = 0; i < nx; i++) {
                Vector3f a = g[j + 1][i], b = g[j + 1][i + 1], c = g[j][i + 1], d = g[j][i];
                Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b)).normalize();
                float ua = u0 + span * i / nx, ub = u0 + span * (i + 1) / nx, va = 0.5F + span * j / ny * (0.1F + 0.9F * set), vb = 0.5F + span * (j + 1) / ny * (0.1F + 0.9F * set);
                put(out, last, a, ua, vb, light, n);
                put(out, last, b, ub, vb, light, n);
                put(out, last, c, ub, va, light, n);
                put(out, last, d, ua, va, light, n);
            }
        }
        // yard, and the sheets from the sail's corners to the hull
        ShipMesh t = SCRATCH;
        t.quads.clear();
        float half = sailWide * 0.53F, r = big ? 0.11F : 0.05F;
        t.bar(new Vector3f(-half * cos, yard, mastZ + half * sin + ahead * 0.7F), new Vector3f(half * cos, yard, mastZ - half * sin + ahead * 0.7F), r, r, MAST);
        for (int side = -1; side <= 1; side += 2) {
            Vector3f clew = g[ny][side < 0 ? 0 : nx], rail = p(big ? -0.34F : -0.38F, 1, 0);
            if (side < 0) rail.x = -rail.x;
            t.bar(clew, rail, big ? 0.028F : 0.015F, big ? 0.028F : 0.015F, ROPE);
        }
        draw(t.quads, pose, out, light);
    }

    private static final ShipMesh SCRATCH = new ShipMesh();

    private ShipMesh() {
        kind = ShipKind.FAERING;
        big = false;
        mastZ = mastFoot = mastTop = sailWide = sailHigh = 0;
        mouth = new float[0][];
        oarAt = new Vector3f();
    }
}
