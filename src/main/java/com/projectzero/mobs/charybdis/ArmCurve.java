package com.projectzero.mobs.charybdis;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One arm of Charybdis (DESIGN-DOCUMENT §36o): an arch from its root to wherever its tip has to be, always the same length.
 * Worked out alike on both sides from where the tip is wanted, so blows land where the arm is drawn.
 */
final class ArmCurve {
    private static final int STEPS = 20;
    private static final double[] AT = CharybdisRules.linkDistances();
    private static final double LENGTH = AT[CharybdisRules.ARM_LINKS];

    /** Middle of every link, then the root of the club. */
    final Vec3[] link = new Vec3[CharybdisRules.ARM_LINKS + 1], old = new Vec3[CharybdisRules.ARM_LINKS + 1];
    private final Vec3[] way = new Vec3[STEPS + 1];
    private final double[] run = new double[STEPS + 1];
    Vec3 tip = Vec3.ZERO, root = Vec3.ZERO, rootOld = Vec3.ZERO;
    private double rise = 20, loose = 1;
    private boolean laid = false;

    /** Moves the tip toward {@code goal}, a share {@code ease} of the way but no more than {@code most} blocks, and lays the arm. */
    void tick(Vec3 from, Vec3 out, Vec3 goal, double ease, double most, double age, double wantLoose) {
        rootOld = laid ? root : from;
        root = from;
        if (!laid) tip = goal;
        else {
            Vec3 step = goal.subtract(tip).scale(ease);
            double by = step.length();
            tip = tip.add(by > most ? step.scale(most / by) : step);
        }
        Vec3 reach = tip.subtract(from);
        double far = reach.length();
        Vec3 end = far > LENGTH * 0.97 ? from.add(reach.scale(LENGTH * 0.97 / far)) : tip;
        double low = 0, high = 70;
        for (int n = 0; n < 9; n++) {
            rise = (low + high) * 0.5;
            if (lay(from, out, end) > LENGTH) high = rise; else low = rise;
        }
        loose += (wantLoose - loose) * 0.12;
        Vec3 side = new Vec3(-reach.z, 0, reach.x), ahead = reach.multiply(1, 0, 1);
        side = side.lengthSqr() < 0.01 ? new Vec3(-out.z, 0, out.x) : side.normalize();
        ahead = ahead.lengthSqr() < 0.01 ? out : ahead.normalize();
        for (int i = 0; i < link.length; i++) {
            // it winds like a snake while it has nothing to hit; root and tip stay where they are
            double t = i / (double) CharybdisRules.ARM_LINKS, swing = loose * Math.sin(t * Math.PI) * (1.2 + 1.8 * t);
            Vec3 p = along(AT[i]).add(side.scale(swing * Math.sin(age * 0.055 - i * 0.62))).add(ahead.scale(swing * 0.8 * Math.sin(age * 0.047 - i * 0.55 + 1.2)));
            old[i] = laid ? link[i] : p;
            link[i] = p;
        }
        laid = true;
    }

    private double lay(Vec3 from, Vec3 out, Vec3 end) {
        Vec3 a = from.add(out.scale(Math.min(7, rise * 0.3))).add(0, rise, 0), b = end.add(0, rise * 0.85, 0);
        way[0] = from;
        double sum = 0;
        for (int k = 1; k <= STEPS; k++) {
            double t = k / (double) STEPS, u = 1 - t;
            way[k] = from.scale(u * u * u).add(a.scale(3 * u * u * t)).add(b.scale(3 * u * t * t)).add(end.scale(t * t * t));
            sum += way[k].distanceTo(way[k - 1]);
            run[k] = sum;
        }
        return sum;
    }

    private Vec3 along(double d) {
        int k = 1;
        while (k < STEPS && run[k] < d) k++;
        return way[k - 1].lerp(way[k], Mth.clamp((d - run[k - 1]) / Math.max(1.0E-4, run[k] - run[k - 1]), 0, 1.2));
    }

    Vec3 link(int i, float partial) { return old[i] == null ? root : old[i].lerp(link[i], partial); }
}
