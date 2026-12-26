package com.projectzero.sea.swell;

import com.projectzero.ProjectZero;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Where the sea is and how freely it can move, read from the blocks (DESIGN-DOCUMENT §36l). Cells of 4 x 4 blocks hold
 * the depth of the water and an openness of 0 at the shore to 1 far out over deep water. Both sides work it out the same
 * way from the same blocks, so nothing is synced. One per level and side; not thread safe, used on the level's own thread.
 */
public final class SeaCover {
    public static final int CELL = 4, DEEPEST = 40;
    /** Cells looked round a chunk: as far as the shore calms the waves. */
    private static final int REACH = Mth.ceil(SwellRules.SHORE / CELL);
    private static final int SIDE = 4 + 2 * REACH;
    private static final int RINGS = Mth.positiveCeilDiv(REACH, 4);
    private static final float STEP = (float) (CELL / SwellRules.SHORE), SLANT = STEP * 1.41421356F;
    /** Water of these biomes is the sea: the oceans and their coasts. What runs into it is the sea for a little way too. */
    public static final TagKey<Biome> SEA = TagKey.create(Registries.BIOME, ProjectZero.id("moving_sea"));
    /** How much of the sea is lost with each cell up a river or into a bay of another biome. */
    public static final float FADE = 1F / REACH;
    /** Chunks are read again after this, for harbours built and seas filled in. */
    private static final int STALE = 20 * 30;

    /** One chunk's 16 cells, z * 4 + x. Depth 0 is no sea. */
    public static final class Tile {
        public final float[] depth = new float[16], open = new float[16];
        /** Cells with any water at the sea's level: the sheet is drawn there, and the land hides the rest of it. */
        public final boolean[] wet = new boolean[16];
        /** 1 on the sea, falling to 0 up a river: the sheet fades into the blocks' own water by it. */
        public final float[] sea = new float[16];
        /** What each cell would allow by itself. */
        final float[] free = new float[16];
        final boolean[] salt = new boolean[16];
        boolean whole;
        long readAt, openAt = Long.MIN_VALUE;
    }

    private final Level level;
    private final Long2ObjectOpenHashMap<Tile> tiles = new Long2ObjectOpenHashMap<>();
    private final float[] work = new float[SIDE * SIDE], salt = new float[SIDE * SIDE];
    public final int seaY;

    public SeaCover(Level level) {
        this.level = level;
        this.seaY = level.getSeaLevel() - 1;
    }

    /** World height of the still water. */
    public double still() { return seaY + SwellRules.WATER_TOP; }

    public void forget(int cx, int cz) { tiles.remove(ChunkPos.asLong(cx, cz)); }

    /** The chunk's cells with openness worked out, or null while the chunk isn't there. */
    public Tile tile(int cx, int cz) {
        long now = level.getGameTime();
        Tile t = read(cx, cz, now);
        if (t == null) return null;
        // a chunk at the edge of what is loaded is worked out again once its neighbours are there
        if (t.openAt == Long.MIN_VALUE || now - t.openAt > (t.whole ? STALE : 40)) spread(cx, cz, t, now);
        return t;
    }

    private Tile read(int cx, int cz, long now) {
        long key = ChunkPos.asLong(cx, cz);
        Tile t = tiles.get(key);
        if (t != null && now - t.readAt < STALE) return t;
        if (!(level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk) || chunk.isEmpty()) return t;
        if (t == null) {
            if (tiles.size() > 6000) tiles.clear();
            tiles.put(key, t = new Tile());
        }
        t.readAt = now;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 16; i++) {
            int x = (cx << 4) + (i & 3) * 4 + 2, z = (cz << 4) + (i >> 2) * 4 + 2;
            int d = depth(chunk, p, x, seaY, z), seen = d;
            // a rock in the middle holds the waves, but the water around it still has to be drawn
            for (int k = 0; seen == 0 && k < 16; k++) seen = depth(chunk, p, x - 2 + (k & 3), seaY, z - 2 + (k >> 2));
            t.salt[i] = seen > 0 && chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(seaY), QuartPos.fromBlock(z)).is(SEA);
            t.depth[i] = seen;
            t.wet[i] = seen > 0;
            t.free[i] = (float) Mth.clamp((d - SwellRules.SHALLOW) / (SwellRules.DEEP - SwellRules.SHALLOW), 0, 1);
        }
        return t;
    }

    private static int depth(LevelChunk chunk, BlockPos.MutableBlockPos p, int x, int seaY, int z) {
        int d = 0;
        if (clear(chunk.getBlockState(p.set(x, seaY + 1, z)))) {
            while (d < DEEPEST && water(chunk.getBlockState(p.set(x, seaY - d, z)))) d++;
        }
        return d;
    }

    /** The hollow of a whirlpool is still the sea. */
    private static boolean water(BlockState s) {
        return s.getFluidState().is(FluidTags.WATER) || s.getBlock() instanceof HollowSeaBlock;
    }

    private static boolean clear(BlockState s) {
        return !s.blocksMotion() && s.getFluidState().isEmpty();
    }

    /** No cell is freer than its neighbour by more than a step: the waves die away toward every shore and shoal. */
    private void spread(int cx, int cz, Tile t, long now) {
        boolean whole = true;
        for (int dz = -RINGS; dz <= RINGS; dz++) {
            for (int dx = -RINGS; dx <= RINGS; dx++) {
                Tile o = read(cx + dx, cz + dz, now);
                if (o == null) whole = false;
                for (int i = 0; i < 16; i++) {
                    int x = dx * 4 + (i & 3) + REACH, z = dz * 4 + (i >> 2) + REACH;
                    if (x >= 0 && z >= 0 && x < SIDE && z < SIDE) {
                        work[z * SIDE + x] = o == null ? 1F : o.free[i];
                        // through water only: a pond behind the dunes stays a pond
                        salt[z * SIDE + x] = o == null || !o.wet[i] ? -1F : o.salt[i] ? 1F : 0F;
                    }
                }
            }
        }
        inland();
        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                int k = z * SIDE + x;
                float v = work[k];
                if (x > 0) v = Math.min(v, work[k - 1] + STEP);
                if (z > 0) {
                    v = Math.min(v, work[k - SIDE] + STEP);
                    if (x > 0) v = Math.min(v, work[k - SIDE - 1] + SLANT);
                    if (x < SIDE - 1) v = Math.min(v, work[k - SIDE + 1] + SLANT);
                }
                work[k] = v;
            }
        }
        for (int z = SIDE - 1; z >= 0; z--) {
            for (int x = SIDE - 1; x >= 0; x--) {
                int k = z * SIDE + x;
                float v = work[k];
                if (x < SIDE - 1) v = Math.min(v, work[k + 1] + STEP);
                if (z < SIDE - 1) {
                    v = Math.min(v, work[k + SIDE] + STEP);
                    if (x < SIDE - 1) v = Math.min(v, work[k + SIDE + 1] + SLANT);
                    if (x > 0) v = Math.min(v, work[k + SIDE - 1] + SLANT);
                }
                work[k] = v;
            }
        }
        for (int i = 0; i < 16; i++) {
            int k = ((i >> 2) + REACH) * SIDE + (i & 3) + REACH;
            float v = work[k], sea = salt[k];
            // the last cell of land goes by the water beside it, or the sheet would thin out along every shore
            if (sea < 0) for (int n = 0; n < 9; n++) sea = Math.max(sea, salt[k + (n / 3 - 1) * SIDE + n % 3 - 1]);
            t.sea[i] = Math.max(0, sea);
            t.open[i] = v * v * (3 - 2 * v) * t.sea[i];
        }
        t.whole = whole;
        t.openAt = now;
    }

    /** Lets the sea run on through water of other biomes, thinner with each cell. */
    private void inland() {
        boolean more = true;
        for (int pass = 0; more && pass < 6; pass++) {
            more = false;
            for (int n = 0; n < SIDE * SIDE; n++) {
                int k = (pass & 1) == 0 ? n : SIDE * SIDE - 1 - n, x = k % SIDE, z = k / SIDE;
                float v = salt[k], was = v;
                if (v < 0 || v == 1F) continue;
                if (x > 0) v = Math.max(v, salt[k - 1] - FADE);
                if (x < SIDE - 1) v = Math.max(v, salt[k + 1] - FADE);
                if (z > 0) v = Math.max(v, salt[k - SIDE] - FADE);
                if (z < SIDE - 1) v = Math.max(v, salt[k + SIDE] - FADE);
                if (v > was) {
                    salt[k] = v;
                    more = true;
                }
            }
        }
    }

    /** How much of the sea there is at a spot: 1 on it, 0 on land, in lakes and up rivers. */
    public double sea(double x, double z) {
        int ix = Mth.floor(x / CELL), iz = Mth.floor(z / CELL);
        Tile t = tile(ix >> 2, iz >> 2);
        return t == null || depth(x, z) <= 0.5 ? 0 : t.sea[(iz & 3) * 4 + (ix & 3)];
    }

    /** Openness at a spot, blended between cells exactly as the graphics card blends the same numbers. */
    public double open(double x, double z) { return blend(x, z, true); }

    /** Blocks of water at a spot; 0 is no sea. */
    public double depth(double x, double z) { return blend(x, z, false); }

    private double blend(double x, double z, boolean open) {
        double u = x / CELL - 0.5, v = z / CELL - 0.5;
        int ix = Mth.floor(u), iz = Mth.floor(v);
        double fx = u - ix, fz = v - iz;
        return Mth.lerp(fz, Mth.lerp(fx, cell(ix, iz, open), cell(ix + 1, iz, open)),
                Mth.lerp(fx, cell(ix, iz + 1, open), cell(ix + 1, iz + 1, open)));
    }

    private double cell(int ix, int iz, boolean open) {
        Tile t = tile(ix >> 2, iz >> 2);
        if (t == null) return 0;
        int i = (iz & 3) * 4 + (ix & 3);
        return open ? t.open[i] : t.depth[i];
    }
}
