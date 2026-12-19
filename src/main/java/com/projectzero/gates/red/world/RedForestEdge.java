package com.projectzero.gates.red.world;

/**
 * The dense forest that rings a red gate world (owner, 2026-12-19): instead of a visible
 * circular wall, the lagoon runs up a beach into a deep, dark forest that seems to go on forever.
 * The player can walk a little way in under the first trees, then meets an invisible barrier at
 * the world's radius; the forest keeps going {@link #DEPTH_OUT} blocks past it purely as backdrop,
 * and the client thickens the mist near the edge so the trees fade out instead of ending.
 *
 * <p>Plain Java on purpose (no Minecraft imports): {@code tools/red_gate/preview.py} compiles this
 * file with javac and renders the real output. {@link DrownedColonnadeChunkBuilder} maps the
 * block codes to block states and places the barrier ring.
 *
 * <p>Block codes passed to {@link Sink#put}:
 * ground {@code g} grass, {@code p} podzol, {@code m} moss block, {@code c} coarse dirt,
 * {@code r} rooted dirt, {@code d} dirt, {@code s} stone, {@code a} sand, {@code w} water;
 * wood {@code T} dark oak log, {@code U} mangrove log, {@code K} dark oak wood (buttress roots),
 * {@code x}/{@code z} dark oak log lying along X/Z; leaves {@code A} dark oak, {@code B} azalea,
 * {@code F} flowering azalea; plants {@code f} fern, {@code t} short grass, {@code o} moss carpet,
 * {@code y} azalea bush, {@code Y} flowering azalea bush, {@code h} cave vine stem,
 * {@code H} cave vine tip, {@code G} glowing cave vine tip (berries).
 */
public final class RedForestEdge {
    private RedForestEdge() {}

    /** The lagoon floor starts rising into the beach this many blocks inside the radius. */
    public static final int SHORE_IN = 52;
    /** The first trees stand about this many blocks inside the radius (the barrier is AT the radius). */
    public static final int TREE_LINE = 24;
    /** The backdrop forest keeps going this many blocks past the barrier. */
    public static final int DEPTH_OUT = 80;
    /** How far a tree's canopy can reach from its trunk (chunk overlap margin). */
    public static final int MAX_REACH = 11;

    private static final int CELL = 5;

    /** Receives blocks. {@code replace=false} only fills empty (air or plant) cells. */
    public interface Sink {
        void put(int x, int y, int z, char code, boolean replace);
    }

    /** True when this column belongs to the forest band rather than the open lagoon. */
    public static boolean inBand(double dist, int radius) {
        return dist >= radius - SHORE_IN && dist <= radius + DEPTH_OUT;
    }

    /** Ground surface height relative to the water line (0 = water surface), as a whole block. */
    public static int groundRel(int dx, int dz, int radius, long seed) {
        double dist = Math.sqrt((double) dx * dx + (double) dz * dz);
        double shoreStart = radius - SHORE_IN;
        double landAt = radius - TREE_LINE - 2;
        double t = clamp((dist - shoreStart) / (landAt - shoreStart), 0, 1);
        double s = t * t * (3 - 2 * t);
        double h = -3.0 + s * 5.0;                                    // seabed -3 up to land +2
        double rolling = noise(dx * 0.045, dz * 0.045, seed) * 2.0
                + noise(dx * 0.11, dz * 0.11, seed ^ 0x5EEDL) * 0.9;
        h += rolling * (0.35 + 0.65 * s);
        if (dist > landAt) {
            // The forest floor climbs gently away from the lagoon, into low hills behind the barrier.
            double out = dist - landAt;
            h += out * 0.085 + Math.max(0, out - 40) * 0.07;
            h += noise(dx * 0.02, dz * 0.02, seed ^ 0x1D6EL) * 3.0 * Math.min(1, out / 30.0);
            h = Math.max(h, 1.0);                                     // the forest floor never dips under water
        }
        return (int) Math.floor(h);
    }

    /**
     * Builds the forest band columns and every tree that touches the clip box
     * {@code [minX..maxX] x [minZ..maxZ]} (world coordinates). {@code ox, wy, oz} is the world
     * origin at the water line; nothing is written below {@code floorY + 1}.
     */
    public static void build(Sink sink, int ox, int wy, int oz, int radius, int floorY, long seed,
                             int minX, int minZ, int maxX, int maxZ) {
        // 1. Ground columns
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = minX; x <= maxX; x++) {
                int dx = x - ox, dz = z - oz;
                double dist = Math.sqrt((double) dx * dx + (double) dz * dz);
                if (!inBand(dist, radius)) continue;
                int top = wy + groundRel(dx, dz, radius, seed);
                long hsh = hash(x, z, seed);
                char surface = surfaceFor(dist, radius, hsh);
                for (int y = floorY + 1; y <= top; y++) {
                    char c;
                    if (y == top) c = surface;
                    else if (y >= top - 3) c = (surface == 'a') ? 'a' : ((hsh >>> 11) % 5 == 0 ? 'r' : 'd');
                    else c = 's';
                    sink.put(x, y, z, c, true);
                }
                for (int y = top + 1; y <= wy; y++) sink.put(x, y, z, 'w', true);
                if (top >= wy && surface != 'a') {
                    groundCover(sink, x, top + 1, z, dist, radius, hsh);
                }
            }
        }

        // 2. Trees, bushes and fallen logs on a jittered grid
        int cMinX = Math.floorDiv(minX - MAX_REACH - ox, CELL), cMaxX = Math.floorDiv(maxX + MAX_REACH - ox, CELL);
        int cMinZ = Math.floorDiv(minZ - MAX_REACH - oz, CELL), cMaxZ = Math.floorDiv(maxZ + MAX_REACH - oz, CELL);
        for (int cz = cMinZ; cz <= cMaxZ; cz++) {
            for (int cx = cMinX; cx <= cMaxX; cx++) {
                long h = hash(cx * 7919 + 13, cz * 104729 + 7, seed ^ 0x7EE5L);
                int tdx = cx * CELL + (int) ((h >>> 3) % CELL);
                int tdz = cz * CELL + (int) ((h >>> 9) % CELL);
                double dist = Math.sqrt((double) tdx * tdx + (double) tdz * tdz);
                double edge = radius - TREE_LINE + noise(tdx * 0.06, tdz * 0.06, seed ^ 0xED6EL) * 5.0;
                if (dist < edge || dist > radius + DEPTH_OUT - 3) continue;
                double roll = ((h >>> 17) & 1023) / 1023.0;
                double depth = dist - edge;                           // 0 at the tree line
                double density = depth < 10 ? 0.55 : depth < 22 ? 0.8 : 0.95;
                if (roll > density) continue;
                int gx = ox + tdx, gz = oz + tdz;
                int ground = wy + groundRel(tdx, tdz, radius, seed);
                if (ground < wy) continue;                            // keep trees out of the water
                double kindRoll = ((h >>> 29) & 1023) / 1023.0;
                long ts = h * 0x9E3779B97F4A7C15L;
                if (depth > 12 && kindRoll < 0.24) {
                    elderTree(sink, gx, ground + 1, gz, ts, minX, minZ, maxX, maxZ);
                } else if (kindRoll < 0.80) {
                    tallTree(sink, gx, ground + 1, gz, ts, depth, minX, minZ, maxX, maxZ);
                } else if (kindRoll < 0.93) {
                    bush(sink, gx, ground + 1, gz, ts);
                } else {
                    fallenLog(sink, ox, wy, oz, radius, seed, gx, gz, ts);
                }
            }
        }
    }

    private static char surfaceFor(double dist, int radius, long h) {
        if (dist < radius - TREE_LINE - 6) return 'a';                // beach
        int k = (int) ((h >>> 5) % 100);
        if (dist < radius - TREE_LINE + 2) return k < 70 ? 'g' : k < 85 ? 'c' : 'a';
        if (k < 38) return 'm';
        if (k < 70) return 'p';
        if (k < 88) return 'g';
        return 'c';
    }

    private static void groundCover(Sink sink, int x, int y, int z, double dist, int radius, long h) {
        int k = (int) ((h >>> 23) % 100);
        boolean deep = dist > radius - TREE_LINE + 4;
        if (k < (deep ? 26 : 10)) sink.put(x, y, z, 'f', false);
        else if (k < (deep ? 38 : 34)) sink.put(x, y, z, 't', false);
        else if (deep && k < 52) sink.put(x, y, z, 'o', false);
    }

    // ---- Trees -------------------------------------------------------------------------------

    /** A slim dark trunk with a rounded, ragged crown; the bulk of the forest. */
    private static void tallTree(Sink sink, int x, int y, int z, long s, double depth,
                                 int minX, int minZ, int maxX, int maxZ) {
        int height = 12 + (int) (frac(s, 1) * (depth < 10 ? 7 : 12));
        if (x + 6 < minX || x - 6 > maxX || z + 6 < minZ || z - 6 > maxZ) return;
        char log = frac(s, 2) < 0.22 ? 'U' : 'T';
        for (int dy = 0; dy < height; dy++) sink.put(x, y + dy, z, log, true);
        // a couple of short side branches
        int branches = 1 + (int) (frac(s, 3) * 3);
        for (int b = 0; b < branches; b++) {
            int by = y + height / 2 + (int) (frac(s, 10 + b) * (height / 2 - 2));
            int dir = (int) (frac(s, 20 + b) * 4);
            int bx = DIRS[dir][0], bz = DIRS[dir][1];
            for (int i = 1; i <= 2; i++) sink.put(x + bx * i, by + (i == 2 ? 1 : 0), z + bz * i, bx != 0 ? 'x' : 'z', true);
            blob(sink, x + bx * 3, by + 1, z + bz * 3, 1.8, 1.4, s + b * 31L);
        }
        double rx = 2.8 + frac(s, 4) * 1.8;
        double ry = 2.4 + frac(s, 5) * 1.2;
        blob(sink, x, y + height - 1, z, rx, ry, s);
        if (frac(s, 6) < 0.45) blob(sink, x, y + height - 1 - (int) (ry + 2), z, rx * 0.7, 1.4, s ^ 0xABCL);
    }

    /** A huge 2x2 elder tree: buttress roots, a bare tall trunk and a wide layered crown. */
    private static void elderTree(Sink sink, int x, int y, int z, long s,
                                  int minX, int minZ, int maxX, int maxZ) {
        if (x + MAX_REACH < minX || x - MAX_REACH > maxX || z + MAX_REACH < minZ || z - MAX_REACH > maxZ) return;
        int height = 24 + (int) (frac(s, 1) * 13);
        for (int dy = -1; dy < height; dy++) {
            for (int ix = 0; ix < 2; ix++) for (int iz = 0; iz < 2; iz++) sink.put(x + ix, y + dy, z + iz, 'T', true);
        }
        // buttress roots flaring out on each side
        for (int d = 0; d < 4; d++) {
            int len = 2 + (int) (frac(s, 40 + d) * 3);
            int bx = DIRS[d][0], bz = DIRS[d][1];
            int sx = x + (bx > 0 ? 1 : 0), sz = z + (bz > 0 ? 1 : 0);
            int side = (int) (frac(s, 50 + d) * 2);
            int px = bx == 0 ? side : 0, pz = bz == 0 ? side : 0;
            for (int i = 1; i <= len; i++) {
                int rh = Math.max(0, len - i);
                for (int dy = -1; dy <= rh; dy++) sink.put(sx + bx * i + px, y + dy, sz + bz * i + pz, 'K', true);
            }
            sink.put(sx + bx * (len + 1) + px, y, sz + bz * (len + 1) + pz, 'o', false);
        }
        // moss creeping up the lower trunk
        for (int dy = 0; dy < 4; dy++) {
            if (frac(s, 60 + dy) < 0.5) sink.put(x - 1, y + dy, z + (int) (frac(s, 70 + dy) * 2), 'm', false);
            if (frac(s, 80 + dy) < 0.5) sink.put(x + 2, y + dy, z + (int) (frac(s, 90 + dy) * 2), 'm', false);
        }
        // long branches into two canopy layers
        int top = y + height;
        for (int b = 0; b < 4; b++) {
            int by = top - 3 - (int) (frac(s, 100 + b) * 8);
            int d = (b + (int) (frac(s, 7) * 4)) % 4;
            int bx = DIRS[d][0], bz = DIRS[d][1];
            int len = 3 + (int) (frac(s, 110 + b) * 3);
            int sx = x + (bx > 0 ? 1 : 0), sz = z + (bz > 0 ? 1 : 0);
            for (int i = 1; i <= len; i++) {
                sink.put(sx + bx * i, by + i / 2, sz + bz * i, bx != 0 ? 'x' : 'z', true);
            }
            blob(sink, sx + bx * (len + 1), by + len / 2 + 1, sz + bz * (len + 1), 3.2, 2.0, s + b * 977L);
        }
        double rx = 6.5 + frac(s, 8) * 3.0;
        blob(sink, x, top, z, rx, 3.2, s);
        blob(sink, x, top - 6, z, rx * 0.75, 2.2, s ^ 0x1234L);
    }

    private static void bush(Sink sink, int x, int y, int z, long s) {
        double r = 1.3 + frac(s, 1) * 1.4;
        blob(sink, x, y, z, r, Math.max(1.0, r * 0.75), s);
        if (frac(s, 2) < 0.5) sink.put(x, y, z, frac(s, 3) < 0.3 ? 'Y' : 'y', true);
    }

    private static void fallenLog(Sink sink, int ox, int wy, int oz, int radius, long seed, int x, int z, long s) {
        boolean alongX = frac(s, 1) < 0.5;
        int len = 5 + (int) (frac(s, 2) * 5);
        int baseY = Integer.MIN_VALUE;
        for (int i = 0; i < len; i++) {
            int lx = alongX ? x + i : x, lz = alongX ? z : z + i;
            int g = groundRel(lx - ox, lz - oz, radius, seed);
            if (baseY == Integer.MIN_VALUE) baseY = g;
            baseY = Math.max(baseY, g);                              // the log rests on the higher ground
            int y = wy + baseY + 1;
            sink.put(lx, y, lz, alongX ? 'x' : 'z', true);
            if (frac(s, 10 + i) < 0.55) sink.put(lx, y + 1, lz, 'o', false);
        }
    }

    /** Ragged ellipsoid of leaves with cave vines hanging from its underside. */
    private static void blob(Sink sink, int cx, int cy, int cz, double rx, double ry, long s) {
        int irx = (int) Math.ceil(rx), iry = (int) Math.ceil(ry);
        for (int dx = -irx; dx <= irx; dx++) {
            for (int dz = -irx; dz <= irx; dz++) {
                int lowest = Integer.MAX_VALUE;
                for (int dy = -iry; dy <= iry; dy++) {
                    double e = (dx * dx + dz * dz) / (rx * rx) + (dy * dy) / (ry * ry);
                    long h = hash(cx + dx * 31 + dy * 1009, cz + dz * 17 - dy * 613, s);
                    double jag = ((h >>> 7) & 255) / 255.0;
                    if (e > 1.0 + (jag - 0.5) * 0.45) continue;
                    if (e > 0.72 && jag < 0.16) continue;              // holes at the crown's skin
                    int k = (int) ((h >>> 19) % 100);
                    char leaf = k < 66 ? 'A' : k < 96 ? 'B' : 'F';
                    sink.put(cx + dx, cy + dy, cz + dz, leaf, false);
                    lowest = Math.min(lowest, cy + dy);
                }
                if (lowest != Integer.MAX_VALUE) {
                    long vh = hash(cx + dx, cz + dz, s ^ 0x71E5L);
                    if (((vh >>> 5) & 255) < 30) {
                        int len = 2 + (int) ((vh >>> 13) % 6);
                        for (int i = 1; i <= len; i++) {
                            char c = i < len ? 'h' : (((vh >>> 21) & 7) == 0 ? 'G' : 'H');
                            sink.put(cx + dx, lowest - i, cz + dz, c, false);
                        }
                    }
                }
            }
        }
    }

    // ---- Maths -------------------------------------------------------------------------------

    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    static long hash(long x, long z, long seed) {
        long h = seed ^ (x * 0x632BE59BD9B4E019L) ^ (z * 0x85157AF5L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h & Long.MAX_VALUE;
    }

    private static double frac(long s, int salt) {
        return (hash(salt, salt * 31L + 7, s) & 0xFFFFFF) / (double) 0x1000000;
    }

    /** Smooth value noise in about [-1, 1]. */
    static double noise(double x, double z, long seed) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        double u = fx * fx * (3 - 2 * fx), v = fz * fz * (3 - 2 * fz);
        double a = corner(x0, z0, seed), b = corner(x0 + 1, z0, seed);
        double c = corner(x0, z0 + 1, seed), d = corner(x0 + 1, z0 + 1, seed);
        return (a + (b - a) * u) + ((c + (d - c) * u) - (a + (b - a) * u)) * v;
    }

    private static double corner(int x, int z, long seed) {
        return (hash(x, z, seed) & 0xFFFF) / 32767.5 - 1.0;
    }
}
