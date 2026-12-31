package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.mobs.elder.AncientDragonRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.DragonLairStructure.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

import static com.projectzero.worldgen.ScaldingGatePiece.hash;
import static com.projectzero.worldgen.ScaldingGatePiece.noise;

/**
 * An ancient dragon's lair (DESIGN-DOCUMENT §23f), clipped to each chunk's box: {@link #FLOOR} blocks of level ground
 * under the open sky, {@link #COVERS} standing stones that stop its breath, and a rim with four ways through that
 * runs out into the land. Nothing underfoot is slippery and no tree can root in it. Every random choice hashes the
 * block position, so neighbouring chunks agree.
 */
public class DragonLairPiece extends StructurePiece {
    /** Level ground out to here, and the end of the slope that joins it to the land. */
    public static final int FLOOR = 41, RIM = 66;
    private static final int COVERS = 7;
    private static final double COVER_RING = 27;
    private static final double WAY_HALF = 6.5;

    private final Kind kind;
    /** The middle of the floor. */
    private final BlockPos heart;
    /** The easiest of the four ways in. */
    private final double angle;

    public DragonLairPiece(Kind kind, BlockPos heart, double angle) {
        super(ModStructures.DRAGON_LAIR_PIECE.get(), 0, bounds(heart));
        this.kind = kind;
        this.heart = heart.immutable();
        this.angle = angle;
    }

    public DragonLairPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.DRAGON_LAIR_PIECE.get(), tag);
        this.kind = Kind.values()[Mth.clamp(tag.getInt("kind"), 0, Kind.values().length - 1)];
        this.heart = new BlockPos(tag.getInt("bx"), tag.getInt("by"), tag.getInt("bz"));
        this.angle = tag.getDouble("angle");
    }

    private static BoundingBox bounds(BlockPos b) {
        int r = RIM + 4;
        return new BoundingBox(b.getX() - r, b.getY() - 40, b.getZ() - r, b.getX() + r, b.getY() + 64, b.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("kind", kind.ordinal());
        tag.putInt("bx", heart.getX());
        tag.putInt("by", heart.getY());
        tag.putInt("bz", heart.getZ());
        tag.putDouble("angle", angle);
    }

    /** One column being built. {@code r} is the distance from the middle, {@code way} 0 in a way through and 1 beside it. */
    private record Column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, double dx, double dz, double r, double way) {
        void set(int y, BlockState s) { level.setBlock(pos.set(x, y, z), s, 2); }
        void set(int y, Block b) { set(y, b.defaultBlockState()); }
        BlockState get(int y) { return level.getBlockState(pos.set(x, y, z)); }
        int h(int salt) { return hash(x, z, salt); }
        double n(double size, int salt) { return noise(x, z, size, salt); }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        int floor = heart.getY();
        BoundingBox mine = this.getBoundingBox();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), mine.minX()); x <= Math.min(box.maxX(), mine.maxX()); x++) {
            for (int z = Math.max(box.minZ(), mine.minZ()); z <= Math.min(box.maxZ(), mine.maxZ()); z++) {
                double dx = x - heart.getX(), dz = z - heart.getZ(), r = Math.hypot(dx, dz);
                if (r > RIM + 3) continue;
                double quarter = Mth.positiveModulo(Math.atan2(dz, dx) - angle + Math.PI / 4, Math.PI / 2) - Math.PI / 4;
                double way = smooth((Math.abs(Math.sin(quarter)) * r - WAY_HALF - (noise(x, z, 5, 201) - 0.5) * 3) / 7);
                Column c = new Column(level, pos, x, z, dx, dz, r, way);
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                ground(c, floor, surface);
            }
        }
        if (box.isInside(heart)) {
            level.setBlock(heart, ModBlocks.LAIR_HEART.get().defaultBlockState(), 2);
            if (level.getBlockEntity(heart) instanceof LairHeartBlockEntity be) {
                be.configure(ProjectZero.id(kind.lord), GateRank.S, AncientDragonRules.ARENA_RADIUS, List.of());
            }
        }
    }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    // ---------------------------------------------------------------- the ground

    private void ground(Column c, int floor, int surface) {
        double rough = c.r + (c.n(9, 202) - 0.5) * 6;
        if (rough <= FLOOR) {
            clear(c, floor + 1, Math.max(surface, floor) + 14);
            found(c, floor, floor);
            c.set(floor, floorBlock(c));
            pool(c, floor);
            for (int i = 0; i < COVERS; i++) cover(c, floor, i);
            carcass(c, floor);
            // the whole floor can be seen to fight on at night, and nothing small spawns on it
            if (Math.floorMod(c.x, 6) == 0 && Math.floorMod(c.z, 6) == 0 && c.get(floor + 3).isAir())
                c.set(floor + 3, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
            return;
        }
        double t = (rough - FLOOR) / (RIM - FLOOR);
        if (t < 1) {
            int top = Mth.floor(Mth.lerp(smooth(t), floor, surface) + Math.sin(Math.PI * t) * rim(c) * c.way + 0.5);
            clear(c, top + 1, Math.max(surface, top) + (t < 0.6 ? 14 : 3));
            // the lair's own rock gives out toward the land, in patches
            boolean own = c.h(203) % 100 < (1.25 - t) * 160 && c.n(5, 204) > t * t * 0.7;
            if (own || top > surface) {
                found(c, top, floor);
                c.set(top, own ? floorOrRock(c, t) : landTop(c, surface));
            } else if (top < surface) c.set(top, landTop(c, surface));
        }
        crown(c, floor, surface, t);
    }

    /** Opens the column to the sky. */
    private static void clear(Column c, int from, int to) {
        for (int y = from; y <= to; y++) if (!c.get(y).isAir()) c.set(y, Blocks.AIR);
    }

    /** Rock under the ground, down to whatever holds it: no cave, lake or cliff is left open below. */
    private void found(Column c, int top, int floor) {
        for (int y = top; y > floor - 38; y--) {
            BlockState s = c.get(y);
            if (y < top - 3 && !s.isAir() && s.getFluidState().isEmpty()) return;
            c.set(y, rock(c, y));
        }
    }

    /** What the land is topped with here, where the slope only cuts it lower. */
    private static BlockState landTop(Column c, int surface) {
        for (int y = surface; y > surface - 6; y--) {
            BlockState s = c.get(y);
            if (!s.isAir() && s.getFluidState().isEmpty()) return s;
        }
        return switch (c.level.getBiome(c.pos).value().getBaseTemperature() < 0.15F ? 0 : 1) {
            case 0 -> Blocks.SNOW_BLOCK.defaultBlockState();
            default -> Blocks.GRASS_BLOCK.defaultBlockState();
        };
    }

    /** How high the rim stands over the slope. */
    private double rim(Column c) {
        return switch (kind) {
            // basalt cools into columns: every cell of the grid breaks off at its own height
            case CALDERA -> 9 + hash(Math.floorDiv(c.x + Math.floorDiv(c.z, 3) % 2, 3), Math.floorDiv(c.z, 3), 205) % 6 + c.n(16, 206) * 5;
            case DROWNED_CROWN -> 2 + c.n(8, 206) * 3;
            case STORM_SHELF -> c.n(7, 206) * 9;
            case LONG_WHITE -> 4 + c.n(10, 206) * 7;
        };
    }

    private BlockState floorOrRock(Column c, double t) {
        return t < 0.25 && c.way < 0.5 ? floorBlock(c) : rock(c, Mth.floor(c.n(4, 207) * 9));
    }

    private BlockState floorBlock(Column c) {
        double n = c.n(10, 210) + c.h(211) % 100 / 500.0;
        double crack = Math.abs(c.n(12, 212) - 0.5) + Math.abs(noise(c.x + 300, c.z, 5, 213) - 0.5) * 0.12;
        Block b = switch (kind) {
            case CALDERA -> crack < 0.010 && c.r > 8 ? Blocks.MAGMA_BLOCK : crack < 0.045 ? Blocks.BLACKSTONE
                    : n < 0.45 ? Blocks.SMOOTH_BASALT : n < 0.72 ? Blocks.GRAY_CONCRETE_POWDER : n < 0.9 ? Blocks.BLACKSTONE : Blocks.TUFF;
            case DROWNED_CROWN -> n < 0.4 ? Blocks.PACKED_MUD : n < 0.62 ? Blocks.CLAY : n < 0.85 ? Blocks.MOSSY_COBBLESTONE : Blocks.TUFF;
            case STORM_SHELF -> scorched(c) ? c.h(214) % 3 == 0 ? Blocks.COAL_BLOCK : Blocks.BLACKSTONE
                    : n < 0.4 ? Blocks.STONE : n < 0.62 ? Blocks.ANDESITE : n < 0.85 ? Blocks.TUFF : Blocks.CALCITE;
            case LONG_WHITE -> crack < 0.030 ? Blocks.CALCITE : n < 0.9 ? Blocks.SNOW_BLOCK : Blocks.DIORITE;
        };
        return b.defaultBlockState();
    }

    /** Where lightning ran out over the shelf from each spire: thin forked lines, longest toward the middle. */
    private static boolean scorched(Column c) {
        for (int i = 0; i < COVERS; i++) {
            double[] at = coverAt(i);
            double x = c.dx - at[0], z = c.dz - at[1], d = Math.hypot(x, z);
            if (d < 2 || d > 14) continue;
            double a = Math.atan2(z, x) + (noise(c.x, c.z, 4, 215) - 0.5) * 1.1;
            if (Math.abs(Math.sin(a * 2.5 + i)) * d < 1.05) return true;
        }
        return false;
    }

    private BlockState rock(Column c, int y) {
        int k = Math.floorMod(y + Mth.floor(c.n(12, 216) * 6), 9), h = hash(c.x + y * 31, c.z - y * 17, 217) % 10;
        return switch (kind) {
            case CALDERA -> h == 0 && y > heart.getY() + 2 && c.n(6, 218) > 0.7 ? Blocks.MAGMA_BLOCK.defaultBlockState()
                    : (h < 6 ? Blocks.BASALT : h < 9 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE).defaultBlockState();
            case DROWNED_CROWN -> (h < 4 ? Blocks.MOSSY_COBBLESTONE : h < 7 ? Blocks.TUFF : h < 9 ? Blocks.PACKED_MUD : Blocks.COBBLED_DEEPSLATE).defaultBlockState();
            case STORM_SHELF -> (k < 4 ? Blocks.STONE : k < 6 ? Blocks.ANDESITE : k < 8 ? Blocks.TUFF : Blocks.CALCITE).defaultBlockState();
            case LONG_WHITE -> (k < 3 ? Blocks.SNOW_BLOCK : k < 6 ? Blocks.PACKED_ICE : k < 8 ? Blocks.BLUE_ICE : Blocks.CALCITE).defaultBlockState();
        };
    }

    // ---------------------------------------------------------------- what stands on it

    /** Lava in the caldera's edge and black water in the marsh, sunk into the floor so that neither can run. */
    private void pool(Column c, int floor) {
        if (kind == Kind.CALDERA) {
            for (int i = 0; i < 4; i++) {
                double a = angle + Math.PI / 4 + i * Math.PI / 2;
                double d = Math.hypot(c.dx - Math.cos(a) * 35, c.dz - Math.sin(a) * 35) + (c.n(4, 220) - 0.5) * 3;
                double w = 4.6 - i % 2;
                if (d < w && c.r < 38.5) c.set(floor, Blocks.LAVA);
                else if (d < w + 1.4) c.set(floor, c.h(221) % 2 == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE);
            }
        } else if (kind == Kind.DROWNED_CROWN && c.r > 6 && c.r < 37.5 && c.n(8, 222) > 0.66) {
            c.set(floor, Blocks.WATER);
            c.set(floor - 1, c.h(223) % 3 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.CLAY);
            if (c.h(224) % 17 == 0) c.set(floor + 1, Blocks.LILY_PAD);
        }
    }

    private static double[] coverAt(int i) {
        double a = 0.35 + i * Math.PI * 2 / COVERS, r = COVER_RING + (i * 5 % 3 - 1) * 1.5;
        return new double[]{Math.cos(a) * r, Math.sin(a) * r};
    }

    /** One standing stone to get behind when it breathes. */
    private void cover(Column c, int floor, int i) {
        double[] at = coverAt(i);
        double px = c.dx - at[0], pz = c.dz - at[1];
        if (Math.abs(px) > 9 || Math.abs(pz) > 9) return;
        int tall = 12 + i * 3 % 5;
        double lx = Math.sin(i * 2.1) * 0.09, lz = Math.cos(i * 1.7) * 0.09;
        switch (kind) {
            case CALDERA -> {                                                 // a bundle of columns, each broken at its own height
                for (int k = 0; k < 7; k++) {
                    double a = k * Math.PI / 3 + i, d = k == 0 ? 0 : 2.3;
                    prism(c, px - Math.cos(a) * d, pz - Math.sin(a) * d, floor, floor + tall - k * 2 % 7 - (k > 3 ? 3 : 0), 1.25, lx, lz, i, false);
                }
            }
            case DROWNED_CROWN -> prism(c, px, pz, floor, floor + tall - 1, 2.9, lx * 1.6, lz * 1.6, i, false);
            case STORM_SHELF -> {
                prism(c, px, pz, floor, floor + tall + 3, 3.0, lx, lz, i, true);
                int up = tall + 3;
                if (Math.round(px - lx * up) == 0 && Math.round(pz - lz * up) == 0) c.set(floor + up + 1, Blocks.LIGHTNING_ROD);
            }
            case LONG_WHITE -> prism(c, px, pz, floor, floor + tall + 2, 3.2, lx * 1.5, lz * 1.5, i, true);
        }
    }

    /** What stands on the rim: broken columns, the drowned crown's points, crags, or blades of ice leaning in. */
    private void crown(Column c, int floor, int surface, double t) {
        if (c.r < FLOOR + 3 || c.r > RIM || kind == Kind.CALDERA) return;
        int points = kind == Kind.DROWNED_CROWN ? 12 : 20;
        for (int i = 0; i < points; i++) {
            double a = angle + (i + 0.5) / points * Math.PI * 2;
            double off = Mth.positiveModulo(a - angle + Math.PI / 4, Math.PI / 2) - Math.PI / 4;
            int h = hash(i * 7, i * 13, 230 + kind.ordinal());
            double at = kind == Kind.DROWNED_CROWN ? 51 : 50 + h % 5;
            if (Math.abs(Math.sin(off)) * at < WAY_HALF + 4) continue;        // the ways stay open
            double px = c.dx - Math.cos(a) * at, pz = c.dz - Math.sin(a) * at;
            if (Math.abs(px) > 14 || Math.abs(pz) > 14) continue;
            int from = floor - 3;
            switch (kind) {
                case DROWNED_CROWN -> prism(c, px, pz, from, floor + (i % 3 == 0 ? 25 : 15 + h % 5), i % 3 == 0 ? 3.6 : 2.7, Math.cos(a) * 0.20, Math.sin(a) * 0.20, i, true);
                case STORM_SHELF -> { if (h % 3 != 0) prism(c, px, pz, from, floor + 9 + h % 12, 2.4 + h % 4 * 0.4, Math.cos(a) * 0.12, Math.sin(a) * 0.12, i, true); }
                default -> prism(c, px, pz, from, floor + 12 + h % 12, 2.4 + h % 3 * 0.5, -Math.cos(a) * 0.32, -Math.sin(a) * 0.32, i, true);
            }
        }
    }

    /** A six-sided stone, leaning by {@code leanX}/{@code leanZ} for each block up. A pointed one tapers at the top. */
    private void prism(Column c, double px, double pz, int from, int to, double width, double leanX, double leanZ, int seed, boolean pointed) {
        double reach = width + 2 + Math.max(Math.abs(leanX), Math.abs(leanZ)) * (to - from);
        if (Math.abs(px) > reach || Math.abs(pz) > reach) return;
        for (int y = from + 1; y <= to; y++) {
            int up = y - from;
            double x = px - leanX * up, z = pz - leanZ * up, hex = 0, next = 0;
            for (int s = 0; s < 3; s++) {
                double fa = seed * 0.7 + s * Math.PI / 3, d = Math.abs(x * Math.cos(fa) + z * Math.sin(fa));
                next = Math.max(next, Math.min(hex, d));
                hex = Math.max(hex, d);
            }
            double w = width + (up < 3 ? (3 - up) * 0.4 : 0);
            if (pointed) w = Math.min(w, (to - y + 0.8) * 0.6);
            if (hex > w) continue;
            c.set(y, stone(c, y, to - y, hex < w - 1.3, hex - next < 0.32, seed));
        }
    }

    private BlockState stone(Column c, int y, int fromTop, boolean inside, boolean edge, int seed) {
        int h = hash(c.x + y * 13, c.z - y * 7, 240) % 12;
        Block b = switch (kind) {
            case CALDERA -> inside && fromTop < 1 ? Blocks.MAGMA_BLOCK : h < 9 ? Blocks.BASALT : Blocks.POLISHED_BASALT;
            // the crown was worked metal and stone once: green copper bands and a gilt edge that still shows
            case DROWNED_CROWN -> Math.floorMod(y + seed, 7) == 0 ? Blocks.OXIDIZED_CUT_COPPER : fromTop < 3 ? Blocks.WEATHERED_COPPER
                    : edge && h < 3 ? Blocks.GILDED_BLACKSTONE : h < 5 ? Blocks.MOSSY_STONE_BRICKS : h < 9 ? Blocks.DEEPSLATE_BRICKS : Blocks.CRACKED_DEEPSLATE_BRICKS;
            case STORM_SHELF -> fromTop < 2 ? Blocks.CUT_COPPER : edge && fromTop < 9 ? Blocks.AMETHYST_BLOCK
                    : Math.floorMod(y, 6) == 0 ? Blocks.CALCITE : h < 6 ? Blocks.TUFF : Blocks.STONE;
            case LONG_WHITE -> edge && h < 5 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Math.floorMod(y + seed, 5) == 0 ? Blocks.SNOW_BLOCK : h < 5 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE;
        };
        return b.defaultBlockState();
    }

    /** The bones of something large it brought home: a spine and its ribs, against the edge. */
    private void carcass(Column c, int floor) {
        double a = angle + Math.PI / 4 + (kind == Kind.CALDERA ? 0.42 : 0);
        double x = c.dx - Math.cos(a) * 34, z = c.dz - Math.sin(a) * 34;
        int along = (int) Math.round(-x * Math.sin(a) + z * Math.cos(a)), across = (int) Math.round(x * Math.cos(a) + z * Math.sin(a));
        if (Math.abs(along) > 8 || Math.abs(across) > 4) return;
        int size = along > 4 ? 3 : 4;
        if (across == 0) c.set(floor + size + 1 - Math.abs(along) / 6, Blocks.BONE_BLOCK);
        if (Math.floorMod(along, 3) != 0 || Math.abs(across) > size || along == 6 && across > 0) return;
        int top = floor + Math.max(1, (int) Math.round(Math.sqrt(size * size - across * across) * 1.15)), low = Math.abs(across) >= size - 1 ? floor + 1 : top;
        for (int y = low; y <= top; y++) c.set(y, Blocks.BONE_BLOCK);
    }
}
