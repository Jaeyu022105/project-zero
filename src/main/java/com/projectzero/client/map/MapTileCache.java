package com.projectzero.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lazily loaded 512-square terrain tiles. It samples only already-loaded, discovered chunks. */
public final class MapTileCache {
    private MapTileCache() {}
    public static final int TILE_BLOCKS = 512;
    private static final int PIXELS_PER_TICK = 4096;
    private record Key(int x, int z) {}
    private static final class Tile {
        final Key key;
        final ResourceLocation textureId;
        final Path path;
        final NativeImage image;
        final DynamicTexture texture;
        /** Top of the ground at every block of the tile, for the scale model (DESIGN §40). */
        final short[] heights;
        final Map<Integer, DynamicTexture> scaled = new HashMap<>();
        Tile(Key key, ResourceLocation textureId, Path path, NativeImage image, DynamicTexture texture, short[] heights) {
            this.heights = heights;
            this.key = key; this.textureId = textureId; this.path = path; this.image = image; this.texture = texture;
        }
    }
    private static final class Task {
        final long chunk;
        final boolean cave;
        final int layerY;
        int cursor;
        Task(long chunk, boolean cave, int layerY) { this.chunk = chunk; this.cave = cave; this.layerY = layerY; }
    }
    public record TileView(int x, int z, ResourceLocation texture, int textureSize) {}

    public static final short NO_HEIGHT = Short.MIN_VALUE;
    private static final int MAX_TILES = 48;
    /** Goes up whenever land is drawn or tiles change, so the scale model knows when to build itself again. */
    private static int revision;
    private static final Map<Key, Tile> TILES = new LinkedHashMap<>(16, 0.75F, true);
    private static final ArrayDeque<Task> PENDING = new ArrayDeque<>();
    private static final Set<Long> QUEUED = new HashSet<>();
    private static final Set<Long> SAMPLED = new HashSet<>();
    private static String worldId;
    private static ResourceLocation dimension;
    private static int lastMinChunkX = Integer.MIN_VALUE, lastMaxChunkX, lastMinChunkZ, lastMaxChunkZ;
    private static long lastSaveTick;
    private static Path dimensionFolder;
    private static int layerKey = Integer.MIN_VALUE;

    public static void prepare(Level level, int minBlockX, int maxBlockX, int minBlockZ, int maxBlockZ,
                               boolean cave, int layerY) {
        Minecraft mc = Minecraft.getInstance();
        String nextWorldId = worldId(mc);
        ResourceLocation nextDimension = level.dimension().location();
        int nextLayer = cave ? layerY : -1;
        if (!nextWorldId.equals(worldId) || !nextDimension.equals(dimension) || nextLayer != layerKey) {
            saveAll();
            closeAll(mc);
            worldId = nextWorldId;
            dimension = nextDimension;
            layerKey = nextLayer;
            dimensionFolder = dimensionFolder(mc, worldId, dimension).resolve(cave ? "cave_" + layerY : "surface");
            PENDING.clear(); QUEUED.clear(); SAMPLED.clear();
            lastMinChunkX = Integer.MIN_VALUE;
            lastSaveTick = 0L;
        }
        int minCx = minBlockX >> 4, maxCx = maxBlockX >> 4;
        int minCz = minBlockZ >> 4, maxCz = maxBlockZ >> 4;
        if (mc.level != null && mc.level.getGameTime() - lastSaveTick >= 600) {
            saveAll();
            lastSaveTick = mc.level.getGameTime();
        }
        if (minCx == lastMinChunkX && maxCx == lastMaxChunkX && minCz == lastMinChunkZ && maxCz == lastMaxChunkZ) return;
        lastMinChunkX = minCx; lastMaxChunkX = maxCx; lastMinChunkZ = minCz; lastMaxChunkZ = maxCz;
        for (long packed : ClientExploration.discoveredChunks(dimension)) {
            int cx = ChunkPos.getX(packed), cz = ChunkPos.getZ(packed);
            if (cx < minCx || cx > maxCx || cz < minCz || cz > maxCz) continue;
            int tx = Math.floorDiv(cx * 16, TILE_BLOCKS), tz = Math.floorDiv(cz * 16, TILE_BLOCKS);
            ensureTile(mc, new Key(tx, tz));
            if (!SAMPLED.contains(packed) && !QUEUED.contains(packed)
                    && level.hasChunkAt(new BlockPos(cx * 16, level.getMinBuildHeight(), cz * 16))) {
                PENDING.addLast(new Task(packed, cave, layerY));
                QUEUED.add(packed);
            }
        }
    }

    public static void tick(Level level) {
        Minecraft mc = Minecraft.getInstance();
        Set<Tile> dirty = new HashSet<>();
        int budget = PIXELS_PER_TICK;
        while (budget > 0 && !PENDING.isEmpty()) {
            Task task = PENDING.peekFirst();
            int cx = ChunkPos.getX(task.chunk), cz = ChunkPos.getZ(task.chunk);
            if (!level.hasChunkAt(new BlockPos(cx * 16, level.getMinBuildHeight(), cz * 16))) {
                PENDING.removeFirst(); QUEUED.remove(task.chunk); continue;
            }
            int x = cx * 16 + (task.cursor & 15);
            int z = cz * 16 + ((task.cursor >>> 4) & 15);
            int color = MapTerrainSampler.sample(level, x, z, task.cave, task.layerY);
            Key key = new Key(Math.floorDiv(x, TILE_BLOCKS), Math.floorDiv(z, TILE_BLOCKS));
            Tile tile = ensureTile(mc, key);
            tile.image.setPixelRGBA(Math.floorMod(x, TILE_BLOCKS), Math.floorMod(z, TILE_BLOCKS), packAbgr(color));
            tile.heights[index(x, z)] = MapTerrainSampler.height(level, x, z, task.cave, task.layerY);
            dirty.add(tile);
            task.cursor++; budget--;
            if (task.cursor >= 256) {
                PENDING.removeFirst(); QUEUED.remove(task.chunk); SAMPLED.add(task.chunk);
            }
        }
        if (!dirty.isEmpty()) revision++;
        for (Tile tile : dirty) {
            tile.texture.upload();
            invalidateScaled(mc, tile);
        }
    }

    private static int index(int x, int z) {
        return Math.floorMod(z, TILE_BLOCKS) * TILE_BLOCKS + Math.floorMod(x, TILE_BLOCKS);
    }

    public static int revision() {
        return revision;
    }

    /** Still land waiting to be drawn in. */
    public static boolean busy() {
        return !PENDING.isEmpty();
    }

    /** The full texture of tile (x, z), or null when that tile is not loaded. */
    public static ResourceLocation texture(int x, int z) {
        Tile tile = TILES.get(new Key(x, z));
        return tile == null ? null : tile.textureId;
    }

    /** Heights of tile (x, z), row by row from the north-west corner, or null when that tile is not loaded. */
    public static short[] heights(int x, int z) {
        Tile tile = TILES.get(new Key(x, z));
        return tile == null ? null : tile.heights;
    }

    public static short heightAt(int x, int z) {
        short[] heights = heights(Math.floorDiv(x, TILE_BLOCKS), Math.floorDiv(z, TILE_BLOCKS));
        return heights == null ? NO_HEIGHT : heights[index(x, z)];
    }

    private static Path heightsPath(Path image) {
        return image.resolveSibling(image.getFileName().toString().replace(".png", ".hgt"));
    }

    private static void saveTile(Tile tile) throws IOException {
        Files.createDirectories(tile.path.getParent());
        tile.image.writeToFile(tile.path);
        java.nio.ByteBuffer bytes = java.nio.ByteBuffer.allocate(tile.heights.length * 2);
        bytes.asShortBuffer().put(tile.heights);
        try (var out = new java.util.zip.GZIPOutputStream(Files.newOutputStream(heightsPath(tile.path)))) {
            out.write(bytes.array());
        }
    }

    private static short[] loadHeights(Path image) {
        short[] heights = new short[TILE_BLOCKS * TILE_BLOCKS];
        java.util.Arrays.fill(heights, NO_HEIGHT);
        Path path = heightsPath(image);
        if (!Files.isRegularFile(path)) return heights;
        try (var in = new java.util.zip.GZIPInputStream(Files.newInputStream(path))) {
            byte[] bytes = in.readNBytes(heights.length * 2);
            if (bytes.length == heights.length * 2) java.nio.ByteBuffer.wrap(bytes).asShortBuffer().get(heights);
        } catch (IOException e) {
            ProjectZero.LOGGER.warn("Could not load world map heights {}", path, e);
        }
        return heights;
    }

    public static List<TileView> visibleTiles(double scale) {
        List<TileView> result = new ArrayList<>(TILES.size());
        int size = scale >= 1D ? TILE_BLOCKS : Math.max(32, (int) Math.round(TILE_BLOCKS * scale));
        for (Tile tile : TILES.values()) {
            ResourceLocation id = size < TILE_BLOCKS ? scaledTexture(Minecraft.getInstance(), tile, size) : tile.textureId;
            result.add(new TileView(tile.key.x, tile.key.z, id, size));
        }
        return result;
    }

    public static void saveAll() {
        for (Tile tile : TILES.values()) {
            try {
                saveTile(tile);
            } catch (IOException e) {
                ProjectZero.LOGGER.warn("Could not save world map tile {}", tile.path, e);
            }
        }
    }

    public static void clear(Minecraft mc) {
        saveAll();
        closeAll(mc);
        PENDING.clear(); QUEUED.clear(); SAMPLED.clear();
        worldId = null; dimension = null; dimensionFolder = null;
        layerKey = Integer.MIN_VALUE;
        lastMinChunkX = Integer.MIN_VALUE;
        lastSaveTick = 0L;
    }

    public static void clearDimension(ResourceLocation targetDimension) {
        Minecraft mc = Minecraft.getInstance();
        Path root = dimensionFolder(mc, worldId(mc), targetDimension);
        try {
            if (Files.isDirectory(root)) {
                try (var paths = Files.walk(root)) {
                    paths.filter(Files::isRegularFile).forEach(path -> {
                        try { Files.deleteIfExists(path); }
                        catch (IOException e) { ProjectZero.LOGGER.warn("Could not clear world map tile {}", path, e); }
                    });
                }
            }
        } catch (IOException e) {
            ProjectZero.LOGGER.warn("Could not clear world map cache {}", root, e);
        }
        if (targetDimension.equals(dimension)) {
            closeAll(mc);
            PENDING.clear(); QUEUED.clear(); SAMPLED.clear();
            lastMinChunkX = Integer.MIN_VALUE;
        }
    }

    private static Tile ensureTile(Minecraft mc, Key key) {
        Tile cached = TILES.get(key);
        if (cached != null) return cached;
        Key k = key;
            ResourceLocation textureId = ProjectZero.id("map_tiles/tile_" + k.x + "_" + k.z);
            Path path = dimensionFolder.resolve(k.x + "_" + k.z + ".png");
            NativeImage image = null;
            if (Files.isRegularFile(path)) {
                try (var in = Files.newInputStream(path)) { image = NativeImage.read(in); }
                catch (IOException e) { ProjectZero.LOGGER.warn("Could not load world map tile {}", path, e); }
            }
            if (image == null || image.getWidth() != TILE_BLOCKS || image.getHeight() != TILE_BLOCKS) {
                if (image != null) image.close();
                image = new NativeImage(NativeImage.Format.RGBA, TILE_BLOCKS, TILE_BLOCKS, false);
                image.fillRect(0, 0, TILE_BLOCKS, TILE_BLOCKS, 0);
            }
            DynamicTexture texture = new DynamicTexture(image);
            mc.getTextureManager().register(textureId, texture);
        Tile tile = new Tile(k, textureId, path, image, texture, loadHeights(path));
        TILES.put(k, tile);
        revision++;
        while (TILES.size() > MAX_TILES) {
            Tile evicted = TILES.entrySet().iterator().next().getValue();
            try { saveTile(evicted); }
            catch (IOException e) { ProjectZero.LOGGER.warn("Could not save evicted world map tile {}", evicted.path, e); }
            mc.getTextureManager().release(evicted.textureId);
            evicted.texture.close();
            TILES.remove(evicted.key);
        }
        return tile;
    }

    private static ResourceLocation scaledTexture(Minecraft mc, Tile tile, int size) {
        ResourceLocation id = ProjectZero.id("map_tiles/tile_" + tile.key.x + "_" + tile.key.z + "_s" + size);
        if (tile.scaled.containsKey(size)) return id;
        NativeImage scaledImage = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        for (int y = 0; y < size; y++) {
            int sourceY = y * TILE_BLOCKS / size;
            for (int x = 0; x < size; x++) {
                scaledImage.setPixelRGBA(x, y, tile.image.getPixelRGBA(x * TILE_BLOCKS / size, sourceY));
            }
        }
        DynamicTexture texture = new DynamicTexture(scaledImage);
        mc.getTextureManager().register(id, texture);
        tile.scaled.put(size, texture);
        return id;
    }

    private static void invalidateScaled(Minecraft mc, Tile tile) {
        for (Map.Entry<Integer, DynamicTexture> entry : tile.scaled.entrySet()) {
            mc.getTextureManager().release(ProjectZero.id("map_tiles/tile_" + tile.key.x + "_" + tile.key.z + "_s" + entry.getKey()));
            entry.getValue().close();
        }
        tile.scaled.clear();
    }

    private static Path dimensionFolder(Minecraft mc, String world, ResourceLocation dim) {
        return mc.gameDirectory.toPath().resolve("projectzero").resolve("maps").resolve(world)
                .resolve(dim.toString().replace(':', '_'));
    }

    private static void closeAll(Minecraft mc) {
        for (Tile tile : TILES.values()) {
            invalidateScaled(mc, tile);
            mc.getTextureManager().release(tile.textureId);
            tile.texture.close();
        }
        TILES.clear();
        revision++;
    }

    private static String worldId(Minecraft mc) {
        String name;
        if (mc.getSingleplayerServer() != null) {
            // LevelResource.ROOT is ".", so normalize first or every save gets the same "." folder name and
            // worlds share (and show) each other's tiles. The seed keeps a deleted-and-recreated save apart too.
            Path saveFolder = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
            name = (saveFolder != null ? saveFolder.toString() : mc.getSingleplayerServer().getWorldData().getLevelName())
                    + "#" + mc.getSingleplayerServer().getWorldData().worldGenOptions().seed();
        }
        else if (mc.getCurrentServer() != null) name = mc.getCurrentServer().ip;
        else name = "unknown";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 12);
        } catch (Exception ignored) { return Integer.toHexString(name.hashCode()); }
    }

    private static int packAbgr(int argb) {
        return (argb & 0xFF000000) | ((argb & 0x000000FF) << 16)
                | (argb & 0x0000FF00) | ((argb & 0x00FF0000) >>> 16);
    }
}
