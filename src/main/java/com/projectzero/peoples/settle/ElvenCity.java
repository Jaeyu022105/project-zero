package com.projectzero.peoples.settle;

import com.projectzero.peoples.settle.Blueprint.Mode;
import com.projectzero.worldgen.WorldTreeShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Aelunthir, the elves' city in the living World Tree (DESIGN-DOCUMENT.md §52): three decks round the trunk with a hall
 * hollowed into the wood behind each, a wide ring walkway standing on twelve arches out among the roots, six bridges
 * between them (three carry water), and round houses in young trees outside the ring. The Awakening Stone stands
 * between two roots at the foot.
 */
public final class ElvenCity extends ElvenBuild {
    /** Height of the lowest deck over the foot of the tree, at least and at most. */
    public static final int LOWEST = 22, HIGHEST = 34;
    public static final int FLOOR_GAP = 20;
    static final double DECK = 32, RING_IN = 61, RING_OUT = 67, PAD = 84, ARENA = 89;
    private static final double STAIR_IN = 24.5, STAIR_OUT = 28;

    private final double cx, cz;
    private final int by, l1, l2, l3;
    private final boolean ring;
    /** The widest gap between the roots: the way up, and the Awakening Stone in front of it. */
    private final double foot;
    private BlockPos tea, square, arena;
    private final List<BlockPos> beds = new ArrayList<>(), stones = new ArrayList<>();

    public ElvenCity(BlockPos base, long seed, int deck, boolean ring, String town) {
        super(seed ^ 0x5E1F, town);
        this.cx = base.getX() + 0.5;
        this.cz = base.getZ() + 0.5;
        this.by = base.getY();
        this.l1 = deck;
        this.l2 = deck + FLOOR_GAP;
        this.l3 = deck + FLOOR_GAP * 2;
        this.ring = ring;
        this.foot = gap(WorldTreeShape.build(cx, by, cz, seed, false));
        draw();
    }

    public Blueprint blueprint() { return bp; }

    /** Where the Awakening Stone stands (x and z; it takes its height from the ground). */
    public BlockPos stone() { return at(foot, 47, by); }

    public BlockPos arena() { return arena; }

    private BlockPos at(double angle, double r, int y) {
        return new BlockPos(Mth.floor(cx + Math.cos(angle) * r), y, Mth.floor(cz + Math.sin(angle) * r));
    }

    private double gap(WorldTreeShape.Tree tree) {
        double best = 0, bestD = -1;
        for (int i = 0; i < 72; i++) {
            double a = i * Math.PI / 36, d = 9;
            for (WorldTreeShape.Seg s : tree.wood()) {
                if (s.part() != WorldTreeShape.Part.ROOT || s.by() < by - 6) continue;
                double x = s.bx() - cx, z = s.bz() - cz;
                if (Math.hypot(x, z) > 22) d = Math.min(d, Math.abs(diff(Math.atan2(z, x), a)));
            }
            if (d > bestD) {
                bestD = d;
                best = a;
            }
        }
        return best;
    }

    private void draw() {
        ground();
        for (int y : new int[]{l1, l2, l3}) {
            trunkDeck(y);
            furnish(y);
        }
        // ways up: from the ground round to the first deck, then a third of the way round for each deck above
        windingStair(cx, cz, l1, STAIR_IN, STAIR_OUT, foot - (l1 + 1 - by) / 10.5, l1 - by + 14, 0.4);
        windingStair(cx, cz, l2, STAIR_IN, STAIR_OUT, foot + 0.1, FLOOR_GAP, 0.4);
        windingStair(cx, cz, l3, STAIR_IN, STAIR_OUT, foot + 2.9, FLOOR_GAP, 0.4);
        double door = foot + 0.6;
        Room low = hall(l1, door), mid = hall(l2, foot + 5.6), high = hall(l3, foot + 1);
        hearthHall(low, door);
        craftHall(mid, foot + 5.6);
        if (ring) outerRing();
        else arena = at(foot + Math.PI, 27, l2 + 1);
        elderHall(high, foot + 1);
        people();
    }

    // ------------------------------------------------------------------ the trunk

    private void trunkDeck(int y) {
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8 + 0.2, c = Math.cos(a), s = Math.sin(a);
            beam(cx + c * 15, y - 12, cz + s * 15, cx + c * 30.5, y - 0.6, cz + s * 30.5, 1.3, 0.8, POST, Mode.SOFT);
        }
        ring(cx, cz, 12, DECK, (x, z, r, a) -> {
            bp.put(x, y, z, r > DECK - 1.2 ? trim : r > 29.4 && r < 30.4 || r > 22 && r < 23 ? DIORITE : PLANK, Mode.ROUND_TREE);
            if (r > DECK - 2) bp.put(x, y - 1, z, trim, Mode.SOFT);
            if (r > 20.5) for (int k = 1; k <= 4; k++) bp.put(x, y + k, z, st(Blocks.AIR), Mode.CLEAR_TREE);
            if (r <= DECK - 1) return;
            for (int k = 0; k < 6; k++) if (ring && y == l1 && Math.abs(diff(a, bridgeAngle(k))) * r < (k % 2 == 0 ? 3.0 : 2.0)) return;
            bp.put(x, y + 1, z, fence);
        });
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI / 12 + 0.13;
            BlockPos p = at(a, DECK - 0.5, y + 1);
            boolean open = false;
            for (int b = 0; b < 6; b++) open |= ring && y == l1 && Math.abs(diff(a, bridgeAngle(b))) * DECK < 4;
            if (open) continue;
            if (k % 2 == 0) {
                bp.put(p.getX(), p.getY(), p.getZ(), fence);
                bp.put(p.getX(), p.getY() + 1, p.getZ(), LANTERN);
            } else {
                BlockPos q = at(a, DECK - 2.5, y + 1);
                bp.put(q.getX(), q.getY(), q.getZ(), MOSS);
                bp.put(q.getX(), q.getY() + 1, q.getZ(), k % 4 == 1 ? st(Blocks.FLOWERING_AZALEA) : flower());
            }
        }
    }

    /**
     * What people sit at and walk past on a deck: benches facing out, tables, little trees in moss, and lights along the
     * trunk. The stair keeps its own lane, so everything stands outside it or close to the bark.
     */
    private void furnish(int y) {
        int f = y + 1;
        for (int k = 0; k < 12; k++) {
            double a = foot + (k + 0.5) * Math.PI / 6 + (y - l1) * 0.03;
            BlockPos lamp = at(a, 22.4, f);
            bp.put(lamp.getX(), f, lamp.getZ(), fence, Mode.SOFT);
            bp.put(lamp.getX(), f + 1, lamp.getZ(), fence, Mode.SOFT);
            bp.put(lamp.getX(), f + 2, lamp.getZ(), LANTERN, Mode.SOFT);
            // lanterns under the boards light the deck below, or the land
            BlockPos hang = at(a + 0.26, 29, y - 2);
            bp.put(hang.getX(), y - 1, hang.getZ(), st(Blocks.CHAIN), Mode.SOFT);
            bp.put(hang.getX(), y - 2, hang.getZ(), HANG, Mode.SOFT);
        }
        for (int k = 0; k < 8; k++) {
            double a = foot + (k + 0.5) * Math.PI / 4 + 0.1;
            boolean way = false;
            for (int b = 0; b < 6; b++) way |= ring && y == l1 && Math.abs(diff(a, bridgeAngle(b))) * 29 < 5;
            if (way) continue;
            BlockPos p = at(a, 29.6, f);
            Direction in = facing(a + Math.PI), side = in.getClockWise();
            if (k % 3 == 0) {
                // a tree no taller than two people, in a round of moss
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                    bp.put(p.getX() + i, y, p.getZ() + j, MOSS);
                    if (i != 0 || j != 0) bp.put(p.getX() + i, f, p.getZ() + j, (i + j & 1) == 0 ? flower() : st(Blocks.MOSS_CARPET), Mode.SOFT);
                }
                for (int h = 0; h < 4; h++) bp.put(p.getX(), f + h, p.getZ(), st(Blocks.CHERRY_LOG));
                leafCloud(p.getX() + 0.5, f + 4.6, p.getZ() + 0.5, 2.3);
            } else if (k % 3 == 1) {
                for (int i = -1; i <= 1; i++) {
                    BlockPos q = p.relative(side, i);
                    bp.put(q.getX(), f, q.getZ(), stair(Blocks.BIRCH_STAIRS, in.getOpposite(), false), Mode.SOFT);
                }
                for (int i = -2; i <= 2; i += 4) {
                    BlockPos q = p.relative(side, i);
                    bp.put(q.getX(), f, q.getZ(), st(Blocks.CALCITE), Mode.SOFT);
                    bp.put(q.getX(), f + 1, q.getZ(), st(Blocks.POTTED_FERN), Mode.SOFT);
                }
            } else {
                bp.put(p.getX(), f, p.getZ(), fence, Mode.SOFT);
                bp.put(p.getX(), f + 1, p.getZ(), st(Blocks.GREEN_CARPET), Mode.SOFT);
                for (int i = -1; i <= 1; i += 2) {
                    BlockPos q = p.relative(side, i);
                    bp.put(q.getX(), f, q.getZ(), stair(Blocks.BIRCH_STAIRS, i < 0 ? side.getOpposite() : side, false), Mode.SOFT);
                }
            }
        }
    }

    private double bridgeAngle(int k) { return foot + Math.PI / 6 + k * Math.PI / 3; }

    /** A round hall hollowed out of the trunk, with a passage to the deck. */
    private Room hall(int y, double door) {
        int f = y + 1;
        Room room = new Room(cx, cz, f, 10);
        ring(cx, cz, -1, 11.2, (x, z, r, a) -> {
            boolean wall = r > 10;
            bp.put(x, y, z, wall ? POST : r > 8.6 || r < 2.2 ? DIORITE : PLANK);
            int top = wall ? 7 : (int) Math.round(6.4 + 1.8 * (1 - r / 10));
            for (int k = 0; k <= top; k++) {
                if (wall) bp.put(x, f + k, z, k == 0 || k == 5 ? trim : Math.floorMod((int) Math.round(a * 16 / Math.PI), 4) == 0 ? POST : PLANK);
                else bp.air(x, f + k, z);
            }
            bp.put(x, f + top + 1, z, POST);
            if (!wall) room.open(x, z);
        });
        room.done();
        double ux = Math.cos(door), uz = Math.sin(door);
        for (int x = Mth.floor(cx - 26); x <= cx + 26; x++) for (int z = Mth.floor(cz - 26); z <= cz + 26; z++) {
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz, along = dx * ux + dz * uz, side = Math.abs(dx * uz - dz * ux);
            if (along < 9 || along > 21.5 || side > 2.6) continue;
            boolean jamb = side > 1.6;
            bp.put(x, y, z, jamb ? POST : DIORITE);
            for (int k = 0; k < 5; k++) {
                if (jamb && along > 10.5 || k == 4) bp.put(x, f + k, z, along > 19.8 ? trim : POST);
                else if (!jamb) bp.air(x, f + k, z);
            }
            if (!jamb && along < 12) room.taken(x, z);
        }
        for (int s = -1; s <= 1; s += 2) {
            BlockPos l = BlockPos.containing(cx + ux * 22 - uz * s * 2.2, f + 2, cz + uz * 22 + ux * s * 2.2);
            bp.put(l.getX(), f, l.getZ(), fence);
            bp.put(l.getX(), f + 1, l.getZ(), fence);
            bp.put(l.getX(), f + 2, l.getZ(), LANTERN);
        }
        // light: a ring of lanterns under the dome
        for (int k = 0; k < 6; k++) {
            BlockPos l = at(door + k * Math.PI / 3, 5.6, f + 6);
            bp.put(l.getX(), l.getY(), l.getZ(), st(Blocks.CHAIN));
            bp.put(l.getX(), l.getY() - 1, l.getZ(), HANG);
        }
        for (double q = 7; q < 10.5; q += 0.5) for (double w = -1.5; w <= 1.5; w += 0.7)
            room.taken(Mth.floor(cx + ux * q - uz * w), Mth.floor(cz + uz * q + ux * w));
        return room;
    }

    private void stone(double angle, int floor) { stones.add(at(angle, 10.6, floor + 1)); }

    private BlockPos teaWork, enchantWork, loreWork, elderWork, elderBed, loreBed, enchantBed, teaBed;

    /** The common hall: everybody eats and sits here. */
    private void hearthHall(Room room, double door) {
        int f = room.floor;
        BlockPos oven = room.put(door + Math.PI, st(Blocks.SMOKER));
        teaWork = room.stand(oven);
        room.put(door + Math.PI + 0.2, st(Blocks.BARREL));
        room.on(room.put(door + Math.PI - 0.2, st(Blocks.BARREL)), st(Blocks.POTTED_FERN));
        teaBed = room.bed(door + Math.PI - 0.9, Blocks.ORANGE_BED);
        for (int k = 0; k < 6; k++) {
            BlockPos t = at(door + 0.52 + k * Math.PI / 3, 5.2, f);
            if (!room.has(t.getX(), t.getZ())) continue;
            bp.put(t.getX(), f, t.getZ(), fence);
            bp.put(t.getX(), f + 1, t.getZ(), st((CarpetBlock) (k % 2 == 0 ? Blocks.LIME_CARPET : Blocks.WHITE_CARPET)));
            room.taken(t.getX(), t.getZ());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (k % 2 != d.getAxis().ordinal() / 2 || !room.has(t.getX() + d.getStepX(), t.getZ() + d.getStepZ())) continue;
                bp.put(t.getX() + d.getStepX(), f, t.getZ() + d.getStepZ(), stair(Blocks.BIRCH_STAIRS, d, false));
                room.taken(t.getX() + d.getStepX(), t.getZ() + d.getStepZ());
            }
        }
        tea = at(door, 2.5, f);
        stone(door + Math.PI - 0.55, f);
    }

    /** The enchanter's hall: the table in the middle, books round it. */
    private void craftHall(Room room, double door) {
        int f = room.floor, mx = Mth.floor(cx), mz = Mth.floor(cz);
        bp.put(mx, f, mz, st(Blocks.ENCHANTING_TABLE));
        room.taken(mx, mz);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != 2 || dx == 0 || dz == 0) continue;
            bp.put(mx + dx, f, mz + dz, st(Blocks.BOOKSHELF));
            bp.put(mx + dx, f + 1, mz + dz, Math.abs(dx) == 2 && Math.abs(dz) == 2 ? st(Blocks.AMETHYST_BLOCK) : st(Blocks.BOOKSHELF));
            room.taken(mx + dx, mz + dz);
        }
        enchantWork = at(door, 4.2, f);
        enchantBed = room.bed(door + Math.PI, Blocks.PURPLE_BED);
        for (int k = 1; k < 8; k++) {
            if (k == 4) continue;
            BlockPos p = room.put(door + k * Math.PI / 4, k % 2 == 0 ? st(Blocks.BOOKSHELF) : st(Blocks.CALCITE));
            room.on(p, k % 2 == 0 ? st(Blocks.BOOKSHELF) : st(Blocks.PURPLE_CANDLE).setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
        }
        stone(door + Math.PI - 0.55, f);
    }

    /** The Spirit Elder's hall, highest up: a pool that never dries, and the elves' books. */
    private void elderHall(Room room, double door) {
        int f = room.floor;
        ring(cx, cz, -1, 2.3, (x, z, r, a) -> {
            bp.put(x, f - 2, z, DIORITE);
            bp.put(x, f - 1, z, r < 1.6 ? st(Blocks.WATER) : CALCITE);
            room.taken(x, z);
        });
        elderBed = room.bed(door + Math.PI - 0.8, Blocks.WHITE_BED);
        loreBed = room.bed(door + Math.PI + 0.8, Blocks.CYAN_BED);
        for (int k = -2; k <= 2; k++) room.on(room.put(door + Math.PI + k * 0.13, st(Blocks.BOOKSHELF)), st(Blocks.BOOKSHELF));
        BlockPos lectern = room.put(door + Math.PI / 2, st(Blocks.LECTERN));
        loreWork = room.stand(lectern);
        for (int s = 1; s <= 2; s++) room.on(room.put(door - Math.PI / 2 * s * 0.6, MOSS), s == 1 ? st(Blocks.FLOWERING_AZALEA) : st(Blocks.CHERRY_SAPLING));
        elderWork = at(door, 4.5, f);
        stone(door + Math.PI - 0.5, f);
        stone(door + Math.PI + 0.5, f);
    }

    // ------------------------------------------------------------------ the ring

    private void outerRing() {
        double mid = (RING_IN + RING_OUT) / 2;
        // twelve arches: pairs of pillars down to the land, a bow between them, ribs bending up and in to a thin high ring
        for (int k = 0; k < 12; k++) {
            double a = foot + k * Math.PI / 6;
            for (double r : new double[]{RING_IN + 0.5, RING_OUT - 0.5}) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                if (Math.abs(i) + Math.abs(j) > 1) continue;
                BlockPos p = at(a, r, l1 - 1);
                bp.put(p.getX() + i, l1 - 1, p.getZ() + j, i == 0 && j == 0 ? CALCITE : hash(p.getX() + i, k, p.getZ()) % 4 == 0 ? st(Blocks.MOSSY_COBBLESTONE) : DIORITE, Mode.POST);
            }
            double px = 0, py = 0, pz = 0;
            for (int s = 0; s <= 12; s++) {
                double t = s / 12.0, r = RING_OUT + 0.5 + 5 * Math.sin(t * Math.PI) - 11 * t * t, y = l1 - 2 + 27 * t;
                double x = cx + Math.cos(a) * r, z = cz + Math.sin(a) * r;
                if (s > 0) beam(px, py, pz, x, y, z, 1.25 - 0.5 * t, 1.2 - 0.5 * t, s % 4 == 0 ? trim : CALCITE, Mode.SOFT);
                px = x;
                py = y;
                pz = z;
            }
            leafCloud(px, py + 1, pz, 3.2);
            BlockPos lamp = BlockPos.containing(px, py - 2, pz);
            bp.put(lamp.getX(), lamp.getY(), lamp.getZ(), st(Blocks.CHAIN), Mode.SOFT);
            bp.put(lamp.getX(), lamp.getY() - 1, lamp.getZ(), HANG, Mode.SOFT);
        }
        ring(cx, cz, 55.6, 57.8, (x, z, r, a) -> {
            bp.put(x, l1 + 25, z, Math.floorMod((int) (a * 40), 7) == 0 ? trim : CALCITE, Mode.SOFT);
            if (hash(x, 3, z) % 9 == 0) bp.put(x, l1 + 24, z, LEAF, Mode.SOFT);
        });
        ring(cx, cz, RING_IN, RING_OUT, (x, z, r, a) -> {
            double u = Math.abs(2 * (turn(a - foot) / (Math.PI / 6) % 1) - 1);     // 1 at a pillar, 0 between two
            boolean edge = r < RING_IN + 1.1 || r > RING_OUT - 1.1;
            bp.put(x, l1, z, edge ? calcite(x, l1, z) : Math.abs(r - mid) < 0.7 ? DIORITE : PLANK, Mode.ROUND_TREE);
            int bow = edge ? 1 + (int) Math.round(9 * u * u * u) : 1;
            for (int k = 1; k <= bow; k++) bp.put(x, l1 - k, z, calcite(x, l1 - k, z), Mode.SOFT);
            for (int k = 1; k <= 4; k++) bp.put(x, l1 + k, z, st(Blocks.AIR), Mode.CLEAR_TREE);
            if (!edge) return;
            if (r < mid) for (int k = 0; k < 6; k++) if (Math.abs(diff(a, bridgeAngle(k))) * r < (k % 2 == 0 ? 3.2 : 2.2)) return;
            if (r > mid) for (int k = 0; k < 12; k++) if (Math.abs(diff(a, padAngle(k))) * r < 1.9) return;
            bp.put(x, l1 + 1, z, st(Blocks.DIORITE_WALL));
            if (Math.floorMod((int) (a * 24 / Math.PI), 4) == 0 && hash(x, 5, z) % 4 == 0) bp.put(x, l1 + 2, z, LANTERN);
        });
        for (int k = 0; k < 6; k++) {
            double a = bridgeAngle(k), c = Math.cos(a), s = Math.sin(a);
            bridge(cx + c * (DECK - 1.2), cz + s * (DECK - 1.2), cx + c * (RING_IN + 0.6), cz + s * (RING_IN + 0.6), l1, k % 2 == 0 ? 3 : 2, k % 2 == 0);
        }
        House[] kinds = {null, House.BOWYER, House.HOME, null, House.HERBALIST, House.SINGER, null, House.HOME, House.WEAVER, House.GROVEKEEPER, null, House.HOME};
        for (int k = 0; k < 12; k++) {
            double a = padAngle(k), c = Math.cos(a), s = Math.sin(a);
            boolean duel = k == 6;
            double r = duel ? ARENA : PAD, half = duel ? 14 : 7.6, px = cx + c * r, pz = cz + s * r;
            bridge(cx + c * (RING_OUT - 1), cz + s * (RING_OUT - 1), cx + c * (r - half + 0.8), cz + s * (r - half + 0.8), l1, 1.6, false);
            if (duel) {
                duelRing(px, pz, a + Math.PI);
                continue;
            }
            youngTree(px, l1, pz, kinds[k] == null ? 0 : 8, a);
            if (kinds[k] == null) {
                landing(px, l1, pz, 7.6, a + Math.PI);
                continue;
            }
            Built b = house(px, l1, pz, a + Math.PI, kinds[k], 0);
            homes.add(b);
            kindsOf.add(kinds[k]);
        }
    }

    private final List<Built> homes = new ArrayList<>();
    private final List<House> kindsOf = new ArrayList<>();

    private double padAngle(int k) { return foot + Math.PI / 12 + k * Math.PI / 6; }

    /** The bladesinger's ring, where the last trial is fought. */
    private void duelRing(double px, double pz, double door) {
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI * 2 / 9;
            beam(px, l1 - 16, pz, px + Math.cos(a) * 12.5, l1 - 1, pz + Math.sin(a) * 12.5, 1.8, 0.9, POST, Mode.SOFT);
        }
        ring(px, pz, -1, 2.4, (x, z, r, a) -> bp.put(x, l1 - 14, z, POST, Mode.POST));
        ring(px, pz, -1, 14, (x, z, r, a) -> {
            double petal = r / (6 + 4.5 * Math.abs(Math.cos(2.5 * a)));
            bp.put(x, l1, z, r > 12.8 ? trim : petal < 0.45 ? MOSS : petal < 1 ? CALCITE : DIORITE);
            for (int k = 1; k <= 7; k++) bp.put(x, l1 + k, z, st(Blocks.AIR), Mode.CLEAR_TREE);
            if (r > 13 && Math.abs(diff(a, door)) > 0.22) {
                bp.put(x, l1 + 1, z, fence);
                if (Math.floorMod((int) (a * 18 / Math.PI), 4) == 0 && hash(x, 1, z) % 2 == 0) bp.put(x, l1 + 2, z, LANTERN);
            }
        });
        arena = BlockPos.containing(px, l1 + 1, pz);
    }

    // ------------------------------------------------------------------ the foot

    private void ground() {
        BlockPos s = stone();
        path(foot, 28, 78, 2.4);
        if (ring) for (int k : new int[]{0, 3, 10}) path(padAngle(k), 54, PAD + 6, 1.6);
        ring(cx, cz, 54.2, 57.4, (x, z, r, a) -> paving(x, z));
        ring(s.getX() + 0.5, s.getZ() + 0.5, 5.5, 10.5, (x, z, r, a) -> bp.put(x, 0, z, r > 9.3 ? calcite(x, 0, z) : DIORITE, Mode.GROUND));
        for (int k = 0; k < 8; k++) {
            double a = foot + (k + 0.5) * Math.PI / 4;
            lamp(Mth.floor(s.getX() + 0.5 + Math.cos(a) * 10), Mth.floor(s.getZ() + 0.5 + Math.sin(a) * 10));
        }
        for (int k = 0; k < 24; k++) {
            BlockPos p = at(foot + (k + 0.5) * Math.PI / 12, 58.5, 0);
            lamp(p.getX(), p.getZ());
        }
        // gardens between the path and the ring
        for (int k = 0; k < 260; k++) {
            BlockPos p = at(rnd.nextDouble() * Math.PI * 2, 34 + rnd.nextDouble() * 62, 0);
            bp.put(p.getX(), 1, p.getZ(), flower(), Mode.ON_GROUND);
        }
        square = at(foot, 60, by + 1);
    }

    private void path(double angle, double from, double to, double half) {
        double c = Math.cos(angle), s = Math.sin(angle);
        BlockPos a = at(angle, from, 0), b = at(angle, to, 0);
        for (int x = Math.min(a.getX(), b.getX()) - 3; x <= Math.max(a.getX(), b.getX()) + 3; x++) for (int z = Math.min(a.getZ(), b.getZ()) - 3; z <= Math.max(a.getZ(), b.getZ()) + 3; z++) {
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz, along = dx * c + dz * s;
            if (along >= from && along <= to && Math.abs(dx * s - dz * c) <= half) paving(x, z);
        }
    }

    private void paving(int x, int z) {
        int h = hash(x, 9, z) % 100;
        bp.put(x, 0, z, h < 30 ? MOSS : h < 55 ? st(Blocks.GRAVEL) : h < 75 ? DIORITE : st(Blocks.CALCITE), Mode.GROUND);
    }

    private void lamp(int x, int z) {
        bp.put(x, 1, z, st(Blocks.DIORITE_WALL), Mode.ON_GROUND);
        bp.put(x, 2, z, fence, Mode.ON_GROUND);
        bp.put(x, 3, z, LANTERN, Mode.ON_GROUND);
    }

    // ------------------------------------------------------------------ who lives here

    private void people() {
        float out = yaw(foot);
        folk(stones.get(0), "teakeeper", teaBed, teaWork, teaWork, teaWork, null, yaw(foot + 0.6));
        folk(stones.get(1), "enchanter", enchantBed, enchantWork, tea, tea, null, yaw(foot + 5.6));
        folk(stones.get(2), "spirit_elder", elderBed, elderWork, elderWork, tea, null, yaw(foot + 1));
        folk(stones.get(3), "lorekeeper", loreBed, loreWork, tea, tea, null, yaw(foot + 1 - Math.PI / 2));
        // homes: three with two beds each, the rest with a trade under the same roof
        String[][] shared = {{"warden", "bladesinger"}, {"warden", "villager"}, {"villager", "villager"}};
        BlockPos[] posts = {at(bridgeAngle(1), 57, l1 + 1), arena, at(foot, 31, l1 + 1), at(foot + 2.5, 26, l2 + 1), at(bridgeAngle(4), 64, l1 + 1), at(foot + 3.4, 26, l1 + 1)};
        // the bladesinger lives in the house nearest the ring
        List<Built> plain = new ArrayList<>();
        for (int i = 0; i < homes.size(); i++) if (kindsOf.get(i) == House.HOME) plain.add(homes.get(i));
        plain.sort(java.util.Comparator.comparingDouble(b -> b.stones.get(0).distSqr(arena)));
        for (int i = 0; i < homes.size(); i++) {
            Built b = homes.get(i);
            if (kindsOf.get(i) != House.HOME) {
                folk(b.stones.get(0), kindsOf.get(i).name().toLowerCase(java.util.Locale.ROOT), b.beds.isEmpty() ? null : b.beds.get(0), b.work, tea, tea, null, b.yaw);
                continue;
            }
            int n = plain.indexOf(b);
            for (int k = 0; k < 2 && k < b.beds.size(); k++) {
                BlockPos post = posts[Math.min(n * 2 + k, posts.length - 1)];
                BlockPos stone = b.stones.get(k == 0 ? 0 : b.stones.size() - 1);
                folk(stone, shared[Math.min(n, 2)][k], b.beds.get(k), post == null ? tea : post, tea, tea, null, out);
            }
        }
    }
}
