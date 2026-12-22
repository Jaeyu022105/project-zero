package com.projectzero.anim;

import net.minecraft.world.phys.Vec3;

/**
 * The path a long creature's head has flown, newest point first, so every body link can sit exactly where
 * the head was a moment ago (DESIGN-DOCUMENT §26g). Unlike a rope of links that cut corners, a body laid on
 * its trail keeps the shape of the flight: a loop stays a loop until the tail has passed through it.
 *
 * <p>Common-side. {@link #push} once per tick, then {@link #sample} the links at their distances from the head.
 */
public final class BodyTrail {
    private static final double MIN_STEP = 0.35;
    /** A longer jump in one tick is a teleport: the body is laid out again instead of stretched across it. */
    private static final double TELEPORT = 12.0;

    private final Vec3[] points;
    private int start = 0;
    private int count = 0;

    public BodyTrail(double length) {
        this.points = new Vec3[(int) Math.ceil(length / MIN_STEP) + 8];
    }

    public boolean isEmpty() {
        return count == 0;
    }

    private Vec3 get(int i) {
        return points[(start + i) % points.length];
    }

    /** Forgets the path and lays the body out straight behind {@code head}, along {@code back}. */
    public void reset(Vec3 head, Vec3 back) {
        start = 0;
        count = points.length;
        Vec3 step = back.normalize().scale(MIN_STEP);
        for (int i = 0; i < count; i++) points[i] = head.add(step.scale(i));
    }

    /** Records where the head is now. {@code back} is only used when the body has to be laid out afresh. */
    public void push(Vec3 head, Vec3 back) {
        if (count == 0 || head.distanceToSqr(get(0)) > TELEPORT * TELEPORT) {
            reset(head, back);
            return;
        }
        // the newest point rides with the head until it is a full step from the one before it
        if (get(0).distanceToSqr(get(1)) < MIN_STEP * MIN_STEP) {
            points[start] = head;
            return;
        }
        start = (start + points.length - 1) % points.length;
        points[start] = head;
        if (count < points.length) count++;
    }

    /** Fills {@code out[i]} with the point {@code distance[i]} blocks behind the head. Distances must increase. */
    public void sample(double[] distance, Vec3[] out) {
        double walked = 0.0;
        int seg = 0;
        for (int i = 0; i < out.length; i++) {
            while (seg < count - 2) {
                double len = get(seg).distanceTo(get(seg + 1));
                if (walked + len >= distance[i]) break;
                walked += len;
                seg++;
            }
            Vec3 a = get(seg), b = get(seg + 1);
            double len = a.distanceTo(b);
            out[i] = len < 1.0E-6 ? a : a.add(b.subtract(a).scale((distance[i] - walked) / len));
        }
    }
}
