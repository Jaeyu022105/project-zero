package com.projectzero.towers;

/**
 * Thornkeep's look (DESIGN-DOCUMENT.md §21c), written as plain Java with block states as strings so
 * {@code tools/towers/preview.py} can render the exact same blocks outside the game.
 *
 * <p>The shape: a battered dark-slate keep on a stepped talus, four stepped corner buttresses, pilasters,
 * a string course and corbel ledge at every floor line, a tuff band and arrow slits on each floor, a
 * machicolated crown with merlons, and two round stair towers (north and south) that run the full height
 * and end in slate cone roofs. Two old thornwood vines climb the east and west faces, throw tendrils and
 * hanging vines along the walls, break the parapet and spill into the crown arena.
 *
 * <p>The hidden core of every wall is {@code bound_deepslate} (unbreakable, looks like deepslate). Rift seal
 * is only used for the Floor Seals, so the cyan glass now means "sealed door" and nothing else.
 *
 * <p>Everything that the tower's gameplay reads stays where it was: floor heights, the interior radius, the
 * stairwell flights and landings, the Floor Seal and Raid Door cells, the entry doorways and the arena centre.
 * Coordinates are relative to the tower origin (centre of floor 1, at floor level).
 */
public final class ThornkeepShell {
    /** Receives one block. {@code soft} blocks never replace an unbreakable block (bound stone, rift seal). */
    public interface Sink {
        void put(int x, int y, int z, String state, boolean soft);
    }

    /** Called between a floor's shell and its doorways, where the floor's theme dresses the interior. */
    public interface FloorHook {
        void decorate(int floor, int floorY);
    }

    public static final String BOUND = "projectzero:bound_deepslate";
    public static final String SEAL = "projectzero:rift_seal";
    public static final String AIR = "minecraft:air";

    private static final String BRICKS = "minecraft:deepslate_bricks";
    private static final String CRACKED = "minecraft:cracked_deepslate_bricks";
    private static final String TILES = "minecraft:deepslate_tiles";
    private static final String COBBLED = "minecraft:cobbled_deepslate";
    private static final String POLISHED = "minecraft:polished_deepslate";
    private static final String CHISELED = "minecraft:chiseled_deepslate";
    private static final String TUFF_BRICKS = "minecraft:tuff_bricks";
    private static final String SLIT = "minecraft:polished_blackstone";
    private static final String MOSS = "minecraft:moss_block";
    private static final String ROOTED = "minecraft:rooted_dirt";
    private static final String THORN_WOOD = "projectzero:thornwood_wood";
    private static final String THORN_LOG = "projectzero:thornwood_log";
    private static final String THORNS = "projectzero:thornwood_thorns[age=3]";
    private static final String OLD_WOOD = "minecraft:dark_oak_wood";
    private static final String ROOTS = "minecraft:mangrove_roots";

    /** Stair towers: a 15-wide neck from the wall, then a round drum centred {@link #TURRET_C} out. */
    private static final double TURRET_C = 22.5;
    private static final double TURRET_R = 7.5;
    private static final int TURRET_NECK = 7;
    private static final double ROOF_R = 8.3;
    private static final int FRONT_Z = 30;

    private final int outerR;
    private final int innerR;
    private final int floorH;
    private final int floors;
    private final int doorHW;
    private final int doorH;
    private final int stairDepth;
    private final int clearH;
    private final long seed;
    private final double vinePhase;
    private int crownTop;
    private int turretTop;

    public ThornkeepShell(int outerR, int innerR, int floorH, int floors, int doorHalfWidth, int doorHeight,
                          int stairDepth, int clearHeight, long seed) {
        this.outerR = outerR;
        this.innerR = innerR;
        this.floorH = floorH;
        this.floors = floors;
        this.doorHW = doorHalfWidth;
        this.doorH = doorHeight;
        this.stairDepth = stairDepth;
        this.clearH = clearHeight;
        this.seed = seed;
        this.vinePhase = Math.floorMod(seed, 1024L) / 1024.0 * Math.PI * 2.0;
    }

    public static int entrySign(int floor) {
        return (floor % 2 == 1) ? 1 : -1;
    }

    /**
     * Places the whole tower. {@code openSky[f]} says whether floor {@code f} (1-based) has no roof;
     * floors above {@code highestClearedFloor} keep their Floor Seal shut.
     */
    public void build(Sink s, boolean[] openSky, int highestClearedFloor, FloorHook hook) {
        int lastY = (floors - 1) * floorH;
        crownTop = openSky[floors] ? lastY + 6 : lastY + floorH - 1;
        turretTop = crownTop + 8;

        foundation(s);
        buttresses(s);
        stairTowerBodies(s);
        for (int f = 1; f <= floors; f++) {
            int fy = (f - 1) * floorH;
            floorShell(s, f, fy, openSky[f]);
            hook.decorate(f, fy);
            if (f == 1) groundEntrance(s);
            if (f < floors) stairwell(s, fy, -entrySign(f), f > highestClearedFloor);
            if (f > 1) {
                int zs = entrySign(f);
                carveDoorway(s, fy, zs * (innerR + 1), zs, outerR - innerR + 1);
            }
        }
        hangingVines(s);
        for (int k = 0; k < 2; k++) vine(s, k);
        for (int side = -1; side <= 1; side += 2) turretRoof(s, side);
    }

    // ------------------------------------------------------------------ base

    private void foundation(Sink s) {
        int fr = outerR + 4;
        int box = FRONT_Z + 1;
        for (int x = -box; x <= box; x++) {
            for (int z = -box; z <= box; z++) {
                double d = Math.sqrt(x * x + z * z);
                boolean tower = turretSide(x, z, 1.0) != 0;
                if (d > fr && !tower) continue;
                for (int y = -12; y <= -1; y++) {
                    String st = (y == -1 && d <= outerR) ? BOUND
                            : (Math.floorMod(y + x + z, 5) == 0 ? COBBLED : BRICKS);
                    s.put(x, y, z, st, false);
                }
                // Stepped talus: the keep stands on a battered skirt four blocks wide.
                if (tower || d <= outerR || inEntrance(x, z)) continue;
                for (int y = 0; y <= 3; y++) {
                    double rb = fr - y;
                    if (d > rb) break;
                    String st = d > rb - 1.0 ? stairs("deepslate_brick", towardCentre(x, z), "bottom") : talusStone(x, y, z);
                    s.put(x, y, z, st, false);
                }
            }
        }
    }

    private String talusStone(int x, int y, int z) {
        int h = pct(x, y, z, 11);
        return h < 14 ? MOSS : h < 30 ? COBBLED : h < 42 ? CRACKED : BRICKS;
    }

    /** Four stepped buttresses on the diagonals, each stepping in twice before it meets the wall. */
    private void buttresses(Sink s) {
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            double ux = Math.cos(a);
            double uz = Math.sin(a);
            for (int x = -outerR - 7; x <= outerR + 7; x++) {
                for (int z = -outerR - 7; z <= outerR + 7; z++) {
                    double along = x * ux + z * uz;
                    double perp = -x * uz + z * ux;
                    if (Math.abs(perp) > 1.6 || along < outerR - 0.5) continue;
                    for (int y = 0; y <= 2 * floorH + 15; y++) {
                        double out = y <= 13 ? outerR + 5.5 : y <= 29 ? outerR + 3.5 : outerR + 2.0;
                        if (along > out) continue;
                        boolean stepTop = y == 13 || y == 29 || y == 2 * floorH + 15;
                        double next = y == 13 ? outerR + 3.5 : y == 29 ? outerR + 2.0 : outerR;
                        String st;
                        if (stepTop && along > next) {
                            st = "minecraft:deepslate_brick_slab[type=bottom]";
                        } else if (Math.abs(perp) > 1.1 && y % 4 == 0) {
                            st = POLISHED;
                        } else {
                            int h = pct(x, y, z, 23);
                            st = h < 10 ? CRACKED : h < 16 && y < 12 ? MOSS : BRICKS;
                        }
                        s.put(x, y, z, st, false);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ stair towers

    /** Which stair tower (north -1, south +1, none 0) covers column {@code x,z}, grown by {@code grow}. */
    private int turretSide(double x, double z, double grow) {
        for (int side = -1; side <= 1; side += 2) {
            double d = side * z;
            if (d < innerR + 1 - grow) continue;
            if (Math.abs(x) <= TURRET_NECK + grow && d <= TURRET_C) return side;
            double rr = TURRET_R + grow;
            if (x * x + (d - TURRET_C) * (d - TURRET_C) <= rr * rr) return side;
        }
        return 0;
    }

    private boolean inTurret(int x, int z) {
        return turretSide(x, z, 0) != 0;
    }

    /** Both stair towers, solid from the ground to above the crown; each floor's stairwell is carved later. */
    private void stairTowerBodies(Sink s) {
        for (int side = -1; side <= 1; side += 2) {
            for (int x = -TURRET_NECK - 2; x <= TURRET_NECK + 2; x++) {
                for (int d = innerR; d <= FRONT_Z + 2; d++) {
                    int z = side * d;
                    if (turretSide(x, z, 0) != side) continue;
                    boolean skin = exposed(x, z);
                    for (int y = 0; y <= turretTop; y++) {
                        s.put(x, y, z, skin ? turretSkin(x, y, z, d) : BOUND, false);
                    }
                }
            }
            // Corbelled parapet ring under the cone roof.
            for (int x = -TURRET_NECK - 3; x <= TURRET_NECK + 3; x++) {
                for (int d = innerR; d <= FRONT_Z + 3; d++) {
                    int z = side * d;
                    if (inTurret(x, z) || turretSide(x, z, 1.0) != side) continue;
                    if (x * x + z * z <= (outerR + 0.5) * (outerR + 0.5)) continue;
                    String face = facingTo(x, z, 0, side * TURRET_C);
                    s.put(x, turretTop - 3, z, stairs("deepslate_brick", face, "top"), false);
                    s.put(x, turretTop - 2, z, BRICKS, false);
                    s.put(x, turretTop - 1, z, BRICKS, false);
                    s.put(x, turretTop, z, POLISHED, false);
                }
            }
        }
    }

    /** True if a stair-tower column has open air beside it (not the keep, not the same tower). */
    private boolean exposed(int x, int z) {
        int[][] n = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : n) {
            int nx = x + o[0];
            int nz = z + o[1];
            if (inTurret(nx, nz)) continue;
            if (nx * nx + nz * nz <= outerR * outerR) continue;
            return true;
        }
        return false;
    }

    private String turretSkin(int x, int y, int z, int d) {
        int ly = Math.floorMod(y, floorH);
        if (ly == 0) return POLISHED;
        if (ly == 11) return TUFF_BRICKS;
        boolean tip = x == 0 && d >= FRONT_Z - 1;
        boolean flank = Math.abs(x) == TURRET_NECK && d == (int) TURRET_C;
        if ((tip || flank) && y > 4 && y < crownTop) {
            int sy = tip ? 4 : 6;
            if (ly == sy) return POLISHED;
            if (ly > sy && ly < sy + 4) return SLIT;
            if (ly == sy + 4) return CHISELED;
        }
        return weathered(x, y, z, 1 + y / floorH);
    }

    /** One floor's stairwell, exactly where the old one was: switchback flights inside the stair tower. */
    private void stairwell(Sink s, int fy, int zSign, boolean sealed) {
        int dStart = innerR + 1;
        int dEnd = innerR + stairDepth;
        int yBottom = fy - 1;
        int yTop = fy + floorH + doorH + 2;
        String trim = POLISHED;

        for (int x = -5; x <= 5; x++) {
            for (int d = dStart; d <= dEnd - 1; d++) {
                int wz = zSign * d;
                boolean lining = Math.abs(x) == 5 || d == dEnd - 1;
                for (int y = yBottom; y <= yTop; y++) {
                    s.put(x, y, wz, (y == yBottom || y == yTop || lining) ? BOUND : AIR, false);
                }
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int d = dStart; d <= dStart + 4; d++) s.put(x, fy, zSign * d, trim, false);
        }
        String west = stairs("deepslate_brick", "west", "bottom");
        int flight1 = floorH / 2;
        for (int st = 1; st <= flight1; st++) {
            int sx = 4 - st;
            for (int d = dEnd - 3; d <= dEnd - 2; d++) {
                int wz = zSign * d;
                s.put(sx, fy + st, wz, west, false);
                for (int fill = fy; fill < fy + st; fill++) s.put(sx, fill, wz, BRICKS, false);
            }
        }
        int midY = fy + flight1;
        for (int x = -4; x <= -3; x++) {
            for (int d = dStart + 1; d <= dEnd - 2; d++) s.put(x, midY, zSign * d, trim, false);
        }
        s.put(-4, midY + 4, zSign * (dStart + 2), "minecraft:lantern[hanging=false]", false);
        String east = stairs("deepslate_brick", "east", "bottom");
        int flight2 = floorH - flight1;
        for (int st = 1; st <= flight2; st++) {
            int sx = Math.min(4, -3 + st);
            for (int d = dStart + 2; d <= dStart + 3; d++) {
                s.put(sx, midY + st, zSign * d, st == flight2 ? trim : east, false);
            }
        }
        int topY = fy + floorH;
        for (int x = -2; x <= 4; x++) {
            for (int d = dStart; d <= dStart + 3; d++) {
                s.put(x, topY, zSign * d, trim, false);
                for (int dy = 1; dy <= doorH; dy++) s.put(x, topY + dy, zSign * d, AIR, false);
            }
        }
        s.put(0, topY + 5, zSign * (dStart + 1), "minecraft:lantern[hanging=false]", false);

        carveDoorway(s, fy, zSign * dStart, zSign, outerR - innerR + 1);
        if (sealed) {
            for (int dx = -doorHW; dx <= doorHW; dx++) {
                for (int dy = 1; dy <= doorH; dy++) s.put(dx, fy + dy, zSign * dStart, SEAL, false);
            }
        }
    }

    /** A framed 5x7 passage through the keep wall (same cells as before the restyle). */
    private void carveDoorway(Sink s, int fy, int startZ, int zSign, int depth) {
        for (int step = -1; step <= depth; step++) {
            int wz = startZ + zSign * step;
            for (int dx = -doorHW - 1; dx <= doorHW + 1; dx++) {
                s.put(dx, fy, wz, POLISHED, false);
                for (int dy = 1; dy <= doorH + 1; dy++) {
                    boolean frame = Math.abs(dx) == doorHW + 1 || dy == doorH + 1;
                    s.put(dx, fy + dy, wz, frame ? POLISHED : AIR, false);
                }
            }
        }
    }

    // ------------------------------------------------------------------ keep walls

    private void floorShell(Sink s, int f, int fy, boolean open) {
        int top = open ? fy + 6 : fy + floorH - 1;
        int r1 = outerR + 1;
        for (int x = -r1; x <= r1; x++) {
            for (int z = -r1; z <= r1; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > outerR + 1.1) continue;
                boolean tower = inTurret(x, z);
                if (d <= outerR) {
                    if (f > 1) s.put(x, fy - 1, z, BOUND, false);
                    boolean skinCell = d > outerR - 0.5 && !tower;
                    s.put(x, fy, z, d <= innerR ? TILES : skinCell && f > 1 ? POLISHED : TILES, false);
                    if (d > innerR) {
                        for (int y = fy + 1; y <= top; y++) {
                            String st;
                            if (d <= innerR + 1.2) {
                                st = innerFace(x, y, z, fy, top);
                            } else if (!skinCell) {
                                st = BOUND;
                            } else {
                                st = keepSkin(x, y, z, f, fy, open);
                            }
                            s.put(x, y, z, st, false);
                        }
                        if (open && !tower && d > outerR - 1.0) crownParapet(s, x, z, top, false);
                    } else {
                        int airTop = open ? fy + floorH + 10 : fy + clearH;
                        for (int y = fy + 1; y <= airTop; y++) s.put(x, y, z, AIR, false);
                        if (!open) s.put(x, fy + floorH - 1, z, BOUND, false);
                    }
                } else if (!tower) {
                    ledgeRing(s, x, z, f, fy, top, open);
                }
            }
        }
    }

    private String innerFace(int x, int y, int z, int fy, int top) {
        if (y == fy + 1 || y == top) return POLISHED;
        int h = Math.floorMod(hash(x, y, z, seed), 10);
        return h < 2 ? COBBLED : (h < 5 ? TILES : BRICKS);
    }

    private String keepSkin(int x, int y, int z, int f, int fy, boolean open) {
        int ly = y - fy;
        if (ly == 11) return TUFF_BRICKS;
        if (!open && ly >= 5 && ly <= 9 && isSlit(f, x, z)) {
            return ly == 5 ? POLISHED : ly == 9 ? CHISELED : SLIT;
        }
        return weathered(x, y, z, f);
    }

    private String weathered(int x, int y, int z, int f) {
        int h = pct(x, y, z, 5);
        int moss = Math.max(2, 15 - f * 3);
        if (h < moss) return MOSS;
        if (h < moss + 8 + f * 2) return CRACKED;
        if (h < moss + 23 + f * 2) return TILES;
        if (h < moss + 29 + f * 2) return COBBLED;
        return BRICKS;
    }

    private boolean isSlit(int f, int x, int z) {
        double a = Math.atan2(z, x);
        for (int i = 0; i < 10; i++) {
            double sa = i * Math.PI * 2 / 10 + f * 0.21;
            if (Math.abs(angleDiff(a, sa)) * outerR > 0.5) continue;
            if (nearButtress(sa, 0.14) || nearPilaster(sa, 0.08)) return false;
            double cx = Math.cos(sa) * (outerR + 1);
            double cz = Math.sin(sa) * (outerR + 1);
            return turretSide(cx, cz, 1.5) == 0;
        }
        return false;
    }

    private static boolean nearButtress(double a, double tol) {
        for (int k = 0; k < 4; k++) {
            if (Math.abs(angleDiff(a, Math.PI / 4 + k * Math.PI / 2)) < tol) return true;
        }
        return false;
    }

    private static boolean nearPilaster(double a, double tol) {
        for (int k = 0; k < 8; k++) {
            if (Math.abs(angleDiff(a, Math.PI / 8 + k * Math.PI / 4)) < tol) return true;
        }
        return false;
    }

    private boolean isPilaster(int x, int z) {
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 8 + k * Math.PI / 4;
            double along = x * Math.cos(a) + z * Math.sin(a);
            double perp = -x * Math.sin(a) + z * Math.cos(a);
            if (along > 0 && Math.abs(perp) <= 0.75) return true;
        }
        return false;
    }

    /** The ring just outside the wall: pilasters, the corbel ledge at each floor line, and the crown overhang. */
    private void ledgeRing(Sink s, int x, int z, int f, int fy, int top, boolean open) {
        boolean pil = isPilaster(x, z);
        String corbel = stairs("deepslate_brick", towardCentre(x, z), "top");
        int lastSolid = open ? fy + 3 : top;
        if (pil) {
            for (int y = Math.max(fy, 1); y <= lastSolid; y++) {
                s.put(x, y, z, Math.floorMod(y, floorH) == 0 ? POLISHED : BRICKS, false);
            }
        } else if (f > 1) {
            s.put(x, fy, z, corbel, false);
        }
        if (open) {
            s.put(x, fy + 4, z, corbel, false);
            crownParapet(s, x, z, top, true);
        }
    }

    /** Machicolated crown: an overhanging parapet two blocks thick with merlons, broken where the vines crest. */
    private void crownParapet(Sink s, int x, int z, int top, boolean outerRing) {
        double a = Math.atan2(z, x);
        boolean broken = false;
        for (int k = 0; k < 2; k++) {
            if (Math.abs(angleDiff(a, vineAngle(k, top))) < 0.24) broken = true;
        }
        if (broken) {
            if (outerRing && pct(x, top, z, 31) < 55) s.put(x, top - 1, z, COBBLED, false);
            return;
        }
        if (outerRing) {
            s.put(x, top - 1, z, BRICKS, false);
            s.put(x, top, z, BRICKS, false);
        }
        s.put(x, top + 1, z, outerRing ? BRICKS : POLISHED, false);
        int seg = (int) Math.floor((a + Math.PI) * outerR / 2.0);
        if (seg % 2 == 0) {
            s.put(x, top + 2, z, weathered(x, top + 2, z, floors), false);
            s.put(x, top + 3, z, "minecraft:deepslate_brick_slab[type=bottom]", false);
        }
    }

    // ------------------------------------------------------------------ ground entrance

    private void groundEntrance(Sink s) {
        int hw = doorHW;
        for (int z = innerR; z <= FRONT_Z + 1; z++) {
            for (int dx = -hw - 1; dx <= hw + 1; dx++) {
                s.put(dx, 0, z, POLISHED, false);
                for (int dy = 1; dy <= doorH + 1; dy++) {
                    boolean frame = Math.abs(dx) == hw + 1 || dy == doorH + 1 || (dy == doorH && Math.abs(dx) == hw);
                    if (!frame) s.put(dx, dy, z, AIR, false);
                    else if (z <= FRONT_Z) s.put(dx, dy, z, POLISHED, false);
                }
            }
        }
        // Gate arch standing proud of the stair tower: pointed with stair blocks, keystone, lanterns on posts.
        for (int z = FRONT_Z - 1; z <= FRONT_Z + 1; z++) {
            for (int dx = -hw - 2; dx <= hw + 2; dx++) {
                for (int dy = 0; dy <= doorH + 3; dy++) {
                    boolean side = Math.abs(dx) >= hw + 1;
                    boolean head = dy >= doorH + 1;
                    if (!side && !head) {
                        if (dy == doorH && Math.abs(dx) == hw) {
                            s.put(dx, dy, z, stairs("deepslate_brick", dx < 0 ? "west" : "east", "top"), false);
                        } else if (dy >= 1) {
                            s.put(dx, dy, z, AIR, false);
                        }
                        continue;
                    }
                    String st = (dy == doorH + 2 && dx == 0) ? CHISELED : (dy == 0 ? POLISHED : BRICKS);
                    if (dy == doorH + 3) st = Math.abs(dx) <= hw ? "minecraft:deepslate_brick_slab[type=bottom]" : null;
                    if (st != null) s.put(dx, dy, z, st, false);
                }
            }
        }
        for (int z = FRONT_Z + 2; z <= FRONT_Z + 4; z++) {
            for (int dx = -hw - 1; dx <= hw + 1; dx++) {
                s.put(dx, 0, z, POLISHED, false);
                s.put(dx, -1, z, BRICKS, false);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            int px = sx * (hw + 3);
            s.put(px, 0, FRONT_Z + 3, POLISHED, false);
            s.put(px, 1, FRONT_Z + 3, "minecraft:deepslate_brick_wall", false);
            s.put(px, 2, FRONT_Z + 3, "minecraft:deepslate_brick_wall", false);
            s.put(px, 3, FRONT_Z + 3, "minecraft:lantern[hanging=false]", false);
        }
    }

    // ------------------------------------------------------------------ vines and roofs

    /** Angle (radians, from +x toward +z) of vine {@code k}'s trunk at height {@code y}. */
    private double vineAngle(int k, double y) {
        double base = k == 0 ? 0.0 : Math.PI;
        return base + 0.5 * Math.sin(y * 0.075 + k * 2.1 + vinePhase);
    }

    private void vine(Sink s, int k) {
        int crest = crownTop + 3;
        for (int y = -1; y <= crest; y++) {
            double a = vineAngle(k, y);
            double rt = y <= crownTop - 4 ? outerR + 1.9 : Math.max(outerR - 1.5, outerR + 1.9 - (y - (crownTop - 4)) * 0.6);
            double rad = Math.max(1.0, 2.5 - 1.4 * y / crownTop) + (y < 3 ? (3 - y) * 0.6 : 0);
            trunkDisc(s, rt * Math.cos(a), y, rt * Math.sin(a), rad);

            // Short thorn spurs, few and small, pointing away from the wall.
            if (y >= 4 && y <= crownTop - 6 && Math.floorMod(y + k * 4, 9) == 4) {
                double sa = a + (Math.floorMod(y, 2) == 0 ? 0.06 : -0.06);
                double r0 = rt + rad + 0.4;
                s.put(round(r0 * Math.cos(sa)), y, round(r0 * Math.sin(sa)), THORN_LOG, true);
                s.put(round((r0 + 1) * Math.cos(sa)), y + 1, round((r0 + 1) * Math.sin(sa)), THORNS, true);
            }
            // Tendrils that run along the wall and end in a thorn.
            if (y >= 8 && y < crownTop - 8 && Math.floorMod(y - 8, 11) == 0) tendril(s, k, y, a);
            // Inside each roofed floor the vine has pushed a root through the wall.
            int ly = Math.floorMod(y, floorH);
            int f = 1 + y / floorH;
            if (ly == 7 && f < floors) breach(s, a, y);
        }
        // The vine's head lies over the broken parapet, a thorn crest on the wall walk.
        double a = vineAngle(k, crest);
        s.put(round((outerR - 2.5) * Math.cos(a)), crownTop + 1, round((outerR - 2.5) * Math.sin(a)), THORNS, true);
    }

    private void trunkDisc(Sink s, double px, int y, double pz, double rad) {
        int rr = (int) Math.ceil(rad) + 1;
        int bx = (int) Math.round(px);
        int bz = (int) Math.round(pz);
        for (int x = bx - rr; x <= bx + rr; x++) {
            for (int z = bz - rr; z <= bz + rr; z++) {
                double dx = x - px;
                double dz = z - pz;
                if (dx * dx + dz * dz > rad * rad) continue;
                if (inTurret(x, z)) continue;
                s.put(x, y, z, bark(x, y, z), true);
            }
        }
    }

    private String bark(int x, int y, int z) {
        int h = pct(x, y, z, 41);
        return h < 22 ? THORN_WOOD : h < 66 ? OLD_WOOD : h < 86 ? MOSS : ROOTS;
    }

    private void tendril(Sink s, int k, int y0, double a0) {
        int dir = Math.floorMod(y0 / 11 + k, 2) == 0 ? 1 : -1;
        double len = 0.30 + 0.15 * pct(k, y0, 0, 53) / 100.0;
        double r = outerR + 0.9;
        int steps = (int) Math.ceil(len * r / 0.7);
        int lastX = 0;
        int lastY = y0;
        int lastZ = 0;
        for (int i = 0; i <= steps; i++) {
            double a = a0 + dir * (0.12 + i * 0.7 / r);
            int x = round(r * Math.cos(a));
            int z = round(r * Math.sin(a));
            int y = y0 + (int) (i * 0.3);
            if (inTurret(x, z)) break;
            s.put(x, y, z, pct(x, y, z, 61) < 45 ? THORN_WOOD : OLD_WOOD, true);
            if (i % 3 == 1) {
                int len2 = 2 + pct(x, y, z, 67) % 4;
                for (int j = 1; j <= len2; j++) s.put(x, y - j, z, vineBlock(x, z), true);
            }
            lastX = x;
            lastY = y;
            lastZ = z;
        }
        double out = Math.sqrt(lastX * lastX + lastZ * lastZ);
        if (out > 0) {
            s.put(round(lastX * (out + 1) / out), lastY, round(lastZ * (out + 1) / out), THORNS, true);
        }
    }

    private void breach(Sink s, double a, int y0) {
        for (int i = 0; i <= 4; i++) {
            double r = innerR + 0.5 - i;
            int x = round(r * Math.cos(a));
            int z = round(r * Math.sin(a));
            int y = y0 - i / 2;
            s.put(x, y, z, i == 4 ? THORNS : (i % 2 == 0 ? THORN_WOOD : OLD_WOOD), true);
            if (i < 3) s.put(x, y - 1, z, MOSS, true);
        }
    }

    /** Vines hanging from the corbel ledge of every upper floor. */
    private void hangingVines(Sink s) {
        double r = outerR + 0.6;
        for (int f = 2; f <= floors; f++) {
            int y0 = (f - 1) * floorH - 1;
            for (int i = 0; i < 52; i++) {
                double a = i * Math.PI * 2 / 52 + f * 0.05;
                int x = round(r * Math.cos(a));
                int z = round(r * Math.sin(a));
                double d = Math.sqrt(x * x + z * z);
                if (d <= outerR || d > outerR + 1.1) continue;
                if (pct(x, y0, z, 71) >= 32) continue;
                if (inTurret(x, z) || turretSide(x, z, 1.0) != 0 || isPilaster(x, z) || nearButtress(a, 0.12)) continue;
                int len = 2 + pct(x, y0, z, 73) % 6;
                for (int j = 0; j < len; j++) s.put(x, y0 - j, z, vineBlock(x, z), true);
            }
        }
    }

    private String vineBlock(int x, int z) {
        return "minecraft:vine[" + towardCentre(x, z) + "=true]";
    }

    /** A slate cone roof with a lightning-rod finial on top of a stair tower. */
    private void turretRoof(Sink s, int side) {
        double cz = side * TURRET_C;
        int y = turretTop + 1;
        for (double rr = ROOF_R; rr >= 0.8; rr -= 0.72, y++) {
            int ri = (int) Math.ceil(rr);
            for (int x = -ri; x <= ri; x++) {
                for (int z = (int) Math.floor(cz - ri); z <= (int) Math.ceil(cz + ri); z++) {
                    double dc = Math.sqrt(x * x + (z - cz) * (z - cz));
                    if (dc > rr) continue;
                    String st = dc > rr - 1.0 ? stairs("deepslate_tile", facingTo(x, z, 0, cz), "bottom") : TILES;
                    s.put(x, y, z, st, false);
                }
            }
        }
        int tz = (int) Math.round(cz);
        s.put(0, y, tz, "minecraft:deepslate_tile_wall", false);
        s.put(0, y + 1, tz, "minecraft:deepslate_tile_wall", false);
        s.put(0, y + 2, tz, "minecraft:lightning_rod[facing=up]", false);
    }

    // ------------------------------------------------------------------ crown arena floor

    /**
     * Floor of the open crown (Briarhold's arena), relative to the floor's centre: slate tiles worn into moss,
     * five meandering roots from a rooted seed dais, shroomlight buds at the root tips.
     */
    public static void crownFloor(Sink s, int r, long seed) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int d2 = x * x + z * z;
                if (d2 > r * r) continue;
                double d = Math.sqrt(d2);
                String st;
                if (d <= 2.2) {
                    st = MOSS;
                } else if (d <= 4.4) {
                    st = d > 3.5 && Math.floorMod(hash(x, 0, z, seed), 3) == 0 ? OLD_WOOD : ROOTED;
                } else {
                    double patch = Math.sin(x * 0.37 + seed % 7) * Math.cos(z * 0.33 - seed % 5)
                            + 0.5 * Math.sin((x + z) * 0.21);
                    int h = Math.floorMod(hash(x, 0, z, seed), 100);
                    if (patch > 0.75) st = h < 70 ? MOSS : ROOTED;
                    else if (patch > 0.45) st = h < 40 ? MOSS : "minecraft:cracked_deepslate_tiles";
                    else st = h < 14 ? "minecraft:cracked_deepslate_tiles" : h < 20 ? COBBLED : TILES;
                }
                s.put(x, 0, z, st, false);
            }
        }
        double phase = Math.floorMod(seed, 360L) * Math.PI / 180.0;
        for (int k = 0; k < 5; k++) {
            double a = phase + k * Math.PI * 2 / 5;
            double t = 3.5;
            int tipX = 0;
            int tipZ = 0;
            for (; t <= r - 1.5; t += 0.5) {
                a += 0.06 * Math.sin(t * 0.45 + k * 1.7);
                double w = 1.6 - t / r * 0.9;
                double px = t * Math.cos(a);
                double pz = t * Math.sin(a);
                int wi = (int) Math.ceil(w);
                for (int x = (int) Math.round(px) - wi; x <= (int) Math.round(px) + wi; x++) {
                    for (int z = (int) Math.round(pz) - wi; z <= (int) Math.round(pz) + wi; z++) {
                        double dx = x - px;
                        double dz = z - pz;
                        if (dx * dx + dz * dz > w * w) continue;
                        int h = Math.floorMod(hash(x, 1, z, seed), 100);
                        String root = t < 9 ? (h < 25 ? THORN_WOOD : h < 75 ? OLD_WOOD : ROOTS) : t < 14 ? ROOTED : MOSS;
                        s.put(x, 0, z, root, false);
                    }
                }
                tipX = (int) Math.round(px);
                tipZ = (int) Math.round(pz);
            }
            s.put(tipX, 0, tipZ, "minecraft:shroomlight", false);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String stairs(String mat, String facing, String half) {
        return "minecraft:" + mat + "_stairs[facing=" + facing + ",half=" + half + ",shape=straight]";
    }

    /** Horizontal facing from {@code x,z} toward the tower's centre (stairs face their high side this way). */
    private static String towardCentre(int x, int z) {
        return facingTo(x, z, 0, 0);
    }

    private static String facingTo(int x, int z, double tx, double tz) {
        double vx = tx - x;
        double vz = tz - z;
        if (Math.abs(vx) >= Math.abs(vz)) return vx > 0 ? "east" : "west";
        return vz > 0 ? "south" : "north";
    }

    private boolean inEntrance(int x, int z) {
        return z > 0 && Math.abs(x) <= doorHW + 2;
    }

    private static double angleDiff(double a, double b) {
        return Math.IEEEremainder(a - b, Math.PI * 2);
    }

    private static int round(double v) {
        return (int) Math.round(v);
    }

    private int pct(int x, int y, int z, int salt) {
        return Math.floorMod(hash(x, y, z, seed ^ (salt * 0x9E3779B97F4A7C15L)), 100);
    }

    static int hash(int x, int y, int z, long seed) {
        long h = seed ^ (x * 341873128712L) ^ (z * 132897987541L) ^ (y * 42317861L);
        h ^= (h >>> 27);
        h *= 0x3C79AC492BA7B653L;
        h ^= (h >>> 33);
        return (int) h;
    }
}
