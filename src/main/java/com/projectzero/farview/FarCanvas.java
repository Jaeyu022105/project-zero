package com.projectzero.farview;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * A piece of land nobody has been to, for the game's own trees, rocks and buildings to be placed on (DESIGN-DOCUMENT §43),
 * so that what is seen from afar is what will really stand there. It has the ground the seed gives, without caves, and
 * keeps only the blocks put on it. Nothing here ever reaches the world: no chunk is made, saved or lit, and no creature
 * comes to be. Heights and biomes are worked out when something asks for them.
 */
public final class FarCanvas extends WorldGenRegion implements FarColumns {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), WATER = Blocks.WATER.defaultBlockState(),
            DIRT = Blocks.DIRT.defaultBlockState(), STONE = Blocks.STONE.defaultBlockState();
    private static final int NEVER = Integer.MIN_VALUE;

    private final ServerLevel real;
    private final FarGround land;
    /** First block and first chunk, chunks and blocks along a side, chunks around it that are only there to reach in from. */
    final int x0, z0, cx0, cz0, chunks, side, sea;
    private final int minY, maxY;
    private final BlockState[][][] sections;
    /** Highest block ever set in a column. */
    private final int[] top;
    /** Ground at every fourth block, worked out when asked for. */
    private final float[] corner;
    private final int corners;
    private final int[] grounds;
    private final BlockState[] surface;
    private final Holder<Biome>[] biomes;
    private final int[] biomeY;
    private final Ghost[] ghosts;
    private @Nullable LevelChunkSection[] blank;
    /** The builds that reach into a chunk, for features that keep clear of them. */
    java.util.function.BiConsumer<ChunkPos, Ghost> references = (p, g) -> { };

    /** Builds whose ground is raised or cut for them, as {@code StructureManager} would name them to the game's own {@link Beardifier}. */
    private List<StructureStart> leveling = List.of();
    private Beardifier[] beards;

    /** To be told before any ground is asked for. */
    void builds(List<StructureStart> all) {
        leveling = all.stream().filter(s -> s.getStructure().terrainAdaptation() != TerrainAdjustment.NONE).toList();
        beards = leveling.isEmpty() ? null : new Beardifier[chunks * chunks];
    }

    /** What the builds near by do to the ground of a column; null for nothing. */
    private @Nullable Beardifier beard(int x, int z) {
        if (beards == null || !inside(x, z)) return null;
        int k = (z - z0 >> 4) * chunks + (x - x0 >> 4);
        if (beards[k] == null) {
            ChunkPos p = new ChunkPos(x >> 4, z >> 4);
            List<StructureStart> here = leveling.stream().filter(s -> s.getBoundingBox().intersects(p.getMinBlockX(), p.getMinBlockZ(), p.getMaxBlockX(), p.getMaxBlockZ())).toList();
            beards[k] = here.isEmpty() ? NO_BEARD : Beardifier.forStructuresInChunk(new StructureManager(this, real.getServer().getWorldData().worldGenOptions(), null) {
                @Override public List<StructureStart> startsForStructure(ChunkPos at, Predicate<Structure> which) { return here.stream().filter(s -> which.test(s.getStructure())).toList(); }
            }, p);
        }
        return beards[k] == NO_BEARD ? null : beards[k];
    }

    private static final Beardifier NO_BEARD = new Beardifier(new ObjectArrayList<Beardifier.Rigid>().iterator(), new ObjectArrayList<JigsawJunction>().iterator());
    /** So much higher or lower than the bare ground a build can put it. */
    private static final int BEARD = 24;

    @SuppressWarnings("unchecked")
    FarCanvas(ServerLevel level, FarGround land, int cx0, int cz0, int chunks) {
        super(level, StaticCache2D.create(0, 0, 0, (x, z) -> null), ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES),
                new ProtoChunk(new ChunkPos(cx0, cz0), UpgradeData.EMPTY, level, land.biomes, null));
        real = level;
        this.land = land;
        this.cx0 = cx0;
        this.cz0 = cz0;
        this.chunks = chunks;
        x0 = cx0 << 4;
        z0 = cz0 << 4;
        side = chunks << 4;
        sea = land.sea;
        minY = level.getMinBuildHeight();
        maxY = level.getMaxBuildHeight();
        sections = new BlockState[chunks * chunks][][];
        top = new int[side * side];
        Arrays.fill(top, NEVER);
        grounds = top.clone();
        corners = side / 4 + 1;
        corner = new float[corners * corners];
        Arrays.fill(corner, Float.NaN);
        surface = new BlockState[side * side];
        biomes = new Holder[(side / 4) * (side / 4)];
        biomeY = new int[biomes.length];
        ghosts = new Ghost[chunks * chunks];
    }

    // ---------------------------------------------------------------- the ground

    private float corner(int i, int j) {
        if (i < 0 || j < 0 || i >= corners || j >= corners) return land.height(x0 + i * 4, z0 + j * 4);
        float h = corner[j * corners + i];
        return h == h ? h : (corner[j * corners + i] = land.height(x0 + i * 4, z0 + j * 4));
    }

    /** So far below the corners of its noise cell the ground is looked for, where a cave opens. */
    private static final int MOUTH = 16;

    private int height(int x, int z) {
        int i = x - x0 >> 2, j = z - z0 >> 2;
        float a = (x & 3) / 4F, b = (z & 3) / 4F;
        float h = corner(i, j);
        if (a > 0) h = Mth.lerp(a, h, corner(i + 1, j));
        if (b > 0) {
            float k = corner(i, j + 1);
            if (a > 0) k = Mth.lerp(a, k, corner(i + 1, j + 1));
            h = Mth.lerp(b, h, k);
        }
        float p = corner(i, j), q = corner(i + 1, j), r = corner(i, j + 1), s = corner(i + 1, j + 1);
        float high = Math.max(Math.max(p, q), Math.max(r, s)), low = Math.min(Math.min(p, q), Math.min(r, s));
        Beardifier beard = beard(x, z);
        int exact = beard != null ? land.between(x, z, (int) high + BEARD, (int) low - MOUTH - BEARD, beard) : land.between(x, z, (int) high, (int) low - MOUTH, null);
        return exact == Integer.MIN_VALUE ? Mth.floor(h) : exact;
    }

    /** y of the ground's top block as the seed has it. */
    int ground(int x, int z) {
        if (!inside(x, z)) return height(x, z) - 1;
        int k = (z - z0) * side + x - x0;
        return grounds[k] != NEVER ? grounds[k] : (grounds[k] = height(x, z) - 1);
    }

    BlockState surface(int x, int z) {
        int k = inside(x, z) ? (z - z0) * side + x - x0 : -1;
        if (k >= 0 && surface[k] != null) return surface[k];
        int y = ground(x, z);
        BlockState s = land.surface(x, y, z, getBiomeManager().getBiome(new BlockPos(x, y, z)), this::ground);
        if (k >= 0) surface[k] = s;
        return s;
    }

    private static final int SHORE = 8;

    private Holder<Biome> quart(int qx, int qy, int qz) {
        int i = qx - (x0 >> 2), j = qz - (z0 >> 2), n = side / 4;
        // the sky over the land has the land's biome
        int g = ground(qx << 2, qz << 2);
        if ((qy << 2) + 8 > g) {
            // a beach is too narrow for the short cut below
            if (Math.abs(g - sea) <= SHORE) return onLand(qx, qz);
            // where it is the same all round it is taken to be so in between; asking costs a lot
            int ax = qx & ~3, az = qz & ~3;
            Holder<Biome> b = onLand(ax, az);
            return b == onLand(ax + 4, az) && b == onLand(ax, az + 4) && b == onLand(ax + 4, az + 4) && b == onLand(ax + 2, az + 2) ? b : onLand(qx, qz);
        }
        // two layers of these small cubes count as one
        qy &= ~1;
        if (i < 0 || j < 0 || i >= n || j >= n) return land.biome(qx << 2, qy << 2, qz << 2);
        int k = j * n + i;
        if (biomes[k] == null || biomeY[k] != qy) {
            biomes[k] = land.biome(qx << 2, qy << 2, qz << 2);
            biomeY[k] = qy;
        }
        return biomes[k];
    }

    private Holder<Biome> onLand(int qx, int qz) {
        int x = qx << 2, z = qz << 2;
        return land.biome(x, Math.max(ground(x, z), sea - 1), z);
    }

    /** The biome on the ground there, with borders as ragged as the game makes them. */
    Holder<Biome> biomeOn(int x, int z) { return getBiomeManager().getBiome(new BlockPos(x, Math.max(ground(x, z), sea - 1), z)); }

    private boolean inside(int x, int z) { return x >= x0 && z >= z0 && x < x0 + side && z < z0 + side; }

    // ---------------------------------------------------------------- blocks

    private BlockState get(int x, int y, int z) {
        if (y < minY || y >= maxY) return Blocks.VOID_AIR.defaultBlockState();
        if (inside(x, z)) {
            BlockState[][] c = sections[(z - z0 >> 4) * chunks + (x - x0 >> 4)];
            if (c != null) {
                BlockState[] s = c[y - minY >> 4];
                if (s != null) {
                    BlockState b = s[(y - minY & 15) << 8 | (z & 15) << 4 | x & 15];
                    if (b != null) return b;
                }
            }
        }
        int g = ground(x, z);
        if (y > g) return y < sea ? WATER : AIR;
        if (y < g - 3) return STONE;
        BlockState s = surface(x, z);
        return y == g || !s.is(BlockTags.DIRT) ? s : DIRT;
    }

    @Override public BlockState getBlockState(BlockPos p) { return get(p.getX(), p.getY(), p.getZ()); }

    @Override public FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }

    @Override
    public boolean setBlock(BlockPos p, BlockState s, int flags, int again) {
        int x = p.getX(), y = p.getY(), z = p.getZ();
        if (!inside(x, z) || y < minY || y >= maxY) return false;
        int c = (z - z0 >> 4) * chunks + (x - x0 >> 4), n = y - minY >> 4;
        BlockState[][] column = sections[c];
        if (column == null) column = sections[c] = new BlockState[maxY - minY + 15 >> 4][];
        if (column[n] == null) column[n] = new BlockState[4096];
        column[n][(y - minY & 15) << 8 | (z & 15) << 4 | x & 15] = s;
        int k = (z - z0) * side + x - x0;
        if (y > top[k]) top[k] = y;
        return true;
    }

    @Override public boolean ensureCanWrite(BlockPos p) { return inside(p.getX(), p.getZ()) && p.getY() >= minY && p.getY() < maxY; }

    @Override public boolean destroyBlock(BlockPos p, boolean drop, @Nullable Entity by, int again) { return setBlock(p, AIR, 3, again); }

    @Override public boolean removeBlock(BlockPos p, boolean moving) { return setBlock(p, AIR, 3, 512); }

    @Override public boolean isStateAtPosition(BlockPos p, Predicate<BlockState> test) { return test.test(getBlockState(p)); }

    @Override public boolean isFluidAtPosition(BlockPos p, Predicate<FluidState> test) { return test.test(getFluidState(p)); }

    @Override
    public int getHeight(Heightmap.Types type, int x, int z) {
        int g = ground(x, z);
        if (type == Heightmap.Types.OCEAN_FLOOR_WG) return g + 1;
        if (type == Heightmap.Types.WORLD_SURFACE_WG) return Math.max(g + 1, sea);
        int y = Math.max(g, sea - 1);
        if (inside(x, z)) y = Math.max(y, top[(z - z0) * side + x - x0]);
        Predicate<BlockState> counts = type.isOpaque();
        while (y > minY && !counts.test(get(x, y, z))) y--;
        return y + 1;
    }

    // ---------------------------------------------------------------- as columns

    @Override public int minY() { return minY; }
    @Override public BlockState at(int x, int y, int z) { return get(x0 + x, y, z0 + z); }
    @Override public boolean lit(int x, int y, int z) { return true; }
    @Override public int biome(int x, int y, int z) { return 0; }

    @Override
    public int top(int x, int z) {
        int y = Math.max(ground(x0 + x, z0 + z), sea - 1);
        y = Math.max(y, top[z * side + x]);
        while (y > minY && get(x0 + x, y, z0 + z).isAir()) y--;
        return y;
    }

    /** Nothing was ever put in this column. */
    boolean bare(int x, int z) { return top[(z - z0) * side + x - x0] == NEVER; }

    /** The land from a block on, seen as columns that start at 0. */
    FarColumns part(int fromX, int fromZ) {
        FarCanvas c = this;
        int dx = fromX - x0, dz = fromZ - z0;
        return new FarColumns() {
            @Override public int minY() { return c.minY; }
            @Override public BlockState at(int x, int y, int z) { return c.at(x + dx, y, z + dz); }
            @Override public int top(int x, int z) { return c.top(x + dx, z + dz); }
            @Override public boolean lit(int x, int y, int z) { return true; }
            @Override public int biome(int x, int y, int z) { return land.biomes.getId(c.biomeOn(fromX + x, fromZ + z).value()); }
        };
    }

    // ---------------------------------------------------------------- everything else a region answers

    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z) { return quart(x, y, z); }
    @Override public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) { return quart(x, y, z); }
    @Override public boolean hasChunk(int cx, int cz) { return cx >= cx0 && cz >= cz0 && cx < cx0 + chunks && cz < cz0 + chunks; }
    @Override public ChunkAccess getChunk(int cx, int cz) { return ghost(cx, cz); }
    @Override public @Nullable ChunkAccess getChunk(int cx, int cz, ChunkStatus status, boolean must) { return must || hasChunk(cx, cz) ? ghost(cx, cz) : null; }
    @Override public boolean isOldChunkAround(ChunkPos p, int reach) { return false; }
    @Override public @Nullable BlockEntity getBlockEntity(BlockPos p) { return null; }
    @Override public boolean addFreshEntity(Entity e) { return false; }
    @Override public void playSound(@Nullable Player p, BlockPos at, SoundEvent s, SoundSource from, float volume, float pitch) { }
    @Override public void levelEvent(@Nullable Player p, int id, BlockPos at, int data) { }
    @Override public DifficultyInstance getCurrentDifficultyAt(BlockPos p) { return new DifficultyInstance(Difficulty.NORMAL, 0, 0, 0); }

    private Ghost ghost(int cx, int cz) {
        int k = hasChunk(cx, cz) ? (cz - cz0) * chunks + cx - cx0 : -1;
        if (k >= 0 && ghosts[k] != null) return ghosts[k];
        if (blank == null) {
            blank = new LevelChunkSection[real.getSectionsCount()];
            for (int i = 0; i < blank.length; i++) blank[i] = new LevelChunkSection(land.biomes);
        }
        Ghost g = new Ghost(new ChunkPos(cx, cz));
        references.accept(g.getPos(), g);
        if (k >= 0) ghosts[k] = g;
        return g;
    }

    /** Stands in for a chunk where a feature asks for one; its blocks are the canvas's. */
    final class Ghost extends ProtoChunk {
        Ghost(ChunkPos p) {
            super(p, UpgradeData.EMPTY, blank, new net.minecraft.world.ticks.ProtoChunkTicks<>(), new net.minecraft.world.ticks.ProtoChunkTicks<net.minecraft.world.level.material.Fluid>(),
                    real, land.biomes, null);
        }

        void touches(Structure s, ChunkPos start) { addReferenceForStructure(s, start.toLong()); }

        @Override public BlockState getBlockState(BlockPos p) { return get(getPos().getBlockX(p.getX() & 15), p.getY(), getPos().getBlockZ(p.getZ() & 15)); }
        @Override public FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }

        @Override
        public @Nullable BlockState setBlockState(BlockPos p, BlockState s, boolean moving) {
            BlockPos at = new BlockPos(getPos().getBlockX(p.getX() & 15), p.getY(), getPos().getBlockZ(p.getZ() & 15));
            BlockState old = FarCanvas.this.getBlockState(at);
            setBlock(at, s, 2, 0);
            return old;
        }

        @Override public int getHeight(Heightmap.Types type, int x, int z) { return FarCanvas.this.getHeight(type, getPos().getBlockX(x & 15), getPos().getBlockZ(z & 15)) - 1; }
        @Override public Holder<Biome> getNoiseBiome(int x, int y, int z) { return quart(x, y, z); }
        @Override public ChunkStatus getPersistedStatus() { return ChunkStatus.CARVERS; }
    }
}
