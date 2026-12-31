package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModFurniture;
import com.projectzero.worldgen.NatureDressing;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;

/**
 * Drawing board for the old houses (DESIGN-DOCUMENT §48). A house is worked out here whole, in lot space with its front
 * to the north and without a level, then laid into the world with {@link #lay}. A design names its storeys and roofs;
 * {@link #raise()} joins them: roofs of one {@link Layer} meet in valleys, a tower cuts through a roof, an attic is open
 * up to its own roof, an upper floor that stands out gets brackets. Windows, doors, stairs and furniture come after.
 *
 * <p>y 0 is the ground's top block. Nothing here may depend on the chunk being built, so that all pieces of a house agree.
 */
final class HouseSketch {
    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final int PAD = 8;
    static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

    final int w, d;
    final long seed;
    Look look;
    final RandomSource rng;
    private final Map<Integer, BlockState> cells = new LinkedHashMap<>();
    final List<Storey> storeys = new ArrayList<>();
    private final List<Layer> layers = new ArrayList<>();
    private final int ox, oz;

    /** {foot x, y, z} of every bed; {x, y, z} of the others. */
    final List<int[]> beds = new ArrayList<>(), stones = new ArrayList<>();
    int[] work, porch, common;

    HouseSketch(int w, int d, long seed, BiomeCivPalette pal) {
        this.w = w;
        this.d = d;
        this.seed = seed;
        this.look = Look.of(pal, seed);
        this.rng = RandomSource.create(seed);
        this.ox = (int) (seed >> 7 & 1023);
        this.oz = (int) (seed >> 19 & 1023);
    }

    // ------------------------------------------------------------------ materials

    /** Roof covering: full block, stairs and slab of one stone. */
    record Cover(BlockState full, Block stairs, Block slab) {
        static Cover of(Block full, Block stairs, Block slab) { return new Cover(full.defaultBlockState(), stairs, slab); }
    }

    private static final Cover TILES = Cover.of(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB);
    private static final Cover BRICKED = Cover.of(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICK_SLAB);
    private static final Cover COBBLED = Cover.of(Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.COBBLED_DEEPSLATE_SLAB);
    private static final Cover MOSSY = Cover.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_SLAB);
    private static final Cover CLAY = Cover.of(Blocks.BRICKS, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB);
    private static final Cover GRANITE = Cover.of(Blocks.GRANITE, Blocks.GRANITE_STAIRS, Blocks.GRANITE_SLAB);
    private static final Cover MUD = Cover.of(Blocks.MUD_BRICKS, Blocks.MUD_BRICK_STAIRS, Blocks.MUD_BRICK_SLAB);
    /** Packed snow on a roof: quartz is the only white stair that shows no pattern. */
    static final Cover SNOW = Cover.of(Blocks.SNOW_BLOCK, Blocks.SMOOTH_QUARTZ_STAIRS, Blocks.SMOOTH_QUARTZ_SLAB);

    /** What a house is made of: the wood of its town, plaster, stone and roofing in two or three near tones each. */
    record Look(BlockState post, BlockState beam, BlockState board, Block stairs, Block slab, Block fence, Block trapdoor, Block door,
                BlockState floor, BlockState[] plaster, BlockState[] stone, Block stoneStairs, Block stoneSlab, Block stoneWall,
                Cover[] slate, Cover[] clay, boolean damp, BlockState bush, BlockState flowerA, BlockState flowerB, BlockState grass) {
        static Look of(BiomeCivPalette p, long seed) {
            boolean dark = p.id().equals("forest_edge") || p.id().equals("kingdom"), dry = p.id().equals("savanna");
            Block post = dry ? Blocks.ACACIA_LOG : dark ? Blocks.DARK_OAK_LOG : Blocks.SPRUCE_LOG;
            Block beam = dry ? Blocks.STRIPPED_ACACIA_LOG : dark ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.STRIPPED_SPRUCE_LOG;
            BlockState[] stone = dry ? of(Blocks.MUD_BRICKS, Blocks.PACKED_MUD, Blocks.SMOOTH_SANDSTONE)
                    : p.isKingdom() ? of(Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.STONE) : of(Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.ANDESITE);
            BlockState[] plaster = dry ? of(Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE)
                    : (seed >> 3 & 1) == 0 ? of(Blocks.SMOOTH_QUARTZ, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ) : of(Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_SANDSTONE);
            return new Look(post.defaultBlockState(), beam.defaultBlockState(),
                    (dry ? Blocks.ACACIA_PLANKS : dark ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState(),
                    dry ? Blocks.ACACIA_STAIRS : dark ? Blocks.DARK_OAK_STAIRS : Blocks.SPRUCE_STAIRS,
                    dry ? Blocks.ACACIA_SLAB : dark ? Blocks.DARK_OAK_SLAB : Blocks.SPRUCE_SLAB,
                    dry ? Blocks.ACACIA_FENCE : dark ? Blocks.DARK_OAK_FENCE : Blocks.SPRUCE_FENCE,
                    dry ? Blocks.ACACIA_TRAPDOOR : dark ? Blocks.DARK_OAK_TRAPDOOR : Blocks.SPRUCE_TRAPDOOR, p.doorBlock(),
                    p.floorPlanks(), plaster, stone,
                    dry ? Blocks.MUD_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS, dry ? Blocks.MUD_BRICK_SLAB : Blocks.STONE_BRICK_SLAB,
                    dry ? Blocks.MUD_BRICK_WALL : Blocks.STONE_BRICK_WALL,
                    dry ? new Cover[]{MUD, GRANITE, MUD} : p.id().equals("forest_edge") ? new Cover[]{TILES, BRICKED, MOSSY} : new Cover[]{TILES, BRICKED, COBBLED},
                    dry ? new Cover[]{CLAY, MUD, GRANITE} : new Cover[]{CLAY, CLAY, GRANITE}, !dry,
                    (dry ? Blocks.ACACIA_LEAVES : p.id().equals("taiga") ? Blocks.SPRUCE_LEAVES : Blocks.AZALEA_LEAVES).defaultBlockState()
                            .setValue(LeavesBlock.PERSISTENT, true),
                    p.flowerA(), p.flowerB(), (p.id().equals("taiga") || p.id().equals("forest_edge") ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState());
        }

        private static BlockState[] of(Block a, Block b, Block c) {
            return new BlockState[]{a.defaultBlockState(), b.defaultBlockState(), c.defaultBlockState()};
        }
    }

    double patch(int x, int y, int z, double scale, int salt) { return NatureDressing.patch(x + ox, y, z + oz, scale, salt); }

    double hash(int x, int y, int z, int salt) { return NatureDressing.hash(x + ox, y, z + oz, salt); }

    private static <T> T pick(T[] of, double n) { return of[n < 0.52 ? 0 : n < 0.68 ? 1 : 2]; }

    /** Stone in patches: dressed, rough and grey, with moss low down where it is damp. */
    BlockState stone(int x, int y, int z) {
        BlockState s = pick(look.stone, patch(x, y, z, 2.6, 201));
        if (look.damp && y < 4 && patch(x, y, z, 3, 203) > 0.62 + y * 0.05) {
            if (s.is(Blocks.STONE_BRICKS)) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            if (s.is(Blocks.COBBLESTONE)) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        return s;
    }

    BlockState plaster(int x, int y, int z) { return pick(look.plaster, patch(x, y * 2, z, 3.2, 207)); }

    // ------------------------------------------------------------------ cells

    private static int key(int x, int y, int z) { return x + 32 | z + 32 << 8 | y + 32 << 16; }

    void set(int x, int y, int z, BlockState s) {
        int k = key(x, y, z);
        cells.remove(k);
        cells.put(k, s);
    }

    /** Null where the house has nothing to say, air where it keeps a space open. */
    @Nullable BlockState get(int x, int y, int z) { return cells.get(key(x, y, z)); }

    boolean free(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s == null || s.isAir();
    }

    void put(int x, int y, int z, BlockState s) { if (free(x, y, z)) set(x, y, z, s); }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, s);
    }

    void stoneBox(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, stone(x, y, z));
    }

    static BlockState stair(Block b, Direction up, boolean over) {
        return b.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, over ? Half.TOP : Half.BOTTOM);
    }

    static BlockState slab(Block b, boolean top) { return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }

    static BlockState along(BlockState log, Direction d) { return log.hasProperty(RotatedPillarBlock.AXIS) ? log.setValue(RotatedPillarBlock.AXIS, d.getAxis()) : log; }

    /** A trapdoor standing open flat against the block behind it; {@code out} points away from that block. */
    BlockState flap(Direction out) { return look.trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, out).setValue(TrapDoorBlock.OPEN, true); }

    BlockState shelf(Direction out, boolean top) {
        return look.trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, out).setValue(TrapDoorBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    // ------------------------------------------------------------------ storeys

    enum Style { STONE, FRAME, BOARDS, PLASTER, WORN, GLASS, OPEN }

    interface Shape { boolean in(int x, int z); }

    /** One floor of a part of the house: floor at y0, walls above it, {@code h} blocks from floor to floor. */
    static final class Storey {
        final Shape shape;
        final int x0, z0, x1, z1, y0, h, rank;
        final Style style;
        final @Nullable Roof under;
        boolean floor = true, round, joins;
        @Nullable BlockState floorOf;

        private Storey(Shape shape, int x0, int z0, int x1, int z1, int y0, int h, Style style, int rank, @Nullable Roof under) {
            this.shape = shape;
            this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; this.y0 = y0; this.h = h;
            this.style = style;
            this.rank = rank;
            this.under = under;
        }

        boolean edge(int x, int z) {
            return shape.in(x, z) && !(shape.in(x + 1, z) && shape.in(x - 1, z) && shape.in(x, z + 1) && shape.in(x, z - 1));
        }

        boolean inside(int x, int z) { return shape.in(x, z) && !edge(x, z); }

        /** The topmost cell of this floor's walls and air at one spot. */
        int top(int x, int z) { return under == null ? y0 + h - 1 : Math.min(y0 + h - 1, under.bottom(x, z) - 1); }

        Storey noFloor() { floor = false; return this; }

        /** Opens into the lower ranked room it stands in instead of walling itself off. */
        Storey joined() { joins = true; return this; }

        Storey paved(BlockState s) { floorOf = s; return this; }
    }

    Storey room(int x0, int z0, int x1, int z1, int y0, int h, Style style, int rank) {
        return add(new Storey((x, z) -> x >= x0 && x <= x1 && z >= z0 && z <= z1, x0, z0, x1, z1, y0, h, style, rank, null));
    }

    /** The room under a roof, open up to it, its end walls filling the gables. */
    Storey attic(int x0, int z0, int x1, int z1, int y0, Roof roof, Style style, int rank) {
        return add(new Storey((x, z) -> x >= x0 && x <= x1 && z >= z0 && z <= z1, x0, z0, x1, z1, y0, 60, style, rank, roof));
    }

    static Shape disc(int cx, int cz, double r) { return (x, z) -> (x - cx) * (x - cx) + (z - cz) * (z - cz) <= r * r; }

    Storey round(int cx, int cz, double r, int y0, int h, Style style, int rank, @Nullable Roof under) {
        int q = (int) r;
        Storey s = add(new Storey(disc(cx, cz, r), cx - q, cz - q, cx + q, cz + q, y0, under == null ? h : 60, style, rank, under));
        s.round = true;
        return s;
    }

    private Storey add(Storey s) {
        storeys.add(s);
        return s;
    }

    // ------------------------------------------------------------------ roofs

    /** Rise of each course from the eave inward, in half blocks; the last one repeats. Flat at the eave, steep above. */
    static final int[] TALL = {1, 2, 4, 4, 4}, HOUSE = {1, 2, 2, 3, 3}, LOW = {1, 1, 1, 1, 1}, SKIRT = {1, 1, 2, 2}, SPIRE = {1, 2, 3, 4, 6}, EVEN = {1, 2, 2, 2},
            NEEDLE = {1, 3, 5, 7, 8};

    /** Roofs that belong together: at every spot the highest one shows. */
    final class Layer {
        final List<Roof> roofs = new ArrayList<>();
        final Cover[] cover;
        boolean snow;

        Layer(Cover[] cover) {
            this.cover = cover;
            layers.add(this);
        }

        Layer snowy() { snow = true; return this; }

        private Roof make(int x0, int z0, int x1, int z1) {
            Roof r = new Roof(x0, z0, x1, z1);
            roofs.add(r);
            return r;
        }

        private void fill(Roof r, int x, int z, int i, int y, int[] rise, @Nullable Direction up, boolean trim, boolean cap) {
            int low = 2 * y;
            for (int k = 0; k < i; k++) low += rise[Math.min(k, rise.length - 1)];
            r.set(x, z, cap ? low + 1 : low + rise[Math.min(i, rise.length - 1)], low, up, trim, i == 0);
        }

        /** Over the eave rectangle, the ridge along x or z. {@code hip} above 0 cuts the ends off slanting from that course up. */
        Roof gable(int x0, int z0, int x1, int z1, int y, boolean alongX, int[] rise, int hip) {
            Roof r = make(x0, z0, x1, z1);
            int n = alongX ? z1 - z0 : x1 - x0, len = alongX ? x1 - x0 : z1 - z0;
            for (int u = 0; u <= len; u++) for (int v = 0; v <= n; v++) {
                int i = Math.min(v, n - v), end = Math.min(u, len - u);
                boolean cap = 2 * v == n;
                Direction up = alongX ? v * 2 < n ? S : N : v * 2 < n ? E : W;
                if (hip > 0 && hip + end - 1 < i) {
                    i = hip + end - 1;
                    cap = false;
                    up = alongX ? u * 2 < len ? E : W : u * 2 < len ? S : N;
                }
                fill(r, alongX ? x0 + u : x0 + v, alongX ? z0 + v : z0 + u, i, y, rise, up, end == 0, cap);
            }
            return r;
        }

        Roof hip(int x0, int z0, int x1, int z1, int y, int[] rise) { return hip(x0, z0, x1, z1, y, rise, 99); }

        /** Slopes on all four sides; {@code courses} of them, flat above. */
        Roof hip(int x0, int z0, int x1, int z1, int y, int[] rise, int courses) {
            Roof r = make(x0, z0, x1, z1);
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                int a = x - x0, b = x1 - x, c = z - z0, e = z1 - z, i = Math.min(Math.min(a, b), Math.min(c, e));
                boolean cap = i >= courses || (c == e && c == i) || (a == b && a == i);
                fill(r, x, z, Math.min(i, courses), y, rise, i == c ? S : i == e ? N : i == a ? E : W, false, cap);
            }
            return r;
        }

        /** One slope over the rectangle, rising toward {@code up}. */
        Roof lean(int x0, int z0, int x1, int z1, int y, Direction up, int[] rise) {
            Roof r = make(x0, z0, x1, z1);
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                int i = up == S ? z - z0 : up == N ? z1 - z : up == E ? x - x0 : x1 - x;
                boolean end = up.getAxis() == Direction.Axis.Z ? x == x0 || x == x1 : z == z0 || z == z1;
                fill(r, x, z, i, y, rise, up, end, false);
            }
            return r;
        }

        /** A round roof on a tower. */
        Roof cone(int cx, int cz, double rad, int y, int[] rise) {
            int q = (int) rad;
            Roof r = make(cx - q, cz - q, cx + q, cz + q);
            for (int x = cx - q; x <= cx + q; x++) for (int z = cz - q; z <= cz + q; z++) {
                double dist = Math.hypot(x - cx, z - cz);
                if (dist > rad) continue;
                int dx = x - cx, dz = z - cz, i = (int) Math.floor(rad - dist + 0.001);
                Direction up = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? W : E : dz > 0 ? N : S;
                fill(r, x, z, i, y, rise, up, false, false);
            }
            return r;
        }

        /** The y of the topmost roof block at a spot, or -1. */
        int top(int x, int z) {
            Roof b = best(x, z);
            return b == null ? -1 : b.topCell(x, z);
        }

        private @Nullable Roof best(int x, int z) {
            Roof b = null;
            for (Roof r : roofs) if (!r.rides && r.has(x, z) && (b == null || r.high(x, z) > b.high(x, z))) b = r;
            return b;
        }

        private void draw() {
            for (int x = -PAD; x < w + PAD; x++) for (int z = -PAD; z < d + PAD; z++) {
                Roof r = best(x, z);
                if (r != null) draw(r, x, z);
                for (Roof o : roofs) if (o.rides && o.has(x, z) && (r == null || o.high(x, z) > r.high(x, z))) draw(o, x, z);
            }
        }

        private void draw(Roof r, int x, int z) {
            {
                int hi = r.high(x, z), low = r.low(x, z), yt = r.topCell(x, z), yb = Math.min(yt, r.bottom(x, z));
                Direction up = r.up(x, z);
                Cover c = coverAt(x, yt, z);
                set(x, yt, z, (hi & 1) == 1 ? slab(c.slab, false) : hi - low >= 2 && up != null ? stair(c.stairs, up, false) : c.full);
                for (int y = yt - 1; y > yb; y--) set(x, y, z, coverAt(x, y, z).full);
                if (yb < yt) set(x, yb, z, (low & 1) == 0 ? look.board : coverAt(x, yb, z).full); // hidden behind the course below, or not
                // the barge board: a dark timber edge under the roof at a gable end
                if (r.trim(x, z) && up != null) {
                    int y = yb - 1;
                    set(x, y, z, r.eave(x, z) ? slab(look.slab, true) : hi - low == 2 ? stair(look.stairs, up.getOpposite(), true) : look.board);
                }
            }
        }

        private Cover coverAt(int x, int y, int z) {
            if (snow && patch(x, y, z, 3.4, 233) > 0.56) return SNOW;
            return pick(cover, patch(x, y, z, 3.0, 211));
        }
    }

    /** One roof's own surface, whatever covers it. */
    static final class Roof {
        private final int x0, z0, nx, nz;
        private final int[] hi, low;
        private final Direction[] up;
        private final boolean[] trim, eave;
        /** A dormer's roof: it stands on the slope of the others, which goes on under its eaves. */
        boolean rides;

        private Roof(int x0, int z0, int x1, int z1) {
            this.x0 = x0; this.z0 = z0; nx = x1 - x0 + 1; nz = z1 - z0 + 1;
            hi = new int[nx * nz]; low = new int[nx * nz]; up = new Direction[nx * nz];
            trim = new boolean[nx * nz]; eave = new boolean[nx * nz];
        }

        private int at(int x, int z) { return (z - z0) * nx + x - x0; }

        private void set(int x, int z, int h, int l, Direction u, boolean t, boolean e) {
            int k = at(x, z);
            hi[k] = h; low[k] = l; up[k] = u; trim[k] = t; eave[k] = e;
        }

        boolean has(int x, int z) { return x >= x0 && z >= z0 && x < x0 + nx && z < z0 + nz && hi[at(x, z)] > 0; }

        int high(int x, int z) { return hi[at(x, z)]; }

        int low(int x, int z) { return low[at(x, z)]; }

        Direction up(int x, int z) { return up[at(x, z)]; }

        boolean trim(int x, int z) { return trim[at(x, z)]; }

        boolean eave(int x, int z) { return eave[at(x, z)]; }

        int topCell(int x, int z) { return high(x, z) - 1 >> 1; }

        /** The lowest cell of the roof here; a far away one where it does not reach. */
        int bottom(int x, int z) {
            if (!has(x, z)) return -99;
            return eave(x, z) ? topCell(x, z) : Math.min(topCell(x, z), (low(x, z) + 1 >> 1) - 1);
        }
    }

    // ------------------------------------------------------------------ raising the house

    /** Puts up what was named so far: roofs, walls, floors, brackets. Windows and rooms are cut into it afterwards. */
    void raise() {
        for (Layer l : layers) l.draw();
        int max = 0;
        for (Storey s : storeys) max = Math.max(max, s.rank);
        for (int rank = 0; rank <= max; rank++) {
            for (Storey s : storeys) if (s.rank == rank) each(s, (x, z) -> {
                if (!s.edge(x, z)) return 0;
                for (int y = s.y0 + 1; y <= s.top(x, z); y++) {
                    BlockState b = s.joins && within(s, x, y, z) ? null : wall(s, x, y, z);
                    set(x, y, z, b == null ? AIR : b);
                }
                return 0;
            });
            for (Storey s : storeys) if (s.rank == rank) each(s, (x, z) -> {
                if (s.inside(x, z)) for (int y = s.y0 + 1; y <= s.top(x, z); y++) set(x, y, z, AIR);
                return 0;
            });
            for (Storey s : storeys) if (s.rank == rank && s.floor) each(s, (x, z) -> {
                if (s.under != null && s.under.has(x, z) && s.y0 >= s.under.bottom(x, z)) return 0; // the slope covers it
                boolean edge = s.edge(x, z), stony = s.style == Style.STONE || s.style == Style.WORN || s.style == Style.GLASS || s.y0 < 2;
                Direction run = runOf(s, x, z);
                set(x, s.y0, z, s.floorOf != null && !edge ? s.floorOf : edge ? stony || s.round && s.style == Style.PLASTER ? stone(x, s.y0, z)
                        : s.round ? look.beam : along(look.beam, run) : look.floor);
                if (s.y0 < 5) for (int y = s.y0 - 1; y >= 0; y--) if (get(x, y, z) == null) set(x, y, z, stone(x, y, z));
                return 0;
            });
        }
        for (Storey s : storeys) if (s.floor && s.y0 > 3) each(s, (x, z) -> {
            Direction in = inward(s, x, z);
            if (in == null || !free(x, s.y0 - 1, z) || free(x + in.getStepX(), s.y0 - 1, z + in.getStepZ())) return 0;
            boolean post = s.round || post(s, x, z) || Math.floorMod(x + z, 2) == 0;
            if (post) set(x, s.y0 - 1, z, stair(s.style == Style.STONE ? look.stoneStairs : look.stairs, in, true));
            return 0;
        });
    }

    private boolean within(Storey s, int x, int y, int z) {
        for (Storey t : storeys) if (t.rank < s.rank && t.inside(x, z) && y > t.y0 && y <= t.top(x, z)) return true;
        return false;
    }

    private static void each(Storey s, IntBinaryOperator f) {
        for (int z = s.z0; z <= s.z1; z++) for (int x = s.x0; x <= s.x1; x++) if (s.shape.in(x, z)) f.applyAsInt(x, z);
    }

    /** The way a wall runs at an edge cell. */
    private static Direction runOf(Storey s, int x, int z) { return s.shape.in(x + 1, z) && s.shape.in(x - 1, z) ? E : S; }

    private static boolean corner(Storey s, int x, int z) {
        return (!s.shape.in(x + 1, z) || !s.shape.in(x - 1, z)) && (!s.shape.in(x, z + 1) || !s.shape.in(x, z - 1));
    }

    /** From an edge cell into the room, null at a corner. */
    private static @Nullable Direction inward(Storey s, int x, int z) {
        if (!s.edge(x, z) || corner(s, x, z)) return null;
        return !s.shape.in(x - 1, z) ? E : !s.shape.in(x + 1, z) ? W : !s.shape.in(x, z - 1) ? S : N;
    }

    private static boolean post(Storey s, int x, int z) {
        if (s.round) return corner(s, x, z) && Math.min(Math.abs(2 * x - s.x0 - s.x1), Math.abs(2 * z - s.z0 - s.z1)) == 2;
        if (corner(s, x, z)) return true;
        int u = runOf(s, x, z) == E ? Math.min(x - s.x0, s.x1 - x) : Math.min(z - s.z0, s.z1 - z);
        return u % 4 == 0;
    }

    private @Nullable BlockState wall(Storey s, int x, int y, int z) {
        boolean post = post(s, x, z);
        int k = y - s.y0;
        return switch (s.style) {
            case OPEN -> post ? look.post : null;
            case STONE -> stone(x, y, z);
            case BOARDS -> post ? look.post : look.board;
            case FRAME -> post ? look.post : s.under != null && k % 4 == 0 ? along(look.beam, runOf(s, x, z)) : plaster(x, y, z);
            // plaster that has come off near the ground and in patches, the stone showing
            case WORN -> k < 1 + 3 * patch(x, 0, z, 2.6, 219) || patch(x, y, z, 2.8, 221) > 0.7 ? stone(x, y, z) : plaster(x, y, z);
            case PLASTER -> plaster(x, y, z);
            case GLASS -> post ? look.plaster[0] : k == 1 ? stone(x, y, z) : Blocks.GLASS_PANE.defaultBlockState();
        };
    }

    // ------------------------------------------------------------------ openings

    /** A window {@code wide} across from an edge cell and {@code high} up, with shutters, a hood or a flower shelf where there is room. */
    void window(int x, int y, int z, Direction out, int wide, int high, boolean shutters, boolean shelf) {
        Direction side = out.getClockWise();
        for (int i = 0; i < wide; i++) for (int k = 0; k < high; k++) {
            int px = x + side.getStepX() * i, pz = z + side.getStepZ() * i;
            set(px, y + k, pz, Blocks.GLASS_PANE.defaultBlockState());
        }
        int fx = x + out.getStepX(), fz = z + out.getStepZ();
        for (int i = 0; i < wide; i++) {
            int px = fx + side.getStepX() * i, pz = fz + side.getStepZ() * i;
            if (free(px, y + high, pz) && free(px, y + high + 1, pz)) set(px, y + high, pz, slab(look.slab, false));
            if (shelf && free(px, y - 1, pz) && free(px, y, pz)) {
                set(px, y - 1, pz, shelf(out.getOpposite(), true));
                if (hash(px, y, pz, 241) < 0.6) set(px, y, pz, BuildingKit.pottedFlower(hash(px, y, pz, 243) < 0.5 ? look.flowerA : look.flowerB, rng));
            }
        }
        if (shutters) for (int k = 0; k < high; k++) for (int i = -1; i <= wide; i += wide + 1) {
            int px = fx + side.getStepX() * i, pz = fz + side.getStepZ() * i;
            if (free(px, y + k, pz) && !free(px - out.getStepX(), y + k, pz - out.getStepZ())) set(px, y + k, pz, flap(out));
        }
    }

    /** Windows in every bay of one side of a floor that has open air outside and a free room behind. */
    void glaze(Storey s, Direction out, int k, int high, boolean shutters, boolean shelf) {
        Direction side = out.getClockWise();
        boolean alongX = out.getAxis() == Direction.Axis.Z;
        int line = out == N ? s.z0 : out == S ? s.z1 : out == E ? s.x1 : s.x0, a = alongX ? s.x0 : s.z0, b = alongX ? s.x1 : s.z1;
        for (int u = a + 1; u < b; u++) {
            int run = 0;
            while (u + run < b && !postAt(s, alongX ? u + run : line, alongX ? line : u + run)) run++;
            if (run == 0) continue;
            int wide = run >= 5 ? 3 : run == 4 ? 2 : run == 3 ? 1 : run, from = u + (run - wide) / 2;
            boolean ok = true;
            for (int i = from; i < from + wide; i++) for (int q = k; q < k + high; q++) {
                int x = alongX ? i : line, z = alongX ? line : i, y = s.y0 + q;
                BlockState here = get(x, y, z), above = get(x, y + 1, z);
                if (here == null || here.isAir() || !here.isSolid() || here.getBlock() instanceof DoorBlock || doorBy(x, y, z) || indoors(x + out.getStepX(), y, z + out.getStepZ()) || above == null || above.isAir() || !free(x + out.getStepX(), y, z + out.getStepZ())
                        || !free(x - out.getStepX(), y, z - out.getStepZ())) ok = false;
            }
            if (ok) {
                int first = side.getStepX() + side.getStepZ() > 0 ? from : from + wide - 1;
                window(alongX ? first : line, s.y0 + k, alongX ? line : first, out, wide, high, shutters, shelf);
            }
            u += run;
        }
    }

    boolean indoors(int x, int y, int z) {
        for (Storey t : storeys) if (t.style != Style.OPEN && t.shape.in(x, z) && y > t.y0 && y <= t.top(x, z)) return true;
        return false;
    }

    /** In a room, or in the thickness of its floor, where the stairs come up. */
    boolean inside(int x, int y, int z) { return indoors(x, y, z) || indoors(x, y + 1, z); }

    private boolean doorBy(int x, int y, int z) {
        for (Direction d : new Direction[]{N, E, S, W}) for (int k = -2; k <= 0; k++) {
            BlockState s = get(x + d.getStepX(), y + k, z + d.getStepZ());
            if (s != null && s.getBlock() instanceof DoorBlock) return true;
        }
        return false;
    }

    private static boolean postAt(Storey s, int x, int z) { return post(s, x, z); }

    /** A door in a wall, {@code out} the way out, floor at y0. */
    void door(int x, int y0, int z, Direction out) {
        BlockState b = look.door.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite());
        set(x, y0 + 1, z, b);
        set(x, y0 + 2, z, b.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** An open doorway through a wall, two high. */
    void doorway(int x, int y0, int z) {
        set(x, y0 + 1, z, AIR);
        set(x, y0 + 2, z, AIR);
    }

    /** Stone steps down from a raised door to the ground, three wide. */
    void steps(int x, int z, Direction out, int y0) {
        Direction side = out.getClockWise();
        for (int k = 0; k < y0; k++) for (int i = -1; i <= 1; i++) {
            int px = x + out.getStepX() * (k + 1) + side.getStepX() * i, pz = z + out.getStepZ() * (k + 1) + side.getStepZ() * i;
            set(px, y0 - k, pz, stair(look.stoneStairs, out.getOpposite(), false));
            for (int y = y0 - k - 1; y >= 0; y--) set(px, y, pz, stone(px, y, pz));
        }
    }

    // ------------------------------------------------------------------ stairs

    /** A straight flight from the floor at y0 up {@code h} blocks; opens the floor above and rails it off. */
    void flight(int x, int z, Direction dir, int y0, int h) {
        Direction side = dir.getClockWise();
        for (int i = 0; i < h; i++) {
            int px = x + dir.getStepX() * i, pz = z + dir.getStepZ() * i;
            for (int y = y0 + 2 + i; y <= Math.min(y0 + 4 + i, y0 + h + 2); y++) set(px, y, pz, AIR);
            set(px, y0 + 1 + i, pz, stair(look.stairs, dir, false));
            if (i > 0) set(px, y0 + i, pz, stair(look.stairs, dir.getOpposite(), true));
        }
        for (int i = Math.max(-1, h - 5); i < h - 1; i++) for (int q = -1; q <= 1; q += 2) {
            int px = x + dir.getStepX() * i + side.getStepX() * q, pz = z + dir.getStepZ() * i + side.getStepZ() * q;
            BlockState on = get(px, y0 + h, pz);
            if (on != null && on.isSolid() && !(on.getBlock() instanceof StairBlock) && free(px, y0 + h + 1, pz)) set(px, y0 + h + 1, pz, look.fence.defaultBlockState());
        }
        int bx = x + dir.getStepX() * (h - 5), bz = z + dir.getStepZ() * (h - 5);
        if (h >= 5 && free(bx, y0 + h + 1, bz) && !free(bx, y0 + h, bz)) set(bx, y0 + h + 1, bz, look.fence.defaultBlockState());
    }

    private static final int[][] RING = {{0, 1}, {1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}};

    /** Half steps winding up a round shaft about a post, from the floor at y0 to the one at y1, beginning at RING[from]. */
    void spiral(int cx, int cz, Shape inner, int y0, int y1, int from, int turn) {
        int n = 2 * (y1 - y0);
        for (int x = cx - 4; x <= cx + 4; x++) for (int z = cz - 4; z <= cz + 4; z++) {
            if (!inner.in(x, z)) continue;
            if (x == cx && z == cz) {
                for (int y = y0 + 1; y <= y1 + 1; y++) set(x, y, z, look.post);
                continue;
            }
            int near = 0, dist = 99;
            for (int i = 0; i < 8; i++) {
                int q = (x - cx - RING[i][0]) * (x - cx - RING[i][0]) + (z - cz - RING[i][1]) * (z - cz - RING[i][1]);
                if (q < dist) { dist = q; near = i; }
            }
            int first = Math.floorMod((near - from) * turn, 8);
            for (int y = y0 + 1; y < y1; y++) set(x, y, z, AIR);
            for (int i = first; i <= n; i += 8) {
                boolean near1 = Math.abs(x - cx) <= 1 && Math.abs(z - cz) <= 1;
                if (i > n - 6 && i < n && near1) set(x, y1, z, AIR);
                if (i > 0 && (near1 || i < n - 1)) set(x, y0 + (i + 1) / 2, z, slab(look.slab, (i & 1) == 0));
            }
        }
    }

    void ladder(int x, int z, Direction out, int y0, int y1) {
        for (int y = y0 + 1; y <= y1; y++) set(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out));
    }

    // ------------------------------------------------------------------ outside pieces

    /** A chimney with a cap and smoke, its foot at y0. {@code q}: blocks across, 1 to 3. */
    void chimney(int x, int z, int q, int y0, int y1) {
        for (int y = y0; y <= y1; y++) for (int i = 0; i < q; i++) for (int k = 0; k < q; k++) set(x + i, y, z + k, stone(x + i, y, z + k));
        int m = q / 2;
        if (q == 1) {
            set(x, y1 + 1, z, look.stoneWall.defaultBlockState());
            return;
        }
        for (int i = -1; i <= q; i++) for (int k = -1; k <= q; k++) {
            boolean edge = i < 0 || k < 0 || i == q || k == q, corner = (i < 0 || i == q) && (k < 0 || k == q);
            if (edge && !corner) set(x + i, y1, z + k, stair(look.stoneStairs, i < 0 ? E : i == q ? W : k < 0 ? S : N, true));
        }
        for (int i = 0; i < q; i++) for (int k = 0; k < q; k++) {
            set(x + i, y1 + 1, z + k, i == m && k == m ? Blocks.CAMPFIRE.defaultBlockState() : look.stoneWall.defaultBlockState());
        }
    }

    /** A pole with a tapering foot on top of a roof. */
    void finial(Layer l, int x, int z, int high) {
        int y = l.top(x, z) + 1;
        BlockState on = get(x, y - 1, z);
        if (on != null && !on.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) set(x, y - 1, z, l.coverAt(x, y - 1, z).full);
        set(x, y++, z, Blocks.DEEPSLATE_TILE_WALL.defaultBlockState());
        for (int k = 1; k < high; k++) set(x, y++, z, look.fence.defaultBlockState());
        set(x, y, z, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** Iron cresting along a ridge, with a finial at each end. */
    void crest(Layer l, int a, int b, int at, boolean alongX) {
        for (int u = a; u <= b; u++) {
            int x = alongX ? u : at, z = alongX ? at : u, y = l.top(x, z);
            if (y < 0) continue;
            set(x, y, z, l.coverAt(x, y, z).full);
            if (u == a || u == b) finial(l, x, z, 2);
            else set(x, y + 1, z, Blocks.IRON_BARS.defaultBlockState());
        }
    }

    /** A squared log laid on the ridge, its ends sticking out over the gables. */
    void ridgeLog(Layer l, int a, int b, int at, boolean alongX) {
        for (int u = a; u <= b; u++) {
            int x = alongX ? u : at, z = alongX ? at : u, y = l.top(alongX ? Math.max(a + 1, Math.min(b - 1, u)) : at, alongX ? at : Math.max(a + 1, Math.min(b - 1, u)));
            set(x, y, z, along(look.beam, alongX ? E : S));
        }
    }

    /** A gabled window standing out of a roof slope; (x, z) the middle of its front, {@code out} the way it looks, y its sill floor. */
    void dormer(Layer l, int x, int z, Direction out, int y, int deep, int rank) {
        Direction in = out.getOpposite();
        int bx = x + in.getStepX() * deep, bz = z + in.getStepZ() * deep;
        boolean alongX = out.getAxis() == Direction.Axis.X;
        int fx = x + out.getStepX(), fz = z + out.getStepZ();
        int x0 = Math.min(fx, bx) - (alongX ? 0 : 2), x1 = Math.max(fx, bx) + (alongX ? 0 : 2);
        int z0 = Math.min(fz, bz) - (alongX ? 2 : 0), z1 = Math.max(fz, bz) + (alongX ? 2 : 0);
        Roof r = l.gable(x0, z0, x1, z1, y + 3, alongX, new int[]{2, 2, 2}, 0);
        r.rides = true;
        attic(alongX ? Math.min(x, bx) : x - 1, alongX ? z - 1 : Math.min(z, bz), alongX ? Math.max(x, bx) : x + 1, alongX ? z + 1 : Math.max(z, bz),
                y, r, Style.FRAME, rank).noFloor().joined();
        dormers.add(new int[]{x, y, z, out.get2DDataValue()});
    }

    private final List<int[]> dormers = new ArrayList<>();

    /** Panes in every dormer; call after {@link #raise()}. */
    void dormerWindows() {
        for (int[] q : dormers) {
            Direction out = Direction.from2DDataValue(q[3]);
            for (int k = 1; k <= 2; k++) set(q[0], q[1] + k, q[2], Blocks.GLASS_PANE.defaultBlockState());
            int fx = q[0] + out.getStepX(), fz = q[2] + out.getStepZ();
            if (free(fx, q[1], fz)) set(fx, q[1], fz, shelf(out.getOpposite(), true));
        }
    }

    /** Slanting wooden props under something that stands out, on one side of the house. */
    void prop(int x, int y, int z, Direction in) {
        set(x, y, z, stair(look.stairs, in, true));
        put(x + in.getStepX(), y - 1, z + in.getStepZ(), stair(look.stairs, in, true));
    }

    // ------------------------------------------------------------------ furniture

    private static final Block[] BEDS = {Blocks.RED_BED, Blocks.GREEN_BED, Blocks.BLUE_BED, Blocks.BROWN_BED, Blocks.YELLOW_BED, Blocks.WHITE_BED};

    /** Foot at the spot, head one further along {@code to}; y is the floor. */
    void bed(int x, int y, int z, Direction to) {
        BlockState b = BEDS[rng.nextInt(BEDS.length)].defaultBlockState().setValue(BedBlock.FACING, to);
        set(x, y + 1, z, b.setValue(BedBlock.PART, BedPart.FOOT));
        set(x + to.getStepX(), y + 1, z + to.getStepZ(), b.setValue(BedBlock.PART, BedPart.HEAD));
        beds.add(new int[]{x, y + 1, z});
    }

    void table(int x0, int z0, int x1, int z1, int y) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) set(x, y + 1, z, ModFurniture.DINING_TABLE.get().defaultBlockState());
        set((x0 + x1) / 2, y + 2, (z0 + z1) / 2, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
    }

    /** {@code look}: the way the sitter faces. */
    void chair(int x, int y, int z, Direction look) {
        set(x, y + 1, z, ModFurniture.WOODEN_CHAIR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, look));
    }

    void armchair(int x, int y, int z, Direction look) {
        set(x, y + 1, z, ModFurniture.CUSHIONED_ARMCHAIR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, look));
    }

    void desk(int x, int y, int z, Direction look) {
        set(x, y + 1, z, ModFurniture.WRITING_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, look));
        chair(x + look.getStepX(), y, z + look.getStepZ(), look.getOpposite());
    }

    void thing(int x, int y, int z, Block b) { set(x, y + 1, z, b.defaultBlockState()); }

    void facing(int x, int y, int z, Block b, Direction to) { set(x, y + 1, z, b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, to)); }

    void barrels(int x, int y, int z, int high) {
        for (int k = 1; k <= high; k++) set(x, y + k, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
    }

    void books(int x0, int z0, int x1, int z1, int y, int high) { box(x0, y + 1, z0, x1, y + high, z1, Blocks.BOOKSHELF.defaultBlockState()); }

    void rug(int x0, int z0, int x1, int z1, int y, Block a, Block b) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (free(x, y + 1, z)) {
            set(x, y + 1, z, (x == x0 || x == x1 || z == z0 || z == z1 ? a : b).defaultBlockState());
        }
    }

    void lamp(int x, int y, int z) { set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)); }

    void stone(int x, int y, int z, boolean waypoint) {
        set(x, y + 1, z, ModBlocks.WAYPOINT_STONE.get().defaultBlockState());
        stones.add(new int[]{x, y + 1, z});
    }

    /** A fireplace three wide against a wall, {@code out} toward the room: stone cheeks, a mantel, a hood up to the ceiling. */
    void hearth(int x, int y, int z, Direction out, int ceiling) {
        Direction side = out.getClockWise();
        for (int i = -1; i <= 1; i++) {
            int px = x + side.getStepX() * i, pz = z + side.getStepZ() * i;
            for (int k = 1; k < ceiling - y; k++) if (i != 0 || k > 2) set(px, y + k, pz, k == 3 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : stone(px, y + k + 4, pz));
            put(px + out.getStepX(), y + 3, pz + out.getStepZ(), slab(look.stoneSlab, false));
        }
        set(x, y, z, Blocks.BRICKS.defaultBlockState());
        set(x, y + 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, out));
        set(x, y + 2, z, AIR);
    }

    // ------------------------------------------------------------------ the yard

    /** Grass over the rest of the lot, a trodden path from the gate to the door, bushes and flowers against the walls. */
    void yard(int gate, int doorX, int doorZ) {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (get(x, 0, z) == null) set(x, 0, z, grass);
        int x = gate, z = 0;
        path(x, z);
        while (z != doorZ || x != doorX) {      // straight in half way, across, then on to the door
            if (z < doorZ / 2 || x == doorX) z += Integer.signum(doorZ - z);
            else x += Integer.signum(doorX - x);
            path(x, z);
        }
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            if (!grass.equals(get(a, 0, b)) || !free(a, 1, b) || get(a, 1, b) != null) continue;
            boolean wall = solid(a + 1, 1, b) || solid(a - 1, 1, b) || solid(a, 1, b + 1) || solid(a, 1, b - 1);
            double r = hash(a, 1, b, 251), p = patch(a, 1, b, 3.0, 253);
            if (wall && p > 0.62 && r < 0.45 && !nearDoor(a, b)) set(a, 1, b, look.bush);
            else if (wall ? r < 0.5 : p > 0.5 && r < 0.4) set(a, 1, b, look.grass);
            else if (r > 0.95) set(a, 1, b, r > 0.975 ? look.flowerA : look.flowerB);
        }
    }

    private void path(int x, int z) {
        for (int i = -1; i <= 1; i++) for (int k = 0; k <= 1; k++) {
            int px = x + i, pz = z + k;
            if (px < 0 || pz < 0 || px >= w || pz >= d) continue;
            BlockState s = get(px, 0, pz);
            if (s != null && !s.is(Blocks.GRASS_BLOCK)) continue;
            double r = hash(px, 0, pz, 257);
            set(px, 0, pz, i != 0 && r < 0.3 ? Blocks.COARSE_DIRT.defaultBlockState() : r < 0.75 ? Blocks.GRAVEL.defaultBlockState() : look.stone[1]);
        }
    }

    boolean solid(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s != null && s.isSolid();
    }

    /** A whole block, which ivy can hold on to. */
    boolean full(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s != null && s.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private boolean nearDoor(int x, int z) {
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int y = 1; y <= 3; y++) {
            BlockState s = get(x + a, y, z + b);
            if (s != null && s.getBlock() instanceof DoorBlock) return true;
        }
        return false;
    }

    /** A post-and-rail fence or hedge along the lot's edge, with a gap at the gate and wherever something stands. */
    void hedge(int gate, boolean fence, double much) {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            if (x > 0 && z > 0 && x < w - 1 && z < d - 1 || z == 0 && Math.abs(x - gate) < 3) continue;
            BlockState on = get(x, 0, z), here = get(x, 1, z);
            if (on == null || !on.is(Blocks.GRASS_BLOCK) || here != null && here.isSolid() || patch(x, 0, z, 5, 261) > much) continue;
            set(x, 1, z, fence ? look.fence.defaultBlockState() : look.bush);
        }
    }

    void logPile(int x, int z, int len, boolean alongX, int high) {
        for (int k = 0; k < high; k++) for (int i = 0; i < len; i++) {
            put(alongX ? x + i : x, 1 + k, alongX ? z : z + i, along(look.post, alongX ? S : E));
        }
    }

    /** Ivy down a wall from (x, y): {@code out} away from it. */
    void ivy(int x, int y, int z, Direction out, int len) {
        for (int k = 0; k < len; k++) {
            if (!free(x, y - k, z) || inside(x, y - k, z) || !full(x - out.getStepX(), y - k, z - out.getStepZ())) return;
            set(x, y - k, z, Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(out.getOpposite()), true));
        }
    }

    // ------------------------------------------------------------------ into the world

    /** Rounds the corners of all stairs and joins the walls, as the game does for a player's blocks. */
    void settle() {
        // odds and ends the dormers and porches cut loose
        cells.entrySet().removeIf(e -> {
            BlockState s = e.getValue();
            if (!(s.getBlock() instanceof StairBlock || s.getBlock() instanceof SlabBlock || s.getBlock() instanceof TrapDoorBlock)) return false;
            int k = e.getKey(), x = (k & 255) - 32, z = (k >> 8 & 255) - 32, y = (k >> 16) - 32;
            for (Direction d : Direction.values()) if (!free(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ())) return false;
            return true;
        });
        List<Integer> keys = new ArrayList<>(cells.keySet());
        Map<Integer, BlockState> out = new LinkedHashMap<>();
        for (int k : keys) {
            BlockState s = cells.get(k);
            int x = (k & 255) - 32, z = (k >> 8 & 255) - 32, y = (k >> 16) - 32;
            if (s.getBlock() instanceof StairBlock) out.put(k, s.setValue(StairBlock.SHAPE, shape(s, x, y, z)));
            else if (s.getBlock() instanceof WallBlock) out.put(k, joined(s, x, y, z));
        }
        cells.putAll(out);
    }

    private StairsShape shape(BlockState s, int x, int y, int z) {
        Direction f = s.getValue(StairBlock.FACING);
        BlockState a = stairAt(s, x + f.getStepX(), y, z + f.getStepZ());
        if (a != null) {
            Direction g = a.getValue(StairBlock.FACING);
            if (g.getAxis() != f.getAxis() && differs(s, x, y, z, g.getOpposite())) return g == f.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        BlockState b = stairAt(s, x - f.getStepX(), y, z - f.getStepZ());
        if (b != null) {
            Direction g = b.getValue(StairBlock.FACING);
            if (g.getAxis() != f.getAxis() && differs(s, x, y, z, g)) return g == f.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }
        return StairsShape.STRAIGHT;
    }

    private @Nullable BlockState stairAt(BlockState like, int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s != null && s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == like.getValue(StairBlock.HALF) ? s : null;
    }

    private boolean differs(BlockState s, int x, int y, int z, Direction g) {
        BlockState n = stairAt(s, x + g.getStepX(), y, z + g.getStepZ());
        return n == null || n.getValue(StairBlock.FACING) != s.getValue(StairBlock.FACING);
    }

    private BlockState joined(BlockState s, int x, int y, int z) {
        boolean[] on = new boolean[4];
        BlockState above = get(x, y + 1, z);
        for (int i = 0; i < 4; i++) {
            Direction g = Direction.from2DDataValue(i);
            BlockState n = get(x + g.getStepX(), y, z + g.getStepZ());
            on[i] = n != null && (n.getBlock() instanceof WallBlock || n.getBlock() instanceof IronBarsBlock || n.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        }
        boolean straight = on[0] && on[2] && !on[1] && !on[3] || on[1] && on[3] && !on[0] && !on[2];
        return s.setValue(WallBlock.SOUTH_WALL, side(on[0])).setValue(WallBlock.WEST_WALL, side(on[1])).setValue(WallBlock.NORTH_WALL, side(on[2]))
                .setValue(WallBlock.EAST_WALL, side(on[3])).setValue(WallBlock.UP, !straight || above != null && !above.isAir());
    }

    private static WallSide side(boolean on) { return on ? WallSide.LOW : WallSide.NONE; }

    /** The other way round, left for right: half of the houses of a kind stand so. */
    boolean mirrored;

    int at(int x) { return mirrored ? w - 1 - x : x; }

    int highest() {
        int m = 0;
        for (Map.Entry<Integer, BlockState> e : cells.entrySet()) if (!e.getValue().isAir()) m = Math.max(m, (e.getKey() >> 16) - 32);
        return m;
    }

    void lay(BuildingKit.BuildCtx ctx) {
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, Math.min(highest() + 1, ctx.lot.type().heightAbove()));
        Rotation turn = switch (ctx.lot.facing()) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        cells.forEach((k, s) -> ctx.set(at((k & 255) - 32), (k >> 16) - 32, (k >> 8 & 255) - 32, (mirrored ? s.mirror(Mirror.FRONT_BACK) : s).rotate(turn)));
    }
}
