package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModFurniture;
import com.projectzero.worldgen.civ.building.HouseSketch.Storey;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Furnishes the rooms of a {@link HouseSketch} (DESIGN-DOCUMENT §50): beds, shelves and tables go against free walls, and
 * nothing is put where it would cut a door, a stair or a corner of the floor off from the rest.
 */
final class HouseFittings {
    enum Kind { HALL, KITCHEN, BEDS, STUDY, STORE, WORKSHOP, SITTING, LOOKOUT }

    private record Cell(int x, int z) {
        Cell to(Direction d) { return new Cell(x + d.getStepX(), z + d.getStepZ()); }
    }

    private static final Direction[] ROUND = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private final HouseSketch h;
    private final Storey s;
    private final RandomSource rng;
    private final Set<Cell> open = new HashSet<>(), keep = new HashSet<>();
    private final List<Cell> spots = new ArrayList<>();

    private HouseFittings(HouseSketch h, Storey s, int x0, int z0, int x1, int z1) {
        this.h = h;
        this.s = s;
        this.rng = h.rng;
        int y = s.y0;
        for (int x = Math.max(x0, s.x0); x <= Math.min(x1, s.x1); x++) for (int z = Math.max(z0, s.z0); z <= Math.min(z1, s.z1); z++) {
            if (s.inside(x, z) && floor(x, y, z) && h.free(x, y + 1, z) && h.free(x, y + 2, z)) open.add(new Cell(x, z));
        }
        for (Cell c : open) for (Direction d : ROUND) {
            Cell n = c.to(d);
            if (open.contains(n)) continue;
            BlockState low = h.get(n.x, y + 1, n.z), at = h.get(n.x, y, n.z);
            boolean step = low != null && (low.getBlock() instanceof StairBlock && low.getValue(StairBlock.HALF) == Half.BOTTOM
                    || low.getBlock() instanceof SlabBlock && low.getValue(SlabBlock.TYPE) == SlabType.BOTTOM || low.getBlock() instanceof LadderBlock);
            boolean from = at != null && (low == null || low.isAir()) && (at.getBlock() instanceof StairBlock || at.getBlock() instanceof SlabBlock || at.getBlock() instanceof LadderBlock);
            boolean door = low != null && low.getBlock() instanceof DoorBlock || (low == null || low.isAir()) && at != null && at.isSolid() && h.free(n.x, y + 2, n.z);
            if (step || from || door) keep.add(c);
        }
        // corners behind the stairs that nobody can get to stay empty
        if (!keep.isEmpty()) {
            Set<Cell> seen = new HashSet<>(keep);
            ArrayDeque<Cell> todo = new ArrayDeque<>(keep);
            while (!todo.isEmpty()) {
                Cell c = todo.poll();
                for (Direction d : ROUND) if (open.contains(c.to(d)) && seen.add(c.to(d))) todo.add(c.to(d));
            }
            open.retainAll(seen);
        }
        spots.addAll(open);
        spots.sort((a, b) -> a.x != b.x ? a.x - b.x : a.z - b.z);
        for (int i = spots.size() - 1; i > 0; i--) Collections.swap(spots, i, rng.nextInt(i + 1));
    }

    private boolean floor(int x, int y, int z) {
        BlockState b = h.get(x, y, z);
        return b != null && b.isSolid() && !(b.getBlock() instanceof StairBlock) && !(b.getBlock() instanceof LadderBlock)
                && !(b.getBlock() instanceof SlabBlock && b.getValue(SlabBlock.TYPE) == SlabType.BOTTOM);
    }

    /** Whether everything that could be walked to still can be with these cells taken. */
    private boolean fits(Cell... take) {
        for (Cell c : take) if (!open.contains(c) || keep.contains(c)) return false;
        Set<Cell> left = new HashSet<>(open);
        for (Cell c : take) left.remove(c);
        if (left.isEmpty()) return false;
        // no taken cell may split the floor it stood on: all that is left beside it stays one piece
        Set<Cell> seen = new HashSet<>();
        ArrayDeque<Cell> todo = new ArrayDeque<>();
        Set<Cell> beside = new HashSet<>();
        for (Cell c : take) for (Direction d : ROUND) if (left.contains(c.to(d))) beside.add(c.to(d));
        if (beside.isEmpty()) return false;
        Cell first = beside.iterator().next();
        seen.add(first);
        todo.add(first);
        while (!todo.isEmpty()) {
            Cell c = todo.poll();
            for (Direction d : ROUND) if (left.contains(c.to(d)) && seen.add(c.to(d))) todo.add(c.to(d));
        }
        return seen.containsAll(beside);
    }

    private void take(Cell... cells) { for (Cell c : cells) open.remove(c); }

    /** Leaves room to stand beside something people use. */
    private void reach(Cell... cells) {
        for (Cell c : cells) for (Direction d : ROUND) if (keep.contains(c.to(d)) && open.contains(c.to(d))) return;
        for (Cell c : cells) for (Direction d : ROUND) if (open.contains(c.to(d))) { keep.add(c.to(d)); return; }
    }

    /** The side of a cell with a wall fit to stand something {@code high} against, or null. */
    private @Nullable Direction wall(Cell c, int high) {
        for (Direction d : ROUND) if (against(c, d, high)) return d;
        return null;
    }

    private boolean against(Cell c, Direction d, int high) {
        for (int k = 1; k <= high; k++) {
            BlockState b = h.get(c.x + d.getStepX(), s.y0 + k, c.z + d.getStepZ());
            if (b == null || !b.isSolid() || b.getBlock() instanceof DoorBlock || b.getBlock() instanceof CampfireBlock || b.getBlock() instanceof BedBlock) return false;
            if (k == high && high > 1 && b.getBlock() instanceof IronBarsBlock) return false;
            if (k > 1 && !h.free(c.x, s.y0 + k, c.z)) return false;
        }
        return true;
    }

    private void put(Cell c, BlockState b) { h.set(c.x, s.y0 + 1, c.z, b); }

    private static BlockState turned(Block b, Direction to) {
        BlockState st = b.defaultBlockState();
        return st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.setValue(HorizontalDirectionalBlock.FACING, to) : st;
    }

    private boolean bed() {
        for (Cell head : spots) for (Direction d : ROUND) {
            if (!against(head, d, 1)) continue;
            Cell foot = head.to(d.getOpposite());
            if (!fits(head, foot)) continue;
            h.bed(foot.x, s.y0, foot.z, d);
            take(head, foot);
            reach(foot, head);
            for (Direction side : new Direction[]{d.getClockWise(), d.getCounterClockWise()}) {
                Cell by = head.to(side);
                if (!fits(by)) continue;
                put(by, rng.nextBoolean() ? Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP) : turned(Blocks.CHEST, d.getOpposite()));
                if (rng.nextBoolean() && h.get(by.x, s.y0 + 1, by.z).is(Blocks.BARREL)) h.set(by.x, s.y0 + 2, by.z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true));
                take(by);
                break;
            }
            return true;
        }
        return false;
    }

    /** One piece against a wall, looking into the room; {@code high} of them on top of each other. */
    private boolean stand(Block b, int high) { return stand(b, high, null); }

    private boolean stand(Block b, int high, @Nullable BlockState on) {
        for (Cell c : spots) {
            Direction d = wall(c, high + (on == null ? 0 : 1));
            if (d == null || !fits(c)) continue;
            BlockState st = b == Blocks.BARREL ? b.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP) : turned(b, d.getOpposite());
            for (int k = 1; k <= high; k++) h.set(c.x, s.y0 + k, c.z, st);
            if (on != null) h.set(c.x, s.y0 + high + 1, c.z, on);
            take(c);
            if (b == Blocks.CHEST || STATIONS.contains(b)) reach(c);
            if (h.work == null && STATIONS.contains(b)) for (Direction q : ROUND) if (open.contains(c.to(q))) h.work = new int[]{c.to(q).x, s.y0 + 1, c.to(q).z};
            return true;
        }
        return false;
    }

    private static final Set<Block> STATIONS = Set.of(Blocks.CRAFTING_TABLE, Blocks.LOOM, Blocks.SMOKER, Blocks.CARTOGRAPHY_TABLE, Blocks.SMITHING_TABLE, Blocks.GRINDSTONE);

    /** A run of bookshelves, up to {@code n}. */
    private void shelves(int n, int high) {
        for (Cell c : spots) {
            Direction d = wall(c, high);
            if (d == null) continue;
            Direction side = d.getClockWise();
            Cell at = c;
            int put = 0;
            while (put < n && open.contains(at) && against(at, d, high) && fits(at)) {
                for (int k = 1; k <= high; k++) h.set(at.x, s.y0 + k, at.z, Blocks.BOOKSHELF.defaultBlockState());
                take(at);
                at = at.to(side);
                put++;
            }
            if (put > 0) return;
        }
    }

    private boolean desk() {
        for (Cell c : spots) for (Direction d : ROUND) {
            if (!against(c, d, 1)) continue;
            Cell sit = c.to(d.getOpposite());
            if (!fits(c, sit)) continue;
            h.desk(c.x, s.y0, c.z, d.getOpposite());
            h.set(c.x, s.y0 + 2, c.z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true));
            take(c, sit);
            return true;
        }
        return false;
    }

    /** A table {@code n} long with chairs on both sides, out on the floor. */
    private boolean table(int n) {
        for (Cell c : spots) for (Direction run : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            Direction side = run.getClockWise();
            Cell[] all = new Cell[3 * n];
            Cell at = c;
            for (int i = 0; i < n; i++, at = at.to(run)) {
                all[3 * i] = at;
                all[3 * i + 1] = at.to(side);
                all[3 * i + 2] = at.to(side.getOpposite());
            }
            if (!fits(all)) continue;
            Cell end = all[3 * n - 3];
            h.table(Math.min(c.x, end.x), Math.min(c.z, end.z), Math.max(c.x, end.x), Math.max(c.z, end.z), s.y0);
            for (int i = 0; i < n; i++) {
                h.chair(all[3 * i + 1].x, s.y0, all[3 * i + 1].z, side.getOpposite());
                h.chair(all[3 * i + 2].x, s.y0, all[3 * i + 2].z, side);
            }
            take(all);
            return true;
        }
        return false;
    }

    private void rug(int a, int b) {
        Block[] wool = {Blocks.RED_CARPET, Blocks.GREEN_CARPET, Blocks.BLUE_CARPET, Blocks.BROWN_CARPET, Blocks.CYAN_CARPET};
        Block rim = wool[rng.nextInt(wool.length)];
        for (Cell c : spots) {
            boolean ok = true;
            for (int x = 0; x < a; x++) for (int z = 0; z < b; z++) ok &= open.contains(new Cell(c.x + x, c.z + z)) && !keep.contains(new Cell(c.x + x, c.z + z));
            if (!ok) continue;
            h.rug(c.x, c.z, c.x + a - 1, c.z + b - 1, s.y0, rim, Blocks.WHITE_CARPET);
            return;
        }
    }

    private void waypoint() {
        for (Cell c : spots) if (wall(c, 2) != null && fits(c)) {
            h.stone(c.x, s.y0, c.z, true);
            take(c);
            reach(c);
            return;
        }
    }

    /** Lanterns from the ceiling or the rafters, one to about twenty paces of floor. */
    private void lights() {
        int want = Math.max(1, open.size() / 22);
        List<Cell> hung = new ArrayList<>();
        for (int pass = 0; pass < 2 && hung.size() < want; pass++) for (Cell c : spots) {
            if (hung.size() >= want) break;
            int y = s.y0 + 1;
            while (y < s.y0 + 12 && h.free(c.x, y, c.z)) y++;
            if (y - s.y0 < 4 || y >= s.y0 + 12 || pass == 0 && !(open.contains(c.to(ROUND[0])) && open.contains(c.to(ROUND[1])) && open.contains(c.to(ROUND[2])) && open.contains(c.to(ROUND[3])))) continue;
            boolean near = false;
            for (Cell o : hung) near |= Math.abs(o.x - c.x) + Math.abs(o.z - c.z) < 5;
            if (near || !h.full(c.x, y, c.z)) continue;
            h.lamp(c.x, Math.min(y - 1, s.y0 + 5), c.z);
            hung.add(c);
        }
    }

    /** Furnishes one floor. */
    static void furnish(HouseSketch h, Storey s, Kind kind, int beds) { furnish(h, s, kind, beds, -99, -99, 99, 99); }

    /** Furnishes the part of a floor inside the rectangle. */
    static void furnish(HouseSketch h, Storey s, Kind kind, int beds, int x0, int z0, int x1, int z1) {
        HouseFittings f = new HouseFittings(h, s, x0, z0, x1, z1);
        int area = f.open.size();
        if (area < 3) return;
        BlockState pot = BuildingKit.pottedFlower(f.rng.nextBoolean() ? h.look.flowerA() : h.look.flowerB(), f.rng);
        for (int i = 0; i < beds; i++) f.bed();
        switch (kind) {
            case HALL -> {
                f.waypoint();
                if (area > 24) f.table(area > 50 ? 3 : 2);
                f.shelves(3, 2);
                f.stand(Blocks.BARREL, 1, pot);
                f.stand(Blocks.CHEST, 1);
                f.stand(ModFurniture.CUSHIONED_ARMCHAIR.get(), 1);
                if (area > 60) { f.table(2); f.stand(ModFurniture.CUSHIONED_ARMCHAIR.get(), 1); f.shelves(4, 2); f.stand(Blocks.BARREL, 2); }
                f.rug(3, 4);
            }
            case KITCHEN -> {
                f.stand(Blocks.SMOKER, 1);
                f.stand(Blocks.CRAFTING_TABLE, 1);
                f.stand(Blocks.WATER_CAULDRON, 1);
                f.stand(Blocks.BARREL, 2);
                f.stand(Blocks.BARREL, 1, pot);
                if (area > 20) f.table(2);
                f.stand(Blocks.BARREL, 1);
            }
            case BEDS -> {
                f.stand(Blocks.CHEST, 1);
                f.shelves(2, 2);
                if (area > 18) f.desk();
                f.stand(Blocks.BARREL, 1, pot);
                if (area > 40) f.stand(ModFurniture.CUSHIONED_ARMCHAIR.get(), 1);
                f.rug(3, 2);
                f.rug(2, 3);
            }
            case STUDY -> {
                f.desk();
                f.shelves(5, 3);
                f.shelves(4, 2);
                f.stand(Blocks.LECTERN, 1);
                f.stand(ModFurniture.CUSHIONED_ARMCHAIR.get(), 1);
                f.stand(Blocks.CARTOGRAPHY_TABLE, 1);
                f.rug(3, 3);
            }
            case STORE -> {
                for (int i = 0; i < Math.min(5, area / 6); i++) f.stand(Blocks.BARREL, i % 2 == 0 ? 2 : 1);
                f.stand(Blocks.CHEST, 1);
                f.stand(Blocks.HAY_BLOCK, 1);
                f.stand(Blocks.CRAFTING_TABLE, 1);
            }
            case WORKSHOP -> {
                f.stand(Blocks.CRAFTING_TABLE, 1);
                f.stand(Blocks.LOOM, 1);
                f.stand(Blocks.SMITHING_TABLE, 1);
                f.stand(Blocks.BARREL, 2);
                f.stand(Blocks.CHEST, 1);
                f.stand(Blocks.HAY_BLOCK, 2);
                f.stand(Blocks.BARREL, 1, pot);
            }
            case SITTING -> {
                f.stand(ModFurniture.CUSHIONED_ARMCHAIR.get(), 1);
                f.stand(ModFurniture.CUSHIONED_ARMCHAIR.get(), 1);
                f.shelves(3, 2);
                f.stand(Blocks.BARREL, 1, pot);
                f.rug(3, 3);
                f.rug(2, 2);
            }
            case LOOKOUT -> {
                f.stand(ModFurniture.WOODEN_CHAIR.get(), 1);
                f.stand(Blocks.BARREL, 1, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true));
                f.stand(Blocks.CHEST, 1);
            }
        }
        if (kind == Kind.HALL && h.common == null) for (Cell c : f.spots) if (f.open.contains(c) && !f.keep.contains(c)) {
            h.common = new int[]{c.x, s.y0 + 1, c.z};
            break;
        }
        f.lights();
    }
}
