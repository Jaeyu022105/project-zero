package com.projectzero.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The whip's thong as a live rope (owner playtest 2026-12-14: "the whip is stiff"). The held model is
 * only the handle (tools/textures/whip_3d.py leather_whip_handle); from its tip a chain of links hangs
 * under gravity and drags along the ground behind you. The slash ribbon is drawn from the rope's last
 * links, so it stays on the rope.
 *
 * Owner playtest 2026-12-19: "I can't see the rope in first person" and "it goes to where you're looking
 * then circles around before returning". The lash is now a real crack instead of a pull toward the
 * turning handle: on the wind-up the thong is drawn up and back over the shoulder, then on the strike
 * it unrolls forward along where you look, link by link from the hand to the tip (a travelling loop),
 * cracks when the tip straightens, and is let go to fall ahead of you. In first person the rope is
 * drawn in the hand pass, in the same space as the held handle, so it starts at the handle and shows.
 *
 * Owner 2026-12-23: the flat strip looked like Minecraft's lead, and a round, finely plaited thong was
 * "too 3d for minecraft". So the thong is a chain of plain square bars, one per link, stepping thinner to a
 * red cracker, with pixels as big as the handle's. It is stiff where it leaves the handle, like a real one.
 */
public final class WhipRope {
    private WhipRope() {}

    private static final ResourceLocation TEX = ProjectZero.id("textures/item/blades/leather_whip_thong.png");
    private static final int LINKS = 20;
    private static final double SEG = 0.21;                 // 4.2 blocks of thong
    private static final double GRAVITY = -20.0;            // blocks/s², a light rope
    private static final double STEP = 1.0 / 120.0;
    /** Where the thong leaves the handle model, and a point below it that gives the handle's direction (TOP in whip_3d.py). */
    private static final Vector3f TOP = new Vector3f(0.5F, 10.8F / 16F, 0.5F), GRIP = new Vector3f(0.5F, 2.8F / 16F, 0.5F);
    /** The thong's thickness at the handle, in the handle model's blocks (TOP_RADIUS in whip_3d.py). */
    private static final float TOP_RADIUS = 0.5F / 16F;
    /** How firmly a squashed link pushes back, against 1 for a stretched one. */
    private static final double SLACK = 0.12;
    /** How firmly every link straightens out a bend. */
    private static final double BEND = 0.1;
    /** How firmly the first links keep the handle's direction. */
    private static final double[] STIFF = {0, 0.03, 0.008, 0.002};

    private static final class Rope {
        final double[] x = new double[LINKS + 1], y = new double[LINKS + 1], z = new double[LINKS + 1];
        final double[] ox = new double[LINKS + 1], oy = new double[LINKS + 1], oz = new double[LINKS + 1];
        boolean fresh = true;
        long lastNs;
        double leftover;
        Level level;
        /** Pose progress last frame (-1 when not lashing), to spot a new lash starting. */
        float lastT = -1F;
        boolean cracked;
        /** Updated from the first-person hand this frame: drawn with the hand, not in the world pass. */
        boolean inHand;
        /** Thickness at the handle, in blocks as drawn. */
        float radius;
    }

    private static final Map<AbstractClientPlayer, Rope> ROPES = new WeakHashMap<>();

    public static boolean isWhip(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(WeaponClass.WHIP.itemTag)
                || stack.is(com.projectzero.registry.ModItems.LEATHER_WHIP.get()));
    }

    /** Third person: called from the model right after posing it. */
    static void recordWorld(AnimatedPlayerModel model, AbstractClientPlayer p, float partial, float lashT) {
        Minecraft mc = Minecraft.getInstance();
        if (p == mc.player && mc.screen != null) return;          // inventory preview, not the world
        ItemStack stack = p.getMainHandItem();
        PoseStack pose = BladeTrail.heldItemPose(model, p, partial, stack, false);
        Matrix4f m = pose.last().pose();
        Vec3 at = p.getPosition(partial);
        update(p, stack, m, at, p.getViewVector(partial), at, lashT, false);
    }

    /**
     * First person: the hand pass's pose starts by undoing the camera's turn, so its space already has the
     * world's directions, measured from the camera.
     */
    static void recordHand(PoseStack pose, AbstractClientPlayer p, ItemStack stack, boolean leftHand, float lashT, float partial) {
        pose.pushPose();
        BladeTrail.itemTransform(pose, stack, p, leftHand ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, leftHand);
        Matrix4f m = new Matrix4f(pose.last().pose());
        pose.popPose();
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        update(p, stack, m, cam, p.getViewVector(partial), p.position(), lashT, true);
    }

    /** Pose-progress beats of a lash (WHIP_LASH: arm back by 0.18, strike at 0.4). */
    private static final float DRAW_END = 0.2F, THROW_END = 0.45F;

    /** {@code held}: the handle model's space, measured from {@code origin}. */
    private static void update(AbstractClientPlayer p, ItemStack stack, Matrix4f held, Vec3 origin, Vec3 aim, Vec3 body,
                               float lashT, boolean hand) {
        Vec3 anchor = origin.add(BladeTrail.point(held, TOP));
        Vec3 along = anchor.subtract(origin.add(BladeTrail.point(held, GRIP)));
        float scale = (float) (along.length() / (TOP.y - GRIP.y));
        along = along.normalize();
        Rope r = ROPES.computeIfAbsent(p, k -> new Rope());
        long now = System.nanoTime();
        if (r.level != p.level() || r.fresh || now - r.lastNs > 500_000_000L
                || anchor.distanceToSqr(r.x[0], r.y[0], r.z[0]) > 64.0) {
            reset(r, anchor, p.level());
        }
        r.inHand = hand;
        r.radius = TOP_RADIUS * scale;
        double dt = Math.min(0.1, (now - r.lastNs) / 1.0E9);
        r.lastNs = now;
        // A new lash: the pose started, or restarted for the next hit of a combo.
        if (lashT >= 0F && (r.lastT < 0F || lashT < r.lastT - 0.15F)) r.cracked = false;
        if (r.lastT >= DRAW_END && r.lastT < THROW_END && (lashT < 0F || lashT >= THROW_END)) {
            // The crack spends the throw's speed: without this the thong bounces back up over your head.
            System.arraycopy(r.x, 0, r.ox, 0, LINKS + 1);
            System.arraycopy(r.y, 0, r.oy, 0, LINKS + 1);
            System.arraycopy(r.z, 0, r.oz, 0, LINKS + 1);
        }
        r.lastT = lashT;
        Vec3 up = new Vec3(0, 1, 0);
        // Thrown from the hand to the point under your crosshair, so the crack lands where you look.
        Vec3 fwd = p.getEyePosition().add(aim.scale(LINKS * SEG)).subtract(anchor).normalize();
        Vec3 dir;
        double front, pull, lift;
        if (lashT < 0F || lashT >= THROW_END) {
            dir = fwd; front = -1; pull = 0; lift = 0;          // let go: it falls where it was thrown
        } else if (lashT < DRAW_END) {
            // Wind-up: the thong is drawn up and back over the shoulder.
            dir = fwd.scale(-0.75).add(up.scale(0.9)).normalize();
            front = LINKS; pull = 0.05; lift = 0.7;
        } else {
            // The throw: the straight part grows from the hand to the tip, the rest rides behind as a loop.
            double f = (lashT - DRAW_END) / (THROW_END - DRAW_END);
            dir = fwd; front = LINKS * 1.08 * Math.pow(f, 0.75); pull = 0.3; lift = 1.0;
        }
        r.leftover += dt;
        double tx = r.x[LINKS], ty = r.y[LINKS], tz = r.z[LINKS];
        while (r.leftover >= STEP) {
            r.leftover -= STEP;
            step(r, anchor, along, dir, front, pull, lift);
        }
        double tipSpeed = Math.sqrt(sq(r.x[LINKS] - tx) + sq(r.y[LINKS] - ty) + sq(r.z[LINKS] - tz)) / Math.max(1.0E-3, dt);
        boolean throwing = lashT >= DRAW_END && lashT < THROW_END + 0.08F;
        if (throwing) {
            int b = LINKS - 7;
            Vec3 base = new Vec3(r.x[b], r.y[b], r.z[b]), tip = new Vec3(r.x[LINKS], r.y[LINKS], r.z[LINKS]);
            BladeTrail.addRope(p, base, tip, tip.subtract(body), BladeTrail.styleOf(stack));
            if (tipSpeed > 30.0 && p.level().random.nextInt(3) == 0)
                p.level().addParticle(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 0, 0, 0);
        }
        // The crack: once per lash, when the loop reaches the tip.
        if (!r.cracked && front >= LINKS && lashT >= DRAW_END) {
            r.cracked = true;
            Vec3 tip = new Vec3(r.x[LINKS], r.y[LINKS], r.z[LINKS]);
            for (int k = 0; k < 6; k++) p.level().addParticle(ParticleTypes.CRIT, tip.x, tip.y, tip.z,
                    (p.level().random.nextDouble() - 0.5) * 0.4, (p.level().random.nextDouble() - 0.5) * 0.4,
                    (p.level().random.nextDouble() - 0.5) * 0.4);
            p.level().playLocalSound(tip.x, tip.y, tip.z, net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_BLAST,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.55F, 1.9F, false);
        }
    }

    private static double sq(double v) { return v * v; }

    private static void reset(Rope r, Vec3 anchor, Level level) {
        for (int i = 0; i <= LINKS; i++) {
            r.x[i] = r.ox[i] = anchor.x;
            r.y[i] = r.oy[i] = anchor.y - i * SEG;
            r.z[i] = r.oz[i] = anchor.z;
        }
        r.level = level;
        r.fresh = false;
        r.leftover = 0;
        r.lastT = -1F;
        r.cracked = true;
        r.lastNs = System.nanoTime();
        for (int i = 1; i <= LINKS; i++) collide(r, i);
    }

    /** One fixed step: verlet with drag, the lash pull, length constraints, then the ground. */
    private static void step(Rope r, Vec3 anchor, Vec3 along, Vec3 dir, double front, double pull, double lift) {
        double g = GRAVITY * STEP * STEP;
        for (int i = 1; i <= LINKS; i++) {
            double vx = (r.x[i] - r.ox[i]) * 0.985, vy = (r.y[i] - r.oy[i]) * 0.985, vz = (r.z[i] - r.oz[i]) * 0.985;
            r.ox[i] = r.x[i]; r.oy[i] = r.y[i]; r.oz[i] = r.z[i];
            r.x[i] += vx; r.y[i] += vy + g * (1.0 - lift); r.z[i] += vz;
        }
        for (int i = 1; i < STIFF.length; i++) {
            r.x[i] += (anchor.x + along.x * SEG * i - r.x[i]) * STIFF[i];
            r.y[i] += (anchor.y + along.y * SEG * i - r.y[i]) * STIFF[i];
            r.z[i] += (anchor.z + along.z * SEG * i - r.z[i]) * STIFF[i];
        }
        // Leather resists a sharp bend: each link leans toward the middle of its neighbours.
        for (int i = 1; i < LINKS; i++) {
            r.x[i] += ((r.x[i - 1] + r.x[i + 1]) * 0.5 - r.x[i]) * BEND;
            r.y[i] += ((r.y[i - 1] + r.y[i + 1]) * 0.5 - r.y[i]) * BEND;
            r.z[i] += ((r.z[i - 1] + r.z[i + 1]) * 0.5 - r.z[i]) * BEND;
        }
        if (pull > 0) {
            // Links up to the travelling front are pulled onto the straight line out from the hand; the
            // ones past it are left alone, so they ride behind as the loop that rolls out to the tip.
            for (int i = 1; i <= LINKS && i <= front; i++) {
                double k = pull * (1.0 - 0.4 * i / (double) LINKS);
                r.x[i] += (anchor.x + dir.x * SEG * i - r.x[i]) * k;
                r.y[i] += (anchor.y + dir.y * SEG * i - r.y[i]) * k;
                r.z[i] += (anchor.z + dir.z * SEG * i - r.z[i]) * k;
            }
        }
        r.x[0] = r.ox[0] = anchor.x; r.y[0] = r.oy[0] = anchor.y; r.z[0] = r.oz[0] = anchor.z;
        for (int it = 0; it < 4; it++) {
            for (int i = 0; i < LINKS; i++) {
                double dx = r.x[i + 1] - r.x[i], dy = r.y[i + 1] - r.y[i], dz = r.z[i + 1] - r.z[i];
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len < 1.0E-6) continue;
                double diff = (len - SEG) / len;
                if (diff < 0) diff *= SLACK;    // a rope pulls but hardly pushes, or it crumples into a zigzag
                if (i == 0) {                   // the hand end is pinned: move only the link
                    r.x[1] -= dx * diff; r.y[1] -= dy * diff; r.z[1] -= dz * diff;
                } else {
                    double h = diff * 0.5;
                    r.x[i] += dx * h; r.y[i] += dy * h; r.z[i] += dz * h;
                    r.x[i + 1] -= dx * h; r.y[i + 1] -= dy * h; r.z[i + 1] -= dz * h;
                }
            }
        }
        for (int i = 1; i <= LINKS; i++) collide(r, i);
    }

    /** Keeps a link out of solid blocks: lift it onto the surface and let the ground drag it (friction). */
    private static void collide(Rope r, int i) {
        BlockPos bp = BlockPos.containing(r.x[i], r.y[i] - 0.03, r.z[i]);
        BlockState state = r.level.getBlockState(bp);
        if (state.isAir()) return;
        VoxelShape shape = state.getCollisionShape(r.level, bp);
        if (shape.isEmpty()) return;
        double top = bp.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        double bottom = bp.getY() + shape.min(net.minecraft.core.Direction.Axis.Y);
        double y = r.y[i] - 0.03;
        if (y >= top || y < bottom) return;
        r.y[i] = top + 0.03;
        if (r.oy[i] < r.y[i] - 0.2) r.oy[i] = r.y[i];           // no bounce out of a deep push
        r.ox[i] += (r.x[i] - r.ox[i]) * 0.55;
        r.oz[i] += (r.z[i] - r.oz[i]) * 0.55;
    }

    /** Draws every live rope; pose is the level view matrix. */
    static void render(PoseStack pose, MultiBufferSource buffers, Vec3 cam) {
        if (ROPES.isEmpty()) return;
        long now = System.nanoTime();
        Minecraft mc = Minecraft.getInstance();
        PoseStack.Pose p = pose.last();
        for (Iterator<Map.Entry<AbstractClientPlayer, Rope>> it = ROPES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<AbstractClientPlayer, Rope> e = it.next();
            Rope r = e.getValue();
            // Not updated lately: the whip was put away or the holder is out of sight.
            if (now - r.lastNs > 150_000_000L || r.level != mc.level || e.getKey().isRemoved()) { it.remove(); continue; }
            if (r.inHand) continue;                                   // drawn with the first-person hand
            draw(buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), p, r, cam);
        }
    }

    /**
     * First person: draws your own rope in the hand pass, in the same space as the held handle (hand
     * space has the world's directions, see recordHand), so it leaves the handle's tip and stays in view.
     * Call after the held item is drawn, outside its pose.
     */
    static void renderHand(MultiBufferSource buffers, AbstractClientPlayer player) {
        Rope r = ROPES.get(player);
        if (r == null || !r.inHand || System.nanoTime() - r.lastNs > 150_000_000L) return;
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        draw(buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), new PoseStack().last(), r, cam);
    }

    /** Links of leather, then of thin fall; the last link is the cracker. */
    private static final int LEATHER = 15, CRACKER = LINKS - 1;

    /** Half thickness of a link, as a share of the first one's: three plain steps, then the fall, then the cracker. */
    private static float thickness(int link) {
        if (link == CRACKER) return 0.7F;
        if (link >= LEATHER) return 0.4F;
        return link < 5 ? 1F : link < 10 ? 0.8F : 0.6F;
    }

    /** The thong as a chain of square bars, one per link, drawn relative to {@code cam}. */
    private static void draw(VertexConsumer vc, PoseStack.Pose p, Rope r, Vec3 cam) {
        Vector3f u = new Vector3f(0, 1, 0), w = new Vector3f(1, 0, 0);
        for (int i = 0; i < LINKS; i++) {
            Vector3f a = new Vector3f((float) (r.x[i] - cam.x), (float) (r.y[i] - cam.y), (float) (r.z[i] - cam.z));
            Vector3f b = new Vector3f((float) (r.x[i + 1] - cam.x), (float) (r.y[i + 1] - cam.y), (float) (r.z[i + 1] - cam.z));
            Vector3f dir = new Vector3f(b).sub(a);
            if (dir.lengthSquared() < 1.0E-8F) continue;
            dir.normalize();
            // The sides are carried from bar to bar, so the chain bends without twisting.
            u.fma(-u.dot(dir), dir);
            if (u.lengthSquared() < 1.0E-4F) u.set(w).fma(-w.dot(dir), dir);
            u.normalize();
            w.set(dir).cross(u).normalize();
            float half = r.radius * thickness(i);
            // A little longer than the link, so a bend shows a corner and not a gap.
            a.fma(-half * 0.6F, dir);
            b.fma(half * 0.6F, dir);
            int light = LevelRenderer.getLightColor(r.level, BlockPos.containing(
                    (r.x[i] + r.x[i + 1]) * 0.5, (r.y[i] + r.y[i + 1]) * 0.5 + 0.05, (r.z[i] + r.z[i + 1]) * 0.5));
            bar(vc, p, a, b, u, w, half, i, light);
        }
    }

    /** One square bar: four sides and both ends. Three pixels of the texture to a link, one across. */
    private static void bar(VertexConsumer vc, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f u, Vector3f w, float half,
                            int link, int light) {
        float v0 = (link * 3 % 4) / 16F, v1 = v0 + 3F / 16F;
        Vector3f[] out = {new Vector3f(u), new Vector3f(w), new Vector3f(u).negate(), new Vector3f(w).negate()};
        for (int k = 0; k < 4; k++) {
            Vector3f n = out[k], side = new Vector3f(out[(k + 1) % 4]).mul(half);
            float u0 = (link == CRACKER ? 3 : link >= LEATHER ? 2 : k % 2) / 16F, u1 = u0 + 1F / 16F;
            Vector3f from = new Vector3f(a).fma(half, n), to = new Vector3f(b).fma(half, n);
            vertex(vc, p, new Vector3f(from).sub(side), u0, v0, light, n);
            vertex(vc, p, new Vector3f(from).add(side), u1, v0, light, n);
            vertex(vc, p, new Vector3f(to).add(side), u1, v1, light, n);
            vertex(vc, p, new Vector3f(to).sub(side), u0, v1, light, n);
        }
        float u0 = (link == CRACKER ? 3 : link >= LEATHER ? 2 : 0) / 16F, u1 = u0 + 1F / 16F;
        Vector3f x = new Vector3f(u).mul(half), y = new Vector3f(w).mul(half), dir = new Vector3f(b).sub(a).normalize();
        for (int end = 0; end < 2; end++) {
            Vector3f c = end == 0 ? a : b, n = end == 0 ? new Vector3f(dir).negate() : dir;
            vertex(vc, p, new Vector3f(c).sub(x).sub(y), u0, v0, light, n);
            vertex(vc, p, new Vector3f(c).add(x).sub(y), u1, v0, light, n);
            vertex(vc, p, new Vector3f(c).add(x).add(y), u1, v0 + 1F / 16F, light, n);
            vertex(vc, p, new Vector3f(c).sub(x).add(y), u0, v0 + 1F / 16F, light, n);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, Vector3f at, float u, float v, int light, Vector3f n) {
        vc.addVertex(p, at.x, at.y, at.z).setColor(1F, 1F, 1F, 1F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, n.x, n.y, n.z);
    }
}
