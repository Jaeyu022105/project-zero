package com.projectzero.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClass;
import net.minecraft.client.Camera;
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
 * only the handle (tools/textures/blades_3d.py leather_whip_handle); from its tip a chain of links hangs
 * under gravity and drags along the ground behind you. While a whip attack plays, every link is pulled
 * toward the line the handle points along, so the rope lifts from wherever it lies and follows the arm
 * with a lag: the lash. The slash ribbon is drawn from the rope's last links, so it stays on the rope.
 *
 * Client-only and cosmetic: hits are still the server's WHIP move shape.
 */
public final class WhipRope {
    private WhipRope() {}

    private static final ResourceLocation TEX = ProjectZero.id("textures/item/blades/leather_whip.png");
    private static final int LINKS = 20;
    private static final double SEG = 0.21;                 // 4.2 blocks of thong
    private static final double GRAVITY = -20.0;            // blocks/s², a light rope
    private static final double STEP = 1.0 / 120.0;
    /** Handle tip and butt in the handle model's pixels. */
    private static final Vector3f TOP = new Vector3f(8F / 16F, 11.24F / 16F, 0.5F), BUTT = new Vector3f(0.5F, 2F / 16F, 0.5F);

    private static final class Rope {
        final double[] x = new double[LINKS + 1], y = new double[LINKS + 1], z = new double[LINKS + 1];
        final double[] ox = new double[LINKS + 1], oy = new double[LINKS + 1], oz = new double[LINKS + 1];
        boolean fresh = true;
        long lastNs;
        double lash, leftover;
        Level level;
    }

    private static final Map<AbstractClientPlayer, Rope> ROPES = new WeakHashMap<>();

    public static boolean isWhip(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(WeaponClass.WHIP.itemTag)
                || stack.is(com.projectzero.registry.ModItems.LEATHER_WHIP.get()));
    }

    /** Third person: called from the model right after posing it. */
    static void recordWorld(AnimatedPlayerModel model, AbstractClientPlayer p, float partial, boolean lashing) {
        Minecraft mc = Minecraft.getInstance();
        if (p == mc.player && mc.screen != null) return;          // inventory preview, not the world
        ItemStack stack = p.getMainHandItem();
        PoseStack pose = BladeTrail.heldItemPose(model, p, partial, stack);
        Matrix4f m = pose.last().pose();
        Vec3 at = p.getPosition(partial);
        update(p, stack, at.add(BladeTrail.point(m, TOP)), at.add(BladeTrail.point(m, BUTT)), at, lashing);
    }

    /** First person: hand space is view space, so turn it into the world with the camera. */
    static void recordHand(PoseStack pose, AbstractClientPlayer p, ItemStack stack, boolean leftHand, boolean lashing) {
        Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        pose.pushPose();
        BladeTrail.itemTransform(pose, stack, p, leftHand ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, leftHand);
        Matrix4f m = pose.last().pose();
        Vector3f top = m.transformPosition(new Vector3f(TOP)), butt = m.transformPosition(new Vector3f(BUTT));
        pose.popPose();
        cam.rotation().transform(top);
        cam.rotation().transform(butt);
        Vec3 c = cam.getPosition();
        update(p, stack, c.add(top.x, top.y, top.z), c.add(butt.x, butt.y, butt.z), p.position(), lashing);
    }

    private static void update(AbstractClientPlayer p, ItemStack stack, Vec3 anchor, Vec3 butt, Vec3 body, boolean lashing) {
        Rope r = ROPES.computeIfAbsent(p, k -> new Rope());
        long now = System.nanoTime();
        if (r.level != p.level() || r.fresh || now - r.lastNs > 500_000_000L
                || anchor.distanceToSqr(r.x[0], r.y[0], r.z[0]) > 64.0) {
            reset(r, anchor, p.level());
        }
        double dt = Math.min(0.05, (now - r.lastNs) / 1.0E9);
        r.lastNs = now;
        Vec3 dir = anchor.subtract(butt);
        dir = dir.lengthSqr() < 1.0E-6 ? p.getLookAngle() : dir.normalize();
        // Ease into the lash quickly and let go of it a little slower, so the rope settles back down.
        r.lash += ((lashing ? 1.0 : 0.0) - r.lash) * Math.min(1.0, dt * (lashing ? 14.0 : 6.0));
        r.leftover += dt;
        double tipBefore = 0;
        double tx = r.x[LINKS], ty = r.y[LINKS], tz = r.z[LINKS];
        while (r.leftover >= STEP) {
            r.leftover -= STEP;
            step(r, anchor, dir);
        }
        tipBefore = Math.sqrt(sq(r.x[LINKS] - tx) + sq(r.y[LINKS] - ty) + sq(r.z[LINKS] - tz)) / Math.max(1.0E-3, dt);
        if (lashing && r.lash > 0.3) {
            int b = LINKS - 7;
            Vec3 base = new Vec3(r.x[b], r.y[b], r.z[b]), tip = new Vec3(r.x[LINKS], r.y[LINKS], r.z[LINKS]);
            BladeTrail.addRope(p, base, tip, tip.subtract(body), BladeTrail.styleOf(stack));
            // The crack: a fleck at the tip when it outruns everything else.
            if (tipBefore > 30.0 && p.level().random.nextInt(3) == 0) {
                p.level().addParticle(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 0, 0, 0);
            }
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
        r.lash = 0;
        r.leftover = 0;
        r.lastNs = System.nanoTime();
        for (int i = 1; i <= LINKS; i++) collide(r, i);
    }

    /** One fixed step: verlet with drag, the lash pull, length constraints, then the ground. */
    private static void step(Rope r, Vec3 anchor, Vec3 dir) {
        double g = GRAVITY * STEP * STEP;
        for (int i = 1; i <= LINKS; i++) {
            double vx = (r.x[i] - r.ox[i]) * 0.985, vy = (r.y[i] - r.oy[i]) * 0.985, vz = (r.z[i] - r.oz[i]) * 0.985;
            r.ox[i] = r.x[i]; r.oy[i] = r.y[i]; r.oz[i] = r.z[i];
            r.x[i] += vx; r.y[i] += vy + g * (1.0 - r.lash); r.z[i] += vz;
        }
        if (r.lash > 0.01) {
            // Pull toward the handle's line; links nearer the hand answer first, the tip lags and whips.
            for (int i = 1; i <= LINKS; i++) {
                double k = r.lash * 0.10 * (1.0 - 0.55 * i / (double) LINKS);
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

    /** Draws every live rope as a camera-facing braided cord; pose is the level view matrix. */
    static void render(PoseStack pose, MultiBufferSource buffers, Vec3 cam) {
        if (ROPES.isEmpty()) return;
        long now = System.nanoTime();
        Minecraft mc = Minecraft.getInstance();
        VertexConsumer vc = null;
        PoseStack.Pose p = pose.last();
        for (Iterator<Map.Entry<AbstractClientPlayer, Rope>> it = ROPES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<AbstractClientPlayer, Rope> e = it.next();
            Rope r = e.getValue();
            // Not updated lately: the whip was put away or the holder is out of sight.
            if (now - r.lastNs > 150_000_000L || r.level != mc.level || e.getKey().isRemoved()) { it.remove(); continue; }
            if (vc == null) vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
            for (int i = 0; i < LINKS; i++) {
                Vec3 a = new Vec3(r.x[i], r.y[i], r.z[i]), b = new Vec3(r.x[i + 1], r.y[i + 1], r.z[i + 1]);
                Vec3 d = b.subtract(a);
                if (d.lengthSqr() < 1.0E-8) continue;
                Vec3 mid = a.add(b).scale(0.5);
                Vec3 side = d.cross(cam.subtract(mid));
                if (side.lengthSqr() < 1.0E-8) continue;
                side = side.normalize();
                double w0 = 0.05 - 0.032 * i / (double) LINKS, w1 = 0.05 - 0.032 * (i + 1) / (double) LINKS;
                int light = LevelRenderer.getLightColor(r.level, BlockPos.containing(mid));
                // Braid: alternate the two leather tones on the texture sheet (slots a and b).
                float u0 = (i % 2 == 0) ? 0.03F : 0.53F, u1 = u0 + 0.19F;
                Vec3 a0 = a.subtract(side.scale(w0)).subtract(cam), a1 = a.add(side.scale(w0)).subtract(cam);
                Vec3 b0 = b.subtract(side.scale(w1)).subtract(cam), b1 = b.add(side.scale(w1)).subtract(cam);
                vertex(vc, p, a0, u0, 0.03F, light);
                vertex(vc, p, a1, u1, 0.03F, light);
                vertex(vc, p, b1, u1, 0.22F, light);
                vertex(vc, p, b0, u0, 0.22F, light);
            }
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, Vec3 at, float u, float v, int light) {
        vc.addVertex(p, (float) at.x, (float) at.y, (float) at.z).setColor(1F, 1F, 1F, 1F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 1, 0);
    }
}
