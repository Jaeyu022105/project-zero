package com.projectzero.gates;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The layout of an ancient gate's ruins: the raised plinth the ring stands on, which ring stones have
 * fallen, and the broken masonry scattered around it. {@link AncientGate} turns the plan into blocks.
 *
 * Deliberately free of Minecraft types, so {@code tools/ancient_gate/preview.py} can compile and run
 * this exact class to render previews. Keep it that way: plain Java only.
 *
 * Coordinates are AncientGate's: {@code u} along the portal width, {@code n} along its normal (the
 * walk-through direction), {@code h} up from the portal anchor. The plinth's top layer is h = -1, so
 * the rift stands on it; the land it was built on is about h = -1 - {@link #lift()}.
 */
public final class AncientGatePlan {

    /** The structural variants. Each one lifts the gate off the land a different way. */
    public enum Layout {
        /** A weathered ziggurat with stairs up the front and back. */
        STEPPED_DAIS,
        /** The dais has been swallowed by a grassy (or sandy, snowy...) mound; old stairs poke through. */
        EARTH_MOUND,
        /** A stepped dais with one corner caved in, its blocks strewn down the slope. */
        COLLAPSED_TERRACE,
        /** A dais ringed by tall pillars, most of them snapped, their drums lying in the grass. */
        PILLAR_COURT;

        public static Layout byName(String raw) {
            for (Layout l : values()) {
                if (l.name().equalsIgnoreCase(raw)) return l;
            }
            return null;
        }
    }

    public enum Role {
        /** Palette masonry. */
        MAIN, ALT, ACCENT, FOUNDATION,
        /** Shaped palette masonry. STAIRS carries {@link Block#dir()}: the side its tall half faces. */
        STAIRS, SLAB, WALL,
        /** The land's own top block (grass, sand...) and the block under it. */
        SOIL, SUBSOIL,
        /** Ancient gate stone pieces. */
        RUBBLE, PLATE_HIGH, PLATE_LOW, SEAL,
        /** Fill downward from here with foundation (or subsoil) until something solid is met. */
        FILL, FILL_SOIL;

        boolean supports() {
            return switch (this) {
                case MAIN, ALT, ACCENT, FOUNDATION, SOIL, SUBSOIL, FILL, FILL_SOIL -> true;
                default -> false;
            };
        }
    }

    /** Directions in plan axes, for stairs. */
    public static final int POS_U = 0, NEG_U = 1, POS_N = 2, NEG_N = 3;

    /**
     * One block of the plan. {@code dark} only matters for gate stone pieces: dark plates show the
     * cracked texture, dark rubble does not glow.
     */
    public record Block(int u, int h, int n, Role role, int dir, boolean dark) {}

    /** The land: {@code h} of the top solid block of a column (ignoring plants, leaves and logs). */
    public interface Ground {
        int top(int u, int n);
    }

    /**
     * Furthest any block goes from the centre column. World generation may only write to the 3x3
     * chunks around the feature's origin, so this must stay at 15 or less.
     */
    public static final int REACH = 15;

    private final int pw;
    private final int ph;
    private final int size;           // 0 small, 1 medium, 2 large
    private final int[][] ring;       // {u, h, keystone ? 1 : 0}
    private final long seed;
    private final Random rng;
    private final Layout layout;
    private final int lift;
    private final int depth;          // half depth of the plinth's top along n
    private final int uMin;
    private final int uMax;
    private final int cu;             // centre column
    private final Map<Long, Block> blocks = new HashMap<>();
    private final Map<Long, Integer> columnTop = new HashMap<>();
    private final Set<Integer> broken = new HashSet<>();
    private Ground ground;
    private boolean generated;

    /**
     * @param ring   the ring cells: {u, h, 1 if keystone else 0}
     * @param layout a layout, or null to pick one from the seed
     */
    public AncientGatePlan(int portalWidth, int portalHeight, int sizeIndex, int[][] ring, long seed, Layout layout) {
        this.pw = portalWidth;
        this.ph = portalHeight;
        this.size = Math.max(0, Math.min(2, sizeIndex));
        this.ring = ring;
        this.seed = seed;
        this.rng = new Random(seed);
        this.layout = layout != null ? layout : Layout.values()[rng.nextInt(Layout.values().length)];
        int minU = Integer.MAX_VALUE;
        int maxU = Integer.MIN_VALUE;
        for (int[] c : ring) {
            minU = Math.min(minU, c[0]);
            maxU = Math.max(maxU, c[0]);
        }
        this.uMin = minU - 1;
        this.uMax = maxU + 1;
        this.cu = pw / 2;
        int baseLift = new int[] {2, 3, 4}[size];
        // Medium and large gates sometimes sit a step lower, so not every gate is the same height.
        int lifted = Math.max(2, baseLift - (size > 0 && rng.nextInt(3) == 0 ? 1 : 0));
        // Earth piles higher than masonry: a mound needs the extra height to read as one.
        this.lift = this.layout == Layout.EARTH_MOUND ? lifted + 1 : lifted;
        this.depth = new int[] {2, 3, 4}[size];
    }

    public Layout layout() { return layout; }

    /** How far the portal anchor sits above the land: the plinth's height. */
    public int lift() { return lift; }

    /** Indices (into the ring array) of ring stones that have already fallen. */
    public Set<Integer> brokenRing() { return broken; }

    public Collection<Block> blocks() { return blocks.values(); }

    /** Lays the whole thing out against {@code ground}. Call once. */
    public AncientGatePlan generate(Ground ground) {
        if (generated) return this;
        generated = true;
        this.ground = ground;
        switch (layout) {
            case STEPPED_DAIS -> stepped(false);
            case COLLAPSED_TERRACE -> stepped(true);
            case EARTH_MOUND -> mound();
            case PILLAR_COURT -> {
                stepped(false);
                pillars();
            }
        }
        paving();
        if (layout != Layout.PILLAR_COURT) cornerStubs();
        breakRing();
        scatterRuins();
        return this;
    }

    // ---------------------------------------------------------------------------------------------
    // Plinths

    /** Steps away from the plinth top in each axis (0 on the top itself). */
    private int du(int u) { return Math.max(0, Math.max(uMin - u, u - uMax)); }
    private int dn(int n) { return Math.max(0, Math.abs(n) - depth); }

    private void stepped(boolean collapse) {
        int su = rng.nextBoolean() ? 1 : -1;
        int sn = rng.nextBoolean() ? 1 : -1;
        double halfU = (uMax - uMin) / 2.0;
        double uMid = (uMin + uMax) / 2.0;
        double threshold = 1.05 + rng.nextDouble() * 0.15;
        List<int[]> fallenFrom = new ArrayList<>();

        for (int u = uMin - lift + 1; u <= uMax + lift - 1; u++) {
            for (int n = -depth - lift + 1; n <= depth + lift - 1; n++) {
                int du = du(u);
                int dn = dn(n);
                int t = Math.max(du, dn);
                if (t >= lift) continue;
                int top = -1 - t;

                if (collapse && !ringSupport(u, n)) {
                    double m = su * (u - uMid) / (halfU + lift) + sn * n / (double) (depth + lift)
                            + (noise(u, n) - 0.5) * 0.3;
                    if (m > threshold) {
                        int drop = 1 + (int) ((m - threshold) * lift * 2.5);
                        int newTop = Math.max(-1 - lift, top - drop);
                        for (int h = top; h > newTop; h--) fallenFrom.add(new int[] {u, n});
                        if (newTop > -1 - lift) {
                            put(u, newTop, n, pick(0.45, Role.FOUNDATION, 0.35, Role.ALT, Role.SOIL), 0);
                            fill(u, newTop - 1, n, false);
                            if (rng.nextFloat() < 0.25F) put(u, newTop + 1, n, Role.RUBBLE, 0, true);
                            else if (rng.nextFloat() < 0.15F) put(u, newTop + 1, n, Role.SLAB, 0);
                        }
                        continue;
                    }
                }

                boolean edgeOfTier = t > 0 || du == 0 && dn == 0 && (u == uMin || u == uMax || Math.abs(n) == depth);
                boolean bottom = t == lift - 1;
                boolean corner = du > 0 && du == dn;
                Role role;
                int dir = 0;
                if (t == 0) {
                    role = pick(0.55, Role.MAIN, 0.3, Role.ALT, Role.FOUNDATION);
                    if (n == 0 && rng.nextFloat() < 0.4F) role = Role.ACCENT;   // the old line the ring was set in
                } else if (corner) {
                    if (rng.nextFloat() < (bottom ? 0.5F : 0.35F)) {          // corners go first
                        fill(u, top - 1, n, false);
                        continue;
                    }
                    role = pick(0.5, Role.ALT, 0.3, Role.MAIN, Role.FOUNDATION);
                } else if (dn >= du) {
                    // Front and back: stairs climbing toward the rift.
                    role = Role.STAIRS;
                    dir = n > 0 ? NEG_N : POS_N;
                    float r = rng.nextFloat();
                    if (r < 0.1F) {
                        fill(u, top - 1, n, false);
                        continue;
                    }
                    if (r < 0.25F) role = Role.SLAB;
                    else if (r < 0.33F) role = Role.ALT;
                } else {
                    // Sides: plain block ledges, the odd one worn into a stair.
                    role = pick(0.5, Role.MAIN, 0.35, Role.ALT, Role.FOUNDATION);
                    if (rng.nextFloat() < 0.15F) {
                        role = Role.STAIRS;
                        dir = u > uMid ? NEG_U : POS_U;
                    }
                }
                if (bottom && edgeOfTier && rng.nextFloat() < 0.2F) role = Role.SOIL;   // the land creeping back
                put(u, top, n, role, dir);
                fill(u, top - 1, n, false);
            }
        }

        // The collapsed corner's stones lie strewn down the slope and across the grass beyond it.
        if (collapse && !fallenFrom.isEmpty()) {
            int count = Math.min(fallenFrom.size(), 6 + size * 4);
            for (int i = 0; i < count; i++) {
                int[] from = fallenFrom.get(rng.nextInt(fallenFrom.size()));
                int u = from[0] + su * (1 + rng.nextInt(3 + lift));
                int n = from[1] + sn * (1 + rng.nextInt(3 + lift));
                float r = rng.nextFloat();
                Role role = r < 0.3F ? Role.ALT : r < 0.5F ? Role.FOUNDATION : r < 0.65F ? Role.MAIN
                        : r < 0.8F ? Role.STAIRS : r < 0.9F ? Role.SLAB : Role.RUBBLE;
                dropOn(u, n, role, rng.nextInt(4));
            }
        }
    }

    /** Columns that must stay whole: under the ring and the rune plates flanking the rift. */
    private boolean ringSupport(int u, int n) {
        return Math.abs(n) <= 1 && u >= uMin && u <= uMax;
    }

    private void mound() {
        double uMid = (uMin + uMax) / 2.0;
        double halfU = (uMax - uMin) / 2.0;
        // Room for the slope: two blocks per level where the 15-block reach allows it.
        double runU = Math.max(lift, Math.min(lift * 2.2, REACH - halfU - 1));
        double runN = lift * 2.2;
        int reachU = (int) Math.ceil(halfU + runU);
        int reachN = (int) Math.ceil(depth + runN);
        boolean[] stairway = {rng.nextFloat() < 0.8F, rng.nextFloat() < 0.5F};   // front, back
        int stairU = cu + rng.nextInt(3) - 1;

        for (int u = (int) Math.floor(uMid - reachU); u <= (int) Math.ceil(uMid + reachU); u++) {
            for (int n = -reachN; n <= reachN; n++) {
                double dx = Math.max(0, Math.abs(u - uMid) - halfU) / runU;
                double dz = dn(n) / runN;
                double d = Math.sqrt(dx * dx + dz * dz) + (noise(u, n) - 0.5) * 0.25;
                int height = d <= 0 ? lift : (int) Math.round(lift * (1 - d));
                if (du(u) == 0 && dn(n) == 0) height = lift;
                if (height <= 0) continue;
                int top = -1 - (lift - height);
                boolean onTop = du(u) == 0 && dn(n) == 0;
                boolean stairs = !onTop && Math.abs(u - stairU) <= (size == 0 ? 0 : 1)
                        && (n > 0 ? stairway[0] : stairway[1]);
                Role role;
                int dir = 0;
                if (onTop) {
                    boolean rim = u == uMin || u == uMax || Math.abs(n) == depth;
                    role = rim && rng.nextFloat() < 0.55F ? Role.SOIL
                            : pick(0.5, Role.MAIN, 0.35, Role.ALT, Role.FOUNDATION);
                } else if (stairs) {
                    // Old steps, half swallowed by the earth.
                    role = rng.nextFloat() < 0.3F ? Role.SOIL : Role.STAIRS;
                    dir = n > 0 ? NEG_N : POS_N;
                } else {
                    float r = rng.nextFloat();
                    role = r < 0.12F ? Role.ALT : r < 0.2F ? Role.FOUNDATION : r < 0.24F ? Role.STAIRS : Role.SOIL;
                    dir = rng.nextInt(4);
                }
                put(u, top, n, role, dir);
                fill(u, top - 1, n, !onTop);
                // A dressed stone breaking the surface here and there.
                if (!onTop && !stairs && role == Role.SOIL && rng.nextFloat() < 0.05F) {
                    put(u, top + 1, n, rng.nextBoolean() ? Role.ALT : Role.ACCENT, 0);
                }
            }
        }
    }

    private void pillars() {
        List<int[]> spots = new ArrayList<>();
        for (int u : new int[] {uMin, uMax}) {
            for (int n : new int[] {-depth, depth}) spots.add(new int[] {u, n});
        }
        if (size >= 1) {
            // A guardian pair standing just outside the ring.
            spots.add(new int[] {uMin, 0});
            spots.add(new int[] {uMax, 0});
        }
        int full = Math.max(4, (int) (ph * 0.8));
        for (int[] s : spots) {
            int u = s[0];
            int n = s[1];
            if (n == 0 && blocks.containsKey(key(u, 0, n))) continue;
            float r = rng.nextFloat();
            int height = r < 0.25F ? full : r < 0.75F ? 2 + rng.nextInt(Math.max(1, full - 3)) : 1;
            int baseH = 0;
            put(u, baseH, n, Role.ACCENT, 0);
            for (int h = 1; h < height; h++) {
                put(u, baseH + h, n, size == 0 ? Role.WALL : pick(0.5, Role.MAIN, 0.4, Role.ALT, Role.FOUNDATION), 0);
            }
            if (height == full) {
                put(u, baseH + height, n, Role.ACCENT, 0);   // capital
            } else if (height > 1 && rng.nextBoolean()) {
                put(u, baseH + height, n, Role.STAIRS, rng.nextInt(4));   // snapped top
            }
            // The missing drums lie where they fell, outward from the court.
            int missing = full - height;
            if (missing <= 0) continue;
            int stepU = n == 0 ? (u < cu ? -1 : 1) : 0;
            int stepN = n == 0 ? 0 : Integer.signum(n);
            if (stepU == 0 && stepN == 0) stepN = 1;
            if (n != 0 && rng.nextBoolean()) {   // corner pillars may topple sideways instead
                stepU = u < cu ? -1 : 1;
                stepN = 0;
            }
            int len = Math.min(missing, 3 + size);
            for (int i = 1; i <= len + 1; i++) {
                if (rng.nextFloat() < 0.2F) continue;   // broken into pieces
                Role role = i == len + 1 ? Role.ACCENT : pick(0.5, Role.MAIN, 0.5, Role.ALT, Role.ALT);
                if (i == len + 1 && height == full) break;
                dropOn(u + stepU * (i + 1), n + stepN * (i + 1), role, 0);
            }
        }
    }

    /** A worn stub or two at the corners of the top of the plinth. */
    private void cornerStubs() {
        for (int u : new int[] {uMin, uMax}) {
            for (int n : new int[] {-depth, depth}) {
                if (rng.nextFloat() > 0.45F) continue;
                Integer top = columnTop.get(col(u, n));
                if (top == null || top != -1) continue;
                int tall = 1 + rng.nextInt(size + 2);
                for (int h = 0; h < tall; h++) {
                    put(u, h, n, h == 0 ? Role.ACCENT : size == 0 ? Role.WALL : Role.ALT, 0);
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Paving and the ring

    /** Worn plates on the plinth top: rune plates flank the rift, many others are gone. */
    private void paving() {
        for (int u = uMin; u <= uMax; u++) {
            for (int n = -depth; n <= depth; n++) {
                if (n == 0) continue;
                Integer top = columnTop.get(col(u, n));
                if (top == null || top != -1) continue;
                if (blocks.containsKey(key(u, 0, n))) continue;
                Block under = blocks.get(key(u, -1, n));
                if (under == null || under.role() == Role.SOIL) continue;
                boolean flank = Math.abs(n) == 1 && u >= 0 && u < pw;
                boolean edge = Math.abs(n) == depth || u == uMin || u == uMax;
                if (!flank && rng.nextFloat() < (edge ? 0.65F : 0.4F)) continue;
                Role plate = flank ? Role.SEAL : edge || rng.nextFloat() < 0.3F ? Role.PLATE_LOW : Role.PLATE_HIGH;
                put(u, 0, n, plate, 0, !flank && rng.nextFloat() < 0.45F);
            }
        }
    }

    /**
     * Whole sections of the ring have fallen, not single stones: one to three arcs on the upper
     * shoulders. The keystones and the stones set in the plinth hold, so the circle still reads.
     */
    private void breakRing() {
        double cx = pw / 2.0;
        double cy = ph / 2.0;
        int arcs = 1 + (size > 0 ? rng.nextInt(2) : 0) + (size == 2 && rng.nextInt(3) == 0 ? 1 : 0);
        double[][] spans = new double[arcs][];
        for (int i = 0; i < arcs; i++) {
            double centre;
            do {
                centre = 8 + rng.nextDouble() * 164;
            } while (Math.abs(centre - 90) < 16);
            double half = 11 + rng.nextDouble() * (size == 0 ? 10 : 16);
            spans[i] = new double[] {centre, half};
        }
        for (int i = 0; i < ring.length; i++) {
            int u = ring[i][0];
            int h = ring[i][1];
            if (ring[i][2] == 1 || h == 0) continue;
            double a = Math.toDegrees(Math.atan2(h + 0.5 - cy, u + 0.5 - cx));
            boolean gone = rng.nextFloat() < 0.06F;
            for (double[] s : spans) {
                double off = Math.abs(a - s[0]);
                if (off < s[1] * 0.65) gone = true;
                else if (off < s[1] && rng.nextBoolean()) gone = true;   // ragged ends
            }
            if (!gone) continue;
            broken.add(i);
            // The fallen stone: on the plinth beside the gap, or tumbled down to the grass.
            int side = u + 0.5 < cx ? -1 : 1;
            int fu = u + side * rng.nextInt(3);
            int fn = (rng.nextBoolean() ? 1 : -1)
                    * (rng.nextFloat() < 0.35F ? depth + lift + rng.nextInt(3) : 1 + rng.nextInt(depth));
            float r = rng.nextFloat();
            dropOn(fu, fn, r < 0.6F ? Role.RUBBLE : r < 0.85F ? Role.ALT : Role.SLAB, 0);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Ruins around the gate

    private enum Ruin { BROKEN_PILLAR, FALLEN_PILLAR, WALL_STUB, HALF_BURIED, FALLEN_ARCH, RUBBLE_PILE }

    private void scatterRuins() {
        int wanted = new int[] {5, 7, 9}[size] + rng.nextInt(3);
        int placed = 0;
        Ruin[] kinds = Ruin.values();
        int[] weight = {24, 20, 20, 16, 8, 12};
        for (int tries = 0; tries < wanted * 12 && placed < wanted; tries++) {
            int u = cu - REACH + 1 + rng.nextInt(REACH * 2 - 1);
            int n = -REACH + 1 + rng.nextInt(REACH * 2 - 1);
            if (nearStructure(u, n, 2)) continue;
            int total = 0;
            for (int w : weight) total += w;
            int roll = rng.nextInt(total);
            Ruin kind = kinds[0];
            for (int i = 0; i < kinds.length; i++) {
                roll -= weight[i];
                if (roll < 0) {
                    kind = kinds[i];
                    break;
                }
            }
            if (ruin(kind, u, n)) placed++;
        }
    }

    /** True if a planned block stands within {@code margin} columns of (u, n), or it's the ring line. */
    private boolean nearStructure(int u, int n, int margin) {
        for (int a = -margin; a <= margin; a++) {
            for (int b = -margin; b <= margin; b++) {
                if (columnTop.containsKey(col(u + a, n + b))) return true;
                if (n + b == 0 && u + a >= uMin - 1 && u + a <= uMax + 1) return true;
            }
        }
        return false;
    }

    private boolean ruin(Ruin kind, int u, int n) {
        int g = ground.top(u, n);
        int land = -1 - lift;
        if (Math.abs(g - land) > 4) return false;   // a cliff or a pit: leave it be
        boolean alongU = rng.nextBoolean();
        int su = alongU ? 1 : 0;
        int sn = alongU ? 0 : 1;
        List<Block> parts = new ArrayList<>();
        switch (kind) {
            case BROKEN_PILLAR -> {
                int tall = 2 + rng.nextInt(3 + size * 2);
                boolean sunk = rng.nextFloat() < 0.4F;
                int h0 = sunk ? g : g + 1;
                parts.add(new Block(u, h0, n, Role.ACCENT, 0, false));
                for (int h = 1; h < tall; h++) {
                    parts.add(new Block(u, h0 + h, n, size == 0 ? Role.WALL : rng.nextBoolean() ? Role.MAIN : Role.ALT, 0, false));
                }
                if (rng.nextBoolean()) parts.add(new Block(u, h0 + tall, n, Role.STAIRS, rng.nextInt(4), false));
                // Its upper drums at its foot.
                if (rng.nextBoolean()) {
                    int len = 1 + rng.nextInt(3);
                    int fu = rng.nextBoolean() ? 1 : -1;
                    for (int i = 2; i < 2 + len; i++) {
                        int pu = u + (alongU ? fu * i : 0);
                        int pn = n + (alongU ? 0 : fu * i);
                        parts.add(new Block(pu, ground.top(pu, pn) + 1, pn, rng.nextBoolean() ? Role.MAIN : Role.ALT, 0, false));
                    }
                }
            }
            case FALLEN_PILLAR -> {
                int len = 3 + rng.nextInt(2 + size * 2);
                for (int i = 0; i < len; i++) {
                    if (i > 0 && i < len - 1 && rng.nextFloat() < 0.15F) continue;
                    int pu = u + su * i;
                    int pn = n + sn * i;
                    int pg = ground.top(pu, pn);
                    // Half buried: most drums sit in the ground, the odd one on top of it.
                    int h = rng.nextFloat() < 0.65F ? pg : pg + 1;
                    Role role = i == 0 ? Role.ACCENT : i == len - 1 && rng.nextBoolean() ? Role.STAIRS
                            : rng.nextBoolean() ? Role.MAIN : Role.ALT;
                    int dir = alongU ? POS_U : POS_N;
                    parts.add(new Block(pu, h, pn, role, dir, false));
                }
            }
            case WALL_STUB -> {
                int len = 2 + rng.nextInt(3 + size);
                for (int i = 0; i < len; i++) {
                    int pu = u + su * i;
                    int pn = n + sn * i;
                    int pg = ground.top(pu, pn);
                    int tall = 1 + rng.nextInt(i == 0 || i == len - 1 ? 2 : 3);
                    for (int h = 1; h <= tall; h++) {
                        Role role = rng.nextFloat() < 0.6F ? Role.MAIN : Role.ALT;
                        parts.add(new Block(pu, pg + h, pn, role, 0, false));
                    }
                    if (rng.nextFloat() < 0.3F) parts.add(new Block(pu, pg + tall + 1, pn, Role.SLAB, 0, false));
                }
            }
            case HALF_BURIED -> {
                int count = 2 + rng.nextInt(3);
                for (int i = 0; i < count; i++) {
                    int pu = u + rng.nextInt(3) - 1;
                    int pn = n + rng.nextInt(3) - 1;
                    int pg = ground.top(pu, pn);
                    Role role = i == 0 ? Role.ACCENT : rng.nextBoolean() ? Role.STAIRS : Role.ALT;
                    parts.add(new Block(pu, i == 0 && rng.nextBoolean() ? pg + 1 : pg, pn, role, rng.nextInt(4), false));
                }
            }
            case FALLEN_ARCH -> {
                int span = 3 + rng.nextInt(2 + size);
                int tallA = 2 + rng.nextInt(2 + size);
                int tallB = 1 + rng.nextInt(2);
                for (int side = 0; side < 2; side++) {
                    int pu = u + su * side * (span + 1);
                    int pn = n + sn * side * (span + 1);
                    int pg = ground.top(pu, pn);
                    int tall = side == 0 ? tallA : tallB;
                    for (int h = 1; h <= tall; h++) {
                        parts.add(new Block(pu, pg + h, pn, h == 1 ? Role.ACCENT : Role.MAIN, 0, false));
                    }
                    // The springing of the arch, still on the taller post.
                    if (side == 0) {
                        parts.add(new Block(pu + su, pg + tall, pn + sn, Role.STAIRS,
                                alongU ? NEG_U : NEG_N, false));
                    }
                }
                // The voussoirs that fell between the posts.
                for (int i = 2; i <= span; i++) {
                    if (rng.nextFloat() < 0.35F) continue;
                    int pu = u + su * i + (alongU ? 0 : rng.nextInt(3) - 1);
                    int pn = n + sn * i + (alongU ? rng.nextInt(3) - 1 : 0);
                    parts.add(new Block(pu, ground.top(pu, pn) + 1, pn,
                            rng.nextBoolean() ? Role.STAIRS : Role.ALT, rng.nextInt(4), false));
                }
            }
            case RUBBLE_PILE -> {
                int count = 3 + rng.nextInt(4);
                for (int i = 0; i < count; i++) {
                    int pu = u + rng.nextInt(3) - 1;
                    int pn = n + rng.nextInt(3) - 1;
                    float r = rng.nextFloat();
                    Role role = r < 0.4F ? Role.RUBBLE : r < 0.6F ? Role.SLAB : r < 0.85F ? Role.FOUNDATION : Role.ALT;
                    parts.add(new Block(pu, ground.top(pu, pn) + 1, pn, role, 0, true));
                }
            }
        }
        // All or nothing: never leave half a ruin cut off by the reach or the gate.
        for (Block b : parts) {
            if (!inReach(b.u(), b.n()) || nearStructure(b.u(), b.n(), 1) || blocks.containsKey(key(b.u(), b.h(), b.n()))) {
                return false;
            }
        }
        for (Block b : parts) put(b.u(), b.h(), b.n(), b.role(), b.dir(), b.dark());
        return true;
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers

    private boolean inReach(int u, int n) {
        return Math.abs(u - cu) <= REACH && Math.abs(n) <= REACH;
    }

    /** Keeps the rift and the ring's own line clear. */
    private boolean reserved(int u, int h, int n) {
        return n == 0 && h >= 0 && u >= uMin && u <= uMax && !(u == uMin || u == uMax) && h <= ph + 4
                || n == 0 && h >= 0 && u >= 0 && u < pw;
    }

    private void put(int u, int h, int n, Role role, int dir) {
        put(u, h, n, role, dir, false);
    }

    private void put(int u, int h, int n, Role role, int dir, boolean dark) {
        if (!inReach(u, n) || reserved(u, h, n)) return;
        blocks.put(key(u, h, n), new Block(u, h, n, role, dir, dark));
        if (role.supports()) {
            columnTop.merge(col(u, n), h, Math::max);
        } else {
            columnTop.putIfAbsent(col(u, n), Integer.MIN_VALUE);   // occupied, but nothing to stand on
        }
    }

    private void fill(int u, int h, int n, boolean soil) {
        if (h < -1 - lift - 1) return;
        put(u, h, n, soil ? Role.FILL_SOIL : Role.FILL, 0);
    }

    /** Puts a loose piece on whatever is highest in that column: the plan's blocks or the land. */
    private void dropOn(int u, int n, Role role, int dir) {
        if (!inReach(u, n)) return;
        Integer planned = columnTop.get(col(u, n));
        int g = ground.top(u, n);
        int top = planned == null || planned == Integer.MIN_VALUE ? g : Math.max(planned, g);
        if (planned != null && planned == Integer.MIN_VALUE) return;
        int h = top + 1;
        if (blocks.containsKey(key(u, h, n)) || reserved(u, h, n)) return;
        put(u, h, n, role, dir, true);
    }

    private Role pick(double pa, Role a, double pb, Role b, Role c) {
        double r = rng.nextDouble();
        return r < pa ? a : r < pa + pb ? b : c;
    }

    /** Smooth-ish value noise in [0, 1), stable for a column. */
    private double noise(int u, int n) {
        double fu = u / 3.0;
        double fn = n / 3.0;
        int iu = (int) Math.floor(fu);
        int in = (int) Math.floor(fn);
        double tu = fu - iu;
        double tn = fn - in;
        double a = hash(iu, in), b = hash(iu + 1, in), c = hash(iu, in + 1), d = hash(iu + 1, in + 1);
        double top = a + (b - a) * tu;
        double bot = c + (d - c) * tu;
        return top + (bot - top) * tn;
    }

    private double hash(int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return (h >>> 11) / (double) (1L << 53);
    }

    private static long key(int u, int h, int n) {
        return ((long) (u & 0xFFFFF) << 40) | ((long) (h & 0xFFFFF) << 20) | (n & 0xFFFFF);
    }

    private static long col(int u, int n) {
        return ((long) (u & 0xFFFFF) << 20) | (n & 0xFFFFF);
    }
}
