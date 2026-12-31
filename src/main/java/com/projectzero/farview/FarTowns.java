package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.CivilizationSiteIndex;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.building.BuildingType;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Towns nobody has been to, for the far view (DESIGN-DOCUMENT §43). Where a town will stand and what is in it is
 * settled by the seed ({@link SettlementPlan}), so its houses can be shown as plain bodies with roofs long before it is
 * built. Planning one takes a while: it is done in the background, and the tiles it stands on are made again after.
 */
final class FarTowns {
    private final ServerLevel level;
    private final Set<CivilizationSiteIndex.Cell> done = new HashSet<>();
    private volatile List<SettlementPlan> plans = List.of();

    FarTowns(ServerLevel level) {
        this.level = level;
    }

    /** Plans one more town near the place, nearest first. False when all within reach are known. Not for the server's thread. */
    boolean planNext(int x, int z, int reach, Consumer<BoundingBox> found) {
        CivilizationSiteIndex.Cell best = null;
        double near = Double.MAX_VALUE;
        for (CivilizationSiteIndex.Cell c : CivilizationSiteIndex.cells(level, new ChunkPos(x >> 4, z >> 4), reach >> 4)) {
            double d = Math.hypot(c.start().getMiddleBlockX() - x, c.start().getMiddleBlockZ() - z);
            if (d < near && d <= reach && !done.contains(c)) {
                near = d;
                best = c;
            }
        }
        if (best == null) return false;
        done.add(best);
        try {
            CivilizationSiteIndex.evaluate(level, best).ifPresent(site -> {
                List<SettlementPlan> more = new ArrayList<>(plans);
                more.add(site.plan());
                plans = List.copyOf(more);
                found.accept(site.plan().fullBounds());
            });
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Far view: could not plan the town of {}", best, e);
        }
        return true;
    }

    int known() { return plans.size(); }

    List<SettlementPlan> near(int x0, int z0, int x1, int z1) {
        return plans.stream().filter(p -> p.fullBounds().intersects(x0, z0, x1, z1)).toList();
    }

    /** Builds the towns that touch the tile into its cells, leaving real columns alone. */
    void stamp(FarCells c, int x0, int z0, int side, int step, int middle) {
        for (SettlementPlan p : plans) {
            BoundingBox b = p.fullBounds();
            if (b.maxX() < x0 || b.minX() > x0 + side * step || b.maxZ() < z0 || b.minZ() > z0 + side * step) continue;
            streets(p, c, x0, z0, side, step, middle);
            for (SettlementPlan.BuildingLot lot : p.lots) house(p, lot, c, x0, z0, side, step, middle);
        }
    }

    private static void streets(SettlementPlan p, FarCells c, int x0, int z0, int side, int step, int middle) {
        BiomeCivPalette pal = p.palette();
        int road = Block.getId(p.paved() ? Blocks.STONE_BRICKS.defaultBlockState() : pal.roadMain()), square = Block.getId(pal.roadCobble());
        int wheat = Block.getId(Blocks.MOSS_BLOCK.defaultBlockState()), soil = Block.getId(Blocks.FARMLAND.defaultBlockState()), wall = Block.getId(pal.foundationAlt());
        double r2 = (double) p.plannedRadius * p.plannedRadius;
        for (int j = 0; j < side; j++) {
            for (int i = 0; i < side; i++) {
                int x = x0 + i * step + middle, z = z0 + j * step + middle, k = j * side + i;
                double dx = x - p.squareCenter.getX(), dz = z - p.squareCenter.getZ();
                if ((c.flags[k] & FarCells.REAL) != 0 || dx * dx + dz * dz > r2) continue;
                c.clearTop(k);                         // the wild trees are cleared
                int tx = x - p.mapOriginX, tz = z - p.mapOriginZ;
                if (c.depth[k] > 0 || tx < 0 || tz < 0 || tx >= p.mapSize || tz >= p.mapSize) continue;
                switch (p.tiles[tz * p.mapSize + tx]) {
                    case SettlementPlan.TILE_MAIN_ROAD, SettlementPlan.TILE_LANE, SettlementPlan.TILE_APPROACH_ROAD,
                         SettlementPlan.TILE_STAIR_LANE, SettlementPlan.TILE_FOOTPATH -> c.groundBlock[k] = road;
                    case SettlementPlan.TILE_SQUARE, SettlementPlan.TILE_CRAFT_SQUARE, SettlementPlan.TILE_QUAY_PROMENADE -> c.groundBlock[k] = square;
                    case SettlementPlan.TILE_FARM -> c.groundBlock[k] = (x >> 3 & 1) == 0 ? wheat : soil;
                    case SettlementPlan.TILE_STONE_WALL, SettlementPlan.TILE_INNER_WALL -> c.add(k, c.ground[k] + 1, c.ground[k] + 8, wall);
                    default -> { }
                }
            }
        }
    }

    private static void house(SettlementPlan p, SettlementPlan.BuildingLot lot, FarCells c, int x0, int z0, int side, int step, int middle) {
        boolean along = lot.facing().getAxis() == Direction.Axis.Z;
        int w = along ? lot.width() : lot.depth(), d = along ? lot.depth() : lot.width();
        int minX = lot.centerX() - w / 2, minZ = lot.centerZ() - d / 2, floor = lot.floorY();
        BuildingType t = lot.type();
        if (t == BuildingType.SUBWAY_ENTRANCE || t == BuildingType.LOTUS_PARK || t == BuildingType.KOI_GARDEN) return;
        // outside the modern cities the capital's seat is a great hall, not a tower
        boolean hall = t == BuildingType.GRAND_HQ && !p.modern;
        int walls = hall ? 20 : walls(t, lot.variantSeed()), roof = !hall && t.isModern() || p.modern ? 0 : Math.min(w, d) / 2;
        boolean tower = t == BuildingType.SKYSCRAPER || t == BuildingType.GRAND_HQ && !hall || t == BuildingType.CLOCK_TOWER || t == BuildingType.WATCHTOWER;
        BiomeCivPalette pal = p.palette();
        BlockState wall = hall ? pal.wallPrimary() : switch (t) {
            case SKYSCRAPER, GRAND_HQ, OFFICE_BLOCK -> Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
            case KEEP, GATE_TOWER, CATHEDRAL, CLOCK_TOWER, ARENA -> Blocks.STONE_BRICKS.defaultBlockState();
            default -> t.isModern() ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : (lot.variantSeed() & 1) == 0 ? pal.wallPlaster() : pal.wallPrimary();
        };
        int side0 = Block.getId(wall);
        int top0 = Block.getId(roof == 0 ? Blocks.GRAY_CONCRETE.defaultBlockState()
                : ((lot.variantSeed() >> 1 & 1) == 0 ? pal.roofStairsA() : pal.roofStairsB()).defaultBlockState());
        boolean transport = t.isTransportLot();
        for (int j = Math.max(0, Math.floorDiv(minZ - z0 - middle, step)); j < side; j++) {
            int z = z0 + j * step + middle - minZ;
            if (z >= d) break;
            for (int i = Math.max(0, Math.floorDiv(minX - x0 - middle, step)); i < side; i++) {
                int x = x0 + i * step + middle - minX, k = j * side + i;
                if (x >= w) break;
                if (x < 0 || z < 0 || (c.flags[k] & FarCells.REAL) != 0) continue;
                c.ground[k] = (short) floor;
                c.depth[k] = 0;
                c.groundBlock[k] = Block.getId(pal.foundationMain());
                                c.clearTop(k);
                int edge = Math.min(Math.min(x, w - 1 - x), Math.min(z, d - 1 - z));
                if (transport) {
                    // platforms under a roof on posts, open at the sides
                    if (edge >= Math.min(w, d) / 6) c.add(k, floor + 6, floor + 7, top0);
                    continue;
                }
                int up = walls;
                if (tower) up -= edge < Math.min(w, d) / 5 ? walls / 4 : 0;
                else if (roof > 0) up += Math.min(roof, w < d ? Math.min(x, w - 1 - x) : Math.min(z, d - 1 - z));
                int eaves = Math.min(walls, up);
                c.add(k, floor + 1, floor + Math.max(1, up == eaves ? up - 1 : eaves), side0);
                c.add(k, floor + (up == eaves ? up : eaves + 1), floor + up, top0);
                if (walls >= 5) c.flags[k] |= FarCells.HOUSE;
            }
        }
    }

    private static int walls(BuildingType t, long seed) {
        int some = Mth.positiveModulo((int) (seed >> 8), 100);
        return switch (t) {
            case SKYSCRAPER -> 70 + some * 65 / 100;
            case GRAND_HQ -> 170;
            case CATHEDRAL -> 26;
            case CLOCK_TOWER -> 40;
            case KEEP -> 34;
            case OFFICE_BLOCK -> 28 + some / 8;
            case APARTMENT_BLOCK -> 24 + some / 8;
            case CITY_HALL, CIVIC_HALL, AUCTION_HOUSE, DEPARTMENT_STORE, RESEARCH_INSTITUTE -> 18;
            case TENEMENT -> 18 + some / 25;
            case WATCHTOWER, GATE_TOWER -> 15;
            case ARENA, CLINIC, SHOP_ROW -> 12;
            case TWINSPIRE -> 26;
            case LANTERNSTAIR, THRESHWICK, GILDENMOOR, RIMEHEARTH, UNDERWAY -> 18;
            case BROADEAVE, CROOKRIDGE, THREESKIRT, MOSSWAIN, RUSHWATER, WHITLOW -> 12;
            case TEMPLE, GUILD_HALL, ASSOCIATION_OFFICE, INN_TAVERN, TWO_STOREY_HOUSE, ROW_HOUSE, TOWNHOUSE, SHOP_HOUSE -> 8;
            case MARKET_STALL, SHABBY_SHED, FISH_MARKET -> 3;
            default -> 5;
        };
    }
}
