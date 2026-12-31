package com.projectzero.reach.world;

import com.projectzero.reach.Realm;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Where everything lies in the hidden realms. Both lands have the same plan, one floating and one sunken. */
public final class ReachMap {
    private ReachMap() {}

    public enum Kind { TOWN, TOWER, ARRIVAL, HOME, HALL, GROVE, COLONNADE, POOL, ARCH, BARE }

    /** A place with level ground: an island above, a plain below. {@code y} is the ground block. */
    public record Site(int x, int z, int y, double r, double flat, Kind kind) {
        double off(double px, double pz) { return Math.hypot(px - x, pz - z); }
    }

    public record Road(Site a, Site b) {
        double length() { return Math.hypot(b.x - a.x, b.z - a.z); }
        /** How far along (0 to 1) the nearest point is. */
        double along(double x, double z) {
            double dx = b.x - a.x, dz = b.z - a.z;
            return Math.max(0, Math.min(1, ((x - a.x) * dx + (z - a.z) * dz) / (dx * dx + dz * dz)));
        }
        double off(double x, double z) {
            double t = along(x, z);
            return Math.hypot(a.x + (b.x - a.x) * t - x, a.z + (b.z - a.z) * t - z);
        }
        /** Height of the walking surface's block, in half steps; level near both ends. */
        double height(double t) {
            double from = Math.min(0.4, a.flat / length()), to = 1 - Math.min(0.4, b.flat / length());
            double u = Math.max(0, Math.min(1, (t - from) / (to - from)));
            return Math.round(2 * (a.y + (b.y - a.y) * u)) / 2.0;
        }
    }

    // ------------------------------------------------------------------ the two lands

    public static final Site U_TOWN = new Site(0, 0, 150, 128, 92, Kind.TOWN), U_TOWER = new Site(0, -420, 170, 98, 62, Kind.TOWER),
            U_ARRIVAL = new Site(-430, 260, 130, 78, 34, Kind.ARRIVAL), U_HALL = new Site(-230, 150, 141, 58, 30, Kind.HALL),
            U_MID = new Site(34, -215, 160, 46, 18, Kind.COLONNADE), U_GARDEN = new Site(250, 180, 162, 62, 20, Kind.GROVE),
            U_FAR = new Site(394, 288, 182, 40, 12, Kind.ARCH), U_HOME = new Site(520, 380, 202, 70, 28, Kind.HOME);
    public static final Site D_TOWN = new Site(0, 0, 84, 150, 96, Kind.TOWN), D_TOWER = new Site(0, -420, 84, 110, 66, Kind.TOWER),
            D_ARRIVAL = new Site(-430, 260, 76, 60, 30, Kind.ARRIVAL), D_HALL = new Site(-230, 150, 82, 60, 30, Kind.HALL),
            D_MID = new Site(34, -215, 80, 40, 16, Kind.COLONNADE), D_GARDEN = new Site(250, 180, 88, 50, 24, Kind.POOL),
            D_FAR = new Site(394, 288, 92, 36, 12, Kind.ARCH), D_HOME = new Site(520, 380, 96, 60, 26, Kind.HOME);

    public static final List<Site> UPPER = List.of(U_TOWN, U_TOWER, U_ARRIVAL, U_HALL, U_MID, U_GARDEN, U_FAR, U_HOME);
    public static final List<Site> UNDER = List.of(D_TOWN, D_TOWER, D_ARRIVAL, D_HALL, D_MID, D_GARDEN, D_FAR, D_HOME);
    public static final List<Road> UPPER_ROADS = roads(UPPER), UNDER_ROADS = roads(UNDER);

    private static List<Road> roads(List<Site> s) {
        return List.of(new Road(s.get(2), s.get(3)), new Road(s.get(3), s.get(0)), new Road(s.get(0), s.get(4)), new Road(s.get(4), s.get(1)),
                new Road(s.get(0), s.get(5)), new Road(s.get(5), s.get(6)), new Road(s.get(6), s.get(7)));
    }

    public static List<Site> sites(Realm r) { return r == Realm.UPPER ? UPPER : UNDER; }
    public static Site town(Realm r) { return sites(r).get(0); }
    public static Site tower(Realm r) { return sites(r).get(1); }
    public static Site arrival(Realm r) { return sites(r).get(2); }
    public static Site home(Realm r) { return sites(r).get(7); }

    /** Lone islands between the known ones, one at most in each cell. */
    static final int CELL = 176;
    private static final Kind[] WILD = {Kind.GROVE, Kind.BARE, Kind.COLONNADE, Kind.POOL, Kind.HALL, Kind.ARCH, Kind.BARE, Kind.GROVE};

    static List<Site> isles(int x0, int z0, int x1, int z1) {
        List<Site> l = new ArrayList<>();
        for (Site s : UPPER) if (s.x + s.r * 1.5 > x0 && s.x - s.r * 1.5 < x1 && s.z + s.r * 1.5 > z0 && s.z - s.r * 1.5 < z1) l.add(s);
        for (int cx = Math.floorDiv(x0, CELL) - 1; cx <= Math.floorDiv(x1, CELL) + 1; cx++) for (int cz = Math.floorDiv(z0, CELL) - 1; cz <= Math.floorDiv(z1, CELL) + 1; cz++) {
            Site s = wild(cx, cz);
            if (s != null) l.add(s);
        }
        return l;
    }

    private static Site wild(int cx, int cz) {
        if (Hash.of(cx, 1, cz, 41) > 0.66) return null;
        int x = cx * CELL + CELL / 2 + (int) ((Hash.of(cx, 2, cz, 41) - 0.5) * 80), z = cz * CELL + CELL / 2 + (int) ((Hash.of(cx, 3, cz, 41) - 0.5) * 80);
        double r = 18 + 40 * Math.pow(Hash.of(cx, 4, cz, 41), 1.6);
        for (Site s : UPPER) if (s.off(x, z) < s.r + r + 26) return null;
        for (Road w : UPPER_ROADS) if (w.off(x, z) < r + 24) return null;
        int y = 104 + (int) (118 * Hash.of(cx, 5, cz, 41));
        return new Site(x, z, y, r, r > 30 ? r * 0.42 : 5, r > 30 ? WILD[(int) (Hash.of(cx, 6, cz, 41) * WILD.length)] : Kind.BARE);
    }

    // ------------------------------------------------------------------ the floors

    public static final int FLOOR_CELL = 1024;
    /** Along the way of a floor, from its middle: the gate back, where one arrives, the keeper's ring, the gate on. */
    public static final int BACK = -104, ENTER = -97, ARENA = 58, ON = 102;
    public static final int ARENA_R = 25;
    private static final int[] UPPER_Y = {120, 120, 96, 100}, UNDER_Y = {70, 74, 60, 60};

    public static int floorX(Realm r, int k) { return (r == Realm.UPPER ? k : k + 4) * FLOOR_CELL + 512; }
    public static final int FLOOR_Z = 512;
    /** Ground block where one arrives. */
    public static int floorY(Realm r, int k) { return (r == Realm.UPPER ? UPPER_Y : UNDER_Y)[k]; }

    /** Which floor a place in the towers' world belongs to: 0 to 3 upper, 4 to 7 under, -1 outside. */
    public static int cell(double x, double z) {
        int c = (int) Math.floor(x / FLOOR_CELL);
        return c < 0 || c > 7 || z < 0 || z > FLOOR_CELL ? -1 : c;
    }

    /** Ground block in the middle of the keeper's ring. */
    public static BlockPos arena(Realm r, int k) {
        if (k == 3) return new BlockPos(floorX(r, 3) + (r == Realm.UPPER ? 12 : 10), floorY(r, 3), FLOOR_Z);
        return new BlockPos(floorX(r, k) + ARENA, floorY(r, k) + rise(r, k, ARENA), FLOOR_Z);
    }

    /** Where someone stands who comes in from below (or, with {@code far}, back from above). */
    public static BlockPos entry(Realm r, int k, boolean far) {
        if (k == 3) return new BlockPos(floorX(r, 3) - 30, floorY(r, 3) + 1, FLOOR_Z);
        int x = far ? ON - 6 : ENTER;
        return new BlockPos(floorX(r, k) + x, floorY(r, k) + rise(r, k, x) + 1, FLOOR_Z);
    }

    /** How much the way climbs from the arrival: only the Storm Stair does. */
    static int rise(Realm r, int k, int x) {
        return r == Realm.UPPER && k == 2 ? (int) Math.round(Math.max(0, Math.min(1, (x + 84) / 116.0)) * 64) : 0;
    }

    // ------------------------------------------------------------------ towns

    /** One plot of a town: middle, quarter turns (0 faces -z), and what stands there. */
    public record Plot(int x, int z, int turn, int what) {}
    public static final int HALL = 0, MARKET = 1, HOUSE = 2, SPIRE = 3, SHRINE = 4, WELL = 5;

    /** The hall at the head of the square, the market beside it, houses in two rings with their doors to the middle. */
    public static final List<Plot> PLOTS = plots();

    private static List<Plot> plots() {
        List<Plot> l = new ArrayList<>();
        l.add(new Plot(0, 0, 0, WELL));
        l.add(new Plot(0, 52, 0, HALL));
        l.add(new Plot(-46, 22, 1, MARKET));
        l.add(new Plot(48, -20, 3, SHRINE));
        int[][] houses = {{-46, -20, 1}, {48, 22, 3}, {-24, -44, 2}, {25, -44, 2}, {-68, 0, 1}, {70, 0, 3}, {-52, -52, 2}, {54, -52, 2}, {-40, 60, 0}, {42, 60, 0}, {-72, 40, 1}, {74, 42, 3}, {-74, -32, 1}, {76, -30, 3}};
        for (int[] h : houses) l.add(new Plot(h[0], h[1], h[2], HOUSE));
        for (int[] s : new int[][]{{-28, -76}, {30, -76}, {-84, 18}, {86, 20}, {-20, 84}, {22, 84}}) l.add(new Plot(s[0], s[1], 0, SPIRE));
        return List.copyOf(l);
    }

    /** Where the people of a town stand, from its middle: elder, trader, tower keeper, and townsfolk. */
    public static final int[][] POSTS = {{0, 45, 0}, {-37, 22, 3}, {6, -14, 2}, {38, -20, 1}, {-12, 8, 1}, {14, 10, 3}, {-24, -30, 0}, {26, -30, 0}, {-58, 4, 3}, {60, 4, 1}, {-34, 46, 2}, {34, 46, 2}, {4, 24, 0}};
}
