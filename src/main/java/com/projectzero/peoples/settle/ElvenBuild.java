package com.projectzero.peoples.settle;

import com.projectzero.peoples.People;
import com.projectzero.peoples.settle.Blueprint.Mode;
import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * How elves build (DESIGN-DOCUMENT.md §52): pale birch decks, silver skywood trim, arches of calcite grown over with
 * moss, and pointed roofs of weathered copper the green of old leaves. Nothing stands on the ground that could stand
 * in a tree.
 */
abstract class ElvenBuild extends Draw {
    static final BlockState PLANK = st(Blocks.BIRCH_PLANKS), POST = st(Blocks.STRIPPED_BIRCH_WOOD), CALCITE = st(Blocks.CALCITE),
            DIORITE = st(Blocks.POLISHED_DIORITE), MOSS = st(Blocks.MOSS_BLOCK), LEAF = leaves(Blocks.AZALEA_LEAVES), BLOSSOM = leaves(Blocks.FLOWERING_AZALEA_LEAVES),
            GLASS = st(Blocks.GLASS), LANTERN = st(Blocks.LANTERN), HANG = hanging(Blocks.LANTERN);
    static final BlockState ROOF = st(Blocks.WAXED_WEATHERED_CUT_COPPER), ROOF_OLD = st(Blocks.WAXED_OXIDIZED_CUT_COPPER), ROOF_NEW = st(Blocks.WAXED_EXPOSED_CUT_COPPER);
    private static final Block[] FLOWERS = {Blocks.AZURE_BLUET, Blocks.LILY_OF_THE_VALLEY, Blocks.PINK_TULIP, Blocks.ALLIUM, Blocks.WHITE_TULIP};

    final BlockState fence = st(ModNature.SKYWOOD_FENCE.get()), trim = st(ModNature.STRIPPED_SKYWOOD_WOOD.get());

    ElvenBuild(long seed, String town) { super(seed, town); }

    @Override
    BlockState nameStone() { return nameStone(People.ELVES); }

    static BlockState roof(int x, int y, int z) {
        int h = hash(x >> 1, y, z >> 1) % 100;
        return h < 22 ? ROOF_OLD : h < 34 ? ROOF_NEW : ROOF;
    }

    static BlockState calcite(int x, int y, int z) {
        int h = hash(x >> 1, y >> 1, z >> 1) % 100;
        return h < 12 ? MOSS : h < 34 ? DIORITE : CALCITE;
    }

    BlockState flower() { return st(FLOWERS[rnd.nextInt(FLOWERS.length)]); }

    /** A ragged cloud of leaves round a branch end. */
    void leafCloud(double x, double y, double z, double r) {
        for (int i = Mth.floor(x - r); i <= Mth.ceil(x + r); i++) for (int j = Mth.floor(y - r * 0.6); j <= Mth.ceil(y + r * 0.6); j++) for (int k = Mth.floor(z - r); k <= Mth.ceil(z + r); k++) {
            double dx = i + 0.5 - x, dy = (j + 0.5 - y) / 0.6, dz = k + 0.5 - z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > r || d > r - 1.4 && hash(i, j, k) % 100 < 40) continue;
            bp.put(i, j, k, hash(i >> 1, j >> 1, k >> 1) % 100 < 14 ? BLOSSOM : LEAF, Mode.SOFT);
        }
    }

    /** What stands in a round house. */
    enum House { HOME, BOWYER, HERBALIST, WEAVER, GROVEKEEPER, SINGER, TEAHOUSE }

    static final class Built {
        final List<BlockPos> beds = new ArrayList<>();
        BlockPos work, stand;
        /** Free places in the wall for name stones. */
        final List<BlockPos> stones = new ArrayList<>();
        float yaw;
    }

    /**
     * A round house on its own platform. {@code trunk} is the radius of a tree that grows up through the middle of it
     * (0: none). The door looks toward {@code door}; the way to it is left open on the platform's edge.
     */
    Built house(double cx, int deck, double cz, double door, House kind, double trunk) {
        Built out = new Built();
        out.yaw = yaw(door);
        int f = deck + 1;
        // the platform, its edge and its rail
        ring(cx, cz, -1, 7.6, (x, z, r, a) -> {
            bp.put(x, deck, z, r > 6.6 ? trim : PLANK, Mode.ROUND_TREE);
            boolean way = Math.abs(diff(a, door)) < 0.42;
            for (int y = f; y < f + 4; y++) bp.put(x, y, z, st(Blocks.AIR), Mode.CLEAR_TREE);
            if (r > 6.7 && !way) bp.put(x, f, z, fence);
        });
        // under it a basket of branches
        for (int k = 1; k <= 7; k++) {
            double rr = 7.0 - k * 0.86;
            int y = deck - k;
            boolean top = k == 1;
            ring(cx, cz, k < 3 ? rr - 1.6 : -1, rr, (x, z, r, a) -> bp.put(x, y, z, top ? trim : hash(x >> 1, y >> 1, z >> 1) % 5 == 0 ? st(Blocks.STRIPPED_BIRCH_LOG) : POST, Mode.SOFT));
        }
        // walls: posts, planks, a band of windows
        Room room = new Room(cx, cz, f, 4.6);
        ring(cx, cz, -1, 5.7, (x, z, r, a) -> {
            if (r <= 4.7) {
                if (r > trunk) room.open(x, z);
                return;
            }
            double off = diff(a, door);
            boolean way = Math.abs(off) < 0.26, post = Math.abs(Math.sin(4 * off + Math.PI / 2)) > 0.93;
            for (int y = f; y <= f + 4; y++) {
                if (way && y < f + 3) continue;
                BlockState s = way ? trim : post ? POST : y == f || y == f + 4 ? trim : (y == f + 1 || y == f + 2) && Math.abs(off) > 0.5 && !post ? GLASS : PLANK;
                bp.put(x, y, z, s);
            }
            if (r > 5.0 && Math.abs(off) > 0.3 && Math.abs(off) < 0.62) out.stones.add(new BlockPos(x, f + 1, z));
        });
        room.done();
        // the roof: wide eaves, then a steep point
        double[] cone = {7.0, 6.3, 5.4, 4.5, 3.6, 2.8, 2.1, 1.5, 1.0, 0.7};
        for (int k = 0; k < cone.length; k++) {
            int y = f + 4 + k;
            double outer = cone[k], inner = k == 0 ? 5.7 : cone[k] - 1.9;
            ring(cx, cz, inner, outer, (x, z, r, a) -> bp.put(x, y, z, roof(x, y, z), Mode.ROUND_TREE));
        }
        int tip = f + 4 + cone.length, mx = Mth.floor(cx), mz = Mth.floor(cz);
        if (trunk == 0) {
            bp.put(mx, tip, mz, fence);
            bp.put(mx, tip + 1, mz, fence);
            bp.put(mx, f + 6, mz, st(Blocks.CHAIN));
            bp.put(mx, f + 5, mz, st(Blocks.CHAIN));
            bp.put(mx, f + 4, mz, HANG);
        } else {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                bp.put(mx + d.getStepX() * 3, f + 4, mz + d.getStepZ() * 3, trim);
                bp.put(mx + d.getStepX() * 3, f + 3, mz + d.getStepZ() * 3, HANG);
            }
        }
        // a lantern on each side of the door, under the eaves
        for (int s = -1; s <= 1; s += 2) {
            double a = door + s * 0.36;
            bp.put(Mth.floor(cx + Math.cos(a) * 6.4), f + 3, Mth.floor(cz + Math.sin(a) * 6.4), HANG);
        }
        // keep the doorway and the way in from it free
        for (double q = 2.4; q < 5; q += 0.5) for (double w = -0.8; w <= 0.8; w += 0.8)
            room.taken(Mth.floor(cx + Math.cos(door) * q - Math.sin(door) * w), Mth.floor(cz + Math.sin(door) * q + Math.cos(door) * w));
        furnish(room, door, kind, out);
        // the doorway itself again, for people to stand in
        BlockPos in = BlockPos.containing(cx + Math.cos(door) * 3, f, cz + Math.sin(door) * 3);
        if (out.stand == null) out.stand = in;
        if (out.work == null) out.work = in;
        return out;
    }

    private void furnish(Room room, double door, House kind, Built out) {
        double back = door + Math.PI;
        BlockPos p;
        switch (kind) {
            case HOME -> {
                out.beds.add(room.bed(back - 0.7, Blocks.LIGHT_BLUE_BED));
                out.beds.add(room.bed(back + 0.7, Blocks.WHITE_BED));
                room.put(back, st(Blocks.BOOKSHELF));
                p = room.put(door - 1.2, st(Blocks.BARREL));
                room.on(p, st(Blocks.POTTED_AZURE_BLUET));
                room.put(door + 1.2, st(Blocks.CRAFTING_TABLE));
            }
            case BOWYER -> {
                out.beds.add(room.bed(back, Blocks.GREEN_BED));
                p = room.put(door - 1.3, st(Blocks.FLETCHING_TABLE));
                out.work = room.stand(p);
                room.put(door - 1.8, st(Blocks.TARGET));
                p = room.put(door + 1.3, st(Blocks.BARREL));
                room.on(p, st(Blocks.BARREL));
                room.put(door + 1.8, st(Blocks.HAY_BLOCK));
            }
            case HERBALIST -> {
                out.beds.add(room.bed(back, Blocks.LIME_BED));
                p = room.put(door - 1.3, st(Blocks.BREWING_STAND));
                out.work = room.stand(p);
                room.put(door - 1.8, st(Blocks.WATER_CAULDRON).setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
                p = room.put(door + 1.3, st(Blocks.COMPOSTER));
                p = room.put(door + 1.8, st(Blocks.MOSS_BLOCK));
                room.on(p, st(Blocks.AZALEA));
                room.on(room.put(back + 0.9, trim), st(Blocks.POTTED_FERN));
            }
            case WEAVER -> {
                out.beds.add(room.bed(back, Blocks.PINK_BED));
                p = room.put(door - 1.3, st(Blocks.LOOM));
                out.work = room.stand(p);
                room.put(door - 1.8, st(Blocks.LOOM));
                room.on(room.put(door + 1.3, st(Blocks.PINK_WOOL)), st(Blocks.WHITE_WOOL));
                room.put(door + 1.8, st(Blocks.LIGHT_BLUE_WOOL));
            }
            case GROVEKEEPER -> {
                out.beds.add(room.bed(back - 0.6, Blocks.GREEN_BED));
                p = room.put(door - 1.3, st(Blocks.COMPOSTER));
                out.work = room.stand(p);
                room.on(room.put(door + 1.3, MOSS), st(Blocks.FLOWERING_AZALEA));
                room.on(room.put(door + 1.8, MOSS), st(Blocks.CHERRY_SAPLING));
                room.put(back + 0.6, st(Blocks.BEE_NEST));
            }
            case SINGER -> {
                out.beds.add(room.bed(back - 0.7, Blocks.PURPLE_BED));
                p = room.put(door - 1.3, st(Blocks.NOTE_BLOCK));
                out.work = room.stand(p);
                room.put(door + 1.3, st(Blocks.AMETHYST_BLOCK));
                room.on(room.put(back + 0.7, trim), st(Blocks.WHITE_CANDLE).setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
            }
            case TEAHOUSE -> {
                out.beds.add(room.bed(back - 0.9, Blocks.ORANGE_BED));
                p = room.put(back + 0.2, st(Blocks.SMOKER));
                out.work = room.stand(p);
                room.put(back + 0.6, st(Blocks.BARREL));
                for (int s = -1; s <= 1; s += 2) {
                    int tx = Mth.floor(room.cx - Math.sin(door) * s * 2.6 + Math.cos(door) * 1.2), tz = Mth.floor(room.cz + Math.cos(door) * s * 2.6 + Math.sin(door) * 1.2);
                    if (!room.has(tx, tz)) continue;
                    bp.put(tx, room.floor, tz, fence);
                    bp.put(tx, room.floor + 1, tz, st(((CarpetBlock) Blocks.LIME_CARPET)));
                    room.taken(tx, tz);
                }
            }
        }
        out.beds.removeIf(java.util.Objects::isNull);
        out.stand = room.stand(null);
    }

    /** A bridge between two points at one height: planks, rails, and a bow of beams underneath. */
    void bridge(double ax, double az, double bx, double bz, int deck, double halfWidth, boolean stone) {
        double len = Math.hypot(bx - ax, bz - az), ux = (bx - ax) / len, uz = (bz - az) / len;
        for (int x = Mth.floor(Math.min(ax, bx) - 4); x <= Mth.ceil(Math.max(ax, bx) + 4); x++) for (int z = Mth.floor(Math.min(az, bz) - 4); z <= Mth.ceil(Math.max(az, bz) + 4); z++) {
            double dx = x + 0.5 - ax, dz = z + 0.5 - az, along = dx * ux + dz * uz, side = dx * uz - dz * ux, w = Math.abs(side);
            if (along < 0 || along > len || w > halfWidth + 1) continue;
            boolean rail = w > halfWidth;
            boolean water = stone && w <= 0.75;
            double u = Math.abs(2 * along / len - 1);
            int bow = (int) Math.round((stone ? 8 : 5) * u * u);
            if (water) {
                bp.put(x, deck - 1, z, DIORITE);
                bp.put(x, deck, z, st(Blocks.WATER));
            } else bp.put(x, deck, z, stone ? (rail ? calcite(x, deck, z) : DIORITE) : rail ? trim : PLANK, Mode.ROUND_TREE);
            if (rail || stone) for (int k = 1; k <= (rail ? 1 + bow : 1); k++) bp.put(x, deck - k, z, stone ? calcite(x, deck - k, z) : POST, Mode.SOFT);
            for (int k = 1; k <= 4; k++) bp.put(x, deck + k, z, st(Blocks.AIR), Mode.CLEAR_TREE);
            if (rail) {
                bp.put(x, deck + 1, z, stone ? st(Blocks.DIORITE_WALL) : fence);
                if (Math.floorMod((int) along, 8) == 4) bp.put(x, deck + 2, z, LANTERN);
            }
        }
    }

    /** A stair winding down round a trunk from a deck to wherever the ground is. */
    void windingStair(double cx, double cz, int deck, double from, double to, double start, int deepest, double slope) {
        double mid = (from + to) / 2;
        ring(cx, cz, from, to + 1, (x, z, r, a) -> {
            for (int turn = 0; ; turn++) {
                double s = half(deck + 1 - slope * mid * (turn(a - start) + turn * Math.PI * 2));
                if (s < deck + 1 - deepest) break;
                if (r <= to) {
                    for (int k = 0; k < 4; k++) bp.put(x, Mth.ceil(s) + k, z, st(Blocks.AIR), s > deck - 3 ? Mode.FIRM : Mode.CLEAR_TREE);
                    tread(x, z, s, PLANK, Blocks.BIRCH_SLAB, Mode.STEP);
                } else {
                    int y = Mth.floor(s);
                    if (s > deck - 3 && s <= deck) bp.put(x, deck + 1, z, fence);   // the rail round the hole in the deck
                    if (y < deck) {
                        bp.put(x, y, z, trim, Mode.STEP);
                        if (y + 1 < deck) bp.put(x, y + 1, z, fence, Mode.SOFT);
                    }
                }
            }
        });
    }

    /** The tree a house sits in: a trunk down to the ground and boughs of leaves round the platform. */
    void youngTree(double px, int l1, double pz, int boughs, double out) {
        int x = Mth.floor(px), z = Mth.floor(pz);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) bp.put(x + i, l1 - 7, z + j, POST, Mode.POST);
        for (int k = 0; k < 4; k++) bp.put(x + (k < 2 ? k * 4 - 2 : 0), l1 - 11 - k, z + (k > 1 ? k * 4 - 10 : 0), POST, Mode.POST);
        for (int k = 0; k < boughs; k++) {
            double a = out + (k - (boughs - 1) / 2.0) * 0.62;
            if (Math.abs(diff(a, out + Math.PI)) < 0.7) continue;
            double r = 9.6 + rnd.nextDouble(), y = l1 + 2 + rnd.nextInt(5), c = Math.cos(a), s = Math.sin(a);
            beam(px, l1 - 9, pz, px + c * r, l1 - 2, pz + s * r, 1.1, 0.9, POST, Mode.SOFT);
            beam(px + c * r, l1 - 2, pz + s * r, px + c * (r + 0.6), y, pz + s * (r + 0.6), 0.9, 0.6, POST, Mode.SOFT);
            leafCloud(px + c * (r + 0.8), y + 1, pz + s * (r + 0.8), 3.4 + rnd.nextDouble());
        }
    }

    /** Where a stair winds down round a trunk to the ground. */
    void landing(double px, int l1, double pz, double wide, double door, double... ways) {
        ring(px, pz, -1, wide, (x, z, r, a) -> {
            bp.put(x, l1, z, r > wide - 1 ? trim : PLANK, Mode.ROUND_TREE);
            boolean way = Math.abs(diff(a, door)) * wide < 3.2;
            for (double w : ways) way |= Math.abs(diff(a, w)) * wide < 2.7;
            if (r > wide - 0.9 && !way) bp.put(x, l1 + 1, z, fence);
        });
        ring(px, pz, -1, 2.3, (x, z, r, a) -> bp.put(x, l1 + 7, z, POST, Mode.POST));
        int rows = (int) Math.round(wide);
        for (int k = 0; k < rows; k++) {
            int y = l1 + 7 + k;
            double eave = k == 0 ? wide + 0.6 : Math.max(1, wide * (1 - k / (rows + 0.4)));
            ring(px, pz, eave - 1.9, eave, (x, z, r, a) -> bp.put(x, y, z, roof(x, y, z)));
        }
        for (int k = 0; k < 8; k++) {
            // between the ways: their posts stand clear of every bridge
            double a = ways.length > 1 ? ways[0] + (k % ways.length + 0.5) * Math.PI * 2 / ways.length : door + (k + 0.5) * Math.PI / 4, post = wide - 0.6;
            int x = Mth.floor(px + Math.cos(a) * post), z = Mth.floor(pz + Math.sin(a) * post);
            for (int y = l1 + 1; y < l1 + 7; y++) bp.put(x, y, z, y == l1 + 6 ? trim : fence);
            if (k % 2 == 0) bp.put(Mth.floor(px + Math.cos(a) * (post - 1)), l1 + 6, Mth.floor(pz + Math.sin(a) * (post - 1)), HANG);
        }
        windingStair(px, pz, l1, 2.3, 5.2, door + 1.3, 70, 0.3);
    }
}
