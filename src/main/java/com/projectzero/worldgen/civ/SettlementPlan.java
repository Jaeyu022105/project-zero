package com.projectzero.worldgen.civ;

import com.projectzero.worldgen.civ.building.BuildingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Immutable spatial plan produced once by {@link SettlementPlanner} before any block is placed.
 *
 * <p>Holds the sampled height/water grid, organic trade roads, bridges, district lots, terraced
 * farms, orchards, pens, partial palisade/hedge edges, leisure perches, and key landmark positions.
 * Both worldgen pieces and live {@code /pz town build} read directly from this plan.
 */
public final class SettlementPlan {

    public static final byte TILE_NONE = 0;
    public static final byte TILE_MAIN_ROAD = 1;
    public static final byte TILE_LANE = 2;
    public static final byte TILE_BRIDGE = 3;
    public static final byte TILE_SQUARE = 4;
    public static final byte TILE_FARM = 5;
    public static final byte TILE_ORCHARD = 6;
    public static final byte TILE_PEN = 7;
    public static final byte TILE_PALISADE = 8;
    public static final byte TILE_HEDGE = 9;
    public static final byte TILE_APPROACH_ROAD = 10;
    public static final byte TILE_STONE_WALL = 11;
    public static final byte TILE_INNER_WALL = 12;
    public static final byte TILE_CRAFT_SQUARE = 13;
    /** A one-block garden path from a house door to the nearest road, lane or square. */
    public static final byte TILE_FOOTPATH = 14;
    /** Tier 3-4 hillside terrace retaining wall stepping up sloped city districts (§15b). */
    public static final byte TILE_TERRACE_WALL = 15;
    /** Tier 3-4 stepped stone stair lane linking hillside terraces (§15b). */
    public static final byte TILE_STAIR_LANE = 16;
    /** Tier 3-4 stone harbour quay promenade along coastal or large-lake shorelines (§15b). */
    public static final byte TILE_QUAY_PROMENADE = 17;

    /** Stone arch spanning a Tier 3-4 main avenue where it enters the city (§15b). */
    public record StreetArch(int x, int y, int z, Direction.Axis roadAxis) {}

    /** Simple block-built plaza/street props for Tier 3-4 cities (TODO(claude-art) for custom models). */
    public enum PropKind { STATUE, FOUNTAIN, POST_BOX, BIN }

    /** One placed plaza/street prop grounded on paving. */
    public record PlazaProp(int x, int y, int z, PropKind kind) {}

    /**
     * One straight bridge over water, from the last dry ground on one bank ({@code a}) to the first dry
     * ground on the other ({@code b}). Heights are the natural ground at each end; the deck eases between
     * them with a gentle arch. {@code halfWidth} is the deck's half width (the railings sit one block outside).
     */
    public record BridgeSpan(int ax, int ay, int az, int bx, int by, int bz, int halfWidth, boolean stone) {
        public double length() { return Math.hypot(bx - ax, bz - az); }

        /** Rows of deck from bank to bank (see {@link #frame}). */
        public int rows() { return Math.max(1, Math.max(Math.abs(bx - ax), Math.abs(bz - az))); }

        /** True if the banks are close enough in height to join with half-block steps only. */
        public boolean walkable() { return 2 * Math.abs(by - ay) <= rows(); }

        /**
         * Height of deck row {@code row} (0 at bank a, {@link #rows} at bank b) in half blocks: an even value is a
         * full block at {@code value / 2}, an odd one has a bottom slab on top of it. The deck eases between the bank
         * heights with a gentle arch, high enough for a boat where the crossing is long enough. The arch is held low
         * enough that no row is more than half a block above the last, so it can be walked without jumping; a short
         * crossing used to squeeze the full arch into a few rows and rose one and a half blocks a step (owner
         * playtest 2026-12-22).
         */
        public int deckHalf(int row) {
            double len = rows();
            double t = Math.max(0.0, Math.min(1.0, row / len));
            double arch = Math.max(Math.min(3.0, Math.max(1.0, len / 10.0)), 65.5 - Math.min(ay, by));
            // Steepest slope of the curve is |by - ay| / len + arch * PI / len; keep it at half a block per row.
            arch = Math.min(arch, Math.max(0.0, (len / 2.0 - Math.abs(by - ay)) / Math.PI));
            return (int) Math.round(2.0 * (ay + (by - ay) * t + arch * Math.sin(Math.PI * t)));
        }

        /**
         * Where column (wx, wz) sits on this bridge. The deck is laid in straight rows across the axis the bridge
         * mostly runs along (X or Z), each row shifted sideways to follow the crossing. Every block of a row then has
         * the same height, so a diagonal bridge rises in clean steps instead of the ragged checkerboard of slabs and
         * full blocks a rotated frame gave (owner playtest 2026-12-13). {@code along} runs 0..{@code len} from bank
         * a to bank b, {@code lat} is the sideways distance from the centre line, and rows are widened by the
         * crossing angle so the walkway keeps its width.
         */
        public Frame frame(int wx, int wz) {
            int dx = bx - ax, dz = bz - az;
            boolean alongX = Math.abs(dx) >= Math.abs(dz);
            int major = alongX ? dx : dz;
            int minor = alongX ? dz : dx;
            double len = Math.max(1, Math.abs(major));
            double slope = minor / len;
            double along = (alongX ? wx - ax : wz - az) * (major < 0 ? -1 : 1);
            double centre = (alongX ? az : ax) + slope * along;
            double lat = Math.abs((alongX ? wz : wx) - centre);
            // Wide enough that each row shares a column with the next: on a slanted one-block footbridge the rows only
            // touched at their corners, and the railings left no way through.
            double deckEdge = Math.max((halfWidth + 0.5) * Math.hypot(1.0, slope), 0.51 + Math.abs(slope) / 2.0);
            return new Frame(along, lat, len, deckEdge, 1.0 + Math.abs(slope), alongX);
        }
    }

    /** See {@link BridgeSpan#frame}. {@code railBand} keeps a shifting railing joined from row to row. */
    public record Frame(double along, double lat, double len, double deckEdge, double railBand, boolean alongX) {
        public boolean deck() { return lat <= deckEdge; }
        public boolean rail() { return !deck() && lat <= deckEdge + railBand; }
        /** Between the two banks; the deck runs on a row past them, the railings do not. */
        public boolean onSpan() { return along >= -0.5 && along <= len + 0.5; }
    }

    /** Kinds of tree the townsfolk plant themselves (never the biome's wild trees). */
    public enum TreeKind { SQUARE, STREET, YARD }

    /** One planted tree: a trunk column and the kind of setting it was planted in. */
    public record PlantedTree(int x, int z, TreeKind kind) {}

    /**
     * One planned building lot in world coordinates.
     * Local {@code (0, 0, 0)} is placed at {@code (originX, floorY, originZ)} and oriented by
     * {@code facing} (the direction the building's front door faces toward the road).
     */
    public record BuildingLot(
            int index,
            BuildingType type,
            String district,
            int centerX,
            int floorY,
            int centerZ,
            int width,
            int depth,
            Direction facing,
            long variantSeed
    ) {
        /** World-space bounding box of this building including roof overhang and stepped foundation. */
        /** Blocks of graded bank round a station lot (BuildingKit.blendLotEdges). */
        public static final int STATION_BANK = 9;

        public BoundingBox worldBounds() {
            // Stations get a wide margin: their banks are graded out to it so the long lot meets the land around it.
            int margin = type == BuildingType.TRAIN_HALT || type == BuildingType.TRAIN_STATION
                    || type == BuildingType.AIRPORT || type == BuildingType.AIRSHIP_DOCK || type == BuildingType.FERRY_DOCK
                    || type == BuildingType.CABLE_STATION ? STATION_BANK + 1 : 3;
            int halfX = (facing.getAxis() == Direction.Axis.Z ? width : depth) / 2 + margin;
            int halfZ = (facing.getAxis() == Direction.Axis.Z ? depth : width) / 2 + margin;
            return new BoundingBox(
                    centerX - halfX, floorY - (type == BuildingType.SUBWAY_ENTRANCE
                            ? com.projectzero.worldgen.civ.building.SubwayStation.DEPTH + 4
                            : type == BuildingType.AIRPORT || type == BuildingType.AIRSHIP_DOCK || type == BuildingType.FERRY_DOCK
                            || type == BuildingType.CABLE_STATION ? com.projectzero.worldgen.civ.building.Airport.FILL + 1 : 12), centerZ - halfZ,
                    centerX + halfX, floorY + type.heightAbove(), centerZ + halfZ);
        }

        /** Converts local lot coordinates (lx in 0..width-1, ly >= 0, lz in 0..depth-1 where lz=0 is front) to world pos. */
        public BlockPos toWorld(int lx, int ly, int lz) {
            int ox = lx - (width / 2);
            int oz = lz - (depth / 2);
            return switch (facing) {
                // Front (lz=0 -> oz < 0) points along facing direction!
                case NORTH -> new BlockPos(centerX + ox, floorY + ly, centerZ + oz);
                case SOUTH -> new BlockPos(centerX - ox, floorY + ly, centerZ - oz);
                case EAST -> new BlockPos(centerX - oz, floorY + ly, centerZ + ox);
                case WEST -> new BlockPos(centerX + oz, floorY + ly, centerZ - ox);
                default -> new BlockPos(centerX + ox, floorY + ly, centerZ + oz);
            };
        }

        /** World position right in front of the building's door (facing outward). */
        public BlockPos frontDoorOutside() {
            return toWorld(width / 2, 1, -1);
        }

        public BlockPos centerPos() {
            return new BlockPos(centerX, floorY, centerZ);
        }
    }

    public record FarmPatch(int centerX, int centerZ, int halfW, int halfD, byte kind, int cropVariant) {}

    public final long seed;
    public final int tier;
    public final String tierId;
    public final String paletteId;
    public final BlockPos squareCenter;
    public final int plannedRadius;
    public final int gridOriginX;
    public final int gridOriginZ;
    public final int gridSize;
    public final int gridStep;

    /** Sampled height grid at {@code gridStep} spacing (size = gridSize * gridSize). */
    public final int[] sampledHeights;
    /** Sampled water mask at {@code gridStep} spacing (size = gridSize * gridSize). */
    public final boolean[] sampledWater;

    /** Block-resolution road/square/farm/edge overlay centered on squareCenter with half-extent {@code mapHalf}. */
    public final int mapOriginX;
    public final int mapOriginZ;
    public final int mapSize;
    public final byte[] tiles;

    public final List<BuildingLot> lots;
    public final List<FarmPatch> farms;
    public final List<BlockPos> lampSpots;
    public final List<BlockPos> benchSpots;
    public final List<BlockPos> leisureSpots;
    public final BlockPos wellPos;
    public final BlockPos noticeBoardPos;
    public final BlockPos cartYardCenter;
    public final List<BridgeSpan> bridges;
    /**
     * Paving heights where streets and paths meet a bridge, keyed by {@link #columnKey}, in half blocks like
     * {@link BridgeSpan#deckHalf}. These columns ramp from the deck to the natural ground in half steps. Also holds
     * the deck columns that are lowered where two bridges run into each other.
     */
    public final Map<Long, Integer> bridgeLandings;
    /** Half-block paving heights for terraced-district stair lanes and row footpaths (§34e), keyed by {@link #columnKey}. */
    public final Map<Long, Integer> terraceHeights;
    /**
     * The street from the station's entrance into town: half-block paving heights keyed by {@link #columnKey}, already
     * evened out. Its columns are lanes on the tile map too, but it may run past the map's edge.
     */
    public final Map<Long, Integer> stationStreet;
    /** Blocks beside the station's street where the land is eased up or down to it. */
    static final int STREET_VERGE = 4;
    private final @Nullable BoundingBox streetBounds;
    public final List<PlantedTree> plantedTrees;
    /** Which species the townsfolk plant in this town (see {@code SettlementTerrainBuilder.plantedSpecies}). */
    public final int plantedSpecies;
    /** Tier 3-4 stone entry arches spanning main avenues entering the city. */
    public final List<StreetArch> streetArches;
    /** Tier 3-4 plaza and street props (statues, fountains, post boxes, bins). */
    public final List<PlazaProp> plazaProps;

    public final double siteScore;
    public final boolean hasWaterNearby;
    public final long planTimeMs;
    /** The continent this town stands on and whether it has the modern look (DESIGN-DOCUMENT §36). */
    public final int continent;
    public final boolean modern;

    /** Real streets with a kerb and step slabs: every modern town and the kingdom's cities. Smaller towns have dirt roads. */
    public boolean paved() {
        return modern || tier >= 3;
    }

    public SettlementPlan(
            long seed, int tier, String tierId, String paletteId,
            BlockPos squareCenter, int plannedRadius,
            int gridOriginX, int gridOriginZ, int gridSize, int gridStep,
            int[] sampledHeights, boolean[] sampledWater,
            int mapOriginX, int mapOriginZ, int mapSize, byte[] tiles,
            List<BuildingLot> lots, List<FarmPatch> farms,
            List<BlockPos> lampSpots, List<BlockPos> benchSpots, List<BlockPos> leisureSpots,
            BlockPos wellPos, BlockPos noticeBoardPos, BlockPos cartYardCenter,
            List<BridgeSpan> bridges, Map<Long, Integer> bridgeLandings, Map<Long, Integer> terraceHeights, Map<Long, Integer> stationStreet, List<PlantedTree> plantedTrees, int plantedSpecies,
            List<StreetArch> streetArches, List<PlazaProp> plazaProps,
            double siteScore, boolean hasWaterNearby, long planTimeMs,
            int continent, boolean modern
    ) {
        this.seed = seed;
        this.tier = tier;
        this.tierId = tierId;
        this.paletteId = paletteId;
        this.squareCenter = squareCenter.immutable();
        this.plannedRadius = plannedRadius;
        this.gridOriginX = gridOriginX;
        this.gridOriginZ = gridOriginZ;
        this.gridSize = gridSize;
        this.gridStep = gridStep;
        this.sampledHeights = sampledHeights;
        this.sampledWater = sampledWater;
        this.mapOriginX = mapOriginX;
        this.mapOriginZ = mapOriginZ;
        this.mapSize = mapSize;
        this.tiles = tiles;
        this.lots = List.copyOf(lots);
        this.farms = List.copyOf(farms);
        this.lampSpots = List.copyOf(lampSpots);
        this.benchSpots = List.copyOf(benchSpots);
        this.leisureSpots = List.copyOf(leisureSpots);
        this.wellPos = wellPos.immutable();
        this.noticeBoardPos = noticeBoardPos.immutable();
        this.cartYardCenter = cartYardCenter.immutable();
        this.bridges = List.copyOf(bridges);
        this.bridgeLandings = Map.copyOf(bridgeLandings);
        this.terraceHeights = Map.copyOf(terraceHeights);
        this.stationStreet = Map.copyOf(stationStreet);
        BoundingBox sb = null;
        for (long k : stationStreet.keySet()) {
            BoundingBox c = new BoundingBox(columnX(k) - STREET_VERGE, 0, columnZ(k) - STREET_VERGE,
                    columnX(k) + STREET_VERGE, 0, columnZ(k) + STREET_VERGE);
            sb = sb == null ? c : sb.encapsulate(c);
        }
        this.streetBounds = sb;
        this.plantedTrees = List.copyOf(plantedTrees);
        this.plantedSpecies = plantedSpecies;
        this.streetArches = List.copyOf(streetArches);
        this.plazaProps = List.copyOf(plazaProps);
        this.siteScore = siteScore;
        this.hasWaterNearby = hasWaterNearby;
        this.planTimeMs = planTimeMs;
        this.continent = continent;
        this.modern = modern;
    }

    public BiomeCivPalette palette() {
        return BiomeCivPalette.byId(paletteId);
    }

    public BoundingBox fullBounds() {
        int r = plannedRadius + 28;
        int minX = squareCenter.getX() - r;
        int maxX = squareCenter.getX() + r;
        int minZ = squareCenter.getZ() - r;
        int maxZ = squareCenter.getZ() + r;
        int minY = squareCenter.getY() - 28;
        int maxY = squareCenter.getY() + 52;
        for (BuildingLot lot : lots) {
            BoundingBox b = lot.worldBounds();
            if (b.minX() - 8 < minX) minX = b.minX() - 8;
            if (b.maxX() + 8 > maxX) maxX = b.maxX() + 8;
            if (b.minZ() - 8 < minZ) minZ = b.minZ() - 8;
            if (b.maxZ() + 8 > maxZ) maxZ = b.maxZ() + 8;
            if (b.minY() < minY) minY = b.minY();
            if (b.maxY() > maxY) maxY = b.maxY();
        }
        if (streetBounds != null) {
            minX = Math.min(minX, streetBounds.minX());
            maxX = Math.max(maxX, streetBounds.maxX());
            minZ = Math.min(minZ, streetBounds.minZ());
            maxZ = Math.max(maxZ, streetBounds.maxZ());
        }
        if (modern && tier >= 3) {
            BoundingBox sw = SkywalkPlanner.bounds(this);
            if (sw != null) {
                minX = Math.min(minX, sw.minX());
                maxX = Math.max(maxX, sw.maxX());
                minZ = Math.min(minZ, sw.minZ());
                maxZ = Math.max(maxZ, sw.maxZ());
                minY = Math.min(minY, sw.minY());
                maxY = Math.max(maxY, sw.maxY());
            }
        }
        return new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** Bilinear interpolated terrain height at any world (x, z) inside the sampled grid. */
    public int heightAt(int wx, int wz) {
        double fx = (wx - gridOriginX) / (double) gridStep;
        double fz = (wz - gridOriginZ) / (double) gridStep;
        int ix = Math.max(0, Math.min(gridSize - 2, (int) Math.floor(fx)));
        int iz = Math.max(0, Math.min(gridSize - 2, (int) Math.floor(fz)));
        double tx = Math.max(0.0, Math.min(1.0, fx - ix));
        double tz = Math.max(0.0, Math.min(1.0, fz - iz));
        int h00 = sampledHeights[iz * gridSize + ix];
        int h10 = sampledHeights[iz * gridSize + (ix + 1)];
        int h01 = sampledHeights[(iz + 1) * gridSize + ix];
        int h11 = sampledHeights[(iz + 1) * gridSize + (ix + 1)];
        double top = h00 + (h10 - h00) * tx;
        double bot = h01 + (h11 - h01) * tx;
        return (int) Math.round(top + (bot - top) * tz);
    }

    public boolean isWaterAt(int wx, int wz) {
        int ix = Math.max(0, Math.min(gridSize - 1, Math.round((float) (wx - gridOriginX) / gridStep)));
        int iz = Math.max(0, Math.min(gridSize - 1, Math.round((float) (wz - gridOriginZ) / gridStep)));
        return sampledWater[iz * gridSize + ix];
    }

    boolean onTileMap(int wx, int wz) {
        return wx >= mapOriginX && wz >= mapOriginZ && wx < mapOriginX + mapSize && wz < mapOriginZ + mapSize;
    }

    public byte tileAt(int wx, int wz) {
        int lx = wx - mapOriginX;
        int lz = wz - mapOriginZ;
        if (lx < 0 || lz < 0 || lx >= mapSize || lz >= mapSize) return TILE_NONE;
        return tiles[lz * mapSize + lx];
    }

    /** The bridge whose deck or railings cover column (wx, wz), or null. */
    public @Nullable BridgeSpan bridgeAt(int wx, int wz) {
        return bridgeAt(bridges, wx, wz);
    }

    static long columnKey(int wx, int wz) {
        return ((long) wx << 32) ^ (wz & 0xFFFFFFFFL);
    }

    static int columnX(long key) {
        return (int) (key >> 32);
    }

    static int columnZ(long key) {
        return (int) key;
    }

    static @Nullable BridgeSpan bridgeAt(List<BridgeSpan> bridges, int wx, int wz) {
        BridgeSpan rail = null, near = null;
        for (BridgeSpan b : bridges) {
            if (b.length() < 1) continue;
            Frame f = b.frame(wx, wz);
            if (f.along() < -2.5 || f.along() > f.len() + 2.5) continue;
            if (f.lat() > f.deckEdge() + f.railBand() + 0.5) continue;
            // Where bridges meet, a deck wins over a railing and a railing over the bare edge of another bridge, so
            // no railing is built across a walkway and no column is left as a hole.
            if (f.deck() && f.along() >= -1.0 && f.along() <= f.len() + 1.0) return b;
            if (rail == null && f.rail() && f.onSpan()) rail = b;
            if (near == null) near = b;
        }
        return rail != null ? rail : near;
    }

    /** True if a log at (wx, wz) is the trunk of one of the town's own trees (orchard or planted). */
    public boolean isTownTreeTrunk(int wx, int wz) {
        if (tileAt(wx, wz) == TILE_ORCHARD && Math.floorMod(wx, 5) == 2 && Math.floorMod(wz, 5) == 2) return true;
        for (PlantedTree t : plantedTrees) {
            if (t.x() == wx && t.z() == wz) return true;
        }
        return false;
    }

    /** True where the town's own leaves may grow: hedges, orchards, the crowns of planted trees and the parks. */
    public boolean isTownGreenery(int wx, int wz) {
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                byte t = tileAt(wx + dx, wz + dz);
                if (t == TILE_HEDGE || t == TILE_ORCHARD) return true;
            }
        }
        for (PlantedTree t : plantedTrees) {
            if (Math.abs(t.x() - wx) <= 3 && Math.abs(t.z() - wz) <= 3) return true;
        }
        for (BoundingBox park : parks()) {
            if (wx >= park.minX() - 2 && wx <= park.maxX() + 2 && wz >= park.minZ() - 2 && wz <= park.maxZ() + 2) return true;
        }
        return false;
    }

    private @Nullable List<BoundingBox> parks;

    /** Ground of the lotus park and the koi gardens: their trees are part of the building, so the plan lists none of them. */
    private List<BoundingBox> parks() {
        if (parks == null) {
            List<BoundingBox> found = new ArrayList<>();
            for (BuildingLot lot : lots) {
                if (lot.type() == BuildingType.LOTUS_PARK || lot.type() == BuildingType.KOI_GARDEN) found.add(lot.worldBounds());
            }
            parks = found;
        }
        return parks;
    }

    /**
     * How the Awakening Crystal sits in the town square (owner 2026-12-14: not always ringed by stalls). Picked from
     * the town seed, so worldgen and the post-gen crystal placement agree without storing anything.
     */
    public enum CrystalSetting { MARKET_RING, PEDESTAL, FOUNTAIN, GARDEN }

    public static CrystalSetting crystalSettingFor(long seed) {
        long h = seed + 0x9E3779B97F4A7C15L; // splitmix64 finaliser: neighbouring seeds land on different settings
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        return CrystalSetting.values()[(int) Math.floorMod(h, (long) CrystalSetting.values().length)];
    }

    public CrystalSetting crystalSetting() {
        return crystalSettingFor(seed);
    }

    /** Radius of the crystal's setting (pedestal, fountain basin or garden bed); grows with the crystal. */
    public static int crystalSettingRadius(int tier) {
        return tier >= 3 ? 7 : (tier == 2 ? 6 : 4);
    }

    /** Steps of the pedestal under the crystal. */
    public static int pedestalHeight(int tier) {
        return tier >= 2 ? 2 : 3;
    }

    /** First block of the crystal itself: on top of the pedestal, otherwise just above the square paving. */
    public BlockPos crystalBase() {
        int raise = crystalSetting() == CrystalSetting.PEDESTAL ? pedestalHeight(tier) : 0;
        return squareCenter.above(1 + raise);
    }

    public @Nullable BuildingLot firstLotOf(BuildingType type) {
        for (BuildingLot l : lots) {
            if (l.type() == type) return l;
        }
        return null;
    }

    public List<BuildingLot> lotsOf(BuildingType type) {
        return lots.stream().filter(l -> l.type() == type).toList();
    }

    /**
     * Renders a crisp ASCII map of the planned settlement (buildings, roads, bridges, water,
     * farms, palisades, square) at {@code cellBlocks} blocks per character.
     */
    public String renderAsciiMap(int cellBlocks) {
        int step = Math.max(2, cellBlocks);
        int cols = Math.max(24, Math.min(80, mapSize / step));
        int rows = Math.max(20, Math.min(64, mapSize / step));
        char[][] canvas = new char[rows][cols];

        for (int r = 0; r < rows; r++) {
            int wz = mapOriginZ + r * step + step / 2;
            for (int c = 0; c < cols; c++) {
                int wx = mapOriginX + c * step + step / 2;
                char ch = '.';
                if (isWaterAt(wx, wz)) ch = '~';
                // Scan the step x step patch so narrow roads/bridges/palisades show clearly.
                byte bestTile = TILE_NONE;
                for (int dz = -step / 2; dz <= step / 2; dz++) {
                    for (int dx = -step / 2; dx <= step / 2; dx++) {
                        byte t = tileAt(wx + dx, wz + dz);
                        if (tilePriority(t) > tilePriority(bestTile)) {
                            bestTile = t;
                        }
                    }
                }
                if (bestTile != TILE_NONE) {
                    ch = switch (bestTile) {
                        case TILE_BRIDGE -> '=';
                        case TILE_SQUARE -> '+';
                        case TILE_CRAFT_SQUARE -> 'x';
                        case TILE_MAIN_ROAD -> '#';
                        case TILE_LANE -> ':';
                        case TILE_APPROACH_ROAD -> ';';
                        case TILE_STONE_WALL -> 'W';
                        case TILE_INNER_WALL -> 'w';
                        case TILE_PALISADE -> '^';
                        case TILE_HEDGE -> '"';
                        case TILE_FARM -> '%';
                        case TILE_ORCHARD -> 'o';
                        case TILE_PEN -> 'p';
                        case TILE_FOOTPATH -> ',';
                        case TILE_TERRACE_WALL -> '|';
                        case TILE_STAIR_LANE -> '/';
                        case TILE_QUAY_PROMENADE -> 'Q';
                        default -> ch;
                    };
                }
                canvas[r][c] = ch;
            }
        }

        // Stamp building lots on top so every building reads clearly.
        for (BuildingLot lot : lots) {
            int halfX = (lot.facing().getAxis() == Direction.Axis.Z ? lot.width() : lot.depth()) / 2;
            int halfZ = (lot.facing().getAxis() == Direction.Axis.Z ? lot.depth() : lot.width()) / 2;
            int r0 = Math.max(0, (lot.centerZ() - halfZ - mapOriginZ) / step);
            int r1 = Math.min(rows - 1, (lot.centerZ() + halfZ - mapOriginZ) / step);
            int c0 = Math.max(0, (lot.centerX() - halfX - mapOriginX) / step);
            int c1 = Math.min(cols - 1, (lot.centerX() + halfX - mapOriginX) / step);
            for (int r = r0; r <= r1; r++) {
                for (int c = c0; c <= c1; c++) {
                    canvas[r][c] = lot.type().mapChar();
                }
            }
        }

        for (PlantedTree t : plantedTrees) {
            int r = (t.z() - mapOriginZ) / step, c = (t.x() - mapOriginX) / step;
            if (r >= 0 && r < rows && c >= 0 && c < cols && canvas[r][c] != '#' && canvas[r][c] != '+') canvas[r][c] = 't';
        }

        // Mark central Awakening Stone crystal as '*'
        int cr = (squareCenter.getZ() - mapOriginZ) / step;
        int cc = (squareCenter.getX() - mapOriginX) / step;
        if (cr >= 0 && cr < rows && cc >= 0 && cc < cols) {
            canvas[cr][cc] = '*';
        }

        StringBuilder sb = new StringBuilder();
        sb.append("=== Settlement Plan (tier ").append(tier).append(" '").append(tierId)
                .append("', palette=").append(paletteId)
                .append(", center=").append(squareCenter.toShortString())
                .append(", radius=").append(plannedRadius)
                .append(", buildings=").append(lots.size())
                .append(", farms=").append(farms.size())
                .append(", water=").append(hasWaterNearby)
                .append(", planMs=").append(planTimeMs).append("ms) ===\n");
        for (int r = 0; r < rows; r++) {
            sb.append(canvas[r]).append('\n');
        }
        sb.append("Legend: * Awakening Stone | + Market Sq | x Craft Sq | # Main Road | : Lane | ; Approach | = Bridge | ~ Water\n");
        sb.append("        A Assoc | I Inn | m Stall | T Townhouse | S Shop | F Smithy | B Bakery | K Carpenter | N Tannery | G Granary\n");
        sb.append("        E Stables | R Shrine | W Wall/Watchtower | c Cottage | H 2-Storey | f Farmhouse | M Mill | Y Ysolde | s Shed\n");
        sb.append("        D GateTower | U GuildLot | P Temple | w Warehouse | q Quay | C Keep | O CivicHall | L Tenement | k FishMkt\n");
        sb.append("        h Halt | X Station | v Subway | J Airport | | TerraceWall | / StairLane | Q QuayProm\n");
        sb.append("        % Farm Terrace | o Orchard | p Pen | ^ Palisade | \" Hedge | , Footpath | t Planted tree\n");
        return sb.toString();
    }

    private static int tilePriority(byte t) {
        return switch (t) {
            case TILE_STONE_WALL -> 12;
            case TILE_INNER_WALL -> 11;
            case TILE_TERRACE_WALL -> 10;
            case TILE_BRIDGE -> 10;
            case TILE_QUAY_PROMENADE -> 9;
            case TILE_SQUARE, TILE_CRAFT_SQUARE -> 9;
            case TILE_MAIN_ROAD -> 8;
            case TILE_STAIR_LANE -> 8;
            case TILE_LANE -> 7;
            case TILE_APPROACH_ROAD -> 6;
            case TILE_FOOTPATH -> 6;
            case TILE_PALISADE -> 5;
            case TILE_HEDGE -> 4;
            case TILE_FARM, TILE_ORCHARD, TILE_PEN -> 3;
            default -> 0;
        };
    }
}
