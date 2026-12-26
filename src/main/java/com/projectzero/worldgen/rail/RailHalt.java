package com.projectzero.worldgen.rail;

import com.projectzero.registry.ModStreetscape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * A stopover on a line (DESIGN-DOCUMENT §16f, owner 2026-12-25: "there could also be stopover stations"): one platform
 * beside the track with a shelter, benches, lamps, the place's name and two bells to call a train with, one for each
 * way. {@link RailPlan} keeps the line level and in the open where one stands.
 *
 * @param cell the cell of the line at the platform's middle
 * @param half cells of platform to either side of it
 * @param side which side of the track it is on, going out from the line's own town: 1 right, -1 left
 * @param y    rail level there; the platform's top is two above it
 */
public record RailHalt(RailLine line, int cell, int half, int side, int y, String name) {
    /** Rows of the platform, from the track's centre: its edge, and its back. */
    private static final int EDGE = 3, BACK = 7;

    private static final List<String> FIRST = List.of("Alder", "Bracken", "Cinder", "Dove", "Fern", "Gorse", "Hazel", "Larch",
            "Linnet", "Moss", "Otter", "Plover", "Rowan", "Sorrel", "Teasel", "Thistle", "Willow", "Wren");
    private static final List<String> SECOND = List.of("bank", "bourne", "combe", "croft", "dell", "ford", "gate", "holt", "ley",
            "mere", "moor", "stile", "wick", "worth");
    private static final List<String> TEMPLE_FIRST = List.of("Crane", "Still Bell", "Nine Pines", "Plum", "Moon Gate", "Long Cloud",
            "White Lotus", "Lantern", "Old Bamboo", "Quiet Carp");
    private static final List<String> TEMPLE_SECOND = List.of("Rest", "Terrace", "Landing", "Slope");

    static String nameAt(boolean temple, int x, int z) {
        long h = (x * 341873128712L) ^ (z * 132897987541L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        List<String> a = temple ? TEMPLE_FIRST : FIRST, b = temple ? TEMPLE_SECOND : SECOND;
        String s = a.get(Math.floorMod(h, a.size())), t = b.get(Math.floorMod(h >> 11, b.size()));
        return temple ? s + " " + t : s + t + " Halt";
    }

    /** What tells this halt from any other. */
    public String key() {
        return line.cx[cell] + ":" + line.cz[cell];
    }

    private int dx() { return line.dirX[cell]; }

    private int dz() { return line.dirZ[cell]; }

    /** The block {@code along} cells further out along the line from the middle and {@code off} rows from the track's centre. */
    public BlockPos at(int along, int off, int yy) {
        return new BlockPos(line.cx[cell] + dx() * along - dz() * side * off, yy, line.cz[cell] + dz() * along + dx() * side * off);
    }

    /** From the track toward the platform. */
    public Direction out() {
        return Direction.fromDelta(-dz() * side, 0, dx() * side);
    }

    private Direction ahead() {
        return Direction.fromDelta(dx(), 0, dz());
    }

    /** The bell that calls a train on to the town the line leads to, or back to the line's own town. */
    public BlockPos bell(boolean onward) {
        return at(onward ? half - 4 : 4 - half, 6, y + 3);
    }

    // ------------------------------------------------------------------ building

    /** The part of the halt inside one chunk. */
    void build(WorldGenLevel level, ServerLevel server, RailStyle st, int x0, int z0, boolean live) {
        new Builder(level, server, st, x0, z0, live).run();
    }

    private final class Builder {
        final WorldGenLevel level;
        final ServerLevel server;
        final RailStyle st;
        final int x0, z0, top = y + 2;
        final boolean live, city;
        final Block plank, stair, fence, slab;

        Builder(WorldGenLevel level, ServerLevel server, RailStyle st, int x0, int z0, boolean live) {
            this.level = level;
            this.server = server;
            this.st = st;
            this.x0 = x0;
            this.z0 = z0;
            this.live = live;
            city = st.modern();
            boolean dark = st == RailStyle.MAIN_WET || st == RailStyle.COUNTRY_WET, dry = st == RailStyle.SAND || st == RailStyle.RED_SAND;
            plank = dark ? Blocks.DARK_OAK_PLANKS : dry ? Blocks.ACACIA_PLANKS : Blocks.SPRUCE_PLANKS;
            stair = dark ? Blocks.DARK_OAK_STAIRS : dry ? Blocks.ACACIA_STAIRS : Blocks.SPRUCE_STAIRS;
            fence = dark ? Blocks.DARK_OAK_FENCE : dry ? Blocks.ACACIA_FENCE : Blocks.SPRUCE_FENCE;
            slab = dark ? Blocks.DARK_OAK_SLAB : dry ? Blocks.ACACIA_SLAB : Blocks.SPRUCE_SLAB;
        }

        boolean mine(BlockPos p) {
            return p.getX() >= x0 && p.getX() < x0 + 16 && p.getZ() >= z0 && p.getZ() < z0 + 16;
        }

        void set(int u, int o, int yy, BlockState s) {
            BlockPos p = at(u, o, yy);
            if (mine(p)) level.setBlock(p, s, 2);
        }

        /** Set, and joined to what it stands beside. */
        void joined(int u, int o, int yy, BlockState s) {
            BlockPos p = at(u, o, yy);
            if (!mine(p)) return;
            level.setBlock(p, s, 2);
            level.setBlock(p, Block.updateFromNeighbourShapes(s, level, p), 2);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d);
                BlockState n = level.getBlockState(q);
                if (n.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock) {
                    level.setBlock(q, Block.updateFromNeighbourShapes(n, level, q), 2);
                }
            }
        }

        void run() {
            for (int u = -half - 3; u <= half + 3; u++) {
                for (int o = EDGE; o <= BACK + 2; o++) if (mine(at(u, o, 0))) ground(u, o);
            }
            for (int u = -half; u <= half; u++) if (Math.abs(u) > 5) railing(u);
            for (int s = -1; s <= 1; s += 2) {
                bellPost(s);
                lamp(s * (half - 9));
                if (half > 20) lamp(s * 10);
            }
            shelter();
        }

        /** One column of the platform, its foundation, the steps at its ends and the cleared strip round it. */
        void ground(int u, int o) {
            BlockPos p = at(u, o, 0);
            int past = Math.abs(u) - half, g = floor(p.getX(), p.getZ());
            for (int yy = top; yy <= Math.max(top + 6, g + 1); yy++) {
                BlockState s = level.getBlockState(p.atY(yy));
                if (s.is(net.minecraft.tags.BlockTags.LOGS)) RailLineBuilder.wholeTree(level, p.atY(yy), x0, z0, live);
                if (!s.isAir()) set(u, o, yy, Blocks.AIR.defaultBlockState());
            }
            if (o > BACK) {
                // a ledge behind the railing, held up by the bank or a wall
                for (int yy = Math.max(g + 1, y - 8); yy <= y; yy++) set(u, o, yy, o == BACK + 1 ? st.body(p.getX(), yy, p.getZ()) : Blocks.DIRT.defaultBlockState());
                for (int yy = y + 1; yy <= Math.min(g, top + 4); yy++) set(u, o, yy, Blocks.AIR.defaultBlockState());
                set(u, o, y, Blocks.GRASS_BLOCK.defaultBlockState());
                return;
            }
            for (int yy = Math.max(level.getMinBuildHeight(), Math.min(g, y - 1)); yy <= y - 1; yy++) set(u, o, yy, st.body(p.getX(), yy, p.getZ()));
            if (past > 0) {
                // two steps down to the lineside
                Direction up = u > 0 ? ahead().getOpposite() : ahead();
                BlockState step = (city ? Blocks.STONE_STAIRS : stair).defaultBlockState().setValue(StairBlock.FACING, up);
                set(u, o, y, past == 1 ? st.body(p.getX(), y, p.getZ()) : past == 2 ? step : Blocks.AIR.defaultBlockState());
                set(u, o, y + 1, past == 1 ? step : Blocks.AIR.defaultBlockState());
                if (past == 3) set(u, o, y - 1, Blocks.DIRT_PATH.defaultBlockState());
                return;
            }
            set(u, o, y, st.body(p.getX(), y, p.getZ()));
            set(u, o, y + 1, o == EDGE ? st.trim() : city ? Blocks.SMOOTH_STONE.defaultBlockState() : plank.defaultBlockState());
        }

        /** The highest solid block of a column, trees and plants not counted. */
        int floor(int x, int z) {
            int yy = level.getHeight(live ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG, x, z) + 2;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, yy, z);
            while (yy > level.getMinBuildHeight()) {
                BlockState s = level.getBlockState(p.setY(yy));
                if (!s.isAir() && !s.canBeReplaced() && s.getFluidState().isEmpty() && !s.is(net.minecraft.tags.BlockTags.LOGS)
                        && !s.is(net.minecraft.tags.BlockTags.LEAVES) && s.isSolidRender(level, p)) return yy;
                yy--;
            }
            return yy;
        }

        void railing(int u) {
            joined(u, BACK, top, city ? ModStreetscape.PROMENADE_RAILING.get().defaultBlockState() : fence.defaultBlockState());
        }

        void lamp(int u) {
            for (int k = 0; k < 3; k++) joined(u, BACK, top + k, (city ? Blocks.IRON_BARS : fence).defaultBlockState());
            set(u, BACK, top + 3, (city ? Blocks.SEA_LANTERN : Blocks.LANTERN).defaultBlockState());
            bench(u + 2);
            bench(u + 3);
        }

        void bench(int u) {
            set(u, 6, top, (city ? Blocks.STONE_STAIRS : stair).defaultBlockState().setValue(StairBlock.FACING, out()));
        }

        void bellPost(int s) {
            boolean onward = s > 0;
            BlockPos b = bell(onward);
            int u = s * (half - 4);
            set(u, 6, top, (city ? Blocks.POLISHED_ANDESITE : Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState());
            if (mine(b)) level.setBlock(b, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR)
                    .setValue(BellBlock.FACING, out()), 2);
            RailNetwork.Town t = onward ? line.to : line.from;
            sign(u - s, "Ring the bell", "for a train to", line.terminus() ? line.from : t);
        }

        void sign(int u, String a, String b, RailNetwork.Town to) {
            BlockPos p = at(u, 6, top);
            if (!mine(p)) return;
            level.setBlock(p, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION,
                    RotationSegment.convertToSegment(out().getOpposite())), 2);
            write(p, "", a, b, RailNetwork.nameOf(server, to));
        }

        void write(BlockPos p, String... rows) {
            if (!(level.getBlockEntity(p) instanceof SignBlockEntity sign)) return;
            SignText text = new SignText();
            for (int i = 0; i < 4 && i < rows.length; i++) text = text.setMessage(i, Component.literal(rows[i]));
            // written as saved data: a sign in a chunk still being made has no level yet, and setText asks for one
            var nbt = new net.minecraft.nbt.CompoundTag();
            var ops = server.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            nbt.put("front_text", SignText.DIRECT_CODEC.encodeStart(ops, text).getOrThrow());
            nbt.putBoolean("is_waxed", true);
            sign.loadWithComponents(nbt, server.registryAccess());
        }

        /** A roof on posts over benches, a back wall with windows, and the name of the place on it. */
        void shelter() {
            BlockState wall = city ? Blocks.SMOOTH_STONE.defaultBlockState() : plank.defaultBlockState();
            BlockState post = city ? st.steel() : st.log();
            for (int u = -5; u <= 5; u++) {
                boolean end = Math.abs(u) == 5;
                for (int k = 0; k < 4; k++) {
                    boolean window = k == 1 && !end && Math.abs(u) != 2;
                    set(u, BACK, top + k, end ? post : window ? Blocks.GLASS_PANE.defaultBlockState() : wall);
                    if (window) joined(u, BACK, top + k, Blocks.GLASS_PANE.defaultBlockState());
                }
                if (end) for (int k = 0; k < 4; k++) set(u, 4, top + k, post);
                if (Math.abs(u) >= 1 && Math.abs(u) <= 4) bench(u);
            }
            for (int u = -6; u <= 6; u++) {
                for (int o = EDGE; o <= BACK + 1; o++) {
                    boolean rim = Math.abs(u) == 6 || o == EDGE || o == BACK + 1;
                    BlockState roof = city ? st.cap() : slab.defaultBlockState();
                    if (roof.hasProperty(SlabBlock.TYPE)) roof = roof.setValue(SlabBlock.TYPE, rim ? SlabType.BOTTOM : SlabType.DOUBLE);
                    set(u, o, top + 4, roof);
                }
            }
            for (int s = -1; s <= 1; s += 2) {
                set(s * 3, 5, top + 3, city ? Blocks.SEA_LANTERN.defaultBlockState()
                        : Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
            BlockPos p = at(0, BACK - 1, top + 2);
            if (mine(p)) {
                level.setBlock(p, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, out().getOpposite()), 2);
                write(p, "", name, "", "");
            }
        }
    }

    /** Whether a bell on this block may be a halt's: most bells hang in villages, and theirs need no looking up. */
    public static boolean bellPost(BlockState s) {
        return s.is(Blocks.POLISHED_ANDESITE) || s.is(Blocks.STRIPPED_SPRUCE_LOG);
    }

    /** Every halt near a place whose line is worked out already; never starts any work. */
    public static List<RailHalt> near(ServerLevel level, BlockPos p, int reach) {
        List<RailHalt> out = new ArrayList<>();
        for (RailLine l : RailNetwork.known(level, p.getX() >> 4, p.getZ() >> 4)) {
            for (RailHalt h : l.haltsIfReady()) {
                if (Math.abs(l.cx[h.cell] - p.getX()) <= reach && Math.abs(l.cz[h.cell] - p.getZ()) <= reach) out.add(h);
            }
        }
        return out;
    }
}
