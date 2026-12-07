package com.projectzero.magic;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the God Wand Blue/Red/Purple shader effects (ported with its author's permission,
 * docs/permissions/godwand.md). One {@link SpellFxPacket#KIND_VOID} packet is one shaded quad:
 * <ul>
 *   <li>(x0..) where it is (a billboard or disc centre, or a strip's start); (x1..) where a moving billboard
 *       ends up, a strip's end, or a disc's normal;</li>
 *   <li>width = half size (a billboard or disc) or full width (a strip); rgb = tint, top byte alpha (0 = opaque);</li>
 *   <li>extra = effect | seed &lt;&lt; 5 | mode &lt;&lt; 13 | flags &lt;&lt; 16.</li>
 * </ul>
 * The client draws it with no client imports needed here.
 */
public final class VoidFx {
    private VoidFx() {}

    // The shader's effects.
    public static final int ORB = 0, FLOW = 1, FLAME = 2, SMOKE = 3, SHOCK = 4, BOLT = 5, SPARK = 6, RAYS = 7, NEBULA = 8,
            SPEEDLINES = 9, DEBRIS = 10, RING = 11, BRUSH = 12, PLASMA = 13, CHALK = 14, GALAXY = 15, SOLID = 16,
            BOLT_VIOLET = 17, VORTEX = 18;

    /** ORB seeds: variant (seed mod 4) and its state (seed / 4: +4 rushing in, +8 calm, +12 unstable). */
    public static final int BLUE = 0, RED = 1, PURPLE = 2;
    public static final int CHARGED = 1, BURSTING = 2, RUSH = 4, CALM = 8, UNSTABLE = 12;

    public static final int MODE_BILLBOARD = 0, MODE_STRIP = 1, MODE_DISC = 2;
    /** A spinning cone (Spiral Drill): apex moves (x0..) to (x1..), width = base radius, seed = length in blocks. */
    public static final int MODE_CONE = 3;

    public static final int GROW = 1, MOVE = 2, FADE = 4, SHRINK = 8, SPIN = 16, ACCEL = 32, FADE_IN = 64, PULSE = 128, LINEAR = 256;

    public static final int TINT_BLUE = 0x2A6BFF, TINT_RED = 0xFF2236, TINT_PURPLE = 0x8E2BFF, TINT_VIOLET_WHITE = 0xE6D2FF,
            TINT_PINK = 0xFF4FD8;

    public static int effect(int extra) {
        return extra & 31;
    }

    public static int seed(int extra) {
        return (extra >> 5) & 255;
    }

    public static int mode(int extra) {
        return (extra >> 13) & 7;
    }

    public static int flags(int extra) {
        return extra >>> 16;
    }

    /** Effects drawn additively (light); the rest blend (dark spheres, smoke, space). */
    public static boolean additive(int effect) {
        return effect == FLOW || effect == SHOCK || effect == BOLT || effect == SPARK || effect == RAYS || effect == RING
                || effect == BOLT_VIOLET;
    }

    public static int seedOrb(int variant, int state) {
        return variant + 4 * state;
    }

    private static int extra(int effect, int seed, int mode, int flags) {
        return (effect & 31) | (seed & 255) << 5 | (mode & 7) << 13 | flags << 16;
    }

    /** A billboard at {@code at} of half size {@code half}; with {@link #MOVE} it travels to {@code to}. */
    public static SpellFxPacket billboard(int effect, int seed, Vec3 at, Vec3 to, double half, int rgb, int ticks, int flags) {
        Vec3 t = to == null ? at : to;
        return new SpellFxPacket(SpellFxPacket.KIND_VOID, at.x, at.y, at.z, t.x, t.y, t.z, (float) half, rgb, ticks,
                extra(effect, seed, MODE_BILLBOARD, flags));
    }

    /** A camera-facing strip from {@code a} to {@code b}, {@code width} wide. */
    public static SpellFxPacket strip(int effect, int seed, Vec3 a, Vec3 b, double width, int rgb, int ticks, int flags) {
        return new SpellFxPacket(SpellFxPacket.KIND_VOID, a.x, a.y, a.z, b.x, b.y, b.z, (float) width, rgb, ticks,
                extra(effect, seed, MODE_STRIP, flags));
    }

    /** A flat disc at {@code at} facing {@code normal}. */
    public static SpellFxPacket disc(int effect, int seed, Vec3 at, Vec3 normal, double half, int rgb, int ticks, int flags) {
        return new SpellFxPacket(SpellFxPacket.KIND_VOID, at.x, at.y, at.z, normal.x, normal.y, normal.z, (float) half, rgb, ticks,
                extra(effect, seed, MODE_DISC, flags));
    }

    /** A spinning cone of {@code effect} whose apex travels from {@code from} to {@code to}; it points along the travel. */
    public static SpellFxPacket cone(int effect, Vec3 from, Vec3 to, double baseRadius, int length, int rgb, int ticks, int flags) {
        return new SpellFxPacket(SpellFxPacket.KIND_VOID, from.x, from.y, from.z, to.x, to.y, to.z, (float) baseRadius, rgb, ticks,
                extra(effect, Math.min(255, length), MODE_CONE, flags));
    }

    /** A shaded sphere: the quad is 1.55 times the sphere's radius (the shader draws it inside). */
    public static SpellFxPacket orb(int variant, int state, Vec3 at, Vec3 to, double radius, int rgb, int ticks, int flags) {
        return billboard(ORB, seedOrb(variant, state), at, to, radius * 1.55, rgb, ticks, flags);
    }

    public static void send(ServerPlayer p, SpellFxPacket m) {
        ModNetwork.sendToTrackingAndSelf(p, m);
    }

    public static void send(ServerLevel level, Vec3 at, SpellFxPacket m) {
        ModNetwork.sendNear(level, net.minecraft.core.BlockPos.containing(at), m);
    }

    /** Jagged lightning between {@code a} and {@code b}: a few bolt strips through jittered midpoints. */
    public static void lightning(ServerPlayer p, Vec3 a, Vec3 b, double width, int rgb, int ticks, int effect) {
        var rnd = p.getRandom();
        Vec3 d = b.subtract(a);
        double len = d.length();
        int segs = Math.max(2, Math.min(8, (int) (len / 3.0)));
        Vec3 prev = a;
        for (int i = 1; i <= segs; i++) {
            Vec3 next = i == segs ? b : a.add(d.scale(i / (double) segs))
                    .add((rnd.nextDouble() - 0.5) * len * 0.18, (rnd.nextDouble() - 0.5) * len * 0.18, (rnd.nextDouble() - 0.5) * len * 0.18);
            send(p, strip(effect, rnd.nextInt(256), prev, next, width, rgb, ticks, FADE));
            prev = next;
        }
    }
}
