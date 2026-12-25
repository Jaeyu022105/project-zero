package com.projectzero.transport;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The cars a train is made of, and where each of them lies on its way (DESIGN-DOCUMENT §16f). A car is one stiff
 * thing: it rests on the rails at two points, as on its bogies, and everything in it (walls, seats, people) keeps its
 * place in it. Only the coupling or gangway column between two cars gives.
 */
public final class TrainCars {
    /** A car's first and last edge along the consist (x, blocks from the head). */
    public record Car(double from, double to) {
        double middle() { return (from + to) / 2; }

        /** Half the way between its bogies: set so that on a curve the middle hangs in as far as the ends hang out. */
        double reach() { return Math.max(0.5, (to - from) / 2 * 0.7); }
    }

    /** How a car lies: its middle, the way it heads (a unit vector), and how much it climbs for each block ahead. */
    private record Lie(double x, double y, double z, double fx, double fz, double climb) {}

    /** How a car stands off a straight station track: {sideways at its middle, sine and cosine of its turn}. */
    private record Lean(double lat, double sin, double cos) {}

    private static final Map<String, List<Car>> CARS = new HashMap<>();

    /** The gentle roll of a car under way: blocks to each side and up and down, and the way travelled for one sway. */
    private static final double SWAY = 0.022, SWAY_LEN = 27.0, HEAVE = 0.012, HEAVE_LEN = 19.0;

    private TrainCars() {}

    /** Head to tail. A column with no side walls and no side steps is what joins two cars. */
    public static synchronized List<Car> of(TrainConsist c) {
        return CARS.computeIfAbsent(c.id, k -> {
            List<Car> out = new ArrayList<>();
            int from = -1;
            for (int x = 0; x <= c.length; x++) {
                boolean body = x < c.length && !joint(c, x);
                if (body && from < 0) from = x;
                if (!body && from >= 0) {
                    out.add(new Car(from, x));
                    from = -1;
                }
            }
            if (out.isEmpty()) out.add(new Car(0, c.length));
            return Collections.unmodifiableList(out);
        });
    }

    private static boolean joint(TrainConsist c, int x) {
        for (int y = 0; y <= 3; y++) if (c.stateAt(x, y, 0) != null || c.stateAt(x, y, 4) != null) return false;
        return true;
    }

    /** Whether column {@code x} is a gangway people walk through, whose walls must stay closed on a curve. */
    public static boolean gangway(TrainConsist c, int x) {
        return joint(c, x) && c.stateAt(x, 1, 1) != null && c.stateAt(x, 1, 3) != null;
    }

    /** What puts a car's own place for x to work; see {@link #blend}. */
    private interface InCar {
        double[] at(int car);
    }

    /** The place x has in its car, or between the places the two cars beside a joint would give it. */
    private static double[] blend(List<Car> cars, double x, InCar in) {
        int i = 0;
        while (i + 1 < cars.size() && x >= cars.get(i + 1).from()) i++;
        double[] a = in.at(i);
        double end = cars.get(i).to();
        if (i + 1 >= cars.size() || x <= end) return a;
        double t = (x - end) / (cars.get(i + 1).from() - end);
        double[] b = in.at(i + 1), out = new double[a.length];
        for (int k = 0; k < a.length; k++) out[k] = a[k] + (b[k] - a[k]) * t;
        // the last one is the turn
        double d = Math.IEEEremainder(b[a.length - 1] - a[a.length - 1], 2 * Math.PI);
        out[a.length - 1] = a[a.length - 1] + d * t;
        return out;
    }

    // ------------------------------------------------------------------ on a line

    /** A train on {@code path} with its head at distance {@code head}. */
    public static OnLine onLine(TrainConsist c, LinePath path, double head) {
        return new OnLine(of(c), path, head);
    }

    public static final class OnLine {
        private final List<Car> cars;
        private final Lie[] lies;
        private final LinePath path;
        private final double head;

        private OnLine(List<Car> cars, LinePath path, double head) {
            this.cars = cars;
            this.path = path;
            this.head = head;
            lies = new Lie[cars.size()];
        }

        private Lie lie(int i) {
            if (lies[i] != null) return lies[i];
            Car car = cars.get(i);
            double d = head - car.middle();
            Vec3 front = path.smooth(d + car.reach()), rear = path.smooth(d - car.reach());
            double dx = front.x - rear.x, dz = front.z - rear.z, l = Math.max(1.0E-6, Math.hypot(dx, dz));
            double fx = dx / l, fz = dz / l;
            double sway = SWAY * Math.sin(d * 2 * Math.PI / SWAY_LEN), heave = HEAVE * Math.sin(d * 2 * Math.PI / HEAVE_LEN);
            return lies[i] = new Lie((front.x + rear.x) / 2 + fz * sway, (front.y + rear.y) / 2 + heave,
                    (front.z + rear.z) / 2 - fx * sway, fx, fz, (front.y - rear.y) / l);
        }

        /**
         * World position of the consist point (x, y, z), where whole numbers are the corners of cells, and the yaw
         * angle (radians, about +y) that turns the consist's local frame (forward = -x) onto the car there.
         */
        public double[] at(double x, double y, double z) {
            return blend(cars, x, i -> {
                Lie l = lie(i);
                double ahead = cars.get(i).middle() - x, side = z - 2.5;      // the rails' centre is the middle of row 2
                return new double[]{l.x + l.fx * ahead + l.fz * side, l.y + l.climb * ahead + 1.0 + y,
                        l.z + l.fz * ahead - l.fx * side, Math.atan2(l.fz, -l.fx)};
            });
        }
    }

    // ------------------------------------------------------------------ in a station

    /**
     * A train on a straight station track that bends over sideways ({@link TrainEntity#lateralAt}), {@code front}
     * being the head's coordinate along the track: how far the consist point (x, z) lies ahead of and beside its
     * place in a straight train, and the turn of the car there: {ahead, sideways, turn}, sideways and turned toward
     * the clockwise side.
     */
    static double[] inStation(TrainEntity e, TrainConsist c, double front, double x, double z) {
        if (!e.merges()) return new double[3];
        List<Car> cars = of(c);
        return blend(cars, x, i -> {
            Car car = cars.get(i);
            double at = front - car.middle(), r = car.reach();
            double a = e.lateralAt(at + r), b = e.lateralAt(at - r);
            double l = Math.hypot(a - b, 2 * r);
            Lean n = new Lean((a + b) / 2, (a - b) / l, 2 * r / l);
            double ahead = car.middle() - x, side = 2.5 - z;                  // rows count away from the clockwise side
            return new double[]{ahead * (n.cos - 1) - side * n.sin, n.lat + ahead * n.sin + side * (n.cos - 1),
                    Math.atan2(n.sin, n.cos)};
        });
    }
}
