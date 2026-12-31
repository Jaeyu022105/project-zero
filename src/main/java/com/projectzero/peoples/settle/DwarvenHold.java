package com.projectzero.peoples.settle;

import com.projectzero.peoples.People;
import com.projectzero.peoples.settle.Blueprint.Mode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;

import java.util.ArrayList;
import java.util.List;

/**
 * A dwarven hold (DESIGN-DOCUMENT.md §48): a gate between two stone smiths in a mountainside, a long stair down, and at
 * the foot of it a pillared hall with the Great Forge at its head, homes and a mine on one side, the brewhall and the
 * rune ring on the other. Every room has a shell of its own, so caves and water stay outside.
 *
 * <p>Drawn in the hold's own directions: u goes into the mountain, v to the right of somebody walking in.
 */
public final class DwarvenHold extends Draw {
    /** How deep the great hall lies under the gate, and how far things reach along u and to each side. */
    public static final int DROP = 24, LENGTH = 124, SIDE = 53, TERRACE = 14;
    private static final int STAIR_END = 4 + DROP * 2, HALL_END = STAIR_END + 46, HALF = 17, HALL_HEIGHT = 19;

    private static final BlockState SHELL = st(Blocks.DEEPSLATE), COPPER = st(Blocks.WAXED_CUT_COPPER), GILT = st(Blocks.GILDED_BLACKSTONE), LANTERN = st(Blocks.LANTERN),
            HANG = hanging(Blocks.LANTERN), CHAIN = st(Blocks.CHAIN), GLOW = st(Blocks.WAXED_COPPER_BULB).setValue(BlockStateProperties.LIT, true), LAVA = st(Blocks.LAVA),
            BARS = st(Blocks.IRON_BARS), PLANK = st(Blocks.SPRUCE_PLANKS);

    private final BlockPos door;
    private final Direction in, right;
    private BlockPos arena, table;
    private final List<BlockPos> beds = new ArrayList<>(), stones = new ArrayList<>(), rooms = new ArrayList<>();

    public DwarvenHold(BlockPos door, Direction in, long seed, String town) {
        super(seed, town);
        this.door = door;
        this.in = in;
        this.right = in.getClockWise();
        gate();
        stairway();
        hall();
        forge();
        homes();
        mine();
        brewhall();
        runeRing();
        people();
    }

    public Blueprint blueprint() { return bp; }

    public BlockPos arena() { return arena; }

    @Override
    BlockState nameStone() { return nameStone(People.DWARVES); }

    // ------------------------------------------------------------------ drawing in the hold's directions

    private BlockPos w(int u, int v, int y) {
        return new BlockPos(door.getX() + in.getStepX() * u + right.getStepX() * v, door.getY() + y, door.getZ() + in.getStepZ() * u + right.getStepZ() * v);
    }

    private void p(int u, int v, int y, BlockState s) { p(u, v, y, s, Mode.FIRM); }

    private void p(int u, int v, int y, BlockState s, Mode m) {
        BlockPos b = w(u, v, y);
        bp.put(b.getX(), b.getY(), b.getZ(), s, m);
    }

    private void fill(int u0, int u1, int v0, int v1, int y0, int y1, BlockState s) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) for (int y = y0; y <= y1; y++) p(u, v, y, s);
    }

    private Direction dir(int du, int dv) { return du > 0 ? in : du < 0 ? in.getOpposite() : dv > 0 ? right : right.getOpposite(); }

    private static BlockState face(BlockState s, Direction d) {
        return s.hasProperty(HorizontalDirectionalBlock.FACING) ? s.setValue(HorizontalDirectionalBlock.FACING, d) : s.hasProperty(BarrelBlock.FACING) ? s.setValue(BarrelBlock.FACING, d) : s;
    }

    private BlockState wall(int u, int v, int y) {
        int h = hash(u >> 1, y >> 1, v >> 1) % 100;
        return h < 14 ? st(Blocks.CRACKED_DEEPSLATE_BRICKS) : h < 40 ? st(Blocks.TUFF_BRICKS) : st(Blocks.DEEPSLATE_BRICKS);
    }

    private BlockState floor(int u, int v) {
        return Math.floorMod(u, 6) == 0 || Math.floorMod(v, 6) == 0 ? st(Blocks.POLISHED_TUFF) : hash(u, 1, v) % 9 == 0 ? st(Blocks.CRACKED_DEEPSLATE_TILES) : st(Blocks.DEEPSLATE_TILES);
    }

    /** An empty room between two corners (inside measures) with a shell two thick. */
    private void room(int u0, int u1, int v0, int v1, int y0, int h) {
        for (int u = u0 - 2; u <= u1 + 2; u++) for (int v = v0 - 2; v <= v1 + 2; v++) for (int y = y0 - 2; y <= y0 + h + 1; y++) {
            int out = Math.max(Math.max(Math.max(u0 - u, u - u1), Math.max(v0 - v, v - v1)), Math.max(y0 - y, y - (y0 + h - 1)));
            if (out <= 0) p(u, v, y, st(Blocks.AIR));
            else if (out == 1) p(u, v, y, y < y0 ? floor(u, v) : y == y0 ? st(Blocks.POLISHED_DEEPSLATE) : y == y0 + h - 1 && (u < u0 || u > u1 || v < v0 || v > v1) ? st(Blocks.CHISELED_TUFF_BRICKS) : wall(u, v, y));
            else p(u, v, y, SHELL);
        }
    }

    /** A doorway through a wall along v (side = 1 or -1), three wide, under an arch. */
    private void archV(int u, int v0, int v1, int y0) {
        for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) for (int k = -3; k <= 3; k++) for (int y = y0 - 1; y <= y0 + 5; y++) {
            boolean open = Math.abs(k) <= 1 && y >= y0 && y <= y0 + 3 - (Math.abs(k) == 1 ? 1 : 0);
            p(u + k, v, y, open ? st(Blocks.AIR) : y < y0 ? floor(u + k, v) : Math.abs(k) == 2 || y == y0 + 4 ? st(Blocks.POLISHED_DEEPSLATE) : wall(u + k, v, y));
        }
        for (int s = -1; s <= 1; s += 2) p(u + s, v0, y0 + 3, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, dir(s, 0), true));
        p(u, v0, y0 + 4, GLOW);
    }

    // ------------------------------------------------------------------ outside

    private void gate() {
        // terrace on its own footing, the hillside cut back over it
        for (int u = -TERRACE; u < 0; u++) for (int v = -14; v <= 14; v++) {
            boolean edge = u == -TERRACE || Math.abs(v) == 14;
            p(u, v, -1, edge ? st(Blocks.POLISHED_DEEPSLATE) : Math.abs(v) <= 1 && Math.floorMod(u, 4) == 0 ? COPPER : floor(u, v), Mode.POST);
            for (int y = 0; y < 26; y++) p(u, v, y, st(Blocks.AIR));
            if (edge && Math.abs(v) > 3) {
                p(u, v, 0, st(Blocks.POLISHED_DEEPSLATE_WALL));
                if (Math.floorMod(u + v, 5) == 0) p(u, v, 1, LANTERN);
            }
        }
        for (int k = 0; k < 24; k++) for (int v = -3; v <= 3; v++) {          // steps down to the land in front
            p(-TERRACE - 1 - k, v, -1 - k, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, in, false), Mode.SOFT);
            p(-TERRACE - 1 - k, v, -2 - k, st(Blocks.DEEPSLATE_BRICKS), Mode.SOFT);
        }
        // the front: a stepped gable of dressed stone with the gate in a deep arch
        for (int v = -15; v <= 15; v++) {
            int top = 24 - Math.max(0, (Math.abs(v) - 6)) * 6 / 5;
            for (int y = -2; y <= top; y++) for (int u = 0; u <= 6; u++) {
                double arch = Math.hypot(v, Math.max(0, y - 6));
                int lip = u < 2 ? 5 + (1 - u) : 4;
                BlockState s;
                if (y >= 0 && arch < lip - 0.4) s = st(Blocks.AIR);
                else if (u == 0) {
                    boolean column = Math.abs(v) == 7 || Math.abs(v) == 8 || Math.abs(v) == 14;
                    boolean rim = arch < 7.3 && y >= 0;
                    s = rim ? (Math.floorMod(v * 3 + y, 5) == 0 ? GILT : st(Blocks.POLISHED_BLACKSTONE)) : y == top ? COPPER : y == top - 1 ? st(Blocks.CHISELED_DEEPSLATE)
                            : column ? st(Blocks.POLISHED_DEEPSLATE) : wall(u, v, y);
                } else s = u == 6 || y == top ? st(Blocks.DEEPSLATE_BRICKS) : wall(u, v, y);
                p(u, v, y, s);
            }
        }
        // over the gate: a hammer and anvil in copper, with a lit rune on either side
        for (int v = -3; v <= 3; v++) p(-1, v, 15, COPPER);
        for (int v = -2; v <= 2; v++) p(-1, v, 14, COPPER);
        for (int v = -1; v <= 1; v++) p(-1, v, 13, COPPER);
        for (int y = 17; y <= 20; y++) p(-1, 0, y, GILT);
        for (int v = -2; v <= 2; v++) for (int y = 20; y <= 21; y++) p(-1, v, y, st(Blocks.POLISHED_BLACKSTONE));
        for (int s = -1; s <= 1; s += 2) for (int[] r : new int[][]{{10, 9}, {10, 10}, {10, 11}, {10, 12}, {11, 12}, {11, 10}, {12, 9}, {12, 11}}) p(0, s * r[0], r[1] + 3, GLOW);
        for (int s = -1; s <= 1; s += 2) statue(-5, s * 10);
    }

    /** A stone smith twelve blocks tall, both hands on the haft of a hammer set on its head. */
    private void statue(int u, int v) {
        BlockState body = st(Blocks.POLISHED_TUFF), dark = st(Blocks.POLISHED_DEEPSLATE), beard = st(Blocks.SMOOTH_BASALT);
        fill(u - 2, u + 2, v - 3, v + 3, 0, 1, st(Blocks.CHISELED_DEEPSLATE));
        for (int s = -1; s <= 1; s += 2) {
            fill(u - 1, u + 1, v + (s < 0 ? -2 : 1), v + (s < 0 ? -1 : 2), 2, 4, dark);       // boots and legs
            fill(u - 1, u, v + s * 3, v + s * 3, 7, 9, body);                                 // upper arms
            fill(u - 2, u - 1, v + (s < 0 ? -3 : 2), v + (s < 0 ? -2 : 3), 6, 7, body);
            p(u, v + s * 3, 10, COPPER);
        }
        fill(u - 1, u + 1, v - 2, v + 2, 5, 9, body);
        fill(u - 1, u + 1, v - 2, v + 2, 5, 5, COPPER);
        fill(u - 1, u + 1, v - 1, v + 1, 10, 12, body);                                       // head
        fill(u - 1, u + 1, v - 1, v + 1, 13, 13, dark);
        p(u, v, 14, GILT);
        for (int s = -1; s <= 1; s += 2) p(u, v + s * 2, 12, face(stair(Blocks.POLISHED_DEEPSLATE_STAIRS, dir(0, -s), false), dir(0, -s)));
        fill(u - 2, u - 2, v - 1, v + 1, 9, 10, beard);
        fill(u - 2, u - 2, v, v, 7, 8, beard);
        p(u - 2, v, 11, st(Blocks.POLISHED_TUFF_SLAB));
        for (int s = -1; s <= 1; s += 2) p(u - 1, v + s, 12, GLOW);                           // eyes under the helmet
        for (int y = 3; y <= 6; y++) p(u - 3, v, y, st(Blocks.DARK_OAK_FENCE));
        fill(u - 3, u - 3, v - 2, v + 2, 1, 2, st(Blocks.POLISHED_BLACKSTONE));
    }

    private void stairway() {
        for (int u = 4; u <= STAIR_END + 1; u++) {
            double s = Math.max(-DROP, -(u - 4) * 0.5);
            int f = Mth.floor(s);
            for (int v = -6; v <= 6; v++) for (int y = f - 3; y <= f + 10; y++) {
                if (u < 7 && y > -1) continue;            // the gate has drawn itself
                double arch = Math.hypot(v, Math.max(0, y - f - 4));
                boolean open = arch < 4.4 && y >= f;
                p(u, v, y, open ? st(Blocks.AIR) : arch < 5.4 && y >= f - 1 ? (y > f + 3 ? st(Blocks.TUFF_BRICKS) : wall(u, v, y)) : y < f && Math.abs(v) < 5 ? st(Blocks.DEEPSLATE_TILES) : SHELL);
            }
            for (int v = -4; v <= 4; v++) {
                p(u, v, f - 1, Math.abs(v) == 4 ? st(Blocks.POLISHED_DEEPSLATE) : Math.abs(v) <= 1 && u % 4 == 0 ? COPPER : st(Blocks.DEEPSLATE_TILES));
                if (s > f) p(u, v, f, slab(Math.abs(v) == 4 ? Blocks.POLISHED_DEEPSLATE_SLAB : Blocks.DEEPSLATE_TILE_SLAB, false));
            }
            if (u > 8 && u % 6 == 0) for (int sd = -1; sd <= 1; sd += 2) {
                for (int y = f; y <= f + 5; y++) p(u, sd * 5, y, y == f + 3 ? GLOW : st(Blocks.POLISHED_DEEPSLATE));
                p(u, sd * 4, f + 6, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, dir(0, sd), true));
            }
        }
    }

    // ------------------------------------------------------------------ the great hall

    private void hall() {
        int y0 = -DROP;
        room(STAIR_END + 2, HALL_END, -HALF, HALF, y0, HALL_HEIGHT);
        for (int u = STAIR_END + 2; u <= HALL_END; u++) for (int v = -HALF; v <= HALF; v++) {
            int up = (int) Math.round(Math.sqrt(Math.max(0, 1 - v * v / 420.0)) * 9) + 10;     // a barrel roof
            for (int y = up; y < HALL_HEIGHT; y++) p(u, v, y0 + y, y == up && Math.floorMod(u - STAIR_END, 9) < 2 ? st(Blocks.POLISHED_DEEPSLATE) : wall(u, v, y));
            if (Math.abs(v) <= 3) p(u, v, y0 - 1, Math.abs(v) == 3 ? (Math.floorMod(u - STAIR_END, 9) == 2 ? GLOW : COPPER) : Math.abs(v) == 0 && u % 5 == 0 ? GILT : st(Blocks.POLISHED_DEEPSLATE));
        }
        // where the stair comes in
        for (int u = STAIR_END; u <= STAIR_END + 1; u++) for (int v = -3; v <= 3; v++) for (int y = 0; y < 8 - Math.abs(v) / 2; y++) p(u, v, y0 + y, st(Blocks.AIR));
        // pillars with lava light behind bars at their feet, braziers between them
        for (int u = STAIR_END + 7; u < HALL_END; u += 9) for (int s = -1; s <= 1; s += 2) {
            int v = s * 9;
            for (int du = -1; du <= 1; du++) for (int dv = -1; dv <= 1; dv++) for (int y = 0; y < 18; y++) {
                boolean corner = du != 0 && dv != 0;
                p(u + du, v + dv, y0 + y, y < 2 || y == 11 ? st(Blocks.CHISELED_DEEPSLATE) : y == 5 && !corner ? GLOW : corner ? st(Blocks.POLISHED_DEEPSLATE) : y % 4 == 3 ? COPPER : st(Blocks.TUFF_BRICKS));
            }
            for (int k = 0; k < 4; k++) {
                int du = k == 0 ? 2 : k == 1 ? -2 : 0, dv = k == 2 ? 2 : k == 3 ? -2 : 0;
                for (int t = -1; t <= 1; t++) p(u + du + (du == 0 ? t : 0), v + dv + (dv == 0 ? t : 0), y0 + 12, stair(Blocks.POLISHED_DEEPSLATE_STAIRS, dir(-Integer.signum(du), -Integer.signum(dv)), true));
            }
        }
        for (int u = STAIR_END + 11; u < HALL_END - 4; u += 9) {
            for (int y = 9; y < 18; y++) p(u, 0, y0 + y, CHAIN);
            // lamps let into the floor of the side aisles
            for (int side = -1; side <= 1; side += 2) p(u, side * 14, y0 - 1, GLOW);
            for (int[] c : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
                p(u + c[0], c[1], y0 + 8, c[0] == 0 && c[1] == 0 ? GLOW : COPPER);
                if (Math.abs(c[0]) + Math.abs(c[1]) == 2) p(u + c[0], c[1], y0 + 7, HANG);
            }
        }
        // stalls along the right wall
        String[] trades = {"gemcutter", "stonemason", "chronicler"};
        for (int k = 0; k < 3; k++) stall(STAIR_END + 6 + k * 7 + (k > 0 ? 7 : 0), trades[k]);
    }

    private final java.util.Map<String, BlockPos> work = new java.util.HashMap<>();

    private void stall(int u, String trade) {
        int y0 = -DROP;
        for (int k = -2; k <= 2; k++) {
            p(u + k, 13, y0, Math.abs(k) == 2 ? st(Blocks.POLISHED_DEEPSLATE) : slab(Blocks.SPRUCE_SLAB, true));
            for (int v = 13; v <= 17; v++) p(u + k, v, y0 + 4, Math.floorMod(k, 2) == 0 ? st(Blocks.ORANGE_WOOL) : st(Blocks.BROWN_WOOL));
        }
        for (int k = -2; k <= 2; k += 4) for (int y = 1; y < 4; y++) p(u + k, 13, y0 + y, st(Blocks.SPRUCE_FENCE));
        p(u, 14, y0 + 3, HANG);
        BlockState[] back = switch (trade) {
            case "gemcutter" -> new BlockState[]{st(Blocks.AMETHYST_BLOCK), st(Blocks.GRINDSTONE).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR), st(Blocks.EMERALD_BLOCK)};
            case "stonemason" -> new BlockState[]{st(Blocks.STONECUTTER), st(Blocks.POLISHED_GRANITE), st(Blocks.CHISELED_TUFF)};
            default -> new BlockState[]{st(Blocks.BOOKSHELF), st(Blocks.LECTERN), st(Blocks.CARTOGRAPHY_TABLE)};
        };
        for (int k = 0; k < 3; k++) p(u - 1 + k, 17, y0, face(back[k], dir(0, -1)));
        work.put(trade, w(u, 15, y0));
    }

    // ------------------------------------------------------------------ the forge

    private void forge() {
        int y0 = -DROP, mid = HALL_END + 13;
        room(HALL_END + 3, HALL_END + 22, -15, 15, y0, 16);
        for (int v = -5; v <= 5; v++) for (int y = 0; y < 11 - Math.abs(v) / 2; y++) for (int u = HALL_END + 1; u <= HALL_END + 2; u++) p(u, v, y0 + y, Math.abs(v) == 5 || y == 10 - Math.abs(v) / 2 ? COPPER : st(Blocks.AIR));
        // lava falls down the back wall into a pool that runs round the anvil on both sides
        for (int u = HALL_END + 3; u <= HALL_END + 22; u++) for (int v = -15; v <= 15; v++) {
            boolean pool = Math.abs(v) >= 9 && Math.abs(v) <= 12 && u > HALL_END + 5 || u >= HALL_END + 19 && Math.abs(v) <= 12;
            boolean rim = !pool && (Math.abs(v) >= 8 && Math.abs(v) <= 13 && u > HALL_END + 4 || u >= HALL_END + 18 && Math.abs(v) <= 13);
            if (pool) {
                p(u, v, y0 - 2, SHELL);
                p(u, v, y0 - 1, LAVA);
                p(u, v, y0 - 3, SHELL);
            } else if (rim) {
                p(u, v, y0 - 1, st(Blocks.POLISHED_BLACKSTONE));
                if (!(Math.abs(v) >= 8 && Math.abs(v) <= 13 && u == HALL_END + 5) && (Math.abs(v) == 8 || u == HALL_END + 18)) p(u, v, y0, BARS);
            }
        }
        for (int v = -6; v <= 6; v += 6) {
            for (int y = 0; y < 12; y++) p(HALL_END + 22, v, y0 + y, LAVA);
            for (int dv = -1; dv <= 1; dv++) p(HALL_END + 22, v + dv, y0 + 12, GILT);
        }
        // the Great Anvil: no smith alive could use it, so the thane works at its foot
        fill(mid - 2, mid + 2, -4, 4, y0, y0, st(Blocks.POLISHED_BLACKSTONE_BRICKS));
        fill(mid - 1, mid + 1, -2, 2, y0 + 1, y0 + 2, st(Blocks.POLISHED_BLACKSTONE));
        fill(mid - 1, mid + 1, -4, 4, y0 + 3, y0 + 3, st(Blocks.IRON_BLOCK));
        fill(mid - 2, mid + 2, -5, 4, y0 + 4, y0 + 4, st(Blocks.IRON_BLOCK));
        p(mid, 5, y0 + 4, st(Blocks.IRON_BLOCK));
        p(mid, 6, y0 + 4, st(Blocks.SMOOTH_QUARTZ_SLAB).setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        for (int k = -1; k <= 1; k++) {
            int v = k * 5;
            p(mid - 6, v, y0, st(Blocks.ANVIL).setValue(AnvilBlock.FACING, dir(1, 0)));
            p(mid - 5, v + 1, y0, st(Blocks.WATER_CAULDRON).setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        }
        p(mid - 4, -6, y0, st(Blocks.SMITHING_TABLE));
        p(mid - 4, 6, y0, face(st(Blocks.BLAST_FURNACE), dir(-1, 0)));
        p(mid - 5, 7, y0, face(st(Blocks.BLAST_FURNACE), dir(0, -1)));
        for (int s = -1; s <= 1; s += 2) for (int u = HALL_END + 5; u < HALL_END + 18; u += 6) {
            for (int y = 9; y < 16; y++) p(u, s * 6, y0 + y, CHAIN);
            p(u, s * 6, y0 + 8, HANG);
        }
        work.put("forge_thane", w(mid - 7, 0, y0));
        work.put("runesmith", w(mid - 7, -5, y0));
        work.put("weaponsmith", w(mid - 7, 5, y0));
    }

    // ------------------------------------------------------------------ homes, mine, brewhall, ring

    private void homes() {
        int y0 = -DROP, u = STAIR_END + 12;
        room(u - 1, u + 1, -HALF - 30, -HALF - 3, y0, 5);
        archV(u, -HALF - 1, -HALF - 2, y0);
        for (int k = 0; k < 3; k++) for (int s = -1; s <= 1; s += 2) {
            int v = -HALF - 7 - k * 10, a = u + s * 4, b = u + s * 10;
            int lo = Math.min(a, b), hi = Math.max(a, b);
            room(lo, hi, v - 3, v + 3, y0, 5);
            for (int d = 2; d <= 3; d++) for (int y = 0; y < 3; y++) p(u + s * d, v, y0 + y, st(Blocks.AIR));
            for (int d = 2; d <= 3; d++) p(u + s * d, v, y0 - 1, st(Blocks.POLISHED_DEEPSLATE));
            // two beds along the far wall, a hearth between them, a chest at each foot
            for (int t = -1; t <= 1; t += 2) {
                Direction head = dir(0, t);
                BlockState bed = st(k == 0 ? Blocks.BROWN_BED : k == 1 ? Blocks.ORANGE_BED : Blocks.RED_BED).setValue(BedBlock.FACING, head);
                p(b, v + t * 3, y0, bed.setValue(BedBlock.PART, BedPart.HEAD));
                p(b, v + t * 2, y0, bed.setValue(BedBlock.PART, BedPart.FOOT));
                p(b - s, v + t * 3, y0, face(st(Blocks.BARREL), Direction.UP));
                p(b - s, v + t * 3, y0 + 1, st(Blocks.CANDLE).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
                beds.add(w(b, v + t * 3, y0));
                stones.add(w(u + s * 2, v + t * 2, y0 + 1));
            }
            p(b + s, v, y0, face(st(Blocks.FURNACE).setValue(BlockStateProperties.LIT, true), dir(-s, 0)));
            p(b + s, v, y0 + 1, GILT);
            for (int d = 5; d <= 7; d++) for (int t = -1; t <= 1; t++) p(u + s * d, v + t, y0, st(k == 0 ? Blocks.BROWN_CARPET : k == 1 ? Blocks.ORANGE_CARPET : Blocks.RED_CARPET));
            p(u + s * 7, v, y0 + 4, HANG);
            rooms.add(w(u + s * 6, v, y0));
        }
        for (int v = -HALF - 5; v > -HALF - 30; v -= 6) p(u, v, y0 + 4, HANG);
    }

    private void mine() {
        int y0 = -DROP, u = STAIR_END + 34;
        room(u - 2, u + 2, -HALF - 31, -HALF - 3, y0, 5);
        archV(u, -HALF - 1, -HALF - 2, y0);
        Block[] ores = {Blocks.DEEPSLATE_IRON_ORE, Blocks.DEEPSLATE_COAL_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.DEEPSLATE_GOLD_ORE};
        for (int v = -HALF - 31; v <= -HALF - 4; v++) {
            for (int s = -1; s <= 1; s += 2) for (int y = 0; y < 5; y++) {
                boolean ore = v < -HALF - 10 && hash(u + s, y, v >> 1) % 7 == 0;
                p(u + s * 3, v, y0 + y, ore ? st(ores[hash(v, y, s) % ores.length]) : hash(v, y, s) % 3 == 0 ? st(Blocks.COBBLED_DEEPSLATE) : SHELL);
            }
            p(u, v, y0 - 1, st(Blocks.COBBLED_DEEPSLATE));
            p(u, v, y0, st(Blocks.RAIL).setValue(RailBlock.SHAPE, in.getAxis() == Direction.Axis.Z ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH));
            if (Math.floorMod(v, 6) != 0) continue;
            for (int s = -1; s <= 1; s += 2) for (int y = 0; y < 4; y++) p(u + s * 2, v, y0 + y, st(Blocks.SPRUCE_LOG));
            for (int k = -2; k <= 2; k++) p(u + k, v, y0 + 4, log(Blocks.SPRUCE_LOG, in.getAxis()));
            p(u - 1, v, y0 + 3, HANG);
        }
        for (int[] c : new int[][]{{-2, -8}, {-2, -9}, {2, -14}}) p(u + c[0], -HALF + c[1], y0, face(st(Blocks.BARREL), Direction.UP));
        work.put("miner", w(u + 1, -HALF - 5, y0));
        work.put("delver", w(u - 1, -HALF - 22, y0));
    }

    private void brewhall() {
        int y0 = -DROP, u = STAIR_END + 13, u0 = u - 8, u1 = u + 6, v0 = HALF + 3, v1 = HALF + 18;
        room(u0, u1, v0, v1, y0, 7);
        archV(u, HALF + 1, HALF + 2, y0);
        // casks along the back, the bar in front of them
        for (int k = u0; k <= u1; k++) for (int y = 0; y < 4; y++) p(k, v1, y0 + y, Math.floorMod(k, 3) == 0 ? st(Blocks.SPRUCE_LOG) : face(st(Blocks.BARREL), dir(0, -1)));
        for (int k = u0 + 2; k <= u1 - 2; k++) p(k, v1 - 3, y0, slab(Blocks.SPRUCE_SLAB, true));
        p(u0 + 1, v1 - 2, y0, st(Blocks.BREWING_STAND));
        p(u0, v0 + 4, y0, face(st(Blocks.SMOKER), dir(1, 0)));
        p(u0, v0 + 5, y0, face(st(Blocks.CRAFTING_TABLE), dir(1, 0)));
        // a long hearth in the middle, benches and tables to both sides
        for (int k = -1; k <= 1; k++) p(u - 1 + k, v0 + 5, y0, k == 0 ? st(Blocks.CAMPFIRE) : st(Blocks.POLISHED_DEEPSLATE_SLAB));
        for (int s = -1; s <= 1; s += 2) for (int v = v0 + 3; v <= v0 + 8; v += 5) {
            int c = u - 1 + s * 4;
            p(c, v, y0, st(Blocks.SPRUCE_FENCE));
            p(c, v, y0 + 1, st(Blocks.BROWN_CARPET));
            p(c - 1, v, y0, stair(Blocks.SPRUCE_STAIRS, dir(-1, 0), false));
            p(c + 1, v, y0, stair(Blocks.SPRUCE_STAIRS, dir(1, 0), false));
        }
        for (int s = -1; s <= 1; s += 2) for (int v = v0 + 3; v <= v1 - 3; v += 5) {
            p(u - 1 + s * 4, v, y0 + 6, CHAIN);
            p(u - 1 + s * 4, v, y0 + 5, HANG);
        }
        table = w(u - 1, v0 + 2, y0);
        work.put("brewmaster", w(u - 1, v1 - 2, y0));
        work.put("hearthkeeper", w(u0 + 1, v0 + 4, y0));
    }

    /** Where a line is held and the last trial is fought. */
    private void runeRing() {
        int y0 = -DROP, u = STAIR_END + 36, v = HALF + 18;
        for (int du = -16; du <= 16; du++) for (int dv = -16; dv <= 16; dv++) {
            double r = Math.hypot(du, dv);
            if (r > 16.4) continue;
            int roof = 8 + (int) Math.round(4 * Math.sqrt(Math.max(0, 1 - r * r / 200)));
            for (int y = -3; y <= roof + 2; y++) {
                BlockState s;
                if (r > 15.2 || y == -3 || y > roof) s = SHELL;
                else if (r > 14.1) s = y == 4 && Math.floorMod((int) Math.round(Math.atan2(dv, du) * 24 / Math.PI), 4) == 0 ? GLOW : y == 0 || y == 7 ? st(Blocks.POLISHED_DEEPSLATE) : wall(du, dv, y);
                else if (y == roof) s = wall(du, dv, y);
                else if (y >= 0) s = st(Blocks.AIR);
                else if (y == -2) s = SHELL;
                else {
                    double a = Math.atan2(dv, du);
                    boolean rune = r > 8.6 && r < 9.6 || r > 4.4 && r < 5.4 || r > 5 && r < 9 && Math.abs(Math.sin(a * 4)) < 0.9 / r;
                    s = rune ? (hash(du, 2, dv) % 5 == 0 ? GILT : COPPER) : r > 12.6 ? st(Blocks.POLISHED_DEEPSLATE) : floor(du * 5 + 1, dv * 5 + 1);
                }
                p(u + du, v + dv, y0 + y, s);
            }
        }
        for (int k = 0; k < 8; k++) {
            double a = (k + 0.5) * Math.PI / 4;
            int a1 = u + (int) Math.round(Math.cos(a) * 13), a2 = v + (int) Math.round(Math.sin(a) * 13);
            p(a1, a2, y0, st(Blocks.POLISHED_BLACKSTONE_WALL));
            p(a1, a2, y0 + 1, st(Blocks.MAGMA_BLOCK));
            p(a1, a2, y0 + 2, LANTERN);
        }
        // a wheel of lanterns over the middle, and lamps in the outer rune
        for (int y = 8; y < 13; y++) p(u, v, y0 + y, CHAIN);
        for (int du = -4; du <= 4; du++) for (int dv = -4; dv <= 4; dv++) {
            double r = Math.hypot(du, dv);
            boolean rim = r > 3.3 && r < 4.3;
            if (!rim && (du != 0 && dv != 0 || r > 4.3)) continue;
            p(u + du, v + dv, y0 + 7, du == 0 && dv == 0 ? GLOW : COPPER);
            if (rim && (du == 0 || dv == 0 || Math.abs(du) == Math.abs(dv))) p(u + du, v + dv, y0 + 6, HANG);
        }
        for (int k = 0; k < 8; k++) p(u + (int) Math.round(Math.cos(k * Math.PI / 4) * 9), v + (int) Math.round(Math.sin(k * Math.PI / 4) * 9), y0 - 1, GLOW);
        archV(u, HALF + 1, HALF + 5, y0);
        arena = w(u, v, y0);
    }

    // ------------------------------------------------------------------ who lives here

    private void people() {
        String[] who = {"forge_thane", "chronicler", "runesmith", "weaponsmith", "gemcutter", "stonemason", "brewmaster", "hearthkeeper", "miner", "delver", "shieldguard", "shieldguard"};
        work.put("shieldguard", w(STAIR_END + 5, -5, -DROP));
        BlockPos second = w(STAIR_END + 5, 5, -DROP);
        for (int i = 0; i < who.length; i++) {
            BlockPos at = i == who.length - 1 ? second : work.get(who[i]);
            boolean stall = who[i].equals("gemcutter") || who[i].equals("stonemason") || who[i].equals("chronicler") || who[i].equals("brewmaster");
            Direction look = stall ? dir(0, -1) : i >= 10 ? dir(-1, 0) : dir(1, 0);
            folk(stones.get(i), who[i], beds.get(i), at, table, table, i == 0 ? arena : null, look.toYRot());
        }
    }
}
