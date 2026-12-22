package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.mobs.glasswing.GlasswingRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModNature;
import com.projectzero.registry.ModStructures;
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
import net.minecraft.world.level.block.SnowLayerBlock;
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
 * The Glass Hollow: Glasswing's lair under the Crystal Tundra (DESIGN-DOCUMENT §22e), clipped to each chunk's box.
 * <ol>
 *     <li>The skylight: the middle of the roof has fallen in. From the snow it is a round hole with a crown of leaning
 *     crystal; from below it is the daylight the whole vault glows with.</li>
 *     <li>The ice stair: a tunnel that opens beside the crown, curls down round the vault in half steps, and turns in
 *     through the wall at the bottom.</li>
 *     <li>The vault: {@link #FLOOR_RADIUS} blocks of open snow and calcite under banded ice. {@link #PILLARS} crystal
 *     pillars stand round the middle, some whole and some snapped: the only cover from its breath and its glare.</li>
 * </ol>
 * No slippery ice is ever put underfoot. Every random choice hashes the block position, so neighbouring chunks agree.
 */
public class GlassHollowPiece extends StructurePiece {
    /** The ground over the middle down to the vault's floor. */
    public static final int DEPTH = 47;
    public static final int FLOOR_RADIUS = 48;
    /** The stair runs this far from the vault's axis, less than once round. */
    static final double STAIR_RADIUS = 62;
    /** The ground beside the vault's wall must be at least this high over its floor. */
    static final int ROOF_AT_WALL = 22;

    private static final int DOME_HEIGHT = 39, WALL_HEIGHT = 13, COVER = 6;
    private static final double STAIR_HALF = 4.0;
    private static final double SKYLIGHT = 13.5;
    private static final int PILLARS = 7;
    private static final double PILLAR_RING = 27;

    /** The middle of the vault's floor. */
    private final BlockPos heart;
    private final int mouthY;
    private final double length;
    private final double angle;
    private final int dir;

    public GlassHollowPiece(BlockPos heart, int mouthY, double angle, int dir) {
        super(ModStructures.GLASS_HOLLOW_PIECE.get(), 0, bounds(heart, mouthY));
        this.heart = heart.immutable();
        this.mouthY = mouthY;
        this.length = stairLength(mouthY - heart.getY());
        this.angle = angle;
        this.dir = dir;
    }

    public GlassHollowPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.GLASS_HOLLOW_PIECE.get(), tag);
        this.heart = new BlockPos(tag.getInt("bx"), tag.getInt("by"), tag.getInt("bz"));
        this.mouthY = tag.getInt("mouth");
        this.length = stairLength(mouthY - heart.getY());
        this.angle = tag.getDouble("angle");
        this.dir = tag.getInt("dir");
    }

    /** Long enough that half steps carry the whole drop. */
    static double stairLength(int drop) {
        return Math.max(150, drop * 2.1);
    }

    private static BoundingBox bounds(BlockPos b, int mouthY) {
        int r = (int) STAIR_RADIUS + 9;
        return new BoundingBox(b.getX() - r, b.getY() - 7, b.getZ() - r,
                b.getX() + r, Math.max(mouthY, b.getY() + DEPTH) + 34, b.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("bx", heart.getX());
        tag.putInt("by", heart.getY());
        tag.putInt("bz", heart.getZ());
        tag.putInt("mouth", mouthY);
        tag.putDouble("angle", angle);
        tag.putInt("dir", dir);
    }

    /** One column being built; keeps the world position in one place. */
    private record Column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z) {
        void set(int y, BlockState s) {
            level.setBlock(pos.set(x, y, z), s, 2);
        }

        void set(int y, Block b) {
            set(y, b.defaultBlockState());
        }

        BlockState get(int y) {
            return level.getBlockState(pos.set(x, y, z));
        }

        /** Fills caves, lakes and aquifers with ice. */
        void close(int from, int to) {
            for (int y = from; y <= to; y++) {
                BlockState s = get(y);
                if (s.isAir() || !s.getFluidState().isEmpty()) skin(y);
            }
        }

        void air(int from, int to) {
            for (int y = from; y <= to; y++) set(y, Blocks.CAVE_AIR);
        }

        void skin(int y) {
            set(y, ice(x, y, z));
        }
    }

    /**
     * Old ice in level bands: packed and blue, a line of calcite dust from each summer, a rare seam of crystal.
     * Of the blocks above and below any block, at least one is blue ice: springs can't grow in blue ice, so none ever
     * opens in the walls and runs down the stair or over the floor.
     */
    private static BlockState ice(int x, int y, int z) {
        double seam = Math.abs(noise(x + y * 0.7, z - y * 0.7, 10, 81) - 0.5);
        if (seam < 0.005) return ModNature.MANA_CRYSTAL_BLOCK.get().defaultBlockState();
        int band = Math.floorMod(y + Mth.floor(noise(x, z, 14, 82) * 7.0 + hash(x, z, 83) % 100 / 110.0), 12);
        if (band % 4 >= 2) return Blocks.BLUE_ICE.defaultBlockState();
        return (band == 5 ? Blocks.CALCITE : band == 8 ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE).defaultBlockState();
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
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                Column c = new Column(level, pos, x, z);
                vault(c, dx, dz, r, floor, surface);
                stair(c, dx, dz, r, floor, surface);
                crown(c, dx, dz, r, surface);
            }
        }
        if (box.isInside(heart)) {
            level.setBlock(heart, ModBlocks.LAIR_HEART.get().defaultBlockState(), 2);
            if (level.getBlockEntity(heart) instanceof LairHeartBlockEntity be) {
                be.configure(ProjectZero.id("glasswing"), GateRank.S, GlasswingRules.ARENA_RADIUS, List.of());
            }
        }
    }

    // ---------------------------------------------------------------- the vault

    private static double skylight(Column c) {
        return SKYLIGHT + (noise(c.x, c.z, 5, 84) - 0.5) * 7.0;
    }

    private static void vault(Column c, double dx, double dz, double r, int floor, int surface) {
        if (r > FLOOR_RADIUS + 7) return;
        double edge = FLOOR_RADIUS + (noise(c.x, c.z, 8, 85) - 0.5) * 5.0;
        if (r > edge) {
            int top = Math.min(floor + WALL_HEIGHT + 8, surface - 3);
            c.close(floor - 3, top);
            if (r < edge + 1.5) for (int y = floor; y <= top; y++) c.skin(y);
            return;
        }
        double t = r / edge;
        int ceiling = floor + Mth.floor(WALL_HEIGHT + (DOME_HEIGHT - WALL_HEIGHT) * Math.sqrt(1.0 - t * t) + (noise(c.x, c.z, 6, 86) - 0.5) * 4.0);
        ceiling = Math.min(ceiling, surface - COVER);
        c.close(floor - 6, floor - 1);
        for (int y = floor - 3; y < floor; y++) c.skin(y);
        c.set(floor, ground(c, r));

        boolean open = r < skylight(c);
        if (open) {
            c.air(floor + 1, ceiling);
            for (int y = ceiling + 1; y <= surface + 12; y++) c.set(y, Blocks.AIR);
            if (hash(c.x, c.z, 87) % 3 != 0) drift(c, floor + 1);          // snow that has blown in
            return;
        }
        c.close(ceiling + 1, Math.min(ceiling + 5, surface - 3));
        for (int y = ceiling + 1; y <= Math.min(ceiling + 7, surface - 3); y++) c.skin(y);
        if (r < skylight(c) + 3) for (int y = ceiling + 1; y < surface; y++) c.skin(y);   // the broken edge, ice all the way up
        if (r > edge - 1.5) {
            for (int y = floor + 1; y <= ceiling; y++) c.skin(y);
            return;
        }
        c.air(floor + 1, ceiling);
        icicles(c, r, ceiling, floor);
        if (r > edge - 11) shards(c, dx, dz, r, edge, floor);
        for (int i = 0; i < PILLARS; i++) {
            double a = 0.2 + i * Math.PI * 2 / PILLARS;
            boolean whole = i % 3 != 1;
            // the snapped ones still stand taller than the dragon breathes
            prism(c, dx - Math.cos(a) * PILLAR_RING, dz - Math.sin(a) * PILLAR_RING, floor, whole ? ceiling + 1 : floor + 12 + i,
                    whole ? 2.9 : 3.4, Math.sin(i * 2.1) * 0.10, Math.cos(i * 1.7) * 0.10, i, !whole);
        }
        light(c, floor, ceiling);
    }

    /** Firm ground to fight on: snow over calcite, with the crystal below showing through in cracks. */
    private static Block ground(Column c, double r) {
        double crack = Math.abs(noise(c.x, c.z, 13, 88) - 0.5) + Math.abs(noise(c.x + 300, c.z, 5, 89) - 0.5) * 0.12;
        if (crack < 0.016) return ModNature.MANA_CRYSTAL_BLOCK.get();
        if (crack < 0.032) return Blocks.CALCITE;
        double n = noise(c.x, c.z, 9, 90) + (hash(c.x, c.z, 91) % 100) / 450.0 - (r < SKYLIGHT + 4 ? 0.2 : 0);
        return n < 0.74 ? Blocks.SNOW_BLOCK : n < 0.90 ? Blocks.CALCITE : n < 0.98 ? Blocks.DIORITE : Blocks.SNOW_BLOCK;
    }

    private static void drift(Column c, int y) {
        c.set(y, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + hash(c.x, c.z, 92) % 2));
    }

    /** Clear points of ice and crystal hanging from the roof. */
    private static void icicles(Column c, double r, int ceiling, int floor) {
        double n = noise(c.x, c.z, 2.8, 93);
        if (n < 0.78) return;
        int len = Math.min(2 + (int) ((n - 0.78) * 55) + hash(c.x, c.z, 94) % 2, ceiling - floor - 11);
        boolean lit = noise(c.x, c.z, 7, 95) > 0.74;
        for (int i = 0; i < len; i++) c.set(ceiling - i, lit && i >= len / 2 ? ModNature.MANA_CRYSTAL_BLOCK.get() : i < 2 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE);
    }

    /** Fans of crystal leaning in from the foot of the wall. */
    private static void shards(Column c, double dx, double dz, double r, double edge, int floor) {
        double a = Math.atan2(dz, dx);
        int cell = Mth.floor((a + Math.PI) / (Math.PI * 2) * 26);
        for (int k = cell - 1; k <= cell + 1; k++) {
            int i = Math.floorMod(k, 26), h = hash(i * 7, i * 13, 96);
            if (h % 4 == 0) continue;
            double sa = (i + 0.5) / 26 * Math.PI * 2 - Math.PI, sr = FLOOR_RADIUS - 2.0 - h % 3;
            prism(c, dx - Math.cos(sa) * sr, dz - Math.sin(sa) * sr, floor, floor + 5 + h % 8, 1.5 + (h % 5) * 0.22,
                    -Math.cos(sa) * 0.34, -Math.sin(sa) * 0.34, i, true);
        }
    }

    /**
     * One hexagonal crystal, its faces cut flat, leaning by {@code leanX}/{@code leanZ} blocks for each block up.
     * A pointed one tapers at the top; others run on into the roof.
     */
    private static void prism(Column c, double px, double pz, int from, int to, double width, double leanX, double leanZ, int seed, boolean pointed) {
        double reach = width + 2 + Math.max(Math.abs(leanX), Math.abs(leanZ)) * (to - from);
        if (Math.abs(px) > reach || Math.abs(pz) > reach) return;
        for (int y = from + 1; y <= to; y++) {
            int up = y - from;
            double x = px - leanX * up, z = pz - leanZ * up, hex = 0, next = 0;
            for (int s = 0; s < 3; s++) {
                double fa = seed * 0.7 + s * Math.PI / 3;
                double d = Math.abs(x * Math.cos(fa) + z * Math.sin(fa));
                next = Math.max(next, Math.min(hex, d));
                hex = Math.max(hex, d);
            }
            double w = width + (up < 3 ? (3 - up) * 0.4 : 0);
            if (pointed) w = Math.min(w, (to - y + 0.6) * 0.62);
            if (hex > w) continue;
            // lit from within: the core shows where two faces meet, in slanting flaws, and at the point
            double flaw = Math.abs(noise(c.x + y * 0.6 + seed * 40, c.z - y * 0.5, 5, 97) - 0.5);
            c.set(y, hex < w - 1.3 || hex - next < 0.32 || flaw < 0.045 || pointed && y > to - 3 ? ModNature.MANA_CRYSTAL_BLOCK.get()
                    : noise(c.x + seed * 9, c.z + y * 0.4, 4, 98) > 0.55 ? Blocks.BLUE_ICE : hash(c.x + y, c.z, 99) % 5 == 0 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Math.floorMod(y, 4) < 2 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE);
        }
    }

    /** The crystal's glow: unseen light blocks on a grid, so the whole floor can be fought on at night too. */
    private static void light(Column c, int floor, int ceiling) {
        if (Math.floorMod(c.x, 5) != 0 || Math.floorMod(c.z, 5) != 0) return;
        for (int up : new int[]{2, 13, 24}) {
            int y = floor + up;
            if (y < ceiling && c.get(y).isAir()) c.set(y, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15));
        }
    }

    // ---------------------------------------------------------------- the surface

    /** The crown: crystals pushed up round the skylight, leaning out. Seen from far over the snow, and a rail at the edge. */
    private static void crown(Column c, double dx, double dz, double r, int surface) {
        if (r < SKYLIGHT - 3.5 || r > SKYLIGHT + 24) return;
        for (int i = 0; i < 13; i++) {
            int h = hash(i * 11, i * 5, 100);
            double a = (i + (h % 10) / 25.0) / 13 * Math.PI * 2, at = SKYLIGHT + 4.5 + h % 3;
            double px = dx - Math.cos(a) * at, pz = dz - Math.sin(a) * at;
            if (Math.abs(px) > 12 || Math.abs(pz) > 12) continue;
            prism(c, px, pz, surface - 5, surface + 4 + (i % 3 == 0 ? 9 + h % 5 : h % 5), i % 3 == 0 ? 2.3 : 1.6,
                    Math.cos(a) * 0.36, Math.sin(a) * 0.36, i, true);
        }
        // a low lip of ice between them, so nobody walks off the edge in the dark
        double edge = skylight(c);
        if (r >= edge && r < edge + 1.6 && c.get(surface + 1).getBlock() != ModNature.MANA_CRYSTAL_BLOCK.get()) {
            for (int y = surface; y <= surface + 1 + hash(c.x, c.z, 101) % 2; y++) c.skin(y);
        }
    }

    // ---------------------------------------------------------------- the ice stair

    private void stair(Column c, double dx, double dz, double r, int floor, int surface) {
        if (r > STAIR_RADIUS + 7 || r < FLOOR_RADIUS - 5) return;
        double turn = Mth.positiveModulo((Math.atan2(dz, dx) - angle) * dir, Math.PI * 2);
        double along = turn * STAIR_RADIUS;
        double around = Math.PI * 2 * STAIR_RADIUS;
        if (along > around - 14) along -= around;                          // the level ground in front of the mouth
        double side = r - STAIR_RADIUS;

        // the way in: straight toward the middle from the stair's end
        double endTurn = length / STAIR_RADIUS;
        double across = Math.sin(turn - endTurn) * r;
        boolean inward = Math.cos(turn - endTurn) > 0 && r < STAIR_RADIUS && Math.abs(across) < STAIR_HALF + 2;
        boolean tunnel = Math.abs(side) < STAIR_HALF + 2 && along > -9 && along < length + STAIR_HALF;
        if (!tunnel && !inward) return;

        double at = tunnel ? Mth.clamp(along / length, 0, 1) : 1;
        double wide = tunnel ? Math.abs(side) : Math.abs(across);
        if (tunnel && inward) wide = Math.min(Math.abs(side), Math.abs(across));
        if (tunnel && along > length) wide = Math.max(wide, Math.hypot(side, along - length));
        double wobble = (noise(c.x, c.z, 4, 102) - 0.5) * 1.1;
        double half = Math.round(Mth.lerp(at, mouthY, floor) * 2.0) / 2.0;
        int full = Mth.floor(half);
        boolean slab = half - full > 0.25;
        if (wide > STAIR_HALF + wobble * 0.5) {
            if (at > 0.12) {
                int top = Math.min(full + 9, surface - 2);
                c.close(full - 1, top);
                if (wide < STAIR_HALF + 1.6 && r > FLOOR_RADIUS + 3) for (int y = full; y <= top; y++) c.skin(y);
            }
            // two rows of crystal either side of the way in
            if (along > -7 && along < 12 && wide < STAIR_HALF + 1.9 && Math.abs(Mth.positiveModulo(along + 7, 5) - 2.5) < 1.0) {
                int top = surface + 3 + Mth.floor((along + 7) / 3.6);
                for (int y = Math.min(full, surface) - 1; y <= top; y++) c.set(y, y > top - 2 ? ModNature.MANA_CRYSTAL_BLOCK.get() : y % 3 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
            }
            return;
        }
        // a cleft: tall and narrowing to a ridge
        int top = full + 3 + Mth.floor(4.6 * (1 - wide / (STAIR_HALF + 0.6)) + wobble);
        c.close(full - 2, full - 1);
        for (int y = full + 1; y <= top; y++) c.set(y, Blocks.CAVE_AIR);
        if (top >= surface - 2) {
            for (int y = top; y <= Math.max(surface, full) + 9; y++) c.set(y, Blocks.AIR);
        } else {
            for (int y = top + 1; y <= Math.min(top + 4, surface - 2); y++) c.skin(y);
        }
        c.set(full, slab ? Blocks.CALCITE : hash(c.x, c.z, 103) % 4 == 0 ? Blocks.CALCITE : Blocks.SNOW_BLOCK);
        if (slab) c.set(full + 1, Blocks.POLISHED_DIORITE_SLAB);
        // a seam of crystal along the ridge lights the way
        if (along > 5 && wide < 0.8 && top < surface - 3 && Math.floorMod(Mth.floor(along), 7) < 3) {
            c.set(top + 1, ModNature.MANA_CRYSTAL_BLOCK.get());
            if (Math.floorMod(Mth.floor(along), 7) == 1) c.set(top - 2, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14));
        }
    }
}
