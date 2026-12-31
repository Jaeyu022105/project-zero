package com.projectzero.worldgen.civ.building;

import com.projectzero.city.MillWheelBlock;
import com.projectzero.registry.ModMill;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.building.HouseFittings.Kind;
import com.projectzero.worldgen.civ.building.HouseSketch.Layer;
import com.projectzero.worldgen.civ.building.HouseSketch.Roof;
import com.projectzero.worldgen.civ.building.HouseSketch.Shape;
import com.projectzero.worldgen.civ.building.HouseSketch.Storey;
import com.projectzero.worldgen.civ.building.HouseSketch.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.projectzero.worldgen.civ.building.HouseSketch.*;

/**
 * Twelve large old houses for the first continent's towns (DESIGN-DOCUMENT §48): stone below, timber and plaster standing out
 * above, steep roofs in layers, towers, dormers, chimneys and ivy, each with rooms on every floor. The names are ours.
 *
 * <p>Each house is worked out once per lot as a {@link HouseSketch}; the chunk pieces of the lot share it.
 */
public final class OldTownHouses {
    private OldTownHouses() {}

    private record Key(BuildingType type, int w, int d, long seed, String palette) {}

    private static final Map<Key, HouseSketch> DONE = Collections.synchronizedMap(new LinkedHashMap<>(32, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, HouseSketch> e) { return size() > 24; }
    });

    public static boolean is(BuildingType t) { return t.ordinal() >= BuildingType.LANTERNSTAIR.ordinal() && t.ordinal() <= BuildingType.WHITLOW.ordinal(); }

    /** What a tier's building mix asks for. */
    public enum Sort {
        MANOR("old_manor"), MILL("old_mill"), HOUSE("old_house");
        public final String mix;
        Sort(String mix) { this.mix = mix; }
    }

    /** The designs of a sort that suit a town; the snowy lodge only stands in the cold. */
    public static List<BuildingType> pool(Sort sort, int tier, String palette) {
        return new ArrayList<>(switch (sort) {
            case MILL -> List.of(BuildingType.THRESHWICK, BuildingType.RUSHWATER);
            case MANOR -> tier < 3 ? List.of(BuildingType.TWINSPIRE, BuildingType.GILDENMOOR) : List.of(BuildingType.WHITLOW, BuildingType.TWINSPIRE, BuildingType.GILDENMOOR);
            case HOUSE -> {
                List<BuildingType> l = new ArrayList<>(List.of(BuildingType.LANTERNSTAIR, BuildingType.BROADEAVE, BuildingType.CROOKRIDGE,
                        BuildingType.THREESKIRT, BuildingType.MOSSWAIN));
                if (tier > 1) l.add(BuildingType.UNDERWAY);
                if ("taiga".equals(palette)) l.add(BuildingType.RIMEHEARTH);
                yield l;
            }
        });
    }

    static HouseSketch sketch(SettlementPlan.BuildingLot lot, BiomeCivPalette pal) {
        Key k = new Key(lot.type(), lot.width(), lot.depth(), lot.variantSeed(), pal.id());
        HouseSketch h = DONE.get(k);
        if (h == null) DONE.put(k, h = design(lot.type(), lot.variantSeed(), pal));
        return h;
    }

    static void build(BuildingKit.BuildCtx ctx) {
        sketch(ctx.lot, ctx.pal).lay(ctx);
        mark(ctx.lot, ctx.pal, ctx.markers);
    }

    /** Where the house's beds, waypoint stone and work place are. */
    public static void mark(SettlementPlan.BuildingLot lot, BiomeCivPalette pal, BuildingKit.LotMarkers m) {
        HouseSketch h = sketch(lot, pal);
        for (int[] b : h.beds) m.beds.add(spot(h, lot, b));
        for (int[] b : h.stones) m.waypoints.add(spot(h, lot, b));
        m.workSpot = h.work == null ? null : spot(h, lot, h.work);
        m.porchSpot = h.porch == null ? null : spot(h, lot, h.porch);
        m.commonRoomSpot = h.common == null ? null : spot(h, lot, h.common);
    }

    private static BlockPos spot(HouseSketch h, SettlementPlan.BuildingLot lot, int[] b) { return lot.toWorld(h.at(b[0]), b[1], b[2]).immutable(); }

    static HouseSketch design(BuildingType type, long seed, BiomeCivPalette pal) {
        int w = type.baseWidth(), d = type.baseDepth();
        HouseSketch h = new HouseSketch(w, d, seed, pal);
        switch (type) {
            case LANTERNSTAIR -> lanternstair(h);
            case BROADEAVE -> broadeave(h);
            case CROOKRIDGE -> crookridge(h);
            case THREESKIRT -> threeskirt(h);
            case MOSSWAIN -> mosswain(h);
            case THRESHWICK -> threshwick(h);
            case RUSHWATER -> rushwater(h);
            case UNDERWAY -> underway(h);
            case RIMEHEARTH -> rimehearth(h);
            case TWINSPIRE -> twinspire(h);
            case GILDENMOOR -> gildenmoor(h);
            case WHITLOW -> whitlow(h);
            default -> throw new IllegalArgumentException(type.id());
        }
        h.settle();
        h.mirrored = (seed >> 11 & 1) == 0 && type.doorOutsideLocal(w, d)[0] == w / 2;
        return h;
    }

    // ------------------------------------------------------------------ shared pieces

    private static Shape nine(int cx, int cz) { return (x, z) -> Math.abs(x - cx) <= 1 && Math.abs(z - cz) <= 1; }

    /** Roof tiles for this house: dark slate, or red clay for some. */
    private static Layer roof(HouseSketch h, int clayIn8) { return h.new Layer((h.seed >> 14 & 7) < clayIn8 ? h.look.clay() : h.look.slate()); }

    /** A small roof on props over a door in a north wall, (x, z) the door. */
    private static void hood(HouseSketch h, Layer own, int x, int y, int z) {
        own.lean(x - 2, z - 2, x + 2, z - 1, y, S, new int[]{1, 2});
    }

    private static void hoodProps(HouseSketch h, int x, int y, int z) {
        for (int i = -2; i <= 2; i += 4) {
            h.put(x + i, y, z - 1, stair(h.look.stairs(), S, true));
            h.put(x + i, y - 1, z - 1, h.look.fence().defaultBlockState());
        }
    }

    /** A balcony floor of slabs with a rail; the wall it hangs on is left out of the rail by hand. */
    private static void deck(HouseSketch h, int x0, int z0, int x1, int z1, int y, Direction wall) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!h.free(x, y, z)) continue;
            h.set(x, y, z, slab(h.look.slab(), true));
            boolean rim = x == x0 && wall != W || x == x1 && wall != E || z == z0 && wall != N || z == z1 && wall != S;
            if (rim && h.free(x, y + 1, z)) h.set(x, y + 1, z, h.look.fence().defaultBlockState());
        }
    }

    /** Panes all round a tower room, a post left at every corner. */
    private static void lookout(HouseSketch h, Storey s, int k, int high) {
        for (int x = s.x0; x <= s.x1; x++) for (int z = s.z0; z <= s.z1; z++) {
            if (!s.edge(x, z)) continue;
            boolean corner = (!s.shape.in(x + 1, z) || !s.shape.in(x - 1, z)) && (!s.shape.in(x, z + 1) || !s.shape.in(x, z - 1));
            if (corner) continue;
            for (int y = s.y0 + k; y < s.y0 + k + high; y++) if (!h.free(x, y, z)) h.set(x, y, z, Blocks.GLASS_PANE.defaultBlockState());
        }
    }

    /** A narrow window two high in a round or square tower's side, if there is open air before it. */
    private static void slit(HouseSketch h, int x, int y, int z, Direction out) {
        for (int k = 0; k < 2; k++) if (!h.free(x + out.getStepX(), y + k, z + out.getStepZ()) || h.free(x, y + k, z)) return;
        for (int k = 0; k < 2; k++) h.set(x, y + k, z, Blocks.GLASS_PANE.defaultBlockState());
        int fx = x + out.getStepX(), fz = z + out.getStepZ();
        h.put(fx, y - 1, fz, h.shelf(out.getOpposite(), true));
        h.put(fx, y + 2, fz, slab(h.look.slab(), false));
    }

    private static void glazeAll(HouseSketch h, Storey s, int k, int high, boolean shutters, boolean shelf) {
        for (Direction d : new Direction[]{N, E, S, W}) h.glaze(s, d, k, high, shutters, shelf && d != S);
    }

    /** Lanterns by a door in a north wall. */
    private static void doorLamps(HouseSketch h, int x, int y, int z) {
        for (int i = -1; i <= 1; i += 2) if (h.free(x + i * 2, y + 1, z - 1) && h.free(x + i * 2, y, z - 1)) {
            h.set(x + i * 2, y + 1, z - 1, h.shelf(S, true));
            h.set(x + i * 2, y, z - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    private static void overgrow(HouseSketch h, double much, int top) {
        if (!h.look.damp()) return;
        for (int x = -1; x <= h.w; x++) for (int z = -1; z <= h.d; z++) for (Direction out : new Direction[]{N, E, S, W}) {
            double p = h.patch(x, 0, z, 2.4, 271);
            if (p < 1 - much) continue;
            int y = Math.min(top, 4 + (int) (h.hash(x, 0, z, 273) * (top - 3)));
            while (y > 2 && !(h.free(x, y, z) && h.full(x - out.getStepX(), y, z - out.getStepZ()))) y--;
            if (y <= 2 || h.inside(x, y, z)) continue;
            if (h.hash(x, 2, z, 279) < 0.3) h.set(x, y--, z, h.look.bush());
            h.ivy(x, y, z, out, 1 + (int) (h.hash(x, 1, z, 277) * 6));
        }
    }

    // ------------------------------------------------------------------ the houses

    /** A stair tower ending in a wide lantern room, in the corner of a jettied house. */
    private static void lanternstair(HouseSketch h) {
        Layer main = roof(h, 2), cap = h.new Layer(h.look.slate()), porch = h.new Layer(h.look.slate());
        Storey hall = h.room(4, 5, 14, 13, 1, 5, Style.STONE, 0);
        Storey upper = h.room(3, 4, 15, 14, 6, 5, Style.FRAME, 1);
        Roof r = main.gable(2, 3, 16, 15, 11, true, TALL, 0);
        Storey loft = h.attic(3, 4, 15, 14, 11, r, Style.FRAME, 1);
        h.round(4, 4, 3.3, 1, 5, Style.STONE, 3, null);
        h.round(4, 4, 3.3, 6, 14, Style.PLASTER, 3, null).noFloor();
        Storey lamp = h.round(4, 4, 4.3, 20, 5, Style.FRAME, 3, null);
        cap.cone(4, 4, 5.4, 25, SPIRE);
        h.dormer(main, 11, 5, N, 12, 4, 4);
        h.dormer(main, 7, 13, S, 12, 4, 4);
        h.dormer(main, 12, 13, S, 12, 4, 4);
        hood(h, porch, 10, 4, 5);
        h.raise();
        h.dormerWindows();
        h.spiral(4, 4, disc(4, 4, 2.3), 1, 20, 0, 1);
        h.doorway(5, 1, 7);
        h.doorway(7, 6, 5);
        h.door(10, 1, 5, N);
        h.steps(10, 5, N, 1);
        hoodProps(h, 10, 3, 5);
        glazeAll(h, hall, 2, 2, false, false);
        glazeAll(h, upper, 2, 2, true, true);
        h.glaze(loft, E, 2, 3, false, false);
        h.glaze(loft, W, 2, 3, false, false);
        for (int y = 5; y < 18; y += 5) {
            slit(h, 1, y, 4, W);
            slit(h, 4, y + 2, 1, N);
        }
        lookout(h, lamp, 2, 2);
        h.chimney(11, 14, 2, 0, 23);
        h.hearth(11, 1, 12, N, 6);
        h.flight(8, 9, E, 6, 5);
        HouseFittings.furnish(h, hall, Kind.HALL, 0, 0, 0, 10, 99);
        HouseFittings.furnish(h, hall, Kind.KITCHEN, 0, 11, 0, 99, 99);
        HouseFittings.furnish(h, upper, Kind.BEDS, 3);
        HouseFittings.furnish(h, loft, Kind.STUDY, 1);
        HouseFittings.furnish(h, lamp, Kind.LOOKOUT, 0);
        h.finial(cap, 4, 4, 3);
        h.ridgeLog(main, 1, 17, 9, true);
        doorLamps(h, 10, 3, 5);
        h.logPile(16, 7, 4, false, 2);
        overgrow(h, 0.3, 12);
        h.yard(8, 10, 3);
        h.hedge(8, true, 0.5);
    }

    /** Small and top-heavy: a stone room, a timber floor standing out over it and a roof taller than both. */
    private static void broadeave(HouseSketch h) {
        Layer main = roof(h, 2), low = h.new Layer(h.look.slate()), dorm = main;
        Storey hall = h.room(4, 5, 13, 11, 2, 5, Style.WORN, 0);
        Storey side = h.room(13, 5, 17, 10, 2, 4, Style.BOARDS, 0);
        Storey upper = h.room(2, 3, 14, 13, 7, 5, Style.BOARDS, 1);
        Roof r = main.gable(1, 2, 15, 14, 12, true, TALL, 0);
        Storey attic = h.attic(2, 3, 14, 13, 12, r, Style.FRAME, 1);
        Storey loft = h.attic(3, 5, 13, 11, 17, r, Style.FRAME, 1);
        low.lean(15, 4, 18, 11, 6, W, LOW);
        h.dormer(dorm, 5, 4, N, 13, 4, 4);
        h.dormer(dorm, 11, 4, N, 13, 4, 4);
        h.dormer(dorm, 8, 12, S, 13, 4, 4);
        h.raise();
        h.dormerWindows();
        for (int x = 3; x <= 13; x += 2) h.prop(x, 6, 3, S);
        h.door(9, 2, 5, N);
        h.steps(9, 5, N, 2);
        h.doorway(13, 2, 8);
        glazeAll(h, hall, 2, 2, true, true);
        glazeAll(h, side, 2, 1, false, true);
        glazeAll(h, upper, 2, 2, true, true);
        h.glaze(attic, E, 2, 2, false, true);
        h.glaze(attic, W, 2, 2, false, true);
        h.window(14, 19, 8, E, 1, 2, false, false);
        h.window(2, 19, 8, W, 1, 2, false, false);
        h.chimney(6, 13, 2, 0, 26);
        h.chimney(6, 12, 2, 0, 6);
        h.hearth(7, 2, 10, N, 7);
        h.flight(5, 7, S, 2, 5);
        h.flight(12, 8, W, 7, 5);
        h.flight(3, 8, E, 12, 5);
        HouseFittings.furnish(h, hall, Kind.HALL, 0);
        HouseFittings.furnish(h, side, Kind.KITCHEN, 0);
        HouseFittings.furnish(h, upper, Kind.BEDS, 2);
        HouseFittings.furnish(h, attic, Kind.STUDY, 1);
        HouseFittings.furnish(h, loft, Kind.STORE, 0);
        h.ridgeLog(main, 0, 16, 8, true);
        h.barrels(15, 0, 4, 1);
        overgrow(h, 0.25, 10);
        h.yard(9, 9, 3);
        h.hedge(9, true, 0.6);
    }

    /** A needle of a roof with two tall chimneys, a porch bay on posts, and low sheds leaning on both sides. */
    private static void crookridge(HouseSketch h) {
        Layer main = h.new Layer(h.look.slate()), low = h.new Layer(h.look.slate());
        Storey hall = h.room(4, 5, 14, 13, 2, 5, Style.STONE, 0);
        Storey shed = h.room(1, 7, 4, 12, 2, 4, Style.BOARDS, 0);
        Storey upper = h.room(3, 4, 15, 14, 7, 4, Style.FRAME, 1);
        Roof r = main.gable(2, 3, 16, 15, 11, true, NEEDLE, 0);
        Storey attic = h.attic(3, 4, 15, 14, 11, r, Style.BOARDS, 1);
        Storey loft = h.attic(4, 6, 14, 12, 16, r, Style.BOARDS, 1);
        h.room(7, 1, 11, 5, 1, 6, Style.OPEN, 0).noFloor();
        Storey bay = h.room(7, 1, 11, 5, 7, 4, Style.FRAME, 2);
        Roof b = main.gable(6, 0, 12, 9, 11, false, TALL, 0);
        h.attic(7, 1, 11, 8, 11, b, Style.FRAME, 2).joined();
        low.lean(0, 6, 2, 13, 6, E, LOW);
        h.dormer(main, 14, 5, N, 13, 3, 4);
        h.dormer(main, 6, 13, S, 13, 3, 4);
        h.dormer(main, 12, 13, S, 13, 3, 4);
        h.raise();
        h.dormerWindows();
        h.door(9, 2, 5, N);
        h.steps(9, 5, N, 2);
        h.doorway(4, 2, 10);
        for (int x = 8; x <= 10; x++) h.doorway(x, 7, 5);
        glazeAll(h, hall, 2, 2, true, false);
        glazeAll(h, shed, 2, 1, false, false);
        glazeAll(h, upper, 2, 2, false, true);
        glazeAll(h, bay, 2, 2, false, true);
        h.window(9, 13, 1, N, 1, 2, false, false);
        for (Storey a : new Storey[]{attic, loft}) {
            h.glaze(a, E, 2, 2, false, false);
            h.glaze(a, W, 2, 2, false, false);
        }
        h.chimney(5, 14, 2, 0, 31);
        h.hearth(6, 2, 12, N, 7);
        h.chimney(15, 9, 2, 0, 21);
        h.flight(12, 7, S, 2, 5);
        h.flight(7, 9, E, 7, 4);
        h.flight(12, 10, W, 11, 5);
        HouseFittings.furnish(h, hall, Kind.HALL, 0);
        HouseFittings.furnish(h, shed, Kind.STORE, 0);
        HouseFittings.furnish(h, upper, Kind.BEDS, 3);
        HouseFittings.furnish(h, bay, Kind.SITTING, 0);
        HouseFittings.furnish(h, attic, Kind.STUDY, 1);
        HouseFittings.furnish(h, loft, Kind.STORE, 0);
        h.crest(main, 2, 16, 9, true);
        h.barrels(6, 0, 3, 1);
        h.barrels(5, 0, 3, 2);
        overgrow(h, 0.3, 9);
        h.yard(9, 9, 3);
        h.hedge(9, true, 0.4);
    }

    /** Three roofs on top of each other, each a skirt round the storey above it. */
    private static void threeskirt(HouseSketch h) {
        Layer first = h.new Layer(h.look.slate()), second = h.new Layer(h.look.slate()), top = h.new Layer(h.look.slate()), porch = h.new Layer(h.look.slate());
        Storey hall = h.room(4, 4, 16, 16, 1, 5, Style.PLASTER, 0);
        Storey mid = h.room(6, 6, 14, 14, 6, 6, Style.FRAME, 1);
        Storey high = h.room(6, 6, 14, 14, 12, 6, Style.FRAME, 1);
        first.hip(2, 2, 18, 18, 6, SKIRT, 4);
        second.hip(4, 4, 16, 16, 12, SKIRT, 2);
        Roof r = top.gable(5, 5, 15, 15, 18, true, TALL, 2);
        Storey attic = h.attic(6, 6, 14, 14, 18, r, Style.BOARDS, 1);
        Roof p = porch.gable(7, 0, 13, 4, 5, false, HOUSE, 0);
        h.attic(8, 1, 12, 3, 4, p, Style.OPEN, 0).noFloor();
        h.raise();
        for (int x = 2; x <= 18; x += 4) for (int z = 2; z <= 18; z += 16) if (z != 2 || x < 7 || x > 13) h.box(x, 1, z, x, 5, z, h.look.post());
        for (int z = 6; z <= 14; z += 4) for (int x = 2; x <= 18; x += 16) h.box(x, 1, z, x, 5, z, h.look.post());
        for (int x = 6; x <= 14; x += 8) for (int z = 6; z <= 14; z += 8) h.box(x, 2, z, x, 5, z, h.look.post());
        for (int x = 8; x <= 12; x += 4) h.box(x, 1, 1, x, 4, 1, h.look.post());
        for (int x = 9; x <= 11; x++) h.put(x, 5, 1, along(h.look.beam(), E));
        h.door(10, 1, 4, N);
        h.steps(10, 4, N, 1);
        h.door(10, 1, 16, S);
        h.steps(10, 16, S, 1);
        glazeAll(h, hall, 2, 2, false, true);
        glazeAll(h, mid, 4, 2, false, false);
        glazeAll(h, high, 3, 2, false, false);
        h.window(9, 20, 6, N, 3, 2, false, false);
        h.window(14, 20, 10, E, 1, 2, false, false);
        h.window(6, 20, 10, W, 1, 2, false, false);
        h.chimney(4, 9, 2, 0, 24);
        h.hearth(6, 1, 9, E, 6);
        h.flight(13, 7, S, 1, 5);
        h.flight(13, 13, W, 6, 6);
        h.flight(7, 8, E, 12, 6);
        HouseFittings.furnish(h, hall, Kind.HALL, 0, 5, 5, 11, 15);
        HouseFittings.furnish(h, hall, Kind.KITCHEN, 0, 12, 5, 15, 15);
        HouseFittings.furnish(h, mid, Kind.BEDS, 2);
        HouseFittings.furnish(h, high, Kind.BEDS, 1);
        HouseFittings.furnish(h, attic, Kind.STUDY, 0);
        h.crest(top, 7, 13, 10, true);
        h.lamp(5, 5, 3);
        h.lamp(15, 5, 3);
        overgrow(h, 0.18, 6);
        h.yard(10, 10, 2);
    }

    /** Low and broad, its plaster half gone, sheds leaning on it and a watch room pushed up through the roof. */
    private static void mosswain(HouseSketch h) {
        Layer main = h.new Layer(h.look.slate()), low = h.new Layer(h.look.slate()), up = h.new Layer(h.look.slate());
        Storey hall = h.room(4, 5, 16, 15, 1, 5, Style.WORN, 0);
        Roof r = main.gable(2, 4, 18, 17, 6, false, EVEN, 0);
        Storey attic = h.attic(4, 5, 16, 15, 6, r, Style.BOARDS, 1);
        h.room(7, 8, 13, 14, 10, 4, Style.WORN, 2).noFloor();
        Storey watch = h.room(7, 8, 13, 14, 14, 4, Style.PLASTER, 3);
        up.gable(6, 7, 14, 15, 18, true, HOUSE, 0);
        Storey shed = h.room(16, 8, 20, 14, 1, 4, Style.BOARDS, 0);
        low.lean(18, 7, 21, 15, 5, W, LOW);
        low.lean(0, 6, 3, 14, 5, E, LOW);
        low.lean(6, 2, 14, 4, 4, S, LOW);
        h.raise();
        for (int z = 7; z <= 13; z += 3) h.box(1, 1, z, 1, 5, z, h.look.post());
        for (int x = 7; x <= 13; x += 6) h.box(x, 1, 3, x, 4, 3, h.look.post());
        h.door(10, 1, 5, N);
        h.steps(10, 5, N, 1);
        h.doorway(16, 1, 11);
        glazeAll(h, hall, 2, 2, true, false);
        glazeAll(h, shed, 2, 1, false, true);
        h.glaze(attic, N, 2, 2, true, true);
        h.glaze(attic, S, 2, 2, true, false);
        glazeAll(h, watch, 2, 2, false, false);
        h.chimney(4, 15, 2, 0, 16);
        h.hearth(5, 1, 14, N, 6);
        h.flight(14, 7, S, 1, 5);
        h.flight(11, 6, S, 6, 8);
        HouseFittings.furnish(h, hall, Kind.HALL, 0, 5, 6, 10, 14);
        HouseFittings.furnish(h, hall, Kind.KITCHEN, 0, 11, 6, 15, 14);
        HouseFittings.furnish(h, shed, Kind.STORE, 0);
        HouseFittings.furnish(h, attic, Kind.BEDS, 3);
        HouseFittings.furnish(h, watch, Kind.LOOKOUT, 1);
        h.logPile(3, 7, 6, false, 3);
        h.barrels(2, 0, 13, 1);
        h.barrels(3, 0, 13, 2);
        overgrow(h, 0.5, 13);
        h.yard(10, 10, 3);
        h.hedge(10, false, 0.45);
    }

    /** A long house with a windmill standing through one end of its roof and a gallery to look out from. */
    private static void threshwick(HouseSketch h) {
        Layer main = roof(h, 1), small = h.new Layer(h.look.slate()), cap = h.new Layer(h.look.slate());
        Storey hall = h.room(3, 7, 23, 15, 1, 5, Style.WORN, 0);
        Roof r = main.gable(2, 6, 24, 16, 6, true, HOUSE, 0);
        Storey attic = h.attic(3, 7, 23, 15, 6, r, Style.BOARDS, 1);
        int cx = 7, cz = 11;
        h.round(cx, cz, 5.3, 1, 5, Style.WORN, 2, null);
        h.round(cx, cz, 4.3, 6, 7, Style.PLASTER, 2, null);
        Storey deckRoom = h.round(cx, cz, 4.3, 13, 5, Style.PLASTER, 2, null);
        Storey gear = h.round(cx, cz, 3.3, 18, 7, Style.BOARDS, 2, null);
        cap.cone(cx, cz, 4.4, 25, new int[]{1, 3, 4, 3, 2});
        Storey turret = h.room(18, 13, 22, 17, 1, 14, Style.PLASTER, 2);
        small.hip(17, 12, 23, 18, 15, EVEN);
        h.dormer(main, 14, 8, N, 7, 3, 3);
        h.dormer(main, 19, 8, N, 7, 3, 3);
        h.raise();
        h.dormerWindows();
        // the gallery round the mill
        Shape rim = disc(cx, cz, 7.3), room = disc(cx, cz, 4.3);
        for (int x = cx - 7; x <= cx + 7; x++) for (int z = cz - 7; z <= cz + 7; z++) {
            if (!rim.in(x, z) || room.in(x, z)) continue;
            h.set(x, 13, z, h.look.board());
            for (int k = 14; k <= 16; k++) h.put(x, k, z, AIR);
            boolean edge = false;   // corners too, so the railing has no gaps
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) edge |= !rim.in(x + i, z + k);
            if (edge) h.set(x, 14, z, h.look.fence().defaultBlockState());
            else if ((x + z & 1) == 0 && h.free(x, 12, z)) h.set(x, 12, z, h.look.fence().defaultBlockState());
        }
        h.spiral(cx, cz, nine(cx, cz), 1, 18, 0, 1);
        h.doorway(12, 1, 11);
        h.doorway(12, 1, 10);
        h.doorway(11, 6, 11);
        h.door(cx, 13, 15, S);
        h.door(cx + 4, 13, 11, E);
        h.door(14, 1, 7, N);
        h.steps(14, 7, N, 1);
        glazeAll(h, hall, 2, 2, true, true);
        h.glaze(attic, E, 2, 2, false, true);
        slit(h, cx - 4, 15, cz, W);
        slit(h, cx - 3, 20, cz, W);
        slit(h, cx + 3, 20, cz, E);
        slit(h, cx, 20, cz + 3, S);
        for (Direction q : new Direction[]{N, E, S, W}) {
            int x = 20 + 2 * q.getStepX(), z = 15 + 2 * q.getStepZ();
            slit(h, x, 11, z, q);
            slit(h, x, 7, z, q);
        }
        h.doorway(20, 1, 13);
        // a small lookout at the top of the ladder
        for (int x = 19; x <= 21; x++) for (int z = 14; z <= 16; z++) h.set(x, 10, z, h.look.board());
        h.ladder(21, 16, N, 1, 10);
        h.set(19, 11, 16, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
        h.lamp(20, 14, 15);
        h.chimney(16, 15, 2, 0, 15);
        h.hearth(16, 1, 14, N, 6);
        h.flight(13, 13, E, 6, 0);
        HouseFittings.furnish(h, hall, Kind.HALL, 0, 13, 8, 17, 14);
        HouseFittings.furnish(h, hall, Kind.KITCHEN, 0, 18, 8, 22, 14);
        HouseFittings.furnish(h, attic, Kind.BEDS, 3);
        HouseFittings.furnish(h, deckRoom, Kind.STORE, 0);
        HouseFittings.furnish(h, gear, Kind.WORKSHOP, 0);
        HouseFittings.furnish(h, turret, Kind.STORE, 0);
        h.finial(small, 20, 15, 2);
        h.finial(cap, cx, cz, 1);
        // hay and sacks by the mill
        h.put(1, 1, 5, Blocks.HAY_BLOCK.defaultBlockState());
        h.put(2, 1, 5, Blocks.HAY_BLOCK.defaultBlockState());
        h.put(1, 2, 5, Blocks.HAY_BLOCK.defaultBlockState());
        rotor(h, cx, 23, cz - 5, true);
        for (int z = cz - 4; z <= cz - 1; z++) h.set(cx, 23, z, along(h.look.beam(), S));
        overgrow(h, 0.3, 5);
        h.yard(12, 14, 5);
        h.hedge(12, true, 0.5);
    }

    private static void rotor(HouseSketch h, int x, int y, int z, boolean sails) {
        h.set(x, y, z, (sails ? ModMill.WINDMILL_SAILS.get() : ModMill.WATER_WHEEL.get()).defaultBlockState().setValue(MillWheelBlock.FACING, sails ? N : E));
    }

    /** Two houses with a water wheel turning in the gap, fed by a trough from the back. */
    private static void rushwater(HouseSketch h) {
        Layer left = roof(h, 1), right = left, back = h.new Layer(h.look.slate());
        Storey mill = h.room(2, 6, 8, 14, 1, 5, Style.STONE, 0);
        Storey millUp = h.room(1, 5, 8, 15, 6, 5, Style.FRAME, 1);
        Roof lr = left.gable(0, 4, 9, 16, 11, false, HOUSE, 0);
        Storey millLoft = h.attic(1, 5, 8, 15, 11, lr, Style.BOARDS, 1);
        Storey hall = h.room(12, 5, 20, 14, 1, 5, Style.PLASTER, 0);
        Storey up = h.room(12, 4, 21, 15, 6, 5, Style.FRAME, 1);
        Roof rr = right.gable(11, 3, 22, 16, 11, false, TALL, 0);
        Storey loft = h.attic(12, 4, 21, 15, 11, rr, Style.FRAME, 1);
        Storey link = h.room(8, 10, 12, 14, 1, 5, Style.STONE, 0);
        Storey linkUp = h.room(8, 10, 12, 14, 6, 5, Style.BOARDS, 0);
        back.lean(9, 9, 11, 15, 11, S, LOW);
        h.raise();
        // the pool under the wheel, the trough over it and the fall in front
        for (int x = 9; x <= 11; x++) for (int z = 0; z <= 9; z++) {
            h.set(x, -1, z, h.stone(x, -1, z));
            h.set(x, 0, z, z == 0 || z == 9 ? h.stone(x, 0, z) : Blocks.WATER.defaultBlockState());
        }
        for (int z = 1; z <= 9; z++) {
            for (int x = 9; x <= 11; x++) h.set(x, x == 10 ? 9 : 10, z, x == 10 ? h.look.board() : slab(h.look.slab(), false));
            h.set(10, 10, z, z >= 2 ? Blocks.WATER.defaultBlockState() : AIR);
        }
        h.set(10, 9, 1, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
        h.set(10, 10, 1, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        for (int y = 1; y <= 8; y++) h.set(10, y, 1, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
        for (int i = 9; i <= 11; i += 2) h.set(i, 10, 1, h.look.fence().defaultBlockState());
        rotor(h, 10, 4, 5, false);
        for (int i = 9; i <= 11; i += 2) h.set(i, 4, 5, along(h.look.beam(), E));
        h.door(16, 1, 5, N);
        h.steps(16, 5, N, 1);
        h.door(5, 1, 6, N);
        h.steps(5, 6, N, 1);
        h.doorway(12, 1, 12);
        h.doorway(8, 1, 12);
        h.doorway(12, 6, 12);
        h.doorway(8, 6, 12);
        glazeAll(h, mill, 2, 2, false, false);
        glazeAll(h, hall, 2, 2, true, true);
        glazeAll(h, millUp, 2, 2, false, true);
        glazeAll(h, up, 2, 2, true, true);
        h.glaze(linkUp, S, 2, 2, false, true);
        h.glaze(millLoft, N, 2, 2, false, false);
        h.glaze(loft, N, 2, 2, false, false);
        h.glaze(loft, S, 2, 2, false, false);
        h.chimney(19, 15, 2, 0, 24);
        h.chimney(19, 14, 2, 0, 5);
        h.hearth(18, 1, 13, N, 6);
        h.chimney(3, 15, 2, 0, 20);
        h.flight(13, 6, S, 1, 5);
        h.flight(17, 6, S, 6, 5);
        h.flight(4, 7, S, 6, 5);
        HouseFittings.furnish(h, mill, Kind.WORKSHOP, 0);
        HouseFittings.furnish(h, hall, Kind.HALL, 0);
        HouseFittings.furnish(h, link, Kind.KITCHEN, 0);
        HouseFittings.furnish(h, linkUp, Kind.SITTING, 0);
        HouseFittings.furnish(h, millUp, Kind.BEDS, 1);
        HouseFittings.furnish(h, millLoft, Kind.STORE, 0);
        HouseFittings.furnish(h, up, Kind.BEDS, 3);
        HouseFittings.furnish(h, loft, Kind.STUDY, 1);
        h.ridgeLog(right, 2, 17, 16, false);
        h.ridgeLog(right, 2, 17, 17, false);
        overgrow(h, 0.3, 8);
        h.yard(16, 16, 3);
        h.hedge(16, true, 0.4);
    }

    /** A house over its own gateway: a cart can drive through to the yard behind. */
    private static void underway(HouseSketch h) {
        Layer dark = h.new Layer(h.look.slate()), red = h.new Layer(h.look.clay()), spire = h.new Layer(h.look.slate());
        h.room(1, 5, 10, 14, 0, 7, Style.STONE, 0);
        Storey over = h.room(0, 4, 12, 15, 7, 4, Style.FRAME, 1);
        dark.gable(-1, 3, 12, 16, 11, true, HOUSE, 0);
        Storey hall = h.room(12, 6, 23, 15, 1, 6, Style.PLASTER, 0);
        Storey up = h.room(12, 5, 24, 16, 7, 5, Style.BOARDS, 1);
        Roof r = red.gable(11, 4, 25, 17, 12, true, TALL, 0);
        Storey loft = h.attic(12, 5, 24, 16, 12, r, Style.FRAME, 1);
        Storey entry = h.room(9, 2, 15, 8, 1, 6, Style.STONE, 2);
        Storey stair = h.room(9, 2, 15, 8, 7, 9, Style.PLASTER, 2);
        Storey top = h.room(8, 1, 16, 9, 16, 5, Style.FRAME, 3);
        spire.hip(7, 0, 17, 10, 21, SPIRE);
        h.dormer(red, 20, 6, N, 13, 4, 4);
        h.dormer(red, 16, 15, S, 13, 4, 4);
        h.dormer(red, 21, 15, S, 13, 4, 4);
        h.raise();
        h.dormerWindows();
        // the way through: five wide, rounded off at the top
        for (int z = 5; z <= 14; z++) for (int x = 1; x <= 10; x++) {
            boolean way = x >= 2 && x <= 6;
            for (int y = 1; y <= 6; y++) if (!way || y == 6) h.set(x, y, z, h.stone(x, y, z));
            if (way) {
                for (int y = 1; y <= 5; y++) h.set(x, y, z, AIR);
                h.set(x, 0, z, h.hash(x, 0, z, 281) < 0.6 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
            }
        }
        for (int z = 5; z <= 14; z++) {
            h.set(2, 5, z, stair(h.look.stoneStairs(), W, true));
            h.set(6, 5, z, stair(h.look.stoneStairs(), E, true));
        }
        h.lamp(4, 5, 7);
        h.lamp(4, 5, 12);
        h.door(12, 1, 2, N);
        h.steps(12, 2, N, 1);
        h.doorway(13, 1, 8);
        h.doorway(14, 1, 8);
        h.doorway(13, 7, 8);
        h.doorway(12, 7, 12);
        h.doorway(12, 7, 13);
        h.door(18, 1, 15, S);
        h.steps(18, 15, S, 1);
        h.spiral(12, 5, nine(12, 5), 7, 16, 0, 1);
        glazeAll(h, hall, 2, 2, true, true);
        glazeAll(h, over, 2, 1, false, true);
        glazeAll(h, up, 2, 2, true, true);
        h.glaze(loft, E, 2, 3, false, false);
        glazeAll(h, top, 2, 2, false, false);
        slit(h, 12, 11, 2, N);
        slit(h, 9, 13, 5, W);
        slit(h, 15, 13, 5, E);
        h.chimney(2, 15, 2, 0, 21);
        h.chimney(22, 15, 2, 0, 26);
        h.hearth(22, 1, 14, N, 7);
        h.flight(16, 13, E, 1, 6);
        h.flight(21, 10, W, 7, 5);
        HouseFittings.furnish(h, entry, Kind.SITTING, 0);
        HouseFittings.furnish(h, hall, Kind.HALL, 0);
        HouseFittings.furnish(h, over, Kind.BEDS, 2);
        HouseFittings.furnish(h, up, Kind.BEDS, 2);
        HouseFittings.furnish(h, stair, Kind.STUDY, 0);
        HouseFittings.furnish(h, loft, Kind.WORKSHOP, 1);
        HouseFittings.furnish(h, top, Kind.LOOKOUT, 0);
        h.finial(spire, 12, 5, 3);
        overgrow(h, 0.3, 10);
        h.yard(12, 12, 0);
        h.hedge(12, true, 0.4);
    }

    /** For the cold forests: a square tower with snow on its roofs, lodge rooms on both sides and a gabled porch. */
    private static void rimehearth(HouseSketch h) {
        Layer spire = h.new Layer(h.look.slate()).snowy(), wings = h.new Layer(h.look.slate()).snowy(), porch = h.new Layer(h.look.slate()).snowy();
        Storey hall = h.room(7, 6, 13, 12, 1, 5, Style.STONE, 2), t1 = h.room(7, 6, 13, 12, 6, 5, Style.STONE, 2), t2 = h.room(7, 6, 13, 12, 11, 5, Style.PLASTER, 2);
        Storey top = h.room(6, 5, 14, 13, 16, 5, Style.BOARDS, 3);
        spire.hip(5, 4, 15, 14, 21, SPIRE);
        Storey east = h.room(13, 8, 18, 15, 1, 5, Style.STONE, 0), eastUp = h.room(12, 7, 19, 16, 6, 5, Style.BOARDS, 1);
        Roof er = wings.gable(11, 6, 20, 17, 11, false, HOUSE, 0);
        Storey eastLoft = h.attic(12, 7, 19, 16, 11, er, Style.BOARDS, 1);
        Storey west = h.room(2, 7, 7, 13, 1, 5, Style.STONE, 0), westUp = h.room(1, 6, 7, 14, 6, 5, Style.FRAME, 1);
        Roof wr = wings.gable(0, 5, 8, 15, 11, false, HOUSE, 0);
        h.attic(1, 6, 7, 14, 11, wr, Style.FRAME, 1).noFloor();
        Roof p = porch.gable(7, 1, 13, 6, 5, false, HOUSE, 0);
        h.attic(8, 2, 12, 5, 4, p, Style.OPEN, 0).noFloor();
        h.raise();
        for (int x = 8; x <= 12; x += 4) h.box(x, 1, 2, x, 4, 2, h.look.post());
        for (int x = 9; x <= 11; x++) h.put(x, 5, 2, along(h.look.beam(), E));
        h.spiral(10, 9, nine(10, 9), 1, 16, 4, 1);
        h.door(10, 1, 6, N);
        h.steps(10, 6, N, 1);
        for (int y = 1; y <= 6; y += 5) {
            h.doorway(13, y, 10);
            h.doorway(7, y, 10);
        }
        glazeAll(h, east, 2, 2, false, false);
        glazeAll(h, west, 2, 2, false, false);
        glazeAll(h, eastUp, 2, 2, true, true);
        glazeAll(h, westUp, 2, 2, true, true);
        h.glaze(eastLoft, N, 2, 2, false, false);
        h.glaze(eastLoft, S, 2, 2, false, false);
        glazeAll(h, t2, 2, 2, false, false);
        glazeAll(h, top, 2, 2, false, true);
        h.chimney(16, 15, 2, 0, 20);
        h.hearth(16, 1, 14, N, 6);
        h.flight(17, 9, S, 6, 5);
        HouseFittings.furnish(h, hall, Kind.STORE, 0);
        HouseFittings.furnish(h, east, Kind.HALL, 0);
        HouseFittings.furnish(h, west, Kind.KITCHEN, 0);
        HouseFittings.furnish(h, eastUp, Kind.BEDS, 2);
        HouseFittings.furnish(h, westUp, Kind.BEDS, 2);
        HouseFittings.furnish(h, eastLoft, Kind.STORE, 0);
        HouseFittings.furnish(h, t1, Kind.SITTING, 0);
        HouseFittings.furnish(h, t2, Kind.STUDY, 0);
        HouseFittings.furnish(h, top, Kind.LOOKOUT, 1);
        h.finial(spire, 10, 9, 3);
        h.ridgeLog(wings, 5, 18, 15, false);
        h.ridgeLog(wings, 5, 18, 16, false);
        h.ridgeLog(wings, 4, 16, 4, false);
        h.logPile(1, 15, 5, true, 2);
        h.yard(10, 10, 1);
        for (int x = 0; x < h.w; x++) for (int z = 0; z < h.d; z++) if (h.patch(x, 1, z, 3, 283) > 0.5 && h.get(x, 0, z).is(Blocks.GRASS_BLOCK) && h.free(x, 1, z)) {
            h.set(x, 0, z, Blocks.GRASS_BLOCK.defaultBlockState().setValue(SnowyDirtBlock.SNOWY, true));
            h.set(x, 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + (int) (h.hash(x, 1, z, 285) * 3)));
        }
    }

    /** Two round towers, one on a crag, with a bridge between them. */
    private static void twinspire(HouseSketch h) {
        Layer a = h.new Layer(h.look.slate()), b = h.new Layer(h.look.slate()), c = h.new Layer(h.look.slate());
        int ax = 7, az = 13, bx = 18, bz = 9;
        Storey a0 = h.round(ax, az, 4.3, 9, 5, Style.PLASTER, 1, null), a1 = h.round(ax, az, 4.3, 14, 5, Style.PLASTER, 1, null);
        Storey a2 = h.round(ax, az, 5.3, 19, 5, Style.FRAME, 1, null);
        a.cone(ax, az, 6.4, 24, SPIRE);
        Storey b0 = h.round(bx, bz, 5.3, 1, 8, Style.WORN, 1, null), b1 = h.round(bx, bz, 6.3, 9, 5, Style.FRAME, 1, null);
        b.cone(bx, bz, 7.4, 14, EVEN);
        Storey b2 = h.round(bx, bz, 2.3, 18, 3, Style.OPEN, 2, null).noFloor();
        c.cone(bx, bz, 3.4, 21, SPIRE);
        h.raise();
        // the crag: stacked stone, steep, moss on its ledges
        for (int x = 0; x < h.w; x++) for (int z = 0; z < h.d; z++) {
            double dist = Math.hypot(x - ax, (z - az) * 0.95), top = 9.4 - Math.max(0, dist - 5) * 3.6 + 3.2 * (h.patch(x, 0, z, 3.2, 291) - 0.5) * Math.min(1, dist / 5);
            if (dist < 4.9) top = 8;
            for (int y = 0; y <= Math.min(8, top); y++) if (h.free(x, y, z)) {
                double p = h.patch(x, y, z, 3.0, 293);
                boolean ledge = y + 1 > Math.min(8, top);
                h.set(x, y, z, (ledge && p > 0.42 && h.look.damp() ? Blocks.MOSS_BLOCK : p < 0.4 ? Blocks.STONE : p < 0.55 ? Blocks.ANDESITE : p < 0.66 ? Blocks.TUFF : Blocks.COBBLESTONE).defaultBlockState());
            }
        }
        h.spiral(ax, az, nine(ax, az), 9, 19, 0, 1);
        h.spiral(bx, bz, nine(bx, bz), 1, 9, 4, 1);
        // the bridge
        h.doorway(11, 9, 12);
        h.doorway(12, 9, 11);
        for (int x = 11; x <= 13; x++) for (int z = 10; z <= 12; z++) {
            if (b1.shape.in(x, z) && !b1.edge(x, z) || a0.shape.in(x, z) && !a0.edge(x, z)) continue;
            h.set(x, 9, z, along(h.look.beam(), E));
            if (z == 11) for (int y = 10; y <= 11; y++) h.set(x, y, z, AIR);
        }
        h.set(11, 10, 11, AIR);
        h.set(11, 11, 11, AIR);
        h.set(11, 10, 12, h.look.fence().defaultBlockState());
        h.set(11, 11, 12, AIR);
        for (int y = 10; y <= 11; y++) h.set(ax + 4, y, az - 1, AIR);
        h.door(bx, 1, bz - 5, N);
        h.steps(bx, bz - 5, N, 1);
        for (int y = 11; y <= 16; y += 5) for (Direction q : new Direction[]{N, S, W}) slit(h, ax + 4 * q.getStepX(), y, az + 4 * q.getStepZ(), q);
        for (Direction q : new Direction[]{E, S, W}) slit(h, bx + 5 * q.getStepX(), 4, bz + 5 * q.getStepZ(), q);
        lookout(h, a2, 2, 2);
        lookout(h, b1, 2, 2);
        for (int y = 10; y <= 11; y++) for (int z = 10; z <= 12; z += 2) if (h.solid(12, y, z)) h.set(12, y, z, h.plaster(12, y, z));
        h.doorway(12, 9, 11);
        HouseFittings.furnish(h, b0, Kind.HALL, 0);
        HouseFittings.furnish(h, b1, Kind.BEDS, 2);
        HouseFittings.furnish(h, a0, Kind.KITCHEN, 0);
        HouseFittings.furnish(h, a1, Kind.BEDS, 2);
        HouseFittings.furnish(h, a2, Kind.STUDY, 0);
        h.finial(a, ax, az, 4);
        h.finial(c, bx, bz, 3);
        h.lamp(bx, 20, bz);
        overgrow(h, 0.35, 12);
        h.yard(18, 18, 2);
    }

    /** The big one: long roof with crested ridge, a front gable, a square tower and a porch. */
    private static void gildenmoor(HouseSketch h) {
        Layer main = h.new Layer(h.look.slate()), spire = h.new Layer(h.look.slate()), low = h.new Layer(h.look.slate());
        Storey hall = h.room(6, 8, 25, 18, 1, 6, Style.STONE, 0);
        Storey up = h.room(5, 7, 26, 19, 7, 5, Style.FRAME, 1);
        Roof r = main.gable(4, 6, 27, 20, 12, true, TALL, 4);
        Storey attic = h.attic(5, 7, 26, 19, 12, r, Style.FRAME, 1);
        Storey bay = h.room(17, 4, 24, 9, 1, 6, Style.STONE, 1).joined(), bayUp = h.room(16, 3, 25, 9, 7, 5, Style.FRAME, 2).joined();
        Roof br = main.gable(15, 2, 26, 13, 12, false, TALL, 0);
        Storey bayTop = h.attic(16, 3, 25, 12, 12, br, Style.FRAME, 2).joined();
        Storey t0 = h.room(3, 3, 9, 9, 1, 6, Style.STONE, 3), t1 = h.room(3, 3, 9, 9, 7, 5, Style.STONE, 3), t2 = h.room(3, 3, 9, 9, 12, 7, Style.PLASTER, 3);
        Storey t3 = h.room(2, 2, 10, 10, 19, 5, Style.FRAME, 4);
        spire.hip(1, 1, 11, 11, 24, SPIRE);
        low.lean(10, 4, 16, 7, 5, S, LOW);
        h.dormer(main, 13, 8, N, 13, 4, 4);
        for (int x = 9; x <= 22; x += 6) h.dormer(main, x + 1, 18, S, 13, 4, 4);
        h.raise();
        h.dormerWindows();
        for (int x = 11; x <= 15; x += 4) h.box(x, 1, 4, x, 4, 4, h.look.post());
        h.door(13, 1, 8, N);
        h.steps(13, 8, N, 1);
        h.spiral(6, 6, nine(6, 6), 1, 19, 0, 1);
        h.doorway(9, 1, 8 + 0);
        h.doorway(8, 1, 9);
        h.doorway(8, 7, 9);
        h.doorway(8, 12, 9);
        h.door(20, 1, 18, S);
        h.steps(20, 18, S, 1);
        glazeAll(h, hall, 2, 3, false, false);
        glazeAll(h, bay, 2, 3, false, true);
        glazeAll(h, up, 2, 2, true, true);
        glazeAll(h, bayUp, 2, 2, true, true);
        h.glaze(bayTop, N, 2, 3, false, true);
        glazeAll(h, t0, 2, 2, false, false);
        glazeAll(h, t1, 2, 2, false, false);
        glazeAll(h, t2, 3, 3, true, true);
        glazeAll(h, t3, 2, 2, false, true);
        h.chimney(11, 18, 3, 0, 27);
        h.hearth(12, 1, 17, N, 7);
        h.chimney(26, 12, 2, 0, 24);
        h.flight(15, 13, E, 1, 6);
        h.flight(21, 13, W, 7, 5);
        HouseFittings.furnish(h, hall, Kind.HALL, 0, 6, 8, 15, 17);
        HouseFittings.furnish(h, hall, Kind.KITCHEN, 0, 16, 8, 25, 17);
        HouseFittings.furnish(h, bay, Kind.STUDY, 0);
        HouseFittings.furnish(h, up, Kind.BEDS, 4);
        HouseFittings.furnish(h, bayUp, Kind.SITTING, 1);
        HouseFittings.furnish(h, attic, Kind.WORKSHOP, 1);
        HouseFittings.furnish(h, attic, Kind.STORE, 0, 18, 0, 99, 99);
        HouseFittings.furnish(h, t0, Kind.STORE, 0);
        HouseFittings.furnish(h, t1, Kind.STUDY, 0);
        HouseFittings.furnish(h, t2, Kind.SITTING, 0);
        HouseFittings.furnish(h, t3, Kind.LOOKOUT, 0);
        h.crest(main, 8, 23, 13, true);
        h.finial(spire, 6, 6, 3);
        overgrow(h, 0.25, 11);
        h.yard(14, 13, 3);
        h.hedge(14, false, 0.55);
    }

    /** White and even, with a glasshouse at one end and a garden of hedges round a fountain before it. */
    private static void whitlow(HouseSketch h) {
        BlockState[] white = {Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState()};
        BlockState[] base = {Blocks.POLISHED_DIORITE.defaultBlockState(), Blocks.POLISHED_DIORITE.defaultBlockState(), Blocks.CALCITE.defaultBlockState()};
        Look l = h.look;
        h.look = new Look(Blocks.QUARTZ_PILLAR.defaultBlockState(), Blocks.QUARTZ_BRICKS.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.QUARTZ_STAIRS,
                Blocks.QUARTZ_SLAB, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_DOOR, l.floor(), white, base, Blocks.QUARTZ_STAIRS, Blocks.QUARTZ_SLAB,
                Blocks.DIORITE_WALL, l.slate(), l.clay(), l.damp(), l.bush(), l.flowerA(), l.flowerB(), l.grass());
        Layer main = h.new Layer(h.look.slate()), west = h.new Layer(h.look.slate()), cone = h.new Layer(h.look.slate());
        int[] mansard = {1, 3, 4, 4, 4, 2, 1};
        Storey hall = h.room(11, 20, 29, 31, 2, 6, Style.BOARDS, 0), up = h.room(11, 20, 29, 31, 8, 5, Style.BOARDS, 0);
        Roof r = main.hip(10, 19, 30, 32, 13, mansard);
        Storey attic = h.attic(11, 20, 29, 31, 13, r, Style.PLASTER, 0);
        Storey porch = h.room(17, 18, 23, 21, 2, 6, Style.PLASTER, 1).joined(), porchUp = h.room(17, 18, 23, 21, 8, 5, Style.PLASTER, 1).joined();
        Roof pr = main.gable(16, 17, 24, 25, 13, false, new int[]{3, 3, 3, 3}, 0);
        Storey porchTop = h.attic(17, 18, 23, 24, 13, pr, Style.PLASTER, 1).joined();
        Storey wing = h.room(2, 19, 11, 29, 2, 6, Style.BOARDS, 0), wingUp = h.room(2, 19, 11, 29, 8, 4, Style.BOARDS, 0);
        west.hip(1, 18, 11, 30, 12, EVEN);
        Storey glass = h.room(29, 22, 38, 29, 2, 5, Style.GLASS, 0);
        Storey tower = h.round(37, 20, 3.3, 2, 6, Style.PLASTER, 2, null), towerUp = h.round(37, 20, 3.3, 8, 5, Style.PLASTER, 2, null);
        cone.cone(37, 20, 4.4, 13, SPIRE);
        for (int x = 13; x <= 27; x += 4) if (x < 16 || x > 24) h.dormer(main, x, 21, N, 14, 4, 4);
        for (int x = 13; x <= 27; x += 7) h.dormer(main, x, 30, S, 14, 4, 4);
        h.raise();
        h.dormerWindows();
        // the glasshouse roof: panes of glass between white ribs
        for (int x = 29; x <= 38; x++) for (int z = 22; z <= 29; z++) {
            int i = Math.min(z - 22, 29 - z), y = 7 + i;
            if (!h.free(x, y, z) || x == 29) continue;
            h.set(x, y, z, (x - 29) % 3 == 0 ? stair(Blocks.QUARTZ_STAIRS, z < 26 ? S : N, false) : Blocks.GLASS.defaultBlockState());
            if (x == 38) for (int q = 7; q < y; q++) h.set(x, q, z, Blocks.GLASS.defaultBlockState());
        }
        h.door(20, 2, 18, N);
        for (int k = -1; k <= 1; k++) h.steps(20 + k, 18, N, 2);
        for (int x = 18; x <= 22; x++) h.doorway(x, 2, 20);
        h.doorway(11, 2, 24);
        h.doorway(11, 2, 25);
        h.doorway(11, 8, 22);
        h.doorway(29, 2, 25);
        h.doorway(29, 2, 26);
        h.doorway(36, 2, 23);
        h.doorway(37, 2, 23);
        h.door(20, 2, 31, S);
        h.steps(20, 31, S, 2);
        // a balcony on columns over the front steps
        h.door(20, 8, 18, N);
        for (int x : new int[]{17, 23}) h.box(x, 1, 15, x, 7, 15, h.look.post());
        for (int x = 16; x <= 24; x++) for (int z = 15; z <= 17; z++) h.set(x, 8, z, h.look.board());
        for (int x = 16; x <= 24; x++) for (int z = 15; z <= 17; z++) if (z == 15 || x == 16 || x == 24) h.set(x, 9, z, Blocks.DIORITE_WALL.defaultBlockState());
        for (int x : new int[]{16, 24}) h.set(x, 10, 15, Blocks.LANTERN.defaultBlockState());
        h.lamp(20, 7, 16);
        for (Storey s : new Storey[]{hall, wing, porch}) glazeAll(h, s, 2, 3, false, false);
        for (Storey s : new Storey[]{up, wingUp, porchUp}) glazeAll(h, s, 2, 2, false, true);
        h.window(20, 15, 18, N, 1, 3, false, false);
        for (int y = 4; y <= 10; y += 6) {
            slit(h, 37, y, 17, N);
            slit(h, 40, y, 20, E);
            slit(h, 34, y, 20, W);
        }
        h.flight(13, 23, S, 2, 6);
        h.flight(26, 28, N, 2, 6);
        h.flight(15, 26, E, 8, 5);
        h.spiral(37, 20, nine(37, 20), 2, 8, 0, -1);
        h.chimney(10, 27, 2, 0, 20);
        h.hearth(12, 2, 28, E, 8);
        h.chimney(28, 30, 2, 0, 25);
        h.hearth(27, 2, 30, N, 8);
        HouseFittings.furnish(h, hall, Kind.HALL, 0, 12, 21, 20, 30);
        HouseFittings.furnish(h, hall, Kind.SITTING, 0, 21, 21, 28, 30);
        HouseFittings.furnish(h, wing, Kind.KITCHEN, 0);
        HouseFittings.furnish(h, up, Kind.BEDS, 4, 12, 21, 20, 30);
        HouseFittings.furnish(h, up, Kind.STUDY, 0, 21, 21, 28, 30);
        HouseFittings.furnish(h, wingUp, Kind.BEDS, 3);
        HouseFittings.furnish(h, attic, Kind.STORE, 1);
        HouseFittings.furnish(h, tower, Kind.STORE, 0);
        HouseFittings.furnish(h, towerUp, Kind.STUDY, 0);
        garden(h, glass);
        h.finial(cone, 37, 20, 3);
        h.finial(main, 20, 17, 2);
        h.crest(main, 16, 24, 25, true);
        h.crest(main, 16, 24, 26, true);
    }

    private static void garden(HouseSketch h, Storey glass) {
        BlockState bush = h.look.bush(), grass = Blocks.GRASS_BLOCK.defaultBlockState();
        // plants under glass
        for (int x = 30; x <= 37; x++) for (int z = 23; z <= 28; z++) if (glass.inside(x, z) && (z == 23 || z == 28) && x > 30 && !(x >= 35 && z == 23)) {
            h.set(x, 2, z, grass);
            h.set(x, 3, z, (x + z) % 3 == 0 ? bush : (x & 1) == 0 ? h.look.flowerA() : h.look.flowerB());
        }
        h.lamp(33, 9, 25);
        // gravel walks: straight from the gate, across before the house and round the fountain
        int fx = 20, fz = 9;
        for (int x = 0; x < h.w; x++) for (int z = 0; z < h.d; z++) {
            if (h.get(x, 0, z) != null) continue;
            double ring = Math.hypot(x - fx, z - fz);
            boolean walk = Math.abs(x - fx) <= 1 && z < 18 || Math.abs(z - fz) <= 1 && x > 2 && x < 38 || ring < 5.6 || z >= 15 && z <= 16 && x > 2 && x < 38;
            h.set(x, 0, z, walk ? (h.hash(x, 0, z, 301) < 0.7 ? Blocks.GRAVEL : Blocks.ANDESITE).defaultBlockState() : grass);
        }
        // the fountain
        for (int x = fx - 3; x <= fx + 3; x++) for (int z = fz - 3; z <= fz + 3; z++) {
            double ring = Math.hypot(x - fx, z - fz);
            if (ring > 3.2) continue;
            boolean rim = ring > 2.2;
            h.set(x, 1, z, rim ? slabFull() : Blocks.WATER.defaultBlockState());
            h.set(x, 0, z, Blocks.POLISHED_DIORITE.defaultBlockState());
        }
        for (int y = 1; y <= 3; y++) h.set(fx, y, fz, Blocks.QUARTZ_PILLAR.defaultBlockState());
        h.set(fx, 4, fz, Blocks.WATER.defaultBlockState());
        for (Direction q : new Direction[]{N, E, S, W}) {
            h.set(fx + q.getStepX(), 4, fz + q.getStepZ(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
            for (int y = 2; y <= 3; y++) h.set(fx + q.getStepX(), y, fz + q.getStepZ(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
        }
        // four hedged beds with a fire to sit at in each front one
        for (int bx : new int[]{4, 27}) for (int bz : new int[]{2, 11}) {
            int x1 = bx + 9, z1 = bz == 2 ? 6 : 14;
            for (int x = bx; x <= x1; x++) for (int z = bz; z <= z1; z++) {
                if (!grass.equals(h.get(x, 0, z))) continue;
                boolean rim = x == bx || x == x1 || z == bz || z == z1, gap = Math.abs(2 * x - bx - x1) <= 1 && z == (bz == 2 ? z1 : bz);
                if (rim && !gap) h.set(x, 1, z, bush);
                else if (!rim && h.hash(x, 1, z, 303) < 0.4) h.set(x, 1, z, h.hash(x, 1, z, 305) < 0.5 ? h.look.flowerA() : h.look.flowerB());
            }
            if (bz != 2) continue;
            int mx = (bx + x1) / 2, mz = 4;
            for (int x = mx - 1; x <= mx + 2; x++) for (int z = mz - 1; z <= mz + 1; z++) {
                h.set(x, 0, z, Blocks.GRAVEL.defaultBlockState());
                h.set(x, 1, z, AIR);
            }
            h.set(mx, 1, mz, Blocks.CAMPFIRE.defaultBlockState());
            h.set(mx - 1, 1, mz, stair(Blocks.DARK_OAK_STAIRS, W, false));
            h.set(mx + 2, 1, mz, stair(Blocks.DARK_OAK_STAIRS, E, false));
        }
        for (int x : new int[]{17, 23}) for (int z : new int[]{2, 14}) {
            h.set(x, 1, z, Blocks.DIORITE_WALL.defaultBlockState());
            h.set(x, 2, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
            h.set(x, 3, z, Blocks.LANTERN.defaultBlockState());
        }
        for (int x = 0; x < h.w; x++) for (int z = 0; z < h.d; z++) {
            if (h.get(x, 1, z) != null || !grass.equals(h.get(x, 0, z))) continue;
            boolean rim = x == 0 || z == 0 || x == h.w - 1 || z == h.d - 1;
            if (rim) h.set(x, 1, z, bush);
            else if (h.hash(x, 1, z, 307) < 0.25) h.set(x, 1, z, h.look.grass());
        }
    }

    private static BlockState slabFull() { return Blocks.QUARTZ_SLAB.defaultBlockState(); }
}
